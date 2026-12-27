package dev.worldkeepers.combat;

import dev.worldkeepers.core.Fx;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.WeakHashMap;

/** The forge's own relic, and the example of how one is written. */
final class MakersMark implements Power {
    private static final int HOT = 0xFFB347;

    /** Who carries the stamp, and until when. */
    private static Map<LivingEntity, Long> stamped(ServerPlayer p) {
        return Blows.keep(p, "stamped", WeakHashMap::new);
    }

    @Override
    public boolean skill(ServerPlayer p, ItemStack s) {
        Vec3 spot = Blows.spot(p, 26);
        Vis.disc(p.serverLevel(), spot.add(0, .06, 0), 3.4f, HOT, 22);
        Shot a = Blows.shot(p, s, Shot.ITEM, HOT, 2.6f, 0, 1, 0);
        a.item(s);
        a.ghost = true;
        a.setPos(spot.add(0, 15, 0));
        a.fly(new Vec3(0, -.35, 0));
        a.gravity(.07f);
        a.onTick = now -> {
            if (now.getY() + now.getDeltaMovement().y > spot.y + 1.5) return;
            now.discard();
            ServerPlayer o = now.owner();
            if (o != null) land(o, s, spot);
        };
        Blows.fly(p, s, a);
        return true;
    }

    private static void land(ServerPlayer p, ItemStack s, Vec3 at) {
        for (LivingEntity e : Blows.around(p, at, 3.4)) {
            Blows.hurt(p, e, Blows.power(s) * 4);
            Blows.stun(e, 40);
            stamped(p).put(e, p.level().getGameTime() + 200);
        }
        Vis.ring(p.serverLevel(), at.add(0, .1, 0), 5, HOT, 12);
        Vis.disc(p.serverLevel(), at.add(0, .06, 0), 3.4f, HOT, 200);
        Blows.say(p, at.add(0, 2, 0), "GUARANTEED", 0xFFD890, 1.7f);
        Fx.sound(p.level(), at, SoundEvents.ANVIL_LAND, 1.4f, .7f);
        Blows.feel(p, at, 3, true);
    }

    @Override
    public float hit(ServerPlayer p, ItemStack s, LivingEntity target, float damage, boolean heavy) {
        if (stamped(p).getOrDefault(target, 0L) > p.level().getGameTime()) {
            p.heal(1);
            Blows.puff(p, target.getBoundingBox().getCenter(), ParticleTypes.LAVA, 4, .3, 0);
        }
        int beat = Blows.<int[]>keep(p, "beat", () -> new int[1])[0];
        return damage * (beat >= 10 ? 3 : 1 + .1f * beat);
    }

    /** Ten in time, and a miss starts it over. */
    @Override
    public void slam(ServerPlayer p, ItemStack s, Vec3 at, float radius, float damage) {
        int[] beat = Blows.keep(p, "beat", () -> new int[1]);
        beat[0] = Fighter.of(p).hitAt == Fighter.of(p).now ? Math.min(10, beat[0] + 1) : 0;
        if (beat[0] == 0) return;
        Fx.sound(p.level(), at, SoundEvents.ANVIL_PLACE, .5f, .7f + beat[0] * .1f);
        Blows.say(p, at.add(0, 2, 0), beat[0] == 10 ? "CLANG!" : "clang", HOT, .6f + beat[0] * .08f);
    }
}
