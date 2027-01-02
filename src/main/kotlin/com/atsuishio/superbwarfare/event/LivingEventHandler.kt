package com.atsuishio.superbwarfare.event

import com.atsuishio.superbwarfare.api.event.PreKillEvent.Indicator
import com.atsuishio.superbwarfare.api.event.PreKillEvent.SendKillMessage
import com.atsuishio.superbwarfare.block.ItemDisplayBoardBlock
import com.atsuishio.superbwarfare.block.entity.ItemDisplayBoardBlockEntity
import com.atsuishio.superbwarfare.capability.player.PlayerVariable
import com.atsuishio.superbwarfare.config.common.GameplayConfig
import com.atsuishio.superbwarfare.config.server.MiscConfig
import com.atsuishio.superbwarfare.config.server.VehicleConfig
import com.atsuishio.superbwarfare.data.gun.ActiveGun
import com.atsuishio.superbwarfare.data.gun.Ammo
import com.atsuishio.superbwarfare.data.gun.GunData
import com.atsuishio.superbwarfare.data.gun.GunProp
import com.atsuishio.superbwarfare.data.gun.SoundInfo
import com.atsuishio.superbwarfare.data.gun.value.ReloadState
import com.atsuishio.superbwarfare.entity.living.TargetEntity
import com.atsuishio.superbwarfare.entity.mixin.ICustomKnockback
import com.atsuishio.superbwarfare.entity.mixin.ExplosionAccess
import com.atsuishio.superbwarfare.entity.projectile.PerkAwareProjectile
import com.atsuishio.superbwarfare.entity.vehicle.base.VehicleEntity
import com.atsuishio.superbwarfare.entity.vehicle.utils.VehicleEntityCollisionUtils
import com.atsuishio.superbwarfare.entity.vehicle.fastrope.FastRopeEntity
import com.atsuishio.superbwarfare.entity.vehicle.remote.RemoteControl
import com.atsuishio.superbwarfare.event.custom.LivingDamageCallback
import com.atsuishio.superbwarfare.event.custom.LivingFallCallback.Event as LivingFallEvent
import com.atsuishio.superbwarfare.event.custom.LivingHurtCallback
import com.atsuishio.superbwarfare.event.custom.PreKillCallback
import com.atsuishio.superbwarfare.init.*
import com.atsuishio.superbwarfare.item.ammo.ammoBoxData
import com.atsuishio.superbwarfare.item.gun.GunItem
import com.atsuishio.superbwarfare.network.message.receive.ClientIndicatorMessage
import com.atsuishio.superbwarfare.network.message.receive.DrawClientMessage
import com.atsuishio.superbwarfare.network.message.receive.LivingGunKillMessage
import com.atsuishio.superbwarfare.perk.MeleeAttackContext
import com.atsuishio.superbwarfare.perk.Perk
import com.atsuishio.superbwarfare.physics.VehiclePhysics
import com.atsuishio.superbwarfare.physics.blastStrength
import com.atsuishio.superbwarfare.resource.gun.GunResource
import com.atsuishio.superbwarfare.tools.*
import com.atsuishio.superbwarfare.tools.DamageTypeTool.isGunDamage
import com.atsuishio.superbwarfare.tools.DamageTypeTool.isHeadshotDamage
import com.atsuishio.superbwarfare.tools.DamageTypeTool.isModDamage
import com.atsuishio.superbwarfare.tools.FormatTool.format1D
import com.atsuishio.superbwarfare.tools.FormatTool.format2D
import net.minecraft.core.BlockPos
import net.minecraft.network.chat.Component
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket
import net.minecraft.resources.ResourceLocation
import net.minecraft.server.level.ServerPlayer
import net.minecraft.sounds.SoundSource
import net.minecraft.util.Mth
import net.minecraft.world.InteractionResult
import net.minecraft.world.damagesource.DamageSource
import net.minecraft.world.damagesource.DamageTypes
import net.minecraft.world.effect.MobEffectInstance
import net.minecraft.world.effect.MobEffectCategory
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.phys.Vec3

import net.minecraft.world.entity.Mob

import net.minecraft.world.entity.OwnableEntity

import net.minecraft.world.entity.item.ItemEntity

import net.minecraft.world.entity.player.Player

import net.minecraft.world.entity.projectile.Projectile
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Explosion
import net.minecraft.world.level.Level
import net.minecraft.world.phys.AABB
import java.util.*
import kotlin.math.max
import kotlin.math.pow

