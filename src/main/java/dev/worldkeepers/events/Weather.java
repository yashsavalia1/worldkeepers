package dev.worldkeepers.events;

import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.combat.Blows;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.mob.WkNpc;
import dev.worldkeepers.story.StorySystem;
import dev.worldkeepers.ui.Feats;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.*;

/** One rare weather for every settled world: a sign, then a few minutes of it, then nothing is left. The sky is drawn by WeatherClient from the facts. */
public final class Weather extends Happening {
    /** events:weather is the world, events:sky is "sign" or "on". */
    static final String WHICH = "events:weather", PHASE = "events:sky";
    static final int SIGN = 900, CAP = 5;

    /** thing: what only falls, flies or grows while it lasts. */
    record Kind(String ns, String name, String thing, int color, String sound, String omen, String why, String how, String line) {}

    static final List<Kind> KINDS = List.of(
            new Kind("firstmark", "The Ninefold Bow", "ninth_colour", 0xC8A0F0, "ambient.firstmark",
                    "IT SMELLS OF RAIN OVER FIRSTMARK AND THERE IS NOT A CLOUD. FIND SOMEWHERE WITH A VIEW.",
                    "Rain smell and no cloud. Where the bow comes down, some of its colour is left lying.", "Pick up a colour. The wet patches of paint are slow to walk through.",
                    "Nine colours. I counted twice, and then I hung the washing out anyway."),
            new Kind("buried_sun", "Warm Snow", "warm_flake", 0xFFB04A, "ambient.buried_sun",
                    "THE CAVE ROOF IS TICKING OVER THE BURIED SUN, LIKE A STOVE. THAT MEANS SNOW.",
                    "The roof ticks like a stove, then the warm snow comes. One good flake keeps.", "Catch a large flake. Step out of a red ring: a fat one is coming down.",
                    "My daughter took her coat off. I did not have to ask."),
            new Kind("last_migration", "The Long Tailwind", "lost_ribbon", 0xE05858, "ambient.last_migration",
                    "THE GRASS ON THE MIGRATION ROAD IS ALL LEANING ONE WAY. HOLD ON TO YOUR HAT.",
                    "The grass leans, the bells ring by themselves. Everything ever dropped on the road comes past again.", "Catch something red. When it whistles, crouch.",
                    "There goes my grandmother's other glove. Hello, glove."),
            new Kind("sleeping_kingdom", "The Feather Tide", "up_feather", 0xF4E8FF, "ambient.sleeping_kingdom",
                    "SOMEBODY IN THE SLEEPING KINGDOM HAS LOST A FEATHER. IT WENT UP.",
                    "One feather goes up, then all of them. Stand still too long and you go with them.", "Catch a large feather on its way up. Keep your feet busy.",
                    "Keep walking, dear. My neighbour is still up on the roof."),
            new Kind("bone_orchard", "The Walking Hour", "heel_flower", 0xF0A0B8, "ambient.bone_orchard",
                    "THE BIRDS IN THE BONE ORCHARD HAVE ALL SAT DOWN. THE BIG ONES ARE GOING HOME.",
                    "The birds sit down, the ground hums. Where an old foot comes down, a flower stands up.", "Leave the shadow before the foot lands, then pick what grew there.",
                    "Shh. He used to take the long way, past the well. Look, he still does."),
            new Kind("borrowed_moon", "Rain Upwards", "dry_raindrop", 0x60B8F0, "ambient.borrowed_moon",
                    "THE PUDDLES ON THE BORROWED MOON ARE TREMBLING. TIE DOWN THE WASHING.",
                    "Puddles tremble, then the rain goes home. Some drops forget to be wet.", "Catch a large drop as it rises. Keep off the bubbling ground.",
                    "I have hung the washing upside down. It is the only sensible thing."),
            new Kind("seventh_expedition", "Polite Lightning", "quiet_glass", 0xD8F0A0, "ambient.seventh_expedition",
                    "YOUR HAIR WILL STAND UP OVER THE SEVENTH EXPEDITION. NOTHING WILL MAKE A SOUND. THAT IS THE SIGN.",
                    "Hair stands up, and everything goes quiet. Where the lightning lands, it leaves glass.", "Step out of the sparks, then pick up the glass.",
                    "It never makes a sound. Very considerate. Still, stand somewhere else."),
            new Kind("false_heaven", "The First Evening", "evening_bloom", 0xFF9A70, "ambient.false_heaven",
                    "THE SHADOWS IN THE FALSE HEAVEN HAVE STARTED TO GROW. THEY HAVE NEVER DONE THAT.",
                    "Shadows grow long. Flowers open that never had a reason to.", "Pick an evening flower. It is cold away from the lamps.",
                    "Look how long they get. Shadows. Should somebody be told?"));

