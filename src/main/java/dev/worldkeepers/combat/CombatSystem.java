package dev.worldkeepers.combat;

import com.mojang.serialization.Codec;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.*;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** Weapon families, tiers, armour, accessories, the forge. */
public final class CombatSystem {
    /** For the skills. Everything on the server. */
    public interface Listener {
        /** step 0 to 2 of the combo. */
        default void swung(ServerPlayer p, ItemStack weapon, int step, boolean heavy) {}

        default void landed(ServerPlayer p, LivingEntity target, ItemStack weapon, float damage, boolean heavy) {}

        /** Just before it flies. Change damage, pierce or homing here. */
        default void shot(ServerPlayer p, ItemStack weapon, Shot shot, boolean full) {}

        default void blocked(ServerPlayer p, DamageSource source, float amount) {}

        default void parried(ServerPlayer p, DamageSource source, float amount) {}

        default void slammed(ServerPlayer p, Vec3 at, float radius) {}

        default void dashed(ServerPlayer p, Vec3 from, Vec3 to) {}

        default void helper(ServerPlayer p, Helper helper) {}

        /** How many ticks after raising the guard still count as a parry. */
        default int parryWindow(ServerPlayer p, int ticks) {
            return ticks;
        }
    }

    public static final List<Listener> LISTENERS = new ArrayList<>();
    /** Ids of blocks whose AttackBlockCallback also hears weapons and their shots. A world adds its own in init(). A star at the end takes all that begin like that. */
    public static final Set<String> ANSWERS = new HashSet<>(Set.of("minecraft:target", "firstmark:target_*", "firstmark:strongman", "seventh_expedition:practice_post"));
    /** More effects per player, as if worn. */
    public static final List<java.util.function.Function<ServerPlayer, List<Hooks.Effect>>> MORE = new ArrayList<>();
    /** One more effect per player, as if worn. For the boons of a Night Shift run. */
    public static final Map<UUID, Hooks.Effect> GUEST = new HashMap<>();

