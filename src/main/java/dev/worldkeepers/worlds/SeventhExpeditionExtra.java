package dev.worldkeepers.worlds;

import com.google.gson.JsonObject;
import com.mojang.math.Transformation;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.Danger;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.story.Quests;
import dev.worldkeepers.story.StorySystem;
import dev.worldkeepers.ui.Feats;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.*;

/** The march of all six, the six disciplines, the machine that turns, and what can be pulled, tied and held in the arenas. */
public final class SeventhExpeditionExtra {
    private SeventhExpeditionExtra() {}

    private static final String NS = "seventh_expedition", P = NS + ":", SOLDIER = "wk_march", TURNS = "wk_governor", PUPPET = "wk_puppet", HOUND = "wk_yard_hound";
    private static final String[] JOIN = {"", "Doors shut. We walk.", "We have agreed to agree, until supper.", "At last. AT LAST.", "Bring the big spanner.", "All in favour? Carried. March.", "Rope's on. Nobody falls."};

    /** wave 0 gathers, 1 to 3 fight, -1 is three friends who came to a horn. */
    private static final class March {
        UUID leader;
        final Set<UUID> with = new HashSet<>();
        int wave, age, still;
        final Set<Integer> peoples = new TreeSet<>();
        final List<WkMob> ours = new ArrayList<>(), theirs = new ArrayList<>();
        final Map<UUID, Integer> down = new HashMap<>();
        WkMob order;
        int rally;
        Vec3 at;
    }

    private static final class Games {
        UUID player;
        final Set<UUID> with = new HashSet<>();
        int round, left, score, last = -1;
        Vec3 at;
        final List<WkMob> cast = new ArrayList<>();
    }

    private static March march;
    private static Games games;
    private static final Map<Integer, Long> HELD = new HashMap<>();
    private static final Map<BlockPos, Long> COOL = new HashMap<>();
    private static final Map<UUID, Vec3> SPOT = new HashMap<>();
    private static int beaten;