object LivingEventHandler {
    // LivingDamageEvent runs after absorption has already been consumed. Weak keys also
    // release snapshots whose hurt event was canceled before reaching that stage.
    private val meleeAbsorption = WeakHashMap<LivingEntity, Pair<DamageSource, Float>>()

    fun captureMeleeAbsorption(event: LivingHurtCallback.Event) {
        if (event.entity.level().isClientSide || !DamageTypeTool.isMeleeDamage(event.source)) return
        meleeAbsorption[event.entity] = event.source to event.entity.absorptionAmount
    }

    fun onMeleeDamage(event: LivingDamageCallback.Event) {
        val target = event.entity
        if (target.level().isClientSide || !DamageTypeTool.isMeleeDamage(event.source)) return
        val snapshot = meleeAbsorption.remove(target)
        val absorbed = if (snapshot?.first === event.source) {
            (snapshot.second - target.absorptionAmount).coerceAtLeast(0f)
        } else 0f
        val damage = (if (event.isCanceled) 0f else event.amount.coerceAtLeast(0f)) + absorbed
        if (damage <= 0f) return
        val attacker = event.source.entity as? LivingEntity ?: return
        val stack = attacker.mainHandItem
        if (stack.item !is GunItem) return
        val data = GunData.from(stack)
        for (type in Perk.Type.entries) {
            data.perk.getInstances(type).forEach {
                it.perk.onMeleeDamage(damage, data, it, target, event.source)
            }
        }
    }

    @JvmStatic
    fun onLivingChangeTargetEvent(entity: Mob, target: LivingEntity?): LivingEntity? {
        val newTarget = if (RemoteControl.isExcludedMobTarget(entity, target)) null else target
        val vehicle = entity.vehicle
        if (vehicle is VehicleEntity) {
            val uuid = newTarget?.stringUUID
            for (seatIndex in vehicle.computed().seats().indices) {
                if (vehicle.getNthEntity(seatIndex) !== entity) continue
                for (turretId in vehicle.controlledTurretIds(seatIndex)) {
                    vehicle.setAiTurretTarget(turretId, uuid)
                }
            }
        }
        return newTarget
    }

    @JvmStatic
    fun onEntityAttacked(entity: LivingEntity, source: DamageSource, amount: Float): Boolean {
        val vehicle = entity.vehicle
        if (vehicle !is VehicleEntity
            || !vehicle.canAbsorbPassengerDamage(entity)
            || RemoteControl.isForwardingBodyDamage(entity)
        ) return false
        if (!source.`is`(ModDamageTypes.VEHICLE_EXPLOSION)
            && !source.`is`(ModDamageTypes.AIR_CRASH)
            && vehicle.isEnclosed(entity)
        ) {
            if (!source.`is`(ModTags.DamageTypes.VEHICLE_NOT_ABSORB)) {
                vehicle.hurt(source, amount)
            }
            return true
        }
        return false
    }

    @JvmStatic
    fun onEntityHurt(event: LivingHurtCallback.Event) {
        val entity = event.entity
        val source = event.source
        var damage = handleVehicleHurt(entity, source, event.amount)
        if (damage == 0f) {
            event.amount = 0f
            return
        }

        damage = handleGunPerksWhenHurt(entity, source, damage)
        renderDamageIndicator(entity, source, damage)
        damage = reduceDamage(entity, source, damage)
        event.amount = damage
        applyLifesteal(event)
        giveExpToWeapon(entity, source, damage)
    }

    @JvmStatic
    fun onEntityDeath(entity: LivingEntity, source: DamageSource) {
        killIndication(entity, source)
        handleGunPerksWhenDeath(entity, source)
        handlePlayerKillEntity(entity, source)
        giveKillExpToWeapon(entity, source)
    }

    fun handleVehicleHurt(entity: LivingEntity, source: DamageSource, amount: Float): Float {
        val vehicle = entity.vehicle
        if (vehicle is VehicleEntity && vehicle.canAbsorbPassengerDamage(entity) && !RemoteControl.isForwardingBodyDamage(
                entity
            )
        ) {
            if (source.`is`(ModTags.DamageTypes.VEHICLE_IGNORE)) return amount

            if (vehicle.isEnclosed(entity)) {
                if (!source.`is`(ModDamageTypes.VEHICLE_EXPLOSION) && !source.`is`(ModDamageTypes.AIR_CRASH)) {
                    return 0f
                }
            } else {
                val rate = vehicle.getSeat(entity)?.damageAbsorbRate ?: 0.0f
                if (!source.`is`(ModTags.DamageTypes.VEHICLE_NOT_ABSORB)) {
                    vehicle.hurt(source, rate.coerceIn(0f, 1f) * amount)
                }

                return amount * (1 - rate.coerceIn(0f, 1f))
            }
        }
        return amount
    }

