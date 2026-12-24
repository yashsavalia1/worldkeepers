package dev.worldkeepers.worlds;

import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.combat.Vis;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.core.Fx;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.core.Sched;
import dev.worldkeepers.core.Sounds;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.ui.Feats;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.*;
import java.util.function.BiPredicate;

import static dev.worldkeepers.worlds.EmptyThrone.*;

/** What happens to the seat of the great chair: the Draft draws other worlds on it, and every ending leaves its own picture. */
public final class EmptyThroneExtra {
    private static final String DRAWN = "empty_throne:drawn";
    private static final int R = 30;
    /** Per phase: a world for the western half, one for the eastern half. World, two floors, what stands at the rim. */
    private static final String[][] LANDS = {
            {"buried_sun", "minecraft:smooth_basalt", "minecraft:orange_terracotta", "minecraft:polished_basalt"}, {"borrowed_moon", "minecraft:light_blue_terracotta", "minecraft:prismarine_bricks", "minecraft:dark_prismarine"},
            {"sleeping_kingdom", "minecraft:purple_terracotta", "minecraft:mossy_cobblestone", "minecraft:purpur_pillar"}, {"bone_orchard", "minecraft:moss_block", "minecraft:rooted_dirt", "minecraft:bone_block"},
            {"last_migration", "minecraft:packed_mud", "minecraft:coarse_dirt", "minecraft:oak_log"}, {"seventh_expedition", "minecraft:snow_block", "minecraft:spruce_planks", "minecraft:spruce_log"}};

    private EmptyThroneExtra() {}

