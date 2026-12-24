package dev.worldkeepers.test;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.block.BlockSystem;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.mob.WkMob;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.InteractionResult;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.piston.PistonStructureResolver;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.IntFunction;

/** What one can do at home, pressed like a player presses it. */
public final class WorkshopTests implements FabricGameTest {
    private static Item item(String id) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
    }

    private static ServerPlayer player(GameTestHelper t) {
        ServerPlayer p = CombatTests.player(t);
        p.getAbilities().instabuild = false;
        return p;
    }

    private static void use(ServerPlayer p, String hook) {
        Hooks.USES.get("workshop:" + hook).use(p, p.serverLevel(), p.blockPosition(), p.getMainHandItem());
    }

    private static void call(Method m, Object... args) {
        try {
            m.invoke(null, args);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void press(ServerPlayer p, int slot) {
        p.containerMenu.clicked(slot, 0, ClickType.PICKUP, p);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "workshop")
    public void everyStationAnswers(GameTestHelper t) {
        List<String> missing = new ArrayList<>();
        for (String section : List.of("blocks", "items")) for (var o : Content.objects(Content.file("workshop"), section)) {
            String use = Content.str(o, "use", "");
            if (!use.isEmpty() && !Hooks.USES.containsKey(use)) missing.add(Content.str(o, "id", "") + " wants " + use);
        }
        t.assertTrue(missing.isEmpty(), missing.toString());
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "workshop")
    public void researchCountsOnce(GameTestHelper t) {
        ServerPlayer p = player(t);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item("workshop:raincress"), 5));
        use(p, "research");
        t.assertTrue(p.getMainHandItem().getCount() == 4 && Keeper.of(p).sub("workshop_finds").size() == 1, "one is laid out");
        use(p, "research");
        press(p, 5);
        t.assertTrue(p.getInventory().countItem(item("workshop:raincress")) == 4, "the same thing is never taken twice");
        ItemStack relic = new ItemStack(item("workshop:tagalong"));
        p.setItemInHand(InteractionHand.MAIN_HAND, relic);
        use(p, "research");
        press(p, 5);
        t.assertTrue(p.getInventory().countItem(relic.getItem()) == 1, "a weapon is never taken");
        CombatTests.leave(p);
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "workshop")
    public void sellingPressesThePrice(GameTestHelper t) {
        ServerPlayer p = player(t);
        Item good = item("workshop:raincress"), coin = item("worldkeepers:coin");
        int first = 0, last = 0;
        for (int i = 0; i < 10; i++) {
            p.getInventory().clearContent();
            p.getInventory().add(new ItemStack(good, 8));
            use(p, "trade");
            press(p, 0);
            t.assertTrue(p.getInventory().countItem(good) == 0, "the lot is handed over");
            last = p.getInventory().countItem(coin);
            if (i == 0) first = last;
        }
        t.assertTrue(first >= 1 && last < first, "ten lots in a row bring less: " + first + " then " + last);
        p.getInventory().clearContent();
        use(p, "trade");
        press(p, 0);
        press(p, 18);
        t.assertTrue(p.getInventory().isEmpty(), "nothing for nothing");
        CombatTests.leave(p);
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "workshop")
    public void aParcelArrives(GameTestHelper t) throws ReflectiveOperationException {
        ServerPlayer a = player(t), b = player(t);
        Method enter = Class.forName("dev.worldkeepers.worlds.Desk").getDeclaredMethod("enter", ServerPlayer.class);
        enter.setAccessible(true);
        enter.invoke(null, a);
        enter.invoke(null, b);
        a.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND, 3));
        use(a, "post");
        for (int i = 27; i < 45 && !a.getMainHandItem().isEmpty(); i++) {
            press(a, i);
            if (a.getMainHandItem().isEmpty()) break;
            use(a, "post");
        }
        t.assertTrue(a.getMainHandItem().isEmpty(), "it is on its way");
        use(b, "post");
        for (int i = 0; i < 3 && b.getInventory().countItem(Items.DIAMOND) == 0; i++) press(b, 0);
        t.assertTrue(b.getInventory().countItem(Items.DIAMOND) == 3, "and all of it arrives");
        b.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.EMERALD, 2));
        use(b, "post");
        press(b, 28);
        t.assertTrue(b.getInventory().countItem(Items.EMERALD) == 0, "who is alone may write to themselves");
        use(b, "post");
        for (int i = 0; i < 3 && b.getInventory().countItem(Items.EMERALD) == 0; i++) press(b, 0);
        t.assertTrue(b.getInventory().countItem(Items.EMERALD) == 2, "and gets that too");
        CombatTests.leave(a);
        CombatTests.leave(b);
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "workshop", timeoutTicks = 400)
    public void aRoomGrowsAroundWhatYouBuilt(GameTestHelper t) throws ReflectiveOperationException {
        ServerPlayer p = player(t);
        ServerLevel level = p.serverLevel();
        Class<?> claims = Class.forName("dev.worldkeepers.worlds.Claims");
        use(p, "room");
        Method all = claims.getDeclaredMethod("all", net.minecraft.server.MinecraftServer.class), room = claims.getDeclaredMethod("room", int.class), grow = claims.getDeclaredMethod("grow", ServerPlayer.class, ServerLevel.class, CompoundTag.class), friend = claims.getDeclaredMethod("friend", CompoundTag.class, ServerPlayer.class);
        for (Method m : List.of(all, room, grow, friend)) m.setAccessible(true);
        CompoundTag claim = ((CompoundTag) all.invoke(null, p.server)).getCompound("room_" + p.getStringUUID());
        BlockPos at = (BlockPos) room.invoke(null, claim.getInt("n"));
        t.assertTrue(!level.getBlockState(at).isAir(), "there is a floor");
        t.assertTrue((boolean) friend.invoke(null, claim, p), "it is theirs");
        BlockPos mine = at.offset(1, 2, 1);
        level.setBlock(mine, Blocks.DIAMOND_BLOCK.defaultBlockState(), 3);
        for (int i = 0; i < 4; i++) grow.invoke(null, p, level, claim);
        t.assertTrue(claim.getInt("stage") == 4, "as big as it gets");
        t.assertTrue(level.getBlockState(mine).is(Blocks.DIAMOND_BLOCK), "what was built stays");
        t.assertTrue(!level.getBlockState(at.offset(20, 0, 0)).isAir(), "and there is more ground");
        CombatTests.leave(p);
        t.succeed();
    }

    /** Claimed: x 0 to 3, from y 2 up. Everything beyond is nobody's. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "workshop")
    public void nothingGetsAtAPlot(GameTestHelper t) throws ReflectiveOperationException {
        ServerPlayer owner = player(t), stranger = player(t);
        ServerLevel level = owner.serverLevel();
        Class<?> claims = Class.forName("dev.worldkeepers.worlds.Claims");
        Field where = claims.getDeclaredField("where"), known = claims.getDeclaredField("known"), boxes = claims.getDeclaredField("boxes");
        Method claim = claims.getDeclaredMethod("claim", ServerPlayer.class, String.class, int.class), all = claims.getDeclaredMethod("all", net.minecraft.server.MinecraftServer.class);
        for (var a : List.of(where, known, boxes)) a.setAccessible(true);
        for (var a : List.of(claim, all)) a.setAccessible(true);
        Object home = where.get(null);
        try {
            claim.invoke(null, owner, "plot_test", 0);
            where.set(null, level.dimension());
            known.set(null, level.getServer());
            boxes.set(null, Map.of("plot_test", BoundingBox.fromCorners(t.absolutePos(new BlockPos(0, 2, 0)), t.absolutePos(new BlockPos(3, 7, 7)))));

            t.assertTrue(level.mayInteract(owner, at(t, 1, 2, 1)) && !level.mayInteract(stranger, at(t, 1, 2, 1)) && level.mayInteract(stranger, at(t, 5, 2, 1)), "only the owner builds here");

            t.setBlock(new BlockPos(4, 2, 0), Blocks.STONE);
            t.assertTrue(!pushes(t, 5, 2, 0, Direction.WEST, true), "no piston pushes in");
            t.assertTrue(pushes(t, 3, 2, 0, Direction.EAST, true), "the owner's may push out");
            t.setBlock(new BlockPos(3, 3, 0), Blocks.STONE);
            t.assertTrue(!pushes(t, 5, 3, 0, Direction.WEST, false), "no piston pulls out");
            t.setBlock(new BlockPos(2, 4, 0), Blocks.STONE);
            t.assertTrue(pushes(t, 3, 4, 0, Direction.WEST, true) && pushes(t, 0, 4, 0, Direction.EAST, false), "the owner's work inside");

            for (var wet : List.of(Blocks.WATER, Blocks.LAVA)) {
                t.setBlock(new BlockPos(4, 1, 2), Blocks.STONE);
                t.setBlock(new BlockPos(3, 1, 2), Blocks.STONE);
                t.setBlock(new BlockPos(3, 2, 2), Blocks.REDSTONE_WIRE);
                flow(t, wet, 4, 2, 2);
                t.assertTrue(level.getBlockState(at(t, 3, 2, 2)).is(Blocks.REDSTONE_WIRE) && level.getBlockState(at(t, 5, 2, 2)).is(wet), wet + " stays outside");
                t.setBlock(new BlockPos(1, 1, 2), Blocks.STONE);
                flow(t, wet, 1, 2, 2);
                t.assertTrue(level.getBlockState(at(t, 2, 2, 2)).is(wet), wet + " flows inside");
                for (int x = 0; x < 8; x++) for (int z = 0; z < 8; z++) t.setBlock(new BlockPos(x, 2, z), Blocks.AIR);
            }

            pour(t, 4, 2, 4, Direction.WEST);
            t.assertTrue(level.getBlockState(at(t, 3, 2, 4)).isAir(), "no dispenser pours in");
            pour(t, 1, 2, 4, Direction.EAST);
            t.assertTrue(level.getBlockState(at(t, 2, 2, 4)).is(Blocks.WATER), "the owner's does");

            HopperBlockEntity out = hopper(t, 2, 1, 6), in = hopper(t, 1, 3, 6);
            t.assertTrue(!HopperBlockEntity.suckInItems(level, out) && out.isEmpty(), "no hopper empties a chest from below");
            t.assertTrue(HopperBlockEntity.suckInItems(level, in) && !in.isEmpty(), "the owner's does");

            for (int x = 3; x < 5; x++) for (int y = 4; y < 7; y++) t.setBlock(new BlockPos(x, y, 3), Blocks.OAK_PLANKS);
            var fire = level.getGameRules().getRule(GameRules.RULE_DOFIRETICK);
            boolean before = fire.get();
            try {
                fire.set(true, level.getServer());
                for (int x : new int[]{3, 4}) {
                    BlockPos flame = at(t, x, 5, 4);
                    RandomSource random = RandomSource.create(1234);
                    for (int i = 0; i < 400; i++) {
                        level.setBlock(flame, Blocks.FIRE.defaultBlockState(), 2 | 16);
                        level.getBlockState(flame).tick(level, flame, random);
                    }
                    level.setBlock(flame, Blocks.AIR.defaultBlockState(), 2 | 16);
                }
            } finally {
                fire.set(before, level.getServer());
            }
            for (int y = 4; y < 7; y++) t.assertTrue(level.getBlockState(at(t, 3, y, 3)).is(Blocks.OAK_PLANKS), "nothing burns here");
            t.assertTrue(!level.getBlockState(at(t, 4, 5, 3)).is(Blocks.OAK_PLANKS), "it would have burned");

            for (int x = 3; x < 5; x++) t.setBlock(new BlockPos(x, 5, 3), Blocks.OAK_PLANKS);
            level.explode(null, at(t, 4, 5, 5).getX() + .5, at(t, 4, 5, 5).getY() + .5, at(t, 4, 5, 5).getZ() + .5, 4, Level.ExplosionInteraction.TNT);
            t.assertTrue(level.getBlockState(at(t, 3, 5, 3)).is(Blocks.OAK_PLANKS) && !level.getBlockState(at(t, 4, 5, 3)).is(Blocks.OAK_PLANKS), "nothing is blown up here");
        } finally {
            ((CompoundTag) all.invoke(null, level.getServer())).remove("plot_test");
            where.set(null, home);
            known.set(null, null);
            CombatTests.leave(owner);
            CombatTests.leave(stranger);
        }
        t.succeed();
    }

    private static BlockPos at(GameTestHelper t, int x, int y, int z) {
        return t.absolutePos(new BlockPos(x, y, z));
    }

    private static boolean pushes(GameTestHelper t, int x, int y, int z, Direction way, boolean out) {
        return new PistonStructureResolver(t.getLevel(), at(t, x, y, z), way, out).resolve();
    }

    private static void flow(GameTestHelper t, net.minecraft.world.level.block.Block wet, int x, int y, int z) {
        t.setBlock(new BlockPos(x, y, z), wet);
        t.getLevel().getFluidState(at(t, x, y, z)).tick(t.getLevel(), at(t, x, y, z));
    }

    private static void pour(GameTestHelper t, int x, int y, int z, Direction way) {
        t.setBlock(new BlockPos(x, y, z), Blocks.DISPENSER.defaultBlockState().setValue(DirectionalBlock.FACING, way));
        ((DispenserBlockEntity) t.getLevel().getBlockEntity(at(t, x, y, z))).setItem(0, new ItemStack(Items.WATER_BUCKET));
        t.getLevel().getBlockState(at(t, x, y, z)).tick(t.getLevel(), at(t, x, y, z), t.getLevel().random);
    }

    private static HopperBlockEntity hopper(GameTestHelper t, int x, int y, int z) {
        t.setBlock(new BlockPos(x, y, z), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
        t.setBlock(new BlockPos(x, y + 1, z), Blocks.CHEST);
        ((ChestBlockEntity) t.getLevel().getBlockEntity(at(t, x, y + 1, z))).setItem(0, new ItemStack(Items.DIAMOND, 3));
        return (HopperBlockEntity) t.getLevel().getBlockEntity(at(t, x, y, z));
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "workshop", timeoutTicks = 200)
    public void aRideArrivesAndLeavesNothing(GameTestHelper t) throws ReflectiveOperationException {
        ServerPlayer p = player(t);
        ServerLevel level = p.serverLevel();
        Class<?> carrier = Class.forName("dev.worldkeepers.worlds.Carrier");
        Method along = carrier.getDeclaredMethod("along", List.class, double.class), go = carrier.getDeclaredMethod("go", ServerPlayer.class, String.class, IntFunction.class, Consumer.class);
        along.setAccessible(true);
        go.setAccessible(true);
        Method back = carrier.getDeclaredMethod("back", ServerPlayer.class);
        back.setAccessible(true);
        Vec3 home = p.position(), a = home.add(0, 1, 0), b = a.add(0, 12, 20);
        boolean[] landed = {false};
        Consumer<ServerPlayer> end = q -> landed[0] = q.position().distanceTo(b) < 3;
        go.invoke(null, p, "basket", along.invoke(null, List.of(a, a.add(0, 12, 0), b), .8), end);
        t.assertTrue(p.isPassenger(), "they sit");
        CompoundTag saved = Keeper.of(p).sub("carrier").copy();
        t.runAfterDelay(20, () -> t.assertTrue(p.isPassenger() && !p.hurt(level.damageSources().generic(), 4), "nobody is hurt on the way"));
        t.succeedWhen(() -> {
            t.assertTrue(landed[0] && !p.isPassenger(), "they get there and off");
            t.assertTrue(level.getEntitiesOfClass(Display.class, new AABB(a, b).inflate(6), e -> e.getTags().contains("wk_ride")).isEmpty(), "no seat stays behind");
            call(back, p);
            t.assertTrue(p.position().distanceTo(home) > 5, "whoever arrived stays there");
            Keeper.of(p).sub("carrier").merge(saved);
            call(back, p);
            t.assertTrue(p.position().distanceTo(home) < 1, "a crash on the way puts them back to the start");
            CombatTests.leave(p);
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "workshop")
    public void theLentHeartBeatsOnce(GameTestHelper t) {
        ServerPlayer p = player(t);
        use(p, "heartbeat");
        t.assertTrue(Keeper.of(p).tag().getBoolean("lent_heart"), "one beat is lent");
        Keeper.of(p).tag().putBoolean("lent_heart", false);
        use(p, "heartbeat");
        t.assertTrue(!Keeper.of(p).tag().getBoolean("lent_heart"), "one a day");
        CombatTests.leave(p);
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "workshop")
    public void theOtherHandPaysToo(GameTestHelper t) {
        ServerPlayer p = player(t);
        Item good = item("workshop:raincress"), coin = item("worldkeepers:coin");
        p.getInventory().clearContent();
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(good, 8));
        use(p, "trade");
        press(p, 0);
        t.assertTrue(p.getInventory().countItem(coin) > 0 && p.getOffhandItem().isEmpty(), "sold once and gone");
        CombatTests.leave(p);
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "workshop", timeoutTicks = 100)
    public void theOvenKeepsWhatIsInIt(GameTestHelper t) {
        ServerPlayer p = player(t);
        p.getInventory().clearContent();
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.RAW_IRON, 64));
        use(p, "oven");
        t.assertTrue(p.getMainHandItem().isEmpty() && Keeper.of(p).tag().getInt("oven_n") == 128, "what bakes is saved with the player");
        t.runAfterDelay(60, () -> {
            t.assertTrue(p.getInventory().countItem(Items.IRON_INGOT) == 128 && !Keeper.of(p).tag().contains("oven_item"), "two of each, once: " + p.getInventory().countItem(Items.IRON_INGOT));
            CombatTests.leave(p);
            t.succeed();
        });
    }

    /** A batch of its own: a lot stays while any other player is near, and the other tests stand next door. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "workshop_bell")
    public void theProvingBellCountsRounds(GameTestHelper t) throws ReflectiveOperationException {
        ServerPlayer p = player(t);
        Method round = Class.forName("dev.worldkeepers.worlds.Workshop").getDeclaredMethod("round", ServerPlayer.class);
        round.setAccessible(true);
        for (int n = 1; n <= 3; n++) {
            use(p, "proving");
            List<WkMob> lot = lot(p);
            t.assertTrue(!lot.isEmpty(), "the bell calls somebody");
            use(p, "proving");
            t.assertTrue(lot(p).equals(lot), "one lot at a time");
            call(round, p);
            t.assertTrue(best(p) == n - 1, "nothing counts while they stand");
            lot.forEach(m -> m.remove(Entity.RemovalReason.KILLED));
            Vec3 at = p.position();
            p.moveTo(at.x + 60, at.y, at.z);
            call(round, p);
            p.moveTo(at.x, at.y, at.z);
            call(round, p);
            t.assertTrue(best(p) == n, "round " + n + " is written once, not " + best(p));
        }
        use(p, "proving");
        List<WkMob> left = lot(p);
        p.moveTo(p.getX() + 60, p.getY(), p.getZ());
        call(round, p);
        t.assertTrue(best(p) == 3 && !Keeper.of(p).tag().contains("proving_row"), "running away ends the row and keeps the best");
        t.assertTrue(!left.isEmpty() && left.stream().noneMatch(Entity::isAlive), "and the lot goes home");
        p.moveTo(p.getX() - 60, p.getY(), p.getZ());
        use(p, "proving");
        Method lost = round.getDeclaringClass().getDeclaredMethod("lost", ServerPlayer.class);
        lost.setAccessible(true);
        List<WkMob> last = lot(p);
        call(lost, p);
        t.assertTrue(!last.isEmpty() && last.stream().noneMatch(Entity::isAlive), "whoever logs out leaves nobody standing");
        ServerPlayer friend = player(t);
        use(p, "proving");
        List<WkMob> shared = lot(p);
        call(lost, p);
        t.assertTrue(!shared.isEmpty() && shared.stream().allMatch(Entity::isAlive), "a friend may finish it");
        use(friend, "proving");
        t.assertTrue(shared.stream().noneMatch(Entity::isAlive) && !lot(friend).isEmpty(), "or ring for a new one");
        CombatTests.leave(p);
        call(lost, friend);
        CombatTests.leave(friend);
        t.succeed();
    }

    private static List<WkMob> lot(ServerPlayer p) {
        return p.serverLevel().getEntitiesOfClass(WkMob.class, new AABB(p.blockPosition()).inflate(24), m -> m.isAlive() && m.getTags().contains("proving"));
    }

    private static double best(ServerPlayer p) {
        return Keeper.of(p).sub("records").getDouble("workshop:proving");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "workshop")
    public void theSpiritLevelWorksEverywhere(GameTestHelper t) {
        ServerPlayer p = player(t);
        t.assertTrue(!Worldkeepers.ns(p.level()).equals("workshop"), "this is another world");
        p.tickCount = 5;
        p.setOnGround(true);
        Hooks.EFFECTS.get("workshop:spirit_level").tick(p);
        p.moveTo(p.getX(), p.getY() + 7, p.getZ() + 4);
        p.setOnGround(false);
        p.setDeltaMovement(Vec3.ZERO);
        Hooks.EFFECTS.get("workshop:spirit_level").tick(p);
        t.assertTrue(p.getDeltaMovement().equals(Vec3.ZERO), "a jump is nobody's business");
        p.hurtTime = 9;
        Hooks.EFFECTS.get("workshop:spirit_level").tick(p);
        t.assertTrue(p.getDeltaMovement().z < -.1, "a hit pulls back to the last ground: " + p.getDeltaMovement());
        CombatTests.leave(p);
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "workshop")
    public void theWallHasAHookForEveryBoss(GameTestHelper t) {
        int bosses = (int) Content.all("mobs").values().stream().filter(m -> Content.str(m, "kind", "").equals("boss")).count();
        List<String> marks = Content.objects(Content.get("builds", "workshop:home"), "marks").stream().map(m -> Content.str(m, "k", "")).toList();
        for (int i = 0; i < bosses; i++) t.assertTrue(marks.contains("point:workshop:trophy_" + i), "no hook " + i + " of " + bosses);
        t.assertTrue(bosses >= 38, "only " + bosses + " bosses known");
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "workshop")
    public void homeStepsHaveBuildings(GameTestHelper t) {
        int steps = 0;
        for (var c : Content.objects(Content.file("workshop"), "changes")) for (var op : Content.objects(c, "ops")) {
            if (!Content.str(op, "op", "").equals("put")) continue;
            t.assertTrue(Content.get("builds", Content.str(op, "build", "")) != null, "no building " + op);
            if (Content.str(op, "site", "").equals("workshop:home")) steps++;
        }
        t.assertTrue(steps >= 12, "home grows in " + steps + " steps");
        t.succeed();
    }

    /** Jot once stood on the player's own block and took every use meant for something else. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "workshop")
    public void jotKeepsOutOfTheWay(GameTestHelper t) throws ReflectiveOperationException {
        Method behind = Class.forName("dev.worldkeepers.worlds.Workshop").getDeclaredMethod("behind", ServerPlayer.class);
        behind.setAccessible(true);
        ServerPlayer p = player(t);
        for (int x = 0; x < 8; x++) for (int z = 0; z < 8; z++) t.setBlock(x, 1, z, net.minecraft.world.level.block.Blocks.STONE);
        Vec3 at = t.absoluteVec(new Vec3(4, 2, 4));
        for (int yaw = -180; yaw < 180; yaw += 30) {
            p.moveTo(at.x, at.y, at.z, yaw, 0);
            BlockPos b = (BlockPos) behind.invoke(null, p);
            t.assertTrue(b != null, "no place at yaw " + yaw);
            Vec3 way = b.getBottomCenter().subtract(at);
            t.assertTrue(way.horizontalDistance() > 1.9, "too near at yaw " + yaw + ": " + way);
            t.assertTrue(way.normalize().dot(Vec3.directionFromRotation(0, yaw)) < .2, "in the picture at yaw " + yaw + ": " + way);
        }
        BlockPos first = (BlockPos) behind.invoke(null, p);
        ServerPlayer friend = player(t);
        friend.moveTo(first.getX() + .5, first.getY(), first.getZ() + .5, 0, 0);
        BlockPos next = (BlockPos) behind.invoke(null, p);
        t.assertTrue(next != null && next.getBottomCenter().distanceTo(friend.position()) >= 1.5, "stands on the friend who walks behind: " + next);
        CombatTests.leave(friend);
        p.moveTo(at.x, at.y + 20, at.z, 0, 0);
        t.assertTrue(behind.invoke(null, p) == null, "a place without a floor");
        CombatTests.leave(p);
        t.succeed();
    }

    private static InteractionResult click(ServerPlayer p, BlockPos at) {
        return UseBlockCallback.EVENT.invoker().interact(p, p.level(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
    }

    /** What a gap wants may lie in the bag, and a plank in the hand is handed over, not placed. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "workshop")
    public void aGapTakesThePartFromTheBag(GameTestHelper t) {
        ServerPlayer p = player(t);
        BlockPos at = t.absolutePos(new BlockPos(2, 2, 2));
        t.setBlock(2, 2, 2, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("workshop:gap_handle")));
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        click(p, at);
        t.assertTrue(BuiltInRegistries.BLOCK.getKey(p.level().getBlockState(at).getBlock()).getPath().equals("gap_handle"), "finished without a handle");
        p.getInventory().setItem(20, new ItemStack(item("workshop:pump_handle")));
        click(p, at);
        t.assertTrue(BuiltInRegistries.BLOCK.getKey(p.level().getBlockState(at).getBlock()).getPath().equals("pump_done"), "the handle in the bag was not found");
        t.assertTrue(p.getInventory().countItem(item("workshop:pump_handle")) == 0, "the handle is still there");
        p.setShiftKeyDown(true);
        t.setBlock(2, 2, 2, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("workshop:gap_plank")));
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STONE));
        t.assertTrue(click(p, at) == InteractionResult.PASS, "a stone can be placed while sneaking");
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.OAK_PLANKS, 2));
        t.assertTrue(click(p, at) == InteractionResult.SUCCESS && p.getMainHandItem().getCount() == 1, "a plank is handed over while sneaking");
        CombatTests.leave(p);
        t.succeed();
    }

    /** The bin of an isle has a share for everybody, once a day. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "workshop")
    public void anIsleHasSomethingForEverybody(GameTestHelper t) {
        ServerPlayer a = player(t), b = player(t);
        BlockPos at = t.absolutePos(new BlockPos(2, 2, 2));
        t.setBlock(2, 2, 2, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("workshop:tap_wet")));
        click(a, at);
        int got = a.getInventory().countItem(item("workshop:raincress"));
        click(a, at);
        click(b, at);
        t.assertTrue(got > 0 && a.getInventory().countItem(item("workshop:raincress")) == got, "the first gets " + got + ", then more on the same day");
        t.assertTrue(b.getInventory().countItem(item("workshop:raincress")) == got, "nothing is left for the second");
        CombatTests.leave(a);
        CombatTests.leave(b);
        t.succeed();
    }

    /** A friend who stands in front of somebody is no wall: the click goes on to the person behind. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "workshop_story")
    public void aFriendInFrontIsNoWall(GameTestHelper t) {
        ServerPlayer p = player(t), friend = player(t);
        BlockPos at = t.absolutePos(new BlockPos(3, 1, 5));
        var huff = dev.worldkeepers.mob.MobSystem.spawn(t.getLevel(), "workshop:huff", at);
        p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, huff.getEyePosition());
        friend.moveTo(p.getX(), p.getY(), p.getZ() + 1.2, 0, 0);
        t.assertTrue(net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.invoker().interact(p, p.level(), InteractionHand.MAIN_HAND, friend, null) != InteractionResult.PASS && dev.worldkeepers.story.Talks.busy(p), "the friend swallows the click");
        dev.worldkeepers.story.Talks.close(p);
        t.setBlock(3, 1, 4, Blocks.STONE);
        t.setBlock(3, 2, 4, Blocks.STONE);
        net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.invoker().interact(p, p.level(), InteractionHand.MAIN_HAND, friend, null);
        t.assertTrue(!dev.worldkeepers.story.Talks.busy(p), "a talk through a wall");
        t.setBlock(3, 1, 4, Blocks.AIR);
        t.setBlock(3, 2, 4, Blocks.AIR);
        huff.discard();
        CombatTests.leave(p);
        CombatTests.leave(friend);
        t.succeed();
    }

    /** The way leads to a part that lies about first. Whoever comes after the planting gets no bean that nothing asks for. */
    @SuppressWarnings("unchecked")
    @GameTest(template = EMPTY_STRUCTURE, batch = "workshop_story")
    public void theWayLeadsToThePart(GameTestHelper t) throws ReflectiveOperationException {
        ServerPlayer p = player(t);
        Class<?> save = Class.forName("dev.worldkeepers.story.Save"), quest = Class.forName("dev.worldkeepers.story.Save$Quest");
        Method of = save.getDeclaredMethod("of", net.minecraft.server.MinecraftServer.class), journal = dev.worldkeepers.story.Quests.class.getDeclaredMethod("journal", ServerPlayer.class);
        Method late = Class.forName("dev.worldkeepers.story.Shares").getDeclaredMethod("check", ServerPlayer.class, boolean.class);
        Field all = save.getDeclaredField("quests"), steps = quest.getDeclaredField("steps");
        var fresh = quest.getDeclaredConstructor();
        for (var x : List.of(of, journal, late, all, steps, fresh)) x.setAccessible(true);
        Map<String, Object> quests = (Map<String, Object>) all.get(of.invoke(null, p.server));
        Object old = quests.remove("workshop:one_short"), q = fresh.newInstance();
        java.util.Set<String> done = (java.util.Set<String>) steps.get(q);
        try {
            quests.put("workshop:one_short", q);
            done.addAll(List.of("bridge", "spare"));
            for (String part : List.of("pump_handle", "stove_door")) {
                String step = part.split("_")[0];
                t.assertTrue(pin(journal, p, step).equals("workshop:" + part), "without the " + part + " the way leads to " + pin(journal, p, step));
                p.getInventory().add(new ItemStack(item("workshop:" + part)));
                t.assertTrue(pin(journal, p, step).equals("workshop:" + step), "with the " + part + " the way leads to " + pin(journal, p, step));
            }
            done.addAll(List.of("pump", "stove", "wet"));
            late.invoke(null, p, true);
            t.assertTrue(p.getInventory().countItem(item("workshop:cutting")) == 0, "a bean for an isle that is finished");
        } finally {
            quests.remove("workshop:one_short");
            if (old != null) quests.put("workshop:one_short", old);
        }
        CombatTests.leave(p);
        t.succeed();
    }

    private static String pin(Method journal, ServerPlayer p, String step) throws ReflectiveOperationException {
        for (var q : (com.google.gson.JsonArray) journal.invoke(null, p)) if (Content.str(q.getAsJsonObject(), "id", "").equals("workshop:one_short"))
            for (var s : Content.objects(q.getAsJsonObject(), "steps")) if (Content.str(s, "id", "").equals(step)) return Content.str(s, "pin", "");
        return "nowhere";
    }

    /** The last third of One Short for two: a hand, one vote each, one lights the forge. Both are paid, and both are shown three ways on. */
    @SuppressWarnings("unchecked")
    @GameTest(template = EMPTY_STRUCTURE, batch = "workshop_two", timeoutTicks = 600)
    public void twoLightTheForge(GameTestHelper t) throws ReflectiveOperationException {
        ServerPlayer a = player(t), b = player(t);
        Class<?> save = Class.forName("dev.worldkeepers.story.Save"), quest = Class.forName("dev.worldkeepers.story.Save$Quest");
        Method of = save.getDeclaredMethod("of", net.minecraft.server.MinecraftServer.class), journal = dev.worldkeepers.story.Quests.class.getDeclaredMethod("journal", ServerPlayer.class);
        Field quests = save.getDeclaredField("quests"), votes = save.getDeclaredField("votes"), seen = save.getDeclaredField("seen"), steps = quest.getDeclaredField("steps");
        var fresh = quest.getDeclaredConstructor();
        for (var x : List.of(of, journal, quests, votes, seen, steps, fresh)) x.setAccessible(true);
        Object story = of.invoke(null, a.server);
        List<Map<String, Object>> parts = new ArrayList<>(), before = new ArrayList<>();
        for (Field x : List.of(quests, votes, seen)) {
            parts.add((Map<String, Object>) x.get(story));
            before.add(new java.util.LinkedHashMap<>(parts.getLast()));
            parts.getLast().keySet().removeIf(k -> k.contains("workshop:"));
        }
        Map<String, String> facts = Map.copyOf(Facts.all(a.server));
        for (String k : facts.keySet()) if (k.startsWith("workshop:") || k.endsWith(":resolution") || k.startsWith("worldkeepers:resolved")) Facts.set(a.server, k, null);
        Object q = fresh.newInstance();
        ((java.util.Set<String>) steps.get(q)).addAll(List.of("boards", "bridge", "spare", "pump", "stove", "cutting", "wet_bridge", "wet", "cold", "yard_bridge", "nearly"));
        parts.getFirst().put("workshop:one_short", q);
        for (ServerPlayer p : List.of(a, b)) p.getInventory().add(new ItemStack(item("workshop:heart_plate")));

        // Both answer NEARLY in the same tick.
        Hooks.signal(a, "workshop:picked_hand");
        Hooks.signal(b, "workshop:picked_hand");
        t.assertTrue(state(a, "one_short").equals("step:later"), "after the hand: " + state(a, "one_short"));
        Hooks.signal(b, "visit:workshop:later");
        t.assertTrue(state(a, "one_short").equals("step:vote"), "behind the door: " + state(a, "one_short"));
        dev.worldkeepers.story.Votes.pick(a, "share");
        t.assertTrue(state(a, "one_short").equals("step:vote"), "one of two does not decide");
        // Whoever another test left behind has a vote as well.
        List.copyOf(a.server.getPlayerList().getPlayers()).forEach(p -> dev.worldkeepers.story.Votes.pick(p, "share"));
        t.runAfterDelay(200, () -> {
            try {
                t.assertTrue(state(a, "one_short").equals("step:heat"), "after the vote: " + state(a, "one_short"));
                BlockPos fire = at(t, 5, 2, 5);
                t.setBlock(5, 2, 5, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("workshop:forge_cold")));
                Hooks.USES.get("workshop:forge").use(b, b.serverLevel(), fire, b.getMainHandItem());
                t.assertTrue(state(a, "one_short").equals("done"), "after the fire: " + state(a, "one_short"));
                for (ServerPlayer p : List.of(a, b)) {
                    for (var need : Map.of("master_rivet", 2, "tacksteel", 8, "last_part", 3, "gate_key", 1).entrySet())
                        t.assertTrue(p.getInventory().countItem(item("workshop:" + need.getKey())) >= need.getValue(), "each has what the first piece takes, " + need);
                    t.assertTrue(state(p, "first_heat").equals("step:work"), "then the forge: " + state(p, "first_heat"));
                }
                Hooks.signal(a, "craft:workshop:genesis_sword");
                t.assertTrue(state(b, "first_heat").equals("step:ask"), "one piece is made: " + state(b, "first_heat"));
                Hooks.signal(b, "workshop:asked_gates");
                Hooks.signal(a, "visit:workshop:gate_ring");
                t.assertTrue(state(a, "first_heat").equals("step:settle|step:settle_2|step:settle_3"), "three ways: " + state(a, "first_heat"));
                for (String world : List.of("buried_sun", "last_migration", "sleeping_kingdom")) t.assertTrue(Facts.get(a.server, world + ":gate").equals("open"), world + " stays shut");
                Facts.set(a.server, "last_migration:resolution", "keep");
                Hooks.signal(a, "workshop:none");
            } catch (RuntimeException e) {
                home(a, parts, before, facts, a, b);
                throw e;
            }
        });
        t.runAfterDelay(260, () -> {
            String now = state(b, "first_heat");
            home(a, parts, before, facts, a, b);
            t.assertTrue(now.equals("step:settle|step:settle_3"), "a settled world leaves the list: " + now);
            t.succeed();
        });
    }

    private static String state(ServerPlayer p, String quest) {
        return Facts.questState.apply(p, "workshop:" + quest);
    }

    /** Puts story and facts back as they were. */
    private static void home(ServerPlayer p, List<Map<String, Object>> parts, List<Map<String, Object>> before, Map<String, String> facts, ServerPlayer... all) {
        for (int i = 0; i < parts.size(); i++) {
            parts.get(i).clear();
            parts.get(i).putAll(before.get(i));
        }
        for (String k : List.copyOf(Facts.all(p.server).keySet())) if (!facts.containsKey(k)) Facts.set(p.server, k, null);
        facts.forEach((k, v) -> Facts.set(p.server, k, v));
        for (ServerPlayer x : all) CombatTests.leave(x);
    }

    /** A name cut out of a book is called a cutting too. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "workshop")
    public void onlyPlantsStartAnIsle(GameTestHelper t) throws ReflectiveOperationException {
        Method starts = Class.forName("dev.worldkeepers.worlds.Workshop").getDeclaredMethod("starts", ItemStack.class);
        starts.setAccessible(true);
        for (String id : List.of("workshop:cutting", "firstmark:tollys_cutting", "minecraft:poppy", "minecraft:oak_sapling")) t.assertTrue((boolean) starts.invoke(null, new ItemStack(item(id))), id + " starts nothing");
        for (String id : List.of("last_migration:cutting", "minecraft:stone")) t.assertTrue(!(boolean) starts.invoke(null, new ItemStack(item(id))), id + " is no plant");
        t.succeed();
    }

    /** Who a crouched click belongs to: a blade uses our blocks, but at a forge it is the smith's work and never the forge's page. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "workshop")
    public void crouchedClicksGoToTheRightOne(GameTestHelper t) {
        ServerPlayer p = player(t);
        int[] pages = {0};
        Hooks.onSignal((who, id, n) -> {
            if (who == p && id.equals("worldkeepers:forge")) pages[0]++;
        });
        BlockPos at = t.absolutePos(new BlockPos(2, 2, 2));
        for (String forge : List.of("worldkeepers:forge", "trades:folding_forge")) {
            t.setBlock(2, 2, 2, BuiltInRegistries.BLOCK.get(ResourceLocation.parse(forge)));
            for (var held : List.of(Items.IRON_SWORD, Items.IRON_AXE, item("museum:do_not_touch"), Items.OAK_PLANKS)) {
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(held));
                p.setShiftKeyDown(true);
                pages[0] = 0;
                click(p, at);
                t.assertTrue(pages[0] == 0, "crouched with " + held + " opens the page of " + forge);
                p.setShiftKeyDown(false);
                click(p, at);
                t.assertTrue(pages[0] == 1, "a plain click with " + held + " does not open " + forge);
            }
        }
        t.setBlock(2, 2, 2, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("workshop:gap_door")));
        p.setShiftKeyDown(true);
        for (var held : List.of(Items.IRON_SWORD, item("museum:do_not_touch"))) {
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(held));
            t.assertTrue(click(p, at) == InteractionResult.SUCCESS, "crouched with " + held + " the gap says nothing");
        }
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_AXE));
        t.assertTrue(click(p, at) == InteractionResult.PASS, "an axe loses its crouched click");
        CombatTests.leave(p);
        t.succeed();
    }

    /** Hitting what wants to be used gets an answer, with an empty hand and with a weapon, once in three seconds, and stops nobody from breaking it. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "workshop")
    public void aBlowAtThingsToUseIsAnswered(GameTestHelper t) throws ReflectiveOperationException {
        ServerPlayer p = player(t);
        p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(t.absolutePos(new BlockPos(3, 2, 4))));
        BlockPos at = t.absolutePos(new BlockPos(3, 2, 4));
        // A whole cube, one can look through between the legs of a table.
        t.setBlock(3, 2, 4, BlockSystem.DEFS.entrySet().stream().filter(e -> !Content.str(e.getValue(), "text", "").isEmpty() && e.getKey().defaultBlockState().isCollisionShapeFullBlock(p.level(), at) && !BlockSystem.answers(e.getKey().defaultBlockState()))
                .map(Map.Entry::getKey).min(java.util.Comparator.comparing(b -> BuiltInRegistries.BLOCK.getKey(b).toString())).orElseThrow());
        Method swing = Class.forName("dev.worldkeepers.combat.Moves").getDeclaredMethod("swing", ServerPlayer.class);
        swing.setAccessible(true);
        Field struck = Class.forName("dev.worldkeepers.block.BlockSystem").getDeclaredField("STRUCK");
        struck.setAccessible(true);
        var told = (Map<?, ?>) struck.get(null);
        for (int i = 0; i < 2; i++) t.assertTrue(AttackBlockCallback.EVENT.invoker().interact(p, p.level(), InteractionHand.MAIN_HAND, at, Direction.UP) == InteractionResult.PASS && told.containsKey(p), "an empty hand gets no answer, or cannot break it");
        told.remove(p);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item("museum:do_not_touch")));
        swing.invoke(null, p);
        t.assertTrue(told.containsKey(p), "a weapon gets no answer");
        told.remove(p);
        t.setBlock(3, 2, 4, Blocks.TARGET);
        AttackBlockCallback.EVENT.invoker().interact(p, p.level(), InteractionHand.MAIN_HAND, at, Direction.UP);
        t.assertTrue(!told.containsKey(p), "a target answers by itself");
        CombatTests.leave(p);
        t.succeed();
    }
}
