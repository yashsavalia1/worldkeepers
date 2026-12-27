package dev.worldkeepers.client.combat;

import dev.worldkeepers.client.ClientFx;
import dev.worldkeepers.client.Scenes;
import dev.worldkeepers.combat.*;
import dev.worldkeepers.combat.ForgeMenu;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.minecraft.Util;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

import java.util.*;

public final class CombatClient {
    private record Shape(String look, long until) {}

    /** In game ticks of this client. */
    private record Rest(long until, int all) {}

    public static final KeyMapping RELIC = KeyBindingHelper.registerKeyBinding(new KeyMapping(Relic.KEY, GLFW.GLFW_KEY_X, "Worldkeepers"));
    /** Faces with this tint are drawn at full light, see tools/model.py held(). */
    public static final int GLOW = 77;
    private static final Map<String, Rest> RESTS = new HashMap<>();
    private static long ticks, skilledAt = -99, swungAt = -99, loadedAt = -99;

    /** Until then the picture stands still, see TimerMixin. */
    public static long stopUntil;
    /** Which swing of the combo the hand is doing. */
    public static int step;
    private static final Map<Integer, Shape> SHAPES = new HashMap<>();
    private static int wait, idle = 99, want;
    /** Ticks of a photographed scene: swing, then call the helper. */
    private static int scene, helperSlot;
    /** The world all this belongs to. */
    private static Object world;

    private CombatClient() {}

    /** Forgets the old world. Before anything is added, because packets of the new one can come before its first tick. */
    static void here() {
        Object now = Minecraft.getInstance().level;
        if (now == world) return;
        world = now;
        SHAPES.clear();
        Visuals.clear();
        HelperRenderer.clear();
    }

    private static void oldKey() {
        var file = net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir().resolve("options.txt");
        String old = "key_Extra weapon skill:";
        if (!java.nio.file.Files.isRegularFile(file)) return;
        try {
            var lines = java.nio.file.Files.readAllLines(file);
            if (lines.stream().anyMatch(line -> line.startsWith("key_" + Relic.KEY + ":"))) return;
            for (String line : lines) if (line.startsWith(old)) {
                RELIC.setKey(com.mojang.blaze3d.platform.InputConstants.getKey(line.substring(old.length())));
                KeyMapping.resetMapping();
                return;
            }
        } catch (java.io.IOException | IllegalArgumentException ignored) {}
    }

