package com.pathkindled.client.combat;

import com.mojang.logging.LogUtils;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import net.neoforged.fml.ModList;

public final class ShaderPacks {
    private static final MethodHandle IN_USE = find("isShaderPackInUse"), SHADOWS = find("isRenderingShadowPass");

    private ShaderPacks() {}

    public static boolean inUse() {
        return ask(IN_USE);
    }

    static boolean isShadowPass() {
        return ask(SHADOWS);
    }

    private static boolean ask(MethodHandle question) {
        if (question == null) {
            return false;
        }
        try {
            return (boolean) question.invokeExact();
        } catch (Throwable problem) {
            return false;
        }
    }

    private static MethodHandle find(String question) {
        if (!ModList.get().isLoaded("iris")) {
            return null;
        }
        try {
            Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            MethodHandles.Lookup lookup = MethodHandles.publicLookup();
            Object iris = lookup.findStatic(api, "getInstance", MethodType.methodType(api))
                    .invoke();
            return lookup.findVirtual(api, question, MethodType.methodType(boolean.class))
                    .bindTo(iris);
        } catch (Throwable problem) {
            LogUtils.getLogger().warn("Could not find {} in the Iris API", question, problem);
            return null;
        }
    }
}
