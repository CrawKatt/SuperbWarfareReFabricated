package com.atsuishio.superbwarfare.client.map

import com.atsuishio.superbwarfare.Mod
import com.atsuishio.superbwarfare.client.screens.TacticalMapScreen
import com.atsuishio.superbwarfare.config.server.MapConfig
import com.atsuishio.superbwarfare.event.custom.ClientLevelLifecycleCallback
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.minecraft.world.level.chunk.LevelChunk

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
    fun register() {
        ClientChunkEvents.CHUNK_LOAD.register { _, chunk ->
            if (chunk is LevelChunk) {
                TacticalMapCache.queueChunkUpdate(chunk)
            }
        }

        ClientChunkEvents.CHUNK_UNLOAD.register { _, chunk ->
            if (chunk is LevelChunk) {
                TacticalMapCache.forget(chunk)
            }
        }

        ClientTickEvents.END_CLIENT_TICK.register { client ->
            val level = client.level ?: return@register
            if (suspended) return@register
            if (!isEnabled()) {
                TacticalMapCache.clear()
                return@register
            }

            // A cache failure must not prevent joining a world. Invalid individual files
            // are isolated in TacticalMapIo, this is the last resort for the session.
            try {
                TacticalMapCache.tick(level, client.screen is TacticalMapScreen)
            } catch (e: Exception) {
                suspended = true
                Mod.LOGGER.error("Suspending tactical map cache until the next world load", e)
                TacticalMapCache.clear()
            }
        }

        ClientLevelLifecycleCallback.UNLOAD.register { _, level ->
            TacticalMapCache.unload(level)
            suspended = false
        }
    }
}