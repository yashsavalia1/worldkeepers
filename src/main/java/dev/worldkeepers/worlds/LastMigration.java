package dev.worldkeepers.worlds;

import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.combat.CombatSystem;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.story.Quests;
import dev.worldkeepers.story.StorySystem;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/**
 * Overmorrow walks. The town is a building at one of five camps; between camps it is a line of creatures that slides along a curve.
 * The saved state is a handful of facts (camp, line, road, way, white), everything else is made again from them.
 */
final class LastMigration {
    private static final String NS = "last_migration", P = NS + ":";
    private static final List<String> CAMPS = List.of("kettle", "toll", "bend", "heel", "turn"), SITES = List.of("kettle_ford", "toll_camp", "long_bend", "heel_camp", "the_turn");
    private static final List<String> HOUSES = List.of("drum", "kitchen", "wright", "stores", "school", "map", "sick", "lamp"), CRATES = List.of("fodder", "timber", "seats", "bells", "water", "medicine", "trade");
    private static final List<String> CALLS = List.of("DRUM HILL", "BREAD STAIR", "FAR PADDOCK", "TWO WELLS", "CUTTER'S ROW", "HIGH SHELF", "LOW WALL", "LOWER LAMPS");
    private static final List<String> LINE = List.of("gerda", "dob", "marl", "iddo", "rolf", "ottoline", "wick", "pim", "wen"), WALKERS = List.of("walker_stilt", "walker_barrow", "walker_roomer");
    private static final List<String> REACHED = List.of(P + "reached_kettle", P + "reached_toll", P + "reached_bend", P + "reached_heel", P + "reached_turn");
    private static final double GAP = 11, TAIL = 7 * GAP + 9;

    private record Road(String name, String site, String boss, String... events) {}

    private static final Map<String, Road> ROADS = Map.of(
            "kettle.low", new Road("Low Road", "turnpike_gate", "turnpike", "elder", "burr", "fork"), "kettle.high", new Road("High Road", null, null, "gleaner", "strap", "family"),
            "toll.low", new Road("Long Grass", "sheepfold", "drover", "heeler", "fork", "strap"), "toll.high", new Road("Quarry Road", "quarry", "cartbreaker", "strap", "treadworm", "elder"),
            "bend.low", new Road("Causeway", "lamp_causeway", "second_lamp", "fog", "empty_boots", "elder"), "bend.high", new Road("Old Herd Road", "lost_property", "left_luggage", "trunk_crab", "family", "strap"),
            "heel.low", new Road("Short Pass", null, null, "wind", "burr", "fork"), "heel.high", new Road("High Pass", "broken_bridge", null, "gleaner", "bridge", "wind"),
            "turn.low", new Road("Shore Road", null, null, "burr", "elder", "strap"), "turn.high", new Road("Ridge Road", null, null, "trunk_crab", "wind", "family"));
    private static final Road INWARD = new Road("No road", null, null);

    /** A decision on the move: whoever walks left or right of the drum votes. Left is the careful way and the default. */
    private record Choice(String title, String left, String right, Runnable onLeft, Runnable onRight) {}

    /** Points one block apart. */
    private record Path(List<Vec3> at) {
        Vec3 get(double s) {
            double c = Math.clamp(s, 0, at.size() - 1.001);
            return at.get((int) c).lerp(at.get((int) c + 1), c - (int) c);
        }

        Vec3 dir(double s) {
            return get(Math.min(s + 1, at.size() - 1)).subtract(get(Math.min(s, at.size() - 2))).normalize();
        }

        double len() {
            return at.size() - 1;
        }

        double nearest(Vec3 p) {
            int best = 0;
            double d = 1e18;
            for (int i = 0; i < at.size(); i += 3) {
                double x = at.get(i).x - p.x, z = at.get(i).z - p.z, q = x * x + z * z;
                if (q < d) {
                    d = q;
                    best = i;
                }
            }
            return best;
        }
    }

    private static final class March {
        Road road;
        Path path;
        double s, white;
        int age, halt, away, event, strap = -1, strapTicks, choiceTicks, blocked;
        boolean bossDone, ring;
        Choice choice;
        final Map<String, WkMob> crew = new HashMap<>();
        final Map<String, Double> heights = new HashMap<>();
    }

    private static final Map<UUID, float[]> STRIDE = new HashMap<>();   // stride, still ticks, long ticks, lace cooldown, x, z
    private static final Map<UUID, Integer> LEAD = new HashMap<>();
    static final Set<UUID> LIVE = new HashSet<>();
    private static final Deque<Map.Entry<Long, BlockPos>> BLANKED = new ArrayDeque<>();
    private static final ServerBossEvent BAR = new ServerBossEvent(Component.empty(), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.NOTCHED_10);
    private static final ServerBossEvent WHITE = new ServerBossEvent(Component.empty(), BossEvent.BossBarColor.WHITE, BossEvent.BossBarOverlay.PROGRESS);
    private static final List<String> HERD = List.of("line_drum", "line_kitchen", "line_wright", "line_stores", "line_school", "line_sick", "line_lamp", "line_wright");
    private static final WkMob[] ROUND = new WkMob[8];
    private static March march;
    private static Map<Long, List<BlockPos>> roadMap;
    private static Path chase;
    private static double chaseAt;
    private static int chaseIdle, marlTicks;
    private static long clock;

    private LastMigration() {}

