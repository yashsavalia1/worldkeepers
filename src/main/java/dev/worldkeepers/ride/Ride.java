package dev.worldkeepers.ride;

import dev.emi.trinkets.api.SlotReference;
import dev.emi.trinkets.api.Trinket;
import dev.emi.trinkets.api.TrinketEnums;
import dev.emi.trinkets.api.TrinketsApi;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.combat.Accessories;
import dev.worldkeepers.combat.CombatSystem;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mixin.skills.RideConnection;
import dev.worldkeepers.mixin.skills.RideJumping;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.skills.SkillHooks;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.event.registry.FabricRegistry;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** Everything a body can do besides walking: roll, slide, climb, glide, swing, ride. Saved in the Keeper under "ride". There "glider" and "hook" say what is worn, nothing else sets them. */
public final class Ride {
    static final class Rider {
        String mode = "";
        int level, target, tuck, dodged = -99, calm, jumped = -99, warmed = -999, loose;
        long rest;
        Vec3 at = Vec3.ZERO;
        Mount mount;
        boolean locked;
    }

    /** key: the place it is worn in, "glider" or "hook". level 1 to 4: paper, silk, storm, Sky Wings. */
    public record Gear(String key, int level) {}

    public static final EntityType<Mount> MOUNT = EntityType.Builder.<Mount>of(Mount::new, MobCategory.MISC).sized(1.5f, 2.8f).clientTrackingRange(8).updateInterval(1).noSave().noSummon().build("mount");
    /** Longest throw of the hook, in blocks. */
    public static final double REACH = 40;
    private static final int REST = 1200;
    /** The name of the key, as the client registers it. */
    public static final String WHISTLE = "Whistle for your animal (hold to choose)";
    private static final Map<String, Gear> GEAR = Map.of("firstmark:glider", new Gear("glider", 1), "worldkeepers:silk_glider", new Gear("glider", 2), "worldkeepers:storm_glider", new Gear("glider", 3), "false_heaven:sky_wings", new Gear("glider", 4), "workshop:grappling_hook", new Gear("hook", 1));
    /** What things in older saves are called now. */
    private static final Map<String, String> RENAMED = Map.of("worldkeepers:silk_canvas", "worldkeepers:silk_glider", "worldkeepers:storm_canvas", "worldkeepers:storm_glider", "worldkeepers:paper_glider", "firstmark:glider", "worldkeepers:hook_line", "workshop:grappling_hook", "worldkeepers:return_stone", "firstmark:return_stone");

    public static final List<String> PLACES = List.of("glider", "hook");
    private static final Map<UUID, Rider> RIDERS = new HashMap<>();
    private static int time;

    private Ride() {}

    static Rider of(ServerPlayer p) {
        return RIDERS.computeIfAbsent(p.getUUID(), k -> new Rider());
    }