    /**
     * 计算伤害减免
     */
    private fun reduceDamage(entity: LivingEntity, source: DamageSource, amount: Float): Float {
        val sourceEntity = source.entity ?: return amount
        if (sourceEntity.level().isClientSide) return amount

        val originalAmount = amount.toDouble()
        var damage = originalAmount
        val bulletResistance = entity.getAttributeValue(ModAttributes.BULLET_RESISTANCE).coerceIn(0.0, 1.0)

        val stack = if (sourceEntity is LivingEntity) sourceEntity.mainHandItem else ItemStack.EMPTY

        // 距离衰减
        if (isGunDamage(source) && stack.item is GunItem) {
            val data = GunData.from(stack)
            val distance = entity.position().distanceTo(sourceEntity.position())
            damage = reduceDamageByDistance(originalAmount, distance, data.damageReduceRate, data.damageReduceMinDistance)
        }

        // 计算防弹插板减伤
        val armor = entity.getItemBySlot(EquipmentSlot.CHEST)

        val tag = armor.tag
        if (armor != ItemStack.EMPTY && tag != null && tag.contains("ArmorPlate")) {
            val armorValue = armor.getOrCreateTag().getDouble("ArmorPlate")
            armor.getOrCreateTag().putDouble("ArmorPlate", (armorValue - damage).coerceAtLeast(0.0))
            damage = (damage - armorValue).coerceAtLeast(0.0)
        }

        // 计算防弹护具减伤
        if (source.`is`(ModTags.DamageTypes.PROJECTILE) || source.`is`(DamageTypes.MOB_PROJECTILE)) {
            damage *= 1 - 0.8 * Mth.clamp(bulletResistance, 0.0, 1.0)
        }

        if (source.`is`(ModTags.DamageTypes.PROJECTILE_ABSOLUTE)) {
            damage *= 1 - 0.2 * Mth.clamp(bulletResistance, 0.0, 1.0)
        }

        if (source.`is`(ModDamageTypes.PROJECTILE_EXPLOSION) || source.`is`(ModDamageTypes.MINE) || source.`is`(
                ModDamageTypes.PROJECTILE_HIT
            ) || source.`is`(ModDamageTypes.CUSTOM_EXPLOSION)
            || source.`is`(DamageTypes.EXPLOSION) || source.`is`(DamageTypes.PLAYER_EXPLOSION)
        ) {
            damage *= 1 - 0.3 * Mth.clamp(bulletResistance, 0.0, 1.0)
        }

        val result = damage.toFloat()

        if (entity is TargetEntity && sourceEntity is Player) {
            if (source.`is`(ModDamageTypes.BEAST)) {
                damage = Float.POSITIVE_INFINITY.toDouble()
            }

            sourceEntity.displayClientMessage(
                Component.translatable(
                    "tips.superbwarfare.target.damage",
                    format2D(damage),
                    format1D(entity.position().distanceTo(sourceEntity.position()), "m")
                ), false
            )
        }

        return result
    }

    private fun reduceDamageByDistance(amount: Double, distance: Double, rate: Double, minDistance: Double): Double {
        return amount / (1 + rate * max(0.0, distance - minDistance))
    }

    /**
     * 生命汲取
     */
    private fun applyLifesteal(event: LivingHurtCallback.Event) {
        val source = event.source
        val isGunDamage = DamageTypeTool.isGunDamage(source)
        val isMeleeDamage = DamageTypeTool.isMeleeDamage(source)
        if (!isGunDamage && !isMeleeDamage) return
        // 伤害被取消（例如被载具吸收）时并没有真的造成伤害
        if (event.isCanceled) return

        var attacker: LivingEntity? = null
        val sourceEntity = source.entity
        val directEntity = source.directEntity

        if (sourceEntity is LivingEntity) {
            attacker = sourceEntity
        }

        if (directEntity is Projectile && directEntity.owner is LivingEntity) {
            val owner = directEntity.owner as LivingEntity
            if (owner is ServerPlayer) {
                attacker = owner
            } else if (owner is OwnableEntity && owner.owner is ServerPlayer) {
                attacker = owner
            }
        }

        val living = attacker ?: return
        val stack = living.mainHandItem
        if (stack.item !is GunItem) return

        val data = GunData.from(stack)
        val rate = if (isGunDamage) {
            data.get(GunProp.PROJECTILE_LIFESTEAL)
        } else {
            data.get(GunProp.MELEE_LIFESTEAL)
        }
        if (rate <= 0.0) return

        val amount = event.amount
        if (amount <= 0f) return

        living.heal((amount * rate).toFloat())
    }

