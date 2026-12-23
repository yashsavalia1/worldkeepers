package dev.worldkeepers.block;

import dev.worldkeepers.Worldkeepers;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Opens a sheet of paper with text on the client. */
public record Note(String title, String text) implements CustomPacketPayload {
    public static final Type<Note> TYPE = new Type<>(Worldkeepers.id("note"));
    public static final StreamCodec<RegistryFriendlyByteBuf, Note> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, Note::title, ByteBufCodecs.STRING_UTF8, Note::text, Note::new);

    @Override
    public Type<Note> type() {
        return TYPE;
    }
}
