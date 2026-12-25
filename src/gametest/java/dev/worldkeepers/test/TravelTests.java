package dev.worldkeepers.test;

import com.google.gson.JsonObject;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.mob.MobDef;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.ride.Ride;
import dev.worldkeepers.skills.SkillProbe;
import dev.worldkeepers.travel.Pins;
import dev.worldkeepers.travel.Waystations;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public final class TravelTests implements FabricGameTest {
    private static ServerPlayer player(GameTestHelper t, BlockPos at) {
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        p.teleportTo(t.getLevel(), at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0);
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        p.getInventory().clearContent();
        return p;
    }

    private static void floor(ServerLevel l, BlockPos at) {
        Mock.land(l, at);
        for (BlockPos b : BlockPos.betweenClosed(at.offset(-9, -1, -9), at.offset(9, -1, 9))) l.setBlock(b.immutable(), Blocks.STONE.defaultBlockState(), 2);
        for (BlockPos b : BlockPos.betweenClosed(at.offset(-9, 0, -9), at.offset(9, 13, 9))) l.setBlock(b.immutable(), Blocks.AIR.defaultBlockState(), 2);
    }

    private static void mark(ServerLevel l, String place, BlockPos at, Rotation r) {
        floor(l, at);
        WorldSystem.MARKS.get("waystation").place(l, "", at, new WorldSystem.Site("firstmark:" + place, "firstmark", new JsonObject(), at, r, new BoundingBox(at)));
    }

    private static BlockPos lamp(ServerLevel l, BlockPos at, String id) {
        for (BlockPos b : BlockPos.betweenClosed(at.offset(-4, -1, -4), at.offset(4, 13, 4))) if (id(l.getBlockState(b)).equals(id)) return b.immutable();
        return null;
    }

    private static String id(BlockState s) {
        return BuiltInRegistries.BLOCK.getKey(s.getBlock()).toString();
    }

    private static void click(ServerPlayer p, BlockPos at) {
        p.gameMode.useItemOn(p, p.serverLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
    }

    private static String key(BlockPos at) {
        return "firstmark@" + at.asLong();
    }

    private static void go(ServerPlayer p, String from, BlockPos to) {
        CompoundTag t = new CompoundTag();
        t.putString("from", from);
        t.putString("to", key(to));
        Waystations.ask(p, "go", t);
    }

    private static final String COLD = "firstmark:waystation_lamp_cold", LIT = "firstmark:waystation_lamp";

    /** Dark until a torch, then from one to the other with a friend and a cow. A hit stops it. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 700, batch = "travel_lamps", skyAccess = true)
    public void lamps(GameTestHelper t) {
        ServerLevel l = t.getLevel();
        BlockPos a = t.absolutePos(new BlockPos(4, 2, 4)), b = a.offset(60, 0, 0);
        mark(l, "cellar_entrance", a, Rotation.NONE);
        mark(l, "fort", b, Rotation.CLOCKWISE_90);
        BlockPos la = lamp(l, a, COLD), lb = lamp(l, b, COLD);
        t.assertTrue(la != null && lb != null, "both buildings stand and are dark: " + la + " " + lb);
        ServerPlayer p = player(t, a.south(3)), friend = player(t, a.offset(2, 0, 3));
        List<String> heard = new ArrayList<>();
        Hooks.onSignal((who, id, n) -> {
            if ((who == p || who == friend) && id.startsWith("lamp:")) heard.add(id);
        });
        click(p, la);
        t.assertTrue(Waystations.lit(p.server, "firstmark").stream().noneMatch(s -> s.pos().equals(a)), "without a torch it stays dark");
        p.getInventory().add(new ItemStack(Items.TORCH, 2));
        click(p, la);
        t.assertTrue(id(l.getBlockState(la)).equals(LIT) && p.getInventory().countItem(Items.TORCH) == 1, "one torch lights it");
        t.assertTrue(heard.equals(List.of("lamp:firstmark", "lamp:firstmark")), "both who stand there hear of it: " + heard);
        t.assertTrue(Waystations.lit(p.server, "firstmark").stream().anyMatch(s -> s.pos().equals(a) && s.name().equals("The Root Cellar") && !s.big()), "it has the name of the place: " + Waystations.lit(p.server, "firstmark"));
        t.assertTrue(Waystations.safe(l, a.offset(20, 0, 0)) && !Waystations.safe(l, a.offset(30, 0, 0)), "no enemies within 24 blocks");
        Cow cow = EntityType.COW.create(l);
        cow.setNoAi(true);
        cow.moveTo(a.getX() - 2, a.getY(), a.getZ() + 3.5);
        l.addFreshEntity(cow);
        t.runAfterDelay(70, () -> go(p, key(a), b));
        t.runAfterDelay(120, () -> {
            t.assertTrue(p.blockPosition().closerThan(a, 8), "a dark lamp takes nobody");
            p.teleportTo(b.getX() - 3 + .5, b.getY(), b.getZ() + .5);
            click(p, lb);
            t.assertTrue(id(l.getBlockState(lb)).equals(LIT), "the second one burns");
            p.teleportTo(a.getX() + .5, a.getY(), a.getZ() + 3.5);
            go(p, key(a), b);
        });
        t.runAfterDelay(140, () -> {
            t.assertTrue(p.blockPosition().closerThan(a, 8), "not before two seconds");
            p.invulnerableTime = 0;
            p.hurt(p.damageSources().generic(), 1);
        });
        t.runAfterDelay(200, () -> {
            t.assertTrue(p.blockPosition().closerThan(a, 8), "a hit stops it");
            go(p, key(a), b);
        });
        t.runAfterDelay(300, () -> {
            t.assertTrue(p.blockPosition().closerThan(b, 6), "there: " + p.blockPosition() + " and not " + b);
            t.assertTrue(friend.blockPosition().closerThan(b, 6), "the friend came along: " + friend.blockPosition());
            t.assertTrue(cow.blockPosition().closerThan(b, 6), "the cow too: " + cow.blockPosition());
            t.assertTrue(p.level().noCollision(p) && p.getY() >= b.getY() - 1 && p.getY() < b.getY() + 2, "on the ground and not on the roof: " + p.position());
            cow.discard();
            SkillProbe.leave(friend);
            SkillProbe.leave(p);
            t.succeed();
        });
    }

    /** The big lamps of two towns lead into each other's world, but only for those who have been there. And nobody leaves a boss that fights. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 1600, batch = "travel_abroad", skyAccess = true)
    public void abroad(GameTestHelper t) {
        ServerLevel l = t.getLevel(), museum = EmptyThroneTests.open(l.getServer(), "museum");
        BlockPos a = t.absolutePos(new BlockPos(4, 2, 4)).offset(0, 0, 240), b = new BlockPos(3000, 220, 3000);
        mark(l, "town", a, Rotation.NONE);
        floor(museum, b);
        WorldSystem.MARKS.get("waystation").place(museum, "big", b, new WorldSystem.Site("museum:rotunda", "museum", new JsonObject(), b, Rotation.NONE, new BoundingBox(b)));
        ServerPlayer p = player(t, a.south(3)), friend = player(t, a.offset(1, 0, 3));
        p.getInventory().add(new ItemStack(Items.TORCH, 4));
        click(p, lamp(l, a, COLD));
        String here = Waystations.lit(p.server, "firstmark").stream().filter(s -> s.pos().equals(a) && s.big()).map(s -> "firstmark@town").findFirst().orElse("");
        t.assertTrue(!here.isEmpty(), "the lamp of a town is a big one: " + Waystations.lit(p.server, "firstmark"));
        CompoundTag go = new CompoundTag();
        go.putString("from", here);
        go.putString("to", "museum@town");
        ServerPlayer lighter = player(t, a.offset(30, 0, 0));
        lighter.teleportTo(museum, b.getX() + .5, b.getY(), b.getZ() + 3.5, 0, 0);
        lighter.getInventory().add(new ItemStack(Items.TORCH, 4));
        t.runAfterDelay(5, () -> {
            click(lighter, lamp(museum, b, COLD));
            t.assertTrue(Waystations.lit(p.server, "museum").stream().anyMatch(s -> s.big() && s.pos().equals(b)), "the museum's lamp burns");
            Waystations.ask(p, "go", go);
        });
        t.runAfterDelay(80, () -> {
            t.assertTrue(p.level() == l, "nobody gets into a world they have not been in");
            Keeper.of(p).sub("portals").putBoolean("museum", true);
            var def = MobDef.ALL.values().stream().filter(d -> d.kind.equals("miniboss")).findFirst().orElseThrow();
            WkMob boss = MobSystem.spawn(l, def.id, p.blockPosition());
            boss.setTarget(p);
            t.assertTrue(Ride.fight(p), "a boss that has a target fights");
            Waystations.ask(p, "go", go);
            boss.discard();
        });
        t.runAfterDelay(140, () -> {
            t.assertTrue(p.level() == l, "not out of a boss fight");
            Waystations.ask(p, "go", go);
        });
        t.succeedWhen(() -> {
            t.assertTrue(t.getTick() > 200 && p.level() == museum && p.blockPosition().closerThan(b, 7), "in the museum: " + p.level().dimension().location() + " " + p.blockPosition());
            t.assertTrue(friend.level() == l, "the friend has not been there and stays");
            SkillProbe.leave(lighter);
            SkillProbe.leave(friend);
            SkillProbe.leave(p);
            EmptyThroneTests.close(museum);
        });
    }

    /** The mark in the real town of a world becomes a lamp as soon as somebody comes near, and one can stand in front of it. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 1200, batch = "travel_town", skyAccess = true)
    public void town(GameTestHelper t) {
        ServerLevel l = EmptyThroneTests.open(t.getLevel().getServer(), "workshop");
        BoundingBox box = WorldSystem.site(l.getServer(), "workshop:home").box();
        List<net.minecraft.world.level.ChunkPos> all = net.minecraft.world.level.ChunkPos.rangeClosed(new net.minecraft.world.level.ChunkPos(box.minX() - 16 >> 4, box.minZ() - 16 >> 4), new net.minecraft.world.level.ChunkPos(box.maxX() + 16 >> 4, box.maxZ() + 16 >> 4)).toList();
        all.forEach(c -> l.setChunkForced(c.x, c.z, true));
        all.forEach(c -> l.getChunk(c.x, c.z));
        ServerPlayer p = player(t, t.absolutePos(new BlockPos(4, 2, 4)));
        p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
        p.getAbilities().flying = true;
        p.teleportTo(l, box.getCenter().getX(), box.maxY() + 3, box.getCenter().getZ(), 0, 0);
        t.succeedWhen(() -> {
            var stops = Waystations.dark(l.getServer(), "workshop").stream().filter(Waystations.Stop::big).toList();
            t.assertTrue(stops.size() == 1, "one big lamp in the town: " + Waystations.dark(l.getServer(), "workshop"));
            BlockPos at = lamp(l, stops.getFirst().pos(), COLD);
            t.assertTrue(at != null, "its building stands at " + stops);
            click(p, at);
            t.assertTrue(id(l.getBlockState(at)).equals(LIT), "and can be lit");
            System.out.println("TOWN LAMP " + stops);
            SkillProbe.leave(p);
            all.forEach(c -> l.setChunkForced(c.x, c.z, false));
            EmptyThroneTests.close(l);
        });
    }

    /** The Night Light: lit on one side, it burns on the other one as well. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 1200, batch = "travel_dream", skyAccess = true)
    public void dream(GameTestHelper t) {
        ServerLevel l = EmptyThroneTests.open(t.getLevel().getServer(), "sleeping_kingdom");
        int off = WorldSystem.mirror("sleeping_kingdom");
        BlockPos a = new BlockPos(300, 230, 300), b = a.east(off);
        t.assertTrue(off > 0, "the kingdom lies twice");
        floor(l, a);
        floor(l, b);
        WorldSystem.MARKS.get("waystation").place(l, "mill", a, new WorldSystem.Site("sleeping_kingdom:mill", "sleeping_kingdom", new JsonObject(), a, Rotation.NONE, new BoundingBox(a)));
        ServerPlayer p = player(t, t.absolutePos(new BlockPos(4, 2, 4)));
        p.getInventory().add(new ItemStack(Items.TORCH, 4));
        p.teleportTo(l, a.getX() + .5, a.getY(), a.getZ() + 3.5, 0, 0);
        t.runAfterDelay(10, () -> {
            click(p, lamp(l, a, COLD));
            t.assertTrue(lamp(l, a, LIT) != null, "it burns where one lit it");
            p.teleportTo(l, b.getX() + .5, b.getY(), b.getZ() + 3.5, 0, 0);
        });
        t.succeedWhen(() -> {
            t.assertTrue(t.getTick() > 12 && lamp(l, b, LIT) != null, "and in the dream");
            t.assertTrue(Waystations.lit(p.server, "sleeping_kingdom").stream().filter(s -> s.pos().equals(a)).count() == 1, "it is one lamp and not two");
            t.assertTrue(Waystations.safe(l, b.offset(10, 0, 0)), "no enemies there either");
            SkillProbe.leave(p);
            EmptyThroneTests.close(l);
        });
    }

    private static ItemStack thing(String id) {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)));
    }

    /** The Home Lamp: put up, named, found again with the Return Stone, and nobody else takes it. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400, batch = "travel_home", skyAccess = true)
    public void home(GameTestHelper t) {
        ServerLevel l = t.getLevel();
        BlockPos a = t.absolutePos(new BlockPos(4, 2, 4)).offset(0, 0, 120), far = a.offset(50, 0, 0);
        floor(l, a);
        floor(l, far);
        ServerPlayer p = player(t, a), other = player(t, a.offset(3, 0, 0));
        p.setItemInHand(InteractionHand.MAIN_HAND, thing("firstmark:home_lamp"));
        BlockPos at = a.offset(0, 0, 2);
        click(p, at.below());
        t.assertTrue(id(l.getBlockState(at)).equals("worldkeepers:home_lamp") && p.getMainHandItem().isEmpty(), "it stands: " + l.getBlockState(at));
        CompoundTag n = new CompoundTag();
        n.putString("key", key(at));
        n.putString("n", "Our Barn");
        Waystations.ask(other, "name", n);
        t.assertTrue(Waystations.lit(p.server, "firstmark").stream().noneMatch(s -> s.name().equals("Our Barn")), "only its owner names it");
        Waystations.ask(p, "name", n);
        t.assertTrue(Waystations.lit(p.server, "firstmark").stream().anyMatch(s -> s.name().equals("Our Barn") && s.pos().equals(at)), "it burns and has a name");
        other.gameMode.destroyBlock(at);
        t.assertTrue(id(l.getBlockState(at)).equals("worldkeepers:home_lamp"), "nobody else takes it");
        p.teleportTo(far.getX() + .5, far.getY(), far.getZ() + .5);
        p.setItemInHand(InteractionHand.MAIN_HAND, thing("firstmark:return_stone"));
        t.runAfterDelay(5, () -> p.gameMode.useItem(p, l, p.getMainHandItem(), InteractionHand.MAIN_HAND));
        t.runAfterDelay(120, () -> {
            t.assertTrue(p.blockPosition().closerThan(at, 5), "the stone leads to the last lamp: " + p.blockPosition());
            t.assertTrue(p.getCooldowns().isOnCooldown(p.getMainHandItem().getItem()), "and rests");
            p.gameMode.destroyBlock(at);
            t.assertTrue(Waystations.lit(p.server, "firstmark").stream().noneMatch(s -> s.pos().equals(at)), "gone from the map with its block");
            t.assertTrue(!l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(at).inflate(2), e -> BuiltInRegistries.ITEM.getKey(e.getItem().getItem()).toString().equals("firstmark:home_lamp")).isEmpty(), "and the lamp can be put up again");
            SkillProbe.leave(other);
            SkillProbe.leave(p);
            t.succeed();
        });
    }

    private static CompoundTag pin(int x, String name) {
        CompoundTag c = new CompoundTag();
        c.putString("n", name);
        c.putString("ns", "firstmark");
        c.putInt("x", x);
        c.putInt("y", 70);
        return c;
    }

    private static CompoundTag goal(String key) {
        CompoundTag c = pin(500, "Goal");
        c.putString("key", key);
        return c;
    }

    private static String goal(ServerPlayer p) {
        return Keeper.of(p).sub("travel").getCompound("goal").getString("key");
    }

    private static List<CompoundTag> pins(ServerPlayer p) {
        return Keeper.of(p).sub("travel").getList("pins", Tag.TAG_COMPOUND).stream().map(c -> (CompoundTag) c).toList();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200, batch = "travel_pins")
    public void pins(GameTestHelper t) {
        BlockPos a = t.absolutePos(new BlockPos(4, 2, 4));
        floor(t.getLevel(), a);
        ServerPlayer p = player(t, a), friend = player(t, a);
        for (int i = 0; i < 7; i++) Pins.ask(p, "pin", pin(100 + i, "Pin number " + i));
        Pins.ask(p, "pin", pin(100, "Twice"));
        t.assertTrue(pins(p).size() == 7, "seven pins, none twice: " + pins(p));
        CompoundTag last = pins(p).getLast(), i = new CompoundTag();
        i.putInt("i", last.getInt("i"));
        Pins.ask(p, "share", i);
        t.assertTrue(pins(friend).size() == 1 && pins(friend).getFirst().getString("n").equals("Pin number 6") && !pins(friend).getFirst().getString("from").isEmpty(), "one click and the friend has it: " + pins(friend));
        CompoundTag called = i.copy();
        called.putString("n", "Iron");
        Pins.ask(p, "call", called);
        t.assertTrue(last.getString("n").equals("Iron") && pins(friend).getFirst().getString("n").equals("Pin number 6"), "a new name, for me only");
        int color = last.getInt("c");
        Pins.ask(p, "color", i);
        t.assertTrue(last.getInt("c") != color, "another color");
        t.assertTrue(goal(p).isEmpty(), "a new pin is no goal by itself");
        Pins.ask(p, "goal", goal("site:firstmark:city"));
        t.assertTrue(goal(p).equals("site:firstmark:city") && pins(p).size() == 7, "the place itself is the goal, without a pin");
        Pins.ask(p, "goal", goal("site:firstmark:city"));
        t.assertTrue(goal(p).isEmpty(), "the same one again ends it");
        Pins.ask(p, "goal", goal("site:firstmark:city"));
        Pins.ask(p, "goal", goal("pin:" + last.getInt("i")));
        t.assertTrue(goal(p).equals("pin:" + last.getInt("i")), "only one goal, the last one chosen");
        CompoundTag bad = goal("site:nowhere");
        bad.putString("ns", "nowhere");
        CompoundTag saved = Keeper.of(p).sub("travel").getCompound("goal").copy();
        t.assertTrue(saved.getInt("x") == 500 && saved.getString("ns").equals("firstmark"), "it is kept with the character: " + saved);
        Pins.ask(p, "drop", i);
        t.assertTrue(pins(p).size() == 6 && goal(p).isEmpty(), "gone, and nobody navigates to it");
        Pins.ask(p, "goal", bad);
        t.assertTrue(goal(p).isEmpty(), "no goal in a world that is not there");
        Pins.ask(p, "goal", goal("lamp:x"));
        Hooks.signal(p, "place:firstmark/cellar");
        Hooks.signal(p, "place:firstmark/cellar");
        Hooks.signal(p, "won:firstmark/cellar");
        var found = Keeper.of(p).sub("travel").getList("found", Tag.TAG_COMPOUND);
        t.assertTrue(found.size() == 1 && found.getCompound(0).getBoolean("won") && found.getCompound(0).getString("n").equals("The Root Cellar"), "a found dungeon has its pin: " + found);
        p.kill();
        ServerPlayer[] again = {null};
        t.runAfterDelay(5, () -> {
            again[0] = p.server.getPlayerList().respawn(p, false, net.minecraft.world.entity.Entity.RemovalReason.KILLED);
            t.assertTrue(Keeper.of(again[0]).sub("travel").getCompound("death").getString("ns").equals("firstmark"), "a pin where one died");
            t.assertTrue(goal(again[0]).equals("lamp:x"), "the goal is still there after that");
            again[0].setPos(a.getX() + .5, a.getY(), a.getZ() + .5);
        });
        t.runAfterDelay(60, () -> {
            CompoundTag death = Keeper.of(again[0]).sub("travel").getCompound("death");
            t.assertTrue(death.isEmpty(), "it goes when one is back: " + death + " " + again[0].blockPosition() + " " + again[0].getHealth() + " " + again[0].isSpectator() + " " + p.server.getPlayerList().getPlayers().contains(again[0]));
            SkillProbe.leave(friend);
            SkillProbe.leave(again[0]);
            t.succeed();
        });
    }
}
