package com.atsuishio.superbwarfare.event.custom;

import com.mojang.blaze3d.audio.Channel;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.client.resources.sounds.SoundInstance;

@Environment(EnvType.CLIENT)
@FunctionalInterface
public interface SoundSourceCallback {
    Event<SoundSourceCallback> EVENT = EventFactory.createArrayBacked(SoundSourceCallback.class,
            callbacks -> (sound, channel) -> {
                for (SoundSourceCallback callback : callbacks) callback.onSource(sound, channel);
            });

    void onSource(SoundInstance sound, Channel channel);
}
