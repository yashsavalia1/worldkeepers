package dev.worldkeepers.story;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.boss.Bosses;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkNpc;
import dev.worldkeepers.skills.SkillSystem;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import dev.worldkeepers.economy.Marks;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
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

/** Quests, talk and what lies about. See tools/bridge_quests.py. */
public final class StorySystem {
    private static final Map<UUID, String> JOURNAL = new HashMap<>(), MARKS = new HashMap<>();
    private static boolean dirty, broken;

    private StorySystem() {}

    public static void init() {
        StoryNet.init();
        index();
        Spots.init();
        Counts.init();
        Facts.questState = Quests::state;
        MobSystem.onTalk = StorySystem::talk;
        UseEntityCallback.EVENT.register(StorySystem::past);
        verbs();
        Rescue.init();
        Hooks.onSignal(Quests::signal);
        Hooks.onSignal((p, id, n) -> {
            // The final boss of a world is beaten: events and rides of that world open. "other" is the one value they all know.
            String[] w = id.startsWith("won:") ? id.substring(4).split("/") : new String[0];
            if (w.length == 2 && objects(Design.world(w[0]), "places").stream().anyMatch(x -> str(x, "id", "").equals(w[1]) && str(x, "kind", "").equals("boss"))) {
                Facts.set(p.server, w[0] + ":resolution", "other");
                resolved(p.server);
            }
        });
        Bosses.WON.add((server, who, place, at) -> Quests.fought(server, who, place));
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            forget(handler.player.getUUID());
            Save.of(server).own(handler.player).name = handler.player.getGameProfile().getName();
            Save.of(server).setDirty();
            var maps = Keeper.of(handler.player).sub("ui_maps");
            for (String ns : maps.getAllKeys()) if (maps.getBoolean(ns)) Quests.raise(handler.player, "mapped:" + ns, 1);
            for (String key : Quests.WANTED) if (key.startsWith("made:") && Keeper.of(handler.player).sub("seen").getBoolean(key)) Quests.raise(handler.player, key, 1);
            Quests.late(handler.player);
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
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            JOURNAL.clear();
            MARKS.clear();
            Talks.clear();
            Spots.clear();
            Rescue.clear();
        });
        ServerTickEvents.END_SERVER_TICK.register(StorySystem::tick);
    }

    /** Call after content changed. */
    public static void index() {
        Quests.index();
        Rescue.index();
    }

    private static void verbs() {
        Hooks.doer("start", Quests::start);
        Hooks.doer("give", (p, arg) -> give(p, stack(arg)));
        Hooks.doer("take", (p, arg) -> take(p, id(arg), amount(arg)));
        Hooks.doer("xp", (p, arg) -> SkillSystem.addXp(p, Integer.parseInt(arg.trim())));
        Hooks.doer("shop", (p, arg) -> Talks.shop(p));
        Hooks.doer("ever", Talks::ever);
        Hooks.doer("bees", (p, arg) -> bees(p));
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
    }

    private static void bees(ServerPlayer p) {
        ItemStack hive = new ItemStack(Items.BEEHIVE);
        hive.set(DataComponents.BEES, List.of(BeehiveBlockEntity.Occupant.create(0), BeehiveBlockEntity.Occupant.create(0)));
        give(p, hive);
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
        }
        boolean now = dirty;
        dirty = false;
        for (ServerPlayer p : online) {
            if (t % 4 == 0) Spots.touch(p);
            boolean second = (t + p.getId()) % 20 == 0;
            if (second) {
                Spots.second(p);
                Rescue.second(p);
                Counts.second(p);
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
        // A raid or a fair is over: back to the quests.
        if (!tracked.isEmpty() && !tracked.equals(Quests.NONE) && objects(o, "quests").stream().noneMatch(q -> str(q, "id", "").equals(tracked))) {
            Keeper.of(p).tag().remove("tracked");
            Quests.follow(p);
        }
        o.addProperty("tracked", Keeper.of(p).tag().getString("tracked"));
        JsonArray met = new JsonArray(), bosses = new JsonArray();
        Keeper.of(p).sub("met").getAllKeys().stream().sorted().forEach(met::add);
        Save.of(p.server).all.keySet().stream().filter(k -> k.startsWith("boss:")).sorted().forEach(k -> bosses.add(k.substring(5)));
        o.add("friends", Quests.friends(p));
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
    }

    /** kind: start done late friend offer, and tips. items: "ns:x*8" and actions, shown as the reward. */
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

    /** A save from an older version may hold text that is no id at all. */
    static boolean known(String item) {
        ResourceLocation id = ResourceLocation.tryParse(item);
        return id != null && BuiltInRegistries.ITEM.containsKey(id);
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

    /** Everything in the bag, in the hand of the mouse and in the backpack this player wears. */
    static List<ItemStack> bag(ServerPlayer p) {
        List<ItemStack> out = new ArrayList<>();
        for (Container c : Arrays.asList(p.getInventory(), backpack(p))) for (int i = 0; c != null && i < c.getContainerSize(); i++) if (!c.getItem(i).isEmpty()) out.add(c.getItem(i));
        if (!p.containerMenu.getCarried().isEmpty()) out.add(p.containerMenu.getCarried());
        return out;
    }

    /** What this player has of an item: in the bag and in the backpack they wear. Marks also in the Purse. */
    public static int count(ServerPlayer p, String item) {
        if (item.equals(Marks.COPPER)) return (int) Math.min(Integer.MAX_VALUE, Marks.has(p));
        if (!known(item)) return 0;
        var type = BuiltInRegistries.ITEM.get(ResourceLocation.parse(item));
        Container worn = backpack(p);
        return p.getInventory().countItem(type) + (worn == null ? 0 : worn.countItem(type));
    }

    /** Takes n of an item from wherever {@link #count} sees it. */
    public static void take(ServerPlayer p, String item, int n) {
        if (item.equals(Marks.COPPER)) {
            Marks.pay(p, n);
            return;
        }
        if (!known(item) || n <= 0) return;
        var type = BuiltInRegistries.ITEM.get(ResourceLocation.parse(item));
        int left = n - p.getInventory().clearOrCountMatchingItems(s -> s.is(type), n, p.inventoryMenu.getCraftSlots());
        Container worn = left > 0 ? backpack(p) : null;
        for (int i = 0; worn != null && left > 0 && i < worn.getContainerSize(); i++) {
            ItemStack rest = worn.getItem(i).copy();
            if (!rest.is(type)) continue;
            int part = Math.min(left, rest.getCount());
            rest.shrink(part);
            worn.setItem(i, rest);
            left -= part;
        }
        p.containerMenu.broadcastChanges();
    }

    /** Into the bag. What does not fit lies at the player's feet for as long as it takes. */
    public static void give(ServerPlayer p, ItemStack all) {
        if (p.isDeadOrDying()) {
            Rescue.later(p, all);
            return;
        }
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