    /**
     * 根据造成的伤害，提供武器经验
     */
    private fun giveExpToWeapon(entity: LivingEntity, source: DamageSource, amount: Float) {
        val sourceEntity = source.entity as? LivingEntity ?: return
        val stack = sourceEntity.mainHandItem
        if (stack.item !is GunItem) return
        if (entity.type.`is`(ModTags.EntityTypes.NO_EXPERIENCE)) return

        val data = GunData.from(stack)
        val expAmount = (0.5f * amount).coerceAtMost(entity.maxHealth).toDouble()

        // 判断是不是枪械/近战能造成的伤害
        if (!DamageTypeTool.isGunDamage(source) && !DamageTypeTool.isMeleeDamage(source)) return

        data.exp.add(expAmount * data.get(GunProp.EXP_MULTIPLIER))

        // 提升武器等级
        var level = data.level.get()
        var exp = data.exp.get()
        var upgradeExpNeeded = 20 * level.toDouble().pow(2.0) + 160 * level + 20

        while (exp >= upgradeExpNeeded) {
            exp -= upgradeExpNeeded
            level = data.level.get() + 1
            upgradeExpNeeded = 20 * level.toDouble().pow(2.0) + 160 * level + 20
            data.exp.set(exp)
            data.level.set(level)
        }
        data.save()
    }

    private fun giveKillExpToWeapon(entity: LivingEntity, source: DamageSource) {
        val sourceEntity = source.entity as? LivingEntity ?: return
        val stack = sourceEntity.mainHandItem
        if (stack.item !is GunItem) return
        if (entity.type.`is`(ModTags.EntityTypes.NO_EXPERIENCE)) return

        val data = GunData.from(stack)
        val amount = 20 + 2 * entity.maxHealth.toDouble()

        // 判断是不是枪械/近战能造成的伤害
        if (DamageTypeTool.isGunDamage(source) || DamageTypeTool.isMeleeDamage(source)) {
            data.exp.add(amount * data.get(GunProp.EXP_MULTIPLIER))
        }

        // 提升武器等级
        var level = data.level.get()
        var exp = data.exp.get()
        var upgradeExpNeeded = 20 * level.toDouble().pow(2.0) + 160 * level + 20

        while (exp >= upgradeExpNeeded) {
            exp -= upgradeExpNeeded
            level = data.level.get() + 1
            upgradeExpNeeded = 20 * level.toDouble().pow(2.0) + 160 * level + 20
            data.exp.set(exp)
            data.level.set(level)
        }
        data.save()
    }

    private fun killIndication(entity: LivingEntity, source: DamageSource) {
        if (!MiscConfig.SEND_KILL_FEEDBACK.get()) return

        val sourceEntity = source.entity ?: return

        // 如果配置不选择全局伤害提示，则只在伤害类型为mod添加的时显示指示器
        if (!GameplayConfig.GLOBAL_INDICATION.get() && !isModDamage(source)) {
            return
        }

        if (!sourceEntity.level().isClientSide() && sourceEntity is ServerPlayer) {
            if (PreKillCallback.post(Indicator(sourceEntity, source, entity))) {
                return
            }

            SoundTool.playLocalSound(sourceEntity, ModSounds.TARGET_DOWN, 3f, 1f)
            sendPacketTo(sourceEntity, ClientIndicatorMessage(2, 8))
        }
    }

    private fun renderDamageIndicator(entity: LivingEntity, damagesource: DamageSource, amount: Float) {
        val sourceEntity = damagesource.entity ?: return

        if (sourceEntity is ServerPlayer && (damagesource.`is`(DamageTypes.EXPLOSION) || damagesource.`is`(DamageTypes.PLAYER_EXPLOSION)
                    || damagesource.`is`(ModDamageTypes.MINE) || damagesource.`is`(ModDamageTypes.PROJECTILE_EXPLOSION))
        ) {
            SoundTool.playLocalSound(sourceEntity, ModSounds.INDICATION, 1f, 1f)
            sendPacketTo(sourceEntity, ClientIndicatorMessage(0, 5))
        }
    }

