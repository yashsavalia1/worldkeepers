package dev.worldkeepers.mob;

import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.boss.Bosses;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.world.WorldSystem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.random.WeightedRandomList;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.biome.MobSpawnSettings.SpawnerData;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** In the first world every player in the open has our creatures of the zone around them, in a number of their own that no cave can fill. Worlds 2 to 11 have no caves and nobody else, there they come the way Minecraft's own do. */
public final class Spawner {
    /** All of ours in a zone together, in the lists of the worlds where only they live. */
    private static final int WEIGHT = 125;
    /** So many of the most common creature of a zone are around a player, the others by their weights, and never more than ALL together. */
    private static final int COMMON = 6, ALL = 24, AROUND = 80;

    /** Whose turn it is while fill() lets the game place somebody. */
    private static WeightedRandomList<SpawnerData> turn;

    private record Key(WeightedRandomList<SpawnerData> theirs, String zone, MobCategory kind, boolean night) {}

    /** The game compares entries by identity, so every list is made once. */
    private static final Map<Key, WeightedRandomList<SpawnerData>> LISTS = new HashMap<>();

    private Spawner() {}

    static void reset() {
        LISTS.clear();
    }

    /** Those that attack share the room Minecraft has for monsters, the others that for bats. Animals keep theirs. */
    static MobCategory category(MobDef d) {
        return !d.kind.equals("mob") ? MobCategory.MISC : d.mood.equals("hostile") ? MobCategory.MONSTER : MobCategory.AMBIENT;
    }

    /** Daylight does not matter to ours, but a place with torches is as safe from them as from zombies. */
    static void place(EntityType<WkMob> type, MobDef d) {
        SpawnPlacements.register(type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
            (t, level, why, pos, random) -> category(d) != MobCategory.MONSTER || level.getBrightness(LightLayer.BLOCK, pos) < 8);
    }

    private static final WeightedRandomList<SpawnerData> NOBODY = WeightedRandomList.create();

    /** Ours in the first world take none of the room Minecraft has for its own. */
    public static boolean apart(Mob m) {
        return m instanceof WkMob && Worldkeepers.ns(m.level()).equals("firstmark");
    }

    /** Every second one group, 24 to 80 blocks away, as long as somebody of the zone is missing around the player. */
    static void tick(MinecraftServer server) {
        for (ServerPlayer p : server.getPlayerList().getPlayers())
            if ((server.getTickCount() + p.getId()) % 20 == 0 && !p.isSpectator() && Worldkeepers.ns(p.level()).equals("firstmark") && p.level().getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) fill(p);
    }

    static void fill(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        double a = level.random.nextDouble() * Math.PI * 2, r = 25 + level.random.nextDouble() * (AROUND - 25);
        int x = Mth.floor(p.getX() + Math.cos(a) * r), z = Mth.floor(p.getZ() + Math.sin(a) * r);
        if (!level.hasChunk(x >> 4, z >> 4)) return;
        BlockPos at = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
        JsonObject zone = WorldSystem.zone(level, at);
        if (zone == null || !level.isPositionEntityTicking(at) || safe(level, at)) return;
        Map<EntityType<?>, Integer> here = new HashMap<>();
        for (WkMob m : level.getEntitiesOfClass(WkMob.class, new AABB(p.getX() - AROUND, level.getMinBuildHeight(), p.getZ() - AROUND, p.getX() + AROUND, level.getMaxBuildHeight(), p.getZ() + AROUND)))
            if (m.isAlive() && !m.requiresCustomPersistence() && Math.hypot(m.getX() - p.getX(), m.getZ() - p.getZ()) <= AROUND && open(level, m.blockPosition())) here.merge(m.getType(), 1, Integer::sum);
        List<JsonObject> ours = ours(zone, null, level.isNight());
        double top = ours.stream().filter(s -> !Content.flag(s, "night", false)).mapToDouble(s -> Content.num(s, "weight", 1)).max().orElse(ours.stream().mapToDouble(s -> Content.num(s, "weight", 1)).max().orElse(1));
        double share = Math.min(COMMON / top, ALL / Math.max(1, ours.stream().mapToDouble(s -> Content.num(s, "weight", 1)).sum()));
        List<SpawnerData> missing = new ArrayList<>();
        for (JsonObject s : ours) {
            EntityType<?> type = type(Content.str(s, "mob", ""));
            int n = (int) Math.max(1, Math.round(share * Content.num(s, "weight", 1))) - here.getOrDefault(type, 0);
            var g = Content.list(s, "group");
            if (n > 0) missing.add(new SpawnerData(type, n, Math.min(n, g.size() == 2 ? g.get(0).getAsInt() : 1), Math.min(n, g.size() == 2 ? g.get(1).getAsInt() : 1)));
        }
        SpawnerData next = WeightedRandomList.create(missing).getRandom(level.random).orElse(null);
        if (next == null) return;
        if (!newcomers(level) && level.random.nextInt(140) == 0) next = drafts().isEmpty() ? next : new SpawnerData(type(drafts().get(level.random.nextInt(drafts().size())).id), 1, 1, 1);
        int[] left = {next.maxCount};
        turn = WeightedRandomList.create(next);
        try {
            NaturalSpawner.spawnCategoryForPosition(next.type.getCategory(), level, level.getChunk(at), at, (type, pos, chunk) -> left[0] > 0, (mob, chunk) -> left[0]--);
        } finally {
            turn = null;
        }
    }

