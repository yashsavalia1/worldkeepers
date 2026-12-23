package dev.worldkeepers.gear;

import dev.worldkeepers.combat.Blows;
import dev.worldkeepers.combat.CombatSystem;
import dev.worldkeepers.combat.Shot;
import dev.worldkeepers.combat.Vis;
import dev.worldkeepers.core.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Shearable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** Things that are neither pickaxe nor weapon: a rod that pulls, a bucket without a bottom, a timer for the kitchen. */
final class Odds {
    static final Set<String> ALL = new HashSet<>();
    private static final Map<UUID, Long> SHARP = new HashMap<>();
    private static final int[] TUNE = {0, 4, 7, 4, 9, 7, 4, 7, 12, 7, 4, 0};

    private Odds() {}

    private interface Do {
        boolean run(ServerPlayer p, ServerLevel level, BlockPos pos, ItemStack stack);
    }

    private static void use(String id, int rest, Do run) {
        Hooks.use("toolbox:" + id, (p, level, pos, stack) -> {
            if (p.getCooldowns().isOnCooldown(stack.getItem()) || !run.run(p, level, pos, stack)) return false;
            p.getCooldowns().addCooldown(stack.getItem(), rest);
            return true;
        });
    }

    private static BlockHitResult look(ServerPlayer p, double far, ClipContext.Fluid fluid) {
        return p.level().clip(new ClipContext(p.getEyePosition(), p.getEyePosition().add(p.getLookAngle().scale(far)), ClipContext.Block.OUTLINE, fluid, p));
    }

    static void leave(ServerPlayer p) {
        SHARP.remove(p.getUUID());
    }

    static void init() {
        use("grapple_rod", 24, Odds::rod);
        use("tailors_shears", 10, Odds::shears);
        use("long_eye", 100, Odds::eye);
        use("regret_compass", 40, Odds::compass);
        use("whetstone", 20 * 60, (p, level, pos, s) -> {
            SHARP.put(p.getUUID(), level.getGameTime() + 20 * 45);
            Fx.sound(level, p.position(), SoundEvents.GRINDSTONE_USE, .8f, 1.3f);
            Blows.puff(p, p.position().add(0, 1.2, 0), ParticleTypes.CRIT, 20, .4, .3);
            Mechanics.say(p, "Sharp. For three quarters of a minute.");
            return true;
        });
        CombatSystem.MORE.add(p -> SHARP.getOrDefault(p.getUUID(), 0L) > p.level().getGameTime() ? List.of(KEEN) : List.of());
        use("sewing_kit", 20 * 90, Odds::sew);
        use("everlasting_match", 8, Odds::match);
        use("bottomless_bucket", 20, Odds::bucket);
        use("concertina", 20 * 40, Odds::play);
        use("egg_timer", 20 * 150, Odds::timer);
    }

    private static final Hooks.Effect KEEN = new Hooks.Effect() {
        @Override
        public float hit(ServerPlayer p, LivingEntity target, float damage) {
            return damage * 1.2f;
        }
    };

