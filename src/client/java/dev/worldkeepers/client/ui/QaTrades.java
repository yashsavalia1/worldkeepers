package dev.worldkeepers.client.ui;

import dev.worldkeepers.client.Paper;
import dev.worldkeepers.client.Scenes;
import dev.worldkeepers.client.trades.TradesPage;
import dev.worldkeepers.combat.CombatSystem;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.core.Sched;
import dev.worldkeepers.story.StorySystem;
import dev.worldkeepers.trades.Finder;
import dev.worldkeepers.trades.Fishing;
import dev.worldkeepers.trades.TradesNet;
import dev.worldkeepers.trades.TradesSystem;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.function.Consumer;

/** Pictures of the trades and the fishing. */
public final class QaTrades {
    private static int spot;

    private QaTrades() {}

    private static void server(Minecraft mc, Consumer<ServerPlayer> run) {
        mc.getSingleplayerServer().execute(() -> run.accept(mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst()));
    }

    /** A meadow in the air with a pond ahead, for each picture a new one. */
    private static BlockPos stage(ServerPlayer p, float yaw, float pitch) {
        ServerLevel level = p.serverLevel();
        BlockPos at = new BlockPos(spot++ % 12 * 96, 190, 4000);
        p.stopRiding();
        for (Entity e : level.getAllEntities()) if (!(e instanceof Player)) Sched.in(1, e::discard);
        BlockState air = Blocks.AIR.defaultBlockState(), grass = Blocks.GRASS_BLOCK.defaultBlockState(), dirt = Blocks.DIRT.defaultBlockState();
        for (BlockPos b : BlockPos.betweenClosed(at.offset(-20, 0, -12), at.offset(20, 16, 34))) if (!level.getBlockState(b).isAir()) level.setBlock(b, air, 2);
        for (BlockPos b : BlockPos.betweenClosed(at.offset(-20, -4, -12), at.offset(20, -1, 34))) {
            int x = b.getX() - at.getX(), z = b.getZ() - at.getZ();
            boolean pond = Math.pow(x / 9.0, 2) + Math.pow((z - 14) / 9.0, 2) < 1;
            level.setBlock(b, b.getY() == at.getY() - 4 ? dirt : pond ? Blocks.WATER.defaultBlockState() : b.getY() == at.getY() - 1 ? grass : dirt, 2);
        }
        for (int i = 0; i < 9; i++) {
            BlockPos tree = at.offset(-17 + i * 4, 0, 30 + i % 3);
            for (BlockPos b : BlockPos.betweenClosed(tree.offset(-2, 3, -1), tree.offset(1, 6 + i % 2, 1))) level.setBlock(b, Blocks.OAK_LEAVES.defaultBlockState(), 2);
            for (int y = 0; y < 4; y++) level.setBlock(tree.above(y), Blocks.OAK_LOG.defaultBlockState(), 2);
        }
        level.setDayTime(6000);
        level.setWeatherParameters(6000, 0, false, false);
        p.removeAllEffects();
        p.getInventory().clearContent();
        p.teleportTo(level, at.getX() + .5, at.getY(), at.getZ() + .5, yaw, pitch);
        return at;
    }

    /** Throws and hooks this one. */
    private static Fishing.Cast hook(ServerPlayer p, BlockPos at, String ns, String fish) {
        p.setItemInHand(InteractionHand.MAIN_HAND, StorySystem.stack("minecraft:fishing_rod"));
        Fishing.Cast c = Fishing.start(p, Fishing.water(ns), Vec3.atLowerCornerOf(at).add(.5, -.1, 11), p.getMainHandItem());
        c.take(Fishing.fish().get(ns).stream().filter(f -> f.id().endsWith(fish)).findFirst().orElseThrow());
        c.hooked();
        return c;
    }

