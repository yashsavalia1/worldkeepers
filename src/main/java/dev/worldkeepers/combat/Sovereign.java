package dev.worldkeepers.combat;

import com.google.gson.JsonObject;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** Call on those you have beaten. A service is "gesture|look", three at most, the last one beaten is the last in the list. */
final class Sovereign extends Family {
    private static final int LIVERY = 0xD8F0D090, GILT = 0xF0D090;
    private static final String[] BOWS = {"AT YOUR SERVICE", "MY PLEASURE", "GOOD DAY", "WE ARE EVEN"};

    Sovereign(JsonObject json) {
        super(json, "BY ORDER!", "KNEEL!", "NEXT, PLEASE!", "STAMPED!");
        String blade = "Your heavy swing points: the last enemy you beat rises beside you and charges there.";
        does(Type.SWORD, blade);
        does(Type.GREATSWORD, blade);
        does(Type.BOW, "A full arrow marks its target. Everybody who owes you a service strikes it together.");
        does(Type.STAFF, "The big spell calls all three in a circle around you, facing outward.");
        does(Type.DAGGERS, "Dash and change places with a called enemy. It stands where the blow lands.");
        does(Type.HAMMER, "A called enemy takes the next hit for you, then your slam comes down with its weight added.");
        does(Type.CATALYST, "Keeps one beaten enemy as a companion. Dismiss it with thanks, and its last deed is twice as strong.");
    }

    @Override
    void kill(ServerPlayer p, ItemStack s, Type t, LivingEntity dead) {
        List<String> list = memory(s);
        if (t == Type.CATALYST && Moves.companion(p) != null) return;
        list.add(Ossuary.gesture(dead) + "|" + Strike.look(dead));
        while (list.size() > (t == Type.CATALYST ? 1 : 3)) list.removeFirst();
        memory(s, list);
        Strike.say(p, Strike.top(dead), "OWES YOU ONE", bright, .8f);
        Strike.sound(p, p.position(), SoundEvents.BOOK_PAGE_TURN, 1, .8f);
    }

    private static String look(String m) {
        return m.substring(m.indexOf('|') + 1);
    }

    @Override
    public List<String> hud(ItemStack s, Type type) {
        return memory(s).stream().map(m -> Strike.nameOf(look(m))).toList();
    }

    @Override
    public void notes(ItemStack s, Type type, List<String> out) {
        List<String> list = memory(s);
        out.add(list.isEmpty() ? "Nobody owes you a service yet." : "At your service: " + String.join(", ", hud(s, type)));
    }

    private String last(ItemStack s) {
        List<String> list = memory(s);
        if (list.isEmpty()) return null;
        String m = list.removeLast();
        memory(s, list);
        return m;
    }

    private Helper call(ServerPlayer p, String m, Vec3 at, float power, int life) {
        Helper h = new Helper(p, Strike.ground(p.serverLevel(), at.add(0, .6, 0)));
        h.look(look(m));
        h.tint(LIVERY);
        h.life = life;
        h.power = power;
        h.toughness(60 + power * 4);
        h.onEnd = x -> Strike.say(p, Strike.top(x), BOWS[x.getRandom().nextInt(BOWS.length)], GILT, .8f);
        Fighter.of(p).helpers.add(h);
        p.level().addFreshEntity(h);
        Vis.ring(p.serverLevel(), h.position().add(0, .1, 0), 1.4f, GILT, 9);
        Strike.sound(p, at, SoundEvents.BELL_BLOCK, .6f, 1.7f);
        return h;
    }

    @Override
    boolean swing(ServerPlayer p, ItemStack s, Type t, int step, boolean heavy) {
        if (!heavy || t == Type.DAGGERS) return false;
        String m = last(s);
        if (m == null) return false;
        Vec3 side = p.position().add(Vec3.directionFromRotation(0, p.getYRot() + 55).scale(1.4));
        float k = spend(p, s);
        Ossuary.play(p, "charge|" + look(m), side, Strike.spot(p, 18).subtract(side), CombatSystem.damage(s) * 1.7f * k, LIVERY, 0);
        return false;
    }

