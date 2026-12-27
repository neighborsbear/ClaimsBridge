package io.github.neighborsbear.claimsbridge.mixin.smallships;

import com.talhanation.smallships.network.packet.ServerboundDockyardApplyPacket;
import com.talhanation.smallships.network.packet.ServerboundDockyardBuildPacket;
import com.talhanation.smallships.network.packet.ServerboundDockyardRenamePacket;
import com.talhanation.smallships.network.packet.ServerboundDockyardRepairPacket;
import com.talhanation.smallships.network.packet.ServerboundDockyardSelectShipPacket;
import com.talhanation.smallships.world.block.DockyardBlockEntity;
import com.talhanation.smallships.world.entity.ship.Ship;
import com.talhanation.smallships.world.inventory.DockyardMenu;
import io.github.neighborsbear.claimsbridge.vehicle.Vehicles;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A dockyard only listens to someone who has its screen open, which land protection already decides. It also reaches
 * ships that lie on somebody else's land, so changing one asks like a click on that ship.
 */
@Mixin(value = {ServerboundDockyardBuildPacket.class, ServerboundDockyardSelectShipPacket.class, ServerboundDockyardApplyPacket.class,
    ServerboundDockyardRenamePacket.class, ServerboundDockyardRepairPacket.class}, remap = false)
abstract class DockyardPacketMixin {
    @Shadow(remap = false) public abstract BlockPos pos();

    @Inject(method = "handler", at = @At("HEAD"), cancellable = true)
    private void claimsBridge$ask(Player player, CallbackInfo ci) {
        if (!(player.containerMenu instanceof DockyardMenu)) {
            ci.cancel();
            return;
        }
        Object self = this;
        if (self instanceof ServerboundDockyardBuildPacket || self instanceof ServerboundDockyardSelectShipPacket) return;
        if (!player.level().isLoaded(pos()) || !(player.level().getBlockEntity(pos()) instanceof DockyardBlockEntity dockyard)) return;
        Ship ship = dockyard.getSelectedShip();
        if (ship != null && Vehicles.isClickRefused(player, ship, InteractionHand.MAIN_HAND)) ci.cancel();
    }
}
