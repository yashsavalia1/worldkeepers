package dev.worldkeepers.combat;

import com.google.gson.JsonObject;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Fx;
import dev.worldkeepers.mob.WkMob;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** Use what the dead creature could do. A memory is "gesture|look". */
final class Ossuary extends Family {
    static final List<String> GESTURES = List.of("bite", "charge", "throw", "grab", "spit", "shell");
    private static final int BONE = 0xC8EFE6CC;

    Ossuary(JsonObject json) {
        super(json, "CRACK!", "RATTLE!", "CRUNCH!", "KNOCK KNOCK!");
        String heavy = "A heavy swing throws the skeleton of your last kill forward. It does what the creature could do.";
        does(Type.SWORD, heavy);
        does(Type.GREATSWORD, heavy);
        does(Type.BOW, "A full draw loads your last kill into the arrow. Where it lands, the creature rises and does its trick once.");
        does(Type.STAFF, "Holds three kills. The big spell lets one go, sneaking lets all go in order.");
        does(Type.DAGGERS, "After a kill you wear its shape and its kind ignores you. Your next stab ends that with its trick.");
        does(Type.HAMMER, "A slam raises a wall of the last kill's bones. The wall bites, holds, spits or throws blows back.");
        does(Type.CATALYST, "Grows your kill into a companion. The longer you keep the same one, the larger it gets. Sneak and right click with nobody out to forget it.");
    }

    // ---- memories

    static String gesture(LivingEntity e) {
        if (e instanceof WkMob w) return Content.str(w.json(), "gesture", "bite");
        return switch (BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath()) {
            case "skeleton", "stray", "bogged", "pillager", "drowned", "snow_golem" -> "throw";
            case "spider", "cave_spider", "enderman", "piglin", "piglin_brute" -> "grab";
            case "creeper", "blaze", "ghast", "witch", "llama", "breeze", "slime", "magma_cube" -> "spit";
            case "ravager", "hoglin", "zoglin", "goat", "vindicator", "vex", "phantom" -> "charge";
            case "shulker", "turtle", "guardian", "elder_guardian", "iron_golem", "warden" -> "shell";
            default -> "bite";
        };
    }

    private static int room(Type t) {
        return t == Type.STAFF || t == Type.SPELLBOOK ? 3 : 1;
    }

    @Override
    void kill(ServerPlayer p, ItemStack s, Type t, LivingEntity dead) {
        Fighter f = Fighter.of(p);
        String g = (String) f.bag.remove("nextGesture");
        String now = (g == null ? gesture(dead) : g) + "|" + Strike.look(dead);
        List<String> list = memory(s);
        if (t == Type.CATALYST) {
            if (list.isEmpty()) memory(s, List.of(now));
            return;
        }
        if (t == Type.DAGGERS) wear(p, s, now, dead);
        list.add(now);
        while (list.size() > room(t)) list.removeFirst();
        memory(s, list);
        Vis.beam(p.serverLevel(), dead.position().add(0, .8, 0), p.position().add(0, 1, 0), .12f, bright, 12);
        Strike.sound(p, p.position(), SoundEvents.SKELETON_AMBIENT, .5f, 1.5f);
    }

    /** Takes the oldest memory, or null. Rooted ones play without using it up. */
    private String take(ServerPlayer p, ItemStack s) {
        List<String> list = memory(s);
        if (list.isEmpty()) return null;
        if (CombatSystem.has(p, "bone_orchard:roots") && Fighter.of(p).still(40)) return list.getFirst();
        String m = list.removeFirst();
        memory(s, list);
        return m;
    }

    @Override
    public List<String> hud(ItemStack s, Type type) {
        return memory(s).stream().filter(m -> m.contains("|")).map(m -> m.substring(0, m.indexOf('|')).toUpperCase(Locale.ROOT)).toList();
    }

    @Override
    public void notes(ItemStack s, Type type, List<String> out) {
        for (String m : memory(s)) {
            if (m.contains("|")) out.add("Remembers: " + Strike.nameOf(m.substring(m.indexOf('|') + 1)) + ", " + m.substring(0, m.indexOf('|')));
            else if (m.startsWith("age:")) out.add("Kept for " + m.substring(4) + " minutes");
        }
        if (memory(s).isEmpty()) out.add("Remembers nobody yet.");
    }

    // ---- gestures

