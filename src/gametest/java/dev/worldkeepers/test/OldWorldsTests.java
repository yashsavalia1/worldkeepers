package dev.worldkeepers.test;

import dev.worldkeepers.oldworlds.OldWorlds;
import dev.worldkeepers.ui.UiSystem;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.LevelStorageSource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;

public final class OldWorldsTests implements FabricGameTest {
    private static Map<String, String> files(Path folder) throws Exception {
        Map<String, String> all = new TreeMap<>();
        try (var walk = Files.walk(folder)) {
            for (Path p : walk.filter(Files::isRegularFile).toList()) all.put(folder.relativize(p).toString(), Files.getLastModifiedTime(p) + " " + java.util.Arrays.hashCode(Files.readAllBytes(p)));
        }
        return all;
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void oldWorld(GameTestHelper t) throws Exception {
        Path running = t.getLevel().getServer().getWorldPath(LevelResource.ROOT);
        t.assertTrue(Files.exists(running.resolve(OldWorlds.STAMP)) && !OldWorlds.old(running), "a world made now carries the number");

        Path saves = Files.createTempDirectory("oldworlds"), world = Files.createDirectories(saves.resolve("a"));
        CompoundTag data = new CompoundTag(), level = new CompoundTag();
        data.putString("LevelName", "My world");
        level.put("Data", data);
        NbtIo.writeCompressed(level, world.resolve("level.dat"));
        Files.writeString(world.resolve("session.lock"), "x");
        Files.writeString(Files.createDirectories(world.resolve("region")).resolve("r.0.0.mca"), "land");
        t.assertFalse(OldWorlds.old(world), "a foreign world opens as always");
        Files.writeString(world.resolve(UiSystem.SUMMARY), "{\"act\":0}");
        t.assertTrue(OldWorlds.old(world), "a world of 0.3.1 is old");

        var before = files(world);
        var source = LevelStorageSource.createDefault(saves);
        String one = OldWorlds.copy(source, "a", p -> {}), two = OldWorlds.copy(source, "a", p -> {});
        t.assertValueEqual(files(world), before, "the old world after two copies");
        t.assertFalse(one.equals(two), "every copy has a folder of its own");
        t.assertValueEqual(OldWorlds.name(saves.resolve(one)), "My world copy", "name of the copy");
        t.assertValueEqual(Files.readString(saves.resolve(one).resolve("region/r.0.0.mca")), "land", "land of the copy");
        t.assertFalse(OldWorlds.old(saves.resolve(one)), "the copy opens without asking again");

        Path config = saves.resolve("config/" + OldWorlds.CONFIG);
        t.assertFalse(OldWorlds.allowed(config), "a server does not start on an old world by itself");
        Files.writeString(config, Files.readString(config).replace("=false", "=true"));
        t.assertTrue(OldWorlds.allowed(config), "it does when the setting says so");
        t.assertTrue(dev.worldkeepers.story.StorySystem.stack("firstmark:lost_things:0").isEmpty(), "text from an old save that is no id does not crash");
        t.succeed();
    }
}
