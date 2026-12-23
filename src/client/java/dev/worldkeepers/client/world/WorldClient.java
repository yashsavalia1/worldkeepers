package dev.worldkeepers.client.world;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.client.Scenes;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.core.Sched;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.DimensionRenderingRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class WorldClient {
    private WorldClient() {}

    public static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(Sky::tick);
        Skyline.init();
        SunGlow.init();
        BlockEntityRenderers.register(WorldSystem.GATE_ENTRY, ctx -> new GateRenderer());
        Sky.Effects effects = new Sky.Effects();
        for (String ns : Content.namespaces()) {
            boolean own = !ns.equals("firstmark") && Content.obj(Content.world(ns), "gen").size() > 0;
            if (own) {
                DimensionRenderingRegistry.registerDimensionEffects(ResourceLocation.fromNamespaceAndPath(ns, "world"), effects);
                DimensionRenderingRegistry.registerSkyRenderer(Worldkeepers.dimension(ns), Sky::render);
            }
            if (Content.world(ns).size() > 0) Scenes.add("world_" + ns, mc -> server(mc, p -> {
                ServerLevel level = Worldkeepers.level(p.server, ns);
                BlockPos c = WorldSystem.sites(p.server, ns).stream().findFirst().map(WorldSystem.Site::center).orElse(BlockPos.ZERO.atY(70));
                watch(p, level, new Vec3(c.getX() + 95, c.getY() + 38, c.getZ() + 95), new Vec3(c.getX(), c.getY() + 12, c.getZ()));
            }), 200);
            if (own) Scenes.add("warp_" + ns, mc -> server(mc, p -> WorldSystem.warp(p, ns)), 260);
            Content.objects(Content.file(ns), "changes").stream().filter(c -> Content.objects(c, "ops").stream().anyMatch(o -> o.has("site"))).findFirst().ifPresent(c -> Scenes.add("change_" + ns, mc -> server(mc, p -> {
                look(p, Content.str(Content.objects(c, "ops").stream().filter(o -> o.has("site")).findFirst().get(), "site", ""), false);
                Sched.in(60, () -> Content.obj(c, "when").entrySet().forEach(e -> Facts.set(p.server, e.getKey(), (e.getValue().isJsonArray() ? e.getValue().getAsJsonArray().get(0) : e.getValue()).getAsString())));
            }), 360));
            Content.objects(Content.file(ns), "sites").forEach(s -> {
                String id = Content.str(s, "id", ""), name = "site_" + ns + "_" + id.substring(id.indexOf(':') + 1);
                Scenes.add(name, mc -> server(mc, p -> look(p, id, false)), 200);
                Scenes.add(name + "_eye", mc -> server(mc, p -> look(p, id, true)), 200);
            });
        }
    }

    private static void server(Minecraft mc, java.util.function.Consumer<ServerPlayer> run) {
        var server = mc.getSingleplayerServer();
        server.execute(() -> run.accept(server.getPlayerList().getPlayers().getFirst()));
    }

    private static void look(ServerPlayer p, String id, boolean eye) {
        WorldSystem.Site s = WorldSystem.site(p.server, id);
        if (s == null) return;
        Direction front = s.rotation().rotate(Direction.SOUTH);
        double wide = Math.max(s.box().getXSpan(), s.box().getZSpan()) / 2., tall = s.box().maxY() - s.center().getY();
        Vec3 c = Vec3.atCenterOf(s.center()), out = Vec3.atLowerCornerOf(front.getNormal());
        Vec3 from = eye ? c.add(out.scale(wide + 14)).add(0, 1.2, 0) : c.add(out.scale(wide * 1.5 + 14)).add(out.yRot(1.57f).scale(wide * .7)).add(0, tall * .8 + 12, 0);
        watch(p, Worldkeepers.level(p.server, s.ns()), from, c.add(0, eye ? Math.min(tall * .5, 12) : tall * .35, 0));
    }

    private static void watch(ServerPlayer p, ServerLevel level, Vec3 from, Vec3 to) {
        Vec3 d = to.subtract(from);
        p.getAbilities().flying = true;
        p.onUpdateAbilities();
        p.teleportTo(level, from.x, from.y, from.z, (float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG), (float) (-Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG));
    }
}
