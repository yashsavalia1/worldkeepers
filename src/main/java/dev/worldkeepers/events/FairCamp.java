package dev.worldkeepers.events;

import dev.worldkeepers.core.Fx;
import dev.worldkeepers.core.Sounds;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.story.Talks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/** The tents. All of it is display entities and painted ground: it stands while somebody is near and is nowhere otherwise. */
final class FairCamp {
    /** A lopsided waltz for an organ that plays itself. Note block pitches, -1 is a breath. */
    static final int[] TUNE = {6, 10, 13, 18, -1, 13, 15, 11, 8, 15, -1, 11, 13, 10, 6, 13, 10, -1, 8, 11, 15, 13, -1, -1,
            6, 10, 13, 18, -1, 22, 20, 18, 15, 17, -1, 20, 18, 13, 10, 13, 15, 17, 18, -1, -1, 6, -1, -1};
    private static final int[] BASS = {6, 8, 6, 3, 6, 11, 1, 6};

    private final List<Entity> all = new ArrayList<>(), wheel = new ArrayList<>();
    private final Paint paint = new Paint();
    private Vec3 middle;
    private int age;

    boolean up() {
        return !all.isEmpty();
    }

    void drop() {
        Stage.drop(all);
        paint.drop();
        wheel.clear();
    }

    void forget() {
        all.clear();
        paint.forget();
        wheel.clear();
    }

    void tick(ServerLevel level, Fair.Spot spot) {
        age++;
        Vec3 m = Vec3.atBottomCenterOf(spot.mid());
        if (age % 20 == 1) {
            boolean near = level.players().stream().anyMatch(p -> p.position().distanceTo(m) < 90);
            boolean far = level.players().stream().noneMatch(p -> p.position().distanceTo(m) < 120);
            if (!up() && near && level.isPositionEntityTicking(spot.mid())) build(level, spot);
            else if (up() && (far || all.stream().anyMatch(Entity::isRemoved))) drop();
        }
        if (up() && age % 60 == 0) paint.show(110);
        if (up() && age % 40 == 0) shoo(level, m);
        if (!up() || level.players().stream().noneMatch(p -> p.position().distanceTo(m) < 44)) return;
        if (age % 4 == 0) turn();
        // The organ takes a breather between rounds.
        if (age % 5 == 0 && age / 5 % (TUNE.length + 24) < TUNE.length) note(level, middle.add(0, 2, 0), age / 5 % (TUNE.length + 24), .55f);
        long time = level.getDayTime() % 24000;
        if (time < 12500 || time > 23200) return;
        if (age % 7 == 0) level.sendParticles(ParticleTypes.END_ROD, m.x, m.y + 4, m.z, 1, 7, 2, 7, .005);
        if (age % 90 == 0) {
            double a = level.random.nextDouble() * Math.PI * 2;
            Vec3 high = m.add(Math.cos(a) * 9, 11 + level.random.nextInt(5), Math.sin(a) * 9);
            Fx.sphere(level, level.random.nextBoolean() ? ParticleTypes.FIREWORK : ParticleTypes.WAX_ON, high, 2, 46);
            Fx.sound(level, high, Sounds.get("sfx.pop"), 1.6f, .7f + level.random.nextFloat() * .6f);
        }
    }

    /** Grazers that belong to nobody are waved out of the camp, on their own feet. */
    private static void shoo(ServerLevel level, Vec3 m) {
        for (Animal a : level.getEntitiesOfClass(Animal.class, new AABB(BlockPos.containing(m)).inflate(17, 8, 17), a -> !a.hasCustomName() && !a.isLeashed() && !a.isVehicle() && !a.isPassenger() && !(a instanceof OwnableEntity o && o.getOwnerUUID() != null))) {
            Vec3 to = m.add(a.position().subtract(m).multiply(1, 0, 1).normalize().scale(24));
            if (!level.isLoaded(BlockPos.containing(to))) continue;
            BlockPos g = Fair.ground(level, (int) Math.floor(to.x), (int) Math.floor(to.z));
            a.getNavigation().moveTo(g.getX() + .5, g.getY(), g.getZ() + .5, 1.4);
        }
    }