    /** The creature rises in bone and does its one trick. */
    static void play(ServerPlayer p, String memory, Vec3 at, Vec3 dir, float dmg, int tint, int stays) {
        int bar = memory.indexOf('|');
        String gesture = memory.substring(0, bar);
        Vec3 way = Strike.flat(dir);
        Helper h = new Helper(p, Strike.ground(p.serverLevel(), at.add(0, .6, 0)));
        h.look(memory.substring(bar + 1));
        h.tint(tint);
        h.passive = h.still = true;
        h.life = Math.max(stays, 26);
        h.setYRot((float) Math.toDegrees(Math.atan2(-way.x, way.z)));
        h.yHeadRot = h.yBodyRot = h.getYRot();
        Fighter.of(p).helpers.add(h);
        p.level().addFreshEntity(h);
        Strike.puff(p, h.position().add(0, .6, 0), ParticleTypes.WHITE_ASH, 20, .4, .05);
        Strike.sound(p, at, SoundEvents.SKELETON_HURT, .8f, .7f);
        int color = tint & 0xFFFFFF;
        Strike.later(p, 5, now -> {
            if (h.isRemoved()) return;
            Vec3 from = h.position();
            switch (gesture) {
                case "charge" -> {
                    Set<LivingEntity> hit = new HashSet<>();
                    Strike.going(now, from, 12, 1, (q, i) -> {
                        if (h.isRemoved()) return;
                        Vec3 to = Strike.ground(q.serverLevel(), from.add(way.scale(i * .95)).add(0, 1.1, 0));
                        h.setPos(to);
                        Strike.puff(q, to.add(0, .2, 0), ParticleTypes.CLOUD, 2, .2, .02);
                        for (LivingEntity e : Strike.around(q, to.add(0, .8, 0), 1.6)) {
                            if (!hit.add(e) || !Strike.hurt(q, e, dmg * 1.2f)) continue;
                            Strike.push(e, way.scale(.8).add(0, .35, 0));
                            Strike.feel(q, e.position(), 2, false);
                        }
                    });
                    Strike.say(now, Strike.top(h), "CHARGE!", color, 1.1f);
                }
                case "throw" -> {
                    for (int i = -1; i <= 1; i++) fling(now, h, way, i * 12, dmg * .55f, true, color);
                    Strike.say(now, Strike.top(h), "CATCH!", color, 1);
                }
                case "spit" -> {
                    for (int i = -3; i <= 3; i++) fling(now, h, way, i * 11, dmg * .4f, false, color);
                    Strike.say(now, Strike.top(h), "PTOO!", color, 1.1f);
                }
                case "grab" -> {
                    Vec3 mid = from.add(way.scale(1.8));
                    for (LivingEntity e : Strike.around(now, mid, 6)) {
                        Vis.beam(now.serverLevel(), h.getEyePosition(), e.getBoundingBox().getCenter(), .1f, color, 10);
                        Strike.hurt(now, e, dmg * .5f);
                        Strike.push(e, mid.subtract(e.position()).scale(.28).add(0, .15, 0));
                        Strike.stun(e, 30);
                    }
                    Strike.say(now, Strike.top(h), "GOTCHA!", color, 1.1f);
                }
                case "shell" -> {
                    Strike.effect(now, MobEffects.DAMAGE_RESISTANCE, 80, 1);
                    Vis.orb(now.serverLevel(), from.add(0, .8, 0), 1.9f, color, 60);
                    for (LivingEntity e : Strike.around(now, from, 3.4)) if (Strike.hurt(now, e, dmg * .5f)) Strike.push(e, Strike.flat(e.position().subtract(from)).scale(.8).add(0, .25, 0));
                    Strike.going(now, from, 30, 2, (q, i) -> back(q, from.add(0, .8, 0), 2.4));
                    Strike.say(now, Strike.top(h), "CLONK!", color, 1.1f);
                }
                default -> {
                    LivingEntity e = Strike.nearest(now, from.add(way.scale(2)), 7);
                    if (e == null) return;
                    Vec3 to = e.position().subtract(Strike.flat(e.position().subtract(from)).scale(.9));
                    h.setPos(to);
                    if (Strike.hurt(now, e, dmg * 1.4f)) Strike.feel(now, e.position(), 2, true);
                    Strike.sound(now, to, SoundEvents.PHANTOM_BITE, 1, .8f);
                    Strike.say(now, Strike.top(e), "CHOMP!", color, 1.2f);
                }
            }
        });
    }

