package dev.worldkeepers.worlds;

import dev.emi.trinkets.api.SlotReference;
import dev.emi.trinkets.api.Trinket;
import dev.emi.trinkets.api.TrinketEnums;
import dev.emi.trinkets.api.TrinketsApi;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.combat.Accessories;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.Danger;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** On the Moon everybody is light: they jump high, fall slowly, and many things can lift them. Boot Weights, or sneaking with the Moon Springs, keep them down. */
final class BorrowedMoon {
    static final String NS = "borrowed_moon";
    /** How far a Lift Stone carries, and the wind in the Tall Office. */
    static final int LIFT = 12, WIND = 72;
    private static final int PIE = 20 * 60 * 5;
    private static final ResourceLocation MOD = ResourceLocation.fromNamespaceAndPath(NS, "weight");

    /** How the body moves: gravity and jump as a share on top of the usual, blocks one may fall for free, resistance to pushes. */
    enum Gait {
        EARTH(0, 0, 0, 0), LIGHT(-.65, .2, 200, 0), HEAVY(0, 0, 4, 1), SPRUNG(-.65, 1, 200, 0), SPRUNG_AT_HOME(0, .9, 200, 0);

        final double gravity, jump, fall, firm;

        Gait(double gravity, double jump, double fall, double firm) {
            this.gravity = gravity;
            this.jump = jump;
            this.fall = fall;
            this.firm = firm;
        }
    }

    private static final class Moon {
        Gait gait = Gait.EARTH;
        long pinned;
        /** The next landing is forgiven. Whoever has just come here may be falling already. */
        boolean soft = true;
        List<BlockPos> dust = List.of();
    }

    private static final Map<UUID, Moon> MOONS = new HashMap<>();
    /** The whale while she hangs in the air, and until when. How many anchors are out. */
    private static final Map<UUID, Long> HANGING = new HashMap<>();
    private static final Map<UUID, Integer> ANCHORS = new HashMap<>();
    private static final Map<UUID, Vec3> SPOT = new HashMap<>();
    private static final Map<UUID, Set<Long>> CORDS = new HashMap<>();
    static Holder<MobEffect> fed;

    private BorrowedMoon() {}

