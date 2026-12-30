package com.atsuishio.superbwarfare.mixins;

import com.atsuishio.superbwarfare.client.ClientRenderHandler;
import com.atsuishio.superbwarfare.client.shader.VehicleCameraShaderHandler;
import com.atsuishio.superbwarfare.event.custom.RenderGuiOverlayCallback;
import com.atsuishio.superbwarfare.event.custom.RenderGuiOverlayCallback.Overlay;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public class GuiMixin {

    @Inject(method = "render", at = @At("HEAD"))
    private void superbwarfare$renderVehicleCameraShader(GuiGraphics guiGraphics, float partialTick, CallbackInfo ci) {
        VehicleCameraShaderHandler.INSTANCE.renderGui(partialTick);
    }

    @Inject(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/mojang/blaze3d/systems/RenderSystem;enableBlend()V",
                    ordinal = 0,
                    shift = At.Shift.AFTER
            )
    )
    private void superbwarfare$renderOverlaysBelowVanilla(GuiGraphics guiGraphics, float partialTick, CallbackInfo ci) {
        ClientRenderHandler.renderOverlays(guiGraphics, partialTick);
        RenderSystem.enableBlend();
    }

    @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
    private void superbwarfare$onRenderCrosshair(GuiGraphics guiGraphics, CallbackInfo ci) {
        if (RenderGuiOverlayCallback.isCanceled(Overlay.CROSSHAIR)) {
            ci.cancel();
        }
    }

    @Inject(method = "renderHotbar", at = @At("HEAD"), cancellable = true)
    private void superbwarfare$onRenderHotbar(float partialTick, GuiGraphics guiGraphics, CallbackInfo ci) {
        if (RenderGuiOverlayCallback.isCanceled(Overlay.HOTBAR)) {
            ci.cancel();
        }
    }

    // Vanilla positions armor before drawing the hearts. Reuse the first row when health is hidden.
    @ModifyVariable(method = "renderPlayerHealth", at = @At("STORE"), index = 17)
    private int superbwarfare$positionArmor(int armorY, @Local(index = 12) int baseY,
                                           @Share("hideHealth") LocalBooleanRef hideHealth) {
        hideHealth.set(RenderGuiOverlayCallback.isCanceled(Overlay.PLAYER_HEALTH));
        return hideHealth.get() ? baseY : armorY;
    }

    @WrapWithCondition(method = "renderPlayerHealth", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/Gui;renderHearts(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/world/entity/player/Player;IIIIFIIIZ)V"))
    private boolean superbwarfare$renderHearts(Gui gui, GuiGraphics graphics, Player player, int x, int y,
                                              int rowHeight, int regenIndex, float maxHealth, int health,
                                              int displayHealth, int absorption, boolean blink,
                                              @Share("hideHealth") LocalBooleanRef hideHealth) {
        return !hideHealth.get();
    }

    @ModifyExpressionValue(method = "renderPlayerHealth", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/Gui;getVehicleMaxHearts(Lnet/minecraft/world/entity/LivingEntity;)I"))
    private int superbwarfare$onRenderFood(int vehicleHearts) {
        // A nonzero count skips food, and ceil(-1 / 10.0) reserves zero rows above the air bar.
        return vehicleHearts == 0 && RenderGuiOverlayCallback.isCanceled(Overlay.FOOD_LEVEL) ? -1 : vehicleHearts;
    }

    @Inject(method = "renderExperienceBar", at = @At("HEAD"), cancellable = true)
    private void superbwarfare$onRenderExperienceBar(GuiGraphics guiGraphics, int x, CallbackInfo ci) {
        if (RenderGuiOverlayCallback.isCanceled(Overlay.EXPERIENCE_BAR)) {
            ci.cancel();
        }
    }
}
