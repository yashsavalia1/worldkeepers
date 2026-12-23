package dev.worldkeepers.mob;

import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.MobDef.Atk;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/**
 * A creature that stood too close to a blank place or to a shock, and came away with more of everything. What it got too much of is the duty of the world it lives in:
 * one or two affixes that change how it has to be fought.
 */
final class Elite {
    enum Affix {
        PLURAL("Threefold", 0x7FE07A, "comes apart into three", null),
        STORMY("Thundery", 0x6FC8FF, "keep moving, lightning strikes where you stand",
                atk("kind", "rain", "count", 5, "radius", 7, "power", .9, "windup", 24, "cooldown", 110, "tell", "CRACKLE", "color", "#6fc8ff", "look", "minecraft:lightning_rod", "effect", "slowness:1", "range", 18)),
        THIRSTY("Thirsty", 0xE03848, "every hit it lands heals it", null),
        STUBBORN("Unconvinced", 0xA8B8D0, "nothing gets through until you hit it from behind", null),
        ELSEWHERE("Misplaced", 0xB070FF, "hit it and it stands behind you", null),
        OVERHEATED("Smouldering", 0xFF7A20, "the ground burns where it walked", null),
        POPULAR("Popular", 0xF0D060, "keeps calling for company", null),
        SHORT_TEMPERED("Short-Tempered", 0xFF4030, "step back when it falls, it explodes", null),
        CLINGY("Clingy", 0x4080FF, "pulls you in",
                atk("kind", "pull", "radius", 9, "power", .5, "windup", 24, "cooldown", 130, "tell", "COME HERE", "color", "#4080ff")),
        ARGUMENTATIVE("Echoing", 0xE8F4FF, "while it shines, your own hits come back", null),
        OVERSIZED("Oversized", 0xC89050, "slow, and very heavy",
                atk("kind", "slam", "radius", 3.5, "rings", 1, "power", 1.5, "windup", 26, "cooldown", 90, "tell", "THUD", "color", "#c89050")),
        RESTLESS("Restless", 0xF0A030, "hardly ever pauses", null),
        LIGHT_FINGERED("Light-Fingered", 0x90D050, "steals and runs", null),
        CHILLY("Chilly", 0xA0E8FF, "do not stand close to it for long", null),
        DROWSY("Drowsy", 0x8C7AD8, "close to it your eyes fall shut", null),
        RELUCTANT("Reluctant", 0xB0A0C0, "does not accept the first time", null),
        /** Not drawn by lot: the treasure thief. */
        LOADED("Loaded", 0xFFD030, "carries what fell through a blank place, and runs. Catch it", null);

        final String adjective, how;
        final int color;
        final @Nullable Atk extra;

        Affix(String adjective, int color, String how, @Nullable Atk extra) {
            this.adjective = adjective;
            this.color = color;
            this.how = how;
            this.extra = extra;
        }

        private static Atk atk(Object... kv) {
            return new Atk(MobDef.plain(kv));
        }
    }

    /** What a duty does to those who get too much of it, in the words of the people who live there. */
    private record Place(Map<Affix, String> touch, List<String> known) {}

    /** World; affix=what people call it; what they add. The Overworld and the throne have no duty of their own, everything happens there. */
    private static final Map<String, Place> PLACES = new HashMap<>();

