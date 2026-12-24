package dev.worldkeepers.worlds;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.block.BlockSystem;
import dev.worldkeepers.combat.Armour;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.story.Quests;
import dev.worldkeepers.story.StorySystem;
import dev.worldkeepers.ui.Feats;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.*;

/** Again: your last ten seconds walk beside you as a copy. Plus everything that needs one: bells, mats, exhibits with one change, and a boss who does it back. */
final class Museum {
    private static final String NS = "museum:";
    private static final int LENGTH = 200, ROPES = 120, MATS = 40;
    /** One turn of the hand in the Closed Wing: 46 blocks between the ropes, and a copy needs ten seconds. */
    private static final int ROUND = 480;
    private static final int GOLD = 0xF2C14E, RED = 0xB0303F, WHITE = 0xF4F1E8;

    private record Frame(Vec3 pos, float yaw, float pitch, boolean crouch, boolean swing, BlockPos used, float health) {}

    private static final class Track {
        final Deque<Frame> frames = new ArrayDeque<>();
        ResourceKey<Level> where;
        BlockPos used;

        /** Where the player was that many ticks ago, or as long ago as is known. */
        Frame ago(int ticks) {
            Iterator<Frame> it = frames.descendingIterator();
            Frame f = null;
            for (int i = 0; i <= ticks && it.hasNext(); i++) f = it.next();
            return f;
        }

        float best() {
            return (float) frames.stream().mapToDouble(Frame::health).max().orElse(0);
        }
    }

    private static final class Echo {
        final WkMob body, boss;
        final UUID owner;
        final List<Frame> frames;
        int at;
        boolean pulled, stood;

        Echo(WkMob body, WkMob boss, UUID owner, List<Frame> frames) {
            this.body = body;
            this.boss = boss;
            this.owner = owner;
            this.frames = frames;
        }
    }

    /** Two bells or two mats, one player. gate: shutters around that point open. signal: what quests hear. */
    private record Pair(String signal, String a, String b, String gate, int window) {}

    private static final List<Pair> PAIRS = List.of(
            new Pair("museum:hall", "hall_bell_a", "hall_bell_b", "hall_gate", ROPES),
            new Pair("museum:lighthouse", "lh_a", "lh_b", "lh_gate", MATS),
            new Pair("museum:stores", "st_a", "st_b", "st_gate", MATS),
            new Pair("museum:beam", "beam_a", "beam_b", "beam_gate", MATS));
    private static final List<String> BELLS = List.of("hall_bell_a", "hall_bell_b", "closed_three", "closed_nine"), PLATES = List.of("lh_a", "lh_b", "st_a", "st_b", "beam_a", "beam_b");
    private static final List<String> SMALL = List.of("ferry", "oven", "pond", "bees"), ROOMS = List.of("ferry", "oven", "pond", "bees", "school", "fut_sun", "fut_tea", "fut_moon");
    private static final List<String> WORLDS = List.of("buried_sun", "last_migration", "sleeping_kingdom", "bone_orchard", "borrowed_moon", "seventh_expedition", "false_heaven", "workshop", "museum");
    /** Three endings for each small disaster: good, odd, worse. */
    private static final Map<String, String[][]> ENDINGS = Map.of(
            "ferry", new String[][]{{"Lew sees the tree. He leans on the pole.", "Everybody is over by four. Nobody looks back at the water."}, {"The boat tips. The rope holds.", "Everyone is wet, everyone is furious, everyone is alive."}, {"Without the trunk she rides high. The tree goes under her.", "Go in again."}},
            "oven", new String[][]{{"Mrs Pound reaches for her apron. It is not there. She turns round.", "The buns are a little dark. That is all that is ever said about it."}, {"A pigeon comes in. Mrs Pound turns round to shout at it.", "The buns are charcoal. The pigeon stays."}, {"Water, on hot fat, by a sack of flour.", "Go in again. Quickly."}},
            "pond", new String[][]{{"Alfie reads it out loud. E, D, G, E.", "He sits down on the bank and is bored all afternoon. It is a lovely afternoon."}, {"The dog gets there first. The dog goes in.", "The dog gets out. Alfie is carrying the dog home. Neither of them will say what happened."}, {"The rope is very good. The tree is not.", "Go in again."}},
            "bees", new String[][]{{"The hum goes round the back, and gets lower.", "Cyril never knows. He has his lunch."}, {"They like the hat. They like it more than the hives.", "Cyril walks home with no hat. He tells everybody it was his idea."}, {"That was the other hum.", "Go in again. Run."}});
    private static final Map<String, String> ENTER = Map.of("ferry", "museum:enter_ferry", "school", "museum:enter_school");
    private static final Map<String, String> SAVED = Map.of("ferry", "museum:saved_ferry", "oven", "museum:saved_oven", "pond", "museum:saved_pond", "bees", "museum:saved_bees");
    private static final Map<String, String[]> LABELS = new HashMap<>();

    static {
        LABELS.put("7", new String[]{"The day the Lamp was late.", "Lamp, wich was not a lamp.", "City, in winter. One coat, drying.", "Hook. The rota is on the left."});
        LABELS.put("8", new String[]{"Eight lamps. The last is out. Nobody has turned round to look.", "Road, at night. A little shorter each time.", "Signpost. Do check the distances. They grow.", "Crossroads. It is his turn. It is not, it is hers."});
        LABELS.put("9", new String[]{"Everyone breathes in time. Once a minute, nobody does.", "Chair, turned to the window.", "Bed. Unmade, at last.", "Two people, one lamp."});
        LABELS.put("10", new String[]{"What nobody got round to.", "Workbench, under a cloth.", "Workbench, bare. Small footprints.", "Workbench, in use. It is a mess. Please leave it."});
        LABELS.put("11", new String[]{"(The label is turned to the wall.)", "Model of a city. New crack in the glass.", "Stand, empty. One very small sock.", "Model of a city. Another window lit, every evening."});
        LABELS.put("1", new String[]{"Not yet acquired.", "Not yet acquired.", "Not yet acquired.", "Not yet acquired."});
        LABELS.put("2", new String[]{"This one is about us. We would rather not say.", "Desk. Lamp. She does not look up.", "Door, shut. The key is in it.", "Sign-in book. Full. There is another one underneath."});
        LABELS.put("3", new String[]{"One rib. The names have slid off into the grass.", "Table, laid by a child. Dust on the big chairs.", "Field. Nothing is written on it.", "Room of people. One is speaking, one is correcting her."});
        LABELS.put("4", new String[]{"Street corner, silver, in barley. Who does the boot belong to?", "Globe. On loan.", "Tide table, mostly rubbed out.", "Signature book. The pen is on a string. We know about pens."});
        LABELS.put("5", new String[]{"Seven fires. Six are cold. Is that your bag?", "Six wheels, six old people. The chairs behind them are empty.", "Accident in a workshop. Then a bigger one.", "Control room. Someone is late. The others wait."});
    }

    private static final Map<UUID, Track> TRACKS = new HashMap<>();
    private static final List<Echo> ECHOES = new ArrayList<>();
    private static final Map<String, Long> PRESSED = new HashMap<>(), OPENED = new HashMap<>();
    private static final Map<String, UUID> PRESSED_BY = new HashMap<>();
    private static final Map<String, BlockPos> POINTS = new HashMap<>();
    private static final Map<UUID, Long> BOOST = new HashMap<>(), HANDED = new HashMap<>(), NUDGED = new HashMap<>();
    private static final Map<UUID, Integer> STAND = new HashMap<>();
    private static final Map<UUID, Set<UUID>> KNOWN = new HashMap<>();
    /** What an attack remembers between its ticks, by creature. */
    private static final Map<UUID, Map<UUID, Vec3>> SPOTS = new HashMap<>();
    private static final Map<UUID, Float> WOUNDS = new HashMap<>();
    private static final Set<UUID> STOPPED = new HashSet<>();

