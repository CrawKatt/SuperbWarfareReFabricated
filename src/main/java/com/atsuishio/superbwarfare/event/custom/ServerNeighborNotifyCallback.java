package com.atsuishio.superbwarfare.event.custom;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

public interface ServerNeighborNotifyCallback {
    Event<ServerNeighborNotifyCallback> EVENT = EventFactory.createArrayBacked(
            ServerNeighborNotifyCallback.class,
            callbacks -> (level, pos) -> {
                for (var callback : callbacks) callback.onNeighborNotify(level, pos);
            }
    );

    void onNeighborNotify(ServerLevel level, BlockPos pos);
}
