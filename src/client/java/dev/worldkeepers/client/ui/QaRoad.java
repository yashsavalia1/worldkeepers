package dev.worldkeepers.client.ui;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.boss.Bosses;
import dev.worldkeepers.client.Scenes;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Sched;
import dev.worldkeepers.dungeon.Dungeons;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.portal.Portals;
import dev.worldkeepers.ride.Ride;
import dev.worldkeepers.story.StorySystem;
import dev.worldkeepers.travel.Waystations;
import dev.worldkeepers.world.Spread;
import dev.worldkeepers.world.WorldSystem;
import dev.worldkeepers.worlds.LastMigration;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Pictures of The Walking Town for the harness: arrival, the entrances, rooms, the boss. */
public final class QaRoad {
    private static final String NS = "last_migration", P = NS + ":";

    private QaRoad() {}

    public static void init() {
        Scenes.add("road_arrive", mc -> QaSun.server(mc, p -> WorldSystem.warp(p, NS)), 300);
        // Eye and what it looks at, in the numbers of the drawing.
        town("road_town", new Vec3(60, 44, 150), new Vec3(92, 56, 38));
        town("road_square", new Vec3(97, 71, 60), new Vec3(106, 70, 30));
        town("road_deck", new Vec3(112, 80, 48), new Vec3(60, 74, 38));
        town("road_stair", new Vec3(86, 5, 82), new Vec3(74, 30, 52));
        for (String d : List.of("sheepfold", "quarry", "heel_lake", "kettle_ford", "toll_house", "lost_property")) Scenes.add("road_" + d, mc -> QaSun.server(mc, p -> {
            BlockPos at = spot(p, d).at();
            eye(p, Vec3.atCenterOf(at).add(26, 26, 40), Vec3.atCenterOf(at).add(0, 2, d.equals("sheepfold") ? -14 : 0));
        }), 420);
        for (String d : List.of("sheepfold", "quarry")) for (int i = 0; i < 6; i++) {
            int n = i;
            Scenes.add("road_" + d + "_" + i, mc -> QaSun.server(mc, p -> {
                List<Spread.Room> rooms = spot(p, d).rooms();
                // The first is the entrance, the last the room of the miniboss.
                var b = rooms.get(n == 5 ? rooms.size() - 1 : Math.min(n * 2, rooms.size() - 1)).inside();
Vec3 mid = new Vec3((b.minX() + b.maxX() + 1) / 2., b.minY() + 1.5, (b.minZ() + b.maxZ() + 1) / 2.), from = mid.add(0, 3, 0);
                level(p).getChunk(BlockPos.containing(mid));
                for (double[] c : new double[][]{{1, 1}, {-1, 1}, {-1, -1}, {1, -1}}) {
                    Vec3 v = mid.add(c[0] * (b.getXSpan() / 2. - 2.5), 2.6, c[1] * (b.getZSpan() / 2. - 2.5));
                    if (level(p).getBlockState(BlockPos.containing(v)).isAir() && level(p).getBlockState(BlockPos.containing(v).above()).isAir()) from = v;
                }
                eye(p, from, mid);
            }), 260);
        }
        Scenes.add("road_bide", mc -> QaSun.server(mc, p -> QaSun.look(p, NS, "bide", new Vec3(50, 40, 70), new Vec3(0, -40, -6))), 420);
        Scenes.add("road_altar", mc -> QaSun.server(mc, p -> QaSun.look(p, NS, "bide", new Vec3(16, -52, 22), new Vec3(0, -57, 0))), 260);
        Scenes.add("road_giant", mc -> QaSun.server(mc, p -> {
            QaSun.look(p, NS, "bide", new Vec3(18, -50, 24), new Vec3(0, -50, -4));
            Sched.in(120, () -> MobSystem.spawn(level(p), P + "follower", WorldSystem.site(p.server, P + "bide").center().offset(0, -59, -6)));
        }), 260);
        Scenes.add("road_walks", mc -> QaSun.server(mc, QaRoad::walks), 1300);
        Scenes.add("road_lift", mc -> QaSun.server(mc, QaRoad::lift), 700);
        Scenes.add("road_lake", mc -> QaSun.server(mc, QaRoad::lake), 700);
    }

    private static void log(String text) {
        System.out.println("QA road " + text);
    }

    /** Beats the Sheepdog on paper, stands on the deck and looks where everybody is afterwards. */
    private static void walks(ServerPlayer p) {
        WorldSystem.Site old = WorldSystem.site(p.server, P + "yonder"), next = WorldSystem.site(p.server, P + "yonder_shelf");
        eye(p, LastMigration.world(old.center(), old.rotation(), new Vec3(101, 70, 46)), LastMigration.world(old.center(), old.rotation(), new Vec3(104, 70, 30)));
        Sched.in(100, () -> Portals.raise(level(p), Portals.facing(Portals.FRAMES.stream().filter(f -> f.keys().stream().anyMatch(k -> k.to().equals(NS))).findFirst().orElseThrow(), BlockPos.containing(LastMigration.world(old.center(), old.rotation(), new Vec3(95, 3, 143))), old.rotation().rotate(Direction.EAST), old.center())));
        Sched.in(160, () -> Bosses.WON.forEach(w -> w.won(p.server, p.getUUID(), NS + "/sheepfold", BlockPos.ZERO)));
        Sched.repeat(20, 50, n -> {
            boolean there = Facts.get(p.server, P + "town").equals("1");
            Vec3 at = LastMigration.local(next.center(), next.rotation(), p.position());
            BlockPos forge = BlockPos.containing(LastMigration.world(old.center(), old.rotation(), new Vec3(104, 68, 59)));
            log("walks " + n * 50 + " goes " + Facts.get(p.server, P + "goes") + " town " + Facts.get(p.server, P + "town") + (there ? " guest at " + at + ", Gerda in the new place " + next.box().isInside(MobSystem.home(p.server, P + "gerda").pos())
                    + ", lamp " + Waystations.lit(p.server, NS) + ", old forge " + level(p).getBlockState(forge).getBlock() + ", way back " + Facts.get(p.server, P + "way_back") + ", spawn " + next.box().isInside(WorldSystem.firstSpawn(level(p))) + " at " + LastMigration.local(next.center(), next.rotation(), Vec3.atBottomCenterOf(WorldSystem.firstSpawn(level(p)))) : ""));
            if (there && n == 19) eye(p, LastMigration.world(next.center(), next.rotation(), new Vec3(60, 44, 150)), LastMigration.world(next.center(), next.rotation(), new Vec3(92, 56, 38)));
        });
    }

