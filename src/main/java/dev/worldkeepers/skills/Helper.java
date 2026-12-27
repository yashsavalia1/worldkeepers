package dev.worldkeepers.skills;

import dev.worldkeepers.core.Fx;
import dev.worldkeepers.core.Keeper;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** Everything a Summoner calls, and the body that Nap leaves behind. kind: creature small bird echo sleeper, totems shoot heal draw. Never saved. */
public final class Helper extends PathfinderMob implements OwnableEntity {
    private static final EntityDataAccessor<String> KIND = SynchedEntityData.defineId(Helper.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Boolean> WALKS = SynchedEntityData.defineId(Helper.class, EntityDataSerializers.BOOLEAN);

    private UUID owner;
    /** Age in ticks at which it ends, 0 = never. */
    int life;
    LivingEntity bitten;
    private int rest, walkUntil, bigUntil, swung = -99;
    private double size = 1;

    public Helper(EntityType<? extends Helper> type, Level level) {
        super(type, level);
    }

    static Helper spawn(ServerPlayer p, State s, String kind, Vec3 at, int life) {
        Helper h = new Helper(SkillSystem.HELPER, p.level());
        h.owner = p.getUUID();
        h.entityData.set(KIND, kind);
        h.life = life;
        int level = Keeper.of(p).level();
        h.size = switch (kind) {
            case "creature" -> .9 + level * .015;
            case "small" -> .55;
            case "bird" -> .6;
            case "shoot", "heal", "draw" -> 1.3;
            default -> 1;
        };
        h.getAttribute(Attributes.SCALE).setBaseValue(h.size);
        h.getAttribute(Attributes.MAX_HEALTH).setBaseValue((kind.equals("creature") ? 24 : 12) + level * 4);
        if (h.totem()) h.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
        h.setHealth(h.getMaxHealth());
        h.moveTo(at.x, at.y, at.z, p.getYRot(), 0);
        h.setYHeadRot(p.getYRot());
        if (kind.equals("bird") || kind.equals("echo") || kind.equals("sleeper")) h.setNoGravity(!kind.equals("sleeper"));
        s.helpers.add(h);
        if (!kind.equals("echo") && !kind.equals("sleeper")) s.add("called", 1);
        p.level().addFreshEntity(h);
        return h;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(KIND, "creature");
        builder.define(WALKS, false);
    }

    public String kind() {
        return entityData.get(KIND);
    }

    /** Ticks since it last struck. */
    public int swung() {
        return tickCount - swung;
    }

    @Override
    public void swing(InteractionHand hand, boolean self) {
        swung = tickCount;
        super.swing(hand, self);
    }

    public void kind(String kind) {
        entityData.set(KIND, kind);
    }

    public boolean walks() {
        return entityData.get(WALKS);
    }

    public boolean totem() {
        return Summoner.TOTEMS.contains(kind());
    }

    @Override
    public UUID getOwnerUUID() {
        return owner;
    }

    private ServerPlayer owner() {
        return owner != null && level().getPlayerByUUID(owner) instanceof ServerPlayer p && p.isAlive() ? p : null;
    }

    void near(Vec3 at) {
        Vec3 v = Fight.safe((ServerLevel) level(), this, at.add(random.nextDouble() * 2 - 1, 0, random.nextDouble() * 2 - 1));
        if (v == null) v = Fight.safe((ServerLevel) level(), this, at);
        if (v == null) return;
        teleportTo(v.x, v.y, v.z);
        getNavigation().stop();
        ((ServerLevel) level()).sendParticles(ParticleTypes.POOF, v.x, v.y + .5, v.z, 8, .3, .3, .3, .02);
    }

    void grow(double scale, int ticks) {
        getAttribute(Attributes.SCALE).setBaseValue(size * scale);
        setHealth(getMaxHealth());
        bigUntil = tickCount + ticks;
    }

    void walk(int ticks) {
        entityData.set(WALKS, true);
        walkUntil = tickCount + ticks;
        life = Math.max(life, walkUntil + 20);
    }

    @Override
    protected void customServerAiStep() {
        ServerPlayer p = owner();
        if (p == null) {
            discard();
            return;
        }
        if (life > 0 && tickCount > life) {
            end();
            return;
        }
        State s = Fight.state(p);
        if (bigUntil > 0 && tickCount > bigUntil) {
            bigUntil = 0;
            home(p, s);
            return;
        }
        if (walks() && tickCount > walkUntil) entityData.set(WALKS, false);
        rest--;
        if (kind().equals("sleeper") || kind().equals("echo")) return;
        LivingEntity t = target(p, s);
        if (totem()) {
            if (tickCount % 5 == 0) work(p, s, t);
            if (!walks()) return;
        }
        if (kind().equals("bird")) {
            Vec3 to = (t != null ? Fight.mid(t).add(0, .6, 0) : p.getEyePosition().add(0, .6, 0)).subtract(position());
            setDeltaMovement(to.length() > 1 ? to.normalize().scale(Math.min(.45, to.length() * .2)) : getDeltaMovement().scale(.6));
            if (t != null) getLookControl().setLookAt(t);
        } else if (t != null) {
            getLookControl().setLookAt(t);
            if (tickCount % 5 == 0) getNavigation().moveTo(t, 1.35);
            if (s.on("that_one") && kind().equals("creature") && Nodes.has(p, "good_ears") && distanceTo(t) > 7) near(t.position());
        } else if (distanceTo(p) > 20) near(p.position());
        else if (distanceTo(p) > 4) {
            if (tickCount % 8 == 0) getNavigation().moveTo(p, 1.2);
        } else getNavigation().stop();
        if (t != null && rest <= 0 && getBoundingBox().inflate(1.1 + getBbWidth() * .4).intersects(t.getBoundingBox())) {
            bite(t, 1);
            rest = bigUntil > 0 ? 14 : 22;
        }
    }

    private LivingEntity target(ServerPlayer p, State s) {
        LivingEntity t = s.target();
        if (t != null && t.level() == level() && s.on("that_one")) return t;
        if (t != null && s.on("fight") && t.distanceTo(p) < 18 && Fight.foe(p, t)) return t;
        return Fight.foes(p, position(), 10).stream().filter(e -> Fight.foe(p, e)).filter(e -> e instanceof Mob m && (m.getTarget() == p || m.getTarget() == this) || totem() && hasLineOfSight(e)).findFirst().orElse(null);
    }

    void bite(LivingEntity t, double times) {
        ServerPlayer p = owner();
        if (p == null) return;
        State s = Fight.state(p);
        swing(InteractionHand.MAIN_HAND);
        double share = switch (kind()) {
            case "creature" -> Nodes.tune(p, "call.power", .32);
            case "small" -> .17;
            case "bird" -> .5;
            default -> .4;
        };
        strike(p, s, t, share * times * (bigUntil > 0 ? 3 : 1));
        Fight.sound(level(), position(), bigUntil > 0 ? SoundEvents.RAVAGER_ATTACK : SoundEvents.FOX_BITE, 1, .9f + random.nextFloat() * .3f);
        if (bigUntil > 0) {
            Fx.shake((ServerLevel) level(), t.position(), 12, 1.6f, 6);
            Fight.dust((ServerLevel) level(), t.position(), 3, 30);
            for (LivingEntity e : Fight.foes(p, t.position(), 3.5)) if (e != t) Fight.hit(p, e, .8);
        }
        if (!kind().equals("creature")) return;
        bitten = t;
        s.set("trick", (int) Nodes.tune(p, "good_dog.window", 25));
        Nodes.fire(p, "bite", t);
    }

    /** The skill behind a hit of this helper. */
    private String skill(State s, LivingEntity t) {
        if (s.skilled == Fight.now && s.skill.equals("good_dog")) return "good_dog";
        if (kind().equals("bird") || s.on("that_one") && t == s.target()) return "that_one";
        if (bigUntil > 0) return "old_friend";
        return totem() ? walks() ? "the_works" : "totem" : kind().equals("small") ? "pack" : "call";
    }

    private void strike(ServerPlayer p, State s, LivingEntity t, double share) {
        if (s.on("that_one") && t == s.target()) share *= 1 + Nodes.tune(p, "that_one.power", .6);
        double much = share;
        Fight.as(skill(s, t), () -> Fight.hit(p, t, much));
        Summoner.struck(p, s, this, t);
    }

    /** What a totem does, and with Relay a part of what the others in sight do. */
    private void work(ServerPlayer p, State s, LivingEntity t) {
        double share = Nodes.has(p, "relay") ? Nodes.tune(p, "relay.share", .5) : 0;
        double range = Nodes.tune(p, "totem.range", 10);
        Set<String> kinds = new HashSet<>(Set.of(kind()));
        if (share > 0) for (Helper o : Summoner.totems(s)) {
            if (o == this || o.distanceTo(this) >= 24 || !hasLineOfSight(o)) continue;
            kinds.add(o.kind());
            if (tickCount % 20 != 0 || o.getId() < getId()) continue;
            // A live wire. Whoever stands in it pays.
            Fx.line((ServerLevel) level(), ParticleTypes.ELECTRIC_SPARK, Fight.mid(this), Fight.mid(o), .3);
            for (LivingEntity e : Kit.onLine(p, position(), o.position(), .9)) {
                Fight.as("relay", () -> Fight.hit(p, e, Nodes.tune(p, "relay.power", .36)));
                Fight.slow(e, 20, 1);
            }
        }
        boolean pointed = s.on("that_one") && Nodes.has(p, "turned_heads");
        for (String k : kinds) {
            double power = k.equals(kind()) ? 1 : share;
            ServerLevel level = (ServerLevel) level();
            if ((k.equals("shoot") && tickCount % 30 == 0 || pointed && tickCount % 20 == 0) && t != null && (t.distanceTo(this) < range || pointed) && hasLineOfSight(t)) {
                getLookControl().setLookAt(t);
                swing(InteractionHand.MAIN_HAND);
                Fx.line(level, ParticleTypes.END_ROD, Fight.mid(this).add(0, .3, 0), Fight.mid(t), .35);
                Fight.sound(level, position(), SoundEvents.DISPENSER_LAUNCH, .7f, 1.5f);
                strike(p, s, t, Nodes.tune(p, "totem.power", .34) * power);
            }
            if (k.equals("heal") && tickCount % 40 == 0) {
                Fx.ring(level, ParticleTypes.HAPPY_VILLAGER, position().add(0, .3, 0), range * .6, 14);
                List<LivingEntity> all = Fight.friends(p, position(), range);
                if (p.distanceTo(this) < range) all.add(p);
                for (LivingEntity f : all) Fight.mend(p, f, (1 + f.getMaxHealth() * .02) * power);
            }
            if (k.equals("draw") && tickCount % 20 == 0) {
                Fx.ring(level, ParticleTypes.ANGRY_VILLAGER, position().add(0, 1.6, 0), .6, 3);
                for (LivingEntity e : Fight.foes(p, position(), range * power)) if (e instanceof Mob m && !Fight.tough(e)) m.setTarget(this);
            }
        }
    }

    @Override
    public boolean hurt(DamageSource src, float amount) {
        if (level().isClientSide) return false;
        if (src.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            discard();
            return true;
        }
        if (src.getEntity() instanceof Player || src.is(DamageTypes.IN_WALL) || src.is(DamageTypes.FALL)) return false;
        ServerPlayer p = owner();
        if (kind().equals("sleeper")) {
            if (p != null) Abilities.wake(p);
            return false;
        }
        if (amount < getHealth()) return super.hurt(src, amount);
        if (kind().equals("creature") && p != null) home(p, Fight.state(p));
        else end();
        return true;
    }

    /** It never dies. */
    private void home(ServerPlayer p, State s) {
        s.set("rest", (int) Nodes.tune(p, "call.rest", 400));
        Fight.word(p, this, "NAP TIME", 0xBFD9D3, 1.1f);
        Fight.sound(level(), position(), SoundEvents.WOLF_WHINE, 1, 1.2f);
        for (Helper h : List.copyOf(s.helpers)) {
            if (!h.kind().equals("creature") && !h.kind().equals("small")) continue;
            h.ejectPassengers();
            h.poof();
        }
    }

    private void poof() {
        ((ServerLevel) level()).sendParticles(ParticleTypes.POOF, getX(), getY() + .5, getZ(), 14, .3, .4, .3, .03);
        discard();
    }

    void end() {
        ServerPlayer p = owner();
        if (totem() && p != null) {
            Fight.sound(level(), position(), SoundEvents.WOOD_BREAK, 1, .8f);
            Nodes.fire(p, "totemend", null, position());
        }
        poof();
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected boolean canRide(Entity vehicle) {
        return true;
    }

    @Override
    public boolean isPushable() {
        return !totem() && !kind().equals("sleeper");
    }

    /** A totem stands on the back, which is lower than the head. */
    @Override
    protected net.minecraft.world.phys.Vec3 getPassengerAttachmentPoint(Entity rider, net.minecraft.world.entity.EntityDimensions size, float scale) {
        return new net.minecraft.world.phys.Vec3(0, .69 * scale, -.03 * scale).yRot(-yBodyRot * net.minecraft.util.Mth.DEG_TO_RAD);
    }

    @Override
    public void rideTick() {
        super.rideTick();
        if (getVehicle() instanceof Helper pet) yBodyRot = pet.yBodyRot;
    }
}
