package dev.worldkeepers.mob;

import dev.worldkeepers.combat.*;
import dev.worldkeepers.core.Balance;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.mob.MobDef.Atk;
import io.netty.channel.embedded.EmbeddedChannel;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/**
 * How hard the bosses are for people. A fighter who stays close and does not step aside meets every boss once on Fair, and everything that would have hit is written down
 * together with how long it was announced. From that four hundred fights are drawn for each kind of player and each difficulty: who dodges how much, how fast the boss falls, who eats when.
 */
public final class Human {
    /** react: ticks until a warning is understood. dodge: announced hits it moves away from. hit: swings that land. */
    enum Skill {
        POOR(14, .4, .5, 3), AVERAGE(9, .65, .65, 3), GOOD(6, .85, .8, 2);

        final int react, meals;
        final double dodge, hit;

        Skill(int react, double dodge, double hit, int meals) {
            this.react = react;
            this.dodge = dodge;
            this.hit = hit;
            this.meals = meals;
        }
    }

    private static final int SLOTS = 22, WIDE = 7, STRETCH = 60, CUT = 540, LIMIT = 9600, SWING = 10, CHEW = 32, SECONDS = 350;
    /** What rings, charms and sets add to the damage by act, see gear.md. */
    private static final double[] GEAR = {1.1, 1.15, 1.25, 1.3, 1.35, 1.35};
    /** What somebody wears who took what the bosses before this act dropped, nothing polished. */
    private static final String[] WORN = {"tack_ring loose_spring", "tack_ring runners_ring echo_locket climbers_belt loose_spring good_stone rubber_duck", "runners_ring lonely_ring echo_locket climbers_belt good_stone rubber_duck chattering_teeth",
            "gamblers_ring lonely_ring giants_tooth bandolier good_stone snail_house chattering_teeth", "gamblers_ring lonely_ring giants_tooth bartenders_belt good_stone snail_house chattering_teeth"};
    /** Level when a player meets the bosses of an act, see progression.md. */
    private static final int[] LEVEL = {2, 9, 19, 27, 31, 40};
    /** MEAL: share of health a dish or potion gives back. FED: hearts halves that a full stomach mends before it is empty, at one every half second. BLOW: three swings of a sword, the last one heavy. */
    private static final double MEAL = .35, FED = 9, BLOW = .95 * 3.5 / 3;
    private static final Path ROWS = Path.of("../human.tsv"), PAGE = Path.of("../drawn.md");

    /** skill: null to write down everything that would hit, else a person of flesh and blood who plays it to the end. */
    private record Job(MobDef def, Skill skill, Difficulty hard) {}

    /** What medium armour of the act lets through. */
    private static double armour(int act) {
        return dev.worldkeepers.combat.Armour.taken(dev.worldkeepers.combat.Armour.Weight.MEDIUM, Balance.tier(act), true);
    }

    private static double health(int act) {
        return 20 + LEVEL[Math.min(act, 5)] / 2;
    }

    /** Fights the first boss, or with WK_KIT=newcomer everybody, with what the story has handed out by then and nothing else: the weapon from Marta's yard, her set, Bram's and Marta's food, level 5. */
    private static boolean newcomer(MobDef d) {
        return env("WK_KIT").isEmpty() ? d.id.equals("firstmark:lost_mile") : env("WK_KIT").equals("newcomer");
    }

    private static final String[] LUNCH = {"worldkeepers:long_table_stew", "minecraft:cooked_beef", "minecraft:cooked_beef", "minecraft:cooked_beef", "minecraft:cooked_beef", "firstmark:barley_loaf", "firstmark:barley_loaf", "firstmark:barley_loaf", "firstmark:barley_loaf"};

    /** group: the warning it belongs to, or -1 without one. lead: ticks between warning and hit. */
    private record Pain(int at, int phase, double damage, long group, int lead) {}

    /** One place in the world with its own player, used again and again. */
    private static final class Slot {
        final ServerLevel level;
        final ServerPlayer p;
        final EmbeddedChannel channel;
        final BlockPos at;
        final Map<Integer, Bout.Seen> shapes = new HashMap<>();
        /** Warnings it steps out of: those that already hurt, or those a person has seen in time. */
        final Set<Long> burnt = new HashSet<>();
        final List<WkMob> bosses = new ArrayList<>();
        final List<Pain> pains = new ArrayList<>();
        final Map<String, Double> blame = new HashMap<>();
        final int[] lengths = new int[8];
        /** Swings that could have landed, in good hits, and the share of health each phase has. */
        final double[] chances = new double[8], share = new double[8];
        int phase;
        float from;
        Job job;
        int age, rest;
        long nextSwing, lastReach, finished;
        String trouble = "";
        final boolean wide;
        /** Only for a person: warnings already judged, meals left, ticks still chewing. */
        final Set<Long> seen = new HashSet<>();
        int meals, chewing;
        boolean fell;
        double lost;
        private float was, worst;
        private double quiet;
        private int quietSince;

        Slot(ServerLevel level, int n) {
            this.level = level;
            wide = n < WIDE;
            int far = wide ? 4 : 2;
            int x = 40000 + n % 8 * 320, z = 40000 + n / 8 * 320;
            for (int i = -far; i <= far; i++) for (int k = -far; k <= far; k++) level.setChunkForced((x >> 4) + i, (z >> 4) + k, true);
            at = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
            var line = new EmbeddedChannel[1];
            p = Dummy.join(level, "human" + n, line);
            channel = line[0];
            p.teleportTo(x + .5, at.getY(), z + 9.5);
        }

        void begin(Job j) {
            job = j;
            age = 0;
            trouble = "";
            shapes.clear();
            burnt.clear();
            bosses.clear();
            pains.clear();
            blame.clear();
            bare.clear();
            begins.clear();
            caught.clear();
            Arrays.fill(lengths, 0);
            Arrays.fill(chances, 0);
            Arrays.fill(share, 0);
            phase = 0;
            from = 1;
            p.stopRiding();
            p.removeAllEffects();
            p.clearFire();
            p.setDeltaMovement(Vec3.ZERO);
            if (j.skill == null) p.setHealth(1000);
            else dress();
            p.teleportTo(at.getX() + .5, at.getY(), at.getZ() + 9.5);
            lastReach = level.getGameTime();
            WkMob m = MobSystem.create(level, j.def.id, at);
            m.trial = j.hard;
            m.guest = true;
            m.home = at;
            level.addFreshEntity(m);
            bosses.add(m);
            m.fight.rematch(p);
        }

