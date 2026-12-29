package dev.worldkeepers.enchanting;

import dev.worldkeepers.combat.*;
import dev.worldkeepers.core.Fx;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Sched;
import dev.worldkeepers.mob.WkMob;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.*;
import java.util.function.Consumer;

/** What enchantments do in our own fighting, with our numbers and only to enemies. The data of NeoEnchant+ does the same for the game's own weapons, and all that is not fighting. */
public final class Hits {
    private static final float EACH = .04f, AGAINST = .1f;
    private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final List<String> DAMAGE = List.of("Sharpness", "Density", "Power", "Spell Power");
    /** While an enchantment does damage, no enchantment answers to it. */
    private static boolean busy;
    private static final Map<LivingEntity, Map<String, Long>> NEXT = new WeakHashMap<>();
    /** Where somebody with a Void Catcher stood last, and until when they float back there. */
    private static final Map<UUID, Ground> GROUND = new HashMap<>();
    private static final Map<UUID, Long> FLOATS = new HashMap<>();

    private record Ground(Level level, Vec3 at) {}

    private Hits() {}

    static void init() {
        CombatSystem.LISTENERS.add(new CombatSystem.Listener() {
            @Override
            public void shot(ServerPlayer p, ItemStack weapon, Shot shot, boolean full) {
                fly(weapon, shot);
                if (weapon.getItem() instanceof Weapon w && w.type == Type.CROSSBOW) bolts(p, weapon, shot);
            }

            @Override
            public void slammed(ServerPlayer p, Vec3 at, float radius) {
                slam(p, p.getMainHandItem(), at);
            }

            @Override
            public void landed(ServerPlayer p, LivingEntity target, ItemStack weapon, float damage, boolean heavy) {
                if (heavy && weapon.getItem() instanceof Weapon w && w.type == Type.FLAIL) slam(p, weapon, target.position());
            }

            @Override
            public void swung(ServerPlayer p, ItemStack weapon, int step, boolean heavy) {
                if (weapon.getItem() instanceof Weapon w && w.type == Type.FLAIL) rocket(p, weapon);
                if (on(weapon, "Frost Spear") > 0) ice(p, p.getEyePosition().add(p.getLookAngle().scale(3)), 1 + on(weapon, "Frost Spear"));
            }

            @Override
            public void helper(ServerPlayer p, Helper helper) {
                called(p.getMainHandItem(), helper);
            }
        });
        CombatSystem.MORE.add(p -> on(p.getItemBySlot(EquipmentSlot.HEAD), "Fury") > 0 ? List.of(FURY) : List.of());
        CombatSystem.MORE.add(p -> thorny(p).isEmpty() ? List.of() : List.of(THORNS));
        ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(Hits::tick));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            GROUND.clear();
            FLOATS.clear();
        });
    }

    private static int on(ItemStack s, String name) {
        return s.isEnchanted() ? Enchanting.level(s, name) : 0;
    }

    /** One of Minecraft's own that is not in the plan's list. Which ones do something here stands in design/enchants.py, MINECRAFT. */
    private static int mc(ItemStack s, String id) {
        return s.isEnchanted() ? Enchants.level(s, ResourceLocation.withDefaultNamespace(id)) : 0;
    }

    /** The levels of Thorns on what is worn. */
    private static List<Integer> thorny(ServerPlayer p) {
        List<Integer> out = new ArrayList<>();
        for (EquipmentSlot slot : ARMOR) if (mc(p.getItemBySlot(slot), "thorns") > 0) out.add(mc(p.getItemBySlot(slot), "thorns"));
        return out;
    }

    /** As in Minecraft: every piece has its own chance, 15% for each level. The game's own mobs meet the game's own Thorns. */
    private static final Hooks.Effect THORNS = new Hooks.Effect() {
        @Override
        public float hurt(ServerPlayer p, DamageSource source, float damage) {
            if (!(source.getEntity() instanceof WkMob by)) return damage;
            long n = thorny(p).stream().filter(level -> p.getRandom().nextFloat() < .15f * level).count();
            if (n > 0) Blows.later(p, 1, now -> {
                if (by.isAlive()) quietly(() -> Blows.spell(now, by, Blows.power(now.getMainHandItem()) * .5f * n));
            });
            return damage;
        }
    };

    private static final Hooks.Effect FURY = new Hooks.Effect() {
        private int level(ServerPlayer p) {
            return on(p.getItemBySlot(EquipmentSlot.HEAD), "Fury");
        }

        @Override
        public float hit(ServerPlayer p, LivingEntity target, float damage) {
            return damage * (1.01f + .065f * level(p));
        }

        @Override
        public float hurt(ServerPlayer p, DamageSource source, float damage) {
            return damage * (1.025f + .075f * level(p));
        }
    };

    /** False as long as this has happened to that one too lately. */
    private static boolean due(LivingEntity t, String what, int ticks) {
        long now = t.level().getGameTime();
        Map<String, Long> next = NEXT.computeIfAbsent(t, k -> new HashMap<>());
        long at = next.getOrDefault(what, 0L);
        // After a change of worlds the clock may be another one.
        if (now < at && at - now <= ticks) return false;
        next.put(what, now + ticks);
        return true;
    }

    private static void quietly(Runnable run) {
        busy = true;
        try {
            run.run();
        } finally {
            busy = false;
        }
    }

    // ---- every hit, called by Strike

    public static float before(ServerPlayer p, LivingEntity t, ItemStack s, float damage) {
        if (busy || !s.isEnchanted()) return damage;
        for (String name : DAMAGE) damage *= 1 + EACH * on(s, name);
        if (t.getType().is(EntityTypeTags.SENSITIVE_TO_SMITE)) damage *= 1 + AGAINST * mc(s, "smite");
        if (t.getType().is(EntityTypeTags.SENSITIVE_TO_BANE_OF_ARTHROPODS)) damage *= 1 + AGAINST * mc(s, "bane_of_arthropods");
        if (t.getType().is(EntityTypeTags.SENSITIVE_TO_IMPALING)) damage *= 1 + AGAINST * mc(s, "impaling");
        int wide = mc(s, "sweeping_edge");
        if (wide > 0 && beside(p, t)) damage *= 1 + .1f * wide;
        int xp = on(s, "Experience Strike");
        if (xp > 0 && p.experienceLevel >= 5) {
            damage *= 1 + .06f * xp;
            if (due(p, "xp", 4)) p.giveExperiencePoints(-3);
        }
        if (p.getRandom().nextFloat() < .04f * on(s, "Sharp Eye")) {
            damage *= 1.5f;
            Blows.puff(p, Blows.top(t), ParticleTypes.ENCHANTED_HIT, 10, .2, .3);
        }
        return damage;
    }

    /** Whether somebody else was hit first in this moment. */
    private static boolean beside(ServerPlayer p, LivingEntity t) {
        long[] first = Blows.keep(p, "sweep", () -> new long[]{-1, 0});
        long now = p.level().getGameTime();
        if (first[0] == now) return first[1] != t.getId();
        first[0] = now;
        first[1] = t.getId();
        return false;
    }

    /** What a hard front lets through of a blow from there. */
    public static float front(DamageSource source, float plain) {
        ItemStack s = source.getWeaponItem();
        return s == null ? plain : 1 - (1 - plain) * (1 - .15f * mc(s, "breach"));
    }

    public static void after(ServerPlayer p, LivingEntity t, ItemStack s, boolean shot) {
        if (busy || !s.isEnchanted() || !t.isAlive() || !due(t, "hit by " + p.getId(), 1)) return;
        int fire = on(s, "Fire Aspect");
        if (fire > 0) burn(p, t, s, fire, 4 * fire);
        if (shot && on(s, "Flame") > 0) burn(p, t, s, 1, 5);
        poison(p, t, s);
        steal(p, s);
        int push = mc(s, shot ? "punch" : "knockback");
        if (push > 0 && (!Blows.huge(t, p) || due(t, "push", 60))) Blows.push(t, away(p, p.position(), t).scale(.4 * push).add(0, .1, 0));
        if (t.getType().is(EntityTypeTags.SENSITIVE_TO_BANE_OF_ARTHROPODS) && mc(s, "bane_of_arthropods") > 0) slow(p, t, Math.min(3, mc(s, "bane_of_arthropods")));
        if (mc(s, "channeling") > 0 && p.level().isThundering() && p.level().canSeeSky(t.blockPosition()) && due(p, "bolt", 20)) lightning(p, t.position(), Blows.power(s) * .5f);
        int frost = on(s, "Frost Spear");
        if (frost > 0) slow(p, t, frost);
        if (shot && on(s, "Freezing Shot") > 0) slow(p, t, 1);
        if (on(s, "Blinding Hit") > 0 && Blows.count(p, "blinding", 2) == 2 && due(t, "blind", Blows.huge(t, p) ? 200 : 60)) {
            Blows.effect(t, MobEffects.BLINDNESS, 40, 0);
            Blows.stun(t, 20);
            Blows.puff(p, Blows.top(t), ParticleTypes.SQUID_INK, 8, .2, .02);
        }
    }

    /** A little more every second, for four seconds. Never twice at once. */
    private static void wound(ServerPlayer p, LivingEntity t, String what, float each, ParticleOptions look) {
        if (due(t, what, 80)) Blows.repeat(p, 4, 20, (now, i) -> {
            if (i == 0 || !t.isAlive() || t.level() != now.level()) return;
            Blows.puff(now, t.getBoundingBox().getCenter(), look, 6, .3, .02);
            quietly(() -> Blows.spell(now, t, each));
        });
    }

    private static void burn(ServerPlayer p, LivingEntity t, ItemStack s, int level, int seconds) {
        if (t.fireImmune()) return;
        t.igniteForSeconds(seconds);
        wound(p, t, "fire", Blows.power(s) * EACH * level, ParticleTypes.FLAME);
    }

    private static void poison(ServerPlayer p, LivingEntity t, ItemStack s) {
        int level = on(s, "Poison");
        if (level > 0) wound(p, t, "poison", Blows.power(s) * EACH * level, ParticleTypes.ITEM_SLIME);
    }

    /** With somebody very big around, Reserve lets only a little of it through, as with all healing. */
    private static void steal(ServerPlayer p, ItemStack s) {
        int level = on(s, "Life Steal");
        if (level == 0 || p.getRandom().nextFloat() >= .1f * level || !due(p, "steal", 10)) return;
        p.heal(p.getMaxHealth() * .05f);
        Blows.puff(p, p.position().add(0, 1.4, 0), ParticleTypes.HEART, 2, .3, 0);
    }

    /** Whoever is very big gets slow for two seconds out of ten. */
    private static void slow(ServerPlayer p, LivingEntity t, int level) {
        boolean huge = Blows.huge(t, p);
        if (!due(t, "slow", huge ? 200 : 20)) return;
        Blows.effect(t, MobEffects.MOVEMENT_SLOWDOWN, 40 + (huge ? 0 : 20 * level), huge ? 0 : Math.min(level, 3));
        Blows.puff(p, t.getBoundingBox().getCenter(), ParticleTypes.SNOWFLAKE, 10, .3, .02);
    }

    // ---- helpers

    private static void called(ItemStack s, Helper h) {
        if (!s.isEnchanted()) return;
        h.power *= 1 + EACH * on(s, "Strong Helpers");
        int tough = on(s, "Tough Helpers");
        if (tough > 0) {
            var health = h.getAttribute(Attributes.MAX_HEALTH);
            health.setBaseValue(health.getBaseValue() * (1 + tough / 3.));
            h.setHealth(h.getMaxHealth());
        }
        if (on(s, "Poison") == 0 && on(s, "Life Steal") == 0) return;
        ItemStack with = s.copy();
        var hit = h.onHit;
        h.onHit = (who, t) -> {
            hit.accept(who, t);
            ServerPlayer p = who.owner();
            if (p == null || busy) return;
            poison(p, t, with);
            steal(p, with);
        };
    }

    /** How many helpers more than usual one may have with this in the hand. */
    public static int helpers(ItemStack s) {
        return on(s, "One More Helper");
    }

    // ---- the big spell

    /** Share of the usual time until it is ready. */
    public static float ready(ItemStack s) {
        return 1 - .1f * on(s, "Quick Cast");
    }

    /** Blocks it reaches farther. */
    public static double wider(ServerPlayer p) {
        ItemStack s = p.getMainHandItem();
        return .5 * on(s, "Bigger Burst");
    }

    /** Now and then it happens a second time. */
    public static void again(ServerPlayer p, ItemStack s, Consumer<ServerPlayer> cast) {
        if (p.getRandom().nextFloat() < .15f * on(s, "Second Spell")) Blows.later(p, 8, now -> {
            Blows.say(now, now.getEyePosition().add(now.getLookAngle().scale(2)), "AGAIN!", 0xC8A0FF, .9f);
            cast.accept(now);
        });
    }

    // ---- shots

    /** Everything that flies out of an enchanted weapon passes here before it does. */
    public static void fly(ItemStack s, Shot b) {
        if (!s.isEnchanted()) return;
        if (on(s, "Straight Shot") > 0) b.gravity(0);
        if (on(s, "Flame") > 0) b.setRemainingFireTicks(200);
        int boom = on(s, "Exploding Shot"), loud = on(s, "Boom Shot"), wind = on(s, "Wind Shot"), storm = on(s, "Lightning Shot"), frost = on(s, "Freezing Shot"), back = on(s, "Returning Knives");
        if (boom + loud + wind + storm + frost + back > 0) {
            var end = b.onEnd;
            b.onEnd = (x, at) -> {
                end.accept(x, at);
                ServerPlayer p = x.owner();
                if (p == null) return;
                if (boom > 0) area(p, x, at, 1 + .5 * boom, .1f * boom, ParticleTypes.EXPLOSION, SoundEvents.GENERIC_EXPLODE.value());
                if (loud > 0) area(p, x, at, 2 + loud, .1f * loud, ParticleTypes.SONIC_BOOM, SoundEvents.WARDEN_SONIC_BOOM);
                if (wind > 0) {
                    Blows.puff(p, at, ParticleTypes.GUST, 1, 0, 0);
                    for (LivingEntity e : Blows.around(p, at, 3)) if (!Blows.huge(e, p) || due(e, "wind", 60)) Blows.push(e, away(p, at, e).scale(.4 + .3 * wind).add(0, .25, 0));
                }
                if (frost > 0) {
                    ice(p, at, 2);
                    Blows.puff(p, at, ParticleTypes.SNOWFLAKE, 16, .8, .02);
                    for (LivingEntity e : Blows.around(p, at, 2)) slow(p, e, 1);
                }
                ServerLevel level = p.serverLevel();
                if (storm > 0 && level.canSeeSky(BlockPos.containing(at).above()) && (level.isThundering() || p.getRandom().nextFloat() < .2f) && due(p, "bolt", 20)) lightning(p, at, x.damage * .5f);
                if (back > 0) returning(p, x, at, .4f + .1f * back);
            };
        }
        int walls = on(s, "Bouncing Shot");
        if (walls > 0) bounce(b, walls);
    }

    /** Share of the usual time to draw a crossbow. */
    public static float draw(ItemStack s) {
        return 1 - .2f * mc(s, "quick_charge");
    }

    /** What only a crossbow can take. */
    private static void bolts(ServerPlayer p, ItemStack s, Shot b) {
        b.pierce += mc(s, "piercing");
        if (mc(s, "multishot") == 0) return;
        List<Shot> all = new ArrayList<>(List.of(b));
        var hit = b.onHit;
        for (int side : new int[]{-1, 1}) {
            Shot c = copy(p, b, b.position());
            c.pierce = b.pierce;
            c.life = b.life;
            c.onTick = b.onTick;
            c.onEnd = b.onEnd;
            // ponytail: gravity of a shot cannot be read, a crossbow's is this
            c.gravity(on(s, "Straight Shot") > 0 ? 0 : .008f);
            c.fly(b.getDeltaMovement().yRot((float) Math.toRadians(10 * side)));
            all.add(c);
            p.level().addFreshEntity(c);
        }
        // Whoever takes one of the three is safe from the others, or a big one close by would take three times the damage.
        for (Shot x : all) x.onHit = (now, e) -> {
            hit.accept(now, e);
            all.forEach(o -> o.seen.add(e));
        };
    }

    private static Vec3 away(ServerPlayer p, Vec3 at, LivingEntity e) {
        Vec3 d = e.position().subtract(at).multiply(1, 0, 1);
        return d.lengthSqr() < .05 ? p.getLookAngle().multiply(1, 0, 1).normalize() : d.normalize();
    }

    /** Everyone around but whoever the shot itself has hit. */
    private static void area(ServerPlayer p, Shot b, Vec3 at, double r, float share, ParticleOptions look, net.minecraft.sounds.SoundEvent sound) {
        Blows.puff(p, at, look, 1, 0, 0);
        if (due(p, sound.getLocation().getPath(), 4)) Fx.sound(p.level(), at, sound, .5f, 1.3f);
        quietly(() -> Blows.around(p, at, r).forEach(e -> {
            if (!b.seen.contains(e)) Blows.spell(p, e, b.damage * share);
        }));
    }

    private static void lightning(ServerPlayer p, Vec3 at, float damage) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(p.level());
        if (bolt == null) return;
        bolt.moveTo(at);
        // Only the picture: the real one burns houses and friends.
        bolt.setVisualOnly(true);
        p.level().addFreshEntity(bolt);
        quietly(() -> Blows.around(p, at, 2.5).forEach(e -> Blows.spell(p, e, damage)));
    }

    private static Shot copy(ServerPlayer p, Shot of, Vec3 at) {
        Shot b = new Shot(p, of.look(), of.color(), of.size());
        b.setPos(at);
        b.item(of.item());
        b.weapon = of.weapon;
        b.kind = of.kind;
        b.damage = of.damage;
        b.real = of.real;
        b.heavy = of.heavy;
        return b;
    }

    /** A thrown knife flies back to the hand and hits once more on its way. */
    private static void returning(ServerPlayer p, Shot of, Vec3 at, float share) {
        Shot b = copy(p, of, at);
        b.damage *= share;
        b.real = false;
        b.homing = p;
        b.life = 40;
        b.ghost = true;
        b.pierce = 9;
        b.onTick = x -> {
            if (x.distanceTo(p) < 2) x.discard();
        };
        b.shoot(p.getEyePosition().subtract(at), 1.4f);
        p.level().addFreshEntity(b);
    }

    private static void bounce(Shot b, int left) {
        var end = b.onEnd;
        b.onEnd = (x, at) -> {
            ServerPlayer p = x.owner();
            Vec3 v = x.getDeltaMovement();
            // A wall is a tenth of a block ahead. If there is none, it ended in somebody or in the air.
            BlockHitResult wall = left > 0 && p != null ? x.level().clip(new ClipContext(at, at.add(v.normalize().scale(.25)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, x)) : null;
            if (wall == null || wall.getType() == HitResult.Type.MISS) {
                end.accept(x, at);
                return;
            }
            Vec3 face = Vec3.atLowerCornerOf(wall.getDirection().getNormal());
            Shot next = copy(p, x, at.add(face.scale(.15)));
            next.pierce = x.pierce;
            next.life = 50;
            next.onHit = x.onHit;
            next.onTick = x.onTick;
            next.onEnd = end;
            // ponytail: gravity of a shot cannot be read, a bow's is about this
            next.gravity(on(x.weapon, "Straight Shot") > 0 ? 0 : .03f);
            next.fly(v.subtract(face.scale(2 * v.dot(face))).scale(.85));
            bounce(next, left - 1);
            x.stay = 0;
            p.level().addFreshEntity(next);
            Blows.puff(p, at, ParticleTypes.CRIT, 6, .1, .1);
        };
    }

    // ---- slams

    private static void slam(ServerPlayer p, ItemStack s, Vec3 at) {
        if (!s.isEnchanted() || !(s.getItem() instanceof Weapon w)) return;
        float power = Blows.power(s) * w.type.power;
        if (on(s, "Shock Wave") > 0 && p.isShiftKeyDown() && due(p, "wave", 60)) wave(p, at, power * .5f);
        int bolt = on(s, "Lightning Slam");
        if (bolt > 0 && p.getRandom().nextFloat() < .25f * bolt && due(p, "bolt", 20)) lightning(p, at, power * .4f);
        if (w.type == Type.HAMMER) rocket(p, s);
        int wind = mc(s, "wind_burst");
        if (wind == 0 || p.fallDistance < 1.5f || p.onGround() || Blows.around(p, at, 3).isEmpty() || !due(p, "wind burst", 10)) return;
        up(p, .8 + .3 * wind);
    }

    private static void up(ServerPlayer p, double speed) {
        Blows.fling(p, new Vec3(0, speed, 0), true);
        Blows.puff(p, p.position(), ParticleTypes.GUST_EMITTER_SMALL, 1, 0, 0);
        Fx.sound(p.level(), p.position(), SoundEvents.WIND_CHARGE_BURST.value(), .8f, 1);
    }

    /** Only when one looks at the ground, or every slam would throw one off. */
    private static void rocket(ServerPlayer p, ItemStack s) {
        int level = on(s, "Rocket Slam");
        if (level > 0 && p.getXRot() >= 50 && p.onGround()) up(p, .6 + .25 * level);
    }

    private static void wave(ServerPlayer p, Vec3 from, float damage) {
        Vec3 dir = p.getLookAngle().multiply(1, 0, 1).normalize();
        Set<LivingEntity> hit = new HashSet<>();
        Blows.repeat(p, 9, 2, (now, i) -> {
            Vec3 at = Blows.ground(now, from.add(dir.scale(1.2 * (i + 1))).add(0, 1, 0));
            BlockState ground = now.level().getBlockState(BlockPos.containing(at).below());
            if (!ground.isAir()) now.serverLevel().sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), at.x, at.y + .3, at.z, 24, .6, .3, .6, .2);
            quietly(() -> Blows.around(now, at, 1.6).forEach(e -> {
                if (hit.add(e) && Blows.hurt(now, e, damage)) Blows.push(e, new Vec3(0, .45, 0));
            }));
        });
        Fx.sound(p.level(), from, SoundEvents.MACE_SMASH_GROUND_HEAVY, 1, .7f);
    }

    // ---- armor

    /** Protection against one kind of damage counts on our armor twice as much as our Protection, as in Minecraft: 2% for each level and piece. The game has added 8%. */
    public static float protection(LivingEntity who, DamageSource source, float points) {
        for (EquipmentSlot slot : ARMOR) {
            ItemStack s = who.getItemBySlot(slot);
            if (!(s.getItem() instanceof Armour.Piece)) continue;
            int levels = source.is(DamageTypeTags.IS_EXPLOSION) ? mc(s, "blast_protection") : 0;
            if (source.is(DamageTypeTags.IS_FIRE)) levels += mc(s, "fire_protection");
            if (source.is(DamageTypeTags.IS_PROJECTILE)) levels += mc(s, "projectile_protection");
            points -= 1.5f * levels;
        }
        return points;
    }

    // ---- ground and body

    /** Still water becomes ice that melts by itself. */
    private static void ice(ServerPlayer p, Vec3 at, int r) {
        ServerLevel level = p.serverLevel();
        BlockPos mid = BlockPos.containing(at);
        for (BlockPos c : BlockPos.betweenClosed(mid.offset(-r, -2, -r), mid.offset(r, 1, r))) {
            if (c.distSqr(mid) > r * r + 2 || !level.getBlockState(c).is(Blocks.WATER) || !level.getFluidState(c).isSource() || !level.getBlockState(c.above()).isAir() || !level.mayInteract(p, c)) continue;
            level.setBlockAndUpdate(c, Blocks.FROSTED_ICE.defaultBlockState());
            level.scheduleTick(c.immutable(), Blocks.FROSTED_ICE, 60 + level.random.nextInt(60));
        }
    }

    private static void tick(ServerPlayer p) {
        if (!p.isAlive() || p.isSpectator()) return;
        int lava = p.tickCount % 3 == 0 ? on(p.getItemBySlot(EquipmentSlot.FEET), "Lava Walker") : 0;
        if (lava > 0 && p.onGround()) slag(p, 1 + lava);
        if (on(p.getItemBySlot(EquipmentSlot.HEAD), "Void Catcher") > 0) catches(p);
    }

    /** Lava under the feet is firm for five seconds. */
    private static void slag(ServerPlayer p, int r) {
        ServerLevel level = p.serverLevel();
        BlockPos under = p.blockPosition().below();
        for (BlockPos c : BlockPos.betweenClosed(under.offset(-r, 0, -r), under.offset(r, 0, r))) {
            if (c.distSqr(under) > r * r + 1 || !level.getBlockState(c).is(Blocks.LAVA) || !level.getFluidState(c).isSource() || !level.getBlockState(c.above()).isAir() || !level.mayInteract(p, c)) continue;
            BlockPos at = c.immutable();
            level.setBlockAndUpdate(at, Blocks.MAGMA_BLOCK.defaultBlockState());
            melt(level, at);
        }
    }

    private static void melt(ServerLevel level, BlockPos at) {
        Sched.undo(100, () -> {
            if (!level.getBlockState(at).is(Blocks.MAGMA_BLOCK)) return;
            if (level.getEntitiesOfClass(ServerPlayer.class, new net.minecraft.world.phys.AABB(at.above())).isEmpty()) level.setBlockAndUpdate(at, Blocks.LAVA.defaultBlockState());
            else melt(level, at);
        });
    }

    /** Whoever falls off an island floats back to where they stood. Once a minute. */
    private static void catches(ServerPlayer p) {
        UUID id = p.getUUID();
        long now = p.server.overworld().getGameTime();
        Ground last = GROUND.get(id);
        if (p.onGround()) {
            GROUND.put(id, new Ground(p.level(), p.position()));
            FLOATS.computeIfPresent(id, (k, until) -> Math.min(until, now));
            return;
        }
        if (last == null || last.level != p.level() || last.at.distanceTo(p.position()) > 200) return;
        Vec3 home = last.at;
        long until = FLOATS.getOrDefault(id, -9999L);
        if (now < until) {
            Vec3 d = home.add(0, 1, 0).subtract(p.position());
            Fx.launch(p, d.y > 0 ? new Vec3(0, Math.min(1.1, .3 + d.y * .2), 0) : new Vec3(d.x, 0, d.z).lengthSqr() < 1 ? new Vec3(0, -.1, 0) : new Vec3(d.x, 0, d.z).normalize().scale(.5));
            p.fallDistance = 0;
            Blows.puff(p, p.position(), ParticleTypes.CLOUD, 2, .2, .01);
            return;
        }
        boolean nothing = p.level().getHeight(Heightmap.Types.MOTION_BLOCKING, p.getBlockX(), p.getBlockZ()) <= p.level().getMinBuildHeight();
        if (!nothing || p.isFallFlying() || p.getAbilities().flying || p.getY() > home.y - 14 || p.getDeltaMovement().y > -.6 || now - until < 1200) return;
        FLOATS.put(id, now + 240);
        Fx.sound(p.level(), p.position(), SoundEvents.TOTEM_USE, .5f, 1.4f);
    }

    /** Auto Smelt: what an ore drops comes out melted. */
    public static List<ItemStack> smelt(BlockState state, ServerLevel level, ItemStack tool, List<ItemStack> drops) {
        if (on(tool, "Auto Smelt") == 0 || !state.is(ConventionalBlockTags.ORES) && !BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath().endsWith("_ore")) return drops;
        List<ItemStack> out = new ArrayList<>();
        for (ItemStack s : drops) {
            SingleRecipeInput in = new SingleRecipeInput(s);
            ItemStack done = level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, in, level).map(r -> r.value().assemble(in, level.registryAccess())).orElse(ItemStack.EMPTY);
            out.add(done.isEmpty() ? s : done.copyWithCount(s.getCount() * done.getCount()));
        }
        return out;
    }
}
