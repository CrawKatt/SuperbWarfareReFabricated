package com.atsuishio.superbwarfare.client

import com.atsuishio.superbwarfare.client.particle.ClientGroundDust
import com.atsuishio.superbwarfare.physics.VehiclePhysics
import net.minecraft.client.Minecraft

/** Advance before entity ticks so seats and models consume the same tick pair. */
object VehiclePresentationTick {
    fun advance() {
        val minecraft = Minecraft.getInstance()
        if (minecraft.level != null && !minecraft.isPaused) {
            VehiclePhysics.advancePresentation()
            ClientGroundDust.tick(minecraft)
        }
    }
}
