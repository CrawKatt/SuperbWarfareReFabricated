package com.atsuishio.superbwarfare.init

import com.atsuishio.superbwarfare.Mod
import com.jamieswhiteshirt.reachentityattributes.ReachEntityAttributes
import net.minecraft.world.entity.ai.attributes.Attribute
import net.minecraft.world.entity.ai.attributes.RangedAttribute

object ModAttributes {
    @JvmField
    val BULLET_RESISTANCE: Attribute = Registration.attribute("bullet_resistance") {
        RangedAttribute("attribute.${Mod.MODID}.bullet_resistance", 0.0, 0.0, 1.0).setSyncable(true)
    }

    @JvmField
    val BLOCK_REACH: Attribute = ReachEntityAttributes.REACH

    @JvmField
    val ENTITY_REACH: Attribute = ReachEntityAttributes.ATTACK_RANGE

    @JvmStatic
    fun init() = Unit
}
