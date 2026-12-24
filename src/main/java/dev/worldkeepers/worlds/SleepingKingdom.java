package dev.worldkeepers.worlds;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.combat.Sets;
import dev.worldkeepers.core.*;
import dev.worldkeepers.dungeon.Dungeons;
import dev.worldkeepers.mob.Danger;
import dev.worldkeepers.mob.MobData;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.story.StorySystem;
import dev.worldkeepers.world.Spread;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.*;

/**
 * Every place is there twice. The dream is the same land again, {@link #m()} blocks to the east, and the Dream Lantern changes sides on the spot.
 * The bosses who are somebody else in the dream: {@link SleepingKingdomExtra}.
 */
final class SleepingKingdom {
    static final String NS = "sleeping_kingdom";
    static final int BUTTER = 0xF3D98B, DUSK = 0x8FA3CF;
    /** Ticks between two clicks. */
    static final int PAUSE = 15;
    private static final DustParticleOptions RED = new DustParticleOptions(new Vector3f(1, .15f, .1f), 1.3f);
    /** Whom the plan puts beside a place that is there many times: the one nearest to the town. */
    private static final Map<String, String> BESIDE = Map.of("percy", "mill", "augusta", "lavender_fields");

    private static final Map<UUID, Vec3> SPOT = new HashMap<>();
    private static final Map<UUID, Integer> TINT = new HashMap<>();
    private static boolean settled;

    private SleepingKingdom() {}

