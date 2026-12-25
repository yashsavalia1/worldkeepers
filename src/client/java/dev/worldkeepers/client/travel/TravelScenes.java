package dev.worldkeepers.client.travel;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.worldkeepers.client.Scenes;
import dev.worldkeepers.client.ui.MapScreen;
import dev.worldkeepers.client.ui.MapStore;
import dev.worldkeepers.client.ui.UiClient;
import dev.worldkeepers.core.Design;
import dev.worldkeepers.core.Sched;
import dev.worldkeepers.travel.Pins;
import dev.worldkeepers.travel.Waystations;
import dev.worldkeepers.world.Travel;
import dev.worldkeepers.world.WorldSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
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

import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/** Pictures of the lamps, the map and the beams, see ./check shots. */
final class TravelScenes {
    private static BlockPos lit;

    private TravelScenes() {}

    private static void server(Minecraft mc, Consumer<ServerPlayer> run) {
        var server = mc.getSingleplayerServer();
        if (server != null) server.execute(() -> run.accept(server.getPlayerList().getPlayers().getFirst()));
    }

    private static void later(Minecraft mc, int ms, Runnable run) {
        CompletableFuture.delayedExecutor(ms, TimeUnit.MILLISECONDS, mc).execute(run);
    }

    private static void say(String what, boolean right) {
        System.out.println("HARNESS NAV " + (right ? "ok   " : "WRONG ") + what);
    }

    private static void navigate(String key, String name, int x, int z, String icon) {
        if (MapStore.goal == null || !MapStore.goal.key().equals(key) || MapStore.goal.x() != x) {
            if (MapStore.goal != null) TravelClient.goal(null);
            TravelClient.goal(new MapStore.Goal(key, name, "firstmark", x, Minecraft.getInstance().player.getBlockY(), z, icon, 0));
        }
    }

    /** What a player knows of the first world after a while. */
    private static void places(Minecraft mc) {
        int x = mc.player.getBlockX(), z = mc.player.getBlockZ();
        String[][] all = {{"city", "Firstmark Town", "city", "-40", "30"}, {"mill", "Old Mill", "tower", "150", "-60"}, {"yard", "Bone Yard", "skull", "-120", "-90"}, {"farm", "Rowan Farm", "farm", "60", "-40"}};
        JsonArray sites = new JsonArray();
        for (String[] s : all) {
            JsonObject o = new JsonObject();
            o.addProperty("id", "firstmark:" + s[0]);
            o.addProperty("name", s[1]);
            o.addProperty("icon", s[2]);
            o.addProperty("found", true);
            o.addProperty("x", x + Integer.parseInt(s[3]));
            o.addProperty("y", mc.player.getBlockY());
            o.addProperty("z", z + Integer.parseInt(s[4]));
            sites.add(o);
        }
        JsonObject one = new JsonObject(), maps = new JsonObject(), map = new JsonObject();
        one.addProperty("x", x);
        one.addProperty("z", z + 12);
        one.add("sites", sites);
        maps.add("firstmark", one);
        map.add("maps", maps);
        UiClient.map = map;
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
        Scenes.add("nav_map", mc -> {
            mc.getWindow().setWindowed(1704, 960);
            mc.options.guiScale().set(3);
            mc.resizeDisplay();
            server(mc, p -> {
                if (lit == null) lamps(p);
            });
            later(mc, 1500, () -> {
                places(mc);
                navigate("site:firstmark:mill", "Old Mill", mc.player.getBlockX() + 150, mc.player.getBlockZ() - 60, "tower");
                mc.setScreen(new MapScreen());
            });
        }, 70);
        // Right click, then what a hand would do. The words in the log say whether it did.
        Scenes.add("nav_new_pin", mc -> {
            MapScreen map = new MapScreen();
            mc.setScreen(map);
            int had = MapStore.pins.size();
            map.mouseClicked(120, 210, 1);
            map.mouseReleased(120, 210, 1);
            later(mc, 600, () -> say("right click, a pin at once", MapStore.pins.size() == had + 1 && !MapStore.pins.getLast().name().isEmpty()));
        }, 30);
        Scenes.add("nav_after_click", mc -> {
            MapScreen map = (MapScreen) mc.screen;
            int had = MapStore.pins.size();
            map.keyPressed(GLFW.GLFW_KEY_D, 0, 0);
            map.charTyped('d', 0);
            map.charTyped('o', 0);
            map.keyPressed(GLFW.GLFW_KEY_ENTER, 0, 0);
            later(mc, 400, () -> {
                say("D while typing keeps the pin, Enter names it: " + MapStore.pins.getLast().name(), MapStore.pins.size() == had && MapStore.pins.getLast().name().equals("do"));
                map.keyPressed(GLFW.GLFW_KEY_D, 0, 0);
            });
            later(mc, 800, () -> {
                say("D removes the chosen pin", MapStore.pins.size() == had - 1);
                map.mouseClicked(260, 80, 1);
            });
            later(mc, 1200, () -> {
                map.keyPressed(GLFW.GLFW_KEY_ESCAPE, 0, 0);
                say("Escape keeps the pin: " + MapStore.pins.getLast().name(), MapStore.pins.size() == had && mc.screen == map);
                // The mouse of the pictures never moves, so whatever is lit now was left behind by the click.
                for (var c : map.children()) if (c instanceof Button b && b.getMessage().getString().equals("+")) {
                    mc.setLastInputType(net.minecraft.client.InputType.MOUSE);
                    map.mouseClicked(b.getX() + 5, b.getY() + 5, 0);
                    map.mouseReleased(b.getX() + 5, b.getY() + 5, 0);
                    say("no light on a button after the click", b.isFocused() && !b.isHoveredOrFocused());
                }
            });
        }, 60);
        Scenes.add("nav_near", mc -> {
            mc.setScreen(null);
            places(mc);
            navigate("site:firstmark:mill", "Old Mill", mc.player.getBlockX() + 30, mc.player.getBlockZ() + 45, "tower");
            server(mc, p -> {
                p.teleportTo(p.serverLevel(), p.getX(), p.getY(), p.getZ() - 30, -20, 0);
                for (int i = 0; i < 2; i++) {
                    CompoundTag t = new CompoundTag();
                    t.putString("ns", "firstmark");
                    t.putInt("x", p.getBlockX() - 40 + i * 60);
                    t.putInt("y", p.getBlockY());
                    t.putInt("z", p.getBlockZ() + 25 - i * 50);
                    Pins.ask(p, "pin", t);
                }
            });
        }, 60);
        Scenes.add("nav_far", mc -> navigate("world:firstmark/fort@900,300", "The Bandit Fort", mc.player.getBlockX() + 500, mc.player.getBlockZ() + 700, "door"), 40);
        Scenes.add("nav_other_world", mc -> TravelClient.goal(new MapStore.Goal("site:museum:hall", "Great Hall", "museum", 10, 64, 10, "temple", 0)), 40);
        Scenes.add("nav_ended", mc -> TravelClient.goal(MapStore.goal), 40);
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
