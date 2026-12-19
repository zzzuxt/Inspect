package gg.zuxt.inspect.compat.core;

import gg.zuxt.inspect.config.InspectMenu;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2fc;

public interface Compat {
	static Compat get() {
		return CompatLoader.INSTANCE;
	}

	KeyCodes keyCodes();
	KeyMapping keyMapping(String name, int key, KeyMapping.Category category);
	InspectMenu createMenu(Screen parent);
	int mouseButton(MouseButtonEvent event);
	void blit(GuiGraphicsExtractor graphics, Identifier texture, int x, int y, float u, float v, int width, int height, int textureWidth, int textureHeight, int color);
	void textWithWordWrap(GuiGraphicsExtractor graphics, Font font, Component text, int x, int y, int width, int color, boolean shadow);
	void playClickSound(Minecraft minecraft);
	void fillRects(GuiGraphicsExtractor graphics, int[] rects, int count, Matrix3x2fc pose, ScreenRectangle bounds);
	boolean isSwinging(LocalPlayer player);
	float swingProgress(LocalPlayer player);
}
