package dev.worldkeepers.economy.gacha;

import dev.worldkeepers.Worldkeepers;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public final class GachaNet {
    private GachaNet() {}

    /** One of the big prizes. An empty name means that of the first item. rarity: the row of its banner. */
    public record Big(String key, String name, int rarity, List<ItemStack> items) {
        static final StreamCodec<RegistryFriendlyByteBuf, Big> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Big::key, ByteBufCodecs.STRING_UTF8, Big::name, ByteBufCodecs.VAR_INT, Big::rarity, ItemStack.OPTIONAL_LIST_STREAM_CODEC, Big::items, Big::new);
    }

    /** left: in how many pulls at the latest something of this rarity comes, 0 for never sure. sure: the next one as rare as the picked one is the picked one. big: what can still come. */
    public record Banner(List<Integer> left, boolean sure, String pick, List<Big> big) {
        static final StreamCodec<RegistryFriendlyByteBuf, Banner> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), Banner::left, ByteBufCodecs.BOOL, Banner::sure, ByteBufCodecs.STRING_UTF8, Banner::pick,
                Big.CODEC.apply(ByteBufCodecs.list()), Banner::big, Banner::new);
    }

    /** rarity: the row of its banner. light: 0 white to 4 gold, see {@link Reveal}. */
    public record Capsule(int rarity, int light, String name, List<ItemStack> items) {
        static final StreamCodec<RegistryFriendlyByteBuf, Capsule> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Capsule::rarity, ByteBufCodecs.VAR_INT, Capsule::light, ByteBufCodecs.STRING_UTF8, Capsule::name, ItemStack.OPTIONAL_LIST_STREAM_CODEC, Capsule::items, Capsule::new);
    }

    /** at: where the machine or its owner was clicked. free: pulls on the Weapon Banner that cost nothing. */
    public record Head(String ns, BlockPos at, long marks, int free) {
        static final StreamCodec<RegistryFriendlyByteBuf, Head> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Head::ns, BlockPos.STREAM_CODEC, Head::at, ByteBufCodecs.VAR_LONG, Head::marks, ByteBufCodecs.VAR_INT, Head::free, Head::new);
    }

    /** The machine of a world as it stands for this player, and what has just come out of it. */
    public record Show(Head head, List<Banner> banners, List<Capsule> capsules) implements CustomPacketPayload {
        public static final Type<Show> TYPE = new Type<>(Worldkeepers.id("gacha"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Show> CODEC = StreamCodec.composite(Head.CODEC, Show::head, Banner.CODEC.apply(ByteBufCodecs.list()), Show::banners,
                Capsule.CODEC.apply(ByteBufCodecs.list()), Show::capsules, Show::new);

        @Override
        public Type<Show> type() {
            return TYPE;
        }
    }

    /** count 0 only picks the big prize. */
    public record Pull(int banner, int count, String pick) implements CustomPacketPayload {
        public static final Type<Pull> TYPE = new Type<>(Worldkeepers.id("gacha_pull"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Pull> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Pull::banner, ByteBufCodecs.VAR_INT, Pull::count, ByteBufCodecs.stringUtf8(100), Pull::pick, Pull::new);

        @Override
        public Type<Pull> type() {
            return TYPE;
        }
    }

    static void init() {
        PayloadTypeRegistry.playS2C().register(Show.TYPE, Show.CODEC);
        PayloadTypeRegistry.playC2S().register(Pull.TYPE, Pull.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Pull.TYPE, (m, ctx) -> Gacha.pull(ctx.player(), m.banner, m.count, m.pick));
    }
}
