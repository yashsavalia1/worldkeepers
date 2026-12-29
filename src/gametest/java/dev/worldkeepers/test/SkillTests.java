package dev.worldkeepers.test;

import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Design;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.skills.Helper;
import dev.worldkeepers.skills.SkillProbe;
import dev.worldkeepers.skills.SkillSystem;
import dev.worldkeepers.skills.Tree;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.effect.MobEffectInstance;

import java.util.Map;
import java.util.List;

public final class SkillTests implements FabricGameTest {
    private static ServerPlayer player(GameTestHelper t, String clazz) {
        for (int x = 0; x < 8; x++) for (int z = 0; z < 8; z++) t.setBlock(x, 1, z, Blocks.STONE);
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        Vec3 at = t.absoluteVec(new Vec3(4, 2, 2));
        p.teleportTo(t.getLevel(), at.x, at.y, at.z, 0, 0);
        p.getAbilities().invulnerable = false;
        SkillProbe.choose(p, clazz);
        // The class put its own weapon there.
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        return p;
    }

    private static Mob husk(GameTestHelper t, int x, int z) {
        Mob m = t.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(x, 2, z));
        m.setPersistenceRequired();
        return m;
    }

    /** Everything, whatever it costs. */
    private static void all(ServerPlayer p) {
        CompoundTag tree = Keeper.of(p).sub("tree");
        Tree.of(Keeper.of(p).tag()).all().forEach(n -> tree.putBoolean(n.id(), true));
        SkillProbe.refresh(p);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void budget(GameTestHelper t) {
        t.assertTrue(Tree.START + Tree.SOURCES.values().stream().mapToInt(i -> i).sum() == 100, "100 points in all, are " + Tree.SOURCES);
        t.assertTrue(Tree.CLASSES.size() == 6, "six classes");
        for (Tree.Clazz c : Tree.CLASSES.values()) {
            t.assertTrue(c.all().stream().mapToInt(Tree.Node::cost).sum() == 160, c.id() + " costs 160");
            // Each branch alone can be finished with 51 points, and never two.
            for (Tree.Branch b : c.branches()) {
                CompoundTag k = new CompoundTag();
                k.putString("class", c.id());
                k.putInt("level", 40);
                CompoundTag points = new CompoundTag();
                Tree.SOURCES.forEach(points::putInt);
                k.put("points", points);
                k.put("tree", new CompoundTag());
                for (Tree.Node n : c.all()) {
                    if (!n.id().equals("basic") && !n.branch().equals(b.id())) continue;
                    t.assertTrue(Tree.why(k, n.id()) == null, n.id() + ": " + Tree.why(k, n.id()));
                    k.getCompound("tree").putBoolean(n.id(), true);
                }
                t.assertTrue(Tree.spent(k) == 51, b.id() + " costs " + Tree.spent(k));
                t.assertTrue(Tree.free(k) < 50, "a second final technique is out of reach");
                t.assertFalse(Tree.loose(k, "basic"), "nothing hangs in the air");
            }
        }
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void pointsAndClassChange(GameTestHelper t) {
        ServerPlayer p = player(t, "swordsman");
        CompoundTag k = Keeper.of(p).tag();
        for (int i = 0; i < 2; i++) {
            Hooks.signal(p, "won:firstmark/cellar");
            Hooks.signal(p, "won:firstmark/giants_rest");
            SkillSystem.addPoint(p, "story", "old");
        }
        t.assertTrue(Tree.points(k, "dungeon") == 1 && Tree.points(k, "final") == 1 && Tree.points(k, "story") == 0, "a dungeon and a final boss give one point each, once");
        SkillSystem.addXp(p, 1_000_000);
        t.assertTrue(Keeper.of(p).level() == 40 && p.getMaxHealth() == 40, "level 40 has 20 hearts, is " + p.getMaxHealth());
        int before = Tree.free(k);
        t.assertTrue(SkillProbe.buy(p, "basic") && SkillProbe.buy(p, "perfect_parry") && !SkillProbe.buy(p, "riposte"), "order of the tree");
        t.assertTrue(Tree.free(k) == before - 4, "paid");
        SkillProbe.choose(p, "mage");
        t.assertTrue(Tree.free(Keeper.of(p).tag()) == before && Tree.spent(Keeper.of(p).tag()) == 0, "points come back");
        SkillProbe.leave(p);
        t.succeed();
    }

    /** Somebody who does all quests and gets the little rest of each world has the levels and points of docs/progression.md. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "points")
    public void wayThroughTheWorlds(GameTestHelper t) {
        ServerPlayer p = player(t, "swordsman");
        CompoundTag k = Keeper.of(p).tag();
        int[] level = {5, 9, 13, 16, 19, 22, 25, 28, 31, 35, 40}, points = {12, 21, 30, 38, 46, 54, 62, 70, 78, 87, 100};
        var order = List.copyOf(Content.obj(Design.section("numbers"), "xp").keySet());
        t.assertTrue(order.size() == 11, "eleven worlds");
        for (int i = 0; i < 11; i++) {
            String ns = order.get(i);
            var world = Design.world(ns);
            double had = 0;
            for (var q : Content.objects(world, "quests")) {
                had += Content.num(q, "xp", 0);
                for (int twice = 0; twice < 2; twice++) SkillSystem.quest(p, ns, Content.str(q, "id", ""));
            }
            CompoundTag before = k.copy();
            for (var o : Content.objects(world, "places")) {
                Hooks.signal(p, "place:" + ns + "/" + Content.str(o, "id", ""));
                if (!Content.str(o, "boss", "").isEmpty()) Hooks.signal(p, "won:" + ns + "/" + Content.str(o, "id", ""));
            }
            double rest = Content.num(Content.obj(Design.section("numbers"), "xp"), ns, 0) - had, got = xp(k) - xp(before);
            t.assertTrue(got > rest * .3 && got < rest, ns + ": places and bosses give a part of the rest, " + got + " of " + rest);
            SkillSystem.addXp(p, rest - got);
            t.assertTrue(Keeper.of(p).level() == level[i] && Tree.total(k) == points[i], ns + ": level " + Keeper.of(p).level() + " with " + Tree.total(k) + " points");
        }
        t.assertTrue(Tree.left(k) == 0, "nothing left to get");
        t.assertTrue(Tree.ABILITIES.keySet().stream().allMatch(a -> Keeper.of(p).flag("ability_" + a)), "the class trials teach every ability");
        SkillProbe.leave(p);
        t.succeed();
    }

    private static int trial(ServerPlayer p, String ns) {
        return Keeper.of(p).sub("trials").getInt(ns);
    }

    /** The first trial counts the first skill of the mage, each enemy once. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200, batch = "points")
    public void mageTrial(GameTestHelper t) {
        ServerPlayer p = player(t, "mage");
        SkillProbe.give(p, "basic", "spark_frost_flame");
        t.runAfterDelay(SAFE, () -> {
            Mob m = husk(t, 4, 6);
            m.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
            m.setHealth(100);
            p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, m.getEyePosition());
            SkillProbe.trial(p, "firstmark");
            t.assertTrue(SkillProbe.cast(p, "spark_frost_flame", true), "cast");
            t.runAfterDelay(40, () -> {
                t.assertTrue(trial(p, "firstmark") == 1, "one enemy met Spark, Frost, Flame: " + trial(p, "firstmark"));
                CombatTests.leave(p);
                t.succeed();
            });
        });
    }

    /** The small spell, pressed like the key: what it takes from somebody untouched, and from the same one after a plain hit. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 900, batch = "points")
    public void smallSpellsHurt(GameTestHelper t) {
        ServerPlayer p = player(t, "mage");
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, dev.worldkeepers.story.StorySystem.stack("firstmark:set_staff"));
        SkillProbe.give(p, "basic", "mastery1", "mastery2", "spark_frost_flame");
        String[] who = {"minecraft:husk", "minecraft:enderman", "minecraft:cow", "minecraft:wolf", "firstmark:rutback", "firstmark:reed_heron", "museum:label_moth", "museum:not_yet", "museum:picture_dog", "museum:house_cat"};
        List<String> bad = new java.util.ArrayList<>();
        // Tests stand in a box of barriers: the lane goes straight up through its lid.
        for (int y = 2; y < 24; y++) for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) t.getLevel().setBlockAndUpdate(p.blockPosition().offset(x, y, z), Blocks.AIR.defaultBlockState());
        for (int i = 0; i < who.length; i++) {
            String id = who[i];
            int d = i % 2 == 0 ? 8 : 17;
            t.runAfterDelay(SAFE + i * 60L, () -> {
                var type = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getOptional(net.minecraft.resources.ResourceLocation.parse(id)).orElse(null);
                if (type == null) {
                    System.out.println("SPELL " + id + " is no creature");
                    return;
                }
                Vec3 at = p.position().add(0, d, .5);
                Mob m = (Mob) type.create(t.getLevel());
                m.setNoAi(true);
                m.setNoGravity(true);
                m.moveTo(at.x, at.y, at.z, 180, 0);
                t.getLevel().addFreshEntity(m);
                m.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
                m.setHealth(100);
                p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, m.getBoundingBox().getCenter());
                SkillProbe.press(p, "spark_frost_flame", true);
                float first = 100 - m.getHealth();
                boolean seen = p.hasLineOfSight(m);
                t.runAfterDelay(28, () -> {
                    m.hurt(p.damageSources().playerAttack(p), 1);
                    float before = m.getHealth();
                    SkillProbe.press(p, "spark_frost_flame", true);
                    String line = id + " " + d + " blocks: untouched " + first + ", after a hit " + (before - m.getHealth()) + (seen ? "" : " HIDDEN");
                    System.out.println("SPELL " + line);
                    if (first < 2) bad.add(line);
                    m.discard();
                });
            });
        }
        t.runAfterDelay(SAFE + 60L * who.length + 10, () -> {
            CombatTests.leave(p);
            t.assertTrue(bad.isEmpty(), "the first cast does nothing: " + bad);
            t.succeed();
        });
    }

    /** What counts in the class trials, with a real slam of the Guardian. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200, batch = "points")
    public void classTrials(GameTestHelper t) {
        Map<Integer, String> words = Map.of(5, "five", 8, "eight", 10, "ten", 12, "twelve");
        dev.worldkeepers.skills.Trials.NEED.forEach((ns, n) -> {
            String id = dev.worldkeepers.skills.Trials.quest(ns);
            var q = Content.objects(Design.world(ns), "quests").stream().filter(o -> id.equals(ns + ":" + Content.str(o, "id", ""))).findFirst().orElseThrow();
            t.assertTrue(q.toString().toLowerCase().matches(".*\\b(" + words.get(n) + "|" + n + ")\\b.*"), id + " asks for " + n);
        });
        ServerPlayer p = player(t, "guardian");
        SkillProbe.give(p, "basic", "stagger", "charge");
        List<String> heard = new java.util.ArrayList<>();
        Hooks.onSignal((who, id, n) -> {
            if (who == p && id.startsWith("trial:")) heard.add(id);
        });
        t.runAfterDelay(SAFE, () -> {
            Runnable slam = () -> t.assertTrue(SkillProbe.cast(p, "stagger", true), "slam");
            List<Mob> ten = new java.util.ArrayList<>();
            for (int i = 0; i < 10; i++) ten.add(husk(t, 4, 4));
            ten.forEach(m -> {
                m.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
                m.setHealth(100);
            });
            SkillProbe.trial(p, "firstmark");
            slam.run();
            t.assertTrue(trial(p, "firstmark") == 10 && heard.equals(List.of("trial:firstmark")), "ten enemies met the first skill: " + trial(p, "firstmark") + " " + heard);
            SkillProbe.trial(p, "bone_orchard");
            ten.getFirst().setHealth(20);
            ten.getFirst().invulnerableTime = 0;
            ten.getFirst().hurt(p.damageSources().playerAttack(p), 1);
            ten.subList(0, 3).forEach(m -> m.setHealth(1));
            slam.run();
            t.assertTrue(trial(p, "bone_orchard") == 2, "a plain blow spoils one of three: " + trial(p, "bone_orchard"));
            SkillProbe.trial(p, "empty_throne");
            ten.subList(3, 6).forEach(m -> m.setHealth(1));
            slam.run();
            t.assertTrue(trial(p, "empty_throne") == 1, "the same skill twice counts once: " + trial(p, "empty_throne"));
            SkillProbe.trial(p, "false_heaven");
            Keeper.of(p).sub("trials").putInt("false_heaven", 4);
            p.invulnerableTime = 0;
            // The slam made the others stagger, and whoever staggers cannot hurt.
            p.hurt(p.damageSources().mobAttack(husk(t, 1, 1)), 3);
            t.assertTrue(trial(p, "false_heaven") == 0, "being hit starts it again: " + trial(p, "false_heaven"));
            ten.forEach(net.minecraft.world.entity.Entity::discard);
            SkillProbe.leave(p);
            t.succeed();
        });
    }

    /** The whole way: the quest is taken, the skill counts, the quest ends and pays the point and the ability. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 260, batch = "trial")
    public void trialFromQuestToPoint(GameTestHelper t) {
        ServerPlayer p = player(t, "guardian");
        SkillProbe.give(p, "basic", "stagger");
        String id = dev.worldkeepers.skills.Trials.quest("firstmark");
        var quest = Content.get("quests", id);
        // Nothing has to come first, and nobody else is asked.
        var after = quest.remove("after");
        var own = quest.get("own");
        quest.addProperty("own", true);
        dev.worldkeepers.story.Quests.start(p, id);
        String open = dev.worldkeepers.story.Quests.state(p, id);
        List<Mob> ten = new java.util.ArrayList<>();
        t.runAfterDelay(SAFE, () -> {
            for (int i = 0; i < 10; i++) ten.add(husk(t, 4, 4));
            t.assertTrue(SkillProbe.cast(p, "stagger", true), "slam");
        });
        t.runAfterDelay(SAFE + 40, () -> {
            String now = dev.worldkeepers.story.Quests.state(p, id);
            CompoundTag k = Keeper.of(p).tag();
            int got = Tree.points(k, "class");
            if (after != null) quest.add("after", after);
            if (own == null) quest.remove("own");
            else quest.add("own", own);
            ten.forEach(net.minecraft.world.entity.Entity::discard);
            SkillProbe.leave(p);
            t.assertTrue(open.equals("step:1") && now.equals("done"), "the quest went from " + open + " to " + now + ", counted " + trial(p, "firstmark"));
            t.assertTrue(got == 1 && Keeper.of(p).flag("ability_ask_the_way"), "one point and the ability, got " + got);
            t.succeed();
        });
    }

    private static double xp(CompoundTag k) {
        double all = k.getDouble("xp");
        for (int l = 1; l < k.getInt("level"); l++) all += Tree.xpFor(l);
        return all;
    }

    /** The first 60 ticks a new player cannot be hurt at all. */
    private static final int SAFE = 65;

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 250)
    public void parry(GameTestHelper t) {
        ServerPlayer p = player(t, "swordsman");
        Mob m = husk(t, 4, 4);
        SkillProbe.give(p, "basic", "perfect_parry", "riposte");
        t.runAfterDelay(SAFE, () -> {
            float health = p.getHealth();
            t.assertTrue(SkillProbe.cast(p, "perfect_parry", true), "cast");
            p.hurt(p.damageSources().mobAttack(m), 6);
            t.assertTrue(p.getHealth() == health, "parried, lost " + (health - p.getHealth()));
            t.assertTrue(SkillProbe.dazed(m), "attacker staggers");
        });
        t.runAfterDelay(SAFE + 15, () -> {
            float health = p.getHealth();
            p.hurt(p.damageSources().mobAttack(m), 6);
            t.assertTrue(p.getHealth() == health, "a staggering enemy cannot hurt");
        });
        t.runAfterDelay(SAFE + 70, () -> {
            float health = p.getHealth();
            p.hurt(p.damageSources().mobAttack(m), 6);
            t.assertTrue(p.getHealth() < health, "without a parry it hurts");
            SkillProbe.leave(p);
            t.succeed();
        });
    }

    private static void everything(GameTestHelper t, String clazz) {
        ServerPlayer p = player(t, clazz);
        all(p);
        Mob a = husk(t, 4, 5), b = husk(t, 5, 5), c = husk(t, 3, 6);
        for (Mob m : List.of(a, b, c)) {
            m.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(140);
            m.setHealth(140);
        }
        // Three circles, a pet, a trap and a knife have to be there before the last techniques.
        List<String> order = new java.util.ArrayList<>(List.of("circle", "circle", "circle", "spark_frost_flame", "spark_frost_flame", "snare", "totem", "call", "pin"));
        order.removeIf(id -> !Tree.CLASSES.get(clazz).nodes().containsKey(id));
        Tree.CLASSES.get(clazz).all().stream().filter(Tree.Node::active).map(Tree.Node::id).forEach(order::add);
        boolean[] hurt = new boolean[1];
        for (int i = 0; i < order.size(); i++) {
            String id = order.get(i);
            t.runAfterDelay(SAFE + i * 12L, () -> {
                // Techniques throw them about. The next one needs somebody in front of the player.
                for (int n = 0; n < 3; n++) {
                    Mob m = List.of(a, b, c).get(n);
                    hurt[0] |= m.getHealth() < 140;
                    m.setHealth(140);
                    m.setDeltaMovement(Vec3.ZERO);
                    Vec3 v = t.absoluteVec(new Vec3(3.5 + n * .8, 2, 5.5));
                    m.teleportTo(v.x, v.y, v.z);
                }
                p.setHealth(p.getMaxHealth());
                Vec3 at = t.absoluteVec(new Vec3(4, 2, 2));
                p.teleportTo(t.getLevel(), at.x, at.y, at.z, 0, 0);
                if (id.equals("places")) {
                    // A helper thrown against the wall leaves the player no room there, and the technique rightly refuses.
                    var helpers = t.getLevel().getEntitiesOfClass(Helper.class, p.getBoundingBox().inflate(40), h -> p.getUUID().equals(h.getOwnerUUID()));
                    t.assertTrue(!helpers.isEmpty(), "somebody to trade places with");
                    for (int n = 0; n < helpers.size(); n++) {
                        Vec3 v = t.absoluteVec(new Vec3(2.5 + n % 3 * 1.5, 2, 3.8));
                        helpers.get(n).setDeltaMovement(Vec3.ZERO);
                        helpers.get(n).teleportTo(v.x, v.y, v.z);
                    }
                }
                t.assertTrue(SkillProbe.cast(p, id, true), id + " can be cast");
                SkillProbe.arrow(p, a);
                p.attack(b);
                p.hurt(p.damageSources().mobAttack(c), 2);
            });
            t.runAfterDelay(SAFE + 6 + i * 12L, () -> SkillProbe.cast(p, id, false));
        }
        t.runAfterDelay(SAFE + 30 + order.size() * 12L, () -> {
            t.assertTrue(hurt[0], "somebody was hurt");
            for (Mob m : List.of(a, b, c)) if (m.isAlive()) m.hurt(p.damageSources().playerAttack(p), 9999);
        });
        t.runAfterDelay(SAFE + 60 + order.size() * 12L, () -> {
            SkillProbe.leave(p);
            t.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 700, batch = "s1") public void swordsman(GameTestHelper t) { everything(t, "swordsman"); }
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 700, batch = "s2") public void archer(GameTestHelper t) { everything(t, "archer"); }
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 700, batch = "s3") public void mage(GameTestHelper t) { everything(t, "mage"); }
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 700, batch = "s4") public void assassin(GameTestHelper t) { everything(t, "assassin"); }
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 700, batch = "s5") public void guardian(GameTestHelper t) { everything(t, "guardian"); }
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 700, batch = "s6") public void summoner(GameTestHelper t) { everything(t, "summoner"); }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300, batch = "s7")
    public void abilities(GameTestHelper t) {
        ServerPlayer p = player(t, "mage");
        Keeper k = Keeper.of(p);
        BlockPos wheat = new BlockPos(1, 2, 5);
        t.setBlock(wheat.below(), Blocks.FARMLAND);
        t.setBlock(wheat, Blocks.WHEAT);
        t.setBlock(6, 1, 6, Blocks.BONE_BLOCK);
        t.spawnWithNoFreeWill(EntityType.VILLAGER, new BlockPos(7, 2, 3));
        Tree.ABILITIES.keySet().forEach(id -> k.flag("ability_" + id, true));
        var said = new java.util.ArrayList<String>();
        Mob[] m = new Mob[1];
        Map<String, java.util.function.BooleanSupplier> changed = new java.util.LinkedHashMap<>();
        changed.put("nap", () -> SkillProbe.on(p, "nap") && p.hasEffect(MobEffects.INVISIBILITY) && !t.getLevel().getEntitiesOfClass(Helper.class, p.getBoundingBox().inflate(2), h -> p.getUUID().equals(h.getOwnerUUID())).isEmpty());
        changed.put("ask_the_way", () -> !k.sub("search").getString("id").isEmpty());
        changed.put("finish", () -> t.getBlockState(wheat).getValue(CropBlock.AGE) == 7);
        changed.put("roadmaking", () -> SkillProbe.count(p, "noroad") == 1);
        changed.put("ear_to_the_ground", () -> said.stream().anyMatch(x -> x.matches("You feel [1-9]\\d* buried things\\.")));
        changed.put("shift", () -> m[0].getAttributeValue(Attributes.GRAVITY) < .05 && SkillProbe.count(p, "stone") == 1);
        changed.put("size_up", () -> SkillProbe.on(p, "sized") && SkillProbe.count(p, "sizedwho") == m[0].getId());
        changed.put("ring_out", () -> !m[0].hasEffect(MobEffects.GLOWING) && !m[0].isOnFire());
        changed.put("go_halves", () -> SkillProbe.on(p, "halves"));
        t.assertTrue(changed.keySet().equals(Tree.ABILITIES.keySet()), "abilities without a line here, or lines without one: " + changed.keySet() + " " + Tree.ABILITIES.keySet());
        t.startSequence().thenIdle(20).thenExecute(() -> {
            p.setOnGround(true);
            changed.forEach((id, there) -> {
                // Nobody sleeps next to a foe.
                if (m[0] == null && !id.equals("nap")) {
                    SkillProbe.ability(p, "nap");
                    t.assertTrue(!SkillProbe.on(p, "nap") && !p.hasEffect(MobEffects.INVISIBILITY), "the second tap does not wake");
                    m[0] = husk(t, 4, 6);
                    m[0].addEffect(new MobEffectInstance(MobEffects.GLOWING, 600));
                }
                t.assertFalse(there.getAsBoolean(), id + " looks done before it is used");
                said.addAll(told(p, () -> SkillProbe.ability(p, id)));
                t.assertTrue(there.getAsBoolean(), id + " changed nothing. Last words: " + said);
            });
        }).thenIdle(100).thenExecute(() -> SkillProbe.leave(p)).thenSucceed();
    }

    /** What stands above the hotbar while this runs. */
    private static List<String> told(ServerPlayer p, Runnable run) {
        try {
            var line = net.minecraft.server.network.ServerCommonPacketListenerImpl.class.getDeclaredField("connection");
            var pipe = net.minecraft.network.Connection.class.getDeclaredField("channel");
            line.setAccessible(true);
            pipe.setAccessible(true);
            var channel = (io.netty.channel.embedded.EmbeddedChannel) pipe.get(line.get(p.connection));
            channel.flush();
            channel.outboundMessages().clear();
            run.run();
            channel.flush();
            return channel.outboundMessages().stream().filter(x -> x instanceof net.minecraft.network.protocol.game.ClientboundSystemChatPacket).map(x -> ((net.minecraft.network.protocol.game.ClientboundSystemChatPacket) x).content().getString()).toList();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Next to a giant all healing that comes by itself is a heart at first and three health a minute. A friend still gets everything. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300, batch = "s9")
    public void mending(GameTestHelper t) {
        ServerPlayer p = player(t, "summoner"), friend = player(t, "swordsman");
        Mob m = husk(t, 4, 6);
        float free = 0;
        for (int i = 0; i < 5; i++) {
            p.setHealth(1);
            free += SkillProbe.mend(p, p, 1);
        }
        t.assertTrue(free == 5, "an ordinary enemy does not disturb: " + free);
        m.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000);
        float[] got = {0};
        // The giant is looked for twice a second.
        t.onEachTick(() -> {
            if (t.getTick() < 12 || t.getTick() > 200) return;
            p.setHealth(1);
            got[0] += SkillProbe.mend(p, p, 1);
        });
        t.runAfterDelay(200, () -> {
            t.assertTrue(got[0] > 2 && got[0] < 2.7, "ten seconds next to a giant give " + got[0]);
            friend.setHealth(1);
            t.assertTrue(SkillProbe.mend(p, friend, 5) == 5, "a friend is healed in full");
            m.discard();
        });
        var bosses = new dev.worldkeepers.mob.WkMob[1];
        t.runAfterDelay(201, () -> {
            bosses[0] = dev.worldkeepers.mob.MobSystem.spawn(t.getLevel(), "buried_sun:old_grist", t.absolutePos(new BlockPos(4, 2, 14)));
            bosses[0].setNoAi(true);
        });
        t.runAfterDelay(215, () -> {
            float asleep = 0;
            for (int i = 0; i < 5; i++) {
                p.setHealth(1);
                asleep += SkillProbe.mend(p, p, 1);
            }
            t.assertTrue(bosses[0].resting() && asleep == 5, "a sleeping boss does not disturb: " + asleep);
            bosses[0].begin(p);
        });
        t.runAfterDelay(227, () -> {
            float awake = 0;
            for (int i = 0; i < 20; i++) {
                p.setHealth(1);
                awake += SkillProbe.mend(p, p, 1);
            }
            bosses[0].discard();
            t.assertTrue(awake <= 2, "the limit holds as soon as it is awake: " + awake);
            SkillProbe.leave(p);
            SkillProbe.leave(friend);
            t.succeed();
        });
    }

    private static void hold(ServerPlayer p, String weapon) {
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse("worldkeepers:keeper_" + weapon))));
    }

    /** One arrow of our own bow. */
    private static dev.worldkeepers.combat.Shot loose(ServerPlayer p, float down, boolean full) {
        p.setXRot(down);
        ItemStack bow = p.getMainHandItem();
        bow.getItem().releaseUsing(bow, p.level(), p, bow.getUseDuration(p) - (full ? 60 : 6));
        // Another one may have left in the same tick, the newest has the highest number.
        return p.level().getEntitiesOfClass(dev.worldkeepers.combat.Shot.class, p.getBoundingBox().inflate(6), a -> a.getOwner() == p && a.tickCount == 0).stream().max(java.util.Comparator.comparingInt(net.minecraft.world.entity.Entity::getId)).orElse(null);
    }

    /** The first technique of every class works with the weapon the class begins with. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200, batch = "s11")
    public void firstWeapons(GameTestHelper t) {
        java.util.Map.of("swordsman", "sword", "archer", "bow", "mage", "staff", "assassin", "daggers", "guardian", "hammer", "summoner", "catalyst").forEach((clazz, weapon) -> {
            ServerPlayer p = player(t, clazz);
            hold(p, weapon);
            all(p);
            String type = SkillProbe.type(p.getMainHandItem());
            t.assertTrue(Tree.CLASSES.get(clazz).weapons().contains(type), clazz + " begins with " + type);
            for (Tree.Node n : Tree.CLASSES.get(clazz).all()) t.assertTrue(!n.fx().contains(">arrow:"), n.name() + " hands out arrows that our bows do not use");
            SkillProbe.leave(p);
        });
        t.succeed();
    }

    /** An arrow of our own bow is a trap where it lands, and Long Breath needs it drawn to the end. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200, batch = "s12")
    public void ownBow(GameTestHelper t) {
        ServerPlayer p = player(t, "archer");
        hold(p, "bow");
        SkillProbe.give(p, "basic", "snare", "tripline");
        t.assertTrue(SkillProbe.press(p, "snare", true), "the snare can be readied");
        t.assertTrue(loose(p, 80, true) != null, "the bow shoots");
        t.runAfterDelay(20, () -> {
            t.assertTrue(SkillProbe.traps(p) == 1, "traps on the ground: " + SkillProbe.traps(p));
            SkillProbe.give(p, "long_breath");
            var tap = loose(p, -20, false);
            var full = loose(p, -20, true);
            t.assertTrue(tap != null && tap.pierce == 0, "a short draw goes through nobody");
            t.assertTrue(full != null && full.pierce == 2, "a full one through two");
            double up = full.getDeltaMovement().y;
            t.runAfterDelay(3, () -> {
                t.assertTrue(full.isRemoved() || Math.abs(full.getDeltaMovement().y - up) < 1e-4, "it flies straight");
                SkillProbe.leave(p);
                t.succeed();
            });
        });
    }

    private record Blow(String weapon, int nodes, double far, boolean lands) {}

    /** Reach and Longer Still lengthen both weapons of a guardian. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300, batch = "s13")
    public void reach(GameTestHelper t) {
        SkillProbe.leave(player(t, "guardian"));
        // The mock player of the game counts as creative, and creative mode has a longer arm of its own.
        ServerPlayer p = dev.worldkeepers.mob.Dummy.join(t.getLevel(), "reach" + t.getLevel().random.nextInt(100000));
        SkillProbe.choose(p, "guardian");
        String longer = Tree.CLASSES.get("guardian").all().stream().filter(n -> n.name().equals("Longer Still")).findFirst().orElseThrow().id();
        List<Blow> all = List.of(new Blow("shield", 0, 4.4, false), new Blow("shield", 1, 4.4, true), new Blow("shield", 1, 5.4, false), new Blow("shield", 2, 5.4, true),
                new Blow("hammer", 0, 5.5, false), new Blow("hammer", 1, 5.5, true), new Blow("hammer", 1, 6.8, false), new Blow("hammer", 2, 6.8, true));
        for (int i = 0; i < all.size(); i++) {
            Blow b = all.get(i);
            var z = new net.minecraft.world.entity.LivingEntity[1];
            t.runAfterDelay(2 + i * 20L, () -> {
                Vec3 at = t.absoluteVec(new Vec3(4, 2, .6));
                p.teleportTo(t.getLevel(), at.x, at.y, at.z, 0, 0);
                hold(p, b.weapon);
                Keeper.of(p).tag().remove("tree");
                SkillProbe.give(p, List.of("basic", "reach", longer).subList(0, b.nodes + 1).toArray(String[]::new));
                z[0] = dev.worldkeepers.combat.Probe.zombie(t, p, b.far);
                // It stands in the sun.
                z[0].addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, 400));
            });
            t.runAfterDelay(6 + i * 20L, () -> dev.worldkeepers.combat.Probe.swing(p, p.getMainHandItem()));
            t.runAfterDelay(18 + i * 20L, () -> {
                boolean hit = z[0].getHealth() < 1000;
                z[0].discard();
                t.assertTrue(hit == b.lands, b.weapon + " with " + b.nodes + " of the two nodes " + (hit ? "hits" : "does not hit") + " somebody " + b.far + " blocks away: " + z[0].getLastDamageSource());
            });
        }
        t.runAfterDelay(4 + all.size() * 20L, () -> {
            SkillProbe.leave(p);
            t.succeed();
        });
    }

    /** What a technique puts in place of a hit has to weigh the same against somebody whose bar stands for much more. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 4000, batch = "s10")
    public void techniqueArrows(GameTestHelper t) {
        ServerPlayer p = player(t, "archer");
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 400, 4));
        var boss = dev.worldkeepers.mob.MobSystem.spawn(t.getLevel(), "false_heaven:iron_frame", t.absolutePos(new BlockPos(4, 2, 10)));
        // Only the chunk of the test itself ticks, and the boss often stands in the next one.
        var here = new net.minecraft.world.level.ChunkPos(boss.blockPosition());
        java.util.function.Consumer<Boolean> ticks = on -> net.minecraft.world.level.ChunkPos.rangeClosed(here, 1).forEach(c -> t.getLevel().setChunkForced(c.x, c.z, on));
        ticks.accept(true);
        boss.begin(p);
        // Nothing touches it while it still speaks.
        t.onEachTick(() -> {
            if (boss.isRemoved() || boss.tickCount < 120) return;
            var state = boss.state();
            float[] lost = new float[2];
            for (int i = 0; i < 2; i++) {
                float before = boss.getHealth();
                SkillProbe.struck(p, boss, i);
                lost[i] = before - boss.getHealth();
            }
            double times = boss.whole() / boss.getMaxHealth();
            boss.discard();
            ticks.accept(false);
            SkillProbe.leave(p);
            t.assertTrue(times > 1.5 && lost[0] > 0, "not the right boss for this: " + times + ", " + lost[0] + ", " + state + " after " + boss.tickCount);
            t.assertTrue(lost[1] > lost[0] * .6 && lost[1] < lost[0] * 1.4, "a plain arrow takes " + lost[0] + " of the bar, the one of a technique " + lost[1]);
            t.succeed();
        });
    }

    /** Pressing again without letting go once kept it up for ever. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200, batch = "s10")
    public void braceEnds(GameTestHelper t) {
        ServerPlayer p = player(t, "guardian");
        SkillProbe.give(p, "brace");
        t.assertTrue(SkillProbe.cast(p, "brace", true) && SkillProbe.on(p, "brace"), "does not brace");
        t.runAfterDelay(70, () -> SkillProbe.cast(p, "brace", true));
        t.runAfterDelay(130, () -> {
            boolean on = SkillProbe.on(p, "brace");
            SkillProbe.leave(p);
            t.assertTrue(!on, "it never ends");
            t.succeed();
        });
    }

    private static final class Solo {
        ServerPlayer p;
        String name;
        List<Tree.Node> keys;
        List<Mob> foes = new java.util.ArrayList<>();
        int end, next, hold, basic;
        String held = "";
        Vec3 from;
        float worst = 1;
    }

    /** Every branch of every class, level 20, standing still among four enemies of five good hits each and a big one of 22. Nobody helps. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 1700, batch = "alone", required = true)
    public void alone(GameTestHelper t) {
        List<Solo> all = new java.util.ArrayList<>();
        var level = t.getLevel();
        // WK_ALONE=mage/reader,archer/trapper measures these branches eighteen times each.
        String only = System.getenv("WK_ALONE");
        for (Tree.Clazz c : Tree.CLASSES.values()) for (Tree.Branch b : c.branches()) for (int k = only == null ? 17 : only.contains(c.id() + "/" + b.id()) ? 0 : 18; k < 18; k++) {
            BlockPos o = t.absolutePos(BlockPos.ZERO).offset(all.size() % 6 * 48, 30, 60 + all.size() / 6 * 48);
            for (int x = -11; x <= 11; x++) for (int z = -11; z <= 11; z++) for (int y = 0; y < 12; y++) if (y % 11 == 0 || Math.max(Math.abs(x), Math.abs(z)) == 11) level.setBlock(o.offset(x, y, z), (y == 0 ? Blocks.STONE : Blocks.BARRIER).defaultBlockState(), 2);
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) level.setChunkForced((o.getX() >> 4) + x, (o.getZ() >> 4) + z, true);
            Solo s = new Solo();
            s.name = c.id() + "/" + b.id();
            s.p = t.makeMockServerPlayerInLevel();
            s.p.teleportTo(level, o.getX() + .5, o.getY() + 1, o.getZ() + .5, 0, 0);
            s.p.getAbilities().invulnerable = false;
            SkillProbe.choose(s.p, c.id());
            SkillSystem.addXp(s.p, 5000);
            CompoundTag tree = Keeper.of(s.p).sub("tree");
            c.all().stream().filter(n -> n.kind() == Tree.Kind.TRUNK && !n.id().equals("mastery3") || n.branch().equals(b.id())).forEach(n -> tree.putBoolean(n.id(), true));
            SkillProbe.refresh(s.p);
            s.from = s.p.position();
            var arms = net.minecraft.core.registries.BuiltInRegistries.ITEM.stream().map(ItemStack::new).filter(i -> c.weapons().getFirst().equals(SkillProbe.type(i))).sorted(java.util.Comparator.comparingInt(i -> Math.abs(dev.worldkeepers.combat.CombatSystem.tier(i) - 3))).toList();
            s.p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, arms.getFirst());
            s.p.setHealth(s.p.getMaxHealth());
            s.keys = c.all().stream().filter(n -> n.active() && n.branch().equals(b.id())).toList();
            all.add(s);
            t.runAfterDelay(SAFE, () -> {
                for (int i = 0; i < 5; i++) {
                    Mob m = EntityType.HUSK.create(level);
                    m.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(Math.max(i == 4 ? 150 : 1, SkillProbe.power(s.p) * (i == 4 ? 22 : 5)));
                    m.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE).setBaseValue(s.p.getMaxHealth() * (i == 4 ? .2 : .1));
                    if (i == 4) m.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.SCALE).setBaseValue(1.8);
                    m.setHealth(m.getMaxHealth());
                    Vec3 v = Vec3.atBottomCenterOf(o.above()).add(new Vec3(8, 0, 0).yRot(i * 1.2566f));
                    m.moveTo(v.x, v.y, v.z);
                    m.setPersistenceRequired();
                    m.setTarget(s.p);
                    level.addFreshEntity(m);
                    s.foes.add(m);
                }
            });
        }
        t.onEachTick(() -> {
            int now = (int) t.getTick() - SAFE;
            for (Solo s : all) {
                if (s.end != 0 || s.foes.isEmpty() || now < 2) continue;
                s.foes.removeIf(m -> !m.isAlive());
                s.worst = Math.min(s.worst, s.p.getHealth() / s.p.getMaxHealth());
                if (s.foes.isEmpty() || !s.p.isAlive() || now > 1500) {
                    s.end = s.foes.isEmpty() ? now : -now;
                    System.out.printf("ALONE %-22s %s %5.1f s, lowest health %3.0f%%, left %.0f hits, pushed %.1f%n", s.name, s.end > 0 ? "won " : "LOST", now / 20.0, s.worst * 100, s.foes.stream().mapToDouble(Mob::getHealth).sum() / SkillProbe.power(s.p), s.p.position().distanceTo(s.from));
                    s.foes.forEach(Mob::discard);
                    s.foes.clear();
                    continue;
                }
                fight(s, now);
            }
            if (all.stream().allMatch(s -> s.end != 0)) {
                all.forEach(s -> SkillProbe.leave(s.p));
                String lost = String.join(", ", all.stream().filter(s -> s.end < 0).map(s -> s.name).toList());
                t.assertTrue(lost.isEmpty(), "cannot win alone: " + lost);
                t.succeed();
            }
        });
    }

    private static void fight(Solo s, int now) {
        ServerPlayer p = s.p;
        p.doTick();
        Mob near = s.foes.stream().min(java.util.Comparator.comparingDouble(p::distanceToSqr)).orElseThrow();
        s.foes.forEach(m -> {
            if (m.getTarget() == null) m.setTarget(p);
        });
        p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, near.position().add(0, near.getBbHeight() * .6, 0));
        if (!s.held.isEmpty()) {
            if (now < s.hold) return;
            SkillProbe.press(p, s.held, false);
            s.held = "";
        }
        if (now >= s.next) for (int i = 0; i < s.keys.size(); i++) {
            Tree.Node n = s.keys.get((now / 8 + i) % s.keys.size());
            if (!SkillProbe.press(p, n.id(), true)) continue;
            s.next = now + 8;
            if (n.hold()) {
                s.held = n.id();
                s.hold = now + 45;
            }
            return;
        }
        String type = SkillProbe.type(p.getMainHandItem());
        if (now < s.basic) return;
        if (type.equals("bow")) {
            SkillProbe.draw(p);
            s.basic = now + 24;
        } else if (type.equals("staff") || type.equals("catalyst")) {
            p.gameMode.useItem(p, p.level(), p.getMainHandItem(), net.minecraft.world.InteractionHand.MAIN_HAND);
            s.basic = now + 20;
        }
        if (p.distanceTo(near) < 3.4 && p.getAttackStrengthScale(.5f) > .95f) p.attack(near);
    }
}
