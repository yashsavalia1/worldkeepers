package dev.worldkeepers.combat;

import dev.worldkeepers.core.Balance;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/** One item per family and type. Tier, charge and memories are components, so an upgrade keeps the item. */
public final class Weapon extends Item implements Tiered {
    public final Family family;
    public final Type type;
    public final String name;

    Weapon(Family family, Type type, String name) {
        super(new Properties().stacksTo(1).fireResistant().component(CombatSystem.TIER, family.home));
        this.family = family;
        this.type = type;
        this.name = name;
    }

    /** Ticks between two swings. */
    public int pace(Player player) {
        return Math.max(3, Math.round(type.pace * 4f / (float) Math.max(.5, player.getAttributeValue(Attributes.ATTACK_SPEED))));
    }

    /** How fast one walks while drawing, holding or guarding. 1 is normal. */
    public float useSpeed() {
        return family.useSpeed(type);
    }

    public int fullDraw() {
        return type == Type.CROSSBOW ? 28 : 20;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand == InteractionHand.OFF_HAND ? type != Type.SHIELD : player.getOffhandItem().getItem() instanceof Weapon o && o.type == Type.SHIELD && type == Type.SWORD) return InteractionResultHolder.pass(stack);
        switch (type) {
            case SWORD, GREATSWORD, BOW, CROSSBOW, STAFF, SPELLBOOK, HAMMER, SHIELD, FLAIL -> {
                player.startUsingItem(hand);
                return InteractionResultHolder.consume(stack);
            }
            default -> {
                if (player.getCooldowns().isOnCooldown(this)) return InteractionResultHolder.pass(stack);
                if (player instanceof ServerPlayer p) Moves.special(p, stack, this);
                return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
            }
        }
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int left) {
        if (user instanceof ServerPlayer p) Moves.holding(p, stack, this, getUseDuration(stack, user) - left);
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity user, int left) {
        if (user instanceof ServerPlayer p) Moves.release(p, stack, this, getUseDuration(stack, user) - left);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity user) {
        return 72000;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return switch (type) {
            case BOW, CROSSBOW -> UseAnim.BOW;
            case SWORD, HAMMER, SHIELD -> UseAnim.BLOCK;
            case GREATSWORD, FLAIL -> UseAnim.SPEAR;
            default -> UseAnim.NONE;
        };
    }

    @Override
    public boolean canAttackBlock(net.minecraft.world.level.block.state.BlockState state, Level level, net.minecraft.core.BlockPos pos, Player player) {
        return false;
    }

    @Override
    public boolean allowComponentsUpdateAnimation(Player player, InteractionHand hand, ItemStack old, ItemStack now) {
        return false;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return CombatSystem.tier(stack) >= 6 || stack.getOrDefault(CombatSystem.CHARGE, 0) >= 100;
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.literal(family.name(stack, this) + Quirks.note(stack)).withStyle(s -> s.withColor(Tiered.COLORS[CombatSystem.tier(stack)]).withItalic(false));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> out, TooltipFlag flag) {
        int tier = CombatSystem.tier(stack);
        String kind = type.id().substring(0, 1).toUpperCase() + type.id().substring(1);
        Quirks.lines(stack, out);
        if (family instanceof Relic r) {
            out.add(Component.literal("One of a kind. " + Balance.TIERS[tier] + " " + kind + " · " + Math.round(Balance.weapon(tier) * type.power) + " damage").withStyle(ChatFormatting.GRAY));
            Tiered.wrap(out, type.text(), 0xA8A8A8);
            // The client puts the player's own key here.
            out.add(Component.literal("[").append(Component.keybind("Relic skill")).append("] " + r.skill + " (" + Math.round(r.cooldown / 20f) + " s)").withStyle(s -> s.withColor(0xFFD060).withBold(true)));
            Tiered.wrap(out, r.text, family.bright);
            List<String> notes = new ArrayList<>();
            family.notes(stack, type, notes);
            notes.forEach(n -> Tiered.wrap(out, n, 0xFFE08A));
            if (!r.lore.isEmpty()) {
                List<Component> lore = new ArrayList<>();
                Tiered.wrap(lore, r.lore, 0x9A94A8);
                lore.forEach(l -> out.add(l.copy().withStyle(ChatFormatting.ITALIC)));
            }
            Tiered.next(out, tier, tier < 6 ? Tiered.ADDS[tier + 1] : "");
            return;
        }
        out.add(Component.literal(Balance.TIERS[tier] + " " + kind + " · " + Math.round(Balance.weapon(tier) * type.power) + " damage").withStyle(ChatFormatting.GRAY));
        Tiered.wrap(out, type.text(), 0xA8A8A8);
        if (family.home == 0 && !type.from().isEmpty()) {
            List<Component> from = new ArrayList<>();
            Tiered.wrap(from, type.from(), 0x9A94A8);
            from.forEach(l -> out.add(l.copy().withStyle(ChatFormatting.ITALIC)));
        }
        if (!family.does(type).isEmpty()) {
            Tiered.wrap(out, family.title + ": " + family.text, family.bright);
            Tiered.wrap(out, family.does(type), family.bright);
        }
        List<String> notes = new ArrayList<>();
        family.notes(stack, type, notes);
        notes.forEach(n -> Tiered.wrap(out, n, 0xFFE08A));
        Tiered.next(out, tier, tier < 6 ? Tiered.ADDS[tier + 1] : "");
    }
}
