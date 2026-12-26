package com.atsuishio.superbwarfare.compat.movingplatform

import cn.solarmoon.spark_core.event.NeedsCollisionEvent
import cn.solarmoon.spark_core.event.PhysicsEvents
import cn.solarmoon.spark_core.event.PhysicsLevelTickEvent
import cn.solarmoon.spark_core.physics.level.PhysicsLevel
import cn.solarmoon.spark_core.util.PPhase
import com.atsuishio.superbwarfare.compat.valkyrienskies.VSBindings
import com.atsuishio.superbwarfare.compat.valkyrienskies.VSPlatformSource
import com.atsuishio.superbwarfare.physics.VehicleBody
import com.jme3.bullet.objects.PhysicsRigidBody
import com.mojang.logging.LogUtils
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents
import net.minecraft.core.BlockPos
import net.minecraft.server.level.ServerLevel
import java.util.concurrent.ConcurrentHashMap

internal class PlatformRuntime(private val api: VSBindings) {
    val worlds = ConcurrentHashMap<ServerLevel, PlatformWorld>()
    val supports = ConcurrentHashMap<PhysicsRigidBody, BodySupport>()
    val managers = ConcurrentHashMap<PhysicsRigidBody, PlatformWorld>()
    private var warned = false

    fun register() {
        PhysicsEvents.needsCollision.register(::filter)
        PhysicsEvents.preTick.register(::beforeSolve)
        ServerTickEvents.END_WORLD_TICK.register(::tick)
        ServerWorldEvents.UNLOAD.register { _, level -> unload(level) }
    }

    fun attach(level: ServerLevel, physics: PhysicsLevel, session: VehicleBody, parts: List<PhysicsRigidBody>, radius: Double) {
        if (!physics.world.isOverlapFilterEnabled) {
            if (!warned) LogUtils.getLogger().warn("No Spark pair filter, disabling moving platform proxies")
            warned = true
            return
        }
        val manager = worlds.computeIfAbsent(level) { PlatformWorld(physics, VSPlatformSource(level, api)) }
        if (manager.physics === physics) manager.attach(session, parts, radius)
    }

    fun filter(event: NeedsCollisionEvent) {
        val a = event.pcoA
        val b = event.pcoB
        val proxy = a as? DeckBody ?: b as? DeckBody ?: return
        if (!proxy.manager.accepts(if (proxy === a) b else a)) event.shouldCollide = false
    }

    fun beforeSolve(event: PhysicsLevelTickEvent.Pre) {
        val level = event.level.mcLevel as? ServerLevel ?: return
        val manager = worlds[level] ?: return
        if (manager.physics === event.level) manager.beforeSolve()
    }

    fun tick(level: ServerLevel) {
        worlds[level]?.collect(level.gameTime)
    }

    fun block(level: ServerLevel, pos: BlockPos) {
        if (level.server.isSameThread) worlds[level]?.dirty(pos)
    }

    fun unload(level: ServerLevel) {
        val manager = worlds.remove(level) ?: return
        val physics = manager.physics
        managers.entries.removeIf { (body, owner) ->
            if (owner !== manager) false else {
                supports.remove(body)
                true
            }
        }
        if (!physics.isTaskOfficeClosed) physics.submitImmediateTask(PPhase.ALL) { manager.close() }
    }
}
