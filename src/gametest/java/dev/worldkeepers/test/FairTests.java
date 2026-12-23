package dev.worldkeepers.test;

import dev.worldkeepers.core.*;
import dev.worldkeepers.events.*;
import dev.worldkeepers.events.FairGames.*;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.story.Talks;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Interaction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** The fair comes, every game can be won and lost, prizes are paid once, it leaves nothing behind and survives a restart. */
public final class FairTests implements FabricGameTest {
    private static final List<String> PEOPLE = List.of("events:tarbuck", "events:wendel", "events:dorrit", "events:fenn", "events:abe", "events:nutt");

    private static ServerPlayer visitor(GameTestHelper t) {
        ServerPlayer p = CombatTests.player(t);
        MinecraftServer s = p.server;
        EventsTests.alone(p);
        Probes.end(s);
        Facts.set(s, EventsSystem.SWITCH, null);
        BlockPos mid = t.absolutePos(new BlockPos(3, 1, 2));
        Fair.lay(mid);
        p.teleportTo(mid.getX() + .5, mid.getY(), mid.getZ() + .5);
        p.getInventory().clearContent();
        Keeper.of(p).tag().remove("fair");
        Keeper.of(p).flag("events:fair_champion", false);
        return p;
    }

    private static void bye(GameTestHelper t, ServerPlayer p) {
        Fair.lay(null);
        CombatTests.leave(p);
        t.succeed();
    }

    private static int count(ServerPlayer p, String id) {
        return p.getInventory().countItem(Probes.item(id));
    }

    private static void gone(GameTestHelper t, MinecraftServer s) {
        t.assertTrue(EventsSystem.what(s).isEmpty(), "still on: " + EventsSystem.what(s));
        t.assertTrue(Probes.staged(s) == 0, Probes.staged(s) + " things left behind");
        for (String who : PEOPLE) t.assertTrue(MobSystem.find(s.overworld(), who) == null, who + " was left behind");
    }