    static {
        for (String line : """
                museum; STUBBORN=Forewarned ELSEWHERE=Elsewhen RESTLESS=Premature RELUCTANT=Postponed; on Loan, Not to Be Touched, Label Missing, Expected
                workshop; PLURAL=Three-Part RESTLESS=Overwound STUBBORN=Overbuilt SHORT_TEMPERED=Badly-Glued POPULAR=Reordered; Second Attempt, One Screw Short, Put Aside for Later, Do Not Lean On
                buried_sun; OVERHEATED=Overstoked CHILLY=Burnt-Out SHORT_TEMPERED=Overfilled STORMY=Sparking; Never Off Shift, Known to the Stokers, Reported Twice, Kept the Coat On
                last_migration; RESTLESS=Hurried ELSEWHERE=Detoured CLINGY=Roped-In LIGHT_FINGERED=Light-Fingered POPULAR=Well-Accompanied; Still Walking, Ahead of the Line, Wrong Turn Included, Left Behind on Purpose
                sleeping_kingdom; RESTLESS=Sleepless DROWSY=Drowsy RELUCTANT=Twice-Woken PLURAL=Dreamt-Up; Not to Be Woken, Up Since Yesterday, Taker of Blankets, Guest of Nobody
                bone_orchard; PLURAL=Thrice-Remembered ARGUMENTATIVE=Echoing RELUCTANT=Unburied POPULAR=Much-Missed; Somebody's Uncle, Buried Once Already, Missed by Few, Fondly Avoided
                borrowed_moon; OVERSIZED=Nine-Stone CLINGY=High-Tide STUBBORN=Anchored; Not Returned, Badly Moored, Fasten Children, Paid for by Weight
                seventh_expedition; SHORT_TEMPERED=Untested STORMY=Weather-Beaten LIGHT_FINGERED=Lucky RESTLESS=Reckless; Volunteer, Against Advice, First to Try It, Overruled
                false_heaven; THIRSTY=Ever-Mending RELUCTANT=Unending OVERSIZED=Overgrown PLURAL=Budding; Forgiven Repeatedly, Kindly Ignored, Pending, Table for One
                empty_throne; ; Next in Line, Number Taken, Without Appointment, Waiting Since Spring
                ; ; Known Locally, Reported Twice, Not from Here, Avoided by the Post, Formerly Reasonable, Stood Too Close
                """.strip().lines().toList()) {
            String[] a = line.split(";");
            Map<Affix, String> touch = new EnumMap<>(Affix.class);
            for (String t : a[1].trim().split(" ")) if (!t.isEmpty()) touch.put(Affix.valueOf(t.split("=")[0]), t.split("=")[1]);
            if (touch.isEmpty()) for (Affix x : Affix.values()) if (x != Affix.LOADED) touch.put(x, x.adjective);
            PLACES.put(a[0].trim(), new Place(touch, Arrays.stream(a[2].split(",")).map(String::trim).toList()));
        }
    }

    private static Place place(WkMob mob) {
        return PLACES.getOrDefault(Worldkeepers.ns(mob.level()), PLACES.get(""));
    }

    private String called(Affix a) {
        return place(mob).touch.getOrDefault(a, a.adjective);
    }

    private static final Atk FIRE = Affix.atk("kind", "zone", "radius", 1.1, "power", .5, "ticks", 70, "every", 10, "color", "#ff7a20", "look", "minecraft:flame", "effect", "fire:2");
    private static final Atk LAST = Affix.atk("kind", "boom", "radius", 4, "power", 2, "color", "#ff4030");
    private static final int OPEN = 140;

    private final WkMob mob;
    final Set<Affix> affixes;
    final List<Atk> attacks;
    /** STUBBORN: ticks until the shield is back. LOADED: ticks until it is gone. */
    private int open, clock, left, blink;
    private Vec3 trail = Vec3.ZERO;

    private Elite(WkMob mob, Set<Affix> affixes) {
        this.mob = mob;
        this.affixes = affixes;
        List<Atk> all = new ArrayList<>(has(Affix.LOADED) ? List.of() : mob.def().attacks);
        for (Affix a : affixes) if (a.extra != null) all.add(a.extra);
        if (has(Affix.POPULAR)) all.add(Affix.atk("kind", "summon", "mob", mob.contentId(), "count", 2, "windup", 30, "cooldown", 260, "tell", "FRIENDS!", "color", "#f0d060"));
        attacks = List.copyOf(all);
    }

    static Elite roll(WkMob mob) {
        RandomSource random = mob.getRandom();
        List<Affix> pool = new ArrayList<>(place(mob).touch.keySet());
        if (mob.has("explodes") || mob.has("splits")) pool.removeAll(List.of(Affix.PLURAL, Affix.SHORT_TEMPERED));
        if (mob.has("reforms")) pool.remove(Affix.RELUCTANT);
        if (mob.has("steals")) pool.remove(Affix.LIGHT_FINGERED);
        if (mob.def().move.equals("still")) pool.removeAll(List.of(Affix.OVERHEATED, Affix.ELSEWHERE, Affix.LIGHT_FINGERED, Affix.STUBBORN));
        int n = random.nextFloat() < switch (mob.hard()) {
            case GENTLE -> 0;
            case FAIR -> .2f;
            case CRUEL -> .4f;
            case MERCILESS -> .7f;
        } ? 2 : 1;
        Set<Affix> mine = new LinkedHashSet<>();
        if (pool.isEmpty()) pool.add(Affix.RESTLESS);
        while (mine.size() < Math.min(n, pool.size())) mine.add(pool.get(random.nextInt(pool.size())));
        return new Elite(mob, mine);
    }

