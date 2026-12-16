package com.atsuishio.superbwarfare.api.event

import com.atsuishio.superbwarfare.api.physics.VehiclePhysicsModel
import com.atsuishio.superbwarfare.api.physics.VehiclePhysicsRegistry
import com.atsuishio.superbwarfare.data.vehicle.DefaultVehicleData
import com.atsuishio.superbwarfare.entity.vehicle.base.VehicleEntity
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.entity.EntityType
import org.jetbrains.annotations.ApiStatus
import java.util.function.BiFunction
import java.util.function.BiPredicate
import java.util.function.Supplier

/**
 * 在公共初始化阶段触发，供附属模组声明式注册自定义载具物理模型、
 * 模型解析器或物理准入谓词。
 */
@ApiStatus.AvailableSince("0.8.10")
class RegisterVehiclePhysicsEvent {
    /** Declare this listener under `superbwarfare:vehicle_physics` in fabric.mod.json. */
    fun interface Listener {
        fun register(event: RegisterVehiclePhysicsEvent)
    }

    fun register(vehicleId: String, model: VehiclePhysicsModel) {
        VehiclePhysicsRegistry.register(vehicleId, model)
    }

    fun register(id: ResourceLocation, model: VehiclePhysicsModel) {
        VehiclePhysicsRegistry.register(id, model)
    }

    fun <T : VehicleEntity> register(type: EntityType<T>, model: VehiclePhysicsModel) {
        VehiclePhysicsRegistry.register(type, model)
    }

    fun <T : VehicleEntity> register(type: Supplier<EntityType<T>>, model: VehiclePhysicsModel) {
        VehiclePhysicsRegistry.register(type.get(), model)
    }

    fun disable(vehicleId: String) {
        VehiclePhysicsRegistry.disable(vehicleId)
    }

    fun registerModelResolver(resolver: BiFunction<String, DefaultVehicleData?, VehiclePhysicsModel?>) {
        VehiclePhysicsRegistry.registerModelResolver(resolver)
    }

    fun registerAdmissionPredicate(predicate: BiPredicate<VehicleEntity, DefaultVehicleData>) {
        VehiclePhysicsRegistry.registerAdmissionPredicate(predicate)
    }
}
