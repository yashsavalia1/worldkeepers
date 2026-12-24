package dev.worldkeepers.client.ride;

import dev.worldkeepers.client.Scenes;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.ride.Kind;
import dev.worldkeepers.ride.Mount;
import dev.worldkeepers.ride.Ride;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.function.Consumer;

/** Pictures for ./check shots. They press the real keys, so each one also proves that the thing works, and prints how fast and how far. */
final class RideScenes {
    private interface Script {
        void tick(Minecraft mc, LocalPlayer p, int t);
    }

    private static Script script;
    private static int t;
    private static Vec3 from = Vec3.ZERO;

    private RideScenes() {}

    static void init() {
        // What a new player sees of glider and hook: the card, both slots with and without something in them, the page.
        Scenes.add("ability_card", mc -> {
            mc.setScreen(null);
            server(mc, p -> Ride.learn(p, "glider", 1));
        }, 130);
        Scenes.add("ability_card_mount", mc -> server(mc, p -> Ride.learn(p, Kind.CENTIPEDE)), 130);
        for (String place : Ride.PLACES) Scenes.add("ability_over_" + place, mc -> {
            mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));
            var w = mc.getWindow();
            for (var slot : mc.player.inventoryMenu.slots) if (slot instanceof dev.emi.trinkets.TrinketSlot ts && ts.getType().getName().equals(place))
                org.lwjgl.glfw.GLFW.glfwSetCursorPos(w.getWindow(), ((w.getGuiScaledWidth() - 176) / 2. + slot.x + 8) * w.getScreenWidth() / w.getGuiScaledWidth(), ((w.getGuiScaledHeight() - 166) / 2. + slot.y + 8) * w.getScreenHeight() / w.getGuiScaledHeight());
        }, 20);
        Scenes.add("ability_page", mc -> mc.setScreen(dev.worldkeepers.client.ui.AbilitiesPage.open("glider")), 20);
        Scenes.add("ability_page_locked", mc -> mc.setScreen(dev.worldkeepers.client.ui.AbilitiesPage.open("hook")), 20);
        if (System.getProperty("harness.out") == null) return;
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (script != null && mc.player != null) script.tick(mc, mc.player, t++);
        });
        for (Kind k : Kind.values()) {
            add("ride_" + k.id, 62, k, mc -> {}, (mc, p, t) -> {
                keys(mc, t > 22, false, false);
                if (t == 30) from = p.position();
                if (t % 10 == 0) System.out.printf("HARNESS RIDE %s %d z=%.1f v=%.2f %s%n", k.id, t, p.getZ(), p.getVehicle() == null ? -1 : p.getVehicle().getDeltaMovement().horizontalDistance(), p.level().isLoaded(p.blockPosition()));
                if (t == 60) System.out.printf("HARNESS RIDE %s %.2f blocks per second%n", k.id, p.position().subtract(from).horizontalDistance() / 1.5);
                turn(mc, p, 125, 12);
            });
        }
        add("ride_snail_cliff", 74, Kind.SNAIL, mc -> cliff(mc), (mc, p, t) -> {
            keys(mc, t > 14, t > 40, false);
            if (t > 50) turn(mc, p, 120, 14);
        });
        add("ride_centipede_wall", 62, Kind.CENTIPEDE, mc -> Scenes.command(mc, "fill ~-6 ~ ~10 ~6 ~24 ~12 bricks"), (mc, p, t) -> {
            keys(mc, t > 14, false, false);
            if (t > 40) look(p, 0, 10);
            if (t % 20 == 0) System.out.printf("HARNESS RIDE wall %d y=%.1f%n", t, p.getY());
        });
        add("ride_seat_carpet", 70, Kind.SEAT, mc -> cliff(mc), (mc, p, t) -> {
            keys(mc, t > 14, t > 38, false);
            if (t > 56) turn(mc, p, 145, 24);
            if (t % 20 == 0) System.out.printf("HARNESS RIDE carpet %d y=%.1f z=%.1f%n", t, p.getY(), p.getZ());
        });
        add("ride_moth_air", 78, Kind.MOTH, mc -> {}, (mc, p, t) -> {
            keys(mc, t > 20, t > 16 && t < 40, false);
            look(p, 0, t < 60 ? -30 : 5);
            if (t % 20 == 0) System.out.printf("HARNESS RIDE moth %d y=%.1f%n", t, p.getY());
            if (t > 66) turn(mc, p, 150, 20);
        });
        add("ride_seven_ball", 60, Kind.SEVEN, mc -> {}, (mc, p, t) -> {
            keys(mc, t > 14, t > 20, false);
            if (t > 50) turn(mc, p, 110, 12);
        });
        add("ride_hare_jump", 74, Kind.HARE, mc -> {}, (mc, p, t) -> {
            keys(mc, t > 16, t > 20 && t < 42, false);
            if (t % 5 == 0 && t > 40) System.out.printf("HARNESS RIDE hare %d y=%.1f%n", t, p.getY());
            if (t > 52) turn(mc, p, 130, -8);
        });
        add("ride_glide", 74, null, mc -> tower(mc), (mc, p, t) -> {
            keys(mc, t > 10, opens(p, t), false);
            look(p, t > 56 ? 14 : 0, t < 50 ? 14 : 6);
            if (t == 12) mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            if (t % 15 == 0) System.out.printf("HARNESS RIDE glide %d %s y=%.1f z=%.1f%n", t, RideClient.mode(), p.getY(), p.getZ());
        });
        add("ride_glide_eyes", 74, null, mc -> tower(mc), (mc, p, t) -> {
            keys(mc, t > 10, opens(p, t), false);
            look(p, t > 60 ? (t - 60) * 4 : 0, t < 50 ? 10 : -6);
        });
        add("ride_swing", 46, null, mc -> Scenes.command(mc, "fill ~-3 ~20 ~14 ~3 ~34 ~17 stone_bricks"), (mc, p, t) -> {
            look(p, 0, t < 20 ? -52 : -30);
            if (t == 16) KeyMapping.click(net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper.getBoundKeyOf(RideClient.HOOK));
            RideClient.HOOK.setDown(t >= 16);
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            keys(mc, t > 18, false, false);
            if (t % 8 == 0) System.out.printf("HARNESS RIDE swing %d %s y=%.1f z=%.1f v=%.2f%n", t, RideClient.mode(), p.getY(), p.getZ(), p.getDeltaMovement().length());
        });
        add("ride_ledge", 52, null, mc -> wall(mc), (mc, p, t) -> {
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            // Towards it, jump, and once the hands hold: no more keys.
            boolean hangs = RideClient.mode().equals("hang");
            keys(mc, t > 10 && !hangs, !hangs && p.getZ() > 2.1, false);
            if (hangs) look(p, 38, 8);
            if (t > 9 && t < 40 && t % 5 == 0) System.out.printf("HARNESS RIDE ledge %d %s y=%.1f%n", t, RideClient.mode(), p.getY());
        });
        add("ride_roll", 25, null, mc -> {}, (mc, p, t) -> {
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            keys(mc, t > 4, false, false);
            if (t == 20) KeyMapping.click(net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper.getBoundKeyOf(RideClient.DODGE));
        });
        add("ride_slide", 33, null, mc -> {}, (mc, p, t) -> {
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            keys(mc, t > 4, false, t > 24);
            mc.options.keySprint.setDown(t > 4);
        });
        add("ride_poses", 40, null, mc -> {}, (mc, p, t) -> {
            keys(mc, false, false, false);
            look(p, 0, -8);
            if (t == 8) friends(mc, p);
            for (var o : FRIENDS) {
                o.setDeltaMovement(.9, 0, 0);
                if (RideClient.mode(o).equals("roll")) RideClient.SINCE.put(o.getId(), o.tickCount - 4);
            }
        });
        add("ride_stable", 12, null, mc -> {}, (mc, p, t) -> {
            keys(mc, false, false, false);
            if (t == 6) mc.setScreen(new StableScreen());
        });
    }

    private static void add(String name, int ticks, Kind kind, Consumer<Minecraft> build, Script s) {
        Scenes.add(name, mc -> {
            mc.setScreen(null);
            mc.options.hideGui = !name.equals("ride_stable");
            keys(mc, false, false, false);
            script = null;
            server(mc, p -> {
                if (Ride.mount(p) != null) Ride.act(p, new dev.worldkeepers.ride.RideNet.Do("whistle", "", 0, Vec3.ZERO));
                p.stopRiding();
                p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                p.removeAllEffects();
                p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 9999, 4, false, false));
                p.setHealth(p.getMaxHealth());
                // An unloaded chunk has its ground at the bottom of the world.
                for (int x = -2; x <= 2; x++) for (int z = -2; z <= 4; z++) p.serverLevel().getChunk(((int) p.getX() + 90 >> 4) + x, z);
                p.teleportTo(p.serverLevel(), p.getX() + 90, p.level().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, (int) p.getX() + 90, 0), .5, 0, 8);
                Ride.learn(p, "glider", 1);
                Ride.learn(p, "glider", 2);
                Ride.learn(p, "hook", 1);
                for (Kind k : Kind.values()) Ride.learn(p, k);
                p.connection.send(new net.minecraft.network.protocol.game.ClientboundClearTitlesPacket(true));
                Keeper.of(p).sync();
            });
            build.accept(mc);
            if (kind != null) server(mc, p -> Ride.act(p, new dev.worldkeepers.ride.RideNet.Do("tint", "", new int[]{0xC0563A, 0x4A78C8, 0xF2B950, 0x7A5CA8, 0x4E8C7A}[kind.ordinal() % 5], Vec3.ZERO)));
            t = 0;
            script = (m, p, t) -> {
                // Between this picture and the next scene, which wants an untouched player.
                if (t > ticks + 2) {
                    end(m);
                    return;
                }
                if (t == 6) m.options.setCameraType(kind == null ? CameraType.FIRST_PERSON : CameraType.THIRD_PERSON_BACK);
                if (t == 8 && kind != null) RideClient.send("choose", kind.id, 1, Vec3.ZERO);
                s.tick(m, p, t);
            };
        }, ticks);
    }

    private static void end(Minecraft mc) {
        script = null;
        keys(mc, false, false, false);
        mc.options.keySprint.setDown(false);
        RideClient.HOOK.setDown(false);
        Motion.reset();
        mc.options.setCameraType(CameraType.FIRST_PERSON);
        for (var o : FRIENDS) {
            RideClient.OTHERS.remove(o.getId());
            mc.level.removeEntity(o.getId(), net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
        }
        FRIENDS.clear();
        server(mc, p -> {
            if (Ride.mount(p) != null) Ride.act(p, new dev.worldkeepers.ride.RideNet.Do("whistle", "", 0, Vec3.ZERO));
        });
    }

    private static final java.util.List<net.minecraft.client.player.RemotePlayer> FRIENDS = new java.util.ArrayList<>();

    /** Seven others, seen from the side, the way the server tells about them. */
    private static void friends(Minecraft mc, LocalPlayer p) {
        String[] modes = {"glide", "glide", "glide", "roll", "slide", "hang", "swing"};
        double[][] at = {{8, 5}, {0, 5.6}, {-8.5, 5}, {8, 0}, {3.4, 0}, {-2, 1.2}, {-7.5, .8}};
        for (int i = 0; i < modes.length; i++) {
            var o = new net.minecraft.client.player.RemotePlayer(mc.level, new com.mojang.authlib.GameProfile(new java.util.UUID(7, i), "Friend" + i));
            o.setId(-900 - i);
            Vec3 v = p.position().add(at[i][0], at[i][1], 11);
            o.moveTo(v.x, v.y, v.z, -90, 0);
            o.setOldPosAndRot();
            o.yBodyRot = o.yBodyRotO = o.yHeadRot = o.yHeadRotO = -90;
            mc.level.addEntity(o);
            FRIENDS.add(o);
            RideClient.OTHERS.put(o.getId(), new dev.worldkeepers.ride.RideNet.Pose(o.getId(), modes[i], i + 1, new int[]{0xE8762C, 0x4A78C8, 0x7A5CA8, 0, 0, 0, 0}[i], 0, modes[i].equals("roll") ? new Vec3(1, 0, 0) : v.add(3, 7, 0)));
            RideClient.SINCE.put(o.getId(), 0);
        }
    }

    /** Off the edge first, then one press in the air. */
    private static boolean opens(LocalPlayer p, int t) {
        return !p.onGround() && p.getDeltaMovement().y < -.3 && RideClient.mode().isEmpty() && t % 4 == 0;
    }

    private static void wall(Minecraft mc) {
        server(mc, p -> {
            var at = p.blockPosition();
            for (int x = -4; x <= 4; x++) for (int z = 4; z <= 8; z++) for (int y = 0; y < 3; y++) p.level().setBlock(at.offset(x, y, z), net.minecraft.world.level.block.Blocks.BRICKS.defaultBlockState(), 2);
        });
    }

    private static void server(Minecraft mc, Consumer<ServerPlayer> run) {
        var server = mc.getSingleplayerServer();
        server.execute(() -> run.accept(server.getPlayerList().getPlayers().getFirst()));
    }

    private static void cliff(Minecraft mc) {
        server(mc, p -> {
            var at = p.blockPosition();
            for (int x = -5; x <= 5; x++) for (int z = -4; z <= 14; z++) for (int y = 0; y < 26; y++) if (y > 21 || z == 14) p.level().setBlock(at.offset(x, y, z), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 2);
            p.teleportTo(p.serverLevel(), p.getX(), at.getY() + 26, p.getZ(), 0, 8);
        });
    }

    private static void tower(Minecraft mc) {
        server(mc, p -> {
            var at = p.blockPosition();
            for (int x = -2; x <= 2; x++) for (int z = -2; z <= 3; z++) p.level().setBlock(at.offset(x, 29, z), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 2);
            for (int x = -2; x <= 2; x++) for (int z = 40; z <= 46; z++) p.level().setBlock(at.offset(x, -1, z), net.minecraft.world.level.block.Blocks.MAGMA_BLOCK.defaultBlockState(), 2);
            p.teleportTo(p.serverLevel(), p.getX(), at.getY() + 30, p.getZ(), 0, 8);
        });
    }

    private static void keys(Minecraft mc, boolean forward, boolean jump, boolean sneak) {
        mc.options.keyUp.setDown(forward);
        mc.options.keyJump.setDown(jump);
        mc.options.keyShift.setDown(sneak);
    }

    private static void look(LocalPlayer p, float yaw, float pitch) {
        p.setYRot(yaw);
        p.setXRot(pitch);
    }

    /** The camera walks around while the animal keeps its way. */
    private static void turn(Minecraft mc, LocalPlayer p, float yaw, float pitch) {
        if (!(p.getVehicle() instanceof Mount m) || t < 57) return;
        look(p, yaw, pitch);
        p.yRotO = yaw;
        p.xRotO = pitch;
        m.setYRot(0);
        m.yRotO = m.yBodyRot = m.yBodyRotO = m.yHeadRot = m.yHeadRotO = 0;
        p.yBodyRot = p.yBodyRotO = p.yHeadRot = p.yHeadRotO = 0;
        mc.options.keyUp.setDown(false);
    }
}