    static Elite only(WkMob mob, Affix affix) {
        return new Elite(mob, Set.of(affix));
    }

    static Elite load(WkMob mob, String names) {
        Set<Affix> all = new LinkedHashSet<>();
        for (Affix a : Affix.values()) if (List.of(names.split(",")).contains(a.name())) all.add(a);
        return new Elite(mob, all);
    }

    String save() {
        return String.join(",", affixes.stream().map(Enum::name).toList());
    }

    boolean has(Affix a) {
        return affixes.contains(a);
    }

    private Affix first() {
        return affixes.iterator().next();
    }

    double might() {
        return has(Affix.OVERSIZED) ? 1.45 : 1.2;
    }

    double stamina() {
        return has(Affix.LOADED) ? 2 : 2.4 * (has(Affix.OVERSIZED) ? 1.5 : 1) * (has(Affix.RESTLESS) || has(Affix.STUBBORN) ? .8 : 1);
    }

    /** Name, size, speed and outline. fresh: for the first time, not after loading. */
    void dress(boolean fresh) {
        mob.aura(first().color);
        mob.setGlowingTag(true);
        if (!fresh) return;
        RandomSource random = mob.getRandom();
        List<String> known = place(mob).known;
        String name = String.join(", ", affixes.stream().map(this::called).toList()) + " " + mob.def().name;
        if (affixes.size() == 1 && !has(Affix.LOADED) && random.nextInt(3) > 0) name += ", " + known.get(random.nextInt(known.size()));
        mob.setCustomName(Component.literal(name).withStyle(s -> s.withColor(first().color)));
        // A thief of treasure may leave like everybody else, a named one stays for a while.
        change(Attributes.SCALE, has(Affix.LOADED) ? -.15 : has(Affix.OVERSIZED) ? .9 : .3);
        change(Attributes.MOVEMENT_SPEED, has(Affix.LOADED) ? .45 : has(Affix.RESTLESS) ? .3 : has(Affix.OVERSIZED) ? -.2 : .08);
        mob.refreshDimensions();
        if (!mob.level().noCollision(mob)) change(Attributes.SCALE, 0);
    }

