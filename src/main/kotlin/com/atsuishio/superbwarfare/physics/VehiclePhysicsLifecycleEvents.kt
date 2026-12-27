package com.atsuishio.superbwarfare.physics

import com.atsuishio.superbwarfare.entity.projectile.SmokeDecoyEntity
import com.atsuishio.superbwarfare.entity.vehicle.base.VehicleEntity
import com.atsuishio.superbwarfare.entity.vehicle.TurretWreckEntity
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents
import net.minecraft.world.entity.Entity
import net.minecraft.world.level.Level

/**
 * 维度卸载时的物理会话兜底清理。
 * 单个载具实体的销毁、区块卸载与客户端取消追踪已由 [com.atsuishio.superbwarfare.entity.vehicle.base.VehicleEntity.remove]
 * 与 [com.atsuishio.superbwarfare.entity.vehicle.base.VehicleEntity.onRemovedFromLevel] 直接处理，无需订阅全局实体离开事件。
 */
object VehiclePhysicsLifecycleEvents {
    fun register() {
        ServerWorldEvents.UNLOAD.register { _, level -> onLevelUnload(level) }
        ServerEntityEvents.ENTITY_LOAD.register { entity, _ -> onEntityLoad(entity) }
        ServerEntityEvents.ENTITY_UNLOAD.register { entity, _ -> onEntityUnload(entity) }
    }

    fun onEntityLoad(entity: Entity) {
        when (entity) {
            is VehicleEntity -> entity.onAddedToLevel()
            is SmokeDecoyEntity -> SmokeDecoyEntity.registerActiveSmoke(entity)
        }
    }

    fun onEntityUnload(entity: Entity) {
        when (entity) {
            is VehicleEntity -> entity.onRemovedFromLevel()
            is SmokeDecoyEntity -> SmokeDecoyEntity.unregisterActiveSmoke(entity)
            is TurretWreckEntity -> VehiclePhysics.releaseEntity(entity)
        }
    }

    fun onLevelUnload(level: Level) {
        VehiclePhysics.closeVehicles(level)
    }
}