    public static void init() {
        oldKey();
        EntityRendererRegistry.register(CombatSystem.SHOT, ShotRenderer::new);
        EntityRendererRegistry.register(CombatSystem.HELPER, HelperRenderer::new);
        ClientPlayNetworking.registerGlobalReceiver(CombatNet.Stop.TYPE, (p, ctx) -> stopUntil = Math.max(stopUntil, Util.getMillis() + (long) (Math.min(150, p.millis()) * ClientFx.calm)));
        ClientPlayNetworking.registerGlobalReceiver(CombatNet.Cool.TYPE, (p, ctx) -> RESTS.put(p.relic(), new Rest(ticks + p.left(), Math.max(1, p.all()))));
        ModelLoadingPlugin.register(ctx -> ctx.modifyModelAfterBake().register((model, at) -> {
            if (model == null || at.topLevelId() == null || !CombatSystem.WEAPONS.containsKey(at.topLevelId().id().toString())) return model;
            // Vanilla ignores the light in a quad and has GlowMixin, Sodium only reads this one.
            for (Direction d : new Direction[]{null, Direction.UP, Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST}) for (BakedQuad q : model.getQuads(null, d, RandomSource.create(0)))
                if (q.getTintIndex() == GLOW) for (int v = 0; v < 4; v++) q.getVertices()[v * 8 + 6] = 0xF000F0;
            return model;
        }));
        ClientPlayNetworking.registerGlobalReceiver(CombatNet.Draw.TYPE, (p, ctx) -> Visuals.add(p));
        MenuScreens.register(ForgeMenu.TYPE, ForgeScreen::new);
        ClientPlayNetworking.registerGlobalReceiver(CombatNet.Shape.TYPE, (p, ctx) -> {
            here();
            if (p.look().isEmpty()) SHAPES.remove(p.entity());
            else SHAPES.put(p.entity(), new Shape(p.look(), ctx.player().level().getGameTime() + p.ticks()));
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(RESTS::clear));
        ClientPreAttackCallback.EVENT.register((mc, p, clicks) -> {
            if (!(p.getMainHandItem().getItem() instanceof Weapon)) return false;
            // Boats, frames and the like are still hit the game's way.
            if (mc.hitResult instanceof EntityHitResult h && !(h.getEntity() instanceof LivingEntity)) return false;
            want = clicks > 0 ? 6 : Math.max(want, 1);
            return true;
        });
        ClientTickEvents.END_CLIENT_TICK.register(CombatClient::tick);
        WorldRenderEvents.AFTER_ENTITIES.register(Visuals::render);
        HudRenderCallback.EVENT.register((g, delta) -> hud(g));
        // Steel weapons from level 3 on light up dark places.
        dev.worldkeepers.client.gear.GearClient.LIT.add(p -> Sets.trackOf(p.getMainHandItem()).equals("weapon") && Sets.worldOf(p.getMainHandItem()).equals("firstmark") && Sets.level(p.getMainHandItem()) >= 3);
        scenes();
        SetScenes.init();
        HandScenes.init();
    }

    /** The creature a player looks like right now, or null. */
    public static String shape(Player p) {
        Shape s = SHAPES.get(p.getId());
        return s == null || s.until < p.level().getGameTime() ? null : s.look;
    }

    private static void tick(Minecraft mc) {
        here();
        if (mc.isPaused()) return;
        ticks++;
        Visuals.tick();
        LocalPlayer p = mc.player;
        if (p == null) return;
        Jumps.tick(p);
        ItemStack held = p.getMainHandItem();
        Rest rest = held.getItem() instanceof Weapon w && w.family instanceof Relic ? RESTS.get(w.family.id) : null;
        if (rest != null && rest.until == ticks) mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_CHIME.value(), 1.6f, .5f));
        while (RELIC.consumeClick()) if (mc.screen == null && !p.isSpectator() && held.getItem() instanceof Weapon w && w.family instanceof Relic && resting(w) <= 0) {
            skilledAt = ticks;
            ClientPlayNetworking.send(new CombatNet.Skill());
        }
        if (scene > 0 && scene-- > 0) {
            if (scene == 15) want = 4;
            if (scene == 10) p.getInventory().selected = helperSlot;
            if (scene == 8) mc.gameMode.useItem(p, InteractionHand.MAIN_HAND);
        }
        if (held.getItem() instanceof Weapon w && w.type == Type.CANNON && p.getCooldowns().isOnCooldown(w)) loadedAt = ticks;
        if (wait > 0) wait--;
        else idle++;
        if (want <= 0) return;
        want--;
        if (wait > 0 || mc.screen != null || p.isSpectator() || !(p.getMainHandItem().getItem() instanceof Weapon w) || p.isUsingItem() && w.type.guard == 0) return;
        want = 0;
        step = idle > 16 ? 0 : (step + 1) % 3;
        idle = 0;
        wait = w.pace(p);
        swungAt = ticks;
        p.swing(w.type.pair() && step == 1 && p.getOffhandItem().isEmpty() ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        ClientPlayNetworking.send(new CombatNet.Swing());
    }

    /** The last swing was a blow, not a right click. */
    static boolean struck(Weapon w) {
        return ticks - swungAt <= w.type.swing + 1;
    }

