package io.github.neighborsbear.claimsbridge.gametest;

import com.talhanation.smallships.network.packet.ServerboundOpenShipScreenPacket;
import icy.betterhorses.net.network.CartMenuPayload;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientChatReceivedEvent;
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
            case "quit" -> game.stop();
            default -> throw new IllegalArgumentException(order[1]);
        }
    }

    private static Entity entity(Minecraft game, String[] order) {
        Entity entity = game.level.getEntity(Integer.parseInt(order[2]));
        if (entity == null) throw new IllegalStateException("the client does not see entity " + order[2]);
        return entity;
    }
}