    static void init() {
        net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.ALLOW_DAMAGE.register((e, source, amount) -> {
            if (!(e instanceof ServerPlayer p) || !source.is(net.minecraft.world.damagesource.DamageTypes.FALL)
                    || p.fallDistance <= 5 || !NS.equals(Worldkeepers.ns(p.level()))) return true;
            Vec3 o = heath(p.server);
            return o == null || Math.abs(p.getX() - o.x) > 74 || Math.abs(p.getZ() - o.z) > 74 || p.getY() > o.y + 1;
        });
        Hooks.rule(NS, new Hooks.Rule() {
            @Override
            public void tick(ServerPlayer player) {
                stride(player);
                bide(player);
            }

            @Override
            public void enter(ServerPlayer p) {
                if (quest(p, "seven_lamps").equals("new")) Hooks.run(p, List.of("start:" + P + "seven_lamps"));
            }

            @Override
            public void leave(ServerPlayer p) {
                STRIDE.remove(p.getUUID());
                boost(p, 0);
                BAR.removePlayer(p);
                WHITE.removePlayer(p);
            }

            @Override
            public void gauge(ServerPlayer p, float delta) {
                float[] v = STRIDE.get(p.getUUID());
                if (v != null) v[0] = Math.clamp(v[0] + delta, 0, 100);
            }
        });
        Hooks.onSignal((p, id, n) -> signal(p, id));
        Facts.onChange((server, key, old, now) -> {
            if (key.equals(P + "resolution") && !now.equals(Facts.UNKNOWN)) resolved(server, now);
            if (key.equals(P + "marl") || key.equals(P + "six")) settle(server);
        });
        uses();
        attacks();
        markers();
        LastMigrationRelics.init();
        LastMigrationExtra.init();
        ServerTickEvents.END_SERVER_TICK.register(LastMigration::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
            march = null;
            Arrays.fill(ROUND, null);
            roadMap = null;
            chase = null;
            STRIDE.clear();
            LIVE.clear();
            BLANKED.clear();
            LEAD.clear();
            BAR.removeAllPlayers();
            WHITE.removeAllPlayers();
            marlTicks = 0;
        });
        // Creatures of the line belong to the running march. Any that come back from disk are leftovers.
        ServerEntityEvents.ENTITY_LOAD.register((e, level) -> {
            if (e.getTags().contains("lm_line") && !LIVE.contains(e.getUUID())) Sched.in(1, e::discard);
        });
        ServerChunkEvents.CHUNK_LOAD.register((level, chunk) -> {
            if (NS.equals(Worldkeepers.ns(level)) && chunk.getInhabitedTime() == 0) Sched.in(1, () -> paintRoads(level, chunk.getPos().toLong()));
        });
        UseEntityCallback.EVENT.register((player, world, hand, e, hit) -> {
            if (hand != InteractionHand.MAIN_HAND || !NS.equals(Worldkeepers.ns(world)) || !(e instanceof WkMob m) || !m.id().startsWith(P + "line_")) return InteractionResult.PASS;
            // The player's own game says yes too, or it would also use what is in the hand. A click without a spot is the second message of the same click.
            if (!(player instanceof ServerPlayer p) || hit == null) return InteractionResult.SUCCESS;
            int i = HOUSES.indexOf(m.id().substring((P + "line_").length()));
            if (i < 0 || march == null || !e.getTags().contains("lm_line")) return InteractionResult.PASS;
            if (march.strap == i) {
                march.strap = -1;
                Fx.popup(p.serverLevel(), e.position().add(0, 6, 0), "IT HOLDS", 0x9FC46A, 1.6f);
                Fx.sound(world, e.position(), Sounds.get("sfx.hit_wood"), 1, .8f);
                Hooks.run(p, List.of("xp:25"));
            } else if (i == 0 && !p.isShiftKeyDown()) pace(p, switch (fact(p.server, "pace")) {
                case "slow" -> "steady";
                case "hard" -> "slow";
                default -> yes(p.server, "crate_fodder") ? "hard" : "slow";
            });
            else {
                // The drum stands where the others have room. Crouching would mean getting off again.
                m.seat(i == 0 ? LastMigrationExtra.DRUM : LastMigrationExtra.SHOULDERS);
                p.setShiftKeyDown(false);
                p.startRiding(e, true);
            }
            return InteractionResult.SUCCESS;
        });
    }

    // --- small helpers ---

    private static String fact(MinecraftServer s, String key) {
        return Facts.get(s, P + key);
    }

    private static void set(MinecraftServer s, String key, String value) {
        Facts.set(s, P + key, value);
    }

    private static boolean yes(MinecraftServer s, String key) {
        return fact(s, key).equals("yes");
    }

    /** Fight.over writes boss_ as soon as it falls. beat_ waits until a living player is paid. */
    private static boolean beaten(MinecraftServer s, String id) {
        return yes(s, "beat_" + id) || fact(s, "boss_" + id).equals("beaten");
    }

    private static int number(MinecraftServer s, String key, int def) {
        try {
            return Integer.parseInt(fact(s, key));
        } catch (NumberFormatException e) {
            return def;
        }
    }

    private static String quest(ServerPlayer p, String id) {
        return Facts.questState.apply(p, P + id);
    }

    static boolean step(ServerPlayer p, String quest, String step) {
        return Arrays.asList(quest(p, quest).split("\\|")).contains("step:" + step);
    }

    private static Vec3 at(MinecraftServer s, String point) {
        BlockPos b = WorldSystem.find(s, P + point);
        return b == null ? null : Vec3.atBottomCenterOf(b);
    }

    private static Vec3 center(MinecraftServer s, String site) {
        WorldSystem.Site at = WorldSystem.site(s, P + site);
        return at == null ? null : Vec3.atBottomCenterOf(at.center());
    }

    /** The middle of Bide and of the ring of camps. */
    private static Vec3 heath(MinecraftServer s) {
        return center(s, "bide");
    }

    private static void tell(Collection<ServerPlayer> to, String text, ChatFormatting color) {
        to.forEach(p -> p.displayClientMessage(Component.literal(text).withStyle(color), false));
    }

    private static List<ServerPlayer> near(ServerLevel level, Vec3 at, double r) {
        return level.players().stream().filter(p -> !p.isSpectator() && Math.hypot(p.getX() - at.x, p.getZ() - at.z) < r).toList();
    }

    private static void title(Collection<ServerPlayer> to, String big, String small) {
        to.forEach(p -> Fx.title(p, Component.literal(big), Component.literal(small), 6, 50, 14));
    }

    private static double ground(ServerLevel level, double x, double z) {
        int bx = Mth.floor(x), bz = Mth.floor(z), y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx, bz);
        // Ribs, roofs and the gorge round a camp are not the road.
        for (String camp : SITES) {
            Vec3 c = center(level.getServer(), camp);
            if (c != null && Math.max(Math.abs(x - c.x), Math.abs(z - c.z)) < 96) return y < c.y || y > c.y + 10 ? c.y + 1 : y;
        }
        return level.getFluidState(new BlockPos(bx, y - 1, bz)).is(FluidTags.WATER) ? y - 1.4 : y;
    }

    private static boolean ticking(ServerLevel level, Vec3 p) {
        return level.isPositionEntityTicking(BlockPos.containing(p));
    }

    static Block block(String id) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.parse(P + id));
    }

    // --- Stride ---

    private static void stride(ServerPlayer p) {
        float[] v = STRIDE.computeIfAbsent(p.getUUID(), k -> new float[]{0, 0, 0, 0, (float) p.getX(), (float) p.getZ()});
        double moved = Math.hypot(p.getX() - v[4], p.getZ() - v[5]);
        v[4] = (float) p.getX();
        v[5] = (float) p.getZ();
        if (v[3] > 0) v[3]--;
        if (moved > 3) return;
        if (p.isPassenger()) v[0] -= .2f;
        else if (moved > .07) {
            v[0] += p.isSprinting() ? .5f : .28f;
            v[1] = 0;
        } else if (++v[1] > 30) {
            if (v[1] == 31 && v[3] <= 0 && v[0] > 20 && CombatSystem.has(p, P + "spare_laces")) {
                v[1] = -80;
                v[3] = 1200;
            } else v[0] -= CombatSystem.has(p, P + "roadworn") ? .8f : 1.6f;
        }
        v[0] = Math.clamp(v[0], 0, 100);
        v[2] = v[0] >= 80 ? v[2] + 1 : 0;
        if (v[2] == 600) Hooks.signal(p, P + "long_stride");
        if (p.tickCount % 5 != 0) return;
        boost(p, v[0]);
        String note = v[2] > 0 && step(p, "stride", "minute") ? (int) v[2] / 20 + " of 30 s" : march != null && !march.ring ? "White: " + Math.max(0, (int) (march.s - TAIL - march.white)) : v[0] >= 100 ? "Full Stride" : "";
        Fx.gauge(p, v[0], note);
        if (v[0] >= 80 && moved > .1) p.serverLevel().sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY() + .1, p.getZ(), 1, .1, 0, .1, .01);
    }

    private static void boost(ServerPlayer p, float stride) {
        attribute(p, Attributes.MOVEMENT_SPEED, stride * .0035, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        attribute(p, Attributes.STEP_HEIGHT, stride >= 70 ? .5 : 0, AttributeModifier.Operation.ADD_VALUE);
        attribute(p, Attributes.JUMP_STRENGTH, stride >= 70 ? .07 : 0, AttributeModifier.Operation.ADD_VALUE);
    }

    private static void attribute(ServerPlayer p, Holder<Attribute> a, double amount, AttributeModifier.Operation op) {
        var in = p.getAttribute(a);
        ResourceLocation id = ResourceLocation.parse(P + "stride");
        if (in == null) return;
        if (amount <= 0) in.removeModifier(id);
        else in.addOrUpdateTransientModifier(new AttributeModifier(id, amount, op));
    }

    // --- where the marker of a step points while things move ---

    private static void markers() {
        for (String step : List.of("first_road arrive", "went_ahead go", "stop_her go", "one_sentence go", "one_lap lap")) {
            Quests.MOVES.put(P + step, LastMigration::way);
            if (!step.endsWith("lap")) Hooks.STEPS.put(P + step, p -> stands(p.server) ? "(The town still stands: right-click the Road Board, choose a road and beat the drum)" : "");
        }
        for (String step : List.of("holes iddo", "went_ahead gerda", "one_sentence dob", "one_sentence iddo", "news iddo", "straps ottoline", "stride ottoline", "two_lamps wick", "tied rolf", "letters pim")) {
            String[] q = step.split(" ");
            String id = switch (q[0]) {
                case "news", "stride" -> "back";
                case "straps" -> "brass";
                case "letters" -> "tell";
                default -> q[1];
            };
            Quests.MOVES.put(P + q[0] + " " + id, p -> march == null || march.ring ? null : Objects.requireNonNullElseGet(body(p, q[1]), () -> front(p)));
        }
        Quests.MOVES.put(P + "seven_lamps marl", p -> body(p, "marl"));
        Quests.MOVES.put(P + "stop_her six", p -> body(p, "number_six"));
        Quests.MOVES.put(P + "no_road follower", p -> march != null && !march.ring ? front(p) : body(p, "follower"));
        Quests.MOVES.put(P + "no_road down", LastMigration::street);
        Quests.MOVES.put(P + "one_sentence mother", LastMigrationExtra::halla);
        Quests.MOVES.put(P + "one_sentence drive", LastMigrationExtra::halla);
        Quests.MOVES.put(P + "one_sentence drum", LastMigrationExtra::down);
        Hooks.STEPS.put(P + "one_sentence mother", p -> LastMigrationExtra.foot(p) ? "(Right-click the basket at the marker: it pulls you up)" : "");
    }

    static GlobalPos mark(ServerPlayer p, Vec3 at) {
        ServerLevel level = Worldkeepers.level(p.server, NS);
        return at == null || level == null ? null : GlobalPos.of(level.dimension(), BlockPos.containing(at));
    }

    /** Somebody who is loaded, wherever they walk, or null. */
    private static GlobalPos body(ServerPlayer p, String who) {
        WkMob m = MobSystem.find(Worldkeepers.level(p.server, NS), P + who);
        return m == null ? null : mark(p, m.position());
    }

    /** The loose strap, whoever blocks the road, else the first house. In steps of four blocks, as each move sends the journal again. */
    static GlobalPos front(ServerPlayer p) {
        March m = march;
        if (m == null || m.ring) return null;
        GlobalPos boss = m.blocked > 0 ? body(p, m.road.boss) : null;
        if (boss != null) return boss;
        ServerLevel level = Worldkeepers.level(p.server, NS);
        Vec3 at = m.path.get(m.strap >= 0 ? m.s - m.strap * GAP : m.s);
        double x = Math.round(at.x / 4) * 4, z = Math.round(at.z / 4) * 4;
        return mark(p, new Vec3(x, level.isLoaded(BlockPos.containing(x, 0, z)) ? ground(level, x, z) + 2 : at.y, z));
    }

    private static boolean stands(MinecraftServer s) {
        return !fact(s, "line").equals("walking");
    }

    /** The front of the line, or the Road Board while the town stands. */
    private static GlobalPos way(ServerPlayer p) {
        return stands(p.server) ? MobSystem.home(p.server, P + "board") : front(p);
    }

    /** The next corner on the way down through Bide, or null at the last one. */
    private static GlobalPos street(ServerPlayer p) {
        int best = 0;
        double d = 1e9;
        for (int i = 0; at(p.server, "way_" + i) != null; i++) {
            double e = at(p.server, "way_" + i).distanceTo(p.position());
            if (e < d) {
                d = e;
                best = i;
            }
        }
        return mark(p, at(p.server, "way_" + (d > 60 ? 0 : best + 1)));
    }

    private static boolean atCamp(ServerLevel level, BlockPos pos) {
        int i = CAMPS.indexOf(camp(level.getServer()));
        WorldSystem.Site site = pos == null || !NS.equals(Worldkeepers.ns(level)) ? null : WorldSystem.siteAt(level, pos, 0);
        return i >= 0 && site != null && site.id().equals(P + SITES.get(i));
    }

    // --- the town ---

    private static void signal(ServerPlayer p, String id) {
        if (id.startsWith("kill:") && NS.equals(Worldkeepers.ns(p.level()))) {
            float[] v = STRIDE.get(p.getUUID());
            if (v != null && v[0] >= 80) Hooks.signal(p, P + "running_win");
        }
        MinecraftServer s = p.server;
        if (id.startsWith("boss:" + P)) {
            String boss = id.substring(5 + P.length());
            set(s, "beat_" + boss, "yes");
            if (boss.equals("number_six") && !fact(s, "six").equals("home")) {
                set(s, "six", "home");
                if (fact(s, "camp").equals("heel") && fact(s, "line").equals("pitched")) pitch(s, "heel");
            }
            if (boss.equals("follower") && !fact(s, "lid").equals("open")) open(p);
            return;
        }
        if (!id.startsWith(P)) return;
        String what = id.substring(P.length());
        if (what.startsWith("load_")) load(p, what.substring(5));
        else if (what.startsWith("road_")) set(s, "road", what.substring(5));
        else if (what.startsWith("pace_")) pace(p, what.substring(5));
        else switch (what) {
                case "depart" -> depart(p, false);
                case "inward" -> depart(p, true);
                case "whistle" -> whistle(p);
                case "roll_call" -> rollCall(p.serverLevel(), p.position());
                default -> {}
            }
    }

    private static void load(ServerPlayer p, String crate) {
        MinecraftServer s = p.server;
        boolean on = yes(s, "crate_" + crate);
        long loaded = CRATES.stream().filter(c -> yes(s, "crate_" + c)).count();
        if (!CRATES.contains(crate)) return;
        if (!on && loaded >= 3) {
            Fx.popup(p.serverLevel(), p.getEyePosition().add(p.getLookAngle().scale(2)), "FULL", 0xC4664E, 1);
            return;
        }
        set(s, "crate_" + crate, on ? null : "yes");
        set(s, "loaded", String.valueOf(loaded + (on ? -1 : 1)));
        Fx.sound(p.level(), p.position(), Sounds.get("sfx.hit_wood"), .7f, on ? .7f : 1.1f);
        p.displayClientMessage(Component.literal("Loaded: " + String.join(", ", CRATES.stream().filter(c -> yes(s, "crate_" + c)).toList())), true);
    }

    private static void pace(ServerPlayer p, String pace) {
        if (pace.equals("hard") && !yes(p.server, "crate_fodder")) pace = "steady";
        set(p.server, "pace", pace);
        Fx.popup(p.serverLevel(), p.getEyePosition().add(p.getLookAngle().scale(3)), pace.toUpperCase(Locale.ROOT), 0xF2C14E, 1.4f);
        drum(p.serverLevel(), p.position(), pace.equals("slow") ? 14 : pace.equals("hard") ? 6 : 10);
    }

    private static void drum(ServerLevel level, Vec3 at, int every) {
        Sched.repeat(4, every, n -> Fx.sound(level, at, Sounds.get("sfx.thud"), 2.4f, n == 3 ? .7f : .85f));
    }

    /** Why the line does not leave yet, or null. Only story, and always something that can be done from here. */
    private static String reason(MinecraftServer s, String camp, ServerPlayer by) {
        if (!fact(s, "resolution").equals(Facts.UNKNOWN)) return fact(s, "resolution").equals("free") ? "Nobody is leaving. They live here now." : null;
        return switch (camp) {
            case "kettle" -> {
                String lamps = quest(by, "seven_lamps");
                if (quest(by, "first_road").equals("step:load")) yield "Gerda: \"Three crates first. Then the drum.\" Right-click the Road Board to load them.";
                yield !lamps.startsWith("step:") || lamps.contains("step:board") ? null : "Dob: \"Walk with my mother once round the fire. Then we go.\"";
            }
            case "toll" -> fact(s, "book").equals("taken") ? null : "Gerda: \"Iddo wants to know what is in that book. We do not leave teachers behind.\" First put the names back into the Toll Book in the Toll House.";
            case "bend" -> fact(s, "marl").equals("laydown") ? null : "Dob: \"Not without my mother. She has sat down.\" Talk to Marl first.";
            case "heel" -> fact(s, "six").equals("home") ? null : "Gerda: \"Listen to that. I walked past her once. Not twice.\" First stop Number Six at Heel Lake.";
            case "turn" -> "Iddo: \"Not round again. Not now that we can read it.\" Follow the quest: from here the way leads inward.";
            default -> null;
        };
    }

    private static void depart(ServerPlayer p, boolean inward) {
        MinecraftServer s = p.server;
        ServerLevel level = Worldkeepers.level(s, NS);
        String camp = camp(s);
        if (!fact(s, "line").equals("pitched") && !fact(s, "line").equals(Facts.UNKNOWN) || !CAMPS.contains(camp)) return;
        String no = inward ? null : reason(s, camp, p);
        if (no != null) {
            tell(List.of(p), no, ChatFormatting.GOLD);
            return;
        }
        if (inward) set(s, "road", "inward");
        else if (!fact(s, "road").equals("high")) set(s, "road", "low");
        set(s, "way", null);
        set(s, "white", null);
        set(s, "lost", "0");
        set(s, "camp", camp);
        set(s, "line", "walking");
        Vec3 mid = center(s, SITES.get(CAMPS.indexOf(camp)));
        List<ServerPlayer> here = near(level, mid, 90);
        for (ServerPlayer q : here) {
            q.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 400, 0, false, false));
            Hooks.signal(q, P + (inward ? "inward" : "departed"));
            if (Keeper.of(q).flag(P + "road_told")) continue;
            Keeper.of(q).flag(P + "road_told", true);
            List.of("How the road works:",
                    "- Walk beside the houses, or right-click one to ride it. Sneak gets you off.",
                    "- The yellow bar shows how far it is to the next camp.",
                    "- The white bar is the White. It follows the last house. If it catches up, you lose a crate.",
                    "- Right-click the first house, the one with the drum, to go faster or slower.",
                    "- Too far away? Right-click with the Caravan Whistle.").forEach(line -> tell(List.of(q), line, ChatFormatting.GOLD));
        }
        drum(level, p.position(), 14);
        title(here, inward ? "There is no road" : "The line moves", inward ? "Walk with the houses to the Heath" : "Walk beside the houses to the next camp");
        WorldSystem.put(s, P + SITES.get(CAMPS.indexOf(camp)), P + camp + "_cold");
    }

    private static String camp(MinecraftServer s) {
        String c = fact(s, "camp");
        return c.equals(Facts.UNKNOWN) ? "kettle" : c;
    }

    private static void pitch(MinecraftServer s, String camp) {
        ServerLevel level = Worldkeepers.level(s, NS);
        Vec3 fire = at(s, camp + "_fire"), mid = center(s, SITES.get(CAMPS.indexOf(camp)));
        // Walls are about to appear, so everybody waits at the fire.
        for (ServerPlayer p : near(level, mid, 66)) {
            p.stopRiding();
            WorldSystem.warp(p, level, BlockPos.containing(fire));
        }
        WorldSystem.put(s, P + SITES.get(CAMPS.indexOf(camp)), P + camp + "_town" + (fact(s, "six").equals("home") && !camp.equals("turn") ? "8" : ""));
        settle(s);
    }

    /** Puts every person where the story has them now. Safe to call at any time. */
    private static void settle(MinecraftServer s) {
        String camp = camp(s), end = fact(s, "resolution");
        boolean over = !end.equals(Facts.UNKNOWN), home = camp.equals("home"), walking = fact(s, "line").equals("walking");
        for (String who : LINE) {
            if (over && who.equals("ottoline") && yes(s, "ottoline_moved")) continue;
            String to = home || end.equals("free") || end.equals("share") && List.of("dob", "marl", "iddo", "pim").contains(who) ? "bide_" + who : walking || !CAMPS.contains(camp) ? null : camp + "_" + who;
            if (!over && !home && who.equals("marl") && fact(s, "marl").equals("laydown")) to = "laydown_marl";
            if (!over && !home && who.equals("wen") && !fact(s, "six").equals("home")) to = camp.equals("heel") && !walking ? "lake_wen" : "laydown_wen";
            if (to == null) continue;
            WkMob old = MobSystem.find(Worldkeepers.level(s, NS), P + who);
            if (old != null) old.setNoAi(false);
            MobSystem.place(s, P + who, P + to);
        }
        if (CAMPS.contains(camp) && !walking) MobSystem.place(s, P + "board", P + camp + "_board");
        if ((home || over) && !Facts.get(s, "false_heaven:crane").equals("gone")) MobSystem.place(s, P + "crane", P + "bide_crane");
        if (end.equals("free")) for (String who : List.of("tace", "osk")) MobSystem.place(s, P + who, P + (who.equals("tace") ? "bide_tace" : "laydown_osk"));
        if (over) set(s, "ottoline_moved", "yes");
    }

    private static void resolved(MinecraftServer s, String how) {
        stop();
        boolean free = how.equals("free");
        set(s, "line", "pitched");
        set(s, "camp", free ? "home" : "kettle");
        CRATES.forEach(c -> set(s, "crate_" + c, null));
        set(s, "loaded", "0");
        if (!free) WorldSystem.put(s, P + "kettle_ford", P + "kettle_town8");
        settle(s);
        // After stay the line never leaves, so five clean camps cannot happen.
        if (free) for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            if (quest(p, "one_lap").startsWith("step:")) {
                Hooks.signal(p, P + "clean_road", 5);
                break;
            }
        }
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            Keeper.of(p).flag("ability_roadmaking", true);
            Keeper.of(p).sync();
        }
    }

    // --- the march ---

    private static void tick(MinecraftServer s) {
        clock++;
        ServerLevel level = Worldkeepers.level(s, NS);
        if (level == null || level.players().isEmpty() && fact(s, "line").equals("pitched")) {
            marlTicks = 0;
            return;
        }
        unblank(level, false);
        String line = fact(s, "line");
        if (line.equals("walking") || line.equals("ring")) {
            herd(s, level, false);
            if (march == null) resume(s, level, line.equals("ring"));
            if (march != null) step(s, level);
            // A crash can save walking before the drum or inward signal.
            if (line.equals("walking")) for (ServerPlayer p : level.players()) {
                if (step(p, "first_road", "go")) Hooks.signal(p, P + "departed");
                if (step(p, "no_road", "go") && fact(s, "road").equals("inward")) Hooks.signal(p, P + "inward");
            }
        } else {
            if (march != null) stop();
            herd(s, level, true);
            marl(s, level);
        }
        if (chase != null || clock % 20 == 0) chase(s, level);
    }

    /** The beasts at the arch: they carry houses round it until the lid opens, and afterwards they do what was decided. */
    private static void herd(MinecraftServer s, ServerLevel level, boolean on) {
        Vec3 o = heath(s);
        String how = fact(s, "resolution");
        on &= o != null && !near(level, o, 120).isEmpty() && (!how.equals(Facts.UNKNOWN) || !fact(s, "lid").equals("open") && !camp(s).equals("heath"));
        double way = clock * .06;
        for (int i = 0; i < ROUND.length; i++) {
            String id = HERD.get(i);
            boolean here = on;
            double x, z, yaw;
            switch (how) {
                case "keep" -> {
                    x = (way + i * 25) % 200 - 100;
                    z = 18;
                    yaw = -90;
                }
                case "share" -> {
                    if (i > 4) id = "amble";
                    x = i > 4 ? 9 + (i - 5) * 5 : -18;
                    z = i > 4 ? 17 - (i - 5) * 11 : (way + i * 26) % 130 - 66;
                    yaw = i > 4 ? i * 70 : 0;
                }
                case "free" -> {
                    id = "amble";
                    here &= i < 6;
                    double a = clock * .0012 + i * Math.PI / 3;
                    x = Math.cos(a) * 15;
                    z = Math.sin(a) * 15;
                    yaw = Math.toDegrees(a);
                }
                default -> {
                    here &= i < 5;
                    double a = 1.3 + clock * .0022 + i * Math.PI * .4;
                    x = Math.cos(a) * 20;
                    z = Math.sin(a) * 20;
                    yaw = Math.toDegrees(a);
                }
            }
            WkMob m = ROUND[i];
            Vec3 p = here ? o.add(x, 0, z) : null;
            boolean gone = p == null || !ticking(level, p);
            if (m != null && (gone || m.isRemoved() || !m.contentId().equals(P + id))) {
                m.discard();
                m = ROUND[i] = null;
            }
            if (gone) continue;
            double y = ground(level, p.x, p.z);
            if (m == null) {
                m = MobSystem.spawn(level, P + id, BlockPos.containing(p.x, y, p.z));
                if (m == null) continue;
                LIVE.add(m.getUUID());
                m.addTag("lm_line");
                m.setInvulnerable(true);
                m.setNoAi(true);
                m.noPhysics = true;
                ROUND[i] = m;
            }
            float turn = Mth.wrapDegrees((float) yaw);
            m.setPos(p.x, y, p.z);
            m.setYRot(turn);
            m.setYBodyRot(turn);
            m.setYHeadRot(turn);
        }
    }

    /** Makes the march from the saved facts, at its start or after a restart. */
    private static void resume(MinecraftServer s, ServerLevel level, boolean ring) {
        if (s.getPlayerList().getPlayers().isEmpty()) return;
        March m = new March();
        m.ring = ring;
        String camp = camp(s), road = fact(s, "road");
        m.road = ring || road.equals("inward") ? INWARD : ROADS.getOrDefault(camp + "." + road, ROADS.get("kettle.low"));
        m.path = ring ? circle(heath(s), camp.equals("home") ? 78 : 46) : road.equals("inward") ? straight(center(s, "the_turn"), heath(s), 50) : road(s, CAMPS.indexOf(camp), m.road, road.equals("high"));
        if (m.path == null) return;
        m.s = number(s, "way", 96);
        m.white = number(s, "white", (int) (96 - TAIL - 150));
        while (m.event < m.road.events.length && m.s > m.path.len() * MARKS[m.event]) m.event++;
        m.bossDone = m.road.boss == null || beaten(s, m.road.boss) || m.s > m.path.len() * .5;
        march = m;
    }

    private static final double[] MARKS = {.24, .38, .74};

    private static Path road(MinecraftServer s, int from, Road road, boolean high) {
        Vec3 a = center(s, SITES.get(from)), b = center(s, SITES.get((from + 1) % 5)), o = heath(s);
        if (a == null || b == null || o == null) return null;
        Vec3 out = a.add(b).scale(.5).subtract(o).multiply(1, 0, 1).normalize(), w = road.site == null ? o.add(out.scale(high ? 575 : 352)) : center(s, road.site), c = w.scale(2).subtract(a.add(b).scale(.5));
        List<Vec3> pts = new ArrayList<>();
        Vec3 last = a;
        pts.add(a);
        for (int i = 1; i <= 4000; i++) {
            double t = i / 4000.0;
            Vec3 p = a.scale((1 - t) * (1 - t)).add(c.scale(2 * t * (1 - t))).add(b.scale(t * t));
            if (p.subtract(last).horizontalDistance() >= 1) pts.add(last = p);
        }
        return new Path(pts);
    }

    private static Path straight(Vec3 a, Vec3 b, double stop) {
        if (a == null || b == null) return null;
        List<Vec3> pts = new ArrayList<>();
        Vec3 d = b.subtract(a).multiply(1, 0, 1);
        for (int i = 0; i < d.length() - stop; i++) pts.add(a.add(d.normalize().scale(i)));
        return new Path(pts);
    }

    private static Path circle(Vec3 o, double r) {
        if (o == null) return null;
        List<Vec3> pts = new ArrayList<>();
        int n = (int) (2 * Math.PI * r);
        for (int i = 0; i <= n; i++) pts.add(o.add(Math.cos(2 * Math.PI * i / n) * r, 0, Math.sin(2 * Math.PI * i / n) * r));
        return new Path(pts);
    }

    private static void step(MinecraftServer s, ServerLevel level) {
        March m = march;
        Vec3 lead = m.path.get(m.s);
        List<ServerPlayer> with = level.players().stream().filter(p -> !p.isSpectator() && m.path.get(m.path.nearest(p.position())).subtract(p.position()).horizontalDistance() < 130 && (m.ring || Math.abs(m.path.nearest(p.position()) - m.s) < 260)).toList();
        bars(level, with);
        if (m.ring) {
            if (with.isEmpty()) return;
            m.s = (m.s + .15) % m.path.len();
            move(s, level);
            if (clock % 60 == 0 && !fact(s, "lid").equals("open")) follower(s, level);
            return;
        }
        // Nobody here: the line rests. Nobody for two minutes while somebody is playing: it arrives without them.
        if (with.isEmpty()) {
            if (++m.away > 2400) arrive(s, level);
            return;
        }
        m.away = 0;
        m.age++;
        String pace = fact(s, "pace");
        double speed = pace.equals("slow") ? .115 : pace.equals("hard") ? .235 : .175;
        if (m.age < 60) speed = 0;
        if (m.halt > 0) {
            m.halt--;
            speed = 0;
        }
        if (!m.bossDone && m.s > m.path.len() * .5 - 22) speed = boss(s, level, with, lead) ? speed : 0;
        m.s += speed;
        if (m.age > 200 && m.blocked == 0 && m.road != INWARD) m.white += .125;
        if (m.age % 40 == 0) {
            set(s, "way", String.valueOf((int) m.s));
            set(s, "white", String.valueOf((int) m.white));
        }
        move(s, level);
        if (m.road != INWARD) white(s, level, with);
        if (m.choice != null) choose(level, lead, with);
        else if (m.event < m.road.events.length && m.s > m.path.len() * MARKS[m.event]) event(s, level, with, m.road.events[m.event++]);
        if (m.strap >= 0) strap(level, with);
        if (m.s >= m.path.len() - (m.road == INWARD ? 2 : 52)) arrive(s, level);
    }

    private static void bars(ServerLevel level, List<ServerPlayer> with) {
        March m = march;
        if (clock % 10 != 0) return;
        for (ServerBossEvent b : List.of(BAR, WHITE)) for (ServerPlayer p : List.copyOf(b.getPlayers())) if (!with.contains(p) || m.ring) b.removePlayer(p);
        if (m.ring) return;
        String pace = fact(level.getServer(), "pace");
        BAR.setName(Component.literal("Overmorrow, " + m.road.name + (m.halt > 0 || m.blocked > 0 ? ", halted" : ", " + (pace.equals(Facts.UNKNOWN) ? "steady" : pace))));
        BAR.setProgress((float) Math.clamp(m.s / m.path.len(), 0, 1));
        double gap = m.s - TAIL - m.white;
        WHITE.setName(Component.literal("The White: " + Math.max(0, (int) gap) + " steps behind the last house"));
        WHITE.setProgress((float) Math.clamp(1 - gap / 160, 0, 1));
        for (ServerPlayer p : with) {
            BAR.addPlayer(p);
            if (m.road != INWARD) WHITE.addPlayer(p);
        }
    }

    /** Slides one creature or person to its place. Makes it when its place is in reach, drops it when not. */
    private static void put(ServerLevel level, String id, double s, double side, boolean person, boolean backwards) {
        March m = march;
        if (m.ring) s = Mth.positiveModulo(s, m.path.len());
        WkMob mob = m.crew.get(id + side);
        if (s < 1) return;
        Vec3 at = m.path.get(s), d = m.path.dir(s), p = at.add(-d.z * side, 0, d.x * side);
        if (!ticking(level, p)) {
            if (mob != null && !person) mob.discard();
            m.crew.remove(id + side);
            return;
        }
        double y = person ? ground(level, p.x, p.z) : (ground(level, p.x, p.z) + ground(level, p.x + d.x * 3, p.z + d.z * 3) + ground(level, p.x - d.x * 3, p.z - d.z * 3)) / 3;
        if (mob == null || mob.isRemoved()) {
            if (person) {
                if (clock % 20 != 0) return;
                mob = MobSystem.find(level, P + id);
                if (mob == null || mob.position().distanceTo(p) > 60) {
                    MobSystem.place(level, P + id, BlockPos.containing(p.x, y, p.z));
                    mob = MobSystem.find(level, P + id);
                }
            } else {
                mob = MobSystem.spawn(level, P + id, BlockPos.containing(p.x, y, p.z));
                if (mob != null) {
                    LIVE.add(mob.getUUID());
                    mob.addTag("lm_line");
                    mob.setInvulnerable(true);
                }
            }
            if (mob == null) return;
            mob.setNoAi(true);
            mob.noPhysics = true;
            m.crew.put(id + side, mob);
            m.heights.put(id + side, y);
        }
        double h = m.heights.merge(id + side, y, (a, b) -> a + (b - a) * .14);
        float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z)) + (backwards ? 180 : 0);
        mob.setPos(p.x, h, p.z);
        mob.setYRot(yaw);
        mob.setYBodyRot(yaw);
        mob.setYHeadRot(yaw);
    }

    private static void move(MinecraftServer s, ServerLevel level) {
        March m = march;
        for (int i = 0; i < 8; i++) if (i != 5 || fact(s, "six").equals("home")) put(level, "line_" + HOUSES.get(i), m.s - i * GAP, 0, false, false);
        for (int i = 0; i < 6; i++) put(level, WALKERS.get(i % 3), m.s - 16 - i * GAP, i % 2 == 0 ? 5.2 + i * .1 : -5.2 - i * .1, false, false);
        if (camp(s).equals("home")) return;
        put(level, "gerda", m.s + 7, -2.5, true, false);
        put(level, "rolf", m.s + 14, 3, true, false);
        put(level, "dob", m.s - GAP, -4.2, true, false);
        put(level, "ottoline", m.s - 2 * GAP, 4.2, true, false);
        put(level, "iddo", m.s - 4 * GAP, -4.2, true, false);
        put(level, "pim", m.s - 4 * GAP - 2, -5.6, true, false);
        if (fact(s, "six").equals("home")) put(level, "wen", m.s - 5 * GAP, 4.4, true, false);
        if (!fact(s, "marl").equals("laydown")) put(level, "marl", m.s - 6 * GAP - 4, -4, true, false);
        put(level, "wick", m.s - TAIL, 0, true, true);
    }

    private static void white(MinecraftServer s, ServerLevel level, List<ServerPlayer> with) {
        March m = march;
        put(level, "white_sheet", m.white - 10, 0, false, false);
        if (m.white > 1 && clock % 3 == 0) {
            Vec3 at = m.path.get(m.white), d = m.path.dir(m.white);
            for (int i = -13; i <= 13; i++) {
                double x = at.x - d.z * i + level.random.nextGaussian() * 1.2, z = at.z + d.x * i + level.random.nextGaussian() * 1.2;
                blank(level, x, z);
            }
            if (level.isLoaded(BlockPos.containing(at))) level.sendParticles(ParticleTypes.WHITE_ASH, at.x, ground(level, at.x, at.z) + 2, at.z, 30, 6, 2, 6, .02);
        }
        if (clock % 10 == 0) for (ServerPlayer p : with) {
            double q = m.path.nearest(p.position());
            if (q > m.white - 3 || q < 60 || m.path.get(q).subtract(p.position()).horizontalDistance() > 15) continue;
            Vec3 tail = m.path.get(m.s - TAIL - 3);
            p.stopRiding();
            Hooks.gauge(p, -100);
            Fx.flash(p, 0xFFF4F1EA, 16);
            WorldSystem.warp(p, level, BlockPos.containing(tail.x, ground(level, tail.x, tail.z), tail.z));
            title(List.of(p), "The White", "It caught you. Stay in front of the last house");
        }
        if (m.white < m.s - TAIL) return;
        m.white -= 75;
        String crate = CRATES.stream().filter(c -> yes(s, "crate_" + c)).findFirst().orElse(null);
        if (yes(s, "crate_medicine")) crate = "medicine";
        else set(s, "lost", String.valueOf(number(s, "lost", 0) + 1));
        if (crate != null) {
            set(s, "crate_" + crate, null);
            set(s, "loaded", String.valueOf(Math.max(0, number(s, "loaded", 1) - 1)));
        }
        Vec3 tail = m.path.get(m.s - TAIL);
        Fx.popup(level, tail.add(0, 5, 0), "WHO?", 0xF4F1EA, 2);
        tell(with, "The White has touched the last house. " + ("medicine".equals(crate) ? "The medicine brings them round." : "Somebody has forgotten what they are called after.") + (crate == null ? "" : " One crate is gone."), ChatFormatting.WHITE);
    }

    /** Turns the ground white for those who look at it. The real blocks never change. */
    private static void blank(ServerLevel level, double x, double z) {
        BlockPos in = BlockPos.containing(x, 0, z);
        if (!level.isLoaded(in)) return;
        BlockPos b = in.atY(level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, in.getX(), in.getZ()) - 1);
        if (!level.getBlockState(b).isCollisionShapeFullBlock(level, b)) return;
        ClientboundBlockUpdatePacket fake = new ClientboundBlockUpdatePacket(b, block("blank_ground").defaultBlockState());
        for (ServerPlayer p : level.players()) if (p.blockPosition().closerThan(b, 110)) p.connection.send(fake);
        BLANKED.add(Map.entry(clock + 700, b));
    }

    private static void unblank(ServerLevel level, boolean all) {
        while (!BLANKED.isEmpty() && (all || BLANKED.peek().getKey() < clock)) {
            BlockPos b = BLANKED.poll().getValue();
            if (!level.isLoaded(b)) continue;
            ClientboundBlockUpdatePacket real = new ClientboundBlockUpdatePacket(level, b);
            for (ServerPlayer p : level.players()) p.connection.send(real);
        }
    }

    /** Something waits in the middle of this road. True when the line may walk on. */
    private static boolean boss(MinecraftServer s, ServerLevel level, List<ServerPlayer> with, Vec3 lead) {
        March m = march;
        String id = m.road.boss;
        if (m.blocked++ == 0) {
            if (id.equals("turnpike") && yes(s, "crate_trade")) {
                tell(with, "Gerda pays with the trade goods. The posts step aside. One of them says thank you.", ChatFormatting.GOLD);
                m.bossDone = true;
                m.blocked = 0;
                return true;
            }
            title(with, "The line halts", "Defeat what blocks the road at the front");
        }
        boolean beaten = beaten(s, id);
        // A dying boss is not found, and waking it again would settle a second copy while the line walks on.
        if (!beaten && (m.blocked % 100 == 1 && MobSystem.find(level, P + id) == null || m.blocked == 1)) with.stream().min(Comparator.comparingDouble(p -> p.position().distanceToSqr(lead))).ifPresent(p -> MobSystem.wake(p, P + id));
        if (!beaten && m.blocked < 2000) return false;
        if (!beaten) tell(with, "Gerda: \"It is busy with you. Good. We walk round it.\"", ChatFormatting.GOLD);
        m.bossDone = true;
        m.blocked = 0;
        return true;
    }

    private static void event(MinecraftServer s, ServerLevel level, List<ServerPlayer> with, String kind) {
        March m = march;
        Runnable lose = () -> {
            if (yes(s, "crate_medicine")) {
                set(s, "crate_medicine", null);
                set(s, "loaded", String.valueOf(Math.max(0, number(s, "loaded", 1) - 1)));
                tell(with, "The medicine crate stays with them. They catch up before dark.", ChatFormatting.GOLD);
            } else set(s, "lost", String.valueOf(number(s, "lost", 0) + 1));
        };
        boolean seats = yes(s, "crate_seats"), bells = yes(s, "crate_bells"), timber = yes(s, "crate_timber");
        switch (kind) {
            case "elder" -> {
                if (seats) tell(with, "Old Garrit of Nine Posts has sat down. There is a seat for him. He pretends it was his idea.", ChatFormatting.GOLD);
                else ask(with, new Choice("Old Garrit has sat down", "Wait for him", "Walk on without him", () -> m.halt = 260, () -> {
                    lose.run();
                    tell(with, "Gerda: \"He goes ahead. To warm the beds.\" Nobody looks at anybody.", ChatFormatting.GRAY);
                }));
            }
            case "family" -> {
                if (seats) tell(with, "A family by the road: three, and a goat. There are seats. The goat takes two.", ChatFormatting.GOLD);
                else ask(with, new Choice("A family by the road, and a goat", "Help them up", "Leave them a lamp", () -> {
                    m.halt = 200;
                    with.forEach(p -> Hooks.run(p, List.of("give:" + P + "goat_cheese*1", "xp:30")));
                }, () -> tell(with, "They wave. They will be at the next camp, late, with your lamp.", ChatFormatting.GRAY)));
            }
            case "fork" -> ask(with, new Choice("A fork", "Over the rise: longer", "Stream bed: shorter, with a Burr", () -> m.white += 22, () -> {
                m.s = Math.min(m.s + 6, m.path.len());
                m.white -= 30;
                ambush(level, with, "burr");
            }));
            case "wind", "fog" -> {
                if (bells) tell(with, (kind.equals("fog") ? "Fog. " : "Wind. ") + "You hear every house by its bell. Nobody lets go.", ChatFormatting.GOLD);
                else ask(with, new Choice(kind.equals("fog") ? "Fog over the road" : "Wind on the pass", "Kneel and wait", "Walk on, somebody gets lost", () -> m.halt = 240, () -> {
                    lose.run();
                    with.forEach(p -> p.addEffect(new MobEffectInstance(kind.equals("fog") ? MobEffects.BLINDNESS : MobEffects.MOVEMENT_SLOWDOWN, 120)));
                }));
            }
            case "bridge" -> {
                if (timber) tell(with, "Two planks short. Ottoline has two planks. \"It'll hold.\"", ChatFormatting.GOLD);
                else ask(with, new Choice("The bridge is two planks short", "Mend it", "Through the water, to a Trunk Crab", () -> m.halt = 280, () -> ambush(level, with, "trunk_crab")));
            }
            case "strap" -> {
                if (timber) {
                    tell(with, "A strap goes. The spare timber takes the weight.", ChatFormatting.GOLD);
                    return;
                }
                List<Integer> up = new ArrayList<>(List.of(1, 2, 3, 4, 6));
                m.strap = up.get(level.random.nextInt(up.size()));
                m.strapTicks = 0;
                title(with, "SNAP!", "A strap on the " + List.of("Drum House", "Kitchen", "Wright's Shop", "Stores", "School", "Map House", "Sickhouse", "Lamp House").get(m.strap) + ". Run to that house and right-click it");
            }
            case "burr" -> {
                if (yes(s, "crate_water")) tell(with, "Burrs all over the road. Somebody tips a barrel out in front of them. They let go of the road and float off, singing.", ChatFormatting.GOLD);
                else ambush(level, with, kind);
            }
            default -> ambush(level, with, kind);
        }
    }

    private static void ambush(ServerLevel level, List<ServerPlayer> with, String mob) {
        for (ServerPlayer p : with) {
            double a = level.random.nextDouble() * Math.PI * 2, x = p.getX() + Math.cos(a) * 11, z = p.getZ() + Math.sin(a) * 11;
            WkMob m = MobSystem.spawn(level, P + mob, BlockPos.containing(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z)), z));
            if (m != null) m.setTarget(p);
            Fx.popup(level, p.getEyePosition().add(p.getLookAngle().scale(3)), mob.replace('_', ' ').toUpperCase(Locale.ROOT) + "!", 0xFFB030, 1.5f);
        }
    }

    private static void ask(List<ServerPlayer> with, Choice c) {
        march.choice = c;
        march.choiceTicks = 220;
        title(with, c.title, "Blue fire, left: " + c.left + "   |   Orange fire, right: " + c.right);
        tell(with, c.title + ". Walk to one of the two fires beside the front of the line and stand there. BLUE, on the left: " + c.left + ". ORANGE, on the right: " + c.right + ". If you ride, sneak to get off first.", ChatFormatting.GOLD);
    }

    private static void choose(ServerLevel level, Vec3 lead, List<ServerPlayer> with) {
        March m = march;
        Vec3 d = m.path.dir(m.s);
        int left = 0, right = 0;
        for (ServerPlayer p : with) {
            Vec3 q = m.path.get(m.path.nearest(p.position())), e = m.path.dir(m.path.nearest(p.position()));
            double side = (p.getX() - q.x) * -e.z + (p.getZ() - q.z) * e.x;
            if (p.isPassenger() || Math.abs(side) < 1.2) continue;
            if (side < 0) left++;
            else right++;
        }
        if (m.choiceTicks % 8 == 0) for (int side : new int[]{-1, 1}) {
            Vec3 at = lead.add(d.scale(4)).add(-d.z * side * 7, 0, d.x * side * 7);
            double y = ground(level, at.x, at.z);
            Fx.line(level, side < 0 ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME, new Vec3(at.x, y, at.z), new Vec3(at.x, y + 5, at.z), .5);
            if (m.choiceTicks % 72 == 0) Fx.popup(level, new Vec3(at.x, y + 6, at.z), side < 0 ? "< " + m.choice.left : m.choice.right + " >", side < 0 ? 0x7FB6D8 : 0xF2A04E, 1.3f);
        }
        if (--m.choiceTicks % 20 == 0) for (ServerPlayer p : with) p.displayClientMessage(Component.literal("Stand at a fire to choose: blue " + left + ", orange " + right + ". " + m.choiceTicks / 20 + " s"), true);
        if (m.choiceTicks > 0) return;
        Choice c = m.choice;
        m.choice = null;
        boolean goRight = right > left;
        title(with, "", goRight ? c.right : c.left);
        (goRight ? c.onRight : c.onLeft).run();
    }

    private static void strap(ServerLevel level, List<ServerPlayer> with) {
        March m = march;
        Vec3 at = m.path.get(m.s - m.strap * GAP);
        if (m.strapTicks++ % 20 == 0) Fx.popup(level, at.add(0, ground(level, at.x, at.z) - at.y + 8.5, 0), "SNAP!", 0xE05030, 1.6f);
        if (m.strapTicks % 6 == 0) Fx.line(level, ParticleTypes.FLAME, new Vec3(at.x, ground(level, at.x, at.z) + 8, at.z), new Vec3(at.x, ground(level, at.x, at.z) + 16, at.z), .6);
        if (m.strapTicks < 560) return;
        m.strap = -1;
        m.halt = 260;
        tell(with, "The house slides. The line halts while Ottoline ties it. She says some words.", ChatFormatting.GOLD);
    }

    private static void arrive(MinecraftServer s, ServerLevel level) {
        March m = march;
        List<ServerPlayer> with = near(level, m.path.get(m.s), 170);
        String from = camp(s);
        if (m.road == INWARD) {
            stop();
            set(s, "camp", "heath");
            set(s, "way", null);
            set(s, "line", "ring");
            title(with, "The Follower is here", "Defeat it. The houses walk round you and keep it inside");
            return;
        }
        int lost = number(s, "lost", 0);
        String to = CAMPS.get((CAMPS.indexOf(from) + 1) % 5);
        stop();
        for (String key : List.of("way", "white", "road", "pace")) set(s, key, null);
        CRATES.forEach(c -> set(s, "crate_" + c, null));
        set(s, "loaded", "0");
        set(s, "camp", to);
        set(s, "line", "pitched");
        Vec3 mid = center(s, SITES.get(CAMPS.indexOf(to)));
        for (ServerPlayer p : with) {
            p.stopRiding();
            if (p.position().subtract(mid).horizontalDistance() < 120) WorldSystem.warp(p, level, WorldSystem.find(s, P + to + "_fire"));
            if (lost == 0) Hooks.signal(p, P + "clean_road");
            Hooks.run(p, List.of("xp:" + (lost == 0 ? 90 : 50), "give:" + P + "treadwool*" + (lost == 0 ? 3 : 1)));
        }
        pitch(s, to);
        Facts.set(s, REACHED.get(CAMPS.indexOf(to)), "yes");
        title(with, "Camp", lost == 0 ? "Everybody is here" : lost + " missing. They will turn up. They always turn up");
        Sched.in(230, () -> rollCall(level, mid));
    }

    /** Eight names in walking order. The sixth is a silence until Number Six is home. */
    private static void rollCall(ServerLevel level, Vec3 mid) {
        boolean six = fact(level.getServer(), "six").equals("home");
        Sched.repeat(8, 26, i -> {
            double a = i * Math.PI / 4;
            Vec3 at = new Vec3(mid.x + Math.cos(a) * 16, ground(level, mid.x + Math.cos(a) * 16, mid.z + Math.sin(a) * 16) + 5, mid.z + Math.sin(a) * 16);
            if (i == 5 && !six) Fx.popup(level, at, "...", 0x8A917A, 1.2f);
            else {
                Fx.popup(level, at, CALLS.get(i), 0xF2C14E, 1.5f);
                Fx.sound(level, at, Sounds.get("sfx.thud"), 1.6f, .8f + i * .04f);
            }
        });
    }

    private static void stop() {
        March m = march;
        march = null;
        BAR.removeAllPlayers();
        WHITE.removeAllPlayers();
        if (m == null) return;
        m.crew.values().forEach(e -> {
            LIVE.remove(e.getUUID());
            if (e.isRemoved()) return;
            if (e.getTags().contains("lm_line")) {
                e.ejectPassengers();
                e.discard();
            } else {
                e.setNoAi(false);
                e.noPhysics = false;
            }
        });
    }

    /** Back to the people: beside the walking line, or into the camp where the town stands. */
    static void toLine(ServerPlayer p) {
        int i = CAMPS.indexOf(camp(p.server));
        if (march != null && !march.ring) whistle(p);
        else WorldSystem.warp(p, P + (i < 0 ? "bide" : SITES.get(i)));
    }

    /** Once a second: when nobody has stood on the planks for two seconds they go, after twelve at the earliest and a minute at the latest. */
    private static void rollUp(ServerLevel level, List<BlockPos> laid, int left, int most) {
        Sched.in(20, () -> {
            boolean used = level.players().stream().anyMatch(p -> laid.contains(p.blockPosition().below()) || laid.contains(p.blockPosition()));
            int next = used ? Math.max(2, left - 1) : left - 1;
            if (next > 0 && most > 0) rollUp(level, laid, next, most - 1);
            else for (BlockPos b : laid) if (level.getBlockState(b).is(Blocks.SPRUCE_PLANKS)) level.setBlock(b, Blocks.AIR.defaultBlockState(), 3);
        });
    }

    private static void whistle(ServerPlayer p) {
        ServerLevel level = Worldkeepers.level(p.server, NS);
        if (p.level() != level) {
            tell(List.of(p), "Somewhere very far away, a goat looks up.", ChatFormatting.GRAY);
            return;
        }
        Fx.sound(level, p.position(), Sounds.get("sfx.whistle"), 1.5f, 1.2f);
        String camp = camp(p.server);
        if (march != null) {
            Vec3 at = march.path.get(Math.max(2, march.ring ? march.s : march.s - TAIL + 6)), d = march.path.dir(march.s);
            level.getChunk(BlockPos.containing(at));
            WorldSystem.warp(p, level, BlockPos.containing(at.x - d.z * 5, ground(level, at.x - d.z * 5, at.z + d.x * 5), at.z + d.x * 5));
        } else WorldSystem.warp(p, P + (CAMPS.contains(camp) ? camp + "_fire" : "bide_square"));
    }

    // --- first steps, last steps ---

    /** Marl's round of the fire. She only walks while somebody walks beside her. */
    private static void marl(MinecraftServer s, ServerLevel level) {
        if (!camp(s).equals("kettle")) return;
        List<ServerPlayer> walkers = level.players().stream().filter(q -> q.isAlive() && step(q, "seven_lamps", "marl")).toList();
        Vec3 mid = center(s, "kettle_ford");
        WkMob m = mid == null || walkers.isEmpty() && marlTicks == 0 ? null : MobSystem.find(level, P + "marl");
        if (walkers.isEmpty()) {
            if (m != null) m.setNoAi(false);
            marlTicks = 0;
        }
        if (m == null || walkers.isEmpty()) return;
        ServerPlayer p = walkers.stream().filter(q -> q.position().distanceTo(m.position()) <= 6).findFirst().orElse(null);
        if (p == null) {
            if (clock % 100 == 0 && marlTicks > 0 && walkers.stream().anyMatch(q -> q.position().distanceTo(mid) <= 60)) m.say("You are ahead, dear. I am looking at something.");
            return;
        }
        Vec3 stand = at(s, "kettle_marl").subtract(mid);
        // Ten blocks out is between the benches and Gerda, who stands beside the drum stage.
        double r = Math.max(10, stand.horizontalDistance() - marlTicks * .02), a = Math.atan2(stand.z, stand.x) + marlTicks * .1 / 10;
        m.setNoAi(true);
        if (++marlTicks % 20 == 0) p.displayClientMessage(Component.literal("Once round the fire: " + Math.min(100, (int) (marlTicks * .1 / (2 * Math.PI * 10) * 100)) + "%"), true);
        double x = mid.x + Math.cos(a) * r, z = mid.z + Math.sin(a) * r;
        m.setPos(x, stand.y + mid.y, z);
        float yaw = (float) Math.toDegrees(a);
        m.setYRot(yaw);
        m.setYBodyRot(yaw);
        m.setYHeadRot(yaw);
        if (marlTicks == 150) m.say("My son worries. He thinks I do not see the crumbs.");
        if (marlTicks == 380) m.say("I'm not slow. I'm looking at things. There, that one is a cloud.");
        if (marlTicks * .1 < 2 * Math.PI * 10) return;
        marlTicks = 0;
        m.setNoAi(false);
        near(level, mid, 60).forEach(q -> Hooks.signal(q, P + "beside_marl"));
    }

    /** Keeps the Follower on the Heath as long as somebody has to fight it. */
    private static void follower(MinecraftServer s, ServerLevel level) {
        Vec3 o = heath(s);
        ServerPlayer p = near(level, o, 60).stream().filter(q -> q.isAlive() && step(q, "no_road", "follower")).findFirst().orElse(null);
        if (p == null || MobSystem.find(level, P + "follower") != null) return;
        WkMob boss = MobSystem.spawn(level, P + "follower", BlockPos.containing(o.x + 16, ground(level, o.x + 16, o.z), o.z));
        if (boss != null) MobSystem.wake(p, P + "follower");
    }

    private static void open(ServerPlayer by) {
        MinecraftServer s = by.server;
        ServerLevel level = Worldkeepers.level(s, NS);
        Vec3 o = heath(s), first = at(s, "way_0");
        if (o == null || first == null) return;
        Vec3 rim = o.add(first.subtract(o).multiply(1, 0, 1).normalize().scale(75));
        List<ServerPlayer> here = near(level, o, 100);
        for (ServerPlayer p : here) {
            Fx.flash(p, 0xFFF4F1EA, 30);
            WorldSystem.warp(p, level, BlockPos.containing(rim.x, ground(level, rim.x, rim.z), rim.z));
        }
        stop();
        title(here, "The ground opens", "Down there is a town");
        Fx.shake(level, rim, 90, 1.6f, 200);
        set(s, "camp", "home");
        set(s, "way", null);
        set(s, "line", "ring");
        set(s, "lid", "open");
        settle(s);
        tell(here, "The sheet slides over the rim and starts again from the top. Run down the street, follow the marker. It is the way of the names: Drum Hill, down the Bread Stair, past Far Paddock to Two Wells, along Cutter's Row, under the High Shelf, by the Low Wall to Lower Lamps.", ChatFormatting.GOLD);
    }

    /** The white runs down through Bide behind the players. It can set them back a corner, never stop them. */
    private static void chase(MinecraftServer s, ServerLevel level) {
        if (!fact(s, "lid").equals("open")) return;
        List<ServerPlayer> runners = level.players().stream().filter(p -> step(p, "no_road", "down")).toList();
        if (chase == null) {
            Vec3 top = at(s, "way_0");
            if (top == null || runners.stream().noneMatch(p -> p.position().distanceTo(top) < 14)) return;
            List<Vec3> pts = new ArrayList<>();
            Vec3 a = top;
            for (int i = 1; at(s, "way_" + i) != null; i++) {
                Vec3 b = at(s, "way_" + i);
                int n = (int) Math.max(1, a.distanceTo(b));
                for (int k = 0; k < n; k++) pts.add(a.lerp(b, k / (double) n));
                a = b;
            }
            pts.add(a);
            chase = new Path(pts);
            chaseAt = -34;
            chaseIdle = 0;
            title(runners, "Run", "Down the street, away from the white");
        }
        if (runners.isEmpty() || ++chaseIdle > 4000) {
            chase = null;
            unblank(level, true);
            return;
        }
        chaseAt = Math.min(chaseAt + .2, chase.len() - 14);
        if (chaseAt > 0 && clock % 2 == 0) {
            Vec3 at = chase.get(chaseAt);
            for (int i = 0; i < 10; i++) {
                BlockPos b = BlockPos.containing(at.x + level.random.nextGaussian() * 4, at.y - 1, at.z + level.random.nextGaussian() * 4);
                for (int up = 3; up >= -2; up--) if (level.isLoaded(b) && level.getBlockState(b.above(up)).isCollisionShapeFullBlock(level, b.above(up))) {
                    ClientboundBlockUpdatePacket fake = new ClientboundBlockUpdatePacket(b.above(up), block("blank_ground").defaultBlockState());
                    runners.forEach(p -> p.connection.send(fake));
                    BLANKED.add(Map.entry(clock + 700, b.above(up)));
                    break;
                }
            }
            level.sendParticles(ParticleTypes.CLOUD, at.x, at.y + 1.5, at.z, 12, 2, 1.5, 2, .02);
            if (clock % 30 == 0) Fx.sound(level, at, Sounds.get("voice.paper.idle"), 2, .6f);
        }
        for (ServerPlayer p : runners) {
            double q = chase.nearest(p.position());
            if (clock % 30 == 0) p.displayClientMessage(Component.literal(CALLS.get((int) Math.clamp(q / chase.len() * 8, 0, 7))), true);
            if (chaseAt < 4 || q > chaseAt - 2 || chase.get(q).distanceTo(p.position()) > 12) continue;
            Vec3 to = chase.get(chaseAt + 9);
            chaseAt -= 26;
            Fx.flash(p, 0xFFF4F1EA, 14);
            WorldSystem.warp(p, level, BlockPos.containing(to));
            title(List.of(p), "", "\"No such street.\" Keep running");
        }
    }

    /** When the door may speak to somebody again. */
    private static final Map<ServerPlayer, Long> DOOR = new WeakHashMap<>();

    /** What is odd about distance in Bide. */
    private static void bide(ServerPlayer p) {
        MinecraftServer s = p.server;
        Vec3 o = p.tickCount % 2 == 0 ? heath(s) : null;
        if (o == null || Math.abs(p.getX() - o.x) > 74 || Math.abs(p.getZ() - o.z) > 74 || p.getY() > o.y + 1) return;
        ServerLevel level = p.serverLevel();
        if (p.fallDistance > 5) p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 50, 0, false, false));
        if (level.getBlockState(p.blockPosition().below()).is(block("crack_deep"))) {
            Vec3 out = at(s, "crack_out");
            if (out != null) WorldSystem.warp(p, level, BlockPos.containing(out));
            Fx.popup(level, p.getEyePosition().add(p.getLookAngle().scale(2)), "FOUR STEPS. AN HOUR.", 0xC9B8FF, 1.2f);
        }
        // The door four steps away: one never arrives while looking at it.
        Vec3 in = at(s, "four_in"), door = at(s, "four_out");
        if (in == null || door == null) return;
        Vec3 u = door.subtract(in).normalize(), d = p.position().subtract(in);
        double along = d.dot(u), side = d.subtract(u.scale(along)).horizontalDistance();
        if (along < 13 || along > 17 || side > 2.5 || Math.abs(d.y) > 3 || p.getLookAngle().dot(u) < 0) return;
        p.connection.teleport(p.getX() - u.x * 4, p.getY(), p.getZ() - u.z * 4, p.getYRot(), p.getXRot(), RelativeMovement.ALL);
        if (DOOR.getOrDefault(p, 0L) > level.getGameTime()) return;
        DOOR.put(p, level.getGameTime() + 400);
        tell(List.of(p), "The door is four steps away. It has been for a while. It looks at you as long as you look at it.", ChatFormatting.GRAY);
    }

    // --- roads ---

    /** Old roads between the camps, drawn once into fresh land. */
    private static void paintRoads(ServerLevel level, long chunk) {
        if (roadMap == null) {
            if (center(level.getServer(), SITES.get(4)) == null) return;
            Map<Long, List<BlockPos>> map = new HashMap<>();
            Set<Long> seen = new HashSet<>();
            for (int c = 0; c < 5; c++) for (boolean high : new boolean[]{false, true}) {
                Path path = road(level.getServer(), c, ROADS.get(CAMPS.get(c) + (high ? ".high" : ".low")), high);
                if (path == null) return;
                for (Vec3 at : path.at) for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) {
                    BlockPos b = BlockPos.containing(at.x + x, 0, at.z + z);
                    if (x * x + z * z < 11 && seen.add(b.asLong())) map.computeIfAbsent(net.minecraft.world.level.ChunkPos.asLong(b), k -> new ArrayList<>()).add(b);
                }
            }
            roadMap = map;
        }
        BlockState[] road = {block("road_earth").defaultBlockState(), block("road_earth").defaultBlockState(), block("road_earth").defaultBlockState(), Blocks.GRAVEL.defaultBlockState(), Blocks.COARSE_DIRT.defaultBlockState()};
        for (BlockPos c : roadMap.getOrDefault(chunk, List.of())) {
            if (!level.isLoaded(c)) return;
            BlockPos b = c.atY(level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, c.getX(), c.getZ()) - 1);
            BlockState top = level.getBlockState(b);
            if (!top.getFluidState().isEmpty() || !top.isCollisionShapeFullBlock(level, b) || WorldSystem.siteAt(level, b, 1) != null) continue;
            level.setBlock(b, road[level.random.nextInt(road.length)], 18);
            for (int up = 2; up >= 1; up--) if (!level.getBlockState(b.above(up)).isAir() && level.getBlockState(b.above(up)).getCollisionShape(level, b.above(up)).isEmpty()) level.setBlock(b.above(up), Blocks.AIR.defaultBlockState(), 18);
        }
    }

    // --- things one uses ---

    private static void uses() {
        Hooks.use(P + "drum", (p, level, pos, stack) -> {
            if (march != null && !march.ring) pace(p, fact(p.server, "pace").equals("slow") ? "steady" : fact(p.server, "pace").equals("hard") ? "slow" : "hard");
            else if (LastMigrationExtra.drum(p, level, pos)) return true;
            else if (atCamp(level, pos)) depart(p, step(p, "no_road", "go") && camp(p.server).equals("turn"));
            else {
                Fx.popup(level, Vec3.atCenterOf(pos).add(0, 1, 0), "BOOM", 0xF2C14E, 1.3f);
                Fx.sound(level, Vec3.atCenterOf(pos), Sounds.get("sfx.thud"), 2, .8f);
            }
            return true;
        });
        Hooks.use(P + "toll_book", (p, level, pos, stack) -> {
            if (fact(p.server, "book").equals("taken")) tell(List.of(p), "Four hundred and twelve travellers. Four hundred and twelve names.", ChatFormatting.GOLD);
            else if (StorySystem.count(p, P + "cutting") < 3) tell(List.of(p), "Three hundred names, and holes with very clean edges. You need three Cuttings. They lie in the cellar of this house.", ChatFormatting.GRAY);
            else {
                StorySystem.take(p, P + "cutting", 3);
                set(p.server, "book", "taken");
                Fx.popup(level, Vec3.atCenterOf(pos).add(0, 1.2, 0), "412", 0xF2C14E, 1.8f);
                tell(List.of(p), "The pieces fit. In the margin, very small: \"They were fading. I could not think of anything else. A. Latch, clerk.\"", ChatFormatting.GOLD);
            }
            if (fact(p.server, "book").equals("taken")) near(level, Vec3.atCenterOf(pos), 40).forEach(q -> Hooks.signal(q, P + "names_fitted"));
            return true;
        });
        Hooks.use(P + "maps", (p, level, pos, stack) -> {
            tell(List.of(p), "Ninety maps by ninety hands. Every one of them is careful, and every one of them has the same hole in the middle. Beside them lies a broken edge of board: UNTIL IT IS MENDED.", ChatFormatting.GOLD);
            near(level, Vec3.atCenterOf(pos), 40).forEach(q -> Hooks.signal(q, P + "read_maps"));
            return true;
        });
        Hooks.use(P + "name_stone", (p, level, pos, stack) -> {
            Vec3 at = Vec3.atCenterOf(pos).add(0, 1.4, 0);
            Fx.popup(level, at, "BIDE", 0xF2C14E, 3);
            boolean first = level.players().stream().anyMatch(q -> step(q, "no_road", "down"));
            near(level, at, 70).forEach(q -> Hooks.signal(q, P + "told_name"));
            if (first) {
                tell(near(level, at, 70), "You say the name. \"Bide\", it answers, in four hundred voices. Then, quietly: \"Correct.\" It folds itself up like a sheet.", ChatFormatting.WHITE);
                Fx.sound(level, at, Sounds.get("sfx.bell"), 2, .6f);
                Fx.ring(level, ParticleTypes.CLOUD, at, 6, 60);
                chase = null;
                unblank(level, true);
            }
            return true;
        });
        Hooks.use(P + "whistle", (p, level, pos, stack) -> {
            if (p.getCooldowns().isOnCooldown(stack.getItem())) return true;
            p.getCooldowns().addCooldown(stack.getItem(), 200);
            whistle(p);
            return true;
        });
        Hooks.use(P + "bridge", (p, level, pos, stack) -> {
            if (p.getCooldowns().isOnCooldown(stack.getItem())) return true;
            p.getCooldowns().addCooldown(stack.getItem(), 260);
            Direction d = p.getDirection();
            BlockState plank = Blocks.SPRUCE_PLANKS.defaultBlockState();
            List<BlockPos> laid = new ArrayList<>();
            for (int i = 1; i <= 12; i++) for (int w = 0; w < 2; w++) {
                BlockPos b = p.blockPosition().below().relative(d, i).relative(d.getClockWise(), w);
                Sched.in(i * 2, () -> {
                    if (!level.isLoaded(b) || !level.getBlockState(b).isAir()) return;
                    level.setBlock(b, plank, 3);
                    Fx.sound(level, Vec3.atCenterOf(b), plank.getSoundType().getPlaceSound(), .8f, 1);
                    laid.add(b);
                });
            }
            rollUp(level, laid, 12, 60);
            return true;
        });
    }

    // --- attacks of its own ---

    private static void attacks() {
        Hooks.attack(P + "detour", (mob, target, json, tick) -> {
            if (!(target instanceof ServerPlayer p) || mob.distanceTo(p) > 2.8 || !Hooks.mayHurt(mob, p)) return true;
            Vec3 back = p.position().subtract(p.getLookAngle().multiply(1, 0, 1).normalize().scale(10));
            ServerLevel level = p.serverLevel();
            WorldSystem.warp(p, level, BlockPos.containing(back.x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(back.x), Mth.floor(back.z)), back.z));
            p.connection.teleport(p.getX(), p.getY(), p.getZ(), p.getYRot() + 180, 0);
            Hooks.gauge(p, -30);
            p.displayClientMessage(Component.literal("A Detour, the chalk arrow on the ground, has turned you round. Walk round it, or hit it from behind."), true);
            return true;
        });
        Hooks.attack(P + "blank_slot", (mob, target, json, tick) -> {
            for (ServerPlayer p : near((ServerLevel) mob.level(), mob.position(), 26)) {
                ItemStack blank = new ItemStack(Items.PAPER);
                blank.set(DataComponents.CUSTOM_NAME, Component.literal("(blank)"));
                p.connection.send(new ClientboundContainerSetSlotPacket(0, p.inventoryMenu.incrementStateId(), 36 + p.getRandom().nextInt(9), blank));
                p.displayClientMessage(Component.literal("One of your things has lost its picture. It is still there."), true);
                Sched.in(200, p.inventoryMenu::sendAllDataToRemote);
            }
            return true;
        });
        Hooks.attack(P + "names", (mob, target, json, tick) -> {
            ServerLevel level = (ServerLevel) mob.level();
            int who = (int) (mob.level().getGameTime() - tick) / 7 % 8;
            double a = who * Math.PI / 4;
            Vec3 at = mob.position().add(Math.cos(a) * 15, 5, Math.sin(a) * 15);
            if (tick == 0) {
                Fx.popup(level, at, CALLS.get(who) + "!", 0xF2C14E, 2.4f);
                Fx.sound(level, at, Sounds.get("sfx.thud"), 2.5f, .7f);
            }
            float yaw = (float) Math.toDegrees(Math.atan2(-Math.cos(a), Math.sin(a)));
            mob.setYRot(yaw);
            mob.setYBodyRot(yaw);
            mob.setYHeadRot(yaw);
            if (tick % 6 == 0) level.sendParticles(ParticleTypes.WHITE_ASH, mob.getX(), mob.getY() + 3, mob.getZ(), 40, 3, 2, 3, .1);
            return tick >= 70;
        });
        Hooks.attack(P + "lap", LastMigration::lap);
        Hooks.attack(P + "lead", LastMigration::lead);
    }

    /** Number Six runs a piece of the shore road. Run beside her, not in front of her. */
    private static boolean lap(WkMob mob, LivingEntity target, JsonObject json, int tick) {
        ServerLevel level = (ServerLevel) mob.level();
        MinecraftServer s = level.getServer();
        int best = -1;
        double d = 1e9;
        for (int i = 0; i < 20; i++) {
            Vec3 q = at(s, "lap_" + i);
            if (q == null) return true;
            double e = q.subtract(mob.position()).horizontalDistance();
            if (e < d) {
                d = e;
                best = i;
            }
        }
        if (d > 45) return true;
        Vec3 a = at(s, "lap_" + best), b = at(s, "lap_" + (best + 1) % 20), to = d < 7 || mob.position().subtract(a).dot(b.subtract(a)) > 0 ? b : a, dir = to.subtract(mob.position()).multiply(1, 0, 1).normalize();
        Vec3 p = mob.position().add(dir.scale(.4));
        if (!ticking(level, p)) return true;
        mob.setPos(p.x, ground(level, p.x, p.z), p.z);
        float yaw = Mth.rotLerp(.2f, mob.getYRot(), (float) Math.toDegrees(Math.atan2(-dir.x, dir.z)));
        mob.setYRot(yaw);
        mob.setYBodyRot(yaw);
        mob.setYHeadRot(yaw);
        if (tick % 9 == 0) {
            Fx.sound(level, p, Sounds.get("sfx.slam"), 1.6f, .7f);
            Fx.shake(level, p, 20, .5f, 5);
        }
        if (tick % 5 == 0) for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, mob.getBoundingBox().move(dir.scale(3)).inflate(.4))) {
            Vec3 off = e.position().subtract(mob.position()).multiply(1, 0, 1).normalize();
            if (e == mob || off.dot(dir) < .55 || !Hooks.mayHurt(mob, e) || e.invulnerableTime > 0) continue;
            if (mob.strike(e, .8)) Fx.launch(e, new Vec3(-dir.z, .55, dir.x).scale(off.dot(new Vec3(-dir.z, 0, dir.x)) >= 0 ? 1.1 : -1.1).multiply(1, 0, 1).add(0, .55, 0));
        }
        return tick >= 150;
    }

    /** Her health does not matter any more. Somebody has to walk in front of her until she follows. */
    private static boolean lead(WkMob mob, LivingEntity target, JsonObject json, int tick) {
        ServerLevel level = (ServerLevel) mob.level();
        if (!(level.getNearestPlayer(mob, 24) instanceof ServerPlayer p)) return tick > 60;
        double away = p.position().subtract(mob.position()).horizontalDistance();
        float[] v = STRIDE.get(p.getUUID());
        boolean walking = v != null && v[1] == 0, fast = p.isSprinting();
        int n = LEAD.getOrDefault(mob.getUUID(), 0);
        if (walking && !fast && away < 14) n++;
        else if (fast && n > 0 && tick % 2 == 0) n--;
        LEAD.put(mob.getUUID(), n);
        Vec3 dir = p.position().subtract(mob.position()).multiply(1, 0, 1).normalize();
        float yaw = Mth.rotLerp(.1f, mob.getYRot(), (float) Math.toDegrees(Math.atan2(-dir.x, dir.z)));
        mob.setYRot(yaw);
        mob.setYBodyRot(yaw);
        mob.setYHeadRot(yaw);
        if (away > 6) {
            Vec3 q = mob.position().add(dir.scale(.2));
            mob.setPos(q.x, ground(level, q.x, q.z), q.z);
        }
        if (tick % 40 == 0) p.displayClientMessage(Component.literal(fast ? "Too fast. She loses you." : walking ? "She falls into step. " + Math.min(100, n * 100 / 240) + "%" : "Walk in front of her. Do not run, do not stop."), true);
        if (n < 240) return tick >= 400;
        LEAD.remove(mob.getUUID());
        Fx.sound(level, p.position(), Sounds.get("sfx.whistle"), 2, .9f);
        mob.finish(p);
        return true;
    }
}
