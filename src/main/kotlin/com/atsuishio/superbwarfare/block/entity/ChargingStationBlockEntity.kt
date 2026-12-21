package com.atsuishio.superbwarfare.block.entity

import com.atsuishio.superbwarfare.block.ChargingStationBlock
import com.atsuishio.superbwarfare.capability.api.EnergyStorage as ModEnergyStorage
import com.atsuishio.superbwarfare.capability.energy.EnergyStorageHelper
import com.atsuishio.superbwarfare.config.server.MiscConfig
import com.atsuishio.superbwarfare.init.ModBlockEntities
import com.atsuishio.superbwarfare.init.ModCapabilities
import com.atsuishio.superbwarfare.inventory.menu.ChargingStationMenu
import com.atsuishio.superbwarfare.network.dataslot.ContainerEnergyData
import com.atsuishio.superbwarfare.tools.isSameItemStack
import net.fabricmc.fabric.api.registry.FuelRegistry
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext
import net.fabricmc.fabric.api.transfer.v1.item.InventoryStorage
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.core.NonNullList
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket
import net.minecraft.world.Container
import net.minecraft.world.ContainerHelper
import net.minecraft.world.MenuProvider
import net.minecraft.world.WorldlyContainer
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.item.BlockItem
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.AABB
import team.reborn.energy.api.EnergyStorage
import kotlin.math.min

/**
 * Energy Data Slot Code based on @GoryMoon's Chargers
 */
