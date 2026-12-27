package com.atsuishio.superbwarfare.mixins;

import org.spongepowered.asm.mixin.injection.Slice;
import com.atsuishio.superbwarfare.data.gun.GravityImpact;
import com.atsuishio.superbwarfare.event.custom.LivingDamagePostCallback;
import com.atsuishio.superbwarfare.entity.mixin.DamageAccess;
import com.atsuishio.superbwarfare.entity.mixin.DamageContainer;
import com.atsuishio.superbwarfare.entity.mixin.ForceMobEffectAccess;
import com.atsuishio.superbwarfare.entity.mixin.ICustomKnockback;
import com.atsuishio.superbwarfare.entity.vehicle.base.RCEntity;
import com.atsuishio.superbwarfare.entity.vehicle.base.VehicleEntity;
import com.atsuishio.superbwarfare.entity.vehicle.remote.RemoteControl;
import com.atsuishio.superbwarfare.entity.vehicle.utils.DeckPresentation;
import com.atsuishio.superbwarfare.entity.vehicle.utils.VehicleCrushUtils;
import com.atsuishio.superbwarfare.event.ClientEventHandler;
import com.atsuishio.superbwarfare.event.LivingEventHandler;
import com.atsuishio.superbwarfare.event.custom.LivingHealCallback;
import com.atsuishio.superbwarfare.event.custom.LivingDeathCallback;
import com.atsuishio.superbwarfare.event.custom.LivingDropsCallback;
import com.atsuishio.superbwarfare.event.custom.LivingExperienceDropCallback;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.atsuishio.superbwarfare.event.custom.LivingHurtCallback;
import com.atsuishio.superbwarfare.event.custom.LivingIncomingDamageCallback;
import com.atsuishio.superbwarfare.event.custom.MobEffectAddedEvent;
import com.atsuishio.superbwarfare.init.ModTags;
import com.atsuishio.superbwarfare.mobeffect.BurnMobEffect;
import com.atsuishio.superbwarfare.mobeffect.PhosphorusFireMobEffect;
import com.atsuishio.superbwarfare.mobeffect.ShockMobEffect;
import com.atsuishio.superbwarfare.mobeffect.TraumaMobEffect;
import com.atsuishio.superbwarfare.tools.MinecraftUtil;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalFloatRef;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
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

