package dev.worldkeepers.client.gear;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import dev.worldkeepers.combat.Accessories;
import dev.worldkeepers.combat.Tips;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.gear.Artifacts;
import dev.worldkeepers.gear.GearNet;
import dev.worldkeepers.gear.GearSystem;
import dev.worldkeepers.gear.ToolSteps;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.*;
import java.util.function.Predicate;

/** What the player sees of tools: which blocks will break, ores and chests through the ground, light in the dark, where one will land. */
public final class GearClient {
    private static final int ORE = 0x8EF0E4, CHEST = 0xFFC24A, RING = 0xDFE3EE, LINE = 0xF2B45A;
    /** Powers in the tooltip before one has to hold Shift. */
    private static final int SHOWN = 6;
    /** Whoever one of these says yes to carries a light that everybody sees. Only the picture changes, nothing stands in the world. */
    public static final List<Predicate<Player>> LIT = new ArrayList<>(List.of(p -> ToolSteps.has(p.getMainHandItem(), "buried_sun", 3) || ToolSteps.has(p.getOffhandItem(), "buried_sun", 3)));
    /** Pictures of upgraded tools: "museum pickaxe" to the id of its model. */
    private static final Map<String, ResourceLocation> LOOKS = new HashMap<>();

    private static Set<BlockPos> plan = Set.of(), ores = Set.of(), chests = Set.of(), lights = new HashSet<>();
    private static BlockPos planFor;
    private static ItemStack planWith = ItemStack.EMPTY;
    private static ClientLevel lit;
    private static Vec3 landing;
    private static int planTick, cracked, flying;

    private GearClient() {}

    /** From the mixin on ItemRenderer: a solid thing in the hand, a picture in the bag, on the ground and in a frame. */
    public static BakedModel look(ItemStack s, ItemDisplayContext context, BakedModel model) {
        ToolSteps.Kind kind = ToolSteps.Kind.of(s);
        ResourceLocation id = kind == null ? null : LOOKS.get(ToolSteps.newest(s) + " " + kind.word().toLowerCase(Locale.ROOT));
        if (id == null) return model;
        boolean flat = context == ItemDisplayContext.GUI || context == ItemDisplayContext.GROUND || context == ItemDisplayContext.FIXED;
        BakedModel own = Minecraft.getInstance().getModelManager().getModel(id.withPrefix(flat ? "item/flat/" : "item/"));
        return own == null ? model : own;
    }

