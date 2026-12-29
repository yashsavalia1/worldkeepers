package dev.worldkeepers.test;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.mob.Difficulty;
import dev.worldkeepers.mob.Dummy;
import dev.worldkeepers.mob.Meat;
import dev.worldkeepers.mob.MobDef;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.Spawner;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.*;
import java.util.concurrent.locks.LockSupport;

/** What comes by itself around a player who stands near the town and one who walks through every zone. Needs real land: run nature1=Nature="WK_LAND=1 WK_PLAY=firstmark", with WK_DAY=1 a whole day and night and half a minute on Peaceful. */
public final class NatureTests implements FabricGameTest {
    private static final Set<String> COMMON = Set.of("minecraft:spider", "minecraft:zombie", "minecraft:skeleton", "minecraft:creeper"), NIGHT = Set.of("firstmark:scarecrow", "firstmark:candlesnipe");

    private static double ground(ServerLevel level, int x, int z, int near) {
        if (!level.hasChunk(x >> 4, z >> 4)) return near;
        int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        if (level.dimensionType().hasSkyLight()) return top > level.getMinBuildHeight() + 1 ? top : near;
        for (int i = 0; i < 80; i++) {
            BlockPos q = new BlockPos(x, near + (i % 2 == 0 ? i / 2 : -(i + 1) / 2), z);
            if (level.getBlockState(q).getCollisionShape(level, q).isEmpty() && !level.getBlockState(q.below()).getCollisionShape(level, q.below()).isEmpty()) return q.getY();
        }
        return near;
    }

    /** What the owner's list says: who gives which meat, raw and cooked, and what it gave before. */
    private record Food(String who, String raw, String cooked, String... rest) {}

    private static final List<Food> FOOD = List.of(new Food("museum:dodo", "museum:raw_dodo", "museum:roast_dodo"), new Food("workshop:doughling", "workshop:live_dough", "workshop:warm_bun"),
        new Food("buried_sun:soot_hen", "buried_sun:raw_soot_hen", "buried_sun:smoked_soot_hen", "minecraft:feather", "minecraft:coal"), new Food("last_migration:hurrybeast", "last_migration:raw_hurrybeast", "last_migration:hurrybeast_steak", "minecraft:leather"),
        new Food("sleeping_kingdom:eider", "sleeping_kingdom:raw_eider", "sleeping_kingdom:roast_eider", "sleeping_kingdom:eider_down"), new Food("bone_orchard:gourd_snail", "bone_orchard:raw_snail", "bone_orchard:baked_snail"),
        new Food("borrowed_moon:dust_ray", "borrowed_moon:raw_ray", "borrowed_moon:grilled_ray"), new Food("seventh_expedition:swatch_sheep", "seventh_expedition:patchwork_chop", "seventh_expedition:grilled_patchwork_chop", "seventh_expedition:swatch_wool"),
        new Food("false_heaven:still_lamb", "false_heaven:raw_still_lamb", "false_heaven:roast_still_lamb", "false_heaven:stillwool"), new Food("empty_throne:queue_goose", "empty_throne:raw_goose", "empty_throne:roast_goose", "minecraft:feather"));

