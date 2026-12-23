package dev.worldkeepers.client.gear;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.emi.trinkets.api.SlotReference;
import dev.emi.trinkets.api.client.TrinketRenderer;
import dev.emi.trinkets.api.client.TrinketRendererRegistry;
import dev.worldkeepers.combat.Accessories;
import dev.worldkeepers.core.Content;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.util.*;

/** Rings, amulets and belts on the body, for everyone to see. Charms stay in the pocket. */
final class TrinketLook implements TrinketRenderer {
    private static final ResourceLocation WHITE = ResourceLocation.withDefaultNamespace("textures/misc/white.png");
    private static final Map<String, ModelPart.Cube> CUBES = new HashMap<>();
    private final String slot;
    private final int main, second;

    private TrinketLook(Accessories.Worn w) {
        slot = w.slot;
        List<String> c = Content.strings(w.json, "colors");
        main = c.isEmpty() ? 0xB08D4C : Content.color(c.getFirst(), 0xB08D4C);
        second = c.size() < 2 ? main : Content.color(c.get(1), main);
    }

    static void init() {
        Accessories.ALL.values().forEach(w -> {
            if (!w.slot.equals("charm")) TrinketRendererRegistry.registerRenderer(w, new TrinketLook(w));
        });
    }

    @Override
    public void render(ItemStack stack, SlotReference ref, EntityModel<? extends LivingEntity> model, PoseStack pose, MultiBufferSource buffers, int light, LivingEntity who, float swing, float amount, float partial, float age, float yaw, float pitch) {
        if (!(model instanceof HumanoidModel<?> body) || who.isInvisible()) return;
        pose.pushPose();
        switch (slot) {
            case "ring" -> {
                boolean left = ref.inventory().getSlotType().getGroup().equals("ring2") != (who.getMainArm() == net.minecraft.world.entity.HumanoidArm.LEFT);
                (left ? body.leftArm : body.rightArm).translateAndRotate(pose);
                int wide = who instanceof AbstractClientPlayer p && p.getSkin().model() == PlayerSkin.Model.SLIM ? 3 : 4;
                float x = left ? -1 : 1 - wide;
                box(pose, buffers, light, main, x - .18f, 8.3f, -2.18f, wide + .36f, .7f, 4.36f);
                box(pose, buffers, light, second, left ? x + wide : x - .6f, 8.05f, -.6f, .6f, 1.2f, 1.2f);
            }
            case "belt" -> {
                body.body.translateAndRotate(pose);
                float more = who.getItemBySlot(EquipmentSlot.CHEST).isEmpty() ? .35f : 1.15f;
                box(pose, buffers, light, main, -4 - more, 10, -2 - more, 8 + 2 * more, 1.6f, 4 + 2 * more);
                box(pose, buffers, light, second, -1.4f, 9.6f, -2.35f - more, 2.8f, 2.4f, .5f);
                box(pose, buffers, light, main, -.7f, 10.2f, -2.45f - more, 1.4f, 1.2f, .3f);
                // Two pouches, so that it is a belt from behind as well.
                for (float x : new float[]{-3.6f, 1.6f}) box(pose, buffers, light, second, x, 9.9f, 1.8f + more, 2, 2.2f, 1);
            }
            default -> {
                body.body.translateAndRotate(pose);
                float more = who.getItemBySlot(EquipmentSlot.CHEST).isEmpty() ? .25f : 1.1f;
                for (int side = -1; side <= 1; side += 2) {
                    pose.pushPose();
                    pose.translate(side * 1.6f / 16, 1.6f / 16, (-2 - more) / 16);
                    pose.mulPose(Axis.ZP.rotationDegrees(side * 40));
                    box(pose, buffers, light, 0xD8B04A, -.25f, -2.2f, -.15f, .5f, 4.4f, .3f);
                    pose.popPose();
                }
                box(pose, buffers, light, main, -1, 3, -2.5f - more, 2, 2, .7f);
                box(pose, buffers, light, second, -.5f, 3.5f, -2.8f - more, 1, 1, .4f);
            }
        }
        pose.popPose();
    }

    private static void box(PoseStack pose, MultiBufferSource buffers, int light, int color, float x, float y, float z, float w, float h, float d) {
        CUBES.computeIfAbsent(x + "," + y + "," + z + "," + w + "," + h + "," + d, k -> new ModelPart.Cube(0, 0, x, y, z, w, h, d, 0, 0, 0, false, 64, 64, EnumSet.allOf(Direction.class)))
                .compile(pose.last(), buffers.getBuffer(RenderType.entitySolid(WHITE)), light, OverlayTexture.NO_OVERLAY, 0xFF000000 | color);
    }
}
