package dev.worldkeepers.combat;

import dev.worldkeepers.core.Hooks;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** The tests' way into the package. */
public final class Probe {
    private Probe() {}

    /** What a login does for somebody who made things in the first 0.4.3. */
    public static void counted(ServerPlayer p) {
        Forge.counted(p);
    }

    public static Zombie zombie(GameTestHelper t, ServerPlayer p, double ahead) {
        Zombie z = new Zombie(EntityType.ZOMBIE, t.getLevel());
        z.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        z.setHealth(1000);
        z.setNoAi(true);
        Vec3 at = p.position().add(Strike.flat(p.getLookAngle()).scale(ahead));
        z.setPos(at);
        t.getLevel().addFreshEntity(z);
        return z;
    }

    public static void swing(ServerPlayer p, ItemStack s) {
        p.setItemInHand(InteractionHand.MAIN_HAND, s);
        Fighter.of(p).ready = 0;
        Moves.swing(p);
    }

    /** Every button of one weapon. */
    public static void use(ServerPlayer p, ItemStack s, int round) {
        Weapon w = (Weapon) s.getItem();
        p.setItemInHand(InteractionHand.MAIN_HAND, s);
        Fighter f = Fighter.of(p);
        f.ready = 0;
        f.step = round;
        w.family.charge(s, round == 1 ? 100 : 40);
        Moves.swing(p);
        for (int ticks : new int[]{1, 12, 18, 25, 27, 30}) Moves.holding(p, s, w, ticks);
        Moves.release(p, s, w, round == 0 ? 2 : 30);
        p.getCooldowns().removeCooldown(w);
        Moves.special(p, s, w);
    }

    /** A bow, fully drawn and let go. */
    public static void loose(ServerPlayer p, ItemStack s) {
        p.setItemInHand(InteractionHand.MAIN_HAND, s);
        Moves.release(p, s, (Weapon) s.getItem(), 40);
    }

    /** How often in a row a weapon was swung at one block that will not answer. The fourth time the player is told. */
    public static int digs(ServerPlayer p) {
        return Fighter.of(p).digs == null ? 0 : Fighter.of(p).dug;
    }

    public static final String NOTHING = "skill did nothing";

    public static void land(ServerPlayer p, LivingEntity z) {
        ItemStack s = p.getMainHandItem();
        ((Relic) ((Weapon) s.getItem()).family).power().landed(p, s, z, 5, true);
    }

    public static boolean skill(ServerPlayer p) {
        Relic.use(p);
        return Relic.left(p, (Relic) ((Weapon) p.getMainHandItem().getItem()).family) > 0;
    }

    /** Every moment a relic can react to. Returns what went wrong, or null. */
    public static String relic(ServerPlayer p, ItemStack s, LivingEntity z) {
        Weapon w = (Weapon) s.getItem();
        Relic r = (Relic) w.family;
        p.setItemInHand(InteractionHand.MAIN_HAND, s);
        try {
            Power power = r.power();
            for (int i = 0; i < 3; i++) use(p, s, i);
            power.held(p, s);
            power.landed(p, s, z, 5, true);
            power.parried(p, s, z.damageSources().mobAttack(z), 4);
            power.hurt(p, s, z.damageSources().mobAttack(z), 4);
            power.kill(p, s, z);
            Relic.refresh(p, s);
            Relic.use(p);
            if (Relic.left(p, r) == 0) {
                // Some skills need something first: a mark, a charge. Then a second try has to work.
                r.charge(s, 100);
                Relic.use(p);
            }
            return Relic.left(p, r) > 0 ? null : NOTHING;
        } catch (RuntimeException e) {
            e.printStackTrace(System.out);
            return e.toString();
        }
    }

    /** What a tick does with the things a player carries. */
    public static void look(ServerPlayer p) {
        Sets.look(p);
    }

    /** The same as if the player stood in that world. "" is the Nether. */
    public static void look(ServerPlayer p, String here) {
        Sets.look(p, here);
    }

