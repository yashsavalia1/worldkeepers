package dev.worldkeepers.test;

import com.google.gson.JsonObject;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.story.Papers;
import dev.worldkeepers.story.Quests;
import dev.worldkeepers.story.Rescue;
import dev.worldkeepers.story.StorySystem;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static dev.worldkeepers.core.Content.*;

/** Letters and quest things live in the journal: none is lost, none comes twice, and quests see them everywhere. */
public final class PapersTests implements FabricGameTest {
    private static final String LETTER = "firstmark:road_note", KEY = "buried_sun:pump_key", STAYS = "events:slip";

    private static Item item(String id) {
        return StorySystem.stack(id).getItem();
    }

    private static int bag(ServerPlayer p, String id) {
        return p.getInventory().countItem(item(id));
    }

    private static int page(ServerPlayer p, String id) {
        return Keeper.of(p).sub("papers").getCompound(id).getInt("n");
    }

    private static boolean at(ServerPlayer p, String id, int bag, int page) {
        return bag(p, id) == bag && page(p, id) == page && StorySystem.count(p, id) == bag + page;
    }

    private static String where(ServerPlayer p, String id) {
        return ": bag " + bag(p, id) + ", page " + page(p, id) + ", counted " + StorySystem.count(p, id);
    }

    private static void second(ServerPlayer p) throws ReflectiveOperationException {
        Method m = Rescue.class.getDeclaredMethod("second", ServerPlayer.class);
        m.setAccessible(true);
        m.invoke(null, p);
    }

    private static void fill(ServerPlayer p) {
        for (int i = 0; i < 36; i++) if (p.getInventory().getItem(i).isEmpty()) p.getInventory().setItem(i, new ItemStack(Items.DIRT, 64));
    }

    private static void leave(ServerPlayer... all) {
        for (ServerPlayer p : all) p.server.getPlayerList().remove(p);
    }

