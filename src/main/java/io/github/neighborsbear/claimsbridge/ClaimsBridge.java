package io.github.neighborsbear.claimsbridge;

import io.github.neighborsbear.claimsbridge.compat.minecolonies.CitizenAccess;
import io.github.neighborsbear.claimsbridge.kingdom.StartingKingdom;
import io.github.neighborsbear.claimsbridge.opac.SettlementClaimGuard;
import io.github.neighborsbear.claimsbridge.vehicle.Vehicles;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import xaero.pac.common.event.api.v2.OPACServerAddonRegisterEvent;

@Mod(ClaimsBridge.ID)
public final class ClaimsBridge {
    public static final String ID = "claims_bridge";

    public ClaimsBridge(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
        Vehicles.ATTACHMENTS.register(modBus);
        NeoForge.EVENT_BUS.addListener(Vehicles::onEntityJoin);
        StartingKingdom.register(NeoForge.EVENT_BUS);
        NeoForge.EVENT_BUS.addListener(ClaimsBridge::onOpacRegister);
    }

    private static void onOpacRegister(OPACServerAddonRegisterEvent event) {
        event.getContext().getClaimActionListenerManagerAPI().register(new SettlementClaimGuard());
        if (hasMineColonies()) CitizenAccess.register(event.getContext().getChunkAccessOverriderManagerAPI());
    }

    public static boolean hasMineColonies() {
        return ModList.get().isLoaded("minecolonies");
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }

    /** Players without this mod on their client still see readable text. */
    public static Component text(String key, String fallback) {
        return Component.translatableWithFallback(ID + "." + key, fallback);
    }
}
