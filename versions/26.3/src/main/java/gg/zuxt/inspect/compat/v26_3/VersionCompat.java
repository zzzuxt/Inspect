package gg.zuxt.inspect.compat.v26_3;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.VertexConsumer;
import gg.zuxt.inspect.compat.Compat;
import gg.zuxt.inspect.compat.KeyCodes;
import gg.zuxt.inspect.config.InspectMenu;
import gg.zuxt.inspect.mixin.GuiGraphicsExtractorAccessor;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import org.joml.Matrix3x2fc;
import org.jspecify.annotations.NonNull;

/** Minecraft 26.3. */
public final class VersionCompat implements Compat {
	@Override
	public KeyCodes keyCodes() {
		return new KeyCodes(InputConstants.KEY_Y, InputConstants.KEY_RCONTROL, InputConstants.KEY_ESCAPE, InputConstants.KEY_TAB,
				InputConstants.KEY_LEFT, InputConstants.KEY_RIGHT, InputConstants.KEY_UP, InputConstants.KEY_DOWN,
				InputConstants.KEY_RETURN, InputConstants.KEY_NUMPADENTER, InputConstants.KEY_SPACE, InputConstants.KEY_BACKSPACE,
				InputConstants.KEY_HOME, InputConstants.KEY_END);
	}

	@Override
	public KeyMapping keyMapping(String name, int key, KeyMapping.Category category) {
		return new KeyMapping(name, InputConstants.Type.KEYBOARD, key, category);
	}

	@Override
	public InspectMenu createMenu(Screen parent) {
		return new VersionMenu(parent);
	}

	@Override
	public int mouseButton(MouseButtonEvent event) {
		int button = event.button();
		if (button == InputConstants.MOUSE_BUTTON_LEFT) return 0;
		if (button == InputConstants.MOUSE_BUTTON_RIGHT) return 1;
		if (button == InputConstants.MOUSE_BUTTON_MIDDLE) return 2;
		return -1;
	}

	@Override
	public void blit(GuiGraphicsExtractor graphics, Identifier texture, int x, int y, float u, float v, int width, int height, int textureWidth, int textureHeight, int color) {
		graphics.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, u, v, width, height, textureWidth, textureHeight, color);
	}

	@Override
	public void textWithWordWrap(GuiGraphicsExtractor graphics, Font font, Component text, int x, int y, int width, int color, boolean shadow) {
		graphics.textWithWordWrap(font, text, x, y, width, color, shadow);
	}

	@Override
	public void playClickSound(Minecraft minecraft) {
		minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
	}

	@Override
	public void fillRects(GuiGraphicsExtractor graphics, int[] rects, int count, Matrix3x2fc pose, ScreenRectangle bounds) {
		((GuiGraphicsExtractorAccessor) graphics).inspect$getGuiRenderState().addGuiElement(new Rects(rects, count, pose, bounds));
	}

	@Override
	public boolean isSwinging(LocalPlayer player) {
		return player.isSwinging();
	}

	@Override
	public float swingProgress(LocalPlayer player) {
		return player.getSwingAnimation(1.0f);
	}

	private record Rects(int[] rects, int count, Matrix3x2fc pose, ScreenRectangle bounds) implements GuiElementRenderState {
		@Override
		public void buildVertices(@NonNull VertexConsumer v) {
			for (int k = 0; k < count; k++) {
				int i = k * 5;
				float x0 = rects[i], y0 = rects[i + 1], x1 = rects[i + 2], y1 = rects[i + 3];
				int c = rects[i + 4];
				v.addVertexWith2DPose(pose, x0, y0).setColor(c);
				v.addVertexWith2DPose(pose, x0, y1).setColor(c);
				v.addVertexWith2DPose(pose, x1, y1).setColor(c);
				v.addVertexWith2DPose(pose, x1, y0).setColor(c);
			}
		}

		@Override
		public @NonNull RenderPipeline pipeline() {
			return RenderPipelines.GUI;
		}

		@Override
		public @NonNull TextureSetup textureSetup() {
			return TextureSetup.noTexture();
		}

		@Override
		public ScreenRectangle scissorArea() {
			return null;
		}
	}
}
