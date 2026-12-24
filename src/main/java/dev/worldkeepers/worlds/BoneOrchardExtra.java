package dev.worldkeepers.worlds;

import net.minecraft.world.InteractionResult;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import dev.worldkeepers.combat.CombatSystem;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.ride.Ride;
import dev.worldkeepers.ui.Feats;
import dev.worldkeepers.world.WorldSystem;
import it.unimi.dsi.fastutil.shorts.ShortOpenHashSet;
import it.unimi.dsi.fastutil.shorts.ShortSet;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.*;

import static dev.worldkeepers.worlds.BoneOrchard.*;

/** What happens beside the memories: Mulch gets up, skittles, six dark eyes. */
final class BoneOrchardExtra {
    private static Walk walk;
    private static Bowl bowl;

    private BoneOrchardExtra() {}

    static void init() {
        Hooks.use(id("walk_bell"), (p, level, pos, stack) -> {
            ding(level, p.position(), .5f);
            if (walk != null) tell(p, "He is already up.");
            else if (!Facts.get(p.server, id("stage_mulch")).equals("5")) tell(p, "It wakes somebody who is not finished yet. Ring it when his eyes are open.");
            else walk = Walk.start(p);
            return true;
        });
        Hooks.use(id("skittle_bell"), (p, level, pos, stack) -> {
            ding(level, p.position(), 1.2f);
            if (bowl != null) tell(p, "The ball is busy.");
            else bowl = Bowl.start(p);
            return true;
        });
        Hooks.use(id("eye_wick"), BoneOrchardExtra::wick);
        Hooks.use(id("cheek"), BoneOrchardExtra::cheek);
        // Bells and beds are hit with whatever is in the hand. A bed people have built themselves can only be dug up.
        Map<String, String> hits = Map.of("lead_bell_block", "lead_bell", "walk_bell", "walk_bell", "skittle_bell", "skittle_bell", "eye_wick", "eye_wick", "bone_bed", "bed");
        for (String b : hits.keySet()) CombatSystem.ANSWERS.add(id(b));
        AttackBlockCallback.EVENT.register((player, level, hand, pos, side) -> {
            ResourceLocation b = BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock());
            String use = b.getNamespace().equals("bone_orchard") ? hits.get(b.getPath()) : null;
            if (player instanceof ServerPlayer p && use != null && (!use.equals("bed") || BoneOrchard.giants(p.serverLevel(), pos))) Hooks.USES.get(id(use)).use(p, p.serverLevel(), pos, p.getMainHandItem());
            return InteractionResult.PASS;
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (walk != null && walk.tick()) walk = null;
            if (bowl != null && bowl.tick()) bowl = null;
        });
        ServerPlayConnectionEvents.DISCONNECT.register((h, server) -> {
            if (walk != null) walk.off(h.player);
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            if (walk != null) List.copyOf(walk.riders).forEach(walk::off);
            walk = null;
            bowl = null;
            BOARS.clear();
        });
    }

    /** Once a second for everybody in the orchard. */
    static void second(ServerPlayer p) {
        if (!Worldkeepers.ns(p.level()).equals("bone_orchard")) return;
        if (Keeper.of(p).tag().getBoolean("mulch_ride") && (walk == null || !walk.riders.contains(p))) {
            Keeper.of(p).tag().remove("mulch_ride");
            p.resetFallDistance();
            WorldSystem.warp(p, id("mulch_crown"));
        }
        if (at(p, "chart_top", 7)) Feats.earn(p, id("chart"));
        if (at(p, "mulch_knee", 4)) Feats.earn(p, id("on_the_knee"));
        boars(p);
    }

    private static final Map<UUID, WkMob> BOARS = new HashMap<>();

    /** Whoever hunts for Vetch's quest finds one boar at a time on the Furrow, whatever else lives there. */
    static void boars(ServerPlayer p) {
        WkMob now = BOARS.get(p.getUUID());
        if (now != null && now.isAlive()) {
            if (now.level() != p.level() || now.distanceTo(p) > 60) now.discard();
            else return;
        }
        if (p.tickCount % 100 >= 20 || !p.isAlive() || p.isSpectator() || !Facts.questState.apply(p, id("own_bone")).contains("step:hunt")) return;
        ServerLevel level = p.serverLevel();
        WorldSystem.Site furrow = WorldSystem.site(p.server, id("furrow"));
        if (furrow == null || !furrow.box().inflatedBy(24).isInside(p.blockPosition())) return;
        for (int i = 0; i < 12; i++) {
            Vec3 v = p.position().add(new Vec3(16 + p.getRandom().nextInt(6), 0, 0).yRot(p.getRandom().nextFloat() * Mth.TWO_PI));
            BlockPos at = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(v));
            if (Math.abs(at.getY() - p.getY()) > 7 || !level.getFluidState(at.below()).isEmpty()) continue;
            WkMob boar = MobSystem.spawn(level, id("root_boar"), at);
            if (boar == null) return;
            BOARS.put(p.getUUID(), boar);
            Fx.popup(level, boar.getEyePosition().add(0, .8, 0), "SNORT", 0xE8894A, 1.2f);
            return;
        }
    }

    private static boolean at(ServerPlayer p, String point, double r) {
        Vec3 v = point(p.server, point);
        return v != null && v.distanceTo(p.position()) < r;
    }

    private static void ding(ServerLevel level, Vec3 at, float pitch) {
        sound(level, at, "sfx.bell", 3, pitch);
        Fx.popup(level, at.add(0, 3, 0), "DONG", 0xFFD98A, 2);
    }

    // --- Lantern Head -------------------------------------------------------------------------------------------------
    private static final String[] WICKS = {"wick0", "wick1", "wick2", "wick3", "wick4", "wick5"};

    private static boolean wick(ServerPlayer p, ServerLevel level, BlockPos pos, net.minecraft.world.item.ItemStack stack) {
        int n = 0;
        for (int i = 0; i < 6; i++) {
            Vec3 v = point(p.server, WICKS[i]);
            if (v != null && pos != null && v.distanceTo(Vec3.atBottomCenterOf(pos)) < 3) Facts.set(p.server, id(WICKS[i]), "lit");
            if (Facts.get(p.server, id(WICKS[i])).equals("lit")) n++;
        }
        Vec3 c = pos == null ? p.position() : Vec3.atCenterOf(pos);
        level.sendParticles(ParticleTypes.FLAME, c.x, c.y + .5, c.z, 24, .2, .3, .2, .03);
        sound(level, c, "sfx.hum_" + Math.max(1, n), 1, 1);
        Fx.popup(level, c.add(0, 1, 0), n + " OF 6", 0xFFC259, 1.3f);
        if (n < 6 || Facts.get(p.server, id("eyes")).equals("lit")) return true;
        Facts.set(p.server, id("eyes"), "lit");
        Feats.earn(p, id("good_evening"));
        for (ServerPlayer o : level.players()) o.displayClientMessage(Component.literal("Lantern Head has its eyes open. Upper, Middle, and Uncle.").withStyle(ChatFormatting.GOLD), false);
        return true;
    }

    // --- a nose -------------------------------------------------------------------------------------------------------
    private static boolean cheek(ServerPlayer p, ServerLevel level, BlockPos pos, net.minecraft.world.item.ItemStack stack) {
        if (pos == null || WorldSystem.siteAt(level, pos, 0) == null) return false;
        int n = Keeper.of(p).tag().getInt("tickle") + 1;
        Keeper.of(p).tag().putInt("tickle", n % 5);
        Vec3 c = Vec3.atCenterOf(pos);
        Fx.popup(level, c.add(p.position().subtract(c).normalize()), switch (n) {
            case 1 -> "?";
            case 2 -> "ah";
            case 3 -> "aah";
            case 4 -> "AAAH";
            default -> "TCHOOOO!";
        }, 0xF4CF6A, .8f + n * .4f);
        if (n < 5) return true;
        Vec3 d = p.position().subtract(c).multiply(1, 0, 1).normalize();
        p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 400, 0, true, false));
        Fx.launch(p, d.scale(3).add(0, 1.4, 0));
        sound(level, c, "sfx.whoosh", 3, .5f);
        level.sendParticles(ParticleTypes.CLOUD, c.x + d.x * 3, c.y, c.z + d.z * 3, 120, 2, 1, 2, .4);
        Fx.shake(level, c, 60, 1.6f, 20);
        Feats.earn(p, id("bless_you"));
        return true;
    }

    // --- Mulch gets up ------------------------------------------------------------------------------------------------
    /** The size he walks at, and where the left shoulder is, in blocks before that. */
    private static final double SCALE = 6.6;
    private static final Vec3 SHOULDER = new Vec3(1.13, 16.14, 1.16);
    private static final int RISE = 130;
    private static final double SPEED = 1.05, STRIDE = 56;

    private static final class Walk {
        final ServerLevel level;
        final List<ServerPlayer> riders = new ArrayList<>();
        final Set<ServerPlayer> viewers = new LinkedHashSet<>();
        final List<Vec3> path = new ArrayList<>();
        final List<Stop> stops = new ArrayList<>();
        final List<SectionPos> sections = new ArrayList<>();
        final Map<SectionPos, ShortSet> gone = new HashMap<>();
        Vec3 mid, fwd, side;
        WkMob giant;
        int t, wait, stumbles, foot = 1, cue, cueLeft;
        double way, length, y, tilt, lean, hop;
        boolean good;

        /** kind: look, hop, duck. at: how far along. */
        private record Stop(double at, String kind, String text, Vec3 see) {}

        static Walk start(ServerPlayer p) {
            MinecraftServer s = p.server;
            Vec3 mid = point(s, "mulch_mid"), front = point(s, "mulch_front"), bell = point(s, "mulch_bell"), end = point(s, "furrow_fires");
            WorldSystem.Site hub = WorldSystem.site(s, id("nursery")), marl = WorldSystem.site(s, id("marl")), town = WorldSystem.site(s, id("lantern_head")), back = WorldSystem.site(s, id("long_back"));
            if (mid == null || front == null || bell == null || end == null || hub == null || marl == null || town == null || back == null) return null;
            Walk w = new Walk(p.serverLevel());
            w.mid = mid;
            w.fwd = front.subtract(mid).multiply(1, 0, 1).normalize();
            w.side = bell.subtract(mid).subtract(w.fwd.scale(54)).multiply(1, 0, 1).normalize().scale(-1);
            for (ServerPlayer o : w.level.players()) {
                double d = o.position().distanceTo(p.position());
                if (o == p || d < 40 && !o.isSpectator() && o.isAlive() && !BoneOrchard.busy(o)) w.riders.add(o);
                if (d < 260) w.viewers.add(o);
            }
            WorldSystem.Site bed = WorldSystem.site(s, id("mulch"));
            if (bed != null) for (ServerPlayer o : List.copyOf(w.level.players())) {
                if (w.riders.contains(o) || o.isSpectator() || !o.isAlive()) continue;
                Vec3 d = o.position().subtract(mid);
                // The toes sit about 69 from mid, past the 56 used for growth, and hide() still treats them as him.
                if (bed.box().isInside(o.blockPosition()) && (d.horizontalDistance() < 56 || w.him(d.dot(w.side), d.dot(w.fwd), d.y))) {
                    WorldSystem.warp(o, id("mulch_front"));
                    tell(o, "He puts you down first.");
                }
            }
            Vec3 c = Vec3.atBottomCenterOf(hub.center());
            List<Vec3> way = List.of(mid, mid.add(w.fwd.scale(60)), past(marl, c, 95), past(town, c, 80), past(back, c, 105), Vec3.atBottomCenterOf(back.center()), end);
            w.lay(way);
            w.stops.add(new Stop(w.along(past(marl, c, 95)), "look", "He is so BIG.|Hello. I am Mulch. I was a pip.|He hummed back.", Vec3.atBottomCenterOf(marl.center())));
            w.stops.add(new Stop(w.along(past(marl, c, 95)) + 95, "duck", "BIRDS! DUCK!", null));
            w.stops.add(new Stop(w.along(past(town, c, 80)), "look", "Good morning. Good morning. Good morning.|There are three of you! No, one of him is a hat.", Vec3.atBottomCenterOf(town.center())));
            w.stops.add(new Stop(w.along(past(town, c, 80)) + 130, "duck", "A CLOUD! DUCK!", null));
            w.stops.add(new Stop(w.along(past(back, c, 105)) + 40, "hop", "A GAP! JUMP WITH ME!", null));
            w.stops.sort(Comparator.comparingDouble(Stop::at));
            w.box();
            w.level.players().forEach(o -> Fx.send(o, new Net.Shake(1.2f, 60)));
            Fx.sound(w.level, mid, Sounds.get("sfx.rumble"), 6, .5f);
            for (ServerPlayer o : w.riders) {
                Keeper.of(o).tag().putBoolean("mulch_ride", true);
                Fx.title(o, Component.literal("Mulch").withStyle(ChatFormatting.GOLD), Component.literal("is getting up"), 10, 50, 20);
            }
            return w;
        }

        Walk(ServerLevel level) {
            this.level = level;
        }

        private static Vec3 past(WorldSystem.Site s, Vec3 hub, double r) {
            Vec3 c = Vec3.atBottomCenterOf(s.center());
            return c.add(hub.subtract(c).multiply(1, 0, 1).normalize().scale(r));
        }

        /** A smooth line through the places, one point per block. */
        private void lay(List<Vec3> p) {
            for (int i = 0; i + 1 < p.size(); i++) {
                Vec3 a = p.get(Math.max(0, i - 1)), b = p.get(i), c = p.get(i + 1), d = p.get(Math.min(p.size() - 1, i + 2));
                int n = (int) Math.max(2, b.distanceTo(c));
                for (int k = 0; k < n; k++) {
                    double u = (double) k / n, u2 = u * u, u3 = u2 * u;
                    path.add(b.scale(2).add(c.subtract(a).scale(u)).add(a.scale(2).subtract(b.scale(5)).add(c.scale(4)).subtract(d).scale(u2)).add(b.scale(3).subtract(a).subtract(c.scale(3)).add(d).scale(u3)).scale(.5));
                }
            }
            length = path.size() - 2;
        }

        private double along(Vec3 v) {
            int best = 0;
            for (int i = 0; i < path.size(); i++) if (path.get(i).subtract(v).horizontalDistanceSqr() < path.get(best).subtract(v).horizontalDistanceSqr()) best = i;
            return best;
        }

        /** Which cells are him: as in the builds, without the chart, the shed and the bell. */
        private boolean him(double a, double f, double h) {
            if (h < 1 || Math.abs(a) > 47 || f < -56 || f > 69) return false;
            return h > 14 || Math.abs(a) < 34 && !(a < -34 && f > 40);
        }

        private void box() {
            int r = 80, y0 = (int) mid.y, x0 = (int) mid.x, z0 = (int) mid.z;
            for (int sy = y0 >> 4; sy <= y0 + 162 >> 4; sy++)
                for (int sx = x0 - r >> 4; sx <= x0 + r >> 4; sx++)
                    for (int sz = z0 - r >> 4; sz <= z0 + r >> 4; sz++) sections.add(SectionPos.of(sx, sy, sz));
        }

        private void hide(SectionPos s, boolean away) {
            if (!level.hasChunk(s.x(), s.z())) return;
            LevelChunk chunk = level.getChunk(s.x(), s.z());
            int i = chunk.getSectionIndexFromSectionY(s.y());
            if (i < 0 || i >= chunk.getSectionsCount()) return;
            LevelChunkSection real = chunk.getSection(i);
            if (real.hasOnlyAir()) return;
            ShortSet cells = gone.computeIfAbsent(s, k -> {
                ShortSet set = new ShortOpenHashSet();
                for (int x = 0; x < 16; x++) for (int yy = 0; yy < 16; yy++) for (int z = 0; z < 16; z++) {
                    if (real.getBlockState(x, yy, z).isAir()) continue;
                    BlockPos b = new BlockPos(s.minBlockX() + x, s.minBlockY() + yy, s.minBlockZ() + z);
                    Vec3 d = Vec3.atBottomCenterOf(b).subtract(mid);
                    if (him(d.dot(side), d.dot(fwd), d.y)) set.add(SectionPos.sectionRelativePos(b));
                }
                return set;
            });
            if (cells.isEmpty()) return;
            LevelChunkSection show = away ? new LevelChunkSection(level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.BIOME)) : real;
            var packet = new ClientboundSectionBlocksUpdatePacket(s, cells, show);
            for (ServerPlayer p : viewers) if (!p.hasDisconnected() && p.serverLevel() == level && p.getChunkTrackingView().contains(s.x(), s.z())) p.connection.send(packet);
        }

        private float yaw() {
            Vec3 a = spot(way), b = spot(way + 14);
            return (float) (Mth.atan2(b.z - a.z, b.x - a.x) * Mth.RAD_TO_DEG) - 90;
        }

        private Vec3 spot(double at) {
            return path.get((int) Mth.clamp(at, 0, path.size() - 1));
        }

        private double ground(Vec3 v) {
            BlockPos b = BlockPos.containing(v);
            if (!level.hasChunk(b.getX() >> 4, b.getZ() >> 4)) return y;
            double sum = 0;
            for (int i = 0; i < 5; i++) sum += level.getHeight(Heightmap.Types.OCEAN_FLOOR, b.getX() + (i % 2 == 0 ? 0 : i - 2) * 12, b.getZ() + (i % 2 == 0 ? (i - 2) * 6 : 0));
            return Mth.clamp(sum / 5, 66, 110);
        }

        boolean tick() {
            t++;
            for (ServerPlayer p : List.copyOf(riders)) {
                if (!p.hasDisconnected() && p.isAlive() && p.serverLevel() == level) continue;
                riders.remove(p);
                Keeper.of(p).tag().remove("mulch_ride");
                p.stopRiding();
                Ride.lock(p, false);
                Fx.gauge(p, 0, "");
            }
            if (riders.isEmpty()) return stop();
            if (t <= 60) for (int i = (t - 1) * sections.size() / 60; i < t * sections.size() / 60; i++) hide(sections.get(i), true);
            if (t == 20) up();
            if (giant == null) {
                if (t % 4 == 0) dust(mid, 30);
                return t > 20 && stop();
            }
            if (giant.isRemoved()) return stop();
            for (ServerPlayer p : riders) {
                if (p.getVehicle() != giant) sit(p);
                if (t % 20 == 0) p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 50, 4, true, false, false));
                p.resetFallDistance();
            }
            double deep = SHOULDER.y * SCALE - 4;
            if (t < RISE) {
                double u = Mth.clamp((t - 30) / (RISE - 40.0), 0, 1);
                u = u * u * (3 - 2 * u);
                place(mid.x, mid.y - deep * (1 - u), mid.z, 0);
                float bend = (float) (1 - u);
                limbs(80 * bend, -100 * bend, 80 * bend, -100 * bend, 50 * bend);
                giant.puppet("head", -20 * bend, 0, 0);
                if (t % 3 == 0) dust(mid, 40);
                if (t % 16 == 0) shake(1.4f);
                return false;
            }
            if (t == RISE) {
                y = mid.y;
                riders.forEach(p -> {
                    Hooks.signal(p, id("mulch_up"));
                    Feats.earn(p, id("up_he_gets"));
                    Fx.title(p, Component.empty(), Component.literal("A and D when he sways"), 5, 60, 15);
                });
                giant.say("Oh. Up is HIGH.");
                giant.puppet("head", -4, -34, 0);
                Sched.in(70, () -> {
                    if (!giant.isRemoved()) giant.puppet("head", 0, 0, 0);
                });
                wait = 80;
            }
            return walk();
        }

        private void up() {
            giant = MobSystem.spawn(level, id("mulch_walking"), BlockPos.containing(mid).below(8));
            if (giant == null) return;
            cast(giant);
            var size = giant.getAttribute(Attributes.SCALE);
            if (size != null) size.setBaseValue(SCALE);
            // Otherwise the hearts of a giant cover half of everybody's screen.
            var hearts = giant.getAttribute(Attributes.MAX_HEALTH);
            if (hearts != null) hearts.setBaseValue(1);
            giant.seat(SHOULDER);
            place(mid.x, mid.y - SHOULDER.y * SCALE + 4, mid.z, 0);
            riders.forEach(p -> {
                Fx.flash(p, 0xE0F4CF6A, 30);
                sit(p);
                p.connection.teleport(p.getX(), p.getY(), p.getZ(), yaw(), 8);
            });
        }

        private void sit(ServerPlayer p) {
            p.stopRiding();
            p.startRiding(giant, true);
            Ride.lock(p, true);
        }

        private void place(double x, double yy, double z, double bob) {
            float yaw = yaw();
            giant.noPhysics = true;
            giant.setNoGravity(true);
            giant.moveTo(x, yy + bob, z, yaw, 0);
            giant.setYBodyRot(yaw);
            giant.setYHeadRot(yaw);
        }

        /** Degrees for left thigh and shin, right thigh and shin, and both arms. */
        private void limbs(double lt, double ls, double rt, double rs, double arms) {
            giant.puppet("thigh_l", (float) lt, 0, 0);
            giant.puppet("shin_l", (float) ls, 0, 0);
            giant.puppet("thigh_r", (float) rt, 0, 0);
            giant.puppet("shin_r", (float) rs, 0, 0);
            giant.puppet("arm_l", (float) (-lt * .5), 0, 0);
            giant.puppet("arm_r", (float) (-rt * .5 + arms), 0, 0);
            giant.puppet("fore_r", (float) (arms * .3 + 14), 0, 0);
            giant.puppet("fore_l", 24, 0, 0);
        }

        /** The chest leans, and the bench on its shoulder goes along: 36 pixels beside and 47 above the waist. */
        private void lean(double degrees) {
            double d = Math.round(degrees * 4) / 4.0, a = Math.toRadians(d), k = 1.65 / 16;
            giant.puppet("chest", 0, 0, (float) d);
            giant.seat(SHOULDER.add((36 * Math.cos(a) - 47 * Math.sin(a) - 36) * k, (36 * Math.sin(a) + 47 * Math.cos(a) - 47) * k, 0));
        }

        private void dust(Vec3 at, int n) {
            level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, at.x, at.y + 2, at.z, n, 14, 3, 14, .02);
            for (ServerPlayer p : riders) level.sendParticles(p, ParticleTypes.CLOUD, true, at.x, at.y + 4, at.z, n, 16, 5, 16, .1);
        }

        private void shake(float much) {
            riders.forEach(p -> Fx.send(p, new Net.Shake(much, 10)));
            Vec3 at = giant.position();
            sound(level, new Vec3(at.x, at.y + SHOULDER.y * SCALE, at.z), "sfx.step_beast", 3, .5f);
        }

        private boolean walk() {
            Stop next = stops.isEmpty() ? null : stops.getFirst();
            if (next != null && way >= next.at) {
                stops.removeFirst();
                begin(next);
            }
            if (cueLeft > 0) cue();
            double phase = way / STRIDE * Math.PI, step = Math.sin(phase);
            if (wait > 0) wait--;
            else {
                way += SPEED;
                if (Math.signum(Math.cos(way / STRIDE * Math.PI)) != foot) {
                    foot = -foot;
                    shake(.5f);
                    Vec3 f = giant.position().add(side.scale(foot * 10));
                    level.sendParticles(ParticleTypes.CLOUD, f.x, f.y + 1, f.z, 40, 6, 1, 6, .1);
                    if (wobbles()) lean = (level.random.nextBoolean() ? 1 : -1) * (.006 + .004 * Math.min(4, way / 250));
                }
            }
            Vec3 at = spot(way);
            y += Mth.clamp(ground(at) - y, -.5, .5);
            balance();
            if (hop > 0) hop -= 1 / 56.0;
            double air = hop > 0 ? Math.sin(hop * Math.PI) * 46 : 0;
            place(at.x, y, at.z, Math.abs(Math.cos(phase)) * 2.4 + air);
            double swing = wait > 0 ? step * 12 : step * 30;
            double lift = wait > 0 ? 0 : Math.cos(phase) * 38;
            limbs(swing, -Math.max(0, lift) - 4, -swing, -Math.max(0, -lift) - 4, air > 0 ? 130 : 0);
            lean(tilt * -9);
            if (t % 10 == 0) for (ServerPlayer p : riders) Fx.gauge(p, (float) (50 + tilt * 50), wobbles() ? "Balance" : "Mulch");
            if (way < length) return false;
            finish();
            return stop();
        }

        private boolean wobbles() {
            return wait == 0 && cueLeft == 0 && hop <= 0 && way > 70;
        }

        /** Everybody on the shoulder leans together. Too far, and he sits down in a field. */
        private void balance() {
            if (!wobbles()) {
                tilt *= .9;
                return;
            }
            double push = 0;
            for (ServerPlayer p : riders) push += Mth.clamp(p.xxa, -1, 1);
            tilt += lean + tilt * .012 + push / riders.size() * .035;
            if (Math.abs(tilt) > .55 && t % 12 == 0) riders.forEach(p -> Fx.title(p, Component.empty(), Component.literal(tilt > 0 ? "D  >>>" : "<<<  A").withStyle(ChatFormatting.GOLD), 0, 12, 4));
            if (Math.abs(tilt) >= 1) stumble("WHOOPS");
        }

        private void stumble(String word) {
            stumbles++;
            tilt = 0;
            wait = 45;
            shake(1.6f);
            Fx.popup(level, eye(), word, 0xFFB347, 5);
            giant.say(List.of("Ha! Again!", "That was my foot. I have two.", "The ground did that.").get(stumbles % 3));
        }

        private Vec3 eye() {
            return giant.position().add(0, SHOULDER.y * SCALE + 6, 0).add(Vec3.directionFromRotation(0, giant.getYRot()).scale(16));
        }

        private void begin(Stop s) {
            if (s.kind.equals("look")) {
                wait = 130;
                Vec3 d = s.see.subtract(giant.position());
                float turn = Mth.clamp(Mth.wrapDegrees((float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90 - giant.getYRot()), -32, 32);
                giant.puppet("head", -8, turn, 0);
                String[] say = s.text.split("\\|");
                for (int i = 0; i < say.length; i++) {
                    String line = say[i];
                    Sched.in(10 + i * 42, () -> {
                        if (giant != null && !giant.isRemoved()) giant.say(line);
                    });
                }
                for (int i = 1; i <= 6; i++) {
                    int n = i;
                    Sched.in(60 + i * 9, () -> riders.forEach(p -> p.playNotifySound(Sounds.get("sfx.hum_" + n), net.minecraft.sounds.SoundSource.AMBIENT, 1, .5f)));
                }
                Sched.in(125, () -> {
                    if (giant != null && !giant.isRemoved()) giant.puppet("head", 0, 0, 0);
                });
                return;
            }
            cue = s.kind.equals("hop") ? 1 : 2;
            cueLeft = 46;
            good = false;
            riders.forEach(p -> Fx.title(p, Component.literal(s.text).withStyle(ChatFormatting.GOLD), Component.literal(cue == 1 ? "hold the jump key" : "hold the sneak key"), 0, 40, 6));
            giant.say(s.text);
        }

        private void cue() {
            cueLeft--;
            if (cue == 2 && cueLeft < 24) {
                Vec3 e = eye(), f = Vec3.directionFromRotation(0, giant.getYRot());
                Vec3 c = e.add(f.scale((cueLeft - 12) * 3));
                level.sendParticles(ParticleTypes.CLOUD, c.x, c.y - 3, c.z, 26, 9, 2, 9, .05);
                level.sendParticles(ParticleTypes.SQUID_INK, c.x, c.y - 3, c.z, 12, 9, 2, 9, .05);
                if (cueLeft % 6 == 0) sound(level, e, "sfx.whoosh", 2, 1.4f);
            }
            if (cueLeft > 8 || cueLeft == 0 && good) return;
            boolean all = riders.stream().allMatch(p -> cue == 1 ? Ride.jumps(p) : p.isShiftKeyDown());
            if (all && !good) {
                good = true;
                if (cue == 1) {
                    hop = 1;
                    cueLeft = 0;
                    giant.say("WHEEEEEE!");
                    sound(level, eye(), "sfx.whoosh", 3, .5f);
                } else riders.forEach(p -> p.playNotifySound(Sounds.get("sfx.ding"), net.minecraft.sounds.SoundSource.PLAYERS, 1, 1));
            } else if (cueLeft == 0) stumble(cue == 1 ? "SPLASH" : "PFFFT");
        }

        private void finish() {
            for (ServerPlayer p : List.copyOf(riders)) {
                Feats.record(p, id("walk"), stumbles);
                if (stumbles == 0) Feats.earn(p, id("steady"));
                Fx.flash(p, 0xFFF4CF6A, 50);
                off(p);
                Hooks.signal(p, id("mulch_walked"));
                Fx.title(p, Component.literal("Where to?").withStyle(ChatFormatting.GOLD), Component.literal(stumbles == 0 ? "He asks it all the way home, and never trips once." : "He asks it all the way home. " + stumbles + (stumbles == 1 ? " stumble." : " stumbles.")), 20, 90, 30);
            }
        }

        /** Safe ground first, everything else after. Also when somebody logs out up there. */
        void off(ServerPlayer p) {
            if (!riders.remove(p)) return;
            Keeper.of(p).tag().remove("mulch_ride");
            p.stopRiding();
            Ride.lock(p, false);
            p.resetFallDistance();
            Fx.gauge(p, 0, "");
            WorldSystem.warp(p, id("mulch_crown"));
        }

        private boolean stop() {
            if (giant != null) {
                uncast(giant);
                giant.ejectPassengers();
                giant.discard();
            }
            List.copyOf(riders).forEach(this::off);
            Sched.in(30, () -> sections.forEach(s -> hide(s, false)));
            return true;
        }
    }

    // --- the Alley ----------------------------------------------------------------------------------------------------
    private static final class Bowl {
        private static final int BALLS = 5;
        final ServerPlayer p;
        final ServerLevel level;
        final Vec3 line, dir, side;
        final List<Pin> pins = new ArrayList<>();
        final List<WkMob> walkers = new ArrayList<>();
        WkMob ball;
        int t, ballNo, score, down, extra;
        double far, across, drift;

        private static final class Pin {
            WkMob mob;
            Vec3 at, fly = Vec3.ZERO;
            int hit = -1;
        }

        static Bowl start(ServerPlayer p) {
            Vec3 a = point(p.server, "alley_line"), b = point(p.server, "alley_back");
            if (a == null || b == null) return null;
            Bowl g = new Bowl(p, a, b);
            tell(p, "Five balls. Look where he should go.");
            g.set();
            return g;
        }

        Bowl(ServerPlayer p, Vec3 a, Vec3 b) {
            this.p = p;
            level = p.serverLevel();
            line = a;
            dir = b.subtract(a).multiply(1, 0, 1).normalize();
            side = new Vec3(-dir.z, 0, dir.x);
        }

        private void set() {
            clear();
            t = 0;
            ballNo++;
            down = extra = 0;
            far = across = drift = 0;
            for (int i = 0; i < 10; i++) {
                Vec3 at = point(p.server, "alley_pin" + i);
                if (at == null) continue;
                Pin pin = new Pin();
                pin.at = at;
                pin.mob = extra("skittle", at);
                if (pin.mob != null) pins.add(pin);
            }
            for (int i = 0; i < 2; i++) {
                WkMob m = extra("calfling", line.add(dir.scale(24 + i * 18)));
                if (m != null) walkers.add(m);
            }
            ball = extra("skull_ball", line);
            Fx.title(p, Component.empty(), Component.literal("Ball " + ballNo + " of " + BALLS + ", " + score + " points"), 0, 40, 10);
        }

        private WkMob extra(String what, Vec3 at) {
            WkMob m = MobSystem.spawn(level, id(what), BlockPos.containing(at));
            if (m == null) return null;
            cast(m);
            m.noPhysics = true;
            m.moveTo(at.x, at.y, at.z, yaw(at.add(dir), at), 0);
            return m;
        }

        private void clear() {
            pins.forEach(x -> drop(x.mob));
            walkers.forEach(this::drop);
            drop(ball);
            pins.clear();
            walkers.clear();
            ball = null;
        }

        private void drop(WkMob m) {
            if (m == null) return;
            uncast(m);
            m.discard();
        }

        boolean tick() {
            if (p.hasDisconnected() || !p.isAlive() || p.serverLevel() != level || p.position().distanceTo(line) > 110) {
                clear();
                return true;
            }
            t++;
            for (int i = 0; i < walkers.size(); i++) {
                WkMob m = walkers.get(i);
                double k = Math.sin((t + i * 40) / 22.0) * 7;
                Vec3 at = line.add(dir.scale(24 + i * 18)).add(side.scale(k));
                if (m != null && !m.isRemoved()) m.moveTo(at.x, at.y, at.z, yaw(Vec3.ZERO, side.scale(Math.cos((t + i * 40) / 22.0))), 0);
            }
            pins.forEach(this::fall);
            if (t < 25) {
                if (ball != null) ball.moveTo(line.x, line.y, line.z, yaw(Vec3.ZERO, dir), 0);
                return false;
            }
            if (ball != null) roll();
            else if (t > 1000 + 45) return next();
            return false;
        }

        private void roll() {
            Vec3 look = p.getLookAngle().multiply(1, 0, 1).normalize();
            drift = Mth.lerp(.09, drift, Mth.clamp(look.dot(side) * 1.6, -.55, .55));
            far += .5 + Math.min(.6, (t - 25) * .02);
            across += drift;
            Vec3 at = line.add(dir.scale(far)).add(side.scale(across));
            boolean gutter = Math.abs(across) > 8.6;
            ball.moveTo(at.x, at.y - (gutter ? .8 : 0), at.z, yaw(Vec3.ZERO, dir.add(side.scale(drift))), 0);
            ball.puppet("body", (float) (far * 26 % 360), 0, 0);
            if (t % 5 == 0) {
                sound(level, at, "sfx.step_stone", 1.4f, .7f);
                level.sendParticles(ParticleTypes.CLOUD, at.x, at.y + .2, at.z, 3, .6, .1, .6, .02);
            }
            for (WkMob m : List.copyOf(walkers)) if (m.position().distanceTo(at) < 2.6) {
                walkers.remove(m);
                extra += 3;
                Fx.popup(level, m.position().add(0, 3, 0), "MOO! +3", 0xF4CF6A, 1.8f);
                sound(level, at, "sfx.ding", 1, 1.4f);
                Sched.repeat(16, 1, i -> m.setPos(m.getX() + dir.x * .4, m.getY() + (8 - i) * .14, m.getZ() + dir.z * .4));
                Sched.in(18, () -> drop(m));
            }
            for (Pin x : pins) if (x.hit < 0 && x.at.subtract(at).horizontalDistance() < 2.5) knock(x, x.at.subtract(at).multiply(1, 0, 1).normalize().add(dir).normalize().scale(.75));
            if (gutter && far < 60 && t % 8 == 0) Fx.popup(level, at.add(0, 3, 0), "GUTTER", 0xA9B0B8, 1.6f);
            if (far < 90) return;
            drop(ball);
            ball = null;
            sound(level, at, "sfx.collapse", 1.4f, 1.2f);
            t = 1000;
        }

        private void knock(Pin x, Vec3 fly) {
            x.hit = 0;
            x.fly = fly;
            down++;
            Fx.popup(level, x.at.add(0, 5, 0), down == 10 ? "ALL TEN!" : "TOK " + down, down == 10 ? 0xFFD98A : BONE, down == 10 ? 3 : 1.4f);
            sound(level, x.at, "sfx.hit_bone", 1.6f, .8f + down * .06f);
        }

        /** A pin that is hit falls away from the ball and takes others along. */
        private void fall(Pin x) {
            if (x.hit < 0 || x.hit > 22) return;
            x.hit++;
            double k = Math.min(1, x.hit / 9.0);
            x.at = x.at.add(x.fly.scale(1 - k * .7));
            x.mob.moveTo(x.at.x, x.at.y + Math.sin(Math.min(1, x.hit / 14.0) * Math.PI) * 1.2, x.at.z, yaw(Vec3.ZERO, x.fly), 0);
            x.mob.puppet("body", (float) (k * 88), 0, x.hit * 9);
            if (x.hit < 12) for (Pin o : pins) if (o.hit < 0 && o.at.subtract(x.at).horizontalDistance() < 2.1) knock(o, o.at.subtract(x.at).multiply(1, 0, 1).normalize().scale(.6).add(x.fly.scale(.35)));
        }

        private boolean next() {
            boolean all = down == 10;
            int now = down + extra + (all ? 10 : 0);
            score += now;
            if (all) {
                Feats.earn(p, id("all_ten"));
                Fx.ring(level, ParticleTypes.FIREWORK, pins.getFirst().at.add(0, 3, 0), 4, 60);
                sound(level, p.position(), "sfx.victory", 1, 1);
            }
            say(all ? "ALL TEN! With THAT arm!" : now == 0 ? "He says he saw nothing. He had his eyes shut." : now < 5 ? "That's a start. It's also a finish." : "Nicely. They'll feel that.");
            tell(p, now + " points. " + score + " in all.");
            if (ballNo < BALLS) {
                set();
                return false;
            }
            clear();
            Fx.title(p, Component.literal(score + " points").withStyle(ChatFormatting.GOLD), Component.literal(score >= 90 ? "A pin is named after you." : score >= 60 ? "A bowler." : score >= 30 ? "Polite." : "The pins send their regards."), 10, 60, 20);
            boolean best = Feats.record(p, id("skittles"), score);
            if (score >= 30) give(p, "bright_button", score >= 90 ? 8 : score >= 60 ? 5 : 2);
            var got = Keeper.of(p).sub("bone_alley");
            if (score >= 60) {
                Hooks.signal(p, id("alley_sixty"));
                if (!got.getBoolean("60")) give(p, "jaw_lantern", 4);
                got.putBoolean("60", true);
            }
            if (score >= 90 && !got.getBoolean("90")) {
                give(p, "milk_tooth", 2);
                got.putBoolean("90", true);
            }
            if (best) say("Best you've ever done. I'm writing it down. In ink.");
            return true;
        }

        private void say(String text) {
            WkMob m = MobSystem.find(level, id("michaelmas"));
            if (m != null) m.say(text);
        }
    }

    private static void give(ServerPlayer p, String item, int n) {
        for (int i = 0; i < n; i++) BoneOrchard.give(p, item);
    }

}
