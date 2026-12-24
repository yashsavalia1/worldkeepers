package dev.worldkeepers.test;

import dev.worldkeepers.combat.*;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Design;
import dev.worldkeepers.enchanting.*;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EnchantingTableBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** One picks what one wants, pays what the plan says, and it works in our fighting. */
public final class EnchantingTests implements FabricGameTest {
    private static ItemStack weapon(Type type) {
        return new ItemStack(CombatSystem.WEAPONS.values().stream().filter(w -> w.type == type).findFirst().orElseThrow());
    }

    private static ItemStack with(GameTestHelper t, ItemStack s, Object... on) {
        for (int i = 0; i < on.length; i += 2) s.enchant(Enchants.holder(t.getLevel().registryAccess(), Enchants.named((String) on[i])), (Integer) on[i + 1]);
        return s;
    }

    private static Map<ResourceLocation, Integer> want(Object... on) {
        Map<ResourceLocation, Integer> out = new HashMap<>();
        for (int i = 0; i < on.length; i += 2) out.put(Enchants.named((String) on[i]).id(), (Integer) on[i + 1]);
        return out;
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void theListIsTheOneOfThePlan(GameTestHelper t) {
        List<String> bad = new ArrayList<>();
        var all = t.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT);
        int n = Content.list(Design.section("enchants"), "basic").size() + Content.list(Design.section("enchants"), "special").size();
        if (Enchants.ALL.size() != n) bad.add(Enchants.ALL.size() + " instead of " + n);
        for (Enchants.Entry e : Enchants.ALL.values()) {
            var x = all.get(e.id());
            if (x == null) bad.add(e.id() + " is missing");
            else if (e.levels() > 1 && x.getMinCost(1) > 20) bad.add(e.id() + " gives back more experience than it costs");
            else if (x.getMaxLevel() != e.levels() || !x.description().getString().equals(e.name())) bad.add(e.id() + " is " + x.description().getString() + " up to " + x.getMaxLevel());
        }
        for (ResourceLocation id : all.keySet()) if (id.getNamespace().equals("enchantplus") && !Enchants.ALL.containsKey(id)) bad.add(id + " should be gone");
        for (ResourceLocation id : all.keySet()) if (Enchants.gives(id).isEmpty()) bad.add(id + " has no text for the tooltip");
        for (var w : CombatSystem.WEAPONS.entrySet()) {
            Set<String> fits = new TreeSet<>(), plan = new TreeSet<>();
            Enchants.fits(t.getLevel().registryAccess(), new ItemStack(w.getValue())).forEach(e -> fits.add(e.name()));
            Enchants.ALL.values().stream().filter(e -> e.kinds().contains(w.getValue().type.id())).forEach(e -> plan.add(e.name()));
            if (!fits.equals(plan) || plan.isEmpty()) bad.add(w.getKey() + " takes " + fits);
        }
        for (var x : Content.list(Design.section("enchants"), "gear")) if (Enchants.ALL.values().stream().noneMatch(e -> e.kinds().contains(x.getAsString()))) bad.add(x + " takes nothing");
        t.assertTrue(bad.isEmpty(), bad.toString());
        t.succeed();
    }

