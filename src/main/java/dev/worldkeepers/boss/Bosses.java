package dev.worldkeepers.boss;

import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Design;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.mob.MobData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The final bosses and minibosses of the plan: which creature plays them, what calls them, what they drop. */
public final class Bosses {
    /** Place in the plan and the creatures of the game that play its boss. */
    private static final String WHO = """
            firstmark/fort bandit_chief
            firstmark/cellar the_landlord
            firstmark/giants_rest lost_mile
            museum/stores quarter_to
            museum/lighthouse light_man
            museum/gallery_88 exhibit_88
            museum/closed_wing attendant
            workshop/kiln overdone
            workshop/shelf do_not_wind
            workshop/painting wet_paint
            workshop/yard nearly
            buried_sun/mines old_grist
            buried_sun/library the_index
            buried_sun/kings_stair king_upstairs
            buried_sun/temple sunkeeper
            last_migration/sheepfold drover
            last_migration/quarry cartbreaker
            last_migration/heel_lake number_six
            last_migration/bide follower
            sleeping_kingdom/mill commodores_pike
            sleeping_kingdom/belfry knocker_up
            sleeping_kingdom/shut_gate long_queue
            sleeping_kingdom/kings_house osbert
            bone_orchard/boar_farm old_sow
            bone_orchard/skull toothache
            bone_orchard/compost_pit sexton
            bone_orchard/giants_hand anniversary
            borrowed_moon/farm reverend
            borrowed_moon/tunnels seamwright
            borrowed_moon/harbour fathom
            borrowed_moon/tall_office hale
            seventh_expedition/training_fort dummy
            seventh_expedition/crane_yard argument
            seventh_expedition/rope_fort ilse
            seventh_expedition/machine_hall regulator
            false_heaven/banquet host
            false_heaven/vault strake
            false_heaven/bell_tower bellkeeper
            false_heaven/white_dome iron_frame
            empty_throne/puppet_theatre understudy
            empty_throne/coach_house sedan
            empty_throne/court_sky ruler_hanne ruler_edmund
            empty_throne/court_roads ruler_abel ruler_dinah
            empty_throne/court_night ruler_ruth ruler_walter
            empty_throne/chair_hall first_draft
            """;
    /** Of each thing in the chests of its dungeon a miniboss drops this many on top. The plan only says "a big pile". */
    private static final int PILE = 4;
    private static final Pattern NUMBER = Pattern.compile("\\d+");

    public interface Won {
        /** at: where this one lived. */
        void won(MinecraftServer server, UUID who, String place, BlockPos at);
    }

    /** Called for everybody who fought, at once, also when they are away by now. The signal {@code won:<place>} waits for the player instead. */
    public static final List<Won> WON = new ArrayList<>();

    private static final Map<String, Boss> PLACES = new LinkedHashMap<>(), CREATURES = new HashMap<>();
    /** The lowest level of a place where an ordinary enemy lives. */
    private static final Map<String, Integer> FOES = new HashMap<>();

    static {
        Map<String, List<String>> who = new HashMap<>();
        WHO.lines().map(l -> l.split(" ")).forEach(a -> who.put(a[0], Arrays.stream(a).skip(1).map(m -> a[0].substring(0, a[0].indexOf('/')) + ":" + m).toList()));
        for (String ns : Design.section("worlds").keySet()) for (JsonObject p : Content.objects(Design.world(ns), "places")) {
            Content.strings(p, "foes").forEach(f -> FOES.merge(ns + ":" + f, Content.integer(p, "level", 1), Math::min));
            if (Content.str(p, "boss", "").isEmpty()) continue;
            Boss b = new Boss(ns + "/" + Content.str(p, "id", ""), ns, p, who.getOrDefault(ns + "/" + Content.str(p, "id", ""), List.of()));
            if (b.mobs.isEmpty()) Worldkeepers.LOG.error("Nobody plays {} at {}", b.name(), b.place);
            PLACES.put(b.place, b);
            b.mobs.forEach(m -> CREATURES.put(m, b));
        }
    }

    private Bosses() {}

    public static void init() {
        Altars.init();
        Pictures.init();
    }

    /** One boss of the plan. Two that fight together are one. place: "firstmark/fort". */
    public record Boss(String place, String ns, JsonObject json, List<String> mobs) {
        /** The final boss of its world. */
        public boolean last() {
            return Content.str(json, "kind", "").equals("boss");
        }

        public String name() {
            return Content.str(json, "boss", "");
        }

