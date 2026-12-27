#!/usr/bin/env python3
"""tools/packtest.py [seconds]          boot the real game with our jar (if built), Fabric API and all companions, hidden and muted. Default 300 s
tools/packtest.py [seconds] all       the optional ones too
tools/packtest.py lock [slug ...]     ask Modrinth for the newest file of those mods (without names: of entries that have no file yet)
tools/packtest.py tour a,b,c [both] [--shader FILE.zip [K=V,K=V]]   photograph those scenes of our mod in the released game and measure frames
tools/packtest.py box <user@host>      on the Linux computer, in a closed session: a dedicated server with the whole pack, the hidden game joins it, counts recipes in EMI by mod, opens menus and settings, looks at machines
tools/packtest.py update <user@host>   there too: a player with this pack joins a server that then gets a made-up next version, starts again, and once more with the server off. Pictures and logs: build/packtest/update
--with <file,file>                    these jars too, --pack <file,file> these files into resourcepacks
--jar <file>                          use this build of our mod instead of build/libs
--java "-Xmx4G"                       these flags for Java, as the players have them, instead of the small ones
Pictures and logs: build/packtest."""
import hashlib, json, os, re, shutil, subprocess, sys, urllib.parse, urllib.request
from importlib.machinery import SourceFileLoader
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
sys.dont_write_bytecode = True
check = SourceFileLoader("check", str(ROOT / "check")).load_module()
pack = SourceFileLoader("pack", str(ROOT / "tools/pack.py")).load_module()
LIST = ROOT / "pack/companions.json"
OUT, RUN = ROOT / "build/packtest", ROOT / "build/packtest/run"
GRADLE = Path.home() / ".gradle/caches"
FABRIC_API = "P7dR8mSH"


def ask(path):
    req = urllib.request.Request("https://api.modrinth.com/v2" + path, headers={"User-Agent": "modpack-research/1.0"})
    return json.load(urllib.request.urlopen(req, timeout=30))


def lock(only):
    every = json.loads(LIST.read_text())
    mods = [m for m in every if m.get("url", pack.CDN).startswith(pack.CDN)]  # the others are locked by hand, a new file has to be read first
    info = {p["slug"]: p for p in ask("/projects?ids=" + urllib.parse.quote(json.dumps([m["slug"] for m in mods])))}
    have, needs, clash = {info[m["slug"]]["id"] for m in mods} | {FABRIC_API}, [], []
    for m in mods:
        p = info[m["slug"]]
        if m["slug"] in only or not only and "url" not in m:  # automodpack by hand: its newest "release" is the old line 4
            found = ask(f"/project/{m['slug']}/version?loaders=%5B%22{'iris' if p['project_type'] == 'shader' else 'fabric'}%22%5D&game_versions=%5B%221.21.1%22%5D")
            v = next((v for v in found if v["version_type"] == "release"), found[0])
            f = next((f for f in v["files"] if f["primary"]), v["files"][0])
            m.update(name=p["title"], version=v["version_number"], file=f["filename"], size=f["size"], url=f["url"], sha512=f["hashes"]["sha512"], sha1=f["hashes"]["sha1"],
                     side="client" if p["server_side"] == "unsupported" and m["slug"] != "yosbr" else "both",
                     licence=p["license"]["id"], page=f"https://modrinth.com/{p['project_type']}/{m['slug']}", needs=[])
            for d in v["dependencies"]:
                if d["dependency_type"] == "required" and d["project_id"] != FABRIC_API: m["needs"].append(d["project_id"])
                if d["dependency_type"] == "incompatible" and d["project_id"] in have: clash.append((m["slug"], d["project_id"]))
    ids = {p["id"]: s for s, p in info.items()} | {m["slug"]: m["slug"] for m in every if m not in mods}
    for m in mods:
        for d in m.get("needs", []):
            if d not in ids and d not in ids.values(): needs.append((m["slug"], d))
        m["needs"] = [ids.get(d, d) for d in m.get("needs", [])]
    order = "slug name group version file url sha512 sha1 size side required local shared licence needs page why".split()
    LIST.write_text("[\n" + ",\n".join(json.dumps({k: m[k] for k in order if k in m}, ensure_ascii=False) for m in every) + "\n]\n")
    print(len(every), "mods,", sum(m["size"] for m in every) >> 20, "MB")
    if needs or clash: sys.exit(f"missing dependencies: {needs}\nincompatible: {clash}")


def fetch(m):
    if m.get("local"): return pack.LOCAL / m["file"]
    f = check.MAIN / "build/companions" / m["file"]
    if not f.exists() or hashlib.sha512(f.read_bytes()).hexdigest() != m["sha512"]:
        f.parent.mkdir(parents=True, exist_ok=True)
        data = urllib.request.urlopen(urllib.request.Request(m["url"], headers={"User-Agent": "modpack-research/1.0"}), timeout=120).read()
        if hashlib.sha512(data).hexdigest() != m["sha512"]: sys.exit(f"wrong checksum: {m['file']}")
        f.write_bytes(data)
    return f


