package dev.worldkeepers.skills;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.combat.Blows;
import dev.worldkeepers.combat.CombatSystem;
import dev.worldkeepers.combat.Relic;
import dev.worldkeepers.combat.Shot;
import dev.worldkeepers.combat.Weapon;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.mob.WkNpc;
import dev.worldkeepers.skills.SkillNet.Bar;
import dev.worldkeepers.skills.SkillNet.Shape;
import dev.worldkeepers.skills.State.Zone;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.*;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;

import java.util.*;
import java.util.function.Consumer;

/** Everything techniques share: who may be hit, how hard, what holds whom, and the way of a blow through all of it. */
final class Fight {
    /** What a technique did to somebody. Times are ticks of {@link #now}. */
    private static final class Stat {
        long held, dazed, chilled, sparked, wet;
        Vec3 at;

        boolean over() {
            return Math.max(Math.max(held, dazed), Math.max(chilled, Math.max(sparked, wet))) <= now;
        }
    }

    record Hit(LivingEntity target, Projectile shot, float amount) {
        boolean melee() {
            return shot == null;
        }
    }

    static final int GOLD = 0xFFCC33, WHITE = 0xF5F0E6, RED = 0xE2573F, FIRE = 0xFF8A33, FROST = 0x8FD3FF, SPARK = 0xFFF27A;
    static final Map<UUID, State> STATES = new HashMap<>();
    private static final Map<LivingEntity, Stat> STATS = new HashMap<>();
    static long now;
    private static int depth;
    private static boolean passing;
    /** The skill at work right now. "": the last one used by key. */
    private static String by = "";

    private Fight() {}

    static State state(ServerPlayer p) {
        return STATES.computeIfAbsent(p.getUUID(), k -> new State());
    }

    static void clear() {
        STATES.clear();
        STATS.clear();
    }

    static boolean inTechnique() {
        return depth > 0;
    }

    // Weapons

    static String type(ItemStack stack) {
        String type = CombatSystem.type(stack);
        if (type != null || stack.isEmpty()) return type;
        return switch (stack.getItem()) {
            case SwordItem i -> "sword";
            case BowItem i -> "bow";
            case CrossbowItem i -> "crossbow";
            case ShieldItem i -> "shield";
            case MaceItem i -> "hammer";
            case TridentItem i -> "spear";
            default -> null;
        };
    }

    static boolean mine(ServerPlayer p, ItemStack stack) {
        Tree.Clazz c = Tree.of(Keeper.of(p).tag());
        if (stack.getItem() instanceof Weapon w && w.family instanceof Relic) return c != null && c.id().equals(w.type.owner(w));
        String type = type(stack);
        return c != null && type != null && (c.weapons().contains(type) || type.equals(c.heavy()) && Nodes.has(p, "mastery3"));
    }

    static boolean armed(ServerPlayer p) {
        if (p.getMainHandItem().getItem() instanceof Weapon w && w.family instanceof Relic) return mine(p, p.getMainHandItem());
        return mine(p, p.getMainHandItem()) || mine(p, p.getOffhandItem());
    }

    /** 70 percent for the weapon of another class, a tenth more for each mastery with the right one. */
    static float factor(ServerPlayer p) {
        ItemStack stack = type(p.getMainHandItem()) == null ? p.getOffhandItem() : p.getMainHandItem();
        return factor(p, stack);
    }

    private static float factor(ServerPlayer p, ItemStack stack) {
        if (Tree.of(Keeper.of(p).tag()) == null || type(stack) == null) return 1;
        if (!mine(p, stack)) return .7f;
        return 1 + (Nodes.has(p, "mastery1") ? .1f : 0) + (Nodes.has(p, "mastery2") ? .1f : 0) + (Nodes.has(p, "mastery3") ? .1f : 0);
    }

    /** One good hit with what the player holds. Techniques are written in shares of it. */
    static float power(ServerPlayer p) {
        double tier = Math.max(CombatSystem.damage(p.getMainHandItem()), CombatSystem.damage(p.getOffhandItem()));
        return (float) Math.max(p.getAttributeValue(Attributes.ATTACK_DAMAGE), tier) * factor(p);
    }

    // Who

