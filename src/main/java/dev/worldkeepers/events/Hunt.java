package dev.worldkeepers.events;

import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.combat.Quirks;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.*;
import dev.worldkeepers.story.StorySystem;
import dev.worldkeepers.ui.Feats;
import dev.worldkeepers.world.WorldSystem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** A name on the board, a witness beside a road, three things left behind, and a den. */
final class Hunt extends Happening {
    /** mark: three little scenes of what it left, blocks apart by commas. den: what it has collected. */
    record Beast(String id, String name, String ns, String mob, String affix, String witness, int color, int shape, double size, String[] mark, String den) {}

    static final List<Beast> BEASTS = List.of(
            new Beast("old_jingle", "Old Jingle", "firstmark", "firstmark:rutback", "OVERSIZED", "ike", 0x4A3020, 0, 1.7,
                    new String[]{"oak_fence,oak_fence,raw_copper_block", "stone_brick_wall,cobblestone,moss_block", "melon,pumpkin,events:sack"}, "hay_block,raw_copper_block,events:sack,melon,oak_fence"),
            new Beast("cold_albert", "Cold Albert", "buried_sun", "buried_sun:stoker", "CHILLY", "elsie", 0x9AD0FF, 1, 1.35,
                    new String[]{"furnace,snow_block,snow_block", "lantern,lantern,blue_ice", "iron_block,ice,coal_block"}, "blue_ice,furnace,snow_block,coal_block,lantern"),
            new Beast("shortest_way", "The Shortest Way", "last_migration", "last_migration:shortcut", "ELSEWHERE", "jem", 0x6A4A2A, 2, 1.3,
                    new String[]{"oak_fence,barrel,hay_block", "oak_trapdoor,events:trophy_shortest_way,oak_planks", "barrel,honeycomb_block,oak_fence"}, "barrel,oak_fence,hay_block,honeycomb_block,oak_planks"),
            new Beast("uncle_button", "Uncle Button", "sleeping_kingdom", "sleeping_kingdom:big_teddy", "OVERSIZED", "agatha", 0xE8D8F0, 3, 1.25,
                    new String[]{"white_wool,light_blue_wool,white_wool", "red_wool,yellow_wool,green_wool", "events:trophy_uncle_button,white_wool,brown_wool"}, "white_wool,light_blue_wool,pink_wool,brown_wool,yellow_wool"),
            new Beast("lady_mine", "Lady Mine", "bone_orchard", "bone_orchard:pickbone", "LIGHT_FINGERED", "osgood", 0x20202A, 4, 1.6,
                    new String[]{"gold_block,iron_block,glass", "hay_block,oak_fence,carved_pumpkin", "glass,iron_block,black_wool"}, "gold_block,iron_block,emerald_block,hay_block,black_wool"),
            new Beast("twelfth_sea", "The Twelfth Sea", "borrowed_moon", "borrowed_moon:slosh", "OVERSIZED", "bertram", 0x3A8AD0, 5, 1.8,
                    new String[]{"cauldron,quartz_block,blue_stained_glass", "oak_fence,oak_planks,blue_stained_glass", "oak_trapdoor,oak_fence,blue_stained_glass"}, "blue_stained_glass,oak_planks,barrel,quartz_block,prismarine"),
            new Beast("corporal_both", "Corporal Both", "seventh_expedition", "seventh_expedition:secondling", "ARGUMENTATIVE", "linus", 0xD8C040, 1, 1.8,
                    new String[]{"leather,brown_wool,brown_wool", "hay_block,hay_block,oak_planks", "blue_wool,oak_fence,red_wool"}, "blue_wool,red_wool,hay_block,barrel,oak_fence"),
            new Beast("the_evergreen", "The Evergreen", "false_heaven", "false_heaven:topiary_lion", "STUBBORN", "lindy", 0x4A9A3A, 6, 1.7,
                    new String[]{"oak_leaves,azalea_leaves,moss_block", "iron_block,moss_block,oak_leaves", "quartz_block,quartz_block,oak_leaves"}, "oak_leaves,flowering_azalea_leaves,moss_block,quartz_block,azalea_leaves"));

