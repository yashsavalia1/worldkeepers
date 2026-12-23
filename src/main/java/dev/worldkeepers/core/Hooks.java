package dev.worldkeepers.core;

import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.mob.WkNpc;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.*;

/** Where the systems and the worlds plug into each other. All server side. */
public final class Hooks {
    private Hooks() {}

    public interface Use {
        /** pos is null when an item was used in the air. True means handled. */
        boolean use(ServerPlayer player, ServerLevel level, BlockPos pos, ItemStack stack);
    }

    public interface Attack {
        /** Called every tick after the wind-up, tick starting at 0, until it returns true. */
        boolean tick(WkMob mob, LivingEntity target, JsonObject attack, int tick);
    }

    /** What a piece of armour, an accessory or a set does. Override what you need. */
    public interface Effect {
        default void tick(ServerPlayer player) {}

        /** Returns the damage the player takes. */
        default float hurt(ServerPlayer player, DamageSource source, float damage) {
            return damage;
        }

        /** Returns the damage the player deals. */
        default float hit(ServerPlayer player, LivingEntity target, float damage) {
            return damage;
        }

        default void kill(ServerPlayer player, LivingEntity target) {}
    }

    /** The one mechanic of a world. */
    public interface Rule {
        /** Every tick for each player in that world. */
        default void tick(ServerPlayer player) {}

        /** Once per second for each player anywhere, for effects that travel. */
        default void second(ServerPlayer player) {}

        default void enter(ServerPlayer player) {}

        default void leave(ServerPlayer player) {}

        /** An attack or a step block asks to move the world's gauge. */
        default void gauge(ServerPlayer player, float delta) {}
    }

    public interface Doer {
        void run(ServerPlayer player, String arg);
    }

    public interface SignalListener {
        void signal(ServerPlayer player, String id, int count);
    }

    public static final Map<String, Use> USES = new HashMap<>();
    public static final Map<String, Attack> ATTACKS = new HashMap<>();
    public static final Map<String, Effect> EFFECTS = new HashMap<>();
    public static final Map<String, Rule> RULES = new HashMap<>();
    public static final Map<String, Doer> DOERS = new HashMap<>();
    /** Words behind an open quest step in the tracker, by "quest id step id", "" for none. Every change sends the journal again: about once a minute is fine. */
    public static final Map<String, java.util.function.Function<ServerPlayer, String>> STEPS = new HashMap<>();
    private static final List<SignalListener> SIGNALS = new ArrayList<>();
    private static final Map<UUID, String> WHERE = new HashMap<>();
    private static final Set<String> BROKEN = new HashSet<>();

    public static void use(String id, Use use) {
        USES.put(id, use);
    }

    public static void attack(String id, Attack attack) {
        ATTACKS.put(id, attack);
    }

    public static void effect(String id, Effect effect) {
        EFFECTS.put(id, effect);
    }

    public static void rule(String ns, Rule rule) {
        RULES.put(ns, rule);
    }

    public static void doer(String verb, Doer doer) {
        DOERS.put(verb, doer);
    }

    public static void onSignal(SignalListener listener) {
        SIGNALS.add(listener);
    }

    /** Tells quests that something happened: "buried_sun:vented", "kill:buried_sun:emberling", "craft:...". */
    public static void signal(ServerPlayer player, String id) {
        signal(player, id, 1);
    }

    public static void signal(ServerPlayer player, String id, int count) {
        List.copyOf(SIGNALS).forEach(l -> l.signal(player, id, count));
    }

    /** Runs a {@code do} list. */
    public static void run(ServerPlayer player, Collection<String> actions) {
        for (String action : actions) {
            int colon = action.indexOf(':');
            String verb = colon < 0 ? action : action.substring(0, colon);
            Doer doer = DOERS.get(verb);
            if (doer == null) Worldkeepers.LOG.error("Unknown action {}", action);
            else doer.run(player, colon < 0 ? "" : action.substring(colon + 1));
        }
    }

    /** One broken world must not take the server down. */
    private static void guard(String ns, Runnable run) {
        try {
            run.run();
        } catch (RuntimeException e) {
            if (BROKEN.add(ns + " " + e.getClass().getSimpleName())) Worldkeepers.LOG.error("The rule of {} failed", ns, e);
        }
    }

    public static void gauge(ServerPlayer player, float delta) {
        Rule rule = RULES.get(Worldkeepers.ns(player.level()));
        if (rule != null) rule.gauge(player, delta);
    }

    /** Ask before every area effect. Players may not hurt pets, people or each other. Creatures may not hurt people or their own kind. */
    public static boolean mayHurt(Entity attacker, Entity target) {
        if (!(target instanceof LivingEntity living) || !living.isAlive() || target == attacker || target instanceof WkNpc || target instanceof AbstractVillager) return false;
        if (target instanceof Player p && (p.isCreative() || p.isSpectator())) return false;
        boolean byPlayer = attacker instanceof Player || attacker instanceof OwnableEntity o && o.getOwner() instanceof Player;
        if (byPlayer) return !(target instanceof Player) && !(target instanceof OwnableEntity o && o.getOwnerUUID() != null);
        return !(attacker instanceof WkMob) || !(target instanceof WkMob) || ((WkMob) attacker).getTarget() == target;
    }

    public static void init() {
        doer("signal", Hooks::signal);
        doer("set", (p, arg) -> Facts.set(p.server, arg.substring(0, arg.indexOf('=')), arg.substring(arg.indexOf('=') + 1)));
        doer("flag", (p, arg) -> {
            Keeper.of(p).flag(arg, true);
            Keeper.of(p).sync();
        });
        // Whoever comes back enters again, just as after a restart.
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> WHERE.remove(handler.player.getUUID()));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> WHERE.clear());
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                String now = Worldkeepers.ns(p.level()), old = WHERE.put(p.getUUID(), now);
                if (!now.equals(old)) {
                    if (old != null && RULES.containsKey(old)) guard(old, () -> RULES.get(old).leave(p));
                    Fx.gauge(p, Content.integer(Content.obj(Content.world(now), "gauge"), "start", 0));
                    if (RULES.containsKey(now)) guard(now, () -> RULES.get(now).enter(p));
                }
                if (p.isSpectator()) continue;
                Rule rule = RULES.get(now);
                if (rule != null) guard(now, () -> rule.tick(p));
                if (p.tickCount % 20 == 0) RULES.forEach((ns, r) -> guard(ns, () -> r.second(p)));
            }
        });
    }
}
