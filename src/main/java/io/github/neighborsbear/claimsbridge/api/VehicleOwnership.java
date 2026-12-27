package io.github.neighborsbear.claimsbridge.api;

import io.github.neighborsbear.claimsbridge.vehicle.Vehicles;
import java.util.UUID;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

/**
 * For mods that create vehicles in their own way, such as a building site. Vehicles placed from an item and ships
 * built in a Small Ships dockyard get their owner without any help.
 */
public final class VehicleOwnership {
    private VehicleOwnership() {}

    /** The owner, or null. Passing a part of a ship asks the ship. */
    @Nullable
    public static UUID getOwner(Entity vehicle) {
        return Vehicles.owner(vehicle);
    }

    /** Server side only. */
    public static void setOwner(Entity vehicle, UUID owner) {
        Vehicles.setOwner(vehicle, owner);
    }
}
