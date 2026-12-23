package dev.worldkeepers.client.gear;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import dev.worldkeepers.combat.Accessories;
import dev.worldkeepers.gear.Artifacts;
import dev.worldkeepers.gear.GearNet;
import dev.worldkeepers.gear.GearSystem;
import dev.worldkeepers.gear.ToolItem;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.*;

/** What the player sees of tools: which blocks will break, cracks on all of them, treasure through walls. */
public final class GearClient {
    private record Seen(Set<BlockPos> at, int color, long until, Object level) {}

    private static Seen seen;
    private static Set<BlockPos> plan = Set.of();
    private static BlockPos planFor;
    private static ItemStack planWith = ItemStack.EMPTY;
    private static int planTick, cracked;

    private GearClient() {}

    private static ResourceLocation flat(net.minecraft.world.item.Item item) {
        return BuiltInRegistries.ITEM.getKey(item).withPrefix("item/flat/");
    }

    public static BakedModel flat(ItemStack s, ItemDisplayContext context, BakedModel model) {
        if (!(s.getItem() instanceof ToolItem) || context != ItemDisplayContext.GUI && context != ItemDisplayContext.GROUND && context != ItemDisplayContext.FIXED) return model;
        BakedModel flat = Minecraft.getInstance().getModelManager().getModel(flat(s.getItem()));
        return flat == null ? model : flat;
    }

