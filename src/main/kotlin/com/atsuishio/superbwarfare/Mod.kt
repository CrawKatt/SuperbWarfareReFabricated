package com.atsuishio.superbwarfare

import com.atsuishio.superbwarfare.advancement.CriteriaRegister
import com.atsuishio.superbwarfare.api.event.RegisterVehiclePhysicsEvent
import com.atsuishio.superbwarfare.block.BoobyTrapBlock
import com.atsuishio.superbwarfare.block.HighEnergyExplosivesBlock
import com.atsuishio.superbwarfare.block.ShelfBlock
import com.atsuishio.superbwarfare.block.entity.FuMO25BlockEntity
import com.atsuishio.superbwarfare.data.gun.ContinuousFire
import com.atsuishio.superbwarfare.data.gun.melee.MeleeHarvest
import com.atsuishio.superbwarfare.capability.player.PlayerVariable
import com.atsuishio.superbwarfare.command.CommandRegister
import com.atsuishio.superbwarfare.capability.sync.ModSyncedCapabilities
import com.atsuishio.superbwarfare.compat.movingplatform.MovingPlatformCompat
import com.atsuishio.superbwarfare.compat.tacz.TACZGunEventHandler
import com.atsuishio.superbwarfare.compat.tacz.TaczCompat
import com.atsuishio.superbwarfare.config.CommonConfig
import com.atsuishio.superbwarfare.config.ServerConfigSync
import com.atsuishio.superbwarfare.config.ServerConfig
import com.atsuishio.superbwarfare.data.CustomData
import com.atsuishio.superbwarfare.data.DataLoader
import com.atsuishio.superbwarfare.data.container.ContainerDataManager
import com.atsuishio.superbwarfare.data.loot.WreckageLootDataManager
import com.atsuishio.superbwarfare.entity.projectile.FastProjectileManualTicker
import com.atsuishio.superbwarfare.entity.projectile.FastThrowableProjectile
import com.atsuishio.superbwarfare.entity.projectile.MediumRocketEntity
import com.atsuishio.superbwarfare.entity.projectile.SmokeDecoyEntity
import com.atsuishio.superbwarfare.entity.living.DPSGeneratorEntity
import com.atsuishio.superbwarfare.entity.living.TargetEntity
import com.atsuishio.superbwarfare.entity.vehicle.ai.targeting.EntitySnapshotCache
import com.atsuishio.superbwarfare.entity.vehicle.ai.targeting.SmokeDecoyTracker
import com.atsuishio.superbwarfare.entity.vehicle.ai.targeting.TurretTargetConditionRegistry
import com.atsuishio.superbwarfare.entity.vehicle.base.VehicleEntity
import com.atsuishio.superbwarfare.entity.vehicle.remote.RemoteControl
import com.atsuishio.superbwarfare.event.CustomEventHandler
import com.atsuishio.superbwarfare.event.EntityUseGunEventHandler
import com.atsuishio.superbwarfare.event.GunEventHandler
import com.atsuishio.superbwarfare.event.HitboxHelperEventHandler
import com.atsuishio.superbwarfare.event.LivingEventHandler
import com.atsuishio.superbwarfare.event.ModVersionEventHandler
import com.atsuishio.superbwarfare.tools.FoodRainHandler
import com.atsuishio.superbwarfare.tools.ServerSyncedEntityHandler
import com.atsuishio.superbwarfare.world.saveddata.ProjectileChunkSavedData
import com.atsuishio.superbwarfare.event.PlayerEventHandler
import com.atsuishio.superbwarfare.event.ShieldHandler
import com.atsuishio.superbwarfare.event.custom.ExplosionDetonateCallback
import com.atsuishio.superbwarfare.event.custom.LivingAttackCallback
import com.atsuishio.superbwarfare.event.custom.LeftClickBlockCallback
import com.atsuishio.superbwarfare.event.custom.LivingDamageCallback
import com.atsuishio.superbwarfare.event.custom.LivingDeathCallback
import com.atsuishio.superbwarfare.event.custom.LivingDropsCallback
import com.atsuishio.superbwarfare.event.custom.LivingExperienceDropCallback
import com.atsuishio.superbwarfare.event.custom.LivingFallCallback
import com.atsuishio.superbwarfare.event.custom.LivingHurtCallback
import com.atsuishio.superbwarfare.event.custom.LivingTickCallback
import com.atsuishio.superbwarfare.event.custom.LootingLevelCallback
import com.atsuishio.superbwarfare.event.custom.MobEffectAddedCallback
import com.atsuishio.superbwarfare.event.custom.MobEffectRemovedCallback
import com.atsuishio.superbwarfare.event.custom.PlayerMenuOpenedCallback
import com.atsuishio.superbwarfare.event.custom.PlayerXpChangeCallback
import com.atsuishio.superbwarfare.event.custom.ServerEntityJoinCallback
import com.atsuishio.superbwarfare.init.ModAttributes
import com.atsuishio.superbwarfare.init.ModBlockEntities
import com.atsuishio.superbwarfare.init.ModBlocks
import com.atsuishio.superbwarfare.init.ModCommandArguments
import com.atsuishio.superbwarfare.init.ModCapabilities
import com.atsuishio.superbwarfare.init.ModDamageTypes
import com.atsuishio.superbwarfare.init.ModDatapackRegistries
import com.atsuishio.superbwarfare.init.ModEntities
import com.atsuishio.superbwarfare.init.ModGameRules
import com.atsuishio.superbwarfare.init.ModItems
import com.atsuishio.superbwarfare.init.ModLootModifier
import com.atsuishio.superbwarfare.init.ModMenuTypes
import com.atsuishio.superbwarfare.init.ModMobEffects
import com.atsuishio.superbwarfare.init.ModParticleTypes
import com.atsuishio.superbwarfare.init.ModPerks
import com.atsuishio.superbwarfare.init.ModPotions
import com.atsuishio.superbwarfare.init.ModRecipes
import com.atsuishio.superbwarfare.init.ModSerializers
import com.atsuishio.superbwarfare.init.ModSounds
import com.atsuishio.superbwarfare.init.ModTabs
import com.atsuishio.superbwarfare.init.ModTags
import com.atsuishio.superbwarfare.init.TestLoader
import com.atsuishio.superbwarfare.init.ModVillagers
import com.atsuishio.superbwarfare.init.ModWorldgen
import com.atsuishio.superbwarfare.item.container.ContainerBlockItem
import com.atsuishio.superbwarfare.inventory.menu.EnergyMenu
import com.atsuishio.superbwarfare.item.weapon.BeastItem
import com.atsuishio.superbwarfare.mobeffect.BurnMobEffect
import com.atsuishio.superbwarfare.mobeffect.PhosphorusFireMobEffect
import com.atsuishio.superbwarfare.mobeffect.ShockMobEffect
import com.atsuishio.superbwarfare.mobeffect.TraumaMobEffect
import com.atsuishio.superbwarfare.network.NetworkRegistry
import com.atsuishio.superbwarfare.network.turret.TurretTargetingService
import com.atsuishio.superbwarfare.physics.VehiclePhysicsLifecycleEvents
import com.atsuishio.superbwarfare.physics.towing.TowEvents
import com.atsuishio.superbwarfare.sound.SoundLimit
import com.atsuishio.superbwarfare.sound.SpatialAudio
import com.atsuishio.superbwarfare.perk.damage.BattleOfWits
import com.atsuishio.superbwarfare.perk.functional.PowerfulAttraction
import com.atsuishio.superbwarfare.procedures.WelcomeProcedure
import com.atsuishio.superbwarfare.recipe.ModPotionRecipes
import com.atsuishio.superbwarfare.resource.BedrockModelLoader
import com.atsuishio.superbwarfare.resource.model.ServerVehicleModelResourceEvents
import com.atsuishio.superbwarfare.world.saveddata.ChunkPosSavedData
import com.atsuishio.superbwarfare.world.saveddata.TDMSavedData
import fuzs.forgeconfigapiport.api.config.v2.ForgeConfigRegistry
import net.fabricmc.api.EnvType
import net.fabricmc.api.ModInitializer
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents
import net.fabricmc.fabric.api.event.Event
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents
import net.fabricmc.fabric.api.event.player.AttackEntityCallback
import net.fabricmc.fabric.api.event.player.AttackBlockCallback
import net.fabricmc.fabric.api.event.player.UseBlockCallback
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents
import net.fabricmc.loader.api.FabricLoader
import net.minecraft.resources.ResourceLocation
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket
import net.minecraft.server.MinecraftServer
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.LivingEntity
import net.minecraftforge.fml.config.ModConfig
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger
import software.bernie.geckolib.network.SerializableDataTicket
import software.bernie.geckolib.util.GeckoLibUtil
import java.util.AbstractMap
import java.util.concurrent.ConcurrentLinkedQueue

