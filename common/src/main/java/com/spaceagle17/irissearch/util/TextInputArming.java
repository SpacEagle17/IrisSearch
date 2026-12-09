package com.spaceagle17.irissearch.util;

import com.spaceagle17.irissearch.ReflectionUtils;

import java.lang.reflect.Method;

// MC 26.3+ only starts SDL text input once an EditBox is focused, which drops the first typed character of type to searcj
public final class TextInputArming {
    private static boolean resolved;
    private static Object textInputManager;
    private static Method startTextInput;
    private static Method stopTextInput;

    private TextInputArming() {
    }

    public static void arm(Object owner) {
        invoke(true, owner);
    }

    public static void disarm(Object owner) {
        invoke(false, owner);
    }

    private static void invoke(boolean start, Object owner) {
        if (!resolved) {
            resolve();
        }
        if (textInputManager == null) {
            return;
        }
        try {
            (start ? startTextInput : stopTextInput).invoke(textInputManager, owner);
        } catch (Throwable t) {
            textInputManager = null;
        }
    }

    private static void resolve() {
        resolved = true;
        Object minecraft = ReflectionUtils.invokeMethod("net.minecraft.client.Minecraft", "getInstance", new Class<?>[]{});
        Object manager = minecraft == null ? null : ReflectionUtils.invokeMethod(minecraft, "textInputManager", new Class<?>[]{});
        if (manager == null) {
            return;
        }
        Method start = ReflectionUtils.findMethod(manager.getClass(), "startTextInput", Object.class);
        Method stop = ReflectionUtils.findMethod(manager.getClass(), "stopTextInput", Object.class);
        if (start != null && stop != null) {
            startTextInput = start;
            stopTextInput = stop;
            textInputManager = manager;
        }
    }
}
