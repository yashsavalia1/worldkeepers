package dev.worldkeepers.client.portal;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.client.Scenes;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.core.Sched;
import dev.worldkeepers.portal.Part;
import dev.worldkeepers.portal.Portals;
import dev.worldkeepers.portal.Throne;
import dev.worldkeepers.world.Gate;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** See-through blocks and outlines that show how a portal is built, and the throne's list. */
public final class PortalClient {
    private record Drawn(Portals.Shown what, Object world, long until) {}

    private static final Drawn[] NOW = new Drawn[3];

    private PortalClient() {}

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(Portals.Shown.TYPE, (s, ctx) -> {
            if (s.kind() >= 0 && s.kind() < NOW.length) NOW[s.kind()] = new Drawn(s, ctx.client().level, ctx.client().level.getGameTime() + s.ticks());
        });
        WorldRenderEvents.AFTER_ENTITIES.register(PortalClient::render);
        BlockEntityRenderers.register(Part.ENTRY, ctx -> new BlockEntityRenderer<>() {
            @Override
            public void render(Part.Entry e, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
                if (!e.id.isEmpty()) Minecraft.getInstance().getBlockRenderer().renderSingleBlock(Portals.block(e.id).defaultBlockState(), pose, buffers, light, overlay);
            }

            @Override
            public int getViewDistance() {
                return 160;
            }
        });
        Throne.screen = () -> Minecraft.getInstance().setScreen(new ThroneScreen());
        Scenes.add("portals", PortalClient::scene, 60);
        Scenes.add("portal_back", mc -> mc.getSingleplayerServer().execute(() -> there(mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst())), 500);
        Scenes.add("portal_home", mc -> mc.getSingleplayerServer().execute(() -> home(mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst())), 160);
        Scenes.add("throne", mc -> mc.setScreen(new ThroneScreen()), 20);
    }

    private static void render(WorldRenderContext ctx) {
        Minecraft mc = Minecraft.getInstance();
        PoseStack pose = ctx.matrixStack();
        if (mc.level == null || pose == null || ctx.consumers() == null) return;
        Vec3 cam = ctx.camera().getPosition();
        for (int kind = 0; kind < NOW.length; kind++) {
            Drawn d = NOW[kind];
            if (d == null) continue;
            if (d.world != mc.level || mc.level.getGameTime() > d.until) {
                NOW[kind] = null;
                continue;
            }
            float wave = .5f + .5f * Mth.sin((mc.level.getGameTime() % 72000 + ctx.tickCounter().getGameTimeDeltaPartialTick(false)) * .15f);
            for (int i = 0; i < d.what.at().size(); i++) {
                BlockPos p = d.what.at().get(i);
                pose.pushPose();
                pose.translate(p.getX() - cam.x, p.getY() - cam.y, p.getZ() - cam.z);
                VertexConsumer lines = ctx.consumers().getBuffer(RenderType.lines());
                switch (kind) {
                    case Portals.Shown.BLOCKS -> {
                        BlockState state = i < d.what.states().size() ? Block.stateById(d.what.states().get(i)) : Blocks.AIR.defaultBlockState();
                        // What was set meanwhile needs no picture any more.
                        if (!mc.level.getBlockState(p).is(state.getBlock())) ghost(mc, pose, ctx.consumers().getBuffer(Sheets.translucentCullBlockSheet()), state, .4f + .25f * wave);
                    }
                    case Portals.Shown.WRONG -> {
                        if (!mc.level.getBlockState(p).canBeReplaced()) LevelRenderer.renderLineBox(pose, lines, new AABB(0, 0, 0, 1, 1, 1).inflate(.01), 1, .2f, .15f, .6f + .4f * wave);
                    }
                    default -> LevelRenderer.renderLineBox(pose, lines, new AABB(.04, .02, .04, .96, .03, .96), 1, .85f, .5f, .35f);
                }
                pose.popPose();
            }
        }
    }

    private static void ghost(Minecraft mc, PoseStack pose, VertexConsumer to, BlockState state, float alpha) {
        BakedModel model = mc.getBlockRenderer().getBlockModel(state);
        // A little larger, so that a wrong block in this place does not cover it.
        pose.translate(.5, .5, .5);
        pose.scale(1.004f, 1.004f, 1.004f);
        pose.translate(-.5, -.5, -.5);
        RandomSource random = RandomSource.create(42);
        for (int side = 0; side <= 6; side++) for (BakedQuad q : model.getQuads(state, side == 6 ? null : Direction.from3DDataValue(side), random)) {
            to.putBulkData(pose.last(), q, 1, 1, 1, alpha, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        }
    }

    /** Builds the Museum Portal, clicks it with the key, walks in and looks at the frame that stands over there. */
    private static void there(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Portals.Frame f = Portals.FRAMES.getFirst();
        Portals.Stand s = new Portals.Stand(f, p.blockPosition().offset(-1, 0, -4), Direction.EAST);
        s.look(level).missing().forEach((q, b) -> level.setBlockAndUpdate(q, Portals.block(b).defaultBlockState()));
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(f.keys().getFirst().item()))));
        UseBlockCallback.EVENT.invoker().interact(p, level, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(s.at()), Direction.SOUTH, s.at(), false));
        p.connection.teleport(s.at().getX() + 1.5, s.at().getY() + 1, s.at().getZ() + .6, 180, 0);
        Sched.in(300, () -> {
            BlockPos at = spot(p, "museum:way_back");
            Worldkeepers.LOG.info("HARNESS PORTAL there: {} at {}, its portal {}", Worldkeepers.ns(p.level()), p.blockPosition().toShortString(), at);
            if (at == null || !(p.level().getBlockEntity(at.above()) instanceof Gate.Entry e)) return;
            Direction away = e.right.getCounterClockWise();
            Vec3 eye = Vec3.atBottomCenterOf(at.relative(away, -9).above());
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            p.connection.teleport(eye.x, eye.y, eye.z, away.toYRot(), 0);
        });
    }

    /** Through the frame of the museum: out of the one that was built at home. */
    private static void home(ServerPlayer p) {
        BlockPos at = spot(p, "museum:way_back"), mine = spot(p, "firstmark:portal_firstmark");
        if (at == null || mine == null) return;
        p.connection.teleport(at.getX() + .5, at.getY() + 1, at.getZ() + .5, 0, 0);
        Sched.in(120, () -> Worldkeepers.LOG.info("HARNESS PORTAL home: {}, {} blocks from the portal there", Worldkeepers.ns(p.level()), Math.round(Math.sqrt(p.blockPosition().distSqr(mine)))));
    }

    private static BlockPos spot(ServerPlayer p, String fact) {
        String[] n = Facts.get(p.server, fact).split(" ");
        return n.length == 3 ? new BlockPos(Integer.parseInt(n[0]), Integer.parseInt(n[1]), Integer.parseInt(n[2])) : null;
    }

    /** Left a frame with a hole and a wrong block, right a lit one, on the ground an outline. */
    private static void scene(Minecraft mc) {
        var server = mc.getSingleplayerServer();
        server.execute(() -> {
            ServerPlayer p = server.getPlayerList().getPlayers().getFirst();
            ServerLevel level = p.serverLevel();
            BlockPos at = p.blockPosition().offset(-8, 20, -12);
            for (BlockPos q : BlockPos.betweenClosed(at.offset(-4, -1, -2), at.offset(22, -1, 14))) level.setBlockAndUpdate(q, Blocks.SMOOTH_STONE.defaultBlockState());
            for (int i = 0; i < 2; i++) {
                Portals.Frame f = Portals.FRAMES.get(i * 3);
                Portals.Stand s = new Portals.Stand(f, at.east(i * 8), Direction.EAST);
                s.look(level).missing().forEach((q, b) -> level.setBlockAndUpdate(q, Portals.block(b).defaultBlockState()));
                if (i == 1) Portals.light(level, s, f.keys().getFirst().to());
                else {
                    level.removeBlock(s.at().above(2), false);
                    level.setBlockAndUpdate(s.at().above(4), Blocks.DIRT.defaultBlockState());
                    Portals.use(p, s, f.keys().getFirst(), f.keys().getFirst().to());
                }
            }
            dev.worldkeepers.core.Fx.send(p, new Portals.Shown(Portals.Shown.GROUND, 400, java.util.stream.IntStream.range(0, 5).mapToObj(i -> at.offset(i + 4, 0, 4)).toList(), java.util.List.of()));
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            p.connection.teleport(at.getX() + 6.5, at.getY() + 1.5, at.getZ() + 10, 180, 0);
        });
    }
}
