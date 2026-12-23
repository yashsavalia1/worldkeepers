package dev.worldkeepers.client.ui;

import dev.worldkeepers.client.Scenes;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.core.Sched;
import dev.worldkeepers.mob.Difficulty;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.world.WorldSystem;
import dev.worldkeepers.worlds.FirstmarkExtra;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Moving pictures of the Overworld: the goose, the first fight, the windmill, the Mile and the Turnpike. The scenes of one group belong together, in this order. */
public final class QaFirst {
    /** Where the free camera is, seen from the player, or null while the player is the camera. */
    private static Vec3 beside;
    private static ArmorStand eye;
    private static boolean watching;
    private static long told;

    private QaFirst() {}

    public static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(QaFirst::follow);

        Scenes.add("first_goose_1", mc -> {
            view(mc, CameraType.FIRST_PERSON, null);
            QaSun.server(mc, p -> {
                go(p, "first_stone", new Vec3(0, 0, 0), "well");
                Difficulty.set(p.server, Difficulty.FAIR);
                Keeper.of(p).flag("firstmark:woke", true);
            });
        }, 160);
        Scenes.add("first_goose_2", mc -> {
            server(mc, p -> Keeper.of(p).flag("firstmark:woke", false));
            mc.options.hideGui = false;
        }, 70);
        Scenes.add("first_goose_3", mc -> {}, 56);
        Scenes.add("first_goose_4", mc -> {}, 1);
        Scenes.add("first_goose_5", mc -> view(mc, CameraType.THIRD_PERSON_BACK, null), 20);
        Scenes.add("first_fight_1", mc -> {
            view(mc, CameraType.FIRST_PERSON, null);
            QaSun.server(mc, p -> {
                go(p, "first_stone", new Vec3(0, 0, 0), "well");
                Keeper.of(p).flag("firstmark:first_fight", false);
                Keeper.of(p).flag("firstmark:fed", true);
                Keeper.of(p).flag("firstmark:slab", false);
            });
            mc.options.hideGui = false;
        }, 90);
        Scenes.add("first_fight_2", mc -> server(mc, p -> p.serverLevel().getEntitiesOfClass(WkMob.class, p.getBoundingBox().inflate(30), m -> m.contentId().equals("worldkeepers:scribble")).forEach(m -> m.kill())), 60);

        Scenes.add("first_sail_0", mc -> {
            view(mc, CameraType.FIRST_PERSON, null);
            QaSun.server(mc, p -> go(p, "sail_side", new Vec3(4, 3, 17), "sail_hub"));
        }, 200);
        Scenes.add("first_sail_1", mc -> {
            view(mc, CameraType.THIRD_PERSON_BACK, null);
            QaSun.server(mc, p -> {
                go(p, "sail_side", new Vec3(-5, 0, 4), "sail_hub");
                use(p, "firstmark:sail", p.blockPosition());
            });
        }, 40);
        Scenes.add("first_sail_2", mc -> {}, 27);
        Scenes.add("first_sail_3", mc -> view(mc, CameraType.THIRD_PERSON_FRONT, null), 27);
        Scenes.add("first_sail_4", mc -> view(mc, CameraType.FIRST_PERSON, null), 27);
        Scenes.add("first_sail_5", mc -> view(mc, CameraType.THIRD_PERSON_BACK, null), 52);

        Scenes.add("first_mile_0", mc -> {
            view(mc, CameraType.FIRST_PERSON, null);
            QaSun.server(mc, p -> go(p, "road_end", new Vec3(3, 0, 3), "road_end"));
        }, 200);
        Scenes.add("first_mile_1", mc -> {
            view(mc, CameraType.THIRD_PERSON_BACK, null);
            QaSun.server(mc, p -> {
                Facts.set(p.server, "overworld:road_open", "yes");
                use(p, "firstmark:road_end", WorldSystem.find(p.server, "firstmark:road_end"));
            });
        }, 90);
        Scenes.add("first_mile_2", mc -> view(mc, null, new Vec3(20, 2, 9)), 25);
        Scenes.add("first_mile_3", mc -> view(mc, null, new Vec3(20, 2, 9)), 20);
        Scenes.add("first_mile_4", mc -> view(mc, CameraType.FIRST_PERSON, null), 20);
        Scenes.add("first_mile_5", mc -> view(mc, CameraType.THIRD_PERSON_FRONT, null), 20);

