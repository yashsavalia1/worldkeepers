package dev.worldkeepers.client.ui;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.client.Scenes;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Sched;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.phys.Vec3;

import java.io.File;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;
import java.util.function.Consumer;

/** Scenes of the Workshop: the way in, home before and after, every isle, and everything one can ride. */
public final class QaWork {
    private static final String ALL_DONE = "forge=lit home_roof=on nearly=beaten isle_wet=done isle_cold=done isle_road=done isle_night=done isle_bone=done isle_tide=done isle_proof=done home_wins=ten";

    private static final Deque<String> TOUR = new ArrayDeque<>();
    private static String at;
    private static int since;

    private QaWork() {}

    /** Several scenes in this order in one game, because the later ones need what the earlier ones built. */
    private static void tour(String name, String scenes) {
        List<String> all = Arrays.stream(scenes.split(" ")).map(s -> "work_" + s).toList();
        Scenes.add(name, mc -> TOUR.addAll(all), 600 + all.stream().mapToInt(s -> Scenes.ALL.get(s).ticks()).sum() * 3 / 2);
    }

    private static void tick(Minecraft mc) {
        var s = mc.getSingleplayerServer();
        if (s == null || at == null && TOUR.isEmpty()) return;
        if (at != null) {
            if (s.getTickCount() - since < Scenes.ALL.get(at).ticks() || !mc.levelRenderer.hasRenderedAllSections()) return;
            System.out.println("WORK " + at + " close by: " + mc.level.getEntities(mc.player, mc.player.getBoundingBox().inflate(4)).stream().map(e -> e.getName().getString()).toList());
            Screenshot.grab(new File(System.getProperty("harness.out")), at + ".png", mc.getMainRenderTarget(), c -> {});
        }
        at = TOUR.poll();
        since = s.getTickCount();
        if (at != null) Scenes.ALL.get(at).setup().accept(mc);
    }

    private static void server(Minecraft mc, boolean gui, Consumer<ServerPlayer> run) {
        mc.options.hideGui = !gui;
        var s = mc.getSingleplayerServer();
        s.execute(() -> run.accept(s.getPlayerList().getPlayers().getFirst()));
    }

    private static void stand(ServerPlayer p, Vec3 at, Vec3 to) {
        Vec3 d = to.subtract(at);
        p.stopRiding();
        p.closeContainer();
        p.getAbilities().flying = true;
        p.onUpdateAbilities();
        p.teleportTo(Worldkeepers.level(p.server, "workshop"), at.x, at.y - 1.6, at.z, (float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG), (float) (-Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG));
    }

    /** Camera and target, both from the middle of a site. */
    private static void view(String name, String site, int ticks, double... v) {
        Scenes.add("work_" + name, mc -> server(mc, false, p -> {
            Vec3 c = Vec3.atBottomCenterOf(WorldSystem.site(p.server, "workshop:" + site).center());
            stand(p, c.add(v[0], v[1], v[2]), c.add(v[3], v[4], v[5]));
        }), ticks);
    }

    /** Uses a station from beside it. slot: the button to press in its menu, or -1. way: where to look, in degrees. */
    private static void use(String name, String point, String hook, int slot, float way, int ticks) {
        Scenes.add("work_" + name, mc -> server(mc, true, p -> {
            BlockPos at = WorldSystem.find(p.server, "workshop:" + point);
            Vec3 eye = Vec3.atBottomCenterOf(at).add(0, 1.7, 0);
            stand(p, eye, eye.add(Vec3.directionFromRotation(0, way).scale(5)));
            Sched.in(60, () -> {
                Hooks.USES.get("workshop:" + hook).use(p, p.serverLevel(), at, p.getMainHandItem());
                if (slot >= 0) Sched.in(5, () -> p.containerMenu.clicked(slot, 0, ClickType.PICKUP, p));
            });
        }), ticks);
    }

    public static void init() {
        Scenes.add("work_arrive", mc -> server(mc, true, p -> WorldSystem.warp(p, "workshop")), 300);
        view("home", "home", 260, 125, 62, 125, 0, 28, -10);
        view("lawn", "home", 200, 0, 14, 74, 0, 20, -20);
        Scenes.add("work_roof", mc -> server(mc, true, p -> {
            Vec3 c = Vec3.atBottomCenterOf(WorldSystem.site(p.server, "workshop:home").center());
            stand(p, c.add(48, 14, 22), c.add(10, 26, -24));
            Sched.in(40, () -> Hooks.signal(p, "workshop:forge_lit"));
        }), 330);
        Scenes.add("work_done", mc -> server(mc, false, p -> {
            Vec3 c = Vec3.atBottomCenterOf(WorldSystem.site(p.server, "workshop:home").center());
            stand(p, c.add(125, 62, 125), c.add(0, 28, -10));
            for (String f : ALL_DONE.split(" ")) Facts.set(p.server, "workshop:" + f.split("=")[0], f.split("=")[1]);
            Facts.set(p.server, "worldkeepers:act", "4");
            Facts.set(p.server, "false_heaven:resolution", "share");
            Facts.set(p.server, "empty_throne:resolution", "share");
        }), 900);
        view("west", "home", 200, -120, 50, 110, 0, 25, -10);
        view("lawn_done", "home", 200, 0, 14, 74, 0, 20, -20);
        view("jib", "home", 160, 0, 95, -40, 0, 60, 26);
        view("forge", "home", 160, -31, 5, -19, -31, 4, -40);
        view("hearth", "home", 160, 8, 4, -21, -6, 3, -40);
        view("post", "home", 160, -8, 8, 32, -20, 7, 6);
        view("bath", "home", 160, -30, 10, 10, -58, 5, -28);
        view("market", "home", 160, 26, 6, 38, 10, 3, 16);
        view("table", "home", 160, 6, 6, 80, 22, 3, 60);
        view("beacon", "home", 160, 15, 25, 100, 36, 18, 58);
        view("cannon", "home", 160, -20, 12, 80, -38, 7, 58);
        view("yard", "home", 160, 25, 7, 26, 50, 3, 4);
        for (String isle : "wet cold road night bone tide proof".split(" ")) view(isle, "isle_" + isle, 260, 60, 40, 70, 0, 18, 0);
        view("sheet", "sheet", 260, 60, 50, 70, 0, 2, 0);
        use("crane_menu", "crane_foot", "crane", -1, 0, 90);
        use("crane_ride", "crane_foot", "crane", 12, 0, 260);
        use("shot", "cannon", "cannon", -1, -122, 100);
        use("rocket", "rocket", "rocket", -1, 0, 100);
        use("round", "jib_end", "plane", -1, 0, 110);
        use("trade", "trade", "trade", -1, 0, 90);
        use("letters", "post", "post", -1, 0, 90);
        use("study", "research", "research", -1, 0, 90);
        use("room", "name_door", "room", -1, 0, 260);
        tour("work_tour_a", "arrive home lawn sheet roof done west lawn_done jib forge hearth post bath market table beacon cannon yard");
        tour("work_tour_b", "done wet cold road night bone tide proof crane_menu crane_ride shot rocket round trade letters study room");
        ClientTickEvents.END_CLIENT_TICK.register(QaWork::tick);
    }
}
