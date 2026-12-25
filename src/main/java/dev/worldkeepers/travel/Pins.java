package dev.worldkeepers.travel;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Fx;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.core.Sounds;
import dev.worldkeepers.dungeon.Dungeons;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** The pins of a player, kept with the character: pins {i, n, ns, x, y, z, c, from}, the one goal they navigate to {key, n, ns, x, y, z}, the dungeons they found, and where they died last. The client reads them from Keeper.local. */
public final class Pins {
    public static final int[] COLORS = {0xE86A50, 0xFFC24A, 0x7CC46A, 0x5AA0FF, 0xC07AF0, 0xF4F0E4};
    public static final int KEPT = 100;

    private Pins() {}

    static void init() {
        ServerLivingEntityEvents.AFTER_DEATH.register((e, src) -> {
            if (!(e instanceof ServerPlayer p) || Worldkeepers.ns(p.level()).isEmpty()) return;
            CompoundTag t = at(p.blockPosition());
            t.putString("ns", Worldkeepers.ns(p.level()));
            Keeper.of(p).sub("travel").put("death", t);
        });
        Hooks.onSignal((p, id, n) -> {
            if (id.startsWith("place:")) found(p, id.substring(6), false);
            else if (id.startsWith("won:")) found(p, id.substring(4), true);
        });
    }

    private static CompoundTag at(BlockPos b) {
        CompoundTag t = new CompoundTag();
        t.putInt("x", b.getX());
        t.putInt("y", b.getY());
        t.putInt("z", b.getZ());
        return t;
    }

    private static ListTag list(ServerPlayer p, String key) {
        CompoundTag mine = Keeper.of(p).sub("travel");
        if (!mine.contains(key, Tag.TAG_LIST)) mine.put(key, new ListTag());
        return mine.getList(key, Tag.TAG_COMPOUND);
    }

    /** Once a second: whoever is back where they died needs no pin there any more. */
    static void look(ServerPlayer p) {
        CompoundTag mine = Keeper.of(p).sub("travel"), d = mine.getCompound("death");
        if (d.isEmpty() || !p.isAlive() || !d.getString("ns").equals(Worldkeepers.ns(p.level())) || !p.blockPosition().closerThan(new BlockPos(d.getInt("x"), d.getInt("y"), d.getInt("z")), 6)) return;
        mine.remove("death");
        Keeper.of(p).sync();
    }

    /** place: "firstmark/cellar". Only dungeons, the lamps show the rest. */
    private static void found(ServerPlayer p, String place, boolean won) {
        String ns = place.contains("/") ? place.substring(0, place.indexOf('/')) : "";
        var def = Waystations.place(ns, place.substring(place.indexOf('/') + 1));
        if (!Content.str(def, "kind", "").matches("dungeon|boss") || !ns.equals(Worldkeepers.ns(p.level()))) return;
        BlockPos near = Dungeons.nearest(p.serverLevel(), place, p.blockPosition()), at = near == null ? p.blockPosition() : near;
        ListTag all = list(p, "found");
        CompoundTag t = null;
        for (Tag o : all) if (o instanceof CompoundTag c && c.getString("id").equals(place) && Math.hypot(c.getInt("x") - at.getX(), c.getInt("z") - at.getZ()) < 80) t = c;
        if (t != null && (!won || t.getBoolean("won"))) return;
        if (t == null) {
            t = at(at);
            t.putString("id", place);
            t.putString("ns", ns);
            t.putString("n", Content.str(def, "name", place));
            all.add(t);
        }
        if (won) t.putBoolean("won", true);
        Keeper.of(p).sync();
    }

    /** What a client wants. Public for tests. */
    public static void ask(ServerPlayer p, String what, CompoundTag tag) {
        if (what.equals("pin")) add(p, tag, "");
        else if (what.equals("goal")) goal(p, tag);
        else {
            ListTag all = list(p, "pins");
            CompoundTag pin = null;
            for (Tag t : all) if (t instanceof CompoundTag c && c.getInt("i") == tag.getInt("i")) pin = c;
            if (pin == null) return;
            switch (what) {
                case "call" -> {
                    String name = Waystations.clean(tag.getString("n"));
                    if (!name.isEmpty()) pin.putString("n", name);
                }
                case "color" -> pin.putInt("c", (pin.getInt("c") + 1) % COLORS.length);
                case "drop" -> {
                    all.remove(pin);
                    CompoundTag mine = Keeper.of(p).sub("travel");
                    if (mine.getCompound("goal").getString("key").equals("pin:" + pin.getInt("i"))) mine.remove("goal");
                }
                case "share" -> share(p, pin);
                default -> {}
            }
        }
        Keeper.of(p).sync();
    }

    private static boolean real(CompoundTag t) {
        return Content.world(t.getString("ns")).size() > 0 && Math.abs((long) t.getInt("x")) <= 30_000_000 && Math.abs((long) t.getInt("z")) <= 30_000_000 && Math.abs((long) t.getInt("y")) <= 2048;
    }

    /** One goal at a time. The same one again, or one without a key, ends it. key: "pin:3" or a mark of the map. */
    private static void goal(ServerPlayer p, CompoundTag tag) {
        CompoundTag mine = Keeper.of(p).sub("travel");
        String key = tag.getString("key"), old = mine.getCompound("goal").getString("key");
        mine.remove("goal");
        if (key.isEmpty() || key.equals(old) || key.length() > 120 || !real(tag)) return;
        CompoundTag t = at(new BlockPos(tag.getInt("x"), tag.getInt("y"), tag.getInt("z")));
        t.putString("key", key);
        t.putString("n", Waystations.clean(tag.getString("n")));
        t.putString("ns", tag.getString("ns"));
        mine.put("goal", t);
    }

    private static boolean add(ServerPlayer p, CompoundTag from, String friend) {
        ListTag all = list(p, "pins");
        String name = Waystations.clean(from.getString("n")), ns = from.getString("ns");
        int x = from.getInt("x"), z = from.getInt("z"), next = 1;
        if (!real(from)) return false;
        for (Tag t : all) {
            CompoundTag c = (CompoundTag) t;
            next = Math.max(next, c.getInt("i") + 1);
            if (c.getString("ns").equals(ns) && c.getInt("x") == x && c.getInt("z") == z) return false;
        }
        if (all.size() >= KEPT) {
            p.displayClientMessage(Component.literal("You have " + KEPT + " pins. Remove one first."), true);
            return false;
        }
        CompoundTag pin = at(new BlockPos(x, from.getInt("y"), z));
        pin.putInt("i", next);
        pin.putString("n", name.isEmpty() ? "Pin " + next : name);
        pin.putString("ns", ns);
        pin.putString("from", friend);
        pin.putInt("c", Math.floorMod(from.contains("c") ? from.getInt("c") : next - 1, COLORS.length));
        all.add(pin);
        return true;
    }

    private static void share(ServerPlayer p, CompoundTag pin) {
        int n = 0;
        for (ServerPlayer o : p.server.getPlayerList().getPlayers()) {
            if (o == p) continue;
            n++;
            if (!add(o, pin, p.getGameProfile().getName())) continue;
            Keeper.of(o).sync();
            o.sendSystemMessage(Component.literal(p.getGameProfile().getName() + " shares a pin with you: " + pin.getString("n") + ". It is on your map.").withColor(COLORS[pin.getInt("c")]));
            Fx.sound(o.level(), o.position(), Sounds.get("sfx.map_ping"), .6f, 1);
        }
        p.displayClientMessage(Component.literal(n == 0 ? "Nobody else is here right now." : "Shared with " + n + (n == 1 ? " friend." : " friends.")), true);
    }
}
