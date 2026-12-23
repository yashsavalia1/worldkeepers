package dev.worldkeepers.gear;

import com.google.gson.JsonObject;
import dev.worldkeepers.combat.CombatSystem;
import dev.worldkeepers.combat.Family;
import dev.worldkeepers.combat.Forge;
import dev.worldkeepers.combat.Tiered;
import dev.worldkeepers.core.*;
import net.fabricmc.fabric.api.item.v1.EnchantingContext;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.*;

/** A pickaxe, axe, shovel or hoe of one world. Tier is a component, so the forge lifts it and keeps name and enchantments. */
public final class ToolItem extends Item implements Tiered {
    public enum Kind {
        PICKAXE(BlockTags.MINEABLE_WITH_PICKAXE, Items.DIAMOND_PICKAXE, .55f, -2.8f), AXE(BlockTags.MINEABLE_WITH_AXE, Items.DIAMOND_AXE, .85f, -3f),
        SHOVEL(BlockTags.MINEABLE_WITH_SHOVEL, Items.DIAMOND_SHOVEL, .5f, -3f), HOE(BlockTags.MINEABLE_WITH_HOE, Items.DIAMOND_HOE, .4f, -1f), MULTI(BlockTags.MINEABLE_WITH_PICKAXE, Items.DIAMOND_PICKAXE, .8f, -2.4f);

        public final TagKey<Block> tag;
        /** Strips, flattens, tills and takes enchantments like this one. */
        final Item twin;
        final float hurts, pace;

        Kind(TagKey<Block> tag, Item twin, float hurts, float pace) {
            this.tag = tag;
            this.twin = twin;
            this.hurts = hurts;
            this.pace = pace;
        }

        boolean digs(BlockState s) {
            if (this != MULTI) return s.is(tag);
            for (Kind k : values()) if (s.is(k.tag)) return true;
            return false;
        }
    }

    public static final Map<String, ToolItem> ALL = new LinkedHashMap<>();
    private static final float[] SPEED = {6, 8, 10.5f, 13.5f, 17, 22, 28};
    private static final int[] LASTS = {500, 900, 1500, 2400, 3600, 5200, 8000};
    private static final String[] DIGS = {"one block", "two blocks", "3 by 3", "3 by 3, two deep", "5 by 5", "5 by 5, two deep", "7 by 7, two deep"};

    public final Kind kind;
    public final Mechanic mechanic;
    /** The tier it is made at. */
    public final int home;
    private final String text, find, metal;
    private final boolean own;

    ToolItem(JsonObject family, JsonObject tool, Mechanic mechanic) {
        super(new Properties().fireResistant().durability(LASTS[Balance.tier(Content.integer(family, "act", 0))]).component(CombatSystem.TIER, Balance.tier(Content.integer(family, "act", 0)))
                .attributes(attack(Kind.valueOf(Content.str(tool, "type", "pickaxe").toUpperCase(Locale.ROOT)), Balance.tier(Content.integer(family, "act", 0)))));
        this.mechanic = mechanic;
        kind = Kind.valueOf(Content.str(tool, "type", "pickaxe").toUpperCase(Locale.ROOT));
        home = Balance.tier(Content.integer(family, "act", 0));
        text = Content.str(tool, "text", "");
        own = !text.equals(Content.str(family, "text", ""));
        find = Content.str(family, "find", "");
        metal = Content.str(family, "metal", "");
        ALL.put(Content.str(tool, "item", ""), this);
    }

    public static ToolItem of(ItemStack s) {
        return s.getItem() instanceof ToolItem t ? t : null;
    }

    private static ItemAttributeModifiers attack(Kind kind, int tier) {
        return ItemAttributeModifiers.builder().add(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_ID, Math.round(Balance.weapon(tier) * kind.hurts) - 1, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_ID, kind.pace, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND).build();
    }

    // ---- digging

