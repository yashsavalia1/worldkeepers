package dev.worldkeepers.story;

import com.google.gson.JsonObject;
import dev.worldkeepers.core.Content;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.*;

/** The quests of a save: a log for each player, and what counts for everybody. */
final class Save extends SavedData {
    static final class Quest {
        boolean done;
        /** What was counted while the quest was open, by "step key". */
        final Map<String, Integer> have = new HashMap<>();
        final Set<String> steps = new LinkedHashSet<>();

        Quest copy() {
            Quest q = new Quest();
            q.done = done;
            q.have.putAll(have);
            q.steps.addAll(steps);
            return q;
        }
    }

    /** The log of one player. */
    static final class Book {
        /** The same map as {@link Save#all}. */
        final Map<String, Integer> all;
        final Map<String, Quest> quests = new LinkedHashMap<>();
        /** What this player ever did, also before a quest asked for it. */
        final Map<String, Integer> seen = new HashMap<>();
        /** Keys of the places to find this player has found. */
        final Set<String> found = new HashSet<>();
        /** Known since the last login. */
        String name = "";

        Book(Map<String, Integer> all) {
            this.all = all;
        }
    }

    /** Something that lies in the world for each player separately (item, sign), or a place to find (find). */
    record Spot(String kind, String arg, String ns, BlockPos pos) {
        String key() {
            return ns + "|" + pos.asLong();
        }
    }

    private static final Factory<Save> FACTORY = new Factory<>(Save::new, Save::read, null);

    /** What anybody did that counts for everybody, see {@link Quests#shared}, and the bosses that fell. */
    final Map<String, Integer> all = new HashMap<>();
    final Map<UUID, Book> own = new HashMap<>();
    final List<Spot> spots = new ArrayList<>();

    static Save of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "worldkeepers_story");
    }

    Book own(ServerPlayer p) {
        return own(p.getUUID());
    }

    Book own(UUID who) {
        return own.computeIfAbsent(who, u -> new Book(all));
    }

    static Save read(CompoundTag tag, HolderLookup.Provider lookup) {
        Save s = new Save();
        ints(tag.getCompound("all"), s.all);
        CompoundTag own = tag.getCompound("own");
        for (String id : own.getAllKeys()) {
            book(own.getCompound(id), s.own(UUID.fromString(id)));
        }
        for (Tag t : tag.getList("spots", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            s.spots.add(new Spot(c.getString("kind"), c.getString("arg"), c.getString("ns"), BlockPos.of(c.getLong("pos"))));
        }
        if (tag.contains("order")) s.carry(tag);
        return s;
    }

    /** Until 0.4.1 all shared one book, which stood here itself. Everybody who was there goes on with a copy of it. The new form has no "order" here, so this happens once. */
    private void carry(CompoundTag tag) {
        Book old = new Book(all);
        book(tag, old);
        old.seen.forEach((k, n) -> {
            if (Quests.shared(k) || k.startsWith("boss:") || k.equals("bookshelf")) all.put(k, n);
        });
        for (Book b : own.values()) {
            old.quests.forEach((id, q) -> {
                b.quests.putIfAbsent(id, q.copy());
                JsonObject json = Content.get("quests", id);
                if (json == null || q.done) return;
                for (JsonObject s : Quests.left(json, q)) for (Quests.Want w : Quests.wants(json, s)) for (String k : w.keys()) for (String key : Quests.names(k)) {
                    if (!Quests.shared(k) && old.seen.containsKey(key)) b.seen.merge(key, old.seen.get(key), Math::max);
                }
            });
            // Who has a smaller count than all together has to be able to find the rest.
            for (Spot s : spots) if (old.found.contains(s.key())) {
                String k = "find:" + s.ns + "/" + s.arg;
                if (b.seen.getOrDefault(k, 0) >= old.seen.getOrDefault(k, 0)) b.found.add(s.key());
            }
        }
        setDirty();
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
        tag.getList("found", Tag.TAG_STRING).forEach(x -> b.found.add(x.getAsString()));
        b.name = tag.getString("name");
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
        tag.put("all", ints(all));
        CompoundTag own = new CompoundTag();
        this.own.forEach((id, b) -> own.put(id.toString(), book(b, new CompoundTag())));
        tag.put("own", own);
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
        tag.put("found", strings(b.found));
        tag.putString("name", b.name);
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
