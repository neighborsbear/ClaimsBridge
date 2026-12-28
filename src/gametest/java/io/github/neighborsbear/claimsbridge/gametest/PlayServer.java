package io.github.neighborsbear.claimsbridge.gametest;

import com.talhanation.smallships.world.entity.ship.Ship;
import icy.betterhorses.net.IHorseData;
import icy.betterhorses.net.ModItems;
import icy.betterhorses.net.entity.HorseCartEntity;
import icy.betterhorses.net.inventory.GearSlot;
import io.github.neighborsbear.claimsbridge.ClaimsBridge;
import io.github.neighborsbear.claimsbridge.api.VehicleOwnership;
import io.github.neighborsbear.claimsbridge.compat.colonydynasty.Villages;
import io.github.neighborsbear.claimsbridge.vehicle.Vehicles;
import io.github.profetgit.hotairballoons.entity.HotAirBalloon;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.Deque;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import xaero.pac.common.claims.result.api.ClaimResult;
import xaero.pac.common.server.api.OpenPACServerAPI;
import xaero.pac.common.server.claims.api.IServerClaimsManagerAPI;
import xaero.pac.common.server.parties.party.api.IServerPartyAPI;

/**
 * Two real clients, captain and raider, play on a dedicated server with a starting kingdom. Every deed travels as the
 * packet a player would send. A second start of the same world checks that owners were saved.
 */
@EventBusSubscriber(modid = ClaimsBridge.ID)
final class PlayServer {
    private static final boolean ON = "server".equals(System.getProperty("claims_bridge.play"));
    private static final Logger LOG = LoggerFactory.getLogger("PLAYTEST");
    private static final Path SAVED = Path.of("playtest-ship.txt");
    private static final Deque<Step> STEPS = new ArrayDeque<>();

    private static MinecraftServer server;
    private static int wait;
    private static boolean started;
    private static ServerPlayer captain;
    private static ServerPlayer raider;
    private static int[] harbor;
    private static Entity ship;
    private static Entity thing;
    private static BlockPos spot;
    private static ClaimResult.Type last;

    private record Step(int delay, Runnable deed) {}

    private PlayServer() {}

    @SubscribeEvent
    static void onStart(ServerStartedEvent event) {
        if (!ON) return;
        server = event.getServer();
        if (Files.exists(SAVED)) planReturn();
    }

    @SubscribeEvent
    static void onTick(ServerTickEvent.Post event) {
        if (!ON || server == null) return;
        if (!started) {
            captain = server.getPlayerList().getPlayerByName("captain");
            raider = server.getPlayerList().getPlayerByName("raider");
            if (captain == null || raider == null) return;
            started = true;
            wait = 200;
            if ("screens".equals(System.getProperty("claims_bridge.scene"))) planScreens();
            else planVisit();
        }
        if (STEPS.isEmpty() || --wait > 0) return;
        Step step = STEPS.poll();
        wait = step.delay;
        try {
            step.deed.run();
        } catch (RuntimeException e) {
            LOG.error("FAIL broke", e);
        }
    }

    private static void then(int delay, Runnable deed) {
        STEPS.add(new Step(delay, deed));
    }

    private static void check(String what, BooleanSupplier good) {
        then(1, () -> LOG.info("{} {}", good.getAsBoolean() ? "PASS" : "FAIL", what));
    }

    private static void order(ServerPlayer player, String deed) {
        player.sendSystemMessage(Component.literal("PLAY " + deed));
    }

    private static ServerLevel level() {
        return server.overworld();
    }

    // ---- the first visit ----