    /** A gift goes to the page at once, what is carried within a second. What is held, forged or crafted with stays. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "papers1")
    public void intoTheJournal(GameTestHelper t) throws ReflectiveOperationException {
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        StorySystem.give(p, StorySystem.stack(LETTER));
        t.assertTrue(at(p, LETTER, 0, 1), "a gift" + where(p, LETTER));
        // A bag of 0.2.8: a letter, a key three times, a thing to click with, and a renamed letter that is somebody's own.
        p.getInventory().setItem(5, StorySystem.stack(LETTER));
        p.getInventory().setItem(6, StorySystem.stack(KEY + "*3"));
        p.getInventory().setItem(7, StorySystem.stack(STAYS));
        ItemStack mine = StorySystem.stack("firstmark:small_letter");
        p.getInventory().setItem(8, mine);
        ItemStack named = StorySystem.stack(LETTER);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Mine"));
        p.getInventory().setItem(9, named);
        second(p);
        second(p);
        t.assertTrue(page(p, LETTER) == 2 && bag(p, LETTER) == 1, "the plain one moves, the renamed one stays" + where(p, LETTER));
        t.assertTrue(at(p, KEY, 0, 3), "three keys" + where(p, KEY));
        t.assertTrue(at(p, STAYS, 1, 0) && at(p, "firstmark:small_letter", 1, 0), "what is clicked with and what a shop takes stays in the bag");
        t.assertTrue(Papers.stacks(p).stream().mapToInt(ItemStack::getCount).sum() == 5, "copies of all five");
        leave(p);
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "papers2")
    public void fullBag(GameTestHelper t) throws ReflectiveOperationException {
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        fill(p);
        StorySystem.give(p, StorySystem.stack(LETTER));
        t.assertTrue(at(p, LETTER, 0, 1), "a full bag does not matter" + where(p, LETTER));
        ItemEntity mine = new ItemEntity(p.serverLevel(), p.getX(), p.getY(), p.getZ(), StorySystem.stack(KEY)), theirs = new ItemEntity(p.serverLevel(), p.getX(), p.getY(), p.getZ(), StorySystem.stack(KEY));
        theirs.setTarget(UUID.randomUUID());
        for (ItemEntity e : List.of(mine, theirs)) {
            e.setNoPickUpDelay();
            p.serverLevel().addFreshEntity(e);
        }
        second(p);
        second(p);
        t.assertTrue(at(p, KEY, 0, 1) && mine.isRemoved() && !theirs.isRemoved(), "one from the ground, the other belongs to somebody else" + where(p, KEY));
        theirs.discard();
        // The button does nothing while there is no room.
        Papers.move(p, KEY);
        t.assertTrue(at(p, KEY, 0, 1), "no room, so it stays in the journal" + where(p, KEY));
        leave(p);
        t.succeed();
    }

    /** Taken into the bag it stays there until it is put back, whatever else comes. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "papers3")
    public void outAndBack(GameTestHelper t) throws ReflectiveOperationException {
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        StorySystem.give(p, StorySystem.stack(KEY + "*2"));
        Papers.move(p, KEY);
        second(p);
        t.assertTrue(at(p, KEY, 2, 0), "out" + where(p, KEY));
        StorySystem.give(p, StorySystem.stack(KEY));
        second(p);
        t.assertTrue(at(p, KEY, 3, 0), "a new one goes to the others" + where(p, KEY));
        Papers.move(p, KEY);
        Papers.move(p, "firstmark:never_heard_of");
        Papers.move(p, "worldkeepers:coin");
        second(p);
        t.assertTrue(at(p, KEY, 0, 3), "back" + where(p, KEY));
        // Out again, and the last one handed over: the next one starts on the page.
        Papers.move(p, KEY);
        StorySystem.take(p, KEY, 3);
        t.assertTrue(at(p, KEY, 0, 0) && !Keeper.of(p).sub("papers").contains(KEY), "all given away" + where(p, KEY));
        StorySystem.give(p, StorySystem.stack(KEY));
        t.assertTrue(at(p, KEY, 0, 1), "on the page again" + where(p, KEY));
        // Taking from both places at once.
        p.getInventory().setItem(3, StorySystem.stack(KEY + "*2"));
        StorySystem.take(p, KEY, 2);
        t.assertTrue(StorySystem.count(p, KEY) == 1, "two of three" + where(p, KEY));
        StorySystem.take(p, KEY, 0);
        StorySystem.take(p, KEY, 5);
        t.assertTrue(StorySystem.count(p, KEY) == 0, "never less than none" + where(p, KEY));
        leave(p);
        t.succeed();
    }

    /** Death: the page is kept, and so is what was taken out of it. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "papers4")
    public void death(GameTestHelper t) throws ReflectiveOperationException {
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        StorySystem.give(p, StorySystem.stack(LETTER));
        StorySystem.give(p, StorySystem.stack(KEY + "*2"));
        Papers.move(p, KEY);
        // This one was not swept up yet.
        p.getInventory().setItem(20, StorySystem.stack(LETTER));
        p.setHealth(0);
        p.getInventory().dropAll();
        StorySystem.give(p, StorySystem.stack("workshop:postcard"));
        second(p);
        ServerPlayer now = p.server.getPlayerList().respawn(p, false, Entity.RemovalReason.KILLED);
        second(now);
        second(now);
        t.assertTrue(at(now, LETTER, 0, 2), "letters" + where(now, LETTER));
        t.assertTrue(at(now, KEY, 2, 0), "what was out is in the bag again" + where(now, KEY));
        t.assertTrue(at(now, "workshop:postcard", 0, 1), "a gift for the dead" + where(now, "workshop:postcard"));
        t.assertTrue(now.serverLevel().getEntitiesOfClass(ItemEntity.class, now.getBoundingBox().inflate(16), e -> e.getItem().is(item(KEY)) || e.getItem().is(item(LETTER))).isEmpty(), "nothing lies about twice");
        leave(now);
        t.succeed();
    }

    /** Leaving in the middle and coming back, from the file of the player. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "papers5")
    public void comeBack(GameTestHelper t) throws ReflectiveOperationException {
        ServerPlayer p = t.makeMockServerPlayerInLevel(), q = t.makeMockServerPlayerInLevel();
        StorySystem.give(p, StorySystem.stack(LETTER));
        StorySystem.give(p, StorySystem.stack(KEY + "*2"));
        Papers.move(p, KEY);
        p.getInventory().setItem(12, StorySystem.stack("workshop:postcard"));
        CompoundTag file = p.saveWithoutId(new CompoundTag());
        file.remove("UUID");
        q.load(file);
        second(q);
        t.assertTrue(at(q, LETTER, 0, 1) && at(q, KEY, 2, 0) && at(q, "workshop:postcard", 0, 1), "after coming back" + where(q, LETTER) + where(q, KEY) + where(q, "workshop:postcard"));
        // 0.2.8 knew no page: things in the bag and things kept over a death.
        CompoundTag kept = file.copy(), keeper = Keeper.of(q).tag();
        keeper.remove("papers");
        q.getInventory().clearContent();
        q.getInventory().setItem(0, StorySystem.stack(KEY));
        var list = new net.minecraft.nbt.ListTag();
        list.add(StorySystem.stack(LETTER).save(q.registryAccess()));
        keeper.put("kept", list);
        second(q);
        second(q);
        t.assertTrue(at(q, KEY, 0, 1) && at(q, LETTER, 0, 1), "an old save" + where(q, KEY) + where(q, LETTER));
        leave(p, q);
        t.succeed();
    }

    /** Two players, each with a page. A quest counts both and takes only from whoever hands over. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "papers6")
    public void quests(GameTestHelper t) throws ReflectiveOperationException {
        RescueTests.load();
        ServerPlayer a = t.makeMockServerPlayerInLevel(), b = t.makeMockServerPlayerInLevel();
        Method of = Class.forName("dev.worldkeepers.story.Save").getDeclaredMethod("of", net.minecraft.server.MinecraftServer.class);
        of.setAccessible(true);
        Object save = of.invoke(null, a.server);
        for (String name : List.of("quests", "pending", "had")) {
            var f = save.getClass().getDeclaredField(name);
            f.setAccessible(true);
            if (f.get(save) instanceof java.util.Map<?, ?> m) m.clear();
            else ((java.util.Collection<?>) f.get(save)).clear();
        }
        StorySystem.give(a, StorySystem.stack(KEY));
        StorySystem.give(b, StorySystem.stack(KEY));
        JsonObject when = new JsonObject();
        when.addProperty("item:" + KEY, 1);
        t.assertTrue(Facts.test(when, a) && Facts.test(when, b), "a condition sees the page");
        Quests.start(a, "zz:need");
        t.assertTrue(Quests.state(a, "zz:need").equals("step:b"), "to have it is enough: " + Quests.state(a, "zz:need"));
        Quests.start(a, "zz:give");
        dev.worldkeepers.story.Talks.open(b, "buried_sun:oda", -1);
        dev.worldkeepers.story.Talks.close(b);
        t.assertTrue(Quests.state(a, "zz:give").equals("done") && at(b, KEY, 0, 0) && at(a, KEY, 0, 1), "handed over by one, the other keeps theirs" + where(a, KEY) + where(b, KEY));
        Hooks.run(a, List.of("take:" + KEY + "*1"));
        t.assertTrue(at(a, KEY, 0, 0), "take: sees the page" + where(a, KEY));
        leave(a, b);
        t.succeed();
    }

    /** No thing may go to the page that a recipe, a shop, a click or the code of a world wants to find in the bag. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "papers7")
    public void whatGoes(GameTestHelper t) throws IOException {
        List<String> papers = all("items").keySet().stream().filter(Papers::is).toList();
        t.assertTrue(papers.size() > 100, "there are " + papers.size());
        for (String id : papers) t.assertTrue(str(get("items", id), "use", "").isEmpty() && BuiltInRegistries.ITEM.containsKey(net.minecraft.resources.ResourceLocation.parse(id)), id);
        each("recipes", (ns, r) -> strings(r, "in").forEach(s -> t.assertTrue(!Papers.is(s.replaceFirst("\\*.*", "")), "a recipe needs " + s)));
        Pattern name = Pattern.compile("\"(?:[a-z_]+:)?([a-z_0-9]+)\"");
        try (var files = Files.walk(Path.of("../../src/main/java/dev/worldkeepers"))) {
            for (Path f : (Iterable<Path>) files.filter(x -> x.toString().endsWith(".java"))::iterator) for (String line : Files.readAllLines(f)) {
                if (!line.contains("getInventory()") && !line.contains("getMainHandItem()") && !line.contains("getItemInHand(")) continue;
                for (Matcher m = name.matcher(line); m.find(); ) for (String id : papers) t.assertTrue(!id.endsWith(":" + m.group(1)), f.getFileName() + " looks for " + id + " in the bag: " + line.trim());
            }
        }
        t.succeed();
    }
}
