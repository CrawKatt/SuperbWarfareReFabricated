package com.atsuishio.superbwarfare.item.container

import com.atsuishio.superbwarfare.api.event.RegisterContainersEvent
import com.atsuishio.superbwarfare.config.server.VehicleConfig
import com.atsuishio.superbwarfare.data.vehicle.VehicleData
import com.atsuishio.superbwarfare.entity.vehicle.base.VehicleEntity
import com.atsuishio.superbwarfare.init.ModBlockEntities
import com.atsuishio.superbwarfare.init.ModBlocks
import com.atsuishio.superbwarfare.init.ModEntities
import com.atsuishio.superbwarfare.init.ModItems
import com.atsuishio.superbwarfare.init.RegistryName
import com.atsuishio.superbwarfare.tools.component1
import com.atsuishio.superbwarfare.tools.component2
import com.atsuishio.superbwarfare.tools.component3
import net.minecraft.core.component.DataComponents
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.InteractionResultHolder
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.BlockItem
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.context.BlockPlaceContext
import net.minecraft.world.item.context.UseOnContext
import net.minecraft.world.level.ClipContext
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.HitResult
import com.atsuishio.superbwarfare.tools.postEvent
import org.joml.Math
import kotlin.jvm.optionals.getOrNull

@RegistryName("container")
class ContainerBlockItem : BlockItem(ModBlocks.CONTAINER, Properties().stacksTo(1).fireResistant()) {

    override fun useOn(context: UseOnContext) = InteractionResult.PASS

    override fun use(level: Level, player: Player, hand: InteractionHand): InteractionResultHolder<ItemStack?> {
        val playerPOVHitResult = getPlayerPOVHitResult(level, player, ClipContext.Fluid.ANY)
        if (playerPOVHitResult.type == HitResult.Type.MISS) {
            return super.use(level, player, hand)
        }
        val blockHitResult = playerPOVHitResult.withPosition(playerPOVHitResult.blockPos.above())
        val result = super.useOn(UseOnContext(player, hand, blockHitResult))
        return InteractionResultHolder(result, player.getItemInHand(hand))
    }

    override fun placeBlock(
        context: BlockPlaceContext,
        state: BlockState
    ): Boolean {
        val tag = context.itemInHand.get(DataComponents.BLOCK_ENTITY_DATA)?.copyTag()
        val entityType = tag?.getString("EntityType")?.takeIf { it.isNotEmpty() }
            ?.let { EntityType.byString(it).getOrNull() }
        val forceQuickPlacement = entityType?.let { VehicleData.getDefault(it).forceQuickPlacement } == true
        if (!forceQuickPlacement && !VehicleConfig.PLACE_VEHICLES_DIRECTLY.get()) {
            return super.placeBlock(context, state)
        }

        // TODO 打开空间检测，优化这部分代码
        if (tag == null || entityType == null) return false
        val level = context.level
        if (level.isClientSide) return true
        val entity = entityType.create(level) ?: return false

        entity.load(tag.getCompound("Entity"))
        val (x, y, z) = context.clickedPos
        entity.setPos(
            x + 0.5 + (2 * Math.random() - 1) * 0.1f,
            y + 0.5 + (2 * Math.random() - 1) * 0.1f,
            z + 0.5 + (2 * Math.random() - 1) * 0.1f
        )

        val direction = context.nearestLookingDirection
        entity.yRot = direction.toYRot()
        if (entity is VehicleEntity) {
            entity.serverYaw = direction.toYRot()
        }
        return level.addFreshEntity(entity)
    }

    override fun place(pContext: BlockPlaceContext): InteractionResult {
        val stack = pContext.itemInHand
        val player = pContext.player
        val res = super.place(pContext)

        if (player != null) {
            val tag = stack.get(DataComponents.BLOCK_ENTITY_DATA)
            if (tag != null && tag.copyTag().get("Entity") != null) {
                if (player.level().isClientSide && res == InteractionResult.SUCCESS) {
                    player.getInventory().removeItem(stack)
                }
                if (!player.level().isClientSide && res == InteractionResult.CONSUME) {
                    player.getInventory().removeItem(stack)
                }
            }
        }
        return res
    }

