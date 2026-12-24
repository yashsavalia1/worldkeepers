package dev.worldkeepers.economy.gacha;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.combat.Extras;
import dev.worldkeepers.core.Design;
import dev.worldkeepers.core.Fx;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.core.Sched;
import dev.worldkeepers.economy.Marks;
import dev.worldkeepers.economy.gacha.GachaNet.Banner;
import dev.worldkeepers.economy.gacha.GachaNet.Big;
import dev.worldkeepers.economy.gacha.GachaNet.Capsule;
import dev.worldkeepers.mob.WkNpc;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;

import java.util.*;

import static dev.worldkeepers.core.Content.*;

/** The capsule machines. Everything is drawn here, on the server. Chances, prices and prizes come out of the plan. */
public final class Gacha {
    public static final String KEY = "gacha";
    private static final JsonObject COINS = Design.section("coins");
    /** By rarity: percent, and in how many pulls one is sure, 0 for never. */
    public static final int[] PERCENT, SURE;
    public static final int TEN = integer(COINS, "ten", 10), PICKED = integer(COINS, "picked", 50);
    private static final Map<UUID, GlobalPos> AT = new HashMap<>();

    static {
        JsonArray rows = list(COINS, "rarity");
        PERCENT = new int[rows.size()];
        SURE = new int[rows.size()];
        for (int i = 0; i < rows.size(); i++) {
            JsonArray r = rows.get(i).getAsJsonArray();
            PERCENT[i] = r.get(1).getAsInt();
            SURE[i] = integer(obj(COINS, "sure"), r.get(0).getAsString(), 0);
        }
    }

    private Gacha() {}

