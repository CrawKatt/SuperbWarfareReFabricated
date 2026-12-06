package com.atsuishio.superbwarfare.client.model.entity

import com.atsuishio.superbwarfare.Mod
import com.atsuishio.superbwarfare.resource.model.ServerVehicleModelResources.LoadedModel
import com.atsuishio.superbwarfare.resource.vehicle.DefaultVehicleResource
import com.atsuishio.superbwarfare.tools.mc
import com.google.gson.JsonParser
import net.fabricmc.fabric.api.resource.IdentifiableResourceReloadListener
import net.minecraft.resources.ResourceLocation
import net.minecraft.server.packs.resources.ResourceManager
import net.minecraft.server.packs.resources.ResourceManagerReloadListener

/** Separate source for client prediction; never shares the integrated server's resource cache. */
object ClientVehicleSkeletonResources : ResourceManagerReloadListener, IdentifiableResourceReloadListener {
    var generation = 0L
        private set
    private data class Key(val model: ResourceLocation, val animation: ResourceLocation?, val scale: Float)
    private val cache = hashMapOf<Key, LoadedModel?>()

    override fun getFabricId() = Mod.loc("client_vehicle_skeletons")

    override fun onResourceManagerReload(manager: ResourceManager) {
        cache.clear()
        generation++
    }

    fun get(resource: DefaultVehicleResource): LoadedModel? {
        val model = resource.getModels().firstOrNull { !it.isLOD() }?.model ?: return null
        val key = Key(model, resource.animation, resource.renderScale)
        if (cache.containsKey(key)) return cache[key]
        val result = try {
            fun read(path: ResourceLocation) = mc.resourceManager.getResource(path).orElseThrow()
                .openAsReader().use { JsonParser.parseReader(it).asJsonObject }
            val geometry = read(model)
            val animation = resource.animation?.let { path ->
                try { read(path) } catch (e: Exception) {
                    Mod.LOGGER.warn("Failed to load client gameplay animation {}; using static skeleton", path, e)
                    null
                }
            }
            LoadedModel(geometry, animation, resource.renderScale)
        } catch (e: Exception) {
            Mod.LOGGER.warn("Failed to load client gameplay skeleton {}", model, e)
            null
        }
        cache[key] = result
        return result
    }
}
