package io.github.neighborsbear.claimsbridge.mixin.minecolonies;

import com.minecolonies.core.network.messages.server.CreateColonyMessage;
import io.github.neighborsbear.claimsbridge.ClaimsBridge;
import io.github.neighborsbear.claimsbridge.Config;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Stops the request of a player only. Mods can still create settlements through IColonyManager. */
@Mixin(value = CreateColonyMessage.class, remap = false)
abstract class CreateColonyMessageMixin {
    @Inject(method = "onExecute", at = @At("HEAD"), cancellable = true)
    private void claimsBridge$noFounding(IPayloadContext context, ServerPlayer player, CallbackInfo ci) {
        if (!Config.PREVENT_FOUNDING.get() || player.hasPermissions(Config.FOUNDER_PERMISSION_LEVEL.get())) return;
        player.sendSystemMessage(ClaimsBridge.text("settlement.no_founding", "Settlements cannot be founded in this world."));
        ci.cancel();
    }
}
