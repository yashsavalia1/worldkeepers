package dev.worldkeepers.test;

import net.fabricmc.fabric.api.networking.v1.PacketSender;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.combat.Blows;
import dev.worldkeepers.combat.CombatSystem;
import dev.worldkeepers.core.Balance;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.mob.Dummy;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.worlds.NightShift;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import java.util.*;

@SuppressWarnings("removal")
public class NightShiftTests implements FabricGameTest {
    private static final boolean MEASURE = "1".equals(System.getenv("WK_SHIFT"));

    /** True when only the measuring is wanted. */
    private static boolean skip(GameTestHelper t) {
        if (MEASURE) t.succeed();
        return MEASURE;
    }

    // A made-up player has no sender of its own, and mods send something on every join.
    private static final PacketSender NOBODY = (PacketSender) java.lang.reflect.Proxy.newProxyInstance(PacketSender.class.getClassLoader(), new Class<?>[]{PacketSender.class}, (proxy, method, args) -> null);

    private static ServerPlayer player(GameTestHelper t) {
        // The mock players of the game call themselves creative, so nothing would ever fight them.
        ServerPlayer p = Dummy.join(t.getLevel(), "night" + t.getLevel().random.nextInt(100000));
        Vec3 v = t.absoluteVec(new Vec3(1.5, 2, 1.5));
        p.teleportTo(v.x, v.y, v.z);
        p.getInventory().add(new ItemStack(Items.DIAMOND, 7));
        return p;
    }

    private static boolean has(ServerPlayer p, String item) {
        return p.getInventory().items.stream().anyMatch(s -> s.getItem().toString().equals("night_shift:" + item));
    }

    /** With what waits because the bag is full. {@link #aFullBagGetsItLater} proves that it is handed out. */
    private static int diamonds(ServerPlayer p) {
        return p.getInventory().countItem(Items.DIAMOND) + Keeper.of(p).sub("night").getList("later", 10).stream()
                .map(x -> ItemStack.parseOptional(p.registryAccess(), (net.minecraft.nbt.CompoundTag) x)).filter(x -> x.is(Items.DIAMOND)).mapToInt(ItemStack::getCount).sum();
    }

    private static void safe(GameTestHelper t, ServerPlayer p, Vec3 from, String where) {
        t.assertTrue(p.position().distanceTo(from) < 3, where + ": not back where they clocked in, but at " + p.position() + " instead of " + from);
        t.assertTrue(p.getInventory().countItem(Items.DIAMOND) == 7, where + ": lost something on the way, " + p.getScoreboardName() + " has " + p.getInventory().countItem(Items.DIAMOND) + " diamonds of 7, free places " + p.getInventory().items.stream().filter(ItemStack::isEmpty).count() + ", waiting " + Keeper.of(p).sub("night").getList("later", 10));
        t.assertTrue(p.isAlive() && p.getHealth() > 0 && Math.abs(p.getScale() - 1) < .01 && !p.isInvisible() && !p.isNoGravity(), where + ": came back changed, " + p.getHealth() + " health, size " + p.getScale());
    }

    private static void fall(ServerPlayer p) {
        p.invulnerableTime = 0;
        p.hurt(p.serverLevel().damageSources().genericKill(), 1e6f);
    }

    /** Hits hard from two steps away and chooses at random. */
    private static String drive(ServerPlayer p, boolean lead) {
        String at = NightShift.status(p);
        p.setHealth(p.getMaxHealth());
        List<WkMob> foes = NightShift.foes(p);
        if (!foes.isEmpty()) {
            WkMob near = foes.getFirst();
            // Some only come out when somebody is close.
            p.teleportTo(near.getX() + near.getBbWidth() / 2 + 1.5, near.getY() + .1, near.getZ());
        }
        for (WkMob m : foes) {
            if (m.tickCount <= 30) continue;
            if (m.contentId().equals("night_shift:blank_page")) {
                m.hurt(p.serverLevel().damageSources().playerAttack(p), (float) Balance.weapon(Balance.tier(m.def().act)));
            } else {
                m.invulnerableTime = 0;
                m.hurt(p.serverLevel().damageSources().playerAttack(p), m.getMaxHealth() * (m.def().boss() ? .04f : .5f));
            }
        }
        if (lead) NightShift.tend(p);
        return at;
    }