HARNESS = r'''
package harness;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import java.io.File;
import java.util.*;

public final class PackHarness implements ClientModInitializer {
    private static final File OUT = new File(System.getProperty("harness.out"));
    private static final Set<String> OURS = Set.of("worldkeepers", "firstmark", "museum", "workshop", "buried_sun", "last_migration", "sleeping_kingdom", "bone_orchard", "borrowed_moon", "seventh_expedition", "false_heaven", "empty_throne");
    private int state, wait, deaths;
    private List<ItemStack> before = List.of();
    private BlockPos died;
    boolean stood;

    @Override
    public void onInitializeClient() {
        net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents.END.register(ctx -> {
            long now = System.nanoTime();
            if (last > 0) WORST.accumulateAndGet(now - last, Math::max);
            last = now;
            COUNT.incrementAndGet();
        });
        Thread t = new Thread(() -> {
            while (true) {
                try { Thread.sleep(50); } catch (InterruptedException e) { return; }
                Minecraft mc = Minecraft.getInstance();
                if (mc != null) mc.submit(() -> {
                    try { step(mc); } catch (Throwable x) { System.out.println("HARNESS ERROR " + x); x.printStackTrace(System.out); mc.stop(); }
                }).join();
            }
        }, "pack-harness");
        t.setDaemon(true);
        t.start();
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(OUT, name + ".png", mc.getMainRenderTarget(), c -> {});
        System.out.println("HARNESS SHOT " + name + " screen=" + (mc.screen == null ? "none" : mc.screen.getClass().getName()) + " fps=" + mc.getFps());
    }

    private static void run(Minecraft mc, String... commands) {
        for (String c : commands) mc.player.connection.sendCommand(c);
    }

    private static List<ItemStack> held(Minecraft mc) {
        return mc.getSingleplayerServer().submit(() -> {
            var bag = mc.getSingleplayerServer().getPlayerList().getPlayers().get(0).getInventory();
            List<ItemStack> all = new ArrayList<>();
            for (int k = 0; k < bag.getContainerSize(); k++) if (!bag.getItem(k).isEmpty()) all.add(bag.getItem(k).copy());
            dev.emi.trinkets.api.TrinketsApi.getTrinketComponent(bag.player).ifPresent(c -> c.getAllEquipped().forEach(e -> all.add(e.getB().copy())));
            return all;
        }).join();
    }

    private static final String[] TOUR = System.getProperty("harness.tour", "").isEmpty() ? new String[0] : System.getProperty("harness.tour").split(",");
    private int stop = -1, frames;
    private long since;

    /** Every scene: let it load, count frames for five seconds, take the picture. */
    private void tour(Minecraft mc) {
        if (wait-- > 0) return;
        if (stop < 0) {
            run(mc, "gamemode creative", "gamerule doDaylightCycle false", "gamerule doWeatherCycle false", "time set 5000", "gamerule sendCommandFeedback false");
            look(MODES[0]);
            stop = 0; wait = 200; return;
        }
        if (frames < 0) {
            double s = (System.nanoTime() - since) / 1e9;
            Runtime mem = Runtime.getRuntime();
            int count = COUNT.get(), worst = (int) (WORST.get() / 1000000);
            long collected = collecting() - pause;
            System.gc();
            System.out.printf("HARNESS TOUR %-6s %-26s fps=%4.0f worst=%3d ms of that memory clean-up %d ms, chunks=%s heap=%d MB, %s%n", MODES[mode], TOUR[stop], count / s, worst, collected, mc.levelRenderer.countRenderedSections(), mem.totalMemory() - mem.freeMemory() >> 20, dev.worldkeepers.client.world.Skyline.cost());
            mc.options.hideGui = true;
            shot(mc, TOUR[stop] + "_" + MODES[mode]);
            mode = (mode + 1) % MODES.length;
            look(MODES[mode]);
            if (mode > 0) { frames = 1; wait = 60; return; }
            stop++; frames = 0; wait = 40; return;
        }
        if (frames == 0) {
            if (stop >= TOUR.length) { System.out.println("HARNESS DONE"); mc.stop(); wait = 1000; return; }
            var scene = dev.worldkeepers.client.Scenes.ALL.get(TOUR[stop]);
            if (scene == null) { System.out.println("HARNESS no scene " + TOUR[stop]); stop++; return; }
            scene.setup().accept(mc);
            frames = 1; wait = 280; return;
        }
        if (mc.screen != null) mc.setScreen(null);
        COUNT.set(0); WORST.set(0); pause = collecting(); since = System.nanoTime(); frames = -1; wait = 100;
    }

    /** With the shader, as it ships, and without the far land. */
    private static final String[] MODES = Boolean.getBoolean("harness.both") ? new String[]{"shader", "plain", "near"} : new String[]{"plain"};
    private int mode;
    private long pause;

    private static long collecting() {
        return java.lang.management.ManagementFactory.getGarbageCollectorMXBeans().stream().mapToLong(b -> b.getCollectionTime()).sum();
    }

    private static void look(String mode) {
        dev.worldkeepers.client.world.Skyline.on = !mode.equals("near");
        if (MODES.length > 1) shader(mode.equals("shader"));
    }

    private static void shader(boolean on) {
        try {
            Object iris = Class.forName("net.irisshaders.iris.api.v0.IrisApi").getMethod("getInstance").invoke(null), config = Class.forName("net.irisshaders.iris.api.v0.IrisApi").getMethod("getConfig").invoke(iris);
            Class.forName("net.irisshaders.iris.api.v0.IrisApiConfig").getMethod("setShadersEnabledAndApply", boolean.class).invoke(config, on);
        } catch (ReflectiveOperationException e) { System.out.println("HARNESS no Iris: " + e); }
    }

    static final java.util.concurrent.atomic.AtomicInteger COUNT = new java.util.concurrent.atomic.AtomicInteger();
    static final java.util.concurrent.atomic.AtomicLong WORST = new java.util.concurrent.atomic.AtomicLong();
    private static long last;

    private static final Set<String> MODS = new TreeSet<>(List.of(System.getProperty("harness.mods", "").split(",")));
    private final List<Runnable> todo = new ArrayList<>();
    private int page;

    /** No key may do two things, except the same one in different places. */
    private static void keys(Minecraft mc) {
        Map<String, List<String>> keys = new TreeMap<>();
        Set<String> ours = new HashSet<>();
        for (KeyMapping k : mc.options.keyMappings) {
            if (k.getCategory().equals("Worldkeepers")) ours.add(k.getName());
            if (!k.isUnbound() && !k.getCategory().equals("key.categories.creative")) keys.computeIfAbsent(k.saveString(), x -> new ArrayList<>()).add(k.getName());
            System.out.println("HARNESS KEY " + k.getName() + " " + k.saveString());
        }
        keys.forEach((k, v) -> { if (v.size() > 1) System.out.println("HARNESS " + (v.stream().anyMatch(ours::contains) ? "KEY CLASH " : "shared key ") + k + " " + v); });
    }

    /** Every kind of recipe: is there a page with its machine, and does one get from the item to one of our recipes and back? */
    private void prove(Minecraft mc, dev.emi.emi.api.recipe.EmiRecipeManager known) {
        var loader = net.fabricmc.loader.api.FabricLoader.getInstance();
        Set<String> ours = new TreeSet<>(), have = new HashSet<>();
        Map<String, Boolean> files = new TreeMap<>();
        for (var root : loader.getModContainer("worldkeepers").orElseThrow().getRootPaths()) try (var all = java.nio.file.Files.walk(root.resolve("data"))) {
            for (var f : (Iterable<java.nio.file.Path>) all::iterator) {
                String[] at = root.resolve("data").relativize(f).toString().split("/", 3);
                if (!at[0].isEmpty() && !at[0].equals("minecraft") && !at[0].equals("c") && (at[0].equals("worldkeepers") || !loader.isModLoaded(at[0]))) ours.add(at[0]);
                if (at.length == 3 && at[1].equals("recipe") && at[2].endsWith(".json")) files.put(at[0] + ":" + at[2].substring(0, at[2].length() - 5), !java.nio.file.Files.readString(f).replaceAll("\\s", "").contains("\"fabric:not\",\"value\":{\"condition\":\"fabric:true\""));
            }
        } catch (java.io.IOException e) { System.out.println("HARNESS " + e); }
        known.getRecipes().forEach(r -> { have.add(idOf(r)); });
        Set<String> sent = new HashSet<>(); mc.getConnection().getRecipeManager().getRecipes().forEach(r -> sent.add(r.id().toString()));
        System.out.println("HARNESS our recipe files " + files.values().stream().filter(x -> x).count() + ", taken out " + files.values().stream().filter(x -> !x).count());
        System.out.println("HARNESS not loaded " + files.entrySet().stream().filter(e -> e.getValue() && !sent.contains(e.getKey())).map(Map.Entry::getKey).toList());
        System.out.println("HARNESS not in EMI " + files.entrySet().stream().filter(e -> e.getValue() && sent.contains(e.getKey()) && !have.contains(e.getKey())).map(Map.Entry::getKey).toList());
        System.out.println("HARNESS taken out but there " + files.entrySet().stream().filter(e -> !e.getValue() && (sent.contains(e.getKey()) || have.contains(e.getKey()))).map(Map.Entry::getKey).toList());
        for (var c : known.getCategories()) {
            var all = known.getRecipes(c);
            var mine = all.stream().filter(r -> r.getId() != null && !r.getOutputs().isEmpty() && ours.contains(idOf(r).split(":")[0])).toList();
            var machines = known.getWorkstations(c).stream().flatMap(i -> i.getEmiStacks().stream()).map(x -> x.getId().toString()).distinct().limit(6).toList();
            System.out.println("HARNESS KIND " + c.getId() + " all=" + all.size() + " ours=" + mine.size() + " machines=" + machines);
            if (mine.isEmpty()) continue;
            show(known, mine.get(mine.size() / 2), c.getId().getPath());
        }
        for (String id : "firstmark:steel_chest,workshop:tack_chest,firstmark:backpack_up_1,firstmark:toms_storage_storage_terminal,workshop:toms_storage_adv_wireless_terminal".split(",")) known.getRecipes().stream().filter(r -> idOf(r).equals(id) && r.getCategory().getId().getPath().equals("crafting")).findFirst().ifPresentOrElse(r -> show(known, r, id.split(":")[1]), () -> System.out.println("HARNESS PROOF " + id + " is not there"));
        for (String mod : List.of("toms_storage", "reinfchest", "tonifarming", "tide", "lootr", "travelersbackpack")) System.out.println("HARNESS STILL " + mod + " " + new TreeSet<>(known.getRecipes().stream().map(PackHarness::idOf).filter(i -> i.startsWith(mod + ":") && !i.contains("blocks/") && !i.contains("entities/") && (!mod.equals("travelersbackpack") || i.contains("upgrade"))).toList()));
        for (String mod : MODS) known.getRecipes().stream().filter(r -> r.getId() != null && files.getOrDefault(idOf(r), false) && r.getOutputs().stream().anyMatch(o -> o.getId().getNamespace().equals(mod))).skip(1).findFirst().ifPresentOrElse(r -> show(known, r, "of_" + mod), () -> System.out.println("HARNESS PROOF of_" + mod + ": no recipe of ours makes one of its things"));
    }

    private static String idOf(dev.emi.emi.api.recipe.EmiRecipe r) {
        if (r.getId() == null) return "";
        String[] at = r.getId().getPath().split("/", 4);
        return at.length == 4 && at[0].isEmpty() ? at[2] + ":" + at[3] : r.getId().toString();
    }

    private void show(dev.emi.emi.api.recipe.EmiRecipeManager known, dev.emi.emi.api.recipe.EmiRecipe r, String name) {
        var out = r.getOutputs().get(0);
        var in = r.getInputs().stream().filter(i -> !i.isEmpty()).map(i -> i.getEmiStacks().get(0)).findFirst().orElse(dev.emi.emi.api.stack.EmiStack.EMPTY);
        System.out.println("HARNESS PROOF " + name + ": " + idOf(r) + " makes " + out.getId() + ", item to recipe " + known.getRecipesByOutput(out).contains(r) + ", from " + in.getId() + " to uses " + (!in.isEmpty() && known.getRecipesByInput(in).contains(r)));
        todo.add(() -> { NAME = name; dev.emi.emi.api.EmiApi.displayRecipe(r); });
        if (name.equals("pressing")) { todo.add(() -> { NAME = "click_recipe"; dev.emi.emi.api.EmiApi.displayRecipes(out); }); todo.add(() -> { NAME = "click_uses"; dev.emi.emi.api.EmiApi.displayUses(in); }); }
    }

    private static String NAME = "";

    /** Joins the server, then everything a player could open. A crash ends the game, and that is the answer. */
    private int part;

    private static void press(Minecraft mc, String name) {
        for (KeyMapping k : mc.options.keyMappings) if (k.getName().equals(name)) KeyMapping.click(net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper.getBoundKeyOf(k));
    }

    /** Somebody who comes back to their save: looks around, at the map, the journal, the bag, and into boxes. harness.boxes: x,y,z;x,y,z */
    private void visit(Minecraft mc) {
        if (wait-- > 0) return;
        String[] boxes = System.getProperty("harness.boxes", "").isEmpty() ? new String[0] : System.getProperty("harness.boxes").split(";");
        int k = part++;
        wait = 60;
        if (k == 0) { run(mc, "gamemode creative"); shot(mc, "s0_back"); System.out.println("HARNESS SAVE at " + mc.player.blockPosition() + " screen " + mc.screen); if (mc.screen != null) mc.setScreen(null); }
        else if (k == 1) { shot(mc, "s1_look"); mc.setScreen(new InventoryScreen(mc.player)); }
        else if (k == 2) { shot(mc, "s2_bag"); mc.setScreen(null); press(mc, "Worldkeepers: Map"); wait = 500; }
        else if (k == 3) { shot(mc, "s3_map"); mc.setScreen(null); press(mc, "Worldkeepers: Journal"); }
        else if (k == 4) { shot(mc, "s4_journal"); if (mc.screen != null) mc.setScreen(null); wait = 20; }
        else if (k == 5) { System.out.println("HARNESS SAVE LOOKED"); run(mc, "gamemode creative"); wait = 20; }
        else if ((k - 6) / 3 < boxes.length) {
            String[] at = boxes[(k - 6) / 3].split(",");
            BlockPos b = new BlockPos(Integer.parseInt(at[0]), Integer.parseInt(at[1]), Integer.parseInt(at[2]));
            switch ((k - 6) % 3) {
                case 0 -> { run(mc, "tp @s " + (b.getX() + .5) + " " + (b.getY() + 1) + " " + (b.getZ() + .5)); wait = 50; }
                case 1 -> { mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(b), Direction.UP, b, false)); wait = 25; }
                default -> {
                    List<String> in = new ArrayList<>();
                    var menu = mc.player.containerMenu;
                    if (menu != mc.player.inventoryMenu) for (int i = 0; i < Math.min(27, menu.slots.size()); i++) if (menu.slots.get(i).hasItem()) in.add(menu.slots.get(i).getItem().toString());
                    System.out.println("HARNESS BOX " + boxes[(k - 6) / 3] + " " + mc.level.getBlockState(b).getBlock() + " open=" + (menu != mc.player.inventoryMenu) + " " + in);
                    mc.player.closeContainer(); wait = 10;
                }
            }
        } else { System.out.println("HARNESS DONE"); mc.stop(); wait = 9999; }
    }

    private void mods(Minecraft mc) {
        if (wait-- > 0) return;
        switch (state++) {
            case 0 -> { if (mc.getOverlay() != null || mc.screen == null) state = 0; else wait = 100; }
            case 1 -> {
                shot(mc, "m01_title");
                keys(mc);
                var at = System.getProperty("harness.join");
                ConnectScreen.startConnecting(mc.screen, mc, net.minecraft.client.multiplayer.resolver.ServerAddress.parseString(at), new net.minecraft.client.multiplayer.ServerData("pack", at, net.minecraft.client.multiplayer.ServerData.Type.OTHER), false, null);
            }
            case 2 -> {
                if (mc.screen instanceof DisconnectedScreen d) { System.out.println("HARNESS NOT LET IN: " + d.getTitle().getString()); shot(mc, "m02_refused"); mc.stop(); wait = 9999; return; }
                if (mc.player == null) state = 2; else wait = 400;
            }
            case 3 -> {
                shot(mc, "m02_joined"); mc.setScreen(null);
                Map<String, Integer> server = new TreeMap<>(), emi = new TreeMap<>(), kinds = new TreeMap<>();
                mc.getConnection().getRecipeManager().getRecipes().forEach(r -> server.merge(r.id().getNamespace(), 1, Integer::sum));
                System.out.println("HARNESS recipes from the server " + server);
                var known = dev.emi.emi.api.EmiApi.getRecipeManager();
                known.getRecipes().forEach(r -> { emi.merge(r.getId() == null ? "without id" : r.getId().getNamespace(), 1, Integer::sum); kinds.merge(r.getCategory().getId().toString(), 1, Integer::sum); });
                System.out.println("HARNESS recipes in EMI " + emi);
                System.out.println("HARNESS kinds in EMI " + kinds);
                run(mc, "gamemode creative", "gamerule doDaylightCycle false", "time set 5000", "forceload add 180 180 220 220", "effect give @s minecraft:slow_falling 60 0 true", "tp @s 200 150 200", "give @s diamond_sword[enchantments={levels:{'minecraft:sharpness':3,'minecraft:looting':2,'minecraft:sweeping_edge':1}}]");
                todo.add(() -> mc.setScreen(new Screen(Component.literal("tooltip")) {
                    @Override public void render(net.minecraft.client.gui.GuiGraphics g, int mx, int my, float t) { g.fill(0, 0, width, height, 0xff808080); for (var x : mc.player.getInventory().items) if (x.is(net.minecraft.world.item.Items.DIAMOND_SWORD)) g.renderTooltip(font, x, 20, 40); }
                }));
                var items = BuiltInRegistries.ITEM.stream().filter(i -> MODS.contains(BuiltInRegistries.ITEM.getKey(i).getNamespace())).toList();
                Map<String, Integer> count = new TreeMap<>();
                items.forEach(i -> count.merge(BuiltInRegistries.ITEM.getKey(i).getNamespace(), 1, Integer::sum));
                System.out.println("HARNESS items " + count);
                for (int k = 0; k < items.size(); k += 480) { var some = items.subList(k, Math.min(k + 480, items.size())); int n = k / 480; todo.add(() -> mc.setScreen(new Screen(Component.literal("items " + n)) {
                    @Override public void render(net.minecraft.client.gui.GuiGraphics g, int mx, int my, float t) { g.fill(0, 0, width, height, 0xff808080); g.pose().pushPose(); g.pose().scale(.5f * width / 320, .5f * width / 320, 1); for (int j = 0; j < some.size(); j++) g.renderItem(some.get(j).getDefaultInstance(), 4 + j % 32 * 20, 4 + j / 32 * 22); g.pose().popPose(); }
                })); }
                prove(mc, known);
                todo.add(() -> mc.setScreen(new InventoryScreen(mc.player)));
                for (var m : net.fabricmc.loader.api.FabricLoader.getInstance().getAllMods()) if (MODS.contains(m.getMetadata().getId())) todo.add(() -> {
                    try {
                        for (var x : Class.forName("com.terraformersmc.modmenu.ModMenu").getMethods()) if (x.getName().equals("getConfigScreen")) { Screen s = (Screen) x.invoke(null, m.getMetadata().getId(), null); System.out.println("HARNESS settings of " + m.getMetadata().getId() + ": " + (s == null ? "no screen" : s.getClass().getName())); if (s != null) mc.setScreen(s); }
                    } catch (ReflectiveOperationException e) { System.out.println("HARNESS settings of " + m.getMetadata().getId() + " failed: " + e + " " + e.getCause()); }
                });
                wait = 60;
            }
            case 4 -> { if (page < todo.size()) { mc.setScreen(null); todo.get(page).run(); state = 5; wait = 12; } else { mc.setScreen(null); state = 6; } }
            case 5 -> { shot(mc, String.format("m1_%02d_%s", page, !NAME.isEmpty() ? NAME : mc.screen == null ? "none" : mc.screen.getClass().getSimpleName())); NAME = ""; page++; state = 4; wait = 2; }
            case 6 -> {
                String[] put = System.getProperty("harness.blocks", "").split(";");
                run(mc, "fill 180 148 180 220 148 220 minecraft:smooth_stone", "tp @s 200 149 194 0 10");
                for (int k = 0; k < put.length; k++) if (!put[k].isBlank()) run(mc, "setblock " + put[k]);
                run(mc, "gamemode spectator", "tp @s 200 152 191 0 30"); wait = 120;
            }
            case 7 -> { mc.options.hideGui = true; shot(mc, "m2_machines_a"); wait = 25; }
            case 8 -> { shot(mc, "m2_machines_b"); run(mc, "summon item 204.5 150.1 198.5 {Item:{id:\"create:brass_ingot\",count:4}}", "tp @s 204.5 150 195.2 0 5"); page = 0; wait = 30; state = 30; }
            // A press over a depot, without and with the shader.
            case 30 -> { shot(mc, "m2_depot_" + page + (page < 3 ? "_plain" : "_shader")); if (++page == 3) { shader(true); wait = 200; } else wait = page == 6 ? 200 : 15; state = page < 6 ? 30 : 31; }
            case 31 -> { shot(mc, "m2_pressed"); shader(false); mc.options.hideGui = false; page = 0; wait = 60; state = 9; }
            case 9 -> {
                String[] open = System.getProperty("harness.open", "").split(";");
                if (page >= open.length || open[page].isBlank()) { state = 11; return; }
                run(mc, "gamemode survival", "setblock 200 149 196 minecraft:air", "tp @s 200.5 149 194.5 0 30", "setblock 200 149 196 " + open[page]); wait = 25;
            }
            case 10 -> {
                var b = new BlockPos(200, 149, 196);
                mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(b).add(0, 0, -.5), Direction.NORTH, b, false));
                wait = 25; page++; state = 20;
            }
            case 20 -> { String n = System.getProperty("harness.open").split(";")[page - 1]; System.out.println("HARNESS opened " + n + ": " + (mc.screen == null ? "nothing" : mc.screen.getClass().getName())); shot(mc, "m3_" + n.replaceAll("\\W.*|.*:", "")); if (mc.screen != null) mc.player.closeContainer(); state = 9; wait = 5; }
            case 11 -> { System.out.println("HARNESS fps=" + mc.getFps()); System.out.println("HARNESS DONE"); mc.stop(); wait = 9999; }
            default -> state = 99;
        }
    }

    private void step(Minecraft mc) {
        if (System.getProperty("harness.save") != null && state > 2) { visit(mc); return; }
        if (System.getProperty("harness.join") != null) { mods(mc); return; }
        if (TOUR.length > 0 && state > 3) { tour(mc); return; }
        if (wait-- > 0) return;
        switch (state++) {
            case 0 -> { if (mc.getOverlay() != null || mc.screen == null) state = 0; else wait = 100; }
            case 1 -> {
                shot(mc, "1_title");
                keys(mc);
                mc.createWorldOpenFlows().createFreshLevel("packtest", new LevelSettings("packtest", GameType.SURVIVAL, false, Difficulty.NORMAL, true, new GameRules(), WorldDataConfiguration.DEFAULT),
                        new WorldOptions(7, true, false), ra -> ra.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.NORMAL).value().createWorldDimensions(), mc.screen);
            }
            case 2 -> { if (mc.player == null || mc.getSingleplayerServer() == null) state = 2; else wait = 300; }
            case 3 -> {
                System.out.println("HARNESS keepInventory=" + mc.getSingleplayerServer().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY) + " screen=" + mc.screen);
                shot(mc, "2_first_look");
                if (mc.screen != null) mc.setScreen(null);
                run(mc, "time set 13500", "gamerule doMobSpawning false", "give @s torch 16", "give @s bread 8", "give @s iron_chestplate", "give @s diamond_chestplate", "item replace entity @s weapon.offhand with torch",
                        "effect give @s speed 90", "effect give @s absorption 60", "damage @s 6", "summon cow ^ ^ ^4 {NoAI:1b}", "execute as @e[type=cow,limit=1,sort=nearest] run damage @s 4");
                wait = 60;
            }
            case 4 -> { shot(mc, "3_hud"); mc.setScreen(new InventoryScreen(mc.player)); wait = 60; }
            case 5 -> {
                shot(mc, "4_inventory"); mc.setScreen(null);
                for (KeyMapping k : mc.options.keyMappings) if (k.saveString().equals("key.keyboard.m")) KeyMapping.click(InputConstants.getKey("key.keyboard.m"));
                wait = 40;
            }
            case 6 -> { shot(mc, "5_key_m"); mc.setScreen(new PauseScreen(true)); wait = 20; }
            case 7 -> {
                shot(mc, "6_pause");
                mc.setScreen(null);
                run(mc, "kill @e[type=cow]", "time set 1000", "effect clear @s", "clear @s", "item replace entity @s armor.head with iron_helmet[custom_name='\"kept\"']");
                wait = 40;
            }
            case 8 -> {
                shot(mc, "7_day");
                before = mc.getSingleplayerServer().submit(() -> {
                    ServerPlayer p = mc.getSingleplayerServer().getPlayerList().getPlayers().get(0);
                    List<ItemStack> put = new ArrayList<>();
                    BuiltInRegistries.ITEM.stream().filter(i -> { var id = BuiltInRegistries.ITEM.getKey(i); return id.getPath().matches(".*(sword|hammer|staff|bow|backpack|pouch|standard)") && (OURS.contains(id.getNamespace()) || id.getNamespace().equals("travelersbackpack")) || id.toString().equals("minecraft:diamond_sword"); }).limit(20).forEach(i -> {
                        ItemStack x = i.getDefaultInstance();
                        CompoundTag tag = new CompoundTag();
                        tag.putInt("charge", 7 + put.size());
                        CustomData old = x.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
                        x.set(DataComponents.CUSTOM_DATA, CustomData.of(old.copyTag().merge(tag)));
                        x.set(DataComponents.CUSTOM_NAME, Component.literal("tested " + i));
                        put.add(x);
                    });
                    for (int k = 0; k < put.size(); k++) p.getInventory().setItem(k + 3, put.get(k).copy());
                    return List.<ItemStack>of();
                }).join();
                run(mc, "trinkets set ring ring 0 toolbox:glass_ring", "trinkets set belt belt 0 toolbox:magnet_belt");
                wait = 20;
            }
            case 9 -> {
                if (deaths == 1 && !stood) {
                    stood = true;
                    died = new BlockPos(300, 20, 300);
                    run(mc, "execute in minecraft:the_end run forceload add 300 300", "execute in minecraft:the_end run fill 298 19 298 302 19 302 minecraft:stone", "execute in minecraft:the_end run tp @s 300.5 20 300.5");
                    state = 9; wait = 60; return;
                }
                before = held(mc);
                if (deaths == 0) died = mc.player.blockPosition(); else run(mc, "tp @s 320 5 320");
                if (deaths == 0) run(mc, "kill @s");
                wait = deaths == 0 ? 40 : 200;
            }
            case 10 -> {
                if (!mc.player.isDeadOrDying()) { System.out.println("HARNESS still alive"); state = 10; wait = 20; return; }
                shot(mc, "8_death_" + deaths);
                mc.player.respawn();
                mc.setScreen(null);
                wait = 80;
            }
            case 11 -> {
                System.out.println("HARNESS worn after death " + deaths + " (want 2): " + dev.emi.trinkets.api.TrinketsApi.getTrinketComponent(mc.player).map(c -> c.getAllEquipped().toString()).orElse("nothing"));
                System.out.println("HARNESS after death " + deaths + ": " + held(mc).size() + " of " + before.size() + " stacks still carried");
                run(mc, "gamemode spectator", "execute in minecraft:" + (deaths == 0 ? "overworld" : "the_end") + " run tp @s " + died.getX() + " " + died.getY() + " " + died.getZ());
                wait = 60;
            }
            case 12 -> {
                BlockPos grave = BlockPos.findClosestMatch(died, 24, 24, b -> BuiltInRegistries.BLOCK.getKey(mc.level.getBlockState(b).getBlock()).toString().equals("yigd:grave")).orElse(null);
                shot(mc, "9_grave_" + deaths);
                System.out.println("HARNESS grave " + deaths + " at " + grave + ", died near " + died);
                if (grave != null) {
                    run(mc, "setblock " + (grave.getX() + 1) + " " + (grave.getY() - 1) + " " + grave.getZ() + " stone keep", "gamemode survival", "tp @s " + (grave.getX() + 1) + " " + grave.getY() + " " + grave.getZ());
                    died = grave;
                }
                wait = 30;
            }
            case 13 -> { mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(died), Direction.UP, died, false)); wait = 40; }
            case 14 -> {
                List<ItemStack> now = held(mc);
                long lost = before.stream().filter(a -> now.stream().noneMatch(b -> ItemStack.matches(a, b))).peek(a -> System.out.println("HARNESS LOST " + a + " " + a.getComponentsPatch())).count();
                System.out.println("HARNESS grave " + deaths + " gave back " + (before.size() - lost) + " of " + before.size() + " stacks with all their data");
                if (deaths++ == 0) state = 9;
                wait = 20;
            }
            case 15 -> {
                Runtime r = Runtime.getRuntime();
                System.gc();
                System.out.println("HARNESS memory=" + (r.totalMemory() - r.freeMemory() >> 20) + " MB");
                System.out.println("HARNESS DONE");
                mc.stop();
            }
            default -> state = 99;
        }
    }
}
'''


