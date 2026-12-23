package dev.worldkeepers.trades;

import com.google.gson.JsonObject;
import dev.worldkeepers.block.BlockSystem;
import dev.worldkeepers.block.WkItem;
import dev.worldkeepers.combat.Blows;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.mob.WkNpc;
import dev.worldkeepers.pantry.Foods;
import dev.worldkeepers.ui.Feats;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** What a cook can do: one more portion, two bites, feeding others, two long dishes at once, and the Long Pot. */
public final class Cook {
    static final int LONG = 4800, BOWLS = 6, SEATED = 160;
    /** Vanilla food that a kitchen makes. Kelp, honey and gold can be turned back, so one more would never end. */
    private static final Set<String> PLAIN = Set.of("bread", "baked_potato", "cookie", "pumpkin_pie", "mushroom_stew", "rabbit_stew", "beetroot_soup", "cooked_beef", "cooked_porkchop", "cooked_mutton", "cooked_chicken", "cooked_rabbit", "cooked_cod", "cooked_salmon");
    private static final Set<String> SWAM = new HashSet<>(Set.of("minecraft:cooked_cod", "minecraft:cooked_salmon"));
    private static final Map<UUID, Meal> LAST = new HashMap<>();

    /** The long dishes that work for somebody, the oldest first. */
    private record Meal(List<String> courses, long end) {}

    private Cook() {}

