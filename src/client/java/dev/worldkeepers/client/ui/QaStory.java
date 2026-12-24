package dev.worldkeepers.client.ui;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.client.Scenes;
import dev.worldkeepers.client.story.StoryClient;
import dev.worldkeepers.core.Balance;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.story.Quests;
import dev.worldkeepers.story.StorySystem;
import dev.worldkeepers.story.Talks;
import dev.worldkeepers.story.Votes;
import dev.worldkeepers.world.WorldSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.io.File;
import java.util.*;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * qa_story_WORLD plays the main story of one world as somebody who only follows the light: goes to it, talks to who stands there, uses what is there, fights.
 * Says for every step whether that was enough (OK), whether only the script could move it on (FORCED), or whether nothing did (HANGS).
 */
public final class QaStory {
    private static final List<String> WORLDS = List.of("firstmark", "museum", "workshop", "buried_sun", "last_migration", "sleeping_kingdom", "bone_orchard", "borrowed_moon", "seventh_expedition", "false_heaven", "empty_throne");
    private static String quest, step, before, says = "";
    private static int number;
    private static boolean again, carried;
    /** The beginning is played as it is: own health, own weapon, a picture of everything. */
    private static boolean fresh, died;

    private QaStory() {}

    public static void init() {
        for (String w : WORLDS) script("qa_story_" + w, () -> play(w));
        script("qa_ropes", QaStory::ropes);
    }

    private static void script(String name, Runnable run) {
        Scenes.add(name, mc -> {
            Thread t = new Thread(() -> {
                try {
                    run.run();
                } catch (Throwable x) {
                    log("ERROR " + x + " " + Arrays.stream(x.getStackTrace()).filter(f -> f.getClassName().contains("worldkeepers")).limit(5).toList());
                    x.printStackTrace(System.out);
                }
                log("DONE");
                mc.execute(mc::stop);
            }, "qa");
            t.setDaemon(true);
            t.start();
        }, 200000);
    }

