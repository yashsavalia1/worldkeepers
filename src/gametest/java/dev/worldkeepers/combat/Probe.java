package dev.worldkeepers.combat;

import dev.worldkeepers.core.Hooks;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** The tests' way into the package. */
public final class Probe {
    private Probe() {}

    public static Zombie zombie(GameTestHelper t, ServerPlayer p, double ahead) {
        Zombie z = new Zombie(EntityType.ZOMBIE, t.getLevel());
        z.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        z.setHealth(1000);
        z.setNoAi(true);
        Vec3 at = p.position().add(Strike.flat(p.getLookAngle()).scale(ahead));
        z.setPos(at);
        t.getLevel().addFreshEntity(z);
        return z;
    }

    /** Things that once stopped every hit for good, or struck twice as fast as they may. */
    public static String repairs(GameTestHelper t, ServerPlayer p, LivingEntity big, LivingEntity small) {
        List<String> wrong = new java.util.ArrayList<>();
        Fighter f = Fighter.of(p);
        // A delayed hit still comes whole, so none of it may be added.
        f.waiting.clear();
        CombatSystem.GUEST.put(p.getUUID(), dev.worldkeepers.core.Hooks.EFFECTS.get("false_heaven:waiting"));
        f.look();
        f.bag.remove("quietHit");
        float now = Defence.before(p, p.damageSources().mobAttack(big), 30), later = (float) f.waiting.stream().mapToDouble(Fighter.Waiting::amount).sum();
        if (now + later < 14.9f || now + later > 30.1f) wrong.add("a delayed hit of 30 becomes " + now + " + " + later);
        CombatSystem.GUEST.remove(p.getUUID());
        // One notch, one ward.
        Weapon w = CombatSystem.WEAPONS.get("seventh_expedition:vanguard_staff");
        ItemStack s = new ItemStack(w);
        w.family.memory(s, List.of("strike"));
        if (!w.family.cast(p, s, p.position(), 0, 1) || !w.family.memory(s).isEmpty()) wrong.add("the ward does not use up its notch");
        f.bag.remove("ward");
        if (w.family.cast(p, s, p.position(), 0, 1)) wrong.add("a ward out of nothing");
        // The planted light draws only a part, and takes no more gold than it can hold.
        w = CombatSystem.WEAPONS.get("false_heaven:seraphic_staff");
        s = new ItemStack(w);
        f.waiting.clear();
        for (int i = 0; i < 3; i++) f.delay(.01f, p.damageSources().mobAttack(small), 160);
        w.family.cast(p, s, p.position(), 0, 1);
        if (f.waiting.size() != 1) wrong.add("the light left " + f.waiting.size() + " hits waiting");
        if (!Seraphic.draws(p) || Seraphic.draws(p)) wrong.add("the light does not hold three");
        // Clicks two ticks early, for forty ticks.
        w = CombatSystem.WEAPONS.get("worldkeepers:keeper_gauntlets");
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(w));
        long start = f.now;
        f.ready = start;
        int blows = 0;
        for (; f.now < start + 40; f.now++) {
            long before = f.ready;
            Moves.swing(p);
            if (f.ready != before) blows++;
        }
        if (blows > 40 / w.pace(p) + 1) wrong.add(blows + " blows in two seconds");
        return String.join(", ", wrong);
    }

    public static void swing(ServerPlayer p, ItemStack s) {
        p.setItemInHand(InteractionHand.MAIN_HAND, s);
        Fighter.of(p).ready = 0;
        Moves.swing(p);
    }

    /** Every button of one weapon. */
    public static void use(ServerPlayer p, ItemStack s, int round) {
        Weapon w = (Weapon) s.getItem();
        p.setItemInHand(InteractionHand.MAIN_HAND, s);
        Fighter f = Fighter.of(p);
        f.ready = 0;
        f.step = round;
        w.family.charge(s, round == 1 ? 100 : 40);
        Moves.swing(p);
        for (int ticks : new int[]{1, 12, 18, 25, 27, 30}) Moves.holding(p, s, w, ticks);
        Moves.release(p, s, w, round == 0 ? 2 : 30);
        p.getCooldowns().removeCooldown(w);
        Moves.special(p, s, w);
    }

    /** A bow, fully drawn and let go. */
    public static void loose(ServerPlayer p, ItemStack s) {
        p.setItemInHand(InteractionHand.MAIN_HAND, s);
        Moves.release(p, s, (Weapon) s.getItem(), 40);
    }

    /** How often in a row a weapon was swung at one block that will not answer. The fourth time the player is told. */
    public static int digs(ServerPlayer p) {
        return Fighter.of(p).digs == null ? 0 : Fighter.of(p).dug;
    }

    public static final String NOTHING = "skill did nothing";

    public static void land(ServerPlayer p, LivingEntity z) {
        ItemStack s = p.getMainHandItem();
        ((Relic) ((Weapon) s.getItem()).family).power().landed(p, s, z, 5, true);
    }

    public static boolean skill(ServerPlayer p) {
        Relic.use(p);
        return Relic.left(p, (Relic) ((Weapon) p.getMainHandItem().getItem()).family) > 0;
    }

    /** Every moment a relic can react to. Returns what went wrong, or null. */
    public static String relic(ServerPlayer p, ItemStack s, LivingEntity z) {
        Weapon w = (Weapon) s.getItem();
        Relic r = (Relic) w.family;
        p.setItemInHand(InteractionHand.MAIN_HAND, s);
        try {
            Power power = r.power();
            for (int i = 0; i < 3; i++) use(p, s, i);
            power.held(p, s);
            power.landed(p, s, z, 5, true);
            power.parried(p, s, z.damageSources().mobAttack(z), 4);
            power.hurt(p, s, z.damageSources().mobAttack(z), 4);
            power.kill(p, s, z);
            Relic.refresh(p, s);
            Relic.use(p);
            if (Relic.left(p, r) == 0) {
                // Some skills need something first: a mark, a charge. Then a second try has to work.
                r.charge(s, 100);
                Relic.use(p);
            }
            return Relic.left(p, r) > 0 ? null : NOTHING;
        } catch (RuntimeException e) {
            e.printStackTrace(System.out);
            return e.toString();
        }
    }

    public static void look(ServerPlayer p) {
        Relic.look(p);
    }

    public static Forge.Option option(ServerPlayer p, String key) {
        return Forge.options(p, dev.worldkeepers.core.Keeper.of(p).tag(), k -> dev.worldkeepers.core.Facts.get(p.server, k)).stream().filter(o -> o.key().equals(key)).findFirst().orElse(null);
    }

    /** Plenty of every family's materials. */
    public static void supplies(ServerPlayer p) {
        p.getInventory().add(new ItemStack(net.minecraft.world.item.Items.IRON_INGOT, 64));
        for (Family f : CombatSystem.FAMILIES.values()) for (String k : new String[]{"metal", "boss", "puzzle"}) {
            String id = dev.worldkeepers.core.Content.str(f.json, k, "");
            if (!id.isEmpty() && Forge.carried(p, id) == 0) p.getInventory().add(new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(id)), 16));
        }
    }

    public static String quirks(GameTestHelper t, ServerPlayer p) {
        var ops = p.registryAccess();
        for (int i = 0; i < 60; i++) {
            ItemStack s = Quirks.find(p, i % 2 == 0 ? "buried_sun" : "museum", 1, i % 3);
            if (Quirks.of(s).isEmpty() || Quirks.rarity(s) == 0 || CombatSystem.tier(s) < 2) return "bad find " + s;
            ItemStack again = ItemStack.parseOptional(ops, (net.minecraft.nbt.CompoundTag) s.save(ops));
            if (!ItemStack.matches(s, again) || !Quirks.of(again).equals(Quirks.of(s))) return "lost by saving: " + s;
        }
        // Each one alone, in every moment.
        for (Quirks.Quirk q : Quirks.ALL.values()) {
            ItemStack s = held(p, q.fits().equals("shots") ? Type.BOW : Type.SWORD);
            if (q.fits().equals("armour")) {
                ItemStack a = new ItemStack(Armour.ALL.values().stream().filter(x -> x.getEquipmentSlot() == net.minecraft.world.entity.EquipmentSlot.CHEST).findFirst().orElseThrow());
                a.set(CombatSystem.QUIRKS, List.of(q.id()));
                p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, a);
            } else s.set(CombatSystem.QUIRKS, List.of(q.id()));
            if (!q.on(q.fits().equals("armour") ? p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST) : s)) return q.id() + " does not fit";
            Zombie z = zombie(t, p, 1.8), o = zombie(t, p, 3);
            Fighter f = Fighter.of(p);
            for (int i = 0; i < 6; i++) Strike.hit(p, z, s, 5, i % 3 == 2, p, net.minecraft.world.damagesource.DamageTypes.PLAYER_ATTACK);
            Shot shot = Moves.arrow(p, (Weapon) s.getItem(), 5, 1);
            Moves.fly(p, s, shot, true);
            Quirks.kill(p, z);
            Quirks.parried(p);
            for (int i = 0; i < 12; i++) {
                f.now++;
                Quirks.tick(p, f);
            }
            p.setHealth(4);
            float left = Quirks.hurt(p, z.damageSources().mobAttack(z), 50);
            if (q.id().equals("stubborn") && (left != 0 || p.getHealth() != 2)) return "stubborn does not hold";
            if (q.id().equals("spring") && Quirks.hurt(p, z.damageSources().fall(), 5) != 0) return "spring does not spring";
            p.setHealth(20);
            p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, ItemStack.EMPTY);
            z.discard();
            o.discard();
        }
        // At the forge: paid, changed, still the same item.
        p.getInventory().clearContent();
        ItemStack s = held(p, Type.SWORD);
        s.set(CombatSystem.TIER, 3);
        if (Forge.make(p, "q:" + p.getInventory().selected)) return "quirks for nothing";
        p.getInventory().add(new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse("worldkeepers:coin")), 34));
        if (!Forge.make(p, "q:" + p.getInventory().selected)) return "no quirks for coins";
        ItemStack now = p.getMainHandItem();
        return Quirks.of(now).isEmpty() || CombatSystem.tier(now) != 3 || now.getItem() != s.getItem() || Forge.carried(p, "worldkeepers:coin") != 0 ? "forge: " + now + " " + Quirks.of(now) : null;
    }

    public static String types(GameTestHelper t, ServerPlayer p) {
        Fighter f = Fighter.of(p);
        // Scythe: drags in, and cuts deeper when little is left.
        Zombie z = zombie(t, p, 3);
        ItemStack s = held(p, Type.SCYTHE);
        Moves.melee(p, s, (Weapon) s.getItem(), 0, false, 1);
        if (z.getDeltaMovement().z >= 0) return "scythe does not drag: " + z.getDeltaMovement();
        z.setHealth(100);
        if (Heavy.reap(z) < 1.8f) return "scythe does not reap";
        z.discard();
        // Gauntlets: grab, throw.
        z = zombie(t, p, 1.6);
        s = held(p, Type.GAUNTLETS);
        Moves.special(p, s, (Weapon) s.getItem());
        if (f.bag.get("held") != z) return "gauntlets hold nobody";
        Moves.act(p, s, (Weapon) s.getItem(), 0, false);
        if (f.bag.get("held") != null || z.getDeltaMovement().z < 1) return "gauntlets do not throw";
        z.discard();
        // Flail: whirl hurts all around, the head flies.
        z = zombie(t, p, -2);
        s = held(p, Type.FLAIL);
        Moves.holding(p, s, (Weapon) s.getItem(), 24);
        if (z.getHealth() >= 1000) return "flail does not whirl";
        Moves.release(p, s, (Weapon) s.getItem(), 40);
        z.discard();
        // Cannon: four shots, then nothing until one is loaded, and the kick.
        s = held(p, Type.CANNON);
        for (int i = 0; i < 4; i++) Moves.act(p, s, (Weapon) s.getItem(), 0, false);
        if (!s.get(CombatSystem.SHELLS).isEmpty()) return "cannon keeps shells: " + s.get(CombatSystem.SHELLS);
        if (p.getDeltaMovement().z >= 0) return "cannon does not kick";
        Heavy.load(p, s, (Weapon) s.getItem());
        f.now += 10;
        Heavy.load(p, s, (Weapon) s.getItem());
        f.now += 10;
        Heavy.early(p);
        Heavy.load(p, s, (Weapon) s.getItem());
        return s.get(CombatSystem.SHELLS).equals(List.of(1, 2, 1)) ? null : "beat is wrong: " + s.get(CombatSystem.SHELLS);
    }

    private static ItemStack held(ServerPlayer p, Type type) {
        ItemStack s = new ItemStack(CombatSystem.WEAPONS.values().stream().filter(w -> w.type == type && w.family.home == 0).findFirst().orElseThrow());
        p.setItemInHand(InteractionHand.MAIN_HAND, s);
        return s;
    }

    public static void struck(ServerPlayer p, LivingEntity by) {
        p.invulnerableTime = 0;
        Defence.before(p, by.damageSources().mobAttack(by), 4);
    }

    /** One family's gift, once. Returns what went wrong, or null. */
    public static String gift(ServerPlayer p, Family fam, Zombie z) {
        Weapon w = find(fam, Type.SWORD, Type.GREATSWORD);
        ItemStack s = new ItemStack(w);
        p.setItemInHand(InteractionHand.MAIN_HAND, s);
        Fighter f = Fighter.of(p);
        f.fall();
        float before = z.getHealth();
        if (fam instanceof Solheart || fam instanceof Wayfarer) {
            fam.charge(s, 100);
            if (!fam.swing(p, s, w.type, 0, false)) return "no burst";
            return z.getHealth() < before && fam.charge(s) == 0 ? null : "burst did not hurt or kept its charge";
        }
        if (fam instanceof Somnium) {
            fam.swing(p, s, w.type, 2, true);
            return f.bag("hanging", java.util.ArrayList::new).size() == 1 ? null : "no hanging swing";
        }
        if (fam instanceof Ossuary || fam instanceof Sovereign) {
            fam.kill(p, s, w.type, z);
            if (fam.memory(s).size() != 1) return "kill not remembered";
            fam.swing(p, s, w.type, 2, true);
            return fam.memory(s).isEmpty() && f.helpers.size() == 1 ? null : "nobody rose";
        }
        if (fam instanceof Lunaris) {
            for (int i = 0; i < 3; i++) Strike.hit(p, z, s, 5, false, p, net.minecraft.world.damagesource.DamageTypes.PLAYER_ATTACK);
            return z.hasEffect(MobEffects.SLOW_FALLING) ? null : "third hit did not lift";
        }
        if (fam instanceof Vanguard) {
            fam.hurt(p, s, w.type, z.damageSources().mobAttack(z), 4);
            return fam.memory(s).equals(List.of("strike")) ? null : "no notch: " + fam.memory(s);
        }
        if (fam instanceof Seraphic) {
            if (fam.hurt(p, s, w.type, z.damageSources().mobAttack(z), 3) != 2 || f.waiting.size() != 1) return "a third of the hit did not wait";
            fam.swing(p, s, w.type, 2, true);
            return f.waiting.isEmpty() ? null : "gold not used";
        }
        if (fam instanceof Paradox) {
            Weapon h = find(fam, Type.HAMMER, Type.HAMMER);
            ItemStack hs = new ItemStack(h);
            fam.blocked(p, hs, Type.HAMMER, z.damageSources().mobAttack(z), 10);
            if (f.waiting.size() != 1) return "blow not put off";
            fam.slam(p, hs, z.position(), 3, 0, 5);
            return f.waiting.isEmpty() && z.getHealth() < before ? null : "ground did not take it";
        }
        if (fam instanceof Genesis) {
            String metal = CombatSystem.FAMILIES.values().stream().filter(x -> !(x instanceof Genesis) && !(x instanceof Relic) && x.home > 0).map(x -> x.json.get("metal").getAsString()).findFirst().orElse("workshop:spring");
            s.set(CombatSystem.SEATS, List.of(metal, ""));
            if (Genesis.fits(metal) == null) return metal + " does not fit";
            return Genesis.act(p, metal, z.position(), z, 10) ? null : "seat did nothing";
        }
        return null;
    }

    private static Weapon find(Family fam, Type a, Type b) {
        return CombatSystem.WEAPONS.values().stream().filter(w -> w.family == fam && (w.type == a || w.type == b)).findFirst().orElseThrow();
    }

    public static boolean make(ServerPlayer p, String key) {
        return Forge.make(p, key);
    }

    public static void learn(ServerPlayer p) {
        Forge.learn(p);
    }

    public static void effects(ServerPlayer p) {
        Fighter f = Fighter.of(p);
        Hooks.EFFECTS.values().forEach(e -> {
            for (int i = 0; i < 40; i++) {
                f.now++;
                e.tick(p);
            }
            e.hurt(p, p.damageSources().inFire(), 3);
        });
    }
}
