package dev.worldkeepers.economy;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.worldkeepers.combat.Extras;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Design;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.core.Sounds;
import dev.worldkeepers.story.Quests;
import dev.worldkeepers.story.StorySystem;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

import java.util.*;

/** Who sells what, as in design/coins.py. A person sells each thing a few times a day to every player, and spends a fixed sum a day on buying it back. */
public final class Shops {
    /** back: what this person pays for the same n. */
    public record Offer(String item, int n, long price, long back) {}

    private static final Map<String, List<Offer>> ALL = new LinkedHashMap<>();
    private static final Map<UUID, String> OPEN = new HashMap<>();

    private Shops() {}

    static void init() {
        Design.section("shops").entrySet().forEach(world -> {
            for (JsonElement e : world.getValue().getAsJsonArray()) {
                JsonArray person = e.getAsJsonArray();
                List<Offer> offers = new ArrayList<>();
                for (JsonElement r : person.get(1).getAsJsonArray()) {
                    JsonArray o = r.getAsJsonArray();
                    offers.add(new Offer(o.get(0).getAsString(), o.get(1).getAsInt(), o.get(2).getAsLong(), o.get(3).getAsLong()));
                }
                ALL.put(world.getKey() + "/" + person.get(0).getAsString(), offers);
            }
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> OPEN.remove(handler.player.getUUID()));
    }

    public static Set<String> people() {
        return Collections.unmodifiableSet(ALL.keySet());
    }

    /** person: "firstmark/marta", as in the plan. True for everybody who sells, or trades an extra weapon. */
    public static boolean has(String person) {
        return ALL.containsKey(person) || !swaps(person).isEmpty() || !Extras.at("trade", person).isEmpty();
    }

    /** Somebody outside the plan, by full id ("events:nutt"): their list of [pay, get] in content. */
    private static JsonArray swaps(String person) {
        JsonObject npc = person.indexOf(':') < 0 ? null : Content.get("npcs", person);
        return npc == null ? new JsonArray() : Content.list(npc, "shop");
    }

    /** The same, without those whose only trade this player has already made. */
    public static boolean has(ServerPlayer p, String person) {
        return ALL.containsKey(person) || !swaps(person).isEmpty() || Extras.at("trade", person).stream().anyMatch(x -> Extras.open(p, x.id()));
    }

    public static List<Offer> offers(String person) {
        return ALL.getOrDefault(person, List.of());
    }

    /** Shows the shop of this person. False when they have nothing for this player. */
    public static boolean open(ServerPlayer p, String person) {
        if (!has(p, person)) return false;
        OPEN.put(p.getUUID(), person);
        Purse.tell(p, "sum");
        show(p, person);
        return true;
    }

    static void close(ServerPlayer p) {
        OPEN.remove(p.getUUID());
    }

    /** What this player did in all shops today. Empty again every Minecraft day. */
    private static CompoundTag today(ServerPlayer p) {
        CompoundTag money = Keeper.of(p).sub("money");
        long day = p.server.overworld().getDayTime() / 24000;
        if (!money.contains("today", 10) || money.getLong("day") != day) {
            money.putLong("day", day);
            money.put("today", new CompoundTag());
        }
        return money.getCompound("today");
    }

    /** How often this player can still buy it today. */
    public static int left(ServerPlayer p, String person, Offer o) {
        return Math.max(0, Content.integer(Design.section("coins"), "stock", 0) - today(p).getInt(person + " " + o.item));
    }

    /** What this person still spends on this player today. */
    public static long purse(ServerPlayer p, String person) {
        return Math.max(0, Income.units(person.substring(0, person.indexOf('/')), Content.num(Design.section("coins"), "purse", 0)) - today(p).getLong(person));
    }

    private static Offer row(ServerPlayer p, int i) {
        List<Offer> all = offers(OPEN.getOrDefault(p.getUUID(), ""));
        return i < 0 || i >= all.size() || !there(all.get(i)) ? null : all.get(i);
    }

    /** Things of a mod that is not in this game are left out. */
    private static boolean there(Offer o) {
        return BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(o.item));
    }

    /** Returns how many portions were bought. */
    public static int buy(ServerPlayer p, int i, int times) {
        Offer o = row(p, i);
        if (o == null) return 0;
        String person = OPEN.get(p.getUUID());
        int n = (int) Math.min(Math.min(times, left(p, person, o)), Marks.has(p) / o.price);
        if (n < 1 || !Marks.pay(p, n * o.price)) return 0;
        String key = person + " " + o.item;
        today(p).putInt(key, today(p).getInt(key) + n);
        Quests.bought(p, o.item, n * o.n);
        StorySystem.give(p, StorySystem.stack(o.item + "*" + n * o.n));
        done(p, person);
        return n;
    }