    static void init() {
        Hooks.rule(NS, new Hooks.Rule() {
            @Override
            public void tick(ServerPlayer p) {
                SleepingKingdom.tick(p);
            }

            /** One arrives at the village gate and looks into the village, not out of it. */
            @Override
            public void enter(ServerPlayer p) {
                Sched.in(3, () -> {
                    WorldSystem.Site town = WorldSystem.site(p.server, NS + ":lull");
                    if (town == null || p.hasDisconnected() || !here(p.level()) || dream(p)) return;
                    Vec3 d = town.center().getCenter().subtract(p.position()).multiply(1, 0, 1);
                    if (Math.abs(d.length() - 50) < 3) p.teleportTo(p.serverLevel(), p.getX(), p.getY(), p.getZ(), (float) Math.toDegrees(Math.atan2(-d.x, d.z)), 0);
                });
            }

            @Override
            public void leave(ServerPlayer p) {
                Fx.tint(p, 0);
                TINT.remove(p.getUUID());
            }
        });
        Hooks.use(NS + ":lantern", (p, level, pos, stack) -> {
            click(p, stack.getItem());
            return true;
        });
        Hooks.use(NS + ":mill_lever", (p, level, pos, stack) -> pos == null || lever(p, level, pos));
        Hooks.use(NS + ":mill_sluice", (p, level, pos, stack) -> {
            if (pos != null) tell(p, "Pull the red lever on every floor. " + down(level, pos) + " of 3 are down.");
            return true;
        });
        // The chest on the Tall Pine also holds what the Feather Charm is made of, once for everybody.
        Hooks.onSignal((p, id, count) -> {
            if (!id.equals("chest:" + NS + "/pine") || Keeper.of(p).flag(NS + ":pine_charm")) return;
            Keeper.of(p).flag(NS + ":pine_charm", true);
            for (JsonObject r : Content.objects(Design.world(NS), "recipes")) if (Content.str(r, "out", "").equals(NS + ":eider_feather"))
                for (JsonElement in : Content.list(r, "ins")) StorySystem.give(p, StorySystem.stack(in.getAsJsonArray().get(0).getAsString() + "*" + in.getAsJsonArray().get(1).getAsInt()));
        });
        // Time stands still here, so a bed is good at any hour.
        EntitySleepEvents.ALLOW_SLEEP_TIME.register((p, at, night) -> here(p.level()) ? InteractionResult.SUCCESS : InteractionResult.PASS);
        attacks();
        SleepingKingdomExtra.init();
        SleepingKingdomRelics.init();
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            SPOT.clear();
            TINT.clear();
            settled = false;
        });
    }

    // --- where am I ---------------------------------------------------------------------------------------------------

    static int m() {
        return WorldSystem.mirror(NS);
    }

    static boolean here(net.minecraft.world.level.Level level) {
        return !level.isClientSide && Worldkeepers.ns(level).equals(NS);
    }

    static boolean dream(Entity e) {
        return dream(e.blockPosition());
    }

    static boolean dream(BlockPos pos) {
        return m() > 0 && pos.getX() > m() / 2;
    }

    /** The same place on the other side. */
    static BlockPos other(BlockPos pos) {
        return pos.offset(dream(pos) ? -m() : m(), 0, 0);
    }

    static BlockPos awake(BlockPos pos) {
        return dream(pos) ? other(pos) : pos.immutable();
    }

    static Block block(String id) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(NS, id));
    }

    static void tell(ServerPlayer p, String text) {
        p.displayClientMessage(Component.literal(text), true);
    }

    static void sound(Entity at, SoundEvent sound, float pitch) {
        Fx.sound(at.level(), at.position(), sound, 1, pitch);
    }

    static List<WkMob> mobs(ServerLevel level, Vec3 at, double r) {
        return level.getEntitiesOfClass(WkMob.class, new AABB(at, at).inflate(r), Entity::isAlive);
    }

    static boolean named(WkMob mob, String id) {
        return mob.contentId().equals(NS + ":" + id);
    }

    // --- the Dream Lantern --------------------------------------------------------------------------------------------

    private static void click(ServerPlayer p, Item lantern) {
        if (p.getCooldowns().isOnCooldown(lantern)) return;
        p.getCooldowns().addCooldown(lantern, PAUSE);
        if (!here(p.level())) tell(p, "The Dream Lantern only works in the Dream Kingdom.");
        else if (p.isPassenger()) tell(p, "Get off first.");
        else if (!cross(p, false)) {
            Vec3 hand = p.getEyePosition().add(p.getLookAngle().scale(.8)).add(0, -.35, 0);
            p.serverLevel().sendParticles(RED, hand.x, hand.y, hand.z, 24, .18, .18, .18, 0);
            Fx.sound(p.level(), p.position(), Sounds.get("sfx.deny"), .7f, .8f);
            tell(p, "There is a wall on the other side.");
        }
    }

    /** To the same spot on the other side. False when there is no room for a person. force: then the nearest free spot will do. */
    static boolean cross(ServerPlayer p, boolean force) {
        ServerLevel level = p.serverLevel();
        BlockPos there = other(p.blockPosition());
        if (there.equals(p.blockPosition())) return false;
        // What stays behind, a boss in the middle of a fight, must not stop when its chunk unloads.
        keepLoaded(level, p.blockPosition());
        keepLoaded(level, there);
        level.getChunkAt(there);
        Vec3 from = p.position(), to = from.add(dream(p) ? -m() : m(), 0, 0);
        double up = 0;
        // A step or a slab more is no wall.
        while (up <= 1 && !level.noCollision(p, p.getBoundingBox().move(to.subtract(from)).move(0, up, 0).deflate(1e-3))) up += .25;
        if (up > 1 && !force) return false;
        to = up > 1 ? Vec3.atBottomCenterOf(safe(level, there)) : to.add(0, up, 0);
        Vec3 speed = p.getKnownMovement();
        boolean dreams = !dream(p);
        Fx.flash(p, dreams ? 0xFFF3D98B : 0xFF2A3358, 9);
        p.stopRiding();
        p.teleportTo(level, to.x, to.y, to.z, p.getYRot(), p.getXRot());
        Fx.launch(p, speed);
        p.resetFallDistance();
        sound(p, SoundEvents.AMETHYST_BLOCK_CHIME, dreams ? 1.2f : .7f);
        level.sendParticles(dreams ? ParticleTypes.CHERRY_LEAVES : ParticleTypes.WHITE_ASH, p.getX(), p.getY() + 1, p.getZ(), 40, 1.2, 1, 1.2, .05);
        if (!force) Hooks.signal(p, "used:" + NS + ":dream_lantern");
        Hooks.signal(p, NS + (dreams ? ":asleep" : ":awake"));
        return true;
    }

    /** The nearest place with a floor and room for a person. The two layers differ, so the exact spot may be a wall or thin air. */
    static BlockPos safe(ServerLevel level, BlockPos to) {
        level.getChunkAt(to);
        for (int r = 0; r <= 6; r++)
            for (int dy = 0; dy <= 5; dy++)
                for (int up : dy == 0 ? new int[]{0} : new int[]{dy, -dy})
                    for (int x = -r; x <= r; x++)
                        for (int z = -r; z <= r; z++) {
                            BlockPos at = to.offset(x, up, z);
                            if (Math.max(Math.abs(x), Math.abs(z)) == r && stands(level, at)) return at;
                        }
        return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, to);
    }

    static boolean stands(ServerLevel level, BlockPos at) {
        BlockState floor = level.getBlockState(at.below());
        return level.getBlockState(at).getCollisionShape(level, at).isEmpty() && level.getBlockState(at.above()).getCollisionShape(level, at.above()).isEmpty()
                && level.getFluidState(at).isEmpty() && !floor.getCollisionShape(level, at.below()).isEmpty() && floor.getCollisionShape(level, at.below()).max(Direction.Axis.Y) <= 1 && !floor.is(Blocks.CAMPFIRE) && !floor.is(Blocks.MAGMA_BLOCK);
    }

    static void keepLoaded(ServerLevel level, BlockPos pos) {
        level.getChunkSource().addRegionTicket(TicketType.PORTAL, new ChunkPos(pos), 5, pos.immutable());
    }

    // --- every tick ---------------------------------------------------------------------------------------------------

    private static void tick(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        int t = p.tickCount, tint = dream(p) ? 0x14F3D98B : 0;
        if (TINT.getOrDefault(p.getUUID(), -1) != tint) {
            TINT.put(p.getUUID(), tint);
            Fx.tint(p, tint);
        }
        if (t % 100 == 1) {
            keepLoaded(level, other(p.blockPosition()));
            if (!settled) people(level);
        }
        if (t % 20 == 0) {
            if (p.isHolding(s -> BuiltInRegistries.ITEM.getKey(s.getItem()).toString().equals(NS + ":dream_lantern"))) glimmer(level, p);
            for (WkMob mob : mobs(level, p.position(), 20)) if (named(mob, "mare") && mob.isInvisible() && mob.windup().isEmpty() && !SPOT.containsKey(mob.getUUID())) mob.setInvisible(false);
        }
        // Lavender Milk heals twice as fast in the dream: the effect of the game heals one every 50 ticks.
        if (t % 50 == 0 && dream(p) && p.getEffect(MobEffects.REGENERATION) instanceof MobEffectInstance e && e.getAmplifier() == 0) p.heal(1);
    }

    /** The people beside a dungeon or a farm stand at the one nearest to the town, before anybody has been there. */
    private static void people(ServerLevel level) {
        settled = true;
        WorldSystem.Site town = WorldSystem.site(level.getServer(), NS + ":lull");
        BESIDE.forEach((who, place) -> {
            String id = NS + ":" + who;
            if (MobSystem.home(level.getServer(), id) != null) return;
            Spread.Spot s = Spread.nearest(level, NS + "/" + place, town == null ? BlockPos.ZERO : town.center(), o -> true);
            if (s == null) return;
            s.marks().stream().filter(k -> k.key().equals("npc:" + id)).forEach(k -> {
                if (dream(k.at())) MobData.of(level.getServer()).dream(level, id, k.at());
                else MobSystem.place(level, id, k.at());
            });
        });
    }

    /** What is only there on the other side shines like gold dust while one holds the lantern. */
    private static void glimmer(ServerLevel level, ServerPlayer p) {
        BlockPos me = p.blockPosition(), mid = other(me);
        if (!level.hasChunkAt(mid)) return;
        List<BlockPos> found = new ArrayList<>();
        for (BlockPos at : BlockPos.betweenClosed(mid.offset(-10, -4, -10), mid.offset(10, 6, 10))) {
            if (!level.hasChunkAt(at) || !solid(level, at) || solid(level, at.above())) continue;
            BlockPos mine = other(at);
            if (!solid(level, mine) && !solid(level, mine.above())) found.add(mine);
        }
        Collections.shuffle(found);
        for (BlockPos q : found.subList(0, Math.min(90, found.size()))) level.sendParticles(p, ParticleTypes.WAX_ON, false, q.getX() + .5, q.getY() + 1.05, q.getZ() + .5, 1, .3, 0, .3, 0);
    }

    private static boolean solid(ServerLevel level, BlockPos at) {
        return !level.getBlockState(at).getCollisionShape(level, at).isEmpty();
    }

    // --- the levers of the Weaving Mill ---------------------------------------------------------------------------------

    /** How many of its levers are down in the mill that holds this position. */
    private static int down(ServerLevel level, BlockPos near) {
        return (int) Dungeons.marks(level, near, "own:lever").stream().filter(q -> !dream(q) && level.getBlockState(q).is(block("mill_lever_down"))).count();
    }

    private static boolean lever(ServerPlayer p, ServerLevel level, BlockPos pos) {
        for (BlockPos q : List.of(pos, other(pos))) {
            level.getChunkAt(q);
            BlockState s = level.getBlockState(q);
            if (s.is(block("mill_lever"))) level.setBlock(q, block("mill_lever_down").withPropertiesOf(s), 3);
        }
        int n = down(level, pos);
        Fx.sound(level, pos.getCenter(), SoundEvents.IRON_DOOR_OPEN, 1, .7f);
        Fx.popup(level, pos.getCenter().add(0, 1, 0), n + " OF 3", BUTTER, 1.5f);
        if (n < 3) {
            tell(p, n + " of 3 levers. There is one on every floor.");
            return true;
        }
        Spread.Spot s = Dungeons.at(level, pos);
        if (s == null || s.gate() == null) return true;
        for (BlockPos q : List.of(s.gate(), other(s.gate()))) open(level, q);
        for (ServerPlayer o : level.players()) if (Dungeons.at(level, o.blockPosition()) == s) tell(o, "The wheel pool on the ground floor is open.");
        return true;
    }

    /** Takes the sluice away, block by block. */
    private static void open(ServerLevel level, BlockPos from) {
        level.getChunkAt(from);
        Deque<BlockPos> todo = new ArrayDeque<>(List.of(from));
        while (!todo.isEmpty()) {
            BlockPos q = todo.poll();
            if (!level.getBlockState(q).is(block("mill_sluice"))) continue;
            level.levelEvent(2001, q, Block.getId(level.getBlockState(q)));
            level.setBlock(q, Blocks.AIR.defaultBlockState(), 3);
            for (Direction d : Direction.values()) todo.add(q.relative(d));
        }
    }

    // --- what the creatures do ----------------------------------------------------------------------------------------

    static List<ServerPlayer> players(WkMob mob, double r) {
        return ((ServerLevel) mob.level()).getPlayers(p -> p.isAlive() && !p.isSpectator() && p.distanceTo(mob) < r);
    }

    static void attack(String id, Hooks.Attack attack) {
        Hooks.attack(NS + ":" + id, attack);
    }

    private static void attacks() {
        attack("seat", (mob, target, json, tick) -> {
            ServerLevel level = (ServerLevel) mob.level();
            if (tick == 0) {
                SPOT.put(mob.getUUID(), target.position());
                Danger.ring(level, target.position(), 1.3, 16, 0xB7A3CF);
            }
            Vec3 spot = SPOT.getOrDefault(mob.getUUID(), target.position());
            Fx.ring(level, ParticleTypes.CLOUD, spot.add(0, .2, 0), 1.2 - tick * .05, 6);
            if (tick < 16) return false;
            SPOT.remove(mob.getUUID());
            Fx.sound(level, spot, SoundEvents.WOOD_PLACE, 1, .8f);
            if (target.position().distanceTo(spot) > 1.3 || !(target instanceof ServerPlayer p)) {
                Fx.popup(level, spot.add(0, 1, 0), "scrape", 0xA9A6A0, 1);
                mob.stagger(50);
                return true;
            }
            Fx.popup(level, spot.add(0, 1.6, 0), "CAUGHT", BUTTER, 1.3f);
            mob.strike(p, Content.num(json, "power", .6));
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 4));
            return true;
        });
        attack("cross", (mob, target, json, tick) -> {
            ServerLevel level = (ServerLevel) mob.level();
            if (tick == 0) {
                mob.setInvisible(true);
                Sched.in(140, () -> mob.setInvisible(false));
            }
            if (tick < 50) {
                double a = tick * .28;
                Vec3 at = target.position().add(Math.cos(a) * 4, .05, Math.sin(a) * 4);
                level.sendParticles(ParticleTypes.SQUID_INK, at.x, at.y, at.z, 3, .1, 0, .1, 0);
                if (tick % 6 == 0) Fx.sound(level, at, SoundEvents.HORSE_STEP, 1, .6f);
                return false;
            }
            if (tick == 50) {
                SPOT.put(mob.getUUID(), target.position());
                Danger.ring(level, target.position(), 3, 34, 0x8F8AD0);
                Fx.popup(level, target.getEyePosition().add(0, .6, 0), "...", 0x8F8AD0, 1.6f);
            }
            Vec3 spot = SPOT.getOrDefault(mob.getUUID(), mob.position());
            if (tick < 84) {
                if (tick % 5 == 0) Fx.ring(level, ParticleTypes.SQUID_INK, spot.add(0, .1, 0), 3, 20);
                return false;
            }
            SPOT.remove(mob.getUUID());
            mob.setInvisible(false);
            mob.teleportTo(spot.x, spot.y, spot.z);
            Fx.popup(level, spot.add(0, 2, 0), "WHUMP", 0x8F8AD0, 1.6f);
            Fx.shake(level, spot, 16, 1.5f, 10);
            Fx.sound(level, spot, SoundEvents.HORSE_ANGRY, 1, .5f);
            boolean hit = false;
            for (ServerPlayer p : players(mob, 3)) hit |= mob.strike(p, Content.num(json, "power", 1.4));
            if (!hit) mob.stagger(90);
            return true;
        });
        attack("yawn", (mob, target, json, tick) -> {
            for (ServerPlayer p : players(mob, 14)) {
                Vec3 to = mob.getEyePosition().subtract(p.getEyePosition()).normalize();
                if (p.getLookAngle().dot(to) < .55 || !p.hasLineOfSight(mob) || Sets.wears(p, NS, 1)) continue;
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 25, 5));
                mob.strike(p, Content.num(json, "power", .3));
                Fx.popup(p.serverLevel(), p.getEyePosition(), "zzz", DUSK, 1.2f);
            }
            return true;
        });
        attack("ring_ring", (mob, target, json, tick) -> {
            ServerLevel level = (ServerLevel) mob.level();
            if (tick == 0) Danger.ring(level, mob.position(), 9, 30, 0xFFD76A);
            if (tick % 3 == 0) Fx.sound(level, mob.position(), SoundEvents.NOTE_BLOCK_BELL.value(), 1.5f, tick % 6 == 0 ? 1.8f : 1.5f);
            if (tick < 30) return false;
            Fx.popup(level, mob.getEyePosition(), "RRRRING", 0xFFD76A, 2);
            for (ServerPlayer p : players(mob, 9)) mob.strike(p, Content.num(json, "power", .7));
            return true;
        });
    }
}
