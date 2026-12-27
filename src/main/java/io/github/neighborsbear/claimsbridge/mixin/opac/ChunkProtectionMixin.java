package io.github.neighborsbear.claimsbridge.mixin.opac;

import io.github.neighborsbear.claimsbridge.vehicle.Vehicles;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import xaero.pac.common.server.IServerData;
import xaero.pac.common.server.claims.protection.ChunkProtection;

/** Every entity check of Open Parties and Claims ends up in this overload. */
@Mixin(ChunkProtection.class)
abstract class ChunkProtectionMixin {
    @Inject(
        method = "onEntityInteraction(Lxaero/pac/common/server/IServerData;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/InteractionHand;ZZZ)Z",
        at = @At("HEAD"), cancellable = true)
    private void claimsBridge$ownVehicle(IServerData<?, ?> serverData, Entity indirect, Entity direct, Entity target, ItemStack held,
            InteractionHand hand, boolean attack, boolean messages, boolean targetExceptions, CallbackInfoReturnable<Boolean> cir) {
        if (Vehicles.mayAlwaysUse(indirect == null ? direct : indirect, target)) cir.setReturnValue(false);
    }
}
