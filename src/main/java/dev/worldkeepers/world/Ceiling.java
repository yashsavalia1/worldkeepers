package dev.worldkeepers.world;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

/** Whoever has gravity below zero walks on ceilings: feet up, head down. */
public final class Ceiling {
    /** Set by the settings page of a client: the picture does not turn over. */
    public static boolean upright;

    private Ceiling() {}

    public static boolean on(Entity e) {
        return e instanceof Player p && p.getAttributes() != null && p.getAttributeValue(Attributes.GRAVITY) < 0 && !p.isSpectator() && !p.getAbilities().flying;
    }

    /** On a ceiling and seeing it upside down. */
    public static boolean turned(Entity e) {
        return !upright && on(e);
    }
}
