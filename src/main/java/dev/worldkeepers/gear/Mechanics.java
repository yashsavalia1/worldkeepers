package dev.worldkeepers.gear;

import dev.worldkeepers.block.BlockSystem;
import dev.worldkeepers.combat.Blows;
import dev.worldkeepers.combat.CombatSystem;
import dev.worldkeepers.combat.Vis;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** One class per world. */
final class Mechanics {
    private Mechanics() {}

    static Mechanic create(String id, int color) {
        return switch (id) {
            case "clock" -> new Clock(color);
            case "swap" -> new Swap(color);
            case "ember" -> new Ember(color);
            case "tread" -> new Tread(color);
            case "dream" -> new Dream(color);
            case "bone" -> new Bone(color);
            case "moon" -> new Moon(color);
            case "plate" -> new Plate(color);
            case "seraph" -> new Seraph(color);
            case "state" -> new State(color);
            case "every" -> new Every(color);
            default -> {
                dev.worldkeepers.Worldkeepers.LOG.error("Unknown tool mechanic {}", id);
                yield new Mechanic(color);
            }
        };
    }

    static void say(ServerPlayer p, String text) {
        p.displayClientMessage(Component.literal(text), true);
    }

    static boolean silk(ServerPlayer p, ItemStack s) {
        return EnchantmentHelper.getItemEnchantmentLevel(p.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.SILK_TOUCH), s) > 0;
    }

    static boolean cooling(ServerPlayer p, ItemStack s, int ticks) {
        if (p.getCooldowns().isOnCooldown(s.getItem())) return true;
        p.getCooldowns().addCooldown(s.getItem(), ticks);
        return false;
    }

    /** Straight into the bag, with a thread of light so that one sees where it went. What does not fit stays where it was. */
    static List<ItemStack> fetch(ServerPlayer p, BlockPos pos, List<ItemStack> drops, int color) {
        List<ItemStack> left = new ArrayList<>();
        boolean got = false;
        for (ItemStack d : drops) {
            ItemStack rest = d.copy();
            got |= p.getInventory().add(rest);
            if (!rest.isEmpty()) left.add(rest);
        }
        if (got && p.getRandom().nextInt(3) == 0) {
            Vec3 at = Vec3.atCenterOf(pos), to = p.position().add(0, 1, 0);
            Vis.beam(p.serverLevel(), at, to, .05f, color, 5);
            Fx.sound(p.level(), p.position(), SoundEvents.ITEM_PICKUP, .15f, 1.4f + p.getRandom().nextFloat() * .5f);
        }
        return left;
    }

    // ---- Afterbrass: takes it back

    static final class Clock extends Mechanic {
        private record Moment(ServerLevel level, BlockPos pos, BlockState state, List<ItemStack> drops) {}

        private final Map<UUID, Deque<Moment>> past = new HashMap<>();
        /** What has been taken back once stays broken the next time. */
        private final Map<UUID, Set<BlockPos>> asked = new HashMap<>();
        private final Map<UUID, List<ItemStack>> last = new HashMap<>();

        Clock(int color) {
            super(color);
        }

        @Override
        String step(int tier) {
            return "Takes back " + 10 * Math.max(1, tier) + " blocks.";
        }

        static int most(ItemStack s) {
            return 10 * Math.max(1, CombatSystem.tier(s));
        }

        @Override
        List<ItemStack> drops(ServerPlayer p, ItemStack s, BlockState state, BlockPos pos, List<ItemStack> drops) {
            last.put(p.getUUID(), drops.stream().map(ItemStack::copy).toList());
            return drops;
        }

        @Override
        void broke(ServerPlayer p, ItemStack s, BlockState state, BlockPos pos, boolean first) {
            // The game hands out the drops after this, so the moment is written down at the end of the tick.
            if (Shape.def(state) == null && state.hasBlockEntity() || p.isCreative()) return;
            ServerLevel level = p.serverLevel();
            UUID id = p.getUUID();
            last.remove(first ? id : null);
            Runnable write = () -> {
                if (asked.containsKey(id) && asked.get(id).remove(pos)) return;
                Deque<Moment> m = past.computeIfAbsent(id, k -> new ArrayDeque<>());
                m.addLast(new Moment(level, pos, state, last.getOrDefault(id, List.of())));
                last.remove(id);
                while (m.size() > most(s)) m.removeFirst();
            };
            if (first) pending.put(id, write);
            else write.run();
        }

        private final Map<UUID, Runnable> pending = new HashMap<>();

        /** Before anything else digs in this tick. */
        void write() {
            pending.values().forEach(Runnable::run);
            pending.clear();
        }

        @Override
        boolean use(ServerPlayer p, ItemStack s, BlockPos at, Direction face) {
            Deque<Moment> m = past.getOrDefault(p.getUUID(), new ArrayDeque<>());
            if (m.isEmpty()) {
                say(p, "Nothing to take back. Dig something first.");
                return false;
            }
            if (cooling(p, s, 30)) return false;
            int n = m.size();
            Fx.sound(p.level(), p.position(), Sounds.get("sfx.clock_strike"), .5f, 1.5f);
            Blows.repeat(p, n, n > 20 ? 1 : 2, (now, i) -> {
                Moment x = m.pollLast();
                if (x == null || x.level != now.serverLevel() || !x.pos.closerToCenterThan(now.position(), 48)) return;
                if (!x.level.getBlockState(x.pos).canBeReplaced() || !x.level.mayInteract(now, x.pos) || !x.level.getEntitiesOfClass(LivingEntity.class, new AABB(x.pos)).isEmpty() || !repay(now, x)) return;
                x.level.setBlock(x.pos, x.state, 3);
                asked.computeIfAbsent(now.getUUID(), k -> new HashSet<>()).add(x.pos);
                Fx.sound(x.level, Vec3.atCenterOf(x.pos), x.state.getSoundType().getPlaceSound(), .8f, Math.max(.6f, 1.6f - i * .04f));
                x.level.sendParticles(ParticleTypes.REVERSE_PORTAL, x.pos.getX() + .5, x.pos.getY() + .5, x.pos.getZ() + .5, 10, .3, .3, .3, .02);
            });
            return true;
        }

        /** Time wants back what it gave. */
        private boolean repay(ServerPlayer p, Moment m) {
            List<ItemStack> need = new ArrayList<>();
            for (ItemStack d : m.drops) if (!d.isEmpty()) need.add(d.copy());
            List<ItemEntity> lying = m.level.getEntitiesOfClass(ItemEntity.class, new AABB(m.pos).inflate(5));
            for (boolean real : new boolean[]{false, true}) for (ItemStack n : need) {
                int left = n.getCount();
                for (ItemEntity e : lying) if (left > 0 && e.isAlive() && ItemStack.isSameItemSameComponents(e.getItem(), n)) {
                    int take = Math.min(left, e.getItem().getCount());
                    left -= take;
                    if (real) {
                        ItemStack rest = e.getItem().copyWithCount(e.getItem().getCount() - take);
                        if (rest.isEmpty()) e.discard();
                        else e.setItem(rest);
                    }
                }
                // The other hand too: what is dug is stacked there first.
                for (int k = 0; k < p.getInventory().getContainerSize(); k++) {
                    ItemStack i = p.getInventory().getItem(k);
                    if (left <= 0 || !ItemStack.isSameItemSameComponents(i, n)) continue;
                    int take = Math.min(left, i.getCount());
                    left -= take;
                    if (real) i.shrink(take);
                }
                if (!real && left > 0) {
                    say(p, "Time wants back what it gave: " + n.getHoverName().getString());
                    return false;
                }
            }
            return true;
        }
    }

    // ---- Tacksteel: puts something else in its place

    static final class Swap extends Mechanic {
        Swap(int color) {
            super(color);
        }

        @Override
        String step(int tier) {
            return tier < 3 ? "Fills from your other hand." : tier < 5 ? "Fills from your whole bag." : "Fills from your whole bag, and what it digs goes in there.";
        }

        @Override
        List<ItemStack> drops(ServerPlayer p, ItemStack s, BlockState state, BlockPos pos, List<ItemStack> drops) {
            return CombatSystem.tier(s) >= 5 ? fetch(p, pos, drops, color) : drops;
        }

        @Override
        void broke(ServerPlayer p, ItemStack s, BlockState state, BlockPos pos, boolean first) {
            ItemStack off = p.getOffhandItem();
            if (!(off.getItem() instanceof BlockItem b) || b.getBlock() == state.getBlock() || !b.getBlock().defaultBlockState().isCollisionShapeFullBlock(p.level(), pos)) return;
            var hit = new BlockHitResult(Vec3.atCenterOf(pos), p.getDirection().getOpposite(), pos, false);
            ServerLevel level = p.serverLevel();
            Runnable put = () -> {
                if (p.serverLevel() != level || !p.isAlive() || p.hasDisconnected() || !level.isLoaded(pos)) return;
                if (p.getOffhandItem().isEmpty() && CombatSystem.tier(s) >= 3) for (int i = 0; i < p.getInventory().items.size(); i++) if (p.getInventory().items.get(i).is(b)) {
                    p.setItemInHand(InteractionHand.OFF_HAND, p.getInventory().items.get(i));
                    p.getInventory().items.set(i, ItemStack.EMPTY);
                    break;
                }
                if (p.getOffhandItem().getItem() == b && p.level().getBlockState(pos).canBeReplaced() && b.place(new BlockPlaceContext(p, InteractionHand.OFF_HAND, p.getOffhandItem(), hit)).consumesAction())
                    p.serverLevel().sendParticles(ParticleTypes.WAX_OFF, pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, 4, .4, .4, .4, 0);
            };
            // After the drops are out, else the new block would hide them.
            Sched.in(1, put);
        }

        @Override
        boolean use(ServerPlayer p, ItemStack s, BlockPos pos, Direction face) {
            if (pos == null) return false;
            Item want = p.level().getBlockState(pos).getBlock().asItem();
            for (int i = 0; i < p.getInventory().items.size(); i++) {
                ItemStack have = p.getInventory().items.get(i);
                if (have.isEmpty() || !have.is(want)) continue;
                p.getInventory().items.set(i, p.getOffhandItem());
                p.setItemInHand(InteractionHand.OFF_HAND, have);
                say(p, "Next: " + have.getHoverName().getString());
                Fx.sound(p.level(), p.position(), Sounds.get("sfx.click"), .7f, 1.4f);
                return true;
            }
            say(p, "You carry none of these.");
            return false;
        }
    }

    // ---- Embersteel: comes out finished, and leaves a light

    static final class Ember extends Mechanic {
        private final Map<UUID, BlockPos> last = new HashMap<>();

        Ember(int color) {
            super(color);
        }

        @Override
        String step(int tier) {
            return "Ore gives a second piece " + chance(tier) + " times in a hundred.";
        }

        static int chance(int tier) {
            return 5 * tier;
        }

        static boolean lit(ItemStack s) {
            return s.getOrDefault(GearSystem.MODE, 0) == 0;
        }

        @Override
        List<ItemStack> drops(ServerPlayer p, ItemStack s, BlockState state, BlockPos pos, List<ItemStack> drops) {
            if (!lit(s) || Shape.log(state) || silk(p, s)) return drops;
            List<ItemStack> out = new ArrayList<>();
            boolean hot = false;
            for (ItemStack d : drops) {
                ItemStack done = p.level().getRecipeManager().getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(d), p.level()).map(r -> r.value().getResultItem(p.registryAccess())).orElse(ItemStack.EMPTY);
                hot |= !done.isEmpty();
                int more = !done.isEmpty() && Shape.ore(state) && p.getRandom().nextInt(100) < chance(CombatSystem.tier(s)) ? 1 : 0;
                out.add(done.isEmpty() ? d : done.copyWithCount(Math.min(done.getMaxStackSize(), done.getCount() * d.getCount() + more)));
            }
            if (hot) {
                p.serverLevel().sendParticles(ParticleTypes.FLAME, pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, 5, .3, .3, .3, .03);
                if (Shape.ore(state)) p.serverLevel().sendParticles(ParticleTypes.LAVA, pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, 2, .2, .2, .2, 0);
                Fx.sound(p.level(), Vec3.atCenterOf(pos), SoundEvents.FIRECHARGE_USE, .12f, 1.8f);
            }
            return out;
        }

        @Override
        void broke(ServerPlayer p, ItemStack s, BlockState state, BlockPos pos, boolean first) {
            if (!first || !lit(s)) return;
            BlockPos old = last.get(p.getUUID());
            if (old != null && old.closerThan(pos, 6)) return;
            ServerLevel level = p.serverLevel();
            Sched.in(6, () -> {
                if (p.serverLevel() != level || !p.isAlive() || p.hasDisconnected() || !level.isLoaded(pos)) return;
                BlockPos at = pos;
                for (int i = 0; i < 4 && p.level().getBlockState(at.below()).isAir(); i++) at = at.below();
                Block spark = BuiltInRegistries.BLOCK.get(GearSystem.id("ember_spark"));
                if (!p.level().getBlockState(at).isAir() || !p.level().getBlockState(at.below()).isFaceSturdy(p.level(), at.below(), Direction.UP) || p.level().getBrightness(LightLayer.BLOCK, at) > 5 || p.level().getBrightness(LightLayer.SKY, at) > 7 || !p.serverLevel().mayInteract(p, at)) return;
                last.put(p.getUUID(), at);
                p.serverLevel().setBlock(at, spark.defaultBlockState(), 3);
                p.serverLevel().sendParticles(ParticleTypes.SMALL_FLAME, at.getX() + .5, at.getY() + .4, at.getZ() + .5, 12, .15, .15, .15, .02);
                Fx.sound(p.level(), Vec3.atCenterOf(at), SoundEvents.CANDLE_AMBIENT, 1, .8f);
            });
        }

        @Override
        boolean use(ServerPlayer p, ItemStack s, BlockPos pos, Direction face) {
            boolean now = !lit(s);
            s.set(GearSystem.MODE, now ? 0 : 1);
            Fx.sound(p.level(), p.position(), now ? SoundEvents.FLINTANDSTEEL_USE : SoundEvents.FIRE_EXTINGUISH, .6f, 1.2f);
            say(p, now ? "Hot. Everything comes out finished." : "Cold. Everything comes out as it was.");
            return true;
        }

        @Override
        String word(ItemStack s) {
            return lit(s) ? "" : "It is out. Right click lights it.";
        }
    }

    // ---- Treadwool: digs while one runs

    static final class Tread extends Mechanic {
        private final Map<UUID, float[]> runs = new HashMap<>();

        Tread(int color) {
            super(color);
        }

        @Override
        String step(int tier) {
            return (tier < 4 ? "The tunnel is 1 wide, 2 high" : "The tunnel is 3 wide, 3 high") + (tier < 6 ? "." : ", through anything.");
        }

        @Override
        List<ItemStack> drops(ServerPlayer p, ItemStack s, BlockState state, BlockPos pos, List<ItemStack> drops) {
            return fetch(p, pos, drops, color);
        }

        @Override
        void held(ServerPlayer p, ItemStack s) {
            // steps so far, saved up strength, ticks since the last step
            float[] r = runs.computeIfAbsent(p.getUUID(), k -> new float[3]);
            if (p.isSprinting() && !p.isShiftKeyDown() && !p.isInWater() && !p.getAbilities().flying) r[2] = 0;
            else r[2]++;
            if (r[2] > 8 || ToolItem.blunt(s)) {
                r[0] = r[1] = 0;
                return;
            }
            int tier = Math.clamp(CombatSystem.tier(s), 0, 6);
            if (ToolItem.of(s).kind == ToolItem.Kind.HOE) {
                int side = 1 + tier / 3;
                for (BlockPos at : BlockPos.betweenClosed(p.getOnPos().offset(-side, 0, -side), p.getOnPos().offset(side, 0, side)))
                    if (!GearSystem.careful(p, at) && p.serverLevel().mayInteract(p, at)) ToolItem.Kind.HOE.twin.useOn(new net.minecraft.world.item.context.UseOnContext(p.level(), p, InteractionHand.MAIN_HAND, s, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at.immutable(), false)));
                return;
            }
            if (++r[0] < 12) return;
            r[1] = Math.min(24, r[1] + 1);
            Vec3i[] b = Shape.basis(p, p.getDirection().getOpposite());
            BlockPos feet = p.blockPosition();
            int wide = tier >= 4 ? 1 : 0, high = tier >= 4 ? 3 : 2, done = 0;
            // Looking up or down makes stairs.
            int climb = p.getXRot() < -25 ? 1 : p.getXRot() > 35 ? -1 : 0;
            for (int d = 1; d <= 3; d++) for (int u = 0; u < high + (climb != 0 ? 1 : 0); u++) for (int x = -wide; x <= wide; x++) {
                BlockPos at = Shape.at(feet, b, x, u + climb * d, d);
                if (!Shape.fits(p, s, at, tier < 6 ? 6 : 60) || GearSystem.careful(p, at)) continue;
                float cost = Math.max(.15f, p.level().getBlockState(at).getDestroySpeed(p.level(), at) * 7.5f / s.getDestroySpeed(p.level().getBlockState(at)));
                if (r[1] < cost) return;
                r[1] -= cost;
                if (Dig.one(p, s, at, false) && ++done % 2 == 0) ToolItem.wear(p, s, 1);
            }
            if (done > 0 && r[0] % 20 < 2) Fx.shake(p.serverLevel(), p.position(), 6, .15f, 4);
            if (done > 0 && r[0] >= 12 && r[0] < 13) Blows.say(p, p.getEyePosition().add(p.getLookAngle().scale(2)), "OFF WE GO", color, .8f);
        }
    }

    // ---- Dreamweave: the wall looks away for a moment

    static final class Dream extends Mechanic {
        Dream(int color) {
            super(color);
        }

        @Override
        String step(int tier) {
            return "The corridor is " + length(tier) + " deep.";
        }

        static int length(int tier) {
            return 4 + 3 * tier;
        }

        @Override
        boolean use(ServerPlayer p, ItemStack s, BlockPos pos, Direction face) {
            if (pos == null) return false;
            Direction in = face.getOpposite();
            int tier = CombatSystem.tier(s), deep = 0;
            BlockPos start = in.getAxis().isHorizontal() && pos.getY() > p.blockPosition().getY() ? pos.atY(p.blockPosition().getY()) : pos;
            List<BlockPos> way = new ArrayList<>();
            for (int d = 0; d < length(tier); d++) {
                BlockPos a = start.relative(in, d);
                List<BlockPos> row = in.getAxis().isHorizontal() ? List.of(a, a.above()) : List.of(a);
                if (row.stream().allMatch(b -> p.level().getBlockState(b).getCollisionShape(p.level(), b).isEmpty())) break;
                boolean open = true;
                for (BlockPos b : row) {
                    BlockState st = p.level().getBlockState(b);
                    if (st.isAir()) continue;
                    if (!Shape.plainBlock(p.level(), b, st) || st.getDestroySpeed(p.level(), b) > 60 || !p.serverLevel().mayInteract(p, b) || GearSystem.careful(p, b)) open = false;
                    else if (!Shape.ore(st)) way.add(b);
                }
                if (!open) break;
                deep++;
            }
            if (deep == 0 || way.isEmpty()) {
                say(p, "This one is wide awake.");
                return false;
            }
            if (cooling(p, s, Math.max(60, 200 - tier * 20))) return false;
            ServerLevel level = p.serverLevel();
            Asleep a = Asleep.of(level);
            int stay = 120 + deep * 8;
            for (int i = 0; i < way.size(); i++) {
                BlockPos b = way.get(i);
                int n = i;
                BlockState expected = level.getBlockState(b);
                Sched.in(1 + n / 2, () -> {
                    if (level.isLoaded(b) && level.getBlockState(b) == expected) a.put(level, b, stay);
                });
            }
            Fx.sound(p.level(), Vec3.atCenterOf(pos), SoundEvents.AMETHYST_BLOCK_RESONATE, 1, .6f);
            Fx.sound(p.level(), Vec3.atCenterOf(pos), SoundEvents.CHERRY_LEAVES_BREAK, 1, .6f);
            Blows.say(p, Vec3.atCenterOf(pos).add(Vec3.atLowerCornerOf(face.getNormal())), "zzz", color, 1);
            ToolItem.wear(p, s, 3);
            return true;
        }
    }

    // ---- Giantiron: grows back

    static final class Bone extends Mechanic {
        Bone(int color) {
            super(color);
        }

        static int bud(int tier) {
            return Math.min(97, 25 + 12 * tier);
        }

        @Override
        String step(int tier) {
            return "Veins of up to " + 16 * Math.max(1, tier) + ", and " + bud(tier) + " of 100 holes grow back.";
        }

        @Override
        boolean use(ServerPlayer p, ItemStack s, BlockPos pos, Direction face) {
            if (pos == null || ToolItem.of(s).kind != ToolItem.Kind.HOE || cooling(p, s, Math.max(20, 120 - 15 * CombatSystem.tier(s)))) return false;
            int r = 1 + CombatSystem.tier(s) / 2, n = 0;
            ServerLevel level = p.serverLevel();
            for (BlockPos at : BlockPos.betweenClosed(pos.offset(-r, -1, -r), pos.offset(r, 1, r))) {
                BlockState st = level.getBlockState(at);
                if (!(st.getBlock() instanceof net.minecraft.world.level.block.BonemealableBlock b) || st.is(Blocks.GRASS_BLOCK) || !b.isValidBonemealTarget(level, at, st) || !level.mayInteract(p, at)) continue;
                b.performBonemeal(level, level.random, at.immutable(), st);
                level.levelEvent(1505, at.immutable(), 6);
                n++;
            }
            if (n > 0) Fx.sound(level, Vec3.atCenterOf(pos), SoundEvents.BONE_MEAL_USE, 1, .8f);
            ToolItem.wear(p, s, 2);
            return n > 0;
        }

        @Override
        List<BlockPos> more(Player p, ItemStack s, BlockPos pos, Direction face, int tier) {
            BlockState st = p.level().getBlockState(pos);
            return ToolItem.of(s).kind == ToolItem.Kind.PICKAXE && Shape.ore(st) ? Shape.vein(p.level(), pos, 16 * Math.max(1, tier)) : super.more(p, s, pos, face, tier);
        }

        @Override
        List<ItemStack> drops(ServerPlayer p, ItemStack s, BlockState state, BlockPos pos, List<ItemStack> drops) {
            ToolItem t = ToolItem.of(s);
            if (t.kind == ToolItem.Kind.PICKAXE && Shape.ore(state) && !silk(p, s) && !drops.isEmpty()) {
                ItemStack seed = drops.getFirst().copyWithCount(1);
                ServerLevel level = p.serverLevel();
                if (p.getRandom().nextInt(100) < bud(CombatSystem.tier(s))) Sched.in(30 + p.getRandom().nextInt(40), () -> Bud.plant(level, pos, seed));
            }
            if (t.kind == ToolItem.Kind.SHOVEL && p.getRandom().nextInt(Math.max(5, 18 - 2 * CombatSystem.tier(s))) == 0) {
                List<ItemStack> found = BlockSystem.loot(p.serverLevel(), "toolbox:dug_up", p.getLuck());
                Fx.sound(p.level(), Vec3.atCenterOf(pos), Sounds.get("sfx.secret"), .35f, 1.5f);
                p.serverLevel().sendParticles(ParticleTypes.WAX_ON, pos.getX() + .5, pos.getY() + .7, pos.getZ() + .5, 8, .3, .2, .3, 0);
                List<ItemStack> out = new ArrayList<>(drops);
                out.addAll(found);
                return out;
            }
            return drops;
        }

        @Override
        void broke(ServerPlayer p, ItemStack s, BlockState state, BlockPos pos, boolean first) {
            if (!first || ToolItem.of(s).kind != ToolItem.Kind.AXE || !Shape.log(state)) return;
            ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
            Block young = BuiltInRegistries.BLOCK.get(id.withPath(id.getPath().replace("stripped_", "").replace("_log", "_sapling").replace("_wood", "_sapling")));
            ServerLevel level = p.serverLevel();
            if (!(young instanceof SaplingBlock sapling)) return;
            Sched.in(50, () -> {
                BlockPos at = pos;
                while (at.getY() > pos.getY() - 3 && level.getBlockState(at.below()).isAir()) at = at.below();
                if (!level.isLoaded(at) || !level.getBlockState(at).canBeReplaced() || !sapling.defaultBlockState().canSurvive(level, at)) return;
                BlockPos root = at;
                level.setBlock(root, sapling.defaultBlockState(), 3);
                level.levelEvent(1505, root, 15);
                Sched.in(200, () -> {
                    for (int i = 0; i < 3 && level.isLoaded(root) && level.getBlockState(root).is(sapling); i++) sapling.advanceTree(level, root, level.getBlockState(root), level.random);
                    level.levelEvent(1505, root, 30);
                    Fx.sound(level, Vec3.atCenterOf(root), SoundEvents.BONE_MEAL_USE, 1, .7f);
                });
            });
        }
    }

    // ---- Staple iron: weight is a matter of opinion

    static final class Moon extends Mechanic {
        /** What hangs over the player: a picture of the blocks written on the tool. */
        private static final class Load {
            final List<Display.BlockDisplay> shown = new ArrayList<>();
            final List<Vec3> at = new ArrayList<>();
            List<String> cargo;
            Vec3 mid;
            long seen;
        }

        /** Blocks within the square root of the tier. */
        private static final int[] LUMP = {7, 7, 19, 27, 33, 57, 81};
        private final Map<UUID, Load> loads = new HashMap<>();

        Moon(int color) {
            super(color);
        }

        @Override
        String step(int tier) {
            return "Lifts " + LUMP[Math.clamp(tier, 0, 6)] + " blocks.";
        }

        @Override
        List<ItemStack> drops(ServerPlayer p, ItemStack s, BlockState state, BlockPos pos, List<ItemStack> drops) {
            return fetch(p, pos, drops, color);
        }

        static List<String> cargo(ItemStack s) {
            return s.getOrDefault(GearSystem.CARGO, List.of());
        }

        @Override
        String word(ItemStack s) {
            return cargo(s).isEmpty() ? "" : "Holds " + cargo(s).size() + " weightless blocks.";
        }

        private static BlockState state(ServerPlayer p, String text) {
            try {
                return net.minecraft.commands.arguments.blocks.BlockStateParser.parseForBlock(p.registryAccess().lookupOrThrow(Registries.BLOCK), text.substring(text.indexOf('|') + 1), false).blockState();
            } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
                return Blocks.AIR.defaultBlockState();
            }
        }

        private static Vec3 offset(String text) {
            String[] n = text.substring(0, text.indexOf('|')).split(",");
            return new Vec3(Integer.parseInt(n[0]), Integer.parseInt(n[1]), Integer.parseInt(n[2]));
        }

        @Override
        boolean use(ServerPlayer p, ItemStack s, BlockPos pos, Direction face) {
            if (!cargo(s).isEmpty()) {
                throwIt(p, s);
                return true;
            }
            if (pos == null) {
                HitResult hit = p.pick(10, 1, false);
                if (!(hit instanceof BlockHitResult b) || hit.getType() == HitResult.Type.MISS) return false;
                pos = b.getBlockPos();
                face = b.getDirection();
            }
            if (cooling(p, s, 12)) return false;
            int tier = Math.clamp(CombatSystem.tier(s), 1, 6), r = tier >= 4 ? 2 : 1;
            BlockPos mid = pos.relative(face.getOpposite(), r);
            List<String> got = new ArrayList<>();
            ServerLevel level = p.serverLevel();
            if (!GearSystem.careful(p, pos)) for (BlockPos b : BlockPos.betweenClosed(mid.offset(-r, -r, -r), mid.offset(r, r, r))) {
                BlockState st = level.getBlockState(b);
                if (b.distSqr(mid) > tier || !Shape.plainBlock(level, b, st) || !st.isCollisionShapeFullBlock(level, b) || st.getDestroySpeed(level, b) > 10 || !level.mayInteract(p, b) || GearSystem.careful(p, b) || p.getOnPos().equals(b)) continue;
                if (!net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.BEFORE.invoker().beforeBlockBreak(level, p, b, st, null)) continue;
                got.add((b.getX() - mid.getX()) + "," + (b.getY() - mid.getY()) + "," + (b.getZ() - mid.getZ()) + "|" + net.minecraft.commands.arguments.blocks.BlockStateParser.serialize(st));
                level.setBlock(b.immutable(), Blocks.AIR.defaultBlockState(), 3);
            }
            if (got.isEmpty()) {
                say(p, "It will not let go.");
                return false;
            }
            s.set(GearSystem.CARGO, List.copyOf(got));
            Load l = show(p, s, Vec3.atCenterOf(mid));
            loads.put(p.getUUID(), l);
            Fx.sound(level, l.mid, SoundEvents.BEACON_ACTIVATE, .7f, 1.7f);
            level.sendParticles(ParticleTypes.END_ROD, l.mid.x, l.mid.y, l.mid.z, 20, 1, 1, 1, .03);
            ToolItem.wear(p, s, 2);
            return true;
        }

        private Load show(ServerPlayer p, ItemStack s, Vec3 mid) {
            Load l = new Load();
            l.cargo = cargo(s);
            l.mid = mid;
            for (String c : l.cargo) {
                Display.BlockDisplay d = new Display.BlockDisplay(EntityType.BLOCK_DISPLAY, p.level());
                d.setBlockState(state(p, c));
                d.setPosRotInterpolationDuration(3);
                d.addTag(GearSystem.PROP);
                Vec3 o = offset(c);
                l.at.add(o);
                d.setPos(mid.add(o).subtract(.5, .5, .5));
                p.level().addFreshEntity(d);
                l.shown.add(d);
            }
            return l;
        }

        @Override
        void held(ServerPlayer p, ItemStack s) {
            Load l = loads.get(p.getUUID());
            if (cargo(s).isEmpty()) return;
            if (l == null || l.cargo != cargo(s) && !l.cargo.equals(cargo(s)) || l.shown.stream().anyMatch(Entity::isRemoved)) {
                drop(l);
                loads.put(p.getUUID(), l = show(p, s, p.getEyePosition().add(0, 3.5, 0)));
            }
            l.seen = p.level().getGameTime();
            // In front of the eyes if there is room, else over the head.
            HitResult wall = p.pick(7, 1, false);
            double far = wall.getType() == HitResult.Type.MISS ? 4.5 : Math.clamp(wall.getLocation().distanceTo(p.getEyePosition()) - 2.5, 0, 4.5);
            Vec3 want = p.getEyePosition().add(p.getLookAngle().scale(far)).add(0, 1.2 + (4.5 - far) * .4 + Math.sin(p.tickCount * .08) * .2, 0);
            l.mid = l.mid.lerp(want, .25);
            for (int i = 0; i < l.shown.size(); i++) {
                Vec3 o = l.at.get(i).scale(1.06).add(Math.sin(p.tickCount * .05 + i) * .04, Math.cos(p.tickCount * .06 + i * 2) * .05, 0);
                l.shown.get(i).setPos(l.mid.add(o).subtract(.5, .5, .5));
            }
        }

        /** Pictures without a player behind them go. The blocks are still written on the tool. */
        void sweep(net.minecraft.server.MinecraftServer server) {
            loads.entrySet().removeIf(e -> {
                ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
                Load l = e.getValue();
                if (p != null && !l.cargo.isEmpty() && p.isAlive() && p.level().getGameTime() - l.seen < 5 && l.shown.stream().allMatch(d -> d.level() == p.level())) return false;
                drop(l);
                return true;
            });
        }

        private static void drop(Load l) {
            if (l != null) l.shown.forEach(Entity::discard);
        }

        private void throwIt(ServerPlayer p, ItemStack s) {
            Load l = loads.remove(p.getUUID());
            if (l == null) l = show(p, s, p.getEyePosition().add(p.getLookAngle().scale(3)));
            Load load = l;
            List<BlockState> states = l.cargo.stream().map(c -> state(p, c)).toList();
            s.remove(GearSystem.CARGO);
            Vec3[] v = {p.getLookAngle().scale(1.3).add(0, .12, 0)};
            ServerLevel level = p.serverLevel();
            float damage = (float) Balance.weapon(CombatSystem.tier(s)) * (1.2f + states.size() * .05f);
            Fx.sound(level, l.mid, SoundEvents.WIND_CHARGE_THROW, 1, .6f);
            boolean[] over = {false};
            for (int i = 0; i < 80; i++) {
                int n = i;
                Sched.in(1 + i, () -> {
                    if (over[0]) return;
                    Vec3 next = load.mid.add(v[0]);
                    var hit = level.clip(new net.minecraft.world.level.ClipContext(load.mid, next.add(v[0].normalize()), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty()));
                    List<LivingEntity> met = p.serverLevel() == level ? Blows.around(p, load.mid, 1.8) : List.of();
                    if (hit.getType() != HitResult.Type.MISS || !met.isEmpty() || n == 79 || next.y < level.getMinBuildHeight()) {
                        over[0] = true;
                        land(p, level, load, states, damage);
                        return;
                    }
                    load.mid = next;
                    v[0] = v[0].add(0, -.045, 0).scale(.99);
                    for (int k = 0; k < load.shown.size(); k++) load.shown.get(k).setPos(next.add(load.at.get(k)).subtract(.5, .5, .5));
                });
            }
        }

        private void land(ServerPlayer p, ServerLevel level, Load l, List<BlockState> states, float damage) {
            drop(l);
            for (LivingEntity e : p.serverLevel() == level ? Blows.around(p, l.mid, 3.5) : List.<LivingEntity>of()) {
                Blows.hurt(p, e, damage);
                Blows.push(e, e.position().subtract(l.mid).normalize().scale(.7).add(0, .45, 0));
            }
            Fx.shake(level, l.mid, 20, 1.1f, 10);
            Fx.sound(level, l.mid, SoundEvents.MACE_SMASH_GROUND_HEAVY, 1, .8f);
            Vis.ring(level, l.mid, 3.5f, color, 12);
            Fx.popup(level, l.mid.add(0, 1.5, 0), "THUD", color, 1.3f);
            for (int i = 0; i < states.size(); i++) {
                BlockState st = states.get(i);
                BlockPos at = BlockPos.containing(l.mid.add(l.at.get(i)));
                for (int up = 0; up < 3 && !level.getBlockState(at).canBeReplaced(); up++) at = at.above();
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, st), at.getX() + .5, at.getY() + .5, at.getZ() + .5, 6, .3, .3, .3, .1);
                if (level.getBlockState(at).canBeReplaced() && !level.isOutsideBuildHeight(at) && level.getEntitiesOfClass(LivingEntity.class, new AABB(at)).isEmpty() && (p.isRemoved() || level.mayInteract(p, at))) level.setBlock(at, st, 3);
                else Block.popResource(level, BlockPos.containing(l.mid), new ItemStack(st.getBlock()));
            }
        }

        void clear() {
            loads.values().forEach(Moon::drop);
            loads.clear();
        }
    }

    // ---- Proofsteel: learns a shape

    static final class Plate extends Mechanic {
        private static final int[] MOST = {4, 6, 9, 14, 25, 36, 49};

        private record Lesson(BlockPos from, Vec3i[] basis, long at, List<Integer> cells) {}

        private final Map<UUID, Lesson> lessons = new HashMap<>();

        Plate(int color) {
            super(color);
        }

        @Override
        String step(int tier) {
            return "Learns shapes of " + MOST[Math.clamp(tier, 0, 6)] + " blocks.";
        }

        @Override
        List<ItemStack> drops(ServerPlayer p, ItemStack s, BlockState state, BlockPos pos, List<ItemStack> drops) {
            if (ToolItem.of(s).kind != ToolItem.Kind.AXE || !Shape.log(state) || silk(p, s)) return drops;
            return drops.stream().map(d -> {
                ItemStack planks = p.level().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, net.minecraft.world.item.crafting.CraftingInput.of(1, 1, List.of(d)), p.level()).map(r -> r.value().getResultItem(p.registryAccess())).orElse(ItemStack.EMPTY);
                return planks.isEmpty() || !planks.is(net.minecraft.tags.ItemTags.PLANKS) ? d : planks.copyWithCount(Math.min(64, planks.getCount() * d.getCount() * 3 / 2));
            }).toList();
        }

        @Override
        List<BlockPos> more(Player p, ItemStack s, BlockPos pos, Direction face, int tier) {
            List<Integer> cells = s.getOrDefault(GearSystem.PATTERN, List.of());
            if (cells.isEmpty() || Shape.log(p.level().getBlockState(pos)) || Shape.ore(p.level().getBlockState(pos))) return super.more(p, s, pos, face, tier);
            Vec3i[] b = Shape.basis(p, face);
            float hardest = p.level().getBlockState(pos).getDestroySpeed(p.level(), pos) + 1.6f;
            List<BlockPos> out = new ArrayList<>();
            for (int c : cells) {
                BlockPos at = Shape.at(pos, b, (c & 15) - 8, (c >> 4 & 15) - 8, (c >> 8 & 15) - 8);
                if (!at.equals(pos) && Shape.fits(p, s, at, hardest)) out.add(at);
            }
            return out;
        }

        void learn(ServerPlayer p, ItemStack s, BlockPos pos, Direction face, int tier) {
            Lesson l = lessons.get(p.getUUID());
            long now = p.level().getGameTime();
            if (l == null || now - l.at > 160 || !l.from.closerThan(pos, 7)) l = new Lesson(pos, Shape.basis(p, face), now, new ArrayList<>());
            BlockPos d = pos.subtract(l.from);
            int x = dot(d, l.basis[0]) + 8, y = dot(d, l.basis[1]) + 8, z = dot(d, l.basis[2]) + 8, cell = x | y << 4 | z << 8;
            if (Math.min(x, Math.min(y, z)) < 0 || Math.max(x, Math.max(y, z)) > 15 || l.cells.contains(cell)) return;
            if (l.cells.size() >= MOST[tier]) {
                say(p, "That is all it can remember: " + MOST[tier] + " blocks. The forge helps.");
                return;
            }
            l.cells.add(cell);
            lessons.put(p.getUUID(), new Lesson(l.from, l.basis, now, l.cells));
            s.set(GearSystem.PATTERN, List.copyOf(l.cells));
            say(p, l.cells.size() == 1 ? "Watching. Dig a shape while you crouch." : "Learned: " + l.cells.size() + " blocks. Stand up and swing.");
            Fx.sound(p.level(), p.position(), Sounds.get("sfx.stamp"), .5f, 1 + l.cells.size() * .05f);
        }

        private static int dot(BlockPos a, Vec3i b) {
            return a.getX() * b.getX() + a.getY() * b.getY() + a.getZ() * b.getZ();
        }

        @Override
        boolean use(ServerPlayer p, ItemStack s, BlockPos pos, Direction face) {
            if (s.getOrDefault(GearSystem.PATTERN, List.of()).isEmpty()) {
                say(p, "Crouch and dig a shape. It will do the same again.");
                return true;
            }
            s.remove(GearSystem.PATTERN);
            lessons.remove(p.getUUID());
            say(p, "Forgotten. Back to the plain square.");
            Fx.sound(p.level(), p.position(), Sounds.get("sfx.eraser"), .7f, 1.2f);
            return true;
        }

        @Override
        String word(ItemStack s) {
            int n = s.getOrDefault(GearSystem.PATTERN, List.of()).size();
            return n == 0 ? "" : "Knows a shape of " + n + " blocks. Right click to forget.";
        }
    }

    // ---- Bell Metal: rings near treasure, never wears out

    static final class Seraph extends Mechanic {
        private final Map<UUID, BlockPos> near = new HashMap<>();

        Seraph(int color) {
            super(color);
        }

        @Override
        String step(int tier) {
            return "Hears treasure " + (8 + 3 * tier) + " blocks away.";
        }

        @Override
        boolean eternal() {
            return true;
        }

        static boolean treasure(ServerLevel level, BlockPos b, BlockState s) {
            if (s.isAir()) return false;
            if (Shape.ore(s)) return true;
            var id = s.getBlock();
            return s.hasBlockEntity() && (id instanceof net.minecraft.world.level.block.ChestBlock || id instanceof net.minecraft.world.level.block.BarrelBlock || id instanceof net.minecraft.world.level.block.BrushableBlock || id instanceof net.minecraft.world.level.block.SpawnerBlock);
        }

        private static List<BlockPos> look(ServerPlayer p, int r) {
            List<BlockPos> out = new ArrayList<>();
            for (BlockPos b : BlockPos.withinManhattan(p.blockPosition().above(), r, r, r)) if (treasure(p.serverLevel(), b, p.level().getBlockState(b))) out.add(b.immutable());
            return out;
        }

        @Override
        void held(ServerPlayer p, ItemStack s) {
            if (p.tickCount % 20 == 0) {
                BlockPos found = null;
                for (BlockPos b : BlockPos.withinManhattan(p.blockPosition().above(), 10, 10, 10)) if (treasure(p.serverLevel(), b, p.level().getBlockState(b))) {
                    found = b.immutable();
                    break;
                }
                near.put(p.getUUID(), found);
            }
            BlockPos at = near.get(p.getUUID());
            if (at == null || p.isShiftKeyDown()) return;
            double d = Math.sqrt(at.distToCenterSqr(p.getEyePosition()));
            int every = d < 4 ? 10 : d < 7 ? 25 : 50;
            if (p.tickCount % every != 0) return;
            Fx.sound(p.level(), p.position(), Sounds.get("sfx.bell_small"), .16f, (float) (1.9 - d * .08));
            Vec3 to = Vec3.atCenterOf(at).subtract(p.getEyePosition()).normalize();
            Vec3 from = p.getEyePosition().add(to.scale(1.1));
            p.serverLevel().sendParticles(p, ParticleTypes.WAX_ON, false, from.x, from.y - .2, from.z, 3, .05, .05, .05, 0);
        }

        @Override
        boolean use(ServerPlayer p, ItemStack s, BlockPos pos, Direction face) {
            if (cooling(p, s, 160)) return false;
            List<BlockPos> all = look(p, 8 + 3 * CombatSystem.tier(s));
            Fx.sound(p.level(), p.position(), Sounds.get("sfx.bell"), .8f, 1.3f);
            Vis.ring(p.serverLevel(), p.position().add(0, .2, 0), 12, color, 16);
            Fx.send(p, new GearNet.Glimpse(all.size() > 200 ? all.subList(0, 200) : all, color, 140));
            say(p, all.isEmpty() ? "Silence. Nothing here." : all.size() + (all.size() == 1 ? " thing" : " things") + " worth digging for.");
            return true;
        }
    }

    // ---- Gilt Lead: has it done

    static final class State extends Mechanic {
        private static final String[] LINES = {"In triplicate.", "Not my department. Fine.", "Stamped.", "Mind the ceiling.", "I passed an exam for this.", "Next.", "Who dug this before me? Amateurs.", "That one was load-bearing. Probably.", "My mother thinks I work indoors."};
        private final Map<UUID, List<WkMob>> staff = new HashMap<>();

        State(int color) {
            super(color);
        }

        @Override
        String step(int tier) {
            return (2 + tier / 2) + " clerks, rooms " + (4 + tier) + " deep.";
        }

        @Override
        boolean use(ServerPlayer p, ItemStack s, BlockPos pos, Direction face) {
            List<WkMob> old = staff.getOrDefault(p.getUUID(), List.of());
            if (old.stream().anyMatch(Entity::isAlive)) {
                old.forEach(m -> home(m));
                say(p, "Dismissed. They bow and leave.");
                return true;
            }
            if (pos == null) return false;
            if (GearSystem.careful(p, pos)) {
                say(p, "They refuse. This belongs to somebody.");
                return false;
            }
            if (!Shape.fits(p, s, pos, 50)) return false;
            int tier = CombatSystem.tier(s);
            List<BlockPos> work = order(p, s, pos, face, tier);
            if (cooling(p, s, 60)) return false;
            Deque<BlockPos> left = new ArrayDeque<>(work);
            List<WkMob> team = new ArrayList<>();
            for (int i = 0; i < 2 + tier / 2; i++) {
                WkMob m = MobSystem.spawn(p.serverLevel(), "toolbox:clerk", pos.relative(face).offset(i % 2, 0, 0).atY(Math.max(pos.getY(), p.blockPosition().getY())));
                if (m == null) return false;
                m.addTag(GearSystem.PROP);
                m.addTag(GearSystem.PROP + "_old");
                m.setInvulnerable(true);
                team.add(m);
                p.serverLevel().sendParticles(ParticleTypes.POOF, m.getX(), m.getY() + .4, m.getZ(), 8, .2, .2, .2, .02);
            }
            staff.put(p.getUUID(), team);
            Fx.sound(p.level(), Vec3.atCenterOf(pos), Sounds.get("sfx.bell_small"), .8f, 1.2f);
            team.getFirst().say("You rang?");
            for (int i = 0; i < team.size(); i++) clerk(p, s, team.get(i), left, i * 4 + 14, new int[1]);
            return true;
        }

        private static List<BlockPos> order(ServerPlayer p, ItemStack s, BlockPos pos, Direction face, int tier) {
            BlockState st = p.level().getBlockState(pos);
            if (Shape.log(st) || Shape.ore(st)) {
                List<BlockPos> out = new ArrayList<>(List.of(pos));
                out.addAll(Shape.log(st) ? Shape.tree(p.level(), pos, 600) : Shape.vein(p.level(), pos, 160));
                return out;
            }
            // A room: as wide as five, as high as three, as deep as the tier.
            Vec3i[] b = Shape.basis(p, face);
            List<BlockPos> out = new ArrayList<>();
            int deep = face.getAxis().isVertical() ? 3 : 4 + tier, low = face.getAxis().isVertical() ? -2 : Math.min(0, Math.max(p.blockPosition().getY() - pos.getY(), -2)), high = face.getAxis().isVertical() ? 5 : 3 + (tier >= 6 ? 1 : 0);
            for (int d = 0; d < deep; d++) for (int u = low + high - 1; u >= low; u--) for (int r = -2; r <= 2; r++) {
                BlockPos at = Shape.at(pos, b, r, u, d);
                if (Shape.fits(p, s, at, st.getDestroySpeed(p.level(), pos) + 2)) out.add(at);
            }
            return out;
        }

        private void clerk(ServerPlayer p, ItemStack s, WkMob m, Deque<BlockPos> left, int wait, int[] tried) {
            Sched.in(wait, () -> {
                if (m.isRemoved()) return;
                if (p.isRemoved() || !p.isAlive() || p.level() != m.level() || p.distanceTo(m) > 48 || left.isEmpty() || !p.getInventory().contains(s)) {
                    if (left.isEmpty()) m.say(p.getRandom().nextBoolean() ? "Done. Sign here." : "Will that be all?");
                    Sched.in(30, () -> home(m));
                    return;
                }
                BlockPos at = left.poll();
                Vec3 to = Vec3.atCenterOf(at);
                m.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, to);
                if (m.position().distanceTo(to) > 3.2) {
                    BlockPos stand = at;
                    for (Direction d : Direction.values()) if (p.level().getBlockState(at.relative(d)).isAir()) stand = at.relative(d);
                    while (stand.getY() > at.getY() - 4 && p.level().getBlockState(stand.below()).isAir()) stand = stand.below();
                    if (!p.level().getBlockState(stand).isAir()) stand = p.blockPosition();
                    p.serverLevel().sendParticles(ParticleTypes.POOF, m.getX(), m.getY() + .3, m.getZ(), 3, .1, .1, .1, .01);
                    m.teleportTo(stand.getX() + .5, stand.getY(), stand.getZ() + .5);
                }
                m.swing(InteractionHand.MAIN_HAND);
                int speed = Math.max(2, 9 - CombatSystem.tier(s));
                Sched.in(3, () -> {
                    if (m.isRemoved() || p.isRemoved() || !p.isAlive() || p.level() != m.level() || !p.level().isLoaded(at)
                            || !p.getInventory().contains(s) || ToolItem.blunt(s)) return;
                    if (Dig.one(p, s, at, false) && p.getRandom().nextInt(3) == 0) ToolItem.wear(p, s, 1);
                    if (p.getRandom().nextInt(26) == 0) m.say(LINES[p.getRandom().nextInt(LINES.length)]);
                });
                clerk(p, s, m, left, speed, tried);
            });
        }

        @Override
        List<ItemStack> drops(ServerPlayer p, ItemStack s, BlockState state, BlockPos pos, List<ItemStack> drops) {
            return fetch(p, pos, drops, color);
        }

        private static void home(WkMob m) {
            if (m.isRemoved()) return;
            if (m.level() instanceof ServerLevel l) l.sendParticles(ParticleTypes.POOF, m.getX(), m.getY() + .4, m.getZ(), 10, .2, .2, .2, .02);
            m.discard();
        }

        void clear() {
            staff.values().forEach(t -> t.forEach(Entity::discard));
            staff.clear();
        }

        void leave(ServerPlayer p) {
            staff.getOrDefault(p.getUUID(), List.of()).forEach(State::home);
            staff.remove(p.getUUID());
        }
    }

    // ---- All of them at once

    /** The last tool. It knows what the others know, one thing at a time. */
    static final class Every extends Mechanic {
        private static final String[][] TRICKS = {{"seraph", "Treasure"}, {"dream", "Corridor"}, {"moon", "Lift"}, {"clock", "Take it back"}, {"plate", "Pattern"}, {"state", "Clerks"}};

        Every(int color) {
            super(color);
        }

        @Override
        String step(int tier) {
            return "Every trick as good as the tool it is from.";
        }

        Mechanic now(ItemStack s) {
            return GearSystem.mechanic(TRICKS[Math.floorMod(s.getOrDefault(GearSystem.MODE, 0), TRICKS.length)][0]);
        }

        @Override
        List<BlockPos> more(Player p, ItemStack s, BlockPos pos, Direction face, int tier) {
            return now(s).more(p, s, pos, face, tier);
        }

        @Override
        List<ItemStack> drops(ServerPlayer p, ItemStack s, BlockState state, BlockPos pos, List<ItemStack> drops) {
            return fetch(p, pos, now(s) instanceof Clock c ? c.drops(p, s, state, pos, drops) : drops, color);
        }

        @Override
        void broke(ServerPlayer p, ItemStack s, BlockState state, BlockPos pos, boolean first) {
            now(s).broke(p, s, state, pos, first);
        }

        @Override
        boolean use(ServerPlayer p, ItemStack s, BlockPos pos, Direction face) {
            if (!p.isShiftKeyDown()) return now(s).use(p, s, pos, face);
            s.set(GearSystem.MODE, (s.getOrDefault(GearSystem.MODE, 0) + 1) % TRICKS.length);
            say(p, TRICKS[s.getOrDefault(GearSystem.MODE, 0)][1]);
            Fx.sound(p.level(), p.position(), Sounds.get("sfx.click"), .7f, 1 + s.getOrDefault(GearSystem.MODE, 0) * .12f);
            return true;
        }

        @Override
        void held(ServerPlayer p, ItemStack s) {
            now(s).held(p, s);
        }

        @Override
        boolean eternal() {
            return true;
        }

        @Override
        String word(ItemStack s) {
            String more = now(s).word(s);
            return "Set to: " + TRICKS[Math.floorMod(s.getOrDefault(GearSystem.MODE, 0), TRICKS.length)][1] + "." + (more.isEmpty() ? "" : " " + more);
        }
    }
}
