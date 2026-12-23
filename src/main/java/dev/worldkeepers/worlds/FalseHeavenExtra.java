package dev.worldkeepers.worlds;

import com.google.gson.JsonObject;
import dev.worldkeepers.combat.Vis;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.Danger;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.ui.Feats;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.*;

import static dev.worldkeepers.worlds.FalseHeaven.*;

/** The toys, the people who cannot stop, the stroke of the Great Bell, and a ball game that has been four all since the founding. */
public final class FalseHeavenExtra {
    /** The health at which this phase of a boss ends. No ring reaches below it. */
    static float phaseFloor(WkMob m) {
        List<JsonObject> phases = Content.objects(m.json(), "phases");
        return m.phase() + 1 < phases.size() ? (float) Content.num(phases.get(m.phase() + 1), "at", 0) * m.getMaxHealth() : 0;
    }

    /** What has to wait on a creature so that one ring does all it can. */
    public static float enough(WkMob m) {
        return (m.getHealth() - phaseFloor(m)) / LANDS;
    }

    public static boolean warned(ServerLevel level, ServerPlayer p) {
        return FalseHeaven.warned(level, p, p.position(), 12);
    }

    private static final String NS = "false_heaven:";
    private static final int GOLD = 0xE7B84A, PALE = 0xF3ECDD, RED = 0xB8433A, SKY = 0x8FD0F0;
    /** Who stands where and says what, over and over, and what they say once it may be over. Words go round, one speaker after the other. */
    private record Loop(String point, int every, Set<String> who, String[] before, String[] after) {}

    private static final List<Loop> LOOPS = List.of(
            new Loop("lunch", 70, Set.of("luncher"), new String[]{"To the founders!", "More pie?", "I could not possibly.", "Go on.", "Well. If you insist."}, new String[]{"That was lunch.", "It was a good lunch.", "Shall we walk?"}),
            new Loop("goodbye", 60, Set.of("waver"), new String[]{"Goodbye, then!", "Goodbye!", "No, you first.", "I could not.", "Write to us!", "We will! Goodbye!"}, new String[]{"I am going now.", "Yes. So am I.", "You are still here.", "It is a nice evening for it."}),
            new Loop("one_leaf", 90, Set.of("sweeper"), new String[]{"One more leaf.", "Any moment now.", "It moved. Did you see? No.", "I have my broom ready."}, new String[]{"It came down. Look at it.", "I think I will leave it there."}),
            new Loop("photograph", 80, Set.of("photographer", "sitter"), new String[]{"Hold still.", "We are.", "One more, for safety.", "My nose itches.", "Nobody blink.", "It has been four hundred years."}, new String[]{"Click.", "Was that it?", "You blinked.", "Oh, let us have it anyway."}));
    private static final String[] SATED = {"I am full.", "So am I. Good heavens.", "What time is it?", "Time. Listen to him.", "I think I should like to go home."};
    /** Notes of the choir, and the tune they had stopped in the middle of. */
    private static final float[] CHORD = {.707f, .891f, 1.059f, 1.414f}, TUNE = {1.059f, .891f, .794f, 1.189f, 1.335f, .794f, .707f};

    private static final Map<UUID, Double> TOP = new HashMap<>();
    private static final Set<UUID> RISING = new HashSet<>();
    /** Far enough back that the bell of a brand new world is not taken for one that is still sounding. */
    private static long stroke = -1000;

    private FalseHeavenExtra() {}