    /** What to do against the signature move, and the metal of its world. */
    private static final Map<String, String[]> TIPS = Map.of(
            "old_jingle", new String[]{"When it roars, copper falls from the sky. Leave the marked circles.", "firstmark:firstmark_steel"},
            "cold_albert", new String[]{"When he raises his arm, ice falls and slows you. Leave the marked circles.", "buried_sun:embersteel"},
            "shortest_way", new String[]{"When it spins, it pulls you in. Run away from it, or roll.", "last_migration:treadwool"},
            "uncle_button", new String[]{"When he raises his arms, three rings run over the floor. Jump over each one.", "sleeping_kingdom:dreamweave"},
            "lady_mine", new String[]{"When she spins, she hits everything in front of her. Get behind her.", "bone_orchard:giantiron_ingot"},
            "twelfth_sea", new String[]{"When it ducks, it throws you back. Do not stand with a drop behind you.", "borrowed_moon:staple_iron"},
            "corporal_both", new String[]{"When it leans, lines appear on the floor. Stand between them.", "seventh_expedition:proofsteel"},
            "the_evergreen", new String[]{"When it spins, it shoots leaves to all sides. Step between them, or stand behind a block.", "false_heaven:bell_metal"});

    private static final int NODES = 5, MARKS = 3, DEN = 4;

    /** Nodes and the path between them. The tests have no roads. */
    private final List<Entity> stage = new ArrayList<>();
    private final Paint paint = new Paint();
    private int staged = -1, alone, cooldown;
    private boolean told;
    private WkMob beast;
    private ServerBossEvent bar;
    private final Set<UUID> met = new HashSet<>();

    Hunt() {
        super("hunt");
    }

    static Beast of(String id) {
        return BEASTS.stream().filter(b -> b.id.equals(id)).findFirst().orElse(null);
    }

    private static Beast beast(CompoundTag t) {
        Beast b = of(t.getString("beast"));
        return b == null ? BEASTS.getFirst() : b;
    }

    private static boolean open(MinecraftServer s, Beast b) {
        return b.ns.equals("firstmark") || !Facts.get(s, b.ns + ":resolution").equals(Facts.UNKNOWN);
    }

    /** It hangs on the board and never comes by itself. */
    @Override
    int pause() {
        return 1 << 28;
    }

    /** Which name the notice shows. Those nobody has beaten come first. */
    void offer(MinecraftServer s, boolean other) {
        List<String> may = new ArrayList<>(BEASTS.stream().filter(b -> open(s, b)).map(Beast::id).toList());
        String now = Facts.get(s, "events:wanted");
        CompoundTag beaten = EventsSystem.data(s).getCompound("beaten");
        may.sort(Comparator.comparingInt(beaten::getInt));
        if (!other && may.contains(now)) return;
        int i = may.indexOf(now);
        if (other) {
            List<String> row = BEASTS.stream().map(Beast::id).filter(may::contains).toList();
            Facts.set(s, "events:wanted", row.get((row.indexOf(now) + 1) % row.size()));
        } else if (i < 0) Facts.set(s, "events:wanted", may.getFirst());
    }