private typealias Task = AbstractMap.SimpleEntry<Runnable, Int>

class Mod : ModInitializer {
    override fun onInitialize() {
        LOGGER.info("Initializing Superb Warfare (Fabric)")
        ModDatapackRegistries.init()
        WelcomeProcedure.onCommonSetup()

        RemoteControl.register()
        registerClientBedrockModels()
        triggerInit()
        callInits()
        ModWorldgen.register()
        BoobyTrapBlock.registerEvents()
        HighEnergyExplosivesBlock.registerEvents()
        CustomEventHandler.register()
        TestLoader.register()
        if (TaczCompat.isCompatible()) {
            TACZGunEventHandler.registerEvents()
        } else if (TaczCompat.isLoaded()) {
            LOGGER.warn(
                "Unsupported TACZ Fabric version; integration disabled (supported: {})",
                TaczCompat.SUPPORTED_VERSION
            )
        }

        NetworkRegistry.register()
        ServerConfigSync.register()
        ModSyncedCapabilities.register()
        DataLoader.register()
        ServerVehicleModelResourceEvents.register()
        WreckageLootDataManager.register()
        ModLootModifier.register()
        FastThrowableProjectile.init()
        FastProjectileManualTicker.register()
        FoodRainHandler.register()
        MeleeHarvest.register()
        TraumaMobEffect.registerEvents()
        registerLivingEvents()

        ContainerBlockItem.registerContainers()
        ModCapabilities.init()
        CustomData.load()
        CommandRegister.register()
        ModCommandArguments.init()
        ContainerDataManager.register()
        ChunkPosSavedData.register()
        TDMSavedData.register()
        ModVersionEventHandler.register()
        ServerSyncedEntityHandler.register()
        ProjectileChunkSavedData.register()

        registerDataTickets()
        registerServerLifecycle()
        registerTicks()
        val physicsEvent = RegisterVehiclePhysicsEvent()
        FabricLoader.getInstance().invokeEntrypoints(
            "superbwarfare:vehicle_physics", RegisterVehiclePhysicsEvent.Listener::class.java
        ) { it.register(physicsEvent) }
        ModGameRules.bootstrap()
        TurretTargetConditionRegistry.bootstrap()
    }