    static void note(ServerLevel level, Vec3 at, int step, float volume) {
        int i = step % TUNE.length;
        if (TUNE[i] >= 0) play(level, at, SoundEvents.NOTE_BLOCK_FLUTE.value(), volume, TUNE[i]);
        // One, two, three.
        if (i % 6 == 0) play(level, at, SoundEvents.NOTE_BLOCK_BASS.value(), volume, BASS[i / 6 % BASS.length]);
        else if (i % 2 == 0) play(level, at, SoundEvents.NOTE_BLOCK_CHIME.value(), volume * .35f, BASS[i / 6 % BASS.length] + 7);
    }

    private static void play(ServerLevel level, Vec3 at, SoundEvent sound, float volume, int note) {
        // The records slider turns the organ down.
        level.playSound(null, at.x, at.y, at.z, sound, SoundSource.RECORDS, volume, (float) Math.pow(2, (note - 12) / 12.0));
    }

    // ------------------------------------------------------------ building

    /** One thing of the camp with its own middle. In it x goes right, z towards the yaw. */
    private final class Frame {
        final ServerLevel level;
        final Vec3 at;
        final float yaw;

        Frame(ServerLevel level, Vec3 at, Vec3 faces) {
            this.level = level;
            this.at = at;
            yaw = (float) Math.toDegrees(Math.atan2(-(faces.x - at.x), faces.z - at.z));
        }

        Vec3 world(double x, double y, double z) {
            return at.add(new Vec3(x, y, z).yRot((float) Math.toRadians(-yaw)));
        }

        Entity box(BlockState state, double x, double y, double z, double sx, double sy, double sz, boolean bright) {
            Entity e = Stage.block(level, at, state, 1, yaw);
            if (e == null) return null;
            CompoundTag t = e.saveWithoutId(new CompoundTag()), move = t.getCompound("transformation");
            move.put("translation", floats(x - sx / 2, y, z - sz / 2));
            move.put("scale", floats(sx, sy, sz));
            t.put("transformation", move);
            if (bright) t.put("brightness", bright(15));
            e.load(t);
            all.add(e);
            return e;
        }

        Entity box(BlockState state, double x, double y, double z, double sx, double sy, double sz) {
            return box(state, x, y, z, sx, sy, sz, false);
        }

        /** The same, tipped about its near edge: by x it leans down and away, by z it rolls about its own foot. */
        Entity lean(BlockState state, double x, double y, double z, double sx, double sy, double sz, double down, double roll) {
            Entity e = box(state, x, y, z, sx, sy, sz);
            if (e == null) return null;
            CompoundTag t = e.saveWithoutId(new CompoundTag()), move = t.getCompound("transformation");
            Quaternionf q = new Quaternionf().rotateZ((float) roll).rotateX((float) down);
            Vector3f from = q.transform(new Vector3f((float) -sx / 2, 0, 0));
            move.put("translation", floats(x + from.x, y + from.y, z + from.z));
            move.put("left_rotation", floats(q.x, q.y, q.z, q.w));
            t.put("transformation", move);
            e.load(t);
            return e;
        }

        Entity thing(String id, double x, double y, double z, float scale) {
            Entity e = Stage.item(level, world(x, y, z), Stage.item(id), scale, true);
            if (e != null) {
                all.add(e);
            }
            return e;
        }

        void sign(String text, double y, double z, int rgb, float scale) {
            Entity e = Stage.text(level, world(0, y, z), text, rgb, scale);
            if (e == null) return;
            Stage.shine(e, 15);
            all.add(e);
        }

        void lantern(double x, double y, double z, double size, boolean hangs, boolean blue) {
            box((blue ? Blocks.SOUL_LANTERN : Blocks.LANTERN).defaultBlockState().setValue(LanternBlock.HANGING, hangs), x, y, z, size, size, size, true);
        }

        /** Whoever clicks the ducks or the bell means the one who keeps them. */
        void ask(String who, double x, double y, double z, float height) {
            Entity e = Stage.click(level, world(x, y, z), .9f, height, p -> {
                WkMob keeper = MobSystem.find(level, who);
                if (keeper != null && !Talks.busy(p)) Talks.open(p, who, keeper.getId());
            });
            if (e != null) all.add(e);
        }

