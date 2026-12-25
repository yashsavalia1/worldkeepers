package dev.worldkeepers.client.ride;

import com.mojang.blaze3d.platform.InputConstants;
import dev.emi.trinkets.TrinketScreen;
import dev.emi.trinkets.TrinketSlot;
import dev.worldkeepers.client.ui.AbilitiesPage;
import dev.worldkeepers.client.ui.AbilityCard;
import dev.worldkeepers.client.ui.UiOptions;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.ride.Mount;
import dev.worldkeepers.ride.Ride;
import dev.worldkeepers.ride.RideNet;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Keys, camera and what is shown of everybody who glides, swings or rides. */
public final class RideClient {
    public static final KeyMapping DODGE = key("Dodge roll", InputConstants.KEY_LALT), HOOK = holdKey("Hook on a line (hold to swing)", InputConstants.KEY_Y), MOUNT = holdKey(Ride.WHISTLE, InputConstants.KEY_N);
    /** How other players move, by entity id. */
    static final Map<Integer, RideNet.Pose> OTHERS = new HashMap<>();
    static final Map<Integer, Integer> SINCE = new HashMap<>();
    private static CameraType before, riding = CameraType.THIRD_PERSON_BACK;
    private static boolean mounted;
    private static int held;
    /** Dimension change does not fire DISCONNECT, but the server already ended the ride. */
    private static Object world;
    /** Pose packets of this level. A warp must not keep the last world's wings on a reused id, nor wipe poses that already arrived. */
    private static Object posed;
    static float zoom = 1;

    private RideClient() {}

    private static KeyMapping key(String name, int code) {
        return KeyBindingHelper.registerKeyBinding(new KeyMapping(name, code, "Worldkeepers"));
    }

    /** A key that is held, or, with "Press, do not hold", pressed once and once more. */
    public static KeyMapping holdKey(String name, int code) {
        return KeyBindingHelper.registerKeyBinding(new net.minecraft.client.ToggleKeyMapping(name, code, "Worldkeepers", () -> UiOptions.now.toggle));
    }

    /** What it was pressed for is over. A toggled key would otherwise count as held for ever. */
    public static void letGo(KeyMapping k) {
        if (k.isDown()) k.setDown(UiOptions.now.toggle);
    }

    /** Ticks after which a press is no tap any more. Twice pressing takes longer than letting go. */
    public static int tap() {
        return UiOptions.now.toggle ? 12 : 6;
    }

    static void send(String what, String arg, int n, Vec3 at) {
        if (ClientPlayNetworking.canSend(RideNet.Do.TYPE)) ClientPlayNetworking.send(new RideNet.Do(what, arg, n, at));
    }

    /** The card of this ability was read. */
    public static void seen(String card) {
        send("seen", card, 0, Vec3.ZERO);
    }

    /** glide, roll, swing or "" for the own player. */
    public static String mode() {
        return Motion.mode;
    }