    private static void scene(String name, CameraType camera, float yaw, float pitch, int ticks, java.util.function.BiConsumer<ServerPlayer, BlockPos> run) {
        Scenes.add("trades_" + name, mc -> {
            mc.setScreen(null);
            mc.options.setCameraType(camera);
            server(mc, p -> {
                BlockPos at = stage(p, yaw, pitch);
                Sched.in(20, () -> run.accept(p, at));
            });
        }, ticks);
    }

    /** Somebody who has been at it for a while. */
    private static void practised(ServerPlayer p) {
        CompoundTag t = TradesSystem.mine(p), book = new CompoundTag();
        t.putInt("smith", 5);
        t.putInt("cook", 3);
        t.putInt("finder", 2);
        int i = 0;
        for (String ns : List.of("firstmark", "museum", "buried_sun", "bone_orchard")) {
            Keeper.of(p).sub("ui_worlds").putBoolean(ns, true);
            for (Fishing.Fish f : Fishing.fish().get(ns)) {
                if (i++ % 5 == 3) continue;
                CompoundTag line = new CompoundTag();
                line.putInt("n", 1 + i % 4);
                line.putDouble("best", Math.round((f.lo() + (f.hi() - f.lo()) * .6) * 10) / 10.0);
                book.put(f.id(), line);
            }
        }
        t.put("book", book);
        TradesSystem.flags(p);
    }

