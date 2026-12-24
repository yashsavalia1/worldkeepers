package dev.worldkeepers.worlds;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.*;
import dev.worldkeepers.events.EventsSystem;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.story.Rescue;
import dev.worldkeepers.story.Talks;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** What crosses from one world to another: travellers who turn up where the players are, lines for people who live elsewhere, things put down where they were missing. */
final class Links {
    private static final String NS = "links:";
    /** Entries of the npc list that nobody ever meets: lines for a person of another world, and what the pedlar brings from one. */
    private static final List<String> LINES = List.of(
            "at__firstmark__bram", "at__buried_sun__oda", "at__buried_sun__pell", "at__buried_sun__tove", "at__borrowed_moon__corr",
            "at__bone_orchard__medlar", "at__false_heaven__hopestill", "at__bone_orchard__long_tom", "at__last_migration__iddo",
            "at__borrowed_moon__ines", "at__last_migration__ottoline", "at__seventh_expedition__emil", "at__seventh_expedition__tib",
            "at__firstmark__nettie", "at__museum__nettie_hurt", "at__firstmark__marta", "at__last_migration__dob");
    private static final List<String> GOODS = List.of(
            "goods__museum", "goods__workshop", "goods__buried_sun", "goods__last_migration",
            "goods__sleeping_kingdom", "goods__bone_orchard", "goods__borrowed_moon", "goods__seventh_expedition",
            "goods__false_heaven");

    /** Using this item near this point ends this step. Papers without a block only have to be carried there. {@code block} stays there. */
    private record Lay(String quest, String step, String signal, String item, String point, String block, boolean hang) {}

    private static final List<Lay> LAYS = List.of(
            new Lay("warm_cradle", "cradle", "links:flame_by_cradle", "buried_sun:living_flame", "sleeping_kingdom:percy_table", "links:kept_flame", false),
            new Lay("evening_inn", "hang", "links:evening_inn_hang", "sleeping_kingdom:dreamweave", "firstmark:inn_beam", "links:hung_evening", true),
            new Lay("evening_bed", "hang", "links:evening_bed_hang", "sleeping_kingdom:dreamweave", "bone_orchard:bed_marl", "links:hung_evening", true),
            new Lay("names", "read", "links:names_read", "links:name_roll", "bone_orchard:palm", "", false),
            new Lay("names", "read_down", "links:names_read", "links:name_roll", "bone_orchard:palm_down", "", false),  // once the arm lies on the ground
            new Lay("torn_page", "join", "links:torn_page_join", "seventh_expedition:page_stub", "seventh_expedition:table", "", false));

    private static final List<String> WHO = List.of("pedlar", "carrier", "hugh", "tansy", "olive", "lyle");
    /** Where they stand in each world, in the order of WHO. Stan stands next to Hugh. */
    private static final Map<String, List<String>> STANDS = Map.ofEntries(
            Map.entry("firstmark", List.of("market", "inn_door", "square_pond", "school", "well", "elm")),
            Map.entry("museum", List.of("doormat", "hall_gate", "reading_room", "label_ferry", "hall_bell_a", "hall_bell_b")),
            Map.entry("workshop", List.of("gate_ring", "tag_wall", "garden", "pump_yard", "stove", "attic")),
            Map.entry("buried_sun", List.of("landing", "stair_foot", "kettle_corner", "coal_stairs", "west_furnace", "pilot")),
            Map.entry("last_migration", List.of("kettle_fire", "turnpike_box", "kettle_board", "fold", "bridge_end", "lamp_island")),
            Map.entry("sleeping_kingdom", List.of("hall", "tray_start", "breakfast_table", "footbridge", "second_bed", "tray_end")),
            Map.entry("bone_orchard", List.of("pump", "wheelbarrow", "two_cups", "supper", "rim", "winnow_chairs")),
            Map.entry("borrowed_moon", List.of("quay_cart", "returns_bench", "quay_chair", "hen_yard", "boiler_hall", "lane_end")),
            Map.entry("seventh_expedition", List.of("homefire_foot", "letterbox", "table", "drill_yard", "timetable", "homefire_deck")),
            Map.entry("false_heaven", List.of("south_gate", "cafe", "fountain", "picnic", "bell_street", "founder_square")),
            Map.entry("empty_throne", List.of("forecourt_fountain", "teapot", "front_hall", "practice_yard")));

    private static final Map<String, String> WHERE = new HashMap<>();
    private static JsonArray ownGoods;
    private static String settled = "";

    private Links() {}

