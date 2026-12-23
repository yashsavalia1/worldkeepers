package dev.worldkeepers.events;

import dev.worldkeepers.core.Fx;
import dev.worldkeepers.core.Sounds;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;

/** A bar with a piece of music: whoever sees the one hears the other. */
final class TuneBar extends ServerBossEvent {
    private final String piece;

    TuneBar(Component name, BossBarColor color, BossBarOverlay overlay, String piece) {
        super(name, color, overlay);
        this.piece = piece;
    }

    @Override
    public void addPlayer(ServerPlayer p) {
        if (getPlayers().contains(p)) return;
        super.addPlayer(p);
        Fx.music(p, Sounds.get(piece));
    }

    @Override
    public void removePlayer(ServerPlayer p) {
        if (!getPlayers().contains(p)) return;
        super.removePlayer(p);
        Fx.music(p, null);
    }
}
