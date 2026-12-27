package io.github.neighborsbear.claimsbridge.opac;

import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import org.jetbrains.annotations.Nullable;
import xaero.pac.common.claims.api.SpecialClaimOwners;
import xaero.pac.common.claims.player.api.IPlayerChunkClaimAPI;
import xaero.pac.common.server.api.OpenPACServerAPI;

public final class Claims {
    private Claims() {}

    @Nullable
    private static UUID owner(ServerLevel level, ChunkPos chunk) {
        IPlayerChunkClaimAPI claim = OpenPACServerAPI.get(level.getServer()).getServerClaimsManager().get(level.dimension().location(), chunk);
        return claim == null ? null : claim.getPlayerId();
    }

    public static boolean isServerClaim(ServerLevel level, ChunkPos chunk) {
        return SpecialClaimOwners.SERVER.equals(owner(level, chunk));
    }

    public static boolean isPlayerClaim(ServerLevel level, ChunkPos chunk) {
        UUID owner = owner(level, chunk);
        return owner != null && !isSpecial(owner);
    }

    static boolean isSpecial(UUID owner) {
        return SpecialClaimOwners.SERVER.equals(owner) || SpecialClaimOwners.EXPIRED.equals(owner);
    }
}
