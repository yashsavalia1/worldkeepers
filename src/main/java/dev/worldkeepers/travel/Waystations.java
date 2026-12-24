package dev.worldkeepers.travel;

import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.*;
import dev.worldkeepers.portal.Portals;
import dev.worldkeepers.world.Travel;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Lamps along the way, one list for the whole server: dark until somebody lights them with a torch, then lit for everybody, and each leads to every other lit one of its world. Owner: travel. */
public final class Waystations {
    /** big: the one of a town, it also reaches the towns of other worlds. */
    public record Stop(String ns, BlockPos pos, String name, boolean big) {}

    /** pos: where one stands in the middle of the building, or the block of a Home Lamp. In a world that lies twice it is the place in the waking half. */
    private static final class Lamp {
        String ns = "", name = "", by = "";
        BlockPos pos = BlockPos.ZERO;
        boolean big, lit;
        UUID owner;
        /** How the building is turned. built and bright: bit 1 the waking half, bit 2 the other one. A Home Lamp stands in one of them only. */
        int turn, built, bright;

        /** A world has one big lamp, and in world 5 it walks. */
        String key() {
            return ns + "@" + (big ? "town" : pos.asLong());
        }
    }

    /** Whoever stands this close to the lamp comes along. */
    public static final int RING = 5;
    private static final String LIT = "firstmark:waystation_lamp", COLD = "firstmark:waystation_lamp_cold", HOME = "worldkeepers:home_lamp", HOME_ITEM = "firstmark:home_lamp", RETURN = "firstmark:return_stone", STONE = "workshop:travel_stone";
    private static final ResourceLocation WEIGHT = Worldkeepers.id("street_lamp");

    private Waystations() {}