open class ChargingStationBlockEntity protected constructor(
    type: BlockEntityType<*>, pos: BlockPos, state: BlockState, slots: Int
) : BlockEntity(type, pos, state), WorldlyContainer, MenuProvider {
    constructor(pos: BlockPos, state: BlockState) : this(ModBlockEntities.CHARGING_STATION, pos, state, 2)

    var items: NonNullList<ItemStack> = NonNullList.withSize(slots, ItemStack.EMPTY)
        protected set

    private val energyStorage by lazy { createEnergyStorage() }

    var fuelTick: Int = 0
    var maxFuelTick: Int = DEFAULT_FUEL_TIME
    var showRange: Boolean = false

    protected open fun createEnergyStorage() = ModEnergyStorage(MAX_ENERGY.toLong())
    protected open fun transferSpeed() = CHARGE_OTHER_SPEED

    protected val dataAccess: ContainerEnergyData = object : ContainerEnergyData {
        override fun get(index: Int): Long {
            return when (index) {
                0 -> this@ChargingStationBlockEntity.fuelTick.toLong()
                1 -> this@ChargingStationBlockEntity.maxFuelTick.toLong()
                2 -> this@ChargingStationBlockEntity.energyStorage.amount

                3 -> if (this@ChargingStationBlockEntity.showRange) 1L else 0L
                else -> 0L
            }
        }

        override fun set(index: Int, value: Long) {
            when (index) {
                0 -> this@ChargingStationBlockEntity.fuelTick = value.toInt()
                1 -> this@ChargingStationBlockEntity.maxFuelTick = value.toInt()
                2 -> EnergyStorageHelper.insert(this@ChargingStationBlockEntity.energyStorage, value)

                3 -> this@ChargingStationBlockEntity.showRange = value == 1L
            }
        }

        override fun getCount(): Int {
            return MAX_DATA_COUNT
        }
    }

    private fun chargeEntity(handler: EnergyStorage) {
        val level = this.level ?: return
        if (level.gameTime % 20 != 0L) return

        val entities = level.getEntitiesOfClass<Entity>(
            Entity::class.java,
            AABB(this.blockPos).inflate(CHARGE_RADIUS.toDouble())
        )
        entities.forEach { entity ->
            val cap = ModCapabilities.getEntityEnergyStorage(entity)
            if (cap == null || !cap.supportsInsertion()) return@forEach

            val charged = EnergyStorageHelper.insert(
                cap,
                min(handler.amount, transferSpeed().toLong() * 20)
            )
            EnergyStorageHelper.extract(handler, charged)
        }
        this.setChanged()
    }

    private fun chargeItemStack(handler: EnergyStorage) {
        val stack = this.getItem(SLOT_CHARGE)
        if (stack.isEmpty) return

        val consumer = EnergyStorage.ITEM.find(
            stack,
            ContainerItemContext.ofSingleSlot(InventoryStorage.of(this, null).getSlot(SLOT_CHARGE))
        )
        if (consumer != null && consumer.amount < consumer.capacity) {
            val charged = EnergyStorageHelper.insert(
                consumer,
                min(transferSpeed().toLong(), handler.amount)
            )
            EnergyStorageHelper.extract(handler, min(charged, handler.amount))
        }
        this.setChanged()
    }

    private fun chargeBlock(handler: EnergyStorage) {
        val level = this.level ?: return

        for (direction in Direction.entries) {
            val blockEntity = level.getBlockEntity(this.blockPos.relative(direction)) ?: continue
            val energy = EnergyStorage.SIDED.find(level, blockEntity.blockPos, direction)
            if (energy == null || blockEntity is ChargingStationBlockEntity) continue

            if (energy.supportsInsertion() && energy.amount < energy.capacity) {
                val received = EnergyStorageHelper.insert(
                    energy,
                    min(handler.amount, transferSpeed().toLong())
                )
                EnergyStorageHelper.extract(handler, received)
                blockEntity.setChanged()
                this.setChanged()
            }
        }
    }

    override fun load(pTag: CompoundTag) {
        super.load(pTag)

        if (pTag.contains("Energy")) {
            energyStorage.deserializeNBT(pTag.get("Energy")!!)
        }
        this.fuelTick = pTag.getInt("FuelTick")
        this.maxFuelTick = pTag.getInt("MaxFuelTick")
        this.showRange = pTag.getBoolean("ShowRange")
        this.items = NonNullList.withSize(this.containerSize, ItemStack.EMPTY)
        ContainerHelper.loadAllItems(pTag, this.items)
    }

    override fun saveAdditional(pTag: CompoundTag) {
        super.saveAdditional(pTag)

        pTag.put("Energy", energyStorage.serializeNBT())
        pTag.putInt("FuelTick", this.fuelTick)
        pTag.putInt("MaxFuelTick", this.maxFuelTick)
        pTag.putBoolean("ShowRange", this.showRange)
        ContainerHelper.saveAllItems(pTag, this.items)
    }

    override fun getSlotsForFace(pSide: Direction): IntArray {
        return intArrayOf(SLOT_FUEL)
    }

    override fun canPlaceItemThroughFace(pIndex: Int, pItemStack: ItemStack, pDirection: Direction?): Boolean {
        return pIndex == SLOT_FUEL
    }

    override fun canTakeItemThroughFace(pIndex: Int, pStack: ItemStack, pDirection: Direction): Boolean {
        return false
    }

    override fun getContainerSize(): Int {
        return this.items.size
    }

    override fun isEmpty(): Boolean {
        for (itemstack in this.items) {
            if (!itemstack.isEmpty) {
                return false
            }
        }

        return true
    }

    override fun getItem(pSlot: Int): ItemStack {
        return this.items[pSlot]
    }

    override fun removeItem(pSlot: Int, pAmount: Int): ItemStack {
        return ContainerHelper.removeItem(this.items, pSlot, pAmount)
    }

    override fun removeItemNoUpdate(pSlot: Int): ItemStack {
        return ContainerHelper.takeItem(this.items, pSlot)
    }

    override fun setItem(pSlot: Int, pStack: ItemStack) {
        val itemstack = this.items[pSlot]
        val flag = !pStack.isEmpty && isSameItemStack(itemstack, pStack)
        this.items[pSlot] = pStack
        if (pStack.count > this.maxStackSize) {
            pStack.count = this.maxStackSize
        }

        if (pSlot == 0 && !flag) {
            this.setChanged()
        }
    }

    override fun stillValid(pPlayer: Player): Boolean {
        return Container.stillValidBlockEntity(this, pPlayer)
    }

    override fun clearContent() {
        this.items.clear()
    }

    override fun getDisplayName(): Component {
        return Component.translatable("container.superbwarfare.charging_station")
    }

    override fun createMenu(pContainerId: Int, pPlayerInventory: Inventory, pPlayer: Player): AbstractContainerMenu? {
        return ChargingStationMenu(pContainerId, pPlayerInventory, this, this.dataAccess)
    }

    override fun getUpdatePacket(): ClientboundBlockEntityDataPacket? {
        return ClientboundBlockEntityDataPacket.create(this)
    }

    override fun getUpdateTag(): CompoundTag {
        val tag = CompoundTag()
        ContainerHelper.saveAllItems(tag, this.items, true)
        tag.putBoolean("ShowRange", this.showRange)
        return tag
    }

    fun getEnergyStorage(side: Direction?): EnergyStorage = energyStorage

    override fun saveToItem(pStack: ItemStack) {
        val tag = CompoundTag()
        tag.put("Energy", energyStorage.serializeNBT())
        BlockItem.setBlockEntityData(pStack, this.type, tag)
    }

    protected open fun tickFuel(level: Level, storage: EnergyStorage) {
        if (fuelTick > 0) {
            fuelTick--
            EnergyStorageHelper.insert(storage, CHARGE_SPEED.toLong())
            return
        }

        val fuel = getItem(SLOT_FUEL)
        if (fuel.isEmpty || storage.amount >= storage.capacity) return
        val burnTime = FuelRegistry.INSTANCE.get(fuel.item) ?: 0
        val battery = EnergyStorage.ITEM.find(
            fuel,
            ContainerItemContext.ofSingleSlot(InventoryStorage.of(this, null).getSlot(SLOT_FUEL))
        )
        if (battery != null) {
            val amount = min(CHARGE_OTHER_SPEED.toLong(), storage.capacity - storage.amount)
            if (battery.supportsExtraction() && storage.supportsInsertion()) {
                EnergyStorageHelper.insert(storage, EnergyStorageHelper.extract(battery, amount))
            }
            setChanged()
        } else if (burnTime > 0) {
            // 其次尝试作为燃料处理
            fuelTick = burnTime
            maxFuelTick = burnTime

            val remaining = fuel.recipeRemainder
            if (!remaining.isEmpty) {
                if (fuel.count <= 1) {
                    setItem(SLOT_FUEL, remaining)
                } else {
                    val copy = remaining.copy()
                    copy.count = 1

                    val itemEntity = ItemEntity(
                        level,
                        blockPos.x + 0.5,
                        blockPos.y + 0.2,
                        blockPos.z + 0.5,
                        copy
                    )
                    level.addFreshEntity(itemEntity)

                    fuel.shrink(1)
                }
            } else {
                fuel.shrink(1)
            }

            setChanged()
        } else if (fuel.item.isEdible) {
            // 最后作为食物处理
            val properties = fuel.item.foodProperties ?: return

            val nutrition = properties.nutrition
            val saturation = properties.saturationModifier * 2.0f * nutrition
            var tick = nutrition * 80 + (saturation * 200).toInt()

            if (!fuel.recipeRemainder.isEmpty) {
                tick += 400
            }

            fuel.shrink(1)

            fuelTick = tick
            maxFuelTick = tick
            setChanged()
        }
    }

    companion object {
        protected const val SLOT_FUEL: Int = 0
        protected const val SLOT_CHARGE: Int = 1
        const val MAX_DATA_COUNT: Int = 4

        @JvmField
        val MAX_ENERGY: Int = MiscConfig.CHARGING_STATION_MAX_ENERGY.get()

        @JvmField
        val DEFAULT_FUEL_TIME: Int = MiscConfig.CHARGING_STATION_DEFAULT_FUEL_TIME.get()

        @JvmField
        val CHARGE_SPEED: Int = MiscConfig.CHARGING_STATION_GENERATE_SPEED.get()

        @JvmField
        val CHARGE_OTHER_SPEED: Int = MiscConfig.CHARGING_STATION_TRANSFER_SPEED.get()

        @JvmField
        val CHARGE_RADIUS: Int = MiscConfig.CHARGING_STATION_CHARGE_RADIUS.get()

        fun serverTick(pLevel: Level, pPos: BlockPos, pState: BlockState, blockEntity: ChargingStationBlockEntity) {
            if (blockEntity.showRange != pState.getValue(ChargingStationBlock.SHOW_RANGE)) {
                pLevel.setBlockAndUpdate(
                    pPos,
                    pState.setValue(ChargingStationBlock.SHOW_RANGE, blockEntity.showRange)
                )
                setChanged(pLevel, pPos, pState)
            }

            val handler = blockEntity.getEnergyStorage(null)

            val energy = handler.amount

            if (energy > 0) {
                blockEntity.chargeEntity(handler)
            }

            if (handler.amount > 0) {
                blockEntity.chargeItemStack(handler)
            }

            if (handler.amount > 0) {
                blockEntity.chargeBlock(handler)
            }

            blockEntity.tickFuel(pLevel, handler)
        }
    }
}
