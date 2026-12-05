package hu.steez.util;

import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

public final class Input {
    private Input() {}

    public static boolean key(MinecraftClient mc, int glfwKey) {
        long h = mc.getWindow().getHandle();
        return h != 0 && GLFW.glfwGetKey(h, glfwKey) == GLFW.GLFW_PRESS;
    }

    public static boolean mouse(MinecraftClient mc, int button) {
        long h = mc.getWindow().getHandle();
        return h != 0 && GLFW.glfwGetMouseButton(h, button) == GLFW.GLFW_PRESS;
    }
}
