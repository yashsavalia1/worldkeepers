package dev.worldkeepers.test;

import dev.worldkeepers.combat.*;
import dev.worldkeepers.core.Balance;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.core.Sched;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

import java.util.*;

public final class CombatTests implements FabricGameTest {
    static ServerPlayer player(GameTestHelper t) {
        for (int x = 0; x < 8; x++) for (int z = 0; z < 8; z++) t.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        BlockPos at = t.absolutePos(new BlockPos(3, 1, 2));
        p.moveTo(at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0);
        p.getInventory().clearContent();
        return p;
    }

    static void leave(ServerPlayer p) {
        p.server.getPlayerList().remove(p);
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 6000, batch = "weapons")
    public void everyWeaponInEveryWay(GameTestHelper t) {
        ServerPlayer p = player(t);
        // Relics have their own test below.
        List<Weapon> all = CombatSystem.WEAPONS.values().stream().filter(w -> !(w.family instanceof Relic)).toList();
        t.assertTrue(!all.isEmpty(), "no weapons");
        for (int i = 0; i < all.size() * 3; i++) {
            int n = i;
            t.runAfterDelay(1 + i * 4L, () -> {
                BlockPos at = t.absolutePos(new BlockPos(3, 1, 2));
                p.moveTo(at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0);
                p.setHealth(p.getMaxHealth());
                var z = Probe.zombie(t, p, 2);
                ItemStack s = new ItemStack(all.get(n / 3));
                s.set(CombatSystem.TIER, 6);
                Probe.use(p, s, n % 3);
                Probe.struck(p, z);
                if (n % 3 == 2) z.setHealth(1);
                Sched.in(14, z::discard);
            });
        }
        t.runAfterDelay(all.size() * 12L + 130, () -> {
            leave(p);
            t.succeed();
        });
    }

