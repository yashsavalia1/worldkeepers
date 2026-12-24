package dev.worldkeepers.events;

import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.*;
import dev.worldkeepers.story.StorySystem;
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

/** A giant beast: footprints that begin near somebody, three things it left behind, and a den. */
final class Hunt extends Happening {
    /** mob: an ordinary creature of that world. mark: three little scenes of what it left, blocks apart by commas. den: what it has collected. tip: against its signature move. */
    record Beast(String ns, String mob, String affix, int color, int shape, double size, String tip, String[] mark, String den) {
        String id() {
            return ns + ":" + mob;
        }

        String name() {
            return "The Giant " + MobDef.of(id()).name.replace("Giant ", "");
        }
    }

    /** In the order of the moves in events:signatures. */
    static final List<Beast> BEASTS = List.of(
            new Beast("firstmark", "rutback", "OVERSIZED", 0x4A3020, 0, 1.7, "When it roars, copper falls from the sky. Leave the marked circles.",
                    new String[]{"oak_fence,oak_fence,raw_copper_block", "stone_brick_wall,cobblestone,moss_block", "melon,pumpkin,events:sack"}, "hay_block,raw_copper_block,events:sack,melon,oak_fence"),
            new Beast("buried_sun", "stoker", "CHILLY", 0x9AD0FF, 1, 1.35, "When it raises its arm, ice falls and slows you. Leave the marked circles.",
                    new String[]{"furnace,snow_block,snow_block", "lantern,lantern,blue_ice", "iron_block,ice,coal_block"}, "blue_ice,furnace,snow_block,coal_block,lantern"),
            new Beast("last_migration", "trunk_crab", "ELSEWHERE", 0x6A4A2A, 2, 1.8, "When it spins, it pulls you in. Run away from it, or roll.",
                    new String[]{"oak_fence,barrel,hay_block", "barrel,red_wool,oak_planks", "barrel,honeycomb_block,oak_fence"}, "barrel,oak_fence,hay_block,honeycomb_block,oak_planks"),
            new Beast("sleeping_kingdom", "big_teddy", "OVERSIZED", 0xE8D8F0, 3, 1.25, "When it raises its arms, three rings run over the floor. Jump over each one.",
                    new String[]{"white_wool,light_blue_wool,white_wool", "red_wool,yellow_wool,green_wool", "events:trophy_big_teddy,white_wool,brown_wool"}, "white_wool,light_blue_wool,pink_wool,brown_wool,yellow_wool"),
            new Beast("bone_orchard", "pickbone", "LIGHT_FINGERED", 0x20202A, 4, 1.6, "When it spins, it hits everything in front of it. Get behind it.",
                    new String[]{"gold_block,iron_block,glass", "hay_block,oak_fence,carved_pumpkin", "glass,iron_block,black_wool"}, "gold_block,iron_block,emerald_block,hay_block,black_wool"),
            new Beast("borrowed_moon", "slosh", "OVERSIZED", 0x3A8AD0, 5, 1.8, "When it ducks, it throws you back. Don't stand with a drop behind you.",
                    new String[]{"cauldron,quartz_block,blue_stained_glass", "oak_fence,oak_planks,blue_stained_glass", "oak_trapdoor,oak_fence,blue_stained_glass"}, "blue_stained_glass,oak_planks,barrel,quartz_block,prismarine"),
            new Beast("seventh_expedition", "tryhound", "ARGUMENTATIVE", 0xD8C040, 3, 1.8, "When it leans, lines appear on the floor. Stand between them.",
                    new String[]{"bone_block,brown_wool,bone_block", "hay_block,hay_block,oak_planks", "blue_wool,oak_fence,red_wool"}, "bone_block,red_wool,hay_block,barrel,oak_fence"),
            new Beast("false_heaven", "topiary_lion", "STUBBORN", 0x4A9A3A, 6, 1.7, "When it spins, it shoots leaves to all sides. Step between them, or stand behind a block.",
                    new String[]{"oak_leaves,azalea_leaves,moss_block", "iron_block,moss_block,oak_leaves", "quartz_block,quartz_block,oak_leaves"}, "oak_leaves,flowering_azalea_leaves,moss_block,quartz_block,azalea_leaves"));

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

    static Beast of(String ns) {
        return BEASTS.stream().filter(b -> b.ns.equals(ns)).findFirst().orElse(null);
    }

    private static Beast beast(CompoundTag t) {
        Beast b = of(t.getString("ns"));
        return b == null ? BEASTS.getFirst() : b;
    }