    private static void planVisit() {
        then(1, () -> {
            harbor = kingdom().getIntArray("harbor");
            // Peaceful worlds heal faster than the checks look.
            level().getGameRules().getRule(GameRules.RULE_NATURAL_REGENERATION).set(false, server);
            level().getGameRules().getRule(GameRules.RULE_FALL_DAMAGE).set(false, server);
            server.setDifficulty(Difficulty.EASY, true);
            level().getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, server);
            for (ServerPlayer p : new ServerPlayer[] {captain, raider}) p.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, -1, 100));
        });
        check("both start on the pier of the kingdom", () -> harbor.length == 5
            && Villages.isStartingKingdom(level(), captain.blockPosition()) && Villages.isStartingKingdom(level(), raider.blockPosition()));

        // a ship at the pier
        then(60, () -> {
            stand(captain, pier(17, 0), 40);
            stand(raider, pier(15, 2), 40);
            hold(captain, "smallships:oak_cog");
        });
        then(60, () -> order(captain, "use"));
        then(1, () -> ship = nearest(Ship.class, captain));
        check("the ship at the pier belongs to its captain", () -> ship != null && captain.getUUID().equals(VehicleOwnership.getOwner(ship)));
        check("the ship lies in the kingdom", () -> Vehicles.isClickRefused(raider, ship, InteractionHand.MAIN_HAND));
        then(30, () -> {
            raider.teleportTo(level(), ship.getX(), ship.getY() + 3, ship.getZ(), 0, 90);
            raider.setNoGravity(true);
        });
        then(30, () -> order(raider, "click " + ship.getId()));
        check("the raider cannot board", () -> !raider.isPassenger());
        then(30, () -> order(raider, "hold " + ship.getUUID()));
        check("the raider cannot open the hold", () -> raider.containerMenu == raider.inventoryMenu);
        for (int i = 0; i < 4; i++) then(15, () -> order(raider, "hit " + ship.getId()));
        check("the raider cannot damage the ship", () -> ship.isAlive() && ((Boat) ship).getDamage() == 0);
        then(30, () -> {
            raider.setNoGravity(false);
            stand(raider, pier(10, 0), 0);
            captain.teleportTo(level(), ship.getX(), ship.getY() + 3, ship.getZ(), 0, 90);
            captain.setNoGravity(true);
        });
        then(30, () -> order(captain, "hold " + ship.getUUID()));
        check("the captain can open the hold", () -> captain.containerMenu != captain.inventoryMenu);
        then(20, () -> order(captain, "close"));
        then(30, () -> order(captain, "click " + ship.getId()));
        check("the captain can board", () -> captain.getVehicle() == ship);

        // the pier itself and the people on it
        then(30, () -> {
            captain.stopRiding();
            captain.setNoGravity(false);
            stand(captain, pier(11, 0), 0);
            captain.setHealth(20);
            raider.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        });
        then(30, () -> order(raider, "hit " + captain.getId()));
        check("nobody is hurt in the kingdom", () -> captain.getHealth() == 20);
        then(30, () -> {
            spot = raider.getOnPos();
            order(raider, "dig " + spot.asLong());
        });
        check("the pier does not break", () -> !level().getBlockState(spot).isAir());
        then(30, () -> order(raider, "command oclaims_claim"));
        check("the kingdom cannot be claimed", () -> claims().get(level().dimension().location(), raider.chunkPosition()) == null);
        then(60, () -> {
            stand(raider, pier(17, -4), 40);
            hold(raider, "minecraft:oak_boat");
        });
        then(30, () -> order(raider, "use"));
        then(1, () -> thing = nearest(Boat.class, raider));
        check("the raider can put a boat of their own in the water", () -> thing != null && raider.getUUID().equals(VehicleOwnership.getOwner(thing)));
        then(30, () -> order(raider, "click " + thing.getId()));
        check("and row away in it", () -> raider.getVehicle() == thing);

        // land of one's own, high above the wilderness
        then(120, () -> {
            raider.stopRiding();
            spot = wilderness();
            for (BlockPos p : BlockPos.betweenClosed(spot.offset(0, -1, 0), spot.offset(31, -1, 15))) level().setBlockAndUpdate(p, Blocks.DIRT.defaultBlockState());
            stand(captain, spot.offset(12, 0, 8), 40);
            stand(raider, spot.offset(18, 0, 8), 40);
        });
        then(40, () -> order(captain, "command oclaims_claim"));
        check("the captain can claim land outside", () -> claims().get(level().dimension().location(), captain.chunkPosition()) != null);
        then(30, () -> {
            thing = null;
            order(raider, "dig " + spot.offset(15, -1, 8).asLong());
            order(raider, "dig " + spot.offset(16, -1, 8).asLong());
        });
        check("claimed land does not break", () -> !level().getBlockState(spot.offset(15, -1, 8)).isAir());
        check("unclaimed land breaks", () -> level().getBlockState(spot.offset(16, -1, 8)).isAir());
        then(30, () -> {
            stand(raider, spot.offset(14, 0, 8), 40);
            hold(captain, "hotairballoons:hot_air_balloon");
            captain.teleportTo(level(), spot.getX() + 9.5, spot.getY(), spot.getZ() + 8.5, 90, 40);
        });
        then(30, () -> order(captain, "use"));
        then(1, () -> thing = nearest(HotAirBalloon.class, captain));
        check("the balloon belongs to the captain", () -> thing != null && captain.getUUID().equals(VehicleOwnership.getOwner(thing)));
        then(30, () -> raider.teleportTo(level(), captain.getX(), captain.getY(), captain.getZ() + 1, 90, 40));
        then(30, () -> order(raider, "click " + thing.getId()));
        check("the raider cannot take the balloon", () -> !raider.isPassenger());
        then(30, () -> order(captain, "click " + thing.getId()));
        check("the captain can board the balloon", () -> captain.getVehicle() == thing);
        then(40, () -> {
            captain.stopRiding();
            thing.discard();
            thing = leaveCart(spot.offset(12, 0, 8));
            raider.teleportTo(level(), spot.getX() + 14.5, spot.getY(), spot.getZ() + 8.5, 90, 40);
            stand(captain, spot.offset(12, 0, 11), 0);
        });
        then(30, () -> order(raider, "cart " + thing.getId()));
        check("the raider cannot open the cart on claimed land", () -> raider.containerMenu == raider.inventoryMenu);
        then(30, () -> order(captain, "cart " + thing.getId()));
        check("the captain can open the cart", () -> captain.containerMenu != captain.inventoryMenu);
        then(20, () -> order(captain, "close"));
        then(40, () -> {
            thing.discard();
            thing = leaveCart(spot.offset(22, 0, 8));
            stand(raider, spot.offset(24, 0, 8), 40);
            stand(captain, spot.offset(26, 0, 8), 0);
            captain.setHealth(20);
        });
        then(30, () -> order(raider, "cart " + thing.getId()));
        check("a cart in the wilderness can be looted", () -> raider.containerMenu != raider.inventoryMenu);
        then(20, () -> order(raider, "close"));
        then(30, () -> order(raider, "hit " + captain.getId()));
        check("players can fight in the wilderness", () -> captain.getHealth() < 20);
        then(1, () -> {
            ChunkPos c = captain.chunkPosition();
            ResourceLocation dim = level().dimension().location();
            for (int i = 0; i < 70; i++) {
                int x = c.x + 2 + i % 10, z = c.z + i / 10;
                last = claims().tryToClaim(dim, captain.getUUID(), -1, dim, x, z, x, z, false).getResultType();
            }
            LOG.info("claimed {} chunks, then {}", claims().getPlayerInfo(captain.getUUID()).getClaimCount(), last);
        });
        check("one player holds 50 chunks and no more", () -> claims().getPlayerInfo(captain.getUUID()).getClaimCount() == 50);
        then(1, () -> {
            try {
                Files.writeString(SAVED, ship.getUUID() + " " + ship.chunkPosition().x + " " + ship.chunkPosition().z + " " + captain.getUUID());
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
            order(captain, "quit");
            order(raider, "quit");
        });
        then(1, PlayServer::end);
    }

    // ---- the land and party screen ----

    /** Everything through the buttons, with pictures in the screenshots folder of the captain. */
    private static void planScreens() {
        then(20, () -> {
            harbor = kingdom().getIntArray("harbor");
            server.setDifficulty(Difficulty.PEACEFUL, true);
            level().setDayTime(6000);
            order(captain, "screen 1280 720");
        });
        // Minecraft Comes Alive asks new players who they are.
        then(20, () -> {
            order(captain, "clear");
            order(captain, "scale 3");
            order(raider, "clear");
        });
        then(20, () -> order(captain, "key key.keyboard.j"));
        then(40, () -> order(captain, "drag 0 0 0 0 0"));
        then(20, () -> order(captain, "shot kingdom"));
        check("the kingdom cannot be claimed on the map", () -> owned(captain) == 0);
        then(1, () -> order(captain, "press gui.done"));
        then(200, () -> {
            BlockPos at = wilderness().offset(8, 0, 8);
            level().getChunk(at);
            at = level().getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, at);
            captain.teleportTo(level(), at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 30);
            raider.teleportTo(level(), at.getX() + 3.5, at.getY(), at.getZ() + 0.5, 0, 30);
            hold(captain, "map_atlases:atlas");
        });
        then(20, PlayServer::mapInAtlas);
        then(60, () -> order(captain, "use"));
        then(20, () -> order(captain, "shot atlas"));
        then(40, () -> order(captain, "press claims_bridge.land.open"));
        then(20, () -> order(captain, "drag 0 -1 -1 1 1"));
        then(5, () -> order(captain, "shot claimed"));
        check("dragging claims nine chunks", () -> owned(captain) == 9);
        then(20, () -> order(captain, "drag 1 1 1 1 1"));
        check("the right button gives one up", () -> owned(captain) == 8);
        then(20, () -> order(captain, "press claims_bridge.party.create"));
        check("the button makes a party", () -> partyOf(captain) != null);
        then(20, () -> order(captain, "shot party"));
        then(20, () -> order(captain, "press claims_bridge.party.invite"));
        check("the button invites", () -> partyOf(captain).isInvited(raider.getUUID()));
        then(20, () -> order(raider, "screen 854 480"));
        then(20, () -> {
            order(raider, "clear");
            order(raider, "scale 2");
        });
        then(20, () -> order(raider, "key key.keyboard.j"));
        then(20, () -> order(raider, "shot invited"));
        then(20, () -> order(raider, "press claims_bridge.party.accept"));
        check("the button accepts", () -> partyOf(raider) != null && partyOf(raider) == partyOf(captain));
        then(20, () -> {
            order(captain, "shot together");
            order(raider, "shot member");
        });
        then(20, () -> order(raider, "drag 0 -5 -5 -4 -5"));
        check("the other player claims with their own count", () -> owned(raider) == 2);
        then(20, () -> order(raider, "press claims_bridge.party.leave"));
        check("the button leaves", () -> partyOf(raider) == null);
        then(20, () -> order(captain, "press claims_bridge.party.invite"));
        then(20, () -> order(raider, "press claims_bridge.party.accept"));
        then(20, () -> order(captain, "press claims_bridge.party.kick"));
        check("the button removes a member", () -> partyOf(raider) == null);
        then(20, () -> order(captain, "press claims_bridge.party.end"));
        check("ending the party asks first", () -> partyOf(captain) != null);
        then(20, () -> order(captain, "press claims_bridge.party.end.sure"));
        check("and then ends it", () -> partyOf(captain) == null);
        then(40, () -> order(captain, "press claims_bridge.land.settings"));
        then(10, () -> order(captain, "shot settings"));

        // the settings of this mod
        then(20, () -> order(captain, "clear"));
        then(20, () -> order(captain, "config"));
        then(5, () -> order(captain, "shot config"));
        then(20, () -> order(captain, "choose 규칙"));
        then(5, () -> order(captain, "shot config_rules"));
        then(20, () -> order(captain, "choose 정착지와_마을"));
        then(5, () -> order(captain, "shot config_settlements"));
        then(20, () -> order(captain, "choose 완료"));
        then(20, () -> order(captain, "choose 시작_왕국"));
        then(5, () -> order(captain, "shot config_kingdom"));
        then(20, () -> order(captain, "choose 완료"));
        then(20, () -> order(captain, "choose 탈것"));
        then(20, () -> order(captain, "choose 주인이_타고_있으면"));
        then(5, () -> order(captain, "shot config_vehicles"));
        for (int i = 0; i < 3; i++) then(20, () -> order(captain, "choose 완료"));
        then(20, () -> order(captain, "changed"));
        then(1, () -> {
            order(captain, "quit");
            order(raider, "quit");
        });
        then(1, PlayServer::end);
    }

    private static int owned(ServerPlayer player) {
        return claims().getPlayerInfo(player.getUUID()).getClaimCount();
    }

    private static IServerPartyAPI partyOf(ServerPlayer player) {
        return OpenPACServerAPI.get(server).getPartyManager().getPartyByMember(player.getUUID());
    }

    // ---- after a restart ----

    private static void planReturn() {
        started = true;
        String[] saved;
        try {
            saved = Files.readString(SAVED).split(" ");
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        then(200, () -> level().setChunkForced(Integer.parseInt(saved[1]), Integer.parseInt(saved[2]), true));
        check("the ship still belongs to its captain after a restart", () -> level().getEntity(UUID.fromString(saved[0])) instanceof Ship s
            && UUID.fromString(saved[3]).equals(VehicleOwnership.getOwner(s)));
        then(1, PlayServer::end);
    }

    private static void end() {
        LOG.info("DONE");
        server.halt(false);
    }

    // ---- helpers ----

    private static CompoundTag kingdom() {
        try {
            Class<?> data = Class.forName("com.neighborsbear.colonydynasty.world.WorldData");
            var field = data.getDeclaredField("kingdom");
            field.setAccessible(true);
            return (CompoundTag) field.get(data.getMethod("get", MinecraftServer.class).invoke(null, server));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** On the planks: so far out to sea, so far to the side. */
    private static BlockPos pier(int along, int side) {
        return new BlockPos(harbor[0] + harbor[3] * along - harbor[4] * side, harbor[1] + 1, harbor[2] + harbor[4] * along + harbor[3] * side);
    }

    /** Looking out to sea. */
    private static void stand(ServerPlayer player, BlockPos at, float pitch) {
        float yaw = (float) Math.toDegrees(Math.atan2(-harbor[3], harbor[4]));
        player.teleportTo(level(), at.getX() + 0.5, at.getY(), at.getZ() + 0.5, yaw, pitch);
    }

    /** Map Atlases does not open an atlas without a map. */
    private static void mapInAtlas() {
        try {
            Class<?> slices = Class.forName("pepjebs.mapatlases.utils.Slice");
            Class<?> keys = Class.forName("pepjebs.mapatlases.map_collection.MapGridKey");
            Object slice = slices.getMethod("defaultVanillaFor", net.minecraft.resources.ResourceKey.class).invoke(null, level().dimension());
            Object key = keys.getMethod("at", byte.class, slices, double.class, double.class).invoke(null, (byte) 0, slice, captain.getX(), captain.getZ());
            ItemStack atlas = captain.getMainHandItem();
            Class<?> items = Class.forName("pepjebs.mapatlases.item.MapAtlasItem");
            Object paper = items.getMethod("getEmptyMaps", ItemStack.class).invoke(null, atlas);
            paper.getClass().getMethod("addAndAssign", ItemStack.class, slices, int.class).invoke(paper, atlas, slice, 4);
            if (items.getMethod("createMapAt", ServerPlayer.class, ItemStack.class, keys).invoke(null, captain, atlas, key) == null)
                throw new IllegalStateException("the atlas has no map");
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void hold(ServerPlayer player, String item) {
        Item found = BuiltInRegistries.ITEM.get(ResourceLocation.parse(item));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(found));
    }

    private static <T extends Entity> T nearest(Class<T> type, Entity from) {
        return level().getEntitiesOfClass(type, new AABB(from.blockPosition()).inflate(16)).stream()
            .min(Comparator.comparingDouble(e -> e.distanceToSqr(from))).orElse(null);
    }

    private static BlockPos wilderness() {
        ChunkPos middle = new ChunkPos(new BlockPos(harbor[0], 0, harbor[2]));
        for (int far = 40; ; far += 8) {
            BlockPos at = new ChunkPos(middle.x + far, middle.z).getBlockAt(0, 200, 0);
            if (!Villages.isVillage(level(), at)) return at;
        }
    }

    private static HorseCartEntity leaveCart(BlockPos at) {
        Horse horse = EntityType.HORSE.create(level());
        horse.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        level().addFreshEntity(horse);
        horse.tameWithName(captain);
        IHorseData data = IHorseData.of(horse);
        data.bh_setOwner(captain.getUUID());
        data.bh_getGearContainer().setItem(GearSlot.STABILIZER.ordinal(), new ItemStack(ModItems.HORSE_CART));
        data.bh_setCartChest(new ItemStack(Items.CHEST));
        HorseCartEntity.strand(horse);
        horse.discard();
        return level().getEntitiesOfClass(HorseCartEntity.class, new AABB(at).inflate(4)).getFirst();
    }

    private static IServerClaimsManagerAPI claims() {
        return OpenPACServerAPI.get(server).getServerClaimsManager();
    }
}
