package com.atsuishio.superbwarfare.network.message.receive

import com.atsuishio.superbwarfare.entity.vehicle.base.VehicleEntity
import com.atsuishio.superbwarfare.ksp.annotation.RegisterPacket
import com.atsuishio.superbwarfare.network.ClientPacketPayload
import com.atsuishio.superbwarfare.network.PayloadContext
import io.netty.buffer.Unpooled
import kotlinx.serialization.Serializable
import net.minecraft.network.RegistryFriendlyByteBuf

@RegisterPacket
@Serializable
class VehicleSpawnMessage(val id: Int, val data: ByteArray) : ClientPacketPayload() {
    override fun PayloadContext.handler() {
        val vehicle = player.level().getEntity(id) as? VehicleEntity ?: return
        val buffer = RegistryFriendlyByteBuf(Unpooled.wrappedBuffer(data), player.registryAccess())
        try {
            vehicle.readSpawnData(buffer)
        } finally {
            buffer.release()
        }
    }
}
