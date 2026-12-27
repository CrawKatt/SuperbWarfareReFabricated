package com.atsuishio.superbwarfare.mixins;

import com.atsuishio.superbwarfare.capability.PersistentDataAccessor;
import com.atsuishio.superbwarfare.data.gun.GravityImpact;
import com.atsuishio.superbwarfare.entity.mixin.OBBHitter;
import com.atsuishio.superbwarfare.entity.vehicle.base.RCEntity;
import com.atsuishio.superbwarfare.entity.vehicle.base.VehicleEntity;
import com.atsuishio.superbwarfare.entity.vehicle.utils.VehicleCrushUtils;
import com.atsuishio.superbwarfare.entity.vehicle.utils.VehicleEntityCollisionUtils;
import com.atsuishio.superbwarfare.entity.vehicle.utils.VehicleMotionUtils;
import com.atsuishio.superbwarfare.event.DeployedWeaponHandler;
import com.atsuishio.superbwarfare.event.custom.EntityMountCallback;
import com.atsuishio.superbwarfare.event.custom.EntityTravelCallback;
import com.atsuishio.superbwarfare.event.custom.LivingDropsCallback;
import com.atsuishio.superbwarfare.item.gun.GunItem;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.DimensionTransition;
import com.atsuishio.superbwarfare.item.gun.launcher.SuperStarShooterItem;
import com.atsuishio.superbwarfare.tools.OBB;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.joml.Math;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import javax.annotation.Nullable;

@Mixin(Entity.class)
public abstract class EntityMixin implements OBBHitter, PersistentDataAccessor {

    @Shadow
    @Nullable
    public abstract Entity getVehicle();

    @Shadow
    private AABB bb;
    @Shadow
    private float eyeHeight;

    @Shadow
    public abstract Vec3 position();

    @Shadow
    private Vec3 position;
    @Unique
    public OBB.Part sbw$currentHitPart;
    @Unique
    public String sbw$currentHitTurretId;

    @Shadow
    public abstract EntityDimensions getDimensions(Pose pose);

    @Unique
    private CompoundTag superbwarfare$persistentData;

    @Override
    public CompoundTag superbwarfare$getPersistentData() {
        if (this.superbwarfare$persistentData == null) {
            this.superbwarfare$persistentData = new CompoundTag();
        }
        return this.superbwarfare$persistentData;
    }

    @Inject(method = "changeDimension", at = @At("HEAD"), cancellable = true)
    private void superbwarfare$onTravel(DimensionTransition transition, CallbackInfoReturnable<Entity> cir) {
        if (!EntityTravelCallback.EVENT.invoker().allow((Entity) (Object) this, transition)) cir.setReturnValue(null);
    }

    @Inject(method = "startRiding(Lnet/minecraft/world/entity/Entity;Z)Z", at = @At("HEAD"), cancellable = true)
    private void superbwarfare$onMount(Entity vehicle, boolean force, CallbackInfoReturnable<Boolean> cir) {
        if (!EntityMountCallback.EVENT.invoker().allow((Entity) (Object) this, vehicle, true)) cir.setReturnValue(false);
    }

    @Inject(method = "removeVehicle", at = @At("HEAD"), cancellable = true)
    private void superbwarfare$onDismount(CallbackInfo ci) {
        Entity vehicle = getVehicle();
        if (vehicle != null && !EntityMountCallback.EVENT.invoker().allow((Entity) (Object) this, vehicle, false)) ci.cancel();
    }

    @Inject(method = "saveWithoutId", at = @At("HEAD"))
    private void superbwarfare$savePersistentData(CompoundTag tag, CallbackInfoReturnable<CompoundTag> cir) {
        if (this.superbwarfare$persistentData != null) {
            tag.put("NeoForgeData", this.superbwarfare$persistentData.copy());
        }
    }

    @Inject(method = "load", at = @At("HEAD"))
    private void superbwarfare$loadPersistentData(CompoundTag tag, CallbackInfo ci) {
        if (tag.contains("NeoForgeData", CompoundTag.TAG_COMPOUND)) {
            this.superbwarfare$persistentData = tag.getCompound("NeoForgeData");
        }
    }

    @Override
    public OBB.Part sbw$getCurrentHitPart() {
        return this.sbw$currentHitPart;
    }

    @Override
    public void sbw$setCurrentHitPart(OBB.@NotNull Part part) {
        this.sbw$currentHitPart = part;
    }

    @Override
    public String sbw$getCurrentHitTurretId() {
        return this.sbw$currentHitTurretId;
    }

    @Override
    public void sbw$setCurrentHitTurretId(String turretId) {
        this.sbw$currentHitTurretId = turretId;
    }

    @Override
    public boolean sbw$isPinned() {
        return (Object) this instanceof LivingEntity living && VehicleCrushUtils.response(living).getPinned();
    }

