package com.atsuishio.superbwarfare.event.custom;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.world.entity.Entity;

@FunctionalInterface
public interface EntityJoinLevelCallback {
    Event<EntityJoinLevelCallback> EVENT = EventFactory.createArrayBacked(EntityJoinLevelCallback.class,
            callbacks -> (entity, loadedFromDisk) -> {
                for (var callback : callbacks) callback.onJoin(entity, loadedFromDisk);
            });

    void onJoin(Entity entity, boolean loadedFromDisk);
}
