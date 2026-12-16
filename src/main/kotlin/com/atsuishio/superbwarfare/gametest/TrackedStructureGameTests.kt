package com.atsuishio.superbwarfare.gametest

import com.atsuishio.superbwarfare.Mod
import net.minecraft.gametest.framework.GameTest
import net.minecraft.gametest.framework.GameTestHelper

/** Basic production assembly/lifecycle only. Driving scenarios are tested by the user. */
class TrackedStructureGameTests {
    companion object {
    @JvmStatic
    @GameTest(template = "sbw_physics_structure:empty", batch = "structure-assembly", timeoutTicks = 800)
    fun completeAssembly(helper: GameTestHelper) =
        TrackedVehicleRuntimeGameTests.theProductionRuntimeAssemblesAndTearsDownBothSides(helper)

    @JvmStatic
    @GameTest(template = "sbw_physics_structure:empty", batch = "structure-close", timeoutTicks = 800)
    fun repeatedClose(helper: GameTestHelper) = TrackedVehicleRuntimeGameTests.closingTwiceIsIdempotent(helper)

    @JvmStatic
    @GameTest(template = "sbw_physics_structure:empty", batch = "structure-wheel-rollback", timeoutTicks = 800)
    fun wheelFailureRollback(helper: GameTestHelper) = TrackedVehicleRuntimeGameTests.aFailedCreateRollsBackTheWheels(helper)

    @JvmStatic
    @GameTest(template = "sbw_physics_structure:empty", batch = "structure-run-rollback", timeoutTicks = 800)
    fun runFailureRollback(helper: GameTestHelper) = TrackedVehicleRuntimeGameTests.aFailedCreateAfterRunsRollsBack(helper)

    @JvmStatic
    @GameTest(template = "sbw_physics_structure:empty", batch = "structure-end-rollback", timeoutTicks = 800)
    fun endFailureRollback(helper: GameTestHelper) = TrackedVehicleRuntimeGameTests.aFailedCreateBeforeEndJointsRollsBack(helper)
    }
}