def harness(cp, source=None):
    """Compiles against readable names, then translates to the names of the released game."""
    src, cls, jar = OUT / "src/harness", OUT / "classes", OUT / "harness.jar"
    for d in (src / "mixin", cls): shutil.rmtree(d, ignore_errors=True); d.mkdir(parents=True)
    (src / "PackHarness.java").write_text(source or HARNESS)
    shutil.copy(ROOT / "tools/shots/src/harness/mixin/WindowMixin.java", src / "mixin")
    shutil.copy(ROOT / "tools/shots/res/harness.mixins.json", cls)
    (cls / "fabric.mod.json").write_text(json.dumps({"schemaVersion": 1, "id": "harness", "version": "1.0.0", "environment": "client", "entrypoints": {"client": ["harness.PackHarness"]}, "mixins": ["harness.mixins.json"]}))
    subprocess.run([check.JAVA / "javac", "-proc:none", "-nowarn", "--release", "21", "-d", cls, "-cp", ":".join([*cp, *(c for c in check.cp("client") if "/dev/lib/" in c), str(check.OUT / "main")]), *map(str, src.rglob("*.java"))], check=True)
    lib = [str(next(GRADLE.glob(f"modules-2/files-2.1/net.fabricmc/{n}/*/*/{n}-*[0-9].jar"))) for n in ("tiny-remapper", "mapping-io")] + [c for c in cp if "/org.ow2.asm/" in c]
    game = [c for c in cp if "minecraftMaven" in c]
    jar.unlink(missing_ok=True)
    subprocess.run([check.JAVA / "java", "-cp", ":".join(lib), "net.fabricmc.tinyremapper.Main", cls, jar, next(GRADLE.glob("fabric-loom/1.21.1/loom.mappings*/mappings.tiny")), "named", "intermediary", *game], check=True, stdout=subprocess.DEVNULL)
    return jar