    private static BlockState state(String id) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id.contains(":") ? id : "empty_throne:" + id)).defaultBlockState();
    }

    private static BlockPos seat(MinecraftServer s) {
        BlockPos p = point(s, "the_chair");
        return p == null ? null : p.north(2);
    }

    interface Paint { BlockState at(int x, int z, double r); }

    /** Repaints the round floor from the middle outwards, one ring a tick. Never touches what the chair stands on, nor anything a player built on top. */
    private static void floor(ServerLevel l, BlockPos c, int delay, Paint paint) {
        for (int ring = 2; ring <= R; ring++) {
            int q = ring;
            Sched.in(delay + ring, () -> {
                for (int x = -q; x <= q; x++) for (int z = -q; z <= q; z++) {
                    double r = Math.hypot(x, z);
                    if (r < q - .5 || r >= q + .5) continue;
                    BlockPos at = c.offset(x, -1, z);
                    BlockState to = paint.at(x, z, r);
                    if (to != null && l.isLoaded(at) && !l.getBlockState(at).isAir()) l.setBlock(at, to, 2);
                }
            });
        }
    }

    /** Puts something into empty air only, or takes exactly that away again. */
    private static void prop(ServerLevel l, BlockPos at, BlockState what, boolean away) {
        if (away ? l.getBlockState(at).is(what.getBlock()) : l.getBlockState(at).isAir()) l.setBlock(at, away ? Blocks.AIR.defaultBlockState() : what, 3);
    }

    private static BlockState paper(int x, int z, double r) {
        long d = Math.round(r);
        return state(d == 11 || d == 21 || (x == 0 || z == 0) && r > 11 ? "chalk_line" : "margin_paper");
    }

    private static void rim(ServerLevel l, BlockPos c, int stage, boolean away) {
        for (int side = 0; side < 2; side++) {
            String[] land = LANDS[stage * 2 + side];
            String how = Facts.get(l.getServer(), land[0] + ":resolution");
            BlockState top = switch (how) {
                case "keep" -> state("hall_light");
                case "free" -> Blocks.CAMPFIRE.defaultBlockState();
                case "share" -> Blocks.SHROOMLIGHT.defaultBlockState();
                default -> null;
            };
            if (top == null) continue;   // a world nobody went to stays an empty sheet
            for (int i = 0; i < 6; i++) {
                double a = Math.toRadians((side == 0 ? 105 : -75) + i * 30);
                BlockPos foot = c.offset((int) Math.round(Math.cos(a) * 28), 0, (int) Math.round(Math.sin(a) * 28));
                int h = 4 + i * 5 % 6;
                for (int y = 0; y < h; y++) prop(l, foot.above(y), state(land[3]), away);
                prop(l, foot.above(h), top, away);
            }
        }
    }

    /** stage 0 to 2: a pair of worlds. 3: a blueprint. 4 and 5: the second and third page of the beginning. -1: the empty sheet again. */
    public static void redraw(ServerLevel l, int stage) {
        MinecraftServer s = l.getServer();
        BlockPos c = seat(s);
        if (c == null) return;
        String old = Facts.get(s, DRAWN);
        if (old.matches("[0-2]")) rim(l, c, Integer.parseInt(old), true);
        Facts.set(s, DRAWN, stage < 0 ? null : String.valueOf(stage));
        l.playSound(null, c, SoundEvents.BOOK_PAGE_TURN, SoundSource.HOSTILE, 4, .6f);
        if (stage < 0) {
            floor(l, c, 0, EmptyThroneExtra::paper);
            return;
        }
        if (stage >= 3) {
            floor(l, c, 0, (x, z, r) -> {
                boolean row = Math.floorMod(z, 5) == 0, column = Math.floorMod(x, 5) == 0;
                return stage == 3 ? row || column ? state("chalk_line") : Blocks.BLUE_TERRACOTTA.defaultBlockState() : row || column && stage == 5 ? Blocks.LIGHT_BLUE_TERRACOTTA.defaultBlockState() : state("margin_paper");
            });
            if (stage == 3) l.getPlayers(p -> p.blockPosition().closerThan(c, 60)).forEach(p -> Fx.title(p, Component.literal("Four lamps to light"), Component.literal("Stand beside your friends, that is faster. Step into the red line when it shows"), 5, 110, 15));
            return;
        }
        String[] west = LANDS[stage * 2], east = LANDS[stage * 2 + 1];
        floor(l, c, 0, (x, z, r) -> {
            String[] land = x < 0 ? west : east;
            if (x == 0 || r > R - 1) return state("chalk_line");
            if (Facts.get(s, land[0] + ":resolution").equals(Facts.UNKNOWN)) return paper(x, z, r);
            return state(land[Math.floorMod(x * 7 + z * 13 + x * z, 5) < 2 ? 2 : 1]);
        });
        Sched.in(R, () -> rim(l, c, stage, false));
        String names = Content.str(Content.world(west[0]), "name", "") + "  |  " + Content.str(Content.world(east[0]), "name", "");
        l.getPlayers(p -> p.blockPosition().closerThan(c, 60)).forEach(p -> Fx.title(p, Component.literal("Beat both figures"), Component.literal("The Draft cannot be hurt while they stand.  " + names), 5, 90, 15));
    }

    /** A fight that broke off must not leave another world lying on the seat. */
    static void tidy(ServerLevel l, boolean fighting) {
        if (!fighting && Facts.get(l.getServer(), DRAWN).matches("[0-5]")) redraw(l, -1);
    }

    // --- the last fight -----------------------------------------------------------------------------------------------

    /** Phases of the First Draft: three pages, then it comes apart, then the last four lamps, then it is time to let go. */
    public static final int APART = 3, LAMPS = 4, LAST = 5;
    private static final String DIM = "empty_throne:dim";
    /** The lamps that no figure stands for. Friends light them. */
    private static final String[] FOUR = {"museum", "workshop", "false_heaven", "firstmark"};
    private static final int FULL = 320;
    private static final Set<String> CLEAR = Set.of("slam", "lines", "rain", "shoot", "cone", "charge");
    private static final Set<String> BACK = new HashSet<>();
    private static final boolean[] OUT = new boolean[10];
    private static final int[] work = new int[4], rubbed = new int[4];
    private static boolean looked;
    private static int aim = -1, aiming, quoted;
    private static WkMob drawer;
    private static BlockPos middle;

    /** How much of its health is left when pair n comes out. 3: after all of them. */
    public static float left(int pair) {
        return .78f - .15f * pair;
    }

    public static int lit() {
        return (int) Arrays.stream(work).filter(w -> w >= FULL).count();
    }

    /** For one attack it is a boss that somebody here has beaten, with that boss's own words. The early ones on the first page. */
    static void quote(WkMob m, LivingEntity t, ServerLevel l) {
        Set<String> beaten = new TreeSet<>();
        for (ServerPlayer p : players(l, m.position(), 60)) beaten.addAll(Keeper.of(p).sub("bosses").getAllKeys());
        beaten.removeIf(b -> b.startsWith("empty_throne:") || moves(b).isEmpty());
        if (beaten.isEmpty()) beaten.addAll(List.of("firstmark:lost_mile", "buried_sun:molten_behemoth", "borrowed_moon:borrower", "bone_orchard:sexton", "false_heaven:iron_frame"));
        List<String> page = beaten.stream().filter(b -> m.phase() > 2 || Math.max(1, Content.integer(Content.get("mobs", b), "act", 1)) == m.phase() + 1).toList();
        if (page.isEmpty()) page = List.copyOf(beaten);
        int now = ++quoted;
        String who = page.get(now % page.size());
        List<JsonObject> moves = moves(who);
        JsonObject move = moves.get(m.getRandom().nextInt(moves.size())).deepCopy();
        move.remove("gauge");   // the bar of that boss's own world
        m.look(who);
        Fx.sphere(l, dust(0xF4F1E8, 1.6f), m.position().add(0, 2, 0), 2.4, 60);
        Fx.popup(l, m.getEyePosition().add(0, 1.4, 0), Content.str(Content.get("mobs", who), "name", "").toUpperCase(), 0xF4F1E8, 1.5f);
        Sched.in(1, () -> {   // its own attack has to end first
            if (m.isAlive() && m.state() == WkMob.State.NORMAL) m.perform(move, t);
        });
        Sched.in(Content.integer(move, "windup", 20) + 50, () -> {
            if (quoted == now) m.look(null);
        });
    }

    private static List<JsonObject> moves(String boss) {
        JsonObject j = Content.get("mobs", boss);
        List<JsonObject> out = new ArrayList<>();
        if (j != null) for (JsonObject p : Content.objects(j, "phases")) for (JsonObject a : Content.objects(p, "attacks")) if (CLEAR.contains(Content.str(a, "kind", ""))) out.add(a);
        return out;
    }

    /** It takes the light of all ten to draw with. */
    static void dusk() {
        BACK.clear();
    }

    static void lamp(String world, boolean lit) {
        if (lit) BACK.add(world);
        else BACK.remove(world);
    }

    /** A figure has fallen, and its world has its lamp back. */
    static void back(ServerLevel l, BlockPos den, String world) {
        lamp(world, true);
        l.playSound(null, den, SoundEvents.BELL_RESONATE, SoundSource.HOSTILE, 3, 1.2f);
        for (ServerPlayer p : players(l, den.getCenter(), 60)) bar(p, Content.str(Content.world(world), "name", world) + " has its lamp back", 0xFFD98A);
    }

    /** Once a second in the hall: pages on the floor, and the ten lamps in the sky as the fight wants them, one at a time. */
    static void sky(ServerLevel l, WkMob d) {
        MinecraftServer s = l.getServer();
        int phase = d == null || d.state() == WkMob.State.SLEEP ? -1 : d.phase();
        if ((phase == 1 || phase == 2) && !Facts.get(s, DRAWN).equals(String.valueOf(phase + 3))) redraw(l, phase + 3);
        if (!looked) {   // after a crash they may still be out
            looked = true;
            Arrays.fill(OUT, !Facts.get(s, DIM).equals(Facts.UNKNOWN));
        }
        for (int i = 0; i < 10; i++) {
            boolean out = (phase == APART || phase == LAMPS) && !BACK.contains(EmptyThrone.LAMPS.get(i));
            BlockPos globe = point(s, "sky_lamp_" + i);
            if (OUT[i] == out || globe == null || !l.isLoaded(globe.offset(-15, 0, -15)) || !l.isLoaded(globe.offset(15, 0, 15)) || !l.isLoaded(globe.offset(-15, 0, 15)) || !l.isLoaded(globe.offset(15, 0, -15))) continue;
            OUT[i] = out;
            boolean any = false;
            for (boolean o : OUT) any |= o;
            Facts.set(s, DIM, any ? "yes" : null);
            Block[][] twins = {{Blocks.SHROOMLIGHT, state("cold_hearthstone").getBlock()}, {state("hall_light").getBlock(), state("hall_light_out").getBlock()}};
            for (BlockPos b : BlockPos.betweenClosed(globe.offset(-15, 3, -15), globe.offset(15, 27, 15))) for (Block[] t : twins) if (l.getBlockState(b).is(t[out ? 0 : 1])) {
                l.setBlock(b, t[out ? 1 : 0].defaultBlockState(), 2);
                break;
            }
            l.playSound(null, globe.getX(), point(s, "the_chair").getY(), globe.getZ() + 30, out ? SoundEvents.CANDLE_EXTINGUISH : SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 4, out ? .6f : 1.2f);
            return;
        }
    }

    static void lampsOut(WkMob m, BlockPos den) {
        drawer = m;
        middle = den;
        Arrays.fill(work, 0);
        Arrays.fill(rubbed, 0);
        aim = -1;
        for (String w : FOUR) lamp(w, false);
    }

    /** Somebody fell: what is being lit just now is half done again. */
    static void slip() {
        for (int i = 0; i < 4; i++) if (work[i] < FULL) work[i] /= 2;
    }

    private static BlockPos corner(int i) {
        return middle.offset(i % 2 == 0 ? -13 : 13, 0, i < 2 ? 11 : -11);
    }

    private static WkMob friend(ServerLevel l, int i) {
        List<String> all = Worldkeepers.ns(l).equals("empty_throne") ? guests(l.getServer()) : List.of();
        return i < all.size() ? MobSystem.find(l, "empty_throne:" + all.get(i)) : null;
    }

    private static void send(ServerLevel l, int i, BlockPos to) {
        WkMob f = friend(l, i);
        if (f == null || to == null || f.blockPosition().closerThan(to, 3)) return;
        l.sendParticles(ParticleTypes.POOF, f.getX(), f.getY() + 1, f.getZ(), 10, .3, .5, .3, .02);
        MobSystem.place(l, f.contentId(), to);
    }

    /** Four times a second: friends light the last four lamps, two at a time, and the Draft crosses out what they do unless somebody stands in its way. */
    static void night() {
        WkMob m = drawer;
        if (m == null) return;
        ServerLevel l = (ServerLevel) m.level();
        if (!m.isAlive() || m.phase() == LAST || m.state() == WkMob.State.SLEEP) {
            Worldkeepers.LOG.info("First Draft: {} of 4 lamps lit after {} s", lit(), m.tickCount / 20);
            drawer = null;
            m.removeEffect(MobEffects.DAMAGE_RESISTANCE);
            for (int i = 0; i < 4; i++) send(l, i, point(l.getServer(), "witness_" + (i + 2)));
            return;
        }
        if (m.phase() != LAMPS || m.state() == WkMob.State.SIT) return;
        int dark = 4 - lit(), busy = 0;
        if (dark > 0) m.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 15, dark == 4 ? 2 : dark > 1 ? 1 : 0, true, false));
        boolean ours = Worldkeepers.ns(l).equals("empty_throne");
        for (int i = 0; i < 4 && busy < 2; i++) {
            if (work[i] >= FULL) continue;
            busy++;
            BlockPos at = corner(i);
            Vec3 v = Vec3.atBottomCenterOf(at);
            if (work[i] == 0 && ours) {
                for (int y = 0; y < 3; y++) Chalk.of(l).draw(l, at.offset(0, y, -1), state(y < 2 ? "gilt_moulding" : "hall_light_out"), 12000);
                send(l, i, at);
            }
            WkMob f = friend(l, i);
            work[i] += f == null ? 5 : 10;
            if (!players(l, v, 3.5).isEmpty()) work[i] += 10;
            Fx.ring(l, dust(0xFFD98A, 1.5f), v.add(0, .2, 0), 2.6, 4 + work[i] * 26 / FULL);
            if (aim < 0 && rubbed[i] < 2 && work[i] > FULL / 2 && work[i] < FULL * .8 && m.getRandom().nextInt(4) == 0) {
                aim = i;
                aiming = 0;
                Fx.popup(l, v.add(0, 2.6, 0), "CROSSED OUT? STAND IN THE WAY!", 0xE0503C, 1.5f);
            }
            if (work[i] < FULL) continue;
            if (aim == i) aim = -1;
            lamp(FOUR[i], true);
            if (ours) {
                Chalk.of(l).swap(l, at.above(2).north(), state("hall_light"), 12000);
                boolean east = i % 2 == 1, south = i < 2;
                floor(l, seat(l.getServer()), 0, (x, z, r) -> x >= 0 == east && z >= -2 == south ? paper(x, z, r) : null);
            }
            Fx.popup(l, v.add(0, 3, 0), "LIGHT!", 0xFFD98A, 2);
            Fx.sphere(l, ParticleTypes.END_ROD, v.add(0, 2.5, 0), 1.5, 40);
            back(l, middle, FOUR[i]);
            m.stagger(90);
            if (f != null) f.say(new String[]{"There. Now one can see what one is doing.", "It burns! I hardly helped.", "That is how it used to look up here.", "The last one! Now you."}[lit() - 1]);
        }
        if (aim < 0) return;
        Vec3 from = m.getEyePosition(), to = Vec3.atBottomCenterOf(corner(aim)).add(0, 1, 0), way = to.subtract(from);
        Fx.line(l, dust(0xE0503C, 1.6f), from, to, .5);
        if ((aiming += 5) < 45) return;
        ServerPlayer brave = players(l, m.position(), 40).stream().filter(p -> {
            double k = Math.clamp(p.position().subtract(from).multiply(1, 0, 1).dot(way.multiply(1, 0, 1)) / Math.max(1, way.horizontalDistanceSqr()), 0, 1);
            return p.position().subtract(from.add(way.scale(k))).horizontalDistance() < 1.8;
        }).findFirst().orElse(null);
        rubbed[aim]++;
        if (brave != null) {
            Fx.popup(l, brave.getEyePosition().add(0, .6, 0), "NOT THIS ONE!", 0x9FC07F, 1.7f);
            m.stagger(90);
        } else {
            work[aim] = 1;
            WkMob f = friend(l, aim);
            if (f != null) f.say("Hey! I nearly had it.");
        }
        aim = -1;
    }

    // --- the stair ----------------------------------------------------------------------------------------------------

    private static final Map<UUID, Long> RACE = new HashMap<>();
    private static final Map<UUID, Integer> TOLD = new HashMap<>();
    private static final int[] STEPS = {200, 140, 100};
    private static final String[] COMMENT = {"Maud: And they are off. Mind the carpet.", "Maud: Fifty-six up. The easy part.", "Maud: Coats on your left. Do not stop to try one on.", "Maud: Past the roses! I can hardly see them. The hat is still on."};
    private static final String[] FRIENDS = {"They would not let me carry anything heavy. I brought soup!", "It throws the drafts it does not like. Do not take it personally. Jump!", "One more flight! I counted! I lost count!"};

    /** Every tick for everybody in this realm. */
    static void tick(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        MinecraftServer s = p.server;
        BlockPos c = seat(s), foot = point(s, "margin_gate"), crown = point(s, "crown");
        if (c == null || foot == null || crown == null || p.isSpectator()) return;
        race(p, l, c, foot, crown);
        var own = Keeper.of(p).sub("steps");
        if (!own.getBoolean("looked") && Math.abs(p.getX() - foot.getX()) < 14 && p.getZ() - foot.getZ() > 60 && p.getZ() - foot.getZ() < 104) {   // the first look is up
            own.putBoolean("looked", true);
            Sched.in(2, () -> {
                if (p.serverLevel() == l && p.isAlive() && !p.hasDisconnected()) p.teleportTo(l, p.getX(), p.getY(), p.getZ(), 180, -18);
            });
        }
        double down = p.getZ() - (c.getZ() + 40), across = Math.abs(p.getX() - c.getX());   // the stair lies south of the chair
        boolean climbing = across < 16 && down > -2 && p.getZ() < foot.getZ() + 1 && p.getY() > foot.getY() + 1;
        if (climbing && Facts.get(s, "empty_throne:third_court").equals("yes") && !Facts.get(s, "empty_throne:draft").matches("held|seen") && !Facts.get(s, "empty_throne:loose").equals("yes") && Facts.get(s, "empty_throne:ending").equals(Facts.UNKNOWN)) storm(p, l, c, foot);
        if (p.tickCount % 20 != 0) return;
        if (p.isCrouching() && p.blockPosition().closerThan(crown, 14)) {
            Feats.earn(p, "empty_throne:wave");
            BlockPos queue = point(s, "forecourt_fountain");
            if (queue != null && p.tickCount % 60 == 0) l.sendParticles(p, ParticleTypes.HAPPY_VILLAGER, true, queue.getX() + 40, queue.getY() + 3, queue.getZ(), 120, 16, 1, 16, 0);
            Fx.popup(l, p.getEyePosition().add(p.getLookAngle().scale(4)), "(210 hats go up)", 0xFFF3CF, 1.2f);
        }
        BlockPos nest = point(s, "nest"), coats = point(s, "coat_gallery");
        if (nest != null && p.blockPosition().closerThan(nest, 5)) Feats.earn(p, "empty_throne:nest");
        if (coats != null && p.isCrouching() && Math.abs(p.getX() - coats.getX() + 46) < 6 && Math.abs(p.getY() - coats.getY()) < 3 && Math.abs(p.getZ() - coats.getZ()) < 8 && !Feats.has(p, "empty_throne:twelfth_coat")) {
            Feats.earn(p, "empty_throne:twelfth_coat");
            p.sendSystemMessage(Component.literal("One coat is not from the Household. It is a grey overall that smells of floor polish. In the pocket there is a card: MUSEUM OF TOMORROW, NIGHT SHIFT. Stamped in every evening, never once stamped out. It is still warm.").withStyle(ChatFormatting.GRAY));
        }
    }

    private static void race(ServerPlayer p, ServerLevel l, BlockPos c, BlockPos foot, BlockPos crown) {
        long now = l.getGameTime();
        if (p.blockPosition().closerThan(foot, 5)) {
            if (RACE.put(p.getUUID(), now) == null) p.displayClientMessage(Component.literal("The Thousand Steps: up the stair, into the western post, and up to the crown. The clock runs when you do.").withStyle(ChatFormatting.GOLD), false);
            TOLD.put(p.getUUID(), 0);
            return;
        }
        Long from = RACE.get(p.getUUID());
        if (from == null) return;
        double t = (now - from) / 20.;
        if (t > 600 || !inHall(p)) {
            RACE.remove(p.getUUID());
            return;
        }
        int[] marks = {foot.getY() + 6, c.getY(), c.getY() + 49, c.getY() + 103};
        int told = TOLD.getOrDefault(p.getUUID(), 0);
        if (told < 4 && p.getY() >= marks[told]) {
            p.displayClientMessage(Component.literal(COMMENT[told]).withStyle(ChatFormatting.YELLOW), false);
            TOLD.put(p.getUUID(), told + 1);
        }
        if (now % 10 == 0 && told > 0) p.displayClientMessage(Component.literal(String.format(Locale.ROOT, "%.0f s", t)), true);
        if (p.getY() < crown.getY() - 1 || !p.blockPosition().closerThan(crown, 16) || told < 3) return;
        RACE.remove(p.getUUID());
        boolean best = Feats.record(p, "empty_throne:steps", t);
        Feats.earn(p, "empty_throne:thousand_steps");
        if (t < 100) Feats.earn(p, "empty_throne:steps_fast");
        Fx.title(p, Component.literal(String.format(Locale.ROOT, "%.1f seconds", t)), Component.literal(best ? "Maud: That is the fastest anybody has gone up. Most were carried." : "Maud: Very respectable. Do sit down."), 5, 70, 20);
        for (int i = 0; i < 24; i++) l.sendParticles(ParticleTypes.FIREWORK, crown.getX(), crown.getY() + 3 + i % 5, crown.getZ(), 4, 5, 2, 5, .1);
        var own = Keeper.of(p).sub("steps");
        for (int i = 0; i < STEPS.length; i++) if (t <= STEPS[i] && !own.getBoolean("won" + i)) {
            own.putBoolean("won" + i, true);
            for (String what : new String[][]{{"gilt_lead:8", "gate_loaf:3"}, {"livery_cloth:8", "coronation_cake:1"}, {"seal_of_office:1", "gilt_lead:12"}}[i]) {
                String[] w = what.split(":");
                dev.worldkeepers.story.StorySystem.give(p, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("empty_throne", w[0])), Integer.parseInt(w[1])));
            }
        }
    }

    /** The way up to the last fight: rolled-up drafts come down the stair, each lane marked a second ahead. */
    private static void storm(ServerPlayer p, ServerLevel l, BlockPos c, BlockPos foot) {
        var own = Keeper.of(p).sub("steps");
        int third = (int) Math.clamp((p.getY() - foot.getY()) / 19, 0, 2);
        if (own.getInt("friend") <= third) {
            own.putInt("friend", third + 1);
            Fx.popup(l, p.getEyePosition().add(p.getLookAngle().scale(3)).add(0, .5, 0), new String[]{"IT KNOWS YOU ARE HERE", "KEEP CLIMBING!", "NEARLY!"}[third], 0xFFF3CF, 1.6f);
            p.sendSystemMessage(Component.literal(FRIENDS[third]).withStyle(ChatFormatting.YELLOW));
        }
        if (l.getGameTime() % 36 != 0 || l.players().stream().filter(o -> Math.abs(o.getX() - c.getX()) < 16 && o.getZ() > c.getZ() + 38 && o.getZ() < foot.getZ() + 1).findFirst().orElse(p) != p) return;
        for (int k = 0; k < 2; k++) {
            double x = k == 0 ? p.getX() : c.getX() - 12 + p.getRandom().nextInt(25);
            Vec3 top = new Vec3(Math.clamp(x, c.getX() - 13, c.getX() + 14), c.getY() + 1.4, c.getZ() + 41), end = new Vec3(top.x, foot.getY() + 1.4, foot.getZ());
            Vis.beam(l, top, end, .5f, 0xB5402F, 22);
            int steps = 30;
            Set<UUID> hit = new HashSet<>();
            for (int i = 0; i <= steps; i++) {
                Vec3 at = top.lerp(end, i / (double) steps);
                Sched.in(22 + i, () -> {
                    Vis.orb(l, at, 1.5f, 0xEFE9DC, 3);
                    l.sendParticles(ParticleTypes.WHITE_ASH, at.x, at.y, at.z, 8, .8, .8, .8, .02);
                    for (ServerPlayer o : l.players()) if (o.isAlive() && !o.isCreative() && !o.isSpectator() && o.position().add(0, 1, 0).distanceToSqr(at) < 4.4 && hit.add(o.getUUID())) {
                        o.hurt(l.damageSources().generic(), Math.min(5, o.getHealth() - 1));
                        Fx.launch(o, new Vec3(0, .5, .9));
                        Fx.popup(l, at.add(0, 1.6, 0), "CRUMPLE!", 0xEFE9DC, 1.2f);
                    }
                });
            }
            l.playSound(null, BlockPos.containing(top), SoundEvents.BOOK_PAGE_TURN, SoundSource.HOSTILE, 3, .5f);
        }
    }

    /** Whoever came along stands on the stair, one every five steps, until somebody is at the top. */
    static BlockPos landing(ServerLevel l, int i) {
        BlockPos foot = point(l.getServer(), "margin_gate");
        if (foot == null) return null;
        BlockPos at = foot.offset(i % 2 == 0 ? -9 : 9, 0, -6 - i * 5);
        return l.isLoaded(at) ? l.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, at) : null;
    }

    private static final String[] CHEER = {"There you are! We started without you. Only the climbing.", "Mind the ninth step. I did not.", "I have put a lamp out for you. On. I have put it on.", "You have come this way before, have you not? No? You will have.", "Not far. I measured it. I will not say how far.", "Last one to the chair has to sit in it!",
            "Breathe out at the top. It helps.", "I have seen this stair in a case. It looked shorter.", "(a drawn hand waves, and gets a sixth finger)", "Go on. We are right behind you."};
    private static final Set<String> CHEERED = new HashSet<>();

    static void cheer(ServerLevel l, WkMob friend, int i) {
        if (friend == null) return;
        for (ServerPlayer p : l.players()) {
            if (p.distanceToSqr(friend) > 90 || !CHEERED.add(p.getUUID() + " " + i)) continue;
            friend.say(CHEER[i % CHEER.length]);
            Fx.sound(l, friend.position(), Sounds.get("sfx.hum_bell_" + (i % 7 + 1)), 1, 1);
        }
    }

    // --- what weariness does to a court ---------------------------------------------------------------------------------

    private record Wear(int phase, String block, BiPredicate<Integer, Integer> where) {}

    private static int hash(int x, int z) {
        return Math.floorMod(x * 73 ^ z * 151 ^ x * z * 7, 100);
    }

    private static boolean spoke(int x, int z, int n, double wide) {
        double a = Math.atan2(z, x) / (Math.PI * 2 / n);
        return Math.abs(a - Math.round(a)) * Math.hypot(x, z) * Math.PI * 2 / n < wide;
    }

    /** From the second phase on, and once more in the third, everybody can see on the floor who gets tired of what. */
    private static final Map<String, List<Wear>> WEARS = Map.of(
            "hanne", List.of(new Wear(1, "minecraft:snow", (x, z) -> hash(x, z) < 55), new Wear(2, "minecraft:lantern", (x, z) -> spoke(x, z, 8, .5) && Math.round(Math.hypot(x, z)) % 5 == 0)),
            "edmund", List.of(new Wear(1, "minecraft:gray_carpet", (x, z) -> spoke(x, z, 7, .8)), new Wear(2, "cold_hearthstone", (x, z) -> hash(x, z) < 4)),
            "ruth", List.of(new Wear(1, "minecraft:blue_carpet", (x, z) -> Math.round(Math.hypot(x, z)) % 6 < 2), new Wear(2, "minecraft:white_carpet", (x, z) -> hash(x, z) < 45)),
            "walter", List.of(new Wear(1, "minecraft:white_carpet", (x, z) -> Math.floorMod(z, 3) == 0 && hash(x, z) < 80), new Wear(2, "minecraft:red_carpet", (x, z) -> Math.floorMod(z, 3) == 1 && hash(x / 4, z) < 40)),
            "abel", List.of(new Wear(1, "minecraft:yellow_carpet", (x, z) -> Math.abs(x) == 2 || x == 0 && Math.floorMod(z, 4) < 2), new Wear(2, "minecraft:yellow_carpet", (x, z) -> Math.abs(z) == 2 || z == 0 && Math.floorMod(x, 4) < 2)),
            "dinah", List.of(new Wear(1, "minecraft:red_carpet", (x, z) -> spoke(x, z, 5, 1.4)), new Wear(2, "visitor_chair", (x, z) -> hash(x, z) < 4)));
    private static final Map<String, Integer> WORN = new HashMap<>();
    private static final Map<String, List<BlockPos>> LAID = new HashMap<>();

    /** Once a second for each ruler. phase -1: the fight is over or never began. */
    static void wear(ServerLevel l, String ruler, int phase) {
        int was = WORN.getOrDefault(ruler, -1);
        if (phase == was) return;
        WORN.put(ruler, phase);
        if (phase < was) {
            List<BlockPos> old = LAID.remove(ruler);
            if (old != null) Chalk.of(l).rub(l, old);
            return;
        }
        BlockPos home = point(l.getServer(), "ruler_" + ruler);
        if (home == null || phase < 1) return;
        List<BlockPos> laid = LAID.computeIfAbsent(ruler, k -> new ArrayList<>());
        for (Wear w : WEARS.get(ruler)) if (w.phase == phase) for (int ring = 2; ring <= 17; ring++) {
            int q = ring;
            Sched.in(ring * 2, () -> {
                if (LAID.get(ruler) != laid) return;
                for (int x = -q; x <= q; x++) for (int z = -q; z <= q; z++) {
                    double r = Math.hypot(x, z);
                    if (r < q - .5 || r >= q + .5 || !w.where.test(x, z)) continue;
                    for (int y = 3; y >= -4; y--) {
                        BlockPos at = home.offset(x, y, z);
                        if (!l.isLoaded(at) || !l.getBlockState(at).isAir() || !l.getBlockState(at.below()).isFaceSturdy(l, at.below(), Direction.UP)) continue;
                        if (l.getEntitiesOfClass(LivingEntity.class, new AABB(at)).isEmpty()) {
                            Chalk.of(l).draw(l, at, state(w.block), 12000);
                            laid.add(at);
                        }
                        break;
                    }
                }
            });
        }
    }

    // --- ready before anybody comes ------------------------------------------------------------------------------------

    private static final String AHEAD = "empty_throne:ahead";
    private static int ahead = -1;

    /** The Throne has to be there at the first look, so it is built bit by bit while somebody is still one world away. */
    static void ahead(MinecraftServer s) {
        if (s.getTickCount() % 8 != 0 || s.getAverageTickTimeNanos() > 40_000_000) return;
        if (ahead < 0) ahead = Facts.get(s, AHEAD).matches("\\d+") ? Integer.parseInt(Facts.get(s, AHEAD)) : 0;
        int wide = 15, deep = 20;
        if (ahead >= wide * deep || s.getPlayerList().getPlayers().stream().noneMatch(p -> List.of("museum", "workshop", "empty_throne").contains(Worldkeepers.ns(p.level())))) return;
        BlockPos foot = point(s, "margin_gate");
        ServerLevel l = Worldkeepers.level(s, "empty_throne");
        if (foot == null || l == null) return;
        ChunkPos at = new ChunkPos((foot.getX() >> 4) + (ahead % wide + 1) / 2 * (ahead % 2 == 0 ? 1 : -1), (foot.getZ() >> 4) + 7 - ahead / wide);
        l.getChunkSource().addRegionTicket(TicketType.PORTAL, at, 0, at.getWorldPosition());
        if (++ahead % 10 == 0) Facts.set(s, AHEAD, String.valueOf(ahead));
    }

    static void forget() {
        ahead = -1;
        WORN.clear();
        LAID.clear();
        CHEERED.clear();
        BACK.clear();
        Arrays.fill(OUT, false);
        looked = false;
        drawer = null;
    }

    // --- the four endings ---------------------------------------------------------------------------------------------

    private static final String CROWD = "abcdfgh";

    /** Somebody who came to watch, looking at the chair. */
    private static void somebody(ServerLevel l, BlockPos c, int x, int z, int n) {
        Direction look = Math.abs(x) > Math.abs(z) ? x > 0 ? Direction.WEST : Direction.EAST : z > 0 ? Direction.NORTH : Direction.SOUTH;
        BlockState who = state("waiting_" + CROWD.charAt(Math.floorMod(n, CROWD.length())));
        if (who.hasProperty(HorizontalDirectionalBlock.FACING)) who = who.setValue(HorizontalDirectionalBlock.FACING, look);
        BlockPos at = c.offset(x, 0, z);
        if (!l.getBlockState(at).isAir()) return;
        l.setBlock(at, who, 3);
        l.sendParticles(ParticleTypes.END_ROD, at.getX() + .5, at.getY() + 1, at.getZ() + .5, 6, .2, .6, .2, .02);
    }

    private static void thread(ServerLevel l, BlockPos c, int i, boolean away) {
        BlockPos star = point(l.getServer(), "sky_lamp_" + i);
        if (star == null) return;
        BlockPos from = c.above(6), to = star.south(12);
        int n = (int) Math.sqrt(from.distSqr(to));
        for (int k = 0; k <= n; k++) prop(l, BlockPos.containing(from.getX() + .5 + (to.getX() - from.getX()) * (double) k / n, from.getY() + .5 + (to.getY() - from.getY()) * (double) k / n, from.getZ() + .5 + (to.getZ() - from.getZ()) * (double) k / n), state(k % 6 == 0 ? "hall_light" : "gilt_moulding"), away);
    }

    /** The whole picture of an ending at once, without the words: for the tests. */
    public static void rehearse(ServerLevel l, String how) {
        SCRIPT.clear();
        stage(l.getServer(), how);
        List.copyOf(SCRIPT.values()).forEach(run -> run.accept(l));
        SCRIPT.clear();
    }

    /** Adds the picture to an ending's script. The words and the times of the script stay as they are. */
    static void stage(MinecraftServer s, String how) {
        BlockPos c = seat(s);
        if (c == null) return;
        switch (how) {
            case "inherit" -> {   // nine gilded threads from the lamps to one chair, and a carpet for one person
                for (int i = 0; i < 9; i++) {
                    int n = i;
                    at(180 + i * 30, l -> thread(l, c, n, false));
                }
                at(480, l -> floor(l, c, 0, (x, z, r) -> state(Math.abs(x) < 3 && z > 0 ? "wine_cloth" : Math.round(r) % 7 == 0 ? "gilt_moulding" : "waxed_parquet")));
            }
            case "release" -> {   // the lamps open, and the seat turns into a hill
                for (int i = 0; i < 10; i++) {
                    int n = i;
                    at(300 + i * 24, l -> {
                        BlockPos star = point(l.getServer(), "sky_lamp_" + n);
                        if (star == null || !l.isLoaded(star)) return;
                        place(l, "empty_throne:lamp_" + EmptyThrone.LAMPS.get(n) + "_free", star.below(11), 39, false);
                        for (int k = 0; k < 24; k++) l.sendParticles(ParticleTypes.END_ROD, star.getX() + .5, star.getY() + 6 + k * 3, star.getZ() + .5, 5, .8, 1, .8, .02);
                    });
                }
                at(430, l -> floor(l, c, 0, (x, z, r) -> (x + z * 3) % 11 == 0 ? Blocks.MOSS_BLOCK.defaultBlockState() : Blocks.GRASS_BLOCK.defaultBlockState()));
                at(480, l -> {
                    List<Block> flowers = List.of(Blocks.POPPY, Blocks.OXEYE_DAISY, Blocks.CORNFLOWER, Blocks.DANDELION, Blocks.SHORT_GRASS, Blocks.AZURE_BLUET);
                    for (int x = -27; x <= 27; x++) for (int z = -27; z <= 27; z++) if (Math.hypot(x, z) < 28 && Math.hypot(x, z) > 4 && Math.floorMod(x * 31 + z * 17 + x * z, 7) < 2) prop(l, c.offset(x, 0, z), flowers.get(Math.floorMod(x + z * 5, 6)).defaultBlockState(), false);
                    for (int i = 0; i < 8; i++) {
                        BlockPos t = c.offset((int) Math.round(Math.cos(i * .785 + .39) * 25), 0, (int) Math.round(Math.sin(i * .785 + .39) * 25));
                        for (int y = 0; y < 5; y++) l.setBlock(t.above(y), Blocks.CHERRY_LOG.defaultBlockState(), 3);
                        for (BlockPos b : BlockPos.betweenClosed(t.offset(-3, 4, -3), t.offset(3, 7, 3))) if (b.distSqr(t.above(5)) < 10) prop(l, b.immutable(), Blocks.CHERRY_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true), false);
                    }
                });
                for (int i = 0; i < 36; i++) {
                    int n = i;
                    at(560 + i * 14, l -> somebody(l, c, (n % 12 - 6) * 3 + 1, 12 + n / 12 * 4, n));
                }
            }
            case "destroy" -> {   // the curve on top of the great chair comes down, a slice at a time
                for (int i = 0; i < 9; i++) {
                    int n = i;
                    at(400 + i * 40, l -> thread(l, c, n, true));
                }
                for (int i = 0; i <= 48; i++) {
                    int n = i;
                    at(880 + i * 5, l -> {
                        for (int side = -1; side <= 1; side += 2) for (int y = 128; y <= 155; y++) for (int z = -54; z <= -34; z++) {
                            BlockPos b = c.offset(side * n, y, z);
                            if (l.isLoaded(b) && !l.getBlockState(b).isAir()) l.setBlock(b, Blocks.AIR.defaultBlockState(), 2);
                        }
                        l.sendParticles(ParticleTypes.CLOUD, c.getX() + n, c.getY() + 128, c.getZ() - 44, 12, 1, 4, 6, .02);
                        l.sendParticles(ParticleTypes.CLOUD, c.getX() - n, c.getY() + 128, c.getZ() - 44, 12, 1, 4, 6, .02);
                        if (n % 8 == 0) l.playSound(null, c, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.AMBIENT, 3, .5f);
                    });
                }
                at(420, l -> floor(l, c, 0, (x, z, r) -> Math.floorMod(x * 13 + z * 7 + x * z, 9) < 2 ? Blocks.CRACKED_STONE_BRICKS.defaultBlockState() : state("cold_hearthstone")));
            }
            default -> {   // nine wedges of floor, nine colours, and everybody has brought a chair
                List<Block> cloth = List.of(Blocks.ORANGE_TERRACOTTA, Blocks.BROWN_TERRACOTTA, Blocks.BLUE_TERRACOTTA, Blocks.LIME_TERRACOTTA, Blocks.LIGHT_GRAY_TERRACOTTA, Blocks.RED_TERRACOTTA, Blocks.WHITE_TERRACOTTA, Blocks.CYAN_TERRACOTTA, Blocks.YELLOW_TERRACOTTA);
                for (int i = 0; i < 9; i++) {
                    int n = i;
                    at(130 + i * 75, l -> thread(l, c, n, true));   // whoever sat here first lets go of them one by one
                    at(140 + i * 75, l -> {
                        floor(l, c, 0, (x, z, r) -> Math.floorMod((int) Math.floor(Math.atan2(z, x) / (Math.PI * 2) * 9), 9) != n ? null : Math.round(r) % 10 == 9 ? state("gilt_moulding") : cloth.get(n).defaultBlockState());
                        for (int k = 0; k < 6; k++) {
                            double a = (n + .25 + k % 3 * .25) / 9 * Math.PI * 2;
                            int r = 21 + k / 3 * 4, x = (int) Math.round(Math.cos(a) * r), z = (int) Math.round(Math.sin(a) * r);
                            somebody(l, c, x, z, n * 5 + k);
                        }
                        double a = (n + .5) / 9 * Math.PI * 2;
                        BlockPos lamp = c.offset((int) Math.round(Math.cos(a) * 28), 0, (int) Math.round(Math.sin(a) * 28));
                        for (int y = 0; y < 7; y++) prop(l, lamp.above(y), state("gilt_moulding"), false);
                        prop(l, lamp.above(7), state("hall_light"), false);
                    });
                }
            }
        }
    }

    /** Blocks that stand in empty air for a while. Saved with the level, so that a crash does not leave them there for ever. */
    public static final class Chalk extends SavedData {
        private record Line(BlockState now, long due) {}

        private final Map<BlockPos, Line> lines = new HashMap<>();

        public static Chalk of(ServerLevel level) {
            return level.getDataStorage().computeIfAbsent(new Factory<>(Chalk::new, Chalk::read, null), "empty_throne_chalk");
        }

        public static Chalk read(CompoundTag tag, HolderLookup.Provider lookup) {
            Chalk out = new Chalk();
            var blocks = lookup.lookupOrThrow(Registries.BLOCK);
            for (var t : tag.getList("lines", 10)) {
                CompoundTag c = (CompoundTag) t;
                out.lines.put(BlockPos.of(c.getLong("at")), new Line(NbtUtils.readBlockState(blocks, c.getCompound("now")), c.getLong("due")));
            }
            return out;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
            ListTag list = new ListTag();
            lines.forEach((p, l) -> {
                CompoundTag c = new CompoundTag();
                c.putLong("at", p.asLong());
                c.put("now", NbtUtils.writeBlockState(l.now));
                c.putLong("due", l.due);
                list.add(c);
            });
            tag.put("lines", list);
            return tag;
        }

        /** Only ever into empty air. */
        public void draw(ServerLevel level, BlockPos at, BlockState now, int ticks) {
            if (!level.getBlockState(at).isAir()) return;
            level.setBlock(at, now, 3);
            lines.put(at.immutable(), new Line(now, level.getGameTime() + ticks));
            setDirty();
        }

        /** Another block where one of its own stands already. */
        public void swap(ServerLevel level, BlockPos at, BlockState now, int ticks) {
            if (!lines.containsKey(at)) return;
            level.setBlock(at, now, 3);
            lines.put(at.immutable(), new Line(now, level.getGameTime() + ticks));
            setDirty();
        }

        /** Takes these away before their time. */
        public void rub(ServerLevel level, List<BlockPos> at) {
            for (BlockPos p : at) lines.computeIfPresent(p, (k, line) -> new Line(line.now, 0));
            setDirty();
        }

        /** Takes away what is due. A line in a chunk nobody has loaded waits until somebody comes by. */
        public void wipe(ServerLevel level) {
            if (lines.isEmpty()) return;
            long time = level.getGameTime();
            if (lines.entrySet().removeIf(e -> {
                if (time < e.getValue().due || !level.isLoaded(e.getKey())) return false;
                if (level.getBlockState(e.getKey()).is(e.getValue().now.getBlock())) level.setBlock(e.getKey(), Blocks.AIR.defaultBlockState(), 3);
                return true;
            })) setDirty();
        }
    }
}
