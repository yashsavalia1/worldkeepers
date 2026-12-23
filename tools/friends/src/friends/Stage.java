package friends;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;

import java.io.*;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

/** Reads "number verb arguments..." (tab separated) from standard input, answers "FRIENDS number json" on standard output. "s:" verbs run on the server thread, "c:" verbs on the client's. */
public final class Stage implements ModInitializer {
    record Order(String id, String[] words) {}

    /** The game wraps System.out into its own log. */
    static final PrintStream OUT = new PrintStream(new FileOutputStream(FileDescriptor.out), true);
    static final Gson GSON = new GsonBuilder().serializeSpecialFloatingPointValues().disableHtmlEscaping().create();
    static final Queue<Order> SERVER = new ConcurrentLinkedQueue<>(), CLIENT = new ConcurrentLinkedQueue<>();
    static MinecraftServer server;
    static boolean paced;
    static volatile long began;
    static long next, gc;
    static final List<Long> TICKS = new ArrayList<>();
    /** What the server did while a tick took longer than 150 ms: our own steps, or the game's if there are none, and for how many ms. */
    static final Map<String, Integer> STALLS = new ConcurrentHashMap<>();
    /** The longest time in which not even the watcher ran: the computer was busy with others, or memory was being cleared. */
    static final Map<String, Long> FROZEN = new ConcurrentHashMap<>();
    private static int hold;
    private static Order held;

    @Override
    public void onInitialize() {
        Thread t = new Thread(() -> {
            try (BufferedReader in = new BufferedReader(new InputStreamReader(System.in))) {
                for (String l; (l = in.readLine()) != null; ) {
                    String[] w = l.split("\t", -1);
                    (w[1].startsWith("c:") ? CLIENT : SERVER).add(new Order(w[0], Arrays.copyOfRange(w, 1, w.length)));
                }
            } catch (Exception e) {
                e.printStackTrace(System.out);
            }
            // The driver is gone. Nobody would ever stop us.
            Runtime.getRuntime().halt(3);
        }, "orders");
        t.setDaemon(true);
        t.start();
        Thread watch = new Thread(() -> {
            while (true) try {
                long slept = System.nanoTime();
                Thread.sleep(20);
                long late = System.nanoTime() - slept - 20_000_000L;
                if (late > 80_000_000L) FROZEN.merge("all", late, Math::max);
                MinecraftServer s = server;
                long b = began;
                if (s == null || b == 0 || System.nanoTime() - b < 150_000_000L) continue;
                List<String> all = Arrays.stream(s.getRunningThread().getStackTrace()).map(f -> f.getClassName().replaceFirst(".*\\.", "") + "." + f.getMethodName() + ":" + f.getLineNumber() + (f.getClassName().startsWith("dev.worldkeepers") ? "" : " ")).toList();
                List<String> ours = all.stream().filter(f -> !f.endsWith(" ")).limit(4).toList();
                STALLS.merge(String.join(" < ", ours.isEmpty() ? all.stream().filter(f -> !f.matches("(Unsafe|LockSupport|Object|Thread|BlockableEventLoop)\\..*")).limit(5).toList() : ours), 20, Integer::sum);
            } catch (InterruptedException e) {
                return;
            }
        }, "watch");
        watch.setDaemon(true);
        watch.start();
        ServerLifecycleEvents.SERVER_STARTED.register(s -> {
            server = s;
            if (FabricLoader.getInstance().getEnvironmentType() == EnvType.SERVER) {
                s.setFlightAllowed(true);   // scripted players hang in the air
                // The game-test server has 0, which keeps only the chunk under a player awake.
                s.getPlayerList().setViewDistance(5);
                s.getPlayerList().setSimulationDistance(5);
            }
            OUT.println("FRIENDS server " + GSON.toJson(FabricLoader.getInstance().getEnvironmentType() == EnvType.SERVER ? "dedicated" : "integrated"));
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
            server = null;
            Bot.ALL.clear();
            OUT.println("FRIENDS stopped 0");
        });
        ResourceLocation early = ResourceLocation.parse("friends:early");
        ServerPlayConnectionEvents.JOIN.addPhaseOrdering(early, Event.DEFAULT_PHASE);
        ServerPlayConnectionEvents.JOIN.register(early, (handler, sender, s) -> Bot.listen(handler.player));
        ServerTickEvents.START_SERVER_TICK.register(s -> began = System.nanoTime());
        ServerTickEvents.END_SERVER_TICK.register(s -> {
            TICKS.add(System.nanoTime() - began);
            began = 0;
            Bot.tick();
            if (hold > 0 && --hold == 0) say(held.id, "ok");
            for (Order o; hold == 0 && (o = SERVER.poll()) != null; ) {
                if (o.words[0].equals("s:ticks")) {
                    held = o;
                    hold = Math.max(1, Integer.parseInt(o.words[1]));
                } else run(Verbs.class, o);
            }
            if (!paced) return;
            long now = System.nanoTime();
            next = Math.max(next + 50_000_000L, now - 100_000_000L);
            try {
                if (next > now) Thread.sleep((next - now) / 1_000_000L);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
    }

    static void say(String id, Object what) {
        OUT.println("FRIENDS " + id + " " + GSON.toJson(what));
    }

    static void run(Class<?> verbs, Order o) {
        String name = o.words[0].substring(2);
        String[] args = Arrays.copyOfRange(o.words, 1, o.words.length);
        try {
            Method m = verbs.getDeclaredMethod(name, String[].class);
            m.setAccessible(true);
            say(o.id, m.invoke(null, (Object) args));
        } catch (InvocationTargetException e) {
            e.getCause().printStackTrace(System.out);
            say(o.id, Map.of("error", String.valueOf(e.getCause())));
        } catch (ReflectiveOperationException e) {
            say(o.id, Map.of("error", String.valueOf(e)));
        }
    }
}