    @Override
    int pause() {
        return 2 * EventsSystem.HOUR;
    }

    /** What the plan calls this world. */
    static String world(String ns) {
        return Content.str(Design.world(ns), "name", ns);
    }

    // ------------------------------------------------------------ the trail

    @Override
    boolean start(MinecraftServer s, CompoundTag t) {
        List<ServerPlayer> all = new ArrayList<>(s.getPlayerList().getPlayers());
        Collections.shuffle(all);
        for (ServerPlayer p : all) {
            ServerLevel level = p.serverLevel();
            Beast b = p.isAlive() && !p.isSpectator() ? of(Worldkeepers.ns(level)) : null;
            List<Vec3> path = b == null ? List.of() : path(s, level, b.ns, p.blockPosition());
            if (path.size() < 20) continue;
            t.putString("ns", b.ns);
            t.putInt("trail", 1);
            t.putLong("until", EventsSystem.clock(s) + EventsSystem.HOUR);
            ListTag points = new ListTag(), at = new ListTag();
            for (Vec3 v : path) points.add(LongTag.valueOf(BlockPos.containing(v).asLong()));
            t.put("path", points);
            for (int i = 0; i < NODES; i++) at.add(LongTag.valueOf(BlockPos.containing(path.get(i * (path.size() - 1) / (NODES - 1))).asLong()));
            t.put("nodes", at);
            BlockPos first = node(t, 0);
            EventsSystem.say(s, "Hunt", b.name() + " was seen in " + world(b.ns) + ". Its footprints begin at " + first.getX() + " / " + first.getZ() + ". Follow them to its den and beat it. You get marks and " + Goods.metalName(b.ns) + ". The way is in your journal (J).", true);
            return true;
        }
        return false;
    }

    private static BlockPos node(CompoundTag t, int i) {
        ListTag l = t.getList("nodes", Tag.TAG_LONG);
        return l.isEmpty() ? BlockPos.ZERO : BlockPos.of(((LongTag) l.get(Math.min(i, l.size() - 1))).getAsLong());
    }

    /** About two hundred steps, one point every four or so: along a road that passes near this place and away from it at the end, or straight through the country. */
    static List<Vec3> path(MinecraftServer s, ServerLevel level, String ns, BlockPos from) {
        RandomSource random = level.random;
        Vec3 me = Vec3.atBottomCenterOf(from);
        for (List<Vec3> way : WorldSystem.roads(s, ns)) for (boolean back : new boolean[]{false, true}) {
            List<Vec3> road = new ArrayList<>(way);
            if (back) Collections.reverse(road);
            int near = -1;
            for (int i = 0; i < road.size(); i++) if (road.get(i).distanceToSqr(me) < 120 * 120 && (near < 0 || road.get(i).distanceToSqr(me) < road.get(near).distanceToSqr(me))) near = i;
            if (near < 0 || length(road.subList(near, road.size())) < 165) continue;
            List<Vec3> out = new ArrayList<>();
            double gone = 0;
            for (int i = near; i < road.size() && gone <= 150; i++) {
                Vec3 v = road.get(i);
                if (i > near) gone += v.distanceTo(road.get(i - 1));
                if (out.isEmpty() || out.getLast().distanceTo(v) >= 3) out.add(v);
            }
            if (out.size() < 20) continue;
            Vec3 on = out.getLast().subtract(out.get(out.size() - 6)).multiply(1, 0, 1).normalize(), end = out.getLast();
            // Wild things leave the road in the end.
            for (int side : new int[]{1, -1}) {
                List<Vec3> all = new ArrayList<>(out);
                Vec3 off = new Vec3(-on.z, 0, on.x).scale(side);
                for (int i = 1; i <= 9; i++) all.add(end.add(on.scale(i * 1.6)).add(off.scale(i * 3.4)));
                if (wild(level, all)) return all;
            }
        }
        for (int tries = 0; tries < 60; tries++) {
            double a = random.nextDouble() * Math.PI * 2, off = 10 + random.nextInt(60);
            List<Vec3> out = new ArrayList<>();
            for (int i = 0; i < 46; i++) out.add(new Vec3(from.getX() + Math.cos(a + i * .004) * (off + i * 4), from.getY(), from.getZ() + Math.sin(a + i * .004) * (off + i * 4)));
            if (wild(level, out)) return out;
        }
        return List.of();
    }

