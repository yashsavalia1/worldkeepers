package dev.worldkeepers.test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.story.*;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;

import static dev.worldkeepers.core.Content.*;

/** Whatever a player loses, breaks off or does in the wrong order, the story can go on. */
public final class RescueTests implements FabricGameTest {
    private static final String KEY = "buried_sun:pump_key";
    private static final String TEST = """
            {'quests':[
              {'id':'zz:need','name':'Need','cat':'side','giver':'buried_sun:oda','why':'','steps':[{'id':'a','text':'a','goal':'have:buried_sun:pump_key'},{'id':'b','text':'b','goal':'signal:zz:never'}],'reward':[],'then':[]},
              {'id':'zz:give','name':'Give','cat':'world','giver':'buried_sun:oda','why':'','steps':[{'id':'a','text':'a','goal':'bring:buried_sun:pump_key*1>buried_sun:oda'}],'reward':[],'then':[]},
              {'id':'zz:pay','name':'Pay','cat':'world','giver':'buried_sun:oda','why':'','steps':[{'id':'a','text':'a','goal':'signal:zz:end'}],'reward':['minecraft:amethyst_shard*2'],'then':[]},
              {'id':'zz:left','name':'Left','cat':'world','giver':'zz:gone','why':'','steps':[{'id':'a','text':'a','goal':'talk:zz:gone'}],'reward':['minecraft:quartz*3'],'then':[]},
              {'id':'zz:hand','name':'Hand','cat':'world','giver':'buried_sun:oda','why':'','steps':[{'id':'a','text':'a','goal':'signal:zz:hand_a','done':['give:museum:nobodys_key*1','give:museum:opera_glasses*1','flag:zz:mark']},{'id':'b','text':'b','goal':'bring:museum:nobodys_key*1>buried_sun:oda'},{'id':'c','text':'c','goal':'signal:zz:never'}],'reward':[],'then':[]},
              {'id':'zz:seen','name':'Seen','cat':'world','giver':'buried_sun:oda','why':'','steps':[{'id':'a','text':'a','goal':'visit:zz:spot'}],'reward':[],'then':[]},
              {'id':'zz:pigs','name':'Pigs','cat':'world','giver':'buried_sun:oda','why':'','steps':[{'id':'a','text':'a','goal':'kill:minecraft:pig*3'}],'reward':[],'then':[]},
              {'id':'zz:hear','name':'Hear','cat':'world','giver':'zz:teller','why':'','steps':[{'id':'a','text':'a','goal':'talk:zz:teller'},{'id':'b','text':'b','goal':'talk:zz:round'}],'reward':[],'then':[]},
              {'id':'zz:moved','name':'Moved','cat':'world','giver':'borrowed_moon:ines','why':'','steps':[{'id':'a','text':'a','goal':'talk:borrowed_moon:ines'}],'reward':[],'then':[]}],
             'npcs':[{'id':'zz:teller','name':'Teller','job':'','voice':1,'idle':['Hm.'],'shop':[['minecraft:coal*2','minecraft:lantern*1']],'talk':[{'name':'','when':{},'text':['Sit.'],'ask':[{'text':'Go on.','do':[],'goto':'end','when':{}}]},{'name':'end','when':{},'text':['Here.'],'ask':[{'text':'Thanks.','do':['give:minecraft:clay*1'],'goto':null,'when':{}}]}]},
              {'id':'zz:round','name':'Round','job':'','voice':1,'idle':['Hm.'],'shop':[],'talk':[{'name':'','when':{},'text':['Ask.'],'ask':[{'text':'A?','do':[],'goto':'x','when':{}}]},{'name':'x','when':{},'text':['X.'],'ask':[{'text':'B?','do':[],'goto':'y','when':{}}]},{'name':'y','when':{},'text':['Y.'],'ask':[{'text':'A?','do':[],'goto':'x','when':{}}]}]},
              {'id':'zz:gone','name':'Gone','job':'','voice':1,'idle':['Hm.'],'shop':[],'talk':[{'name':'','when':{},'text':['Help.'],'ask':[{'text':'Yes','do':['start:zz:left'],'goto':null,'when':{}}]}]}],
             'votes':[
              {'id':'zz:gift','question':'?','keep':{'label':'K','what':'','pays':''},'free':{'label':'F','what':'','pays':''},'share':{'label':'S','what':'','pays':''},'fact':'zz:gift','do':{'keep':['give:minecraft:prismarine_shard*2']}},
              {'id':'zz:one','question':'?','keep':{'label':'K','what':'','pays':''},'free':{'label':'F','what':'','pays':''},'share':{'label':'S','what':'','pays':''},'fact':'zz:one','do':{}},
              {'id':'zz:three','question':'?','keep':{'label':'K','what':'','pays':''},'free':{'label':'F','what':'','pays':''},'share':{'label':'S','what':'','pays':''},'fact':'zz:three','do':{}},
              {'id':'zz:two','question':'?','keep':{'label':'K','what':'','pays':''},'free':{'label':'F','what':'','pays':''},'share':{'label':'S','what':'','pays':''},'fact':'zz:two','do':{}}]}""";

