package dev.worldkeepers.client.travel;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.client.Paper;
import dev.worldkeepers.client.ui.MapScreen;
import dev.worldkeepers.client.ui.MapStore;
import dev.worldkeepers.client.ui.UiClient;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.portal.Portals;
import dev.worldkeepers.travel.TravelNet;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/** What the client knows of the lamps, and the light over what one navigates to. */
public final class TravelClient {
    /** {key, ns, n, by, x, y, z, big, lit, home}, lit and dark, of the worlds this player has been in. */
    public static List<CompoundTag> lamps = List.of();

    /** A portal that burns, as the facts tell it. */
    public record Portal(String ns, String name, int x, int y, int z) {}

    private record Beam(String name, int x, int y, int z, int color) {}

    private TravelClient() {}

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(TravelNet.News.TYPE, (p, ctx) -> {
            switch (p.what()) {
                case "lamps" -> {
                    lamps = p.tag().getList("all", Tag.TAG_COMPOUND).stream().map(t -> (CompoundTag) t).toList();
                    MapStore.renew();
                }
                case "open" -> ctx.client().setScreen(new MapScreen(p.tag().getString("from"), p.tag().getBoolean("big")));
                case "name" -> ctx.client().setScreen(new NameScreen(p.tag().getString("key"), p.tag().getString("n")));
                default -> {}
            }
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> mc.execute(() -> lamps = List.of()));
        WorldRenderEvents.LAST.register(TravelClient::render);
        TravelScenes.init();
    }

    public static void ask(String what, CompoundTag tag) {
        ClientPlayNetworking.send(new TravelNet.Ask(what, tag));
    }

    /** Navigate there, and to nothing else. The same one again, or null, ends it. */
    public static void goal(MapStore.Goal to) {
        CompoundTag t = new CompoundTag();
        if (to != null) {
            t.putString("key", to.key());
            t.putString("n", to.name());
            t.putString("ns", to.ns());
            t.putInt("x", to.x());
            t.putInt("y", to.y());
            t.putInt("z", to.z());
        }
        ask("goal", t);
    }

    /** Facts "<world>:portal_<frame>" = "x y z". */
    public static List<Portal> portals() {
        List<Portal> out = new ArrayList<>();
        Facts.client.forEach((k, v) -> {
            String[] at = v.split(" ");
            if (k.contains(":portal_") && at.length == 3 && v.matches("-?\\d{1,8} -?\\d{1,8} -?\\d{1,8}")) out.add(new Portal(k.substring(0, k.indexOf(':')), Portals.FRAMES.stream().filter(f -> k.endsWith(":portal_" + f.id())).map(Portals.Frame::name).findFirst().orElse("Portal"), Integer.parseInt(at[0]), Integer.parseInt(at[1]), Integer.parseInt(at[2])));
        });
        return out;
    }

    // ------------------------------------------------------------ the beams

    /** Where a world lies twice, the spot in the half where the player is. */
    private static double side(Minecraft mc, String ns, double x) {
        int off = WorldSystem.mirror(ns);
        return off == 0 || mc.player.getX() > off / 2. == x > off / 2. ? x : x > off / 2. ? x - off : x + off;
    }

    private static void render(WorldRenderContext ctx) {
        Minecraft mc = Minecraft.getInstance();
        PoseStack pose = ctx.matrixStack();
        if (pose == null || mc.player == null || mc.level == null || mc.options.hideGui || UiClient.view() || mc.screen instanceof PauseScreen) return;
        String ns = Worldkeepers.ns(mc.level);
        List<Beam> all = new ArrayList<>();
        CompoundTag d = Keeper.local.getCompound("travel").getCompound("death");
        if (d.getString("ns").equals(ns) && !ns.isEmpty()) all.add(new Beam("You died here", d.getInt("x"), d.getInt("y"), d.getInt("z"), 0xE84A4A));
        // One light: over what the player navigates to. Without that it stands at the quest, see ui/Next.
        MapStore.Goal aim = MapStore.aim;
        if (aim != null && aim.ns().equals(ns)) all.add(new Beam(aim.name(), aim.x(), aim.y(), aim.z(), aim.rgb()));
        if (all.isEmpty()) return;
        Vec3 eye = ctx.camera().getPosition();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        // Words that would lie on each other go up: angle, half the width in degrees, step.
        List<double[]> written = new ArrayList<>();
        for (Beam b : all) {
            Vec3 to = new Vec3(side(mc, ns, b.x) + .5, b.y, b.z + .5).subtract(eye);
            double angle = Math.toDegrees(Math.atan2(to.z, to.x)), half = Math.max(30, mc.font.width(b.name)) * .125 + .5;
            int up = 0;
            while (true) {
                int now = up;
                if (written.stream().noneMatch(o -> o[2] == now && Math.abs(net.minecraft.util.Mth.wrapDegrees(o[0] - angle)) < o[1] + half)) break;
                up++;
            }
            written.add(new double[]{angle, half, up});
            beam(mc, ctx, pose, buffers, b, to, up);
        }
        buffers.endBatch();
    }

