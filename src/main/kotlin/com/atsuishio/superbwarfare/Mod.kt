package com.atsuishio.superbwarfare

import com.atsuishio.superbwarfare.init.ModCapabilities

import com.atsuishio.superbwarfare.capability.player.PlayerVariable
import com.atsuishio.superbwarfare.command.CommandRegister
import com.atsuishio.superbwarfare.api.event.RegisterVehiclePhysicsEvent
import com.atsuishio.superbwarfare.api.event.SuperbWarfareEvents
import com.atsuishio.superbwarfare.compat.movingplatform.MovingPlatformCompat
import com.atsuishio.superbwarfare.compat.tacz.TACZGunEventHandler
import com.atsuishio.superbwarfare.compat.thermoo.ThermooCompatHandler
import com.atsuishio.superbwarfare.config.CLIENT_CONFIG
import com.atsuishio.superbwarfare.config.COMMON_CONFIG
import com.atsuishio.superbwarfare.block.BoobyTrapBlock
import com.atsuishio.superbwarfare.block.HighEnergyExplosivesBlock
import com.atsuishio.superbwarfare.config.ServerConfigSync
import com.atsuishio.superbwarfare.config.SERVER_CONFIG
import com.atsuishio.superbwarfare.data.CustomData
import com.atsuishio.superbwarfare.data.DataLoader
import com.atsuishio.superbwarfare.data.attachment.AvailableAttachments
import com.atsuishio.superbwarfare.data.container.ContainerDataManager
import com.atsuishio.superbwarfare.data.gun.melee.MeleeHarvest
import com.atsuishio.superbwarfare.data.loot.WreckageLootDataManager
import com.atsuishio.superbwarfare.event.CustomEventHandler
import com.atsuishio.superbwarfare.event.EntityUseGunEventHandler
import com.atsuishio.superbwarfare.event.custom.EntityJoinLevelCallback
import com.atsuishio.superbwarfare.physics.towing.TowEvents
import com.atsuishio.superbwarfare.event.HitboxHelperEventHandler
import com.atsuishio.superbwarfare.event.ModVersionEventHandler
import com.atsuishio.superbwarfare.event.PlayerEventHandler
import com.atsuishio.superbwarfare.entity.projectile.FastProjectileManualTicker
import com.atsuishio.superbwarfare.entity.projectile.MediumRocketEntity
import com.atsuishio.superbwarfare.entity.vehicle.remote.RemoteControl
import com.atsuishio.superbwarfare.entity.vehicle.ai.targeting.EntitySnapshotCache
import com.atsuishio.superbwarfare.entity.vehicle.ai.targeting.SmokeDecoyTracker
import com.atsuishio.superbwarfare.entity.vehicle.ai.targeting.TurretTargetConditionRegistry
import com.atsuishio.superbwarfare.entity.vehicle.base.VehicleEntity
import com.atsuishio.superbwarfare.init.*
import com.atsuishio.superbwarfare.item.container.ContainerBlockItem
import com.atsuishio.superbwarfare.item.misc.TowBarItem
import com.atsuishio.superbwarfare.item.misc.TowlineItem
import com.atsuishio.superbwarfare.item.trinket.IffItem
import com.atsuishio.superbwarfare.mobeffect.PhosphorusFireMobEffect
import com.atsuishio.superbwarfare.network.registerPayloads
import com.atsuishio.superbwarfare.network.turret.TurretTargetingService
import com.atsuishio.superbwarfare.perk.damage.BattleOfWits
import com.atsuishio.superbwarfare.recipe.ModPotionRecipes
import com.atsuishio.superbwarfare.resource.BedrockModelLoader
import com.atsuishio.superbwarfare.resource.model.ServerVehicleModelResourceEvents
import com.atsuishio.superbwarfare.sound.SpatialAudio
import com.atsuishio.superbwarfare.tiers.ModArmorMaterials
import com.atsuishio.superbwarfare.tools.FoodRainHandler
import com.atsuishio.superbwarfare.tools.ResourceOnceLogger
import com.atsuishio.superbwarfare.tools.registerMinecraftUtil
import com.atsuishio.superbwarfare.world.saveddata.ChunkPosSavedData
import com.atsuishio.superbwarfare.world.saveddata.ProjectileChunkSavedData
import com.atsuishio.superbwarfare.world.saveddata.TDMSavedData
import fuzs.forgeconfigapiport.fabric.api.neoforge.v4.NeoForgeConfigRegistry
import net.fabricmc.api.EnvType
import net.fabricmc.api.ModInitializer
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents
import com.atsuishio.superbwarfare.data.gun.ContinuousFire
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents
import net.fabricmc.fabric.api.resource.ResourceManagerHelper
import net.fabricmc.fabric.api.resource.ResourcePackActivationType
import net.fabricmc.loader.api.FabricLoader
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import net.minecraft.server.level.ServerLevel
import net.neoforged.fml.config.ModConfig
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger
import java.util.AbstractMap
import java.util.concurrent.ConcurrentLinkedQueue

