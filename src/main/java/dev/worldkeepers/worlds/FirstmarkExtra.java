package dev.worldkeepers.worlds;

import com.mojang.math.Transformation;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.Spawner;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.ui.Feats;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.*;
import java.util.function.IntFunction;

/** The First Mark, the look of the roads, and everything that happens on them. */
public final class FirstmarkExtra {
    private static final String TAG = "firstmark_show";
    private static final Set<UUID> SHOWN = new HashSet<>();
    private static final List<Ride> RIDES = new ArrayList<>();
    private static final List<Display.BlockDisplay> BOB = new ArrayList<>();
    private static final Map<UUID, Integer> STILL = new HashMap<>(), BELL = new HashMap<>();
    private static final Map<UUID, Double> HIGH = new HashMap<>();
    private static float swing = 3;

    private FirstmarkExtra() {}

    static void init() {
        WorldSystem.PAVERS.put("firstmark", new Paving());
        uses();
        folk();
        Turnpike.init();
        RoadLamps.init();
        // Shown things are never kept: after a crash they would hang in the air for ever.
        ServerEntityEvents.ENTITY_LOAD.register((e, level) -> {
            if (e.getTags().contains(TAG) && !SHOWN.contains(e.getUUID())) level.getServer().execute(e::discard);
        });
        // The seat is gone when they come back, so they must not be left where it was.
        net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.DISCONNECT.register((h, server) -> {
            Keeper.of(h.player).sub("firstmark_ride").putBoolean("on", false);
            RIDES.forEach(r -> {
                if (r.p != h.player) return;
                h.player.stopRiding();
                h.player.teleportTo(r.from.x, r.from.y, r.from.z);
            });
        });
        ServerTickEvents.END_SERVER_TICK.register(s -> {
            RIDES.removeIf(Ride::tick);
            Turnpike.tick(s);
            Run.tick(s);
            Life.tick(s);
            if (s.getTickCount() % 10 == 0) bob(s);
        });
        net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.JOIN.register((h, sender, server) -> {
            CompoundTag ride = Keeper.of(h.player).sub("firstmark_ride");
            if (!ride.getBoolean("on")) return;
            ride.putBoolean("on", false);
            if (h.player.level() != server.overworld()) return;
            h.player.stopRiding();
            h.player.teleportTo(ride.getDouble("x"), ride.getDouble("y"), ride.getDouble("z"));
            h.player.resetFallDistance();
        });
    }

    static void forget() {
        RIDES.clear();
        BOB.clear();
        SHOWN.clear();
        STILL.clear();
        BELL.clear();
        HIGH.clear();
        swing = 3;
        camp = 0;
        Turnpike.forget();
        Run.ON.clear();
        Life.forget();
    }

    /** Every tick for everybody in the Overworld. */
    static void tick(ServerPlayer p) {
        if (p.onGround() || p.isPassenger() || p.getAbilities().flying || p.isFallFlying() || p.hasEffect(MobEffects.SLOW_FALLING)) HIGH.remove(p.getUUID());
        else if (p.isInWater()) {
            Double from = HIGH.remove(p.getUUID());
            Vec3 pool = from == null || from - p.getY() < 60 ? null : Firstmark.at(p.server, "pool");
            if (pool != null && pool.distanceTo(p.position()) < 14) {
                Fx.popup(p.serverLevel(), p.position().add(0, 2, 0), "SPLOOSH!", 0x6AA0FF, 2.4f);
                p.serverLevel().sendParticles(ParticleTypes.SPLASH, p.getX(), p.getY() + 1, p.getZ(), 200, 2, 1, 2, .4);
                Feats.earn(p, "firstmark:leap");
            }
        } else HIGH.merge(p.getUUID(), p.getY(), Math::max);
        if (p.tickCount % 20 != 0) return;
        hearts(p);
        String on = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(p.level().getBlockState(p.getOnPos()).getBlock()).toString();
        boolean king = on.equals("firstmark:kings_square"), plinth = on.equals("firstmark:plinth");
        int still = king || plinth ? STILL.merge(p.getUUID(), 1, Integer::sum) : 0;
        if (still == 0) STILL.remove(p.getUUID());
        if (king && still == 10) {
            Fx.popup(p.serverLevel(), p.position().add(0, 2.4, 0), "CHECKMATE", 0xE8E0C8, 1.6f);
            Feats.earn(p, "firstmark:checkmate");
        }
        if (plinth && still == 5) {
            Fx.popup(p.serverLevel(), p.position().add(0, 2.6, 0), "VISITOR. PRESENT DAY.", 0xF6F2EA, 1.4f);
            Fx.sound(p.serverLevel(), p.position(), Sounds.get("sfx.stamp"), 1, 1);
            Firstmark.tell(p, "Very lifelike. A small card has appeared at your feet, with your name on it, spelled wrong.");
            Feats.earn(p, "firstmark:exhibit");
        }
        Vec3 top = Firstmark.at(p.server, "mark_top");
        if (top != null && top.distanceTo(p.position()) < 14) Feats.earn(p, "firstmark:mark_top");
    }

    // --- the plumb line under the First Mark ------------------------------------------------------------------------
    /** The next swings are wide. */
    static void swing() {
        swing = 16;
    }

    private static void bob(MinecraftServer s) {
        Vec3 hook = Firstmark.at(s, "plumb");
        ServerLevel level = s.overworld();
        boolean seen = hook != null && level.isLoaded(BlockPos.containing(hook)) && !level.getPlayers(p -> p.position().distanceTo(hook) < 120).isEmpty();
        BOB.removeIf(d -> {
            if (seen && !d.isRemoved()) return false;
            d.discard();
            SHOWN.remove(d.getUUID());
            return true;
        });
        if (!seen) return;
        String[] looks = {"minecraft:chain", "firstmark:bell_brass", "firstmark:bell_brass", "firstmark:bell_brass"};
        if (BOB.size() != looks.length) {
            BOB.forEach(d -> d.discard());
            BOB.clear();
            for (String look : looks) BOB.add(show(level, hook, Firstmark.block(look)));
        }
        swing = Math.max(3, swing * .985f);
        double t = s.getTickCount() / 10. * .42;
        float a = (float) Math.toRadians(swing * Math.sin(t)), b = (float) Math.toRadians(swing * .5 * Math.cos(t * .93));
        float[][] boxes = {{1.4f, 30, 1.4f, -30}, {3.2f, 1, 3.2f, -31}, {2.4f, 2.4f, 2.4f, -33.4f}, {1.1f, 1.6f, 1.1f, -35}};
        for (int i = 0; i < boxes.length; i++) {
            float[] x = boxes[i];
            Matrix4f m = new Matrix4f().rotateX(b).rotateZ(a).translate(-x[0] / 2, x[3], -x[2] / 2).scale(x[0], x[1], x[2]);
            Display.BlockDisplay d = BOB.get(i);
            d.setTransformationInterpolationDelay(0);
            d.setTransformationInterpolationDuration(11);
            d.setTransformation(new Transformation(m));
        }
    }

    static Display.BlockDisplay show(ServerLevel level, Vec3 at, BlockState look) {
        Display.BlockDisplay d = new Display.BlockDisplay(EntityType.BLOCK_DISPLAY, level);
        d.setPos(at);
        d.setBlockState(look);
        d.addTag(TAG);
        SHOWN.add(d.getUUID());
        level.addFreshEntity(d);
        return d;
    }

    /** Where the feet of a rider would hang through the back of a post pony: its back is 21 pixels high, their legs are 12 long. */
    public static final Vec3 PONY = new Vec3(0, .6, -.05);

    // --- riding ---------------------------------------------------------------------------------------------------------
    /** Carries one player along. Sneaking gets off. */
    public static final class Ride {
        private final ServerPlayer p;
        private final Display.BlockDisplay seat;
        private final IntFunction<Vec3> way;
        private final Runnable end;
        private final Vec3 from;
        private int t;
        private Vec3 next;

        public Ride(ServerPlayer p, BlockState look, float size, IntFunction<Vec3> way, Runnable end) {
            this.p = p;
            from = p.position();
            this.way = way;
            this.end = end;
            seat = show(p.serverLevel(), way.apply(0), look);
            seat.setPosRotInterpolationDuration(2);
            seat.setTransformation(new Transformation(new Matrix4f().translate(-size / 2, -.35f, -size / 2).scale(size, .3f, size)));
            p.startRiding(seat, true);
            CompoundTag kept = Keeper.of(p).sub("firstmark_ride");
            kept.putBoolean("on", true);
            kept.putDouble("x", from.x);
            kept.putDouble("y", from.y);
            kept.putDouble("z", from.z);
            RIDES.add(this);
        }

        public static boolean on(ServerPlayer p) {
            return RIDES.stream().anyMatch(r -> r.p == p);
        }