    public static void init() {
        GachaNet.init();
        Hooks.use("worldkeepers:gacha", (p, level, pos, stack) -> pos != null && open(p, pos));
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (hand != InteractionHand.MAIN_HAND || player.isSpectator() || !(entity instanceof WkNpc npc) || !npc.contentId().startsWith("worldkeepers:lucky_")) return InteractionResult.PASS;
            if (player instanceof ServerPlayer p) open(p, npc.blockPosition());
            return InteractionResult.SUCCESS;
        });
        Hooks.onSignal((p, id, count) -> {
            String thing = Pools.LASTING.get(id);
            if (thing != null) got(p).putBoolean(thing, true);
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> tell(handler.player));
    }

    private static CompoundTag got(ServerPlayer p) {
        CompoundTag t = Keeper.of(p).sub(KEY);
        if (!t.contains("got", 10)) t.put("got", new CompoundTag());
        return t.getCompound("got");
    }

    /** An extra weapon is announced when its capsule is open, not before. Whoever leaves meanwhile hears it when they come back. */
    private static void tell(ServerPlayer p) {
        for (String id : Set.copyOf(got(p).getAllKeys())) if (Extras.ALL.containsKey(id) && !Extras.has(p, id)) Hooks.signal(p, "made:" + id);
    }

    public static boolean open(ServerPlayer p, BlockPos pos) {
        String ns = Worldkeepers.ns(p.level());
        if (!Design.section("gacha").has(ns)) return false;
        AT.put(p.getUUID(), GlobalPos.of(p.level().dimension(), pos.immutable()));
        show(p, ns, List.of());
        return true;
    }

    private static void show(ServerPlayer p, String ns, List<Capsule> out) {
        CompoundTag t = Keeper.of(p).sub(KEY);
        Pools pools = new Pools(p, ns);
        List<Banner> banners = new ArrayList<>();
        for (int b = 0; b < objects(obj(Design.section("gacha"), ns), "banners").size(); b++) {
            List<Integer> left = new ArrayList<>();
            for (int i = 0; i < SURE.length; i++) left.add(SURE[i] == 0 ? 0 : SURE[i] - t.getInt("since" + b + i));
            List<Big> big = pools.big(b);
            banners.add(new Banner(left, t.getBoolean("sure" + b), wanted(t, ns, b, big).key(), big));
        }
        Fx.send(p, new GachaNet.Show(ns, Marks.has(p), banners, out));
    }

    /** What the player has picked, or the first one that is left. */
    private static Big wanted(CompoundTag t, String ns, int banner, List<Big> big) {
        String key = t.getString("pick_" + ns + banner);
        return big.stream().filter(b -> b.key().equals(key)).findFirst().orElse(big.getFirst());
    }

    public static long price(String ns, int banner) {
        return integer(objects(obj(Design.section("gacha"), ns), "banners").get(banner), "price", 0);
    }

    public static void pull(ServerPlayer p, int banner, int n, String pick) {
        GlobalPos at = AT.get(p.getUUID());
        String ns = Worldkeepers.ns(p.level());
        if (at == null || p.isSpectator() || !p.isAlive() || at.dimension() != p.level().dimension() || !at.pos().closerThan(p.blockPosition(), 10) || banner < 0 || banner >= objects(obj(Design.section("gacha"), ns), "banners").size()) return;
        CompoundTag t = Keeper.of(p).sub(KEY);
        if (new Pools(p, ns).big(banner).stream().anyMatch(b -> b.key().equals(pick))) t.putString("pick_" + ns + banner, pick);
        // Only the pick. An answer would open the screen again.
        if (n == 0) return;
        if (n != 1 && n != TEN || !Marks.pay(p, n * price(ns, banner))) {
            show(p, ns, List.of());
            return;
        }
        // The one who pulls hears it from the screen.
        p.level().playSound(p, at.pos(), SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, .6f, .8f);
        List<Capsule> out = new ArrayList<>();
        for (int i = 0; i < n; i++) out.add(draw(p, ns, banner));
        out.sort(Comparator.comparingInt(Capsule::rarity));
        show(p, ns, out);
        UUID id = p.getUUID();
        Sched.in(n == 1 ? 50 : 220, () -> {
            ServerPlayer now = p.server.getPlayerList().getPlayer(id);
            if (now != null) tell(now);
        });
    }

    /** since: pulls since the last prize of this rarity or a better one. */
    public static int rarity(int roll, int[] since) {
        int out = 0;
        for (int sum = PERCENT[0]; roll >= sum && out < PERCENT.length - 1; sum += PERCENT[out]) out++;
        for (int i = PERCENT.length - 1; i > out; i--) if (SURE[i] > 0 && since[i] + 1 >= SURE[i]) return i;
        return out;
    }

    /** One capsule, already in the bag. */
    public static Capsule draw(ServerPlayer p, String ns, int banner) {
        CompoundTag t = Keeper.of(p).sub(KEY);
        RandomSource random = p.getRandom();
        int[] since = new int[PERCENT.length];
        for (int i = 0; i < since.length; i++) since[i] = t.getInt("since" + banner + i);
        int rarity = rarity(random.nextInt(100), since);
        for (int i = 0; i < since.length; i++) t.putInt("since" + banner + i, i <= rarity ? 0 : since[i] + 1);
        Pools pools = new Pools(p, ns);
        String name = "";
        List<ItemStack> items;
        if (rarity == PERCENT.length - 1) {
            List<Big> big = pools.big(banner);
            Big prize = wanted(t, ns, banner, big);
            if (big.size() > 1) {
                boolean other = !t.getBoolean("sure" + banner) && random.nextInt(100) >= PICKED;
                t.putBoolean("sure" + banner, other);
                if (other) {
                    big.remove(prize);
                    prize = big.get(random.nextInt(big.size()));
                }
            }
            name = prize.name();
            items = prize.items();
        } else items = pools.prize(banner, rarity);
        if (items.isEmpty()) Marks.give(p, price(ns, banner));
        for (ItemStack s : items) {
            String id = BuiltInRegistries.ITEM.getKey(s.getItem()).toString();
            int n = s.getCount();
            p.getInventory().placeItemBackInInventory(s.copy());
            // A quest that asks to craft the thing is content with this, too.
            if (Extras.ALL.containsKey(id)) got(p).putBoolean(id, true);
            else if (!pools.raw(id)) Hooks.signal(p, "made:" + id, n);
        }
        return new Capsule(rarity, name, items);
    }
}
