package com.atsuishio.superbwarfare.api.event

import com.atsuishio.superbwarfare.data.gun.ShootParameters
import com.atsuishio.superbwarfare.entity.vehicle.base.VehicleEntity
import net.fabricmc.fabric.api.event.Event
import net.fabricmc.fabric.api.event.EventFactory
import net.minecraft.world.phys.HitResult
import org.jetbrains.annotations.ApiStatus

/** Server-side observations. Unlike ShootEvent these are per beam, not per trigger. */
@ApiStatus.AvailableSince("0.8.10")
open class VehicleRayEvent(val beam: Context) {
    class Context(
        val vehicle: VehicleEntity,
        val weapon: String,
        val slot: Int,
        val instance: Long,
        val shot: ShootParameters
    )

    class Started(beam: Context) : VehicleRayEvent(beam)

    class Updated(beam: Context, val age: Int, val sample: ShootParameters, val result: HitResult) :
        VehicleRayEvent(beam)

    class Resolved(beam: Context, val age: Int, val sample: ShootParameters, val result: HitResult) :
        VehicleRayEvent(beam)

    class Finished(beam: Context) : VehicleRayEvent(beam)

    fun interface Callback {
        fun post(event: VehicleRayEvent)
    }

    companion object {
        @JvmField
        val EVENT: Event<Callback> = EventFactory.createArrayBacked(Callback::class.java) { callbacks ->
            Callback { event -> callbacks.forEach { it.post(event) } }
        }
    }
}
