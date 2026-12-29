package dev.worldkeepers.client.mob;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.mob.MobDef;
import dev.worldkeepers.mob.WkMob.State;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.function.Predicate;

/** One body from content, built once per creature and posed anew for everyone who wears it. Pixels, y down like every vanilla model. */
final class WkModel {
    private static final Map<String, WkModel> CACHE = new HashMap<>();

    /** Everything the pose depends on. */
    static final class Anim {
        float soft = 1, age, limb, amount, headYaw, headPitch, act, squash, roll, speed, rise, stateAge = 99, death;
        int pose, windup, active, seed;
        boolean ground = true, water, rides, hurt;
        String move = "walk";
        State state = State.NORMAL;
        Predicate<String> extras = s -> false;
        /** Parts a script holds, in degrees. */
        Map<String, float[]> held = Map.of();
    }

    private static final class Part {
        ModelPart model;
        Part parent;
        String name, role, extra;
        float x, y, z, rx, ry, rz;
        /** Longest reach from the joint down and to the side. */
        float down, wide;
        /** +1 on the creature's left. */
        int side, row, depth, axis;
        /** Closed eyes, only there for a moment. */
        boolean blink;
        float phase;
    }

    private final MobDef def;
    private final List<Part> parts = new ArrayList<>();
    private final List<ModelPart> roots = new ArrayList<>();
    private final ResourceLocation texture;
    private final @Nullable ResourceLocation glow;
    private float leg = 0;
    private int legs, arms, jaws;
    private final float height;
    /** A body called waddle rocks from foot to foot, a head called tuck goes into the shell behind it. */
    private boolean waddles, tucks;

    // Set by pose(), used by draw(): how the whole body stands.
    private float pitch, yaw, tilt, lift, forward, tall = 1, broad = 1;

    static WkModel of(MobDef def) {
        return CACHE.computeIfAbsent(def.id, k -> new WkModel(def));
    }

    static void clear() {
        CACHE.clear();
    }

    private WkModel(MobDef def) {
        this.def = def;
        height = def.height / def.size * 16;
        texture = ResourceLocation.fromNamespaceAndPath(def.ns, "textures/entity/" + def.path + ".png");
        JsonArray body = Content.list(def.json, def.json.has("body") ? "body" : "look"), tex = Content.list(def.json, "tex");
        int w = tex.size() == 2 ? tex.get(0).getAsInt() : 64, h = tex.size() == 2 ? tex.get(1).getAsInt() : 64;
        Map<String, JsonObject> json = new LinkedHashMap<>();
        body.forEach(e -> json.put(Content.str(e.getAsJsonObject(), "name", "part" + json.size()), e.getAsJsonObject()));
        boolean[] glows = {false};
        json.keySet().stream().filter(n -> !json.containsKey(Content.str(json.get(n), "parent", ""))).forEach(n -> roots.add(build(n, json, null, w, h, glows).model));
        glow = glows[0] ? ResourceLocation.fromNamespaceAndPath(def.ns, "textures/entity/" + def.path + "_glow.png") : null;
        rows("leg");
        rows("arm");
        for (Part p : parts) {
            if (p.role.equals("leg") && !under(p, "leg")) {
                legs++;
                leg = Math.max(leg, p.down);
            }
            if (p.role.equals("arm") && !under(p, "arm")) arms++;
            if (p.role.equals("jaw")) jaws++;
            waddles |= p.name.startsWith("waddle");
            tucks |= p.name.startsWith("tuck");
        }
    }

    private static boolean under(Part p, String role) {
        return p.parent != null && p.parent.role.equals(role);
    }

    private static float f(JsonArray a, int i) {
        return a.size() > i ? a.get(i).getAsFloat() : 0;
    }