    void hear(ServerPlayer p, String what) {
        MinecraftServer s = p.server;
        CompoundTag t = EventsSystem.tag(s, this);
        boolean on = EventsSystem.now(s) == this;
        switch (what) {
            case "hunt_yes" -> {
                if (EventsSystem.early(s)) {
                    EventsSystem.whisper(p, "NOT YET. SOMETHING SITS ON THE OLD ROAD, AND THAT ONE COMES FIRST.");
                    return;
                }
                offer(s, false);
                boolean free = !EventsSystem.busyBut(s, p) && EventsSystem.now(s) == null;
                if (!free || !EventsSystem.begin(s, this)) EventsSystem.whisper(p, !EventsSystem.on(s) ? "YOU ASKED FOR QUIET. THE BEAST WAS TOLD." : free ? "THE TRAIL WENT INTO A LAKE. ASK AGAIN, IT WILL COME OUT SOMEWHERE." : "NOT NOW. ONE THING AT A TIME, AND THERE IS ONE.");
            }
            case "hunt_drop" -> {
                if (!on) return;
                EventsSystem.cry(s, "THE NOTICE IS DOWN AGAIN. THE BEAST WILL BE DISAPPOINTED.", false);
                EventsSystem.done(s);
            }
            case "trail" -> {
                if (on && t.getInt("trail") == 0) advance(s, t, p);
            }
            case "where" -> {
                if (!on) return;
                Beast b = beast(t);
                BlockPos at = node(t, t.getInt("trail"));
                EventsSystem.whisper(p, b.name.toUpperCase(Locale.ROOT) + ": " + world(b.ns).toUpperCase(Locale.ROOT) + ", AROUND " + at.getX() + " / " + at.getZ() + ". IT IS IN YOUR JOURNAL.");
            }
            default -> {}
        }
    }

    static String world(String ns) {
        return Content.str(Content.world(ns), "name", ns);
    }

    // ------------------------------------------------------------ the trail

    @Override
    boolean start(MinecraftServer s, CompoundTag t) {
        Beast b = of(Facts.get(s, "events:wanted"));
        if (b == null || !open(s, b)) return false;
        ServerLevel level = Worldkeepers.level(s, b.ns);
        if (level == null) return false;
        List<Vec3> path = path(s, level, b.ns);
        if (path.size() < 20) return false;
        t.putString("beast", b.id);
        t.putInt("trail", 0);
        t.putLong("until", EventsSystem.clock(s) + EventsSystem.HOUR);
        ListTag points = new ListTag(), at = new ListTag();
        for (Vec3 v : path) points.add(LongTag.valueOf(BlockPos.containing(v).asLong()));
        t.put("path", points);
        for (int i = 0; i < NODES; i++) at.add(LongTag.valueOf(BlockPos.containing(path.get(i * (path.size() - 1) / (NODES - 1))).asLong()));
        t.put("nodes", at);
        MobSystem.place(level, "events:" + b.witness, node(t, 0));
        Facts.set(s, "events:hunt", b.id);
        Facts.set(s, "events:trail", "0");
        EventsSystem.cry(s, b.name.toUpperCase(Locale.ROOT) + " IS BEING FOLLOWED! THE TRAIL BEGINS IN " + (b.ns.equals("firstmark") ? "THE FIELDS OUTSIDE FIRSTMARK" : world(b.ns).toUpperCase(Locale.ROOT)) + ", WITH A WITNESS.", false);
        return true;
    }

    private static BlockPos node(CompoundTag t, int i) {
        ListTag l = t.getList("nodes", Tag.TAG_LONG);
        return l.isEmpty() ? BlockPos.ZERO : BlockPos.of(((LongTag) l.get(Math.min(i, l.size() - 1))).getAsLong());
    }

