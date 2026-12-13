package com.milo.client.mixin;

import com.milo.client.modules.Movement;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Camera.class)
public class CameraMixin {
    @Inject(method = "calculateFov", at = @At("RETURN"), cancellable = true, require = 0)
    private void milo$zoom(CallbackInfoReturnable<Float> cir) {
        cir.setReturnValue(Movement.ZOOM.apply(cir.getReturnValue()));
    }
}