    static Kind of(String ns) {
        return KINDS.stream().filter(k -> k.ns.equals(ns)).findFirst().orElse(null);
    }

    /** From the client: whoever asked for a still picture is not pushed or lifted either. */
    public record Steady(boolean on) implements CustomPacketPayload {
        public static final Type<Steady> TYPE = new Type<>(Worldkeepers.id("event_steady"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Steady> CODEC = StreamCodec.of((b, s) -> b.writeBoolean(s.on), b -> new Steady(b.readBoolean()));

        @Override
        public Type<Steady> type() {
            return TYPE;
        }
    }

    private static final Set<UUID> STEADY = new HashSet<>();

    /** A thing adrift. */
    private static final class Drop {
        Entity show, touch;
        Vec3 at, way;
        int age;
    }

    /** Somewhere not to be: warns for fuse ticks, then strikes, and stays for linger ticks. */
    private static final class Spot {
        Vec3 at;
        int age, fuse, linger;
        boolean leaves;
    }

    private final List<Drop> drops = new ArrayList<>();
    private final List<Spot> spots = new ArrayList<>();
    private final Map<UUID, Vec3> stood = new HashMap<>();
    private final Map<UUID, Integer> still = new HashMap<>();
    /** A gust on its way: ticks left until it hits. */
    private int gust;
    /** A boss fight, a talk or the finale: nothing bites. Looked up once a second, it is not cheap. */
    private boolean held;
    private Vec3 wind = new Vec3(1, 0, 0);
    private String asked = "";

    Weather() {
        super("weather");
    }

    static void init() {
        PayloadTypeRegistry.playC2S().register(Steady.TYPE, Steady.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Steady.TYPE, (m, ctx) -> steady(ctx.player(), m.on));
        ServerPlayConnectionEvents.DISCONNECT.register((h, s) -> STEADY.remove(h.player.getUUID()));
        Hooks.onSignal((p, id, n) -> {
            if (id.equals("events:weather_no") && EventsSystem.now(p.server) == EventsSystem.WEATHER) {
                EventsSystem.whisper(p, "IT HAS BEEN ASKED TO GO AWAY. IT TOOK THAT WELL.");
                EventsSystem.done(p.server);
            }
        });
        uses();
    }

    public static void steady(ServerPlayer p, boolean on) {
        if (on) STEADY.add(p.getUUID());
        else STEADY.remove(p.getUUID());
    }

    // ------------------------------------------------------------ when and where

    @Override
    int pause() {
        return 2 * EventsSystem.HOUR;
    }

    static boolean settled(MinecraftServer s, String ns) {
        return ns.equals("firstmark") || !Facts.get(s, ns + ":resolution").equals(Facts.UNKNOWN);
    }

    @Override
    boolean start(MinecraftServer s, CompoundTag t) {
        List<Kind> may = KINDS.stream().filter(k -> settled(s, k.ns) && Worldkeepers.level(s, k.ns) != null).toList();
        if (!asked.isEmpty()) may = may.stream().filter(k -> k.ns.equals(asked)).toList();
        // Better over somebody's head than over nobody's.
        List<Kind> seen = may.stream().filter(k -> !Worldkeepers.level(s, k.ns).players().isEmpty()).toList();
        if (!seen.isEmpty()) may = seen;
        if (may.isEmpty()) return false;
        RandomSource r = s.overworld().random;
        Kind k = may.get(r.nextInt(may.size()));
        t.putString("ns", k.ns);
        t.putInt("length", (3 * 60 + r.nextInt(2 * 60)) * 20);
        Facts.set(s, WHICH, k.ns);
        Facts.set(s, PHASE, "sign");
        EventsSystem.cry(s, k.omen, false);
        return true;
    }

    @Override
    void tick(MinecraftServer s, CompoundTag t) {
        Kind k = of(t.getString("ns"));
        ServerLevel level = k == null ? null : Worldkeepers.level(s, k.ns);
        int age = t.getInt("age") + 1;
        t.putInt("age", age);
        if (level == null || age >= SIGN + t.getInt("length")) {
            if (level != null) level.players().forEach(p -> EventsSystem.whisper(p, k.name.toUpperCase(Locale.ROOT) + " IS OVER."));
            EventsSystem.done(s);
            return;
        }
        List<ServerPlayer> here = level.players().stream().filter(p -> !p.isSpectator()).toList();
        if (age < SIGN) {
            if (age % 60 == 1) for (ServerPlayer p : here) sign(p, k);
            return;
        }
        if (age == SIGN) {
            Facts.set(s, PHASE, "on");
            for (ServerPlayer p : here) Fx.title(p, Component.literal(k.name).withColor(k.color), Component.empty(), 20, 50, 30);
        }
        if (age % 240 == 0) for (ServerPlayer p : here) p.playNotifySound(Sounds.get(k.sound), SoundSource.WEATHER, .6f, 1.35f);
        if (age % 20 == 0 || age == SIGN) held = EventsSystem.busy(s);
        if (k.ns.equals("last_migration")) wind(level, here, age);
        move(s, t, k, level, here);
        strikes(s, t, k, level, here);
        for (ServerPlayer p : here) {
            if (age % 60 == 1 && open(level, p.blockPosition())) offer(s, t, k, level, p, age);
            if (age % 20 == 5) say(t, k, p);
            trouble(s, k, level, p, age);
        }
    }

    private static void sign(ServerPlayer p, Kind k) {
        String sound = switch (k.ns) {
            case "buried_sun" -> "sfx.clock_tick";
            case "last_migration" -> "sfx.bell_small";
            case "sleeping_kingdom" -> "sfx.poof";
            case "bone_orchard" -> "sfx.rumble";
            case "borrowed_moon" -> "sfx.splash";
            case "seventh_expedition" -> "sfx.buzz";
            case "false_heaven" -> "sfx.hum_1";
            default -> "sfx.splash";
        };
        p.playNotifySound(Sounds.get(sound), SoundSource.WEATHER, .7f, .8f);
        p.serverLevel().sendParticles(p, dust(k.color, 1), false, p.getX(), p.getY() + 3, p.getZ(), 6, 5, 2, 5, 0);
    }

    /** Sky enough above: not indoors, not under somebody's floor. Works under the roof of the Buried Sun too. */
    private static boolean open(ServerLevel level, BlockPos p) {
        for (int i = 1; i <= 10; i++) if (!level.getBlockState(p.above(i)).getCollisionShape(level, p.above(i)).isEmpty()) return false;
        return true;
    }

    /** A free place on the ground, this far from the player, or null. */
    private static Vec3 around(ServerLevel level, ServerPlayer p, double near, double far) {
        RandomSource r = level.random;
        for (int i = 0; i < 8; i++) {
            double a = r.nextDouble() * Math.PI * 2, d = near + r.nextDouble() * (far - near);
            BlockPos at = BlockPos.containing(p.getX() + Math.cos(a) * d, p.getY(), p.getZ() + Math.sin(a) * d);
            if (!level.isLoaded(at)) continue;
            BlockPos floor = Hunt.floor(level, at);
            if (Math.abs(floor.getY() - p.getY()) <= 5 && open(level, floor)) return Vec3.atBottomCenterOf(floor);
        }
        return null;
    }

    // ------------------------------------------------------------ the thing

    private static int got(CompoundTag t, ServerPlayer p) {
        return t.getCompound("got").getInt(p.getStringUUID());
    }

    /** Sends something past a player who has not had their share. */
    private void offer(MinecraftServer s, CompoundTag t, Kind k, ServerLevel level, ServerPlayer p, int age) {
        boolean struck = k.ns.equals("bone_orchard") || k.ns.equals("seventh_expedition");
        // In those two the sky throws the thing down, see strikes().
        if (struck || got(t, p) >= CAP || drops.stream().filter(d -> d.at.distanceToSqr(p.position()) < 24 * 24).count() >= 2) return;
        Vec3 at = around(level, p, 4, 10);
        if (at == null) return;
        Vec3 way = Vec3.ZERO;
        switch (k.ns) {
            case "buried_sun" -> {
                at = at.add(0, 4, 0);
                way = new Vec3(0, -.02, 0);
            }
            case "last_migration" -> {
                way = wind.scale(.09);
                at = at.subtract(wind.scale(6)).add(0, 1, 0);
            }
            case "sleeping_kingdom", "borrowed_moon" -> {
                at = at.add(0, .3, 0);
                way = new Vec3(0, k.ns.equals("borrowed_moon") ? .022 : .015, 0);
            }
            default -> at = at.add(0, .2, 0);
        }
        add(level, k, at, way);
    }

    private void add(ServerLevel level, Kind k, Vec3 at, Vec3 way) {
        Drop d = new Drop();
        d.at = at;
        d.way = way;
        d.show = Stage.item(level, at.add(0, .5, 0), Stage.item(k.thing), .9f, true);
        d.touch = Stage.click(level, at, 1.2f, 1.2f, p -> take(p, d));
        if (d.show == null || d.touch == null) {
            Stage.drop(d.show);
            Stage.drop(d.touch);
            return;
        }
        d.show.setGlowingTag(true);
        drops.add(d);
    }

    private void take(ServerPlayer p, Drop d) {
        MinecraftServer s = p.server;
        if (EventsSystem.now(s) != this || !drops.contains(d)) return;
        CompoundTag t = EventsSystem.tag(s, this);
        Kind k = of(t.getString("ns"));
        int n = got(t, p);
        if (n >= CAP) {
            p.displayClientMessage(Component.literal("Your pockets will not hold another."), true);
            return;
        }
        CompoundTag got = t.getCompound("got");
        got.putInt(p.getStringUUID(), n + 1);
        t.put("got", got);
        gone(d);
        drops.remove(d);
        StorySystem.give(p, Stage.item(k.thing));
        p.serverLevel().sendParticles(dust(k.color, 1.2f), d.at.x, d.at.y + .5, d.at.z, 14, .3, .3, .3, 0);
        p.playNotifySound(Sounds.get("sfx.collect"), SoundSource.PLAYERS, 1, 1.2f);
        Keeper keeper = Keeper.of(p);
        if (!keeper.flag("events:sky_" + k.ns)) {
            keeper.flag("events:sky_" + k.ns, true);
            Feats.count(p, "events:all_skies", 1);
        }
        Hooks.signal(p, "events:weather_got");
    }

    private static void gone(Drop d) {
        Stage.drop(d.show);
        Stage.drop(d.touch);
    }

    private void move(MinecraftServer s, CompoundTag t, Kind k, ServerLevel level, List<ServerPlayer> here) {
        for (Drop d : List.copyOf(drops)) {
            d.age++;
            if (d.way != Vec3.ZERO && d.age % 2 == 0) {
                Vec3 to = d.at.add(d.way.scale(2));
                // A flake comes to rest a step above the ground.
                if (d.way.y >= 0 || !level.getBlockState(BlockPos.containing(to.add(0, -.6, 0))).blocksMotion()) {
                    d.at = to;
                    Stage.move(d.show, to.add(0, .5, 0));
                    Stage.move(d.touch, to);
                }
            }
            if (d.age % 10 == 0) level.sendParticles(dust(k.color, .8f), d.at.x, d.at.y + .5, d.at.z, 2, .25, .25, .25, 0);
            ServerPlayer by = d.age < 15 ? null : here.stream().filter(p -> got(t, p) < CAP && Math.abs(p.getY() + .7 - d.at.y) < 1.6 && Math.hypot(p.getX() - d.at.x, p.getZ() - d.at.z) < 1.2).findFirst().orElse(null);
            if (by != null) take(by, d);
            else if (d.age > 400) {
                gone(d);
                drops.remove(d);
            }
        }
    }

    // ------------------------------------------------------------ the oddity

    private static boolean harmable(ServerPlayer p) {
        return p.gameMode.isSurvival() && p.isAlive();
    }

    private static DustParticleOptions dust(int rgb, float size) {
        return new DustParticleOptions(new Vector3f((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f), size);
    }

    private void spot(Vec3 at, int fuse, int linger, boolean leaves) {
        if (at == null) return;
        Spot x = new Spot();
        x.at = at;
        x.fuse = fuse;
        x.linger = linger;
        x.leaves = leaves;
        spots.add(x);
    }

    private void trouble(MinecraftServer s, Kind k, ServerLevel level, ServerPlayer p, int age) {
        CompoundTag t = EventsSystem.tag(s, this);
        int beat = (age + p.getId() * 7) % 160;
        // These two also carry the thing, so they strike for everybody, harm or not.
        if (beat == 0 && (k.ns.equals("bone_orchard") || k.ns.equals("seventh_expedition")) && open(level, p.blockPosition())) {
            spot(around(level, p, 3, 9), 45, 0, got(t, p) < CAP);
            return;
        }
        if (!harmable(p) || !open(level, p.blockPosition()) || held) {
            still.remove(p.getUUID());
            return;
        }
        boolean steady = STEADY.contains(p.getUUID());
        switch (k.ns) {
            case "firstmark" -> {
                if (beat == 0) spot(around(level, p, 3, 8), 30, 200, false);
            }
            case "buried_sun" -> {
                if (beat == 0) spot(around(level, p, 0, 5), 40, 0, false);
            }
            case "borrowed_moon" -> {
                if (beat == 0) spot(around(level, p, 0, 6), 40, 60, false);
            }
            case "sleeping_kingdom" -> {
                Vec3 was = stood.put(p.getUUID(), p.position());
                int n = was != null && was.distanceToSqr(p.position()) < .01 && !steady && p.onGround() ? still.getOrDefault(p.getUUID(), 0) + 1 : 0;
                still.put(p.getUUID(), n);
                if (n == 80) {
                    p.displayClientMessage(Component.literal("Something tickles under your heels."), true);
                    p.playNotifySound(Sounds.get("sfx.poof"), SoundSource.WEATHER, 1, 1.4f);
                }
                if (n >= 80 && n % 8 == 0) level.sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY() + .1, p.getZ(), 6, .4, 0, .4, .01);
                if (n >= 140) {
                    still.put(p.getUUID(), 0);
                    p.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 30, 0));
                    p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 140, 0));
                }
            }
            case "false_heaven" -> {
                int n = level.getBrightness(LightLayer.BLOCK, p.blockPosition()) < 8 ? still.getOrDefault(p.getUUID(), 0) + 1 : 0;
                still.put(p.getUUID(), n);
                if (n == 200) p.displayClientMessage(Component.literal("The evening is cold away from the lamps."), true);
                if (n > 300 && n % 40 == 0) p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 0));
            }
            default -> {}
        }
    }

    /** A whistle, a second and a half, then the push. Crouching holds. */
    private void wind(ServerLevel level, List<ServerPlayer> here, int age) {
        if (held) gust = 0;
        else if (gust == 0 && age % 200 == 0) gust = 30;
        if (gust == 0) return;
        List<ServerPlayer> blown = here.stream().filter(p -> harmable(p) && !STEADY.contains(p.getUUID()) && open(level, p.blockPosition())).toList();
        if (gust % 10 == 0) blown.forEach(p -> p.playNotifySound(Sounds.get("sfx.whistle"), SoundSource.WEATHER, .9f, 1.3f));
        if (--gust == 0) for (ServerPlayer p : blown) if (!p.isShiftKeyDown() && p.onGround()) Fx.launch(p, wind.scale(.8).add(0, .25, 0));
    }

    private void strikes(MinecraftServer s, CompoundTag t, Kind k, ServerLevel level, List<ServerPlayer> here) {
        ParticleOptions warn = switch (k.ns) {
            case "buried_sun" -> ParticleTypes.FLAME;
            case "bone_orchard" -> ParticleTypes.SQUID_INK;
            case "borrowed_moon" -> ParticleTypes.BUBBLE_POP;
            case "seventh_expedition" -> ParticleTypes.ELECTRIC_SPARK;
            default -> dust(0x8040C0, 1.4f);
        };
        for (Spot x : List.copyOf(spots)) {
            int age = ++x.age;
            if (age < x.fuse && age % 5 == 1) Fx.ring(level, warn, x.at.add(0, .1, 0), 2, 20);
            if (k.ns.equals("bone_orchard") && age < x.fuse && age % 5 == 1) level.sendParticles(warn, x.at.x, x.at.y + .1, x.at.z, 10, .8, 0, .8, 0);
            if (age == x.fuse) land(k, level, x);
            if (age > x.fuse && x.linger > 0 && age % 4 == 0) {
                if (k.ns.equals("firstmark")) level.sendParticles(dust(0x8040C0, 1.6f), x.at.x, x.at.y + .1, x.at.z, 12, .9, 0, .9, 0);
                else level.sendParticles(ParticleTypes.SPLASH, x.at.x, x.at.y + .1, x.at.z, 14, .7, 0, .7, 0);
                if (!held) for (ServerPlayer p : here) if (harmable(p) && inside(p, x, 1.6)) {
                    if (k.ns.equals("firstmark")) p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
                    else if (!STEADY.contains(p.getUUID()) && !p.hasEffect(MobEffects.LEVITATION)) {
                        p.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 30, 1));
                        p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 160, 0));
                    }
                }
            }
            if (age >= x.fuse + x.linger) spots.remove(x);
        }
    }

    private static boolean inside(Entity e, Spot x, double r) {
        return Math.abs(e.getY() - x.at.y) < 2.5 && Math.hypot(e.getX() - x.at.x, e.getZ() - x.at.z) < r;
    }

    private void land(Kind k, ServerLevel level, Spot x) {
        List<ServerPlayer> hit = held ? List.of() : level.players().stream().filter(p -> harmable(p) && inside(p, x, 2)).toList();
        switch (k.ns) {
            case "buried_sun" -> {
                level.sendParticles(ParticleTypes.LAVA, x.at.x, x.at.y + .2, x.at.z, 20, .6, .1, .6, 0);
                Fx.sound(level, x.at, Sounds.get("sfx.sizzle"), 1, 1);
                for (ServerPlayer p : hit) {
                    p.igniteForSeconds(2);
                    Hooks.gauge(p, 15);
                }
            }
            case "bone_orchard" -> {
                level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, x.at.x, x.at.y + .2, x.at.z, 14, 1, .1, 1, .02);
                Fx.sound(level, x.at, Sounds.get("sfx.thud"), 2, .5f);
                Fx.shake(level, x.at, 24, .7f, 10);
                for (ServerPlayer p : hit) {
                    p.hurt(p.damageSources().magic(), Math.min(4, p.getHealth() - 1));
                    if (!STEADY.contains(p.getUUID())) Fx.launch(p, new Vec3(0, .55, 0));
                }
            }
            case "seventh_expedition" -> {
                // Drawn, not spawned: a real bolt would burn what people built.
                Fx.line(level, ParticleTypes.END_ROD, x.at, x.at.add(0, 18, 0), .5);
                for (ServerPlayer p : level.players()) if (!STEADY.contains(p.getUUID())) level.sendParticles(p, ParticleTypes.FLASH, false, x.at.x, x.at.y + 1, x.at.z, 1, 0, 0, 0, 0);
                for (ServerPlayer p : hit) p.hurt(p.damageSources().magic(), Math.min(5, p.getHealth() - 1));
            }
            default -> {}
        }
        if (x.leaves) add(level, k, x.at.add(0, .2, 0), Vec3.ZERO);
    }

    // ------------------------------------------------------------ words

    /** The first person one stands near says the line, once. */
    private static void say(CompoundTag t, Kind k, ServerPlayer p) {
        CompoundTag told = t.getCompound("told");
        if (told.getBoolean(p.getStringUUID())) return;
        var near = p.serverLevel().getEntitiesOfClass(WkNpc.class, p.getBoundingBox().inflate(8));
        if (near.isEmpty()) return;
        WkNpc who = near.getFirst();
        told.putBoolean(p.getStringUUID(), true);
        t.put("told", told);
        p.sendSystemMessage(Component.literal(who.getDisplayName().getString() + ": ").withColor(k.color).append(Component.literal(k.line).withColor(0xF0E8D8)));
    }

    @Override
    String fact(CompoundTag t) {
        return id;
    }

    @Override
    void clear(MinecraftServer s, CompoundTag t) {
        forget();
        Facts.set(s, WHICH, "none");
        Facts.set(s, PHASE, null);
    }

    @Override
    void forget() {
        for (Drop d : drops) gone(d);
        drops.clear();
        spots.clear();
        stood.clear();
        still.clear();
        gust = 0;
        held = false;
    }

    @Override
    JsonObject page(ServerPlayer p, CompoundTag t) {
        Kind k = of(t.getString("ns"));
        if (k == null) return null;
        return EventsSystem.page("weather", k.name, k.ns, k.why + " It lasts only a few minutes. What you catch can be used once.", "Effie Loud",
                EventsSystem.step("catch", "Catch one " + Stage.item(k.thing).getHoverName().getString() + ", outside in " + Hunt.world(k.ns), k.how + " Right click it to take it.", Math.min(1, got(t, p)), 1, null, k.ns));
    }

    // ------------------------------------------------------------ what the things do

    private static void uses() {
        thing("ninth_colour", p -> {
            for (LivingEntity e : p.serverLevel().getEntitiesOfClass(LivingEntity.class, new AABB(p.blockPosition()).inflate(32), e -> e != p)) e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 600));
            return "For a moment everything alive has an outline, in a colour nobody can name.";
        });
        thing("warm_flake", p -> {
            p.setTicksFrozen(0);
            p.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 3600));
            return "It melts into your hands and stays there.";
        });
        thing("lost_ribbon", p -> {
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 3600, 1));
            return "Somebody was in a hurry while they wore this. So are you.";
        });
        thing("up_feather", p -> {
            for (LivingEntity e : Blows.around(p, p.position(), 10)) {
                if (e instanceof WkMob m && m.kind().endsWith("boss")) continue;
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 4));
                e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 1));
            }
            return "You blow it off your palm. Everything bad nearby yawns.";
        });
        thing("heel_flower", p -> p.getLastDeathLocation().map(d -> {
            String world = d.dimension().location().getNamespace();
            return "The flower leans. You last fell at " + d.pos().getX() + " / " + d.pos().getY() + " / " + d.pos().getZ()
                    + (world.equals(Worldkeepers.ns(p.level())) ? "." : ", in " + Hunt.world(world.equals("minecraft") ? "firstmark" : world) + ".");
        }).orElse("The flower does not lean. You have never fallen. It seems pleased."));
        thing("dry_raindrop", p -> {
            p.addEffect(new MobEffectInstance(MobEffects.JUMP, 1800, 1));
            p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 1800));
            return "It breaks without a splash. You weigh less than your boots.";
        });
        thing("quiet_glass", p -> {
            p.addEffect(new MobEffectInstance(MobEffects.LUCK, 12000, 1));
            return "It snaps politely. Things may go your way for a while.";
        });
        thing("evening_bloom", p -> {
            p.heal(20);
            p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 400, 1));
            return "It closes, and something in you starts again.";
        });
    }

    private interface Act {
        String on(ServerPlayer p);
    }

    private static void thing(String id, Act act) {
        Hooks.use("events:" + id, (p, level, pos, s) -> {
            s.shrink(1);
            p.displayClientMessage(Component.literal(act.on(p)), true);
            Fx.sound(level, p.position(), Sounds.get("sfx.ding"), .8f, 1);
            return true;
        });
    }

    // ------------------------------------------------------------ for the tests and the cameras

    public static boolean force(MinecraftServer s, String ns) {
        EventsSystem.WEATHER.asked = ns;
        boolean on = EventsSystem.force(s, "weather");
        EventsSystem.WEATHER.asked = "";
        return on;
    }

    /** Jumps to the end of the sign, or to just before the end of the whole thing. */
    public static void hurry(MinecraftServer s, boolean end) {
        CompoundTag t = EventsSystem.tag(s, EventsSystem.WEATHER);
        t.putInt("age", end ? SIGN + t.getInt("length") - 3 : Math.max(t.getInt("age"), SIGN - 3));
    }

    /** This player's journal page, or null. */
    public static JsonObject journal(ServerPlayer p) {
        return EventsSystem.now(p.server) == EventsSystem.WEATHER ? EventsSystem.WEATHER.page(p, EventsSystem.tag(p.server, EventsSystem.WEATHER)) : null;
    }

    public static boolean heard(ServerPlayer p) {
        return EventsSystem.tag(p.server, EventsSystem.WEATHER).getCompound("told").getBoolean(p.getStringUUID());
    }

    /** This player catches what is nearest. False when there is nothing. */
    public static boolean grab(ServerPlayer p) {
        Drop d = EventsSystem.WEATHER.drops.stream().min(Comparator.comparingDouble(x -> x.at.distanceToSqr(p.position()))).orElse(null);
        if (d == null) return false;
        Stage.press(d.touch, p);
        return true;
    }
}