        /** "The Frost Queen and the Stone King" are two people. */
        public String name(String mob) {
            if (mobs.size() < 2) return name();
            String[] both = name().split(" and the ");
            int i = mobs.indexOf(mob);
            return i == 0 || both.length < 2 ? both[0] : "The " + both[i];
        }

        /** How to beat it, in plain words. */
        public String trick() {
            return Content.str(json, "trick", "");
        }

        /** The level of the set that is good for it. */
        public int level() {
            return Content.integer(json, "level", 1);
        }

        /** The item that calls it, empty for a miniboss. */
        public ItemStack summon() {
            return last() ? Content.objects(Design.world(ns), "items").stream().filter(i -> Content.str(i, "type", "").equals("summon")).findFirst().map(i -> item(Content.str(i, "id", ""), 1)).orElse(ItemStack.EMPTY) : ItemStack.EMPTY;
        }

        /** What every player who fought gets, each their own. */
        public List<ItemStack> drops() {
            Map<String, Integer> all = new LinkedHashMap<>();
            String here = Content.str(json, "id", "");
            for (JsonObject r : Content.objects(Design.world(ns), "raws")) if (Content.str(r, "where", "").equals(here)) switch (Content.str(r, "kind", "")) {
                case "miniboss", "boss" -> all.merge(Content.str(r, "id", ""), number(Content.str(r, "how", "")), Integer::sum);
                case "loot" -> all.merge(Content.str(r, "id", ""), PILE, Integer::sum);
                default -> {}
            }
            var spoils = Content.list(Content.obj(Design.section("spoils"), ns), here);
            if (spoils.size() > 1) spoils.get(1).getAsJsonObject().entrySet().forEach(e -> all.merge(e.getKey(), e.getValue().getAsInt(), Integer::sum));
            return all.entrySet().stream().map(e -> item(e.getKey(), e.getValue())).filter(s -> !s.isEmpty()).toList();
        }
    }

    /** "The Iron Giant drops 5: three for keys" gives 5, "The Bookshelf drops it" gives 1. */
    static int number(String how) {
        Matcher m = NUMBER.matcher(how);
        return m.find() ? Integer.parseInt(m.group()) : 1;
    }

    private static ItemStack item(String id, int n) {
        ItemStack s = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)), n);
        if (s.isEmpty()) Worldkeepers.LOG.error("The plan names {}, the game does not know it", id);
        return s;
    }

    public static Collection<Boss> all() {
        return PLACES.values();
    }

    /** By place, "firstmark/fort", or null. */
    public static @Nullable Boss of(String place) {
        return PLACES.get(place);
    }

    /** By one of its creatures, "firstmark:bandit_chief", or null. */
    public static @Nullable Boss by(String mob) {
        return CREATURES.get(mob);
    }

    /** The final boss of a world, or null. */
    public static @Nullable Boss last(String ns) {
        return PLACES.values().stream().filter(b -> b.last() && b.ns.equals(ns)).findFirst().orElse(null);
    }

    /** The level of the set that is good for the place where this creature lives. */
    public static int level(String mob) {
        Boss b = by(mob);
        return b != null ? b.level() : FOES.getOrDefault(mob, 1);
    }

    /** How often this player has beaten it. */
    public static int wins(ServerPlayer p, String place) {
        Boss b = of(place);
        return b == null ? 0 : Keeper.of(p).sub("bosses").getInt(b.mobs.getFirst());
    }

    /** Whether anybody in this save has beaten it. */
    public static boolean beaten(MinecraftServer server, String place) {
        return Facts.get(server, fact(place)).equals("yes");
    }

    /** firstmark:won_giants_rest */
    public static String fact(String place) {
        return place.replace("/", ":won_");
    }

    /** The miniboss of one dungeon. It sleeps at this spot, wakes when somebody walks into the room, never leaves it, and once beaten it stays dead. room may be null for an open place. */
    public static void room(ServerLevel level, String place, BlockPos at, @Nullable BoundingBox room) {
        Boss b = of(place);
        if (b == null || b.last()) Worldkeepers.LOG.error("No miniboss belongs to {}", place);
        else MobData.of(level.getServer()).room(level, b.mobs, at, room);
    }

    /** Whether the miniboss that lives at this spot is beaten. */
    public static boolean dead(ServerLevel level, String place, BlockPos at) {
        Boss b = of(place);
        return b != null && MobData.of(level.getServer()).dead(level, b.mobs.getFirst(), at);
    }
}
