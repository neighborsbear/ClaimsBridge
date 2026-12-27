package io.github.neighborsbear.claimsbridge.mixin.minecolonies;

import com.minecolonies.core.colony.Colony;
import com.minecolonies.core.util.ChunkDataHelper;
import io.github.neighborsbear.claimsbridge.Config;
import io.github.neighborsbear.claimsbridge.opac.Claims;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ChunkDataHelper.class, remap = false)
abstract class ChunkDataHelperMixin {
    @Inject(method = "tryClaim", at = @At("HEAD"), cancellable = true)
    private static void claimsBridge$tryClaim(ServerLevel level, BlockPos pos, boolean add, Colony colony, boolean force,
            CallbackInfoReturnable<Boolean> cir) {
        if (add && !force && claimsBridge$isTaken(level, new ChunkPos(pos))) cir.setReturnValue(false);
    }

    @Inject(method = "tryClaimBuilding", at = @At("HEAD"), cancellable = true)
    private static void claimsBridge$tryClaimBuilding(ServerLevel level, ChunkPos chunk, boolean add, Colony colony, BlockPos building,
            CallbackInfoReturnable<Boolean> cir) {
        if (add && claimsBridge$isTaken(level, chunk)) cir.setReturnValue(false);
    }

    @Unique
    private static boolean claimsBridge$isTaken(ServerLevel level, ChunkPos chunk) {
        return Config.SETTLEMENTS_SKIP_PLAYER_CLAIMS.get() && Claims.isPlayerClaim(level, chunk);
    }
}
