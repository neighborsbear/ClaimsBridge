package io.github.neighborsbear.claimsbridge.gametest;

import com.minecolonies.api.colony.ICitizenData;
import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.IColonyManager;
import com.minecolonies.api.colony.permissions.Action;
import com.minecolonies.api.entity.citizen.AbstractEntityCitizen;
import com.mojang.authlib.GameProfile;
import com.talhanation.smallships.network.packet.ServerboundDockyardBuildPacket;
import com.talhanation.smallships.network.packet.ServerboundDockyardRenamePacket;
import com.talhanation.smallships.network.packet.ServerboundOpenShipScreenPacket;
import com.talhanation.smallships.world.block.DockyardBlockEntity;
import com.talhanation.smallships.world.entity.projectile.CannonBallEntity;
import com.talhanation.smallships.world.entity.ship.CogEntity;
import com.talhanation.smallships.world.entity.ship.Ship;
import com.talhanation.smallships.world.entity.ship.hitbox.ShipPartEntity;
import icy.betterhorses.net.inventory.GearSlot;
import icy.betterhorses.net.IHorseData;
import icy.betterhorses.net.ModItems;
import icy.betterhorses.net.entity.HorseCartEntity;
import io.github.neighborsbear.claimsbridge.Config;
import io.github.neighborsbear.claimsbridge.api.VehicleOwnership;
import io.github.neighborsbear.claimsbridge.vehicle.Vehicles;
import io.github.profetgit.hotairballoons.entity.HotAirBalloon;
import io.github.profetgit.hotairballoons.net.BalloonClick;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.structures.BuriedTreasurePieces;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import xaero.pac.common.claims.api.SpecialClaimOwners;
import xaero.pac.common.claims.result.api.ClaimResult;
import xaero.pac.common.server.api.OpenPACServerAPI;
import xaero.pac.common.server.claims.api.IServerClaimsManagerAPI;
import xaero.pac.common.server.parties.party.api.IServerPartyAPI;

/** Every test has its own batch, because claims and settlements reach far beyond the test area. */
@GameTestHolder("claims_bridge")
@PrefixGameTestTemplate(false)
public final class BridgeTests {
    private static final String EMPTY = "empty";
    private static int players;

    // ---- helpers ----