    private static List<BlockState> blocks(GameTestHelper t) {
        List<BlockState> all = new ArrayList<>();
        BlockPos mid = t.absolutePos(new BlockPos(3, 1, 2));
        for (BlockPos p : BlockPos.betweenClosed(mid.offset(-14, -2, -14), mid.offset(14, 6, 14))) all.add(t.getLevel().getBlockState(p));
        return all;
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400, batch = "fair_comes")
    public void itCampsCanBeSentOnAndLeavesNothing(GameTestHelper t) {
        ServerPlayer p = visitor(t);
        MinecraftServer s = p.server;
        t.runAfterDelay(10, () -> {
            List<BlockState> before = blocks(t);
            t.assertTrue(EventsSystem.force(s, "fair"), "the fair does not come");
            t.assertTrue(Facts.get(s, EventsSystem.NOW).equals("fair"), "nobody is told");
            t.assertTrue(!EventsSystem.force(s, "raid"), "a raid during the fair");
            t.runAfterDelay(30, () -> {
                t.assertTrue(Probes.staged(s) > 100, "only " + Probes.staged(s) + " pieces of tent");
                for (String who : PEOPLE) t.assertTrue(MobSystem.find(s.overworld(), who) != null, who + " did not come");
                t.assertTrue(before.equals(blocks(t)), "the fair changed blocks");
                Hooks.signal(p, "events:fair_no");
                t.runAfterDelay(5, () -> {
                    gone(t, s);
                    t.assertTrue(Probes.wait(s, "fair") > 0, "no next time");
                    t.assertTrue(before.equals(blocks(t)), "blocks were left");
                    bye(t, p);
                });
            });
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400, batch = "fair_games")
    public void everyGameIsWonAndLostAndPaidOnce(GameTestHelper t) {
        ServerPlayer p = visitor(t);
        MinecraftServer s = p.server;
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        t.assertTrue(EventsSystem.force(s, "fair"), "the fair does not come");
        t.assertTrue(!Fair.go(p, FairGames.DUCKS), "plays without money");
        p.getInventory().add(new ItemStack(Probes.item("worldkeepers:coin"), 40));
        String[] keepsake = {"events:tin_duck", "events:dorrit_ribbon", "events:third_cup", "events:straw_band"};
        for (int round = 0; round < 2; round++) for (int game = 0; game < 4; game++) {
            int coins = count(p, "worldkeepers:coin"), tickets = count(p, "events:fair_ticket");
            t.assertTrue(Fair.go(p, game), "game " + game + " does not open");
            long seed = Keeper.of(p).sub("fair").getLong("seed");
            t.assertTrue(!Fair.result(p, game, seed, lose(game, seed)), "game " + game + " cannot be lost");
            t.assertTrue(count(p, "events:fair_ticket") == tickets, "paid for losing");
            t.assertTrue(!Fair.result(p, game, seed, win(game, seed)), "game " + game + " is judged twice");
            t.assertTrue(Fair.go(p, game), "no second go");
            seed = Keeper.of(p).sub("fair").getLong("seed");
            t.assertTrue(!Fair.result(p, game, seed + 1, win(game, seed + 1)), "another game's answer counts");
            t.assertTrue(Fair.result(p, game, seed, win(game, seed)), "game " + game + " cannot be won");
            t.assertTrue(!Fair.result(p, game, seed, win(game, seed)), "game " + game + " pays twice");
            t.assertTrue(count(p, "events:fair_ticket") == tickets + Fair.TICKETS, "wrong pay for game " + game);
            t.assertTrue(count(p, "worldkeepers:coin") == coins - 2 * Fair.PRICE, "wrong price for game " + game);
            t.assertTrue(count(p, keepsake[game]) == 1, "keepsake " + keepsake[game] + ": " + count(p, keepsake[game]));
        }
        t.assertTrue(count(p, "events:the_last_peg") == 1, "the last peg: " + count(p, "events:the_last_peg"));
        Probes.end(s);
        t.runAfterDelay(5, () -> {
            gone(t, s);
            bye(t, p);
        });
    }

    /** From the talk to the game, both stalls, and everything that can be used does something. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400, batch = "fair_talk")
    public void theStallkeepersDealAndTheGoodsWork(GameTestHelper t) {
        ServerPlayer p = visitor(t);
        MinecraftServer s = p.server;
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        t.assertTrue(EventsSystem.force(s, "fair"), "the fair does not come");
        p.getInventory().add(new ItemStack(Probes.item("worldkeepers:coin"), 64));
        String[] who = {"wendel", "dorrit", "fenn", "abe"};
        for (int game = 0; game < who.length; game++) {
            t.assertTrue(Talks.open(p, "events:" + who[game], -1) != null, who[game] + " says nothing");
            Talks.answer(p, 0);
            t.assertTrue(Keeper.of(p).sub("fair").getInt("game") == game + 1, who[game] + " opens no game");
        }
        int wares = Content.list(Content.get("npcs", "events:nutt"), "shop").size();
        t.assertTrue(wares >= 8 && wares <= 10, "wares: " + wares);
        Talks.open(p, "events:nutt", -1);
        Talks.answer(p, 0);
        p.getInventory().add(new ItemStack(Probes.item("worldkeepers:coin"), 64));
        for (int i = 0; i < wares; i++) t.assertTrue(Talks.buy(p, i, 1) == 1, "cannot buy ware " + i);
        p.getInventory().add(new ItemStack(Probes.item("events:fair_ticket"), 18));
        Talks.open(p, "events:tarbuck", -1);
        Talks.answer(p, 0);
        t.assertTrue(Talks.buy(p, 4, 1) == 1 && count(p, "events:carousel_horse") == 1 && count(p, "events:fair_ticket") == 0, "no prize for tickets");
        for (String id : List.of("items:balloon", "items:throw_ball", "items:sparkler", "items:stall_bell", "items:fortune", "blocks:music_box", "blocks:tin_duck")) {
            String kind = id.substring(0, id.indexOf(':')), name = id.substring(id.indexOf(':') + 1);
            String use = Content.str(Content.get(kind, "events:" + name), "use", "");
            t.assertTrue(Hooks.USES.containsKey(use), name + " does nothing: " + use);
            ItemStack stack = new ItemStack(Probes.item("events:" + name));
            t.assertTrue(Hooks.USES.get(use).use(p, p.serverLevel(), null, stack), name + " refuses");
        }
        // Mam Tarbuck is asked to move on.
        Talks.open(p, "events:tarbuck", -1);
        Talks.answer(p, 2);
        t.assertTrue(EventsSystem.what(s).equals("fair"), "one click sends the fair away for everybody");
        Talks.answer(p, 0);
        t.runAfterDelay(5, () -> {
            gone(t, s);
            bye(t, p);
        });
    }

    /** What one does without knowing better: closes a game at once, clicks the ducks, turns the organ with a sword, sends the fair away over a friend's game. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400, batch = "fair_novice")
    public void aNoviceLosesNothing(GameTestHelper t) {
        ServerPlayer p = visitor(t), o = t.makeMockServerPlayerInLevel();
        MinecraftServer s = p.server;
        o.moveTo(p.getX() + 1, p.getY(), p.getZ());
        for (ServerPlayer x : List.of(p, o)) {
            x.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            x.getInventory().clearContent();
            x.getInventory().add(new ItemStack(Probes.item("worldkeepers:coin"), 4));
        }
        t.assertTrue(EventsSystem.force(s, "fair"), "the fair does not come");
        t.assertTrue(Fair.go(p, FairGames.HATS) && count(p, "worldkeepers:coin") == 2, "no game");
        Fair.result(p, FairGames.HATS, Keeper.of(p).sub("fair").getLong("seed"), new int[0]);
        t.assertTrue(count(p, "worldkeepers:coin") == 4, "closing it at once costs a go");
        t.assertTrue(Fair.go(o, FairGames.BELL), "no game for the friend");
        Hooks.signal(p, "events:fair_no");
        t.assertTrue(EventsSystem.what(s).equals("fair"), "sent away over a friend's game");
        long seed = Keeper.of(o).sub("fair").getLong("seed");
        t.assertTrue(Fair.result(o, FairGames.BELL, seed, win(FairGames.BELL, seed)) && count(o, "events:fair_ticket") == Fair.TICKETS, "the friend is not paid");
        ItemStack sword = new ItemStack(net.minecraft.world.item.Items.IRON_SWORD);
        Hooks.USES.get("events:music_box").use(p, p.serverLevel(), p.blockPosition(), sword);
        t.assertTrue(!p.getCooldowns().isOnCooldown(sword.getItem()), "the organ blocks the sword");
        t.runAfterDelay(30, () -> {
            int stalls = t.getLevel().getEntitiesOfClass(Interaction.class, new AABB(t.absolutePos(new BlockPos(3, 1, 2))).inflate(24)).size();
            t.assertTrue(stalls == 6 * 3 + 3 + 1 + 3, "things to click at the stalls: " + stalls);
            Hooks.signal(p, "events:fair_no");
            t.runAfterDelay(5, () -> {
                gone(t, s);
                CombatTests.leave(o);
                bye(t, p);
            });
        });
    }

    /** A good hand wins every seed, a blind one hardly ever. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100, batch = "fair_skill")
    public void theGamesAreSkillNotLuck(GameTestHelper t) {
        Random r = new Random(1);
        int[] lucky = new int[4];
        for (int i = 0; i < 200; i++) {
            long seed = r.nextLong();
            for (int game = 0; game < 4; game++) {
                t.assertTrue(FairGames.won(game, seed, win(game, seed)), "game " + game + " cannot be won with seed " + seed);
                t.assertTrue(!FairGames.won(game, seed, new int[0]), "game " + game + " is won by doing nothing");
                if (FairGames.won(game, seed, blind(game, r))) lucky[game]++;
            }
        }
        for (int game = 0; game < 4; game++) t.assertTrue(lucky[game] <= 20, "game " + game + " is won blind " + lucky[game] + " times in 200");
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400, batch = "fair_restart")
    public void itSurvivesARestartAndPacksUp(GameTestHelper t) {
        ServerPlayer p = visitor(t);
        MinecraftServer s = p.server;
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        p.getInventory().add(new ItemStack(Probes.item("worldkeepers:coin"), 2));
        t.assertTrue(EventsSystem.force(s, "fair"), "the fair does not come");
        t.runAfterDelay(30, () -> {
            int pieces = Probes.staged(s);
            t.assertTrue(Fair.go(p, FairGames.BELL), "no game");
            EventsSystem.restart(s);
            t.runAfterDelay(50, () -> {
                t.assertTrue(EventsSystem.what(s).equals("fair"), "forgotten over a restart");
                t.assertTrue(Probes.staged(s) == pieces, "after the restart " + Probes.staged(s) + " pieces, before " + pieces);
                for (String who : PEOPLE) t.assertTrue(MobSystem.find(s.overworld(), who) != null, who + " is missing");
                EventsSystem.peek(s).getCompound("fair").putLong("until", 0);
                t.runAfterDelay(5, () -> {
                    gone(t, s);
                    t.assertTrue(count(p, "worldkeepers:coin") == 2, "the open game was not paid back: " + count(p, "worldkeepers:coin"));
                    bye(t, p);
                });
            });
        });
    }

    // ------------------------------------------------------------ somebody who is good at it

    private static int[] win(int game, long seed) {
        List<Integer> in = new ArrayList<>();
        switch (game) {
            case FairGames.DUCKS -> {
                Ducks d = new Ducks(seed);
                for (int ms = 0; ms < Ducks.TIME && d.score < Ducks.WIN; ms += 50) for (int i = 0; i < 9 && d.ready(ms); i++) {
                    int at = ms + Ducks.FLIGHT, x = (int) Math.round(d.x(i, at));
                    if (d.kind(i) == Ducks.HEN || d.down(i, at) || x < 0 || x > FairGames.W) continue;
                    d.shoot(ms, x, d.y(i));
                    in.addAll(List.of(ms, x, d.y(i)));
                }
            }
            case FairGames.BELL -> {
                Bell b = new Bell();
                while (b.done < Bell.STRIKES) {
                    int ms = b.start;
                    while (b.mark(ms) < .95) ms += 5;
                    b.strike(ms);
                    in.add(ms);
                }
            }
            case FairGames.POTS -> {
                Pots pots = new Pots(seed);
                for (int r = 0; r < Pots.ROUNDS; r++) in.add(pots.answer(r));
            }
            default -> {
                Hats h = new Hats(seed);
                while (h.thrown < Hats.BALLS && h.standing() > 0) {
                    int[] best = aim(seed, in);
                    h.fly(best[0], best[1]);
                    in.addAll(List.of(best[0], best[1]));
                }
            }
        }
        return in.stream().mapToInt(Integer::intValue).toArray();
    }

    /** Tries throws on a copy of the stall until one takes a hat. */
    private static int[] aim(long seed, List<Integer> before) {
        for (int angle = 5; angle <= 75; angle += 2) for (int power = 10; power <= 100; power += 2) {
            Hats h = new Hats(seed);
            for (int i = 0; i < before.size(); i += 2) h.fly(before.get(i), before.get(i + 1));
            if (h.fly(angle, power).hit() >= 0) return new int[]{angle, power};
        }
        return new int[]{45, 50};
    }

    private static int[] lose(int game, long seed) {
        return switch (game) {
            case FairGames.DUCKS -> new int[]{0, 1, 1};
            case FairGames.BELL -> new int[]{Bell.FIRST, 9000, 20000};
            case FairGames.POTS -> new int[]{(new Pots(seed).answer(0) + 1) % 3};
            default -> new int[]{-10, 0, -10, 0, -10, 0, -10, 0, -10, 0};
        };
    }

    private static int[] blind(int game, Random r) {
        return switch (game) {
            case FairGames.DUCKS -> {
                int[] in = new int[30];
                for (int i = 0; i < 10; i++) {
                    in[i * 3] = i * 700;
                    in[i * 3 + 1] = r.nextInt(FairGames.W);
                    in[i * 3 + 2] = List.of(36, 76, 116).get(r.nextInt(3));
                }
                yield in;
            }
            case FairGames.BELL -> new int[]{1000 + r.nextInt(2000), 6000 + r.nextInt(2000), 12000 + r.nextInt(2000)};
            case FairGames.POTS -> new int[]{r.nextInt(3), r.nextInt(3), r.nextInt(3)};
            default -> {
                int[] in = new int[10];
                for (int i = 0; i < 5; i++) {
                    in[i * 2] = 5 + r.nextInt(75);
                    in[i * 2 + 1] = r.nextInt(101);
                }
                yield in;
            }
        };
    }
}
