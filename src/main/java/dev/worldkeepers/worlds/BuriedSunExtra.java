package dev.worldkeepers.worlds;

import dev.worldkeepers.combat.CombatSystem;
import net.minecraft.world.InteractionResult;
import com.google.gson.JsonObject;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Rotation;
import dev.worldkeepers.combat.Vis;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.ride.Ride;
import dev.worldkeepers.ui.Feats;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.*;

import static dev.worldkeepers.worlds.BuriedSun.*;

/** What moves people: geysers, the long way down, the Kettle Line and the engine of Shift Nine. And the floors that change under a boss. */
final class BuriedSunExtra {
    private static final String NS = "buried_sun:";
    static final String TAG = "wk_kettle_line", EEL = "wk_old_forty", BEHEMOTH = NS + "molten_behemoth";
    private static final double CROWN = 65, SUN = 72;
    /** The line runs once around the cavern. */
    static final List<String> LINE = List.of("stoke", "kings_stair", "forbidden_archives", "the_tap", "sunkeepers_temple", "first_furnace", "royal_mines", "winter_garden");
    private static final Map<UUID, Trip> TRIPS = new HashMap<>();
    static final Set<Entity> LIVE = Collections.newSetFromMap(new IdentityHashMap<>());

    /** A fight whose floor is laid again with every phase. */
    private record Arena(String boss, String site, List<String> floor, String point) {}
    private static final List<Arena> ARENAS = List.of(new Arena(BEHEMOTH, NS + "stoke", List.of(NS + "yard_1", NS + "yard_2", NS + "yard_3"), "yard"), new Arena(NS + "king_upstairs", NS + "kings_stair", List.of(NS + "hall_1", NS + "hall_2", NS + "hall_3"), "shut_door_p"), new Arena(NS + "sunkeeper", NS + "sunkeepers_temple", List.of(NS + "temple_1", NS + "temple_2", NS + "temple_3"), "cradle"), new Arena(NS + "old_forty", NS + "stoke", List.of(NS + "gorge_1", NS + "gorge_2"), "gorge"));

    private BuriedSunExtra() {}

    static void init() {
        Hooks.use(NS + "engine", (p, l, pos, s) -> engine(p, l));
        Hooks.use(NS + "ticket", (p, l, pos, s) -> ticket(p, l));
        Hooks.use(NS + "match_case", (p, l, pos, s) -> match(p, l, pos));
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTED.register(s -> {
            if (Facts.get(s, NS + "breach").equals("due")) Facts.set(s, NS + "breach", "open");
        });
        ServerTickEvents.END_SERVER_TICK.register(s -> {
            for (Trip t : List.copyOf(new LinkedHashSet<>(TRIPS.values()))) t.tick();
            BuriedSunEel.tick(s);
            if (s.getTickCount() % 20 == 0) s.getPlayerList().getPlayers().forEach(BuriedSun::blueprint);
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> {
            for (Trip trip : List.copyOf(new LinkedHashSet<>(TRIPS.values()))) {
                for (ServerPlayer p : List.copyOf(trip.people())) trip.quit(p);
                trip.abandon();
            }
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
            TRIPS.clear();
            LIVE.clear();
            BuriedSunEel.clear();
        });
        BuriedSunEel.init();
        // Whoever hits it first, weapon in hand or not, reads how it is done.
        Set<String> vents = Set.of("engine_cup", "heat_socket", "pilot_light", "chamber_gauge", "proving_target", "warm_stone"),
                clicks = Set.of("ticket_bell", "mirror_plate", "west_line", "lift_up", "lift_down", "warm_stone_full", "heat_socket_full", "match_case");
        for (String b : vents) CombatSystem.ANSWERS.add(NS + b);
        for (String b : clicks) CombatSystem.ANSWERS.add(NS + b);
        net.fabricmc.fabric.api.event.player.AttackBlockCallback.EVENT.register((p, l, hand, pos, side) -> {
            String b = name(l.getBlockState(pos));
            if (p instanceof ServerPlayer && l.getBlockState(pos).getBlock().getDescriptionId().contains("buried_sun") && (vents.contains(b) || clicks.contains(b)))
                p.displayClientMessage(Component.literal(vents.contains(b) ? "Hitting does nothing. Get hot, then right-click it or Vent beside it" : "Hitting does nothing. Right-click it"), true);
            return InteractionResult.PASS;
        });
        net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.DISCONNECT.register((h, s) -> {
            Trip t = TRIPS.get(h.player.getUUID());
            if (t != null) {
                t.quit(h.player);
                if (t.riders.isEmpty()) t.abandon();
            }
        });
        net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.JOIN.register((h, sender, s) -> stranded(h.player));
        // A crash in the middle of a ride leaves cars standing about. They go when their chunk comes back.
        ServerEntityEvents.ENTITY_LOAD.register((e, l) -> {
            if ((e.getTags().contains(TAG) || e.getTags().contains(EEL) || e instanceof WkMob m && m.contentId().equals(NS + "hot_pursuit")) && !LIVE.contains(e)) Sched.in(1, () -> {
                if (!LIVE.contains(e)) e.discard();
            });
        });
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((e, src, amount) -> {
            if (!(e instanceof ServerPlayer p) || !here(p)) return true;
            if (TRIPS.containsKey(p.getUUID())) return src.is(DamageTypes.GENERIC_KILL) || src.is(DamageTypes.FLY_INTO_WALL) || src.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
            if (src.is(DamageTypes.FALL) && p.fallDistance > 7 && !p.isCreative() && place(p, p.serverLevel()).equals("stoke")) return false;
            return !src.is(DamageTypeTags.IS_FALL) || now(p) - times(p).getOrDefault("thrown", -999L) > 240 && !name(p.level().getBlockState(p.getOnPos())).startsWith("sunstream")
                // The way up onto a geyser is also the way down.
                && BlockPos.betweenClosedStream(p.blockPosition().offset(-4, -2, -4), p.blockPosition().offset(4, 1, 4)).noneMatch(b -> name(p.level().getBlockState(b)).equals("geyser"));
        });
    }

    /** The server went down during a ride: the train is gone, so back to where it left. */
    static void stranded(ServerPlayer p) {
        CompoundTag mine = Keeper.of(p).sub("buried_sun");
        if (!mine.getBoolean("trip")) return;
        mine.putBoolean("trip", false);
        if (!here(p)) return;
        BlockPos at = BlockPos.of(mine.getLong("trip_at"));
        WorldSystem.warp(p, p.serverLevel(), at);
        if (at.equals(WorldSystem.find(p.server, NS + "engine")) && Facts.get(p.server, NS + "breach").equals(Facts.UNKNOWN) && TRIPS.values().stream().noneMatch(t -> t instanceof Chase)) sitDown(p.server, p.serverLevel());
    }

    /** The Behemoth goes back to its pump, unless it has been beaten. */
    private static void sitDown(MinecraftServer server, ServerLevel l) {
        BlockPos at = WorldSystem.find(server, NS + "pump_nest");
        if (at != null && !Facts.get(server, NS + "pump").equals("running")) MobSystem.place(l, BEHEMOTH, at);
    }

    // --- geysers and the slide ----------------------------------------------------------------------------------------

    static void tick(ServerPlayer p, ServerLevel l, BlockPos under) {
        String on = own(l.getBlockState(under)) ? name(l.getBlockState(under)) : "";
        if (on.equals("geyser") && p.onGround() && !p.isShiftKeyDown() && ready(p, "steam", 25)) erupt(p, l, under);
        if (p.tickCount % 2 == 0) slide(p, l, on);
    }

    private static void erupt(ServerPlayer p, ServerLevel l, BlockPos under) {
        BlockPos hub = hub(p.server);
        String at = place(p, l);
        double up = at.equals("sunkeepers_temple") && p.getY() < hub.getY() + 20 ? 3.9 : at.equals("stoke") ? p.getY() < hub.getY() - 20 ? 3.45 : p.getY() < hub.getY() + 12 ? 1.5 : 2.2 : at.equals("kings_stair") || at.equals("sunkeepers_temple") ? 1.3 : 3;
        Fx.launch(p, new Vec3(p.getDeltaMovement().x, up, p.getDeltaMovement().z));
        times(p).put("thrown", now(p));
        if (up == 3.9) intoTheEgg(p, l, under.getCenter());
        for (int i = 0; i < 8; i++) {
            int n = i;
            Sched.in(i, () -> l.sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY() - 1, p.getZ(), 14 - n, .4, .8, .4, .06));
        }
        Vis.pillar(l, p.position(), 1.6f, (float) up * 6, GOLD, 16);
        Fx.sound(l, p.position(), Sounds.get("sfx.steam"), 1.4f, .7f);
        Fx.popup(l, p.position().add(0, 2.5, 0), "FWOOOSH", ORANGE, 1.4f);
        add(p, 12);
        Feats.count(p, NS + "geyser_10", 1);
    }