BLOCKS = "198 149 200 create:creative_motor[facing=east];199 149 200 create:shaft[axis=x];200 149 200 create:cogwheel[axis=x];201 149 200 create:gearbox[axis=z];202 149 200 create:large_cogwheel[axis=x];196 149 198 create:basin;196 151 198 create:mechanical_mixer;204 149 198 create:depot;204 151 198 create:mechanical_press[facing=west];205 151 198 create:creative_motor[facing=west];206 149 200 create:water_wheel[facing=north];194 149 200 create:cuckoo_clock[facing=north];208 149 198 create:brass_casing;192 149 198 create:mechanical_arm;200 149 197 farmersdelight:cooking_pot;202 149 197 farmersdelight:stove[facing=north];198 149 197 tonifarming:iron_sprinkler;205 149 197 lootr:lootr_chest[facing=north];207 149 197 reinfchest:iron_chest[facing=north]"
OPEN = "worldkeepers:forge;worldkeepers:capsule_machine[facing=north];farmersdelight:cooking_pot;toms_storage:storage_terminal[facing=north];toms_storage:crafting_terminal[facing=north];toms_storage:inventory_connector;reinfchest:iron_chest[facing=north];create:stock_ticker[facing=north];create:schematicannon;create:brown_toolbox;lootr:lootr_chest;tide:angling_table;minecraft:enchanting_table;minecraft:crafting_table"


