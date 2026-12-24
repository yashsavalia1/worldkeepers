package dev.worldkeepers.skills;

import dev.worldkeepers.core.Keeper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

/** For tests and scenes: skips weapon, cooldown and price. */
public final class SkillProbe {
    private SkillProbe() {}

    public static void choose(ServerPlayer p, String id) {
        SkillSystem.choose(p, id);
    }

    public static boolean buy(ServerPlayer p, String id) {
        return SkillSystem.buy(p, id);
    }

    public static void give(ServerPlayer p, String... ids) {
        for (String id : ids) Keeper.of(p).sub("tree").putBoolean(id, true);
        Nodes.refresh(p);
    }

    /** Puts the player on the class trial of a world until the next look, a second at most. */
    public static void trial(ServerPlayer p, String ns) {
        State s = Fight.state(p);
        s.trial = ns;
        s.met.clear();
        Keeper.of(p).sub("trials").remove(ns);
    }

    public static void refresh(ServerPlayer p) {
        Nodes.refresh(p);
    }

    public static boolean cast(ServerPlayer p, String id, boolean down) {
        return SkillSystem.cast(p, id, down, true);
    }

    /** Like the key: with weapon, cooldown and price. */
    public static boolean press(ServerPlayer p, String id, boolean down) {
        return SkillSystem.cast(p, id, down, false);
    }

    public static float power(ServerPlayer p) {
        return Fight.power(p);
    }

    public static float mend(ServerPlayer p, LivingEntity to, double amount) {
        return Fight.mend(p, to, amount);
    }

    public static String type(net.minecraft.world.item.ItemStack stack) {
        return Fight.type(stack);
    }

    /** A bow, fully drawn. */
    public static void draw(ServerPlayer p) {
        var a = new net.minecraft.world.entity.projectile.Arrow(p.level(), p, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ARROW), p.getMainHandItem());
        a.shootFromRotation(p, p.getXRot(), p.getYRot(), 0, 3, 0);
        a.setCritArrow(true);
        a.setBaseDamage(Fight.power(p) / 3.6);
        p.level().addFreshEntity(a);
    }

    public static boolean dazed(LivingEntity e) {
        return Fight.dazed(e);
    }

    /** An arrow of a technique hits somebody, or without a share the one of a bow for a plain good hit. */
    public static void struck(ServerPlayer p, LivingEntity t, double share) {
        var a = new net.minecraft.world.entity.projectile.Arrow(p.level(), p, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ARROW), p.getMainHandItem());
        if (share > 0) Archer.stands(a, share);
        t.invulnerableTime = 0;
        t.hurt(p.damageSources().arrow(a, p), Fight.power(p) / Fight.factor(p));
    }

    /** Traps of an archer that lie out there. */
    public static long traps(ServerPlayer p) {
        return Fight.state(p).zones.stream().filter(z -> Archer.TRAPS.contains(z.kind)).count();
    }

    public static boolean on(ServerPlayer p, String key) {
        return Fight.state(p).on(key);
    }

    public static int count(ServerPlayer p, String key) {
        return Fight.state(p).n(key);
    }

    public static boolean held(LivingEntity e) {
        return Fight.held(e);
    }

    /** Circles, traps, domes and lines that lie out there. */
    public static java.util.List<String> places(ServerPlayer p) {
        return Fight.state(p).zones.stream().map(z -> z.kind).toList();
    }

    /** One arrow at somebody. */
    public static void arrow(ServerPlayer p, LivingEntity t) {
        if (Keeper.of(p).tag().getString("class").equals("archer")) Archer.shoot(p, p.getEyePosition(), Fight.mid(t).subtract(p.getEyePosition()), .3);
    }

    /** A pet, two totems and a flying knife in front of the player, for the picture. */
    public static void show(ServerPlayer p) {
        State s = Fight.state(p);
        var at = p.position().add(Fight.flat(p.getLookAngle()).scale(4));
        Helper.spawn(p, s, "creature", at.add(-1.6, 0, 0), 0);
        Helper.spawn(p, s, "small", at.add(-2.8, 0, .4), 0);
        Helper.spawn(p, s, "shoot", at.add(1, 0, 0), 0);
        Helper.spawn(p, s, "heal", at.add(2.2, 0, .3), 0);
        Helper.spawn(p, s, "bird", at.add(0, 1.6, 0), 0);
    }

    /** Like the key, with this one learnt and chosen. */
    public static void ability(ServerPlayer p, String id) {
        Keeper.of(p).flag("ability_" + id, true);
        Keeper.of(p).tag().putString("ability", id);
        Abilities.use(p);
    }

    public static void leave(ServerPlayer p) {
        Fight.leave(p);
        p.server.getPlayerList().remove(p);
    }
}