    /** Four shells under the crosshair. The frame lights up while a click loads a hot one. */
    private static void shells(GuiGraphics g, LocalPlayer p, ItemStack s, int cx, int cy) {
        List<Integer> in = s.getOrDefault(CombatSystem.SHELLS, List.of(1, 1, 1, 1));
        long since = ticks - loadedAt;
        if (in.size() < 4 && since > 0 && since <= 5) g.renderOutline(cx - 16, cy - 2, 32, 9, 0xFFFF8A3A);
        for (int i = 0; i < 4; i++) {
            int x = cx - 14 + i * 7;
            g.fill(x, cy, x + 5, cy + 5, 0x90000000);
            if (i < in.size()) g.fill(x + 1, cy + 1, x + 4, cy + 4, in.get(i) == 2 ? 0xFFFF8A3A : 0xFFE8E4DA);
        }
    }

    /** 1 just used, 0 ready. */
    public static float resting(Weapon w) {
        Rest r = RESTS.get(w.family.id);
        return r == null ? 0 : Math.clamp((r.until - ticks) / (float) r.all, 0, 1);
    }

    /** How long the whole rest is, in ticks. */
    public static int rest(Weapon w) {
        Rest r = RESTS.get(w.family.id);
        return r == null ? 0 : r.all;
    }

    /** The key of the special weapon was pressed just now. */
    public static boolean skilled() {
        return ticks - skilledAt < 3;
    }

    /** The shade on a special weapon in the hotbar while its skill rests. */
    private static void relic(GuiGraphics g, LocalPlayer p) {
        for (int i = 0; i < 9; i++) {
            if (!(p.getInventory().getItem(i).getItem() instanceof Weapon w) || resting(w) <= 0) continue;
            int x = g.guiWidth() / 2 - 88 + i * 20, y = g.guiHeight() - 19, h = (int) Math.ceil(16 * resting(w));
            g.fill(net.minecraft.client.renderer.RenderType.guiOverlay(), x, y + 16 - h, x + 16, y + 16, 0x80FFFFFF);
        }
    }

    /** For pictures: the skill of this weapon was used so many ticks ago. */
    public static void rested(Weapon w, int since, int all) {
        RESTS.put(w.family.id, new Rest(ticks + all - since, all));
    }

