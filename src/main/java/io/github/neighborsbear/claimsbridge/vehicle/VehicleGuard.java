package io.github.neighborsbear.claimsbridge.vehicle;

import io.github.neighborsbear.claimsbridge.ClaimsBridge;
import io.github.neighborsbear.claimsbridge.Config;
import io.github.neighborsbear.claimsbridge.compat.colonydynasty.Villages;
import io.github.neighborsbear.claimsbridge.opac.Claims;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.PlayerRideable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityInvulnerabilityCheckEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Keeps what players leave behind for its owner, where Open Parties and Claims does not. The starting kingdom of Colony
 * Dynasty is no claim, and on a claim the land owner and their party may do anything.
 */
public final class VehicleGuard {
    private VehicleGuard() {}

    public static void register(IEventBus bus) {
        bus.addListener(EventPriority.HIGH, (PlayerInteractEvent.EntityInteract event) -> {
            Component reason = refusal(event.getEntity(), event.getTarget());
            if (reason == null) return;
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
            event.getEntity().displayClientMessage(reason, true);
        });
        bus.addListener(EventPriority.HIGH, (PlayerInteractEvent.EntityInteractSpecific event) -> {
            Component reason = refusal(event.getEntity(), event.getTarget());
            if (reason == null) return;
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
            event.getEntity().displayClientMessage(reason, true);
        });
        bus.addListener(EventPriority.HIGH, (AttackEntityEvent event) -> {
            Component reason = refusal(event.getEntity(), event.getTarget());
            if (reason == null) return;
            event.setCanceled(true);
            event.getEntity().displayClientMessage(reason, true);
        });
        bus.addListener((EntityInvulnerabilityCheckEvent event) -> {
            if (isSafe(event.getEntity(), event.getSource())) event.setInvulnerable(true);
        });
    }

    /** Why this player may not touch the target, or null when they may. */
    @Nullable
    private static Component refusal(Player player, Entity target) {
        if (!(player instanceof ServerPlayer user) || isOperator(user) || !Vehicles.belongsToSomeone(target)
            || Vehicles.mayUseGuarded(user, target)) return null;
        if (isGuardedInKingdom(target)) {
            return ClaimsBridge.text("kingdom.not_yours", "This belongs to someone else. The kingdom keeps it safe.");
        }
        if (isGuestOnClaim(target)) {
            return ClaimsBridge.text("claim.not_yours", "This belongs to someone else. Only they can use it, even on your land.");
        }
        return null;
    }

    private static boolean isGuardedInKingdom(Entity target) {
        boolean guarded = Vehicles.owner(target) != null ? Config.GUARD_VEHICLES.get()
            : Vehicles.belongsToSomeone(target) && Config.GUARD_ANIMALS.get();
        return guarded && isInKingdom(target);
    }

    /** A vehicle or a tamed mount on the claim of another player. On their own claim, the settings of that claim decide. */
    private static boolean isGuestOnClaim(Entity target) {
        Entity vehicle = Vehicles.whole(target);
        boolean guarded = Vehicles.owner(vehicle) != null ? Config.GUARD_FROM_LAND_OWNERS.get()
            : vehicle instanceof PlayerRideable && Config.GUARD_MOUNTS_FROM_LAND_OWNERS.get();
        return guarded && vehicle.level() instanceof ServerLevel level
            && Claims.isPlayerClaim(level, vehicle.chunkPosition())
            && !Vehicles.anyOwner(vehicle).equals(Claims.owner(level, vehicle.chunkPosition()));
    }

    /** Arrows, cannon balls and explosions never ask whether their player may touch the target. */
    private static boolean isSafe(Entity victim, DamageSource source) {
        if (victim.level().isClientSide() || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        Entity attacker = source.getEntity();
        if (victim instanceof Player) {
            return attacker instanceof Player && attacker != victim && !Config.KINGDOM_PVP.get() && isInKingdom(victim);
        }
        if (!(attacker instanceof ServerPlayer) && !source.is(DamageTypeTags.IS_EXPLOSION)) return false;
        return attacker instanceof ServerPlayer player ? refusal(player, victim) != null
            : isGuardedInKingdom(victim);
    }

    /** A long ship counts as moored in the kingdom when any end of it lies there. */
    private static boolean isInKingdom(Entity entity) {
        AABB box = Vehicles.whole(entity).getBoundingBox();
        double y = box.getCenter().y;
        return holds(entity, box.getCenter().x, y, box.getCenter().z) || holds(entity, box.minX, y, box.minZ) || holds(entity, box.minX, y, box.maxZ)
            || holds(entity, box.maxX, y, box.minZ) || holds(entity, box.maxX, y, box.maxZ);
    }

    private static boolean holds(Entity entity, double x, double y, double z) {
        return Villages.isStartingKingdom(entity.level(), BlockPos.containing(x, y, z));
    }

    private static boolean isOperator(ServerPlayer player) {
        return Config.OPERATORS_BYPASS.get() && player.isCreative() && player.hasPermissions(2);
    }
}
