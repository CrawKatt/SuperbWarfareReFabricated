package com.atsuishio.superbwarfare.client.renderer

import com.mojang.blaze3d.pipeline.RenderTarget
import net.fabricmc.api.EnvType
import net.fabricmc.api.Environment

@Environment(EnvType.CLIENT)
interface RenderTargetStencil {
    fun `superbwarfare$enableStencil`()
    fun `superbwarfare$isStencilEnabled`(): Boolean
}

internal fun RenderTarget.enableStencil() = (this as RenderTargetStencil).`superbwarfare$enableStencil`()

internal val RenderTarget.isStencilEnabled: Boolean
    get() = (this as RenderTargetStencil).`superbwarfare$isStencilEnabled`()
