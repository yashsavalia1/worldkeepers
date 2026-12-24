package dev.worldkeepers.mob;

import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.boss.Bosses;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.world.WorldSystem;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Keeps the land around each player alive with what its zone says. */
public final class Spawner {
    private static final int FOES = 2, FRIENDS = 6;

    private record Entry(MobDef mob, double weight, int low, int high) {}

    private Spawner() {}

    static void tick(MinecraftServer server) {
        if (!server.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) return;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if ((server.getTickCount() + p.getId() * 7) % 30 == 0 && p.isAlive() && !p.isSpectator()) around(p, server.getTickCount() / 30 % 5 == 0);
        }
    }

    /** Nobody has beaten the first boss yet. */
    public static boolean newcomers(ServerLevel level) {
        return Worldkeepers.ns(level).equals("firstmark") && !Bosses.beaten(level.getServer(), "firstmark/giants_rest");
    }

    /** How many that attack may be round one player, ours and the game's own together. */
    static int most(ServerLevel level) {
        int n = Worldkeepers.ns(level).equals("firstmark") ? 1 : FOES;
        return level.getDifficulty() == Difficulty.PEACEFUL ? Math.min(3, n) : n;
    }

    static List<Mob> foes(ServerPlayer p) {
        return p.serverLevel().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(72, 40, 72), m -> m.isAlive() && (m instanceof WkMob w ? w.def().mood.equals("hostile")
            : m instanceof Enemy && Math.abs(m.getY() - p.getY()) < 12 && m.distanceToSqr(p) < 40 * 40));
    }

    /** foesToo: only every fifth look brings somebody who attacks. */
    static void around(ServerPlayer p, boolean foesToo) {
        ServerLevel level = p.serverLevel();
        String ns = Worldkeepers.ns(level);
        if (ns.isEmpty()) return;
        List<WkMob> here = level.getEntitiesOfClass(WkMob.class, p.getBoundingBox().inflate(72, 40, 72), m -> m.natural && m.isAlive());
        List<Mob> all = foes(p);
        int foes = all.size(), most = most(level), friends = (int) here.stream().filter(m -> !m.def().mood.equals("hostile")).count();
        all.stream().filter(m -> m instanceof WkMob w && w.natural && !w.minion && w.elite == null && w.getTarget() == null && w.distanceToSqr(p) > 24 * 24).limit(Math.max(0, foes - most)).forEach(Entity::discard);
        boolean peaceful = level.getDifficulty() == Difficulty.PEACEFUL, foesFull = !foesToo || foes >= most || all.stream().anyMatch(m -> m.getTarget() == p), friendsFull = friends >= FRIENDS;
        if (foesFull && friendsFull) return;
        RandomSource random = level.random;
        boolean fresh = newcomers(level);
        MobDef one = !fresh ? null : all.stream().filter(m -> m instanceof WkMob).map(m -> ((WkMob) m).def()).findFirst().orElse(null);
        for (int tries = 0; tries < 4; tries++) {
            double a = random.nextDouble() * Math.PI * 2, r = 24 + random.nextDouble() * 22;
            BlockPos at = BlockPos.containing(p.getX() + Math.cos(a) * r, p.getY(), p.getZ() + Math.sin(a) * r);
            if (!level.isLoaded(at)) continue;
            Entry e = pick(level, ns, at, foesFull, friendsFull);
            if (e == null) continue;
            // On Peaceful a few still walk around, for what they carry and for the quests. They do not start anything.
            int n = peaceful && e.mob.mood.equals("hostile") ? 1 : e.low + random.nextInt(Math.max(1, e.high - e.low + 1)), made = 0;
            if (e.mob.mood.equals("hostile")) {
                n = Math.min(1, most - foes);
                // Until the first boss one kind at a time, and a kind nobody here has beaten yet comes alone.
                if (fresh && (one != null && one != e.mob || !known(p, e.mob) && foes > 0)) continue;
            }
            for (int i = 0; i < n * 3 && made < n; i++) {
                BlockPos spot = fit(level, e.mob, made == 0 && i < 2 ? at : at.offset(random.nextInt(9) - 4, 0, random.nextInt(9) - 4));
                if (spot == null || safe(level, spot) || level.hasNearbyAlivePlayer(spot.getX(), spot.getY(), spot.getZ(), 18)) continue;
                WkMob m = MobSystem.create(level, e.mob.id, spot);
                if (m == null) return;
                m.natural = true;
                if (!level.noCollision(m) || !level.addFreshEntity(m)) continue;
                chance(m);
                made++;
            }
            if (made > 0) return;
        }
    }

    private static boolean known(ServerPlayer p, MobDef d) {
        return p.getStats().getValue(net.minecraft.stats.Stats.ENTITY_KILLED, net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.get(net.minecraft.resources.ResourceLocation.parse(d.id))) > 0;
    }

    /** One in twenty has a name. One in seventy has a sack. */
    static void chance(WkMob m) {
        if (m.level() instanceof ServerLevel l && newcomers(l)) return;
        if (!m.def().kind.equals("mob") || !m.def().mood.equals("hostile") || m.minion || m.elite != null) return;
        if (m.den.isEmpty() && m.getRandom().nextInt(70) == 0 && m.def().speed >= .8 && m.def().move.matches("walk|hop|climb|roll")) {
            m.elite = Elite.only(m, Elite.Affix.LOADED);
            m.elite.dress(true);
        } else if (m.getRandom().nextFloat() < m.hard().elites && !m.def().attacks.isEmpty()) m.elite();
    }

    private static @Nullable Entry pick(ServerLevel level, String ns, BlockPos at, boolean noFoes, boolean noFriends) {
        RandomSource random = level.random;
        // Sketches the Worldsmith never finished turn up everywhere, now and then.
        if (!noFoes && !newcomers(level) && random.nextInt(ns.equals("firstmark") ? 140 : 45) == 0) {
            List<MobDef> drafts = MobDef.ALL.values().stream().filter(d -> d.ns.equals(Worldkeepers.ID) && d.kind.equals("mob") && d.mood.equals("hostile")).toList();
            if (!drafts.isEmpty()) return new Entry(drafts.get(random.nextInt(drafts.size())), 1, 1, 1);
        }
        JsonObject zone = WorldSystem.zone(level, at);
        if (zone == null) return null;
        List<JsonObject> all = new ArrayList<>(Content.objects(zone, "spawns"));
        List<String> stopped = new ArrayList<>();
        for (JsonObject c : Content.objects(Content.file(ns), "changes")) {
            if (!Facts.test(Content.obj(c, "when"), level.getServer())) continue;
            for (JsonObject op : Content.objects(c, "ops")) {
                String what = Content.str(op, "op", "");
                if (what.equals("stop_spawn")) stopped.add(Content.str(op, "mob", ""));
                if (what.equals("add_spawn") && Content.str(op, "zone", "").equals(Content.str(zone, "id", "-"))) all.add(Content.obj(op, "spawn"));
            }
        }
        boolean night = level.dimensionType().hasFixedTime() || level.isNight();
        List<Entry> can = new ArrayList<>();
        double sum = 0;
        for (JsonObject s : all) {
            MobDef d = MobDef.of(Content.str(s, "mob", ""));
            boolean foe = d.mood.equals("hostile");
            if (d == MobDef.NONE || stopped.contains(d.id) || (foe ? noFoes : noFriends) || Content.flag(s, "night", false) && !night) continue;
            var g = Content.list(s, "group");
            can.add(new Entry(d, Content.num(s, "weight", 1), g.size() == 2 ? g.get(0).getAsInt() : 1, g.size() == 2 ? g.get(1).getAsInt() : 1));
            sum += Content.num(s, "weight", 1);
        }
        double x = random.nextDouble() * sum;
        for (Entry e : can) if ((x -= e.weight) <= 0) return e;
        return null;
    }

    /** The nearest height where this creature can stand, swim or fly, looking up and down from the player's own level. */
    private static @Nullable BlockPos fit(ServerLevel level, MobDef d, BlockPos at) {
        boolean swims = d.move.equals("swim"), flies = d.move.matches("fly|float");
        for (int i = 0; i < 40; i++) {
            BlockPos b = at.above(i % 2 == 0 ? -i / 2 : (i + 1) / 2);
            if (level.isOutsideBuildHeight(b)) continue;
            BlockState s = level.getBlockState(b), under = level.getBlockState(b.below());
            boolean water = s.getFluidState().is(FluidTags.WATER);
            if (swims ? !water || !level.getFluidState(b.above()).is(FluidTags.WATER) : !s.getFluidState().isEmpty() || !s.getCollisionShape(level, b).isEmpty()) continue;
            if (!swims && under.getCollisionShape(level, b.below()).isEmpty()) continue;
            if (!swims && !under.getFluidState().isEmpty()) continue;
            return flies && d.move.equals("fly") ? b.above(2 + level.random.nextInt(3)) : b;
        }
        return null;
    }

    /** Inside a place where people live. */
    static boolean safe(ServerLevel level, BlockPos pos) {
        if (dev.worldkeepers.travel.Waystations.safe(level, pos)) return true;
        // The dream lies beside the waking world, its places are as safe.
        pos = dev.worldkeepers.world.Spread.awake(level, pos);
        // An emptied dungeon stays empty.
        var spot = dev.worldkeepers.world.Spread.at(level, pos);
        if (spot != null && spot.dungeon()) return true;
        for (WorldSystem.Site s : WorldSystem.sites(level.getServer(), Worldkeepers.ns(level))) {
            if (Content.flag(s.json(), "safe", false) && s.box().inflatedBy(6).isInside(pos)) return true;
        }
        // Nobody wanders through the hall of a final boss.
        for (var g : MobData.of(level.getServer()).altars.keySet()) if (g.dimension() == level.dimension() && g.pos().closerThan(pos, 40)) return true;
        return false;
    }
}
