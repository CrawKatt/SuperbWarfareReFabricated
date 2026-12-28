package com.atsuishio.superbwarfare.client.map

import com.atsuishio.superbwarfare.Mod
import com.atsuishio.superbwarfare.client.screens.TacticalMapScreen
import com.atsuishio.superbwarfare.config.server.MapConfig
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.minecraft.client.Minecraft
import net.minecraft.client.multiplayer.ClientLevel

object TacticalMapChunkListener {
    private var suspended = false

    fun isEnabled(): Boolean {
        return try {
            MapConfig.ENABLE_TACTICAL_MAP.get()
        } catch (_: Exception) {
            false
        }
    }

    @JvmStatic
    fun init() {
        ClientChunkEvents.CHUNK_LOAD.register { _, chunk -> TacticalMapCache.queueChunkUpdate(chunk) }
        ClientChunkEvents.CHUNK_UNLOAD.register { _, chunk -> TacticalMapCache.forget(chunk) }
        ClientTickEvents.END_CLIENT_TICK.register(::onClientTick)
    }

    fun onClientTick(mc: Minecraft) {
        val level = mc.level ?: return
        if (suspended) return
        if (!isEnabled()) return TacticalMapCache.clear()
        // A cache failure must not prevent joining a world. Invalid individual files
        // are isolated in TacticalMapIo, this is the last resort for the session.
        try {
            TacticalMapCache.tick(level, mc.screen is TacticalMapScreen)
        } catch (e: Exception) {
            suspended = true
            Mod.LOGGER.error("Suspending tactical map cache until the next world load", e)
            TacticalMapCache.clear()
        }
    }

    fun onLevelUnload(level: ClientLevel) {
        TacticalMapCache.unload(level)
        suspended = false
    }
}
