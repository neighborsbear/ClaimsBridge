package io.github.neighborsbear.claimsbridge.compat.betterhorses;

import icy.betterhorses.net.HorseTracker;
import java.util.UUID;
import net.minecraft.world.entity.player.Player;

/** Only touched when Icy's Better Horses is installed. */
public final class Carts {
    private Carts() {}

    /** Riders can trust others with their horses in that mod. That covers their carts and vehicles too. */
    public static boolean isTrusted(UUID owner, Player player) {
        return HorseTracker.isTrusted(owner, player.getUUID());
    }
}
