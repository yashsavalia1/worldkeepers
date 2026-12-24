package dev.worldkeepers.worlds;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.combat.Sets;
import dev.worldkeepers.combat.Vis;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.Danger;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.mob.WkNpc;
import dev.worldkeepers.travel.Waystations;
import dev.worldkeepers.world.Spread;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** The Sky City: wind, loose stones, clouds that throw one back up, doors that shut, and the tricks of its four bosses. */
final class FalseHeaven {
    private static final String NS = "false_heaven";
    private static final int GOLD = 0xE7B84A, PALE = 0xF3ECDD, RED = 0xB8433A, BRONZE = 0xD2A35A;
    /** What falls in the rooms with traps: mark, block, radius. */
    private record Trap(String mark, String block, double radius) {}

    private static final List<Trap> TRAPS = List.of(new Trap("own:cake", "minecraft:pink_wool", 1.9), new Trap("own:stamp", "minecraft:red_wool", 1.9), new Trap("own:bell", NS + ":bell_bronze", 1.7));

    /** The last firm ground of each player. */
    private static final Map<UUID, Vec3> SAFE = new HashMap<>();
    private static final Map<BlockPos, Long> DUE = new HashMap<>();
    private static final Map<BlockPos, Integer> STOOD = new HashMap<>();
    private static final Map<UUID, Long> THROWN = new HashMap<>(), SHORN = new HashMap<>(), TOAST = new HashMap<>();
    /** Hits on the Sky Queen since she lifted her arms. */
    private static final Map<UUID, Integer> ARMS = new HashMap<>(), FLOORS = new HashMap<>();
    /** Whose thread holds a player, and which doors a Warder has shut. */
    private static final Map<UUID, UUID> THREAD = new HashMap<>();
    private static final Map<UUID, List<BlockPos>> SHUT = new HashMap<>();

    private FalseHeaven() {}

