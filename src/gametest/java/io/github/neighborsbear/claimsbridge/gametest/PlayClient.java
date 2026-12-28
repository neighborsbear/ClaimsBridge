package io.github.neighborsbear.claimsbridge.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import com.talhanation.smallships.network.packet.ServerboundOpenShipScreenPacket;
import icy.betterhorses.net.network.CartMenuPayload;
import io.github.neighborsbear.claimsbridge.Config;
import java.util.UUID;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientChatReceivedEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.network.PacketDistributor;

/** Does what the server says in chat, through the same calls a mouse click ends up in. */
@EventBusSubscriber(modid = "claims_bridge", value = Dist.CLIENT)
final class PlayClient {
    private static final boolean ON = "client".equals(System.getProperty("claims_bridge.play"));

    private PlayClient() {}

    @SubscribeEvent
    static void onOrder(ClientChatReceivedEvent.System event) {
        String text = event.getMessage().getString();
        if (!ON || !text.startsWith("PLAY ")) return;
        String[] order = text.split(" ");
        Minecraft game = Minecraft.getInstance();
        game.execute(() -> run(game, order));
    }

    private static void run(Minecraft game, String[] order) {
        switch (order[1]) {
            case "use" -> game.gameMode.useItem(game.player, InteractionHand.MAIN_HAND);
            case "click" -> game.gameMode.interact(game.player, entity(game, order), InteractionHand.MAIN_HAND);
            case "hit" -> game.gameMode.attack(game.player, entity(game, order));
            case "dig" -> game.gameMode.startDestroyBlock(BlockPos.of(Long.parseLong(order[2])), Direction.UP);
            case "hold" -> PacketDistributor.sendToServer(new ServerboundOpenShipScreenPacket(UUID.fromString(order[2]), 0));
            case "cart" -> PacketDistributor.sendToServer(new CartMenuPayload(Integer.parseInt(order[2])));
            case "command" -> game.player.connection.sendCommand(order[2].replace('_', ' '));
            case "close" -> game.player.closeContainer();
            case "key" -> KeyMapping.click(InputConstants.getKey(order[2]));
            case "clear" -> game.setScreen(null);
            case "press" -> press(game.screen, order[2]);
            case "drag" -> drag(game.screen, order);
            case "screen" -> resize(game, order);
            case "scale" -> scale(game, Integer.parseInt(order[2]));
            case "shot" -> Screenshot.grab(game.gameDirectory, order[2] + ".png", game.getMainRenderTarget(), m -> {});
            case "config" -> game.setScreen(new ConfigurationScreen(ModList.get().getModContainerById("claims_bridge").orElseThrow(), null));
            case "choose" -> choose(game.screen, order[2].replace('_', ' '));
            case "changed" -> System.out.println("PLAY saved " + !Config.PARTY_BOARDS_WITH_OWNER.get());
            case "quit" -> game.stop();
            default -> throw new IllegalArgumentException(order[1]);
        }
    }

    /** On a screen with a list: the widget in the row of this label, or the button that says so itself. */
    private static void choose(Screen screen, String label) {
        var widgets = new java.util.ArrayList<net.minecraft.client.gui.components.AbstractWidget>();
        collect(screen, widgets);
        for (var found : widgets) {
            if (!found.getMessage().getString().contains(label)) continue;
            for (var other : widgets) {
                if (other instanceof net.minecraft.client.gui.components.AbstractButton && (found == other || other.getX() > found.getX() && Math.abs(other.getY() - found.getY()) < 12)) {
                    tap(other.getX() + 5, other.getY() + 5);
                    return;
                }
            }
        }
        throw new IllegalStateException("nothing to choose for " + label);
    }

    private static void collect(net.minecraft.client.gui.components.events.ContainerEventHandler parent, java.util.List<net.minecraft.client.gui.components.AbstractWidget> found) {
        for (var child : parent.children()) {
            if (child instanceof net.minecraft.client.gui.components.AbstractWidget widget) found.add(widget);
            if (child instanceof net.minecraft.client.gui.components.events.ContainerEventHandler inner) collect(inner, found);
        }
    }

    private static void press(Screen screen, String key) {
        for (var child : screen.children()) {
            if (child instanceof Button button && button.visible && button.getMessage().getContents() instanceof TranslatableContents text && text.getKey().equals(key)) {
                tap(button.getX() + 3, button.getY() + 3);
                return;
            }
        }
        // Over the book of Map Atlases the button is not one of the widgets of the screen.
        if (screen.getClass().getName().startsWith("pepjebs.") && key.equals("claims_bridge.land.open")) tap(screen.width - 40, 15);
        else throw new IllegalStateException("no button " + key + " on " + screen);
    }

    /** Through the game's own mouse handling, so that a button that is covered or moved is not pressed. */
    private static void tap(double x, double y) {
        Minecraft game = Minecraft.getInstance();
        var window = game.getWindow();
        try {
            set(game.mouseHandler, "xpos", x * window.getScreenWidth() / window.getGuiScaledWidth());
            set(game.mouseHandler, "ypos", y * window.getScreenHeight() / window.getGuiScaledHeight());
            var press = net.minecraft.client.MouseHandler.class.getDeclaredMethod("onPress", long.class, int.class, int.class, int.class);
            press.setAccessible(true);
            press.invoke(game.mouseHandler, window.getWindow(), 0, 1, 0);
            press.invoke(game.mouseHandler, window.getWindow(), 0, 0, 0);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void set(Object mouse, String field, double value) throws ReflectiveOperationException {
        var found = mouse.getClass().getDeclaredField(field);
        found.setAccessible(true);
        found.setDouble(mouse, value);
    }

    /** With a mouse button from one chunk to another, counted from the chunk the player is in. */
    private static void drag(Screen screen, String[] order) {
        int button = Integer.parseInt(order[2]);
        double[] at = new double[4];
        for (int i = 0; i < 4; i++) at[i] = number(screen, i % 2 == 0 ? "left" : "top") + (Integer.parseInt(order[3 + i]) + number(screen, "reach") + 0.5) * number(screen, "cell");
        screen.mouseClicked(at[0], at[1], button);
        screen.mouseDragged(at[2], at[3], button, at[2] - at[0], at[3] - at[1]);
        screen.mouseReleased(at[2], at[3], button);
    }

    private static int number(Screen screen, String field) {
        try {
            var found = screen.getClass().getDeclaredField(field);
            found.setAccessible(true);
            return found.getInt(screen);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void resize(Minecraft game, String[] order) {
        game.getWindow().setWindowed(Integer.parseInt(order[2]), Integer.parseInt(order[3]));
    }

    /** Once the window has its new size. */
    private static void scale(Minecraft game, int scale) {
        game.options.guiScale().set(scale);
        game.resizeDisplay();
        var window = game.getWindow();
        System.out.println("PLAY window " + window.getWidth() + "x" + window.getHeight() + " scale " + window.getGuiScale());
        if (window.getGuiScale() != scale) throw new IllegalStateException("the scale is " + window.getGuiScale());
    }

    private static Entity entity(Minecraft game, String[] order) {
        Entity entity = game.level.getEntity(Integer.parseInt(order[2]));
        if (entity == null) throw new IllegalStateException("the client does not see entity " + order[2]);
        return entity;
    }
}
