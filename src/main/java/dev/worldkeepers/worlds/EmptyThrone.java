package dev.worldkeepers.worlds;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.combat.CombatSystem;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.Danger;
import dev.worldkeepers.mob.Difficulty;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.mob.WkNpc;
import dev.worldkeepers.skills.SkillSystem;
import dev.worldkeepers.story.StorySystem;
import dev.worldkeepers.ui.UiSystem;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.io.DataInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.Consumer;
import java.util.zip.GZIPInputStream;

/** The cord, the hours of work, the tricks of the rulers, the First Draft and everything after it. */
public final class EmptyThrone {
    private static final String NS = "empty_throne", TEAPOT = "teapot", MAKING = "making";

    /** A knot: who calls after keep, free, share, and who calls from a world nobody has settled. */
    private record Duty(String id, String court, String ns, int color, String power, String price, String keep, String free, String share, String stranger) {
        String caller(MinecraftServer s) {
            return switch (Facts.get(s, ns + ":resolution")) {
                case "keep" -> keep;
                case "free" -> free;
                case "share" -> share;
                default -> stranger;
            };
        }
    }

    private static final Map<String, Duty> DUTIES = new LinkedHashMap<>();
    private static final Map<String, List<String>> COURTS = new LinkedHashMap<>();

    static {
        duty("warmth", "sky", "buried_sun", 0xE07A3C, "for six seconds you and friends near you heal, and enemies near you burn", "food heals you only half as much", "Pell, at the pipe. It has gone quiet.", "Oda Brenn. A stove, on Fifth Street.", "Six children, all at once. It is their first night alone.", "Somebody called Oda is cold.");
        duty("weight", "sky", "borrowed_moon", 0x8D9299, "the enemy you look at cannot move for three seconds", "you jump lower, but you can walk up one block", "A cow, on the wrong square of grass.", "A clerk, at an empty desk. The desk is floating.", "Ster. The harbour is a hand too high.", "Somebody called Joss is drifting.");
        duty("rest", "night", "sleeping_kingdom", 0x6F7FC8, "all enemies near you stop for two seconds", "you heal only while you move", "Mabel Lamb. She has not sat down.", "Cuthbert, at breakfast. The other chair is empty.", "The ten o'clock lamp. Nobody has come to take it.", "Bram Odel, awake again.");
        duty("memory", "night", "bone_orchard", 0x9FC07F, "calls a friend to your side. Alone, you get up again once when you die", "one item in your hotbar looks like paper. It is still there: select it", "Teasel, on her crate. She has lost the end of the story.", "Candlemas. What was the ribbon for?", "Medlar. Two cups, and he cannot think why.", "Somebody has forgotten a sister.");
        duty("passage", "roads", "last_migration", 0xC9CED6, "jump to the place you look at, up to 30 blocks away", "you can only run for three seconds at a time", "Someone named Marl is tired.", "Rolf. A cart on the Reedwater road.", "Gerda. Half a line, and no lantern.", "Someone named Marl is tired.");
        duty("daring", "roads", "seventh_expedition", 0xE0A030, "for six seconds you deal double damage and take double damage", "some warnings on the floor are false: the thin grey rings", "Birdie, looking at a pear.", "Somebody called Agnes checked the letterbox.", "Six people, one ladder, no agreement.", "Somebody called Agnes checked the letterbox.");
    }

    private static void duty(String id, String court, String ns, int color, String... t) {
        DUTIES.put(id, new Duty(id, court, ns, color, t[0], t[1], t[2], t[3], t[4], t[5]));
        COURTS.computeIfAbsent(court, k -> new ArrayList<>()).add(id);
    }

    private static final Map<String, List<String>> RULERS = Map.of("sky", List.of("hanne", "edmund"), "night", List.of("ruth", "walter"), "roads", List.of("abel", "dinah"));
    private static final Map<String, String[]> HOME = Map.of(
            "hanne", new String[]{"hannes_coat", "That is my coat. ... Who is keeping the west furnace?"}, "edmund", new String[]{"returned_slip", "Returned. RETURNED. Would you hold that up again?"},
            "ruth", new String[]{"osberts_note", "He never could write small. ... Leave the first row lit."}, "walter", new String[]{"second_cup", "Medlar sets ... hm. I have lost my line."},
            "abel", new String[]{"bide_key", "Third door past the well. I know that door."}, "dinah", new String[]{"agnes_letter", "It is from Agnes. Everybody stop. EVERYBODY. I am reading."});
    static final List<String> LAMPS = List.of("buried_sun", "last_migration", "sleeping_kingdom", "bone_orchard", "borrowed_moon", "seventh_expedition", "false_heaven", "museum", "workshop", "firstmark");

    /** What one player's cord is doing. Lives as long as the server. */
    private static final class Cord {
        String ring = "", caller = "", struck = "";
        int left, total, hold, next = 400, fight, still, sprint, chosen, dark, blank = -1, struckFor, daring, warm;
        long upAgain, told;
        int credits;
        float hp = -1;
        Vec3 last = Vec3.ZERO;
        final Map<String, Integer> cool = new HashMap<>(), doubled = new HashMap<>();
        Work work;
    }

    /** An hour of somebody else's work: twelve spots, one minute. */
    private static final class Work {
        final String court;
        final BlockPos[] at = new BlockPos[12];
        final int[] trouble = new int[12];
        final List<String> names = new ArrayList<>();
        int tick, lost, done, letter;

        Work(String court) {
            this.court = court;
        }
    }

    /** A blow that is drawn on the floor before it lands. */
    private static final class Blow {
        ServerLevel level;
        UUID by;
        Vec3 at;
        double r;
        int in;
        double power;
        int color;
        Holder<MobEffect> effect;
    }


    private static final Map<UUID, Cord> CORDS = new HashMap<>();
    private static final Set<BlockPos> LIT = new HashSet<>();   // fires that go out by themselves
    private static final List<Blow> BLOWS = new ArrayList<>();
    static final List<WkMob> PAIR = new ArrayList<>();
    private static final Map<String, Long> FELL = new HashMap<>();
    /** When both rulers of a court were last seen on their feet. */
    private static final Map<String, Long> STOOD = new HashMap<>();
    private static final Set<String> STOPPED = new HashSet<>();
    static final TreeMap<Integer, Consumer<ServerLevel>> SCRIPT = new TreeMap<>();
    private static String playing = "", lastKill = NS + ":errand";
    private static int scene, stage, lonely, falls;
    /** Until this game time nobody fights between two pairs. 0: not resting. */
    private static long rest;
    private static boolean asked;

    private EmptyThrone() {}

