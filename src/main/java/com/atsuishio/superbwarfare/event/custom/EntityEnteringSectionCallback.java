package com.atsuishio.superbwarfare.event.custom;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.world.entity.Entity;

public interface EntityEnteringSectionCallback {
    Event<EntityEnteringSectionCallback> EVENT = EventFactory.createArrayBacked(EntityEnteringSectionCallback.class,
            callbacks -> (entity, oldPos, newPos) -> {
                for (var callback : callbacks) callback.onEnteringSection(entity, oldPos, newPos);
            });

    void onEnteringSection(Entity entity, long oldPos, long newPos);
}
