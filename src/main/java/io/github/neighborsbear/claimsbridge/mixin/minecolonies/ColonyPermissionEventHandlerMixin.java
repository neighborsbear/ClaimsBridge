package io.github.neighborsbear.claimsbridge.mixin.minecolonies;

import com.minecolonies.core.colony.permissions.ColonyPermissionEventHandler;
import io.github.neighborsbear.claimsbridge.vehicle.Vehicles;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ColonyPermissionEventHandler.class, remap = false)
abstract class ColonyPermissionEventHandlerMixin {
    @Inject(method = "on(Lnet/neoforged/neoforge/event/entity/player/PlayerInteractEvent$EntityInteract;)V", at = @At("HEAD"), cancellable = true)
    private void claimsBridge$interact(PlayerInteractEvent.EntityInteract event, CallbackInfo ci) {
        if (Vehicles.mayAlwaysUse(event.getEntity(), event.getTarget())) ci.cancel();
    }

    @Inject(method = "on(Lnet/neoforged/neoforge/event/entity/player/PlayerInteractEvent$EntityInteractSpecific;)V", at = @At("HEAD"), cancellable = true)
    private void claimsBridge$interactAt(PlayerInteractEvent.EntityInteractSpecific event, CallbackInfo ci) {
        if (Vehicles.mayAlwaysUse(event.getEntity(), event.getTarget())) ci.cancel();
    }

    @Inject(method = "on(Lnet/neoforged/neoforge/event/entity/player/AttackEntityEvent;)V", at = @At("HEAD"), cancellable = true)
    private void claimsBridge$attack(AttackEntityEvent event, CallbackInfo ci) {
        if (Vehicles.mayAlwaysUse(event.getEntity(), event.getTarget())) ci.cancel();
    }
}