    private fun registerClientBedrockModels() {
        if (FabricLoader.getInstance().environmentType == EnvType.CLIENT) {
            BedrockModelLoader.init()
        }
    }

    private fun triggerInit() {
        ForgeConfigRegistry.INSTANCE.register(MODID, ModConfig.Type.COMMON, CommonConfig.init())
        ForgeConfigRegistry.INSTANCE.register(MODID, ModConfig.Type.SERVER, ServerConfig.init())

        ModItems.init()
        ModItems.registerDispenserBehavior()

        if (FabricLoader.getInstance().environmentType == EnvType.CLIENT) {
            SoundLimit.init()
        }
    }

    private fun callInits() {
        ModBlocks.init()
        ModBlockEntities.init()
        ModEntities.init()
        ModMenuTypes.init()
        ModSounds.init()
        ModMobEffects.init()
        ModParticleTypes.init()
        ModPotions.init()
        ModPotionRecipes.register()
        ModRecipes.init()
        ModAttributes.init()
        ModCommandArguments.init()
        ModTabs.init()
        ModPerks.init()
        PlayerXpChangeCallback.EVENT.register(PlayerEventHandler::onXpChange)
        LootingLevelCallback.EVENT.register(PowerfulAttraction::onLootingLevel)
        ServerLivingEntityEvents.ALLOW_DEATH.register(TargetEntity::onTargetDown)
        ServerLivingEntityEvents.ALLOW_DEATH.register(DPSGeneratorEntity::onDPSGeneratorDown)
        BattleOfWits.register()
        ModVillagers.init()
        ModSerializers.init()
        ModDamageTypes.init()
        CriteriaRegister.setup()
        registerCommonEvents()
        ModTags.init()
    }