    // Lock self-propelled travel, including AI jumps, but not pistons or hull carry.
    @Inject(method = "move(Lnet/minecraft/world/entity/MoverType;Lnet/minecraft/world/phys/Vec3;)V",
            at = @At("HEAD"), cancellable = true)
    private void sbw$blockMoveWhilePinned(MoverType type, Vec3 movement, CallbackInfo ci) {
        if (type == MoverType.SELF && (Object) this instanceof LivingEntity living
                && VehicleMotionUtils.locksDeckMovement(living)) {
            living.setDeltaMovement(Vec3.ZERO);
            living.setOnGround(true);
            living.fallDistance = 0;
            ci.cancel();
            return;
        }
        if (sbw$isPinned()) {
            ((Entity) (Object) this).setDeltaMovement(Vec3.ZERO);
            ci.cancel();
        }
    }

    @WrapOperation(method = "move", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;collide(Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 sbw$trackImpact(Entity entity, Vec3 requested, Operation<Vec3> original, MoverType type, Vec3 movement) {
        Vec3 allowed = original.call(entity, requested);
        if (type == MoverType.SELF && entity instanceof LivingEntity living && !entity.level().isClientSide) {
            GravityImpact.record(living, requested, allowed);
        }
        return allowed;
    }

    @Inject(method = "move", at = @At("TAIL"))
    private void sbw$finishImpact(MoverType type, Vec3 movement, CallbackInfo ci) {
        if (type == MoverType.SELF && (Object) this instanceof LivingEntity living && !living.level().isClientSide) {
            GravityImpact.finish(living);
        }
    }

    @Inject(method = "baseTick", at = @At("RETURN"))
    private void sbw$followPresentedDeck(CallbackInfo ci) {
        if ((Object) this instanceof Player player && player.isLocalPlayer()) {
            VehicleMotionUtils.followPresentedDeck(player);
        }
    }

    /** Submit the full body's allowed move before vanilla derives collision, sprint and fall flags. */
    @Inject(method = "collide(Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;",
            at = @At("RETURN"), cancellable = true)
    private void sbw$clipVehicleParts(Vec3 requested, CallbackInfoReturnable<Vec3> cir) {
        Vec3 terrain = cir.getReturnValue();
        Vec3 allowed = VehicleEntityCollisionUtils.clipMovement((Entity) (Object) this, terrain);
        if (allowed != terrain) cir.setReturnValue(allowed);
    }

    @Inject(method = "turn(DD)V", at = @At("HEAD"), cancellable = true)
    public void turn(double pYRot, double pXRot, CallbackInfo ci) {
        var entity = (Entity) (Object) this;

        if (entity instanceof Player player && DeployedWeaponHandler.isDeployed(player)) {
            ci.cancel();
            float f = (float) pXRot * 0.15F;
            float f1 = (float) pYRot * 0.15F;
            player.setXRot(DeployedWeaponHandler.clampPitch(player.getXRot() + f));
            player.setYRot(player.getYRot() + f1);
            player.xRotO = DeployedWeaponHandler.clampPitch(player.xRotO + f);
            player.yRotO += f1;

            float diffY = Math.clamp(-90f, 90f, Mth.wrapDegrees(player.getYHeadRot() - player.yBodyRot));
            player.setYBodyRot(player.yBodyRot + 0.5f * diffY);

            DeployedWeaponHandler.applyOrbit(player);
            return;
        }

        if (entity instanceof Player player && GunItem.isHeldWeapon(player.getMainHandItem()) && player.getPose() == Pose.SWIMMING && !player.isSwimming()) {
            ci.cancel();
            float f = (float) pXRot * 0.15F;
            float f1 = (float) pYRot * 0.15F;
            player.setXRot(player.getXRot() + f);
            player.setYRot(player.getYRot() + f1);
            Vec3 forward = new Vec3(player.getLookAngle().x, 0, player.getLookAngle().z).normalize();
            if (player.level().getBlockState(BlockPos.containing(player.getX() + 0.25 * forward.x, player.getY() - 0.1, player.getZ() + 0.25 * forward.z)).canOcclude()) {
                player.setXRot(Mth.clamp(player.getXRot(), -45F, 30F));
            } else {
                player.setXRot(Mth.clamp(player.getXRot(), -45F, 89F));
            }
            player.xRotO += f;
            player.yRotO += f1;
            player.xRotO = Mth.clamp(player.xRotO, -90F, 90F);

            float diffY = Math.clamp(-90f, 90f, Mth.wrapDegrees(player.getYHeadRot() - player.yBodyRot));
            player.setYBodyRot(player.yBodyRot + 0.5f * diffY);

            if (player.getVehicle() != null) {
                player.getVehicle().onPassengerTurned(player);
            }
        }
        if (entity instanceof Player player && player.getMainHandItem().getItem() instanceof SuperStarShooterItem) {
            ci.cancel();
            float f = (float) pXRot * 0.15F;
            float f1 = (float) pYRot * 0.15F;
            player.setXRot(player.getXRot() + f);
            player.setYRot(player.getYRot() + f1);
            player.setXRot(Mth.clamp(player.getXRot(), -90.0F, 90.0F));
            player.xRotO += f;
            player.yRotO += f1;
            player.xRotO = Mth.clamp(player.xRotO, -90.0F, 90.0F);
            if (player.getVehicle() != null) {
                player.getVehicle().onPassengerTurned(player);
            }
            float diffY = Math.clamp(-90f, 90f, Mth.wrapDegrees(player.getYHeadRot() - player.yBodyRot));
            player.setYBodyRot(player.yBodyRot + 0.5f * diffY);
        }
    }

    @Inject(method = "getBoundingBox()Lnet/minecraft/world/phys/AABB;",
            at = @At("RETURN"), cancellable = true)
    private void getBoundingBox(CallbackInfoReturnable<AABB> cir) {
        if (this.getVehicle() instanceof RCEntity) {
            cir.setReturnValue(new AABB(this.position, this.position));
        } else if (this.getVehicle() instanceof VehicleEntity vehicle) {
            cir.cancel();
            var s = vehicle.getPassengerRenderScale();
            var x = bb.getXsize() - bb.getXsize() * s;
            var y = bb.getYsize() - bb.getYsize() * s;
            var z = bb.getZsize() - bb.getZsize() * s;
            cir.setReturnValue(bb.deflate(x, y, z));
        }
    }

    // The fluid scan includes gaps between the vehicle's collision boxes.
    @WrapOperation(method = "updateFluidHeightAndDoFluidPushing(Lnet/minecraft/tags/TagKey;D)Z",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getFluidState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/material/FluidState;"))
    private FluidState sbw$vehicleFluidContact(Level level, BlockPos pos, Operation<FluidState> original) {
        var fluid = original.call(level, pos);
        if ((Object) this instanceof VehicleEntity vehicle && vehicle.getPhysicsBoundsOnly() && !fluid.isEmpty()) {
            var cell = new AABB(pos.getX(), pos.getY(), pos.getZ(), pos.getX() + 1,
                    pos.getY() + fluid.getHeight(level, pos), pos.getZ() + 1);
            if (!vehicle.intersectsVehicleParts(cell)) return Fluids.EMPTY.defaultFluidState();
        }
        return fluid;
    }

    @Inject(method = "checkInsideBlocks()V", at = @At("HEAD"), cancellable = true)
    private void superbwarfare$skipRemoteBlockContact(CallbackInfo ci) {
        if (getVehicle() instanceof RCEntity) ci.cancel();
    }

    @Inject(method = "isIgnoringBlockTriggers()Z", at = @At("HEAD"), cancellable = true)
    private void superbwarfare$skipRemoteBlockTriggers(CallbackInfoReturnable<Boolean> cir) {
        if (getVehicle() instanceof RCEntity) cir.setReturnValue(true);
    }

    @Inject(method = "getEyeY()D",
            at = @At("RETURN"), cancellable = true)
    private void getEyeY(CallbackInfoReturnable<Double> cir) {
        if (this.getVehicle() instanceof VehicleEntity vehicle) {
            cir.cancel();
            var s = vehicle.getPassengerRenderScale();
            cir.setReturnValue(this.position.y + (double) this.eyeHeight * s);
        }
    }

    @Inject(method = "getEyeHeight()F",
            at = @At("RETURN"), cancellable = true)
    private void getEyeHeight(CallbackInfoReturnable<Float> cir) {
        if (this.getVehicle() instanceof VehicleEntity vehicle) {
            cir.cancel();
            var s = vehicle.getPassengerRenderScale();
            cir.setReturnValue(this.eyeHeight * s);
        }
    }

    @Inject(method = "getEyeHeight(Lnet/minecraft/world/entity/Pose;)F",
            at = @At("RETURN"), cancellable = true)
    private void getEyeHeightDimensions(Pose pose, CallbackInfoReturnable<Float> cir) {
        if (this.getVehicle() instanceof VehicleEntity vehicle) {
            cir.cancel();
            var s = vehicle.getPassengerRenderScale();
            cir.setReturnValue(getDimensions(pose).height() * 0.85f * s);
        }
    }

    @WrapOperation(method = "spawnAtLocation(Lnet/minecraft/world/item/ItemStack;F)Lnet/minecraft/world/entity/item/ItemEntity;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean superbwarfare$captureLivingDrop(Level level, Entity drop, Operation<Boolean> original) {
        if (drop instanceof ItemEntity item && LivingDropsCallback.captureDrop((Entity) (Object) this, item)) return true;
        return original.call(level, drop);
    }
}