    /** 0 to 100. What it means depends on the family. */
    public static final DataComponentType<Integer> CHARGE = component("charge", Codec.INT, ByteBufCodecs.VAR_INT);
    /** Of a set piece, 1 to 5. Written by {@link Sets#look}, the player's own level counts. */
    public static final DataComponentType<Integer> LEVEL = component("level", Codec.INT, ByteBufCodecs.VAR_INT);
    /** A set piece in its own world. */
    public static final DataComponentType<Boolean> HOME = component("home", Codec.BOOL, ByteBufCodecs.BOOL);
    /** From another world and only half as strong in this one, see {@link Sets#old}. */
    public static final DataComponentType<Boolean> OLD = component("old", Codec.BOOL, ByteBufCodecs.BOOL);
    /** The layer of the world whose strength a special weapon has, when it is not its own. */
    public static final DataComponentType<Integer> FORGED = component("forged", Codec.INT, ByteBufCodecs.VAR_INT);
    /** The world whose gacha gave a special weapon that strength. Those from before 0.4.5 do not know it. */
    public static final DataComponentType<String> FORGED_IN = component("forged_in", Codec.STRING, ByteBufCodecs.STRING_UTF8);
    /** What is loaded in a cannon, oldest first: 1 a shell, 2 a hot one. */
    public static final DataComponentType<List<Integer>> SHELLS = component("shells", Codec.INT.listOf(), ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()));

    public static final EntityType<Shot> SHOT = Registry.register(BuiltInRegistries.ENTITY_TYPE, Worldkeepers.id("combat_shot"),
            EntityType.Builder.<Shot>of(Shot::new, MobCategory.MISC).sized(.35f, .35f).clientTrackingRange(8).updateInterval(10).noSave().build("combat_shot"));
    public static final EntityType<Helper> HELPER = Registry.register(BuiltInRegistries.ENTITY_TYPE, Worldkeepers.id("combat_helper"),
            EntityType.Builder.<Helper>of(Helper::new, MobCategory.MISC).sized(.7f, 1.3f).clientTrackingRange(8).noSave().noSummon().build("combat_helper"));

    /** By full family id, "buried_sun:solheart". */
    public static final Map<String, Family> FAMILIES = new LinkedHashMap<>();
    public static final Map<String, Weapon> WEAPONS = new LinkedHashMap<>();

    /** What the weapons one begins with do. */
    private static final float FIRST = 5;

    private CombatSystem() {}

    private static <T> DataComponentType<T> component(String name, Codec<T> codec, StreamCodec<? super RegistryFriendlyByteBuf, T> stream) {
        return Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Worldkeepers.id(name), DataComponentType.<T>builder().persistent(codec).networkSynchronized(stream).build());
    }

    public static void init() {
        Content.each("families", (ns, json) -> {
            Family family = Family.create(json);
            FAMILIES.put(family.id, family);
            for (var w : Content.objects(json, "weapons")) {
                String id = Content.str(w, "item", "");
                WEAPONS.put(id, item(id, new Weapon(family, Type.of(Content.str(w, "type", "sword")), Content.str(w, "name", id))));
            }
        });
        Armour.register();
        Content.each("accessories", (ns, json) -> item(Content.str(json, "id", ""), new Accessories.Worn(json)));
        FabricDefaultAttributeRegistry.register(HELPER, Helper.attributes());
        CombatNet.init();
        Effects.register();
        Forge.init();

        AttackEntityCallback.EVENT.register((player, level, hand, target, hit) -> {
            if (!(player.getMainHandItem().getItem() instanceof Weapon) || !(target instanceof LivingEntity)) return InteractionResult.PASS;
            if (player instanceof ServerPlayer p) Moves.swing(p);
            return InteractionResult.SUCCESS;
        });
        net.fabricmc.fabric.api.event.player.UseItemCallback.EVENT.register((player, level, hand) -> {
            ItemStack s = player.getItemInHand(hand);
            if (player instanceof ServerPlayer p && s.getItem() instanceof Weapon w && w.type == Type.CANNON && p.getCooldowns().isOnCooldown(w)) Heavy.early(p);
            return net.minecraft.world.InteractionResultHolder.pass(s);
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((dead, source) -> {
            if (dead instanceof ServerPlayer p) Fighter.of(p).fall();
            if (!(source.getEntity() instanceof ServerPlayer p) || p == dead) return;
            Fighter.of(p).worn().forEach(e -> e.kill(p, dead));
            ItemStack held = p.getMainHandItem();
            if (!(held.getItem() instanceof Weapon w)) return;
            if (w.type == Type.SCYTHE) Heavy.reaped(p, dead);
            w.family.kill(p, held, w.type, dead);
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(p -> Fighter.of(p).tick()));
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> Relic.joined(handler.player));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> Fighter.leave(handler.player));
        // Game time starts anew in the next world, and nobody may be kept from the last one.
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            Relic.forget();
            Fighter.ALL.clear();
            GUEST.clear();
        });
    }

    static <T extends Item> T item(String id, T item) {
        return Registry.register(BuiltInRegistries.ITEM, ResourceLocation.parse(id), item);
    }

    /** sword greatsword bow crossbow staff spellbook daggers throwing hammer spear shield catalyst totem, vanilla weapons included. Null for anything else. */
    public static String type(ItemStack stack) {
        return switch (stack.getItem()) {
            case Weapon w -> w.type.id();
            case SwordItem s -> "sword";
            case AxeItem a -> "greatsword";
            case BowItem b -> "bow";
            case CrossbowItem c -> "crossbow";
            case TridentItem t -> "spear";
            case MaceItem m -> "hammer";
            case ShieldItem s -> "shield";
            default -> null;
        };
    }

    /** The step of the world a weapon comes from, see Balance. How strong it is, {@link #damage} knows. */
    public static int tier(ItemStack stack) {
        return stack.getItem() instanceof Weapon w ? w.family.home : 0;
    }

    /** One good hit with this weapon, before its type's share. The one place that knows how strong a weapon is. */
    public static float damage(ItemStack stack) {
        if (!(stack.getItem() instanceof Weapon w)) return (float) Balance.weapon(0);
        if (w.family instanceof Relic r) return r.damage(stack);
        return w.family instanceof SetFamily f ? (float) Sets.strength(stack, Balance.weapon(f.home)) : (float) (FIRST * Sets.share(stack));
    }

    /** Hurts without waiting for the target's protection after a hit. False if the target may not be hurt. */
    public static boolean strike(ServerPlayer p, LivingEntity target, float damage) {
        return Strike.hurt(p, target, damage, p, net.minecraft.world.damagesource.DamageTypes.PLAYER_ATTACK);
    }

    /** Ticks since the last blow, given or taken. */
    public static long quiet(ServerPlayer p) {
        Fighter f = Fighter.of(p);
        return f.now - f.combatAt;
    }

    /** Whether an armour set or accessory with this effect id is worn. */
    public static boolean has(Player player, String effect) {
        return Accessories.effects(player).stream().anyMatch(e -> Effects.id(e).equals(Effects.id(effect))) || Armour.effects(player).contains(effect);
    }

    /** Three slots. Saves itself in Keeper as list "accessories" of item ids. */
    public static Container accessories(Player player) {
        return Accessories.of(player);
    }

    /** Puts the accessory from an inventory slot into the first free (or given) slot. */
    public static boolean equip(ServerPlayer player, int inventorySlot, int slot) {
        return Accessories.equip(player, inventorySlot, slot);
    }

    public static boolean unequip(ServerPlayer player, int slot) {
        return Accessories.unequip(player, slot);
    }
}