    private Part build(String name, Map<String, JsonObject> json, @Nullable Part parent, int texW, int texH, boolean[] glows) {
        JsonObject j = json.get(name);
        Part p = new Part();
        parts.add(p);
        p.name = name;
        p.parent = parent;
        String role = Content.str(j, "role", "");
        p.blink = name.startsWith("blink");
        p.extra = role.startsWith("extra:") ? role.substring(6) : null;
        p.role = p.extra != null ? "" : role;
        JsonArray at = Content.list(j, "at"), rot = Content.list(j, "rot");
        float ax = f(at, 0), ay = f(at, 1), az = f(at, 2);
        JsonArray from = parent == null ? new JsonArray() : Content.list(json.get(parent.name), "at");
        p.x = ax - f(from, 0);
        p.y = f(from, 1) - ay;
        p.z = az - f(from, 2);
        p.rx = -f(rot, 0) * Mth.DEG_TO_RAD;
        p.ry = f(rot, 1) * Mth.DEG_TO_RAD;
        p.rz = -f(rot, 2) * Mth.DEG_TO_RAD;
        p.side = name.matches(".*(_|\\d)l$|.*_[fb]l$") ? 1 : name.matches(".*(_|\\d)r$|.*_[fb]r$") ? -1 : ax > .4f ? 1 : ax < -.4f ? -1 : 0;
        for (Part q = parent; q != null; q = q.parent) if (q.role.equals(p.role)) p.depth++;
        p.phase = az;
        List<ModelPart.Cube> cubes = new ArrayList<>();
        float x0 = 99, x1 = -99, y0 = 99, y1 = -99, z0 = 99, z1 = -99;
        for (JsonObject b : Content.objects(j, "boxes")) {
            JsonArray o = Content.list(b, "o"), s = Content.list(b, "s"), uv = Content.list(b, "uv");
            float ox = f(o, 0), oy = f(o, 1), oz = f(o, 2), sx = f(s, 0), sy = f(s, 1), sz = f(s, 2);
            if (Content.flag(b, "glow", false)) glows[0] = true;
            cubes.add(new ModelPart.Cube((int) f(uv, 0), (int) f(uv, 1), ox, -oy - sy, oz, sx, sy, sz, 0, 0, 0, false, texW, texH, EnumSet.allOf(Direction.class)));
            x0 = Math.min(x0, ox);
            x1 = Math.max(x1, ox + sx);
            y0 = Math.min(y0, oy);
            y1 = Math.max(y1, oy + sy);
            z0 = Math.min(z0, oz);
            z1 = Math.max(z1, oz + sz);
        }
        p.down = Math.max(0, -y0);
        p.wide = Math.max(Math.abs(x0), Math.abs(x1));
        if (cubes.isEmpty()) p.down = p.wide = 0;
        // A wheel turns around its thin side.
        float dx = x1 - x0, dy = y1 - y0, dz = z1 - z0;
        p.axis = dx <= dy && dx <= dz ? 0 : dz <= dy ? 2 : 1;
        Map<String, ModelPart> children = new LinkedHashMap<>();
        for (var e : json.entrySet()) if (Content.str(e.getValue(), "parent", "").equals(name)) children.put(e.getKey(), build(e.getKey(), json, p, texW, texH, glows).model);
        p.model = new ModelPart(cubes, children);
        return p;
    }

    /** Sorts legs or arms from front to back, so that neighbours never step together. */
    private void rows(String role) {
        List<Part> all = parts.stream().filter(p -> p.role.equals(role) && !under(p, role)).sorted(Comparator.comparingDouble(p -> p.phase)).toList();
        int row = -1;
        float last = -999;
        for (Part p : all) {
            if (p.phase - last > 1.5f) {
                row++;
                last = p.phase;
            }
            p.row = row;
        }
        for (Part p : all) p.phase = ((p.row + (p.side > 0 ? 1 : 0)) % 2) * Mth.PI;
        for (Part p : parts) if (under(p, role)) p.phase = p.parent.phase;
    }

    // --- posing -------------------------------------------------------------------------------------------------------

