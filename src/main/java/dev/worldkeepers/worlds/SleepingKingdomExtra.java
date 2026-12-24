package dev.worldkeepers.worlds;

import static dev.worldkeepers.worlds.SleepingKingdom.*;

import dev.worldkeepers.combat.Vis;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.Danger;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.ui.Feats;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import com.mojang.math.Transformation;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.*;

/** The toys of the dream: the King who breathes, the moon, the tournament, the castle that nods off, and arenas that turn over. */
public final class SleepingKingdomExtra {
    private static final String NS = "sleeping_kingdom", FLIP = NS + ".flip";
    private static final int BUTTER = 0xF3D98B, DUSK = 0x8FA3CF, LAVENDER = 0xB7A3CF, SWAP = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
    private static final ResourceLocation LIGHT = ResourceLocation.fromNamespaceAndPath(NS, "light");
    /** What the tricks of the fights hang on stays in its own layer. */
    private static final Set<String> KEEP = Set.of("queens_lamp", "standing_candle", "snuffed_candle", "gate_leaf", "dust_sheet", "elsewhere", "watch_bell", "dumb_bell", "hearsay", "settled", "bed_knob");
    private static final String[] MOON = {"Who's there?", "%s who?", "I don't know a %s who knocks at this hour.", "... Is it about the noise? That's him. Come in, then."};
    private static final int BREATH = 90, ROUND = 2400, NAP = 2200;
    private static final Map<UUID, Integer> KNOCKS = new HashMap<>(), POKES = new HashMap<>(), LOWEST = new HashMap<>();
    private static final Map<BlockPos, Integer> BELLY = new HashMap<>();
    private static final Set<UUID> PLAYING = new HashSet<>(), DUKES = new HashSet<>(), RIDING = new HashSet<>();
    private static final Set<UUID> SCENERY = new HashSet<>();
    private static final List<Display> VEILS = new ArrayList<>(), LAND = new ArrayList<>(), WAVE = new ArrayList<>();
    private static final Map<UUID, Double> SURF = new HashMap<>();
    private static long now, sneeze, round, nap, calmUntil, flipEnd;
    private static int points, knobs;
    private static boolean swapping;
    /** Until this moment the turning walls suffocate nobody. */
    static long turning;

    /** Shares of its health at which it falls asleep in the middle of the fight. */
    private static final Map<String, double[]> DOZES = Map.of("knocker_up", new double[]{.86, .55, .15}, "long_queue", new double[]{.84, .5, .18}, "osbert", new double[]{.8, .5, .2},
            "head_of_table", new double[]{.7, .2}, "waltzing_smith", new double[]{.75, .25}, "under_bed_nine", new double[]{.75, .25}, "commodores_pike", new double[]{.7, .2});
    private static final Map<String, String> PROPS = Map.of("knocker_up", "lit_window", "long_queue", "ticket_post");
    private static final List<Doze> DOZING = new ArrayList<>();
    private static ServerLevel turnedIn;

    private record Doze(WkMob mob, List<WkMob> props, long end) {}

    private SleepingKingdomExtra() {}

