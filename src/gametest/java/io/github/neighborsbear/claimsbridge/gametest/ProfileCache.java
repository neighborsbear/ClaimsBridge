package io.github.neighborsbear.claimsbridge.gametest;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.GameProfileRepository;
import com.mojang.authlib.ProfileLookupCallback;
import java.io.File;
import java.lang.reflect.Field;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.Services;
import net.minecraft.server.players.GameProfileCache;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;

/** The game test server has no profile cache, and Open Parties and Claims does not start without one. */
@EventBusSubscriber(modid = "claims_bridge")
final class ProfileCache {
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    static void onStart(ServerAboutToStartEvent event) throws ReflectiveOperationException {
        MinecraftServer server = event.getServer();
        if (server.getProfileCache() != null) return;
        GameProfileRepository offline = new GameProfileRepository() {
            @Override
            public void findProfilesByNames(String[] names, ProfileLookupCallback callback) {
                for (String name : names) callback.onProfileLookupFailed(name, new IllegalStateException("offline"));
            }
        };
        Field field = MinecraftServer.class.getDeclaredField("services");
        field.setAccessible(true);
        Services old = (Services) field.get(server);
        field.set(server, new Services(old.sessionService(), old.servicesKeySet(), offline, new GameProfileCache(offline, new File("usercache.json"))));
    }
}