    /** Plays until round 13, then both fall. What it gives back fails until everybody is home with everything. */
    private static Runnable shift(GameTestHelper t, int people) {
        List<ServerPlayer> all = new ArrayList<>();
        for (int i = 0; i < people; i++) all.add(player(t));
        ServerPlayer p = all.getFirst();
        Vec3 from = p.position();
        List<String> seen = new ArrayList<>();
        t.assertTrue(NightShift.play(all, 1, false), "Did not begin");
        int[] most = {0};
        String[] was = {""}, now = {""};
        boolean[] sat = {people == 1}, end = {false};
        t.onEachTick(() -> {
            if (!NightShift.working(p) || t.getTick() % 4 != 0) return;
            for (ServerPlayer q : all) {
                String at = drive(q, q == p);
                if (q != p || !at.contains("creatures=")) continue;
                now[0] = at;
                most[0] = Math.max(most[0], Integer.parseInt(at.replaceAll(".*creatures=(\\d+).*", "$1")));
                String hall = at.substring(0, at.indexOf(" creatures"));
                if (!hall.equals(was[0])) seen.add(hall + "@" + t.getTick());
                was[0] = hall;
            }
            int round = NightShift.round(p);
            // The other one falls in round three and has to be back on their feet later.
            if (!sat[0] && round == 3 && !NightShift.foes(p).isEmpty()) {
                sat[0] = true;
                fall(all.get(1));
                t.assertTrue(NightShift.working(all.get(1)) && NightShift.working(p), "One fell and the run ended for both");
            }
            if (round >= 13) {
                // Some notes let one of them survive this, then the other one sits it out for a moment.
                if (!end[0]) {
                    end[0] = true;
                    Worldkeepers.LOG.warn("NIGHT SHIFT with {}: {} most creatures {}, {}, free places {}", people, seen, most[0], now[0], all.stream().map(q -> q.getInventory().items.stream().filter(ItemStack::isEmpty).count()).toList());
                    if (people > 1) t.assertTrue(!all.get(1).isInvisible(), "Never got up again");
                }
                // When the last one falls everybody is home at once, and there a blow like this one kills.
                for (ServerPlayer q : all) if (NightShift.working(q)) fall(q);
            }
        });
        return () -> {
            t.assertTrue(!NightShift.working(p), "Still working: " + seen + " " + now[0]);
            t.assertTrue(seen.size() >= 12, "Only got through " + seen);
            t.assertTrue(most[0] <= 26, "A crowd of " + most[0]);
            for (ServerPlayer q : all) {
                safe(t, q, from, "after the shift");
                t.assertTrue(has(q, "overtime"), "No overtime");
            }
            t.assertTrue(WkMob.BROKEN.isEmpty(), "Creatures broke: " + WkMob.BROKEN);
        };
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 20000, batch = "night")
    public void aShiftOfTwelveRounds(GameTestHelper t) {
        if (skip(t)) return;
        t.succeedWhen(shift(t, 1));
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 20000, batch = "night")
    public void aShiftForTwo(GameTestHelper t) {
        if (skip(t)) return;
        // Whether somebody is robbed, and where, is up to chance.
        List<Runnable> pairs = java.util.stream.IntStream.range(0, 2).mapToObj(i -> shift(t, 2)).toList();
        t.succeedWhen(() -> pairs.forEach(Runnable::run));
    }