    /** Somebody a technique may hit without asking twice: hostile, or already in a fight. Never cattle, pets, people, friends. */
    static boolean foe(ServerPlayer p, Entity e) {
        if (!Hooks.mayHurt(p, e) || e instanceof Helper) return false;
        return e instanceof Enemy || e instanceof WkMob w && w.json() != null && Content.str(w.json(), "mood", "hostile").equals("hostile") || e instanceof Mob m && m.getTarget() != null || ((LivingEntity) e).getLastHurtByMob() == p;
    }

    private static boolean picked(ServerPlayer p, Entity e) {
        State s = state(p);
        return s.picked == e && s.on("picked") && Hooks.mayHurt(p, e);
    }

    static void pick(ServerPlayer p, State s) {
        Vec3 eye = p.getEyePosition(), to = eye.add(p.getLookAngle().scale(48));
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(p.level(), p, eye, to, new AABB(eye, to).inflate(1), e -> Hooks.mayHurt(p, e), .3f);
        s.picked = hit != null && p.hasLineOfSight(hit.getEntity()) ? (LivingEntity) hit.getEntity() : null;
        s.set("picked", 100);
    }

    static List<LivingEntity> foes(ServerPlayer p, Vec3 at, double r) {
        List<LivingEntity> out = p.level().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(at, r * 2 + 2, r * 2 + 2, r * 2 + 2), e -> (foe(p, e) || picked(p, e)) && e.getBoundingBox().distanceToSqr(at) <= r * r);
        out.sort(Comparator.comparingDouble(e -> e.distanceToSqr(at)));
        return out;
    }

    /** Players, their pets, people, helpers. Not the player. */
    static boolean friend(ServerPlayer p, Entity e) {
        return e != p && e.isAlive() && !e.isSpectator() && (e instanceof Player || e instanceof WkNpc || e instanceof AbstractVillager || e instanceof OwnableEntity o && o.getOwnerUUID() != null);
    }

    static List<LivingEntity> friends(ServerPlayer p, Vec3 at, double r) {
        List<LivingEntity> out = p.level().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(at, r * 2, r * 2, r * 2), e -> friend(p, e) && e.distanceToSqr(at) <= r * r);
        out.sort(Comparator.comparingDouble(e -> e.distanceToSqr(at)));
        return out;
    }

    /** Bosses and their like: never moved, held only briefly, never killed at once. */
    static boolean tough(LivingEntity e) {
        return e instanceof WkMob w && (w.kind().equals("boss") || w.kind().equals("miniboss")) || e.getMaxHealth() >= 150 || e instanceof EnderDragon || e.getBbWidth() > 3;
    }

    /** The foe in the crosshair, with some help for the hand. */
    static LivingEntity aim(ServerPlayer p, double range) {
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(p.level(), p, eye, eye.add(look.scale(range)), p.getBoundingBox().expandTowards(look.scale(range)).inflate(1), e -> foe(p, e) || picked(p, e), .3f);
        if (hit != null && p.hasLineOfSight(hit.getEntity())) return (LivingEntity) hit.getEntity();
        LivingEntity best = null;
        double bestDot = .94;
        for (LivingEntity e : foes(p, eye, range)) {
            double dot = e.getBoundingBox().getCenter().subtract(eye).normalize().dot(look);
            if (dot > bestDot && p.hasLineOfSight(e)) {
                bestDot = dot;
                best = e;
            }
        }
        return best;
    }

    /** The place on the ground the player looks at. */
    static Vec3 spot(ServerPlayer p, double range) {
        Vec3 eye = p.getEyePosition();
        LivingEntity e = aim(p, range);
        Vec3 at = e != null ? e.position().add(0, .2, 0) : p.level().clip(new ClipContext(eye, eye.add(p.getLookAngle().scale(range)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getLocation().subtract(p.getLookAngle().scale(.2));
        return ground(p.level(), at, p);
    }

    static Vec3 ground(Level level, Vec3 at, Entity who) {
        HitResult down = level.clip(new ClipContext(at.add(0, .3, 0), at.subtract(0, 12, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, who));
        return down.getType() == HitResult.Type.MISS ? at : down.getLocation();
    }

    static Vec3 flat(Vec3 v) {
        Vec3 f = new Vec3(v.x, 0, v.z);
        return f.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : f.normalize();
    }

    static Vec3 mid(Entity e) {
        return e.getBoundingBox().getCenter();
    }

    // Harm

    static void as(String skill, Runnable run) {
        String before = by;
        by = skill;
        try {
            run.run();
        } finally {
            by = before;
        }
    }

    static String by(ServerPlayer p) {
        return by.isEmpty() ? state(p).skill : by;
    }

    static boolean hit(ServerPlayer p, LivingEntity t, double share) {
        return harm(p, t, power(p) * share, false);
    }

    /** Technique damage. It never sets off other techniques, and leaves the target open for the next blow. */
    static boolean harm(ServerPlayer p, LivingEntity t, double amount, boolean pierce) {
        if (!Hooks.mayHurt(p, t)) return false;
        t.invulnerableTime = 0;
        Trials.touch(p, t, by(p));
        depth++;
        try {
            return t.hurt(pierce ? p.damageSources().indirectMagic(p, p) : p.damageSources().playerAttack(p), (float) (amount * Mage.overlap(p, t)));
        } finally {
            depth--;
            t.invulnerableTime = 0;
        }
    }

    static List<LivingEntity> burst(ServerPlayer p, Vec3 at, double r, double share) {
        List<LivingEntity> all = foes(p, at, r);
        for (LivingEntity e : all) hit(p, e, share);
        return all;
    }

    private static Stat stat(LivingEntity e) {
        return STATS.computeIfAbsent(e, k -> new Stat());
    }

    /** Nailed to the spot. */
    static void hold(LivingEntity e, int ticks) {
        if (e instanceof Player) return;
        Stat s = stat(e);
        s.held = Math.max(s.held, now + (tough(e) ? ticks / 3 : ticks));
        s.at = e.position();
    }

    static boolean held(LivingEntity e) {
        return STATS.containsKey(e) && STATS.get(e).held > now;
    }

    /** Breaks off what it was doing. Its blows do nothing for that long. */
    static void daze(LivingEntity e, int ticks) {
        if (!(e instanceof Mob m)) return;
        Stat s = stat(e);
        if (tough(e)) ticks /= 2;
        if (s.dazed <= now && e.level() instanceof ServerLevel level) {
            sound(level, e.position(), SoundEvents.ARMOR_STAND_HIT, .8f, .7f);
            Fx.ring(level, ParticleTypes.CRIT, e.position().add(0, e.getBbHeight() + .3, 0), .5, 8);
        }
        s.dazed = Math.max(s.dazed, now + ticks);
        m.getNavigation().stop();
        if (m instanceof WkMob w) w.stagger(ticks);
    }

    static boolean dazed(LivingEntity e) {
        return STATS.containsKey(e) && STATS.get(e).dazed > now;
    }

    static void slow(LivingEntity e, int ticks, int amp) {
        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, tough(e) ? 0 : amp, false, false));
    }

    static boolean chilled(LivingEntity e) {
        return STATS.containsKey(e) && STATS.get(e).chilled > now;
    }

    static boolean sparked(LivingEntity e) {
        return STATS.containsKey(e) && STATS.get(e).sparked > now;
    }

    /** Water, rain, or a mage's own steam and ice. */
    static boolean wet(LivingEntity e) {
        return e.isInWaterRainOrBubble() || STATS.containsKey(e) && STATS.get(e).wet > now;
    }

    static void soak(LivingEntity e, int ticks) {
        stat(e).wet = now + ticks;
    }

    /** fire, frost or spark arrives. share is what the element itself does. */
    static void element(ServerPlayer p, LivingEntity t, String element, double share) {
        ServerLevel level = p.serverLevel();
        Vec3 at = mid(t);
        switch (element) {
            case "fire" -> {
                level.sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 12, .3, .4, .3, .04);
                if (chilled(t)) {
                    stat(t).chilled = 0;
                    if (Nodes.has(p, "steam")) as("steam", () -> Mage.steam(p, t));
                }
                t.igniteForTicks(90);
            }
            case "frost" -> {
                level.sendParticles(ParticleTypes.SNOWFLAKE, at.x, at.y, at.z, 16, .3, .5, .3, .03);
                if (t.isOnFire()) {
                    t.clearFire();
                    if (Nodes.has(p, "steam")) as("steam", () -> Mage.steam(p, t));
                }
                stat(t).chilled = now + 90;
                slow(t, 90, 2);
            }
            case "spark" -> {
                stat(t).sparked = now + 60;
                boolean conducts = Nodes.has(p, "conduct") && wet(t);
                int links = (int) (conducts ? Nodes.tune(p, "conduct.max", 6) : Nodes.tune(p, "spark_frost_flame.chain", 2));
                Vec3 from = at;
                for (LivingEntity e : foes(p, at, conducts ? 9 : 5)) {
                    if (e == t || conducts && !wet(e)) continue;
                    if (links-- <= 0) break;
                    Fx.line(level, ParticleTypes.ELECTRIC_SPARK, from, mid(e), .3);
                    stat(e).sparked = now + 60;
                    if (conducts) as("conduct", () -> hit(p, e, share * 1.6));
                    else hit(p, e, share * .7);
                    from = mid(e);
                }
                sound(level, at, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1.8f);
                if (conducts) {
                    // The whole puddle jumps.
                    Fx.ring(level, ParticleTypes.ELECTRIC_SPARK, t.position().add(0, .2, 0), 6, 70);
                    Fx.ring(level, ParticleTypes.SPLASH, t.position().add(0, .2, 0), 4, 50);
                    Fx.shake(level, at, 14, 1.2f, 6);
                    sound(level, at, SoundEvents.TRIDENT_THUNDER.value(), .5f, 1.9f);
                    daze(t, 16);
                    word(p, t, "BZZZT!", color("spark"), 1.3f);
                }
            }
            default -> {
                return;
            }
        }
        if (share > 0) hit(p, t, share);
    }

    static ParticleOptions particle(String element) {
        return switch (element) {
            case "fire" -> ParticleTypes.FLAME;
            case "frost" -> ParticleTypes.SNOWFLAKE;
            case "spark" -> ParticleTypes.ELECTRIC_SPARK;
            default -> ParticleTypes.CRIT;
        };
    }

    static int color(String element) {
        return switch (element) {
            case "fire" -> FIRE;
            case "frost" -> FROST;
            case "spark" -> SPARK;
            default -> WHITE;
        };
    }

    // Movement

    static void shove(LivingEntity e, Vec3 velocity) {
        if (e instanceof Player ? false : tough(e) || held(e)) return;
        Fx.launch(e, velocity.scale(1 - Mth.clamp(e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), 0, .8)));
    }

    static void away(LivingEntity e, Vec3 from, double speed) {
        shove(e, flat(e.position().subtract(from)).scale(speed).add(0, .15 + speed * .2, 0));
    }

    /** A place near this one where somebody fits and does not fall far, or null. */
    static Vec3 safe(ServerLevel level, LivingEntity who, Vec3 at) {
        for (double dy : new double[]{0, .5, 1, -1, 2, -2, 3, -3}) {
            Vec3 v = at.add(0, dy, 0);
            if (!level.getWorldBorder().isWithinBounds(BlockPos.containing(v)) || !level.noCollision(who, who.getDimensions(who.getPose()).makeBoundingBox(v).deflate(.01))) continue;
            HitResult floor = level.clip(new ClipContext(v.add(0, .1, 0), v.subtract(0, 6, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, who));
            if (floor.getType() != HitResult.Type.MISS && !level.getFluidState(BlockPos.containing(floor.getLocation().add(0, .05, 0))).is(net.minecraft.tags.FluidTags.LAVA)) return v;
        }
        return null;
    }

    /** False when there is no room. */
    static boolean move(ServerPlayer p, Vec3 to) {
        ServerLevel level = p.serverLevel();
        Vec3 at = safe(level, p, to), from = p.position();
        if (at == null || at.distanceTo(from) > 80) return false;
        level.sendParticles(ParticleTypes.POOF, from.x, from.y + 1, from.z, 12, .2, .5, .2, .02);
        p.stopRiding();
        p.teleportTo(at.x, at.y, at.z);
        p.resetFallDistance();
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, at.x, at.y + 1, at.z, 20, .2, .6, .2, .05);
        sound(level, at, SoundEvents.CHORUS_FRUIT_TELEPORT, .6f, 1.5f);
        return true;
    }

    static boolean put(ServerPlayer p, LivingEntity e, Vec3 to) {
        if (e instanceof ServerPlayer friend) return move(friend, to);
        Vec3 at = tough(e) ? null : safe(p.serverLevel(), e, to);
        if (at == null) return false;
        e.teleportTo(at.x, at.y, at.z);
        e.resetFallDistance();
        if (e instanceof Mob m) m.getNavigation().stop();
        if (held(e)) stat(e).at = at;
        return true;
    }

    /** Behind somebody, looking at them. */
    static boolean behind(ServerPlayer p, LivingEntity e) {
        Vec3 back = flat(e.getLookAngle()).scale(-(e.getBbWidth() / 2 + 1)), old = p.position();
        if (!move(p, e.position().add(back)) && !move(p, e.position().add(back.scale(-1)))) return false;
        Vec3 d = mid(e).subtract(p.getEyePosition());
        p.connection.teleport(p.getX(), p.getY(), p.getZ(), (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90, (float) -(Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG));
        stepped(p, old);
        return true;
    }

    /** After every step, swap and jump through the air of a technique. */
    static void stepped(ServerPlayer p, Vec3 from) {
        State s = state(p);
        if (Nodes.has(p, "afterwards")) s.set("copy", (int) Nodes.tune(p, "afterwards.window", 25));
        if (Nodes.has(p, "out_of_the_corner")) hide(p, 20);
        Nodes.fire(p, "step", null);
    }

    // Hiding

    static boolean hidden(LivingEntity e) {
        return e instanceof ServerPlayer p && STATES.containsKey(p.getUUID()) && (STATES.get(p.getUUID()).on("hidden") || STATES.get(p.getUUID()).on("nap"));
    }

    static void hide(ServerPlayer p, int ticks) {
        State s = state(p);
        boolean fresh = !s.on("hidden");
        if (s.left("hidden") >= ticks) return;
        s.set("hidden", ticks);
        p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, ticks, 0, false, false));
        forget(p);
        Fx.send(p, new Bar("run", "fade", ticks));
        if (!fresh) return;
        p.serverLevel().sendParticles(ParticleTypes.SQUID_INK, p.getX(), p.getY() + 1, p.getZ(), 10, .3, .6, .3, .01);
        sound(p.level(), p.position(), SoundEvents.CANDLE_EXTINGUISH, 1, .7f);
        Nodes.fire(p, "hidden", null);
    }

    static void forget(ServerPlayer p) {
        for (Mob m : p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(32), m -> m.getTarget() == p && !tough(m))) m.setTarget(null);
    }

    static void show(ServerPlayer p) {
        State s = state(p);
        if (!s.on("hidden")) return;
        s.end("hidden");
        p.removeEffect(MobEffects.INVISIBILITY);
        Fx.send(p, new Bar("run", "fade", 0));
    }

    // Telling

    static void sound(Level level, Vec3 at, SoundEvent sound, float volume, float pitch) {
        Fx.sound(level, at, sound, volume, pitch);
    }

    static void word(ServerPlayer p, Entity at, String text, int color, float scale) {
        Fx.popup(p.serverLevel(), at.position().add(0, at.getBbHeight() + .4, 0), text, color, scale);
    }

    static void say(ServerPlayer p, String text) {
        p.displayClientMessage(Component.literal(text), true);
    }

    /** Somebody very big is in this fight. A boss that still sleeps is not. */
    private static boolean giants(ServerPlayer p) {
        return Blows.giants(p);
    }

    /** Against giants all that comes back by itself is a heart at first, then three health a minute. With more, no long fight could be lost. */
    private static float purse(State s) {
        s.mend = Math.min(2, s.mend + (now - s.mended) / 400f);
        s.mended = now;
        return s.mend;
    }

    /** Healing from nodes, blows and totems. A heal on somebody else is never cut. Returns what arrived. */
    static float mend(ServerPlayer p, LivingEntity to, double amount) {
        if (to.getHealth() >= to.getMaxHealth()) return 0;
        if (to == p && giants(p)) {
            State s = state(p);
            amount = Math.clamp(amount, 0, Math.max(0, purse(s)));
            s.mend -= (float) amount;
        }
        float had = to.getHealth();
        to.heal((float) amount);
        return to.getHealth() - had;
    }

    /** Extra hearts come whole, so against giants they are paid for afterwards. */
    static boolean hearts(ServerPlayer p, double amount) {
        State s = state(p);
        if (!giants(p)) return true;
        if (purse(s) < 2) return false;
        s.mend -= (float) amount;
        return true;
    }

    static void give(LivingEntity e, Holder<MobEffect> effect, double seconds, double amp) {
        e.addEffect(new MobEffectInstance(effect, (int) (seconds * 20), (int) amp, false, false, true));
    }

    static void attribute(LivingEntity e, Holder<Attribute> attribute, String id, double amount, AttributeModifier.Operation op) {
        var instance = e.getAttribute(attribute);
        if (instance == null) return;
        var key = Worldkeepers.id(id);
        if (amount == 0) instance.removeModifier(key);
        else if (instance.getModifier(key) == null || instance.getModifier(key).amount() != amount) instance.addOrUpdateTransientModifier(new AttributeModifier(key, amount, op));
    }

    static void slowMotion(ServerPlayer p, int ms) {
        Fx.send(p, new Bar("slow", "", ms));
    }

    static void dust(ServerLevel level, Vec3 at, double r, int n) {
        BlockState under = level.getBlockState(BlockPos.containing(at.x, at.y - .3, at.z));
        if (under.isAir()) return;
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, under), at.x, at.y + .2, at.z, n, r / 2, .2, r / 2, .2);
    }

    static Zone lay(State s, Zone z) {
        s.zones.add(z);
        draw(z);
        return z;
    }

    static void draw(Zone z) {
        if (!z.shape.isEmpty()) Fx.near(z.level, z.at, 80, new Shape(z.id, z.shape, 0, z.at, z.to, (float) z.r, z.color, Math.max(0, z.left()), ""));
    }

    static void drop(State s, Zone z) {
        s.zones.remove(z);
        if (!z.shape.isEmpty()) Fx.near(z.level, z.at, 120, new Shape(z.id, z.shape, 0, z.at, z.to, 0, 0, 0, ""));
    }

    // Cooldowns

    static void cool(ServerPlayer p, String id, int ticks) {
        State s = state(p);
        s.set("cd:" + id, ticks);
        Fx.send(p, new Bar("cool", id, ticks));
    }

    static void coolAll(ServerPlayer p, int less) {
        State s = state(p);
        for (String k : List.copyOf(s.until.keySet())) if (k.startsWith("cd:") && s.on(k)) cool(p, k.substring(3), Math.max(0, s.left(k) - less));
    }

    static void running(ServerPlayer p, String id, int ticks) {
        state(p).set(id, ticks);
        Fx.send(p, new Bar("run", id, ticks));
    }

    // The way of a blow

    /** Called by the mixin for every blow that will land, before armour. */
    static float modify(LivingEntity victim, DamageSource src, float amount) {
        if (victim.level().isClientSide || amount <= 0 || src.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return amount;
        if (src.getEntity() instanceof ServerPlayer p && p != victim) return outgoing(p, victim, src, amount);
        return passing ? amount : incoming(victim, src, amount);
    }

    private static float outgoing(ServerPlayer p, LivingEntity t, DamageSource src, float amount) {
        if (depth > 0) return amount;
        ItemStack fired = src.getDirectEntity() instanceof Shot shot ? shot.weapon : ItemStack.EMPTY;
        boolean special = fired.getItem() instanceof Weapon w && w.family instanceof Relic;
        float m = special ? factor(p, fired) : factor(p);
        if (!foe(p, t) && !Hooks.mayHurt(p, t)) return amount * m;
        State s = state(p);
        s.set("fight", 200);
        Kit kit = Kit.of(p);
        boolean melee = src.getDirectEntity() == p;
        // A tap while the arm still swings is no hit.
        if (kit == null || (special ? !mine(p, fired) : !armed(p)) || src.getDirectEntity() instanceof Knife || melee && amount < .4 * p.getAttributeValue(Attributes.ATTACK_DAMAGE)) {
            Trials.plain(s, t);
            return amount * m;
        }
        Hit h = new Hit(t, src.getDirectEntity() instanceof Projectile shot ? shot : null, amount);
        if (!s.on("that_one")) s.target = t;
        Trials.blow(p, s, h);
        m *= kit.strikes(p, s, h) * (float) Mage.overlap(p, t);
        if (Nodes.has(p, "basic") && s.every("basic", 4)) {
            Sched.in(1, () -> away(t, p.position(), .7));
            sound(p.level(), t.position(), SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1, .7f);
            p.serverLevel().sendParticles(ParticleTypes.CRIT, t.getX(), mid(t).y, t.getZ(), 12, .3, .3, .3, .3);
        }
        if (Nodes.has(p, "mastery2")) slow(t, 12, 1);
        Nodes.fire(p, "hit", t);
        if (t.getHealth() >= t.getMaxHealth()) Nodes.fire(p, "first", t);
        if (held(t)) Nodes.fire(p, "trapped", t);
        if (dazed(t)) Nodes.fire(p, "dazed", t);
        return amount * m;
    }

    private static float incoming(LivingEntity victim, DamageSource src, float amount) {
        for (ServerPlayer g : ((ServerLevel) victim.level()).players()) {
            State s = STATES.get(g.getUUID());
            if (s == null || !g.isAlive()) continue;
            if (s.on("halves") && (victim == g || victim == s.partner())) {
                LivingEntity other = victim == g ? s.partner() : g;
                if (other == null) amount *= .5f;
                else amount = pass(other, src, amount * .5f, amount * .5f);
            }
            if (s.on("nobody_falls")) {
                float share = (float) Nodes.tune(g, "nobody_falls.share", .5);
                if (victim == g) amount *= share;
                else if (friend(g, victim) && victim.distanceTo(g) < 18) amount = pass(g, src, amount * share, 0);
            }
            for (Zone z : s.zones) {
                if (!z.kind.equals("dome") || z.power <= 0 || !z.covers(victim) || victim != g && !friend(g, victim)) continue;
                float taken = Math.min(z.power, amount);
                z.power -= taken;
                amount -= taken;
                sound(victim.level(), victim.position(), SoundEvents.AMETHYST_BLOCK_HIT, 1, .8f + (float) Math.random() * .4f);
                if (z.power <= 0) z.end = now;
            }
        }
        if (victim instanceof ServerPlayer p && Kit.of(p) != null) amount *= Kit.of(p).soften(p, state(p), src);
        return amount;
    }

    private static float pass(LivingEntity to, DamageSource src, float amount, float rest) {
        passing = true;
        try {
            to.invulnerableTime = 0;
            to.hurt(src, amount);
            ((ServerLevel) to.level()).sendParticles(ParticleTypes.DAMAGE_INDICATOR, to.getX(), mid(to).y, to.getZ(), 4, .2, .3, .2, .1);
        } finally {
            passing = false;
        }
        return rest;
    }

    static boolean allow(LivingEntity victim, DamageSource src, float amount) {
        if (src.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return true;
        LivingEntity attacker = src.getEntity() instanceof LivingEntity l ? l : null;
        if (attacker != null && src.getDirectEntity() == attacker && dazed(attacker)) return false;
        if (!(victim instanceof ServerPlayer p) || passing) return true;
        State s = state(p);
        if (s.on("untouchable")) return false;
        if (s.on("nap")) {
            Abilities.wake(p);
            return false;
        }
        Kit kit = Kit.of(p);
        return kit == null || !kit.avoid(p, s, src, attacker, amount);
    }

    static void after(LivingEntity victim, DamageSource src, float base, float taken, boolean blocked) {
        if (!(victim instanceof ServerPlayer p)) return;
        State s = state(p);
        LivingEntity attacker = src.getEntity() instanceof LivingEntity l && l != p ? l : null;
        if (attacker != null) s.set("fight", 200);
        Kit kit = Kit.of(p);
        if (blocked) {
            if (kit != null) kit.blocked(p, s, attacker, base);
            return;
        }
        if (taken <= 0 || kit == null) return;
        kit.hurt(p, s, src, taken);
        if (attacker == null) return;
        Trials.hurt(p, s, attacker);
        Nodes.fire(p, "hurt", attacker);
        if (p.getHealth() < p.getMaxHealth() * .3 && !s.on("low")) {
            s.set("low", 600);
            Nodes.fire(p, "low", attacker);
        }
    }

    static void killed(ServerPlayer p, LivingEntity t) {
        if (t instanceof Player || Kit.of(p) == null) return;
        Kit.of(p).kill(p, state(p), t);
        Nodes.fire(p, "kill", t);
    }

    // Every tick

    static void tick(ServerPlayer p) {
        State s = state(p);
        Vec3 at = p.position();
        double moved = at.subtract(s.last).horizontalDistance();
        s.still = moved < .02 && Math.abs(at.y - s.last.y) < .05 ? s.still + 1 : 0;
        if (moved > .06 && moved < 3) {
            s.walked++;
            s.set("walk", 6);
        } else if (!s.on("walk")) s.walked = 0;
        s.air = p.onGround() || p.isInWater() || p.onClimbable() || p.getAbilities().flying ? 0 : s.air + 1;
        s.last = at;
        if (s.still >= 40 && s.still % 20 == 0) Nodes.fire(p, "still", null);
        Kit kit = Kit.of(p);
        if (kit != null) {
            kit.tick(p, s);
            Trials.tick(p, s);
        }
        for (Zone z : List.copyOf(s.zones)) {
            if (z.end <= now) z.over.accept(z);
            if (z.end <= now || z.level != p.level()) drop(s, z);
            else {
                z.tick.accept(z);
                if (z.age() % 40 == 39) draw(z);
            }
        }
        s.helpers.removeIf(Entity::isRemoved);
        s.knives.removeIf(Entity::isRemoved);
        if (s.on("hidden") && p.tickCount % 10 == 0) forget(p);
    }

    static void tickHeld() {
        now++;
        STATS.entrySet().removeIf(e -> e.getKey().isRemoved() || !e.getKey().isAlive() || e.getValue().over());
        STATS.forEach((e, s) -> {
            if (s.held > now) {
                Vec3 v = e.getDeltaMovement();
                e.setDeltaMovement(0, Math.min(0, v.y), 0);
                if (e instanceof Mob m) m.getNavigation().stop();
                if (e.position().subtract(s.at).horizontalDistanceSqr() > .01) e.teleportTo(s.at.x, e.getY(), s.at.z);
            } else if (s.dazed > now) {
                // Somebody just thrown still counts as standing for a tick.
                if (e.onGround() && e.getDeltaMovement().y <= 0) e.setDeltaMovement(e.getDeltaMovement().multiply(.4, 1, .4));
                if (e instanceof Mob m) m.getNavigation().stop();
                if (now % 6 == 0) ((ServerLevel) e.level()).sendParticles(ParticleTypes.CRIT, e.getX(), e.getY() + e.getBbHeight() + .3, e.getZ(), 2, .3, .05, .3, 0);
            } else if (s.chilled > now && now % 8 == 0) {
                ((ServerLevel) e.level()).sendParticles(ParticleTypes.SNOWFLAKE, e.getX(), mid(e).y, e.getZ(), 2, .3, .4, .3, 0);
            }
        });
    }

    /** Runs over the next ticks as long as the player is there and well. */
    static void each(ServerPlayer p, int times, int every, java.util.function.IntConsumer run) {
        var level = p.level();
        Sched.repeat(times, every, i -> {
            if (p.isAlive() && !p.hasDisconnected() && p.level() == level) run.accept(i);
        });
    }

    static void later(ServerPlayer p, int ticks, Runnable run) {
        Sched.in(ticks, () -> {
            if (p.isAlive() && !p.hasDisconnected()) run.run();
        });
    }

    static void forEach(Collection<LivingEntity> all, Consumer<LivingEntity> run) {
        List.copyOf(all).forEach(run);
    }

    /** Leaves nothing behind. */
    static void leave(ServerPlayer p) {
        State s = STATES.remove(p.getUUID());
        if (s == null) return;
        Abilities.leave(p, s);
        Trials.clear(p);
        // The slots on the screen forget with it.
        s.until.keySet().stream().filter(k -> k.startsWith("cd:")).forEach(k -> Fx.send(p, new Bar("cool", k.substring(3), 0)));
        List.copyOf(s.zones).forEach(z -> drop(s, z));
        s.helpers.forEach(Entity::discard);
        s.knives.forEach(Entity::discard);
        if (s.on("hidden")) p.removeEffect(MobEffects.INVISIBILITY);
        Kit.clean(p);
    }
}
