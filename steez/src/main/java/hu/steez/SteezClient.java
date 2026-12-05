package hu.steez;

import hu.steez.gui.ClickGuiScreen;
import hu.steez.module.ModuleManager;
import hu.steez.module.SteezModule;
import hu.steez.net.SteezUsers;
import hu.steez.util.Input;
import hu.steez.util.Stats;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class SteezClient implements ClientModInitializer {
    private boolean prevOpenKey = true;

    @Override
    public void onInitializeClient() {
        ModuleManager.init();
        Config.load();

        HudElementRegistry.addLast(Identifier.of("steezclient", "hud"), (ctx, tickCounter) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player == null || mc.world == null) return;
            Stats.pollMouse(mc);
            for (SteezModule m : ModuleManager.ALL) {
                if (m.enabled) m.render(ctx, mc);
            }
        });

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            Stats.tick(mc);
            SteezUsers.tick(mc);
            ModuleManager.tick(mc);
            boolean key = Input.key(mc, GLFW.GLFW_KEY_RIGHT_SHIFT);
            if (key && !prevOpenKey && mc.currentScreen == null && mc.player != null) {
                mc.setScreen(new ClickGuiScreen());
            }
            prevOpenKey = key;
        });

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient()) Stats.hit();
            return ActionResult.PASS;
        });

        ClientReceiveMessageEvents.GAME.register((message, overlay) -> hu.steez.util.DonutRoom.onChat(message.getString()));

        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> {
            if (ModuleManager.zoom instanceof hu.steez.module.Mods.Zoom z) z.restore();
            hu.steez.util.Spotify.shutdown();
            Config.save();
        });
    }
}
