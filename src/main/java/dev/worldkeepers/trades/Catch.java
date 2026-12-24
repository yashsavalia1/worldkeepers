package dev.worldkeepers.trades;

import com.google.gson.JsonObject;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Fx;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.farming.Farming;
import dev.worldkeepers.world.WorldSystem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

/** Our fish: fish count for the finder, and the big ones hang on a wall. The fishing itself is Tide. */
public final class Catch {
    /** id: whether it is a big one. */
    private static final Map<String, Boolean> FISH = new HashMap<>();
    private static final String BY = "trades_by";

    private Catch() {}

    static void init() {
        for (JsonObject g : Content.objects(Content.file("trades"), "gear")) if (Content.str(g, "kind", "").equals("fish"))
            FISH.put(Content.str(g, "id", ""), Content.flag(g, "big", false));
        Hooks.use("trades:hang", Catch::hang);
        Hooks.use("trades:trophy", (p, level, pos, s) -> {
            CompoundTag t = Kept.of(p.server).box(level, pos);
            String name = level.getBlockState(pos).getBlock().getName().getString();
            TradesSystem.tell(p, t == null ? name + "." : name + ", " + length(t.getDouble("Size")) + (t.getString("By").isEmpty() ? "." : ". Landed by " + t.getString("By") + "."));
            return true;
        });
    }

    /** Called for everything that comes up on a line, before it flies to the player. */
    public static void caught(ServerPlayer p, Collection<ItemStack> stacks) {
        for (ItemStack s : stacks) {
            String id = TradesSystem.id(s);
            Boolean big = FISH.get(id);
            if (big == null && !s.is(ItemTags.FISHES)) continue;
            TradesSystem.deed(p, "finder", 2, id);
            if (big != null && big) CustomData.update(DataComponents.CUSTOM_DATA, s, tag -> tag.putString(BY, p.getGameProfile().getName()));
        }
    }

    public static String by(ItemStack s) {
        return s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getString(BY);
    }

    private static String length(double cm) {
        return cm < 100 ? Math.round(cm) + " cm" : Math.round(cm) / 100.0 + " m";
    }

    private static boolean threeWide(ServerLevel level, BlockPos at, Direction out) {
        for (int i = -1; i <= 1; i++) {
            BlockPos q = at.relative(out.getClockWise(), i), wall = q.relative(out.getOpposite());
            if (!level.getBlockState(q).canBeReplaced() || !level.getBlockState(wall).isFaceSturdy(level, wall, out)) return false;
        }
        return true;
    }

    private static boolean hang(ServerPlayer p, ServerLevel level, BlockPos pos, ItemStack s) {
        Block wall = BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse(TradesSystem.id(s).replace("trades:", "trades:wall_"))).orElse(null);
        if (wall == null) return false;
        if (pos == null || !(p.pick(p.blockInteractionRange() + 1, 1, false) instanceof BlockHitResult hit) || hit.getType() == HitResult.Type.MISS || hit.getDirection().getAxis().isVertical()) {
            TradesSystem.tell(p, "Click a wall to hang it up.");
            return true;
        }
        BlockPos at = hit.getBlockPos().relative(hit.getDirection());
        if (!threeWide(level, at, hit.getDirection()) || !p.mayBuild() || !level.mayInteract(p, at) || level.isOutsideBuildHeight(at)) {
            TradesSystem.tell(p, "There is no room for it here. It needs a wall three wide.");
            return true;
        }
        CompoundTag t = new CompoundTag();
        ListTag items = new ListTag();
        items.add(s.copyWithCount(1).save(level.registryAccess()));
        t.put("Items", items);
        t.putDouble("Size", Farming.length(s));
        t.putString("By", by(s));
        level.setBlockAndUpdate(at, wall.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, hit.getDirection()));
        if (!level.getBlockState(at).is(wall)) return true;
        Kept.of(p.server).put(level, at, t);
        WorldSystem.placed(level, at);
        s.shrink(1);
        Fx.sound(level, at.getCenter(), SoundEvents.WOOD_PLACE, 1, .8f);
        return true;
    }
}