    /**
     * 换弹时切换枪械，取消换弹音效播放
     */
    @JvmStatic
    fun handleChangeSlot(entity: LivingEntity, slot: EquipmentSlot, oldStack: ItemStack, newStack: ItemStack) {
        if (entity is Player && slot == EquipmentSlot.MAINHAND) {
            if (entity.level().isClientSide) return

            if (entity is ServerPlayer) {
                if (newStack.item is GunItem) {
                    checkCopyGuns(newStack, entity)
                }

                if (newStack.item !== oldStack.item
                    || newStack.tag == null || oldStack.tag == null
                    || (newStack.item is GunItem && !GunData.from(newStack).initialized())
                    || (oldStack.item is GunItem && !GunData.from(oldStack).initialized())
                    || (newStack.item is GunItem && oldStack.item is GunItem && !Objects.equals(
                        GunsTool.getGunUUID(newStack),
                        GunsTool.getGunUUID(oldStack)
                    ))
                ) {
                    sendPacketTo(entity, DrawClientMessage)

                    if (oldStack.item is GunItem) {
                        ActiveGun.onMainHandChanged(GunData.from(oldStack))
                    }

                    val oldGun = oldStack.item
                    if (oldGun is GunItem) {
                        val oldData = GunData.from(oldStack)

                        stopGunReloadSound(entity, oldData)
                        stopGunChargeSound(entity, oldData)

                        if (oldData.get(GunProp.BOLT_ACTION_TIME) > 0) {
                            oldData.bolt.actionTimer.reset()
                        }

                        oldData.reload.setTime(0)

                        oldData.reload.setState(ReloadState.NOT_RELOADING)

                        if (oldData.get(GunProp.ITERATIVE_TIME) != 0) {
                            oldData.stopped.set(false)
                            oldData.forceStop.set(false)
                            oldData.reload.setStage(0)
                            oldData.reload.prepareTimer.reset()
                            oldData.reload.prepareLoadTimer.reset()
                            oldData.reload.iterativeLoadTimer.reset()
                            oldData.reload.finishTimer.reset()
                        }

                        // TODO 如何保存修改后的数据
                        oldGun.onChangeSlot(oldData, entity)
                        oldData.save()
                    }

                    if (newStack.item is GunItem) {
                        val newData = GunData.from(newStack)

                        if (newData.get(GunProp.BOLT_ACTION_TIME) > 0) {
                            newData.bolt.actionTimer.reset()
                        }

                        newData.reload.setState(ReloadState.NOT_RELOADING)
                        newData.reload.reloadTimer.reset()

                        if (newData.get(GunProp.ITERATIVE_TIME) != 0) {
                            newData.forceStop.set(false)
                            newData.stopped.set(false)
                            newData.reload.setStage(0)
                            newData.reload.prepareTimer.reset()
                            newData.reload.prepareLoadTimer.reset()
                            newData.reload.iterativeLoadTimer.reset()
                            newData.reload.finishTimer.reset()
                        }

                        for (type in Perk.Type.entries) {
                            val instance = newData.perk.getInstances(type)
                            instance.forEach { perk ->
                                perk.perk.onChangeSlot(
                                    newData,
                                    perk,
                                    entity
                                )
                            }
                        }

                        newData.save()
                    }
                }
            }
        }
    }

    private fun checkCopyGuns(stack: ItemStack, player: Player) {
        val data = GunData.from(stack)
        if (!data.initialized()) return
        val uuid = data.uuid ?: return

        for (item in player.inventory.items) {
            if (item.equals(stack)) continue
            if (item.item is GunItem) {
                val itemData = GunData.from(item)
                if (itemData.uuid == uuid) {
                    data.update { it.copy(uuid = UUID.randomUUID()) }
                    return
                }
            }
        }
    }

    @JvmStatic
    fun stopGunReloadSound(player: ServerPlayer, data: GunData) {
        val soundInfo: SoundInfo = data.get(GunProp.SOUND_INFO)
        soundInfo.cancellableSounds.list
            .forEach { str ->
                val location = ResourceLocation.tryParse(str)
                if (location != null) {
                    player.connection.send(ClientboundStopSoundPacket(location, SoundSource.PLAYERS))
                }
            }
    }

