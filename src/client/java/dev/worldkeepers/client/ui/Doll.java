package dev.worldkeepers.client.ui;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.worldkeepers.core.Content;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Draws a creature or a person straight from its content entry. Works without a world, so the gallery on the title screen can use it. */
public final class Doll {
    private record Size(float low, float high, float wide) {}

    private static final Map<String, Size> SIZES = new HashMap<>();

    private Doll() {}

    public static JsonObject json(String id) {
        JsonObject o = Content.get("mobs", id);
        return o == null || Content.list(o, "body").isEmpty() ? Content.get("npcs", id) == null ? o : Content.get("npcs", id) : o;
    }

    public static String name(String id) {
        JsonObject o = json(id);
        return o == null ? id.substring(id.indexOf(':') + 1).replace('_', ' ') : Content.str(o, "name", id);
    }

    /** Fits the whole body into the rectangle. yaw 0 looks at you. shadow draws only the outline of somebody not met yet. */
    public static boolean draw(GuiGraphics g, String id, int x, int y, int w, int h, float yaw, boolean shadow) {
        JsonObject json = json(id);
        if (json == null) return false;
        List<JsonObject> body = Content.objects(json, "body");
        ResourceLocation texture = ResourceLocation.parse(id).withPath(p -> "textures/entity/" + p + ".png");
        if (body.isEmpty() || Minecraft.getInstance().getResourceManager().getResource(texture).isEmpty()) return false;
        JsonArray tex = Content.list(json, "tex");
        float tw = tex.size() > 1 ? tex.get(0).getAsFloat() : 64, th = tex.size() > 1 ? tex.get(1).getAsFloat() : 64;
        Map<String, JsonObject> parts = new HashMap<>();
        body.forEach(p -> parts.put(Content.str(p, "name", ""), p));
        Size size = SIZES.computeIfAbsent(id, k -> measure(body));
        float scale = Math.min((w - 4) / size.wide, (h - 4) / Math.max(1, size.high - size.low));
        g.flush();
        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(x + w / 2f, y + h - 2 + size.low * scale, 160);
        pose.scale(scale, -scale, -scale);
        pose.mulPose(Axis.XP.rotationDegrees(-8));
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        Lighting.setupForEntityInInventory();
        VertexConsumer out = g.bufferSource().getBuffer(RenderType.entityCutoutNoCull(texture));
        int color = shadow ? 0xFF1C2836 : 0xFFFFFFFF;
        for (JsonObject part : body) {
            pose.pushPose();
            place(pose, part, parts, 0);
            for (JsonObject box : Content.objects(part, "boxes")) box(pose, out, box, tw, th, color);
            pose.popPose();
        }
        g.flush();
        Lighting.setupFor3DItems();
        pose.popPose();
        return true;
    }

    /** An item, large and turning, lit from the front. dark: only its outline. */
    public static void item(GuiGraphics g, ItemStack stack, float cx, float cy, float size, float yaw, boolean dark) {
        Minecraft mc = Minecraft.getInstance();
        BakedModel model = mc.getItemRenderer().getModel(stack, null, null, 0);
        g.flush();
        if (dark) RenderSystem.setShaderColor(.24f, .3f, .37f, 1);
        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(cx, cy, 150);
        pose.scale(size, -size, size);
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        if (model.usesBlockLight()) Lighting.setupFor3DItems();
        else Lighting.setupForFlatItems();
        mc.getItemRenderer().render(stack, ItemDisplayContext.GUI, false, pose, g.bufferSource(), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, model);
        g.flush();
        pose.popPose();
        Lighting.setupFor3DItems();
        RenderSystem.setShaderColor(1, 1, 1, 1);
    }

    private static float[] three(JsonObject o, String key) {
        JsonArray a = Content.list(o, key);
        return a.size() < 3 ? new float[3] : new float[]{a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat()};
    }

