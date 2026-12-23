package dev.worldkeepers.trades;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.combat.Blows;
import dev.worldkeepers.combat.Forge;
import dev.worldkeepers.combat.Quirks;
import dev.worldkeepers.combat.Vis;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.pantry.Finds;
import dev.worldkeepers.story.StorySystem;
import dev.worldkeepers.ui.Feats;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** What a finder can do: buried things that knock, labels, the twig, second bottoms, and the one big thing of every world. */
public final class Finder {
    static final String LABEL = "trades_label";
    private static final int LISTEN = 30, REST = 900, PATIENCE = 2400, AGAIN = 72000;
    private static final Map<UUID, Knock> KNOCKS = new HashMap<>();
    /** When somebody may hear the next one, and how long they have been still. */
    private static final Map<UUID, long[]> EARS = new HashMap<>();

    public static final class Knock {
        final ServerLevel level;
        public final BlockPos at;
        final boolean big;
        final long until;
        long next;

        public Knock(ServerLevel level, BlockPos at, boolean big) {
            this.level = level;
            this.at = at;
            this.big = big;
            until = level.getGameTime() + PATIENCE;
        }
    }

    private Finder() {}

    static void init() {
        Hooks.use("trades:label", (p, level, pos, s) -> label(p, s));
        Hooks.use("trades:twig", (p, level, pos, s) -> twig(p, s));
        ServerPlayConnectionEvents.DISCONNECT.register((h, server) -> {
            KNOCKS.remove(h.player.getUUID());
            EARS.remove(h.player.getUUID());
        });
        PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, be) -> {
            if (player instanceof ServerPlayer p) dug(p, pos);
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(Finder::listen));
        // Before the pack falls out: what wears a label is not in it any more.
        ServerLivingEntityEvents.ALLOW_DEATH.register((e, source, amount) -> {
            if (e instanceof ServerPlayer p && !p.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) {
                Inventory inv = p.getInventory();
                for (int i = 0; i < inv.getContainerSize(); i++) if (labelled(inv.getItem(i))) {
                    Kept.of(p.server).owe(p.server, p.getUUID(), inv.getItem(i), "death");
                    inv.setItem(i, ItemStack.EMPTY);
                }
            }
            return true;
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((e, source) -> {
            if (e instanceof ServerPlayer p) Kept.of(p.server).sure(p.getUUID());
            else if (e instanceof WkMob m && m.contentId().equals("trades:lost_trunk")) opened(m);
        });
        // An empty stack was picked up. One that burned, fell or was forgotten still has something in it.
        ServerEntityEvents.ENTITY_UNLOAD.register((e, level) -> {
            if (!(e instanceof ItemEntity i) || i.getRemovalReason() != Entity.RemovalReason.DISCARDED || !labelled(i.getItem())) return;
            boolean lost = i.hurtMarked || i.getAge() >= 5900 || i.isOnFire() || i.isInLava() || i.getY() < level.getMinBuildHeight();
            String who = i.getItem().getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getString(LABEL);
            if (lost) Kept.of(level.getServer()).owe(level.getServer(), UUID.fromString(who), i.getItem().copy(), "label");
        });
    }

    static String world(ServerLevel level) {
        String ns = Worldkeepers.ns(level);
        return Content.get("gear", "trades:buried_" + ns) == null ? "firstmark" : ns;
    }

    // ---- knocking

    private static void listen(ServerPlayer p) {
        long[] ear = EARS.computeIfAbsent(p.getUUID(), k -> new long[]{0, 0, 0});
        long now = p.level().getGameTime();
        Knock k = KNOCKS.get(p.getUUID());
        if (k != null) {
            if (k.level != p.level() || now > k.until || !p.isAlive()) {
                KNOCKS.remove(p.getUUID());
                if (p.isAlive()) TradesSystem.tell(p, "It has gone quiet. Crouch and listen again.");
            }
            else if (now >= k.next) knock(p, k);
            return;
        }
        boolean still = p.isShiftKeyDown() && p.onGround() && p.getDeltaMovement().horizontalDistanceSqr() < 1e-4 && !p.isUsingItem();
        ear[1] = still ? ear[1] + 1 : 0;
        if (ear[1] != LISTEN || !TradesSystem.knows(p, "finder", 1)) return;
        if (now < ear[0]) {
            TradesSystem.tell(p, "Nothing yet. Give it a moment.");
            return;
        }
        ear[0] = now + REST;
        if (!start(p)) {
            ear[0] = now + 100;
            TradesSystem.tell(p, "Nothing knocks here. Out in the open there is more.");
        }
    }

    public static boolean start(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        String ns = world(level);
        CompoundTag big = TradesSystem.part(TradesSystem.mine(p), "big");
        boolean thump = TradesSystem.knows(p, "finder", 5) && (!big.contains(ns) || p.server.overworld().getGameTime() - big.getLong(ns) > AGAIN);
        // One trunk at a time, and in a cavern the heightmap is the roof.
        thump &= MobSystem.find(level, "trades:lost_trunk") == null;
        boolean open = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.blockPosition()).getY() <= p.getBlockY() + 1;
        for (int i = 0; i < 60; i++) {
            double a = p.getRandom().nextDouble() * Math.PI * 2, r = 18 + p.getRandom().nextDouble() * 16;
            BlockPos at = BlockPos.containing(p.getX() + Math.cos(a) * r, p.getY(), p.getZ() + Math.sin(a) * r);
            if (!level.isLoaded(at)) continue;
            at = open ? level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at).below() : surface(level, at.getX(), at.getZ(), p.getBlockY());
            if (at == null || Math.abs(at.getY() - p.getY()) > 14 || !soft(level, at)) continue;
            BlockPos under = at.below();
            put(p, new Knock(level, soft(level, under) ? under : at, thump));
            TradesSystem.tell(p, thump ? "Something thumps." : "Something knocks.");
            return true;
        }
        return false;
    }

    public static void put(ServerPlayer p, Knock k) {
        KNOCKS.put(p.getUUID(), k);
    }

    public static Knock knocking(ServerPlayer p) {
        return KNOCKS.get(p.getUUID());
    }

    /** Soft ground with room above it, close to this height. */
    private static BlockPos surface(ServerLevel level, int x, int z, int hint) {
        for (int d = 0; d < 15; d++) for (int y : new int[]{hint - d, hint + d}) {
            BlockPos q = new BlockPos(x, y, z);
            if (soft(level, q) && level.getBlockState(q.above()).getCollisionShape(level, q.above()).isEmpty()) return q;
        }
        return null;
    }

    /** The first free place over what is buried. */
    private static BlockPos top(Knock k) {
        BlockPos at = k.at.above();
        for (int i = 0; i < 4 && !k.level.getBlockState(at).getCollisionShape(k.level, at).isEmpty(); i++) at = at.above();
        return at;
    }

    /** Ground that a shovel or a plain pickaxe opens, and that belongs to nobody. */
    private static boolean soft(ServerLevel level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        float hard = s.getDestroySpeed(level, pos);
        return hard >= 0 && hard <= 3 && s.isCollisionShapeFullBlock(level, pos) && !s.hasBlockEntity() && !s.is(net.minecraft.tags.BlockTags.LOGS) && WorldSystem.siteAt(level, pos, 3) == null;
    }

    private static void knock(ServerPlayer p, Knock k) {
        Vec3 at = k.at.getCenter().add(0, .7, 0), way = at.subtract(p.getEyePosition());
        double far = way.horizontalDistance();
        k.next = p.level().getGameTime() + (far < 3 ? 10 : far < 8 ? 20 : far < 16 ? 36 : 60);
        // Heard from the right side, however far away.
        Vec3 from = p.getEyePosition().add(way.normalize().scale(Math.min(way.length(), 9)));
        Holder<net.minecraft.sounds.SoundEvent> what = BuiltInRegistries.SOUND_EVENT.wrapAsHolder(Sounds.get(k.big ? "sfx.step_beast" : "sfx.knock"));
        p.connection.send(new ClientboundSoundPacket(what, SoundSource.PLAYERS, from.x, from.y, from.z, (float) Math.clamp(1.3 - far / 34, .3, 1.2), k.big ? .7f : 1, p.getRandom().nextLong()));
        Fx.send(p, new Net.Popup(p.getEyePosition().add(way.normalize().scale(Math.min(way.length(), 5))), k.big ? "THUMP" : "knock", k.big ? 0xE07A4A : 0xF3E6C4, (float) Math.clamp(1.3 - far / 30, .45, 1.2)));
        if (far < 12) k.level.sendParticles(p, new BlockParticleOption(ParticleTypes.BLOCK, k.level.getBlockState(k.at)), true, at.x, top(k).getY() + .1, at.z, k.big ? 24 : 8, .25, .05, .25, .1);
    }

    public static void dug(ServerPlayer p, BlockPos pos) {
        Knock k = KNOCKS.get(p.getUUID());
        if (k == null || k.level != p.level() || pos.distSqr(k.at) > 2.3) return;
        KNOCKS.remove(p.getUUID());
        String ns = world(k.level);
        Vec3 at = k.at.getCenter().add(0, 1, 0);
        if (k.big) {
            trunk(p, k, ns);
            return;
        }
        Fx.sound(k.level, at, Sounds.get("sfx.collect"), 1, 1);
        for (ItemStack s : find(p, ns, p.getRandom().nextInt(5) == 0)) hand(p, s, at);
        TradesSystem.deed(p, "finder", 1, "");
        TradesSystem.deed(p, "finder", 4, ns);
    }

    private static void hand(ServerPlayer p, ItemStack s, Vec3 at) {
        if (s.isEmpty()) return;
        Blows.say(p, at.add(p.getRandom().nextGaussian() * .3, p.getRandom().nextDouble() * .6, p.getRandom().nextGaussian() * .3), "+ " + s.getHoverName().getString() + (s.getCount() > 1 ? " x" + s.getCount() : ""), 0xF2C14E, .9f);
        TradesSystem.give(p, s);
    }

    /** What somebody lost in this world. good: something one can wear or swing as well. */
    public static List<ItemStack> find(ServerPlayer p, String ns, boolean good) {
        List<ItemStack> out = new ArrayList<>();
        var random = p.getRandom();
        List<String> all = Content.strings(Content.get("gear", "trades:buried_" + ns), "items");
        if (!all.isEmpty()) out.add(StorySystem.stack(all.get(random.nextInt(all.size())) + "*" + (1 + random.nextInt(3))));
        out.add(StorySystem.stack("worldkeepers:coin*" + (2 + random.nextInt(5))));
        List<String> toys = Finds.HOME.getOrDefault(ns, List.of());
        if (!toys.isEmpty() && random.nextInt(3) == 0) out.add(StorySystem.stack("pantry:" + toys.get(random.nextInt(toys.size()))));
        if (good) out.add(Quirks.find(p, ns, act(ns), 0));
        return out;
    }

    private static int act(String ns) {
        return Math.max(0, Content.integer(Content.world(ns), "act", 0));
    }

    // ---- the big one

    private static void trunk(ServerPlayer p, Knock k, String ns) {
        BlockPos at = top(k);
        WkMob m = MobSystem.spawn(k.level, "trades:lost_trunk", at);
        if (m == null) return;
        m.guest = true;
        m.tough = Balance.enemyHealth(act(ns), 10) / Balance.enemyHealth(0, 10);
        m.fierce = Balance.threat(act(ns)) / Balance.threat(0);
        m.addTag("trades_world_" + ns);
        m.begin(p);
        Fx.shake(k.level, at.getCenter(), 24, .8f, 14);
        Fx.sound(k.level, at.getCenter(), Sounds.get("sfx.creak"), 1.5f, .7f);
        Blows.say(p, at.getCenter().add(0, 2, 0), "NOT YOURS!", 0xE07A4A, 1.6f);
    }

    /** Everybody who stood by it gets something of their own. */
    private static void opened(WkMob m) {
        String ns = m.getTags().stream().filter(t -> t.startsWith("trades_world_")).map(t -> t.substring(13)).findFirst().orElse("firstmark");
        if (!(m.level() instanceof ServerLevel level)) return;
        for (ServerPlayer p : level.getPlayers(o -> o.distanceTo(m) < 40 && !o.isSpectator() && o.isAlive())) {
            CompoundTag big = TradesSystem.part(TradesSystem.mine(p), "big");
            boolean first = !big.contains(ns);
            big.putLong(ns, p.server.overworld().getGameTime());
            hand(p, Quirks.find(p, ns, act(ns), 2), m.position().add(0, 1.5, 0));
            for (int i = 0; i < 3; i++) for (ItemStack s : find(p, ns, false)) hand(p, s, m.position().add(0, 1, 0));
            TradesSystem.deed(p, "finder", 4, ns);
            if (first) Feats.count(p, "trades:trunks", 1);
            Hooks.signal(p, "kill:trades:lost_trunk");
        }
    }

    // ---- chests

    static void chest(ServerPlayer p) {
        TradesSystem.deed(p, "finder", 0, "");
        if (!TradesSystem.knows(p, "finder", 4)) return;
        Blows.later(p, 14, o -> {
            Fx.sound(o.level(), o.position(), Sounds.get("sfx.knock"), 1, 1.2f);
            Blows.say(o, o.getEyePosition().add(o.getLookAngle().scale(2)).add(0, .5, 0), "FALSE BOTTOM!", 0xF2C14E, 1);
            String ns = world(o.serverLevel());
            for (ItemStack s : find(o, ns, o.getRandom().nextInt(4) == 0)) hand(o, s, o.getEyePosition().add(o.getLookAngle().scale(2)));
            TradesSystem.deed(o, "finder", 4, ns);
        });
    }

    // ---- labels

    public static boolean labelled(ItemStack s) {
        return !s.isEmpty() && s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).contains(LABEL);
    }

    static void unlabel(ItemStack s) {
        CustomData.update(DataComponents.CUSTOM_DATA, s, t -> t.remove(LABEL));
    }

    private static boolean label(ServerPlayer p, ItemStack s) {
        boolean main = p.getMainHandItem() == s;
        ItemStack what = main ? p.getOffhandItem() : p.getMainHandItem();
        if (what.isEmpty() || what.is(s.getItem())) TradesSystem.tell(p, "Take in your other hand what it is for.");
        else if (labelled(what)) TradesSystem.tell(p, "It has one already.");
        else {
            CustomData.update(DataComponents.CUSTOM_DATA, what, t -> t.putString(LABEL, p.getUUID().toString()));
            if (!p.hasInfiniteMaterials()) s.shrink(1);
            TradesSystem.sound(p, "sfx.pencil", 1, 1);
            TradesSystem.tell(p, what.getHoverName().getString() + " belongs to " + p.getGameProfile().getName() + ". It says so.");
        }
        return true;
    }

    // ---- the twig

    private static boolean twig(ServerPlayer p, ItemStack s) {
        ItemStack like = p.getMainHandItem() == s ? p.getOffhandItem() : p.getMainHandItem();
        if (like.isEmpty() || like.is(s.getItem())) {
            TradesSystem.tell(p, "Show it something. Take one of it in your other hand.");
            return true;
        }
        if (p.getCooldowns().isOnCooldown(s.getItem())) return true;
        p.getCooldowns().addCooldown(s.getItem(), 40);
        String id = TradesSystem.id(like);
        Vec3 to = nearest(p, like), eye = p.getEyePosition();
        if (to == null) {
            String where = Forge.where(id);
            // The answer comes last, or the count would stand in front of it.
            if (!where.isEmpty()) TradesSystem.deed(p, "finder", 3, id);
            TradesSystem.tell(p, where.isEmpty() ? "The twig hangs down. None of that near here. Show it something else." : "None near here. The twig thinks: " + where + ".");
            return true;
        }
        Vec3 way = to.subtract(eye);
        int steps = (int) Math.round(way.length());
        double up = to.y - p.getY();
        Vis.beam(p.serverLevel(), eye.add(0, -.4, 0).add(way.normalize().scale(.8)), eye.add(0, -.4, 0).add(way.normalize().scale(Math.min(way.length(), 9))), .05f, 0x7FAE4E, 40);
        Fx.line(p.serverLevel(), ParticleTypes.HAPPY_VILLAGER, eye.add(way.normalize()), eye.add(way.normalize().scale(Math.min(way.length(), 14))), .8);
        TradesSystem.sound(p, "sfx.string", 1, 1.2f);
        TradesSystem.deed(p, "finder", 3, id);
        TradesSystem.tell(p, like.getHoverName().getString() + ": " + (steps == 1 ? "one step" : steps + " steps") + (up < -3 ? ", below you" : up > 4 ? ", above you" : "") + ".");
        return true;
    }

    /** The next block, creature or lying thing that is or holds what one shows. */
    public static Vec3 nearest(ServerPlayer p, ItemStack like) {
        ServerLevel level = p.serverLevel();
        String id = TradesSystem.id(like);
        Set<Block> blocks = sources(like, id);
        Vec3 best = null, eye = p.getEyePosition();
        double near = 34 * 34;
        // ponytail: looks at every block of a cube of 57, once per two seconds and only on a click. A search by chunk section would be faster.
        if (!blocks.isEmpty()) for (BlockPos b : BlockPos.betweenClosed(p.blockPosition().offset(-28, -28, -28), p.blockPosition().offset(28, 28, 28))) {
            double d = b.distToCenterSqr(eye);
            if (d < near && level.isLoaded(b) && blocks.contains(level.getBlockState(b).getBlock())) {
                near = d;
                best = b.getCenter();
            }
        }
        for (Entity e : level.getEntities(p, new AABB(p.blockPosition()).inflate(48))) {
            double d = e.distanceToSqr(eye);
            boolean has = e instanceof ItemEntity i && i.getItem().is(like.getItem()) || e instanceof WkMob m && drops(m, id);
            if (has && (best == null || d < near)) {
                near = d;
                best = e.position().add(0, e.getBbHeight() / 2, 0);
            }
        }
        return best;
    }

    private static boolean drops(WkMob m, String id) {
        for (JsonElement d : Content.list(m.json(), "drops")) if (d instanceof JsonArray a && !a.isEmpty() && a.get(0).getAsString().equals(id)) return true;
        return false;
    }

    private static Set<Block> sources(ItemStack like, String id) {
        Set<Block> out = new HashSet<>();
        if (like.getItem() instanceof BlockItem b) out.add(b.getBlock());
        for (String ns : Content.namespaces()) for (JsonObject b : Content.objects(Content.file(ns), "blocks")) {
            JsonArray ore = Content.list(b, "ore");
            if (!ore.isEmpty() && ore.get(0).getAsString().equals(id) || Content.str(b, "drops", "").equals(id)) out.add(BuiltInRegistries.BLOCK.get(ResourceLocation.parse(Content.str(b, "id", ""))));
        }
        if (id.startsWith("minecraft:")) {
            String path = id.substring(10).replaceAll("^raw_|_ingot$|_lazuli$", "");
            for (String k : new String[]{path + "_ore", "deepslate_" + path + "_ore", "nether_" + path + "_ore"}) BuiltInRegistries.BLOCK.getOptional(ResourceLocation.withDefaultNamespace(k)).ifPresent(out::add);
        }
        return out;
    }
}
