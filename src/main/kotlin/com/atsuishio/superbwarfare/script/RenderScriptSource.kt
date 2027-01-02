package com.atsuishio.superbwarfare.script

import net.minecraft.resources.ResourceLocation
import net.fabricmc.loader.api.FabricLoader
import java.nio.file.Files

/**
 * Render callbacks receive live Java objects. Only installed mods may supply their code.
 * Resource packs can select a script, but must never supply or override its bytes.
 */
internal enum class RenderScriptSource(directory: String) {
    VEHICLE("vehicles"),
    GUN("guns");

    private val pathPattern = Regex("scripts/$directory/(?:[a-z0-9_-]+/)*[a-z0-9_-][a-z0-9_.-]*\\.js")

    fun read(id: ResourceLocation): String? {
        if (!pathPattern.matches(id.path)) return null
        val owner = FabricLoader.getInstance()
            .getModContainer(id.namespace)
            .orElse(null) ?: return null
        val file = owner.findPath("assets/${id.namespace}/${id.path}")
            .orElse(null) ?: return null
        return if (Files.isRegularFile(file)) Files.readString(file).trim() else null
    }
}
