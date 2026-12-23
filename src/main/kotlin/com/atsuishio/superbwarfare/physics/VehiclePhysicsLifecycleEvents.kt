package com.atsuishio.superbwarfare.physics

import cn.solarmoon.spark_core.event.PhysicsEvents
import com.atsuishio.superbwarfare.entity.vehicle.TurretWreckEntity
import com.atsuishio.superbwarfare.entity.vehicle.base.VehicleEntity
import net.minecraft.world.entity.Entity

object VehiclePhysicsLifecycleEvents {
    fun register() {
        PhysicsEvents.beforeClose.register { VehiclePhysics.closeVehicles(it) }
    }

    @JvmStatic
    fun onEntityLoad(entity: Entity) {
        if (entity is VehicleEntity) entity.onAddedToWorld()
    }

    @JvmStatic
    fun onEntityUnload(entity: Entity) {
        if (entity is VehicleEntity || entity is TurretWreckEntity) VehiclePhysics.releaseEntity(entity)
    }
}
