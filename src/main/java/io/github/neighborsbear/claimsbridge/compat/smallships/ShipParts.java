package io.github.neighborsbear.claimsbridge.compat.smallships;

import com.talhanation.smallships.world.entity.ship.hitbox.ShipPartEntity;
import net.minecraft.world.entity.Entity;

/** Only touched when Small Ships is installed. */
public final class ShipParts {
    private ShipParts() {}

    /** A click often lands on one of the hull boxes around a ship. */
    public static Entity whole(Entity entity) {
        return ShipPartEntity.resolve(entity);
    }
}
