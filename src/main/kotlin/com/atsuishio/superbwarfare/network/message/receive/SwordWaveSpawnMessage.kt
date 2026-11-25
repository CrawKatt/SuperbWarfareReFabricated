package com.atsuishio.superbwarfare.network.message.receive

import com.atsuishio.superbwarfare.entity.projectile.SwordWaveEntity
import com.atsuishio.superbwarfare.ksp.annotation.RegisterPacket
import com.atsuishio.superbwarfare.network.ClientPacketPayload
import com.atsuishio.superbwarfare.network.PayloadContext
import kotlinx.serialization.Serializable

@RegisterPacket
@Serializable
data class SwordWaveSpawnMessage(
    val id: Int,
    val x: Float,
    val y: Float,
    val z: Float,
    val explosionRadius: Float,
    val ownerId: Int,
    val life: Int,
    val velocity: Float,
) : ClientPacketPayload() {
    override fun PayloadContext.handler() {
        val wave = player.level().getEntity(id) as? SwordWaveEntity ?: return
        wave.readSpawnData(this@SwordWaveSpawnMessage)
    }
}
