package com.atsuishio.superbwarfare.event.custom;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.portal.DimensionTransition;

public interface EntityTravelCallback {
    Event<EntityTravelCallback> EVENT = EventFactory.createArrayBacked(EntityTravelCallback.class,
            callbacks -> (entity, transition) -> {
                for (var callback : callbacks) {
                    if (!callback.allow(entity, transition)) return false;
                }
                return true;
            });

    boolean allow(Entity entity, DimensionTransition transition);
}