    /** Nothing to find and nothing to fight stands in a town, a dungeon or an arena. The generator is slow to answer, so it is asked last. */
    private static boolean wild(ServerLevel level, List<Vec3> path) {
        for (int i = 0; i < NODES; i++) if (WorldSystem.siteAt(level, BlockPos.containing(path.get(i * (path.size() - 1) / (NODES - 1))), i == DEN ? 14 : 2) != null) return false;
        return dry(level, path.getLast());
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
            EventsSystem.say(s, "Hunt", b.name() + " is gone. The hunt is over.", false);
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
        if (s.getTickCount() % 10 != 0) return;
        if (leg == 1 && !t.getBoolean("seen")) {
            BlockPos first = node(t, 0);
            if (level.getNearestPlayer(first.getX(), first.getY(), first.getZ(), 40, false) != null) t.putBoolean("seen", true);
        }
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
            EventsSystem.tell(p, "Hunt", leg == MARKS ? "The den is close. Follow the footprints." : "Right. Follow the footprints to the next place.");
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
        RandomSource r = RandomSource.create(b.mob.hashCode());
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
        WkMob m = Raid.guest(level, b.id(), at);
        if (m == null) return;
        m.elite(b.affix);
        int players = Math.max(1, level.getPlayers(p -> p.distanceToSqr(m) < 60 * 60).size());
        // Small ones have few hits. As an elite it lasts about as long as a miniboss of its world.
        m.tough *= 16 / Math.max(1, Content.num(m.json(), "hits", 5)) * (1 + .6 * (players - 1));
        if (m.getAttribute(Attributes.SCALE) != null) m.getAttribute(Attributes.SCALE).setBaseValue(b.size);
        m.setHealth(m.getMaxHealth());
        m.setCustomName(Component.literal(b.name()));
        m.setCustomNameVisible(true);
        m.home(at);
        beast = m;
        alone = 0;
        cooldown = 90;
        bar = new TuneBar(Component.literal(b.name()), BossEvent.BossBarColor.GREEN, BossEvent.BossBarOverlay.PROGRESS, "music.miniboss");
        Fx.sound(level, m.position(), Sounds.get("sfx.elite"), 2, .8f);
        Fx.shake(level, m.position(), 30, .6f, 12);
        for (ServerPlayer p : level.getPlayers(p -> p.distanceToSqr(m) < 50 * 50)) Fx.title(p, Component.literal(b.name()), Component.literal("It has noticed you"), 5, 45, 15);
        for (ServerPlayer p : level.getPlayers(p -> p.distanceToSqr(m) < 50 * 50)) StorySystem.toast(p, "tip", b.name(), b.tip, List.of());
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
        Vec3 at = beast.position();
        Fx.sphere(level, ParticleTypes.TOTEM_OF_UNDYING, at.add(0, 1.2, 0), 2.2, 90);
        Fx.sound(level, at, Sounds.get("sfx.victory"), 1.5f, 1);
        for (ServerPlayer p : level.getPlayers(p -> met.contains(p.getUUID()) && p.distanceToSqr(at) < 80 * 80)) {
            Fx.title(p, Component.literal(b.name()), Component.literal("Beaten"), 10, 60, 20);
            Goods.pay(p, b.ns, 1);
            Keeper k = Keeper.of(p);
            if (!k.flag("events:beat_" + b.mob)) {
                k.flag("events:beat_" + b.mob, true);
                StorySystem.give(p, Stage.item("trophy_" + b.mob));
            }
            Hooks.signal(p, "events:hunt_won");
        }
        EventsSystem.done(s);
    }

    @Override
    void clear(MinecraftServer s, CompoundTag t) {
        Stage.drop(stage);
        paint.drop();
        if (beast != null && beast.isAlive()) Stage.drop(beast);
        forget();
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
        // The marker shows the beginning of the footprints until somebody has been there.
        BlockPos at = node(t, leg == 1 && !t.getBoolean("seen") ? 0 : leg);
        return EventsSystem.page("hunt", "Hunt: " + b.name(), b.ns, "Follow its footprints in " + world(b.ns) + " and beat it. You get marks and " + Goods.metalName(b.ns) + ", and a trophy the first time. It stays for about " + (left > 10 ? left / 10 * 10 : left) + " more minutes.", "",
                EventsSystem.step("follow", leg == DEN ? "Go to its den and beat it" : "Follow the footprints to the next \"?\" and right click it", "Three places with a \"?\", then its den.", leg - 1, MARKS + 1, at, b.ns));
    }

    // ------------------------------------------------------------ for the tests and the cameras

    WkMob beast() {
        return beast;
    }

    int staged() {
        return stage.size();
    }
}
