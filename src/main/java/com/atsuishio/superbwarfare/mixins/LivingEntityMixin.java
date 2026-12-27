package com.atsuishio.superbwarfare.mixins;

import com.atsuishio.superbwarfare.entity.mixin.DamageAccess;
import com.atsuishio.superbwarfare.entity.mixin.ForceMobEffectAccess;
import com.atsuishio.superbwarfare.entity.mixin.ICustomKnockback;
import com.atsuishio.superbwarfare.entity.vehicle.base.RCEntity;
import com.atsuishio.superbwarfare.entity.vehicle.base.VehicleEntity;
import com.atsuishio.superbwarfare.entity.vehicle.remote.RemoteControl;
import com.atsuishio.superbwarfare.entity.vehicle.utils.DeckPresentation;
import com.atsuishio.superbwarfare.entity.vehicle.utils.VehicleCrushUtils;
import com.atsuishio.superbwarfare.event.custom.MobEffectAddedCallback;
import com.atsuishio.superbwarfare.init.ModTags;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import javax.annotation.Nullable;
import java.util.Map;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin implements ICustomKnockback, DamageAccess, ForceMobEffectAccess {

    @Shadow
    @Final
    private Map<MobEffect, MobEffectInstance> activeEffects;

    @Shadow
    protected abstract void onEffectAdded(MobEffectInstance instance, @Nullable Entity source);

    @Shadow
    protected abstract void onEffectUpdated(MobEffectInstance instance, boolean forced, @Nullable Entity source);

    @Shadow
    @Nullable
    protected abstract SoundEvent getDeathSound();

    @Shadow
    protected abstract float getSoundVolume();

    @Shadow
    protected abstract void playHurtSound(DamageSource source);

    @Shadow
    protected abstract void actuallyHurt(DamageSource source, float amount);

    @Shadow
    protected abstract void hurtHelmet(DamageSource source, float amount);

    @Shadow
    protected abstract boolean checkTotemDeathProtection(DamageSource source);

    @Unique
    private double superbwarfare$knockbackStrength = -1;

    @Override
    public void superbWarfare$setKnockbackStrength(double strength) {
        this.superbwarfare$knockbackStrength = strength;
    }

    @Override
    public void superbWarfare$resetKnockbackStrength() {
        this.superbwarfare$knockbackStrength = -1;
    }

    @Override
    public double superbWarfare$getKnockbackStrength() {
        return this.superbwarfare$knockbackStrength;
    }

    @Inject(method = "calculateEntityAnimation(Z)V", at = @At("HEAD"), cancellable = true)
    private void sbw$ignoreDeckMotionForWalk(boolean includeHeight, CallbackInfo ci) {
        if (DeckPresentation.suppressDeckWalk((LivingEntity) (Object) this)) ci.cancel();
    }

    @Inject(method = "tick()V", at = @At("HEAD"))
    private void sbw$updateCrushMovementRestriction(CallbackInfo ci) {
        VehicleCrushUtils.updateMovementRestriction((LivingEntity) (Object) this);
    }

    @Inject(method = {"isPickable()Z", "isPushable()Z"}, at = @At("HEAD"), cancellable = true)
    private void superbwarfare$excludeRemoteOperatorFromCollisions(CallbackInfoReturnable<Boolean> cir) {
        if (((LivingEntity) (Object) this).getVehicle() instanceof RCEntity) cir.setReturnValue(false);
    }

    @Inject(method = "pushEntities()V", at = @At("HEAD"), cancellable = true)
    private void superbwarfare$skipRemoteOperatorPush(CallbackInfo ci) {
        if (((LivingEntity) (Object) this).getVehicle() instanceof RCEntity) ci.cancel();
    }

    @Inject(method = "canAttack(Lnet/minecraft/world/entity/LivingEntity;)Z", at = @At("HEAD"), cancellable = true)
    private void superbwarfare$checkRemoteControlTarget(LivingEntity target, CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof Mob mob && RemoteControl.isExcludedMobTarget(mob, target)) {
            cir.setReturnValue(false);
        }
    }

    @Override
    public SoundEvent superbWarfare$getDeathSound() {
        return this.getDeathSound();
    }

    @Override
    public float superbWarfare$getSoundVolume() {
        return this.getSoundVolume();
    }

    @Override
    public void superbWarfare$playHurtSound(DamageSource source) {
        this.playHurtSound(source);
    }

    @Override
    public void superbWarfare$actuallyHurt(DamageSource source, float amount) {
        this.actuallyHurt(source, amount);
    }

    @Override
    public void superbWarfare$hurtHelmet(DamageSource source, float amount) {
        this.hurtHelmet(source, amount);
    }

    @Override
    public boolean superbWarfare$checkTotemDeathProtection(DamageSource source) {
        return this.checkTotemDeathProtection(source);
    }

    @Override
    public boolean superbWarfare$addEffectUnchecked(
            MobEffectInstance instance,
            @Nullable Entity source
    ) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.level().isClientSide) {
            return false;
        }

        MobEffectInstance old = this.activeEffects.get(instance.getEffect());
        if (old == null) {
            this.activeEffects.put(instance.getEffect(), instance);
            this.onEffectAdded(instance, source);
            MobEffectAddedCallback.EVENT.invoker().onAdded(self, instance, source);
            return true;
        }

        if (old.update(instance)) {
            this.onEffectUpdated(old, true, source);
            MobEffectAddedCallback.EVENT.invoker().onAdded(self, instance, source);
            return true;
        }

        return false;
    }

    @Inject(method = "dismountVehicle", at = @At("RETURN"))
    private void superbwarfare$dismountVehicle(Entity vehicle, CallbackInfo ci) {
        if (vehicle instanceof VehicleEntity vehicleEntity) {
            vehicleEntity.removeSeatIndexTag((LivingEntity) (Object) this);
        }
    }

    @Shadow
    @Nullable
    public DamageSource lastDamageSource;

    @Shadow
    public long lastDamageStamp;

    @Inject(method = "playHurtSound", at = @At("HEAD"), cancellable = true)
    protected void playHurtSound(DamageSource pSource, CallbackInfo ci) {
        if (pSource.is(ModTags.DamageTypes.NO_HURT_EFFECT)) {
            ci.cancel();
        }
    }

    @Inject(method = "handleDamageEvent", at = @At("HEAD"), cancellable = true)
    public void handleDamageEvent(DamageSource pSource, CallbackInfo ci) {
        if (pSource.is(ModTags.DamageTypes.NO_HURT_EFFECT)) {
            ci.cancel();

            LivingEntity living = (LivingEntity) (Object) this;
            living.invulnerableTime = 0;
            living.hurtTime = 0;
            living.hurtDuration = 0;
            this.lastDamageSource = pSource;
            this.lastDamageStamp = living.level().getGameTime();
        }
    }
}