    /** The hole in the egg is only wide enough for somebody who touches nothing. So the steam holds them in the middle, and puts them down beside the chest. */
    private static void intoTheEgg(ServerPlayer p, ServerLevel l, Vec3 hole) {
        WorldSystem.Site temple = WorldSystem.site(p.server, NS + "sunkeepers_temple");
        Vec3 chest = temple == null ? Vec3.ZERO : BuriedSunEel.turn(temple, 1, 0, 0).subtract(BuriedSunEel.turn(temple, 0, 0, 0));
        for (int k = 3; k <= 33; k += 3) {
            int n = k;
            Sched.in(k, () -> {
                if (p.hasDisconnected() || p.level() != l || p.isPassenger() || p.isFallFlying() || Math.hypot(p.getX() - hole.x, p.getZ() - hole.z) > 4) return;
                Vec3 side = n < 33 ? new Vec3(hole.x - p.getX(), 0, hole.z - p.getZ()).scale(.2) : chest.scale(.36);
                // How fast somebody still rises n ticks after the start.
                Fx.launch(p, side.add(0, (3.9 + 3.92) * Math.pow(.98, n) - 3.92, 0));
                if (n == 33) p.displayClientMessage(Component.literal("To get down: drop through the hole and hold Shift"), true);
            });
        }
    }

    static BlockPos hub(MinecraftServer s) {
        WorldSystem.Site stoke = WorldSystem.site(s, NS + "stoke");
        return stoke == null ? new BlockPos(0, 112, 0) : stoke.center();
    }

    /** The slide, one step a block along: angle, height above the middle of the sun, radius. The same curve as chute_steps in buried_sun_builds.py. */
    private static final List<double[]> CURVE = new ArrayList<>();

    static {
        double a = Math.toRadians(2.5), h = CROWN;
        while (h > -71.5) {
            CURVE.add(new double[]{a, h, chute(h)});
            a += 1 / Math.max(chute(h), 9);
            h -= Math.min(.5, .04 / Math.max(1e-3, Math.abs(chute(h + .05) - chute(h - .05))));
        }
    }

    private static double chute(double h) {
        if (h > 50) return 13 + 31.66 * (CROWN - h) / 15;
        if (h > -20) return Math.sqrt(62 * 62 - h * h) + 8;
        return h > -44 ? 66.7 - 18.7 * (-20 - h) / 24 : 48 - 6 * Math.min(1, (-44 - h) / 14);
    }

    /** Where the feet are on step i. */
    private static Vec3 river(WorldSystem.Site s, int i) {
        double[] c = CURVE.get(i);
        return BuriedSunEel.turn(s, c[2] * Math.cos(c[0]), SUN + c[1] + .5, c[2] * Math.sin(c[0]));
    }