def box(host, seconds, libs, game, mods, own):
    """RUN is ready: the same folder goes to ~/wkproof/pack over there, with a server beside it. tools/friends/box.py made that place and sealed.sh."""
    sh = lambda c: subprocess.run(["ssh", "-o", "BatchMode=yes", "-o", "ServerAliveInterval=20", host, c], capture_output=True, text=True)
    top = sh("echo $HOME").stdout.strip() + "/wkproof"; far = lambda p: str(p).replace("/Users/", f"{top}/Users/")
    (RUN / "mods/macos-input-fixes-1.17.jar").unlink(missing_ok=True)
    side = {m["file"]: m["side"] for m in mods}; theirs = [n.name for n in (RUN / "mods").iterdir() if side.get(n.name, "both") != "client" and n.name != "harness.jar"]
    server_jar = GRADLE / "fabric-loom/1.21.1/minecraft-extracted_server.jar"
    new_libs = [c for c in libs if "natives-macos" not in c]; server_libs = [c for c in new_libs if c in set(check.cp("runtime"))]
    lst = OUT / "files.txt"; lst.write_text("\n".join(str(f).lstrip("/") for f in [*new_libs, *game, server_jar, GRADLE / "fabric-loom/assets"]) + "\n")
    subprocess.run(["rsync", "-aLr", f"--files-from={lst}", "/", f"{host}:{top}/"], check=True)
    sh(f"mkdir -p {top}/pack/server/mods {top}/pack/server/config")
    subprocess.run(["rsync", "-aL", "--delete", "--exclude=.fabric", f"{RUN}/", f"{host}:{top}/pack/run/"], check=True)
    port, uuid = 25871, bytearray(hashlib.md5(b"OfflinePlayer:Dev").digest()); uuid[6] = uuid[6] & 15 | 48; uuid[8] = uuid[8] & 63 | 128; import uuid as U
    ours = [m for m in new_mods(RUN)]
    (OUT / "play.sh").write_text(f"""#!/bin/bash
cd {top}/pack; J=$(ls {top}/../wkfar/jdk/bin/java)
cd server; rm -rf world mods logs crash-reports config; mkdir -p mods config
for f in {' '.join(repr(t) for t in theirs)}; do ln ../run/mods/"$f" mods/; done; cp -R ../run/config/yosbr config/
printf 'online-mode=false\nserver-port={port}\nserver-ip=127.0.0.1\nlevel-type=minecraft\\:normal\nlevel-seed=7\nspawn-protection=0\nallow-flight=true\nview-distance=8\nmax-tick-time=-1\n' > server.properties
echo '[{{"uuid":"{U.UUID(bytes=bytes(uuid))}","name":"Dev","level":4,"bypassesPlayerLimit":true}}]' > ops.json
mkdir -p config/voicechat; printf 'port=25872\nbind_address=127.0.0.1\n' > config/voicechat/voicechat-server.properties
$J -Xmx3g -XX:+UseSerialGC -Dlog4j2.formatMsgNoLookups=true -cp {':'.join(map(far, [*server_libs, server_jar, game[1]]))} net.fabricmc.loader.impl.launch.knot.KnotServer nogui > ../server.log 2>&1 &
S=$!; cd ..; for i in $(seq 300); do grep -q 'Done (' server.log && break; kill -0 $S 2>/dev/null || break; sleep 1; done
grep -q 'Done (' server.log || {{ echo "SERVER DID NOT START"; kill -9 $S; exit 3; }}
echo "server up"; cd run; timeout {seconds} $J -Xmx4g -XX:+UseG1GC -Dharness.out={top}/pack -Dharness.join=127.0.0.1:{port} -Dharness.mods={','.join(ours)} '-Dharness.blocks={BLOCKS}' '-Dharness.open={OPEN}' -cp {':'.join([*map(far, new_libs), *(f'{top}/natives/' + n for n in sh(f'ls {top}/natives').stdout.split()), *map(far, game)])} net.fabricmc.loader.impl.launch.knot.KnotClient --username Dev --version 1.21.1 --accessToken 0 --assetIndex 1.21.1-17 --assetsDir {far(GRADLE / 'fabric-loom/assets')} --gameDir . --width 1280 --height 720 > ../game.log 2>&1
echo "game ended with $?"; sleep 3; kill $S; for i in $(seq 40); do kill -0 $S 2>/dev/null || break; sleep 1; done; kill -9 $S 2>/dev/null; echo "server ended"
""")
    subprocess.run(["rsync", "-a", "--chmod=+x", str(OUT / "play.sh"), f"{host}:{top}/pack/"], check=True)
    sh(f"rm -rf {top}/pack/screenshots {top}/pack/*.log")
    sh(f"cp ~/worldkeepers-server/eula.txt {top}/pack/server/")  # the one its owner has accepted there, the closed session cannot see it
    print(sh(f"MAC={str(Path.home()).lstrip('/')} {top}/sealed.sh {top}/pack/play.sh").stdout[-1500:])
    got = OUT / "box"; shutil.rmtree(got, ignore_errors=True); got.mkdir()
    subprocess.run(["rsync", "-a", "--include=*.log", "--include=*/", "--include=screenshots/**", "--include=server/config/**", "--include=run/config/**", "--include=crash-reports/**", "--exclude=*", "--prune-empty-dirs", f"{host}:{top}/pack/", f"{got}/"], check=True)
    for n in ("server.log", "game.log"):
        print(f"--- {n}"); check.report(got / n, r"HARNESS|/ERROR|/FATAL|Caused by|incompatible|conflict|Mixin apply .*failed|Exception|Done \(", 80)
    for c in got.rglob("crash-reports/*.txt"): print("CRASH REPORT", c)
    done = "HARNESS DONE" in (got / "game.log").read_text(errors="replace"); print("BOX PACK OK" if done else "BOX PACK FAILED", got); sys.exit(0 if done else 1)


