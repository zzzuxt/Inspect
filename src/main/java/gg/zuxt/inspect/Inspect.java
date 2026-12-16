package gg.zuxt.inspect;

import com.mojang.blaze3d.platform.InputConstants;
import gg.zuxt.inspect.command.InspectCommand;
import gg.zuxt.inspect.config.InspectConfig;
import gg.zuxt.inspect.config.InspectConfigScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Inspect implements ClientModInitializer {
	public static final String MOD_ID = "inspect";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static final KeyMapping.Category KEY_CATEGORY = KeyMapping.Category.register(id("main"));

	public static KeyMapping INSPECT_KEY = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.inspect.inspect",
			InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_Y, KEY_CATEGORY));

	public static KeyMapping SETTINGS_KEY = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.inspect.settings",
			InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_CONTROL, KEY_CATEGORY));

	@Override
	public void onInitializeClient() {
		InspectConfig.load();
		InspectCommand.register();
		ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> InspectConfig.save());

		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			InspectController.clientTick(mc);

			while (INSPECT_KEY.consumeClick()) InspectController.onInspectPressed(mc);
			while (SETTINGS_KEY.consumeClick()) if (mc.gui.screen() == null) mc.gui.setScreen(new InspectConfigScreen(null));
		});
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
