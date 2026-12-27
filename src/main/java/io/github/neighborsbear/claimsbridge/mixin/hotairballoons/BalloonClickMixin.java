package io.github.neighborsbear.claimsbridge.mixin.hotairballoons;

import io.github.neighborsbear.claimsbridge.vehicle.Vehicles;
import io.github.profetgit.hotairballoons.entity.HotAirBalloon;
import io.github.profetgit.hotairballoons.net.BalloonClick;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A click on the envelope skips the interaction events that land protection listens to. */
@Mixin(value = BalloonClick.class, remap = false)
abstract class BalloonClickMixin {
    @Inject(method = "handle", at = @At("HEAD"), cancellable = true)
    private static void claimsBridge$ask(ServerPlayer player, BalloonClick click, CallbackInfo ci) {
        InteractionHand hand = click.offHand() ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        if (player.level().getEntity(click.entityId()) instanceof HotAirBalloon balloon && Vehicles.isClickRefused(player, balloon, hand)) ci.cancel();
    }
}
