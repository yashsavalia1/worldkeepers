package dev.worldkeepers.client.ui;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.client.Scenes;
import dev.worldkeepers.core.Balance;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.core.Sched;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.world.WorldSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

import java.util.Set;
import java.util.TreeSet;
import java.util.function.Consumer;

/** Pictures and fights of The Buried Sun for the harness. */
public final class QaSun {
    private static final String NS = "buried_sun:";
    /** On the bridge, and the middle of the sun. */
    private static final Vec3 BRIDGE = new Vec3(0, 9, -132), SUN = new Vec3(0, 56, 0);

    /** Cameras: name, site, eye, what it looks at, counted from the base of the site as it was drawn. */
    private static final String VIEWS = """
            v_yard stoke 0 8 -140 0 16 -194
            v_plaza stoke 0 6 38 0 61 -2
            v_shaft stoke 33 -9 14 -27 -64 -12
            v_sixth stoke 40 -80 12 -12 -34 -6
            v_market stoke 58 -11 -6 38 -11 -32
            v_reach stoke -60 32 0 -12 30 0
            v_crown stoke 0 143 26 0 138 -12
            v_crown_out stoke -10 142 -16 -12 46 -182
            v_gorge stoke 2 -38 -120 -32 -32 -90
            v_gorge_top stoke -50 8 -132 28 -24 -97
            v_mines_out royal_mines -25 24 -77 0 34 -25
            v_drift royal_mines 3 -10 -5 -7 -12 -25
            v_pump royal_mines 0 -37 -19 0 -37 10
            v_engine royal_mines 10 -38 37 19 -40 27
            v_arch_out forbidden_archives -64 16 -42 0 49 0
            v_arch_in forbidden_archives -13 -37 0 10 -30 0
            v_treetop forbidden_archives -10 92 10 20 54 70
            v_stair_foot kings_stair 0 3 19 0 48 -60
            v_hall kings_stair 0 72 -60 0 74 -110
            v_armory kings_stair 14 39 -21 24 38 -19
            v_tap_out the_tap 0 3 51 0 54 0
            v_tap_in the_tap -11 5 -5 7 2 -23
            v_temple_out sunkeepers_temple 0 4 -64 0 60 0
            v_temple_in sunkeepers_temple 0 50 34 0 46 -22
            v_furnace_in first_furnace 12 5 10 -8 4 -8
            v_winter_in winter_garden 0 4 30 -2 8 -10
            v_long_1 long_drift -36 13 181 -36 12 101
            v_long_2 long_drift 0 25 181 0 24 101
            v_long_3 long_drift 36 13 181 36 12 101
            v_slide stoke 8 142 -4 16 134 20
            """;

    private QaSun() {}

    public static void init() {
        Scenes.add("sun_arrive", mc -> server(mc, p -> WorldSystem.warp(p, "buried_sun")), 300);
        view("sun_far", new Vec3(-60, 34, -170), SUN);
        view("sun_shaft", new Vec3(2.5, -38, -31), new Vec3(0, -14, 6));
        for (String end : new String[]{"keep", "free", "share"}) Scenes.add("sun_" + end, mc -> server(mc, p -> {
            Facts.set(p.server, NS + "resolution", end);
            look(p, "buried_sun", "stoke", BRIDGE, SUN);
        }), 340);
        VIEWS.lines().map(v -> v.split(" ")).forEach(v -> Scenes.add(v[0], mc -> server(mc, p -> look(p, "buried_sun", v[1], turned(p, v, 2), turned(p, v, 5))), 200));
        fight("buried_sun", "shut_off_man", "stoke", 45);
        fight("buried_sun", "old_grist", "royal_mines", 45);
        fight("buried_sun", "the_index", "forbidden_archives", 45);
        fight("buried_sun", "mother_soot", "first_furnace", 45);
        fight("buried_sun", "the_lodger", "the_tap", 45);
        fight("buried_sun", "molten_behemoth", "royal_mines", 132);
        fight("buried_sun", "king_upstairs", "kings_stair", 130);
        fight("buried_sun", "sunkeeper", "sunkeepers_temple", 150);
        fight("buried_sun", "old_forty", "stoke", 45);
        for (String boss : new String[]{"molten_behemoth", "king_upstairs", "sunkeeper", "old_forty"}) for (int half = 1; half <= 2; half++) arena(boss, half);
        Scenes.add("sun_chase", mc -> server(mc, p -> use(p, "engine", "engine")), 250);
        Scenes.add("sun_chase_2", mc -> server(mc, p -> use(p, "engine", "engine")), 560);
        Scenes.add("sun_line", mc -> server(mc, p -> use(p, "station_stoke", "ticket")), 260);
    }

    private static void use(ServerPlayer p, String point, String block) {
        WorldSystem.warp(p, NS + point);
        Sched.in(60, () -> Hooks.USES.get(NS + block).use(p, p.serverLevel(), p.blockPosition(), ItemStack.EMPTY));
    }