        /** Sword, medium armour and seven worn things, all of the act or older. */
        private void dress() {
            seen.clear();
            fell = false;
            lost = 0;
            was = -1;
            worst = 0;
            quietSince = 0;
            chewing = 0;
            meals = job.skill.meals;
            int act = job.def.act, tier = Balance.tier(act);
            boolean fresh = newcomer(job.def);
            if (fresh) {
                tier = 0;
                meals = LUNCH.length;
            }
            // WK_GEAR=<weapon tier>:<armour tier, or iron, diamond, none>:<worn things> is what somebody really owns by then.
            String[] own = env("WK_GEAR").isEmpty() ? new String[]{"" + tier, "" + tier, "7"} : env("WK_GEAR").split(":");
            tier = Integer.parseInt(own[0]);
            boolean plain = !own[1].matches("\\d");
            int grade = plain ? 0 : Integer.parseInt(own[1]), things = Integer.parseInt(own[2]);
            // Whoever owns the gear of the act has beaten somebody for it. WK_WON=0 says otherwise.
            record(p, act, env("WK_WON").isEmpty() ? (tier >= Balance.tier(act) ? 1 : 0) + (plain || grade < Balance.tier(act) ? 0 : 1) : Integer.parseInt(env("WK_WON")));
            p.getInventory().clearContent();
            for (int i = 0; i < Accessories.SLOTS; i++) CombatSystem.accessories(p).setItem(i, ItemStack.EMPTY);
            if (!fresh) for (String id : java.util.Arrays.stream(WORN[Math.min(act, 4)].split(" ")).limit(things).toList()) {
                p.getInventory().setItem(20, new ItemStack(Accessories.ALL.get("toolbox:" + id)));
                CombatSystem.equip(p, 20, -1);
            }
            p.getInventory().clearContent();
            ItemStack sword = CombatSystem.WEAPONS.values().stream().filter(w -> w.type == Type.SWORD && (!env("WK_SWORD").equals("other") || !w.family.id.startsWith(job.def.ns))).min(Comparator.comparing(w -> !w.family.id.startsWith(job.def.ns))).map(ItemStack::new).orElseThrow();
            if (fresh) sword = new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse("worldkeepers:keeper_" + (env("WK_WEAPON").isEmpty() ? "sword" : env("WK_WEAPON")))));
            sword.set(CombatSystem.TIER, tier);
            p.setItemInHand(InteractionHand.MAIN_HAND, sword);
            for (net.minecraft.world.entity.EquipmentSlot e : net.minecraft.world.entity.EquipmentSlot.values()) if (e.isArmor()) p.setItemSlot(e, ItemStack.EMPTY);
            if (plain && !own[1].equals("none")) for (String part : List.of("helmet", "chestplate", "leggings", "boots")) {
                ItemStack s = new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(own[1] + "_" + part)));
                p.setItemSlot(((net.minecraft.world.item.ArmorItem) s.getItem()).getEquipmentSlot(), s);
            }
            if (!plain && !env("WK_BARE").equals("1")) Armour.ALL.values().stream().filter(a -> a.weight == Armour.Weight.MEDIUM).limit(4).forEach(a -> {
                ItemStack s = new ItemStack(a);
                s.set(CombatSystem.TIER, grade);
                p.setItemSlot(a.getEquipmentSlot(), s);
            });
            Objects.requireNonNull(p.getAttribute(Attributes.MAX_HEALTH)).setBaseValue(fresh ? 22 : health(act));
            p.setHealth(p.getMaxHealth());
            p.getFoodData().setFoodLevel(20);
            p.getFoodData().setSaturation(12);
        }

        /** Understands warnings, eats, swings. True when it is over. */
        private boolean person(List<WkMob> foes, long now) {
            float is = p.getHealth() + p.getAbsorptionAmount();
            if (was >= 0 && is < was) {
                lost += was - is;
                worst = Math.max(worst, was - is);
            }
            was = is;
            if (fell) return true;
            for (Bout.Seen s : shapes.values()) if (now - s.first() >= job.skill.react && seen.add(s.first()) && level.random.nextDouble() < job.skill.dodge) burnt.add(s.first());
            // Helpers first if they are close, or if nothing else can be hurt.
            WkMob foe = foes.getFirst(), other = level.getEntitiesOfClass(WkMob.class, p.getBoundingBox().inflate(30, 8, 30), m -> m.fight == null && m.isAlive() && Hooks.mayHurt(p, m)).stream().min(Comparator.comparingDouble(m -> Striker.gap(p, m))).orElse(null);
            WkMob aim = other != null && (foe.isInvulnerable() || foe.state() == WkMob.State.SIT || Striker.gap(p, other) < 2) ? other : foe;
            boolean danger = move(aim, now);
            if (chewing > 0) {
                p.zza *= .3f;
                p.xxa *= .3f;
                if (--chewing == 0 && newcomer(job.def)) {
                    new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(LUNCH[LUNCH.length - 1 - meals]))).finishUsingItem(level, p);
                } else if (chewing == 0) {
                    p.getFoodData().eat(8, .8f);
                    p.heal((float) Math.max(0, p.getMaxHealth() * MEAL - FED));
                }
            } else if (!danger && meals > 0 && (newcomer(job.def) ? p.canEat(false) && (p.getFoodData().getFoodLevel() < 18 || p.getHealth() < p.getMaxHealth() * .45f) : p.getHealth() < p.getMaxHealth() * .45f)) {
                meals--;
                chewing = CHEW;
            } else if (now >= nextSwing && Striker.gap(p, aim) <= 3) {
                nextSwing = now + ((Weapon) p.getMainHandItem().getItem()).pace(p);
                if (level.random.nextDouble() < job.skill.hit) strike(p);
            }
            p.doTick();
            return false;
        }

        void clear() {
            level.getEntitiesOfClass(WkMob.class, new AABB(at).inflate(110, 80, 110)).forEach(Entity::discard);
        }

        /** WK_WILD=firstmark:candlesnipe:3 keeps that many of them around, as the open country did at night. */
        private void wild() {
            String[] s = env("WK_WILD").split(":");
            if (s.length < 3 || age % 100 != 50) return;
            String id = s[0] + ":" + s[1];
            long here = level.getEntitiesOfClass(WkMob.class, new AABB(at).inflate(40, 20, 40), m -> m.isAlive() && m.contentId().equals(id)).size();
            if (here >= Integer.parseInt(s[2])) return;
            double a = level.random.nextDouble() * Math.PI * 2;
            BlockPos b = BlockPos.containing(p.getX() + Math.cos(a) * 14, at.getY(), p.getZ() + Math.sin(a) * 14);
            WkMob m = MobSystem.create(level, id, b);
            m.trial = job.hard;
            level.addFreshEntity(m);
            m.setTarget(p);
        }

        /** True when it is over. */
        boolean tick() {
            long now = level.getGameTime();
            if (job.skill != null) wild();
            channel.outboundMessages().clear();
            // Nobody sends its steps to the server, so the chunks that run would stay where it began, and a boss that charges out of them stands still for ever.
            if (age % 10 == 0 && !env("WK_FLING").equals("old")) level.getChunkSource().move(p);
            if (age == 200 && !env("WK_FLING").isEmpty()) bosses.getFirst().teleportTo(at.getX() - 90, at.getY(), at.getZ());
            if (++age > LIMIT) {
                trouble = "no end after " + LIMIT / 1200 + " minutes, " + scene();
                return true;
            }
            double both = bosses.stream().mapToDouble(LivingEntity::getHealth).sum() + p.getHealth() - (job.skill == null ? age : 0);
            if (both != quiet) {
                quiet = both;
                quietSince = age;
            } else if (age - quietSince > 1200) {
                trouble = "nobody hurt anybody for a minute, " + scene();
                return true;
            }
            if (age % 10 == 1) for (WkMob m : level.getEntitiesOfClass(WkMob.class, new AABB(at).inflate(job.def.arena + 40, 60, job.def.arena + 40), m -> m.fight != null)) if (!bosses.contains(m)) bosses.add(m);
            List<WkMob> foes = bosses.stream().filter(m -> m.isAlive() && m.fight.awake() && m.state() != WkMob.State.KNEEL).sorted(Comparator.comparingDouble(m -> Striker.gap(p, m))).toList();
            if (foes.isEmpty()) {
                if (bosses.stream().anyMatch(m -> m.isAlive() && m.state() != WkMob.State.KNEEL)) trouble = "fell asleep";
                return true;
            }
            WkMob foe = foes.getFirst();
            // The very last phase of these is no fight any more.
            if (Bout.BY_HAND.contains(job.def.id) && foe.phase() >= job.def.phases.size() - 1) return true;
            lengths[Math.min(7, foe.phase())]++;
            if (job.skill == null && (bosses.size() == 1 ? cut(foe) : age > 2400)) return true;
            shapes.values().removeIf(s -> now > s.end());
            if (job.skill != null) return person(foes, now);
            if (!move(foe, now)) swing(foes, now);
            p.doTick();
            p.setHealth(1000);
            p.getFoodData().setFoodLevel(20);
            return false;
        }

        /** Where everybody stands when a fight does not go on. */
        private String scene() {
            Vec3 mid = Vec3.atCenterOf(at);
            return bosses.stream().filter(LivingEntity::isAlive).map(m -> String.format(Locale.ROOT, "%s %s phase %d %.0f%% %s awake %s ticked %d of %d target %s invulnerable %s, %.1f apart, boss %.1f %.1f %.1f in %s on %s path %s, player %.1f %.1f %.1f in %s sees %s chewing %d", m.contentId(), m.state(), m.phase(),
                    100 * m.getHealth() / m.getMaxHealth() + (level.isPositionEntityTicking(m.blockPosition()) ? 0 : 1000), m.striker.now() == null ? "idle" : Bout.key(m.striker.now()), m.fight.awake(), m.tickCount, age, m.getTarget() == p, m.isInvulnerable(), Striker.gap(p, m), m.getX() - mid.x, m.getY() - mid.y, m.getZ() - mid.z,
                    m.getInBlockState().getBlock().getDescriptionId(), m.getBlockStateOn().getBlock().getDescriptionId(), !m.getNavigation().isDone(), p.getX() - mid.x, p.getY() - mid.y, p.getZ() - mid.z, p.getInBlockState().getBlock().getDescriptionId(), p.hasLineOfSight(m), chewing)).collect(java.util.stream.Collectors.joining("; "));
        }

        /** Half a minute of each phase is enough to know it. True when that was the last one. */
        private boolean cut(WkMob m) {
            float now = m.getHealth() / m.getMaxHealth();
            List<MobDef.Phase> all = job.def.phases;
            if (m.phase() != phase || age == 1) {
                phase = m.phase();
                from = now;
            }
            int n = Math.min(7, phase);
            boolean end = phase + 1 >= all.size();
            double to = end ? 0 : all.get(phase + 1).at();
            share[n] = from - to;
            if (lengths[n] == CUT / 2) m.setHealth((float) Math.min(m.getHealth(), ((from + to) / 2 - .01) * m.getMaxHealth()));
            if (lengths[n] < CUT) return false;
            if (!end) m.setHealth((float) (to * m.getMaxHealth()));
            return end;
        }

        /** Walks up to the boss, and out of what has already hurt it. True while it stands in a danger it can see. */
        private boolean move(WkMob foe, long now) {
            Vec3 me = p.position(), best = me;
            List<Bout.Seen> known = shapes.values().stream().filter(s -> burnt.contains(s.first())).toList();
            boolean armoured = foe.has("front_armour") && foe.state() != WkMob.State.STUN;
            Vec3 front = Vec3.directionFromRotation(0, foe.yBodyRot);
            double least = 1e9;
            for (double r : new double[]{0, 1.5, 3, 5, 8, 12}) for (int i = 0; i < (r == 0 ? 1 : 12); i++) {
                Vec3 q = me.add(Math.cos(i * Math.PI / 6) * r, 0, Math.sin(i * Math.PI / 6) * r);
                double gap = Math.hypot(q.x - foe.getX(), q.z - foe.getZ()) - foe.getBbWidth() / 2 - .3, score = r * .15 + Math.max(0, gap - 2) + (gap < .3 ? 3 : 0);
                for (Bout.Seen s : known) if (Bout.inside(level, s, q, .7)) score += 60;
                if (armoured) score += 2 + 2 * q.subtract(foe.position()).multiply(1, 0, 1).normalize().dot(front);
                if (Math.hypot(q.x - at.getX(), q.z - at.getZ()) > job.def.arena - 1) score += 40;
                if (score < least) {
                    least = score;
                    best = q;
                }
            }
            Vec3 to = foe.position().subtract(me), go = best.subtract(me).multiply(1, 0, 1);
            float yaw = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90;
            if (foe.def().has("only_moves_unseen") && now % 120 < 70) yaw += 180;
            p.setYRot(yaw);
            p.setYHeadRot(yaw);
            p.setXRot((float) -(Mth.atan2(foe.getEyeY() - p.getEyeY(), to.horizontalDistance()) * Mth.RAD_TO_DEG));
            boolean walk = go.length() > .4;
            go = walk ? go.normalize() : Vec3.ZERO;
            float sin = Mth.sin(yaw * Mth.DEG_TO_RAD), cos = Mth.cos(yaw * Mth.DEG_TO_RAD);
            p.zza = (float) (-go.x * sin + go.z * cos);
            p.xxa = (float) (go.x * cos + go.z * sin);
            p.setSprinting(walk && best.distanceTo(me) > 2);
            boolean in = false;
            boolean jump = false;
            if (job.skill != null) for (Bout.Seen s : known) if (s.shape().kind() == Danger.WAVE) {
                double ahead = me.subtract(s.shape().at().getFirst()).horizontalDistance() - (now - s.first()) * s.shape().b();
                jump |= ahead > 0 && ahead < s.shape().b() * 4;
            }
            p.setJumping(jump);
            for (Bout.Seen s : shapes.values()) in |= s.shape().kind() != Danger.WAVE && now - s.first() >= Skill.AVERAGE.react && Bout.inside(level, s, me, .5);
            p.setShiftKeyDown(p.isPassenger() && now % 20 == 0);
            return in;
        }

        private void swing(List<WkMob> foes, long now) {
            if (now < nextSwing) return;
            WkMob t = foes.stream().filter(m -> Striker.gap(p, m) <= 2.8 && p.hasLineOfSight(m)).findFirst().orElse(null);
            WkMob pest = level.getEntitiesOfClass(WkMob.class, p.getBoundingBox().inflate(2.8), m -> m.fight == null && m.isAlive() && Hooks.mayHurt(p, m)).stream().findFirst().orElse(null);
            double power = BLOW;
            if (t != null && t.isInvulnerable()) t = foes.stream().filter(m -> !m.isInvulnerable() && Striker.gap(p, m) <= 2.8).findFirst().orElse(null);
            if (t != null) lastReach = now;
            if (t == null || pest != null && level.random.nextInt(3) == 0) t = pest;
            if (t == null) {
                t = foes.getFirst();
                if (now - lastReach < 25 || p.distanceTo(t) > 28 || !p.hasLineOfSight(t)) return;
                power = BLOW * .8;
                nextSwing = now + 22;
            } else nextSwing = now + SWING;
            t.invulnerableTime = 0;
            boolean helpless = t.state() == WkMob.State.STUN || t.state() == WkMob.State.OPEN;
            if (t.fight != null) chances[Math.min(7, foes.getFirst().phase())] += power * (helpless ? 1.5 : t.has("front_armour") && t.state() == WkMob.State.NORMAL ? .6 : 1) + (helpless && now - finished > 100 ? 4 : 0);
            if (helpless && now - finished > 100) finished = now;
            t.hurt(level.damageSources().playerAttack(p), (float) (Balance.weapon(Balance.tier(job.def.act)) * power * .65));
        }

        /** Won 1, lost 0, out of time -1. */
        void played(int won) {
            double done = 1 - bosses.stream().mapToDouble(m -> m.isAlive() ? m.getHealth() / m.getMaxHealth() : 0).average().orElse(0), max = p.getMaxHealth();
            // Read by the script that plays all of them in the night: won, seconds, seconds to the end at this speed, health left, bars lost in a minute, biggest blow.
            System.out.printf(Locale.ROOT, "FIGHT\t%s\t%s\t%d\t%s\t%s\t%d\t%.0f\t%.0f\t%.2f\t%.2f\t%.2f\t%s\t%.2f%n", job.def.id, job.def.kind, job.def.act, job.skill, job.hard, won, age / 20., age / 20. / Math.max(.02, done), p.getHealth() / max, lost / max / age * 1200, worst / max,
                    trouble.isEmpty() ? blame.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse("-") : trouble, bosses.getFirst().tickCount / (double) age);
            System.out.printf(Locale.ROOT, "KILLS\t%s\tphase %d\t%s%n", job.def.id, bosses.getFirst().phase(), top(blame, blame.values().stream().mapToDouble(d -> d).sum()));
            PLAYED.computeIfAbsent(job.def.id, k -> new ArrayList<>()).add(new double[]{won, age / 20., p.getHealth() / p.getMaxHealth(), trouble.isEmpty() ? 0 : 1, lost / max / age * 1200, done});
        }

        void hurt(DamageSource source, double taken) {
            long now = level.getGameTime();
            Bout.Seen by = shapes.values().stream().filter(s -> s.shape().kind() == Danger.WAVE || s.shape().kind() == Danger.BEAM || Bout.inside(level, s, p.position(), 1.5)).min(Comparator.comparingLong(Bout.Seen::first)).orElse(null);
            if (by != null && job.skill == null) burnt.add(by.first());
            WkMob from = source.getEntity() instanceof WkMob m ? m : null;
            Atk a = from == null ? null : from.blow != null ? from.blow : last.get(from);
            // The warning counts from the raised arm, also for a wave or a shot that arrives later.
            long begun = a == null ? now : begins.getOrDefault(from.getId() + Bout.key(a), now - Math.max(1, a.warn(from.warning())));
            if (now - begun > 300) begun = now - a.warn(from.warning());
            long group = by != null ? by.first() : a != null && a.windup > 0 ? -2 - from.getId() * 100000L - begun : -1;
            // Whoever stands in something nasty walks out of it.
            if (job.skill == null && group != -1 && now - caught.computeIfAbsent(group, g -> now) > 30) return;
            pains.add(new Pain(age, bosses.isEmpty() ? 0 : bosses.getFirst().phase(), taken, group, (int) (now - (by != null ? Math.min(by.first(), begun) : begun))));
            String what = from == null ? source.getMsgId() : from.fight == null ? "helpers" : a == null ? "nothing" : Bout.key(a);
            if (group == -1 || pains.getLast().lead < Skill.AVERAGE.react + 4) bare.merge(what, taken, Double::sum);
            blame.merge(what + (group == -1 ? " (no warning)" : ""), taken, Double::sum);
        }

        /** Damage of a minute that nobody can step out of, by name. */
        private final Map<String, Double> bare = new HashMap<>();
        final Map<WkMob, Atk> last = new WeakHashMap<>();
        private final Map<WkMob, Atk> running = new WeakHashMap<>();
        private final Map<String, Long> begins = new HashMap<>();
        private final Map<Long, Long> caught = new HashMap<>();

        void follow() {
            for (WkMob m : bosses) {
                Atk a = m.striker.now();
                if (a != null) last.put(m, a);
                if (running.put(m, a) != a && a != null) begins.put(m.getId() + Bout.key(a), level.getGameTime());
            }
        }

        /** Draws whole fights out of the stretches of this one, phase by phase. One line for each player and difficulty. */
        void judge() {
            List<List<List<Pain>>> phases = new ArrayList<>();
            List<double[]> pace = new ArrayList<>();
            int start = 0;
            double known = Arrays.stream(share).sum();
            for (int n = 0; n < 8; n++) {
                if (lengths[n] == 0) continue;
                int phase = n, count = Math.max(1, Math.round(lengths[n] / (float) STRETCH));
                List<List<Pain>> bins = new ArrayList<>();
                for (int i = 0; i < count; i++) bins.add(new ArrayList<>());
                for (Pain x : pains) if (x.phase == phase) bins.get(Mth.clamp((x.at - start) * count / lengths[n], 0, count - 1)).add(x);
                start += lengths[n];
                phases.add(bins);
                // Good hits per tick, and good hits needed.
                double need = (known > 0 ? share[n] / (Bout.BY_HAND.contains(job.def.id) ? 1 : known) : lengths[n] / (double) age) * whole() / (Balance.weapon(Balance.tier(job.def.act)) * GEAR[Math.min(5, job.def.act)]);
                pace.add(new double[]{Math.max(chances[n], .5) / lengths[n], need});
            }
            double all = blame.values().stream().mapToDouble(d -> d).sum(), max = health(job.def.act);
            String worst = blame.entrySet().stream().max(Map.Entry.comparingByValue()).map(e -> e.getKey() + " " + Math.round(e.getValue() * 100 / all) + "%").orElse("-");
            System.out.printf(Locale.ROOT, "BLAME %s: %s. No time to react: %s%n", job.def.id, top(blame, all), top(bare, all));
            RAW.add(job.def.id + "\t" + job.def.kind + "\t" + job.def.act + "\t" + max + "\t" + armour(job.def.act) + "\t" + String.join("|", java.util.stream.IntStream.range(0, phases.size()).mapToObj(k -> pace.get(k)[0] + ";" + pace.get(k)[1] + ";"
                    + String.join("/", phases.get(k).stream().map(bin -> String.join(",", bin.stream().map(x -> String.format(Locale.ROOT, "%.2f:%d:%d", x.damage, x.group, x.lead)).toList())).toList())).toList()));
            // First the health that makes the fight long enough, then the damage that makes the average player win as often as he should.
            boolean boss = job.def.kind.equals("boss");
            double time = draw(phases, pace, Skill.AVERAGE, Difficulty.FAIR, 0)[1], longer = Mth.clamp(time, boss ? 200 : 70, boss ? 280 : 110) / time;
            for (double[] d : pace) d[1] *= longer;
            double goal = boss ? .64 : .79, low = .1, high = 4;
            for (int i = 0; i < 14; i++) {
                double mid = Math.sqrt(low * high);
                if (draw(phases, pace, Skill.AVERAGE, Difficulty.FAIR, mid)[0] > goal) low = mid;
                else high = mid;
            }
            for (double[] d : pace) d[1] /= longer;
            for (String id : bosses.stream().map(WkMob::contentId).distinct().toList()) TUNED.put(id, String.format(Locale.ROOT, "%s %.2f %.2f", id, Tuning.damage(id) * low, Tuning.health(id) * longer));
            for (Skill skill : Skill.values()) for (Difficulty hard : Difficulty.values()) {
                double[] got = draw(phases, pace, skill, hard, 1);
                RESULTS.put(job.def.id + "\t" + skill + "\t" + hard, String.join("\t", job.def.id, "" + skill, "" + hard, job.def.kind, "" + job.def.act, "" + Math.round(got[0] * 100), "" + Math.round(got[1]),
                        "" + Math.round(got[2] * 100), String.format(Locale.ROOT, "%.2f", all * armour(job.def.act) / max / age * 1200), worst, trouble));
            }
        }

        private static String top(Map<String, Double> of, double all) {
            return String.join(", ", of.entrySet().stream().sorted(Map.Entry.<String, Double>comparingByValue().reversed()).limit(5).map(e -> e.getKey() + " " + Math.round(e.getValue() * 100 / all) + "%").toList());
        }

        /** Share of wins, seconds, share of health left after a win. */
        private double[] draw(List<List<List<Pain>>> phases, List<double[]> pace, Skill skill, Difficulty hard, double factor) {
            double max = health(job.def.act);
            Random random = new Random(7);
            // Pauses and warnings shrink, the swing itself does not. On Merciless the extra attacks join.
            double busy = 62 / (22 * hard.warning + 10 + 30 * hard.pause) * (hard == Difficulty.MERCILESS ? 1.1 : 1), armour = armour(job.def.act) * hard.damage * factor;
            int wins = 0, fights = 400;
            double left = 0, time = 0;
            for (int f = 0; f < fights; f++) {
                double hp = max, fed = FED, form = random.nextGaussian(), hit = Mth.clamp(skill.hit + form * .06, .1, .97), dodge = Mth.clamp(skill.dodge + form * .09, .1, .97);
                int food = skill.meals;
                for (int k = 0; k < phases.size(); k++) {
                    double stretches = pace.get(k)[1] * hard.health / (pace.get(k)[0] * hit * STRETCH);
                    time += stretches;
                    for (double i = random.nextDouble(); i < stretches * busy && hp > 0; i++) {
                        Map<Long, Boolean> minds = new HashMap<>();
                        for (Pain x : phases.get(k).get(random.nextInt(phases.get(k).size()))) {
                            if (x.group != -1 && x.lead * hard.warning >= skill.react + 4 && minds.computeIfAbsent(x.group, g -> random.nextDouble() < dodge)) continue;
                            if (hp <= 0) break;
                            hp -= x.damage * armour;
                        }
                        double mend = Math.min(Math.min(fed, STRETCH / 10.), max - hp);
                        if (hp > 0) {
                            hp += mend;
                            fed -= mend;
                        }
                        if (hp > 0 && hp < max * .45 && food-- > 0) {
                            hp = Math.min(max, hp + max * MEAL);
                            i -= CHEW / (double) STRETCH;
                        }
                    }
                }
                if (hp <= 0) continue;
                wins++;
                left += hp / max;
            }
            return new double[]{wins / (double) fights, time / fights * STRETCH / 20, wins == 0 ? 0 : left / wins};
        }

        /** Health of it and its partner together. */
        private double whole() {
            return bosses.stream().map(WkMob::contentId).distinct().mapToDouble(id -> MobDef.of(id).health).sum();
        }
    }

    private static final List<Slot> ALL = new ArrayList<>();
    private static final Deque<Job> QUEUE = new ArrayDeque<>();
    private static final Map<String, String> RESULTS = new TreeMap<>(), TUNED = new TreeMap<>();
    /** The stretches themselves, to try numbers without another game. */
    private static final List<String> RAW = new ArrayList<>();
    private static int left = -1;

    private static final java.lang.reflect.Method SWING_IT;

    static {
        try {
            SWING_IT = Class.forName("dev.worldkeepers.combat.Moves").getDeclaredMethod("swing", ServerPlayer.class);
            SWING_IT.setAccessible(true);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private Human() {}

    /** The left button. */
    static void strike(ServerPlayer p) {
        try {
            SWING_IT.invoke(null, p);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    static String env(String name) {
        return Objects.requireNonNullElse(System.getenv(name), "");
    }

    public static boolean wanted() {
        return !env("WK_HUMAN").isEmpty();
    }

    /** AVERAGE:FAIR:12 plays every boss twelve times with real gear and real hearts, to check the drawn fights against. */
    private static final String PLAY = env("WK_PLAY");
    private static final Map<String, List<double[]>> PLAYED = new TreeMap<>();

    /** So many bosses of that act beaten, and none of a later one. */
    static void record(ServerPlayer p, int act, int won) {
        Keeper.of(p).tag().remove("bosses");
        MobDef.ALL.values().stream().filter(d -> d.kind.equals("boss") && d.act == act).limit(won).forEach(d -> Keeper.of(p).sub("bosses").putInt(d.id, 1));
    }

    /** Whole health and tuned damage of a boss that wakes up in front of somebody with that record. */
    public static double[] strength(ServerPlayer p, String id, int act, int won) {
        record(p, act, won);
        WkMob m = MobSystem.create(p.serverLevel(), id, p.blockPosition());
        m.trial = Difficulty.FAIR;
        m.measure(List.of(p));
        return new double[]{m.whole(), m.tuned()};
    }

    /** WK_TUNE="firstmark:lost_mile 1.2 1.6 1.0" tries other values than those in Tuning, without a build. Several with commas, a fifth number is for Cruel. */
    @SuppressWarnings("unchecked")
    private static void retune(String line) {
        String[] a = line.trim().split(" ");
        if (a.length < 4) return;
        try {
            float before = Tuning.health(a[0]);
            String[] maps = {"DAMAGE", "HEALTH", "CALM", "CRUEL"};
            for (int i = 0; i < Math.min(4, a.length - 1); i++) {
                var f = Tuning.class.getDeclaredField(maps[i]);
                f.setAccessible(true);
                ((Map<String, Float>) f.get(null)).put(a[0], Float.parseFloat(a[i + 1]));
            }
            var health = MobDef.class.getDeclaredField("health");
            health.setAccessible(true);
            MobDef d = MobDef.of(a[0]);
            health.set(d, (float) (((Number) health.get(d)).doubleValue() * Tuning.health(a[0]) / before));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** WK_HUMAN=1. WK_BOSS=museum,workshop:nearly leaves the others out. */
    public static void play(GameTestHelper t) {
        if (!wanted()) {
            t.succeed();
            return;
        }
        for (String one : env("WK_TUNE").split(",")) retune(one);
        String only = env("WK_BOSS");
        Set<String> pairs = new HashSet<>();
        for (MobDef d : MobDef.ALL.values()) {
            if (!d.boss() || pairs.contains(d.id) || !only.isEmpty() && !List.of(only.split(",")).contains(d.ns) && !List.of(only.split(",")).contains(d.id)) continue;
            pairs.add(Content.str(d.json, "pair", ""));
            MobDef.ALL.values().stream().filter(o -> Content.str(o.json, "pair", "").equals(d.id)).forEach(o -> pairs.add(o.id));
            int times = PLAY.isEmpty() ? 0 : Integer.parseInt(PLAY.split(":")[2]);
            if (times == 0) QUEUE.add(new Job(d, null, Difficulty.FAIR));
            for (int i = 0; i < times; i++) QUEUE.add(new Job(d, Skill.valueOf(PLAY.split(":")[0]), Difficulty.valueOf(PLAY.split(":")[1])));
        }
        left = QUEUE.size();
        // The runner stops the game 400 seconds after the tests began.
        long until = System.nanoTime() + SECONDS * 1_000_000_000L;
        ServerLevel level = t.getLevel();
        level.getServer().getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_RANDOMTICKING).set(0, level.getServer());
        // More only loads chunks nobody looks at, less and a boss that is thrown out of its arena stands still.
        int far = env("WK_FLING").equals("old") ? 2 : 4;
        level.getServer().getPlayerList().setViewDistance(far);
        level.getServer().getPlayerList().setSimulationDistance(far);
        level.getServer().getAllLevels().forEach(l -> l.noSave = true);
        level.getServer().getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING).set(false, level.getServer());
        Danger.watch = (l, s) -> {
            for (Slot b : ALL) if (b.job != null && s.at().getFirst().subtract(Vec3.atCenterOf(b.at)).horizontalDistance() < 130) {
                if (s.total() == 0 && s.a() == 0) b.shapes.remove(s.id());
                else {
                    Bout.Seen old = b.shapes.get(s.id());
                    long now = l.getGameTime();
                    b.shapes.put(s.id(), new Bout.Seen(s, old == null ? now : old.first(), now));
                }
            }
        };
        ServerLivingEntityEvents.AFTER_DAMAGE.register((e, source, base, taken, blocked) -> {
            for (Slot b : ALL) if (b.p == e && b.job != null) b.hurt(source, taken);
        });
        ServerLivingEntityEvents.ALLOW_DEATH.register((e, source, amount) -> {
            for (Slot b : ALL) if (b.p == e) {
                b.fell = true;
                e.setHealth(1);
                return false;
            }
            return true;
        });
        level.getServer().setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
        ServerTickEvents.END_SERVER_TICK.register(s -> {
            if (System.nanoTime() > until) {
                for (Slot b : ALL) if (b.job != null) {
                    // Two phases tell more than nothing.
                    if (b.job.skill == null && b.age > 900) b.judge();
                    else if (b.job.skill != null && b.age > 900) b.played(-1);
                    else System.out.println("UNFINISHED " + b.job.def.id);
                    b.job = null;
                }
                return;
            }
            if (ALL.size() < SLOTS && QUEUE.stream().anyMatch(j -> free(j, ALL.size() < WIDE)) && ALL.stream().noneMatch(b -> b.job == null)) ALL.add(new Slot(level, ALL.size()));
            for (Slot b : ALL) {
                if (b.rest > 0) b.rest--;
                else if (b.job == null) {
                    Job next = QUEUE.stream().filter(j -> free(j, b.wide)).findFirst().orElse(null);
                    if (next == null) continue;
                    QUEUE.remove(next);
                    b.begin(next);
                } else {
                    boolean over;
                    try {
                        b.follow();
                        over = b.tick();
                    } catch (RuntimeException e) {
                        b.trouble = e.toString();
                        over = true;
                    }
                    if (!over) continue;
                    if (b.job.skill == null) b.judge();
                    else b.played(b.fell || !b.trouble.isEmpty() ? 0 : 1);
                    b.job = null;
                    b.clear();
                    b.rest = 60;
                    left--;
                }
            }
        });
        t.startSequence().thenWaitUntil(() -> t.assertTrue(System.nanoTime() > until || !ALL.isEmpty() && QUEUE.isEmpty() && ALL.stream().allMatch(b -> b.job == null), "still playing")).thenExecute(Human::write).thenSucceed();
    }

    /** The same boss never fights twice at once: some keep their tricks in one place for the whole world. Wide places serve the big arenas first. */
    private static boolean free(Job j, boolean wide) {
        return (j.def.arena > 24 ? wide : !wide || QUEUE.stream().noneMatch(o -> o.def.arena > 24)) && ALL.stream().noneMatch(o -> o.job != null && o.job.def == j.def);
    }

    // --- the page -----------------------------------------------------------------------------------------------------

    private static void write() {
        // Hearts lost in a minute and the length it would have had at this speed: these two decide a fight.
        PLAYED.forEach((id, all) -> System.out.printf(Locale.ROOT, "PLAYED\t%s\t%d\t%d\t%.0f\t%.2f\t%.2f\t%.2f%n", id, all.stream().filter(a -> a[0] > 0).count(), all.stream().filter(a -> a[0] >= 0).count(), all.stream().mapToDouble(a -> a[1] / Math.max(.02, a[5])).average().orElse(0),
                all.stream().mapToDouble(a -> a[4]).average().orElse(0), all.stream().filter(a -> a[0] > 0).mapToDouble(a -> a[2]).average().orElse(0), all.stream().mapToDouble(a -> a[3]).average().orElse(0)));
        if (RESULTS.isEmpty()) return;
        try {
            Map<String, String> rows = new TreeMap<>();
            if (Files.exists(ROWS)) for (String l : Files.readAllLines(ROWS)) rows.put(String.join("\t", Arrays.copyOf(l.split("\t"), 3)), l);
            // One fight is good to ten points. A row is the mean of all runs since the file was deleted; do that after new numbers.
            RESULTS.forEach((k, v) -> rows.merge(k, v, Human::mean));
            Files.write(ROWS, rows.values());
            Files.write(Path.of("../human_last.tsv"), RESULTS.values());
            Files.write(Path.of("../human_raw.tsv"), RAW);
            Files.write(Path.of("../tuning.txt"), TUNED.values());
            Files.writeString(PAGE, Page.of(rows));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        System.out.println("HUMAN " + RESULTS.size() / 12 + " fights, " + QUEUE.size() + " not played for lack of time");
    }

    /** The last column counts the runs. */
    private static String mean(String old, String now) {
        String[] a = Arrays.copyOf(old.split("\t", -1), 12), b = Arrays.copyOf(now.split("\t", -1), 12);
        int n = a[11] == null || a[11].isEmpty() ? 1 : Integer.parseInt(a[11]);
        for (int i = 5; i < 8; i++) b[i] = "" + Math.round((Double.parseDouble(a[i]) * n + Double.parseDouble(b[i])) / (n + 1));
        if (b[10] == null) b[10] = "";
        b[11] = "" + (n + 1);
        return String.join("\t", b);
    }

    private static final class Page {
        /** Wins of poor on Gentle, average on Fair, good on Fair, average on Cruel, good on Merciless, seconds. Bosses, then minibosses. */
        private static final String BEFORE = """
                firstmark 50 50 73 36 4 125 96 76 100 28 40 61
                museum 38 28 57 25 22 180 75 68 92 41 44 72
                workshop 100 100 100 100 85 133 81 71 95 42 47 62
                buried_sun 50 43 66 7 9 187 100 99 100 69 64 47
                last_migration 52 42 90 4 18 228 100 96 100 46 50 52
                sleeping_kingdom 96 74 100 13 27 139 100 98 100 53 57 57
                bone_orchard · · · · · · 92 73 99 23 24 70
                borrowed_moon 99 83 100 11 39 178 100 99 100 83 83 44
                seventh_expedition · · · · · · · · · · · ·
                false_heaven 83 38 92 28 29 146 100 95 100 74 66 47
                empty_throne 100 100 100 100 100 64 100 100 100 94 86 45""";

        static String of(Map<String, String> rows) {
            StringBuilder o = new StringBuilder("""
                    # How hard it is, measured

                    Written by `WK_HUMAN=1 WK_BOSS=museum,workshop:nearly python3 check test Boss` (some worlds at a time, the page keeps the others). A scripted fighter with gear of the act (medium armour, a sword of the tier, worn things nobody polished) stays close to every boss and does not step aside. Everything that would have hit is written down with the time its warning was up, counted from the raised arm, also for shots and waves that land later. From these stretches 400 fights are drawn for each of three players on each difficulty. The same pages of notes give the numbers in `mob/Tuning.java`: damage, health, and calm (longer pauses and warnings).

                    | Player | Understands a warning after | Steps out of | Lands | Eats |
                    | --- | --- | --- | --- | --- |
                    | good | 0.3 s | 85% | 80% | twice |
                    | average | 0.45 s | 65% | 65% | three times |
                    | poor | 0.7 s | 40% | 50% | three times |

                    Nobody is equally good every day: these shares move by about a tenth from fight to fight. A meal gives back 35% and takes 1.6 seconds, a full stomach mends nine more. First try, no learning, no relics, no techniques, no friends: all of that is reserve. One measured fight gives a number that is good to about ten points, so every row is the mean of three to five (`build/human.tsv` collects them, delete it after new numbers).

                    Nothing worn that heals is counted either. All gear together should not mend more than 8 health a minute in a boss fight.

                    `WK_PLAY=AVERAGE:FAIR:3` lets the same person really play instead, with real hearts and real steps.

                    """);
            o.append("## Goals\n\n| | Goal | Bosses | Minibosses |\n| --- | --- | ---: | ---: |\n");
            String[][] goals = {{"AVERAGE", "FAIR", "60 to 75%, minibosses 80%"}, {"GOOD", "FAIR", "90%"}, {"POOR", "GENTLE", "85%"}, {"AVERAGE", "CRUEL", "25 to 40%"}, {"GOOD", "MERCILESS", "30 to 50%"}};
            for (String[] g : goals) o.append("| ").append(g[0].toLowerCase()).append(" on ").append(g[1].toLowerCase()).append(" | ").append(g[2]).append(" | ").append(mean(rows, g[0], g[1], "boss")).append(" | ").append(mean(rows, g[0], g[1], "miniboss")).append(" |\n");
            o.append("\n## Before and after\n\nMean of each world: poor on Gentle, average on Fair, good on Fair, average on Cruel, good on Merciless. \"Before\" is the same player against the untouched bosses, on the steeper Cruel and Merciless of then.\n\n| World | Bosses before | Bosses now | Minibosses before | Minibosses now |\n| --- | --- | --- | --- | --- |\n");
            for (String l : BEFORE.lines().toList()) {
                String[] c = l.trim().split(" ");
                o.append("| ").append(c[0]);
                for (int k = 0; k < 2; k++) o.append(" | ").append(told(Arrays.copyOfRange(c, 1 + k * 6, 7 + k * 6))).append(" | ").append(told(now(rows, c[0], k == 0 ? "boss" : "miniboss")));
                o.append(" |\n");
            }
            o.append("\n## Every fight\n\nWin rate in percent for poor / average / good. Length, health left and the attack that hurts most: average player on Fair.\n\n");
            String ns = "";
            for (MobDef d : MobDef.ALL.values().stream().filter(MobDef::boss).sorted(Comparator.comparing((MobDef d) -> d.act).thenComparing(d -> d.ns).thenComparing(d -> d.kind)).toList()) {
                if (rows.keySet().stream().noneMatch(k -> k.startsWith(d.id + "\t"))) continue;
                if (!ns.equals(d.ns)) o.append(ns.isEmpty() ? "" : "\n").append("### ").append(ns = d.ns).append(", act ").append(d.act).append("\n\n| | Gentle | Fair | Cruel | Merciless | Length | Left | Hurts most |\n| --- | --- | --- | --- | --- | ---: | ---: | --- |\n");
                o.append("| ").append(d.kind.equals("boss") ? "**" + d.name + "**" : d.name);
                for (Difficulty h : Difficulty.values()) {
                    o.append(" | ");
                    for (Skill s : new Skill[]{Skill.POOR, Skill.AVERAGE, Skill.GOOD}) o.append(s == Skill.POOR ? "" : " / ").append(col(rows, d.id, s.name(), h.name(), 5));
                }
                String len = col(rows, d.id, "AVERAGE", "FAIR", 6);
                o.append(" | ").append(len.equals("·") ? len : Integer.parseInt(len) / 60 + ":" + String.format("%02d", Integer.parseInt(len) % 60)).append(" | ").append(col(rows, d.id, "AVERAGE", "FAIR", 7)).append("% | ").append(col(rows, d.id, "AVERAGE", "FAIR", 9).replace("|", "/"));
                String bad = col(rows, d.id, "AVERAGE", "FAIR", 10);
                o.append(bad.equals("·") || bad.isEmpty() ? "" : " (" + bad + ")").append(" |\n");
            }
            return o.toString();
        }

        private static String told(String[] c) {
            return c[5].equals("·") ? "not measured" : String.join(" / ", Arrays.copyOf(c, 5)) + ", " + Integer.parseInt(c[5]) / 60 + ":" + String.format("%02d", Integer.parseInt(c[5]) % 60);
        }

        private static String[] now(Map<String, String> rows, String ns, String kind) {
            String[] who = {"POOR\tGENTLE", "AVERAGE\tFAIR", "GOOD\tFAIR", "AVERAGE\tCRUEL", "GOOD\tMERCILESS", "AVERAGE\tFAIR"}, out = new String[6];
            for (int i = 0; i < 6; i++) {
                int n = i == 5 ? 6 : 5;
                String of = who[i];
                var all = rows.entrySet().stream().filter(e -> e.getKey().startsWith(ns + ":") && e.getKey().endsWith(of)).map(e -> e.getValue().split("\t")).filter(c -> c[3].equals(kind)).mapToInt(c -> Integer.parseInt(c[n])).average();
                out[i] = all.isEmpty() ? "·" : "" + Math.round(all.getAsDouble());
            }
            return out;
        }

        private static String col(Map<String, String> rows, String id, String skill, String hard, int n) {
            String r = rows.get(id + "\t" + skill + "\t" + hard);
            String[] c = r == null ? new String[0] : r.split("\t");
            return n < c.length ? c[n] : "·";
        }

        private static String mean(Map<String, String> rows, String skill, String hard, String kind) {
            var all = rows.values().stream().map(r -> r.split("\t")).filter(c -> c[1].equals(skill) && c[2].equals(hard) && c[3].equals(kind)).mapToInt(c -> Integer.parseInt(c[5])).summaryStatistics();
            return all.getCount() == 0 ? "·" : Math.round(all.getAverage()) + "% (" + all.getMin() + " to " + all.getMax() + ")";
        }
    }
}
