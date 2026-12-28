package com.atsuishio.superbwarfare.mixins;

import com.atsuishio.superbwarfare.client.VehicleClientRenderState;
import com.atsuishio.superbwarfare.client.renderer.special.PhosphorusFireRenderer;
import com.atsuishio.superbwarfare.data.vehicle.VehicleData;
import com.atsuishio.superbwarfare.entity.vehicle.base.VehicleEntity;
import com.atsuishio.superbwarfare.entity.vehicle.fastrope.FastRopeEntity;
import com.atsuishio.superbwarfare.entity.vehicle.utils.VehicleVecUtils;
import com.atsuishio.superbwarfare.event.ClientEventHandler;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.joml.Quaterniond;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// From Immersive_Aircraft
@Mixin(LivingEntityRenderer.class)
public class LivingEntityRendererMixin<T extends LivingEntity> {

    @ModifyExpressionValue(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isPassenger()Z"))
    private boolean superbwarfare$shouldRiderSit(boolean passenger, T entity) {
        return passenger && (!(entity.getVehicle() instanceof FastRopeEntity rope) || rope.shouldRiderSit());
    }

    @Inject(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At("HEAD"), cancellable = true)
    public void render(T entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, CallbackInfo ci) {
        PhosphorusFireRenderer.render(entity, poseStack, bufferSource);

        if (!(entity instanceof Player player)) return;

        if (VehicleClientRenderState.shouldHideVehiclePassenger(player)) {
            ci.cancel();
        } else if (ClientEventHandler.zoomVehicle && player == Minecraft.getInstance().player) {
            ci.cancel();
        }
    }

    @Inject(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At("TAIL"))
    private void superbwarfare$renderPhosphorusFirePost(T entity, float entityYaw, float partialTick,
                                                         PoseStack poseStack, MultiBufferSource bufferSource,
                                                         int packedLight, CallbackInfo ci) {
        PhosphorusFireRenderer.render(entity, poseStack, bufferSource);
    }

    @Inject(method = "setupRotations(Lnet/minecraft/world/entity/LivingEntity;Lcom/mojang/blaze3d/vertex/PoseStack;FFF)V", at = @At("HEAD"), cancellable = true)
    protected void setupRotations(T entity, PoseStack matrices, float pAgeInTicks, float pRotationYaw, float tickDelta, CallbackInfo ci) {
        if (entity.getRootVehicle() != entity && entity.getRootVehicle() instanceof VehicleEntity vehicle) {
            var seats = VehicleData.compute(vehicle).seats();
            int index = vehicle.getSeatIndex(entity);
            if (index < 0 || index >= seats.size()) return;

            ci.cancel();
            float transformYaw = (float) VehicleVecUtils.getYRotFromVector(vehicle.getTransformDirection(tickDelta, entity));
            var passengerWeaponStationYawRot = Axis.YP.rotationDegrees(-transformYaw);

            // Keep the seat bone's pitch/roll while vanilla supplies interpolated body yaw.
            Quaterniond quaterniond = new Quaterniond().setFromUnnormalized(vehicle.getSeatTransform(index, tickDelta));
            if (!quaterniond.isFinite() || quaterniond.lengthSquared() < 1.0E-12) {
                quaterniond = vehicle.getRotationFromString("Default", tickDelta);
            }
            quaterniond.normalize().mul(new Quaterniond(passengerWeaponStationYawRot));
            Quaternionf quaternionf = new Quaternionf(quaterniond.x, quaterniond.y, quaterniond.z, quaterniond.w);

            matrices.mulPose(quaternionf);
            matrices.mulPose(Axis.YP.rotationDegrees(180.0F - pRotationYaw));

            float scale = vehicle.getPassengerRenderScale();

            if (Minecraft.getInstance().player != null && ClientEventHandler.zoomVehicle && entity.getRootVehicle() == Minecraft.getInstance().player.getRootVehicle()) {
                scale = 0;
            }

            matrices.scale(scale, scale, scale);
        }
    }
}