    /** Every one of the ten: 2 to 3 pieces raw, as many cooked when it burned, up to 6 with Looting III, and all it dropped before. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "meat", timeoutTicks = 400)
    public void meat(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        ServerPlayer p = Dummy.join(level, "butcher");
        Difficulty was = Difficulty.of(p.server);
        Difficulty.set(p.server, Difficulty.FAIR);
        BlockPos at = t.absolutePos(new BlockPos(2, 2, 2));
        List<String> wrong = new ArrayList<>();
        for (Food f : FOOD) {
            MobDef d = MobDef.of(f.who);
            if (!Meat.has(d) || !d.attacks.isEmpty()) wrong.add(f.who + " is no peaceful animal one can eat");
            for (int way = 0; way < 3; way++) {
                ItemStack hand = new ItemStack(Items.IRON_SWORD);
                if (way == 2) hand.enchant(level.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.LOOTING), 3);
                p.setItemInHand(InteractionHand.MAIN_HAND, hand);
                String meat = way == 1 ? f.cooked : f.raw, other = way == 1 ? f.raw : f.cooked;
                Map<String, Integer> all = new TreeMap<>();
                int low = 99, high = 0;
                double sum = 0;
                for (int i = 0; i < 60; i++) {
                    WkMob m = MobSystem.spawn(level, f.who, at);
                    if (way == 1) m.setRemainingFireTicks(100);
                    m.hurt(way == 0 && i % 2 == 0 ? m.damageSources().generic() : m.damageSources().playerAttack(p), 1e7f);
                    if (m.isAlive()) wrong.add(f.who + " does not die");
                    int n = 0;
                    for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, m.getBoundingBox().inflate(3))) {
                        String id = e.getItem().getItem().toString();
                        if (id.equals(meat)) n += e.getItem().getCount();
                        if (id.equals(other) || id.matches("minecraft:(cooked_)?(beef|porkchop|chicken|mutton|rabbit)")) wrong.add(f.who + " drops " + e.getItem() + (way == 1 ? " though it burns" : ""));
                        all.merge(id, e.getItem().getCount(), Integer::sum);
                        e.discard();
                    }
                    m.discard();
                    low = Math.min(low, n);
                    high = Math.max(high, n);
                    sum += n;
                }
                Worldkeepers.LOG.info("MEAT {} {}: {} to {}, {} on average, all {}", f.who, List.of("raw", "burning", "Looting III").get(way), low, high, Math.round(sum / 6) / 10., all);
                if (low != 2 || (way < 2 ? high != 3 : high < 5 || high > 6)) wrong.add(f.who + " way " + way + ": " + low + " to " + high);
                for (String old : f.rest) if (!all.containsKey(old)) wrong.add(f.who + " lost its " + old);
            }
        }
        Difficulty.set(p.server, was);
        WkMob snail = MobSystem.spawn(level, "bone_orchard:gourd_snail", at);
        snail.hurt(snail.damageSources().playerAttack(p), .02f);
        if (snail.state() != WkMob.State.HIDE) wrong.add("a snail that was hit is not in its shell, but " + snail.state());
        t.runAfterDelay(80, () -> {
            if (snail.state() != WkMob.State.NORMAL) wrong.add("the snail stays in its shell");
            snail.discard();
            p.server.getPlayerList().remove(p);
            t.assertTrue(wrong.isEmpty(), wrong.size() + " wrong: " + wrong.stream().limit(8).toList());
            t.succeed();
        });
    }

    /** In every one of the ten worlds the empty land near the town fills up to the most and never beyond, on free ground only. Whoever was killed comes back after a while, whoever is chased is not lost and goes over no edge. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "herds", timeoutTicks = 10_000_000)
    public void herds(GameTestHelper t) {
        Herds h = new Herds(t.getLevel().getServer());
        ServerEntityEvents.ENTITY_LOAD.register(h::born);
        ServerLivingEntityEvents.AFTER_DEATH.register(h::died);
        ServerTickEvents.END_SERVER_TICK.register(x -> h.tick());  // onEachTick makes a list entry for every tick up to the timeout
        t.startSequence().thenWaitUntil(() -> t.assertTrue(h.p == null && h.left.isEmpty(), "still in " + h.ns)).thenExecute(() -> t.assertTrue(h.wrong.isEmpty(), h.wrong.size() + " wrong: " + h.wrong.stream().limit(8).toList())).thenSucceed();
    }

    private static final class Herds {
        final MinecraftServer server;
        /** WK_HERDS=workshop,workshop visits only these, each time on another side of the town. */
        final Deque<String> left = new ArrayDeque<>(System.getenv("WK_HERDS") != null ? List.of(System.getenv("WK_HERDS").split(",")) : FOOD.stream().map(f -> f.who.substring(0, f.who.indexOf(':'))).toList());
        final int visits = left.size();
        final Set<String> wrong = new LinkedHashSet<>();
        final Map<UUID, net.minecraft.world.phys.Vec3> born = new HashMap<>();
        final Set<UUID> over = new HashSet<>();
        String ns = "";
        ServerLevel level;
        ServerPlayer p;
        BlockPos stand;
        int time, full, killed, back, most, foes, held;

        Herds(MinecraftServer server) {
            this.server = server;
        }

