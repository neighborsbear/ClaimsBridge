package io.github.neighborsbear.claimsbridge.compat.minecolonies;

import com.minecolonies.api.entity.citizen.AbstractEntityCitizen;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import xaero.pac.common.server.claims.protection.override.api.ChunkAccessOverride;
import xaero.pac.common.server.claims.protection.override.api.ChunkAccessOverrideType;
import xaero.pac.common.server.claims.protection.override.api.IChunkAccessOverriderAPI;
import xaero.pac.common.server.claims.protection.override.api.IChunkAccessOverriderManagerAPI;
import xaero.pac.common.server.player.config.api.v2.IPlayerConfigAPI;

/** Citizens keep working on the land of their own settlement when the server claims it. */
public final class CitizenAccess implements IChunkAccessOverriderAPI {
    public static void register(IChunkAccessOverriderManagerAPI manager) {
        manager.register(new CitizenAccess());
    }

    @Override
    public String getName() {
        return "Open Parties and Claims Bridge: citizens";
    }

    @Override
    public ChunkAccessOverride overrideChunkAccess(ResourceLocation dim, int x, int z, IPlayerConfigAPI claimConfig, Entity accessor,
            UUID accessorId, MinecraftServer server, ChunkAccessOverride current) {
        if (!(accessor instanceof AbstractEntityCitizen citizen) || !citizen.level().dimension().location().equals(dim)) return current;
        int home = citizen.getCitizenColonyHandler().getColonyId();
        return home != 0 && home == Settlements.ownerAt(citizen.level(), new ChunkPos(x, z))
            ? new ChunkAccessOverride(ChunkAccessOverrideType.ALLOW) : current;
    }
}