    private fun registerCommonEvents() {
        LeftClickBlockCallback.EVENT.register(ShelfBlock::onLeftClick)
        AttackBlockCallback.EVENT.register { player, level, _, pos, face ->
            if (!level.isClientSide) {
                InteractionResult.PASS
            } else {
                val event = LeftClickBlockCallback.Event(
                    player, pos, face, ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK
                )
                LeftClickBlockCallback.EVENT.invoker().onLeftClick(event)
                if (event.isCanceled) InteractionResult.CONSUME else InteractionResult.PASS
            }
        }
        UseBlockCallback.EVENT.register(ShelfBlock::onRightClick)
        UseBlockCallback.EVENT.register { player, level, _, hit ->
            LivingEventHandler.onRightClickBlock(player, level, hit.blockPos)
        }

        val respawnMeleePhase = loc("respawn_melee")
        AttackEntityCallback.EVENT.addPhaseOrdering(respawnMeleePhase, Event.DEFAULT_PHASE)
        AttackEntityCallback.EVENT.register(respawnMeleePhase) { player, _, _, _, _ ->
            if (PlayerEventHandler.blockRespawnMeleeAttack(player)) InteractionResult.FAIL else InteractionResult.PASS
        }
        LivingAttackCallback.EVENT.addPhaseOrdering(respawnMeleePhase, Event.DEFAULT_PHASE)
        LivingAttackCallback.EVENT.register(respawnMeleePhase) { _, source, _ ->
            !PlayerEventHandler.blockRespawnMeleeDamage(source)
        }

        PlayerMenuOpenedCallback.EVENT.register { player, menu ->
            if (menu is EnergyMenu) menu.onOpened(player)
        }

        ServerPlayConnectionEvents.DISCONNECT.register { handler, _ ->
            ContinuousFire.logout(handler.player)
            HitboxHelperEventHandler.onPlayerLoggedOut(handler.player)
        }

        ServerPlayerEvents.AFTER_RESPAWN.register { _, player, alive ->
            PlayerEventHandler.onPlayerRespawned(player, alive)
        }

        ServerLivingEntityEvents.AFTER_DEATH.register { entity, _ ->
            if (entity is ServerPlayer) PlayerEventHandler.onPlayerDeath(entity)
        }

        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register { player, _, _ ->
            PlayerEventHandler.onPlayerChangedDimension(player)
            HitboxHelperEventHandler.onPlayerChangedDimension(player)
        }

        ServerEntityEvents.EQUIPMENT_CHANGE.register(LivingEventHandler::handleChangeSlot)

        AttackEntityCallback.EVENT.register { player, _, _, entity, _ ->
            when (val item = player.mainHandItem.item) {
                is BeastItem -> BeastItem.onLeftClickEntity(player.mainHandItem, player, entity)
            }
            PlayerEventHandler.onAttackEntity(player, entity)
            InteractionResult.PASS
        }
    }

