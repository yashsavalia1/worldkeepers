package dev.worldkeepers.combat;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.WkMob;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.*;
import java.util.function.Consumer;

/** Set and accessory effects. docs/EFFECTS.md is the list for the authors. */
final class Effects {
    private interface Hurt {
        float hurt(ServerPlayer p, Fighter f, DamageSource source, float damage);
    }

    /** Short names some worlds use. */
    private static final Map<String, String> ALIAS = Map.ofEntries(Map.entry("workshop:apron", "workshop:extra_seat"), Map.entry("workshop:two_cups", "workshop:two_cup_flask"), Map.entry("empty_throne:noras_corner", "empty_throne:noras_sheet_corner"),
            Map.entry("borrowed_moon:glide", "borrowed_moon:drift"), Map.entry("borrowed_moon:ear", "borrowed_moon:fathoms_ear_bone"), Map.entry("borrowed_moon:paperweight", "borrowed_moon:the_paperweight"), Map.entry("borrowed_moon:cuff", "borrowed_moon:clerks_cuff"),
            Map.entry("buried_sun:relief", "buried_sun:free_vent"), Map.entry("buried_sun:cuff", "buried_sun:burnt_ear_cuff"), Map.entry("buried_sun:seal", "buried_sun:kings_seal"), Map.entry("buried_sun:bell", "buried_sun:night_bell"),
            Map.entry("bone_orchard:rooted", "bone_orchard:roots"), Map.entry("bone_orchard:robin", "bone_orchard:robin_pin"), Map.entry("bone_orchard:half_wishbone", "bone_orchard:half_a_wishbone"));
    private static final Set<String> UNKNOWN = new HashSet<>();
    private static final ResourceLocation STEADY = Worldkeepers.id("steady");

    private Effects() {}

    static String id(String raw) {
        return ALIAS.getOrDefault(raw, raw);
    }

