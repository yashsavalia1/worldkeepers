package dev.worldkeepers.combat;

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

import java.util.List;

/** One item per family and type. Level and charge are components. */
public final class Weapon extends Item {
    public final Family family;
    public final Type type;
    public final String name;

    Weapon(Family family, Type type, String name) {
        super(new Properties().stacksTo(1).fireResistant());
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

    /** What makes a set swing faster also draws a bow faster. */
    public int fullDraw(Player player) {
        var quick = player.getAttribute(Attributes.ATTACK_SPEED).getModifier(Fighter.BOOST);
        return Math.round((type == Type.CROSSBOW ? 28 * dev.worldkeepers.enchanting.Hits.draw(player.getMainHandItem()) : 20) / (1 + (quick == null ? 0 : (float) quick.amount())));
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
        return super.isFoil(stack) || stack.getOrDefault(CombatSystem.CHARGE, 0) >= 100;
    }

    @Override
    public Component getName(ItemStack stack) {
        String level = family instanceof SetFamily ? ", Level " + Sets.level(stack) : "";
        return Component.literal(family.name(stack, this) + level).withStyle(s -> s.withColor(family instanceof Relic r ? r.extra.color() : 0xFFFFFF).withItalic(false));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> out, TooltipFlag flag) {
        if (family instanceof Relic r) {
            r.lines(out, this, stack);
            return;
        }
        out.add(Component.literal(Math.round(CombatSystem.damage(stack) * type.power) + " damage").withStyle(ChatFormatting.GRAY));
        Tips.here(out, "weapon", stack);
        Tips.wrap(out, type.text(), 0xA8A8A8);
        if (family instanceof SetFamily set) Tips.set(out, set.ns, "weapon", stack);
        else Tips.wrap(out, type.from(), 0x9A94A8);
    }
}
