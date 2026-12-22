package com.atsuishio.superbwarfare.mixins;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import com.atsuishio.superbwarfare.entity.vehicle.base.VehicleEntity;
import com.atsuishio.superbwarfare.event.ManualAircraftControls;
import com.atsuishio.superbwarfare.event.ClientEventHandler;
import com.atsuishio.superbwarfare.init.ModKeyMappings;
import com.atsuishio.superbwarfare.event.custom.InteractionKeyMappingTriggeredCallback;
import com.atsuishio.superbwarfare.event.custom.ClientLevelLifecycleCallback;
import com.atsuishio.superbwarfare.event.custom.ScreenOpeningCallback;
import com.atsuishio.superbwarfare.item.misc.MonitorItem;
import com.atsuishio.superbwarfare.network.NetworkRegistry;
import com.atsuishio.superbwarfare.network.message.send.ChangeVehicleSeatMessage;
import com.atsuishio.superbwarfare.network.message.send.SwitchVehicleWeaponMessage;
import com.atsuishio.superbwarfare.tools.MinecraftUtil;
import com.kltyton.lumenfx.gpu.LumenGpuBootstrap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public class MinecraftMixin {

    @Shadow
    public Screen screen;

    @Shadow
    @Nullable
    public LocalPlayer player;

    @Shadow
    @Nullable
    public ClientLevel level;

    @Shadow
    @Final
    public Options options;

    // Minecraft recreates the main attachments even on a same-size resize. GL can
    // reuse their IDs, so LumenFX's ID + size cache can still point to old storage.
    @Inject(method = "resizeDisplay", at = @At("HEAD"))
    private void superbWarfare$invalidateLumenFramebuffers(CallbackInfo ci) {
        var backend = LumenGpuBootstrap.directBackend();
        if (backend != null) backend.directDevice().invalidateFramebuffers();
    }

    /**
     * 在可切换座位的载具上，按下潜行键+数字键时切换座位
     * 在有武器的载具上，按下数字键时切换武器
     */
    @Inject(method = "handleKeybinds()V", at = @At("HEAD"), cancellable = true)
    private void handleKeybinds(CallbackInfo ci) {
        if (player == null || !(player.getVehicle() instanceof VehicleEntity vehicle)) return;

        var index = -1;
        for (int i = 0; i < 9; ++i) {
            if (options.keyHotbarSlots[i].isDown()) {
                index = i;
                break;
            }
        }
        if (index == -1) return;

        // shift+数字键 座位更改
        if (vehicle.getMaxPassengers() > 1
                && ManualAircraftControls.seatModifier(player).isDown()
                && index < vehicle.getMaxPassengers()
                && vehicle.getNthEntity(index) == null
        ) {
            ci.cancel();
            options.keyHotbarSlots[index].consumeClick();

            NetworkRegistry.sendToServer(new ChangeVehicleSeatMessage(index));
            vehicle.changeSeat(player, index);

            return;
        }

        var seatIndex = vehicle.getSeatIndex(player);

        boolean selectsMonitor = MonitorItem.isCarrierMonitor(player, player.getInventory().getItem(index));
        if (vehicle.banHand(player) && !selectsMonitor) {
            ci.cancel();
            options.keyHotbarSlots[index].consumeClick();

            // 数字键 武器切换
            if (!ManualAircraftControls.seatModifier(player).isDown()
                    && vehicle.hasWeapon(seatIndex)
                    && vehicle.getWeaponIndex(seatIndex) != index) {
                if (ClientEventHandler.switchVehicleWeaponCooldown <= 0) {
                    NetworkRegistry.sendToServer(new SwitchVehicleWeaponMessage(seatIndex, index, false));
                    ClientEventHandler.switchVehicleWeaponCooldown = 3;
                }
            }
        }
    }

    /// Event for Fabric
    @ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private Screen superbwarfare$onSetScreen(Screen newScreen) {
        return ScreenOpeningCallback.EVENT.invoker().onScreenOpening(this.screen, newScreen);
    }

    @Inject(method = "setLevel", at = @At("HEAD"))
    private void superbwarfare$beforeSetLevel(ClientLevel newLevel, CallbackInfo ci) {
        if (this.level != null && this.level != newLevel) {
            ClientLevelLifecycleCallback.UNLOAD.invoker().onLevel((Minecraft) (Object) this, this.level);
        }
    }

    @Inject(method = "setLevel", at = @At("TAIL"))
    private void superbwarfare$afterSetLevel(ClientLevel newLevel, CallbackInfo ci) {
        ClientLevelLifecycleCallback.LOAD.invoker().onLevel((Minecraft) (Object) this, newLevel);
    }

    @Inject(method = "clearLevel(Lnet/minecraft/client/gui/screens/Screen;)V", at = @At("HEAD"))
    private void superbwarfare$beforeClearLevel(Screen screen, CallbackInfo ci) {
        if (this.level != null) {
            ClientLevelLifecycleCallback.UNLOAD.invoker().onLevel((Minecraft) (Object) this, this.level);
        }
    }

    @Unique
    private boolean superbwarfare$cancelSwing = false;

    @Unique
    private boolean superbwarfare$cancelAttackSwing = false;

    @Inject(method = "startAttack", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/phys/HitResult;getType()Lnet/minecraft/world/phys/HitResult$Type;"),
            cancellable = true)
    private void superbwarfare$onStartAttack(CallbackInfoReturnable<Boolean> cir) {
        var event = new InteractionKeyMappingTriggeredCallback.Event(InteractionHand.MAIN_HAND, true);
        InteractionKeyMappingTriggeredCallback.EVENT.invoker().interact(event);
        superbwarfare$cancelAttackSwing = !event.shouldSwingHand();
        if (event.isCanceled()) {
            if (event.shouldSwingHand()) player.swing(InteractionHand.MAIN_HAND);
            cir.setReturnValue(false);
        }
    }

    @Redirect(method = "startAttack", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;swing(Lnet/minecraft/world/InteractionHand;)V"))
    private void superbwarfare$redirectAttackSwing(LocalPlayer player, InteractionHand hand) {
        if (!superbwarfare$cancelAttackSwing) player.swing(hand);
        superbwarfare$cancelAttackSwing = false;
    }

    @Redirect(method = "continueAttack", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;continueDestroyBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)Z"))
    private boolean superbwarfare$onContinueAttack(MultiPlayerGameMode gameMode, BlockPos pos, Direction face) {
        var event = new InteractionKeyMappingTriggeredCallback.Event(InteractionHand.MAIN_HAND, true);
        InteractionKeyMappingTriggeredCallback.EVENT.invoker().interact(event);
        if (event.isCanceled()) return event.shouldSwingHand();
        return gameMode.continueDestroyBlock(pos, face) && event.shouldSwingHand();
    }

    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void superbwarfare$onStartUseItem(CallbackInfo ci) {
        InteractionKeyMappingTriggeredCallback.Event event = new InteractionKeyMappingTriggeredCallback.Event(InteractionHand.MAIN_HAND);
        InteractionKeyMappingTriggeredCallback.EVENT.invoker().interact(event);
        if (event.isCanceled()) {
            if (player != null && event.shouldSwingHand()) player.swing(event.getHand());
            ci.cancel();
            return;
        }
        superbwarfare$cancelSwing = !event.shouldSwingHand();
    }

    @Redirect(method = "startUseItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;swing(Lnet/minecraft/world/InteractionHand;)V"))
    private void superbwarfare$redirectSwing(LocalPlayer player, InteractionHand hand) {
        if (!superbwarfare$cancelSwing) {
            player.swing(hand);
        }
        superbwarfare$cancelSwing = false;
    }
}
