package dev.worldkeepers.client.ui;

import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.client.Scenes;
import dev.worldkeepers.combat.CombatSystem;
import dev.worldkeepers.core.Balance;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.world.WorldSystem;
import dev.worldkeepers.worlds.EmptyThroneExtra;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.Unbreakable;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.io.File;
import java.lang.management.ManagementFactory;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.*;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/** Plays the last two worlds in the real client: every boss, the First Draft, all four endings. */
public final class QaFinale {
    private static final String ET = "empty_throne:", FH = "false_heaven:";
    private static final File OUT = new File(System.getProperty("harness.out", "."));

    private static volatile String[] foes = {};
    private static int shots, hits, blows;
    private static float hurt, worst;
    /** Who hit the player, how often. */
    private static final Map<String, Integer> FROM = new java.util.concurrent.ConcurrentHashMap<>();

    private QaFinale() {}

    public static void init() {
        Scenes.add("qa_finale", mc -> run(QaFinale::finale), 20 * 900);
        Scenes.add("qa_draft", mc -> run(QaFinale::draftAgain), 20 * 900);
        Scenes.add("qa_courts", mc -> run(QaFinale::courts), 20 * 900);
        Scenes.add("qa_looks", mc -> run(QaFinale::looks), 20 * 900);
        Scenes.add("qa_heaven", mc -> run(QaFinale::heaven), 20 * 900);
        ServerTickEvents.END_SERVER_TICK.register(QaFinale::bot);
        ServerLivingEntityEvents.AFTER_DAMAGE.register((e, source, base, taken, blocked) -> {
            if (e instanceof WkMob && source.getDirectEntity() instanceof ServerPlayer) hits++;
            if (e instanceof ServerPlayer) FROM.merge(source.getEntity() instanceof WkMob m ? m.contentId() : source.getMsgId(), 1, Integer::sum);
        });
    }

    // --- the script runs on its own thread and asks the two sides of the game ------------------------------------------

    private static void run(Runnable script) {
        Thread t = new Thread(() -> {
            part("script", script);
            log("END after " + uptime() + " s");
            mc().execute(() -> mc().stop());
        }, "qa");
        t.setDaemon(true);
        t.start();
    }

    private static void part(String name, Runnable run) {
        try {
            run.run();
        } catch (Throwable t) {
            log("FAILED " + name + ": " + t);
            t.printStackTrace(System.out);
        }
    }

    private static Minecraft mc() {
        return Minecraft.getInstance();
    }

    private static MinecraftServer server() {
        return mc().getSingleplayerServer();
    }

    private static void log(String text) {
        System.out.println("QA " + text);
    }

    private static long uptime() {
        return ManagementFactory.getRuntimeMXBean().getUptime() / 1000;
    }

    private static <T> T ask(Function<ServerPlayer, T> f) {
        Supplier<T> job = () -> f.apply(server().getPlayerList().getPlayers().getFirst());
        return server().submit(job).join();
    }

    private static void tell(Consumer<ServerPlayer> f) {
        ask(p -> {
            f.accept(p);
            return 0;
        });
    }

    private static <T> T client(Supplier<T> f) {
        return mc().submit(f).join();
    }

    private static void onClient(Runnable f) {
        client(() -> {
            f.run();
            return 0;
        });
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
    }

    private static boolean until(BooleanSupplier done, int seconds) {
        for (long end = System.currentTimeMillis() + seconds * 1000L; System.currentTimeMillis() < end; sleep(100)) if (done.getAsBoolean()) return true;
        return done.getAsBoolean();
    }

    private static void rate(float ticks) {
        tell(p -> p.server.tickRateManager().setTickRate(ticks));
    }

    /** Runs fast up to this server tick, then at normal speed again. */
    private static void skipTo(int tick) {
        rate(160);
        until(() -> server().getTickCount() >= tick, 60);
        rate(20);
        sleep(500);
    }

    private static void shot(String name, boolean gui) {
        onClient(() -> {
            if (mc().screen != null) {
                log("closed a " + mc().screen.getClass().getSimpleName());
                mc().setScreen(null);
            }
            mc().options.hideGui = !gui;
        });
        until(() -> client(() -> mc().levelRenderer.hasRenderedAllSections()), 10);
        sleep(400);
        snap(name);
    }

    private static void snap(String name) {
        onClient(() -> Screenshot.grab(OUT, String.format("%02d_%s.png", ++shots, name), mc().getMainRenderTarget(), c -> {}));
        sleep(250);
    }

    // --- places --------------------------------------------------------------------------------------------------------

    private static String fact(String key) {
        return Facts.get(server(), key);
    }

