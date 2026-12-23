package dev.worldkeepers.pantry;

import dev.worldkeepers.combat.*;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.mob.WkShot;
import dev.worldkeepers.ui.Feats;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.*;

import static dev.worldkeepers.pantry.PantrySystem.*;

/** What is thrown. */
final class Toys {
    private static final String[] OPINIONS = {"YOUR SHOES!", "ACTUALLY...", "WRONG!", "SAY PLEASE!", "I'M ALLERGIC TO YOU!", "BZZT. NO.", "THAT HAT?", "UNACCEPTABLE!", "AND ANOTHER THING!"};
    private static final int[] PARTY = {0xE8476A, 0xFFD23F, 0x3FB6E8, 0x7BD65A, 0xB67BE8};
    /** Open teacups: where, and the tick they close. */
    private static final Map<Vec3, long[]> CUPS = new LinkedHashMap<>();
    private static final Map<LivingEntity, Set<LivingEntity>> GLUED = new WeakHashMap<>();
    private static boolean sharing;

    private Toys() {}

    static void init() {
        toss("storm_jar", 160, 0xBFE0FF, Toys::storm);
        toss("bee_jar", 160, GOLD, Toys::bees);
        toss("glue_bomb", 140, GREEN, Toys::glue);
        toss("teacup_hole", 240, VIOLET, Toys::hole);
        toss("upside_bulb", 160, VIOLET, Toys::upside);
        toss("confetti", 160, 0xE8476A, Toys::party);
        toss("hen_dream", 200, 0xFBF6EA, Toys::hens);
        toss("bottled_argument", 180, RED, Toys::argument);
        toss("soap_bar", 140, 0xF7B8D8, Toys::soap);
        once("mirror_dust", 240, (p, s, at) -> mirror(p));
        once("wall_card", 60, (p, s, at) -> wall(p));
        once("pocket_cage", 60, Toys::cage);
        CombatSystem.LISTENERS.add(new CombatSystem.Listener() {
            @Override
            public void landed(ServerPlayer p, LivingEntity t, ItemStack weapon, float damage, boolean heavy) {
                Set<LivingEntity> all = GLUED.get(t);
                if (all == null || sharing) return;
                sharing = true;
                for (LivingEntity e : List.copyOf(all)) if (e != t && e.isAlive()) {
                    Blows.hurt(p, e, damage * .5f);
                    Vis.beam(p.serverLevel(), mid(t), mid(e), .12f, GREEN, 6);
                }
                sharing = false;
            }
        });
    }

