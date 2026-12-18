package com.atsuishio.superbwarfare;

import cn.sh1rocu.simplebedrockmodel.api.event.RenderTickEvent;
import com.atsuishio.superbwarfare.client.ClientRenderHandler;
import com.atsuishio.superbwarfare.client.camera.VehicleBoneCamera;
import com.atsuishio.superbwarfare.client.DataDumpChatHandler;
import com.atsuishio.superbwarfare.client.MouseMovementHandler;
import com.atsuishio.superbwarfare.client.ParachuteVisibilityHandler;
import com.atsuishio.superbwarfare.client.language.ClientLanguageGetter;
import com.atsuishio.superbwarfare.client.lighting.ClientLightingHandler;
import com.atsuishio.superbwarfare.client.map.TacticalMapChunkListener;
import com.atsuishio.superbwarfare.client.model.DragonTeethObjModelLoader;
import com.atsuishio.superbwarfare.client.PoseTool;
import com.atsuishio.superbwarfare.client.overlay.OverlayTraceHandler;
import com.atsuishio.superbwarfare.client.renderer.entity.VehicleLaserEffect;
import com.atsuishio.superbwarfare.client.renderer.special.ContainerBlockPreview;
import com.atsuishio.superbwarfare.client.renderer.special.LightningArcRenderer;
import com.atsuishio.superbwarfare.client.renderer.SyncedEntityWorldRenderer;
import com.atsuishio.superbwarfare.client.renderer.gun.StaticGunRenderer;
import com.atsuishio.superbwarfare.client.renderer.ModParticleRenderTypes;
import com.atsuishio.superbwarfare.client.renderer.scope.ScopeLensShader;
import com.atsuishio.superbwarfare.client.renderer.scope.ScopeThermalRenderer;
import com.atsuishio.superbwarfare.client.renderer.curio.ParachuteRenderer;
import com.atsuishio.superbwarfare.client.renderer.special.TowingChainRenderer;
import com.atsuishio.superbwarfare.client.screens.FuMO25ScreenHelper;
import com.atsuishio.superbwarfare.client.screens.SnapshotWarningScreen;
import com.atsuishio.superbwarfare.client.vehicle.VehicleBoneSyncClient;
import com.atsuishio.superbwarfare.config.ClientConfig;
import com.atsuishio.superbwarfare.compat.acceleratedrendering.AcceleratedRenderingCompat;
import com.atsuishio.superbwarfare.compat.controllable.ControllableCompatHolder;
import com.atsuishio.superbwarfare.data.DataLoader;
import com.atsuishio.superbwarfare.entity.projectile.SmokeDecoyEntity;
import com.atsuishio.superbwarfare.event.ClientEventHandler;
import com.atsuishio.superbwarfare.event.ClientMouseHandler;
import com.atsuishio.superbwarfare.event.custom.ComputeCameraAnglesCallback;
import com.atsuishio.superbwarfare.event.custom.RenderLevelStageCallback;
import com.atsuishio.superbwarfare.event.custom.ClientLevelLifecycleCallback;
import com.atsuishio.superbwarfare.client.VehiclePresentationTick;
import com.atsuishio.superbwarfare.client.debug.TrackedTerrainDebugRenderer;
import com.atsuishio.superbwarfare.physics.VehiclePhysics;
import com.atsuishio.superbwarfare.physics.VsVehicleEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import com.atsuishio.superbwarfare.event.KillMessageHandler;
import com.atsuishio.superbwarfare.entity.vehicle.base.ArtilleryEntity;
import com.atsuishio.superbwarfare.init.ModBlocks;
import com.atsuishio.superbwarfare.init.ModEntityRenderers;
import com.atsuishio.superbwarfare.init.ModKeyMappings;
import com.atsuishio.superbwarfare.init.ModParticles;
import com.atsuishio.superbwarfare.init.ModProperties;
import com.atsuishio.superbwarfare.init.ModScreens;
import com.atsuishio.superbwarfare.init.ModSoundInstances;
import com.atsuishio.superbwarfare.item.projectile.PotionMortarShellItem;
import com.atsuishio.superbwarfare.tools.ResourceOnceLogger;
import fuzs.forgeconfigapiport.api.config.v2.ForgeConfigRegistry;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.rendering.v1.CoreShaderRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.ResourcePackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraftforge.fml.config.ModConfig;

