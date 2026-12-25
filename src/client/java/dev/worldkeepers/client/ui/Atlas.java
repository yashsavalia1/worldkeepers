package dev.worldkeepers.client.ui;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.NativeImage;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.client.world.Skyline;
import dev.worldkeepers.combat.Forge;
import dev.worldkeepers.combat.Sets;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Design;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.world.WorldSystem.Far;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL30;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.zip.InflaterInputStream;

/** What the crafted map of a world knows: every place around, what each one is good for, and the land as a drawing in ink. */
final class Atlas {
    /** id: of the plan, "fort". key: the name of this one for saves. */
    private record Place(String id, String key, int x, int y, int z) {}

    /** ore: the block. item: what one gets out of it, "" when the plan does not name it. */
    private record Field(String ore, String item, int x, int y, int z) {}

    private static final class Sheet {
        final Map<String, Place> places = new LinkedHashMap<>();
        final Map<String, Field> fields = new LinkedHashMap<>();
        final Set<String> cleared = new HashSet<>();
        JsonArray roads = new JsonArray(), portals = new JsonArray();
        Far cave;
    }

    /** By world, as long as one plays. */
    private static final Map<String, Sheet> SHEETS = new HashMap<>();

    private Atlas() {}

    static void receive(JsonObject o) {
        String ns = Content.str(o, "ns", "");
        if (ns.isEmpty()) return;
        Sheet s = SHEETS.computeIfAbsent(ns, k -> new Sheet());
        for (JsonElement e : Content.list(o, "places")) {
            JsonArray a = e.getAsJsonArray();
            Place p = new Place(a.get(0).getAsString(), a.get(4).getAsString(), a.get(1).getAsInt(), a.get(2).getAsInt(), a.get(3).getAsInt());
            s.places.put(p.key, p);
        }
        for (JsonElement e : Content.list(o, "fields")) {
            JsonArray a = e.getAsJsonArray();
            Field f = new Field(a.get(0).getAsString(), item(ns, a.get(0).getAsString()), a.get(1).getAsInt(), a.get(2).getAsInt(), a.get(3).getAsInt());
            s.fields.put(f.x + "," + f.z, f);
        }
        s.roads = Content.list(o, "roads");
        s.portals = Content.list(o, "portals");
        s.cave = cave(ns, Content.str(o, "land", ""));
        DRAWN.clear();
        listedAt = 0;
        MapStore.recount();
    }

    static void cleared(JsonObject world) {
        Sheet s = SHEETS.get(Content.str(world, "ns", ""));
        if (s == null || !world.has("cleared")) return;
        s.cleared.clear();
        s.cleared.addAll(Content.strings(world, "cleared"));
    }

    static void forget() {
        SHEETS.clear();
        PICTURES.values().forEach(Picture::close);
        PICTURES.clear();
        DRAWN.clear();
    }

    /** For pictures: how long one list takes. */
    static void receiveAgain() {
        listedAt = 0;
        lands("firstmark");
    }

    static boolean has(String ns) {
        return SHEETS.containsKey(ns);
    }

    /** What an ore of a world gives, by its name in the plan. */
    private static String item(String ns, String ore) {
        String stem = ore.substring(ore.indexOf(':') + 1).replaceFirst("^raw_", "").replaceFirst("_ore$", "");
        for (JsonObject raw : Content.objects(Design.world(ns), "raws")) if (Content.str(raw, "id", "").contains(stem)) return Content.str(raw, "id", "");
        return "";
    }

    private static JsonObject plan(String ns, String id) {
        for (JsonObject p : Content.objects(Design.world(ns), "places")) if (Content.str(p, "id", "").equals(id)) return p;
        return new JsonObject();
    }

    private static List<MapStore.Land> listed = List.of();
    private static String listedNs = "";
    private static long listedAt;

    /** Once a second is enough for what one carries. */
    static List<MapStore.Land> lands(String ns) {
        long now = System.currentTimeMillis();
        if (ns.equals(listedNs) && now - listedAt < 1000) return listed;
        listedNs = ns;
        listedAt = now;
        return listed = list(ns);
    }

