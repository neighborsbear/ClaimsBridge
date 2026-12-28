package io.github.neighborsbear.claimsbridge.opac;

import io.github.neighborsbear.claimsbridge.ClaimsBridge;
import io.github.neighborsbear.claimsbridge.Config;
import io.github.neighborsbear.claimsbridge.compat.colonydynasty.Villages;
import io.github.neighborsbear.claimsbridge.compat.minecolonies.Settlements;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.jetbrains.annotations.Nullable;
import xaero.pac.common.claims.action.api.ClaimingAction;
import xaero.pac.common.server.claims.action.listener.api.IClaimActionListenerAPI;
import xaero.pac.common.server.claims.action.listener.override.api.ClaimActionPermissionOverride;
import xaero.pac.common.server.claims.action.listener.override.api.ClaimActionPermissionOverrideType;
import xaero.pac.common.server.claims.api.IServerClaimsManagerAPI;

/** Settlements and villages belong to nobody, so players cannot claim them. Server claims are not affected. */
public final class SettlementClaimGuard implements IClaimActionListenerAPI {
    public static final TagKey<Structure> UNCLAIMABLE = TagKey.create(Registries.STRUCTURE, ClaimsBridge.id("unclaimable"));

    @Override
    public String getName() {
        return "Open Parties and Claims Bridge: settlements";
    }

    @Override
    public ClaimActionPermissionOverride overrideClaimingActionPermission(UUID playerId, ResourceLocation dim, int x, int z,
            ClaimingAction action, IServerClaimsManagerAPI claims, ClaimActionPermissionOverride current, MinecraftServer server) {
        if (action != ClaimingAction.CLAIM || Claims.isSpecial(playerId)) return current;
        ServerLevel level = server.getLevel(ResourceKey.create(Registries.DIMENSION, dim));
        Component reason = level == null ? null : refusal(level, new ChunkPos(x, z));
        return reason == null ? current : new ClaimActionPermissionOverride(ClaimActionPermissionOverrideType.FORBID, reason);
    }

    @Nullable
    private static Component refusal(ServerLevel level, ChunkPos chunk) {
        if (Config.PREVENT_SETTLEMENT_CLAIMS.get() && ClaimsBridge.hasMineColonies() && Settlements.isSettlement(level, chunk)) {
            return ClaimsBridge.text("claim.settlement", "This land belongs to a settlement and cannot be claimed.");
        }
        if (Config.PREVENT_SETTLEMENT_CLAIMS.get() && isVillage(level, chunk)) {
            return ClaimsBridge.text("claim.structure", "This land is a village and cannot be claimed.");
        }
        if (Config.PREVENT_STRUCTURE_CLAIMS.get()) {
            Registry<Structure> structures = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
            if (!level.structureManager().startsForStructure(chunk, s -> structures.wrapAsHolder(s).is(UNCLAIMABLE)).isEmpty()) {
                return ClaimsBridge.text("claim.structure", "This land is a village and cannot be claimed.");
            }
        }
        return null;
    }

    /** Also covers the ground between the houses, where a village may still build. */
    private static boolean isVillage(ServerLevel level, ChunkPos chunk) {
        BlockPos middle = chunk.getMiddleBlockPosition(level.getSeaLevel());
        return Villages.isStartingKingdom(level, middle) || Villages.isVillage(level, middle);
    }

    @Override
    public void handleSuccessfulClaimingAction(UUID playerId, ResourceLocation dim, int x, int z, ClaimingAction action,
            IServerClaimsManagerAPI claims, MinecraftServer server) {}
}
