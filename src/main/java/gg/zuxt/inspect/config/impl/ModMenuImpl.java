package gg.zuxt.inspect.config.impl;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import gg.zuxt.inspect.compat.core.Compat;

public class ModMenuImpl implements ModMenuApi {
	@Override public ConfigScreenFactory<?> getModConfigScreenFactory() {
		return parent -> Compat.get().createMenu(parent);
	}
}