    /** What to say about a building of a world that is a place of the plan. */
    static List<String> note(String ns, String id, boolean done) {
        JsonObject plan = plan(ns, id);
        return !has(ns) || plan.size() == 0 || Content.str(plan, "kind", "").equals("town") ? List.of() : note(ns, plan, needs(ns), done);
    }

    static String icon(String ns, JsonObject site) {
        String id = Content.str(site, "id", "");
        JsonObject plan = plan(ns, id.substring(id.indexOf(':') + 1));
        return plan.size() == 0 ? Content.str(site, "icon", "tower") : MapStore.icon(plan);
    }

    private static List<MapStore.Land> list(String ns) {
        List<MapStore.Land> out = new ArrayList<>();
        Sheet s = SHEETS.get(ns);
        if (s == null) return out;
        Set<String> need = needs(ns);
        for (Place p : s.places.values()) {
            JsonObject plan = plan(ns, p.id);
            String kind = Content.str(plan, "kind", "");
            boolean done = s.cleared.contains(p.key) || kind.equals("boss") && WorldPage.wins(ns, p.id) > 0;
            out.add(new MapStore.Land("world:" + ns + "/" + p.id + "@" + p.x + "," + p.z, MapStore.icon(plan), kind.equals("boss") ? 18 : kind.equals("dungeon") ? 15 : 11, Content.str(plan, "name", p.id), UiClient.side(ns, p.x), p.y, p.z, done, false, note(ns, plan, need, done)));
        }
        for (Field f : s.fields.values()) {
            String name = f.item.isEmpty() ? BuiltInRegistries.BLOCK.get(ResourceLocation.parse(f.ore)).getName().getString() : Pages.name(f.item).replaceFirst("^Raw ", "");
            out.add(new MapStore.Land("field:" + ns + "@" + f.x + "," + f.z, "stone", 10, name + " Rocks", UiClient.side(ns, f.x), f.y, f.z, false, false, List.of(need.contains(f.item) ? "You need this for your next upgrade." : "Rocks with ore, out in the open.")));
        }
        return out;
    }

    /** Where the plan wants a portal. Lit ones are known anyway. */
    static List<MapStore.Land> portals(String ns) {
        List<MapStore.Land> out = new ArrayList<>();
        Sheet s = SHEETS.get(ns);
        if (s != null) for (JsonElement e : s.portals) {
            JsonArray a = e.getAsJsonArray();
            int x = a.get(1).getAsInt(), z = a.get(3).getAsInt();
            out.add(new MapStore.Land("gate:" + ns + "@" + x + "," + z, "gate", 15, a.get(0).getAsString(), UiClient.side(ns, x), a.get(2).getAsInt(), z, false, true, List.of("Not lit yet. This is a good spot to build it. The journal shows how, on the page Portals.")));
        }
        return out;
    }

    /** Why one should go there, or what one should have first. */
    private static List<String> note(String ns, JsonObject plan, Set<String> need, boolean done) {
        List<String> out = new ArrayList<>();
        String kind = Content.str(plan, "kind", ""), id = Content.str(plan, "id", "");
        int level = Content.integer(plan, "level", 0);
        if (done) out.add(kind.equals("small") ? "You took everything here." : kind.equals("boss") ? "You beat this boss." : "You cleared this one.");
        if (level > 0 && !kind.equals("small")) out.add("Good with your set at level " + level + ". Yours: weapon " + own(ns, "weapon") + ", armor " + own(ns, "armor") + ".");
        else if (kind.equals("small")) out.add(Content.str(plan, "inside", ""));
        for (String key : Content.strings(plan, "need")) if (key.contains(":")) out.add((kind.equals("boss") ? "You call the boss with this: " : "You need this to get in: ") + Pages.name(key) + (Pages.have(key) > 0 ? ". You have it." : ". You don't have it yet."));
        List<String> here = gives(ns, id).stream().filter(need::contains).map(Pages::name).toList();
        if (!here.isEmpty()) out.add("For your next upgrade: " + String.join(", ", here) + ".");
        return out;
    }

