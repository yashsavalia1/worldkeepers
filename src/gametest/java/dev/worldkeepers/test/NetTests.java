package dev.worldkeepers.test;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.phys.Vec3;
import dev.worldkeepers.ride.RideNet;
import dev.worldkeepers.ride.Ride;
import dev.worldkeepers.combat.CombatSystem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.resources.ResourceLocation;


/** Server and client. */
public final class NetTests implements FabricGameTest {
    /** Whoever comes with a game that is too old reads which version is needed. Whoever has one that fits comes in. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void anOldGameIsTold(GameTestHelper t) throws ReflectiveOperationException {
        var since = dev.worldkeepers.core.Net.class.getDeclaredField("SINCE");
        since.setAccessible(true);
        var fits = java.util.Set.of(ResourceLocation.parse("worldkeepers:pack/0.3.0"));
        java.util.Set<ResourceLocation> silent = java.util.Set.of();
        String old = dev.worldkeepers.core.Net.refusal(silent, "0.3.0"), known = dev.worldkeepers.core.Net.refusal(fits, "0.3.1");
        t.assertTrue(dev.worldkeepers.core.Net.refusal(fits, "0.3.0") == null, "a game that fits is turned away");
        t.assertTrue(dev.worldkeepers.core.Net.refusal(silent, "0.2.4") == null, "0.2.4 is turned away although it fits");
        t.assertTrue(dev.worldkeepers.core.Net.refusal(java.util.Set.of(ResourceLocation.parse("worldkeepers:pack/" + since.get(null))), (String) since.get(null)) == null, "a newer game is turned away");
        t.assertTrue(old != null && old.contains("0.2.4 or an older one"), "an old game reads: " + old);
        t.assertTrue(known != null && known.contains("Your game has version 0.3.0."), "another version reads: " + known);
        t.succeed();
    }

    /** After a crash the game still says that it runs. Land that is still being made must not keep it from ending. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void aCrashedGameCanEnd(GameTestHelper t) throws ReflectiveOperationException {
        MinecraftServer s = t.getLevel().getServer();
        var map = t.getLevel().getChunkSource().chunkMap;
        var patience = java.util.Arrays.stream(map.getClass().getDeclaredMethods()).filter(m -> m.getName().endsWith("worldkeepers$patience")).findFirst().orElseThrow();
        patience.setAccessible(true);
        var stopped = java.util.Arrays.stream(MinecraftServer.class.getDeclaredFields()).filter(f -> f.getName().equals("stopped")).findFirst().orElseThrow();
        stopped.setAccessible(true);
        java.util.function.BooleanSupplier endless = () -> true, given;
        t.assertTrue(patience.invoke(map, endless) == endless, "a running game gets less time to put land away");
        stopped.setBoolean(s, true);
        try {
            given = (java.util.function.BooleanSupplier) patience.invoke(map, endless);
        } finally {
            stopped.setBoolean(s, false);
        }
        long end = System.currentTimeMillis() + 2000;
        while (given.getAsBoolean() && System.currentTimeMillis() < end) Thread.onSpinWait();
        t.assertTrue(!given.getAsBoolean(), "a crashed game puts land away for ever");
        t.succeed();
    }

    /** The direction of a dodge comes from the client. It must not set how far the dash reaches. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void dodgeReachesNoFartherThanADodge(GameTestHelper t) {
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        double[] reach = {0};
        CombatSystem.Listener seen = new CombatSystem.Listener() {
            @Override
            public void dashed(ServerPlayer who, Vec3 from, Vec3 to) {
                if (who == p) reach[0] = from.distanceTo(to);
            }
        };
        CombatSystem.LISTENERS.add(seen);
        Ride.act(p, new RideNet.Do("dodge", "", 0, new Vec3(1000, 0, 0)));
        CombatSystem.LISTENERS.remove(seen);
        p.server.getPlayerList().remove(p);
        t.assertTrue(reach[0] > 0 && reach[0] < 3.1, "the dash reaches " + reach[0]);
        t.succeed();
    }
}