    private static void storm(ServerPlayer p, Vec3 hit) {
        ServerLevel level = p.serverLevel();
        Vec3 cup = CUPS.entrySet().stream().filter(e -> e.getValue()[0] > now(p) && e.getKey().distanceTo(hit) < 8).map(Map.Entry::getKey).findFirst().orElse(null);
        Vec3 at = cup != null ? cup : Blows.ground(p, hit), sky = at.add(0, 6.5, 0);
        float power = power(p) * (cup != null ? 1.6f : 1);
        if (cup != null) {
            word(level, at.add(0, 3, 0), "A STORM IN A TEACUP!", GOLD, 2.2f);
            Feats.earn(p, "pantry:storm_in_teacup");
        } else word(level, at.add(0, 2.5, 0), "KRAKA-BOOM!", BLUE, 1.5f);
        sound(level, at, "sfx.shatter", 1, 1);
        Blows.repeat(p, 80, 1, (o, i) -> {
            if (i % 2 == 0) {
                puff(level, sky, ParticleTypes.CAMPFIRE_COSY_SMOKE, 2, 1.5, .004);
                puff(level, sky, ParticleTypes.CLOUD, 4, 1.6, .01);
                puff(level, sky.add(0, -.6, 0), ParticleTypes.FALLING_WATER, 5, 2, 0);
            }
            if (i % 12 != 8) return;
            List<LivingEntity> all = Blows.around(o, at, 6.5);
            LivingEntity e = all.isEmpty() ? null : all.get(o.getRandom().nextInt(all.size()));
            Vec3 to = e != null ? mid(e) : at.add(o.getRandom().nextGaussian() * 2, 0, o.getRandom().nextGaussian() * 2);
            boolean wet = e != null && (e.isInWaterRainOrBubble() || level.getBlockState(e.getOnPos()).is(BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse(NS + "soap_film"))));
            bolt(level, sky, to);
            if (e == null) return;
            big(e, "I felt that. In a filling.");
            Blows.spell(o, e, power * (wet ? 2.4f : 1.2f));
            if (!wet) return;
            word(level, top(e), "CONDUCTOR!", GOLD, 1.4f);
            for (LivingEntity n : Blows.around(o, to, 4)) if (n != e) {
                Vis.beam(level, to, mid(n), .15f, 0xBFE0FF, 6);
                Blows.spell(o, n, power * .8f);
            }
        });
    }

    /** A crooked line of light. */
    static void bolt(ServerLevel level, Vec3 from, Vec3 to) {
        Vec3 a = from;
        for (int k = 1; k <= 4; k++) {
            Vec3 b = from.lerp(to, k / 4.0);
            if (k < 4) b = b.add(level.random.nextGaussian() * .55, 0, level.random.nextGaussian() * .55);
            Vis.beam(level, a, b, .28f, 0xE6F4FF, 7);
            a = b;
        }
        Vis.ring(level, to, 1.6f, 0xBFE0FF, 8);
        puff(level, to, ParticleTypes.ELECTRIC_SPARK, 18, .3, .4);
        sound(level, to, "sfx.zap", 1.2f, .9f + level.random.nextFloat() * .3f);
        Fx.shake(level, to, 14, .5f, 5);
    }

    private static void bees(ServerPlayer p, Vec3 at) {
        ServerLevel level = p.serverLevel();
        sound(level, at, "sfx.shatter", .8f, 1.3f);
        List<Bee> all = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            Bee b = EntityType.BEE.create(level);
            if (b == null) return;
            b.moveTo(at.x, at.y + .6, at.z, i * 72, 0);
            b.setNoAi(true);
            b.setNoGravity(true);
            b.setInvulnerable(true);
            b.setRemainingPersistentAngerTime(400);
            all.add(guest(level, b, 190));
        }
        float power = power(p) * .45f;
        Blows.repeat(p, 180, 1, (o, t) -> {
            List<LivingEntity> foes = t % 5 == 0 || t < 2 ? Blows.around(o, o.position(), 20) : null;
            for (int i = 0; i < all.size(); i++) {
                Bee b = all.get(i);
                if (b.isRemoved()) continue;
                LivingEntity e = b.getTarget();
                if (foes != null && !foes.isEmpty() && (e == null || !e.isAlive() || t % 60 == 0)) b.setTarget(e = foes.get(i % foes.size()));
                boolean busy = e != null && e.isAlive();
                double a = t * .22 + i * 1.256;
                Vec3 want = (busy ? mid(e).add(Math.cos(a) * (e.getBbWidth() * .6 + .5), .2, Math.sin(a) * (e.getBbWidth() * .6 + .5)) : o.getEyePosition().add(Math.cos(a) * 1.8, .4, Math.sin(a) * 1.8));
                Vec3 to = want.subtract(b.position()), step = to.length() > .5 ? to.normalize().scale(.5) : to;
                b.setPos(b.position().add(step));
                b.setYRot((float) Math.toDegrees(Math.atan2(-to.x, to.z)));
                b.setYBodyRot(b.getYRot());
                b.setYHeadRot(b.getYRot());
                if (!busy || (t + i * 5) % 24 != 0 || to.length() > 2) continue;
                big(e, "Is that... are those bees?");
                Blows.hurt(o, e, power);
                sound(level, e.position(), "sfx.buzz", .8f, 1);
                if (o.getRandom().nextInt(3) == 0) word(level, b.position().add(0, .7, 0), OPINIONS[o.getRandom().nextInt(OPINIONS.length)], GOLD, .9f);
            }
        });
        word(level, at.add(0, 1.4, 0), "BZZZZZT!", GOLD, 1.5f);
    }

    private static void glue(ServerPlayer p, Vec3 hit) {
        ServerLevel level = p.serverLevel();
        Vec3 at = Blows.ground(p, hit);
        Vis.disc(level, at.add(0, .06, 0), 3.6f, GREEN, 130);
        sound(level, at, "sfx.splat", 1.3f, .7f);
        word(level, at.add(0, 1.6, 0), "SPLORCH!", GREEN, 1.5f);
        puff(level, at.add(0, .3, 0), ParticleTypes.ITEM_SLIME, 50, 1.4, .1);
        Set<LivingEntity> team = new LinkedHashSet<>();
        Blows.repeat(p, 65, 2, (o, i) -> {
            for (LivingEntity e : Blows.around(o, at, 3.6)) {
                if (team.add(e)) {
                    GLUED.put(e, team);
                    big(e, "I am standing here because I want to.");
                    sound(level, e.position(), "sfx.splat", .8f, 1.3f);
                }
                if (big(e, null)) Blows.effect(e, MobEffects.MOVEMENT_SLOWDOWN, 8, 2);
                else {
                    e.setDeltaMovement(0, Math.min(0, e.getDeltaMovement().y), 0);
                    Blows.effect(e, MobEffects.MOVEMENT_SLOWDOWN, 8, 6);
                }
                if (i % 6 == 0) puff(level, e.position().add(0, .2, 0), ParticleTypes.ITEM_SLIME, 5, .3, .02);
            }
            if (i == 64) team.forEach(GLUED::remove);
        });
    }

    private static void hole(ServerPlayer p, Vec3 hit) {
        ServerLevel level = p.serverLevel();
        Vec3 at = Blows.ground(p, hit).add(0, 1.3, 0);
        CUPS.values().removeIf(t -> t[0] <= now(p));
        CUPS.put(at, new long[]{now(p) + 75});
        sound(level, at, "sfx.pull", 1.4f, .7f);
        word(level, at.add(0, 1.8, 0), "SLUUURP", VIOLET, 1.6f);
        float power = power(p);
        Blows.repeat(p, 76, 1, (o, i) -> {
            List<LivingEntity> all = Blows.around(o, at, 9);
            if (i < 75) {
                if (i % 5 == 0) {
                    Vis.orb(level, at, .6f + i * .005f, 0x120A22, 7);
                    Vis.orb(level, at, .9f + i * .006f, 0x7A3FD0, 6);
                }
                for (int k = 0; k < 3; k++) {
                    double a = i * .5 + k * 2.1, r = 4.5 - (i * .7 + k * 1.4) % 4.2;
                    puff(level, at.add(Math.cos(a) * r, Math.sin(i * .2 + k) * .5, Math.sin(a) * r), k == 0 ? ParticleTypes.REVERSE_PORTAL : ParticleTypes.WITCH, 1, 0, 0);
                }
                for (LivingEntity e : all) {
                    big(e, "I take it without sugar.");
                    Vec3 to = at.add(0, -.9, 0).subtract(e.position());
                    double far = to.length();
                    if (far > .7) Blows.push(e, to.normalize().scale(Math.min(.2, .05 + .5 / far)));
                    if (i % 15 == 14 && far < 3) Blows.spell(o, e, power * .3f);
                }
                return;
            }
            Vis.ring(level, at.add(0, -1.2, 0), 7, VIOLET, 12);
            Vis.orb(level, at, 1.9f, WHITE, 4);
            puff(level, at, ParticleTypes.EXPLOSION, 6, 1, 0);
            sound(level, at, "sfx.burst", 1.3f, .8f);
            Fx.shake(level, at, 18, 1.2f, 9);
            word(level, at.add(0, 1.5, 0), "BURP.", VIOLET, 2);
            for (LivingEntity e : all) {
                Blows.spell(o, e, power * 2.2f);
                Blows.push(e, flat(e.position().subtract(at)).scale(.9).add(0, .55, 0));
            }
        });
    }

    private static void upside(ServerPlayer p, Vec3 hit) {
        ServerLevel level = p.serverLevel();
        Vec3 at = Blows.ground(p, hit);
        Vis.pillar(level, at, 5, 9, VIOLET, 42);
        Vis.ring(level, at.add(0, .1, 0), 5, VIOLET, 14);
        sound(level, at, "sfx.slide_up", 1.2f, .9f);
        word(level, at.add(0, 2.4, 0), "UP!", VIOLET, 1.8f);
        List<LivingEntity> up = new ArrayList<>();
        for (LivingEntity e : Blows.around(p, at, 5)) if (!big(e, "I prefer it this way up.")) up.add(e);
        Map<LivingEntity, Double> from = new HashMap<>();
        up.forEach(e -> from.put(e, e.getY()));
        for (ServerPlayer f : level.getPlayers(f -> f.distanceToSqr(at) < 25)) {
            f.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 40, 5, false, false));
            f.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 160, 0, false, false));
        }
        float power = power(p);
        Blows.repeat(p, 52, 1, (o, i) -> {
            for (LivingEntity e : up) if (e.isAlive()) {
                e.fallDistance = 0;
                if (i < 40) {
                    e.setDeltaMovement(e.getDeltaMovement().x * .6, .24, e.getDeltaMovement().z * .6);
                    e.hurtMarked = true;
                    if (i % 4 == 0) puff(level, e.position(), ParticleTypes.END_ROD, 1, .2, 0);
                } else if (i == 40) Fx.launch(e, new Vec3(0, -1.6, 0));
                else if (i == 51) {
                    Blows.hurt(o, e, power * 2.4f);
                    word(level, top(e), "THUD!", GOLD, 1.3f);
                    Vis.ring(level, e.position(), 2, VIOLET, 8);
                    Blows.stun(e, 20);
                }
            }
            if (i == 40) sound(level, at, "sfx.slide_down", 1.2f, 1);
            if (i == 51 && !up.isEmpty()) {
                sound(level, at, "sfx.slam", 1.2f, 1);
                Fx.shake(level, at, 16, 1, 7);
            }
        });
    }

    private static void party(ServerPlayer p, Vec3 hit) {
        ServerLevel level = p.serverLevel();
        Vec3 at = Blows.ground(p, hit);
        for (int c : PARTY) puff(level, at.add(0, 1.6, 0), Blows.dust(c, 1.4f), 26, 2, .3);
        puff(level, at.add(0, 1, 0), ParticleTypes.FIREWORK, 30, .3, .25);
        sound(level, at, "sfx.pop", 1.4f, .9f);
        sound(level, at, "voice.laugh", 1, 1.2f);
        List<LivingEntity> all = new ArrayList<>();
        Map<LivingEntity, Entity> hats = new HashMap<>();
        for (LivingEntity e : Blows.around(p, at, 5.5)) if (!big(e, "I do not dance. My foot does that by itself.")) {
            all.add(e);
            Blows.stun(e, 100);
            if (e instanceof Mob m) hold(m, 100, 0, false);
            if (hats.size() < 8) hats.put(e, show(level, top(e), Drinks.block("party_hat"), .5f + e.getBbWidth() * .6f, 101, -1));
        }
        String[] words = {"AND TURN!", "OTHER LEFT!", "KNEES UP!", "THE LION'S PART!", "ONE MORE TIME!"};
        word(level, at.add(0, 2.4, 0), all.isEmpty() ? "SURPRISE?" : "EVERYBODY!", 0xE8476A, 1.7f);
        Blows.repeat(p, 100, 1, (o, i) -> {
            for (LivingEntity e : all) if (e.isAlive()) {
                float yaw = e.getYRot() + (i / 20 % 2 == 0 ? 24 : -24);
                e.moveTo(e.getX(), e.getY(), e.getZ(), yaw, i % 10 < 5 ? 25 : -25);
                e.setYBodyRot(yaw);
                e.setYHeadRot(yaw);
                double base = i % 10;
                if (e.onGround() || base > 0) e.setPos(e.getX(), Math.max(e.getY() + (base < 5 ? .13 : -.13), at.y - 3), e.getZ());
                if (i % 8 == 0) puff(level, top(e), ParticleTypes.NOTE, 2, .4, 1);
                if (i % 4 == 0) puff(level, mid(e), Blows.dust(PARTY[(i / 4 + e.getId()) % 5], 1.1f), 2, .5, 0);
            }
            hats.forEach((e, hat) -> {
                if (!e.isAlive()) leave(hat);
                else if (hat != null) hat.setPos(e.getX(), e.getY() + e.getBbHeight() - .05, e.getZ());
            });
            if (i % 10 == 0) Vis.disc(level, at.add(0, .06, 0), 5.5f, PARTY[i / 10 % 5], 11);
            if (i % 25 == 0 && !all.isEmpty()) {
                LivingEntity e = all.get(o.getRandom().nextInt(all.size()));
                word(level, top(e), words[i / 25 % 5], PARTY[i / 25 % 5], 1.2f);
            }
            if (i % 10 == 0) sound(level, at, "sfx.hum_bell_" + (i / 10 % 7 + 1), .8f, 1.5f);
        });
    }

    private static void hens(ServerPlayer p, Vec3 hit) {
        ServerLevel level = p.serverLevel();
        Vec3 at = Blows.ground(p, hit);
        puff(level, at.add(0, .8, 0), ParticleTypes.WHITE_SMOKE, 20, .9, .05);
        puff(level, at.add(0, 1, 0), new net.minecraft.core.particles.ItemParticleOption(ParticleTypes.ITEM, new ItemStack(net.minecraft.world.item.Items.FEATHER)), 30, .8, .15);
        sound(level, at, "sfx.poof", 1.2f, 1);
        sound(level, at, "sfx.cluck", 1.2f, 1);
        word(level, at.add(0, 2, 0), "BUK-KAWK!", WHITE, 1.7f);
        int n = 0;
        for (LivingEntity e : Blows.around(p, at, 4)) {
            if (big(e, "I was a hen once. It was a quiet year.") || !(e instanceof Mob m) || held(m) || n++ >= 4) continue;
            Chicken c = EntityType.CHICKEN.create(level);
            if (c == null) return;
            c.moveTo(e.getX(), e.getY(), e.getZ(), e.getYRot(), 0);
            c.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.SCALE).setBaseValue(Math.clamp(e.getBbHeight() / 1.1, 1, 1.9));
            c.setInvulnerable(true);
            c.eggTime = 1_000_000;
            guest(level, c, 160);
            hold(m, 160, 0, true);
            Blows.repeat(p, 160, 1, (o, i) -> {
                if (!m.isAlive()) leave(c);
                else if (!c.isRemoved()) m.setPos(c.getX(), c.getY(), c.getZ());
                if (i % 50 == 20 && !c.isRemoved()) {
                    word(level, top(c), o.getRandom().nextBoolean() ? "CORN?" : "BUK.", WHITE, .8f);
                    sound(level, c.position(), "sfx.cluck", .7f, 1.2f);
                }
            });
            Sched.in(162, () -> {
                if (m.isAlive()) {
                    puff(level, mid(m), ParticleTypes.WHITE_SMOKE, 14, .4, .03);
                    word(level, top(m), "WHERE WAS I?", WHITE, .9f);
                }
            });
        }
    }

    private static void argument(ServerPlayer p, Vec3 hit) {
        ServerLevel level = p.serverLevel();
        Vec3 at = Blows.ground(p, hit);
        puff(level, at.add(0, 1, 0), ParticleTypes.ANGRY_VILLAGER, 14, 1.6, 0);
        sound(level, at, "sfx.shatter", 1, .8f);
        word(level, at.add(0, 2.2, 0), "WELL, ACTUALLY!", RED, 1.6f);
        List<LivingEntity> all = new ArrayList<>(Blows.around(p, at, 7));
        String[] words = {"YOU STARTED IT!", "MY SPOT!", "TAKE THAT BACK!", "TYPICAL!", "NO, YOU!"};
        float power = power(p);
        for (LivingEntity e : all) big(e, "I have staff for arguments.");
        Blows.repeat(p, 32, 5, (o, i) -> {
            all.removeIf(e -> !e.isAlive());
            if (all.isEmpty()) return;
            for (int k = 0; k < all.size(); k++) {
                LivingEntity a = all.get(k), b = all.get((k + 1) % all.size());
                if (a == b) b = null;
                if (!(a instanceof Mob m) || big(a, null)) continue;
                if (b != null) {
                    m.setTarget(b);
                    if (m.distanceTo(b) > 1.8 + b.getBbWidth()) m.getNavigation().moveTo(b, 1.25);
                    else if ((i + k) % 4 == 0) {
                        a.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                        Blows.hurt(o, b, power * .9f);
                        Blows.push(b, flat(b.position().subtract(a.position())).scale(.35).add(0, .15, 0));
                        sound(level, b.position(), "sfx.bonk", .9f, 1.1f);
                        if (o.getRandom().nextInt(3) == 0) word(level, top(a), words[o.getRandom().nextInt(words.length)], RED, .9f);
                    }
                } else if (i % 8 == 0) {
                    word(level, top(a), "I AM NOT!", RED, 1);
                    Blows.hurt(o, a, power * .8f);
                }
                if (i % 3 == 0) puff(level, top(a), ParticleTypes.ANGRY_VILLAGER, 1, .1, 0);
            }
            if (i == 31) for (LivingEntity e : all) if (e instanceof Mob m && m.getTarget() != o) m.setTarget(null);
        });
    }

    /** A wet, slippery floor. Friends skate, enemies slide off and fall over. */
    private static void soap(ServerPlayer p, Vec3 hit) {
        ServerLevel level = p.serverLevel();
        BlockPos mid = BlockPos.containing(Blows.ground(p, hit).add(0, .1, 0));
        BlockState film = BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse(NS + "soap_film")).defaultBlockState();
        int laid = 0;
        for (BlockPos c : BlockPos.betweenClosed(mid.offset(-4, -1, -4), mid.offset(4, 1, 4)))
            if (c.distSqr(mid) < 18 && level.getBlockState(c.below()).isFaceSturdy(level, c.below(), Direction.UP) && Temp.put(p, c.immutable(), film, 200)) laid++;
        sound(level, Vec3.atCenterOf(mid), "sfx.squeak", 1.2f, 1);
        word(level, Vec3.atCenterOf(mid).add(0, 1.6, 0), "SQUEAKY CLEAN!", 0xF7B8D8, 1.4f);
        Vec3 at = Vec3.atBottomCenterOf(mid);
        float power = power(p);
        Map<LivingEntity, Integer> fell = new HashMap<>();
        Blows.repeat(p, 100, 2, (o, i) -> {
            if (i % 2 == 0) puff(level, at.add(0, .5, 0), ParticleTypes.BUBBLE_POP, 4, 1.9, .02);
            for (LivingEntity e : Blows.around(o, at, 4.4)) {
                if (fell.getOrDefault(e, -99) + 22 > i || !e.onGround() && !(e instanceof Mob m && m.isNoAi())) continue;
                fell.put(e, i);
                if (big(e, "Who left this here?")) continue;
                double a = o.getRandom().nextDouble() * Math.PI * 2;
                Blows.stun(e, 24);
                Blows.push(e, new Vec3(Math.cos(a) * .8, .25, Math.sin(a) * .8));
                Blows.hurt(o, e, power * .5f);
                sound(level, e.position(), "sfx.slide_down", .8f, 1.4f);
                word(level, top(e), "WHOOPS!", 0xF7B8D8, 1.1f);
            }
        });
    }

    private static boolean mirror(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        sound(p, "sfx.shield_up", 1, 1.4f);
        word(level, top(p), "SHINY!", 0xBFE4F7, 1.3f);
        form(p, "mirror", 160, o -> {
            Vec3 m = mid(o);
            for (int k = 0; k < 2; k++) {
                double a = o.tickCount * .35 + k * Math.PI;
                puff(o.serverLevel(), m.add(Math.cos(a) * 1.4, Math.sin(o.tickCount * .17 + k) * .8, Math.sin(a) * 1.4), ParticleTypes.END_ROD, 1, 0, 0);
            }
            if (o.tickCount % 10 == 0) Vis.orb(o.serverLevel(), m, 1.5f, 0xBFE4F7, 4);
            for (Projectile s : o.serverLevel().getEntitiesOfClass(Projectile.class, o.getBoundingBox().inflate(3.2))) {
                Entity from = s.getOwner();
                if (from == o || from instanceof ServerPlayer || from == null && s instanceof Shot || from instanceof OwnableEntity w && w.getOwnerUUID() != null) continue;
                Vec3 back = (from != null ? mid(from).subtract(s.position()) : s.getDeltaMovement().scale(-1)).normalize().scale(Math.max(1.2, s.getDeltaMovement().length() * 1.3));
                // Ours know how to be batted back, that also makes them forget whom they chase.
                if (s instanceof WkShot) s.hurt(o.damageSources().playerAttack(o), 1);
                s.setOwner(o);
                s.setDeltaMovement(back);
                s.hurtMarked = true;
                Vis.ring(o.serverLevel(), s.position(), 1, WHITE, 6);
                sound(o, "sfx.parry", .9f, 1.3f);
                word(o.serverLevel(), s.position().add(0, .6, 0), "NOT MINE!", 0xBFE4F7, 1);
            }
        }, null);
        return true;
    }

    /** In front of the player, or under them when they look down. */
    private static boolean wall(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        BlockState card = BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse(NS + "card_wall")).defaultBlockState();
        Direction d = p.getDirection(), side = d.getClockWise();
        boolean floor = p.getXRot() > 55;
        BlockPos at = floor ? BlockPos.containing(p.getX(), p.getY() - (p.onGround() ? 1.05 : 1.6), p.getZ()) : p.blockPosition().relative(d, 3);
        int n = 0;
        for (int a = floor ? -1 : -3; a <= (floor ? 1 : 3); a++) for (int b = floor ? -1 : 0; b <= (floor ? 1 : 3); b++) {
            BlockPos c = floor ? at.relative(d, b).relative(side, a) : at.relative(side, a).above(b);
            if (Temp.put(p, c, card, 300)) n++;
        }
        if (n == 0) return no(p, "There is a wall here already. A real one.");
        if (floor) p.resetFallDistance();
        Vec3 mid = Vec3.atCenterOf(at);
        puff(level, mid.add(0, 1, 0), ParticleTypes.POOF, 24, 1.4, .02);
        sound(level, mid, "sfx.build", 1, 1.4f);
        word(level, mid.add(0, floor ? 1.6 : 4.2, 0), floor ? "FLOOR!" : "WALL!", RED, 1.5f);
        return true;
    }

    private static boolean cage(ServerPlayer p, ItemStack s, BlockPos pos) {
        CompoundTag in = s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        ServerLevel level = p.serverLevel();
        if (in.contains("who")) {
            throwing(p, s, GOLD, (x, e) -> {}, (o, hit) -> {
                Vec3 at = Blows.ground(o, hit);
                Helper h = helper(o, at, in.getString("who"), 1200, power(o) * 14, power(o) * .55f);
                h.taunt = 8;
                puff(level, at.add(0, .6, 0), ParticleTypes.POOF, 16, .4, .04);
                sound(level, at, "sfx.summon", .9f, 1.4f);
                word(level, at.add(0, 1.8, 0), "FINE. ONE MINUTE.", GOLD, 1.2f);
            });
            return true;
        }
        boolean[] full = {false};
        boolean whole = finished(s);
        throwing(p, s, GOLD, (x, e) -> {
            ServerPlayer o = x.owner();
            if (o == null || full[0] || !(e instanceof Mob m)) return;
            boolean fits = e.getBbWidth() * e.getBbHeight() < 1.3 || e.getHealth() < e.getMaxHealth() * .4;
            if (big(e, "Is that for me? It is adorable.") || e.hasCustomName() || e instanceof net.minecraft.world.entity.npc.Npc || e instanceof WkMob w && w.aura() != 0 || e instanceof OwnableEntity || !fits) {
                word(level, top(e), fits ? "NOPE!" : "TOO LIVELY!", RED, 1.1f);
                return;
            }
            full[0] = true;
            CompoundTag t = new CompoundTag();
            t.putString("who", e instanceof WkMob w ? "mob:" + w.id() : "type:" + BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()));
            ItemStack caught = stack("pocket_cage", 1);
            caught.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
            caught.set(DataComponents.CUSTOM_NAME, Component.literal("Cage with " + e.getName().getString()).withStyle(st -> st.withItalic(false).withColor(GOLD)));
            caught.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
            word(level, top(e), "CLICK!", GOLD, 1.5f);
            puff(level, mid(e), ParticleTypes.WAX_ON, 20, .5, 1);
            sound(level, e.position(), "sfx.clang", .9f, 1.5f);
            // What it had picked up stays here.
            m.dropPreservedEquipment();
            m.discard();
            give(o, caught);
        }, (o, hit) -> {
            // Missed: it lies there and can be thrown again.
            if (!full[0] && !whole && !o.hasInfiniteMaterials()) level.addFreshEntity(new net.minecraft.world.entity.item.ItemEntity(level, hit.x, hit.y + .2, hit.z, stack("pocket_cage", 1)));
        });
        return true;
    }
}
