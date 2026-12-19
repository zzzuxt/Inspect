package gg.zuxt.inspect.compat.v26_3;

import gg.zuxt.inspect.config.InspectMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.jspecify.annotations.NonNull;

final class VersionMenu extends InspectMenu {
	VersionMenu(Screen parent) {
		super(parent);
	}

	@Override
	public void extractBackground(@NonNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		drawBackground(graphics);
	}

	@Override
	public void extractRenderState(@NonNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		if (drawMenu(graphics, mouseX, mouseY)) super.extractRenderState(graphics, mouseX, mouseY, partialTick);
	}
}
