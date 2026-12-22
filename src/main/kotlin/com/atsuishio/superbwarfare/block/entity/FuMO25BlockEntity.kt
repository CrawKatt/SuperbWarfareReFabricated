package com.atsuishio.superbwarfare.block.entity

import com.atsuishio.superbwarfare.Mod.Companion.loc
import com.atsuishio.superbwarfare.block.FuMO25Block
import com.atsuishio.superbwarfare.capability.api.EnergyStorage as ModEnergyStorage
import com.atsuishio.superbwarfare.capability.energy.EnergyStorageHelper
import com.atsuishio.superbwarfare.compat.valkyrienskies.ValkyrienSkiesCompat
import com.atsuishio.superbwarfare.init.ModBlockEntities
import com.atsuishio.superbwarfare.init.ModSounds
import com.atsuishio.superbwarfare.inventory.menu.FuMO25Menu
import com.atsuishio.superbwarfare.network.dataslot.ContainerEnergyData
import com.atsuishio.superbwarfare.resource.model.BlockModelReloadListener
import com.atsuishio.superbwarfare.tools.RadarScanner
import com.atsuishio.superbwarfare.tools.SeekTool
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundSource
import net.minecraft.util.Mth
import net.minecraft.world.MenuProvider
import net.minecraft.world.effect.MobEffectInstance
import net.minecraft.world.effect.MobEffects
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.inventory.ContainerLevelAccess
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.Vec3
import software.bernie.geckolib.animatable.GeoBlockEntity
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache
import software.bernie.geckolib.core.animation.AnimatableManager
import software.bernie.geckolib.network.SerializableDataTicket
import software.bernie.geckolib.util.GeckoLibUtil
import java.util.UUID
import team.reborn.energy.api.EnergyStorage
import javax.annotation.ParametersAreNonnullByDefault