    /** Whoever is on the river is drawn to a point a little further down it, so nobody gets stuck on its kerb. Sneaking or falling off ends it. */
    private static void slide(ServerPlayer p, ServerLevel l, String on) {
        Map<String, Long> t = times(p);
        WorldSystem.Site s = WorldSystem.site(p.server, NS + "stoke");
        boolean riding = t.containsKey("river");
        if (s == null || !riding && !on.startsWith("sunstream") || p.isShiftKeyDown() || !place(p, l).equals("stoke")) {
            letGo(t);
            return;
        }
        int from = riding ? t.get("river").intValue() : 0, to = riding ? Math.min(CURVE.size(), from + 12) : CURVE.size(), i = from;
        for (int k = from; k < to; k++) if (river(s, k).distanceToSqr(p.position()) < river(s, i).distanceToSqr(p.position())) i = k;
        if (river(s, i).distanceTo(p.position()) > (riding ? 4 : 2.5)) {
            letGo(t);
            return;
        }
        t.put("river", (long) i);
        if (i < 40) t.putIfAbsent("slide", now(p));
        double pace = Math.min(p.zza > 0 || p.isSprinting() ? 1.35 : 1, t.getOrDefault("pace", 400L) / 1000. + .05);
        t.put("pace", (long) (pace * 1000));
        Vec3 way = river(s, Math.min(CURVE.size() - 1, i + 3)).subtract(p.position()).multiply(1, 0, 1).normalize().scale(pace);
        Fx.launch(p, new Vec3(way.x, -.52 * pace, way.z));
        l.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + .2, p.getZ(), 3, .4, .1, .4, .02);
        if (p.tickCount % 20 == 0) Fx.sound(l, p.position(), Sounds.get("sfx.whoosh"), .5f, 1 + (float) pace * .3f);
        if (i < CURVE.size() - 6) return;
        Long began = t.get("slide");
        letGo(t);
        if (began == null) return;
        double took = (now(p) - began) / 20.;
        Fx.popup(l, p.position().add(0, 2.6, 0), String.format(Locale.ROOT, "%.1f SECONDS", took), GOLD, 1.5f);
        Fx.sound(l, p.position(), Sounds.get("sfx.bell"), 1, 1.3f);
        Feats.earn(p, NS + "long_way_down");
        Feats.record(p, NS + "long_way", took);
        steps(p, "long_way", took, 19, 16, 14, "embersteel*2", "embersteel*5", "solar_core*1");
    }

    private static void letGo(Map<String, Long> t) {
        for (String k : List.of("river", "slide", "pace")) t.remove(k);
    }

    /** Three rewards, each once: for a time below a, b and c. */
    private static void steps(ServerPlayer p, String key, double took, double a, double b, double c, String... gifts) {
        CompoundTag mine = Keeper.of(p).sub("buried_sun");
        int had = mine.getInt("step_" + key), now = took <= c ? 3 : took <= b ? 2 : took <= a ? 1 : 0;
        for (int i = had; i < now; i++) Hooks.run(p, List.of("give:" + NS + gifts[i]));
        if (now > had) {
            mine.putInt("step_" + key, now);
            word(p, "REWARD " + now + " OF 3", GOLD);
        }
    }

    // --- once a second ------------------------------------------------------------------------------------------------

    static void second(ServerPlayer p, ServerLevel l) {
        if (near(p, "crown", 13)) Feats.earn(p, NS + "crown");
        if (near(p, "tree_top", 7)) Feats.earn(p, NS + "tree_top");
        if (near(p, "window_seat", 3) && p.isCrouching()) Feats.earn(p, NS + "window_seat");
        for (Arena a : ARENAS) floor(p, l, a);
        if (place(p, l).equals("long_drift") && !TRIPS.containsKey(p.getUUID()) && !p.isCreative() && !p.isSpectator() && ready(p, "lost", 100)) {
            BlockPos out = WorldSystem.find(p.server, NS + "engine");
            if (out == null) return;
            WorldSystem.warp(p, l, out);
            word(p, "BACK AT THE ENGINE", GOLD);
        }
    }

    private static void floor(ServerPlayer p, ServerLevel l, Arena a) {
        if (!near(p, a.point, 70)) return;
        BlockPos at = WorldSystem.find(p.server, NS + a.point);
        WkMob boss = l.getEntitiesOfClass(WkMob.class, new net.minecraft.world.phys.AABB(at).inflate(64), m -> m.contentId().equals(a.boss) && m.isAlive()).stream().findFirst().orElse(null);
        int want = boss == null || boss.getTarget() == null ? 1 : Math.clamp(boss.phase() + 1, 1, a.floor.size()), is = Math.max(1, Facts.number(p.server, NS + "floor_" + a.point));
        if (want == is) return;
        Facts.set(p.server, NS + "floor_" + a.point, String.valueOf(want));
        WorldSystem.put(p.server, a.site, a.floor.get(want - 1));
        if (want < is) return;
        Fx.shake(l, at.getCenter(), 60, 1.2f, 24);
        Fx.sound(l, at.getCenter(), Sounds.get("sfx.crack"), 2, .6f);
    }

    private static boolean match(ServerPlayer p, ServerLevel l, BlockPos pos) {
        CompoundTag mine = Keeper.of(p).sub("buried_sun");
        if (mine.getBoolean("match")) {
            word(p, "EMPTY. IT ONLY EVER HELD ONE.", GOLD);
            return true;
        }
        mine.putBoolean("match", true);
        Fx.sound(l, pos.getCenter(), Sounds.get("sfx.chest_rare"), 1, 1);
        Fx.sphere(l, ParticleTypes.FLAME, pos.getCenter(), 1.2, 40);
        Hooks.run(p, List.of("give:" + NS + "first_match"));
        Feats.earn(p, NS + "last_match");
        return true;
    }

    /** Called with every Vent. On the back of the Behemoth it goes straight down the chimney. */
    static void vented(ServerPlayer p, ServerLevel l) {
        if (TRIPS.get(p.getUUID()) instanceof Chase c) c.vent(p);
        BuriedSunEel.vented(p, l);
        for (WkMob m : l.getEntitiesOfClass(WkMob.class, p.getBoundingBox().inflate(2, 3, 2))) {
            if (!m.contentId().equals(BEHEMOTH) || !m.isAlive() || p.getY() < m.getY() + m.getBbHeight() - 1.6) continue;
            m.hurt(l.damageSources().indirectMagic(p, p), (float) Balance.weapon(2) * 7);
            m.stagger(70);
            Fx.popup(l, m.position().add(0, m.getBbHeight() + 1.5, 0), "DOWN THE CHIMNEY!", ORANGE, 1.7f);
            Vis.pillar(l, m.position().add(0, m.getBbHeight(), 0), 3, 14, ORANGE, 24);
            Fx.launch(p, new Vec3(0, 1.2, 0));
            times(p).put("thrown", now(p));
            Feats.earn(p, NS + "chimney_sweep");
        }
    }

    // --- trains -------------------------------------------------------------------------------------------------------

    private static BlockState state(String own) {
        return own.contains(":") ? net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse(own)).defaultBlockState() : block(own).defaultBlockState();
    }

    /** Cars made of block displays. All of them share one point, so nothing can drift apart. Local x is left, z is ahead. */
    private static final class Train {
        final ServerLevel l;
        final Vec3 dir, left;
        final List<Entity> parts = new ArrayList<>(), seats = new ArrayList<>();
        final List<Vec3> chairs = new ArrayList<>();
        final Map<Integer, List<Entity>> cars = new HashMap<>();
        Vec3 at;

        Train(ServerLevel l, Vec3 at, Vec3 dir) {
            this.l = l;
            this.at = at;
            this.dir = dir;
            left = new Vec3(dir.z, 0, -dir.x);
        }

        void box(int car, String block, double x, double y, double z, double w, double h, double d) {
            Entity e = display(l, TAG, block, at, left.scale(x).add(dir.scale(z)).add(0, y, 0), new Vec3(w, h, d), Math.atan2(dir.x, dir.z) / 2);
            if (e == null) return;
            parts.add(e);
            cars.computeIfAbsent(car, k -> new ArrayList<>()).add(e);
        }

        /** y: what one sits on. A bench fills the space down to the floor of the car. */
        void seat(int car, double x, double y, double z, double floor) {
            if (y > floor) box(car, "lampwood_planks", x - .45, floor, z - .35, .9, y - floor, .7);
            Vec3 o = left.scale(x).add(dir.scale(z)).add(0, y, 0);
            Entity e = display(l, TAG, "minecraft:air", at.add(o), Vec3.ZERO, new Vec3(1, 1, 1), 0);
            if (e == null) return;
            seats.add(e);
            chairs.add(o);
        }

        void move(Vec3 to) {
            at = to;
            parts.forEach(e -> e.setPos(to));
            for (int i = 0; i < seats.size(); i++) seats.get(i).setPos(to.add(chairs.get(i)));
        }

        void drop(int car) {
            List<Entity> gone = cars.remove(car);
            if (gone == null) return;
            parts.removeAll(gone);
            gone.forEach(this::remove);
        }

        void remove(Entity e) {
            LIVE.remove(e);
            e.discard();
        }

        void discard() {
            seats.forEach(Entity::ejectPassengers);
            parts.forEach(this::remove);
            seats.forEach(this::remove);
        }
    }

    /** One block of any size that glides to wherever it is set. half: half its turn, in radians. It is gone after a restart. */
    static Entity display(ServerLevel l, String tag, String block, Vec3 pos, Vec3 corner, Vec3 size, double half) {
        CompoundTag t = new CompoundTag(), light = new CompoundTag(), m = new CompoundTag();
        t.putString("id", "minecraft:block_display");
        t.put("block_state", NbtUtils.writeBlockState(state(block)));
        t.putInt("teleport_duration", 2);
        t.putFloat("view_range", 3);
        light.putInt("sky", 13);
        light.putInt("block", 13);
        t.put("brightness", light);
        m.put("translation", floats(corner.x, corner.y, corner.z));
        m.put("scale", floats(size.x, size.y, size.z));
        m.put("left_rotation", floats(0, Math.sin(half), 0, Math.cos(half)));
        m.put("right_rotation", floats(0, 0, 0, 1));
        t.put("transformation", m);
        Entity e = EntityType.loadEntityRecursive(t, l, x -> {
            x.moveTo(pos);
            return x;
        });
        if (e == null) return null;
        e.addTag(tag);
        LIVE.add(e);
        l.addFreshEntity(e);
        return e;
    }

    private static ListTag floats(double... v) {
        ListTag t = new ListTag();
        for (double d : v) t.add(FloatTag.valueOf((float) d));
        return t;
    }

    /** People on a train, from getting in to getting out. */
    private abstract static class Trip {
        final MinecraftServer server;
        final ServerLevel l;
        final List<UUID> riders = new ArrayList<>();
        Train train;
        int t;

        Trip(ServerPlayer lead, double reach) {
            server = lead.server;
            l = lead.serverLevel();
            for (ServerPlayer p : l.players()) if (riders.size() < 4 && (p == lead || p.distanceTo(lead) < reach && p.isAlive() && !p.isSpectator()) && !TRIPS.containsKey(p.getUUID())) riders.add(p.getUUID());
            Collections.swap(riders, 0, riders.indexOf(lead.getUUID()));
            riders.forEach(id -> TRIPS.put(id, this));
        }

        void remember() {
            BlockPos at = back();
            if (at == null) return;
            for (ServerPlayer p : people()) {
                CompoundTag mine = Keeper.of(p).sub("buried_sun");
                mine.putBoolean("trip", true);
                mine.putLong("trip_at", at.asLong());
            }
        }

        List<ServerPlayer> people() {
            return riders.stream().map(server.getPlayerList()::getPlayer).filter(Objects::nonNull).toList();
        }

        void leave(ServerPlayer p) {
            Ride.lock(p, false);
            p.stopRiding();
            p.resetFallDistance();
            times(p).put("thrown", now(p));
            TRIPS.remove(p.getUUID());
            Keeper.of(p).sub("buried_sun").putBoolean("trip", false);
        }

        /** Puts everybody into their seats, wherever they were before. */
        void board() {
            int i = 0;
            float yaw = (float) Math.toDegrees(Math.atan2(-train.dir.x, train.dir.z));
            for (ServerPlayer p : people()) {
                Entity seat = train.seats.get(i++ % train.seats.size());
                p.stopRiding();
                p.teleportTo(l, seat.getX(), seat.getY(), seat.getZ(), yaw, 4);
                p.startRiding(seat, true);
                Ride.lock(p, true);
            }
        }

        /** Whoever died, left or fell out is no longer on it. Holding sneak for a second and a half gets you off. */
        boolean anybody() {
            for (UUID id : List.copyOf(riders)) {
                ServerPlayer p = server.getPlayerList().getPlayer(id);
                if (p == null || !p.isAlive() || p.level() != l) {
                    riders.remove(id);
                    TRIPS.remove(id);
                    if (p == null) continue;
                    Ride.lock(p, false);
                    Keeper.of(p).sub("buried_sun").putBoolean("trip", false);
                    continue;
                }
                if (train == null) continue;
                if (!p.isPassenger()) p.startRiding(train.seats.get(riders.indexOf(id) % train.seats.size()), true);
                long held = p.isShiftKeyDown() ? times(p).merge("off", 1L, Long::sum) : 0;
                if (held == 0) times(p).remove("off");
                if (held == 8) p.displayClientMessage(Component.literal("Keep holding to get off"), true);
                if (held > 30) {
                    times(p).remove("off");
                    riders.remove(id);
                    leave(p);
                    off(p);
                }
            }
            if (riders.isEmpty()) abandon();
            return !riders.isEmpty();
        }

        /** Keeps the way ahead loaded, and says whether it is. */
        boolean ready(Vec3 next) {
            BlockPos b = BlockPos.containing(next);
            if (t % 20 == 0) for (int i = 0; i < 6; i++) {
                BlockPos ahead = BlockPos.containing(next.add(train.dir.scale(i * 24)));
                l.getChunkSource().addRegionTicket(TicketType.PORTAL, new ChunkPos(ahead), 3, ahead);
            }
            // isLoaded says yes as soon as land is asked for. Where it is not made yet the seats stand still and the riders stay behind.
            return l.isPositionEntityTicking(b) && l.isPositionEntityTicking(BlockPos.containing(next.add(train.dir.scale(20))));
        }

        void end() {
            for (ServerPlayer p : people()) leave(p);
            riders.forEach(TRIPS::remove);
            TRIPS.values().removeIf(o -> o == this);
            if (train != null) train.discard();
            train = null;
        }

        /** The last rider is gone without a finish. Arrive keeps calling end(), so the Behemoth can stay at the yard. */
        void abandon() {
            end();
        }

        abstract void tick();

        void off(ServerPlayer p) {}

        /** Where somebody is put who quits on the way: the cars are thrown away when they come back. */
        abstract BlockPos back();

        void quit(ServerPlayer p) {
            riders.remove(p.getUUID());
            leave(p);
            BlockPos at = back();
            if (at != null) p.teleportTo(at.getX() + .5, at.getY(), at.getZ() + .5);
        }
    }

    // --- the Kettle Line ----------------------------------------------------------------------------------------------

    static String next(String from, boolean back) {
        int i = LINE.indexOf(from);
        return LINE.get(Math.floorMod(i + (back ? -1 : 1), LINE.size()));
    }

    private static boolean ticket(ServerPlayer p, ServerLevel l) {
        String from = place(p, l);
        if (!LINE.contains(from) || TRIPS.containsKey(p.getUUID())) return true;
        String to = next(from, p.isCrouching());
        BlockPos a = WorldSystem.find(p.server, NS + "station_" + from), b = WorldSystem.find(p.server, NS + "station_" + to);
        if (a == null || b == null) {
            word(p, "NO TRAIN TODAY", ICE);
            return true;
        }
        Fx.sound(l, p.position(), Sounds.get("sfx.bell"), 1, 1.2f);
        new Line(p, to, a.getBottomCenter(), b.getBottomCenter());
        return true;
    }

    /** From one station to the next, high over everything, on a rail that hangs from the roof. */
    private static final class Line extends Trip {
        final String to;
        final Vec3 a, b;
        final double len;
        double s, v = .1;

        Line(ServerPlayer p, String to, Vec3 a, Vec3 b) {
            super(p, 4);
            this.to = to;
            this.a = a;
            this.b = b;
            len = a.multiply(1, 0, 1).distanceTo(b.multiply(1, 0, 1));
            train = new Train(l, a, b.subtract(a).multiply(1, 0, 1).normalize());
            for (int c = 0; c < 3; c++) {
                double z = -c * 4.6;
                train.box(c, "embersteel_plate", -1.4, 0, z - 2, 2.8, .25, 4);
                train.box(c, c == 0 ? "brass_plate" : "lampwood_planks", -1.4, .25, z - 2, .15, .9, 4);
                train.box(c, c == 0 ? "brass_plate" : "lampwood_planks", 1.25, .25, z - 2, .15, .9, 4);
                train.box(c, "soot_tiles", -1.7, 3.2, z - 2.2, 3.4, .25, 4.4);
                for (int k = 0; k < 4; k++) train.box(c, "embersteel_plate", k % 2 == 0 ? -1.4 : 1.25, .25, z + (k < 2 ? -2 : 1.85), .15, 3, .15);
                train.box(c, "embersteel_plate", -.15, 3.4, z - .15, .3, 2.6, .3);
                train.box(c, "stoke_lantern", -.25, 2.7, z - .25, .5, .5, .5);
            }
            train.box(0, "riveted_pipe", -.8, .25, 2, 1.6, 1.3, 1.6);
            train.box(0, "minecraft:cut_copper", -.35, 1.5, 2.7, .7, 1.4, .7);
            train.box(0, "lamp_core", -.4, .7, 3.6, .8, .5, .1);
            train.box(0, "embersteel_plate", -.2, 6, -60, .4, .4, 120);
            for (int i = 0; i < 4; i++) train.seat(i / 2, i % 2 == 0 ? -.6 : .6, .7, i < 2 ? .9 : -3.7, .25);
            Sched.in(2, () -> {
                if (train != null) board();
            });
            for (ServerPlayer q : people()) q.displayClientMessage(Component.literal("To " + Content.str(Content.get("sites", NS + to), "name", to) + ". Crouch and ring for the other way."), true);
            remember();
        }

        @Override
        void tick() {
            t++;
            if (t < 20) return;
            if (!anybody()) return;
            // Whoever logs out up here comes back in mid-air.
            if (t % 100 == 20) people().forEach(this::off);
            Vec3 now = point(s + v);
            if (!ready(now)) return;
            v = Math.clamp(Math.min(v + .025, .25 + (len - s) * .03), .1, 1.3);
            s += v;
            train.move(point(s));
            if (t % 14 == 0) Fx.sound(l, train.at, Sounds.get("sfx.steam"), .5f, 1.5f);
            if (t % 3 == 0) l.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, train.at.x + train.dir.x * 3, train.at.y + 3.2, train.at.z + train.dir.z * 3, 1, .1, .1, .1, .01);
            if (s < len - .3) return;
            for (ServerPlayer p : people()) {
                CompoundTag mine = Keeper.of(p).sub("buried_sun");
                if (!mine.getBoolean("station_" + to)) {
                    mine.putBoolean("station_" + to, true);
                    Feats.count(p, NS + "all_stations", 1);
                }
            }
            List<ServerPlayer> all = people();
            end();
            all.forEach(p -> {
                p.removeEffect(MobEffects.SLOW_FALLING);
                WorldSystem.warp(p, l, BlockPos.containing(b));
            });
            Fx.sound(l, b, Sounds.get("sfx.bell"), 1, 1);
        }

        private Vec3 point(double d) {
            double k = Math.clamp(Math.min(d, len - d) / 70, 0, 1);
            k = k * k * (3 - 2 * k);
            double y = a.y + (b.y - a.y) * d / len;
            return new Vec3(a.x + train.dir.x * d, y + (Math.max(a.y, b.y) + 62 - y) * k, a.z + train.dir.z * d);
        }

        @Override
        BlockPos back() {
            return BlockPos.containing(a);
        }

        @Override
        void off(ServerPlayer p) {
            p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 400, 0, false, false));
        }
    }

    // --- Shift Nine, out ----------------------------------------------------------------------------------------------

    private static boolean engine(ServerPlayer p, ServerLevel l) {
        if (TRIPS.containsKey(p.getUUID())) return true;
        if (heat(p) < NEED && !p.isCreative()) {
            word(p, "COLD. IT WANTS ONE GOOD VENT", ICE);
            return true;
        }
        if (start(p, l)) add(p, -NEED + 10);
        return true;
    }

    static boolean start(ServerPlayer p, ServerLevel l) {
        if (TRIPS.containsKey(p.getUUID()) || WorldSystem.find(p.server, NS + "drift_1") == null) return false;
        if (TRIPS.values().stream().anyMatch(t -> t instanceof Chase)) {
            word(p, "THE LINE IS TAKEN", ICE);
            return false;
        }
        Fx.sound(l, p.position(), Sounds.get("sfx.steam"), 1.4f, .6f);
        new Chase(p);
        return true;
    }

    /** Three legs through the Long Drift. The leader steers with left, right and jump, stokes with forward, and Vents at what is behind. */
    private static final class Chase extends Trip {
        private static final String[] LEG = {"SHIFT NINE, OUT!", "THE TRESTLE", "THE KINGS' FURNACE"};
        final boolean real;
        WkMob beast;
        Vec3 from;
        double len, s, side, gap = 30, v, rock = -1, rockSide;
        int leg = -1, lane, cars = 3, run, stun, hop, pause, rockIn;

        Chase(ServerPlayer p) {
            super(p, 9);
            real = !fact(p, "pump").equals("running");
            for (int i = 0; i < 3; i++) {
                int n = 3 - i;
                Sched.in(i * 16, () -> people().forEach(q -> word(q, n == 3 ? "CHUFF" : n == 2 ? "CHUFF CHUFF" : "IT IS AWAKE", ORANGE)));
            }
            Fx.shake(l, p.position(), 40, 1, 40);
            Fx.sound(l, p.position(), Sounds.get("sfx.roar"), 2, .6f);
            BlockPos yard = WorldSystem.find(server, NS + "yard");
            if (real && yard != null) MobSystem.place(l, BEHEMOTH, yard);
            BlockPos a = WorldSystem.find(server, NS + "drift_1");
            if (a != null) l.getChunkSource().addRegionTicket(TicketType.PORTAL, new ChunkPos(a), 5, a);
            remember();
        }

        private void leg(int k) {
            leg = k;
            BlockPos a = WorldSystem.find(server, NS + (k < 3 ? "drift_" + (k + 1) : "north_track")), b = WorldSystem.find(server, NS + (k < 3 ? "drift_" + (k + 1) + "_end" : "north_track_end"));
            if (a == null || b == null) {
                lose();
                return;
            }
            if (train != null) train.discard();
            from = a.getBottomCenter().subtract(0, 1, 0);
            Vec3 to = b.getBottomCenter().subtract(0, 1, 0);
            len = from.distanceTo(to);
            s = side = 0;
            v = .8;
            lane = 0;
            rock = -1;
            gap = Math.max(gap, 32);
            pause = k == 0 ? 50 : 16;
            train = new Train(l, from, to.subtract(from).normalize());
            train.box(0, "embersteel_plate", -1.3, .3, -2, 2.6, .3, 4);
            train.box(0, "brass_plate", -1.3, .6, -2, .2, .6, 4);
            train.box(0, "brass_plate", 1.1, .6, -2, .2, .6, 4);
            train.box(0, "riveted_pipe", -.8, .6, 1.4, 1.6, .8, 2.2);
            train.box(0, "minecraft:cut_copper", -.25, 1.4, 2.9, .5, .7, .5);
            train.box(0, "lamp_core", -.4, .7, 3.6, .8, .5, .1);
            for (int x = -1; x <= 1; x += 2) for (int z = -1; z <= 1; z += 2) train.box(0, "embersteel_grate", x * 1.1 - .1, 0, z * 1.3 - .35, .2, .7, .7);
            for (int c = 1; c <= cars; c++) {
                double z = -c * 3.8 - .3;
                train.box(c, "embersteel_plate", -1.2, .3, z - 1.6, 2.4, 1.1, 3.2);
                train.box(c, c == 1 ? "minecraft:coal_block" : c == 2 ? "embersteel_ore" : "minecraft:barrel", -1, 1.2, z - 1.4, 2, .6, 2.8);
                train.box(c, "embersteel_grate", -1.25, 0, z - 1, 2.5, .6, .6);
                train.box(c, "embersteel_grate", -1.25, 0, z + .4, 2.5, .6, .6);
            }
            train.seat(0, 0, 1.05, .1, .6);
            train.seat(0, -.6, 1.05, -1.2, .6);
            train.seat(0, .6, 1.05, -1.2, .6);
            train.seat(1, 0, 1.8, -4, 1.8);
            for (ServerPlayer p : people()) Fx.flash(p, 0xFF0A0809, 18);
            board();
            if (beast != null) {
                LIVE.remove(beast);
                beast.discard();
            }
            beast = k < 3 ? MobSystem.spawn(l, NS + "hot_pursuit", BlockPos.containing(from)) : null;
            if (beast != null) {
                LIVE.add(beast);
                beast.setNoAi(true);
                beast.setInvulnerable(true);
                beast.setNoGravity(true);
                beast.noPhysics = true;
                haunt();
            }
            if (k < 3) for (ServerPlayer p : people()) word(p, LEG[k], ORANGE);
            if (k == 0) for (ServerPlayer p : people()) p.displayClientMessage(Component.literal("Left and right change the track. Forward shovels coal. Jump hops. Vent at what is behind you."), false);
        }

        /** Right behind the last wagon. */
        private void haunt() {
            Vec3 at = train.at.subtract(train.dir.scale(gap)).subtract(train.left.scale(side * .8));
            float yaw = (float) Math.toDegrees(Math.atan2(-train.dir.x, train.dir.z));
            beast.moveTo(at.x, from.y + Math.abs(Math.sin(t * .35)) * .7, at.z, yaw, 0);
            beast.setYHeadRot(yaw);
            beast.setYBodyRot(yaw);
        }

        @Override
        void tick() {
            t++;
            if (leg < 0) {
                if (t >= 48) leg(0);
                return;
            }
            if (!anybody()) return;
            if (pause > 0) {
                pause--;
                ready(train.at);
                return;
            }
            ServerPlayer lead = people().getFirst();
            boolean stoke = lead.zza > .1f && stun == 0;
            double top = stun > 0 ? .55 : leg == 3 ? .8 : .78 + (stoke ? .26 : 0) + leg * .03;
            v += Math.clamp(top - v, -.12, .03);
            if (!ready(train.at.add(train.dir.scale(v)))) return;
            run++;
            s += v;
            if (stoke && leg < 3) add(lead, .17f);
            if (heat(lead) >= 99 && stun == 0 && ready(lead)) {
                stun = 26;
                word(lead, "TOO HOT! VENT!", ORANGE);
            }
            if (stun > 0) stun--;
            if (Math.abs(lead.xxa) > .3f && BuriedSun.ready(lead, "points", 7) && leg < 3) {
                int want = Math.clamp(lane + (lead.xxa > 0 ? 1 : -1), -1, 1);
                if (want != lane) Fx.sound(l, train.at, Sounds.get("sfx.clank"), .7f, 1.3f);
                lane = want;
            }
            side += Math.clamp(lane * 4 - side, -.55, .55);
            if (hop > 0) hop--;
            else if (Ride.jumps(lead) && leg < 3) hop = 14;
            double up = hop > 0 ? 2.4 * Math.sin(Math.PI * hop / 14) : 0;
            train.move(from.add(train.dir.scale(s)).add(train.left.scale(side)).add(0, up, 0));
            if (t % 9 == 0) Fx.sound(l, train.at, Sounds.get("sfx.clank"), .45f, .8f + (float) v * .4f);
            l.sendParticles(ParticleTypes.CLOUD, train.at.x + train.dir.x * 3, train.at.y + 2.3, train.at.z + train.dir.z * 3, 1, .1, .1, .1, .02);
            if (stoke) l.sendParticles(ParticleTypes.FLAME, train.at.x - train.dir.x * 2, train.at.y + .4, train.at.z - train.dir.z * 2, 3, .5, .1, .5, .03);
            if (leg == 3) {
                if (s >= len) arrive();
                return;
            }
            crash(up);
            hunt(lead, up);
            if (leg < 3 && s >= len) leg(leg + 1);
        }

        private boolean ready(ServerPlayer p) {
            return BuriedSun.ready(p, "overheat", 60);
        }

        private void crash(double up) {
            Vec3 nose = train.at.add(train.dir.scale(3));
            for (int y = 1; y <= 2; y++) {
                BlockPos b = BlockPos.containing(nose.x, from.y + up + y, nose.z);
                if (l.getBlockState(b).getCollisionShape(l, b).isEmpty()) continue;
                bump("CRASH", 4);
                return;
            }
        }

        private void bump(String say, double lost) {
            ServerPlayer lead = people().getFirst();
            if (!BuriedSun.ready(lead, "bump", 22)) return;
            stun = 9;
            gap -= lost;
            for (ServerPlayer p : people()) p.hurt(l.damageSources().flyIntoWall(), Math.min(p.getMaxHealth() * .09f, Math.max(0, p.getHealth() - 1)));
            Fx.popup(l, train.at.add(train.dir.scale(3)).add(0, 2.5, 0), say, 0xFF5040, 1.6f);
            Fx.sound(l, train.at, Sounds.get("sfx.clang"), 1.4f, .8f);
            Fx.shake(l, train.at, 12, 1.4f, 10);
            l.sendParticles(ParticleTypes.LAVA, train.at.x, train.at.y + 1, train.at.z, 18, 1, .5, 1, .1);
        }

        private void hunt(ServerPlayer lead, double up) {
            gap = Math.min(44, gap + v - (.9 + leg * .035));
            haunt();
            if (t % 8 == 0) {
                Fx.shake(l, train.at, 10, (float) Math.clamp(10 / Math.max(6, gap), .15, 1.3), 5);
                Fx.sound(l, beast.position(), Sounds.get("sfx.step_beast"), 1.6f, .6f);
                l.sendParticles(ParticleTypes.LAVA, beast.getX(), beast.getY() + 7, beast.getZ(), 10, 4, 2, 4, .1);
            }
            if (t % 90 == 0) Fx.sound(l, beast.position(), Sounds.get("sfx.roar"), 2, .7f);
            if (t % 4 == 0) for (ServerPlayer p : people()) p.displayClientMessage(Component.literal("■ ".repeat(cars) + "  " + Math.round(gap) + " blocks behind you  ·  " + String.format(Locale.ROOT, "%.1f s", run / 20.)), true);
            if (rock < 0 && t % 58 == 0 && s < len - 50) {
                rock = s + 30;
                rockSide = l.random.nextInt(3) == 0 ? Math.clamp(lane + (l.random.nextBoolean() ? 1 : -1), -1, 1) : lane;
                rockIn = 26;
                Vec3 at = from.add(train.dir.scale(rock)).add(train.left.scale(rockSide * 4)).add(0, 1.1, 0);
                Vis.disc(l, at, 2.2f, 0xFF4030, 34);
                Fx.popup(l, at.add(0, 3, 0), "MIND!", 0xFF5040, 1.6f);
                Fx.sound(l, train.at, Sounds.get("sfx.warn"), 1, 1.2f);
                Fx.line(l, ParticleTypes.FLAME, beast.position().add(0, 9, 0), at, 1.6);
            }
            if (rock >= 0 && s > rock - 2.5) {
                if (Math.abs(side - rockSide * 4) < 2 && up < 1) bump("CLONK", 4);
                else if (up >= 1 && Math.abs(side - rockSide * 4) < 2) word(lead, "HOP", GOLD);
                Fx.sphere(l, ParticleTypes.LAVA, from.add(train.dir.scale(rock)).add(train.left.scale(rockSide * 4)).add(0, 1.5, 0), 1.5, 16);
                rock = -1;
            }
            if (gap > 11 + cars * 3) return;
            train.drop(cars--);
            Fx.popup(l, train.at.add(0, 3.4, 0), cars > 0 ? "CRUNCH! " + cars + " LEFT" : "CRUNCH!", ORANGE, 1.9f);
            Fx.sound(l, train.at, Sounds.get("sfx.crack"), 2, .5f);
            Fx.shake(l, train.at, 20, 2, 16);
            gap += 16;
            if (cars == 0) lose();
        }

        /** Venting off the back of the train. It does not like steam in its eyes. */
        void vent(ServerPlayer p) {
            if (leg < 0 || leg > 2 || beast == null) return;
            gap = Math.min(44, gap + 11);
            Fx.popup(l, beast.position().add(0, 11, 0), "RRRAAAGH", ORANGE, 2);
            Fx.line(l, ParticleTypes.CLOUD, p.position().add(0, 1, 0), beast.position().add(0, 6, 0), .7);
            Fx.sound(l, beast.position(), Sounds.get("sfx.roar"), 2, 1);
        }

        @Override
        void end() {
            super.end();
            if (beast != null) {
                LIVE.remove(beast);
                beast.discard();
            }
            beast = null;
        }

        @Override
        void abandon() {
            end();
            if (real) sitDown(server, l);
        }

        @Override
        BlockPos back() {
            return WorldSystem.find(server, NS + "engine");
        }

        @Override
        void off(ServerPlayer p) {
            BlockPos out = WorldSystem.find(server, NS + "engine");
            if (out != null) WorldSystem.warp(p, l, out);
        }

        private void lose() {
            List<ServerPlayer> all = people();
            abandon();
            BlockPos out = WorldSystem.find(server, NS + "engine");
            for (ServerPlayer p : all) {
                Fx.flash(p, 0xFF0A0809, 24);
                if (out != null) WorldSystem.warp(p, l, out);
                word(p, "IT ATE THE TRAIN. THERE IS ANOTHER ONE", ORANGE);
            }
        }

        /** Out of the wall of Stoke, and a moment later something larger comes out beside it. */
        private void arrive() {
            double took = run / 20.;
            List<ServerPlayer> all = people();
            int kept = cars;
            end();
            // A stop before the burst must not leave the wall shut, see init.
            Facts.set(server, NS + "breach", "due");
            BlockPos yard = WorldSystem.find(server, NS + "yard"), out = WorldSystem.find(server, NS + "forecourt");
            for (ServerPlayer p : all) {
                if (out != null) WorldSystem.warp(p, l, out);
                Feats.earn(p, NS + "ran_the_shift");
                if (kept == 3) Feats.earn(p, NS + "all_wagons");
                Feats.record(p, NS + "shift_nine", took);
                Hooks.run(p, List.of("give:" + NS + "embersteel*2"));
                steps(p, "shift_nine", took, 82, 72, 64, "embersteel*5", "living_flame*1", "solar_core*1");
                Hooks.signal(p, NS + "ran_the_shift");
            }
            if (yard == null) return;
            Vec3 at = yard.getCenter();
            Sched.repeat(3, 14, i -> {
                Fx.shake(l, at, 60, 1 + i * .5f, 10);
                Fx.sound(l, at, Sounds.get("sfx.knock"), 2, .5f - i * .05f);
            });
            Sched.in(46, () -> {
                Facts.set(server, NS + "breach", "open");
                Fx.popup(l, at.add(0, 9, 0), "KRA-KOOOM", ORANGE, 3);
                Fx.sound(l, at, Sounds.get("sfx.burst"), 3, .5f);
                Fx.shake(l, at, 90, 3, 40);
                l.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y + 6, at.z, 30, 9, 6, 9, .1);
                l.sendParticles(ParticleTypes.LAVA, at.x, at.y + 6, at.z, 90, 12, 6, 12, .1);
            });
            if (real) Sched.in(80, () -> all.stream().filter(p -> !p.hasDisconnected() && here(p)).findFirst().ifPresent(p -> MobSystem.wake(p, BEHEMOTH)));
        }
    }
}