    /** Leaves in every kind of hall, while it is built, in the middle and when it is done. Then the light goes out, and they come back. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 12000, batch = "night")
    public void whoeverLeavesIsHomeAgain(GameTestHelper t) {
        if (skip(t)) return;
        ServerPlayer p = player(t);
        Vec3 from = p.position();
        String[] kinds = {"FIGHT", "ELITE", "PUZZLE", "TREASURE", "SHOP", "REST", "GAMBLE", "EVENT", "BOSS"};
        int[] n = {0}, wait = {0};
        boolean[] in = {false};
        t.onEachTick(() -> {
            if (n[0] >= kinds.length * 3 || wait[0]-- > 0) return;
            String kind = kinds[n[0] / 3], where = kind + " " + n[0] % 3;
            if (!in[0]) {
                safe(t, p, from, "before " + where);
                t.assertTrue(NightShift.play(List.of(p), 1, false), "Cannot clock in before " + where);
                in[0] = true;
                wait[0] = 60;
                return;
            }
            if (NightShift.round(p) == 1) {
                if (NightShift.status(p).equals("building")) return;
                NightShift.jump(p, kind, "", "");
                wait[0] = n[0] % 3 == 0 ? 3 : 40;
                return;
            }
            if (n[0] % 3 > 0 && NightShift.status(p).equals("building")) return;
            if (n[0] % 3 == 2 && !NightShift.status(p).contains(" done")) {
                drive(p, true);
                return;
            }
            ServerPlayConnectionEvents.DISCONNECT.invoker().onPlayDisconnect(p.connection, p.server);
            t.assertTrue(!NightShift.working(p), "The run kept a player who left in " + where);
            // As after a crash: still marked as being on shift, and somewhere in the dark.
            Keeper.of(p).sub("night").putBoolean("in", true);
            p.teleportTo(from.x + 900, from.y + 50, from.z);
            ServerPlayConnectionEvents.JOIN.invoker().onPlayReady(p.connection, NOBODY, p.server);
            in[0] = false;
            wait[0] = 5;
            n[0]++;
        });
        t.succeedWhen(() -> {
            t.assertTrue(n[0] >= kinds.length * 3 && !NightShift.working(p), "Left " + n[0] + " times, now " + NightShift.status(p));
            safe(t, p, from, "at the end");
        });
    }

    /** One thief dies beside the hall, over the dark, and its owner has it back at once. One still holds what it took when both go home. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 2000, batch = "night")
    public void aThiefGivesBack(GameTestHelper t) {
        if (skip(t)) return;
        ServerPlayer a = player(t), b = player(t);
        Vec3 from = a.position();
        t.assertTrue(NightShift.play(List.of(a, b), 1, false), "Did not begin");
        int[] step = {0};
        t.onEachTick(() -> {
            if (step[0] > 1 || step[0] == 1 && b.getInventory().countItem(Items.DIAMOND) < 7) return;
            a.setHealth(a.getMaxHealth());
            b.setHealth(b.getMaxHealth());
            ServerPlayer victim = step[0] == 0 ? b : a;
            List<WkMob> foes = NightShift.foes(a).stream().filter(m -> m.isAlive() && !m.def().boss()).toList();
            if (foes.isEmpty()) return;
            WkMob thief = foes.getFirst();
            thief.elite("light_fingered");
            victim.invulnerableTime = 0;
            thief.strike(victim, 1);
            if (victim.getInventory().countItem(Items.DIAMOND) == 7) return;
            if (step[0]++ == 0) {
                Vec3 dark = NightShift.spot(a, "center").add(28, 0, 0);
                thief.teleportTo(dark.x, dark.y, dark.z);
                thief.hurt(a.serverLevel().damageSources().genericKill(), 1e6f);
                return;
            }
            for (ServerPlayer p : List.of(a, b)) ServerPlayConnectionEvents.DISCONNECT.invoker().onPlayDisconnect(p.connection, p.server);
        });
        t.succeedWhen(() -> {
            t.assertTrue(step[0] == 2, "At step " + step[0] + ", robbed one has " + b.getInventory().countItem(Items.DIAMOND));
            safe(t, a, from, "robbed by a living thief");
            safe(t, b, from, "robbed by a dead one");
        });
    }

    /** The last blow comes from a thief, and must not take anything from somebody who is home already. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 2000, batch = "night")
    public void aThiefHasTheLastWord(GameTestHelper t) {
        if (skip(t)) return;
        ServerPlayer p = player(t);
        Vec3 from = p.position();
        t.assertTrue(NightShift.play(List.of(p), 1, false), "Did not begin");
        t.onEachTick(() -> {
            if (NightShift.foes(p).isEmpty()) return;
            WkMob thief = NightShift.foes(p).getFirst();
            thief.elite("light_fingered");
            p.setHealth(.5f);
            p.invulnerableTime = 0;
            thief.strike(p, 1);
        });
        t.succeedWhen(() -> {
            t.assertTrue(!NightShift.working(p), "Still working");
            safe(t, p, from, "after the last blow");
        });
    }

    /** Everything is stolen, something else takes its place. Back in the staff room it is handed out. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 2000, batch = "night")
    public void aFullBagGetsItLater(GameTestHelper t) {
        if (skip(t)) return;
        ServerPlayer p = player(t);
        t.assertTrue(NightShift.play(List.of(p), 1, false), "Did not begin");
        int[] step = {0};
        t.onEachTick(() -> {
            if (step[0] == 0 && !NightShift.foes(p).isEmpty()) {
                p.getInventory().clearContent();
                p.getInventory().setItem(0, new ItemStack(Items.DIAMOND, 4));
                for (int i = 1; i < 36; i++) p.getInventory().setItem(i, new ItemStack(Items.IRON_PICKAXE));
                WkMob thief = NightShift.foes(p).getFirst();
                thief.elite("light_fingered");
                p.setHealth(p.getMaxHealth());
                p.invulnerableTime = 0;
                thief.strike(p, 1);
                t.assertTrue(p.getInventory().getItem(0).isEmpty(), "Not stolen");
                p.getInventory().setItem(0, new ItemStack(Items.IRON_PICKAXE));
                NightShift.quit(p);
                t.assertTrue(diamonds(p) == 4 && p.getInventory().countItem(Items.DIAMOND) == 0, "Nothing waits: " + diamonds(p));
                p.getInventory().setItem(0, ItemStack.EMPTY);
                dev.worldkeepers.world.WorldSystem.warp(p, "night_shift");
                step[0]++;
            }
        });
        t.succeedWhen(() -> t.assertTrue(step[0] == 1 && p.getInventory().countItem(Items.DIAMOND) == 4, "Not handed out, " + diamonds(p) + " still wait"));
    }

    /** The light goes out while a thief holds something, after one round. Everything comes back once, and the pay for the round. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 2000, batch = "night")
    public void aCrashCostsNothing(GameTestHelper t) {
        if (skip(t)) return;
        ServerPlayer p = player(t);
        Vec3 from = p.position();
        t.assertTrue(NightShift.play(List.of(p), 1, false), "Did not begin");
        int[] step = {0};
        t.onEachTick(() -> {
            if (step[0] == 4) return;
            p.setHealth(p.getMaxHealth());
            List<WkMob> foes = NightShift.foes(p);
            if (step[0] == 0 && !foes.isEmpty()) {
                NightShift.win(p);
                NightShift.jump(p, "FIGHT", "", "");
                step[0]++;
            } else if (step[0] == 1 && !foes.isEmpty()) {
                foes.getFirst().elite("light_fingered");
                p.invulnerableTime = 0;
                foes.getFirst().strike(p, 1);
                if (p.getInventory().countItem(Items.DIAMOND) < 7) step[0]++;
            } else if (step[0] == 2) step[0]++;
            else if (step[0] == 3) {
                t.assertTrue(p.getInventory().countItem(Items.DIAMOND) < 7, "The thief does not hold anything");
                NightShift.crash(p);
                step[0]++;
            }
        });
        t.succeedWhen(() -> {
            t.assertTrue(step[0] == 4, "No theft yet, at step " + step[0]);
            safe(t, p, from, "after the crash");
            t.assertTrue(has(p, "overtime"), "No pay for the first round");
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200, batch = "night")
    public void aFullBagStillGetsTheCard(GameTestHelper t) {
        if (skip(t)) return;
        ServerPlayer p = player(t);
        p.getInventory().clearContent();
        for (int i = 0; i < 36; i++) p.getInventory().setItem(i, new ItemStack(i == 0 ? Items.DIAMOND_SWORD : Items.IRON_PICKAXE));
        NightShift.play(List.of(p), 1, false);
        t.assertTrue(has(p, "punch_card") && p.getInventory().getItem(0).is(Items.DIAMOND_SWORD), "No card, or it took the place of the sword");
        t.assertTrue(Keeper.of(p).sub("night").getList("later", 10).size() == 1, "What made room for the card is gone");
        NightShift.quit(p);
        t.succeed();
    }

    /** One stands on a lamp and does not move, the other walks the order. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 2000, batch = "night")
    public void aPuzzleForTwo(GameTestHelper t) {
        if (skip(t)) return;
        ServerPlayer a = player(t), b = player(t);
        NightShift.play(List.of(a, b), 1, false);
        boolean[] in = {false};
        String[] at = {""};
        t.onEachTick(() -> {
            if (!NightShift.working(a) || NightShift.status(a).equals("building")) return;
            if (!in[0]) {
                in[0] = true;
                NightShift.jump(a, "PUZZLE", "", "");
                return;
            }
            at[0] = NightShift.status(a);
            if (at[0].contains(" done")) return;
            Vec3 lamp = NightShift.spot(b, "foe");
            b.teleportTo(lamp.x, lamp.y, lamp.z);
            b.setOnGround(true);
            NightShift.tend(a);
        });
        t.succeedWhen(() -> {
            t.assertTrue(at[0].contains("PUZZLE") && at[0].contains(" done"), "Not solved: " + at[0]);
            t.assertTrue(a.getHealth() == a.getMaxHealth(), "Only over because nobody got it right");
            NightShift.quit(a);
            NightShift.quit(b);
        });
    }

    /** One runs to the door while the other still reads the notes. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 2000, batch = "night")
    public void theDoorWaitsForTheOther(GameTestHelper t) {
        if (skip(t)) return;
        ServerPlayer a = player(t), b = player(t);
        NightShift.play(List.of(a, b), 1, false);
        boolean[] in = {false};
        int[] stood = {0}, round = {0}, went = {0};
        t.onEachTick(() -> {
            if (went[0] > 0 || !NightShift.working(a) || NightShift.status(a).equals("building") && stood[0] == 0) return;
            if (!in[0]) {
                in[0] = true;
                NightShift.jump(a, "REST", "", "");
                return;
            }
            if (stood[0] == 0) {
                if (!NightShift.status(a).contains(" done")) return;
                round[0] = NightShift.round(a);
            } else if (NightShift.round(a) > round[0]) {
                went[0] = stood[0];
                return;
            }
            stood[0]++;
            Vec3 door = NightShift.spot(a, "door_1");
            a.teleportTo(door.x, door.y, door.z);
        });
        t.succeedWhen(() -> {
            t.assertTrue(went[0] > 0, "still at the door after " + stood[0] + " ticks");
            NightShift.quit(a);
            NightShift.quit(b);
            t.assertTrue(went[0] > 150 && went[0] < 260, "the door took both along after " + went[0] + " ticks");
        });
    }

    /** Alone in its batch: the clock takes along whoever stands near it. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200, batch = "night_clock")
    public void theLeftHandPunchesTheClock(GameTestHelper t) {
        if (skip(t)) return;
        ServerPlayer p = player(t);
        BlockPos at = t.absolutePos(new BlockPos(2, 2, 2));
        p.serverLevel().setBlockAndUpdate(at, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("night_shift:time_clock")).defaultBlockState());
        AttackBlockCallback.EVENT.invoker().interact(p, p.serverLevel(), InteractionHand.MAIN_HAND, at, Direction.SOUTH);
        boolean works = NightShift.working(p);
        List.copyOf(p.serverLevel().players()).forEach(NightShift::quit);
        t.assertTrue(works, "Punching the clock does nothing");
        t.assertTrue(CombatSystem.ANSWERS.containsAll(List.of("night_shift:time_clock", "night_shift:note_stand", "night_shift:empty_frame")), "With a weapon in hand they stay silent");
        t.succeed();
    }

    /** In every hall: nobody comes up inside the furniture, and all stands are on the floor. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 12000, batch = "night")
    public void everyHallHasRoom(GameTestHelper t) {
        if (skip(t)) return;
        ServerPlayer p = player(t);
        t.assertTrue(NightShift.play(List.of(p), 1, false), "Did not begin");
        List<String> halls = NightShift.halls(), bad = new ArrayList<>();
        int[] n = {-1};
        t.onEachTick(() -> {
            if (!NightShift.working(p) || NightShift.status(p).equals("building")) return;
            p.setHealth(p.getMaxHealth());
            if (n[0] >= 0) {
                List<WkMob> foes = NightShift.foes(p);
                if (foes.isEmpty()) return;
                String hall = halls.get(n[0]);
                for (WkMob m : foes) if (m.tickCount < 3 && p.serverLevel().getBlockState(m.blockPosition()).isSuffocating(p.serverLevel(), m.blockPosition())) bad.add(hall + ": " + m.contentId() + " inside " + p.serverLevel().getBlockState(m.blockPosition()));
                NightShift.win(p);
                double floor = NightShift.spot(p, "prize").y;
                for (BlockPos b : NightShift.stands(p)) if (b.getY() != (int) floor || p.serverLevel().getBlockState(b.below()).getCollisionShape(p.serverLevel(), b.below()).isEmpty()) bad.add(hall + ": a stand at " + b + ", the floor is at " + floor);
            }
            if (++n[0] < halls.size()) NightShift.jump(p, "FIGHT", halls.get(n[0]), "");
            else NightShift.quit(p);
        });
        t.succeedWhen(() -> {
            t.assertTrue(n[0] >= halls.size(), "Only seen " + n[0] + " halls, now " + NightShift.status(p));
            t.assertTrue(bad.isEmpty(), String.join("; ", bad));
        });
    }

    /** Hops on every lamp before stepping off it. That is still one step. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 2000, batch = "night")
    public void aHopOnALampIsOneStep(GameTestHelper t) {
        if (skip(t)) return;
        ServerPlayer p = player(t);
        NightShift.play(List.of(p), 1, false);
        int[] n = {0};
        String[] at = {""};
        t.onEachTick(() -> {
            if (!NightShift.working(p) || NightShift.status(p).equals("building")) return;
            if (n[0] == 0) {
                n[0]++;
                NightShift.jump(p, "PUZZLE", "", "");
                return;
            }
            at[0] = NightShift.status(p);
            if (at[0].contains(" done")) return;
            switch (n[0]++ % 4) {
                case 0 -> NightShift.tend(p);
                case 1 -> {
                    p.teleportTo(p.getX(), p.getY() + 1, p.getZ());
                    p.setOnGround(false);
                }
                case 2 -> {
                    p.teleportTo(p.getX(), Math.floor(p.getY() - .5), p.getZ());
                    p.setOnGround(true);
                }
                default -> {}
            }
        });
        t.succeedWhen(() -> {
            t.assertTrue(at[0].contains("PUZZLE") && at[0].contains(" done"), "Not solved: " + at[0]);
            t.assertTrue(p.getHealth() == p.getMaxHealth(), "A hop counted as a wrong step");
            NightShift.quit(p);
        });
    }

    /** Too tall for the doorway, so touching it has to be enough. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 1200, batch = "night")
    public void aGiantGetsThroughTheDoor(GameTestHelper t) {
        if (skip(t)) return;
        ServerPlayer p = player(t);
        NightShift.play(List.of(p), 1, false);
        int[] round = {0};
        boolean[] in = {false}, through = {false};
        t.onEachTick(() -> {
            if (through[0] || !NightShift.working(p)) return;
            if (round[0] > 0 && NightShift.round(p) > round[0]) {
                through[0] = true;
                p.getAttribute(Attributes.SCALE).setBaseValue(1);
                NightShift.quit(p);
                return;
            }
            if (NightShift.status(p).equals("building")) return;
            if (!in[0]) {
                in[0] = true;
                p.getAttribute(Attributes.SCALE).setBaseValue(2.3);
                NightShift.jump(p, "REST", "", "");
                return;
            }
            if (!NightShift.status(p).contains(" done")) return;
            round[0] = NightShift.round(p);
            Vec3 door = NightShift.spot(p, "door_2");
            p.teleportTo(door.x, door.y, door.z + .52 + p.getBbWidth() / 2);
        });
        t.succeedWhen(() -> t.assertTrue(through[0], "Stands before the door and does not fit"));
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 1200, batch = "night")
    public void nobodyIsLeftSittingItOut(GameTestHelper t) {
        if (skip(t)) return;
        ServerPlayer a = player(t), b = player(t);
        Vec3 from = a.position();
        NightShift.play(List.of(a, b), 1, false);
        int[] step = {0};
        t.onEachTick(() -> {
            if (step[0] == 0 && !NightShift.foes(a).isEmpty()) {
                fall(b);
                t.assertTrue(NightShift.working(b) && b.isInvisible(), "Not sitting it out");
                fall(b);
                t.assertTrue(NightShift.working(b) && NightShift.working(a), "Somebody who sits it out was hit again, and that ended the shift for all");
                step[0] = 1;
            } else if (step[0] == 1) {
                ServerPlayConnectionEvents.DISCONNECT.invoker().onPlayDisconnect(a.connection, a.server);
                step[0] = 2;
            }
        });
        t.succeedWhen(() -> {
            t.assertTrue(step[0] == 2 && !NightShift.working(b), "Still sitting there alone");
            safe(t, b, from, "after the other one left");
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 6000, batch = "night")
    public void theBlankPageCanBeBeaten(GameTestHelper t) {
        if (skip(t)) return;
        ServerPlayer p = player(t);
        Vec3 from = p.position();
        for (String id : List.of("firstmark:grand_correction", "buried_sun:sunkeeper", "sleeping_kingdom:nightmare")) Keeper.of(p).sub("bosses").putInt(id, 1);
        t.assertTrue(NightShift.play(List.of(p), 25, true), "Did not begin");
        List<Integer> phases = new ArrayList<>();
        String[] at = {""};
        t.onEachTick(() -> {
            if (!NightShift.working(p)) return;
            if (t.getTick() % 12 == 0) {
                for (WkMob m : NightShift.foes(p)) if (m.contentId().equals("night_shift:blank_page")) {
                    if (phases.isEmpty() || phases.getLast() != m.phase()) phases.add(m.phase());
                }
                at[0] = drive(p, true);
            } else p.setHealth(p.getMaxHealth());
        });
        t.succeedWhen(() -> {
            t.assertTrue(!NightShift.working(p), "Still fighting: " + at[0] + " phases " + phases);
            t.assertTrue(phases.equals(List.of(0, 1, 2, 3)), "Skipped or repeated a phase: " + phases);
            t.assertTrue(Keeper.of(p).flag("night_shift:night_blank"), "Not beaten");
            safe(t, p, from, "after the page");
            t.assertTrue(WkMob.BROKEN.isEmpty(), "Creatures broke: " + WkMob.BROKEN);
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 4000, batch = "night")
    public void theSupervisorHandsOverTheTorch(GameTestHelper t) {
        if (skip(t)) return;
        ServerPlayer p = player(t);
        NightShift.play(List.of(p), 10, false);
        String[] at = {""};
        t.onEachTick(() -> {
            if (t.getTick() % 4 != 0 || NightShift.round(p) != 10) return;
            String now = drive(p, true);
            if (!now.split("creatures")[0].equals(at[0].split("creatures")[0]) || now.contains("done")) Worldkeepers.LOG.warn("SUPERVISOR {} won {}", now, Keeper.of(p).sub("bosses"));
            at[0] = now;
        });
        t.succeedWhen(() -> {
            t.assertTrue(NightShift.round(p) == 11, "Not past the Supervisor: " + at[0]);
        });
    }

    // --- how deep people get --------------------------------------------------------------------------------------------

    private static final Map<UUID, Bot> BOTS = new HashMap<>();

    /** Somebody who walks up to the nearest creature, hits when they can, steps out of most things and eats. No skills, no techniques, no wits. */
    private static final class Bot {
        final String name;
        final ServerPlayer p;
        final int act;
        final double lands, dodges;
        final int food;
        int meals, chew, deepest, swing, safe;
        boolean down;
        long ticks;
        String killer = "", hall = "", left = "no large one";
        final Map<String, Double> pains = new HashMap<>();