    static void init() {
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> { march = null; games = null; post = null; HELD.clear(); COOL.clear(); SPOT.clear(); beaten = 0; });
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((e, source, amount) -> {
            if (!(e instanceof WkMob m) || !m.contentId().startsWith(P)) return true;
            Entity by = source.getEntity();
            if (!(by instanceof Player) && !(by instanceof OwnableEntity o && o.getOwner() instanceof Player)) return true;
            if (march != null && march.ours.contains(m)) return false;
            joined(by instanceof Player ? by.getUUID() : ((OwnableEntity) by).getOwnerUUID(), m);
            if (m.contentId().equals(P + "sitter")) {
                if (by instanceof ServerPlayer p) p.displayClientMessage(Component.literal("They will not fight. Right-click them to carry them aside."), true);
                return false;
            }
            if (!m.contentId().startsWith(P + "folk_")) return true;
            if (m.tickCount % 3 == 0) m.say("Oi. I live here.");
            return false;
        });
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (!(player instanceof ServerPlayer p) || !entity.getTags().contains(PUPPET)) return InteractionResult.PASS;
            Fx.popup(p.serverLevel(), entity.getEyePosition().add(0, .6, 0), List.of("OW", "RUDE", "THAT'S YOU", "ELBOW!", "GOOD ONE").get(++beaten % 5), 0xE8B23C, 1.3f);
            Fx.sound(level, entity.position(), Sounds.get("sfx.hit_wood"), 1, 1);
            if (beaten >= 10) Feats.earn(p, P + "hat_on");
            return InteractionResult.SUCCESS;
        });
        uses();
        attacks();
        light();
    }

    private static Block block(String id) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.parse(P + id));
    }

    private static void give(ServerPlayer p, String id, int n) {
        ItemStack s = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(P + id)), n);
        StorySystem.give(p, s);
    }

    private static boolean cool(ServerLevel l, BlockPos pos, int ticks) {
        if (COOL.getOrDefault(pos, 0L) > l.getGameTime()) return false;
        COOL.put(pos.immutable(), l.getGameTime() + ticks);
        return true;
    }

    private static List<WkMob> near(ServerLevel l, Vec3 at, double r) {
        return l.getEntitiesOfClass(WkMob.class, new AABB(at, at).inflate(r), Entity::isAlive);
    }

    private static WkMob boss(ServerLevel l, BlockPos pos, String id) {
        return near(l, Vec3.atCenterOf(pos), 45).stream().filter(m -> m.contentId().equals(P + id) && m.getTarget() != null).findFirst().orElse(null);
    }

    private static BlockPos spot(ServerLevel l, Vec3 from, Vec3 at) {
        BlockPos b = l.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(at));
        return Math.abs(b.getY() - at.y) > 5 || !l.canSeeSky(BlockPos.containing(from).above()) ? SeventhExpedition.floor(l, from, at) : b;
    }

    private static WkMob put(ServerLevel l, String id, Vec3 from, Vec3 at) {
        WkMob m = MobSystem.spawn(l, P + id, spot(l, from, at));
        if (m != null) m.addTag(SOLDIER);
        return m;
    }

    private static void leave(ServerLevel l, Collection<WkMob> who) {
        for (WkMob m : who) if (m.isAlive()) { l.sendParticles(ParticleTypes.POOF, m.getX(), m.getY(.5), m.getZ(), 10, .3, .6, .3, .02); m.discard(); }
    }

    // --- every second, for every player here

    public static void second(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        boolean first = l.players().getFirst() == p;
        if (first) mailbox(l);
        if (march != null && runs(p, march.leader, first)) step(l);
        if (games != null && runs(p, games.player, first)) play(l);
        if (post != null && runs(p, post.player, first)) contested(l);
        for (WkMob m : near(l, p.position(), 48))
            if (m.getTags().contains(SOLDIER) && !SeventhExpedition.clashing(l) && (march == null || !march.ours.contains(m) && !march.theirs.contains(m)) && (games == null || !games.cast.contains(m)) && (post == null || !post.foes.contains(m)) && m.tickCount > 40) m.discard();
        for (int i = 1; i <= 2; i++) puppet(p, l, i);
        if (first) hounds(l);
        if (at(p, "crown", 9)) Feats.earn(p, P + "view");
        if (at(p, "left_hand", 6)) Feats.earn(p, P + "let_go");
        if (at(p, "small_print", 5)) Feats.earn(p, P + "small_print");
    }

    /** The three of the practice yard, minus those already beaten: always there while the step is open, whatever became of the others. */
    private static void hounds(ServerLevel l) {
        BlockPos yard = WorldSystem.find(l.getServer(), P + "practice");
        if (yard == null || !l.isLoaded(yard) || !l.areEntitiesLoaded(ChunkPos.asLong(yard))) return;
        Vec3 c = Vec3.atBottomCenterOf(yard);
        ServerPlayer p = l.players().stream().filter(q -> q.isAlive() && !q.isSpectator() && q.position().distanceTo(c) < 40).findFirst().orElse(null);
        if (p == null) return;
        List<WkMob> all = new ArrayList<>(near(l, c, 60).stream().filter(m -> m.getTags().contains(HOUND)).toList());
        boolean open = Facts.questState.apply(p, P + "seven_cups").equals("step:pack");
        List<WkMob> lost = all.stream().filter(m -> !open || m.position().distanceTo(c) > 40).toList();
        leave(l, lost);
        all.removeAll(lost);
        if (!open) return;
        String had = Facts.get(l.getServer(), P + "hounds");
        for (int i = all.size(), want = Math.max(1, 3 - (had.equals(Facts.UNKNOWN) ? 0 : Integer.parseInt(had))); i < want; i++) {
            double a = Math.PI * 2 * i / 3;
            WkMob m = MobSystem.spawn(l, P + "tryhound", SeventhExpedition.floor(l, c, c.add(Math.sin(a) * 5, 0, Math.cos(a) * 5)));
            if (m == null) return;
            m.addTag(HOUND);
            m.setTarget(p);
        }
    }

    private static int houndTick = -1;

    /** Two players may report the same one in one tick. */
    static void hound(ServerPlayer p) {
        if (houndTick == p.server.getTickCount() || !Facts.questState.apply(p, P + "seven_cups").equals("step:pack")) return;
        houndTick = p.server.getTickCount();
        String had = Facts.get(p.server, P + "hounds");
        Facts.set(p.server, P + "hounds", "" + ((had.equals(Facts.UNKNOWN) ? 0 : Integer.parseInt(had)) + 1));
    }

    // --- where the light of the story leads

    private static final String[] ERRAND = {"", "nothing_yet", "a_citation", "acting_officer", "three_times", "quorum", "a_pear"}, LEADER = {"", "agnes", "blount", "rudge", "arkell", "emil", "ilse_hask"};
    private static final String[] ASK = {"", "Ask Agnes about the letter that is stuck in the Door", "Tell Doctor Blount that there is an outside", "Ask Sergeant Rudge who the last officer was", "Ask H. Arkell to teach you the steel", "Ask Emil who chairs the committee", "Ask Birdie, beside Captain Hask, about pears"};

    private static GlobalPos home(ServerPlayer p, String id) {
        GlobalPos home = MobSystem.home(p.server, P + id);
        return home != null ? home : WorldSystem.locate(p.server, P + id);
    }

    /** The open step of the errand that earns this wheel, or null. */
    private static JsonObject errand(ServerPlayer p, int n) {
        String state = Facts.questState.apply(p, P + ERRAND[n]);
        if (!state.startsWith("step:")) return null;
        String id = state.split("\\|")[0].substring(5);
        return Content.objects(Content.get("quests", P + ERRAND[n]), "steps").stream().filter(s -> Content.str(s, "id", "").equals(id)).findFirst().orElse(null);
    }

    private static boolean heard(ServerPlayer p, int n) {
        return Facts.get(p.server, P + "heard_" + n).equals("yes");
    }

    /** What to do next for a wheel: hear them out, take the errand, do the errand. */
    private static String next(ServerPlayer p, int n) {
        if (!heard(p, n)) return "First: ask " + Content.str(Content.get("npcs", P + LEADER[n]), "name", "them") + " what happened.";
        JsonObject step = errand(p, n);
        return "Next: " + (step == null ? ASK[n] : Content.str(step, "text", "")) + ".";
    }

    private static GlobalPos way(ServerPlayer p, int n) {
        if (!heard(p, n)) return home(p, LEADER[n]);
        JsonObject step = errand(p, n);
        if (step == null) return home(p, n == 6 ? "birdie" : LEADER[n]);
        String goal = Content.str(step, "goal", ""), to = Content.str(step, "pin", goal.contains(">") ? goal.substring(goal.indexOf('>') + 1) : goal.substring(goal.indexOf(':') + 1).replaceFirst("\\*.*", ""));
        return home(p, to.substring(to.indexOf(':') + 1));
    }

    private static void light() {
        for (int i = 1; i <= 6; i++) {
            int n = i;
            Quests.MOVES.put(P + "seven_wheels wheel_" + n, p -> way(p, n));
            Hooks.STEPS.put(P + "seven_wheels wheel_" + n, p -> next(p, n));
        }
        Hooks.STEPS.put(P + "seven_wheels seventh", p -> "You have " + StorySystem.count(p, P + "proofsteel") + " of 4.");
        Hooks.STEPS.put(P + "seven_wheels rivets", p -> "You have " + StorySystem.count(p, P + "line_rivet") + " of 4.");
        Hooks.STEPS.put(P + "bad_habits all", p -> SeventhExpedition.unused(p));
        // The deck of Homefire hangs high over the ground, and only the basket goes up.
        Quests.DETOUR.put(NS, (p, there) -> {
            BlockPos deck = WorldSystem.find(p.server, P + "homefire_deck"), basket = WorldSystem.find(p.server, P + "homefire_basket");
            if (deck == null || basket == null || !NS.equals(Worldkeepers.ns(p.level())) || there.pos().getY() < deck.getY() - 8 || p.getY() > deck.getY() - 8 || Math.hypot(there.pos().getX() - deck.getX(), there.pos().getZ() - deck.getZ()) > 60) return there;
            return GlobalPos.of(there.dimension(), basket);
        });
    }

    /** Once a second: whoever began it counts. When they are gone or in another world, the first player here. */
    private static boolean runs(ServerPlayer p, UUID who, boolean first) {
        if (p.getUUID().equals(who)) return true;
        ServerPlayer lead = p.server.getPlayerList().getPlayer(who);
        return first && (lead == null || lead.level() != p.level() || !lead.isAlive());
    }

    private static void joined(UUID who, WkMob struck) {
        if (march != null && march.theirs.contains(struck)) march.with.add(who);
        if (games != null && games.cast.contains(struck)) games.with.add(who);
        if (post != null && post.foes.contains(struck)) post.with.add(who);
        SeventhExpedition.joined(who, struck);
    }

    /** The starter if they are still here, else somebody within reach who has fought in it too. Whoever only walks past inherits nothing. */
    static ServerPlayer standIn(ServerLevel l, UUID who, Set<UUID> with, Vec3 at, double r) {
        ServerPlayer p = l.getServer().getPlayerList().getPlayer(who);
        if (p != null && p.level() == l && p.isAlive() && !p.isSpectator() && p.position().distanceTo(at) <= r) return p;
        return l.players().stream().filter(q -> with.contains(q.getUUID()) && q.isAlive() && !q.isSpectator() && q.position().distanceTo(at) <= r).findFirst().orElse(null);
    }

    /** War swaps this one slot to door board, and a later peace does not reverse that swap. */
    private static void mailbox(ServerLevel l) {
        if (Facts.get(l.getServer(), P + "standing_1").equals("war")) return;
        BlockPos pin = WorldSystem.find(l.getServer(), P + "letterbox");
        if (pin == null) return;
        WorldSystem.Site site = WorldSystem.siteAt(l, pin, 8);
        if (site == null) return;
        BlockPos off = switch (site.rotation()) {
            case NONE -> new BlockPos(1, 1, -1);
            case CLOCKWISE_90 -> new BlockPos(1, 1, 1);
            case CLOCKWISE_180 -> new BlockPos(-1, 1, 1);
            case COUNTERCLOCKWISE_90 -> new BlockPos(-1, 1, -1);
        };
        BlockPos slot = pin.offset(off);
        if (!l.isLoaded(slot) || !l.getBlockState(slot).is(block("white_door_board"))) return;
        l.setBlockAndUpdate(slot, block("letter_slot").defaultBlockState());
    }

    private static boolean at(ServerPlayer p, String point, double r) {
        BlockPos b = WorldSystem.find(p.server, P + point);
        return b != null && b.closerToCenterThan(p.position(), r);
    }

    /** The governor on top of the Coupling: every part sits in the axis and only its yaw changes. */
    public static void turn(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        BlockPos b = WorldSystem.find(p.server, P + "governor");
        if (b == null || p.position().multiply(1, 0, 1).distanceTo(new Vec3(b.getX(), 0, b.getZ())) > 170 || !l.isLoaded(b) || !l.areEntitiesLoaded(ChunkPos.asLong(b))) return;
        Vec3 c = Vec3.atCenterOf(b);
        List<Display.BlockDisplay> parts = l.getEntitiesOfClass(Display.BlockDisplay.class, new AABB(c, c).inflate(2), e -> e.getTags().contains(TURNS));
        if (parts.size() != 18) {
            parts.forEach(Entity::discard);
            for (int i = 0; i < 9; i++) {
                float a = i * 40;
                part(l, c, a, block("black_plate"), new Vector3f(-.6f, -.6f, 2), new Vector3f(1.2f, 1.2f, 16));
                part(l, c, a, block(i % 3 == 0 ? "brass_boss" : "wall_plate"), new Vector3f(-2.5f, -6, 15.5f), new Vector3f(5, 5, 5));
            }
            return;
        }
        for (Display.BlockDisplay e : parts) {
            e.setPosRotInterpolationDuration(10);
            e.setYRot((e.getYRot() + 7) % 360);
        }
    }

    private static void part(ServerLevel l, Vec3 c, float yaw, Block what, Vector3f move, Vector3f size) {
        Display.BlockDisplay e = new Display.BlockDisplay(EntityType.BLOCK_DISPLAY, l);
        CompoundTag t = new CompoundTag();
        t.put("block_state", net.minecraft.nbt.NbtUtils.writeBlockState(what.defaultBlockState()));
        t.putFloat("view_range", 4);
        e.load(t);
        e.setTransformation(new Transformation(move, new Quaternionf(), size, new Quaternionf()));
        e.moveTo(c.x, c.y, c.z, yaw, 0);
        e.addTag(TURNS);
        l.addFreshEntity(e);
    }

    /** You, on a post. It wears what you wore when you last came by. */
    private static void puppet(ServerPlayer p, ServerLevel l, int n) {
        BlockPos b = WorldSystem.find(p.server, P + "puppet_" + n);
        if (b == null || !b.closerToCenterThan(p.position(), 40) || !l.areEntitiesLoaded(ChunkPos.asLong(b))) return;
        Vec3 c = Vec3.atBottomCenterOf(b);
        List<ArmorStand> all = l.getEntitiesOfClass(ArmorStand.class, new AABB(c, c).inflate(2, 3, 2), e -> e.getTags().contains(PUPPET));
        ArmorStand s = all.isEmpty() ? null : all.getFirst();
        if (s == null) {
            s = new ArmorStand(l, c.x, c.y, c.z);
            CompoundTag t = s.saveWithoutId(new CompoundTag());
            t.putInt("DisabledSlots", 0x3F3F3F);
            t.putBoolean("ShowArms", true);
            s.load(t);
            s.setInvulnerable(true);
            s.setNoGravity(true);
            s.addTag(PUPPET);
            l.addFreshEntity(s);
        } else {
            ArmorStand you = s;
            if (p.tickCount % 60 < 20) near(l, c, 8).stream().filter(m -> m.contentId().startsWith(P + "soldier_") && m.getTarget() == null && m.state() == WkMob.State.NORMAL).findAny().ifPresent(m -> {
                m.perform(0, you);
                Sched.in(18, () -> Fx.popup(l, you.getEyePosition().add(0, .5, 0), "TOK", 0xD0A045));
            });
            if (p.tickCount % 200 >= 20) return;
        }
        ItemStack head = new ItemStack(Items.PLAYER_HEAD);
        head.set(DataComponents.PROFILE, new ResolvableProfile(p.getGameProfile()));
        s.setItemSlot(EquipmentSlot.HEAD, head);
        for (EquipmentSlot e : List.of(EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND)) s.setItemSlot(e, p.getItemBySlot(e).copyWithCount(1));
    }

    // --- the march of all six

    static boolean marching(WkMob m) {
        return march != null && (march.ours.contains(m) || march.theirs.contains(m));
    }

    private static boolean friend(ServerPlayer p, int n) {
        return Facts.get(p.server, P + "standing_" + n).matches("sworn|welcome");
    }

    public static void ring(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        if (march != null && march.wave >= 0) { p.displayClientMessage(Component.literal("They are already on their way."), true); return; }
        if (march != null) leave(l, march.ours);
        BlockPos b = WorldSystem.find(p.server, P + "table");
        March m = march = new March();
        m.leader = p.getUUID();
        m.at = b != null && b.closerToCenterThan(p.position(), 60) ? Vec3.atBottomCenterOf(b) : p.position();
        for (int n = 1; n <= 6; n++) if (friend(p, n)) m.peoples.add(n);
        Fx.sound(l, p.position(), Sounds.get("sfx.bell"), 3, .7f);
        for (ServerPlayer o : l.players()) Fx.title(o, Component.literal("The March"), Component.literal(m.peoples.isEmpty() ? "No people will come. The ones who left them will" : m.peoples.size() == 6 ? "All six. It has never happened before" : m.peoples.size() + " of six have picked up their hats"), 8, 60, 14);
        int i = 0;
        for (int n : m.peoples) {
            double a = Math.toRadians(150 + 60.0 * i / Math.max(1, m.peoples.size() - 1));
            Sched.in(20 + 22 * i++, () -> {
                if (march != m) return;
                for (int k = 0; k < 3; k++) join(l, m, "soldier_" + n, m.at.add(Math.sin(a) * 16 + k * 1.6 - 1.6, 0, -Math.cos(a) * 16));
                if (!m.ours.isEmpty()) m.ours.getLast().say(JOIN[n]);
                Fx.sound(l, m.at, Sounds.get("sfx.whistle"), 1.4f, .8f + n * .06f);
            });
        }
        if (m.peoples.size() < 3) for (int k = 0; k < 6; k++) join(l, m, "deserter", m.at.add(k * 2 - 5, 0, 14));
    }

    private static void join(ServerLevel l, March m, String id, Vec3 at) {
        WkMob s = put(l, id, m.at, at);
        if (s != null) m.ours.add(s);
    }

    private static void foes(ServerLevel l, March m, String id, int n, double spread) {
        for (int i = 0; i < n; i++) {
            double a = Math.toRadians((i - (n - 1) / 2.0) * spread / Math.max(1, n - 1));
            WkMob e = put(l, id, m.at, m.at.add(Math.sin(a) * 24, 0, -Math.cos(a) * 24));
            if (e != null) m.theirs.add(e);
        }
    }

    /** An escort called with the horn belongs to whoever called it. */
    private static ServerPlayer lead(ServerLevel l, March m) {
        return m.wave < 0 ? standIn(l, m.leader, Set.of(), m.at, 400) : standIn(l, m.leader, m.with, m.at, 90);
    }

    private static void step(ServerLevel l) {
        March m = march;
        ServerPlayer p = lead(l, m);
        m.age++;
        if (p == null) {
            if (++m.still > 20 || m.wave < 0) end(l, false, l.getServer().getPlayerList().getPlayer(m.leader));
            return;
        }
        m.leader = p.getUUID();
        m.still = 0;
        if (m.age > (m.wave < 0 ? 60 : 480)) { end(l, false, p); return; }
        // What the Eighth Fault draws belongs to the march too: yours fight it, and it goes when the march ends.
        if (m.wave == 3) m.theirs.stream().filter(e -> e.contentId().endsWith("eighth_fault")).findFirst().ifPresent(b ->
                near(l, b.position(), 16).stream().filter(e -> e.contentId().endsWith("chalk_hand") && !m.theirs.contains(e)).forEach(m.theirs::add));
        m.theirs.removeIf(e -> !e.isAlive() || e.state() == WkMob.State.SIT && !e.contentId().contains("fault"));
        m.ours.removeIf(e -> !e.isAlive());
        // Whoever sits would be gone in a puff after eight seconds. These get up again before that.
        for (WkMob e : m.ours) if (e.state() == WkMob.State.SIT && m.down.merge(e.getUUID(), 1, Integer::sum) % 5 == 0) {
            e.sit(0);
            e.setHealth(e.getMaxHealth() * .6f);
            Fx.popup(l, e.getEyePosition().add(0, .8, 0), "UP AGAIN", 0x8FC98F, 1.1f);
        }
        if (m.wave < 0) { m.at = p.position(); m.theirs.clear(); near(l, p.position(), 20).stream().filter(e -> e.getTarget() == p && !m.ours.contains(e)).forEach(m.theirs::add); if (m.order != null && m.order.isAlive() && !m.theirs.contains(m.order)) m.theirs.add(m.order); }
        else if (m.theirs.isEmpty() && m.age > 9) {
            if (++m.wave > 3) { end(l, true, p); return; }
            String title = List.of("", "Chalk", "Old mistakes", "The Eighth Fault").get(m.wave);
            for (ServerPlayer o : l.players()) Fx.title(o, Component.literal(title), Component.literal(List.of("", "They come up out of the drawing", "The same ones, but bigger", "All of it, wearing all six hats").get(m.wave)), 6, 40, 10);
            Fx.sound(l, m.at, Sounds.get("sfx.rumble"), 2, 1);
            Fx.shake(l, m.at, 60, .8f, 14);
            if (m.wave == 1) {
                foes(l, m, "chalk_hand", 4, 90);
                for (int n = 1; n <= 6; n++) if (Facts.get(l.getServer(), P + "standing_" + n).equals("war")) foes(l, m, "soldier_" + n, 1, 0);
            } else if (m.wave == 2) { foes(l, m, "old_fault", 1, 0); foes(l, m, "chalk_hand", 2, 90); }
            else { foes(l, m, "eighth_fault", 1, 0); foes(l, m, "chalk_hand", 1, 0); }
            if (m.theirs.isEmpty()) { end(l, false, p); return; }
            for (WkMob e : m.theirs) if (e.contentId().endsWith("eighth_fault")) e.begin(p);
        }
        fight(l, m, p);
    }

    private static void fight(ServerLevel l, March m, ServerPlayer p) {
        if (m.rally > 0) m.rally--;
        for (WkMob a : m.ours) {
            if (a.state() == WkMob.State.SIT) continue;
            WkMob foe = m.rally > 0 ? null : m.order != null && m.order.isAlive() && m.theirs.contains(m.order) ? m.order : m.theirs.stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(a))).orElse(null);
            a.setTarget(foe);
            if (foe == null) {
                if (a.distanceTo(p) > 6) a.getNavigation().moveTo(p, 1.25);
            } else if (a.distanceTo(foe) < 3.2 + foe.getBbWidth() / 2 || a.distanceTo(foe) < 14 && a.contentId().matches(".*soldier_[26]")) {
                foe.invulnerableTime = 0;
                // Eighteen of them together do about twice what one player does.
                foe.hurt(l.damageSources().mobAttack(a), (float) Balance.weapon(Balance.tier(foe.def().act)) * (m.order == foe ? .22f : .15f));
                Fx.line(l, ParticleTypes.CRIT, a.getEyePosition(), foe.getBoundingBox().getCenter(), 1.2);
            }
        }
        int i = 0;
        for (WkMob e : m.theirs) {
            WkMob near = m.ours.stream().filter(a -> a.state() != WkMob.State.SIT).min(Comparator.comparingDouble(a -> a.distanceToSqr(e))).orElse(null);
            // Its charges can carry a fight out of everybody's sight, and there it would never end.
            Vec3 off = e.position().subtract(p.position()).multiply(1, 0, 1);
            if (m.wave >= 0 && off.length() > 36 && e.position().distanceTo(m.at) > 36) {
                BlockPos b = spot(l, p.position(), p.position().add(off.normalize().scale(20)));
                l.sendParticles(ParticleTypes.POOF, e.getX(), e.getY(.5), e.getZ(), 10, .3, .6, .3, .02);
                e.teleportTo(b.getX() + .5, b.getY(), b.getZ() + .5);
            }
            if (m.wave >= 0) e.setTarget(near == null || (e.contentId().endsWith("eighth_fault") ? m.age / 5 % 2 == 0 : ++i % 3 == 0) ? p : near);
        }
        if (m.wave >= 0) Fx.gauge(p, m.theirs.size(), "The March: " + m.theirs.size() + " mistakes left, " + (m.ours.size() - (int) m.ours.stream().filter(a -> a.state() == WkMob.State.SIT).count()) + " with you");
    }

    private static void end(ServerLevel l, boolean won, ServerPlayer p) {
        March m = march;
        march = null;
        leave(l, m.theirs);
        List<WkMob> ours = List.copyOf(m.ours);
        if (p != null) Fx.gauge(p, 0, "");
        if (!won) {
            leave(l, ours);
            if (p != null && m.wave >= 0) p.displayClientMessage(Component.literal("They go home for soup. Ring again when you are ready."), false);
            return;
        }
        // They stay as they are for a moment, so the second() sweep must still know them.
        March after = march = new March();
        after.leader = m.leader; after.wave = -1; after.age = 48; after.at = m.at; after.ours.addAll(ours);
        for (int i = 0; i < ours.size(); i++) { WkMob a = ours.get(i); Sched.in(4 + i * 3, () -> { if (a.isAlive()) Fx.popup(l, a.getEyePosition().add(0, 1, 0), "HURRAH", 0xFFD890, 1.2f); }); }
        for (ServerPlayer o : l.players()) if (o.position().distanceTo(m.at) < 90) {
            Fx.title(o, Component.literal("Nobody was left behind"), Component.literal("Not one of the old faults is standing"), 8, 60, 20);
            Fx.sound(l, o.position(), Sounds.get("sfx.victory"), 1, 1);
            Hooks.signal(o, P + "marched");
            Feats.earn(o, P + "leader");
            Feats.record(o, P + "march", m.age);
            if (m.peoples.size() == 6) Feats.earn(o, P + "all_six");
            if (m.down.isEmpty()) Feats.earn(o, P + "no_hats");
            give(o, "truce_token", 6 + m.peoples.size() * 2);
        }
    }

    private static boolean horn(ServerPlayer p, ItemStack stack) {
        ServerLevel l = p.serverLevel();
        if (!NS.equals(Worldkeepers.ns(l))) { p.displayClientMessage(Component.literal("It is a long way to the Yard. Nobody hears it."), true); return true; }
        Fx.sound(l, p.position(), Sounds.get("sfx.whistle"), 2, .6f);
        if (march == null) {
            List<Integer> friends = new ArrayList<>();
            for (int n = 1; n <= 6; n++) if (friend(p, n)) friends.add(n);
            March m = march = new March();
            m.leader = p.getUUID(); m.wave = -1; m.at = p.position();
            for (int k = 0; k < 3; k++) join(l, m, friends.isEmpty() ? "deserter" : "soldier_" + friends.get(l.random.nextInt(friends.size())), p.position().add(k * 2 - 2, 0, -3));
            p.getCooldowns().addCooldown(stack.getItem(), 2400);
            Sched.in(60, () -> p.getCooldowns().removeCooldown(stack.getItem()));
            return true;
        }
        if (!p.getUUID().equals(march.leader)) {
            ServerPlayer lead = lead(p.serverLevel(), march);
            if (lead != null && lead != p) { p.displayClientMessage(Component.literal(lead.getScoreboardName() + " leads them. They only listen to one horn."), true); return true; }
            march.leader = p.getUUID();
        }
        p.getCooldowns().addCooldown(stack.getItem(), 40);
        if (p.isShiftKeyDown()) { march.rally = 5; march.order = null; Fx.popup(l, p.getEyePosition().add(0, 1, 0), "TO ME!", 0xE8B23C, 1.6f); return true; }
        march.rally = 0;
        // Helpers also go for something that has not noticed anybody yet.
        List<WkMob> foes = march.wave >= 0 ? march.theirs : near(l, p.position(), 24).stream().filter(e -> !march.ours.contains(e) && !e.contentId().matches(P + "(folk_.*|sitter)") && e.state() != WkMob.State.SIT && Hooks.mayHurt(p, e)).toList();
        march.order = foes.stream().filter(e -> e.getBoundingBox().getCenter().subtract(p.getEyePosition()).normalize().dot(p.getLookAngle()) > .85).min(Comparator.comparingDouble(e -> e.distanceToSqr(p))).orElse(null);
        Fx.popup(l, march.order == null ? p.getEyePosition().add(0, 1, 0) : march.order.getEyePosition().add(0, 1, 0), march.order == null ? "FORWARD!" : "THAT ONE!", 0xE8B23C, 1.8f);
        return true;
    }

    /** wave, with you, against you */
    public static int[] count() {
        return march == null ? new int[]{-2, 0, 0} : new int[]{march.wave, march.ours.size(), march.theirs.size()};
    }

    // --- line posts: pull the halyard, see who minds, and the line carries you

    private static final class Post {
        UUID player;
        final Set<UUID> with = new HashSet<>();
        BlockPos pos;
        int age;
        final List<WkMob> foes = new ArrayList<>();
    }

    private static Post post;

    private static CompoundTag posts(ServerPlayer p) {
        CompoundTag t = Keeper.of(p).tag();
        if (!t.contains("yard_posts")) t.put("yard_posts", new CompoundTag());
        return t.getCompound("yard_posts");
    }

    private static BlockPos halyard(ServerLevel l, BlockPos near) {
        for (BlockPos b : BlockPos.betweenClosed(near.offset(-6, -3, -6), near.offset(6, 3, 6))) if (l.getBlockState(b).is(block("post_flag"))) return b.immutable();
        return null;
    }

    private static long day(ServerLevel l) {
        return l.getDayTime() / 24000 + 1;
    }

    private static void contest(ServerPlayer p, BlockPos pos) {
        ServerLevel l = p.serverLevel();
        if (posts(p).getLong("" + pos.asLong()) > day(l)) { p.displayClientMessage(Component.literal("Still yours. The knot is holding."), true); return; }
        if (post != null) { p.displayClientMessage(Component.literal("One flag at a time."), true); return; }
        post = new Post();
        post.player = p.getUUID();
        post.pos = pos.immutable();
        List<String> mind = new ArrayList<>(List.of("deserter", "scarecut"));
        for (int n = 1; n <= 6; n++) if (Facts.get(p.server, P + "standing_" + n).equals("war")) { mind.set(0, "soldier_" + n); break; }
        for (int i = 0; i < mind.size(); i++) {
            double a = i * Math.PI * 2 / mind.size();
            BlockPos b = l.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.offset((int) (Math.sin(a) * 14), 0, (int) (Math.cos(a) * 14)));
            WkMob m = MobSystem.spawn(l, P + mind.get(i), b);
            if (m == null) continue;
            m.addTag(SOLDIER);
            m.setTarget(p);
            post.foes.add(m);
        }
        Fx.title(p, Component.literal("Somebody minds"), Component.literal("Send them home and the post is yours for three days"), 6, 50, 10);
        Fx.sound(l, p.position(), Sounds.get("sfx.whistle"), 1.5f, .8f);
    }

    private static void contested(ServerLevel l) {
        Post o = post;
        UUID started = o.player;
        ServerPlayer p = standIn(l, o.player, o.with, Vec3.atCenterOf(o.pos), 90);
        o.foes.removeIf(m -> !m.isAlive() || m.state() == WkMob.State.SIT);
        if (p != null) o.player = p.getUUID();
        boolean away = p == null;
        if (!o.foes.isEmpty() && !away && ++o.age < 180) return;
        post = null;
        if (!o.foes.isEmpty()) { leave(l, o.foes); if (p != null) p.displayClientMessage(Component.literal("The flag comes down again. Nobody saw who did it."), false); return; }
        if (p == null) return;
        int n = 7;
        for (int i = 1; i <= 6; i++) if (Facts.get(l.getServer(), P + "standing_" + i).matches("sworn|welcome")) n = i;
        for (int i = 1; i <= 6; i++) if (Facts.get(l.getServer(), P + "standing_" + i).equals("sworn")) n = i;
        for (BlockPos b : BlockPos.betweenClosed(o.pos.offset(-9, 4, -9), o.pos.offset(9, 12, 9))) {
            String id = BuiltInRegistries.BLOCK.getKey(l.getBlockState(b).getBlock()).toString();
            if (id.equals("minecraft:white_wool") || id.matches(P + "flag_[1-7]")) l.setBlockAndUpdate(b, block("flag_" + n).defaultBlockState());
        }
        List<ServerPlayer> won = new ArrayList<>();
        for (ServerPlayer q : l.players()) if (!q.isSpectator() && o.pos.closerToCenterThan(q.position(), 90)) won.add(q);
        ServerPlayer starter = l.getServer().getPlayerList().getPlayer(started);
        if (starter != null && starter.level() == l && starter.isAlive() && !won.contains(starter)) won.add(starter);
        for (ServerPlayer q : won) {
            posts(q).putLong("" + o.pos.asLong(), day(l) + 3);
            Fx.title(q, Component.literal("The post changes hands"), Component.literal("Speak into the tube to ride the line"), 6, 50, 10);
            Fx.sound(l, q.position(), Sounds.get("sfx.victory"), 1, 1);
            Feats.count(q, P + "lines", 1);
            give(q, "truce_token", 4);
        }
    }

    /** A held post and the tubes at the Coupling are one line. */
    static boolean tube(ServerPlayer p, BlockPos pos) {
        ServerLevel l = p.serverLevel();
        BlockPos here = halyard(l, pos), to = null;
        CompoundTag held = posts(p);
        Vec3 land;
        if (here != null) {
            if (held.getLong("" + here.asLong()) <= day(l)) { p.displayClientMessage(Component.literal("Dead. Whoever hangs the flag here gets an answer."), true); return true; }
            Keeper.of(p).tag().putLong("yard_line", here.asLong());
            to = WorldSystem.find(p.server, P + "coupling_door");
            if (to == null) return false;
            land = Vec3.atBottomCenterOf(to);
        } else {
            long last = Keeper.of(p).tag().getLong("yard_line");
            if (last == 0 || held.getLong("" + last) <= day(l)) return false;
            if (!p.isShiftKeyDown()) { p.displayClientMessage(Component.literal("Your post is on the line. Sneak and speak to be put through."), true); return false; }
            to = BlockPos.of(last);
            land = Vec3.atBottomCenterOf(to).add(1, 0, -1);
        }
        Vec3 there = land;
        BlockPos at = to;
        Fx.popup(l, p.getEyePosition().add(0, 1, 0), "PUT ME THROUGH", 0xE8762C, 1.5f);
        Fx.sound(l, p.position(), Sounds.get("sfx.steam"), 1.4f, 1.2f);
        Sched.in(16, () -> {
            if (!p.isAlive() || p.level() != l) return;
            l.getChunk(at);
            p.teleportTo(there.x, there.y + .1, there.z);
            p.fallDistance = 0;
            Fx.sound(l, p.position(), Sounds.get("sfx.pop"), 1, .8f);
        });
        return true;
    }

    // --- six disciplines

    private static final String[] ROUND = {"QUICK", "HEAVY", "BEHIND", "WIDE", "FAR", "ANYTHING, BUT NEVER TWICE"}, SHOUT = {"Sendword's round! Short and quick, and mind the hat!", "The Second Opinion's round! Jump, then hit! They have a paper on it!", "Fort Reply's round! Get BEHIND them!", "Arkell's round! Three at one blow, or it's not a blow!", "Together's round! From AFAR! Everybody throws something!", "Homefire's round! Everything you've got, and NEVER THE SAME TWICE!"};

    /** True when the hit belongs to the games: nobody learns anything there. */
    static boolean scored(ServerPlayer p, WkMob m, int habit) {
        Games g = games;
        if (g == null || !g.cast.contains(m)) return false;
        boolean good = g.round == 5 ? habit != g.last : habit == g.round;
        g.last = habit;
        int points = good ? 10 : 1;
        g.score += points;
        Fx.popup(p.serverLevel(), m.getEyePosition().add(0, .8, 0), "+" + points, good ? 0xFFD890 : 0x9A9A9A, good ? 1.4f : .9f);
        return true;
    }

    private static void games(ServerPlayer p, BlockPos pos) {
        ServerLevel l = p.serverLevel();
        if (games != null) { p.displayClientMessage(Component.literal("Somebody is already in the ring."), true); return; }
        games = new Games();
        games.player = p.getUUID();
        games.at = Vec3.atBottomCenterOf(pos);
        games.round = -1;
        Fx.sound(l, games.at, Sounds.get("sfx.bell"), 2, 1.3f);
    }

    private static void play(ServerLevel l) {
        Games g = games;
        ServerPlayer p = standIn(l, g.player, g.with, g.at, 45);
        if (p == null) { games = null; leave(l, g.cast); return; }
        g.player = p.getUUID();
        g.cast.removeIf(m -> !m.isAlive());
        if (--g.left < 0) {
            leave(l, g.cast);
            g.cast.clear();
            if (++g.round > 5) {
                games = null;
                for (ServerPlayer o : l.players()) if (!o.isSpectator() && o.position().distanceTo(g.at) < 45 && (o.getUUID().equals(p.getUUID()) || o.getUUID().equals(g.player) || g.with.contains(o.getUUID()))) prizes(o, g.score);
                return;
            }
            g.left = 16;
            g.last = -1;
            for (ServerPlayer o : l.players()) if (!o.isSpectator() && o.position().distanceTo(g.at) < 45) Fx.title(o, Component.literal(ROUND[g.round]), Component.literal("Colin: " + SHOUT[g.round]), 4, 40, 8);
            Fx.sound(l, g.at, Sounds.get("sfx.whistle"), 1.5f, 1.2f);
            return;
        }
        while (g.left < 15 && g.cast.size() < 5) {
            double a = l.random.nextDouble() * Math.PI * 2;
            WkMob m = put(l, "understudy", g.at, g.at.add(Math.sin(a) * 13, 0, Math.cos(a) * 13));
            if (m == null) break;
            m.setTarget(p);
            g.cast.add(m);
        }
        if (g.left == 8 && g.score > 60) {
            String cheer = "Colin: " + List.of("OH, that's a LOVELY one!", "The Second is taking NOTES!", "Rudge is on his FEET!", "They've put down their SOUP!").get(l.random.nextInt(4));
            for (ServerPlayer o : l.players()) if (!o.isSpectator() && o.position().distanceTo(g.at) < 45) o.displayClientMessage(Component.literal(cheer), false);
        }
        for (ServerPlayer o : l.players()) if (!o.isSpectator() && o.position().distanceTo(g.at) < 45) Fx.gauge(o, g.left, ROUND[g.round] + ", " + g.score + " points");
    }

    public static void prizes(ServerPlayer p, int score) {
        Fx.gauge(p, 0, "");
        boolean best = Feats.record(p, P + "disciplines", score);
        Fx.title(p, Component.literal(score + " points"), Component.literal(score >= 450 ? "All six are clapping. At the same time" : best ? "Your best yet. Colin has lost his voice" : "Colin: And the crowd goes... mild!"), 8, 70, 20);
        Fx.sound(p.level(), p.position(), Sounds.get(score >= 150 ? "sfx.victory" : "sfx.bell_small"), 1, 1);
        if (score >= 150) Hooks.signal(p, P + "games_150");
        if (score >= 400) Feats.earn(p, P + "disciplined");
        int today = (int) (p.level().getDayTime() / 24000) + 1;
        CompoundTag t = Keeper.of(p).tag();
        if (score < 150 || t.getInt("yard_games") == today) return;
        t.putInt("yard_games", today);
        give(p, "fort_biscuit", 4);
        give(p, "truce_token", 4);
        if (score >= 300) give(p, "proofsteel", 2);
        if (score >= 450) give(p, "hard_lesson", 1);
    }

    // --- things to pull, tie and hold

    private static final String[][] ROPES = {{"homefire_basket", "homefire_basket_top"}, {"arm_basket", "crown_basket"}};

    /** The two great lifts go sideways too, so their ends are named. Any other basket has its partner right above or below. */
    public static BlockPos otherEnd(ServerLevel l, BlockPos pos) {
        for (String[] rope : ROPES) for (int i = 0; i < 2; i++) if (pos.equals(WorldSystem.find(l.getServer(), P + rope[i]))) return WorldSystem.find(l.getServer(), P + rope[1 - i]);
        for (BlockPos b : BlockPos.betweenClosed(pos.offset(-6, -170, -6), pos.offset(6, 170, 6))) if (Math.abs(b.getY() - pos.getY()) > 5 && l.isInWorldBounds(b) && l.getBlockState(b).is(block("basket"))) return b.immutable();
        return null;
    }

    private static void uses() {
        Hooks.use(P + "march", (p, l, pos, stack) -> { ring(p); return true; });
        Hooks.use(P + "post", (p, l, pos, stack) -> { contest(p, pos); return true; });
        Hooks.use(P + "games", (p, l, pos, stack) -> { games(p, pos); return true; });
        Hooks.use(P + "horn", (p, l, pos, stack) -> horn(p, stack));
        Hooks.use(P + "lift", (p, l, pos, stack) -> {
            BlockPos other = otherEnd(l, pos);
            if (other == null) { p.displayClientMessage(Component.literal("The rope goes up, and nothing is on the other end."), true); return true; }
            Fx.sound(l, p.position(), Sounds.get("sfx.creak"), 1.2f, 1);
            l.getChunk(other);
            p.teleportTo(other.getX() + .5, other.getY() + .6, other.getZ() + .5);
            p.fallDistance = 0;
            Fx.sound(l, p.position(), Sounds.get("sfx.bell_small"), 1, 1.2f);
            return true;
        });
        Hooks.use(P + "rack", (p, l, pos, stack) -> {
            WkMob m = boss(l, pos, "dummy");
            if (m == null) { p.displayClientMessage(Component.literal("Here they keep what they already know. It is all labelled."), true); return true; }
            if (!cool(l, pos, 400)) { p.displayClientMessage(Component.literal("The rack is empty for now."), true); return true; }
            String id = BuiltInRegistries.BLOCK.getKey(l.getBlockState(pos).getBlock()).getPath();
            SeventhExpedition.teach(l, m, id.charAt(id.length() - 1) - '0');
            m.stagger(30);
            Fx.line(l, ParticleTypes.CRIT, Vec3.atCenterOf(pos), m.getEyePosition(), .5);
            return true;
        });
        Hooks.use(P + "brake", (p, l, pos, stack) -> {
            WkMob m = boss(l, pos, "argument");
            Fx.sound(l, Vec3.atCenterOf(pos), Sounds.get("sfx.gear"), 1.4f, .8f);
            if (m == null || !cool(l, pos, 160)) return true;
            boolean both = COOL.entrySet().stream().anyMatch(e -> !e.getKey().equals(pos) && e.getValue() > l.getGameTime() && e.getKey().closerThan(pos, 60) && l.getBlockState(e.getKey()).is(block("brake")));
            Fx.popup(l, m.getEyePosition().add(0, 2, 0), both ? "JAMMED" : "HALF STUCK. THE OTHER ONE!", 0xE8762C, 1.8f);
            if (both) { m.stagger(120); COOL.keySet().removeIf(b -> b.closerThan(pos, 60)); COOL.put(pos.immutable(), l.getGameTime() + 400); Fx.shake(l, m.position(), 40, 1.4f, 14); }
            return true;
        });
        Hooks.use(P + "tie", (p, l, pos, stack) -> {
            WkMob m = boss(l, pos, "ilse");
            if (m == null) { p.displayClientMessage(Component.literal("Seven strands. All tight."), true); return true; }
            if (!cool(l, pos, 500)) return true;
            Fx.popup(l, Vec3.atCenterOf(pos).add(0, 1, 0), "TIED", 0x8FC98F, 1.5f);
            Fx.sound(l, Vec3.atCenterOf(pos), Sounds.get("sfx.string"), 1.2f, 1.2f);
            m.stagger(m.phase() >= 2 ? 45 : 20);
            m.say(m.phase() >= 2 ? "That's... a good knot. Who taught you that knot?" : "Leave those alone.");
            return true;
        });
        Hooks.use(P + "flare", (p, l, pos, stack) -> {
            if (!cool(l, pos, 600)) { p.displayClientMessage(Component.literal("Still smoking."), true); return true; }
            Vec3 at = Vec3.atCenterOf(pos);
            Fx.sphere(l, ParticleTypes.FLAME, at.add(0, 2, 0), 3, 60);
            Fx.sound(l, at, Sounds.get("sfx.steam"), 1.4f, 1.3f);
            for (WkMob m : near(l, at, 9)) if (Hooks.mayHurt(p, m) && m.getTarget() != null) m.stagger(30);
            return true;
        });
        Hooks.use(P + "hold", (p, l, pos, stack) -> {
            Fx.sound(l, Vec3.atCenterOf(pos), Sounds.get("sfx.gear"), 1.2f, 1.1f);
            WkMob m = boss(l, pos, "regulator");
            int n = mouth(p, pos);
            if (m == null || n == 0) return true;
            HELD.put(n, l.getGameTime() + 700);
            Fx.popup(l, Vec3.atCenterOf(pos).add(0, 1.4, 0), "LINE " + n + " HELD", 0x8FC98F, 1.4f);
            int all = 0;
            for (int i = 1; i <= 6; i++) if (held(l, i)) all++;
            if (all == 6) { Feats.earn(p, P + "six_wheels"); HELD.clear(); m.stagger(160); Fx.popup(l, m.getEyePosition().add(0, 3, 0), "PRESSURE NORMAL", 0x8FC98F, 2.2f); }
            return true;
        });
    }

    private static int mouth(ServerPlayer p, BlockPos pos) {
        for (int n = 1; n <= 6; n++) { BlockPos b = WorldSystem.find(p.server, P + "mouth_" + n); if (b != null && b.closerThan(pos, 7)) return n; }
        return 0;
    }

    static boolean held(ServerLevel l, int n) {
        return HELD.getOrDefault(n, 0L) > l.getGameTime();
    }

    // --- encores

    private static void attacks() {
        Hooks.attack(P + "all_racks", (m, t, atk, tick) -> {
            ServerLevel l = (ServerLevel) m.level();
            if (tick % 16 == 0 && tick < 96) { SPOT.put(m.getUUID(), t.position()); Danger.ring(l, t.position(), 3.4, 16, 0xD0A045); Fx.popup(l, m.getEyePosition().add(0, 1, 0), ROUND[tick / 16].split(",")[0], 0xD0A045, 1.5f); }
            if (tick % 16 == 15 && SPOT.get(m.getUUID()) != null) SeventhExpedition.blast(l, m, SPOT.get(m.getUUID()), 3.4, Content.num(atk, "power", 1) * .7, "TOK", 0xD0A045);
            if (tick >= 96) SPOT.remove(m.getUUID());
            return tick >= 96;
        });
        Hooks.attack(P + "wrong_side", (m, t, atk, tick) -> {
            ServerLevel l = (ServerLevel) m.level();
            int side = tick < 26 ? -1 : 1;
            if (tick == 0 || tick == 26) { Danger.cone(l, m.position(), side * 90, 24, 180, 24, side < 0 ? 0x5C6064 : 0xE8762C); Fx.popup(l, m.position().add(0, 9, 0), side < 0 ? "NOT LEFT" : "NOT RIGHT", 0xE8762C, 2); }
            if (tick != 24 && tick != 50) return tick > 51;
            // Yaw 90 looks west, so the first half is the eastern one.
            for (ServerPlayer p : l.players()) if (p.distanceTo(m) < 24 && (p.getX() - m.getX()) * side < 0 && m.strike(p, Content.num(atk, "power", 1))) Fx.push(p, new Vec3(-side * .8, .4, 0));
            Fx.shake(l, m.position(), 40, 1.2f, 12);
            Fx.sound(l, m.position(), Sounds.get("sfx.slam"), 2, .7f);
            return false;
        });
        Hooks.attack(P + "all_lines", (m, t, atk, tick) -> {
            ServerLevel l = (ServerLevel) m.level();
            for (int n = 1; n <= 6; n++) {
                int start = (n - 1) * 12;
                if (tick != start && tick != start + 24) continue;
                Vec3 from = SeventhExpedition.mouth(m, n), dir = m.position().subtract(from).multiply(1, 0, 1).normalize();
                if (held(l, n)) { if (tick == start) Fx.popup(l, from.add(0, 3, 0), "HELD", 0x8FC98F, 1.5f); continue; }
                if (tick == start) { Danger.line(l, from, Math.toDegrees(Math.atan2(-dir.x, dir.z)), 44, 4, 24, 0xD9483B); continue; }
                for (int i = 0; i < 44; i += 3) l.sendParticles(ParticleTypes.CLOUD, from.x + dir.x * i, from.y + 1, from.z + dir.z * i, 4, 1, .5, 1, .05);
                Fx.sound(l, from, Sounds.get("sfx.steam"), 1.6f, .7f);
                for (ServerPlayer p : l.players()) {
                    Vec3 to = p.position().subtract(from);
                    double along = to.dot(dir);
                    if (along > 0 && along < 44 && to.subtract(dir.scale(along)).multiply(1, 0, 1).length() < 2.3 && m.strike(p, Content.num(atk, "power", 1))) Fx.push(p, dir.add(0, .4, 0));
                }
            }
            return tick >= 86;
        });
    }
}