    /** One of a kind means the words as well. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void noTwoWeaponsShareAName(GameTestHelper t) {
        Map<String, String> seen = new HashMap<>();
        for (Weapon w : CombatSystem.WEAPONS.values()) for (String word : w.family instanceof Relic r ? new HashSet<>(List.of(w.name.toLowerCase(Locale.ROOT), r.skill.toLowerCase(Locale.ROOT))) : Set.of(w.name.toLowerCase(Locale.ROOT))) {
            String id = w.family.id + " " + w.type.id(), other = seen.put(word, id);
            t.assertTrue(other == null, "\"" + word + "\" belongs to " + other + " and to " + id);
        }
        t.succeed();
    }

    /** Every relic: the skill and every other moment, on dummies near and far. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 12000, batch = "relics")
    public void everyRelicSkill(GameTestHelper t) {
        ServerPlayer p = player(t);
        Deque<Weapon> all = new ArrayDeque<>(CombatSystem.WEAPONS.values().stream().filter(w -> w.family instanceof Relic).toList());
        tryRelic(t, p, p.position(), all, all.size(), new ArrayList<>());
    }

    private static void tryRelic(GameTestHelper t, ServerPlayer p, net.minecraft.world.phys.Vec3 home, Deque<Weapon> all, int count, List<String> dead) {
        Weapon w = all.poll();
        if (w == null) {
            leave(p);
            System.out.println("RELICS " + count + " tried, wrong " + dead);
            // Back in the test's own tick, the scheduler would swallow a failure.
            t.runAfterDelay(1, () -> {
                t.assertTrue(dead.isEmpty(), dead.toString());
                t.succeed();
            });
            return;
        }
        p.moveTo(home.x, home.y, home.z, 0, 5);
        p.setOnGround(true);
        p.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        p.setHealth(p.getMaxHealth());
        List<net.minecraft.world.entity.LivingEntity> dummies = new ArrayList<>(List.of(Probe.zombie(t, p, 2), Probe.zombie(t, p, 3.5), Probe.zombie(t, p, 5)));
        String wrong = ((Relic) w.family).works() ? Probe.relic(p, new ItemStack(w), dummies.getFirst()) : "no Power added";
        boolean again = Probe.NOTHING.equals(wrong);
        if (!again && wrong != null) dead.add(w.name + ": " + wrong);
        // Some need something first, such as arrows in the air. They get it, and then have to work.
        if (again) Sched.in(24, () -> {
            dummies.forEach(net.minecraft.world.entity.Entity::discard);
            // Down, because shots stop at the edge of the loaded chunk.
            p.moveTo(home.x, home.y, home.z, 0, 60);
            p.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
            Probe.use(p, new ItemStack(w), 1);
        });
        // Others count blows, one a tick.
        for (int i = 0; again && i < 4; i++) Sched.in(44 + i * 4, () -> {
            dummies.add(Probe.zombie(t, p, 3));
            Probe.land(p, dummies.getLast());
        });
        if (again) Sched.in(60, () -> {
            dummies.add(Probe.zombie(t, p, 3));
            if (!Probe.skill(p)) dead.add(w.name + ": the skill did nothing, twice");
        });
        Sched.in(again ? 80 : 20, () -> {
            dummies.forEach(net.minecraft.world.entity.Entity::discard);
            tryRelic(t, p, home, all, count, dead);
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "line")
    public void descendingLine(GameTestHelper t) {
        ServerPlayer p = player(t);
        try {
            p.moveTo(p.getX(), p.getY() + 16.2, p.getZ(), 0, 30);
            p.setOnGround(false);
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(CombatSystem.WEAPONS.get("empty_throne:first_line")));
            t.assertTrue(Probe.skill(p), "no descending path through open air");
            BlockPos under = BlockPos.containing(p.position().add(p.getLookAngle().scale(10))).below();
            t.assertTrue(t.getLevel().getBlockState(under).is(Blocks.BARRIER), "no footing ten blocks along the line");
        } finally {
            leave(p);
        }
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200, batch = "newtypes")
    public void scytheGauntletsFlailCannon(GameTestHelper t) {
        ServerPlayer p = player(t);
        String wrong = Probe.types(t, p);
        t.runAfterDelay(120, () -> {
            leave(p);
            t.assertTrue(wrong == null, wrong);
            t.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400, batch = "quirks")
    public void quirks(GameTestHelper t) {
        ServerPlayer p = player(t);
        p.getAbilities().instabuild = false;
        String wrong = Probe.quirks(t, p);
        t.runAfterDelay(150, () -> {
            leave(p);
            t.assertTrue(wrong == null, wrong);
            t.succeed();
        });
    }

    /** Once carried, always remembered, and made again at the tier it had. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "lostrelic")
    public void lostRelicComesBack(GameTestHelper t) {
        ServerPlayer p = player(t);
        p.getAbilities().instabuild = false;
        for (var e : CombatSystem.WEAPONS.entrySet()) {
            if (!(e.getValue().family instanceof Relic)) continue;
            p.getInventory().clearContent();
            p.getInventory().add(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("worldkeepers:coin")), 64));
            Probe.supplies(p);
            t.assertTrue(Probe.option(p, "w:" + e.getKey()) == null, e.getKey() + " offered to somebody who never had it");
            ItemStack s = new ItemStack(e.getValue());
            s.set(CombatSystem.TIER, 5);
            p.getInventory().add(s);
            Probe.look(p);
            t.assertTrue(Probe.option(p, "w:" + e.getKey()) == null, e.getKey() + " offered twice");
            p.getInventory().clearOrCountMatchingItems(x -> x.is(e.getValue()), -1, p.inventoryMenu.getCraftSlots());
            t.assertTrue(Probe.make(p, "w:" + e.getKey()), e.getKey() + " cannot be made again");
            ItemStack again = p.getInventory().items.stream().filter(x -> x.is(e.getValue())).findFirst().orElse(ItemStack.EMPTY);
            t.assertTrue(CombatSystem.tier(again) == 5, e.getKey() + " came back worse");
        }
        leave(p);
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "gifts")
    public void everyFamilyDoesItsThing(GameTestHelper t) {
        ServerPlayer p = player(t);
        for (Family f : CombatSystem.FAMILIES.values()) {
            if (f instanceof Relic) continue;
            var z = Probe.zombie(t, p, 1.8);
            String wrong = Probe.gift(p, f, z);
            z.discard();
            t.assertTrue(wrong == null, f.id + ": " + wrong);
        }
        leave(p);
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "forge")
    public void forgeAndUpgrade(GameTestHelper t) {
        ServerPlayer p = player(t);
        p.getAbilities().instabuild = false;
        String id = CombatSystem.WEAPONS.keySet().stream().filter(k -> k.startsWith("worldkeepers:")).findFirst().orElseThrow();
        t.assertFalse(Probe.make(p, "w:" + id), "made from nothing");
        p.getInventory().add(new ItemStack(Items.IRON_INGOT, 4));
        p.getInventory().add(new ItemStack(Items.STICK, 2));
        t.assertTrue(Probe.make(p, "w:" + id), "not made");
        ItemStack s = p.getInventory().items.stream().filter(x -> x.getItem() instanceof Weapon).findFirst().orElseThrow();
        t.assertTrue(p.getInventory().countItem(Items.IRON_INGOT) == 0, "iron not used");
        s.set(DataComponents.CUSTOM_NAME, Component.literal("Bess"));
        s.set(CombatSystem.CHARGE, 50);
        int slot = p.getInventory().items.indexOf(s);
        Family from = CombatSystem.FAMILIES.values().stream().filter(f -> f.home == 1 && !(f instanceof Relic)).findFirst().orElseThrow();
        String key = "u:" + slot + ":" + from.id;
        t.assertFalse(Probe.make(p, key), "upgraded for nothing");
        for (String k : new String[]{"metal", "boss", "puzzle"}) p.getInventory().add(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(from.json.get(k).getAsString())), 8));
        t.assertTrue(Probe.make(p, key), "not upgraded");
        ItemStack now = p.getInventory().getItem(slot);
        t.assertTrue(CombatSystem.tier(now) == 1 && now.getOrDefault(CombatSystem.CHARGE, 0) == 50 && now.getHoverName().getString().equals("Bess"), "upgrade lost data");
        t.assertTrue(Forge.lock(3, k -> Facts.UNKNOWN) != null && Forge.lock(3, k -> k.endsWith("resolved_act1") ? "2" : Facts.UNKNOWN) == null, "tier lock");
        leave(p);
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "armour")
    public void armourAndAccessories(GameTestHelper t) {
        for (int act = 1; act <= 4; act++) {
            // Matching gear lets the same share through in every act.
            double base = Balance.enemyDamage(act, "normal") * Armour.taken(Armour.Weight.HEAVY, Balance.tier(act), true);
            t.assertTrue(Math.abs(base - 3.5 * 1.2 * .5) < .01, "act " + act + ": " + base);
            t.assertTrue(Armour.stops(Armour.Weight.HEAVY, Balance.tier(act)).equals(Math.round(100 - 100 * Armour.taken(Armour.Weight.HEAVY, Balance.tier(act), true)) + "%"), "the label lies");
            t.assertTrue(Armour.taken(Armour.Weight.HEAVY, Balance.tier(act) - 1, true) > Armour.taken(Armour.Weight.HEAVY, Balance.tier(act), true), "better gear");
        }
        ServerPlayer p = player(t);
        t.assertTrue(CombatSystem.weight(p).isEmpty(), "naked");
        var pieces = Armour.ALL.values().stream().filter(a -> a.weight == Armour.Weight.HEAVY).limit(3).toList();
        pieces.forEach(a -> p.setItemSlot(a.getEquipmentSlot(), new ItemStack(a)));
        t.assertTrue(CombatSystem.weight(p).equals("heavy"), "three pieces make a set");
        if (!Accessories.ALL.isEmpty()) {
            var a = Accessories.ALL.values().iterator().next();
            p.getInventory().setItem(5, new ItemStack(a));
            t.assertTrue(CombatSystem.equip(p, 5, -1) && CombatSystem.has(p, a.effect) && p.getInventory().getItem(5).isEmpty(), "not worn");
            t.assertTrue(Accessories.ids(p).contains(a.id), "not worn");
            t.assertTrue(CombatSystem.unequip(p, Accessories.ids(p).indexOf(a.id)) && p.getInventory().countItem(a) == 1 && !CombatSystem.has(p, a.effect), "not taken off");
        }
        Probe.effects(p);
        leave(p);
        t.succeed();
    }

    /** The game's own sets protect from our creatures like a Basic set and never better than ours of the same stage, and say so. From others they protect as ever. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "armour")
    public void vanillaArmour(GameTestHelper t) {
        ServerPlayer p = player(t);
        var foe = dev.worldkeepers.mob.MobSystem.spawn(t.getLevel(), "firstmark:candlesnipe", t.absolutePos(new BlockPos(2, 1, 2)));
        var ours = t.getLevel().damageSources().mobAttack(foe);
        var other = t.getLevel().damageSources().mobAttack(net.minecraft.world.entity.EntityType.ZOMBIE.create(t.getLevel()));
        String[] sets = {"iron", "diamond", "netherite"};
        float last = 10;
        for (int i = 0; i < 3; i++) {
            for (String part : List.of("helmet", "chestplate", "leggings", "boots")) {
                ItemStack s = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.withDefaultNamespace(sets[i] + "_" + part)));
                p.setItemSlot(p.getEquipmentSlotForItem(s), s);
            }
            // Attributes of worn things arrive with the next tick.
            p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR).setBaseValue(i == 0 ? 15 : 20);
            float left = Armour.left(p, ours, 10), set = 10 * Armour.taken(Armour.Weight.MEDIUM, i, true);
            t.assertTrue(left >= set - .01 && left < last, sets[i] + " lets " + left + " of 10 through, ours of that stage " + set);
            t.assertTrue(i > 0 || Math.abs(left - set) < .01, "iron is not like a Basic set: " + left + ", " + set);
            t.assertTrue(Armour.absorb(p, other, 10) == null, sets[i] + " changed against others");
            String says = Armour.label(p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).getItem());
            t.assertTrue(says != null && says.contains(Math.round(100 - 10 * left) + "%"), sets[i] + " says " + says + " and lets " + left + " of 10 through");
            last = left;
        }
        t.assertTrue(Armour.label(Items.ELYTRA) == null && Armour.label(Armour.ALL.values().iterator().next()) == null, "a line where none belongs");
        foe.discard();
        leave(p);
        t.succeed();
    }

    private static final Map<UUID, Integer> KNOCKS = new HashMap<>();

    /** Blocks on the list hear every weapon exactly once a blow, near and far. Others hear nothing. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 500, batch = "answers")
    public void blocksAnswerToWeapons(GameTestHelper t) {
        ServerPlayer p = player(t);
        net.fabricmc.fabric.api.event.player.AttackBlockCallback.EVENT.register((who, level, hand, pos, side) -> {
            KNOCKS.merge(who.getUUID(), 1, Integer::sum);
            return net.minecraft.world.InteractionResult.PASS;
        });
        CombatSystem.ANSWERS.add("minecraft:chiseled_boo*");
        StringBuilder wrong = new StringBuilder();
        List<String> types = List.of("sword", "hammer", "spear", "gauntlets", "bow", "staff", "spellbook", "throwing");
        for (int i = 0; i < types.size() * 3; i++) {
            String type = types.get(i / 3);
            int far = i % 3 == 1 ? 7 : 3, want = i % 3 == 2 ? 0 : 1;
            boolean shoots = types.indexOf(type) > 3;
            t.runAfterDelay(1 + i * 14L, () -> {
                for (int z = 3; z < 12; z++) for (int y = 1; y < 5; y++) for (int x = 2; x < 5; x++) t.setBlock(new BlockPos(x, y, z), z == 2 + far ? want == 0 ? Blocks.STONE : Blocks.CHISELED_BOOKSHELF : Blocks.AIR);
                BlockPos at = t.absolutePos(new BlockPos(3, 1, 2));
                p.moveTo(at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0);
                KNOCKS.remove(p.getUUID());
                ItemStack s = new ItemStack(CombatSystem.WEAPONS.get("worldkeepers:keeper_" + type));
                if (type.equals("bow")) Probe.loose(p, s);
                else Probe.swing(p, s);
                Sched.in(12, () -> {
                    int heard = KNOCKS.getOrDefault(p.getUUID(), 0);
                    if (type.equals("sword") && (Probe.digs(p) > 0) != (want == 0)) wrong.append("a sword that digs at ").append(far).append(want == 0 ? " on stone" : "").append(", ");
                    if (heard != (far == 7 && !shoots ? 0 : want)) wrong.append(type).append(" at ").append(far).append(want == 0 ? " on stone" : "").append(": ").append(heard).append(", ");
                });
            });
        }
        t.runAfterDelay(types.size() * 42L + 20, () -> {
            CombatSystem.ANSWERS.remove("minecraft:chiseled_boo*");
            leave(p);
            t.assertTrue(wrong.isEmpty(), wrong.toString());
            t.succeed();
        });
    }

    /** A bow is for shooting: hitting somebody with the wood must not beat a sword. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200, batch = "bow_wood")
    public void aBowIsNoClub(GameTestHelper t) {
        ServerPlayer p = player(t);
        Map<Type, Float> lost = new EnumMap<>(Type.class);
        List<Type> types = List.of(Type.SWORD, Type.BOW, Type.CROSSBOW);
        for (int i = 0; i < types.size(); i++) {
            Type type = types.get(i);
            t.runAfterDelay(1 + i * 30L, () -> {
                BlockPos at = t.absolutePos(new BlockPos(3, 1, 2));
                p.moveTo(at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0);
                var z = Probe.zombie(t, p, 2);
                float full = z.getHealth();
                Probe.swing(p, new ItemStack(CombatSystem.WEAPONS.get("worldkeepers:keeper_" + type.id())));
                Sched.in(12, () -> {
                    lost.put(type, full - z.getHealth());
                    z.discard();
                });
            });
        }
        t.runAfterDelay(100, () -> {
            leave(p);
            t.assertTrue(lost.get(Type.SWORD) > 0 && lost.get(Type.BOW) <= lost.get(Type.SWORD) && lost.get(Type.CROSSBOW) <= lost.get(Type.SWORD), "by hand: " + lost);
            t.succeed();
        });
    }

    /** A dummy everybody takes for a very big one, or an ordinary one. */
    private static net.minecraft.world.entity.monster.Zombie enemy(GameTestHelper t, ServerPlayer p, double ahead, boolean big) {
        var z = Probe.zombie(t, p, ahead);
        if (!big) z.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(20);
        return z;
    }