        /** True when it is over. */
        private boolean tick() {
            boolean off = p.isRemoved() || !p.isAlive() || p.getVehicle() != seat;
            Vec3 at = null;
            if (!off) {
                // The Mile path moves `run` as it answers, so ask only once per step.
                if (next == null) next = way.apply(t + 1);
                at = next;
                // In land that is still being made the seat would go on without its rider.
                if (at != null && !ticks(p.serverLevel(), at)) return false;
            }
            next = null;
            t++;
            if (!off && at != null) {
                seat.setPos(at);
                p.resetFallDistance();
                return false;
            }
            seat.discard();
            SHOWN.remove(seat.getUUID());
            Keeper.of(p).sub("firstmark_ride").putBoolean("on", false);
            if (p.isRemoved() || !p.isAlive()) return true;
            Vec3 last = seat.position();
            p.stopRiding();
            if (off) p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 200, 0));
            else {
                p.teleportTo(last.x, last.y + .1, last.z);
                end.run();
            }
            return true;
        }
    }

    // --- things to use ----------------------------------------------------------------------------------------------
    private static void uses() {
        Hooks.use("firstmark:basket", (p, level, pos, stack) -> {
            Vec3 a = Firstmark.at(p.server, "basket"), b = Firstmark.at(p.server, "basket_top");
            if (a == null || b == null || Ride.on(p)) return true;
            boolean up = Math.abs(p.getY() - a.y) < Math.abs(p.getY() - b.y);
            Vec3 from = up ? a : b, to = up ? b : a;
            // The basket hangs beside the platform, so it neither goes through it nor through the leg.
            Vec3 out = new Vec3(Math.signum(a.x - Firstmark.at(p.server, "plumb").x) * 3.2, 0, 0);
            int n = 90;
            Firstmark.word(level, pos, up ? "GOING UP!" : "GOING DOWN!", 0xF2B950, "sfx.bell");
            new Ride(p, Blocks.SPRUCE_PLANKS.defaultBlockState(), 1.6f, t -> t > n + 20 ? null : t < 10 ? from.add(out.scale(t / 10.)) : t > n + 10 ? to.add(out.scale((n + 20 - t) / 10.)) : new Vec3(from.x, Mth.lerp((1 - Math.cos((t - 10.) / n * Math.PI)) / 2, from.y, to.y), from.z).add(out), () -> {});
            return true;
        });
        Hooks.use("firstmark:long_glass", (p, level, pos, stack) -> {
            Vec3 look = p.getLookAngle().multiply(1, 0, 1).normalize();
            WorldSystem.Site best = null;
            double most = .96;
            for (WorldSystem.Site s : WorldSystem.sites(p.server, "firstmark")) {
                Vec3 d = Vec3.atCenterOf(s.center()).subtract(p.position()).multiply(1, 0, 1);
                if (d.length() < 120 || d.normalize().dot(look) < most) continue;
                most = d.normalize().dot(look);
                best = s;
            }
            if (best == null) {
                Firstmark.word(level, pos, "WEATHER", 0x9AA0A8, "sfx.deny");
                Firstmark.tell(p, "Nothing out there but valley. Turn a little and look again.");
                return true;
            }
            Keeper k = Keeper.of(p);
            k.sub("ui_found").putBoolean(best.id(), true);
            k.sync();
            double far = Math.sqrt(best.center().distSqr(p.blockPosition()));
            Fx.line(level, ParticleTypes.END_ROD, Vec3.atCenterOf(pos).add(0, .4, 0), Vec3.atCenterOf(pos).add(Vec3.atCenterOf(best.center()).subtract(Vec3.atCenterOf(pos)).multiply(1, 0, 1).normalize().scale(24)), .8);
            Firstmark.word(level, pos, Content.str(best.json(), "name", "?"), 0x9AD0FF, "sfx.quest_step");
            Firstmark.tell(p, Content.str(best.json(), "name", "?") + ", " + Math.round(far) + " paces. It is on your map now.");
            return true;
        });
        Hooks.use("firstmark:signal_fire", (p, level, pos, stack) -> {
            if (!Firstmark.pay(p, Items.TORCH) && !Firstmark.pay(p, Firstmark.item("firstmark:tallow"))) {
                Firstmark.word(level, pos, "NEEDS A TORCH", 0x9AA0A8, "sfx.deny");
                return true;
            }
            level.setBlockAndUpdate(pos, Firstmark.block("firstmark:signal_fire"));
            level.sendParticles(ParticleTypes.FLAME, pos.getX() + .5, pos.getY() + 1, pos.getZ() + .5, 60, .4, .8, .4, .06);
            Firstmark.word(level, pos, "FWOOOMP!", 0xFF9A3A, "sfx.fire");
            for (ServerPlayer o : level.getPlayers(o -> !o.isSpectator() && o.distanceToSqr(p) < 48 * 48)) Hooks.run(o, List.of("xp:40", "give:worldkeepers:coin*4", "say:Far away, on another hill, somebody lights theirs."));
            Sched.in(80, () -> {
                if (p.isAlive() && p.level() == level) Turnpike.call(p);
            });
            return true;
        });
        Hooks.use("firstmark:loose_slab", (p, level, pos, stack) -> {
            Keeper k = Keeper.of(p);
            if (k.flag("firstmark:slab")) {
                Firstmark.tell(p, "Still a hole. Still nobody's goose.");
                return true;
            }
            k.flag("firstmark:slab", true);
            Firstmark.word(level, pos, "CLONK!", 0xF2B950, "sfx.secret");
            level.sendParticles(ParticleTypes.WAX_ON, pos.getX() + .5, pos.getY() + 1.2, pos.getZ() + .5, 20, .4, .4, .4, 0);
            Hooks.run(p, List.of("give:firstmark:knotted_cord*1", "give:worldkeepers:coin*8", "xp:30", "say:A tin box. Eight coins, a measuring cord, and a note: \"For whoever wakes up on the bench next. Sorry about the goose.\""));
            return true;
        });
        Hooks.use("firstmark:paint", (p, level, pos, stack) -> {
            var flower = List.of(Blocks.POPPY, Blocks.CORNFLOWER, Blocks.DANDELION, Blocks.ALLIUM, Blocks.ORANGE_TULIP, Blocks.PINK_TULIP, Blocks.BLUE_ORCHID).get(level.random.nextInt(7));
            BlockState pale = level.getBlockState(pos);
            level.setBlock(pos, flower.defaultBlockState(), 2);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + .5, pos.getY() + .6, pos.getZ() + .5, 8, .3, .3, .3, 0);
            Firstmark.word(level, pos, List.of("OH!", "RED!", "OF COURSE!", "THAT ONE!", "FINALLY!", "NOT BEIGE!").get(level.random.nextInt(6)), 0xE0607A, "sfx.color");
            Feats.count(p, "firstmark:colouring_in", 1);
            // It forgets again, so the next person finds something to do.
            Sched.in(2400, () -> {
                if (level.isLoaded(pos) && level.getBlockState(pos).is(flower)) level.setBlock(pos, pale, 2);
            });
            return true;
        });
        Hooks.use("firstmark:sail", (p, level, pos, stack) -> {
            Vec3 hub = Firstmark.at(p.server, "sail_hub"), side = Firstmark.at(p.server, "sail_side");
            if (hub == null || side == null || Ride.on(p)) return true;
            Vec3 right = side.subtract(hub).multiply(1, 0, 1).normalize();
            Firstmark.word(level, pos, "OH NO", 0xF2B950, "sfx.whoosh");
            new Ride(p, Blocks.WHITE_WOOL.defaultBlockState(), 1, t -> {
                double a = -Math.PI / 2 - t * t * .00042 - t * .012;
                if (t % 24 == 0) Fx.sound(level, hub, Sounds.get("sfx.creak"), 1.4f, .7f + t / 400f);
                return a < -Math.PI * 5.2 ? null : hub.add(right.scale(Math.cos(a) * 7.6)).add(0, Math.sin(a) * 7.6, 0);
            }, () -> {
                Fx.launch(p, right.scale(-.8).add(0, .7, 0));
                p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 90, 0));
                Fx.popup(level, p.position().add(0, 2, 0), "WHEEEE!", 0x9AD0FF, 2);
                Fx.sound(level, p.position(), Sounds.get("sfx.boing"), 1.4f, 1);
            });
            return true;
        });
        Hooks.use("firstmark:roll_call", (p, level, pos, stack) -> {
            if (camp > level.getGameTime()) {
                Firstmark.word(level, pos, "SHH", 0x9AA0A8, null);
                return true;
            }
            if (!Firstmark.pay(p, Items.TORCH) && !Firstmark.pay(p, Firstmark.item("firstmark:tallow"))) {
                Firstmark.word(level, pos, "NEEDS A TORCH", 0x9AA0A8, "sfx.deny");
                return true;
            }
            camp = level.getGameTime() + 460;
            rollCall(p, level, Vec3.atBottomCenterOf(pos));
            return true;
        });
        Hooks.use("firstmark:drop", (p, level, pos, stack) -> {
            Keeper k = Keeper.of(p);
            int n = k.tag().getInt("firstmark_hearts");
            if (n >= 4) {
                Firstmark.tell(p, "Four fit into a person. You are full.");
                return false;
            }
            if (!Firstmark.pay(p, Firstmark.item("firstmark:drop_of_colour"))) return false;
            k.tag().putInt("firstmark_hearts", n + 1);
            k.sync();
            hearts(p);
            p.heal(20);
            Fx.flash(p, 0x60F2B950, 16);
            Firstmark.word(level, p.blockPosition().above(), "ONE MORE HEART", 0xE0607A, "sfx.level_up");
            return true;
        });
        Hooks.use("firstmark:nest", (p, level, pos, stack) -> {
            Keeper k = Keeper.of(p);
            Firstmark.word(level, pos, "HONK!", 0xE08A30, "sfx.horn");
            if (k.flag("firstmark:nest")) {
                Firstmark.tell(p, "Warm, golden, and empty. It is being watched.");
                return true;
            }
            k.flag("firstmark:nest", true);
            Hooks.run(p, List.of("give:firstmark:the_goose*1", "effect:slow_falling:60:0", "spawn:firstmark:gate_goose*3", "say:There was a goose under the eggs. You have picked it up by the wrong end. Jump: it can fly."));
            Feats.earn(p, "firstmark:goose_nest");
            return true;
        });
        Hooks.use("firstmark:wish", (p, level, pos, stack) -> {
            if (!Firstmark.pay(p, Firstmark.item("worldkeepers:coin"))) {
                Firstmark.word(level, pos, "ONE COIN", 0x9AA0A8, "sfx.deny");
                return true;
            }
            String[][] wishes = {{"NOTHING.", "say:That is what it usually costs."}, {"PLOP.", "say:You feel you are being thought about, down there."}, {"QUACK?", "spawn:firstmark:gate_goose*1", "say:You did not wish for a goose. Did you?"}, {"A HAT!", "give:minecraft:leather_helmet*1", "say:A hat comes up. It is not your size. It is nobody's size."}, {"GRANTED!", "effect:luck:600:0", "effect:speed:120:0", "say:Something small will go right today."},
                    {"CHANGE!", "give:worldkeepers:coin*4", "say:Your coin, and three it did not like."}, {"SPLASH!", "effect:regeneration:20:1", "say:It tastes of pennies. It helps."}, {"OW!", "give:firstmark:waystone_chip*1", "say:Something hits you on the head. It is worth something."}};
            String[] w = wishes[level.random.nextInt(level.random.nextInt(3) == 0 ? wishes.length : 6)];
            level.sendParticles(ParticleTypes.SPLASH, pos.getX() + .5, pos.getY() + 1, pos.getZ() + .5, 20, .3, .2, .3, .1);
            Firstmark.word(level, pos, w[0], 0x6AA0FF, "sfx.pop");
            Hooks.run(p, List.of(w).subList(1, w.length));
            return true;
        });
        Hooks.use("firstmark:strongman", (p, level, pos, stack) -> {
            Firstmark.word(level, pos, "HIT IT!", 0xF2B950, "sfx.hit_wood");
            Firstmark.tell(p, "Left click it. Jump first: a blow on the way down rings higher.");
            return true;
        });
        AttackBlockCallback.EVENT.register((player, l, hand, pos, side) -> {
            if (player instanceof ServerPlayer p && l.getBlockState(pos).is(Firstmark.block("firstmark:strongman").getBlock())) strongman(p, pos);
            return InteractionResult.PASS;
        });
    }

    private static long camp;

    /** The fire is lit, and for twenty seconds nobody has left yet. */
    private static void rollCall(ServerPlayer p, ServerLevel level, Vec3 fire) {
        List<WkMob> round = new ArrayList<>();
        Firstmark.word(level, BlockPos.containing(fire), "FWOOMP", 0x9AD0FF, "sfx.fire");
        for (int i = 0; i < 6; i++) {
            WkMob m = guest(level, "firstmark:camp_ghost", fire.add(Math.cos(i * 1.05) * 5.5, 0, Math.sin(i * 1.05) * 5.5));
            if (m == null) continue;
            m.setInvulnerable(true);
            m.setNoAi(true);
            m.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, fire);
            round.add(m);
        }
        Sched.repeat(85, 5, i -> level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, fire.x, fire.y + .5, fire.z, 5, .25, .3, .25, .01));
        String[] says = {"Pass the salt. Who has the salt?", "You have the salt. You have had the salt since Tuesday.", "The captain's girl has drawn us. I have four legs.", "I like mine. I am the biggest. I am holding a horse.", "Home by the first frost, she said.", "It is only a door. How long can a door take?"};
        for (int i = 0; i < says.length; i++) {
            int n = i;
            Sched.in(30 + 58 * i, () -> {
                if (n < round.size() && !round.get(n).isRemoved()) round.get(n).say(says[n]);
            });
        }
        Sched.in(425, () -> {
            round.forEach(FirstmarkExtra::away);
            Keeper k = Keeper.of(p);
            if (p.isRemoved() || k.flag("firstmark:roll_call")) return;
            k.flag("firstmark:roll_call", true);
            Hooks.run(p, List.of("give:firstmark:marta_drawing*1", "give:worldkeepers:coin*10", "xp:80", "say:The fire is cold again. By the log lies a drawing: six people, one horse, and somebody small has signed it."));
        });
    }

    private static void hearts(ServerPlayer p) {
        int n = Keeper.of(p).tag().getInt("firstmark_hearts");
        var health = p.getAttribute(Attributes.MAX_HEALTH);
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("firstmark", "colour");
        if (health != null && n > 0 && (health.getModifier(id) == null || health.getModifier(id).amount() != n * 2)) health.addOrReplacePermanentModifier(new AttributeModifier(id, n * 2, AttributeModifier.Operation.ADD_VALUE));
    }

    /** What counts is the timing, not the weapon: charged, and on the way down. */
    private static void strongman(ServerPlayer p, BlockPos pos) {
        ServerLevel level = p.serverLevel();
        int now = p.server.getTickCount();
        if (now - BELL.getOrDefault(p.getUUID(), -100) < 25) return;
        BELL.put(p.getUUID(), now);
        int score = Math.round(35 * p.getAttackStrengthScale(.5f) + Math.min(45, p.fallDistance * 48) + level.random.nextInt(22));
        int top = Math.min(15, score * 15 / 95);
        Sched.repeat(top, 1, i -> level.sendParticles(ParticleTypes.CRIT, pos.getX() + .5, pos.getY() + i, pos.getZ() - .4, 6, .2, .2, .2, .02));
        Sched.in(top + 1, () -> {
            boolean ding = score >= 95;
            Fx.popup(level, Vec3.atCenterOf(pos).add(0, ding ? 4 : 2, .5), ding ? "DING! " + score : score + (score > 70 ? ". NEARLY!" : score > 40 ? ". HM." : ". IS THAT ALL?"), ding ? 0xFFD27A : 0xE9E2D0, ding ? 2.2f : 1.2f);
            Fx.sound(level, Vec3.atCenterOf(pos), Sounds.get(ding ? "sfx.bell" : "sfx.hit_wood"), 1.5f, ding ? 1.2f : .8f);
            Feats.record(p, "firstmark:strongman", score);
            Keeper k = Keeper.of(p);
            String prize = "firstmark:bell_" + Firstmark.dayOf(level);
            if (!ding || k.flag(prize)) return;
            k.flag(prize, true);
            Hooks.run(p, List.of("give:worldkeepers:coin*8", "xp:40", "say:Agnes gives you a prize, and a look."));
            Feats.earn(p, "firstmark:ding");
        });
    }

    // --- people who live in more than one place ---------------------------------------------------------------------
    private static final Set<String> FOLK = Set.of("hamlet_elder", "wayside_host", "camp_pedlar", "caravan_lead", "ringmaster", "strong_agnes", "professor", "hermit", "fort_prisoner", "mother_hob", "hob_child"), CHIEFS = Set.of("bandit_chief", "the_landlord");

    /** The engine keeps one copy of everybody, but there are many circuses. Whoever belongs here comes when somebody visits. */
    private static void folk() {
        ServerLifecycleEvents.SERVER_STARTING.register(s -> {
            for (String kind : List.of("npc", "boss")) {
                WorldSystem.MarkHandler old = WorldSystem.MARKS.get(kind);
                WorldSystem.MARKS.put(kind, (level, id, pos, site) -> {
                    String name = id.startsWith("firstmark:") ? id.substring(10) : "";
                    if (FOLK.contains(name)) {
                        String key = "firstmark:home_" + name, all = Facts.get(s, key), here = pos.getX() + "," + pos.getY() + "," + pos.getZ();
                        Facts.set(s, key, all.equals(Facts.UNKNOWN) ? here : all + ";" + here);
                    }
                    if (FOLK.contains(name) || CHIEFS.contains(name)) MobSystem.place(level, id, pos);
                    else old.place(level, id, pos, site);
                });
            }
        });
        ServerTickEvents.END_SERVER_TICK.register(s -> {
            if (s.getTickCount() % 60 != 0) return;
            for (String name : FOLK) {
                String all = Facts.get(s, "firstmark:home_" + name);
                if (!all.contains(";")) continue;
                WkMob now = MobSystem.find(s.overworld(), "firstmark:" + name);
                if (now != null && s.overworld().getNearestPlayer(now, 48) != null) continue;
                for (String one : all.split(";")) {
                    String[] c = one.split(",");
                    BlockPos at = new BlockPos(Integer.parseInt(c[0]), Integer.parseInt(c[1]), Integer.parseInt(c[2]));
                    if (now != null && now.blockPosition().closerThan(at, 24) || s.overworld().getNearestPlayer(at.getX(), at.getY(), at.getZ(), 64, false) == null) continue;
                    MobSystem.place(s.overworld(), "firstmark:" + name, at);
                    break;
                }
            }
        });
    }

    // --- along the road ---------------------------------------------------------------------------------------------
    /** A place on a road: which one, and how many points in. */
    public record Spot(List<Vec3> way, int i, double far) {}

    static Spot road(MinecraftServer s, Vec3 at) {
        return WorldSystem.roads(s, "firstmark").stream().map(way -> near(way, at)).filter(Objects::nonNull).min(Comparator.comparingDouble(Spot::far)).orElse(null);
    }

    public static Spot near(List<Vec3> way, Vec3 at) {
        Spot best = null;
        for (int i = 0; i < way.size(); i++) {
            double d = way.get(i).distanceTo(at);
            if (best == null || d < best.far) best = new Spot(way, i, d);
        }
        return best;
    }

    /** The point so many blocks along, or null at the end of the road and where nothing is loaded. */
    private static Vec3 along(ServerLevel level, List<Vec3> way, double from, double by) {
        double left = Math.abs(by), at = from;
        int step = by < 0 ? -1 : 1;
        Vec3 p = point(way, at);
        while (p != null && left > 0) {
            Vec3 q = point(way, at += step * .25);
            if (q == null) return null;
            left -= q.distanceTo(p);
            p = q;
        }
        return p == null || !level.isLoaded(BlockPos.containing(p)) ? null : p;
    }

    private static Vec3 point(List<Vec3> way, double at) {
        int i = (int) Math.floor(at);
        if (i < 0 || i >= way.size() - 1) return null;
        return way.get(i).lerp(way.get(i + 1), at - i);
    }

    /** isLoaded is already true for land that has only been asked for, and asking such land for its height makes the server wait for it. */
    private static boolean ticks(ServerLevel level, Vec3 at) {
        return level.isPositionEntityTicking(BlockPos.containing(at));
    }

    private static BlockPos ground(ServerLevel level, double x, double z) {
        return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(x, 0, z));
    }

    /** A creature that is only here for a scene and never saved with the world. */
    private static WkMob guest(ServerLevel level, String id, Vec3 at) {
        WkMob m = MobSystem.spawn(level, id, BlockPos.containing(at));
        if (m == null) return null;
        m.addTag(TAG);
        SHOWN.add(m.getUUID());
        m.setPersistenceRequired();
        return m;
    }

    private static void away(WkMob m) {
        if (m == null || m.isRemoved()) return;
        ((ServerLevel) m.level()).sendParticles(ParticleTypes.POOF, m.getX(), m.getY() + 1, m.getZ(), 12, .4, .6, .4, .02);
        SHOWN.remove(m.getUUID());
        m.discard();
    }

    // --- the Turnpike -----------------------------------------------------------------------------------------------
    /** Walks the road, visible from far away. Hurt legs make it kneel, then one can climb on. */
    public static final class Turnpike {
        private static final String ID = "firstmark:turnpike";
        private static final Set<UUID> HELD_ON = new HashSet<>();
        public static WkMob beast;
        private static List<Vec3> way = List.of();
        private static double at, kneelAt;
        private static int age, step = 1;
        public static int kneel;
        private static long lastDay = -1;

        static void init() {
            UseEntityCallback.EVENT.register((player, level, hand, e, hit) -> {
                if (e != beast || beast == null || !(player instanceof ServerPlayer p)) return InteractionResult.PASS;
                climb(p);
                return InteractionResult.SUCCESS;
            });
            AttackEntityCallback.EVENT.register((player, level, hand, e, hit) -> {
                if (!(player instanceof ServerPlayer p) || beast == null || e != beast || !Ride.on(p) || p.getAttackStrengthScale(.5f) < .8f) return InteractionResult.PASS;
                WkMob b = beast;
                Sched.in(1, () -> {
                    if (!b.isAlive()) return;
                    b.invulnerableTime = 0;
                    b.hurt(b.damageSources().playerAttack(p), b.getMaxHealth() * .012f);
                    Fx.popup(p.serverLevel(), lamp(), "CRACK!", 0xFF6A4A, 1.4f);
                    Fx.sound(p.level(), lamp(), Sounds.get("sfx.crack"), 1.2f, 1);
                });
                return InteractionResult.PASS;
            });
            Hooks.onSignal((p, id, n) -> {
                if (!id.equals("boss:" + ID)) return;
                Feats.earn(p, "firstmark:turnpike");
            });
        }

        static void forget() {
            beast = null;
            HELD_ON.clear();
            lastDay = -1;
        }

        /** Comes down the road toward this player. */
        static boolean call(ServerPlayer p) {
            if (beast != null && beast.isAlive() || p.level() != p.server.overworld()) return false;
            return call(p, road(p.server, p.position()));
        }

        public static boolean call(ServerPlayer p, Spot spot) {
            if (spot == null || spot.far > 140) {
                Firstmark.tell(p, "Nothing comes. There is no road near enough to walk on.");
                return false;
            }
            ServerLevel level = p.serverLevel();
            for (int way : new int[]{70, -70, 45, -45}) {
                Vec3 from = along(level, spot.way, spot.i, way);
                WorldSystem.Site city = WorldSystem.site(p.server, "firstmark:city");
                if (from == null || city != null && Vec3.atCenterOf(city.center()).distanceTo(from) < 170) continue;
                WkMob m = guest(level, ID, from);
                if (m == null) return false;
                m.noPhysics = true;
                m.setNoGravity(true);
                beast = m;
                Turnpike.way = spot.way;
                at = near(spot.way, from).i;
                step = way > 0 ? -1 : 1;
                age = kneel = 0;
                kneelAt = .88;
                HELD_ON.clear();
                for (ServerPlayer o : level.getPlayers(o -> o.distanceTo(m) < 260)) {
                    Fx.title(o, Component.literal("The Turnpike"), Component.literal("The road is shaking. Something is walking on it"), 15, 70, 25);
                    o.playNotifySound(Sounds.get("sfx.roar"), net.minecraft.sounds.SoundSource.HOSTILE, 1.4f, .6f);
                }
                return true;
            }
            Firstmark.tell(p, "The ground trembles a little, a long way off. It has other roads today.");
            return false;
        }

        private static Vec3 lamp() {
            return beast.position().add(back(3.2)).add(0, 17.5, 0);
        }

        /** So far behind its middle. */
        private static Vec3 back(double d) {
            return Vec3.directionFromRotation(0, beast.yBodyRot).scale(-d);
        }

        public static void climb(ServerPlayer p) {
            if (kneel <= 0) {
                Firstmark.tell(p, "Too high. Hit its legs until it kneels.");
                return;
            }
            if (Ride.on(p)) return;
            WkMob b = beast;
            int until = kneel + 90;
            HELD_ON.add(p.getUUID());
            Fx.popup(p.serverLevel(), p.position().add(0, 3, 0), "HOLD ON!", 0xFFD27A, 1.8f);
            Firstmark.tell(p, "Hit the lamp on the tollhouse. It will try to shake you off.");
            new Ride(p, Firstmark.block("firstmark:road_kerb"), .8f, t -> {
                if (b != beast || !b.isAlive() || t > until) return null;
                double shake = t > until - 60 ? .5 : .06;
                if (t == until - 60) Fx.popup(p.serverLevel(), p.position().add(0, 2, 0), "IT SHAKES!", 0xFF6A4A, 1.8f);
                return b.position().add(back(.4)).add(Math.sin(t * .9) * shake, 11.2 + Math.sin(t * .35) * .12, Math.cos(t * 1.1) * shake);
            }, () -> {
                Fx.launch(p, new Vec3(p.getRandom().nextDouble() - .5, 1.1, p.getRandom().nextDouble() - .5));
                p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 70, 0));
                Fx.popup(p.serverLevel(), p.position().add(0, 2, 0), "WHEEE!", 0x9AD0FF, 1.8f);
                Feats.earn(p, "firstmark:turnpike_rider");
            });
        }

        static void tick(MinecraftServer s) {
            if (s.getTickCount() % 200 == 0) rumble(s);
            if (beast == null) return;
            if (!beast.isAlive() || beast.isRemoved()) {
                beast = null;
                return;
            }
            ServerLevel level = (ServerLevel) beast.level();
            if (++age > 14000 && beast.getTarget() == null || age % 100 == 0 && level.getNearestPlayer(beast, 220) == null) {
                away(beast);
                beast = null;
                return;
            }
            if (beast.state() == WkMob.State.SLEEP) kneelAt = .88;       // it heals when it falls asleep
            double health = beast.getHealth() / beast.getMaxHealth();
            if (kneel > 0) kneel--;
            else if (health < kneelAt) {
                kneelAt = health - .13;
                kneel = 150;
                beast.stagger(150);
                Fx.shake(level, beast.position(), 50, 2, 16);
                Fx.popup(level, beast.position().add(0, 6, 0), "IT KNEELS! CLIMB ON!", 0xFFD27A, 2.4f);
                Fx.sound(level, beast.position(), Sounds.get("sfx.boss_stagger"), 2, .7f);
            }
            if (age % 10 == 0) beast.home(beast.blockPosition());
            // Every boss sleeps until somebody is near. This one walks in its sleep.
            boolean busy = kneel > 0 || (beast.state() != WkMob.State.NORMAL && beast.state() != WkMob.State.SLEEP) || !beast.windup().isEmpty();
            ServerPlayer near = level.getNearestPlayer(beast, 40) instanceof ServerPlayer q ? q : null;
            if (near != null && !busy) {
                Vec3 a = point(way, at + 2), b = point(way, at - 2);
                if (near.distanceTo(beast) < 11) busy = true;
                else if (a != null && b != null) step = a.distanceTo(near.position()) < b.distanceTo(near.position()) ? 1 : -1;
            }
            if (busy) return;
            Vec3 now = point(way, at), next = point(way, at + step);
            if (now == null || next == null || !level.isLoaded(BlockPos.containing(next))) {
                step = -step;
                return;
            }
            at += step * .13 / Math.max(.5, now.distanceTo(next));
            Vec3 to = point(way, at);
            if (to == null) return;
            Vec3 d = next.subtract(now);
            float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z)), turn = Mth.rotLerp(.06f, beast.getYRot(), yaw);
            beast.setPos(to.x, Mth.lerp(.12, beast.getY(), to.y), to.z);
            beast.setYRot(turn);
            beast.setYBodyRot(turn);
            beast.setYHeadRot(turn);
            beast.walkAnimation.setSpeed(.7f);
            if (age % 22 == 0) {
                Fx.shake(level, beast.position(), 46, .7f, 6);
                Fx.sound(level, beast.position(), Sounds.get("sfx.step_stone"), 3, .5f);
                level.sendParticles(ParticleTypes.CLOUD, beast.getX(), beast.getY() + .3, beast.getZ(), 14, 3, .1, 3, .02);
            }
        }

        /** Every third morning it walks past somebody who is out on the road. */
        private static void rumble(MinecraftServer s) {
            long day = Firstmark.dayOf(s.overworld());
            if (day == lastDay || day % 3 != 2 || s.overworld().getDayTime() % 24000 > 9000 || beast != null) return;
            for (ServerPlayer p : s.overworld().getPlayers(p -> p.isAlive() && !p.isCreative() && !p.isSpectator() && Keeper.of(p).level() >= 8)) {
                Spot spot = road(s, p.position());
                if (spot == null || spot.far > 20 || !call(p)) continue;
                lastDay = day;
                return;
            }
        }
    }

    // --- the Mile carries somebody ----------------------------------------------------------------------------------
    /** From the end of the old road to the porch, on the head of the thing one has just beaten. */
    static void mile(ServerPlayer p) {
        Vec3 from = Firstmark.at(p.server, "road_end");
        WorldSystem.Site porch = WorldSystem.site(p.server, "firstmark:museum_porch");
        if (from == null || porch == null) return;
        // Everybody who stands at the end of the road comes along.
        List<ServerPlayer> all = new ArrayList<>(p.serverLevel().getPlayers(o -> o.isAlive() && !o.isSpectator() && !Ride.on(o) && (o == p || o.position().distanceTo(from) < 24)));
        if (all.remove(p)) all.addFirst(p);
        if (!all.isEmpty()) mile(all, from, Vec3.atBottomCenterOf(porch.center()));
    }

    public static void mile(ServerPlayer p, Vec3 from, Vec3 goal) {
        mile(List.of(p), from, goal);
    }

    /** One beast for all of them, one seat behind the other. */
    public static void mile(List<ServerPlayer> all, Vec3 from, Vec3 goal) {
        ServerPlayer p = all.getFirst();
        ServerLevel level = p.serverLevel();
        Vec3 line = goal.subtract(from).multiply(1, 0, 1);
        double length = line.length() - 22;
        if (length < 100 || length > 1500) return;
        Vec3 way = line.normalize(), side = new Vec3(-way.z, 0, way.x);
        WkMob m = guest(level, "firstmark:the_mile", from.add(way.scale(4)));
        if (m == null) return;
        m.noPhysics = true;
        m.setNoGravity(true);
        m.setNoAi(true);
        m.setInvulnerable(true);
        List<Display.BlockDisplay> lamps = new ArrayList<>();
        double[] run = {0, m.getY(), .15, 0, 0};                      // along, height, speed, lamps caught, miles told
        for (int i = 1; i <= 9; i++) lamps.add(null);
        for (ServerPlayer o : all) Fx.title(o, Component.literal("It lies down"), Component.literal("Swing at the lamps as you pass"), 5, 50, 20);
        Fx.sound(level, from, Sounds.get("sfx.boss_wake"), 1.4f, 1.3f);
        long[] moved = {-1};
        Vec3[] front = {null};
        IntFunction<Vec3> step = t -> {
            if (run[0] >= length || t > 12000) return null;
            if (!ticks(level, curve(from, way, side, run[0] + 3, length))) {
                run[2] = .12;
                return new Vec3(m.getX(), run[1] + 8.3, m.getZ()).add(way.scale(.8));
            }
            boolean ready = ticks(level, curve(from, way, side, Math.min(length, run[0] + 40), length));
            run[2] = Mth.clamp(run[2] + (ready && run[0] < length - 24 ? .008 : -.03), .12, 1.05);
            run[0] += run[2];
            Vec3 flat = curve(from, way, side, run[0], length), next = curve(from, way, side, run[0] + 3, length);
            double high = -1e9;
            for (int k = 0; k <= 18; k += 6) {
                Vec3 q = curve(from, way, side, run[0] + k, length);
                if (ticks(level, q)) high = Math.max(high, ground(level, q.x, q.z).getY());
            }
            if (high > -1e8) run[1] += Mth.clamp((high - run[1]) * .14, -.55, .7);
            Vec3 d = next.subtract(flat);
            float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
            m.setPos(flat.x, run[1], flat.z);
            m.setYRot(yaw);
            m.setYBodyRot(yaw);
            m.setYHeadRot(yaw);
            m.walkAnimation.setSpeed(1);
            if (t % 3 == 0) level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, flat.x, run[1] + .2, flat.z, 3, 1.4, .1, 1.4, .01);
            if (t % 14 == 0) Fx.sound(level, m.position(), Sounds.get("sfx.step_stone"), 1.6f, .7f);
            int mile = (int) (run[0] / length * 4);
            if (mile > run[4] - 1 && run[4] < 4) {
                Fx.popup(level, new Vec3(flat.x, run[1] + 11, flat.z).add(way.scale(6)), new String[]{"MUSEUM. 4.", "MUSEUM. 3.", "MUSEUM. 2.", "MUSEUM. 1."}[(int) run[4]], 0x7AB0FF, 2);
                run[4]++;
            }
            Vec3 seat = new Vec3(flat.x, run[1] + 8.3, flat.z).add(way.scale(.8));
            lamps(all, level, lamps, run, from, way, side, length, seat);
            return seat;
        };
        for (int i = 0; i < all.size(); i++) {
            ServerPlayer o = all.get(i);
            Vec3 behind = way.scale(-1.4 * i);
            new Ride(o, Firstmark.block("firstmark:road_kerb"), .9f, t -> {
                // Whoever is asked first in a tick moves the beast for everybody.
                if (moved[0] != level.getGameTime()) {
                    moved[0] = level.getGameTime();
                    front[0] = step.apply(t);
                }
                return front[0] == null ? null : front[0].add(behind);
            }, () -> {
                Fx.popup(level, o.position().add(0, 3, 0), "MUSEUM. 0.", 0x7AB0FF, 2);
                Firstmark.tell(o, "It puts you down as if you were an egg, and lies still. It is a road now.");
                if (run[3] >= 9) Feats.earn(o, "firstmark:nine_lamps");
                if (run[3] > 0) Hooks.run(o, List.of("give:worldkeepers:coin*" + (int) run[3] * 2, "xp:" + (int) run[3] * 15));
            });
        }
        Sched.repeat(160, 20, i -> {
            if (m.isRemoved() || all.stream().anyMatch(o -> o.getVehicle() != null)) return;
            away(m);
            lamps.forEach(d -> {
                if (d != null) d.discard();
            });
        });
    }

    private static Vec3 curve(Vec3 from, Vec3 way, Vec3 side, double s, double length) {
        return from.add(way.scale(s + 4)).add(side.scale(Math.sin(s * .028) * 14 * Mth.clamp(Math.min(s, length - s) / 60, 0, 1)));
    }

    private static void lamps(List<ServerPlayer> all, ServerLevel level, List<Display.BlockDisplay> lamps, double[] run, Vec3 from, Vec3 way, Vec3 side, double length, Vec3 seat) {
        for (int i = 0; i < lamps.size(); i++) {
            double s = length * (i + 1) / 10.5;
            Display.BlockDisplay d = lamps.get(i);
            if (d == null && s - run[0] < 60 && s > run[0]) {
                Vec3 at = curve(from, way, side, s, length).add(side.scale(i % 2 == 0 ? 3.2 : -3.2));
                if (!ticks(level, at)) continue;
                d = show(level, new Vec3(at.x, ground(level, at.x, at.z).getY() + 9.5, at.z), Firstmark.block("firstmark:brass_lamp"));
                d.setTransformation(new Transformation(new Matrix4f().translate(-.9f, 0, -.9f).scale(1.8f)));
                lamps.set(i, d);
            }
            if (d == null || d.isRemoved()) continue;
            if (all.stream().anyMatch(o -> o.swinging) && d.position().distanceTo(seat) < 7.5) {
                run[3]++;
                Fx.popup(level, d.position().add(0, 1.5, 0), (int) run[3] + " OF 9", 0xFFD27A, 1.6f);
                Fx.sound(level, d.position(), Sounds.get("sfx.coin"), 1.2f, .8f + (float) run[3] * .08f);
                level.sendParticles(ParticleTypes.WAX_ON, d.getX(), d.getY() + 1, d.getZ(), 24, .6, .6, .6, 2);
                d.discard();
            } else if (s < run[0] - 12) d.discard();
        }
    }

    // --- the Rooftop Run --------------------------------------------------------------------------------------------
    /** Up the water tower, along the aqueduct, down into the moat, home through the West Gate. */
    static final class Run {
        private static final int GOLD = 60, SILVER = 85, BRONZE = 130;
        static final Map<UUID, int[]> ON = new HashMap<>();

        static void begin(ServerPlayer p) {
            ON.put(p.getUUID(), new int[]{0, p.server.getTickCount() + 60});
            for (int i = 0; i < 4; i++) {
                int n = i;
                Sched.in(20 * i, () -> {
                    Fx.title(p, Component.literal(n < 3 ? String.valueOf(3 - n) : "GO!"), Component.literal(n < 3 ? "Up the water tower" : "Follow the lights"), 0, 16, 4);
                    p.playNotifySound(Sounds.get(n < 3 ? "sfx.bell_small" : "sfx.whistle"), net.minecraft.sounds.SoundSource.PLAYERS, 1, n < 3 ? 1 : 1.3f);
                });
            }
        }

        static void tick(MinecraftServer s) {
            if (ON.isEmpty()) return;
            for (UUID id : List.copyOf(ON.keySet())) {
                ServerPlayer p = s.getPlayerList().getPlayer(id);
                int[] run = ON.get(id);
                int t = s.getTickCount() - run[1];
                if (p == null || !p.isAlive() || t > 20 * 240 || p.getAbilities().flying) {
                    ON.remove(id);
                    if (p != null) Firstmark.tell(p, "The run is over. Fitch has written something down.");
                    continue;
                }
                Vec3 next = Firstmark.at(s, "run_" + (run[0] + 1));
                if (next == null) {
                    ON.remove(id);
                    continue;
                }
                if (t >= 0 && t % 5 == 0) {
                    p.displayClientMessage(Component.literal(String.format(Locale.ROOT, "%.1f   %d of 6", t / 20., run[0])), true);
                    p.serverLevel().sendParticles(p, ParticleTypes.END_ROD, true, next.x, next.y + 1.5, next.z, 6, .3, 1.6, .3, .01);
                    p.serverLevel().sendParticles(p, ParticleTypes.WAX_ON, true, next.x, next.y + 1.2, next.z, 6, .8, .8, .8, 0);
                }
                boolean moat = run[0] == 3;
                if (t < 0 || p.position().distanceTo(next) > (moat ? 14 : 3.4) || moat && !p.isInWater()) continue;
                run[0]++;
                Fx.popup(p.serverLevel(), p.position().add(0, 2.4, 0), moat ? "SPLASH!" : run[0] + " OF 6", 0xFFD27A, 1.4f);
                p.playNotifySound(Sounds.get("sfx.hum_bell_" + run[0]), net.minecraft.sounds.SoundSource.PLAYERS, 1.2f, 1);
                if (run[0] < 6) continue;
                ON.remove(id);
                done(p, Math.max(1, Math.round(t / 20f)));
            }
        }

        private static void done(ServerPlayer p, int seconds) {
            Feats.record(p, "firstmark:rooftop_run", seconds);
            Fx.title(p, Component.literal(seconds + " seconds"), Component.literal(seconds <= GOLD ? "Fitch has dropped the clock" : seconds <= SILVER ? "Fitch looks at the clock, then at you" : "Fitch has seen geese do it faster"), 5, 60, 20);
            p.playNotifySound(Sounds.get("sfx.victory"), net.minecraft.sounds.SoundSource.PLAYERS, 1, 1);
            Keeper k = Keeper.of(p);
            String[][] steps = {{"bronze", "give:worldkeepers:coin*10", "xp:80"}, {"silver", "give:firstmark:waystone_chip*2", "give:worldkeepers:coin*15", "xp:120"}, {"gold", "give:minecraft:diamond*3", "give:worldkeepers:coin*25", "xp:200"}};
            int[] limit = {BRONZE, SILVER, GOLD};
            for (int i = 0; i < 3; i++) if (seconds <= limit[i] && !k.flag("firstmark:run_" + steps[i][0])) {
                k.flag("firstmark:run_" + steps[i][0], true);
                Hooks.run(p, List.of(steps[i]).subList(1, steps[i].length));
            }
            if (seconds <= GOLD) Feats.earn(p, "firstmark:rooftops");
        }
    }

    // --- life on the road -------------------------------------------------------------------------------------------
    /** Somebody is always on the way: the watch, a trader, trouble, company, or a race. One scene at a time for each player. */
    public static final class Life {
        private static final Map<UUID, Long> NEXT = new HashMap<>();
        public static final List<Scene> SCENES = new ArrayList<>();
        private static final String TRADER = "firstmark:road_trader";

        public static final class Scene {
            final String kind;
            final ServerPlayer p;
            public final List<WkMob> good = new ArrayList<>(), bad = new ArrayList<>();
            Spot spot;
            double at;
            int step, age;
            public boolean won;
            public Vec3 goal;

            Scene(String kind, ServerPlayer p) {
                this.kind = kind;
                this.p = p;
            }
        }

        static void forget() {
            NEXT.clear();
            SCENES.clear();
        }

        static void tick(MinecraftServer s) {
            SCENES.removeIf(Life::over);
            if (s.getTickCount() % 40 != 7) return;
            for (ServerPlayer p : s.overworld().getPlayers(p -> p.isAlive() && !p.isSpectator() && !p.isCreative())) {
                long now = s.getTickCount(), next = NEXT.computeIfAbsent(p.getUUID(), k -> now + 500);
                if (now < next || SCENES.stream().anyMatch(q -> q.p == p) || Ride.on(p) || Turnpike.beast != null) continue;
                WorldSystem.Site city = WorldSystem.site(s, "firstmark:city");
                if (city == null || city.center().closerThan(p.blockPosition(), 135)) continue;
                Spot spot = road(s, p.position());
                if (spot == null || spot.far > 12) continue;
                // Nobody is held up in the middle of another fight.
                if (!s.overworld().getEntitiesOfClass(WkMob.class, p.getBoundingBox().inflate(32), m -> m.getTarget() == p).isEmpty()) continue;
                NEXT.put(p.getUUID(), now + 1600 + p.getRandom().nextInt(1600));
                begin(p, spot, new String[]{"watch", "trader", "ambush", "ambush", "company", "race"}[p.getRandom().nextInt(6)]);
            }
        }

        public static boolean begin(ServerPlayer p, Spot spot, String kind) {
            ServerLevel level = p.serverLevel();
            Scene s = new Scene(kind, p);
            Vec3 look = p.getLookAngle();
            Vec3 a = point(spot.way, spot.i + 2);
            s.step = a != null && a.subtract(p.position()).dot(look) < 0 ? -1 : 1;
            s.spot = spot;
            int ahead = kind.equals("race") ? 9 : 38, on = kind.equals("race") ? 80 : kind.equals("company") ? 60 : 0;
            Vec3 at = null;
            for (int half = 1; half <= 2 && at == null; half++) for (int turn = 0; turn < 2 && at == null; turn++, s.step = at == null ? -s.step : s.step) {
                at = along(level, spot.way, spot.i, s.step * ahead);
                if (at == null) continue;
                s.at = near(spot.way, at).i;
                s.goal = along(level, spot.way, s.at, s.step * on / half);
                if (s.goal == null) at = null;
            }
            if (at == null || WorldSystem.siteAt(level, BlockPos.containing(at), 12) != null) return false;
            switch (kind) {
                case "watch" -> {
                    s.step = -s.step;
                    for (int i = 0; i < 2; i++) s.good.add(guest(level, "firstmark:watchman", at.add(i * 1.2 - .6, 0, i * 1.2 - .6)));
                }
                case "trader" -> {
                    if (level.getNearestPlayer(at.x, at.y, at.z, 400, q -> q != p) != null && MobSystem.find(level, TRADER) != null) return false;
                    MobSystem.place(level, TRADER, BlockPos.containing(at));
                    s.good.add(guest(level, "firstmark:post_pony", at.add(1.6, 0, 1)));
                    s.goal = at;
                }
                case "ambush" -> {
                    s.good.add(guest(level, "firstmark:traveller", at));
                    for (int i = 0; i < (Spawner.newcomers(level) ? 1 : 3); i++) s.bad.add(guest(level, i == 2 ? "firstmark:bandit_archer" : "firstmark:bandit", at.add(Math.cos(i * 2.1) * 4, 0, Math.sin(i * 2.1) * 4)));
                    Fx.popup(level, at.add(0, 3, 0), "HELP!", 0xFFD27A, 2.2f);
                    Fx.sound(level, at, Sounds.get("sfx.whistle"), 2, 1);
                }
                case "company" -> {
                    s.good.add(guest(level, "firstmark:traveller", at));
                }
                default -> {
                    WkMob pony = guest(level, "firstmark:post_pony", at), rider = guest(level, "firstmark:traveller", at);
                    if (pony != null && rider != null) {
                        pony.seat(PONY);
                        rider.startRiding(pony, true);
                    }
                    s.good.add(pony);
                    s.good.add(rider);
                }
            }
            s.good.removeIf(Objects::isNull);
            s.bad.removeIf(Objects::isNull);
            if (s.good.isEmpty()) {
                s.good.forEach(FirstmarkExtra::away);
                return false;
            }
            SCENES.add(s);
            return true;
        }

        /** True when the scene has packed up. */
        private static boolean over(Scene s) {
            s.age++;
            ServerLevel level = s.p.server.overworld();
            WkMob first = s.good.getFirst();
            boolean lost = s.p.isRemoved() || s.p.level() != level || !first.isAlive() || first.distanceTo(s.p) > 90;
            boolean end = s.age > (s.won ? 260 : 3600) || lost || switch (s.kind) {
                case "watch" -> watch(level, s);
                case "trader" -> trader(level, s);
                case "ambush" -> ambush(level, s);
                case "company" -> company(level, s);
                default -> race(level, s);
            };
            if (!end) return false;
            s.good.forEach(FirstmarkExtra::away);
            s.bad.forEach(m -> {
                if (m.isAlive()) away(m);
            });
            if (s.kind.equals("trader")) MobSystem.place(s.p.server, TRADER, "firstmark:old_waystation");
            return true;
        }

        /** Walks a creature along the road and says whether it is there. */
        private static void walk(ServerLevel level, Scene s, WkMob m, double speed) {
            if (s.age % 20 != 0) return;
            Spot here = near(s.spot.way, m.position());
            Vec3 to = along(level, here.way, here.i, s.step * 9);
            if (to == null) s.step = -s.step;
            else m.getNavigation().moveTo(to.x, to.y, to.z, speed);
        }

        private static final String[][] NEWS = {{"buried_sun", "The noon is warmer. My tomatoes have started giving me orders."}, {"last_migration", "A town walked past us on Tuesday. It said good morning."}, {"sleeping_kingdom", "I slept. All night. I woke up and thought somebody had stolen something."},
                {"bone_orchard", "My grandmother's stone has her name back. She would complain about the spelling."}, {"borrowed_moon", "Bright nights now. The owl has asked for curtains."}, {"seventh_expedition", "Three men in three hats told me three endings to the same war. I bought them all lunch."},
                {"false_heaven", "Somebody has had a baby! In the valley! It is very loud and everybody goes to listen."}, {"museum", "I found the museum. There is a glass case with my hat in it. I am still wearing the hat."}, {"workshop", "They say the workshop has a light on. They say it like it is good news, so I will too."}};

        /** What people on the road have heard: mostly about worlds somebody has settled. */
        private static String news(ServerPlayer p) {
            List<String> all = new ArrayList<>(List.of("Evening. Road is clear to the last lamp. After that, sing.", "Seen a goose? No? Good. Neither have we.", "If the ground shakes, get off the road. If it shakes a lot, get on."));
            for (String[] n : NEWS) if (!Facts.get(p.server, n[0] + ":resolution").equals(Facts.UNKNOWN)) for (int i = 0; i < 2; i++) all.add(n[1]);
            return all.get(p.getRandom().nextInt(all.size()));
        }

        private static void talk(WkMob m, String text) {
            m.say(text);
        }

        private static boolean watch(ServerLevel level, Scene s) {
            for (WkMob m : s.good) {
                walk(level, s, m, .9);
                if (s.age % 30 != 0) continue;
                WkMob foe = level.getEntitiesOfClass(WkMob.class, m.getBoundingBox().inflate(9), f -> f.isAlive() && f.kind().equals("mob") && f.getTarget() instanceof ServerPlayer).stream().min(Comparator.comparingDouble(m::distanceToSqr)).orElse(null);
                if (foe == null) continue;
                m.getNavigation().moveTo(foe, 1.2);
                if (m.distanceTo(foe) > 3.5) continue;
                foe.hurt(level.damageSources().mobAttack(m), foe.getMaxHealth() * .3f);
                Fx.popup(level, foe.position().add(0, 2.4, 0), "OI!", 0xF2B950, 1.2f);
                Fx.sound(level, foe.position(), Sounds.get("sfx.bonk"), 1, 1);
            }
            if (!s.won && s.good.getFirst().distanceTo(s.p) < 7) {
                s.won = true;
                s.age = -900;
                talk(s.good.getFirst(), news(s.p));
            }
            return false;
        }

        private static boolean trader(ServerLevel level, Scene s) {
            return s.age > 1200 && level.getNearestPlayer(s.goal.x, s.goal.y, s.goal.z, 40, false) == null;
        }

        private static boolean ambush(ServerLevel level, Scene s) {
            WkMob t = s.good.getFirst();
            if (s.won) return false;
            if (s.age % 60 == 0 && s.p.distanceTo(t) < 34) {
                talk(t, List.of("They want my hat! It is not even a good hat!", "Anybody! Anybody with a weapon!", "I have a very important cheese in there!").get(s.p.getRandom().nextInt(3)));
                s.bad.forEach(m -> {
                    if (m.isAlive() && m.getTarget() == null && Hooks.mayHurt(m, s.p)) m.setTarget(s.p);
                });
            }
            if (s.bad.stream().anyMatch(m -> m.isAlive() && !m.isRemoved())) return false;
            thank(s, "You did that as if it was nothing. Here. No, take it. It is most of the cheese money.");
            return false;
        }

        private static boolean company(ServerLevel level, Scene s) {
            WkMob t = s.good.getFirst();
            if (s.won) return false;
            if (s.age == 400) talk(t, news(s.p));
            if (s.age == 40) talk(t, "Are you going my way? It is only as far as the next bend, and I do not like the next bend.");
            if (s.age % 10 == 0 && t.distanceTo(s.p) < 24) {
                if (t.distanceTo(s.p) > 3) t.getNavigation().moveTo(s.p, 1.25);
                level.sendParticles(ParticleTypes.WAX_ON, s.goal.x, s.goal.y + 1.5, s.goal.z, 8, .4, 1.4, .4, 0);
            }
            if (s.bad.isEmpty() && t.position().distanceTo(s.goal) < 34 && t.distanceTo(s.p) < 20) {
                for (int i = 0; i < (Spawner.newcomers(level) ? 1 : 2); i++) s.bad.add(guest(level, "firstmark:footpad", s.goal.add(i * 3 - 1.5, 0, 2)));
                s.bad.removeIf(Objects::isNull);
                s.bad.forEach(m -> m.setTarget(s.p));
                talk(t, "I said so. I said I did not like the bend.");
            }
            if (t.position().distanceTo(s.goal) < 7 && s.bad.stream().noneMatch(m -> m.isAlive() && !m.isRemoved())) thank(s, "That was much nicer than being robbed. I will tell everybody your name. What is your name?");
            return false;
        }

        private static void thank(Scene s, String text) {
            s.won = true;
            s.age = 0;
            talk(s.good.getFirst(), text);
            Fx.popup(s.p.serverLevel(), s.good.getFirst().position().add(0, 2.6, 0), "THANK YOU!", 0xFFD27A, 1.6f);
            Hooks.run(s.p, List.of("give:worldkeepers:coin*" + (6 + s.p.getRandom().nextInt(5)), "xp:70"));
            Feats.count(s.p, "firstmark:good_company", 1);
        }

        private static boolean race(ServerLevel level, Scene s) {
            WkMob pony = s.good.getFirst(), rider = s.good.getLast();
            if (s.won) return false;
            if (s.age == 20) talk(rider, "Race you to the light! Bess is old. I am older. That makes it fair.");
            if (s.age < 100) {
                s.p.serverLevel().sendParticles(ParticleTypes.END_ROD, s.goal.x, s.goal.y + 3, s.goal.z, 6, .3, 3, .3, .01);
                pony.getNavigation().stop();
                if (s.p.distanceTo(pony) > 22) return true;
                if (s.age % 20 == 0 && s.age >= 40) Fx.popup(level, pony.position().add(0, 3.4, 0), s.age == 80 ? "GO!" : String.valueOf(3 - (s.age - 20) / 20), 0xFFD27A, 2);
                return false;
            }
            if (s.age % 5 == 0) level.sendParticles(ParticleTypes.END_ROD, s.goal.x, s.goal.y + 3, s.goal.z, 6, .3, 3, .3, .01);
            Vec3 now = point(s.spot.way, s.at), next = point(s.spot.way, s.at + s.step);
            if (now == null || next == null) return true;
            s.at += s.step * .285 / Math.max(.5, now.distanceTo(next));
            Vec3 to = point(s.spot.way, s.at);
            if (to == null) return true;
            Vec3 d = next.subtract(now);
            float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
            pony.moveTo(to.x, to.y, to.z, yaw, 0);
            pony.setYBodyRot(yaw);
            pony.walkAnimation.setSpeed(1);
            if (s.p.position().distanceTo(s.goal) < 4.5) thank(s, "Beaten! By feet! Do not tell Bess, she thinks it was a draw.");
            else if (to.distanceTo(s.goal) < 3) {
                s.won = true;
                s.age = 0;
                talk(rider, "Ha! Bess wants you to know that she was not even trying.");
            }
            return false;
        }
    }

    // --- what the roads look like -----------------------------------------------------------------------------------
    /** Kerbs and worn wheel tracks near the city, gravel and ruts further out, two lines in the grass at the end of the map. */
    private static final class Paving implements WorldSystem.Paver {
        private static double noise(int x, int z) {
            return (Mth.getSeed(x, 0, z) >>> 16 & 1023) / 1023.;
        }

        private static void put(WorldGenLevel level, int x, int y, int z, BlockState s) {
            level.setBlock(new BlockPos(x, y, z), s, 2);
        }

        @Override
        public boolean column(WorldGenLevel level, int x, int y, int z, double side, double along, double far, boolean bridge) {
            double s = Math.abs(side), n = noise(x, z), wave = Math.sin(along * .21) + Math.sin(along * .083 + 2);
            BlockState cobble = Firstmark.block("firstmark:road_cobble"), kerb = Firstmark.block("firstmark:road_kerb"), track = Firstmark.block("firstmark:kept_road"), rut = Firstmark.block("firstmark:rut");
            boolean wheel = Math.abs(s - 1.25) < .5;
            if (bridge) return bridge(level, x, y, z, s, along, wheel ? track : cobble, kerb);
            BlockState put = null;
            if (far < 280) put = s < 2.3 ? wheel ? track : cobble : s < 3.25 ? kerb : null;
            else if (far < 680) put = s < 2.3 ? wheel ? rut : n < .12 ? cobble : Blocks.GRAVEL.defaultBlockState() : s < 3.2 && wave > -.4 && n > .12 ? kerb : s < 3.2 ? Blocks.COARSE_DIRT.defaultBlockState() : null;
            else if (wheel) put = n < .85 ? rut : Blocks.COARSE_DIRT.defaultBlockState();
            else if (s < .8) put = n < .25 ? Blocks.COARSE_DIRT.defaultBlockState() : Blocks.GRASS_BLOCK.defaultBlockState();
            else if (s < 2.6) put = wave > .5 && n < .6 ? cobble : n < .55 ? Blocks.DIRT_PATH.defaultBlockState() : null;
            if (put != null) put(level, x, y, z, put);
            if (s < 3.3) for (int k = 1; k < 5; k++) {
                BlockState above = level.getBlockState(new BlockPos(x, y + k, z));
                if (!above.isAir() && !above.is(Blocks.LANTERN) && (above.canBeReplaced() || above.is(BlockTags.LEAVES) || above.is(BlockTags.LOGS) || above.is(BlockTags.FLOWERS))) put(level, x, y + k, z, Blocks.AIR.defaultBlockState());
            }
            return true;
        }

        private static boolean bridge(WorldGenLevel level, int x, int y, int z, double s, double along, BlockState deck, BlockState kerb) {
            if (s > 3.3) return true;
            BlockState stone = Blocks.STONE_BRICKS.defaultBlockState();
            put(level, x, y, z, s < 2.3 ? deck : kerb);
            for (int k = 1; k < 5; k++) put(level, x, y + k, z, Blocks.AIR.defaultBlockState());
            if (s >= 2.3) {
                boolean post = (int) along % 9 == 4;
                put(level, x, y + 1, z, post ? stone : Firstmark.block("firstmark:road_cobble_wall"));
                if (post && s > 2.7) put(level, x, y + 2, z, Firstmark.block("firstmark:brass_lamp"));
            }
            double u = Math.abs(along % 9 - 4.5);                                      // 0 in the middle of an arch, 4.5 at a pier
            int thick = 1 + (int) Math.round(3 * Math.pow(u / 4.5, 3));
            for (int k = 1; k <= thick; k++) put(level, x, y - k, z, stone);
            if (u > 3.4) for (int k = thick + 1; k < 40; k++) {
                BlockState under = level.getBlockState(new BlockPos(x, y - k, z));
                if (!under.isAir() && under.getFluidState().isEmpty() && !under.canBeReplaced()) break;
                put(level, x, y - k, z, k % 5 == 0 ? Firstmark.block("firstmark:road_cobble") : stone);
            }
            return true;
        }

        @Override
        public void post(WorldGenLevel level, BlockPos at, int index, double dx, double dz, double far) {
            boolean ew = Math.abs(dx) > Math.abs(dz);
            int x = at.getX(), y = at.getY() + 1, z = at.getZ(), i = Math.floorMod(index, 8);
            if (index % 8 == 0) put(level, x, y, z, Firstmark.block("firstmark:milestone"));
            else if (far < 280 ? i % 2 == 0 : far < 680 ? i == 4 : index % 24 == 4) {
                put(level, x, y, z, Firstmark.block("firstmark:road_cobble_wall"));
                put(level, x, y + 1, z, Firstmark.block("firstmark:oak_frame"));
                put(level, x, y + 2, z, Firstmark.block("firstmark:oak_frame"));
                put(level, x, y + 3, z, Firstmark.block(far > 680 ? "firstmark:brass_lamp_off" : "firstmark:brass_lamp"));
            } else if (i == 3) row(level, at, ew, 1, Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
            else if (i == 5) {
                put(level, x, y, z, Blocks.OAK_FENCE.defaultBlockState());
                put(level, x, y + 1, z, Blocks.OAK_FENCE.defaultBlockState());
                put(level, x, y + 2, z, Firstmark.block("firstmark:arm_worn_" + (ew ? "x" : "z")));
            } else if (i == 1) row(level, at, ew, 3, far < 280 ? Firstmark.block("firstmark:clipped_hedge").trySetValue(LeavesBlock.PERSISTENT, true) : Firstmark.block("firstmark:road_cobble_wall"));
            else if (i == 7 && far < 680) tree(level, x, y, z, index % 3 == 0);
        }

        /** Only where the ground is level, so nothing floats. */
        private static void row(WorldGenLevel level, BlockPos at, boolean ew, int half, BlockState s) {
            for (int k = -half; k <= half; k++) {
                BlockPos q = at.offset(ew ? k : 0, 0, ew ? 0 : k);
                if (level.getBlockState(q).canOcclude() && level.getBlockState(q.above()).canBeReplaced()) level.setBlock(q.above(), s, 2);
            }
        }

        private static void tree(WorldGenLevel level, int x, int y, int z, boolean cherry) {
            BlockState log = (cherry ? Blocks.CHERRY_LOG : Blocks.OAK_LOG).defaultBlockState().setValue(RotatedPillarBlock.AXIS, net.minecraft.core.Direction.Axis.Y), leaf = (cherry ? Blocks.CHERRY_LEAVES : Blocks.OAK_LEAVES).defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
            for (int i = -2; i <= 2; i++) for (int j = 3; j <= 7; j++) for (int k = -2; k <= 2; k++)
                if (i * i + k * k + (j - 5) * (j - 5) * 1.3 <= 5.2 && level.getBlockState(new BlockPos(x + i, y + j, z + k)).canBeReplaced()) put(level, x + i, y + j, z + k, leaf);
            for (int j = 0; j < 5; j++) put(level, x, y + j, z, log);
        }
    }
}