    static void init() {
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            for (Map<?, ?> map : List.of(KNOCKS, POKES, LOWEST, BELLY, SURF)) map.clear();
            for (Collection<?> c : List.of(PLAYING, DUKES, RIDING, SCENERY, VEILS, LAND, WAVE)) c.clear();
            DOZING.clear();
            turning = 0;
            turnedIn = null;
            now = sneeze = round = nap = calmUntil = flipEnd = points = knobs = 0;
            swapping = false;
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> DOZING.forEach(d -> wake(d, false)));
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            DOZING.removeIf(SleepingKingdomExtra::dozes);
            if (server.getTickCount() % 5 != 0 || swapping) return;
            // After a restart nobody remembers the end, only the fact is left.
            ServerLevel level = turnedIn != null ? turnedIn : dev.worldkeepers.Worldkeepers.level(server, NS);
            if (level != null && !Facts.get(server, FLIP).equals("unknown") && level.getGameTime() > flipEnd) turn(level, null);
        });
        ServerLivingEntityEvents.AFTER_DAMAGE.register((e, source, base, taken, blocked) -> {
            if (!(e instanceof WkMob mob) || !mob.contentId().startsWith(NS + ":")) return;
            double most = mob.getMaxHealth(), is = mob.getHealth() / most, was = is + taken / most;
            for (double at : DOZES.getOrDefault(mob.contentId().substring(NS.length() + 1), new double[0])) if (was > at && is <= at) Sched.in(1, () -> doze(mob));
        });
        ServerEntityEvents.ENTITY_LOAD.register((e, level) -> {
            if (e instanceof WkMob mob && mob.state() == WkMob.State.SIT && mob.contentId().startsWith(NS + ":") && DOZES.containsKey(mob.contentId().substring(NS.length() + 1))) mob.sit(0);
            if (e.getTags().contains("sk_scenery") && !SCENERY.contains(e.getUUID())) Sched.in(1, e::discard);
        });
        // What somebody builds in one layer can be stood on in the other.
        UseBlockCallback.EVENT.register((player, w, hand, hit) -> {
            if (!(player instanceof ServerPlayer p) || !here(w) || !(p.getItemInHand(hand).getItem() instanceof BlockItem)) return InteractionResult.PASS;
            BlockPos at = hit.getBlockPos().relative(hit.getDirection()), there = other(at);
            ServerLevel level = p.serverLevel();
            BlockState before = level.getBlockState(at);
            keepLoaded(level, there);
            Sched.in(1, () -> {
                BlockState after = level.getBlockState(at);
                if (after == before || after.isAir() || after.is(block("echo")) || after.getCollisionShape(level, at).isEmpty() || !level.isEmptyBlock(there) || !level.getEntities(null, new AABB(there)).isEmpty()) return;
                level.setBlock(there, block("echo").defaultBlockState(), 3);
                level.sendParticles(ParticleTypes.END_ROD, there.getX() + .5, there.getY() + .5, there.getZ() + .5, 12, .4, .4, .4, .02);
            });
            return InteractionResult.PASS;
        });
        PlayerBlockBreakEvents.AFTER.register((w, player, pos, state, entity) -> {
            if (here(w) && !state.is(block("echo")) && w.getBlockState(other(pos)).is(block("echo"))) w.setBlock(other(pos), Blocks.AIR.defaultBlockState(), 3);
        });
        use("poke", (p, level, pos, stack) -> {
            int n = POKES.merge(p.getUUID(), 1, Integer::sum);
            Fx.popup(level, Vec3.atCenterOf(pos), n % 5 == 0 ? "ah ..." : "boop", 0xFFB0C0, 1.2f);
            Fx.sound(level, Vec3.atCenterOf(pos), SoundEvents.SLIME_BLOCK_HIT, 1, 1.4f);
            if (n % 5 == 0 && dream(pos) && sneeze == 0) {
                sneeze = level.getGameTime() + 50;
                Feats.earn(p, NS + ":bless_you");
            }
            return true;
        });
        use("knock", (p, level, pos, stack) -> {
            BlockPos door = point(p, "moon_door"), room = point(p, "moon_room"), me = awake(p.blockPosition());
            if (door == null || room == null) return true;
            boolean inside = me.distSqr(room) < me.distSqr(door);
            int n = inside ? 3 : KNOCKS.merge(p.getUUID(), 1, Integer::sum) - 1;
            Fx.sound(level, Vec3.atCenterOf(pos), SoundEvents.WOOD_HIT, 1.4f, .7f);
            Fx.popup(level, Vec3.atCenterOf(pos).add(0, .8, 0), "KNOCK KNOCK", BUTTER, 1.2f);
            tell(p, "The Moon: " + (inside ? "Mind the step. It is a long one." : String.format(MOON[Math.min(n, 3)], p.getScoreboardName())));
            if (n < 3) return true;
            KNOCKS.remove(p.getUUID());
            Feats.earn(p, NS + ":knock_knock");
            carry(p, other(inside ? door : room));
            return true;
        });
        use("bigger", (p, level, pos, stack) -> {
            boolean inside = near(p, pos, "kings_dream", 30);
            BlockPos to = point(p, inside ? "head_door" : "kings_dream");
            if (to == null || !dream(pos)) {
                tell(p, "It opens on the back of the same door.");
                return true;
            }
            carry(p, other(to));
            if (inside) return true;
            Fx.title(p, Component("What the King is dreaming"), Component("Bigger inside"), 10, 50, 20);
            Hooks.signal(p, NS + ":kings_dream");
            Feats.earn(p, NS + ":through_the_beard");
            return true;
        });
        use("tuck", (p, level, pos, stack) -> {
            if (nap == 0) {
                if (dream(pos)) return true;
                if (awakeBoss(level, "osbert") != null || !Keeper.of(p).flag(NS + ":castle_asleep")) tell(p, "The whole castle is holding still. Somebody in here is still awake.");
                else yawn(p, level);
                return true;
            }
            for (int i = 0; i < 4; i++) {
                BlockPos k = point(p, "knob_" + (i + 1));
                if (k == null || !awake(pos).closerThan(k, 3) || (knobs & 1 << i) != 0) continue;
                knobs |= 1 << i;
                Fx.popup(level, Vec3.atCenterOf(pos).add(0, 1, 0), "TUCKED IN " + Integer.bitCount(knobs) + "/4", BUTTER, 1.5f);
                Fx.sound(level, Vec3.atCenterOf(pos), SoundEvents.WOOL_PLACE, 2, .6f);
                Vis.pillar(level, Vec3.atBottomCenterOf(pos), 1.4f, 30, BUTTER, 50);
            }
            return true;
        });
        use("tournament", (p, level, pos, stack) -> {
            if (round != 0 || !dream(pos)) {
                tell(p, round != 0 ? "Already on. Get up there!" : "Ding. Nobody comes. They are all asleep.");
                return true;
            }
            round = level.getGameTime() + ROUND;
            points = 0;
            level.getPlayers(o -> asleep(o) && near(o, o.blockPosition(), "pillow_ring", 30)).forEach(o -> PLAYING.add(o.getUUID()));
            Fx.sound(level, Vec3.atCenterOf(pos), SoundEvents.BELL_BLOCK, 3, 1.5f);
            comment(level, "DUKES! TO YOUR PILLOWS!");
            return true;
        });
        attacks();
    }

    private static net.minecraft.network.chat.Component Component(String text) {
        return net.minecraft.network.chat.Component.literal(text);
    }

    private static void carry(ServerPlayer p, BlockPos to) {
        ServerLevel level = p.serverLevel();
        keepLoaded(level, to);
        BlockPos at = safe(level, to);
        Fx.flash(p, 0xFFF3D98B, 9);
        p.teleportTo(level, at.getX() + .5, at.getY(), at.getZ() + .5, p.getYRot(), p.getXRot());
        p.resetFallDistance();
        Fx.sound(level, p.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 1, .8f);
    }

    /** What the tests may ask: the hint for somebody who looks for a person on the wrong side. */
    public static String wrongSide(ServerPlayer p) {
        return SleepingKingdom.wrongSide(p);
    }

    /** 0 while the castle stands, else the next bed knob that still sticks out. */
    static int knob() {
        if (nap == 0 || now < nap) return 0;
        for (int i = 0; i < 4; i++) if ((knobs & 1 << i) == 0) return i + 1;
        return 4;
    }

    /** In the tournament or on the flying castle. */
    static boolean playing(ServerPlayer p) {
        return round != 0 && PLAYING.contains(p.getUUID()) || nap != 0 && RIDING.contains(p.getUUID());
    }

    static void leave(ServerPlayer p) {
        AttributeInstance g = p.getAttribute(Attributes.GRAVITY);
        if (g != null && g.hasModifier(LIGHT)) g.removeModifier(LIGHT);
        LOWEST.remove(p.getUUID());
        SURF.remove(p.getUUID());
    }

    // --- every tick ---------------------------------------------------------------------------------------------------

    static void tick(ServerPlayer p, ServerLevel level) {
        UUID id = p.getUUID();
        if (!dream(p)) SURF.remove(id);
        AttributeInstance g = p.getAttribute(Attributes.GRAVITY);
        boolean light = dream(p) != turned(p), has = g != null && g.hasModifier(LIGHT);
        if (g != null && light != has) {
            if (light) g.addTransientModifier(new AttributeModifier(LIGHT, -.45, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            else g.removeModifier(LIGHT);
        }
        if (light && p.fallDistance > 0) p.fallDistance *= .9f;
        if (is(level, p.blockPosition(), "updraught")) {
            LOWEST.merge(id, p.getBlockY(), Math::min);
            if (!p.isShiftKeyDown()) p.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 5, 13, false, false, false));
            p.resetFallDistance();
            if (p.getBlockY() - LOWEST.get(id) > 38) Feats.earn(p, NS + ":fell_up");
        } else if (p.onGround()) LOWEST.remove(id);
        if (p.tickCount % 20 == 0) {
            if (asleep(p)) {
                if (near(p, p.blockPosition(), "belly", 16)) Hooks.signal(p, NS + ":on_the_king");
                if (near(p, p.blockPosition(), "head_door", 9)) Hooks.signal(p, NS + ":in_the_head");
            } else if (near(p, p.blockPosition(), "head_door", 8)) Feats.earn(p, NS + ":oldest_trick");
            else if (Facts.questState.apply(p, NS + ":housekeeping_book").startsWith("step") && near(p, p.blockPosition(), "hall", 26) && awakeBoss(level, "osbert") == null) {
                if (Keeper.of(p).flag(NS + ":castle_asleep")) Hooks.signal(p, NS + ":castle_landed");
                else if (nap == 0 && calmUntil < level.getGameTime()) yawn(p, level);
            }
        }
        if (now == level.getGameTime()) return;
        now = level.getGameTime();
        BlockPos ring = point(p, "pillow_ring");
        if (ring != null) {
            boolean seen = !level.getPlayers(o -> dream(o) && awake(o.blockPosition()).closerThan(ring, 95)).isEmpty();
            if (seen) breathe(level, other(ring), now);
            veils(p, level, seen);
        }
        surf(level, point(p, "surf_from"), point(p, "surf_to"));
        if (ring != null && round != 0) tournament(level, other(ring));
        if (nap != 0) sail(level, p);
    }

    // --- things that move ---------------------------------------------------------------------------------------------

    private static Display scenery(ServerLevel level, Vec3 at, String block, float w, float h, float d, int glide) {
        Display.BlockDisplay e = EntityType.BLOCK_DISPLAY.create(level);
        CompoundTag tag = e.saveWithoutId(new CompoundTag());
        ResourceLocation id = block.contains(":") ? ResourceLocation.parse(block) : ResourceLocation.fromNamespaceAndPath(NS, block);
        tag.put("block_state", NbtUtils.writeBlockState(BuiltInRegistries.BLOCK.get(id).defaultBlockState()));
        tag.putFloat("view_range", 4);
        tag.putInt("teleport_duration", glide);
        e.load(tag);
        e.addTag("sk_scenery");
        e.moveTo(at.x, at.y, at.z, 0, 0);
        pose(e, new Quaternionf(), new Vector3f(w, h, d), new Vector3f(w / 2, h, d / 2), 0);
        SCENERY.add(e.getUUID());
        level.addFreshEntity(e);
        return e;
    }

    /** pivot: the point of the scaled block that stays where the entity is. */
    private static void pose(Display e, Quaternionf turn, Vector3f size, Vector3f pivot, int ticks) {
        CompoundTag tag = e.saveWithoutId(new CompoundTag());
        tag.put("transformation", Transformation.EXTENDED_CODEC.encodeStart(NbtOps.INSTANCE, new Transformation(turn.transform(new Vector3f(pivot)).negate(), turn, size, new Quaternionf())).getOrThrow());
        tag.putInt("interpolation_duration", ticks);
        tag.putInt("start_interpolation", 0);
        e.load(tag);
    }

    private static void dropAlarms(ServerLevel level) {
        BlockPos yard = WorldSystem.find(level.getServer(), NS + ":sky_yard");
        if (yard == null) return;
        for (WkMob m : level.getEntitiesOfClass(WkMob.class, new AABB(other(yard)).inflate(80), e -> named(e, "alarm_clock") && e.getTags().contains("sk_scenery"))) {
            SCENERY.remove(m.getUUID());
            m.discard();
        }
    }

    private static void drop(List<Display> list) {
        for (Display d : list) {
            SCENERY.remove(d.getUUID());
            d.discard();
        }
        list.clear();
    }

    /** Thin curtains along the King's bed. They go in when he breathes in. */
    private static void veils(ServerPlayer p, ServerLevel level, boolean seen) {
        if (!seen || !VEILS.isEmpty() && VEILS.stream().anyMatch(Entity::isRemoved)) {
            drop(VEILS);
            return;
        }
        BlockPos mouth = point(p, "kings_mouth"), belly = point(p, "belly");
        if (mouth == null || belly == null || now % 45 != 0) return;
        Vec3 a = Vec3.atLowerCornerOf(belly.subtract(mouth)).multiply(1, 0, 1).normalize(), side = new Vec3(-a.z, 0, a.x), from = Vec3.atBottomCenterOf(other(mouth)).add(0, 37.5, 0);
        boolean x = Math.abs(a.x) > .5;
        float w = 12, h = 46;
        if (VEILS.isEmpty()) for (int i = 0; i < 10; i++) VEILS.add(scenery(level, from.add(a.scale(-14 + i / 2 * 25)).add(side.scale(i % 2 == 0 ? 46 : -46)), i / 2 % 2 == 0 ? "minecraft:pink_stained_glass" : "minecraft:white_stained_glass", x ? w : .1f, h, x ? .1f : w, 0));
        float swing = now % 90 == 0 ? .13f : -.09f;
        for (int i = 0; i < VEILS.size(); i++) pose(VEILS.get(i), new Quaternionf().rotateAxis(swing * (i % 2 == 0 ? 1 : -1) * (.7f + i % 3 * .3f), (float) a.x, 0, (float) a.z), new Vector3f(x ? w : .1f, h, x ? .1f : w), new Vector3f(x ? w / 2 : .05f, h, x ? .05f : w / 2), 44);
    }

    /** One long roll of blanket every twelve seconds. Whoever stands in front of it is taken along. */
    private static void surf(ServerLevel level, BlockPos from, BlockPos to) {
        if (from == null || to == null) return;
        Vec3 a = Vec3.atBottomCenterOf(other(from)), way = Vec3.atBottomCenterOf(other(to)).subtract(a).multiply(1, 0, 1), dir = way.normalize();
        double length = way.length(), front = now % 240 * .8;
        List<ServerPlayer> near = level.getPlayers(o -> dream(o) && o.position().subtract(a.add(way.scale(.5))).horizontalDistance() < 90);
        if (near.isEmpty() || front >= length) {
            drop(WAVE);
            near.forEach(o -> ashore(o));
            for (UUID id : List.copyOf(SURF.keySet())) {
                if (level.getPlayerByUUID(id) instanceof ServerPlayer o) ashore(o);
                else SURF.remove(id);
            }
            return;
        }
        Vec3 at = a.add(dir.scale(front));
        double y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(at.x), (int) Math.floor(at.z));
        boolean x = Math.abs(dir.x) > .5;
        if (WAVE.isEmpty()) {
            WAVE.add(scenery(level, new Vec3(at.x, y + 2.6, at.z), "sky_quilt", x ? 4 : 20, 4, x ? 20 : 4, 3));
            WAVE.add(scenery(level, new Vec3(at.x, y + 3.4, at.z), "cloudstuff", x ? 2.4f : 19, 1, x ? 19 : 2.4f, 3));
        } else if (now % 2 == 0) for (int i = 0; i < 2; i++) WAVE.get(i).moveTo(at.x, y + 2.6 + i * .8, at.z, 0, 0);
        for (ServerPlayer p : near) {
            Vec3 d = p.position().subtract(at);
            double along = d.x * dir.x + d.z * dir.z, across = Math.abs(d.x * dir.z - d.z * dir.x);
            boolean on = across < 11 && along > -2.5 && along < 4 && Math.abs(p.getY() - y - 2) < 5 && !p.isShiftKeyDown();
            if (!on) {
                if (SURF.containsKey(p.getUUID())) ashore(p);
                continue;
            }
            double start = SURF.computeIfAbsent(p.getUUID(), k -> front);
            Fx.launch(p, dir.scale(.8 + (1 - along) * .05).add(0, Math.clamp((y + 3.4 - p.getY()) * .3, -.3, .5), 0));
            if (now % 10 == 0) tell(p, (int) (front - start) + " blocks");
            if (front - start > length - 22) Feats.earn(p, NS + ":waves");
            SURF.put(p.getUUID(), start);
        }
        for (UUID id : List.copyOf(SURF.keySet())) {
            if (near.stream().anyMatch(o -> o.getUUID().equals(id))) continue;
            if (level.getPlayerByUUID(id) instanceof ServerPlayer o) ashore(o);
            else SURF.remove(id);
        }
    }

    private static void ashore(ServerPlayer p) {
        Double start = SURF.remove(p.getUUID());
        if (start == null) return;
        double far = Math.min(now % 240 * .8, 114) - start;
        if (far > 8 && Feats.record(p, NS + ":blanket_surf", Math.floor(far))) tell(p, (int) far + " blocks! Your longest yet.");
    }

    /** What the sleeping castle leaves behind, and what it passes: the land falls away as a quilt, houses drift by on their pillows. */
    private static void land(ServerLevel level, Vec3 c, long t) {
        String[] quilts = {"sky_quilt", "mint_quilt", "rose_quilt", "tea_quilt", "plum_quilt"};
        if (t == 2) {
            for (int i = 0; i < 25; i++) LAND.add(scenery(level, c.add((i % 5 - 2) * 27, -16, (i / 5 - 2) * 27), quilts[(i * 3 + i / 5) % 5], 27, 1, 27, 48));
            for (int i = 0; i < 6; i++) {
                Vec3 at = c.add(70 - i * 26, 2 + i % 3 * 11, (i % 2 == 0 ? 1 : -1) * (46 + i % 3 * 8));
                LAND.add(scenery(level, at, i % 2 == 0 ? "minecraft:white_wool" : "rose_quilt", 13, 3, 11, 48));
                LAND.add(scenery(level, at.add(0, 5, 0), "butter_plaster", 7, 5, 6, 48));
                LAND.add(scenery(level, at.add(0, 7, 0), "tearose_tile", 9, 2, 8, 48));
                LAND.add(scenery(level, at.add(0, 8.5, 0), "tearose_tile", 6, 1.5f, 5, 48));
                LAND.add(scenery(level, at.add(0, 3.4, 3.2), "nightlight", 1.4f, 1.6f, .3f, 48));
            }
        }
        if (LAND.isEmpty() || t % 48 != 4) return;
        for (int i = 0; i < LAND.size(); i++) {
            Display d = LAND.get(i);
            if (i < 25) d.moveTo(d.getX() - 6, Math.max(d.getY() - 13, level.getMinBuildHeight() + 4), d.getZ(), 0, 0);
            else {
                boolean wrap = d.getX() < c.x - 72;
                d.moveTo(d.getX() + (wrap ? 150 : -13), d.getY() + (i / 5 % 2 == 0 ? 1.5 : -1.5) * (t / 48 % 2 == 0 ? 1 : -1), d.getZ(), 0, 0);
            }
        }
    }

    // --- the King -----------------------------------------------------------------------------------------------------

    public static void breathe(ServerLevel level, BlockPos mid, long now) {
        int t = (int) (now % BREATH);
        Vec3 c = Vec3.atBottomCenterOf(mid);
        if (sneeze != 0 && sneeze - now == 50 || sneeze - now == 25) Fx.popup(level, c.add(0, 8, 0), sneeze - now > 30 ? "AH ..." : "AAAH ...", 0xFFFFFF, 4);
        if (sneeze != 0 && now >= sneeze) {
            sneeze = 0;
            Fx.popup(level, c.add(0, 10, 0), "TCHOOO!", 0xFFFFFF, 7);
            Fx.shake(level, c, 60, 3, 20);
            Fx.sound(level, c, SoundEvents.GENERIC_EXPLODE.value(), 3, .6f);
            level.sendParticles(ParticleTypes.CLOUD, c.x, c.y + 4, c.z, 200, 10, 3, 10, .3);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(mid).inflate(34, 18, 34), e -> !e.isShiftKeyDown() && !(e instanceof WkMob m && m.kind().equals("npc")))) {
                Fx.launch(e, e.position().subtract(c).multiply(1, 0, 1).normalize().scale(.7).add(0, 1.5, 0));
                e.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 160, 0, false, false));
            }
        }
        if (t == 0) {
            BELLY.clear();
            Fx.sound(level, c, SoundEvents.FOX_SLEEP, 5, .5f);
            for (int x = -11; x <= 11; x++)
                for (int z = -11; z <= 11; z++) {
                    BlockPos.MutableBlockPos q = mid.offset(x, 9, z).mutable();
                    while (q.getY() > mid.getY() - 9 && (level.isEmptyBlock(q) || is(level, q, "breath_quilt"))) {
                        if (is(level, q, "breath_quilt")) level.setBlock(q, Blocks.AIR.defaultBlockState(), SWAP);
                        q.move(0, -1, 0);
                    }
                    if (is(level, q, "beard") || q.distToCenterSqr(c.x, q.getY(), c.z) > 121) continue;
                    BELLY.put(q.immutable(), (int) Math.sqrt(x * x + z * z));
                }
        }
        if (t == 45) Fx.popup(level, c.add(-30, 22, 0), "Zzz", DUSK, 5);
        for (int i = 1; i <= 3; i++) {
            int r = 14 - i * 3, layer = i;
            if (t == i * 9 - 3) for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(mid).inflate(r, 6, r), LivingEntity::onGround)) if (e.distanceToSqr(c.x, e.getY(), c.z) < r * r) Fx.push(e, new Vec3(0, .5, 0));
            if (t == i * 9 || t == 72 - i * 8) BELLY.forEach((q, d) -> {
                BlockPos up = q.above(layer);
                if (d > r) return;
                if (t == layer * 9 && level.isEmptyBlock(up)) level.setBlock(up, block("breath_quilt").defaultBlockState(), SWAP);
                else if (t != layer * 9 && is(level, up, "breath_quilt")) level.setBlock(up, Blocks.AIR.defaultBlockState(), SWAP);
            });
            // The push above only takes who stands. Whoever jumps in this very moment is set on top.
            if (t == i * 9) for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, new AABB(mid).inflate(r, 6, r), p -> !p.isSpectator() && !p.isPassenger())) {
                for (int up = 0; up < 4 && !level.noCollision(p); up++) p.teleportRelative(0, 1, 0);
            }
        }
    }

    // --- the tournament -----------------------------------------------------------------------------------------------

    private static void comment(ServerLevel level, String text) {
        for (UUID id : PLAYING) if (level.getPlayerByUUID(id) instanceof ServerPlayer p) p.sendSystemMessage(Component("The Duke of Commentary: " + text));
    }

    /** Dukes are never hurt. They are only moved, a long way. */
    static boolean fluffed(WkMob mob, ServerPlayer p) {
        boolean earl = named(mob, "pillow_earl");
        if (!earl && !named(mob, "pillow_duke")) return false;
        if (mob.invulnerableTime > 10) return true;
        mob.invulnerableTime = 18;
        String held = BuiltInRegistries.ITEM.getKey(p.getMainHandItem().getItem()).getPath();
        double power = (earl ? .8 : 1.15) * (held.endsWith("pillow") ? 1.5 : 1) * (p.isSprinting() ? 1.25 : 1);
        Fx.launch(mob, mob.position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(power).add(0, .5, 0));
        mob.stagger(15);
        Fx.popup((ServerLevel) mob.level(), mob.getEyePosition(), "FLUMP", 0xFFFFFF, 1.3f);
        Fx.sound(mob.level(), mob.position(), SoundEvents.WOOL_HIT, 2, .7f);
        ((ServerLevel) mob.level()).sendParticles(ParticleTypes.WHITE_ASH, mob.getX(), mob.getY() + 1, mob.getZ(), 40, .5, .6, .5, .1);
        return true;
    }

    private static void tournament(ServerLevel level, BlockPos mid) {
        long left = round - now;
        PLAYING.removeIf(id -> !(level.getPlayerByUUID(id) instanceof ServerPlayer p) || !asleep(p) || !p.isAlive());
        level.getPlayers(o -> asleep(o) && o.isAlive() && near(o, o.blockPosition(), "pillow_ring", 34)).forEach(o -> PLAYING.add(o.getUUID()));
        for (UUID id : List.copyOf(DUKES)) {
            if (level.getEntity(id) instanceof WkMob d && d.isAlive() && left > 0 && !PLAYING.isEmpty()) {
                if (d.getY() > mid.getY() - 6 && d.position().subtract(Vec3.atCenterOf(mid)).horizontalDistance() < 16) continue;
                points++;
                Fx.popup(level, d.getEyePosition(), "OFF THE KING! " + points, BUTTER, 1.6f);
                Fx.sound(level, d.position(), SoundEvents.NOTE_BLOCK_BELL.value(), 2, 1 + points % 8 * .1f);
                PLAYING.forEach(o -> Feats.count(level.getServer().getPlayerList().getPlayer(o), NS + ":duke_bane", 1));
                if (points == 10) comment(level, "Ten! He is awake, that one!");
                if (points == 20) comment(level, "TWENTY! I have dropped my tea!");
                d.discard();
            } else if (level.getEntity(id) instanceof WkMob d) d.discard();
            SCENERY.remove(id);
            DUKES.remove(id);
        }
        if (left <= 0 || PLAYING.isEmpty()) {
            for (UUID id : PLAYING) if (level.getPlayerByUUID(id) instanceof ServerPlayer p) prize(p);
            round = 0;
            PLAYING.clear();
            return;
        }
        for (UUID id : PLAYING) {
            ServerPlayer p = (ServerPlayer) level.getPlayerByUUID(id);
            if (left % 20 == 0) tell(p, left / 1200 + ":" + String.format("%02d", left / 20 % 60) + "   " + points + " dukes off the King");
            if (p.getY() > mid.getY() - 9 && p.blockPosition().closerThan(mid, 34)) continue;
            points = Math.max(0, points - 2);
            carry(p, mid);
            Fx.popup(level, p.getEyePosition(), "−2. Back on!", 0xFFB0C0, 1.4f);
        }
        if (left == 1200 || left == 400) sneeze = now + 50;
        if (left % 12 != 0 || DUKES.size() >= 4 + (ROUND - left) / 480) return;
        double a = level.random.nextDouble() * Math.PI * 2;
        WkMob d = MobSystem.spawn(level, NS + (left % 60 == 0 ? ":pillow_earl" : ":pillow_duke"), safe(level, mid.offset((int) (Math.cos(a) * 8), 3, (int) (Math.sin(a) * 8))));
        if (d == null) return;
        d.addTag("sk_scenery");
        SCENERY.add(d.getUUID());
        DUKES.add(d.getUUID());
        d.setTarget((ServerPlayer) level.getPlayerByUUID(PLAYING.iterator().next()));
    }

    private static void prize(ServerPlayer p) {
        boolean best = Feats.record(p, NS + ":pillow_fight", points);
        Fx.title(p, Component(points + " dukes"), Component(points >= 26 ? "Undefeated since the Lying-Down" : points >= 20 ? "They are cheering" : points >= 10 ? "Respectable" : "The dukes were very kind about it"), 5, 60, 20);
        if (best) p.sendSystemMessage(Component("The Duke of Commentary: A new record! I shall tell everybody, slowly."));
        if (points >= 10) {
            Hooks.signal(p, NS + ":pillow_ten");
            Hooks.run(p, List.of("give:" + NS + ":dreamweave*1"));
        }
        if (points >= 20) {
            Feats.earn(p, NS + ":fluffed");
            Hooks.run(p, List.of("give:" + NS + ":dreamweave*2"));
        }
        if (points < 26 || Keeper.of(p).flag(NS + ":champion")) return;
        Keeper.of(p).flag(NS + ":champion", true);
        Hooks.run(p, List.of("give:" + NS + ":champions_pillow*1"));
    }

    // --- the castle falls asleep ----------------------------------------------------------------------------------------

    private static void yawn(ServerPlayer first, ServerLevel level) {
        BlockPos hall = point(first, "hall"), sky = point(first, "sky_hall");
        if (hall == null || sky == null) return;
        nap = level.getGameTime() + 70;
        knobs = 0;
        RIDING.clear();
        Vec3 c = Vec3.atCenterOf(hall);
        keepLoaded(level, other(sky));
        Fx.popup(level, c.add(0, 5, 0), "yaaAAAWN", DUSK, 5);
        Fx.sound(level, c, SoundEvents.ENDER_DRAGON_GROWL, 2, .5f);
        Fx.shake(level, c, 60, 2.5f, 70);
        for (ServerPlayer p : level.getPlayers(o -> !asleep(o) && o.blockPosition().closerThan(hall, 40))) {
            RIDING.add(p.getUUID());
            Fx.title(p, Component("The castle is falling asleep"), Component("It had been waiting for him to go first"), 10, 60, 10);
        }
    }

    private static void sail(ServerLevel level, ServerPlayer any) {
        long t = now - nap;
        BlockPos hall = other(point(any, "sky_hall")), yard = other(point(any, "sky_yard"));
        if (t < 0) return;
        if (t == 0) {
            for (UUID id : List.copyOf(RIDING)) {
                if (!(level.getPlayerByUUID(id) instanceof ServerPlayer p) || asleep(p) || !p.isAlive()) {
                    RIDING.remove(id);
                    continue;
                }
                Fx.flash(p, 0xFFF3D98B, 24);
                lieDown(p, hall);
                Fx.title(p, Component("... and off it goes"), Component("Right-click the four golden bed knobs, outside at the corners"), 10, 80, 20);
            }
        }
        RIDING.removeIf(id -> !(level.getPlayerByUUID(id) instanceof ServerPlayer p) || !p.isAlive() || !asleep(p) || !p.blockPosition().closerThan(yard, 200));
        if (RIDING.isEmpty()) {
            drop(LAND);
            dropAlarms(level);
            nap = 0;
            calmUntil = now + 200;
            return;
        }
        Vec3 c = Vec3.atCenterOf(yard);
        land(level, c, t);
        boolean down = knobs == 15 || t > NAP;
        double a = now * .021;
        for (UUID id : RIDING) {
            ServerPlayer p = (ServerPlayer) level.getPlayerByUUID(id);
            // The land goes by underneath: clouds and lights stream past the walls.
            for (int i = 0; i < 5; i++) {
                double s = (level.random.nextDouble() - .5) * 90, y = p.getY() - 14 + level.random.nextDouble() * 34;
                level.sendParticles(p, i == 0 ? ParticleTypes.END_ROD : ParticleTypes.CLOUD, true, c.x + 42, y, c.z + s, 0, -1.6, .02, 0, 1);
            }
            if (p.getY() < yard.getY() - 26) {
                carry(p, yard);
                tell(p, "The castle noticed. It went round and caught you.");
            }
            if (t % 80 == 60 && !p.isShiftKeyDown() && p.onGround()) Fx.launch(p, p.getKnownMovement().add(Math.cos(a) * (.75 - Integer.bitCount(knobs) * .15), .25, Math.sin(a) * (.75 - Integer.bitCount(knobs) * .15)));
            if (t % 20 == 0) tell(p, "Bed knobs tucked in: " + Integer.bitCount(knobs) + " of 4" + (t % 80 == 40 ? "   Hold on: sneak now!" : ""));
        }
        if (t % 80 == 40) Fx.sound(level, c, SoundEvents.CHEST_OPEN, 4, .5f);
        if (t % 80 == 60) {
            Fx.popup(level, c.add(0, 5, 0), "ROLLS OVER", DUSK, 3);
            Fx.shake(level, c, 80, 2, 16);
        }
        if (t == 260 && MobSystem.spawn(level, NS + ":alarm_clock", safe(level, yard)) instanceof WkMob clock) {
            clock.addTag("sk_scenery");
            SCENERY.add(clock.getUUID());
        }
        if (!down) return;
        long secs = t / 20;
        drop(LAND);
        dropAlarms(level);
        nap = 0;
        calmUntil = now + 200;
        Fx.popup(level, c.add(0, 6, 0), "zzz", BUTTER, 5);
        for (UUID id : RIDING) {
            ServerPlayer p = (ServerPlayer) level.getPlayerByUUID(id);
            Keeper.of(p).flag(NS + ":castle_asleep", true);
            if (knobs == 15) {
                Feats.earn(p, NS + ":tucked_in");
                Feats.record(p, NS + ":castle_tuck", secs);
            }
            rise(p);
            Fx.title(p, Component("Fast asleep"), Component(knobs == 15 ? "It put you down very carefully" : "It came down by itself. In its own time"), 10, 60, 20);
            Fx.shake(level, p.position(), 20, 3, 14);
            Hooks.signal(p, NS + ":castle_landed");
        }
        RIDING.clear();
    }

    // --- arenas that turn over ------------------------------------------------------------------------------------------

    /** x y z of the middle, awake, and how many rings of blocks have changed places. */
    private static int[] flipped(ServerLevel level) {
        String f = Facts.get(level.getServer(), FLIP);
        return f.equals("unknown") || f.isEmpty() ? null : Arrays.stream(f.split(" ")).mapToInt(Integer::parseInt).toArray();
    }

    private static boolean turned(ServerPlayer p) {
        if (flipEnd == 0) return false;
        int[] f = flipped(p.serverLevel());
        BlockPos at = awake(p.blockPosition());
        return f != null && Math.hypot(at.getX() - f[0], at.getZ() - f[2]) <= f[3] && Math.abs(at.getY() - f[1] - 6) < 9;
    }

    /** Swaps a round piece of the two layers, ring after ring. The same swap again puts everything back, player blocks included. */
    public static void turn(ServerLevel level, BlockPos center) {
        int[] f = flipped(level);
        if (swapping || f == null && center == null) return;
        BlockPos mid = f != null ? new BlockPos(f[0], f[1], f[2]) : awake(center);
        int rings = f != null ? f[3] : 15;
        boolean back = f != null;
        swapping = true;
        turning = level.getGameTime() + rings + 20;
        turnedIn = back ? null : level;
        flipEnd = back ? 0 : level.getGameTime() + 320;
        keepLoaded(level, mid);
        keepLoaded(level, other(mid));
        for (int i = 0; i <= rings; i++) {
            int r = back ? rings - i : i;
            boolean last = i == rings;
            Sched.in(i + 1, () -> {
                ring(level, mid, r);
                Facts.set(level.getServer(), FLIP, back ? r == 0 ? "unknown" : mid.getX() + " " + mid.getY() + " " + mid.getZ() + " " + (r - 1) : mid.getX() + " " + mid.getY() + " " + mid.getZ() + " " + r);
                if (!last) {
                    for (BlockPos m : List.of(mid, other(mid))) for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, new AABB(m).inflate(17, 14, 17))) free(level, p);
                    return;
                }
                swapping = false;
                for (BlockPos m : List.of(mid, other(mid))) for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(m).inflate(17, 14, 17))) {
                    free(level, e);
                }
            });
        }
    }

    /** Whoever stands in something that was air a moment ago is put beside it. */
    private static void free(ServerLevel level, LivingEntity e) {
        if (e.isSpectator() || level.noCollision(e)) return;
        BlockPos to = safe(level, e.blockPosition());
        e.teleportTo(to.getX() + .5, to.getY(), to.getZ() + .5);
    }

    private static void ring(ServerLevel level, BlockPos mid, int r) {
        for (int x = -r; x <= r; x++)
            for (int z = -r; z <= r; z++) {
                if ((int) Math.sqrt(x * x + z * z) != r) continue;
                for (int y = -1; y <= 13; y++) {
                    BlockPos a = mid.offset(x, y, z), b = other(a);
                    BlockState s = level.getBlockState(a), d = level.getBlockState(b);
                    if (s == d || s.hasBlockEntity() || d.hasBlockEntity() || keep(s) || keep(d)) continue;
                    // The floor stays a floor on both sides.
                    if (y <= 0 && (s.getCollisionShape(level, a).isEmpty() || d.getCollisionShape(level, b).isEmpty())) continue;
                    level.setBlock(a, d, SWAP);
                    level.setBlock(b, s, SWAP);
                }
            }
    }

    private static boolean keep(BlockState s) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(s.getBlock());
        return id.getNamespace().equals(NS) && (KEEP.contains(id.getPath()) || id.getPath().contains("cupboard") || id.getPath().contains("bell") || id.getPath().contains("sleeper"));
    }

    /** It falls asleep on its feet and the fight goes on in its dream: the arena turns over, and what it dreams of has to be knocked out. */
    public static void doze(WkMob mob) {
        if (!mob.isAlive() || mob.state() == WkMob.State.KNEEL || mob.state() == WkMob.State.SIT || !(mob.level() instanceof ServerLevel level)) return;
        boolean big = mob.def().kind.equals("boss");
        int n = big ? 3 : 2;
        mob.sit(6000);
        List<WkMob> props = new ArrayList<>();
        double turn = mob.getRandom().nextDouble() * Math.PI * 2;
        for (int i = 0; i < n; i++) {
            double a = turn + i * Math.PI * 2 / n;
            WkMob w = MobSystem.spawn(level, NS + ":" + PROPS.getOrDefault(mob.contentId().substring(NS.length() + 1), "night_light"), safe(level, BlockPos.containing(mob.position().add(Math.cos(a) * 7, 0, Math.sin(a) * 7))));
            if (w == null) continue;
            w.addTag("sk_scenery");
            SCENERY.add(w.getUUID());
            props.add(w);
        }
        DOZING.add(new Doze(mob, props, level.getGameTime() + (big ? 300 : 180)));
        if (big && flipped(level) == null) turn(level, mob.blockPosition());
        Danger.wave(level, mob.position(), 16, .8, BUTTER);
        Fx.popup(level, mob.getEyePosition().add(0, 1, 0), big ? "THE OTHER SIDE" : "Zzz", BUTTER, big ? 3 : 2);
        Fx.shake(level, mob.position(), 30, 2, 20);
        Fx.sound(level, mob.position(), SoundEvents.AMETHYST_BLOCK_RESONATE, 4, .5f);
        for (ServerPlayer p : watching(mob)) {
            Fx.flash(p, 0x88F3D98B, 14);
            tell(p, "Asleep: nothing hurts it now. Smash the " + (n == 3 ? "three" : "two") + " lights around it to wake it up.");
        }
    }

    private static List<ServerPlayer> watching(WkMob mob) {
        BlockPos mid = awake(mob.blockPosition());
        return ((ServerLevel) mob.level()).getPlayers(p -> p.isAlive() && !p.isSpectator() && awake(p.blockPosition()).closerThan(mid, 40));
    }

    /** One tick of such a dream. True when it is over. */
    private static boolean dozes(Doze d) {
        ServerLevel level = (ServerLevel) d.mob.level();
        long t = level.getGameTime();
        List<ServerPlayer> here = watching(d.mob);
        d.props.removeIf(w -> !w.isAlive());
        if (d.props.isEmpty() || t > d.end || here.isEmpty() || !d.mob.isAlive() || d.mob.isRemoved() || d.mob.state() != WkMob.State.SIT) {
            wake(d, d.props.isEmpty() && d.mob.isAlive());
            return true;
        }
        if (t % 24 == 0) Fx.popup(level, d.mob.getEyePosition().add(0, .8, 0), "Zzz", LAVENDER, 1.6f);
        if (t % 6 == 0) for (WkMob w : d.props) Fx.line(level, ParticleTypes.WAX_ON, w.getEyePosition(), d.mob.getEyePosition(), .9);
        // One pillow at a time, for whoever comes next.
        if (t % 40 != 0 || t > d.end - 30) return false;
        Vec3 at = here.get(level.random.nextInt(here.size())).position();
        Danger.ring(level, at, 3, 28, LAVENDER);
        Sched.in(28, () -> {
            if (!DOZING.contains(d)) return;
            Fx.popup(level, at.add(0, 1, 0), "FLUMP", 0xFFFFFF, 1.4f);
            Fx.sound(level, at, SoundEvents.WOOL_FALL, 2, .5f);
            level.sendParticles(ParticleTypes.CLOUD, at.x, at.y + .4, at.z, 30, 1.4, .3, 1.4, .05);
            for (ServerPlayer p : watching(d.mob)) if (p.position().distanceTo(at) < 3 && d.mob.strike(p, .5)) Fx.launch(p, new Vec3(0, .6, 0));
        });
        return false;
    }

    private static void wake(Doze d, boolean won) {
        d.props.forEach(Entity::discard);
        if (d.mob.state() == WkMob.State.SIT) d.mob.sit(0);
        if (d.mob.def().kind.equals("boss")) flipEnd = Math.min(flipEnd, d.mob.level().getGameTime());
        if (!won) return;
        d.mob.say("... What? Who's there?");
        // Later than its own first thought, or it would shake it off.
        Sched.in(2, () -> d.mob.stagger(90));
    }

    private static void attacks() {
        attack("all_windows", (mob, target, json, tick) -> {
            ServerLevel level = (ServerLevel) mob.level();
            Vec3 mid = mob.position();
            double turn = mob.getId() + (now - tick) * .37;
            for (int i = 0; i < 4; i++) {
                double a = turn + i * Math.PI / 4;
                Vec3 dir = new Vec3(Math.cos(a), 0, Math.sin(a)), from = mid.subtract(dir.scale(17));
                if (tick == 0) Danger.line(level, from, Math.toDegrees(Math.atan2(-dir.x, dir.z)), 34, 2.4, 24, 0xFFD36A);
                if (tick != 24) continue;
                Vis.beam(level, from.add(0, 1, 0), mid.add(dir.scale(17)).add(0, 1, 0), 1.2f, 0xFFD36A, 10);
                for (ServerPlayer p : players(mob, 18)) {
                    Vec3 d = p.position().subtract(from);
                    if (Math.abs(d.x * dir.z - d.z * dir.x) < 1.2) mob.strike(p, Content.num(json, "power", .8));
                }
            }
            if (tick == 24) {
                Fx.popup(level, mid.add(0, 4, 0), "TAP TAP TAP TAP", 0xFFD36A, 2);
                Fx.sound(level, mid, SoundEvents.TRIDENT_THROW.value(), 2, 1.2f);
            }
            return tick >= 24;
        });
        attack("ring_ring", (mob, target, json, tick) -> {
            ServerLevel level = (ServerLevel) mob.level();
            if (tick == 0) Danger.ring(level, mob.position(), 9, 30, 0xFFD76A);
            if (tick % 3 == 0) Fx.sound(level, mob.position(), SoundEvents.NOTE_BLOCK_BELL.value(), 1.5f, tick % 6 == 0 ? 1.8f : 1.5f);
            if (tick < 30) return false;
            Fx.popup(level, mob.getEyePosition(), "RRRRING", 0xFFD76A, 2);
            for (ServerPlayer p : players(mob, 9)) if (mob.strike(p, Content.num(json, "power", .7)) && asleep(p) && !RIDING.contains(p.getUUID())) rise(p);
            return true;
        });
        attack("pillow", (mob, target, json, tick) -> {
            Vec3 d = target.position().subtract(mob.position()).multiply(1, 0, 1);
            if (d.length() > Content.num(json, "range", 3.2) + 1 || !mob.strike(target, Content.num(json, "power", .2))) return true;
            Fx.launch(target, d.normalize().scale(.75).add(0, .4, 0));
            Fx.popup((ServerLevel) mob.level(), target.getEyePosition(), "FLUMP", 0xFFFFFF, 1.2f);
            return true;
        });
    }
}
