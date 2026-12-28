package io.github.neighborsbear.claimsbridge.kingdom;

import io.github.neighborsbear.claimsbridge.ClaimsBridge;
import io.github.neighborsbear.claimsbridge.Config;
import io.github.neighborsbear.claimsbridge.compat.colonydynasty.Villages;
import io.github.neighborsbear.claimsbridge.vehicle.Vehicles;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityInvulnerabilityCheckEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Colony Dynasty guards the buildings of its starting kingdom, which is no claim, so Open Parties and Claims stays out
 * of it. This guards what players leave there: moored ships, balloons, carts and animals.
 */
public final class StartingKingdom {
    private StartingKingdom() {}

    public static void register(IEventBus bus) {
        bus.addListener(EventPriority.HIGH, (PlayerInteractEvent.EntityInteract event) -> {
            if (!isRefused(event.getEntity(), event.getTarget())) return;
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
            tell(event.getEntity());
        });
        bus.addListener(EventPriority.HIGH, (PlayerInteractEvent.EntityInteractSpecific event) -> {
            if (!isRefused(event.getEntity(), event.getTarget())) return;
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
            tell(event.getEntity());
        });
        bus.addListener(EventPriority.HIGH, (AttackEntityEvent event) -> {
            if (!isRefused(event.getEntity(), event.getTarget())) return;
            event.setCanceled(true);
            tell(event.getEntity());
        });
        bus.addListener((EntityInvulnerabilityCheckEvent event) -> {
            if (isSafe(event.getEntity(), event.getSource())) event.setInvulnerable(true);
        });
    }

    private static boolean isRefused(Player player, Entity target) {
        return player instanceof ServerPlayer user && Config.GUARD_VEHICLES.get() && !isOperator(user)
            && Vehicles.belongsToSomeone(target) && isInside(target) && !Vehicles.mayUseGuarded(user, target);
    }

    /** Arrows, cannon balls and explosions never ask whether their player may touch the target. */
    private static boolean isSafe(Entity victim, DamageSource source) {
        if (victim.level().isClientSide() || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        Entity attacker = source.getEntity();
        if (victim instanceof Player) {
            return attacker instanceof Player && attacker != victim && !Config.KINGDOM_PVP.get() && isInside(victim);
        }
        if (!(attacker instanceof ServerPlayer) && !source.is(DamageTypeTags.IS_EXPLOSION)) return false;
        return attacker instanceof ServerPlayer player ? isRefused(player, victim)
            : Config.GUARD_VEHICLES.get() && Vehicles.belongsToSomeone(victim) && isInside(victim);
    }

    /** A long ship counts as moored in the kingdom when any end of it lies there. */
    private static boolean isInside(Entity entity) {
        AABB box = Vehicles.whole(entity).getBoundingBox();
        double y = box.getCenter().y;
        return holds(entity, box.getCenter().x, y, box.getCenter().z) || holds(entity, box.minX, y, box.minZ) || holds(entity, box.minX, y, box.maxZ)
            || holds(entity, box.maxX, y, box.minZ) || holds(entity, box.maxX, y, box.maxZ);
    }

    private static boolean holds(Entity entity, double x, double y, double z) {
        return Villages.isStartingKingdom(entity.level(), BlockPos.containing(x, y, z));
    }

    private static boolean isOperator(ServerPlayer player) {
        return player.isCreative() && player.hasPermissions(2);
    }

    private static void tell(Player player) {
        player.displayClientMessage(ClaimsBridge.text("kingdom.not_yours", "This belongs to someone else. The kingdom keeps it safe."), true);
    }
}
