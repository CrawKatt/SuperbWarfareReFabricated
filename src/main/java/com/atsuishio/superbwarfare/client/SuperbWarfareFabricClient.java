package com.atsuishio.superbwarfare.client;

import com.atsuishio.superbwarfare.Mod;
import com.atsuishio.superbwarfare.client.language.ClientLanguageGetter;
import com.atsuishio.superbwarfare.client.DataDumpChatHandler;
import com.atsuishio.superbwarfare.client.map.TacticalMapChunkListener;
import com.atsuishio.superbwarfare.client.model.DragonTeethObjModelLoader;
import com.atsuishio.superbwarfare.client.overlay.FlashbangOverlay;
import com.atsuishio.superbwarfare.client.renderer.curio.ParachuteRenderer;
import com.atsuishio.superbwarfare.client.renderer.gun.StaticGunRenderer;
import com.atsuishio.superbwarfare.client.screens.FuMO25ScreenHelper;
import com.atsuishio.superbwarfare.client.renderer.special.ContainerBlockPreview;
import com.atsuishio.superbwarfare.client.renderer.entity.VehicleLaserEffect;
import com.atsuishio.superbwarfare.client.renderer.special.LightningArcRenderer;
import com.atsuishio.superbwarfare.client.renderer.special.TowingChainRenderer;
import com.atsuishio.superbwarfare.client.renderer.SyncedEntityWorldRenderer;
import com.atsuishio.superbwarfare.client.renderer.ModParticleRenderTypes;
import com.atsuishio.superbwarfare.client.renderer.scope.ScopeLensShader;
import com.atsuishio.superbwarfare.client.renderer.scope.ScopeThermalRenderer;
import com.atsuishio.superbwarfare.client.screens.SnapshotWarningScreen;
import com.atsuishio.superbwarfare.client.vehicle.VehicleBoneSyncClient;
import com.atsuishio.superbwarfare.compat.acceleratedrendering.AcceleratedRenderingCompat;
import com.atsuishio.superbwarfare.compat.controllable.ControllableCompatHolder;
import com.atsuishio.superbwarfare.data.DataLoader;
import com.atsuishio.superbwarfare.event.ClickEventHandler;
import com.atsuishio.superbwarfare.event.ClientEventHandler;
import com.atsuishio.superbwarfare.event.ClientMouseHandler;
import com.atsuishio.superbwarfare.event.KillMessageHandler;
import com.atsuishio.superbwarfare.event.custom.InteractionKeyMappingTriggeredCallback;
import com.atsuishio.superbwarfare.entity.vehicle.base.ArtilleryEntity;
import com.atsuishio.superbwarfare.init.*;
import com.atsuishio.superbwarfare.item.projectile.PotionMortarShellItem;
import com.atsuishio.superbwarfare.network.NetworkRegistryKt;
import com.atsuishio.superbwarfare.sound.SoundLimit;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import com.atsuishio.superbwarfare.physics.VehiclePhysicsLifecycleEvents;
import com.atsuishio.superbwarfare.client.debug.TrackedTerrainDebugRenderer;
import com.atsuishio.superbwarfare.event.custom.RenderFrameCallback;
import net.fabricmc.fabric.api.client.rendering.v1.CoreShaderRegistrationCallback;

public class SuperbWarfareFabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        DragonTeethObjModelLoader.register();
        ModScreens.init();
        ModEntityRenderers.init();
        ModKeyMappings.init();
        ModProperties.init();
        ModParticles.init();
        DataLoader.registerClient();

        ClientLanguageGetter.register();
        DataDumpChatHandler.register();
        ClientRenderHandler.registerLayer();
        ClientRenderHandler.registerRenderers();
        ClientRenderHandler.registerOverlays();
        ClientRenderHandler.registerTooltip();
        ClientLifecycleEvents.CLIENT_STARTED.register(client -> ClientRenderHandler.onClientSetup());
        ClientRenderHandler.registerItemDecorations();
        PotionMortarShellItem.registerColorHandler();
        ParachuteRenderer.onRenderLevelStage();
        ContainerBlockPreview.init();
        TowingChainRenderer.init();
        SyncedEntityWorldRenderer.init();
        ModParticleRenderTypes.init();
        ScopeLensShader.init();
        LightningArcRenderer.INSTANCE.register();
        VehicleLaserEffect.INSTANCE.register();
        StaticGunRenderer.INSTANCE.register();
        CoreShaderRegistrationCallback.EVENT.register(ScopeThermalRenderer.INSTANCE::onRegisterShaders);
        CoreShaderRegistrationCallback.EVENT.register(ClientRenderHandler::registerShaders);
        SnapshotWarningScreen.register();
        TacticalMapChunkListener.init();

        MouseMovementHandler.init();
        // 加速渲染是可选客户端模组；这里只探一次"它在不在"，不在的话整条兼容路径都不会被走到
        AcceleratedRenderingCompat.INSTANCE.init();
        ControllableCompatHolder.registerClientBindings();
        ModSoundInstances.init();
        SoundLimit.INSTANCE.init();
        RenderFrameCallback.EVENT.register(VehiclePresentationTick.INSTANCE::onRenderTick);
        RenderFrameCallback.EVENT.register(ClientGunLay.INSTANCE::frame);
        ClientTickEvents.START_CLIENT_TICK.register(client -> VehiclePresentationTick.INSTANCE.advance());
        ClientEventHandler.register();
        InteractionKeyMappingTriggeredCallback.EVENT.register(ClickEventHandler::stopSwing);
        FlashbangOverlay.INSTANCE.register();
        NetworkRegistryKt.registerClientReceivers();
        ClientEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            VehiclePhysicsLifecycleEvents.INSTANCE.onEntityLoad(entity);
            if (entity instanceof ArtilleryEntity artillery) {
                artillery.initializeShootVec();
            }
        });

        ClientEntityEvents.ENTITY_UNLOAD.register((entity, world) -> VehiclePhysicsLifecycleEvents.INSTANCE.onEntityUnload(entity));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> TrackedTerrainDebugRenderer.INSTANCE.onLogout());
        registerClientTicks();
    }

    private static void registerClientTicks() {
        ClientTickEvents.START_CLIENT_TICK.register(client -> ClientMouseHandler.handleClientTickStart());
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            Mod.tickClient();
            ClientEventHandler.handleClientTick();
            ClickEventHandler.onClientTick();
            VehicleBoneSyncClient.onClientTick();
            KillMessageHandler.onClientTick();
            FuMO25ScreenHelper.onClientTick();
        });
    }
}