    public static void init() {
        CameraType eyes = CameraType.FIRST_PERSON, back = CameraType.THIRD_PERSON_BACK;
        scene("tug", eyes, 0, 14, 60, (p, at) -> hook(p, at, "firstmark", "moat_tench"));
        scene("red", eyes, 0, 14, 60, (p, at) -> {
            Fishing.Cast c = hook(p, at, "firstmark", "rope_eel");
            Sched.repeat(40, 1, i -> {
                c.run = 20;
                c.tension = .88;
            });
        });
        for (String[] f : new String[][]{{"firstmark", "landing_stage", "leap"}, {"bone_orchard", "plot_nine", "leap"}, {"last_migration", "fourteenth_wagon", "tow"}, {"buried_sun", "noon", "spit"}}) scene("big_" + f[1], back, 0, 4, 73, (p, at) -> {
            Fishing.Cast c = hook(p, at, f[0], f[1]);
            c.dist = 1;
        });
        scene("land", eyes, 0, 20, 62, (p, at) -> {
            Fishing.Cast c = hook(p, at, "false_heaven", "four_voices");
            c.moved = 9;
            c.dist = .01;
        });
        List<String> walls = Fishing.fish().values().stream().map(l -> l.getLast().id().replace("trades:", "trades:wall_")).toList();
        for (int half = 0; half < 2; half++) {
            int from = half * 6;
            scene("walls_" + (half + 1), eyes, 180, 0, 50, (p, at) -> {
                for (BlockPos b : BlockPos.betweenClosed(at.offset(-7, 0, -8), at.offset(7, 7, -8))) p.serverLevel().setBlock(b, Blocks.CALCITE.defaultBlockState(), 2);
                for (int i = 0; i < 6 && from + i < walls.size(); i++) p.serverLevel().setBlock(at.offset(4 - i % 3 * 4, i < 3 ? 4 : 1, -7), net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse(walls.get(from + i))).defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH), 2);
                p.teleportTo(p.serverLevel(), at.getX() + .5, at.getY() + 1.4, at.getZ() - .5, 180, 0);
                p.setNoGravity(true);
                Sched.in(25, () -> p.setNoGravity(false));
            });
        }
        scene("blocks", eyes, 0, 34, 60, (p, at) -> {
            ServerLevel level = p.serverLevel();
            for (String[] b : new String[][]{{"trades:folding_forge", "-1"}, {"trades:long_pot", "1"}}) level.setBlock(at.offset(Integer.parseInt(b[1]) * 1, 0, 2), net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse(b[0])).defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH), 2);
            for (String d : List.of("trades:penny_fry", "trades:carp_boil", "trades:trout_to_go")) {
                p.setItemInHand(InteractionHand.MAIN_HAND, StorySystem.stack(d));
                Hooks.USES.get("trades:long_pot").use(p, level, at.offset(1, 0, 2), p.getMainHandItem());
            }
        });
        scene("fed", eyes, 0, 6, 70, (p, at) -> {
            TradesSystem.mine(p).putInt("cook", 3);
            var z = EntityType.ZOMBIE.create(p.serverLevel());
            z.moveTo(at.getX() + .5, at.getY(), at.getZ() + 3.5, 180, 0);
            p.serverLevel().addFreshEntity(z);
            p.setItemInHand(InteractionHand.MAIN_HAND, StorySystem.stack("trades:halo_rolls*3"));
            dev.worldkeepers.trades.Cook.feed(p, z, p.getMainHandItem());
        });
        scene("knock", eyes, 0, 20, 34, (p, at) -> {
            TradesSystem.mine(p).putInt("finder", 5);
            Finder.put(p, new Finder.Knock(p.serverLevel(), at.offset(1, -1, 4), false));
        });
        scene("twig", eyes, 0, 4, 36, (p, at) -> {
            p.serverLevel().setBlock(at.offset(5, 2, 16), Blocks.GOLD_ORE.defaultBlockState(), 2);
            p.setItemInHand(InteractionHand.MAIN_HAND, StorySystem.stack("trades:twig"));
            p.setItemInHand(InteractionHand.OFF_HAND, StorySystem.stack("minecraft:raw_gold"));
            Hooks.USES.get("trades:twig").use(p, p.serverLevel(), null, p.getMainHandItem());
        });
        scene("trunk", eyes, 0, 4, 90, (p, at) -> {
            var m = dev.worldkeepers.mob.MobSystem.spawn(p.serverLevel(), "trades:lost_trunk", at.offset(0, 0, 4));
            m.guest = true;
            m.begin(p);
        });
        scene("smith", eyes, 0, 10, 60, (p, at) -> {
            practised(p);
            var all = CombatSystem.WEAPONS.keySet().stream().filter(k -> k.startsWith("buried_sun:")).toList();
            ItemStack one = StorySystem.stack(all.getFirst()), two = StorySystem.stack(all.get(1));
            one.set(CombatSystem.QUIRKS, List.of("burst"));
            two.set(CombatSystem.QUIRKS, List.of("ember", "echo"));
            p.setItemInHand(InteractionHand.MAIN_HAND, one);
            p.getInventory().add(two);
            p.getInventory().add(StorySystem.stack("buried_sun:embersteel*9"));
            Sched.in(10, () -> dev.worldkeepers.core.Fx.send(p, new TradesNet.Open()));
        });
        for (String page : List.of("trade:smith", "trade:finder", "rod", "water:bone_orchard")) Scenes.add("trades_page_" + page.replace(':', '_'), mc -> {
            mc.options.setCameraType(eyes);
            server(mc, p -> {
                stage(p, 0, 0);
                practised(p);
            });
            mc.setScreen(new Page(page));
        }, 40);
    }

    /** The page as the journal frames it. */
    private static final class Page extends Screen {
        private final String id;

        Page(String id) {
            super(Component.literal("Trades"));
            this.id = id;
        }

        @Override
        public void render(GuiGraphics g, int mx, int my, float partial) {
            int x = width / 2 - 200, y = 6;
            g.fill(0, 0, width, height, 0xA0101418);
            Paper.panel(g, x, y, 400, height - 12);
            int ty = y + 10;
            for (TradesPage.Line l : TradesPage.rows()) {
                if (l.head() != null) {
                    Paper.line(g, l.head(), x + 10, ty, 150, Paper.BLUE);
                    ty += 12;
                }
                Paper.line(g, l.label(), x + 18, ty, 110, l.faint() ? Paper.FAINT : Paper.INK);
                Paper.line(g, l.tail(), x + 130, ty, 30, Paper.FAINT);
                ty += 12;
            }
            TradesPage.draw(g, id, x + 172, y + 12, 216, mx, my);
        }

        @Override
        public boolean isPauseScreen() {
            return false;
        }
    }
}
