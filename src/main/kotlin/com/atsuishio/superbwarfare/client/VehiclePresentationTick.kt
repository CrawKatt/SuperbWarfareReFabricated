package com.atsuishio.superbwarfare.client

import com.atsuishio.superbwarfare.physics.VehiclePhysics
import net.minecraft.client.Minecraft

/** Advance before entity ticks so seats and models consume the same tick pair. */
object VehiclePresentationTick {
    @JvmStatic
    fun advance(minecraft: Minecraft) {
        val level = minecraft.level ?: return
        if (minecraft.isPaused) return
        VehiclePhysics.advancePresentation(level)
    }
}
