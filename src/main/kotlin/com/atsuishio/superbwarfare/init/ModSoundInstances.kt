package com.atsuishio.superbwarfare.init

import com.atsuishio.superbwarfare.client.sound.*
import com.atsuishio.superbwarfare.entity.living.SteelCoilEntity
import com.atsuishio.superbwarfare.entity.projectile.FastThrowableProjectile
import com.atsuishio.superbwarfare.entity.projectile.ReforgingLightningBallEntity
import com.atsuishio.superbwarfare.entity.vehicle.base.VehicleEntity
import com.atsuishio.superbwarfare.event.custom.ClientLevelLifecycleCallback
import com.atsuishio.superbwarfare.event.custom.SoundSourceCallback
import com.atsuishio.superbwarfare.sound.SpatialAudio
import com.atsuishio.superbwarfare.tools.mc
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import java.util.function.BiConsumer
import java.util.function.Consumer

object ModSoundInstances {
    @JvmStatic
    fun init() {
        SpatialAudio.installClient({ mc.player }, SpatialAudioClient::receive)
        ClientTickEvents.END_WORLD_TICK.register(SpatialAudio::tick)
        ClientTickEvents.END_CLIENT_TICK.register { SpatialAudioClient.onTick() }
        ClientLevelLifecycleCallback.UNLOAD.register { _, level ->
            SpatialAudio.unload(level)
            SpatialAudioClient.onUnload(level)
        }
        ClientPlayConnectionEvents.DISCONNECT.register { _, _ -> SpatialAudioClient.onLogout() }
        SoundSourceCallback.EVENT.register { _, sound, channel -> SpatialAudioClient.onSource(sound, channel) }

        VehicleEntity.playTrackSound =
            Consumer { mc.soundManager.play(VehicleSoundInstance.TrackSound(it)) }
        VehicleEntity.playEngineSound =
            Consumer { mc.soundManager.play(VehicleSoundInstance.EngineSound(it)) }
        VehicleEntity.playSwimSound =
            Consumer { mc.soundManager.play(VehicleSoundInstance.SwimSound(it)) }
        VehicleEntity.playHornSound =
            Consumer { mc.soundManager.play(HornSoundInstance.VehicleHornSound(it)) }
        VehicleEntity.playStukaSound =
            Consumer { mc.soundManager.play(VehicleSoundInstance.StukaSound(it)) }
        VehicleEntity.playHeliCrashSound =
            Consumer { mc.soundManager.play(VehicleSoundInstance.HeliCrashSound(it)) }
        VehicleEntity.playVehicleSkipSound =
            Consumer { mc.soundManager.play(VehicleSoundInstance.SkipSound(it)) }
//        VehicleEntity.playInCarMusic = vehicle -> {
//            if (NetMusicCompatHolder.canPlayMusic(vehicle)) {
//                NetMusicCompatHolder.playMusic(vehicle);
//            } else {
//                mc.soundManager.play(new InCarMusicInstance.InCarMusicSound(vehicle));
//            }
//        };
        VehicleEntity.playFireSound =
            BiConsumer { vehicle, weaponName ->
                mc.soundManager.play(VehicleFireSoundInstance.VehicleFireSound(vehicle, weaponName))
            }
        FastThrowableProjectile.playFlySound =
            Consumer { mc.soundManager.play(FastProjectileSoundInstance.FlySound(it)) }
        SteelCoilEntity.playMoveSound =
            Consumer { mc.soundManager.play(SteelCoilMoveSoundInstance.SteelCoilMoveSound(it)) }
        ReforgingLightningBallEntity.playFlySound =
            Consumer { mc.soundManager.play(LightningBallFlySoundInstance(it)) }
    }
}