    /** It never breaks for good. With nothing left it digs like a stick until somebody mends it. */
    public static boolean blunt(ItemStack s) {
        return s.getDamageValue() >= s.getMaxDamage() - 1;
    }

    static void wear(ServerPlayer p, ItemStack s, int n) {
        int left = s.getMaxDamage() - 1 - s.getDamageValue();
        if (left <= 0 || p.hasInfiniteMaterials() || of(s) != null && of(s).mechanic.eternal()) return;
        s.hurtAndBreak(Math.min(n, left), p, EquipmentSlot.MAINHAND);
        if (!blunt(s)) return;
        Fx.sound(p.level(), p.position(), SoundEvents.SHIELD_BREAK, .8f, .8f);
        p.displayClientMessage(Component.literal("Blunt. Mend it at an anvil with " + Forge.itemName(of(s).metal) + ", or with a repair kit."), true);
    }

    @Override
    public float getDestroySpeed(ItemStack s, BlockState state) {
        return !kind.digs(state) ? 1 : blunt(s) ? 1.5f : SPEED[Math.clamp(CombatSystem.tier(s), 0, 6)];
    }

    @Override
    public boolean isCorrectToolForDrops(ItemStack s, BlockState state) {
        int tier = CombatSystem.tier(s);
        return kind.digs(state) && !state.is(tier >= 2 ? BlockTags.INCORRECT_FOR_DIAMOND_TOOL : BlockTags.INCORRECT_FOR_IRON_TOOL);
    }

    @Override
    public boolean mineBlock(ItemStack s, Level level, BlockState state, BlockPos pos, LivingEntity miner) {
        if (miner instanceof ServerPlayer p && state.getDestroySpeed(level, pos) != 0) wear(p, s, 1);
        return true;
    }

    @Override
    public boolean canAttackBlock(BlockState state, Level level, BlockPos pos, Player player) {
        return true;
    }

    // ---- hitting and using

    @Override
    public boolean hurtEnemy(ItemStack s, LivingEntity target, LivingEntity by) {
        return true;
    }

    @Override
    public void postHurtEnemy(ItemStack s, LivingEntity target, LivingEntity by) {
        if (by instanceof ServerPlayer p) wear(p, s, 1);
    }

