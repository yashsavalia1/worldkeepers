package dev.worldkeepers.client.world;

import dev.worldkeepers.client.ui.UiClient;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.worlds.Firstmark;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Words over the six targets in Marta's yard: which weapon it is, and that it is a present. */
public final class Targets {
    private static final Map<BlockPos, String> AT = new HashMap<>();
    private static List<UiClient.Note> notes = List.of();

    private Targets() {}

    public static void init() {
        UiClient.NOTES.add(() -> notes);
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.level != null && mc.player != null && mc.level.getGameTime() % 10 == 0) look(mc);
        });
    }

    private static void look(Minecraft mc) {
        AT.clear();
        if (mc.level.dimension() == Level.OVERWORLD) for (BlockPos b : BlockPos.betweenClosed(mc.player.blockPosition().offset(-10, -3, -10), mc.player.blockPosition().offset(10, 3, 10))) {
            var id = BuiltInRegistries.BLOCK.getKey(mc.level.getBlockState(b).getBlock());
            if (id.getNamespace().equals("firstmark") && id.getPath().startsWith("target_")) AT.put(b.immutable(), id.getPath().substring(7));
        }
        CompoundTag flags = Keeper.local.getCompound("flags");
        notes = AT.entrySet().stream().map(e -> new UiClient.Note(Vec3.atBottomCenterOf(e.getKey()).add(0, 1.5, 0), words(e.getValue(), flags))).toList();
    }

    static List<String> words(String type, CompoundTag flags) {
        boolean mine = flags.getBoolean("firstmark:target_" + type) || Firstmark.TRADE.entrySet().stream().anyMatch(e -> e.getValue().equals(type) && flags.getBoolean("firstmark:class_" + e.getKey()));
        return List.of(Character.toUpperCase(type.charAt(0)) + type.substring(1), mine ? "Yours already" : "Hit it, keep it");
    }
}
