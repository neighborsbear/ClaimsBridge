package io.github.neighborsbear.claimsbridge.mixin.shipwright;

import com.talhanation.smallships.world.entity.ship.Ship;
import io.github.neighborsbear.claimsbridge.vehicle.VehiclePart;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;

/** Not So Small Ships: a chest or an anchor on the deck belongs to the ship it stands on. */
@Pseudo
@Mixin(targets = "com.neighborsbear.shipwright.deck.DeckBlock", remap = false)
abstract class DeckBlockMixin implements VehiclePart {
    @Shadow(remap = false) public abstract Ship ship();

    @Override
    public Entity claimsBridge$vehicle() {
        return ship();
    }
}
