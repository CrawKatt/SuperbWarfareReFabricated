package com.atsuishio.superbwarfare.mixins;

import com.atsuishio.superbwarfare.client.overlay.FlashbangOverlay;
import com.atsuishio.superbwarfare.client.sound.SpatialGain;
import com.atsuishio.superbwarfare.event.custom.SoundSourceCallback;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.audio.Channel;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.ChannelAccess;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.sounds.SoundSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Consumer;

@Mixin(SoundEngine.class)
public abstract class SoundEngineMixin {
    // The async buffer and stream callbacks only retain the channel, not the sound.
    @WrapOperation(method = "play", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/sounds/ChannelAccess$ChannelHandle;execute(Ljava/util/function/Consumer;)V"))
    private void superbwarfare$bindSource(ChannelAccess.ChannelHandle handle, Consumer<Channel> setup,
                                         Operation<Void> original, SoundInstance sound) {
        original.call(handle, setup.andThen(channel ->
                ((SoundSourceCallback.Source) channel).superbwarfare$setSound((SoundEngine) (Object) this, sound)));
    }

    // The initial play path calls the float/category overload rather than the instance overload.
    @WrapOperation(method = "play", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/sounds/SoundEngine;calculateVolume(FLnet/minecraft/sounds/SoundSource;)F"))
    private float superbWarfare$flashbangNewSound(SoundEngine engine, float volume, SoundSource source,
                                                 Operation<Float> original, SoundInstance sound) {
        return SpatialGain.restore(sound, original.call(engine, volume, source)) * FlashbangOverlay.soundVolumeMultiplier(sound);
    }

    // Used by tickable sounds and by category refreshes for existing non-tickable sounds.
    @Inject(method = "calculateVolume(Lnet/minecraft/client/resources/sounds/SoundInstance;)F",
            at = @At("RETURN"), cancellable = true)
    private void superbWarfare$flashbangActiveSound(SoundInstance sound, CallbackInfoReturnable<Float> cir) {
        cir.setReturnValue(SpatialGain.restore(sound, cir.getReturnValueF()) * FlashbangOverlay.soundVolumeMultiplier(sound));
    }
}
