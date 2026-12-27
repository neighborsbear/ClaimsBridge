package io.github.neighborsbear.claimsbridge.mixin.smallships;

import com.talhanation.smallships.world.entity.projectile.AbstractCannonBall;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.event.EventHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Cannon balls move on their own and never announce an impact, so land protection could not stop them. */
@Mixin(AbstractCannonBall.class)
abstract class AbstractCannonBallMixin {
    @Inject(method = "onHit", at = @At("HEAD"), cancellable = true)
    private void claimsBridge$ask(HitResult hit, CallbackInfo ci) {
        AbstractCannonBall self = (AbstractCannonBall) (Object) this;
        if (self.level().isClientSide() || !EventHooks.onProjectileImpact(self, hit)) return;
        self.discard();
        ci.cancel();
    }
}
