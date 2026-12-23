#!/usr/bin/env python3
"""tools/packtest.py [seconds]          boot the real game with our jar (if built), Fabric API and all companions, hidden and muted. Default 300 s
tools/packtest.py [seconds] all       the optional ones too
tools/packtest.py lock [slug ...]     ask Modrinth for the newest file of those mods (without names: of entries that have no file yet)
tools/packtest.py tour a,b,c [both] [--shader FILE.zip [K=V,K=V]]   photograph those scenes of our mod in the released game and measure frames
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
    req = urllib.request.Request("https://api.modrinth.com/v2" + path, headers={"User-Agent": "modlist-check/1.0"})
    return json.load(urllib.request.urlopen(req, timeout=30))


def lock(only):
    mods = json.loads(LIST.read_text())
    info = {p["slug"]: p for p in ask("/projects?ids=" + urllib.parse.quote(json.dumps([m["slug"] for m in mods])))}
    have, needs, clash = {info[m["slug"]]["id"] for m in mods} | {FABRIC_API}, [], []
    for m in mods:
        p = info[m["slug"]]
        if m["slug"] in only or not only and "url" not in m:
            found = ask(f"/project/{m['slug']}/version?loaders=%5B%22{'iris' if p['project_type'] == 'shader' else 'fabric'}%22%5D&game_versions=%5B%221.21.1%22%5D")
            v = next((v for v in found if v["version_type"] == "release"), found[0])
            f = next((f for f in v["files"] if f["primary"]), v["files"][0])
            m.update(name=p["title"], version=v["version_number"], file=f["filename"], size=f["size"], url=f["url"], sha512=f["hashes"]["sha512"], sha1=f["hashes"]["sha1"],
                     side="client" if p["server_side"] == "unsupported" and m["slug"] != "yosbr" else "both",
                     licence=p["license"]["id"], page=f"https://modrinth.com/{p['project_type']}/{m['slug']}", needs=[])
            for d in v["dependencies"]:
                if d["dependency_type"] == "required" and d["project_id"] != FABRIC_API: m["needs"].append(d["project_id"])
                if d["dependency_type"] == "incompatible" and d["project_id"] in have: clash.append((m["slug"], d["project_id"]))
    ids = {p["id"]: s for s, p in info.items()}
    for m in mods:
        for d in m.get("needs", []):
            if d not in ids and d not in ids.values(): needs.append((m["slug"], d))
        m["needs"] = [ids.get(d, d) for d in m.get("needs", [])]
    order = "slug name group version file url sha512 sha1 size side required licence needs page why".split()
    LIST.write_text("[\n" + ",\n".join(json.dumps({k: m[k] for k in order if k in m}, ensure_ascii=False) for m in mods) + "\n]\n")
    print(len(mods), "mods,", sum(m["size"] for m in mods) >> 20, "MB")
    if needs or clash: sys.exit(f"missing dependencies: {needs}\nincompatible: {clash}")


def fetch(m):
    f = check.MAIN / "build/companions" / m["file"]
    if not f.exists() or hashlib.sha512(f.read_bytes()).hexdigest() != m["sha512"]:
        f.parent.mkdir(parents=True, exist_ok=True)
        data = urllib.request.urlopen(urllib.request.Request(m["url"], headers={"User-Agent": "modlist-check/1.0"}), timeout=120).read()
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
        boolean on = mode.equals("shader");
        if (MODES.length > 1) try {
            Object iris = Class.forName("net.irisshaders.iris.api.v0.IrisApi").getMethod("getInstance").invoke(null), config = Class.forName("net.irisshaders.iris.api.v0.IrisApi").getMethod("getConfig").invoke(iris);
            Class.forName("net.irisshaders.iris.api.v0.IrisApiConfig").getMethod("setShadersEnabledAndApply", boolean.class).invoke(config, on);
        } catch (ReflectiveOperationException e) { System.out.println("HARNESS no Iris: " + e); }
    }

    static final java.util.concurrent.atomic.AtomicInteger COUNT = new java.util.concurrent.atomic.AtomicInteger();
    static final java.util.concurrent.atomic.AtomicLong WORST = new java.util.concurrent.atomic.AtomicLong();
    private static long last;

    private void step(Minecraft mc) {
        if (TOUR.length > 0 && state > 3) { tour(mc); return; }
        if (wait-- > 0) return;
        switch (state++) {
            case 0 -> { if (mc.getOverlay() != null || mc.screen == null) state = 0; else wait = 100; }
            case 1 -> {
                shot(mc, "1_title");
                Map<String, List<String>> keys = new TreeMap<>();
                Set<String> ours = new HashSet<>();
                for (KeyMapping k : mc.options.keyMappings) {
                    if (k.getCategory().equals("Worldkeepers")) ours.add(k.getName());
                    if (!k.isUnbound() && !k.getCategory().equals("key.categories.creative")) keys.computeIfAbsent(k.saveString(), x -> new ArrayList<>()).add(k.getName());
                    System.out.println("HARNESS KEY " + k.getName() + " " + k.saveString());
                }
                keys.forEach((k, v) -> { if (v.size() > 1) System.out.println("HARNESS " + (v.stream().anyMatch(ours::contains) ? "KEY CLASH " : "shared key ") + k + " " + v); });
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


def harness(cp):
    """Compiles against readable names, then translates to the names of the released game."""
    src, cls, jar = OUT / "src/harness", OUT / "classes", OUT / "harness.jar"
    for d in (src / "mixin", cls): shutil.rmtree(d, ignore_errors=True); d.mkdir(parents=True)
    (src / "PackHarness.java").write_text(HARNESS)
    shutil.copy(ROOT / "tools/shots/src/harness/mixin/WindowMixin.java", src / "mixin")
    shutil.copy(ROOT / "tools/shots/res/harness.mixins.json", cls)
    (cls / "fabric.mod.json").write_text(json.dumps({"schemaVersion": 1, "id": "harness", "version": "1.0.0", "environment": "client", "entrypoints": {"client": ["harness.PackHarness"]}, "mixins": ["harness.mixins.json"]}))
    subprocess.run([check.JAVA / "javac", "-proc:none", "-nowarn", "--release", "21", "-d", cls, "-cp", ":".join([*cp, str(check.OUT / "main")]), *map(str, src.rglob("*.java"))], check=True)
    lib = [str(next(GRADLE.glob(f"modules-2/files-2.1/net.fabricmc/{n}/*/*/{n}-*[0-9].jar"))) for n in ("tiny-remapper", "mapping-io")] + [c for c in cp if "/org.ow2.asm/" in c]
    game = [c for c in cp if "minecraftMaven" in c]
    jar.unlink(missing_ok=True)
    subprocess.run([check.JAVA / "java", "-cp", ":".join(lib), "net.fabricmc.tinyremapper.Main", cls, jar, next(GRADLE.glob("fabric-loom/1.21.1/loom.mappings*/mappings.tiny")), "named", "intermediary", *game], check=True, stdout=subprocess.DEVNULL)
    return jar


def boot(seconds, everything, tour='', jar=None, shader=True, other=None, options='', both=False, java=('-Xmx1900m', '-XX:+UseSerialGC')):
    mods = [m for m in json.loads(LIST.read_text()) if everything or m["required"]]
    jars = [fetch(m) for m in mods]
    own = sorted((f for f in (check.MAIN / "build/libs").glob("worldkeepers-*.jar") if "sources" not in f.name), key=lambda f: f.stat().st_mtime)[-1:]
    if jar: own = [Path(jar).resolve()]
    print(f"{len(mods)} companions, our jar: {own[0] if own else 'not built'}")
    dev = check.cp("clientRuntime")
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
    # It throttles a window nobody sees to zero frames.
    (RUN / "config").mkdir(exist_ok=True); (RUN / "config/dynamic_fps.json").write_text('{"enabled": false}')
    libs = [c for c in dev if "/loom-cache/" not in c and "loom.mappings" not in c and "dev-launch-injector" not in c and "/net.fabricmc.fabric-api/" not in c]
    game = [GRADLE / "fabric-loom/1.21.1/minecraft-client.jar", next(GRADLE.glob("modules-2/files-2.1/net.fabricmc/intermediary/1.21.1/*/intermediary-1.21.1-v2.jar"))]
    log = OUT / "game.log"
    with check.Slot("client", 3), open(log, "w") as f:
        try:
            code = subprocess.run([check.JAVA / "java", "-XstartOnFirstThread", *java, f"-Dharness.out={OUT}", f"-Dharness.tour={tour}", f"-Dharness.both={str(both).lower()}", "-cp", ":".join(map(str, [*libs, *game])), "net.fabricmc.loader.impl.launch.knot.KnotClient",
                                   "--username", "Dev", "--version", "1.21.1", "--accessToken", "0", "--assetIndex", "1.21.1-17", "--assetsDir", GRADLE / "fabric-loom/assets", "--gameDir", RUN, "--width", "1280", "--height", "720"],
                                  cwd=RUN, stdout=f, stderr=subprocess.STDOUT, timeout=seconds).returncode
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
    else:
        after = lambda k: a[a.index(k) + 1] if k in a else None
        boot(int(next((x for x in a if x.isdigit()), 900 if "tour" in a else 300)), "all" in a, after("tour") or "", after("--jar"), "noshader" not in a, after("--shader"), next((x for x in a if "=" in x), ""), "both" in a, *([after("--java").split()] if "--java" in a else []))
