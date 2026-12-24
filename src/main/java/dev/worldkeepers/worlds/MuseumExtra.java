package dev.worldkeepers.worlds;

import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.MobDef;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.story.StorySystem;
import dev.worldkeepers.ui.Feats;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.*;

/** The big hall: the orrery, everybody you have beaten, the letterbox to yesterday, the evening run, the night, and the rules of time inside the exhibits. */
public final class MuseumExtra {
    private static final String NS = "museum:", TAG = "museum_prop";
    private static final int GOLD = 0xF2C14E, EVERY = 40;
    /** The twelve rooms of the ring below, clockwise from the north. What finds no plinth goes into the last. */
    public static final List<String> ROOMS = List.of("firstmark", "museum", "workshop", "buried_sun", "last_migration", "sleeping_kingdom", "bone_orchard", "borrowed_moon", "seventh_expedition", "false_heaven", "empty_throne", "more");
    private static final int PLINTHS = 9;

    /** One world on the orrery: its block, how far out, how large, how fast. */
    private record Planet(String ns, String block, float far, float size, float speed) {}

    private static final List<Planet> PLANETS = List.of(
            new Planet("", "minecraft:sea_lantern", 0, 3.2f, .4f), new Planet("firstmark", "minecraft:grass_block", 3.6f, 1, 1.9f), new Planet("workshop", "minecraft:crafting_table", 4.8f, .9f, -1.6f),
            new Planet("buried_sun", "minecraft:magma_block", 5.8f, 1.5f, 1.4f), new Planet("last_migration", "minecraft:moss_block", 7, 1.2f, -1.2f), new Planet("sleeping_kingdom", "minecraft:amethyst_block", 8, 1.4f, 1.05f),
            new Planet("bone_orchard", "minecraft:bone_block", 9, 1.3f, -.9f), new Planet("borrowed_moon", "minecraft:end_stone", 10, 1.9f, .8f), new Planet("seventh_expedition", "minecraft:blue_ice", 11, 1.3f, -.7f),
            new Planet("false_heaven", "minecraft:quartz_block", 12, 1.6f, .6f), new Planet("empty_throne", "minecraft:gold_block", 13, 1.5f, -.5f));

    /** Every display of the museum by name, with the time until which somebody wants it. */
    private static final Map<String, Display> PROPS = new HashMap<>();
    private static final Map<String, Long> WANTED = new HashMap<>();
    private static final Map<UUID, Double> WALKED = new HashMap<>();
    private static final Map<UUID, Long> ENTERED = new HashMap<>(), CURTAIN = new HashMap<>();
    private static final Map<UUID, Vec3> SEEN = new HashMap<>();
    private static final Map<UUID, Ride> RIDES = new HashMap<>();
    private static final Map<Integer, WkMob> STATUES = new HashMap<>();
    private static final Map<UUID, Long> RACES = new HashMap<>(), ASKED = new HashMap<>();
    private static final Set<UUID> FORETOLD = new HashSet<>();
    private static List<String> places = List.of();
    private static double turned;
    private static long hurry;

    private MuseumExtra() {}

    static void init() {
        net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.ALLOW_DAMAGE.register((e, source, amount) -> {
            if (!(e instanceof ServerPlayer p) || !source.is(net.minecraft.world.damagesource.DamageTypes.FALL)
                    || p.level().dimension() != Worldkeepers.dimension("museum")) return true;
            BlockPos mid = Museum.point(p.server, "orrery");
            if (mid == null || p.fallDistance <= 9 || p.getAbilities().flying || p.getY() <= mid.getY() - 48
                    || Math.hypot(p.getX() - mid.getX() - .5, p.getZ() - mid.getZ() - .5) >= 48 || p.hasEffect(MobEffects.SLOW_FALLING)) return true;
            catchVisitor(p, p.serverLevel());
            return false;
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            ServerLevel level = Worldkeepers.level(server, "museum");
            if (level == null) return;
            long now = level.getGameTime();
            if (now % EVERY == 0) furnish(level);
            if (now % 5 == 0) {
                if (!level.players().isEmpty()) stage(level, now);
                PROPS.entrySet().removeIf(e -> {
                    if (WANTED.getOrDefault(e.getKey(), 0L) > now && !e.getValue().isRemoved()) return false;
                    e.getValue().discard();
                    return true;
                });
            }
            RIDES.values().removeIf(ride -> !ride.tick(level));
            if (now % 20 == 0) thaw(level);
        });
        // The seat is thrown away when it loads again, so its rider must not be left up there.
        net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.DISCONNECT.register((h, server) -> {
            Ride ride = RIDES.get(h.player.getUUID());
            Keeper.of(h.player).sub("museum_ride").putBoolean("on", false);
            if (ride == null) return;
            h.player.stopRiding();
            h.player.teleportTo(ride.from.x, ride.from.y, ride.from.z);
        });
        net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.JOIN.register((h, sender, server) -> {
            CompoundTag ride = Keeper.of(h.player).sub("museum_ride");
            if (!ride.getBoolean("on")) return;
            ride.putBoolean("on", false);
            if (h.player.level().dimension() != Worldkeepers.dimension("museum")) return;
            h.player.stopRiding();
            h.player.teleportTo(ride.getDouble("x"), ride.getDouble("y"), ride.getDouble("z"));
            h.player.resetFallDistance();
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            for (Map<?, ?> m : List.of(PROPS, WANTED, STATUES, RACES, ASKED, WALKED, ENTERED, SEEN, CURTAIN, WASHES, SHOWN, RIDES)) m.clear();
            FORETOLD.clear();
            places = List.of();
        });
        // Props belong to a running hall, one that was saved with its chunk belongs to nobody.
        ServerEntityEvents.ENTITY_LOAD.register((e, level) -> {
            if (e.getTags().contains(TAG) && !PROPS.containsValue(e) && !STATUES.containsValue(e) && RIDES.values().stream().noneMatch(x -> x.seat == e)) e.discard();
        });
        Hooks.use(NS + "trophy", (p, level, pos, stack) -> plinth(p, level, pos));
        Hooks.use(NS + "post", (p, level, pos, stack) -> {
            String q = Facts.questState.apply(p, NS + "nobody_made");
            boolean key = StorySystem.count(p, NS + "nobodys_key") > 0;
            if (q.equals("step:parcel")) {
                Fx.popup(level, pos.getCenter().add(0, 1, 0), "FOR YOU", GOLD);
                Hooks.signal(p, NS + "parcel");
            } else if (q.equals("step:post") && key) {
                Fx.popup(level, pos.getCenter().add(0, 1, 0), "POSTED. YESTERDAY.", GOLD);
                Hooks.signal(p, NS + "posted");
                Feats.earn(p, NS + "nobodys_key");
            } else return Museum.deny(p, q.equals("step:post") ? "It waits for Nobody's Key. You do not have it with you." : "Empty. It was emptied yesterday.");
            Museum.sound(level, pos.getCenter(), "sfx.page", .8f);
            return true;
        });
        Hooks.use(NS + "stop", (p, level, pos, stack) -> {
            Museum.sound(level, pos.getCenter(), "sfx.bell_small", .7f);
            if (!night(level)) return Museum.deny(p, "He is only bones until closing. Come back when the lamps are low.");
            if (RIDES.containsKey(p.getUUID()) || p.isPassenger()) return true;
            Fx.popup(level, pos.getCenter().add(0, 1.4, 0), "REQUEST STOP", 0x8FC8FF);
            Ride ride = Ride.start(p, level);
            if (ride != null) RIDES.put(p.getUUID(), ride);
            return true;
        });
        Hooks.onSignal((p, id, count) -> {
            if (id.equals(NS + "stay")) Facts.set(p.server, NS + "night_from", String.valueOf(p.serverLevel().getGameTime()));
        });
        Hooks.use(NS + "strongbox", (p, level, pos, stack) -> {
            if (!Facts.questState.apply(p, NS + "nobody_made").equals("step:open")) return Museum.deny(p, "Locked. Ask Mr Ollerton at Lost Property about it.");
            Museum.sound(level, pos.getCenter(), "sfx.gate_open", 1.4f);
            Fx.popup(level, pos.getCenter().add(0, 1, 0), "CLICK", GOLD);
            Hooks.signal(p, NS + "strongbox");
            return true;
        });
        Hooks.use(NS + "board", (p, level, pos, stack) -> {
            String round = Facts.get(p.server, "night_shift:best_round"), who = Facts.get(p.server, "night_shift:best_name");
            Museum.tell(p, round.equals(Facts.UNKNOWN) ? "Night shift. Longest so far: nobody has come back to say." : "Night shift. Longest so far: " + who + ", round " + round + ".");
            return true;
        });
        Hooks.use(NS + "race", (p, level, pos, stack) -> {
            RACES.put(p.getUUID(), level.getGameTime());
            Fx.popup(level, pos.getCenter().add(0, 1.4, 0), "GO", GOLD, 1.6f);
            Museum.sound(level, pos.getCenter(), "sfx.bell", 1.3f);
            Museum.tell(p, "To the lantern, on top of the sky.");
            return true;
        });
        Hooks.use(NS + "bench", (p, level, pos, stack) -> {
            if (!Facts.questState.apply(p, NS + "somebody_you").equals("step:sit") || !Facts.get(p.server, NS + "bench").equals("empty")) return Museum.deny(p, "The bench is taken. It is empty after you have beaten the Attendant.");
            if (!Museum.send(level, p, null)) return true;
            Museum.sound(level, pos.getCenter(), "sfx.clock_strike", 1);
            UUID id = p.getUUID();
            MinecraftServer server = p.server;
            later(server, id, 60, q -> Museum.tell(q, "They do walk loudly."));
            later(server, id, 130, q -> Museum.tell(q, "\"Do I know you?\" they are going to say. Go on. You like this bit."));
            later(server, id, 200, q -> {
                Hooks.signal(q, NS + "sat");
                Feats.earn(q, NS + "sat_with_yourself");
                Facts.set(server, NS + "bench", "taken");
            });
            return true;
        });
    }