        Bot(GameTestHelper t, String name, int act, double lands, double dodges, int food) {
            this.name = name;
            this.act = act;
            this.lands = lands;
            this.dodges = dodges;
            this.food = meals = food;
            p = player(t);
            p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(20 + new int[] {2, 9, 19, 27, 31, 40}[act] / 2);
            p.getAttribute(Attributes.STEP_HEIGHT).setBaseValue(1.1);
            BOTS.put(p.getUUID(), this);
        }

        boolean struck(DamageSource source, float amount) {
            if (source.is(DamageTypes.GENERIC_KILL)) return true;
            if (down || p.tickCount < safe || !NightShift.working(p)) return false;
            safe = p.tickCount + 10;
            if (p.getRandom().nextDouble() < dodges) return false;
            String by = hall + " by " + (source.getEntity() instanceof WkMob m ? m.contentId() : "the hall");
            double d = amount * .744 * (act == 0 ? 1.1 : 1);
            pains.merge(by, d, Double::sum);
            if (p.getHealth() > d) p.setHealth((float) (p.getHealth() - d));
            else {
                down = true;
                killer = by;
            }
            return false;
        }

        void tick(long now) {
            if (!NightShift.working(p)) return;
            ticks = now;
            deepest = Math.max(deepest, NightShift.round(p));
            hall = NightShift.status(p).replaceAll("^\\d+ (\\S+ \\S+ \\S*).*", "$1").replace(" creatures=", "").trim();
            NightShift.foes(p).stream().filter(m -> m.def().boss()).findFirst().ifPresent(m -> left = m.contentId() + " " + Math.round(m.getHealth() * 100 / m.getMaxHealth()) + "%");
            if (down || deepest >= 40) {
                if (deepest >= 40) killer = "bedtime";
                p.invulnerableTime = 0;
                p.hurt(p.serverLevel().damageSources().genericKill(), 1e6f);
                return;
            }
            List<WkMob> foes = NightShift.foes(p);
            if (NightShift.status(p).contains(" done")) {
                // Nobody hurries here, so people eat first.
                p.setHealth(p.getMaxHealth());
                meals = food;
            }
            if (now % 20 == 0 && foes.isEmpty()) NightShift.tend(p);
            WkMob foe = foes.stream().min(Comparator.comparingDouble(p::distanceToSqr)).orElse(null);
            Vec3 go = new Vec3(0, -.4, 0);
            double gap = foe == null ? 0 : p.position().subtract(foe.position()).horizontalDistance() - foe.getBbWidth() / 2 - .3;
            if (foe != null && gap > 1.8) go = go.add(foe.position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(.25));
            p.move(MoverType.SELF, go);
            if (chew > 0) {
                if (--chew == 0) p.heal(p.getMaxHealth() * .35f);
                return;
            }
            if (p.getHealth() < p.getMaxHealth() * .45 && meals > 0) {
                meals--;
                chew = 32;
                return;
            }
            if (foe == null || swing-- > 0 || gap > 2.8 || Math.abs(foe.getY() - p.getY()) > 4) return;
            swing = 12;
            if (p.getRandom().nextDouble() > lands) return;
            float d = (float) (Balance.weapon(Balance.tier(act)) * new double[] {1.1, 1.15, 1.25, 1.3, 1.35, 1.35}[act]);
            foe.invulnerableTime = 0;
            if (!Blows.hurt(p, foe, d)) return;
            CombatSystem.LISTENERS.forEach(l -> l.landed(p, foe, ItemStack.EMPTY, d, false));
        }
    }