    fun stopGunChargeSound(player: ServerPlayer, data: GunData) {
        val resource = GunResource.compute(data.stack)
        val chargeSound = resource.chargeSound
        if (chargeSound != null) {
            player.sendPacket(ClientboundStopSoundPacket(chargeSound.location, SoundSource.PLAYERS))
        }

        val dischargeSound = resource.dischargeSound
        if (dischargeSound != null) {
            player.sendPacket(ClientboundStopSoundPacket(dischargeSound.location, SoundSource.PLAYERS))
        }
    }

    /**
     * 发送击杀消息
     */
    private fun handlePlayerKillEntity(entity: LivingEntity, source: DamageSource) {
        val damageTypeResourceKey = if (source.typeHolder().unwrapKey().isPresent) source.typeHolder().unwrapKey()
            .get() else DamageTypes.GENERIC

        var attacker: LivingEntity? = null
        val sourceEntity = source.entity
        val directEntity = source.directEntity

        if (sourceEntity is LivingEntity) {
            attacker = sourceEntity
        }

        if (directEntity is Projectile && directEntity.owner is LivingEntity) {
            val owner = directEntity.owner as LivingEntity
            if (owner is ServerPlayer) {
                attacker = owner
            } else if (owner is OwnableEntity && owner.owner is ServerPlayer) {
                attacker = owner
            }
        }

        if (attacker == null) return

        if (PreKillCallback.post(SendKillMessage(attacker, source, entity))) {
            return
        }

        if (MiscConfig.SEND_KILL_FEEDBACK.get()) {
            if (isHeadshotDamage(source)) {
                sendPacketToAll(
                    LivingGunKillMessage(
                        attacker.id,
                        entity.id,
                        true,
                        damageTypeResourceKey
                    )
                )
            } else {
                sendPacketToAll(
                    LivingGunKillMessage(
                        attacker.id,
                        entity.id,
                        false,
                        damageTypeResourceKey
                    )
                )
            }
        }
    }

    private fun handleGunPerksWhenHurt(entity: LivingEntity, source: DamageSource, amount: Float): Float {
        if (!DamageTypeTool.isGunDamage(source) && !DamageTypeTool.isMeleeDamage(source)) return amount

        var attacker: LivingEntity? = null
        val sourceEntity = source.entity
        val directEntity = source.directEntity

        if (sourceEntity is LivingEntity) {
            attacker = sourceEntity
        }

        if (directEntity is Projectile && directEntity.owner is LivingEntity) {
            val owner = directEntity.owner as LivingEntity
            if (owner is ServerPlayer) {
                attacker = owner
            } else if (owner is OwnableEntity && owner.owner is ServerPlayer) {
                attacker = owner
            }
        }

        if (attacker == null) return amount

        val shot = (directEntity as? PerkAwareProjectile)?.shotPerks
        val data = shot?.data ?: run {
            val stack = attacker.mainHandItem
            if (stack.item !is GunItem) return amount
            GunData.from(stack)
        }
        var damage = amount
        // 本段动作 + 来源：由 `MeleeAttackMessage` 在同 tick 写入（近战伤害的因果链就在一个 tick 内）
        val meleeContext = if (attacker is Player) MeleeAttackContext.get(attacker.uuid) else null
        for (type in Perk.Type.entries) {
            val instance = shot?.instances?.get(type) ?: data.perk.getInstances(type)

            instance.forEach {
                if (DamageTypeTool.isGunDamage(source)) {
                    damage = it.perk.getModifiedDamage(damage, data, it, entity, source)
                    it.perk.onHurtEntity(damage, data, it, entity, source)
                } else if (DamageTypeTool.isMeleeDamage(source)) {
                    damage = it.perk.getModifiedMeleeDamage(damage, data, it, entity, source)
                    it.perk.onMeleeAttack(data, it, entity, source, meleeContext)
                    it.perk.onMeleeAttack(data, it, entity, source)
                }
            }
        }

        return damage
    }