    /** What reaches somebody from this player in that world with a weapon of this set at that level: a swing, a full bow, a pet, a totem, and the skill of a special weapon. */
    public static double[] lands(GameTestHelper t, ServerPlayer p, String ns, int level, String relic, String here) {
        double[] out = new double[5];
        String[] with = {ns + ":set_weapon", ns + ":set_bow", ns + ":set_catalyst", ns + ":set_totem", relic};
        for (int i = 0; i < with.length; i++) {
            ItemStack s = new ItemStack(CombatSystem.WEAPONS.get(with[i]));
            if (i < 4) s.set(CombatSystem.LEVEL, level);
            p.setItemInHand(InteractionHand.MAIN_HAND, s);
            Sets.look(p, here);
            Fighter f = Fighter.of(p);
            f.fall();
            Zombie z = zombie(t, p, 1.8);
            z.getAttribute(Attributes.ARMOR).setBaseValue(0);
            if (i == 0) {
                f.step = 2;
                f.ready = f.now;
                Moves.swing(p);
            } else if (i == 1) {
                loose(p, s);
                for (Shot shot : t.getLevel().getEntitiesOfClass(Shot.class, p.getBoundingBox().inflate(6))) {
                    out[i] = shot.damage;
                    shot.discard();
                }
            } else if (i < 4) {
                Moves.special(p, s, (Weapon) s.getItem());
                f.helpers.getLast().strike(p, z, 1);
            } else {
                Relic.refresh(p, s);
                Relic.use(p);
            }
            if (i != 1) out[i] = 1000 - z.getHealth();
            z.discard();
            f.fall();
        }
        return out;
    }

