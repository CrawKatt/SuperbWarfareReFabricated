package com.atsuishio.superbwarfare.api.event

import com.atsuishio.superbwarfare.api.physics.VehiclePhysicsModel
import com.atsuishio.superbwarfare.entity.vehicle.base.VehicleEntity
import net.fabricmc.fabric.api.event.Event
import net.fabricmc.fabric.api.event.EventFactory
import net.minecraft.world.entity.Entity
import org.jetbrains.annotations.ApiStatus

/**
 * 载具物理生命周期与碰撞事件族（发布于 [EVENT]）。
 */
@ApiStatus.AvailableSince("0.8.10")
abstract class VehiclePhysicsEvent(
    val entity: Entity,
) {
    val isCancelable: Boolean
        get() = this is RegisterBody || this is Impact

    var isCanceled: Boolean = false
        set(value) {
            if (!isCancelable) throw UnsupportedOperationException("Cannot cancel ${javaClass.simpleName}")
            field = value
        }

    /** 若触发实体是 [VehicleEntity] 则返回之，否则为 null（如残骸等其他物理实体）。 */
    val vehicle: VehicleEntity?
        get() = entity as? VehicleEntity

    /**
     * 在实体首次创建并接入物理体之前触发。
     * 取消此事件将阻止物理系统为该实体创建物理体（回退原版逻辑或由附属模组接管）。
     */
    class RegisterBody(
        entity: Entity,
        val vehicleId: String,
        val model: VehiclePhysicsModel?,
    ) : VehiclePhysicsEvent(entity)

    /**
     * 在服务端物理体检测到显著碰撞撞击、尚未结算默认撞击扣血前触发。
     * 取消此事件可屏蔽 SuperbWarfare 默认撞击伤害，改由附属模组自定义处理。
     */
    class Impact(
        entity: Entity,
        val effectiveImpactMps: Double,
        val closingSpeedMps: Double,
        val contactNormalY: Double,
        val chassisUpY: Double,
        val otherEntity: Entity?,
    ) : VehiclePhysicsEvent(entity)

    /**
     * 在实体从物理系统移除并启动物理体回收后触发。
     */
    class RemoveBody(
        entity: Entity,
    ) : VehiclePhysicsEvent(entity)

    fun interface Callback {
        fun post(event: VehiclePhysicsEvent)
    }

    companion object {
        @JvmField
        val EVENT: Event<Callback> = EventFactory.createArrayBacked(Callback::class.java) { callbacks ->
            Callback { event ->
                for (callback in callbacks) {
                    callback.post(event)
                    if (event.isCanceled) break
                }
            }
        }

        @JvmStatic
        fun post(event: VehiclePhysicsEvent): Boolean {
            EVENT.invoker().post(event)
            return event.isCanceled
        }
    }
}