        /** Counter, four poles, a striped roof and two lamps. */
        void stall(String name, BlockState stripe) {
            BlockState wood = Blocks.SPRUCE_PLANKS.defaultBlockState(), pole = Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState(), cream = Blocks.WHITE_WOOL.defaultBlockState();
            box(wood, 0, 0, 1.2, 2.9, .9, .5);
            box(Blocks.DARK_OAK_PLANKS.defaultBlockState(), 0, .9, 1.2, 3.1, .12, .66);
            for (int sx = -1; sx <= 1; sx += 2) {
                box(pole, sx * 1.55, 0, 1.3, .18, 2.7, .18);
                box(pole, sx * 1.55, 0, -.9, .18, 3, .18);
                lantern(sx * 1.3, 1.95, 1.5, .55, true, false);
            }
            for (int i = 0; i < 6; i++) {
                BlockState c = i % 2 == 0 ? stripe : cream;
                double x = -1.4 + i * .56;
                box(c, x, 2.82, -.45, .56, .14, 1.1);
                box(c, x, 2.68, .55, .56, .14, 1.1);
                box(c, x, 2.4, 1.55, .5, .3, .08);
            }
            sign(name, 3.35, 1.2, 0xF2E6C8, 1.1f);
        }
    }

    private static CompoundTag bright(int lamp) {
        CompoundTag b = new CompoundTag();
        b.putInt("sky", 15);
        b.putInt("block", lamp);
        return b;
    }

    private static ListTag floats(double... values) {
        ListTag l = new ListTag();
        for (double v : values) l.add(FloatTag.valueOf((float) v));
        return l;
    }

