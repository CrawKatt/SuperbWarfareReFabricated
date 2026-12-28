package com.atsuishio.superbwarfare.mixins.plugin;

import com.atsuishio.superbwarfare.compat.tacz.TaczCompat;
import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

public class MixinPlugin implements IMixinConfigPlugin {

    @Override
    public void onLoad(String mixinPackage) {

    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (mixinClassName.equals("com.atsuishio.superbwarfare.mixins.ClipContextMixin") && FabricLoader.getInstance().isModLoaded("porting_lib_base")) return false;
        if (mixinClassName.contains(".tacz.")) return TaczCompat.isCompatible();
        if (mixinClassName.contains(".mixins.jade.")) {
            return getClass().getClassLoader().getResource(targetClassName.replace('.', '/') + ".class") != null;
        }
        return true;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {

    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {

    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {

    }
}
