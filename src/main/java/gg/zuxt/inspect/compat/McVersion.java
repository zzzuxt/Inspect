package gg.zuxt.inspect.compat;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.SemanticVersion;
import net.fabricmc.loader.api.Version;

/**
 * Works out which version package to use. Kept apart from {@link CompatLoader} because the mixin
 * plugin calls it before Minecraft starts, when no Minecraft class may be loaded yet.
 */
final class McVersion {
	private McVersion() {}

	/** The package suffix for the running Minecraft version, e.g. {@code v26_3} for 26.3 and 26.3.1. */
	static String versionPackage() {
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
