package dev.worldkeepers.client.travel;

import com.google.gson.JsonObject;
import dev.worldkeepers.client.Scenes;
import dev.worldkeepers.client.ui.MapScreen;
import dev.worldkeepers.client.ui.MapStore;
import dev.worldkeepers.core.Design;
import dev.worldkeepers.core.Sched;
import dev.worldkeepers.travel.Pins;
import dev.worldkeepers.travel.Waystations;
import dev.worldkeepers.world.Travel;
import dev.worldkeepers.world.WorldSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.function.Consumer;

/** Pictures of the lamps, the map and the beams, see ./check shots. */
final class TravelScenes {
    private static BlockPos lit;

    private TravelScenes() {}

    private static void server(Minecraft mc, Consumer<ServerPlayer> run) {
        var server = mc.getSingleplayerServer();
        if (server != null) server.execute(() -> run.accept(server.getPlayerList().getPlayers().getFirst()));
    }

    /** Lamps with places of the plan, lit with a click like any other. */
    private static void lamps(ServerPlayer p) {
        String[] places = {"town", "cellar", "fort", "pond", "watchtower"};
        for (int i = 0; i < places.length; i++) {
            BlockPos at = new BlockPos(p.getBlockX() - 30 + i * 22, p.getBlockY(), p.getBlockZ() + (i == 0 ? 14 : 20 + i * 9));
            WorldSystem.MARKS.get("waystation").place(p.serverLevel(), "", at, new WorldSystem.Site("firstmark:" + places[i], "firstmark", new JsonObject(), at, Rotation.CLOCKWISE_180, new BoundingBox(at)));
            if (i == 4) continue;
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.TORCH, 9));
            for (BlockPos b : BlockPos.betweenClosed(at.offset(-4, 0, -4), at.offset(4, 9, 4))) if (BuiltInRegistries.BLOCK.getKey(p.level().getBlockState(b).getBlock()).getPath().equals("waystation_lamp_cold")) {
                p.gameMode.useItemOn(p, p.level(), p.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(b), net.minecraft.core.Direction.UP, b.immutable(), false));
                if (i == 0) lit = b.immutable();
                break;
            }
        }
        for (int i = 0; i < 4; i++) {
            CompoundTag t = new CompoundTag();
            t.putString("n", List.of("Iron here", "Fishing spot", "Our farm", "Cave").get(i));
            t.putString("ns", "firstmark");
            t.putInt("x", p.getBlockX() - 60 + i * 34);
            t.putInt("y", p.getBlockY());
            t.putInt("z", p.getBlockZ() + 70 + i * 90);
            Pins.ask(p, "pin", t);
        }
    }

    static void init() {
        Scenes.add("travel_stops", mc -> server(mc, p -> {
            List<String> all = List.copyOf(Design.section("travel").getAsJsonObject("stops").keySet());
            for (int i = 0; i < all.size(); i++) {
                BlockPos at = p.blockPosition().offset(-30 + i % 6 * 12, 0, 14 + i / 6 * 16);
                Travel.raise(p.serverLevel(), "worldkeepers:stop_" + all.get(i) + (i % 3 == 0 ? "_big" : ""), at, Rotation.CLOCKWISE_180);
                for (BlockPos b : BlockPos.betweenClosed(at.offset(-4, 0, -4), at.offset(4, 13, 4))) if (i % 2 == 0 && BuiltInRegistries.BLOCK.getKey(p.level().getBlockState(b).getBlock()).getPath().equals("waystation_lamp_cold")) p.level().setBlock(b.immutable(), BuiltInRegistries.BLOCK.get(ResourceLocation.parse("firstmark:waystation_lamp")).defaultBlockState(), 2);
            }
            p.teleportTo(p.serverLevel(), p.getX(), p.getY() + 9, p.getZ() - 9, 0, 18);
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
        }), 60);
        Scenes.add("travel_beams", mc -> {
            mc.setScreen(null);
            server(mc, p -> {
                lamps(p);
                p.teleportTo(p.serverLevel(), p.getX(), p.getY() + 3, p.getZ() - 12, 0, 2);
                p.getAbilities().flying = true;
                p.onUpdateAbilities();
            });
        }, 70);
        // A lit lamp opens the map by itself: this is the click on one.
        Scenes.add("travel_choose", mc -> {
            mc.setScreen(null);
            server(mc, p -> {
                if (lit == null) lamps(p);
                p.teleportTo(p.serverLevel(), lit.getX() + .5, lit.getY() - 1, lit.getZ() - 3, 0, 0);
                p.gameMode.useItemOn(p, p.level(), p.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(lit), net.minecraft.core.Direction.UP, lit, false));
            });
        }, 80);
        Scenes.add("travel_pins", mc -> {
            MapScreen map = new MapScreen();
            mc.setScreen(map);
            if (!MapStore.pins.isEmpty()) map.choose(MapStore.pins.getFirst().id());
        }, 80);
        // ./check shots travel_gate real: the big lamp of the town as a player finds it.
        Scenes.add("travel_gate", mc -> server(mc, p -> Sched.in(120, () -> Waystations.dark(p.server, "firstmark").stream().filter(Waystations.Stop::big).findFirst().ifPresent(s -> {
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            // From where nothing stands in between.
            Vec3 to = Vec3.atBottomCenterOf(s.pos()).add(0, 3, 0);
            for (int i = 0; i < 16; i++) {
                Vec3 eye = to.add(Math.cos(i * Math.PI / 8) * 12, 4, Math.sin(i * Math.PI / 8) * 12);
                if (!p.level().getBlockState(BlockPos.containing(eye)).isAir() || p.level().clip(new ClipContext(eye, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p)).getLocation().distanceTo(to) > 5) continue;
                p.teleportTo(p.serverLevel(), eye.x, eye.y - 1.6, eye.z, (float) Math.toDegrees(Math.atan2(eye.x - to.x, to.z - eye.z)), 20);
                return;
            }
        }))), 260);
        Scenes.add("travel_name", mc -> mc.setScreen(new TravelClient.NameScreen("", "Home of Dev")), 20);
    }
}