    private static void fling(ServerPlayer p, Helper h, Vec3 way, float turn, float dmg, boolean bone, int color) {
        Shot b = new Shot(p, bone ? Shot.ITEM : Shot.ORB, color, bone ? .6f : .3f);
        if (bone) b.item(new ItemStack(Items.BONE));
        b.setPos(h.getEyePosition());
        b.real = false;
        b.kind = bone ? DamageTypes.THROWN : DamageTypes.INDIRECT_MAGIC;
        b.damage = dmg;
        b.life = 30;
        if (bone) b.homing = Strike.nearest(p, h.position().add(way.scale(5)), 8);
        b.shoot(way.yRot((float) Math.toRadians(turn)).add(0, .08, 0), 1.1f);
        p.level().addFreshEntity(b);
    }

    /** Turns around what enemies throw. */
    static void back(ServerPlayer p, Vec3 at, double r) {
        for (Projectile x : p.serverLevel().getEntitiesOfClass(Projectile.class, AABB.ofSize(at, r * 2, r * 2, r * 2), x -> !(x.getOwner() instanceof net.minecraft.world.entity.player.Player) && !x.getTags().contains("wk_back") && x.getDeltaMovement().lengthSqr() > .01)) {
            Fx.launch(x, x.getDeltaMovement().scale(-1.2));
            x.setOwner(p);
            x.addTag("wk_back");
            Vis.ring(p.serverLevel(), x.position(), .8f, 0xEFE6CC, 6);
            Strike.sound(p, x.position(), SoundEvents.SHIELD_BLOCK, .7f, 1.4f);
        }
    }

    // ---- weapons

    @Override
    boolean swing(ServerPlayer p, ItemStack s, Type t, int step, boolean heavy) {
        if (!heavy || t == Type.DAGGERS) return false;
        String m = take(p, s);
        if (m != null) play(p, m, p.position().add(Strike.flat(p.getLookAngle()).scale(1.4)), p.getLookAngle(), CombatSystem.damage(s) * 1.5f, BONE, 0);
        return false;
    }

    @Override
    void shot(ServerPlayer p, ItemStack s, Type t, Shot shot, boolean full) {
        if (!full) return;
        String m = take(p, s);
        if (m == null) return;
        float dmg = CombatSystem.damage(s) * 1.5f;
        Vec3 dir = shot.getDeltaMovement();
        shot.onEnd = (b, at) -> {
            if (b.owner() != null) play(b.owner(), m, at, dir, dmg, BONE, 60);
        };
    }

    @Override
    boolean cast(ServerPlayer p, ItemStack s, Vec3 at, float full, float dmg) {
        int n = p.isShiftKeyDown() ? 3 : 1;
        Vec3 dir = at.subtract(p.position());
        Vec3 from = at.subtract(Strike.flat(dir).scale(Math.min(3, dir.horizontalDistance() * .6)));
        boolean any = false;
        for (int i = 0; i < n; i++) {
            String m = take(p, s);
            if (m == null) break;
            any = true;
            Strike.later(p, 1 + i * 14, now -> play(now, m, from, dir, dmg * .9f, BONE, 30));
        }
        return any;
    }

    private void wear(ServerPlayer p, ItemStack s, String memory, LivingEntity dead) {
        Fighter f = Fighter.of(p);
        String look = memory.substring(memory.indexOf('|') + 1);
        f.bag.put("shape", look);
        f.bag.put("shapeUntil", f.now + 100);
        Fx.near(p.serverLevel(), p.position(), 64, new CombatNet.Shape(p.getId(), look, 100));
        Strike.puff(p, p.position().add(0, 1, 0), ParticleTypes.POOF, 14, .3, .03);
    }