    static void init() {
        Hooks.rule(NS, new City());
        damage();
        small();
        attacks();
        bosses();
        FalseHeavenRelics.init();
        ServerTickEvents.END_WORLD_TICK.register(level -> {
            if (!here(level) || level.players().isEmpty()) return;
            if (level.getGameTime() % 5 == 0) Falls.of(level).restore(level);
            if (level.getGameTime() % 10 == 0) for (ServerPlayer p : level.players()) nearby(level, p);
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> List.of(SAFE, DUE, STOOD, THROWN, SHORN, TOAST, ARMS, FLOORS, THREAD, SHUT).forEach(Map::clear));
    }

    // --- small helpers ------------------------------------------------------------------------------------------------

    static boolean here(Level level) {
        return Worldkeepers.ns(level).equals(NS);
    }

    static Block block(String id) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(NS, id));
    }

    static Item item(String id) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(NS, id));
    }

    private static boolean is(LivingEntity e, String id) {
        return e instanceof WkMob m && m.contentId().equals(NS + ":" + id);
    }

    private static boolean asleep(WkMob m) {
        return !m.isAlive() || m.state() == WkMob.State.SLEEP;
    }

    private static List<WkMob> creatures(ServerLevel level, Vec3 at, double r) {
        return level.getEntitiesOfClass(WkMob.class, AABB.ofSize(at, r * 2, r * 2, r * 2), m -> m.isAlive() && !(m instanceof WkNpc) && m.position().distanceTo(at) <= r + m.getBbWidth() / 2);
    }

    private static List<ServerPlayer> players(ServerLevel level, Vec3 at, double r) {
        return level.players().stream().filter(p -> p.isAlive() && !p.isSpectator() && p.position().distanceTo(at) <= r).toList();
    }

    private static Vec3 flat(Vec3 v) {
        Vec3 f = v.multiply(1, 0, 1);
        return f.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : f.normalize();
    }

    /** The room of a dungeon that holds this position, or null. */
    private static Spread.Room room(ServerLevel level, BlockPos pos) {
        Spread.Spot s = Spread.at(level, pos);
        return s == null ? null : s.rooms().stream().filter(r -> r.box().isInside(pos)).findFirst().orElse(null);
    }

    // --- the city: clouds, stones, wind -------------------------------------------------------------------------------

    private static final class City implements Hooks.Rule {
        @Override
        public void enter(ServerPlayer p) {
            SAFE.remove(p.getUUID());
        }

        @Override
        public void tick(ServerPlayer p) {
            if (!p.isAlive() || p.isSpectator()) return;
            ServerLevel level = p.serverLevel();
            BlockPos under = p.getOnPos();
            BlockState on = level.getBlockState(under);
            boolean storm = on.is(block("storm_cloud")) || level.getBlockState(p.blockPosition()).is(block("storm_cloud"));
            if (storm && p.getDeltaMovement().y <= .1) up(level, p);
            else if (p.getY() < level.getMinBuildHeight() + 20) back(p);
            else if (p.onGround() && on.is(block("loose_stone"))) loose(level, p, under);
            else if (p.onGround() && p.tickCount % 10 == 0 && !on.is(block("tower_floor"))) SAFE.put(p.getUUID(), p.position());
            wind(level, p);
        }
    }

    /** The clouds under the city throw back whoever falls on them: up to where they stood last. */
    private static void up(ServerLevel level, ServerPlayer p) {
        long now = level.getGameTime();
        if (now - THROWN.getOrDefault(p.getUUID(), -100L) < 30) return;
        THROWN.put(p.getUUID(), now);
        Vec3 to = SAFE.getOrDefault(p.getUUID(), p.position().add(0, 30, 0));
        double high = Math.clamp(to.y - p.getY() + 4, 8, 120), v = 0;
        // The game slows a jump by a fiftieth and a pull of .08 every tick.
        for (double got = 0; got < high; ) {
            v += .05;
            got = 0;
            for (double w = v; w > 0; w = (w - .08) * .98) got += w;
        }
        p.resetFallDistance();
        bruise(p);
        Fx.launch(p, new Vec3(0, v, 0));
        Fx.popup(level, p.getEyePosition(), "BOING!", PALE, 1.6f);
        Fx.sound(level, p.position(), Sounds.get("sfx.boing"), 1.2f, .7f);
        level.sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY(), p.getZ(), 40, 1, .3, 1, .1);
        int ticks = 0;
        for (double w = v; w > 0; w = (w - .08) * .98) ticks++;
        Sched.in(ticks + 1, () -> {
            if (!p.isAlive() || p.level() != level || p.hasDisconnected()) return;
            p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 40, 0, true, false));
            if (SAFE.containsKey(p.getUUID()) && p.position().subtract(to).horizontalDistance() < 90) p.teleportTo(level, to.x, to.y + .5, to.z, p.getYRot(), p.getXRot());
        });
    }

    private static void back(ServerPlayer p) {
        Vec3 s = SAFE.get(p.getUUID());
        p.resetFallDistance();
        if (s == null) WorldSystem.warp(p, NS);
        else p.teleportTo(p.serverLevel(), s.x, s.y + .2, s.z, p.getYRot(), p.getXRot());
        bruise(p);
    }

    /** It hurts, but nobody dies of it. */
    private static void bruise(ServerPlayer p) {
        float much = Math.min(p.getMaxHealth() * .15f, p.getHealth() - 1);
        if (much > 0) p.hurt(p.damageSources().generic(), much);
    }

    /** It cracks for half a second, then it falls, and after ten seconds it is back. */
    private static void loose(ServerLevel level, ServerPlayer p, BlockPos pos) {
        if (p.isCreative() || Sets.wears(p, NS, 2) || STOOD.containsKey(pos)) return;
        BlockPos at = pos.immutable();
        int id = -at.hashCode() | 1;
        STOOD.put(at, id);
        BlockState s = level.getBlockState(at);
        Fx.sound(level, at.getCenter(), Sounds.get("sfx.crack"), .9f, 1.2f);
        Sched.repeat(4, 3, i -> {
            level.destroyBlockProgress(id, at, 2 + i * 2);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, s), at.getX() + .5, at.getY() - .1, at.getZ() + .5, 6, .3, .05, .3, 0);
        });
        Sched.in(13, () -> {
            STOOD.remove(at);
            level.destroyBlockProgress(id, at, -1);
            if (!level.getBlockState(at).is(s.getBlock())) return;
            FallingBlockEntity.fall(level, at, s).disableDrop();
            Falls.of(level).swap(level, at, Blocks.AIR.defaultBlockState(), s, 200);
        });
    }

    /** Three seconds of wind, three without. It blows where the ribbon points to. */
    private static void wind(ServerLevel level, ServerPlayer p) {
        long t = level.getGameTime();
        if (t % 2 != 0 || p.isCreative()) return;
        for (BlockPos at : Spread.at(level, p.blockPosition()) == null ? List.<BlockPos>of() : dev.worldkeepers.dungeon.Dungeons.marks(level, p.blockPosition(), "own:wind")) {
            if (Math.abs(at.getY() - p.getY()) > 5 || p.position().subtract(at.getCenter()).horizontalDistance() > 8 || (t + Math.floorMod(at.hashCode(), 120)) % 120 >= 60) continue;
            BlockState s = level.getBlockState(at);
            if (!s.is(block("wind_ribbon"))) continue;
            Vec3 to = Vec3.atLowerCornerOf(s.getValue(BlockStateProperties.HORIZONTAL_FACING).getNormal());
            level.sendParticles(ParticleTypes.CLOUD, p.getX() - to.x * 3, p.getY() + 1, p.getZ() - to.z * 3, 0, to.x, 0, to.z, .7);
            if (t % 20 == 0) Fx.sound(level, p.position(), SoundEvents.BREEZE_INHALE, .5f, .7f);
            if (!Sets.wears(p, NS, 1) && !Waystations.shelter(p)) Fx.push(p, to.scale(p.onGround() ? p.isShiftKeyDown() ? .03 : .09 : .06));
        }
    }

    // --- damage -------------------------------------------------------------------------------------------------------

    private static void damage() {
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((e, source, amount) -> {
            if (!(e.level() instanceof ServerLevel level)) return true;
            if (e instanceof ServerPlayer p && here(level) && source.is(DamageTypes.FALL)) {
                BlockState on = level.getBlockState(p.getOnPos());
                return !on.is(block("cloud")) && !on.is(block("storm_cloud"));
            }
            if (!(e instanceof WkMob m) || !m.contentId().startsWith(NS + ":") || !(source.getEntity() instanceof ServerPlayer p)) return true;
            if (!is(m, "halo") && creatures(level, m.position().add(0, m.getBbHeight(), 0), 2.2).stream().anyMatch(h -> is(h, "halo"))) {
                Fx.popup(level, m.getEyePosition(), "HIT THE RING!", GOLD);
                Fx.sound(level, m.position(), Sounds.get("sfx.clang"), .8f, 1.6f);
                return false;
            }
            if (is(m, "host") && TOAST.getOrDefault(m.getUUID(), 0L) > level.getGameTime()) clink(level, m);
            ARMS.computeIfPresent(m.getUUID(), (k, n) -> n + 1);
            if (THREAD.values().removeIf(m.getUUID()::equals)) {
                Fx.popup(level, m.getEyePosition(), "SNAP!", GOLD);
                for (ServerPlayer o : players(level, m.position(), 20)) if (!THREAD.containsKey(o.getUUID())) o.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            }
            return true;
        });
        ServerLivingEntityEvents.AFTER_DAMAGE.register((e, source, base, taken, blocked) -> {
            if (is(e, "warder") && e.getHealth() < e.getMaxHealth() * .5f) open((ServerLevel) e.level(), (WkMob) e);
        });
        // The guests of the Party Host stand up again until he is hit with his glass raised.
        ServerLivingEntityEvents.ALLOW_DEATH.register((e, source, amount) -> {
            if (!e.getTags().contains("party") || !(e.level() instanceof ServerLevel level) || creatures(level, e.position(), 40).stream().noneMatch(h -> is(h, "host") && !asleep(h))) return true;
            WkMob m = (WkMob) e;
            m.setHealth(m.getMaxHealth());
            m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 9, true, false));
            m.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 9, true, false));
            m.stagger(80);
            Fx.popup(level, m.getEyePosition(), "I AM STILL HUNGRY!", PALE);
            return false;
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((e, source) -> {
            if (is(e, "warder")) open((ServerLevel) e.level(), (WkMob) e);
        });
    }

    // --- small things one does ----------------------------------------------------------------------------------------

    private static void small() {
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            ItemStack s = player.getItemInHand(hand);
            if (!(player instanceof ServerPlayer p) || !s.is(Items.SHEARS) || !(entity instanceof WkMob m) || !is(m, "still_lamb")) return InteractionResult.PASS;
            long now = level.getGameTime();
            if (SHORN.getOrDefault(m.getUUID(), -9999L) > now - 3600) {
                p.displayClientMessage(net.minecraft.network.chat.Component.literal("Its wool has to grow again."), true);
                return InteractionResult.SUCCESS;
            }
            SHORN.put(m.getUUID(), now);
            m.spawnAtLocation(new ItemStack(item("stillwool"), 1 + m.getRandom().nextInt(3)));
            Fx.sound(level, m.position(), SoundEvents.SHEEP_SHEAR, 1, 1);
            s.hurtAndBreak(1, p, hand == net.minecraft.world.InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
            return InteractionResult.SUCCESS;
        });
        // Pieces of Floating Marble rise about three blocks and wait there.
        ServerEntityEvents.ENTITY_LOAD.register((e, level) -> {
            if (!(e instanceof ItemEntity i) || !here(level) || i.tickCount > 0 || !i.getItem().is(block("hanging_stone").asItem())) return;
            i.setNoGravity(true);
            i.setDeltaMovement(0, .06, 0);
        });
        // One arrives with the view on the city.
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((p, from, to) -> {
            if (here(to)) Sched.in(2, () -> {
                BlockPos at = WorldSystem.find(to.getServer(), NS + ":first_sight");
                if (at != null && !p.isRemoved() && p.level() == to && at.closerThan(p.blockPosition(), 12)) p.teleportTo(to, p.getX(), p.getY(), p.getZ(), 180, -8);
            });
        });
    }

    /** Twice a second around every player: traps, hounds that smell food, and the Bell Keeper. */
    private static void nearby(ServerLevel level, ServerPlayer p) {
        long now = level.getGameTime();
        Spread.Spot s = Spread.at(level, p.blockPosition());
        if (s != null && s.dungeon() && !p.isCreative()) for (Spread.Mark m : s.marks()) for (Trap t : TRAPS) {
            if (!m.key().equals(t.mark) || Math.abs(m.at().getY() - p.getY()) > 4 || !m.at().closerThan(p.blockPosition(), 13)) continue;
            Long due = DUE.get(m.at());
            if (due == null || due < now - 200) DUE.put(m.at(), now + 10 + level.random.nextInt(70));
            else if (due <= now) {
                DUE.put(m.at(), now + 70 + level.random.nextInt(60));
                drop(level, m.at(), t);
            }
        }
        for (WkMob m : creatures(level, p.position(), 30)) {
            if (is(m, "banquet_hound") && now % 20 == 0) level.getEntitiesOfClass(ItemEntity.class, m.getBoundingBox().inflate(12), i -> i.getItem().has(DataComponents.FOOD)).stream().min(Comparator.comparingDouble(m::distanceToSqr)).ifPresent(food -> {
                m.setTarget(null);
                m.getNavigation().moveTo(food, 1.3);
                if (m.distanceTo(food) < 2) m.stagger(25);
            });
            if (is(m, "bellkeeper")) keeper(level, m);
        }
    }

    /** A ring on the floor, a second later the thing itself. */
    private static void drop(ServerLevel level, BlockPos at, Trap t) {
        Vec3 c = Vec3.atBottomCenterOf(at);
        Danger.ring(level, c, t.radius, 24, RED);
        BlockState what = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(t.block)).defaultBlockState();
        Sched.in(16, () -> {
            BlockPos high = at.above(4);
            if (level.getBlockState(high).isAir()) {
                FallingBlockEntity f = FallingBlockEntity.fall(level, high, what);
                f.disableDrop();
                Sched.in(9, () -> {
                    f.discard();
                    if (level.getBlockState(at).is(what.getBlock())) level.removeBlock(at, false);
                });
            }
        });
        Sched.in(24, () -> {
            Fx.sound(level, c, Sounds.get("sfx.slam"), 1, 1.1f);
            Fx.shake(level, c, 9, .6f, 7);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, what), c.x, c.y + .3, c.z, 30, .8, .2, .8, .1);
            float damage = (float) Balance.enemyDamage(Balance.step(NS), "heavy");
            for (ServerPlayer q : players(level, c, t.radius + 1.5)) if (q.position().subtract(c).horizontalDistance() < t.radius) q.hurt(level.damageSources().generic(), damage);
        });
    }

    // --- what the creatures do ----------------------------------------------------------------------------------------

    private static void attacks() {
        Hooks.attack(NS + ":settle", (m, t, a, tick) -> {
            WkMob friend = creatures((ServerLevel) m.level(), m.position(), 16).stream().filter(o -> !is(o, "halo") && o.kind().equals("mob") && o.getTarget() != null).min(Comparator.comparingDouble(m::distanceToSqr)).orElse(null);
            if (friend == null || tick > 110) return true;
            Vec3 want = friend.position().add(0, friend.getBbHeight() + .1, 0).subtract(m.position());
            Fx.launch(m, want.length() > .5 ? want.normalize().scale(Math.min(.5, want.length())) : want);
            return false;
        });
        Hooks.attack(NS + ":gild", (m, t, a, tick) -> {
            ServerLevel level = (ServerLevel) m.level();
            WkMob friend = creatures(level, m.position(), 14).stream().filter(o -> o != m && o.kind().equals("mob") && !is(o, "gilder") && o.getTarget() != null).min(Comparator.comparingDouble(m::distanceToSqr)).orElse(null);
            if (friend == null) return true;
            Fx.line(level, ParticleTypes.WAX_ON, m.getEyePosition(), friend.getEyePosition(), .4);
            friend.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200, 1));
            friend.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 0));
            Fx.popup(level, friend.getEyePosition(), "GOLDEN!", GOLD, 1.2f);
            return true;
        });
        Hooks.attack(NS + ":sew", (m, t, a, tick) -> {
            if (!(t instanceof ServerPlayer p) || m.distanceTo(p) > 14 || !m.hasLineOfSight(p)) return true;
            Fx.line(p.serverLevel(), ParticleTypes.WAX_ON, m.getEyePosition(), p.getEyePosition(), .4);
            if (!m.strike(p, .5, a)) return true;
            THREAD.put(p.getUUID(), m.getUUID());
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 5, false, false));
            Sched.in(60, () -> THREAD.remove(p.getUUID(), m.getUUID()));
            Fx.popup(p.serverLevel(), p.getEyePosition(), "SEWN! HIT HER!", GOLD, 1.3f);
            return true;
        });
        // First it floats over somebody's head, then it lets go.
        Hooks.attack(NS + ":drop", (m, t, a, tick) -> {
            ServerLevel level = (ServerLevel) m.level();
            if (tick < 24) {
                Fx.launch(m, t.position().add(0, 4.2, 0).subtract(m.position()).scale(.22));
                return false;
            }
            if (tick == 24) Danger.ring(level, new Vec3(m.getX(), t.getY(), m.getZ()), 2.4, 18, RED);
            if (tick < 42) {
                m.setDeltaMovement(Vec3.ZERO);
                return false;
            }
            Fx.launch(m, new Vec3(0, -1.6, 0));
            if (!m.onGround() && !m.verticalCollision && tick < 60) return false;
            Fx.popup(level, m.position(), "THUD!", PALE, 1.6f);
            Fx.shake(level, m.position(), 12, 1, 8);
            for (ServerPlayer p : players(level, m.position(), 3.4)) if (p.position().subtract(m.position()).horizontalDistance() < 2.5) m.strike(p, 1, a);
            m.stagger(40);
            return true;
        });
        Hooks.attack(NS + ":shut", (m, t, a, tick) -> {
            shut((ServerLevel) m.level(), m, t);
            return true;
        });
    }

    /** In a dungeon all open doors of the room close, outside a wall stands behind the player for a while. */
    private static void shut(ServerLevel level, WkMob m, LivingEntity t) {
        Spread.Room r = room(level, m.blockPosition());
        List<BlockPos> doors = new ArrayList<>();
        BlockState bars = block("vault_shutter").defaultBlockState();
        if (r != null) {
            BoundingBox b = r.box();
            for (BlockPos q : BlockPos.betweenClosed(b.minX(), b.minY() + 1, b.minZ(), b.maxX(), b.maxY() - 1, b.maxZ())) {
                if ((q.getX() == b.minX() || q.getX() == b.maxX() || q.getZ() == b.minZ() || q.getZ() == b.maxZ()) && level.getBlockState(q).isAir()) doors.add(q.immutable());
            }
        } else {
            Vec3 away = flat(t.position().subtract(m.position())), side = new Vec3(-away.z, 0, away.x);
            for (int i = -1; i <= 1; i++) for (int y = 0; y < 3; y++) doors.add(BlockPos.containing(t.position().add(away.scale(3)).add(side.scale(i)).add(0, y, 0)));
        }
        doors.removeIf(q -> !level.getBlockState(q).isAir() || !level.getEntitiesOfClass(LivingEntity.class, new AABB(q)).isEmpty());
        if (doors.isEmpty()) return;
        for (BlockPos q : doors) Falls.of(level).swap(level, q, bars, Blocks.AIR.defaultBlockState(), r == null ? 160 : 600);
        SHUT.computeIfAbsent(m.getUUID(), k -> new ArrayList<>()).addAll(doors);
        Fx.sound(level, m.position(), SoundEvents.IRON_DOOR_CLOSE, 1.4f, .6f);
        for (ServerPlayer p : players(level, m.position(), 24)) p.displayClientMessage(net.minecraft.network.chat.Component.literal("The doors are shut. Hit the Warder until the lantern breaks."), true);
    }

    private static void open(ServerLevel level, WkMob m) {
        List<BlockPos> doors = SHUT.remove(m.getUUID());
        if (doors == null) return;
        doors.forEach(q -> Falls.of(level).now(level, q));
        Fx.popup(level, m.getEyePosition(), "CRASH! DOORS OPEN", GOLD, 1.4f);
        Fx.sound(level, m.position(), SoundEvents.GLASS_BREAK, 1.2f, .9f);
    }

    // --- the bosses ---------------------------------------------------------------------------------------------------

    private static void bosses() {
        // The Party Host lifts his glass for three seconds.
        Hooks.attack(NS + ":toast", (m, t, a, tick) -> {
            ServerLevel level = (ServerLevel) m.level();
            if (tick == 0) TOAST.put(m.getUUID(), level.getGameTime() + 60);
            m.getNavigation().stop();
            if (tick % 12 == 0) Fx.popup(level, m.getEyePosition().add(0, 1, 0), "HIT HIM NOW!", GOLD, 1);
            if (!TOAST.containsKey(m.getUUID())) return true;
            if (tick < 60) return false;
            TOAST.remove(m.getUUID());
            for (ServerPlayer p : players(level, m.position(), 7)) m.strike(p, 1, a);
            Fx.popup(level, m.getEyePosition(), "TO ME!", RED, 1.5f);
            return true;
        });
        Hooks.attack(NS + ":guests", (m, t, a, tick) -> {
            ServerLevel level = (ServerLevel) m.level();
            long there = creatures(level, m.position(), 30).stream().filter(o -> o.getTags().contains("party")).count();
            for (long i = there; i < Math.min(5, there + 3); i++) {
                double q = i * 2.1 + level.random.nextDouble();
                WkMob g = MobSystem.spawn(level, NS + ":banquet_guest", BlockPos.containing(m.position().add(Math.cos(q) * 6, 0, Math.sin(q) * 6)));
                if (g == null) continue;
                g.addTag("party");
                g.setTarget(t);
            }
            return true;
        });
        // The stamp comes down, and then she pulls at it for two seconds.
        Hooks.attack(NS + ":stamp", (m, t, a, tick) -> {
            ServerLevel level = (ServerLevel) m.level();
            double r = m.phase() == 0 ? 8 : 9;
            m.getNavigation().stop();
            if (tick == 0) Danger.ring(level, m.position(), r, 26, RED);
            if (tick == 26) {
                Fx.popup(level, m.getEyePosition(), "WHAM!", RED, 2);
                Fx.sound(level, m.position(), Sounds.get("sfx.slam"), 1.8f, .7f);
                Fx.shake(level, m.position(), 24, 1.6f, 12);
                Vis.ring(level, m.position().add(0, .2, 0), (float) r, RED, 12);
                for (ServerPlayer p : players(level, m.position(), r)) m.strike(p, 1.2, a);
            }
            if (tick == 32 || tick == 50) Fx.popup(level, m.getEyePosition().add(0, .6, 0), "STUCK! HIT HER!", GOLD, 1.2f);
            if (tick < 66) return false;
            m.stagger(60);
            return true;
        });
        // Bells come down around everybody who fights.
        Hooks.attack(NS + ":bells", (m, t, a, tick) -> {
            ServerLevel level = (ServerLevel) m.level();
            if (tick % 12 == 0 && tick < 48) for (ServerPlayer o : players(level, m.position(), 24)) {
                Vec3 at = o.position().add(tick == 0 ? Vec3.ZERO : new Vec3(level.random.nextInt(7) - 3, 0, level.random.nextInt(7) - 3));
                Danger.ring(level, at, 2.2, 22, BRONZE);
                Sched.in(22, () -> {
                    if (!m.isAlive()) return;
                    Fx.popup(level, at.add(0, 1.5, 0), "DONG!", GOLD, 1.3f);
                    Fx.sound(level, at, Sounds.get("sfx.bell"), 1, 1.2f);
                    Vis.pillar(level, at, 2, 4, BRONZE, 8);
                    for (ServerPlayer p : players(level, at, 3)) if (p.position().subtract(at).horizontalDistance() < 2.2) m.strike(p, .7, a);
                });
            }
            return tick >= 60;
        });
        // The Sky Queen counts nothing, the players do: six hits, more when they are many.
        Hooks.attack(NS + ":arms", (m, t, a, tick) -> {
            ServerLevel level = (ServerLevel) m.level();
            UUID id = m.getUUID();
            int need = 4 + 2 * Math.max(1, players(level, m.position(), 30).size());
            if (tick == 0) {
                ARMS.put(id, 0);
                Danger.ring(level, m.position(), 20, 130, RED);
            }
            m.getNavigation().stop();
            m.setDeltaMovement(0, m.getDeltaMovement().y, 0);
            if (ARMS.getOrDefault(id, 0) >= need) {
                ARMS.remove(id);
                Danger.ring(level, m.position(), .1, 1, RED);
                Fx.popup(level, m.getEyePosition(), "CLANG! ARMS DOWN!", GOLD, 2);
                Fx.sound(level, m.position(), Sounds.get("sfx.clang"), 1.8f, .6f);
                m.stagger(120);
                return true;
            }
            if (tick % 26 == 0) Fx.popup(level, m.getEyePosition().add(0, 1, 0), "HIT HER! " + Math.max(1, need - ARMS.getOrDefault(id, 0)), tick > 70 ? RED : GOLD, 1.3f + tick / 160f);
            if (tick < 130) return false;
            ARMS.remove(id);
            Fx.popup(level, m.getEyePosition(), "CRUNCH!", RED, 2.4f);
            Fx.shake(level, m.position(), 40, 2.2f, 18);
            for (ServerPlayer p : players(level, m.position(), 20)) m.strike(p, 1.4, a);
            return true;
        });
    }

    /** Somebody hits the raised glass: all guests fall, and he stands there for a moment. */
    private static void clink(ServerLevel level, WkMob host) {
        TOAST.remove(host.getUUID());
        Fx.popup(level, host.getEyePosition(), "CLINK!", GOLD, 2);
        Fx.sound(level, host.position(), SoundEvents.GLASS_BREAK, 1.6f, 1.2f);
        for (WkMob g : creatures(level, host.position(), 40)) if (is(g, "banquet_guest")) {
            g.removeTag("party");
            g.kill();
        }
        host.stagger(80);
    }

    /** At two thirds and one third of his health the floor under the Bell Keeper breaks. While he sleeps all floors are whole. */
    private static void keeper(ServerLevel level, WkMob m) {
        UUID id = m.getUUID();
        Spread.Room r = room(level, m.blockPosition());
        if (r == null || asleep(m)) {
            FLOORS.remove(id);
            return;
        }
        BlockPos bed = dev.worldkeepers.dungeon.Dungeons.marks(level, m.blockPosition(), "miniboss").stream().findFirst().orElse(null);
        // The fight begins on top: until somebody is up there with him, he waits.
        if (bed != null && m.phase() == 0 && m.getHealth() >= m.getMaxHealth() && m.blockPosition().distManhattan(bed) > 3 && players(level, bed.getCenter(), 40).stream().noneMatch(p -> p.getY() > bed.getY() - 3 && r.box().isInside(p.blockPosition())))
            m.teleportTo(bed.getX() + .5, bed.getY(), bed.getZ() + .5);
        int done = FLOORS.getOrDefault(id, 0);
        if (m.phase() <= done) return;
        FLOORS.put(id, m.phase());
        Block tile = block("tower_floor");
        BoundingBox b = r.box();
        Map<Integer, List<BlockPos>> floors = new TreeMap<>(Comparator.reverseOrder());
        for (BlockPos q : BlockPos.betweenClosed(b.minX(), b.minY() + 1, b.minZ(), b.maxX(), b.maxY(), b.maxZ())) if (level.getBlockState(q).is(tile)) floors.computeIfAbsent(q.getY(), k -> new ArrayList<>()).add(q.immutable());
        if (floors.isEmpty()) return;
        // One floor for each phase, from the top, wherever he stands.
        List<Integer> ys = List.copyOf(floors.keySet());
        int broken = Math.min(m.phase() - done, ys.size());
        Falls falls = Falls.of(level);
        for (int y : ys.subList(0, broken)) {
            List<BlockPos> tiles = floors.get(y);
            for (int i = 0; i < tiles.size(); i++) {
                BlockState s = level.getBlockState(tiles.get(i));
                // A falling piece that lands would stay as a block, so it is gone before that.
                if (i % 17 == 0 && BlockPos.betweenClosedStream(tiles.get(i).below(3), tiles.get(i).below()).allMatch(level::isEmptyBlock)) {
                    FallingBlockEntity f = FallingBlockEntity.fall(level, tiles.get(i), s);
                    f.disableDrop();
                    Sched.in(10, f::discard);
                }
                falls.swap(level, tiles.get(i), Blocks.AIR.defaultBlockState(), s, 6000);
            }
        }
        // He may stand on the marble, which never breaks: he lands in the middle of the next floor.
        if (bed != null) m.teleportTo(bed.getX() + .5, (broken < ys.size() ? ys.get(broken) : b.minY()) + 1.5, bed.getZ() + .5);
        Fx.popup(level, m.getEyePosition(), "CRAAASH!", PALE, 2.2f);
        Fx.sound(level, m.position(), Sounds.get("sfx.thud"), 2, .5f);
        Fx.shake(level, m.position(), 40, 2.2f, 20);
        for (ServerPlayer p : level.players()) if (b.isInside(p.blockPosition())) {
            p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 50, 0, true, false));
            p.resetFallDistance();
        }
    }

    // --- blocks that are away for a while -----------------------------------------------------------------------------

    /** Saved, so that nothing stays missing when the game stops in between. */
    static final class Falls extends SavedData {
        private record Gone(BlockState now, BlockState back, long due) {}

        private final Map<BlockPos, Gone> gone = new HashMap<>();

        static Falls of(ServerLevel level) {
            return level.getDataStorage().computeIfAbsent(new Factory<>(Falls::new, Falls::read, null), "false_heaven_falls");
        }

        private static Falls read(CompoundTag tag, HolderLookup.Provider lookup) {
            Falls f = new Falls();
            var blocks = lookup.lookupOrThrow(Registries.BLOCK);
            for (var t : tag.getList("gone", 10)) {
                CompoundTag c = (CompoundTag) t;
                f.gone.put(BlockPos.of(c.getLong("at")), new Gone(NbtUtils.readBlockState(blocks, c.getCompound("now")), NbtUtils.readBlockState(blocks, c.getCompound("back")), c.getLong("due")));
            }
            return f;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
            ListTag list = new ListTag();
            gone.forEach((p, g) -> {
                CompoundTag c = new CompoundTag();
                c.putLong("at", p.asLong());
                c.put("now", NbtUtils.writeBlockState(g.now));
                c.put("back", NbtUtils.writeBlockState(g.back));
                c.putLong("due", g.due);
                list.add(c);
            });
            tag.put("gone", list);
            return tag;
        }

        void swap(ServerLevel level, BlockPos p, BlockState now, BlockState back, int ticks) {
            level.setBlock(p, now, Block.UPDATE_CLIENTS);
            gone.put(p.immutable(), new Gone(now, back, level.getGameTime() + ticks));
            setDirty();
        }

        /** Puts one back at once. */
        void now(ServerLevel level, BlockPos p) {
            Gone g = gone.remove(p);
            if (g != null) level.setBlock(p, g.back, Block.UPDATE_CLIENTS);
            setDirty();
        }

        void restore(ServerLevel level) {
            if (gone.isEmpty()) return;
            long time = level.getGameTime();
            Block tile = block("tower_floor");
            List<WkMob> keepers = gone.values().stream().noneMatch(g -> g.back.is(tile)) ? List.of() : level.players().stream().flatMap(p -> creatures(level, p.position(), 60).stream()).filter(m -> is(m, "bellkeeper") && !asleep(m)).distinct().toList();
            for (BlockPos p : List.copyOf(gone.keySet())) {
                Gone g = gone.get(p);
                boolean floor = g.back.is(tile);
                if (!level.isLoaded(p) || !floor && g.due > time || floor && keepers.stream().anyMatch(m -> m.blockPosition().closerThan(p, 48))) continue;
                if (!g.back.isAir() && !level.getEntitiesOfClass(LivingEntity.class, new AABB(p)).isEmpty()) continue;
                gone.remove(p);
                if (level.getBlockState(p).is(g.now.getBlock())) level.setBlock(p, g.back, Block.UPDATE_CLIENTS);
                setDirty();
            }
        }
    }
}