    private void build(ServerLevel level, Fair.Spot spot) {
        middle = Vec3.atBottomCenterOf(Fair.stand(level, spot, 0, 2));
        paint.on(level);
        BlockState red = Blocks.RED_WOOL.defaultBlockState(), teal = Blocks.CYAN_WOOL.defaultBlockState(), gold = Blocks.YELLOW_WOOL.defaultBlockState();
        List<Vec3> tops = new ArrayList<>();
        for (Fair.Stand st : Fair.STANDS) {
            // The roof stands around whoever keeps the stall, the counter between them and the middle.
            Vec3 at = Vec3.atBottomCenterOf(Fair.stand(level, spot, st.u(), st.w()));
            Frame f = new Frame(level, at, middle);
            tops.add(f.world(0, 3, -.9));
            for (int i = -1; i <= 1; i++) f.ask(st.who(), i, 0, 1.2, 1.1f);
            switch (st.who()) {
                case "events:tarbuck" -> {
                    f.stall("PRIZES FOR TICKETS", gold);
                    f.thing("tin_duck", -.9, 1.35, 1.2, .7f);
                    f.thing("fair_ticket", 0, 1.3, 1.2, .5f);
                    f.thing("balloon", .9, 1.6, 1.2, .8f);
                }
                case "events:wendel" -> {
                    f.stall("TIN DUCKS", red);
                    for (int i = -1; i <= 1; i++) f.ask(st.who(), i, .9, -1.1, 1.6f);
                    f.box(Blocks.DARK_OAK_PLANKS.defaultBlockState(), 0, 0, -1.1, 3, 2.3, .12);
                    for (int i = 0; i < 3; i++) {
                        f.thing("tin_duck", -.9 + i * .9, 1.5 + (i % 2) * .4, -.95, .65f);
                        f.box(Blocks.WHITE_WOOL.defaultBlockState(), -.9 + i * .9, .9, -1.02, .5, .5, .05, true);
                    }
                }
                case "events:dorrit" -> {
                    f.stall("THE STRENGTH BELL", teal);
                    f.ask(st.who(), 2.3, 0, 1.1, 5.4f);
                    f.box(Blocks.OAK_PLANKS.defaultBlockState(), 2.3, 0, .8, .3, 4.6, .15);
                    for (int i = 1; i < 9; i++) f.box((i > 6 ? Blocks.GOLD_BLOCK : Blocks.BLACK_WOOL).defaultBlockState(), 2.3, i * .5, .9, .45, .05, .05, i > 6);
                    f.box(Blocks.BELL.defaultBlockState(), 2.3, 4.6, .8, .9, .9, .9, true);
                    f.box(Blocks.IRON_BLOCK.defaultBlockState(), 2.3, .2, .95, .36, .26, .12);
                    f.box(Blocks.STRIPPED_OAK_LOG.defaultBlockState(), 2.3, 0, 1.5, .8, .3, .6);
                }
                case "events:fenn" -> {
                    f.stall("THREE TEAPOTS", teal);
                    for (int i = -1; i <= 1; i++) f.box(Blocks.DECORATED_POT.defaultBlockState(), i * .85, 1.02, 1.2, .45, .45, .45, true);
                }
                case "events:abe" -> {
                    f.stall("HAT THROW", red);
                    for (int i = -1; i <= 1; i++) f.ask(st.who(), i, .9, -1.1, 1.9f);
                    for (int i = -1; i <= 1; i++) {
                        double h = 1.5 + (i + 1) * .35;
                        f.box(Blocks.STRIPPED_OAK_LOG.defaultBlockState(), i * .9, 0, -.9, .12, h, .12);
                        f.box(Blocks.BLACK_WOOL.defaultBlockState(), i * .9, h, -.9, .55, .08, .55);
                        f.box((i == 0 ? Blocks.RED_WOOL : Blocks.BLACK_WOOL).defaultBlockState(), i * .9, h + .08, -.9, .32, .3, .32);
                    }
                }
                default -> {
                    f.stall("MRS NUTT'S THINGS", gold);
                    String[] wares = {"candy_floss", "toffee_turnip", "hot_nuts", "stall_bell", "throw_ball", "third_cup"};
                    for (int i = 0; i < wares.length; i++) f.thing(wares[i], -1.2 + i * .48, 1.3, 1.2, .45f);
                }
            }
        }
        // The way in: two tall poles, a painted board and a banner that is not quite straight.
        Frame gate = new Frame(level, Vec3.atBottomCenterOf(Fair.stand(level, spot, 0, -11)), Vec3.atBottomCenterOf(Fair.stand(level, spot, 0, -20)));
        BlockState dark = Blocks.DARK_OAK_PLANKS.defaultBlockState(), post = Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState();
        for (int sx = -1; sx <= 1; sx += 2) {
            gate.box(post, sx * 3, -.6, 0, .34, 5.9, .34);
            gate.box(dark, sx * 3, 0, 0, .6, .35, .6);
            gate.lantern(sx * 3, 5.3, 0, .9, false, false);
            gate.lantern(sx * 2.5, 2.9, .3, .6, true, false);
            for (int i = 0; i < 4; i++) gate.box((i % 2 == 0 ? red : gold), sx * (3.35 + i * .32), 4.9 - i * .12, 0, .34, .46 - i * .1, .06);
        }
        gate.box(dark, 0, 4.25, 0, 6.3, .16, .3);
        gate.box(dark, 0, 5.35, 0, 6.3, .12, .3);
        for (int i = 0; i < 6; i++) gate.box(i % 2 == 0 ? Blocks.SPRUCE_PLANKS.defaultBlockState() : dark, -2.35 + i * .94, 4.41, 0, .94, .94, .12);
        gate.sign("THE NEARLY FAIR", 4.62, .22, 0xFFD27A, 2.1f);
        gate.sign("THE NEARLY FAIR", 4.62, -.22, 0xFFD27A, 2.1f);
        for (int i = 0; i < 12; i++) gate.box(i % 2 == 0 ? red : cream(), -2.75 + i * .5, 3.75 - Math.sin(Math.PI * (i + .5) / 12) * .3, 0, .52, .5, .08);
        // Lamp posts along the path that leads in.
        List<Vec3> left = new ArrayList<>(List.of(gate.world(-3, 4.9, 0))), right = new ArrayList<>(List.of(gate.world(3, 4.9, 0)));
        for (int w = -14; w >= -20; w -= 3) for (int u = -3; u <= 3; u += 6) {
            Frame f = new Frame(level, Vec3.atBottomCenterOf(Fair.stand(level, spot, u, w)), middle);
            f.box(post, 0, -.4, 0, .2, 2.9, .2);
            f.box(dark, 0, 2.45, 0, .5, .08, .5);
            f.lantern(0, 2.53, 0, .75, false, false);
            (gate.world(-3, 0, 0).distanceTo(f.at) < gate.world(3, 0, 0).distanceTo(f.at) ? left : right).add(f.world(0, 2.4, 0));
            paint.light(BlockPos.containing(f.at).above(2), 13);
        }
        for (List<Vec3> side : List.of(left, right)) for (int i = 1; i < side.size(); i++) string(level, side.get(i - 1), side.get(i), i);
        tent(level, spot);
        // Strings of lamps from roof to roof, from the gate to both ends, and from every roof up to the tent.
        List<Vec3> ring = new ArrayList<>();
        ring.add(gate.world(-3, 4.9, 0));
        for (int i : new int[]{0, 1, 2, 5, 3, 4}) ring.add(tops.get(i));
        ring.add(gate.world(3, 4.9, 0));
        for (int i = 1; i < ring.size(); i++) string(level, ring.get(i - 1), ring.get(i), i);
        for (int i = 0; i < tops.size(); i++) string(level, middle.add(0, 8.9, 0), tops.get(i), i + 1);
        dress(level, spot);
        tread(level, spot);
        // The organ and the little wheel above it.
        Frame organ = new Frame(level, middle, gate.at);
        organ.box(dark, 0, 0, 0, 1.6, 1, 1);
        organ.box(red, 0, 1, 0, 1.7, .15, 1.1);
        for (int i = 0; i < 7; i++) organ.box(Blocks.GOLD_BLOCK.defaultBlockState(), -.6 + i * .2, 1.15, 0, .12, .3 + Math.abs(3 - i) * .12, .12, true);
        organ.box(gold, 0, 4, 0, 1.4, .2, 1.4);
        organ.lantern(0, 4.2, 0, .9, false, false);
        for (int i = 0; i < 6; i++) {
            Entity e = organ.thing(i % 2 == 0 ? "tin_duck" : "balloon", 0, 2.6, 0, .7f);
            if (e != null) wheel.add(e);
        }
        turn();
        paint.show(110);
    }