    private static String own(String ns, String track) {
        int n = Sets.level(Keeper.local, ns, track);
        return n == 0 ? "none" : "" + n;
    }

    // ---------------------------------------------------------------- the next upgrade

    private static final Map<String, Set<String>> GIVES = new HashMap<>();

    /** What lies in a place, or falls from whoever lives there. */
    private static Set<String> gives(String ns, String id) {
        return GIVES.computeIfAbsent(ns + "/" + id, k -> {
            Set<String> out = new LinkedHashSet<>();
            for (JsonObject raw : Content.objects(Design.world(ns), "raws")) if (Content.str(raw, "where", "").equals(id)) out.add(Content.str(raw, "id", ""));
            JsonArray piles = Content.list(Content.obj(Design.section("spoils"), ns), id);
            if (!piles.isEmpty()) out.addAll(piles.get(0).getAsJsonObject().keySet());
            return out;
        });
    }

    /** What is still missing for a thing: first what goes into it, then what goes into that, down to what one gathers. */
    private static List<Set<String>> wants(String item) {
        List<Set<String>> out = new ArrayList<>();
        Set<String> seen = new HashSet<>(Set.of(item));
        Map<String, Integer> now = Map.of(item, 1);
        while (out.size() < 4) {
            Map<String, Integer> next = new LinkedHashMap<>();
            now.forEach((i, n) -> Pages.parts(i).forEach(c -> next.merge(c.item(), c.need() * n, Integer::sum)));
            next.replaceAll((i, n) -> n - Pages.have(i));
            next.entrySet().removeIf(e -> e.getValue() <= 0 || !seen.add(e.getKey()));
            if (next.isEmpty()) break;
            out.add(next.keySet());
            now = next;
        }
        return out;
    }

    /** weapon, armor and tools, the one that lies behind first. Without those that are finished. */
    private static List<String> tracks(String ns) {
        int weapon = Sets.level(Keeper.local, ns, "weapon"), armor = Sets.level(Keeper.local, ns, "armor");
        return (armor < weapon ? List.of("armor", "weapon", "tools") : List.of("weapon", "armor", "tools")).stream().filter(t -> !QuestPage.next(ns, t).isEmpty()).toList();
    }

    private static Set<String> needs(String ns) {
        Set<String> out = new HashSet<>();
        for (String track : tracks(ns)) if (Pages.have(QuestPage.next(ns, track)) == 0) wants(QuestPage.next(ns, track)).forEach(out::addAll);
        return out;
    }

    /** What to say about it, and where to go. to is null when no place on the map has it. */
    record Tip(String text, MapStore.Goal to) {}