        void enter() {
            ns = left.poll();
            level = Worldkeepers.level(server, ns) != null ? Worldkeepers.level(server, ns) : EmptyThroneTests.open(server, ns);
            level.noSave = true;
            server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(true, server);
            for (ServerLevel l : server.getAllLevels()) {
                l.getChunkSource().setViewDistance(l == level ? 9 : 2);
                l.getChunkSource().setSimulationDistance(l == level ? 7 : 2);
            }
            BoundingBox town = WorldSystem.sites(server, ns).stream().filter(s -> Content.flag(s.json(), "safe", false)).findFirst().orElseThrow().box();
            stand = null;
            int turn = System.getenv("WK_HERDS") == null ? 0 : (visits - left.size() - 1) * 3;
            for (int r = Math.max(town.getXSpan(), town.getZSpan()) / 2 + 40; stand == null; r += 16) for (int k = turn; k < turn + 16 && stand == null; k++) {
                int x = town.getCenter().getX() + (int) (Math.cos(k * Math.PI / 8) * r), z = town.getCenter().getZ() + (int) (Math.sin(k * Math.PI / 8) * r);
                BlockPos q = new BlockPos(x, level.getChunkSource().getGenerator().getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, level.getChunkSource().randomState()), z);
                var zone = WorldSystem.zone(level, q);
                if (q.getY() > level.getMinBuildHeight() + 1 && zone != null && Content.objects(zone, "spawns").stream().anyMatch(s -> Meat.has(MobDef.of(Content.str(s, "mob", ""))))) stand = q;
            }
            born.clear();
            p = Dummy.join(level, "herder");
            p.teleportTo(level, stand.getX() + .5, stand.getY(), stand.getZ() + .5, 0, 0);
            time = most = foes = held = 0;
            full = killed = back = -1;
            Worldkeepers.LOG.info("HERDS {} town {} player at {}, {} blocks from its middle", ns, town, stand.toShortString(), (int) Math.sqrt(stand.distSqr(town.getCenter().atY(stand.getY()))));
        }

        /** Where it really begins: herds come while the land around still loads, and soon walk. */
        void born(Entity e, ServerLevel l) {
            if (p == null || l != level || !(e instanceof WkMob m) || m.tickCount > 0 || m.requiresCustomPersistence() || !Meat.has(MobDef.of(m.contentId())) || born.putIfAbsent(m.getUUID(), m.position()) != null) return;
            BlockPos at = m.blockPosition();
            if (Spawner.safe(level, at) || WorldSystem.ours(level, at.below())) wrong.add(m.contentId() + " appeared in a place of people at " + at.toShortString());
            if (m.distanceTo(p) < 16) wrong.add(m.contentId() + " appeared beside the player");
        }

        /** Nobody but the player kills one of them, and none falls off its island. */
        void died(LivingEntity e, DamageSource source) {
            if (p == null || e.level() != level || source.getEntity() == p || !born.containsKey(e.getUUID())) return;
            String how = EntityType.getKey(e.getType()) + " died of " + source.getMsgId() + " by " + source.getEntity() + " at " + e.blockPosition().toShortString() + " after " + e.tickCount + " ticks, came at " + BlockPos.containing(born.get(e.getUUID())).toShortString();
            Worldkeepers.LOG.info("HERDS {} LOST {}", ns, how);
            wrong.add(how);
        }

        void tick() {
            if (p == null) {
                if (!left.isEmpty()) enter();
                return;
            }
            p.setPos(stand.getX() + .5, ground(level, stand.getX(), stand.getZ(), stand.getY()), stand.getZ() + .5);
            p.setHealth(p.getMaxHealth());
            p.getFoodData().setFoodLevel(20);
            level.getChunkSource().move(p);
            for (int x = -6; x <= 6; x++) for (int z = -6; z <= 6; z++) if (!level.hasChunk(p.chunkPosition().x + x, p.chunkPosition().z + z)) {
                held++;
                LockSupport.parkNanos(3_000_000);
                return;
            }
            time++;
            List<WkMob> here = level.getEntitiesOfClass(WkMob.class, new net.minecraft.world.phys.AABB(stand).inflate(80, 400, 80), m -> m.isAlive() && Meat.has(MobDef.of(m.contentId())) && m.position().subtract(p.position()).horizontalDistance() <= 80);
            most = Math.max(most, here.size());
            // The geese at the palace pond are placed by the building.
            int placed = (int) here.stream().filter(WkMob::requiresCustomPersistence).count();
            if (here.size() > Math.max(Spawner.MEAT, placed)) wrong.add(here.size() + " in " + ns);
            for (WkMob m : here) if (m.fallDistance > 5 && over.add(m.getUUID())) wrong.add(m.contentId() + " went over an edge at " + m.blockPosition().toShortString() + ", came at " + BlockPos.containing(born.getOrDefault(m.getUUID(), m.position())).toShortString());
            if (time % 100 == 0) foes = Math.max(foes, level.getEntitiesOfClass(WkMob.class, p.getBoundingBox().inflate(100), m -> m.getType().getCategory() == MobCategory.MONSTER && !m.requiresCustomPersistence()).size());
            if (full < 0) {
                if (here.size() >= Spawner.MEAT - 1) full = time;
                else if (time > 4000) {
                    // Some sides of the Workshop are too steep for more than the one or two groups the owner asked for.
                    if (ns.equals("workshop") && here.size() >= 4) full = time;
                    else {
                        wrong.add("only " + here.size() + " in " + ns + " after " + time + " ticks");
                        leave();
                    }
                }
                return;
            }
            int since = time - full;
            boolean chase = ns.equals("workshop") || ns.equals("borrowed_moon"), kill = ns.equals("museum") || ns.equals("borrowed_moon");
            if (since < 1200) {
                if (chase && since % 40 == 0) here.forEach(m -> {
                    m.invulnerableTime = 0;
                    m.setHealth(m.getMaxHealth());
                    // Magic pushes nobody: who goes over an edge now went by itself.
                    if (!m.hurt(m.damageSources().source(net.minecraft.world.damagesource.DamageTypes.MAGIC, p), .02f)) wrong.add(m.contentId() + " cannot be hurt");
                    if (m.getTarget() != null) wrong.add(m.contentId() + " attacks");
                });
                return;
            }
            if (chase && since == 2400) {
                // Somebody who still walks home is no fault, somebody who is gone is one.
                double far = 0, deep = 0;
                for (var e : born.entrySet()) {
                    if (!(level.getEntity(e.getKey()) instanceof WkMob m) || !m.isAlive()) {
                        wrong.add("one of " + ns + " is lost");
                        continue;
                    }
                    far = Math.max(far, m.position().subtract(e.getValue()).horizontalDistance());
                    deep = Math.max(deep, Math.abs(m.getY() - e.getValue().y));
                    if (m.position().subtract(e.getValue()).horizontalDistance() > 20) Worldkeepers.LOG.info("HERDS {} FAR {} came at {}, is at {}, path {}", ns, m.contentId(), BlockPos.containing(e.getValue()).toShortString(), m.blockPosition().toShortString(), m.getNavigation().getPath());
                }
                Worldkeepers.LOG.info("HERDS {} a minute after a minute of running: {} animals, at most {} blocks from where they came, {} higher or lower", ns, born.size(), Math.round(far), Math.round(deep));
            }
            if (since < (chase ? 2401 : 1200)) return;
            if (!kill) {
                leave();
                return;
            }
            if (killed < 0) {
                here.forEach(m -> m.hurt(m.damageSources().playerAttack(p), 1e7f));
                killed = time;
            } else if (time - killed < Spawner.REST - 40) {
                if (here.size() > 1) wrong.add(here.size() + " in " + ns + " only " + (time - killed) + " ticks after all were killed");
            } else if (here.size() >= Spawner.MEAT - 1) {
                back = time - killed;
                leave();
            } else if (time - killed > Spawner.REST + 4000) {
                wrong.add("only " + here.size() + " came back in " + ns);
                leave();
            }
        }

        void leave() {
            Worldkeepers.LOG.info("HERDS {} full after {} ticks, {} came by themselves, most at once {}, back after {} ticks, {} that attack were near, waited {} ticks for land", ns, full, born.size(), most, back, foes, held);
            server.getPlayerList().remove(p);
            p = null;
        }
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "nature", timeoutTicks = 10_000_000)
    public void aDayAndANight(GameTestHelper t) {
        String ns = Objects.requireNonNullElse(System.getenv("WK_PLAY"), "firstmark");
        if (System.getenv("WK_LAND") == null) {
            t.succeed();
            return;
        }
        Walk w = new Walk(t.getLevel().getServer(), ns);
        ServerTickEvents.START_SERVER_TICK.register(s -> w.from = System.nanoTime());
        ServerTickEvents.END_SERVER_TICK.register(s -> w.tick());
        ServerEntityEvents.ENTITY_LOAD.register(w::born);
        t.startSequence().thenWaitUntil(() -> t.assertTrue(w.time >= w.end, "still walking")).thenExecute(() -> {
            w.report();
            t.assertTrue(w.wrong.isEmpty(), w.wrong.size() + " wrong: " + w.wrong.stream().limit(8).toList());
        }).thenSucceed();
    }

    private static final class Walk {
        final MinecraftServer server;
        final ServerLevel level;
        final String ns;
        final BoundingBox town;
        final ServerPlayer[] two = new ServerPlayer[2];
        final double radius;
        final Set<String> wrong = new LinkedHashSet<>();
        /** day or night, then what, then how many in all samples. */
        final Map<String, Map<String, Integer>> near = new TreeMap<>(), wide = new TreeMap<>();
        final Map<String, Integer> samples = new TreeMap<>(), most = new TreeMap<>(), killed = new TreeMap<>(), drops = new TreeMap<>(), town_ = new TreeMap<>(), below = new TreeMap<>(), born = new TreeMap<>();
        final Map<String, List<Double>> cost = new TreeMap<>();
        final boolean whole = System.getenv("WK_DAY") != null, fixed, home;
        /** A place in every zone where something of ours lives, and who that is. */
        final Map<String, BlockPos> stops = new LinkedHashMap<>();
        final Map<String, Set<String>> lives = new LinkedHashMap<>();
        final Map<String, Map<String, Integer>> table = new TreeMap<>(), looks = new TreeMap<>();
        final int half, end;
        final BlockPos stand;
        double angle;
        int time = -400, held;
        long from;

        Walk(MinecraftServer server, String ns) {
            this.server = server;
            this.ns = ns;
            level = Worldkeepers.level(server, ns) != null ? Worldkeepers.level(server, ns) : EmptyThroneTests.open(server, ns);
            server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(true, server);
            server.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, server);
            for (ServerLevel l : server.getAllLevels()) {
                l.noSave = true;
                l.getChunkSource().setViewDistance(l == level ? 10 : 2);
                l.getChunkSource().setSimulationDistance(l == level ? 8 : 2);
            }
            town = WorldSystem.sites(server, ns).stream().filter(s -> Content.flag(s.json(), "safe", false)).findFirst().orElseThrow().box();
            radius = Math.max(town.getXSpan(), town.getZSpan()) / 2. + 110;
            for (int i = 0; i < 2; i++) {
                two[i] = Dummy.join(level, i == 0 ? "stander" : "walker");
                two[i].teleportTo(level, 0, 100, 0, 0, 0);
            }
            fixed = level.dimensionType().hasFixedTime();
            home = ns.equals("firstmark");
            stand = at(town.getCenter().getX() + (int) radius, town.getCenter().getZ());
            for (var z : Content.objects(Content.world(ns), "zones")) {
                Set<String> who = new TreeSet<>();
                Content.objects(z, "spawns").forEach(s -> who.add(Content.str(s, "mob", "")));
                if (!who.isEmpty()) lives.put(Content.str(z, "id", ""), who);
            }
            find();
            lives.keySet().stream().filter(z -> !stops.containsKey(z)).forEach(z -> say("no place found in the zone " + z));
            half = whole ? 12000 : stops.size() * 1100;
            end = whole ? 24600 : fixed ? half : 2 * half;
        }

        BlockPos at(int x, int z) {
            return new BlockPos(x, level.getChunkSource().getGenerator().getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, level.getChunkSource().randomState()), z);
        }

        String zone(BlockPos p) {
            var z = WorldSystem.zone(level, p);
            return z == null ? "" : Content.str(z, "id", "");
        }

        void find() {
            int far = WorldSystem.mirror(ns);
            for (int side = 0; side <= (far > 0 ? 1 : 0); side++) for (int r = 60; r < 3000 && stops.size() < lives.size(); r += 40) for (int k = 0, n = r / 10; k < n; k++) {
                BlockPos q = at(town.getCenter().getX() + side * far + (int) (Math.cos(k * 2 * Math.PI / n) * r), town.getCenter().getZ() + (int) (Math.sin(k * 2 * Math.PI / n) * r));
                String z = zone(q);
                if (!lives.containsKey(z) || stops.containsKey(z) || q.getY() <= level.getMinBuildHeight() + 1) continue;
                if (java.util.stream.Stream.of(q, at(q.getX() + 35, q.getZ()), at(q.getX() - 35, q.getZ()), at(q.getX(), q.getZ() + 35), at(q.getX(), q.getZ() - 35)).allMatch(o -> zone(o).equals(z) && !Spawner.safe(level, o))) stops.put(z, q);
            }
        }

        /** Which zone the walker is in, and since when. Null at dusk and dawn. */
        Map.Entry<String, Integer> visit() {
            int from = whole ? fixed || time < 12000 ? 0 : 13500 : time < half ? 0 : half, length = (whole ? fixed ? 24000 : time < 12000 ? 12000 : 9500 : half) / stops.size(), t = Math.max(0, time) - from;
            return t < 0 || t / length >= stops.size() ? null : Map.entry(List.copyOf(stops.keySet()).get(t / length), t % length);
        }

        BlockPos last;

        double ground(int x, int z, int near) {
            return NatureTests.ground(level, x, z, near);
        }

        void put(int i) {
            var v = visit();
            if (v != null) last = stops.get(v.getKey());
            BlockPos c = i == 0 || last == null ? stand : last.offset((int) (Math.cos(angle) * 30), 0, (int) (Math.sin(angle) * 30));
            two[i].setPos(c.getX() + .5, ground(c.getX(), c.getZ(), c.getY()), c.getZ() + .5);
            two[i].setHealth(two[i].getMaxHealth());
            two[i].getFoodData().setFoodLevel(20);
            level.getChunkSource().move(two[i]);
        }

        boolean ready(ServerPlayer p) {
            for (int x = -7; x <= 7; x++) for (int z = -7; z <= 7; z++) if (!level.hasChunk(p.chunkPosition().x + x, p.chunkPosition().z + z)) return false;
            return level.isPositionEntityTicking(p.blockPosition());
        }

        static boolean foe(Entity e) {
            return e instanceof WkMob m ? e.getType().getCategory() == MobCategory.MONSTER && !m.requiresCustomPersistence() : e instanceof Enemy;
        }

        String part() {
            if (!whole) return time < half ? "day" : "night";
            return time > 24000 ? "peaceful" : time < 12000 || fixed ? "day" : time < 13500 || time >= 23000 ? "dusk and dawn" : "night";
        }

        void born(Entity e, ServerLevel l) {
            if (l != level || time < 0 || e.tickCount > 0) return;
            if (e instanceof ItemEntity i) drops.merge(EntityType.getKey(e.getType()).getPath().equals("item") ? i.getItem().getItem().toString() : "", i.getItem().getCount(), Integer::sum);
            if (!(e instanceof Mob) || !foe(e) && e.getType().getCategory() == MobCategory.MISC) return;
            String id = EntityType.getKey(e.getType()).toString();
            born.merge(part() + " " + id, 1, Integer::sum);
            if (!home && id.startsWith("minecraft:") && e.getType() != EntityType.BEE && !e.getType().getCategory().getName().contains("water")) wrong.add(id + " appeared in " + ns);
            if (!foe(e)) return;
            if (town.isInside(e.blockPosition())) wrong.add(id + " appeared in the town");
            if (Spawner.safe(level, e.blockPosition())) wrong.add(id + " appeared in a safe place at " + e.blockPosition().toShortString());
            if (part().equals("day") && NIGHT.contains(id)) wrong.add(id + " appeared by day");
            if (COMMON.contains(id) && level.getMaxLocalRawBrightness(e.blockPosition()) > 7) wrong.add(id + " appeared in the light, time " + time);
        }

        void tick() {
            if (time >= end || from == 0) return;
            double ms = (System.nanoTime() - from) / 1e6;
            put(0);
            put(1);
            if (!ready(two[0]) || !ready(two[1])) {
                held++;
                LockSupport.parkNanos(3_000_000);
                return;
            }
            time++;
            server.overworld().setDayTime(whole ? Math.max(0, time) : time < half ? 1000 + Math.max(0, time) * 10000L / half : 14000 + (time - half) * 8000L / half);
            angle += .2 / 30;
            if (time < 0) return;
            if (time == 0) for (int r = 60; r <= 240; r += 60) {
                Map<String, Integer> all = new TreeMap<>();
                int from = r - 60, to = r;
                for (Entity e : level.getAllEntities()) {
                    double d = Math.sqrt(e.blockPosition().distSqr(town.getCenter().atY(e.getBlockY())));
                    if (e.getType().getCategory() == MobCategory.CREATURE && d >= from && d < to) all.merge(EntityType.getKey(e.getType()).toString(), 1, Integer::sum);
                }
                say("animals in new land, " + from + " to " + to + " blocks from the middle of the town: " + all);
            }
            cost.computeIfAbsent(part(), k -> new ArrayList<>()).add(ms);
            // Somebody who fights back, one blow in two seconds.
            if (time % 40 == 0) for (ServerPlayer p : two)
                level.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(4), e -> foe(e) && e.isAlive()).stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(p))).ifPresent(e -> {
                    e.invulnerableTime = 0;
                    e.hurt(e.damageSources().playerAttack(p), 100000);
                    if (!e.isAlive()) killed.merge(EntityType.getKey(e.getType()).toString(), 1, Integer::sum);
                });
            if (time % 200 == 0 && time <= 24000) look();
            if (time % 100 == 0) around();
            if (time % 50 == 0 && time < 24000) count();
            if (whole && time == 24000) {
                server.setDifficulty(net.minecraft.world.Difficulty.PEACEFUL, true);
                for (Entity e : List.copyOf(com.google.common.collect.Lists.newArrayList(level.getAllEntities()))) if (e instanceof WkMob && foe(e)) e.discard();
            }
            if (whole && time == end) server.setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
        }

        /** The proof for the count of our own: who is on the land and who in caves within 80 blocks of the walker, by zone. */
        final Map<String, Map<String, Integer>> around = new TreeMap<>();
        final Map<String, Integer> arounds = new TreeMap<>();

        void around() {
            var v = visit();
            if (v == null || v.getValue() < 500) return;
            String key = v.getKey() + ", " + part();
            arounds.merge(key, 1, Integer::sum);
            var all = around.computeIfAbsent(key, k -> new TreeMap<>());
            for (Entity e : level.getAllEntities()) {
                if (!(e instanceof Mob m) || !m.isAlive() || m.requiresCustomPersistence() || !(e instanceof WkMob) && !foe(e) || Math.hypot(e.getX() - two[1].getX(), e.getZ() - two[1].getZ()) > 80) continue;
                boolean open = !level.dimensionType().hasSkyLight() || e.getY() >= level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, e.getBlockX(), e.getBlockZ()) - 1;
                all.merge(e instanceof WkMob ? (open ? "" : "below ") + EntityType.getKey(e.getType()).getPath() : open ? "MINECRAFT'S ON THE LAND" : "MINECRAFT'S IN CAVES", 1, Integer::sum);
            }
        }

        /** Who of ours that came by itself is within 40 blocks of the walker, in the zones where it lives. */
        void count() {
            var v = visit();
            if (v == null || v.getValue() < 500) return;
            Set<String> here = lives.get(v.getKey());
            here.forEach(id -> looks.computeIfAbsent(part(), k -> new TreeMap<>()).merge(id, 1, Integer::sum));
            level.getEntitiesOfClass(WkMob.class, two[1].getBoundingBox().inflate(40), e -> e.isAlive() && !e.requiresCustomPersistence() && e.distanceTo(two[1]) <= 40 && here.contains(EntityType.getKey(e.getType()).toString()))
                .forEach(e -> table.computeIfAbsent(part(), k -> new TreeMap<>()).merge(EntityType.getKey(e.getType()).toString(), 1, Integer::sum));
        }

        void look() {
            String part = part();
            samples.merge(part, 1, Integer::sum);
            Map<String, Integer> now = new TreeMap<>();
            for (Entity e : level.getAllEntities()) {
                if (!(e instanceof Mob m) || !m.isAlive()) continue;
                MobCategory kind = e.getType().getCategory();
                if (e instanceof WkMob w && w.requiresCustomPersistence() || kind == MobCategory.MISC) continue;
                String id = EntityType.getKey(e.getType()).toString();
                boolean open = e.getY() >= level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, e.getBlockX(), e.getBlockZ()) - 1;
                now.merge(kind.getName(), 1, Integer::sum);
                if (!open && foe(e) && !ns.equals("firstmark")) {
                    var spot = dev.worldkeepers.world.Spread.at(level, e.blockPosition());
                    var site = WorldSystem.siteAt(level, e.blockPosition(), 0);
                    below.merge((spot != null ? spot.place() : site != null ? site.id() : "no place") + (e instanceof WkMob ? " ours " : " Minecraft's ") + (level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, e.getBlockX(), e.getBlockZ()) - e.getBlockY()) / 5 * 5 + " under " + level.getBlockState(new BlockPos(e.getBlockX(), level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, e.getBlockX(), e.getBlockZ()) - 1, e.getBlockZ())).getBlock().getDescriptionId(), 1, Integer::sum);
                }
                if (foe(e) && town.isInside(e.blockPosition())) town_.merge(part + " " + id + (m.getTarget() != null ? " hunting" : ""), 1, Integer::sum);
                for (int i = 0; i < 2; i++) {
                    double d = e.position().multiply(1, 0, 1).distanceTo(two[i].position().multiply(1, 0, 1));
                    String who = part + (i == 0 ? ", stands" : ", walks");
                    if (d < 128) wide.computeIfAbsent(who, k -> new TreeMap<>()).merge((open ? "" : "below ") + id, 1, Integer::sum);
                    if (d < 40 && open) near.computeIfAbsent(who, k -> new TreeMap<>()).merge((foe(e) ? "foes " : "peaceful ") + (e instanceof WkMob ? "ours" : "Minecraft's"), 1, Integer::sum);
                }
            }
            now.forEach((k, n) -> most.merge(k, n, Math::max));
            if (time % 3000 == 0) say("at " + time + " in the whole world: " + now);
        }

        void say(String s) {
            Worldkeepers.LOG.info("NATURE {} {}", ns, s);
        }

        void report() {
            var out = new com.google.gson.JsonObject();
            looks.forEach((part, all) -> all.forEach((id, n) -> {
                if (!out.has(id)) out.add(id, new com.google.gson.JsonObject());
                out.getAsJsonObject(id).addProperty(part, Math.round(100. * table.getOrDefault(part, Map.of()).getOrDefault(id, 0) / n) / 100.);
            }));
            say("TABLE " + out);
            say("walked through " + stops);
            around.forEach((k, all) -> {
                StringBuilder s = new StringBuilder();
                all.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).forEach(e -> s.append(String.format(Locale.ROOT, " %s %.1f,", e.getKey(), (double) e.getValue() / arounds.get(k))));
                say("WITHIN 80, " + k + ":" + s);
                if (home && all.getOrDefault("rutback", 0) < 3.5 * arounds.get(k)) wrong.add("too few boars, " + k + ":" + s);
            });
            for (var m : List.of(wide, near)) m.forEach((who, all) -> {
                int n = samples.get(who.substring(0, who.lastIndexOf(',')));
                StringBuilder s = new StringBuilder();
                all.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).forEach(e -> s.append(String.format(Locale.ROOT, " %s %.1f,", e.getKey(), (double) e.getValue() / n)));
                say((m == wide ? "within 128, " : "in the open within 40, ") + who + ":" + s);
            });
            say("most at once " + most + ", waited " + held + " ticks for land");
            say("in the town, all samples: " + town_);
            below.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(14).forEach(e -> say("below: " + e));
            say("appeared: " + born);
            say("beaten: " + killed);
            say("dropped: " + drops);
            cost.forEach((k, all) -> {
                all.sort(null);
                say(String.format(Locale.ROOT, "%s: %.1f ms a tick, 95 of 100 below %.1f, worst %.1f", k, all.stream().mapToDouble(x -> x).average().orElse(0), all.get(all.size() * 95 / 100), all.getLast()));
            });
            // Two players far from each other have the room for two, and ours come on top.
            if (most.getOrDefault("monster", 0) > 230) wrong.add("a pile of monsters: " + most);
            if (born.keySet().stream().noneMatch(k -> k.startsWith("day " + ns))) wrong.add("none of ours by day");
            if (home && born.keySet().stream().noneMatch(k -> k.startsWith("night minecraft:zombie"))) wrong.add("no zombie at night");
            if (home && wide.values().stream().noneMatch(m -> m.keySet().stream().anyMatch(k -> k.matches("minecraft:(sheep|cow|pig|chicken|horse|rabbit)")))) wrong.add("no animals");
            if (whole && born.keySet().stream().noneMatch(k -> k.startsWith("peaceful " + ns))) wrong.add("none of ours on Peaceful");
            if (born.keySet().stream().anyMatch(k -> COMMON.contains(k.substring(k.lastIndexOf(' ') + 1)) && k.startsWith("peaceful "))) wrong.add("Minecraft's monsters on Peaceful");
            boom();
        }

        /** A creeper beside a wall of the town. */
        void boom() {
            BlockPos at = null;
            for (BlockPos q : BlockPos.betweenClosed(town.minX(), town.minY(), town.minZ(), town.maxX(), town.maxY(), town.maxZ()))
                if (level.isLoaded(q) && WorldSystem.ours(level, q) && level.getBlockState(q).isCollisionShapeFullBlock(level, q) && level.getBlockState(q).getBlock().getExplosionResistance() < 7 && q.getY() > town.minY() + 3 && level.getBlockState(q.north()).isAir() && level.getBlockState(q.above()).isCollisionShapeFullBlock(level, q.above())) {
                    at = q.immutable();
                    break;
                }
            if (at == null) {
                say("no wall for the creeper");
                return;
            }
            Map<BlockPos, BlockState> was = new HashMap<>();
            for (BlockPos q : BlockPos.betweenClosed(at.offset(-5, -5, -5), at.offset(5, 5, 5))) if (WorldSystem.ours(level, q)) was.put(q.immutable(), level.getBlockState(q));
            var creeper = Objects.requireNonNull(EntityType.CREEPER.create(level));
            creeper.moveTo(at.north().getBottomCenter());
            level.explode(creeper, creeper.getX(), creeper.getY() + .5, creeper.getZ(), 3, Level.ExplosionInteraction.MOB);
            long gone = was.entrySet().stream().filter(e -> !level.getBlockState(e.getKey()).equals(e.getValue())).count();
            say("a creeper at " + at.toShortString() + " changed " + gone + " of " + was.size() + " blocks of the town");
            if (gone > 0) wrong.add("a creeper broke " + gone + " blocks of the town");
        }
    }
}