    static void init() {
        EmptyThroneRelics.init();
        Hooks.rule(NS, new Hooks.Rule() {
            public void tick(ServerPlayer p) {
                realm(p);
                EmptyThroneExtra.tick(p);
            }

            public void second(ServerPlayer p) {
                everywhere(p);
            }

            public void enter(ServerPlayer p) {
                start(p, "take_a_number");
                cord(p).next = 400;
            }

            public void leave(ServerPlayer p) {
                Cord c = cord(p);
                finishWork(p, c, false);
                CORDS.remove(p.getUUID());
                for (String m : List.of("heart", "jump", "step", "slow", "legs", "dare", "strong")) for (var a : List.of(Attributes.MAX_HEALTH, Attributes.JUMP_STRENGTH, Attributes.STEP_HEIGHT, Attributes.MOVEMENT_SPEED, Attributes.ATTACK_DAMAGE)) mod(p, a, m, 0, false);
                if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
                Fx.tint(p, 0);
            }
        });
        SkillSystem.extra(NS, new SkillSystem.Extra() {
            public List<String> names(ServerPlayer p) {
                return knots(p).stream().map(EmptyThrone::title).toList();
            }

            public void press(ServerPlayer p, int i) {
                List<String> k = knots(p);
                if (i >= 0 && i < k.size()) power(p, k.get(i));
            }
        });
        uses();
        attacks();
        effects();
        Hooks.onSignal((p, id, n) -> {
            if (id.startsWith("kill:")) lastKill = id.substring(5);
            for (String court : COURTS.keySet()) {
                if (id.equals(NS + ":work_" + court)) startWork(p, court);
                if (id.equals(NS + ":enter_" + court)) enterCourt(p, court);
            }
        });
        Facts.onChange((server, key, old, now) -> {
            if (key.equals(NS + ":ending")) Facts.set(server, NS + ":scene", now);
        });
        CombatSystem.ANSWERS.addAll(List.of(NS + ":tiny_house*", NS + ":post_door_*", NS + ":ward_bed_awake", NS + ":plain_chair", NS + ":white_door", NS + ":three_pegs", NS + ":page_stand"));
        AttackBlockCallback.EVENT.register((player, level, hand, pos, side) -> {
            // Arrows and bolts arrive here from any distance.
            String hook = player instanceof ServerPlayer && Worldkeepers.ns(level).equals(NS) && pos.closerThan(player.blockPosition(), 7) ? leftClick(BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock()).getPath()) : "";
            if (!hook.isEmpty()) Hooks.USES.get(NS + ":" + hook).use((ServerPlayer) player, (ServerLevel) level, pos, player.getItemInHand(hand));
            return InteractionResult.PASS;
        });
        AttackEntityCallback.EVENT.register((player, level, hand, target, hit) -> {
            if (player instanceof ServerPlayer p && target instanceof WkNpc npc && npc.contentId().startsWith(NS + ":guest_") && letGo(p.serverLevel())) bar(p, "Not with a blow. Right click them, and they take a knot.", 0xEFE9DC);
            return InteractionResult.PASS;
        });
        UseEntityCallback.EVENT.register((player, level, hand, target, hit) -> {
            if (!(player instanceof ServerPlayer p) || !Worldkeepers.ns(level).equals(NS)) return InteractionResult.PASS;
            if (target instanceof WkNpc npc && letGo(p.serverLevel()) && npc.contentId().startsWith(NS + ":guest_")) return hand == net.minecraft.world.InteractionHand.MAIN_HAND ? handTo(p, npc) : InteractionResult.SUCCESS;
            if (target instanceof ServerPlayer friend && p.getItemInHand(hand).is(item("knotted_cord"))) return handTo(p, friend);
            return InteractionResult.PASS;
        });
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((e, source, amount) -> {
            if (e instanceof ServerPlayer p && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) && safe(p)) return false;
            if (e instanceof WkMob m && m.contentId().equals(NS + ":first_draft") && m.phase() == EmptyThroneExtra.LAST && m.state() != WkMob.State.KNEEL && !known(m.getServer(), "draft")) {
                if (source.getEntity() instanceof ServerPlayer p && p.tickCount % 3 == 0) Fx.popup(p.serverLevel(), m.getEyePosition(), "...", 0xEFE9DC);
                return false;
            }
            return true;
        });
        WkMob.IN_VAIN.add((m, p) -> {
            List<WkMob> pair = PAIR.stream().filter(LivingEntity::isAlive).toList();
            long now = m.level().getGameTime();
            if (!m.contentId().equals(NS + ":first_draft") || pair.isEmpty() || Math.abs(now - cord(p).told) < 60) return;
            cord(p).told = now;
            Fx.sound(m.level(), m.position(), Sounds.get("sfx.thud"), 1, .6f);
            Fx.popup(p.serverLevel(), m.getEyePosition().add(0, .7, 0), "NOT ME. THEM.", 0xEFE9DC, 1.5f);
            say(p, pair.size() > 1 ? "The Draft cannot be hurt while its two figures stand." : "The Draft cannot be hurt while the other figure stands.");
            pair.forEach(x -> x.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0, true, false)));
        });
        ServerLivingEntityEvents.AFTER_DAMAGE.register((e, source, base, taken, blocked) -> {
            if (e instanceof ServerPlayer p && cord(p).daring > 0 && taken > 0 && p.isAlive()) p.setHealth(Math.max(1, p.getHealth() - taken));
            if (source.getEntity() instanceof ServerPlayer p && e instanceof WkMob && Worldkeepers.ns(p.level()).equals(NS)) mod(p, Attributes.ATTACK_DAMAGE, "strong", 0, false);
        });
        ServerLivingEntityEvents.ALLOW_DEATH.register((e, source, amount) -> {
            if (!(e instanceof ServerPlayer p) || source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return true;
            if (caught(p)) return false;
            if (!knots(p).contains("memory")) return true;
            Cord c = cord(p);
            if (p.level().getGameTime() < c.upAgain) return true;
            c.upAgain = p.level().getGameTime() + 3600;
            p.setHealth(p.getMaxHealth() * .5f);
            p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 3));
            Fx.popup(p.serverLevel(), p.getEyePosition().add(0, .6, 0), "UP AGAIN!", 0x9FC07F, 1.4f);
            hum(p, 4);
            return false;
        });
        ServerPlayerEvents.AFTER_RESPAWN.register((old, p, alive) -> {
            boolean fight = inHall(old) && known(p.server, "third_court") && !known(p.server, "ending");
            if (!alive && (fight || Worldkeepers.ns(old.level()).equals(NS) && late(p.server))) backToChair(p);
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            if (late(server) && inHall(handler.player)) Keeper.of(handler.player).sub("after").putBoolean("hall", true);
            // Disconnect does not call leave, so a quit mid-hour would keep the court occupied.
            // This event can come from the network thread.
            server.execute(() -> {
                Cord c = CORDS.remove(handler.player.getUUID());
                if (c != null) finishWork(handler.player, c, false);
            });
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            var own = Keeper.of(handler.player).sub("after");
            if (!own.getBoolean("hall")) return;
            if (late(server)) backToChair(handler.player);
            else if (known(server, "ending")) own.putString("home", Facts.get(server, NS + ":ending"));   // it ended without them
        });
        ServerTickEvents.END_SERVER_TICK.register(EmptyThrone::server);
        ServerLifecycleEvents.SERVER_STARTED.register(s -> morning(s, s.overworld().getSharedSpawnPos()));   // stopped between the ending and the morning
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
            CORDS.clear();
            LIT.clear();
            BLOWS.clear();
            EmptyThroneExtra.forget();
            PAIR.clear();
            FELL.clear();
            STOOD.clear();
            STOPPED.clear();
            playing = "";
            scene = stage = falls = 0;
            rest = 0;
            asked = false;
        });
    }

    /** What people hit as well as click. The hook that answers, or "". */
    private static String leftClick(String block) {
        return switch (block) {
            case "plain_chair" -> "chair";
            case "white_door" -> "door";
            case "three_pegs" -> "pegs";
            case "page_stand" -> "page_stand";
            case "ward_bed_awake" -> "sleeper";
            default -> block.startsWith("tiny_house") || block.startsWith("post_door_") ? "work" : "";
        };
    }

    // --- small helpers ------------------------------------------------------------------------------------------------

    private static Cord cord(ServerPlayer p) {
        return CORDS.computeIfAbsent(p.getUUID(), k -> new Cord());
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(NS, path);
    }

    private static net.minecraft.world.item.Item item(String path) {
        return BuiltInRegistries.ITEM.get(id(path));
    }

    private static Block block(String path) {
        return BuiltInRegistries.BLOCK.get(id(path));
    }

    private static boolean is(ServerLevel l, BlockPos at, String path) {
        return l.getBlockState(at).is(block(path));
    }

    /** Swaps one block and keeps the way it faces. */
    private static void turn(ServerLevel l, BlockPos at, String path) {
        BlockState old = l.getBlockState(at), now = block(path).defaultBlockState();
        if (old.hasProperty(HorizontalDirectionalBlock.FACING) && now.hasProperty(HorizontalDirectionalBlock.FACING)) now = now.setValue(HorizontalDirectionalBlock.FACING, old.getValue(HorizontalDirectionalBlock.FACING));
        l.setBlock(at, now, 3);
    }

    static BlockPos point(MinecraftServer s, String name) {
        return WorldSystem.find(s, NS + ":" + name);
    }

    private static Vec3 mid(BlockPos at) {
        return Vec3.atBottomCenterOf(at);
    }

    /** A rule of this realm, told to each player once, the moment it matters. */
    private static void how(ServerPlayer p, String id, String title, String text) {
        var told = Keeper.of(p).sub("throne_told");
        if (told.getBoolean(id)) return;
        told.putBoolean(id, true);
        StorySystem.toast(p, "how", title, text, List.of());
    }

    private static void start(ServerPlayer p, String quest) {
        if (Facts.questState.apply(p, NS + ":" + quest).equals("new")) Hooks.run(p, List.of("start:" + NS + ":" + quest));
    }

    private static void say(ServerPlayer p, String text) {
        Hooks.run(p, List.of("say:" + text));
    }

    static void bar(ServerPlayer p, String text, int color) {
        p.displayClientMessage(Component.literal(text).withColor(color), true);
    }

    private static void hum(ServerPlayer p, int note) {
        Fx.sound(p.level(), p.position(), Sounds.get("sfx.hum_bell_" + Math.clamp(note, 1, 7)), 1, 1);
    }

    static DustParticleOptions dust(int rgb, float size) {
        return new DustParticleOptions(Vec3.fromRGB24(rgb).toVector3f(), size);
    }

    private static void mod(ServerPlayer p, Holder<Attribute> what, String name, double by, boolean on) {
        var a = p.getAttribute(what);
        if (a == null) return;
        var old = a.getModifier(id("cord_" + name));
        if (!on) {
            if (old != null) a.removeModifier(id("cord_" + name));
        } else if (old == null || old.amount() != by) {
            a.addOrUpdateTransientModifier(new AttributeModifier(id("cord_" + name), by, name.equals("heart") || name.equals("step") ? AttributeModifier.Operation.ADD_VALUE : AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    static List<ServerPlayer> players(ServerLevel l, Vec3 at, double r) {
        return l.getPlayers(p -> p.isAlive() && !p.isSpectator() && p.position().distanceTo(at) <= r);
    }

    private static List<WkMob> foes(ServerPlayer p, double r) {
        return p.serverLevel().getEntitiesOfClass(WkMob.class, p.getBoundingBox().inflate(r), m -> Hooks.mayHurt(p, m) && m.distanceTo(p) <= r && !"calm".equals(Content.str(m.json(), "mood", "")));
    }

    private static boolean known(MinecraftServer s, String fact) {
        return !Facts.get(s, NS + ":" + fact).equals(Facts.UNKNOWN);
    }

    // --- the cord -----------------------------------------------------------------------------------------------------

    private static String title(String duty) {
        return Character.toUpperCase(duty.charAt(0)) + duty.substring(1);
    }

    private static boolean ended(MinecraftServer s, String how) {
        return Facts.get(s, NS + ":ending").equals(how);
    }

    /** What hangs on this player's belt right now. */
    private static List<String> knots(ServerPlayer p) {
        List<String> out = new ArrayList<>();
        if (!Worldkeepers.ns(p.level()).equals(NS) || !Keeper.of(p).flag(NS + ":cord")) return out;
        for (Duty d : DUTIES.values()) if (Facts.get(p.server, NS + ":held_" + d.id).equals(p.getStringUUID()) && !d.id.equals(cord(p).struck)) out.add(d.id);
        out.add(MAKING);
        return out;
    }

    /** Every knot that was won belongs to somebody who is here. */
    private static void assign(ServerLevel l) {
        MinecraftServer s = l.getServer();
        if (known(s, "ending") && (!ended(s, "inherit") || known(s, "keeper"))) return;
        List<ServerPlayer> here = l.getPlayers(p -> !p.isSpectator() && Keeper.of(p).flag(NS + ":cord"));
        if (here.isEmpty()) return;
        for (Duty d : DUTIES.values()) {
            if (!known(s, "court_" + d.court)) continue;
            String who = Facts.get(s, NS + ":held_" + d.id);
            if (who.startsWith("guest_") && (letGo(l) || !playing.isEmpty() || known(s, "draft") || known(s, "loose")) || here.stream().anyMatch(p -> p.getStringUUID().equals(who))) continue;
            ServerPlayer to = here.stream().min(Comparator.comparingInt(p -> knots(p).size())).orElseThrow();
            Facts.set(s, NS + ":held_" + d.id, to.getStringUUID());
        }
    }

    private static InteractionResult handTo(ServerPlayer p, ServerPlayer friend) {
        List<String> mine = knots(p);
        String k = mine.isEmpty() ? MAKING : mine.get(cord(p).chosen % mine.size());
        if (k.equals(MAKING)) {
            bar(p, "Making stays with you. Crouch and use the cord to choose another knot.", 0xB79A5B);
        } else if (Keeper.of(friend).flag(NS + ":cord")) {
            Facts.set(p.server, NS + ":held_" + k, friend.getStringUUID());
            Fx.popup(p.serverLevel(), friend.getEyePosition().add(0, .6, 0), title(k).toUpperCase() + "!", DUTIES.get(k).color, 1.1f);
            say(friend, p.getScoreboardName() + " gives you " + title(k) + ". Power: " + DUTIES.get(k).power + ". Price: " + DUTIES.get(k).price + ".");
        }
        return InteractionResult.SUCCESS;
    }

    private static void power(ServerPlayer p, String k) {
        Cord c = cord(p);
        ServerLevel l = p.serverLevel();
        int wait = c.cool.getOrDefault(k, 0);
        if (wait > 0) {
            bar(p, title(k) + " in " + (wait / 20 + 1), 0x9C968A);
            return;
        }
        int color = DUTIES.containsKey(k) ? DUTIES.get(k).color : 0x2F5D8C, cool = 400;
        String word = title(k).toUpperCase() + "!";
        switch (k) {
            case "warmth" -> c.warm = 120;
            case "weight" -> {
                Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
                WkMob m = foes(p, 24).stream().filter(f -> f.getBoundingBox().getCenter().subtract(eye).normalize().dot(look) > .93 && p.hasLineOfSight(f)).min(Comparator.comparingDouble(f -> f.distanceToSqr(p))).orElse(null);
                if (m == null) {
                    bar(p, "Look at somebody.", 0x9C968A);
                    return;
                }
                m.stagger(60);
                m.setDeltaMovement(0, -1, 0);
                Fx.ring(l, dust(color, 1.6f), m.position().add(0, .2, 0), 1.6, 24);
                Fx.shake(l, m.position(), 16, .6f, 8);
                cool = 280;
            }
            case "rest" -> {
                foes(p, 8).forEach(m -> m.stagger(50));
                Fx.sphere(l, dust(color, 1.4f), p.position().add(0, 1, 0), 8, 160);
                cool = 500;
            }
            case "memory" -> {
                ServerPlayer friend = l.players().stream().filter(f -> f != p && f.isAlive() && !f.isSpectator()).max(Comparator.comparingDouble(f -> f.distanceToSqr(p))).orElse(null);
                if (friend == null) {
                    bar(p, "Alone, it wakes by itself: once, you get up again.", color);
                    return;
                }
                friend.teleportTo(l, p.getX(), p.getY(), p.getZ(), p.getYRot(), 0);
                friend.setHealth(friend.getMaxHealth());
                cool = 1200;
            }
            case "passage" -> {
                Vec3 eye = p.getEyePosition(), to = eye.add(p.getLookAngle().scale(30));
                HitResult hit = l.clip(new ClipContext(eye, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
                Vec3 at = hit.getLocation().subtract(p.getLookAngle().scale(.8));
                for (int i = 0; i < 4 && !l.noCollision(p, p.getBoundingBox().move(at.subtract(p.position()))); i++) at = at.add(0, i == 0 ? .6 : 1, 0);
                if (!l.noCollision(p, p.getBoundingBox().move(at.subtract(p.position())))) at = p.position();
                Fx.line(l, dust(color, 1), p.position().add(0, 1, 0), at.add(0, 1, 0), .5);
                p.teleportTo(at.x, at.y, at.z);
                p.resetFallDistance();
                cool = 160;
            }
            case "daring" -> {
                c.daring = 120;
                mod(p, Attributes.ATTACK_DAMAGE, "dare", 1, true);
                cool = 440;
            }
            default -> {
                Vec3 f = Vec3.directionFromRotation(0, p.getYRot());
                for (int i = 0; i < 9; i++) for (int s = -1; s <= 1; s++) temp(l, BlockPos.containing(p.position().add(f.scale(i)).add(-f.z * s, -.6, f.x * s)), block("chalk_line").defaultBlockState(), 200);
                word = "FINISHED!";
                cool = 500;
            }
        }
        c.cool.put(k, cool);
        Fx.popup(l, p.getEyePosition().add(0, .8, 0), word, color, 1.1f);
        hum(p, new ArrayList<>(DUTIES.keySet()).indexOf(k) + 1);
    }

    /** Chalk that goes away again. Only ever into empty air. */
    private static void temp(ServerLevel l, BlockPos at, BlockState now, int ticks) {
        EmptyThroneExtra.Chalk.of(l).draw(l, at, now, ticks);
    }

    /** Every tick in this realm: prices, dark, work. */
    private static void realm(ServerPlayer p) {
        Cord c = cord(p);
        ServerLevel l = p.serverLevel();
        List<String> k = knots(p);
        c.still = p.position().distanceToSqr(c.last) < .0009 ? c.still + 1 : 0;
        c.last = p.position();
        c.cool.replaceAll((a, v) -> v - 1);
        c.doubled.replaceAll((a, v) -> v - 1);
        if (c.fight > 0) c.fight--;
        if (c.struckFor > 0 && --c.struckFor == 0) c.struck = "";
        if (c.daring > 0 && --c.daring == 0) mod(p, Attributes.ATTACK_DAMAGE, "dare", 0, false);
        float up = p.getHealth() - c.hp;
        if (c.hp > 0 && up > 0 && up <= 1.01f && !p.hasEffect(MobEffects.REGENERATION) && c.warm == 0) {
            float keep = k.contains("rest") && c.still > 20 ? 0 : k.contains("warmth") ? twice(c, "warmth") ? 0 : .5f : 1;
            if (keep < 1) p.setHealth(c.hp + up * keep);
        }
        c.hp = p.getHealth();
        c.sprint = p.isSprinting() ? c.sprint + 1 : 0;
        if (k.contains("passage") && c.sprint == (twice(c, "passage") ? 30 : 60)) {
            mod(p, Attributes.MOVEMENT_SPEED, "legs", -.45, true);
            bar(p, "Your legs forget where they were going.", 0xC9CED6);
            Sched.in(25, () -> mod(p, Attributes.MOVEMENT_SPEED, "legs", 0, false));
        }
        if (c.warm > 0 && c.warm-- % 20 == 0) {
            Fx.ring(l, ParticleTypes.FLAME, p.position().add(0, .2, 0), 6, 40);
            for (ServerPlayer f : players(l, p.position(), 6)) f.heal(f == p ? 1 : 2);
            for (WkMob m : foes(p, 6)) {
                m.igniteForSeconds(3);
                m.hurt(l.damageSources().playerAttack(p), (float) Balance.weapon(Balance.tier(4)) * .3f);
            }
        }
        if (p.tickCount % 10 == 0) {
            if (!foes(p, 28).stream().filter(m -> m.getTarget() == p).toList().isEmpty()) c.fight = 100;
            boolean heavy = k.contains("weight");
            mod(p, Attributes.MAX_HEALTH, "heart", 2 * k.size(), !k.isEmpty());
            mod(p, Attributes.JUMP_STRENGTH, "jump", twice(c, "weight") ? -.5 : -.28, heavy);
            mod(p, Attributes.STEP_HEIGHT, "step", .45, heavy);
            if (k.contains("memory") && p.tickCount % 200 == 0 && !p.isCreative()) blank(p, c);
            if (k.contains("daring") && c.fight > 0 && p.getRandom().nextInt(16) == 0) Fx.ring(l, dust(0x6E6A62, .6f), p.position().add(p.getRandom().nextInt(5) - 2, .1, p.getRandom().nextInt(5) - 2), 2.5, 18);
            dark(p, c);
        }
        BlockPos hub = p.tickCount % 5 == 0 && p.getY() < 60 ? point(p.server, "roads_hall") : null;
        if (hub != null && p.getY() < hub.getY() - 14 && Math.hypot(p.getX() - hub.getX(), p.getZ() - hub.getZ()) < 30) {
            throughDoor(p, "THUMP!");
        }
        if (c.work != null) work(p, c);
    }

    private static boolean twice(Cord c, String duty) {
        return c.doubled.getOrDefault(duty, 0) > 0;
    }

    /** One picture in the hotbar goes white until it is picked. Only the client is told, the item stays what it is. */
    private static void blank(ServerPlayer p, Cord c) {
        if (c.blank >= 0) p.connection.send(new ClientboundContainerSetSlotPacket(-2, 0, c.blank, p.getInventory().getItem(c.blank).copy()));
        c.blank = p.getRandom().nextInt(9);
        if (c.blank == p.getInventory().selected || p.getInventory().getItem(c.blank).isEmpty()) {
            c.blank = -1;
            return;
        }
        ItemStack paper = new ItemStack(Items.PAPER);
        paper.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, Component.literal("Still here. Select it"));
        p.connection.send(new ClientboundContainerSetSlotPacket(-2, 0, c.blank, paper));
        int slot = c.blank;
        for (int t = 5; t < 200; t += 5) Sched.in(t, () -> {
            if (c.blank == slot && p.getInventory().selected == slot) {
                p.connection.send(new ClientboundContainerSetSlotPacket(-2, 0, slot, p.getInventory().getItem(slot).copy()));
                c.blank = -1;
            }
        });
    }

    /** Under a lamp that Ruth has put out, people fall asleep. */
    private static void dark(ServerPlayer p, Cord c) {
        BlockPos hall = point(p.server, "night_hall");
        if (hall == null || !hall.closerThan(p.blockPosition(), 48)) return;
        BlockPos near = null;
        for (int i = 0; i < 9; i++) {
            BlockPos at = point(p.server, "ward_lamp_" + i);
            if (at != null && (near == null || at.distSqr(p.blockPosition()) < near.distSqr(p.blockPosition()))) near = at;
        }
        boolean out = near != null && is(p.serverLevel(), near.above(6), "hall_light_out");
        c.dark = out && Math.abs(p.getY() - near.getY()) < 6 ? c.dark + 10 : 0;
        if (c.dark == 20) bar(p, "Your eyes are closing. Move with the light.", 0x6F7FC8);
        if (c.dark >= 40) {
            c.dark = 0;
            p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 50, 0));
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 4));
            Fx.popup(p.serverLevel(), p.getEyePosition().add(0, .6, 0), "zzz", 0x6F7FC8, 1.2f);
        }
    }

    // --- calls --------------------------------------------------------------------------------------------------------

    private static void ring(ServerPlayer p, String duty) {
        Cord c = cord(p);
        c.ring = duty;
        c.caller = duty.equals(TEAPOT) ? "The tea is going cold." : DUTIES.get(duty).caller(p.server);
        c.left = c.total = duty.equals(TEAPOT) ? 240 : c.fight > 0 ? 200 : 300;
        c.hold = 0;
        if (duty.equals(TEAPOT)) how(p, "teapot", "The teapot rings", "Crouch (hold Shift) and stand still for two seconds, until the ring at your feet has closed. Every knot on your cord is answered like this.");
        else how(p, "call", "A knot rings", "Somebody needs you. Crouch (hold Shift) and stand still for two seconds. Then you heal, and your next hit is stronger. If you do not answer, the price of this knot doubles for a minute.");
    }

    private static void calls(ServerPlayer p) {
        Cord c = cord(p);
        boolean here = Worldkeepers.ns(p.level()).equals(NS);
        if (c.ring.isEmpty()) {
            // The long wait for the next call began before Nora tied the knot. The teapot does not keep anybody waiting.
            if (here && c.next > 160 && p.tickCount % 20 == 0 && Facts.questState.apply(p, NS + ":take_a_number").equals("step:teapot")) c.next = 160;
            if (!here || c.work != null || !playing.isEmpty() || --c.next > 0) return;
            List<String> k = new ArrayList<>(knots(p));
            k.remove(MAKING);
            boolean pot = Facts.questState.apply(p, NS + ":take_a_number").equals("step:teapot");
            if (pot) ring(p, TEAPOT);
            else if (!k.isEmpty()) ring(p, k.get(p.getRandom().nextInt(k.size())));
            int n = k.size();
            c.next = pot ? 160 : c.fight > 0 ? letGo(p.serverLevel()) ? 100 : 1000 - 100 * n : 6000 - 600 * n;
            return;
        }
        int color = DUTIES.containsKey(c.ring) ? DUTIES.get(c.ring).color : 0xA9C4B4;
        int need = c.fight > 0 ? 28 : 40;
        if (--c.left % 20 == 0) {
            hum(p, c.ring.equals(TEAPOT) ? 7 : new ArrayList<>(DUTIES.keySet()).indexOf(c.ring) + 1);
            bar(p, (c.hold > 0 ? "Stay like that. " : title(c.ring) + " rings: crouch and stand still. ") + c.caller, color);
        }
        boolean listening = p.isShiftKeyDown() && p.getDeltaMovement().horizontalDistanceSqr() < .003;
        c.hold = listening ? c.hold + 1 : Math.max(0, c.hold - 3);
        if (p.tickCount % 4 == 0) Fx.gauge(p, 100f * c.left / c.total, title(c.ring));
        if (listening && c.hold % 6 == 0) Fx.ring(p.serverLevel(), dust(color, 1), p.position().add(0, .15, 0), 1.6 - 1.2 * c.hold / need, 14);
        if (c.hold >= need) answered(p, c, color);
        else if (c.left <= 0) {
            if (!c.ring.equals(TEAPOT)) c.doubled.put(c.ring, c.fight > 0 ? 600 : 1200);
            bar(p, c.ring.equals(TEAPOT) ? "Cold tea. Never mind. It will ring again." : "Nobody came. " + title(c.ring) + " asks double for a while.", 0xB5402F);
            p.serverLevel().sendParticles(ParticleTypes.WHITE_ASH, p.getX(), p.getY() + 3, p.getZ(), 40, 2, 1, 2, 0);
            quiet(p, c);
        }
    }

    private static void quiet(ServerPlayer p, Cord c) {
        c.ring = "";
        c.hold = 0;
        Fx.gauge(p, 0, "");
    }

    private static void answered(ServerPlayer p, Cord c, int color) {
        ServerLevel l = p.serverLevel();
        Fx.popup(l, p.getEyePosition().add(0, .7, 0), c.ring.equals(TEAPOT) ? "HOT!" : "ANSWERED", color, 1.1f);
        Fx.sound(l, p.position(), Sounds.get("sfx.hum_7"), 1, 1);
        if (c.ring.equals(TEAPOT)) Hooks.signal(p, NS + ":teapot");
        else {
            Hooks.signal(p, NS + ":answered");
            if (c.fight > 0) Hooks.signal(p, NS + ":answered_fighting");
            c.doubled.remove(c.ring);
            p.heal(3);
            mod(p, Attributes.ATTACK_DAMAGE, "strong", .6, true);
            if (!Worldkeepers.ns(p.level()).equals(NS)) Hooks.run(p, List.of("give:worldkeepers:coin*5"));
        }
        if (livery(p)) p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 4));
        for (WkMob m : foes(p, 10)) {
            if (!m.contentId().equals(NS + ":backlog")) continue;
            Fx.popup(l, m.getEyePosition(), "REPLIED!", 0xEFE9DC, 1.3f);
            m.hurt(l.damageSources().playerAttack(p), 100000);
        }
        quiet(p, c);
    }

    private static boolean livery(ServerPlayer p) {
        int n = 0;
        for (ItemStack s : p.getArmorSlots()) if (BuiltInRegistries.ITEM.getKey(s.getItem()).toString().startsWith(NS + ":livery")) n++;
        return n >= 3;
    }

    // --- once a second, in every world --------------------------------------------------------------------------------

    private static void everywhere(ServerPlayer p) {
        MinecraftServer s = p.server;
        String ns = Worldkeepers.ns(p.level()), owed = Keeper.of(p).sub("after").getString("home");
        if (!owed.isEmpty() && p.isAlive()) {
            homecoming(p, owed);
            return;
        }
        if (ns.equals(NS)) {
            start(p, "take_a_number");
            // Step flags go only to whoever was online. A later arrival still has to hold knots.
            if (known(s, "first_court") && p.isAlive() && !Keeper.of(p).flag(NS + ":cord")) {
                Keeper.of(p).flag(NS + ":cord", true);
                if (StorySystem.count(p, NS + ":knotted_cord") == 0) Hooks.run(p, List.of("give:" + NS + ":knotted_cord"));
            }
            // Basil only hands the brush out while the quest is new, and Shares does not pass that gift on.
            // Only into a free slot: with a full bag it would lie on the ground, and one more every second.
            if (p.isAlive() && p.getInventory().getFreeSlot() >= 0 && !p.containerMenu.getCarried().is(item("green_brush")) && Facts.questState.apply(p, NS + ":green_paint").equals("step:paint") && p.getInventory().countItem(item("green_brush")) == 0)
                Hooks.run(p, List.of("give:" + NS + ":green_brush"));
        }
        // A signal counts for ever, so the workshop only gives this one once somebody was sent home to look.
        if (ns.equals("workshop") && Facts.questState.apply(p, NS + ":two_chairs").equals("step:home")) {
            BlockPos stove = WorldSystem.find(s, "workshop:stove");
            if (stove == null || stove.distSqr(p.blockPosition()) < 144) Hooks.signal(p, NS + ":been_home");
        }
        if (p.tickCount % 100 < 20 && Keeper.of(p).flag(NS + ":cord") && known(s, "third_court") && Facts.get(s, "false_heaven:resolution").matches("keep|free|share|other")) {
            if (!Keeper.of(p).flag(NS + ":page")) Hooks.run(p, List.of("give:" + NS + ":page", "flag:" + NS + ":page"));
            start(p, "the_page");
            PAGE.forEach((duty, who) -> {
                if (!Facts.get(s, who[0] + ":resolution").equals(Facts.UNKNOWN)) start(p, "sign_" + duty);
            });
        }
        if (p.tickCount % 100 < 20) for (String q : List.of("nine_chairs", "both_at_once")) if (known(s, "first_court")) start(p, q);
        String how = Facts.get(s, NS + ":ending");
        if (known(s, "scene") || how.equals(Facts.UNKNOWN) || !Facts.get(s, "worldkeepers:act").equals("5")) return;
        ServerLevel l = p.serverLevel();
        var own = Keeper.of(p).sub("after");
        String was = Facts.get(s, ns + ":resolution");
        // The credits hold the player still. The first step or look around is the morning.
        boolean morning = own.contains("wake");
        if (morning) {
            int look = Objects.hash(p.blockPosition(), (int) p.getYRot(), (int) p.getXRot()), before = own.getInt("wake");
            own.putInt("wake", look);
            int n = cord(p).credits++;
            if (n == 2) UiSystem.ending(p, how);   // only here, because the journey home closes every screen
            if (n < 6 || before == look) return;
            own.remove("wake");
            cord(p).credits = 0;
        }
        if ((morning || !own.getString(ns).equals(how)) && LAMPS.contains(ns)) {
            own.putString(ns, how);
            String line = switch (how) {
                case "inherit" -> "It holds. You can feel where you are holding it.";
                case "release" -> "Green, and quiet. Somebody will come. They always do.";
                case "destroy" -> was.equals("keep") || was.equals(Facts.UNKNOWN) && !ns.equals("firstmark") ? "The light here flickers. It used to live off somebody." : "It stands by itself. A little crooked.";
                default -> "Somebody here is on the rota today. It is not you.";
            };
            Fx.title(p, Component.literal(morning ? "The next morning" : ""), Component.literal(line).withStyle(ChatFormatting.ITALIC), 20, 90, 30);
        }
        if (how.equals("release")) l.sendParticles(p, ParticleTypes.CHERRY_LEAVES, false, p.getX(), p.getY() + 5, p.getZ(), 6, 8, 2, 8, 0);
        if (how.equals("complete")) l.sendParticles(p, ParticleTypes.HAPPY_VILLAGER, false, p.getX(), p.getY() + 1, p.getZ(), 2, 6, 1, 6, 0);
        if (how.equals("destroy") && (was.equals("keep") || was.equals(Facts.UNKNOWN)) && !ns.equals("firstmark") && LAMPS.contains(ns) && p.getRandom().nextInt(45) == 0) Fx.flash(p, 0x70101018, 14);
        long day = s.overworld().getDayTime() / 24000;
        boolean due = how.equals("inherit") && p.getStringUUID().equals(Facts.get(s, NS + ":keeper")) ? day > own.getLong("call") : how.equals("complete") && day >= own.getLong("call") + 7;
        if (due && !ns.equals(NS) && cord(p).ring.isEmpty() && p.tickCount > 600) {
            own.putLong("call", day);
            ring(p, List.copyOf(DUTIES.keySet()).get(p.getRandom().nextInt(6)));
            cord(p).left = cord(p).total = 1200;
        }
    }

    /** Duty to world and signer. */
    private static final Map<String, String[]> PAGE = new LinkedHashMap<>();

    static {
        String[] t = {"warmth", "buried_sun", "Oda Brenn", "passage", "last_migration", "Gerda of Drum Hill", "rest", "sleeping_kingdom", "Mabel Lamb", "memory", "bone_orchard", "Medlar Boyce", "weight", "borrowed_moon", "Hale One", "daring", "seventh_expedition", "Tib", "renewal", "false_heaven", "Hopestill Wray", "foresight", "museum", "the Curator", "making", "workshop", "Jot"};
        for (int i = 0; i < t.length; i += 3) PAGE.put(t[i], new String[]{t[i + 1], t[i + 2]});
    }

    // --- the server's own second --------------------------------------------------------------------------------------

    private static void server(MinecraftServer s) {
        for (ServerPlayer p : s.getPlayerList().getPlayers()) if (p.isAlive() && !p.isSpectator()) calls(p);
        if (s.getTickCount() % 20 == 0) for (ServerPlayer p : s.getPlayerList().getPlayers()) relief(p);
        for (ServerLevel l : s.getAllLevels()) EmptyThroneExtra.Chalk.of(l).wipe(l);
        EmptyThroneExtra.ahead(s);
        for (Blow b : List.copyOf(BLOWS)) land(b);   // these two also in the museum, where the Draft can be met again
        BLOWS.removeIf(b -> b.in < 0);
        if (s.getTickCount() % 5 == 0) EmptyThroneExtra.night();
        ServerLevel l = Worldkeepers.level(s, NS);
        if (l == null) return;
        if (s.getTickCount() % 20 == 0 && known(s, "scene") && playing.isEmpty()) script(l, Facts.get(s, NS + ":scene"));
        play(l);
        if (l.players().isEmpty()) return;
        if (s.getTickCount() % 20 != 0) return;
        assign(l);
        for (String court : COURTS.keySet()) court(l, court);
        lisle(l);
        mend(l);
        hall(l);
    }

    /** One Lisle at a time: the one who talks, or the one who fights. */
    private static void lisle(ServerLevel l) {
        String boss = NS + ":lisle", man = NS + ":lisle_steward";
        WkMob m = MobSystem.find(l, boss);
        boolean fights = m != null && m.isAlive() && m.state() != WkMob.State.SLEEP;
        if (!fights && MobSystem.home(l.getServer(), boss) != null) MobSystem.remove(l.getServer(), boss);
        BlockPos home = WorldSystem.find(l.getServer(), "npc:" + man);
        if (fights == (MobSystem.home(l.getServer(), man) == null) || home == null) return;
        if (fights) MobSystem.remove(l.getServer(), man);
        else MobSystem.place(l, man, home);
    }

    /** Puts right what a stop of the server left half done in the courts. */
    private static void mend(ServerLevel l) {
        MinecraftServer s = l.getServer();
        for (String court : List.of("sky", "night")) {
            if (CORDS.values().stream().anyMatch(c -> c.work != null && c.work.court.equals(court))) continue;
            for (int i = 0; i < 12; i++) {
                BlockPos at = point(s, WORK.get(court)[0] + i);
                if (at != null && l.isLoaded(at) && List.of("tiny_house_cold", "tiny_house_loose", "tiny_house_lost", "ward_bed_awake").stream().anyMatch(b -> is(l, at, b))) turn(l, at, WORK.get(court)[1]);
            }
        }
        if (!awake(MobSystem.find(l, boss("ruth"))) && !awake(MobSystem.find(l, boss("walter")))) for (int i = 0; i < 9; i++) {
            BlockPos at = point(s, "ward_lamp_" + i);
            if (at != null && l.isLoaded(at) && is(l, at.above(6), "hall_light_out")) l.setBlock(at.above(6), block("hall_light").defaultBlockState(), 3);
        }
        if (!known(s, "court_sky")) for (int i = 0; i < 10; i++) {
            BlockPos at = point(s, "fire_" + i);
            if (at != null && l.isLoaded(at)) for (BlockPos q : BlockPos.betweenClosed(at.offset(-2, 0, -2), at.offset(2, 0, 2))) if (is(l, q, "lit_fire") && !LIT.contains(q)) turn(l, q, "cold_fire");
        }
    }

    private static void blow(WkMob by, Vec3 at, double r, int in, double power, int color, Holder<MobEffect> effect) {
        Blow b = new Blow();
        b.level = (ServerLevel) by.level();
        b.by = by.getUUID();
        b.at = at;
        b.r = r;
        b.in = in;
        b.power = power;
        b.color = color;
        b.effect = effect;
        BLOWS.add(b);
        Danger.ring(b.level, at, r, in, color);
    }

    private static void land(Blow b) {
        if (b.in-- > 0 || !(b.level.getEntity(b.by) instanceof WkMob m) || !m.isAlive()) return;
        b.level.sendParticles(ParticleTypes.POOF, b.at.x, b.at.y + .3, b.at.z, 12, b.r / 2, .2, b.r / 2, .02);
        Fx.sound(b.level, b.at, Sounds.get("sfx.hit_stone"), .8f, .8f);
        for (ServerPlayer p : players(b.level, b.at, b.r + 2)) {
            if (Math.hypot(p.getX() - b.at.x, p.getZ() - b.at.z) > b.r || Math.abs(p.getY() - b.at.y) > 2.5) continue;
            m.strike(p, b.power);
            if (b.effect != null) p.addEffect(new MobEffectInstance(b.effect, 50, 2));
        }
    }

    // --- the three courts ---------------------------------------------------------------------------------------------

    private static String boss(String ruler) {
        return NS + ":ruler_" + ruler;
    }

    /** Sends a boss off, also one that a rematch put there without a place of its own. */
    private static void dismiss(ServerLevel l, String id) {
        MobSystem.remove(l.getServer(), id);
        if (MobSystem.find(l, id) instanceof WkMob m) m.discard();
    }

    private static boolean awake(WkMob m) {
        return m != null && m.isAlive() && m.state() != WkMob.State.SLEEP && m.state() != WkMob.State.KNEEL;
    }

    private static void enterCourt(ServerPlayer p, String court) {
        BlockPos at = point(p.server, court + "_hall");
        if (at == null) return;
        finishWork(p, cord(p), false);
        p.teleportTo(p.serverLevel(), at.getX() + .5, at.getY(), at.getZ() + .5, 180, 0);
        ServerLevel level = p.serverLevel();
        Sched.in(12, () -> {
            if (p.serverLevel() != level || !p.isAlive() || p.hasDisconnected()) return;
            if (MobSystem.find(level, boss(RULERS.get(court).getFirst())) instanceof WkMob m) p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, m.getEyePosition());
        });
        Sched.in(30, () -> {
            List<ServerPlayer> here = players(level, at.getCenter(), 64);
            // Ringing for one who already kneels would put that one back to full health.
            if (!here.isEmpty() && RULERS.get(court).stream().noneMatch(r -> awake(MobSystem.find(level, boss(r))))) MobSystem.wake(here.contains(p) ? p : here.getFirst(), boss(RULERS.get(court).getFirst()));
        });
    }

    private static void court(ServerLevel l, String court) {
        MinecraftServer s = l.getServer();
        List<String> two = RULERS.get(court);
        WkMob a = MobSystem.find(l, boss(two.get(0))), b = MobSystem.find(l, boss(two.get(1)));
        if (awake(a) && awake(b)) STOOD.put(court, l.getGameTime());
        for (int i = 0; i < 2; i++) {
            WkMob me = i == 0 ? a : b, other = i == 0 ? b : a;
            String name = two.get(i);
            EmptyThroneExtra.wear(l, name, awake(me) ? me.phase() : -1);
            if (!awake(me)) continue;
            if ((other == null || other.state() == WkMob.State.KNEEL) && FELL.putIfAbsent(court, l.getGameTime()) == null) Facts.set(s, NS + ":fell_" + court, two.get(1 - i));
            if (STOPPED.add(name)) {
                String[] home = HOME.get(name);
                for (ServerPlayer p : players(l, me.position(), 40)) {
                    if (StorySystem.count(p, NS + ":" + home[0]) == 0) continue;
                    me.setHealth(me.getHealth() * .88f);
                    me.stagger(90);
                    me.say(home[1]);
                    say(p, home[1]);
                    break;
                }
            }
            if ((l.getServer().getTickCount() / 20 + i * 8) % 16 == 0) {   // they never ignore a call: that is the opening
                Fx.popup(l, me.getEyePosition().add(0, 1, 0), "RING!", 0xB79A5B, 1.3f);
                Fx.sound(l, me.position(), Sounds.get("sfx.hum_bell_" + (i * 3 + 2)), 1.5f, 1);
                me.stagger(90);
            }
        }
        if (!awake(a) && !awake(b)) {
            STOPPED.removeAll(two);
            boolean won = two.stream().allMatch(r -> Facts.get(s, NS + ":boss_ruler_" + r).equals("beaten"));
            if (won && !known(s, "court_" + court)) won(l, court);
            else {
                Long stood = STOOD.remove(court);
                // After a rematch only whoever did not run away or die is still in the hall.
                if (won) players(l, point(s, court + "_hall").getCenter(), 64).forEach(p -> together(p, stood));
                if (FELL.remove(court) != null && !won) Facts.set(s, NS + ":fell_" + court, null);
            }
        }
    }

    /** A court already relieved still counts for a player who beat both of its rulers and then left. */
    private static void relief(ServerPlayer p) {
        int n = 0;
        for (String court : COURTS.keySet()) {
            if (!known(p.server, "court_" + court)) continue;
            boolean fought = true;
            for (String r : RULERS.get(court)) if (Keeper.of(p).sub("bosses").getInt(boss(r)) < 1) fought = false;
            if (fought) n++;
        }
        if (n > 0) dev.worldkeepers.ui.Feats.reach(p, NS + ":three_courts", n);
        String how = Facts.get(p.server, NS + ":ending");
        if (how.equals(Facts.UNKNOWN) || known(p.server, "scene")) return;
        var own = Keeper.of(p).sub("after");
        // Credits can finish while this player is offline or already on the way home.
        if (!own.getBoolean("hall") && !own.contains("home") && !own.contains("wake")) return;
        dev.worldkeepers.ui.Feats.earn(p, NS + ":morning_after");
        if (how.equals("complete")) dev.worldkeepers.ui.Feats.earn(p, NS + ":nine_names");
    }

    /** Ten seconds, and one more look at the hall on either side. */
    private static void together(ServerPlayer p, Long stood) {
        if (stood == null || p.level().getGameTime() - stood > 240) return;
        Hooks.signal(p, NS + ":both_at_once");
        dev.worldkeepers.ui.Feats.earn(p, NS + ":both_at_once");
    }

    private static void won(ServerLevel l, String court) {
        MinecraftServer s = l.getServer();
        String first = known(s, "fell_" + court) ? Facts.get(s, NS + ":fell_" + court) : RULERS.get(court).getFirst();
        Long stood = STOOD.remove(court);
        FELL.remove(court);
        Facts.set(s, NS + ":worked_" + court, "yes");   // whoever walked in without an hour of work has won all the same
        hours(s);
        Facts.set(s, NS + ":court_" + court, first);
        for (String f : List.of("first_court", "second_court", "third_court")) {
            if (known(s, f)) continue;
            Facts.set(s, NS + ":" + f, "yes");
            break;
        }
        hours(s);
        Facts.set(s, NS + ":odd", first + "@" + s.overworld().getDayTime() / 24000);
        for (ServerPlayer p : l.players()) {
            dev.worldkeepers.ui.Feats.count(p, NS + ":three_courts", 1);
            together(p, stood);
            Keeper.of(p).flag(NS + ":cord", true);
            if (StorySystem.count(p, NS + ":knotted_cord") == 0) Hooks.run(p, List.of("give:" + NS + ":knotted_cord"));
            int t = 60;
            for (String d : COURTS.get(court)) {
                Duty duty = DUTIES.get(d);
                Sched.in(t, () -> {
                    hum(p, new ArrayList<>(DUTIES.keySet()).indexOf(d) + 1);
                    ServerPlayer holder = s.getPlayerList().getPlayers().stream().filter(o -> o.getStringUUID().equals(Facts.get(s, NS + ":held_" + d))).findFirst().orElse(p);
                    Fx.title(p, Component.literal(title(d)).withColor(duty.color), Component.literal(holder == p ? "a knot on your belt" : "a knot on the belt of " + holder.getScoreboardName()), 5, 40, 15);
                    p.sendSystemMessage(Component.literal(title(d) + ". ").withColor(duty.color).append(Component.literal("Power: " + duty.power + ". Price: " + duty.price + ".").withStyle(ChatFormatting.GRAY)));
                    if (holder == p) how(p, "knot_" + d, "Your new knot: " + title(d), "Power: " + duty.power + ".\nPrice: " + duty.price + ".");
                });
                t += 80;
            }
            Sched.in(t, () -> how(p, "cord", "Your Knotted Cord", "Hold the cord and right click: the power of the chosen knot. Crouch and right click: choose another knot. Right click a friend with it: hand the knot over. The prices only count in this realm."));
        }
        Sched.in(240, () -> RULERS.get(court).forEach(r -> dismiss(l, boss(r))));
    }

    /** For the way: whether a court is ready to be fought for, counted like the courts themselves. */
    private static void hours(MinecraftServer s) {
        long won = COURTS.keySet().stream().filter(c -> known(s, "court_" + c)).count();
        if (won < 3 && COURTS.keySet().stream().anyMatch(c -> known(s, "worked_" + c) && !known(s, "court_" + c))) Facts.set(s, NS + ":" + List.of("first_hour", "second_hour", "third_hour").get((int) won), "yes");
    }

    // --- an hour of their work ----------------------------------------------------------------------------------------

    private static final Map<String, String[]> WORK = Map.of("sky", new String[]{"house_", "tiny_house"}, "night", new String[]{"bed_", "ward_bed"}, "roads", new String[]{"post_", "post_door_0"});
    private static final List<String> STREETS = List.of("Fifth Street", "Drum Hill", "The Long Table", "Bell Street", "Medlar's gate", "Reedwater", "The Lamp House", "Sixth Street", "The ferry", "Noon", "The far end", "Wet Corner");

    private static void startWork(ServerPlayer p, String court) {
        Cord c = cord(p);
        if (c.work != null) return;
        for (ServerPlayer o : p.serverLevel().players()) if (cord(o).work != null && cord(o).work.court.equals(court)) {
            bar(p, o.getScoreboardName() + " is at it already. Lend a hand: " + task(court) + ".", 0xB79A5B);
            return;
        }
        Work w = new Work(court);
        for (int i = 0; i < 12; i++) if ((w.at[i] = point(p.server, WORK.get(court)[0] + i)) == null) return;
        w.names.addAll(STREETS);
        c.work = w;
        quiet(p, c);
        for (ServerPlayer o : crew(p.serverLevel(), w)) Fx.title(o, Component.literal("An hour of their work"), Component.literal(Character.toUpperCase(task(court).charAt(0)) + task(court).substring(1)), 5, 110, 10);
        if (court.equals("roads")) letters(p, w);
    }

    private static String task(String court) {
        return switch (court) {
            case "sky" -> "right click the houses that go cold or come loose";
            case "night" -> "right click the beds where somebody wakes";
            default -> "right click the door with the name on your letter. Five letters";
        };
    }

    /** Everybody close enough to help with it. */
    private static List<ServerPlayer> crew(ServerLevel l, Work w) {
        return players(l, mid(w.at[0]), 50);
    }

    private static void letters(ServerPlayer p, Work w) {
        Collections.shuffle(w.names);
        w.letter = p.getRandom().nextInt(12);
        crew(p.serverLevel(), w).forEach(o -> bar(o, "Letter " + (w.done + 1) + " of 5: right click the door of " + w.names.get(w.letter), 0xEFE9DC));
    }

    private static void work(ServerPlayer p, Cord c) {
        Work w = c.work;
        ServerLevel l = p.serverLevel();
        w.tick++;
        if (!p.isAlive() || w.at[0].distSqr(p.blockPosition()) > 2500) {
            finishWork(p, c, false);
            return;
        }
        Fx.gauge(p, 100 - w.tick / 12f, "until the horn");
        if (w.court.equals("roads")) {
            if (w.tick % 35 == 1) {
                for (int i = 0; i < 12; i++) Fx.popup(l, mid(w.at[i]).add(0, 2.4, 0), w.names.get(i), 0xEFE9DC, .8f);
                crew(l, w).forEach(o -> bar(o, "Letter " + (w.done + 1) + " of 5: right click the door of " + w.names.get(w.letter), 0xEFE9DC));
            }
        } else {
            if (w.tick > 110 && w.tick % 35 == 1) crew(l, w).forEach(o -> bar(o, Character.toUpperCase(task(w.court).charAt(0)) + task(w.court).substring(1) + ". Saved: " + w.done, 0xEFE9DC));
            int every = Math.max(18, 60 - w.tick / 28);
            if (w.tick % every == 0) {
                int i = p.getRandom().nextInt(12);
                if (w.trouble[i] == 0) {
                    boolean night = w.court.equals("night");
                    String to = night ? "ward_bed_awake" : p.getRandom().nextBoolean() ? "tiny_house_cold" : "tiny_house_loose";
                    turn(l, w.at[i], to);
                    w.trouble[i] = 130;
                    Fx.popup(l, mid(w.at[i]).add(0, 1.4, 0), night ? "...?" : to.endsWith("cold") ? "brr" : "CREAK", night ? 0x6F7FC8 : 0xBFE6F2, .9f);
                }
            }
            for (int i = 0; i < 12; i++) {
                if (w.trouble[i] <= 0 || --w.trouble[i] > 0) continue;
                w.lost++;
                w.trouble[i] = -1;
                turn(l, w.at[i], w.court.equals("night") ? "ward_bed" : "tiny_house_lost");
                Fx.popup(l, mid(w.at[i]).add(0, 1.4, 0), w.court.equals("night") ? "wide awake" : "gone", 0x9C968A, .9f);
            }
        }
        if (w.tick >= 1200 || w.done >= 5 && w.court.equals("roads")) finishWork(p, c, true);
    }

    private static boolean clicked(ServerPlayer p, BlockPos pos) {
        ServerLevel l = p.serverLevel();
        // Friends help with the hour of whoever began it.
        ServerPlayer worker = l.players().stream().filter(o -> cord(o).work != null && List.of(cord(o).work.at).contains(pos)).findFirst().orElse(null);
        if (worker == null) return false;
        Work w = cord(worker).work;
        for (int i = 0; i < 12; i++) {
            if (!w.at[i].equals(pos)) continue;
            if (w.court.equals("roads")) {
                boolean right = i == w.letter;
                Fx.popup(l, mid(pos).add(0, 1.6, 0), right ? "DELIVERED!" : "WRONG DOOR", right ? 0x7FA86F : 0xB5402F, 1.1f);
                if (right) w.done++;
                else {
                    BlockPos other = w.at[p.getRandom().nextInt(12)], mid = point(p.server, "work_roads");
                    Vec3 to = mid(other).lerp(mid(mid), .25);
                    p.teleportTo(to.x, other.getY(), to.z);
                }
                letters(worker, w);
            } else if (w.trouble[i] > 0) {
                w.trouble[i] = 0;
                w.done++;
                boolean night = w.court.equals("night");
                Fx.popup(l, mid(pos).add(0, 1.3, 0), night ? "TUCKED IN" : is(l, pos, "tiny_house_cold") ? "WARM!" : "HELD!", 0xFFD070, 1);
                turn(l, pos, WORK.get(w.court)[1]);
                Fx.sound(l, mid(pos), Sounds.get("sfx.pop"), 1, 1.2f);
            }
            return true;
        }
        return false;
    }

    private static void finishWork(ServerPlayer p, Cord c, boolean whole) {
        Work w = c.work;
        if (w == null) return;
        c.work = null;
        Fx.gauge(p, 0, "");
        // Whoever has just left stands in another world already.
        ServerLevel l = Worldkeepers.level(p.server, NS);
        if (l != null && !w.court.equals("roads")) for (int i = 0; i < 12; i++) if (w.trouble[i] != 0) turn(l, w.at[i], WORK.get(w.court)[1]);
        if (!whole) return;
        Facts.set(p.server, NS + ":worked_" + w.court, "yes");
        hours(p.server);
        int lost = Math.max(2, w.lost);
        for (ServerPlayer o : crew(p.serverLevel(), w)) {
            Hooks.run(o, List.of("flag:" + NS + ":hour_" + w.court, "give:" + NS + ":waiting_tea", "xp:80"));
            say(o, switch (w.court) {
                case "sky" -> "You lost " + lost + " of twelve. \"So do we,\" says Edmund. \"Every night.\"";
                case "night" -> "One of them lies awake. \"It is usually the innkeeper,\" Ruth whispers. \"He never complains.\"";
                default -> w.done + " of five. The horn goes. \"Nobody has ever done all five,\" says Abel. \"I tell everybody that.\"";
            } + " You did well. Right click one of them again when you are ready to fight.");
        }
    }

    /** In the shaft every door leads somewhere, and in a fight it leads to him. */
    private static void throughDoor(ServerPlayer p, String word) {
        WkMob abel = MobSystem.find(p.serverLevel(), boss("abel"));
        BlockPos at = point(p.server, "shaft_door_" + p.getRandom().nextInt(9));
        Vec3 to = word.equals("DOOR!") && awake(abel) ? abel.position().subtract(Vec3.directionFromRotation(0, abel.yBodyRot).scale(2)) : at == null ? p.position() : mid(at);
        p.teleportTo(to.x, to.y, to.z);
        p.resetFallDistance();
        Fx.popup(p.serverLevel(), p.getEyePosition().add(0, .5, 0), word, 0xC79A4A, 1.2f);
        Fx.sound(p.level(), p.position(), Sounds.get("sfx.knock"), 1, 1);
    }

    // --- things you can use -------------------------------------------------------------------------------------------

    private static void uses() {
        Hooks.use(NS + ":cord", (p, l, pos, stack) -> {
            List<String> k = knots(p);
            if (k.isEmpty()) bar(p, "It is only a piece of string here.", 0xD8CDB4);
            else if (p.isShiftKeyDown()) {
                String now = k.get(++cord(p).chosen % k.size());
                bar(p, title(now) + ": " + (now.equals(MAKING) ? "a bridge of chalk in front of you, for ten seconds" : DUTIES.get(now).power), now.equals(MAKING) ? 0x2F5D8C : DUTIES.get(now).color);
            } else power(p, k.get(cord(p).chosen % k.size()));
            return true;
        });
        Hooks.use(NS + ":work", (p, l, pos, stack) -> {
            if (!clicked(p, pos) && cord(p).work == null && Content.str(new JsonObject(), "", BuiltInRegistries.BLOCK.getKey(l.getBlockState(pos).getBlock()).getPath()).startsWith("post_door")) {
                BlockPos hub = point(p.server, "roads_hall");
                if (hub != null && Math.hypot(pos.getX() - hub.getX(), pos.getZ() - hub.getZ()) < 34) throughDoor(p, "DOOR!");
            }
            return true;
        });
        Hooks.use(NS + ":light_fire", (p, l, pos, stack) -> {
            if (is(l, pos, "lit_fire")) return true;
            turn(l, pos, "lit_fire");
            Fx.popup(l, mid(pos).add(0, 1.6, 0), "FWOOMP!", 0xFF9A3C);
            Fx.sound(l, mid(pos), Sounds.get("sfx.fire"), 1, 1);
            if (!known(p.server, "court_sky") && LIT.add(pos.immutable())) Sched.in(400, () -> {
                LIT.remove(pos);
                if (is(l, pos, "lit_fire")) turn(l, pos, "cold_fire");
            });
            return true;
        });
        Hooks.use(NS + ":sleeper", (p, l, pos, stack) -> {
            if (clicked(p, pos)) return true;
            WkMob ruth = MobSystem.find(l, boss("ruth"));
            boolean fight = awake(ruth) && ruth.distanceToSqr(p) < 6400;
            Fx.popup(l, mid(pos).add(0, 1.6, 0), fight ? "Hm? What time is it?" : "zzz", 0x6F7FC8, .9f);
            if (fight) {
                ruth.say("Shh. I am here. I am here.");
                ruth.stagger(90);
            }
            return true;
        });
        Hooks.use(NS + ":teapot", (p, l, pos, stack) -> {
            bar(p, cord(p).ring.equals(TEAPOT) ? "Nearly cold. Crouch and stand still." : "It is hot. For now.", 0xA9C4B4);
            return true;
        });
        Hooks.use(NS + ":dummy", (p, l, pos, stack) -> {
            say(p, List.of("\"He stops for breath after every ninth name. R.\"", "\"She looks out of the window when it gets quiet. W.\"", "\"She must walk to every fire she sees. E.\"", "\"He can go down a step. Never up. H.\"", "\"He only wants a chair. Hold it still for him. D.\"", "\"She says it before she does it. Believe her. A.\"").get(Math.floorMod(pos.hashCode(), 6)));
            return true;
        });
        Hooks.use(NS + ":petition", (p, l, pos, stack) -> {
            List<String> t = Content.strings(Content.get("collects", NS + ":petitions"), "texts");
            say(p, "\"" + t.get(Math.floorMod(pos.hashCode(), t.size())) + "\"");
            return true;
        });
        Hooks.use(NS + ":sit", (p, l, pos, stack) -> {
            var seats = Keeper.of(p).sub("seats");
            String at = String.valueOf(pos.asLong());
            Fx.popup(l, mid(pos).add(0, 1.6, 0), "AAH.", 0xC79A4A, .9f);
            if (!seats.contains(at) && seats.size() < 64) {
                seats.putBoolean(at, true);
                Hooks.signal(p, NS + ":sat");
            }
            return true;
        });
        Hooks.use(NS + ":rope", (p, l, pos, stack) -> {
            if (cord(p).cool.getOrDefault("rope", 0) > 0) return true;
            cord(p).cool.put("rope", 600);
            foes(p, 12).forEach(m -> m.stagger(120));
            Fx.popup(l, mid(pos).add(0, 1.6, 0), "QUEUE HERE, PLEASE", 0x6B2A3A, 1.1f);
            return true;
        });
        Hooks.use(NS + ":bell_pull", (p, l, pos, stack) -> {
            for (ServerPlayer o : p.server.getPlayerList().getPlayers()) if (o != p) o.sendSystemMessage(Component.literal(p.getScoreboardName() + " rings for you, at " + pos.toShortString() + "."));
            hum(p, 1);
            return true;
        });
        Hooks.use(NS + ":visitors_bell", (p, l, pos, stack) -> {
            hum(p, 5);
            for (String court : COURTS.keySet()) {
                BlockPos hall = point(p.server, court + "_hall");
                if (hall == null || !hall.closerThan(pos, 90) || !known(p.server, "court_" + court)) continue;
                say(p, "The Household's puppets take their places. The real ones sit at the side and shout advice.");
                enterCourt(p, court);
                return true;
            }
            bar(p, "It rings, politely, somewhere upstairs.", 0xB79A5B);
            return true;
        });
        Hooks.use(NS + ":paint", (p, l, pos, stack) -> {
            if (pos == null || !is(l, pos, "margin_paper")) return false;
            l.setBlock(pos, block("green_paint").defaultBlockState(), 3);
            Fx.sound(l, mid(pos), Sounds.get("sfx.chalk"), 1, 1);
            Hooks.signal(p, NS + ":painted");
            return true;
        });
        Hooks.use(NS + ":lamp_view", (p, l, pos, stack) -> {
            int best = 0;
            for (int i = 1; i < 10; i++) if (dist(p.server, "lamp_eye_" + i, pos) < dist(p.server, "lamp_eye_" + best, pos)) best = i;
            String ns = LAMPS.get(best);
            Duty d = DUTIES.values().stream().filter(x -> x.ns.equals(ns)).findFirst().orElse(null);
            say(p, d != null ? d.caller(p.server) : ns.equals("firstmark") ? "Your own front door. You left a light on." : "A desk, a lamp, somebody small carrying a chair.");
            return true;
        });
        Hooks.use(NS + ":page", (p, l, pos, stack) -> {
            p.sendSystemMessage(Component.literal("The Page").withStyle(ChatFormatting.GOLD));
            PAGE.forEach((duty, who) -> {
                String now = Facts.get(p.server, who[0] + ":resolution");
                String text = known(p.server, "signed_" + duty) ? "signed" : now.equals(Facts.UNKNOWN) ? "Finish the story of that world first." : now.equals("share") ? "Ready to sign. Go there and right click them." : "Wants one thing put right first. Your journal says what.";
                p.sendSystemMessage(Component.literal(title(duty) + ", " + who[1] + ": ").append(Component.literal(text).withStyle(known(p.server, "signed_" + duty) ? ChatFormatting.GREEN : ChatFormatting.GRAY)));
            });
            return true;
        });
        String[][] four = {{"chair", "The chair. You carry all nine. You will wear out."}, {"door", "The white door. The Hands begin again. This is final: no other ending after it."},
                {"pegs", "Three wooden pegs. Nobody carries anything for anybody."}, {"page_stand", ""}};
        for (String[] f : four) Hooks.use(NS + ":" + f[0], (p, l, pos, stack) -> {
            int n = signed(p.server);
            String how = Facts.get(p.server, NS + ":ending");
            if (!playing.isEmpty()) {
                bar(p, playing.equals("tolly") ? "Not yet. Let them finish speaking." : "It is decided. Watch.", 0xEFE9DC);
                return true;
            }
            if (f[0].equals("page_stand") && n < 9 && how.equals(Facts.UNKNOWN) && Facts.get(p.server, NS + ":draft").equals("seen")) {
                StorySystem.toast(p, "how", "The Page: " + n + " of 9 signatures", "The fourth ending needs a signature from each of the nine worlds. You can leave now, collect them and come back.\nOr choose the chair or the pegs today: nine signatures can still change those later. Only the white door is final.", List.of());
                Hooks.USES.get(NS + ":page").use(p, l, pos, stack);
                return true;
            }
            if (how.equals(Facts.UNKNOWN) && Facts.get(p.server, NS + ":draft").equals("seen")) {
                bar(p, f[0].equals("page_stand") ? "Nine worlds, nine signatures. You have " + n + "." : f[1], 0xEFE9DC);
                Hooks.run(p, List.of("vote:" + NS + ":ending"));
            } else if ((how.equals("inherit") || how.equals("destroy")) && n == 9) Facts.set(p.server, NS + ":ending", "complete");
            else if (how.equals("release") && n == 9 && f[0].equals("chair")) lay(p, pos);
            else if (how.equals("release") && n < 9) bar(p, "That is decided. The Page has " + n + " of nine names.", 0xEFE9DC);
            else if (how.equals("inherit") || how.equals("destroy")) bar(p, "The Page is still good. You have " + n + " of nine names.", 0xEFE9DC);
            else bar(p, f[0].equals("chair") ? "It is a kitchen chair, worn on one arm." : how.equals(Facts.UNKNOWN) ? "Not yet. Listen first." : "That is decided. It cannot be changed now.", 0xA67C52);
            return true;
        });
    }

    /** Nothing is left to decide after the release. The nine names still get their place. */
    private static void lay(ServerPlayer p, BlockPos seat) {
        boolean page = StorySystem.count(p, NS + ":page") > 0;
        if (!page && Facts.questState.apply(p, NS + ":the_page").equals("done")) {
            bar(p, "Nine names lie on the seat. Nobody has to sit on them.", 0xEFE9DC);
            return;
        }
        StorySystem.take(p, NS + ":page", StorySystem.count(p, NS + ":page"));
        say(p, "You lay the nine names on the empty seat. Nobody rules any more. The nine lines stay, as a promise.");
        p.serverLevel().sendParticles(ParticleTypes.END_ROD, seat.getX() + .5, seat.getY() + 1.2, seat.getZ() + .5, 40, .4, .6, .4, .03);
        for (int i = 1; i <= 7; i++) {
            int note = i;
            Sched.in(i * 7, () -> hum(p, note));
        }
        Hooks.signal(p, NS + ":laid");
    }

    private static double dist(MinecraftServer s, String point, BlockPos pos) {
        BlockPos at = point(s, point);
        return at == null ? 1e9 : at.distSqr(pos);
    }

    private static int signed(MinecraftServer s) {
        return (int) PAGE.keySet().stream().filter(d -> known(s, "signed_" + d)).count();
    }

    // --- the tricks of everybody --------------------------------------------------------------------------------------

    private interface Trick {
        boolean go(WkMob m, LivingEntity t, ServerLevel l, int tick);
    }

    private static final Map<String, Trick> TRICKS = new HashMap<>();

    private static void trick(String id, Trick run) {
        TRICKS.put(id, run);
        Hooks.attack(NS + ":" + id, (m, t, json, tick) -> t == null || run.go(m, t, (ServerLevel) m.level(), tick));
    }

    /** Somebody else's trick, beside whatever this creature is doing itself. */
    private static void play(WkMob m, String trick, int tick) {
        LivingEntity t = m.getTarget();
        if (!m.isAlive() || t == null || tick > 200 || m.state() == WkMob.State.SIT || letGo((ServerLevel) m.level())) return;
        if (!TRICKS.get(trick).go(m, t, (ServerLevel) m.level(), tick)) Sched.in(1, () -> play(m, trick, tick + 1));
    }

    private static void attacks() {
        trick("deliver", (m, t, l, tick) -> {
            if (t instanceof ServerPlayer p) {
                List<String> k = new ArrayList<>(knots(p));
                k.remove(MAKING);
                if (!k.isEmpty() && cord(p).ring.isEmpty()) ring(p, k.get(p.getRandom().nextInt(k.size())));
                bar(p, "A message for you.", 0xB79A5B);
            }
            m.sit(30);
            return true;
        });
        trick("swap", (m, t, l, tick) -> {
            Vec3 a = m.position(), b = t.position();
            m.teleportTo(b.x, b.y, b.z);
            t.teleportTo(a.x, a.y, a.z);
            Fx.popup(l, a.add(0, 2, 0), "SWAP!", 0x2F5D8C, 1.2f);
            return true;
        });
        trick("read_out", (m, t, l, tick) -> {
            m.getNavigation().stop();
            if (tick == 0) players(l, m.position(), 24).forEach(p -> bar(p, "A letter sticks out. Crouch beside it and read it aloud.", 0xEFE9DC));
            for (ServerPlayer p : players(l, m.position(), 8)) {
                if (!p.isShiftKeyDown()) continue;
                List<String> all = Content.strings(Content.get("collects", NS + ":petitions"), "texts");
                say(p, "\"" + all.get(p.getRandom().nextInt(all.size())) + "\"");
                m.hurt(l.damageSources().playerAttack(p), (float) Balance.enemyHealth(4, 6));
                m.stagger(80);
                return true;
            }
            return tick > 100;
        });
        trick("put_out", (m, t, l, tick) -> {
            BlockPos fire = null;
            for (int i = 0; i < 10; i++) {
                BlockPos at = point(l.getServer(), "fire_" + i);
                if (at != null) for (BlockPos q : BlockPos.betweenClosed(at.offset(-2, 0, -2), at.offset(2, 0, 2))) if (is(l, q, "lit_fire") && (fire == null || q.distSqr(m.blockPosition()) < fire.distSqr(m.blockPosition()))) fire = q.immutable();
            }
            if (fire == null) return true;
            if (tick % 10 == 0) m.getNavigation().moveTo(fire.getX(), fire.getY(), fire.getZ(), 1.3);
            if (!fire.closerThan(m.blockPosition(), 4) && tick < 120) return false;
            turn(l, fire, "cold_fire");
            Fx.popup(l, mid(fire).add(0, 1.6, 0), "PFFT.", 0xBFE6F2);
            return true;
        });
        trick("frost_skirt", (m, t, l, tick) -> {
            if (tick % 8 == 0) {
                m.getNavigation().moveTo(t, 1.25);
                blow(m, m.position(), 2.8, 18, .8, 0xBFE6F2, MobEffects.MOVEMENT_SLOWDOWN);
            }
            return tick > 90;
        });
        trick("plumb", (m, t, l, tick) -> {
            if (tick % 24 == 0) {
                Vec3 at = t.position();
                Fx.line(l, dust(0xEFE9DC, 1), at, at.add(0, 18, 0), .5);
                blow(m, at, 2.4, 38, 1.3, 0xC98A4A, null);
                Sched.in(38, () -> Fx.shake(l, at, 20, .8f, 8));
            }
            return tick >= m.phase() * 24;
        });
        trick("crack", (m, t, l, tick) -> {
            Vec3 d = t.position().subtract(m.position()).multiply(1, 0, 1).normalize();
            for (int i = 1; i <= 8; i++) blow(m, m.position().add(d.scale(i * 2.2)), 1.7, 16 + i * 3, 1, 0xC98A4A, null);
            Sched.in(50, () -> {
                if (!awake(m)) return;
                Fx.popup(l, m.getEyePosition(), "SUNK!", 0xC98A4A, 1.4f);
                m.stagger(150);
            });
            return true;
        });
        trick("rounds", (m, t, l, tick) -> {
            if (tick % 10 != 0) return false;
            int i = tick / 10;
            BlockPos at = i > 8 ? null : point(l.getServer(), "ward_lamp_" + i);
            if (at == null) return true;
            BlockPos lamp = at.above(6);
            if (is(l, lamp, "hall_light")) {
                l.setBlock(lamp, block("hall_light_out").defaultBlockState(), 3);
                Fx.sound(l, mid(lamp), Sounds.get("sfx.click"), 1.5f, 1);
                Sched.in(130, () -> l.setBlock(lamp, block("hall_light").defaultBlockState(), 3));
            }
            return false;
        });
        trick("tuck", (m, t, l, tick) -> {
            boolean alongX = Math.abs(m.getX() - t.getX()) >= Math.abs(m.getZ() - t.getZ());
            for (int i = -3; i <= 3; i++) blow(m, t.position().add(alongX ? i * 3.6 : 0, 0, alongX ? 0 : i * 3.6), 1.9, 28, .9, 0xE8E4D8, MobEffects.MOVEMENT_SLOWDOWN);
            return true;
        });
        trick("called", (m, t, l, tick) -> {
            outlines(m, l, 1);
            return true;
        });
        trick("ninth", (m, t, l, tick) -> {
            Fx.popup(l, m.getEyePosition(), "(breathes in)", 0x7FA86F, 1.2f);
            m.stagger(90);
            return true;
        });
        trick("skipped", (m, t, l, tick) -> {
            Vec3 d = t.position().subtract(m.position()).multiply(1, 0, 1).normalize();
            for (int i = -3; i <= 3; i++) blow(m, t.position().add(-d.z * i * 3, 0, d.x * i * 3), 1.7, 26, 1, 0x2F5D8C, null);
            return true;
        });
        trick("your_name", (m, t, l, tick) -> {
            if (tick == 0) m.say(t.getName().getString() + ". ... " + t.getName().getString() + "?");
            if (t instanceof ServerPlayer p && tick % 15 == 0) bar(p, "He reads your name. Say \"here\": crouch.", 0xB5402F);
            if (t.isShiftKeyDown() && tick > 5) {
                Fx.popup(l, t.getEyePosition().add(0, .6, 0), "HERE!", 0x7FA86F, 1.5f);
                m.say("Here? ... Somebody said here.");
                m.stagger(150);
                return true;
            }
            if (tick < 45) return false;
            Fx.launch(t, m.position().subtract(t.position()).multiply(.16, 0, .16).add(0, .35, 0));
            m.strike(t, .8);
            return true;
        });
        trick("chair", (m, t, l, tick) -> {
            int i = Math.floorMod(m.getUUID().hashCode() + m.tickCount / 400, 3);
            BlockPos chair = point(l.getServer(), "shaft_chair_" + i);
            if (chair == null) return true;
            if (tick == 0) {
                Fx.popup(l, mid(chair).add(0, 1.8, 0), "A CHAIR!", 0xC79A4A, 1.4f);
                players(l, m.position(), 40).forEach(p -> bar(p, "He is walking to a chair. Stand beside it and hold it still.", 0xC79A4A));
            }
            if (tick % 10 == 0) m.getNavigation().moveTo(chair.getX(), chair.getY(), chair.getZ(), 1);
            Fx.ring(l, dust(0xC79A4A, 1), mid(chair).add(0, .2, 0), 2, 6);
            if (!chair.closerThan(m.blockPosition(), 3) && tick < 160) return false;
            List<ServerPlayer> hold = players(l, mid(chair), 3.2);
            if (hold.isEmpty() || tick >= 160) {
                Fx.popup(l, mid(chair).add(0, 1.8, 0), "IT SLIDES AWAY", 0x9C968A);
                return true;
            }
            WkMob dinah = MobSystem.find(l, boss("dinah"));
            Fx.popup(l, m.getEyePosition().add(0, .5, 0), "HE SITS.", 0xFFD070, 1.8f);
            m.say("Oh. ... Oh, that is what it is like.");
            if (awake(dinah)) {
                dinah.say("HA! Abel! You are SITTING!");
                dinah.stagger(150);
                m.stagger(150);
            } else m.finish(hold.getFirst());
            return true;
        });
        trick("door_punch", (m, t, l, tick) -> {
            BlockPos door = null;
            for (int i = 0; i < 9; i++) {
                BlockPos at = point(l.getServer(), "shaft_door_" + i);
                if (at != null && (door == null || at.distSqr(t.blockPosition()) < door.distSqr(t.blockPosition()))) door = at;
            }
            if (door == null) return true;
            if (tick < 24) {
                if (tick % 6 == 0) Fx.popup(l, mid(door).add(0, 2, 0), "KNOCK", 0xE0A030, 1.1f);
                return false;
            }
            if (tick == 24) {
                m.teleportTo(door.getX() + .5, door.getY(), door.getZ() + .5);
                Fx.popup(l, m.getEyePosition(), "AGAIN!", 0xE0A030, 1.4f);
            }
            Fx.launch(m, t.position().subtract(m.position()).normalize().scale(1.1).add(0, .12, 0));
            if (m.distanceTo(t) < 3 && m.strike(t, 1.1)) {
                Fx.launch(t, t.position().subtract(m.position()).normalize().scale(.9).add(0, .4, 0));
                return true;
            }
            return tick > 44;
        });
        trick("snapped_line", (m, t, l, tick) -> {
            Vec3 d = t.position().subtract(m.position()).multiply(1, 0, 1).normalize(), side = new Vec3(-d.z, 0, d.x), at = t.position().add(d.scale(1.5));
            Fx.line(l, dust(0x2F5D8C, 1.4f), at.add(side.scale(-8)).add(0, .2, 0), at.add(side.scale(8)).add(0, .2, 0), .4);
            Sched.in(22, () -> {
                for (int i = -16; i <= 16; i++) for (int y = 0; y < 3; y++) {
                    BlockPos b = BlockPos.containing(at.add(side.scale(i * .5)).add(0, y + .1, 0));
                    if (l.getEntitiesOfClass(LivingEntity.class, new AABB(b)).isEmpty()) temp(l, b, block("chalk_line").defaultBlockState(), 110);
                }
                Fx.sound(l, at, Sounds.get("sfx.string"), 1.5f, 1);
            });
            return true;
        });
        trick("your_measure", (m, t, l, tick) -> {
            Fx.sphere(l, dust(0xF4F1E8, 1), t.position().add(0, 1, 0), 1, 30);
            blow(m, t.position(), 3.6, 34, 1.2, 0xF4F1E8, null);
            return true;
        });
        trick("everyone", (m, t, l, tick) -> everyone(m, l, tick));
        trick("quote", (m, t, l, tick) -> {
            EmptyThroneExtra.quote(m, t, l);
            return true;
        });
        trick("two_at_once", (m, t, l, tick) -> {
            Figure a = FIGURES[m.getRandom().nextInt(2) * 5], b = FIGURES[new int[]{1, 3, 4}[m.getRandom().nextInt(3)]];   // circles, and something that keeps you from leaving them
            Fx.popup(l, m.getEyePosition().add(0, .8, 0), a.tell + " " + b.tell, 0xFF9A3C, 1.5f);
            play(m, a.trick, 0);
            play(m, b.trick, 0);
            return true;
        });
        trick("chair_calls", (m, t, l, tick) -> {
            Vec3 chair = Worldkeepers.ns(l).equals(NS) ? mid(point(l.getServer(), "the_chair").north(2)) : m.position();
            for (ServerPlayer p : players(l, chair, 32)) {
                if (tick == 0) bar(p, "The chair calls. Crouch to stay where you are", 0xE8C878);
                Vec3 d = chair.subtract(p.position()).multiply(1, 0, 1);
                if (tick % 4 == 0) Fx.line(l, dust(0xE8C878, 1), p.position().add(0, .3, 0), p.position().add(0, .3, 0).add(d.scale(Math.min(1, 3 / Math.max(.1, d.length())))), .5);
                if (d.length() < 2.2) {
                    m.strike(p, .9);
                    Fx.launch(p, d.normalize().scale(-1.1).add(0, .45, 0));
                    Fx.popup(l, p.getEyePosition(), "NOT YOU EITHER", 0xE8C878, 1.3f);
                } else if (!p.isShiftKeyDown() && p.onGround()) Fx.push(p, d.normalize().scale(.1));
            }
            return tick > 60;
        });
        trick("oops", (m, t, l, tick) -> {
            for (int i = 0; i < 4; i++) blow(m, t.position().add(m.getRandom().nextInt(9) - 4, 0, m.getRandom().nextInt(9) - 4), 1.8, 24 + i * 6, .8, 0x7A5A9A, null);
            return true;
        });
        trick("correction", (m, t, l, tick) -> {
            for (ServerPlayer p : players(l, m.position(), 45)) {
                List<String> k = knots(p);
                k.remove(MAKING);
                if (k.isEmpty()) continue;
                Cord c = cord(p);
                c.struck = k.get(p.getRandom().nextInt(k.size()));
                c.struckFor = 200;
                Fx.popup(l, p.getEyePosition().add(0, .6, 0), title(c.struck).toUpperCase() + " CROSSED OUT", 0xB5402F, 1.1f);
            }
            return true;
        });
        trick("hammer", (m, t, l, tick) -> {
            for (int i = 0; i < 3; i++) blow(m, t.position().add(i == 0 ? 0 : m.getRandom().nextInt(13) - 6, 0, i == 0 ? 0 : m.getRandom().nextInt(13) - 6), 2.6, 28 + i * 8, 1, 0xFF9A3C, null);
            return true;
        });
        trick("rainfall", (m, t, l, tick) -> {
            l.sendParticles(ParticleTypes.FALLING_WATER, t.getX(), t.getY() + 6, t.getZ(), 40, 6, 1, 6, 0);
            for (ServerPlayer p : players(l, m.position(), 30)) if (tick % 10 == 0 && BLOWS.stream().noneMatch(b -> b.color == 0xFF9A3C && b.at.distanceTo(p.position()) < b.r + 2)) p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 2));
            return tick > 70;
        });
        trick("cold_hand", (m, t, l, tick) -> {
            if (tick % 6 == 0) m.getNavigation().moveTo(t, 1.5);
            if (m.distanceTo(t) < 3) {
                boolean rattle = PAIR.stream().anyMatch(b -> b != m && b.isAlive() && b.contentId().endsWith("draft_boy") && b.distanceTo(t) < 8);
                if (rattle) Fx.popup(l, t.getEyePosition(), "RATTLE!", 0xEFE9DC);
                else {
                    m.strike(t, .7);
                    t.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0));
                    t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 4));
                }
                return true;
            }
            return tick > 60;
        });
        trick("tip_out", (m, t, l, tick) -> {
            outlines(m, l, 1);
            return true;
        });
        trick("carpet", (m, t, l, tick) -> {
            Vec3 d = Vec3.directionFromRotation(0, m.yBodyRot);
            for (ServerPlayer p : players(l, m.position(), 30)) if (p.onGround()) Fx.push(p, d.scale(.09));
            if (tick % 5 == 0) for (int i = -4; i <= 4; i++) Fx.line(l, dust(0xC98A4A, 1), t.position().add(-d.z * i * 2, .1, d.x * i * 2), t.position().add(-d.z * i * 2, .1, d.x * i * 2).add(d.scale(2)), .5);
            return tick > 45;
        });
    }

    /** Names, called: what was beaten last stands up in chalk. */
    private static void outlines(WkMob by, ServerLevel l, int n) {
        if (l.getEntitiesOfClass(WkMob.class, by.getBoundingBox().inflate(40), e -> e.contentId().equals(NS + ":called_outline")).size() > 1) return;
        for (int i = 0; i < n; i++) {
            WkMob o = MobSystem.spawn(l, NS + ":called_outline", by.blockPosition().offset(by.getRandom().nextInt(7) - 3, 0, by.getRandom().nextInt(7) - 3));
            if (o == null) continue;
            if (Content.get("mobs", lastKill) != null && "mob".equals(Content.str(Content.get("mobs", lastKill), "kind", ""))) o.look(lastKill);
            Sched.in(500, o::discard);
        }
    }

    // --- armour and accessories ---------------------------------------------------------------------------------------

    private static void effects() {
        Hooks.effect(NS + ":livery", new Hooks.Effect() {});
        Hooks.effect(NS + ":number_212", new Hooks.Effect() {
            private final Map<UUID, Vec3> at = new HashMap<>();
            private final Map<UUID, Integer> still = new HashMap<>();

            public void tick(ServerPlayer p) {
                Vec3 old = at.put(p.getUUID(), p.position());
                int n = old != null && old.distanceToSqr(p.position()) < .001 ? still.merge(p.getUUID(), 1, Integer::sum) : 0;
                if (n == 0 && still.getOrDefault(p.getUUID(), 0) < 60) still.put(p.getUUID(), 0);
                if (n == 60) bar(p, "You are next.", 0x2F5A46);
            }

            public float hit(ServerPlayer p, LivingEntity target, float damage) {
                if (still.getOrDefault(p.getUUID(), 0) < 60) return damage;
                still.put(p.getUUID(), 0);
                Fx.popup(p.serverLevel(), target.getEyePosition(), "NEXT!", 0x7FA86F, 1.3f);
                return damage * 2;
            }
        });
        Hooks.effect(NS + ":edmunds_plumb", new Hooks.Effect() {
            public void tick(ServerPlayer p) {
                boolean still = p.getDeltaMovement().horizontalDistanceSqr() < .002 && p.onGround();
                var a = p.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
                if (a == null) return;
                if (still) a.addOrUpdateTransientModifier(new AttributeModifier(id("plumb"), 1, AttributeModifier.Operation.ADD_VALUE));
                else a.removeModifier(id("plumb"));
            }
        });
        Hooks.effect(NS + ":noras_corner", new Hooks.Effect() {
            private final Map<UUID, Float> hp = new HashMap<>();

            public void tick(ServerPlayer p) {
                Float old = hp.put(p.getUUID(), p.getHealth());
                if (old == null || p.getHealth() <= old) return;
                float up = (p.getHealth() - old) / 2;
                players(p.serverLevel(), p.position(), 10).stream().filter(f -> f != p).findFirst().ifPresent(f -> f.heal(up));
            }
        });
    }

    // --- the hall in the Margin ---------------------------------------------------------------------------------------

    private static final Map<String, String> GUESTS = new LinkedHashMap<>();

    static {
        for (Duty d : DUTIES.values()) GUESTS.put("guest_" + d.id, d.ns);
        GUESTS.put("guest_renewal", "false_heaven");
        GUESTS.put("guest_jot", "workshop");
    }

    /** Everybody who walked along: one from each settled world, and Jot. */
    static List<String> guests(MinecraftServer s) {
        List<String> out = new ArrayList<>();
        GUESTS.forEach((g, ns) -> {
            if (g.equals("guest_jot") || !Facts.get(s, ns + ":resolution").equals(Facts.UNKNOWN)) out.add(g);
        });
        return out;
    }

    private static WkMob draft(ServerLevel l) {
        return MobSystem.find(l, NS + ":first_draft");
    }

    static boolean inHall(ServerPlayer p) {
        BlockPos chair = Worldkeepers.ns(p.level()).equals(NS) ? point(p.server, "the_chair") : null;
        return chair != null && p.getY() > chair.getY() - 59 && Math.hypot(p.getX() - chair.getX(), p.getZ() - chair.getZ()) < 110;   // the seat, its stair and the ground below it, not the courts around
    }

    /** From the last knot on nothing in the hall hurts anybody, and nothing anywhere while the credits run. */
    private static boolean safe(ServerPlayer p) {
        MinecraftServer s = p.server;
        if (Keeper.of(p).sub("after").contains("wake")) return true;
        if (!inHall(p)) return false;
        if (!playing.isEmpty() || known(s, "scene") || letGo(p.serverLevel())) return true;
        boolean again = known(s, "draft") && awake(draft(p.serverLevel()));   // a rematch is a real fight
        return !again && (known(s, "draft") || known(s, "loose")) && !Facts.get(s, "worldkeepers:act").equals("5");
    }

    /** In the last fight nobody dies and nothing starts over: the people who came along put you back on your feet. */
    private static boolean caught(ServerPlayer p) {
        if (!inHall(p) || known(p.server, "draft") || !awake(draft(p.serverLevel()))) return false;
        p.setHealth(p.getMaxHealth());
        p.clearFire();
        for (Holder<MobEffect> bad : List.of(MobEffects.MOVEMENT_SLOWDOWN, MobEffects.BLINDNESS, MobEffects.POISON, MobEffects.WITHER)) p.removeEffect(bad);
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 80, 4));
        toChair(p);
        Fx.popup(p.serverLevel(), p.getEyePosition().add(0, .6, 0), "UP AGAIN!", 0x9FC07F, 1.4f);
        boolean worse = falls++ < 2;   // never more often, or somebody who falls a lot would never get through
        if (worse) {
            PAIR.forEach(x -> x.heal(x.getMaxHealth() * .25f));
            EmptyThroneExtra.slip();
        }
        say(p, "Hands catch you and put you back on your feet. Nobody who came with you lets you fall here." + (worse ? " But the Draft has used the time." : ""));
        return true;
    }

    /** The Draft has let go for good, and nothing is decided, or the decision still plays. */
    private static boolean late(MinecraftServer s) {
        return (known(s, "loose") || known(s, "draft")) && (!known(s, "ending") || known(s, "scene"));
    }

    private static void backToChair(ServerPlayer p) {
        for (int t : new int[]{2, 15, 40, 70}) Sched.in(t, () -> {   // the world's own respawn journey may arrive later than the first of these
            if (p.isAlive() && !p.hasDisconnected() && !inHall(p)) toChair(p);
        });
        Sched.in(70, () -> stay(p, p.position(), 255));
    }

    /** That journey waits for its ground, on a slow computer for up to two minutes, and then drops them at the arrival. */
    private static void stay(ServerPlayer p, Vec3 was, int left) {
        Sched.in(10, () -> {
            if (left == 0 || p.hasDisconnected() || p.isRemoved()) return;
            var arrival = WorldSystem.locate(p.server, NS + ":gatehouse");
            if (p.isAlive() && arrival != null && p.level().dimension() == arrival.dimension() && p.blockPosition().closerThan(arrival.pos(), 80) && p.position().distanceTo(was) > 40) toChair(p);
            else stay(p, p.position(), left - 1);
        });
    }

    private static void toChair(ServerPlayer p) {
        ServerLevel l = Worldkeepers.level(p.server, NS);
        Vec3 v = spot(l, p.getRandom().nextInt(7) - 3, 0, 12), to = south(l);
        p.teleportTo(l, v.x, v.y, v.z, (float) Math.toDegrees(Math.atan2(to.x, -to.z)), 0);
        p.resetFallDistance();
    }

    /** The last knot: no blow counts, only letting go. */
    private static boolean letGo(ServerLevel l) {
        if (known(l.getServer(), "draft")) return false;
        WkMob d = draft(l);
        return awake(d) && d.phase() == EmptyThroneExtra.LAST;
    }

    private static void hall(ServerLevel l) {
        MinecraftServer s = l.getServer();
        BlockPos chair = point(s, "the_chair");
        if (chair == null) return;
        List<ServerPlayer> near = l.getPlayers(EmptyThrone::inHall);
        if (near.isEmpty()) return;
        lamps(l, near);
        if (!known(s, "third_court") && !known(s, "ending")) for (ServerPlayer p : near) {
            BlockPos foot = point(s, "margin_gate");
            if (foot == null || p.isCreative() || p.isSpectator() || p.getY() < chair.getY() - 3 || Math.hypot(p.getX() - chair.getX(), p.getZ() - chair.getZ()) > 36) continue;
            p.teleportTo(l, foot.getX() + .5, foot.getY(), foot.getZ() + .5, 180, -20);
            p.resetFallDistance();
            Fx.title(p, Component.literal("Not yet"), Component.literal("Three courts first. The stair has put you back where you started"), 5, 60, 15);
        }
        boolean open = !known(s, "ending") && known(s, "third_court");
        if (open || !playing.isEmpty()) {
            boolean top = known(s, "upstairs") || !playing.isEmpty(), now = !top && near.stream().anyMatch(p -> p.getY() > chair.getY() - 2 && Math.hypot(p.getX() - chair.getX(), p.getZ() - chair.getZ()) < 40);
            if (now) Facts.set(s, NS + ":upstairs", "yes");
            int i = 0;
            for (String g : guests(s)) {
                BlockPos at = top || now ? point(s, "witness_" + (i + 2)) : EmptyThroneExtra.landing(l, i);
                if (at != null && (now || MobSystem.find(l, NS + ":" + g) == null)) MobSystem.place(l, NS + ":" + g, at);
                if (!top && !now) EmptyThroneExtra.cheer(l, MobSystem.find(l, NS + ":" + g), i);
                i++;
            }
        }
        WkMob d = draft(l);
        if (d != null && d.isInvulnerable() && !awake(d)) {
            d.setInvulnerable(false);
            PAIR.forEach(WkMob::discard);
            PAIR.clear();
            stage = 0;
            rest = 0;
        }
        if (d != null && known(s, "draft") && d.state() == WkMob.State.SLEEP) {   // a rematch that was given up must not wait beside the chair
            dismiss(l, NS + ":first_draft");
            d = null;
        }
        EmptyThroneExtra.sky(l, d);
        if (open && playing.isEmpty() && d != null && !known(s, "draft")) hold(l, d);
        if (playing.isEmpty()) EmptyThroneExtra.tidy(l, awake(d) && !letGo(l));
        if (awake(d) && !letGo(l)) for (WkMob m : l.getEntitiesOfClass(WkMob.class, new AABB(chair).inflate(45), x -> x.kind().equals("mob") && !x.contentId().matches(NS + ":(draft_.*|called_outline)"))) m.sit(40);   // this fight is between the Draft and you
        if (letGo(l) || !playing.isEmpty() || known(s, "scene") || known(s, "draft") && open) {   // whatever wandered in sits down and listens
            // The six of a rematch have to fight: whoever sits cannot be hurt.
            boolean again = known(s, "draft") && open && playing.isEmpty();
            for (WkMob m : l.getEntitiesOfClass(WkMob.class, new AABB(chair).inflate(60), x -> x.kind().equals("mob"))) {
                if (again && m.contentId().matches(NS + ":(draft_.*|called_outline)")) continue;
                m.sit(40);
            }
        }
        if (letGo(l) && !known(s, "loose")) Facts.set(s, NS + ":loose", "yes");
        if (!letGo(l)) asked = false;
        else {
            d.sit(Integer.MAX_VALUE);
            if (!asked) near.forEach(p -> Fx.title(p, Component.literal("Let go"), Component.literal("Stop hitting. Right click the friends who glow, and give them your knots"), 10, 140, 20));
            asked = true;
            Set<String> holding = new HashSet<>();
            DUTIES.keySet().forEach(k -> holding.add(Facts.get(s, NS + ":held_" + k)));
            boolean all = holding.containsAll(guests(s));
            for (String g : guests(s)) if ((all || !holding.contains(g)) && MobSystem.find(l, NS + ":" + g) instanceof WkMob m) m.addEffect(new MobEffectInstance(MobEffects.GLOWING, 40, 0, true, false));
            long out = DUTIES.keySet().stream().filter(k -> !given(s, l, k)).count();
            for (ServerPlayer p : near) if (s.getTickCount() % 100 == 0) say(p, "Hitting does not help any more. Right click the friends who glow: each takes a knot from your cord. " + out + " to go.");
            if (out == 0) finale(l, near);
        }
        if (Facts.get(s, NS + ":draft").equals("held") && playing.isEmpty()) script(l, "tolly");
        if (Facts.get(s, NS + ":draft").equals("seen") && open) things(l);
    }

    /** Where the Draft gets up. In the museum there is no chair, so there it is wherever it stands. */
    private static BlockPos den(WkMob m) {
        BlockPos chair = Worldkeepers.ns(m.level()).equals(NS) ? point(m.getServer(), "the_chair") : null;
        return chair == null ? m.blockPosition() : chair.north(8);
    }

    /** Once it has come apart, the last fight never starts over from full health. */
    private static void hold(ServerLevel l, WkMob d) {
        MinecraftServer s = l.getServer();
        BlockPos den = den(d);
        if (d.phase() == EmptyThroneExtra.APART || d.phase() == EmptyThroneExtra.LAMPS) {
            gather(l, den);
            boolean close = !l.getPlayers(p -> p.isAlive() && !p.isSpectator() && Math.hypot(p.getX() - den.getX(), p.getZ() - den.getZ()) < 34 && Math.abs(p.getY() - den.getY()) < 20).isEmpty();
            // A sitting boss does not count who is there. It would vanish at the end of its time, so that never comes.
            if (!close && d.state() != WkMob.State.SIT) d.sit(Integer.MAX_VALUE);
            if (close && d.state() == WkMob.State.SIT) d.sit(0);
            return;
        }
        // Not asking whether it sleeps: it may have woken up by itself a moment ago, with full health.
        boolean loose = known(s, "loose");
        String out = loose ? "3" : Facts.get(s, NS + ":pieces");
        if (d.phase() >= EmptyThroneExtra.APART || !out.matches("[0-3]") || known(s, "draft")) return;
        List<ServerPlayer> back = players(l, mid(den), 30);
        if (back.isEmpty()) return;
        PAIR.clear();
        l.getEntitiesOfClass(WkMob.class, new AABB(den).inflate(60), x -> x.contentId().startsWith(NS + ":draft_")).forEach(WkMob::discard);
        MobSystem.wake(back.getFirst(), d.contentId());
        int pair = Integer.parseInt(out);
        stage = pair - 1;
        rest = 0;
        EmptyThroneExtra.dusk();
        for (int i = 0; i < pair * 2; i++) EmptyThroneExtra.lamp(FIGURES[i].world, true);
        d.setInvulnerable(pair < 3);
        d.setHealth(d.getMaxHealth() * (loose ? .12f : EmptyThroneExtra.left(pair)));
        if (pair == 3 && !loose) EmptyThroneExtra.lampsOut(d, den);
    }

    /** Every hit pushes the pieces outwards, and whoever follows them would leave the fight. */
    private static void gather(ServerLevel l, BlockPos den) {
        for (WkMob x : PAIR) {
            Vec3 d = x.position().subtract(mid(den)).multiply(1, 0, 1);
            if (!x.isAlive() || x.level() != l || d.length() <= 20 && Math.abs(x.getY() - den.getY()) < 8) continue;
            Vec3 to = mid(den).add(PAIR.indexOf(x) == 0 ? -6 : 6, 0, 4);
            for (double r : new double[]{6, 9, 12}) {
                Vec3 at = mid(den).add(d.normalize().scale(r));
                if (l.noCollision(x, x.getBoundingBox().move(at.subtract(x.position())))) to = at;
            }
            Fx.sphere(l, dust(0xF4F1E8, 1.4f), x.position().add(0, 1, 0), 1, 30);
            x.teleportTo(to.x, to.y, to.z);
            x.setDeltaMovement(Vec3.ZERO);
            Fx.sphere(l, dust(0xF4F1E8, 1.4f), to.add(0, 1, 0), 1, 30);
        }
    }

    /** A knot is out of your hands when somebody holds it who holds no other. */
    private static boolean given(MinecraftServer s, ServerLevel l, String duty) {
        if (!known(s, "court_" + DUTIES.get(duty).court)) return true;
        String who = Facts.get(s, NS + ":held_" + duty);
        if (who.startsWith("guest_")) return true;
        return l.players().size() > 1 && DUTIES.keySet().stream().filter(k -> Facts.get(s, NS + ":held_" + k).equals(who)).count() == 1;
    }

    private static InteractionResult handTo(ServerPlayer p, WkNpc npc) {
        MinecraftServer s = p.server;
        String g = npc.contentId().substring(NS.length() + 1);
        List<String> mine = DUTIES.keySet().stream().filter(k -> known(s, "court_" + DUTIES.get(k).court) && Facts.get(s, NS + ":held_" + k).equals(p.getStringUUID())).toList();
        // Or a friend who has gone away with several knots would keep everybody here for ever.
        if (mine.isEmpty()) mine = DUTIES.keySet().stream().filter(k -> !given(s, p.serverLevel(), k)).toList();
        if (mine.isEmpty()) return InteractionResult.SUCCESS;
        Set<String> holding = new HashSet<>();
        DUTIES.keySet().forEach(k -> holding.add(Facts.get(s, NS + ":held_" + k)));
        if (holding.contains(g) && !holding.containsAll(guests(s))) {
            npc.say("I have one. Ask somebody with free hands.");
            return InteractionResult.SUCCESS;
        }
        String own = g.substring(6), k = mine.contains(own) ? own : mine.getFirst();
        Facts.set(s, NS + ":held_" + k, g);
        cord(p).struck = "";
        quiet(p, cord(p));
        npc.say(switch (g) {
            case "guest_warmth" -> "Give it here. Oh! It is only warm.";
            case "guest_passage" -> "One more in the line. Good.";
            case "guest_rest" -> "I will take this one. You go and sit.";
            case "guest_memory" -> "I have a cup for it.";
            case "guest_weight" -> "That is lighter than the form says.";
            case "guest_daring" -> "What if I drop it? ... I will not drop it.";
            case "guest_renewal" -> "I have held smaller things than this.";
            default -> "(Jot takes it in both hands, and does not rub it out)";
        });
        Fx.popup(p.serverLevel(), npc.getEyePosition().add(0, .6, 0), title(k).toUpperCase(), DUTIES.get(k).color, 1.3f);
        Fx.line(p.serverLevel(), dust(DUTIES.get(k).color, 1.2f), p.position().add(0, 1, 0), npc.position().add(0, 1, 0), .3);
        hum(p, new ArrayList<>(DUTIES.keySet()).indexOf(k) + 1);
        return InteractionResult.SUCCESS;
    }

    /** Who is in it, in pairs: whose world, and which trick goes over to the other one when this one falls. */
    private record Figure(String id, String world, String trick, String tell) {}

    private static final Figure[] FIGURES = {new Figure("draft_smith", "buried_sun", "hammer", "CLANG!"), new Figure("draft_rain", "borrowed_moon", "rainfall", "POURING!"), new Figure("draft_nurse", "sleeping_kingdom", "cold_hand", "HUSH NOW."),
            new Figure("draft_boy", "bone_orchard", "tip_out", "RATTLE RATTLE"), new Figure("draft_walker", "last_migration", "carpet", "WALK ON!"), new Figure("draft_youth", "seventh_expedition", "oops", "OOPS!")};
    private static final String[] BETWEEN = {"Drink this. It is only tea. It has helped with worse.", "Sit down for a moment. No, not there. Never there.", "Four lamps left. Those we can reach. You keep it busy."};

    /** She comes apart into the people the worlds remember, two at a time. */
    private static boolean everyone(WkMob m, ServerLevel l, int tick) {
        m.getNavigation().stop();
        if (tick % 10 == 0) l.sendParticles(ParticleTypes.WHITE_ASH, m.getX(), m.getY() + 1.5, m.getZ(), 20, .6, 1, .6, 0);
        BlockPos den = den(m);
        for (WkMob x : List.copyOf(PAIR)) if (!x.isAlive()) {
            PAIR.remove(x);
            for (Figure f : FIGURES) if (x.contentId().equals(NS + ":" + f.id)) EmptyThroneExtra.back(l, den, f.world);
        }
        gather(l, den);
        if (players(l, m.position(), 60).isEmpty()) return true;
        if (tick % 1200 == 1199) PAIR.forEach(x -> Worldkeepers.LOG.info("First Draft: {} still up, {} % {} {}, {} from the middle, {} from a player, attack {}", x.contentId(), (int) (100 * x.getHealth() / x.getMaxHealth()), x.state(), x.isInvulnerable(), (int) x.position().distanceTo(mid(den)), (int) players(l, m.position(), 60).getFirst().distanceTo(x), x.getTarget()));
        if (PAIR.size() == 1 && stage >= 0 && stage < 3 && tick % 130 == 60) {
            WkMob one = PAIR.getFirst();
            Figure gone = FIGURES[stage * 2].id.equals(one.contentId().substring(NS.length() + 1)) ? FIGURES[stage * 2 + 1] : FIGURES[stage * 2];
            Fx.popup(l, one.getEyePosition().add(0, .7, 0), gone.tell, 0xEFE9DC, 1.5f);
            Sched.in(24, () -> play(one, gone.trick, 0));
        }
        if (!PAIR.isEmpty()) return false;
        long now = l.getGameTime();
        if (m.isInvulnerable() && rest == 0 && stage >= 0) {
            rest = now + 110;
            l.getEntitiesOfClass(WkMob.class, new AABB(den).inflate(50), x -> x.contentId().equals(NS + ":called_outline")).forEach(x -> x.sit(10));
            Fx.popup(l, m.getEyePosition(), "TWO KNOTS", 0xB79A5B, 1.6f);
            String line = BETWEEN[Math.min(stage, 2)];
            List<String> with = guests(l.getServer());
            if (MobSystem.find(l, NS + ":" + with.get(stage % with.size())) instanceof WkNpc n) n.say(line);
            for (ServerPlayer p : players(l, m.position(), 60)) {
                say(p, line);
                Sched.in(50, () -> p.heal(p.getMaxHealth() * .2f));
            }
        }
        if (now < rest) return false;
        Worldkeepers.LOG.info("First Draft: pair {} ends after {} s, {} falls", stage, m.tickCount / 20, falls);
        rest = falls = 0;
        if (m.isInvulnerable()) {
            stage++;
            m.setHealth(m.getMaxHealth() * EmptyThroneExtra.left(stage));
        } else {
            stage = 0;
            EmptyThroneExtra.dusk();
        }
        if (Worldkeepers.ns(l).equals(NS) && !known(l.getServer(), "draft") && !known(l.getServer(), "ending")) Facts.set(l.getServer(), NS + ":pieces", String.valueOf(Math.min(stage, 3)));
        EmptyThroneExtra.redraw(l, Math.min(stage, 3));
        if (stage >= 3) {
            m.setInvulnerable(false);
            EmptyThroneExtra.lampsOut(m, den);
            return true;
        }
        m.setInvulnerable(true);
        for (int i = 0; i < 2; i++) {
            WkMob f = MobSystem.spawn(l, NS + ":" + FIGURES[stage * 2 + i].id, den.offset(i == 0 ? -6 : 6, 0, 4));
            if (f == null) continue;
            String ns = FIGURES[stage * 2 + i].world;
            boolean met = !Facts.get(l.getServer(), ns + ":resolution").equals(Facts.UNKNOWN);
            if (!met) f.look(NS + ":draft_faceless");
            else GUESTS.forEach((g, w) -> {
                if (w.equals(ns) && MobSystem.find(l, NS + ":" + g) instanceof WkNpc n) n.say(switch (ns) {
                    case "buried_sun" -> "The hammer! Get out of the circles!";
                    case "borrowed_moon" -> "Puddles. Stand in the warm rings, they dry.";
                    case "sleeping_kingdom" -> "Do not let her put a hand on you!";
                    case "bone_orchard" -> "Stay by the barrow. The rattle keeps you awake!";
                    case "last_migration" -> "The floor walks. Walk with it!";
                    default -> "Duck! He does not know what it does either!";
                });
            });
            // Two at once are too much for somebody who asked for Gentle, and this is the end of the story.
            if (Difficulty.of(l.getServer()) == Difficulty.GENTLE) f.fierce *= .6;
            PAIR.add(f);
            Fx.sphere(l, dust(0xF4F1E8, 1.4f), f.position().add(0, 1.5, 0), 1.6, 50);
        }
        return PAIR.isEmpty();
    }

    /** The ten lamps along the walk, in the version the world's own choice asks for. One per second. */
    private static void lamps(ServerLevel l, List<ServerPlayer> near) {
        MinecraftServer s = l.getServer();
        for (int i = 0; i < LAMPS.size(); i++) {
            BlockPos at = point(s, "walk_lamp_" + i), globe = point(s, "sky_lamp_" + i);
            String ns = LAMPS.get(i), now = Facts.get(s, ns.equals("firstmark") ? "overworld:road" : ns + ":resolution"), was = Facts.get(s, NS + ":walk_" + i);
            if (!now.matches("keep|free|share")) now = "none";
            if (ended(s, "destroy") && playing.isEmpty()) now = "gone";
            if (at == null || globe == null || was.equals(now) || !l.isLoaded(at) || !l.isLoaded(globe)) continue;
            l.setBlock(at, (switch (now) {
                case "gone" -> net.minecraft.world.level.block.Blocks.AIR;
                case "keep" -> block("hall_light");
                case "free" -> net.minecraft.world.level.block.Blocks.CAMPFIRE;
                case "share" -> net.minecraft.world.level.block.Blocks.SHROOMLIGHT;
                default -> block("hall_light_out");
            }).defaultBlockState(), 3);
            if (now.equals("gone") || was.equals("gone")) place(l, NS + ":lamp_" + ns + "_" + (now.equals("gone") ? "none" : now), globe.below(11), 39, now.equals("gone"));
            Facts.set(s, NS + ":walk_" + i, now);   // last, so that a crash repeats the lamp
            return;
        }
    }

    /** Draws a building from content with its base at pos, up to a height. clear: takes it away instead. */
    static void place(ServerLevel l, String build, BlockPos pos, int height, boolean clear) {
        try (var raw = Content.build(build)) {
            if (raw == null) return;
            var in = new DataInputStream(new GZIPInputStream(raw));
            JsonObject head = JsonParser.parseString(new String(in.readNBytes(in.readInt()), StandardCharsets.UTF_8)).getAsJsonObject();
            var size = head.getAsJsonArray("size");
            var base = head.getAsJsonArray("base");
            int sx = size.get(0).getAsInt(), sy = size.get(1).getAsInt(), sz = size.get(2).getAsInt();
            List<BlockState> palette = new ArrayList<>();
            for (var e : head.getAsJsonArray("palette")) palette.add(BlockStateParser.parseForBlock(l.holderLookup(net.minecraft.core.registries.Registries.BLOCK), e.getAsString(), false).blockState());
            byte[] all = in.readAllBytes();
            for (int y = 0; y < Math.min(sy, height); y++) for (int z = 0; z < sz; z++) for (int x = 0; x < sx; x++) {
                int i = ((y * sz + z) * sx + x) * 2, v = (all[i] & 255) | (all[i + 1] & 255) << 8;
                if (v == 0) continue;
                BlockPos at = pos.offset(x - base.get(0).getAsInt(), y - base.get(1).getAsInt(), z - base.get(2).getAsInt());
                l.setBlock(at, clear ? net.minecraft.world.level.block.Blocks.AIR.defaultBlockState() : palette.get(v - 1), 2 | 16);
            }
        } catch (IOException | CommandSyntaxException e) {
            Worldkeepers.LOG.error("Lamp {}", build, e);
        }
    }

    // --- scenes -------------------------------------------------------------------------------------------------------

    private static void finale(ServerLevel l, List<ServerPlayer> near) {
        near.forEach(p -> dev.worldkeepers.ui.Feats.earn(p, NS + ":let_go"));
        WkMob d = draft(l);
        if (d != null) d.finish(near.getFirst());
        Facts.set(l.getServer(), NS + ":draft", "held");
    }

    private static void play(ServerLevel l) {
        if (playing.isEmpty()) return;
        BlockPos chair = point(l.getServer(), "the_chair");
        if (chair == null) return;
        boolean empty = l.getPlayers(p -> p.isAlive() && p.blockPosition().closerThan(chair, 120)).isEmpty();
        lonely = empty ? lonely + 1 : 0;
        // Tolly waits for somebody to come back. An ending has to end, so after half a minute the rest of it happens at once.
        if (empty && (lonely < 600 || playing.equals("tolly"))) return;
        do {
            Consumer<ServerLevel> now = SCRIPT.get(scene++);
            if (now != null) now.accept(l);
        } while (empty && scene <= SCRIPT.lastKey());
        if (scene > SCRIPT.lastKey()) playing = "";
    }

    static void at(int tick, Consumer<ServerLevel> run) {
        SCRIPT.merge(tick, run, Consumer::andThen);
    }

    /** A line somebody says out loud, for everybody in the hall. */
    private static void line(int tick, String who, String text) {
        at(tick, l -> {
            String t = text.replace("{name}", l.players().isEmpty() ? "You" : l.players().getFirst().getScoreboardName());
            if (MobSystem.find(l, NS + ":" + who) instanceof WkNpc n) n.say(t);
            l.players().forEach(p -> say(p, t));
        });
    }

    private static void notes(int tick, int every, int upTo) {
        for (int i = 1; i <= upTo; i++) {
            int n = i;
            at(tick + i * every, l -> l.players().forEach(p -> Fx.sound(l, p.position(), Sounds.get("sfx.hum_" + n), 1, 1)));
        }
    }

    private static void tint(int tick, int argb) {
        at(tick, l -> l.players().forEach(p -> Fx.tint(p, argb)));
    }

    private static void music(int tick, String name) {
        at(tick, l -> l.players().forEach(p -> Fx.music(p, name == null ? null : Sounds.get(name))));
    }

    private static void script(ServerLevel l, String name) {
        MinecraftServer s = l.getServer();
        BlockPos chair = point(s, "the_chair");
        if (chair == null) return;
        SCRIPT.clear();
        scene = lonely = 0;
        playing = name;
        if (!name.equals("tolly")) for (ServerPlayer p : l.players()) if (inHall(p)) Keeper.of(p).sub("after").putBoolean("hall", true);
        l.players().forEach(p -> quiet(p, cord(p)));
        music(0, null);
        if (name.equals("tolly")) tolly(chair);
        else {
            dismiss(l, NS + ":first_draft");   // somebody's rematch
            PAIR.forEach(WkMob::discard);
            PAIR.clear();
            for (String g : List.of("guest_tolly", "guest_inch")) if (MobSystem.find(l, NS + ":" + g) == null) MobSystem.place(l, NS + ":" + g, BlockPos.containing(spot(l, g.endsWith("inch") ? 3 : 1, 0, 3)));
            ending(l, chair, name);
            int end = SCRIPT.lastKey();
            at(end + 60, x -> after(x, name));
        }
    }

    private static void tolly(BlockPos chair) {
        for (int i = 0; i < 10; i++) at(i * 12, l -> {
            Vec3 v = spot(l, 0, 1, -6);
            l.sendParticles(ParticleTypes.WHITE_ASH, v.x, v.y, v.z, 60, 1, 1.5, 1, 0);
        });
        tint(20, 0x14101018);
        notes(110, 24, 6);
        at(290, l -> {
            BlockPos stairs = point(l.getServer(), "tolly_enters");
            MobSystem.place(l, NS + ":guest_tolly", stairs == null ? chair.south(20) : stairs);
            MobSystem.place(l, NS + ":guest_inch", (stairs == null ? chair.south(20) : stairs).east());
        });
        for (int i = 0; i < 9; i++) at(300 + i * 16, l -> {
            for (String who : List.of("guest_tolly", "guest_inch")) if (MobSystem.find(l, NS + ":" + who) instanceof WkNpc n) {
                Vec3 v = spot(l, who.endsWith("inch") ? 3 : 1, 0, 3);
                n.getNavigation().moveTo(v.x, v.y, v.z, 1);
            }
        });
        line(330, "guest_tolly", "Do not get up. ... No, I see. You could not.");
        at(450, l -> {
            MobSystem.place(l, NS + ":guest_tolly", BlockPos.containing(spot(l, 1, 0, 3)));
            MobSystem.place(l, NS + ":guest_inch", BlockPos.containing(spot(l, 3, 0, 3)));
        });
        line(460, "guest_tolly", "I had the map folded wrong. For forty years. Along the old creases there are three courts and a stair.");
        line(600, "guest_tolly", "(She takes the other end of the cord. The First Draft looks at her, and gets smaller.)");
        for (int i = 0; i < 12; i++) {
            int n = i;
            at(620 + i * 8, l -> Fx.ring(l, dust(0xF4F1E8, 1.4f), spot(l, 0, .15, -6), 4 - n * .3, 40));
        }
        at(720, l -> dismiss(l, NS + ":first_draft"));
        line(740, "guest_tolly", "Look at that. It is only a drawing. I never told it that I had got up.");
        String[][] seven = {{"warmth", "Hanne said yes before I had finished asking. I should have finished asking."}, {"weight", "I told them how big a moon has to be. I didn't ask where they would get it."}, {"rest", "The night Ruth took it, I slept. I sent word that sleep was mended. I didn't check that anybody read it."},
                {"memory", "I sat in a giant's hand and asked him to hold on for an hour. I knew the roads would break. I thought they would break slowly."}, {"passage", "I took a town off the map. I thought that was the kind thing."}, {"daring", "I used to laugh when things broke."}, {MAKING, "That's my bench. You've moved the vice."}};
        for (int i = 0; i < 7; i++) {
            int t = 900 + i * 130, n = i + 1, color = DUTIES.containsKey(seven[i][0]) ? DUTIES.get(seven[i][0]).color : 0x2F5D8C;
            at(t, l -> {
                l.players().forEach(p -> hum(p, n));
                String who = n == 7 ? null : Facts.get(l.getServer(), NS + ":held_" + seven[n - 1][0]);
                WkMob g = who == null || !who.startsWith("guest_") ? null : MobSystem.find(l, NS + ":" + who);
                Vec3 from = g != null ? g.position() : l.players().isEmpty() ? mid(chair) : l.players().getFirst().position();
                Fx.line(l, dust(color, 1.3f), from.add(0, 1, 0), spot(l, 1, 1.2, 3), .3);
            });
            line(t + 14, "guest_tolly", seven[i][1]);
        }
        line(1850, "guest_tolly", "(She looks at the flowers in her buttonhole. They have roots. She looks at Inch.)");
        line(1960, "guest_tolly", "There's one left. I never gave it to anybody.");
        notes(2060, 16, 7);
        line(2200, "guest_tolly", "{name}. ... That is right, isn't it. {name}. Thank you for coming.");
        tint(2320, 0x28808080);
        at(2330, EmptyThrone::things);
        at(2340, l -> {
            for (ServerPlayer p : l.players()) {
                if (StorySystem.count(p, NS + ":page") == 0) Hooks.run(p, List.of("give:" + NS + ":page"));
                Fx.title(p, Component.literal("Four things on the floor"), Component.literal("No hurry. You may leave and come back"), 20, 80, 30);
            }
        });
        int t = 2460;
        for (String g : List.copyOf(GUESTS.keySet())) {
            int when = t += 70;
            at(when, l -> {
                if (!(MobSystem.find(l, NS + ":" + g) instanceof WkNpc n)) return;
                String how = Facts.get(l.getServer(), GUESTS.get(g) + ":resolution");
                n.say(g.equals("guest_jot") ? "(draws a chair with nobody on it)" : how.equals("keep") ? "It holds, with us. Sit, I say." : how.equals("free") ? g.equals("guest_rest") || g.equals("guest_memory") || g.equals("guest_renewal") ? "We let go. Open the door." : "We let go. Pull the pegs." : "We take turns. Sign the page.");
            });
        }
        at(t + 80, l -> {
            l.players().forEach(p -> {
                Fx.tint(p, 0);
                how(p, "four", "Four endings", "Right click one of the four things to read what it does. The chair and the pegs can still be changed later with nine signatures. The white door is final. The Page needs nine signatures: you have " + signed(l.getServer()) + ".");
            });
            Facts.set(l.getServer(), NS + ":draft", "seen");
        });
    }

    /** The other three things. The chair was always there. */
    private static void things(ServerLevel l) {
        for (String[] t : new String[][]{{"choice_door", "white_door"}, {"choice_pegs", "three_pegs"}, {"choice_page", "page_stand"}}) {
            BlockPos at = point(l.getServer(), t[0]);
            if (at == null) continue;
            if (l.getBlockState(at).isAir()) l.setBlock(at, block(t[1]).defaultBlockState(), 3);
            l.sendParticles(ParticleTypes.END_ROD, at.getX() + .5, at.getY() + 1.6, at.getZ() + .5, 2, .3, .6, .3, .01);
        }
        Vec3 seat = spot(l, 0, 1.6, -2);
        if (playing.isEmpty() && l.getServer().getTickCount() % 60 == 0) {
            Fx.popup(l, seat.add(0, 1.2, 0), "THE CHAIR", 0xFFD070, 1.2f);
            for (String[] t : new String[][]{{"choice_door", "THE WHITE DOOR"}, {"choice_pegs", "THREE PEGS"}, {"choice_page", "THE PAGE: " + signed(l.getServer()) + " OF 9"}}) if (point(l.getServer(), t[0]) instanceof BlockPos at) Fx.popup(l, mid(at).add(0, 2.6, 0), t[1], 0xFFF3CF, 1.2f);
        }
        l.sendParticles(ParticleTypes.END_ROD, seat.x, seat.y, seat.z, 2, .3, .6, .3, .01);
    }

    private static void ending(ServerLevel hall, BlockPos chair, String how) {
        Vec3 seat = spot(hall, 0, 0, -2), south = south(hall);
        float down = (float) Math.toDegrees(Math.atan2(-south.x, south.z));   // the way the chair looks
        List<String> all = new ArrayList<>(GUESTS.keySet());
        EmptyThroneExtra.stage(hall.getServer(), how);
        switch (how) {
            case "inherit" -> {
                at(1, l -> {
                    ServerPlayer keeper = l.players().stream().filter(ServerPlayer::isAlive).min(Comparator.comparingDouble(p -> p.position().distanceTo(seat))).orElse(null);
                    if (keeper == null) return;   // whoever comes home first carries it
                    Facts.set(l.getServer(), NS + ":keeper", keeper.getStringUUID());
                    keeper.teleportTo(l, seat.x, seat.y + .6, seat.z, down, -14);
                    DUTIES.keySet().forEach(k -> Facts.set(l.getServer(), NS + ":held_" + k, keeper.getStringUUID()));
                });
                music(20, "music.ending_inherit");
                line(40, "guest_tolly", "This is Renewal. It is very small. The Night Porter has brought you Foresight. He had to sign for it.");
                for (int i = 0; i < 9; i++) {
                    int n = i;
                    at(180 + i * 30, l -> {
                        l.players().forEach(p -> hum(p, n % 7 + 1));
                        Fx.ring(l, dust(0xFFD070, 1.4f), seat.add(0, .2, 0), 1 + n, 30 + n * 6);
                    });
                }
                line(470, "guest_tolly", "There. The lamps have stopped flickering. Look, somebody is sitting down to supper.");
                for (int i = 0; i < all.size(); i++) {
                    String g = all.get(i);
                    at(600 + i * 45, l -> leave(l, g));
                }
                line(1010, "guest_tolly", "I should get back. I have left the shop open.");
                line(1130, "guest_tolly", "I'm so sorry. What was your name again?");
                at(1230, l -> leave(l, "guest_tolly"));
                at(1235, l -> leave(l, "guest_inch"));
                tint(1260, 0x50101018);
                line(1290, "", "It is very quiet. Then, somewhere on your belt, something rings.");
                at(1330, l -> l.players().forEach(p -> hum(p, 1)));
            }
            case "release" -> {
                BlockPos door = BlockPos.containing(spot(hall, 0, 0, -16));
                Vec3 before = spot(hall, 1.5, 0, -10.5);
                line(20, "guest_tolly", "Nine turns. I only ever gave it eight.");
                notes(120, 14, 7);
                at(240, l -> {
                    l.players().forEach(p -> Fx.flash(p, 0xD0FFFFFF, 50));
                    Fx.shake(l, mid(chair), 80, 1.6f, 60);
                });
                music(250, "music.ending_release");
                line(290, "guest_tolly", "They have put the city down. As carefully as a cup. ... They want to know how many are coming.");
                at(410, l -> {
                    int n = 0;
                    for (String npc : Content.all("npcs").keySet()) if (l.players().stream().anyMatch(p -> Keeper.of(p).sub("met").contains(npc))) n++;
                    int many = n + 211;
                    l.players().forEach(p -> {
                        Fx.title(p, Component.literal(String.valueOf(many)), Component.literal("and a goose"), 20, 80, 30);
                        p.teleportTo(l, before.x, before.y, before.z, down + 180, -4);
                    });
                });
                List<String> crowd = List.of("Lew, from the ferry", "Oda, with the soup", "Teasel, off her crate", "a farmer with a turnip", "Mabel Lamb, asleep on her feet", "Arthur Cutts, number nine", "Bram Odel, and he is yawning", "Marta, who has locked the forge", "somebody small with a box of labels", "a man in a white coat, who asks if he may", "six people under one hat", "a cow");
                for (int i = 0; i < crowd.size(); i++) {
                    String who = crowd.get(i);
                    at(540 + i * 48, l -> {
                        BlockPos d = point(l.getServer(), "choice_door");
                        Vec3 v = d == null ? mid(door) : mid(d);
                        l.sendParticles(ParticleTypes.END_ROD, v.x, v.y + 1.2, v.z, 24, .3, .8, .3, .03);
                        Fx.popup(l, v.add(0, 2.6, 0), who, 0xFFF3CF, 1);
                    });
                }
                for (int i = 0; i < 8; i++) tint(700 + i * 70, (0x14 + i * 0x18) << 24 | 0x0A0C18);
                line(1180, "guest_tolly", "It is only getting dark. It does that. ... Mind the step.");
                at(1290, l -> l.players().forEach(p -> Fx.flash(p, 0xFFFFF6DC, 80)));
                tint(1291, 0);
                line(1330, "", "It is morning. Somebody very large is digging, very gently.");
            }
            case "destroy" -> {
                Vec3 back = spot(hall, 0, 0, -9);
                for (int i = 0; i < 3; i++) {
                    int n = i;
                    at(30 + i * 45, l -> {
                        Fx.popup(l, spot(l, n - 1, 1.5, -2), List.of("TOK.", "TOK.", "TOCK.").get(n), 0xB98A5A, 1.6f);
                        Fx.sound(l, mid(chair), Sounds.get("sfx.hit_wood"), 2, .7f + n * .1f);
                        Fx.shake(l, mid(chair), 60, .5f, 8);
                    });
                }
                at(170, l -> {
                    BlockPos p = point(l.getServer(), "the_chair");
                    for (BlockPos b : BlockPos.betweenClosed(p.offset(-4, -1, -4), p.offset(4, 1, 4))) if (is(l, b, "plain_chair")) l.setBlock(b, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
                    DUTIES.keySet().forEach(k -> Facts.set(l.getServer(), NS + ":held_" + k, null));
                });
                line(180, "guest_tolly", "It is only wood. I was so careful with it.");
                music(260, "music.ending_destroy");
                line(280, "", "Nine knots come undone, and fall on the floor, and are string.");
                at(385, l -> l.players().forEach(p -> p.teleportTo(l, back.x, back.y, back.z, down, -24)));   // everybody looks down the walk
                for (int i = 0; i < 10; i++) {
                    int n = i;
                    at(400 + i * 45, l -> {
                        MinecraftServer s = l.getServer();
                        BlockPos lamp = point(s, "walk_lamp_" + n);
                        String ns = LAMPS.get(n), was = Facts.get(s, ns + ":resolution");
                        boolean weak = !ns.equals("firstmark") && (was.equals("keep") || was.equals(Facts.UNKNOWN));
                        String title = Content.str(Content.world(ns), "name", "Home");
                        l.players().forEach(p -> {
                            hum(p, n % 7 + 1);
                            p.sendSystemMessage(Component.literal(title + (weak ? " lets go. It flickers." : " lets go. It burns.")).withStyle(weak ? ChatFormatting.GRAY : ChatFormatting.GOLD));
                        });
                        BlockPos star = point(s, "sky_lamp_" + n);
                        if (star != null && l.isLoaded(star)) {
                            l.sendParticles(weak ? ParticleTypes.LARGE_SMOKE : ParticleTypes.END_ROD, star.getX() + .5, star.getY() + .5, star.getZ() + .5, 160, 5, 5, 5, .08);
                            place(l, NS + ":lamp_" + ns + "_none", star.below(11), 39, true);
                            if (!weak) for (int k = 1; k < 30; k++) l.sendParticles(ParticleTypes.END_ROD, star.getX() + .5, star.getY() + k * 3, star.getZ() + .5, 4, .6, 1, .6, .01);
                        }
                        if (lamp != null && l.isLoaded(lamp)) l.setBlock(lamp, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
                        Facts.set(s, NS + ":walk_" + n, "gone");
                    });
                }
                line(900, "guest_tolly", "They will have to talk to each other now. I never let them.");
                line(1030, "guest_tolly", "Some of them cannot stand up alone. You know which. ... So do I.");
                notes(1130, 20, 6);
                tint(1260, 0x40101018);
            }
            default -> {
                line(20, "guest_tolly", "Read them out. All nine. Slowly, please, I would like to hear it.");
                music(120, "music.ending_complete");
                int i = 0;
                for (var e : PAGE.entrySet()) {
                    int t = 140 + i * 75, n = i++;
                    at(t, l -> {
                        String g = "guest_" + e.getKey();
                        Fx.popup(l, mid(chair).add(Math.cos(n * .7) * 5, 2.4, Math.sin(n * .7) * 5), e.getValue()[1], 0xEFE9DC, 1.2f);
                        if (MobSystem.find(l, NS + ":" + g) instanceof WkNpc npc) Fx.line(l, dust(0xFFD070, 1.4f), mid(chair).add(0, 1, 0), npc.position().add(0, 1, 0), .3);
                        l.players().forEach(p -> {
                            hum(p, n % 7 + 1);
                            bar(p, title(e.getKey()) + ": " + (e.getKey().equals("foresight") ? "Nettie Odel" : e.getValue()[1]), 0xFFD070);
                        });
                    });
                }
                line(830, "guest_tolly", "Hopestill. This one is Renewal. It is very small, and it never stops. You will know what to do.");
                line(960, "guest_tolly", "And that is a piece of string.");
                notes(1040, 14, 7);
                line(1180, "guest_weight", "Everybody has brought a chair. People forget chairs, I was told. They will not fit in here.");
                line(1300, "guest_tolly", "Then we go to yours. I believe there is a table. ... I believe I made it.");
            }
        }
    }

    private static void leave(ServerLevel l, String guest) {
        if (MobSystem.find(l, NS + ":" + guest) instanceof WkNpc n) l.sendParticles(ParticleTypes.WHITE_ASH, n.getX(), n.getY() + 1, n.getZ(), 30, .3, .8, .3, 0);
        MobSystem.remove(l.getServer(), NS + ":" + guest);
    }

    /** Credits, and then the next morning. */
    private static void after(ServerLevel l, String how) {
        MinecraftServer s = l.getServer();
        ServerLevel home = s.overworld();
        Facts.set(s, NS + ":morning", how);   // crossed off when the guests stand there
        Facts.set(s, NS + ":scene", null);
        Facts.set(s, "worldkeepers:act", "5");
        home.setDayTime((home.getDayTime() / 24000 + 1) * 24000 + 400);
        List<String> cast = new ArrayList<>(guests(s));
        cast.addAll(List.of("guest_tolly", "guest_inch"));
        cast.forEach(g -> MobSystem.remove(s, NS + ":" + g));
        List<ServerPlayer> here = new ArrayList<>();
        for (ServerPlayer p : List.copyOf(s.getPlayerList().getPlayers())) {
            if (p.level() != l && !Keeper.of(p).sub("after").getBoolean("hall")) {
                Keeper.of(p).sub("after").putInt("wake", 0);   // the credits find a friend in another world too
                continue;
            }
            dev.worldkeepers.ui.Feats.earn(p, NS + ":morning_after");
            if (how.equals("complete")) dev.worldkeepers.ui.Feats.earn(p, NS + ":nine_names");
            if (p.isAlive()) {
                homecoming(p, how);
                here.add(p);
            } else Keeper.of(p).sub("after").putString("home", how);
        }
        Sched.in(40, () -> morning(s, here.isEmpty() ? home.getSharedSpawnPos() : here.getFirst().blockPosition()));
    }

    /** The guests of the next morning, once. */
    public static void morning(MinecraftServer s, BlockPos at) {
        String how = Facts.get(s, NS + ":morning");
        if (!known(s, "morning")) return;
        ServerLevel home = s.overworld();
        List<String> cast = new ArrayList<>(List.of("guest_curator", "guest_crane", "guest_nettie"));
        if (Facts.get(s, "false_heaven:crane").equals("gone")) cast.remove("guest_crane");
        if (how.equals("complete") || how.equals("release")) cast.addAll(guests(s));
        for (int i = 0; i < cast.size(); i++) {
            double a = i * Math.PI * 2 / cast.size();
            BlockPos b = at.offset((int) Math.round(Math.cos(a) * 6), 0, (int) Math.round(Math.sin(a) * 6));
            MobSystem.place(home, NS + ":" + cast.get(i), ground(home, b));
        }
        Facts.set(s, NS + ":morning", null);
    }

    /** A spot in the hall by its own plan: the walk is south of the chair, whichever way the hall was turned. */
    private static Vec3 spot(ServerLevel l, double east, double up, double south) {
        Vec3 d = south(l);
        return mid(point(l.getServer(), "the_chair")).add(d.z * east + d.x * south, up, d.z * south - d.x * east);
    }

    private static Vec3 south(ServerLevel l) {
        BlockPos door = point(l.getServer(), "choice_door");
        return door == null ? new Vec3(0, 0, 1) : mid(point(l.getServer(), "the_chair")).subtract(mid(door)).multiply(1, 0, 1).normalize();
    }

    /** The way home, for everybody who was there. The credits follow as soon as they have arrived. */
    private static void homecoming(ServerPlayer p, String how) {
        var own = Keeper.of(p).sub("after");
        own.remove("home");
        own.remove("hall");
        if (how.equals("inherit") && !known(p.server, "keeper")) {
            Facts.set(p.server, NS + ":keeper", p.getStringUUID());
            DUTIES.keySet().forEach(k -> Facts.set(p.server, NS + ":held_" + k, p.getStringUUID()));
        }
        Fx.tint(p, 0);
        Fx.music(p, null);
        Hooks.run(p, switch (how) {
            case "release" -> List.of("give:" + NS + ":odd_seeds*9");
            case "destroy", "complete" -> List.of("give:" + NS + ":loose_string");
            default -> List.of("give:" + NS + ":gate_loaf*3");
        });
        WorldSystem.warp(p, "firstmark");
        own.putInt("wake", 0);
    }

    /** Free ground at about this height, so that nobody waits on a roof. */
    private static BlockPos ground(ServerLevel l, BlockPos at) {
        for (int d : new int[]{0, 1, -1, 2, -2, 3, -3}) {
            BlockPos b = at.above(d);
            if (open(l, b) && open(l, b.above()) && !open(l, b.below())) return b;
        }
        return l.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at);
    }

    private static boolean open(ServerLevel l, BlockPos at) {
        return l.getBlockState(at).getCollisionShape(l, at).isEmpty();
    }
}
