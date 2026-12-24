package dev.worldkeepers.block;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.worldkeepers.core.Hooks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static dev.worldkeepers.core.Content.*;

/** Every plain item: materials, keys, curios, tools, letters, food and collectibles. */
public final class WkItem extends Item {
    private static final Set<String> DRINKS = Set.of("bottle", "flask", "cup", "jar");
    /** The entry from content. */
    public final JsonObject def;
    private final String id, use;
    private final boolean letter, drink;

    WkItem(JsonObject def) {
        super(props(def));
        this.def = def;
        id = str(def, "id", "");
        use = str(def, "use", "");
        letter = str(def, "kind", "").equals("letter");
        drink = DRINKS.contains(str(def, "shape", ""));
    }

    static Properties props(JsonObject d) {
        String kind = str(d, "kind", "material"), shape = str(d, "shape", "");
        Properties p = new Properties().stacksTo(Math.clamp(integer(d, "stack", 64), 1, 99));
        if (kind.equals("key")) p.rarity(Rarity.UNCOMMON).fireResistant();
        if (kind.equals("curio")) p.rarity(Rarity.RARE).fireResistant();
        String lore = kind.equals("letter") ? "Right click to read." : str(d, "lore", "");
        if (!lore.isEmpty()) p.component(DataComponents.LORE, new ItemLore(wrap(lore)));
        if (kind.equals("food")) p.food(food(d, shape));
        return p;
    }

    private static FoodProperties food(JsonObject d, String shape) {
        var f = new FoodProperties.Builder().nutrition(integer(d, "hunger", 6)).saturationModifier((float) num(d, "sat", .8));
        for (JsonElement e : list(d, "effects")) {
            var a = e.getAsJsonArray();
            f.alwaysEdible();
            BlockSystem.effect(a.get(0).getAsString(), a.get(1).getAsInt(), a.size() > 2 ? a.get(2).getAsInt() : 0).ifPresent(m -> f.effect(m, 1));
        }
        if (shape.equals("bowl")) f.usingConvertsTo(Items.BOWL);
        if (shape.equals("bottle")) f.usingConvertsTo(Items.GLASS_BOTTLE);
        return f.build();
    }

    public static List<Component> wrap(String text) {
        List<Component> out = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split("\\s+")) {
            if (!line.isEmpty() && line.length() + word.length() > 38) {
                out.add(line(line));
                line.setLength(0);
            }
            line.append(line.isEmpty() ? "" : " ").append(word);
        }
        out.add(line(line));
        return out;
    }

    private static Component line(CharSequence s) {
        return Component.literal(s.toString()).withStyle(st -> st.withItalic(false).withColor(ChatFormatting.GRAY));
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return drink && stack.has(DataComponents.FOOD) ? UseAnim.DRINK : super.getUseAnimation(stack);
    }

    @Override
    public InteractionResult useOn(UseOnContext c) {
        if (use.isEmpty()) return InteractionResult.PASS;
        if (c.getPlayer() instanceof ServerPlayer p) run(p, c.getClickedPos(), c.getItemInHand());
        return InteractionResult.sidedSuccess(c.getLevel().isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.has(DataComponents.FOOD) || use.isEmpty() && !letter) {
            if (player instanceof ServerPlayer p && !stack.has(DataComponents.FOOD)) Hooks.signal(p, "use:" + id);
            return super.use(level, player, hand);
        }
        if (player instanceof ServerPlayer p) run(p, null, stack);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public boolean overrideOtherStackedOnMe(ItemStack stack, ItemStack pointer, Slot slot, ClickAction how, Player player, SlotAccess access) {
        return dev.worldkeepers.economy.Purse.clicked(stack, pointer, how, player);
    }

    private void run(ServerPlayer p, BlockPos pos, ItemStack stack) {
        if (letter) BlockSystem.note(p, stack.getHoverName().getString(), str(def, "lore", ""));
        Hooks.Use hook = Hooks.USES.get(use);
        if (hook != null && !hook.use(p, p.serverLevel(), pos, stack)) return;
        if (!use.isEmpty()) Hooks.signal(p, use);
        Hooks.signal(p, "use:" + id);
    }
}
