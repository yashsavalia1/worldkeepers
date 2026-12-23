package dev.worldkeepers.pantry;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.combat.*;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.WkMob;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.*;

import static dev.worldkeepers.pantry.PantrySystem.*;
import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.*;
import static net.minecraft.world.entity.ai.attributes.Attributes.*;

/** What is swallowed. */
final class Drinks {
    private record Past(Vec3 at, float yaw, float health, ServerLevel level) {}

    private static final Map<UUID, Deque<Past>> PAST = new HashMap<>();
    private static final Map<UUID, Helper> TWINS = new HashMap<>();
    private static final Map<UUID, Integer> MIDAS = new HashMap<>();
    /** Highest point of the current jump. */
    private static final Map<UUID, Double> PEAK = new HashMap<>();
    /** Last x+z of a giant, so a stomp knows the player walked. */
    private static final Map<UUID, Double> STEP = new HashMap<>();

    private Drinks() {}

    static void init() {
        drink("mouse_tonic", 200, (p, s, at) -> mouse(p));
        drink("giant_broth", 300, (p, s, at) -> giant(p, 300));
        drink("ghost_milk", 40, (p, s, at) -> ghost(p));
        drink("twin_cordial", 400, (p, s, at) -> twin(p));
        drink("time_treacle", 400, (p, s, at) -> treacle(p));
        drink("moonshine", 200, (p, s, at) -> moon(p));
        drink("shadow_cordial", 160, (p, s, at) -> shadow(p));
        drink("ten_ago", 500, (p, s, at) -> back(p));
        drink("statue_syrup", 300, (p, s, at) -> statue(p));
        once("back_pay", 400, (p, s, at) -> payday(p));
        drink("listeners_squash", 200, (p, s, at) -> bat(p));
        drink("tea_for_two", 300, (p, s, at) -> tea(p));
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % 5 == 0) for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                Deque<Past> past = PAST.computeIfAbsent(p.getUUID(), k -> new ArrayDeque<>());
                if (p.isAlive()) past.addLast(new Past(p.position(), p.getYRot(), p.getHealth(), p.serverLevel()));
                while (past.size() > 41) past.removeFirst();
            }
            Temp.tick(server);
        });
        CombatSystem.LISTENERS.add(new CombatSystem.Listener() {
            @Override
            public void landed(ServerPlayer p, LivingEntity t, ItemStack weapon, float damage, boolean heavy) {
                Helper h = TWINS.get(p.getUUID());
                if (h == null || !h.isAlive() || h.level() != p.level()) return;
                h.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                Blows.later(p, 4, o -> {
                    List<LivingEntity> near = Blows.around(o, h.position(), 4.5);
                    LivingEntity e = near.isEmpty() ? t : near.getFirst();
                    if (!e.isAlive()) return;
                    Vis.beam(o.serverLevel(), h.getEyePosition(), mid(e), .1f, 0x4C8FE2, 5);
                    Blows.hurt(o, e, damage * .5f);
                });
            }
        });
        net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AFTER_DEATH.register((e, source) -> {
            if (!(source.getEntity() instanceof ServerPlayer p) || !is(p, "payday") || !(e instanceof net.minecraft.world.entity.monster.Enemy || e instanceof WkMob)) return;
            ServerLevel level = p.serverLevel();
            int n = big(e, null) ? 6 : p.getRandom().nextInt(3) == 0 ? 2 : 1;
            for (int i = 0; i < n; i++) {
                var coin = new net.minecraft.world.entity.item.ItemEntity(level, e.getX(), e.getY(.5), e.getZ(), stack("worldkeepers:coin", 1));
                coin.setDeltaMovement(p.getRandom().nextGaussian() * .16, .38, p.getRandom().nextGaussian() * .16);
                level.addFreshEntity(coin);
            }
            puff(level, mid(e), ParticleTypes.WAX_ON, 24, .5, 2);
            sound(level, e.position(), "sfx.coin", 1.2f, 1);
            word(level, top(e), "WITH INTEREST!", GOLD, 1.4f);
            if (MIDAS.merge(p.getUUID(), 1, Integer::sum) >= 6) unform(p, "payday", true);
        });
    }

    private static void drink(String id, int rest, Use use) {
        PantrySystem.HOW.put(id, "Right click drinks it.");
        once(id, rest, (p, s, at) -> {
            if (!use.go(p, s, at)) return false;
            sound(p, "sfx.cork", 1, 1);
            Blows.later(p, 5, o -> sound(o, "sfx.gulp", 1, 1));
            return true;
        });
    }

    static void forget(ServerPlayer p) {
        PAST.remove(p.getUUID());
        PEAK.remove(p.getUUID());
        STEP.remove(p.getUUID());
        MIDAS.remove(p.getUUID());
        Helper h = TWINS.remove(p.getUUID());
        if (h != null) h.home();
    }

    private static boolean mouse(ServerPlayer p) {
        unform(p, "giant", false);
        ServerLevel level = p.serverLevel();
        sound(p, "sfx.slide_up", 1, 1.8f);
        halo(p, ParticleTypes.POOF, 10);
        word(level, top(p), "squeak!", 0xF0A0B0, .9f);
        form(p, "mouse", 600, o -> {
            if (o.tickCount % 10 != 0) return;
            for (Mob m : o.serverLevel().getEntitiesOfClass(Mob.class, o.getBoundingBox().inflate(24), m -> m.getTarget() == o)) {
                if (big(m, "Something is down there. I can hear it chew.") || m.distanceTo(o) < 2.5) continue;
                m.setTarget(null);
                word(o.serverLevel(), top(m), "?", WHITE, 1);
            }
        }, o -> grown(o, "FULL SIZE!"), SCALE, -.82, ADD_MULTIPLIED_TOTAL, SAFE_FALL_DISTANCE, 20, ADD_VALUE, STEP_HEIGHT, .4, ADD_VALUE);
        return true;
    }

    private static void grown(ServerPlayer p, String text) {
        halo(p, ParticleTypes.POOF, 10);
        sound(p, "sfx.pop", 1, .8f);
        word(p.serverLevel(), top(p), text, WHITE, 1.1f);
    }

    static boolean giant(ServerPlayer p, int ticks) {
        unform(p, "mouse", false);
        double scale = 2.8;
        while (scale > 1.25 && !room(p, scale)) scale -= .15;
        if (scale <= 1.25) return no(p, "The ceiling has something against this. Go outside.");
        ServerLevel level = p.serverLevel();
        sound(p, "sfx.slide_up", 1.2f, .6f);
        sound(p, "sfx.roar", 1, .8f);
        Vis.ring(level, p.position().add(0, .1, 0), 5, GOLD, 14);
        word(level, p.position().add(0, 1.9 * scale + .6, 0), "WHO IS TALL NOW?", GOLD, 2);
        form(p, "giant", ticks, o -> {
            if (o.tickCount % 11 != 0 || !o.onGround()) return;
            Vec3 v = o.position();
            boolean walks = STEP.put(o.getUUID(), v.x + v.z) instanceof Double d && Math.abs(d - v.x - v.z) > .4;
            if (!walks) return;
            Vis.ring(o.serverLevel(), v.add(0, .1, 0), 3.2f, 0xC8A060, 8);
            puff(o.serverLevel(), v.add(0, .2, 0), ParticleTypes.CAMPFIRE_COSY_SMOKE, 5, .9, .01);
            sound(o, "sfx.step_beast", 1.2f, .7f);
            Fx.shake(o.serverLevel(), v, 14, .5f, 5);
            for (LivingEntity e : Blows.around(o, v, 3.4)) {
                big(e, "Finally, somebody my size.");
                Blows.hurt(o, e, power(o) * .55f);
                Blows.push(e, flat(e.position().subtract(v)).scale(.45).add(0, .3, 0));
            }
        }, o -> {
            STEP.remove(o.getUUID());
            grown(o, "aw.");
        }, SCALE, scale - 1, ADD_MULTIPLIED_TOTAL, STEP_HEIGHT, 1, ADD_VALUE, ENTITY_INTERACTION_RANGE, 2.5, ADD_VALUE, BLOCK_INTERACTION_RANGE, 2.5, ADD_VALUE, KNOCKBACK_RESISTANCE, 1, ADD_VALUE, MOVEMENT_SPEED, .2, ADD_MULTIPLIED_TOTAL, SAFE_FALL_DISTANCE, 12, ADD_VALUE, JUMP_STRENGTH, .14, ADD_VALUE, ATTACK_DAMAGE, 4, ADD_VALUE);
        return true;
    }

    private static boolean ghost(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3i d = p.getXRot() > 60 ? new Vec3i(0, -1, 0) : p.getXRot() < -60 ? new Vec3i(0, 1, 0) : p.getDirection().getNormal();
        BlockPos at = p.blockPosition();
        boolean wall = false;
        for (int i = 1; i <= 14; i++) {
            at = at.offset(d);
            if (level.isOutsideBuildHeight(at) || !level.getWorldBorder().isWithinBounds(at)) break;
            boolean free = free(level, at) && free(level, at.above());
            if (!wall && free) {
                if (i >= 3 && d.getY() == 0) return no(p, "Stand closer to the wall.");
                continue;
            }
            wall = true;
            for (BlockPos c : new BlockPos[]{at, at.above()}) if (level.getBlockState(c).getDestroySpeed(level, c) < 0) return no(p, "Somebody really meant this wall. Not even ghosts.");
            if (!free) continue;
            Vec3 from = mid(p), to = Vec3.atBottomCenterOf(at);
            puff(level, from, ParticleTypes.SOUL, 12, .4, .04);
            p.teleportTo(to.x, to.y, to.z);
            p.resetFallDistance();
            p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 40, 0, false, false));
            Vis.beam(level, from, to.add(0, 1, 0), .8f, 0xDCEBFF, 14);
            halo(p, ParticleTypes.SOUL, 8);
            sound(p, "sfx.blink", 1, .7f);
            sound(p, "voice.ghost.idle", 1, 1.2f);
            word(level, to.add(0, 2.3, 0), "BOO.", 0xDCEBFF, 1.5f);
            Fx.flash(p, 0x60DCEBFF, 12);
            return true;
        }
        return no(p, wall ? "This is not a wall, this is a mountain." : "Look at a wall. Or a floor.");
    }

    private static boolean free(ServerLevel level, BlockPos c) {
        BlockState s = level.getBlockState(c);
        return s.getCollisionShape(level, c).isEmpty() && s.getFluidState().isEmpty();
    }

    private static Vec3 beside(ServerPlayer p) {
        return p.position().add(Vec3.directionFromRotation(0, p.getYRot() + 90).scale(1.9));
    }

    private static boolean twin(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Helper old = TWINS.remove(p.getUUID());
        if (old != null) old.home();
        Helper h = helper(p, beside(p), "player:" + p.getUUID(), 500, 200, 1);
        h.passive = true;
        h.noPhysics = true;
        h.setNoGravity(true);
        h.setInvulnerable(true);
        h.tint(0xFFB8D4FF);
        h.size(1.35f);
        for (EquipmentSlot e : EquipmentSlot.values()) if (e != EquipmentSlot.BODY) h.setItemSlot(e, p.getItemBySlot(e).copy());
        h.onTick = x -> {
            ServerPlayer o = x.owner();
            if (o == null) return;
            Vec3 want = beside(o);
            x.setPos(x.position().lerp(want, .6));
            x.setYRot(o.getYRot());
            x.setYBodyRot(o.yBodyRot);
            x.setYHeadRot(o.getYHeadRot());
            x.setXRot(o.getXRot());
            x.setShiftKeyDown(o.isShiftKeyDown());
            if (o.swinging && o.swingTime == 1) x.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            if (x.tickCount % 6 == 0) puff((ServerLevel) x.level(), mid(x), ParticleTypes.END_ROD, 1, .4, .01);
        };
        TWINS.put(p.getUUID(), h);
        sound(p, "sfx.summon", 1, 1.3f);
        word(level, top(p), "JINX!", 0x4C8FE2, 1.4f);
        Blows.later(p, 16, o -> word(o.serverLevel(), top(h), "JINX!", 0xE2574C, 1.4f));
        return true;
    }

    private static boolean treacle(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 at = p.position();
        sound(p, "sfx.clock_strike", 1.2f, .5f);
        sound(p, "sfx.slide_down", 1, .5f);
        word(level, top(p), "S  L  O  W", GOLD, 2);
        Vis.ring(level, at.add(0, .2, 0), 13, 0xD8A040, 30);
        Set<Projectile> seen = Collections.newSetFromMap(new WeakHashMap<>());
        Blows.repeat(p, 140, 1, (o, i) -> {
            if (i % 5 == 0) for (LivingEntity e : Blows.around(o, o.position(), 13)) if (e instanceof Mob m) {
                big(e, "I... have... all... day.");
                hold(m, 8, big(e, null) ? 2 : 3, false);
                puff(level, top(e), Blows.dust(0xD8A040, 1.2f), 3, .3, 0);
            }
            for (Projectile s : level.getEntitiesOfClass(Projectile.class, o.getBoundingBox().inflate(13))) {
                if (s.getOwner() instanceof ServerPlayer || !seen.add(s)) continue;
                s.setDeltaMovement(s.getDeltaMovement().scale(.3));
                s.hurtMarked = true;
            }
            if (i % 20 == 0) sound(level, o.position(), "sfx.clock_tick", 1, .6f);
            if (i == 139) {
                sound(level, o.position(), "sfx.clock_tick", 1, 1.6f);
                word(level, top(o), "TICK.", GOLD, 1.2f);
            }
        });
        return true;
    }

    private static boolean moon(ServerPlayer p) {
        sound(p, "sfx.hum_bell_3", 1.2f, 1);
        word(p.serverLevel(), top(p), "HIC!", 0xF6ECB4, 1.4f);
        form(p, "moon", 900, o -> {
            ServerLevel level = o.serverLevel();
            double peak = PEAK.getOrDefault(o.getUUID(), o.getY());
            if (!o.onGround()) {
                PEAK.put(o.getUUID(), Math.max(peak, o.getY()));
                if (o.tickCount % 2 == 0) puff(level, o.position(), ParticleTypes.END_ROD, 1, .15, .005);
            } else if (PEAK.remove(o.getUUID()) != null && peak - o.getY() > 5) {
                Vec3 at = o.position();
                Vis.ring(level, at.add(0, .1, 0), 5, 0xF6ECB4, 12);
                Vis.pillar(level, at, 1.4f, 7, 0xF6ECB4, 10);
                sound(o, "sfx.slam", 1.1f, 1.2f);
                Fx.shake(level, at, 14, .8f, 6);
                word(level, at.add(0, 2.4, 0), "LANDED!", 0xF6ECB4, 1.5f);
                for (LivingEntity e : Blows.around(o, at, 5)) {
                    Blows.hurt(o, e, power(o) * 1.8f);
                    Blows.push(e, flat(e.position().subtract(at)).scale(.6).add(0, .4, 0));
                }
            }
        }, o -> {
            PEAK.remove(o.getUUID());
            // Whoever is still up there comes down gently.
            o.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 200, 0, false, false));
            tell(o, "The moon lets go of you.");
        }, JUMP_STRENGTH, .52, ADD_VALUE, GRAVITY, -.5, ADD_MULTIPLIED_TOTAL, SAFE_FALL_DISTANCE, 80, ADD_VALUE);
        return true;
    }

    private static boolean shadow(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 from = p.position(), to = Blows.spot(p, 24);
        if (to.distanceTo(from) < 2) return no(p, "Look at where you would rather be.");
        for (int i = 0; i < 6 && !level.noCollision(p, p.getBoundingBox().move(to.subtract(p.position()))); i++) to = to.add(from.subtract(to).normalize().scale(.5)).add(0, i == 0 ? .1 : 0, 0);
        if (!level.noCollision(p, p.getBoundingBox().move(to.subtract(p.position()))) || !level.getFluidState(BlockPos.containing(to)).isEmpty()) return no(p, "No room for you over there.");
        Helper h = helper(p, from, "player:" + p.getUUID(), 100, power(p) * 20, 1);
        h.tint(0xFF241C38);
        h.size(1.35f);
        h.passive = true;
        h.still = true;
        h.taunt = 14;
        h.onTick = x -> {
            if (x.tickCount % 3 == 0) puff((ServerLevel) x.level(), mid(x), ParticleTypes.SMOKE, 2, .3, .01);
            // A passive helper does not call by itself.
            if (x.tickCount % 10 == 1 && x.owner() != null) for (LivingEntity e : Blows.around(x.owner(), x.position(), x.taunt)) if (e instanceof Mob m) m.setTarget(x);
        };
        h.onEnd = x -> {
            ServerPlayer o = x.owner();
            if (o == null) return;
            Vec3 at = mid(x);
            Vis.orb(level, at, 3, 0x2A1C48, 9);
            Vis.ring(level, x.position().add(0, .1, 0), 4.5f, 0x8F5BD6, 12);
            sound(level, at, "sfx.explode", .9f, 1.2f);
            word(level, at.add(0, 1.6, 0), "IT WASN'T ME!", 0xB98CFF, 1.5f);
            for (LivingEntity e : Blows.around(o, at, 4.5)) Blows.spell(o, e, power(o) * 2.2f);
        };
        for (Mob m : level.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(24), m -> m.getTarget() == p)) if (!big(m, "I can see your feet.")) m.setTarget(h);
        Vis.beam(level, from.add(0, 1, 0), to.add(0, 1, 0), .5f, 0x3A2A60, 12);
        p.teleportTo(to.x, to.y, to.z);
        p.resetFallDistance();
        halo(p, ParticleTypes.SQUID_INK, 8);
        sound(p, "sfx.blink", 1, .8f);
        return true;
    }

    private static boolean back(ServerPlayer p) {
        Deque<Past> all = PAST.get(p.getUUID());
        if (all == null || all.isEmpty()) return no(p, "Nothing has happened yet.");
        Past then = all.getFirst();
        ServerLevel level = p.serverLevel();
        if (then.level != level) return no(p, "Ten seconds ago you were in another world. It does not reach.");
        Vec3 a = mid(p);
        int k = 0;
        for (Iterator<Past> i = all.descendingIterator(); i.hasNext(); ) {
            Past s = i.next();
            if (k++ % 4 != 0) continue;
            Vec3 b = s.at.add(0, 1, 0);
            Vis.beam(level, a, b, .3f, 0xC2423A, 20);
            Vis.orb(level, b, .35f, GOLD, 20);
            a = b;
        }
        float gain = Math.max(0, then.health - p.getHealth());
        p.teleportTo(level, then.at.x, then.at.y, then.at.z, then.yaw, p.getXRot());
        p.setDeltaMovement(Vec3.ZERO);
        p.hurtMarked = true;
        p.resetFallDistance();
        p.clearFire();
        p.setHealth(Math.min(p.getMaxHealth(), Math.max(p.getHealth(), then.health)));
        all.clear();
        Fx.flash(p, 0x70FBF5E4, 10);
        sound(p, "sfx.clock_strike", 1, 1.5f);
        word(level, top(p), gain > 0 ? "AS YOU WERE! +" + Math.round(gain / 2) + " \u2665" : "AS YOU WERE!", GOLD, 1.5f);
        return true;
    }

    private static boolean statue(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        sound(p, "voice.stone.hurt", 1.2f, .7f);
        word(level, top(p), "...", 0xB0B4B0, 1.6f);
        boolean[] fell = {p.onGround()};
        double from = p.getY();
        Entity[] stone = {show(level, p.position(), dev.worldkeepers.core.Content.get("blocks", NS + "statue") == null ? net.minecraft.world.level.block.Blocks.STONE.defaultBlockState() : block("statue"), 1, 3, -1)};
        p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 80, 0, false, false));
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 80, 4, false, false));
        p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 80, 3, false, false));
        form(p, "statue", 80, o -> {
            stay(stone[0]);
            if (stone[0] != null) stone[0].setPos(o.position());
            o.fallDistance = 0;
            if (o.tickCount % 10 == 0) for (Mob m : level.getEntitiesOfClass(Mob.class, o.getBoundingBox().inflate(20), m -> m.getTarget() == o)) if (!big(m, "That statue was not here before.")) m.setTarget(null);
            if (fell[0] || !o.onGround()) {
                if (!o.onGround()) Fx.launch(o, new Vec3(0, -1.5, 0));
                return;
            }
            fell[0] = true;
            double drop = Math.min(20, from - o.getY());
            Vis.ring(level, o.position().add(0, .1, 0), 3 + (float) drop * .25f, 0xB0B4B0, 12);
            sound(o, "sfx.slam", 1.3f, .8f);
            Fx.shake(level, o.position(), 20, 1.3f, 9);
            word(level, top(o), "CRATER!", 0xD8DCD8, 1.8f);
            for (LivingEntity e : Blows.around(o, o.position(), 3 + drop * .25)) {
                Blows.hurt(o, e, power(o) * (float) (1 + drop * .22));
                Blows.push(e, new Vec3(0, .6, 0));
            }
        }, o -> {
            leave(stone[0]);
            halo(o, new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, net.minecraft.world.level.block.Blocks.CALCITE.defaultBlockState()), 24);
            sound(o, "voice.stone.death", 1, 1.3f);
            word(level, top(o), "TA-DAA!", GOLD, 1.3f);
        }, MOVEMENT_SPEED, -1, ADD_MULTIPLIED_TOTAL, JUMP_STRENGTH, -1, ADD_MULTIPLIED_TOTAL, KNOCKBACK_RESISTANCE, 1, ADD_VALUE);
        return true;
    }

    static BlockState block(String id) {
        return net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse(NS + id)).defaultBlockState();
    }

    private static boolean payday(ServerPlayer p) {
        MIDAS.remove(p.getUUID());
        sound(p, "sfx.coin", 1.2f, .8f);
        word(p.serverLevel(), top(p), "PAYDAY!", GOLD, 1.5f);
        form(p, "payday", 1800, o -> {
            if (o.tickCount % 6 == 0) halo(o, ParticleTypes.WAX_ON, 1);
        }, o -> {
            MIDAS.remove(o.getUUID());
            tell(o, "The Third is paid. The Third says thank you.");
        });
        return true;
    }

    /** Sees with the ears: outlines through walls. */
    private static boolean bat(ServerPlayer p) {
        sound(p, "sfx.hover", 1, 1.8f);
        word(p.serverLevel(), top(p), "SHH. LISTEN.", 0xB98CFF, 1.2f);
        p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 620, 0, false, false));
        form(p, "bat", 600, o -> {
            if (o.tickCount % 40 != 0) return;
            ServerLevel level = o.serverLevel();
            Vis.ring(level, o.position().add(0, .6, 0), 14, 0xB98CFF, 20);
            sound(o, "sfx.hover", .8f, 1.8f);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, o.getBoundingBox().inflate(32), e -> e != o)) e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0, false, false));
            for (BlockPos c : BlockPos.betweenClosed(o.blockPosition().offset(-14, -8, -14), o.blockPosition().offset(14, 8, 14)))
                if (level.getBlockState(c).hasBlockEntity() && level.getBlockEntity(c) instanceof net.minecraft.world.Container) show(level, Vec3.atBottomCenterOf(c), level.getBlockState(c), 1.001f, 39, GOLD);
        }, null);
        return true;
    }

    /** Better with company. Pets count. */
    private static boolean tea(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        List<LivingEntity> table = level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(10), e -> e != p && e.isAlive() && (e instanceof ServerPlayer || e instanceof OwnableEntity o && p.getUUID().equals(o.getOwnerUUID())));
        float heal = 6 + 3 * Math.min(4, table.size());
        table.add(p);
        for (LivingEntity e : table) {
            e.heal(heal);
            e.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 900, table.size() > 1 ? 2 : 0, false, false));
            e.removeEffect(MobEffects.POISON);
            e.removeEffect(MobEffects.WITHER);
            puff(level, top(e), ParticleTypes.HEART, 6, .4, 0);
            if (e != p) Vis.beam(level, mid(p), mid(e), .15f, 0xE8B0A0, 16);
        }
        sound(p, "sfx.heal", 1, 1);
        word(level, top(p), table.size() > 1 ? "CHEERS!" : "To me, then.", 0xF0B8A0, 1.4f);
        return true;
    }
}
