package com.atsuishio.superbwarfare.event.custom;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;

import java.util.List;

public interface ExplosionDetonateCallback {
    Event<ExplosionDetonateCallback> EVENT = EventFactory.createArrayBacked(ExplosionDetonateCallback.class,
            callbacks -> (level, explosion, affectedEntities) -> {
                for (ExplosionDetonateCallback callback : callbacks) {
                    callback.onExplosionDetonate(level, explosion, affectedEntities);
                }
            });

    void onExplosionDetonate(Level level, Explosion explosion, List<Entity> affectedEntities);
}
