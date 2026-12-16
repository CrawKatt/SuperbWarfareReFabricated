package com.atsuishio.superbwarfare.event.custom;

import com.mojang.blaze3d.audio.Channel;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;

public interface SoundSourceCallback {
    Event<SoundSourceCallback> EVENT = EventFactory.createArrayBacked(
            SoundSourceCallback.class,
            callbacks -> (engine, sound, channel) -> {
                for (SoundSourceCallback callback : callbacks) {
                    callback.onSource(engine, sound, channel);
                }
            }
    );

    void onSource(SoundEngine engine, SoundInstance sound, Channel channel);

    interface Source {
        void superbwarfare$setSound(SoundEngine engine, SoundInstance sound);
    }
}
