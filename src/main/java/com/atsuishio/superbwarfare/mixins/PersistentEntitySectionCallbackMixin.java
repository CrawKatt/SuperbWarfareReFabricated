package com.atsuishio.superbwarfare.mixins;

import com.atsuishio.superbwarfare.event.custom.EntityEnteringSectionCallback;
import net.minecraft.core.SectionPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.entity.EntityAccess;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.world.level.entity.PersistentEntitySectionManager$Callback")
public abstract class PersistentEntitySectionCallbackMixin {
    @Shadow @Final private EntityAccess entity;
    @Shadow private long currentSectionKey;

    @Inject(method = "onMove", at = @At(value = "FIELD", opcode = Opcodes.PUTFIELD,
            target = "Lnet/minecraft/world/level/entity/PersistentEntitySectionManager$Callback;currentSectionKey:J"))
    private void superbwarfare$onEnteringSection(CallbackInfo ci) {
        if (entity instanceof Entity target) {
            EntityEnteringSectionCallback.EVENT.invoker().onEnteringSection(target, currentSectionKey, SectionPos.asLong(target.blockPosition()));
        }
    }
}