    /** In water it fishes. Everywhere else it pulls: small things here, you to big things and walls. */
    private static boolean rod(ServerPlayer p, ServerLevel level, BlockPos pos, ItemStack s) {
        BlockHitResult wet = look(p, 14, ClipContext.Fluid.WATER);
        if (wet.getType() != HitResult.Type.MISS && level.getFluidState(wet.getBlockPos()).is(net.minecraft.tags.FluidTags.WATER)) {
            Vec3 at = wet.getLocation();
            Vis.beam(level, p.getEyePosition().add(0, -.3, 0), at, .03f, 0xE8E4DA, 40);
            Fx.sound(level, at, SoundEvents.FISHING_BOBBER_SPLASH, .4f, 1.2f);
            p.getCooldowns().addCooldown(s.getItem(), 50);
            Blows.later(p, 40, now -> {
                if (now.position().distanceTo(at) > 24 || !now.getMainHandItem().is(s.getItem()) && !now.getOffhandItem().is(s.getItem())) return;
                level.sendParticles(ParticleTypes.SPLASH, at.x, at.y + .1, at.z, 30, .4, .1, .4, .2);
                Fx.sound(level, at, SoundEvents.FISHING_BOBBER_SPLASH, 1, .8f);
                LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, at).withParameter(LootContextParams.TOOL, s).withLuck(now.getLuck() + 1).create(LootContextParamSets.FISHING);
                for (ItemStack fish : level.getServer().reloadableRegistries().getLootTable(BuiltInLootTables.FISHING).getRandomItems(params)) {
                    Blows.say(now, at.add(0, 1, 0), fish.getHoverName().getString(), 0xBFE3F5, .9f);
                    now.getInventory().placeItemBackInInventory(fish);
                }
            });
            return true;
        }
        boolean harness = Artifacts.worn(p, "toolbox:harness");
        Shot hook = Blows.shot(p, s, Shot.ITEM, 0xE8E4DA, .5f, 0, 2.6f, 0);
        hook.item(new ItemStack(Items.TRIPWIRE_HOOK));
        hook.gravity(0);
        hook.life = harness ? 16 : 9;
        hook.onTick = h -> Vis.beam(level, p.getEyePosition().add(0, -.4, 0), h.position(), .04f, 0xE8E4DA, 2);
        hook.onHit = (h, e) -> {
            Vec3 way = p.position().subtract(e.position());
            if (e.getMaxHealth() > p.getMaxHealth() * 8) pull(p, e.position());
            else Blows.push(e, way.normalize().scale(Math.min(1.8, .4 + way.length() * .12)).add(0, .3, 0));
            Fx.sound(level, e.position(), Sounds.get("sfx.reel"), 1, .8f);
        };
        hook.onEnd = (h, at) -> {
            if (!level.getBlockState(BlockPos.containing(at.add(h.getDeltaMovement().normalize().scale(.4)))).isAir()) pull(p, at);
        };
        Blows.fly(p, s, hook);
        Fx.sound(level, p.position(), Sounds.get("sfx.hook"), 1, .7f);
        return true;
    }

    private static void pull(ServerPlayer p, Vec3 to) {
        Vec3 way = to.subtract(p.position());
        Blows.fling(p, way.normalize().scale(Math.min(2.6, .5 + way.length() * .11)).add(0, .28, 0), true);
        Fx.sound(p.level(), p.position(), Sounds.get("sfx.reel"), 1, 1.3f);
    }

    /** Every sheep in the field at once, or a whole hedge, uncrumpled. */
    private static boolean shears(ServerPlayer p, ServerLevel level, BlockPos pos, ItemStack s) {
        int n = 0;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(8), x -> x instanceof Shearable y && y.readyForShearing() && !(x instanceof Player))) {
            ((Shearable) e).shear(SoundSource.PLAYERS);
            Vis.slash(level, e.position().add(0, .6, 0), p.getYRot(), 0, 20, 1, 120, 0xFFFFFF, 5);
            n++;
        }
        if (n > 0) {
            Mechanics.say(p, n == 1 ? "One customer." : n + " customers, all satisfied.");
            return true;
        }
        if (pos == null) return false;
        for (BlockPos b : BlockPos.betweenClosed(pos.offset(-2, -2, -2), pos.offset(2, 2, 2))) {
            BlockState st = level.getBlockState(b);
            if (!(Shape.leaves(st) || st.getBlock() instanceof BushBlock || st.getBlock() instanceof VineBlock || st.is(Blocks.COBWEB)) || st.getBlock() instanceof CropBlock || st.getBlock() instanceof SaplingBlock || !level.mayInteract(p, b) || GearSystem.careful(p, b) || Shape.def(st) != null && !Shape.plainBlock(level, b, st)) continue;
            level.destroyBlock(b.immutable(), false, p);
            Block.popResource(level, b.immutable(), new ItemStack(st.getBlock()));
            n++;
        }
        if (n > 0) Fx.sound(level, Vec3.atCenterOf(pos), SoundEvents.SHEEP_SHEAR, 1, 1);
        return n > 0;
    }

    private static boolean eye(ServerPlayer p, ServerLevel level, BlockPos pos, ItemStack s) {
        List<LivingEntity> seen = Blows.cone(p, 64, 40);
        LivingEntity first = Blows.aim(p, 64);
        for (LivingEntity e : seen) e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 300, 0, true, false));
        Fx.sound(level, p.position(), SoundEvents.SPYGLASS_USE, 1, 1);
        Mechanics.say(p, first != null ? first.getName().getString() + ", " + Math.round(first.getHealth()) + " of " + Math.round(first.getMaxHealth()) + " health, " + Math.round(first.distanceTo(p)) + " blocks" : seen.isEmpty() ? "Nobody. Suspicious." : seen.size() + " of them out there.");
        return true;
    }

    private static boolean compass(ServerPlayer p, ServerLevel level, BlockPos pos, ItemStack s) {
        var last = p.getLastDeathLocation().orElse(null);
        if (last == null) {
            Mechanics.say(p, "No regrets so far.");
            return true;
        }
        if (!last.dimension().equals(level.dimension())) {
            Mechanics.say(p, "What you regret is in another world.");
            return true;
        }
        Vec3 to = Vec3.atCenterOf(last.pos());
        Mechanics.say(p, "Your last mistake is " + Math.round(to.distanceTo(p.position())) + " blocks away.");
        Fx.sound(level, p.position(), SoundEvents.LODESTONE_COMPASS_LOCK, 1, .8f);
        Blows.repeat(p, 10, 12, (now, i) -> {
            Vec3 from = now.getEyePosition().add(0, -.5, 0), way = to.subtract(from);
            Vis.beam(level, from.add(way.normalize()), from.add(way.normalize().scale(Math.min(way.length(), 7))), .05f, 0xF27E7E, 12);
        });
        return true;
    }

    private static boolean sew(ServerPlayer p, ServerLevel level, BlockPos pos, ItemStack s) {
        boolean torn = p.getHealth() < p.getMaxHealth();
        for (ItemStack a : p.getArmorSlots()) if (a.isDamaged()) {
            torn = true;
            a.setDamageValue(Math.max(0, a.getDamageValue() - a.getMaxDamage() / 4));
        }
        if (!torn) {
            Mechanics.say(p, "Not a loose thread on you.");
            return false;
        }
        Mechanics.say(p, "This will sting. Keep still.");
        Blows.repeat(p, 8, 15, (now, i) -> {
            now.heal(now.getMaxHealth() * .05f);
            Fx.sound(level, now.position(), Sounds.get("sfx.pop"), .3f, 1.6f + i * .05f);
        });
        return true;
    }

    private static boolean match(ServerPlayer p, ServerLevel level, BlockPos pos, ItemStack s) {
        BlockHitResult hit = look(p, 12, ClipContext.Fluid.NONE);
        if (hit.getType() == HitResult.Type.MISS) return false;
        BlockState there = level.getBlockState(hit.getBlockPos());
        if (there.getBlock() instanceof CampfireBlock && !there.getValue(CampfireBlock.LIT)) return level.setBlock(hit.getBlockPos(), there.setValue(CampfireBlock.LIT, true), 3);
        BlockPos at = there.canBeReplaced() ? hit.getBlockPos() : hit.getBlockPos().relative(hit.getDirection());
        for (int i = 0; i < 4 && level.getBlockState(at.below()).canBeReplaced(); i++) at = at.below();
        if (!level.getBlockState(at).canBeReplaced() || !level.getFluidState(at).isEmpty() || !level.getBlockState(at.below()).isFaceSturdy(level, at.below(), Direction.UP) || !level.mayInteract(p, at)) return false;
        level.setBlock(at, BuiltInRegistries.BLOCK.get(GearSystem.id("ember_spark")).defaultBlockState(), 3);
        level.sendParticles(ParticleTypes.SMALL_FLAME, at.getX() + .5, at.getY() + .4, at.getZ() + .5, 10, .15, .15, .15, .02);
        Fx.sound(level, Vec3.atCenterOf(at), SoundEvents.FLINTANDSTEEL_USE, .8f, 1.3f);
        return true;
    }

    /** Drinks a pond. Crouch and it gives some back. */
    private static boolean bucket(ServerPlayer p, ServerLevel level, BlockPos pos, ItemStack s) {
        BlockHitResult hit = look(p, 8, p.isShiftKeyDown() ? ClipContext.Fluid.NONE : ClipContext.Fluid.ANY);
        if (hit.getType() == HitResult.Type.MISS || !level.mayInteract(p, hit.getBlockPos()) || GearSystem.careful(p, hit.getBlockPos())) return false;
        if (p.isShiftKeyDown()) return ((BucketItem) Items.WATER_BUCKET).emptyContents(p, level, level.getBlockState(hit.getBlockPos()).canBeReplaced() ? hit.getBlockPos() : hit.getBlockPos().relative(hit.getDirection()), hit);
        if (level.getFluidState(hit.getBlockPos()).isEmpty()) return false;
        Deque<BlockPos> next = new ArrayDeque<>(List.of(hit.getBlockPos()));
        Set<BlockPos> all = new LinkedHashSet<>(next);
        while (!next.isEmpty() && all.size() < 220) {
            BlockPos at = next.poll();
            for (Direction d : Direction.values()) {
                BlockPos n = at.relative(d);
                if (n.distManhattan(hit.getBlockPos()) <= 9 && level.getBlockState(n).getBlock() instanceof LiquidBlock && !GearSystem.careful(p, n) && all.add(n)) next.add(n);
            }
        }
        List<BlockPos> list = new ArrayList<>(all);
        // From the rim inwards, and without telling the neighbours until the end, or the pond fills up again behind it.
        Collections.reverse(list);
        for (int i = 0; i < list.size(); i++) {
            BlockPos at = list.get(i);
            Sched.in(1 + i / 12, () -> {
                if (level.getBlockState(at).getBlock() instanceof LiquidBlock && level.mayInteract(p, at)) level.setBlock(at, Blocks.AIR.defaultBlockState(), 2 | 16);
            });
        }
        Fx.sound(level, hit.getLocation(), SoundEvents.BUCKET_FILL, 1, .7f);
        Fx.sound(level, hit.getLocation(), SoundEvents.PLAYER_BURP, .5f, .6f);
        return true;
    }

    private static boolean play(ServerPlayer p, ServerLevel level, BlockPos pos, ItemStack s) {
        Blows.repeat(p, TUNE.length, 5, (now, i) -> {
            Fx.sound(level, now.position(), SoundEvents.NOTE_BLOCK_BANJO.value(), 1, (float) Math.pow(2, (TUNE[i] - 6) / 12.));
            level.sendParticles(ParticleTypes.NOTE, now.getX(), now.getY() + 2.2, now.getZ(), 2, .5, .2, .5, 1);
            for (Player o : level.getEntitiesOfClass(Player.class, now.getBoundingBox().inflate(14))) {
                o.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 0));
                o.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 0));
            }
            // Nobody can hit anybody while dancing.
            if (i % 2 == 0) for (LivingEntity e : Blows.around(now, now.position(), 7)) {
                Blows.stun(e, 11);
                if (e.onGround()) Blows.push(e, new Vec3(0, .32, 0));
            }
        });
        return true;
    }

    /** Ovens, brews, crops and marrow buds around get half a minute ahead. Machines of the story do not. */
    private static boolean timer(ServerPlayer p, ServerLevel level, BlockPos pos, ItemStack s) {
        BlockPos mid = pos == null ? p.blockPosition() : pos;
        List<BlockPos> work = new ArrayList<>();
        for (BlockPos b : BlockPos.withinManhattan(mid, 5, 3, 5)) {
            BlockState st = level.getBlockState(b);
            if (kitchen(level.getBlockEntity(b)) || (st.getBlock() instanceof CropBlock || st.getBlock() instanceof StemBlock || st.getBlock() instanceof SaplingBlock) && !GearSystem.careful(p, b)) work.add(b.immutable());
        }
        if (work.isEmpty()) {
            Mechanics.say(p, "Nothing here is cooking, brewing or growing.");
            return false;
        }
        Blows.repeat(p, 30, 1, (now, i) -> {
            if (i % 5 == 0) Fx.sound(level, Vec3.atCenterOf(mid), Sounds.get("sfx.clock_tick"), .8f, 1 + i * .03f);
            for (BlockPos b : work) {
                BlockState st = level.getBlockState(b);
                if (level.getBlockEntity(b) instanceof BlockEntity e && kitchen(e)) for (int k = 0; k < 20; k++) run(level, b, e);
                else if (i % 6 == 0 && st.isRandomlyTicking()) for (int k = 0; k < 3; k++) level.getBlockState(b).randomTick(level, b, level.random);
                if (i % 8 == 0) level.sendParticles(ParticleTypes.WAX_ON, b.getX() + .5, b.getY() + .8, b.getZ() + .5, 2, .3, .3, .3, 0);
            }
        });
        Blows.later(p, 32, now -> {
            Fx.sound(level, Vec3.atCenterOf(mid), Sounds.get("sfx.ding"), 1, 1.2f);
            Fx.popup(level, Vec3.atCenterOf(mid).add(0, 1.4, 0), "DING", 0xFFE08A, 1.2f);
        });
        return true;
    }

    private static boolean kitchen(BlockEntity e) {
        return e instanceof AbstractFurnaceBlockEntity || e instanceof BrewingStandBlockEntity || e instanceof CampfireBlockEntity || e instanceof Bud.Entry;
    }

    @SuppressWarnings("unchecked")
    private static <T extends BlockEntity> void run(ServerLevel level, BlockPos pos, T e) {
        BlockState st = level.getBlockState(pos);
        BlockEntityTicker<T> t = st.getTicker(level, (BlockEntityType<T>) e.getType());
        if (t != null && !e.isRemoved()) t.tick(level, pos, st, e);
    }
}