    /** About two hundred steps along a road and away from it at the end, one point every four steps or so. */
    static List<Vec3> path(MinecraftServer s, ServerLevel level, String ns) {
        RandomSource random = level.random;
        List<List<Vec3>> roads = WorldSystem.roads(s, ns).stream().filter(r -> length(r) > 170).toList();
        for (int tries = 0; tries < 60 && !roads.isEmpty(); tries++) {
            List<Vec3> road = new ArrayList<>(roads.get(random.nextInt(roads.size())));
            if (random.nextBoolean()) Collections.reverse(road);
            double skip = random.nextDouble() * (length(road) - 165), gone = 0;
            List<Vec3> out = new ArrayList<>();
            Vec3 last = null;
            for (Vec3 v : road) {
                if (last != null) gone += v.distanceTo(last);
                last = v;
                if (gone < skip || !out.isEmpty() && out.getLast().distanceTo(v) < 3) continue;
                out.add(v);
                if (gone > skip + 150) break;
            }
            if (out.size() < 20) continue;
            // Wild things leave the road in the end.
            Vec3 way = out.getLast().subtract(out.get(out.size() - 6)).multiply(1, 0, 1).normalize(), side = new Vec3(-way.z, 0, way.x).scale(random.nextBoolean() ? 1 : -1), end = out.getLast();
            for (int i = 1; i <= 9; i++) out.add(end.add(way.scale(i * 1.6)).add(side.scale(i * 3.4)));
            // A town, a dungeon or an arena is no den.
            boolean free = WorldSystem.siteAt(level, BlockPos.containing(out.getLast()), 14) == null && WorldSystem.siteAt(level, BlockPos.containing(out.getFirst()), 2) == null;
            // The generator is slow to answer, so it is asked last.
            if (free && dry(level, out.getLast())) return out;
        }
        if (!roads.isEmpty()) return List.of();
        // No roads here: straight on through the country, away from the first place there is.
        List<WorldSystem.Site> sites = WorldSystem.sites(s, ns);
        BlockPos from = sites.isEmpty() ? level.getSharedSpawnPos() : sites.getFirst().center();
        for (int tries = 0; tries < 24; tries++) {
            double a = random.nextDouble() * Math.PI * 2, off = sites.isEmpty() ? 6 : 90;
            List<Vec3> out = new ArrayList<>();
            for (int i = 0; i < 46; i++) {
                double x = from.getX() + Math.cos(a + i * .004) * (off + i * 4), z = from.getZ() + Math.sin(a + i * .004) * (off + i * 4);
                out.add(new Vec3(x, from.getY(), z));
            }
            if (WorldSystem.siteAt(level, BlockPos.containing(out.getLast()), 14) == null && dry(level, out.getLast())) return out;
        }
        return List.of();
    }

