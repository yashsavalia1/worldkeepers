package dev.worldkeepers.combat;

import com.google.gson.JsonObject;
import dev.worldkeepers.core.Fx;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** The weapons of one set. What they can do stands in {@link SetPower}. */
public final class SetFamily extends Family {
    public final String ns;

    SetFamily(JsonObject json) {
        super(json, "WHACK!", "SMACK!", "THUD!", "CRACK!");
        ns = id.substring(0, id.indexOf(':'));
    }

    /** One swing or shot, whoever and however many it hits. */
    private static final class Swing {
        int n;
        long at = -99;
    }

    /** A hit of a set weapon. n: which one it is since the weapon was taken in hand. first: the first enemy of this swing. */
    record Blow(ServerPlayer p, Fighter f, ItemStack s, Type t, LivingEntity target, boolean heavy, boolean first, int n, int level) {
        /** Damage of one plain hit of this kind of weapon. */
        float plain() {
            return CombatSystem.damage(s) * t.power;
        }

        boolean every(int k) {
            return n % k == 0;
        }

        /** The big swing, the full draw, the big spell. Weapons without one have a strong hit every third time. */
        boolean strong() {
            return heavy || !t.blade() && !t.bow() && every(3);
        }
    }

    private Blow blow(ServerPlayer p, ItemStack s, Type t, LivingEntity target, boolean heavy, boolean counts) {
        Fighter f = Fighter.of(p);
        Swing w = f.bag("swing " + ns, Swing::new);
        boolean first = f.now - w.at > 2;
        if (counts && first) {
            w.n++;
            w.at = f.now;
            f.bag.put("landed " + ns, 0);
        }
        return new Blow(p, f, s, t, target, heavy, first, w.n, Sets.level(s));
    }

    @Override
    void tick(Fighter f, ServerPlayer p, ItemStack s, Type t) {
        SetPower.of(ns).held(f, p, s, Sets.level(s));
    }

    @Override
    float hit(ServerPlayer p, ItemStack s, Type t, LivingEntity target, float damage, boolean heavy) {
        return SetPower.of(ns).hit(blow(p, s, t, target, heavy, true), damage);
    }

    @Override
    void landed(ServerPlayer p, ItemStack s, Type t, LivingEntity target, float damage, boolean heavy) {
        Blow b = blow(p, s, t, target, heavy, false);
        int before = b.f.bag("landed " + ns, () -> 0);
        b.f.bag.put("landed " + ns, before + 1);
        SetPower.of(ns).landed(new Blow(p, b.f, s, t, target, heavy, before == 0, b.n, b.level), damage);
    }

    @Override
    void kill(ServerPlayer p, ItemStack s, Type t, LivingEntity dead) {
        SetPower.of(ns).beat(Fighter.of(p), p, s, dead, Sets.level(s));
    }

    @Override
    float hurt(ServerPlayer p, ItemStack s, Type t, DamageSource source, float amount) {
        return SetPower.of(ns).hurt(Fighter.of(p), p, s, source, amount, Sets.level(s));
    }

    static void word(Blow b, String word, int color) {
        Fx.popup(b.p.serverLevel(), Strike.top(b.target), word, color, .9f);
    }
}