    public static void init() {
        TravelNet.init();
        Pins.init();
        WorldSystem.onMark("waystation", Waystations::mark);
        ResourceLocation first = Worldkeepers.id("lamps_first");
        UseBlockCallback.EVENT.addPhaseOrdering(first, Event.DEFAULT_PHASE);
        UseBlockCallback.EVENT.register(first, (who, level, hand, hit) -> {
            BlockPos pos = hit.getBlockPos();
            String block = id(level.getBlockState(pos));
            boolean lamp = block.equals(LIT) || block.equals(COLD) || block.equals(HOME), place = !lamp && id(who.getItemInHand(hand)).equals(HOME_ITEM);
            if (who.isSpectator() || !lamp && !place) return InteractionResult.PASS;
            if (!(who instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
            if (hand != net.minecraft.world.InteractionHand.MAIN_HAND && lamp) return InteractionResult.SUCCESS;
            if (place) put(p, p.getItemInHand(hand), level.getBlockState(pos).canBeReplaced() ? pos : pos.relative(hit.getDirection()));
            else if (block.equals(COLD)) light(p, pos);
            else open(p, pos);
            return InteractionResult.SUCCESS;
        });
        UseItemCallback.EVENT.register((who, level, hand) -> {
            ItemStack stack = who.getItemInHand(hand);
            String item = id(stack);
            if (who.isSpectator() || !item.equals(RETURN) && !item.equals(STONE)) return InteractionResultHolder.pass(stack);
            if (who instanceof ServerPlayer p) {
                if (item.equals(RETURN)) Travel.hold(p, stack, () -> WorldSystem.home(p));
                else if (!p.getCooldowns().isOnCooldown(stack.getItem())) choose(p, "stone", false);
            }
            return InteractionResultHolder.success(stack);
        });
        PlayerBlockBreakEvents.BEFORE.register((level, who, pos, state, be) -> {
            String block = id(state);
            if (level.isClientSide || who.hasInfiniteMaterials() || !block.equals(LIT) && !block.equals(COLD) && !block.equals(HOME)) return true;
            Lamp l = at((ServerLevel) level, pos);
            if (l == null || who.getUUID().equals(l.owner)) return true;
            who.displayClientMessage(Component.literal(l.owner == null ? "This lamp is for everybody. It stays." : "This is the Home Lamp of " + l.by + "."), true);
            return false;
        });
        PlayerBlockBreakEvents.AFTER.register((level, who, pos, state, be) -> {
            if (!(level instanceof ServerLevel l) || !id(state).equals(HOME)) return;
            List<Lamp> all = of(l.getServer()).lamps;
            String ns = Worldkeepers.ns(l);
            if (all.removeIf(o -> o.owner != null && o.ns.equals(ns) && o.pos.equals(awake(ns, pos)) && o.built == bit(ns, pos))) changed(l.getServer());
            if (!who.hasInfiniteMaterials()) l.addFreshEntity(new ItemEntity(l, pos.getX() + .5, pos.getY() + .3, pos.getZ() + .5, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(HOME_ITEM)))));
        });
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((e, src, amount) -> !(e instanceof ServerPlayer p) || !spared(p, src));
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % 10 != 0) return;
            for (ServerPlayer p : List.copyOf(server.getPlayerList().getPlayers())) if (!p.isSpectator()) look(p, server.getTickCount() % 20 == 0);
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> tell(handler.player));
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((p, from, to) -> Sched.in(30, () -> {
            if (!p.hasDisconnected()) tell(p);
        }));
    }

    // ------------------------------------------------------------ for everybody

    public static List<Stop> lit(MinecraftServer server, String ns) {
        return stops(server, ns, true);
    }

    /** Those somebody has come near to and nobody has lit. */
    public static List<Stop> dark(MinecraftServer server, String ns) {
        return stops(server, ns, false);
    }

    private static List<Stop> stops(MinecraftServer server, String ns, boolean lit) {
        return of(server).lamps.stream().filter(l -> l.lit == lit && l.ns.equals(ns)).map(l -> new Stop(l.ns, l.pos, l.name, l.big)).toList();
    }

    /** No enemy may appear here: a lit lamp is within 24 blocks. Not for what stands in a dungeon, that is put there on purpose. */
    public static boolean safe(ServerLevel level, BlockPos pos) {
        return shines(level, pos, Content.integer(Design.section("travel"), "safe", 24));
    }

    /** Right beside a lit lamp, where the wind, the cold and the cannons of a world leave one alone. */
    public static boolean shelter(ServerPlayer p) {
        return shines(p.serverLevel(), p.blockPosition(), 7);
    }

    private static boolean shines(ServerLevel level, BlockPos pos, double r) {
        String ns = Worldkeepers.ns(level);
        BlockPos at = awake(ns, pos);
        for (Lamp l : of(level.getServer()).lamps) if (l.lit && l.ns.equals(ns) && l.pos.closerThan(at, r)) return true;
        return false;
    }

    // ------------------------------------------------------------ where they stand

    /** Sites are called "museum:rotunda", what stands many times "firstmark/cellar@3,-1". */
    private static void mark(ServerLevel level, String arg, BlockPos at, WorldSystem.Site site) {
        String ns = Worldkeepers.ns(level), path = site.id().replaceFirst("^[^:/]*[:/]", "").replaceFirst("@.*$", "");
        BlockPos pos = awake(ns, at);
        boolean town = arg.equals("big") || arg.isEmpty() && path.equals(Content.str(Content.world(ns), "arrival", "").replaceFirst("^.*:", ""));
        JsonObject place = town ? Content.objects(Design.world(ns), "places").stream().filter(p -> Content.str(p, "kind", "").equals("town")).findFirst().orElse(new JsonObject()) : place(ns, arg.isEmpty() ? path : arg);
        town |= Content.str(place, "kind", "").equals("town");
        List<Lamp> all = of(level.getServer()).lamps;
        Lamp l = all.stream().filter(o -> o.ns.equals(ns) && o.owner == null && o.pos.closerThan(pos, 6)).findFirst().orElse(null);
        Lamp old = !town ? null : all.stream().filter(o -> o.big && o.ns.equals(ns)).findFirst().orElse(null);
        if (l == null && old != null && ns.equals("last_migration")) {
            // This town walks, and its lamp with it.
            l = old;
            l.pos = pos;
            l.built = l.bright = 0;
        } else if (l == null) {
            l = new Lamp();
            l.ns = ns;
            l.pos = pos;
            l.big = town && old == null;
            l.name = Content.str(place, "name", Content.str(site.json(), "name", ""));
            if (l.name.isEmpty()) l.name = look(ns);
            all.add(l);
        }
        l.turn = site.rotation().ordinal();
        if (whole(level, at)) build(level, l, at);
        changed(level.getServer());
    }

    /** The place of the plan with this id, or the one a building is named after: "cellar_entrance" belongs to "cellar". Empty when there is none. */
    static JsonObject place(String ns, String id) {
        JsonObject best = new JsonObject();
        for (JsonObject p : Content.objects(Design.world(ns), "places")) {
            String is = Content.str(p, "id", "-");
            if ((id.equals(is) || id.startsWith(is + "_")) && is.length() > Content.str(best, "id", "").length()) best = p;
        }
        return best;
    }

    /** "Road House", "Clock Stop" and so on. */
    private static String look(String ns) {
        var s = Content.list(Content.obj(Design.section("travel"), "stops"), ns);
        return s.isEmpty() ? "Waystation" : s.get(0).getAsString();
    }

    private static int bit(String ns, BlockPos at) {
        return at.equals(awake(ns, at)) ? 1 : 2;
    }

    /** The same spot in the waking half of a world that lies twice. */
    private static BlockPos awake(String ns, BlockPos at) {
        int off = WorldSystem.mirror(ns);
        return off > 0 && at.getX() > off / 2 ? at.west(off) : at;
    }

    private static boolean whole(ServerLevel level, BlockPos at) {
        return level.isLoaded(at.offset(-5, 0, -5)) && level.isLoaded(at.offset(5, 0, 5)) && level.isLoaded(at.offset(-5, 0, 5)) && level.isLoaded(at.offset(5, 0, -5));
    }

    private static void build(ServerLevel level, Lamp l, BlockPos at) {
        l.built |= bit(l.ns, at);
        Travel.raise(level, "worldkeepers:stop_" + (Design.world(l.ns).size() == 0 ? "firstmark" : l.ns) + (l.big ? "_big" : ""), at, Rotation.values()[l.turn]);
        if (l.lit) shine(level, l, at);
    }

    /** Every lamp and candle of the building burns from now on. */
    private static void shine(ServerLevel level, Lamp l, BlockPos at) {
        l.bright |= bit(l.ns, at);
        BlockState on = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(LIT)).defaultBlockState();
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-4, -4, -4), at.offset(4, 13, 4))) {
            BlockState s = level.getBlockState(p);
            if (id(s).equals(COLD)) level.setBlock(p.immutable(), on, 3);
            else if (s.getBlock() instanceof CandleBlock && !s.getValue(CandleBlock.LIT)) level.setBlock(p.immutable(), s.setValue(CandleBlock.LIT, true), 3);
            else continue;
            level.sendParticles(ParticleTypes.FLAME, p.getX() + .5, p.getY() + .7, p.getZ() + .5, 12, .3, .3, .3, .03);
        }
    }

    /** The Waystation this lamp block belongs to, or the Home Lamp it is. Null for a lamp nobody has noticed yet. */
    private static Lamp at(ServerLevel level, BlockPos block) {
        String ns = Worldkeepers.ns(level);
        BlockPos pos = awake(ns, block);
        boolean home = id(level.getBlockState(block)).equals(HOME);
        Lamp best = null;
        for (Lamp l : of(level.getServer()).lamps) if (l.ns.equals(ns) && l.owner != null == home && (home ? l.pos.equals(pos) && l.built == bit(ns, block) : l.pos.closerThan(pos, 14)) && (best == null || l.pos.distSqr(pos) < best.pos.distSqr(pos))) best = l;
        return best;
    }

    // ------------------------------------------------------------ hands

    private static void light(ServerPlayer p, BlockPos pos) {
        ServerLevel level = p.serverLevel();
        String ns = Worldkeepers.ns(level);
        if (ns.isEmpty()) return;
        int torch = p.hasInfiniteMaterials() ? -1 : p.getInventory().findSlotMatchingItem(new ItemStack(Items.TORCH));
        if (!p.hasInfiniteMaterials()) {
            ItemStack stack = p.getOffhandItem().is(Items.TORCH) ? p.getOffhandItem() : torch < 0 ? ItemStack.EMPTY : p.getInventory().getItem(torch);
            if (stack.isEmpty()) {
                p.displayClientMessage(Component.literal("The lamp is out. Light it with a torch."), true);
                Fx.sound(level, Vec3.atCenterOf(pos), Sounds.get("sfx.deny"), .6f, 1);
                return;
            }
            stack.shrink(1);
        }
        Lamp l = at(level, pos);
        if (l == null) l = found(p, pos);
        boolean news = !l.lit;
        l.lit = true;
        if (l.by.isEmpty()) l.by = p.getGameProfile().getName();
        BlockPos at = bit(ns, pos) == 2 ? l.pos.east(WorldSystem.mirror(ns)) : l.pos;
        shine(level, l, at);
        BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse(LIT)).ifPresent(b -> level.setBlock(pos, b.defaultBlockState(), 3));
        Fx.sound(level, Vec3.atCenterOf(pos), Sounds.get("sfx.fire"), 1, 1);
        if (ns.equals("false_heaven")) level.playSound(null, pos, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 3, 1);
        Fx.ring(level, ParticleTypes.END_ROD, Vec3.atBottomCenterOf(at).add(0, .2, 0), RING, 40);
        used(p, l);
        for (ServerPlayer o : p.server.getPlayerList().getPlayers()) {
            if (o == p || o.level() == level && o.blockPosition().closerThan(pos, 24)) Hooks.signal(o, "lamp:" + ns);
            if (news) o.sendSystemMessage(Component.literal((o == p ? "You lit" : p.getGameProfile().getName() + " lit") + " the Waystation: " + l.name + (o == p ? ". Click it to travel." : ".")).withColor(0xFFD27A));
        }
        changed(p.server);
    }

    /** A lamp that no mark has put there. Its building stands already. */
    private static Lamp found(ServerPlayer p, BlockPos pos) {
        WorldSystem.Site site = WorldSystem.siteAt(p.serverLevel(), pos, 2);
        Lamp l = new Lamp();
        l.ns = Worldkeepers.ns(p.level());
        l.pos = awake(l.ns, pos);
        l.name = site == null ? "" : Content.str(site.json(), "name", "");
        if (l.name.isEmpty()) l.name = look(l.ns);
        l.turn = turn(p);
        l.built = 3;
        of(p.server).lamps.add(l);
        return l;
    }

    /** So that the front looks at the player. */
    private static int turn(ServerPlayer p) {
        Direction to = p.getDirection().getOpposite();
        for (Rotation r : Rotation.values()) if (r.rotate(Direction.SOUTH) == to) return r.ordinal();
        return 0;
    }

    private static void open(ServerPlayer p, BlockPos pos) {
        String ns = Worldkeepers.ns(p.level());
        if (ns.isEmpty()) return;
        Lamp l = at(p.serverLevel(), pos);
        if (l == null) {
            l = found(p, pos);
            l.lit = true;
            changed(p.server);
        }
        used(p, l);
        Hooks.signal(p, "lamp:" + ns);
        if (p.getUUID().equals(l.owner) && p.isShiftKeyDown()) name(p, l);
        else choose(p, l.key(), l.big);
    }

    /** The map opens. from: the lamp, or "stone". */
    private static void choose(ServerPlayer p, String from, boolean big) {
        CompoundTag t = new CompoundTag();
        t.putString("from", from);
        t.putBoolean("big", big);
        tell(p);
        Fx.send(p, new TravelNet.News("open", t));
    }

    private static void put(ServerPlayer p, ItemStack stack, BlockPos at) {
        ServerLevel level = p.serverLevel();
        String ns = Worldkeepers.ns(level);
        BlockState s = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(HOME)).defaultBlockState();
        if (ns.isEmpty() || !level.getBlockState(at).canBeReplaced() || !p.mayUseItemAt(at, Direction.UP, stack) || !level.mayInteract(p, at) || !level.isUnobstructed(s, at, net.minecraft.world.phys.shapes.CollisionContext.of(p))) {
            p.displayClientMessage(Component.literal(ns.isEmpty() ? "It won't burn here." : "There is no room for it here."), true);
            return;
        }
        level.setBlock(at, s, 3);
        level.playSound(null, at, SoundEvents.LANTERN_PLACE, SoundSource.BLOCKS, 1, 1);
        if (!p.hasInfiniteMaterials()) stack.shrink(1);
        Lamp l = new Lamp();
        l.ns = ns;
        l.pos = awake(ns, at);
        l.owner = p.getUUID();
        l.by = p.getGameProfile().getName();
        l.name = clean("Home of " + l.by);
        l.turn = turn(p);
        l.lit = true;
        l.built = l.bright = bit(ns, at);
        of(p.server).lamps.add(l);
        used(p, l);
        changed(p.server);
        name(p, l);
    }

    private static void name(ServerPlayer p, Lamp l) {
        CompoundTag t = new CompoundTag();
        t.putString("key", l.key());
        t.putString("n", l.name);
        Fx.send(p, new TravelNet.News("name", t));
    }

    static String clean(String name) {
        String s = net.minecraft.util.StringUtil.filterText(name).trim();
        return s.length() > 24 ? s.substring(0, 24) : s;
    }

    private static void used(ServerPlayer p, Lamp l) {
        Keeper.of(p).sub("travel").putString("last", l.key());
    }

    private static Lamp find(MinecraftServer server, String key) {
        for (Lamp l : of(server).lamps) if (l.key().equals(key)) return l;
        return null;
    }

    /** What a client wants. Public for tests. */
    public static void ask(ServerPlayer p, String what, CompoundTag tag) {
        if (what.equals("name")) {
            Lamp l = find(p.server, tag.getString("key"));
            String name = clean(tag.getString("n"));
            if (l == null || name.isEmpty() || !p.getUUID().equals(l.owner)) return;
            l.name = name;
            changed(p.server);
            return;
        }
        travel(p, tag.getString("from"), tag.getString("to"));
    }

    // ------------------------------------------------------------ off

    /** from: the key of the lamp one stands at, or "stone". */
    private static void travel(ServerPlayer p, String from, String to) {
        Lamp a = find(p.server, from), b = find(p.server, to);
        String ns = Worldkeepers.ns(p.level());
        ItemStack stone = !from.equals("stone") ? ItemStack.EMPTY : id(p.getMainHandItem()).equals(STONE) ? p.getMainHandItem() : p.getOffhandItem();
        String no = b == null || !b.lit || !Portals.been(p, b.ns) ? "That lamp is dark."
                : from.equals("stone") ? !id(stone).equals(STONE) ? "Hold the Travel Stone in your hand." : !b.ns.equals(ns) ? "The Travel Stone only reaches lamps in this world." : null
                : a == null || !a.lit || !beside(p, a, RING + 3) ? "Stand beside the lamp." : a == b ? "You are here already." : !a.ns.equals(b.ns) && !(a.big && b.big) ? "Only the big lamp of a town reaches other worlds." : null;
        if (no != null) {
            p.displayClientMessage(Component.literal(no), true);
            return;
        }
        Travel.hold(p, stone, () -> off(p, a, to));
    }

    private static boolean beside(ServerPlayer p, Lamp l, double r) {
        BlockPos at = awake(l.ns, p.blockPosition());
        return Worldkeepers.ns(p.level()).equals(l.ns) && Math.hypot(at.getX() - l.pos.getX(), at.getZ() - l.pos.getZ()) <= r && Math.abs(at.getY() - l.pos.getY()) < 8;
    }

    /** a: the lamp whose ring of light takes everybody along, or null. */
    private static void off(ServerPlayer p, Lamp a, String to) {
        Lamp b = find(p.server, to);
        if (b == null || a != null && !beside(p, a, RING + 3)) return;
        List<ServerPlayer> all = new ArrayList<>(List.of(p));
        List<Animal> animals = List.of();
        if (a != null) {
            for (ServerPlayer o : p.serverLevel().players()) {
                if (o == p || !o.isAlive() || o.isSpectator() || !beside(o, a, RING)) continue;
                if (Portals.been(o, b.ns)) all.add(o);
                else o.displayClientMessage(Component.literal("You haven't been in that world yet. Go through its portal first."), true);
            }
            AABB ring = AABB.ofSize(Vec3.atCenterOf(p.blockPosition()), 2 * RING + 6, 8, 2 * RING + 6);
            animals = p.serverLevel().getEntitiesOfClass(Animal.class, ring, e -> Math.hypot(awake(a.ns, e.blockPosition()).getX() - a.pos.getX(), e.getZ() - a.pos.getZ()) <= RING && !(e instanceof TamableAnimal t && t.isOrderedToSit()));
        }
        for (ServerPlayer o : all) {
            Travel.go(o, level(p.server, b), arrival(o, b), Rotation.values()[b.turn].rotate(Direction.SOUTH).getOpposite().toYRot(), o == p ? animals : List.of());
            used(o, b);
        }
    }

    private static ServerLevel level(MinecraftServer server, Lamp l) {
        return Worldkeepers.level(server, l.ns);
    }

    /** A few steps before the building, in the half of the world where the player is now. A Home Lamp has only one. */
    private static BlockPos arrival(ServerPlayer p, Lamp l) {
        BlockPos at = l.pos.relative(Rotation.values()[l.turn].rotate(Direction.SOUTH), l.owner == null ? 3 : 1);
        boolean other = l.owner != null ? l.built == 2 : Worldkeepers.ns(p.level()).equals(l.ns) && bit(l.ns, p.blockPosition()) == 2;
        return other ? at.east(WorldSystem.mirror(l.ns)) : at;
    }

    /** Back to the lamp this player used last. False when there is none, or they stand beside it. */
    public static boolean last(ServerPlayer p) {
        Lamp l = find(p.server, Keeper.of(p).sub("travel").getString("last"));
        if (l == null || !l.lit || beside(p, l, 12)) return false;
        Travel.go(p, level(p.server, l), arrival(p, l), Rotation.values()[l.turn].rotate(Direction.SOUTH).getOpposite().toYRot(), List.of());
        return true;
    }

    // ------------------------------------------------------------ every second

    private static void look(ServerPlayer p, boolean second) {
        ServerLevel level = p.serverLevel();
        String ns = Worldkeepers.ns(level);
        if (ns.equals("borrowed_moon") || p.getAttribute(Attributes.GRAVITY).hasModifier(WEIGHT)) weigh(p, ns.equals("borrowed_moon") && shelter(p));
        if (!second) return;
        Pins.look(p);
        if (ns.isEmpty()) return;
        int off = bit(ns, p.blockPosition()) == 2 ? WorldSystem.mirror(ns) : 0, side = off > 0 ? 2 : 1;
        BlockPos me = p.blockPosition().west(off);
        boolean news = false;
        for (Lamp l : List.copyOf(of(p.server).lamps)) {
            if (!l.ns.equals(ns) || !l.pos.closerThan(me, 80)) continue;
            BlockPos at = l.pos.east(off);
            if (!whole(level, at)) continue;
            if (l.owner != null) {
                if (l.built == side && !id(level.getBlockState(at)).equals(HOME)) news |= of(p.server).lamps.remove(l);
                continue;
            }
            if ((l.built & side) == 0) build(level, l, at);
            else if (l.lit && (l.bright & side) == 0) shine(level, l, at);
            else {
                // One hears a Clock Stop from far away.
                if (l.lit && ns.equals("museum") && level.getGameTime() / 20 % 2 == 0) p.playNotifySound(Sounds.get("sfx.clock_tick"), SoundSource.BLOCKS, (float) Math.max(.05, .8 - Math.sqrt(l.pos.distSqr(me)) / 100), 1);
                continue;
            }
            of(p.server).setDirty();
        }
        if (news) changed(p.server);
    }

    /** Beside a Street Lamp everybody is as heavy as at home. */
    private static void weigh(ServerPlayer p, boolean home) {
        if (home) p.removeEffect(MobEffects.LEVITATION);
        for (Holder<Attribute> a : List.of(Attributes.GRAVITY, Attributes.JUMP_STRENGTH)) {
            AttributeInstance is = p.getAttribute(a);
            if (is == null) continue;
            is.removeModifier(WEIGHT);
            double now = is.getValue();
            if (home && now != 0 && Math.abs(now - is.getBaseValue()) > 1e-4) is.addTransientModifier(new AttributeModifier(WEIGHT, is.getBaseValue() / now - 1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    /** Nobody shoots at a white flag. The warmth of a Stove Stop is in worlds/BuriedSun. */
    private static boolean spared(ServerPlayer p, DamageSource src) {
        return Worldkeepers.ns(p.level()).equals("seventh_expedition") && (src.is(DamageTypeTags.IS_EXPLOSION) || src.is(DamageTypeTags.IS_PROJECTILE)) && shelter(p);
    }

    // ------------------------------------------------------------ telling

    private static void changed(MinecraftServer server) {
        of(server).setDirty();
        server.getPlayerList().getPlayers().forEach(Waystations::tell);
    }

    /** Lit and dark ones, of the worlds this player knows. */
    private static void tell(ServerPlayer p) {
        ListTag all = new ListTag();
        for (Lamp l : of(p.server).lamps) {
            if (!Portals.been(p, l.ns)) continue;
            CompoundTag t = write(l);
            t.putString("key", l.key());
            t.putBoolean("home", l.owner != null);
            all.add(t);
        }
        CompoundTag out = new CompoundTag();
        out.put("all", all);
        Fx.send(p, new TravelNet.News("lamps", out));
    }

    private static CompoundTag write(Lamp l) {
        CompoundTag t = new CompoundTag();
        t.putString("ns", l.ns);
        t.putString("n", l.name);
        t.putString("by", l.by);
        t.putInt("x", l.pos.getX());
        t.putInt("y", l.pos.getY());
        t.putInt("z", l.pos.getZ());
        t.putBoolean("big", l.big);
        t.putBoolean("lit", l.lit);
        return t;
    }

    private static String id(BlockState s) {
        return BuiltInRegistries.BLOCK.getKey(s.getBlock()).toString();
    }

    private static String id(ItemStack s) {
        return s.isEmpty() ? "" : BuiltInRegistries.ITEM.getKey(s.getItem()).toString();
    }

    // ------------------------------------------------------------ the list

    private static final SavedData.Factory<Store> FACTORY = new SavedData.Factory<>(Store::new, Store::read, null);

    private static Store of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "worldkeepers_waystations");
    }

    private static final class Store extends SavedData {
        final List<Lamp> lamps = new ArrayList<>();

        private static Store read(CompoundTag tag, HolderLookup.Provider lookup) {
            Store s = new Store();
            for (Tag o : tag.getList("lamps", Tag.TAG_COMPOUND)) {
                CompoundTag t = (CompoundTag) o;
                Lamp l = new Lamp();
                l.ns = t.getString("ns");
                l.name = t.getString("n");
                l.by = t.getString("by");
                l.pos = new BlockPos(t.getInt("x"), t.getInt("y"), t.getInt("z"));
                l.big = t.getBoolean("big");
                l.lit = t.getBoolean("lit");
                l.turn = t.getInt("turn") & 3;
                l.built = t.getInt("built");
                l.bright = t.getInt("bright");
                if (t.hasUUID("owner")) l.owner = t.getUUID("owner");
                s.lamps.add(l);
            }
            return s;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
            ListTag all = new ListTag();
            for (Lamp l : lamps) {
                CompoundTag t = write(l);
                t.putInt("turn", l.turn);
                t.putInt("built", l.built);
                t.putInt("bright", l.bright);
                if (l.owner != null) t.putUUID("owner", l.owner);
                all.add(t);
            }
            tag.put("lamps", all);
            return tag;
        }
    }
}
