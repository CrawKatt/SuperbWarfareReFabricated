package com.atsuishio.superbwarfare.mixins;

import com.atsuishio.superbwarfare.entity.vehicle.base.RCEntity;
import com.atsuishio.superbwarfare.event.custom.EntityTravelCallback;
import com.atsuishio.superbwarfare.event.custom.LivingDeathCallback;
import com.atsuishio.superbwarfare.event.custom.LivingDropsCallback;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.DimensionTransition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayer.class)
public class ServerPlayerMixin {
    @Inject(method = "changeDimension", at = @At("HEAD"), cancellable = true)
    private void superbwarfare$onTravel(DimensionTransition transition, CallbackInfoReturnable<Entity> cir) {
        if (!EntityTravelCallback.EVENT.invoker().allow((Entity) (Object) this, transition)) cir.setReturnValue(null);
    }

    @Inject(method = "die", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/GameRules;getBoolean(Lnet/minecraft/world/level/GameRules$Key;)Z", ordinal = 0), cancellable = true)
    private void superbwarfare$onPlayerDeath(DamageSource source, CallbackInfo ci) {
        var event = new LivingDeathCallback.Event((ServerPlayer) (Object) this, source);
        LivingDeathCallback.EVENT.invoker().onDeath(event);
        if (event.isCanceled()) ci.cancel();
    }

    @WrapOperation(method = "drop(Lnet/minecraft/world/item/ItemStack;ZZ)Lnet/minecraft/world/entity/item/ItemEntity;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean superbwarfare$captureLivingDrop(Level level, Entity drop, Operation<Boolean> original) {
        if (drop instanceof ItemEntity item && LivingDropsCallback.captureDrop((Entity) (Object) this, item)) return true;
        return original.call(level, drop);
    }

    @Inject(method = "drop(Z)Z", at = @At("HEAD"), cancellable = true)
    private void superbwarfare$preventRemoteDrop(boolean fullStack, CallbackInfoReturnable<Boolean> cir) {
        var player = (ServerPlayer) (Object) this;
        if (player.getVehicle() instanceof RCEntity) {
            // Correct a predicted drop if the client has yet to receive the passenger update.
            var inventory = player.getInventory();
            player.connection.send(new ClientboundContainerSetSlotPacket(
                    ClientboundContainerSetSlotPacket.PLAYER_INVENTORY, 0, inventory.selected, inventory.getSelected()));
            cir.setReturnValue(false);
        }
    }
}
