package com.atsuishio.superbwarfare.mixins;

import com.atsuishio.superbwarfare.event.custom.SoundSourceCallback;
import com.mojang.blaze3d.audio.Channel;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Channel.class)
public abstract class ChannelMixin implements SoundSourceCallback.Source {
    @Unique private SoundEngine superbwarfare$engine;
    @Unique private SoundInstance superbwarfare$sound;

    @Override
    public void superbwarfare$setSound(SoundEngine engine, SoundInstance sound) {
        superbwarfare$engine = engine;
        superbwarfare$sound = sound;
    }

    @Inject(method = "play", at = @At("RETURN"))
    private void superbwarfare$onSource(CallbackInfo ci) {
        if (superbwarfare$sound == null) return;
        SoundSourceCallback.EVENT.invoker().onSource(superbwarfare$engine, superbwarfare$sound, (Channel) (Object) this);
        superbwarfare$engine = null;
        superbwarfare$sound = null;
    }
}