    private static float ease(float t) {
        t = Mth.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    void pose(Anim a) {
        pitch = yaw = tilt = lift = forward = 0;
        tall = broad = 1;
        float blend = Math.min(1, a.stateAge / 7), age = a.age + a.seed % 97 * 3.1f, amt = Math.min(1.1f, a.amount);
        if (a.state == State.FREEZE) {
            age = a.seed;
            amt = 0;
        }
        boolean puppet = !a.held.isEmpty();
        if (puppet || a.rides) amt = 0;
        float legBlocks = Math.max(.08f, leg * def.size / 16), step = a.limb * .6662f * Mth.clamp(.75f / legBlocks, .35f, 2.2f);

        // Anticipation grows slowly, the strike snaps, then everything swings back.
        float wind = 0, hit = 0, sinceHit = a.act - a.windup;
        if (a.pose > 0 && sinceHit < a.active + 12) {
            wind = sinceHit < 0 ? ease(a.act / (a.windup * .75f)) : Math.max(0, 1 - sinceHit / 2.5f);
            hit = sinceHit < 0 ? 0 : sinceHit < a.active + 3 ? ease(sinceHit / 2.5f) : 1 - ease((sinceHit - a.active - 3) / 9);
        }
        float shiver = wind > .8f && sinceHit < 0 ? Mth.sin(a.age * 2.6f) * .035f : 0;
        float armX = 0, armZ = 0, headX = 0, jaw = Math.max(0, Mth.sin(age * .045f) - .93f) * 3, point = 0;
        switch (a.pose) {
            case 1 -> {
                armX = -2.5f * wind + .35f * hit;
                pitch = (arms > 0 ? -.14f : -.32f) * wind + .32f * hit;
                headX = -.35f * wind + .25f * hit;
                if (arms == 0) lift = leg * .12f * wind;
                forward = -3 * hit;
            }
            case 2 -> {
                pitch = -.24f * wind + .4f * hit;
                forward = 2.5f * wind - 6 * hit;
                headX = -.2f * wind - .15f * hit;
                armX = .7f * wind - 1.5f * hit;
            }
            case 3 -> {
                yaw = -.9f * wind;
                if (sinceHit >= 0 && sinceHit < Math.max(8, a.active)) yaw += a.active > 8 ? sinceHit * .8f : ease(sinceHit / 8) * Mth.TWO_PI;
                armZ = 1.35f * Math.max(wind * .6f, hit);
                tall = 1 - .08f * wind;
            }
            case 4 -> {
                tall = 1 - .3f * wind + .16f * hit;
                broad = 1 + .15f * wind - .07f * hit;
                armX = .5f * wind - 1.1f * hit;
                headX = .25f * wind - .3f * hit;
            }
            case 5 -> {
                point = Math.max(wind, hit);
                pitch = -.06f * wind - .1f * hit;
                headX = -.1f * wind + .1f * hit;
            }
            case 6 -> {
                pitch = .2f * wind - .2f * hit;
                headX = .4f * wind - .65f * hit;
                armZ = 1.1f * hit;
                armX = -.4f * hit;
                tall = 1 - .12f * wind + .06f * hit;
                shiver += hit * Mth.sin(a.age * 2.9f) * .045f;
                jaw = Math.max(jaw, .95f * hit);
            }
            default -> {}
        }
        if (a.pose > 0 && a.pose < 6) jaw = Math.max(jaw, .75f * wind);
        tilt += shiver;

        // The way it moves.
        switch (a.move) {
            case "float" -> {
                lift += 1.6f + Mth.sin(age * .09f) * 1.6f;
                pitch += Mth.clamp(a.speed * .9f, 0, .3f);
            }
            case "fly" -> {
                pitch += Mth.clamp(a.speed * 1.1f, 0, .45f) - Mth.clamp(a.rise, -.3f, .3f) * .8f;
                lift += Mth.sin(age * .12f) * .8f;
            }
            case "swim" -> {
                if (a.water) {
                    yaw += Mth.sin(age * .35f) * (.05f + .12f * Math.min(1, a.speed * 4));
                    pitch -= Mth.clamp(a.rise * 1.6f, -.6f, .6f);
                } else tilt += 1.45f;
            }
            case "hop" -> {
                float s = a.ground ? 0 : Mth.clamp(a.rise * .7f, -.18f, .28f);
                tall += Math.abs(s);
                broad -= Math.abs(s) * .5f;
            }
            default -> {
                lift += Math.abs(Mth.sin(step)) * amt * Math.min(1.4f, leg * .1f);
                tilt += Mth.sin(step) * amt * (waddles ? .2f : .045f);
            }
        }
        // Hands on the reins.
        if (a.rides && a.pose == 0) armX -= .75f;
        tall += a.squash;
        broad -= a.squash * .55f;

        // What state it is in.
        float legFold = 0, headDrop = 0, limp = 0;
        boolean biped = legs <= 2;
        switch (a.state) {
            case SLEEP -> {
                headDrop = .55f;
                legFold = biped || amt > .05f ? 0 : 1;
                armX += .12f;
                tall += Mth.sin(a.age * .05f) * .018f;
            }
            case SIT -> {
                legFold = 1;
                headDrop = .2f;
                armX -= biped ? .5f : 0;
            }
            case STUN -> {
                limp = 1;
                tilt += Mth.sin(a.age * .3f) * .13f * blend;
                pitch += Mth.cos(a.age * .24f) * .08f * blend;
                headDrop = .35f;
            }
            case DOWN -> {
                float up = 1 - blend * .72f + (a.stateAge > 70 ? Mth.sin(a.age * 2) * .05f : 0);
                tall *= up;
                broad *= 1 + blend * .25f;
                headDrop = .7f;
            }
            case HIDE -> {
                if (tucks) break;
                tall *= 1 - .45f * blend;
                broad *= 1 + .08f * blend;
                headDrop = .4f;
            }
            case GUARD -> {
                tall *= 1 - .1f * blend;
                armX -= 1.35f * blend;
                pitch += .1f * blend;
            }
            case OPEN -> {
                jaw = 1.3f * blend;
                pitch -= .16f * blend;
                limp = 1;
            }
            default -> {}
        }
        legFold *= blend;
        if (legFold > 0) lift -= leg * (biped ? .5f : .68f) * legFold;
        if (a.death > 0) {
            float d = Math.min(1, a.death);
            if (def.boss()) {
                tilt += Mth.sin(a.age * 2.4f) * .05f * (1 - d);
                pitch += .5f * ease(d * 1.3f);
                tall *= 1 - .75f * ease((d - .55f) / .45f);
                headDrop = .8f;
            } else {
                tilt += Mth.HALF_PI * (float) Math.sqrt(Math.min(1, d * 1.5f));
                float gone = 1 - ease((d - .75f) / .25f);
                tall *= gone;
                broad *= gone;
            }
            limp = 1;
        }

        pitch *= a.soft;
        if (puppet) pitch = yaw = tilt = lift = forward = 0;

        boolean shut = a.hurt || a.death > 0 || a.state == State.SLEEP || age % 83 < 4 || age % 249 > 238 && age % 249 < 242;
        int n = 0;
        for (Part p : parts) {
            n++;
            ModelPart m = p.model;
            m.setPos(p.x, p.y, p.z);
            m.setRotation(p.rx, p.ry, p.rz);
            m.xScale = m.yScale = m.zScale = 1;
            m.visible = p.blink ? shut : p.extra == null || a.extras.test(p.extra);
            if (a.state == State.HIDE && p.name.startsWith("tuck")) m.z += 8 * blend;
            float[] turn = a.held.get(p.name);
            if (turn != null) {
                m.setRotation(p.rx - turn[0] * Mth.DEG_TO_RAD, p.ry + turn[1] * Mth.DEG_TO_RAD, p.rz - turn[2] * Mth.DEG_TO_RAD);
                continue;
            }
            int side = p.side == 0 ? 1 : p.side;
            switch (puppet && p.role.matches("head|leg|arm|ear|wing") ? "" : p.role) {
                case "body" -> {
                    float breath = Mth.sin(age * .075f) * .014f;
                    m.xScale = m.zScale = 1 + breath;
                    m.yScale = 1 + breath * .5f;
                }
                case "head" -> {
                    if (p.depth > 0) break;
                    m.yRot += a.headYaw * Mth.DEG_TO_RAD * (1 - blend * headDrop);
                    m.xRot += a.headPitch * Mth.DEG_TO_RAD * (1 - blend * headDrop) + headX + headDrop * blend + Mth.sin(age * .06f) * .03f;
                    m.zRot += pulse(age, 230) * .22f + limp * Mth.sin(a.age * .35f) * .2f;
                    if (jaws == 0 && jaw > .3f) m.y -= jaw * .6f;
                }
                case "jaw" -> m.xRot += jaw * .8f;
                case "leg" -> {
                    if (a.rides && legs <= 2 && p.depth == 0) {
                        // Down both sides of the back, knees forward.
                        m.x += side * 2.4f;
                        m.xRot -= .75f;
                        m.zRot -= side * .2f;
                        break;
                    }
                    float s = Mth.cos(step + p.phase), up = Math.max(0, Mth.sin(step + p.phase));
                    if (under(p, "leg")) {
                        m.xRot += up * .75f * amt + legFold * .9f;
                        break;
                    }
                    if (p.wide >= p.down * .9f && p.wide > 2.5f) {
                        m.yRot += s * .5f * amt;
                        m.zRot -= side * (up * .45f * amt - legFold * .3f);
                        break;
                    }
                    boolean front = p.row * 2 < Math.max(1, legs / 2);
                    float air = a.ground || a.water || !a.move.equals("walk") ? 0 : 1;
                    if (a.move.equals("fly") || a.move.equals("float")) m.xRot += .45f + Mth.sin(age * .1f + n) * .06f;
                    else m.xRot += s * 1.15f * amt * (1 - legFold) + air * (front ? -.4f : .5f);
                    m.y -= up * amt * Math.min(1.6f, p.down * .14f);
                    if (legFold > 0) m.xRot += legFold * (biped ? a.state == State.SIT ? -1.45f : side > 0 ? -1.35f : 1.05f : front ? -1.3f : 1.3f);
                }
                case "arm" -> {
                    if (under(p, "arm")) {
                        m.xRot -= .15f + .35f * wind;
                        break;
                    }
                    float mine = point > 0 && side < 0 || arms == 1 ? 1 : 0;
                    m.xRot += -Mth.cos(step + p.phase) * amt * .8f * (1 - Math.max(wind, hit)) + Mth.sin(age * .067f + p.row) * .05f + armX * (1 - p.row * .15f);
                    m.zRot += side * -(armZ + .04f + (Mth.cos(age * .09f + p.row) + 1) * .03f) + shiver;
                    if (point > 0 && mine > 0) m.xRot = Mth.lerp(point, m.xRot, -1.5f - hit * .25f + shiver + a.headPitch * Mth.DEG_TO_RAD);
                    if (a.state == State.GUARD) m.yRot += side * -.6f * blend;
                }
                case "wing" -> {
                    boolean hangs = p.down > p.wide, flies = !a.ground || a.move.equals("fly") || a.move.equals("float");
                    float span = Math.max(p.wide, p.down) * def.size / 16, beat = p.name.startsWith("slow") ? .13f : Mth.clamp(.5f / Math.max(.1f, span), .22f, 2f), flap = Mth.sin(age * beat - p.depth * .7f);
                    float raise = flies && a.state != State.SLEEP ? hangs ? 1.35f + flap * .65f : flap * (p.depth > 0 ? .35f : .6f) : hangs ? .05f + pulse(age, 160) * .5f : .12f + pulse(age, 120) * .3f;
                    m.zRot -= side * (raise + armZ * .5f + wind * .35f - hit * .5f);
                }
                case "tail" -> {
                    float wag = a.move.equals("swim") && a.water ? .34f : .15f + amt * .12f;
                    m.yRot += Mth.sin(age * (a.move.equals("swim") ? .35f : .11f) - p.depth * .7f) * wag + shiver * 3;
                    m.xRot += Mth.sin(age * .07f - p.depth * .5f) * .06f + (wind * .35f - hit * .3f);
                }
                case "spin" -> {
                    float t = age * .13f + a.limb * .35f + (hit > 0 ? a.act * .5f : wind * a.act * .12f);
                    if (p.axis == 0) m.xRot += t;
                    else if (p.axis == 1) m.yRot += t;
                    else m.zRot += t;
                }
                case "bob" -> m.y += Mth.sin(age * .1f + n) * (a.move.equals("hop") ? .2f : .7f);
                case "sway" -> {
                    m.zRot += Mth.sin(age * .055f + n * .8f) * (.07f + amt * .08f);
                    m.xRot += Mth.cos(age * .045f + n * .8f) * .05f + amt * .16f;
                }
                case "ear" -> {
                    m.zRot += side * (pulse(age + n * 31, 140) * .5f + amt * .06f);
                    m.xRot += Mth.sin(step * 2) * amt * .12f + wind * .5f;
                }
                default -> {}
            }
            if (a.state == State.DOWN) {
                m.zRot += Mth.sin(n * 37.7f) * .6f * blend;
                m.xRot += Mth.cos(n * 21.3f) * .5f * blend;
            }
        }
    }

    /** A short twitch once in a while: 0 most of the time, up to 1. */
    private static float pulse(float age, float every) {
        float t = age % every;
        return t < 12 ? Mth.sin(t / 12 * Mth.PI) : 0;
    }

    // --- drawing ------------------------------------------------------------------------------------------------------

    /** The pose stack stands at the feet, turned so that -z is the front, in blocks. */
    void enter(PoseStack pose, Anim a, float scale) {
        pose.scale(-scale / 16, -scale / 16, scale / 16);
        pose.translate(0, -lift, forward);
        pose.scale(broad, tall, broad);
        float turn = a.move.equals("roll") ? a.roll : 0;
        // Rolling, dying and flying bodies turn around their middle, everybody else around the feet.
        boolean middle = turn != 0 || a.move.equals("fly") || a.move.equals("float") || a.move.equals("swim");
        float c = middle ? height / 2 : 0;
        pose.translate(0, -c, 0);
        if (a.death > 0 && !def.boss()) pose.translate(0, -def.width / def.size * 5 * Math.min(1, a.death * 2), 0);
        pose.mulPose(Axis.YP.rotation(yaw));
        pose.mulPose(Axis.XP.rotation(pitch + turn));
        pose.mulPose(Axis.ZP.rotation(tilt));
        pose.translate(0, c, 0);
        // ModelPart divides pixels by 16 itself.
        pose.scale(16, 16, 16);
    }

    void draw(PoseStack pose, MultiBufferSource buffers, int light, int overlay, int argb) {
        RenderType type = argb >>> 24 == 255 ? RenderType.entityCutoutNoCull(texture) : RenderType.entityTranslucent(texture);
        var vc = buffers.getBuffer(type);
        roots.forEach(r -> r.render(pose, vc, light, overlay, argb));
        if (glow == null || argb >>> 24 < 60) return;
        var shine = buffers.getBuffer(RenderType.entityTranslucentEmissive(glow));
        roots.forEach(r -> r.render(pose, shine, 0xF000F0, overlay, argb));
    }

    /** The body once more as light around itself. */
    void shell(PoseStack pose, MultiBufferSource buffers, int argb) {
        var shine = buffers.getBuffer(RenderType.entityTranslucentEmissive(texture));
        roots.forEach(r -> r.render(pose, shine, 0xF000F0, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, argb));
    }

    /** Moves the pose stack into the hand that holds things, or the mouth without one. False when there is neither. */
    boolean hand(PoseStack pose) {
        Part best = null;
        for (Part p : parts) {
            if (p.role.equals("arm") && (best == null || !best.role.equals("arm") || p.side < best.side)) best = p;
            if (p.role.equals("head") && best == null) best = p;
        }
        if (best == null) return false;
        Deque<Part> chain = new ArrayDeque<>();
        for (Part p = best; p != null; p = p.parent) chain.push(p);
        chain.forEach(p -> p.model.translateAndRotate(pose));
        if (best.role.equals("arm")) {
            pose.mulPose(Axis.XP.rotationDegrees(-90));
            pose.mulPose(Axis.YP.rotationDegrees(180));
            pose.translate(1 / 16f, .125, -(Math.max(3, best.down) - 2) / 16);
        } else pose.translate(0, 0, -.5);
        return true;
    }
}