    @Override
    public InteractionResult useOn(UseOnContext c) {
        Player p = c.getPlayer();
        ItemStack s = c.getItemInHand();
        if (p == null) return InteractionResult.PASS;
        if (kind != Kind.PICKAXE && kind != Kind.MULTI && !p.isShiftKeyDown() && !blunt(s)) {
            InteractionResult plain = kind.twin.useOn(c);
            if (plain.consumesAction()) {
                if (kind == Kind.HOE && p instanceof ServerPlayer sp) Shape.till(sp, s, c);
                return plain;
            }
            if (kind == Kind.HOE && !c.getLevel().isClientSide && Shape.harvest(p, s, c.getClickedPos())) return InteractionResult.sidedSuccess(c.getLevel().isClientSide);
        }
        if (c.getHand() != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (p instanceof ServerPlayer sp && !mechanic.use(sp, s, c.getClickedPos(), c.getClickedFace())) return InteractionResult.PASS;
        return InteractionResult.sidedSuccess(c.getLevel().isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack s = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND) return InteractionResultHolder.pass(s);
        if (player instanceof ServerPlayer p && !mechanic.use(p, s, null, null)) return InteractionResultHolder.pass(s);
        return InteractionResultHolder.sidedSuccess(s, level.isClientSide);
    }

    @Override
    public void inventoryTick(ItemStack s, Level level, Entity holder, int slot, boolean selected) {
        if (!(holder instanceof ServerPlayer p)) return;
        if (p.tickCount % 20 == 0) fit(s);
        if (selected && p.getMainHandItem() == s) mechanic.held(p, s);
    }

    /** Durability and strength follow the tier. */
    void fit(ItemStack s) {
        int tier = Math.clamp(CombatSystem.tier(s), 0, 6);
        if (s.getMaxDamage() == LASTS[tier]) return;
        s.set(DataComponents.MAX_DAMAGE, LASTS[tier]);
        s.set(DataComponents.ATTRIBUTE_MODIFIERS, attack(kind, tier));
    }

    // ---- mending, enchanting, the forge

    @Override
    public boolean isValidRepairItem(ItemStack s, ItemStack with) {
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(with.getItem()).toString().equals(metal);
    }

    @Override
    public int getEnchantmentValue() {
        return 15 + home * 2;
    }

    @Override
    public boolean canBeEnchantedWith(ItemStack s, Holder<Enchantment> enchantment, EnchantingContext context) {
        ItemStack twin = new ItemStack(kind.twin);
        return context == EnchantingContext.PRIMARY ? enchantment.value().isPrimaryItem(twin) : enchantment.value().canEnchant(twin);
    }

    @Override
    public boolean allowComponentsUpdateAnimation(Player player, InteractionHand hand, ItemStack before, ItemStack after) {
        return false;
    }

    @Override
    public boolean allowContinuingBlockBreaking(Player player, ItemStack before, ItemStack after) {
        return true;
    }

    @Override
    public List<Forge.Cost> cost(Family f) {
        List<Forge.Cost> out = new ArrayList<>();
        for (String[] c : new String[][]{{"boss", "1"}, {"metal", "6"}}) if (!Content.str(f.json, c[0], "").isEmpty()) out.add(new Forge.Cost(Content.str(f.json, c[0], ""), Integer.parseInt(c[1])));
        return out;
    }

    @Override
    public String line(ItemStack s) {
        return Balance.TIERS[CombatSystem.tier(s)] + " " + (kind == Kind.MULTI ? "multitool" : kind.name().toLowerCase(Locale.ROOT)) + ", digs " + digs(CombatSystem.tier(s));
    }

    private String digs(int tier) {
        int t = Math.clamp(tier, 0, 6), field = Shape.field(t) * 2 + 1;
        return kind == Kind.AXE ? tier < 1 ? "one log" : "trees of up to " + Shape.LOGS[t] + " logs" : kind == Kind.HOE ? "a field of " + field + " by " + field : DIGS[t];
    }

    /** The step of the family. Axes and hoes that have a trick of their own do not promise the one of the pickaxe. */
    private String grown(int tier) {
        return own ? "" : mechanic.step(tier);
    }

    @Override
    public Component getName(ItemStack s) {
        return Component.empty().append(super.getName(s)).withStyle(x -> x.withColor(COLORS[Math.clamp(CombatSystem.tier(s), 0, 6)]).withItalic(false));
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext context, List<Component> out, TooltipFlag flag) {
        int tier = CombatSystem.tier(s);
        out.add(Component.literal(line(s)).withStyle(ChatFormatting.GRAY));
        Tiered.wrap(out, text, 0xFFE08A);
        Tiered.wrap(out, grown(tier), 0x9FD49A);
        String now = mechanic.word(s);
        if (!now.isEmpty()) Tiered.wrap(out, now, 0x8EF0E4);
        if (blunt(s)) Tiered.wrap(out, "Blunt. Mend it.", 0xF27E7E);
        Tiered.wrap(out, "Crouch to dig just one block.", 0x8C8C8C);
        if (tier < 6) {
            String lock = Forge.lock(tier + 1, k -> Facts.client.getOrDefault(k, Facts.UNKNOWN));
            Tiered.wrap(out, "Next at the forge: " + Balance.TIERS[tier + 1] + ". Digs " + digs(tier + 1) + ", " + Math.round((SPEED[tier + 1] / SPEED[tier] - 1) * 100) + "% faster. " + grown(tier + 1) + (lock == null ? "" : " " + lock), 0x8FA9C4);
        }
        if (!find.isEmpty()) Tiered.wrap(out, find, 0x8C8C8C);
    }
}
