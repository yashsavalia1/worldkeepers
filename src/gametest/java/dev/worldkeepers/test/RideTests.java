package dev.worldkeepers.test;

import dev.worldkeepers.combat.Accessories;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.ride.*;
import dev.worldkeepers.skills.SkillProbe;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class RideTests implements FabricGameTest {
    /** The first 60 ticks a new player cannot be hurt at all. */
    private static final int SAFE = 65;

    private static ServerPlayer player(GameTestHelper t) {
        for (int x = 0; x < 8; x++) for (int z = 0; z < 8; z++) t.setBlock(x, 1, z, Blocks.STONE);
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        Vec3 at = t.absoluteVec(new Vec3(4, 2, 4));
        p.teleportTo(t.getLevel(), at.x, at.y, at.z, 0, 0);
        p.getAbilities().invulnerable = false;
        return p;
    }

    private static void act(ServerPlayer p, String what, String arg, int n, Vec3 at) {
        Ride.act(p, new RideNet.Do(what, arg, n, at));
    }

    private static Mob husk(GameTestHelper t, double x, double z) {
        Mob m = t.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(4, 2, 4));
        Vec3 v = t.absoluteVec(new Vec3(x, 2, z));
        m.teleportTo(v.x, v.y, v.z);
        m.setPersistenceRequired();
        return m;
    }

    /** A dive buys a climb, but never the whole of it. Warm air does. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void wing(GameTestHelper t) {
        double before = 0;
        for (int level = 1; level <= 3; level++) {
            Vec3 v = new Vec3(0, 0, .42);
            double h = 0, d = 0, low, best;
            for (int i = 0; i < 200; i++) {
                v = Physics.glide(v, 5, 0, level, 1, 0);
                h += v.y;
                d += v.z;
            }
            double ratio = d / -h;
            t.assertTrue(ratio > 4 && ratio < 11 && ratio > before, "glider " + level + " goes " + ratio + " blocks for each it sinks");
            before = ratio;
            v = new Vec3(0, 0, .42);
            h = 0;
            for (int i = 0; i < 30; i++) h += (v = Physics.glide(v, 50, 0, level, 1, 0)).y;
            low = best = h;
            for (int i = 0; i < 60; i++) best = Math.max(best, h += (v = Physics.glide(v, -35, 0, level, 1, 0)).y);
            t.assertTrue(best > low + 1.5, "glider " + level + " turns speed into height: " + low + " to " + best);
            v = new Vec3(0, 0, .42);
            h = 0;
            for (int k = 0; k < 10; k++) for (int i = 0; i < 60; i++) h += (v = Physics.glide(v, i < 25 ? 45 : -30, 0, level, 1, 0)).y;
            t.assertTrue(h < -15, "glider " + level + " cannot pump itself up: " + h);
            h = 0;
            for (int i = 0; i < 60; i++) h += (v = Physics.glide(v, 0, 0, level, 1, v.y < .9 ? .1 : 0)).y;
            t.assertTrue(h > 12, "warm air lifts: " + h);
            t.assertTrue(v.length() < 2.6, "never too fast for the server");
        }
        t.succeed();
    }

    /** Look up and you climb, for as long as you like, and only with the Sky Wings. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void wings(GameTestHelper t) {
        for (int level = 1; level <= Physics.WINGS; level++) {
            Vec3 v = new Vec3(0, 0, .42);
            double h = 0;
            for (int i = 0; i < 300; i++) {
                h += (v = Physics.glide(v, -30, 0, level, 1, 0)).y;
                t.assertTrue(v.length() < 2.6, "never too fast for the server");
            }
            t.assertTrue(level == Physics.WINGS ? h > 40 && v.z > .3 : h < 0, "glider " + level + " looks up for 15 seconds and gains " + h);
        }
        t.succeed();
    }

    /** Rising air as the server sees it: over embers, not over stone, not through a roof. */
    @GameTest(template = EMPTY_STRUCTURE, skyAccess = true)
    public void updraft(GameTestHelper t) {
        ServerPlayer p = player(t);
        int[] felt = {0};
        Hooks.onSignal((who, id, n) -> {
            if (who == p && id.equals("ride:updraft")) felt[0]++;
        });
        Keeper.of(p).sub("ride").putInt("glider", 1);
        Vec3 at = t.absoluteVec(new Vec3(4.5, 14, 4.5));
        p.teleportTo(at.x, at.y, at.z);
        p.setOnGround(false);
        act(p, "mode", "glide", 0, Vec3.ZERO);
        act(p, "updraft", "", 0, Vec3.ZERO);
        t.assertTrue(Ride.warmth(p) == 0 && felt[0] == 0, "stone does not warm the air");
        t.setBlock(4, 1, 4, Blocks.MAGMA_BLOCK);
        double rise = Ride.warmth(p), h = 0;
        Vec3 v = new Vec3(0, 0, .42);
        for (int i = 0; i < 60; i++) h += (v = Physics.glide(v, 0, 0, 1, 1, v.y < .9 ? rise : 0)).y;
        t.assertTrue(rise > 0 && h > 8, "twelve blocks over embers the plainest glider climbs: " + rise + ", " + h);
        act(p, "updraft", "", 0, Vec3.ZERO);
        t.assertTrue(felt[0] == 1, "and the server believes it");
        for (int x = 3; x <= 5; x++) for (int z = 3; z <= 5; z++) t.setBlock(x, 6, z, Blocks.STONE);
        t.assertTrue(Ride.warmth(p) == 0, "not through a roof");
        for (int x = 3; x <= 5; x++) for (int z = 3; z <= 5; z++) t.setBlock(x, 6, z, Blocks.AIR);
        SkillProbe.leave(p);
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void rope(GameTestHelper t) {
        Vec3 anchor = new Vec3(0, 20, 0), at = new Vec3(-9, 13, 0), v = Vec3.ZERO;
        double length = at.distanceTo(anchor), low = 99, right = -99, fast = 0;
        for (int i = 0; i < 80; i++) {
            v = Physics.swing(v, anchor.subtract(at), length, Vec3.ZERO, 0, 1);
            at = at.add(v);
            low = Math.min(low, at.y);
            right = Math.max(right, at.x);
            fast = Math.max(fast, v.length());
            t.assertTrue(at.distanceTo(anchor) < length + 1.5, "the rope holds");
        }
        t.assertTrue(low < 9.5 && right > 5, "through the bottom and up the other side: " + low + " " + right);
        t.assertTrue(fast > .55, "fast enough to fly on: " + fast);
        t.succeed();
    }

    private static ItemStack thing(String id) {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id.equals("paper_glider") ? "firstmark:glider" : id.equals("hook") ? "workshop:grappling_hook" : id.contains(":") ? id : "worldkeepers:" + id)));
    }

    private static int bag(ServerPlayer p, String id) {
        return p.getInventory().countItem(thing(id).getItem());
    }

    private static boolean worn(ServerPlayer p, String place, String id) {
        ItemStack s = Accessories.tool(p, place);
        return s != null && (id.isEmpty() ? s.isEmpty() : s.is(thing(id).getItem()));
    }

    private static int can(ServerPlayer p, String place) {
        return Keeper.of(p).sub("ride").getInt(place);
    }

    /** Glider and hook are things one wears: they put themselves on, the better one wins, and nobody gets one twice. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400, batch = "ride_belt")
    public void belt(GameTestHelper t) {
        ServerPlayer p = player(t);
        p.getInventory().clearContent();
        int[] level = {3};
        // Other tests settle worlds, and first finds give levels. Both bring gliders.
        t.onEachTick(() -> Keeper.of(p).tag().putInt("level", level[0]));
        t.runAfterDelay(50, () -> {
            t.assertTrue(worn(p, "glider", "") && can(p, "glider") == 0 && can(p, "hook") == 0, "nobody hands anything out: " + Keeper.of(p).sub("ride"));
            p.getInventory().add(thing("paper_glider"));
        });
        t.runAfterDelay(70, () -> {
            t.assertTrue(worn(p, "glider", "paper_glider") && can(p, "glider") == 1 && bag(p, "paper_glider") == 0, "it goes into its place by itself: " + Accessories.tool(p, "glider"));
            level[0] = 10;
        });
        t.runAfterDelay(130, () -> {
            t.assertTrue(bag(p, "paper_glider") == 0 && worn(p, "glider", "paper_glider"), "level 10 brings no second one");
            t.assertTrue(worn(p, "hook", "") && can(p, "hook") == 0, "and no hook, that is crafted");
            p.getInventory().add(thing("hook"));
            p.getInventory().add(thing("silk_canvas"));
            t.assertTrue(thing("worldkeepers:paper_glider").is(thing("firstmark:glider").getItem()) && thing("worldkeepers:hook_line").is(thing("workshop:grappling_hook").getItem()) && thing("worldkeepers:return_stone").is(thing("firstmark:return_stone").getItem()), "old saves keep their things under the new names");
        });
        t.runAfterDelay(150, () -> {
            t.assertTrue(worn(p, "glider", "silk_glider") && can(p, "glider") == 2, "the better one replaces it, also under its old name");
            t.assertTrue(bag(p, "paper_glider") == 1 && bag(p, "silk_glider") == 0, "and the worse one is back in the bag");
            // By hand, as in the inventory screen.
            p.getInventory().add(Accessories.tool(p, "glider").copy());
            Accessories.tool(p, "glider", ItemStack.EMPTY);
        });
        t.runAfterDelay(190, () -> {
            t.assertTrue(worn(p, "glider", "") && can(p, "glider") == 0 && bag(p, "silk_glider") == 1, "what was taken off stays off");
            act(p, "mode", "glide", 0, Vec3.ZERO);
            t.assertTrue(Ride.mode(p).isEmpty(), "and does not work");
            int at = p.getInventory().findSlotMatchingItem(thing("silk_glider"));
            p.getInventory().selected = 0;
            if (at != 0) {
                ItemStack other = p.getInventory().getItem(0);
                p.getInventory().setItem(0, p.getInventory().getItem(at));
                p.getInventory().setItem(at, other);
            }
            p.gameMode.useItem(p, p.level(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
        });
        t.runAfterDelay(200, () -> {
            t.assertTrue(worn(p, "glider", "silk_glider") && bag(p, "silk_glider") == 0 && bag(p, "paper_glider") == 1, "a right click puts it on again, and nothing is lost: " + p.getInventory().items.stream().filter(s -> !s.isEmpty()).toList());
            p.getInventory().clearContent();
            p.kill();
        });
        t.runAfterDelay(206, () -> {
            ServerPlayer again = p.server.getPlayerList().respawn(p, false, net.minecraft.world.entity.Entity.RemovalReason.KILLED);
            t.assertTrue(worn(again, "glider", "silk_glider") && worn(again, "hook", "hook"), "both come through a death");
            SkillProbe.leave(again);
            t.succeed();
        });
    }

    /** Shift-click at an open crafting table: the glider ends up in its place, and nowhere else. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100, batch = "ride_table")
    public void table(GameTestHelper t) {
        ServerPlayer p = player(t);
        p.getInventory().clearContent();
        t.setBlock(4, 2, 6, Blocks.CRAFTING_TABLE);
        BlockPos at = t.absolutePos(new BlockPos(4, 2, 6));
        p.openMenu(Blocks.CRAFTING_TABLE.defaultBlockState().getMenuProvider(t.getLevel(), at));
        t.assertTrue(p.containerMenu instanceof net.minecraft.world.inventory.CraftingMenu, "the table is open");
        p.containerMenu.getSlot(1).set(thing("paper_glider"));
        p.containerMenu.quickMoveStack(p, 1);
        t.assertTrue(bag(p, "paper_glider") == 1, "shift-click puts it into the bag");
        t.runAfterDelay(15, () -> {
            t.assertTrue(worn(p, "glider", "paper_glider"), "it goes into its place");
            t.assertTrue(p.containerMenu.slots.stream().noneMatch(s -> s.getItem().is(thing("paper_glider").getItem())), "and the open table shows no second one");
            SkillProbe.leave(p);
            t.succeed();
        });
    }

    /** A save from before 0.2.9: the abilities were two numbers. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200, batch = "ride_before")
    public void before(GameTestHelper t) {
        ServerPlayer p = player(t);
        p.getInventory().clearContent();
        t.onEachTick(() -> Keeper.of(p).tag().putInt("level", 12));
        var old = new net.minecraft.nbt.CompoundTag();
        old.putInt("glider", 2);
        old.putInt("hook", 1);
        Keeper.of(p).tag().put("ride", old);
        t.runAfterDelay(100, () -> {
            t.assertTrue(worn(p, "glider", "silk_glider") && worn(p, "hook", "hook"), "both are things now: " + Accessories.tool(p, "glider") + " " + Accessories.tool(p, "hook"));
            t.assertTrue(can(p, "glider") == 2 && can(p, "hook") == 1, "and work as before");
            t.assertTrue(bag(p, "paper_glider") + bag(p, "silk_glider") + bag(p, "hook") == 0, "once, not twice");
            SkillProbe.leave(p);
            t.succeed();
        });
    }

    /** Every settled world sends its animal, every animal comes, carries its seats, and goes. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300, batch = "ride_mounts")
    public void mounts(GameTestHelper t) {
        ServerPlayer p = player(t);
        var server = p.server;
        act(p, "whistle", "", 0, Vec3.ZERO);
        t.assertTrue(Ride.mount(p) == null, "nobody comes before a boss is beaten");
        Hooks.signal(p, "won:firstmark/fort");
        t.assertTrue(Keeper.of(p).sub("ride").getCompound("mounts").isEmpty(), "a miniboss brings no animal");
        for (Kind k : Kind.KEPT) for (var o : dev.worldkeepers.core.Content.objects(dev.worldkeepers.core.Design.world(k.world), "places")) if (dev.worldkeepers.core.Content.str(o, "kind", "").equals("boss")) Hooks.signal(p, "won:" + k.world + "/" + dev.worldkeepers.core.Content.str(o, "id", ""));
        t.runAfterDelay(50, () -> {
            t.assertTrue(Keeper.of(p).sub("ride").getInt("glider") == 0, "a boss gives no glider, one crafts it");
            for (Kind k : Kind.KEPT) {
                t.assertTrue(Ride.owns(p, k), k + " came along");
                act(p, "choose", k.id, 1, Vec3.ZERO);
                Mount m = Ride.mount(p);
                t.assertTrue(m != null && p.getVehicle() == m && m.kind() == k, k + " answers and carries");
                t.assertTrue(m.getBbHeight() > k.seats[0].y + .9, k + " keeps the rider's head out of the ceiling");
                act(p, "move", "", 50, Vec3.ZERO);
                act(p, "act", "", 1, Vec3.ZERO);
                t.assertTrue(m.acts(), k + " shows its move");
                m.hurt(p.damageSources().fall(), 50);
                m.hurt(p.damageSources().drown(), 50);
                t.assertTrue(m.isAlive() && !m.isRemoved(), k + " does not die");
                act(p, "whistle", "", 0, Vec3.ZERO);
                t.assertTrue(!p.isPassenger() && m.isRemoved(), k + " goes home");
                t.assertFalse(p.hasEffect(net.minecraft.world.effect.MobEffects.SLOW_FALLING), k + " leaves no feather behind on firm ground");
            }
            SkillProbe.leave(p);
            t.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400, batch = "ride_rest")
    public void rest(GameTestHelper t) {
        ServerPlayer p = player(t);
        Ride.learn(p, Kind.STOVE);
        Mob husk = husk(t, 4, 6.5);
        husk.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(100);
        husk.setHealth(100);
        t.runAfterDelay(5, () -> {
            act(p, "whistle", "", 0, Vec3.ZERO);
            t.assertTrue(p.getVehicle() instanceof Mount, "the stove is here");
            act(p, "move", "", 0, Vec3.ZERO);
        });
        t.runAfterDelay(20, () -> t.assertTrue(husk.getHealth() < 100 && husk.isOnFire(), "a hot stove runs somebody over"));
        for (int i = 0; i < 7; i++) t.runAfterDelay(30 + i * 22, () -> {
            if (Ride.mount(p) != null) Ride.mount(p).hurt(p.damageSources().mobAttack(husk), 10);
        });
        t.runAfterDelay(200, () -> {
            t.assertTrue(Ride.mount(p) == null && !p.isPassenger() && p.isAlive(), "six blows and it goes home");
            act(p, "whistle", "", 0, Vec3.ZERO);
            t.assertTrue(Ride.mount(p) == null, "and rests");
            SkillProbe.leave(p);
            t.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200, batch = "ride_dodge")
    public void dodge(GameTestHelper t) {
        ServerPlayer p = player(t);
        Mob husk = husk(t, 4, 6);
        t.runAfterDelay(SAFE, () -> {
            float health = p.getHealth();
            act(p, "dodge", "", 0, new Vec3(1, 0, 0));
            p.hurt(p.damageSources().mobAttack(husk), 6);
            t.assertTrue(p.getHealth() == health, "through the blow");
            p.hurt(p.damageSources().fall(), 9);
            t.assertTrue(p.getHealth() == health, "a roll takes the fall");
        });
        t.runAfterDelay(SAFE + 9, () -> act(p, "dodge", "", 0, new Vec3(1, 0, 0)));
        t.runAfterDelay(SAFE + 12, () -> {
            float health = p.getHealth();
            p.hurt(p.damageSources().mobAttack(husk), 6);
            t.assertTrue(p.getHealth() < health, "no rolling without end");
            SkillProbe.leave(p);
            t.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200, batch = "ride_hook")
    public void hook(GameTestHelper t) {
        ServerPlayer p = player(t);
        // A level gained on the way would throw the husk back out.
        Keeper.of(p).tag().putInt("level", 40);
        // Without its own free will a body does not fly either.
        Mob husk = t.spawn(EntityType.HUSK, new BlockPos(4, 2, 7));
        husk.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).setBaseValue(0);
        Vec3 at = t.absoluteVec(new Vec3(4, 2, 1));
        p.teleportTo(t.getLevel(), at.x, at.y, at.z, 0, 0);
        double far = husk.distanceTo(p);
        act(p, "hook", "", husk.getId(), husk.position());
        t.assertTrue(Ride.mode(p).isEmpty(), "no hook, no throw");
        Ride.learn(p, "hook", 1);
        act(p, "hook", "", husk.getId(), husk.position());
        t.assertTrue(Ride.mode(p).equals("swing"), "it holds");
        t.assertFalse(Ride.heavy(husk), "a husk is light");
        t.runAfterDelay(18, () -> {
            t.assertTrue(husk.distanceTo(p) < 3.2, "it comes here: " + far + " to " + husk.distanceTo(p));
            t.assertTrue(Ride.mode(p).isEmpty(), "and the line is free again");
            SkillProbe.leave(p);
            t.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100, batch = "ride_lock")
    public void lock(GameTestHelper t) {
        ServerPlayer p = player(t);
        Ride.learn(p, Kind.GOOSE);
        act(p, "whistle", "", 0, Vec3.ZERO);
        Ride.lock(p, true);
        p.setPlayerInput(0, 0, true, true);
        t.assertTrue(Ride.jumps(p), "the jump key can be read");
        t.runAfterDelay(5, () -> {
            t.assertTrue(p.isPassenger(), "locked in the saddle");
            Ride.lock(p, false);
        });
        t.runAfterDelay(10, () -> {
            t.assertFalse(p.isPassenger(), "and free again");
            SkillProbe.leave(p);
            t.succeed();
        });
    }

    /** Mounts are for the way to a boss, and the hook is for nobody who has a name or an owner. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100, batch = "ride_manners")
    public void manners(GameTestHelper t) {
        ServerPlayer p = player(t);
        var wolf = t.spawnWithNoFreeWill(EntityType.WOLF, new BlockPos(2, 2, 6));
        var villager = t.spawnWithNoFreeWill(EntityType.VILLAGER, new BlockPos(6, 2, 6));
        t.assertTrue(Ride.holds(wolf), "a wild wolf can be hooked");
        wolf.tame(p);
        t.assertFalse(Ride.holds(wolf) || Ride.holds(villager) || Ride.holds(p), "pets, people and players cannot");
        Ride.learn(p, Kind.HARE);
        act(p, "whistle", "", 0, Vec3.ZERO);
        t.assertTrue(p.isPassenger(), "in the saddle");
        var boss = dev.worldkeepers.mob.MobSystem.spawn(t.getLevel(), "firstmark:bandit_chief", t.absolutePos(new BlockPos(4, 2, 14)));
        boss.setNoAi(true);
        boss.setTarget(p);
        t.runAfterDelay(15, () -> {
            boss.setTarget(p);
            t.assertTrue(!p.isPassenger() && Ride.mount(p) == null, "it wants nothing to do with a boss");
            act(p, "whistle", "", 0, Vec3.ZERO);
            t.assertTrue(Ride.mount(p) == null, "and does not come back while the boss is awake");
            boss.discard();
            SkillProbe.leave(p);
            t.succeed();
        });
    }
}