/** Old Forty. Its head is a creature like any other, the other thirty-seven blocks follow wherever the head has been. */
final class BuriedSunEel {
    private static final String NS = "buried_sun:";
    private static final int RINGS = 21;
    private static final double GAP = 1.75;
    private static final Map<UUID, Fight> FIGHTS = new HashMap<>();
    private static Eel guest;
    private static double way;
    private static int wait = 200;

    private BuriedSunEel() {}

    static void init() {
        Hooks.attack(NS + "pipes", (mob, target, attack, tick) -> {
            Fight f = FIGHTS.computeIfAbsent(mob.getUUID(), k -> new Fight(mob));
            return f.dive(target, attack, tick);
        });
        ServerEntityEvents.ENTITY_LOAD.register((e, l) -> {
            if (e instanceof WkMob m && m.contentId().equals(NS + "old_forty")) FIGHTS.put(m.getUUID(), new Fight(m));
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((e, src) -> {
            if (e instanceof WkMob m && m.contentId().equals(NS + "old_forty")) e.level().players().forEach(p -> {
                if (p instanceof ServerPlayer s && s.distanceTo(e) < 90) dev.worldkeepers.ui.Feats.earn(s, NS + "old_forty");
            });
        });
    }

    static void clear() {
        FIGHTS.clear();
        guest = null;
        way = 0;
        wait = 200;
    }

    static void tick(MinecraftServer s) {
        FIGHTS.values().removeIf(Fight::tick);
        pass(s);
    }

    /** Anything that follows a head: rings of scales with a belly of light and a fin. */
    private static final class Eel {
        final List<Entity[]> rings = new ArrayList<>();
        final LinkedList<Vec3> trail = new LinkedList<>();
        final Entity[] face;

        Eel(ServerLevel l, Vec3 at, boolean head) {
            for (int i = 0; i < RINGS; i++) {
                double w = 2.5 * (1 - Math.pow(i / (RINGS + 1.), 2.6)) + .35;
                rings.add(new Entity[]{part(l, at, "oster_tiles", 0, 0, 0, w, w, 2.1), part(l, at, "sunstream", 0, -w * .44, 0, w * .8, w * .22, 2.2), part(l, at, "main_glass", 0, w * .78, 0, .16, w * .6, 1.6)});
            }
            face = !head ? new Entity[0] : new Entity[]{part(l, at, "oster_tiles", 0, .1, .6, 2.9, 2.5, 3.2), part(l, at, "oster_tiles", 0, .3, 2.6, 2, 1.4, 1.8), part(l, at, "lamp_core", 1.3, .6, 1.4, .4, .8, .8), part(l, at, "lamp_core", -1.3, .6, 1.4, .4, .8, .8), part(l, at, "sunstream", 0, -1, 1.6, 2, .5, 3)};
        }

        private static Entity part(ServerLevel l, Vec3 at, String block, double x, double y, double z, double w, double h, double d) {
            return BuriedSunExtra.display(l, BuriedSunExtra.EEL, block, at, new Vec3(x - w / 2, y - h / 2, z - d / 2), new Vec3(w, h, d), 0);
        }

        /** The head is here now. */
        void follow(Vec3 to) {
            if (trail.isEmpty() || trail.getFirst().distanceToSqr(to) > .01) trail.addFirst(to);
            if (face.length > 0 && trail.size() > 1) set(face, to, to.subtract(trail.get(1)));
            double need = GAP, gone = 0;
            int ring = 0;
            Vec3 a = null;
            Iterator<Vec3> it = trail.iterator();
            while (it.hasNext()) {
                Vec3 b = it.next();
                if (ring >= RINGS) {
                    it.remove();
                    continue;
                }
                if (a != null) {
                    double d = a.distanceTo(b);
                    while (ring < RINGS && gone + d >= need) {
                        set(rings.get(ring++), a.lerp(b, (need - gone) / Math.max(d, .001)), a.subtract(b));
                        need += GAP;
                    }
                    gone += d;
                }
                a = b;
            }
            // Not all of it is out yet.
            for (; ring < RINGS && a != null; ring++) set(rings.get(ring), a, new Vec3(0, 0, 1));
        }

        /** Lies in rings around a place. */
        void coil(Vec3 c) {
            trail.clear();
            for (int i = 0; i < 80; i++) {
                double r = 4.2 + i * .045, a = i * .5 / r * 1.9;
                trail.add(c.add(Math.sin(a) * r, .9 + (a > 6.2 ? 1.6 : 0) * Math.min(1, (a - 6.2) / 2), Math.cos(a) * r - 4.2));
            }
            follow(trail.getFirst());
        }

        private static void set(Entity[] parts, Vec3 at, Vec3 dir) {
            float yaw = (float) Math.toDegrees(Math.atan2(-dir.x, dir.z)), pitch = (float) -Math.toDegrees(Math.atan2(dir.y, dir.horizontalDistance()));
            for (Entity e : parts) if (e != null) e.moveTo(at.x, at.y, at.z, yaw, pitch);
        }

        void discard(boolean puff) {
            for (Entity[] r : rings) for (Entity e : r) if (e != null) {
                if (puff && e == r[0]) ((ServerLevel) e.level()).sendParticles(ParticleTypes.CLOUD, e.getX(), e.getY(), e.getZ(), 6, .6, .6, .6, .03);
                BuriedSunExtra.LIVE.remove(e);
                e.discard();
            }
            for (Entity e : face) if (e != null) {
                BuriedSunExtra.LIVE.remove(e);
                e.discard();
            }
        }
    }

    // --- the fight in the gorge ---------------------------------------------------------------------------------------

    private static final class Fight {
        final WkMob m;
        final ServerLevel l;
        Eel body;
        Vec3 from, over, to;
        double at, len;
        boolean coiled;
        JsonObject attack;

        Fight(WkMob m) {
            this.m = m;
            l = (ServerLevel) m.level();
        }

        /** True when it is over. */
        boolean tick() {
            if (m.isRemoved() || !m.isAlive()) {
                if (body != null) body.discard(true);
                return true;
            }
            if (!m.level().isLoaded(m.blockPosition())) return false;
            if (body == null) body = new Eel(l, m.position(), false);
            m.setDeltaMovement(Vec3.ZERO);
            if (m.state() == WkMob.State.SLEEP) {
                if (!coiled) body.coil(m.position());
                coiled = true;
                to = null;
                return false;
            }
            coiled = false;
            if (m.state() == WkMob.State.STUN) {
                to = null;
                if (!l.getBlockState(m.blockPosition().below()).isSolid()) m.setPos(m.getX(), m.getY() - .5, m.getZ());
                body.follow(m.position().add(0, 1.2, 0));
                return false;
            }
            if (to != null) swim();
            else if (m.getTarget() != null) rest();
            return false;
        }

        /** Between two dives it looks out of the nearest pipe. */
        private void rest() {
            BlockPos hole = mouths().stream().min(Comparator.comparingDouble(b -> b.distToCenterSqr(m.position()))).orElse(null);
            if (hole == null) return;
            Vec3 goal = hole.getCenter().subtract(0, 1.4, 0), d = goal.subtract(m.position());
            step(d.length() < .9 ? goal : m.position().add(d.normalize().scale(.9)), d.length() < 2 ? m.getTarget().position().subtract(m.position()) : d);
        }

        private List<BlockPos> mouths() {
            List<BlockPos> all = new ArrayList<>();
            for (int i = 1; i <= 6; i++) {
                BlockPos b = WorldSystem.find(l.getServer(), NS + "mouth_" + i);
                if (b != null && b.closerThan(m.blockPosition(), 140)) all.add(b);
            }
            return all;
        }

        private void step(Vec3 at, Vec3 look) {
            float yaw = (float) Math.toDegrees(Math.atan2(-look.x, look.z));
            m.moveTo(at.x, at.y, at.z, yaw, 0);
            m.setYHeadRot(yaw);
            m.setYBodyRot(yaw);
            body.follow(at.add(0, 1.3, 0));
        }

        /** Nothing in the way that is thicker than a railing. The pipes at both ends are its own. */
        private boolean clear() {
            for (int i = 3; i <= 29; i++) if (!l.noBlockCollision(null, net.minecraft.world.phys.AABB.ofSize(curve(i / 32.).add(0, 1.6, 0), 1.8, 1.6, 1.8))) return false;
            return true;
        }

        private Vec3 curve(double t) {
            return from.scale((1 - t) * (1 - t)).add(over.scale(2 * t * (1 - t))).add(to.scale(t * t));
        }

        /** From one pipe to another, by way of whoever it is angry at. First the way lights up, a second later it comes. */
        boolean dive(LivingEntity target, JsonObject attack, int tick) {
            if (tick == 0) {
                if (target == null) return true;
                Vec3 here = m.position(), aim = target.position();
                List<BlockPos> holes = mouths();
                if (holes.isEmpty()) return true;
                holes.sort(Comparator.comparingDouble(b -> -b.getCenter().subtract(aim).normalize().dot(aim.subtract(here).normalize()) - b.getCenter().distanceTo(here) * .004));
                from = here;
                Vec3 end = null;
                for (BlockPos out : holes) {
                    end = out.getCenter().subtract(0, 1.4, 0);
                    // The curve goes through the target, not only towards it.
                    over = aim.scale(2).subtract(from.add(end).scale(.5));
                    to = end;
                    if (end.distanceTo(from) > 12 && clear()) break;
                    to = null;
                }
                if (to == null) return true;
                this.attack = attack;
                len = from.distanceTo(aim) + aim.distanceTo(end);
                at = -20 * 1.7 / len;
                for (int i = 0; i <= 24; i++) l.sendParticles(ParticleTypes.FLAME, curve(i / 24.).x, aim.y + .4, curve(i / 24.).z, 7, .7, .1, .7, .01);
                Fx.popup(l, end.add(0, 5, 0), "HERE NEXT", GOLD, 1.3f);
                hint(m, "Out of the line. When it passes or looks out of a pipe, Vent.");
                Fx.sound(l, here, Sounds.get("sfx.rumble"), 2, .7f);
            }
            return to == null;
        }

        private void swim() {
            at += 1.7 / len;
            if (at < 0) return;
            if (at >= 1) {
                step(to, to.subtract(over));
                to = null;
                return;
            }
            Vec3 now = curve(at);
            step(now, curve(Math.min(1, at + .02)).subtract(now));
            if (m.tickCount % 3 == 0) l.sendParticles(ParticleTypes.CLOUD, now.x, now.y + 1, now.z, 5, 1, .6, 1, .04);
            for (ServerPlayer p : l.players()) {
                if (!m.mayHit(p) || p.distanceToSqr(m) > 4000) continue;
                boolean head = p.position().distanceTo(now) < 3, tail = !head && body.rings.stream().anyMatch(r -> r[0] != null && r[0].position().distanceTo(p.position().add(0, .9, 0)) < 1.9);
                if (!head && !tail || !ready(p, "eel", 16)) continue;
                m.strike(p, Content.num(attack, "power", 1) * (head ? 1 : .6), attack);
                Fx.push(p, p.position().subtract(now).multiply(1, 0, 1).normalize().scale(.6).add(0, .4, 0));
            }
        }
    }

    /** A Vent close to its head, or in front of the pipe it sits in. */
    static void vented(ServerPlayer p, ServerLevel l) {
        for (Fight f : FIGHTS.values()) {
            if (f.l != l || f.m.distanceTo(p) > 9 || f.m.getTarget() == null || f.m.state() == WkMob.State.STUN) continue;
            f.m.hurt(l.damageSources().indirectMagic(p, p), (float) Balance.weapon(2) * 4);
            f.m.stagger(100);
            Fx.popup(l, f.m.position().add(0, 4.5, 0), "GLAAARGH", GOLD, 1.8f);
            Fx.sound(l, f.m.position(), Sounds.get("sfx.steam"), 2, .6f);
            Fx.shake(l, f.m.position(), 40, 1.2f, 16);
        }
    }

    // --- and now and then, through the glass in the middle of the city ------------------------------------------------

    static Vec3 turn(WorldSystem.Site s, double x, double y, double z) {
        Vec3 c = Vec3.atCenterOf(s.center());
        return s.rotation() == Rotation.CLOCKWISE_90 ? c.add(-z, y, x) : s.rotation() == Rotation.CLOCKWISE_180 ? c.add(-x, y, -z) : s.rotation() == Rotation.COUNTERCLOCKWISE_90 ? c.add(z, y, -x) : c.add(x, y, z);
    }

    /** The same curve as main_() in buried_sun_builds.py, seen from the plaza, which lies 104 above the bottom. */
    private static Vec3 main(WorldSystem.Site s, double y) {
        double a = Math.toRadians(-58.6 + (y - 12) * 8.372);
        return turn(s, 22 * Math.cos(a), y - 104, 22 * Math.sin(a));
    }

    private static void pass(MinecraftServer server) {
        if (guest == null) {
            if (--wait > 0) return;
            wait = 100;
            WorldSystem.Site s = WorldSystem.site(server, NS + "stoke");
            ServerLevel l = dev.worldkeepers.Worldkeepers.level(server, "buried_sun");
            if (s == null || l == null || l.players().stream().noneMatch(p -> Math.hypot(p.getX() - s.center().getX(), p.getZ() - s.center().getZ()) < 48 && p.getY() < s.center().getY() + 4)) return;
            way = 12;
            guest = new Eel(l, main(s, 12), true);
            l.players().forEach(p -> Fx.sound(l, p.position(), Sounds.get("sfx.rumble"), .7f, .5f));
            return;
        }
        WorldSystem.Site s = WorldSystem.site(server, NS + "stoke");
        way += .36;
        Vec3 at = main(s, Math.min(98, way));
        guest.follow(at);
        if ((int) (way * 3) % 11 == 0) Fx.sound(guest.rings.getFirst()[0].level(), at, Sounds.get("sfx.whoosh"), 1.2f, .5f);
        if (way < 98 + 4) return;
        guest.discard(false);
        guest = null;
        wait = 1500;
    }
}
