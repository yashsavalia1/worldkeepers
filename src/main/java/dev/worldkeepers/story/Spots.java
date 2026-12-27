package dev.worldkeepers.story;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.world.WorldSystem;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** Things that lie about, and signs. No entities: every player sees and takes their own, and nothing can be lost. */
public final class Spots {
    private static final int SEE = 48, BACK_AFTER = 20 * 600;
    private static final Map<UUID, List<Save.Spot>> NEAR = new HashMap<>();
    private static final Map<UUID, String> SENT = new HashMap<>();
    /** When a player may see a taken item again. */
    private static final Map<String, Integer> BACK = new HashMap<>();

    private Spots() {}

    static void init() {
        dev.worldkeepers.world.Doubles.init();
        for (String kind : List.of("item", "sign")) WorldSystem.onMark(kind, (level, arg, pos, site) -> add(level, kind, arg, pos));
    }

    public static void add(ServerLevel level, String kind, String arg, BlockPos pos) {
        Save save = Save.of(level.getServer());
        Save.Spot spot = new Save.Spot(kind, arg, Worldkeepers.ns(level), pos.immutable());
        if (save.spots.contains(spot)) return;
        save.spots.add(spot);
        save.setDirty();
    }

    private static boolean visible(ServerPlayer p, Save.Spot s) {
        if (s.kind().equals("sign")) return !s.arg().startsWith("The pipes have two empty spots.");
        String item = StorySystem.id(s.arg());
        // What only a taken out quest asked for does not lie about any more.
        return StorySystem.known(item) && BACK.getOrDefault(p.getUUID() + s.key(), 0) <= p.server.getTickCount() && StorySystem.count(p, item) < 1;
    }

    /** Once a second for each player. */
    static void second(ServerPlayer p) {
        String ns = Worldkeepers.ns(p.level());
        List<Save.Spot> near = new ArrayList<>();
        JsonArray out = new JsonArray();
        if (!p.isSpectator()) for (Save.Spot s : Save.of(p.server).spots) {
            if (s.kind().equals("find") || !s.ns().equals(ns) || s.pos().distSqr(p.blockPosition()) > SEE * SEE || !visible(p, s)) continue;
            near.add(s);
            JsonObject o = new JsonObject();
            o.addProperty("kind", s.kind());
            o.addProperty("arg", s.arg());
            o.addProperty("x", s.pos().getX());
            o.addProperty("y", s.pos().getY());
            o.addProperty("z", s.pos().getZ());
            out.add(o);
        }
        NEAR.put(p.getUUID(), near);
        String json = out.toString();
        if (!json.equals(SENT.put(p.getUUID(), json))) StoryNet.send(p, "spots", json);
    }

    /** Often, so that walking over something takes it. */
    static void touch(ServerPlayer p) {
        for (Save.Spot s : NEAR.getOrDefault(p.getUUID(), List.of())) {
            if (s.kind().equals("sign") || p.isSpectator() || !p.isAlive() || p.getBoundingBox().inflate(.9).distanceToSqr(Vec3.atCenterOf(s.pos())) > .25) continue;
            if (!visible(p, s) || !Worldkeepers.ns(p.level()).equals(s.ns())) continue;
            BACK.put(p.getUUID() + s.key(), p.server.getTickCount() + BACK_AFTER);
            StorySystem.give(p, StorySystem.stack(s.arg()));
            StorySystem.sound(p, "sfx.pickup", 1);
            second(p);
            return;
        }
    }

    static void forget(UUID player) {
        NEAR.remove(player);
        SENT.remove(player);
    }

    static void clear() {
        NEAR.clear();
        SENT.clear();
        BACK.clear();
    }
}