    private static BlockPos mark(Spread.Spot s, String key) {
        return s.marks().stream().filter(m -> m.key().equals(key)).map(Spread.Mark::at).findFirst().orElse(null);
    }

    private static void pull(ServerPlayer p, BlockPos crank) {
        p.teleportTo(level(p), crank.getX() + .5, crank.getY(), crank.getZ() + 1.5, 180, 10);
        Hooks.USES.get(P + "lift").use(p, level(p), crank, ItemStack.EMPTY);
    }

    /** Without a winch, with one, down, up. */
    private static void lift(ServerPlayer p) {
        Spread.Spot s = spot(p, "quarry");
        BlockPos crank = mark(s, "own:lift_crank"), foot = mark(s, "own:lift_foot"), down = mark(s, "down");
        p.getAbilities().flying = false;
        p.onUpdateAbilities();
        p.teleportTo(level(p), crank.getX() + .5, crank.getY(), crank.getZ() + 1.5, 180, 10);
        Sched.in(140, () -> {
            pull(p, crank);
            log("lift without winch: rides " + (p.getVehicle() != null) + ", closed " + Dungeons.closed(level(p), s) + ", crank " + level(p).getBlockState(crank).getBlock() + ", shaft " + (down.getY() - foot.getY()));
            for (int y = down.getY(); y > foot.getY(); y--) if (!level(p).getBlockState(new BlockPos(down.getX(), y, down.getZ())).getCollisionShape(level(p), down).isEmpty()) log("lift shaft closed at " + y);
            StorySystem.give(p, StorySystem.stack(P + "lift_winch"));
        });
        Sched.in(200, () -> {
            pull(p, crank);
            log("lift with winch: rides " + (p.getVehicle() != null) + ", closed " + Dungeons.closed(level(p), s));
        });
        Sched.in(420, () -> {
            log("lift down: rides " + (p.getVehicle() != null) + ", " + p.blockPosition() + " foot " + foot);
            BlockPos low = BlockPos.betweenClosedStream(foot.offset(-6, 0, -6), foot.offset(6, 1, 6)).filter(q -> level(p).getBlockState(q).is(level(p).getBlockState(crank).getBlock())).findFirst().map(BlockPos::immutable).orElse(null);
            if (low == null) log("lift has no crank below");
            else pull(p, low);
        });
        Sched.in(650, () -> log("lift up: rides " + (p.getVehicle() != null) + ", " + p.blockPosition() + " crank " + crank));
    }

    /** Blows the whistle beside the lake, wakes the house and looks how far it runs. */
    private static void lake(ServerPlayer p) {
        Spread.Spot s = spot(p, "heel_lake");
        BlockPos home = mark(s, "miniboss");
        p.getAbilities().flying = false;
        p.onUpdateAbilities();
        // Nobody goes for a player who cannot be hurt at all.
        for (var e : List.of(MobEffects.DAMAGE_RESISTANCE, MobEffects.REGENERATION)) p.addEffect(new MobEffectInstance(e, 2000, 4));
        p.teleportTo(level(p), home.getX() + 9.5, home.getY() + 1, home.getZ() + .5, 90, 5);
        Sched.in(160, () -> {
            log("lake whistle " + Ride.walker(p) + ", rides " + p.getVehicle() + ", boxes " + s.marks().stream().filter(m -> m.key().equals("chest")).count());
            p.setGameMode(GameType.SURVIVAL);
        });
        Vec3[] was = {null};
        Sched.repeat(11, 50, n -> {
            WkMob six = MobSystem.find(level(p), P + "number_six");
            log("lake " + n * 50 + " house " + (six == null ? "none" : six.position() + " target " + (six.getTarget() != null) + " ran " + (was[0] == null ? 0 : Math.round(six.position().distanceTo(was[0])))));
            if (six != null) was[0] = six.position();
        });
    }

    private static ServerLevel level(ServerPlayer p) {
        return Worldkeepers.level(p.server, NS);
    }

    private static Spread.Spot spot(ServerPlayer p, String place) {
        return Spread.nearest(level(p), NS + "/" + place, BlockPos.ZERO, s -> true);
    }

    private static void town(String name, Vec3 from, Vec3 to) {
        Scenes.add(name, mc -> QaSun.server(mc, p -> {
            WorldSystem.Site s = LastMigration.here(p.server);
            eye(p, LastMigration.world(s.center(), s.rotation(), from), LastMigration.world(s.center(), s.rotation(), to));
        }), 320);
    }

    private static void eye(ServerPlayer p, Vec3 at, Vec3 to) {
        Vec3 d = to.subtract(at);
        p.getAbilities().flying = true;
        p.onUpdateAbilities();
        p.teleportTo(level(p), at.x, at.y - 1.6, at.z, (float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG), (float) (-Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG));
    }
}