    @Override
    void tick(Fighter f, ServerPlayer p, ItemStack s, Type t) {
        String look = (String) f.bag.get("shape");
        if (look == null) return;
        if (f.now > f.bag("shapeUntil", () -> 0L)) {
            f.bag.remove("shape");
            return;
        }
        if (f.now % 4 != 0) return;
        for (Mob m : p.serverLevel().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(20), m -> m.getTarget() == p && Strike.look(m).equals(look))) m.setTarget(null);
    }

    @Override
    void landed(ServerPlayer p, ItemStack s, Type t, LivingEntity target, float damage, boolean heavy) {
        Fighter f = Fighter.of(p);
        if (t != Type.DAGGERS || f.bag.remove("shape") == null) return;
        Fx.near(p.serverLevel(), p.position(), 64, new CombatNet.Shape(p.getId(), "", 0));
        String m = take(p, s);
        if (m != null) play(p, m, p.position().add(Strike.flat(p.getLookAngle())), p.getLookAngle(), CombatSystem.damage(s) * 1.4f, BONE, 0);
    }

    @Override
    void slam(ServerPlayer p, ItemStack s, Vec3 at, float r, int charge, float dmg) {
        String m = take(p, s);
        if (m == null) return;
        String gesture = m.substring(0, m.indexOf('|'));
        Vec3 dir = Strike.flat(p.getLookAngle()), mid = at.add(dir.scale(1.2));
        float yaw = p.getYRot();
        Strike.say(p, mid.add(0, 2.4, 0), gesture.toUpperCase(Locale.ROOT) + " WALL", bright, 1);
        Strike.going(p, mid, 24, 5, (now, i) -> {
            if (i % 4 == 0) Vis.wall(now.serverLevel(), mid, yaw, 5.5f, 2.6f, bright, 22);
            Strike.puff(now, mid.add(0, 1, 0), ParticleTypes.WHITE_ASH, 6, 1.4, 0);
            List<LivingEntity> near = Strike.around(now, mid.add(0, 1, 0), 2.7);
            if (gesture.equals("shell")) back(now, mid.add(0, 1, 0), 3);
            if (gesture.equals("spit") && i % 4 == 0) {
                LivingEntity t = Strike.nearest(now, mid.add(dir.scale(5)), 9);
                if (t != null) {
                    Shot b = new Shot(now, Shot.ORB, bright, .3f);
                    b.setPos(mid.add(0, 1.4, 0));
                    b.real = false;
                    b.kind = DamageTypes.INDIRECT_MAGIC;
                    b.damage = dmg * .3f;
                    b.homing = t;
                    b.shoot(t.getEyePosition().subtract(b.position()), 1);
                    now.level().addFreshEntity(b);
                }
            }
            for (LivingEntity e : near) {
                if (gesture.equals("grab")) Strike.stun(e, 12);
                else Strike.push(e, dir.scale(gesture.equals("charge") ? .5 : .22));
                if (i % 4 == 0) Strike.hurt(now, e, dmg * (gesture.equals("bite") || gesture.equals("shell") ? .35f : .2f));
            }
        });
    }

    @Override
    void summon(ServerPlayer p, ItemStack s, Helper h) {
        List<String> list = memory(s);
        if (p.isShiftKeyDown() && !list.isEmpty()) {
            memory(s, List.of());
            list = List.of();
            Strike.say(p, Strike.top(p), "FORGOTTEN", bright, .8f);
        }
        if (list.isEmpty()) {
            super.summon(p, s, h);
            return;
        }
        String m = list.getFirst();
        int minutes = list.size() > 1 ? Integer.parseInt(list.get(1).substring(4)) : 0;
        h.look(m.substring(m.indexOf('|') + 1));
        h.tint(0xFFEFE6CC);
        grow(h, minutes);
        float base = h.power;
        h.power = base * (1 + Math.min(1, minutes / 120f));
        h.onTick = x -> {
            ItemStack held = p.getMainHandItem();
            if (x.tickCount % 1200 != 0 || held.getItem() != s.getItem()) return;
            List<String> now = memory(held);
            if (now.isEmpty() || !now.getFirst().equals(m)) return;
            int age = (now.size() > 1 ? Integer.parseInt(now.get(1).substring(4)) : 0) + 1;
            memory(held, List.of(m, "age:" + age));
            grow(x, age);
            x.power = base * (1 + Math.min(1, age / 120f));
        };
    }

    private static void grow(Helper h, int minutes) {
        h.size((float) Math.min(1.7, .55 + Math.sqrt(minutes) * .09));
    }

    @Override
    void order(ServerPlayer p, ItemStack s, Helper h, LivingEntity target) {
        List<String> list = memory(s);
        if (!list.isEmpty()) play(p, list.getFirst(), h.position(), target.position().subtract(h.position()), h.power * 2, BONE, 0);
    }

    @Override
    void totem(ServerPlayer p, ItemStack s, Helper h) {
        super.totem(p, s, h);
        String m = take(p, s);
        if (m != null) h.onHit = (x, t) -> {
            if (x.getRandom().nextInt(4) == 0) play(p, m, x.position(), t.position().subtract(x.position()), x.power * 2, BONE, 0);
        };
    }

    @Override
    void small(ServerPlayer p, Vec3 at, LivingEntity target, float dmg) {
        String look = target == null ? "type:minecraft:skeleton" : Strike.look(target);
        play(p, "bite|" + look, at.subtract(Strike.flat(p.getLookAngle())), p.getLookAngle(), dmg * .7f, BONE, 0);
    }
}
