package dev.worldkeepers.story;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Fx;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** One message each way: a kind and a small JSON object. */
public final class StoryNet {
    private StoryNet() {}

    /** talk, talkend, shop, vote, voted, toast, say, journal, marks, spots. */
    public record Out(String kind, String json) implements CustomPacketPayload {
        public static final Type<Out> TYPE = new Type<>(Worldkeepers.id("story"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Out> CODEC = StreamCodec.of((buf, p) -> {
            buf.writeUtf(p.kind);
            buf.writeUtf(p.json, 1 << 18);
        }, buf -> new Out(buf.readUtf(), buf.readUtf(1 << 18)));

        @Override
        public Type<Out> type() {
            return TYPE;
        }
    }

    /** answer {i}, close, buy {i,n}, pick {key}, track {id}, stuck. */
    public record In(String kind, String json) implements CustomPacketPayload {
        public static final Type<In> TYPE = new Type<>(Worldkeepers.id("story_in"));
        public static final StreamCodec<RegistryFriendlyByteBuf, In> CODEC = StreamCodec.of((buf, p) -> {
            buf.writeUtf(p.kind, 16);
            buf.writeUtf(p.json, 512);
        }, buf -> new In(buf.readUtf(16), buf.readUtf(512)));

        @Override
        public Type<In> type() {
            return TYPE;
        }
    }

    static void init() {
        PayloadTypeRegistry.playS2C().register(Out.TYPE, Out.CODEC);
        PayloadTypeRegistry.playC2S().register(In.TYPE, In.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(In.TYPE, (msg, ctx) -> {
            JsonObject o;
            try {
                o = JsonParser.parseString(msg.json).getAsJsonObject();
                receive(ctx.player(), msg.kind, Content.integer(o, "i", -1), Content.integer(o, "n", 1), Content.str(o, "id", ""));
            } catch (RuntimeException e) {
                Worldkeepers.LOG.warn("Bad story message {} from {}", msg, ctx.player().getScoreboardName(), e);
            }
        });
    }

    private static void receive(ServerPlayer p, String kind, int i, int n, String id) {
        switch (kind) {
            case "answer" -> Talks.answer(p, i);
            case "close" -> Talks.close(p);
            case "buy" -> Talks.buy(p, i, n);
            case "pick" -> Votes.pick(p, id);
            case "track" -> Quests.track(p, id);
            case "stuck" -> Rescue.stuck(p);
            default -> {}
        }
    }

    static void send(ServerPlayer p, String kind, Object json) {
        Fx.send(p, new Out(kind, json.toString()));
    }
}
