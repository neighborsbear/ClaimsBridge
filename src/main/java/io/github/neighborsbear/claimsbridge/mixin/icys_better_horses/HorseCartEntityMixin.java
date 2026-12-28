package io.github.neighborsbear.claimsbridge.mixin.icys_better_horses;

import com.llamalad7.mixinextras.sugar.Local;
import icy.betterhorses.net.IHorseData;
import icy.betterhorses.net.entity.HorseCartEntity;
import io.github.neighborsbear.claimsbridge.vehicle.Vehicles;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A cart belongs to the owner of its horse and stays theirs when it is left standing. */
@Mixin(value = HorseCartEntity.class, remap = false)
abstract class HorseCartEntityMixin {
    @Inject(method = "bindTo", at = @At("TAIL"))
    private void claimsBridge$hitched(AbstractHorse horse, CallbackInfo ci) {
        claimsBridge$inherit((HorseCartEntity) (Object) this, horse);
    }

    @Inject(method = "strand", at = @At(value = "INVOKE", target = "Licy/betterhorses/net/entity/HorseCartEntity;mirrorSetup(Lnet/minecraft/world/item/ItemStack;)V"))
    private static void claimsBridge$left(AbstractHorse horse, CallbackInfo ci, @Local HorseCartEntity cart) {
        claimsBridge$inherit(cart, horse);
    }

    /** The key for the cart screen reaches this without the interaction events that land protection listens to. */
    @Inject(method = "openMenu", at = @At("HEAD"), cancellable = true)
    private void claimsBridge$ask(ServerPlayer player, CallbackInfo ci) {
        if (Vehicles.isClickRefused(player, (HorseCartEntity) (Object) this, InteractionHand.MAIN_HAND)) ci.cancel();
    }

    /** Other entities ask this themselves, which is how a guarded place keeps them whole. */
    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    private void claimsBridge$guard(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (((HorseCartEntity) (Object) this).isInvulnerableTo(source)) cir.setReturnValue(false);
    }

    @Unique
    private static void claimsBridge$inherit(HorseCartEntity cart, AbstractHorse horse) {
        UUID owner = IHorseData.of(horse).bh_getOwner();
        if (owner == null) owner = horse.getOwnerUUID();
        if (owner != null && !cart.level().isClientSide()) Vehicles.setOwner(cart, owner);
    }
}
