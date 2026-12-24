package dev.worldkeepers.events;

import com.google.gson.JsonObject;
import dev.worldkeepers.combat.*;
import dev.worldkeepers.core.*;
import dev.worldkeepers.economy.Income;
import dev.worldkeepers.economy.Marks;
import dev.worldkeepers.story.StorySystem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** What the things from raids, hunts and the fair do. */
final class Goods {
    private static final int BOON = 20 * 60 * 10;
    private static final Map<String, Holder<MobEffect>> TROPHY = Map.of("rutback", MobEffects.LUCK, "stoker", MobEffects.FIRE_RESISTANCE, "trunk_crab", MobEffects.MOVEMENT_SPEED, "big_teddy", MobEffects.ABSORPTION,
            "pickbone", MobEffects.NIGHT_VISION, "slosh", MobEffects.JUMP, "tryhound", MobEffects.DAMAGE_RESISTANCE, "topiary_lion", MobEffects.REGENERATION);

    private Goods() {}

    /** What the plan gives for beating a miniboss of this world once more: marks and materials. share: 0 to 1. */
    static void pay(ServerPlayer p, String ns, double share) {
        long marks = Math.round(Income.of(ns, "mini_again") * share);
        Marks.give(p, marks);
        StringBuilder all = new StringBuilder("You get ").append(Marks.text(marks));
        for (var e : spoils(ns).entrySet()) {
            ItemStack s = Stage.item(e.getKey()).copyWithCount(Math.max(1, (int) Math.round(e.getValue().getAsInt() * share)));
            all.append(", ").append(s.getCount()).append(' ').append(s.getHoverName().getString());
            StorySystem.give(p, s);
        }
        p.sendSystemMessage(Component.literal(all.append('.').toString()).withStyle(ChatFormatting.GOLD));
    }

    /** The first one is the metal of the world. */
    static JsonObject spoils(String ns) {
        for (var dungeon : Content.obj(Design.section("spoils"), ns).entrySet()) return dungeon.getValue().getAsJsonArray().get(1).getAsJsonObject();
        return new JsonObject();
    }

    static String metalName(String ns) {
        return spoils(ns).keySet().stream().findFirst().map(id -> Stage.item(id).getHoverName().getString()).orElse("materials");
    }

    static void init() {
        Hooks.use("events:trophy", (p, level, pos, s) -> pos != null && trophy(p, level, pos));
        Relic.add("events:tenth_sack", new Power() {
            @Override
            public void landed(ServerPlayer p, ItemStack s, LivingEntity e, float damage, boolean heavy) {
                if (Blows.count(p, "events:sack", 3) != 3) return;
                Blows.say(p, Blows.top(e), "TURNIP!", 0xC890C0, 1);
                for (int i = 0; i < 4; i++) turnip(p, s, e.position().add(0, e.getBbHeight() + .6, 0), new Vec3(Math.cos(i * Math.PI / 2) * .28, .42, Math.sin(i * Math.PI / 2) * .28), 1.1f);
            }

            @Override
            public boolean skill(ServerPlayer p, ItemStack s) {
                Vec3 at = Blows.ground(p, Blows.spot(p, 16));
                Vis.disc(p.serverLevel(), at.add(0, .06, 0), 5, 0xC9A878, 46);
                Blows.say(p, at.add(0, 3, 0), "HELP YOURSELVES!", 0xE8B84A, 1.5f);
                Fx.sound(p.level(), p.position(), Sounds.get("sfx.burst"), 1.2f, .8f);
                Blows.repeat(p, 24, 2, (o, i) -> {
                    double a = o.getRandom().nextDouble() * Math.PI * 2, r = Math.sqrt(o.getRandom().nextDouble()) * 4.6;
                    turnip(o, s, at.add(Math.cos(a) * r, 9, Math.sin(a) * r), new Vec3(0, -.9, 0), 1.6f);
                });
                return true;
            }
        });
    }

    private static void turnip(ServerPlayer p, ItemStack s, Vec3 from, Vec3 way, float power) {
        Shot t = Blows.shot(p, s, Shot.ITEM, 0xC890C0, .8f, Blows.power(s) * power, 1, 0);
        t.item(new ItemStack(Items.BEETROOT));
        t.life = 40;
        t.gravity(.05f);
        t.setPos(from);
        t.onHit = (shot, e) -> {
            Blows.push(e, new Vec3(0, .32, 0));
            Blows.say(p, Blows.top(e), "BOINK", 0xE8E0E8, .8f);
        };
        t.onEnd = (shot, at) -> Fx.near(p.serverLevel(), at, 32, new Net.Popup(at.add(0, .3, 0), "bonk", 0xC890C0, .6f));
        t.fly(way);
        Blows.fly(p, s, t);
    }

    /** Once per day of the world and trophy, for whoever asks. */
    private static boolean trophy(ServerPlayer p, ServerLevel level, BlockPos pos) {
        ResourceLocation id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock());
        String what = id.getPath().startsWith("trophy_") ? id.getPath().substring(7) : "";
        Holder<MobEffect> gives = TROPHY.get(what);
        if (gives == null) return false;
        CompoundTag used = Keeper.of(p).sub("events_trophy");
        long day = p.server.overworld().getDayTime() / 24000 + 1;
        if (used.getLong(what) == day) {
            p.displayClientMessage(Component.literal("That was today. Come back tomorrow."), true);
            Fx.sound(level, Vec3.atCenterOf(pos), Sounds.get("sfx.knock"), .8f, .9f);
            return true;
        }
        used.putLong(what, day);
        p.addEffect(new MobEffectInstance(gives, BOON, what.equals("big_teddy") ? 1 : 0, true, false, true));
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + .5, pos.getY() + .9, pos.getZ() + .5, 16, .4, .4, .4, 0);
        Fx.sound(level, Vec3.atCenterOf(pos), Sounds.get("sfx.collect"), 1, 1);
        return true;
    }
}
