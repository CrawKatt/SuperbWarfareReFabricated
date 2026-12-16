package com.atsuishio.superbwarfare.gametest.mixin;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestRegistry;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Method;
import java.util.Arrays;

@Mixin(GameTestRegistry.class)
public abstract class GameTestRegistryMixin {
    @Inject(method = "register(Ljava/lang/reflect/Method;)V", at = @At("HEAD"), cancellable = true)
    private static void superbwarfare$filterNamespaces(Method method, CallbackInfo ci) {
        if (!method.getDeclaringClass().getPackageName().equals("com.atsuishio.superbwarfare.gametest")) return;
        GameTest test = method.getAnnotation(GameTest.class);
        if (test == null) return;

        String namespaces = System.getProperty("superbwarfare.gameTestNamespaces", "superbwarfare");
        String namespace = new ResourceLocation(test.template()).getNamespace();
        if (!Arrays.asList(namespaces.split(",")).contains(namespace)) ci.cancel();
    }
}