        Scenes.add("first_pike_0", mc -> {
            server(mc, ServerPlayer::stopRiding);
            view(mc, CameraType.FIRST_PERSON, null);
            QaSun.server(mc, p -> stand(p, middle(p), new Vec3(0, 3, 0), middle(p).add(9, 2, 0)));
        }, 200);
        Scenes.add("first_pike_1", mc -> QaSun.server(mc, p -> {
            if (!FirstmarkExtra.Turnpike.call(p, spot(p))) return;
            Vec3 b = FirstmarkExtra.Turnpike.beast.position(), to = middle(p).subtract(b).multiply(1, 0, 1).normalize();
            stand(p, b, to.scale(27).add(-to.z * 13, 7, to.x * 13), b.add(0, 7, 0));
        }), 70);
        Scenes.add("first_pike_2", mc -> {}, 20);
        Scenes.add("first_pike_3", mc -> {}, 20);
        Scenes.add("first_pike_4", mc -> server(mc, p -> {
            WkMob b = FirstmarkExtra.Turnpike.beast;
            if (b == null) return;
            b.setHealth(b.getMaxHealth() * .8f);
            Sched.in(45, () -> FirstmarkExtra.Turnpike.climb(p));
        }), 30);
        Scenes.add("first_pike_5", mc -> view(mc, CameraType.THIRD_PERSON_BACK, null), 50);
    }

    /** Into the log once a second: where the player really is, and what is around. */
    private static void tell(Minecraft mc) {
        if (mc.player == null || mc.level == null || mc.level.getGameTime() % 20 != 0 || mc.level.getGameTime() == told) return;
        told = mc.level.getGameTime();
        String who = mc.level.getEntitiesOfClass(WkMob.class, mc.player.getBoundingBox().inflate(60), m -> m.contentId().matches("firstmark:(gate_goose|the_mile|turnpike)|worldkeepers:scribble")).stream().map(m -> m.contentId() + " " + m.blockPosition().toShortString()).toList().toString();
        System.out.println("FIRST " + mc.player.blockPosition().toShortString() + " yaw " + Math.round(Mth.wrapDegrees(mc.player.getYRot())) + " on " + mc.player.getVehicle() + " sees " + who);
    }

    /** type: how the player is seen. off: a free camera so far from the player instead, looking at them. */
    private static void view(Minecraft mc, CameraType type, Vec3 off) {
        watching = true;
        mc.setScreen(null);
        mc.options.setCameraType(type == null ? CameraType.FIRST_PERSON : type);
        beside = off;
        if (off == null) mc.setCameraEntity(mc.player);
        else {
            eye = new ArmorStand(mc.level, 0, 0, 0);
            follow(mc);
            mc.setCameraEntity(eye);
        }
    }

    private static void follow(Minecraft mc) {
        if (beside != null || watching) tell(mc);
        if (beside == null || eye == null || mc.player == null) return;
        Vec3 at = mc.player.position(), from = at.add(beside);
        eye.setOldPosAndRot();
        eye.setPos(from.x, from.y - eye.getEyeHeight(), from.z);
        float[] turn = turn(from, at.add(0, -3, 0));
        eye.setYRot(turn[0]);
        eye.setYHeadRot(turn[0]);
        eye.yHeadRotO = turn[0];
        eye.setXRot(turn[1]);
    }

    private static float[] turn(Vec3 from, Vec3 to) {
        Vec3 d = to.subtract(from);
        return new float[]{(float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG), (float) (-Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG)};
    }

    private static void server(Minecraft mc, java.util.function.Consumer<ServerPlayer> run) {
        boolean gui = mc.options.hideGui;
        QaSun.server(mc, run);
        mc.options.hideGui = gui;
    }

    private static void go(ServerPlayer p, String point, Vec3 off, String look) {
        BlockPos at = WorldSystem.find(p.server, "firstmark:" + point), to = WorldSystem.find(p.server, "firstmark:" + look);
        stand(p, Vec3.atBottomCenterOf(at), off, Vec3.atCenterOf(to).add(0, 1, 0));
    }

    private static void stand(ServerPlayer p, Vec3 at, Vec3 off, Vec3 look) {
        Vec3 from = at.add(off);
        float[] turn = turn(from.add(0, p.getEyeHeight(), 0), look);
        p.getAbilities().flying = off.y > 0;
        p.onUpdateAbilities();
        p.teleportTo(p.server.overworld(), from.x, from.y, from.z, turn[0], turn[1]);
    }

    private static void use(ServerPlayer p, String id, BlockPos at) {
        Hooks.USES.get(id).use(p, p.serverLevel(), at, ItemStack.EMPTY);
    }

    /** The middle of the longest road is far enough from the city for the Turnpike. */
    private static FirstmarkExtra.Spot spot(ServerPlayer p) {
        List<Vec3> way = WorldSystem.roads(p.server, "firstmark").stream().max(java.util.Comparator.comparingInt(List::size)).orElseThrow();
        return FirstmarkExtra.near(way, way.get(way.size() / 2));
    }

    private static Vec3 middle(ServerPlayer p) {
        FirstmarkExtra.Spot s = spot(p);
        return s.way().get(s.i());
    }
}
