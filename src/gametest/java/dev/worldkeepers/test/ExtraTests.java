package dev.worldkeepers.test;

import dev.worldkeepers.combat.CombatSystem;
import dev.worldkeepers.combat.Extras;
import dev.worldkeepers.combat.Relic;
import dev.worldkeepers.core.Design;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.economy.Marks;
import dev.worldkeepers.story.StorySystem;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.GameType;

import java.util.Locale;

/** Every extra weapon is there, has its fixed strength and comes once by its sure way. */
public class ExtraTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE)
    public void all81(GameTestHelper t) {
        t.assertTrue(Extras.ALL.size() == 81, "81 in the plan: " + Extras.ALL.size());
        for (Extras.Extra x : Extras.ALL.values()) {
            t.assertTrue(CombatSystem.WEAPONS.get(x.id()) != null && CombatSystem.WEAPONS.get(x.id()).family instanceof Relic r && r.works() && r.world.equals(x.world()), "not in the game: " + x.id());
            t.assertTrue(CombatSystem.WEAPONS.get(x.id()).name.equals(x.name()), "wrong name: " + x.id());
            double strength = Design.section("numbers").getAsJsonObject("weapon").get("" + Design.layer(x.world())).getAsDouble();
            t.assertTrue(Math.abs(CombatSystem.damage(StorySystem.stack(x.id())) - strength) < .01, x.id() + " is not as strong as the set of its world at level 1");
            t.assertTrue(Extras.how(x.id()).length() > 8, "no way to get " + x.id());
            String shown = String.join("\n    ", StorySystem.stack(x.id()).getTooltipLines(Item.TooltipContext.of(t.getLevel()), null, TooltipFlag.NORMAL).stream().map(Component::getString).toList());
            t.assertTrue(!shown.toLowerCase(Locale.ROOT).contains("relic") && shown.contains("Extra weapon"), "tooltip: " + shown);
            System.out.println("EXTRA " + shown + "\n    -> " + Extras.how(x.id()));
        }
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void theSureWay(GameTestHelper t) {
        dev.worldkeepers.story.Play.nothingFinished(t.getLevel().getServer());
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.getInventory().clearContent();
        // A boss gives it once, and to everybody who fought.
        Hooks.signal(p, "won:firstmark/fort");
        Hooks.signal(p, "won:firstmark/fort");
        t.assertTrue(StorySystem.count(p, "firstmark:exact_change") == 1 && Relic.owned(p, "firstmark:exact_change"), "the boss gives one");
        // Pulled at the gacha before: marks instead, as much as a pull costs there.
        Extras.got(p, "workshop:oven_door");
        long before = Marks.has(p);
        // Not the signal: `money` pays for a win as well.
        Extras.from(p, "boss", "workshop/kiln");
        t.assertTrue(StorySystem.count(p, "workshop:oven_door") == 0 && Marks.has(p) - before == 200, "200 copper, not " + (Marks.has(p) - before));
        Extras.from(p, "quest", "firstmark/pie");
        t.assertTrue(StorySystem.count(p, "firstmark:good_ladle") == 1, "the quest gives one");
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
