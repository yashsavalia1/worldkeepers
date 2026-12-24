package dev.worldkeepers.gear;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.combat.Vis;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Fx;
import dev.worldkeepers.core.Sched;
import dev.worldkeepers.core.Sounds;
import dev.worldkeepers.gear.ToolSteps.Kind;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.event.player.*;
import net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.Unbreakable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** What the tool upgrades do besides digging more at once. What only the holder sees is in client/gear/GearClient. */
final class Powers {
    private static final String DREAM = "sleeping_kingdom";
    /** Blocks in a row until the tool is as fast as it gets, how much each one adds, and the ticks one may wait in between. */
    private static final int ROW = 20, PAUSE = 60;
    private static final double FASTER = .05;

    private static final class Now {
        int row, ores;
        long dug;
        BlockPos road, near;
    }

    private static final Map<UUID, Now> NOW = new HashMap<>();

    private Powers() {}

    private static Now now(Player p) {
        return NOW.computeIfAbsent(p.getUUID(), k -> new Now());
    }

    static void leave(ServerPlayer p) {
        NOW.remove(p.getUUID());
    }

    static void init() {
        // One keeps the same tools through all worlds.
        DefaultItemComponentEvents.MODIFY.register(c -> c.modify(i -> i instanceof DiggerItem, (b, i) -> b.set(DataComponents.UNBREAKABLE, new Unbreakable(false))));
        AttackBlockCallback.EVENT.register((p, level, hand, pos, side) -> {
            if (hand != InteractionHand.MAIN_HAND || p.isSpectator()) return InteractionResult.PASS;
            BlockState state = level.getBlockState(pos);
            turn(p, state);
            if (p instanceof ServerPlayer s) tooHard(s, state);
            return InteractionResult.PASS;
        });
        PlayerBlockBreakEvents.BEFORE.register((level, p, pos, state, be) -> !(p instanceof ServerPlayer s) || !tooHard(s, state));
        PlayerBlockBreakEvents.AFTER.register((level, p, pos, state, be) -> {
            Now n = now(p);
            if (n.dug == level.getGameTime()) return;
            n.row = level.getGameTime() - n.dug > PAUSE ? 1 : Math.min(ROW, n.row + 1);
            n.dug = level.getGameTime();
        });
        UseItemCallback.EVENT.register(Powers::air);
        UseBlockCallback.EVENT.register(Powers::trench);
        if (FabricLoader.getInstance().isModLoaded("fabric-permissions-api-v0")) Veins.init();
    }