    static List<Hooks.Effect> active(ServerPlayer p) {
        List<String> ids = new ArrayList<>(Accessories.effects(p));
        ids.add(Armour.set(p));
        List<Hooks.Effect> out = new ArrayList<>();
        for (String id : ids) {
            if (id.isEmpty()) continue;
            Hooks.Effect e = Hooks.EFFECTS.getOrDefault(id, Hooks.EFFECTS.get(id(id)));
            if (e != null) out.add(e);
            else if (id.startsWith("vanilla:")) potion(p, id);
            else if (UNKNOWN.add(id)) Worldkeepers.LOG.warn("Unknown effect {}, see docs/EFFECTS.md", id);
            // The Apron set is registered as apron; the chest seat is a second handler under extra_seat.
            if (id(id).equals("workshop:extra_seat") && e != Hooks.EFFECTS.get("workshop:extra_seat")) {
                Hooks.Effect seat = Hooks.EFFECTS.get("workshop:extra_seat");
                if (seat != null) out.add(seat);
            }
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

    private static void hold(Fighter f, double much) {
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

    private static void say(Fighter f, String text) {
        f.player.displayClientMessage(Component.literal(text), true);
    }

    static void register() {
        flag("last_migration:roadworn", "firstmark:pressed_button", "last_migration:spare_laces", "last_migration:tail_lamp", "sleeping_kingdom:sleep_mask", "borrowed_moon:clerks_cuff",
                "false_heaven:felt_clapper", "museum:house_uniform", "empty_throne:livery");
        Hooks.onSignal((p, id, n) -> {
            if (id.equals("museum:copy_done") && CombatSystem.has(p, "museum:house_uniform")) Fighter.of(p).freeSkill = true;
            if (id.startsWith("empty_throne:answer") && CombatSystem.has(p, "empty_throne:livery")) {
                Strike.effect(p, MobEffects.DAMAGE_RESISTANCE, 60, 2);
                Vis.orb(p.serverLevel(), p.position().add(0, 1, 0), 1.3f, 0xF0D090, 60);
            }
        });
        sets();
        worn();
    }

    private static void sets() {
        tick("firstmark:gate_road", 10, f -> {
            ServerLevel level = f.player.serverLevel();
            Set<BlockPos> lit = f.bag("lit", HashSet::new);
            for (BlockPos pos : BlockPos.withinManhattan(f.player.blockPosition(), 7, 4, 7)) {
                BlockState s = level.getBlockState(pos);
                if (!s.hasProperty(BlockStateProperties.LIT) || BuiltInRegistries.BLOCK.getKey(s.getBlock()).getNamespace().equals("minecraft")) continue;
                if (s.getValue(BlockStateProperties.LIT)) lit.add(pos.immutable());
                else if (lit.contains(pos)) level.setBlockAndUpdate(pos, s.setValue(BlockStateProperties.LIT, true));
            }
            if (lit.size() > 300) lit.clear();
        });
        hurt("workshop:extra_seat", (p, f, source, damage) -> {
            String seat = Armour.seat(p);
            if (seat.isEmpty() || !(source.getEntity() instanceof LivingEntity by) || f.now < f.bag("apron", () -> 0L)) return damage;
            f.bag.put("apron", f.now + 160);
            Genesis.act(p, seat, by.position(), by, (float) Balance.weapon(CombatSystem.tier(p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST))));
            return damage * .7f;
        });
        hurt("buried_sun:free_vent", (p, f, source, damage) -> {
            if (!source.is(DamageTypeTags.IS_FIRE) && !source.is(DamageTypeTags.IS_FREEZING)) return damage;
            f.fight();
            if (!f.once("vent")) return damage;
            p.clearFire();
            p.setTicksFrozen(0);
            Strike.effect(p, MobEffects.FIRE_RESISTANCE, 60, 0);
            Vis.ring(p.serverLevel(), p.position().add(0, .1, 0), 4.5f, 0xFF8A2A, 12);
            for (LivingEntity e : Strike.around(p, p.position().add(0, 1, 0), 4.5)) {
                Strike.hurt(p, e, 6);
                Strike.push(e, Strike.flat(e.position().subtract(p.position())).scale(.8).add(0, .3, 0));
            }
            Strike.sound(p, p.position(), SoundEvents.FIRE_EXTINGUISH, 1, .8f);
            Strike.say(p, Strike.top(p), "PSSSH!", 0xFF8A2A, 1.2f);
            Hooks.signal(p, "buried_sun:free_vent");
            return 0;
        });
        hurt("sleeping_kingdom:eiderdown", (p, f, source, damage) -> {
            if (source.getEntity() == null || damage < p.getMaxHealth() * .22f || !f.once("eiderdown")) return damage;
            Vec3 from = p.position();
            for (int turn : new int[]{90, -90, 180}) {
                Vec3 to = Strike.ground(p.serverLevel(), from.add(Vec3.directionFromRotation(0, p.getYRot() + turn).scale(4)).add(0, .8, 0));
                if (Math.abs(to.y - from.y) > 3 || !p.level().noCollision(p, p.getBoundingBox().move(to.subtract(from)))) continue;
                p.teleportTo(p.serverLevel(), to.x, to.y, to.z, p.getYRot(), p.getXRot());
                break;
            }
            Somnium.ghost(p, from, 0xB0FFFFFF, 30);
            Strike.say(p, from.add(0, 2, 0), "FLUMP!", 0xD8CCF0, 1.1f);
            return 0;
        });
        tick("bone_orchard:roots", 1, f -> {
            if (!f.still(40)) return;
            hold(f, 1);
            if (f.now % 20 == 0) Strike.puff(f.player, f.player.position().add(0, .1, 0), ParticleTypes.COMPOSTER, 4, .3, 0);
        });
        hurt("borrowed_moon:drift", (p, f, source, damage) -> {
            if (!(source.getEntity() instanceof LivingEntity by) || damage < 5 || !f.once("drift")) return damage;
            Strike.later(p, 1, now -> {
                Fx.launch(now, Strike.flat(now.position().subtract(by.position())).scale(.5).add(0, .75, 0));
                Strike.effect(now, MobEffects.SLOW_FALLING, 60, 0);
                Strike.puff(now, now.position(), ParticleTypes.END_ROD, 12, .3, .03);
            });
            return damage * .6f;
        });
        hurt("seventh_expedition:volunteer", (p, f, source, damage) -> {
            String kind = Vanguard.kind(p, source), old = (String) f.bag.put("lastKind", kind);
            long then = f.bag("lastKindAt", () -> -999L);
            f.bag.put("lastKindAt", f.now);
            boolean same = kind.equals(old) && f.now - then < 100;
            switch (Armour.weight(p)) {
                case "heavy" -> {
                    if (same) return damage * .5f;
                }
                case "medium" -> f.bag.put("longDash", f.now + 100);
                default -> {
                    if (!same) {
                        f.ready = f.now;
                        p.getCooldowns().removeCooldown(p.getMainHandItem().getItem());
                    }
                }
            }
            return damage;
        });
        Hooks.effect("false_heaven:waiting", new Hooks.Effect() {
            @Override
            public float hurt(ServerPlayer p, DamageSource source, float damage) {
                Fighter f = Fighter.of(p);
                long quiet = f.bag("quietHit", () -> -999L);
                f.bag.put("quietHit", f.now);
                if (source.getEntity() == null || f.now - quiet < 200 || f.waiting.size() >= 3) return damage;
                f.delay(damage, source, 160);
                f.bag.put("forgive", 5);
                return 0;
            }

            @Override
            public float hit(ServerPlayer p, LivingEntity target, float damage) {
                Fighter f = Fighter.of(p);
                int left = f.bag("forgive", () -> 0) - 1;
                if (left < 0) return damage;
                f.bag.put("forgive", left);
                if (left == 0 && !f.waiting.isEmpty()) f.waiting.removeFirst();
                return damage;
            }
        });
    }

    private static void worn() {
        tick("firstmark:knotted_cord", 4, f -> {
            if (!f.player.isShiftKeyDown()) return;
            HitResult hit = f.player.pick(160, 1, false);
            say(f, hit.getType() == HitResult.Type.MISS ? "Further than the cord is long" : Math.round(hit.getLocation().distanceTo(f.player.position())) + " blocks");
        });
        tick("firstmark:sergeants_whistle", 1, f -> {
            int n = f.player.isShiftKeyDown() ? f.bag("whistle", () -> 0) + 1 : 0;
            f.bag.put("whistle", n);
            if (n != 40) return;
            Strike.sound(f.player, f.player.position(), SoundEvents.NOTE_BLOCK_FLUTE.value(), 1, 1.8f);
            f.player.serverLevel().getEntitiesOfClass(AbstractHorse.class, f.player.getBoundingBox().inflate(56), h -> !h.isVehicle()).stream().min(Comparator.comparingDouble(h -> h.distanceTo(f.player)))
                    .ifPresent(h -> h.getNavigation().moveTo(f.player, 1.8));
        });
        tick("museum:white_gloves", 5, f -> f.player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN));
        tick("museum:visitors_pin", 10, f -> f.player.serverLevel().getEntitiesOfClass(Mob.class, f.player.getBoundingBox().inflate(16), m -> m.getTarget() == f.player && m.getLastHurtByMob() != f.player
                && (m instanceof NeutralMob || m instanceof WkMob w && Content.str(w.json(), "mood", "").equals("neutral"))).forEach(m -> m.setTarget(null)));
        tick("museum:cloakroom_stub", 1, f -> {
            ItemStack now = f.player.isUsingItem() && f.player.getUseItem().getItem() instanceof PotionItem ? f.player.getUseItem().copyWithCount(1) : ItemStack.EMPTY;
            ItemStack old = (ItemStack) f.bag.put("drinking", now);
            int left = f.bag("drinkLeft", () -> 99);
            f.bag.put("drinkLeft", now.isEmpty() ? 99 : f.player.getUseItemRemainingTicks());
            if (old == null || old.isEmpty() || !now.isEmpty() || left > 1 || !f.fighting() || !f.once("stub")) return;
            f.player.getInventory().placeItemBackInInventory(old);
            say(f, "Your flask, if you please.");
        });
        tick("workshop:pocket_loupe", 40, f -> {
            for (BlockPos pos : BlockPos.withinManhattan(f.player.blockPosition(), 8, 5, 8)) {
                var json = Content.get("blocks", BuiltInRegistries.BLOCK.getKey(f.player.level().getBlockState(pos).getBlock()).toString());
                if (json != null && !Content.str(json, "use", "").isEmpty()) Strike.puff(f.player, Vec3.atCenterOf(pos), ParticleTypes.WAX_ON, 6, .4, 0);
            }
        });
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
            if (f.player.getHealth() > f.player.getMaxHealth() * .4f || !f.fighting() || !f.daily("night_bell")) return;
            Strike.around(f.player, f.player.position(), 10).forEach(e -> Strike.stun(e, 60));
            Strike.sound(f.player, f.player.position(), SoundEvents.BELL_BLOCK, 1, .5f);
            Vis.ring(f.player.serverLevel(), f.player.position().add(0, .2, 0), 10, 0x7088C0, 20);
            Strike.say(f.player, Strike.top(f.player), "HUSH", 0x9FB4E8, 1.4f);
        });
        for (String id : new String[]{"sleeping_kingdom:stopped_watch", "borrowed_moon:fathoms_ear_bone"}) tick(id, 2, f -> {
            Map<LivingEntity, String> heard = f.bag("heard", WeakHashMap::new);
            for (WkMob w : f.player.serverLevel().getEntitiesOfClass(WkMob.class, f.player.getBoundingBox().inflate(16), m -> m.getTarget() == f.player)) {
                String next = w.windup();
                if (next.equals(heard.put(w, next)) || !w.bigWindup()) continue;
                Strike.sound(f.player, f.player.position(), id.startsWith("sleep") ? SoundEvents.NOTE_BLOCK_HAT.value() : SoundEvents.CONDUIT_ACTIVATE, 1, 1.6f);
                Strike.puff(f.player, Strike.top(w), ParticleTypes.ANGRY_VILLAGER, 2, .2, 0);
            }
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
        tick("bone_orchard:knucklebones", 20, f -> {
            boolean asks = f.player.isShiftKeyDown() && f.player.getXRot() < -60;
            if (asks && (f.bag("rolling", () -> false) || f.daily("knucklebones"))) {
                int i = f.bag("roll", () -> 0);
                f.bag.put("roll", (i + 1) % Ossuary.GESTURES.size());
                f.bag.put("rolling", true);
                f.bag.put("nextGesture", Ossuary.GESTURES.get(i));
                say(f, "The next kill leaves: " + Ossuary.GESTURES.get(i));
                Strike.sound(f.player, f.player.position(), SoundEvents.BONE_BLOCK_HIT, 1, 1.5f);
            } else if (!asks) f.bag.put("rolling", false);
        });
        tick("bone_orchard:half_a_wishbone", 40, f -> {
            if (f.player.getHealth() > f.player.getMaxHealth() * .35f) return;
            for (ServerPlayer o : f.player.serverLevel().players()) {
                if (o == f.player || !CombatSystem.has(o, "bone_orchard:half_a_wishbone")) continue;
                o.displayClientMessage(Component.literal(f.player.getGameProfile().getName() + " is badly hurt, " + Math.round(o.distanceTo(f.player)) + " blocks away"), true);
                Vec3 eye = o.getEyePosition();
                Vis.beam(o.serverLevel(), eye.add(0, -.4, 0), eye.add(f.player.position().subtract(eye).normalize().scale(4)), .1f, 0xEFE6CC, 30);
            }
        });
        tick("borrowed_moon:the_paperweight", 1, f -> hold(f, .5));
        hurt("seventh_expedition:spare_hat", (p, f, source, damage) -> {
            if (Armour.left(p, source, damage) < p.getHealth() + p.getAbsorptionAmount() || !f.daily("spare_hat")) return damage;
            Blows.saved(p);
            Strike.puff(p, Strike.top(p), ParticleTypes.POOF, 10, .2, .05);
            Strike.sound(p, p.position(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), 1, .7f);
            Strike.say(p, Strike.top(p), "MY HAT!", 0xE8A050, 1.4f);
            return 0;
        });
        hurt("seventh_expedition:rudges_button", (p, f, source, damage) -> {
            String kind = Vanguard.kind(p, source);
            if (!kind.isEmpty()) say(f, "That was a " + kind + ".");
            return damage;
        });
        hurt("seventh_expedition:blounts_errata", (p, f, source, damage) -> {
            if (!(source.getEntity() instanceof LivingEntity) || !p.isUsingItem() || !(p.getUseItem().getItem() instanceof Weapon w) || w.type.guard <= 0 || !f.once("errata")) return damage;
            Strike.say(p, Strike.top(p), "ERRATUM", 0xE8E4DA, .9f);
            return 0;
        });
        tick("false_heaven:midwifes_watch", 10, f -> {
            for (ServerPlayer o : Strike.friends(f.player, f.player.position(), 16)) {
                double sum = Fighter.of(o).waiting.stream().mapToDouble(Fighter.Waiting::amount).sum();
                if (sum > 0) say(f, (o == f.player ? "Waiting for you: " : "Waiting for " + o.getGameProfile().getName() + ": ") + Math.round(sum));
            }
        });
        tick("false_heaven:road_seal", 1, f -> {
            BlockPos at = f.player.blockPosition(), old = (BlockPos) f.bag.get("door");
            BlockState s = f.player.level().getBlockState(at);
            if (s.getBlock() instanceof DoorBlock && s.getValue(DoorBlock.OPEN)) f.bag.put("door", at);
            else if (old != null && old.distToCenterSqr(f.player.position()) > 2.2) {
                f.bag.remove("door");
                BlockState d = f.player.level().getBlockState(old);
                if (d.getBlock() instanceof DoorBlock door) door.setOpen(f.player, f.player.level(), d, old, false);
            }
        });
        tick("empty_throne:number_212", 5, f -> {
            List<LivingEntity> after = Strike.around(f.player, f.player.position(), 12).stream().filter(e -> e instanceof Mob m && m.getTarget() == f.player).toList();
            if (after.isEmpty() || !f.daily("number_212")) return;
            after.forEach(e -> Strike.stun(e, 40));
            Strike.sound(f.player, f.player.position(), SoundEvents.NOTE_BLOCK_BELL.value(), 1, 1);
            Strike.say(f.player, Strike.top(f.player), "NUMBER 212!", 0xF0D090, 1.4f);
        });
        tick("empty_throne:edmunds_plumb", 1, f -> {
            if (f.still(10)) hold(f, 1);
        });
        tick("empty_throne:noras_sheet_corner", 1, f -> {
            float now = f.player.getHealth(), old = f.bag("health", () -> now);
            f.bag.put("health", now);
            if (now > old && now - old < 30) friend(f, 24).ifPresent(o -> o.heal((now - old) / 2));
        });
    }

    private static boolean solid(net.minecraft.world.level.Level l, BlockPos at) {
        return l.getBlockState(at).isCollisionShapeFullBlock(l, at);
    }

    private static Optional<ServerPlayer> friend(Fighter f, double r) {
        return Strike.friends(f.player, f.player.position(), r).stream().filter(o -> o != f.player && !CombatSystem.has(o, "empty_throne:noras_sheet_corner")).min(Comparator.comparingDouble(o -> o.distanceTo(f.player)));
    }

    private static void eaten(String id, Consumer<Fighter> run) {
        tick(id, 1, f -> {
            int left = f.player.isUsingItem() && (f.player.getUseItem().has(net.minecraft.core.component.DataComponents.FOOD) || f.player.getUseItem().getItem() instanceof PotionItem) ? f.player.getUseItemRemainingTicks() : 99;
            Integer old = (Integer) f.bag.put("eat" + id, left);
            if (old != null && old <= 1 && left == 99) run.accept(f);
        });
    }
}
