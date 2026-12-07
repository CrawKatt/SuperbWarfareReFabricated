package com.atsuishio.superbwarfare.mixins;

import com.atsuishio.superbwarfare.entity.vehicle.base.RCEntity;
import org.spongepowered.asm.mixin.injection.Slice;
import com.llamalad7.mixinextras.sugar.Local;
import com.atsuishio.superbwarfare.event.custom.LivingDamagePostCallback;
import com.atsuishio.superbwarfare.entity.vehicle.base.VehicleEntity;
import com.atsuishio.superbwarfare.entity.vehicle.utils.VehicleEntityCollisionUtils;
import com.atsuishio.superbwarfare.item.trinket.ParachuteItem;
import com.atsuishio.superbwarfare.item.weapon.BeastItem;
import com.atsuishio.superbwarfare.event.custom.PlayerXpChangeCallback;
import com.atsuishio.superbwarfare.event.custom.LivingDeathCallback;
import net.minecraft.world.damagesource.DamageSource;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(value = Player.class, priority = 1145)
public abstract class PlayerMixin extends Entity {

    public PlayerMixin(EntityType<?> type, Level world) {
        super(type, world);
    }

    @Inject(method = "die", at = @At("HEAD"), cancellable = true)
    private void superbwarfare$onPlayerDeath(DamageSource source, CallbackInfo ci) {
        var event = new LivingDeathCallback.Event((Player) (Object) this, source);
        LivingDeathCallback.EVENT.invoker().onDeath(event);
        if (event.isCanceled()) ci.cancel();
    }

    @WrapMethod(method = "giveExperiencePoints")
    private void superbwarfare$onXpChange(int amount, Operation<Void> original) {
        PlayerXpChangeCallback.Event event = new PlayerXpChangeCallback.Event((Player) (Object) this, amount);
        PlayerXpChangeCallback.EVENT.invoker().onXpChange(event);
        if (!event.isCanceled()) original.call(event.getAmount());
    }

    /**
     * Code based on @Luke100000's ImmersiveAircraft
     */
    @Inject(method = "wantsToStopRiding", at = @At("HEAD"), cancellable = true)
    public void shouldDismountInjection(CallbackInfoReturnable<Boolean> cir) {
        if (this.getRootVehicle() instanceof VehicleEntity) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "touch(Lnet/minecraft/world/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
    private void superbwarfare$skipRemoteEntityContact(Entity entity, CallbackInfo ci) {
        if (getVehicle() instanceof RCEntity) ci.cancel();
    }

    @Inject(method = "updatePlayerPose()V", at = @At("TAIL"))
    public void updatePostInjection(CallbackInfo ci) {
        if (getRootVehicle() instanceof VehicleEntity) {
            this.setPose(Pose.STANDING);
        }
        var player = (Player) (Object) this;
        if (ParachuteItem.isParachuteOpen(player)) {
            this.setPose(Pose.STANDING);
        }
    }

    @Inject(method = "attack", at = @At("HEAD"))
    public void superbwarfare$beastOnLeftClickEntity(Entity target, CallbackInfo ci) {
        Player player = (Player) (Object) this;
        ItemStack stack = player.getMainHandItem();

        if (stack.getItem() instanceof BeastItem) {
            BeastItem.onLeftClickEntity(stack, player, target);

            if (target instanceof Player targetPlayer
                    && targetPlayer.isBlocking()
                    && targetPlayer.getUseItem().getItem() instanceof ShieldItem) {
                targetPlayer.getCooldowns().addCooldown(targetPlayer.getUseItem().getItem(), 100);
                targetPlayer.stopUsingItem();
                targetPlayer.level().broadcastEntityEvent(targetPlayer, (byte) 30);
            }
        }
    }

    @ModifyArgs(
            method = "attack",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/phys/AABB;inflate(DDD)Lnet/minecraft/world/phys/AABB;",
                    ordinal = 0
            )
    )
    public void superbwarfare$beastSweepHitBox(Args args) {
        Player player = (Player) (Object) this;
        ItemStack stack = player.getMainHandItem();

        if (stack.getItem() instanceof BeastItem) {
            args.set(0, (Double) args.get(0) + 3.0D);
            args.set(1, (Double) args.get(1) + 3.0D);
            args.set(2, (Double) args.get(2) + 3.0D);
        }
    }

    @Inject(method = "actuallyHurt", at = @At("RETURN"), slice = @Slice(from = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;setAbsorptionAmount(F)V", ordinal = 0, shift = At.Shift.AFTER)))
    private void superbwarfare$afterDamage(DamageSource source, float amount, CallbackInfo ci,
                                          @Local(argsOnly = true) float newDamage,
                                          @Local(ordinal = 1) float damageBeforeAbsorption) {
        LivingDamagePostCallback.EVENT.invoker().onDamage((Player) (Object) this, source,
                newDamage, damageBeforeAbsorption - newDamage);
    }

    /**
     * 让原版「站不下就蹲下/匍匐」的姿势回退也能看到 OBB 模式载具：
     * OBB 载具不是原版可碰撞实体，Player#canPlayerFitWithinBlocksAndEntitiesWhen 原本只检查方块和 AABB 实体。
     */
    @Inject(method = "canPlayerFitWithinBlocksAndEntitiesWhen", at = @At("HEAD"), cancellable = true)
    private void sbw$considerVehicleObbForPose(Pose pose, CallbackInfoReturnable<Boolean> cir) {
        Player player = (Player) (Object) this;
        if (player.isPassenger() || player.isSpectator()) return;
        var poseBox = player.getDimensions(pose).makeBoundingBox(player.position()).deflate(1.0E-7D);
        if (VehicleEntityCollisionUtils.blocksPlayerPose(player, poseBox)) {
            cir.setReturnValue(false);
        }
    }
}
