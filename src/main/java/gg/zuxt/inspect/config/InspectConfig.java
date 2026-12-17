package gg.zuxt.inspect.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import gg.zuxt.inspect.Inspect;
import gg.zuxt.inspect.anim.ItemCategory;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.Map;

public final class InspectConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final String FOLDER = "inspect";
	private static final String FILE_NAME = "config.json";
	private static InspectConfig instance;

	public boolean enabled = true;
	public float speed = 1.2f;
	public float duration = 1.0f;
	public float easeIn = 0.20f;
	public boolean rareEnabled = true;
	public float rareChance = 0.05f;
	public boolean rareSparkle = true;
	public ArmMode armMode = ArmMode.INSPECT;
	public float distance = 0.20f;

	public boolean effects = true;
	public float effectsScale = 1.0f;
	public float effectsDuration = 0.30f;
	public int effectsColor = 0xFFFFFFFF;

	public boolean repeat = false;
	public boolean restartOnPress = true;
	public boolean swingCancel = true;
	public float easeOut = 0.20f;
	public boolean idleSway = true;
	public boolean lowerOffhand = true;

	public int menuAccent = 0xFFF48D31;
	public float menuOpacity = 0.95f;
	public float menuDim = 0.25f;
	public float menuAnimSpeed = 1.0f;
	public boolean menuReduceMotion = false;
	public boolean menuSounds = true;
	public boolean menuDescriptions = true;
	public boolean menuTextShadow = true;
	public MenuPosition menuPosition = MenuPosition.LEFT;

	public Map<String, Boolean> categories = defaultCategories();

	public enum MenuPosition {
		LEFT("Left"), CENTER("Centre"), RIGHT("Right");

		public final String label;
		MenuPosition(String label) {
			this.label = label;
		}
	}

	public enum ArmMode {
		OFF("Off"), INSPECT("While Inspecting"), ALWAYS("Always");

		public final String label;

		ArmMode(String label) {
			this.label = label;
		}
	}

	private static Map<String, Boolean> defaultCategories() {
		Map<String, Boolean> map = new LinkedHashMap<>();
		for (ItemCategory category : ItemCategory.values()) {
			if (category != ItemCategory.GLOBAL) map.put(category.id, true);
		}
		return map;
	}

	public boolean usesUnique(ItemCategory category) {
		if (category == ItemCategory.GLOBAL) return true;
		return categories.getOrDefault(category.id, true);
	}

	public void setUnique(ItemCategory category, boolean value) {
		categories.put(category.id, value);
	}

	public static InspectConfig get() {
		if (instance == null) load();
		return instance;
	}

	private static Path path() {
		return FabricLoader.getInstance().getConfigDir().resolve(FOLDER).resolve(FILE_NAME);
	}

	public static void load() {
		Path path = path();
		InspectConfig config = null;
		if (Files.exists(path)) {
			try (Reader r = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
				config = GSON.fromJson(r, InspectConfig.class);
			} catch (IOException | JsonParseException e) {
				Inspect.LOGGER.warn("Could not read {}, using defaults", FILE_NAME, e);
				try {
					Files.copy(path, path.resolveSibling(FILE_NAME + ".broken"), StandardCopyOption.REPLACE_EXISTING);
				} catch (IOException ignored) {
				}
			}
		}

		instance = config == null ? new InspectConfig() : config;
		instance.sanitize();
		save();
	}

	public static void save() {
		if (instance == null) return;
		Path path = path();
		try {
			Files.createDirectories(path.getParent());
			Path tmp = path.resolveSibling(FILE_NAME + ".tmp");
			try (Writer w = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
				GSON.toJson(instance, w);
			}
			try {
				Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
			} catch (IOException atomicFailed) {
				Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING);
			}
		} catch (IOException e) {
			Inspect.LOGGER.warn("Could not save {}", FILE_NAME, e);
		}
	}

	public void resetToDefaults() {
		InspectConfig config = new InspectConfig();
		enabled = config.enabled;
		speed = config.speed;
		duration = config.duration;
		easeIn = config.easeIn;
		rareEnabled = config.rareEnabled;
		rareChance = config.rareChance;
		rareSparkle = config.rareSparkle;
		armMode = config.armMode;
		distance = config.distance;
		effects = config.effects;
		effectsScale = config.effectsScale;
		effectsDuration = config.effectsDuration;
		effectsColor = config.effectsColor;
		repeat = config.repeat;
		restartOnPress = config.restartOnPress;
		swingCancel = config.swingCancel;
		easeOut = config.easeOut;
		idleSway = config.idleSway;
		lowerOffhand = config.lowerOffhand;
		categories = defaultCategories();
	}

	public void resetMenuToDefaults() {
		InspectConfig config = new InspectConfig();
		menuAccent = config.menuAccent;
		menuOpacity = config.menuOpacity;
		menuDim = config.menuDim;
		menuAnimSpeed = config.menuAnimSpeed;
		menuReduceMotion = config.menuReduceMotion;
		menuSounds = config.menuSounds;
		menuDescriptions = config.menuDescriptions;
		menuTextShadow = config.menuTextShadow;
		menuPosition = config.menuPosition;
	}

	private void sanitize() {
		speed = clamp(speed, 0.25f, 3.0f, 1.0f);
		duration = clamp(duration, 0.5f, 3.0f, 1.0f);
		easeIn = clamp(easeIn, 0.05f, 0.8f, 0.25f);
		rareChance = clamp(rareChance, 0.0f, 1.0f, 0.05f);
		easeOut = clamp(easeOut, 0.05f, 0.6f, 0.16f);
		if (armMode == null) armMode = ArmMode.INSPECT;
		distance = clamp(distance, 0.0f, 0.50f, 0.20f);
		effectsScale = clamp(effectsScale, 0.5f, 2.0f, 1.0f);
		effectsDuration = clamp(effectsDuration, 0.10f, 1.00f, 0.30f);
		effectsColor |= 0xFF000000;
		menuAccent |= 0xFF000000;
		menuOpacity = clamp(menuOpacity, 0.4f, 1.0f, 0.94f);
		menuDim = clamp(menuDim, 0.0f, 0.8f, 0.30f);
		menuAnimSpeed = clamp(menuAnimSpeed, 0.5f, 2.0f, 1.0f);
		if (menuPosition == null) menuPosition = MenuPosition.LEFT;

		Map<String, Boolean> fixed = defaultCategories();
		if (categories != null) {
			for (Map.Entry<String, Boolean> entry : categories.entrySet()) {
				if (fixed.containsKey(entry.getKey()) && entry.getValue() != null) fixed.put(entry.getKey(), entry.getValue());
			}
		}

		categories = fixed;
	}

	private static float clamp(float v, float min, float max, float def) {
		if (Float.isNaN(v) || Float.isInfinite(v)) return def;
		return Math.max(min, Math.min(max, v));
	}
}
