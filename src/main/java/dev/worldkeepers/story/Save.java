package dev.worldkeepers.story;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.*;

/** The quests of a save. Everybody who plays in it shares {@link #all}. The first quests of all everybody does alone. */
final class Save extends SavedData {
    static final class Quest {
        boolean done;
        /** What was counted while the quest was open, by "step key". */
        final Map<String, Integer> have = new HashMap<>();
        final Set<String> steps = new LinkedHashSet<>();
    }

    static final class Book {
        final Map<String, Quest> quests = new LinkedHashMap<>();
        /** What ever happened, also before a quest asked for it. */
        final Map<String, Integer> seen = new HashMap<>();
    }

    /** Something that lies in the world for each player separately (item, sign), or a place to find (find). */
    record Spot(String kind, String arg, String ns, BlockPos pos) {
        String key() {
            return ns + "|" + pos.asLong();
        }
    }

    private static final Factory<Save> FACTORY = new Factory<>(Save::new, Save::read, null);

    final Book all = new Book();
    final Map<UUID, Book> own = new HashMap<>();
    final List<Spot> spots = new ArrayList<>();
    /** Keys of the places somebody has found. */
    final Set<String> found = new HashSet<>();

    static Save of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "worldkeepers_story");
    }

    Book own(ServerPlayer p) {
        return own.computeIfAbsent(p.getUUID(), u -> new Book());
    }

    private static Save read(CompoundTag tag, HolderLookup.Provider lookup) {
        Save s = new Save();
        book(tag, s.all);
        CompoundTag own = tag.getCompound("own");
        for (String id : own.getAllKeys()) {
            Book b = new Book();
            book(own.getCompound(id), b);
            s.own.put(UUID.fromString(id), b);
        }
        tag.getList("found", Tag.TAG_STRING).forEach(x -> s.found.add(x.getAsString()));
        for (Tag t : tag.getList("spots", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            s.spots.add(new Spot(c.getString("kind"), c.getString("arg"), c.getString("ns"), BlockPos.of(c.getLong("pos"))));
        }
        return s;
    }

    private static void book(CompoundTag tag, Book b) {
        CompoundTag quests = tag.getCompound("quests");
        for (Tag t : tag.getList("order", Tag.TAG_STRING)) {
            CompoundTag q = quests.getCompound(t.getAsString());
            Quest quest = new Quest();
            quest.done = q.getBoolean("done");
            ints(q.getCompound("have"), quest.have);
            q.getList("steps", Tag.TAG_STRING).forEach(x -> quest.steps.add(x.getAsString()));
            b.quests.put(t.getAsString(), quest);
        }
        ints(tag.getCompound("seen"), b.seen);
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
        book(all, tag);
        CompoundTag own = new CompoundTag();
        this.own.forEach((id, b) -> own.put(id.toString(), book(b, new CompoundTag())));
        tag.put("own", own);
        tag.put("found", strings(found));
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

    private static CompoundTag book(Book b, CompoundTag tag) {
        CompoundTag quests = new CompoundTag();
        b.quests.forEach((id, q) -> {
            CompoundTag t = new CompoundTag();
            t.putBoolean("done", q.done);
            t.put("have", ints(q.have));
            t.put("steps", strings(q.steps));
            quests.put(id, t);
        });
        tag.put("quests", quests);
        tag.put("order", strings(b.quests.keySet()));
        tag.put("seen", ints(b.seen));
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