    static void init() {
        lines();
        JsonObject pedlar = Content.get("npcs", NS + "pedlar");
        if (pedlar != null) ownGoods = Content.list(pedlar, "shop").deepCopy();
        UseItemCallback.EVENT.register(Links::lay);
        Rescue.add("links", Links::fetch);
        ServerLifecycleEvents.SERVER_STARTING.register(s -> {
            WHERE.clear();
            settled = "?";
        });
        ServerTickEvents.END_SERVER_TICK.register(s -> {
            if (s.getTickCount() % 40 != 7) return;
            goods(s);
            for (ServerPlayer p : s.getPlayerList().getPlayers()) if (!p.isSpectator() && p.isAlive()) {
                if (!EventsSystem.fresh(p)) travel(s, p);
                for (Lay l : LAYS) if (l.block.isEmpty() && open(p, l) && carries(p, l.item) && near(p, l, 5)) {
                    Hooks.run(p, List.of("take:" + l.item));
                    done(p, l);
                    break;
                }
            }
        });
    }

    // ------------------------------------------------------------ people

    /** Their own quest lines stay in front, so that no line of a main quest is lost behind one of ours. */
    private static void lines() {
        for (String line : LINES) {
            JsonObject j = Content.get("npcs", NS + line), to = Content.get("npcs", line.substring(4).replace("__", ":"));
            if (j == null || to == null) continue;
            JsonArray all = new JsonArray(), theirs = Content.list(to, "talk");
            for (JsonElement n : theirs) if (busy(n)) all.add(n);
            all.addAll(Content.list(j, "talk"));
            for (JsonElement n : theirs) if (!busy(n)) all.add(n);
            to.add("talk", all);
        }
    }

    private static boolean busy(JsonElement node) {
        return Content.obj(node.getAsJsonObject(), "when").entrySet().stream().anyMatch(e -> e.getKey().startsWith("quest:") && e.getValue().toString().contains("step:"));
    }

    /** The pedlar carries something from every settled world. */
    private static void goods(MinecraftServer server) {
        JsonObject pedlar = Content.get("npcs", NS + "pedlar");
        if (pedlar == null) return;
        List<String> from = GOODS.stream().filter(g -> !Facts.get(server, g.substring(7) + ":resolution").equals("unknown")).toList();
        if (from.toString().equals(settled)) return;
        settled = from.toString();
        JsonArray all = ownGoods.deepCopy();
        for (String g : from) {
            JsonObject more = Content.get("npcs", NS + g);
            if (more != null) all.addAll(Content.list(more, "shop"));
        }
        pedlar.add("shop", all);
    }

    private static void travel(MinecraftServer server, ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        String ns = level.dimension() == Level.OVERWORLD ? "firstmark" : level.dimension().location().getNamespace();
        List<String> points = STANDS.getOrDefault(ns, List.of());
        for (int i = 0; i < points.size(); i++) {
            String who = WHO.get(i);
            if (ns.equals(WHERE.get(who))) continue;
            BlockPos at = WorldSystem.find(server, ns + ":" + points.get(i));
            if (at == null || at.distSqr(p.blockPosition()) > 96 * 96 || !level.isLoaded(at) || watched(server, who)) continue;
            BlockPos stand = ground(level, at, 0), second = ground(level, at, 2);
            if (!MobSystem.free(level, stand, 4) || !MobSystem.free(level, second, 4)) continue;
            WHERE.put(who, ns);
            MobSystem.place(level, NS + who, stand);
            if (who.equals("hugh")) {
                MobSystem.place(level, NS + "stan", second);
                Facts.set(server, NS + "friends", ns);
            }
        }
        if (ns.equals(WHERE.get("hugh")) && !Talks.busy(p) && p.getRandom().nextInt(16) == 0) argue(server, p);
    }

    /** "I am stuck" while a traveller is wanted: the traveller comes. */
    private static String fetch(ServerPlayer p, String quest, String step) {
        String who = Content.objects(Content.get("quests", quest), "steps").stream().filter(s -> Content.str(s, "id", "").equals(step)).map(s -> Content.str(s, "pin", "")).findFirst().orElse("").replace(NS, "");
        WkMob there = MobSystem.find(p.serverLevel(), NS + who);
        if (!WHO.contains(who) || there != null && there.distanceToSqr(p) < 24 * 24 || watched(p.server, who)) return null;
        WHERE.put(who, p.level().dimension() == Level.OVERWORLD ? "firstmark" : p.level().dimension().location().getNamespace());
        MobSystem.place(p.serverLevel(), NS + who, ground(p.serverLevel(), p.blockPosition(), 3));
        return Content.str(Content.get("npcs", NS + who), "name", who) + " turns up, out of breath.";
    }

    /** Nobody disappears in front of somebody else. */
    private static boolean watched(MinecraftServer server, String who) {
        for (ServerLevel l : server.getAllLevels()) {
            if (l.players().isEmpty()) continue;
            WkMob m = MobSystem.find(l, NS + who);
            if (m != null && l.getNearestPlayer(m, 24) != null) return true;
        }
        return false;
    }

    private static void argue(MinecraftServer server, ServerPlayer p) {
        WkMob hugh = MobSystem.find(p.serverLevel(), NS + "hugh");
        if (hugh == null || hugh.distanceToSqr(p) > 144) return;
        say(server, p, "hugh");
        Sched.in(50, () -> say(server, p, "stan"));
    }

