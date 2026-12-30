package com.atsuishio.superbwarfare.mixins;

import com.atsuishio.superbwarfare.client.ClientRenderHandler;
import com.atsuishio.superbwarfare.event.ClientEventHandler;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public class GuiMixin {

    @Inject(method = "render", at = @At("HEAD"))
    private void superbwarfare$renderOverlays(GuiGraphics guiGraphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        ClientEventHandler.renderVehicleCameraShader(deltaTracker);
        ClientRenderHandler.renderOverlays(guiGraphics, deltaTracker);
    }

    @Inject(method = "renderItemHotbar", at = @At("HEAD"), cancellable = true)
    private void superbWarfare$renderItemHotbar(GuiGraphics guiGraphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        if (ClientEventHandler.shouldCancelHotbar()) {
            ci.cancel();
        }
    }

    @Inject(method = {"renderHearts", "renderFood", "renderExperienceBar"}, at = @At("HEAD"), cancellable = true)
    private void superbWarfare$hideStatusBars(CallbackInfo ci) {
        if (ClientEventHandler.shouldCancelStatusBars()) {
            ci.cancel();
        }
    }

    // Vanilla reserves a 10-pixel row under armor and air even when hearts and food are hidden.
    @ModifyExpressionValue(method = "renderPlayerHealth", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphics;guiHeight()I"))
    private int superbWarfare$positionArmorAndAir(int height) {
        return ClientEventHandler.shouldCancelStatusBars() ? height + 10 : height;
    }

    @ModifyArg(method = "renderPlayerHealth", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/Gui;renderArmor(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/world/entity/player/Player;IIII)V"), index = 4)
    private int superbWarfare$heartRowHeight(int rowHeight) {
        return ClientEventHandler.shouldCancelStatusBars() ? 0 : rowHeight;
    }

    @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
    private void superbWarfare$hideCrosshair(GuiGraphics guiGraphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        if (ClientEventHandler.shouldCancelCrossHair()) {
            ci.cancel();
        }
    }
}
