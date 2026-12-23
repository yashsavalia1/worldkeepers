package dev.worldkeepers.mob;

import com.google.gson.JsonObject;
import dev.worldkeepers.combat.*;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.world.WorldSystem;
import dev.worldkeepers.worlds.RoadLamps;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** A newcomer with the first weapon and Marta's set: how many blows the first creatures take, and whether the way to the first boss can be survived. */
public final class Walks {
    private static final String[] ROLES = {"sword", "bow", "staff", "daggers", "hammer", "catalyst"};
    private static final String[] LUNCH = {"worldkeepers:long_table_stew", "minecraft:cooked_beef", "minecraft:cooked_beef", "minecraft:cooked_beef", "minecraft:cooked_beef", "firstmark:barley_loaf", "firstmark:barley_loaf", "firstmark:barley_loaf", "firstmark:barley_loaf"};
    private static final int REACT = Human.Skill.AVERAGE.react;

    private Walks() {}

    private static ItemStack item(String id) {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)));
    }

    private static void dress(ServerPlayer p, String role) {
        p.getInventory().clearContent();
        ItemStack s = item("worldkeepers:keeper_" + role);
        s.set(CombatSystem.TIER, 0);
        p.setItemInHand(InteractionHand.MAIN_HAND, s);
        for (String part : new String[]{"helmet", "chestplate", "leggings", "boots"}) {
            ItemStack a = item("worldkeepers:keeper_medium_" + part);
            a.set(CombatSystem.TIER, 0);
            p.setItemSlot(((net.minecraft.world.item.ArmorItem) a.getItem()).getEquipmentSlot(), a);
        }
        Objects.requireNonNull(p.getAttribute(Attributes.MAX_HEALTH)).setBaseValue(22);
        p.setHealth(22);
        p.getFoodData().setFoodLevel(20);
        p.getFoodData().setSaturation(5);
    }

    private static boolean near(Type t) {
        return t == Type.SWORD || t == Type.DAGGERS || t == Type.HAMMER;
    }

    private static void look(ServerPlayer p, Vec3 at) {
        Vec3 to = at.subtract(p.getEyePosition());
        float yaw = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90;
        p.setYRot(yaw);
        p.setYHeadRot(yaw);
        p.setXRot((float) -(Mth.atan2(to.y, to.horizontalDistance()) * Mth.RAD_TO_DEG));
    }

    /** Left button, or for the bow the right one held until it is drawn. Returns when the next one may come. */
    private static long press(ServerPlayer p, long now, long next) {
        Weapon w = (Weapon) p.getMainHandItem().getItem();
        if (w.type == Type.BOW) {
            if (p.isUsingItem()) {
                if (p.getTicksUsingItem() < w.fullDraw()) return next;
                p.releaseUsingItem();
                return now + 4;
            }
            if (now >= next) p.gameMode.useItem(p, p.serverLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
            return next;
        }
        if (now < next) return next;
        Human.strike(p);
        return now + w.pace(p);
    }

    /** All hostile creatures that walk about in the first two zones. */
    private static List<MobDef> first() {
        Set<MobDef> out = new LinkedHashSet<>();
        for (JsonObject z : Content.objects(Content.obj(Content.file("firstmark"), "world"), "zones")) if (Set.of("fields", "marker_valley").contains(Content.str(z, "id", "").replaceFirst(".*:", "")))
            for (JsonObject s : Content.objects(z, "spawns")) if (MobDef.of(Content.str(s, "mob", "")).mood.equals("hostile")) out.add(MobDef.of(Content.str(s, "mob", "")));
        return new ArrayList<>(out);
    }

    // --- blows --------------------------------------------------------------------------------------------------------

    /** Every first weapon against every first creature that stands still, five times. */
    public static void hits(GameTestHelper t) {
        if (System.getenv("WK_LAND") != null) {
            t.succeed();
            return;
        }
        ServerLevel level = t.getLevel();
        level.getServer().getPlayerList().setViewDistance(3);
        level.getServer().getPlayerList().setSimulationDistance(3);
        List<MobDef> all = first();
        t.assertTrue(all.size() > 4, "no creatures in the first zones");
        class One {
            final String role;
            final ServerPlayer p;
            final BlockPos at;
            final Map<String, double[]> sum = new LinkedHashMap<>();
            int job;
            WkMob m;
            long begun, next, rest;
            int hits;

            One(int n) {
                role = ROLES[n];
                at = new BlockPos(20000 + n * 200, level.getMinBuildHeight() + 4, 20000);
                p = Dummy.join(level, "hits_" + role);
                p.teleportTo(at.getX() + .5, at.getY(), at.getZ() + .5);
            }

            boolean tick(long now) {
                if (job >= all.size() * 5) return true;
                if (now % 10 == 0) level.getChunkSource().move(p);
                if (!level.isPositionEntityTicking(at) || now < rest) return false;
                p.setHealth(22);
                if (m == null) {
                    if (p.onGround() || now > rest + 100) {
                        dress(p, role);
                        MobDef d = all.get(job / 5);
                        p.teleportTo(at.getX() + .5, p.getY(), at.getZ() + .5);
                        m = MobSystem.create(level, d.id, BlockPos.containing(at.getX(), p.getY(), at.getZ() + (near(((Weapon) p.getMainHandItem().getItem()).type) ? 2 : 7)));
                        m.trial = Difficulty.FAIR;
                        m.setNoAi(true);
                        level.addFreshEntity(m);
                        begun = now;
                        next = now + 10;
                        hits = 0;
                    }
                } else if (!m.isAlive() || now - begun > 600) {
                    double[] a = sum.computeIfAbsent(m.contentId(), k -> new double[4]);
                    a[0]++;
                    a[1] += hits;
                    a[2] += now - begun - 10;
                    a[3] = m.getMaxHealth();
                    m.discard();
                    m = null;
                    job++;
                    p.stopUsingItem();
                    rest = now + 30;
                } else if (now >= begun + 10) {
                    look(p, m.getBoundingBox().getCenter());
                    next = press(p, now, next);
                }
                p.doTick();
                return false;
            }
        }
        List<One> ones = new ArrayList<>();
        for (int i = 0; i < ROLES.length; i++) ones.add(new One(i));
        ServerLivingEntityEvents.AFTER_DAMAGE.register((e, source, base, taken, blocked) -> {
            for (One o : ones) if (o.m == e) o.hits++;
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((e, source) -> {
            for (One o : ones) if (o.m == e) o.hits++;
        });
        t.onEachTick(() -> {
            boolean over = true;
            for (One o : ones) over &= o.tick(level.getGameTime());
            if (!over) return;
            StringBuilder off = new StringBuilder();
            for (One o : ones) {
                o.sum.forEach((id, a) -> {
                    System.out.printf(Locale.ROOT, "HITS\t%s\t%s\t%.0f\t%.1f\t%.2f%n", o.role, id, a[3], a[1] / a[0], a[2] / a[0] / 20);
                    if (a[1] / a[0] > (o.role.equals("daggers") ? 7.1 : 4.6)) off.append(String.format(Locale.ROOT, "%s takes %.1f of the %s, ", id, a[1] / a[0], o.role));
                });
                level.getServer().getPlayerList().remove(o.p);
            }
            t.assertTrue(off.isEmpty(), off.toString());
            t.succeed();
        });
    }

    /** Of four geese only the one that was hit bites, and at most one more. */
    public static void geese(GameTestHelper t) {
        if (System.getenv("WK_LAND") != null) {
            t.succeed();
            return;
        }
        ServerLevel level = t.getLevel();
        BlockPos at = t.absolutePos(new BlockPos(3, 2, 3));
        ServerPlayer p = Dummy.join(level, "goose_hunter");
        p.teleportTo(at.getX() + .5, at.getY(), at.getZ() + .5);
        List<WkMob> geese = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            WkMob m = MobSystem.create(level, "firstmark:gate_goose", at.offset(i % 2 * 2 + 1, 0, i / 2 * 2 + 1));
            level.addFreshEntity(m);
            geese.add(m);
        }
        t.startSequence().thenIdle(40).thenExecute(() -> {
            t.assertTrue(geese.stream().noneMatch(m -> m.getTarget() != null), "a goose began it");
            geese.getFirst().hurt(level.damageSources().playerAttack(p), 1);
        }).thenIdle(60).thenExecute(() -> {
            long after = geese.stream().filter(m -> m.getTarget() == p).count();
            t.assertTrue(after >= 1 && after <= 2, after + " geese answer one blow");
            geese.forEach(Entity::discard);
            level.getServer().getPlayerList().remove(p);
        }).thenSucceed();
    }

    // --- the way ------------------------------------------------------------------------------------------------------

    private static final class Walker {
        final ServerLevel level;
        final List<Vec3> way;
        final ServerPlayer p;
        final String role;
        final double side;
        final int group;
        Walker mate;
        int at, meals, chewing, age, most, two, stuck, hopeless;
        long next;
        boolean fell, over;
        String end = "";
        double lost;
        private float was;
        Mob foe;
        final Set<Mob> given = new HashSet<>();
        final Map<UUID, String> met = new LinkedHashMap<>();
        final Map<Integer, Bout.Seen> shapes = new HashMap<>();
        final Set<Long> seen = new HashSet<>(), burnt = new HashSet<>();

        Walker(ServerLevel level, List<Vec3> way, int n, int group, String role, double side) {
            this.level = level;
            this.way = way;
            this.role = role;
            this.side = side;
            this.group = group;
            p = Dummy.join(level, "walk" + n);
            dress(p, role);
            Vec3 v = way.getFirst();
            p.teleportTo(v.x + side, v.y + .2, v.z + side);
            was = p.getHealth();
        }

        /** Everybody who is after this player right now. */
        List<Mob> foes() {
            return level.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(28, 14, 28), m -> m.isAlive() && m.getTarget() == p);
        }

        void tick(long now) {
            if (over) return;
            age++;
            if (now % 10 == 0) level.getChunkSource().move(p);
            float is = p.getHealth();
            lost += Math.max(0, was - is);
            was = is;
            List<Mob> foes = foes();
            most = Math.max(most, foes.size());
            if (foes.size() >= 2) two++;
            for (Mob m : foes) met.putIfAbsent(m.getUUID(), (m instanceof WkMob w ? w.contentId() + (w.elite == null ? "" : "*") : "minecraft:" + m.getType().toShortString()).replaceFirst("firstmark:", "") + "@" + at * 100 / way.size());
            shapes.values().removeIf(s -> now > s.end());
            for (Bout.Seen s : shapes.values()) if (now - s.first() >= REACT && seen.add(s.first()) && level.random.nextDouble() < Human.Skill.AVERAGE.dodge) burnt.add(s.first());
            if (fell) {
                over = true;
                return;
            }
            if (at >= way.size() - 1 || p.position().distanceTo(way.getLast()) < 50) {
                over = true;
                end = "there";
                return;
            }
            Type type = ((Weapon) p.getMainHandItem().getItem()).type;
            boolean close = near(type);
            foes.removeIf(m -> given.contains(m) || m.distanceTo(p) > (close ? 9 : 16));
            Mob t = foes.stream().min(Comparator.comparingDouble(m -> m.distanceToSqr(p))).orElse(null);
            if (t != foe) {
                foe = t;
                hopeless = 0;
            }
            if (t != null && ++hopeless > 700) given.add(t);
            boolean danger = step(t, close, now);
            if (chewing > 0) {
                p.zza *= .3f;
                p.xxa *= .3f;
                if (--chewing == 0) item(LUNCH[meals++]).finishUsingItem(level, p);
            } else if (!danger && meals < LUNCH.length && !p.isUsingItem() && p.canEat(false) && (p.getFoodData().getFoodLevel() < 18 || p.getHealth() < p.getMaxHealth() * .45f)) chewing = 32;
            else if (t != null) {
                double gap = t.distanceTo(p) - t.getBbWidth() / 2 - .3;
                if (p.isUsingItem() || gap < (close ? 3 : 15) && p.hasLineOfSight(t)) {
                    long then = next;
                    // A third of the blows go wrong: the hand is late, not the weapon.
                    if (type != Type.BOW && now >= next && level.random.nextDouble() > Human.Skill.AVERAGE.hit) next = now + ((Weapon) p.getMainHandItem().getItem()).pace(p);
                    else {
                        if (type == Type.BOW && p.isUsingItem() && p.getTicksUsingItem() >= 19 && level.random.nextDouble() > Human.Skill.AVERAGE.hit) p.setYRot(p.getYRot() + 14);
                        next = press(p, now, then);
                    }
                }
            } else if (p.isUsingItem()) p.stopUsingItem();
            p.doTick();
        }

        /** Out of what it has understood, at the foe, or on along the road. True while it stands in a danger it can see. */
        private boolean step(Mob t, boolean close, long now) {
            Vec3 me = p.position(), go;
            boolean in = false;
            List<Bout.Seen> known = shapes.values().stream().filter(s -> burnt.contains(s.first())).toList();
            for (Bout.Seen s : shapes.values()) in |= now - s.first() >= REACT && Bout.inside(level, s, me, .5);
            while (at < way.size() - 1 && way.get(at).subtract(me).horizontalDistance() < 3) {
                at++;
                stuck = 0;
            }
            // Whoever was pushed or led away goes on from where the road is nearest.
            for (int i = at; i < Math.min(way.size(), at + 6); i++) if (way.get(i).distanceTo(me) < way.get(at).distanceTo(me)) at = i;
            Vec3 on = way.get(at), dir = way.get(Math.min(way.size() - 1, at + 1)).subtract(way.get(Math.max(0, at - 1))).multiply(1, 0, 1).normalize();
            on = on.add(-dir.z * side, 0, dir.x * side);
            if (t == null && known.isEmpty()) {
                go = on.subtract(me).multiply(1, 0, 1);
                look(p, on.add(0, 1.6, 0));
                if (mate != null && !mate.over && at > mate.at + 1) go = Vec3.ZERO;
                else if (++stuck > 300) {
                    // Counted in the report: the road or this walker is at fault, not a creature.
                    end += "stuck@" + at + " ";
                    p.teleportTo(on.x, on.y + .5, on.z);
                    stuck = 0;
                }
            } else {
                Vec3 best = me;
                double least = 1e9, want = close ? 1.6 : 7;
                for (double r : new double[]{0, 1.5, 3, 5}) for (int i = 0; i < (r == 0 ? 1 : 12); i++) {
                    Vec3 q = me.add(Math.cos(i * Math.PI / 6) * r, 0, Math.sin(i * Math.PI / 6) * r);
                    double score = r * .15;
                    if (t != null) {
                        double gap = Math.hypot(q.x - t.getX(), q.z - t.getZ()) - t.getBbWidth() / 2 - .3;
                        score += close ? Math.max(0, gap - want) + (gap < .3 ? 3 : 0) : Math.max(0, want - gap) * .6 + Math.max(0, gap - 13);
                    }
                    for (Bout.Seen s : known) if (Bout.inside(level, s, q, .7)) score += 60;
                    score += Math.max(0, q.subtract(on).horizontalDistance() - 12);
                    if (score < least) {
                        least = score;
                        best = q;
                    }
                }
                go = best.subtract(me).multiply(1, 0, 1);
                if (go.length() < .4) go = Vec3.ZERO;
                if (t != null) look(p, t.getBoundingBox().getCenter());
            }
            boolean walk = go.lengthSqr() > .01;
            go = walk ? go.normalize() : Vec3.ZERO;
            float sin = Mth.sin(p.getYRot() * Mth.DEG_TO_RAD), cos = Mth.cos(p.getYRot() * Mth.DEG_TO_RAD);
            p.zza = (float) (-go.x * sin + go.z * cos);
            p.xxa = (float) (go.x * cos + go.z * sin);
            boolean wave = false;
            for (Bout.Seen s : known) if (s.shape().kind() == Danger.WAVE) {
                double ahead = me.subtract(s.shape().at().getFirst()).horizontalDistance() - (now - s.first()) * s.shape().b();
                wave |= ahead > 0 && ahead < s.shape().b() * 4;
            }
            p.setJumping(wave || walk && p.horizontalCollision || p.isInWater());
            return in;
        }

        void report(String when) {
            boolean there = end.endsWith("there");
            System.out.printf(Locale.ROOT, "WALK\t%s\t%d\t%s\t%s\t%d%%\t%.0f s\tmost %d\ttwo or more %.0f s\tlost %.0f\tmeals %d\t%s\t%s%n", when, group, role, there ? "ARRIVED" : "DEAD", at * 100 / way.size(), age / 20., most, two / 20., lost, meals, end, String.join(" ", met.values()));
        }
    }

    /** How bright the road is by lamps alone, outside the city, the marker and the Turnaround. */
    private static void light(ServerLevel level, List<Vec3> way) {
        int n = 0, dark = 0, sum = 0, run = 0, longest = 0;
        for (int i = 1; i < way.size(); i++) {
            Vec3 a = way.get(i - 1), b = way.get(i);
            if (a.distanceTo(b) > 20) continue;
            for (double d = 0; d < a.distanceTo(b); d++) {
                // The road may run below a hill or over water: its own height counts, not the highest ground.
                BlockPos at = BlockPos.containing(a.lerp(b, d / a.distanceTo(b))).above(4);
                for (int k = 0; k < 9 && level.getBlockState(at.below()).getCollisionShape(level, at.below()).isEmpty(); k++) at = at.below();
                if (WorldSystem.siteAt(level, at, 3) != null) continue;
                int l = level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, at);
                n++;
                sum += l;
                if (l < 5) dark++;
                if (l < 5) {
                    Vec3 on = b.subtract(a).normalize(), left = new Vec3(-on.z, 0, on.x);
                    StringBuilder why = new StringBuilder();
                    for (int side : new int[]{4, -4, 5, -5}) {
                        BlockPos q = level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(Vec3.atCenterOf(at).add(left.scale(side))));
                        why.append(' ').append(q.getY() - at.getY()).append(' ').append(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(level.getBlockState(q.below()).getBlock()).getPath()).append('/').append(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(level.getBlockState(q).getBlock()).getPath());
                    }
                    System.out.println("DARK\t" + at.toShortString() + "\t" + l + "\t" + why);
                }
                longest = Math.max(longest, run = l < 5 ? run + 1 : 0);
            }
        }
        System.out.printf(Locale.ROOT, "LIGHT\t%d blocks of road\tmean %.1f\t%d darker than 5\tlongest dark stretch %d\t%s%n", n, sum / (double) Math.max(1, n), dark, longest, dev.worldkeepers.core.Facts.get(level.getServer(), "firstmark:road_lamps"));
    }

    private static boolean monster(Entity e) {
        return e instanceof WkMob m ? m.natural : e instanceof Enemy;
    }

    public static void walk(GameTestHelper t) {
        String[] job = Human.env("WK_WALK").split(":");
        if (System.getenv("WK_LAND") == null || job.length < 2) {
            t.succeed();
            return;
        }
        boolean night = job[0].equals("night");
        int groups = Integer.parseInt(job[1]), size = job.length > 2 ? Integer.parseInt(job[2]) : 1, apart = 190;
        ServerLevel level = t.getLevel();
        MinecraftServer server = level.getServer();
        server.getPlayerList().setViewDistance(6);
        server.getPlayerList().setSimulationDistance(6);
        server.setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
        Difficulty.set(server, Difficulty.FAIR);
        server.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, server);
        level.setDayTime(night ? 15000 : 3000);
        // As if every lamp had been put up and taken away again.
        if (!Human.env("WK_DARK").isEmpty()) dev.worldkeepers.core.Facts.set(server, "firstmark:road_lamps", "z".repeat(60));
        List<Vec3> way = new ArrayList<>();
        List<Walker> all = new ArrayList<>();
        List<long[]> land = new ArrayList<>();
        long until = System.nanoTime() + 1300_000_000_000L;
        long[] clock = new long[3];
        Danger.watch = (l, s) -> {
            for (Walker w : all) if (!w.over && s.at().getFirst().distanceTo(w.p.position()) < 40) {
                if (s.total() == 0 && s.a() == 0) w.shapes.remove(s.id());
                else {
                    Bout.Seen old = w.shapes.get(s.id());
                    long now = l.getGameTime();
                    w.shapes.put(s.id(), new Bout.Seen(s, old == null ? now : old.first(), now));
                }
            }
        };
        ServerLivingEntityEvents.ALLOW_DEATH.register((e, source, amount) -> {
            for (Walker w : all) if (w.p == e) {
                Entity by = source.getEntity();
                w.fell = true;
                w.end += "by " + (by instanceof WkMob m ? m.contentId() : by == null ? source.getMsgId() : by.getType().toShortString()) + " with " + w.foes().size() + " around, " + w.meals + " meals eaten";
                e.setHealth(1);
                return false;
            }
            return true;
        });
        ServerTickEvents.END_SERVER_TICK.register(s -> {
            long now = level.getGameTime();
            if (way.isEmpty()) {
                if (WorldSystem.roads(server, "firstmark").isEmpty()) return;
                way.addAll(RoadLamps.way(server));
                Set<Long> chunks = new LinkedHashSet<>();
                for (Vec3 v : way) for (int i = -4; i <= 4; i++) for (int k = -4; k <= 4; k++) chunks.add(net.minecraft.world.level.ChunkPos.asLong((Mth.floor(v.x) >> 4) + i, (Mth.floor(v.z) >> 4) + k));
                chunks.forEach(c -> level.setChunkForced(net.minecraft.world.level.ChunkPos.getX(c), net.minecraft.world.level.ChunkPos.getZ(c), true));
                clock[0] = System.nanoTime();
                System.out.println("LAND " + chunks.size() + " chunks asked for");
            }
            if (clock[1] == 0) {
                if (now % 20 != 0 || !way.stream().allMatch(v -> level.isPositionEntityTicking(BlockPos.containing(v)))) return;
                clock[1] = now;
                System.out.printf("LAND ready after %d s%n", (System.nanoTime() - clock[0]) / 1_000_000_000);
                server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(true, server);
            }
            Walker last = all.isEmpty() ? null : all.getLast();
            if (all.size() < groups * size && (last == null || last.over || last.p.position().distanceTo(way.getFirst()) > apart)) {
                int g = all.size() / size;
                List<Walker> party = new ArrayList<>();
                for (int i = 0; i < size; i++) {
                    String role = Human.env("WK_ROLE").isEmpty() ? ROLES[(g + i * 2) % 6] : Human.env("WK_ROLE");
                    party.add(new Walker(level, way, g * size + i, g, role, size == 1 ? 0 : i * 2.4 - 1.2));
                }
                if (size == 2) {
                    party.get(0).mate = party.get(1);
                    party.get(1).mate = party.get(0);
                }
                all.addAll(party);
            }
            for (Walker w : all) if (!w.over) {
                w.tick(now);
                if (!w.over) continue;
                w.report(job[0] + (size > 1 ? size : ""));
                server.getPlayerList().remove(w.p);
            }
            // What the last one left behind would wait for the next one.
            if (now % 40 == 0) for (Entity e : level.getAllEntities()) if (monster(e) && level.players().stream().noneMatch(p -> p.distanceToSqr(e) < 84 * 84)) land.add(new long[]{e.getId()});
            land.forEach(a -> {
                Entity e = level.getEntity((int) a[0]);
                if (e != null) e.discard();
            });
            land.clear();
        });
        t.startSequence().thenWaitUntil(() -> t.assertTrue(System.nanoTime() > until || all.size() == groups * size && all.stream().allMatch(w -> w.over), "still walking")).thenExecute(() -> {
            long there = all.stream().filter(w -> w.end.endsWith("there")).count(), over = all.stream().filter(w -> w.over).count();
            System.out.printf(Locale.ROOT, "WALKED\t%s\t%d of %d arrived\tmost at once %d\tmean of the most %.1f\t%.0f s%n", String.join(":", job), there, over, all.stream().mapToInt(w -> w.most).max().orElse(0),
                all.stream().mapToInt(w -> w.most).average().orElse(0), all.stream().mapToInt(w -> w.age).average().orElse(0) / 20);
            light(level, way);
            t.assertTrue(there * 10 >= over * 9, there + " of " + over + " arrived");
        }).thenSucceed();
    }
}