    private fun handleGunPerksWhenDeath(entity: LivingEntity, source: DamageSource) {
        if (!isGunDamage(source)) return

        var attacker: LivingEntity? = null
        val sourceEntity = source.entity
        val directEntity = source.directEntity

        if (sourceEntity is LivingEntity) {
            attacker = sourceEntity
        }

        if (directEntity is Projectile && directEntity.owner is LivingEntity) {
            val owner = directEntity.owner as LivingEntity
            if (owner is ServerPlayer) {
                attacker = owner
            } else if (owner is OwnableEntity && owner.owner is ServerPlayer) {
                attacker = owner
            }
        }

        if (attacker == null) return

        val shot = (directEntity as? PerkAwareProjectile)?.shotPerks
        val data = shot?.data ?: run {
            val stack = attacker.mainHandItem
            if (stack.item !is GunItem) return
            GunData.from(stack)
        }
        for (type in Perk.Type.entries) {
            val instance = shot?.instances?.get(type) ?: data.perk.getInstances(type)
            instance.forEach { it.perk.onKill(data, it, entity, source) }
        }
    }

    @JvmStatic
    fun onPickup(pickUp: ItemEntity, entity: Player): Boolean {
        if (RemoteControl.isOperating(entity)) return false
        if (!VehicleConfig.VEHICLE_ITEM_PICKUP.get()) return true
        val vehicle = entity.vehicle as? VehicleEntity ?: return true
        if (!vehicle.level().isClientSide) {
            val stack = pickUp.item.copy()
            val oldCount = stack.count

            // TODO 正确实现setCanPickup

            val count = InventoryTool.insertItem(vehicle.inventory.getItems(), stack)

            pickUp.discard()

            if (oldCount > count && entity is Player) {
                val item = stack.copy()
                item.count = oldCount - count
                if (!entity.addItem(item)) {
                    entity.drop(item, false)
                }
            }
        }
        return false
    }

    @JvmStatic
    fun onLivingDrops(entity: LivingEntity, source: DamageSource, drops: MutableCollection<ItemEntity>) {
        EntityUseGunEventHandler.onLivingDrops(entity, drops)
        playerDropAmmoBox(entity, source, drops)
        vehicleCollectDrops(entity, source, drops)
    }

    /**
     * 开启死亡掉落 & 保留武器弹药时，玩家死亡会掉落一个弹药盒
     */
    private fun playerDropAmmoBox(entity: LivingEntity, source: DamageSource, drops: MutableCollection<ItemEntity>) {
        val player = entity as? Player ?: return
        if (!MiscConfig.DROP_AMMO_BOX.get()) return

        val cap = PlayerVariable.getOrDefault(player)

        val drop = Ammo.entries.sumOf { it.get(cap) } > 0
        if (!drop) return

        val stack = ItemStack(ModItems.AMMO_BOX)

        for (type in Ammo.entries) {
            type.set(stack, type.get(cap))
            type.set(cap, 0)
        }

        stack.ammoBoxData = stack.ammoBoxData.asDrop()

        // 清空弹药后由 CapabilitySync 自动同步给该玩家
        PlayerVariable.markDirty(player)
        drops += ItemEntity(player.level(), player.x, player.y + 1, player.z, stack)
    }

    /**
     * 载具撞死生物时自动收集掉落物
     */
    private fun vehicleCollectDrops(entity: LivingEntity, source: DamageSource, drops: MutableCollection<ItemEntity>) {
        if (!VehicleConfig.COLLECT_DROPS_BY_CRASHING.get()) return

        if (!source.`is`(ModDamageTypes.VEHICLE_STRIKE)) return

        val player = source.entity as? Player ?: return
        val vehicle = player.vehicle as? VehicleEntity ?: return

        val removed = arrayListOf<ItemEntity>()

        drops.forEach {
            val stack = it.item
            InventoryTool.insertItem(vehicle.inventory.getItems(), stack)

            if (stack.count <= 0) {
                player.drop(stack, false)
                removed.add(it)
            }
        }

        drops -= removed.toSet()
    }

    @JvmStatic
    fun onLivingExperienceDrop(entity: LivingEntity, player: Player?, originalXp: Int): Boolean {
        player ?: return false

        if (player.vehicle is VehicleEntity) {
            player.giveExperiencePoints(originalXp)
            return true
        }
        return false
    }

    @JvmStatic
    fun onKnockback(entity: LivingEntity): Float {
        val knockback = ICustomKnockback.getInstance(entity)
        if (knockback.`superbWarfare$getKnockbackStrength`() >= 0) {
            return knockback.`superbWarfare$getKnockbackStrength`().toFloat()
        }
        return -1f
    }