    /** No lake and no cliff where the den shall be. Asks the generator, so that nothing has to load. */
    private static boolean dry(ServerLevel level, Vec3 at) {
        var gen = level.getChunkSource().getGenerator();
        var random = level.getChunkSource().randomState();
        int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE;
        for (int i = 0; i < 5; i++) {
            int x = (int) Math.floor(at.x) + (i == 1 ? 8 : i == 2 ? -8 : 0), z = (int) Math.floor(at.z) + (i == 3 ? 8 : i == 4 ? -8 : 0);
            int floor = gen.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, random);
            // Past the rim both maps agree as well.
            if (floor <= level.getMinBuildHeight()) return false;
            if (gen.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, level, random) != floor) return false;
            low = Math.min(low, floor);
            high = Math.max(high, floor);
        }
        return high - low <= 5;
    }

    private static double length(List<Vec3> road) {
        double d = 0;
        for (int i = 1; i < road.size(); i++) d += road.get(i).distanceTo(road.get(i - 1));
        return d;
    }

    /** The ground at this place, near the height the road had. */
    static BlockPos floor(ServerLevel level, BlockPos p) {
        for (int d = 0; d < 14; d++) for (int y : new int[]{p.getY() + d, p.getY() - d}) {
            BlockPos q = p.atY(y);
            BlockState under = level.getBlockState(q.below());
            if (!under.getCollisionShape(level, q.below()).isEmpty() && level.getBlockState(q).getCollisionShape(level, q).isEmpty() && level.getBlockState(q.above()).getCollisionShape(level, q.above()).isEmpty()) return q;
        }
        return EventsSystem.ground(level, p.getX() + .5, p.getZ() + .5);
    }

    Tracks tracks(MinecraftServer s) {
        if (EventsSystem.now(s) != this) return Tracks.NONE;
        CompoundTag t = EventsSystem.tag(s, this);
        int leg = t.getInt("trail");
        if (leg == 0) return Tracks.NONE;
        Beast b = beast(t);
        ListTag all = t.getList("path", Tag.TAG_LONG);
        List<Vec3> path = new ArrayList<>();
        int n = all.size() - 1;
        for (int i = (leg - 1) * n / (NODES - 1); i <= leg * n / (NODES - 1) && i <= n; i++) path.add(Vec3.atBottomCenterOf(BlockPos.of(((LongTag) all.get(i)).getAsLong())));
        return new Tracks(b.ns, b.color, b.shape, path);
    }

    void show(MinecraftServer s) {
        Tracks now = tracks(s);
        s.getPlayerList().getPlayers().forEach(p -> Fx.send(p, now));
    }

    private void advance(MinecraftServer s, CompoundTag t, ServerPlayer by) {
        int leg = t.getInt("trail") + 1;
        t.putInt("trail", leg);
        t.putLong("since", EventsSystem.clock(s));
        Facts.set(s, "events:trail", String.valueOf(leg));
        Stage.drop(stage);
        staged = -1;
        show(s);
        for (ServerPlayer p : s.getPlayerList().getPlayers()) if (p.level() == by.level()) p.playNotifySound(Sounds.get("sfx.quest_step"), SoundSource.PLAYERS, 1, 1);
    }

    @Override
    void tick(MinecraftServer s, CompoundTag t) {
        Beast b = beast(t);
        ServerLevel level = Worldkeepers.level(s, b.ns);
        if (level == null || EventsSystem.clock(s) > t.getLong("until") && beast == null) {
            EventsSystem.cry(s, "THE TRAIL OF " + b.name.toUpperCase(Locale.ROOT) + " HAS GONE COLD. IT WILL MAKE A NEW ONE. THEY ALWAYS DO.", false);
            EventsSystem.done(s);
            return;
        }
        if (!told) {
            told = true;
            show(s);
        }
        int leg = t.getInt("trail");
        if (s.getTickCount() % 60 == 0) paint.show(80);
        if (beast != null) {
            chase(s, level, t, b);
            return;
        }
        if (leg == 0 || s.getTickCount() % 10 != 0) return;
        BlockPos at = node(t, leg);
        ServerPlayer near = (ServerPlayer) level.getNearestPlayer(at.getX() + .5, at.getY(), at.getZ() + .5, 60, false);
        if (near == null || !level.isLoaded(at)) {
            if (staged == leg && !level.isLoaded(at)) {
                Stage.drop(stage);
                paint.drop();
                staged = -1;
            }
            return;
        }
        BlockPos floor = floor(level, at);
        Vec3 mid = Vec3.atBottomCenterOf(floor);
        if (staged != leg) {
            staged = leg;
            if (leg == DEN) den(level, floor, b);
            else mark(s, level, mid, b, leg);
        }
        if (leg == DEN && level.getNearestPlayer(mid.x, mid.y, mid.z, 20, false) != null) wake(level, floor, b, s);
    }

    // ------------------------------------------------------------ what it left

    private void mark(MinecraftServer s, ServerLevel level, Vec3 at, Beast b, int leg) {
        String[] what = b.mark[(leg - 1) % b.mark.length].split(",");
        for (int i = 0; i < what.length; i++) {
            double a = i * 2.2 + leg;
            Vec3 p = at.add(Math.cos(a) * (.25 + i * .5), 0, Math.sin(a) * (.25 + i * .5));
            stage.add(thing(level, Vec3.atBottomCenterOf(floor(level, BlockPos.containing(p))).with(net.minecraft.core.Direction.Axis.X, p.x).with(net.minecraft.core.Direction.Axis.Z, p.z), what[i], .62f + .1f * i, i * 37 + leg * 20));
        }
        stage.add(Stage.text(level, at.add(0, 1.7, 0), "?", 0xFFD27A, 1.6f));
        stage.add(Stage.click(level, at, 2.6f, 1.6f, p -> {
            CompoundTag t = EventsSystem.tag(s, this);
            if (EventsSystem.now(s) != this || t.getInt("trail") != leg) return;
            EventsSystem.paper(p, "events:trail_" + b.id);
            advance(s, t, p);
        }));
        stage.removeIf(Objects::isNull);
    }

    private static Entity thing(ServerLevel level, Vec3 at, String what, float scale, float yaw) {
        if (what.equals("events:sack") || what.equals("leather")) return Stage.item(level, at.add(0, scale / 2, 0), Stage.item(what.contains(":") ? what : "minecraft:" + what), scale, false);
        return Stage.block(level, at, Stage.state(what.contains(":") ? what : "minecraft:" + what), scale, yaw);
    }

    private void den(ServerLevel level, BlockPos mid, Beast b) {
        String[] what = b.den.split(",");
        RandomSource r = RandomSource.create(b.id.hashCode());
        for (int i = 0; i < 26; i++) {
            double a = i * Math.PI * 2 / 13 + r.nextDouble() * .3, far = i < 13 ? 5.6 + r.nextDouble() : 6.6 + r.nextDouble() * 1.5;
            BlockPos p = floor(level, mid.offset((int) Math.round(Math.cos(a) * far), 0, (int) Math.round(Math.sin(a) * far)));
            if (Math.abs(p.getY() - mid.getY()) > 4) continue;
            // One side stays open.
            if (i % 13 < 2) continue;
            float size = .5f + r.nextFloat() * .55f;
            stage.add(thing(level, Vec3.atBottomCenterOf(p).add(r.nextDouble() * .4 - .2, i < 13 ? 0 : .1, r.nextDouble() * .4 - .2), what[r.nextInt(what.length)], size, r.nextInt(360)));
            // Highest at the back, and a stolen lamp here and there.
            boolean back = i % 13 > 4 && i % 13 < 11;
            if (back || r.nextInt(3) == 0) stage.add(thing(level, Vec3.atBottomCenterOf(p).add(0, size, 0), what[r.nextInt(what.length)], size * .8f, r.nextInt(360)));
            if (back && i % 2 == 0) stage.add(thing(level, Vec3.atBottomCenterOf(p).add(.1, size * 1.8, 0), what[r.nextInt(what.length)], size * .6f, r.nextInt(360)));
            if (i % 4 == 2 && i < 13) {
                Vec3 at = Vec3.atBottomCenterOf(floor(level, mid.offset((int) Math.round(Math.cos(a) * 4.4), 0, (int) Math.round(Math.sin(a) * 4.4))));
                Entity lamp = Stage.block(level, at, Stage.state("minecraft:lantern"), .8f, r.nextInt(360));
                Stage.shine(lamp, 15);
                stage.add(lamp);
                paint.on(level).light(BlockPos.containing(at).above(), 12);
            }
        }
        // A bed of the best of it.
        for (int i = 0; i < 9; i++) {
            double a = i * Math.PI / 4, far = i == 8 ? 0 : 1.1;
            Entity bale = Stage.block(level, Vec3.atBottomCenterOf(mid).add(Math.cos(a) * far, -.72 + i % 3 * .03, Math.sin(a) * far), Stage.state("minecraft:hay_block"), .95f, i * 40);
            // Its foot is in the earth, where it is dark.
            Stage.shine(bale, 9);
            stage.add(bale);
        }
        paint.on(level);
        for (int x = -8; x <= 8; x++) for (int z = -8; z <= 8; z++) {
            double d = Math.hypot(x, z);
            if (d > 8) continue;
            BlockPos g = floor(level, mid.offset(x, 0, z));
            paint.tread(g);
            if (r.nextDouble() < 1.5 - d / 6) paint.ground(g, (r.nextInt(3) == 0 ? Blocks.ROOTED_DIRT : r.nextInt(3) == 0 ? Blocks.PODZOL : Blocks.COARSE_DIRT).defaultBlockState());
        }
        stage.removeIf(Objects::isNull);
        paint.show(80);
    }

    // ------------------------------------------------------------ the beast

    private void wake(ServerLevel level, BlockPos at, Beast b, MinecraftServer s) {
        WkMob m = MobSystem.spawn(level, b.mob, at);
        if (m == null) return;
        Stage.keep(m);
        m.elite(b.affix);
        m.setPersistenceRequired();
        int act = EventsSystem.act(s), players = Math.max(1, level.getPlayers(p -> p.distanceToSqr(m) < 60 * 60).size());
        // Small ones have few hits, and a name has to last for a fight.
        m.tough = Balance.enemyHealth(act, 16) / Balance.enemyHealth(m.def().act, Math.max(1, Content.num(m.json(), "hits", 5))) * (1 + .6 * (players - 1));
        m.fierce = Balance.threat(act) / Balance.threat(m.def().act);
        if (m.getAttribute(Attributes.SCALE) != null) m.getAttribute(Attributes.SCALE).setBaseValue(b.size);
        m.setHealth(m.getMaxHealth());
        m.setCustomName(Component.literal(b.name));
        m.setCustomNameVisible(true);
        m.home(at);
        beast = m;
        alone = 0;
        cooldown = 90;
        bar = new TuneBar(Component.literal(b.name), BossEvent.BossBarColor.GREEN, BossEvent.BossBarOverlay.PROGRESS, "music.miniboss");
        Fx.sound(level, m.position(), Sounds.get("sfx.elite"), 2, .8f);
        Fx.shake(level, m.position(), 30, .6f, 12);
        for (ServerPlayer p : level.getPlayers(p -> p.distanceToSqr(m) < 50 * 50)) Fx.title(p, Component.literal(b.name), Component.literal("It has noticed you"), 5, 45, 15);
        for (ServerPlayer p : level.getPlayers(p -> p.distanceToSqr(m) < 50 * 50)) StorySystem.toast(p, "tip", b.name, TIPS.get(b.id)[0], List.of());
    }

    private void chase(MinecraftServer s, ServerLevel level, CompoundTag t, Beast b) {
        List<ServerPlayer> near = level.getPlayers(p -> !p.isSpectator() && p.distanceToSqr(beast) < 56 * 56);
        // Not isAlive: one that was only unloaded is not beaten.
        if (beast.isDeadOrDying()) {
            won(s, level, b);
            return;
        }
        alone = near.isEmpty() ? alone + 1 : 0;
        if (alone > 400 || beast.isRemoved()) {
            // It goes back to sleep, and is whole again when somebody returns.
            Stage.drop(beast);
            beast = null;
            bar.removeAllPlayers();
            return;
        }
        Set.copyOf(bar.getPlayers()).stream().filter(p -> !near.contains(p)).forEach(bar::removePlayer);
        near.forEach(bar::addPlayer);
        near.forEach(p -> met.add(p.getUUID()));
        bar.setProgress(Math.clamp(beast.getHealth() / beast.getMaxHealth(), 0, 1));
        if (beast.getTarget() instanceof ServerPlayer p && --cooldown <= 0 && beast.windup().isEmpty() && beast.state() == WkMob.State.NORMAL) {
            var moves = Content.objects(MobDef.of("events:signatures").json, "attacks");
            beast.perform(moves.get(BEASTS.indexOf(b) % moves.size()), p);
            cooldown = beast.getHealth() < beast.getMaxHealth() / 2 ? 130 : 190;
        }
    }

    private void won(MinecraftServer s, ServerLevel level, Beast b) {
        CompoundTag beaten = EventsSystem.data(s).getCompound("beaten");
        beaten.putInt(b.id, beaten.getInt(b.id) + 1);
        EventsSystem.data(s).put("beaten", beaten);
        Vec3 at = beast.position();
        Fx.sphere(level, ParticleTypes.TOTEM_OF_UNDYING, at.add(0, 1.2, 0), 2.2, 90);
        Fx.sound(level, at, Sounds.get("sfx.victory"), 1.5f, 1);
        int act = EventsSystem.act(s);
        for (ServerPlayer p : level.getPlayers(p -> met.contains(p.getUUID()) && p.distanceToSqr(at) < 80 * 80)) {
            Fx.title(p, Component.literal(b.name), Component.literal("The notice can come down"), 10, 60, 20);
            Keeper k = Keeper.of(p);
            String flag = "events:beat_" + b.id;
            StorySystem.give(p, StorySystem.stack("worldkeepers:coin*" + (10 + act * 4)));
            StorySystem.give(p, Quirks.find(p, b.ns, act, 2));
            StorySystem.give(p, StorySystem.stack(TIPS.get(b.id)[1] + "*4"));
            Hooks.run(p, List.of("xp:" + (40 + act * 30)));
            Feats.earn(p, "events:named");
            if (!k.flag(flag)) {
                k.flag(flag, true);
                // Once for everybody, out of the table events:reward_hunt.
                StorySystem.give(p, Stage.item("trophy_" + b.id));
                Feats.count(p, "events:all_named", 1);
            }
            Hooks.signal(p, "events:hunt_won");
        }
        EventsSystem.cry(s, b.name.toUpperCase(Locale.ROOT) + " HAS BEEN FOUND, AND HAS BEEN SPOKEN TO. FIRMLY.", true);
        offer(s, true);
        EventsSystem.done(s);
    }

    @Override
    void clear(MinecraftServer s, CompoundTag t) {
        Beast b = beast(t);
        Stage.drop(stage);
        paint.drop();
        if (beast != null && beast.isAlive()) Stage.drop(beast);
        if (bar != null) bar.removeAllPlayers();
        // The witness goes home when nobody looks any more.
        MobSystem.remove(s, "events:" + b.witness);
        forget();
        Facts.set(s, "events:hunt", "none");
        s.getPlayerList().getPlayers().forEach(p -> Fx.send(p, Tracks.NONE));
    }

    @Override
    void forget() {
        stage.clear();
        paint.forget();
        met.clear();
        beast = null;
        if (bar != null) bar.removeAllPlayers();
        bar = null;
        staged = -1;
        told = false;
    }

    @Override
    JsonObject page(ServerPlayer p, CompoundTag t) {
        Beast b = beast(t);
        int leg = t.getInt("trail");
        long left = Math.max(1, (t.getLong("until") - EventsSystem.clock(p.server)) / EventsSystem.MINUTE);
        // Prints come first. Whoever loses them for two minutes is shown the place.
        boolean lost = leg == 0 || EventsSystem.clock(p.server) - t.getLong("since") > 2 * EventsSystem.MINUTE;
        BlockPos at = lost ? node(t, leg) : null;
        return EventsSystem.page("hunt", b.name, b.ns, "Follow its tracks and beat it. You get marks, metal of its world and a found weapon or piece of armour. The tracks stay for about " + (left > 10 ? left / 10 * 10 : left) + " minutes more.", "Effie Loud",
                leg == 0 ? EventsSystem.step("witness", "Talk to the witness beside the road, in " + (b.ns.equals("firstmark") ? "the fields outside Firstmark" : world(b.ns)), "Right click the witness and say: show me the prints.", 0, 1, at, b.ns)
                        : EventsSystem.step("follow", leg == DEN ? "Follow the prints to its den and beat it" : "Follow the prints on the ground to the next \"?\" and right click it", "Three places with a \"?\", then its den. If you lose the prints for two minutes, a marker shows the place.", leg - 1, MARKS + 1, at, b.ns));
    }

    // ------------------------------------------------------------ for the tests and the cameras

    WkMob beast() {
        return beast;
    }

    int staged() {
        return stage.size();
    }
}
