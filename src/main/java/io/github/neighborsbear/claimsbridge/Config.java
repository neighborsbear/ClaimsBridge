package io.github.neighborsbear.claimsbridge;

import java.util.List;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class Config {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec CLIENT_SPEC;

    public static final ModConfigSpec.BooleanValue PREVENT_KINGDOM_CLAIMS;
    public static final ModConfigSpec.BooleanValue PREVENT_SETTLEMENT_CLAIMS;
    public static final ModConfigSpec.BooleanValue PREVENT_STRUCTURE_CLAIMS;
    public static final ModConfigSpec.BooleanValue SETTLEMENTS_SKIP_PLAYER_CLAIMS;
    public static final ModConfigSpec.BooleanValue VISITOR_RULES;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> SETTLEMENT_ACTIONS;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> KINGDOM_ACTIONS;
    public static final ModConfigSpec.BooleanValue GUARD_VEHICLES;
    public static final ModConfigSpec.BooleanValue GUARD_ANIMALS;
    public static final ModConfigSpec.BooleanValue KINGDOM_PVP;
    public static final ModConfigSpec.BooleanValue OWNERS_KEEP_VEHICLES;
    public static final ModConfigSpec.BooleanValue GUARD_FROM_LAND_OWNERS;
    public static final ModConfigSpec.BooleanValue GUARD_MOUNTS_FROM_LAND_OWNERS;
    public static final ModConfigSpec.BooleanValue HORSE_TRUST;
    public static final ModConfigSpec.BooleanValue OPERATORS_BYPASS;
    public static final ModConfigSpec.BooleanValue BOUNDLESS_ATLAS_BUTTON;
    public static final ModConfigSpec.BooleanValue MAP_ATLASES_BUTTON;
    public static final ModConfigSpec.BooleanValue PARTY_BOARDS_WITH_OWNER;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();

        b.push("settlements");
        PREVENT_KINGDOM_CLAIMS = b
            .comment("Players cannot claim land in the starting kingdom of Colony Dynasty.")
            .define("preventKingdomClaims", true);
        PREVENT_SETTLEMENT_CLAIMS = b
            .comment("Players cannot claim land that belongs to a MineColonies settlement or to an inhabited Colony Dynasty village.")
            .define("preventSettlementClaims", true);
        PREVENT_STRUCTURE_CLAIMS = b
            .comment("Players cannot claim land inside structures of the tag claims_bridge:unclaimable (villages by default).")
            .define("preventStructureClaims", true);
        SETTLEMENTS_SKIP_PLAYER_CLAIMS = b
            .comment("A growing settlement leaves land alone that a player has already claimed.")
            .define("settlementsSkipPlayerClaims", true);
        VISITOR_RULES = b
            .comment(
                "The two lists below decide what visitors may do in a MineColonies settlement.",
                "Turn this off to keep the permissions that MineColonies itself gives them.")
            .define("visitorRules", true);
        SETTLEMENT_ACTIONS = b
            .comment(
                "What everyone may do in a settlement, on top of their MineColonies rank. Names of MineColonies actions.",
                "Remove BREAK_BLOCKS, BREAK_HUTS, PLACE_BLOCKS, FILL_BUCKET and EXPLODE to keep raiders from tearing buildings down.",
                "Managing a settlement (huts, permissions, guards) is never handed out here.")
            .defineListAllowEmpty("settlementActions", List.of(
                "ACCESS_TOGGLEABLES", "RIGHTCLICK_BLOCK", "RIGHTCLICK_ENTITY", "TOSS_ITEM", "PICKUP_ITEM",
                "OPEN_CONTAINER", "ATTACK_CITIZEN", "HURT_CITIZEN", "HURT_VISITOR", "ATTACK_ENTITY", "SHOOT_ARROW", "THROW_POTION",
                "BREAK_BLOCKS", "BREAK_HUTS", "PLACE_BLOCKS", "FILL_BUCKET", "EXPLODE"),
                () -> "", o -> o instanceof String);
        KINGDOM_ACTIONS = b
            .comment(
                "The same for a kingdom you founded by hand: a MineColonies settlement whose center lies on an Open Parties and Claims server claim.",
                "Breaking, placing and exploding are refused there for everyone but its owner and officers.")
            .defineListAllowEmpty("kingdomActions", List.of(
                "ACCESS_TOGGLEABLES", "RIGHTCLICK_BLOCK", "RIGHTCLICK_ENTITY", "TOSS_ITEM", "PICKUP_ITEM"),
                () -> "", o -> o instanceof String);
        b.pop();

        b.push("startingKingdom");
        GUARD_VEHICLES = b
            .comment(
                "In the starting kingdom of Colony Dynasty, only their owner can use or damage ships, balloons and carts.",
                "Colony Dynasty itself guards the buildings (start.protection). Nothing here applies when that is off.")
            .define("guardVehicles", true);
        GUARD_ANIMALS = b
            .comment("The same for tamed animals, such as horses, dogs and cats.")
            .define("guardAnimals", true);
        KINGDOM_PVP = b
            .comment("Players can hurt each other in the starting kingdom.")
            .define("pvp", false);
        b.pop();

        b.push("vehicles");
        OWNERS_KEEP_VEHICLES = b
            .comment("Whoever placed or built a boat, ship, balloon or cart can use it and take it back on protected land.")
            .define("ownersKeepVehicles", true);
        GUARD_FROM_LAND_OWNERS = b
            .comment("Land owners and their party cannot use or damage the vehicles that others leave on their claims.")
            .define("guardFromLandOwners", true);
        GUARD_MOUNTS_FROM_LAND_OWNERS = b
            .comment("The same for tamed horses, camels and other animals to ride.")
            .define("guardMountsFromLandOwners", true);
        PARTY_BOARDS_WITH_OWNER = b
            .comment("Party members can use the vehicle too while its owner is aboard.")
            .define("partyBoardsWithOwner", true);
        HORSE_TRUST = b
            .comment("Whoever is trusted with someone's horses in Icy's Better Horses can use their guarded vehicles too.")
            .define("horseTrustCounts", true);
        OPERATORS_BYPASS = b
            .comment("Operators in creative mode may use everything that is guarded here.")
            .define("operatorsBypass", true);
        b.pop();

        SPEC = b.build();

        ModConfigSpec.Builder c = new ModConfigSpec.Builder();
        c.push("maps");
        BOUNDLESS_ATLAS_BUTTON = c
            .comment("Show the land and party button on the map of Boundless Atlas.")
            .define("boundlessAtlasButton", true);
        MAP_ATLASES_BUTTON = c
            .comment("Show the land and party button on the map of Map Atlases.")
            .define("mapAtlasesButton", true);
        c.pop();
        CLIENT_SPEC = c.build();
    }

    private Config() {}
}
