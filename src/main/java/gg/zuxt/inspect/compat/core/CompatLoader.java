package gg.zuxt.inspect.compat.core;

final class CompatLoader {
	static final Compat INSTANCE = load();

	private CompatLoader() {}

	private static Compat load() {
		String name = CompatLoader.class.getPackageName() + "." + MinecraftVersion.versionPackage() + ".VersionCompat";
		try {
			return (Compat) Class.forName(name).getDeclaredConstructor().newInstance();
		} catch (ClassNotFoundException e) {
			throw new IllegalStateException("Inspect does not support this Minecraft version (no " + name + ")", e);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException("Could not load " + name, e);
		}
	}
}
