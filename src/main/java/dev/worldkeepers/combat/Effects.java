package dev.worldkeepers.combat;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.WkMob;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.phys.Vec3;

import java.util.*;
import java.util.function.Consumer;

/** Set and accessory effects. docs/EFFECTS.md is the list for the authors. */
final class Effects {
    private interface Hurt {
        float hurt(ServerPlayer p, Fighter f, DamageSource source, float damage);
    }

    /** Short names some worlds use. */
    private static final Map<String, String> ALIAS = Map.ofEntries(Map.entry("workshop:two_cups", "workshop:two_cup_flask"), Map.entry("empty_throne:noras_corner", "empty_throne:noras_sheet_corner"),
            Map.entry("borrowed_moon:ear", "borrowed_moon:fathoms_ear_bone"), Map.entry("borrowed_moon:paperweight", "borrowed_moon:the_paperweight"), Map.entry("borrowed_moon:cuff", "borrowed_moon:clerks_cuff"),
            Map.entry("buried_sun:cuff", "buried_sun:burnt_ear_cuff"), Map.entry("buried_sun:seal", "buried_sun:kings_seal"), Map.entry("buried_sun:bell", "buried_sun:night_bell"),
            Map.entry("bone_orchard:robin", "bone_orchard:robin_pin"), Map.entry("bone_orchard:half_wishbone", "bone_orchard:half_a_wishbone"));
    private static final Set<String> UNKNOWN = new HashSet<>();
    private static final ResourceLocation STEADY = Worldkeepers.id("steady");


    private Effects() {}

    static String id(String raw) {
        return ALIAS.getOrDefault(raw, raw);
    }

    static List<Hooks.Effect> active(ServerPlayer p) {
        List<String> ids = new ArrayList<>(Accessories.effects(p));
        ids.addAll(Armour.effects(p));
        List<Hooks.Effect> out = new ArrayList<>();
        for (String id : ids) {
            if (id.isEmpty()) continue;
            Hooks.Effect e = Hooks.EFFECTS.getOrDefault(id, Hooks.EFFECTS.get(id(id)));
            if (e != null) out.add(e);
            else if (id.startsWith("vanilla:")) potion(p, id);
            else if (UNKNOWN.add(id)) Worldkeepers.LOG.warn("Unknown effect {}, see docs/EFFECTS.md", id);
        }
        Hooks.Effect guest = CombatSystem.GUEST.get(p.getUUID());
        if (guest != null) out.add(guest);
        for (var more : CombatSystem.MORE) out.addAll(more.apply(p));
        return out;
    }

    private static void potion(ServerPlayer p, String id) {
        String[] part = id.split(":");
        BuiltInRegistries.MOB_EFFECT.getHolder(ResourceLocation.withDefaultNamespace(part[1])).ifPresentOrElse(e -> {
            // Night vision flickers below ten seconds.
            var old = p.getEffect(e);
            if (old == null || old.getDuration() < 220) Strike.effect(p, e, 300, part.length > 2 ? Integer.parseInt(part[2]) : 0);
        }, () -> {
            if (UNKNOWN.add(id)) Worldkeepers.LOG.warn("Unknown effect {}", id);
        });
    }

    /** The potion of a worn thing ends with it. Only what was worn a moment ago: beacons, food and weapons give short ones too. */
    static void leftover(ServerPlayer p, Set<String> before) {
        List<String> now = Accessories.effects(p).stream().filter(id -> id.startsWith("vanilla:")).toList();
        before.removeAll(now);
        for (String id : before) BuiltInRegistries.MOB_EFFECT.getHolder(ResourceLocation.withDefaultNamespace(id.split(":")[1])).ifPresent(e -> {
            var old = p.getEffect(e);
            // Worn potions are hidden, not ambient, and last at most fifteen seconds. A bottle is visible; a beacon or the lantern belt is ambient.
            if (old != null && old.getDuration() <= 300 && !old.isAmbient() && !old.isVisible()) p.removeEffect(e);
        });
        before.clear();
        before.addAll(now);
    }

    /** Applies what the steady effects asked for in the last ticks. */
    static void steady(Fighter f) {
        var a = f.player.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        double want = f.now <= f.bag("steadyUntil", () -> -1L) ? f.bag("steady", () -> 0d) : 0;
        AttributeModifier old = a.getModifier(STEADY);
        if ((old == null ? 0 : old.amount()) == want) return;
        a.removeModifier(STEADY);
        if (want > 0) a.addTransientModifier(new AttributeModifier(STEADY, want, AttributeModifier.Operation.ADD_VALUE));
    }

    /** Nothing pushes the player away. 1 is not at all. */
    static void hold(Fighter f, double much) {
        if (f.now > f.bag("steadyUntil", () -> -1L) || f.bag("steady", () -> 0d) <= much) {
            f.bag.put("steady", much);
            f.bag.put("steadyUntil", f.now + 2);
        }
    }

    // ---- three ways to write one

    private static void tick(String id, int every, Consumer<Fighter> run) {
        Hooks.effect(id, new Hooks.Effect() {
            @Override
            public void tick(ServerPlayer p) {
                Fighter f = Fighter.of(p);
                if (f.now % every == 0) run.accept(f);
            }
        });
    }

    private static void hurt(String id, Hurt run) {
        Hooks.effect(id, new Hooks.Effect() {
            @Override
            public float hurt(ServerPlayer p, DamageSource source, float damage) {
                return run.hurt(p, Fighter.of(p), source, damage);
            }
        });
    }

