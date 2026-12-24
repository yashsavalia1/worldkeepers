package dev.worldkeepers.worlds;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.block.BlockSystem;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** World 3: who falls into the clouds lands where they last stood, and the three broken machines in the Giant's Yard. */
final class Workshop {
    static final String NS = "workshop";
    private static final Map<UUID, Vec3> SAFE = new HashMap<>();

    /** part: what it needs, done: the block it turns into, point: the mark beside it. */
    private record Machine(String gap, String done, String part, String point, String word) {}

    private static final List<Machine> MACHINES = List.of(
            new Machine("gap_hook", "crane_done", "crane_hook", "crane", "YOINK!"),
            new Machine("gap_cord", "catapult_done", "catapult_cord", "catapult", "SPLAT!"),
            new Machine("gap_valve", "pump_done", "brass_valve", "pump_yard", "PSSSSH!"));

    private Workshop() {}

    static void init() {
        Hooks.use("workshop:finish", Workshop::repair);
        BlockSystem.TAKES.put("workshop:finish", (state, stack) -> MACHINES.stream().anyMatch(m -> state.is(block(m.gap)) && is(stack, m.part)));
        Hooks.onSignal((p, id, count) -> {
            if (id.equals("won:workshop/yard")) breakAgain(Worldkeepers.level(p.server, NS));
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> SAFE.clear());
        Hooks.rule(NS, new Rule());
        WorkshopExtra.init();
    }

    // --- the machines ------------------------------------------------------------------------------------------------

    private static boolean repair(ServerPlayer p, ServerLevel level, BlockPos pos, ItemStack held) {
        if (pos == null) return false;
        BlockState state = level.getBlockState(pos);
        Machine m = MACHINES.stream().filter(x -> state.is(block(x.gap))).findFirst().orElse(null);
        if (m == null) return false;
        WkMob giant = giant(level);
        if (giant == null) return say(p, "It works only once. Call the Iron Giant first.");
        ItemStack part = is(held, m.part) ? held : p.getInventory().items.stream().filter(s -> is(s, m.part)).findFirst().orElse(ItemStack.EMPTY);
        if (part.isEmpty()) {
            Fx.sound(level, pos.getCenter(), Sounds.get("sfx.deny"), .6f, 1);
            return say(p, "It needs a " + new ItemStack(BuiltInRegistries.ITEM.get(id(m.part))).getHoverName().getString() + ". One lies around here in the yard.");
        }
        if (!p.hasInfiniteMaterials()) part.shrink(1);
        level.setBlock(pos, block(m.done).withPropertiesOf(state), 3);
        p.swing(InteractionHand.MAIN_HAND, true);
        Fx.sound(level, pos.getCenter(), Sounds.get("sfx.ding"), 1, 1);
        Fx.line(level, m.gap.equals("gap_valve") ? ParticleTypes.SPLASH : ParticleTypes.CRIT, pos.getCenter(), giant.position().add(0, 2, 0), .3);
        Sched.in(8, () -> knock(p, level, giant, m, 20));
        return true;
    }

    /** Between two phases nothing hurts him. The hit waits for that, or the part would be wasted. */
    private static void knock(ServerPlayer p, ServerLevel level, WkMob giant, Machine m, int tries) {
        if (!giant.isAlive()) return;
        if (!giant.hurt(level.damageSources().playerAttack(p), giant.getMaxHealth() * .1f)) {
            if (tries > 0) Sched.in(10, () -> knock(p, level, giant, m, tries - 1));
            return;
        }
        giant.stagger(120);
        Vec3 to = giant.position().add(0, 2, 0);
        Fx.shake(level, to, 40, 1.6f, 14);
        Fx.sound(level, to, Sounds.get(m.gap.equals("gap_valve") ? "sfx.steam" : "sfx.clang"), 2, .8f);
        Fx.popup(level, to.add(0, 2.5, 0), m.word, 0xFFFFFF, 1.6f);
    }

    /** The giant while somebody fights him, else null. */
    private static WkMob giant(ServerLevel level) {
        WkMob g = MobSystem.find(level, "workshop:nearly");
        return g == null || !g.isAlive() || g.getTarget() == null && g.getHealth() >= g.getMaxHealth() ? null : g;
    }

    /** For the next fight every machine lacks its part again. */
    private static void breakAgain(ServerLevel level) {
        if (level == null) return;
        for (Machine m : MACHINES) {
            BlockPos at = WorldSystem.find(level.getServer(), "workshop:" + m.point);
            if (at == null || !level.isLoaded(at)) continue;
            BlockPos.findClosestMatch(at, 4, 4, b -> level.getBlockState(b).is(block(m.done))).ifPresent(b -> level.setBlock(b, block(m.gap).withPropertiesOf(level.getBlockState(b)), 3));
        }
    }

    // --- falling -----------------------------------------------------------------------------------------------------

    /** Remembers firm ground. The Safety Rope asks this in every world. */
    static void stood(ServerPlayer p) {
        if (p.tickCount % 5 == 0 && p.onGround() && !p.level().getBlockState(p.getOnPos()).isAir()) SAFE.put(p.getUUID(), p.position());
    }

    static Vec3 safe(ServerPlayer p) {
        return SAFE.get(p.getUUID());
    }

    private static final class Rule implements Hooks.Rule {
        @Override
        public void enter(ServerPlayer p) {
            SAFE.remove(p.getUUID());
        }

        @Override
        public void leave(ServerPlayer p) {
            SAFE.remove(p.getUUID());
        }

        @Override
        public void tick(ServerPlayer p) {
            stood(p);
            ServerLevel level = p.serverLevel();
            Vec3 back = safe(p);
            if (back == null || p.isCreative() || p.getY() >= level.getMinBuildHeight() + 14) return;
            p.teleportTo(level, back.x, back.y + .2, back.z, p.getYRot(), p.getXRot());
            p.resetFallDistance();
            p.setDeltaMovement(Vec3.ZERO);
            p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 40, 4, false, false));
            Fx.flash(p, 0xCCF4F1EA, 12);
            say(p, "You fell into the clouds. You are back where you last stood.");
        }

        @Override
        public void second(ServerPlayer p) {
            ServerLevel level = p.serverLevel();
            BlockPos yard = p.tickCount % 60 < 20 && Worldkeepers.ns(level).equals(NS) ? WorldSystem.find(p.server, "workshop:crane") : null;
            if (yard != null && yard.distSqr(p.blockPosition()) < 4900 && giant(level) == null) breakAgain(level);
        }
    }

    // --- small helpers -----------------------------------------------------------------------------------------------

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(NS, path);
    }

    private static Block block(String path) {
        return BuiltInRegistries.BLOCK.get(id(path));
    }

    private static boolean is(ItemStack stack, String path) {
        return !stack.isEmpty() && BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(id(path));
    }

    /** Always true, so a handler can end with it. */
    static boolean say(ServerPlayer p, String text) {
        p.displayClientMessage(Component.literal(text), true);
        return true;
    }
}
