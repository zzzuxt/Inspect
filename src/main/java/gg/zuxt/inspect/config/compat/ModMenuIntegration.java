package gg.zuxt.inspect.config.compat;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import gg.zuxt.inspect.gui.InspectConfigScreen;

public class ModMenuIntegration implements ModMenuApi {
	@Override public ConfigScreenFactory<?> getModConfigScreenFactory() {
		return InspectConfigScreen::new;
	}
}
