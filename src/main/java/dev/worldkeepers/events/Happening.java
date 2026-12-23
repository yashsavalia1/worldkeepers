package dev.worldkeepers.events;

import com.google.gson.JsonObject;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** Something that comes along. The director in EventsSystem runs one at a time. What it needs after a restart lies in its tag, everything else is rebuilt from that. */
abstract class Happening {
    final String id;

    Happening(String id) {
        this.id = id;
    }

    /** Fills the empty tag and begins. False if this is no good moment, then the tag is thrown away. */
    abstract boolean start(MinecraftServer s, CompoundTag t);

    /** Every tick with somebody online, until it calls EventsSystem.done. */
    abstract void tick(MinecraftServer s, CompoundTag t);

    /** Takes everything out of the world again. Has to work from the tag alone. */
    abstract void clear(MinecraftServer s, CompoundTag t);

    /** The server stopped: lets go of what only lives in memory. */
    abstract void forget();

    /** What it is called in events:now. */
    String fact(CompoundTag t) {
        return id;
    }

    /** Ticks of play until it may come again, and until it comes for the first time. */
    abstract int pause();

    /** The page in the journal, or null. */
    abstract JsonObject page(ServerPlayer p, CompoundTag t);
}