    static void init() {
        for (var r : BlockSystem.recipes("cook")) if (r.ingredients().stream().anyMatch(s -> swims(TradesSystem.id(s)))) SWAM.add(TradesSystem.id(r.result()));
        for (JsonObject r : Content.objects(Content.file("trades"), "recipes")) if (Content.strings(r, "in").stream().anyMatch(s -> swims(s.replaceFirst("\\*\\d+$", "")))) SWAM.add(Content.str(r, "out", ""));
        UseEntityCallback.EVENT.register((player, level, hand, e, hit) -> {
            if (hand != InteractionHand.MAIN_HAND || player.isSpectator() || !(e instanceof LivingEntity who)) return InteractionResult.PASS;
            ItemStack held = player.getMainHandItem();
            boolean dish = dish(held), knows = player instanceof ServerPlayer c ? TradesSystem.knows(c, "cook", 3) : Keeper.local.getCompound("trades").getInt("cook") >= 3;
            if (!dish && knows && who instanceof ServerPlayer && player instanceof ServerPlayer p && kitchen(held.getItem(), TradesSystem.id(held))) TradesSystem.tell(p, "That is plain food. It has to be a dish with a name of its own.");
            // Otherwise the cook would eat it.
            if (dish && knows && who instanceof Animal && !guest(player, who)) {
                if (player instanceof ServerPlayer p) TradesSystem.tell(p, "It does not know you. A friend, a tame animal or an enemy will eat.");
                return InteractionResult.SUCCESS;
            }
            if (!dish || !guest(player, who)) return InteractionResult.PASS;
            // The client does not know the steps of the server, but it has its own copy of them.
            if (!(player instanceof ServerPlayer p)) return knows ? InteractionResult.SUCCESS : InteractionResult.PASS;
            return knows && feed(p, who, held) ? InteractionResult.SUCCESS : InteractionResult.PASS;
        });
        Hooks.use("trades:long_pot", Cook::pot);
        ServerPlayConnectionEvents.DISCONNECT.register((h, server) -> LAST.remove(h.player.getUUID()));
        ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(p -> {
            quick(p);
            second(p);
        }));
    }

    static boolean swims(String id) {
        return id.matches("minecraft:(cod|salmon|tropical_fish|pufferfish)") || Content.get("gear", id) != null && Content.str(Content.get("gear", id), "kind", "").equals("fish");
    }

    static boolean dish(ItemStack s) {
        return s.getItem() instanceof WkItem w && Content.str(w.def, "kind", "").equals("food");
    }

    private static boolean kitchen(Item item, String id) {
        return item instanceof WkItem w ? Content.str(w.def, "kind", "").equals("food") : id.startsWith("minecraft:") && PLAIN.contains(id.substring(10));
    }

    // ---- cooking

    static void made(ServerPlayer p, String id, int count) {
        Item item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
        if (!kitchen(item, id)) return;
        for (int i = 0; i < Math.min(2, count); i++) TradesSystem.deed(p, "cook", 0, "");
        if (SWAM.contains(id)) TradesSystem.deed(p, "cook", 1, "");
        TradesSystem.deed(p, "cook", 2, id);
        TradesSystem.deed(p, "cook", 4, place(id));
        if (!TradesSystem.knows(p, "cook", 1)) return;
        // Not in the middle of the click that takes it out of the pot.
        Blows.later(p, 1, o -> {
            TradesSystem.give(o, new ItemStack(item));
            Blows.say(o, o.position().add(0, o.getBbHeight() + .4, 0), "ONE TOO MANY", 0xFFB060, .8f);
        });
    }

    /** Whose kitchen a dish is from. */
    static String place(String id) {
        JsonObject g = Content.get("gear", id);
        String ns = g != null ? Content.str(g, "ns", "") : id.substring(0, id.indexOf(':'));
        return ns.equals("minecraft") || ns.equals("worldkeepers") ? "firstmark" : ns;
    }

    // ---- eating

    private static void quick(ServerPlayer p) {
        if (!p.isUsingItem() || p.getTicksUsingItem() < 8 || !dish(p.getUseItem()) || !TradesSystem.knows(p, "cook", 2)) return;
        InteractionHand hand = p.getUsedItemHand();
        ItemStack s = p.getUseItem(), left = s.finishUsingItem(p.level(), p);
        if (left != s) p.setItemInHand(hand, left);
        p.stopUsingItem();
        p.connection.send(new ClientboundEntityEventPacket(p, (byte) 9));
        p.inventoryMenu.broadcastChanges();
    }

    /** The pantry lets one long dish work. A cook keeps the one before. */
    private static void second(ServerPlayer p) {
        if (!TradesSystem.knows(p, "cook", 4) || !p.isAlive()) return;
        CompoundTag t = Keeper.of(p).sub("pantry");
        long now = p.server.overworld().getGameTime(), end = t.getLong("mealEnd");
        String meal = t.getString("meal");
        List<String> courses = meal.isEmpty() || end <= now ? List.of() : meal.equals("banquet") ? List.of(t.getString("with").split(",")) : List.of(meal);
        Meal last = LAST.get(p.getUUID());
        if (last != null && last.end > now && end != last.end && courses.size() == 1 && !last.courses.equals(courses)) {
            List<String> all = new ArrayList<>(last.courses);
            all.removeAll(courses);
            all.addAll(courses);
            while (all.size() > Math.max(2, last.courses.size())) all.removeFirst();
            t.putString("meal", "banquet");
            t.putString("with", String.join(",", all));
            Foods.resume(p);
            TradesSystem.tell(p, "There is always room for a second plate.");
            courses = all;
        }
        LAST.put(p.getUUID(), new Meal(List.copyOf(courses), end));
    }

    // ---- feeding

    private static boolean guest(Entity cook, LivingEntity e) {
        return !(e instanceof WkNpc) && !e.isDeadOrDying() && (e instanceof ServerPlayer || e instanceof Enemy || e instanceof WkMob || e instanceof OwnableEntity o && o.getOwnerUUID() != null || e instanceof AbstractHorse h && h.isTamed() || e instanceof net.minecraft.world.entity.player.Player);
    }

    public static boolean feed(ServerPlayer p, LivingEntity e, ItemStack s) {
        ServerLevel level = p.serverLevel();
        Vec3 top = e.position().add(0, e.getBbHeight() + .3, 0);
        ItemStack one = s.copyWithCount(1);
        boolean boss = e instanceof WkMob w && !w.kind().equals("mob") || e.getMaxHealth() > 250;
        boolean foe = !(e instanceof ServerPlayer) && (e instanceof WkMob || e instanceof Enemy) && !(e instanceof OwnableEntity o && o.getOwnerUUID() != null);
        if (boss) {
            Blows.say(p, top, "NOT NOW.", 0xE8E4DA, 1);
            return true;
        }
        if (foe && Blows.keep(p, "fed_" + e.getUUID(), () -> new long[1])[0] > level.getGameTime()) {
            Blows.say(p, top, "FULL.", 0xE8E4DA, .8f);
            return true;
        }
        if (!p.hasInfiniteMaterials()) s.shrink(1);
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, one), e.getX(), e.getEyeY() - .1, e.getZ(), 14, .15, .1, .15, .05);
        Fx.sound(level, e.position(), net.minecraft.sounds.SoundEvents.GENERIC_EAT, 1, .9f);
        if (e instanceof ServerPlayer friend) {
            FoodProperties food = one.get(DataComponents.FOOD);
            Item item = one.getItem();
            if (food != null) {
                ItemStack rest = friend.eat(level, one, food);
                if (rest.getItem() != item) TradesSystem.give(friend, rest);
            }
            Foods.ate(friend, item);
            Blows.say(p, top, "MMH!", 0xFFB060, 1);
        } else if (foe) {
            Blows.keep(p, "fed_" + e.getUUID(), () -> new long[1])[0] = level.getGameTime() + 900;
            if (e instanceof WkMob w) w.sit(SEATED);
            else Blows.stun(e, SEATED);
            Sched.repeat(5, 30, i -> {
                if (e.isAlive()) Fx.popup(level, e.position().add(0, e.getBbHeight() + .3, 0), i % 2 == 0 ? "munch" : "munch munch", 0xE8E4DA, .7f);
            });
        } else {
            e.heal(e.getMaxHealth() / 2);
            e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 900, 1));
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 900, 0));
            level.sendParticles(ParticleTypes.HEART, top.x, top.y, top.z, 5, .3, .2, .3, 0);
        }
        TradesSystem.deed(p, "cook", 3, e.getUUID().toString());
        return true;
    }

    // ---- the Long Pot

    private static boolean pot(ServerPlayer p, ServerLevel level, BlockPos pos, ItemStack hand) {
        Kept kept = Kept.of(p.server);
        CompoundTag was = kept.box(level, pos), t = was == null ? new CompoundTag() : was;
        ListTag in = t.getList("Items", 10), served = t.getList("Menu", 8);
        int bowls = t.getInt("Bowls");
        Vec3 top = pos.getCenter().add(0, .9, 0);
        if (bowls == 0) {
            if (!dish(hand)) {
                TradesSystem.tell(p, hand.has(DataComponents.FOOD) ? "That is plain food. It has to be a dish with a name of its own." : in.isEmpty() ? "Three different dishes go in. Hold one." : in.size() == 1 ? "Two more dishes, and not the same again." : "One more dish, and not the same again.");
                return true;
            }
            String id = TradesSystem.id(hand);
            for (int i = 0; i < in.size(); i++) if (in.getCompound(i).getString("id").equals(id)) {
                TradesSystem.tell(p, "That one is in there already.");
                return true;
            }
            in.add(hand.copyWithCount(1).save(level.registryAccess()));
            if (!p.hasInfiniteMaterials()) hand.shrink(1);
            t.put("Items", in);
            Fx.sound(level, top, Sounds.get("sfx.sizzle"), 1, 1);
            level.sendParticles(ParticleTypes.CLOUD, top.x, top.y, top.z, 8, .5, .1, .2, .01);
            if (in.size() == 3) {
                ListTag menu = new ListTag();
                for (int i = 0; i < 3; i++) menu.add(net.minecraft.nbt.StringTag.valueOf(in.getCompound(i).getString("id")));
                t.put("Menu", menu);
                t.remove("Items");
                t.putInt("Bowls", BOWLS);
                Fx.popup(level, top.add(0, .5, 0), "DINNER!", 0xFFB060, 1.6f);
                Fx.sound(level, top, Sounds.get("sfx.bell_small"), 1.5f, 1);
            } else Fx.popup(level, top.add(0, .4, 0), in.size() + " of 3", 0xE8E4DA, .8f);
            kept.put(level, pos, t);
            return true;
        }
        // Whoever has had one gets the next one, and the first time the two at the table never get the same.
        CompoundTag had = TradesSystem.part(t, "Had");
        String who = p.getUUID().toString();
        int turn = had.contains(who) ? had.getInt(who) + 1 : BOWLS - bowls;
        had.putInt(who, turn);
        t.putInt("Bowls", bowls - 1);
        serve(p, served.getString(turn % 3));
        Fx.popup(level, top.add(0, .4, 0), bowls == 1 ? "EMPTY!" : bowls - 1 + " left", 0xE8E4DA, .8f);
        kept.put(level, pos, bowls == 1 ? null : t);
        if (bowls == 1) Feats.earn(p, "trades:full_table");
        return true;
    }

    /** One bowl: the dish as it is, and whatever it does lasts four minutes. */
    public static void serve(ServerPlayer p, String id) {
        ItemStack s = BlockSystem.stack(id + "*1");
        FoodProperties food = s.get(DataComponents.FOOD);
        if (food == null) return;
        p.getFoodData().eat(food);
        for (var e : food.effects()) {
            MobEffectInstance m = e.effect();
            // Healing for four minutes would be the end of all other food.
            boolean strong = m.getEffect().equals(MobEffects.REGENERATION) || m.getEffect().equals(MobEffects.SATURATION);
            p.addEffect(new MobEffectInstance(m.getEffect(), strong ? m.getDuration() * 2 : Math.max(LONG, m.getDuration()), m.getAmplifier()));
        }
        Foods.ate(p, s.getItem());
        Fx.sound(p.level(), p.position(), net.minecraft.sounds.SoundEvents.GENERIC_EAT, 1, 1);
        Blows.say(p, p.position().add(0, p.getBbHeight() + .4, 0), s.getHoverName().getString(), 0xFFB060, .9f);
    }
}
