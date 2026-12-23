package dev.worldkeepers.client.ui;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.client.ClientFx;
import dev.worldkeepers.core.Sounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.core.Holder;
import net.minecraft.sounds.Music;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/** The piece and the air of the world you are in, and the evening. Fights and scenes send their own piece through {@link ClientFx#music}. */
public final class Score {
    /** The Overworld sounds like Firstmark this far around it. */
    private static final int TOWN = 500;
    private static @Nullable Air air;
    private static boolean dark, evening;
    private static long rest;
    private static boolean listening;
    private static @Nullable SoundInstance other;

    private Score() {}

    private static String place(Minecraft mc) {
        if (mc.level == null || mc.player == null) return "";
        String ns = Worldkeepers.ns(mc.level);
        return ns.equals("firstmark") && !mc.player.blockPosition().closerThan(mc.level.getSharedSpawnPos(), TOWN) ? "" : ns;
    }

    /** Null: the game decides. */
    public static @Nullable Music here(Minecraft mc) {
        String piece = "music." + place(mc);
        if (!Sounds.has(piece) || mc.screen != null && mc.screen.getBackgroundMusic() != null) return null;
        return new Music(Holder.direct(Sounds.get(piece)), 1200, 4800, true);
    }

    /** A piece is on, so nothing with a melody may start over it. */
    static boolean busy(Minecraft mc) {
        Music piece = here(mc);
        return ClientFx.musical() || piece != null && mc.getMusicManager().isPlayingMusic(piece);
    }

    /** A stinger is ringing: the next piece waits for it. */
    public static boolean resting(Minecraft mc) {
        return mc.level != null && (other != null && mc.getSoundManager().isActive(other) || mc.level.getGameTime() < rest && mc.level.getGameTime() > rest - 400);
    }

    /** An organ, a note block or a jukebox close by: the piece of the world gives way. */
    private static void overheard(SoundInstance s, WeighedSoundEvents events, float range) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || s.getSource() != SoundSource.RECORDS || s.getAttenuation() == SoundInstance.Attenuation.NONE || mc.player.distanceToSqr(s.getX(), s.getY(), s.getZ()) > range * range) return;
        if (!ClientFx.musical() && busy(mc)) mc.getMusicManager().stopPlaying();
        other = s;
        rest = mc.level.getGameTime() + 200;
    }

    /** Somebody sees this place for the first time. */
    static void discovered(Minecraft mc) {
        boolean over = busy(mc) || resting(mc);
        play(mc, over ? "sfx.map_ping" : "sfx.place");
        if (!over) rest = mc.level.getGameTime() + 280;
    }

    private static void play(Minecraft mc, String name) {
        mc.getSoundManager().play(SimpleSoundInstance.forUI(Sounds.get(name), 1, .6f));
    }

    static void tick(Minecraft mc) {
        if (mc.level == null || mc.player == null || mc.player.tickCount % 20 != 0) return;
        if (!listening) mc.getSoundManager().addListener(Score::overheard);
        listening = true;
        String place = place(mc);
        if (Sounds.has("ambient." + place) && !ClientFx.musical() && (air == null || !mc.getSoundManager().isActive(air))) mc.getSoundManager().play(air = new Air(place));
        long time = mc.level.getDayTime() % 24000;
        boolean now = !place.isEmpty() && !mc.level.dimensionType().hasFixedTime() && time > 12800 && time < 23000;
        if (now != dark) evening = now && time < 13400;
        dark = now;
        if (evening && !busy(mc) && !resting(mc)) {
            evening = false;
            play(mc, "sfx.nightfall");
            rest = mc.level.getGameTime() + 320;
        }
    }

    private static final class Air extends AbstractTickableSoundInstance {
        private final String place;

        Air(String place) {
            super(Sounds.get("ambient." + place), SoundSource.AMBIENT, SoundInstance.createUnseededRandom());
            this.place = place;
            looping = relative = true;
            attenuation = Attenuation.NONE;
            volume = .01f;
        }

        @Override
        public void tick() {
            volume = Mth.approach(volume, place.equals(Score.place(Minecraft.getInstance())) && !ClientFx.musical() ? .6f : 0, .01f);
            if (volume <= 0) stop();
        }
    }
}