    /** Measures how deep an average, a good and a very good player get. Does nothing without WK_SHIFT=1. Goals: 5, 15, 25. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 60000, batch = "night_z")
    public void howDeepPeopleGet(GameTestHelper t) {
        if (!MEASURE) {
            t.succeed();
            return;
        }
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((e, source, amount) -> !BOTS.containsKey(e.getUUID()) || BOTS.get(e.getUUID()).struck(source, amount));
        List<Bot> all = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            all.add(new Bot(t, "average, act 1", 1, .65, .55, 3));
            all.add(new Bot(t, "good, act 3", 3, .8, .75, 3));
            all.add(new Bot(t, "best, act 5", 5, .92, .88, 3));
        }
        all.forEach(b -> NightShift.play(List.of(b.p), 1, false));
        for (int i = 0; i < 2; i++) {
            all.add(new Bot(t, "good, Blank Page", 5, .8, .75, 3));
            all.add(new Bot(t, "best, Blank Page", 5, .92, .88, 3));
        }
        all.stream().filter(b -> b.name.contains("Blank")).forEach(b -> NightShift.play(List.of(b.p), 25, true));
        Set<Bot> home = new HashSet<>();
        t.onEachTick(() -> all.forEach(b -> {
            b.tick(t.getTick());
            boolean late = t.getTick() % 6000 == 0;
            if (NightShift.working(b.p) && !late || !NightShift.working(b.p) && !home.add(b)) return;
            Worldkeepers.LOG.warn("DEEP {}: round {} after {} min, {}, last large one {}, most hurt {}", b.name, b.deepest, b.ticks / 1200, late ? "still working" : b.killer, b.left, b.pains.entrySet().stream().sorted(Map.Entry.<String, Double>comparingByValue().reversed()).limit(3).map(e -> e.getKey() + " " + e.getValue().intValue()).toList());
        }));
        t.succeedWhen(() -> t.assertTrue(home.size() == all.size(), "Still out there"));
    }
}
