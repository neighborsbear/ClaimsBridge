package io.github.neighborsbear.claimsbridge.client;

import io.github.neighborsbear.claimsbridge.ClaimsBridge;
import io.github.neighborsbear.claimsbridge.Config;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.event.ClientChatReceivedEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.glfw.GLFW;
import xaero.pac.client.event.api.OPACClientAddonRegisterEvent;

@Mod(value = ClaimsBridge.ID, dist = Dist.CLIENT)
public final class ClaimsBridgeClient {
    static final KeyMapping OPEN = new KeyMapping("key.claims_bridge.land", KeyConflictContext.IN_GAME,
        com.mojang.blaze3d.platform.InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_J, "Open Parties and Claims");

    private static final String BOUNDLESS_ATLAS = "bear.boundlessatlas.client.AtlasScreen";
    private static final String MAP_ATLASES = "pepjebs.mapatlases.client.screen.AtlasOverviewScreen";

    /** The button over the book of Map Atlases, which moves and scales its own widgets, so this one is drawn and pressed here. */
    private static Button overBook;

    public ClaimsBridgeClient(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, Config.CLIENT_SPEC);
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        modBus.addListener((RegisterKeyMappingsEvent event) -> event.register(OPEN));
        NeoForge.EVENT_BUS.addListener((OPACClientAddonRegisterEvent event) -> event.getClaimsManagerClaimResultTrackerAPI().register(LandScreen::onClaimResult));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
            Minecraft game = Minecraft.getInstance();
            while (OPEN.consumeClick()) if (game.screen == null && game.level != null) game.setScreen(new LandScreen(null));
        });
        NeoForge.EVENT_BUS.addListener(ClaimsBridgeClient::onScreen);
        NeoForge.EVENT_BUS.addListener((ScreenEvent.Render.Post event) -> {
            if (!isBook(event.getScreen())) return;
            var graphics = event.getGuiGraphics();
            graphics.pose().pushPose();
            // In front of the darkened background, which Map Atlases draws with depth
            graphics.pose().translate(0, 0, 500);
            overBook.render(graphics, event.getMouseX(), event.getMouseY(), event.getPartialTick());
            graphics.pose().popPose();
        });
        NeoForge.EVENT_BUS.addListener((ScreenEvent.MouseButtonPressed.Pre event) -> {
            if (isBook(event.getScreen()) && overBook.mouseClicked(event.getMouseX(), event.getMouseY(), event.getButton())) event.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((ClientChatReceivedEvent.System event) -> {
            if (!event.isOverlay()) PartyInvite.read(event.getMessage());
        });
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> PartyInvite.clear());
    }

    /** Map screens are known by name, so that neither map mod is needed. */
    private static void onScreen(ScreenEvent.Init.Post event) {
        var screen = event.getScreen();
        String name = screen.getClass().getName();
        overBook = null;
        // Boundless Atlas has a column of buttons at the lower right; the corner is free on the book of Map Atlases
        if (name.equals(BOUNDLESS_ATLAS) && Config.BOUNDLESS_ATLAS_BUTTON.get()) event.addListener(button(screen, screen.width - 80, screen.height - 118, 64));
        else if (name.equals(MAP_ATLASES) && Config.MAP_ATLASES_BUTTON.get()) overBook = button(screen, screen.width - 74, 6, 68);
    }

    private static boolean isBook(Screen screen) {
        return overBook != null && screen.getClass().getName().equals(MAP_ATLASES);
    }

    private static Button button(Screen screen, int x, int y, int width) {
        return Button.builder(Component.translatable("claims_bridge.land.open"), b -> screen.getMinecraft().setScreen(new LandScreen(screen)))
            .bounds(x, y, width, 18).build();
    }
}
