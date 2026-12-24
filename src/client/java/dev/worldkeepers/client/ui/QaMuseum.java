package dev.worldkeepers.client.ui;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.client.Scenes;
import dev.worldkeepers.core.Sched;
import dev.worldkeepers.dungeon.Dungeons;
import dev.worldkeepers.mob.Difficulty;
import dev.worldkeepers.story.StorySystem;
import dev.worldkeepers.world.Spread;
import dev.worldkeepers.world.WorldSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** Pictures of world 2: the arrival, the places that stand there once, the three entrances and rooms behind them. */
public final class QaMuseum {
    private QaMuseum() {}

    public static void init() {
        Scenes.add("museum_arrival", mc -> server(mc, p -> WorldSystem.warp(p, "museum")), 360);
        site("rotunda", 0, 1, 24, 0, 5, -20);
        site("rotunda", -4, 12, 24, 4, 0, -8);
        site("rotunda", -8, 1, 8, -18, 2, 15);
        site("rotunda", -8, 1, -4, -19, 2, -13);
        site("rotunda", 10, 1, -4, 16, 2, -16);
        site("rotunda", 10, 1, 6, 21, 1, 8);
        site("rotunda", 0, 1, 14, 14, 2, 14);
        site("rotunda", 14, 1, 120, 0, 60, 0);
        site("tea_garden", 0, 5, 30, 2, 2, -8);
        site("tea_garden", 16, 4, 14, 9, 3, -5);
        site("ferry", 4, 3, 26, 0, 6, -8);
        site("yards", 0, 6, 32, 0, 3, -6);
        site("closed_wing", 0, 30, 110, 0, 20, 0);
        site("closed_wing", 0, 2, 26, 0, 6, -20);
        for (String id : new String[]{"stores", "lighthouse", "gallery_88"}) outside(id);
        light();
        crates();
        for (String r : new String[]{"crate_mountain", "great_racks", "curtain_store", "clock_hall"}) inside("stores", r);
        for (String r : new String[]{"light_stairs", "bird_nests", "boat_room", "lamp_room"}) inside("lighthouse", r);
        for (String r : new String[]{"long_gallery", "bone_hall", "crown_room", "knights_hall"}) inside("gallery_88", r);
    }

    /** From one place of a building to another, both counted from its base as it was drawn. */
    private static void site(String id, double x, double y, double z, double tx, double ty, double tz) {
        Scenes.add("museum_" + id + "_" + Scenes.ALL.keySet().stream().filter(n -> n.startsWith("museum_" + id)).count(), mc -> server(mc, p -> {
            WorldSystem.Site s = WorldSystem.site(p.server, "museum:" + id);
            System.out.println("QA " + id + " " + (s == null ? "nowhere" : s.center().toShortString()));
            if (s != null) look(p, spot(s, x, y, z), spot(s, tx, ty, tz));
        }), 260);
    }

    /** From in front of it and a little above. */
    private static void outside(String id) {
        Scenes.add("museum_" + id, mc -> server(mc, p -> {
            ServerLevel level = Worldkeepers.level(p.server, "museum");
            BlockPos at = Dungeons.nearest(level, "museum/" + id, BlockPos.ZERO);
            System.out.println("QA " + id + " " + at);
            if (at == null) return;
            Spread.Spot s = Dungeons.at(level, at);
            Direction out = s == null || s.out() == null ? Direction.SOUTH : s.out();
            look(p, Vec3.atBottomCenterOf(at).add(-out.getStepX() * 55 + out.getStepZ() * 14, 12, -out.getStepZ() * 55 - out.getStepX() * 14), Vec3.atBottomCenterOf(at).add(0, 14, 0));
        }), 300);
    }

    /** From a corner of the room to the opposite one, in the next dungeon that has it. */
    private static void inside(String id, String room) {
        Scenes.add("museum_" + id + "_" + room, mc -> server(mc, p -> {
            ServerLevel level = Worldkeepers.level(p.server, "museum");
            for (int i = 0; i < 40; i++) {
                BlockPos at = Dungeons.nearest(level, "museum/" + id, new BlockPos((int) (Math.cos(i) * i * 60), 64, (int) (Math.sin(i) * i * 60)));
                Spread.Spot s = at == null ? null : Dungeons.at(level, at);
                if (s == null) continue;
                for (Spread.Room r : s.rooms()) if (r.id().endsWith(id + "_" + room)) {
                    var b = r.box();
                    p.setGameMode(GameType.SPECTATOR);
                    look(p, new Vec3(b.minX() + 2.5, b.minY() + (b.getYSpan() > 10 ? 9 : 3), b.minZ() + 2.5), new Vec3(b.maxX() - 1, b.minY() + 1, b.maxZ() - 1));
                    System.out.println("QA " + room + " " + b);
                    return;
                }
            }
            System.out.println("QA nowhere: " + room);
        }), 260);
    }