    private static void beam(Minecraft mc, WorldRenderContext ctx, PoseStack pose, MultiBufferSource.BufferSource buffers, Beam b, Vec3 to, int up) {
        double real = Math.max(.01, to.horizontalDistance()), far = Math.min(real, mc.options.getEffectiveRenderDistance() * 16 * .85), k = far / real;
        float a = (float) Math.clamp((real - 2) / 8, 0, 1) * .8f;
        if (a > .02f) {
            pose.pushPose();
            pose.translate(to.x * k, to.y, to.z * k);
            Matrix4f m = pose.last().pose();
            float sx = (float) (-to.z / real), sz = (float) (to.x / real), wide = (float) Math.max(.2, far * .005);
            VertexConsumer v = buffers.getBuffer(RenderType.debugQuads());
            for (int i = 0; i < 2; i++) {
                float w = wide * (i == 0 ? 2.4f : .8f), c = a * (i == 0 ? .3f : .9f);
                int rgb = i == 0 ? b.color : lighter(b.color);
                pose.translate(-to.x / real * .05 * i, 0, -to.z / real * .05 * i);
                strip(v, m, sx * w, sz * w, -40, 60, rgb, c, c);
                strip(v, m, sx * w, sz * w, 60, 170, rgb, c, 0);
            }
            buffers.endBatch(RenderType.debugQuads());
            pose.popPose();
        }
        // Name and distance stand at eye height, always the same size.
        double near = Math.min(real, 24), q = near / real;
        float size = (float) Math.max(.012, near * .0042);
        pose.pushPose();
        pose.translate(to.x * q, Math.clamp(to.y * q + 1.8, -near * .35, near * .35) + near * .04, to.z * q);
        pose.mulPose(ctx.camera().rotation());
        pose.scale(size, -size, size);
        Font font = mc.font;
        String[] lines = {b.name, Math.round(real) + " m"};
        // First the dark strip, then the words, or the strip lies over them.
        for (int pass = 0; pass < 2; pass++) for (int i = 0; i < 2; i++) {
            int color = pass == 0 ? 0x10FFFFFF : i == 1 ? 0xFFE8E4DA : 0xFF000000 | lighter(b.color);
            font.drawInBatch(lines[i], -font.width(lines[i]) / 2f, i * 10 - 9 - up * 22, color, false, pose.last().pose(), buffers, Font.DisplayMode.SEE_THROUGH, pass == 0 ? 0x90101014 : 0, LightTexture.FULL_BRIGHT);
            if (i == 1) buffers.endBatch();
        }
        pose.popPose();
    }

    private static int lighter(int rgb) {
        return net.minecraft.util.FastColor.ARGB32.lerp(.6f, 0xFF000000 | rgb, -1) & 0xFFFFFF;
    }

    private static void strip(VertexConsumer v, Matrix4f m, float x, float z, float y0, float y1, int rgb, float a0, float a1) {
        int low = (int) (a0 * 255) << 24 | rgb, high = (int) (a1 * 255) << 24 | rgb;
        v.addVertex(m, -x, y0, -z).setColor(low);
        v.addVertex(m, x, y0, z).setColor(low);
        v.addVertex(m, x, y1, z).setColor(high);
        v.addVertex(m, -x, y1, -z).setColor(high);
    }

    // ------------------------------------------------------------ the Home Lamp gets a name

    static final class NameScreen extends Screen {
        private final String key, old;
        private EditBox box;

        NameScreen(String key, String old) {
            super(Component.literal("Home Lamp"));
            this.key = key;
            this.old = old;
        }

        @Override
        protected void init() {
            box = addRenderableWidget(Paper.field(width / 2 - 90, height / 2 - 4, 180, 17, "Name"));
            box.setMaxLength(24);
            box.setValue(old);
            setInitialFocus(box);
            addRenderableWidget(Paper.button("Done", width / 2 - 30, height / 2 + 20, 60, 17, this::done));
        }

        private void done() {
            CompoundTag t = new CompoundTag();
            t.putString("key", key);
            t.putString("n", box.getValue());
            ask("name", t);
            onClose();
        }

        @Override
        public boolean keyPressed(int code, int scan, int modifiers) {
            if (code == GLFW.GLFW_KEY_ENTER || code == GLFW.GLFW_KEY_KP_ENTER) {
                done();
                return true;
            }
            return super.keyPressed(code, scan, modifiers);
        }

        @Override
        public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
            Paper.dim(g);
            Paper.panel(g, width / 2 - 110, height / 2 - 34, 220, 80);
            Paper.centered(g, "What is this place called?", width / 2 - 100, height / 2 - 22, 200, Paper.INK);
        }

        @Override
        public boolean isPauseScreen() {
            return false;
        }
    }
}
