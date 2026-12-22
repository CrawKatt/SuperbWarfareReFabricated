package com.atsuishio.superbwarfare.mixins;

import com.atsuishio.superbwarfare.client.lighting.GunMuzzleLightRenderer;
import com.atsuishio.superbwarfare.event.ClientEventHandler;
import com.atsuishio.superbwarfare.event.custom.RenderLevelStageCallback;
import com.atsuishio.superbwarfare.event.custom.RenderLevelStageCallback.Context.Stage;
import com.kltyton.lumenfx.client.DirectGlHostRuntime;
import com.kltyton.lumenfx.client.compat.iris.IrisBridge;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Slice;

/** LumenFX 0.4.7 writes to the main target, so it must wait for Iris to finish compositing. */
@Pseudo
@Mixin(targets = "com.kltyton.lumenfx.loader.fabric.LumenFxFabric1201ClientMod", remap = false)
abstract class LumenFxRenderStageMixin {
    @ModifyArg(method = "onInitializeClient", index = 0,
            slice = @Slice(from = @At(value = "FIELD",
                    target = "Lnet/fabricmc/fabric/api/client/rendering/v1/WorldRenderEvents;AFTER_TRANSLUCENT:Lnet/fabricmc/fabric/api/event/Event;")),
            at = @At(value = "INVOKE", ordinal = 0, target = "Lnet/fabricmc/fabric/api/event/Event;register(Ljava/lang/Object;)V"))
    private Object superbWarfare$lumenFxWorldStage(Object listener) {
        var original = (WorldRenderEvents.AfterTranslucent) listener;
        RenderLevelStageCallback.EVENT.register(event -> {
            if (event.getStage() != Stage.AFTER_LEVEL || !IrisBridge.isShaderPackInUse()
                    || IrisBridge.isRenderingShadowPass()) return;

            // AFTER_LEVEL carries the projection pose. Use the world view captured by LevelRendererMixin.
            var view = ClientEventHandler.modelViewMatrix;
            if (view == null) view = event.getPoseStack().last().pose();
            var camera = event.getCamera();
            var pos = camera.getPosition();
            GunMuzzleLightRenderer.prepare(view, event.getProjectionMatrix(), true);
            DirectGlHostRuntime.renderWorld(event.getProjectionMatrix(), view,
                    pos.x, pos.y, pos.z, camera.getXRot(), camera.getYRot(), event.getPartialTick(), null);
        });
        return (WorldRenderEvents.AfterTranslucent) context -> {
            if (IrisBridge.isShaderPackInUse() || IrisBridge.isRenderingShadowPass()) return;
            GunMuzzleLightRenderer.prepare(context.matrixStack().last().pose(), context.projectionMatrix(), false);
            original.afterTranslucent(context);
        };
    }
}