    public static void init() {
        Content.each("gear", (ns, g) -> {
            if (Content.str(g, "kind", "").equals("look")) for (JsonObject t : Content.objects(g, "tools")) LOOKS.put(Content.str(g, "world", "") + " " + Content.str(t, "type", ""), ResourceLocation.parse(Content.str(t, "item", "")));
        });
        ModelLoadingPlugin.register(ctx -> LOOKS.values().forEach(id -> ctx.addModels(id.withPrefix("item/"), id.withPrefix("item/flat/"))));
        Artifacts.ownIds = () -> Minecraft.getInstance().player == null ? List.of() : Accessories.ids(Minecraft.getInstance().player);
        TrinketLook.init();
        GearScenes.init();
        ClientPlayNetworking.registerGlobalReceiver(GearNet.Careful.TYPE, (c, ctx) -> GearSystem.carefulHere = c.on());
        ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> {
            plan = ores = chests = Set.of();
            planFor = null;
            landing = null;
            GearSystem.carefulHere = false;
        });
        ItemTooltipCallback.EVENT.register((s, ctx, flag, lines) -> {
            List<Component> own = new ArrayList<>();
            List<String> words = ToolSteps.words(s);
            // A tool from the last worlds can do more than fits on the screen: the newest ones, and all of them, a line each, with Shift.
            boolean all = net.minecraft.client.gui.screens.Screen.hasShiftDown() || words.size() <= SHOWN;
            for (String w : all ? words : words.subList(words.size() - SHOWN, words.size())) {
                if (words.size() > SHOWN && w.length() < 90) own.add(Component.literal(w).withColor(0xFFE08A));
                else Tips.wrap(own, w, 0xFFE08A);
            }
            if (!all) own.add(Component.literal("Hold Shift to see all " + words.size() + ".").withColor(0x8FA9C4));
            Tips.wrap(own, ToolSteps.gives(s), 0xFFE08A);
            if (!ToolSteps.next(s).isEmpty()) own.add(Component.literal("Next, at a forge: " + ToolSteps.next(s)).withColor(0x8FA9C4));
            lines.addAll(Math.min(1, lines.size()), own);
        });
        ClientTickEvents.END_CLIENT_TICK.register(GearClient::tick);
        WorldRenderEvents.BLOCK_OUTLINE.register((world, block) -> {
            if (plan.isEmpty() || !block.blockPos().equals(planFor)) return true;
            Set<BlockPos> all = new HashSet<>(plan);
            all.add(planFor);
            edges(world.matrixStack(), world.consumers().getBuffer(RenderType.lines()), all, new Vec3(block.cameraX(), block.cameraY(), block.cameraZ()), LINE);
            return false;
        });
        WorldRenderEvents.LAST.register(world -> {
            if (ores.isEmpty() && chests.isEmpty() && landing == null) return;
            BufferBuilder to = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            Matrix4f m = world.matrixStack().last().pose();
            Vec3 eye = world.camera().getPosition();
            for (BlockPos b : ores) box(to, m, b, eye, ORE);
            for (BlockPos b : chests) box(to, m, b, eye, CHEST);
            if (landing != null) ring(to, m, landing.subtract(eye));
            draw(to);
        });
    }

    private static void tick(Minecraft mc) {
        light(mc);
        if (mc.player == null || mc.level == null) return;
        ItemStack s = mc.player.getMainHandItem();
        if (mc.player.tickCount % 10 == 0) search(mc.level, mc.player, s);
        flying = mc.player.onGround() ? 0 : flying + 1;
        // Not on every little hop.
        landing = flying > 7 && (ToolSteps.has(s, "borrowed_moon", 2) || ToolSteps.has(mc.player.getOffhandItem(), "borrowed_moon", 2)) ? land(mc.level, mc.player) : null;
        if (ToolSteps.Kind.of(s) == null || !(mc.hitResult instanceof BlockHitResult hit) || mc.level.getBlockState(hit.getBlockPos()).isAir()) {
            crack(mc, -1);
            plan = Set.of();
            planFor = null;
            return;
        }
        // Whole veins are not counted anew every tick.
        if (!hit.getBlockPos().equals(planFor) || s != planWith || ++planTick % 5 == 0) {
            crack(mc, -1);
            plan = new HashSet<>(GearSystem.preview(mc.player, s, hit.getBlockPos(), hit.getDirection()));
            planFor = hit.getBlockPos();
            planWith = s;
        }
        crack(mc, mc.gameMode != null && mc.gameMode.isDestroying() ? mc.gameMode.getDestroyStage() : -1);
    }

    /** Ores within ten blocks, and chests within sixteen that have solid ground on top. */
    private static void search(ClientLevel level, LocalPlayer p, ItemStack s) {
        Set<BlockPos> found = new HashSet<>(), buried = new HashSet<>();
        if (ToolSteps.has(s, "firstmark", 3)) for (BlockPos b : BlockPos.withinManhattan(p.blockPosition().above(), 10, 10, 10)) if (GearSystem.ore(level.getBlockState(b))) found.add(b.immutable());
        if (ToolSteps.has(s, "bone_orchard", 3)) for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++)
            for (BlockPos b : level.getChunk(p.chunkPosition().x + x, p.chunkPosition().z + z).getBlockEntities().keySet())
                if (b.closerThan(p.blockPosition(), 16) && GearSystem.chest(level.getBlockState(b)) && level.getBlockState(b.above()).isSolidRender(level, b.above())) buried.add(b);
        ores = found;
        chests = buried;
    }

    /** Where the fall ends if nothing changes any more, or null. */
    private static Vec3 land(ClientLevel level, LocalPlayer p) {
        if (p.getAbilities().flying || p.isInWater() || p.isPassenger() || p.isFallFlying() || p.onClimbable()) return null;
        Vec3 at = p.position(), v = p.getDeltaMovement();
        double g = p.getAttributeValue(Attributes.GRAVITY), drag = p.input.getMoveVector().lengthSquared() > 0 ? 1 : .91;
        for (int i = 0; i < 300; i++) {
            BlockHitResult hit = level.clip(new ClipContext(at, at.add(v), ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, p));
            if (hit.getType() == HitResult.Type.MISS) at = at.add(v);
            else if (hit.getDirection() == Direction.UP) return hit.getLocation();
            else {
                at = hit.getLocation().add(Vec3.atLowerCornerOf(hit.getDirection().getNormal()).scale(.05));
                v = hit.getDirection() == Direction.DOWN ? new Vec3(v.x, 0, v.z) : new Vec3(0, v.y, 0);
            }
            v = new Vec3(v.x * drag, (v.y - g) * .98, v.z * drag);
        }
        return null;
    }

    /** A light block that only this client knows of, where the head of everybody with a light is. */
    private static void light(Minecraft mc) {
        if (mc.level != lit) {
            lights.clear();
            lit = mc.level;
        }
        if (mc.level == null) return;
        Set<BlockPos> want = new HashSet<>();
        for (Player p : mc.level.players()) {
            if (p.isSpectator() || LIT.stream().noneMatch(l -> l.test(p))) continue;
            BlockPos at = BlockPos.containing(p.getEyePosition());
            if (lights.contains(at) || mc.level.getBlockState(at).isAir()) want.add(at);
        }
        for (BlockPos b : lights) if (!want.contains(b) && mc.level.getBlockState(b).is(Blocks.LIGHT)) mc.level.setBlock(b, Blocks.AIR.defaultBlockState(), 18);
        for (BlockPos b : want) if (mc.level.getBlockState(b).isAir()) mc.level.setBlock(b, Blocks.LIGHT.defaultBlockState().setValue(net.minecraft.world.level.block.LightBlock.LEVEL, 14), 18);
        lights = want;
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

    /** A small lit box in the middle of a block, larger from far away. */
    private static void box(BufferBuilder to, Matrix4f m, BlockPos b, Vec3 eye, int color) {
        float r = (float) Math.clamp(.1 + Math.sqrt(b.distToCenterSqr(eye)) * .012, .1, .3), x = (float) (b.getX() + .5 - eye.x), y = (float) (b.getY() + .5 - eye.y), z = (float) (b.getZ() + .5 - eye.z);
        for (Direction d : Direction.values()) {
            float nx = d.getStepX(), ny = d.getStepY(), nz = d.getStepZ();
            float ux = ny != 0 || nz != 0 ? 1 : 0, uy = ux == 0 ? 1 : 0, vx = -nz * uy, vy = nz * ux, vz = nx * uy - ny * ux;
            for (int[] k : new int[][]{{-1, -1}, {1, -1}, {1, 1}, {-1, 1}})
                to.addVertex(m, x + r * (nx + ux * k[0] + vx * k[1]), y + r * (ny + uy * k[0] + vy * k[1]), z + r * (nz + vz * k[1])).setColor(0x78000000 | color);
        }
    }

    private static void ring(BufferBuilder to, Matrix4f m, Vec3 mid) {
        float y = (float) mid.y + .03f;
        for (int i = 0; i < 32; i++) for (int k = 0; k < 4; k++) {
            double a = (i + (k == 1 || k == 2 ? 1 : 0)) * Math.PI / 16, r = k < 2 ? .5 : .68;
            to.addVertex(m, (float) (mid.x + Math.cos(a) * r), y, (float) (mid.z + Math.sin(a) * r)).setColor(0xC0000000 | RING);
        }
    }

    private static void draw(BufferBuilder to) {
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