    private static Vec3 point(String id) {
        BlockPos at = ask(p -> WorldSystem.find(p.server, id));
        if (at == null) log("NO POINT " + id);
        return at == null ? Vec3.ZERO : Vec3.atBottomCenterOf(at);
    }

    private static ServerLevel level(MinecraftServer s, String id) {
        return Worldkeepers.level(s, id.substring(0, id.indexOf(':')));
    }

    private static void go(ServerPlayer p, ServerLevel l, Vec3 at, Vec3 to) {
        Vec3 d = to.subtract(at.add(0, 1.62, 0));
        p.teleportTo(l, at.x, at.y, at.z, (float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG), (float) (-Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG));
    }

    /** Stands on free ground around a spot and looks at it. */
    private static void stand(ServerPlayer p, ServerLevel l, Vec3 to, double r) {
        for (int i = 0; i < 16; i++) for (int dy : new int[]{0, 1, -1, 2, -2}) {
            BlockPos b = BlockPos.containing(to.x + Math.cos(i * .8) * r, to.y + dy, to.z + Math.sin(i * .8) * r);
            Vec3 q = Vec3.atBottomCenterOf(b);
            if (!l.noCollision(p.getDimensions(Pose.STANDING).makeBoundingBox(q)) || l.getBlockState(b.below()).getCollisionShape(l, b.below()).isEmpty()) continue;
            go(p, l, q, to.add(0, 1.5, 0));
            return;
        }
        go(p, l, to, to.add(0, 1.5, 0));
    }

    private static void view(String ns, Vec3 from, Vec3 to) {
        tell(p -> {
            p.setGameMode(GameType.CREATIVE);
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            go(p, level(p.server, ns), from.subtract(0, 1.62, 0), to);
        });
    }

    private static void sweep(String ns) {
        for (JsonObject s : Content.objects(Content.file(ns), "sites")) {
            if (uptime() > 480) {
                log("no time for the other sites");
                return;
            }
            String id = Content.str(s, "id", "");
            id = id.substring(id.indexOf(':') + 1);
            Scenes.Scene scene = Scenes.ALL.get("site_" + ns + "_" + id);
            if (scene == null) continue;
            tell(p -> p.setGameMode(GameType.CREATIVE));
            onClient(() -> scene.setup().accept(mc()));
            sleep(4000);
            shot("site_" + id, false);
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> inside(String type, String field) {
        try {
            Class<?> c = Class.forName(type);
            Method of = c.getDeclaredMethod("of", MinecraftServer.class);
            of.setAccessible(true);
            Field f = c.getDeclaredField(field);
            f.setAccessible(true);
            return (Map<String, Object>) f.get(of.invoke(null, server()));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static GlobalPos place(String id) {
        return ask(p -> {
            Object at = inside("dev.worldkeepers.mob.MobData", "places").get(id);
            if (at == null) return null;
            try {
                Field f = at.getClass().getDeclaredField("at");
                f.setAccessible(true);
                return (GlobalPos) f.get(at);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        });
    }

    // --- somebody who fights and never dodges --------------------------------------------------------------------------

    private static boolean awake(WkMob m) {
        return m != null && m.isAlive() && m.state() != WkMob.State.SLEEP && m.state() != WkMob.State.KNEEL;
    }

    private static void bot(MinecraftServer s) {
        String[] ids = foes;
        if (ids.length == 0 || s.getPlayerList().getPlayers().isEmpty()) return;
        ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
        ServerLevel l = p.serverLevel();
        CompoundTag waits = Keeper.of(p).sub("waiting");
        float lost = p.getMaxHealth() - p.getHealth() + waits.getFloat("harm");
        if (lost > .4f) {
            blows++;
            hurt += lost;
            worst = Math.max(worst, lost);
        }
        waits.putFloat("harm", 0);
        p.setHealth(p.getMaxHealth());
        p.getFoodData().setFoodLevel(20);
        WkMob m = null;
        for (String id : ids) {
            WkMob x = MobSystem.find(l, id);
            if (m == null && awake(x) && !x.isInvulnerable()) m = x;
        }
        if (m == null) return;
        Vec3 d = m.position().subtract(p.position());
        if (d.horizontalDistance() - m.getBbWidth() / 2 > 3.5 || Math.abs(d.y) > 3) stand(p, l, m.position(), m.getBbWidth() / 2 + 2);
        if (ids[0].startsWith(FH) && p.tickCount % 170 == 0) p.gameMode.useItem(p, l, p.getOffhandItem(), InteractionHand.OFF_HAND);
        if (p.getAttackStrengthScale(.5f) >= 1) p.attack(m);
    }

    /** Hits exactly as hard as the balance expects in this act. The swords of the mod do not carry their damage as an attribute. */
    private static ItemStack weapon(String ns) {
        ItemStack s = new ItemStack(Items.DIAMOND_SWORD);
        s.set(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, Balance.weapon(Balance.tier((int) Content.num(Content.world(ns), "act", 4))) - 1, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED, new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, -2.4, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND).build());
        s.set(DataComponents.UNBREAKABLE, new Unbreakable(false));
        return s;
    }

    private static void arm(ServerPlayer p, String ns) {
        p.setGameMode(GameType.SURVIVAL);
        p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400);
        p.setHealth(p.getMaxHealth());
        p.setItemInHand(InteractionHand.MAIN_HAND, weapon(ns));
        for (Item i : BuiltInRegistries.ITEM) if (i instanceof ArmorItem a && BuiltInRegistries.ITEM.getKey(i).getNamespace().equals(ns) && BuiltInRegistries.ITEM.getKey(i).getPath().contains("_medium_")) {
            ItemStack piece = new ItemStack(i);
            p.setItemSlot(a.getEquipmentSlot(), piece);
            if (a.getEquipmentSlot() == net.minecraft.world.entity.EquipmentSlot.CHEST) log("ARMOUR " + ns + " tier " + CombatSystem.tier(piece) + ", the act expects " + Balance.tier((int) Content.num(Content.world(ns), "act", 4)));
        }
        if (ns.equals("false_heaven")) p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(FH + "handbell"))));
    }