    private void change(net.minecraft.core.Holder<Attribute> what, double by) {
        var a = mob.getAttribute(what);
        if (a != null) a.addOrReplacePermanentModifier(new AttributeModifier(Worldkeepers.id("elite"), by, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    // --- what the affixes do ------------------------------------------------------------------------------------------

    private boolean shines() {
        return has(Affix.ARGUMENTATIVE) && mob.getTarget() != null && clock % 130 > 80;
    }

    private Vec3 mid() {
        return mob.position().add(0, mob.getBbHeight() * .5, 0);
    }

    void tick(ServerLevel level) {
        clock++;
        LivingEntity t = mob.getTarget();
        if (clock % 5 == 0) level.sendParticles(WkMob.dust(affixes.size() > 1 && clock % 10 == 0 ? affixes.stream().skip(1).findFirst().orElseThrow().color : first().color, 1.1f), mob.getRandomX(.8), mob.getRandomY(), mob.getRandomZ(.8), 1, 0, 0, 0, 0);
        if (clock % 10 == 0) greet(level);
        if (has(Affix.LOADED)) {
            run(level);
            return;
        }
        if (mob.state() == WkMob.State.DOWN || t == null) return;
        if (has(Affix.STUBBORN)) {
            if (open > 0 && --open == 0) Fx.popup(level, mob.getEyePosition(), "WHERE WERE WE", 0xA8B8D0, 1);
            if (open == 0 && clock % 4 == 0) {
                Vec3 d = Vec3.directionFromRotation(0, mob.yBodyRot + mob.getRandom().nextInt(160) - 80).scale(mob.getBbWidth() * .5 + .45);
                level.sendParticles(ParticleTypes.END_ROD, mob.getX() + d.x, mob.getRandomY(), mob.getZ() + d.z, 1, 0, 0, 0, 0);
            }
        }
        if (shines()) {
            if (clock % 130 == 81) {
                Fx.popup(level, mob.getEyePosition(), "SAY THAT AGAIN", 0xE8F4FF, 1.1f);
                Fx.sound(level, mid(), Sounds.get("sfx.shield_up"), 1, 1.4f);
            }
            if (clock % 3 == 0) Fx.sphere(level, ParticleTypes.END_ROD, mid(), mob.getBbHeight() * .6 + .3, 7);
        }
        if (has(Affix.OVERHEATED) && mob.onGround() && mob.position().distanceToSqr(trail) > 3.2) {
            if (trail != Vec3.ZERO) mob.striker.patch(FIRE, trail);
            trail = mob.position();
        }
        if (has(Affix.CHILLY) && clock % 10 == 0) {
            Fx.ring(level, ParticleTypes.SNOWFLAKE, mob.position().add(0, .3, 0), 4, 20);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, mob.getBoundingBox().inflate(4, 1.5, 4), mob::mayHit)) {
                e.setTicksFrozen(Math.min(e.getTicksFrozen() + 34, 220));
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 25, e.isFullyFrozen() ? 2 : 0, false, false), mob);
            }
        }
        if (has(Affix.DROWSY) && clock % 20 == 0) {
            Fx.ring(level, WkMob.dust(0x8C7AD8, 1.4f), mob.position().add(0, .3, 0), 5, 24);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, mob.getBoundingBox().inflate(5, 1.5, 5), mob::mayHit)) {
                e.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 50, 0, false, false), mob);
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 1, false, false), mob);
            }
        }
        if (blink > 0) blink--;
    }

    /** Tells whoever comes near who that is and how to deal with it, once. */
    private void greet(ServerLevel level) {
        for (ServerPlayer p : level.getPlayers(p -> !p.isSpectator() && p.distanceToSqr(mob) < 14 * 14 && p.hasLineOfSight(mob))) {
            if (!met.add(p.getUUID())) continue;
            var sub = Keeper.of(p).sub("elites");
            if (!sub.getBoolean("told")) {
                sub.putBoolean("told", true);
                p.sendSystemMessage(Component.literal("Some creatures stood too close to a blank place, or to a shock. It left them with more than their share. They drop more, too.").withStyle(s -> s.withColor(0xD8D4C8)));
            }
            Fx.sound(level, mob.position(), Sounds.get("sfx.elite"), 1, 1);
            String how = String.join(". ", affixes.stream().map(a -> Character.toUpperCase(a.how.charAt(0)) + a.how.substring(1)).toList());
            p.displayClientMessage(Component.empty().append(Objects.requireNonNull(mob.getCustomName())).append(Component.literal("  " + how + ".").withStyle(s -> s.withColor(0xD8D4C8))), true);
        }
    }

    private final Set<UUID> met = new HashSet<>();

    /** What is left of a hit. */
    float through(ServerLevel level, DamageSource source, float amount) {
        Entity by = source.getEntity();
        boolean open = mob.state() == WkMob.State.STUN || mob.state() == WkMob.State.OPEN;
        if (shines() && !open && by instanceof LivingEntity e) {
            mob.strike(e, .5);
            Fx.popup(level, mob.getEyePosition(), "SAME TO YOU", 0xE8F4FF, 1);
            return 0;
        }
        if (has(Affix.STUBBORN) && this.open == 0 && !source.is(DamageTypeTags.BYPASSES_ARMOR)) {
            Vec3 at = source.getSourcePosition();
            double side = at == null ? 0 : at.subtract(mob.position()).multiply(1, 0, 1).normalize().dot(Vec3.directionFromRotation(0, mob.yBodyRot));
            if (side > -.2 && !open) {
                if (clock % 4 == 0) Fx.popup(level, mob.getEyePosition(), "NOT CONVINCED", 0xA8B8D0, .9f);
                Fx.sound(level, mid(), Sounds.get("sfx.clang"), .8f, 1.2f);
                return amount * .1f;
            }
            this.open = OPEN;
            Fx.popup(level, mob.getEyePosition(), "FAIR POINT!", 0xFFE060, 1.4f);
            Fx.sound(level, mid(), Sounds.get("sfx.block_break"), 1, 1);
            Fx.sphere(level, ParticleTypes.END_ROD, mid(), 1, 24);
            return amount * 1.5f;
        }
        return amount;
    }

    void hurt(ServerLevel level, @Nullable Entity by) {
        if (has(Affix.LOADED) && by instanceof LivingEntity && left < 8) {
            left++;
            ItemStack s = stack(family(mob, "metal"), 1);
            if (!s.isEmpty()) toss(mob, s);
            Fx.popup(level, mob.getEyePosition(), List.of("CLINK", "MY COIN!", "HEY", "CAREFUL", "OOPS").get(level.random.nextInt(5)), 0xFFD030, .9f);
        }
        if (has(Affix.ELSEWHERE) && blink == 0 && by instanceof LivingEntity e && mob.state() == WkMob.State.NORMAL && mob.striker.now() == null) {
            blink = 60;
            Vec3 at = e.position().subtract(e.getLookAngle().multiply(1, 0, 1).normalize().scale(2 + mob.getBbWidth() / 2));
            if (!level.noCollision(mob, mob.getBoundingBox().move(at.subtract(mob.position())).deflate(.1)) || level.noCollision(mob, mob.getBoundingBox().move(at.subtract(mob.position())).move(0, -1.5, 0))) return;
            mob.striker.poofTo(at);
            mob.striker.pause(16);
            Fx.popup(level, mob.getEyePosition(), "BEHIND YOU", 0xB070FF, 1);
        }
    }

    void landed(ServerLevel level, LivingEntity t) {
        if (has(Affix.THIRSTY) && mob.getHealth() < mob.getMaxHealth()) {
            mob.heal(mob.getMaxHealth() * .14f);
            Fx.line(level, WkMob.dust(0xE03848, 1.2f), t.position().add(0, 1, 0), mid(), .3);
            Fx.popup(level, mob.getEyePosition(), "SLURP", 0xE03848, 1.1f);
        }
        if (has(Affix.LIGHT_FINGERED) && t instanceof ServerPlayer p) mob.steal(level, p);
    }

    void died(ServerLevel level) {
        if (has(Affix.PLURAL)) for (int i = 0; i < 3; i++) {
            WkMob m = MobSystem.create(level, mob.contentId(), mob.blockPosition());
            if (m == null) break;
            m.moveTo(mob.getX(), mob.getY(.3), mob.getZ(), level.random.nextFloat() * 360, 0);
            Objects.requireNonNull(m.getAttribute(Attributes.SCALE)).addPermanentModifier(new AttributeModifier(Worldkeepers.id("elite"), -.4, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            m.like(mob);
            m.tough *= .4;
            m.fierce *= .6;
            m.natural = m.minion = true;
            level.addFreshEntity(m);
            Fx.launch(m, new Vec3(Math.cos(i * 2.1) * .35, .4, Math.sin(i * 2.1) * .35));
            m.setTarget(mob.getTarget());
        }
        if (has(Affix.SHORT_TEMPERED)) {
            Vec3 at = mob.position();
            Danger.ring(level, at, 4, 30, LAST.color);
            Fx.popup(level, at.add(0, 1.6, 0), "AND ANOTHER THING", 0xFF4030, 1.4f);
            Fx.sound(level, at, Sounds.get("sfx.charge"), 1.2f, 1.2f);
            Sched.in(30, () -> mob.striker.last(LAST, at, 4));
        }
        if (has(Affix.LOADED)) {
            shower(mob, 7, 2);
            Fx.popup(level, mid().add(0, .8, 0), "JACKPOT!", 0xFFD030, 2.4f);
        } else {
            shower(mob, 3, 1.5);
            Fx.popup(level, mid().add(0, .6, 0), "WELL, THAT'S THAT", first().color, 1.2f);
        }
        ServerPlayer by = mob.getLastHurtByMob() instanceof ServerPlayer p ? p : mob.getKillCredit() instanceof ServerPlayer p ? p : null;
        if (by != null && !mob.guest && !mob.minion && (has(Affix.LOADED) || affixes.size() > 1 || level.random.nextFloat() < .35f * mob.hard().loot)) toss(mob, dev.worldkeepers.combat.Quirks.find(by, Worldkeepers.ns(level), mob.def().act, 0));
        Fx.sound(level, mid(), Sounds.get("sfx.burst"), 1, 1.3f);
        Fx.sphere(level, ParticleTypes.FIREWORK, mid(), .6, 30);
    }

    void slain(ServerPlayer p) {
        var sub = Keeper.of(p).sub("elites");
        String what = has(Affix.LOADED) ? "thieves" : "slain";
        sub.putInt(what, sub.getInt(what) + 1);
        Keeper.of(p).sync();
        Hooks.signal(p, has(Affix.LOADED) ? "thief" : "elite");
        if (!has(Affix.LOADED)) for (Affix a : affixes) Hooks.signal(p, "elite:" + a.name().toLowerCase(Locale.ROOT));
    }

    // --- the treasure thief -------------------------------------------------------------------------------------------

    private void run(ServerLevel level) {
        ServerPlayer near = level.getPlayers(p -> !p.isSpectator() && !p.isCreative() && p.distanceToSqr(mob) < 13 * 13 && p.hasLineOfSight(mob)).stream().min(Comparator.comparingDouble(mob::distanceToSqr)).orElse(null);
        if (near != null) {
            mob.setTarget(null);
            if (open == 0) {
                open = 1;
                Fx.popup(level, mob.getEyePosition(), "UH-OH", 0xFFD030, 1.4f);
            }
            mob.mind.flee(near, 30);
        }
        if (open == 0) return;
        open++;
        if (clock % 3 == 0) level.sendParticles(ParticleTypes.WAX_ON, mob.getX(), mob.getY(.4), mob.getZ(), 2, .3, .3, .3, 1);
        if (open % 20 == 0) Fx.sound(level, mob.position(), Sounds.get("sfx.coin"), .8f, .9f + level.random.nextFloat() * .3f);
        if (open < 20 * 32) return;
        Fx.popup(level, mob.getEyePosition(), "PLEASURE DOING BUSINESS", 0xFFD030, 1.2f);
        mob.sit(6);
    }

    // --- what it leaves -----------------------------------------------------------------------------------------------

    /** Material of the weapons of the world it stands in. key: metal, boss or puzzle. */
    static String family(WkMob mob, String key) {
        for (String ns : List.of(Worldkeepers.ns(mob.level()), mob.def().ns)) for (JsonObject f : Content.objects(Content.file(ns), "families")) {
            String id = Content.str(f, key, "");
            if (!id.isEmpty()) return id;
        }
        return "";
    }

    static ItemStack stack(String id, int n) {
        return id.isEmpty() ? ItemStack.EMPTY : MobDef.stack(new com.google.gson.JsonPrimitive(id + "*" + n), RandomSource.create());
    }

    static void toss(WkMob mob, ItemStack s) {
        ItemEntity e = mob.spawnAtLocation(s, mob.getBbHeight() * .6f);
        if (e != null) e.setDeltaMovement((mob.getRandom().nextDouble() - .5) * .35, .3 + mob.getRandom().nextDouble() * .25, (mob.getRandom().nextDouble() - .5) * .35);
    }

    /** Its own drops several times over, metal for sure and with luck something rarer. */
    private static void shower(WkMob mob, int rolls, double rich) {
        if (mob.guest || mob.minion) return;
        double luck = mob.hard().loot * rich;
        RandomSource random = mob.getRandom();
        for (int i = 0; i < rolls; i++) for (var e : Content.list(mob.json(), "drops")) {
            ItemStack s = MobDef.stack(e, random, luck);
            if (!s.isEmpty()) toss(mob, s);
        }
        for (int i = 0; i < rolls; i++) toss(mob, stack(family(mob, "metal"), 1 + (int) (random.nextInt(2) * luck)));
        if (random.nextDouble() < .1 * luck) toss(mob, stack(family(mob, "boss"), 1));
        if (random.nextDouble() < .08 * luck) toss(mob, stack(family(mob, "puzzle"), 1));
        List<JsonObject> rings = Content.objects(Content.file(Worldkeepers.ns(mob.level())), "accessories");
        if (!rings.isEmpty() && random.nextDouble() < .06 * luck) toss(mob, stack(Content.str(rings.get(random.nextInt(rings.size())), "id", ""), 1));
    }
}