    override fun getName(stack: ItemStack): Component {
        val tag = stack.get(DataComponents.BLOCK_ENTITY_DATA)?.copyTag()
        var args = Component.translatable("des.superbwarfare.container.empty")
        if (tag != null && tag.contains("EntityType")) {
            val type = tag.getString("EntityType")
            val entityType = EntityType.byString(type)
            if (entityType.isPresent) {
                args = Component.translatable(entityType.get().descriptionId)
            }
        }
        return Component.translatable("item.superbwarfare.container", args)
    }

    companion object {
        @JvmStatic
        fun registerContainers() {
            val event = RegisterContainersEvent()
            event.add(ModEntities.WHEEL_CHAIR)
            event.add(ModEntities.SODAYO_PICK_UP)
            event.add(ModEntities.SODAYO_PICK_UP_HMG)
            event.add(ModEntities.SODAYO_PICK_UP_TOW)
            event.add(ModEntities.SODAYO_PICK_UP_ROCKET)
            event.add(ModEntities.TRUCK)
            event.add(ModEntities.TYPE_63)
            event.add(ModEntities.TOW)
            event.add(ModEntities.MK_42)
            event.add(ModEntities.MLE_1934)
            event.add(ModEntities.BL_132)
            event.add(ModEntities.HPJ_11)
            event.add(ModEntities.LASER_TOWER)
            event.add(ModEntities.WAVEFORCE_TOWER)
            event.add(ModEntities.ANNIHILATOR)
            event.add(ModEntities.TINY_SPEEDBOAT)
            event.add(ModEntities.SPEEDBOAT)
            event.add(ModEntities.LAV_150)
            event.add(ModEntities.LAV_25)
            event.add(ModEntities.BMP_2)
            event.add(ModEntities.BRADLEY)
            event.add(ModEntities.LAV_AD)
            event.add(ModEntities.PRISM_TANK)
            event.add(ModEntities.ZTZ_99A)
            event.add(ModEntities.T_90A)
            event.add(ModEntities.M_1A_2)
            event.add(ModEntities.YX_100)
            event.add(ModEntities.PLZ_05)
            event.add(ModEntities.FH_77BW)
            event.add(ModEntities.DRONE)
            event.add(ModEntities.FPV_DRONE)
            event.add(ModEntities.AH_6)
            event.add(ModEntities.MI_28)
            event.add(ModEntities.TOM_6)
            event.add(ModEntities.KV_16)
            event.add(ModEntities.JU_87)
            event.add(ModEntities.A_10A)
            event.add(ModEntities.AC_130H)
            event.add(ModEntities.AIR_SHEEP)
            event.add(ModEntities.HAPPIEST_GHAST)
            event.add(ModEntities.KIROV)
            postEvent(event)
        }

        @JvmStatic
        fun createInstance(entity: Entity): ItemStack {
            val stack = ItemStack(ModItems.CONTAINER)

            val data = stack.get(DataComponents.BLOCK_ENTITY_DATA)
            val tag = if (data != null) data.copyTag() else CompoundTag()

            val entityTag = CompoundTag()
            val encodedId = entity.encodeId
            if (encodedId != null) {
                entityTag.putString("id", encodedId)
            }
            entity.saveWithoutId(entityTag)
            tag.put("Entity", entityTag)

            tag.putString("EntityType", EntityType.getKey(entity.type).toString())
            setBlockEntityData(stack, ModBlockEntities.CONTAINER, tag)
            return stack
        }

        @JvmStatic
        fun createInstance(entityType: EntityType<*>): ItemStack {
            val stack = ItemStack(ModItems.CONTAINER)
            val data = stack.get(DataComponents.BLOCK_ENTITY_DATA)
            val tag = if (data != null) data.copyTag() else CompoundTag()

            tag.putString("EntityType", EntityType.getKey(entityType).toString())
            setBlockEntityData(stack, ModBlockEntities.CONTAINER, tag)
            return stack
        }
    }
}
