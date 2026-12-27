package dev.worldkeepers.economy.gacha;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.combat.Extras;
import dev.worldkeepers.combat.Vis;
import dev.worldkeepers.core.Design;
import dev.worldkeepers.core.Fx;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.core.Sched;
import dev.worldkeepers.core.Sounds;
import dev.worldkeepers.economy.Marks;
import dev.worldkeepers.economy.gacha.GachaNet.Banner;
import dev.worldkeepers.economy.gacha.GachaNet.Big;
import dev.worldkeepers.economy.gacha.GachaNet.Capsule;
import dev.worldkeepers.mob.WkNpc;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.*;
import java.util.function.IntPredicate;

import static dev.worldkeepers.core.Content.*;

/** The capsule machines. Everything is drawn here, on the server. Chances, prices and prizes come out of the plan. */
public final class Gacha {
    public static final String KEY = "gacha";
    private static final JsonObject COINS = Design.section("coins");
    private static final List<String> LIGHTS = List.of("white", "green", "blue", "purple", "gold");
    /** By banner and row: percent, in how many pulls one is sure, 0 for never, and the light, 0 to 4. The same in every world. */
    public static final int[][] PERCENT, SURE, LIGHT;
    public static final int TEN = integer(COINS, "ten", 10), PICKED = integer(COINS, "picked", 50);
    private static final Map<UUID, GlobalPos> AT = new HashMap<>();

    static {
        List<JsonObject> banners = objects(Design.section("gacha").entrySet().iterator().next().getValue().getAsJsonObject(), "banners");
        PERCENT = new int[banners.size()][];
        SURE = new int[banners.size()][];
        LIGHT = new int[banners.size()][];
        for (int b = 0; b < banners.size(); b++) {
            JsonArray rows = list(banners.get(b), "rows"), sure = list(banners.get(b), "sure");
            PERCENT[b] = new int[rows.size()];
            SURE[b] = new int[rows.size()];
            LIGHT[b] = new int[rows.size()];
            for (int i = 0; i < rows.size(); i++) {
                JsonArray r = rows.get(i).getAsJsonArray();
                PERCENT[b][i] = r.get(1).getAsInt();
                SURE[b][i] = sure.get(i).getAsInt();
                LIGHT[b][i] = Math.max(0, LIGHTS.indexOf(str(obj(COINS, "light"), r.get(0).getAsString(), "")));
            }
        }
    }

    private Gacha() {}

    /** Pulls on the Weapon Banner that cost nothing. why: "The Road Hammer is for a Guardian." */
    public static void free(ServerPlayer p, int n, String why) {
        CompoundTag t = Keeper.of(p).sub(KEY);
        t.putInt("free", t.getInt("free") + n);
        Keeper.of(p).sync();
        p.sendSystemMessage(net.minecraft.network.chat.Component.literal((why.isEmpty() ? "" : why + " ") + (n == 1 ? "You get a free pull" : "You get " + n + " free pulls") + " on the Weapon Banner. Look for the red and white tent."));
    }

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

