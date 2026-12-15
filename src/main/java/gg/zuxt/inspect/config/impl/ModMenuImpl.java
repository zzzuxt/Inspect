package gg.zuxt.inspect.config.impl;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import gg.zuxt.inspect.config.InspectConfigScreen;

public class ModMenuImpl implements ModMenuApi {
	@Override public ConfigScreenFactory<?> getModConfigScreenFactory() {
		return InspectConfigScreen::new;
	}
}
