package gg.zuxt.inspect.compat.v26_4;

import gg.zuxt.inspect.config.InspectMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.jspecify.annotations.NonNull;

final class VersionMenu extends InspectMenu {
	VersionMenu(Screen parent) {
		super(parent);
	}

	@Override
	public void extractBackground(@NonNull GuiGraphicsExtractor graphics) {
		drawBackground(graphics);
	}

	@Override
	public void extractRenderState(@NonNull GuiGraphicsExtractor graphics) {
		if (drawMenu(graphics, graphics.mouseX(), graphics.mouseY())) super.extractRenderState(graphics);
	}
}