    /** At a forge: everything in the bag and on the body that takes this upgrade gets one, as long as there are any. How many got better. */
    public static int make(ServerPlayer p, String upgrade) {
        int n = 0;
        var bag = p.getInventory();
        for (int i = 0; i < bag.getContainerSize(); i++) {
            int at = bag.findSlotMatchingItem(new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(upgrade))));
            if (at < 0) break;
            Forge.Done d = Forge.combine(bag.getItem(i), bag.getItem(at));
            if (d == null) continue;
            bag.getItem(at).shrink(1);
            bag.setItem(i, d.out());
            Forge.taken(p, d.out());
            n++;
        }
        return n;
    }

    /** For tests: as if the player had made everything of this set they carry that good. */
    public static void level(ServerPlayer p, String ns, String track, int level) {
        Sets.level(p, ns, track, level);
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (Sets.worldOf(s).equals(ns) && Sets.trackOf(s).equals(track)) s.set(CombatSystem.LEVEL, level);
        }
    }

    /** Every moment of a set at every level, with an ordinary enemy and one that is nearly dead. Returns what broke, or null. */
    public static String power(ServerPlayer p, String ns, Weapon w, LivingEntity z) {
        try {
            for (int level = 1; level <= Sets.MOST; level++) {
                level(p, ns, "weapon", level);
                level(p, ns, "armor", level);
                ItemStack s = new ItemStack(w);
                s.set(CombatSystem.LEVEL, level);
                p.setItemInHand(InteractionHand.MAIN_HAND, s);
                Fighter f = Fighter.of(p);
                f.look();
                for (int i = 0; i < 13; i++) {
                    f.now += 5;
                    z.setHealth(z.getMaxHealth());
                    Strike.hit(p, z, s, 5, i % 3 == 2, p, net.minecraft.world.damagesource.DamageTypes.PLAYER_ATTACK);
                    f.tick();
                }
                p.setHealth(p.getMaxHealth());
                Defence.before(p, z.damageSources().mobAttack(z), 4);
                Defence.before(p, p.damageSources().fall(), 4);
                Defence.before(p, p.damageSources().inFire(), 4);
                w.family.kill(p, s, w.type, z);
                for (int i = 0; i < 45; i++) f.tick();
            }
            return null;
        } catch (RuntimeException e) {
            e.printStackTrace(System.out);
            return e.toString();
        }
    }

    /** Sword and all four pieces of a set at this level, and a player who has not fought yet. */
    private static ItemStack dress(ServerPlayer p, String ns, int level) {
        Sets.level(p, ns, "weapon", level);
        Sets.level(p, ns, "armor", level);
        for (Armour.Piece a : Armour.ALL.values()) if (a.world.equals(ns)) {
            ItemStack s = new ItemStack(a);
            s.set(CombatSystem.LEVEL, level);
            p.setItemSlot(a.getEquipmentSlot(), s);
        }
        ItemStack s = new ItemStack(CombatSystem.WEAPONS.get(ns + ":set_weapon"));
        s.set(CombatSystem.LEVEL, level);
        p.setItemInHand(InteractionHand.MAIN_HAND, s);
        Fighter f = Fighter.of(p);
        f.fall();
        f.look();
        // Nothing has rested or happened yet.
        dev.worldkeepers.core.Keeper.of(p).tag().remove("sets_rest");
        p.setOnGround(true);
        p.setHealth(p.getMaxHealth());
        return s;
    }

    /** Whether the main powers do what the plan says. Returns what does not. Some of it only shows after a few ticks: later is asked then. */
    public static List<String> powers(GameTestHelper t, ServerPlayer p, List<java.util.function.Supplier<String>> later) {
        List<String> wrong = new java.util.ArrayList<>();
        java.util.function.BiConsumer<String, Boolean> want = (what, is) -> {
            if (!is) wrong.add(what);
        };
        Fighter f = Fighter.of(p);
        LivingEntity z = zombie(t, p, 1.8);
        ItemStack plain = new ItemStack(CombatSystem.WEAPONS.get("worldkeepers:keeper_sword"));
        p.setItemInHand(InteractionHand.MAIN_HAND, plain);
        float one = blow(p, plain, z, false);
        java.util.function.BiPredicate<Float, Double> times = (is, x) -> Math.abs(is / one - x) < .06;

        ItemStack s = dress(p, "museum", 5);
        float left = Defence.before(p, z.damageSources().mobAttack(z), 10);
        want.accept("Clock armor lets half wait: " + left + " and " + f.waiting.size(), left == 5 && f.waiting.size() == 1);
        want.accept("Clock armor halves falls", Defence.before(p, p.damageSources().fall(), 10) == 5);
        Sets.freeze(z, 60);
        want.accept("Clock hits the frozen twice as hard", times.test(blow(p, s, z, false), 2d));
        z.discard();

        z = zombie(t, p, 1.8);
        s = dress(p, "workshop", 2);
        want.accept("Spring: the first hit counts twice", times.test(blow(p, s, z, false), 2d) && times.test(blow(p, s, z, false), 1d));
        p.setOnGround(false);
        want.accept("Spring hits harder from the air", times.test(blow(p, s, z, false), 1.35));
        z.discard();

        z = zombie(t, p, 1.8);
        LivingEntity beside = zombie(t, p, 3);
        s = dress(p, "buried_sun", 1);
        for (int i = 0; i < 7; i++) blow(p, s, z, false);
        want.accept("Solheart bursts too early", beside.getHealth() == 1000);
        blow(p, s, z, false);
        want.accept("Solheart does not burst after eight hits", beside.getHealth() < 1000);
        want.accept("Solheart armor halves fire", Defence.before(p, p.damageSources().inFire(), 10) == 5);

        s = dress(p, "last_migration", 1);
        want.accept("Runner stands still", times.test(blow(p, s, z, false), 1d));
        f.bag.put("runner", 100);
        want.accept("Runner at full speed", times.test(blow(p, s, z, false), 1.5));
        beside.discard();
        z.discard();

        LivingEntity dreamt = zombie(t, p, 1.8);
        s = dress(p, "sleeping_kingdom", 5);
        blow(p, s, dreamt, false);
        float then = dreamt.getHealth();
        Hooks.signal(p, DreamSet.CLICK);
        want.accept("Dream: nothing hurts after a click", Defence.before(p, dreamt.damageSources().mobAttack(dreamt), 10) == 0);
        want.accept("Dream: twice as strong after a click", times.test(blow(p, s, dreamt, false), 2d));
        later.add(() -> dreamt.getHealth() < then - one * 2.1 ? null : "Dream: no copy repeats the hit");
        f.bag.remove("dream safe until");
        want.accept("Dream: does not wake up", Defence.before(p, dreamt.damageSources().mobAttack(dreamt), 500) == 0 && p.getHealth() == p.getMaxHealth() / 2);
        want.accept("Dream: wakes up twice in ten minutes", Defence.before(p, dreamt.damageSources().mobAttack(dreamt), 500) > 0);

        z = zombie(t, p, 1.8);
        s = dress(p, "bone_orchard", 1);
        for (int i = 0; i < 4; i++) blow(p, s, z, false);
        want.accept("Bone does not crack", times.test(blow(p, s, z, false), 1.25));
        z.discard();

        z = zombie(t, p, 1.8);
        s = dress(p, "borrowed_moon", 1);
        for (int i = 0; i < 3; i++) blow(p, s, z, false);
        want.accept("Moon does not lift: " + z.getDeltaMovement(), z.getDeltaMovement().y > .5);
        want.accept("Moon armor halves falls", Defence.before(p, p.damageSources().fall(), 10) == 5);
        z.discard();

        LivingEntity target = zombie(t, p, 1.8);
        s = dress(p, "seventh_expedition", 2);
        for (int i = 0; i < 5; i++) blow(p, s, target, false);
        float before = target.getHealth();
        later.add(() -> target.getHealth() < before ? null : "War: the fifth hit does not explode");

        z = zombie(t, p, 1.8);
        s = dress(p, "false_heaven", 3);
        z.setPos(z.getX(), p.getY() - 3, z.getZ());
        want.accept("Angel hits harder from above", times.test(blow(p, s, z, false), 1.36));
        want.accept("Angel armor stops falls", Defence.before(p, p.damageSources().fall(), 10) == 0);
        z.discard();

        z = zombie(t, p, 1.8);
        beside = zombie(t, p, 3);
        s = dress(p, "empty_throne", 5);
        // The nearest of all others, and some of those from before still stand there.
        float others = beside.getHealth() + dreamt.getHealth() + target.getHealth();
        blow(p, s, z, false);
        others -= beside.getHealth() + dreamt.getHealth() + target.getHealth();
        want.accept("Royal does not hit a second one: " + others, times.test(others, 1d));
        want.accept("Royal does not stand up again", Defence.before(p, z.damageSources().mobAttack(z), 500) == 0 && p.getHealth() == p.getMaxHealth() / 2);
        z.discard();
        beside.discard();
        later.add(() -> {
            dreamt.discard();
            target.discard();
            return null;
        });
        return wrong;
    }

    /** What one hit takes from an enemy. */
    public static float blow(ServerPlayer p, ItemStack s, LivingEntity z, boolean heavy) {
        float before = z.getHealth();
        Fighter.of(p).now += 5;
        Strike.hit(p, z, s, 10, heavy, p, net.minecraft.world.damagesource.DamageTypes.PLAYER_ATTACK);
        return before - z.getHealth();
    }

    public static String types(GameTestHelper t, ServerPlayer p) {
        Fighter f = Fighter.of(p);
        // Scythe: drags in, and cuts deeper when little is left.
        Zombie z = zombie(t, p, 3);
        ItemStack s = held(p, Type.SCYTHE);
        Moves.melee(p, s, (Weapon) s.getItem(), 0, false, 1);
        if (z.getDeltaMovement().z >= 0) return "scythe does not drag: " + z.getDeltaMovement();
        z.setHealth(100);
        if (Heavy.reap(z) < 1.8f) return "scythe does not reap";
        z.discard();
        // Gauntlets: grab, throw.
        z = zombie(t, p, 1.6);
        s = held(p, Type.GAUNTLETS);
        Moves.special(p, s, (Weapon) s.getItem());
        if (f.bag.get("held") != z) return "gauntlets hold nobody";
        Moves.act(p, s, (Weapon) s.getItem(), 0, false);
        if (f.bag.get("held") != null || z.getDeltaMovement().z < 1) return "gauntlets do not throw";
        z.discard();
        // Flail: whirl hurts all around, the head flies.
        z = zombie(t, p, -2);
        s = held(p, Type.FLAIL);
        Moves.holding(p, s, (Weapon) s.getItem(), 24);
        if (z.getHealth() >= 1000) return "flail does not whirl";
        Moves.release(p, s, (Weapon) s.getItem(), 40);
        z.discard();
        // Cannon: four shots, then nothing until one is loaded, and the kick.
        s = held(p, Type.CANNON);
        for (int i = 0; i < 4; i++) Moves.act(p, s, (Weapon) s.getItem(), 0, false);
        if (!s.get(CombatSystem.SHELLS).isEmpty()) return "cannon keeps shells: " + s.get(CombatSystem.SHELLS);
        if (p.getDeltaMovement().z >= 0) return "cannon does not kick";
        Heavy.load(p, s, (Weapon) s.getItem());
        f.now += 10;
        Heavy.load(p, s, (Weapon) s.getItem());
        f.now += 10;
        Heavy.early(p);
        Heavy.load(p, s, (Weapon) s.getItem());
        return s.get(CombatSystem.SHELLS).equals(List.of(1, 2, 1)) ? null : "beat is wrong: " + s.get(CombatSystem.SHELLS);
    }

    private static ItemStack held(ServerPlayer p, Type type) {
        ItemStack s = new ItemStack(CombatSystem.WEAPONS.values().stream().filter(w -> w.type == type && w.family.id.equals("worldkeepers:keeper")).findFirst().orElseThrow());
        p.setItemInHand(InteractionHand.MAIN_HAND, s);
        return s;
    }

    public static void struck(ServerPlayer p, LivingEntity by) {
        p.invulnerableTime = 0;
        Defence.before(p, by.damageSources().mobAttack(by), 4);
    }

    public static void effects(ServerPlayer p) {
        Fighter f = Fighter.of(p);
        Hooks.EFFECTS.values().forEach(e -> {
            for (int i = 0; i < 40; i++) {
                f.now++;
                e.tick(p);
            }
            e.hurt(p, p.damageSources().inFire(), 3);
        });
    }
}
