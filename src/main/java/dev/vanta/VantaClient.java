package dev.vanta;

import dev.vanta.gui.ClickGuiScreen;
import dev.vanta.combat.Combat;
import dev.vanta.combat.Guard;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public final class VantaClient implements ClientModInitializer {
    public static final String VERSION = "1.0.0";
    public static KeyBinding openKey;

    @Override
    public void onInitializeClient() {
        openKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.vanta.clickgui",
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT,
                KeyBinding.Category.create(Identifier.of("vanta", "main"))));

        Guard.load();
        Combat.register();

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            Combat.tick(client);
            while (openKey.wasPressed()) {
                if (client.currentScreen == null) client.setScreen(new ClickGuiScreen());
            }
        });
    }
}
