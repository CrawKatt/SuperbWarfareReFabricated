package com.atsuishio.superbwarfare.mixins;

import com.atsuishio.superbwarfare.entity.mixin.ExplosionAccess;
import com.atsuishio.superbwarfare.event.LivingEventHandler;
import com.atsuishio.superbwarfare.event.custom.ExplosionDetonateCallback;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.List;

/**
 * Implements ExplosionAccess to expose the explosion radius field
 * to both client and server code without reflection.
 */
@Mixin(Explosion.class)
public abstract class ExplosionMixin implements ExplosionAccess {

    @Shadow
    @Final
    private float radius;

    @Shadow @Final
    private DamageSource damageSource;

    @Shadow @Final
    private Level level;

    @Unique
    @Override
    public DamageSource superbwarfare$getDamageSource() {
        return this.damageSource;
    }

    @Unique
    @Override
    public float superbwarfare$getRadius() {
        return this.radius;
    }

    @ModifyExpressionValue(method = "explode", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;getEntities(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"))
    private List<Entity> superbwarfare$onExplosionDetonate(List<Entity> entities) {
        ExplosionDetonateCallback.EVENT.invoker().onExplosionDetonate(
                new ExplosionDetonateCallback.Detonate(level, (Explosion) (Object) this, entities));
        return entities;
    }

    @Redirect(
            method = "explode",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/Entity;setDeltaMovement(Lnet/minecraft/world/phys/Vec3;)V"
            )
    )
    private void superbwarfare$cancelVehicleKnockback(Entity entity, Vec3 deltaMovement) {
        if (!LivingEventHandler.onExplosionKnockback(entity)) {
            entity.setDeltaMovement(deltaMovement);
        }
    }
}