    private static void say(MinecraftServer server, ServerPlayer p, String who) {
        JsonObject npc = Content.get("npcs", NS + who);
        for (JsonObject n : Content.objects(npc, "talk")) {
            JsonObject when = Content.obj(n, "when");
            if (!when.has(NS + "friends") || !Facts.test(when, server)) continue;
            // Each argument is heard once. Whoever wants it again can ask them.
            String key = who + String.join(" ", Content.strings(n, "text")).hashCode();
            CompoundTag heard = Keeper.of(p).sub("unasked");
            if (heard.getBoolean(key)) return;
            heard.putBoolean(key, true);
            p.sendSystemMessage(Component.literal("<" + Content.str(npc, "name", "") + "> " + String.join(" ", Content.strings(n, "text"))));
            return;
        }
    }

    // ------------------------------------------------------------ things

    private static InteractionResultHolder<ItemStack> lay(Player player, Level world, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(player instanceof ServerPlayer p) || p.isSpectator() || stack.isEmpty()) return InteractionResultHolder.pass(stack);
        String item = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        for (Lay l : LAYS) {
            if (!l.item.equals(item) || !open(p, l)) continue;
            if (!near(p, l, 8)) continue;
            stack.shrink(1);
            done(p, l);
            return InteractionResultHolder.success(stack);
        }
        return InteractionResultHolder.pass(stack);
    }

    private static void done(ServerPlayer p, Lay l) {
        ServerLevel level = p.serverLevel();
        BlockPos at = WorldSystem.find(p.server, l.point), spot = l.hang ? ceiling(level, at) : ground(level, at, 1);
        if (!l.block.isEmpty() && level.getBlockState(spot).isAir()) level.setBlockAndUpdate(spot, BuiltInRegistries.BLOCK.get(ResourceLocation.parse(l.block)).defaultBlockState());
        if (l.quest.equals("names")) whiteRow(level, at);
        Vec3 mid = Vec3.atCenterOf(spot);
        Fx.sphere(level, ParticleTypes.END_ROD, mid, 1.2, 40);
        Fx.sound(level, mid, SoundEvents.AMETHYST_BLOCK_CHIME, 1, .8f);
        if (l.quest.equals("warm_cradle")) Facts.set(p.server, "sleeping_kingdom:noon", "open");
        Hooks.signal(p, l.signal);
    }

    private static boolean near(ServerPlayer p, Lay l, int far) {
        BlockPos at = WorldSystem.find(p.server, l.point);
        return at != null && Worldkeepers.level(p.server, l.point.split(":")[0]) == p.level() && at.distSqr(p.blockPosition()) <= far * far;
    }

    private static boolean carries(ServerPlayer p, String item) {
        JsonObject when = new JsonObject();
        when.addProperty("item:" + item, 1);
        return Facts.test(when, p);
    }

    private static boolean open(ServerPlayer p, Lay l) {
        JsonObject when = new JsonObject();
        when.addProperty("quest:" + NS + l.quest, "step:" + l.step);
        return Facts.test(when, p);
    }

    /** The first free place to stand at least this far from the point. */
    private static BlockPos ground(ServerLevel level, BlockPos at, int min) {
        for (BlockPos b : BlockPos.withinManhattan(at, 4, 6, 4)) {
            // A trodden path is a little lower than a full block and still ground.
            double top = level.getBlockState(b.below()).getCollisionShape(level, b.below()).max(Direction.Axis.Y);
            if (b.distManhattan(at) >= min && level.isEmptyBlock(b) && level.isEmptyBlock(b.above()) && top > .9 && top < 1.01) return b.immutable();
        }
        return at;
    }

    private static BlockPos ceiling(ServerLevel level, BlockPos at) {
        for (int y = 3; y < 10; y++) if (!level.isEmptyBlock(at.above(y))) return at.above(y - 1);
        return at.above(5);
    }

    private static void whiteRow(ServerLevel level, BlockPos at) {
        BlockState leaves = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("links:white_leaves")).defaultBlockState();
        if (leaves.hasProperty(BlockStateProperties.PERSISTENT)) leaves = leaves.setValue(BlockStateProperties.PERSISTENT, true);
        for (int i = -8; i <= 8; i += 4) {
            BlockPos foot = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, at.offset(i, 0, 7));
            if (Math.abs(foot.getY() - at.getY()) > 8) continue;
            for (int y = 0; y < 4; y++) grow(level, foot.above(y), Blocks.BIRCH_LOG.defaultBlockState());
            for (BlockPos b : BlockPos.betweenClosed(foot.offset(-1, 2, -1), foot.offset(1, 4, 1))) if (b.distManhattan(foot.above(3)) < 3) grow(level, b, leaves);
        }
    }

    private static void grow(ServerLevel level, BlockPos pos, BlockState state) {
        if (level.isEmptyBlock(pos)) level.setBlock(pos, state, Block.UPDATE_ALL);
    }
}
