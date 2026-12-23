package dev.worldkeepers.gear;

import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.*;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;

import java.util.*;

/** Pickaxes and other tools, artifacts and how they get better. */
public final class GearSystem {
    /** 0 is how it was made. What else it means depends on the tool. */
    public static final DataComponentType<Integer> MODE = component("tool_mode", Codec.INT, ByteBufCodecs.VAR_INT);
    /** Cells of a learned shape, four bits each for right, up and deep. */
    public static final DataComponentType<List<Integer>> PATTERN = component("tool_pattern", Codec.INT.listOf(), ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()));
    /** Blocks without weight: "x,y,z|state". */
    public static final DataComponentType<List<String>> CARGO = component("tool_cargo", Codec.STRING.listOf(), ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()));
    /** 0 to 5, for accessories. */
    public static final DataComponentType<Integer> LEVEL = component("artifact_level", Codec.INT, ByteBufCodecs.VAR_INT);

    public static final Bud BUD = Registry.register(BuiltInRegistries.BLOCK, id("marrow_bud"), new Bud(BlockBehaviour.Properties.of().strength(.4f).sound(SoundType.BONE_BLOCK).noOcclusion().noLootTable().pushReaction(PushReaction.DESTROY)
            .lightLevel(s -> s.getValue(Bud.AGE) * 3).isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false)));
    public static final BlockEntityType<Bud.Entry> BUD_ENTRY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id("marrow_bud"), BlockEntityType.Builder.of(Bud.Entry::new, BUD).build(null));

    /** On pictures and helpers that must not outlive the moment. */
    static final String PROP = "worldkeepers_gear";
    private static final Set<UUID> CAREFUL = new HashSet<>();
    private static final Map<String, Mechanic> MECHANICS = new HashMap<>();
    /** Set by the client from what the server says. */
    public static boolean carefulHere;

    private GearSystem() {}

    static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("toolbox", path);
    }

    private static <T> DataComponentType<T> component(String name, Codec<T> codec, StreamCodec<? super RegistryFriendlyByteBuf, T> stream) {
        return Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Worldkeepers.id(name), DataComponentType.<T>builder().persistent(codec).networkSynchronized(stream).build());
    }

    public static void init() {
        GearNet.init();
        Content.each("gear", (ns, g) -> {
            if (Content.str(g, "kind", "").equals("tools")) tools(g);
        });
        Artifacts.init();
        Odds.init();
        Dig.init();
        long[] start = {0};
        ServerTickEvents.START_SERVER_TICK.register(server -> start[0]++);
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (MECHANICS.get("clock") instanceof Mechanics.Clock c) c.write();
            Dig.tick(server);
            MECHANICS.values().forEach(m -> {
                if (m instanceof Mechanics.Moon moon) moon.sweep(server);
            });
            for (ServerPlayer p : server.getPlayerList().getPlayers()) if (p.tickCount % 10 == 0 && p.getMainHandItem().getItem() instanceof ToolItem) {
                boolean on = careful(p, p.blockPosition());
                if (on ? CAREFUL.add(p.getUUID()) : CAREFUL.remove(p.getUUID())) Fx.send(p, new GearNet.Careful(on));
            }
        });
        ServerTickEvents.END_WORLD_TICK.register(level -> Asleep.of(level).tick(level));
        // What a crash or a saved chunk left behind.
        ServerEntityEvents.ENTITY_LOAD.register((e, level) -> {
            if (e.getTags().contains(PROP) && e.tickCount == 0 && e.getTags().contains(PROP + "_old")) e.discard();
            else if (e.getTags().contains(PROP)) e.addTag(PROP + "_old");
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            CAREFUL.remove(handler.player.getUUID());
            Artifacts.leave(handler.player);
            Odds.leave(handler.player);
            MECHANICS.values().forEach(m -> {
                if (m instanceof Mechanics.State s) s.leave(handler.player);
            });
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            Dig.clear();
            CAREFUL.clear();
            MECHANICS.values().forEach(m -> {
                if (m instanceof Mechanics.State s) s.clear();
                if (m instanceof Mechanics.Moon moon) moon.clear();
            });
        });
    }

    static Mechanic mechanic(String id) {
        return MECHANICS.get(id);
    }

    private static void tools(JsonObject g) {
        List<String> colors = Content.strings(g, "colors");
        Mechanic m = MECHANICS.computeIfAbsent(Content.str(g, "effect", ""), k -> Mechanics.create(k, Content.color(Content.str(g, "glow", colors.getFirst()), 0xFFFFFF)));
        for (JsonObject t : Content.objects(g, "tools")) Registry.register(BuiltInRegistries.ITEM, ResourceLocation.parse(Content.str(t, "item", "")), new ToolItem(g, t, m));
    }

    /** Inside a place of the story tools take one block at a time, so that nobody tears down a wall by accident. Ore is ore everywhere. */
    static boolean careful(Player p, BlockPos pos) {
        if (Shape.ore(p.level().getBlockState(pos))) return false;
        return p.level() instanceof ServerLevel l ? WorldSystem.siteAt(l, pos, 1) != null : carefulHere;
    }

    /** What breaks with a block, for the outline. */
    public static List<BlockPos> preview(Player p, ItemStack s, BlockPos pos, net.minecraft.core.Direction face) {
        if (!(s.getItem() instanceof ToolItem t) || p.isShiftKeyDown() || ToolItem.blunt(s) || careful(p, pos)) return List.of();
        return t.mechanic.more(p, s, pos, face, Math.clamp(dev.worldkeepers.combat.CombatSystem.tier(s), 0, 6));
    }

    public static int color(ItemStack s) {
        return s.getItem() instanceof ToolItem t ? t.mechanic.color : 0xFFFFFF;
    }

    /** From the mixin on Block.getDrops. */
    public static List<ItemStack> drops(ServerPlayer p, ItemStack tool, BlockState state, BlockPos pos, List<ItemStack> drops) {
        return tool.getItem() instanceof ToolItem t && !drops.isEmpty() ? t.mechanic.drops(p, tool, state, pos, drops) : drops;
    }
}