    /** How much of so many heals of five arrives. Afterwards the player is whole, so that nothing heals by itself. */
    private static float healed(ServerPlayer p, int times) {
        float sum = 0;
        for (int i = 0; i < times; i++) {
            p.setHealth(1);
            p.heal(5);
            sum += p.getHealth() - 1;
        }
        p.setHealth(p.getMaxHealth());
        return sum;
    }

    private static void between(GameTestHelper t, double low, double high, double is, String what) {
        t.assertTrue(is >= low && is <= high, what + ": " + is + " and not " + low + " to " + high);
    }

    /** Alone in its batch: a very big one of another test nearby would count. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 900, batch = "reserve")
    public void healingRunsDry(GameTestHelper t) {
        ServerPlayer a = player(t), b = player(t);
        var small = enemy(t, a, 3, false);
        between(t, 100, 100, healed(a, 20), "near an ordinary one");
        var big = new net.minecraft.world.entity.LivingEntity[1];
        t.runAfterDelay(1, () -> big[0] = enemy(t, a, 4, true));
        t.runAfterDelay(20, () -> {
            float bar = a.getMaxHealth();
            between(t, bar, bar + .5, healed(a, 20), "the first bar");
            between(t, 0, .1, healed(a, 5), "a dry reserve");
            // Everybody has their own.
            between(t, 15, 15, healed(b, 3), "the friend");
        });
        // Nobody heals for longer than it takes to forget. A quarter of a minute brings back 15 percent.
        t.runAfterDelay(320, () -> between(t, a.getMaxHealth() * .14, a.getMaxHealth() * .16, healed(a, 20), "after fifteen seconds"));
        // What the game gives for the victory comes in the same tick and is not held back.
        t.runAfterDelay(321, () -> {
            big[0].setHealth(0);
            between(t, 100, 100, healed(a, 20), "the reward for a dead one");
            big[0].discard();
        });
        var boss = new dev.worldkeepers.mob.WkMob[1];
        t.runAfterDelay(330, () -> {
            boss[0] = dev.worldkeepers.mob.MobSystem.spawn(t.getLevel(), "buried_sun:mother_soot", t.absolutePos(new BlockPos(4, 2, 6)));
            boss[0].setNoAi(true);
            boss[0].begin(a);
        });
        t.runAfterDelay(350, () -> {
            between(t, a.getMaxHealth(), a.getMaxHealth() + .5, healed(a, 20), "the next fight");
            between(t, 0, .1, healed(a, 5), "dry again");
            boss[0].finish(a);
            between(t, 100, 100, healed(a, 20), "the reward for one on its knees");
            boss[0].discard();
            big[0] = enemy(t, a, 4, true);
        });
        // Whoever only runs away from it gets nothing for that.
        t.runAfterDelay(370, () -> {
            healed(a, 20);
            a.moveTo(a.getX(), a.getY(), a.getZ() + 100, 0, 0);
        });
        t.runAfterDelay(390, () -> between(t, 0, a.getMaxHealth() * .02, healed(a, 5), "running away"));
        t.runAfterDelay(620, () -> {
            between(t, 100, 100, healed(a, 20), "long after the fight");
            big[0].discard();
            small.discard();
            leave(a);
            leave(b);
            t.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100, batch = "worn")
    public void wornThingsStopHalfOfAVeryBigHit(GameTestHelper t) {
        ServerPlayer p = player(t);
        for (String id : List.of("toolbox:snail_house", "toolbox:chattering_teeth", "toolbox:rubber_duck", "toolbox:slipped_second", "museum:white_gloves")) {
            p.getInventory().setItem(5, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id))));
            t.assertTrue(CombatSystem.equip(p, 5, -1), id + " cannot be worn with the others");
        }
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        p.setShiftKeyDown(true);
        // Behind the player, for the teeth.
        var big = enemy(t, p, -2, true);
        var small = enemy(t, p, -2, false);
        t.runAfterDelay(12, () -> {
            float least = 99, most = 0;
            for (int i = 0; i < 60; i++) {
                float left = Defence.before(p, p.damageSources().mobAttack(big), 30);
                least = Math.min(least, left);
                most = Math.max(most, left);
            }
            between(t, 15, 15, least, "of thirty from a very big one");
            between(t, 15, 15, most, "of thirty from a very big one, at best");
            between(t, 0, 7, Defence.before(p, p.damageSources().mobAttack(small), 30), "of thirty from an ordinary one");
            String wrong = Probe.repairs(t, p, big, small);
            leave(p);
            t.assertTrue(wrong.isEmpty(), wrong);
            t.succeed();
        });
    }

    /** Once in minutes something worn saves a life. Not from a blow that armour turns into a scratch, and then whoever strikes. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100, batch = "saved")
    public void savedFromDeathAndNothingLess(GameTestHelper t) {
        for (String id : List.of("toolbox:second_sunrise", "seventh_expedition:spare_hat")) {
            ServerPlayer p = player(t);
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            Armour.ALL.values().stream().filter(a -> a.weight == Armour.Weight.HEAVY).limit(4).forEach(a -> p.setItemSlot(a.getEquipmentSlot(), new ItemStack(a)));
            p.getInventory().setItem(5, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id))));
            t.assertTrue(CombatSystem.equip(p, 5, -1), id + " cannot be worn");
            var big = enemy(t, p, 3, true);
            Sched.in(12, () -> {
                p.setHealth(10);
                float scratch = Defence.before(p, p.damageSources().mobAttack(big), 11);
                float health = p.getHealth(), deadly = Defence.before(p, p.damageSources().mobAttack(big), 200), after = p.getHealth();
                big.discard();
                leave(p);
                t.runAfterDelay(1, () -> {
                    t.assertTrue(scratch == 11 && health == 10, id + " is used up by a scratch: " + scratch + ", " + health);
                    t.assertTrue(deadly < after, id + " does not save: " + deadly + " of " + after);
                });
            });
        }
        t.runAfterDelay(40, t::succeed);
    }

    /** What a worn thing gives ends with it. What came from somewhere else stays. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void nothingStaysBehind(GameTestHelper t) {
        ServerPlayer p = player(t);
        var pin = Accessories.ALL.values().stream().filter(a -> a.effect.equals("vanilla:night_vision")).findFirst().orElseThrow();
        p.getInventory().setItem(5, new ItemStack(pin));
        t.assertTrue(CombatSystem.equip(p, 5, -1), "not worn");
        t.runAfterDelay(12, () -> {
            t.assertTrue(p.hasEffect(MobEffects.NIGHT_VISION), "does nothing");
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 100));
            CombatSystem.unequip(p, Accessories.ids(p).indexOf(pin.id));
        });
        t.runAfterDelay(24, () -> {
            boolean gone = !p.hasEffect(MobEffects.NIGHT_VISION), kept = p.hasEffect(MobEffects.MOVEMENT_SPEED);
            leave(p);
            t.assertTrue(gone, "the potion stays");
            t.assertTrue(kept, "took the potion of something else");
            t.succeed();
        });
    }

    /** With a weapon in hand the game never attacks a block. A block that answers to a hit must hear of the swing. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void weaponsHitTargets(GameTestHelper t) {
        ServerPlayer p = player(t);
        String silent = "";
        for (String id : List.of("firstmark:good_ladle", "worldkeepers:keeper_sword", "worldkeepers:keeper_staff")) {
            Keeper.of(p).flag("firstmark:target_bow", false);
            BlockPos at = BlockPos.containing(p.getEyePosition().add(p.getLookAngle().scale(2)));
            var before = t.getLevel().getBlockState(at);
            t.getLevel().setBlockAndUpdate(at, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("firstmark:target_bow")).defaultBlockState());
            Probe.swing(p, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id))));
            if (!Keeper.of(p).flag("firstmark:target_bow")) silent += " " + id;
            t.getLevel().setBlockAndUpdate(at, before);
        }
        leave(p);
        t.assertTrue(silent.isEmpty(), "the target does not feel" + silent);
        t.succeed();
    }
}