    private fun registerServerLifecycle() {
        ServerLifecycleEvents.SERVER_STARTING.register { serverInstance = it }
        ServerLifecycleEvents.SERVER_STOPPING.register { ContinuousFire.shutdown() }
        ServerLifecycleEvents.SERVER_STOPPING.register { serverInstance = null }
        VehiclePhysicsLifecycleEvents.register()
        val joinPhase = loc("moving_platform_join")
        ServerEntityJoinCallback.EVENT.addPhaseOrdering(joinPhase, Event.DEFAULT_PHASE)
        ServerEntityJoinCallback.EVENT.register(joinPhase) { entity, _ ->
            val vehicle = entity as? VehicleEntity ?: return@register
            val level = vehicle.level() as? ServerLevel ?: return@register
            MovingPlatformCompat.placeVehicle(vehicle, level)
        }
        ServerEntityJoinCallback.EVENT.register(EntityUseGunEventHandler::entityJoin)
        TowEvents.register()
        ServerEntityEvents.ENTITY_UNLOAD.register { entity, _ ->
            VehiclePhysicsLifecycleEvents.onEntityUnload(entity)
            if (entity is SmokeDecoyEntity) entity.onRemovedFromWorld()
        }
        ServerEntityEvents.ENTITY_LOAD.register { entity, world ->
            VehiclePhysicsLifecycleEvents.onEntityLoad(entity)
            if (entity is MediumRocketEntity) entity.onAddedToWorld(world)
            if (entity is SmokeDecoyEntity) entity.onAddedToWorld()
        }
        ServerEntityEvents.ENTITY_LOAD.register { entity, world -> SmokeDecoyTracker.track(world, entity) }
        ServerEntityEvents.ENTITY_UNLOAD.register { entity, world -> SmokeDecoyTracker.untrack(world, entity) }
        ServerWorldEvents.UNLOAD.register { _, world ->
            SpatialAudio.unload(world)
            SmokeDecoyTracker.clear(world)
            EntitySnapshotCache.clear(world)
        }
    }

    private fun registerLivingEvents() {
        val largeVehiclePhase = loc("include_large_vehicles")
        ExplosionDetonateCallback.EVENT.addPhaseOrdering(largeVehiclePhase, Event.DEFAULT_PHASE)
        ExplosionDetonateCallback.EVENT.register(largeVehiclePhase, LivingEventHandler::includeLargeVehicles)
        ExplosionDetonateCallback.EVENT.register { _, explosion, entities ->
            LivingEventHandler.onExplosionDetonate(explosion, entities)
        }

        LivingAttackCallback.EVENT.register { entity, source, amount ->
            val attacker = source.directEntity as? LivingEntity
            (attacker == null || !ShockMobEffect.shouldCancelDamage(attacker)) &&
                    !LivingEventHandler.onEntityAttacked(entity, source, amount)
        }
        LivingFallCallback.EVENT.register(LivingEventHandler::onEntityFall)
        LivingFallCallback.EVENT.register(LivingFallCallback.LOWEST_PHASE, ContinuousFire::fall)
        LivingHurtCallback.EVENT.register(LivingEventHandler::onEntityHurt)
        LivingHurtCallback.EVENT.register(ShieldHandler::onEntityHurt)
        LivingHurtCallback.EVENT.register(LivingEventHandler::captureMeleeAbsorption)
        LivingDamageCallback.EVENT.register(LivingEventHandler::onMeleeDamage)
        LivingDeathCallback.EVENT.register { event ->
            if (!event.entity.level().isClientSide) {
                LivingEventHandler.onEntityDeath(event.entity, event.source)
            }
        }
        LivingDeathCallback.EVENT.register(LivingDeathCallback.LOWEST_PHASE, PowerfulAttraction::onLivingDeath)
        LivingDropsCallback.EVENT.register { event ->
            LivingEventHandler.onLivingDrops(event.entity, event.source, event.drops)
        }
        LivingDropsCallback.EVENT.register(PowerfulAttraction::onLivingDrops)
        LivingExperienceDropCallback.EVENT.register(PowerfulAttraction::onLivingExperienceDrop)
        LivingExperienceDropCallback.EVENT.register { event ->
            if (LivingEventHandler.onLivingExperienceDrop(event.entity, event.attackingPlayer, event.droppedExperience)) {
                event.isCanceled = true
            }
        }
        MobEffectAddedCallback.EVENT.register { entity, instance, source ->
            BurnMobEffect.onBurnAdded(entity, instance, source)
            PhosphorusFireMobEffect.onPhosphorusFireAdded(entity, instance, source)
            ShockMobEffect.onShockAdded(entity, instance, source)
        }
        MobEffectRemovedCallback.EVENT.register { entity, instance ->
            BurnMobEffect.onBurnRemoved(entity, instance)
            PhosphorusFireMobEffect.onPhosphorusFireRemoved(entity, instance)
            ShockMobEffect.onShockRemoved(entity, instance)
        }
        LivingTickCallback.EVENT.register(BurnMobEffect::onLivingTick)
        LivingTickCallback.EVENT.register(ShockMobEffect::onLivingTick)
    }

