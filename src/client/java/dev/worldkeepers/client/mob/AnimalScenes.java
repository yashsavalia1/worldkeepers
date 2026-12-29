package dev.worldkeepers.client.mob;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.client.combat.HandScenes;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.mob.Meat;
import dev.worldkeepers.mob.MobDef;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.world.WorldSystem;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

/** Pictures for ./check shots: the animals with meat beside two of Minecraft's own, and each new one as it comes by itself in its world. */
final class AnimalScenes {
    private static final String[] NEW = {"museum:dodo", "workshop:doughling", "bone_orchard:gourd_snail", "borrowed_moon:dust_ray"};

    private AnimalScenes() {}

    static void init() {
        List<HandScenes.Shot> beside = new ArrayList<>();
        beside.add(new HandScenes.Shot(mc -> server(mc, p -> p.teleportTo(p.serverLevel(), 200.5, p.serverLevel().getMinBuildHeight() + 5, 200.5, 0, 16)), 100, ""));
        for (int row = 0; row < 2; row++) for (boolean side : new boolean[]{false, true}) {
            List<String> who = row == 0 ? List.of("minecraft:chicken", NEW[0], NEW[1]) : List.of("minecraft:turtle", NEW[2], NEW[3]);
            double[] at = row == 0 ? new double[]{1.5, 0, -1.5} : new double[]{2, .2, -1.8};
            double far = row == 0 ? 3.7 : 4.6;
            beside.add(new HandScenes.Shot(mc -> {
                view(mc, 1280, 560, 30);
                server(mc, p -> {
                    ServerLevel l = p.serverLevel();
                    l.setDayTime(5000);
                    l.setWeatherParameters(100000, 0, false, false);
                    // Somewhere on the plain flat grass where nothing was built for other pictures.
                    Vec3 o = new Vec3(200.5, l.getMinBuildHeight() + 4, 200.5);
                    p.teleportTo(l, o.x, o.y + .1, o.z, 0, 16);
                    l.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(60)).forEach(Mob::discard);
                    for (int i = 0; i < 3; i++) stand(l, who.get(i), o.add(at[i], 0, far), side ? 90 : 165);
                });
            }, 60, ""));
            beside.add(new HandScenes.Shot(mc -> mc.setScreen(null), 1, "beside_" + row + (side ? "_side" : "_front")));
        }
        HandScenes.roll("animals", beside);
        for (String id : NEW) {
            String ns = id.substring(0, id.indexOf(':'));
            HandScenes.roll("animal_in_" + ns, List.of(
                new HandScenes.Shot(mc -> {
                    view(mc, 1280, 720, 60);
                    server(mc, p -> {
                        WorldSystem.warp(p, ns);
                        p.serverLevel().setDayTime(5000);
                    });
                }, 260, ""),
                new HandScenes.Shot(mc -> server(mc, p -> outside(p, id)), 700, ""),
                new HandScenes.Shot(mc -> server(mc, p -> {
                    WkMob m = p.serverLevel().getEntitiesOfClass(WkMob.class, new AABB(p.blockPosition()).inflate(90, 200, 90), x -> x.contentId().equals(id)).stream().min(Comparator.comparingDouble(x -> x.distanceToSqr(p))).orElse(null);
                    System.out.println("HARNESS ANIMAL " + id + " around the player: " + p.serverLevel().getEntitiesOfClass(WkMob.class, new AABB(p.blockPosition()).inflate(80, 200, 80), x -> Meat.has(MobDef.of(x.contentId()))).size() + ", nearest " + m);
                    if (m == null) return;
                    p.serverLevel().getEntitiesOfClass(WkMob.class, m.getBoundingBox().inflate(14), x -> !Meat.has(MobDef.of(x.contentId()))).forEach(WkMob::discard);  // nobody in front of the camera
                    // From the front, or from the next side where nothing is in the way.
                    for (int i = 0; i < 10; i++) {
                        Vec3 from = m.position().add(m.getLookAngle().multiply(1, 0, 1).normalize().yRot(.6f + i * .63f).scale(4)).add(0, .6, 0), eye = from.add(0, p.getEyeHeight(), 0), to = m.position().add(0, .7, 0).subtract(eye);
                        if (i < 9 && p.serverLevel().clip(new ClipContext(eye, m.position().add(0, .7, 0), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, p)).getType() != HitResult.Type.MISS) continue;
                        p.teleportTo(p.serverLevel(), from.x, from.y, from.z, (float) Math.toDegrees(Math.atan2(-to.x, to.z)), (float) -Math.toDegrees(Math.atan2(to.y, to.horizontalDistance())));
                        m.setNoAi(true);
                        break;
                    }
                }), 14, "in_" + ns)));
        }
    }

    private static void view(Minecraft mc, int w, int h, int fov) {
        mc.options.hideGui = true;
        mc.options.setCameraType(CameraType.FIRST_PERSON);
        mc.options.fov().set(fov);
        mc.setScreen(null);
        if (mc.getWindow().getScreenHeight() != h) HandScenes.window(mc, w, h, 1);
    }

    private static void server(Minecraft mc, Consumer<ServerPlayer> what) {
        mc.getSingleplayerServer().execute(() -> {
            ServerPlayer p = mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            what.accept(p);
        });
    }

    private static void stand(ServerLevel l, String id, Vec3 at, float yaw) {
        Mob m = (Mob) BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse(id)).create(l);
        m.setNoAi(true);
        m.setNoGravity(true);
        m.moveTo(at.x, at.y + (id.endsWith("ray") ? .6 : 0), at.z, yaw, 0);
        m.yBodyRot = m.yHeadRot = yaw;
        l.addFreshEntity(m);
    }

    /** To the edge of the town, where animals of this kind live. */
    private static void outside(ServerPlayer p, String id) {
        ServerLevel l = Worldkeepers.level(p.server, id.substring(0, id.indexOf(':')));
        var town = WorldSystem.sites(p.server, Worldkeepers.ns(l)).stream().filter(s -> Content.flag(s.json(), "safe", false)).findFirst().orElseThrow().box();
        for (int r = Math.max(town.getXSpan(), town.getZSpan()) / 2 + 40; r < 600; r += 16) for (int k = 0; k < 16; k++) {
            int x = town.getCenter().getX() + (int) (Math.cos(k * Math.PI / 8) * r), z = town.getCenter().getZ() + (int) (Math.sin(k * Math.PI / 8) * r), y = l.getChunkSource().getGenerator().getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, l, l.getChunkSource().randomState());
            var zone = WorldSystem.zone(l, new BlockPos(x, y, z));
            if (y <= l.getMinBuildHeight() + 1 || zone == null || Content.objects(zone, "spawns").stream().noneMatch(s -> Content.str(s, "mob", "").equals(id))) continue;
            p.teleportTo(l, x + .5, y + 6, z + .5, 0, 20);
            return;
        }
    }
}