    // --- the story ----------------------------------------------------------------------------------------------------
    private static void play(String ns) {
        List<String> main = Content.all("quests").entrySet().stream().filter(e -> e.getKey().startsWith(ns + ":") && Content.str(e.getValue(), "cat", "").equals("main")).map(Map.Entry::getKey).toList();
        fresh = ns.equals("firstmark");
        if (fresh) welcome(ns);
        if (!fresh) ask(p -> {
            for (String w : WORLDS.subList(0, WORLDS.indexOf(ns))) {
                Facts.set(p.server, w + ":gate", "open");
                if (WORLDS.indexOf(w) > 2) Facts.set(p.server, w + ":resolution", "share");
            }
            Facts.set(p.server, ns + ":gate", "open");
            p.setGameMode(GameType.SURVIVAL);
            p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400);
            p.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(Balance.weapon(Balance.tier((int) Content.num(Content.world(ns), "act", 1))));
            WorldSystem.warp(p, ns);
            return 0;
        });
        until(() -> ask(p -> Worldkeepers.ns(p.level()).equals(ns)) && client(() -> !(mc().screen instanceof ReceivingLevelScreen)), 60);
        sleep(5000);
        log("arrived in " + ns + ", " + main.size() + " story quests, screen " + screen());
        snap(ns + "_00_arrival");
        for (int guard = 0; guard < 160; guard++) {
            String now = running(main);
            if (now == null) {
                until(() -> running(main) != null, 6);
                now = running(main);
            }
            if (now == null) {
                String next = ask(p -> main.stream().filter(q -> !Quests.state(p, q).equals("done")).findFirst().orElse(null));
                if (next == null) {
                    log("THE STORY ENDS: all " + main.size() + " quests are done, resolution " + ask(p -> Facts.get(p.server, ns + ":resolution")));
                    return;
                }
                String state = ask(p -> Quests.state(p, next));
                log("NO QUEST IS OPEN, " + next + " is " + state + ", the script starts it");
                ask(p -> {
                    // What another world has to bring. Quests of this one have to be done by now.
                    for (var e : Content.obj(Content.get("quests", next), "needs").entrySet()) if (!e.getKey().startsWith("quest:")) Facts.set(p.server, e.getKey(), e.getValue().isJsonArray() ? e.getValue().getAsJsonArray().get(0).getAsString() : e.getValue().getAsString());
                    Quests.start(p, next);
                    return 0;
                });
                if (!until(() -> running(main) != null, 5)) {
                    log("HANGS: " + next + " cannot start, it is " + ask(p -> Quests.state(p, next)) + ", needs " + Content.obj(Content.get("quests", next), "needs"));
                    return;
                }
                continue;
            }
            if (!step(now)) return;
        }
        log("HANGS: 160 steps and no end");
    }

    /** The pages a new player reads first: in the normal window, and in one of 427 by 240 dots. Each is left by its own button. */
    private static void welcome(String ns) {
        // UiClient leaves the paper out in hidden games, so it is opened here, by the same call. What follows comes by itself.
        client(() -> {
            mc().setScreen(new DifficultyScreen(null));
            return 0;
        });
        for (String[] page : new String[][]{{"DifficultyScreen", "Begin like this"}, {"WelcomeScreen", "Begin"}}) {
            if (!until(() -> screen().endsWith(page[0]), 15)) {
                log("FAIL the page " + page[0] + " did not come, screen " + screen());
                continue;
            }
            sleep(1200);
            snap(ns + "_00_" + page[0]);
            int was = client(() -> mc().options.guiScale().get());
            for (int scale : new int[]{3, was}) {
                client(() -> {
                    mc().options.guiScale().set(scale);
                    mc().resizeDisplay();
                    return 0;
                });
                sleep(500);
                if (scale == 3) snap(ns + "_00_" + page[0] + "_small");
            }
            log("page " + page[0] + ", pressed " + press(page[1]));
            sleep(800);
        }
    }

    /** The first button of the open screen whose words match. */
    private static String press(String words) {
        return client(() -> {
            if (mc().screen != null) for (var c : mc().screen.children()) if (c instanceof net.minecraft.client.gui.components.Button b && b.active && b.getMessage().getString().matches(words)) {
                String is = b.getMessage().getString();
                b.onPress();
                return is;
            }
            return "NOTHING called " + words;
        });
    }

    /** Looks at something and presses the key for use. Returns what the cross hair was on. */
    private static String key(Vec3 at) {
        client(() -> {
            mc().player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, at);
            return 0;
        });
        sleep(200);
        return client(() -> {
            var hit = mc().hitResult;
            net.minecraft.client.KeyMapping.click(mc().options.keyUse.getDefaultKey());
            return hit instanceof net.minecraft.world.phys.EntityHitResult e ? e.getEntity() instanceof WkMob m ? m.contentId() : e.getEntity().getType().toShortString()
                    : hit instanceof BlockHitResult b ? BuiltInRegistries.BLOCK.getKey(mc().level.getBlockState(b.getBlockPos()).getBlock()).toString() : "nothing";
        });
    }

    private static String running(List<String> main) {
        return ask(p -> main.stream().filter(q -> Quests.state(p, q).startsWith("step:")).findFirst().orElse(null));
    }

    /** An open step as the journal of the player shows it. */
    private record Open(String id, String text, int have, UiClient.Target light) {}

    private static List<Open> open() {
        return client(() -> {
            List<Open> out = new ArrayList<>();
            for (JsonObject o : Content.objects(StoryClient.state, "quests")) if (Content.str(o, "id", "").equals(quest)) for (JsonObject s : UiClient.openSteps(o))
                out.add(new Open(Content.str(s, "id", ""), Content.str(s, "text", "") + (Content.str(s, "how", "").isEmpty() ? "" : " / " + Content.str(s, "how", "")), Content.integer(s, "have", 0), UiClient.stepTarget(o, s)));
            return out;
        });
    }

    /** Where the lights stand now: a marker that has moved on is news. */
    private static String lights() {
        return open().stream().map(o -> o.id + o.light).toList().toString();
    }

    private static JsonObject json(String id) {
        return Content.objects(Content.get("quests", quest), "steps").stream().filter(s -> Content.str(s, "id", "").equals(id)).findFirst().orElseThrow();
    }

    private static boolean step(String q) {
        quest = q;
        before = ask(p -> Quests.state(p, q));
        sleep(700);
        close();
        List<Open> all = open();
        String first = before.split("\\|")[0].substring(5);
        if (all.isEmpty()) {
            log("STEP " + q + "/" + first + " not in the journal of the player");
            all = List.of(new Open(first, "", 0, null));
        }
        long began = System.currentTimeMillis();
        List<String> tried = new ArrayList<>();
        number++;
        // Twice, the second time with the things in reverse: some places have a wrong choice and let one try again.
        // Whoever is carried away, by a turnstile for example, looks at the light again and follows it from there.
        String lights = lights();
        for (int round = 0, tries = 0; round < 7 && tries < 2 && !moved(); round++) {
          if (round > 0) {
            String now = lights();
            if (!carried && now.equals(lights)) tries++;
            lights = now;
            if (tries > 1) break;
          }
          for (Open o : round == 0 ? all : open()) {
            again = tries > 0;
            carried = false;
            step = o.id;
            says = o.text;
            JsonObject json = json(o.id);
            if (o.light != null) go(o.light);
            log("STEP " + number + " " + q + "/" + o.id + " [" + Content.str(json, "goal", "") + "] light " + (o.light == null ? "NONE" : o.light.ns() + " " + o.light.x() + " " + o.light.y() + " " + o.light.z()) + (Content.str(json, "pin", "").isEmpty() ? "" : " (" + Content.str(json, "pin", "") + ")") + ", after me " + ask(p -> foes(p)) + " | " + o.text);
            if (round == 0) snap(String.format("%s_%02d_%s_%s", q.substring(0, q.indexOf(':')), number, q.substring(q.indexOf(':') + 1), o.id));
            Quests.Goal g = Quests.goal(json);
            int have = o.have;
            for (int i = 0; i <= Math.min(g.n(), 6) && !moved(); i++) {
                tried.add(hand(g, o.light, json));
                if (moved() || carried) break;
                sleep(600);
                int now = open().stream().filter(x -> x.id.equals(o.id)).mapToInt(Open::have).findFirst().orElse(0);
                if (now <= have) break;
                tried.add(have + " to " + now + " of " + g.n());
                have = now;
                if (o.light != null) go(o.light);
            }
            if (moved() || carried) break;
          }
        }
        if (fresh) {
            sleep(900);
            snap(String.format("firstmark_%02d_%s_after", number, step));
        }
        if (moved()) {
            log("   OK, " + tried + ", " + (System.currentTimeMillis() - began) / 1000 + " s");
            return true;
        }
        step = first;
        Quests.Goal g = Quests.goal(json(first));
        String what = "tried: " + tried + "; here: " + ask(p -> around(p));
        ask(p -> {
            force(p, g);
            for (String k : Content.obj(json(first), "each").keySet()) if (k.startsWith("flag:")) Keeper.of(p).flag(k.substring(5), true);
            return 0;
        });
        if (until(QaStory::moved, 8)) {
            log("   FORCED. " + what);
            return true;
        }
        log("   HANGS, not even the script can finish it. " + what + ", facts " + ask(p -> Facts.get(p.server, g.id())));
        return false;
    }

    private static boolean moved() {
        return ask(p -> !Quests.state(p, quest).equals(before));
    }

    // --- hands --------------------------------------------------------------------------------------------------------
    private static String hand(Quests.Goal g, UiClient.Target t, JsonObject json) {
        String pin = Content.str(json, "pin", ""), full = pin.isEmpty() || pin.contains(":") ? pin : quest.substring(0, quest.indexOf(':') + 1) + pin, tried = "";
        if (g.kind().equals("vote")) {
            boolean asked = until(() -> screen().contains("Vote") || screen().contains("Ballot") || moved(), 4);
            if (!asked) tried = use(true);
            if (!moved()) ask(p -> {
                Votes.open(p, g.id(), List.of(p));
                return 0;
            });
            sleep(800);
            String open = screen();
            for (String s : List.of("share", "keep", "free")) if (!moved()) {
                ask(p -> {
                    Votes.pick(p, s);
                    return 0;
                });
                until(QaStory::moved, 4);
            }
            return (asked ? "asked by the game" : "the script opened the vote, " + tried) + ", screen " + open;
        }
        if (g.kind().equals("boss") || g.kind().equals("kill")) return fight(g.id(), g.kind().equals("boss") ? 1 : g.n());
        if (g.kind().equals("bring") && ask(p -> StorySystem.count(p, g.id())) < g.n()) {
            tried = "the script brought " + g.id() + ", ";
            ask(p -> {
                StorySystem.give(p, StorySystem.stack(g.id() + "*" + g.n()));
                return 0;
            });
        }
        if (g.id().equals("firstmark:first_spell")) return learn();
        String who = g.kind().equals("talk") ? g.id() : g.kind().equals("bring") ? g.extra() : Content.get("npcs", full) != null ? full : "";
        if (!who.isEmpty()) {
            tried += talk(who);
            if (until(QaStory::moved, 2)) return tried;
        }
        if (g.kind().equals("visit")) return until(QaStory::moved, 6) ? "being there" : "stood at the light for 6 s";
        if (t == null) return tried + "nothing to go to";
        if (until(QaStory::moved, 3)) return tried + "being there";
        if (g.id().equals("firstmark:first_upgrade")) return tried + upgrade();
        if (g.id().equals("firstmark:first_win") && !died) tried += die();
        String fought = skirmish();
        tried += fought;
        if (moved()) return tried;
        String found = collect();
        tried += found;
        if (until(QaStory::moved, found.isEmpty() ? 0 : 2)) return tried;
        // The marker may lead on now, from a part on the floor to the place where it belongs.
        if (!found.isEmpty() && open().stream().noneMatch(o -> o.id.equals(step) && t.equals(o.light))) return tried + "the light moved on";
        if (!fought.isEmpty() || !found.isEmpty()) go(t);
        if (g.id().equals("museum:hall")) return tried + twice("museum:hall_bell_a", "museum:hall_bell_b", true);
        if (g.id().equals("museum:beam")) return tried + twice("museum:beam_a", "museum:beam_b", false);
        return tried + use(false);
    }

    /** Talks like somebody who asks everything once, by the keys of the screen. */
    private static String talk(String npc) {
        boolean there = until(() -> ask(p -> MobSystem.find(p.serverLevel(), npc) != null), 6);
        if (!there) return npc + " IS NOT THERE, ";
        Set<String> said = new LinkedHashSet<>();
        String shown = "";
        for (int visit = 0; visit < 4 && !moved(); visit++) {
            Vec3 face = ask(p -> {
                WkMob m = MobSystem.find(p.serverLevel(), npc);
                if (m == null) return null;
                stand(p, m.position(), 2.2);
                return m.position().add(0, m.getBbHeight() * .7, 0);
            });
            if (face == null) break;
            sleep(350);
            String on = key(face);
            if (!until(() -> page() != null || !screen().equals("none"), 2)) {
                if (visit == 0) said.add("(the key met " + on + ")");
                ask(p -> {
                    if (MobSystem.find(p.serverLevel(), npc) instanceof WkMob m) p.interactOn(m, InteractionHand.MAIN_HAND);
                    return 0;
                });
                until(() -> page() != null, 2);
            }
            if (fresh && visit == 0) snap(String.format("firstmark_%02d_%s_talk", number, step));
            if (visit == 0) shown = screen();
            for (int i = 0; i < 14 && page() != null; i++) {
                JsonObject page = page();
                List<JsonObject> asks = Content.objects(page, "ask");
                int pick = 0;
                for (int k = 0; k < asks.size(); k++) if (said.add(Content.str(asks.get(k), "text", ""))) {
                    pick = k;
                    break;
                }
                int key = asks.isEmpty() ? org.lwjgl.glfw.GLFW.GLFW_KEY_SPACE : org.lwjgl.glfw.GLFW.GLFW_KEY_1 + pick;
                for (int k = 0; k < 40 && page() == page; k++) {
                    int press = k % 2 == 0 ? org.lwjgl.glfw.GLFW.GLFW_KEY_SPACE : key;
                    client(() -> mc().screen != null && mc().screen.keyPressed(press, 0, 0));
                    sleep(60);
                }
            }
            sleep(200);
            if (client(() -> mc().screen != null && mc().screen.getClass().getSimpleName().equals("ClassScreen"))) snap("firstmark_class_book");
            if (client(QaStory::becomes)) {
                said.add("(a class from the book)");
                sleep(1500);
                snap("firstmark_after_class_" + screen());
            }
            close();
            until(QaStory::moved, 1);
        }
        return "talked to " + npc + " (right-click showed " + shown + ", said " + said.stream().limit(9).toList() + "), ";
    }

    /** What the person on the screen says, null if nobody talks. */
    private static JsonObject page() {
        return client(() -> {
            if (mc().screen == null || !mc().screen.getClass().getSimpleName().equals("TalkScreen")) return null;
            try {
                var f = mc().screen.getClass().getDeclaredField("page");
                f.setAccessible(true);
                return (JsonObject) f.get(mc().screen);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        });
    }

    /** One player, two bells or two mats: the first by hand, the second beside the copy the ticket makes. */
    private static String twice(String a, String b, boolean rope) {
        ask(p -> {
            at(p, a);
            return 0;
        });
        sleep(400);
        String first = rope ? pull(a, false) : "stood on it";
        sleep(rope ? 300 : 3400);
        run(b);
        String second = rope ? pull(b, true) : ask(p -> {
            ticket(p);
            return String.valueOf(p.gameMode.useItem(p, p.level(), p.getMainHandItem(), InteractionHand.MAIN_HAND));
        });
        String copies = copies();
        for (int i = 0; i < 50 && !moved(); i++) {
            sleep(400);
            if (rope) pull(b, false);
        }
        return a + ": " + first + ", " + b + " with the ticket: " + second + ", copies " + copies;
    }

    private static String copies() {
        sleep(500);
        return ask(p -> "" + p.serverLevel().getEntities(p, AABB.ofSize(p.position(), 120, 40, 120), e -> e.getTags().contains("museum_echo")).size());
    }

    /** At the speed of a sprint. A jump of more than ten blocks would clear what the ticket remembers. */
    private static void run(String point) {
        for (int i = 0; i < 400 && ask(p -> {
            BlockPos to = WorldSystem.find(p.server, point);
            if (to == null) return false;
            Vec3 way = Vec3.atBottomCenterOf(to).subtract(p.position());
            Vec3 next = way.length() <= .3 ? Vec3.atBottomCenterOf(to) : p.position().add(way.normalize().scale(.3));
            p.teleportTo(p.serverLevel(), next.x, next.y, next.z, 0, 0);
            return way.length() > .3;
        }); i++) sleep(50);
    }

    /** Right-clicks the rope at a bell. */
    private static String pull(String point, boolean ticket) {
        return ask(p -> {
            BlockPos c = WorldSystem.find(p.server, point);
            if (c == null) return "NO PLACE";
            if (ticket) ticket(p);
            for (BlockPos b : BlockPos.betweenClosed(c.offset(-3, -3, -3), c.offset(3, 5, 3))) {
                JsonObject o = Content.get("blocks", BuiltInRegistries.BLOCK.getKey(p.serverLevel().getBlockState(b).getBlock()).toString());
                if (o == null || !Content.str(o, "use", "").equals("museum:rope")) continue;
                click(p, b.immutable(), ticket ? p.getMainHandItem() : ItemStack.EMPTY);
                return "pulled";
            }
            return "NO ROPE";
        });
    }

    /** Takes the Day Ticket into the hand. */
    private static void ticket(ServerPlayer p) {
        var items = p.getInventory().items;
        for (int i = 0; i < items.size(); i++) if (BuiltInRegistries.ITEM.getKey(items.get(i).getItem()).toString().equals("museum:day_ticket")) {
            ItemStack ticket = items.get(i), held = p.getMainHandItem();
            if (ticket == held) return;
            items.set(i, held);
            p.setItemInHand(InteractionHand.MAIN_HAND, ticket);
            return;
        }
    }

    /** qa_ropes: the door of the hall with a failed try before the good one, then the ropes in the last phase of the Attendant. */
    private static void ropes() {
        ask(p -> {
            Facts.set(p.server, "museum:gate", "open");
            p.setGameMode(GameType.SURVIVAL);
            WorldSystem.warp(p, "museum");
            return 0;
        });
        until(() -> ask(p -> Worldkeepers.ns(p.level()).equals("museum")) && client(() -> !(mc().screen instanceof ReceivingLevelScreen)), 60);
        sleep(6000);
        quest = "museum:mind_the_rope";
        ask(p -> {
            Quests.start(p, quest);
            Hooks.run(p, List.of("give:museum:day_ticket*1", "flag:ability_again", "signal:museum:coat"));
            return 0;
        });
        sleep(1500);
        before = ask(p -> Quests.state(p, quest));
        log("ropes begin at " + before + ", shutters " + shutters());
        for (boolean ring : new boolean[]{false, true}) {
            ask(p -> {
                at(p, "museum:hall_bell_a");
                return 0;
            });
            sleep(500);
            String a = pull("museum:hall_bell_a", false);
            run("museum:hall_bell_b");
            String b = pull("museum:hall_bell_b", true), copies = copies();
            snap("ropes_copy_" + ring);
            long from = System.currentTimeMillis();
            while (System.currentTimeMillis() < from + (ring ? 25_000 : 18_000) && !moved()) {
                sleep(400);
                if (ring) pull("museum:hall_bell_b", false);
            }
            boolean went = moved();
            log("ropes " + (ring ? "good try" : "failed try") + ": " + a + ", " + b + ", copies " + copies + ", after " + (System.currentTimeMillis() - from) / 1000. + " s " + ask(p -> Quests.state(p, quest)) + ", shutters " + shutters() + (went == ring ? " AS IT SHOULD" : " FAIL"));
            if (went) break;
            sleep(9000);
        }
        attendant();
    }

    private static int shutters() {
        return ask(p -> {
            BlockPos c = WorldSystem.find(p.server, "museum:hall_gate");
            int n = 0;
            for (BlockPos b : BlockPos.betweenClosed(c.offset(-4, -4, -4), c.offset(4, 4, 4))) if (BuiltInRegistries.BLOCK.getKey(p.serverLevel().getBlockState(b).getBlock()).toString().equals("museum:shutter")) n++;
            return n;
        });
    }

    private static void attendant() {
        String id = "museum:attendant";
        ask(p -> {
            at(p, "museum:closed_mid");
            return 0;
        });
        boolean there = until(() -> ask(p -> MobSystem.find(p.serverLevel(), id) != null), 12);
        float low = ask(p -> {
            p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20 * 400, 4, true, false));
            MobSystem.wake(p, id);
            WkMob m = MobSystem.find(p.serverLevel(), id);
            if (m == null) return -1f;
            m.setHealth(m.getMaxHealth() * .28f);
            return m.getHealth();
        });
        log("the Attendant was there " + there + ", health set to " + low);
        Set<String> seen = new LinkedHashSet<>();
        boolean closing = until(() -> ask(p -> {
            WkMob m = MobSystem.find(p.serverLevel(), id);
            if (m == null) return false;
            seen.add(m.phase() + " " + m.nextAttack());
            return m.nextAttack().contains("CLOSING");
        }), 120);
        if (!closing) {
            log("FAIL the clock hand never came in 120 s, seen " + seen);
            return;
        }
        until(() -> ask(p -> MobSystem.find(p.serverLevel(), id) instanceof WkMob m && m.windup().isEmpty()), 8);
        int from = ask(p -> p.server.getTickCount());
        float was = ask(p -> MobSystem.find(p.serverLevel(), id).getHealth());
        run("museum:closed_three");
        String a = pull("museum:closed_three", false);
        int first = ask(p -> p.server.getTickCount()) - from;
        run("museum:closed_nine");
        String b = pull("museum:closed_nine", true);
        int second = ask(p -> p.server.getTickCount()) - from;
        String copies = copies();
        snap("ropes_attendant");
        boolean stun = false;
        while (!stun && ask(p -> p.server.getTickCount()) - from < 20 * 30) {
            sleep(400);
            pull("museum:closed_nine", false);
            stun = ask(p -> MobSystem.find(p.serverLevel(), id) instanceof WkMob m && m.state() == WkMob.State.STUN);
        }
        int end = ask(p -> p.server.getTickCount()) - from;
        float now = ask(p -> MobSystem.find(p.serverLevel(), id) instanceof WkMob m ? m.getHealth() : -1f);
        log("the Attendant's ropes: rope 1 " + a + " after " + first / 20. + " s, rope 2 " + b + " after " + second / 20. + " s, copies " + copies + ", " + (stun ? "staggered after " + end / 20. + " s of 24" : "FAIL not staggered in " + end / 20. + " s") + ", health " + was + " to " + now);
    }

    private static void at(ServerPlayer p, String point) {
        BlockPos at = WorldSystem.find(p.server, point);
        if (at != null) p.teleportTo(p.serverLevel(), at.getX() + .5, at.getY() + .1, at.getZ() + .5, 0, 0);
    }

    private static void click(ServerPlayer p, BlockPos b, ItemStack with) {
        p.gameMode.useItemOn(p, p.level(), with, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(b), Direction.UP, b, false));
    }

    /** Takes all out of a chest that is open. */
    private static void empty(ServerPlayer p) {
        if (!(p.containerMenu instanceof net.minecraft.world.inventory.ChestMenu m)) return;
        for (int i = 0; i < m.getContainer().getContainerSize(); i++) if (m.getSlot(i).hasItem()) m.clicked(i, 0, net.minecraft.world.inventory.ClickType.QUICK_MOVE, p);
        p.closeContainer();
    }

    /** Walks over what lies about near the light. */
    private static String collect() {
        Set<String> got = new LinkedHashSet<>();
        for (Entity e : ask(p -> List.copyOf(p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, AABB.ofSize(p.position(), 14, 8, 14))))) {
            if (got.size() > 5 || moved()) break;
            ask(p -> {
                p.teleportTo(p.serverLevel(), e.getX(), e.getY(), e.getZ(), 0, 40);
                return got.add(BuiltInRegistries.ITEM.getKey(((net.minecraft.world.entity.item.ItemEntity) e).getItem().getItem()).toString());
            });
            sleep(700);
        }
        return got.isEmpty() ? "" : "walked over " + got + ", ";
    }

    /** One of each thing in the bag that is no food, light or bed. */
    private static List<ItemStack> bag(ServerPlayer p) {
        var bag = new LinkedHashMap<net.minecraft.world.item.Item, ItemStack>();
        for (ItemStack i : p.getInventory().items) if (!i.isEmpty() && bag.size() < 14 && !i.has(net.minecraft.core.component.DataComponents.FOOD) && !BuiltInRegistries.ITEM.getKey(i.getItem()).getPath().matches(".*(torch|_bed|lantern)")) bag.putIfAbsent(i.getItem(), i);
        return List.copyOf(bag.values());
    }

    /** Right-clicks what is near: people and things first, then blocks that are no plain ground, with an empty hand and with what the bag holds. */
    private static String use(boolean blocksOnly) {
        List<String> did = new ArrayList<>();
        Vec3 home = ask(p -> p.position());
        if (!blocksOnly) for (Entity e : ask(p -> List.copyOf(p.serverLevel().getEntities(p, AABB.ofSize(p.position(), 12, 8, 12), x -> true)))) {
            if (did.size() > 5 || moved()) break;
            ask(p -> {
                stand(p, e.position(), 2);
                p.interactOn(e, InteractionHand.MAIN_HAND);
                return 0;
            });
            did.add(e instanceof WkMob m ? m.contentId() : BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath());
            sleep(400);
            ask(p -> {
                Talks.close(p);
                return 0;
            });
            close();
        }
        List<BlockPos> all = ask(p -> {
            // Back from the people to the light.
            if (p.position().distanceTo(home) < 16) p.teleportTo(p.serverLevel(), home.x, home.y, home.z, 0, 0);
            Map<String, Integer> kinds = new HashMap<>();
            List<BlockPos> out = new ArrayList<>();
            BlockPos c = p.blockPosition();
            for (BlockPos b : BlockPos.betweenClosed(c.offset(-6, -3, -6), c.offset(6, 5, 6))) {
                var s = p.serverLevel().getBlockState(b);
                String id = BuiltInRegistries.BLOCK.getKey(s.getBlock()).toString();
                if (!s.isAir() && (s.hasBlockEntity() || !id.startsWith("minecraft:") || id.matches(".*(lever|button|bell|_bed|lectern)"))) out.add(b.immutable());
            }
            out.sort(Comparator.comparingDouble(b -> b.distSqr(c)));
            // A wall of one kind says nothing new after three.
            out.removeIf(b -> kinds.merge(BuiltInRegistries.BLOCK.getKey(p.serverLevel().getBlockState(b).getBlock()).toString(), 1, Integer::sum) > 3);
            List<BlockPos> some = new ArrayList<>(out.subList(0, Math.min(36, out.size())));
            if (again) Collections.reverse(some);
            return some;
        });
        boolean sneak = says.toLowerCase(Locale.ROOT).matches("(?s).*\\b(sneak|crouch).*");
        // Things that are used in the air, looking at the light.
        ask(p -> {
            p.setShiftKeyDown(sneak);
            for (ItemStack i : bag(p)) if (!i.isEmpty() && !BuiltInRegistries.ITEM.getKey(i.getItem()).getNamespace().equals("minecraft")) {
                ItemStack held = p.getMainHandItem();
                int slot = p.getInventory().items.indexOf(i);
                if (slot < 0) continue;
                p.getInventory().items.set(slot, held);
                p.setItemInHand(InteractionHand.MAIN_HAND, i);
                p.gameMode.useItem(p, p.level(), i, InteractionHand.MAIN_HAND);
                ItemStack rest = p.getMainHandItem();
                p.setItemInHand(InteractionHand.MAIN_HAND, p.getInventory().items.get(slot));
                p.getInventory().items.set(slot, rest);
            }
            return 0;
        });
        sleep(400);
        close();
        for (BlockPos b : all) {
            if (moved()) break;
            boolean[] gate = new boolean[1];
            Vec3[] stood = new Vec3[1];
            did.add(ask(p -> {
                var state = p.serverLevel().getBlockState(b);
                String id = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
                if (state.getBlock() instanceof dev.worldkeepers.world.Gate) {
                    gate[0] = true;
                    p.teleportTo(p.serverLevel(), b.getX() + .5, b.getY(), b.getZ() + .5, 0, 0);
                    stood[0] = p.position();
                    return "through " + id;
                }
                stand(p, Vec3.atBottomCenterOf(b), 1.8);
                stood[0] = p.position();
                p.setShiftKeyDown(sneak);
                ItemStack held = p.getMainHandItem();
                p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                click(p, b, ItemStack.EMPTY);
                empty(p);
                if (p.getMainHandItem().isEmpty()) p.setItemInHand(InteractionHand.MAIN_HAND, held);
                else if (!held.isEmpty()) p.getInventory().add(held);
                for (ItemStack i : bag(p)) if (!i.isEmpty()) click(p, b, i);
                return id;
            }));
            if (gate[0]) until(QaStory::moved, 6);
            sleep(150);
            if (client(QaStory::becomes)) did.add("a class from the book");
            close();
            // A turnstile or a door that carries somebody away: go on from there, not from here.
            if (ask(p -> p.position().distanceTo(stood[0]) > 12)) {
                sleep(2500);
                String to = ask(p -> Worldkeepers.ns(p.level()) + " " + p.blockPosition().toShortString());
                carried = true;
                return "used " + new LinkedHashSet<>(did) + ", was carried to " + to;
            }
        }
        ask(p -> {
            p.setShiftKeyDown(false);
            if (!moved()) p.teleportTo(p.serverLevel(), home.x, home.y, home.z, 0, 0);
            return 0;
        });
        // Some things take ten seconds to happen.
        until(QaStory::moved, 11);
        return "used " + new LinkedHashSet<>(did);
    }

    /** Takes the first sheet of the book of classes, if that is open. On the client's thread. */
    static boolean becomes() {
        var s = mc().screen;
        if (s == null || !s.getClass().getName().endsWith("ClassScreen") && !s.getTitle().getString().contains("class")) return false;
        s.mouseClicked(s.width / 2. - 133, s.height / 2. - 64, 0);
        for (var c : s.children()) if (c instanceof net.minecraft.client.gui.components.Button b && b.active && b.getMessage().getString().startsWith("Become")) {
            b.onPress();
            return true;
        }
        return false;
    }

    /** Opens the plan with its key and clicks on what it sells, in its order, until the story goes on. */
    private static String learn() {
        snap("firstmark_plan_0_before");
        client(() -> {
            for (var k : mc().options.keyMappings) if (k.getCategory().equals("Worldkeepers") && k.getDefaultKey().getValue() == org.lwjgl.glfw.GLFW.GLFW_KEY_K) net.minecraft.client.KeyMapping.click(k.getDefaultKey());
            return 0;
        });
        if (!until(() -> screen().endsWith("SkillScreen"), 3)) return "the key K opened " + screen();
        sleep(800);
        snap("firstmark_plan_1_open");
        List<String> bought = new ArrayList<>();
        for (int i = 0; i < 5 && !moved(); i++) {
            String got = client(() -> {
                var clazz = dev.worldkeepers.skills.Tree.of(Keeper.local);
                if (clazz == null || mc().screen == null) return "";
                try {
                    var f = mc().screen.getClass().getDeclaredField("spots");
                    f.setAccessible(true);
                    var spots = (Map<?, ?>) f.get(mc().screen);
                    for (String id : clazz.nodes().keySet().stream().sorted(Comparator.comparing(x -> !clazz.nodes().get(x).active())).toList()) if (spots.get(id) instanceof int[] at && dev.worldkeepers.skills.Tree.why(Keeper.local, id) == null) {
                        mc().screen.mouseClicked(at[0], at[1], 0);
                        if (mc().screen != null) mc().screen.mouseReleased(at[0], at[1], 0);
                        return id;
                    }
                } catch (ReflectiveOperationException e) {
                    return "ERROR " + e;
                }
                return "";
            });
            if (got.isEmpty()) break;
            bought.add(got);
            sleep(900);
            snap("firstmark_plan_2_bought_" + (i + 1));
        }
        until(QaStory::moved, 3);
        close();
        return "K opened the plan, clicked " + bought;
    }

    /** The first upgrade at the forge: the key on the block, then the buttons of its screen. */
    private static String upgrade() {
        Vec3 block = ask(p -> {
            for (BlockPos b : BlockPos.withinManhattan(p.blockPosition(), 10, 5, 10)) {
                JsonObject o = Content.get("blocks", BuiltInRegistries.BLOCK.getKey(p.serverLevel().getBlockState(b).getBlock()).toString());
                if (o == null || !Content.str(o, "use", "").equals("worldkeepers:forge")) continue;
                stand(p, Vec3.atBottomCenterOf(b), 1.8);
                return Vec3.atCenterOf(b);
            }
            return null;
        });
        if (block == null) return "NO FORGE near the light";
        sleep(400);
        String on = key(block);
        if (!until(() -> screen().endsWith("ForgeScreen"), 3)) return "the key met " + on + " and opened " + screen();
        sleep(600);
        snap("firstmark_forge_1_open");
        String tab = press("Upgrade");
        sleep(700);
        snap("firstmark_forge_2_upgrade");
        String make = press("Make it .*");
        sleep(1200);
        snap("firstmark_forge_3_made");
        until(QaStory::moved, 3);
        close();
        return "forge by the key, pressed " + tab + " and " + make;
    }

    /** Falls once to the first Scribble and comes back by the button. What is lost, and does the story go on? */
    private static String die() {
        if (!until(() -> ask(p -> !p.serverLevel().getEntitiesOfClass(WkMob.class, AABB.ofSize(p.position(), 32, 12, 32), m -> m.isAlive() && m.contentId().equals("worldkeepers:scribble")).isEmpty()), 12)) return "NO SCRIBBLE came, ";
        died = true;
        sleep(2500);
        snap("firstmark_scribbles_1");
        String was = ask(QaStory::kit);
        BlockPos fallen = ask(p -> p.blockPosition());
        ask(p -> {
            p.serverLevel().getEntitiesOfClass(WkMob.class, AABB.ofSize(p.position(), 32, 12, 32), m -> m.isAlive() && m.contentId().equals("worldkeepers:scribble")).stream().findFirst().ifPresent(m -> p.hurt(p.damageSources().mobAttack(m), 1000));
            return 0;
        });
        boolean fell = until(() -> screen().endsWith("DeathScreen") || client(() -> mc().screen instanceof net.minecraft.client.gui.screens.DeathScreen), 6);
        sleep(1800);
        snap("firstmark_scribbles_2_dead");
        client(() -> {
            mc().player.respawn();
            mc().setScreen(null);
            return 0;
        });
        until(() -> ask(p -> p.isAlive()) && client(() -> !(mc().screen instanceof ReceivingLevelScreen)), 15);
        sleep(4000);
        snap("firstmark_scribbles_3_back");
        List<Open> now = open();
        String is = ask(QaStory::kit);
        log("   died to a Scribble: death screen " + fell + ", back at " + ask(p -> Worldkeepers.ns(p.level()) + " " + p.blockPosition().toShortString()) + ", step " + ask(p -> Quests.state(p, quest)) + ", light " + (now.isEmpty() || now.getFirst().light == null ? "NONE" : now.getFirst().light.x() + " " + now.getFirst().light.z()) + ", bag " + (is.equals(was) ? "as before" : "BEFORE " + was + " NOW " + is));
        Vec3 grave = ask(p -> {
            for (BlockPos b : BlockPos.withinManhattan(fallen, 6, 4, 6)) if (BuiltInRegistries.BLOCK.getKey(p.serverLevel().getBlockState(b).getBlock()).getPath().contains("grave")) {
                stand(p, Vec3.atBottomCenterOf(b), 1.8);
                return Vec3.atCenterOf(b);
            }
            return null;
        });
        if (grave == null) log("   NO GRAVE near " + fallen.toShortString());
        else {
            sleep(500);
            snap("firstmark_scribbles_4_grave");
            String on = key(grave);
            sleep(1500);
            close();
            collect();
            String got = ask(QaStory::kit);
            log("   the key on " + on + " gave the things back: " + (got.equals(was) ? "all" : "NOT ALL, NOW " + got));
            snap("firstmark_scribbles_5_things");
        }
        if (!now.isEmpty() && now.getFirst().light != null) go(now.getFirst().light);
        until(() -> ask(p -> foes(p) > 0), 12);
        return "fell once and came back, ";
    }

    private static String kit(ServerPlayer p) {
        Map<String, Integer> all = new TreeMap<>();
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (!s.isEmpty()) all.merge(BuiltInRegistries.ITEM.getKey(s.getItem()).toString(), s.getCount(), Integer::sum);
        }
        return all.toString();
    }

    /** Hits as a player does: the weapon in the hand, eyes on it, the left button. */
    private static void swing(Function<ServerPlayer, WkMob> who) {
        Vec3 at = ask(p -> {
            var items = p.getInventory();
            for (int i = 0; i < 9; i++) if (items.getItem(i).getItem() instanceof dev.worldkeepers.combat.Weapon && !(items.getSelected().getItem() instanceof dev.worldkeepers.combat.Weapon)) {
                int slot = i;
                mc().execute(() -> mc().player.getInventory().selected = slot);
            }
            WkMob m = who.apply(p);
            return m == null ? null : m.position().add(0, m.getBbHeight() * .55, 0);
        });
        if (at == null) return;
        client(() -> {
            mc().player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, at);
            net.minecraft.client.KeyMapping.click(mc().options.keyAttack.getDefaultKey());
            return 0;
        });
        sleep(260);
    }

    /** Beats whoever comes for the player here, at most 40 seconds. */
    private static String skirmish() {
        Set<String> met = new TreeSet<>();
        long end = System.currentTimeMillis() + 40_000, quiet = System.currentTimeMillis() + 4000;
        while (System.currentTimeMillis() < Math.min(end, quiet) && !moved()) {
            String who = ask(p -> {
                WkMob m = p.serverLevel().getEntitiesOfClass(WkMob.class, AABB.ofSize(p.position(), 32, 12, 32), x -> x.isAlive() && x.getTarget() == p).stream().min(Comparator.comparingDouble(x -> x.distanceToSqr(p))).orElse(null);
                if (m == null) return "";
                p.setHealth(p.getMaxHealth());
                if (m.distanceTo(p) > 3) stand(p, m.position(), m.getBbWidth() / 2 + 1.6);
                if (!fresh && p.getAttackStrengthScale(.5f) >= 1) p.attack(m);
                return m.contentId();
            });
            if (fresh && !who.isEmpty()) swing(p -> p.serverLevel().getEntitiesOfClass(WkMob.class, AABB.ofSize(p.position(), 32, 12, 32), x -> x.isAlive() && x.getTarget() == p).stream().min(Comparator.comparingDouble(x -> x.distanceToSqr(p))).orElse(null));
            if (!who.isEmpty()) {
                met.add(who);
                quiet = System.currentTimeMillis() + 3000;
            }
            sleep(80);
        }
        return met.isEmpty() ? "" : "fought " + met + ", ";
    }

    private static String fight(String id, int n) {
        boolean there = until(() -> ask(p -> MobSystem.find(p.serverLevel(), id) != null), 8);
        boolean woke = there && until(() -> ask(p -> MobSystem.find(p.serverLevel(), id) instanceof WkMob m && m.state() != WkMob.State.SLEEP && m.getTarget() != null), 6);
        if (!woke) ask(p -> {
            if (n == 1) MobSystem.wake(p, id);
            else for (int i = 0; i < n; i++) MobSystem.spawn(p.serverLevel(), id, p.blockPosition().offset(3 + i, 1, 0));
            return 0;
        });
        String start = there ? woke ? "woke by itself" : "had to be woken" : "was not at the light";
        // The note with the trick, if there is one.
        sleep(1200);
        snap(String.format("%s_%02d_%s_note", quest.substring(0, quest.indexOf(':')), number, step));
        ask(p -> {
            p.server.tickRateManager().setTickRate(60);
            return 0;
        });
        int[] hits = new int[1];
        Set<String> seen = new LinkedHashSet<>();
        long end = System.currentTimeMillis() + (fresh ? 150_000 : 75_000);
        while (System.currentTimeMillis() < end && !moved()) {
            ask(p -> {
                p.setHealth(p.getMaxHealth());
                p.getFoodData().setFoodLevel(20);
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 3, true, false));
                if (!(MobSystem.find(p.serverLevel(), id) instanceof WkMob m)) return 0;
                seen.add(m.state() + "/" + m.phase());
                Vec3 d = m.position().subtract(p.position());
                if (d.horizontalDistance() - m.getBbWidth() / 2 > 3 || Math.abs(d.y) > 2) stand(p, m.position(), m.getBbWidth() / 2 + 1.8);
                if (fresh) hits[0]++;
                else if (p.getAttackStrengthScale(.5f) >= 1) {
                    p.attack(m);
                    hits[0]++;
                }
                return 0;
            });
            if (fresh) swing(p -> MobSystem.find(p.serverLevel(), id));
            sleep(40);
        }
        String left = ask(p -> {
            p.server.tickRateManager().setTickRate(20);
            return MobSystem.find(p.serverLevel(), id) instanceof WkMob m ? ", left " + m.state() + " phase " + m.phase() + " health " + Math.round(m.getHealth()) + " of " + Math.round(m.getMaxHealth()) : ", gone";
        });
        return start + ", " + hits[0] + " hits, states " + seen + left;
    }

    /** As test/CampaignTests does it. */
    private static void force(ServerPlayer p, Quests.Goal g) {
        switch (g.kind()) {
            case "have", "bring" -> StorySystem.give(p, StorySystem.stack(g.id() + "*" + g.n()));
            case "fact" -> Facts.set(p.server, g.id(), g.extra().split("\\|")[0].replaceAll("[<>=]", ""));
            case "boss" -> {
                String ns = g.id().substring(0, g.id().indexOf(':'));
                Facts.set(p.server, ns + ":boss_" + g.id().substring(ns.length() + 1), "beaten");
                for (JsonElement e : Content.list(Content.get("mobs", g.id()), "first")) if (e.isJsonPrimitive() && e.getAsString().contains(":")) StorySystem.give(p, StorySystem.stack(e.getAsString()));
                if (MobSystem.find(p.serverLevel(), g.id()) instanceof WkMob m) m.discard();
                Hooks.signal(p, "boss:" + g.id());
            }
            default -> {
                if (g.id().equals("worldkeepers:class_chosen")) Keeper.of(p).tag().putString("class", "swordsman");
                Hooks.signal(p, g.kind().equals("signal") ? g.id() : g.kind() + ":" + g.id(), g.n());
            }
        }
        if (g.kind().equals("bring")) Hooks.signal(p, "bring:" + g.id(), g.n());
    }

    // --- feet and eyes ------------------------------------------------------------------------------------------------
    private static void go(UiClient.Target t) {
        if (!ask(p -> Worldkeepers.ns(p.level()).equals(t.ns()))) {
            ask(p -> {
                WorldSystem.warp(p, t.ns());
                return 0;
            });
            until(() -> ask(p -> Worldkeepers.ns(p.level()).equals(t.ns())), 40);
            sleep(3000);
        }
        for (int i = 0; i < 2; i++) {
            ask(p -> {
                p.stopRiding();
                p.serverLevel().getChunk(new BlockPos(t.x(), t.y(), t.z()));
                stand(p, new Vec3(t.x() + .5, t.y(), t.z() + .5), 1.5);
                return 0;
            });
            sleep(1500);
        }
    }

    /** Free ground about r away from a place, looking at it. */
    private static void stand(ServerPlayer p, Vec3 to, double r) {
        ServerLevel l = p.serverLevel();
        BlockPos c = BlockPos.containing(to), best = null;
        int w = (int) Math.ceil(r) + 2;
        double least = 1e9;
        for (BlockPos b : BlockPos.betweenClosed(c.offset(-w, -3, -w), c.offset(w, 3, w))) {
            double off = Math.abs(Math.sqrt(b.distSqr(c)) - r) + 1.5 * Math.abs(b.getY() - c.getY());
            if (off >= least || !open(l, b)) continue;
            // A place from where one sees it goes before one behind a wall.
            Vec3 eye = Vec3.atBottomCenterOf(b).add(0, 1.6, 0), goal = to.add(0, .6, 0);
            var hit = l.clip(new net.minecraft.world.level.ClipContext(eye, goal, net.minecraft.world.level.ClipContext.Block.OUTLINE, net.minecraft.world.level.ClipContext.Fluid.NONE, p));
            if (hit.getType() != net.minecraft.world.phys.HitResult.Type.MISS && hit.getLocation().distanceTo(goal) > 1.1) off += 5;
            if (off >= least) continue;
            least = off;
            best = b.immutable();
        }
        Vec3 from = best == null ? to : Vec3.atBottomCenterOf(best), d = to.add(0, .8, 0).subtract(from.add(0, 1.6, 0));
        p.teleportTo(l, from.x, from.y, from.z, (float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG), (float) (-Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG));
    }

    private static boolean open(ServerLevel l, BlockPos b) {
        for (int i = 0; i < 2; i++) if (!l.getBlockState(b.above(i)).getCollisionShape(l, b.above(i)).isEmpty() || !l.getFluidState(b.above(i)).isEmpty()) return false;
        return !l.getBlockState(b.below()).getCollisionShape(l, b.below()).isEmpty();
    }

    private static int foes(ServerPlayer p) {
        return p.serverLevel().getEntitiesOfClass(Mob.class, AABB.ofSize(p.position(), 48, 32, 48), m -> m.getTarget() == p).size();
    }

    private static String around(ServerPlayer p) {
        Set<String> who = new LinkedHashSet<>(), what = new LinkedHashSet<>();
        for (Entity e : p.serverLevel().getEntities(p, AABB.ofSize(p.position(), 16, 10, 16), e -> true)) who.add(e instanceof WkMob m ? m.contentId() : BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath());
        for (ItemStack s : p.getInventory().items) if (!s.isEmpty()) what.add(BuiltInRegistries.ITEM.getKey(s.getItem()).toString() + "*" + s.getCount());
        return Worldkeepers.ns(p.level()) + " " + p.blockPosition().toShortString() + ", near " + who.stream().limit(8).toList() + ", bag " + what.stream().limit(14).toList();
    }

    private static void snap(String name) {
        until(() -> client(() -> mc().levelRenderer.hasRenderedAllSections() && !(mc().screen instanceof ReceivingLevelScreen)), 5);
        client(() -> {
            Screenshot.grab(new File(System.getProperty("harness.out")), name + ".png", mc().getMainRenderTarget(), c -> {});
            return 0;
        });
    }

    private static String screen() {
        return client(() -> mc().screen == null ? "none" : mc().screen.getClass().getName().replaceFirst(".*\\.", ""));
    }

    private static void close() {
        client(() -> {
            if (mc().screen != null && !(mc().screen instanceof ReceivingLevelScreen)) mc().setScreen(null);
            return 0;
        });
    }

    // --- the two sides of the game ------------------------------------------------------------------------------------
    private static void log(String s) {
        System.out.println("QA " + s);
    }

    private static Minecraft mc() {
        return Minecraft.getInstance();
    }

    private static <T> T ask(Function<ServerPlayer, T> f) {
        MinecraftServer s = mc().getSingleplayerServer();
        Supplier<T> job = () -> f.apply(s.getPlayerList().getPlayers().getFirst());
        return s.isSameThread() ? job.get() : s.submit(job).join();
    }

    private static <T> T client(Supplier<T> f) {
        return mc().submit(f).join();
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
    }

    private static boolean until(BooleanSupplier done, int seconds) {
        for (long end = System.currentTimeMillis() + seconds * 1000L; System.currentTimeMillis() < end; sleep(150)) if (done.getAsBoolean()) return true;
        return done.getAsBoolean();
    }
}
