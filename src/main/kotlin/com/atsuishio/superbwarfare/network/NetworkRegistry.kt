package com.atsuishio.superbwarfare.network

import com.atsuishio.superbwarfare.Mod.Companion.loc
import com.atsuishio.superbwarfare.network.message.receive.*
import com.atsuishio.superbwarfare.network.message.send.VehicleMovementMessage
import com.atsuishio.superbwarfare.physics.VehiclePhysics
import com.atsuishio.superbwarfare.serialization.ByteBufDecoder
import com.atsuishio.superbwarfare.serialization.ByteBufEncoder
import com.atsuishio.superbwarfare.tools.createStreamCodec
import kotlinx.serialization.serializer
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking
import net.minecraft.network.FriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload

val payloadTypeMap = mutableMapOf<Class<*>, CustomPacketPayload.Type<*>>()

inline fun <reified T> encodeTo(output: FriendlyByteBuf, value: T) {
    ByteBufEncoder(output).encodeSerializableValue(serializer(), value)
}

inline fun <reified T> decodeFrom(input: FriendlyByteBuf): T {
    return ByteBufDecoder(input).decodeSerializableValue(serializer())
}

/**
 * Builds the [CustomPacketPayload.Type] for [T] (deriving its id from the class name, mirroring the
 * NeoForge 0.8.9 naming scheme) together with its stream codec, and stores the type in
 * [payloadTypeMap].
 */
private inline fun <reified T : PacketPayload> buildType(): Pair<CustomPacketPayload.Type<T>, StreamCodec<FriendlyByteBuf, T>> {
    val codec = createStreamCodec<T>()
    val className = T::class.java.simpleName.substringBefore("Message")

    val name = buildString {
        append(className[0].lowercase())

        for (i in 1 until className.length) {
            val c = className[i]
            if (c.isUpperCase()) {
                append("_")
            }
            append(className[i].lowercase())
        }
    }

    val type = CustomPacketPayload.Type<T>(loc(name))
    payloadTypeMap[T::class.java] = type
    if (T::class == VehicleMovementMessage::class || T::class == VehiclePhysicsStateMessage::class) {
        return type to codec.map({ msg ->
            when (msg) {
                is VehicleMovementMessage -> msg.receivedNanos = System.nanoTime()
                is VehiclePhysicsStateMessage -> {
                    msg.receivedNanos = System.nanoTime()
                    VehiclePhysics.enqueueInboundSnapshot(msg)
                }
                else -> Unit
            }
            msg
        }, { it })
    }
    return type to codec
}

/**
 * Registers a server-bound (C2S) payload: the stream codec with the [PayloadTypeRegistry] and the
 * global receiver that runs the payload's [PacketPayload.handler] on the server thread.
 */
internal inline fun <reified T : ServerPacketPayload> playToServer() {
    val (type, codec) = buildType<T>()
    PayloadTypeRegistry.playC2S().register(type, codec)
    ServerPlayNetworking.registerGlobalReceiver(type) { msg, context ->
        with(msg) { PayloadContext(context.player()).handler() }
    }
}

/**
 * Registers a client-bound (S2C) payload's stream codec with the [PayloadTypeRegistry]. The client
 * receiver is wired up separately in [registerClientReceivers] to avoid loading client-only classes
 * on a dedicated server.
 */
internal inline fun <reified T : ClientPacketPayload> playToClient() {
    val (type, codec) = buildType<T>()
    PayloadTypeRegistry.playS2C().register(type, codec)
}

/**
 * Wires up the global client receiver for a single client-bound payload type. Kept inline so the
 * reified [T] is preserved for the handler receiver dispatch.
 */
private inline fun <reified T : ClientPacketPayload> clientReceiver() {
    val type = payloadTypeMap[T::class.java] as CustomPacketPayload.Type<T>
    ClientPlayNetworking.registerGlobalReceiver(type) { msg, context ->
        with(msg) { PayloadContext(context.player()).handler() }
    }
}

/**
 * Registers the global client receivers for every client-bound payload. Must only be called from
 * the client entrypoint ([net.fabricmc.api.ClientModInitializer]).
 */
fun registerClientReceivers() {
    clientReceiver<ClientIndicatorMessage>()
    clientReceiver<ClientSetMotionMessage>()
    clientReceiver<DataSyncMessage>()
    clientReceiver<ClientMotionSyncMessage>()
    clientReceiver<SwordWaveSpawnMessage>()
    clientReceiver<ContainerDataMessage>()
    clientReceiver<DrawClientMessage>()
    clientReceiver<FlashbangMessage>()
    clientReceiver<FpvFeedLostMessage>()
    clientReceiver<GunModificationResultMessage>()
    clientReceiver<FinishAssemblingVehicleMessage>()
    clientReceiver<LivingGunKillMessage>()
    clientReceiver<ModVersionSyncMessage>()
    clientReceiver<MountReleaseMessage>()
    clientReceiver<MountedGunSoundMessage>()
    clientReceiver<RadarMenuCloseMessage>()
    clientReceiver<RadarMenuOpenMessage>()
    clientReceiver<RemoteBindingSyncMessage>()
    clientReceiver<ResetCameraTypeMessage>()
    clientReceiver<BeyondVisualEntitySyncMessage>()
    clientReceiver<ExplosionParticleMessage>()
    clientReceiver<MissileTrailParticleMessage>()
    clientReceiver<ReforgingLightningArcMessage>()
    clientReceiver<LightningArcMessage>()
    clientReceiver<GunMuzzleFxMessage>()
    clientReceiver<NuclearExplosionMessage>()
    clientReceiver<ShakeClientMessage>()
    clientReceiver<ShootClientMessage>()
    clientReceiver<SubWeaponDeployedMessage>()
    clientReceiver<SoundClientMessage>()
    clientReceiver<SpatialAudioMessage>()
    clientReceiver<VehicleShootClientMessage>()
    clientReceiver<VehicleLaserMessage>()
    clientReceiver<VehicleSpawnMessage>()
    clientReceiver<DeckContactsMessage>()
    clientReceiver<TowLinkMessage>()
    clientReceiver<GravityGripMessage>()
    val physicsType = payloadTypeMap[VehiclePhysicsStateMessage::class.java] as CustomPacketPayload.Type<VehiclePhysicsStateMessage>
    ClientPlayNetworking.registerGlobalReceiver(physicsType) { _, _ -> VehiclePhysics.drainInboundSnapshots() }
    clientReceiver<TDMSyncMessage>()
    clientReceiver<EntityRelationSyncMessage>()
    clientReceiver<PlayerInfoSyncMessage>()
    clientReceiver<RadarSyncMessage>()
    clientReceiver<ClientVehicleItemMessage>()
    clientReceiver<OpenVehicleSkinScreenMessage>()
    clientReceiver<OpenFolderMessage>()
    clientReceiver<OpenResonanceReforgingScreenMessage>()
    clientReceiver<OpenTacticalMapScreenMessage>()
    clientReceiver<OpenTurretTargetingMessage>()
    clientReceiver<TurretTargetingResultMessage>()
    clientReceiver<RealisticShootModeSyncMessage>()
    clientReceiver<UnrestrictedAttachmentModeSyncMessage>()
}

fun registerPayloads() {
    registerGeneratedPayloads()
}
