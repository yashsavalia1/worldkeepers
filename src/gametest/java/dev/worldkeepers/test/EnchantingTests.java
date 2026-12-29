package dev.worldkeepers.test;

import dev.worldkeepers.combat.*;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Design;
import dev.worldkeepers.enchanting.*;
import dev.worldkeepers.gear.ToolSteps;
import dev.worldkeepers.mob.Dummy;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.TypedDataComponent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.level.GameType;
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

    /** All 84 of the plan take what the set weapon of their kind takes, in the menu and from a book at the Anvil. */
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
        t.assertTrue(n == 84 && bad.isEmpty(), n + " extra weapons, " + bad);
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

    // ---- the anvil

    private static Holder<Enchantment> mc(GameTestHelper t, String id) {
        return t.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(ResourceKey.create(Registries.ENCHANTMENT, ResourceLocation.parse(id)));
    }

    /** With Minecraft's own enchantments, by id. */
    private static ItemStack game(GameTestHelper t, ItemStack s, Object... on) {
        for (int i = 0; i < on.length; i += 2) s.enchant(mc(t, (String) on[i]), (Integer) on[i + 1]);
        return s;
    }

    private static ItemStack bookOf(Holder<Enchantment> e, int level) {
        return EnchantedBookItem.createForEnchantment(new EnchantmentInstance(e, level));
    }

    private static AnvilMenu anvil(GameTestHelper t, ServerPlayer p) {
        p.setGameMode(GameType.SURVIVAL);
        p.setExperienceLevels(100);
        return new AnvilMenu(1, p.getInventory(), ContainerLevelAccess.create(t.getLevel(), t.absolutePos(BlockPos.ZERO)));
    }

    private static ItemStack make(AnvilMenu a, ItemStack one, ItemStack two) {
        a.getSlot(1).set(ItemStack.EMPTY);
        a.getSlot(0).set(one);
        // The screen sends the name that is there already.
        a.setItemName(one.has(DataComponents.CUSTOM_NAME) ? one.getHoverName().getString() : "");
        a.getSlot(1).set(two);
        return a.getSlot(2).getItem();
    }

    /** Everything a player can have on it besides enchantments. */
    private static ItemStack loaded(Item i) {
        ItemStack s = new ItemStack(i);
        s.set(DataComponents.CUSTOM_NAME, Component.literal("Bob"));
        CompoundTag data = new CompoundTag();
        data.putInt("mine", 7);
        s.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
        if (!Sets.worldOf(s).isEmpty()) s.set(CombatSystem.LEVEL, 3);
        else if (i instanceof Weapon) s.set(CombatSystem.FORGED, 6);
        if (ToolSteps.Kind.of(s) != null) s.set(ToolSteps.STEPS, List.of("firstmark:1", "firstmark:2"));
        return s;
    }

    private static String lost(ItemStack one, ItemStack out) {
        if (!out.is(one.getItem())) return "is " + out;
        for (TypedDataComponent<?> c : one.getComponents()) {
            if (c.type() == DataComponents.ENCHANTMENTS || c.type() == DataComponents.REPAIR_COST || c.type() == DataComponents.DAMAGE) continue;
            if (!c.value().equals(out.get(c.type()))) return "lost " + c;
        }
        return null;
    }

    /** Every item of the pack that takes an enchantment: two of it combine, every book that fits goes on one after another, the others are refused with their reason. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
    public void theAnvilTakesEverythingThatFits(GameTestHelper t) {
        ServerPlayer p = CombatTests.player(t);
        AnvilMenu a = anvil(t, p);
        List<Holder.Reference<Enchantment>> all = t.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).listElements().sorted(Comparator.comparing(h -> h.key().location())).toList();
        List<String> bad = new ArrayList<>();
        Map<String, Integer> no = new TreeMap<>();
        Map<String, Set<String>> books = new TreeMap<>();
        Set<String> apart = new TreeSet<>();
        int ours = 0, others = 0, on = 0;
        for (Item i : BuiltInRegistries.ITEM) {
            ItemStack bare = new ItemStack(i);
            List<Holder.Reference<Enchantment>> fit = all.stream().filter(e -> Anvil.unfit(e, bare) == null).toList();
            boolean mine = i instanceof Weapon || i instanceof Armour.Piece;
            if (bare.isStackable() || bare.is(Items.ENCHANTED_BOOK) || fit.isEmpty() && !mine) continue;
            if (mine) ours++;
            else others++;
            if (fit.isEmpty()) {
                bad.add(i + " takes nothing");
                continue;
            }
            // Two of the same: equal levels make the next one, a higher one wins, a new one comes over.
            Holder<Enchantment> grows = fit.stream().filter(e -> e.value().getMaxLevel() > 1).findFirst().orElse(null), more = fit.stream().filter(e -> !e.equals(grows)).findFirst().orElse(null);
            ItemStack one = loaded(i), two = new ItemStack(i);
            if (grows != null) {
                one.enchant(grows, 1);
                two.enchant(grows, 1);
            }
            boolean both = more != null && (grows == null || Enchantment.areCompatible(grows, more));
            if (both) two.enchant(more, more.value().getMaxLevel());
            if (grows != null || both) {
                ItemStack out = make(a, one.copy(), two);
                if (lost(one, out) != null) bad.add(i + " combined " + lost(one, out));
                if (grows != null && out.getEnchantments().getLevel(grows) != 2 || both && out.getEnchantments().getLevel(more) != more.value().getMaxLevel()) bad.add(i + " combines to " + out.getEnchantments());
                if (a.getCost() < 1 || a.getCost() > 39) bad.add(i + " combines for " + a.getCost());
                int before = p.experienceLevel, cost = a.getCost();
                a.clicked(2, 0, ClickType.PICKUP, p);
                if (!a.getCarried().is(i) || a.getSlot(0).hasItem() || a.getSlot(1).hasItem() || p.experienceLevel != before - cost) bad.add(i + ": taking it out leaves " + a.getSlot(0).getItem() + a.getSlot(1).getItem() + " and " + p.experienceLevel);
                a.setCarried(ItemStack.EMPTY);
                p.setExperienceLevels(100);
                if (grows != null) {
                    ItemStack high = new ItemStack(i), low = new ItemStack(i);
                    high.enchant(grows, 2);
                    low.enchant(grows, 1);
                    if (make(a, low.copy(), high.copy()).getEnchantments().getLevel(grows) != 2) bad.add(i + ": the higher level does not come over");
                    if (!make(a, high, low).isEmpty() || !(grows.value().getMaxLevel() > 2 ? Anvil.BETTER : Anvil.HIGHEST).equals(Anvil.why(high, low, false))) bad.add(i + ": a lower one is used up, " + Anvil.why(high, low, false));
                }
            }
            // Every book there is.
            ItemStack s = loaded(i), first = s.copy();
            for (Holder.Reference<Enchantment> e : all) {
                String why = Anvil.unfit(e, s);
                boolean wears = s.isDamageableItem();
                if (e.is(ResourceLocation.withDefaultNamespace("unbreaking")) || e.is(ResourceLocation.withDefaultNamespace("mending"))) if (!wears != Anvil.NEVER.equals(why)) bad.add(i + (wears ? " wears out" : " never breaks") + ", " + e.key().location() + ": " + why);
                if (why == null) for (Holder<Enchantment> o : s.getEnchantments().keySet()) if (!Enchantment.areCompatible(e, o)) {
                    apart.add(e.value().description().getString() + "/" + o.value().description().getString());
                    why = "Can't go with " + o.value().description().getString();
                }
                ItemStack book = bookOf(e, e.value().getMaxLevel()), out = make(a, s.copy(), book);
                if (why != null) {
                    no.merge(why, 1, Integer::sum);
                    if (!out.isEmpty() || !why.equals(Anvil.why(s, book, false))) bad.add(i + " should refuse " + e.key().location() + ": " + why + ", says " + Anvil.why(s, book, false));
                    continue;
                }
                if (out.getEnchantments().getLevel(e) != e.value().getMaxLevel() || a.getCost() != 0 || !a.getSlot(2).mayPickup(p)) {
                    bad.add(i + " does not take " + e.key().location() + ", " + Anvil.why(s, book, false));
                    continue;
                }
                s = out.copy();
                on++;
                if (mine && e.key().location().getNamespace().equals("minecraft")) books.computeIfAbsent(i instanceof Weapon w ? w.type.id() : ((ArmorItem) i).getType().getName(), k -> new TreeSet<>()).add(e.key().location().getPath());
                if (!make(a, s.copy(), book).isEmpty() || !Anvil.HIGHEST.equals(Anvil.why(s, book, false))) bad.add(i + " takes " + e.key().location() + " twice");
            }
            if (lost(first, s) != null) bad.add(i + " with all books " + lost(first, s));
        }
        // What the plan says about Minecraft's own, for every kind.
        var plan = Content.obj(Design.section("enchants"), "minecraft");
        books.forEach((kind, has) -> {
            Set<String> want = new TreeSet<>();
            for (var e : plan.entrySet()) for (var k : e.getValue().getAsJsonArray().get(0).getAsJsonArray()) if (k.getAsString().equals(kind)) want.add(e.getKey());
            Enchants.ALL.values().stream().filter(e -> e.id().getNamespace().equals("minecraft") && e.kinds().contains(kind)).forEach(e -> want.add(e.id().getPath()));
            // Only one of a pair can be on it.
            if (!has.equals(want)) bad.add(kind + " takes " + has + ", planned " + want);
        });
        System.out.println("ANVIL " + ours + " of ours, " + others + " others, " + on + " books put on, refused " + no + ", apart " + apart + ", kinds " + books.size());
        CombatTests.leave(p);
        t.assertTrue(ours >= 322 && books.size() == 21, ours + " weapons and pieces of armor of " + books.keySet());
        t.assertTrue(Set.of("Fortune/Silk Touch", "Silk Touch/Fortune", "Small/Big", "Big/Small").containsAll(apart) && apart.size() == 2, "apart: " + apart);
        t.assertTrue(bad.isEmpty(), bad.size() + ": " + bad.stream().limit(12).toList());
        t.succeed();
    }

    /** A better one in the second slot is never eaten. */
    @GameTest(template = EMPTY_STRUCTURE)
    @SuppressWarnings("unchecked")
    public void theAnvilNeverEatsTheBetterOne(GameTestHelper t) {
        ServerPlayer p = CombatTests.player(t);
        AnvilMenu a = anvil(t, p);
        ItemStack set = new ItemStack(CombatSystem.WEAPONS.values().stream().filter(w -> w.type == Type.SWORD && !Sets.worldOf(new ItemStack(w)).isEmpty()).findFirst().orElseThrow());
        ItemStack rare = new ItemStack(CombatSystem.WEAPONS.values().stream().filter(w -> w.type == Type.SWORD && w.family instanceof Relic).findFirst().orElseThrow());
        ItemStack rod = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("tide:iron_fishing_rod")));
        DataComponentType<CompoundTag> hook = (DataComponentType<CompoundTag>) BuiltInRegistries.DATA_COMPONENT_TYPE.get(ResourceLocation.parse("tide:fishing_hook"));
        CompoundTag tag = new CompoundTag();
        tag.putString("id", "tide:deep_aqua_fishing_hook");
        List<java.util.function.Consumer<ItemStack>> better = List.of(s -> s.set(CombatSystem.LEVEL, 4), s -> s.set(CombatSystem.FORGED, 5), s -> s.set(ToolSteps.STEPS, List.of("firstmark:1")), s -> s.set(hook, tag));
        ItemStack[] of = {set, rare, new ItemStack(Items.DIAMOND_PICKAXE), rod};
        for (int i = 0; i < of.length; i++) {
            ItemStack low = of[i].copy(), high = of[i].copy();
            Enchants.Entry e = Enchants.fits(t.getLevel().registryAccess(), low).getFirst();
            low.enchant(Enchants.holder(t.getLevel().registryAccess(), e), 1);
            high.enchant(Enchants.holder(t.getLevel().registryAccess(), e), 1);
            better.get(i).accept(high);
            t.assertTrue(make(a, low.copy(), high.copy()).isEmpty() && Anvil.SWAP.equals(Anvil.why(low, high, false)), of[i] + " is eaten: " + Anvil.why(low, high, false));
            ItemStack out = make(a, high.copy(), low.copy());
            t.assertTrue(lost(high, out) == null && Enchants.level(out, e.id()) == 2, of[i] + " swapped: " + out + " " + lost(high, out));
        }
        ItemStack one = new ItemStack(Items.DIAMOND_PICKAXE), two = one.copy();
        one.set(ToolSteps.STEPS, List.of("firstmark:1"));
        two.set(ToolSteps.STEPS, List.of("museum:1"));
        t.assertTrue(make(a, one, two).isEmpty() && Anvil.BOTH.equals(Anvil.why(one, two, false)), "both: " + Anvil.why(one, two, false));
        t.assertTrue(Anvil.OTHER.equals(Anvil.why(set, rare, false)) && Anvil.NOTHING.equals(Anvil.why(set, set, false)), Anvil.why(set, rare, false) + ", " + Anvil.why(set, set, false));
        t.assertTrue(Anvil.ARROWS.equals(Anvil.why(weapon(Type.BOW), bookOf(mc(t, "infinity"), 1), false)), "Infinity");
        CombatTests.leave(p);
        t.succeed();
    }

    // ---- Minecraft's enchantments in our fighting

    private static LivingEntity still(GameTestHelper t, EntityType<? extends Mob> type, double x) {
        Mob m = t.spawnWithNoFreeWill(type, new Vec3(x, 2, 6));
        m.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        m.setHealth(1000);
        return m;
    }

    private static WkMob ours(GameTestHelper t, String id) {
        WkMob m = MobSystem.spawn(t.getLevel(), id, t.absolutePos(new BlockPos(3, 2, 5)));
        m.setNoAi(true);
        m.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        m.setHealth(1000);
        return m;
    }

    private static void near(GameTestHelper t, String what, double is, double want) {
        System.out.printf(Locale.ROOT, "ENCHANTED %s %.3f, wanted %.3f%n", what, is, want);
        t.assertTrue(Math.abs(is - want) < .02 * Math.max(1, want), what + " is " + is + ", not " + want);
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200, batch = "books")
    public void booksOfTheGameHurtMore(GameTestHelper t) {
        for (String of : new String[]{"undead", "bugs", "sea"}) for (String id : Content.strings(Design.section("enchants"), of)) t.assertTrue(BuiltInRegistries.ENTITY_TYPE.containsKey(ResourceLocation.parse(id)), "no mob " + id);
        ServerPlayer p = CombatTests.player(t);
        p.setGameMode(GameType.SURVIVAL);
        LivingEntity husk = dummy(t, 3), next = dummy(t, 5), robber = still(t, EntityType.PILLAGER, 1), spider = still(t, EntityType.SPIDER, 2), fish = still(t, EntityType.GUARDIAN, 4);
        ItemStack smite = game(t, weapon(Type.SWORD), "smite", 5), bane = game(t, weapon(Type.STAFF), "bane_of_arthropods", 5), sea = game(t, weapon(Type.SPEAR), "impaling", 5);
        near(t, "Smite V, undead", hurts(p, husk, smite) / hurts(p, husk, weapon(Type.SWORD)), 1.5);
        near(t, "Smite V, others", hurts(p, robber, smite) / hurts(p, robber, weapon(Type.SWORD)), 1);
        near(t, "Bane of Arthropods V, spider", hurts(p, spider, bane) / hurts(p, spider, weapon(Type.STAFF)), 1.5);
        near(t, "Impaling V, guardian", hurts(p, fish, sea) / hurts(p, fish, weapon(Type.SPEAR)), 1.5);
        WkMob bones = ours(t, "bone_orchard:wrong_bone");
        near(t, "Smite V, Wrong Bone", hurts(p, bones, smite) / hurts(p, bones, weapon(Type.SWORD)), 1.5);
        bones.discard();
        husk.getAttribute(Attributes.ARMOR).setBaseValue(20);
        // 20 armor stops 16% of a hit of 100, Breach IV takes all of that away.
        near(t, "Breach IV against 20 armor, times more", hurts(p, husk, game(t, weapon(Type.HAMMER), "breach", 4)) / hurts(p, husk, weapon(Type.HAMMER)), 100 / 84.);
        husk.getAttribute(Attributes.ARMOR).setBaseValue(0);
        t.runAfterDelay(2, () -> {
            t.assertTrue(spider.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN), "Bane of Arthropods does not slow");
            // The first one hit takes what it always takes, the one beside it more.
            ItemStack wide = game(t, weapon(Type.SWORD), "sweeping_edge", 3);
            near(t, "Sweeping Edge III, the target", hurts(p, husk, wide) / 100, 1);
            near(t, "Sweeping Edge III, beside it", hurts(p, next, wide) / 100, 1.3);
        });
        t.runAfterDelay(4, () -> {
            husk.setDeltaMovement(Vec3.ZERO);
            next.setDeltaMovement(Vec3.ZERO);
            hurts(p, husk, weapon(Type.SWORD));
            hurts(p, next, game(t, weapon(Type.SWORD), "knockback", 2));
            double plain = husk.getDeltaMovement().horizontalDistance(), far = next.getDeltaMovement().horizontalDistance();
            System.out.println("ENCHANTED Knockback II " + far + ", without " + plain);
            t.assertTrue(far > plain + .5, "Knockback II pushes " + far + ", without " + plain);
            var level = t.getLevel();
            level.setRainLevel(1);
            level.setThunderLevel(1);
            float bolt = hurts(p, robber, game(t, weapon(Type.SPEAR), "channeling", 1));
            level.setRainLevel(0);
            level.setThunderLevel(0);
            t.assertTrue(bolt > 101, "Channeling in a thunderstorm: " + bolt);
        });
        t.runAfterDelay(6, () -> {
            // Somebody else: with so much health it counts as a boss, and those are pushed once in three seconds.
            spider.setDeltaMovement(Vec3.ZERO);
            Hits.after(p, spider, game(t, weapon(Type.BOW), "punch", 2), true);
            t.assertTrue(spider.getDeltaMovement().horizontalDistance() > .5, "Punch II pushes " + spider.getDeltaMovement());
            for (LivingEntity e : List.of(robber, spider, fish, next)) e.discard();
            BlockPos at = t.absolutePos(new BlockPos(3, 2, 2));
            p.moveTo(at.getX() + .5, at.getY() + 2, at.getZ() + .5, 0, 0);
            p.setOnGround(false);
            p.fallDistance = 4;
            p.setDeltaMovement(Vec3.ZERO);
            husk.setPos(p.position().add(0, -1, 2));
            Probe.swing(p, game(t, weapon(Type.HAMMER), "wind_burst", 3));
        });
        t.runAfterDelay(16, () -> {
            t.assertTrue(p.getDeltaMovement().y > 1, "Wind Burst III throws up with " + p.getDeltaMovement().y);
            CombatTests.leave(p);
            t.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200, batch = "books_crossbow")
    public void booksOfTheGameOnACrossbow(GameTestHelper t) {
        ServerPlayer p = CombatTests.player(t);
        p.setGameMode(GameType.SURVIVAL);
        BlockPos at = t.absolutePos(new BlockPos(3, 1, 1));
        p.moveTo(at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0);
        LivingEntity z = Probe.zombie(t, p, 4);
        Probe.loose(p, weapon(Type.CROSSBOW));
        float[] plain = new float[1];
        t.runAfterDelay(10, () -> {
            plain[0] = 1000 - z.getHealth();
            z.setHealth(1000);
            ItemStack all = game(t, weapon(Type.CROSSBOW), "multishot", 1, "piercing", 4, "quick_charge", 3);
            Probe.loose(p, all);
            List<Shot> shots = t.getLevel().getEntitiesOfClass(Shot.class, p.getBoundingBox().inflate(8));
            t.assertTrue(shots.size() == 3 && shots.stream().allMatch(s -> s.pierce == 5), shots.size() + " bolts through " + shots.stream().map(s -> s.pierce).toList());
            int fast = ((Weapon) all.getItem()).fullDraw(p);
            p.setItemInHand(InteractionHand.MAIN_HAND, weapon(Type.CROSSBOW));
            int slow = ((Weapon) all.getItem()).fullDraw(p);
            System.out.println("ENCHANTED Quick Charge III " + fast + " ticks, without " + slow);
            t.assertTrue(slow == 28 && fast == 11, "Quick Charge III draws in " + fast + ", without " + slow);
        });
        t.runAfterDelay(20, () -> {
            float three = 1000 - z.getHealth();
            t.assertTrue(plain[0] > 0, "the plain bolt missed");
            System.out.println("ENCHANTED Multishot, one target takes " + three + ", from a plain bolt " + plain[0]);
            t.assertTrue(three > plain[0] * .8 && three < plain[0] * 1.2, "Multishot does " + three + " to one target, a plain bolt " + plain[0]);
            CombatTests.leave(p);
            t.succeed();
        });
    }

    private static int loot(GameTestHelper t, ServerPlayer p, ItemStack with, Item what, java.util.function.Supplier<LivingEntity> one) {
        p.setItemInHand(InteractionHand.MAIN_HAND, with);
        for (int i = 0; i < 60; i++) {
            LivingEntity e = one.get();
            Blows.hurt(p, e, 1e6f);
            t.assertTrue(e.isDeadOrDying(), e + " lives");
            e.discard();
        }
        int n = 0;
        for (ItemEntity i : t.getLevel().getEntitiesOfClass(ItemEntity.class, t.getBounds().inflate(12))) {
            if (i.getItem().is(what)) n += i.getItem().getCount();
            i.discard();
        }
        return n;
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200, batch = "books_looting")
    public void lootingWorksWithOurWeapons(GameTestHelper t) {
        ServerPlayer p = CombatTests.player(t);
        p.setGameMode(GameType.SURVIVAL);
        for (var kind : Map.<Item, java.util.function.Supplier<LivingEntity>>of(Items.ROTTEN_FLESH, () -> dummy(t, 3), Items.PORKCHOP, () -> ours(t, "bone_orchard:root_boar")).entrySet()) {
            int none = loot(t, p, weapon(Type.SWORD), kind.getKey(), kind.getValue()), more = loot(t, p, game(t, weapon(Type.SWORD), "looting", 3), kind.getKey(), kind.getValue());
            System.out.println("ENCHANTED Looting III, 60 kills drop " + more + " " + kind.getKey() + ", without " + none);
            t.assertTrue(none > 0 && more > none * 1.4, "60 kills drop " + more + " " + kind.getKey() + " with Looting III, " + none + " without");
        }
        CombatTests.leave(p);
        t.succeed();
    }

    /** Our armor without a set power, so that only the enchantment makes a difference. */
    private static void wear(GameTestHelper t, ServerPlayer p, String id, int level) {
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack s = new ItemStack(Armour.ALL.values().stream().filter(a -> a.world.isEmpty() && a.getEquipmentSlot() == slot).findFirst().orElseThrow());
            p.setItemSlot(slot, id.isEmpty() || Anvil.unfit(mc(t, id), s) != null ? s : game(t, s, id, level));
        }
    }

    /** The usual player of a test always counts as creative, and our mobs leave those alone. */
    private static ServerPlayer mortal(GameTestHelper t) {
        CombatTests.leave(CombatTests.player(t));
        ServerPlayer p = Dummy.join(t.getLevel(), "keeper" + t.getLevel().random.nextInt(10000));
        BlockPos at = t.absolutePos(new BlockPos(3, 1, 2));
        p.teleportTo(t.getLevel(), at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0);
        p.setGameMode(GameType.SURVIVAL);
        return p;
    }

    /** Ticks until a new player can be hurt. */
    private static final int FRESH = 62;

    private static float takes(ServerPlayer p, Runnable hit) {
        p.setHealth(p.getMaxHealth());
        p.setAbsorptionAmount(0);
        p.invulnerableTime = 0;
        hit.run();
        return p.getMaxHealth() - p.getHealth();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200, batch = "books_armor")
    public void booksOfTheGameOnOurArmor(GameTestHelper t) {
        ServerPlayer p = mortal(t);
        WkMob m = ours(t, "firstmark:bandit_archer");
        Mob z = (Mob) dummy(t, 5);
        var from = t.getLevel().damageSources();
        com.google.gson.JsonObject boom = new com.google.gson.JsonObject();
        boom.addProperty("kind", "boom");
        record Case(String name, String id, double left, Runnable hit) {}
        java.util.function.Function<DamageSource, Runnable> by = s -> () -> p.hurt(s, 8);
        Shot arrow = new Shot(p, Shot.ARROW, 0, .5f);
        // Nobody can be hurt in the first three seconds after a login.
        t.runAfterDelay(FRESH, () -> {
            for (Case c : List.of(new Case("Blast Protection IV, explosion", "blast_protection", .68, by.apply(from.explosion(null, null))), new Case("Blast Protection IV, our exploding mobs", "blast_protection", .68, () -> m.strike(p, 1, boom)),
                    new Case("Blast Protection IV, a plain hit", "blast_protection", 1, () -> m.strike(p, 1)), new Case("Fire Protection IV, lava", "fire_protection", .68, by.apply(from.lava())), new Case("Fire Protection IV, burning", "fire_protection", .68, by.apply(from.onFire())),
                    new Case("Projectile Protection IV, shot of ours", "projectile_protection", .68, by.apply(from.mobProjectile(arrow, m))), new Case("Projectile Protection IV, arrow of the game", "projectile_protection", .68, by.apply(from.mobProjectile(arrow, z))),
                    new Case("Feather Falling IV, fall", "feather_falling", .52, by.apply(from.fall())), new Case("Protection IV, a plain hit", "protection", .84, () -> m.strike(p, 1)))) {
                wear(t, p, "", 0);
                float plain = takes(p, c.hit);
                wear(t, p, c.id, 4);
                float less = takes(p, c.hit);
                t.assertTrue(plain > .5, c.name + ": nothing arrives, " + plain);
                near(t, c.name, less / plain, c.left);
            }
            wear(t, p, "thorns", 3);
            p.setItemInHand(InteractionHand.MAIN_HAND, weapon(Type.SWORD));
        });
        t.runAfterDelay(FRESH + 8, () -> {
            m.setHealth(1000);
            z.setHealth(1000);
            for (int i = 0; i < 40; i++) {
                takes(p, () -> m.strike(p, 1));
                takes(p, () -> z.doHurtTarget(p));
            }
        });
        t.runAfterDelay(FRESH + 12, () -> {
            System.out.println("ENCHANTED Thorns III, 40 hits: ours lost " + (1000 - m.getHealth()) + ", the game's husk " + (1000 - z.getHealth()) + ", one hit of the sword " + Blows.power(p.getMainHandItem()));
            t.assertTrue(m.getHealth() < 1000 - 10 * Blows.power(p.getMainHandItem()) && z.getHealth() < 999, "Thorns: " + m.getHealth() + " and " + z.getHealth());
            m.discard();
            z.discard();
            ItemStack[] s = {new ItemStack(piece(EquipmentSlot.HEAD)), new ItemStack(piece(EquipmentSlot.LEGS)), new ItemStack(piece(EquipmentSlot.FEET))};
            p.setItemSlot(EquipmentSlot.HEAD, game(t, s[0], "respiration", 3, "aqua_affinity", 1));
            p.setItemSlot(EquipmentSlot.LEGS, game(t, s[1], "swift_sneak", 3));
            p.setItemSlot(EquipmentSlot.FEET, game(t, s[2], "depth_strider", 3, "soul_speed", 3, "frost_walker", 2));
            for (int x = 0; x < 7; x++) for (int z2 = 0; z2 < 7; z2++) t.setBlock(new BlockPos(x, 1, z2), x == 3 && z2 == 3 ? Blocks.SOUL_SAND : Blocks.WATER);
            BlockPos at = t.absolutePos(new BlockPos(3, 2, 3));
            double before = p.getAttributeBaseValue(Attributes.MOVEMENT_SPEED);
            // Put on beside the water, then a step onto the soul sand.
            p.moveTo(at.getX() + .5, at.getY() + 2, at.getZ() + .5, 0, 0);
            p.doTick();
            p.moveTo(at.getX() + .5, at.getY() - .1, at.getZ() + .5, 0, 0);
            p.setOnGround(true);
            p.doTick();
            near(t, "Respiration III, attribute", p.getAttributeValue(Attributes.OXYGEN_BONUS), 3);
            near(t, "Aqua Affinity, times faster", p.getAttributeValue(Attributes.SUBMERGED_MINING_SPEED) / p.getAttributeBaseValue(Attributes.SUBMERGED_MINING_SPEED), 5);
            near(t, "Swift Sneak III, attribute", p.getAttributeValue(Attributes.SNEAKING_SPEED), p.getAttributeBaseValue(Attributes.SNEAKING_SPEED) + .45);
            near(t, "Depth Strider III, attribute", p.getAttributeValue(Attributes.WATER_MOVEMENT_EFFICIENCY), 1);
            t.assertTrue(p.getAttributeValue(Attributes.MOVEMENT_SPEED) > before * 1.3, "Soul Speed III: " + p.getAttributeValue(Attributes.MOVEMENT_SPEED) + " of " + before);
            // One step on, over the water.
            p.moveTo(at.getX() + .5, at.getY(), at.getZ() + 1.5, 0, 0);
            p.setOnGround(true);
            p.doTick();
            boolean ice = false;
            for (int x = 1; x < 6; x++) ice |= t.getBlockState(new BlockPos(x, 1, 4)).is(Blocks.FROSTED_ICE);
            t.assertTrue(ice, "Frost Walker freezes nothing");
            CombatTests.leave(p);
            t.succeed();
        });
    }

    private static Armour.Piece piece(EquipmentSlot slot) {
        return Armour.ALL.values().stream().filter(a -> a.getEquipmentSlot() == slot).findFirst().orElseThrow();
    }

    /** Breach against what holds its hard front towards us. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "books_breach")
    public void breachGoesThroughAHardFront(GameTestHelper t) {
        ServerPlayer p = CombatTests.player(t);
        WkMob m = ours(t, "borrowed_moon:squatter");
        m.setYRot(180);
        m.yBodyRot = m.yHeadRot = 180;
        float hard = hurts(p, m, weapon(Type.HAMMER)), soft = hurts(p, m, game(t, weapon(Type.HAMMER), "breach", 4));
        CombatTests.leave(p);
        near(t, "Breach IV, hard front, times more", soft / hard, .66 / .15);
        t.succeed();
    }

    /** An exploding mob does explosion damage. A raised shield stops it as before, and the War armor halves it. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200, batch = "books_boom")
    public void shieldsAndTheWarSetKnowAnExplosion(GameTestHelper t) {
        ServerPlayer p = mortal(t);
        WkMob m = ours(t, "firstmark:bandit_archer");
        com.google.gson.JsonObject boom = new com.google.gson.JsonObject();
        boom.addProperty("kind", "boom");
        t.runAfterDelay(FRESH, () -> {
            for (ItemStack shield : new ItemStack[]{new ItemStack(Items.SHIELD), weapon(Type.SHIELD)}) {
                p.stopUsingItem();
                p.setItemInHand(InteractionHand.MAIN_HAND, shield);
                float open = takes(p, () -> m.strike(p, 1, boom));
                p.startUsingItem(InteractionHand.MAIN_HAND);
                for (int i = 0; i < 10; i++) p.doTick();
                p.moveTo(m.getX(), m.getY(), m.getZ() - 3, 0, 0);
                float front = takes(p, () -> m.strike(p, 1, boom));
                p.moveTo(m.getX(), m.getY(), m.getZ() + 3, 0, 0);
                float back = takes(p, () -> m.strike(p, 1, boom));
                System.out.println("ENCHANTED boom at " + shield + ": lowered " + open + ", raised " + front + ", from behind " + back);
                t.assertTrue(open > .5 && front == 0 && back > .5, shield + " lowered " + open + ", raised " + front + ", from behind " + back);
            }
            p.stopUsingItem();
            p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        });
        for (int step = 1; step <= 2; step++) {
            int level = step;
            t.runAfterDelay(FRESH + step * 10L - 9, () -> Armour.ALL.values().stream().filter(a -> a.world.equals("seventh_expedition")).forEach(a -> {
                ItemStack s = new ItemStack(a);
                s.set(CombatSystem.LEVEL, level);
                p.setItemSlot(a.getEquipmentSlot(), s);
            }));
            t.runAfterDelay(FRESH + step * 10L, () -> near(t, "War armor level " + level + ", explosion against a plain hit", takes(p, () -> m.strike(p, 1, boom)) / takes(p, () -> m.strike(p, 1)), level == 1 ? 1 : .5));
        }
        t.runAfterDelay(FRESH + 22, () -> {
            CombatTests.leave(p);
            t.succeed();
        });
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
        Forge.Done d = Forge.combine(now, old);
        t.assertTrue(d != null && Enchants.level(d.out(), e.id()) == e.levels() && d.left() != null && d.left().is(low) && !d.left().isEnchanted(), "not moved: " + d);
        t.assertTrue(old.isEnchanted() && !now.isEnchanted() && Forge.combine(old, now) == null && Forge.combine(now, d.left()) == null, "looking at it changed something, or it goes backwards");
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
