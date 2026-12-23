package dev.worldkeepers.pantry;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.block.WkItem;
import dev.worldkeepers.combat.*;
import dev.worldkeepers.core.*;
import dev.worldkeepers.ui.Feats;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec3;

import java.util.*;

import static dev.worldkeepers.pantry.PantrySystem.*;
import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.*;
import static net.minecraft.world.entity.ai.attributes.Attributes.*;

/** Every world has one dish that changes how one plays for four minutes, and every other dish has the small gift of its family. */
public final class Foods {
    private static final int LONG = 4800;
    /** Dish to what it says when it starts. */
    private static final Map<String, String> MEALS = new LinkedHashMap<>();
    /** What somebody is chewing, and how often they had eaten it before. */
    private static final Map<UUID, Map.Entry<Item, Integer>> CHEWS = new HashMap<>();
    /** Small gifts: how many are left, or until when. */
    private static final Map<UUID, Map<String, Long>> GIFTS = new HashMap<>();
    /** Speed so far, and where the last look found the player. */
    private static final Map<UUID, double[]> WALK = new HashMap<>();
    private static final Map<UUID, Double> FELL = new HashMap<>();

    private Foods() {}

    static void init() {
        Object[] m = {"long_lunch", "LUNCH BREAK!", "hour_sandwich", "TASTES OF LATER", "builders_lunch", "RIGHT THEN!", "volcano_curry", "HOT! HOT! HOT!", "road_dumplings", "OFF WE GO!", "pillow_pancakes", "BOING?", "marrow_roast", "TO THE BONE!", "moon_mousse", "LIGHT AS A...", "iron_ration", "CLANK.", "breath_sponge", "AAAH...", "banquet", "ALL OF IT!"};
        for (int i = 0; i < m.length; i += 2) MEALS.put((String) m[i], (String) m[i + 1]);
        // Four minutes of something new are worth it on a full stomach, too.
        DefaultItemComponentEvents.MODIFY.register(c -> MEALS.keySet().forEach(k -> {
            Item i = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("pantry", k));
            FoodProperties f = i.components().get(DataComponents.FOOD);
            if (f != null) c.modify(i, b -> b.set(DataComponents.FOOD, new FoodProperties(f.nutrition(), f.saturation(), true, f.eatSeconds(), f.usingConvertsTo(), f.effects())));
        }));
        CombatSystem.MORE.add(p -> List.of(EFFECT));
        ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(Foods::tick));
        ServerPlayConnectionEvents.JOIN.register((h, sender, server) -> Sched.in(5, () -> resume(h.player)));
        ServerPlayerEvents.AFTER_RESPAWN.register((old, now, alive) -> Sched.in(2, () -> resume(now)));
        ServerLivingEntityEvents.AFTER_DEATH.register((e, source) -> {
            if (!(source.getEntity() instanceof ServerPlayer p) || !is(p, "marrow_roast") || p == e) return;
            p.heal(2);
            p.setAbsorptionAmount(0);
            int bones = Math.min(4, amplifier(p) + 1);
            p.removeEffect(MobEffects.ABSORPTION);
            p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 1200, bones, false, false));
            word(p.serverLevel(), top(p), "+ BONE", 0xF1E6CF, 1);
        });
    }

    private static int amplifier(ServerPlayer p) {
        var a = p.getEffect(MobEffects.ABSORPTION);
        return a == null ? -1 : a.getAmplifier();
    }

    static void forget(ServerPlayer p) {
        CHEWS.remove(p.getUUID());
        GIFTS.remove(p.getUUID());
        WALK.remove(p.getUUID());
        FELL.remove(p.getUUID());
    }

    /** The gift of a family of dishes, in one line. Null for what is no dish of ours. */
    public static String gift(Item item) {
        if (!(item instanceof WkItem w) || !Content.str(w.def, "kind", "").equals("food") || MEALS.containsKey(BuiltInRegistries.ITEM.getKey(item).getPath())) return null;
        return switch (family(w)) {
            case "crumbs" -> "Bread: the next two hits hurt half.";
            case "warm" -> "Soup: a heart every three seconds, for a minute.";
            case "awake" -> "Tea: almost everything from the pantry is ready again.";
            case "hearty" -> "Hearty: the next three hits are half as hard again.";
            case "sticky" -> "Sweet: things on the ground come to you for a minute.";
            case "light" -> "Milk: the next long fall does not hurt.";
            default -> "Fresh: takes one bad effect away.";
        };
    }

    private static String family(WkItem w) {
        return switch (Content.str(w.def, "shape", "")) {
            case "bread" -> "crumbs";
            case "bowl" -> BuiltInRegistries.ITEM.getKey(w).getPath().contains("tea") ? "awake" : "warm";
            case "cup" -> "awake";
            case "meat", "egg" -> "hearty";
            case "jar", "gem" -> "sticky";
            case "bottle" -> "light";
            default -> "fresh";
        };
    }

    private static void tick(ServerPlayer p) {
        var was = CHEWS.get(p.getUUID());
        if (was != null && eaten(p, was.getKey()) > was.getValue()) {
            CHEWS.remove(p.getUUID());
            ate(p, was.getKey());
        }
        if (p.isUsingItem() && p.getUseItem().has(DataComponents.FOOD)) CHEWS.putIfAbsent(p.getUUID(), Map.entry(p.getUseItem().getItem(), eaten(p, p.getUseItem().getItem())));
        else if (was != null) CHEWS.remove(p.getUUID());
        Map<String, Long> g = GIFTS.get(p.getUUID());
        if (g == null) return;
        long now = now(p);
        if (g.getOrDefault("warm", 0L) > now && p.tickCount % 60 == 0 && p.getHealth() < p.getMaxHealth()) {
            p.heal(2);
            puff(p.serverLevel(), top(p), ParticleTypes.HEART, 1, .2, 0);
        }
        if (g.getOrDefault("sticky", 0L) > now && p.tickCount % 2 == 0) for (ItemEntity e : p.serverLevel().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(9))) {
            if (e.hasPickUpDelay()) continue;
            e.setDeltaMovement(p.position().add(0, .6, 0).subtract(e.position()).normalize().scale(.38));
            e.hurtMarked = true;
        }
    }

    private static int eaten(ServerPlayer p, Item item) {
        return p.getStats().getValue(Stats.ITEM_USED.get(item));
    }

    public static void ate(ServerPlayer p, Item item) {
        String id = BuiltInRegistries.ITEM.getKey(item).getPath();
        if (!(item instanceof WkItem w) || !Content.str(w.def, "kind", "").equals("food")) return;
        CompoundTag menu = mine(p, "menu");
        menu.putBoolean(BuiltInRegistries.ITEM.getKey(item).toString(), true);
        Feats.reach(p, "pantry:second_breakfast", menu.size());
        boolean fire = Gadgets.fireside(p);
        if (MEALS.containsKey(id) && BuiltInRegistries.ITEM.getKey(item).getNamespace().equals("pantry")) {
            dish(p, id, fire ? LONG * 2 : LONG);
            return;
        }
        String f = family(w);
        Map<String, Long> g = GIFTS.computeIfAbsent(p.getUUID(), k -> new HashMap<>());
        long time = fire ? 2 : 1;
        switch (f) {
            case "crumbs" -> g.put(f, 2 * time);
            case "hearty" -> g.put(f, 3 * time);
            case "light" -> p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 1, 0, false, false));
            case "awake" -> PantrySystem.ALL.values().forEach(k -> {
                if (!PantrySystem.LEAST.containsKey(k.id())) p.getCooldowns().removeCooldown(k.item());
            });
            case "fresh" -> p.getActiveEffects().stream().filter(e -> e.getEffect().value().getCategory() == MobEffectCategory.HARMFUL).findFirst().ifPresent(e -> p.removeEffect(e.getEffect()));
            default -> g.put(f, now(p) + 1200 * time);
        }
        if (f.equals("light")) g.put(f, time);
        tell(p, gift(item) + (fire ? " Twice as long by the fire." : ""));
    }

    // ---- the dish of a world

    public static void dish(ServerPlayer p, String id, int ticks) {
        if (!MEALS.containsKey(id)) return;
        CompoundTag t = Keeper.of(p).sub("pantry");
        for (String k : MEALS.keySet()) unform(p, k, false);
        if (!t.getString("meal").equals(id) || id.equals("banquet")) t.remove("with");
        t.putString("meal", id);
        t.putLong("mealEnd", now(p) + ticks);
        word(p.serverLevel(), top(p), MEALS.get(id), 0xFFB060, 1.7f);
        sound(p, "sfx.heal", 1, .9f);
        if (id.equals("volcano_curry") || id.equals("marrow_roast")) sound(p, "sfx.sizzle", 1, 1);
        resume(p);
    }

    /** After eating, joining and coming back to life. */
    public static void resume(ServerPlayer p) {
        CompoundTag t = Keeper.of(p).sub("pantry");
        long left = t.getLong("mealEnd") - now(p);
        String id = t.getString("meal");
        if (left <= 0 || left > LONG * 2 || !MEALS.containsKey(id) || !p.isAlive() || p.hasDisconnected()) return;
        if (!id.equals("banquet")) {
            start(p, id, (int) left);
            return;
        }
        // Three courses, chosen by the kitchen.
        String with = t.getString("with");
        if (with.isEmpty()) {
            List<String> all = new ArrayList<>(MEALS.keySet());
            all.remove("banquet");
            Collections.shuffle(all, new Random(p.getRandom().nextLong()));
            t.putString("with", with = String.join(",", all.subList(0, 3)));
            tell(p, "Three courses: " + String.join(", ", all.subList(0, 3)).replace('_', ' ') + ".");
        }
        for (String k : with.split(",")) if (MEALS.containsKey(k)) start(p, k, (int) left);
    }

    private static void start(ServerPlayer p, String id, int ticks) {
        if (id.equals("road_dumplings")) WALK.remove(p.getUUID());
        switch (id) {
            case "long_lunch" -> form(p, id, ticks, o -> {
                if (!o.isShiftKeyDown() || o.tickCount % 20 != 0 || o.getHealth() >= o.getMaxHealth()) return;
                o.heal(1.5f);
                puff(o.serverLevel(), top(o), ParticleTypes.HEART, 2, .2, 0);
            }, Foods::over, MAX_HEALTH, 6, ADD_VALUE);
            case "hour_sandwich" -> form(p, id, ticks, null, Foods::over);
            case "builders_lunch" -> form(p, id, ticks, null, Foods::over, BLOCK_INTERACTION_RANGE, 4, ADD_VALUE, BLOCK_BREAK_SPEED, .8, ADD_MULTIPLIED_TOTAL, STEP_HEIGHT, .5, ADD_VALUE);
            case "volcano_curry" -> form(p, id, ticks, Foods::breath, Foods::over);
            case "road_dumplings" -> form(p, id, ticks, Foods::march, Foods::over, MOVEMENT_SPEED, 0, ADD_MULTIPLIED_TOTAL); // march() raises it, the form takes it off
            case "pillow_pancakes" -> form(p, id, ticks, Foods::bounce, Foods::over, SAFE_FALL_DISTANCE, 200, ADD_VALUE);
            case "marrow_roast" -> form(p, id, ticks, null, Foods::over);
            case "moon_mousse" -> form(p, id, ticks, null, Foods::over, GRAVITY, -.55, ADD_MULTIPLIED_TOTAL, SAFE_FALL_DISTANCE, 20, ADD_VALUE);
            case "iron_ration" -> form(p, id, ticks, o -> {
                if (o.tickCount % 14 == 0 && o.onGround() && o.isSprinting()) sound(o, "sfx.clank", .35f, 1.3f);
            }, Foods::over, ARMOR, 8, ADD_VALUE, ARMOR_TOUGHNESS, 4, ADD_VALUE, KNOCKBACK_RESISTANCE, 1, ADD_VALUE);
            case "breath_sponge" -> form(p, id, ticks, Foods::glide, Foods::over);
            default -> {}
        }
    }

    private static void over(ServerPlayer p) {
        Keeper.of(p).sub("pantry").remove("meal");
        tell(p, "You could eat again.");
    }

    private static void breath(ServerPlayer p) {
        if (p.tickCount % 30 != 0) return;
        ServerLevel level = p.serverLevel();
        List<LivingEntity> near = Blows.cone(p, 5.5, 70);
        if (near.isEmpty()) return;
        Vec3 from = p.getEyePosition().add(0, -.25, 0), look = p.getLookAngle();
        for (int i = 0; i < 44; i++) {
            Vec3 v = look.add(p.getRandom().nextGaussian() * .2, p.getRandom().nextGaussian() * .14, p.getRandom().nextGaussian() * .2).scale(.45);
            level.sendParticles(ParticleTypes.FLAME, from.x, from.y, from.z, 0, v.x, v.y, v.z, 1);
        }
        sound(p, "sfx.fire", 1, .9f);
        if (p.getRandom().nextInt(3) == 0) word(level, top(p), "*HIC* SORRY!", 0xFF7A2A, 1.2f);
        for (LivingEntity e : near) {
            big(e, "Did you... burp at me?");
            Blows.spell(p, e, power(p) * .8f);
            e.igniteForSeconds(4);
        }
    }

    /** Faster and faster, until one stops. */
    private static void march(ServerPlayer p) {
        if (p.tickCount % 10 != 0) return;
        double[] w = WALK.computeIfAbsent(p.getUUID(), k -> new double[]{0, p.getX(), p.getZ()});
        double far = Math.hypot(p.getX() - w[1], p.getZ() - w[2]);
        w[0] = far > .9 && far < 12 ? Math.min(.9, w[0] + .03) : Math.max(0, w[0] - .25);
        w[1] = p.getX();
        w[2] = p.getZ();
        var speed = p.getAttribute(MOVEMENT_SPEED);
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("pantry", "road_dumplings");
        if (w[0] > 0) speed.addOrUpdateTransientModifier(new AttributeModifier(id, w[0], ADD_MULTIPLIED_TOTAL));
        else speed.removeModifier(id);
        if (w[0] > .55) puff(p.serverLevel(), p.position().add(0, .1, 0), ParticleTypes.CLOUD, 4, .2, .03);
        if (w[0] >= .87 && p.tickCount % 200 == 0) word(p.serverLevel(), top(p), "WHOOSH!", 0xFFB060, 1.2f);
    }

    private static void bounce(ServerPlayer p) {
        if (!p.onGround()) {
            FELL.merge(p.getUUID(), (double) p.fallDistance, Math::max);
            return;
        }
        double fell = FELL.remove(p.getUUID()) instanceof Double d ? d : 0;
        if (fell < 2.5 || p.isShiftKeyDown()) return;
        Vec3 v = p.getDeltaMovement();
        Fx.launch(p, new Vec3(v.x * 1.3, Math.min(1.9, Math.sqrt(fell * .16) * .92), v.z * 1.3));
        sound(p, "sfx.boing", 1, 1.1f);
        puff(p.serverLevel(), p.position(), ParticleTypes.CLOUD, 14, .4, .06);
        word(p.serverLevel(), top(p), "BOING!", 0xF4F0E6, 1.2f);
    }

    private static void glide(ServerPlayer p) {
        if (p.onGround() || p.isShiftKeyDown() || p.isInWater()) return;
        if (p.fallDistance > 2.5) p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 30, 0, false, false));
        if (!p.hasEffect(MobEffects.SLOW_FALLING)) return;
        if (p.tickCount % 4 == 0) Fx.push(p, flat(p.getLookAngle()).scale(.09));
        Vec3 side = Vec3.directionFromRotation(0, p.getYRot() + 90), back = p.position().add(0, 1.3, 0).subtract(flat(p.getLookAngle()).scale(.3));
        for (int s = -1; s <= 1; s += 2) puff(p.serverLevel(), back.add(side.scale(s * (.5 + p.tickCount % 5 * .25))).add(0, p.tickCount % 5 * .1, 0), ParticleTypes.END_ROD, 1, 0, 0);
    }

    private static final Hooks.Effect EFFECT = new Hooks.Effect() {
        @Override
        public float hurt(ServerPlayer p, DamageSource source, float damage) {
            if (damage <= 0) return damage;
            Map<String, Long> g = GIFTS.get(p.getUUID());
            boolean fall = source.is(net.minecraft.tags.DamageTypeTags.IS_FALL);
            if (g != null && fall && g.getOrDefault("light", 0L) > 0) {
                g.merge("light", -1L, Long::sum);
                word(p.serverLevel(), top(p), "MOO.", WHITE, 1.2f);
                return 0;
            }
            if (g != null && !fall && source.getEntity() != null && g.getOrDefault("crumbs", 0L) > 0) {
                g.merge("crumbs", -1L, Long::sum);
                word(p.serverLevel(), top(p), "CRUMBS!", 0xE0B96A, 1);
                damage *= .5f;
            }
            if (is(p, "hour_sandwich") && source.getEntity() != null && !p.getCooldowns().isOnCooldown(stack("hour_sandwich", 1).getItem())) {
                p.getCooldowns().addCooldown(stack("hour_sandwich", 1).getItem(), 500);
                word(p.serverLevel(), top(p), "THAT DIDN'T HAPPEN!", GOLD, 1.5f);
                sound(p, "sfx.clock_strike", 1, 1.6f);
                Vis.ring(p.serverLevel(), p.position().add(0, 1, 0), 2, GOLD, 10);
                return 0;
            }
            if (is(p, "volcano_curry") && source.getEntity() instanceof LivingEntity e && Hooks.mayHurt(p, e)) e.igniteForSeconds(5);
            if (is(p, "iron_ration") && source.getEntity() instanceof LivingEntity e && Hooks.mayHurt(p, e) && source.getDirectEntity() == e) {
                word(p.serverLevel(), top(p), "CLANK!", 0xC3C8CC, 1.1f);
                sound(p, "sfx.clang", 1, .9f);
                Blows.stun(e, 12);
            }
            return damage;
        }

        @Override
        public float hit(ServerPlayer p, LivingEntity target, float damage) {
            Map<String, Long> g = GIFTS.get(p.getUUID());
            if (g != null && g.getOrDefault("hearty", 0L) > 0) {
                g.merge("hearty", -1L, Long::sum);
                word(p.serverLevel(), top(target), "HEARTY!", 0xE07A4A, 1);
                damage *= 1.5f;
            }
            if (is(p, "volcano_curry")) target.igniteForSeconds(3);
            if (is(p, "moon_mousse") && !big(target, null) && p.getRandom().nextInt(3) == 0) target.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 26, 2, false, false));
            return damage;
        }
    };
}