# Joins, presses what a player would press in AutoModpack's windows, says what is loaded, and leaves.
UPDATE = r'''
package harness;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.*;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.components.events.*;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import java.io.File;
import java.util.*;

public final class PackHarness implements ClientModInitializer {
    private static final String JOIN = System.getProperty("harness.join", ""), RUN = System.getProperty("harness.run");
    private String last = "";
    private int calm, inside, title, shots;
    private boolean asked, trusted;

    @Override
    public void onInitializeClient() {
        FabricLoader.getInstance().getAllMods().stream().filter(m -> m.getContainingMod().isEmpty()).map(m -> m.getMetadata().getId() + " " + m.getMetadata().getVersion() + " " + m.getOrigin()).sorted().forEach(m -> System.out.println("HARNESS MOD " + m));
        Thread t = new Thread(() -> {
            while (true) {
                try { Thread.sleep(500); } catch (InterruptedException e) { return; }
                Minecraft mc = Minecraft.getInstance();
                if (mc != null) mc.submit(() -> { try { step(mc); } catch (Throwable x) { System.out.println("HARNESS ERROR " + x); x.printStackTrace(System.out); mc.stop(); } }).join();
            }
        }, "pack-harness");
        t.setDaemon(true);
        t.start();
    }

    private static void widgets(ContainerEventHandler of, List<AbstractWidget> into) {
        for (GuiEventListener c : of.children()) {
            if (c instanceof AbstractWidget w) into.add(w);
            if (c instanceof ContainerEventHandler h) widgets(h, into);
        }
    }

    private void end(Minecraft mc, String how) {
        System.out.println("HARNESS KEYS jump=" + mc.options.keyJump.saveString() + " fov=" + mc.options.fov().get());
        System.out.println("HARNESS " + how);
        mc.stop();
    }

    private void step(Minecraft mc) {
        if (mc.getOverlay() != null) return;
        Screen s = mc.screen;
        if (mc.level != null && mc.player != null) {
            if (++inside == 16) Screenshot.grab(new File(System.getProperty("harness.out")), RUN + "_in.png", mc.getMainRenderTarget(), c -> {});
            if (inside == 20) end(mc, "JOINED");
            return;
        }
        if (s == null) return;
        List<AbstractWidget> all = new ArrayList<>(); widgets(s, all);
        StringBuilder b = new StringBuilder(s.getClass().getName() + " '" + s.getTitle().getString() + "'");
        for (AbstractWidget w : all) if (w.visible) b.append(" [").append(w.getMessage().getString()).append(w.active ? "]" : "](off)");
        String now = b.toString().replace('\n', ' ');
        if (!now.equals(last)) { System.out.println("HARNESS SCREEN " + now); last = now; calm = 0; return; }
        if (++calm == 2 && shots++ < 30) Screenshot.grab(new File(System.getProperty("harness.out")), RUN + "_" + shots + ".png", mc.getMainRenderTarget(), c -> {});
        if (calm < 4) return;
        if (s instanceof TitleScreen) {
            if (System.getProperty("harness.hold") instanceof String hold && !new File(hold).exists()) return;  // the server gets its update while this game is open
            if (JOIN.isEmpty()) { if (++title == 6) end(mc, "TITLE"); }
            else if (!asked) { asked = true; if (JOIN.contains("#")) mc.setScreen(new EditServerScreen(s, ok -> connect(mc, s), data)); else connect(mc, s); }
        } else if (s instanceof EditServerScreen) {  // where a player puts the address with the server's fingerprint
            List<EditBox> boxes = all.stream().filter(w -> w instanceof EditBox).map(w -> (EditBox) w).toList();
            boxes.get(0).setValue("Test"); boxes.get(1).setValue(JOIN);
            for (AbstractWidget w : all) if (w instanceof Button && w.active && w.getMessage().getString().equals("Done")) { press(s, w); return; }
        } else if (s instanceof DisconnectedScreen) end(mc, "DISCONNECTED");
        else if (s.getClass().getName().contains("automodpack")) {
            for (AbstractWidget w : all) if (!trusted && w.visible && w.getMessage().getString().startsWith("Trust this modpack")) { trusted = true; press(s, w); return; }
            for (String want : List.of("Download", "Install", "Update", "Close game", "Continue")) for (AbstractWidget w : all) if (w.visible && w.active && w.getMessage().getString().equals(want)) { if (want.equals("Close game")) System.out.println("HARNESS CLOSES"); press(s, w); calm = 0; return; }
        }
        if (calm == 80) end(mc, "STUCK");
    }

    private final ServerData data = new ServerData("Test", JOIN, ServerData.Type.OTHER);

    private void connect(Minecraft mc, Screen s) {
        System.out.println("HARNESS CONNECTS " + data.ip);
        ConnectScreen.startConnecting(s, mc, ServerAddress.parseString(data.ip), data, false, null);
    }

    private static void press(Screen s, AbstractWidget w) {
        System.out.println("HARNESS PRESS " + w.getMessage().getString());
        double x = w.getX() + 8, y = w.getY() + Math.min(w.getHeight() / 2, 8);
        if (s.mouseClicked(x, y, 0)) s.mouseReleased(x, y, 0);
    }
}
'''


def made_up(jar, version, to):
    """The same jar under another version."""
    import zipfile
    with zipfile.ZipFile(jar) as a, zipfile.ZipFile(to, "w", zipfile.ZIP_DEFLATED) as b:
        for i in a.infolist():
            data = a.read(i)
            if i.filename == "fabric.mod.json": data = json.dumps(json.loads(data) | {"version": version}).encode()
            b.writestr(i, data)
    return to


