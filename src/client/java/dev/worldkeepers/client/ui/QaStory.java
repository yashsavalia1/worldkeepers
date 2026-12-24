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
    private static boolean fresh, died, many;

    private QaStory() {}

    public static void init() {
        for (String w : WORLDS) script("qa_story_" + w, () -> play(w));
        net.fabricmc.fabric.api.event.player.UseItemCallback.EVENT.register((player, level, hand) -> {
            if (player instanceof ServerPlayer) USED.add(BuiltInRegistries.ITEM.getKey(player.getItemInHand(hand).getItem()).toString());
            return net.minecraft.world.InteractionResultHolder.pass(player.getItemInHand(hand));
        });
        script("qa_ropes", QaStory::ropes);
        script("qa_stuck", QaStory::lostPart);
        script("qa_heat", QaStory::heat);
        script("qa_guests", QaStory::guests);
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

    /** Presses the key for use once the cross hair really is on this creature, which may be walking. */
    private static String keyOn(Entity who, double r) {
        for (int i = 0; i < 12; i++) {
            if (i % 4 == 0) {
                ask(p -> {
                    stand(p, who.position(), r);
                    return 0;
                });
                sleep(250);
            }
            String on = client(() -> {
                Entity e = mc().level.getEntity(who.getId());
                if (e == null) return "";
                mc().player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, e.position().add(0, e.getBbHeight() * .55, 0));
                mc().gameRenderer.pick(1);
                if (!(mc().hitResult instanceof net.minecraft.world.phys.EntityHitResult hit) || hit.getEntity() != e) return "";
                net.minecraft.client.KeyMapping.click(mc().options.keyUse.getDefaultKey());
                return "it";
            });
            if (!on.isEmpty()) return who instanceof WkMob m ? m.contentId() : who.getType().toShortString();
            sleep(100);
        }
        return "nothing, twelve tries";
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
            many = g.n() > 1;
            // The journal says it in so many words: asleep or awake is wrong for this.
            UiClient.Target light = o.light;
            if (says.matches("(?s).*You are (awake|asleep).*Dream Lantern.*")) {
                tried.add(lantern());
                Open now = open().stream().filter(x -> x.id.equals(o.id)).findFirst().orElse(o);
                light = now.light;
                if (light != null) go(light);
            }
            for (int i = 0; i <= Math.min(g.n(), 6) && !moved(); i++) {
                tried.add(hand(g, light, json));
                if (moved() || carried) break;
                sleep(600);
                int now = open().stream().filter(x -> x.id.equals(o.id)).mapToInt(Open::have).findFirst().orElse(0);
                if (now <= have) break;
                tried.add(have + " to " + now + " of " + g.n());
                have = now;
                if (light != null) go(light);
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

    private static final Set<String> USED = java.util.concurrent.ConcurrentHashMap.newKeySet(), ALSO = new HashSet<>();

    // --- hands --------------------------------------------------------------------------------------------------------
    private static String hand(Quests.Goal g, UiClient.Target t, JsonObject json) {
        String pin = Content.str(json, "pin", ""), full = pin.isEmpty() || pin.contains(":") ? pin : quest.substring(0, quest.indexOf(':') + 1) + pin, tried = "";
        if (g.kind().equals("vote")) {
            boolean asked = until(() -> screen().contains("Vote") || moved(), 4);
            // Who holds the vote opens it when one talks to them.
            if (!asked && Content.get("npcs", full) != null) {
                tried = talk(full);
                asked = until(() -> screen().contains("Vote") || moved(), 3);
            }
            if (!asked) {
                tried += use(true);
                asked = screen().contains("Vote");
            }
            if (!moved() && !asked) ask(p -> {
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
            return (asked ? "asked by the game, " + tried : "the script opened the vote, " + tried) + ", screen " + open;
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
        if (g.id().startsWith("last_migration:reached_")) return tried + march();
        if (g.id().startsWith("bone_orchard:saw_") || g.id().equals("bone_orchard:stayed")) return tried + memory();
        if (g.kind().equals("visit")) return until(QaStory::moved, 6) ? "being there" : "stood at the light for 6 s";
        // No light: the thing for it is in the bag, or whoever it needs is around.
        if (t == null) return tried + "no light, " + use(false);
        if (until(QaStory::moved, 3)) return tried + "being there";
        if (open().stream().anyMatch(o -> o.id.equals(step) && o.light != null && !o.light.equals(t))) return tried + "the light moved on";
        if (g.id().equals("firstmark:first_upgrade")) return tried + upgrade();
        if (g.id().equals("workshop:forged")) return tried + upgrade(new String[][]{{"Upgrade", "Make it .*"}, {"Weapons", "Forge it"}, {"Armour", "Forge it"}});
        if (g.id().equals("firstmark:first_win") && !died) tried += die();
        String fought = skirmish();
        tried += fought;
        if (moved()) return tried;
        String found = collect();
        if (again && t != null && says.matches("(?is).*\\b(pick up|lie|lies|find|look for|search)\\b.*")) {
            tried += wander();
            if (moved()) return tried;
            go(t);
        }
        tried += found;
        if (until(QaStory::moved, found.isEmpty() ? 0 : 2)) return tried;
        // The marker may lead on now, from a part on the floor to the place where it belongs.
        if (!found.isEmpty() && open().stream().noneMatch(o -> o.id.equals(step) && t.equals(o.light))) return tried + "the light moved on";
        if (!fought.isEmpty() || !found.isEmpty()) go(t);
        if (g.id().equals("sleeping_kingdom:three_follow")) {
            // Each is asked once, a second click sends them away.
            List<WkMob> guests = ask(p -> p.serverLevel().getEntitiesOfClass(WkMob.class, AABB.ofSize(p.position(), 80, 16, 80), m -> m.contentId().equals("sleeping_kingdom:guest")).stream().sorted(Comparator.comparingDouble(m -> m.distanceToSqr(p))).toList());
            for (WkMob m : guests.subList(0, Math.min(3, guests.size()))) {
                touch(m, 2);
                sleep(900);
            }
            until(QaStory::moved, 12);
            return tried + "asked 3 of " + guests.size() + " guests within 40 blocks";
        }
        if (g.id().equals("museum:hall")) return tried + twice("museum:hall_bell_a", "museum:hall_bell_b", true);
        if (g.id().equals("museum:beam")) return tried + twice("museum:beam_a", "museum:beam_b", false);
        return tried + use(false);
    }

    /** Talks like somebody who asks everything once, by the keys of the screen. */
    private static String talk(String npc) {
        long since = System.currentTimeMillis();
        if (!until(() -> ask(p -> MobSystem.find(p.serverLevel(), npc) != null), 25)) return npc + " IS NOT THERE for 25 s, home " + ask(p -> String.valueOf(MobSystem.home(p.server, npc))) + ", ";
        long waited = (System.currentTimeMillis() - since) / 1000;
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
            if (screen().contains("Vote")) break;
            if (client(() -> mc().screen != null && mc().screen.getClass().getSimpleName().equals("ClassScreen"))) snap("firstmark_class_book");
            if (client(QaStory::becomes)) {
                said.add("(a class from the book)");
                sleep(1500);
                snap("firstmark_after_class_" + screen());
            }
            close();
            until(QaStory::moved, 1);
        }
        return (waited > 3 ? npc + " came only after " + waited + " s, " : "") + "talked to " + npc + " (right-click showed " + shown + ", said " + said.stream().limit(9).toList() + "), ";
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

    private static int followers() {
        return ask(p -> {
            try {
                var m = Class.forName("dev.worldkeepers.worlds.SleepingKingdom").getDeclaredMethod("followers", ServerPlayer.class);
                m.setAccessible(true);
                return (Integer) m.invoke(null, p);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        });
    }

    /** qa_guests: does a guest follow after one press of the use key, with the cross hair on them? */
    private static void guests() {
        ask(p -> {
            Facts.set(p.server, "sleeping_kingdom:gate", "open");
            p.setGameMode(GameType.SURVIVAL);
            WorldSystem.warp(p, "sleeping_kingdom");
            return 0;
        });
        until(() -> ask(p -> Worldkeepers.ns(p.level()).equals("sleeping_kingdom")) && client(() -> !(mc().screen instanceof ReceivingLevelScreen)), 60);
        sleep(6000);
        quest = "sleeping_kingdom:bed_forty_one";
        ask(p -> {
            Quests.start(p, quest);
            for (String s : List.of("met_mabel", "asleep", "at_far_side", "back_in_bed")) Hooks.signal(p, "sleeping_kingdom:" + s);
            return 0;
        });
        sleep(2000);
        before = ask(p -> Quests.state(p, quest));
        Open o = open().getFirst();
        step = o.id;
        log("guests: at " + before);
        go(o.light);
        log("guests: " + lantern());
        o = open().getFirst();
        if (o.light != null) go(o.light);
        List<WkMob> all = ask(p -> p.serverLevel().getEntitiesOfClass(WkMob.class, AABB.ofSize(p.position(), 80, 16, 80), m -> m.contentId().equals("sleeping_kingdom:guest")).stream().sorted(Comparator.comparingDouble(m -> m.distanceToSqr(p))).toList());
        log("guests: " + all.size() + " are here, " + followers() + " follow");
        if (Boolean.getBoolean("qa.repaired") || System.getenv("WK_QA") == null || System.getenv("WK_QA").isEmpty()) {
            repaired(all);
            return;
        }
        // 1. An empty hand and the use key. 2. Half a click, as one message. 3. The lantern in the hand. 4. Straight to the bridge.
        for (int way = 1; way <= 3 && way <= all.size(); way++) {
            WkMob m = all.get(way - 1);
            int hand = way == 3 ? lanternSlot() : ask(p -> p.getInventory().getItem(8).isEmpty() ? 8 : 7);
            client(() -> {
                mc().player.getInventory().selected = hand;
                return 0;
            });
            sleep(400);
            Vec3 face = ask(p -> {
                stand(p, m.position(), 2);
                return m.position().add(0, m.getBbHeight() * .7, 0);
            });
            sleep(400);
            String on = "one message";
            if (way == 2) client(() -> {
                Entity e = mc().level.getEntity(m.getId());
                if (e != null) mc().gameMode.interact(mc().player, e, InteractionHand.MAIN_HAND);
                return 0;
            });
            else on = key(face);
            sleep(1200);
            log("guests: way " + way + ", in the hand " + ask(p -> BuiltInRegistries.ITEM.getKey(p.getMainHandItem().getItem()).toString()) + ", cross hair on " + on + ", now " + followers() + " follow, player at " + ask(p -> p.blockPosition().toShortString()));
            snap("guests_way_" + way);
        }
        if (ask(p -> p.getX() < 4096)) log("guests: " + lantern());
        client(() -> {
            mc().player.getInventory().selected = 8;
            return 0;
        });
        BlockPos bridge = WorldSystem.find(mc().getSingleplayerServer(), "sleeping_kingdom:footbridge");
        ask(p -> {
            stand(p, new Vec3(bridge.getX() % 8192 + 8192.5, bridge.getY(), bridge.getZ() + .5), 2);
            return 0;
        });
        sleep(2500);
        log("guests: at the bridge " + ask(p -> p.blockPosition().toShortString()) + ", step " + ask(p -> Quests.state(p, quest)));
        for (int i = 0; i < 3 && !moved(); i++) {
            Vec3 plank = ask(p -> {
                for (BlockPos b : BlockPos.withinManhattan(p.blockPosition(), 8, 4, 8)) if (BuiltInRegistries.BLOCK.getKey(p.serverLevel().getBlockState(b).getBlock()).toString().equals("sleeping_kingdom:hearsay")) {
                    stand(p, Vec3.atBottomCenterOf(b), 2);
                    return Vec3.atCenterOf(b);
                }
                return null;
            });
            if (plank == null) {
                log("guests: NO PLANKS to click on");
                break;
            }
            sleep(500);
            log("guests: pressed on " + key(plank));
            until(QaStory::moved, 14);
        }
        snap("guests_bridge");
        log("guests: " + (moved() ? "the bridge leads on, now " + ask(p -> Quests.state(p, quest)) : "FAIL the bridge does not lead on either"));
    }

    /** With the repair: the lantern in the hand, three guests, one press each. Then one of them again. Then the bridge. */
    private static void repaired(List<WkMob> all) {
        // First a click that misses: beside the guest, into the air, with the lantern.
        WkMob near = all.getFirst();
        int lamp = lanternSlot();
        client(() -> {
            mc().player.getInventory().selected = lamp;
            return 0;
        });
        String missed = "";
        for (int i = 0; i < 8 && missed.isEmpty(); i++) {
            Vec3 beside = ask(p -> {
                stand(p, near.position(), 3);
                Vec3 to = near.position().subtract(p.position()).multiply(1, 0, 1).normalize();
                return near.position().add(new Vec3(-to.z, 0, to.x).scale(1.1)).add(0, 1.6, 0);
            });
            sleep(250);
            missed = client(() -> {
                mc().player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, beside);
                mc().gameRenderer.pick(1);
                if (mc().hitResult != null && mc().hitResult.getType() != net.minecraft.world.phys.HitResult.Type.MISS) return "";
                net.minecraft.client.KeyMapping.click(mc().options.keyUse.getDefaultKey());
                return "into the air, " + Math.round(mc().player.distanceTo(near) * 10) / 10. + " blocks from the guest";
            });
        }
        sleep(1600);
        snap("repaired_0_missed");
        log("repaired: missed on purpose (" + missed + "), " + (ask(p -> p.getX() > 4096) ? "still asleep" : "AWAKE") + ", " + followers() + " follow");
        if (ask(p -> p.getX() < 4096)) log("repaired: " + lantern());
        for (int i = 0; i < 4 && i <= all.size(); i++) {
            WkMob m = all.get(i == 3 ? 0 : i);
            int hand = lanternSlot();
            client(() -> {
                mc().player.getInventory().selected = hand;
                return 0;
            });
            sleep(300);
            String on = keyOn(m, 2);
            sleep(1300);
            log("repaired: " + (i == 3 ? "the first guest again" : "guest " + (i + 1)) + ", in the hand " + ask(p -> BuiltInRegistries.ITEM.getKey(p.getMainHandItem().getItem()).toString()) + ", cross hair on " + on + ", now " + followers() + " follow, " + (ask(p -> p.getX() > 4096) ? "asleep" : "AWAKE") + ", step " + ask(p -> Quests.state(p, quest)));
            snap("repaired_" + (i + 1));
        }
        log("repaired: " + (until(QaStory::moved, 5) ? "the step goes on" : "FAIL the step stays"));
        // The one who was sent to stay is asked again, then all go to the bridge, and the planks are clicked with the lantern still in the hand.
        keyOn(all.getFirst(), 2);
        sleep(1500);
        BlockPos bridge = WorldSystem.find(mc().getSingleplayerServer(), "sleeping_kingdom:footbridge");
        for (int i = 0; i < 3 && ask(p -> Quests.state(p, quest)).equals("step:nods"); i++) {
            ask(p -> {
                stand(p, new Vec3(bridge.getX() % 8192 + 8192.5, bridge.getY(), bridge.getZ() + .5), 2);
                return 0;
            });
            sleep(7000);
            Vec3 plank = ask(p -> {
                for (BlockPos b : BlockPos.withinManhattan(p.blockPosition(), 8, 4, 8)) if (BuiltInRegistries.BLOCK.getKey(p.serverLevel().getBlockState(b).getBlock()).toString().equals("sleeping_kingdom:hearsay")) {
                    stand(p, Vec3.atBottomCenterOf(b), 2);
                    return Vec3.atCenterOf(b);
                }
                return null;
            });
            if (plank == null) {
                log("repaired: NO PLANKS at the bridge");
                break;
            }
            sleep(500);
            int come = followers();
            String on = key(plank);
            sleep(1500);
            log("repaired: at the bridge with " + come + " followers, " + ask(p -> BuiltInRegistries.ITEM.getKey(p.getMainHandItem().getItem()).toString()) + " in the hand, pressed on " + on + ", " + (ask(p -> p.getX() > 4096) ? "still asleep" : "AWAKE"));
            until(() -> !ask(p -> Quests.state(p, quest)).equals("step:nods"), 14);
            if (ask(p -> p.getX() < 4096)) log("repaired: " + lantern());
        }
        snap("repaired_bridge");
        log("repaired: the quest is at " + ask(p -> Quests.state(p, quest)));
    }

    private static int lanternSlot() {
        return ask(p -> {
            for (int i = 0; i < 9; i++) if (BuiltInRegistries.ITEM.getKey(p.getInventory().getItem(i).getItem()).toString().equals("sleeping_kingdom:dream_lantern")) return i;
            return 0;
        });
    }

    /** qa_heat: First Heat by itself, with what One Short pays. */
    private static void heat() {
        ask(p -> {
            for (String f : List.of("museum:gate=open", "workshop:gate=open", "workshop:forge=lit", "worldkeepers:act=1", "buried_sun:gate=open", "last_migration:gate=open", "sleeping_kingdom:gate=open")) Facts.set(p.server, f.split("=")[0], f.split("=")[1]);
            p.setGameMode(GameType.SURVIVAL);
            WorldSystem.warp(p, "workshop");
            return 0;
        });
        until(() -> ask(p -> Worldkeepers.ns(p.level()).equals("workshop")) && client(() -> !(mc().screen instanceof ReceivingLevelScreen)), 60);
        sleep(6000);
        ask(p -> {
            for (var r : Content.list(Content.get("quests", "workshop:one_short"), "reward")) if (r.getAsString().matches("[a-z_]+:[a-z_]+(\\*\\d+)?")) StorySystem.give(p, StorySystem.stack(r.getAsString()));
            StorySystem.give(p, StorySystem.stack("worldkeepers:keeper_sword"));
            Quests.start(p, "workshop:first_heat");
            return 0;
        });
        sleep(1500);
        log("bag " + ask(QaStory::kit));
        for (int i = 0; i < 6 && ask(p -> Quests.state(p, "workshop:first_heat")).matches("step:(work|ask|ring)"); i++) if (!step("workshop:first_heat")) return;
        log("First Heat is at " + ask(p -> Quests.state(p, "workshop:first_heat")));
    }

    private static int have(String item) {
        return ask(p -> things(p).getOrDefault(item, 0));
    }

    private static void lose(String item) {
        ask(p -> {
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (BuiltInRegistries.ITEM.getKey(p.getInventory().getItem(i).getItem()).toString().equals(item)) p.getInventory().setItem(i, ItemStack.EMPTY);
            return 0;
        });
    }

    /** qa_stuck: the stove door is picked up and lost. Does the floor give it back, and does "I am stuck" in the journal? */
    private static void lostPart() {
        ask(p -> {
            Facts.set(p.server, "museum:gate", "open");
            Facts.set(p.server, "workshop:gate", "open");
            p.setGameMode(GameType.SURVIVAL);
            WorldSystem.warp(p, "workshop");
            return 0;
        });
        until(() -> ask(p -> Worldkeepers.ns(p.level()).equals("workshop")) && client(() -> !(mc().screen instanceof ReceivingLevelScreen)), 60);
        sleep(6000);
        quest = "workshop:one_short";
        ask(p -> {
            Quests.start(p, quest);
            return 0;
        });
        for (String s : List.of("workshop:boards", "workshop:bridge_home", "workshop:met_spare")) {
            ask(p -> {
                Hooks.signal(p, s, 3);
                return 0;
            });
            sleep(1200);
        }
        before = ask(p -> Quests.state(p, quest));
        String item = "workshop:stove_door";
        // First: does anything around the forge or on the way take the door or the cutting out of the hand?
        for (Open o : open()) if (o.light != null) {
            go(o.light);
            for (String thing : List.of(item, "workshop:pump_handle", "workshop:cutting")) ask(p -> {
                if (!things(p).containsKey(thing)) StorySystem.give(p, StorySystem.stack(thing));
                return 0;
            });
            log("lost part: at the light of " + o.id + " with " + ask(QaStory::kit));
            step = o.id;
            says = "";
            String did = use(false);
            log("lost part: " + did + ", left " + ask(QaStory::kit));
            if (moved()) {
                log("lost part: the step went on by that");
                break;
            }
        }
        ask(p -> {
            p.getInventory().clearContent();
            return 0;
        });
        sleep(1500);
        before = ask(p -> Quests.state(p, quest));
        Open stove = open().stream().filter(o -> o.id.equals("stove")).findFirst().orElse(null);
        log("lost part: state " + before + ", light of the stove " + (stove == null ? "NONE" : stove.light));
        if (stove == null || stove.light == null) return;
        // Where the door lies, not where it belongs: the light shows that once nobody has it.
        lose(item);
        sleep(2500);
        UiClient.Target floorAt = open().stream().filter(o -> o.id.equals("stove")).map(Open::light).findFirst().orElse(stove.light);
        go(floorAt);
        log("lost part: at " + floorAt.x() + " " + floorAt.y() + " " + floorAt.z() + ", picked up from the floor " + have(item));
        lose(item);
        long from = System.currentTimeMillis();
        boolean floor = until(() -> {
            sleep(2500);
            go(floorAt);
            return have(item) > 0;
        }, 60);
        log("lost part: the floor gave it back: " + floor + ", after " + (System.currentTimeMillis() - from) / 1000 + " s, player at " + ask(p -> p.blockPosition().toShortString()));
        // Lost once more, and asked at once, before the floor has it again.
        if (floor) {
            lose(item);
            ask(p -> {
                stand(p, p.position().add(14, 0, 0), 1);
                return 0;
            });
        }
        for (int i = 1; i <= 2 && have(item) == 0; i++) {
            client(() -> {
                StoryClient.stuck();
                return 0;
            });
            sleep(3500);
            snap("stuck_" + i);
            log("lost part: asked \"I am stuck\" " + i + " times, has it " + have(item) + ", stands at " + ask(p -> p.blockPosition().toShortString()));
        }
        if (have(item) == 0) log("lost part: FAIL \"I am stuck\" does not give it back, " + (System.currentTimeMillis() - from) / 1000 + " s after the loss");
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

    /** The right-click a player's game sends. Creatures that listen to the event of it hear nothing of a call on the server. */
    private static void touch(Entity who, double r) {
        // With something in the hand that can be used: does it go off by the same click?
        String held = ask(p -> {
            stand(p, who.position(), r);
            var bag = p.getInventory();
            for (int i = 0; i < bag.items.size(); i++) if (Content.get("items", BuiltInRegistries.ITEM.getKey(bag.items.get(i).getItem()).toString()) instanceof JsonObject o && !Content.str(o, "use", "").isEmpty()) {
                swap(bag, bag.selected, i);
                p.inventoryMenu.broadcastChanges();
                return Content.str(o, "id", "");
            }
            return "";
        });
        sleep(350);
        USED.clear();
        String on = keyOn(who, r), name = who instanceof WkMob m ? m.contentId() : who.getType().toShortString();
        sleep(350);
        if (!held.isEmpty() && USED.contains(held) && ALSO.add(name + held)) log("   CLICK on " + name + " (cross hair on " + on + ") also used " + held);
        if (on.equals(name)) return;
        boolean sent = client(() -> {
            Entity e = mc().level.getEntity(who.getId());
            if (e == null) return false;
            if (!mc().gameMode.interactAt(mc().player, e, new net.minecraft.world.phys.EntityHitResult(e), InteractionHand.MAIN_HAND).consumesAction()) mc().gameMode.interact(mc().player, e, InteractionHand.MAIN_HAND);
            return true;
        });
        if (!sent) ask(p -> {
            p.interactOn(who, InteractionHand.MAIN_HAND);
            return 0;
        });
    }

    private static void click(ServerPlayer p, BlockPos b, ItemStack with) {
        inHand(p, with, () -> p.gameMode.useItemOn(p, p.level(), p.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(b), Direction.UP, b, false)));
    }

    /** Takes it from the bag into the hand, and changes back afterwards. What is used without being held costs what is held instead. */
    private static void inHand(ServerPlayer p, ItemStack with, Runnable use) {
        var bag = p.getInventory();
        int hand = bag.selected, slot = -1;
        for (int i = 0; i < bag.items.size(); i++) if (bag.items.get(i) == with && i != hand) slot = i;
        // An empty hand: what was in it waits in a free slot.
        if (with.isEmpty()) slot = bag.getSelected().isEmpty() ? -1 : bag.getFreeSlot();
        if (slot >= 0) swap(bag, hand, slot);
        use.run();
        if (slot >= 0) swap(bag, hand, slot);
    }

    private static void swap(net.minecraft.world.entity.player.Inventory bag, int a, int b) {
        ItemStack x = bag.items.get(a);
        bag.items.set(a, bag.items.get(b));
        bag.items.set(b, x);
    }

    /** Takes all out of a chest that is open. */
    private static void empty(ServerPlayer p) {
        if (!(p.containerMenu instanceof net.minecraft.world.inventory.ChestMenu m)) return;
        for (int i = 0; i < m.getContainer().getContainerSize(); i++) if (m.getSlot(i).hasItem()) m.clicked(i, 0, net.minecraft.world.inventory.ClickType.QUICK_MOVE, p);
        p.closeContainer();
    }

    /** Walks all over the floor around the light, for things that only show when one comes near. */
    private static String wander() {
        List<BlockPos> floor = ask(p -> {
            List<BlockPos> out = new ArrayList<>();
            BlockPos c = p.blockPosition();
            for (int x = -10; x <= 10; x++) for (int z = -10; z <= 10; z++) for (int y = 2; y >= -2; y--) if (open(p.serverLevel(), c.offset(x, y, z))) {
                out.add(c.offset(x, y, z));
                break;
            }
            return out;
        });
        var was = ask(QaStory::things);
        for (int i = 0; i < floor.size() && !moved(); i += 2) {
            BlockPos b = floor.get(i);
            ask(p -> {
                p.teleportTo(p.serverLevel(), b.getX() + .5, b.getY() + .1, b.getZ() + .5, 0, 0);
                return 0;
            });
            sleep(90);
        }
        until(QaStory::moved, 2);
        return "walked the floor, found " + ask(p -> things(p).keySet().stream().filter(k -> !was.containsKey(k)).toList()) + ", ";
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
        for (ItemStack i : p.getInventory().items) if (!i.isEmpty() && bag.size() < 14 && !i.has(net.minecraft.core.component.DataComponents.FOOD) && !BuiltInRegistries.ITEM.getKey(i.getItem()).toString().matches(says.contains("Dream Lantern") ? "minecraft:.*(torch|_bed|lantern)" : "minecraft:.*(torch|_bed|lantern)|sleeping_kingdom:dream_lantern")) bag.putIfAbsent(i.getItem(), i);
        return List.copyOf(bag.values());
    }

    /** Right-clicks what is near: people and things first, then blocks that are no plain ground, with an empty hand and with what the bag holds. */
    private static String use(boolean blocksOnly) {
        List<String> did = new ArrayList<>();
        Vec3 home = ask(p -> p.position());
        // Who stands at the light is spoken to, properly.
        if (!blocksOnly) for (String who : ask(p -> p.serverLevel().getEntitiesOfClass(WkMob.class, AABB.ofSize(p.position(), 10, 6, 10), m -> Content.get("npcs", m.contentId()) != null && !m.contentId().equals("workshop:jot")).stream()
                .sorted(Comparator.comparingDouble(m -> m.distanceToSqr(p))).map(WkMob::contentId).distinct().limit(3).toList())) {
            if (moved()) break;
            did.add(talk(who));
        }
        if (moved()) return String.join("", did);
        int met = 0, wide = again || many ? 28 : 12;
        if (!blocksOnly) for (Entity e : ask(p -> List.copyOf(p.serverLevel().getEntities(p, AABB.ofSize(p.position(), wide, 8, wide), x -> true)))) {
            if (met++ > (many || again ? 11 : 5) || moved()) break;
            var was = ask(QaStory::things);
            touch(e, 2);
            sleep(150);
            String took = ask(p -> lost(p, was));
            if (!took.isEmpty()) log("   " + (e instanceof WkMob m ? m.contentId() : e.getType().toShortString()) + took);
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
            if (again) {
                Collections.reverse(some);
                // Up the stairs or round the corner: whatever can be used at all, and nothing twice.
                Set<String> seen = new HashSet<>();
                BlockPos.betweenClosedStream(c.offset(-24, -8, -24), c.offset(24, 24, 24)).filter(b -> Content.get("blocks", BuiltInRegistries.BLOCK.getKey(p.serverLevel().getBlockState(b).getBlock()).toString()) instanceof JsonObject o && !Content.str(o, "use", "").isEmpty())
                        .map(BlockPos::immutable).sorted(Comparator.comparingDouble(b -> b.distSqr(c))).filter(b -> !some.contains(b) && seen.add(BuiltInRegistries.BLOCK.getKey(p.serverLevel().getBlockState(b).getBlock()).toString())).limit(16).forEach(some::add);
            }
            // A gate is large and stands behind its light: the nearest pane at the bottom, after everything else.
            if (says.matches("(?is).*\\b(through|door|doors|gate|gateway|gateways|inside|into|enter|leads?)\\b.*")) BlockPos.betweenClosedStream(c.offset(-16, -4, -16), c.offset(16, 6, 16)).filter(b -> p.serverLevel().getBlockState(b).getBlock() instanceof dev.worldkeepers.world.Gate).map(BlockPos::immutable)
                    .min(Comparator.comparingDouble(b -> b.distSqr(c) + Math.max(0, b.getY() - c.getY()) * 50)).ifPresent(some::add);
            return some;
        });
        boolean sneak = says.toLowerCase(Locale.ROOT).matches("(?s).*\\b(sneak|crouch).*");
        // Things that are used in the air, looking at the light.
        ask(p -> {
            p.setShiftKeyDown(sneak);
            for (ItemStack i : bag(p)) if (!i.isEmpty() && !BuiltInRegistries.ITEM.getKey(i.getItem()).getNamespace().equals("minecraft")) {
                var was = things(p);
                inHand(p, i, () -> p.gameMode.useItem(p, p.level(), p.getMainHandItem(), InteractionHand.MAIN_HAND));
                String took = lost(p, was);
                if (!took.isEmpty()) log("   used in the air," + took);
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
                click(p, b, ItemStack.EMPTY);
                empty(p);
                for (ItemStack i : bag(p)) if (!i.isEmpty()) {
                    var was = things(p);
                    click(p, b, i);
                    String took = lost(p, was);
                    if (!took.isEmpty() && !moved()) log("   " + id + " at " + b.toShortString() + took);
                }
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
        until(QaStory::moved, many ? 2 : 11);
        return "used " + new LinkedHashSet<>(did);
    }

    private static String lantern() {
        String was = ask(p -> p.blockPosition().toShortString());
        ask(p -> {
            for (ItemStack i : List.copyOf(p.getInventory().items)) if (BuiltInRegistries.ITEM.getKey(i.getItem()).toString().equals("sleeping_kingdom:dream_lantern")) {
                p.setShiftKeyDown(false);
                inHand(p, i, () -> p.gameMode.useItem(p, p.level(), p.getMainHandItem(), InteractionHand.MAIN_HAND));
                return 0;
            }
            log("   no Dream Lantern in the bag");
            return 0;
        });
        sleep(6000);
        return "lantern: from " + was + " to " + ask(p -> p.blockPosition().toShortString());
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
        return upgrade(new String[][]{{"Upgrade", "Make it .*"}});
    }

    private static String upgrade(String[][] ways) {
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
        List<String> pressed = new ArrayList<>();
        for (String[] w : ways) {
            if (moved()) break;
            pressed.add(press(w[0]));
            sleep(700);
            snap(quest.substring(0, quest.indexOf(':')) + "_forge_2_" + w[0]);
            pressed.add(press(w[1]));
            sleep(1200);
            snap(quest.substring(0, quest.indexOf(':')) + "_forge_3_" + w[0] + "_made");
            until(QaStory::moved, 2);
        }
        close();
        return "forge by the key, pressed " + pressed;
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

    private static Map<String, Integer> things(ServerPlayer p) {
        Map<String, Integer> all = new TreeMap<>();
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (!s.isEmpty()) all.merge(BuiltInRegistries.ITEM.getKey(s.getItem()).toString(), s.getCount(), Integer::sum);
        }
        return all;
    }

    /** What went away meanwhile: only the last one of a thing, a plank less is no loss. */
    private static String lost(ServerPlayer p, Map<String, Integer> was) {
        var now = things(p);
        List<String> gone = was.keySet().stream().filter(k -> !now.containsKey(k)).toList();
        return gone.isEmpty() ? "" : " TOOK " + gone;
    }

    private static String kit(ServerPlayer p) {
        return things(p).toString();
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

    /** Where the ring of light is in the memory this player stands in, null outside of one. */
    private static Vec3 ring() {
        return ask(p -> {
            try {
                var shows = Class.forName("dev.worldkeepers.worlds.BoneOrchard").getDeclaredField("SHOWS");
                shows.setAccessible(true);
                for (Object show : ((Map<?, ?>) shows.get(null)).values()) {
                    var hold = show.getClass().getDeclaredField("hold");
                    hold.setAccessible(true);
                    if (!((Map<?, ?>) hold.get(show)).containsKey(p.getUUID())) continue;
                    var light = show.getClass().getDeclaredMethod("light");
                    light.setAccessible(true);
                    return light.invoke(show) instanceof Vec3 v ? v : p.position();
                }
                return null;
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        });
    }

    /** Waits until the bed has grown enough, goes in by the key with an empty hand, and walks with the light to the end. */
    private static String memory() {
        int start = ask(p -> p.server.getTickCount());
        long end = System.currentTimeMillis() + 170_000;
        String on = "";
        while (ring() == null && System.currentTimeMillis() < end && !moved()) {
            Vec3 bed = ask(p -> {
                p.server.tickRateManager().setTickRate(160);
                for (BlockPos b : BlockPos.withinManhattan(p.blockPosition(), 7, 4, 7)) if (BuiltInRegistries.BLOCK.getKey(p.serverLevel().getBlockState(b).getBlock()).toString().equals("bone_orchard:bone_bed")) {
                    stand(p, Vec3.atBottomCenterOf(b), 2);
                    return Vec3.atCenterOf(b);
                }
                return null;
            });
            if (bed == null) return "NO BED here";
            client(() -> {
                mc().player.getInventory().selected = 8;
                return 0;
            });
            sleep(400);
            on = key(bed);
            sleep(2600);
        }
        int waited = ask(p -> {
            p.server.tickRateManager().setTickRate(60);
            return p.server.getTickCount();
        }) - start;
        if (ring() == null) return "pressed on " + on + " for " + waited / 20 + " s of the game, no memory opened";
        sleep(1500);
        snap("bone_orchard_" + number + "_" + step + "_memory");
        int in = ask(p -> p.server.getTickCount());
        Set<String> met = new TreeSet<>();
        end = System.currentTimeMillis() + 150_000;
        for (Vec3 light = ring(); light != null && System.currentTimeMillis() < end; light = ring()) {
            Vec3 to = light;
            ask(p -> {
                if (p.position().distanceTo(to) > 2) stand(p, to, 1);
                p.setHealth(p.getMaxHealth());
                return 0;
            });
            if (ask(p -> foes(p) > 0)) met.add(skirmish());
            sleep(300);
        }
        int ticks = ask(p -> {
            p.server.tickRateManager().setTickRate(20);
            return p.server.getTickCount();
        }) - in;
        sleep(2500);
        return "waited " + waited / 20 + " s of the game for the bed, walked with the light for " + ticks / 20 + " s, " + met;
    }

    /** Walks beside the houses to the next camp and beats what stands in their way. The game runs four times as fast meanwhile. */
    private static String march() {
        // The step says walk, the town may still stand in its camp.
        if (!ask(p -> Facts.get(p.server, "last_migration:line")).equals("walking")) {
            log("   THE TOWN STANDS STILL while the step says walk, line " + ask(p -> Facts.get(p.server, "last_migration:line")) + ", camp " + ask(p -> Facts.get(p.server, "last_migration:camp")));
            var board = ask(p -> MobSystem.home(p.server, "last_migration:board"));
            if (board != null) {
                go(new UiClient.Target("board", "last_migration", board.pos().getX(), board.pos().getY(), board.pos().getZ(), true));
                log("   at the Road Board: " + talk("last_migration:board") + ", line " + ask(p -> Facts.get(p.server, "last_migration:line")));
                sleep(3000);
            }
        }
        String from = ask(p -> p.blockPosition().toShortString());
        int start = ask(p -> p.server.getTickCount());
        List<Entity> houses = ask(p -> p.serverLevel().getEntities(p, AABB.ofSize(p.position(), 90, 40, 90), e -> e.getTags().contains("lm_line")).stream().sorted(Comparator.comparingDouble(e -> e.distanceToSqr(p))).limit(2).toList());
        for (Entity house : houses) {
            touch(house, house.getBbWidth() / 2 + 2);
            sleep(700);
            boolean rides = ask(p -> p.isPassenger());
            log("   right-click on a house of the town: " + (rides ? "rides it" : "does not ride") + ", player at " + ask(p -> p.blockPosition().toShortString()));
            snap("last_migration_house_" + number);
            ask(p -> {
                p.stopRiding();
                return 0;
            });
            if (rides) break;
        }
        Set<String> met = new TreeSet<>();
        double way = 0;
        UiClient.Target last = null;
        long end = System.currentTimeMillis() + 200_000;
        for (int still = 0; System.currentTimeMillis() < end && !moved() && still < 14; ) {
            ask(p -> {
                p.server.tickRateManager().setTickRate(80);
                return 0;
            });
            UiClient.Target now = open().stream().filter(o -> o.id.equals(step)).map(Open::light).filter(Objects::nonNull).findFirst().orElse(null);
            if (now == null) break;
            still = now.equals(last) ? still + 1 : 0;
            if (last != null) way += Math.hypot(now.x() - last.x(), now.z() - last.z());
            last = now;
            ask(p -> {
                stand(p, new Vec3(now.x() + .5, now.y(), now.z() + .5), 4);
                return 0;
            });
            String fought = skirmish();
            if (!fought.isEmpty()) met.add(fought);
        }
        int ticks = ask(p -> {
            p.server.tickRateManager().setTickRate(20);
            return p.server.getTickCount();
        }) - start;
        return "marched " + Math.round(way) + " blocks from " + from + " in " + ticks / 20 + " s of the game, " + met;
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
        // People come when their place is loaded and nobody stands on it, so from a few steps away first.
        boolean person = ask(p -> Content.all("npcs").keySet().stream().anyMatch(who -> who.startsWith(t.ns() + ":") && MobSystem.home(p.server, who) instanceof net.minecraft.core.GlobalPos home && home.pos().closerThan(new BlockPos(t.x(), t.y(), t.z()), 5) && MobSystem.find(p.serverLevel(), who) == null));
        if (person) {
            ask(p -> {
                p.stopRiding();
                p.serverLevel().getChunk(new BlockPos(t.x(), t.y(), t.z()));
                stand(p, new Vec3(t.x() + .5, t.y(), t.z() + .5), 10);
                return 0;
            });
            sleep(4000);
        }
        // Once onto the light itself, what lies there is picked up by that. Then a step back, to see it.
        boolean on = ask(p -> {
            p.stopRiding();
            // Nobody appears where a player stands, so not onto the home of a person.
            BlockPos light = new BlockPos(t.x(), t.y(), t.z());
            for (String who : Content.all("npcs").keySet()) if (who.startsWith(t.ns() + ":") && MobSystem.home(p.server, who) instanceof net.minecraft.core.GlobalPos home && home.pos().closerThan(light, 5)) return false;
            BlockPos b = new BlockPos(t.x(), t.y(), t.z());
            p.serverLevel().getChunk(b);
            for (int i = 0; i < 3; i++) if (open(p.serverLevel(), b.above(i))) {
                p.teleportTo(p.serverLevel(), b.getX() + .5, b.getY() + i, b.getZ() + .5, 0, 0);
                return true;
            }
            return false;
        });
        if (on) sleep(900);
        // The light may stand in a gate, and then this was the way through it.
        if (!ask(p -> Worldkeepers.ns(p.level()).equals(t.ns()))) {
            sleep(3000);
            return;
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