public class ClientMod implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        ModParticleRenderTypes.INSTANCE.register();
        CoreShaderRegistrationCallback.EVENT.register(ScopeLensShader.INSTANCE::onRegisterShaders);
        CoreShaderRegistrationCallback.EVENT.register(ScopeThermalRenderer.INSTANCE::onRegisterShaders);
        CoreShaderRegistrationCallback.EVENT.register(ClientRenderHandler::registerShaders);
        DragonTeethObjModelLoader.register();
        registerBuiltinResourcePacks();

        ForgeConfigRegistry.INSTANCE.register(Mod.MODID, ModConfig.Type.CLIENT, ClientConfig.init());
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.BARBED_WIRE, RenderType.cutout());
        ModScreens.INSTANCE.register();
        ModEntityRenderers.init();
        ModKeyMappings.init();
        ModProperties.init();
        ModParticles.init();
        DataLoader.registerClient();
        ClientRenderHandler.registerPerkHudRules();

        ClientLanguageGetter.register();
        ResourceOnceLogger.register();
        ClientRenderHandler.registerLayer();
        ClientRenderHandler.registerRenderers();
        ClientRenderHandler.registerOverlays();
        ClientRenderHandler.registerTooltip();
        ClientRenderHandler.onClientSetup();
        ClientRenderHandler.registerItemDecorations();
        PotionMortarShellItem.registerColorHandler();
        ParachuteRenderer.onRenderLevelStage();
        ParachuteVisibilityHandler.INSTANCE.register();
        ContainerBlockPreview.init();
        SnapshotWarningScreen.register();

        MouseMovementHandler.init();
        ClientLightingHandler.register();
        PoseTool.INSTANCE.init();
        // 加速渲染是可选客户端模组；这里只探一次"它在不在"，不在的话整条兼容路径都不会被走到
        AcceleratedRenderingCompat.INSTANCE.init();
        ControllableCompatHolder.registerClientBindings();
        ModSoundInstances.init();
        ClientEventHandler.register();
        WorldRenderEvents.AFTER_ENTITIES.addPhaseOrdering(Event.DEFAULT_PHASE, RenderLevelStageCallback.LOWEST_PHASE);
        WorldRenderEvents.AFTER_ENTITIES.register(RenderLevelStageCallback.LOWEST_PHASE, context -> {
            var renderer = context.worldRenderer();
            var event = new RenderLevelStageCallback.Context(
                    RenderLevelStageCallback.Context.Stage.AFTER_ENTITIES, renderer, context.matrixStack(),
                    context.projectionMatrix(), renderer.ticks, context.tickDelta(), context.camera(), context.frustum());
            RenderLevelStageCallback.EVENT.invoker().onRenderLevelStage(event);
        });
        ComputeCameraAnglesCallback.EVENT.register(event -> {
            ClientMouseHandler.handleClientTick(event.getCamera(), (float) event.getPartialTick());
            var context = new ClientEventHandler.CameraAnglesContext(
                    event.getCamera(), event.getPartialTick(), event.getYaw(), event.getPitch(), event.getRoll());
            ClientEventHandler.computeCameraAngles(context);
            event.setYaw(context.getYaw());
            event.setPitch(context.getPitch());
            event.setRoll(context.getRoll());
        });
        VehicleBoneCamera.register();
        DataDumpChatHandler.register();
        TacticalMapChunkListener.register();
        SyncedEntityWorldRenderer.register();
        StaticGunRenderer.register();
        LightningArcRenderer.register();
        VehicleLaserEffect.register();
        TowingChainRenderer.register();
        OverlayTraceHandler.register();
        RenderLevelStageCallback.EVENT.register(TrackedTerrainDebugRenderer::onRender);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> TrackedTerrainDebugRenderer.onLogout());
        ClientLevelLifecycleCallback.LOAD.register((client, level) -> VehiclePhysics.INSTANCE.onLevelLoad(level));
        ClientEntityEvents.ENTITY_UNLOAD.register((entity, world) -> {
            VehiclePhysics.INSTANCE.leave(entity);
            if (entity instanceof SmokeDecoyEntity smoke) smoke.onRemovedFromWorld();
        });
        ClientEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            VehiclePhysics.INSTANCE.join(entity);
            if (entity instanceof SmokeDecoyEntity smoke) smoke.onAddedToWorld();
            if (entity instanceof ArtilleryEntity artillery) {
                artillery.initializeShootVector();
            }
        });

        registerClientTicks();
    }

    private static void registerClientTicks() {
        var vehiclePresentation = Mod.loc("vehicle_presentation");
        RenderTickEvent.EVENT.addPhaseOrdering(vehiclePresentation, Event.DEFAULT_PHASE);
        RenderTickEvent.EVENT.register(vehiclePresentation, VehiclePresentationTick::onRenderTick);
        ClientTickEvents.START_CLIENT_TICK.addPhaseOrdering(vehiclePresentation, Event.DEFAULT_PHASE);
        ClientTickEvents.START_CLIENT_TICK.register(vehiclePresentation, VehiclePresentationTick::advance);
        ClientTickEvents.END_WORLD_TICK.register(world -> {
            VsVehicleEvents.INSTANCE.tick(world);
            VehiclePhysics.INSTANCE.retryFailedCloses();
        });
        ClientTickEvents.START_CLIENT_TICK.register(ClientMouseHandler::handleClientTickStart);
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            Mod.tickClient();
            ClientEventHandler.handleClientTick();
            KillMessageHandler.onClientTick();
            FuMO25ScreenHelper.onClientTick();
        });
        ClientTickEvents.END_CLIENT_TICK.register(VehicleBoneSyncClient::onClientTick);
    }

    private static void registerBuiltinResourcePacks() {
        FabricLoader.getInstance().getModContainer(Mod.MODID).ifPresent(container ->
                ResourceManagerHelper.registerBuiltinResourcePack(
                        Mod.loc("sbw_legacy"),
                        container,
                        Component.translatable("pack.superbwarfare.sbw_legacy"),
                        ResourcePackActivationType.NORMAL
                )
        );
    }
}