    /** A special weapon is announced when its capsule is open, not before. Whoever leaves meanwhile hears it when they come back. */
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
            List<Big> big = pools.big(b);
            for (int i = 0; i < SURE[b].length; i++) left.add(SURE[b][i] == 0 || !left(b, i, big) ? 0 : Math.max(1, SURE[b][i] - t.getInt("since" + b + i)));
            Big wanted = wanted(t, ns, b, big);
            banners.add(new Banner(left, t.getBoolean("sure" + b), wanted == null ? "" : wanted.key(), big));
        }
        GlobalPos at = AT.get(p.getUUID());
        Fx.send(p, new GachaNet.Show(new GachaNet.Head(ns, at == null ? p.blockPosition() : at.pos(), Marks.has(p), t.getInt("free")), banners, out));
    }

    /** Whether a banner still has something for this row. Only the Weapon Banner runs out. */
    private static boolean left(int banner, int row, List<Big> big) {
        return banner != Pools.WEAPON || row == 0 || big.stream().anyMatch(b -> b.rarity() == row);
    }

    /** What the player has picked, or the first one that is left. Null with nothing left. */
    private static Big wanted(CompoundTag t, String ns, int banner, List<Big> big) {
        String key = t.getString("pick_" + ns + banner);
        return big.stream().filter(b -> b.key().equals(key)).findFirst().orElse(big.isEmpty() ? null : big.getFirst());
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
        int free = banner == Pools.WEAPON ? Math.min(n, t.getInt("free")) : 0;
        if (n != 1 && n != TEN || free < n && !Marks.pay(p, (n - free) * price(ns, banner))) {
            show(p, ns, List.of());
            return;
        }
        if (free > 0) t.putInt("free", t.getInt("free") - free);
        // The one who pulls hears it from the screen.
        p.level().playSound(p, at.pos(), Sounds.get("sfx.gacha_lever"), SoundSource.BLOCKS, .6f, 1);
        List<Capsule> out = new ArrayList<>();
        for (int i = 0; i < n; i++) out.add(draw(p, ns, banner));
        out.sort(Comparator.comparingInt(Capsule::light));
        show(p, ns, out);
        List<Integer> lights = out.stream().map(Capsule::light).toList();
        UUID id = p.getUUID();
        ServerLevel level = p.serverLevel();
        if (lights.getLast() == Reveal.GOLD) Sched.in(Reveal.bangs(lights, n - 1), () -> gold(level, at.pos(), id));
        Sched.in(Reveal.end(lights), () -> {
            ServerPlayer now = p.server.getPlayerList().getPlayer(id);
            if (now != null) tell(now);
        });
    }

    /** What everybody else in town sees and hears of a gold light: a beam through the roof of the tent, confetti and the fanfare. */
    private static void gold(ServerLevel level, BlockPos at, UUID puller) {
        Vec3 top = Vec3.atBottomCenterOf(at);
        Vis.pillar(level, top, 1.6f, 40, 0xFFC848, 70);
        Vis.ring(level, top.add(0, .1, 0), 9, 0xFFC848, 24);
        for (int rgb : new int[]{0xC8342C, 0xF4F0EA, 0xE0B84A, 0x4A86E0}) level.sendParticles(new DustParticleOptions(Vec3.fromRGB24(rgb).toVector3f(), 1.6f), top.x, top.y + 9, top.z, 40, 2.4, 1.6, 2.4, .1);
        level.playSound(level.getPlayerByUUID(puller), at, Sounds.get("sfx.gacha_fanfare"), SoundSource.BLOCKS, 2, 1);
    }

    /** since: pulls since the last prize of this rarity or a better one. left: whether a row still has something. */
    public static int rarity(int banner, int roll, int[] since, IntPredicate left) {
        int out = 0;
        int[] percent = PERCENT[banner], sure = SURE[banner];
        for (int sum = percent[0]; roll >= sum && out < percent.length - 1; sum += percent[out]) out++;
        for (int i = percent.length - 1; i > out; i--) if (sure[i] > 0 && since[i] + 1 >= sure[i] && left.test(i)) return i;
        while (out > 0 && !left.test(out)) out--;
        return out;
    }

    /** One capsule, already in the bag. */
    public static Capsule draw(ServerPlayer p, String ns, int banner) {
        CompoundTag t = Keeper.of(p).sub(KEY);
        RandomSource random = p.getRandom();
        int[] since = new int[PERCENT[banner].length];
        for (int i = 0; i < since.length; i++) since[i] = t.getInt("since" + banner + i);
        Pools pools = new Pools(p, ns);
        List<Big> all = pools.big(banner);
        int rarity = rarity(banner, random.nextInt(100), since, i -> left(banner, i, all));
        for (int i = 0; i < since.length; i++) t.putInt("since" + banner + i, i <= rarity ? 0 : since[i] + 1);
        String name = "";
        List<ItemStack> items;
        List<Big> big = new ArrayList<>(all.stream().filter(b -> b.rarity() == rarity).toList());
        if (!big.isEmpty()) {
            Big prize = wanted(t, ns, banner, all);
            if (!big.contains(prize)) prize = big.get(random.nextInt(big.size()));
            else if (big.size() > 1) {
                boolean other = !t.getBoolean("sure" + banner) && random.nextInt(100) >= PICKED;
                t.putBoolean("sure" + banner, other);
                if (other) {
                    big.remove(prize);
                    prize = big.get(random.nextInt(big.size()));
                }
            }
            name = prize.name();
            items = prize.items();
            if (banner == Pools.WEAPON) {
                got(p).putBoolean(prize.key(), true);
                return new Capsule(rarity, LIGHT[banner][rarity], name, List.of(pools.win(prize.key())));
            }
        } else items = pools.prize(banner, rarity);
        if (items.isEmpty()) Marks.give(p, price(ns, banner));
        for (ItemStack s : items) {
            String id = BuiltInRegistries.ITEM.getKey(s.getItem()).toString();
            int n = s.getCount();
            p.getInventory().placeItemBackInInventory(s.copy());
            // A quest that asks to craft the thing is content with this, too.
            if (!pools.raw(id)) Hooks.signal(p, "made:" + id, n);
        }
        return new Capsule(rarity, LIGHT[banner][rarity], name, items);
    }
}
