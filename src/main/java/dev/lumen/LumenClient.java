package dev.lumen;

import dev.lumen.config.ConfigurationManager;
import dev.lumen.gui.ClickGuiScreen;
import dev.lumen.hud.HudEditorScreen;
import dev.lumen.hud.HudManager;
import dev.lumen.module.ModuleManager;
import dev.lumen.module.impl.CombatTracker;
import dev.lumen.theme.ThemeManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.ActionResult;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class LumenClient implements ClientModInitializer {
    public static final String MOD_ID = "lumen";
    public static final Logger LOGGER = LoggerFactory.getLogger("Lumen");

    public static KeyBinding openGuiKey;
    public static KeyBinding hudEditorKey;
    private static ClickGuiScreen clickGui;

    @Override
    public void onInitializeClient() {
        ModuleManager.init();
        ConfigurationManager.init();
        ConfigurationManager.load();
        ThemeManager.snap();

        openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.lumen.clickgui", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "category.lumen"));
        hudEditorKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.lumen.hudeditor", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, "category.lumen"));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openGuiKey.wasPressed()) {
                if (client.currentScreen == null) openClickGui();
            }
            while (hudEditorKey.wasPressed()) {
                if (client.currentScreen == null) client.setScreen(new HudEditorScreen(null));
            }
            CombatTracker.tick(client);
            ModuleManager.tick(client);
        });

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (world.isClient()) CombatTracker.onAttack(entity);
            return ActionResult.PASS;
        });

        HudRenderCallback.EVENT.register((drawContext, tickCounter) -> HudManager.renderInGame(drawContext));
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> ConfigurationManager.save());
        LOGGER.info("Lumen ClickGUI loaded with {} modules", ModuleManager.all().size());
    }

    public static ClickGuiScreen clickGui() {
        if (clickGui == null) clickGui = new ClickGuiScreen();
        return clickGui;
    }

    public static void openClickGui() {
        ClickGuiScreen s = clickGui();
        s.prepareOpen();
        MinecraftClient.getInstance().setScreen(s);
    }
}
