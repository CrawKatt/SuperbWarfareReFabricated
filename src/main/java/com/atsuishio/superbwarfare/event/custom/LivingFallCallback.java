package com.atsuishio.superbwarfare.event.custom;

import com.atsuishio.superbwarfare.Mod;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

public interface LivingFallCallback {
    ResourceLocation LOWEST_PHASE = new ResourceLocation(Mod.MODID, "living_fall_lowest");
    net.fabricmc.fabric.api.event.Event<LivingFallCallback> EVENT = EventFactory.createWithPhases(
            LivingFallCallback.class,
            callbacks -> event -> {
                // Impact listeners must also see canceled falls.
                for (LivingFallCallback callback : callbacks) {
                    callback.onLivingFall(event);
                }
            },
            net.fabricmc.fabric.api.event.Event.DEFAULT_PHASE, LOWEST_PHASE
    );

    void onLivingFall(Event event);

    class Event {
        private final LivingEntity entity;
        private float distance;
        private float damageMultiplier;
        private boolean canceled;

        public Event(LivingEntity entity, float distance, float damageMultiplier) {
            this.entity = entity;
            this.distance = distance;
            this.damageMultiplier = damageMultiplier;
        }

        public LivingEntity getEntity() {
            return entity;
        }

        public float getDistance() {
            return distance;
        }

        public void setDistance(float distance) {
            this.distance = distance;
        }

        public float getDamageMultiplier() {
            return damageMultiplier;
        }

        public void setDamageMultiplier(float damageMultiplier) {
            this.damageMultiplier = damageMultiplier;
        }

        public boolean isCanceled() {
            return canceled;
        }

        public void setCanceled(boolean canceled) {
            this.canceled = canceled;
        }
    }
}