    /** Every tick. */
    static void tick(ServerPlayer p) {
        ItemStack s = p.getMainHandItem();
        Now n = now(p);
        boolean fast = ToolSteps.has(s, "buried_sun", 2) && p.level().getGameTime() - n.dug <= PAUSE;
        set(p, Attributes.BLOCK_BREAK_SPEED, "tool_row", fast ? n.row * FASTER : 0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        set(p, Attributes.BLOCK_INTERACTION_RANGE, "tool_reach", ToolSteps.has(s, "false_heaven", 2) ? 3 : 0, AttributeModifier.Operation.ADD_VALUE);
        if (ToolSteps.has(s, "last_migration", 3) && Kind.of(s) == Kind.SHOVEL) road(p, n);
        if (ToolSteps.has(s, DREAM, 3)) listen(p, n);
        if (p.tickCount % 20 == 0) ToolSteps.notice(p);
    }

    private static void set(ServerPlayer p, Holder<Attribute> what, String name, double want, AttributeModifier.Operation how) {
        var at = p.getAttribute(what);
        ResourceLocation id = GearSystem.id(name);
        AttributeModifier old = at.getModifier(id);
        if ((old == null ? 0 : old.amount()) == want) return;
        at.removeModifier(id);
        if (want != 0) at.addTransientModifier(new AttributeModifier(id, want, how));
    }

    // ---- what a block gives

    static List<ItemStack> drops(ServerPlayer p, ItemStack tool, BlockState state, BlockPos pos, List<ItemStack> drops) {
        if (drops.isEmpty() || !tool.has(ToolSteps.STEPS)) return drops;
        List<ItemStack> out = new ArrayList<>(drops);
        boolean bag = ToolSteps.has(tool, "workshop", 3);
        // With Silk Touch the ore comes out as a block and could be mined again and again.
        if (Shape.ore(state) && !out.getFirst().is(state.getBlock().asItem())) {
            int more = (ToolSteps.has(tool, "empty_throne", 2) ? 1 : 0) + (ToolSteps.has(tool, DREAM, 2) && dream(p.level(), pos) ? 1 : 0);
            if (more > 0) out.add(out.getFirst().copyWithCount(more));
            if (ToolSteps.has(tool, "museum", 3) && ++now(p).ores % 4 == 0) again(p, pos, out.stream().map(ItemStack::copy).toList(), bag);
        }
        return bag ? fetch(p, pos, out) : out;
    }

    private static void again(ServerPlayer p, BlockPos pos, List<ItemStack> drops, boolean bag) {
        ServerLevel level = p.serverLevel();
        Sched.in(20, () -> {
            (bag && !p.hasDisconnected() && p.isAlive() && p.level() == level ? fetch(p, pos, drops) : drops).forEach(d -> Block.popResource(level, pos, d));
            Fx.sound(level, Vec3.atCenterOf(pos), Sounds.get("sfx.clock_tick"), .7f, 1.3f);
        });
    }

    /** Straight into the bag, with a thread of light so that one sees where it went. What does not fit stays where it was. */
    private static List<ItemStack> fetch(ServerPlayer p, BlockPos pos, List<ItemStack> drops) {
        List<ItemStack> left = new ArrayList<>();
        boolean got = false;
        for (ItemStack d : drops) {
            ItemStack rest = d.copy();
            got |= p.getInventory().add(rest);
            if (!rest.isEmpty()) left.add(rest);
        }
        if (got && p.getRandom().nextInt(3) == 0) {
            Vis.beam(p.serverLevel(), Vec3.atCenterOf(pos), p.position().add(0, 1, 0), .05f, 0xF2B632, 5);
            Fx.sound(p.level(), p.position(), SoundEvents.ITEM_PICKUP, .15f, 1.4f + p.getRandom().nextFloat() * .5f);
        }
        return left;
    }

    // ---- the right tool

    /** The second ore of a world stays where it is until the pickaxe can take it, so that nobody loses one. */
    private static boolean tooHard(ServerPlayer p, BlockState state) {
        String ns = p.isCreative() ? "" : ToolSteps.need(state);
        if (ns.isEmpty() || p.getMainHandItem().isCorrectToolForDrops(state)) return false;
        GearSystem.say(p, ToolSteps.tools(p).values().stream().anyMatch(t -> ToolSteps.has(t, ns, 1)) ? "Too hard. Take your pickaxe." : "Too hard. Your pickaxe needs the " + ToolSteps.kitName(ns, 1) + ".");
        return true;
    }

    /** Runs on both sides, so that the client digs at the right speed at once. */
    private static void turn(Player p, BlockState state) {
        ItemStack s = p.getMainHandItem();
        Kind is = Kind.of(s);
        if (is == null || !ToolSteps.has(s, "empty_throne", 3) || state.is(is.digs)) return;
        for (Kind k : Kind.values()) {
            if (!state.is(k.digs)) continue;
            Item other = other(s.getItem(), is, k);
            if (other == Items.AIR) return;
            ItemStack now = s.transmuteCopy(other);
            ToolSteps.set(now, s.getOrDefault(ToolSteps.STEPS, List.of()));
            p.setItemInHand(InteractionHand.MAIN_HAND, now);
            if (p instanceof ServerPlayer sp) Fx.sound(sp.level(), sp.position(), Sounds.get("sfx.equip"), .4f, 1.6f);
            return;
        }
    }

    /** minecraft:stone_pickaxe to minecraft:stone_shovel. */
    private static Item other(Item item, Kind from, Kind to) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        return BuiltInRegistries.ITEM.get(id.withPath(id.getPath().replace(from.word().toLowerCase(Locale.ROOT), to.word().toLowerCase(Locale.ROOT))));
    }

    // ---- on the ground

    private static void road(ServerPlayer p, Now n) {
        BlockPos on = p.getOnPos();
        if (!p.onGround() || p.isShiftKeyDown() || on.equals(n.road)) return;
        n.road = on;
        ServerLevel level = p.serverLevel();
        for (int i = -1; i <= 1; i++) {
            BlockPos at = on.relative(p.getDirection().getClockWise(), i), over = at.above();
            BlockState ground = level.getBlockState(at), up = level.getBlockState(over);
            if (!soil(level, at, ground) || !up.isAir() && !(up.canBeReplaced() && up.getFluidState().isEmpty()) || !level.mayInteract(p, at) || GearSystem.careful(p, at)) continue;
            if (!up.isAir()) level.destroyBlock(over, false, p);
            level.setBlockAndUpdate(at, Blocks.DIRT_PATH.defaultBlockState());
        }
    }

    /** Our own worlds have their own grass. */
    private static boolean soil(Level level, BlockPos pos, BlockState s) {
        String look = Shape.def(s) == null ? "" : Content.str(Shape.def(s), "look", "");
        return s.is(BlockTags.DIRT) || (look.equals("grass") || look.equals("dirt")) && s.isCollisionShapeFullBlock(level, pos) && Shape.plainBlock(level, pos, s);
    }

