package io.github.neighborsbear.claimsbridge.vehicle;

import java.util.function.Supplier;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

/** Remembers which player is using an item right now, so that a vehicle that appears meanwhile gets an owner. */
public final class Placing {
    private static final ThreadLocal<ServerPlayer> CURRENT = new ThreadLocal<>();

    private Placing() {}

    public static <T> T by(ServerPlayer player, Supplier<T> use) {
        ServerPlayer before = CURRENT.get();
        CURRENT.set(player);
        try {
            return use.get();
        } finally {
            CURRENT.set(before);
        }
    }

    @Nullable
    static ServerPlayer current() {
        return CURRENT.get();
    }
}