    /** Under the sky or a tree, not in a cave. */
    private static boolean open(ServerLevel level, BlockPos pos) {
        return pos.getY() >= level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ()) - 1;
    }

    /** What may come at this place: in the first world Minecraft's, ours come by fill(). In all others only ours and what swims. */
    public static WeightedRandomList<SpawnerData> mobs(ServerLevel level, WeightedRandomList<SpawnerData> theirs, MobCategory kind, BlockPos pos) {
        if (turn != null) return open(level, pos) ? turn : NOBODY;
        String ns = Worldkeepers.ns(level);
        if (!ns.isEmpty() && !ns.equals("firstmark") && !kind.getName().contains("water") && kind != MobCategory.AXOLOTLS) theirs = NOBODY;
        if (kind != MobCategory.MONSTER && kind != MobCategory.AMBIENT) return theirs;
        if (ns.isEmpty() || ns.equals("firstmark")) return theirs;
        JsonObject zone = WorldSystem.zone(level, pos);
        if (zone == null) return theirs;
        return LISTS.computeIfAbsent(new Key(theirs, Content.str(zone, "id", ""), kind, level.dimensionType().hasFixedTime() || level.isNight()), k -> join(k, zone));
    }

    /** Who of ours lives in a zone now, of one kind or of both. */
    static List<JsonObject> ours(JsonObject zone, @Nullable MobCategory kind, boolean night) {
        return Content.objects(zone, "spawns").stream().filter(s -> MobDef.of(Content.str(s, "mob", "")) instanceof MobDef d && d != MobDef.NONE && (kind == null || category(d) == kind) && (night || !Content.flag(s, "night", false))).toList();
    }

    /** Sketches the Worldsmith never finished turn up everywhere, now and then. */
    private static List<MobDef> drafts() {
        return MobDef.ALL.values().stream().filter(d -> d.ns.equals(Worldkeepers.ID) && category(d) == MobCategory.MONSTER).toList();
    }

    private static WeightedRandomList<SpawnerData> join(Key k, JsonObject zone) {
        List<JsonObject> ours = ours(zone, k.kind, k.night);
        if (ours.isEmpty()) return k.theirs;
        double sum = ours.stream().mapToDouble(s -> Content.num(s, "weight", 1)).sum();
        List<SpawnerData> all = new ArrayList<>(k.theirs.unwrap());
        for (JsonObject s : ours) {
            var g = Content.list(s, "group");
            all.add(entry(Content.str(s, "mob", ""), Content.num(s, "weight", 1) / sum, g.size() == 2 ? g.get(0).getAsInt() : 1, g.size() == 2 ? g.get(1).getAsInt() : 1));
        }
        if (k.kind == MobCategory.MONSTER) drafts().forEach(d -> all.add(entry(d.id, 1. / 45 / drafts().size(), 1, 1)));
        return WeightedRandomList.create(all);
    }

    private static SpawnerData entry(String id, double share, int low, int high) {
        return new SpawnerData(type(id), (int) Math.max(1, Math.round(WEIGHT * share)), low, high);
    }

    private static EntityType<?> type(String id) {
        return BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse(id));
    }

    /** Nobody has beaten the first boss yet. */
    private static boolean newcomers(ServerLevel level) {
        return Worldkeepers.ns(level).equals("firstmark") && !Bosses.beaten(level.getServer(), "firstmark/giants_rest");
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

    /** Where nothing that attacks appears by itself: towns, lit lamps, dungeons (emptied ones stay empty) and the halls of final bosses. */
    public static boolean safe(ServerLevel level, BlockPos pos) {
        if (dev.worldkeepers.travel.Waystations.safe(level, pos)) return true;
        // The dream lies beside the waking world, its places are as safe.
        pos = dev.worldkeepers.world.Spread.awake(level, pos);
        var spot = dev.worldkeepers.world.Spread.at(level, pos);
        if (spot != null && spot.dungeon()) return true;
        for (WorldSystem.Site s : WorldSystem.sites(level.getServer(), Worldkeepers.ns(level))) {
            if (Content.flag(s.json(), "safe", false) && s.box().inflatedBy(16).isInside(pos)) return true;
        }
        for (var g : MobData.of(level.getServer()).altars.keySet()) if (g.dimension() == level.dimension() && g.pos().closerThan(pos, 40)) return true;
        return false;
    }
}