open class FuMO25BlockEntity(
    pos: BlockPos,
    state: BlockState
) : BlockEntity(ModBlockEntities.FUMO_25, pos, state), MenuProvider, GeoBlockEntity {

    private val cache: AnimatableInstanceCache = GeckoLibUtil.createInstanceCache(this)

    private val energyStorage = ModEnergyStorage(MAX_ENERGY.toLong())

    open val modelInstance = BlockModelReloadListener.getModel(MODEL)?.createInstance()

    var type: FuncType = FuncType.NORMAL
    var powered: Boolean = false
    var tick: Int = 0
    val facingYaw: Float get() = blockState.getValue(FuMO25Block.FACING).opposite.toYRot()
    private var clientAngle = Float.NaN
    private var previousAngle = Float.NaN

    fun clientTick() {
        val target = tick.toFloat()
        if (clientAngle.isNaN() || !blockState.getValue(FuMO25Block.POWERED)) {
            previousAngle = target
            clientAngle = target
            return
        }
        // Advance locally at one degree per tick, easing out packet jitter across the 360° seam.
        previousAngle = clientAngle
        val predicted = previousAngle + 1f
        val error = Mth.wrapDegrees(target - predicted)
        clientAngle = Mth.wrapDegrees(predicted + (error * 0.1f).coerceIn(-0.5f, 0.5f))
    }

    fun interpolatedAngle(partialTick: Float): Float =
        if (clientAngle.isNaN()) tick.toFloat() else Mth.rotLerp(partialTick, previousAngle, clientAngle)

    var ownerUUID: UUID? = null

    protected val dataAccess: ContainerEnergyData = object : ContainerEnergyData {
        override fun get(index: Int): Long {
            return when (index) {
                0 -> this@FuMO25BlockEntity.energyStorage.amount
                1 -> this@FuMO25BlockEntity.type.ordinal
                2 -> if (this@FuMO25BlockEntity.powered) 1 else 0
                3 -> this@FuMO25BlockEntity.tick
                else -> 0
            }.toLong()
        }

        override fun set(index: Int, value: Long) {
            when (index) {
                0 -> EnergyStorageHelper.insert(this@FuMO25BlockEntity.energyStorage, value)
                1 -> this@FuMO25BlockEntity.type = FuncType.entries[value.toInt()]
                2 -> this@FuMO25BlockEntity.powered = value == 1L
                3 -> this@FuMO25BlockEntity.tick = value.toInt()
            }
        }

        override fun getCount(): Int {
            return MAX_DATA_COUNT
        }
    }

    fun getEnergyStorage(direction: Direction?): EnergyStorage {
        return this.energyStorage
    }

    private fun setGlowEffect() {
        if (this.type != FuncType.GLOW) return

        val level = this.level ?: return
        val pos = this.blockPos

        val entities: List<Entity> = SeekTool.getEntitiesWithinRange(pos, level, GLOW_RANGE)

        entities.forEach { entity ->
            if (entity is LivingEntity) {
                entity.addEffect(
                    MobEffectInstance(
                        MobEffects.GLOWING,
                        110,
                        0,
                        true,
                        false
                    )
                )
            }
        }
    }

    override fun load(tag: CompoundTag) {
        super.load(tag)

        val energyTag = tag.get("Energy")
        if (energyTag != null) {
            energyStorage.deserializeNBT(energyTag)
        }
        this.type = FuncType.entries[tag.getInt("Type").coerceIn(0, 3)]
        this.powered = tag.getBoolean("Powered")
        this.tick = tag.getInt("Tick")

        if (tag.contains("OwnerUUID")) {
            this.ownerUUID = tag.getUUID("OwnerUUID")
        }
    }

    override fun saveAdditional(tag: CompoundTag) {
        super.saveAdditional(tag)

        tag.put("Energy", energyStorage.serializeNBT())
        tag.putInt("Type", this.type.ordinal)
        tag.putBoolean("Powered", this.powered)
        tag.putInt("Tick", this.tick)

        this.ownerUUID?.let { tag.putUUID("OwnerUUID", it) }
    }

    override fun getDisplayName(): Component {
        return Component.empty()
    }

    override fun createMenu(pContainerId: Int, pPlayerInventory: Inventory, pPlayer: Player): AbstractContainerMenu? {
        if (this.level == null) return null
        return FuMO25Menu(
            pContainerId,
            pPlayerInventory,
            ContainerLevelAccess.create(this.level!!, this.blockPos),
            this.dataAccess
        )
    }

    fun sync() {
        val level = this.level ?: return
        if (level.isClientSide) return
        this.setChanged()
        level.sendBlockUpdated(this.worldPosition, this.blockState, this.blockState, 3)
    }

    override fun getUpdateTag(): CompoundTag {
        val tag = CompoundTag()
        this.saveAdditional(tag)
        return tag
    }

    override fun getUpdatePacket(): ClientboundBlockEntityDataPacket {
        return ClientboundBlockEntityDataPacket.create(this)
    }

    override fun registerControllers(data: AnimatableManager.ControllerRegistrar) {
    }

    override fun getAnimatableInstanceCache(): AnimatableInstanceCache {
        return this.cache
    }

    enum class FuncType {
        NORMAL,
        WIDER,
        GLOW,
        GUIDE
    }

    companion object {
        val MODEL = loc("models/bedrock/block/fumo_25.geo.json")

        @JvmField
        var FUMO25_TICK: SerializableDataTicket<Int>? = null

        const val MAX_ENERGY: Int = 1000000

        const val DEFAULT_RANGE: Int = 96
        const val MAX_RANGE: Int = 128
        const val GLOW_RANGE: Double = 64.0

        const val DEFAULT_ENERGY_COST: Int = 256
        const val MAX_ENERGY_COST: Int = 1024

        const val DEFAULT_MIN_ENERGY: Int = 64000

        const val MAX_DATA_COUNT: Int = 5

        fun serverTick(level: Level, pos: BlockPos, state: BlockState, blockEntity: FuMO25BlockEntity) {
            val energyStorage = blockEntity.getEnergyStorage(null)
            val energy = energyStorage.amount


            if (state.getValue(FuMO25Block.POWERED)) {
                blockEntity.tick++
                FUMO25_TICK?.let { blockEntity.setAnimData(it, blockEntity.tick) }
                blockEntity.sync()
            }

            val funcType = blockEntity.type
            val energyCost: Int = if (funcType == FuncType.WIDER) {
                MAX_ENERGY_COST
            } else {
                DEFAULT_ENERGY_COST
            }

            if (energy < energyCost) {
                if (state.getValue(FuMO25Block.POWERED)) {
                    level.setBlockAndUpdate(
                        pos,
                        state.setValue(FuMO25Block.POWERED, false)
                    )

                    level.playSound(
                        null,
                        pos,
                        ModSounds.RADAR_SEARCH_END,
                        SoundSource.BLOCKS,
                        1f,
                        1f
                    )

                    blockEntity.powered = false
                    setChanged(level, pos, state)
                }
            } else {
                if (!state.getValue(FuMO25Block.POWERED)) {
                    if (energy >= DEFAULT_MIN_ENERGY) {
                        level.setBlockAndUpdate(
                            pos,
                            state.setValue(FuMO25Block.POWERED, true)
                        )

                        level.playSound(
                            null,
                            pos,
                            ModSounds.RADAR_SEARCH_START,
                            SoundSource.BLOCKS,
                            1f,
                            1f
                        )

                        blockEntity.powered = true
                        setChanged(level, pos, state)
                    }
                } else {
                    EnergyStorageHelper.extract(energyStorage, energyCost.toLong())
                    if (blockEntity.tick == 360) {
                        level.playSound(
                            null,
                            pos,
                            ModSounds.RADAR_SEARCH_IDLE,
                            SoundSource.BLOCKS,
                            1f,
                            1f
                        )
                    }

                    if (blockEntity.tick % 100 == 0) {
                        blockEntity.setGlowEffect()
                    }

                    val uuid = blockEntity.ownerUUID
                    if (uuid != null) {
                        val owner = level.getPlayerByUUID(uuid)
                        if (owner != null && level is ServerLevel) {
                            scanEntities(level, pos, blockEntity, owner)
                        }
                    }
                }
            }

            while (blockEntity.tick > 360) {
                blockEntity.tick -= 360
            }
            while (blockEntity.tick <= 0) {
                blockEntity.tick += 360
            }
        }

        fun scanEntities(
            level: ServerLevel,
            pos: BlockPos,
            blockEntity: FuMO25BlockEntity,
            player: Player,
        ) {

            val range = if (blockEntity.type == FuncType.WIDER) 2048 else 1024
            val radarPos = if (!ValkyrienSkiesCompat.hasMod()) Vec3(pos.x + 0.5, pos.y + 2.5, pos.z + 0.5)
            else ValkyrienSkiesCompat.toWorldSpace(
                level, Vec3(pos.x + 0.5, pos.y + 2.5, pos.z + 0.5)
            )
            val shipYaw = if (!ValkyrienSkiesCompat.hasMod()) 0.0
            else ValkyrienSkiesCompat.getShipYaw(level, Vec3.atCenterOf(pos)) ?: 0.0

            val scanYaw = blockEntity.facingYaw + blockEntity.tick + shipYaw
            val sourceId = "block_${pos.x}_${pos.y}_${pos.z}"
            val config = RadarScanner.RadarConfig(
                owner = player,
                center = radarPos,
                radius = range.toDouble(),
                sweepAngle = 120.0,
                yRot = scanYaw,
                searchType = RadarScanner.SearchType.VEHICLES,
                sourceId = sourceId,
                affectedByStealthTarget = true
            )

            // 每 tick 同步雷达视觉配置（自旋模式保证旋转流畅）
            RadarScanner.sendRadarConfig(config, level)
            val result = RadarScanner.scan(level, config)
            result.sendToClients(player, level, config.shareWithTeammates)

            val rangeLiving = if (blockEntity.type == FuncType.WIDER) 96 else 128
            val configLiving = RadarScanner.RadarConfig(
                owner = player,
                center = radarPos,
                radius = rangeLiving.toDouble(),
                sweepAngle = 120.0,
                yRot = scanYaw,
                searchType = RadarScanner.SearchType.LIVING,
                sourceId = sourceId,
            )

            val resultLiving = RadarScanner.scan(level, configLiving)
            resultLiving.sendToClients(player, level, configLiving.shareWithTeammates)
        }
    }
}
