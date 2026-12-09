package com.spaceagle17.irissearch.util;

import java.lang.reflect.Method;

public final class TypeToSearch {
    // From the https://wiki.libsdl.org/SDL3/SDL_Keycode docs
    private static final int SDLK_EXTENDED_MASK = 1 << 29;
    private static final int SDLK_SCANCODE_MASK = 1 << 30;

    private static TextKeyCheck check;

    private TypeToSearch() {
    }

    // Whether the key types a character on the user's keyboard layout
    public static boolean isTextKey(int key) {
        if (check == null) {
            check = createCheck();
        }
        try {
            return check.isTextKey(key);
        } catch (Throwable t) {
            return false;
        }
    }

    private static TextKeyCheck createCheck() {
        try {
            return usesSdl() ? createSdlCheck() : createGlfwCheck();
        } catch (Throwable t) {
            return key -> false;
        }
    }

    // MC 26.x switched from GLFW to SDL, KEY_A is 4 instead of 65
    private static boolean usesSdl() {
        try {
            return Class.forName("com.mojang.blaze3d.platform.InputConstants").getField("KEY_A").getInt(null) == 4;
        } catch (Throwable t) {
            return false;
        }
    }

    private static TextKeyCheck createGlfwCheck() throws ReflectiveOperationException {
        Method getKeyName = Class.forName("org.lwjgl.glfw.GLFW").getMethod("glfwGetKeyName", int.class, int.class);
        // Only printable keys have a name >:D
        return key -> getKeyName.invoke(null, key, 0) != null;
    }

    private static TextKeyCheck createSdlCheck() throws ReflectiveOperationException {
        Method getKeyFromScancode = Class.forName("org.lwjgl.sdl.SDLKeyboard")
                .getMethod("SDL_GetKeyFromScancode", int.class, short.class, boolean.class);
        return scancode -> {
            int keycode = (int) getKeyFromScancode.invoke(null, scancode, (short) 0, false);
            // Typing keys are their Unicode character, other keys carry a mask or are control characters
            return keycode > ' ' && (keycode & (SDLK_EXTENDED_MASK | SDLK_SCANCODE_MASK)) == 0 && !Character.isISOControl(keycode);
        };
    }

    private interface TextKeyCheck {
        boolean isTextKey(int key) throws ReflectiveOperationException;
    }
}