    public static boolean mounted() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.player.getVehicle() instanceof Mount;
    }

    /** The same for anybody. */
    public static String mode(Player p) {
        if (p == Minecraft.getInstance().player) return Motion.mode;
        RideNet.Pose o = OTHERS.get(p.getId());
        return o == null ? "" : o.mode();
    }

    static int age(Player p) {
        return p == Minecraft.getInstance().player ? Motion.age : Math.max(0, p.tickCount - SINCE.getOrDefault(p.getId(), p.tickCount));
    }

    public static boolean travel(Player p) {
        return p instanceof LocalPlayer l && l == Minecraft.getInstance().player && Motion.travel(l);
    }

    public static float tilt(float partial) {
        return Mth.lerp(partial, Motion.tiltO, Motion.tilt) * Minecraft.getInstance().options.fovEffectScale().get().floatValue();
    }

    public static float fov() {
        return 1 + Motion.rush * .24f;
    }

    public static float zoom() {
        return zoom;
    }

    public static void init() {
        dev.worldkeepers.client.travel.TravelClient.init();
        Mount.driver = MountDrive::drive;
        EntityRendererRegistry.register(Ride.MOUNT, MountRenderer::new);
        ClientPlayNetworking.registerGlobalReceiver(RideNet.Pose.TYPE, (p, ctx) -> {
            if (ctx.client().level != posed) {
                OTHERS.clear();
                SINCE.clear();
                posed = ctx.client().level;
            }
            if (p.mode().isEmpty()) OTHERS.remove(p.entity());
            else OTHERS.put(p.entity(), p);
            var e = ctx.client().level == null ? null : ctx.client().level.getEntity(p.entity());
            SINCE.put(p.entity(), e == null ? 0 : e.tickCount);
        });
        // Whoever comes back into view counts its ticks from 0 again, and the server sends the pose anew.
        ClientEntityEvents.ENTITY_UNLOAD.register((e, level) -> {
            OTHERS.remove(e.getId());
            SINCE.remove(e.getId());
        });
        ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> mc.execute(() -> {
            OTHERS.clear();
            SINCE.clear();
            Motion.reset();
            world = null;
            posed = null;
            // No dismount is seen any more, so the player's own view comes back here.
            if (mounted && before != null) mc.options.setCameraType(before);
            mounted = false;
        }));
        ClientTickEvents.START_CLIENT_TICK.register(RideClient::tick);
        WorldRenderEvents.AFTER_ENTITIES.register(RideDraw::render);
        HudRenderCallback.EVENT.register((g, delta) -> hud(g));
        AbilityCard.init();
        ItemTooltipCallback.EVENT.register((s, ctx, flag, out) -> {
            Ride.Gear gear = Ride.gear(s);
            if (gear == null) return;
            words(out, AbilitiesPage.use(gear.key()), 0xFFE08A);
            words(out, "It works while it is in its own slot in your inventory.", 0x9BC4E8);
        });
        ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
            if (screen instanceof TrinketScreen t) ScreenEvents.afterRender(screen).register((sc, g, mx, my, partial) -> empty(mc, t, g, mx, my));
        });
        RideScenes.init();
    }

    private static void words(List<Component> out, String text, int color) {
        for (var line : Minecraft.getInstance().font.getSplitter().splitLines(text, 210, Style.EMPTY)) out.add(Component.literal(line.getString()).withStyle(st -> st.withItalic(false).withColor(color)));
    }

    /** An empty place next to the picture says what belongs there and how to get it. */
    private static void empty(Minecraft mc, TrinketScreen screen, GuiGraphics g, int mx, int my) {
        if (!(screen.trinkets$getFocusedSlot() instanceof TrinketSlot slot) || screen.trinkets$getFocusedSlot().hasItem() || !mc.player.containerMenu.getCarried().isEmpty()) return;
        String place = slot.getType().getName(), how = AbilitiesPage.slot(place);
        if (how.isEmpty()) return;
        List<Component> out = new ArrayList<>();
        out.add(Component.literal(Character.toUpperCase(place.charAt(0)) + place.substring(1) + " slot, empty"));
        words(out, how, 0xC8C4BA);
        g.renderComponentTooltip(mc.font, out, mx, my);
    }

    private static void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.isPaused()) return;
        if (mc.level != world) {
            world = mc.level;
            Motion.reset();
            if (mc.level != posed) {
                OTHERS.clear();
                SINCE.clear();
                posed = mc.level;
            }
        }
        Motion.tick(mc, p);
        camera(mc, p);
        boolean tapped = MOUNT.consumeClick();
        while (MOUNT.consumeClick()) tapped = true;
        if (mc.screen == null && MOUNT.isDown()) {
            if (++held == tap()) {
                letGo(MOUNT);
                mc.setScreen(new StableScreen());
            }
        } else {
            if (mc.screen == null && (held > 0 && held < tap() || held == 0 && tapped)) send("whistle", "", 0, Vec3.ZERO);
            held = 0;
        }
    }

    /** Big animals are seen from behind. Whoever changes the view while riding gets that view the next time as well. */
    private static void camera(Minecraft mc, LocalPlayer p) {
        boolean now = p.getVehicle() instanceof Mount;
        if (now && !mounted) {
            before = mc.options.getCameraType();
            mc.options.setCameraType(riding);
        } else if (!now && mounted && before != null) {
            riding = mc.options.getCameraType();
            mc.options.setCameraType(before);
        }
        mounted = now;
        zoom += ((now ? 1.9f : Motion.mode.equals("glide") ? 1.4f : 1) - zoom) * .12f;
    }

    private static void hud(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        int x = g.guiWidth() / 2, y = g.guiHeight() / 2 + 30;
        if (Motion.mode.equals("glide")) {
            int n = Keeper.local.getCompound("ride").getInt("glider");
            for (int i = 0; i < n; i++) {
                g.fill(x - n * 5 + i * 10, y, x - n * 5 + i * 10 + 8, y + 4, 0x90101010);
                if (i < Motion.flaps) g.fill(x - n * 5 + i * 10 + 1, y + 1, x - n * 5 + i * 10 + 7, y + 3, Motion.rise > 0 ? 0xFFFFB03A : 0xFFF5F0E6);
            }
        }
        if (!(mc.player.getVehicle() instanceof Mount m)) return;
        float full = m.kind().breath() > 0 ? MountDrive.breath / (float) m.kind().breath() : MountDrive.charge;
        if (full <= 0 || full >= 1 && m.kind().breath() > 0) return;
        g.fill(x - 26, y, x + 26, y + 5, 0x90101010);
        g.fill(x - 25, y + 1, x - 25 + (int) (50 * full), y + 4, full >= 1 ? 0xFFFFFFFF : full < .25f && m.kind().breath() > 0 ? 0xFFE2573F : 0xFFF2B950);
    }
}