def release(jar, version, base, mods=None, change=None):
    """The whole pack of a version in a folder of its own."""
    shutil.rmtree(base, ignore_errors=True); base.mkdir(parents=True)
    shutil.copytree(ROOT / "pack/companions", base / "companions"); (base / "companions.json").write_text(json.dumps(mods or json.loads(LIST.read_text())))
    for rel, text in (change or {}).items(): (base / "companions/overrides" / rel).write_text(text)
    was = pack.PACK, pack.VERSION, pack.JAR, pack.MRPACK
    pack.PACK, pack.VERSION, pack.JAR = base, version, f"worldkeepers-{version}.jar"; pack.MRPACK = base / f"{pack.NAME}-{version}.mrpack"
    try: pack.make(made_up(jar, version, OUT / pack.JAR))
    finally: pack.PACK, pack.VERSION, pack.JAR, pack.MRPACK = was


def update(host, jar):
    """Own folder ~/wkupdate there. The box's sealed desktop, but with the network: AutoModpack asks Modrinth. Port and voice only on 127.0.0.1."""
    import zipfile
    sh = lambda c: subprocess.run(["ssh", "-o", "BatchMode=yes", "-o", "ServerAliveInterval=20", host, c], capture_output=True, text=True)
    home = sh("echo $HOME").stdout.strip(); top, proof = f"{home}/wkupdate", f"{home}/wkproof"; far = lambda p: str(p).replace("/Users/", f"{proof}/Users/")
    now = pack.VERSION; later = now.rsplit(".", 1)[0] + f".{int(now.rsplit('.', 1)[1]) + 1}"
    mods = json.loads(LIST.read_text()); old = [dict(m) for m in mods]
    v = next(v for v in ask("/project/modmenu/version?loaders=%5B%22fabric%22%5D&game_versions=%5B%221.21.1%22%5D") if v["files"][0]["filename"] != next(m for m in mods if m["slug"] == "modmenu")["file"])
    next(m for m in old if m["slug"] == "modmenu").update(file=v["files"][0]["filename"], url=v["files"][0]["url"], size=v["files"][0]["size"], **v["files"][0]["hashes"])
    place = OUT / "update"; shutil.rmtree(place, ignore_errors=True)
    release(jar, now, place / "one", old); release(jar, later, place / "two", change={"config/yosbr/config/neat-client.json5": "{}\n"})
    # The player's folder as a launcher makes it from the .mrpack.
    game = place / "game"; files = {m["file"]: m for m in old}
    with zipfile.ZipFile(next((place / "one").glob("*.mrpack"))) as z:
        for n in z.namelist():
            if n.startswith(("overrides/", "client-overrides/")): (f := game / n.split("/", 1)[1]).parent.mkdir(parents=True, exist_ok=True); f.write_bytes(z.read(n))
        for f in json.loads(z.read("modrinth.index.json"))["files"]: (to := game / f["path"]).parent.mkdir(parents=True, exist_ok=True); shutil.copy2(fetch(files[to.name.removesuffix(".disabled")]), to)
    dev = check.cp("clientRuntime"); shutil.copy2(harness(dev, UPDATE), place / "harness.jar")
    libs = [c for c in dev if "/loom-cache/" not in c and "/dev/lib/" not in c and "loom.mappings" not in c and "dev-launch-injector" not in c and "/net.fabricmc.fabric-api/" not in c and "natives-macos" not in c]
    mc = [GRADLE / "fabric-loom/1.21.1/minecraft-client.jar", next(GRADLE.glob("modules-2/files-2.1/net.fabricmc/intermediary/1.21.1/*/intermediary-1.21.1-v2.jar"))]; server_jar = GRADLE / "fabric-loom/1.21.1/minecraft-extracted_server.jar"
    (OUT / "files.txt").write_text("\n".join(str(f).lstrip("/") for f in [*libs, *mc, server_jar, GRADLE / "fabric-loom/assets"]) + "\n")
    subprocess.run(["rsync", "-aLr", f"--files-from={OUT / 'files.txt'}", "/", f"{host}:{proof}/"], check=True)
    sh(f"mkdir -p {top}"); subprocess.run(["rsync", "-a", "--delete", "--exclude=*.mrpack", f"{place}/", f"{host}:{top}/new/"], check=True)
    natives = [f"{proof}/natives/{n}" for n in sh(f"ls {proof}/natives").stdout.split()]
    server_cp = ":".join(map(far, [*(c for c in libs if c in set(check.cp("runtime"))), server_jar, mc[1]])); game_cp = ":".join([*map(far, libs), *natives, *map(far, mc)])
    (place / "play.sh").write_text(f'''#!/bin/bash
W={top}/run-$(date +%m%d-%H%M%S); mkdir -p $W/home $W/server; ln -sfn $W {top}/last; cd $W; export HOME=$W/home; J=$(ls {home}/wkfar/jdk/bin/java)
cp -R {top}/new/game game; cp {top}/eula.txt server/
serve() {{ # $1 the version: its files over the old ones, as UPDATE.md says
cp -R {top}/new/$1/server/. server/; (cd server; ./get-mods.sh) > get-$1.log 2>&1 || {{ echo "GET-MODS FAILED"; tail -5 get-$1.log; exit 3; }}
printf 'online-mode=false\\nserver-port=25871\\nserver-ip=127.0.0.1\\nlevel-type=minecraft\\\\:normal\\nlevel-seed=7\\nspawn-protection=0\\nallow-flight=true\\nview-distance=6\\nmax-tick-time=-1\\n' > server/server.properties
mkdir -p server/config/voicechat; printf 'port=25872\\nbind_address=127.0.0.1\\n' > server/config/voicechat/voicechat-server.properties
rm -f in; mkfifo in; (cd server; exec $J -Xmx3g -XX:+UseSerialGC -cp {server_cp} net.fabricmc.loader.impl.launch.knot.KnotServer nogui < ../in > ../server-$1.log 2>&1) & S=$!; exec 5> in
for i in $(seq 400); do grep -q 'Done (' server-$1.log && break; kill -0 $S 2>/dev/null || break; sleep 1; done
grep -q 'Done (' server-$1.log || {{ echo "SERVER $1 DID NOT START"; kill -9 $S; exit 3; }}
echo 'automodpack invite 127.0.0.1:25871' >&5; sleep 5; echo "server $1 up, $(ls server/mods/worldkeepers-*)"; }}
down() {{ echo stop >&5; for i in $(seq 60); do kill -0 $S 2>/dev/null || break; sleep 1; done; kill -9 $S 2>/dev/null; exec 5>&-; echo "server down"; }}
play() {{ # $1 name of the start, $2 address or nothing
echo "== $1"; (cd game; timeout 600 $J -Xmx4g -XX:+UseG1GC -Dautomodpack.data.root=$W/data -Dfabric.addMods={top}/new/harness.jar -Dharness.out=$W -Dharness.run=$1 -Dharness.join="$2" -cp {game_cp} net.fabricmc.loader.impl.launch.knot.KnotClient --username Dev --version 1.21.1 --accessToken 0 --assetIndex 1.21.1-17 --assetsDir {far(GRADLE / 'fabric-loom/assets')} --gameDir . --width 1280 --height 720 > ../game-$1.log 2>&1); echo "ended with $?"
grep -E 'HARNESS (CONNECTS|JOINED|TITLE|DISCONNECTED|STUCK|ERROR|CLOSES|KEYS|PRESS)|HARNESS MOD (worldkeepers|modmenu|harness|automodpack) ' game-$1.log; echo "doubles: $(sed -n 's/.*HARNESS MOD \\([^ ]*\\) .*/\\1/p' game-$1.log | sort | uniq -d | tr '\\n' ' ')"
echo "files: $(find game/mods game/automodpack \\( -name 'worldkeepers-*.jar' -o -name 'modmenu-*.jar' \\) | tr '\\n' ' ')"; sum "$1"; }}
sum() {{ (cd game; sha1sum options.txt config/neat-client.json5 servers.dat 2>/dev/null | cut -c1-12,41- | tr '\\n' ' '; grep '"maxDistance"' config/neat-client.json5); }}
until_in() {{ for n in 1 2 3; do play $1$n "$2"; grep -q 'HARNESS JOINED' game-$1$n.log && return; done; echo "NEVER JOINED: $1"; }}
serve one; A=$(grep -ho '127.0.0.1:25871#amp2=[^ ]*' server-one.log | head -1); echo "invite: ${{A:0:30}}"
until_in first "$A"
sed -i 's/^key_key.jump:.*/key_key.jump:key.keyboard.j/; s/^fov:.*/fov:0.5/' game/options.txt; sed -i 's/"maxDistance": [0-9]*/"maxDistance": 33/' game/config/neat-client.json5; echo "changed by the player:"; sum
down; serve two
until_in second 127.0.0.1:25871
down; play off ""; play off_join 127.0.0.1:25871
echo ENDED
''')
    seal = sh(f"cat {proof}/sealed.sh").stdout.replace(" --net ", " ").replace("ip link set lo up; ", ""); (place / "sealed.sh").write_text(seal)
    subprocess.run(["rsync", "-a", "--chmod=+x", str(place / "play.sh"), str(place / "sealed.sh"), f"{host}:{top}/"], check=True)
    sh(f"cp ~/worldkeepers-server/eula.txt {top}/")
    subprocess.run(["ssh", "-o", "BatchMode=yes", "-o", "ServerAliveInterval=20", host, f"MAC=wkupdate-home; mkdir -p {proof}/$MAC; MAC=$MAC {top}/sealed.sh {top}/play.sh"])
    subprocess.run(["rsync", "-a", "--include=*.log", "--include=screenshots/", "--include=*.png", "--exclude=*", f"{host}:{top}/last/", f"{place}/got/"], check=True)


