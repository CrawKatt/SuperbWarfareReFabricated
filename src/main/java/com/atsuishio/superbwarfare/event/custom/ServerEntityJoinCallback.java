package com.atsuishio.superbwarfare.event.custom;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.world.entity.Entity;

public interface ServerEntityJoinCallback {
    Event<ServerEntityJoinCallback> EVENT = EventFactory.createArrayBacked(ServerEntityJoinCallback.class,
            callbacks -> (entity, loadedFromDisk) -> {
                for (ServerEntityJoinCallback callback : callbacks) {
                    callback.onJoin(entity, loadedFromDisk);
                }
            });

    void onJoin(Entity entity, boolean loadedFromDisk);
}
