package dev.souls.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

/** Категория в настройках: «Undertale Souls Controls». Все клавиши переназначаются. */
public class Keys {
    public static final String CAT = "key.categories.souls";
    public static final KeyMapping WHEEL = k("key.souls.wheel", GLFW.GLFW_KEY_R);
    public static final KeyMapping USE = k("key.souls.use", GLFW.GLFW_KEY_Z);
    public static final KeyMapping UPGRADE = k("key.souls.upgrade", GLFW.GLFW_KEY_K);
    public static final KeyMapping[] SKILL = {
            k("key.souls.skill1", GLFW.GLFW_KEY_X), k("key.souls.skill2", GLFW.GLFW_KEY_C),
            k("key.souls.skill3", GLFW.GLFW_KEY_V), k("key.souls.skill4", GLFW.GLFW_KEY_B),
            k("key.souls.skill5", GLFW.GLFW_KEY_G), k("key.souls.skill6", GLFW.GLFW_KEY_H),
            k("key.souls.skill7", GLFW.GLFW_KEY_N), k("key.souls.skill8", GLFW.GLFW_KEY_M)};

    private static KeyMapping k(String name, int key) { return new KeyMapping(name, InputConstants.Type.KEYSYM, key, CAT); }
}
