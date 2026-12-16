package com.atsuishio.superbwarfare.physics.tracked

import cn.solarmoon.spark_core.event.NeedsCollisionEvent
import cn.solarmoon.spark_core.physics.PhysicsHost
import cn.solarmoon.spark_core.physics.body.owner
import com.jme3.bullet.collision.PhysicsCollisionObject
import cn.solarmoon.spark_core.event.PhysicsEvents
import cn.solarmoon.spark_core.util.Subscription
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap

/**
 * The one terrain group tracked/wheeled multibodies collide with.
 *
 * Uncontested flat/static shared spatial tiles keep `owner == null` and need no
 * per-pair event filtering. When a tile carries dynamic ramps or shares
 * its grid cell with another geometric variant (e.g. a stationary vehicle's flat
 * wall alongside a moving vehicle's ramp, or two vehicles with different climb
 * ratios), each active variant registers its exact `allowedOwners` set here.
 *
 * Vehicles with the same slope ratio that produce identical ramp tiles share one
 * rigid body and appear together in its `allowedOwners` set; unrelated vehicles
 * are excluded cleanly without cross-talk. As soon as no isolated tiles remain,
 * this listener unregisters itself from [PhysicsEvents.needsCollision].
 */
object TrackedTerrainCollision {
    const val TERRAIN_MESH: Int = 1 shl 7

    private val allowedOwners = ConcurrentHashMap<Long, Set<PhysicsHost>>()
    private val registrationLock = Any()
    @Volatile
    private var collisionListener: Subscription? = null

    fun ensureRegistered() {
        synchronized(registrationLock) {
            if (collisionListener == null) {
                collisionListener = PhysicsEvents.needsCollision.register(::onNeedsCollision)
            }
        }
    }

    fun register(body: PhysicsCollisionObject, host: PhysicsHost) {
        setAllowedOwners(body, Collections.singleton(host))
    }

    fun setAllowedOwners(body: PhysicsCollisionObject, hosts: Collection<PhysicsHost>) {
        if (hosts.isEmpty()) {
            unregister(body)
            return
        }
        val snapshot: Set<PhysicsHost> = if (hosts.size == 1) {
            Collections.singleton(hosts.first())
        } else {
            Collections.unmodifiableSet(HashSet(hosts))
        }
        allowedOwners[body.nativeId()] = snapshot
        if (collisionListener == null) {
            ensureRegistered()
        }
    }

    fun unregister(body: PhysicsCollisionObject) {
        allowedOwners.remove(body.nativeId())
        if (allowedOwners.isEmpty() && collisionListener != null) {
            synchronized(registrationLock) {
                if (allowedOwners.isEmpty() && collisionListener != null) {
                    collisionListener?.dispose()
                    collisionListener = null
                }
            }
        }
    }

    internal fun isolatedBodyCount(): Int = allowedOwners.size

    internal fun isRegistered(): Boolean = collisionListener != null

    internal fun allowedOwnersOf(bodyId: Long): Set<PhysicsHost>? = allowedOwners[bodyId]

    internal fun allowsPair(bodyA: PhysicsCollisionObject, bodyB: PhysicsCollisionObject): Boolean {
        if (allowedOwners.isEmpty()) return true
        val allowedA = allowedOwners[bodyA.nativeId()]
        if (allowedA != null) {
            val otherOwner = bodyB.owner
            if (otherOwner == null || otherOwner !in allowedA) return false
        }
        val allowedB = allowedOwners[bodyB.nativeId()]
        if (allowedB != null) {
            val otherOwner = bodyA.owner
            if (otherOwner == null || otherOwner !in allowedB) return false
        }
        return true
    }

    fun onNeedsCollision(event: NeedsCollisionEvent) {
        if (!event.shouldCollide || allowedOwners.isEmpty()) return
        if (!allowsPair(event.bodyA, event.bodyB)) {
            event.shouldCollide = false
        }
    }
}
