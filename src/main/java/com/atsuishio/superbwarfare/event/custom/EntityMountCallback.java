package com.atsuishio.superbwarfare.event.custom;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.world.entity.Entity;

public interface EntityMountCallback {
    Event<EntityMountCallback> EVENT = EventFactory.createArrayBacked(EntityMountCallback.class,
            callbacks -> (passenger, vehicle, mounting) -> {
                for (var callback : callbacks) {
                    if (!callback.allow(passenger, vehicle, mounting)) return false;
                }
                return true;
            });

    boolean allow(Entity passenger, Entity vehicle, boolean mounting);
}
