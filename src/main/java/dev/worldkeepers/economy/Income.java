package dev.worldkeepers.economy;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Design;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Keeper;
import net.minecraft.nbt.CompoundTag;

/** What things pay, in copper, as in design/coins.py. Use with {@link Marks#give}. */
public final class Income {
    /** Enemies one meets on the way through a world, about, and how many of them carry marks. */
    private static final double ON_THE_WAY = 60, CARRY = .1;

    private Income() {}

    /** kind: main1 to main12 (main quest number), side, chest, found (a searched wreck or heap), mini, mini_again, boss, boss_again, enemy (one that carries marks). */
    public static long of(String ns, String kind) {
        JsonObject c = Design.section("coins");
        if (kind.startsWith("main")) {
            JsonArray main = Content.list(c, "main");
            return units(ns, main.get(Math.clamp(Integer.parseInt(kind.substring(4)), 1, main.size()) - 1).getAsDouble());
        }
        return units(ns, kind.equals("enemy") ? Content.num(c, "enemies", 0) / ON_THE_WAY / CARRY : Content.num(c, kind, 0));
    }

    static void init() {
        // Every player who fought hears it, each time.
        Hooks.onSignal((p, id, count) -> {
            if (!id.startsWith("won:") || id.indexOf('/') < 0) return;
            String place = id.substring(4), ns = place.substring(0, place.indexOf('/')), here = place.substring(ns.length() + 1);
            CompoundTag won = Keeper.of(p).sub("money").getCompound("won");
            boolean boss = Content.objects(Design.world(ns), "places").stream().anyMatch(x -> Content.str(x, "id", "").equals(here) && Content.str(x, "kind", "").equals("boss"));
            Marks.give(p, of(ns, (boss ? "boss" : "mini") + (won.getBoolean(place) ? "_again" : "")));
            won.putBoolean(place, true);
            Keeper.of(p).sub("money").put("won", won);
        });
    }

    /** quest: its id in the plan, without the world. */
    public static long quest(String ns, String quest) {
        int main = 0;
        for (JsonObject q : Content.objects(Design.world(ns), "quests")) {
            boolean is = Content.str(q, "kind", "").equals("main"), it = Content.str(q, "id", "").equals(quest);
            if (is) main++;
            if (it) return of(ns, is ? "main" + main : "side");
        }
        return 0;
    }

    /** The same round amounts as copper() in design/coins.py. */
    public static long units(String ns, double units) {
        double b = units * Content.num(Content.obj(Design.section("coins"), "unit"), String.valueOf(Design.layer(ns)), 0);
        if (b <= 0) return 0;
        int step = b < 20 ? 1 : b < 100 ? 5 : b < 250 ? 10 : b < 1000 ? 20 : b < 5000 ? 50 : 100;
        return Math.max(1, (long) Math.rint(b / step) * step);
    }

    static boolean carries(double random) {
        return random < CARRY;
    }
}