    @JvmStatic
    fun onEntityFall(event: LivingFallEvent) {
        val living = event.entity
        val mount = living.vehicle
        if (mount is VehicleEntity || (mount is FastRopeEntity && mount.ownerId == living.id &&
                mount.getPhase() == FastRopeEntity.Phase.SLIDING)) {
            event.isCanceled = true
        }
    }

    @JvmStatic
    fun onPreSendKillMessage(event: SendKillMessage) {
        if ((event.source.directEntity as? VehicleEntity)?.automation != null && event.target !is Player) {
            event.isCanceled = true
        }
    }

    @JvmStatic
    fun onPreIndicator(event: Indicator) {
        if ((event.source.directEntity as? VehicleEntity)?.automation != null && event.target !is Player) {
            event.isCanceled = true
        }
    }

    @JvmStatic
    fun onEffectApply(entity: LivingEntity, effectInstance: MobEffectInstance): Boolean {
        val vehicle = entity.vehicle
        if (effectInstance.effect.category == MobEffectCategory.HARMFUL
            && vehicle is VehicleEntity
            && vehicle.isEnclosed(vehicle.getSeatIndex(entity))
        ) {
            return true
        }
        return false
    }

    private val Explosion.position: Vec3
        get() {
            val access = ExplosionAccess.of(this)
            return Vec3(access.`superbwarfare$getX`(), access.`superbwarfare$getY`(), access.`superbwarfare$getZ`())
        }

    private fun explosionReach(explosion: Explosion): Double =
        2.0 * (explosion as ExplosionAccess).`superbwarfare$getRadius`()

    /** 补入原点所在区段没有被原版查到的大型载具，后续事件监听器仍可移除目标。 */
    fun includeLargeVehicles(level: Level, explosion: Explosion, affectedEntities: MutableList<Entity>) {
        if (level.isClientSide) return
        val reach = explosionReach(explosion)
        if (!reach.isFinite() || reach <= 0.0) return
        val area = AABB.ofSize(explosion.position, reach * 2, reach * 2, reach * 2)
        VehicleEntityCollisionUtils.forEachLargeVehicle(level, area) { vehicle ->
            if (vehicle !== explosion.directSourceEntity && !vehicle.isSpectator && vehicle !in affectedEntities) {
                affectedEntities.add(vehicle)
            }
        }
    }

    /** 载具伤害和冲量共用碰撞箱表面采样，移出原版列表以免重复结算。 */
    @JvmStatic
    fun onExplosionDetonate(explosion: Explosion, affectedEntities: MutableList<Entity>) {
        val iterator = affectedEntities.iterator()
        val custom = explosion as? CustomExplosion
        val explosionPos = explosion.position
        // 原版和 CustomExplosion 的实体作用距离均为标称半径的两倍。
        val reach = explosionReach(explosion)
        val peakDamage = custom?.damage?.toDouble() ?: (7.0 * reach)
        val strength = blastStrength(reach, peakDamage, 1.0)

        while (iterator.hasNext()) {
            val entity = iterator.next() as? VehicleEntity ?: continue

            iterator.remove()
            if (entity.level().isClientSide || entity.ignoreExplosion() || !reach.isFinite() || reach <= 0.0) continue
            val blast = VehiclePhysics.resolveBlast(entity, explosionPos, strength, reach) ?: continue
            val exposure = blast.exposure
            if (exposure <= 0.0) continue
            val damage = (exposure * exposure + exposure) * 0.5 * peakDamage
            if (custom != null) {
                val amount = damage.toFloat()
                custom.applyDamageWithPerks(entity, amount) {
                    entity.hurtFromBlast(custom.damageSource, amount, blast)
                }
            } else {
                entity.hurtFromBlast(explosion.damageSource, (damage + 1.0).toFloat(), blast)
            }
        }
    }

    fun onRightClickBlock(player: Player, level: Level, pos: BlockPos): InteractionResult {
        val state = level.getBlockState(pos)
        if (state.block !is ItemDisplayBoardBlock) return InteractionResult.PASS

        if (player.isSpectator) return InteractionResult.PASS
        if (!player.isShiftKeyDown) return InteractionResult.PASS

        val blockEntity = level.getBlockEntity(pos) as? ItemDisplayBoardBlockEntity ?: return InteractionResult.PASS
        if (!blockEntity.hasItem) return InteractionResult.PASS

        if (level.isClientSide) return InteractionResult.SUCCESS

        ItemDisplayBoardBlock.takeDisplayedItem(level, pos, state, player)
        return InteractionResult.SUCCESS
    }
}