    @SuppressWarnings("unchecked")
    static void load() throws ReflectiveOperationException {
        var field = Content.class.getDeclaredField("INDEX");
        field.setAccessible(true);
        var index = (Map<String, Map<String, JsonObject>>) field.get(null);
        JsonParser.parseString(TEST).getAsJsonObject().entrySet().forEach(e -> e.getValue().getAsJsonArray().forEach(x -> index.get(e.getKey()).put(x.getAsJsonObject().get("id").getAsString(), x.getAsJsonObject())));
        StorySystem.index();
    }

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
    }

    private static int count(ServerPlayer p, String id) {
        return p.getInventory().countItem(item(id));
    }

    /** Other tests leave quests open in the one save of the test world. */
    private static void noQuests(ServerPlayer p) throws ReflectiveOperationException {
        Method of = Class.forName("dev.worldkeepers.story.Save").getDeclaredMethod("of", net.minecraft.server.MinecraftServer.class);
        of.setAccessible(true);
        Object save = of.invoke(null, p.server);
        for (String name : List.of("quests", "pending", "had")) {
            var f = save.getClass().getDeclaredField(name);
            f.setAccessible(true);
            if (f.get(save) instanceof Map<?, ?> m) m.clear();
            else ((java.util.Collection<?>) f.get(save)).clear();
        }
    }

    private static void second(ServerPlayer p) throws ReflectiveOperationException {
        Method m = Rescue.class.getDeclaredMethod("second", ServerPlayer.class);
        m.setAccessible(true);
        m.invoke(null, p);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rescue")
    public void lostThings(GameTestHelper t) throws ReflectiveOperationException {
        load();
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        noQuests(p);
        t.assertTrue(Rescue.lost(p).isEmpty(), "a new player has lost nothing");
        // It came without the help of the story, from a chest or the ground.
        p.getInventory().add(new ItemStack(item(KEY)));
        second(p);
        p.getInventory().clearContent();
        Quests.start(p, "zz:need");
        t.assertTrue(Rescue.lost(p).contains(KEY) && count(p, KEY) == 1, "the key comes back");
        t.assertTrue(!Rescue.lost(p).contains(KEY) && count(p, KEY) == 1, "but only one");
        p.getEnderChestInventory().setItem(0, p.getInventory().removeItem(p.getInventory().findSlotMatchingItem(new ItemStack(item(KEY))), 1));
        // It lies in the ender chest, the quest has seen it, so nothing is missing.
        t.assertTrue(!Rescue.lost(p).contains(KEY), "the ender chest counts");
        p.getEnderChestInventory().clearContent();
        // Handed over is not lost.
        StorySystem.give(p, StorySystem.stack(KEY));
        Quests.start(p, "zz:give");
        Talks.open(p, "buried_sun:oda", -1);
        Talks.close(p);
        t.assertTrue(Quests.state(p, "zz:give").equals("done") && count(p, KEY) == 0 && !Rescue.lost(p).contains(KEY), "what was handed over stays there");
        p.server.getPlayerList().remove(p);
        t.succeed();
    }

    /** The first player had the key and is gone. The second one can still finish. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "rescue2")
    public void otherBag(GameTestHelper t) throws ReflectiveOperationException {
        load();
        ServerPlayer a = t.makeMockServerPlayerInLevel(), b = t.makeMockServerPlayerInLevel();
        StorySystem.give(a, StorySystem.stack(KEY));
        a.server.getPlayerList().remove(a);
        Quests.start(b, "zz:need");
        b.server.overworld();
        if (!Quests.state(b, "zz:need").equals("step:b")) {
            Quests.track(b, "zz:need");
            List<String> said = Rescue.stuck(b);
            t.assertTrue(count(b, KEY) == 1 && Quests.state(b, "zz:need").equals("step:b"), "stuck gives the key: " + said);
        }
        b.server.getPlayerList().remove(b);
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rescue3")
    public void death(GameTestHelper t) throws ReflectiveOperationException {
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        p.getInventory().add(new ItemStack(item(KEY)));
        p.getInventory().add(new ItemStack(Items.DIRT, 5));
        p.getInventory().dropAll();
        t.assertTrue(count(p, KEY) == 0 && p.getInventory().isEmpty(), "the bag is empty while dead");
        t.assertTrue(t.getLevel().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(6)).stream().noneMatch(e -> e.getItem().is(item(KEY))), "the key does not lie on the ground");
        second(p);
        t.assertTrue(count(p, KEY) == 1 && count(p, "minecraft:dirt") == 0, "the key is back after death, the dirt is not");
        second(p);
        t.assertTrue(count(p, KEY) == 1, "once");
        p.server.getPlayerList().remove(p);
        t.succeed();
    }

    /** Whoever wakes up is told where their things lie. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "rescue3")
    public void theWayBack(GameTestHelper t) throws ReflectiveOperationException {
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        Method m = Rescue.class.getDeclaredMethod("fell", ServerPlayer.class);
        m.setAccessible(true);
        t.assertTrue(m.invoke(null, p).equals(""), "nobody fell");
        p.setLastDeathLocation(java.util.Optional.of(net.minecraft.core.GlobalPos.of(p.level().dimension(), p.blockPosition().offset(120, 0, 0))));
        String text = (String) m.invoke(null, p);
        t.assertTrue(text.contains("120 blocks east"), text);
        p.setLastDeathLocation(java.util.Optional.of(net.minecraft.core.GlobalPos.of(net.minecraft.world.level.Level.NETHER, p.blockPosition())));
        t.assertTrue(((String) m.invoke(null, p)).contains("another world"), (String) m.invoke(null, p));
        p.server.getPlayerList().remove(p);
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rescue4")
    public void fullBag(GameTestHelper t) {
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        // Otherwise a full bag swallows everything, as in creative mode.
        p.getAbilities().instabuild = false;
        for (int i = 0; i < 41; i++) p.getInventory().setItem(i, new ItemStack(Items.STONE_SWORD));
        StorySystem.give(p, StorySystem.stack(KEY));
        t.runAfterDelay(10, () -> {
            var drop = p.serverLevel().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(12)).stream().filter(e -> e.getItem().is(item(KEY))).findFirst();
            t.assertTrue(drop.isPresent(), "it lies at the feet");
            drop.get().discard();
            p.getInventory().setItem(3, ItemStack.EMPTY);
            t.assertTrue(Rescue.lost(p).contains(KEY) && count(p, KEY) == 1, "and even if it is gone, it comes back");
            p.server.getPlayerList().remove(p);
            t.succeed();
        });
    }

    /** The quest ends while this player lies dead. The share waits for the respawn. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "rescue8")
    public void deadAtTheEnd(GameTestHelper t) throws ReflectiveOperationException {
        load();
        ServerPlayer a = t.makeMockServerPlayerInLevel(), b = t.makeMockServerPlayerInLevel();
        b.setHealth(0);
        Quests.start(a, "zz:pay");
        Hooks.signal(a, "zz:end");
        t.assertTrue(Quests.state(a, "zz:pay").equals("done") && count(a, "minecraft:amethyst_shard") == 2 && count(b, "minecraft:amethyst_shard") == 0, "the living are paid, the dead wait");
        b.setHealth(20);
        t.runAfterDelay(30, () -> {
            t.assertTrue(count(b, "minecraft:amethyst_shard") == 2 && count(a, "minecraft:amethyst_shard") == 2, "paid once alive, and once only");
            a.server.getPlayerList().remove(a);
            b.server.getPlayerList().remove(b);
            t.succeed();
        });
    }

    /** One of two voters loses the connection after the other has picked. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "rescue9", timeoutTicks = 400)
    public void voterLeaves(GameTestHelper t) throws ReflectiveOperationException {
        load();
        ServerPlayer a = t.makeMockServerPlayerInLevel(), b = t.makeMockServerPlayerInLevel();
        Votes.open(a, "zz:three", List.of(a, b));
        Votes.pick(a, "free");
        b.server.getPlayerList().remove(b);
        t.runAfterDelay(260, () -> {
            t.assertTrue(Facts.get(a.server, "zz:three").equals("free"), "the pick of the one who stayed counts");
            a.server.getPlayerList().remove(a);
            t.succeed();
        });
    }

    /** Somebody puts a ballot away without an answer. The next question must still open. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "rescue5")
    public void openVote(GameTestHelper t) throws ReflectiveOperationException {
        load();
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        Votes.open(p, "zz:one", List.of(p));
        Votes.open(p, "zz:two", List.of(p));
        Votes.pick(p, "share");
        t.assertTrue(Facts.get(p.server, "zz:two").equals("share") && Facts.get(p.server, "zz:one").equals("unknown"), "the second vote was decided");
        Votes.open(p, "zz:one", List.of(p));
        Votes.pick(p, "keep");
        t.assertTrue(Facts.get(p.server, "zz:one").equals("keep"), "the first one can be asked again");
        p.server.getPlayerList().remove(p);
        t.succeed();
    }

    /** The only person with this errand has left for good. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "rescue6")
    public void leftBehind(GameTestHelper t) throws ReflectiveOperationException {
        load();
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        var changes = list(file("firstmark"), "changes");
        changes.add(JsonParser.parseString("{'when':{'zz:gone':'yes'},'ops':[{'op':'gone','npc':'zz:gone'}]}"));
        t.assertTrue(Quests.state(p, "zz:left").equals("new"), "not begun");
        Facts.set(p.server, "zz:gone", "yes");
        Quests.start(p, "zz:left");
        t.assertTrue(Quests.state(p, "zz:left").equals("done") && count(p, "minecraft:quartz") == 3, "a talk with somebody who left is no obstacle");
        changes.remove(changes.size() - 1);
        Facts.set(p.server, "zz:gone", null);
        p.server.getPlayerList().remove(p);
        t.succeed();
    }

    /** What only another answer would have brought can be bought after the end. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "rescue10")
    public void otherAnswers(GameTestHelper t) {
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        Facts.set(p.server, "empty_throne:ending", null);
        int before = list(get("npcs", "museum:lost_property"), "shop").size();
        Facts.set(p.server, "empty_throne:ending", "share");
        int after = list(get("npcs", "museum:lost_property"), "shop").size();
        Facts.set(p.server, "empty_throne:ending", null);
        t.assertTrue(after > before + 10 && list(get("npcs", "museum:lost_property"), "shop").size() == before, before + " trades before the end, " + after + " after it");
        p.server.getPlayerList().remove(p);
        t.succeed();
    }

    private static void share(ServerPlayer p) throws ReflectiveOperationException {
        Method m = Class.forName("dev.worldkeepers.story.Shares").getDeclaredMethod("check", ServerPlayer.class, boolean.class);
        m.setAccessible(true);
        m.invoke(null, p, true);
    }

    /** The first player gets the things of the story and is gone. The next ones get their own, once, and give back what was lent. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "rescue12")
    public void laterPlayers(GameTestHelper t) throws ReflectiveOperationException {
        load();
        String key = "museum:nobodys_key", glasses = "museum:opera_glasses";
        ServerPlayer a = t.makeMockServerPlayerInLevel();
        Quests.start(a, "zz:hand");
        Hooks.signal(a, "zz:hand_a");
        share(a);
        Votes.open(a, "zz:gift", List.of(a));
        Votes.pick(a, "keep");
        t.assertTrue(a.getInventory().countItem(Items.PRISMARINE_SHARD) == 2, "a vote pays who is there");
        t.assertTrue(count(a, key) == 1 && count(a, glasses) == 1 && Keeper.of(a).flag("zz:mark"), "the first player has one of each");
        a.server.getPlayerList().remove(a);
        ServerPlayer b = t.makeMockServerPlayerInLevel(), c = t.makeMockServerPlayerInLevel();
        for (int i = 0; i < 3; i++) for (ServerPlayer p : List.of(b, c)) share(p);
        for (ServerPlayer p : List.of(b, c)) t.assertTrue(count(p, key) == 1 && count(p, glasses) == 1 && Keeper.of(p).flag("zz:mark"), "later players get their own, and no doubles: " + count(p, key) + ", " + count(p, glasses));
        t.assertTrue(b.getInventory().countItem(Items.PRISMARINE_SHARD) == 2, "a vote pays who comes later, once");
        Talks.open(b, "buried_sun:oda", -1);
        Talks.close(b);
        t.assertTrue(Quests.state(b, "zz:hand").equals("step:c"), "the second one goes on alone: " + Quests.state(b, "zz:hand"));
        for (ServerPlayer p : List.of(b, c)) share(p);
        t.assertTrue(count(b, key) == 0 && count(c, key) == 0 && count(c, glasses) == 1, "the loan is over, the gift stays");
        for (ServerPlayer p : List.of(b, c)) p.server.getPlayerList().remove(p);
        t.succeed();
    }

    /** Talk about the end of a world does not hide a thing that a later quest needs. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "rescue16")
    public void mittenAfterTheVote(GameTestHelper t) throws ReflectiveOperationException {
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        noQuests(p);
        String hask = "seventh_expedition:ilse_hask", mitten = "seventh_expedition:orange_mitten";
        Facts.set(p.server, "seventh_expedition:resolution", "keep");
        String ending = str(Talks.open(p, hask, -1), "text", "");
        Quests.start(p, "links:mittens");
        t.assertTrue(!str(Talks.open(p, hask, -1), "text", "").equals(ending), "back to ordinary talk while the mitten is missing");
        var random = new java.util.Random(6);
        for (int i = 0; i < 300 && count(p, mitten) == 0; i++) {
            JsonObject page = Talks.open(p, hask, -1);
            for (int n = 0; n < 8 && page != null && !objects(page, "ask").isEmpty(); n++) page = Talks.answer(p, random.nextInt(objects(page, "ask").size()));
        }
        Talks.close(p);
        t.assertTrue(count(p, mitten) == 1, "the mitten can still be had");
        t.assertTrue(str(Talks.open(p, hask, -1), "text", "").equals(ending), "then the end is the news again");
        Talks.close(p);
        Facts.set(p.server, "seventh_expedition:resolution", null);
        p.server.getPlayerList().remove(p);
        t.succeed();
    }

    /** The journal shows the way to where somebody lives now, in the world they live in now. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "rescue18")
    public void movedAway(GameTestHelper t) throws ReflectiveOperationException {
        load();
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        Quests.start(p, "zz:moved");
        var here = t.absolutePos(new net.minecraft.core.BlockPos(1, 2, 1));
        dev.worldkeepers.mob.MobSystem.place(t.getLevel(), "borrowed_moon:ines", here);
        JsonObject step = step(p, "zz:moved");
        t.assertTrue(str(step, "pin", "").equals("firstmark:ines") && step.getAsJsonArray("at").get(0).getAsInt() == here.getX() && step.getAsJsonArray("at").get(2).getAsInt() == here.getZ(), "to the new home: " + step);
        dev.worldkeepers.mob.MobSystem.remove(p.server, "borrowed_moon:ines");
        step = step(p, "zz:moved");
        t.assertTrue(str(step, "pin", "").equals("borrowed_moon:ines"), "gone, so back to the mark: " + step);
        noQuests(p);
        p.server.getPlayerList().remove(p);
        t.succeed();
    }

    private static JsonObject step(ServerPlayer p, String quest) throws ReflectiveOperationException {
        Method m = Quests.class.getDeclaredMethod("journal", ServerPlayer.class);
        m.setAccessible(true);
        for (var q : (com.google.gson.JsonArray) m.invoke(null, p)) if (str(q.getAsJsonObject(), "id", "").equals(quest)) return objects(q.getAsJsonObject(), "steps").getFirst();
        return new JsonObject();
    }

    /** Escape in the middle of a talk leaves its step open. The end of the talk closes it, also when the pages go round in a circle. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "rescue17")
    public void talkToTheEnd(GameTestHelper t) throws ReflectiveOperationException {
        load();
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        String quest = "zz:hear";
        Quests.start(p, quest);
        Talks.open(p, "zz:teller", -1);
        Talks.close(p);
        t.assertTrue(Quests.state(p, quest).equals("step:a"), "Escape on the first page");
        Talks.open(p, "zz:teller", -1);
        Talks.answer(p, 0);
        Talks.close(p);
        t.assertTrue(Quests.state(p, quest).equals("step:a"), "Escape on the page that gives the thing");
        Talks.open(p, "zz:teller", -1);
        Talks.answer(p, 0);
        Talks.answer(p, 0);
        t.assertTrue(Quests.state(p, quest).equals("step:b") && p.getInventory().countItem(Items.CLAY) == 1, "to the end: " + Quests.state(p, quest));
        Talks.open(p, "zz:round", -1);
        Talks.answer(p, 0);
        Talks.close(p);
        t.assertTrue(Quests.state(p, quest).equals("step:b"), "half of the circle");
        Talks.open(p, "zz:round", -1);
        Talks.answer(p, 0);
        Talks.answer(p, 0);
        Talks.close(p);
        t.assertTrue(Quests.state(p, quest).equals("done"), "nothing new to hear: " + Quests.state(p, quest));
        p.server.getPlayerList().remove(p);
        t.succeed();
    }

    /** Two creatures in one tick are two, one creature that two players report is one. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "rescue15")
    public void sameTick(GameTestHelper t) throws ReflectiveOperationException {
        load();
        ServerPlayer a = t.makeMockServerPlayerInLevel(), b = t.makeMockServerPlayerInLevel();
        Quests.start(a, "zz:pigs");
        for (ServerPlayer p : List.of(a, b)) pig(t, p);
        Hooks.signal(a, "kill:minecraft:pig");
        t.assertTrue(Quests.state(a, "zz:pigs").equals("step:a"), "two so far");
        pig(t, a);
        t.assertTrue(Quests.state(a, "zz:pigs").equals("done"), "three: " + Quests.state(a, "zz:pigs"));
        for (ServerPlayer p : List.of(a, b)) p.server.getPlayerList().remove(p);
        t.succeed();
    }

    private static void pig(GameTestHelper t, ServerPlayer by) {
        t.spawn(net.minecraft.world.entity.EntityType.PIG, 1, 2, 1).hurt(t.getLevel().damageSources().playerAttack(by), 1000);
    }

    /** Standing in a town is no news, but a quest that begins later still knows about it. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "rescue13")
    public void visitBefore(GameTestHelper t) throws ReflectiveOperationException {
        load();
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        var dirty = StorySystem.class.getDeclaredField("dirty");
        dirty.setAccessible(true);
        Hooks.signal(p, "visit:zz:spot");
        dirty.set(null, false);
        Hooks.signal(p, "visit:zz:spot");
        t.assertTrue(!dirty.getBoolean(null), "nobody waits for it, so nothing is sent");
        Quests.start(p, "zz:seen");
        t.assertTrue(Quests.state(p, "zz:seen").equals("done"), "seen before the quest: " + Quests.state(p, "zz:seen"));
        p.server.getPlayerList().remove(p);
        t.succeed();
    }

    /** The bag is written when somebody leaves. The story has to be written with it. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "rescue14")
    public void leaveAndCrash(GameTestHelper t) throws ReflectiveOperationException {
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        Method of = Class.forName("dev.worldkeepers.story.Save").getDeclaredMethod("of", net.minecraft.server.MinecraftServer.class);
        of.setAccessible(true);
        var save = (net.minecraft.world.level.saveddata.SavedData) of.invoke(null, p.server);
        save.setDirty();
        net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.DISCONNECT.invoker().onPlayDisconnect(p.connection, p.server);
        p.server.getPlayerList().remove(p);
        t.runAfterDelay(3, () -> {
            t.assertTrue(!save.isDirty(), "the story is on disk");
            t.succeed();
        });
    }

    /** What is no quest can be followed too, and leaves the tracker when it is over. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "rescue11")
    public void fairIsOver(GameTestHelper t) throws ReflectiveOperationException {
        load();
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        Quests.start(p, "zz:need");
        boolean[] on = {true};
        JsonObject fair = JsonParser.parseString("{'id':'zz:fair','name':'Fair','state':'active','steps':[]}").getAsJsonObject();
        Quests.ALSO.add(o -> on[0] ? List.of(fair) : List.of());
        Method sync = StorySystem.class.getDeclaredMethod("sync", ServerPlayer.class);
        sync.setAccessible(true);
        Quests.track(p, "zz:fair");
        sync.invoke(null, p);
        t.assertTrue(Keeper.of(p).tag().getString("tracked").equals("zz:fair"), "a fair can be followed");
        on[0] = false;
        sync.invoke(null, p);
        Quests.ALSO.removeLast();
        t.assertTrue(!Keeper.of(p).tag().getString("tracked").equals("zz:fair"), "a fair that is over is not");
        t.assertTrue(!Talks.busy(p), "nobody talks");
        p.server.getPlayerList().remove(p);
        t.succeed();
    }

    /** Every open step of every quest gets an answer, and none of them throws. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "rescue7")
    public void stuckEverywhere(GameTestHelper t) throws ReflectiveOperationException {
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        t.assertTrue(!Rescue.stuck(p).isEmpty(), "an answer without any quest");
        int n = 0;
        for (String id : List.copyOf(all("quests").keySet())) {
            if (id.startsWith("zz:") || id.startsWith("test:") || !Quests.state(p, id).equals("new")) continue;
            Quests.start(p, id);
            if (!Quests.state(p, id).startsWith("step:")) continue;
            Quests.track(p, id);
            t.assertTrue(!Rescue.stuck(p).isEmpty() && !Rescue.stuck(p).isEmpty(), "an answer for " + id);
            n++;
        }
        t.assertTrue(n > 10, "only " + n + " quests were tried");
        noQuests(p);
        Keeper.of(p).tag().remove("tracked");
        p.server.getPlayerList().remove(p);
        t.succeed();
    }
}
