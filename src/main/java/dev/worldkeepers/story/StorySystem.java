package dev.worldkeepers.story;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.mob.WkNpc;
import dev.worldkeepers.skills.SkillSystem;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;

import java.lang.reflect.Method;
import java.util.*;

import static dev.worldkeepers.core.Content.*;

/** Quests, talk, shops, votes and collectibles. See docs/CONTENT.md, "People and talk" and "Quests". */
public final class StorySystem {
    private static final Map<UUID, String> JOURNAL = new HashMap<>(), MARKS = new HashMap<>();
    private static boolean dirty, broken;

    private StorySystem() {}

    public static void init() {
        StoryNet.init();
        Papers.init();
        index();
        Spots.init();
        Facts.questState = Quests::state;
        MobSystem.onTalk = StorySystem::talk;
        UseEntityCallback.EVENT.register(StorySystem::past);
        verbs();
        Rescue.init();
        Hooks.onSignal(Quests::signal);
        Facts.onChange((server, key, old, now) -> {
            Quests.forgetGone();
            if (key.endsWith(":resolution")) resolved(server);
            if (key.equals("empty_throne:ending")) Rescue.shelf(server);
            Quests.check(server, null);
        });
        WorldSystem.onMark("point", pointAlso(WorldSystem.MARKS.get("point")));
        ServerLivingEntityEvents.AFTER_DEATH.register((dead, source) -> {
            Quests.died();
            if (dead instanceof WkMob || !(source.getEntity() instanceof ServerPlayer p)) return;
            String id = "kill:" + BuiltInRegistries.ENTITY_TYPE.getKey(dead.getType());
            if (Quests.wanted(id)) Hooks.signal(p, id);
        });
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            String id = "use:" + BuiltInRegistries.BLOCK.getKey(level.getBlockState(hit.getBlockPos()).getBlock());
            if (player instanceof ServerPlayer p && id.startsWith("use:minecraft:") && Quests.wanted(id)) Hooks.signal(p, id);
            return InteractionResult.PASS;
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            forget(handler.player.getUUID());
            Quests.login(handler.player);
            Votes.join(handler.player);
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            forget(handler.player.getUUID());
            // The bag is written now. The story must not be older, or a crash pays the last steps twice.
            Sched.in(1, () -> server.overworld().getDataStorage().save());
        });
        // The client forgets them at a gate, so they have to be sent again.
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((p, from, to) -> {
            MARKS.remove(p.getUUID());
            Spots.forget(p.getUUID());
        });
        // A talk or a counter from before a death is over.
        net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents.AFTER_RESPAWN.register((old, now, alive) -> Talks.forget(now.getUUID()));
        ServerLifecycleEvents.SERVER_STARTED.register(StorySystem::resolved);
        ServerLifecycleEvents.SERVER_STARTED.register(Rescue::shelf);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            JOURNAL.clear();
            MARKS.clear();
            Talks.clear();
            Votes.clear();
            Spots.clear();
            Rescue.clear();
            Papers.clear();
            Quests.forgetGone();
        });
        ServerTickEvents.END_SERVER_TICK.register(StorySystem::tick);
    }

    /** Call after content changed. */
    public static void index() {
        Quests.index();
        Spots.index();
        Rescue.index();
        Shares.index();
        Papers.index();
    }

    private static void verbs() {
        Hooks.doer("start", Quests::start);
        Hooks.doer("give", (p, arg) -> give(p, stack(arg)));
        Hooks.doer("take", (p, arg) -> take(p, id(arg), amount(arg)));
        Hooks.doer("xp", (p, arg) -> SkillSystem.addXp(p, Integer.parseInt(arg.trim())));
        Hooks.doer("shop", (p, arg) -> Talks.shop(p));
        Hooks.doer("vote", (p, arg) -> Votes.open(p, arg, List.copyOf(p.server.getPlayerList().getPlayers())));
        Hooks.doer("warp", WorldSystem::warp);
        Hooks.doer("sound", (p, arg) -> Fx.sound(p.level(), p.position(), event(arg), 1, 1));
        Hooks.doer("popup", (p, arg) -> word(p, arg, 0xF2C14E));
        Hooks.doer("say", (p, arg) -> {
            JsonObject o = new JsonObject();
            o.addProperty("name", Quests.speaker);
            o.addProperty("text", arg);
            StoryNet.send(p, "say", o);
        });
        Hooks.doer("effect", (p, arg) -> {
            String[] a = arg.split(":");
            int end = a.length;
            String name = String.join(":", Arrays.copyOf(a, end - 2));
            BuiltInRegistries.MOB_EFFECT.getHolder(ResourceLocation.parse(name)).ifPresentOrElse(
                    e -> p.addEffect(new MobEffectInstance(e, Integer.parseInt(a[end - 2]) * 20, Integer.parseInt(a[end - 1]))),
                    () -> Worldkeepers.LOG.error("There is no effect {}", arg));
        });
        Hooks.doer("resident", (p, npc) -> {
            Facts.set(p.server, resident(npc), "yes");
            MobSystem.place(p.server, npc, resident(npc));
        });
    }

    /** The fact and the point in the workshop have the same name. */
    static String resident(String npc) {
        return "workshop:resident_" + npc.substring(npc.indexOf(':') + 1);
    }

    /** People whose place in the workshop was not built yet when they moved. */
    private static WorldSystem.MarkHandler pointAlso(WorldSystem.MarkHandler before) {
        return (level, arg, pos, site) -> {
            before.place(level, arg, pos, site);
            if (!arg.startsWith("workshop:resident_") || !Facts.get(level.getServer(), arg).equals("yes")) return;
            for (String npc : all("npcs").keySet()) if (resident(npc).equals(arg)) MobSystem.place(level.getServer(), npc, arg);
        };
    }

    /** Whoever stands in front of a person does not keep the others from talking to them. */
    private static InteractionResult past(Player p, Level level, InteractionHand hand, Entity e, EntityHitResult hit) {
        if (!(e instanceof Player) || hand != InteractionHand.MAIN_HAND || p.isSpectator() || p.isSecondaryUseActive()) return InteractionResult.PASS;
        Vec3 eye = p.getEyePosition(), to = eye.add(p.getViewVector(1).scale(p.entityInteractionRange()));
        EntityHitResult who = ProjectileUtil.getEntityHitResult(level, p, eye, to, new AABB(eye, to).inflate(1), x -> x instanceof WkNpc);
        if (who == null || level.clip(new ClipContext(eye, who.getLocation(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getType() != HitResult.Type.MISS) return InteractionResult.PASS;
        InteractionResult r = UseEntityCallback.EVENT.invoker().interact(p, level, hand, who.getEntity(), who);
        return r != InteractionResult.PASS ? r : p.interactOn(who.getEntity(), hand);
    }

    /** Right click on a person. */
    public static void talk(ServerPlayer player, WkNpc npc) {
        Talks.open(player, npc.contentId(), npc.getId());
    }

    /** Keeps worldkeepers:resolved_act1, resolved_act2 and resolved_total in step with the worlds. */
    private static void resolved(MinecraftServer server) {
        int one = 0, two = 0, total = 0;
        for (String ns : namespaces()) {
            if (Facts.get(server, ns + ":resolution").equals(Facts.UNKNOWN)) continue;
            total++;
            int act = integer(world(ns), "act", 0);
            if (act == 1) one++;
            if (act == 2) two++;
        }
        Facts.set(server, "worldkeepers:resolved_act1", String.valueOf(one));
        Facts.set(server, "worldkeepers:resolved_act2", String.valueOf(two));
        Facts.set(server, "worldkeepers:resolved_total", String.valueOf(total));
    }

    private static void tick(MinecraftServer server) {
        int t = server.getTickCount();
        List<ServerPlayer> online = List.copyOf(server.getPlayerList().getPlayers());
        if (t % 20 == 0) {
            Quests.second(server);
            Votes.second(server);
        }
        boolean now = dirty;
        dirty = false;
        for (ServerPlayer p : online) {
            if (t % 4 == 0) Spots.touch(p);
            boolean second = (t + p.getId()) % 20 == 0;
            if (second) {
                Spots.second(p);
                Rescue.second(p);
                Shares.second(p);
            }
            if (now || second) sync(p);
        }
    }

    static void dirty() {
        dirty = true;
    }

    private static void sync(ServerPlayer p) {
        JsonObject o = new JsonObject();
        o.add("quests", Quests.journal(p));
        String tracked = Keeper.of(p).tag().getString("tracked");
        // A raid or a fair is over: back to the story.
        if (!tracked.isEmpty() && objects(o, "quests").stream().noneMatch(q -> str(q, "id", "").equals(tracked))) {
            Keeper.of(p).tag().remove("tracked");
            String back = Rescue.open(p, Save.of(p.server));
            if (back != null) Quests.track(p, back);
        }
        o.addProperty("tracked", Keeper.of(p).tag().getString("tracked"));
        o.add("collects", Spots.journal(p));
        JsonArray met = new JsonArray(), bosses = new JsonArray();
        Keeper.of(p).sub("met").getAllKeys().stream().sorted().forEach(met::add);
        Save.of(p.server).seen.keySet().stream().filter(k -> k.startsWith("boss:")).sorted().forEach(k -> bosses.add(k.substring(5)));
        o.add("met", met);
        o.add("bosses", bosses);
        String journal = o.toString();
        if (!journal.equals(JOURNAL.put(p.getUUID(), journal))) StoryNet.send(p, "journal", journal);
        JsonObject marks = new JsonObject();
        for (WkNpc npc : p.serverLevel().getEntitiesOfClass(WkNpc.class, p.getBoundingBox().inflate(32))) {
            String mark = Quests.mark(p, npc.contentId());
            if (!mark.isEmpty()) marks.addProperty(npc.contentId(), mark);
        }
        if (!marks.toString().equals(MARKS.put(p.getUUID(), marks.toString()))) StoryNet.send(p, "marks", marks);
    }

    private static void forget(UUID player) {
        JOURNAL.remove(player);
        MARKS.remove(player);
        Talks.forget(player);
        Spots.forget(player);
        Quests.forget(player);
    }

    static boolean near(ServerPlayer p, String npc) {
        return p.serverLevel().getEntitiesOfClass(WkNpc.class, p.getBoundingBox().inflate(24)).stream().anyMatch(n -> npc.equals(n.contentId()));
    }

    /** kind: start step done late collect vote. items: "ns:x*8" and actions, shown as the reward. */
    public static void toast(ServerPlayer p, String kind, String title, String text, List<String> items) {
        JsonObject o = new JsonObject();
        o.addProperty("kind", kind);
        o.addProperty("title", title);
        o.addProperty("text", text);
        JsonArray a = new JsonArray();
        items.forEach(a::add);
        o.add("items", a);
        StoryNet.send(p, "toast", o);
    }

    /** A comic word in front of the player. */
    static void word(ServerPlayer p, String text, int rgb) {
        Fx.popup(p.serverLevel(), p.getEyePosition().add(p.getLookAngle().scale(3)).add(0, .6, 0), text, rgb, 1.1f);
    }

    static void sound(ServerPlayer p, String name, float pitch) {
        p.playNotifySound(Sounds.get(name), SoundSource.PLAYERS, 1, pitch);
    }

    private static SoundEvent event(String name) {
        return name.contains(":") ? BuiltInRegistries.SOUND_EVENT.getOptional(ResourceLocation.parse(name)).orElseGet(() -> Sounds.get(name)) : Sounds.get(name);
    }

    /** "ns:x" of "ns:x*4". */
    static String id(String spec) {
        int star = spec.indexOf('*');
        return (star < 0 ? spec : spec.substring(0, star)).trim();
    }

    static int amount(String spec) {
        int star = spec.indexOf('*');
        return star < 0 ? 1 : Math.max(1, Integer.parseInt(spec.substring(star + 1).trim()));
    }

    static boolean known(String item) {
        return BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(item));
    }

    public static ItemStack stack(String spec) {
        if (!known(id(spec))) {
            Worldkeepers.LOG.error("There is no item {}", spec);
            return ItemStack.EMPTY;
        }
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id(spec))), amount(spec));
    }

    /** Traveler's Backpack is no part of what we compile against. Null without it. */
    private static final Method WORN = worn();

    private static Method worn() {
        if (!FabricLoader.getInstance().isModLoaded("travelersbackpack")) return null;
        try {
            return Arrays.stream(Class.forName("com.tiviacz.travelersbackpack.component.ComponentUtils").getMethods()).filter(m -> m.getName().equals("getBackpackWrapper") && m.getParameterCount() == 1).findFirst().orElse(null);
        } catch (ReflectiveOperationException | LinkageError e) {
            Worldkeepers.LOG.error("Traveler's Backpack has changed, quests do not see what is in it", e);
            return null;
        }
    }

    /** The storage of the backpack this player wears, or null. Writing a slot saves it. */
    private static Container backpack(ServerPlayer p) {
        if (WORN == null) return null;
        try {
            Object bag = WORN.invoke(null, p);
            return bag != null && bag.getClass().getMethod("getStorage").invoke(bag) instanceof Container c ? c : null;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            if (!broken) Worldkeepers.LOG.error("The backpack cannot be read", e);
            broken = true;
            return null;
        }
    }

    /** What this player has of an item: in the bag, on the Papers page and in the backpack they wear. */
    public static int count(ServerPlayer p, String item) {
        if (!known(item)) return 0;
        var type = BuiltInRegistries.ITEM.get(ResourceLocation.parse(item));
        Container worn = backpack(p);
        return p.getInventory().countItem(type) + Papers.count(p, item) + (worn == null ? 0 : worn.countItem(type));
    }

    /** Takes n of an item from wherever {@link #count} sees it. */
    public static void take(ServerPlayer p, String item, int n) {
        if (!known(item) || n <= 0) return;
        var type = BuiltInRegistries.ITEM.get(ResourceLocation.parse(item));
        int left = n - p.getInventory().clearOrCountMatchingItems(s -> s.is(type), n, p.inventoryMenu.getCraftSlots());
        left -= Papers.take(p, item, left);
        Container worn = left > 0 ? backpack(p) : null;
        for (int i = 0; worn != null && left > 0 && i < worn.getContainerSize(); i++) {
            ItemStack rest = worn.getItem(i).copy();
            if (!rest.is(type)) continue;
            int part = Math.min(left, rest.getCount());
            rest.shrink(part);
            worn.setItem(i, rest);
            left -= part;
        }
        Rescue.parted(p, item);
        p.containerMenu.broadcastChanges();
    }

    /** Into the bag, papers into the journal. What does not fit lies at the player's feet for as long as it takes. */
    public static void give(ServerPlayer p, ItemStack all) {
        if (p.isDeadOrDying()) {
            Rescue.later(p, all);
            return;
        }
        Rescue.held(p, all);
        if (Papers.keep(p, all)) return;
        while (!all.isEmpty()) {
            ItemStack part = all.split(Math.min(all.getCount(), all.getMaxStackSize()));
            if (p.getInventory().add(part) && part.isEmpty()) continue;
            if (dev.worldkeepers.worlds.NightShift.keep(p, part)) continue;
            ItemEntity drop = p.drop(part, false);
            if (drop == null) continue;
            drop.setNoPickUpDelay();
            drop.setTarget(p.getUUID());
            drop.setUnlimitedLifetime();
        }
        p.containerMenu.broadcastChanges();
    }
}