    /** All 81 of the plan take what the set weapon of their kind takes, in the menu and from a book at the Anvil. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void extraWeaponsTakeWhatASetWeaponTakes(GameTestHelper t) {
        var access = t.getLevel().registryAccess();
        ServerPlayer p = CombatTests.player(t);
        p.getAbilities().instabuild = false;
        List<String> bad = new ArrayList<>();
        int n = 0;
        for (var world : Design.section("rare").entrySet()) for (var x : world.getValue().getAsJsonArray()) {
            n++;
            String id = Content.str(x.getAsJsonObject(), "id", ""), kind = Content.str(x.getAsJsonObject(), "kind", "");
            ItemStack extra = new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)));
            if (!(extra.getItem() instanceof Weapon w) || !w.type.id().equals(kind) || !Sets.worldOf(extra).isEmpty()) {
                bad.add(id + " is no extra " + kind);
                continue;
            }
            ItemStack set = CombatSystem.WEAPONS.values().stream().filter(s -> s.type == w.type).map(ItemStack::new).filter(s -> !Sets.worldOf(s).isEmpty()).findFirst().orElse(ItemStack.EMPTY);
            List<Enchants.Entry> fits = Enchants.fits(access, extra);
            if (set.isEmpty() || fits.isEmpty() || !fits.equals(Enchants.fits(access, set))) bad.add(id + " takes " + fits.size() + ", a set " + kind + " " + Enchants.fits(access, set).size());
            AnvilMenu a = new AnvilMenu(1, p.getInventory(), ContainerLevelAccess.create(t.getLevel(), t.absolutePos(BlockPos.ZERO)));
            a.getSlot(0).set(extra);
            if (fits.isEmpty()) continue;
            Enchants.Entry e = fits.getLast();
            a.getSlot(1).set(Enchanting.book(access, e.name(), 99));
            if (Enchants.level(a.getSlot(2).getItem(), e.id()) != e.levels() || a.getCost() != 0) bad.add(id + " takes no book of " + e.name());
        }
        CombatTests.leave(p);
        t.assertTrue(n == 81 && bad.isEmpty(), n + " extra weapons, " + bad);
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void costsAndBookshelves(GameTestHelper t) {
        ServerPlayer p = CombatTests.player(t);
        p.getAbilities().instabuild = false;
        p.getInventory().clearContent();
        BlockPos at = t.absolutePos(new BlockPos(3, 2, 3));
        t.getLevel().setBlockAndUpdate(at, Blocks.ENCHANTING_TABLE.defaultBlockState());
        p.teleportTo(at.getX() + .5, at.getY() + 1, at.getZ() + .5);
        t.getLevel().getBlockState(at).useWithoutItem(t.getLevel(), p, new BlockHitResult(Vec3.atCenterOf(at), net.minecraft.core.Direction.UP, at, false));
        t.assertTrue(p.containerMenu instanceof EnchantMenu, "the table opens " + p.containerMenu.getClass().getSimpleName());
        EnchantMenu m = (EnchantMenu) p.containerMenu;
        ItemStack sword = weapon(Type.SWORD);
        p.getInventory().setItem(0, sword);
        m.quickMoveStack(p, 28);
        t.assertTrue(m.item().is(sword.getItem()) && p.getInventory().getItem(0).isEmpty(), "the sword is not in the slot");
        p.setExperienceLevels(50);
        t.assertTrue(m.shelves() == 0, m.shelves() + " shelves");
        t.assertTrue("shelves".equals(m.enchant(p, want("Sharpness", 2))), "level 2 without shelves");
        t.assertTrue(m.enchant(p, want("Sharpness", 1, "Looting", 1)) == null && p.experienceLevel == 48, "two first levels leave " + p.experienceLevel);
        for (int i = 0; i < 15; i++) t.getLevel().setBlockAndUpdate(at.offset(EnchantingTableBlock.BOOKSHELF_OFFSETS.get(i)), Blocks.BOOKSHELF.defaultBlockState());
        m.broadcastChanges();
        t.assertTrue(m.shelves() == 15, m.shelves() + " shelves of 15");
        p.setExperienceLevels(29);
        t.assertTrue("level".equals(m.enchant(p, want("Sharpness", 5, "Looting", 1))), "the highest with level 29");
        p.setExperienceLevels(30);
        t.assertTrue(m.enchant(p, want("Sharpness", 5, "Looting", 1)) == null && p.experienceLevel == 27, "only the new one costs, left " + p.experienceLevel);
        t.assertTrue(Enchanting.level(m.item(), "Sharpness") == 5 && Enchanting.level(m.item(), "Looting") == 1, "wrong levels");
        t.assertTrue(m.enchant(p, want("Sharpness", 5)) == null && p.experienceLevel == 27 && Enchanting.level(m.item(), "Looting") == 0, "taking off is free");
        p.setExperienceLevels(60);
        t.assertTrue("highest".equals(m.enchant(p, want("Sharpness", 6))) && p.experienceLevel == 60, "six");
        m.quickMoveStack(p, 0);
        ItemStack pick = new ItemStack(Items.DIAMOND_PICKAXE);
        p.getInventory().setItem(8, pick);
        m.quickMoveStack(p, 36);
        p.setExperienceLevels(60);
        t.assertTrue("apart".equals(m.enchant(p, want("Fortune", 1, "Silk Touch", 1))), "Fortune and Silk Touch");
        p.closeContainer();
        CombatTests.leave(p);
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void booksAreFreeAtTheAnvil(GameTestHelper t) {
        ServerPlayer p = CombatTests.player(t);
        p.getAbilities().instabuild = false;
        p.setExperienceLevels(0);
        AnvilMenu a = new AnvilMenu(1, p.getInventory(), ContainerLevelAccess.create(t.getLevel(), t.absolutePos(BlockPos.ZERO)));
        a.getSlot(0).set(with(t, weapon(Type.BOW), "Power", 2, "Looting", 3));
        a.getSlot(1).set(Enchanting.book(t.getLevel().registryAccess(), "Exploding Shot", 99));
        ItemStack out = a.getSlot(2).getItem();
        t.assertTrue(a.getCost() == 0 && a.getSlot(2).mayPickup(p), "costs " + a.getCost());
        t.assertTrue(Enchanting.level(out, "Exploding Shot") == 4 && Enchanting.level(out, "Power") == 2, "result " + out);
        ItemStack chest = new ItemStack(Items.DIAMOND_CHESTPLATE);
        chest.setDamageValue(300);
        for (Enchants.Entry e : Enchants.fits(t.getLevel().registryAccess(), chest)) chest.enchant(Enchants.holder(t.getLevel().registryAccess(), e), e.levels());
        a.getSlot(0).set(new ItemStack(Items.DIAMOND_CHESTPLATE));
        a.getSlot(1).set(chest);
        t.assertTrue(a.getCost() > 0 && a.getCost() < 40 && a.getSlot(2).hasItem(), "two chestplates cost " + a.getCost());
        t.assertTrue(Enchanting.books(t.getLevel().registryAccess(), "firstmark/fort").size() == 1, "no book in the fort");
        ItemStack old = with(t, weapon(Type.SWORD), "Sharpness", 5, "Long Reach", 2), now = with(t, weapon(Type.SWORD), "Sharpness", 1);
        Enchanting.move(old, now);
        t.assertTrue(Enchanting.level(now, "Sharpness") == 5 && Enchanting.level(now, "Long Reach") == 2 && !old.isEnchanted(), "moved " + now);
        ItemStack silk = with(t, new ItemStack(Items.DIAMOND_PICKAXE), "Silk Touch", 1, "Efficiency", 2), lucky = with(t, new ItemStack(Items.DIAMOND_PICKAXE), "Fortune", 1);
        Enchanting.move(silk, lucky);
        t.assertTrue(Enchanting.level(silk, "Silk Touch") == 1 && Enchanting.level(silk, "Efficiency") == 0 && Enchanting.level(lucky, "Efficiency") == 2, "what cannot move stays: " + silk + " " + lucky);
        CombatTests.leave(p);
        t.succeed();
    }

    /** The forge offers to move the enchantments of an old set weapon to the same kind of a newer set, and only to that. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void theForgeMovesThem(GameTestHelper t) {
        ServerPlayer p = CombatTests.player(t);
        p.getAbilities().instabuild = false;
        List<Weapon> kind = CombatSystem.WEAPONS.values().stream().filter(w -> !Sets.worldOf(new ItemStack(w)).isEmpty()).toList();
        Weapon low = kind.stream().min(Comparator.comparingInt(w -> Design.layer(Sets.worldOf(new ItemStack(w))))).orElseThrow();
        Weapon high = kind.stream().filter(w -> w.type == low.type && Design.layer(Sets.worldOf(new ItemStack(w))) > Design.layer(Sets.worldOf(new ItemStack(low)))).findFirst().orElseThrow();
        ItemStack old = new ItemStack(low), now = new ItemStack(high);
        Enchants.Entry e = Enchants.fits(t.getLevel().registryAccess(), old).getFirst();
        old.enchant(Enchants.holder(t.getLevel().registryAccess(), e), e.levels());
        p.getInventory().setItem(3, old);
        p.getInventory().setItem(4, now);
        var jobs = Forge.jobs(p, dev.worldkeepers.core.Keeper.of(p).tag()).stream().filter(j -> j.key().startsWith("move:")).toList();
        t.assertTrue(jobs.size() == 1 && jobs.getFirst().cost().isEmpty() && Enchants.level(jobs.getFirst().then(), e.id()) == e.levels(), "jobs " + jobs);
        t.assertTrue(Probe.make(p, jobs.getFirst().key()), "the forge does not do it");
        t.assertTrue(Enchants.level(p.getInventory().getItem(4), e.id()) == e.levels() && !p.getInventory().getItem(3).isEnchanted(), "not moved");
        t.assertTrue(Forge.jobs(p, dev.worldkeepers.core.Keeper.of(p).tag()).stream().noneMatch(j -> j.key().startsWith("move:")), "still something to move");
        CombatTests.leave(p);
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void theTownFillsItsShelves(GameTestHelper t) {
        ServerPlayer p = CombatTests.player(t);
        p.getAbilities().instabuild = false;
        BlockPos table = t.absolutePos(new BlockPos(1, 2, 1)), shelf = table.east(3);
        t.getLevel().setBlockAndUpdate(table, Town.TABLE.defaultBlockState());
        t.getLevel().setBlockAndUpdate(shelf, Town.SHELF.defaultBlockState());
        p.teleportTo(table.getX() + .5, table.getY() + 1, table.getZ() + .5);
        Runnable open = () -> t.getLevel().getBlockState(table).useWithoutItem(t.getLevel(), p, new BlockHitResult(Vec3.atCenterOf(table), net.minecraft.core.Direction.UP, table, false));
        open.run();
        int before = ((EnchantMenu) p.containerMenu).shelves();
        t.assertTrue(before == 5, "a town starts with " + before);
        ItemStack books = new ItemStack(Items.BOOKSHELF, 2);
        p.setItemInHand(InteractionHand.MAIN_HAND, books);
        var hit = new BlockHitResult(Vec3.atCenterOf(shelf), net.minecraft.core.Direction.UP, shelf, false);
        t.getLevel().getBlockState(shelf).useItemOn(books, t.getLevel(), p, InteractionHand.MAIN_HAND, hit);
        t.getLevel().getBlockState(shelf).useItemOn(books, t.getLevel(), p, InteractionHand.MAIN_HAND, hit);
        open.run();
        t.assertTrue(((EnchantMenu) p.containerMenu).shelves() == 6 && books.getCount() == 1, "one more gives " + ((EnchantMenu) p.containerMenu).shelves());
        for (Block b : new Block[]{Town.TABLE, Town.ANVIL, Town.SHELF}) t.assertTrue(b.defaultDestroyTime() < 0, b + " can be broken");
        p.closeContainer();
        CombatTests.leave(p);
        t.succeed();
    }

    private static LivingEntity dummy(GameTestHelper t, double x) {
        Mob m = t.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(x, 2, 6));
        m.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        m.getAttribute(Attributes.ARMOR).setBaseValue(0);
        m.setHealth(1000);
        return m;
    }

    private static float hurts(ServerPlayer p, LivingEntity e, ItemStack s) {
        p.setItemInHand(InteractionHand.MAIN_HAND, s);
        float before = e.getHealth();
        Blows.hurt(p, e, 100);
        return before - e.getHealth();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void theyWorkInOurFighting(GameTestHelper t) {
        ServerPlayer p = CombatTests.player(t);
        p.teleportTo(t.absoluteVec(new Vec3(3, 2, 2)).x, t.absoluteVec(new Vec3(3, 2, 2)).y, t.absoluteVec(new Vec3(3, 2, 2)).z);
        LivingEntity a = dummy(t, 3), b = dummy(t, 5);
        float plain = hurts(p, a, weapon(Type.SWORD)), sharp = hurts(p, a, with(t, weapon(Type.SWORD), "Sharpness", 5)), spell = hurts(p, a, with(t, weapon(Type.STAFF), "Spell Power", 5));
        t.assertTrue(Math.abs(sharp / plain - 1.2) < .02 && Math.abs(spell / plain - 1.2) < .02, plain + " plain, " + sharp + " sharp, " + spell + " spell");
        t.runAfterDelay(2, () -> hurts(p, a, with(t, weapon(Type.SWORD), "Fire Aspect", 2)));
        t.runAfterDelay(4, () -> hurts(p, a, with(t, weapon(Type.SPEAR), "Frost Spear", 3)));
        t.runAfterDelay(6, () -> {
            t.assertTrue(a.isOnFire(), "Fire Aspect does not burn");
            t.assertTrue(a.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN), "Frost Spear does not slow");
            shoots(t, p, a, b);
        });
    }

    private void shoots(GameTestHelper t, ServerPlayer p, LivingEntity a, LivingEntity b) {
        a.setHealth(1000);
        b.setHealth(1000);
        ItemStack bow = with(t, weapon(Type.BOW), "Exploding Shot", 4, "Bouncing Shot", 3, "Straight Shot", 1);
        p.setItemInHand(InteractionHand.MAIN_HAND, bow);
        Shot shot = Blows.shot(p, bow, Shot.ARROW, 0xFFFFFF, .5f, 100, 1, 0);
        shot.shoot(a.getBoundingBox().getCenter().subtract(shot.position()), 1);
        Blows.fly(p, bow, shot);
        t.runAfterDelay(20, () -> {
            t.assertTrue(a.getHealth() < 930, "the shot did not hit, " + a.getHealth());
            t.assertTrue(b.getHealth() < 970 && b.getHealth() > 900, "the blast left " + b.getHealth());
            ItemStack pick = with(t, new ItemStack(Items.DIAMOND_PICKAXE), "Auto Smelt", 1);
            var drops = Block.getDrops(Blocks.IRON_ORE.defaultBlockState(), t.getLevel(), p.blockPosition(), null, p, pick);
            t.assertTrue(drops.stream().anyMatch(s -> s.is(Items.IRON_INGOT)), "iron ore gives " + drops);
            CombatTests.leave(p);
            t.succeed();
        });
    }

    /** Swings, slams, shots, helpers and big spells of every kind, with everything on it that fits. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 1200, batch = "enchanted")
    public void everyKindWithEverythingOnIt(GameTestHelper t) {
        ServerPlayer p = CombatTests.player(t);
        Type[] all = Type.values();
        float[] least = new float[all.length];
        for (int i = 0; i < all.length * 2; i++) {
            int n = i;
            t.runAfterDelay(1 + i * 20L, () -> {
                BlockPos at = t.absolutePos(new BlockPos(3, 1, 2));
                p.moveTo(at.getX() + .5, at.getY(), at.getZ() + .5, 0, n % 2 == 0 ? 0 : 60);
                p.setHealth(p.getMaxHealth());
                p.setExperienceLevels(40);
                p.setShiftKeyDown(n % 2 == 1 && all[n / 2] != Type.CATALYST);
                LivingEntity z = Probe.zombie(t, p, 2);
                z.getAttribute(Attributes.MAX_HEALTH).setBaseValue(5000);
                z.setHealth(5000);
                ItemStack s = weapon(all[n / 2]);
                for (Enchants.Entry e : Enchants.fits(t.getLevel().registryAccess(), s)) s.enchant(Enchants.holder(t.getLevel().registryAccess(), e), e.levels());
                Probe.use(p, s, 1);
                t.runAfterDelay(18, () -> {
                    least[n / 2] += 5000 - z.getHealth();
                    z.discard();
                });
            });
        }
        t.runAfterDelay(all.length * 40L + 30, () -> {
            StringBuilder none = new StringBuilder();
            for (Type type : all) if (least[type.ordinal()] <= 0) none.append(type.id()).append(' ');
            CombatTests.leave(p);
            t.assertTrue(none.isEmpty(), "did nothing: " + none);
            t.succeed();
        });
    }

    /** Lava under the feet is firm and melts again. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
    public void lavaWalker(GameTestHelper t) {
        ServerPlayer p = CombatTests.player(t);
        for (int x = 0; x < 7; x++) for (int z = 0; z < 7; z++) t.setBlock(new BlockPos(x, 1, z), x == 0 || z == 0 || x == 6 || z == 6 ? Blocks.STONE : Blocks.LAVA);
        BlockPos at = t.absolutePos(new BlockPos(3, 2, 3));
        p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET, with(t, new ItemStack(Items.DIAMOND_BOOTS), "Lava Walker", 1));
        p.moveTo(at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0);
        p.setOnGround(true);
        t.runAfterDelay(6, () -> {
            t.assertBlockPresent(Blocks.MAGMA_BLOCK, new BlockPos(3, 1, 3));
            t.assertBlockPresent(Blocks.LAVA, new BlockPos(1, 1, 1));
            CombatTests.leave(p);
        });
        t.runAfterDelay(140, () -> {
            t.assertBlockPresent(Blocks.LAVA, new BlockPos(3, 1, 3));
            t.succeed();
        });
    }

    /** Off the edge of an island in the Workshop: up again, and back to where one stood. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
    public void voidCatcher(GameTestHelper t) {
        ServerPlayer p = CombatTests.player(t);
        var level = EmptyThroneTests.open(t.getLevel().getServer(), "workshop");
        BlockPos hole = null;
        for (int x = 3000; x < 9000 && hole == null; x += 64) {
            level.getChunk(x >> 4, 200);
            if (level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, x, 3205) <= level.getMinBuildHeight()) hole = new BlockPos(x, 120, 3205);
        }
        t.assertTrue(hole != null, "no empty column in the Workshop");
        Vec3 home = Vec3.atBottomCenterOf(hole);
        p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, with(t, new ItemStack(Items.DIAMOND_HELMET), "Void Catcher", 1));
        p.getAbilities().instabuild = p.getAbilities().flying = p.getAbilities().mayfly = false;
        p.teleportTo(level, home.x, home.y, home.z, 0, 0);
        p.setOnGround(true);
        boolean[] fell = {false}, back = {false};
        t.runAfterDelay(5, () -> {
            p.setOnGround(false);
            p.setPos(home.add(3, -20, 0));
            p.setDeltaMovement(0, -1, 0);
            fell[0] = true;
        });
        // Nobody moves the player of a test, so the test does what the game of a real one would do.
        t.onEachTick(() -> {
            if (!fell[0] || back[0]) return;
            p.setPos(p.position().add(p.getDeltaMovement()));
            if (p.position().distanceTo(home) > 2) return;
            back[0] = true;
            CombatTests.leave(p);
            t.succeed();
        });
    }
}