    /** Joints are written in model space, so a child stands relative to its parent's joint. */
    private static void place(PoseStack pose, JsonObject part, Map<String, JsonObject> parts, int depth) {
        float[] at = three(part, "at"), rot = three(part, "rot");
        JsonObject parent = parts.get(Content.str(part, "parent", ""));
        if (parent != null && parent != part && depth < 12) {
            place(pose, parent, parts, depth + 1);
            float[] p = three(parent, "at");
            pose.translate(at[0] - p[0], at[1] - p[1], at[2] - p[2]);
        } else pose.translate(at[0], at[1], at[2]);
        if (rot[0] != 0 || rot[1] != 0 || rot[2] != 0) {
            float r = (float) Math.PI / 180;
            pose.mulPose(new Quaternionf().rotationZYX(rot[2] * r, rot[1] * r, rot[0] * r));
        }
    }

    private static Size measure(List<JsonObject> body) {
        float low = 0, high = 1, wide = 8;
        for (JsonObject part : body) {
            float[] at = three(part, "at");
            for (JsonObject box : Content.objects(part, "boxes")) {
                float[] o = three(box, "o"), s = three(box, "s");
                low = Math.min(low, at[1] + o[1]);
                high = Math.max(high, at[1] + o[1] + s[1]);
                wide = Math.max(wide, 2 * Math.max(Math.abs(at[0] + o[0]), Math.abs(at[0] + o[0] + s[0])));
                wide = Math.max(wide, 1.5f * Math.max(Math.abs(at[2] + o[2]), Math.abs(at[2] + o[2] + s[2])));
            }
        }
        return new Size(low, high + 1, wide + 1);
    }

    private static void box(PoseStack pose, VertexConsumer out, JsonObject box, float tw, float th, int color) {
        float[] o = three(box, "o"), s = three(box, "s");
        JsonArray uv = Content.list(box, "uv");
        if (uv.size() < 2) return;
        float u = uv.get(0).getAsFloat(), v = uv.get(1).getAsFloat(), w = s[0], h = s[1], d = s[2];
        float x0 = o[0], y0 = o[1], z0 = o[2], x1 = x0 + w, y1 = y0 + h, z1 = z0 + d;
        PoseStack.Pose p = pose.last();
        // Corner order: top left, bottom left, bottom right, top right, seen from outside. u and v follow Minecraft's box layout.
        face(p, out, color, tw, th, 0, 0, -1, u + d, v + d, u + d + w, v + d + h, x0, y1, z0, x0, y0, z0, x1, y0, z0, x1, y1, z0);
        face(p, out, color, tw, th, 0, 0, 1, u + 2 * d + w, v + d, u + 2 * d + 2 * w, v + d + h, x1, y1, z1, x1, y0, z1, x0, y0, z1, x0, y1, z1);
        face(p, out, color, tw, th, -1, 0, 0, u, v + d, u + d, v + d + h, x0, y1, z1, x0, y0, z1, x0, y0, z0, x0, y1, z0);
        face(p, out, color, tw, th, 1, 0, 0, u + d + w, v + d, u + 2 * d + w, v + d + h, x1, y1, z0, x1, y0, z0, x1, y0, z1, x1, y1, z1);
        face(p, out, color, tw, th, 0, 1, 0, u + d, v, u + d + w, v + d, x0, y1, z1, x0, y1, z0, x1, y1, z0, x1, y1, z1);
        face(p, out, color, tw, th, 0, -1, 0, u + d + w, v + d, u + d + 2 * w, v, x0, y0, z0, x0, y0, z1, x1, y0, z1, x1, y0, z0);
    }

    private static void face(PoseStack.Pose p, VertexConsumer out, int color, float tw, float th, int nx, int ny, int nz, float u0, float v0, float u1, float v1, float... c) {
        for (int i = 0; i < 4; i++) {
            float u = i < 2 ? u0 : u1, v = i == 0 || i == 3 ? v0 : v1;
            out.addVertex(p.pose(), c[i * 3], c[i * 3 + 1], c[i * 3 + 2]).setColor(color).setUv(u / tw, v / th).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(p, nx, ny, nz);
        }
    }
}
