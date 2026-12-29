package dev.worldkeepers.mob;

import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.ai.navigation.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.*;

/** Any creature from content. */
public class WkMob extends PathfinderMob {
    public enum State {NORMAL, SLEEP, STUN, DOWN, HIDE, FREEZE, GUARD, OPEN, SIT}

    public static final List<String> POSES = List.of("", "raise", "lean", "spin", "crouch", "point", "roar");

    /** Creatures whose thinking threw an exception since the start. */
    public static final Set<String> BROKEN = new TreeSet<>();

    private static final EntityDataAccessor<Integer> ACT = SynchedEntityData.defineId(WkMob.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Byte> STATE = SynchedEntityData.defineId(WkMob.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<String> LOOK = SynchedEntityData.defineId(WkMob.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> SHOWN = SynchedEntityData.defineId(WkMob.class, EntityDataSerializers.STRING);
    /** Colour that surrounds it, 0 for none: elites, encores and later phases. */
    private static final EntityDataAccessor<Integer> AURA = SynchedEntityData.defineId(WkMob.class, EntityDataSerializers.INT);
    /** Parts that a script holds, "part:x,y,z;part:x,y,z". The seat is the part "@". */
    private static final EntityDataAccessor<String> HELD = SynchedEntityData.defineId(WkMob.class, EntityDataSerializers.STRING);

    /** Null on the client. */
    Mind mind;
    Striker striker;
    @Nullable Fight fight;
    @Nullable Elite elite;
    /** Tests fight at their own difficulty. */
    @Nullable Difficulty trial;

    /** Further factors on what it takes and what it deals, for creatures that turn up outside of their act. Saved, and passed on to helpers and partners. */
    public double tough = 1, fierce = 1;
    /** Fights and dies without a trace: no place, no fact, no reward, no loot, no win. */
    public boolean guest;

    @Nullable BlockPos home;
    /** Came from the natural spawner and may go the same way. */
    boolean natural;
    /** Belongs to a boss and leaves with it. */
    boolean minion;
    /** Key of the saved place that refills when this one dies. */
    String den = "";
    final Set<UUID> took = new HashSet<>();
    /** One more player makes a boss last 60% longer. */
    double group = 1;
    private float growth = 1;
    private int reformed;
    private ItemStack loot = ItemStack.EMPTY;
    private @Nullable java.util.UUID lootOwner;
    /** The attack behind its latest hit, also for shots and waves that land long after it. */
    @Nullable MobDef.Atk blow;
    private int lootTime;
    private int stateTime;
    /** A world says here when blows at one of its bosses do not count, because something else has to be done first. */
    public static final List<java.util.function.Predicate<WkMob>> RIDDLES = new ArrayList<>();
    /** A player's blow at a creature that cannot be hurt right now. A world can say here what has to be done first. */
    public static final List<java.util.function.BiConsumer<WkMob, ServerPlayer>> IN_VAIN = new ArrayList<>();
    private int calmUntil;
    private int clankTime;

    private boolean finished;

    private Vec3 from, to;
    private int scriptAge, scriptLength;
    private double scriptArc;

    /** Client: tickCount when the pose or state began. */
    public int actStart, stateStart;

    public WkMob(EntityType<? extends WkMob> type, Level level) {
        super(type, level);
        xpReward = 2 + def().act * 2;
        if (def().size > 1.5f) noCulling = true;
        if (level.isClientSide) return;
        mind = new Mind(this);
        striker = new Striker(this);
        if (def().boss()) fight = new Fight(this);
        setPathfindingMalus(PathType.WATER, 0);
        if (def().move.equals("hop")) moveControl = new Mind.Hop(this);
        else if (def().move.matches("fly|float|swim")) moveControl = new Mind.Steer(this);
    }

    static AttributeSupplier.Builder attributes(MobDef d) {
        double heavy = d.boss() ? 1 : d.move.equals("still") ? 1 : Mth.clamp((d.width * d.height - 1) * .12, 0, .8);
        return createMobAttributes().add(Attributes.MAX_HEALTH, d.bar()).add(Attributes.MOVEMENT_SPEED, .24 * d.speed)
                .add(Attributes.FOLLOW_RANGE, d.boss() ? 40 : 28).add(Attributes.KNOCKBACK_RESISTANCE, heavy)
                .add(Attributes.STEP_HEIGHT, Math.max(1.1, d.height * .35)).add(Attributes.ATTACK_DAMAGE, d.damage);
    }

    // --- how hard it is ------------------------------------------------------------------------------------------------

    Difficulty hard() {
        return trial != null ? trial : Difficulty.of(getServer());
    }

    private boolean wild() {
        return fight != null && fight.encore;
    }

    /** Factor on all damage of this one and of what it calls. */
    double tuned() {
        return Tuning.damage(def().id, hard()) * (fight == null ? 1 : hard().boss(def().kind));
    }

    /** Everything that makes a hit of this one harder than its content says. */
    private double might() {
        return tuned() * hard().damage * fierce * (wild() ? 1.2 : 1) * (elite == null ? 1 : elite.might());
    }

    /** Everything that makes it last longer. */
    public double stamina() {
        return def().pool() * group * hard().health * tough * (wild() ? 1.3 : 1) * (elite == null ? 1 : elite.stamina());
    }

    /** A boss whose fight has not begun. */
    public boolean resting() {
        return fight != null && !fight.awake();
    }

    /** Its whole health. The game itself only knows a part of a big one's. */
    public double whole() {
        return getMaxHealth() * stamina();
    }

    /** Share of the pauses between its attacks. */
    double pause() {
        return hard().pause * Tuning.calm(def().id) * (wild() ? .85 : 1) * (elite != null && elite.has(Elite.Affix.RESTLESS) ? .45 : 1);
    }

    /** Share of the warning before them. */
    float warning() {
        return hard().warning * (.5f + .5f * Tuning.calm(def().id)) * (wild() ? .92f : 1);
    }

    /** Helpers, halves and partners are as strong as the one they belong to. */
    void like(WkMob other) {
        tough = other.tough;
        fierce = other.fierce;
        guest = other.guest;
        trial = other.trial;
    }

    /** As strong as at a place where a plain blow does so much, and where creatures hit so many times harder than in the first world. For those that turn up outside of their own. */
    public void fit(double blow, double threat) {
        int level = dev.worldkeepers.boss.Bosses.level(def().id);
        tough = blow / Balance.grown(Balance.weapon(def().act), level, def().boss());
        fierce = threat / Balance.grown(Balance.threat(def().act), level, def().boss());
    }

    /** Makes an ordinary creature an elite with a name and one or two affixes. Does nothing to bosses and people. */
    public void elite() {
        if (level().isClientSide || !kind().equals("mob") || elite != null) return;
        elite = Elite.roll(this);
        elite.dress(true);
    }

    /** The same with one affix by name, "stormy". For pictures and scenes. "loaded" is the treasure thief. */
    public void elite(String affix) {
        elite = Elite.only(this, Elite.Affix.valueOf(affix.toUpperCase(Locale.ROOT)));
        elite.dress(true);
    }

    /** Wakes this very boss where it stands. encore: harder, with its extra attacks. */
    public void begin(ServerPlayer p, boolean encore) {
        if (fight == null || fight.awake()) return;
        if (home == null) home = blockPosition();
        fight.encore = encore;
        fight.rematch(p);
    }

    public void begin(ServerPlayer p) {
        begin(p, false);
    }

    /** From now on it belongs here, and a boss has its arena around this place. */
    public void home(BlockPos pos) {
        home = pos.immutable();
    }

    /** Colour around it, or 0. */
    public int aura() {
        return entityData.get(AURA);
    }

    void aura(int rgb) {
        entityData.set(AURA, rgb);
    }

    @Override
    public int getTeamColor() {
        return aura() == 0 ? super.getTeamColor() : aura() & 0xFFFFFF;
    }

    // --- what it is ---------------------------------------------------------------------------------------------------

    public MobDef def() {
        return MobDef.of(getType());
    }

    /** Full content id, on both sides. */
    public String contentId() {
        return def().id;
    }

    public final String id() {
        return contentId();
    }

    public JsonObject json() {
        return def().json;
    }

    /** mob, miniboss, boss or npc. */
    public String kind() {
        return def().kind;
    }

    /** 0-based phase of a boss. */
    public int phase() {
        return fight == null ? 0 : fight.phase;
    }

    public State state() {
        return State.values()[entityData.get(STATE)];
    }

    /** ticks: how long, or -1 until something changes it. */
    void state(State s, int ticks) {
        // Nothing leaves a boss helpless for ever. Whatever wants that lets it sit.
        if (fight != null && fight.awake() && (s == State.STUN || s == State.DOWN || s == State.OPEN) && (ticks <= 0 || ticks > 400)) ticks = 400;
        entityData.set(STATE, (byte) s.ordinal());
        stateTime = ticks;
    }

    boolean has(String trait) {
        return trait(trait) != null;
    }

    @Nullable String trait(String name) {
        return MobDef.arg(fight == null ? def().traits : fight.now().traits(), name);
    }

    /** "fire" or a gesture (bite, charge, throw, grab, spit, shell) that hurts it twice as much. */
    public boolean weakTo(String what) {
        return def().traits.contains("weak:" + what);
    }

    /** The content entry whose body is drawn. */
    public MobDef shown() {
        String look = entityData.get(LOOK);
        return look.isEmpty() ? def() : MobDef.of(look);
    }

    /** Keeps the creature and shows the body of another content id. Null goes back. */
    public void look(@Nullable String id) {
        entityData.set(LOOK, id == null ? "" : id);
    }

    /** Parts with the role extra:name stay hidden until shown. */
    public void show(String part, boolean on) {
        Set<String> now = new TreeSet<>(List.of(entityData.get(SHOWN).split(",")));
        if (on) now.add(part);
        else now.remove(part);
        now.remove("");
        entityData.set(SHOWN, String.join(",", now));
    }

    public boolean shows(String part) {
        return ("," + entityData.get(SHOWN) + ",").contains("," + part + ",");
    }

    // --- for scripted giants ------------------------------------------------------------------------------------------

    private String heldText = "";
    private Map<String, Vec3> held = Map.of();

    /** Degrees by part name, on both sides. */
    public Map<String, Vec3> held() {
        String now = entityData.get(HELD);
        if (!now.equals(heldText)) {
            Map<String, Vec3> all = new LinkedHashMap<>();
            for (String one : now.split(";")) if (!one.isEmpty()) {
                String[] a = one.substring(one.lastIndexOf(':') + 1).split(",");
                all.put(one.substring(0, one.lastIndexOf(':')), new Vec3(Double.parseDouble(a[0]), Double.parseDouble(a[1]), Double.parseDouble(a[2])));
            }
            held = all;
            heldText = now;
        }
        return held;
    }

    private void hold(String part, @Nullable Vec3 v) {
        Map<String, Vec3> all = new LinkedHashMap<>(held());
        if (v == null) all.remove(part);
        else all.put(part, v);
        StringBuilder s = new StringBuilder();
        all.forEach((k, x) -> s.append(k).append(String.format(Locale.ROOT, ":%.2f,%.2f,%.2f;", x.x, x.y, x.z)));
        entityData.set(HELD, s.toString());
    }

    /** Turns one part by so many degrees from its resting place, like rot in content, instead of its own animation. While anything is held the body does not sway. Null lets go of all. */
    public void puppet(@Nullable String part, float x, float y, float z) {
        if (part != null) hold(part, new Vec3(x, y, z));
        else for (String k : List.copyOf(held().keySet())) if (!k.equals("@")) hold(k, null);
    }

    /** Where riders sit, in blocks from its feet: x left, y up, z forward. Any number of them. Null: the normal place. */
    public void seat(@Nullable Vec3 at) {
        hold("@", at);
    }

    @Override
    protected boolean canAddPassenger(Entity rider) {
        return held().containsKey("@") || super.canAddPassenger(rider);
    }

    /** Pose, wind-up and active ticks of the current attack, unpacked by the renderer. */
    public int act() {
        return entityData.get(ACT);
    }

    void act(String pose, int windup, int active) {
        int seq = (entityData.get(ACT) >>> 23) + 1 & 255;
        entityData.set(ACT, Math.max(0, POSES.indexOf(pose)) | Math.min(windup, 1023) << 3 | Math.min(active, 1023) << 13 | seq << 23);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(ACT, 0).define(STATE, (byte) 0).define(LOOK, "").define(SHOWN, "").define(AURA, 0).define(HELD, "");
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (ACT.equals(key)) actStart = tickCount;
        if (STATE.equals(key)) stateStart = tickCount;
    }

    // --- for other systems --------------------------------------------------------------------------------------------

    /** Breaks off the current attack and does nothing for that long. Bosses shake it off sooner and only every five seconds. */
    public void stagger(int ticks) {
        if (level().isClientSide || state() == State.SIT || state() == State.SLEEP || !isAlive()) return;
        if (fight != null) {
            if (tickCount < calmUntil || fight.calm > 0) return;
            calmUntil = tickCount + 100;
            ticks = Math.min(30, ticks / (def().kind.equals("boss") ? 3 : 2));
        }
        striker.cancel();
        state(State.STUN, Math.max(5, ticks));
        getNavigation().stop();
        finished = false;
        if (fight != null) Fx.sound(level(), position(), Sounds.get("sfx.boss_stagger"), 1.2f, 1);
        if (ticks >= 15 && (fight != null || getHealth() < getMaxHealth() * .6f)) Fx.popup((ServerLevel) level(), getEyePosition().add(0, .6, 0), "FINISH IT!", 0xFFE060, fight != null ? 1.6f : 1.1f);
    }

    /** A heavy hit on somebody who cannot defend himself. Small ones go down for good, a boss pays with four hits, once per stagger. */
    void finisher(ServerPlayer p, float damage) {
        if (finished || !isAlive() || state() != State.STUN && state() != State.OPEN || !(level() instanceof ServerLevel level)) return;
        boolean small = fight == null;
        if (small && getHealth() > getMaxHealth() * (elite == null ? .6f : .3f)) return;
        finished = true;
        Vec3 mid = position().add(0, getBbHeight() * .5, 0);
        Fx.popup(level, getEyePosition().add(0, .5, 0), small ? "FINISHED!" : "WIDE OPEN!", 0xFFE060, small ? 1.6f : 2.2f);
        Fx.sound(level, mid, Sounds.get("sfx.hit_crit"), 1.4f, .8f);
        Fx.sound(level, mid, Sounds.get("sfx.burst"), .9f, 1.2f);
        Fx.sphere(level, ParticleTypes.CRIT, mid, getBbWidth() * .7 + .3, 30);
        Fx.shake(level, mid, 12, small ? .7f : 1.3f, 8);
        Fx.near(level, mid, 24, new dev.worldkeepers.combat.CombatNet.Stop(small ? 90 : 150));
        invulnerableTime = 0;
        if (small) {
            p.heal(2);
            Fx.launch(this, position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(.9).add(0, .45, 0));
            hurt(damageSources().playerAttack(p), (float) (stamina() * getMaxHealth() * 9));
        } else {
            hurt(damageSources().playerAttack(p), damage * 4);
            if (state() == State.STUN) state(State.NORMAL, -1);
        }
    }

    /** Tell or kind of the attack it winds up or will most likely do next, "" if none. */
    public String nextAttack() {
        if (level().isClientSide) return "";
        MobDef.Atk a = striker.now() != null ? striker.now() : striker.likely();
        return a == null ? "" : a.tell.isEmpty() ? a.kind : a.tell;
    }

    /** Kind of the attack it is winding up right now, "" if none. */
    public String windup() {
        return level().isClientSide || !striker.winding() ? "" : striker.now().kind;
    }

    /** It is winding up for one of its big attacks. */
    public boolean bigWindup() {
        return !level().isClientSide && striker.winding() && striker.now().big;
    }

    /** Does its last attack again from the start. */
    public void again() {
        if (!level().isClientSide && isAlive()) striker.again();
    }

    /** Plays one attack of the current phase now, whatever it was doing. */
    public void perform(int attack, LivingEntity target) {
        List<MobDef.Atk> all = fight == null ? def().attacks : fight.attacks();
        if (level().isClientSide || all.isEmpty()) return;
        striker.cancel();
        if (fight != null) fight.calm = 0;
        striker.start(all.get(attack % all.size()), target);
    }

    /** The same with any attack from content, also somebody else's. */
    public void perform(JsonObject attack, LivingEntity target) {
        if (level().isClientSide) return;
        striker.cancel();
        if (fight != null) fight.calm = 0;
        striker.start(new MobDef.Atk(attack, def().boss()), target);
    }

    /** Sits down, cannot be hurt, and is gone in a puff afterwards. 0 stands up again. */
    public void sit(int ticks) {
        if (level().isClientSide) return;
        striker.cancel();
        setTarget(null);
        getNavigation().stop();
        state(ticks <= 0 ? State.NORMAL : State.SIT, Math.max(1, ticks));
    }

    /** Beaten at once, for a boss that falls to something else than a blow. */
    public void finish(@Nullable ServerPlayer player) {
        if (fight == null || !isAlive()) return;
        if (player != null) took.add(player.getUUID());
        reformed = 2;
        setHealth(0);
        die(player == null ? damageSources().generic() : damageSources().playerAttack(player));
    }

    /** A line above its head, with its voice. */
    public void say(String text) {
        if (!(level() instanceof ServerLevel level) || text == null || text.isEmpty()) return;
        Fx.near(level, position(), 40, new Danger.Speech(getId(), text, 50 + text.length() * 3 / 2));
        babble(level, text);
    }

    void babble(ServerLevel level, String text) {
        voice("idle", 1);
    }

    /** Large ones are heard before they are seen. */
    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        if (getBbWidth() < 1.8f) super.playStepSound(pos, state);
        else playSound(Sounds.get("sfx.step_" + switch (def().voice) {
            case "metal", "bell", "clock", "machine" -> "metal";
            case "stone", "bone", "chalk", "giant" -> "stone";
            case "wood", "paper", "cloth" -> "wood";
            default -> "beast";
        }), Math.min(1.4f, getBbWidth() * .3f), .8f + random.nextFloat() * .25f);
    }

    void voice(String what, float volume) {
        boolean cry = what.equals("attack");
        if (!def().voice.isEmpty() && !kind().equals("npc")) Fx.sound(level(), position(), Sounds.get("voice." + def().voice + "." + (cry ? "idle" : what)), volume * getSoundVolume(), getVoicePitch() * (cry ? .85f : 1));
    }

    // --- hitting ------------------------------------------------------------------------------------------------------

    /** Everything an area attack of this creature may touch: players, and whoever it was sent against. Never pets or people. */
    public boolean mayHit(Entity t) {
        return (t instanceof Player || t == getTarget()) && Hooks.mayHurt(this, t) && !(t.getVehicle() == this && !striker.holds(t));
    }

    /** One hit with this creature's own strength. False if it may not hurt the target or did not. */
    public boolean strike(LivingEntity target, double power) {
        return hit(target, power, null, position(), null);
    }

    /** The same with effect, gauge and colour of an attack from content. */
    public boolean strike(LivingEntity target, double power, JsonObject attack) {
        return hit(target, power, new MobDef.Atk(attack), position(), null);
    }

    /** Every push of a creature: only what knockback resistance leaves of it. more: on top of how somebody moves already. */
    static void shove(Entity e, Vec3 v, boolean more) {
        double keep = e instanceof LivingEntity l ? 1 - l.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) : 1;
        if (keep <= 0) return;
        if (more) Fx.push(e, v.scale(keep));
        else Fx.launch(e, v.scale(keep));
    }

    boolean hit(LivingEntity t, double power, @Nullable MobDef.Atk atk, Vec3 origin, @Nullable Entity direct) {
        if (!(level() instanceof ServerLevel level) || !mayHit(t) && direct == null) return false;
        double damage = def().damage * power * growth * might() * (has("pack") && mind.friends() >= 2 ? 1.2 : 1);
        if (t instanceof Player && t.getHealth() >= t.getMaxHealth() * .95f) damage = Math.min(damage, t.getMaxHealth() * .9);
        boolean blocking = t.isBlocking();
        DamageSource source = direct != null ? damageSources().mobProjectile(direct, this) : atk != null && atk.kind.equals("boom") ? damageSources().explosion(this, this) : damageSources().mobAttack(this);
        float before = t.getHealth() + t.getAbsorptionAmount();
        blow = atk != null ? atk : striker.now();
        if (damage > 0 && !t.hurt(source, (float) damage)) {
            if (blocking && t.invulnerableTime == 0) {
                Fx.popup(level, t.getEyePosition(), "BLOCK!", 0xD8E4F0, 1);
                Fx.sound(level, t.position(), Sounds.get("sfx.block"), 1, 1);
                if (fight == null && direct == null) stagger(20);
            }
            return false;
        }
        if (direct == null) striker.landed();
        if (fight != null && t instanceof ServerPlayer p && t.getHealth() + t.getAbsorptionAmount() < before) fight.struck(p);
        if (elite != null) elite.landed(level, t);
        Vec3 away = t.position().subtract(origin).multiply(1, 0, 1);
        away = away.lengthSqr() < 1e-4 ? getLookAngle().multiply(1, 0, 1).normalize() : away.normalize();
        double shove = has("shoves") ? 1.3 : power >= 1.4 ? .7 : 0;
        if (shove > 0) shove(t, away.scale(shove).add(0, .25 + shove * .12, 0), true);
        level.sendParticles(ParticleTypes.CRIT, t.getX(), t.getY(.6), t.getZ(), 8, .2, .3, .2, .25);
        Fx.sound(level, t.position(), Sounds.get(power >= 1.4 ? "sfx.hit_heavy" : "sfx.hit"), 1, .9f + random.nextFloat() * .2f);
        if (atk != null) {
            effect(t, atk.json);
            if (atk.gauge != 0 && t instanceof ServerPlayer p) Hooks.gauge(p, (float) atk.gauge);
        }
        String drains = trait("drains");
        if (drains != null && t instanceof ServerPlayer p) Hooks.gauge(p, -8);
        if (has("grows") && growth < 1.8f) grow(growth + .1f);
        if (has("steals") && t instanceof ServerPlayer p) steal(level, p);
        if (has("carries") && getPassengers().isEmpty() && !t.isPassenger() && direct == null && t.startRiding(this, true)) {
            mind.carry = 50;
            Fx.popup(level, t.getEyePosition(), "GOTCHA!", 0xFFB040, 1.2f);
            if (t instanceof ServerPlayer p) p.displayClientMessage(Component.literal("Sneak to wriggle free"), true);
        }
        return true;
    }

    private void effect(LivingEntity t, JsonObject j) {
        var e = j.get("effect");
        if (e == null || e.isJsonNull()) return;
        List<String> s = new ArrayList<>();
        if (e.isJsonArray()) e.getAsJsonArray().forEach(x -> s.add(x.getAsString()));
        else s.addAll(List.of(e.getAsString().replace("minecraft:", "").split(":")));
        double seconds = s.size() > 1 ? Double.parseDouble(s.get(1)) : 4;
        int amp = s.size() > 2 ? (int) Double.parseDouble(s.get(2)) : 0;
        switch (s.getFirst()) {
            case "fire", "burn" -> t.igniteForSeconds((float) seconds);
            case "freeze", "frozen" -> t.setTicksFrozen(Math.max(t.getTicksFrozen(), 140 + (int) (seconds * 40)));
            default -> BuiltInRegistries.MOB_EFFECT.getHolder(ResourceLocation.withDefaultNamespace(s.getFirst())).ifPresentOrElse(
                    h -> t.addEffect(new MobEffectInstance(h, (int) (seconds * 20), amp), this), () -> Worldkeepers.LOG.error("{}: unknown effect {}", contentId(), e));
        }
    }

    private void grow(float to) {
        growth = Math.min(1.8f, to);
        Objects.requireNonNull(getAttribute(Attributes.SCALE)).setBaseValue(growth);
    }

    /** Borrows a few of something stackable. It always comes back: on death, when it leaves, or after a minute. */
    void steal(ServerLevel level, ServerPlayer p) {
        // The blow itself may have sent the player home and this creature away.
        if (!loot.isEmpty() || isRemoved() || p.level() != level) return;
        List<ItemStack> can = p.getInventory().items.stream().filter(s -> s.getMaxStackSize() > 1 && !s.isEmpty()).toList();
        if (can.isEmpty()) return;
        loot = can.get(random.nextInt(can.size())).split(4);
        lootOwner = p.getUUID();
        lootTime = 1200;
        setItemSlot(EquipmentSlot.MAINHAND, loot.copy());
        mind.flee(p, 300);
        Fx.popup(level, getEyePosition(), "YOINK!", 0xFFD040, 1.3f);
    }

    private void dropLoot() {
        if (loot.isEmpty()) return;
        ItemStack back = loot;
        loot = ItemStack.EMPTY;
        setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        var owner = lootOwner == null ? null : level().getServer().getPlayerList().getPlayer(lootOwner);
        if (owner != null && owner.isAlive() && (owner.level() != level() || owner.distanceToSqr(this) > 24 * 24)) {
            // Too far away to find it again.
            owner.displayClientMessage(Component.literal("The thief gave up. Back in your pocket: " + back.getHoverName().getString() + "."), true);
            owner.getInventory().placeItemBackInInventory(back);
            return;
        }
        var item = spawnAtLocation(back);
        if (item == null) return;
        // Nobody else's, and safe from fire until they fetch it.
        item.setInvulnerable(true);
        item.setTarget(lootOwner);
        item.addTag("wk_stolen");
        if (owner != null) item.setThrower(owner);
    }

    /** What it still holds of this player's, for places that are torn down before it would come back. */
    public ItemStack returnLoot(ServerPlayer p) {
        if (loot.isEmpty() || !p.getUUID().equals(lootOwner)) return ItemStack.EMPTY;
        ItemStack mine = loot;
        loot = ItemStack.EMPTY;
        setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        return mine;
    }

    // --- being hit ----------------------------------------------------------------------------------------------------

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!(level() instanceof ServerLevel level) || isDeadOrDying()) return false;
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(source, amount);
        // Otherwise a boss wedged into a wall would look like one that is being fought, and nobody would fetch it out.
        if (fight != null && source.is(DamageTypes.IN_WALL)) return false;
        State s = state();
        if (s == State.SIT || isInvulnerable()) {
            if (isInvulnerable() && source.getEntity() instanceof ServerPlayer p) IN_VAIN.forEach(v -> v.accept(this, p));
            return false;
        }
        if (fight != null && !fight.open(source)) return false;
        amount = through(level, source, amount);
        if (elite != null && amount > 0) amount = elite.through(level, source, amount);
        if (amount <= 0) return false;
        amount /= (float) stamina();
        if (fight != null) amount = fight.gate(amount);
        if (s == State.HIDE) state(State.NORMAL, -1);
        float before = getHealth();
        boolean first = source.getEntity() instanceof ServerPlayer p && took.add(p.getUUID());  // before the hit: it may die of this one
        if (!super.hurt(source, amount)) {
            if (first) took.remove(source.getEntity().getUUID());
            return false;
        }
        if (source.getEntity() instanceof Player) dropLoot();
        mind.provoked(source.getEntity());
        striker.hurt((before - getHealth()) / getMaxHealth(), source.getEntity());
        if (elite != null && isAlive()) elite.hurt(level, source.getEntity());
        return true;
    }

    /** Skills multiply a hit on its way here, and even then it may not skip a phase. */
    @Override
    protected void actuallyHurt(DamageSource source, float amount) {
        super.actuallyHurt(source, fight == null || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) ? amount : fight.gate(amount));
    }

    private static final net.minecraft.resources.ResourceKey<net.minecraft.world.damagesource.DamageType> POTATO = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DAMAGE_TYPE, net.minecraft.resources.ResourceLocation.parse("create:potato_cannon"));

    /** What armour, weak spots and states leave of a hit. */
    private float through(ServerLevel level, DamageSource source, float amount) {
        boolean fire = source.is(DamageTypeTags.IS_FIRE), arrow = source.is(DamageTypeTags.IS_PROJECTILE) && source.getDirectEntity() != source.getEntity();
        boolean magic = source.is(DamageTypes.MAGIC) || source.is(DamageTypes.INDIRECT_MAGIC);
        Set<String> traits = fight == null ? def().traits : fight.now().traits();
        if (fire && traits.contains("immune:fire") || arrow && traits.contains("immune:arrows") || magic && traits.contains("immune:magic")) {
            clank(level, "NOPE");
            return 0;
        }
        State s = state();
        boolean helpless = s == State.STUN || s == State.OPEN || s == State.DOWN;
        Vec3 at = source.getSourcePosition();
        double side = at == null ? 0 : at.subtract(position()).multiply(1, 0, 1).normalize().dot(Vec3.directionFromRotation(0, yBodyRot));
        boolean armoured = (has("front_armour") || has("knock")) && !source.is(DamageTypeTags.BYPASSES_ARMOR) || s == State.GUARD;
        if (armoured && !helpless && side > .3) {
            amount *= dev.worldkeepers.enchanting.Hits.front(source, .15f);
            clank(level, "CLANK!");
        }
        if (has("back_weak") && side < -.35) {
            amount *= 2;
            clank(level, "CRACK!");
        }
        if (helpless) amount *= 1.5f;
        if (fire && traits.contains("weak:fire")) amount *= 2;
        // Create's damage is made for enemies with 20 health: the cannon broke before five of ours were down.
        if (source.is(POTATO)) amount *= (float) Balance.weapon(Balance.step("seventh_expedition")) / 10;
        return amount;
    }

    private void clank(ServerLevel level, String word) {
        if (tickCount < clankTime) return;
        clankTime = tickCount + 12;
        boolean good = word.equals("CRACK!");
        Fx.popup(level, getEyePosition().add(0, .4, 0), word, good ? 0xFFC030 : 0xB8C4D0, good ? 1.2f : .9f);
        Fx.sound(level, position(), Sounds.get(good ? "sfx.hit_crit" : "sfx.clang"), 1, .9f + random.nextFloat() * .2f);
    }

    @Override
    public void die(DamageSource source) {
        if (!(level() instanceof ServerLevel level)) {
            super.die(source);
            return;
        }
        boolean forced = source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
        boolean reluctant = elite != null && elite.has(Elite.Affix.RELUCTANT) && reformed < 1;
        if (!forced && (reluctant || has("reforms") && reformed < 2) && state() != State.DOWN) {
            reformed++;
            setHealth(getMaxHealth() * .25f);
            striker.cancel();
            state(State.DOWN, 90);
            Fx.popup(level, getEyePosition(), "CLATTER", 0xE8E0D0, 1.2f);
            return;
        }
        striker.cancel();
        ejectPassengers();
        super.die(source);
        if (fight != null) fight.died();
        else if (!guest) for (UUID u : took) if (level.getServer().getPlayerList().getPlayer(u) instanceof ServerPlayer p) {
            Hooks.signal(p, "kill:" + contentId());
            if (elite != null && !forced) elite.slain(p);
        }
        if (elite != null && !forced) elite.died(level);
        String splits = trait("splits");
        if (splits != null && !forced) {
            int colon = splits.lastIndexOf(':');
            for (int i = 0, n = Integer.parseInt(splits.substring(colon + 1)); i < n; i++) {
                WkMob m = MobSystem.spawn(level, splits.substring(0, colon), blockPosition());
                if (m == null) break;
                m.moveTo(getX(), getY(.4), getZ(), random.nextFloat() * 360, 0);
                Fx.launch(m, new Vec3(Math.cos(i * 6.283 / n) * .3, .35, Math.sin(i * 6.283 / n) * .3));
                m.natural = natural;
                m.minion = minion;
                m.like(this);
                m.setTarget(getTarget());
            }
        }
    }

    @Override
    protected void tickDeath() {
        deathTime++;
        if (!(level() instanceof ServerLevel level)) return;
        boolean big = fight != null;
        if (big && deathTime % 5 == 0) {
            level.sendParticles(ParticleTypes.EXPLOSION, getRandomX(.6), getRandomY(), getRandomZ(.6), 1, 0, 0, 0, 0);
            Fx.sound(level, position(), Sounds.get("sfx.thud"), 1.2f, .6f + deathTime * .012f);
            Fx.shake(level, position(), 32, .6f, 5);
        }
        if (deathTime < (big ? 50 : 20) || isRemoved()) return;
        level.sendParticles(ParticleTypes.POOF, getX(), getY(.5), getZ(), big ? 80 : 14, getBbWidth() * .4, getBbHeight() * .3, getBbWidth() * .4, .05);
        remove(RemovalReason.KILLED);
    }

    @Override
    protected void dropAllDeathLoot(ServerLevel level, DamageSource source) {
        dropLoot();
        if (elite != null) xpReward *= 6;
        if (fight != null) return;
        if (guest) return;
        int more = source.getEntity() instanceof ServerPlayer p ? dev.worldkeepers.enchanting.Enchanting.level(p.getMainHandItem(), "Looting") : 0;
        if (!minion) for (var e : Content.list(json(), "drops")) {
            ItemStack s = MobDef.stack(e, random, hard().loot);
            if (s.isStackable() && more > 0) s.grow(random.nextInt(more + 1));
            if (!s.isEmpty()) spawnAtLocation(s);
        }
        dropExperience(source.getEntity());
    }

    /** Helpers belong to a fight, and a fight is not saved. */
    @Override
    public boolean shouldBeSaved() {
        return !(minion && loot.isEmpty()) && super.shouldBeSaved();
    }

    /** No bed next to it, like next to any monster. */
    boolean keepsAwake() {
        return isAlive() && !kind().equals("npc") && def().mood.equals("hostile") && (fight == null || state() != State.SLEEP) && !harmless();
    }

    /** On the game's Peaceful, creatures of the open country only walk around, for what they carry and for the quests. */
    boolean harmless() {
        return natural && !minion && level().getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL;
    }

    @Override
    public void remove(RemovalReason reason) {
        if (level() instanceof ServerLevel level && !isRemoved()) {
            // A thief that wanders off is discarded, not destroyed.
            if (reason.shouldDestroy() || reason == RemovalReason.DISCARDED) dropLoot();
            if (reason.shouldDestroy()) {
                if (!den.isEmpty()) MobData.of(level.getServer()).left(den, getUUID(), level.getGameTime());
            }
            if (striker != null) striker.cancel();
            if (fight != null) fight.close();
        }
        super.remove(reason);
    }

    // --- every tick ---------------------------------------------------------------------------------------------------

    @Override
    protected void customServerAiStep() {
        try {
            think();
        } catch (RuntimeException e) {
            // One broken attack must not take the whole world down.
            if (BROKEN.add(contentId())) Worldkeepers.LOG.error("{} failed{}", contentId(), striker.now() == null ? "" : " in " + striker.now().json, e);
            striker.cancel();
        }
    }

    void think() {
        ServerLevel level = (ServerLevel) level();
        if (lootTime > 0 && --lootTime == 0) dropLoot();
        State s = state();
        if (stateTime > 0 && --stateTime == 0) {
            if (s == State.SIT) {
                level.sendParticles(ParticleTypes.POOF, getX(), getY(.5), getZ(), 20, .3, .4, .3, .03);
                discard();
                return;
            }
            if (s == State.DOWN) {
                setHealth(Math.max(getHealth(), getMaxHealth() * .5f));
                Fx.popup(level, getEyePosition(), "RATTLE!", 0xE8E0D0, 1);
            }
            state(s = State.NORMAL, -1);
        }
        striker.linger();
        if (elite != null) elite.tick(level);
        // Before the states that end the tick here: one of them without an end would be the worst way to hang.
        if (fight != null && fight.awake() && tickCount % 10 == 0) fight.unstick();
        if (s == State.SIT || s == State.DOWN || s == State.OPEN || s == State.STUN) {
            if (s == State.STUN && tickCount % 6 == 0) {
                double a = tickCount * .4;
                level.sendParticles(ParticleTypes.CRIT, getX() + Math.cos(a) * getBbWidth() * .5, getY() + getBbHeight() + .2, getZ() + Math.sin(a) * getBbWidth() * .5, 1, 0, 0, 0, 0);
            }
            return;
        }
        if (fight != null && fight.tick()) return;
        mind.tick();
    }

    /** The colour dust of an attack. */
    static DustParticleOptions dust(int rgb, float size) {
        return new DustParticleOptions(new Vector3f((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f), size);
    }

    /** Turns body and head towards a place, at most so many degrees. */
    void face(Vec3 p, float most) {
        double dx = p.x - getX(), dz = p.z - getZ();
        if (dx * dx + dz * dz < 1e-4) return;
        faceYaw((float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90, most);
    }

    void faceYaw(float yaw, float most) {
        setYRot(Mth.approachDegrees(getYRot(), yaw, most));
        yBodyRot = getYRot();
        yHeadRot = getYRot();
    }

    // --- moving -------------------------------------------------------------------------------------------------------

    /** Carries it along a curve to a place, whatever its feet can do. Stops at walls. */
    void script(Vec3 target, int ticks, double arc) {
        from = position();
        to = target;
        scriptAge = 0;
        scriptLength = Math.max(1, ticks);
        scriptArc = arc;
        getNavigation().stop();
    }

    boolean scripted() {
        return to != null;
    }

    void stopScript() {
        to = null;
    }

    boolean airborne() {
        if (state() == State.STUN || state() == State.SLEEP || isDeadOrDying()) return false;
        return switch (def().move) {
            case "fly", "float" -> true;
            case "swim" -> isInWater();
            default -> false;
        };
    }

    @Override
    public void travel(Vec3 input) {
        if (level().isClientSide) {
            super.travel(input);
            return;
        }
        if (isNoAi()) {
            calculateEntityAnimation(false);
            return;
        }
        if (to != null) {
            double t = (double) ++scriptAge / scriptLength;
            Vec3 want = from.lerp(to, t).add(0, 4 * scriptArc * t * (1 - t), 0);
            setDeltaMovement(want.subtract(position()));
            move(MoverType.SELF, getDeltaMovement());
            resetFallDistance();
            if (t >= 1 || horizontalCollision && t > .15) {
                to = null;
                setDeltaMovement(Vec3.ZERO);
            }
            calculateEntityAnimation(false);
            return;
        }
        if (!airborne()) {
            super.travel(input);
            return;
        }
        move(MoverType.SELF, getDeltaMovement());
        setDeltaMovement(getDeltaMovement().scale(.91));
        resetFallDistance();
        calculateEntityAnimation(false);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        MobDef d = def();
        PathNavigation nav = d.move.matches("fly|float") ? new FlyingPathNavigation(this, level) : d.move.equals("swim") ? new AmphibiousPathNavigation(this, level)
                : d.move.equals("climb") || d.has("climbs") ? new WallClimberNavigation(this, level) : new GroundPathNavigation(this, level);
        nav.setCanFloat(true);
        return nav;
    }

    @Override
    protected BodyRotationControl createBodyControl() {
        return new BodyRotationControl(this) {
            @Override
            public void clientTick() {
                yBodyRot = Mth.approachDegrees(yBodyRot, getYRot(), 25);
                yHeadRot = Mth.rotateIfNecessary(yHeadRot, yBodyRot, 65);
            }
        };
    }

    @Override
    public boolean onClimbable() {
        return super.onClimbable() || horizontalCollision && !level().isClientSide && (def().move.equals("climb") || def().has("climbs"));
    }

    @Override
    public boolean causeFallDamage(float distance, float factor, DamageSource source) {
        return fight == null && def().move.matches("walk|roll") && super.causeFallDamage(distance, factor, source);
    }

    /** The game stores a lone player's vehicle with the player. One of ours that holds somebody stays in the world. */
    @Override
    public boolean hasExactlyOnePlayerPassenger() {
        return false;
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity rider, EntityDimensions size, float scale) {
        Vec3 seat = held().get("@");
        if (seat != null) {
            // The first one sits in the middle, everybody after them a good block to the side, left and right by turns.
            int i = Math.max(0, getPassengers().indexOf(rider));
            return seat.scale(scale).add((i % 2 == 0 ? -1 : 1) * ((i + 1) / 2) * 1.05, 0, 0).yRot(-yBodyRot * Mth.DEG_TO_RAD);
        }
        var hold = Content.list(def().json, "hold");
        if (hold.size() == 3) return new Vec3(hold.get(0).getAsDouble(), hold.get(1).getAsDouble(), hold.get(2).getAsDouble()).scale(scale).yRot(-yBodyRot * Mth.DEG_TO_RAD);
        return new Vec3(0, size.height() * .35, size.width() * .5 + .45).yRot(-yBodyRot * Mth.DEG_TO_RAD);
    }

    /** True on a back made for riding, false while somebody holds it. */
    public boolean rides() {
        return getVehicle() instanceof WkMob m && m.held().containsKey("@");
    }

    /** Whoever sits on a back turns with it. */
    @Override
    public void rideTick() {
        super.rideTick();
        if (!rides() || !(getVehicle() instanceof WkMob m)) return;
        setYRot(m.yBodyRot);
        yBodyRot = m.yBodyRot;
    }

    @Override
    public boolean isPushable() {
        return super.isPushable() && fight == null && state() != State.SIT && !def().move.equals("still");
    }

    @Override
    protected int decreaseAirSupply(int air) {
        return air;
    }

    // --- the rest of the game -----------------------------------------------------------------------------------------

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!has("knock") || state() == State.OPEN || state() == State.STUN) return super.mobInteract(player, hand);
        if (level() instanceof ServerLevel level) {
            striker.cancel();
            state(State.OPEN, 100);
            Fx.popup(level, getEyePosition(), "KNOCK KNOCK", 0xFFE080, 1.2f);
            Fx.sound(level, position(), Sounds.get("sfx.knock"), 1, 1);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** What the game itself has put here is one of its own from now on, and leaves like one. */
    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance luck, MobSpawnType why, @Nullable SpawnGroupData group) {
        if (why == MobSpawnType.NATURAL) {
            natural = true;
            Spawner.chance(this);
        }
        return group;
    }

    /** Bosses, dungeon guards and all that somebody has called stay, and take nobody's room. */
    @Override
    public boolean requiresCustomPersistence() {
        return !natural || super.requiresCustomPersistence();
    }

    @Override
    public void checkDespawn() {
        if (!isNoAi()) super.checkDespawn();
    }

    /** Herds are bigger than packs. */
    @Override
    public int getMaxSpawnClusterSize() {
        return def().mood.equals("hostile") ? 4 : 8;
    }

    @Override
    public boolean canAttack(LivingEntity t) {
        return super.canAttack(t) && Hooks.mayHurt(this, t);
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    public boolean fireImmune() {
        return def().traits.contains("immune:fire") || super.fireImmune();
    }

    @Override
    public boolean canUsePortal(boolean riders) {
        return fight == null && home == null && super.canUsePortal(riders);
    }

    @Override
    protected Component getTypeName() {
        return Component.literal(def().name);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(def().size * 1.2);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double d) {
        return fight != null || def().boss() ? d < 160 * 160 : super.shouldRenderAtSqrDistance(d);
    }

    @Override
    public int getAmbientSoundInterval() {
        return 220;
    }

    @Override
    public void playAmbientSound() {
        if (state() != State.NORMAL) return;
        super.playAmbientSound();
    }

    private @Nullable SoundEvent sound(String what) {
        return def().voice.isEmpty() || kind().equals("npc") ? null : Sounds.get("voice." + def().voice + "." + what);
    }

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return sound("idle");
    }

    @Override
    protected @Nullable SoundEvent getHurtSound(DamageSource source) {
        return sound("hurt");
    }

    @Override
    protected @Nullable SoundEvent getDeathSound() {
        return sound("death");
    }

    @Override
    public float getVoicePitch() {
        return Mth.clamp((float) Math.pow(1.4 / Math.max(.3, getBbHeight()), .35), .55f, 1.6f) * (.93f + random.nextFloat() * .14f);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (home != null) tag.put("Home", NbtUtils.writeBlockPos(home));
        tag.putBoolean("Natural", natural);
        tag.putBoolean("Minion", minion);
        tag.putString("Den", den);
        tag.putString("Look", entityData.get(LOOK));
        tag.putString("Shown", entityData.get(SHOWN));
        tag.putFloat("Growth", growth);
        tag.putInt("Reformed", reformed);
        tag.putDouble("Tough", tough);
        tag.putDouble("Fierce", fierce);
        tag.putBoolean("Guest", guest);
        if (elite != null) tag.putString("Elite", elite.save());
        if (state() == State.SIT) {
            tag.putByte("State", entityData.get(STATE));
            tag.putInt("StateTime", stateTime);
        }
        if (!loot.isEmpty()) tag.put("Loot", loot.save(registryAccess()));
        if (!loot.isEmpty() && lootOwner != null) tag.putUUID("LootOwner", lootOwner);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        home = NbtUtils.readBlockPos(tag, "Home").orElse(null);
        natural = tag.getBoolean("Natural");
        minion = tag.getBoolean("Minion");
        den = tag.getString("Den");
        entityData.set(LOOK, tag.getString("Look"));
        entityData.set(SHOWN, tag.getString("Shown"));
        if (tag.getFloat("Growth") > 1) grow(tag.getFloat("Growth"));
        reformed = tag.getInt("Reformed");
        if (tag.contains("Tough")) {
            tough = tag.getDouble("Tough");
            fierce = tag.getDouble("Fierce");
        }
        guest = tag.getBoolean("Guest");
        if (tag.contains("Elite")) {
            elite = Elite.load(this, tag.getString("Elite"));
            elite.dress(false);
        }
        if (tag.contains("State")) state(State.values()[tag.getByte("State")], tag.getInt("StateTime"));
        loot = ItemStack.parseOptional(registryAccess(), tag.getCompound("Loot"));
        lootOwner = tag.hasUUID("LootOwner") ? tag.getUUID("LootOwner") : null;
        if (!loot.isEmpty()) lootTime = 400;
        // One saved while dying stays dead: its loot is out already.
        if (fight != null && getHealth() > 0) setHealth(getMaxHealth());
        if (minion) natural = true;
    }
}
