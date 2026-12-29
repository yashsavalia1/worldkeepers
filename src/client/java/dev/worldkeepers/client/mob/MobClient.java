package dev.worldkeepers.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.worldkeepers.client.Scenes;
import dev.worldkeepers.core.Fx;
import dev.worldkeepers.core.Sched;
import dev.worldkeepers.mob.*;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientWorldEvents;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;

import java.util.*;
import java.util.function.BiConsumer;

public final class MobClient {
    private MobClient() {}

    @SuppressWarnings("unchecked")
    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(Danger.Shape.TYPE, (p, ctx) -> Decals.add(p));
        ClientPlayNetworking.registerGlobalReceiver(Danger.Speech.TYPE, (p, ctx) -> Speeches.add(p));
        ClientPlayNetworking.registerGlobalReceiver(Show.TYPE, (p, ctx) -> Screenplay.add(p));
        ClientPlayNetworking.registerGlobalReceiver(dev.worldkeepers.boss.Pictures.Picture.TYPE, (p, ctx) -> PictureView.add(p));
        ClientTickEvents.START_CLIENT_TICK.register(Screenplay::input);
        HudRenderCallback.EVENT.register((g, delta) -> {
            Decals.hud(g, delta.getGameTimeDeltaPartialTick(false));
            Screenplay.draw(g, delta.getGameTimeDeltaPartialTick(false));
        });
        ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> mc.execute(MobClient::clear));
        // Creatures of the next world may have the same numbers.
        ClientWorldEvents.AFTER_CLIENT_WORLD_CHANGE.register((mc, level) -> clear());
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.isPaused() || mc.level == null) return;
            Decals.tick();
            Speeches.tick();
            PictureView.tick();
            Screenplay.tick(mc);
        });
        WorldRenderEvents.AFTER_ENTITIES.register(Decals::render);
        WorldRenderEvents.AFTER_ENTITIES.register(Speeches::render);
        WorldRenderEvents.AFTER_TRANSLUCENT.register(PictureView::render);

        EntityRendererRegistry.register(MobSystem.NPC, ctx -> (net.minecraft.client.renderer.entity.EntityRenderer<WkNpc>) (Object) new WkRenderer(ctx));
        EntityRendererRegistry.register(MobSystem.SHOT, ShotRenderer::new);
        Set<ResourceLocation> eggs = new HashSet<>();
        MobSystem.EGGS.forEach((id, egg) -> {
            EntityRendererRegistry.register((EntityType<WkMob>) BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse(id)), WkRenderer::new);
            ColorProviderRegistry.ITEM.register((stack, layer) -> 0xFF000000 | egg.getColor(layer), egg);
            eggs.add(BuiltInRegistries.ITEM.getKey(egg).withPrefix("item/"));
        });
        ResourceLocation template = ResourceLocation.withDefaultNamespace("item/template_spawn_egg");
        ModelLoadingPlugin.register(ctx -> ctx.resolveModel().register(m -> eggs.contains(m.id()) ? m.getOrLoadModel(template) : null));
        // A sign above a head goes out of the way of what that person says.
        dev.worldkeepers.client.ui.UiClient.speaks = Speeches::speaks;
        dev.worldkeepers.client.world.Targets.init();
        AnimalScenes.init();
        AnimalScenes.init();
        scenes();
        showScenes();
    }

    /** Draws any body from content at the origin of the pose, without an entity. yaw in degrees like an entity's. */
    public static void draw(String contentId, PoseStack pose, MultiBufferSource buffers, int light, float age, float limbSwing, float limbAmount, float yaw, int argb) {
        MobDef def = MobDef.of(contentId);
        if (def == MobDef.NONE) return;
        WkModel model = WkModel.of(def);
        WkModel.Anim a = new WkModel.Anim();
        a.age = age;
        a.limb = limbSwing;
        a.amount = limbAmount;
        a.move = def.move;
        a.ground = !def.move.matches("fly|float");
        a.water = def.move.equals("swim");
        model.pose(a);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180 - yaw));
        model.enter(pose, a, def.size);
        model.draw(pose, buffers, light, OverlayTexture.NO_OVERLAY, argb);
        pose.popPose();
    }

    private static final WkModel.Anim FRIEND = new WkModel.Anim();
    private static int grown;
    private static boolean walks;

    static {
        // Low and long bodies would dive into the ground.
        FRIEND.soft = .45f;
        FRIEND.extras = s -> switch (s) {
            case "grown3" -> grown >= 3;
            case "grown5" -> grown >= 5;
            case "walks" -> walks;
            default -> false;
        };
    }

    /**
     * Draws what a player has called, with all its movements: it grows out of nothing, looks around, strikes and flinches.
     * swung: ticks since its last blow. level: 1 to 5, of the weapon. legs: a totem that walks.
     */
    public static void friend(String contentId, LivingEntity e, float swung, int level, boolean legs, float size, int argb, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        MobDef def = MobDef.of(contentId);
        if (def == MobDef.NONE) return;
        WkModel model = WkModel.of(def);
        WkModel.Anim a = FRIEND;
        float body = Mth.rotLerp(partial, e.yBodyRotO, e.yBodyRot), age = e.tickCount + partial, come = Math.min(1, age / 12) - 1;
        boolean still = def.move.equals("still") && !legs;
        grown = level;
        walks = legs;
        a.age = age;
        a.seed = e.getId();
        a.limb = e.walkAnimation.position(partial);
        a.amount = still ? 0 : Math.min(1, e.walkAnimation.speed(partial));
        a.speed = (float) Math.hypot(e.getX() - e.xo, e.getZ() - e.zo);
        a.rise = (float) (e.getY() - e.yo);
        // Now and then it looks to one side, unless there is something to do.
        float idle = a.amount < .1f && swung > 30 ? 26 * Mth.clamp(Mth.sin((age + a.seed * 37) * .045f) * 3, -1, 1) * Mth.clamp(Mth.sin((age + a.seed * 37) * .019f) * 4, 0, 1) : 0;
        a.headYaw = Mth.clamp(Mth.wrapDegrees(Mth.rotLerp(partial, e.yHeadRotO, e.yHeadRot) - body) + idle, -70, 70);
        a.headPitch = Mth.clamp(Mth.lerp(partial, e.xRotO, e.getXRot()), -50, 50);
        a.pose = swung < 18 ? still ? 4 : 2 : 0;
        a.windup = 2;
        a.active = 4;
        a.act = swung;
        a.move = def.move;
        a.ground = !def.move.equals("fly") && !def.move.equals("float");
        a.hurt = e.hurtTime > 0;
        a.squash = a.hurt ? -.2f * Mth.sin((e.hurtTime - partial) / 10 * Mth.PI) : 0;
        a.death = e.deathTime <= 0 ? 0 : (e.deathTime + partial) / 20;
        model.pose(a);
        pose.pushPose();
        // It shoots up a little too far and settles.
        float grow = size * (level >= 5 ? 1.2f : level >= 3 ? 1.1f : 1) * Math.max(.02f, 1 + 2.7f * come * come * come + 1.7f * come * come);
        pose.scale(grow, grow, grow);
        pose.mulPose(Axis.YP.rotationDegrees(180 - body + 260 * come * come));
        model.enter(pose, a, def.size);
        model.draw(pose, buffers, light, OverlayTexture.pack(OverlayTexture.u(0), OverlayTexture.v(a.hurt || a.death > 0)), argb);
        pose.popPose();
    }

    /** A white thing in flight, around its own middle, dyed in the color of the weapon. */
    public static void shot(String contentId, float size, int rgb, float age, float yaw, float pitch, PoseStack pose, MultiBufferSource buffers) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        pose.mulPose(Axis.XP.rotationDegrees(-pitch));
        pose.scale(size, size, size);
        pose.translate(0, -.25, 0);
        draw(contentId, pose, buffers, 0xF000F0, age * 2.5f, 0, 0, 0, 0xFF000000 | rgb);
        if (contentId.equals("worldkeepers:shot_spark")) draw("worldkeepers:shot_core", pose, buffers, 0xF000F0, age * 2.5f, 0, 0, 0, 0xFF000000 | mix(rgb));
        pose.popPose();
    }

    /** Most of the way to white. */
    private static int mix(int rgb) {
        return 0xFFFFFF - ((0xFFFFFF - (rgb & 0xFFFFFF)) >> 1 & 0x7F7F7F);
    }

    private static void clear() {
        Decals.clear();
        Speeches.clear();
        PictureView.clear();
        Screenplay.clear();
    }

    // --- pictures for ./check shots -----------------------------------------------------------------------------------

    private static void scenes() {
        Map<String, List<MobDef>> creatures = new TreeMap<>(), people = new TreeMap<>();
        for (MobDef d : MobDef.ALL.values()) {
            (d.kind.equals("npc") ? people : creatures).computeIfAbsent(d.ns, k -> new ArrayList<>()).add(d);
            if (d.boss()) Scenes.add("boss_" + d.path, mc -> stage(mc, (level, p) -> {
                double far = Math.max(7, d.height * 1.9 + d.width);
                WkMob m = MobSystem.spawn(level, d.id, p.blockPosition().offset(0, 0, (int) far));
                p.teleportTo(level, p.getX(), p.getY() + 2.2 + d.height * .5, p.getZ(), 0, 24);
                m.begin(p);
                Sched.in(45, () -> m.perform(0, p));
            }), 45 + Math.max(4, (int) (d.phases.getFirst().attacks().isEmpty() ? 10 : d.phases.getFirst().attacks().getFirst().windup * .72)));
        }
        Scenes.add("altar", mc -> stage(mc, (level, p) -> {
            level.setDayTime(6000);
            BlockPos at = p.blockPosition().offset(0, 0, 4);
            level.setBlockAndUpdate(at, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("worldkeepers:arena_stone")).defaultBlockState());
            dev.worldkeepers.boss.Pictures.show(level, "scene", at.getBottomCenter().add(0, 1.75, 0), dev.worldkeepers.boss.Bosses.last("firstmark").summon());
        }), 50);
        creatures.forEach((ns, list) -> Scenes.add("mobs_" + ns, mc -> stage(mc, (level, p) -> lineUp(level, p, list)), 50));
        people.forEach((ns, list) -> Scenes.add("people_" + ns, mc -> stage(mc, (level, p) -> lineUp(level, p, list)), 50));
    }

    /** The things this package draws on the screen and on the ground. */
    private static void showScenes() {
        List<MobDef> plain = MobDef.ALL.values().stream().filter(d -> d.kind.equals("mob") && d.mood.equals("hostile") && d.move.equals("walk") && !d.attacks.isEmpty()).toList();
        String[] affixes = {"stormy", "stubborn", "overheated", "argumentative", "oversized", "thirsty", "loaded"};
        Scenes.add("elites", mc -> stage(mc, (level, p) -> {
            for (int i = 0; i < affixes.length; i++) {
                WkMob m = MobSystem.spawn(level, plain.get(i * 11 % plain.size()).id, p.blockPosition().offset(7 - i * 2, 0, 8 + i % 2 * 2));
                m.elite(affixes[i]);
                m.setNoAi(true);
                m.moveTo(m.getX(), m.getY(), m.getZ(), 180, 0);
                m.yBodyRot = m.yHeadRot = 180;
            }
            p.teleportTo(level, p.getX(), p.getY() + 1.5, p.getZ(), 0, 10);
            mc.execute(() -> mc.options.hideGui = false);
        }), 50);
        Scenes.add("warnings_night", mc -> stage(mc, (level, p) -> {
            level.setDayTime(18000);
            var at = p.position();
            Danger.ring(level, at.add(-7, 0, 11), 3.5, 60, 0xFF4030);
            Danger.cone(level, at.add(0, 0, 16), 180, 8, 70, 60, 0xFF9A30);
            Danger.line(level, at.add(8, 0, 4), 0, 14, 2.4, 60, 0x60B0FF);
            Danger.spots(level, List.of(at.add(-4, 0, 5), at.add(3, 0, 7), at.add(0, 0, 0)), 1.7, 60, 0x9A50FF);
            Danger.wave(level, at.add(-12, 0, 20), 9, .1, 0xFFE060);
            p.teleportTo(level, p.getX(), p.getY(), p.getZ(), 0, 16);
            mc.execute(() -> mc.options.hideGui = false);
        }), 45);
        String big = "buried_sun:sunkeeper";
        for (var what : Map.of("show_enter", 30, "show_name", 52, "show_win", 40).entrySet()) Scenes.add(what.getKey(), mc -> stage(mc, (level, p) -> {
            level.setDayTime(6000);
            p.getAbilities().flying = false;
            p.onUpdateAbilities();
            WkMob m = MobSystem.spawn(level, big, p.blockPosition().offset(0, 0, 14));
            mc.execute(() -> mc.options.hideGui = false);
            Sched.in(8, () -> {
                switch (what.getKey()) {
                    case "show_win" -> {
                        m.begin(p);
                        Fx.send(p, new Show(Show.WIN, m.getId(), "BEATEN", m.def().name, "3:41  ·  hit twice  ·  your best", 0xFFC24A, 90));
                    }
                    default -> {
                        m.begin(p);
                        Fx.send(p, new Show(what.getKey().equals("show_enter") ? Show.ENTER : Show.NAME, m.getId(), m.def().name, "", "", 0xFFC24A, 64));
                    }
                }
            });
        }), what.getValue());
    }

    private static void stage(Minecraft mc, BiConsumer<ServerLevel, ServerPlayer> build) {
        mc.options.hideGui = true;
        mc.getSingleplayerServer().execute(() -> {
            ServerPlayer p = mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();
            ServerLevel level = p.serverLevel();
            List<net.minecraft.world.entity.Entity> old = new ArrayList<>();
            level.getAllEntities().forEach(e -> {
                if (!(e instanceof ServerPlayer)) old.add(e);
            });
            old.forEach(net.minecraft.world.entity.Entity::discard);
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, 0, 0);
            p.teleportTo(level, .5, y, .5, 0, 0);
            build.accept(level, p);
        });
    }

    /** Small ones in front, big ones behind, all looking at the camera. */
    private static void lineUp(ServerLevel level, ServerPlayer p, List<MobDef> list) {
        List<MobDef> sorted = new ArrayList<>(list);
        sorted.sort(Comparator.comparingDouble(d -> d.height + d.width));
        double z = 7, deep = 0, high = 0;
        for (int i = 0; i < sorted.size(); ) {
            double room = z * 1.45, used = 0;
            int from = i;
            while (i < sorted.size() && (i == from || used + sorted.get(i).width + .9 < room)) used += sorted.get(i++).width + .9;
            double x = used / 2;
            for (int k = from; k < i; k++) {
                MobDef d = sorted.get(k);
                x -= (d.width + .9) / 2;
                WkMob m = MobSystem.spawn(level, d.id, BlockPos.containing(x, p.getY(), z));
                x -= (d.width + .9) / 2;
                if (m == null) continue;
                m.setNoAi(true);
                m.moveTo(x + (d.width + .9) / 2, p.getY() + (d.move.equals("fly") ? .8 : 0), z, 180, 0);
                m.yBodyRot = m.yHeadRot = 180;
                m.sit(0);
                deep = Math.max(deep, d.width);
                high = Math.max(high, d.height);
            }
            z += deep + 1.6 + high * .55;
        }
        p.teleportTo(level, p.getX(), p.getY() + Mth.clamp(high * .45 + 1.2, 2, 14), p.getZ() - Math.min(6, high * .3), 0, 16);
    }
}
