package dev.worldkeepers.mob;

import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.boss.Bosses;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.world.WorldSystem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.random.WeightedRandomList;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.MobSpawnSettings.SpawnerData;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Our creatures come the way Minecraft's own do: the spawn list of a zone joins what the game has at that place. When, how many and how far away is the game's affair. */
public final class Spawner {
    /** All of ours in a zone together. Minecraft's usual monsters weigh 500, but only one in four finds a spot dark enough under the night sky, so half of what comes there is ours. */
    private static final int WEIGHT = 125;

    private record Key(WeightedRandomList<SpawnerData> theirs, String zone, MobCategory kind, boolean night, boolean fresh) {}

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

    /** What may come at this place: in the first world Minecraft's and ours, in all others only ours and what swims. */
    public static WeightedRandomList<SpawnerData> mobs(ServerLevel level, WeightedRandomList<SpawnerData> theirs, MobCategory kind, BlockPos pos) {
        String ns = Worldkeepers.ns(level);
        if (!ns.isEmpty() && !ns.equals("firstmark") && !kind.getName().contains("water") && kind != MobCategory.AXOLOTLS) theirs = NOBODY;
        if (kind != MobCategory.MONSTER && kind != MobCategory.AMBIENT) return theirs;
        // Boars and bandits live in the open, the caves below stay as Minecraft has them.
        if (ns.isEmpty() || ns.equals("firstmark") && pos.getY() < level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ())) return theirs;
        JsonObject zone = WorldSystem.zone(level, pos);
        if (zone == null) return theirs;
        return LISTS.computeIfAbsent(new Key(theirs, Content.str(zone, "id", ""), kind, level.dimensionType().hasFixedTime() || level.isNight(), newcomers(level)), k -> join(k, zone, ns));
    }

    private static WeightedRandomList<SpawnerData> join(Key k, JsonObject zone, String ns) {
        List<JsonObject> ours = Content.objects(zone, "spawns").stream().filter(s -> MobDef.of(Content.str(s, "mob", "")) instanceof MobDef d && d != MobDef.NONE && category(d) == k.kind && (k.night || !Content.flag(s, "night", false))).toList();
        if (ours.isEmpty()) return k.theirs;
        double sum = ours.stream().mapToDouble(s -> Content.num(s, "weight", 1)).sum();
        List<SpawnerData> all = new ArrayList<>(k.theirs.unwrap());
        for (JsonObject s : ours) {
            var g = Content.list(s, "group");
            all.add(entry(Content.str(s, "mob", ""), Content.num(s, "weight", 1) / sum, g.size() == 2 ? g.get(0).getAsInt() : 1, g.size() == 2 ? g.get(1).getAsInt() : 1));
        }
        // Sketches the Worldsmith never finished turn up everywhere, now and then.
        if (k.kind == MobCategory.MONSTER && !k.fresh) {
            List<MobDef> drafts = MobDef.ALL.values().stream().filter(d -> d.ns.equals(Worldkeepers.ID) && category(d) == MobCategory.MONSTER).toList();
            drafts.forEach(d -> all.add(entry(d.id, 1. / (ns.equals("firstmark") ? 140 : 45) / drafts.size(), 1, 1)));
        }
        return WeightedRandomList.create(all);
    }

    private static SpawnerData entry(String id, double share, int low, int high) {
        return new SpawnerData(BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse(id)), (int) Math.max(1, Math.round(WEIGHT * share)), low, high);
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
