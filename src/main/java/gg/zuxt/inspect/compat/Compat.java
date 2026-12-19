package gg.zuxt.inspect.compat;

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

/**
 * Everything the shared code needs that is written differently on each Minecraft version.
 * <p>
 * Each version has one implementation, {@code gg.zuxt.inspect.compat.v<major>_<minor>.VersionCompat},
 * in {@code versions/<major>.<minor>/src}. {@link #get()} loads the one for the running game.
 * Mixins that differ per version live next to it, in its {@code mixin} package.
 */
public interface Compat {
	static Compat get() {
		return CompatLoader.INSTANCE;
	}

	/** Key codes: GLFW key codes up to 26.2, SDL scancodes from 26.3. */
	KeyCodes keyCodes();

	/** A keyboard key mapping. The input type is called KEYSYM up to 26.2 and KEYBOARD from 26.3. */
	KeyMapping keyMapping(String name, int key, KeyMapping.Category category);

	/** The settings screen: {@link InspectMenu} plus the render methods whose signatures changed. */
	InspectMenu createMenu(Screen parent);

	/** 0 for left, 1 for right, 2 for middle, -1 for anything else. */
	int mouseButton(MouseButtonEvent event);

	/** Draws a texture with the GUI's textured pipeline, which moved between versions. */
	void blit(GuiGraphicsExtractor graphics, Identifier texture, int x, int y, float u, float v, int width, int height, int textureWidth, int textureHeight, int color);

	/** Draws word-wrapped text. Same parameters on every version, but it returns the height from 26.3. */
	void textWithWordWrap(GuiGraphicsExtractor graphics, Font font, Component text, int x, int y, int width, int color, boolean shadow);

	void playClickSound(Minecraft minecraft);

	/**
	 * Draws a batch of solid rectangles in one GUI element.
	 * {@code rects} holds {@code count} groups of {@code x0, y0, x1, y1, argb}.
	 */
	void fillRects(GuiGraphicsExtractor graphics, int[] rects, int count, Matrix3x2fc pose, ScreenRectangle bounds);

	boolean isSwinging(LocalPlayer player);

	/** Grows while a swing plays and drops back when a new swing starts. */
	float swingProgress(LocalPlayer player);
}
