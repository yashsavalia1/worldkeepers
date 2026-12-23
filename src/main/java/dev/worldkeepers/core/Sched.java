package dev.worldkeepers.core;

import dev.worldkeepers.Worldkeepers;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

/** Delayed server-thread tasks, and when to save. Tasks are not saved: anything still pending is dropped when the server stops. */
public final class Sched {
    private record Task(long due, Runnable run) {}

    private static final List<Task> TASKS = new ArrayList<>();
    private static long now;
    private static long saved, save;

    private Sched() {}

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            tick();
            if (now < save) return;
            saved = now;
            save = now + 1200;
            if (server.getPlayerCount() > 0) server.saveEverything(true, false, false);
        });
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            saved = now;
            save = now + 1200;
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> TASKS.clear());
    }

    /**
     * Something happened that a crash must not take back. The game writes chunks every few seconds, but players and the
     * story only every five minutes: a chest would stay empty and what was in it would be gone.
     */
    public static void save() {
        save = Math.min(save, Math.max(now + 20, saved + 400));
    }

    public static void in(int ticks, Runnable run) {
        TASKS.add(new Task(now + Math.max(1, ticks), run));
    }

    /** Runs {@code run.accept(0..times-1)}, the first next tick, then every {@code every} ticks. */
    public static void repeat(int times, int every, IntConsumer run) {
        for (int i = 0; i < times; i++) {
            int n = i;
            in(1 + n * every, () -> run.accept(n));
        }
    }

    private static void tick() {
        now++;
        List<Task> due = new ArrayList<>();
        TASKS.removeIf(t -> t.due <= now && due.add(t));
        for (Task t : due) {
            try {
                t.run.run();
            } catch (RuntimeException e) {
                // One broken scene must not take the whole world down.
                Worldkeepers.LOG.error("A delayed task failed", e);
            }
        }
    }
}
