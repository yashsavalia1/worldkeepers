package dev.worldkeepers.combat;

import com.google.gson.JsonObject;
import dev.worldkeepers.core.Content;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** Two seats for the nature of two other worlds. */
final class Genesis extends Family {
    private interface Nature {
        void act(ServerPlayer p, Vec3 at, LivingEntity target, float dmg);
    }

    private static final Map<String, String> PARTS = Map.of("spring", "pushes", "cord", "pulls", "lamp", "reveals");

    Genesis(JsonObject json) {
        super(json, "CLICK!", "SNAP!", "IT FITS!", "SPROING!");
        does(Type.SWORD, "Strikes take turns between the seats. The third does both.");
        does(Type.GREATSWORD, "Strikes take turns between the seats. The third does both.");
        does(Type.BOW, "The first seat acts where the arrow lands, the second a moment later.");
        does(Type.STAFF, "The big spell draws one circle for each seat. Where they overlap, both apply.");
        does(Type.DAGGERS, "One seat in each hand. The second bites harder right after the first.");
        does(Type.HAMMER, "The first seat answers when you block, the second when you slam.");
        does(Type.CATALYST, "Builds a helper. The first seat is its body, the second its temper.");
    }

    // ---- seats

    /** What a material does in a seat, or null if it does not fit. */
    static String fits(String item) {
        String path = item.substring(item.indexOf(':') + 1);
        if (item.startsWith("workshop:") && PARTS.containsKey(path)) return PARTS.get(path);
        Family f = familyOf(item);
        return f == null || f instanceof Genesis ? null : f.title + ": " + f.text;
    }

    static Family familyOf(String item) {
        for (Family f : CombatSystem.FAMILIES.values()) for (String k : new String[]{"metal", "boss", "puzzle"}) if (item.equals(Content.str(f.json, k, ""))) return f;
        return null;
    }

    private static Nature nature(String item) {
        String path = item.substring(item.indexOf(':') + 1);
        if (item.startsWith("workshop:")) switch (path) {
            case "spring" -> {
                return (p, at, t, dmg) -> Strike.around(p, at, 2).forEach(e -> {
                    Strike.hurt(p, e, dmg * .3f);
                    Strike.push(e, Strike.flat(e.position().subtract(p.position())).scale(1.1).add(0, .3, 0));
                });
            }
            case "cord" -> {
                return (p, at, t, dmg) -> Strike.around(p, at, 5).forEach(e -> {
                    Strike.hurt(p, e, dmg * .2f);
                    Strike.push(e, at.subtract(e.position()).scale(.3).add(0, .1, 0));
                });
            }
            case "lamp" -> {
                return (p, at, t, dmg) -> Strike.around(p, at, 7).forEach(e -> {
                    Strike.effect(e, MobEffects.GLOWING, 100, 0);
                    if (e == t) Strike.hurt(p, e, dmg * .5f);
                });
            }
            default -> {}
        }
        Family f = familyOf(item);
        return f == null || f instanceof Genesis ? null : f::small;
    }

    static List<String> seats(ItemStack s) {
        List<String> out = new ArrayList<>(s.getOrDefault(CombatSystem.SEATS, List.of()));
        while (out.size() < 2) out.add("");
        return out;
    }

    /** Lets one material act, also for the Apron's extra seat. */
    static boolean act(ServerPlayer p, String item, Vec3 at, LivingEntity target, float dmg) {
        Nature n = item.isEmpty() ? null : nature(item);
        if (n == null) return false;
        n.act(p, at, target, dmg);
        return true;
    }

    private boolean seat(ServerPlayer p, ItemStack s, int i, Vec3 at, LivingEntity target, float dmg) {
        return act(p, seats(s).get(i), at, target, dmg);
    }

    /** Dreamweave first, Embersteel second, on a bow. */
    private static boolean dawnecho(ItemStack s) {
        List<String> seats = seats(s);
        return familyOf(seats.get(0)) instanceof Somnium && familyOf(seats.get(1)) instanceof Solheart;
    }

    @Override
    public String name(ItemStack s, Weapon w) {
        return w.type == Type.BOW && dawnecho(s) ? "Dawnecho" : w.name;
    }

    @Override
    public void notes(ItemStack s, Type type, List<String> out) {
        List<String> seats = seats(s);
        for (int i = 0; i < 2; i++) out.add((i == 0 ? "First seat: " : "Second seat: ") + (seats.get(i).isEmpty() ? "empty" : Forge.itemName(seats.get(i))));
        if (type == Type.BOW && dawnecho(s)) out.add("A glowing copy stays where the arrow lands. Then it bursts into sunlight.");
    }

    @Override
    public List<String> hud(ItemStack s, Type type) {
        return seats(s).stream().filter(x -> !x.isEmpty()).map(Forge::itemName).toList();
    }

    // ---- weapons

