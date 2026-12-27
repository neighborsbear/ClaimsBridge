package io.github.neighborsbear.claimsbridge.compat.minecolonies;

import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.IColonyManager;
import com.minecolonies.api.colony.claim.IChunkClaimData;
import com.minecolonies.api.colony.permissions.Action;
import com.minecolonies.api.colony.permissions.Rank;
import com.minecolonies.api.entity.citizen.AbstractEntityCitizen;
import io.github.neighborsbear.claimsbridge.Config;
import io.github.neighborsbear.claimsbridge.opac.Claims;
import java.util.EnumSet;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** What visitors may do in a settlement. Only touched when MineColonies is installed. */
public final class Settlements {
    /** Running a settlement is never handed out by the lists in the config. */
    private static final Set<Action> MANAGEMENT = EnumSet.of(Action.ACCESS_HUTS, Action.PLACE_HUTS,
        Action.MANAGE_HUTS, Action.EDIT_PERMISSIONS, Action.RALLY_GUARDS, Action.TELEPORT_TO_COLONY, Action.RECEIVE_MESSAGES);
    private static final Set<Action> DESTRUCTIVE = EnumSet.of(Action.BREAK_BLOCKS, Action.PLACE_BLOCKS, Action.BREAK_HUTS,
        Action.PLACE_HUTS, Action.FILL_BUCKET, Action.EXPLODE);

    private Settlements() {}

    public static int ownerAt(Level level, ChunkPos chunk) {
        IChunkClaimData data = IColonyManager.getInstance().getClaimData(level.dimension(), chunk);
        return data == null ? 0 : data.getOwningColony();
    }

    public static boolean isSettlement(ServerLevel level, ChunkPos chunk) {
        int id = ownerAt(level, chunk);
        return id != 0 && IColonyManager.getInstance().getColonyByDimension(id, level.dimension()) != null;
    }

    /** A kingdom is a settlement that the server protects: its center lies on a server claim. */
    public static boolean isKingdom(IColony colony) {
        return colony.getWorld() instanceof ServerLevel level && Claims.isServerClaim(level, new ChunkPos(colony.getCenter()));
    }

    /**
     * Open Parties and Claims shields every entity on a server claim. Citizens and visitors of a kingdom still talk to
     * players there, as far as the settlement allows it.
     */
    public static boolean mayTalk(@Nullable Entity user, Entity target) {
        if (!(user instanceof Player player) || !(target instanceof AbstractEntityCitizen citizen) || !(citizen.level() instanceof ServerLevel level)) return false;
        IColony home = IColonyManager.getInstance().getColonyByDimension(citizen.getCitizenColonyHandler().getColonyId(), level.dimension());
        return home != null && Claims.isServerClaim(level, citizen.chunkPosition()) && ownerAt(level, citizen.chunkPosition()) == home.getID()
            && home.getPermissions().hasPermission(player, Action.RIGHTCLICK_ENTITY);
    }

    /**
     * Decides for everyone who does not run the settlement. The rank counts by its own flags, because MineColonies opens
     * an abandoned settlement to everybody, which would also open an unowned kingdom.
     */
    public static boolean mayVisitor(IColony colony, Rank rank, Action action) {
        boolean kingdom = isKingdom(colony);
        boolean byRank = (rank.getPermissions() & action.getFlag()) != 0;
        if (kingdom && DESTRUCTIVE.contains(action)) return false;
        if (byRank || MANAGEMENT.contains(action)) return byRank;
        if (kingdom) return !rank.isHostile() && Config.KINGDOM_ACTIONS.get().contains(action.name());
        return Config.SETTLEMENT_ACTIONS.get().contains(action.name());
    }
}
