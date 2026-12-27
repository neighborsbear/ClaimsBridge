package io.github.neighborsbear.claimsbridge.mixin.minecraft;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import io.github.neighborsbear.claimsbridge.vehicle.Placing;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(ServerPlayerGameMode.class)
abstract class ServerPlayerGameModeMixin {
    @WrapMethod(method = "useItem")
    private InteractionResult claimsBridge$useItem(ServerPlayer player, Level level, ItemStack stack, InteractionHand hand,
            Operation<InteractionResult> original) {
        return Placing.by(player, () -> original.call(player, level, stack, hand));
    }

    @WrapMethod(method = "useItemOn")
    private InteractionResult claimsBridge$useItemOn(ServerPlayer player, Level level, ItemStack stack, InteractionHand hand,
            BlockHitResult hit, Operation<InteractionResult> original) {
        return Placing.by(player, () -> original.call(player, level, stack, hand, hit));
    }
}
