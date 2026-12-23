package lab;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.flat.FlatLayerInfo;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;

/** Loads a voxel file into a flat world, photographs it, then waits for the file to change. */
public final class Lab implements ClientModInitializer {
    private static final Path DIR = Path.of(System.getProperty("lab.dir"));
    private int state;
    private int wait;
    private int shot;
    private int patience;
    private long stamp;
    private char[] before;
    private volatile boolean busy;
    private JsonObject head;

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            try {
                step(mc);
            } catch (Throwable t) {
                t.printStackTrace();
                System.out.println("LAB ERROR " + t);
                mc.stop();
            }
        });
    }

    private void step(Minecraft mc) throws Exception {
        if (busy || wait-- > 0) return;
        if (Files.exists(DIR.resolve("quit"))) {
            mc.stop();
            return;
        }
        switch (state) {
            case 0 -> {
                mc.options.getSoundSourceOptionInstance(SoundSource.MASTER).set(0.0);
                if (mc.getOverlay() != null) return;
                if (!(mc.screen instanceof TitleScreen)) mc.setScreen(new TitleScreen());
                GameRules rules = new GameRules();
                rules.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
                rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, null);
                rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
                rules.getRule(GameRules.RULE_RANDOMTICKING).set(0, null);
                state = 1;
                String world = System.getProperty("lab.world");
                mc.createWorldOpenFlows().createFreshLevel(world, new LevelSettings(world, GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT),
                        new WorldOptions(1, false, false), ra -> {
                            var flat = FlatLevelGeneratorSettings.getDefault(ra.lookupOrThrow(Registries.BIOME), ra.lookupOrThrow(Registries.STRUCTURE_SET), ra.lookupOrThrow(Registries.PLACED_FEATURE));
                            flat.getLayersInfo().clear();
                            flat.getLayersInfo().add(new FlatLayerInfo(61, Blocks.STONE));
                            flat.getLayersInfo().add(new FlatLayerInfo(3, Blocks.DIRT));
                            flat.getLayersInfo().add(new FlatLayerInfo(1, Blocks.GRASS_BLOCK));
                            flat.updateLayers();
                            return ra.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions()
                                    .replaceOverworldGenerator(ra, new FlatLevelSource(flat));
                        }, mc.screen);
            }
            case 1 -> {
                if (mc.player == null || mc.level == null || mc.screen != null) return;
                mc.options.hideGui = true;
                onServer(mc, p -> {
                    p.setGameMode(GameType.SPECTATOR);
                    run(p, "tick freeze");
                });
                state = 2;
                wait = 20;
            }
            case 2 -> {
                long now = Files.getLastModifiedTime(DIR.resolve("build.json")).toMillis();
                if (now == stamp) {
                    wait = 5;
                    return;
                }
                stamp = now;
                head = new Gson().fromJson(Files.readString(DIR.resolve("build.json")), JsonObject.class);
                shot = 0;
                state = 3;
                wait = 40;
                onServer(mc, this::place);
            }
            case 3 -> {
                var shots = head.getAsJsonArray("shots");
                if (shot >= shots.size()) {
                    System.out.println("LAB DONE " + stamp);
                    Files.writeString(DIR.resolve("done"), "" + stamp);
                    state = 2;
                    return;
                }
                var s = shots.get(shot).getAsJsonObject();
                double[] a = new Gson().fromJson(s.get("at"), double[].class);
                double[] b = new Gson().fromJson(s.get("to"), double[].class);
                double dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2];
                float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
                float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)));
                mc.options.fov().set(s.has("fov") ? s.get("fov").getAsInt() : 70);
                onServer(mc, p -> {
                    p.serverLevel().setDayTime(s.has("time") ? s.get("time").getAsLong() : 8000);
                    p.teleportTo(p.serverLevel(), a[0], a[1] - 1.62, a[2], yaw, pitch);
                });
                state = 4;
                wait = 12;
                patience = 0;
            }
            case 4 -> {
                if (!mc.levelRenderer.hasRenderedAllSections() && patience++ < 300) return;
                state = 5;
                wait = 6;
            }
            case 5 -> {
                Screenshot.grab(DIR.toFile(), head.getAsJsonArray("shots").get(shot).getAsJsonObject().get("name").getAsString() + ".png", mc.getMainRenderTarget(), c -> {});
                shot++;
                state = 3;
            }
            default -> {}
        }
    }

    private void place(ServerPlayer p) throws Exception {
        long t = System.nanoTime();
        ServerLevel level = p.serverLevel();
        int[] o = new Gson().fromJson(head.get("origin"), int[].class);
        int[] n = new Gson().fromJson(head.get("size"), int[].class);
        var names = head.getAsJsonArray("palette");
        BlockState[] pal = new BlockState[names.size()];
        for (int i = 0; i < pal.length; i++) pal[i] = BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), names.get(i).getAsString(), false).blockState();
        char[] now = new char[n[0] * n[1] * n[2]];
        ByteBuffer.wrap(Files.readAllBytes(DIR.resolve("build.bin"))).order(ByteOrder.LITTLE_ENDIAN).asCharBuffer().get(now);
        run(p, "kill @e[type=!player]");
        var pos = new BlockPos.MutableBlockPos();
        boolean fresh = before == null || before.length != now.length;
        BlockState[] old = this.pal;
        int set = 0;
        for (int pass = 0; pass < 2; pass++) {
            int i = 0;
            for (int y = 0; y < n[1]; y++) for (int z = 0; z < n[2]; z++) for (int x = 0; x < n[0]; x++, i++) {
                BlockState s = pal[now[i]];
                pos.set(o[0] + x, o[1] + y, o[2] + z);
                if (pass == 0) {
                    if (fresh ? level.getBlockState(pos) != s : old[before[i]] != s) {
                        level.setBlock(pos, s, 2 | 16 | 32);
                        set++;
                    }
                } else if (s.getBlock() instanceof StairBlock || s.getBlock() instanceof CrossCollisionBlock || s.getBlock() instanceof WallBlock) {
                    BlockState u = Block.updateFromNeighbourShapes(s, level, pos);
                    if (u != level.getBlockState(pos)) level.setBlock(pos, u, 2 | 16 | 32);
                }
            }
        }
        before = now;
        this.pal = pal;
        if (head.has("commands")) for (var c : head.getAsJsonArray("commands")) run(p, c.getAsString());
        System.out.println("LAB PLACED " + set + " in " + (System.nanoTime() - t) / 1_000_000 + " ms");
    }

    private BlockState[] pal;

    private static void run(ServerPlayer p, String c) {
        p.server.getCommands().performPrefixedCommand(p.server.createCommandSourceStack().withSuppressedOutput().withLevel(p.serverLevel()), c);
    }

    private interface Job {
        void run(ServerPlayer p) throws Exception;
    }

    private void onServer(Minecraft mc, Job job) {
        var server = mc.getSingleplayerServer();
        busy = true;
        server.execute(() -> {
            try {
                job.run(server.getPlayerList().getPlayers().getFirst());
            } catch (Throwable t) {
                t.printStackTrace();
                System.out.println("LAB ERROR " + t);
            } finally {
                busy = false;
            }
        });
    }
}