    private Museum() {}

    static void init() {
        MuseumExtra.init();
        MuseumRelics.init();
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            server.getPlayerList().getPlayers().forEach(Museum::record);
            ECHOES.removeIf(e -> !walk(server, e));
        });
        ServerLifecycleEvents.SERVER_STARTED.register(Museum::derive);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            for (Map<?, ?> m : List.of(TRACKS, PRESSED, PRESSED_BY, OPENED, POINTS, BOOST, HANDED, NUDGED, STAND, KNOWN, SPOTS, WOUNDS)) m.clear();
            ECHOES.clear();
            STOPPED.clear();
        });
        // A copy that was saved with its chunk has nobody to follow any more.
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (entity.getTags().contains("museum_echo") && ECHOES.stream().noneMatch(e -> e.body == entity)) entity.discard();
        });
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            Block b = level.getBlockState(hit.getBlockPos()).getBlock();
            if (player instanceof ServerPlayer p && hand == InteractionHand.MAIN_HAND && (b instanceof LeverBlock || b instanceof ButtonBlock)) track(p).used = hit.getBlockPos().immutable();
            return InteractionResult.PASS;
        });
        Facts.onChange((server, key, old, now) -> derive(server));

        Hooks.rule("museum", new Hooks.Rule() {
            @Override
            public void tick(ServerPlayer p) {
                Museum.tick(p);
            }

            @Override
            public void leave(ServerPlayer p) {
                MuseumExtra.left(p);
            }
        });
        Hooks.use(NS + "again", (p, level, pos, stack) -> again(p));
        Hooks.use(NS + "ticket", (p, level, pos, stack) -> p.isShiftKeyDown() ? travel(p) : again(p));
        Hooks.use(NS + "rope", (p, level, pos, stack) -> {
            String bell = nearest(level, BELLS, pos, 6);
            // The ticket held against the second rope sends the copy. The click after that rings.
            if (bell != null && isTicket(stack) && !copied(p) && waiting(p) == 0 && other(bell).equals(recorded(p))) return again(p);
            track(p).used = pos.immutable();
            pull(level, pos, p);
            if (bell != null && wanted(level, bell) && !rung(level, other(bell))) tell(p, copied(p) ? "Not yet. Right-click this rope again when your copy rings rope " + number(other(bell)) + "."
                    : "Rope " + number(bell) + " rings. Run to rope " + number(other(bell)) + " and right-click it with the Day Ticket in your hand.");
            return true;
        });
        // Crouched, the ticket travels. Not away from the bell it is held against.
        for (String use : List.of("rope", "enter", "one", "two", "three")) BlockSystem.TAKES.put(NS + use, (state, stack) -> isTicket(stack));
        Quests.DETOUR.put("museum", Museum::detour);
        Quests.MOVES.put(NS + "nobody_opened dig", p -> room(p.server, p.blockPosition()).equals("school") ? DIGS.stream().map(d -> point(p.server, d)).filter(d -> d != null && !p.level().getBlockState(d).isAir())
                .min(Comparator.comparingDouble(d -> d.distSqr(p.blockPosition()))).map(d -> GlobalPos.of(p.level().dimension(), d)).orElse(null) : null);
        Hooks.onSignal((p, id, count) -> {
            if (id.equals(NS + "ticket")) StorySystem.toast(p, "how", "Day Ticket", TICKET, List.of());
        });
        Hooks.use(NS + "enter", (p, level, pos, stack) -> enter(p, level, pos));
        Hooks.use(NS + "one", (p, level, pos, stack) -> change(p, level, pos, 1));
        Hooks.use(NS + "two", (p, level, pos, stack) -> change(p, level, pos, 2));
        Hooks.use(NS + "three", (p, level, pos, stack) -> change(p, level, pos, 3));
        Hooks.use(NS + "dig", Museum::dig);
        Hooks.use(NS + "white_crate", Museum::crate);
        Hooks.use(NS + "label", (p, level, pos, stack) -> label(p, pos));
        Hooks.use(NS + "clock", (p, level, pos, stack) -> {
            Fx.popup(level, pos.getCenter().add(0, 1, 0), "5:" + (41 + level.random.nextInt(9)), GOLD);
            sound(level, pos.getCenter(), "sfx.hum_bell_" + (1 + level.random.nextInt(7)), 1);
            return true;
        });
        Hooks.use(NS + "opera", (p, level, pos, stack) -> {
            if (p.getCooldowns().isOnCooldown(stack.getItem())) return true;
            p.getCooldowns().addCooldown(stack.getItem(), 200);
            level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(48), e -> e instanceof Enemy || e instanceof WkMob && Hooks.mayHurt(p, e)).forEach(e -> e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 160)));
            sound(level, p.position(), "sfx.ding", 1.4f);
            return true;
        });
        Hooks.use(NS + "scone", (p, level, pos, stack) -> {
            float then = track(p).best();
            if (then <= p.getHealth()) {
                tell(p, "Nothing to give back. It is only a scone.");
                return true;
            }
            p.setHealth(Math.min(then, p.getMaxHealth()));
            stack.consume(1, p);
            sound(level, p.position(), "sfx.heal", 1);
            Fx.popup(level, p.position().add(0, 2.2, 0), "AS YOU WERE", GOLD);
            return true;
        });

        effects();
        Hooks.attack(NS + "step_back", (m, t, json, tick) -> stepBack(m, tick));
        Hooks.attack(NS + "cordon", (m, t, json, tick) -> cordon(m, t, tick));
        Hooks.attack(NS + "as_it_was", (m, t, json, tick) -> asItWas(m));
        Hooks.attack(NS + "closing", (m, t, json, tick) -> closing(m, tick));
        Hooks.attack(NS + "rings_in", (m, t, json, tick) -> rings(m, tick, new int[][]{{3}, {2}, {1}, {0}}));
        Hooks.attack(NS + "rings_out", (m, t, json, tick) -> rings(m, tick, new int[][]{{0}, {1}, {2}, {3}}));
        Hooks.attack(NS + "rings_two", (m, t, json, tick) -> rings(m, tick, new int[][]{{0, 2}, {1, 3}, {0, 3}, {1, 2}}));
        Hooks.attack(NS + "be_seated", (m, t, json, tick) -> marked(m, tick, 2.3, 0xF3D98B, p -> {
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 45, 5));
            m.strike(p, .9);
            Fx.popup(level(m), p.position().add(0, 2.2, 0), "SEATED", GOLD);
        }));
        Hooks.attack(NS + "lift", (m, t, json, tick) -> marked(m, tick, 4.5, 0xE8C33B, p -> {
            m.strike(p, .6);
            p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 90));
            Fx.launch(p, new Vec3(0, 1.5, 0));
            Fx.popup(level(m), p.position().add(0, 2.2, 0), "UP!", GOLD);
        }));
    }

    // ------------------------------------------------------------ the recorder and the copy

    private static Track track(ServerPlayer p) {
        return TRACKS.computeIfAbsent(p.getUUID(), k -> new Track());
    }

    private static void record(ServerPlayer p) {
        Track t = track(p);
        Frame last = t.frames.peekLast();
        if (t.where != p.level().dimension() || !p.isAlive() || last != null && last.pos.distanceToSqr(p.position()) > 100) t.frames.clear();
        t.where = p.level().dimension();
        if (!p.isAlive() || p.isSpectator()) return;
        t.frames.add(new Frame(p.position(), p.getYRot(), p.getXRot(), p.isShiftKeyDown(), p.swinging && p.swingTime <= 1, t.used, p.getHealth()));
        t.used = null;
        if (t.frames.size() > LENGTH) t.frames.poll();
    }

    static Vec3 ago(ServerPlayer p, int ticks) {
        Frame f = track(p).ago(ticks);
        return f == null ? null : f.pos;
    }

    private static int pause(ServerPlayer p) {
        return p.level().dimension() == Worldkeepers.dimension("museum") ? LENGTH : 1200;
    }

    /** Ticks until the ticket is good again. Game time can jump back when a world is copied. */
    private static long waiting(ServerPlayer p) {
        long left = Keeper.of(p).tag().getLong("museum_again") - p.server.overworld().getGameTime();
        return left > 1200 ? 0 : Math.max(0, left);
    }

    private static final String TICKET = "Right-click: a grey copy of you repeats your last 10 seconds. It rings bells and stands on brass mats for you.\nSneak and right-click: takes you to the Cloakroom, from anywhere.\nSneak and right-click in the museum hall: takes you back to where you were.";

    private static boolean isTicket(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().equals(NS + "day_ticket");
    }

    private static boolean copied(ServerPlayer p) {
        return ECHOES.stream().anyMatch(e -> e.boss == null && e.owner.equals(p.getUUID()));
    }

    /** The bell this player rang last, if a copy would still show it. */
    private static String recorded(ServerPlayer p) {
        for (Iterator<Frame> it = track(p).frames.descendingIterator(); it.hasNext(); ) {
            BlockPos used = it.next().used;
            String bell = used == null ? null : nearest(p.serverLevel(), BELLS, used, 6);
            if (bell != null) return bell;
        }
        return null;
    }

    /** Whether a copy would stand on that mat. */
    private static boolean stood(ServerPlayer p, String mat) {
        BlockPos at = point(p.server, mat);
        return at != null && track(p).frames.stream().anyMatch(f -> BlockPos.containing(f.pos).distSqr(at) <= 2);
    }

    /** The pair this bell or mat belongs to, as long as its gate is shut. */
    private static Pair shut(ServerLevel level, String name) {
        for (Pair pair : PAIRS) if (pair.a.equals(name) || pair.b.equals(name)) {
            BlockPos gate = point(level.getServer(), pair.gate);
            return gate != null && !level.getBlockState(gate).isAir() ? pair : null;
        }
        return null;
    }

    /** Whether this bell has something to do now. */
    private static boolean wanted(ServerLevel level, String bell) {
        return shut(level, bell) != null || bell.startsWith("closed_") && MobSystem.find(level, NS + "attendant") != null;
    }

    private static int number(String name) {
        return (BELLS.contains(name) ? BELLS : PLATES).indexOf(name) % 2 + 1;
    }

    /** Says what to do on a brass mat, while the gate it belongs to is shut. */
    private static void mats(ServerPlayer p, ServerLevel level) {
        String mat = id(level.getBlockState(p.blockPosition())).equals(NS + "slow_mat") ? nearest(level, PLATES, p.blockPosition(), 3) : null;
        if (mat == null || shut(level, mat) == null) {
            STAND.remove(p.getUUID());
            return;
        }
        int n = STAND.merge(p.getUUID(), 1, Integer::sum), to = number(other(mat));
        if (copied(p)) {
            if (n % 20 == 1) tell(p, "Stay on this mat until your copy stands on mat " + to + ".");
        } else if (n % 20 == 1 && stood(p, other(mat))) tell(p, "Use the Day Ticket now, and stay on this mat.");
        else if (n == 1) tell(p, "Mat " + number(mat) + ". Stand here for 3 seconds.");
        else if (n == 20 || n == 40) Fx.popup(level, p.position().add(0, 2.3, 0), n == 20 ? "2" : "1", GOLD);
        else if (n >= 60 && n % 40 == 20 && !stood(p, other(mat))) {
            Fx.popup(level, p.position().add(0, 2.3, 0), "RUN!", GOLD, 1.4f);
            tell(p, "Now run to mat " + to + " and use the Day Ticket there. You have 10 seconds.");
        }
    }

    private static boolean again(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        String near = nearest(level, BELLS, p.blockPosition(), 6), rang = recorded(p), mat = nearest(level, PLATES, p.blockPosition(), 1.5);
        // A copy that would do nothing here costs nothing either.
        if (waiting(p) == 0 && !copied(p)) {
            if (shut(level, near) != null && rang == null) return no(p, "Your copy repeats your last 10 seconds, and you rang no bell in them. Right-click rope " + number(other(near)) + ", then run back here.");
            if (shut(level, mat) != null && !stood(p, other(mat))) return no(p, "Your copy repeats your last 10 seconds. Stand on mat " + number(other(mat)) + " for 3 seconds, then run back here.");
        }
        long left = waiting(p);
        Track t = track(p);
        if (left > 0 || t.frames.size() < 20) {
            tell(p, left > 0 ? "Your copy is still busy. " + (left / 20 + 1) + " s" : "You have not done anything yet.");
            sound(p.serverLevel(), p.position(), "sfx.deny", 1);
            return false;
        }
        if (!send(p.serverLevel(), p, null)) return false;
        Keeper.of(p).tag().putLong("museum_again", p.server.overworld().getGameTime() + pause(p));
        Hooks.signal(p, NS + "again");
        Fx.popup(p.serverLevel(), t.frames.peekFirst().pos.add(0, 2.3, 0), "AGAIN", WHITE);
        if (near != null && rang != null && wanted(level, near)) tell(p, near.equals(rang) ? "Your copy is coming. Run to rope " + number(other(rang)) + " and right-click it when your copy rings this one."
                : "Your copy is coming. Right-click this rope when your copy rings rope " + number(rang) + ".");
        else if (shut(level, mat) != null) tell(p, "Your copy is coming. Stay on this mat until it stands on mat " + number(other(mat)) + ".");
        sound(p.serverLevel(), p.position(), "sfx.clock_strike", 1);
        return true;
    }

    static boolean send(ServerLevel level, ServerPlayer p, WkMob boss) {
        List<Frame> frames = new ArrayList<>(track(p).frames);
        // One copy at a time: the empty bench can be pressed again and again.
        if (frames.isEmpty() || boss == null && ECHOES.stream().anyMatch(e -> e.boss == null && e.owner.equals(p.getUUID()))) return false;
        WkMob body = MobSystem.spawn(level, NS + "echo", BlockPos.containing(frames.getFirst().pos));
        if (body == null) return false;
        body.addTag("museum_echo");
        body.setNoAi(true);
        body.setInvulnerable(true);
        body.setNoGravity(true);
        body.noPhysics = true;
        ECHOES.add(new Echo(body, boss, p.getUUID(), frames));
        return true;
    }

    /** One tick of a copy. False when it is over. */
    private static boolean walk(MinecraftServer server, Echo e) {
        ServerLevel level = (ServerLevel) e.body.level();
        if (e.body.isRemoved()) return false;
        if (e.at >= e.frames.size() || e.boss != null && !e.boss.isAlive()) {
            level.sendParticles(ParticleTypes.POOF, e.body.getX(), e.body.getY() + 1, e.body.getZ(), 12, .3, .6, .3, .02);
            e.body.discard();
            if (e.boss == null) BOOST.put(e.owner, level.getGameTime() + 160);
            ServerPlayer by = server.getPlayerList().getPlayer(e.owner);
            if (e.boss == null && by != null) {
                if (e.pulled && shut(level, nearest(level, BELLS, by.blockPosition(), 40)) != null) tell(by, "Your copy rang alone. Try again: right-click rope 1, run to rope 2, right-click it with the ticket, and again when your copy rings.");
                else if (e.stood) tell(by, "Your copy stood there alone. Try again: 3 seconds on mat 1, run to mat 2, use the Day Ticket and stay on it.");
            }
            return false;
        }
        Frame f = e.frames.get(e.at++);
        e.body.moveTo(f.pos.x, f.pos.y, f.pos.z, f.yaw, f.pitch);
        e.body.setYHeadRot(f.yaw);
        e.body.setYBodyRot(f.yaw);
        e.body.setPose(f.crouch ? Pose.CROUCHING : Pose.STANDING);
        if (f.swing) e.body.swing(InteractionHand.MAIN_HAND);
        if (e.at % 4 == 0) level.sendParticles(dust(e.boss == null ? 0xDDE4E6 : RED, .8f), f.pos.x, f.pos.y + 1, f.pos.z, 2, .2, .5, .2, 0);
        if (e.boss != null) {
            if (f.swing || e.at % 20 == 0) for (ServerPlayer p : victims(e.boss, f.pos, 2.4)) if (e.boss.strike(p, (f.swing ? .8 : .4) * EASE[e.boss.phase()])) Fx.popup(level, p.position().add(0, 2.2, 0), "YOURSELF!", RED);
            return true;
        }
        BlockPos feet = BlockPos.containing(f.pos);
        BlockState under = level.getBlockState(feet);
        if (!under.isAir()) under.entityInside(level, feet, e.body);
        ServerPlayer owner = server.getPlayerList().getPlayer(e.owner);
        if (owner == null) return true;
        step(level, feet, owner);
        String mat = id(under).equals(NS + "slow_mat") ? nearest(level, PLATES, feet, 3) : null;
        if (mat != null && shut(level, mat) != null) {
            e.stood = true;
            if (e.at % 20 == 0) Fx.popup(level, owner.position().add(0, 2.6, 0), "STAND ON MAT " + number(other(mat)) + "!", GOLD, 1.4f);
        } else if (mat != null) e.stood = false;
        if (f.used != null && level.isLoaded(f.used)) {
            BlockState s = level.getBlockState(f.used);
            if (s.getBlock() instanceof LeverBlock || s.getBlock() instanceof ButtonBlock) s.useWithoutItem(level, owner, new BlockHitResult(f.used.getCenter(), Direction.UP, f.used, false));
            else {
                pull(level, f.used, owner);
                e.pulled = true;
                String bell = nearest(level, BELLS, f.used, 6);
                if (bell != null && wanted(level, bell) && !rung(level, other(bell))) {
                    Fx.popup(level, owner.position().add(0, 2.6, 0), "NOW! PULL!", GOLD, 1.6f);
                    tell(owner, "Your copy rang rope " + number(bell) + ". Right-click rope " + number(other(bell)) + " now! You have 6 seconds.");
                }
            }
        }
        return true;
    }

    // ------------------------------------------------------------ every tick in the museum

    private static void tick(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        step(level, p.blockPosition(), p);
        mats(p, level);
        MuseumExtra.tick(p);
        if (p.tickCount % 20 == 0) {
            uninvited(p, NS + "attendant", "");
            // A visit counts from long before the quest. These two are what the story is about, so they count when it asks.
            String now = Facts.questState.apply(p, NS + "mind_the_rope");
            if (now.contains("step:last") && near(p, "last_exhibit", 10)) Hooks.signal(p, "museum:saw_last");
            if (now.contains("step:bay_ten") && near(p, "bay_10", 10)) Hooks.signal(p, "museum:saw_bay_ten");
            if (Facts.questState.apply(p, NS + "nobody_opened").contains("step:dig") && near(p, "sc_school", 40)) for (String dig : DIGS) {
                BlockPos at = point(p.server, dig);
                if (at != null && !level.getBlockState(at).isAir()) Fx.ring(level, dust(GOLD, 1.3f), at.getCenter().add(0, .7, 0), .7, 12);
            }
        }
        if (p.tickCount % 10 == 0) {
            long left = waiting(p);
            Fx.gauge(p, left > 0 ? 10 - left / 20f : Math.min(10, track(p).frames.size() / 20f), left > 0 ? "Punched" : "Again");
        }
        // In the finished-looking future everything is lovely until a quarter to.
        long time = level.getGameTime() % 1200;
        if (time == 0 && Facts.get(p.server, NS + "last").equals("4") && near(p, "last_exhibit", 26)) {
            MuseumExtra.wash(p, 0xE0F8F6F0, 80);
            tell(p, "It is a quarter to. It goes white.");
            sound(level, p.position(), "sfx.blank", .8f);
        }
    }

    private static void step(ServerLevel level, BlockPos feet, ServerPlayer who) {
        if (!id(level.getBlockState(feet)).equals(NS + "slow_mat")) return;
        String mat = nearest(level, PLATES, feet, 3);
        if (mat == null) return;
        if (PRESSED.getOrDefault(mat, -100L) < level.getGameTime() - 20) sound(level, feet.getCenter(), "sfx.click", .7f);
        press(level, mat, who);
    }

    private static boolean pull(ServerLevel level, BlockPos pos, ServerPlayer who) {
        sound(level, pos.getCenter(), "sfx.bell_small", 1);
        String bell = nearest(level, BELLS, pos, 6);
        if (bell == null) return true;
        Fx.popup(level, pos.getCenter().add(0, 1.6, 0), "DING", GOLD);
        press(level, bell, who);
        return true;
    }

    private static void press(ServerLevel level, String point, ServerPlayer who) {
        long now = level.getGameTime();
        PRESSED.put(point, now);
        PRESSED_BY.put(point, who.getUUID());
        for (Pair pair : PAIRS) {
            if (!pair.a.equals(point) && !pair.b.equals(point) || !both(now, pair.a, pair.b, pair.window) || now - OPENED.getOrDefault(pair.signal, -1000L) < 100) continue;
            OPENED.put(pair.signal, now);
            BlockPos gate = point(level.getServer(), pair.gate);
            if (gate == null) continue;
            if (pair.gate.equals("hall_gate")) {
                if (PRESSED_BY.get(pair.a).equals(PRESSED_BY.get(pair.b))) Feats.earn(who, NS + "ring_twice");
                MuseumExtra.opened(level);
            }
            for (String side : pair.gate.equals("hall_gate") ? List.of("hall_gate", "hall_gate_w", "hall_gate_e") : List.of(pair.gate)) {
                BlockPos at = point(level.getServer(), side);
                if (at != null) for (BlockPos b : BlockPos.betweenClosed(at.offset(-5, -1, -5), at.offset(5, 8, 5))) {
                String id = id(level.getBlockState(b));
                if (!id.equals(NS + "shutter") && !(pair.signal.equals("museum:beam") && id.equals(NS + "fallen_roof") && nearest(level, DIGS, b, 1.2) == null)) continue;
                level.removeBlock(b.immutable(), false);
                level.sendParticles(ParticleTypes.POOF, b.getX() + .5, b.getY() + .5, b.getZ() + .5, 2, .2, .2, .2, .02);
                }
            }
            Fx.popup(level, gate.getCenter().add(0, 2, 0), "CLUNK!", GOLD, 1.4f);
            Fx.shake(level, gate.getCenter(), 24, .8f, 10);
            sound(level, gate.getCenter(), "sfx.gate_open", 1);
            Hooks.signal(who, pair.signal);
        }
    }

    /** Bells and mats come in pairs. */
    private static String other(String name) {
        List<String> all = BELLS.contains(name) ? BELLS : PLATES;
        return all.get(all.indexOf(name) ^ 1);
    }

    private static boolean rung(ServerLevel level, String bell) {
        return level.getGameTime() - PRESSED.getOrDefault(bell, -1000L) <= ROPES;
    }

    private static boolean both(long now, String a, String b, int window) {
        return now - PRESSED.getOrDefault(a, -1000L) <= window && now - PRESSED.getOrDefault(b, -1000L) <= window;
    }

    // ------------------------------------------------------------ exhibits you walk into

    private static final List<String> DIGS = List.of("dig_1", "dig_2", "dig_3", "dig_4", "dig_5", "dig_6");

    private static boolean enter(ServerPlayer p, ServerLevel level, BlockPos pos) {
        for (String room : ROOMS) {
            BlockPos in = point(p.server, "sc_" + room), out = point(p.server, "in_" + room);
            if (in != null && in.distSqr(pos) < 40 * 40) {
                go(p, "in_" + room);
                return true;
            }
            if (out == null || out.distSqr(pos) > 9) continue;
            if (room.startsWith("fut_") && Facts.get(p.server, "empty_throne:ending").equals(Facts.UNKNOWN)) return deny(p, "Locked. It opens after the end of the story.");
            if (room.equals("school") && !Facts.questState.apply(p, NS + "nobody_opened").matches("step:.*|done")) return deny(p, "Shut for now. The Night Porter asks for your help with it later in the story.");
            // Somebody still inside is watching the ending: a second visitor must not rewind the room under them.
            if (SMALL.contains(room) && Facts.get(p.server, NS + "scene_" + room).matches("[123]")
                    && (in == null || level.players().stream().noneMatch(q -> q.blockPosition().distSqr(in) < 50 * 50 && Math.abs(q.getY() - in.getY()) < 20)))
                Facts.set(p.server, NS + "scene_" + room, "before");
            if (ENTER.containsKey(room)) Hooks.signal(p, ENTER.get(room));
            go(p, "sc_" + room);
            return true;
        }
        return false;
    }

    /** The exhibits are rooms far below the lawn. From outside the way leads to their turnstile, from inside to the way out. */
    private static GlobalPos detour(ServerPlayer p, GlobalPos to) {
        String there = room(p.server, to.pos()), here = p.level().dimension() == to.dimension() ? room(p.server, p.blockPosition()) : "";
        BlockPos at = there.equals(here) ? null : point(p.server, here.isEmpty() ? "in_" + there : "out_" + here);
        return at == null ? to : GlobalPos.of(to.dimension(), at);
    }

    /** The exhibit somebody is in, "" for none. */
    private static String room(MinecraftServer server, BlockPos pos) {
        for (String room : ROOMS) {
            WorldSystem.Site site = WorldSystem.site(server, NS + "inside_" + room);
            if (site != null && site.box().isInside(pos)) return room;
        }
        return "";
    }

    private static void go(ServerPlayer p, String point) {
        Fx.flash(p, 0xFF000000, 26);
        sound(p.serverLevel(), p.position(), "sfx.gate_pass", .8f);
        UUID id = p.getUUID();
        MinecraftServer server = p.server;
        Sched.in(8, () -> {
            ServerPlayer q = server.getPlayerList().getPlayer(id);
            if (q == null || !q.isAlive() || q.level().dimension() != Worldkeepers.dimension("museum")) return;
            WorldSystem.Site room = point.startsWith("sc_") ? WorldSystem.site(server, NS + "inside_" + point.substring(3)) : null;
            BlockPos at = point(server, point);
            // The way in lies at the edge of the room, so look at its middle and not at the wall.
            if (room != null && at != null && !at.equals(room.center())) q.setYRot((float) Math.toDegrees(Math.atan2(at.getX() - room.center().getX(), room.center().getZ() - at.getZ())));
            WorldSystem.warp(q, NS + point);
        });
    }

    private static boolean change(ServerPlayer p, ServerLevel level, BlockPos pos, int n) {
        String room = nearest(level, SMALL.stream().map(s -> "sc_" + s).toList(), pos, 50);
        if (room == null) return false;
        String scene = room.substring(3), fact = NS + "scene_" + scene;
        if (Facts.get(p.server, fact).matches("[123]")) return deny(p, "You have made your one change. Wait and see. To try another, go in again.");
        String[] text = ENDINGS.get(scene)[n - 1];
        boolean saved = n < 3;
        Facts.set(p.server, fact, String.valueOf(n));
        Fx.popup(level, pos.getCenter().add(0, 1.5, 0), "PUNCHED!", GOLD, 1.3f);
        sound(level, pos.getCenter(), "sfx.vote_stamp", 1);
        BlockPos mid = point(p.server, room);
        UUID who = p.getUUID();
        Sched.in(25, () -> inside(level, mid).forEach(q -> title(q, text[0])));
        Sched.in(45, () -> sound(level, mid.getCenter(), saved ? "sfx.whoosh" : "sfx.crash", 1));
        Sched.in(110, () -> inside(level, mid).forEach(q -> title(q, text[1])));
        Sched.in(190, () -> {
            List<ServerPlayer> all = inside(level, mid);
            ServerPlayer by = level.getServer().getPlayerList().getPlayer(who);
            if (by == null && !all.isEmpty()) by = all.getFirst();
            if (saved && by != null) Hooks.signal(by, SAVED.get(scene));
            if (!saved) all.forEach(q -> tell(q, "That made it worse. Go in through the turnstile again and use another number."));
            all.forEach(q -> Fx.popup(level, q.position().add(0, 2.3, 0), n == 1 ? "IT NEVER HAPPENED" : n == 2 ? "NEARLY" : "OH.", saved ? GOLD : RED));
        });
        Sched.in(MuseumExtra.ending(p, level, scene, n == 1), () -> inside(level, mid).forEach(q -> go(q, "in_" + scene)));
        return true;
    }

    private static List<ServerPlayer> inside(ServerLevel level, BlockPos mid) {
        return level.players().stream().filter(q -> q.blockPosition().distSqr(mid) < 50 * 50 && Math.abs(q.getY() - mid.getY()) < 20).toList();
    }

    private static boolean dig(ServerPlayer p, ServerLevel level, BlockPos pos, ItemStack stack) {
        // Not handled, so a wrong heap does not count.
        if (nearest(level, DIGS, pos, 1.2) == null) return !deny(p, DIGS.stream().map(d -> point(p.server, d)).anyMatch(d -> d != null && !level.getBlockState(d).isAir()) ? "Too heavy. Right-click the loose heaps with the gold rings." : "Too heavy by hand. Both brass mats together lift it.");
        level.removeBlock(pos, false);
        level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, 8, .4, .3, .4, .01);
        Fx.popup(level, pos.getCenter().add(0, 1, 0), "HEAVE", GOLD);
        sound(level, pos.getCenter(), "sfx.collapse", 1.3f);
        return true;
    }

    private static boolean crate(ServerPlayer p, ServerLevel level, BlockPos pos, ItemStack stack) {
        if (Facts.get(p.server, NS + "lid").equals("open")) return deny(p, "The lid is off. It still smells of a garden.");
        if (!Facts.questState.apply(p, NS + "bay_eleven").contains("step:lid")) return deny(p, "Nailed shut. There is light between the slats. It is warm.");
        inside(level, pos).forEach(q -> Fx.flash(q, 0xFFFFFFFF, 40));
        Fx.popup(level, pos.getCenter().add(0, 2, 0), "CREEEAK", WHITE, 1.4f);
        sound(level, pos.getCenter(), "sfx.creak", .8f);
        Hooks.signal(p, "museum:lid");
        return true;
    }

    private static boolean label(ServerPlayer p, BlockPos pos) {
        MinecraftServer s = p.server;
        List<String> all = new ArrayList<>(LABELS.keySet());
        all.addAll(List.of("0", "12", "door", "ferry", "oven", "pond", "bees"));
        String at = nearest(p.serverLevel(), all.stream().map(k -> "label_" + k).toList(), pos, 2.5), key = at == null ? "" : at.substring(6);
        String text = switch (key) {
            case "" -> "Empty. That is the good news.";
            case "door" -> "Door. Property of " + p.getScoreboardName() + ". Still here. Nobody has found out why.";
            case "ferry" -> "Item three. The Reed Crossing ferry, Thursday, ten to four.";
            case "oven" -> "An oven. Eleven seconds.";
            case "pond" -> "A pond. He says it is an edge.";
            case "bees" -> "Bees. Wich hum is it?";
            case "0" -> tonight(s) ? "The last exhibit. Tonight." : "The last exhibit. Winters from now: " + (settled(s) + 1) + ".";
            case "12" -> switch (Facts.get(s, NS + "last")) {
                case "1" -> "Your town. One lamp.";
                case "2" -> "Your town. Tables laid. Nobody.";
                case "3" -> "Your town. We could not get the faces.";
                case "4" -> "Your town. Do stay until a quarter to.";
                case "5" -> "Nothing happened here.";
                default -> "Your town, and what is left of it. Mind the rope.";
            };
            default -> {
                int k = List.of("keep", "free", "share").indexOf(Facts.get(s, WORLD_OF.getOrDefault(key, "none") + ":resolution"));
                yield LABELS.get(key)[k + 1];
            }
        };
        if (key.equals("1") && Facts.get(s, "empty_throne:gate").equals("open")) text = "Chair. Worn on one arm.";
        tell(p, text);
        sound(p.serverLevel(), pos.getCenter(), "sfx.page", 1);
        if (key.equals("12") && Facts.get(s, NS + "last").equals("5")) Hooks.signal(p, "museum:nothing_happened");
        return true;
    }

    private static final Map<String, String> WORLD_OF = Map.of("7", "buried_sun", "8", "last_migration", "9", "sleeping_kingdom", "10", "workshop", "11", "false_heaven", "2", "museum", "3", "bone_orchard", "4", "borrowed_moon", "5", "seventh_expedition");

    /** To the Cloakroom from anywhere, and back to where the ticket was used. */
    private static boolean travel(ServerPlayer p) {
        if (p.tickCount - p.getLastHurtByMobTimestamp() < 100 && p.getLastHurtByMob() != null) return deny(p, "Not while somebody is hitting you.");
        if (!Facts.get(p.server, NS + "gate").equals("open")) return deny(p, "The ticket is for a building nobody remembers yet.");
        CompoundTag back = Keeper.of(p).sub("museum_back");
        if (!p.level().dimension().equals(Worldkeepers.dimension("museum"))) {
            back.putString("level", p.level().dimension().location().toString());
            back.putDouble("x", p.getX());
            back.putDouble("y", p.getY());
            back.putDouble("z", p.getZ());
            WorldSystem.warp(p, "museum");
            tell(p, "The Cloakroom. Sneak and use the ticket again to go back to where you were.");
            return true;
        }
        WorldSystem.Site in = WorldSystem.siteAt(p.serverLevel(), p.blockPosition(), 0);
        if (in == null || !in.id().equals(NS + "rotunda")) {
            Fx.flash(p, 0xFF000000, 20);
            WorldSystem.warp(p, "museum");
            return true;
        }
        ServerLevel to = back.contains("level") ? p.server.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(back.getString("level")))) : null;
        if (to == null) return deny(p, "You came in by the door. Go out by the door.");
        Fx.flash(p, 0xFF000000, 20);
        p.teleportTo(to, back.getDouble("x"), back.getDouble("y"), back.getDouble("z"), p.getYRot(), p.getXRot());
        return true;
    }

    // ------------------------------------------------------------ what follows from other facts

    private static int settled(MinecraftServer s) {
        return (int) WORLDS.stream().filter(w -> !Facts.get(s, w + ":resolution").equals(Facts.UNKNOWN)).count();
    }

    private static boolean tonight(MinecraftServer s) {
        return List.of("court_sky", "court_night", "court_roads").stream().anyMatch(c -> !Facts.get(s, "empty_throne:" + c).equals(Facts.UNKNOWN));
    }

    private static void derive(MinecraftServer s) {
        int n = settled(s);
        boolean over = !Facts.get(s, "empty_throne:ending").equals(Facts.UNKNOWN), heaven = !Facts.get(s, "false_heaven:resolution").equals(Facts.UNKNOWN);
        // Kept at her desk, she forgets nothing any more.
        if (!Facts.get(s, NS + "resolution").equals("keep") || Facts.get(s, NS + "curator_memory").equals(Facts.UNKNOWN)) Facts.set(s, NS + "curator_memory", String.valueOf(9 - n));
        Facts.set(s, NS + "last", over ? "5" : heaven ? "4" : n >= 5 ? "3" : n >= 3 ? "2" : n >= 1 ? "1" : "0");
        String mood = "";
        int most = 0;
        for (String stance : List.of("keep", "free", "share")) {
            int k = (int) WORLDS.stream().filter(w -> Facts.get(s, w + ":resolution").equals(stance)).count();
            if (k > most) mood = stance;
            else if (k == most && k > 0) mood = "";
            most = Math.max(most, k);
        }
        if (!mood.isEmpty()) Facts.set(s, NS + "mood", mood);
        if (Facts.get(s, NS + "attendant").equals("done") && !Facts.get(s, "night_shift:gate").equals("open")) Facts.set(s, "night_shift:gate", "open");
        if (Facts.get(s, "worldkeepers:act").matches("[2-9]") || List.of("bone_orchard", "borrowed_moon", "seventh_expedition").stream().anyMatch(w -> Facts.get(s, w + ":gate").equals("open") || !Facts.get(s, w + ":resolution").equals(Facts.UNKNOWN))) Facts.set(s, NS + "act2", "open");
    }

    // ------------------------------------------------------------ gear

    private static void effects() {
        Hooks.effect(NS + "house_uniform", new Hooks.Effect() {
            @Override
            public float hit(ServerPlayer p, LivingEntity target, float damage) {
                return BOOST.getOrDefault(p.getUUID(), 0L) > p.level().getGameTime() ? damage * 1.5f : damage;
            }
        });
        Hooks.effect(NS + "white_gloves", new Hooks.Effect() {
            @Override
            public float hurt(ServerPlayer p, DamageSource source, float damage) {
                // What arrives counts, so armour has its say first.
                float left = Armour.left(p, source, damage), most = p.getMaxHealth() / 3;
                return left > most ? damage * most / left : damage;
            }
        });
        Hooks.effect(NS + "visitors_pin", new Hooks.Effect() {
            @Override
            public float hurt(ServerPlayer p, DamageSource source, float damage) {
                if (!(source.getEntity() instanceof LivingEntity e) || e == p) return damage;
                Set<UUID> met = KNOWN.computeIfAbsent(p.getUUID(), k -> new HashSet<>());
                if (met.size() > 400) met.clear();
                if (!met.add(e.getUUID())) return damage;
                Fx.popup(p.serverLevel(), p.position().add(0, 2.2, 0), "WHO?", GOLD);
                return 0;
            }
        });
        Hooks.effect(NS + "cloakroom_stub", new Hooks.Effect() {
            @Override
            public void tick(ServerPlayer p) {
                long now = p.level().getGameTime();
                float then = Math.min(track(p).best(), p.getMaxHealth());
                if (!p.isAlive() || p.getHealth() > p.getMaxHealth() * .3f || then <= p.getHealth() || HANDED.getOrDefault(p.getUUID(), 0L) > now) return;
                HANDED.put(p.getUUID(), now + 1200);
                p.setHealth(then);
                Fx.popup(p.serverLevel(), p.position().add(0, 2.2, 0), "HANDED BACK", GOLD);
                sound(p.serverLevel(), p.position(), "sfx.coin", 1);
            }
        });
    }

    // ------------------------------------------------------------ the Attendant

    /** Everyone goes back to where they stood five seconds ago. The footprints light up two seconds before. */
    private static boolean stepBack(WkMob m, int tick) {
        ServerLevel level = level(m);
        Map<UUID, Vec3> spots = SPOTS.computeIfAbsent(m.getUUID(), k -> new HashMap<>());
        if (tick == 0) {
            spots.clear();
            for (ServerPlayer p : victims(m, m.position(), 40)) if (track(p).ago(100) != null) spots.put(p.getUUID(), track(p).ago(100).pos);
            sound(level, m.position(), "sfx.knock", .8f);
        }
        if (tick % 5 == 0) spots.values().forEach(v -> Fx.ring(level, dust(GOLD, 1.2f), v.add(0, .1, 0), .8, 10));
        if (tick < 40) return false;
        spots.forEach((id, v) -> {
            if (level.getPlayerByUUID(id) instanceof ServerPlayer p && p.isAlive()) {
                p.teleportTo(v.x, v.y, v.z);
                Fx.popup(level, v.add(0, 2.2, 0), "BACK", WHITE);
            }
        });
        sound(level, m.position(), "sfx.blink", .8f);
        spots.clear();
        return true;
    }

    /** Four posts, click by click. Whoever is inside at the fourth is an exhibit for three seconds, unless a friend or their copy stands close. */
    private static boolean cordon(WkMob m, LivingEntity target, int tick) {
        ServerLevel level = level(m);
        Map<UUID, Vec3> spots = SPOTS.computeIfAbsent(m.getUUID(), k -> new HashMap<>());
        if (tick == 0) {
            spots.clear();
            if (target == null) return true;
            spots.put(m.getUUID(), target.position());
        }
        Vec3 mid = spots.get(m.getUUID());
        if (mid == null) return true;
        Vec3[] posts = {mid.add(-3, 0, -3), mid.add(3, 0, -3), mid.add(3, 0, 3), mid.add(-3, 0, 3)};
        int up = Math.min(4, tick / 13 + 1);
        if (tick < 52 && tick % 13 == 0) {
            Fx.popup(level, posts[up - 1].add(0, 1.8, 0), "CLICK", GOLD);
            sound(level, posts[up - 1], "sfx.click", .7f + up * .15f);
        }
        if (tick % 4 == 0) for (int i = 0; i < up; i++) {
            Fx.line(level, dust(0xB08D4C, 1.1f), posts[i], posts[i].add(0, 1.2, 0), .25);
            if (i > 0 || up == 4) Fx.line(level, dust(RED, 1), posts[i].add(0, 1, 0), posts[(i + 3) % 4].add(0, 1, 0), .4);
        }
        if (tick < 52) return false;
        if (tick == 52) for (ServerPlayer p : victims(m, mid, 6)) if (Math.abs(p.getX() - mid.x) < 3 && Math.abs(p.getZ() - mid.z) < 3) {
            spots.put(p.getUUID(), p.position());
            m.strike(p, .8 * EASE[m.phase()]);
            Fx.popup(level, p.position().add(0, 2.3, 0), "ON DISPLAY", RED);
            tell(p, "You are held for 3 seconds. A friend or your copy close to you breaks it.");
        }
        boolean caught = false;
        for (Map.Entry<UUID, Vec3> s : List.copyOf(spots.entrySet())) {
            if (!(level.getPlayerByUUID(s.getKey()) instanceof ServerPlayer p) || !p.isAlive()) continue;
            boolean help = ECHOES.stream().anyMatch(e -> e.boss == null && e.body.distanceToSqr(p) < 25) || level.players().stream().anyMatch(f -> f != p && !f.isSpectator() && !spots.containsKey(f.getUUID()) && f.distanceToSqr(p) < 16);
            if (help) {
                spots.remove(s.getKey());
                Fx.popup(level, p.position().add(0, 2.3, 0), "CRASH!", GOLD);
                sound(level, p.position(), "sfx.shatter", 1);
                continue;
            }
            caught = true;
            if (p.position().distanceToSqr(s.getValue()) > .2) p.teleportTo(s.getValue().x, s.getValue().y, s.getValue().z);
            if (tick % 6 == 0) Fx.ring(level, dust(0xBFD6D9, 1), s.getValue().add(0, 1 + tick % 12 / 12.0, 0), .9, 12);
        }
        if (caught && tick < 112) return false;
        spots.clear();
        return true;
    }

    /** A boss fight is not joined by passers-by: whoever else goes for a player leaves, except one helper the boss has called. */
    static void uninvited(ServerPlayer p, String boss, String helper) {
        WkMob m = MobSystem.find(p.serverLevel(), boss);
        if (m == null || m.getTarget() == null || m.distanceTo(p) > 40) return;
        boolean kept = false;
        for (WkMob w : p.serverLevel().getEntitiesOfClass(WkMob.class, m.getBoundingBox().inflate(28, 12, 28), x -> x.isAlive() && x.kind().equals("mob") && x.getTarget() instanceof ServerPlayer && !x.getTags().contains("museum_echo"))) {
            if (!kept && w.contentId().equals(helper)) {
                kept = true;
                continue;
            }
            p.serverLevel().sendParticles(ParticleTypes.POOF, w.getX(), w.getY() + .8, w.getZ(), 10, .3, .5, .3, .02);
            w.discard();
        }
    }

    /** Share of the usual damage of the Attendant, per phase, as AP in content/museum.py. */
    private static final double[] EASE = {0.40, 0.25, 0.25};

    private static boolean asItWas(WkMob m) {
        for (ServerPlayer p : victims(m, m.position(), 40)) send(level(m), p, m);
        sound(level(m), m.position(), "sfx.clock_strike", .6f);
        return true;
    }

    /** The brass hand goes round once at knee height. At twelve the hall goes back, his wounds too, unless both bells have rung. */
    private static boolean closing(WkMob m, int tick) {
        ServerLevel level = level(m);
        BlockPos mid = point(level.getServer(), "closed_mid"), three = point(level.getServer(), "closed_three");
        // Away from the Closed Wing there is no clock on the floor.
        if (mid == null || three == null || mid.distSqr(m.blockPosition()) > 60 * 60) return true;
        if (tick == 0) {
            if (STOPPED.contains(m.getUUID())) {
                m.say("It has stopped. It has never stopped.");
                return true;
            }
            WOUNDS.put(m.getUUID(), m.getHealth());
            sound(level, m.position(), "sfx.bell", 1);
        }
        if (tick % 40 == 0) for (ServerPlayer p : victims(m, m.position(), 40)) {
            String rang = recorded(p);
            tell(p, copied(p) ? "Your copy is coming. Wait at the other rope and right-click it when your copy rings." : rang != null ? "Sprint to rope " + number(other(rang)) + " and right-click it with the Day Ticket in your hand."
                    : waiting(p) > 0 ? "Jump over the hand. Your ticket is ready again in " + (waiting(p) / 20 + 1) + " s." : "Stop the clock hand, or his wounds heal. Right-click rope 1, then sprint to rope 2.");
        }
        if (tick % 30 == 0) for (int i = 1; i < 3; i++) {
            BlockPos rope = point(level.getServer(), i == 1 ? "closed_three" : "closed_nine");
            if (rope != null) Fx.popup(level, rope.getCenter().add(0, 3, 0), "ROPE " + i, GOLD, 2);
        }
        Vec3 c = Vec3.atBottomCenterOf(mid), east = Vec3.atBottomCenterOf(three).subtract(c).normalize(), south = new Vec3(-east.z, 0, east.x);
        double a = -Math.PI / 2 + Math.PI * 2 * tick / ROUND;
        Vec3 way = east.scale(Math.cos(a)).add(south.scale(Math.sin(a)));
        if (tick % 5 == 0) MuseumExtra.hand(level, c, east.scale(Math.cos(a + .065)).add(south.scale(Math.sin(a + .065))));
        if (tick % 4 == 0) Fx.line(level, dust(GOLD, 1.2f), c.add(way.scale(1.5)).add(0, .3, 0), c.add(way.scale(23)).add(0, .3, 0), 1.2);
        if (tick % 20 == 0) sound(level, c, "sfx.clock_tick", 1);
        for (ServerPlayer p : victims(m, c, 24)) {
            Vec3 d = p.position().subtract(c);
            double along = d.x * way.x + d.z * way.z, off = Math.abs(d.x * way.z - d.z * way.x);
            if (along < 1.5 || off > .7 || d.y > .55 || NUDGED.getOrDefault(p.getUUID(), 0L) > level.getGameTime()) continue;
            NUDGED.put(p.getUUID(), level.getGameTime() + 20);
            if (m.strike(p, .8 * EASE[m.phase()])) Fx.popup(level, p.position().add(0, 2.2, 0), "SWEPT", RED);
        }
        if (both(level.getGameTime(), "closed_three", "closed_nine", ROPES)) {
            STOPPED.add(m.getUUID());
            Fx.popup(level, c.add(0, 3, 0), "STOPPED!", GOLD, 2);
            Fx.shake(level, c, 40, 1.5f, 20);
            sound(level, c, "sfx.boss_stagger", 1);
            Sched.in(2, () -> {
                if (m.isAlive()) m.stagger(120);
            });
            return true;
        }
        if (tick < ROUND) return false;
        m.setHealth(Math.max(m.getHealth(), WOUNDS.getOrDefault(m.getUUID(), 0f)));
        for (ServerPlayer p : victims(m, c, 40)) {
            Track t = track(p);
            Frame then = t.ago(LENGTH);
            if (then == null) continue;
            p.setHealth(Math.min(p.getMaxHealth(), Math.max(p.getHealth(), t.best())));
            p.teleportTo(then.pos.x, then.pos.y, then.pos.z);
            Fx.flash(p, 0xAAF4F1E8, 20);
        }
        victims(m, c, 40).forEach(p -> tell(p, "The hand went all the way round, so his wounds healed. Next time ring both ropes before that."));
        Fx.popup(level, c.add(0, 3, 0), "AS IT WAS", WHITE, 2);
        sound(level, c, "sfx.clock_strike", .7f);
        return true;
    }

    // ------------------------------------------------------------ the alternate futures

    /** Four rings of floor. Each glows for a second and a quarter, then burns. */
    private static boolean rings(WkMob m, int tick, int[][] order) {
        ServerLevel level = level(m);
        BlockPos at = point(level.getServer(), "fut_sun_mid");
        Vec3 c = at == null || at.distSqr(m.blockPosition()) > 50 * 50 ? m.position() : Vec3.atBottomCenterOf(at);
        int turn = tick / 40, t = tick % 40;
        if (turn >= order.length) return true;
        for (int ring : order[turn]) {
            double r0 = ring * 6.8, r1 = r0 + 6.8;
            boolean burn = t >= 25;
            if (t % 5 == 0) for (double r = r0 + 1; r < r1; r += 2) Fx.ring(level, burn ? ParticleTypes.FLAME : dust(0xF26A1B, 1.3f), c.add(0, .15, 0), r, (int) (6 + r * 2.5));
            if (t == 25) sound(level, c, "sfx.fire", .7f);
            if (burn && t % 5 == 0) for (ServerPlayer p : victims(m, c, 30)) {
                double d = Math.hypot(p.getX() - c.x, p.getZ() - c.z);
                if (d >= r0 && d < r1 && p.getY() - c.y < 1.2 && NUDGED.getOrDefault(p.getUUID(), 0L) <= level.getGameTime() && m.strike(p, .7)) NUDGED.put(p.getUUID(), level.getGameTime() + 14);
            }
        }
        return false;
    }

    private interface Caught {
        void with(ServerPlayer p);
    }

    /** A circle under everybody. Whoever is still in their circle a second and a half later is caught. */
    private static boolean marked(WkMob m, int tick, double radius, int color, Caught caught) {
        ServerLevel level = level(m);
        Map<UUID, Vec3> spots = SPOTS.computeIfAbsent(m.getUUID(), k -> new HashMap<>());
        if (tick == 0) {
            spots.clear();
            victims(m, m.position(), 40).forEach(p -> spots.put(p.getUUID(), p.position()));
        }
        if (tick % 4 == 0) spots.values().forEach(v -> Fx.ring(level, dust(color, 1.4f), v.add(0, .15, 0), radius, (int) (radius * 9)));
        if (tick < 30) return false;
        victims(m, m.position(), 44).stream().filter(p -> spots.values().stream().anyMatch(v -> v.distanceToSqr(p.position()) < radius * radius)).forEach(caught::with);
        sound(level, m.position(), "sfx.slam", 1);
        spots.clear();
        return true;
    }

    // ------------------------------------------------------------ small helpers

    private static ServerLevel level(WkMob m) {
        return (ServerLevel) m.level();
    }

    private static List<ServerPlayer> victims(WkMob m, Vec3 at, double radius) {
        return m.level().getEntitiesOfClass(ServerPlayer.class, AABB.ofSize(at, radius * 2, radius * 2, radius * 2), p -> p.position().distanceToSqr(at) <= radius * radius && Hooks.mayHurt(m, p));
    }

    static BlockPos point(MinecraftServer server, String name) {
        BlockPos at = POINTS.get(name);
        if (at == null && (at = WorldSystem.find(server, NS + name)) != null) POINTS.put(name, at);
        return at;
    }

    static String nearest(ServerLevel level, List<String> names, BlockPos pos, double within) {
        if (level.dimension() != Worldkeepers.dimension("museum")) return null;
        String best = null;
        double far = within * within;
        for (String n : names) {
            BlockPos at = point(level.getServer(), n);
            if (at != null && at.distSqr(pos) <= far) {
                far = at.distSqr(pos);
                best = n;
            }
        }
        return best;
    }

    static boolean within(ServerLevel level, Vec3 at, String point, double far) {
        BlockPos b = point(level.getServer(), point);
        return b != null && b.distToCenterSqr(at) < far * far;
    }

    static boolean near(ServerPlayer p, String point, double within) {
        BlockPos at = point(p.server, point);
        return at != null && at.distSqr(p.blockPosition()) < within * within;
    }

    private static String id(BlockState s) {
        return BuiltInRegistries.BLOCK.getKey(s.getBlock()).toString();
    }

    static DustParticleOptions dust(int rgb, float size) {
        return new DustParticleOptions(new Vector3f((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f), size);
    }

    static void sound(ServerLevel level, Vec3 at, String name, float pitch) {
        Fx.sound(level, at, Sounds.get(name), 1, pitch);
    }

    static void tell(ServerPlayer p, String text) {
        p.displayClientMessage(Component.literal(text), true);
    }

    private static void title(ServerPlayer p, String text) {
        Fx.title(p, Component.empty(), Component.literal(text), 8, 60, 12);
    }

    private static boolean no(ServerPlayer p, String text) {
        return !deny(p, text);
    }

    static boolean deny(ServerPlayer p, String text) {
        tell(p, text);
        sound(p.serverLevel(), p.position(), "sfx.deny", 1);
        return true;
    }
}
