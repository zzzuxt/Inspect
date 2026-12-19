package gg.zuxt.inspect.compat.core;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.SemanticVersion;
import net.fabricmc.loader.api.Version;

public final class MinecraftVersion {
	private MinecraftVersion() {}

	public static String versionPackage() {
		Version version = FabricLoader.getInstance().getModContainer("minecraft")
				.orElseThrow(() -> new IllegalStateException("Minecraft is not loaded"))
				.getMetadata().getVersion();

		if (version instanceof SemanticVersion semantic && semantic.getVersionComponentCount() >= 2) {
			return "v" + semantic.getVersionComponent(0) + "_" + semantic.getVersionComponent(1);
		}

		String[] parts = version.getFriendlyString().split("[.\\-+ ]");
		return parts.length >= 2 ? "v" + parts[0] + "_" + parts[1] : "v" + parts[0];
	}
}
