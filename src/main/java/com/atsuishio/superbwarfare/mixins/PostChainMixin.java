package com.atsuishio.superbwarfare.mixins;

import com.atsuishio.superbwarfare.client.renderer.RenderTargetStencil;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.renderer.PostChain;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PostChain.class)
public abstract class PostChainMixin {
    @Shadow @Final private RenderTarget screenTarget;

    @Inject(method = "addTempTarget", at = @At("TAIL"))
    private void superbwarfare$copyStencil(String name, int width, int height, CallbackInfo ci, @Local RenderTarget target) {
        if (((RenderTargetStencil) screenTarget).superbwarfare$isStencilEnabled()) {
            ((RenderTargetStencil) target).superbwarfare$enableStencil();
        }
    }
}
