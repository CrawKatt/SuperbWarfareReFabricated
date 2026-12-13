package com.atsuishio.superbwarfare.mixins;

import com.atsuishio.superbwarfare.client.renderer.RenderTargetStencil;
import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.GL30;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(RenderTarget.class)
public abstract class RenderTargetMixin implements RenderTargetStencil {
    @Unique
    private boolean superbwarfare$stencilEnabled;

    @Override
    public void superbwarfare$enableStencil() {
        if (superbwarfare$stencilEnabled) return;
        superbwarfare$stencilEnabled = true;
        RenderTarget target = (RenderTarget) (Object) this;
        target.resize(target.viewWidth, target.viewHeight, Minecraft.ON_OSX);
    }

    @Override
    public boolean superbwarfare$isStencilEnabled() {
        return superbwarfare$stencilEnabled;
    }

    @ModifyArgs(method = "createBuffers", at = @At(
            value = "INVOKE",
            target = "Lcom/mojang/blaze3d/platform/GlStateManager;_texImage2D(IIIIIIIILjava/nio/IntBuffer;)V",
            ordinal = 0, remap = false
    ))
    private void superbwarfare$depthStencilFormat(Args args) {
        if (!superbwarfare$stencilEnabled) return;
        args.set(2, GL30.GL_DEPTH32F_STENCIL8);
        args.set(6, GL30.GL_DEPTH_STENCIL);
        args.set(7, GL30.GL_FLOAT_32_UNSIGNED_INT_24_8_REV);
    }

    @ModifyConstant(method = "createBuffers", constant = @Constant(intValue = GL30.GL_DEPTH_ATTACHMENT))
    private int superbwarfare$depthStencilAttachment(int attachment) {
        return superbwarfare$stencilEnabled ? GL30.GL_DEPTH_STENCIL_ATTACHMENT : attachment;
    }
}
