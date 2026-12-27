package io.github.neighborsbear.claimsbridge.mixin.colonydynasty;

import com.minecolonies.api.colony.IColony;
import io.github.neighborsbear.claimsbridge.Config;
import java.util.Set;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Hides every way to a throne or an office. An empty text is how Colony Dynasty says "do not offer this". */
@Pseudo
@Mixin(targets = "com.neighborsbear.colonydynasty.world.Realm", remap = false)
abstract class RealmMixin {
    @Unique private static final Set<String> claimsBridge$POWER = Set.of("ABDICATE", "SUCCESSOR", "REBEL", "OFFICE", "APPOINT");

    /** In each of these deeds the target is the one who would gain power. */
    @Inject(method = "obstacle", at = @At("HEAD"), cancellable = true)
    private static void claimsBridge$noPower(@Coerce Object data, IColony colony, ServerPlayer actor, UUID target, @Coerce Enum<?> deed,
            CallbackInfoReturnable<Component> cir) {
        if (!Config.PREVENT_THRONES.get() || !claimsBridge$POWER.contains(deed.name())) return;
        ServerPlayer heir = actor.server.getPlayerList().getPlayer(target);
        if (heir == null || !heir.hasPermissions(Config.FOUNDER_PERMISSION_LEVEL.get())) cir.setReturnValue(Component.empty());
    }

    /** A successor named before this rule was on does not inherit either. */
    @Inject(method = "inherit", at = @At("HEAD"), cancellable = true)
    private static void claimsBridge$noInheritance(@Coerce Object data, ServerPlayer king, CallbackInfo ci) {
        if (Config.PREVENT_THRONES.get()) ci.cancel();
    }
}