    private static ServerPlayer player(GameTestHelper helper, BlockPos at) {
        ServerLevel level = helper.getLevel();
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "tester" + ++players), false);
        ServerPlayer player = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        net.neoforged.neoforge.network.registration.NetworkRegistry.configureMockConnection(connection);
        level.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
        player.setGameMode(GameType.SURVIVAL);
        Vec3 spot = Vec3.atBottomCenterOf(helper.absolutePos(at));
        player.teleportTo(level, spot.x, spot.y, spot.z, 0, 0);
        return player;
    }

    private static IServerClaimsManagerAPI claims(GameTestHelper helper) {
        return OpenPACServerAPI.get(helper.getLevel().getServer()).getServerClaimsManager();
    }

    /** Claims everything around the test for one owner, or frees it when the owner is null. */
    private static void claimAround(GameTestHelper helper, UUID owner, int radius) {
        ChunkPos center = new ChunkPos(helper.absolutePos(BlockPos.ZERO));
        ResourceLocation dim = helper.getLevel().dimension().location();
        ChunkPos.rangeClosed(center, radius).forEach(c -> {
            if (owner == null) claims(helper).unclaim(dim, c.x, c.z);
            else claims(helper).claim(dim, owner, -1, c.x, c.z, false);
        });
    }

    private static void floor(GameTestHelper helper, int radius, Block block) {
        BlockPos.betweenClosed(-radius, 0, -radius, radius, 0, radius).forEach(p -> helper.setBlock(p, block));
    }

    private static IColony colony(GameTestHelper helper, ServerPlayer owner) {
        IColony colony = IColonyManager.getInstance().createColony(helper.getLevel(), helper.absolutePos(new BlockPos(1, 1, 1)), owner, "Test", "Colonial");
        helper.assertTrue(colony != null, "settlement was not created");
        return colony;
    }

    private static void finish(GameTestHelper helper, IColony colony, ServerPlayer... all) {
        if (colony != null) IColonyManager.getInstance().deleteColonyByWorld(colony.getID(), false, helper.getLevel());
        claimAround(helper, null, 6);
        for (ServerPlayer p : all) helper.getLevel().getServer().getPlayerList().remove(p);
        helper.succeed();
    }

    private static boolean canBreak(GameTestHelper helper, ServerPlayer player, BlockPos at) {
        helper.setBlock(at, Blocks.STONE);
        player.gameMode.destroyBlock(helper.absolutePos(at));
        return !helper.getBlockState(at).is(Blocks.STONE);
    }

    private static void use(ServerPlayer player, ItemStack stack, Vec3 at) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.lookAt(EntityAnchorArgument.Anchor.EYES, at);
        player.gameMode.useItem(player, player.level(), stack, InteractionHand.MAIN_HAND);
    }

    private static <T extends Entity> T nearest(GameTestHelper helper, Class<T> type) {
        AABB area = new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(40);
        List<T> found = helper.getLevel().getEntitiesOfClass(type, area);
        helper.assertTrue(!found.isEmpty(), "no " + type.getSimpleName() + " appeared");
        return found.stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(helper.absoluteVec(Vec3.ZERO)))).orElseThrow();
    }

    private static boolean refused(ServerPlayer player, Entity target) {
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        return Vehicles.isClickRefused(player, target, InteractionHand.MAIN_HAND);
    }

    // ---- settlements ----

    @GameTest(template = EMPTY, batch = "claiming", timeoutTicks = 400)
    public static void settlementLandCannotBeClaimed(GameTestHelper helper) {
        ServerPlayer admin = player(helper, new BlockPos(2, 1, 2));
        ServerPlayer player = player(helper, new BlockPos(3, 1, 2));
        ServerLevel level = helper.getLevel();
        ResourceLocation dim = level.dimension().location();
        ChunkPos here = player.chunkPosition();

        ClaimResult<?> free = claims(helper).tryToClaim(dim, player.getUUID(), -1, dim, here.x, here.z, here.x, here.z, false);
        helper.assertTrue(free.getResultType() == ClaimResult.Type.SUCCESSFUL_CLAIM, "free land: " + free.getResultType());

        IColony colony = colony(helper, admin);
        helper.assertTrue(IColonyManager.getInstance().getColonyByPosFromWorld(level, player.blockPosition()) == null,
            "the settlement took land that a player had claimed");
        helper.assertTrue(IColonyManager.getInstance().getColonyByPosFromWorld(level, player.blockPosition().offset(16, 0, 0)) != null,
            "the settlement did not take free land");

        ClaimResult<?> taken = claims(helper).tryToClaim(dim, player.getUUID(), -1, dim, here.x, here.z, here.x + 1, here.z, false);
        helper.assertTrue(taken.getResultType() == ClaimResult.Type.ADDON_FORBIDS, "settlement land: " + taken.getResultType());
        finish(helper, colony, admin, player);
    }

    @GameTest(template = EMPTY, batch = "village", timeoutTicks = 400)
    public static void villageLandCannotBeClaimed(GameTestHelper helper) {
        ServerPlayer player = player(helper, new BlockPos(2, 1, 2));
        ServerLevel level = helper.getLevel();
        ResourceLocation dim = level.dimension().location();
        ChunkPos here = player.chunkPosition();
        Structure village = level.registryAccess().registryOrThrow(Registries.STRUCTURE).getOrThrow(BuiltinStructures.VILLAGE_PLAINS);
        ChunkAccess chunk = level.getChunk(here.x, here.z);
        PiecesContainer pieces = new PiecesContainer(List.of(new BuriedTreasurePieces.BuriedTreasurePiece(player.blockPosition())));
        chunk.setStartForStructure(village, new StructureStart(village, here, 0, pieces));
        chunk.addReferenceForStructure(village, here.toLong());

        ClaimResult<?> taken = claims(helper).tryToClaim(dim, player.getUUID(), -1, dim, here.x, here.z, here.x, here.z, false);
        helper.assertTrue(taken.getResultType() == ClaimResult.Type.ADDON_FORBIDS, "village land: " + taken.getResultType());
        ClaimResult<?> free = claims(helper).tryToClaim(dim, player.getUUID(), -1, dim, here.x, here.z, here.x + 1, here.z, false);
        helper.assertTrue(free.getResultType() == ClaimResult.Type.SUCCESSFUL_CLAIM, "land next to the village: " + free.getResultType());
        finish(helper, null, player);
    }

    @GameTest(template = EMPTY, batch = "raiding", timeoutTicks = 400)
    public static void settlementsCanBeRaidedButNotManaged(GameTestHelper helper) {
        ServerPlayer admin = player(helper, new BlockPos(2, 1, 2));
        ServerPlayer raider = player(helper, new BlockPos(3, 1, 2));
        IColony colony = colony(helper, admin);
        for (Action a : List.of(Action.OPEN_CONTAINER, Action.ATTACK_CITIZEN, Action.BREAK_BLOCKS, Action.PLACE_BLOCKS, Action.RIGHTCLICK_ENTITY)) {
            helper.assertTrue(colony.getPermissions().hasPermission(raider, a), "a raider may not " + a);
        }
        for (Action a : List.of(Action.MANAGE_HUTS, Action.EDIT_PERMISSIONS, Action.ACCESS_HUTS, Action.PLACE_HUTS)) {
            helper.assertFalse(colony.getPermissions().hasPermission(raider, a), "a raider may " + a);
        }
        helper.assertTrue(canBreak(helper, raider, new BlockPos(4, 1, 2)), "a raider could not break a block");
        finish(helper, colony, admin, raider);
    }

    @GameTest(template = EMPTY, batch = "kingdom", timeoutTicks = 400)
    public static void kingdomCannotBeBroken(GameTestHelper helper) {
        ServerPlayer admin = player(helper, new BlockPos(2, 1, 2));
        ServerPlayer visitor = player(helper, new BlockPos(3, 1, 2));
        ServerPlayer friend = player(helper, new BlockPos(3, 1, 3));
        IColony colony = colony(helper, admin);
        // Only the center is claimed, so this also checks the protection by MineColonies on its own.
        claimAround(helper, SpecialClaimOwners.SERVER, 0);
        colony.getPermissions().addPlayer(friend.getGameProfile(), colony.getPermissions().getRankFriend());
        ICitizenData data = colony.getCitizenManager().spawnOrCreateCivilian(null, helper.getLevel(), List.of(helper.absolutePos(new BlockPos(1, 1, 1))), true);
        helper.runAfterDelay(10, () -> {
            AbstractEntityCitizen citizen = data.getEntity().orElse(null);
            helper.assertTrue(citizen != null, "no citizen");
            helper.assertFalse(refused(visitor, citizen), "a visitor cannot talk to a citizen");
            helper.assertTrue(CommonHooks.onPlayerAttackTarget(visitor, citizen) == false, "a visitor can attack a citizen of the kingdom");
            BlockPos outside = new BlockPos(4 + 32, 1, 2);
            for (int round = 0; round < 2; round++) {
                for (ServerPlayer p : List.of(visitor, friend)) {
                    helper.assertTrue(colony.getPermissions().hasPermission(p, Action.RIGHTCLICK_ENTITY), "a visitor may not talk to citizens");
                    helper.assertFalse(colony.getPermissions().hasPermission(p, Action.OPEN_CONTAINER) && p == visitor, "a visitor may open chests");
                    helper.assertFalse(canBreak(helper, p, new BlockPos(4, 1, 2)), "a block broke in the kingdom, round " + round);
                    helper.assertFalse(canBreak(helper, p, outside), "a block broke at the edge of the kingdom, round " + round);
                }
                // MineColonies opens a settlement without owner and officers to everybody. A kingdom has to stay closed.
                colony.getPermissions().setOwnerAbandoned();
            }
            finish(helper, colony, admin, visitor, friend);
        });
    }

    // ---- vehicles ----

    @GameTest(template = EMPTY, batch = "balloon", timeoutTicks = 400)
    public static void balloonKnowsItsOwner(GameTestHelper helper) {
        floor(helper, 6, Blocks.STONE);
        ServerPlayer lord = player(helper, new BlockPos(5, 1, 5));
        ServerPlayer pilot = player(helper, new BlockPos(0, 1, 0));
        ServerPlayer other = player(helper, new BlockPos(0, 1, 1));
        ItemStack item = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("hotairballoons:hot_air_balloon")));
        helper.assertFalse(item.isEmpty(), "balloon item not found");
        use(pilot, item, helper.absoluteVec(new Vec3(2.5, 1, 2.5)));
        HotAirBalloon balloon = nearest(helper, HotAirBalloon.class);
        helper.assertTrue(pilot.getUUID().equals(VehicleOwnership.getOwner(balloon)), "the balloon has no owner");

        helper.assertFalse(refused(other, balloon), "refused in the wilderness");
        claimAround(helper, lord.getUUID(), 2);
        helper.assertTrue(refused(other, balloon), "a stranger can use the balloon on claimed land");
        helper.assertFalse(refused(pilot, balloon), "the owner cannot use the balloon on claimed land");
        helper.assertTrue(refused(lord, balloon), "the land owner can use the balloon of a guest");
        helper.assertFalse(balloon.hurt(helper.getLevel().damageSources().playerAttack(lord), 100), "the land owner can break the balloon of a guest");
        Config.GUARD_FROM_LAND_OWNERS.set(false);
        helper.assertFalse(refused(lord, balloon), "the setting does not give the land owner the balloon");
        Config.GUARD_FROM_LAND_OWNERS.set(true);
        pilot.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COAL));
        helper.assertFalse(Vehicles.isClickRefused(pilot, balloon, InteractionHand.MAIN_HAND), "the owner cannot refuel on claimed land");
        pilot.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);

        BalloonClick.handle(other, new BalloonClick(balloon.getId(), false));
        helper.assertTrue(other.getVehicle() == null, "a click on the envelope got around the claim");
        BalloonClick.handle(pilot, new BalloonClick(balloon.getId(), false));
        helper.assertTrue(pilot.getVehicle() == balloon, "the owner could not board through the envelope");

        IServerPartyAPI party = OpenPACServerAPI.get(pilot.server).getPartyManager().createPartyForOwner(pilot);
        party.addMember(other.getUUID(), null, other.getGameProfile().getName());
        helper.assertFalse(refused(other, balloon), "a party member cannot board with the owner");
        pilot.stopRiding();
        helper.assertTrue(refused(other, balloon), "a party member can take the balloon without its owner");
        claimAround(helper, null, 2);
        claimAround(helper, pilot.getUUID(), 2);
        helper.assertFalse(refused(other, balloon), "the party lost its rights on the land of the balloon's owner");
        balloon.discard();
        finish(helper, null, lord, pilot, other);
    }

    @GameTest(template = EMPTY, batch = "ship", timeoutTicks = 400)
    public static void shipKnowsItsOwner(GameTestHelper helper) {
        floor(helper, 12, Blocks.WATER);
        BlockPos.betweenClosed(-12, -1, -12, 12, -1, 12).forEach(p -> helper.setBlock(p, Blocks.STONE));
        ServerPlayer lord = player(helper, new BlockPos(5, 1, 5));
        ServerPlayer captain = player(helper, new BlockPos(0, 1, 0));
        ServerPlayer other = player(helper, new BlockPos(0, 1, 1));
        ItemStack item = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("smallships:oak_cog")));
        helper.assertFalse(item.isEmpty(), "ship item not found");
        use(captain, item, helper.absoluteVec(new Vec3(2.5, 1, 2.5)));
        CogEntity ship = nearest(helper, CogEntity.class);
        helper.assertTrue(captain.getUUID().equals(VehicleOwnership.getOwner(ship)), "the ship has no owner");
        claimAround(helper, lord.getUUID(), 2);

        helper.runAfterDelay(5, () -> {
            ShipPartEntity part = nearest(helper, ShipPartEntity.class);
            helper.assertTrue(refused(other, ship) && refused(other, part), "a stranger can use the ship on claimed land");
            helper.assertFalse(refused(captain, ship) || refused(captain, part), "the owner cannot use the ship on claimed land");
            helper.assertTrue(refused(lord, ship) && refused(lord, part), "the land owner can use the ship of a guest");
            new ServerboundOpenShipScreenPacket(ship.getUUID(), 0).handler(lord);
            helper.assertTrue(lord.containerMenu == lord.inventoryMenu, "the land owner opened the hold of a guest");

            AbstractContainerMenu none = other.containerMenu;
            new ServerboundOpenShipScreenPacket(ship.getUUID(), 0).handler(other);
            helper.assertTrue(other.containerMenu == none, "a stranger opened the hold with a packet");
            AbstractContainerMenu before = captain.containerMenu;
            new ServerboundOpenShipScreenPacket(ship.getUUID(), 0).handler(captain);
            helper.assertTrue(captain.containerMenu != before, "the owner could not open the hold");
            ship.discard();
            finish(helper, null, lord, captain, other);
        });
    }

    @GameTest(template = EMPTY, batch = "dockyard", timeoutTicks = 400)
    public static void dockyardShipBelongsToItsBuilder(GameTestHelper helper) {
        for (int y = -2; y <= 0; y++) floorAt(helper, y, 26, y == -2 ? Blocks.STONE : Blocks.WATER);
        BlockPos.betweenClosed(-26, 1, -26, 26, 8, 26).forEach(p -> helper.setBlock(p, Blocks.AIR));
        BlockPos at = new BlockPos(0, 1, 0);
        helper.setBlock(at, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("smallships:dockyard")));
        ServerPlayer builder = player(helper, new BlockPos(1, 1, 0));
        ServerPlayer other = player(helper, new BlockPos(0, 1, 1));
        builder.setGameMode(GameType.CREATIVE);
        DockyardBlockEntity yard = helper.getBlockEntity(at);
        BlockPos pos = helper.absolutePos(at);
        ServerboundDockyardBuildPacket order = new ServerboundDockyardBuildPacket(pos, ResourceLocation.parse("smallships:cog"), Boat.Type.OAK.ordinal());

        order.handler(builder);
        helper.assertFalse(yard.isBusy(), "the dockyard took an order without its screen open");
        builder.openMenu(yard);
        order.handler(builder);
        helper.assertTrue(yard.isBusy(), "the dockyard did not start");
        helper.runAfterDelay(40, () -> {
            Ship ship = nearest(helper, Ship.class);
            helper.assertTrue(builder.getUUID().equals(VehicleOwnership.getOwner(ship)), "the built ship has no owner");
            // The ship lies on the builder's land, the stranger uses a dockyard next to it.
            ChunkPos berth = ship.chunkPosition();
            claims(helper).claim(helper.getLevel().dimension().location(), builder.getUUID(), -1, berth.x, berth.z, false);
            other.openMenu(yard);
            new ServerboundDockyardRenamePacket(pos, "stolen").handler(other);
            helper.assertFalse(ship.getName().getString().equals("stolen"), "a stranger changed the ship from a dockyard");
            new ServerboundDockyardRenamePacket(pos, "mine").handler(builder);
            helper.assertTrue(ship.getName().getString().equals("mine"), "the owner could not rename the ship");
            ship.discard();
            finish(helper, null, builder, other);
        });
    }

    private static void floorAt(GameTestHelper helper, int y, int radius, Block block) {
        BlockPos.betweenClosed(-radius, y, -radius, radius, y, radius).forEach(p -> helper.setBlock(p, block));
    }

    @GameTest(template = EMPTY, batch = "cannon", timeoutTicks = 400)
    public static void cannonBallsRespectClaims(GameTestHelper helper) {
        ServerPlayer gunner = player(helper, new BlockPos(0, 1, 0));
        BlockPos wall = new BlockPos(4, 3, 4);
        helper.setBlock(wall, Blocks.DIRT);
        helper.setBlock(wall.above(), Blocks.DIRT);
        claimAround(helper, SpecialClaimOwners.SERVER, 2);
        fire(helper, gunner, wall);
        helper.runAfterDelay(20, () -> {
            helper.assertBlockPresent(Blocks.DIRT, wall);
            helper.assertBlockPresent(Blocks.DIRT, wall.above());
            claimAround(helper, null, 2);
            fire(helper, gunner, wall);
        });
        helper.runAfterDelay(40, () -> {
            helper.assertBlockNotPresent(Blocks.DIRT, wall);
            finish(helper, null, gunner);
        });
    }

    private static void fire(GameTestHelper helper, ServerPlayer gunner, BlockPos wall) {
        CannonBallEntity ball = new CannonBallEntity(helper.getLevel());
        ball.setOwner(gunner);
        Vec3 target = Vec3.atCenterOf(helper.absolutePos(wall));
        ball.moveTo(target.x, target.y, target.z - 3);
        ball.setDeltaMovement(0, 0, 1);
        helper.getLevel().addFreshEntity(ball);
    }

    // ---- carts ----

    @GameTest(template = EMPTY, batch = "cart", timeoutTicks = 400)
    public static void cartStaysWithItsOwner(GameTestHelper helper) {
        floor(helper, 6, Blocks.STONE);
        ServerPlayer lord = player(helper, new BlockPos(5, 1, 5));
        ServerPlayer driver = player(helper, new BlockPos(0, 1, 0));
        ServerPlayer other = player(helper, new BlockPos(0, 1, 1));
        HorseCartEntity cart = leaveCart(helper, driver);
        helper.assertTrue(driver.getUUID().equals(VehicleOwnership.getOwner(cart)), "the cart left standing has no owner");

        helper.assertTrue(opens(other, cart), "nobody can loot a cart in the wilderness");
        claimAround(helper, lord.getUUID(), 2);
        helper.assertFalse(opens(other, cart), "a stranger opened the cart on claimed land");
        helper.assertTrue(opens(driver, cart), "the owner could not open the cart on claimed land");
        helper.assertFalse(opens(lord, cart), "the land owner opened the cart of a guest");
        Horse horse = helper.spawn(EntityType.HORSE, new BlockPos(3, 1, 3));
        helper.assertFalse(refused(lord, horse), "the land owner cannot use a wild horse");
        horse.tameWithName(driver);
        helper.assertTrue(refused(lord, horse), "the land owner can take the horse of a guest");
        helper.assertFalse(refused(driver, horse), "the rider cannot get back on the horse");
        Config.GUARD_MOUNTS_FROM_LAND_OWNERS.set(false);
        helper.assertFalse(refused(lord, horse), "the setting does not give the land owner the horse");
        Config.GUARD_MOUNTS_FROM_LAND_OWNERS.set(true);
        horse.discard();
        cart.discard();
        finish(helper, null, lord, driver, other);
    }

    /** A horse with a cart and a chest that has just let go of both. */
    private static HorseCartEntity leaveCart(GameTestHelper helper, ServerPlayer driver) {
        Horse horse = helper.spawn(EntityType.HORSE, new BlockPos(3, 1, 3));
        horse.tameWithName(driver);
        IHorseData data = IHorseData.of(horse);
        data.bh_setOwner(driver.getUUID());
        data.bh_getGearContainer().setItem(GearSlot.STABILIZER.ordinal(), new ItemStack(ModItems.HORSE_CART));
        data.bh_setCartChest(new ItemStack(Items.CHEST));
        HorseCartEntity.strand(horse);
        horse.discard();
        return nearest(helper, HorseCartEntity.class);
    }

    private static boolean opens(ServerPlayer player, HorseCartEntity cart) {
        player.closeContainer();
        cart.openMenu(player);
        boolean open = player.containerMenu != player.inventoryMenu;
        player.closeContainer();
        return open;
    }

    // ---- starting kingdom ----

    /** Needs Colony Dynasty, and also tries the deck of Not So Small Ships when that is there. */
    @GameTest(template = EMPTY, batch = "start", timeoutTicks = 400)
    public static void startingKingdomKeepsWhatPlayersLeave(GameTestHelper helper) throws Exception {
        if (!ModList.get().isLoaded("colonydynasty")) {
            helper.succeed();
            return;
        }
        floor(helper, 12, Blocks.WATER);
        BlockPos.betweenClosed(-12, -1, -12, 12, -1, 12).forEach(p -> helper.setBlock(p, Blocks.STONE));
        ServerPlayer captain = player(helper, new BlockPos(0, 1, 0));
        ServerPlayer other = player(helper, new BlockPos(0, 1, 1));
        use(captain, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("smallships:oak_cog"))), helper.absoluteVec(new Vec3(2.5, 1, 2.5)));
        CogEntity ship = nearest(helper, CogEntity.class);
        Horse horse = helper.spawn(EntityType.HORSE, new BlockPos(-6, 1, -6));
        horse.tameWithName(captain);
        HorseCartEntity cart = leaveCart(helper, captain);
        Boat stray = helper.spawn(EntityType.BOAT, new BlockPos(-6, 1, 6));
        boolean decks = ModList.get().isLoaded("shipwright");

        helper.runAfterDelay(5, () -> {
            if (decks) {
                captain.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.CHEST, 64));
                captain.setShiftKeyDown(true);
                // Masts and seats block some spots.
                for (int x = -2; x <= 2; x++) CommonHooks.onInteractEntityAt(captain, ship, new Vec3(x, 1, 0), InteractionHand.MAIN_HAND);
                captain.setShiftKeyDown(false);
                captain.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            }
        });
        // New players cannot be hurt for the first 60 ticks.
        helper.runAfterDelay(70, () -> {
            helper.assertFalse(refused(other, ship) || refused(other, horse), "guarded outside the kingdom");
            helper.getLevel().getServer().setPvpAllowed(true);
            foundKingdom(helper, true);
            try {
                List<Entity> mine = new ArrayList<>(List.of(ship, nearest(helper, ShipPartEntity.class), horse, cart));
                if (decks) mine.add(helper.getLevel().getEntities((Entity) null, new AABB(ship.blockPosition()).inflate(20),
                    e -> EntityType.getKey(e.getType()).toString().equals("shipwright:deck_block")).stream().findFirst()
                    .orElseThrow(() -> new GameTestAssertException("no chest on the deck")));
                for (Entity e : mine) {
                    String name = EntityType.getKey(e.getType()).toString();
                    helper.assertTrue(refused(other, e), "a stranger can use " + name);
                    helper.assertFalse(refused(captain, e), "the owner cannot use " + name);
                    helper.assertFalse(CommonHooks.onPlayerAttackTarget(other, e), "a stranger can hit " + name);
                    helper.assertTrue(CommonHooks.onPlayerAttackTarget(captain, e), "the owner cannot take back " + name);
                    helper.assertFalse(e.hurt(helper.getLevel().damageSources().playerAttack(other), 1), "a stranger can damage " + name);
                    helper.assertFalse(e.hurt(helper.getLevel().damageSources().explosion(null, null), 1), "an explosion damages " + name);
                }
                AbstractContainerMenu none = other.containerMenu;
                new ServerboundOpenShipScreenPacket(ship.getUUID(), 0).handler(other);
                helper.assertTrue(other.containerMenu == none, "a stranger opened the hold with a packet");
                helper.assertFalse(opens(other, cart), "a stranger opened the cart");
                helper.assertTrue(opens(captain, cart), "the owner could not open the cart");
                helper.assertFalse(refused(other, stray), "nobody can use a boat without owner");
                helper.assertFalse(captain.hurt(helper.getLevel().damageSources().playerAttack(other), 1), "players can fight in the kingdom");

                ResourceLocation dim = helper.getLevel().dimension().location();
                ChunkPos here = other.chunkPosition();
                ClaimResult<?> taken = claims(helper).tryToClaim(dim, other.getUUID(), -1, dim, here.x, here.z, here.x, here.z, false);
                helper.assertTrue(taken.getResultType() == ClaimResult.Type.ADDON_FORBIDS, "kingdom land: " + taken.getResultType());
            } finally {
                foundKingdom(helper, false);
            }
            helper.assertTrue(captain.hurt(helper.getLevel().damageSources().playerAttack(other), 1), "players cannot fight in the wilderness");
            for (Entity e : List.of(ship, horse, cart, stray)) e.discard();
            finish(helper, null, captain, other);
        });
    }

    /** Colony Dynasty only picks a place for its kingdom when a world is made, so the test writes one into its save. */
    private static void foundKingdom(GameTestHelper helper, boolean here) {
        try {
            Class<?> data = Class.forName("com.neighborsbear.colonydynasty.world.WorldData");
            Object world = data.getMethod("get", MinecraftServer.class).invoke(null, helper.getLevel().getServer());
            CompoundTag tag = new CompoundTag();
            if (here) {
                ChunkPos at = new ChunkPos(helper.absolutePos(BlockPos.ZERO));
                tag.putInt("x", at.x);
                tag.putInt("z", at.z);
                tag.putString("scale", "village");
            }
            var field = data.getDeclaredField("kingdom");
            field.setAccessible(true);
            field.set(world, tag);
            Class.forName("com.neighborsbear.colonydynasty.world.Kingdom").getMethod("load", ServerLevel.class).invoke(null, helper.getLevel());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
