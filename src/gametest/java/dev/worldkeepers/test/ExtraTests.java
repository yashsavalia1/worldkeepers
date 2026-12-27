package dev.worldkeepers.test;

import dev.worldkeepers.combat.*;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.core.Sched;
import dev.worldkeepers.economy.gacha.Gacha;
import dev.worldkeepers.skills.SkillProbe;
import dev.worldkeepers.core.Design;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.economy.Marks;
import dev.worldkeepers.story.StorySystem;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.GameType;

import java.util.*;

public class ExtraTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 12000, batch = "special")
    public void all84(GameTestHelper t) {
        t.assertTrue(Extras.ALL.size() == 84, "84 in the plan: " + Extras.ALL.size());
        ServerPlayer p = CombatTests.player(t);
        Deque<Weapon> all = new ArrayDeque<>();
        for (String clazz : List.of("archer", "assassin", "guardian", "mage", "summoner", "swordsman")) {
            int[] ranks = new int[3];
            Set<String> worlds = new HashSet<>();
            for (Extras.Extra x : Extras.ALL.values()) if (x.clazz().equals(clazz)) {
                ranks[x.rank()]++;
                worlds.add(x.world());
                Weapon w = CombatSystem.WEAPONS.get(x.id());
                t.assertTrue(w != null && w.family instanceof Relic r && r.works() && r.world.equals(x.world()), "missing " + x.id());
                all.add(w);
                ItemStack s = StorySystem.stack(x.id());
                t.assertTrue(w.name.equals(x.name()) && w.type.owner(w).equals(clazz) && SkillProbe.type(s).equals(x.kind()), x.id() + " expected " + clazz + "/" + x.kind() + ", got " + w.type.owner(w) + "/" + w.type.id());
                double base = Design.section("numbers").getAsJsonObject("weapon").get("" + Design.layer(x.world())).getAsDouble();
                t.assertTrue(Math.abs(((Relic) w.family).strength(s) - base) < .01 && CombatSystem.damage(s) < base * 1.3, "wrong base " + x.id());
                p.setItemInHand(InteractionHand.MAIN_HAND, s);
                Keeper.of(p).tag().putString("class", clazz);
                float mine = SkillProbe.power(p);
                Keeper.of(p).tag().putString("class", clazz.equals("mage") ? "archer" : "mage");
                t.assertTrue(Math.abs(SkillProbe.power(p) - .7f * mine) < .01, "wrong class damage " + x.id());
                t.assertTrue(Extras.how(x.id()).length() > 8, "no way to get " + x.id());
                String shown = String.join(" ", s.getTooltipLines(Item.TooltipContext.of(t.getLevel()), null, TooltipFlag.NORMAL).stream().map(Component::getString).toList());
                t.assertTrue(shown.contains(x.rarity() + " special weapon") && shown.contains(x.owner()) && !x.best().isBlank() && shown.contains("Use it for: " + x.best()), shown);
            }
            t.assertTrue(Arrays.equals(ranks, new int[]{7, 5, 2}) && worlds.size() == 11, clazz + " " + Arrays.toString(ranks) + " " + worlds);
        }
        tryRelic(t, p, p.position(), all, all.size(), new ArrayList<>());
    }

    private static void tryRelic(GameTestHelper t, ServerPlayer p, net.minecraft.world.phys.Vec3 home, Deque<Weapon> all, int count, List<String> dead) {
        Weapon w = all.poll();
        if (w == null) {
            CombatTests.leave(p);
            System.out.println("SPECIAL WEAPONS " + count + " tried, wrong " + dead);
            t.runAfterDelay(1, () -> {
                t.assertTrue(dead.isEmpty(), dead.toString());
                t.succeed();
            });
            return;
        }
        p.moveTo(home.x, home.y, home.z, 0, 5);
        p.setOnGround(true);
        p.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        p.setHealth(p.getMaxHealth());
        List<net.minecraft.world.entity.LivingEntity> dummies = new ArrayList<>(List.of(Probe.zombie(t, p, 2), Probe.zombie(t, p, 3.5), Probe.zombie(t, p, 5)));
        Keeper.of(p).tag().putString("class", w.type.owner(w));
        ItemStack s = new ItemStack(w);
        p.setItemInHand(InteractionHand.MAIN_HAND, s);
        for (int n = 1; n <= 4; n++) {
            float dealt = Probe.blow(p, s, dummies.getFirst(), n == 3 && w.type.reach > 0);
            if (n >= 3 && dealt <= 0) dead.add(w.name + " missed hit " + n);
        }
        if (w.type == Type.BOW) {
            Probe.loose(p, s);
            for (Shot a : p.level().getEntitiesOfClass(Shot.class, p.getBoundingBox().inflate(2), a -> a.owner() == p && a.weapon.is(w))) a.tick();
        }
        String wrong = Probe.relic(p, s, dummies.getFirst());
        boolean again = Probe.NOTHING.equals(wrong);
        if (!again && wrong != null) dead.add(w.name + ": " + wrong);
        // Some need something first, such as arrows in the air. They get it, and then have to work.
        if (again) Sched.in(24, () -> {
            dummies.forEach(net.minecraft.world.entity.Entity::discard);
            // Down, because shots stop at the edge of the loaded chunk.
            p.moveTo(home.x, home.y, home.z, 0, 60);
            p.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
            Probe.use(p, new ItemStack(w), 1);
        });
        // Others count blows, one a tick.
        for (int i = 0; again && i < 4; i++) Sched.in(44 + i * 4, () -> {
            dummies.add(Probe.zombie(t, p, 3));
            Probe.land(p, dummies.getLast());
        });
        if (again) Sched.in(60, () -> {
            dummies.add(Probe.zombie(t, p, 3));
            if (!Probe.skill(p)) dead.add(w.name + ": the skill did nothing, twice");
        });
        Sched.in(again ? 80 : 20, () -> {
            dummies.forEach(net.minecraft.world.entity.Entity::discard);
            tryRelic(t, p, home, all, count, dead);
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void theSureWay(GameTestHelper t) {
        dev.worldkeepers.story.Play.nothingFinished(t.getLevel().getServer());
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.getInventory().clearContent();
        var k = Keeper.of(p);
        k.tag().putString("class", "assassin");
        int pulls = k.sub(Gacha.KEY).getInt("free");
        Extras.from(p, "boss", "firstmark/giants_rest");
        Extras.from(p, "boss", "firstmark/giants_rest");
        t.assertTrue(!Extras.has(p, "firstmark:right_of_way") && k.sub(Gacha.KEY).getInt("free") == pulls + 1, "one pull instead of a hammer");
        Hooks.signal(p, "chest:buried_sun/winter_garden");
        Hooks.signal(p, "chest:buried_sun/winter_garden");
        t.assertTrue(StorySystem.count(p, "buried_sun:icicle_knives") == 1, "one pair of knives");
        Hooks.signal(p, "won:firstmark/fort");
        Hooks.signal(p, "won:firstmark/fort");
        t.assertTrue(StorySystem.count(p, "firstmark:exact_change") == 1 && Relic.owned(p, "firstmark:exact_change"), "the boss gives one");
        // Pulled at the gacha before: marks instead, ten units of that world.
        k.tag().putString("class", "guardian");
        Extras.got(p, "workshop:oven_door");
        long before = Marks.has(p);
        // Not the signal: `money` pays for a win as well.
        Extras.from(p, "boss", "workshop/kiln");
        t.assertTrue(StorySystem.count(p, "workshop:oven_door") == 0 && Marks.has(p) - before == 200, "200 copper, not " + (Marks.has(p) - before));
        k.tag().putString("class", "summoner");
        Extras.from(p, "quest", "firstmark/pie");
        t.assertTrue(StorySystem.count(p, "firstmark:good_ladle") == 1, "the quest gives one");
        k.tag().putString("class", "swordsman");
        t.assertTrue(!Extras.take(p, "firstmark:wrong_turn").isEmpty() && Extras.take(p, "firstmark:wrong_turn").isEmpty(), "the chest gives one");
        // A trade takes nothing before it has everything.
        Extras.Extra x = Extras.ALL.get("firstmark:red_pencil");
        StorySystem.give(p, StorySystem.stack(x.wants().getFirst().item() + "*" + x.wants().getFirst().need()));
        t.assertTrue(!Extras.trade(p, x.id()) && StorySystem.count(p, x.wants().getFirst().item()) == x.wants().getFirst().need(), "took too early");
        StorySystem.give(p, StorySystem.stack(x.wants().get(1).item() + "*" + x.wants().get(1).need()));
        t.assertTrue(Extras.trade(p, x.id()) && !Extras.trade(p, x.id()) && StorySystem.count(p, x.id()) == 1 && StorySystem.count(p, x.wants().get(1).item()) == 0, "the trade");
        // A weapon somebody else made or pulled counts nothing.
        t.assertTrue(!Relic.owned(p, "museum:one_valley"), "not theirs");
        p.server.getPlayerList().remove(p);
        t.succeed();
    }
}