private typealias Task = AbstractMap.SimpleEntry<Runnable, Int>

class Mod : ModInitializer {
    override fun onInitialize() {
        LOGGER.info("Initializing Superb Warfare (Fabric)")

        registerClientBedrockModels()
        triggerInit()
        callInits()
        ModWorldGen.init()
        CustomEventHandler.register()
        TestLoader.register()

        registerPayloads()
        ServerConfigSync.register()
        BoobyTrapBlock.register()
        HighEnergyExplosivesBlock.register()
        DataLoader.register()
        ServerVehicleModelResourceEvents.register()
        AvailableAttachments.TagsUpdatedListener.register()
        WreckageLootDataManager.register()
        ModLootModifier.init()
        IffItem.init()
        PlayerVariable.registerEvents()

        com.atsuishio.superbwarfare.physics.VehiclePhysicsLifecycleEvents.register()
        EntityJoinLevelCallback.EVENT.register { entity, _ ->
            val vehicle = entity as? VehicleEntity ?: return@register
            val level = vehicle.level() as? ServerLevel ?: return@register
            MovingPlatformCompat.placeVehicle(vehicle, level)
        }
        ContainerBlockItem.registerContainers()
        SuperbWarfareEvents.post(RegisterVehiclePhysicsEvent())
        EntityJoinLevelCallback.EVENT.register(EntityUseGunEventHandler::entityJoin)
        EntityJoinLevelCallback.EVENT.register(TowEvents::join)
        TowEvents.register()
        TowlineItem.init()
        TowBarItem.init()
        ProjectileChunkSavedData.init()
        ModCapabilities.init()
        CustomData.load()
        registerMinecraftUtil()

        CommandRegister.register()
        ContainerDataManager.register()
        ChunkPosSavedData.register()
        TDMSavedData.register()
        ModVersionEventHandler.register()
        ResourceOnceLogger.register()
        ThermooCompatHandler.init()
        registerBuiltinResourcePacks()
        registerTicks()
    }

    // Necessary for loading SBM models before common content initializes.
    private fun registerClientBedrockModels() {
        if (FabricLoader.getInstance().environmentType == EnvType.CLIENT) {
            BedrockModelLoader.init()
        }
    }