    private record Wash(int argb, long until) {}

    private static final Map<UUID, Wash> WASHES = new HashMap<>();
    private static final Map<UUID, Integer> SHOWN = new HashMap<>();

    /** Colours the view of a player in the museum for a while. */
    static void wash(ServerPlayer p, int argb, int ticks) {
        WASHES.put(p.getUUID(), new Wash(argb, p.level().getGameTime() + ticks));
    }

    static void left(ServerPlayer p) {
        for (Map<UUID, ?> m : List.of(WASHES, SHOWN, CURTAIN, SEEN)) m.remove(p.getUUID());
        Keeper.of(p).tag().remove("museum_dark");
        Fx.tint(p, 0);
    }

    /** The only place that tints: every reason ends by itself. */
    private static void colour(ServerPlayer p, ServerLevel level, long now, BlockPos mid) {
        Wash w = WASHES.get(p.getUUID());
        int want = curtain(p, level, now, mid) ? 0xFF000000 : w != null && w.until > now ? w.argb : Keeper.of(p).tag().getBoolean("museum_dark") ? 0x58101A48 : 0;
        Integer was = SHOWN.put(p.getUUID(), want);
        if (was == null || was != want) Fx.tint(p, want);
    }

    /** Dark until the whole hall stands, then the lamps. A cathedral that comes in slices is no arrival. */
    private static boolean curtain(ServerPlayer p, ServerLevel level, long now, BlockPos mid) {
        Long since = CURTAIN.get(p.getUUID());
        if (since == null) return false;
        boolean here = p.blockPosition().distSqr(mid) < 90 * 90, ready = true;
        for (int i = -4; i <= 4; i++) for (int k = -4; k <= 4; k++) ready &= level.getChunkSource().getChunkNow((mid.getX() >> 4) + i, (mid.getZ() >> 4) + k) != null;
        if (here && !ready && now - since < 240) {
            if ((now - since) % 40 == 39) Museum.sound(level, p.position(), "sfx.clock_tick", .7f);
            return true;
        }
        CURTAIN.remove(p.getUUID());
        if (here && now - since > 1) Museum.sound(level, p.position(), "sfx.clock_strike", .7f);
        return false;
    }

    private interface Then {
        void with(ServerPlayer p);
    }

    private static void later(MinecraftServer server, UUID id, int ticks, Then then) {
        Sched.in(ticks, () -> {
            ServerPlayer q = server.getPlayerList().getPlayer(id);
            if (q != null && q.isAlive() && q.level().dimension() == Worldkeepers.dimension("museum")) then.with(q);
        });
    }