import javax.annotation.Nullable;
import java.util.Map;
import java.util.Stack;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin implements ICustomKnockback, DamageAccess, ForceMobEffectAccess {

    @Shadow
    @Final
    private Map<Holder<MobEffect>, MobEffectInstance> activeEffects;

    @Shadow
    protected abstract void onEffectAdded(MobEffectInstance instance, @Nullable Entity source);

    @Shadow
    protected abstract void onEffectUpdated(MobEffectInstance instance, boolean forced, @Nullable Entity source);

    @Unique
    protected final Stack<DamageContainer> damageContainers = new Stack<>();

    @Shadow
    @Nullable
    protected abstract SoundEvent getDeathSound();

    @Shadow
    protected abstract float getSoundVolume();

    @Shadow
    protected abstract void playHurtSound(DamageSource pSource);

    @Shadow
    protected abstract void actuallyHurt(DamageSource pDamageSource, float pDamageAmount);

    @Shadow
    public abstract void hurtHelmet(DamageSource pDamageSource, float pDamageAmount);

    @Shadow
    protected abstract boolean checkTotemDeathProtection(DamageSource pDamageSource);

    @Unique
    private DamageSource superbwarfare$dropSource;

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

    @Inject(method = "setSprinting(Z)V", at = @At("HEAD"), cancellable = true)
    public void setSprinting(boolean pSprinting, CallbackInfo ci) {
        if (((LivingEntity) (Object) this) instanceof Player player && player.level().isClientSide) {
            if (pSprinting && ClientEventHandler.zoom) {
                ci.cancel();
            }
        }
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
    public void superbWarfare$playHurtSound(DamageSource pSource) {
        this.playHurtSound(pSource);
    }

    @Override
    public void superbWarfare$actuallyHurt(DamageSource pDamageSource, float pDamageAmount) {
        this.actuallyHurt(pDamageSource, pDamageAmount);
    }

    @Override
    public void superbWarfare$hurtHelmet(DamageSource pDamageSource, float pDamageAmount) {
        this.hurtHelmet(pDamageSource, pDamageAmount);
    }

    @Override
    public boolean superbWarfare$checkTotemDeathProtection(DamageSource pDamageSource) {
        return this.checkTotemDeathProtection(pDamageSource);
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
        MinecraftUtil.postEvent(
                new MobEffectAddedEvent(self, old, instance, source)
        );

        boolean applied = false;
        if (old == null) {
            this.activeEffects.put(instance.getEffect(), instance);
            this.onEffectAdded(instance, source);
            instance.onEffectAdded(self);
            applied = true;
        } else if (old.update(instance)) {
            this.onEffectUpdated(old, true, source);
            applied = true;
        }

        instance.onEffectStarted(self);
        return applied;
    }
    @Inject(method = "dismountVehicle", at = @At("RETURN"))
    private void dismountVehicle(Entity pVehicle, CallbackInfo ci) {
        if (pVehicle instanceof VehicleEntity vehicle) {
            vehicle.removeSeatIndexTag(((LivingEntity) (Object) this));
        }
    }

    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    private void superbwarfare$onHurt(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        LivingEntity self = (LivingEntity) (Object) this;
        Entity directEntity = source.getDirectEntity();

        if (directEntity instanceof LivingEntity attacker && ShockMobEffect.shouldCancelDamage(attacker)) {
            cir.setReturnValue(false);
            return;
        }

        if (LivingEventHandler.onEntityAttacked(self, source, amount)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isSleeping()Z"), cancellable = true)
    private void superbwarfare$onIncomingDamage(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir, @Local(argsOnly = true) LocalFloatRef damage) {
        LivingIncomingDamageCallback.Event event = new LivingIncomingDamageCallback.Event(
                (LivingEntity) (Object) this, source, amount
        );
        LivingIncomingDamageCallback.EVENT.invoker().onIncomingDamage(event);
        if (event.isCanceled()) {
            cir.setReturnValue(false);
        } else {
            damage.set(LivingEventHandler.onEntityHurt(event.getEntity(), source, event.getAmount()));
        }
    }

    @ModifyVariable(method = "hurt", at = @At("HEAD"), argsOnly = true)
    private float superbwarfare$modifyHurtAmount(float amount, DamageSource source) {
        LivingEntity self = (LivingEntity) (Object) this;
        LivingHurtCallback.Event event = new LivingHurtCallback.Event(self, source, amount);
        LivingHurtCallback.EVENT.invoker().onLivingHurt(event);
        return TraumaMobEffect.modifyIncomingDamage(
                self,
                event.getAmount()
        );
    }

    @Inject(method = "heal(F)V", at = @At("HEAD"), cancellable = true)
    private void superbwarfare$onLivingHeal(float healAmount, CallbackInfo ci) {
        LivingEntity entity = (LivingEntity) (Object) this;
        LivingHealCallback.Event event = new LivingHealCallback.Event(entity, healAmount);
        LivingHealCallback.EVENT.invoker().onLivingHeal(event);
        ci.cancel();

        if (!event.isCanceled() && event.getAmount() > 0.0F && entity.getHealth() > 0.0F) {
            entity.setHealth(entity.getHealth() + TraumaMobEffect.modifyHeal(entity, event.getAmount()));
        }
    }

    @ModifyVariable(method = "knockback(DDD)V", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private double superbwarfare$customKnockback(double strength) {
        float customStrength = LivingEventHandler.onKnockback((LivingEntity) (Object) this);
        return customStrength >= 0 ? customStrength : strength;
    }

    @WrapMethod(method = "causeFallDamage")
    private boolean superbwarfare$vehicleFallProtection(float fallDistance, float damageMultiplier,
                                                      DamageSource source, Operation<Boolean> original) {
        LivingEntity entity = (LivingEntity) (Object) this;
        boolean canceled = LivingEventHandler.onEntityFall(entity, fallDistance, damageMultiplier);
        if (!entity.level().isClientSide) {
            damageMultiplier = GravityImpact.fall(entity, damageMultiplier, canceled);
        }
        return !canceled && original.call(fallDistance, damageMultiplier, source);
    }

    @Override
    public Stack<DamageContainer> superbwarfare$getDamageContainers() {
        return this.damageContainers;
    }

    @Inject(method = "canBeAffected", at = @At("HEAD"), cancellable = true)
    private void superbwarfare$vehicleEffectImmunity(
            MobEffectInstance effectInstance,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (LivingEventHandler.onEffectApply((LivingEntity) (Object) this, effectInstance)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(
            method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z",
            at = @At(
                    value = "INVOKE",
                    target = "Ljava/util/Map;get(Ljava/lang/Object;)Ljava/lang/Object;",
                    shift = At.Shift.AFTER
            )
    )
    private void superbwarfare$onAddEffect(
            MobEffectInstance effectInstance,
            @Nullable Entity source,
            CallbackInfoReturnable<Boolean> cir
    ) {
        MinecraftUtil.postEvent(
                new MobEffectAddedEvent(
                        (LivingEntity) (Object) this,
                        this.activeEffects.get(effectInstance.getEffect()),
                        effectInstance,
                        source
                )
        );
    }

    @Inject(method = "onEffectRemoved", at = @At("HEAD"))
    private void superbwarfare$onEffectRemoved(
            MobEffectInstance effectInstance,
            CallbackInfo ci
    ) {
        BurnMobEffect.onBurnRemoved(
                (LivingEntity) (Object) this,
                effectInstance
        );

        PhosphorusFireMobEffect.onPhosphorusFireRemoved(
                (LivingEntity) (Object) this,
                effectInstance
        );

        ShockMobEffect.onShockRemoved(
                (LivingEntity) (Object) this,
                effectInstance
        );
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void superbwarfare$mobEffectTick(CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;

        BurnMobEffect.onLivingTick(self);
        PhosphorusFireMobEffect.onLivingTick(self);
        ShockMobEffect.onLivingTick(self);
    }

    @Shadow
    protected int lastHurtByPlayerTime;

    @Shadow
    @Nullable
    protected Player lastHurtByPlayer;

    @Inject(method = "die", at = @At("HEAD"), cancellable = true)
    private void superbwarfare$onLivingDeath(DamageSource source, CallbackInfo ci) {
        var event = new LivingDeathCallback.Event((LivingEntity) (Object) this, source);
        LivingDeathCallback.EVENT.invoker().onDeath(event);
        if (event.isCanceled()) ci.cancel();
    }

    @WrapMethod(method = "dropAllDeathLoot")
    private void superbwarfare$onLivingDrops(ServerLevel level, DamageSource source, Operation<Void> original) {
        var event = new LivingDropsCallback.Event((LivingEntity) (Object) this, source, lastHurtByPlayerTime > 0);
        LivingDropsCallback.beginCapture(event);
        try {
            original.call(level, source);
        } finally {
            LivingDropsCallback.endCapture();
        }
        LivingDropsCallback.EVENT.invoker().onDrops(event);
        if (!event.isCanceled()) event.getDrops().forEach(level::addFreshEntity);
    }

    @WrapOperation(method = "dropExperience",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getExperienceReward(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/Entity;)I"))
    private int superbwarfare$onExperienceDrop(LivingEntity entity, ServerLevel level, Entity attacker, Operation<Integer> original) {
        var event = new LivingExperienceDropCallback.Event(entity, lastHurtByPlayer, original.call(entity, level, attacker));
        LivingExperienceDropCallback.EVENT.invoker().onExperienceDrop(event);
        return event.isCanceled() ? 0 : event.getDroppedExperience();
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

    @Inject(method = "actuallyHurt", at = @At("RETURN"), slice = @Slice(from = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;setAbsorptionAmount(F)V", ordinal = 0, shift = At.Shift.AFTER)))
    private void superbwarfare$afterDamage(DamageSource source, float amount, CallbackInfo ci,
                                          @Local(argsOnly = true) float newDamage,
                                          @Local(ordinal = 1) float damageBeforeAbsorption) {
        LivingDamagePostCallback.EVENT.invoker().onDamage((LivingEntity) (Object) this, source,
                newDamage, damageBeforeAbsorption - newDamage);
    }
}
