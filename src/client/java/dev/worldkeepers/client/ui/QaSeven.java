package dev.worldkeepers.client.ui;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.client.Scenes;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.core.Sched;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.ui.Feats;
import dev.worldkeepers.world.WorldSystem;
import dev.worldkeepers.worlds.SeventhExpeditionExtra;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.function.Consumer;

/** Pictures of the march, the six disciplines and the two highest places of the Seventh Expedition for the harness. */
public final class QaSeven {
    private static final String NS = "seventh_expedition", P = NS + ":";
    /** Over the terrace: the six stand below, and what they fight comes from the machine. */
    private static final Vec3 OVER = new Vec3(-20, 13, 80), FIELD = new Vec3(3, 0, 42);

    private QaSeven() {}

    public static void init() {
        view("seven_crown", "coupling", new Vec3(12, 133.5, -17), new Vec3(120, 70, 160), 200);
        view("seven_hand", "coupling", new Vec3(-54, 163, 6), new Vec3(-73, 147, -17), 120);
        scene("seven_muster", 215, p -> {
            for (int n = 1; n <= 6; n++) Facts.set(p.server, P + "standing_" + n, "welcome");
            field(p);
            Sched.in(20, () -> SeventhExpeditionExtra.ring(p));
        });
        scene("seven_chalk", 130, p -> say(p, "muster"));
        scene("seven_fault", 330, p -> {
            say(p, "chalk");
            Sched.repeat(20, 10, i -> { if (SeventhExpeditionExtra.count()[0] < 3) strike(p, ".*(chalk_hand|old_fault)"); });
        });
        scene("seven_won", 420, p -> {
            say(p, "fault");
            Sched.repeat(40, 10, i -> strike(p, ".*(chalk_hand|eighth_fault)"));
            Sched.in(400, () -> say(p, "won " + Feats.has(p, P + "all_six")));
        });
        scene("seven_games", 420, p -> {
            QaSun.look(p, NS, "six_disciplines", new Vec3(0, 15, 30), Vec3.ZERO);
            BlockPos at = WorldSystem.find(p.server, P + "disciplines");
            Sched.in(60, () -> {
                for (BlockPos b : BlockPos.betweenClosed(at.offset(-6, -2, -6), at.offset(6, 4, 6))) {
                    if (!BuiltInRegistries.BLOCK.getKey(p.serverLevel().getBlockState(b).getBlock()).toString().equals(P + "games_bell")) continue;
                    p.gameMode.useItemOn(p, p.serverLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND, new BlockHitResult(b.getCenter(), Direction.UP, b.immutable(), false));
                    System.out.println("QA seven bell of the games rung");
                    return;
                }
                System.out.println("QA seven FAIL no bell near " + at);
            });
        });
    }

    private static void scene(String name, int ticks, Consumer<ServerPlayer> run) {
        Scenes.add(name, mc -> {
            QaSun.server(mc, run);
            mc.options.hideGui = false;
            System.out.println("QA seven " + name + " begins at " + mc.getFps() + " pictures a second");
        }, ticks);
    }

    private static void view(String name, String site, Vec3 from, Vec3 to, int ticks) {
        Scenes.add(name, mc -> QaSun.server(mc, p -> QaSun.look(p, NS, site, from, to)), ticks);
    }

    private static void field(ServerPlayer p) {
        QaSun.look(p, NS, "coupling", OVER, FIELD);
    }

    private static void strike(ServerPlayer p, String who) {
        for (WkMob m : Worldkeepers.level(p.server, NS).getEntitiesOfClass(WkMob.class, p.getBoundingBox().inflate(80), e -> e.isAlive() && e.contentId().matches(who))) {
            m.invulnerableTime = 0;
            m.hurt(p.damageSources().playerAttack(p), 9999);
        }
    }

    private static void say(ServerPlayer p, String after) {
        int[] c = SeventhExpeditionExtra.count();
        System.out.println("QA seven after " + after + ": wave " + c[0] + ", " + c[1] + " against " + c[2] + ", tick " + p.server.getAverageTickTimeNanos() / 100000 / 10.0 + " ms");
    }
}
