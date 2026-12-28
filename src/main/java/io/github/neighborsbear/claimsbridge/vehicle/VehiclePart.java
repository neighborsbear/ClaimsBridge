package io.github.neighborsbear.claimsbridge.vehicle;

import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

/** Something that sits on a vehicle and belongs to whoever owns that vehicle. */
public interface VehiclePart {
    @Nullable
    Entity claimsBridge$vehicle();
}
