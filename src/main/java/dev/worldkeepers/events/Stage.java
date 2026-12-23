package dev.worldkeepers.events;

import dev.worldkeepers.Worldkeepers;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.*;
import java.util.function.Consumer;

/** Everything an event puts into the world that is not a block. Whatever is not known here any more vanishes as soon as it loads. */
final class Stage {
    private static final String TAG = "wk_event";
    private static final Set<UUID> LIVE = new HashSet<>();
    private static final Map<UUID, Consumer<ServerPlayer>> CLICK = new HashMap<>();

    private Stage() {}

    static void init() {
        ServerEntityEvents.ENTITY_LOAD.register((e, level) -> {
            if (e.getTags().contains(TAG) && !LIVE.contains(e.getUUID())) level.getServer().execute(() -> {
                if (!LIVE.contains(e.getUUID())) e.discard();
            });
        });
        // Saved with its chunk, it comes back as another object that no event holds on to.
        ServerEntityEvents.ENTITY_UNLOAD.register((e, level) -> {
            if (e.getTags().contains(TAG)) LIVE.remove(e.getUUID());
        });
        UseEntityCallback.EVENT.register((p, level, hand, e, hit) -> touch(p, level, hand, e));
        AttackEntityCallback.EVENT.register((p, level, hand, e, hit) -> touch(p, level, hand, e));
    }

    private static InteractionResult touch(Player p, Level level, InteractionHand hand, Entity e) {
        Consumer<ServerPlayer> run = level.isClientSide || !(p instanceof ServerPlayer) || hand != InteractionHand.MAIN_HAND || p.isSpectator() ? null : CLICK.get(e.getUUID());
        if (run == null) return InteractionResult.PASS;
        run.accept((ServerPlayer) p);
        return InteractionResult.SUCCESS;
    }

    static void press(Entity e, ServerPlayer p) {
        Consumer<ServerPlayer> run = CLICK.get(e.getUUID());
        if (run != null) run.accept(p);
    }

    static void forget() {
        LIVE.clear();
        CLICK.clear();
    }

    static boolean ours(Entity e) {
        return LIVE.contains(e.getUUID());
    }

    /** Before it enters the world. */
    static <E extends Entity> E keep(E e) {
        e.addTag(TAG);
        LIVE.add(e.getUUID());
        return e;
    }

    static void drop(Entity e) {
        if (e == null) return;
        LIVE.remove(e.getUUID());
        CLICK.remove(e.getUUID());
        e.stopRiding();
        e.discard();
    }

    static void drop(Collection<? extends Entity> all) {
        List.copyOf(all).forEach(Stage::drop);
        all.clear();
    }

    static BlockState state(String id) {
        ResourceLocation key = ResourceLocation.parse(id.contains(":") ? id : "events:" + id);
        if (!BuiltInRegistries.BLOCK.containsKey(key)) Worldkeepers.LOG.error("Events: there is no block {}", key);
        return BuiltInRegistries.BLOCK.get(key).defaultBlockState();
    }

    static ItemStack item(String id) {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id.contains(":") ? id : "events:" + id)));
    }

    // ------------------------------------------------------------ things that are only looked at

    /** at: middle of its foot. */
    static Entity block(ServerLevel level, Vec3 at, BlockState state, float scale, float yaw) {
        CompoundTag t = display("block_display", new float[]{-scale / 2, 0, -scale / 2}, scale);
        t.put("block_state", NbtUtils.writeBlockState(state));
        return add(level, at, yaw, t);
    }

    static Entity item(ServerLevel level, Vec3 at, ItemStack stack, float scale, boolean faces) {
        CompoundTag t = display("item_display", new float[]{0, 0, 0}, scale);
        t.put("item", stack.save(level.registryAccess()));
        if (faces) t.putString("billboard", "vertical");
        return add(level, at, 0, t);
    }

    static Entity text(ServerLevel level, Vec3 at, String text, int rgb, float scale) {
        CompoundTag t = display("text_display", new float[]{0, 0, 0}, scale);
        t.putString("text", Component.Serializer.toJson(Component.literal(text).withColor(rgb), level.registryAccess()));
        t.putString("billboard", "center");
        t.putString("alignment", "center");
        t.putInt("background", 0x60201812);
        return add(level, at, 0, t);
    }

    /** As if a lamp stood beside it. */
    static void shine(Entity e, int lamp) {
        if (e == null) return;
        CompoundTag t = e.saveWithoutId(new CompoundTag()), b = new CompoundTag();
        b.putInt("sky", 15);
        b.putInt("block", lamp);
        t.put("brightness", b);
        e.load(t);
    }

    /** An invisible thing to click, one use for left and right. */
    static Entity click(ServerLevel level, Vec3 at, float width, float height, Consumer<ServerPlayer> run) {
        CompoundTag t = new CompoundTag();
        t.putString("id", "minecraft:interaction");
        t.putFloat("width", width);
        t.putFloat("height", height);
        t.putBoolean("response", true);
        Entity e = add(level, at, 0, t);
        if (e != null) CLICK.put(e.getUUID(), run);
        return e;
    }

    private static CompoundTag display(String kind, float[] move, float scale) {
        CompoundTag t = new CompoundTag(), m = new CompoundTag();
        t.putString("id", "minecraft:" + kind);
        m.put("translation", floats(move));
        m.put("scale", floats(scale, scale, scale));
        m.put("left_rotation", floats(0, 0, 0, 1));
        m.put("right_rotation", floats(0, 0, 0, 1));
        t.put("transformation", m);
        t.putInt("teleport_duration", 3);
        return t;
    }

    private static Entity add(ServerLevel level, Vec3 at, float yaw, CompoundTag t) {
        Entity e = EntityType.loadEntityRecursive(t, level, x -> {
            x.moveTo(at.x, at.y, at.z, yaw, 0);
            return keep(x);
        });
        if (e != null) level.addFreshEntity(e);
        return e;
    }

    private static ListTag floats(float... values) {
        ListTag l = new ListTag();
        for (float v : values) l.add(FloatTag.valueOf(v));
        return l;
    }

    static void move(Entity e, Vec3 to) {
        if (e != null) e.teleportTo(to.x, to.y, to.z);
    }
}
