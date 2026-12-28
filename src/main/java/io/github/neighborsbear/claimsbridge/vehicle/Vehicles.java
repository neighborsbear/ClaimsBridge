package io.github.neighborsbear.claimsbridge.vehicle;

import io.github.neighborsbear.claimsbridge.ClaimsBridge;
import io.github.neighborsbear.claimsbridge.Config;
import io.github.neighborsbear.claimsbridge.compat.betterhorses.Carts;
import io.github.neighborsbear.claimsbridge.compat.smallships.ShipParts;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.jetbrains.annotations.Nullable;
import xaero.pac.common.server.api.OpenPACServerAPI;
import xaero.pac.common.server.parties.party.api.IServerPartyAPI;

/** Who owns a boat, ship, balloon or cart, and what that allows on protected land. */
public final class Vehicles {
    public static final TagKey<EntityType<?>> OWNABLE = TagKey.create(Registries.ENTITY_TYPE, ClaimsBridge.id("ownable_vehicles"));
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
        DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, ClaimsBridge.ID);
    /** The shipbuilding addon of this pack writes the builder here when a ship is launched. */
    private static final String SHIPWRIGHT = "shipwright:builder";
    private static final UUID NOBODY = new UUID(0, 0);
    private static final Supplier<AttachmentType<UUID>> OWNER = ATTACHMENTS.register("vehicle_owner",
        () -> AttachmentType.builder(() -> NOBODY).serialize(UUIDUtil.CODEC).build());
    private static final boolean SMALL_SHIPS = ModList.get().isLoaded("smallships");
    private static final boolean BETTER_HORSES = ModList.get().isLoaded("icys_better_horses");

    private Vehicles() {}

    public static void onEntityJoin(EntityJoinLevelEvent event) {
        Entity entity = event.getEntity();
        if (event.getLevel().isClientSide() || event.loadedFromDisk() || !isOwnable(entity) || owner(entity) != null) return;
        ServerPlayer placer = Placing.current();
        if (placer != null) setOwner(entity, placer.getUUID());
    }

    /** Boat covers the ships of Small Ships and of its addons. */
    private static boolean isOwnable(Entity entity) {
        return entity instanceof Boat || entity.getType().is(OWNABLE);
    }

    /** The vehicle that a hull box or a chest on deck is part of, or the entity itself. */
    public static Entity whole(Entity entity) {
        if (entity instanceof VehiclePart part && part.claimsBridge$vehicle() != null) return part.claimsBridge$vehicle();
        return SMALL_SHIPS ? ShipParts.whole(entity) : entity;
    }

    @Nullable
    public static UUID owner(Entity entity) {
        Entity vehicle = whole(entity);
        return vehicle.getExistingData(OWNER)
            .orElseGet(() -> vehicle.getPersistentData().hasUUID(SHIPWRIGHT) ? vehicle.getPersistentData().getUUID(SHIPWRIGHT) : null);
    }

    public static void setOwner(Entity entity, UUID owner) {
        whole(entity).setData(OWNER, owner);
    }

    /** Vehicles with an owner and tamed animals. */
    public static boolean belongsToSomeone(Entity target) {
        return anyOwner(target) != null;
    }

    /** The owner of a vehicle or of a tamed animal. */
    @Nullable
    static UUID anyOwner(Entity target) {
        Entity vehicle = whole(target);
        UUID owner = owner(vehicle);
        return owner != null ? owner : animalOwner(vehicle);
    }


    /** Whether this player may use something that belongs to someone, in a place that guards it for its owner. */
    public static boolean mayUseGuarded(ServerPlayer player, Entity target) {
        Entity vehicle = whole(target);
        UUID owner = anyOwner(vehicle);
        return owner == null || mayUse(player, vehicle, owner) || BETTER_HORSES && Config.HORSE_TRUST.get() && Carts.isTrusted(owner, player);
    }

    @Nullable
    private static UUID animalOwner(Entity entity) {
        return entity instanceof OwnableEntity animal ? animal.getOwnerUUID() : null;
    }

    /** True when the owner rule lets this player use the vehicle whatever the land says. */
    public static boolean mayAlwaysUse(@Nullable Entity user, Entity target) {
        if (!(user instanceof ServerPlayer player) || !Config.OWNERS_KEEP_VEHICLES.get()) return false;
        Entity vehicle = whole(target);
        UUID owner = owner(vehicle);
        return owner != null && mayUse(player, vehicle, owner);
    }

    private static boolean mayUse(ServerPlayer player, Entity vehicle, UUID owner) {
        if (owner.equals(player.getUUID())) return true;
        return Config.PARTY_BOARDS_WITH_OWNER.get() && isAboard(vehicle, owner) && sameParty(player, owner);
    }

    private static boolean isAboard(Entity vehicle, UUID owner) {
        for (Entity passenger : vehicle.getIndirectPassengers()) if (passenger.getUUID().equals(owner)) return true;
        return false;
    }

    private static boolean sameParty(ServerPlayer player, UUID owner) {
        IServerPartyAPI party = OpenPACServerAPI.get(player.server).getPartyManager().getPartyByMember(owner);
        return party != null && party.getMemberInfo(player.getUUID()) != null;
    }

    /**
     * Asks every protection mod about a click that did not come through the vanilla packet, the way vanilla would.
     * True when one of them refuses.
     */
    public static boolean isClickRefused(Player player, Entity target, InteractionHand hand) {
        return CommonHooks.onInteractEntityAt(player, target, player.getEyePosition().subtract(target.position()), hand) != null
            || CommonHooks.onInteractEntity(player, target, hand) != null;
    }
}