    /** Five long, across the way one looks, two deep with a step at each end. Sneak and the shovel makes a path as ever. */
    private static InteractionResult trench(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
        ItemStack s = player.getItemInHand(hand);
        BlockPos mid = hit.getBlockPos();
        if (hand != InteractionHand.MAIN_HAND || Kind.of(s) != Kind.SHOVEL || !ToolSteps.has(s, "seventh_expedition", 3) || player.isShiftKeyDown() || player.isSpectator() || hit.getDirection() != Direction.UP
                || !level.getBlockState(mid).is(BlockTags.MINEABLE_WITH_SHOVEL) || GearSystem.careful(player, mid) || player.getCooldowns().isOnCooldown(s.getItem())) return InteractionResult.PASS;
        if (player instanceof ServerPlayer p) {
            p.getCooldowns().addCooldown(s.getItem(), 20);
            for (int i = -2; i <= 2; i++) for (int d = 0; d < (Math.abs(i) == 2 ? 1 : 2); d++) {
                BlockPos at = mid.relative(p.getDirection().getClockWise(), i).below(d);
                BlockState b = level.getBlockState(at);
                if (Shape.plainBlock(level, at, b) && b.getDestroySpeed(level, at) <= 3 && !GearSystem.careful(p, at)) Dig.also(p, at);
            }
            Fx.sound(level, Vec3.atCenterOf(mid), Sounds.get("sfx.dig"), .8f, .9f);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Whether somebody stands in a hole two deep, where cannonballs fly over. */
    static boolean sheltered(LivingEntity e) {
        Level level = e.level();
        BlockPos head = e.blockPosition().above();
        for (Direction d : new Direction[]{Direction.NORTH, Direction.EAST}) if (level.getBlockState(head.relative(d)).isCollisionShapeFullBlock(level, head.relative(d)) && level.getBlockState(head.relative(d.getOpposite())).isCollisionShapeFullBlock(level, head.relative(d.getOpposite()))) return true;
        return false;
    }

    // ---- in the air

    /** A tool in one hand, blocks in the other, nothing in sight: the block hangs three steps ahead. */
    private static InteractionResultHolder<ItemStack> air(Player p, Level level, InteractionHand hand) {
        ItemStack s = p.getItemInHand(hand);
        ItemStack tool = p.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        if (!(s.getItem() instanceof BlockItem b) || p.isSpectator() || !ToolSteps.has(tool, "borrowed_moon", 3) || p.pick(p.blockInteractionRange(), 1, false).getType() != HitResult.Type.MISS) return InteractionResultHolder.pass(s);
        BlockPos at = BlockPos.containing(p.getEyePosition().add(p.getLookAngle().scale(3)));
        if (!level.getBlockState(at).canBeReplaced() || !level.mayInteract(p, at)) return InteractionResultHolder.pass(s);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(at), p.getDirection().getOpposite(), at, false);
        // Whoever protects a place hears of it as of any other click.
        InteractionResult said = UseBlockCallback.EVENT.invoker().interact(p, level, hand, hit);
        return new InteractionResultHolder<>(said != InteractionResult.PASS ? said : b.place(new BlockPlaceContext(p, hand, s, hit)), s);
    }

    // ---- both sides of the dream

    /** How far apart the two sides of this world lie, 0 where there is only one. */
    private static int apart(Level level) {
        return Worldkeepers.ns(level).equals(DREAM) ? WorldSystem.mirror(DREAM) : 0;
    }

    static boolean dream(Level level, BlockPos pos) {
        return apart(level) > 0 && pos.getX() > apart(level) / 2;
    }

    private static void listen(ServerPlayer p, Now n) {
        ServerLevel level = p.serverLevel();
        int apart = apart(level), r = 8;
        if (apart == 0) {
            n.near = null;
            return;
        }
        int shift = dream(level, p.blockPosition()) ? -apart : apart;
        if (p.tickCount % 20 == 0) {
            BlockPos there = p.blockPosition().offset(shift, 0, 0);
            ChunkPos c = new ChunkPos(there);
            if (p.tickCount % 100 == 0) level.getChunkSource().addRegionTicket(TicketType.PORTAL, c, 1, c.getWorldPosition());
            n.near = null;
            for (BlockPos b : BlockPos.withinManhattan(there, r, r, r)) {
                if (!level.isLoaded(b)) continue;
                BlockState s = level.getBlockState(b), here = level.getBlockState(b.offset(-shift, 0, 0));
                if (!(Shape.ore(s) && !Shape.ore(here) || Shape.chest(s) && !Shape.chest(here))) continue;
                n.near = b.offset(-shift, 0, 0);
                break;
            }
        }
        if (n.near == null) return;
        double far = Math.sqrt(n.near.distToCenterSqr(p.position()));
        if (p.tickCount % (far < 4 ? 10 : far < 7 ? 20 : 40) == 0) p.playNotifySound(Sounds.get("sfx.bell_small"), SoundSource.PLAYERS, .25f, (float) Math.max(.9, 1.9 - far * .08));
    }

    /** Only loaded with the mod that asks. */
    private static final class Veins {
        static void init() {
            me.lucko.fabric.api.permissions.v0.PermissionCheckEvent.EVENT.register((who, what) -> !what.equals("veinminer.use") ? net.fabricmc.fabric.api.util.TriState.DEFAULT
                    : net.fabricmc.fabric.api.util.TriState.of(who instanceof net.minecraft.commands.CommandSourceStack c && c.getEntity() instanceof ServerPlayer p && Dig.veins(p, p.getMainHandItem())));
        }
    }
}
