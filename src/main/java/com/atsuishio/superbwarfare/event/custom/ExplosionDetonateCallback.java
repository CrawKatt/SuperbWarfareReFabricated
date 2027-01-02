package com.atsuishio.superbwarfare.event.custom;

import com.atsuishio.superbwarfare.Mod;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;

import java.util.List;

@FunctionalInterface
public interface ExplosionDetonateCallback {
    ResourceLocation HIGHEST_PHASE = Mod.loc("explosion_detonate_highest");
    Event<ExplosionDetonateCallback> EVENT = EventFactory.createWithPhases(ExplosionDetonateCallback.class,
            callbacks -> event -> {
                for (ExplosionDetonateCallback callback : callbacks) {
                    callback.onExplosionDetonate(event);
                }
            }, HIGHEST_PHASE, Event.DEFAULT_PHASE);

    void onExplosionDetonate(Detonate event);

    record Detonate(Level level, Explosion explosion, List<Entity> affectedEntities) {}
}
