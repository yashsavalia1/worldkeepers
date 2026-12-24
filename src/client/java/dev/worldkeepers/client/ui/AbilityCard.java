package dev.worldkeepers.client.ui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.worldkeepers.client.Paper;
import dev.worldkeepers.client.ride.RideClient;
import dev.worldkeepers.client.ui.AbilitiesPage.Entry;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.core.Sounds;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.mob.WkNpc;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.Util;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** A new ability: what it is, its key, what it does. Stays until it is closed, and steps aside while an enemy is near. */
public final class AbilityCard {
    private static final KeyMapping CLOSE = KeyBindingHelper.registerKeyBinding(new KeyMapping("Close the card of a new ability", InputConstants.KEY_RETURN, "Worldkeepers"));
    private static final int W = 216, CALM = 40;
    /** Closed here, the server has not said so yet. */
    private static final Set<String> CLOSED = new HashSet<>();
    private static Entry now;
    private static int calm;
    private static boolean heard;
    private static float[] lies;
    private static long drawn;

    private AbilityCard() {}

    public static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(AbilityCard::tick);
        HudRenderCallback.EVENT.register((g, delta) -> render(g));
        ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> mc.execute(() -> {
            now = null;
            CLOSED.clear();
        }));
    }

    /** For pictures. */
    public static void show(String id) {
        now = AbilitiesPage.all().stream().filter(e -> e.id().equals(id)).findFirst().orElse(null);
        calm = CALM;
    }

    /** What the card covers now, in GUI pixels, or null. */
    static float[] lies() {
        return Util.getMillis() - drawn < 150 ? lies : null;
    }

    private static void close(String card) {
        if (CLOSED.add(card)) RideClient.seen(card);
    }

    private static void tick(Minecraft mc) {
        CompoundTag ride = Keeper.local.getCompound("ride");
        // Until then the server has not looked at this player yet.
        if (mc.player == null || !ride.contains("worn_hook")) return;
        boolean pressed = false;
        while (CLOSE.consumeClick()) pressed = true;
        if (pressed && now != null && visible(mc)) {
            close(now.card());
            now = null;
            return;
        }
        calm = now == null || foe(mc) ? 0 : calm + 1;
        if (now != null || mc.player.tickCount % 20 != 0) return;
        CompoundTag seen = ride.getCompound("cards");
        List<Entry> mine = AbilitiesPage.all().stream().filter(e -> e.has() && !e.card().isEmpty() && !seen.contains(e.card()) && !CLOSED.contains(e.card())).toList();
        if (!seen.contains("start") && !CLOSED.contains("start")) {
            // Learned before there were cards. Glider and hook are things in the inventory since then, so those are news.
            close("start");
            for (Entry e : mine) if (!e.id().equals("glider") && !e.id().equals("hook")) close(e.card());
            return;
        }
        if (mine.isEmpty()) return;
        now = mine.getFirst();
        heard = false;
    }

    private static boolean foe(Minecraft mc) {
        return Hud.boss(mc) || !mc.level.getEntitiesOfClass(LivingEntity.class, mc.player.getBoundingBox().inflate(16, 8, 16), e -> e.isAlive()
                && (e instanceof WkMob m ? !(e instanceof WkNpc) && Content.str(m.json(), "mood", "hostile").equals("hostile") : e instanceof Enemy) && mc.player.hasLineOfSight(e)).isEmpty();
    }

    private static boolean visible(Minecraft mc) {
        return calm >= CALM && mc.screen == null && !mc.options.hideGui && !mc.player.isSpectator() && !Hud.arriving() && !Hud.naming() && !Hud.praising();
    }

    private static void render(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (now == null || mc.player == null || !visible(mc)) return;
        if (!heard) {
            heard = true;
            mc.getSoundManager().play(SimpleSoundInstance.forUI(Sounds.get("sfx.toast"), 1, .6f));
        }
        ItemStack s = AbilitiesPage.stack(now.item());
        // Right under the compass and above the crosshair. A long text is written smaller instead of reaching down to it.
        int y = Hud.top == null ? 6 : Hud.top.getY() + Hud.top.getHeight() + 2, room = g.guiHeight() / 2 - 9 - y - 54, wide = W - 60;
        float gui = (float) mc.getWindow().getGuiScale(), size = 1;
        for (float dots = gui - 1; dots >= Math.max(1, gui / 2) && Paper.height(now.text(), (int) (wide / size)) * size > room; dots--) size = dots / gui;
        int h = 54 + Math.max(16, (int) Math.ceil(Paper.height(now.text(), (int) (wide / size)) * size)), x = (g.guiWidth() - W) / 2, left = (int) (Hud.wide * Hud.scale()) + 2;
        if (y < Hud.covered * Hud.scale() + 2 && x < left) x = Math.max(4, Math.min(left, g.guiWidth() - W - 4));
        lies = new float[]{x - 4, y - 2, x + W + 4, y + h + 4};
        drawn = Util.getMillis();
        g.pose().pushPose();
        // In front of the icon in Jade's box, or its shape is cut out of the words.
        g.pose().translate(0, 0, 500);
        Paper.panel(g, x, y, W, h);
        g.drawString(mc.font, "New ability", x + 52, y + 7, Paper.BLUE, false);
        if (!now.key().isEmpty()) AbilitiesPage.cap(g, now.key(), x + W - 18 - mc.font.width(now.key()), y + 6);
        Paper.fitted(g, now.name(), x + 52, y + 18, 11, W - 62, Paper.INK);
        AbilitiesPage.big(g, s, x + 9, y + 9, true);
        g.pose().pushPose();
        g.pose().translate(x + 52, y + 32, 0);
        g.pose().scale(size, size, 1);
        Paper.text(g, now.text(), 0, 0, (int) (wide / size), Paper.INK);
        g.pose().popPose();
        g.hLine(x + 8, x + W - 9, y + h - 21, Paper.BLUE);
        int cap = AbilitiesPage.cap(g, AbilitiesPage.key(CLOSE), x + 9, y + h - 17);
        g.drawString(mc.font, "Close", x + 13 + cap, y + h - 14, Paper.INK, false);
        String again = "Journal " + AbilitiesPage.key(UiClient.JOURNAL) + ": all abilities";
        g.drawString(mc.font, again, x + W - 9 - mc.font.width(again), y + h - 14, Paper.FAINT, false);
        g.pose().popPose();
    }
}
