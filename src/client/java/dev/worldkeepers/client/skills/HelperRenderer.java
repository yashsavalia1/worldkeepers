package dev.worldkeepers.client.skills;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.worldkeepers.client.mob.MobClient;
import dev.worldkeepers.skills.Helper;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

import java.util.Map;

/** Folded from paper and drawn with a blue pencil. The bodies are in content/worldkeepers_helpers.py. */
final class HelperRenderer extends EntityRenderer<Helper> {
    private static final Map<String, String> BODIES = Map.of("creature", "worldkeepers:call_creature", "small", "worldkeepers:call_small", "bird", "worldkeepers:call_bird", "echo", "worldkeepers:call_echo",
        "sleeper", "worldkeepers:call_sleeper", "shoot", "worldkeepers:call_shoot", "heal", "worldkeepers:call_heal", "draw", "worldkeepers:call_draw");

    HelperRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = .35f;
    }

    @Override
    public ResourceLocation getTextureLocation(Helper e) {
        return ResourceLocation.withDefaultNamespace("textures/misc/white.png");
    }

    @Override
    public void render(Helper e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(e, yaw, partial, pose, buffers, light);
        boolean echo = e.kind().equals("echo"), legs = e.totem() && e.walks();
        pose.pushPose();
        // Its legs hang below the foot of the totem.
        if (legs) pose.translate(0, .25f * e.getScale(), 0);
        MobClient.friend(BODIES.getOrDefault(e.kind(), "worldkeepers:call_creature"), e, e.swung() + partial, 1, legs, e.getScale(), echo ? 0xA0FFFFFF : -1, partial, pose, buffers, light);
        pose.popPose();
    }
}