    private fun registerTicks() {
        ServerTickEvents.END_WORLD_TICK.register(SpatialAudio::tick)
        ServerTickEvents.START_SERVER_TICK.register { _ -> GunEventHandler.onServerTick() }
        ServerTickEvents.END_SERVER_TICK.register { ContinuousFire.tick() }
        ServerTickEvents.END_SERVER_TICK.register(TurretTargetingService::onServerTick)
        ServerTickEvents.END_SERVER_TICK.register { server ->
            tickServer()

            for (player in server.playerList.players) {
                HitboxHelperEventHandler.onPlayerTick(player)
            }
        }
    }

    private fun registerDataTickets() {
        FuMO25BlockEntity.FUMO25_TICK = GeckoLibUtil.addDataTicket(
            SerializableDataTicket.ofInt(loc("fumo25_tick"))
        )
    }

    companion object {
        const val MODID = "superbwarfare"
        const val ATTRIBUTE_MODIFIER = "superbwarfare_attribute_modifier"

        @JvmField
        val LOGGER: Logger = LogManager.getLogger(Mod::class.java)

        @JvmStatic
        fun loc(path: String): ResourceLocation = rl(MODID, path)

        @JvmStatic
        fun mcloc(path: String): ResourceLocation = rl(ResourceLocation.DEFAULT_NAMESPACE, path)

        @JvmStatic
        fun rl(namespace: String, path: String): ResourceLocation =
            ResourceLocation(namespace, path)

        @JvmStatic
        fun rl(location: String): ResourceLocation = ResourceLocation(location)

        private var serverInstance: MinecraftServer? = null
        private val SERVER_QUEUE = ConcurrentLinkedQueue<Task>()
        private val CLIENT_QUEUE = ConcurrentLinkedQueue<Task>()

        @JvmStatic
        fun getServer(): MinecraftServer? = serverInstance

        @JvmStatic
        fun queueServerWork(tick: Int, action: Runnable) {
            SERVER_QUEUE.add(AbstractMap.SimpleEntry(action, tick))
        }

        @JvmStatic
        fun queueClientWork(tick: Int, action: Runnable) {
            CLIENT_QUEUE.add(AbstractMap.SimpleEntry(action, tick))
        }

        @JvmStatic
        fun tickServer() {
            executeWork(SERVER_QUEUE)
        }

        @JvmStatic
        fun tickClient() {
            executeWork(CLIENT_QUEUE)
        }

        private fun executeWork(workQueue: MutableCollection<Task>) {
            val actions = workQueue
                .onEach { it.setValue(it.value - 1) }
                .filter { it.value <= 0 }
                .toSet()

            actions.forEach { it.key.run() }
            workQueue.removeAll(actions)
        }
    }
}
