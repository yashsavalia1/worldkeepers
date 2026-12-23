package dev.worldkeepers.story;

import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.*;

/** The story of a save. Everybody who plays in it shares this. */
final class Save extends SavedData {
    static final class Quest {
        boolean done;
        UUID starter = Util.NIL_UUID;
        final Map<String, Integer> have = new HashMap<>();
        final Set<String> steps = new LinkedHashSet<>();
    }

    /** Something that lies in the world for each player separately. kind: collect, item, sign. */
    record Spot(String kind, String arg, String ns, BlockPos pos) {
        String key() {
            return ns + "|" + pos.asLong();
        }
    }

    private static final Factory<Save> FACTORY = new Factory<>(Save::new, Save::read, null);

    final Map<String, Quest> quests = new LinkedHashMap<>();
    /** How often each signal ever came, before a quest asked for it too. */
    final Map<String, Integer> seen = new HashMap<>();
    final Map<String, String> votes = new LinkedHashMap<>();
    /** Quests that were handed out before their needs were met. */
    final Set<String> pending = new LinkedHashSet<>();
    final List<Spot> spots = new ArrayList<>();
    /** One-of-a-kind items that anybody in this save has held. */
    final Set<String> had = new HashSet<>();

    static Save of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "worldkeepers_story");
    }

    private static Save read(CompoundTag tag, HolderLookup.Provider lookup) {
        Save s = new Save();
        CompoundTag quests = tag.getCompound("quests");
        for (Tag t : tag.getList("order", Tag.TAG_STRING)) {
            CompoundTag q = quests.getCompound(t.getAsString());
            Quest quest = new Quest();
            quest.done = q.getBoolean("done");
            if (q.hasUUID("starter")) quest.starter = q.getUUID("starter");
            ints(q.getCompound("have"), quest.have);
            q.getList("steps", Tag.TAG_STRING).forEach(x -> quest.steps.add(x.getAsString()));
            s.quests.put(t.getAsString(), quest);
        }
        ints(tag.getCompound("seen"), s.seen);
        CompoundTag votes = tag.getCompound("votes");
        votes.getAllKeys().forEach(k -> s.votes.put(k, votes.getString(k)));
        tag.getList("pending", Tag.TAG_STRING).forEach(x -> s.pending.add(x.getAsString()));
        tag.getList("had", Tag.TAG_STRING).forEach(x -> s.had.add(x.getAsString()));
        for (Tag t : tag.getList("spots", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            s.spots.add(new Spot(c.getString("kind"), c.getString("arg"), c.getString("ns"), BlockPos.of(c.getLong("pos"))));
        }
        return s;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
        CompoundTag quests = new CompoundTag();
        this.quests.forEach((id, q) -> {
            CompoundTag t = new CompoundTag();
            t.putBoolean("done", q.done);
            t.putUUID("starter", q.starter);
            t.put("have", ints(q.have));
            t.put("steps", strings(q.steps));
            quests.put(id, t);
        });
        tag.put("quests", quests);
        tag.put("order", strings(this.quests.keySet()));
        tag.put("seen", ints(seen));
        CompoundTag votes = new CompoundTag();
        this.votes.forEach(votes::putString);
        tag.put("votes", votes);
        tag.put("pending", strings(pending));
        tag.put("had", strings(had));
        ListTag spots = new ListTag();
        for (Spot s : this.spots) {
            CompoundTag c = new CompoundTag();
            c.putString("kind", s.kind);
            c.putString("arg", s.arg);
            c.putString("ns", s.ns);
            c.putLong("pos", s.pos.asLong());
            spots.add(c);
        }
        tag.put("spots", spots);
        return tag;
    }

    private static ListTag strings(Collection<String> from) {
        ListTag out = new ListTag();
        from.forEach(s -> out.add(StringTag.valueOf(s)));
        return out;
    }

    private static CompoundTag ints(Map<String, Integer> from) {
        CompoundTag out = new CompoundTag();
        from.forEach(out::putInt);
        return out;
    }

    private static void ints(CompoundTag from, Map<String, Integer> to) {
        from.getAllKeys().forEach(k -> to.put(k, from.getInt(k)));
    }
}