    @Override
    void landed(ServerPlayer p, ItemStack s, Type t, LivingEntity target, float damage, boolean heavy) {
        Fighter f = Fighter.of(p);
        Vec3 at = target.position();
        if (t == Type.DAGGERS) {
            int hand = f.bag("hand", () -> 0);
            f.bag.put("hand", 1 - hand);
            boolean set = hand == 1 && target == f.bag.get("first");
            if (seat(p, s, hand, at, target, damage * (set ? 1.5f : .8f)) && set) Strike.say(p, Strike.top(target), "CLICK!", bright, .7f);
            f.bag.put("first", hand == 0 ? target : null);
        } else if (t.blade()) {
            // One nature per swing, not one per body.
            if (f.bag.put("swung", f.now) instanceof Long then && then == f.now) return;
            if (heavy || f.step == 0) seat(p, s, 0, at, target, damage * .7f);
            if (heavy || f.step == 1) seat(p, s, 1, at, target, damage * .7f);
        }
    }

    @Override
    void shot(ServerPlayer p, ItemStack s, Type t, Shot shot, boolean full) {
        float dmg = shot.damage;
        boolean dawn = full && t == Type.BOW && dawnecho(s);
        shot.onEnd = (b, at) -> {
            ServerPlayer now = b.owner();
            if (now == null) return;
            LivingEntity target = b.seen.stream().findFirst().orElse(null);
            if (dawn) {
                Vis.orb(now.serverLevel(), at.add(0, .3, 0), .6f, 0xFFF2C0, 34);
                Vis.disc(now.serverLevel(), Strike.ground(now.serverLevel(), at).add(0, .06, 0), 4.6f, 0xFFB850, 34);
                Strike.sound(now, at, SoundEvents.AMETHYST_BLOCK_RESONATE, 1, .8f);
                Strike.later(now, 32, q -> {
                    float k = spend(q, s);
                    Moves.burst(q, this, at, 4.6f * k, dmg * 1.5f * k, List.of());
                    Vis.pillar(q.serverLevel(), Strike.ground(q.serverLevel(), at), 1.5f, 9, 0xFFD070, 14);
                    Strike.around(q, at, 4.6 * k).forEach(e -> e.igniteForSeconds(4));
                    Strike.say(q, at.add(0, 1.5, 0), "GOOD MORNING!", 0xFFD070, 1.6f);
                });
                return;
            }
            float power = dmg * (full ? .8f : .4f);
            seat(now, s, 0, at, target, power);
            Strike.later(now, 20, q -> seat(q, s, 1, target != null && target.isAlive() ? target.position() : at, target, power));
        };
    }

    @Override
    void bolt(ServerPlayer p, ItemStack s, Shot shot) {
        Fighter f = Fighter.of(p);
        int hand = f.bag("hand", () -> 0);
        f.bag.put("hand", 1 - hand);
        float dmg = shot.damage * .5f;
        if (((Weapon) s.getItem()).type != Type.CATALYST) shot.onHit = (b, e) -> seat(p, s, hand, e.position(), e, dmg);
    }

    @Override
    boolean cast(ServerPlayer p, ItemStack s, Vec3 at, float full, float dmg) {
        List<String> seats = seats(s);
        if (seats.get(0).isEmpty() && seats.get(1).isEmpty()) return false;
        Vec3 side = Vec3.directionFromRotation(0, p.getYRot() + 90).scale(1.5);
        float r = 2.4f + full * .8f;
        for (int i = 0; i < 2; i++) {
            if (seats.get(i).isEmpty()) continue;
            int n = i;
            Vec3 mid = Strike.ground(p.serverLevel(), at.add(side.scale(i == 0 ? -1 : 1)).add(0, 1, 0));
            Family f = familyOf(seats.get(i));
            int color = f == null ? bright : f.bright;
            Vis.disc(p.serverLevel(), mid.add(0, .06, 0), r, color, 76);
            Strike.going(p, mid, 4, 18, (now, k) -> {
                Vis.ring(now.serverLevel(), mid.add(0, .1, 0), r, color, 9);
                for (LivingEntity e : Strike.around(now, mid.add(0, .6, 0), r).stream().limit(5).toList()) {
                    Strike.spell(now, e, dmg * .14f);
                    act(now, seats.get(n), e.position(), e, dmg * .2f);
                }
            });
        }
        Strike.sound(p, at, SoundEvents.SMITHING_TABLE_USE, 1, 1.2f);
        return true;
    }

    @Override
    void blocked(ServerPlayer p, ItemStack s, Type t, DamageSource source, float stopped) {
        if (source.getEntity() instanceof LivingEntity e) seat(p, s, 0, e.position(), e, CombatSystem.damage(s) * .8f);
    }

    @Override
    void slam(ServerPlayer p, ItemStack s, Vec3 at, float r, int charge, float dmg) {
        seat(p, s, 1, at, Strike.nearest(p, at, r), dmg * .7f);
    }

    @Override
    void summon(ServerPlayer p, ItemStack s, Helper h) {
        List<String> seats = seats(s);
        Family body = familyOf(seats.get(0));
        h.look("mob:worldkeepers:helper_recruit");
        h.tint(body == null ? bright : body.bright);
        if (body != null) h.toughness(h.getMaxHealth() * 1.5f);
        h.size(body == null ? .8f : 1.05f);
        h.onHit = (x, t) -> act(p, seats.get(1), t.position(), t, x.power * .7f);
    }

    @Override
    void totem(ServerPlayer p, ItemStack s, Helper h) {
        super.totem(p, s, h);
        List<String> seats = seats(s);
        int[] n = {0};
        h.onHit = (x, t) -> act(p, seats.get(n[0]++ % 2), t.position(), t, x.power * .7f);
    }
}
