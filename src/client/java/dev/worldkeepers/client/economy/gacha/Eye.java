package dev.worldkeepers.client.economy.gacha;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

import java.util.function.Supplier;

/** The camera of the show: an entity only this client knows, looking at a machine that stands in the world. As tall as a player, so the picture does not jump. */
final class Eye extends Entity {
    /** The foot of the front of the machine, and where it looks. */
    final Vec3 foot;
    final Direction front;
    Supplier<float[]> path = () -> new float[6];

    private Eye(Entity player, BlockPos at, Direction front) {
        super(EntityType.PLAYER, player.level());
        this.front = front;
        foot = Vec3.atBottomCenterOf(at).add(front.getStepX() * .5, 0, front.getStepZ() * .5);
        noPhysics = true;
    }

    /** Null when no machine is near or something stands in front of it. */
    static @Nullable Eye find(BlockPos near) {
        Minecraft mc = Minecraft.getInstance();
        BlockPos best = null;
        for (BlockPos p : BlockPos.betweenClosed(near.offset(-5, -3, -5), near.offset(5, 3, 5))) if (BuiltInRegistries.BLOCK.getKey(mc.level.getBlockState(p).getBlock()).toString().equals("worldkeepers:capsule_machine") && (best == null || p.distSqr(near) < best.distSqr(near))) best = p.immutable();
        if (best == null) return null;
        BlockState s = mc.level.getBlockState(best);
        if (!s.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) return null;
        Eye e = new Eye(mc.player, best, s.getValue(BlockStateProperties.HORIZONTAL_FACING));
        for (float[] to : new float[][]{{.15f, 1.45f, 3.3f}, {.3f, .6f, 3.3f}, {0, .9f, 3.9f}})
            if (mc.level.clip(new ClipContext(e.world(0, .7f, .2f), e.world(to[0], to[1], to[2]), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player)).getType() != HitResult.Type.MISS) return null;
        return e;
    }

    /** From the stage to the world. */
    Vec3 world(float x, float y, float z) {
        Direction right = front.getCounterClockWise();
        return foot.add(right.getStepX() * x + front.getStepX() * z, y, right.getStepZ() * x + front.getStepZ() * z);
    }

    float[] stage(Vec3 at) {
        Direction right = front.getCounterClockWise();
        Vec3 d = at.subtract(foot);
        return new float[]{(float) (d.x * right.getStepX() + d.z * right.getStepZ()), (float) d.y, (float) (d.x * front.getStepX() + d.z * front.getStepZ())};
    }

    Matrix4f view(Matrix4f pose, Vec3 camera) {
        return new Matrix4f(pose).translate((float) (foot.x - camera.x), (float) (foot.y - camera.y), (float) (foot.z - camera.z)).rotateY((float) Math.toRadians(-front.toYRot()));
    }

    float light() {
        Minecraft mc = Minecraft.getInstance();
        BlockPos p = BlockPos.containing(world(0, 1.5f, .5f));
        return .4f + .6f * Math.max(level().getBrightness(LightLayer.BLOCK, p), level().getBrightness(LightLayer.SKY, p) * mc.level.getSkyDarken(1)) / 15;
    }

    /** The camera asks for this first and for the place after it. */
    @Override
    public float getViewYRot(float partial) {
        float[] c = path.get();
        Vec3 eye = world(c[0], c[1], c[2]), d = world(c[3], c[4], c[5]).subtract(eye);
        setPosRaw(eye.x, eye.y - getEyeHeight(), eye.z);
        setOldPosAndRot();
        setXRot((float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance())));
        return (float) Math.toDegrees(Math.atan2(-d.x, d.z));
    }

    @Override
    public float getViewXRot(float partial) {
        return Mth.clamp(getXRot(), -90, 90);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {}

    @Override
    protected void readAdditionalSaveData(CompoundTag t) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag t) {}
}
