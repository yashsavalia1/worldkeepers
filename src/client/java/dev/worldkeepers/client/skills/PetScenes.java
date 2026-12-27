package dev.worldkeepers.client.skills;

import dev.worldkeepers.client.Scenes;
import dev.worldkeepers.client.combat.HandScenes;
import dev.worldkeepers.combat.Helper;
import dev.worldkeepers.combat.Shot;
import dev.worldkeepers.combat.Vis;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Fx;
import dev.worldkeepers.core.Sched;
import dev.worldkeepers.mob.MobDef;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.skills.Knife;
import dev.worldkeepers.skills.SkillNet;
import dev.worldkeepers.skills.SkillSystem;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** Pictures for ./check shots: everything a class puts into the world, in front of a plain wall. */
final class PetScenes {
    private static final String[] WORLDS = {"firstmark", "museum", "workshop", "buried_sun", "last_migration", "sleeping_kingdom", "bone_orchard", "borrowed_moon", "seventh_expedition", "false_heaven", "empty_throne"};
    private static final String[] KINDS = {"creature", "small", "bird", "echo", "sleeper", "shoot", "heal", "draw"};

    private interface Build {
        void at(ServerLevel level, ServerPlayer p, Vec3 o);
    }

    private PetScenes() {}

    static void init() {
        HandScenes.roll("pets_all", List.of(
            set(1280, 560, 48, (l, p, o) -> {
                for (int i = 0; i < WORLDS.length; i++) pet(p, "pet_" + WORLDS[i], "helper_sprite", o.add(6.2 - i * 1.24, 0, 6), 180, 1);
                mob(l, "seventh_expedition:scarecut", o.add(4.4, 0, 8.6));
                mob(l, "seventh_expedition:backchat", o.add(-4.4, 0, 8.6));
            }), take("all_pets"),
            set(1280, 560, 48, (l, p, o) -> {
                for (int i = 0; i < KINDS.length; i++) kind(l, KINDS[i], o.add(5.6 - i * 1.6, 0, 5.4), 180);
                for (int i = 0; i < WORLDS.length; i++) totem(p, WORLDS[i], o.add(7.5 - i * 1.5, 0, 8));
            }), take("all_creatures")));

        List<HandScenes.Shot> each = new ArrayList<>();
        for (String w : WORLDS) {
            each.add(set(1400, 390, 40, (l, p, o) -> four(p, o, yaw -> pet(p, "pet_" + w, "helper_sprite", yaw, 0, 1))));
            each.add(take("pet_" + w));
            each.add(set(1400, 390, 40, (l, p, o) -> {
                for (int i = 0; i < 3; i++) pet(p, "pet_" + w, "helper_sprite", o.add(2 - i * 2, 0, 4.6), 185, 1 + i * 2);
            }));
            each.add(take("grown_" + w));
        }
        HandScenes.roll("pets_each", each);

        List<HandScenes.Shot> kinds = new ArrayList<>();
        for (String k : KINDS) {
            kinds.add(set(1400, 390, 40, (l, p, o) -> four(p, o, at -> kind(l, k, at, 0))));
            kinds.add(take("kind_" + k));
        }
        for (String w : WORLDS) {
            kinds.add(set(1400, 390, 40, (l, p, o) -> four(p, o, at -> totem(p, w, at))));
            kinds.add(take("totem_" + w));
        }
        HandScenes.roll("kinds_each", kinds);

        // Appearing and leaving, in steps of two ticks.
        List<HandScenes.Shot> come = new ArrayList<>();
        come.add(set(1400, 390, 20, (l, p, o) -> {}));
        come.add(new HandScenes.Shot(mc -> server(mc, (l, p, o) -> {
            for (int i = 0; i < 5; i++) pet(p, "pet_" + WORLDS[i * 2], "helper_sprite", o.add(3 - i * 1.5, 0, 4.8), 180, 5);
        }), 3, "come_0"));
        for (int i = 1; i < 5; i++) come.add(new HandScenes.Shot(mc -> mc.setScreen(null), 2, "come_" + i));
        come.add(new HandScenes.Shot(mc -> {}, 25, ""));
        come.add(new HandScenes.Shot(mc -> server(mc, (l, p, o) -> l.getEntitiesOfClass(Helper.class, p.getBoundingBox().inflate(20)).forEach(Helper::home)), 2, "go_0"));
        for (int i = 1; i < 4; i++) come.add(new HandScenes.Shot(mc -> mc.setScreen(null), 2, "go_" + i));
        HandScenes.roll("pets_come", come);

        // The real weapon calls the real pet, and it has to hurt somebody.
        List<HandScenes.Shot> fight = new ArrayList<>();
        for (String w : WORLDS) for (String kind : new String[]{"catalyst", "totem"}) {
            if (kind.equals("totem") && BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(w + ":set_totem")).isEmpty()) continue;
            fight.add(set(1280, 560, 12, (l, p, o) -> {
                p.getCooldowns().tick();
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(w + ":set_" + kind))));
                var enemy = net.minecraft.world.entity.EntityType.HUSK.create(l);
                enemy.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
                enemy.setHealth(1000);
                enemy.setPos(o.add(1, 0, 9));
                stand(enemy, 180);
            }));
            fight.add(new HandScenes.Shot(mc -> {
                mc.setScreen(null);
                mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
            }, 5, ""));
            fight.add(new HandScenes.Shot(mc -> mc.gameMode.releaseUsingItem(mc.player), 55, "fight_" + kind + "_" + w));
            fight.add(new HandScenes.Shot(mc -> server(mc, (l, p, o) -> {
                float lost = 0;
                for (var e : l.getEntitiesOfClass(net.minecraft.world.entity.monster.Husk.class, p.getBoundingBox().inflate(40))) lost += 1000 - e.getHealth();
                System.out.println("HARNESS PET " + w + " " + kind + " " + l.getEntitiesOfClass(Helper.class, p.getBoundingBox().inflate(40)).stream().map(h -> h.look() + (h.onGround() ? " on foot" : " in the air")).toList() + " hurt for " + lost);
            }), 30, ""));
        }
        HandScenes.roll("pets_fight", fight);

        List<HandScenes.Shot> stuff = new ArrayList<>();
        stuff.add(set(1280, 560, 14, (l, p, o) -> {
            int[] looks = {Shot.ARROW, Shot.ORB, Shot.ORB, Shot.ORB, Shot.FEATHER, Shot.ITEM};
            float[] size = {.5f, .32f, .7f, .9f, .5f, .6f};
            int[] color = {0xF2B950, 0x9AD0FF, 0xE8762C, 0xFFC24A, 0xF3ECDD, 0xC3C8CC};
            for (int i = 0; i < looks.length; i++) for (int k = 0; k < 2; k++) {
                Shot s = new Shot(p, looks[i], color[i], size[i]);
                s.life = 400;
                if (looks[i] == Shot.ITEM) s.item(new ItemStack(net.minecraft.world.item.Items.IRON_SWORD));
                s.setPos(o.add(k == 0 ? 6.5 : .5, .3 + i * .55, 5));
                s.fly(new Vec3(-.17, 0, k == 0 ? 0 : -.05));
                l.addFreshEntity(s);
            }
            Knife knife = new Knife(SkillSystem.KNIFE, l);
            knife.setItem(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("firstmark:set_daggers"))));
            knife.setNoGravity(true);
            knife.setPos(o.add(6, 3.5, 5));
            knife.setDeltaMovement(-.12, 0, 0);
            l.addFreshEntity(knife);
            Knife lies = new Knife(SkillSystem.KNIFE, l);
            lies.setItem(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("firstmark:set_daggers"))));
            lies.setNoGravity(true);
            lies.setPos(o.add(6, .1, 4));
            l.addFreshEntity(lies);
        }));
        stuff.add(take("stuff_shots"));
        stuff.add(high((l, p, o) -> {
            shape(p, 1, "dome", o.add(4.5, 0, 9), Vec3.ZERO, 3.4f, 0x9BC4E8);
            shape(p, 2, "circle", o.add(-3, 0, 6), Vec3.ZERO, 3, 0xB79A5B);
            shape(p, 3, "line", o.add(-8, 0, 11), o.add(-1, 0, 11), 1.6f, 0xFFC24A);
            shape(p, 4, "circle", o.add(3.6, 0, 4), Vec3.ZERO, 1.6f, 0xC9A26B);
            shape(p, 6, "circle", o.add(-1.2, 0, 3.4), Vec3.ZERO, .8f, 0xE2573F);
            shape(p, 5, "circle", o.add(1.2, 0, 4), Vec3.ZERO, .5f, 0xF5F0E6);
        }));
        stuff.add(take("stuff_shapes"));
        stuff.add(high((l, p, o) -> {
            shape(p, 1, "cage", o.add(4.5, 0, 9), Vec3.ZERO, 3, 0x9BC4E8);
            shape(p, 2, "crack", o.add(-3, 0, 6), Vec3.ZERO, 4, 0x5B5348);
            for (int i = 0; i < 5; i++) shape(p, 10 + i, "road", o.add(3 - i * 2.4, 0, 3 + i * .3), new Vec3(-1, 0, .12).normalize(), 1.3f, 0xB79A5B);
            shape(p, 3, "mark", o.add(-2, 2.6, 9), Vec3.ZERO, .6f, 0xC2553F);
            shape(p, 4, "box", o.add(0, 0, 9), Vec3.ZERO, 1, 0xFFC24A);
            shape(p, 5, "line", o.add(-8, 0, 11), o.add(-3, 0, 11), .35f, 0xF5F0E6);
        }));
        stuff.add(take("stuff_shapes2"));
        stuff.add(set(1280, 560, 8, (l, p, o) -> {
            Vis.slash(l, o.add(4, 1.2, 5), 180, 0, 20, 2, 150, 0xB9C4CF, 14);
            Vis.ring(l, o.add(1.5, .1, 6), 3, 0xE8762C, 14);
            Vis.orb(l, o.add(-2, 1.2, 6), .9f, 0x9AD0FF, 14);
            Vis.pillar(l, o.add(-5, 0, 7), 1, 5, 0xFFC24A, 18);
            Vis.beam(l, o.add(6, 3.4, 7), o.add(-1, 3, 7), .3f, 0xA79BB5, 14);
            Vis.wall(l, o.add(1, 0, 9.4), 180, 4, 2, 0x7DB0D8, 14);
        }));
        stuff.add(take("stuff_light"));
        HandScenes.roll("class_stuff", stuff);
    }

    private static HandScenes.Shot take(String name) {
        return new HandScenes.Shot(mc -> mc.setScreen(null), 1, name);
    }

    private static HandScenes.Shot set(int w, int h, int ticks, Build build) {
        return new HandScenes.Shot(mc -> {
            stage(mc, w, h);
            Shapes.clear();
            server(mc, (l, p, o) -> {
                clear(l, p);
                p.teleportTo(l, o.x, o.y + (h < 400 ? .1 : .5), o.z, 0, h < 400 ? 17 : 15);
                build.at(l, p, o);
            });
        }, ticks, "");
    }

    private static HandScenes.Shot high(Build build) {
        return new HandScenes.Shot(mc -> {
            stage(mc, 1280, 560);
            Shapes.clear();
            server(mc, (l, p, o) -> {
                clear(l, p);
                p.teleportTo(l, o.x, o.y + 4.5, o.z - 2, 0, 32);
                build.at(l, p, o);
            });
        }, 30, "");
    }

    private static void stage(Minecraft mc, int w, int h) {
        mc.options.hideGui = true;
        mc.options.setCameraType(CameraType.FIRST_PERSON);
        mc.options.fov().set(h < 400 ? 30 : 58);
        mc.setScreen(null);
        if (mc.getWindow().getScreenHeight() != h) HandScenes.window(mc, w, h, 1);
    }

    private static void server(Minecraft mc, Build build) {
        mc.getSingleplayerServer().execute(() -> {
            ServerPlayer p = mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();
            ServerLevel l = p.serverLevel();
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            Vec3 o = new Vec3(.5, -60, .5);
            if (!l.getBlockState(BlockPos.containing(0, -61, 5)).is(Blocks.LIGHT_GRAY_CONCRETE_POWDER))
                BlockPos.betweenClosed(-14, -61, -4, 14, -48, 13).forEach(b -> l.setBlockAndUpdate(b, b.getY() == -61 || b.getZ() == 13 ? Blocks.LIGHT_GRAY_CONCRETE_POWDER.defaultBlockState() : Blocks.AIR.defaultBlockState()));
            build.at(l, p, o);
        });
    }

    private static void clear(ServerLevel l, ServerPlayer p) {
        l.getEntitiesOfClass(net.minecraft.world.entity.Entity.class, p.getBoundingBox().inflate(60), e -> e != p).forEach(net.minecraft.world.entity.Entity::discard);
    }

    /** From the front, walking past, from behind, and striking. */
    private static void four(ServerPlayer p, Vec3 o, java.util.function.Function<Vec3, LivingEntity> make) {
        ServerLevel l = p.serverLevel();
        float[] yaws = {172, 90, 20, 150};
        for (int i = 0; i < 4; i++) {
            LivingEntity e = make.apply(o.add(2.7 - i * 1.8 + (i == 1 ? 1.5 : 0), 0, 4.6));
            turn(e, yaws[i]);
            if (i == 1) for (int k = 1; k < 45; k++) Sched.in(k, () -> e.setPos(e.getX() - .045, e.getY(), e.getZ()));
            if (i == 3) Sched.in(37, () -> e.swing(InteractionHand.MAIN_HAND));
        }
    }

    private static void turn(LivingEntity e, float yaw) {
        e.moveTo(e.getX(), e.getY(), e.getZ(), yaw, 0);
        e.yBodyRot = e.yHeadRot = yaw;
    }

    private static Helper pet(ServerPlayer p, String id, String old, Vec3 at, float yaw, int level) {
        Helper h = new Helper(p, at);
        String look = "worldkeepers:" + (Content.get("mobs", "worldkeepers:" + id) == null ? old : id);
        h.look("mob:" + look);
        h.level(level);
        boolean flies = MobDef.of(look).move.equals("fly") || MobDef.of(look).move.equals("float");
        h.setPos(at.add(0, flies ? .35 : 0, 0));
        return stand(h, yaw);
    }

    private static Helper totem(ServerPlayer p, String world, Vec3 at) {
        return pet(p, "totem_" + world, "helper_totem", at, 180, 1);
    }

    private static <T extends Mob> T stand(T h, float yaw) {
        h.setNoAi(true);
        h.setNoGravity(true);
        turn(h, yaw);
        h.level().addFreshEntity(h);
        return h;
    }

    private static LivingEntity kind(ServerLevel l, String kind, Vec3 at, float yaw) {
        var h = new dev.worldkeepers.skills.Helper(SkillSystem.HELPER, l);
        h.kind(kind);
        h.getAttribute(Attributes.SCALE).setBaseValue(switch (kind) {
            case "small" -> .55;
            case "bird" -> .6;
            case "shoot", "heal", "draw" -> 1.3;
            default -> 1;
        });
        h.setPos(at.add(0, kind.equals("bird") ? .5 : 0, 0));
        return stand(h, yaw);
    }

    private static void mob(ServerLevel l, String id, Vec3 at) {
        WkMob m = MobSystem.spawn(l, id, BlockPos.containing(at));
        if (m == null) return;
        m.setNoAi(true);
        turn(m, 180);
    }

    private static void shape(ServerPlayer p, int id, String kind, Vec3 a, Vec3 b, float r, int color) {
        Fx.send(p, new SkillNet.Shape(990000 + id, kind, 0, a, b, r, color, 60, ""));
    }
}