def new_mods(run):
    """Ids of the mods that bring items, menus or settings of their own."""
    import zipfile
    ids = {json.loads(zipfile.ZipFile(j).read("fabric.mod.json"), strict=False)["id"] for j in (run / "mods").glob("*.jar")}
    return sorted(ids & {"create", "farmersdelight", "tide", "tonifarming", "toms_storage", "reinfchest", "lootr", "emi_loot", "mr_neoenchant", "veinminer", "betterdungeons", "bettermineshafts", "rightclickharvest", "travelersbackpack"})


def boot(seconds, everything, tour='', jar=None, shader=True, other=None, options='', both=False, java=('-Xmx1900m', '-XX:+UseSerialGC'), extra=(), packs=(), host=None):
    mods = [m for m in json.loads(LIST.read_text()) if (everything or m["required"]) and m["slug"] != "automodpack"]  # it stops the join with its own windows, "update" tests it
    jars = [fetch(m) for m in mods]
    own = sorted((f for f in (check.MAIN / "build/libs").glob("worldkeepers-*.jar") if "sources" not in f.name), key=lambda f: f.stat().st_mtime)[-1:]
    if jar: own = [Path(jar).resolve()]
    print(f"{len(mods)} companions, our jar: {own[0] if own else 'not built'}")
    dev = check.cp("clientRuntime")
    jars += [Path(x).resolve() for x in extra]
    keep = RUN / ".fabric"
    for f in RUN.iterdir() if RUN.exists() else []:
        if f != keep: shutil.rmtree(f) if f.is_dir() and not f.is_symlink() else f.unlink()
    (RUN / "mods").mkdir(parents=True, exist_ok=True)
    for f in OUT.glob("*.png"): f.unlink()
    (RUN / "shaderpacks").mkdir(exist_ok=True)
    for j in [*jars, *own, harness(dev)]: (RUN / ("shaderpacks" if j.suffix == ".zip" else "mods") / j.name).symlink_to(j)
    for rel, data in pack.overrides().items(): (RUN / rel).parent.mkdir(parents=True, exist_ok=True); (RUN / rel).write_bytes(data)
    opts = RUN / "config/yosbr/options.txt"; opts.parent.mkdir(parents=True, exist_ok=True)
    forced = {"soundCategory_master": "0.0", "pauseOnLostFocus": "false", "enableVsync": "false", "maxFps": "260", "tutorialStep": "none", "onboardAccessibility": "false"}
    lines = [l for l in (opts.read_text().splitlines() if opts.exists() else []) if l.split(":")[0] not in forced]
    opts.write_text("\n".join(lines + [f"{k}:{v}" for k, v in forced.items()]) + "\n")
    if not shader: (RUN / "config/yosbr/config/iris.properties").write_text("enableShaders=false\n")
    if other:
        (RUN / "shaderpacks" / Path(other).name).symlink_to(Path(other).resolve())
        (RUN / "config/yosbr/config/iris.properties").write_text(f"enableShaders=true\nshaderPack={Path(other).name}\nmaxShadowRenderDistance=16\n")
        (RUN / f"shaderpacks/{Path(other).name}.txt").write_text(options.replace(",", "\n") + "\n")
    for x in packs: (RUN / "resourcepacks").mkdir(exist_ok=True); (RUN / "resourcepacks" / Path(x).name).symlink_to(Path(x).resolve())
    # It throttles a window nobody sees to zero frames.
    (RUN / "config").mkdir(exist_ok=True); (RUN / "config/dynamic_fps.json").write_text('{"enabled": false}')
    libs = [c for c in dev if "/loom-cache/" not in c and "/dev/lib/" not in c and "loom.mappings" not in c and "dev-launch-injector" not in c and "/net.fabricmc.fabric-api/" not in c]
    game = [GRADLE / "fabric-loom/1.21.1/minecraft-client.jar", next(GRADLE.glob("modules-2/files-2.1/net.fabricmc/intermediary/1.21.1/*/intermediary-1.21.1-v2.jar"))]
    if host: return box(host, seconds, libs, game, [*mods, *({"file": Path(x).name, "side": "both"} for x in extra)], own)
    log = OUT / "game.log"
    with check.Slot("client", 3), open(log, "w") as f:
        try:
            code = subprocess.run([check.JAVA / "java", "-XstartOnFirstThread", f"-Xbootclasspath/a:{ROOT / 'dev/silent.jar'}", *java, f"-Dharness.out={OUT}", f"-Dharness.tour={tour}", f"-Dharness.both={str(both).lower()}", "-cp", ":".join(map(str, [*libs, *game])), "net.fabricmc.loader.impl.launch.knot.KnotClient",
                                   "--username", "Dev", "--version", "1.21.1", "--accessToken", "0", "--assetIndex", "1.21.1-17", "--assetsDir", GRADLE / "fabric-loom/assets", "--gameDir", RUN, "--width", "1280", "--height", "720"],
                                  env={**os.environ, "ALSOFT_DRIVERS": "null"}, cwd=RUN, stdout=f, stderr=subprocess.STDOUT, timeout=seconds).returncode
        except subprocess.TimeoutExpired: code = f"stopped after {seconds} s"
    for p in (OUT / "screenshots").glob("*.png"): p.rename(OUT / p.name)
    check.report(log, r"HARNESS (?!KEY (?!CLASH))|/ERROR|/FATAL|Caused by|incompatible|conflict|Mixin apply .*failed|Exception", 60)
    for c in RUN.glob("crash-reports/*.txt"): print("CRASH REPORT", c)
    text = log.read_text(errors="replace")
    done = "HARNESS DONE" in text and "HARNESS KEY CLASH" not in text
    print(f"exit={code} log: {log}\npictures: {', '.join(sorted(p.name for p in OUT.glob('*.png')))}\n{'PACK OK' if done and code == 0 else 'PACK FAILED'}")
    sys.exit(0 if done and code == 0 else 1)


if __name__ == "__main__":
    a = sys.argv[1:]
    if a[:1] == ["lock"]: lock(a[1:])
    elif a[:1] == ["update"]: update(a[1], a[a.index("--jar") + 1] if "--jar" in a else ROOT / "pack/mods" / pack.JAR)
    else:
        after = lambda k: a[a.index(k) + 1] if k in a else None
        more = {"extra": (after("--with") or "").split(",") if "--with" in a else (), "packs": after("--pack").split(",") if "--pack" in a else (), "host": after("box")}
        boot(int(next((x for x in a if x.isdigit()), 900 if "tour" in a else 300)), "all" in a, after("tour") or "", after("--jar"), "noshader" not in a, after("--shader"), next((x for x in a if "=" in x), ""), "both" in a, *([after("--java").split()] if "--java" in a else []), **more)