    public static void init() {
        RideNet.init();
        RENAMED.forEach((old, now) -> ((FabricRegistry) BuiltInRegistries.ITEM).addAlias(ResourceLocation.parse(old), ResourceLocation.parse(now)));
        Registry.register(BuiltInRegistries.ENTITY_TYPE, Worldkeepers.id("mount"), MOUNT);
        FabricDefaultAttributeRegistry.register(MOUNT, Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 100).add(Attributes.MOVEMENT_SPEED, .3).add(Attributes.STEP_HEIGHT, 1.6).add(Attributes.KNOCKBACK_RESISTANCE, 1));
        for (String id : GEAR.keySet()) TrinketsApi.registerTrinket(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)), new Trinket() {
            @Override
            public TrinketEnums.DropRule getDropRule(ItemStack stack, SlotReference ref, LivingEntity who) {
                return TrinketEnums.DropRule.KEEP;
            }
        });
        UseItemCallback.EVENT.register((who, level, hand) -> {
            ItemStack stack = who.getItemInHand(hand);
            Gear g = gear(stack);
            if (g == null || who.isSpectator()) return InteractionResultHolder.pass(stack);
            if (!(who instanceof ServerPlayer p)) return InteractionResultHolder.success(stack);
            if (belt(p).getInt(g.key) >= g.level) p.displayClientMessage(Component.literal("You already wear one."), true);
            else {
                belt(p).remove("off_" + g.key);
                // The click still has the stack in its hand, and would wipe what comes back to the bag.
                Sched.in(1, () -> wear(p));
            }
            return InteractionResultHolder.success(stack);
        });
        ServerPlayNetworking.registerGlobalReceiver(RideNet.Do.TYPE, (d, ctx) -> act(ctx.player(), d));
        ServerLivingEntityEvents.ALLOW_DAMAGE.register(Ride::allow);
        Hooks.onSignal((p, id, n) -> {
            if (id.startsWith("won:")) won(p, id.substring(4));
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            time++;
            for (ServerPlayer p : List.copyOf(server.getPlayerList().getPlayers())) if (p.isAlive() && !p.isSpectator()) tick(p);
        });
        ServerPlayConnectionEvents.DISCONNECT.register((h, server) -> gone(h.player));
        ServerLivingEntityEvents.AFTER_DEATH.register((e, src) -> {
            if (e instanceof ServerPlayer p) gone(p);
        });
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((p, from, to) -> gone(p));
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> RIDERS.clear());
        EntityTrackingEvents.START_TRACKING.register((e, p) -> {
            if (e instanceof ServerPlayer o && RIDERS.containsKey(o.getUUID()) && !of(o).mode.isEmpty()) Fx.send(p, pose(o));
        });
    }

    private static void gone(ServerPlayer p) {
        Rider r = RIDERS.remove(p.getUUID());
        if (r != null && r.mount != null) r.mount.home(null);
    }

    // --- for others ---------------------------------------------------------------------------------------------------

    /** Whether a passenger holds the jump key. */
    public static boolean jumps(ServerPlayer p) {
        return p.isPassenger() && ((RideJumping) p).wk$jumping();
    }

    /** While on, sneaking does not dismount. Ends by itself with the ride. */
    public static void lock(ServerPlayer p, boolean on) {
        of(p).locked = on;
    }

    public static boolean locked(Player p) {
        return p instanceof ServerPlayer s && RIDERS.containsKey(s.getUUID()) && of(s).locked;
    }

    /** glide, roll, slide, hang, swing or "". */
    public static String mode(ServerPlayer p) {
        return RIDERS.containsKey(p.getUUID()) ? of(p).mode : "";
    }

    public static boolean owns(ServerPlayer p, Kind kind) {
        return belt(p).getCompound("mounts").getBoolean(kind.id);
    }

    private static CompoundTag belt(ServerPlayer p) {
        return Keeper.of(p).sub("ride");
    }

    // --- getting things -----------------------------------------------------------------------------------------------

    /** Null for everything that is no glider and no hook. */
    public static Gear gear(ItemStack s) {
        var id = s.isEmpty() ? null : BuiltInRegistries.ITEM.getKey(s.getItem());
        return id == null ? null : GEAR.get(id.toString());
    }

    public static ItemStack item(String key, int level) {
        for (var e : GEAR.entrySet()) if (e.getValue().equals(new Gear(key, level))) return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(e.getKey())));
        return ItemStack.EMPTY;
    }

    /** Puts it on, once. Whoever had one as good already gets nothing. */
    public static void learn(ServerPlayer p, String key, int level) {
        ItemStack now = Accessories.tool(p, key);
        if (now == null) return;
        wear(p);
        if (belt(p).getInt("given_" + key) >= level) return;
        swap(p, key, item(key, level));
        wear(p);
    }

    private static void swap(ServerPlayer p, String key, ItemStack next) {
        ItemStack old = Accessories.tool(p, key).copy();
        Accessories.tool(p, key, next);
        if (!old.isEmpty()) p.getInventory().placeItemBackInInventory(old);
        Fx.sound(p.level(), p.position(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), 1, 1.2f);
    }

    /** The best one in the bag goes into its place, and what is worn decides what works. */
    private static void wear(ServerPlayer p) {
        CompoundTag b = belt(p);
        for (String key : PLACES) {
            ItemStack now = Accessories.tool(p, key);
            if (now == null) return;
            // Characters from before 0.2.9 had both without an item.
            if (!b.getBoolean("worn_" + key)) {
                b.putBoolean("worn_" + key, true);
                int had = Math.min(b.getInt(key), key.equals("hook") ? 1 : 3);
                if (had > 0 && now.isEmpty()) Accessories.tool(p, key, now = item(key, had));
                b.putInt("given_" + key, had);
                Keeper.of(p).sync();
            }
            int level = gear(now) == null ? 0 : gear(now).level, best = 0, at = -1;
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
                Gear g = gear(p.getInventory().getItem(i));
                if (g == null || !g.key.equals(key) || g.level <= best) continue;
                best = g.level;
                at = i;
            }
            Gear held = gear(p.containerMenu.getCarried());
            boolean near = best > 0 || held != null && held.key.equals(key);
            // Taken off on purpose: it stays off until one is worn again or none is left in the bag.
            if (level == 0 && near && b.getInt(key) > 0) b.putBoolean("off_" + key, true);
            if (level > 0 || !near) b.remove("off_" + key);
            if (best > level && !b.getBoolean("off_" + key)) {
                swap(p, key, p.getInventory().getItem(at).split(1));
                level = best;
            }
            if (b.getInt(key) != level) {
                b.putInt(key, level);
                Keeper.of(p).sync();
            }
            if (level <= b.getInt("given_" + key)) continue;
            b.putInt("given_" + key, level);
            Keeper.of(p).sync();
            news(p);
            Hooks.signal(p, "ride:learned:" + key + (level > 1 ? level : ""));
        }
    }

    public static void learn(ServerPlayer p, Kind kind) {
        CompoundTag b = belt(p);
        CompoundTag mounts = b.getCompound("mounts");
        if (mounts.getBoolean(kind.id)) return;
        mounts.putBoolean(kind.id, true);
        b.put("mounts", mounts);
        b.putString("mount", kind.id);
        Keeper.of(p).sync();
        news(p);
        p.sendSystemMessage(Component.literal("You have an animal to ride now: " + kind.title + ". Press ").append(Component.keybind(WHISTLE)).append(" to call it, and again to send it home. " + kind.move).withColor(0xE8E4DA));
        Hooks.signal(p, "ride:learned:" + kind.id);
    }

    /** The words come from the card on the client, see AbilityCard. */
    private static void news(ServerPlayer p) {
        Fx.sound(p.level(), p.position(), Sounds.get("sfx.secret"), 1, 1);
        Fx.ring(p.serverLevel(), ParticleTypes.END_ROD, p.position().add(0, .3, 0), 1.4, 24);
    }

    /** The boss of a world is beaten: its animal belongs to the player. place: "firstmark/giants_rest". */
    private static void won(ServerPlayer p, String place) {
        for (Kind k : Kind.KEPT) if (place.startsWith(k.world + "/")) for (var o : Content.objects(Design.world(k.world), "places")) {
            if (Content.str(o, "kind", "").equals("boss") && place.equals(k.world + "/" + Content.str(o, "id", ""))) learn(p, k);
        }
    }

    // --- every tick ---------------------------------------------------------------------------------------------------

    private static void tick(ServerPlayer p) {
        Rider r = of(p);
        if (p.tickCount % 10 == 1) wear(p);
        if (r.tuck > 0) r.tuck--;
        if (!p.isPassenger()) r.locked = false;
        if (r.mount != null && r.mount.isRemoved()) r.mount = null;
        // The word comes a moment before the place does, so a grab gets a few ticks. Nothing protects it meanwhile.
        boolean held = !r.mode.equals("hang") || ledge(p);
        if (held) r.loose = 0;
        else if (++r.loose > 5) set(p, "", 0, 0, Vec3.ZERO);
        SkillHooks.attribute(p, Attributes.SAFE_FALL_DISTANCE, "belt", belt(p).getInt("glider") > 0 ? 3 : 0, AttributeModifier.Operation.ADD_VALUE);
        boolean aloft = r.mode.equals("glide") || r.mode.equals("swing") || r.mode.equals("hang") && held;
        if (aloft || r.mount != null && p.getVehicle() == r.mount) r.calm = 30;
        if (r.calm > 0) {
            r.calm--;
            ((RideConnection) p.connection).wk$air(0);
            ((RideConnection) p.connection).wk$vehicleAir(0);
        }
        if (aloft) p.resetFallDistance();
        if (r.mode.equals("glide") && p.tickCount % 2 == 0) {
            Vec3 back = p.position().add(0, 2.1, 0).subtract(p.getLookAngle().multiply(1.2, 0, 1.2)), side = Vec3.directionFromRotation(0, p.getYRot() + 90).scale(1.7);
            for (int s = -1; s <= 1; s += 2) p.serverLevel().sendParticles(r.level > 3 ? ParticleTypes.END_ROD : r.level > 2 ? ParticleTypes.ELECTRIC_SPARK : r.level > 1 ? ParticleTypes.WAX_ON : ParticleTypes.WHITE_ASH, back.x + side.x * s, back.y, back.z + side.z * s, 1, .03, .03, .03, 0);
        }
        // The client forgot to say so, or is gone in the head.
        if (aloft && p.onGround() && p.tickCount % 10 == 0) set(p, "", 0, 0, Vec3.ZERO);
    }

    // --- what the server can see for itself ---------------------------------------------------------------------------
    // All of it is looser than the client's own tests, because the client is a moment ahead.

    /** Nothing underfoot, something beside, and room to get up and over it. */
    private static boolean ledge(ServerPlayer p) {
        AABB b = p.getBoundingBox();
        if (!p.level().noCollision(p, b.expandTowards(0, -.25, 0))) return false;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            double x = d.getStepX() * .6, z = d.getStepZ() * .6;
            if (p.level().noCollision(p, b.expandTowards(x, 0, z).expandTowards(0, .6, 0))) continue;
            for (double h = .4; h <= 3; h += .2) if (p.level().noCollision(p, b.move(x, h, z))) return true;
        }
        return false;
    }

    /** away: flat, one long, pointing from the wall. */
    private static boolean wall(ServerPlayer p, Vec3 away) {
        if (Math.abs(away.y) > .01 || Math.abs(away.lengthSqr() - 1) > .01) return false;
        return !p.level().noCollision(p, p.getBoundingBox().deflate(0, .3, 0).expandTowards(away.scale(-.7)));
    }

    /** How hard the air rises here: fire, lava, embers, a hot stove, up to 26 blocks below, in a column three wide. */
    public static double warmth(Entity p) {
        BlockPos.MutableBlockPos c = new BlockPos.MutableBlockPos();
        for (int[] o : new int[][]{{0, 0}, {1, 1}, {-1, 1}, {1, -1}, {-1, -1}}) {
            for (int y = 0; y < 26; y++) {
                c.set(p.getBlockX() + o[0], p.getBlockY() - y, p.getBlockZ() + o[1]);
                if (!p.level().isLoaded(c)) break;
                BlockState s = p.level().getBlockState(c);
                if (s.isAir()) continue;
                if (hot(s)) return .115 - y * .0022;
                if (s.isCollisionShapeFullBlock(p.level(), c)) break;
            }
        }
        for (Mount m : p.level().getEntitiesOfClass(Mount.class, p.getBoundingBox().expandTowards(0, -20, 0).inflate(1.5, 0, 1.5))) if (m.kind() == Kind.STOVE) return .1;
        return 0;
    }

    private static boolean hot(BlockState s) {
        if (s.is(Blocks.LAVA) || s.is(Blocks.MAGMA_BLOCK) || s.getBlock() instanceof BaseFireBlock) return true;
        if (s.getBlock() instanceof CampfireBlock) return s.getValue(CampfireBlock.LIT);
        if (s.getBlock() instanceof AbstractFurnaceBlock) return s.getValue(BlockStateProperties.LIT);
        var id = BuiltInRegistries.BLOCK.getKey(s.getBlock());
        return !id.getNamespace().equals("minecraft") && id.getPath().matches(".*(ember|lava|molten|furnace|brazier|vent|steam|hot_|heat|magma|bonfire|hearth|geyser|sunstream|sunfall|lamp_core|lamp_shell).*");
    }

    private static int tint(ServerPlayer p) {
        return belt(p).contains("tint") ? belt(p).getInt("tint") : 0xC0563A;
    }

    private static RideNet.Pose pose(ServerPlayer p) {
        Rider r = of(p);
        return new RideNet.Pose(p.getId(), r.mode, r.level, tint(p), r.target, r.at);
    }

    private static void set(ServerPlayer p, String mode, int level, int target, Vec3 at) {
        Rider r = RIDERS.get(p.getUUID());
        if (r == null) return;
        r.mode = mode;
        r.level = level;
        r.target = target;
        r.at = at;
        RideNet.Pose pose = pose(p);
        for (ServerPlayer o : PlayerLookup.tracking(p)) if (o != p) Fx.send(o, pose);
    }

    /** Everybody but the one who did it, who has heard it already. */
    private static void sound(ServerPlayer p, String id, float volume, float pitch) {
        p.level().playSound(p, p.getX(), p.getY(), p.getZ(), Sounds.get(id), SoundSource.PLAYERS, volume, pitch);
    }

    // --- what the client did ------------------------------------------------------------------------------------------

    /** Public for tests. */
    public static void act(ServerPlayer p, RideNet.Do d) {
        if (!p.isAlive() || p.isSpectator() || !finite(d.at())) return;
        Rider r = of(p);
        ServerLevel level = p.serverLevel();
        switch (d.what()) {
            case "dodge" -> {
                if (time - r.dodged < 14 || p.isPassenger()) return;
                r.dodged = time;
                r.tuck = 16;
                // As long as the roll, plus what the line eats.
                SkillHooks.untouchable(p, 8 + Math.min(6, p.connection.latency() / 40));
                // The client says where to, never how far.
                Vec3 from = p.position(), dir = d.at().multiply(1, 0, 1).normalize();
                CombatSystem.LISTENERS.forEach(l -> l.dashed(p, from, from.add(dir.scale(3))));
                level.sendParticles(ParticleTypes.POOF, from.x, from.y + .2, from.z, 6, .2, .05, .2, .02);
                sound(p, "sfx.dodge", .8f, 1);
                set(p, "roll", 0, 0, dir);
                Hooks.signal(p, "ride:dodge");
                if (belt(p).getBoolean("rolled")) return;
                belt(p).putBoolean("rolled", true);
                p.sendSystemMessage(Component.literal("Marta Hask throws horseshoes at her apprentices. The ones who stay have learned to roll.").withColor(0xE8E4DA));
            }
            case "mode" -> {
                switch (d.arg()) {
                    case "" -> set(p, "", 0, 0, Vec3.ZERO);
                    case "glide" -> {
                        if (belt(p).getInt("glider") < 1) return;
                        set(p, "glide", belt(p).getInt("glider"), 0, Vec3.ZERO);
                        sound(p, "sfx.paper", 1, .8f);
                        Hooks.signal(p, "ride:glide");
                    }
                    case "slide", "hang" -> {
                        set(p, d.arg(), 0, 0, d.at());
                        sound(p, d.arg().equals("hang") ? "sfx.grab" : "sfx.whoosh", .5f, 1.3f);
                        if (d.arg().equals("slide")) Hooks.signal(p, "ride:slide");
                        else if (ledge(p)) Hooks.signal(p, "ride:ledge");
                    }
                    default -> {}
                }
            }
            case "flap" -> {
                if (!r.mode.equals("glide")) return;
                sound(p, "sfx.whoosh", .8f, .8f);
                level.sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY() + 2, p.getZ(), 14, .9, .1, .9, .05);
            }
            case "updraft" -> {
                // The client says it once in ten seconds.
                if (!r.mode.equals("glide") || p.onGround() || time - r.warmed < 150 || warmth(p) <= 0) return;
                r.warmed = time;
                Hooks.signal(p, "ride:updraft");
            }
            case "wall" -> {
                if (p.onGround() || p.isPassenger() || time - r.jumped < 3 || !wall(p, d.at())) return;
                r.jumped = time;
                p.resetFallDistance();
                level.sendParticles(ParticleTypes.CLOUD, p.getX() - d.at().x * .4, p.getY() + .4, p.getZ() - d.at().z * .4, 6, .1, .1, .1, .03);
                sound(p, "sfx.hit_soft", .8f, 1.4f);
                Hooks.signal(p, "ride:walljump");
            }
            case "hook" -> hook(p, r, d);
            case "whistle" -> whistle(p, r);
            case "seen" -> {
                if (belt(p).getCompound("cards").size() > 200) return;
                CompoundTag cards = belt(p).getCompound("cards");
                cards.putBoolean(d.arg(), true);
                belt(p).put("cards", cards);
                Keeper.of(p).sync();
            }
            case "choose" -> {
                Kind k = Kind.of(d.arg());
                if (!owns(p, k)) return;
                belt(p).putString("mount", k.id);
                Keeper.of(p).sync();
                if (r.mount != null) r.mount.home(null);
                if (d.n() == 1) call(p, r, k);
            }
            case "tint" -> {
                belt(p).putInt("tint", d.n() & 0xFFFFFF);
                Keeper.of(p).sync();
                if (r.mount != null) r.mount.tint(d.n() & 0xFFFFFF);
            }
            case "act" -> {
                if (r.mount != null && p.getVehicle() == r.mount) r.mount.acts(d.n() != 0);
            }
            case "move" -> {
                if (r.mount == null || p.getVehicle() != r.mount) return;
                r.mount.move(p, Mth.clamp(d.n(), 0, 100));
                Hooks.signal(p, "ride:move");
            }
            default -> {}
        }
    }

    private static boolean finite(Vec3 v) {
        return Double.isFinite(v.x) && Double.isFinite(v.y) && Double.isFinite(v.z);
    }

    // --- the hook -----------------------------------------------------------------------------------------------------

    /** Whom the hook may hold: no players, no people, no pets. The same answer on both sides. */
    public static boolean holds(Entity e) {
        return e instanceof LivingEntity l && l.isAlive() && !(e instanceof Player) && !(e instanceof Mount) && !(e instanceof dev.worldkeepers.mob.WkNpc) && !(e instanceof net.minecraft.world.entity.npc.AbstractVillager) && !(e instanceof OwnableEntity o && o.getOwnerUUID() != null) && !(e instanceof net.minecraft.world.entity.decoration.ArmorStand);
    }

    /** Too much to be pulled: then you go there. */
    public static boolean heavy(Entity e) {
        return e instanceof LivingEntity l && (SkillHooks.tough(l) || l.getBbWidth() * l.getBbHeight() > 3.4);
    }

    private static void hook(ServerPlayer p, Rider r, RideNet.Do d) {
        if (belt(p).getInt("hook") < 1 || d.at().distanceTo(p.position()) > REACH + 6) return;
        ServerLevel level = p.serverLevel();
        Entity e = d.n() == 0 ? null : level.getEntity(d.n());
        if (d.n() != 0 && (e == null || !holds(e) || !Hooks.mayHurt(p, e) || e.distanceTo(p) > REACH + 6)) return;
        set(p, "swing", 1, d.n(), d.at());
        sound(p, "sfx.dash", .7f, 1.5f);
        level.playSound(null, d.at().x, d.at().y, d.at().z, e == null ? SoundEvents.CHAIN_PLACE : SoundEvents.TRIDENT_HIT, SoundSource.PLAYERS, 1, 1.2f);
        Hooks.signal(p, "ride:hook");
        if (!(e instanceof LivingEntity t)) {
            level.sendParticles(ParticleTypes.CRIT, d.at().x, d.at().y, d.at().z, 8, .1, .1, .1, .2);
            return;
        }
        if (heavy(t)) {
            Fx.popup(level, t.position().add(0, t.getBbHeight() + .4, 0), "ON MY WAY", 0xD8C8A0, 1);
            return;
        }
        Vec3 to = p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(1.4)).subtract(t.position());
        double far = to.horizontalDistance();
        Sched.in(3, () -> {
            if (!t.isAlive()) return;
            Fx.launch(t, new Vec3(to.x * .16, .28 + far * .018 + Math.max(0, to.y) * .12, to.z * .16));
            SkillHooks.daze(t, 25);
            Fx.popup(level, t.position().add(0, t.getBbHeight() + .4, 0), "COME HERE!", 0xD8C8A0, 1.1f);
        });
        Sched.in(10, () -> {
            if (p.hasDisconnected() || !p.isAlive() || RIDERS.get(p.getUUID()) != r) return;
            if (r.mode.equals("swing") && r.target == t.getId()) set(p, "", 0, 0, Vec3.ZERO);
        });
    }

    // --- falling ------------------------------------------------------------------------------------------------------

    private static boolean allow(LivingEntity e, DamageSource src, float amount) {
        if (!(e instanceof ServerPlayer p) || !RIDERS.containsKey(p.getUUID())) return true;
        Rider r = of(p);
        if (src.is(DamageTypeTags.IS_FALL)) {
            if (p.getVehicle() instanceof Mount || r.mode.equals("glide") || r.mode.equals("swing")) return false;
            if (r.tuck > 0 && amount < p.getMaxHealth() * 1.5f) {
                r.tuck = 0;
                Fx.popup(p.serverLevel(), p.position().add(0, 2, 0), "TUCK!", 0xE8E4DA, 1.1f);
                Fx.sound(p.level(), p.position(), Sounds.get("sfx.dodge"), 1, .8f);
                return false;
            }
        }
        return true;
    }

    // --- mounts -------------------------------------------------------------------------------------------------------

    /** A boss that is awake. Mounts are for the way there. */
    static boolean boss(ServerLevel level, Vec3 at, Kind kind) {
        // The Runaway House is fought from the back of a Walker.
        return !level.getEntitiesOfClass(WkMob.class, AABB.ofSize(at, 56, 40, 56), m -> Mount.fights(m) && !(kind == Kind.WALKER && m.contentId().equals("last_migration:number_six"))).isEmpty();
    }

    /** The Walker Whistle: one blow calls it, the next sends it home. */
    public static boolean walker(ServerPlayer p) {
        Rider r = of(p);
        Kind out = r.mount == null || r.mount.isRemoved() ? null : r.mount.kind();
        if (out != null) r.mount.home(null);
        if (out == Kind.WALKER) return true;
        if (Worldkeepers.ns(p.level()).equals(Kind.WALKER.world)) return call(p, r, Kind.WALKER);
        no(p, "Walkers only live in the world of the Walking Town.");
        return false;
    }

    /** Whether this player stands in the ring of a boss or miniboss that is fighting. */
    public static boolean fight(ServerPlayer p) {
        return !p.serverLevel().getEntitiesOfClass(WkMob.class, p.getBoundingBox().inflate(64, 32, 64), m -> Mount.fights(m) && m.position().subtract(p.position()).horizontalDistance() < Math.max(28, m.def().arena + 8)).isEmpty();
    }

    /** Whistles for the animal the player rode in the last world. */
    public static void again(ServerPlayer p) {
        if (!p.hasDisconnected() && p.isAlive() && !p.isPassenger()) call(p, of(p), Kind.of(belt(p).getString("mount")));
    }

    static void rest(ServerPlayer p, Kind kind) {
        if (p != null) of(p).rest = p.server.overworld().getGameTime() + REST;
    }

    private static void whistle(ServerPlayer p, Rider r) {
        if (r.mount != null && !r.mount.isRemoved()) {
            sound(p, "sfx.whistle", .8f, .8f);
            r.mount.home(null);
            return;
        }
        call(p, r, Kind.of(belt(p).getString("mount")));
    }

    private static void no(ServerPlayer p, String why) {
        p.displayClientMessage(Component.literal(why), true);
        Fx.sound(p.level(), p.position(), Sounds.get("sfx.deny"), .5f, 1);
    }

    /** True when it came and the player sits on it. */
    static boolean call(ServerPlayer p, Rider r, Kind kind) {
        ServerLevel level = p.serverLevel();
        long left = r.rest - p.server.overworld().getGameTime();
        String why = kind != Kind.WALKER && !owns(p, kind) ? "You have no animal to ride yet. Beat the last boss of a world."
                : left > 0 && left <= REST ? kind.title + " is resting. " + (left / 20 + 1) + " seconds."
                : p.isPassenger() ? "You are sitting on something already."
                : boss(level, p.position(), kind) ? "It hears you, and won't come near that thing." : null;
        if (why != null) {
            no(p, why);
            return false;
        }
        Mount m = Mount.of(p, kind, tint(p));
        Vec3 at = room(level, m, p.position());
        if (at == null) {
            no(p, "There is no room for " + kind.title + " here.");
            return false;
        }
        m.moveTo(at.x, at.y, at.z, p.getYRot(), 0);
        m.yBodyRot = m.yBodyRotO = m.yHeadRot = p.getYRot();
        level.addFreshEntity(m);
        r.mount = m;
        set(p, "", 0, 0, Vec3.ZERO);
        p.startRiding(m, true);
        level.sendParticles(ParticleTypes.POOF, at.x, at.y + .6, at.z, 30, kind.width / 2, .5, kind.width / 2, .05);
        Fx.sound(level, at, Sounds.get("sfx.whistle"), 1, 1);
        Fx.sound(level, at, Sounds.get(kind.voice), 1.2f, 1);
        Hooks.signal(p, "ride:mount");
        return true;
    }

    /** Where the animal fits, closest to where the player stands. */
    private static Vec3 room(ServerLevel level, Mount m, Vec3 at) {
        for (double dy : new double[]{0, .5, 1, 1.5}) for (double d : new double[]{0, .5, 1, 1.6}) for (int i = 0; i < (d == 0 ? 1 : 8); i++) {
            Vec3 v = at.add(Math.cos(i * Math.PI / 4) * d, dy, Math.sin(i * Math.PI / 4) * d);
            if (level.noCollision(m, m.getDimensions(net.minecraft.world.entity.Pose.STANDING).makeBoundingBox(v).deflate(.02)) && level.isLoaded(BlockPos.containing(v))) return v;
        }
        return null;
    }

    /** The animal of a player that is out right now, or null. */
    public static Mount mount(ServerPlayer p) {
        return RIDERS.containsKey(p.getUUID()) ? of(p).mount : null;
    }
}