    /** The fight as it looks early (1) and late (2), from a few steps back. */
    private static void arena(String boss, int half) {
        String id = NS + boss;
        Scenes.add("arena_" + boss + "_" + half, mc -> server(mc, p -> {
            ServerLevel level = Worldkeepers.level(p.server, "buried_sun");
            WorldSystem.warp(p, level, WorldSystem.find(p.server, id));
            Sched.in(80, () -> {
                p.setGameMode(GameType.SURVIVAL);
                MobSystem.wake(p, id);
            });
            Sched.repeat(60, 5, i -> p.setHealth(p.getMaxHealth()));
            Sched.in(110, () -> {
                if (half == 2 && MobSystem.find(level, id) instanceof WkMob m) m.setHealth(m.getMaxHealth() * .25f);
            });
            Sched.in(200, () -> {
                if (!(MobSystem.find(level, id) instanceof WkMob m)) return;
                Vec3 d = p.position().subtract(m.position()).multiply(1, 0, 1).normalize(), at = m.position().add(d.scale(m.getBbWidth() + 13)), to = m.position().add(0, m.getBbHeight() * .6, 0).subtract(at.add(0, 1.6, 0));
                p.teleportTo(level, at.x, at.y + .2, at.z, (float) (Mth.atan2(-to.x, to.z) * Mth.RAD_TO_DEG), (float) (-Mth.atan2(to.y, to.horizontalDistance()) * Mth.RAD_TO_DEG));
            });
        }), 232);
    }

    static void server(Minecraft mc, Consumer<ServerPlayer> run) {
        mc.options.hideGui = true;
        var server = mc.getSingleplayerServer();
        server.execute(() -> run.accept(server.getPlayerList().getPlayers().getFirst()));
    }

    private static void view(String name, Vec3 from, Vec3 to) {
        Scenes.add(name, mc -> server(mc, p -> look(p, "buried_sun", "stoke", from, to)), 160);
    }

    /** Both places count from the middle of the site. */
    private static Vec3 turned(ServerPlayer p, String[] v, int i) {
        double x = Double.parseDouble(v[i]), y = Double.parseDouble(v[i + 1]), z = Double.parseDouble(v[i + 2]);
        return switch (WorldSystem.site(p.server, NS + v[1]).rotation()) {
            case NONE -> new Vec3(x, y, z);
            case CLOCKWISE_90 -> new Vec3(-z, y, x);
            case CLOCKWISE_180 -> new Vec3(-x, y, -z);
            case COUNTERCLOCKWISE_90 -> new Vec3(z, y, -x);
        };
    }

    static void look(ServerPlayer p, String ns, String site, Vec3 from, Vec3 to) {
        Vec3 c = Vec3.atBottomCenterOf(WorldSystem.site(p.server, ns + ":" + site).center()), at = c.add(from), d = to.subtract(from);
        p.getAbilities().flying = true;
        p.onUpdateAbilities();
        p.teleportTo(Worldkeepers.level(p.server, ns), at.x, at.y - 1.6, at.z, (float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG), (float) (-Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG));
    }

    /** Goes to the boss where it lives and hits it every third tick with a weapon of the right tier. */
    static void fight(String ns, String boss, String site, int hits) {
        String id = ns + ":" + boss;
        Scenes.add("fight_" + boss, mc -> {
            Scenes.command(mc, "tick rate 60");
            server(mc, p -> {
                ServerLevel level = Worldkeepers.level(p.server, ns);
                BlockPos at = WorldSystem.find(p.server, id);
                WorldSystem.warp(p, level, at == null ? WorldSystem.site(p.server, ns + ":" + site).center() : at);
                Sched.in(120, () -> {
                    p.setGameMode(GameType.SURVIVAL);
                    MobSystem.wake(p, id);
                });
                Sched.in(170, () -> duel(p, level, id, hits));
            });
        }, 190 + (hits + 60) * 3);
    }

    private static void duel(ServerPlayer p, ServerLevel level, String id, int hits) {
        WkMob m = MobSystem.find(level, id);
        if (m == null) {
            p.setGameMode(GameType.CREATIVE);
            System.out.println("QA " + id + " did not wake, player " + p.blockPosition());
            return;
        }
        Set<String> seen = new TreeSet<>();
        int[] n = {0, 0, 0, 0};
        float full = m.getHealth();
        Vec3 home = m.position();
        Sched.repeat(hits + 60, 3, i -> {
            if (n[3] > 0) return;
            if (m.isRemoved() || !m.isAlive() || i == hits + 59) {
                n[3] = 1;
                p.setGameMode(GameType.CREATIVE);
                System.out.println("QA " + id + (m.isAlive() && !m.isRemoved() ? " STILL STANDS with " + m.getHealth() + " of " + full : " down") + " after " + n[0] + " hits, phases " + (n[2] + 1) + ", hurt me " + n[1] + " times, attacks " + seen + ", state " + m.state() + ", moved " + (int) m.position().distanceTo(home));
                return;
            }
            if (p.getHealth() < p.getMaxHealth()) n[1]++;
            p.setHealth(p.getMaxHealth());
            p.clearFire();
            if (id.endsWith("king_upstairs")) {
                Vec3 back = m.position().subtract(Vec3.directionFromRotation(0, m.yBodyRot).scale(m.getBbWidth() / 2 + 2));
                p.teleportTo(back.x, back.y, back.z);
            } else if (i % 5 == 0) p.teleportTo(m.getX(), m.getY(), m.getZ() - m.getBbWidth() / 2 - 2);
            if (i % 15 == 7 && id.startsWith(NS)) {
                Keeper.of(p).sub("buried_sun").putFloat("heat", 100);
                Hooks.USES.get(NS + "ability").use(p, level, p.blockPosition(), ItemStack.EMPTY);
            }
            n[2] = Math.max(n[2], m.phase());
            if (m.windup() != null && !m.windup().isEmpty()) seen.add(m.windup());
            float before = m.getHealth();
            m.invulnerableTime = 0;
            m.hurt(level.damageSources().playerAttack(p), (float) Balance.weapon(Balance.tier(1)));
            if (m.getHealth() < before) n[0]++;
        });
    }
}