    private static void catchVisitor(ServerPlayer p, ServerLevel level) {
        p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 200, 0, false, false));
        p.resetFallDistance();
        Fx.popup(level, p.position().add(0, 2.4, 0), "CAUGHT", GOLD);
        Museum.sound(level, p.position(), "sfx.whoosh", 1);
        Feats.earn(p, NS + "saved_by_staff");
    }

    /** Every tick of a player in the museum. */
    static void tick(ServerPlayer p) {
        BlockPos mid = Museum.point(p.server, "orrery");
        if (mid == null) return;
        ServerLevel level = p.serverLevel();
        long now = level.getGameTime();
        Vec3 last = SEEN.put(p.getUUID(), p.position());
        boolean came = last == null || last.distanceToSqr(p.position()) > 24 * 24;
        if (came && Museum.near(p, "doormat", 7)) p.connection.teleport(p.getX(), p.getY(), p.getZ(), (float) Math.toDegrees(Math.atan2(p.getX() - mid.getX() - .5, mid.getZ() + .5 - p.getZ())), -20);
        if (came) CURTAIN.put(p.getUUID(), now);
        colour(p, level, now, mid);
        exhibits(p, level, now);
        double off = Math.hypot(p.getX() - mid.getX() - .5, p.getZ() - mid.getZ() - .5);
        if (p.fallDistance > 9 && off < 48 && !p.getAbilities().flying && p.getY() > mid.getY() - 48 && !p.hasEffect(MobEffects.SLOW_FALLING)) {
            catchVisitor(p, level);
        } else if (p.onGround() && off < 48 && p.tickCount % 5 == 0) p.removeEffect(MobEffects.SLOW_FALLING);
        race(p, level);
        if (p.tickCount % 20 != 0) return;
        if (!Facts.get(p.server, NS + "visited").equals("yes")) Facts.set(p.server, NS + "visited", "yes");
        if (Museum.near(p, "lantern", 14) && p.getY() > mid.getY() + 58) Feats.earn(p, NS + "roof_of_the_sky");
        for (String end : List.of("inherit", "release", "destroy", "complete")) if (Museum.near(p, "box_" + end, 5) && !Keeper.of(p).tag().getBoolean("museum_box_" + end)) {
            Keeper.of(p).tag().putBoolean("museum_box_" + end, true);
            Feats.count(p, NS + "other_ways", 1);
            Museum.sound(level, p.position(), "sfx.hum_bell_3", .8f);
        }
        String q = Facts.questState.apply(p, NS + "somebody_you");
        if (q.equals("step:watch") && Museum.near(p, "older", 24) && FORETOLD.add(p.getUUID())) foretold(p);
        if (q.equals("step:sit") && Facts.get(p.server, NS + "attendant").equals("done") && !Facts.get(p.server, NS + "bench").equals("empty") && !Museum.near(p, "older", 20)) Facts.set(p.server, NS + "bench", "empty");
    }

    private static void foretold(ServerPlayer p) {
        MinecraftServer server = p.server;
        UUID id = p.getUUID();
        later(server, id, 60, q -> {
            Fx.popup(q.serverLevel(), q.position().add(0, 3, 0), "BANG", GOLD, 1.8f);
            Fx.shake(q.serverLevel(), q.position(), 12, .8f, 10);
            Museum.sound(q.serverLevel(), q.position(), "sfx.crash", .8f);
        });
        later(server, id, 110, q -> Fx.sound(q.level(), q.position(), SoundEvents.CAT_AMBIENT, 1.2f, 1));
        later(server, id, 160, q -> {
            Vec3 behind = q.position().subtract(q.getLookAngle().multiply(2, 0, 2));
            q.serverLevel().sendParticles(ParticleTypes.POOF, behind.x, behind.y + 1, behind.z, 20, .4, .5, .4, .03);
            Fx.popup(q.serverLevel(), behind.add(0, 1.5, 0), "CRASH", 0xB0303F, 1.3f);
            Museum.sound(q.serverLevel(), behind, "sfx.shatter", .8f);
        });
        later(server, id, 210, q -> Museum.tell(q, "You turned round. They knew you would."));
        Sched.in(230, () -> {
            FORETOLD.remove(id);
            ServerPlayer q = server.getPlayerList().getPlayer(id);
            if (q != null) Hooks.signal(q, NS + "foretold_all");
        });
    }

    // ------------------------------------------------------------ the evening run

    /** Seconds for the pin, for something better, and for what the winder does not believe. */
    static final int[] STEPS = {180, 140, 115};

    private static void race(ServerPlayer p, ServerLevel level) {
        Long start = RACES.get(p.getUUID());
        if (start == null) return;
        double t = (level.getGameTime() - start) / 20.0;
        if (t > 400 || t < 0) RACES.remove(p.getUUID());
        else if (Museum.near(p, "lantern", 13) && p.onGround()) {
            RACES.remove(p.getUUID());
            boolean best = Feats.record(p, NS + "closing_time", t);
            Fx.popup(level, p.position().add(0, 2.6, 0), best ? "NEVER FASTER" : "THERE", GOLD, 1.6f);
            Museum.sound(level, p.position(), "sfx.clock_strike", 1.2f);
            Museum.tell(p, String.format(Locale.ROOT, "%.1f seconds. %s", t, t < STEPS[2] ? "Mr Twelvetrees has sat down." : t < STEPS[1] ? "Somewhere below, a hat comes off." : t < STEPS[0] ? "Last one out." : "The clock was round before you were."));
            List<List<String>> pay = List.of(List.of("give:visitors_pin", "xp:120"), List.of("give:cloakroom_stub", "xp:200"), List.of("give:stopped_minute*6", "xp:300"));
            CompoundTag flags = Keeper.of(p).sub("museum_race");
            for (int i = 0; i < 3; i++) if (t < STEPS[i] && !flags.getBoolean("step" + i)) {
                flags.putBoolean("step" + i, true);
                Hooks.run(p, pay.get(i).stream().map(a -> a.replace("give:", "give:" + NS)).toList());
            }
            if (t < STEPS[0]) Feats.earn(p, NS + "last_one_out");
            if (t < STEPS[2]) Feats.earn(p, NS + "before_it_struck");
        } else if (level.getGameTime() % 10 == 0) Museum.tell(p, String.format(Locale.ROOT, "%d:%02d", (int) t / 60, (int) t % 60));
    }

    // ------------------------------------------------------------ both bells

    /** The hall wakes up floor by floor. */
    static void opened(ServerLevel level) {
        BlockPos at = Museum.point(level.getServer(), "orrery");
        if (at == null) return;
        Vec3 mid = Vec3.atBottomCenterOf(at);
        hurry = level.getGameTime() + 400;
        int[] floors = {-39, -26, -14, -2, 12, 26, 40};
        Sched.repeat(floors.length, 16, i -> {
            Vec3 c = mid.add(0, floors[i], 0);
            Fx.ring(level, ParticleTypes.END_ROD, c, i < 5 ? 38 : 38 - (i - 4) * 9, 160);
            Fx.ring(level, Museum.dust(GOLD, 2), c.add(0, .6, 0), i < 5 ? 39 : 39 - (i - 4) * 9, 120);
            for (ServerPlayer p : level.players()) if (p.position().distanceToSqr(mid) < 100 * 100) Museum.sound(level, p.position(), "sfx.hum_bell_" + (1 + i % 7), .8f + i * .06f);
        });
        Sched.in(floors.length * 16 + 10, () -> {
            Fx.shake(level, mid, 90, 1.2f, 30);
            for (ServerPlayer p : level.players()) if (p.position().distanceToSqr(mid) < 100 * 100) {
                Museum.sound(level, p.position(), "sfx.clock_strike", .6f);
                Fx.title(p, Component.literal("The Museum of Tomorrow"), Component.literal("It has been waiting for somebody to be early"), 10, 70, 20);
            }
        });
    }

    // ------------------------------------------------------------ things that stand and turn

    private static void furnish(ServerLevel level) {
        BlockPos at = Museum.point(level.getServer(), "orrery");
        List<ServerPlayer> near = at == null ? List.of() : level.players().stream().filter(p -> p.position().distanceToSqr(at.getCenter()) < 130 * 130).toList();
        if (near.isEmpty() || !level.isLoaded(at)) {
            STATUES.values().forEach(WkMob::discard);
            STATUES.clear();
            return;
        }
        turned += level.getGameTime() < hurry ? .9 : .16;
        for (int i = 0; i < PLANETS.size(); i++) planet(level, i, at);
        if (near.stream().anyMatch(p -> p.getY() < at.getY() - 52)) statues(level, near);
        else {
            STATUES.values().forEach(WkMob::discard);
            STATUES.clear();
        }
    }

    private static void planet(ServerLevel level, int i, BlockPos at) {
        Planet w = PLANETS.get(i);
        boolean lit = w.ns.isEmpty() || !Facts.get(level.getServer(), w.ns + ":resolution").equals(Facts.UNKNOWN);
        double a = turned * w.speed * 1.4 + i * 2.1, spin = turned * (1 + i % 3 * .4);
        prop(level, "planet" + i, at.getCenter(), w.block, new Vec3(Math.cos(a) * w.far, Math.sin(a) * w.far * .34, Math.sin(a) * w.far), new Quaternionf().rotateY((float) spin), new Vector3f(w.size), EVERY, lit ? 15 : 3, lit && !w.ns.isEmpty());
    }

    /**
     * A block as a display. The entity stays at its place, only its transformation changes, and the client fills in the time between.
     * mid: middle of the box, seen from there.
     */
    static void prop(ServerLevel level, String key, Vec3 at, String block, Vec3 mid, Quaternionf turn, Vector3f size, int ticks, int light, boolean glow) {
        prop(level, key, at, block, mid, turn, size, ticks, light, glow ? GOLD : 0);
    }

    /** outline: colour of the light around it, 0 for none. */
    private static void prop(ServerLevel level, String key, Vec3 at, String block, Vec3 mid, Quaternionf turn, Vector3f size, int ticks, int light, int outline) {
        Display d = PROPS.get(key);
        boolean fresh = d == null || d.isRemoved();
        if (fresh) {
            if (!level.isLoaded(BlockPos.containing(at)) || (d = EntityType.BLOCK_DISPLAY.create(level)) == null) return;
            d.addTag(TAG);
            PROPS.put(key, d);
        }
        WANTED.put(key, level.getGameTime() + ticks + 20);
        Vector3f corner = new Vector3f(size).mul(-.5f).rotate(turn).add((float) mid.x, (float) mid.y, (float) mid.z);
        CompoundTag t = d.saveWithoutId(new CompoundTag()), look = new CompoundTag(), bright = new CompoundTag();
        t.put("Pos", doubles(at.x, at.y, at.z));
        t.put("block_state", NbtUtils.writeBlockState(BuiltInRegistries.BLOCK.get(ResourceLocation.parse(block)).defaultBlockState()));
        look.put("translation", floats(corner.x, corner.y, corner.z));
        look.put("left_rotation", floats(turn.x, turn.y, turn.z, turn.w));
        look.put("scale", floats(size.x, size.y, size.z));
        look.put("right_rotation", floats(0, 0, 0, 1));
        t.put("transformation", look);
        t.putInt("interpolation_duration", fresh ? 0 : ticks);
        t.putInt("start_interpolation", 0);
        t.putFloat("view_range", 4);
        bright.putInt("block", light);
        bright.putInt("sky", light);
        t.put("brightness", bright);
        t.putBoolean("Glowing", outline != 0);
        t.putInt("glow_color_override", outline);
        d.load(t);
        if (fresh) level.addFreshEntity(d);
    }

    private static ListTag floats(float... all) {
        ListTag t = new ListTag();
        for (float f : all) t.add(FloatTag.valueOf(f));
        return t;
    }

    private static ListTag doubles(double... all) {
        ListTag t = new ListTag();
        for (double f : all) t.add(DoubleTag.valueOf(f));
        return t;
    }

    // ------------------------------------------------------------ everybody you have beaten

    /** Which boss stands where: room * 9 + plinth. Rooms that are full send the rest on to the last. */
    public static List<String> places() {
        if (!places.isEmpty()) return places;
        String[] all = new String[ROOMS.size() * PLINTHS];
        List<String> rest = new ArrayList<>();
        for (Map.Entry<String, JsonObject> e : new TreeMap<>(Content.all("mobs")).entrySet()) {
            String kind = MobDef.of(e.getKey()).kind;
            if (!kind.equals("boss") && !kind.equals("miniboss")) continue;
            int room = ROOMS.indexOf(e.getKey().substring(0, e.getKey().indexOf(':'))), i = 0;
            while (room >= 0 && i < PLINTHS && all[room * PLINTHS + i] != null) i++;
            if (room >= 0 && i < PLINTHS) all[room * PLINTHS + i] = e.getKey();
            else rest.add(e.getKey());
        }
        for (int i = all.length - PLINTHS; i < all.length && !rest.isEmpty(); i++) all[i] = rest.removeFirst();
        for (int i = 0; i < all.length && !rest.isEmpty(); i++) if (all[i] == null) all[i] = rest.removeFirst();
        if (!rest.isEmpty()) Worldkeepers.LOG.error("No plinth for {}", rest);
        return places = Arrays.asList(all);
    }

    private static int wins(ServerPlayer p, String boss) {
        return Keeper.of(p).sub("bosses").getInt(boss);
    }

    private static void statues(ServerLevel level, List<ServerPlayer> near) {
        List<String> all = places();
        for (ServerPlayer p : near) Feats.reach(p, NS + "full_shelves", (int) all.stream().filter(b -> b != null && wins(p, b) > 0).count());
        for (int i = 0; i < all.size(); i++) {
            String boss = all.get(i);
            WkMob old = STATUES.get(i);
            boolean show = boss != null && near.stream().anyMatch(p -> wins(p, boss) > 0);
            if (old != null && (!show || old.isRemoved())) {
                old.discard();
                STATUES.remove(i);
                old = null;
            }
            BlockPos at = Museum.point(level.getServer(), "trophy_" + i / PLINTHS + "_" + i % PLINTHS);
            if (old != null && at != null && !night(level) && old.position().distanceToSqr(Vec3.atBottomCenterOf(at)) > .1) {
                old.discard();
                STATUES.remove(i);
                old = null;
            }
            if (!show || old != null || at == null || !level.isLoaded(at)) continue;
            WkMob m = MobSystem.spawn(level, NS + "statue", at);
            if (m == null) continue;
            STATUES.put(i, m);
            m.addTag(TAG);
            m.look(boss);
            m.setNoAi(true);
            m.setInvulnerable(true);
            m.setNoGravity(true);
            m.setSilent(true);
            MobDef def = MobDef.of(boss);
            if (m.getAttribute(Attributes.SCALE) != null) m.getAttribute(Attributes.SCALE).setBaseValue(Math.clamp(Math.min(3.6 / def.height, 2.8 / def.width), .15, 1));
            BlockPos plate = Museum.point(level.getServer(), "plate_" + i / PLINTHS + "_" + i % PLINTHS);
            float yaw = plate == null ? 0 : (float) Math.toDegrees(Math.atan2(at.getX() - plate.getX(), plate.getZ() - at.getZ()));
            m.moveTo(at.getX() + .5, at.getY(), at.getZ() + .5, yaw, 0);
            m.setYHeadRot(yaw);
            m.setYBodyRot(yaw);
        }
    }

    private static boolean plinth(ServerPlayer p, ServerLevel level, BlockPos pos) {
        int slot = -1;
        for (int i = 0; i < ROOMS.size() * PLINTHS && slot < 0; i++) {
            BlockPos at = Museum.point(p.server, "plate_" + i / PLINTHS + "_" + i % PLINTHS);
            if (at != null && at.distSqr(pos) < 3) slot = i;
        }
        String boss = slot < 0 ? null : places().get(slot);
        if (boss == null) return Museum.deny(p, "Reserved. For nobody yet.");
        MobDef def = MobDef.of(boss);
        int wins = wins(p, boss);
        if (wins < 1) return Museum.deny(p, "Reserved. There is a gap here the size of somebody you have not met, or not beaten.");
        long now = level.getGameTime(), key = ASKED.getOrDefault(p.getUUID(), -1L);
        if (key != now / 200 * 1000 + slot && key != (now / 200 - 1) * 1000 + slot) {
            ASKED.put(p.getUUID(), now / 200 * 1000 + slot);
            int best = Keeper.of(p).sub("times").getInt(boss), encores = Keeper.of(p).sub("encores").getInt(boss);
            Museum.tell(p, def.name + ". Beaten " + (wins == 1 ? "once" : wins + " times") + (best > 0 ? ", best " + best / 1200 + ":" + String.format(Locale.ROOT, "%02d", best / 20 % 60) : "") + (encores > 0 ? ", encores " + encores : "") + ". Again: rematch. Sneak: ENCORE.");
            Museum.sound(level, pos.getCenter(), "sfx.page", 1);
            return true;
        }
        ASKED.remove(p.getUUID());
        return again(p, boss, p.isShiftKeyDown());
    }

    /** To where that boss fights, and then it begins. One without a place of its own comes to the Closed Wing. */
    static boolean again(ServerPlayer p, String boss, boolean encore) {
        MinecraftServer server = p.server;
        GlobalPos to = WorldSystem.locate(server, "rematch:" + boss);
        if (to == null) to = WorldSystem.locate(server, boss);
        if (to == null) to = WorldSystem.locate(server, NS + "closed_mid");
        ServerLevel level = to == null ? null : server.getLevel(to.dimension());
        if (level == null) return Museum.deny(p, "The road there is shut.");
        Fx.flash(p, 0xFF000000, 26);
        Museum.sound(p.serverLevel(), p.position(), "sfx.gate_pass", .8f);
        UUID id = p.getUUID();
        BlockPos at = to.pos();
        Sched.in(8, () -> {
            ServerPlayer q = server.getPlayerList().getPlayer(id);
            if (q == null || !q.isAlive()) return;
            WorldSystem.warp(q, level, at);
            Sched.in(50, () -> {
                ServerPlayer r = server.getPlayerList().getPlayer(id);
                if (r == null || !r.isAlive() || r.level() != level) return;
                if (encore) MobSystem.encore(r, boss);
                else MobSystem.wake(r, boss);
            });
        });
        return true;
    }

    /** By night the beaten come down from their plinths. Never while somebody looks. */
    private static void creep(ServerLevel level) {
        for (WkMob m : STATUES.values()) {
            if (!(level.getNearestPlayer(m, 26) instanceof ServerPlayer p) || m.distanceTo(p) < 2.6 + m.getBbWidth()) continue;
            boolean seen = level.players().stream().anyMatch(q -> q.distanceTo(m) < 40 && q.getLookAngle().dot(m.position().add(0, 1, 0).subtract(q.getEyePosition()).normalize()) > .45);
            if (seen) continue;
            Vec3 d = p.position().subtract(m.position()).multiply(1, 0, 1).normalize().scale(.5), to = m.position().add(d);
            if (!level.getBlockState(BlockPos.containing(to.x, p.getY() + .5, to.z)).getCollisionShape(level, BlockPos.containing(to.x, p.getY() + .5, to.z)).isEmpty()) continue;
            float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
            m.moveTo(to.x, p.onGround() ? p.getY() : m.getY(), to.z, yaw, 0);
            m.setYHeadRot(yaw);
            m.setYBodyRot(yaw);
            if (level.random.nextInt(12) == 0) Museum.sound(level, m.position(), "sfx.step_stone", .8f);
        }
    }

    // ------------------------------------------------------------ after closing

    private static final int DAY = 14400, NIGHT = 4800;

    /** Four minutes in twelve, once the Attendant has hung up his cap. Whoever asks the Night Guard may stay at any time. */
    static boolean night(ServerLevel level) {
        MinecraftServer s = level.getServer();
        if (!Facts.get(s, NS + "attendant").equals("done")) return false;
        long now = level.getGameTime();
        String from = Facts.get(s, NS + "night_from");
        return now % DAY >= DAY - NIGHT || from.matches("\\d+") && now - Long.parseLong(from) >= 0 && now - Long.parseLong(from) < NIGHT;
    }

    /** The way he swims, from the bell on the third gallery down through the hall, five times round, and up under the lantern. x east, y from the middle of the orrery, z south. */
    private static final double[][] WAY = {{0, 1, -36}, {26, -10, -26}, {34, -22, 4}, {16, -36, 24}, {-14, -40, 20}, {-22, -38, -8}, {2, -34, -24}, {24, -24, -14}, {30, -12, 14}, {4, 0, 33}, {-26, 10, 20}, {-32, 18, -10}, {-8, 26, -31}, {22, 32, -21}, {28, 38, 8}, {6, 43, 26}, {-19, 48, 14}, {-17, 53, -9}, {3, 57, -15}, {12, 60, 0}, {3, 62, 9}, {-4, 62, 3},
            {-9, 48, -14}, {4, 34, -20}, {-6, 20, -30}, {-12, 8, -37}};
    private static final int STOP = 21;

    private static Vec3 swim(double t) {
        int n = WAY.length, i = (int) Math.floor(t);
        double u = t - i;
        double[] o = new double[3], a = WAY[Math.floorMod(i - 1, n)], b = WAY[Math.floorMod(i, n)], c = WAY[Math.floorMod(i + 1, n)], d = WAY[Math.floorMod(i + 2, n)];
        for (int k = 0; k < 3; k++) o[k] = .5 * (2 * b[k] + (c[k] - a[k]) * u + (2 * a[k] - 5 * b[k] + 4 * c[k] - d[k]) * u * u + (3 * b[k] - a[k] - 3 * c[k] + d[k]) * u * u * u);
        return new Vec3(o[0], o[1], o[2]);
    }

    /** Turns directions of the drawing into directions of the world, however the building was turned. */
    private static Vec3 turned(MinecraftServer s, Vec3 v) {
        BlockPos mid = Museum.point(s, "orrery"), mat = Museum.point(s, "hall_gate");
        if (mid == null || mat == null) return v;
        int sx = Integer.signum(mat.getX() - mid.getX()), sz = Integer.signum(mat.getZ() - mid.getZ());
        if (Math.abs(mat.getX() - mid.getX()) > Math.abs(mat.getZ() - mid.getZ())) sz = 0;
        else sx = 0;
        return new Vec3(v.x * sz + v.z * sx, v.y, v.z * sz - v.x * sx);
    }

    private static final double SPEED = .0135;
    private static double swum;

    /** What the bones remember: light in the shape of him, thirty pieces. */
    private static void leviathan(ServerLevel level, BlockPos at) {
        Vec3 mid = at.getCenter();
        MinecraftServer s = level.getServer();
        for (int i = 0; i < 30; i++) {
            double t = swum - i * .17;
            Vec3 here = turned(s, swim(t)), way = turned(s, swim(t + .06)).subtract(here).normalize();
            float big = i == 0 ? 4.6f : i < 4 ? 5.6f - i * .2f : (float) (5.4 * Math.pow(1 - (i - 3) / 28.0, .8) + .5);
            Quaternionf q = new Quaternionf().rotationTo(new Vector3f(0, 0, 1), way.toVector3f());
            prop(level, "whale" + i, mid, i % 3 == 0 ? "minecraft:light_blue_stained_glass" : i % 3 == 1 ? "minecraft:white_stained_glass" : "minecraft:cyan_stained_glass", here, q, new Vector3f(big, big * .8f, i == 0 ? 8 : 4.6f), 5, 15, 0x7FC4FF);
            if (i < 2) for (int k = -1; k <= 1; k += 2) {
                Vec3 side = way.cross(new Vec3(0, 1, 0)).normalize().scale(k * (i == 0 ? 2.4 : 6.5));
                if (i == 0) prop(level, "whale_eye" + k, mid, "minecraft:sea_lantern", here.add(side).add(way.scale(1.5)).add(0, .6, 0), q, new Vector3f(.9f), 5, 15, 0x7FC4FF);
                else prop(level, "whale_fin" + k, mid, "minecraft:light_blue_stained_glass", here.add(side).add(way.scale(-5)).add(0, -1 + Math.sin(swum * 9), 0), new Quaternionf(q).rotateZ((float) (k * (.35 + .3 * Math.sin(swum * 9)))), new Vector3f(9, .7f, 4), 5, 15, 0x7FC4FF);
            }
        }
        Vec3 tail = turned(s, swim(swum - 30 * .17)), way = turned(s, swim(swum - 29.8 * .17)).subtract(tail).normalize();
        prop(level, "whale_tail", mid, "minecraft:white_stained_glass", tail.add(0, Math.sin(swum * 9) * 1.2, 0), new Quaternionf().rotationTo(new Vector3f(0, 0, 1), way.toVector3f()).rotateX((float) (.4 * Math.sin(swum * 9))), new Vector3f(9, .6f, 3.5f), 5, 15, 0x7FC4FF);
    }

    /** One passenger. The seat is a display, so that the client glides between its places. */
    private static final class Ride {
        final UUID who;
        final Display seat;
        Vec3 from;
        double t;

        Ride(UUID who, Display seat) {
            this.who = who;
            this.seat = seat;
        }

        static Ride start(ServerPlayer p, ServerLevel level) {
            Display d = EntityType.BLOCK_DISPLAY.create(level);
            if (d == null) return null;
            d.addTag(TAG);
            CompoundTag tag = d.saveWithoutId(new CompoundTag());
            tag.putInt("teleport_duration", 3);
            d.load(tag);
            Ride ride = new Ride(p.getUUID(), d);
            ride.t = 0;
            ride.from = p.position();
            CompoundTag kept = Keeper.of(p).sub("museum_ride");
            kept.putBoolean("on", true);
            kept.putDouble("x", ride.from.x);
            kept.putDouble("y", ride.from.y);
            kept.putDouble("z", ride.from.z);
            if (RIDES.isEmpty()) swum = 0;
            d.setPos(ride.place(level));
            RIDES.put(p.getUUID(), ride);
            level.addFreshEntity(d);
            p.startRiding(d, true);
            Museum.sound(level, p.position(), "sfx.hum_bell_1", .5f);
            Museum.tell(p, "He is warm. He should not be warm.");
            return ride;
        }

        Vec3 place(ServerLevel level) {
            BlockPos mid = Museum.point(level.getServer(), "orrery");
            return mid == null ? Vec3.ZERO : mid.getCenter().add(turned(level.getServer(), swim(swum - .1))).add(0, 2.4, 0);
        }

        boolean tick(ServerLevel level) {
            ServerPlayer p = level.getServer().getPlayerList().getPlayer(who);
            if (p == null || p.level() != level || !p.isAlive() || seat.isRemoved()) {
                if (p != null) Keeper.of(p).sub("museum_ride").putBoolean("on", false);
                seat.discard();
                return false;
            }
            boolean there = swum >= STOP;
            if (p.getVehicle() != seat || there) {
                Keeper.of(p).sub("museum_ride").putBoolean("on", false);
                p.stopRiding();
                seat.discard();
                p.resetFallDistance();
                if (there) {
                    WorldSystem.warp(p, NS + "lantern");
                    Hooks.run(p, List.of("flag:" + NS + "rode_whale"));
                    Feats.earn(p, NS + "request_stop");
                    Fx.popup(level, p.position().add(0, 2.4, 0), "TERMINUS", 0x8FC8FF, 1.4f);
                } else p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 300, 0, false, false));
                return false;
            }
            Vec3 to = place(level);
            seat.moveTo(to.x, to.y, to.z, 0, 0);
            if (level.getGameTime() % 70 == 0) Museum.sound(level, to, "sfx.hum_bell_" + (1 + (int) (swum % 7)), .5f);
            return true;
        }
    }

    // ------------------------------------------------------------ what turns, swings and comes down while somebody fights

    private static void stage(ServerLevel level, long now) {
        BlockPos mid = Museum.point(level.getServer(), "orrery");
        boolean hall = mid != null && level.players().stream().anyMatch(p -> p.blockPosition().distSqr(mid) < 100 * 100);
        if (hall && night(level)) {
            boolean ridden = !RIDES.isEmpty();
            swum += SPEED * 5 * (ridden ? 1.25 : 1);
            if (swum >= WAY.length && !ridden) swum -= WAY.length;
            leviathan(level, mid);
            creep(level);
        }
        if (now % 20 == 0) for (ServerPlayer p : level.players()) {
            boolean dark = night(level) && mid != null && p.blockPosition().distSqr(mid) < 80 * 80;
            boolean was = Keeper.of(p).tag().getBoolean("museum_dark");
            if (dark == was) continue;
            Keeper.of(p).tag().putBoolean("museum_dark", dark);
            Museum.sound(level, p.position(), dark ? "sfx.nightfall" : "sfx.clock_strike", 1);
            Museum.tell(p, dark ? "The museum is closed. Something large breathes in." : "A quarter to closing. Again.");
        }
        small(level, now);
        fight(level, "attendant", "closed_mid", (m, c) -> {
            int phase = m.phase();
            if (phase < 1) return;
            // Period six seconds. It hangs from where the glass sky was.
            double a = .85 * Math.sin(now * Math.PI * 2 / 120), next = .85 * Math.sin((now + 5) * Math.PI * 2 / 120);
            double len = phase > 1 ? 42.5 : 34, high = 45;
            Quaternionf q = new Quaternionf().rotateZ((float) next);
            Vec3 bob = new Vec3(Math.sin(next) * len, high - Math.cos(next) * len, 0);
            prop(level, "rod", c, "museum:gilded_panel", new Vec3(Math.sin(next) * len / 2, high - Math.cos(next) * len / 2, 0), q, new Vector3f(.5f, (float) len, .5f), 5, 12, false);
            prop(level, "bob", c, "minecraft:gold_block", bob, q, new Vector3f(4.6f, 4.6f, 1), 5, 15, false);
            prop(level, "bob2", c, "museum:brass", bob, new Quaternionf(q).rotateZ((float) Math.PI / 4), new Vector3f(4.6f, 4.6f, .9f), 5, 15, false);
            if (now % 60 < 5) Museum.sound(level, c.add(0, 8, 0), "sfx.whoosh", .5f);
            if (phase > 1) hit(m, level, c.add(Math.sin(a) * len, high - Math.cos(a) * len, 0), 2.6, .3 * .25, "TICK");
        });
        fight(level, "sunkeeper_devoured", "fut_sun_mid", (m, c) -> {
            int phase = m.phase();
            float size = 9 + phase * 4;
            Vec3 at = new Vec3(0, 46 - phase * 11, 0);
            for (int i = 0; i < 3; i++) prop(level, "sun" + i, c, i == 2 ? "minecraft:magma_block" : "minecraft:black_concrete", at, new Quaternionf().rotateXYZ(now * .008f + i, now * .011f + i * .7f, i * .8f), new Vector3f(i == 2 ? size * .97f : size), 5, i == 2 ? 15 : 0, false);
            for (int i = 0; i < 12; i++) {
                double a = i * Math.PI / 6 + now * .012;
                prop(level, "corona" + i, c, "minecraft:shroomlight", at.add(Math.cos(a) * size * 1.15, Math.sin(now * .03 + i) * .8, Math.sin(a) * size * 1.15), new Quaternionf().rotateY((float) -a), new Vector3f(.8f, .8f, size * .5f), 5, 15, false);
            }
        });
        fight(level, "long_afternoon", "fut_tea_mid", (m, c) -> {
            // It is allowed to become evening after all, and somebody stirs.
            if (now % 20 == 0) for (ServerPlayer p : level.players()) if (p.position().distanceToSqr(c) < 45 * 45) wash(p, new int[]{0x14FFC040, 0x34FF7030, 0x603A2C76}[Math.min(2, m.phase())], 40);
            if (m.phase() < 1) return;
            double speed = m.phase() > 1 ? .026 : .018, a = now * speed;
            for (int side = 0; side < m.phase(); side++) {
                double b = a + side * Math.PI, next = b + speed * 5;
                Quaternionf q = new Quaternionf().rotateY((float) -next);
                prop(level, "spoon" + side, c, "minecraft:iron_block", new Vec3(Math.cos(next) * 13, .5, Math.sin(next) * 13), q, new Vector3f(24, .5f, .9f), 5, 13, false);
                prop(level, "bowl" + side, c, "minecraft:iron_block", new Vec3(Math.cos(next) * 25, .6, Math.sin(next) * 25), q, new Vector3f(4.5f, .8f, 3.4f), 5, 13, false);
                for (ServerPlayer p : level.players()) {
                    Vec3 d = p.position().subtract(c);
                    double along = d.x * Math.cos(b) + d.z * Math.sin(b), off = Math.abs(d.x * Math.sin(b) - d.z * Math.cos(b));
                    if (along > 2 && along < 27 && off < .9 && d.y > -.5 && d.y < .7) hit(m, level, p.position(), .8, .5, "STIRRED");
                }
            }
        });
        fight(level, "full_moon", "fut_moon_mid", (m, c) -> {
            // The rest of the town follows, piece by piece.
            int n = 6 + m.phase() * 5;
            for (int i = 0; i < n; i++) {
                double a = i * 2.4, up = (now * (.10 + m.phase() * .05) + i * 17) % 90 - 40, far = 32 + i % 4 * 2;
                Vec3 at = new Vec3(Math.cos(a) * far, up, Math.sin(a) * far);
                Quaternionf q = new Quaternionf().rotateXYZ((float) Math.sin(now * .01 + i) * .3f, (float) (now * .006 + i), 0);
                boolean jump = up < -39;
                prop(level, "loan" + i, c, "minecraft:grass_block", at, q, new Vector3f(jump ? .1f : 4 + i % 3), 5, 11, false);
                prop(level, "loan_house" + i, c, i % 3 == 0 ? "minecraft:bricks" : i % 3 == 1 ? "minecraft:white_terracotta" : "minecraft:oak_log", at.add(0, 3.2 + i % 3 * .5, 0), q, new Vector3f(jump ? .1f : 2.4f), 5, 13, false);
            }
        });
    }

    /** The four who are not on any poster. Each has one thing in the room that is on nobody's side. */
    private static void small(ServerLevel level, long now) {
        fight(level, "light_man", "lamp_mid", (m, c) -> {
            // The great lamp swings round overhead, and when he is angry it dips to the gallery.
            boolean low = m.phase() > 0;
            double speed = low ? .03 : .02, a = now * speed;
            for (int side = 0; side < 2; side++) {
                double b = a + side * Math.PI, next = b + speed * 5;
                prop(level, "ray" + side, c, "minecraft:yellow_stained_glass", new Vec3(Math.cos(next) * 24, low && side == 0 ? 1 : 10, Math.sin(next) * 24), new Quaternionf().rotateY((float) -next).rotateZ(low && side == 0 ? -.2f : 0), new Vector3f(40, low && side == 0 ? .5f : 1.6f, 1.2f), 5, 15, 0xFFE9A0);
            }
            if (low) for (ServerPlayer p : level.players()) {
                Vec3 d = p.position().subtract(c);
                double along = d.x * Math.cos(a) + d.z * Math.sin(a), off = Math.abs(d.x * Math.sin(a) - d.z * Math.cos(a));
                if (along > 5 && along < 18 && off < .9 && d.y > -.5 && d.y < .7) hit(m, level, p.position(), .8, .4, "SHIP AHOY");
            }
        });
        fight(level, "quarter_to", "dial_mid", (m, c) -> {
            // The lit quarter of the dial runs fast for whoever stands in it, and slow for him.
            double a = now * (.006 + m.phase() * .003);
            for (int i = 0; i < 2; i++) {
                double b = a + i * Math.PI / 2 + .03;
                prop(level, "quarter" + i, c, i == 0 ? "museum:gilded_panel" : "museum:brass", new Vec3(Math.cos(b) * 6.5, .1, Math.sin(b) * 6.5), new Quaternionf().rotateY((float) -b), new Vector3f(12.6f, .15f, .5f), 5, 15, GOLD);
            }
            for (int i = 1; i < 6; i++) {
                double b = a + i * Math.PI / 12;
                level.sendParticles(ParticleTypes.WAX_ON, c.x + Math.cos(b) * 9, c.y + .3, c.z + Math.sin(b) * 9, 1, 1, .1, 1, 0);
            }
            for (ServerPlayer p : level.players()) if (quarter(p.position().subtract(c), a)) {
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 12, 2, true, false));
                p.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 12, 1, true, false));
            }
            if (quarter(m.position().subtract(c), a)) m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 12, 3, true, false));
        });
        fight(level, "exhibit_88", "hall_mid", (m, c) -> {
            if (m.phase() < 1) return;
            // The others only put down their swords. They have been holding them up for a long time.
            int turn = m.phase() > 1 ? 60 : 90, t = (int) (now % turn), who = (int) (now / turn * 5 % KNIGHTS);
            while (who >= 0 && !Museum.within(level, m.position(), "knight_" + who, 18)) who--;
            BlockPos hilt = Museum.point(level.getServer(), "knight_" + who), over = Museum.point(level.getServer(), "knight_" + (who ^ 1));
            if (hilt == null || over == null || t > 50) return; // nobody sits close enough
            Vec3 from = Vec3.atBottomCenterOf(hilt).add(0, 5, 0), way = Vec3.atLowerCornerOf(over.subtract(hilt)).multiply(1, 0, 1).normalize();
            double lean = t < 30 ? .12 : Math.PI / 2 + .32;
            Vec3 along = way.scale(Math.sin(lean)).add(0, Math.cos(lean), 0);
            prop(level, "sword" + who, from, "minecraft:iron_block", along.scale(7), new Quaternionf().rotationTo(new Vector3f(0, 1, 0), along.toVector3f()), new Vector3f(.4f, 14, 1.3f), t < 30 ? 5 : 3, 15, t < 30 ? 0xFF5040 : 0);
            if (t < 30) Fx.line(level, Museum.dust(0xFF5040, 1.3f), from.add(way).add(0, -4.8, 0), from.add(way.scale(13)).add(0, -4.8, 0), .5);
            if (t < 5) Museum.sound(level, from, "sfx.clock_tick", 1);
            if (t < 35 || t >= 40) return;
            Fx.shake(level, from.add(way.scale(7)), 20, .5f, 8);
            level.playSound(null, hilt, SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, .7f, .6f);
            for (int i = 1; i < 14; i++) hit(m, level, from.add(way.scale(i)).add(0, -4.4, 0), 1.1, .7, "OOPS");
        });
        fight(level, "crate_ninety", "crate_mid", (m, c) -> {
            if (m.phase() < 1) return;
            // Somebody keeps tipping the box. The arrows say where to, a second before.
            int turn = m.phase() > 1 ? 120 : 160, t = (int) (now % turn);
            double a = now / turn * 2.2;
            Vec3 way = new Vec3(Math.cos(a), 0, Math.sin(a));
            for (int i = -1; i < 2; i++) for (int side = -1; side < 2; side += 2) {
                Vec3 mid = way.scale(6 + (t % 40) * .12).add(way.z * i * 7, .12, -way.x * i * 7).add(new Vec3(-way.z, 0, way.x).scale(side * 1.1));
                prop(level, "arrow" + i + side, c, "minecraft:red_concrete", mid, new Quaternionf().rotateY((float) (-a + side * Math.PI / 4)), new Vector3f(3.6f, .12f, .8f), t % 40 == 0 ? 0 : 5, 15, false);
            }
            if (t == 0) Fx.popup(level, c.add(0, 6, 0), "THIS WAY DOWN", 0xE0523F, 2);
            if (t < 30) return;
            for (ServerPlayer p : level.players()) if (p.onGround() && !p.isSpectator() && p.position().distanceToSqr(c) < 17 * 17) Fx.push(p, way.scale(p.isShiftKeyDown() ? .08 : .2));
        });
    }

    private static final int KNIGHTS = 14;

    /** In the quarter of the dial that starts at a. */
    private static boolean quarter(Vec3 d, double a) {
        double b = (Math.atan2(d.z, d.x) - a) % (Math.PI * 2);
        return (b < 0 ? b + Math.PI * 2 : b) < Math.PI / 2 && d.horizontalDistance() < 13.5 && Math.abs(d.y) < 5;
    }

    private interface Scene {
        void play(WkMob boss, Vec3 mid);
    }

    /** Only while that boss is awake in its own arena. */
    private static void fight(ServerLevel level, String boss, String point, Scene scene) {
        BlockPos at = Museum.point(level.getServer(), point);
        if (at == null || level.players().stream().noneMatch(p -> p.blockPosition().distSqr(at) < 60 * 60)) return;
        WkMob m = MobSystem.find(level, NS + boss);
        if (m != null && m.isAlive() && m.getTarget() != null && m.blockPosition().distSqr(at) < 50 * 50) scene.play(m, Vec3.atBottomCenterOf(at));
    }

    private static final Map<UUID, Long> STRUCK = new WeakHashMap<>();

    private static void hit(WkMob m, ServerLevel level, Vec3 at, double radius, double power, String word) {
        for (ServerPlayer p : level.players()) {
            if (p.position().add(0, .9, 0).distanceTo(at) > radius + .9 || STRUCK.getOrDefault(p.getUUID(), 0L) > level.getGameTime() || !Hooks.mayHurt(m, p)) continue;
            STRUCK.put(p.getUUID(), level.getGameTime() + 25);
            if (!m.strike(p, power)) continue;
            Fx.push(p, p.position().subtract(at).multiply(1, 0, 1).normalize().scale(.9).add(0, .35, 0));
            Fx.popup(level, p.position().add(0, 2.2, 0), word, 0xB0303F);
        }
    }

    /** The hand of the clock on the floor of the Closed Wing. */
    static void hand(ServerLevel level, Vec3 mid, Vec3 way) {
        prop(level, "hand", mid, "museum:gilded_panel", way.scale(12).add(0, .4, 0), new Quaternionf().rotationTo(new Vector3f(1, 0, 0), way.toVector3f()), new Vector3f(22, .35f, .9f), 5, 15, false);
    }

    // ------------------------------------------------------------ inside the exhibits, each with its own rule of time

    /** Nobody inside: time runs again, including after a crash or a walk out. */
    private static void thaw(ServerLevel level) {
        for (String room : List.of("ferry", "pond")) {
            WorldSystem.Site site = WorldSystem.site(level.getServer(), NS + "inside_" + room);
            if (site == null) continue;
            boolean busy = level.players().stream().anyMatch(q -> {
                if (q.getY() > 60) return false;
                WorldSystem.Site at = WorldSystem.siteAt(level, q.blockPosition(), 0);
                return at != null && at.id().equals(site.id());
            });
            if (busy) continue;
            still(level, room.equals("ferry") ? "lew" : "skater", false);
            if (!room.equals("ferry") || !level.isLoaded(site.center())) continue;
            var box = site.box();
            level.getEntities((net.minecraft.world.entity.Entity) null, new net.minecraft.world.phys.AABB(box.minX(), box.minY(), box.minZ(), box.maxX() + 1, box.maxY() + 1, box.maxZ() + 1), e -> e instanceof ItemEntity || e instanceof Projectile).forEach(e -> e.setNoGravity(false));
        }
    }

    private static void exhibits(ServerPlayer p, ServerLevel level, long now) {
        WorldSystem.Site site = p.getY() > 60 ? null : WorldSystem.siteAt(level, p.blockPosition(), 0);
        String room = site == null || !site.id().startsWith(NS + "inside_") ? "" : site.id().substring(14);
        if (room.isEmpty()) {
            ENTERED.remove(p.getUUID());
            return;
        }
        boolean first = !ENTERED.containsKey(p.getUUID());
        if (first) ENTERED.put(p.getUUID(), now);
        long since = now - ENTERED.get(p.getUUID());
        BlockPos in = Museum.point(p.server, "sc_" + room);
        if (Facts.get(p.server, NS + "scene_" + room).matches("[123]") || in == null) return;
        switch (room) {
            // Stopped. Whatever leaves your hand stops as well.
            case "ferry" -> {
                if (since == 30) Museum.tell(p, "Time stands still in here. Right-click one of the three brass numbers. Its sign says what it changes.");
                for (Entity e : level.getEntities(p, p.getBoundingBox().inflate(20), e -> e instanceof ItemEntity || e instanceof Projectile)) {
                    if (e.tickCount < 6) continue;
                    e.setNoGravity(true);
                    e.setDeltaMovement(Vec3.ZERO);
                    e.hurtMarked = true;
                }
                still(level, "lew", true);
            }
            // Eleven seconds, as often as you like. Whoever you were the last time is still trying to help.
            case "oven" -> {
                if (since == 30) Museum.tell(p, "The same eleven seconds, again and again. Right-click one of the three brass numbers to change one thing.");
                if (since > 0 && since % 220 == 0) {
                    Museum.send(level, p, null);
                    Fx.flash(p, 0xCCFFF6E0, 14);
                    p.teleportTo(in.getX() + .5, in.getY(), in.getZ() + .5);
                    Fx.popup(level, p.position().add(0, 2.4, 0), "ELEVEN SECONDS", GOLD, 1.2f);
                    Museum.sound(level, p.position(), "sfx.clock_strike", 1.1f);
                } else if (since % 20 == 0) Museum.sound(level, p.position(), "sfx.clock_tick", .8f + since % 220 / 300f);
            }
            // Nothing moves unless you do.
            case "pond" -> {
                if (since == 30) Museum.tell(p, "Time moves only while you walk. Right-click one of the three brass numbers to change one thing.");
                WkMob boy = still(level, "skater", true);
                Vec3 was = p.position().subtract(p.xOld, p.yOld, p.zOld);
                double step = Math.hypot(was.x, was.z), way = first ? 0 : WALKED.getOrDefault(p.getUUID(), 0.0) + (step < 1 ? step : 0);
                Vec3 mid = Vec3.atBottomCenterOf(in).add(turned(site, new Vec3(0, 0, -15)));
                if (way > 60) {
                    way = 0;
                    Fx.popup(level, mid.add(0, 3, 0), "CRACK", 0xB0303F, 1.6f);
                    Museum.sound(level, mid, "sfx.shatter", .7f);
                    Museum.tell(p, "That is how it goes. You stop, and it has not happened yet.");
                }
                WALKED.put(p.getUUID(), way);
                if (boy != null) {
                    // One skater: place him from the farthest walk among whoever is in this room.
                    double shown = way;
                    boolean driver = true;
                    for (ServerPlayer o : level.players()) {
                        if (o.getY() > 60) continue;
                        WorldSystem.Site other = WorldSystem.siteAt(level, o.blockPosition(), 0);
                        if (other == null || !other.id().equals(site.id())) continue;
                        if (o.getUUID().compareTo(p.getUUID()) < 0) driver = false;
                        shown = Math.max(shown, WALKED.getOrDefault(o.getUUID(), 0.0));
                    }
                    if (driver) {
                        double a = shown * .45, far = 8.2 - shown / 60 * 7;
                        Vec3 to = mid.add(Math.cos(a) * far, 0, Math.sin(a) * far);
                        float yaw = (float) Math.toDegrees(a);
                        boy.moveTo(to.x, to.y, to.z, yaw, 0);
                        boy.setYHeadRot(yaw);
                        boy.setYBodyRot(yaw);
                    }
                }
            }
            // Backwards. The swarm flies the way you came, from here to where you were.
            case "bees" -> {
                if (since == 30) Museum.tell(p, "The bees fly the way you walked. Do not turn back. Right-click one of the three brass numbers.");
                int t = (int) (since % 160);
                Vec3 at = Museum.ago(p, t);
                if (since < 120 || at == null || t > 150) return;
                level.sendParticles(Museum.dust(0xF2C14E, 1.1f), at.x, at.y + 1.2, at.z, 6, .35, .35, .35, 0);
                level.sendParticles(Museum.dust(0x2B2A2E, .8f), at.x, at.y + 1.2, at.z, 3, .35, .35, .35, 0);
                if (t % 10 == 0) Fx.sound(level, at, SoundEvents.BEE_LOOP_AGGRESSIVE, .7f, 1.2f);
                if (t > 30 && at.distanceTo(p.position()) < 1.2 && STRUCK.getOrDefault(p.getUUID(), 0L) < now) {
                    STRUCK.put(p.getUUID(), now + 40);
                    Fx.popup(level, p.position().add(0, 2.2, 0), "BZZT", GOLD);
                    Fx.push(p, p.position().subtract(at).multiply(1, 0, 1).normalize().scale(.8).add(0, .3, 0));
                }
            }
            default -> {}
        }
    }

    private static Vec3 turned(WorldSystem.Site site, Vec3 v) {
        return switch (site.rotation()) {
            case NONE -> v;
            case CLOCKWISE_90 -> new Vec3(-v.z, v.y, v.x);
            case CLOCKWISE_180 -> new Vec3(-v.x, v.y, -v.z);
            case COUNTERCLOCKWISE_90 -> new Vec3(v.z, v.y, -v.x);
        };
    }

    private static WkMob still(ServerLevel level, String npc, boolean on) {
        WkMob m = MobSystem.find(level, NS + npc);
        if (m != null) m.setNoAi(on);
        return m;
    }

    private static final Map<String, String> LAST = Map.of("ferry", "It was never a tree. It blinks, says sorry, and goes round.", "oven", "Everybody who tried to help is still here. They clap.",
            "pond", "Under the ice something very long goes past, and does not mind.", "bees", "Cyril opens his sandwich. One of the bees has brought a napkin.");
    private static final Map<String, String> GIFT = Map.of("ferry", "give:museum:punched_ticket", "oven", "give:museum:yesterdays_scone*3", "pond", "give:museum:winter_pear*6", "bees", "give:minecraft:honey_bottle*3");

    /** Time runs again. What nobody expected comes last. Returns how many ticks the visit goes on. */
    static int ending(ServerPlayer p, ServerLevel level, String room, boolean good) {
        BlockPos in = Museum.point(p.server, "sc_" + room);
        WorldSystem.Site site = WorldSystem.site(p.server, NS + "inside_" + room);
        if (in == null || site == null) return 190;
        level.getEntities(p, p.getBoundingBox().inflate(30), e -> e instanceof ItemEntity || e instanceof Projectile).forEach(e -> e.setNoGravity(false));
        still(level, room.equals("ferry") ? "lew" : "skater", false);
        if (!good) return 190;
        Vec3 door = Vec3.atBottomCenterOf(in), mid = door.add(turned(site, new Vec3(0, 0, -15)));
        UUID id = p.getUUID();
        MinecraftServer server = p.server;
        later(server, id, 185, q -> {
            Fx.title(q, Component.empty(), Component.literal(LAST.get(room)), 8, 70, 12);
            if (!Keeper.of(q).sub("museum_gifts").getBoolean(room)) {
                Keeper.of(q).sub("museum_gifts").putBoolean(room, true);
                Hooks.run(q, List.of(GIFT.get(room), "xp:60"));
            }
        });
        switch (room) {
            case "ferry" -> Sched.repeat(22, 5, i -> {
                if (i < 8) return;
                Vec3 at = turned(site, new Vec3(-6 + i * .7, 1.2 + Math.min(1.6, (i - 8) * .3), -14));
                for (int k = -1; k <= 1; k += 2) {
                    Vec3 eye = at.add(turned(site, new Vec3(0, 1, k * 1.6)));
                    prop(level, "eye" + k, door, "minecraft:ochre_froglight", eye, new Quaternionf(), new Vector3f(1.3f, i % 9 == 3 ? .15f : 1.3f, 1.3f), 5, 15, false);
                    prop(level, "pupil" + k, door, "minecraft:black_concrete", eye.add(turned(site, new Vec3(0, 0, .5))), new Quaternionf(), new Vector3f(.5f, i % 9 == 3 ? .1f : .9f, .6f), 5, 5, false);
                }
                prop(level, "brow", door, "minecraft:dark_oak_wood", at, new Quaternionf(), new Vector3f(7, 1.6f, 4.6f), 5, 8, false);
            });
            case "oven" -> Sched.in(150, () -> {
                for (int i = 0; i < 6; i++) {
                    WkMob you = MobSystem.spawn(level, NS + "echo", in.offset(i % 3 * 2 - 2, 0, -3 - i / 3 * 2));
                    if (you == null) continue;
                    you.addTag(TAG);
                    you.setNoAi(true);
                    you.setInvulnerable(true);
                    STATUES.put(-1 - i, you);
                    Sched.repeat(12, 8, k -> you.swing(k % 2 == 0 ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND));
                    int slot = -1 - i;
                    Sched.in(110, () -> {
                        you.discard();
                        STATUES.remove(slot);
                    });
                }
            });
            case "pond" -> Sched.repeat(30, 5, i -> {
                for (int k = 0; k < 7; k++) prop(level, "below" + k, door, "minecraft:black_concrete", turned(site, new Vec3(-26 + i * 1.7 - k * 3, -1.7, -15 + Math.sin(i * .4 - k * .5) * 1.5)), new Quaternionf(), new Vector3f(3.2f, .4f, 4.2f - k * .5f), 5, 0, false);
            });
            default -> Sched.repeat(10, 10, i -> level.sendParticles(ParticleTypes.HEART, mid.x, mid.y + 2, mid.z, 3, 2, .6, 2, 0));
        }
        return 280;
    }
}
