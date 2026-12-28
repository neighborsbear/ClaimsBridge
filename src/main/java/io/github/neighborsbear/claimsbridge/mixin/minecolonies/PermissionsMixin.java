package io.github.neighborsbear.claimsbridge.mixin.minecolonies;

import com.minecolonies.api.colony.permissions.Action;
import com.minecolonies.api.colony.permissions.Rank;
import com.minecolonies.core.colony.Colony;
import com.minecolonies.core.colony.permissions.Permissions;
import io.github.neighborsbear.claimsbridge.Config;
import io.github.neighborsbear.claimsbridge.compat.minecolonies.Settlements;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = Permissions.class, remap = false)
abstract class PermissionsMixin {
    @Shadow @Final private Colony colony;

    @Shadow public abstract Rank getRank(Player player);

    @Inject(method = "hasPermission(Lnet/minecraft/world/entity/player/Player;Lcom/minecolonies/api/colony/permissions/Action;)Z",
        at = @At("HEAD"), cancellable = true)
    private void claimsBridge$visitor(Player player, Action action, CallbackInfoReturnable<Boolean> cir) {
        if (!Config.VISITOR_RULES.get()) return;
        Rank rank = getRank(player);
        // The owner, officers and operators in creative keep the rules of MineColonies.
        if (rank.isColonyManager() || player.isCreative() && player.hasPermissions(2)) return;
        cir.setReturnValue(Settlements.mayVisitor(colony, rank, action));
    }
}