    /** Read elsewhere: by a family, a world, a shop or the client. */
    private static void flag(String... ids) {
        for (String id : ids) Hooks.effect(id, new Hooks.Effect() {});
    }

    static void register() {
        flag("borrowed_moon:clerks_cuff");
        worn();
    }

    private static void worn() {
        tick("museum:white_gloves", 5, f -> f.player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN));
        tick("museum:visitors_pin", 10, f -> f.player.serverLevel().getEntitiesOfClass(Mob.class, f.player.getBoundingBox().inflate(16), m -> m.getTarget() == f.player && m.getLastHurtByMob() != f.player
                && (m instanceof NeutralMob || m instanceof WkMob w && Content.str(w.json(), "mood", "").equals("neutral"))).forEach(m -> m.setTarget(null)));
        eaten("workshop:two_cup_flask", f -> {
            f.player.heal(3);
            friend(f, 12).ifPresent(o -> o.heal(3));
        });
        eaten("last_migration:dobs_spoon", f -> {
            for (ServerPlayer o : Strike.friends(f.player, f.player.position(), 10)) if (o != f.player) o.getFoodData().eat(6, .6f);
            f.helpers.forEach(h -> h.heal(h.getMaxHealth() * .4f));
        });
        tick("workshop:spirit_level", 1, f -> {
            for (int a = 0; a < 360; a += 90) {
                BlockPos at = BlockPos.containing(f.player.position().add(Vec3.directionFromRotation(0, a).scale(1.6)));
                boolean floor = false;
                for (int y = 0; y < 5 && !floor; y++) floor = !f.player.level().getBlockState(at.below(y)).getCollisionShape(f.player.level(), at.below(y)).isEmpty();
                if (!floor) {
                    hold(f, 1);
                    return;
                }
            }
        });
        tick("buried_sun:burnt_ear_cuff", 10, f -> {
            if (f.player.isShiftKeyDown()) for (LivingEntity e : Strike.around(f.player, f.player.position(), 14)) if (!f.player.hasLineOfSight(e)) Strike.effect(e, MobEffects.GLOWING, 25, 0);
        });
        tick("buried_sun:kings_seal", 1, f -> {
            BlockPos at = f.player.blockPosition();
            var l = f.player.level();
            if (l.getBlockState(at).getBlock() instanceof DoorBlock || solid(l, at.north()) && solid(l, at.south()) && !solid(l, at.east()) && !solid(l, at.west()) || solid(l, at.east()) && solid(l, at.west()) && !solid(l, at.north()) && !solid(l, at.south())) hold(f, 1);
        });
        tick("buried_sun:night_bell", 5, f -> {
            if (f.player.getHealth() > f.player.getMaxHealth() * .4f || !f.fighting() || !SetPower.rested(f.player, "night_bell", 1200)) return;
            Strike.around(f.player, f.player.position(), 10).forEach(e -> Strike.stun(e, 60));
            Strike.sound(f.player, f.player.position(), SoundEvents.BELL_BLOCK, 1, .5f);
            Vis.ring(f.player.serverLevel(), f.player.position().add(0, .2, 0), 10, 0x7088C0, 20);
            Strike.say(f.player, Strike.top(f.player), "HUSH", 0x9FB4E8, 1.4f);
        });
        tick("sleeping_kingdom:eider_feather", 1, f -> {
            if (f.player.fallDistance > 3 && f.player.getDeltaMovement().y < 0 && !f.player.level().noCollision(f.player.getBoundingBox().expandTowards(0, -4.5, 0))) {
                Strike.effect(f.player, MobEffects.SLOW_FALLING, 12, 0);
                f.player.resetFallDistance();
            }
        });
        tick("bone_orchard:robin_pin", 30, f -> {
            for (BlockPos pos : BlockPos.withinManhattan(f.player.blockPosition(), 7, 7, 7)) {
                BlockEntity b = f.player.level().getBlockEntity(pos);
                if (!(b instanceof BrushableBlockEntity) && !(b instanceof RandomizableContainerBlockEntity)) continue;
                Strike.sound(f.player, Vec3.atCenterOf(pos), SoundEvents.PARROT_AMBIENT, .5f, 1.9f);
                return;
            }
        });
        hurt("seventh_expedition:spare_hat", (p, f, source, damage) -> {
            if (Armour.left(p, source, damage) < p.getHealth() + p.getAbsorptionAmount() || !f.daily("spare_hat")) return damage;
            Blows.saved(p);
            Strike.puff(p, Strike.top(p), ParticleTypes.POOF, 10, .2, .05);
            Strike.sound(p, p.position(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), 1, .7f);
            Strike.say(p, Strike.top(p), "MY HAT!", 0xE8A050, 1.4f);
            return 0;
        });
    }

    private static boolean solid(net.minecraft.world.level.Level l, BlockPos at) {
        return l.getBlockState(at).isCollisionShapeFullBlock(l, at);
    }

    private static Optional<ServerPlayer> friend(Fighter f, double r) {
        return Strike.friends(f.player, f.player.position(), r).stream().filter(o -> o != f.player).min(Comparator.comparingDouble(o -> o.distanceTo(f.player)));
    }

    private static void eaten(String id, Consumer<Fighter> run) {
        tick(id, 1, f -> {
            int left = f.player.isUsingItem() && (f.player.getUseItem().has(net.minecraft.core.component.DataComponents.FOOD) || f.player.getUseItem().getItem() instanceof PotionItem) ? f.player.getUseItemRemainingTicks() : 99;
            Integer old = (Integer) f.bag.put("eat" + id, left);
            if (old != null && old <= 1 && left == 99) run.accept(f);
        });
    }
}
