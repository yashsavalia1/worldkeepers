package dev.worldkeepers.story;

import com.google.gson.JsonObject;
import dev.worldkeepers.boss.Bosses;
import dev.worldkeepers.core.Design;
import dev.worldkeepers.mob.MobData;
import dev.worldkeepers.storage.Backpack;
import dev.worldkeepers.storage.Storage;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static dev.worldkeepers.core.Content.*;

final class Summons {
    private static final Set<String> ITEMS = new HashSet<>();

    private Summons() {}

    static void index() {
        ITEMS.clear();
        for (String ns : Design.section("worlds").keySet()) for (JsonObject i : objects(Design.world(ns), "items")) {
            if (!str(i, "type", "").equals("summon")) continue;
            String item = str(i, "id", "");
            ITEMS.add(item);
            Quests.WANTED.add("got:" + item);
        }
    }

    static void signal(ServerPlayer p, String key) {
        if (key.startsWith("summon:")) {
            Save save = Save.of(p.server);
            save.own(p).seen.put("ready:" + key.substring(7), 0);
            save.setDirty();
            StorySystem.dirty();
        } else if (key.startsWith("got:") && ITEMS.contains(key.substring(4))) remember(p, key.substring(4));
    }

    private static void remember(ServerPlayer p, String item) {
        Save save = Save.of(p.server);
        String key = "ready:" + item.substring(0, item.indexOf(':'));
        if (save.own(p).seen.getOrDefault(key, 0) == 1) return;
        save.own(p).seen.put(key, 1);
        save.setDirty();
    }

    static void look(ServerPlayer p, List<ItemStack> bag) {
        for (ItemStack stack : bag) {
            notice(p, stack);
            if (Storage.loaded("travelersbackpack")) for (ItemStack in : Backpack.contents(stack)) notice(p, in);
        }
        if (Storage.loaded("travelersbackpack")) for (ItemStack in : Backpack.contents(Backpack.worn(p))) notice(p, in);
        var chest = p.getEnderChestInventory();
        for (int i = 0; i < chest.getContainerSize(); i++) notice(p, chest.getItem(i));
    }

    private static void notice(ServerPlayer p, ItemStack stack) {
        if (stack.isEmpty()) return;
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        if (!ITEMS.contains(id)) return;
        remember(p, id);
        Quests.raise(p, "got:" + id, 1);
    }

    static boolean here(ServerPlayer p, Bosses.Boss boss) {
        return MobData.of(p.server).called(boss.mobs().getFirst());
    }

    static boolean ready(ServerPlayer p, Bosses.Boss boss) {
        String item = strings(boss.json(), "need").getFirst();
        Save.Book book = Save.of(p.server).own(p);
        if (book.seen.getOrDefault("ready:" + boss.ns(), Quests.value(book, null, "", "got:" + item)) > 0) return true;
        var type = boss.summon().getItem();
        for (ServerPlayer other : p.server.getPlayerList().getPlayers()) {
            if (other.getEnderChestInventory().countItem(type) > 0
                    || Storage.loaded("travelersbackpack") && Backpack.contents(Backpack.worn(other)).stream().anyMatch(in -> in.is(type))
                    || StorySystem.bag(other).stream().anyMatch(stack ->
                    stack.is(type) || Storage.loaded("travelersbackpack") && Backpack.contents(stack).stream().anyMatch(in -> in.is(type)))) {
                remember(other, item);
                return true;
            }
        }
        return false;
    }

    static String text(ServerPlayer p, JsonObject step) {
        String goal = str(step, "goal", "");
        String text = str(step, "text", "");
        if (!goal.startsWith("signal:won:")) return text;
        Bosses.Boss boss = Bosses.of(goal.substring("signal:won:".length()));
        if (boss == null || !boss.last()) return text;
        if (here(p, boss)) return "Beat " + Quests.low(boss.name()) + ".";
        if (ready(p, boss)) return text;
        String name = Design.name(strings(boss.json(), "need").getFirst());
        return "Craft " + (name.startsWith("The ") ? Quests.low(name) : "the " + name) + ".";
    }
}
