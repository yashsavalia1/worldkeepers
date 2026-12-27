package dev.worldkeepers.test;

import com.google.gson.JsonParser;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.core.Fx;
import dev.worldkeepers.core.Net;
import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

import java.lang.reflect.Array;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public final class CoreTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE)
    public void facts(GameTestHelper t) {
        var server = t.getLevel().getServer();
        var when = JsonParser.parseString("{'test:x':['keep','free'],'test:y':'unknown'}").getAsJsonObject();
        Facts.set(server, "test:x", null);
        t.assertFalse(Facts.test(when, server), "missing fact");
        Facts.set(server, "test:x", "free");
        t.assertTrue(Facts.test(when, server), "list match and unknown");
        Facts.set(server, "test:x", null);
        t.succeed();
    }

    /** Most tests walk through these lists. Through an empty one they would walk in a second, and be green. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void thereIsSomethingToLookAt(GameTestHelper t) {
        t.assertTrue(Content.namespaces().size() >= 19, Content.namespaces().size() + " worlds");
        Map.of("items", 740, "blocks", 590, "builds", 880, "mobs", 225, "npcs", 90, "quests", 182, "families", 90, "sites", 50, "spread", 37, "dungeons", 31)
                .forEach((list, least) -> t.assertTrue(Content.all(list).size() >= least, "only " + Content.all(list).size() + " " + list));
        t.succeed();
    }

    /** A server tells a game its numbers by name. Two things with one name leave a number the game does not know, and it loses the connection at the first packet with it. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void oneNameEach(GameTestHelper t) {
        List<String> bad = new ArrayList<>();
        BuiltInRegistries.REGISTRY.forEach(r -> doubles(r, bad));
        t.assertTrue(bad.isEmpty(), "registered twice: " + bad);
        t.succeed();
    }

    /** What has no name shows its key to the player, in the hand, over a frame and in a death line. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void everythingHasAName(GameTestHelper t) {
        var ours = Set.copyOf(Content.namespaces());
        var text = Language.getInstance();
        List<String> bad = new ArrayList<>();
        // A person carries the name of whom it plays.
        BuiltInRegistries.BLOCK.forEach(b -> { if (ours.contains(BuiltInRegistries.BLOCK.getKey(b).getNamespace()) && !text.has(b.getDescriptionId())) bad.add(b.getDescriptionId()); });
        BuiltInRegistries.ITEM.forEach(i -> { if (ours.contains(BuiltInRegistries.ITEM.getKey(i).getNamespace()) && !text.has(i.getDescriptionId())) bad.add(i.getDescriptionId()); });
        BuiltInRegistries.ENTITY_TYPE.forEach(e -> { if (ours.contains(BuiltInRegistries.ENTITY_TYPE.getKey(e).getNamespace()) && !e.getDescriptionId().equals("entity.worldkeepers.npc") && !text.has(e.getDescriptionId())) bad.add(e.getDescriptionId()); });
        BuiltInRegistries.MOB_EFFECT.forEach(e -> { if (ours.contains(BuiltInRegistries.MOB_EFFECT.getKey(e).getNamespace()) && !text.has(e.getDescriptionId())) bad.add(e.getDescriptionId()); });
        t.assertTrue(bad.isEmpty(), "no name: " + bad);
        t.succeed();
    }

    /** A block a building names in a way the game does not know stays away, and nobody sees that it is missing. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void everyBlockOfEveryBuildingIsKnown(GameTestHelper t) throws Exception {
        Set<String> bad = new TreeSet<>();
        int seen = 0;
        for (String id : Content.all("builds").keySet()) try (var in = CoreTests.class.getResourceAsStream("/wk/builds/" + id.replace(':', '/') + ".wkb")) {
            byte[] raw = new java.util.zip.GZIPInputStream(Objects.requireNonNull(in, id)).readAllBytes();
            var palette = JsonParser.parseString(new String(raw, 4, java.nio.ByteBuffer.wrap(raw).getInt(), java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonArray("palette");
            for (var b : palette) try {
                seen++;
                net.minecraft.commands.arguments.blocks.BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), b.getAsString(), false);
            } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
                bad.add(id + " " + b.getAsString());
            }
        }
        t.assertTrue(seen > 10000 && bad.isEmpty(), seen + " looked at, unknown: " + bad);
        t.succeed();
    }

    private static <T> void doubles(Registry<T> all, List<String> bad) {
        int number = 0;
        for (T one : all) {
            var name = all.getKey(one);
            if (all.get(name) != one || all.getId(one) != number) bad.add(all.key().location() + " " + number + " " + name);
            number++;
        }
    }

    /** Every packet of the mod with nothing in it goes out and comes back whole. One that cannot be written stays here. */
    @GameTest(template = EMPTY_STRUCTURE)
    @SuppressWarnings("unchecked")
    public void emptyPackets(GameTestHelper t) throws Exception {
        int seen = 0;
        for (Class<?> c : packets()) {
            Object[] least = Arrays.stream(c.getRecordComponents()).map(r -> least(r.getType())).toArray();
            var codec = (StreamCodec<RegistryFriendlyByteBuf, CustomPacketPayload>) c.getField("CODEC").get(null);
            var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), t.getLevel().registryAccess());
            codec.encode(buf, (CustomPacketPayload) c.getDeclaredConstructors()[0].newInstance(least));
            CustomPacketPayload back = codec.decode(buf);
            t.assertTrue(back.getClass() == c && buf.readableBytes() == 0, c + " came back as " + back + " with " + buf.readableBytes() + " bytes left");
            seen++;
        }
        t.assertTrue(seen > 25, "only " + seen + " packets found");
        t.assertTrue(Fx.fits(t.getLevel().registryAccess(), new Net.Gauge(0, "")), "an empty gauge fits");
        t.assertFalse(Fx.fits(t.getLevel().registryAccess(), new Net.Gauge(0, null)), "a null fits");
        t.succeed();
    }

    private static Object least(Class<?> type) {
        if (type.isRecord()) try {
            return type.getDeclaredConstructors()[0].newInstance(Arrays.stream(type.getRecordComponents()).map(r -> least(r.getType())).toArray());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        return type == net.minecraft.core.BlockPos.class ? net.minecraft.core.BlockPos.ZERO : type == String.class ? "" : type == Vec3.class ? Vec3.ZERO : type == List.class ? List.of() : type == Map.class ? Map.of() : type == CompoundTag.class ? new CompoundTag()
                : type.isArray() ? Array.newInstance(type.getComponentType(), 0) : Array.get(Array.newInstance(type, 1), 0);
    }

    private static List<Class<?>> packets() throws Exception {
        List<Class<?>> out = new ArrayList<>();
        for (Path root : FabricLoader.getInstance().getModContainer("worldkeepers").orElseThrow().getRootPaths()) {
            Path base = root.resolve("dev/worldkeepers");
            if (!Files.isDirectory(base)) continue;
            try (var files = Files.walk(base)) {
                for (Path f : files.toList()) {
                    String name = root.relativize(f).toString().replace('/', '.').replace('\\', '.');
                    if (!name.endsWith(".class") || name.contains(".mixin.") || name.contains(".client.") || name.contains(".test.")) continue;
                    Class<?> c = Class.forName(name.substring(0, name.length() - 6), false, CoreTests.class.getClassLoader());
                    if (c.isRecord() && CustomPacketPayload.class.isAssignableFrom(c)) out.add(c);
                }
            }
        }
        return out;
    }
}
