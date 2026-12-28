package io.github.neighborsbear.claimsbridge.compat.colonydynasty;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.neoforged.fml.ModList;

/** Colony Dynasty is not in any Maven repository, so its few questions are asked by name. */
public final class Villages {
    private static final boolean INSTALLED = ModList.get().isLoaded("colonydynasty");
    private static final String PACKAGE = "com.neighborsbear.colonydynasty.";
    private static final MethodHandle HOLDS = find("world.Kingdom", "holds", Level.class, BlockPos.class);
    private static final MethodHandle PROTECTION = find("platform.ModConfig", "startProtection");
    private static final MethodHandle INHABITED = find("world.Lands", "inhabited", ServerLevel.class, BlockPos.class);

    private Villages() {}

    /** The starting kingdom, as long as Colony Dynasty protects it. */
    public static boolean isStartingKingdom(Level level, BlockPos pos) {
        return ask(HOLDS, level, pos) && ask(PROTECTION);
    }

    /** A village where people live, with the land right around it. */
    public static boolean isVillage(ServerLevel level, BlockPos pos) {
        return ask(INHABITED, level, pos);
    }

    private static MethodHandle find(String type, String name, Class<?>... parameters) {
        if (!INSTALLED) return null;
        try {
            return MethodHandles.publicLookup().findStatic(Class.forName(PACKAGE + type), name, MethodType.methodType(boolean.class, parameters));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Open Parties and Claims Bridge does not fit this version of Colony Dynasty: " + type + "." + name, e);
        }
    }

    private static boolean ask(MethodHandle question, Object... arguments) {
        if (question == null) return false;
        try {
            return (boolean) question.invokeWithArguments(arguments);
        } catch (Throwable e) {
            throw new IllegalStateException(e);
        }
    }
}
