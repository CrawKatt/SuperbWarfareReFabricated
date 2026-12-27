package com.atsuishio.superbwarfare.init

import com.atsuishio.superbwarfare.Mod.Companion.loc
import com.atsuishio.superbwarfare.capability.living.RadiationCapability
import com.atsuishio.superbwarfare.event.ClientEventHandler
import com.atsuishio.superbwarfare.item.misc.MonitorItem
import com.atsuishio.superbwarfare.tools.localPlayer
import com.atsuishio.superbwarfare.tools.tag
import net.minecraft.client.renderer.item.ItemProperties
import kotlin.math.roundToInt

object ModProperties {

    @JvmStatic
    fun init() {
        ItemProperties.register(ModItems.MONITOR, loc("monitor_linked")) { stack, _, holder, _ ->
            val monitorId = MonitorItem.bindingId(stack)
            if (monitorId in ClientEventHandler.linkedMonitorIds && (holder == null || holder === localPlayer)) 1f else 0f
        }
        ItemProperties.register(ModItems.ARMOR_PLATE, loc("armor_plate_infinite")) { itemStack, _, _, _ ->
            if (itemStack.tag?.getBoolean("Infinite") == true) 1f else 0f
        }
        ItemProperties.register(ModItems.GEIGER_COUNTER, loc("radiation")) { _, _, holder, _ ->
            if (holder == null) 0f else RadiationCapability.getDosage(holder).roundToInt().toFloat()
        }
    }
}