    static Tip next(String ns) {
        Minecraft mc = Minecraft.getInstance();
        Sheet s = SHEETS.get(ns);
        List<String> tracks = tracks(ns);
        if (s == null || mc.player == null || tracks.isEmpty()) return new Tip("You have every upgrade of this world.", null);
        Tip first = null;
        for (String track : tracks) {
            String next = QuestPage.next(ns, track), name = Pages.name(next);
            if (Pages.have(next) > 0) {
                if (first == null) first = new Tip("You carry this: " + name + ". Take it to a forge.", null);
                continue;
            }
            List<Set<String>> need = wants(next);
            if (need.isEmpty()) {
                if (first == null) first = new Tip("You have everything for this: " + name + ". Craft it.", null);
                continue;
            }
            for (Set<String> look : need) {
                List<MapStore.Goal> all = new ArrayList<>();
                Map<String, String> why = new HashMap<>();
                for (Place p : s.places.values()) {
                    String item = gives(ns, p.id).stream().filter(look::contains).findFirst().orElse("");
                    if (item.isEmpty() || s.cleared.contains(p.key)) continue;
                    JsonObject plan = plan(ns, p.id);
                    MapStore.Goal g = new MapStore.Goal("world:" + ns + "/" + p.id + "@" + p.x + "," + p.z, Content.str(plan, "name", p.id), ns, p.x, p.y, p.z, MapStore.icon(plan), 0);
                    all.add(g);
                    why.put(g.key(), item);
                }
                for (Field f : s.fields.values()) if (look.contains(f.item)) {
                    MapStore.Goal g = new MapStore.Goal("field:" + ns + "@" + f.x + "," + f.z, Pages.name(f.item).replaceFirst("^Raw ", "") + " Rocks", ns, f.x, f.y, f.z, "stone", 0);
                    all.add(g);
                    why.put(g.key(), f.item);
                }
                MapStore.Goal best = all.stream().min(Comparator.comparingDouble(g -> Math.hypot(UiClient.side(ns, g.x()) - mc.player.getX(), g.z() - mc.player.getZ()))).orElse(null);
                if (best == null) continue;
                String text = name + ": get " + Pages.name(why.get(best.key())) + " here.";
                // What stands there may have a sign of its own already.
                for (MapStore.Land l : MapStore.lands(ns)) if (Math.hypot(l.x() - UiClient.side(ns, best.x()), l.z() - best.z()) < 40 && l.key().matches("(world|site|field):.*")) return new Tip(text, new MapStore.Goal(l.key(), l.name(), ns, best.x(), best.y(), best.z(), l.icon(), 0));
                return new Tip(text, best);
            }
            String item = need.getFirst().iterator().next();
            if (first == null) first = new Tip(name + ": you need " + Pages.name(item) + ". " + Pages.where(item), null);
        }
        return first;
    }

    // ---------------------------------------------------------------- the drawing

    private static final int INK = 0x4A3B2C, WATER = 0x3E6E94;

    private record Picture(DynamicTexture texture, ResourceLocation id, int x0, int z0, int blocks) {
        void close() {
            Minecraft.getInstance().getTextureManager().release(id);
        }
    }

    private static final Map<Far, Picture> PICTURES = new HashMap<>();
    /** Begun already. */
    private static final Set<Far> DRAWN = new HashSet<>();

    private static Far cave(String ns, String packed) {
        if (packed.isEmpty()) return null;
        try (DataInputStream in = new DataInputStream(new InflaterInputStream(new ByteArrayInputStream(Base64.getDecoder().decode(packed))))) {
            int x0 = in.readInt(), z0 = in.readInt(), n = in.readInt();
            if (n < 2 || n > 400) return null;
            short[] y = new short[n * n];
            for (int i = 0; i < y.length; i++) y[i] = in.readShort();
            return new Far(ns, List.of(), x0, z0, n, y, in.readNBytes(n * n));
        } catch (IOException | IllegalArgumentException e) {
            return null;
        }
    }

    /** Lays the drawing on the sheet, under what one has seen oneself. zoom: screen pixels a block. */
    static void show(GuiGraphics g, String ns, double cx, double cz, double zoom, int x, int y, int w, int h) {
        Sheet s = SHEETS.get(ns);
        if (s == null) return;
        List<Far> all = s.cave != null ? List.of(s.cave) : Skyline.land(ns);
        for (Far f : all) if (DRAWN.add(f)) draw(f, s.roads);
        if (!all.isEmpty()) PICTURES.entrySet().removeIf(e -> {
            boolean old = !all.contains(e.getKey());
            if (old) e.getValue().close();
            return old;
        });
        for (Picture p : PICTURES.values()) {
            g.pose().pushPose();
            g.pose().translate(x + w / 2.0 + (UiClient.side(ns, p.x0) - cx) * zoom, y + h / 2.0 + (p.z0 - cz) * zoom, 0);
            float size = (float) (p.blocks * zoom / 256);
            g.pose().scale(size, size, 1);
            com.mojang.blaze3d.systems.RenderSystem.enableBlend();
            g.blit(p.id, 0, 0, 0, 0, 256, 256, 256, 256);
            g.pose().popPose();
        }
    }