    public static void init() {
        ModelLoadingPlugin.register(ctx -> ctx.addModels(ToolItem.ALL.values().stream().map(GearClient::flat).toList()));
        BlockRenderLayerMap.INSTANCE.putBlock(GearSystem.BUD, RenderType.cutout());
        Artifacts.ownIds = () -> Minecraft.getInstance().player == null ? List.of() : Accessories.ids(Minecraft.getInstance().player);
        TrinketLook.init();
        GearScenes.init();
        ClientPlayNetworking.registerGlobalReceiver(GearNet.Glimpse.TYPE, (g, ctx) -> seen = new Seen(new HashSet<>(g.at()), g.color(), ctx.player().level().getGameTime() + g.ticks(), ctx.player().level()));
        ClientPlayNetworking.registerGlobalReceiver(GearNet.Careful.TYPE, (c, ctx) -> GearSystem.carefulHere = c.on());
        ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> {
            seen = null;
            plan = Set.of();
            planFor = null;
            GearSystem.carefulHere = false;
        });
        ClientTickEvents.END_CLIENT_TICK.register(GearClient::tick);
        WorldRenderEvents.BLOCK_OUTLINE.register((world, block) -> {
            if (plan.isEmpty() || !block.blockPos().equals(planFor)) return true;
            Set<BlockPos> all = new HashSet<>(plan);
            all.add(planFor);
            edges(world.matrixStack(), world.consumers().getBuffer(RenderType.lines()), all, new Vec3(block.cameraX(), block.cameraY(), block.cameraZ()), GearSystem.color(planWith));
            return false;
        });
        WorldRenderEvents.LAST.register(world -> {
            Minecraft mc = Minecraft.getInstance();
            if (seen == null || mc.level == null) return;
            // A warp keeps the client. Another world's clock can sit far behind, so the glow would last minutes at the old place.
            if (seen.level != mc.level) {
                seen = null;
                return;
            }
            long left = seen.until - mc.level.getGameTime();
            if (left <= 0) {
                seen = null;
                return;
            }
            glow(world.matrixStack(), world.camera().getPosition(), Math.min(1, left / 20f));
        });
    }

    private static void tick(Minecraft mc) {
        if (mc.player == null || mc.level == null) return;
        ItemStack s = mc.player.getMainHandItem();
        if (!(s.getItem() instanceof ToolItem) || !(mc.hitResult instanceof BlockHitResult hit) || mc.level.getBlockState(hit.getBlockPos()).isAir()) {
            crack(mc, -1);
            plan = Set.of();
            planFor = null;
            return;
        }
        // Whole trees and veins are not counted anew every tick.
        if (!hit.getBlockPos().equals(planFor) || s != planWith || ++planTick % 5 == 0) {
            crack(mc, -1);
            plan = new HashSet<>(GearSystem.preview(mc.player, s, hit.getBlockPos(), hit.getDirection()));
            planFor = hit.getBlockPos();
            planWith = s;
        }
        crack(mc, mc.gameMode != null && mc.gameMode.isDestroying() ? mc.gameMode.getDestroyStage() : -1);
    }

    private static void crack(Minecraft mc, int stage) {
        if (stage < 0 && cracked == 0) return;
        int i = 0;
        for (BlockPos p : plan) {
            if (i >= 60) break;
            mc.levelRenderer.destroyBlockProgress(-1000 - i++, p, stage);
        }
        cracked = stage < 0 ? 0 : i;
    }

    /** Only the outer edges of a heap of blocks. */
    private static void edges(PoseStack stack, VertexConsumer to, Set<BlockPos> all, Vec3 eye, int color) {
        PoseStack.Pose pose = stack.last();
        Set<Long> done = new HashSet<>();
        for (BlockPos b : all) for (Direction.Axis axis : Direction.Axis.values()) for (int i = 0; i < 4; i++) {
            Direction u = axis == Direction.Axis.X ? Direction.UP : Direction.EAST, v = axis == Direction.Axis.Z ? Direction.UP : Direction.SOUTH;
            int du = i & 1, dv = i >> 1;
            // The four cells around this edge. It shows if one or three are full, or two that only touch.
            BlockPos corner = b.relative(u, du).relative(v, dv);
            if (!done.add(corner.asLong() * 3 + axis.ordinal())) continue;
            boolean c = all.contains(corner), cu = all.contains(corner.relative(u, -1)), cv = all.contains(corner.relative(v, -1)), cc = all.contains(corner.relative(u, -1).relative(v, -1));
            int n = (c ? 1 : 0) + (cu ? 1 : 0) + (cv ? 1 : 0) + (cc ? 1 : 0);
            if (n == 0 || n == 4 || n == 2 && c != cc && cu != cv) continue;
            float x = (float) (corner.getX() - eye.x), y = (float) (corner.getY() - eye.y), z = (float) (corner.getZ() - eye.z);
            float ax = axis == Direction.Axis.X ? 1 : 0, ay = axis == Direction.Axis.Y ? 1 : 0, az = axis == Direction.Axis.Z ? 1 : 0;
            to.addVertex(pose, x, y, z).setColor(0xFF000000 | color).setNormal(pose, ax, ay, az);
            to.addVertex(pose, x + ax, y + ay, z + az).setColor(0xFF000000 | color).setNormal(pose, ax, ay, az);
        }
    }

    /** Small lit boxes, drawn over everything. */
    private static void glow(PoseStack stack, Vec3 eye, float strength) {
        BufferBuilder to = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        Matrix4f m = stack.last().pose();
        for (BlockPos b : seen.at) {
            double far = Math.sqrt(b.distToCenterSqr(eye));
            float r = (float) Math.clamp(.1 + far * .012, .1, .3), x = (float) (b.getX() + .5 - eye.x), y = (float) (b.getY() + .5 - eye.y), z = (float) (b.getZ() + .5 - eye.z);
            int c = (int) (strength * 120) << 24 | seen.color;
            for (Direction d : Direction.values()) {
                float nx = d.getStepX(), ny = d.getStepY(), nz = d.getStepZ();
                float ux = ny != 0 || nz != 0 ? 1 : 0, uy = ux == 0 ? 1 : 0, vx = ny * 0 - nz * uy, vy = nz * ux, vz = nx * uy - ny * ux;
                for (int[] k : new int[][]{{-1, -1}, {1, -1}, {1, 1}, {-1, 1}})
                    to.addVertex(m, x + r * (nx + ux * k[0] + vx * k[1]), y + r * (ny + uy * k[0] + vy * k[1]), z + r * (nz + vz * k[1])).setColor(c);
            }
        }
        MeshData mesh = to.build();
        if (mesh == null) return;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferUploader.drawWithShader(mesh);
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
    }
}
