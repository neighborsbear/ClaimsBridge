package io.github.neighborsbear.claimsbridge.mixin.smallships;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.talhanation.smallships.api.ShipType;
import com.talhanation.smallships.world.block.DockyardBlockEntity;
import io.github.neighborsbear.claimsbridge.vehicle.Vehicles;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A ship belongs to the player who ordered it, even when they leave before it is finished. */
@Mixin(DockyardBlockEntity.class)
abstract class DockyardBlockEntityMixin {
    @Unique private static final String claimsBridge$KEY = "claims_bridge:builder";
    @Unique private UUID claimsBridge$builder;

    @Inject(method = "startBuildShip", at = @At(value = "INVOKE", remap = false,
        target = "Lcom/talhanation/smallships/world/block/DockyardBlockEntity;syncInventory(Lnet/minecraft/server/level/ServerPlayer;)V"))
    private void claimsBridge$order(ServerPlayer player, ShipType type, Boat.Type wood, CallbackInfo ci) {
        claimsBridge$builder = player.getUUID();
    }

    @WrapOperation(method = "finishBuildShip", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean claimsBridge$launch(Level level, Entity ship, Operation<Boolean> original) {
        if (claimsBridge$builder != null) Vehicles.setOwner(ship, claimsBridge$builder);
        claimsBridge$builder = null;
        return original.call(level, ship);
    }

    @Inject(method = "saveAdditional", at = @At("TAIL"))
    private void claimsBridge$save(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        if (claimsBridge$builder != null) tag.putUUID(claimsBridge$KEY, claimsBridge$builder);
    }

    @Inject(method = "loadAdditional", at = @At("TAIL"))
    private void claimsBridge$load(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        claimsBridge$builder = tag.hasUUID(claimsBridge$KEY) ? tag.getUUID(claimsBridge$KEY) : null;
    }
}