    private static void hud(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.options.hideGui || p.isSpectator()) return;
        int cx = g.guiWidth() / 2, cy = g.guiHeight() / 2 + 13;
        relic(g, p);
        ItemStack s = p.getMainHandItem();
        if (s.getItem() instanceof Weapon w) {
            int charge = w.family.charge(s), color = 0xFF000000 | w.family.bright;
            if (p.isUsingItem() && (w.type == Type.BOW || w.type == Type.CROSSBOW || w.type == Type.STAFF || w.type == Type.SPELLBOOK || w.type == Type.GREATSWORD)) {
                float full = Math.min(1, p.getTicksUsingItem() / (w.type == Type.GREATSWORD ? 18f : w.type == Type.STAFF || w.type == Type.SPELLBOOK ? 25f : w.fullDraw(p)));
                g.fill(cx - 13, cy - 4, cx + 13, cy - 2, 0x80000000);
                g.fill(cx - 13, cy - 4, cx - 13 + (int) (26 * full), cy - 2, full >= 1 ? 0xFFFFFFFF : 0xFFB8B8B8);
            }
            if (w.type == Type.CANNON) {
                shells(g, p, s, cx, cy);
                cy += 9;
            }
            if (charge > 0) {
                g.fill(cx - 21, cy, cx + 21, cy + 4, 0x90000000);
                g.fill(cx - 20, cy + 1, cx - 20 + charge * 40 / 100, cy + 3, charge >= 100 && p.tickCount % 6 < 3 ? 0xFFFFFFFF : color);
            }
        }
    }

    private static void scenes() {
        for (String id : CombatSystem.FAMILIES.keySet()) {
            Family fam = CombatSystem.FAMILIES.get(id);
            List<String> all = CombatSystem.WEAPONS.entrySet().stream().filter(e -> e.getValue().family == fam).map(Map.Entry::getKey).toList();
            if (all.isEmpty()) continue;
            Scenes.add("weapons_" + id.substring(id.indexOf(':') + 1), mc -> {
                Scenes.command(mc, "kill @e[type=!player]");
                Scenes.command(mc, "clear @s");
                Scenes.command(mc, "tp @s ~ ~ ~ 0 8");
                for (int i = 0; i < Math.min(9, all.size()); i++) Scenes.command(mc, "item replace entity @s hotbar." + i + " with " + all.get(i) + "[worldkeepers:charge=100]");
                for (int i = -1; i <= 1; i++) Scenes.command(mc, "summon zombie ^" + i * 2 + " ^ ^4 {NoAI:1b,Silent:1b,Health:20f}");
                helperSlot = (int) all.stream().takeWhile(x -> CombatSystem.WEAPONS.get(x).type != Type.CATALYST).count() % 9;
                mc.player.getInventory().selected = 0;
                scene = 20;
            }, 21);
        }
        // One weapon from every side: in the own hand, on stands from the front and the side, lying there, in a frame and in the hotbar.
        CombatSystem.WEAPONS.forEach((id, w) -> {
            for (boolean third : new boolean[]{false, true}) Scenes.add((third ? "self_" : "hold_") + id.substring(id.indexOf(':') + 1), mc -> {
                Scenes.command(mc, "kill @e[type=!player]");
                Scenes.command(mc, "clear @s");
                Scenes.command(mc, "tp @s ~ ~ ~ 0 6");
                Scenes.command(mc, "item replace entity @s hotbar.0 with " + id);
                Scenes.command(mc, "item replace entity @s hotbar.1 with " + id);
                mc.player.getInventory().selected = 0;
                mc.options.setCameraType(third ? net.minecraft.client.CameraType.THIRD_PERSON_FRONT : net.minecraft.client.CameraType.FIRST_PERSON);
                if (third) return;
                String hands = "ShowArms:1b,NoBasePlate:1b,HandItems:[{id:\"" + id + "\",count:1},{}]";
                Scenes.command(mc, "summon armor_stand ~1.5 ~ ~2.6 {Rotation:[180f,0f]," + hands + "}");
                Scenes.command(mc, "summon armor_stand ~-.2 ~ ~3 {Rotation:[90f,0f]," + hands + "}");
                Scenes.command(mc, "summon item ~3 ~ ~3 {PickupDelay:999,Item:{id:\"" + id + "\",count:1}}");
            }, 14);
        });
        // Everything there is, forty to a wall: wall_0, wall_1, ...
        List<String> all = List.copyOf(CombatSystem.WEAPONS.keySet());
        for (int wall = 0; wall * 40 < all.size(); wall++) {
            List<String> part = all.subList(wall * 40, Math.min(all.size(), wall * 40 + 40));
            Scenes.add("wall_" + wall, mc -> {
                Scenes.command(mc, "kill @e[type=!player]");
                Scenes.command(mc, "clear @s");
                mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
                Scenes.command(mc, "tp @s ~ ~ ~ 0 -4");
                Scenes.command(mc, "fill ~-8 ~ ~7 ~8 ~6 ~7 minecraft:spruce_planks");
                for (int i = 0; i < part.size(); i++) Scenes.command(mc, String.format(java.util.Locale.ROOT, "summon item_frame ~%d ~%d ~6 {Facing:2b,Fixed:1b,Item:{id:\"%s\",count:1}}", 5 - i % 10, 3 - i / 10, part.get(i)));
            }, 30);
        }
        Scenes.add("weapons_light", mc -> {
            Scenes.command(mc, "kill @e[type=!player]");
            Vec3 at = mc.player.getEyePosition(), ahead = Vec3.directionFromRotation(0, mc.player.getYRot()), side = Vec3.directionFromRotation(0, mc.player.getYRot() + 90);
            mc.player.setXRot(8);
            Visuals.add(new CombatNet.Draw(Vis.SLASH, at.add(side.scale(-3)).add(ahead.scale(2)), mc.player.getYRot(), 0, -24, 3, 140, 0xFF00FF, 34));
            Visuals.add(new CombatNet.Draw(Vis.PILLAR, at.add(side.scale(3)).add(ahead.scale(6)).add(0, -1.5, 0), 0, 0, 0, 4, 1, 0xFFFF00, 34));
            Visuals.add(new CombatNet.Draw(Vis.DISC, at.add(ahead.scale(6)).add(0, -1.5, 0), 0, 0, 0, 2.5f, 0, 0x00FFFF, 60));
            Visuals.add(new CombatNet.Draw(Vis.ORB, at.add(ahead.scale(7)).add(0, 1.4, 0), 0, 0, 0, 1, 0, 0xFF2020, 60));
        }, 12);
        Scenes.add("forge", mc -> {
            Scenes.command(mc, "clear @s");
            Scenes.command(mc, "gamemode survival @s");
            mc.getSingleplayerServer().execute(() -> {
                var p = mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();
                p.openMenu(new net.minecraft.world.SimpleMenuProvider((id, bag, who) -> new ForgeMenu(id, bag, net.minecraft.world.inventory.ContainerLevelAccess.NULL), net.minecraft.network.chat.Component.literal("Forge")));
                p.containerMenu.getSlot(0).set(new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(ResourceLocation.parse("firstmark:set_staff"))));
                p.containerMenu.getSlot(1).set(new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(ResourceLocation.parse("firstmark:weapon_up_2"))));
            });
        }, 30);
        Scenes.add("forge_strike", mc -> {
            Scenes.command(mc, "clear @s");
            Scenes.command(mc, "gamemode survival @s");
            mc.getSingleplayerServer().execute(() -> {
                var p = mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();
                p.openMenu(new net.minecraft.world.SimpleMenuProvider((id, bag, who) -> new ForgeMenu(id, bag, net.minecraft.world.inventory.ContainerLevelAccess.NULL), net.minecraft.network.chat.Component.literal("Forge")));
                p.containerMenu.getSlot(0).set(new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(ResourceLocation.parse("firstmark:set_staff"))));
                p.containerMenu.getSlot(1).set(new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(ResourceLocation.parse("firstmark:weapon_up_2"))));
            });
            net.minecraft.Util.backgroundExecutor().execute(() -> {
                try {
                    Thread.sleep(1420);
                } catch (InterruptedException e) {
                    return;
                }
                mc.execute(() -> {
                    if (mc.player.containerMenu instanceof ForgeMenu m) m.struck.accept(m.getSlot(2).getItem());
                });
            });
        }, 30);
        Scenes.add("forge_idle", mc -> {
            Scenes.command(mc, "clear @s");
            Scenes.command(mc, "gamemode survival @s");
            mc.getSingleplayerServer().execute(() -> {
                var p = mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();
                p.openMenu(new net.minecraft.world.SimpleMenuProvider((id, bag, who) -> new ForgeMenu(id, bag, net.minecraft.world.inventory.ContainerLevelAccess.NULL), net.minecraft.network.chat.Component.literal("Forge")));
                p.containerMenu.getSlot(0).set(new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(ResourceLocation.parse("firstmark:set_staff"))));
                if (false) p.containerMenu.getSlot(1).set(new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(ResourceLocation.parse("firstmark:weapon_up_2"))));
            });
        }, 30);
        Scenes.add("forge_wrong", mc -> {
            Scenes.command(mc, "clear @s");
            Scenes.command(mc, "gamemode survival @s");
            mc.getSingleplayerServer().execute(() -> {
                var p = mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();
                p.openMenu(new net.minecraft.world.SimpleMenuProvider((id, bag, who) -> new ForgeMenu(id, bag, net.minecraft.world.inventory.ContainerLevelAccess.NULL), net.minecraft.network.chat.Component.literal("Forge")));
                p.containerMenu.getSlot(0).set(new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(ResourceLocation.parse("firstmark:set_staff"))));
                p.containerMenu.getSlot(1).set(new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(ResourceLocation.parse("firstmark:weapon_up_4"))));
            });
        }, 30);
    }
}
