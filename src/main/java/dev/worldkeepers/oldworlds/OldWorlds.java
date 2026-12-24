package dev.worldkeepers.oldworlds;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.ui.UiSystem;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.FileUtil;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.LevelStorageSource;
import org.apache.commons.io.file.PathUtils;

import java.io.IOException;
import java.io.StringReader;
import java.nio.file.*;
import java.util.List;
import java.util.Properties;
import java.util.function.IntConsumer;

/** Knows from the files alone whether a world was made with a Worldkeepers whose worlds no longer fit. */
public final class OldWorlds implements ModInitializer {
    /** Raise it when worlds made before no longer fit. 0.3.1 and older wrote no number. */
    public static final int NUMBER = 4;
    public static final String STAMP = "worldkeepers-world.txt", CONFIG = "worldkeepers-server.properties", KEY = "open-older-worlds";

    @Override
    public void onInitialize() {
        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            Path world = server.getWorldPath(LevelResource.ROOT);
            if (old(world) || Files.exists(world.resolve(STAMP))) return;
            try {
                stamp(world);
            } catch (IOException e) {
                Worldkeepers.LOG.error("This world could not be marked as new. It will be taken for an old one later", e);
            }
        });
    }

    /** Every version since the first has written its summary with each save. A world without it is a new or foreign one. */
    public static boolean old(Path world) {
        return (Files.exists(world.resolve(UiSystem.SUMMARY)) || Files.exists(world.resolve(STAMP))) && number(world) < NUMBER;
    }

    private static int number(Path world) {
        try {
            return Integer.parseInt(Files.readString(world.resolve(STAMP)).strip());
        } catch (IOException | NumberFormatException e) {
            return 0;
        }
    }

    private static void stamp(Path world) throws IOException {
        Files.writeString(world.resolve(STAMP), NUMBER + "\n");
    }

    public static String name(Path world) {
        try {
            return NbtIo.readCompressed(world.resolve("level.dat"), NbtAccounter.unlimitedHeap()).getCompound("Data").getString("LevelName");
        } catch (IOException e) {
            return "";
        }
    }

    /** A full copy beside the world, ready to be opened. Only reads the world itself. Returns the folder of the copy. */
    public static String copy(LevelStorageSource source, String id, IntConsumer percent) throws IOException {
        Path from = source.getLevelPath(id).toRealPath();
        String now = FileUtil.findAvailableName(source.getBaseDir(), id + " copy", "");
        Path to = source.getLevelPath(now);
        List<Path> all;
        try (var walk = Files.walk(from, FileVisitOption.FOLLOW_LINKS)) {
            all = walk.toList();
        }
        long size = 0, done = 0;
        for (Path p : all) if (Files.isRegularFile(p)) size += Files.size(p);
        if (Files.getFileStore(source.getBaseDir()).getUsableSpace() < size + (1L << 30)) throw new IOException("There is not enough free space on the disk.");
        Files.createDirectory(to);
        try {
            for (Path p : all) {
                Path target = to.resolve(from.relativize(p).toString());
                if (Files.isDirectory(p)) Files.createDirectories(target);
                else if (!p.getFileName().toString().equals("session.lock")) {
                    Files.copy(p, target, StandardCopyOption.COPY_ATTRIBUTES);
                    percent.accept((int) ((done += Files.size(p)) * 100 / Math.max(1, size)));
                }
            }
            stamp(to);
            String name = name(from);
            try (var access = source.createAccess(now)) {
                access.renameLevel((name.isBlank() ? id : name) + now.substring(Math.min(id.length(), now.length())));
            }
        } catch (IOException | RuntimeException e) {
            PathUtils.deleteDirectory(to);
            throw e;
        }
        return now;
    }

    /** Before a dedicated server touches its world. */
    public static void guard(Path world) {
        Path config = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve(CONFIG);
        if (!old(world)) return;
        if (allowed(config)) {
            Worldkeepers.LOG.warn("The world \"{}\" is from an older Worldkeepers. It is opened because {} says so. Things that no longer exist go missing in it.", world.getFileName(), config);
            return;
        }
        Worldkeepers.LOG.error("The server does not start: the world \"{}\" is from an older Worldkeepers, and this version needs a new world. Nothing was changed or deleted.", world.getFileName());
        Worldkeepers.LOG.error("For a new world, write another level-name into server.properties. To open the old one anyway, make a copy of it first, then set {}=true in {}.", KEY, config);
        System.exit(1);
    }

    /** Writes the setting with its default when it is not there yet. */
    public static boolean allowed(Path config) {
        try {
            if (!Files.exists(config)) {
                Files.createDirectories(config.getParent());
                Files.writeString(config, "# true: the server also starts on a world from an older Worldkeepers. Things that no longer exist go missing in it.\n" + KEY + "=false\n");
            }
            Properties p = new Properties();
            p.load(new StringReader(Files.readString(config)));
            return Boolean.parseBoolean(p.getProperty(KEY, "false").strip());
        } catch (IOException | IllegalArgumentException e) {
            Worldkeepers.LOG.error("{} is unreadable: {}", config, e.toString());
            return false;
        }
    }
}
