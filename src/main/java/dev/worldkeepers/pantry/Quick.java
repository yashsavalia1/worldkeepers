package dev.worldkeepers.pantry;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.combat.*;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.ui.Feats;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

import java.util.*;

import static dev.worldkeepers.pantry.PantrySystem.*;

/** The key for a belt of four, and the film of the camera. */
public final class Quick {
    /** what: use, set. item: full id, for set. */
    public record Press(String what, int slot, String item) implements CustomPacketPayload {
        public static final Type<Press> TYPE = new Type<>(Worldkeepers.id("pantry_press"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Press> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(8), Press::what, ByteBufCodecs.VAR_INT, Press::slot, ByteBufCodecs.stringUtf8(80), Press::item, Press::new);

        @Override
        public Type<Press> type() {
            return TYPE;
        }
    }

    /** Asks the client for a picture. */
    public record Snap(int frame) implements CustomPacketPayload {
        public static final Type<Snap> TYPE = new Type<>(Worldkeepers.id("pantry_snap"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Snap> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Snap::frame, Snap::new);

        @Override
        public Type<Snap> type() {
            return TYPE;
        }
    }

    /** 128 by 128 map colours. */
    public record Film(byte[] colors) implements CustomPacketPayload {
        public static final Type<Film> TYPE = new Type<>(Worldkeepers.id("pantry_film"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Film> CODEC = StreamCodec.composite(ByteBufCodecs.byteArray(16384), Film::colors, Film::new);

        @Override
        public Type<Film> type() {
            return TYPE;
        }
    }

    public static final int SLOTS = 4;
    private static final Map<UUID, Long> SNAPS = new HashMap<>();

    private Quick() {}

    static void init() {
        PayloadTypeRegistry.playC2S().register(Press.TYPE, Press.CODEC);
        PayloadTypeRegistry.playC2S().register(Film.TYPE, Film.CODEC);
        PayloadTypeRegistry.playS2C().register(Snap.TYPE, Snap.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Press.TYPE, (m, ctx) -> press(ctx.player(), m));
        ServerPlayNetworking.registerGlobalReceiver(Film.TYPE, (m, ctx) -> develop(ctx.player(), m.colors));
    }

    public static boolean ours(ItemStack s) {
        return !s.isEmpty() && ALL.containsKey(BuiltInRegistries.ITEM.getKey(s.getItem()).getPath()) && BuiltInRegistries.ITEM.getKey(s.getItem()).getNamespace().equals("pantry");
    }

    /** The four ids. Empty places are filled with what the player carries. Both sides. */
    public static List<String> belt(Player p, CompoundTag keeper) {
        ListTag saved = keeper.getCompound("pantry").getList("belt", 8);
        List<String> out = new ArrayList<>();
        for (int i = 0; i < SLOTS; i++) out.add(i < saved.size() ? saved.getString(i) : "");
        for (ItemStack s : p.getInventory().items) {
            String id = BuiltInRegistries.ITEM.getKey(s.getItem()).toString();
            if (ours(s) && !out.contains(id) && out.contains("")) out.set(out.indexOf(""), id);
        }
        return out;
    }

    public static void press(ServerPlayer p, Press m) {
        if (!p.isAlive() || p.isSpectator() || m.slot < 0 || m.slot >= SLOTS) return;
        List<String> belt = belt(p, Keeper.of(p).tag());
        if (m.what.equals("set")) {
            if (!m.item.isEmpty() && !m.item.startsWith(NS)) return;
            int old = belt.indexOf(m.item);
            if (old >= 0) belt.set(old, belt.get(m.slot));
            belt.set(m.slot, m.item);
            ListTag l = new ListTag();
            belt.forEach(x -> l.add(StringTag.valueOf(x)));
            Keeper.of(p).sub("pantry").put("belt", l);
            Keeper.of(p).sync();
            return;
        }
        String id = belt.get(m.slot);
        Kind k = id.isEmpty() ? null : ALL.get(id.substring(id.indexOf(':') + 1));
        if (k == null) {
            tell(p, "Nothing on this part of the belt. Things from the pantry go there by themselves.");
            return;
        }
        Item item = k.item();
        ItemStack s = p.getOffhandItem().is(item) ? p.getOffhandItem() : p.getInventory().items.stream().filter(x -> x.is(item)).findFirst().orElse(ItemStack.EMPTY);
        if (s.isEmpty()) {
            no(p, "No " + item.getDescription().getString() + " left.");
            return;
        }
        // What needs a block gets the one the player looks at.
        var hit = p.pick(p.blockInteractionRange(), 1, false) instanceof net.minecraft.world.phys.BlockHitResult b && b.getType() != net.minecraft.world.phys.HitResult.Type.MISS ? b.getBlockPos() : null;
        go(k, p, hit, s);
    }

    // ---- the camera

    static boolean snap(ServerPlayer p) {
        if (!p.hasInfiniteMaterials() && p.getInventory().countItem(Items.PAPER) == 0) return no(p, "No paper in your pack, no picture.");
        ServerLevel level = p.serverLevel();
        SNAPS.put(p.getUUID(), now(p));
        Fx.send(p, new Snap(0));
        Blows.later(p, 3, o -> {
            Fx.flash(o, 0xD0FFFFFF, 7);
            sound(o, "sfx.click", 1.4f, .7f);
            sound(o, "sfx.lamp", 1, 1.6f);
            word(level, o.getEyePosition().add(o.getLookAngle().scale(1.6)).add(0, .7, 0), "CLICK!", WHITE, 1.2f);
            puff(level, o.getEyePosition().add(o.getLookAngle().scale(.8)), ParticleTypes.FLASH, 1, 0, 0);
            for (LivingEntity e : Blows.cone(o, 9, 80)) {
                if (big(e, "My good side is the other one.")) {
                    if (e instanceof WkMob w && w.kind().equals("boss")) Feats.earn(o, "pantry:say_cheese");
                } else Blows.stun(e, 34);
            }
        });
        return true;
    }

    public static ItemStack develop(ServerPlayer p, byte[] colors) {
        Long asked = SNAPS.remove(p.getUUID());
        if (asked == null || now(p) - asked > 200 || colors.length != 16384) return ItemStack.EMPTY;
        if (!p.hasInfiniteMaterials() && p.getInventory().clearOrCountMatchingItems(x -> x.is(Items.PAPER), 1, p.inventoryMenu.getCraftSlots()) == 0) return ItemStack.EMPTY;
        ServerLevel level = p.serverLevel();
        MapItemSavedData map = MapItemSavedData.createFresh(p.getX(), p.getZ(), (byte) 0, false, false, level.dimension());
        for (int i = 0; i < colors.length; i++) map.setColor(i % 128, i / 128, colors[i]);
        var id = level.getFreeMapId();
        level.setMapData(id, map.locked());
        ItemStack s = new ItemStack(Items.FILLED_MAP);
        s.set(DataComponents.MAP_ID, id);
        s.set(DataComponents.CUSTOM_NAME, Component.literal("Photograph, " + Content.str(Content.world(Worldkeepers.ns(level)), "name", "somewhere")).withStyle(st -> st.withItalic(false)));
        s.set(DataComponents.LORE, new net.minecraft.world.item.component.ItemLore(List.of(Component.literal("Taken by " + p.getGameProfile().getName() + ". Hang it in a frame.").withStyle(st -> st.withItalic(false).withColor(0xA0A0A0)))));
        give(p, s.copy());
        sound(p, "sfx.page", 1, 1);
        return s;
    }
}