    static void init() {
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
            TOP.clear();
            RISING.clear();
            stroke = -1000;
            Fives.now = null;
            Fives.keep = 0;
        });
        // The road leads north and the tower is taller than an eye looks by itself.
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((p, from, to) -> {
            if (!here(to)) return;
            Sched.in(2, () -> {
                BlockPos at = point(to, "first_sight");
                if (at != null && !p.isRemoved() && p.level() == to && at.closerThan(p.blockPosition(), 12)) p.teleportTo(to, p.getX(), p.getY(), p.getZ(), 180, -13);
            });
        });
        ServerTickEvents.END_WORLD_TICK.register(level -> {
            if (here(level)) turn(level);
        });
        Hooks.onSignal((p, id, n) -> {
            if (!id.startsWith(NS)) return;
            switch (id.substring(NS.length())) {
                case "fives_start" -> Fives.start(p);
                case "one_ring" -> Feats.earn(p, NS + "once_is_enough");
                case "balanced" -> Feats.earn(p, NS + "all_square");
                default -> {}
            }
        });
        Facts.onChange((server, key, old, now) -> {
            if (key.equals(NS + "prudence_alive") && now.equals("yes")) for (ServerPlayer p : server.getPlayerList().getPlayers()) if (here(p.level())) Feats.earn(p, NS + "nineteen_and_one");
        });
        // The encores. Every one of them can be walked out of.
        Hooks.attack(NS + "peal", (m, t, a, tick) -> {
            ServerLevel level = (ServerLevel) m.level();
            if (tick % 22 == 0) {
                Vec3 at = t.position().add(tick == 0 ? Vec3.ZERO : t.getDeltaMovement().multiply(8, 0, 8));
                int n = tick / 22;
                Danger.ring(level, at, 4.2, 20, 0xD2A35A);
                Fx.sound(level, at, Sounds.get("sfx.bell"), .8f, 1.6f - n * .15f);
                Sched.in(20, () -> {
                    if (!m.isAlive()) return;
                    Fx.popup(level, at.add(0, 2, 0), "DONG!", GOLD, 1.4f + n * .2f);
                    Fx.sound(level, at, Sounds.get("sfx.bell"), 1.8f, .8f - n * .08f);
                    Vis.pillar(level, at, 4, 14, 0xD2A35A, 10);
                    Fx.shake(level, at, 20, 1, 8);
                    for (ServerPlayer p : players(level, at, 4.4)) m.strike(p, .8, a);
                });
            }
            return tick >= 110;
        });
        Hooks.attack(NS + "clap", (m, t, a, tick) -> {
            ServerLevel level = (ServerLevel) m.level();
            if (tick % 30 == 0 && tick < 90) {
                Vec3 at = t.position();
                double yaw = Math.round(m.getYRot() / 90) * 90 + (tick % 60 == 0 ? 0 : 90);
                Vec3 dir = Vec3.directionFromRotation(0, (float) yaw), side = new Vec3(-dir.z, 0, dir.x), from = at.subtract(dir.scale(15));
                Danger.line(level, from, yaw, 30, 5, 26, 0xF3E2CC);
                for (int s = -1; s <= 1; s += 2) Vis.wall(level, at.add(side.scale(s * 7)), (float) yaw + 90, 30, 9, 0xF3E2CC, 26);
                Sched.in(26, () -> {
                    if (!m.isAlive()) return;
                    Vis.wall(level, at, (float) yaw + 90, 30, 11, GOLD, 10);
                    Fx.popup(level, at.add(0, 3, 0), "CLAP!", GOLD, 2.4f);
                    Fx.sound(level, at, Sounds.get("sfx.thud"), 2, .8f);
                    Fx.shake(level, at, 40, 2, 12);
                    for (ServerPlayer p : players(level, at, 17)) if (Math.abs(p.position().subtract(at).dot(side)) < 2.7) {
                        m.strike(p, 1.1, a);
                        Fx.push(p, new Vec3(0, .7, 0));
                    }
                });
            }
            return tick >= 100;
        });
        Hooks.attack(NS + "cage", (m, t, a, tick) -> {
            ServerLevel level = (ServerLevel) m.level();
            Vec3 at = t.position();
            double gap = level.random.nextDouble() * Math.PI * 2;
            for (int i = 0; i < 28; i++) {
                double q = i * Math.PI / 14;
                if (Math.abs(net.minecraft.util.Mth.wrapDegrees(Math.toDegrees(q - gap))) < 34) continue;
                for (int y = 0; y < 3; y++) {
                    BlockPos b = BlockPos.containing(at.add(Math.cos(q) * 4.6, y, Math.sin(q) * 4.6));
                    if (level.getBlockState(b).isAir()) Falls.of(level).swap(level, b, net.minecraft.world.level.block.Blocks.IRON_BARS.defaultBlockState(), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 70);
                }
            }
            Fx.sound(level, at, Sounds.get("sfx.clank"), 2, .6f);
            Fx.popup(level, at.add(Math.cos(gap) * 4.6, 1.6, Math.sin(gap) * 4.6), "OUT HERE", 0x7FAE78, 1.1f);
            Danger.ring(level, at, 4.4, 46, 0xB8433A);
            Sched.in(46, () -> {
                if (!m.isAlive()) return;
                Vis.pillar(level, at, 4.4f, 16, 0x8A8494, 10);
                Fx.popup(level, at.add(0, 2, 0), "THERE.", RED, 2);
                Fx.shake(level, at, 24, 1.8f, 12);
                for (ServerPlayer p : players(level, at, 4.6)) m.strike(p, 1.5, a);
            });
            return true;
        });
        Hooks.attack(NS + "gild", (m, t, a, tick) -> {
            ServerLevel level = (ServerLevel) m.level();
            WkMob friend = creatures(level, m.position(), 14).stream().filter(o -> o != m && o.kind().equals("mob") && !is(o, "gilder") && o.getTarget() != null).min(Comparator.comparingDouble(m::distanceToSqr)).orElse(null);
            if (friend == null) return true;
            Fx.line(level, ParticleTypes.WAX_ON, m.getEyePosition(), friend.getEyePosition(), .4);
            friend.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200, 1));
            friend.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 0));
            soothe(friend);
            Fx.popup(level, friend.getEyePosition(), "GOOD AS NEW", GOLD, 1.2f);
            return true;
        });
    }

    /** One tick of the city. */
    public static void turn(ServerLevel level) {
        Fives.tick(level);
        if (level.getGameTime() % 2 == 0) for (ServerPlayer p : level.players()) hang(level, p);
        if (level.getGameTime() % 10 != 0 || level.players().isEmpty()) return;
        people(level);
        // Several people may have been given one, and it is needed once.
        if (rung(level.getServer())) for (ServerPlayer p : level.players()) p.getInventory().clearOrCountMatchingItems(s -> s.is(item("great_clapper")), -1, p.inventoryMenu.getCraftSlots());
        for (ServerPlayer p : level.players()) for (WkMob m : creatures(level, p.position(), 60)) if (is(m, "bellkeeper") || is(m, "hand_of_renewal") || is(m, "iron_frame")) gilt(level, m);
    }

    /** Whoever keeps things from ending is covered in gold, and loses a coat of it with every phase. */
    private static void gilt(ServerLevel level, WkMob m) {
        for (int coat = 1; coat <= 2; coat++) {
            boolean on = m.phase() < coat;
            if (m.shows("gilt" + coat) == on) continue;
            m.show("gilt" + coat, on);
            if (on) continue;
            m.show("grey", true);
            Vec3 at = m.getBoundingBox().getCenter();
            Fx.popup(level, at.add(0, m.getBbHeight() * .6, 0), "KRRRSH", GOLD, 2.4f);
            Fx.sound(level, at, Sounds.get("sfx.crack"), 2, .6f);
            Fx.shake(level, at, 30, 1.6f, 14);
            level.sendParticles(ParticleTypes.WAX_ON, at.x, at.y, at.z, 80, m.getBbWidth() / 2, m.getBbHeight() / 2, m.getBbWidth() / 2, 1);
            for (int i = 0; i < 9; i++) {
                double a = i * Math.PI * 2 / 9, r = m.getBbWidth() * .7 + .8;
                BlockPos q = BlockPos.containing(at.x + Math.cos(a) * r, m.getY() + m.getBbHeight() * .8, at.z + Math.sin(a) * r);
                if (level.getBlockState(q).isAir()) {
                    FallingBlockEntity f = FallingBlockEntity.fall(level, q, block(i % 2 == 0 ? "gilt_bell_slab" : "cracked_gilt").defaultBlockState());
                    f.disableDrop();
                    Fx.launch(f, new Vec3(Math.cos(a) * .2, .25, Math.sin(a) * .2));
                }
            }
        }
        if (m.phase() == 0 && m.shows("grey")) m.show("grey", false);
    }

    private static boolean rung(net.minecraft.server.MinecraftServer s) {
        return Facts.get(s, NS + "bell").equals("hung");
    }

    // --- toys ---------------------------------------------------------------------------------------------------------

    static void tick(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        UUID id = p.getUUID();
        boolean in = level.getBlockState(p.blockPosition()).is(block("rising_water")) || level.getBlockState(BlockPos.containing(p.getEyePosition())).is(block("rising_water"));
        if (in) {
            if (RISING.add(id)) Fx.sound(level, p.position(), Sounds.get("minecraft:entity.player.splash.high_speed"), .6f, 1.4f);
            // The client moves the player, so it is told in the client's own words.
            p.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 8, p.isShiftKeyDown() ? 1 : 15, true, false, false));
            p.resetFallDistance();
            if (p.tickCount % 2 == 0) level.sendParticles(ParticleTypes.BUBBLE_POP, p.getX(), p.getY() + .4, p.getZ(), 4, .5, .8, .5, .05);
            if (p.getY() > level.getMaxBuildHeight() - 84 && !level.getBlockState(p.blockPosition().above(3)).is(block("rising_water"))) sky(level, p);
        } else if (RISING.remove(id)) {
            p.removeEffect(MobEffects.LEVITATION);
            p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 16, 0, true, false, false));
        }
        // A long dive: from the crown down to the hands, in one go.
        if (p.onGround() || in || p.getAbilities().flying || p.isFallFlying()) TOP.remove(id);
        else TOP.merge(id, p.getY(), Math::max);
        if (TOP.getOrDefault(id, -999.) - p.getY() > 190) {
            TOP.remove(id);
            Feats.earn(p, NS + "long_way_down");
        }
        if (p.fallDistance > 2 && p.tickCount % 3 == 0 && p.getDeltaMovement().y < -.9) level.sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY() + 1, p.getZ(), 2, .3, .5, .3, .01);
        if (p.tickCount % 40 == 0 && p.getY() > level.getMaxBuildHeight() - 160) {
            BlockPos top = point(level, "everwell_top");
            if (top != null && top.closerThan(p.blockPosition(), 24)) Feats.earn(p, NS + "ninety_one_steps");
        }
    }

    /** The end of the four falls that never found out where the sky ends. */
    private static void sky(ServerLevel level, ServerPlayer p) {
        p.removeEffect(MobEffects.LEVITATION);
        Fx.launch(p, new Vec3(p.getLookAngle().x * .8, -.7, p.getLookAngle().z * .8));
        p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 60, 0, true, false, false));
        Fx.popup(level, p.getEyePosition().add(0, .8, 0), "BONK!", SKY, 2.4f);
        Fx.sound(level, p.position(), Sounds.get("sfx.bonk"), 1.4f, .7f);
        Fx.shake(level, p.position(), 8, 1.6f, 10);
        p.displayClientMessage(Component.literal("It is painted. Quite well, on the whole."), true);
        Feats.earn(p, NS + "head_on_heaven");
    }

    /** Whatever falls, hangs. Arrows that missed wait for somebody to miss them. */
    private static void hang(ServerLevel level, ServerPlayer p) {
        AABB near = p.getBoundingBox().inflate(40);
        for (ItemEntity i : level.getEntitiesOfClass(ItemEntity.class, near, i -> i.tickCount > 6 && !i.getTags().contains("let_go"))) {
            if (!i.isNoGravity()) {
                i.setNoGravity(true);
                i.setDeltaMovement(i.getDeltaMovement().scale(.25));
            }
            Vec3 to = p.position().add(0, .8, 0).subtract(i.position());
            if (to.length() < 3.5 && !i.hasPickUpDelay()) i.setDeltaMovement(to.normalize().scale(.22));
        }
        int waiting = 0;
        for (AbstractArrow a : level.getEntitiesOfClass(AbstractArrow.class, near, a -> a.getOwner() instanceof ServerPlayer && !a.getTags().contains("rung"))) {
            if (a.getTags().contains("waits")) {
                if (++waiting > 48) a.discard();
                else if (level.getGameTime() % 20 == 0) level.sendParticles(ParticleTypes.WAX_OFF, a.getX(), a.getY(), a.getZ(), 1, .1, .1, .1, 0);
            } else if (a.tickCount > 16 && a.getDeltaMovement().lengthSqr() > .2) {
                a.addTag("waits");
                a.setNoGravity(true);
                a.setNoPhysics(true);
                a.setDeltaMovement(a.getDeltaMovement().normalize().scale(.004));
                a.hasImpulse = true;
            }
        }
    }

    /** A bell has rung: things drop at the ringer's feet, arrows remember where they were going. */
    static void rung(ServerLevel level, Vec3 at, double r, ServerPlayer by, int fell) {
        for (ItemEntity i : level.getEntitiesOfClass(ItemEntity.class, AABB.ofSize(at, r * 2, r * 2, r * 2))) {
            i.addTag("let_go");
            i.setNoGravity(false);
            if (by != null) Fx.launch(i, by.position().subtract(i.position()).scale(.09).add(0, .25, 0));
        }
        List<WkMob> foes = creatures(level, at, 26).stream().filter(m -> m.getTarget() != null || m.kind().contains("boss")).toList();
        int k = 0;
        for (AbstractArrow a : level.getEntitiesOfClass(AbstractArrow.class, AABB.ofSize(at, 60, 60, 60), a -> a.getTags().contains("waits"))) {
            a.removeTag("waits");
            a.addTag("rung");
            a.setNoPhysics(false);
            WkMob foe = foes.isEmpty() ? null : foes.get(k++ % foes.size());
            if (foe == null) a.setNoGravity(false);
            else {
                Vec3 to = foe.getBoundingBox().getCenter().subtract(a.position()).normalize();
                a.shoot(to.x, to.y, to.z, 2.6f, 0);
                Fx.line(level, ParticleTypes.WAX_ON, a.position(), a.position().add(to.scale(3)), .5);
            }
        }
        Fives.rung(level, at, r);
        if (by == null) return;
        if (fell >= 8) Feats.earn(by, NS + "eight_at_one_stroke");
        BlockPos dog = point(level, "old_dog"), lunch = point(level, "lunch");
        if (dog != null && dog.getCenter().distanceTo(at) < 8) goodDog(level, dog, by);
        if (lunch != null && lunch.getCenter().distanceTo(at) < 13) {
            List<WkMob> guests = guests(level, lunch, Set.of("luncher"));
            for (int i = 0; i < guests.size(); i++) {
                WkMob g = guests.get(i);
                String s = SATED[i % SATED.length];
                Sched.in(10 + i * 34, () -> g.say(s));
            }
            if (Keeper.of(by).sub("heaven").getBoolean("lunch")) return;
            Keeper.of(by).sub("heaven").putBoolean("lunch", true);
            Hooks.run(by, List.of("give:false_heaven:founders_pie*3", "give:false_heaven:damask_napkin*2"));
            Feats.earn(by, NS + "lunch_is_over");
        }
    }

    private static void goodDog(ServerLevel level, BlockPos at, ServerPlayer by) {
        for (BlockPos q : BlockPos.betweenClosed(at.offset(-4, -2, -4), at.offset(4, 2, 4))) if (level.getBlockState(q).is(block("old_dog"))) {
            BlockPos d = q.immutable();
            Fx.popup(level, d.getCenter().add(0, .8, 0), "...hff.", PALE, 1.2f);
            level.sendParticles(ParticleTypes.HEART, d.getX() + .5, d.getY() + 1, d.getZ() + .5, 3, .3, .2, .3, 0);
            Sched.in(50, () -> {
                level.setBlockAndUpdate(d, block("dogs_basket").withPropertiesOf(level.getBlockState(d)));
                level.sendParticles(ParticleTypes.END_ROD, d.getX() + .5, d.getY() + .6, d.getZ() + .5, 40, .3, .3, .3, .06);
                Fx.sound(level, d.getCenter(), Sounds.get("sfx.hum_1"), 1, 1);
            });
        }
        // Everyone who comes may say goodbye once.
        if (Keeper.of(by).sub("heaven").getBoolean("dog")) return;
        Keeper.of(by).sub("heaven").putBoolean("dog", true);
        by.displayClientMessage(Component.literal("He looks at you, sighs, and is asleep. Really asleep. Under his cushion is everything he ever buried."), false);
        Hooks.run(by, List.of("give:minecraft:bone*3", "give:false_heaven:held_breath*1", "give:false_heaven:gold_thread*4", "give:minecraft:diamond*2", "xp:300"));
        Feats.earn(by, NS + "good_dog");
    }

    // --- people who cannot stop ---------------------------------------------------------------------------------------

    private static List<WkMob> guests(ServerLevel level, BlockPos at, Set<String> who) {
        return creatures(level, at.getCenter(), 14).stream().filter(m -> who.contains(m.contentId().substring(NS.length()))).sorted(Comparator.comparing(WkMob::getUUID)).toList();
    }

    /** The same words again and again, and one note that was never let go. */
    private static void people(ServerLevel level) {
        long t = level.getGameTime();
        boolean over = rung(level.getServer());
        BlockPos choir = point(level, "choir");
        for (Loop l : LOOPS) {
            int every = over ? l.every * 3 : l.every;
            BlockPos at = t % every == 0 ? point(level, l.point) : null;
            if (at == null || players(level, at.getCenter(), 30).isEmpty()) continue;
            List<WkMob> who = guests(level, at, l.who);
            String[] words = over ? l.after : l.before;
            int line = (int) (t / every % words.length);
            for (WkMob m : who) who.stream().max(Comparator.comparingDouble(o -> o.distanceToSqr(m))).filter(o -> o != m).ifPresent(o -> turn(m, o.position()));
            if (!who.isEmpty()) who.get(line % who.size()).say(words[line]);
        }
        if (choir == null || players(level, choir.getCenter(), 44).isEmpty()) return;
        List<WkMob> singers = creatures(level, choir.getCenter(), 10).stream().filter(m -> is(m, "chorister")).toList();
        if (singers.isEmpty() || t % (over ? 10 : 30) != 0) return;
        WkMob s = singers.get((int) (t / 10 % singers.size()));
        float pitch = over ? TUNE[(int) (t / 10 % TUNE.length)] : CHORD[(int) (t / 30 % CHORD.length)];
        if (over && t / 10 % 14 >= TUNE.length) return;
        level.playSound(null, s.blockPosition(), over ? SoundEvents.NOTE_BLOCK_CHIME.value() : SoundEvents.NOTE_BLOCK_FLUTE.value(), net.minecraft.sounds.SoundSource.RECORDS, 1.2f, pitch);
        level.sendParticles(ParticleTypes.NOTE, s.getX(), s.getEyeY() + .7, s.getZ(), 1, 0, 0, 0, pitch / 2);
        if (!over) Fx.popup(level, s.getEyePosition().add(0, .5, 0), "aaaaaaa", PALE, .7f);
    }

    private static void turn(WkMob m, Vec3 to) {
        Vec3 d = to.subtract(m.position());
        m.setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z)));
        m.setYBodyRot(m.getYRot());
        m.setYHeadRot(m.getYRot());
    }

    // --- the stroke ---------------------------------------------------------------------------------------------------

    /**
     * The clapper goes in, and the Great Bell sounds for the first time in six hundred years. First everything stands still, then everything ends that could not.
     * Nothing is taken and no fact is set before the moment it matters, so whoever drops out in between simply hangs the clapper again.
     */
    static void stroke(ServerLevel level, ServerPlayer p) {
        if (stroke > level.getGameTime() - 460 && stroke <= level.getGameTime()) return;
        stroke = level.getGameTime();
        BlockPos floor = point(level, "great_bell");
        Vec3 bell = (floor == null ? p.blockPosition() : floor).getCenter().add(0, 7, 0);
        for (int i = 0; i < 3; i++) {
            int n = i;
            Sched.in(1 + i * 16, () -> {
                Fx.popup(level, bell, n < 2 ? "creeeak" : "CREEEAK", PALE, 1.4f + n * .5f);
                Fx.sound(level, bell, Sounds.get("sfx.clank"), 2, .5f - n * .08f);
                Fx.shake(level, bell, 40, .5f + n * .4f, 10);
            });
        }
        Sched.in(52, () -> {
            Fx.popup(level, bell, "DONG.", GOLD, 5);
            for (float pitch : new float[]{.25f, .5f, .75f}) Fx.sound(level, bell, Sounds.get("sfx.bell"), 6, pitch);
            for (int i = 0; i < 4; i++) Vis.ring(level, bell.add(0, 14 - i * 28, 0), 50 + i * 26, GOLD, 40 + i * 10);
            Vis.orb(level, bell, 30, 0xFFF4D0, 26);
            Vis.pillar(level, bell.add(0, -8, 0), 9, 130, 0xFFE9A0, 70);
            Fx.shake(level, bell, 200, 2.6f, 50);
            // The air itself rolls outwards over the roofs.
            Sched.repeat(16, 2, k -> {
                double r = 14 + k * 7;
                for (int i = 0; i < 40; i++) {
                    double a = i * Math.PI / 20 + k;
                    for (ServerPlayer o : level.players()) level.sendParticles(o, ParticleTypes.CLOUD, true, bell.x + Math.cos(a) * r, bell.y - 8 - k * 2.2, bell.z + Math.sin(a) * r, 2, 1, .6, 1, .02);
                }
            });
            for (int i = 1; i <= 8; i++) {
                BlockPos at = point(level, "bell_" + i);
                float pitch = 1.5f - i * .1f;
                if (at != null) Sched.in(10 + i * 6, () -> {
                    Vis.pillar(level, at.getBottomCenter(), 1.6f, 46, 0xFFE9A0, 40);
                    Vis.ring(level, at.getCenter(), 11, GOLD, 20);
                    for (ServerPlayer o : level.players()) Fx.sound(level, o.position().add(at.getCenter().subtract(o.position()).normalize().scale(9)), Sounds.get("sfx.bell"), 1, pitch);
                });
            }
            for (ServerPlayer o : level.players()) {
                Fx.flash(o, 0xD0FFFFFF, 26);
                Fx.music(o, null);
                Fx.tint(o, 0x38F3ECDD);
                o.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 50, 0, true, false, false));
                o.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 420, 0, true, false, false));
                for (WkMob m : creatures(level, o.position(), 70)) if (m.kind().equals("mob")) m.sit(130);
            }
        });
        Sched.in(122, () -> {
            for (ServerPlayer o : level.players()) Fx.title(o, Component.empty(), Component.literal("And then, for the first time in six hundred years, it is quiet."), 10, 44, 14);
        });
        Sched.in(182, () -> {
            boolean back = !p.isAlive() || p.hasDisconnected() || p.level() != level;
            int slot = back ? -1 : p.getInventory().findSlotMatchingItem(new ItemStack(item("great_clapper")));
            for (ServerPlayer o : level.players()) Fx.tint(o, 0);
            if (slot < 0) {
                stroke = -1000;
                return;
            }
            p.getInventory().removeItem(slot, 1);
            Facts.set(level.getServer(), NS + "bell", "hung");
            Fx.sound(level, bell, Sounds.get("sfx.whoosh"), 4, .4f);
            Fx.popup(level, bell, "...ahhh.", PALE, 3);
            ends(level, bell);
            for (ServerPlayer o : level.players()) Feats.earn(o, NS + "allowed_to_be_over");
        });
        Sched.in(440, () -> {
            for (ServerPlayer o : level.players()) if (rung(level.getServer())) Hooks.signal(o, "use:" + NS + "great_bell");
        });
    }

    private static void ends(ServerLevel level, Vec3 bell) {
        for (WkMob m : creatures(level, bell, 90)) {
            if (stuck(m)) m.say(SATED[level.random.nextInt(SATED.length)]);
            else if (m.kind().equals("mob") && m.getTarget() != null) lose(m, m.getMaxHealth() * 2, null);
        }
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3;
            MobSystem.spawn(level, NS + "long_dove", BlockPos.containing(bell.add(Math.cos(a) * 15, 4, Math.sin(a) * 15)));
        }
        Sched.repeat(24, 10, k -> {
            for (ServerPlayer o : level.players()) {
                Vec3 at = o.position();
                level.sendParticles(o, ParticleTypes.CHERRY_LEAVES, true, at.x, at.y + 9, at.z, 60, 13, 5, 13, 0);
                level.sendParticles(o, ParticleTypes.WHITE_ASH, true, at.x, at.y + 6, at.z, 50, 14, 6, 14, 0);
                if (k % 2 == 0) level.playSound(null, BlockPos.containing(at.add(level.random.nextInt(17) - 8, 2, level.random.nextInt(17) - 8)), k % 4 == 0 ? SoundEvents.CANDLE_EXTINGUISH : SoundEvents.CHERRY_LEAVES_FALL, net.minecraft.sounds.SoundSource.BLOCKS, 1.6f, .7f + level.random.nextFloat() * .3f);
            }
            // Gold comes off the tower in sheets.
            for (int i = 0; i < 4; i++) {
                double a = level.random.nextDouble() * Math.PI * 2, r = 22 + level.random.nextDouble() * 3;
                BlockPos q = BlockPos.containing(bell.x + Math.cos(a) * r, bell.y + level.random.nextInt(34) - 8, bell.z + Math.sin(a) * r);
                if (level.isLoaded(q) && level.getBlockState(q).isAir()) FallingBlockEntity.fall(level, q, block(i % 2 == 0 ? "gilt_bell_slab" : "cracked_gilt").defaultBlockState()).disableDrop();
            }
        });
    }

    private static boolean stuck(WkMob m) {
        return is(m, "chorister") || LOOPS.stream().anyMatch(l -> l.who.stream().anyMatch(w -> is(m, w)));
    }

    /** Players and locals of the ball game bruise only their pride. True: nothing happens to it. */
    static boolean untouched(ServerLevel level, WkMob m, DamageSource source) {
        if (stuck(m)) {
            if (source.getEntity() instanceof ServerPlayer && level.random.nextInt(3) == 0) m.say(is(m, "chorister") ? "Aaaa-OW-aaaa." : is(m, "luncher") ? "Careful. You will spill it." : "Not now. I am nearly finished.");
            return true;
        }
        if (!m.contentId().startsWith(NS + "fives_")) return false;
        if (source.getEntity() instanceof ServerPlayer p) Fives.hit(level, m, p);
        return true;
    }

    /** A match on any flat piece of ground, between two goals. */
    public static void match(ServerLevel level, BlockPos theirs, BlockPos ours, BlockPos middle) {
        Fives.start(level, theirs, ours, middle);
    }

    // --- Garden Fives -------------------------------------------------------------------------------------------------

    /**
     * First to five. The ball does not lie down, because nothing here does. Hit it and it goes where you look.
     * The court is measured between three marks, so it may stand at any angle.
     */
    private static final class Fives {
        private static final double WIDE = 4.2, TALL = 6, HALF = 15;
        private static final String[] THEIRS = {"Theirs. It happens. Not often, lately.", "Theirs. Clap, please, it costs nothing.", "Theirs. I have seen worse. I have seen everything, twice."};
        private static final String[] OURS = {"Yours! Something has happened! Write that down!", "Yours. Oh, I do like it when it moves.", "Yours! He was looking the other way. Since the founding."};
        private static final String[] CROWD = {"Oh! Something moved!", "Was that allowed?", "I had my eyes closed.", "Again! Again!", "Who is winning? Who was winning?", "I have waited so long for that."};
        /** Four wide, six high, one hexadecimal digit a row. */
        private static final String[] DIGITS = {"F9999F", "262227", "F11F8F", "F1711F", "88AF22", "F8F11F"};
        static Fives now;
        private static long keep;

        private final ServerLevel level;
        private final Vec3 mid, along, across;
        private final double length;
        private final Set<UUID> team = new HashSet<>();
        private final Map<UUID, Vec3> last = new HashMap<>();
        private final Map<WkMob, Integer> tired = new HashMap<>();
        private final WkMob ball;
        private final List<WkMob> locals = new ArrayList<>();
        private Vec3 v = Vec3.ZERO;
        private int us, them, age, pause = 60, stopped;

        private Fives(ServerLevel level, Vec3 a, Vec3 b, Vec3 mid) {
            this.level = level;
            this.mid = mid;
            along = flat(a.subtract(b));
            across = new Vec3(-along.z, 0, along.x);
            length = a.subtract(b).horizontalDistance() / 2;
            ball = MobSystem.spawn(level, NS + "fives_ball", BlockPos.containing(mid.add(0, 1, 0)));
            String[] who = {"fives_nipper", "fives_aunt", "fives_wall"};
            double[] back = {4, 9, length - 3};
            for (int i = 0; i < 3; i++) locals.add(MobSystem.spawn(level, NS + who[i], BlockPos.containing(mid.add(along.scale(back[i])).add(across.scale(i * 4 - 4)))));
        }

        static void start(ServerPlayer p) {
            ServerLevel level = p.serverLevel();
            BlockPos a = point(level, "court_theirs"), b = point(level, "court_ours"), m = point(level, "court_mid");
            if (a != null && b != null && m != null && here(level)) start(level, a, b, m);
        }

        static void start(ServerLevel level, BlockPos a, BlockPos b, BlockPos m) {
            if (now != null) return;
            clear(level, m);
            Fives f = new Fives(level, a.getBottomCenter(), b.getBottomCenter(), m.getBottomCenter());
            if (f.ball == null || f.locals.contains(null)) {
                clear(level, m);
                return;
            }
            f.ball.setNoAi(true);
            f.ball.setNoGravity(true);
            for (ServerPlayer o : players(level, f.mid, 40)) {
                f.team.add(o.getUUID());
                Vec3 at = f.mid.add(f.along.scale(-9)).add(f.across.scale(f.team.size() * 2 - 2));
                o.teleportTo(level, at.x, at.y, at.z, (float) Math.toDegrees(Math.atan2(-f.along.x, f.along.z)), 5);
                Fx.title(o, Component.literal("First to five").withColor(GOLD), Component.literal("Hit the ball. It goes where you look. Their goal is ahead of you"), 5, 50, 10);
            }
            now = f;
            board(level, f.mid, f.across, 0, 0);
        }

        /** A match that broke off leaves nobody on the court. */
        private static void clear(ServerLevel level, BlockPos mid) {
            level.getEntitiesOfClass(WkMob.class, AABB.ofSize(mid.getCenter(), 110, 60, 110), m -> m.contentId().startsWith(NS + "fives_")).forEach(WkMob::discard);
        }

        static void tick(ServerLevel level) {
            if (now == null) {
                BlockPos m = level.getGameTime() % 100 == 0 ? point(level, "court_mid") : null;
                if (m == null || !level.isLoaded(m)) return;
                clear(level, m);
                BlockPos a = point(level, "court_theirs");
                // The board goes back to what it has always said.
                if (a != null && level.getGameTime() > keep) board(level, m.getBottomCenter(), flat(a.getCenter().subtract(m.getCenter())).yRot((float) Math.PI / 2), 4, 4);
                return;
            }
            if (now.level == level && !now.step()) {
                clear(level, BlockPos.containing(now.mid));
                now = null;
            }
        }

        /** Paints two numbers on the black wall beside the court, whichever side it stands on. */
        private static void board(ServerLevel level, Vec3 mid, Vec3 across, int left, int right) {
            for (int side = -1; side <= 1; side += 2) {
                Vec3 to = across.scale(side), east = new Vec3(-to.z, 0, to.x);
                for (int n = 0; n < 2; n++) for (int row = 0; row < 6; row++) for (int col = 0; col < 4; col++) {
                    Vec3 at = mid.add(to.scale(26)).add(east.scale((n == 0 ? -6 : 3) + col)).add(0, 17.5 - row, 0);
                    BlockPos q = BlockPos.containing(at), wall = BlockPos.containing(at.add(to));
                    var is = level.getBlockState(q);
                    if (!level.getBlockState(wall).is(Blocks.BLACK_CONCRETE) || !is.isAir() && !is.is(Blocks.WHITE_CONCRETE)) continue;
                    boolean on = (Character.digit(DIGITS[Math.min(5, n == 0 ? left : right)].charAt(row), 16) >> 3 - col & 1) == 1;
                    if (on == is.isAir()) level.setBlockAndUpdate(q, (on ? Blocks.WHITE_CONCRETE : Blocks.AIR).defaultBlockState());
                }
            }
        }

        private List<ServerPlayer> playing() {
            return level.players().stream().filter(p -> team.contains(p.getUUID()) && p.position().distanceTo(mid) < 70).toList();
        }

        private void umpire(String text) {
            WkMob verity = MobSystem.find(level, NS + "verity");
            if (verity != null) verity.say(text);
        }

        private boolean step() {
            List<ServerPlayer> all = playing();
            if (all.isEmpty() || !ball.isAlive() || age > 20 * 420) return false;
            for (ServerPlayer p : all) {
                p.getFoodData().setExhaustion(0);
                if (age % 10 == 0) p.displayClientMessage(Component.literal(us + " : " + them + "   " + age / 1200 + ":" + String.format("%02d", age / 20 % 60)), true);
            }
            if (pause > 0) {
                if (--pause == 0) umpire(us + them == 0 ? "Play!" : us == 4 && them == 4 ? "Four all. Nobody has ever seen what comes after this." : "Play on.");
                ball.setPos(mid.add(0, 1.2 + Math.sin(pause * .2) * .2, 0));
                v = Vec3.ZERO;
                return true;
            }
            age++;
            move();
            if (stopped > 0) stopped--;
            else for (WkMob m : locals) local(m);
            for (ServerPlayer p : all) {
                Vec3 was = last.put(p.getUUID(), p.position()), moved = was == null ? Vec3.ZERO : p.position().subtract(was);
                if (moved.horizontalDistance() < 1.5 && p.getBoundingBox().inflate(.25).intersects(ball.getBoundingBox())) v = v.scale(.5).add(flat(ball.position().subtract(p.position())).scale(.12 + moved.horizontalDistance() * 1.1)).add(0, .06, 0);
            }
            double far = ball.position().subtract(mid).dot(along), side = Math.abs(ball.position().subtract(mid).dot(across)), high = ball.getY() - mid.y;
            if (Math.abs(far) > length - .6 && side < WIDE && high < TALL) return goal(far > 0, all);
            if (Math.abs(far) > length + 3 || side > HALF + 4 || high > 26 || high < -4) {
                umpire("Out. It is a nice day for it.");
                pause = 30;
            }
            return true;
        }

        /** It floats, it bounces, and at the top of its way it takes its time. */
        private void move() {
            Vec3 from = ball.position();
            ball.move(MoverType.SELF, v);
            Vec3 went = ball.position().subtract(from);
            boolean x = Math.abs(went.x - v.x) > .01, y = Math.abs(went.y - v.y) > .01, z = Math.abs(went.z - v.z) > .01;
            if ((x || y || z) && v.length() > .25) {
                Fx.sound(level, ball.position(), Sounds.get("sfx.boing"), .7f, 1.1f + level.random.nextFloat() * .3f);
                level.sendParticles(ParticleTypes.WAX_ON, ball.getX(), ball.getY() + .6, ball.getZ(), 5, .3, .3, .3, 0);
            }
            v = new Vec3(x ? -v.x * .82 : v.x, y ? -v.y * .72 : v.y, z ? -v.z * .82 : v.z).multiply(.988, .985, .988).add(0, Math.abs(v.y) < .07 && !y ? -.006 : -.022, 0);
            ball.setYRot(ball.getYRot() + (float) v.horizontalDistance() * 40);
            ball.hasImpulse = true;
            if (v.length() > .7) level.sendParticles(ParticleTypes.END_ROD, ball.getX(), ball.getY() + .6, ball.getZ(), 2, .1, .1, .1, .01);
        }

        private void local(WkMob m) {
            Vec3 b = ball.position(), at = m.position();
            boolean keeper = is(m, "fives_wall"), nipper = is(m, "fives_nipper");
            double far = b.subtract(mid).dot(along);
            if (m.tickCount % 4 == 0) {
                Vec3 want = keeper ? mid.add(along.scale(far > length - 9 ? Math.min(far + 1, length - 2) : length - 2.5)).add(across.scale(Math.clamp(b.subtract(mid).dot(across), -WIDE, WIDE)))
                        : nipper || far > -4 ? b.add(along.scale(1.2)) : mid.add(along.scale(5)).add(across.scale(b.subtract(mid).dot(across) * .6));
                m.getNavigation().moveTo(want.x, mid.y, want.z, (nipper ? 1.45 : keeper ? 1.1 : 1.2) + us * .05);
            }
            int rest = tired.merge(m, -1, Integer::sum);
            if (rest > 0 || at.add(0, .8, 0).distanceTo(b) > (keeper ? 2.9 : 2.3)) return;
            tired.put(m, nipper ? 22 : keeper ? 26 : 32);
            Vec3 aim = mid.add(along.scale(-length)).add(across.scale(level.random.nextGaussian() * (keeper ? 7 : 4.5))).subtract(b);
            v = flat(aim).scale(keeper ? .95 : nipper ? .62 : .85).add(0, keeper ? .34 : .16 + level.random.nextDouble() * .14, 0);
            m.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            Fx.popup(level, b.add(0, 1, 0), nipper ? "MINE!" : keeper ? "NO." : "HUP!", PALE, 1.2f);
            Fx.sound(level, b, Sounds.get("sfx.bonk"), .9f, nipper ? 1.4f : .8f);
        }

        static void hit(ServerLevel level, WkMob m, ServerPlayer p) {
            if (now == null || now.level != level) return;
            if (m != now.ball) {
                Fx.push(m, flat(m.position().subtract(p.position())).scale(.7).add(0, .3, 0));
                m.stagger(16);
                now.tired.put(m, 24);
                Fx.popup(level, m.getEyePosition(), List.of("OI!", "MANNERS!", "REF!").get(level.random.nextInt(3)), RED, 1.1f);
                return;
            }
            if (now.pause > 0) return;
            boolean smash = !p.onGround() && p.getDeltaMovement().y < 0;
            Vec3 look = p.getLookAngle(), dir = new Vec3(look.x, Math.clamp(look.y + .16, smash ? -.5 : -.05, .75), look.z).normalize();
            now.v = dir.scale(smash ? 1.5 : p.isSprinting() ? 1.15 : .9);
            Fx.popup(level, m.position().add(0, 1.4, 0), smash ? "SMASH!" : "POK!", GOLD, smash ? 1.8f : 1.1f);
            Fx.sound(level, m.position(), Sounds.get("sfx.bonk"), 1.1f, smash ? .7f : 1.2f);
            if (smash) Fx.shake(level, m.position(), 12, 1, 6);
        }

        /** A bell on the court: for two seconds nobody but you knows what to do. Works once. */
        static void rung(ServerLevel level, Vec3 at, double r) {
            if (now == null || now.level != level || now.mid.distanceTo(at) > 40) return;
            if (now.tired.containsKey(now.ball)) {
                now.umpire("Once is a surprise. Twice is a foul. Free ball to them.");
                now.v = now.along.scale(-.9).add(0, .25, 0);
                return;
            }
            now.tired.put(now.ball, 1);
            now.stopped = 60;
            now.locals.forEach(m -> m.sit(60));
            now.umpire("A bell! There is nothing in the rules about a bell. There is nothing in the rules.");
        }

        private boolean goal(boolean ours, List<ServerPlayer> all) {
            if (ours) us++;
            else them++;
            pause = 70;
            Vec3 at = ball.position();
            Vis.ring(level, at, 9, ours ? GOLD : RED, 20);
            Fx.popup(level, at.add(0, 2, 0), ours ? "GOAL!" : "OH.", ours ? GOLD : RED, 3);
            Fx.sound(level, at, Sounds.get(ours ? "sfx.victory" : "sfx.bell"), 1.5f, ours ? 1.2f : .5f);
            Fx.shake(level, at, 30, 1.4f, 12);
            level.sendParticles(ParticleTypes.CHERRY_LEAVES, at.x, at.y + 3, at.z, 80, 4, 2, 4, .1);
            for (ServerPlayer p : all) Fx.title(p, Component.literal(us + " : " + them).withColor(ours ? GOLD : RED), Component.literal(ours ? "" : "They have had practice"), 2, 26, 8);
            umpire((ours ? OURS : THEIRS)[(us + them) % 3]);
            board(level, mid, across, us, them);
            List<WkMob> crowd = creatures(level, mid, 46).stream().filter(m -> is(m, "luncher")).toList();
            for (int i = 0; i < 3 && !crowd.isEmpty(); i++) {
                WkMob m = crowd.get(level.random.nextInt(crowd.size()));
                String word = CROWD[(us + them + i * 2) % CROWD.length];
                Sched.in(8 + i * 14, () -> m.say(word));
            }
            crowd.forEach(m -> level.sendParticles(ParticleTypes.NOTE, m.getX(), m.getEyeY() + .8, m.getZ(), 1, .2, .1, .2, 1));
            if (us < 5 && them < 5) return true;
            keep = level.getGameTime() + 400;
            for (ServerPlayer p : all) over(p);
            umpire(us > them ? "Five! It is... it is over. Is that what that is like?" : "Five to them. Come back. We are always here. That is the trouble.");
            return false;
        }

        private void over(ServerPlayer p) {
            if (us <= them) {
                Hooks.run(p, List.of("give:false_heaven:founders_pie*1", "say:You get the pie for second place."));
                return;
            }
            Feats.record(p, NS + "fives", age / 20.);
            Feats.earn(p, NS + "after_four_all");
            Hooks.signal(p, NS + "won_fives");
            var t = Keeper.of(p).sub("heaven");
            int wins = t.getInt("fives") + 1;
            t.putInt("fives", wins);
            List<String> prize = new ArrayList<>(List.of("give:false_heaven:bell_metal*3", "xp:150"));
            if (them <= 2) prize.add("give:false_heaven:halo_wire*3");
            if (them == 0) Feats.earn(p, NS + "five_nil");
            // The cannon goes to whoever lets them score once at most, or simply keeps coming.
            if ((them <= 1 || wins >= 4) && !t.getBoolean("cannon")) {
                t.putBoolean("cannon", true);
                prize.add("give:false_heaven:four_all*1");
            } else if (them <= 1) prize.add("give:false_heaven:held_breath*1");
            Hooks.run(p, prize);
        }
    }

}