    /** Returns how many portions were sold. */
    public static int sell(ServerPlayer p, int i, int times) {
        Offer o = row(p, i);
        if (o == null) return 0;
        String person = OPEN.get(p.getUUID());
        int n = (int) Math.min(Math.min(times, StorySystem.count(p, o.item) / o.n), purse(p, person) / o.back);
        if (n < 1) return 0;
        StorySystem.take(p, o.item, n * o.n);
        today(p).putLong(person, today(p).getLong(person) + n * o.back);
        Marks.give(p, n * o.back);
        done(p, person);
        return n;
    }

    /** One extra weapon for things of this world, once, or what somebody outside the plan swaps. Returns how often. */
    public static int trade(ServerPlayer p, int i, int times) {
        String person = OPEN.getOrDefault(p.getUUID(), "");
        JsonArray swaps = swaps(person);
        int n = 0;
        if (!swaps.isEmpty()) {
            if (i < 0 || i >= swaps.size()) return 0;
            ItemStack pay = StorySystem.stack(swaps.get(i).getAsJsonArray().get(0).getAsString()), get = StorySystem.stack(swaps.get(i).getAsJsonArray().get(1).getAsString());
            if (pay.isEmpty() || get.isEmpty()) return 0;
            n = Math.min(Math.min(times, Math.max(1, get.getMaxStackSize() / get.getCount())), StorySystem.count(p, id(pay)) / pay.getCount());
            if (n < 1) return 0;
            StorySystem.take(p, id(pay), n * pay.getCount());
            Quests.bought(p, id(get), n * get.getCount());
            for (int k = 0; k < n; k++) StorySystem.give(p, get.copy());
        } else {
            List<Extras.Extra> all = Extras.at("trade", person);
            if (i < 0 || i >= all.size() || !Extras.trade(p, all.get(i).id())) return 0;
            n = 1;
        }
        done(p, person);
        return n;
    }

    private static String id(ItemStack s) {
        return BuiltInRegistries.ITEM.getKey(s.getItem()).toString();
    }

    private static void done(ServerPlayer p, String person) {
        p.playNotifySound(Sounds.get("sfx.coin"), SoundSource.PLAYERS, .6f, 1);
        Purse.tell(p, "sum");
        show(p, person);
    }

    private static void show(ServerPlayer p, String person) {
        JsonObject o = new JsonObject(), known = Content.get("npcs", person);
        if (person.indexOf('/') > 0) {
            String ns = person.substring(0, person.indexOf('/')), id = person.substring(ns.length() + 1);
            known = Content.objects(Design.world(ns), "people").stream().filter(x -> Content.str(x, "id", "").equals(id)).findFirst().orElse(null);
            o.addProperty("spends", purse(p, person));
        }
        o.addProperty("who", person);
        o.addProperty("name", known == null ? "" : Content.str(known, "name", ""));
        o.addProperty("job", known == null ? "" : Content.str(known, "job", ""));
        JsonArray rows = new JsonArray();
        List<Offer> all = offers(person);
        for (int i = 0; i < all.size(); i++) {
            Offer f = all.get(i);
            if (!there(f)) continue;
            JsonObject r = new JsonObject();
            r.addProperty("i", i);
            r.addProperty("item", f.item);
            r.addProperty("n", f.n);
            r.addProperty("price", f.price);
            r.addProperty("back", f.back);
            r.addProperty("left", left(p, person, f));
            r.addProperty("have", StorySystem.count(p, f.item));
            rows.add(r);
        }
        o.add("rows", rows);
        JsonArray trades = new JsonArray();
        List<Extras.Extra> extras = Extras.at("trade", person);
        for (int i = 0; i < extras.size(); i++) {
            Extras.Extra x = extras.get(i);
            if (!Extras.open(p, x.id())) continue;
            JsonObject r = new JsonObject();
            r.addProperty("i", i);
            r.addProperty("item", x.id());
            r.addProperty("says", x.says());
            r.addProperty("wants", String.join(" and ", x.wants().stream().map(c -> c.need() + " " + StorySystem.stack(c.item()).getHoverName().getString()).toList()));
            r.addProperty("once", true);
            r.addProperty("ready", x.wants().stream().allMatch(c -> StorySystem.count(p, c.item()) >= c.need()));
            trades.add(r);
        }
        JsonArray swaps = swaps(person);
        for (int i = 0; i < swaps.size(); i++) {
            String get = swaps.get(i).getAsJsonArray().get(1).getAsString();
            ItemStack pay = StorySystem.stack(swaps.get(i).getAsJsonArray().get(0).getAsString());
            if (pay.isEmpty() || StorySystem.stack(get).isEmpty()) continue;
            JsonObject r = new JsonObject();
            r.addProperty("i", i);
            r.addProperty("item", get);
            r.addProperty("wants", Marks.worth(pay) > 0 ? Marks.text((long) Marks.worth(pay) * pay.getCount()) : pay.getCount() + " " + pay.getHoverName().getString());
            r.addProperty("ready", StorySystem.count(p, id(pay)) >= pay.getCount());
            trades.add(r);
        }
        o.add("trades", trades);
        MoneyNet.send(p, "shop", o);
    }
}
