package com.atsuishio.superbwarfare.init

import com.atsuishio.superbwarfare.Mod.Companion.loc
import com.atsuishio.superbwarfare.capability.living.RadiationCapability
import com.atsuishio.superbwarfare.event.ClientEventHandler
import com.atsuishio.superbwarfare.item.misc.MonitorItem
import com.atsuishio.superbwarfare.tools.localPlayer
import net.minecraft.client.multiplayer.ClientLevel
import net.minecraft.client.renderer.item.ClampedItemPropertyFunction
import net.minecraft.client.renderer.item.ItemProperties
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.item.ItemStack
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
        ItemProperties.register(ModItems.GEIGER_COUNTER, loc("radiation"), object : ClampedItemPropertyFunction {
            override fun unclampedCall(stack: ItemStack, level: ClientLevel?, holder: LivingEntity?, seed: Int): Float =
                if (holder == null) 0f else RadiationCapability.getDosage(holder).roundToInt().toFloat()

            // The model uses absolute doses up to 8000. The default call clamps them to 1.
            override fun call(stack: ItemStack, level: ClientLevel?, holder: LivingEntity?, seed: Int): Float =
                unclampedCall(stack, level, holder, seed)
        })
    }
}