    private static void draw(Far f, JsonArray roads) {
        int[][] soil = Skyline.soil(f);
        CompletableFuture.supplyAsync(() -> ink(f, soil, roads), Util.backgroundExecutor()).whenCompleteAsync((image, e) -> {
            if (image == null) {
                Worldkeepers.LOG.error("The map of {} cannot be drawn", f.ns(), e);
                return;
            }
            if (!DRAWN.contains(f)) {
                image.close();
                return;
            }
            DynamicTexture t = new DynamicTexture(image);
            t.upload();
            GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL12.GL_TEXTURE_MAX_LEVEL, 4);
            GL30.glGenerateMipmap(GL11.GL_TEXTURE_2D);
            t.setFilter(true, true);
            ResourceLocation id = Worldkeepers.id("map/ink_" + Integer.toHexString(System.identityHashCode(f)));
            Minecraft.getInstance().getTextureManager().register(id, t);
            Picture old = PICTURES.put(f, new Picture(t, id, f.x0(), f.z0(), (f.n() - 1) * Far.STEP));
            if (old != null && !old.id.equals(id)) old.close();
        }, Minecraft.getInstance());
    }

    /** One pixel for two blocks, as on the map one draws by walking. Only ink and thin color, the paper shows through. */
    private static NativeImage ink(Far f, int[][] soil, JsonArray roads) {
        int n = f.n(), cell = Far.STEP / 2, size = (n - 1) * cell;
        float[] high = new float[size * size], wet = new float[size * size];
        int[] out = new int[size * size];
        for (int px = 0; px < size; px++) for (int pz = 0; pz < size; pz++) {
            int i = px / cell, k = pz / cell, o = i * n + k;
            float u = (px % cell + .5f) / cell, v = (pz % cell + .5f) / cell, y = 0, w = 0;
            int zone = f.zone()[o + (u > .5f ? n : 0) + (v > .5f ? 1 : 0)];
            for (int c = 0; c < 4; c++) {
                int at = o + (c & 1) * n + (c >> 1);
                float part = ((c & 1) == 0 ? 1 - u : u) * (c >> 1 == 0 ? 1 - v : v);
                y += part * f.y()[at];
                // A hole counts like water without color.
                w += part * (f.zone()[at] < 0 || f.zone()[at] > 63 ? 1 : 0);
            }
            high[pz * size + px] = y;
            wet[pz * size + px] = w;
            int[] of = soil[Math.min(soil.length - 1, zone & 63)];
            if (zone >= 0) out[pz * size + px] = w > .5f ? over(0x50000000 | WATER, 0) : 0x34000000 | of[0] & 0xFFFFFF;
        }
        for (int pz = 1; pz < size; pz++) for (int px = 1; px < size; px++) {
            int o = pz * size + px;
            float y = high[o], up = high[o - size], left = high[o - 1], w = wet[o];
            boolean sea = w > .5f;
            if (sea != wet[o - 1] > .5f || sea != wet[o - size] > .5f) out[o] = over(0xE0000000 | INK, out[o]);
            else if (sea && (w > .9f != wet[o - 1] > .9f || w > .9f != wet[o - size] > .9f)) out[o] = over(0x70000000 | WATER, out[o]);
            else if (sea && out[o] != 0) {
                // Short waves.
                int row = pz / 9, wave = Math.floorMod(px + row * 17, 34);
                if (pz % 9 == (wave < 3 || wave > 6 ? 4 : 3) && wave < 10) out[o] = over(0x66000000 | WATER, out[o]);
            } else if (!sea) {
                float steep = Math.abs(y - up) + Math.abs(y - left);
                if (steep > 1.1f && (px + pz) % 4 == 0) out[o] = over((int) Math.min(120, 50 + steep * 25) << 24 | INK, out[o]);
                int line = Math.floorDiv((int) y, 12);
                if (line != Math.floorDiv((int) up, 12) || line != Math.floorDiv((int) left, 12)) out[o] = over(0x58000000 | INK, out[o]);
            }
        }
        // Little trees where the forests are, one for every fourteen blocks at most.
        for (int gx = 0; gx < size / 7 - 1; gx++) for (int gz = 1; gz < size / 7 - 1; gz++) {
            int dice = (gx * 73856093 ^ gz * 19349663) >>> 7 & 1023, px = gx * 7 + dice % 4 + 2, pz = gz * 7 + dice / 4 % 4, o = pz * size + px;
            int zone = f.zone()[px / cell * n + pz / cell];
            if (zone < 0 || zone > 63 || wet[o] > .2f) continue;
            int[] of = soil[Math.min(soil.length - 1, zone)];
            if (of.length > 4 && dice / 16 * 100 / 64 < of[4]) tree(out, size, px, pz, 0xFF000000 | of[3] & 0xFFFFFF);
        }
        for (JsonElement e : roads) {
            JsonArray a = e.getAsJsonArray();
            double gone = 0;
            for (int i = 2; i + 1 < a.size(); i += 2) {
                double x0 = (a.get(i - 2).getAsInt() - f.x0()) / 2., z0 = (a.get(i - 1).getAsInt() - f.z0()) / 2., x1 = (a.get(i).getAsInt() - f.x0()) / 2., z1 = (a.get(i + 1).getAsInt() - f.z0()) / 2., far = Math.hypot(x1 - x0, z1 - z0);
                for (double d = 0; d < far; d += .5) {
                    int px = (int) (x0 + (x1 - x0) * d / far), pz = (int) (z0 + (z1 - z0) * d / far);
                    if ((gone + d) % 9 < 6 && px >= 0 && pz >= 0 && px < size - 1 && pz < size - 1) for (int c = 0; c < 4; c++) out[(pz + (c >> 1)) * size + px + (c & 1)] = 0xD0000000 | 0x8A5A2E;
                }
                gone += far;
            }
        }
        // The drawing runs out before the paper does.
        for (int o = 0; o < out.length; o++) {
            int px = o % size, pz = o / size, rim = Math.min(Math.min(px, size - 1 - px), Math.min(pz, size - 1 - pz)) - ((px / 3 * 73856093 ^ pz / 3 * 19349663) >>> 7 & 7);
            if (rim < 16) out[o] = out[o] & 0xFFFFFF | (int) ((out[o] >>> 24) * Math.max(0, rim) / 16f) << 24;
        }
        NativeImage image = new NativeImage(size, size, false);
        for (int o = 0; o < out.length; o++) image.setPixelRGBA(o % size, o / size, out[o] & 0xFF00FF00 | (out[o] & 0xFF) << 16 | out[o] >> 16 & 0xFF);
        return image;
    }

    private static final String[] TREE = {" ooo ", "oxxxo", "oxxxo", " ooo ", "  o  "};

    private static void tree(int[] out, int size, int px, int pz, int leaf) {
        for (int r = 0; r < TREE.length; r++) for (int c = 0; c < 5; c++) {
            int o = (pz + r - 2) * size + px + c - 2;
            if (TREE[r].charAt(c) == ' ' || px + c - 2 < 0 || px + c - 2 >= size || o < 0 || o >= out.length) continue;
            out[o] = over(TREE[r].charAt(c) == 'o' ? 0xA0000000 | INK : 0x80000000 | leaf & 0xFFFFFF, out[o]);
        }
    }

    /** One color laid over another, both with their opacity. */
    private static int over(int a, int b) {
        float fa = (a >>> 24) / 255f, fb = (b >>> 24) / 255f * (1 - fa), all = fa + fb;
        if (all <= 0) return 0;
        int out = Mth.clamp(Math.round(all * 255), 0, 255) << 24;
        for (int s = 16; s >= 0; s -= 8) out |= Mth.clamp(Math.round(((a >> s & 255) * fa + (b >> s & 255) * fb) / all), 0, 255) << s;
        return out;
    }
}