    private static BlockState cream() {
        return Blocks.WHITE_WOOL.defaultBlockState();
    }

    /** Radius and height of the canvas from the pole to the eaves: steep at the top, nearly flat at the edge. */
    private static final double[][] CANVAS = {{0, 8.1}, {1.2, 6.5}, {2.4, 5.2}, {3.6, 4.2}, {4.8, 3.5}};

    /** The big one in the middle. Its back is closed, its front is still being thought about. */
    private void tent(ServerLevel level, Fair.Spot spot) {
        BlockState red = Blocks.RED_WOOL.defaultBlockState(), post = Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState();
        Vec3 in = Vec3.atBottomCenterOf(Fair.stand(level, spot, 0, -11)).subtract(middle).multiply(1, 0, 1).normalize();
        for (int i = 0; i < 12; i++) {
            Vec3 out = in.yRot((float) (i * Math.PI / 6 + Math.PI / 12));
            Frame f = new Frame(level, middle, middle.add(out.scale(10)));
            BlockState c = i % 2 == 0 ? red : cream();
            for (int k = 1; k < CANVAS.length; k++) {
                double r = CANVAS[k - 1][0], y = CANVAS[k - 1][1], dr = CANVAS[k][0] - r, dy = y - CANVAS[k][1];
                f.lean(c, 0, y, r, CANVAS[k][0] * .54, .07, Math.hypot(dr, dy) + .05, Math.atan2(dy, dr), 0);
            }
            // The scalloped edge.
            for (int k = -1; k <= 1; k++) f.box(k == 0 ? Blocks.YELLOW_WOOL.defaultBlockState() : c, k * .84, 3.02 - (k == 0 ? .14 : 0), 4.78, .84, .5 + (k == 0 ? .14 : 0), .07);
            if (i % 2 == 0) f.box(post, 1.25, -.5, 4.66, .2, 4.05, .2);
            // The sides at the back hang down to the ground.
            if (i >= 4 && i <= 7) for (int k = -1; k <= 1; k++) for (int h = 0; h < 3; h++) f.box(k == 0 ? c : i % 2 == 0 ? cream() : red, k * .84, -.1 + h * 1.05, 4.6, .84, 1.05, .06);
            if (i % 3 == 0) f.lantern(0, 2.7, 3.6, .6, true, false);
        }
        Frame pole = new Frame(level, middle, middle.add(in));
        pole.box(post, 0, 1.1, 0, .22, 7.9, .22);
        for (int i = 0; i < 4; i++) pole.box(i % 2 == 0 ? red : Blocks.YELLOW_WOOL.defaultBlockState(), .28 + i * .34, 8.45 + i * .03, 0, .34, .5 - i * .1, .05);
    }

