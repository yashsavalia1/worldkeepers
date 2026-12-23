package dev.worldkeepers.core;

import dev.worldkeepers.Worldkeepers;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

/** What belongs to one character. Saved with the player, kept on death. Call {@link #sync()} after changes the client shows. */
public final class Keeper {
    private static final AttachmentType<CompoundTag> TAG = AttachmentRegistry.<CompoundTag>builder().persistent(CompoundTag.CODEC).copyOnDeath().initializer(CompoundTag::new).buildAndRegister(Worldkeepers.id("keeper"));
    /** The client's own character. */
    public static CompoundTag local = new CompoundTag();

    private final ServerPlayer player;

    private Keeper(ServerPlayer player) {
        this.player = player;
    }

    public static void init() {
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> of(handler.player).sync());
        ServerPlayerEvents.AFTER_RESPAWN.register((old, now, alive) -> of(now).sync());
    }

    public static Keeper of(ServerPlayer player) {
        return new Keeper(player);
    }

    /** Live and mutable. Codecs may hand out a shared tag, so it is copied once per load. */
    public CompoundTag tag() {
        CompoundTag t = player.getAttachedOrCreate(TAG);
        if (!t.getBoolean("own")) {
            t = t.copy();
            t.putBoolean("own", true);
            player.setAttached(TAG, t);
        }
        return t;
    }

    public CompoundTag sub(String key) {
        CompoundTag t = tag();
        if (!t.contains(key, 10)) t.put(key, new CompoundTag());
        return t.getCompound(key);
    }

    public int level() {
        return Math.max(1, tag().getInt("level"));
    }

    public boolean flag(String name) {
        return sub("flags").getBoolean(name);
    }

    public void flag(String name, boolean on) {
        if (on) sub("flags").putBoolean(name, true);
        else sub("flags").remove(name);
    }

    public void sync() {
        Fx.send(player, new Net.KeeperSync(tag().copy()));
    }
}