    private fun triggerInit() {
        ModPerks.init()
        ModDataComponents.init()
        ModItems.init()
        ModItems.registerDispenserBehavior()

        NeoForgeConfigRegistry.INSTANCE.register(MODID, ModConfig.Type.CLIENT, CLIENT_CONFIG)
        NeoForgeConfigRegistry.INSTANCE.register(MODID, ModConfig.Type.COMMON, COMMON_CONFIG)
        NeoForgeConfigRegistry.INSTANCE.register(MODID, ModConfig.Type.SERVER, SERVER_CONFIG)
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
        ModArmorMaterials.register()
        ModAttributes.init()
        ModCriteriaTriggers.init()
        ModCommandArguments.init()
        ModTabs.init()
        BattleOfWits.register()
        ModVillagers.init()
        ModSerializers.init()
        ModDamageTypes.init()
        RemoteControl.register()
        ModEventHandlers.init()
        if (TACZGunEventHandler.compatCondition()) {
            TACZGunEventHandler.register()
        }
        FastProjectileManualTicker.init()
        FoodRainHandler.register()
        MeleeHarvest.register()
        ModTags.init()
        ModGameRules.bootstrap()
        TurretTargetConditionRegistry.bootstrap()
        ServerEntityEvents.ENTITY_LOAD.register { entity, level ->
            SmokeDecoyTracker.track(level, entity)
            if (entity is MediumRocketEntity) entity.onAddedToLevel()
        }
        ServerEntityEvents.ENTITY_UNLOAD.register { entity, level -> SmokeDecoyTracker.untrack(level, entity) }
        ServerWorldEvents.UNLOAD.register { _, level ->
            SpatialAudio.unload(level)
            SmokeDecoyTracker.clear(level)
            EntitySnapshotCache.clear(level)
        }
    }

    private fun registerTicks() {
        ServerPlayConnectionEvents.DISCONNECT.register { handler, _ -> ContinuousFire.logout(handler.player) }
        ServerLifecycleEvents.SERVER_STOPPING.register { ContinuousFire.shutdown() }
        ServerTickEvents.END_WORLD_TICK.register(SpatialAudio::tick)
        ServerTickEvents.START_SERVER_TICK.register { server ->
            for (player in server.playerList.players) {
                ThermooCompatHandler.onPlayerInVehicle(player)
            }
        }

        ServerTickEvents.END_SERVER_TICK.register { server ->
            ContinuousFire.tick()
            tickServer()
            TurretTargetingService.onServerTick(server)

            for (player in server.playerList.players) {
                PlayerEventHandler.onPlayerTick(player)
                HitboxHelperEventHandler.onPlayerTick(player)
            }
        }
    }

    private fun registerBuiltinResourcePacks() {
        FabricLoader.getInstance().getModContainer(MODID).ifPresent { container ->
            ResourceManagerHelper.registerBuiltinResourcePack(
                loc("sbw_legacy"),
                container,
                Component.translatable("pack.superbwarfare.sbw_legacy"),
                ResourcePackActivationType.NORMAL
            )
        }
    }

    companion object {
        const val MODID: String = "superbwarfare"

        @JvmField
        val ATTRIBUTE_MODIFIER: ResourceLocation = loc("attribute_modifier")

        @JvmField
        val LOGGER: Logger = LogManager.getLogger(Mod::class.java)

        @JvmStatic
        fun loc(path: String): ResourceLocation = ResourceLocation.fromNamespaceAndPath(MODID, path)

        @JvmStatic
        fun mcloc(path: String): ResourceLocation = rl(ResourceLocation.DEFAULT_NAMESPACE, path)

        @JvmStatic
        fun rl(location: String): ResourceLocation = ResourceLocation.parse(location)

        @JvmStatic
        fun rl(namespace: String, path: String): ResourceLocation = ResourceLocation.fromNamespaceAndPath(namespace, path)

        private val SERVER_QUEUE = ConcurrentLinkedQueue<Task>()
        private val CLIENT_QUEUE = ConcurrentLinkedQueue<Task>()

        @JvmStatic
        fun queueServerWork(tick: Int, action: Runnable) {
            SERVER_QUEUE.add(AbstractMap.SimpleEntry(action, tick))
        }

        @JvmStatic
        fun queueClientWork(tick: Int, action: Runnable) {
            CLIENT_QUEUE.add(AbstractMap.SimpleEntry(action, tick))
        }

        @JvmStatic
        fun tickServer() = executeWork(SERVER_QUEUE)

        @JvmStatic
        fun tickClient() = executeWork(CLIENT_QUEUE)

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
