package com.atsuishio.superbwarfare.mixins;

import com.atsuishio.superbwarfare.entity.vehicle.base.RCEntity;
import com.atsuishio.superbwarfare.entity.vehicle.base.VehicleEntity;
import com.atsuishio.superbwarfare.entity.vehicle.fastrope.FastRopeEntity;
import com.atsuishio.superbwarfare.entity.vehicle.utils.VehicleEntityCollisionUtils;
import com.atsuishio.superbwarfare.event.PlayerEventHandler;
import com.atsuishio.superbwarfare.event.custom.LivingDamageCallback;
import com.atsuishio.superbwarfare.event.custom.LivingHurtCallback;
import com.atsuishio.superbwarfare.event.custom.PlayerXpChangeCallback;
import com.atsuishio.superbwarfare.item.weapon.BeastItem;
import com.atsuishio.superbwarfare.item.curio.ParachuteItem;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalFloatRef;
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(value = Player.class, priority = 1145)
public abstract class PlayerMixin extends Entity {

    public PlayerMixin(EntityType<?> type, Level world) {
        super(type, world);
    }

    @ModifyExpressionValue(method = "actuallyHurt",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/player/Player;isInvulnerableTo(Lnet/minecraft/world/damagesource/DamageSource;)Z"))
    private boolean superbwarfare$onLivingHurt(
            boolean invulnerable,
            @Local(argsOnly = true) DamageSource source,
            @Local(argsOnly = true) LocalFloatRef amount
    ) {
        if (invulnerable) return true;

        LivingHurtCallback.Event event = new LivingHurtCallback.Event((Player) (Object) this, source, amount.get());
        LivingHurtCallback.EVENT.invoker().onLivingHurt(event);
        amount.set(event.getAmount());
        return event.isCanceled() || event.getAmount() <= 0.0F;
    }

    @ModifyVariable(method = "actuallyHurt", at = @At("LOAD"), argsOnly = true, ordinal = 0,
            slice = @Slice(from = @At(value = "INVOKE", target = "Ljava/lang/Math;round(F)I")))
    private float superbwarfare$onLivingDamage(float damage, DamageSource source) {
        LivingDamageCallback.Event event = new LivingDamageCallback.Event((Player) (Object) this, source, damage);
        LivingDamageCallback.EVENT.invoker().onLivingDamage(event);
        return event.isCanceled() ? 0.0F : event.getAmount();
    }

    @Inject(method = "giveExperiencePoints(I)V", at = @At("HEAD"), cancellable = true)
    private void superbwarfare$onXpChange(int amount, CallbackInfo ci, @Local(argsOnly = true) LocalIntRef experience) {
        PlayerXpChangeCallback.Event event = new PlayerXpChangeCallback.Event((Player) (Object) this, amount);
        PlayerXpChangeCallback.EVENT.invoker().onXpChange(event);
        if (event.isCanceled()) {
            ci.cancel();
        } else {
            experience.set(event.getAmount());
        }
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void superbwarfare$onPlayerTick(CallbackInfo ci) {
        PlayerEventHandler.onPlayerTick((Player) (Object) this);
    }

    // Keep vanilla's separate X, Z and diagonal sneak-edge reductions, including block/deck seams.
    @WrapOperation(method = {"maybeBackOffFromEdge", "isAboveGround"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;noCollision(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;)Z"))
    private boolean sbw$deckEdge(Level level, Entity entity, AABB probe, Operation<Boolean> original) {
        return original.call(level, entity, probe) && !VehicleEntityCollisionUtils.supportsEdge((Player) (Object) this, probe);
    }

    /**
     * Code based on @Luke100000's ImmersiveAircraft
     */
    @Inject(method = "wantsToStopRiding", at = @At("HEAD"), cancellable = true)
    public void shouldDismountInjection(CallbackInfoReturnable<Boolean> cir) {
        if (this.getRootVehicle() instanceof VehicleEntity || this.getVehicle() instanceof FastRopeEntity) {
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

    @ModifyArg(
            method = "attack",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/Level;getEntitiesOfClass(Ljava/lang/Class;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"
            ),
            index = 1
    )
    private AABB superbwarfare$expandBeastSweepBox(AABB box) {
        var player = (Player) (Object) this;
        return player.getMainHandItem().getItem() instanceof BeastItem ? box.inflate(3) : box;
    }
}