    private static boolean beaten(String... ids) {
        for (String id : ids) if (!fact(id.replace(":", ":boss_")).equals("beaten")) return false;
        return true;
    }

    /** Goes to the place of a boss and lets it notice. */
    private static void meet(String id) {
        if (place(id) == null) for (JsonObject s : Content.objects(Content.file(id.substring(0, id.indexOf(':'))), "sites")) {
            try (var raw = Content.build(Content.str(s, "build", Content.str(s, "id", "")))) {
                if (raw == null) continue;
                var in = new java.io.DataInputStream(new java.util.zip.GZIPInputStream(raw));
                if (!new String(in.readNBytes(in.readInt()), java.nio.charset.StandardCharsets.UTF_8).contains(id + "\"")) continue;
            } catch (java.io.IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
            String site = Content.str(s, "id", "");
            log("LOOKING for " + id + " in " + site);
            tell(p -> {
                p.setGameMode(GameType.CREATIVE);
                BlockPos c = WorldSystem.site(p.server, site).center();
                p.getAbilities().flying = true;
                p.onUpdateAbilities();
                p.teleportTo(level(p.server, id), c.getX(), c.getY() + 30, c.getZ(), 0, 60);
            });
            until(() -> place(id) != null, 10);
            break;
        }
        GlobalPos at = place(id);
        tell(p -> {
            arm(p, id.substring(0, id.indexOf(':')));
            if (at != null) stand(p, level(p.server, id), Vec3.atBottomCenterOf(at.pos()), 7);
        });
        sleep(3000);
        boolean there = ask(p -> MobSystem.find(p.serverLevel(), id) != null), woke = until(() -> ask(p -> awake(MobSystem.find(p.serverLevel(), id))), 4);
        log("MEET " + id + " place=" + (at == null ? "NONE" : at.pos().toShortString()) + " there=" + there + " woke by itself=" + woke);
        if (!woke) tell(p -> MobSystem.wake(p, id));
    }

    private static boolean fight(int seconds, String... ids) {
        String ns = ids[0].substring(0, ids[0].indexOf(':'));
        tell(p -> arm(p, ns));
        hits = blows = 0;
        hurt = worst = 0;
        int from = server().getTickCount();
        foes = ids;
        sleep(3000);
        shot(ids[0].substring(ns.length() + 1), true);
        rate(100);
        boolean won = until(() -> beaten(ids), seconds);
        foes = new String[0];
        rate(20);
        String left = won ? "" : ask(p -> {
            StringBuilder b = new StringBuilder(" LEFT");
            for (String id : ids) if (MobSystem.find(p.serverLevel(), id) instanceof WkMob m) b.append(' ').append(m.state()).append(" phase ").append(m.phase()).append(' ').append(Math.round(100 * m.getHealth() / m.getMaxHealth())).append("% at ").append(m.blockPosition().toShortString());
            return b.toString();
        });
        log(String.format("FIGHT %s won=%s hits=%d ticks=%d, took %d blows, worst %.1f, sum %.0f%s", ids[0], won, hits, server().getTickCount() - from, blows, worst, hurt, left));
        return won;
    }

    private static void minis(String ns) {
        Content.all("mobs").forEach((id, json) -> {
            if (id.startsWith(ns + ":") && Content.str(json, "kind", "").equals("miniboss") && uptime() < 500) part(id, () -> {
                meet(id);
                fight(35, id);
            });
        });
    }

    // --- the three scripts ---------------------------------------------------------------------------------------------

    private static void settled(String act) {
        tell(p -> {
            for (String s : "buried_sun=keep last_migration=free sleeping_kingdom=share bone_orchard=keep borrowed_moon=share seventh_expedition=free museum=share workshop=share".split(" ")) Facts.set(p.server, s.replace("=", ":resolution=").split("=")[0], s.split("=")[1]);
            Facts.set(p.server, "overworld:road", "share");
            Facts.set(p.server, "worldkeepers:act", act);
            if (act.equals("4")) Facts.set(p.server, FH + "resolution", "share");
            p.setGameMode(GameType.SURVIVAL);
        });
    }

    private static void arrive(String ns) {
        tell(p -> WorldSystem.warp(p, ns));
        sleep(8000);
        shot("arrival_" + ns, true);
        log("ARRIVAL " + ns + " at " + ask(p -> p.blockPosition().toShortString() + " ground=" + p.onGround()) + " quest " + ask(p -> Facts.questState.apply(p, ns.equals("empty_throne") ? ET + "take_a_number" : FH + "ever_well")));
    }

    private static void courts() {
        settled("4");
        arrive("empty_throne");
        part("work", () -> chores("sky", "house_", "tiny_house"));
        part("work", () -> chores("night", "bed_", "ward_bed"));
        String[][] all = {{"sky", "hanne", "edmund"}, {"night", "ruth", "walter"}, {"roads", "abel", "dinah"}};
        for (String[] c : all) part(c[0], () -> {
            tell(p -> Hooks.signal(p, ET + "enter_" + c[0]));
            sleep(4000);
            fight(75, ET + "ruler_" + c[1], ET + "ruler_" + c[2]);
            log("COURT " + c[0] + " won=" + until(() -> !fact(ET + "court_" + c[0]).equals(Facts.UNKNOWN), 8) + " odd one: " + fact(ET + "court_" + c[0]));
            sleep(1500);
        });
        log("third court: " + fact(ET + "third_court"));
        minis("empty_throne");
        sweep("empty_throne");
    }

    /** An hour of their work, done by somebody quick. */
    private static void chores(String court, String at, String calm) {
        List<BlockPos> spots = new ArrayList<>();
        for (int i = 0; i < 12; i++) spots.add(BlockPos.containing(point(ET + at + i)));
        tell(p -> {
            arm(p, "empty_throne");
            stand(p, level(p.server, ET), Vec3.atBottomCenterOf(spots.getFirst()), 3);
        });
        sleep(3000);
        tell(p -> Hooks.signal(p, ET + "work_" + court));
        rate(100);
        String flag = ET + "hour_" + court;
        boolean done = until(() -> ask(p -> {
            for (BlockPos b : spots) if (!BuiltInRegistries.BLOCK.getKey(p.serverLevel().getBlockState(b).getBlock()).getPath().equals(calm)) use(p, b);
            return Keeper.of(p).flag(flag);
        }), 45);
        rate(20);
        log("WORK " + court + " done=" + done);
    }

    private static void use(ServerPlayer p, BlockPos b) {
        p.gameMode.useItemOn(p, p.serverLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(b), Direction.UP, b, false));
    }

