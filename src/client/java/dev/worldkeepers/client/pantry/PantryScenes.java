package dev.worldkeepers.client.pantry;

import dev.worldkeepers.block.BlockSystem;
import dev.worldkeepers.client.Scenes;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.core.Sched;
import dev.worldkeepers.pantry.Foods;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

import java.util.function.Consumer;

/** Pictures for `check shots`. */
final class PantryScenes {
    private static final int START = 46;
    /** Every scene has a meadow of its own, so that no fire of the last one burns in it. */
    private static int spot;
    private static BlockPos here = new BlockPos(0, 160, 0);

    private PantryScenes() {}

    private static void server(Minecraft mc, Consumer<ServerPlayer> run) {
        mc.getSingleplayerServer().execute(() -> run.accept(mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst()));
    }

    /** A meadow in the air with some people on it who do not like us. */
    private static BlockPos stage(ServerPlayer p, float yaw, float pitch, double... foes) {
        ServerLevel level = p.serverLevel();
        BlockPos at = here = new BlockPos(spot++ % 60 * 96, 160, 0);
        p.stopRiding();
        for (Entity e : level.getAllEntities()) if (!(e instanceof Player)) Sched.in(1, e::discard);
        for (BlockPos b : BlockPos.betweenClosed(at.offset(-18, 0, -12), at.offset(18, 14, 34))) if (!level.getBlockState(b).isAir()) level.setBlock(b, Blocks.AIR.defaultBlockState(), 2);
        for (BlockPos b : BlockPos.betweenClosed(at.offset(-18, -1, -12), at.offset(18, -1, 34))) if (!level.getBlockState(b).is(Blocks.GRASS_BLOCK)) level.setBlock(b, Blocks.GRASS_BLOCK.defaultBlockState(), 2);
        for (int i = 0; i < 9; i++) {
            BlockPos tree = at.offset(-17 + i * 4, 0, 30 + i % 3);
            for (BlockPos b : BlockPos.betweenClosed(tree.offset(-2, 3, -1), tree.offset(1, 6 + i % 2, 1))) level.setBlock(b, Blocks.OAK_LEAVES.defaultBlockState(), 2);
            for (int y = 0; y < 4; y++) level.setBlock(tree.above(y), Blocks.OAK_LOG.defaultBlockState(), 2);
        }
        level.setDayTime(6000);
        level.setWeatherParameters(6000, 0, false, false);
        p.removeAllEffects();
        p.getInventory().clearContent();
        p.teleportTo(level, at.getX() + .5, 160, .5, yaw, pitch);
        EntityType<?>[] who = {EntityType.ZOMBIE, EntityType.HUSK, EntityType.SKELETON, EntityType.ZOMBIE, EntityType.CREEPER};
        Sched.in(4, () -> {
            for (int i = 0; i + 1 < foes.length; i += 2) {
                Mob z = (Mob) who[i / 2 % who.length].create(level);
                z.moveTo(at.getX() + foes[i] + .5, 160, foes[i + 1] + .5, 180, 0);
                // They can be lifted, pushed and turned into hens, and stay where they are.
                z.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).setBaseValue(0);
                z.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.FOLLOW_RANGE).setBaseValue(0);
                z.setSilent(true);
                z.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(Items.STONE_BUTTON));
                level.addFreshEntity(z);
            }
        });
        return at;
    }

    private static void use(ServerPlayer p, String id, BlockPos at) {
        ItemStack s = BlockSystem.stack("pantry:" + id + "*8");
        p.setItemInHand(InteractionHand.MAIN_HAND, s);
        p.getCooldowns().removeCooldown(s.getItem());
        Hooks.USES.get("pantry:" + id).use(p, p.serverLevel(), at, s);
    }

    /** wait: ticks between the first use and the picture. turn: where the player looks for the picture, after the last use. */
    private static void scene(String name, CameraType camera, float pitch, int wait, float[] turn, double[] foes, String... ids) {
        Scenes.add("pantry_" + name, mc -> {
            mc.setScreen(null);
            mc.options.keyUp.setDown(false);
            mc.options.setCameraType(camera);
            server(mc, p -> {
                stage(p, 0, pitch, foes);
                for (int i = 0; i < ids.length; i++) {
                    String id = ids[i];
                    Sched.in(START + i * 14, () -> use(p, id, null));
                }
                if (turn != null) Sched.in(START + ids.length * 14 - 8, () -> p.connection.teleport(p.getX(), p.getY(), p.getZ(), turn[0], turn[1]));
            });
        }, START + wait);
    }

    static void init() {
        CameraType eyes = CameraType.FIRST_PERSON, back = CameraType.THIRD_PERSON_BACK, front = CameraType.THIRD_PERSON_FRONT;
        double[] crowd = {-2, 6, 0, 7, 2, 6, -1, 9, 3, 8}, none = {}, far = {-2, 17, 0, 18, 2, 17, 1, 20, -3, 20}, close = {-2, 2, 2, 3, 0, 4, -3, 4, 3, 1};
        scene("siege_fall", eyes, -8, 42, null, far, "siege_order");
        scene("siege_hit", eyes, 0, 58, null, far, "siege_order");
        scene("giant", back, -10, 40, null, close, "giant_broth");
        scene("giant_eyes", eyes, 40, 30, null, close, "giant_broth");
        scene("mouse", back, -8, 40, null, new double[]{-1, 2, 1, 2, 0, 4}, "mouse_tonic");
        scene("hens", eyes, 0, 70, null, crowd, "hen_dream");
        scene("party", eyes, 1, 52, null, crowd, "confetti");
        scene("teacup", eyes, 2, 60, null, new double[]{-3, 9, 0, 10, 3, 9, -1, 12, 4, 12}, "teacup_hole", "storm_jar");
        scene("upside", eyes, -8, 46, null, crowd, "upside_bulb");
        scene("argument", eyes, 8, 56, null, crowd, "soap_bar", "bottled_argument");
        scene("camp", back, 14, 50, new float[]{-32, 16}, none, "camp_kettle");
        scene("banner", back, 4, 50, new float[]{-6, 0}, crowd, "rally_banner");
        scene("mill", eyes, 8, 50, null, crowd, "pepper_mill");
        scene("scarecrow", eyes, 4, 30, null, crowd, "scarecrow");
        scene("twin", front, 6, 40, new float[]{12, 6}, none, "twin_cordial");
        scene("shadow", back, 6, 22, null, crowd, "shadow_cordial");
        scene("merchant", eyes, 4, 70, null, none, "merchant_bell");
        scene("statue", front, 6, 40, null, new double[]{-2, -2, 0, -4, 2, -2}, "statue_syrup");
        scene("pond", eyes, 24, 40, null, none, "pond_bottle");
        scene("music", eyes, 4, 60, null, crowd, "music_box");
        scene("storm", eyes, 0, 50, null, crowd, "storm_jar");
        Scenes.add("pantry_house", mc -> {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            server(mc, p -> {
                stage(p, 0, 0);
                house(p);
                Sched.in(28, () -> p.teleportTo(p.serverLevel(), here.getX() + 6.5, 160, -4.5, 34, 0));
            });
        }, 54);
        Scenes.add("pantry_house_in", mc -> {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            server(mc, p -> {
                stage(p, 0, 0);
                house(p);
                Sched.in(40, () -> p.teleportTo(p.serverLevel(), here.getX() + .5, 161, 3.9, 0, 20));
            });
        }, 60);
        Scenes.add("pantry_rope", mc -> {
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            server(mc, p -> {
                BlockPos at = stage(p, 0, 0);
                for (int y = 0; y < 8; y++) p.serverLevel().setBlock(at.offset(0, y, 24), Blocks.STONE.defaultBlockState(), 2);
                for (int y = 0; y < 5; y++) p.serverLevel().setBlock(at.offset(0, y, 2), Blocks.STONE.defaultBlockState(), 2);
                Sched.in(10, () -> use(p, "zipline_kit", at.offset(0, 4, 2)));
                Sched.in(12, () -> use(p, "zipline_kit", at.offset(0, 7, 24)));
                Sched.in(34, () -> Hooks.USES.get("pantry:ride_rope").use(p, p.serverLevel(), at.offset(0, 5, 2), ItemStack.EMPTY));
                // From the side, or a rope is only a dot.
                Sched.in(40, () -> mc.execute(() -> mc.player.setYRot(62)));
            });
        }, 52);
        Scenes.add("pantry_curry", mc -> {
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            server(mc, p -> {
                stage(p, 0, 4, -1, 4, 1, 4, 0, 5);
                Sched.in(20, () -> Foods.dish(p, "volcano_curry", 200));
            });
        }, 58);
        Scenes.add("pantry_cake", mc -> {
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            server(mc, p -> {
                stage(p, 0, 10);
                Foods.dish(p, "breath_sponge", 400);
                Sched.in(12, () -> p.teleportTo(p.serverLevel(), here.getX() + .5, 186, .5, 0, 20));
            });
        }, 40);
        treasure("pantry_treasure", 60, false);
        treasure("pantry_treasure_dug", 96, true);
        Scenes.add("pantry_ore", mc -> server(first(mc), p -> {
            BlockPos at = stage(p, 0, 0);
            for (BlockPos b : BlockPos.betweenClosed(at.offset(-9, 0, 4), at.offset(9, 9, 12))) p.level().setBlock(b, (b.hashCode() % 23 == 0 && b.getZ() > 5 ? Blocks.IRON_ORE : b.hashCode() % 31 == 0 && b.getZ() > 5 ? Blocks.DIAMOND_ORE : Blocks.STONE).defaultBlockState(), 2);
            Sched.in(10, () -> use(p, "ore_whistle", null));
        }), 80);
        Scenes.add("pantry_photo", mc -> server(first(mc), p -> {
            stage(p, 0, 4, -2, 5, 0, 6, 2, 5);
            p.getInventory().setItem(9, new ItemStack(Items.PAPER, 9));
            Sched.in(20, () -> use(p, "confetti", null));
            Sched.in(60, () -> use(p, "camera", null));
            Sched.in(84, () -> {
                for (int i = 0; i < 36; i++) if (p.getInventory().items.get(i).is(Items.FILLED_MAP)) {
                    ItemStack map = p.getInventory().items.get(i);
                    p.level().setBlock(here.offset(0, 1, 3), Blocks.SPRUCE_PLANKS.defaultBlockState(), 2);
                    var frame = new net.minecraft.world.entity.decoration.ItemFrame(p.level(), here.offset(0, 1, 2), net.minecraft.core.Direction.NORTH);
                    frame.setItem(map, false);
                    p.level().addFreshEntity(frame);
                    break;
                }
                p.teleportTo(p.serverLevel(), here.getX() + .5, 160, .7, 0, 0);
            });
        }), 125);
        Scenes.add("pantry_wheel", mc -> {
            server(first(mc), p -> {
                stage(p, 0, 0);
                int i = 0;
                for (String s : new String[]{"bee_jar*5", "mouse_tonic*2", "hen_dream*3", "siege_order", "confetti*7"}) p.getInventory().setItem(i++, BlockSystem.stack("pantry:" + s));
                ListTag l = new ListTag();
                for (String s : new String[]{"bee_jar", "mouse_tonic", "hen_dream", "siege_order"}) l.add(StringTag.valueOf("pantry:" + s));
                Keeper.of(p).sub("pantry").put("belt", l);
                Keeper.of(p).sync();
            });
            PantryClient.wheelForPicture = true;
        }, 30);
    }

    /** A house of an earlier scene would be folded instead. */
    private static void house(ServerPlayer p) {
        if (dev.worldkeepers.pantry.PantrySystem.house(p).getBoolean("out")) use(p, "pocket_house", null);
        Sched.in(24, () -> use(p, "pocket_house", null));
    }

    private static Minecraft first(Minecraft mc) {
        mc.options.setCameraType(CameraType.FIRST_PERSON);
        return mc;
    }

    private static void treasure(String name, int ticks, boolean dig) {
        Scenes.add(name, mc -> server(first(mc), p -> {
            stage(p, 0, 16);
            use(p, "treasure_map", null);
            CompoundTag t = Keeper.of(p).sub("pantry").getCompound("treasure");
            t.putInt("x", here.getX());
            t.putInt("z", 7);
            t.remove("y");
            if (dig) Sched.in(70, () -> Hooks.USES.get("pantry:dig").use(p, p.serverLevel(), new BlockPos(t.getInt("x"), t.getInt("y"), t.getInt("z")), ItemStack.EMPTY));
        }), ticks);
    }
}