    @Override
    void shot(ServerPlayer p, ItemStack s, Type t, Shot shot, boolean full) {
        if (!full || memory(s).isEmpty()) return;
        float dmg = CombatSystem.damage(s);
        shot.onHit = (b, e) -> {
            ItemStack bow = p.getMainHandItem();
            if (bow.getItem() != s.getItem()) return;
            List<String> all = memory(bow);
            if (all.isEmpty()) return;
            memory(bow, List.of());
            float k = spend(p, bow);
            Strike.say(p, Strike.top(e), "ALL TOGETHER!", GILT, 1.3f);
            for (int i = 0; i < all.size(); i++) {
                Vec3 at = e.position().add(Vec3.directionFromRotation(0, p.getYRot() + 60 + i * 120).scale(1.8));
                Helper h = call(p, all.get(i), at, dmg * .9f * k, 26);
                h.passive = true;
                h.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, e.getEyePosition());
                Strike.later(p, 9, now -> {
                    if (!e.isAlive() || !h.isAlive()) return;
                    h.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                    h.strike(now, e, 1);
                });
            }
            Strike.later(p, 9, now -> Strike.feel(now, e.position(), 2, true));
        };
    }

    @Override
    boolean cast(ServerPlayer p, ItemStack s, Vec3 at, float full, float dmg) {
        List<String> all = memory(s);
        if (all.isEmpty()) {
            p.displayClientMessage(Component.literal("Nobody owes you a service yet."), true);
            return false;
        }
        memory(s, List.of());
        float k = spend(p, s);
        for (int i = 0; i < all.size(); i++) {
            Vec3 out = Vec3.directionFromRotation(0, p.getYRot() + i * 360f / all.size());
            Helper h = call(p, all.get(i), p.position().add(out.scale(2.2)), dmg * .45f * k, 160);
            h.setYRot(p.getYRot() + i * 360f / all.size());
            h.yHeadRot = h.yBodyRot = h.getYRot();
            h.still = true;
            h.range = 3.6;
            h.every = 14;
            h.taunt = 8;
        }
        Strike.say(p, Strike.top(p), "FORM UP!", GILT, 1.3f);
        return true;
    }

    @Override
    boolean dash(ServerPlayer p, ItemStack s) {
        String m = last(s);
        if (m == null) return false;
        Helper h = call(p, m, p.position(), CombatSystem.damage(s) * .8f, 70);
        h.taunt = 9;
        h.still = true;
        h.range = 3;
        Strike.say(p, Strike.top(h), "AFTER YOU", GILT, 1);
        return false;
    }

    @Override
    float hurt(ServerPlayer p, ItemStack s, Type t, DamageSource source, float amount) {
        Fighter f = Fighter.of(p);
        if (t != Type.HAMMER || !(source.getEntity() instanceof LivingEntity by) || f.now < f.bag("allow", () -> 0L)) return amount;
        String m = last(s);
        if (m == null) return amount;
        f.bag.put("allow", f.now + 100);
        Vec3 to = p.position().add(Strike.flat(by.position().subtract(p.position())).scale(1.1));
        Helper h = call(p, m, to, 0, 24);
        h.passive = true;
        charge(s, charge(s) + 50);
        Strike.say(p, Strike.top(h), "ALLOW ME", GILT, 1.1f);
        Strike.sound(p, to, SoundEvents.SHIELD_BLOCK, 1, .8f);
        return 0;
    }

    @Override
    void summon(ServerPlayer p, ItemStack s, Helper h) {
        List<String> list = memory(s);
        if (list.isEmpty()) {
            super.summon(p, s, h);
            p.displayClientMessage(Component.literal("Nobody owes you a service yet. A sprite comes instead."), true);
            return;
        }
        h.look(look(list.getFirst()));
        h.tint(LIVERY);
        h.power *= 1.5f;
    }

    @Override
    void order(ServerPlayer p, ItemStack s, Helper h, LivingEntity target) {
        List<String> list = memory(s);
        if (!list.isEmpty()) Ossuary.play(p, list.getFirst(), h.position(), target.position().subtract(h.position()), h.power * 1.6f, LIVERY, 0);
    }

    @Override
    void dismiss(ServerPlayer p, ItemStack s, Helper h) {
        String m = last(s);
        Strike.say(p, Strike.top(h), m == null ? "BYE!" : "THANK YOU!", GILT, 1.2f);
        if (m != null) {
            LivingEntity t = Strike.nearest(p, h.position(), 14);
            Vec3 dir = t == null ? p.getLookAngle() : t.position().subtract(h.position());
            Ossuary.play(p, m, h.position(), dir, h.power * 3.2f, LIVERY, 40);
        }
        h.home();
    }

    @Override
    void totem(ServerPlayer p, ItemStack s, Helper h) {
        super.totem(p, s, h);
        String m = last(s);
        if (m == null) return;
        h.look(look(m));
        h.tint(LIVERY);
        h.power *= 1.5f;
    }

    @Override
    void small(ServerPlayer p, Vec3 at, LivingEntity target, float dmg) {
        if (target == null) return;
        Helper h = call(p, "bite|" + Strike.look(target), at.add(Strike.flat(p.getLookAngle()).scale(1.6)), dmg, 20);
        h.passive = true;
        Strike.later(p, 7, now -> {
            if (target.isAlive() && h.isAlive()) h.strike(now, target, .8f);
        });
    }
}
