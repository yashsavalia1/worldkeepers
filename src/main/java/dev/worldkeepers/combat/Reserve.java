package dev.worldkeepers.combat;

import dev.worldkeepers.core.Keeper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;

/** Healing against the very big ones: one full bar when the fight begins, then a part of a bar a minute, whoever the healing comes from. Otherwise the right things worn and drunk together outlast every boss. */
public final class Reserve {
    /** Part of a full bar that comes back in a minute. */
    private static final float BACK = .6f;
    /** Ticks without such an enemy until the next one finds a full reserve. */
    private static final int FORGET = 200;

    private float left;
    private long filled, near;
    /** Those it is kept against. */
    private List<LivingEntity> against;

    private Reserve(Fighter f) {
        left = f.player.getMaxHealth();
        filled = near = f.now;
        against = f.giants;
    }

    /** What arrives of a heal. */
    public static float heal(ServerPlayer p, float amount) {
        float room = p.getMaxHealth() - p.getHealth();
        if (amount <= 0 || room <= 0 || p.isDeadOrDying()) return amount;
        Fighter f = Fighter.of(p);
        // Won: what the game gives for it arrives in full, in the same tick.
        if (f.reserve != null && Blows.beaten(f.reserve.against)) f.reserve = null;
        if (f.reserve == null) {
            if (!Blows.giants(p)) return amount;
            f.reserve = new Reserve(f);
        }
        return f.reserve.pay(p, f.now, Math.min(amount, room));
    }

    private float pay(ServerPlayer p, long now, float amount) {
        float bar = p.getMaxHealth();
        left = Math.min(bar, left + (now - filled) * bar * BACK / 1200);
        filled = now;
        float paid = Math.min(amount, left);
        left -= paid;
        if (paid < amount) dry(p);
        return paid;
    }

    private static void dry(ServerPlayer p) {
        var flags = Keeper.of(p).sub("flags");
        if (flags.getBoolean("healing_dry")) return;
        flags.putBoolean("healing_dry", true);
        p.sendSystemMessage(Component.literal("Against the very big ones healing runs dry. It comes back slowly.").withColor(0xD8D4C8));
    }

    /** Also asked when nobody heals, or a pause in healing would look like the end of the fight. */
    static void tick(Fighter f) {
        if (f.reserve == null || f.now % 10 != 0) return;
        if (Blows.giants(f.player)) {
            f.reserve.near = f.now;
            f.reserve.against = f.giants;
        } else if (f.now - f.reserve.near > FORGET || Blows.beaten(f.reserve.against)) f.reserve = null;
    }
}
