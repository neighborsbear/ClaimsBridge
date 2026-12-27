package io.github.neighborsbear.claimsbridge.mixin.smallships;

import com.talhanation.smallships.network.packet.ServerboundEnterCannonBarrelPacket;
import io.github.neighborsbear.claimsbridge.vehicle.Vehicles;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** This packet reaches the entity without the interaction events that land protection listens to. */
@Mixin(value = ServerboundEnterCannonBarrelPacket.class, remap = false)
abstract class EnterCannonBarrelPacketMixin {
    @Shadow(remap = false) public abstract int cannonID();

    @Inject(method = "handler", at = @At("HEAD"), cancellable = true)
    private void claimsBridge$ask(Player player, CallbackInfo ci) {
        Entity target = player.level() instanceof ServerLevel level ? level.getEntity(cannonID()) : null;
        if (target != null && Vehicles.isClickRefused(player, target, InteractionHand.MAIN_HAND)) ci.cancel();
    }
}
