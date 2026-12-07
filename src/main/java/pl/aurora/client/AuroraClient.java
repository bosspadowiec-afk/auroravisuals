package pl.aurora.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.ActionResult;
import org.lwjgl.glfw.GLFW;
import pl.aurora.client.module.ModuleManager;
import pl.aurora.client.modules.RenderModules;
import pl.aurora.client.util.Combat;
import pl.aurora.client.util.Config;
import pl.aurora.client.util.SpotifyWatcher;

public class AuroraClient implements ClientModInitializer {
    public static final String NAME = "Aurora";
    public static final String VERSION = "1.0";

    public static KeyBinding GUI_KEY;
    public static KeyBinding ZOOM_KEY;

    @Override
    public void onInitializeClient() {
        GUI_KEY = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.auroraclient.gui", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_P, "category.auroraclient"));
        ZOOM_KEY = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.auroraclient.zoom", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_C, "category.auroraclient"));

        ModuleManager.init();

        ClientLifecycleEvents.CLIENT_STARTED.register(client -> Config.load());
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> Config.save());
        ClientTickEvents.END_CLIENT_TICK.register(ModuleManager::tick);
        HudRenderCallback.EVENT.register(ModuleManager::hud);
        WorldRenderEvents.LAST.register(ModuleManager::world);
        // własna ramka bloku zamiast vanilla
        WorldRenderEvents.BLOCK_OUTLINE.register((ctx, block) -> !ModuleManager.on(RenderModules.BlockOverlay.class));

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient) Combat.onAttack(entity);
            return ActionResult.PASS;
        });

        SpotifyWatcher.start();
    }
}
