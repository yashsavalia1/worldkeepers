package dev.worldkeepers.mixin.skills;

import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** A server without allow-flight throws people out who hang in the air for four seconds. */
@Mixin(ServerGamePacketListenerImpl.class)
public interface RideConnection {
    @Accessor("aboveGroundTickCount")
    void wk$air(int ticks);

    @Accessor("aboveGroundVehicleTickCount")
    void wk$vehicleAir(int ticks);
}