    private static Vec3 chair, down;

    /** A blow that would kill ten people. */
    private static void harmless(String when) {
        log("HARMLESS " + when + ": " + ask(p -> {
            float was = p.getHealth();
            p.invulnerableTime = 0;
            p.hurt(p.damageSources().generic(), 100000);
            return p.isAlive() && p.getHealth() >= was;
        }));
    }

    /** Dies for good, presses the button on the red screen, and looks where that leads. */
    private static void die(String when) {
        tell(ServerPlayer::kill);
        sleep(1500);
        String screen = client(() -> mc().screen == null ? "none" : mc().screen.getClass().getSimpleName());
        onClient(() -> {
            mc().player.respawn();
            mc().setScreen(null);
        });
        sleep(4000);
        log("DEATH " + when + ": saw " + screen + ", back in " + ask(p -> Worldkeepers.ns(p.level()) + " " + Math.round(p.position().distanceTo(chair)) + " blocks from the chair") + ", draft=" + fact(ET + "draft") + " ending=" + fact(ET + "ending") + ", the fight starts over=" + ask(p -> awake(MobSystem.find(p.serverLevel(), ET + "first_draft"))));
    }

    /** The nearest place at the height of the chair with 40 blocks of air under it. */
    private static Vec3 drop(ServerLevel l) {
        for (int r = 20; r < 108; r += 2) for (int a = 0; a < 360; a += 5) {
            Vec3 v = chair.add(Math.cos(Math.toRadians(a)) * r, 1, Math.sin(Math.toRadians(a)) * r);
            int top = -999;   // all nine columns, or the player stands on the edge
            for (int i = 0; i < 9; i++) {
                int x = Mth.floor(v.x) + i % 3 - 1, z = Mth.floor(v.z) + i / 3 - 1;
                top = Math.max(top, l.hasChunk(x >> 4, z >> 4) ? l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, x, z) : 999);
            }
            if (top < chair.y - 40) {
                log("DROP " + r + " blocks from the chair, " + Math.round(chair.y - top) + " deep");
                return v;
            }
        }
        log("DROP none within 108 blocks");
        return hall(0, 80, 6);
    }

    /** A spot in the hall: so far down the walk, so far to the side, so high. */
    private static Vec3 hall(double far, double side, double up) {
        return chair.add(down.scale(far)).add(-down.z * side, up, down.x * side);
    }

    /** Fights the Draft again and again and tells where everybody is. */
    private static void draftAgain() {
        enter();
        view(ET, hall(20, 0, 6), hall(0, 0, 0));
        sleep(17000);
        String draft = ET + "first_draft";
        List<String> all = new ArrayList<>(List.of("smith", "rain", "nurse", "boy", "walker", "youth"));
        all.replaceAll(x -> ET + "draft_" + x);
        all.add(draft);
        tell(p -> arm(p, "empty_throne"));
        for (int round = 1; round <= 6; round++) {
            FROM.clear();
            hits = blows = 0;
            hurt = worst = 0;
            tell(p -> {
                ServerLevel l = level(p.server, ET);
                for (var e : l.getAllEntities()) if (e instanceof WkMob m && m.contentId().startsWith(ET) && all.contains(m.contentId())) m.discard();
                Facts.set(p.server, ET + "loose", null);
                Facts.set(p.server, ET + "pieces", null);
                p.removeAllEffects();
                p.setHealth(p.getMaxHealth());
                go(p, l, hall(4, 0, 0), hall(-6, 0, 1.5));
                Vec3 at = hall(-8, 0, 0);
                MobSystem.place(l, draft, BlockPos.containing(at));
            });
            boolean woke = until(() -> ask(p -> awake(MobSystem.find(p.serverLevel(), draft))), 10);
            foes = all.toArray(String[]::new);
            rate(100);
            boolean letGo = false;
            for (int i = 0; i < 40 && !letGo; i++) {
                letGo = until(() -> ask(p -> MobSystem.find(p.serverLevel(), draft) instanceof WkMob m && m.phase() == EmptyThroneExtra.LAST && !m.isInvulnerable()), 4);
                if (!letGo) log("  " + round + "." + i + " hits " + hits + " " + ask(p -> where(p, all)));
            }
            foes = new String[0];
            rate(20);
            log(String.format("ROUND %d woke=%s let go=%s hits=%d blows=%d worst %.1f from %s", round, woke, letGo, hits, blows, worst, FROM));
        }
    }

    private static String where(ServerPlayer p, List<String> all) {
        StringBuilder out = new StringBuilder("player " + spotOf(p.position()) + " |");
        for (var e : p.serverLevel().getAllEntities()) if (e instanceof WkMob m && all.contains(m.contentId())) {
            out.append(' ').append(m.contentId().substring(ET.length())).append(' ').append(spotOf(m.position())).append(' ').append(m.state()).append(' ').append(Math.round(m.getHealth())).append('/').append(Math.round(m.getMaxHealth())).append(m.isInvulnerable() ? " invulnerable" : "").append(m.hasCustomName() ? " \"" + m.getCustomName().getString() + "\"" : "").append(" |");
        }
        return out.toString();
    }

    private static String spotOf(Vec3 v) {
        Vec3 d = v.subtract(chair);
        return Math.round(d.x) + "/" + Math.round(d.y) + "/" + Math.round(d.z);
    }

    private static void enter() {
        settled("4");
        tell(p -> {
            for (String f : "court_sky=hanne court_night=ruth court_roads=abel first_court=yes second_court=yes third_court=yes gate=open".split(" ")) Facts.set(p.server, ET + f.split("=")[0], f.split("=")[1]);
            Keeper.of(p).flag(ET + "cord", true);
        });
        chair = point(ET + "the_chair");
        down = point(ET + "walk_lamp_8").add(point(ET + "walk_lamp_9")).scale(.5).subtract(chair).multiply(1, 0, 1).normalize();
        log("HALL chair " + chair + " walk " + down);
    }

    private static void finale() {
        enter();
        view(ET, hall(120, 0, -30), hall(0, 0, 12));
        sleep(17000);
        shot("walk_to_chair", false);
        log("HILL on the seat, blocks of natural ground (0 is right): " + ask(p -> {
            ServerLevel l = level(p.server, ET);
            int n = 0;
            for (BlockPos b : BlockPos.betweenClosed(BlockPos.containing(chair.add(-57, 0, -8)), BlockPos.containing(chair.add(57, 24, 8)))) {
                if (Set.of("ledger_brick", "letter_peat", "night_lawn").contains(BuiltInRegistries.BLOCK.getKey(l.getBlockState(b).getBlock()).getPath())) n++;
            }
            return n;
        }));
        view(ET, hall(150, 40, -40), hall(0, 0, 0));
        sleep(3500);
        shot("gate_of_the_hall", false);
        view(ET, hall(-11, 0, 3.4), hall(60, 0, 9));
        sleep(3500);
        shot("behind_the_chair", false);
        view(ET, hall(9, 5, 2), hall(-2, 0, 1));
        sleep(2500);
        shot("the_chair", false);
        view(ET, hall(45, 105, 25), hall(0, 0, 4));
        sleep(3500);
        shot("hall_outside", false);

        String draft = ET + "first_draft";
        List<String> all = new ArrayList<>(List.of("smith", "rain", "nurse", "boy", "walker", "youth", "faceless"));
        all.replaceAll(x -> ET + "draft_" + x);
        all.add(draft);
        tell(p -> {
            arm(p, "empty_throne");
            go(p, level(p.server, ET), hall(4, 0, 0), hall(-6, 0, 1.5));
        });
        log("DRAFT woke by itself=" + until(() -> ask(p -> awake(MobSystem.find(p.serverLevel(), draft))), 10));
        hits = blows = 0;
        hurt = worst = 0;
        foes = all.toArray(String[]::new);
        sleep(3500);
        shot("first_draft", true);
        log("QUOTES a boss=" + until(() -> ask(p -> MobSystem.find(p.serverLevel(), draft) instanceof WkMob m && !m.shown().id.equals(draft)), 25) + " " + ask(p -> MobSystem.find(p.serverLevel(), draft).shown().id));
        snap("draft_as_somebody_else");
        foes = new String[0];
        float had = ask(p -> MobSystem.find(p.serverLevel(), draft).getHealth());
        tell(p -> {
            p.invulnerableTime = 0;
            p.hurt(p.damageSources().generic(), 100000);
        });
        sleep(700);
        log("FALL in the fight: alive=" + ask(ServerPlayer::isAlive) + ", " + ask(p -> Math.round(p.position().distanceTo(chair))) + " blocks from the chair, screen=" + client(() -> mc().screen != null) + ", the Draft keeps its wounds=" + (ask(p -> MobSystem.find(p.serverLevel(), draft).getHealth()) <= had));
        tell(p -> {
            p.removeAllEffects();
            p.setHealth(10);
            go(p, p.serverLevel(), drop(p.serverLevel()), chair);
        });
        for (int i = 0; i < 4; i++) {
            sleep(1500);
            log("  after " + (i + 1) * 1.5 + " s: " + ask(p -> Math.round(p.getY() - chair.y) + " higher than the chair, health " + p.getHealth() + ", the Draft awake=" + awake(MobSystem.find(p.serverLevel(), draft))));
        }
        log("OFF THE THRONE in the fight: alive=" + ask(ServerPlayer::isAlive) + ", " + ask(p -> Math.round(p.position().distanceTo(chair))) + " blocks from the chair, " + ask(p -> Math.round(p.getY() - chair.y)) + " higher, screen=" + client(() -> mc().screen != null) + ", the Draft awake=" + ask(p -> awake(MobSystem.find(p.serverLevel(), draft))));
        tell(p -> {
            p.setHealth(p.getMaxHealth());   // else the bot counts the 10 set above as one huge blow
            go(p, p.serverLevel(), hall(4, 0, 0), hall(-6, 0, 1.5));
        });
        sleep(1000);
        hits = blows = 0;
        hurt = worst = 0;
        foes = all.toArray(String[]::new);
        rate(100);
        sleep(6000);
        rate(20);
        shot("draft_in_pieces", true);
        int began = server().getTickCount();
        rate(100);
        boolean night = until(() -> ask(p -> MobSystem.find(p.serverLevel(), draft) instanceof WkMob m && m.phase() == EmptyThroneExtra.LAMPS && !m.isInvulnerable()), 170);
        rate(20);
        sleep(3000);
        shot("draft_in_the_dark", true);
        view(ET, hall(9, 2, 5), hall(-40, 40, 0));
        sleep(1500);
        shot("lamps_out", true);
        tell(p -> go(p, p.serverLevel(), hall(4, 0, 0), hall(-6, 0, 1.5)));
        rate(100);
        boolean letGo = until(() -> ask(p -> MobSystem.find(p.serverLevel(), draft) instanceof WkMob m && m.phase() == EmptyThroneExtra.LAST && !m.isInvulnerable()), 170);
        rate(20);
        sleep(5500);
        log("DRAFT in the dark=" + night + ", from the first piece to the end " + (server().getTickCount() - began) / 20 + " s of game time, friends lit " + EmptyThroneExtra.lit());
        log(String.format("DRAFT let go=%s hits=%d took %d blows, worst %.1f", letGo, hits, blows, worst));
        float before = ask(p -> MobSystem.find(p.serverLevel(), draft).getHealth());
        sleep(1500);
        log("DRAFT cannot be hit any more: " + (before == ask(p -> MobSystem.find(p.serverLevel(), draft).getHealth())));
        foes = new String[0];
        tell(p -> go(p, p.serverLevel(), hall(6, 0, 0), hall(14, 12, 1.5)));
        sleep(800);
        shot("the_people_who_came", true);
        harmless("when it is time to let go");
        tell(p -> WorldSystem.warp(p, "empty_throne"));
        rate(100);
        sleep(5000);
        rate(20);
        tell(p -> go(p, level(p.server, ET), hall(6, 0, 0), hall(14, 12, 1.5)));
        sleep(6000);
        log("LEFT the hall and came back: still time to let go=" + ask(p -> MobSystem.find(p.serverLevel(), draft) instanceof WkMob m && awake(m) && m.phase() == EmptyThroneExtra.LAST));
        for (int i = 0; i < 2; i++) for (String g : "warmth passage rest memory weight daring renewal jot".split(" ")) {
            tell(p -> {
                p.setHealth(p.getMaxHealth());
                if (MobSystem.find(p.serverLevel(), ET + "guest_" + g) instanceof WkMob n) UseEntityCallback.EVENT.invoker().interact(p, p.level(), InteractionHand.MAIN_HAND, n, null);
                else log("GUEST MISSING " + g);
            });
            sleep(120);
        }
        log("KNOTS given, draft=" + until(() -> !fact(ET + "draft").equals(Facts.UNKNOWN), 5) + " beaten=" + beaten(draft));

        int t = server().getTickCount();
        view(ET, hall(11, 8, 2.6), hall(0, 0, 1));
        skipTo(t + 520);
        shot("tolly_and_the_draft", true);
        harmless("while Tolly speaks");
        skipTo(t + 930);
        shot("tolly_knots", true);
        rate(160);
        log("TOLLY to the end=" + until(() -> fact(ET + "draft").equals("seen"), 90) + " ticks=" + (server().getTickCount() - t));
        rate(20);
        view(ET, hall(17, 0, 7), hall(-4, 0, 0));
        sleep(1500);
        shot("four_things", false);
        view(ET, hall(-9, 1, 1.7), hall(22, 0, 15));
        sleep(2500);
        shot("chair_under_the_lamps", false);
        view(ET, hall(-27, 0, 2.5), hall(10, 0, 26));
        sleep(2500);
        shot("ten_lamps_in_the_sky", false);
        view(ET, point(ET + "sky_lamp_0").add(down.scale(26)).add(0, 2, 0), point(ET + "sky_lamp_0"));
        sleep(2500);
        shot("a_lamp", false);

        tell(p -> {
            p.server.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_KEEPINVENTORY).set(true, p.server);
            p.setGameMode(GameType.SURVIVAL);
        });
        part("death before the vote", () -> die("before the vote"));
        ending("inherit", 0, 300, 500);
        part("back", () -> back(false));
        tell(p -> {
            for (String d : "warmth passage rest memory weight daring renewal foresight making".split(" ")) Facts.set(p.server, ET + "signed_" + d, "yes");
        });
        ending("complete", -1, 420, 1240);
        part("back", () -> back(true));
        ending("release", 1, 320, 760);
        part("back", () -> back(true));
        ending("destroy", 2, 480, 760);
    }

    private static void back(boolean undecided) {
        tell(p -> {
            if (undecided) {
                for (String f : List.of("ending", "resolution", "scene")) Facts.set(p.server, ET + f, null);
                Facts.set(p.server, "worldkeepers:act", "4");
                inside("dev.worldkeepers.story.Save", "votes").remove(ET + "ending");
            }
            go(p, level(p.server, ET), hall(3, 0, 0), hall(-2, 0, 1));
        });
        sleep(4500);
    }

    private static void ending(String how, int pick, int... at) {
        part(how, () -> {
            tell(p -> {
                p.setGameMode(GameType.SURVIVAL);
                go(p, level(p.server, ET), hall(2, 1, 0), hall(-2, 0, 1));
            });
            sleep(1200);
            tell(p -> use(p, BlockPos.containing(hall(-2, 0, 0))));
            sleep(1500);
            if (pick >= 0) {
                if (pick == 0) snap("vote");
                String screen = client(() -> mc().screen == null ? "none" : mc().screen.getClass().getSimpleName());
                log("VOTE for " + how + " on " + screen + ", draft=" + fact(ET + "draft"));
                if (screen.equals("none")) return;
                harmless("while the vote is open");
                onClient(() -> {
                    try {
                        Method m = mc().screen.getClass().getDeclaredMethod("pick", int.class);
                        m.setAccessible(true);
                        m.invoke(mc().screen, pick);
                    } catch (ReflectiveOperationException e) {
                        throw new IllegalStateException(e);
                    }
                });
            }
            log("ENDING " + how + " begins=" + until(() -> fact(ET + "ending").equals(how), 8));
            int t = server().getTickCount();
            for (int k : at) {
                skipTo(t + k);
                shot(how + "_" + k, true);
            }
            harmless("while " + how + " plays");
            if (how.equals("destroy")) die("while the ending plays");
            if (how.equals("release")) {
                tell(p -> WorldSystem.warp(p, "firstmark"));
                sleep(3000);
                log("EVERYBODY LEFT while release plays, now in " + ask(p -> Worldkeepers.ns(p.level())) + ", act=" + fact("worldkeepers:act"));
            }
            rate(160);
            boolean over = until(() -> fact("worldkeepers:act").equals("5") && fact(ET + "scene").equals(Facts.UNKNOWN), 60);
            rate(20);
            sleep(10000);
            snap(how + "_credits");
            harmless("while the credits run");
            log("ENDING " + how + " over=" + over + " ticks=" + (server().getTickCount() - t) + " act=" + fact("worldkeepers:act") + " in " + ask(p -> Worldkeepers.ns(p.level())) + " screen=" + client(() -> mc().screen == null ? "none" : mc().screen.getClass().getSimpleName()));
            onClient(() -> {
                if (mc().screen != null) mc().screen.onClose();
                mc().player.turn(300, 0);
            });
            sleep(2600);
            shot(how + "_morning", true);
            Vec3 was = client(() -> mc().player.position());
            onClient(() -> mc().options.keyUp.setDown(true));
            sleep(900);
            onClient(() -> mc().options.keyUp.setDown(false));
            log("MORNING walks=" + (client(() -> mc().player.position()).distanceTo(was) > .5) + " mode=" + ask(p -> p.gameMode.getGameModeForPlayer()) + " people near=" + ask(p -> p.serverLevel().getEntitiesOfClass(WkMob.class, p.getBoundingBox().inflate(12)).stream().map(WkMob::contentId).toList()));
        });
    }

    private static void heaven() {
        settled("3");
        arrive("false_heaven");
        views();

        part("bellkeeper", () -> {
            meet(FH + "bellkeeper");
            fight(75, FH + "bellkeeper");
        });
        for (String[] b : new String[][]{{"prudence", "iron_frame", "frame_spot"}, {"hand", "hand_of_renewal", "garden_bed"}}) part(b[1], () -> {
            Vec3 at = point(FH + b[2]);
            tell(p -> {
                Facts.set(p.server, FH + "stopped", b[0]);
                arm(p, "false_heaven");
                stand(p, level(p.server, FH), at, 16);
            });
            sleep(3500);
            meet(FH + b[1]);
            fight(75, FH + b[1]);
        });
        outcomes();
        minis("false_heaven");
        sweep("false_heaven");
    }

    /** Only the pictures of Everwell. */
    private static void looks() {
        settled("3");
        arrive("false_heaven");
        views();
        outcomes();
    }

    private static void outcomes() {
        for (String how : List.of("keep", "free", "share")) part(how, () -> {
            tell(p -> {
                Facts.set(p.server, FH + "resolution", how);
                p.setGameMode(GameType.SURVIVAL);
                WorldSystem.warp(p, "false_heaven");
            });
            sleep(6500);
            shot("arrival_" + how, false);
        });
    }

    private static void views() {
        BlockPos c = ask(p -> WorldSystem.site(p.server, FH + "everwell").center());
        Vec3 city = Vec3.atBottomCenterOf(c), palm = point(FH + "the_palm");
        view(FH, city.add(105, 40, 105), city.add(0, 6, 0));
        sleep(9000);
        shot("everwell", false);
        view(FH, city.add(66, -34, 0), city.add(20, -22, 36));
        sleep(4000);
        shot("a_hand_holds_the_city", false);
        view(FH, city.add(62, -98, 0), city.add(0, -34, 0));
        sleep(3000);
        shot("the_hands", false);
        view(FH, palm.add(0, 2, 0), city.add(0, -26, 0));
        sleep(3000);
        shot("in_the_palm", false);
        view(FH, city.add(-20, -96, 20), city.add(24, -20, -24));
        sleep(3000);
        shot("under_the_hands", false);
    }
}
