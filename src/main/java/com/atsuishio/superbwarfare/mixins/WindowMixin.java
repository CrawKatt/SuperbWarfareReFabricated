package com.atsuishio.superbwarfare.mixins;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.platform.Window;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWErrorCallback;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Forge's early window creates the highest available context; vanilla pins core 3.2, below what LumenFX lights need.
@Mixin(Window.class)
public class WindowMixin {
    private static final int[][] SUPERBWARFARE$CONTEXT_VERSIONS = {
            {4, 6}, {4, 5}, {4, 4}, {4, 3}, {4, 2}, {4, 1}, {4, 0}, {3, 3}
    };

    @WrapOperation(method = "<init>", at = @At(value = "INVOKE",
            target = "Lorg/lwjgl/glfw/GLFW;glfwCreateWindow(IILjava/lang/CharSequence;JJ)J", remap = false))
    private long superbwarfare$createHighestContext(int width, int height, CharSequence title, long monitor, long share,
                                                   Operation<Long> original) {
        // The boot callback crashes on any GLFW error, including an unsupported version attempt.
        GLFWErrorCallback bootCallback = GLFW.glfwSetErrorCallback(null);
        try {
            for (int[] version : SUPERBWARFARE$CONTEXT_VERSIONS) {
                GLFW.glfwWindowHint(GLFW.GLFW_CONTEXT_VERSION_MAJOR, version[0]);
                GLFW.glfwWindowHint(GLFW.GLFW_CONTEXT_VERSION_MINOR, version[1]);
                long window = original.call(width, height, title, monitor, share);
                if (window != 0L) {
                    return window;
                }
            }
        } finally {
            GLFW.glfwSetErrorCallback(bootCallback);
        }
        GLFW.glfwWindowHint(GLFW.GLFW_CONTEXT_VERSION_MAJOR, 3);
        GLFW.glfwWindowHint(GLFW.GLFW_CONTEXT_VERSION_MINOR, 2);
        return original.call(width, height, title, monitor, share);
    }
}