    /** Somebody on the stairs of the lighthouse: the light throws them off, the Stop Watch stops it. The log says both. */
    private static void light() {
        Scenes.add("museum_light", mc -> server(mc, p -> {
            BlockPos lamp = mark(p, "lighthouse", "own:beam");
            if (lamp == null) return;
            Vec3 c = Vec3.atBottomCenterOf(lamp);
            look(p, c.add(3, 5, 0), c.add(0, 3, 0));
            Sched.in(60, () -> {
                p.setGameMode(GameType.SURVIVAL);
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 240, 4, true, false));
                look(p, c.add(3, 5, 0), c.add(0, 3, 0));
                land(p);
            });
            double[] far = {0, 0};
            for (int i = 0; i < 80; i++) Sched.in(90 + i, () -> far[0] = Math.max(far[0], p.position().subtract(c).horizontalDistance()));
            Sched.in(175, () -> {
                look(p, c.add(3, 5, 0), c.add(0, 3, 0));
                land(p);
                ItemStack watch = StorySystem.stack("museum:stop_watch");
                p.setItemInHand(InteractionHand.MAIN_HAND, watch);
                p.gameMode.useItem(p, p.serverLevel(), watch, InteractionHand.MAIN_HAND);
            });
            for (int i = 0; i < 100; i++) Sched.in(200 + i, () -> far[1] = Math.max(far[1], p.position().subtract(c).horizontalDistance()));
            Sched.in(302, () -> {
                System.out.println("QA light: thrown " + far[0] + " blocks from the pole, with the Stop Watch " + far[1]);
                p.setGameMode(GameType.CREATIVE);
                look(p, c.add(5.2, 0, 5.2), c.add(0, 4, 0));
            });
        }), 480);
    }

    /** Somebody walks under a hanging crate. */
    private static void crates() {
        Scenes.add("museum_crates", mc -> server(mc, p -> {
            BlockPos at = mark(p, "stores", "own:drop");
            if (at == null) return;
            Vec3 c = Vec3.atBottomCenterOf(at);
            look(p, c.add(0, 0, 0), c.add(0, 1, 4));
            Sched.in(100, () -> {
                p.setGameMode(GameType.SURVIVAL);
                p.removeAllEffects();
                p.setHealth(p.getMaxHealth());
                look(p, c, c.add(0, 1, 4));
                land(p);
            });
            Sched.in(145, () -> {
                System.out.println("QA crate: health " + p.getHealth() + " of " + p.getMaxHealth());
                p.setGameMode(GameType.CREATIVE);
            });
        }), 180);
    }

    /** look() lets one fly, and the light spares whoever flies. */
    private static void land(ServerPlayer p) {
        p.getAbilities().flying = false;
        p.onUpdateAbilities();
    }

    /** The first mark of this kind in one of the next dungeons. */
    private static BlockPos mark(ServerPlayer p, String id, String key) {
        ServerLevel level = Worldkeepers.level(p.server, "museum");
        for (int i = 0; i < 40; i++) {
            BlockPos at = Dungeons.nearest(level, "museum/" + id, new BlockPos((int) (Math.cos(i) * i * 60), 64, (int) (Math.sin(i) * i * 60)));
            var all = at == null ? java.util.List.<BlockPos>of() : Dungeons.marks(level, at, key);
            if (!all.isEmpty()) return all.getFirst();
        }
        System.out.println("QA nowhere: " + key);
        return null;
    }

    private static Vec3 spot(WorldSystem.Site s, double x, double y, double z) {
        Vec3 v = switch (s.rotation()) {
            case NONE -> new Vec3(x, y, z);
            case CLOCKWISE_90 -> new Vec3(-z, y, x);
            case CLOCKWISE_180 -> new Vec3(-x, y, -z);
            default -> new Vec3(z, y, -x);
        };
        return Vec3.atBottomCenterOf(s.center()).add(v);
    }

    private static void look(ServerPlayer p, Vec3 from, Vec3 to) {
        Vec3 d = to.subtract(from.add(0, 1.6, 0));
        p.getAbilities().flying = true;
        p.onUpdateAbilities();
        p.teleportTo(Worldkeepers.level(p.server, "museum"), from.x, from.y, from.z, (float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG), (float) (-Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG));
    }

    private static void server(Minecraft mc, java.util.function.Consumer<ServerPlayer> run) {
        mc.options.hideGui = true;
        var server = mc.getSingleplayerServer();
        server.execute(() -> {
            Difficulty.set(server, Difficulty.FAIR);
            run.accept(server.getPlayerList().getPlayers().getFirst());
        });
    }
}