    static void init() {
        fed = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, ResourceLocation.fromNamespaceAndPath(NS, "heavy_dinner"), new MobEffect(MobEffectCategory.BENEFICIAL, 0xD59A4E) {});
        TrinketsApi.registerTrinket(item("moon_springs"), new Trinket() {
            @Override
            public TrinketEnums.DropRule getDropRule(ItemStack stack, SlotReference ref, LivingEntity who) {
                return TrinketEnums.DropRule.KEEP;
            }
        });
        Hooks.rule(NS, new Hooks.Rule() {
            @Override
            public void tick(ServerPlayer p) {
                BorrowedMoon.tick(p, of(p));
            }

            @Override
            public void enter(ServerPlayer p) {
                of(p).soft = true;
            }
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                if (p.tickCount % 10 == 0) pie(p);
                walk(p, of(p));
            }
        });
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((e, source, amount) -> !(e instanceof ServerPlayer p) || !source.is(DamageTypes.FALL) || !sprung(p) && !(here(p) && of(p).soft));
        ServerLivingEntityEvents.AFTER_DEATH.register((e, source) -> {
            if (e instanceof ServerPlayer p) MOONS.remove(p.getUUID());
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> MOONS.remove(handler.player.getUUID()));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> List.of(MOONS, HANGING, ANCHORS, SPOT, CORDS).forEach(Map::clear));
        UseEntityCallback.EVENT.register((player, level, hand, e, hit) -> {
            if (!(player instanceof ServerPlayer p) || hand != InteractionHand.MAIN_HAND || !(e instanceof WkMob m) || !m.contentId().equals(NS + ":fathom")) return InteractionResult.PASS;
            if (!pull(p, m)) tell(p, HANGING.containsKey(m.getUUID()) ? "Jump up to her and pull." : "Wait until she hangs still in the air.");
            return InteractionResult.SUCCESS;
        });
        Hooks.use(NS + ":boots", (p, level, pos, stack) -> {
            if (!here(p)) tell(p, "Boot Weights only pull on the Moon.");
            else {
                CompoundTag mine = Keeper.of(p).sub("moon");
                boolean on = !mine.getBoolean("heavy");
                mine.putBoolean("heavy", on);
                tell(p, on ? "Heavy. Nothing lifts you, but you jump low." : "Light. You jump high and fall slowly.");
                Fx.sound(level, p.position(), on ? SoundEvents.ANVIL_LAND : SoundEvents.CHAIN_BREAK, .4f, on ? 1.4f : 1.2f);
            }
            return true;
        });
        Hooks.use(NS + ":springs", (p, level, pos, stack) -> {
            int slot = p.getInventory().findSlotMatchingItem(stack);
            boolean worn = slot >= 0 && Accessories.wear(p, "springs", slot);
            tell(p, worn ? "You wear the Moon Springs now. Jump! Sneak to be heavy." : "You already wear Moon Springs.");
            return true;
        });
        Hooks.use(NS + ":cord", (p, level, pos, stack) -> pos == null || cord(p, level, pos));
        attacks();
        effects();
        BorrowedMoonRelics.init();
        BorrowedMoonExtra.init();
    }

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(NS, id));
    }

    private static Moon of(ServerPlayer p) {
        return MOONS.computeIfAbsent(p.getUUID(), k -> new Moon());
    }

    private static boolean here(Entity e) {
        return Worldkeepers.ns(e.level()).equals(NS);
    }

    private static String id(BlockState s) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(s.getBlock());
        return id.getNamespace().equals(NS) ? id.getPath() : "";
    }

    private static void tell(ServerPlayer p, String text) {
        p.displayClientMessage(Component.literal(text), true);
    }

    private static void quiet(LivingEntity e, Holder<MobEffect> effect, int ticks, int amp) {
        e.addEffect(new MobEffectInstance(effect, ticks, amp, true, false, false));
    }

    // --- light and heavy ----------------------------------------------------------------------------------------------

    static boolean sprung(ServerPlayer p) {
        ItemStack s = Accessories.tool(p, "springs");
        return s != null && s.is(item("moon_springs"));
    }

    /** Boot Weights switched on, or sneaking with the Moon Springs. */
    static boolean heavy(ServerPlayer p) {
        return here(p) && (sprung(p) ? p.isShiftKeyDown() : Keeper.of(p).sub("moon").getBoolean("heavy") && p.getInventory().contains(new ItemStack(item("weighted_boots"))));
    }

    /** Nothing lifts who is heavy, or has eaten a Heavy Fish Pie. */
    static boolean firm(Entity e) {
        return !(e instanceof ServerPlayer p) || p.hasEffect(fed) || heavy(p);
    }

    static Gait gait(ServerPlayer p) {
        if (!here(p)) return sprung(p) ? Gait.SPRUNG_AT_HOME : Gait.EARTH;
        return heavy(p) ? Gait.HEAVY : sprung(p) ? Gait.SPRUNG : Gait.LIGHT;
    }

    private static void walk(ServerPlayer p, Moon m) {
        Gait now = gait(p);
        AttributeInstance jump = p.getAttribute(Attributes.JUMP_STRENGTH);
        if (now == m.gait && (now == Gait.EARTH || jump != null && jump.hasModifier(MOD))) return;
        m.gait = now;
        set(p, Attributes.GRAVITY, now.gravity, Operation.ADD_MULTIPLIED_TOTAL, now);
        set(p, Attributes.JUMP_STRENGTH, now.jump, Operation.ADD_MULTIPLIED_TOTAL, now);
        set(p, Attributes.SAFE_FALL_DISTANCE, now.fall, Operation.ADD_VALUE, now);
        set(p, Attributes.KNOCKBACK_RESISTANCE, now.firm, Operation.ADD_VALUE, now);
    }

    private static void set(ServerPlayer p, Holder<Attribute> a, double v, Operation op, Gait gait) {
        AttributeInstance i = p.getAttribute(a);
        if (i == null) return;
        if (gait == Gait.EARTH) i.removeModifier(MOD);
        else i.addOrUpdateTransientModifier(new AttributeModifier(MOD, v, op));
    }

    /** Whoever ate a Heavy Fish Pie since the last look has it inside, in any world. */
    private static void pie(ServerPlayer p) {
        int eaten = p.getStats().getValue(Stats.ITEM_USED.get(item("carp_pie")));
        CompoundTag mine = Keeper.of(p).sub("moon");
        if (mine.contains("pie") && eaten > mine.getInt("pie")) p.addEffect(new MobEffectInstance(fed, PIE, 0, false, false, true));
        mine.putInt("pie", eaten);
    }

    private static void tick(ServerPlayer p, Moon m) {
        ServerLevel level = p.serverLevel();
        if (m.soft) {
            p.resetFallDistance();
            if (p.onGround()) m.soft = false;
        }
        if (m.pinned > level.getGameTime()) {
            if (!p.onGround() && p.getKnownMovement().y > .05) {
                m.pinned = 0;
                p.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
                Fx.popup(level, p.position().add(0, 1.6, 0), "FREE!", 0x93A0AE, 1.2f);
            } else quiet(p, MobEffects.MOVEMENT_SLOWDOWN, 5, 6);
        }
        lift(p, m);
        dust(p, m);
        for (WkMob w : hanging(level)) if (!p.onGround() && p.getBoundingBox().inflate(.6).intersects(w.getBoundingBox())) pull(p, w);
    }

    /** Over a Lift Stone light people rise. Whoever drifts off it may fall from as high, so that landing is free. */
    private static void lift(ServerPlayer p, Moon m) {
        if (p.isPassenger() || p.getAbilities().flying || p.isSpectator() || firm(p)) return;
        BlockPos.MutableBlockPos pos = p.blockPosition().mutable();
        for (int i = 0; i < WIND; i++) {
            BlockState s = p.level().getBlockState(pos.move(0, -1, 0));
            if (s.isAir() || s.getCollisionShape(p.level(), pos).isEmpty()) continue;
            String id = id(s);
            if (!(id.equals("wind_stone") || id.equals("lift_stone") && i < LIFT)) return;
            m.soft = true;
            if (!p.isShiftKeyDown()) quiet(p, MobEffects.LEVITATION, 4, id.equals("wind_stone") ? 14 : 5);
            return;
        }
    }

    /** White dust over every stone near a player that can lift somebody. */
    private static void dust(ServerPlayer p, Moon m) {
        if (p.tickCount % 60 == 0) {
            List<BlockPos> found = new ArrayList<>();
            BlockPos me = p.blockPosition();
            for (BlockPos b : BlockPos.betweenClosed(me.offset(-14, -10, -14), me.offset(14, 3, 14))) {
                String id = id(p.level().getBlockState(b));
                if (id.equals("lift_stone") || id.equals("wind_stone")) found.add(b.immutable());
            }
            m.dust = found;
        }
        if (p.tickCount % 3 != 0) return;
        for (BlockPos b : m.dust) if (p.getRandom().nextInt(3) == 0) p.serverLevel().sendParticles(p, ParticleTypes.END_ROD, false, b.getX() + p.getRandom().nextDouble(), b.getY() + 1.1, b.getZ() + p.getRandom().nextDouble(), 0, 0, 1, 0, .16);
    }

    // --- the anchors of the whale -------------------------------------------------------------------------------------

    private static List<WkMob> hanging(ServerLevel level) {
        if (HANGING.isEmpty()) return List.of();
        List<WkMob> out = new ArrayList<>();
        HANGING.entrySet().removeIf(h -> {
            if (h.getValue() < level.getGameTime()) return true;
            if (level.getEntity(h.getKey()) instanceof WkMob w && w.isAlive()) out.add(w);
            return false;
        });
        return out;
    }

    /** One anchor for each time she hangs still. The fourth one frees her, whatever her health says. */
    private static boolean pull(ServerPlayer p, WkMob e) {
        ServerLevel level = p.serverLevel();
        if (HANGING.getOrDefault(e.getUUID(), 0L) < level.getGameTime() || p.onGround() || p.distanceTo(e) > 14) return false;
        HANGING.remove(e.getUUID());
        if (e.getHealth() >= e.getMaxHealth() * .99f) ANCHORS.remove(e.getUUID());
        int n = ANCHORS.merge(e.getUUID(), 1, Integer::sum);
        Fx.popup(level, e.getEyePosition(), n >= 4 ? "THE LAST ONE!" : "CLANG", 0xE9F2C9, 2);
        Fx.sound(level, e.position(), SoundEvents.ANVIL_LAND, 1.5f, .5f);
        Fx.shake(level, e.position(), 40, 1.5f, 14);
        if (n >= 4) {
            ANCHORS.remove(e.getUUID());
            e.finish(p);
            return true;
        }
        // Never enough to end it before the last anchor.
        e.hurt(level.damageSources().indirectMagic(p, p), (float) Math.min(e.whole() * .2, e.whole() * e.getHealth() / e.getMaxHealth() * .6));
        e.stagger(60);
        for (ServerPlayer o : level.getPlayers(o -> o.distanceTo(e) < 40)) tell(o, (4 - n) + (n == 3 ? " anchor" : " anchors") + " left");
        return true;
    }

    // --- the red cords ------------------------------------------------------------------------------------------------

    private static boolean cord(ServerPlayer p, ServerLevel level, BlockPos pos) {
        WkMob thief = MobSystem.find(level, NS + ":hale");
        Fx.sound(level, Vec3.atCenterOf(pos), SoundEvents.BELL_BLOCK, 1, .6f);
        if (thief == null || !thief.isAlive() || thief.getTarget() == null || !thief.closerThan(p, 70)) {
            tell(p, "Nothing happens. Pull it when the Moon Thief is here.");
            return true;
        }
        Set<Long> used = CORDS.computeIfAbsent(thief.getUUID(), k -> new HashSet<>());
        if (!used.add(new BlockPos(pos.getX(), 0, pos.getZ()).asLong())) {
            tell(p, "This one is loose already. Pull another cord.");
            return true;
        }
        Fx.popup(level, Vec3.atCenterOf(pos), "SNAP!", 0xB0463C, 1.6f);
        thief.stagger(120);
        thief.hurt(level.damageSources().indirectMagic(p, p), (float) thief.whole() * .04f);
        if (used.size() >= 5) Sched.in(300, used::clear);
        return true;
    }

    // --- attacks ------------------------------------------------------------------------------------------------------

    private static void attack(String id, Hooks.Attack a) {
        Hooks.attack(NS + ":" + id, (mob, target, json, t) -> !(mob.level() instanceof ServerLevel) || target == null || !target.isAlive() || a.tick(mob, target, json, t));
    }

    private static List<ServerPlayer> near(WkMob mob, Vec3 at, double r) {
        return ((ServerLevel) mob.level()).getPlayers(p -> p.position().distanceTo(at) <= r && mob.mayHit(p));
    }

    private static void pop(WkMob mob, Vec3 at, String text, int color) {
        Fx.popup((ServerLevel) mob.level(), at.add(0, 1.6, 0), text, color, 1.5f);
    }

    /** The height of the ground under somebody who may be in the middle of a jump. */
    private static double floor(LivingEntity e) {
        BlockPos.MutableBlockPos pos = e.blockPosition().mutable();
        for (int i = 0; i < 16; i++) if (!e.level().getBlockState(pos.move(0, -1, 0)).getCollisionShape(e.level(), pos).isEmpty()) return pos.getY() + 1;
        return e.getY();
    }

    /** The shape on the ground before an attack lands, with white dust when it lifts. True while it is still only a warning. */
    private static boolean warn(WkMob mob, double radius, int t, int ticks, int color, boolean lifts) {
        ServerLevel level = (ServerLevel) mob.level();
        if (t == 0) Danger.ring(level, mob.position(), radius, ticks, color);
        if (lifts && t < ticks && t % 2 == 0) for (int i = 0; i < 12; i++) {
            double a = level.random.nextDouble() * Math.PI * 2, r = Math.sqrt(level.random.nextDouble()) * radius;
            level.sendParticles(ParticleTypes.END_ROD, mob.getX() + Math.cos(a) * r, mob.getY() + .2, mob.getZ() + Math.sin(a) * r, 0, 0, 1, 0, .22);
        }
        return t < ticks;
    }

    /** The floor leans and everybody slides that way, heavy people hardly. */
    private static boolean tilt(WkMob mob, int t, int ticks, ParticleOptions dust) {
        ServerLevel level = (ServerLevel) mob.level();
        if (t == 0) {
            SPOT.put(mob.getUUID(), Vec3.directionFromRotation(0, 90 * mob.getRandom().nextInt(4)));
            Fx.shake(level, mob.position(), 40, 1.6f, 20);
        }
        Vec3 dir = SPOT.getOrDefault(mob.getUUID(), new Vec3(1, 0, 0));
        for (ServerPlayer p : near(mob, mob.position(), 40)) {
            if (t % 4 == 0) Fx.line(level, dust, p.position().add(0, .3, 0), p.position().add(dir.scale(5)).add(0, .3, 0), .8);
            // Every fifth tick, so that walking against it still counts.
            if (t <= 14 || t % 5 != 0) continue;
            Vec3 v = p.getKnownMovement();
            Fx.launch(p, new Vec3(v.x * .6, Math.min(v.y, .1), v.z * .6).add(dir.scale(firm(p) ? .08 : .42)));
        }
        if (t < ticks) return false;
        SPOT.remove(mob.getUUID());
        return true;
    }

    private static void attacks() {
        attack("sinker", (mob, target, json, t) -> {
            if (mob.distanceTo(target) > 5) return true;
            if (target instanceof ServerPlayer p && !heavy(p)) {
                pop(mob, mob.position(), "...?", 0xBFE3FF);
                mob.stagger(30);
            } else mob.strike(target, 1.2, json);
            return true;
        });
        attack("wrap", (mob, target, json, t) -> {
            if (t == 0 && mob.distanceTo(target) > 4) return true;
            if (firm(target)) {
                pop(mob, mob.position(), "TOO HEAVY", 0xC89B3C);
                mob.stagger(60);
                return true;
            }
            if (t % 4 == 0) Fx.launch(target, new Vec3(0, .32, 0));
            mob.setPos(target.getX(), target.getY() + .9, target.getZ());
            if (t < 44) return false;
            mob.strike(target, .6, json);
            return true;
        });
        attack("fall_up", (mob, target, json, t) -> {
            if (warn(mob, 1.6 + mob.getBbWidth() / 2, t, 14, 0xF4F2EA, true)) return false;
            AABB square = mob.getBoundingBox().inflate(1.6, 2.5, 1.6);
            for (LivingEntity e : mob.level().getEntitiesOfClass(LivingEntity.class, square, e -> e != mob && (mob.mayHit(e) || e instanceof WkMob w && w.kind().equals("mob")))) {
                if (e instanceof ServerPlayer && firm(e)) continue;
                Fx.launch(e, new Vec3(0, .95, 0));
                pop(mob, e.position(), "WHOOP", 0xF4F2EA);
                if (e instanceof ServerPlayer) mob.strike(e, .5, json);
            }
            return true;
        });
        attack("staple", (mob, target, json, t) -> {
            if (warn(mob, 5 + mob.getBbWidth() / 2, t, 14, 0x5C6672, false)) return false;
            if (mob.distanceTo(target) > 5 + mob.getBbWidth() / 2 || !mob.strike(target, .7, json) || !(target instanceof ServerPlayer p)) return true;
            of(p).pinned = p.level().getGameTime() + 80;
            pop(mob, p.position(), "STAPLED", 0x5C6672);
            tell(p, "Your feet are stapled to the floor. Jump!");
            return true;
        });
        // Light people fly up. Whoever stays on the ground finds him out of breath.
        attack("crow", (mob, target, json, t) -> {
            if (warn(mob, 17, t, 16, 0xE8C33B, true)) return false;
            pop(mob, mob.getEyePosition(), "DOO!", 0xE8C33B);
            Fx.shake((ServerLevel) mob.level(), mob.position(), 24, 1.4f, 14);
            boolean stood = false;
            for (ServerPlayer p : near(mob, mob.position(), 17)) {
                if (firm(p)) stood = true;
                else {
                    mob.strike(p, .4, json);
                    Fx.launch(p, new Vec3(0, .85, 0));
                }
            }
            if (stood) {
                mob.stagger(80);
                near(mob, mob.position(), 20).forEach(p -> tell(p, "He is out of breath. Hit him!"));
            }
            return true;
        });
        attack("tilt", (mob, target, json, t) -> tilt(mob, t, 55, ParticleTypes.WAX_ON));
        attack("roll", (mob, target, json, t) -> tilt(mob, t % 61, 60, ParticleTypes.END_ROD) && t > 61);
        attack("up", (mob, target, json, t) -> {
            if (warn(mob, 20, t, 16, 0xFFE07A, true)) return false;
            for (ServerPlayer p : near(mob, mob.position(), 40)) {
                if (firm(p)) continue;
                quiet(p, MobEffects.LEVITATION, 34, 6);
                of(p).soft = true;
                mob.strike(p, .5, json);
            }
            Fx.shake((ServerLevel) mob.level(), mob.position(), 40, 1.6f, 20);
            return true;
        });
        // A wave runs over the basin. One jumps over it.
        attack("bow_wave", (mob, target, json, t) -> {
            ServerLevel level = (ServerLevel) mob.level();
            if (t == 0) {
                SPOT.put(mob.getUUID(), target.position().subtract(mob.position()).multiply(1, 0, 1).normalize());
                Vec3 d = SPOT.get(mob.getUUID());
                Danger.line(level, new Vec3(mob.getX(), floor(target), mob.getZ()), Math.toDegrees(Math.atan2(-d.x, d.z)), 38, 20, 16, 0x2F6C7D);
            }
            if (t < 16) return false;
            Vec3 dir = SPOT.getOrDefault(mob.getUUID(), new Vec3(1, 0, 0)), at = new Vec3(mob.getX(), floor(target), mob.getZ()).add(dir.scale(4 + (t - 16) * .9)), side = new Vec3(-dir.z, 0, dir.x);
            Fx.line(level, ParticleTypes.SPLASH, at.add(side.scale(-10)).add(0, .6, 0), at.add(side.scale(10)).add(0, .6, 0), .5);
            Fx.line(level, ParticleTypes.CLOUD, at.add(side.scale(-10)).add(0, 1, 0), at.add(side.scale(10)).add(0, 1, 0), 1.5);
            for (ServerPlayer p : near(mob, at, 11)) {
                Vec3 d = p.position().subtract(at);
                if (Math.abs(d.dot(dir)) > 1.2 || d.y > 1.4 || d.y < -3) continue;
                mob.strike(p, 1, json);
                Fx.launch(p, dir.scale(.6).add(0, .4, 0));
            }
            if (t < 54) return false;
            SPOT.remove(mob.getUUID());
            return true;
        });
        // She goes up, hangs still for three seconds, and comes down on the ring.
        attack("breach", (mob, target, json, t) -> {
            ServerLevel level = (ServerLevel) mob.level();
            if (t == 0) SPOT.put(mob.getUUID(), new Vec3(target.getX(), floor(target), target.getZ()));
            Vec3 c = SPOT.getOrDefault(mob.getUUID(), target.position()), top = c.add(0, 6, 0);
            boolean pulled = t > 24 && t < 90 && !HANGING.containsKey(mob.getUUID());
            if (pulled) {
                SPOT.remove(mob.getUUID());
                return true;
            }
            if (t < 90) mob.setDeltaMovement(top.subtract(mob.position()).scale(t < 24 ? .16 : .1));
            else mob.setDeltaMovement(0, -1.3, 0);
            if (t == 24) {
                HANGING.put(mob.getUUID(), level.getGameTime() + 65);
                near(mob, mob.position(), 40).forEach(p -> tell(p, "She hangs still. Jump up and pull an anchor out!"));
            }
            if (t == 60) Danger.ring(level, c, 9, 34, 0xBFE6EE);
            if (t > 24 && t % 8 == 0) Fx.ring(level, ParticleTypes.SPLASH, c.add(0, .3, 0), 8, 40);
            if (t < 90 || t < 100 && mob.getY() > c.y + 1) return false;
            SPOT.remove(mob.getUUID());
            HANGING.remove(mob.getUUID());
            pop(mob, c, "SPLASH!", 0xBFE6EE);
            Fx.shake(level, c, 40, 2.4f, 20);
            for (ServerPlayer p : near(mob, c, 9)) {
                mob.strike(p, 1.4, json);
                Fx.launch(p, p.position().subtract(c).multiply(1, 0, 1).normalize().scale(.8).add(0, .6, 0));
            }
            return true;
        });
    }

    // --- what one wears -----------------------------------------------------------------------------------------------

    private static void effects() {
        Hooks.effect(NS + ":paperweight", new Hooks.Effect() {
            @Override
            public float hurt(ServerPlayer p, DamageSource source, float damage) {
                if (source.getEntity() != null) Sched.in(1, () -> Fx.launch(p, p.getDeltaMovement().multiply(.3, .5, .3)));
                return damage;
            }
        });
        Hooks.effect(NS + ":cuff", new Hooks.Effect() {
            @Override
            public float hit(ServerPlayer p, LivingEntity target, float damage) {
                p.heal(.5f);
                return damage;
            }
        });
    }
}