    /** What stands about: a wagon, bales to sit on, crates, barrels and a few things nobody has unpacked. */
    private void dress(ServerLevel level, Fair.Spot spot) {
        BlockState dark = Blocks.DARK_OAK_PLANKS.defaultBlockState(), red = Blocks.RED_WOOL.defaultBlockState();
        Frame w = new Frame(level, Vec3.atBottomCenterOf(Fair.stand(level, spot, 7, -6)), middle);
        for (int i = 0; i < 4; i++) w.box(i % 2 == 0 ? Blocks.GREEN_TERRACOTTA.defaultBlockState() : dark, -1.2 + i * .8, .75, 0, .8, 1.7, 1.7);
        w.box(dark, 0, .6, 0, 3.6, .16, 1.9);
        for (int i = 0; i < 4; i++) w.box(i % 2 == 0 ? red : cream(), -1.35 + i * .9, 2.45, 0, .9, .22, 2.2);
        w.box(Blocks.YELLOW_WOOL.defaultBlockState(), 0, 2.67, 0, 3.2, .14, 1.4);
        w.box(Blocks.OCHRE_FROGLIGHT.defaultBlockState(), .4, 1.35, .82, .7, .6, .1, true);
        for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) for (int k = 0; k < 4; k++) {
            // Four crossed spokes read as a wheel from any distance.
            Entity e = w.box(Blocks.STRIPPED_OAK_LOG.defaultBlockState(), sx * 1.1, .55, sz * 1.02, .14, 1.1, .08);
            if (e == null) continue;
            CompoundTag t = e.saveWithoutId(new CompoundTag()), move = t.getCompound("transformation");
            Quaternionf q = new Quaternionf().rotateZ((float) (k * Math.PI / 4));
            Vector3f from = q.transform(new Vector3f(-.07f, -.55f, 0));
            move.put("translation", floats(sx * 1.1 + from.x, .55 + from.y, sz * 1.02));
            move.put("left_rotation", floats(q.x, q.y, q.z, q.w));
            t.put("transformation", move);
            e.load(t);
        }
        w.sign("TOFFEE, SOON", 2.95, 1.1, 0xF2E6C8, .9f);
        BlockState hay = Blocks.HAY_BLOCK.defaultBlockState(), barrel = Blocks.BARREL.defaultBlockState(), crate = Blocks.COMPOSTER.defaultBlockState();
        int[][] at = {{-3, -8}, {3, -8}, {-9, -2}, {-9, 6}, {-3, 11}, {4, 11}, {9, 6}, {9, -2}, {-5, -9}};
        for (int i = 0; i < at.length; i++) {
            Frame f = new Frame(level, Vec3.atBottomCenterOf(Fair.stand(level, spot, at[i][0], at[i][1])), middle);
            f.box(i % 3 == 0 ? barrel : hay, -.3, 0, 0, .85, .85, .85);
            f.box(i % 3 == 1 ? barrel : i % 3 == 2 ? crate : hay, .6, 0, .15, .7, .7, .7);
            if (i % 2 == 0) f.box(hay, .1, .85, -.05, .6, .6, .6);
            else f.lantern(-.3, .85, 0, .7, false, false);
            // A pole with pennants behind every heap.
            f.box(Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState(), 0, -.3, -.7, .14, 4.1, .14);
            for (int k = 0; k < 3; k++) f.box(k % 2 == 0 ? red : Blocks.CYAN_WOOL.defaultBlockState(), .24 + k * .3, 3.35 + k * .03, -.7, .3, .42 - k * .1, .05);
            if (i % 3 == 2) f.thing("balloon", .4, 2.1, 0, .8f);
        }
        // Bales in half a ring before the organ.
        for (int i = -2; i <= 2; i++) if (i != 0) {
            Vec3 way = Vec3.atBottomCenterOf(Fair.stand(level, spot, 0, -11)).subtract(middle).multiply(1, 0, 1).normalize().yRot(i * .55f);
            Frame f = new Frame(level, middle.add(way.scale(3.5)), middle);
            f.box(hay, 0, 0, 0, 1.3, .5, .55);
        }
    }

    /** A meadow after a hundred boots, and light where the lamps are. */
    private void tread(ServerLevel level, Fair.Spot spot) {
        RandomSource r = RandomSource.create(spot.mid().asLong());
        BlockState[] worn = {Blocks.COARSE_DIRT.defaultBlockState(), Blocks.PACKED_MUD.defaultBlockState(), Blocks.ROOTED_DIRT.defaultBlockState(), Blocks.COARSE_DIRT.defaultBlockState()};
        for (int u = -13; u <= 13; u++) for (int w = -21; w <= 15; w++) {
            double d = Math.hypot(u, w - 2);
            boolean way = w < -7 && Math.abs(u) <= 2;
            if (d > 13 && !way) continue;
            BlockPos g = Fair.stand(level, spot, u, w);
            paint.tread(g);
            double bare = way ? Math.abs(u) < 2 ? .95 : .45 : d < 5 ? 1 : d < 8.6 ? .85 : Math.max(0, .7 - (d - 8.6) * .16);
            if (r.nextDouble() < bare) paint.ground(g, d < 4.6 ? r.nextInt(3) == 0 ? Blocks.HAY_BLOCK.defaultBlockState() : Blocks.PACKED_MUD.defaultBlockState() : worn[r.nextInt(worn.length)]);
        }
        for (Fair.Stand st : Fair.STANDS) paint.light(Fair.stand(level, spot, st.u(), st.w()).above(2), 14);
        for (int[] l : new int[][]{{0, 2}, {-4, -2}, {4, -2}, {-4, 6}, {4, 6}, {0, -5}, {0, -11}, {7, -6}}) paint.light(Fair.stand(level, spot, l[0], l[1]).above(3), 15);
    }

    private void string(ServerLevel level, Vec3 a, Vec3 b, int n) {
        int steps = (int) Math.ceil(a.distanceTo(b) / .9);
        Vec3 flat = b.subtract(a).multiply(1, 0, 1);
        for (int i = 1; i < steps; i++) {
            double k = i / (double) steps, sag = Math.sin(Math.PI * k) * .8;
            Vec3 at = a.lerp(b, k).add(0, -sag, 0);
            Frame f = new Frame(level, at, at.add(flat));
            double drop = (b.y - a.y) / steps - Math.cos(Math.PI * k) * .8 * Math.PI / steps;
            f.lean(Blocks.BLACK_WOOL.defaultBlockState(), 0, .28 - drop / 2, -flat.length() / steps / 2, .04, .04, Math.hypot(flat.length() / steps, drop) + .03, -Math.atan2(drop, flat.length() / steps), 0);
            if (i % 2 == 0) {
                BlockState cloth = switch ((i / 2 + n) % 4) {
                    case 0 -> Blocks.RED_WOOL.defaultBlockState();
                    case 1 -> Blocks.YELLOW_WOOL.defaultBlockState();
                    case 2 -> Blocks.CYAN_WOOL.defaultBlockState();
                    default -> cream();
                };
                // Along the line, stepped to a point.
                f.box(cloth, 0, .02, 0, .03, .26, .46);
                f.box(cloth, 0, -.16, 0, .03, .18, .24);
                continue;
            }
            BlockState glow = switch ((i / 2 + n) % 4) {
                case 0 -> Blocks.OCHRE_FROGLIGHT.defaultBlockState();
                case 1 -> Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState();
                case 2 -> Blocks.VERDANT_FROGLIGHT.defaultBlockState();
                default -> null;
            };
            if (glow == null) f.lantern(0, -.2, 0, .5, true, false);
            else f.box(glow, 0, .02, 0, .22, .28, .22, true);
        }
    }

    private void turn() {
        for (int i = 0; i < wheel.size(); i++) {
            double a = age * .025 + i * Math.PI * 2 / wheel.size();
            Stage.move(wheel.get(i), middle.add(Math.cos(a) * 1.5, 2.7 + Math.sin(age * .09 + i * 2) * .18, Math.sin(a) * 1.5));
        }
    }
}
