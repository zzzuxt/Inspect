package gg.zuxt.inspect.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import gg.zuxt.inspect.Inspect;
import gg.zuxt.inspect.anim.ArmGrip;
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
	private static final String FILE_NAME = "inspect_cfg.json";
	private static InspectConfig instance;

	public enum ArmMode {
		OFF("Off"), INSPECT("While Inspecting"), ALWAYS("Always");

		public final String label;

		ArmMode(String label) {
			this.label = label;
		}
	}

	public boolean enabled = true;
	public float speed = 1.0f;
	public float duration = 1.0f;
	public float easeIn = 0.25f;
	public boolean rareEnabled = true;
	public float rareChance = 0.05f;
	public ArmMode armMode = ArmMode.INSPECT;

	public boolean repeat = false;
	public boolean restartOnPress = true;
	public boolean allowWhileDigging = false;
	public boolean swingInterrupts = true;
	public float interruptFade = 0.16f;
	public boolean idleSway = true;
	public boolean lowerOffhand = true;

	public enum MenuPosition {
		LEFT("Left"), CENTER("Centre"), RIGHT("Right");

		public final String label;

		MenuPosition(String label) {
			this.label = label;
		}
	}

	public int menuAccent = 0xFFE3B341;
	public float menuOpacity = 0.94f;
	public float menuDim = 0.30f;
	public float menuAnimSpeed = 1.0f;
	public boolean menuReduceMotion = false;
	public boolean menuSounds = true;
	public boolean menuDescriptions = true;
	public MenuPosition menuPosition = MenuPosition.LEFT;

	public Map<String, Boolean> categories = defaultCategories();

	public Map<String, float[]> armOffsets = new LinkedHashMap<>();

	public float[] armOffset(ArmGrip grip) {
		return armOffsets.computeIfAbsent(grip.name(), k -> new float[6]);
	}

	public float[] armOffsetOrNull(ArmGrip grip) {
		return armOffsets.get(grip.name());
	}

	public void resetArmOffset(ArmGrip grip) {
		armOffsets.remove(grip.name());
	}

	private static Map<String, Boolean> defaultCategories() {
		Map<String, Boolean> m = new LinkedHashMap<>();
		for (ItemCategory c : ItemCategory.values()) {
			if (c != ItemCategory.GLOBAL) m.put(c.id, true);
		}
		return m;
	}

	public boolean usesUnique(ItemCategory c) {
		if (c == ItemCategory.GLOBAL) return true;
		return categories.getOrDefault(c.id, true);
	}

	public void setUnique(ItemCategory c, boolean v) {
		categories.put(c.id, v);
	}

	public static InspectConfig get() {
		if (instance == null) load();
		return instance;
	}

	private static Path path() {
		return FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
	}

	public static void load() {
		Path p = path();
		InspectConfig cfg = null;
		if (Files.exists(p)) {
			try (Reader r = Files.newBufferedReader(p, StandardCharsets.UTF_8)) {
				cfg = GSON.fromJson(r, InspectConfig.class);
			} catch (IOException | JsonParseException e) {
				Inspect.LOGGER.warn("Could not read {}, using defaults", FILE_NAME, e);
			}
		}
		instance = cfg == null ? new InspectConfig() : cfg;
		instance.sanitize();
		save();
	}

	public static void save() {
		if (instance == null) return;
		Path p = path();
		try {
			Files.createDirectories(p.getParent());
			Path tmp = p.resolveSibling(FILE_NAME + ".tmp");
			try (Writer w = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
				GSON.toJson(instance, w);
			}
			try {
				Files.move(tmp, p, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
			} catch (IOException atomicFailed) {
				Files.move(tmp, p, StandardCopyOption.REPLACE_EXISTING);
			}
		} catch (IOException e) {
			Inspect.LOGGER.warn("Could not save {}", FILE_NAME, e);
		}
	}

	public void resetToDefaults() {
		InspectConfig d = new InspectConfig();
		enabled = d.enabled;
		speed = d.speed;
		duration = d.duration;
		easeIn = d.easeIn;
		rareEnabled = d.rareEnabled;
		rareChance = d.rareChance;
		armMode = d.armMode;
		repeat = d.repeat;
		restartOnPress = d.restartOnPress;
		allowWhileDigging = d.allowWhileDigging;
		swingInterrupts = d.swingInterrupts;
		interruptFade = d.interruptFade;
		idleSway = d.idleSway;
		lowerOffhand = d.lowerOffhand;
		categories = defaultCategories();
	}

	public void resetMenuToDefaults() {
		InspectConfig d = new InspectConfig();
		menuAccent = d.menuAccent;
		menuOpacity = d.menuOpacity;
		menuDim = d.menuDim;
		menuAnimSpeed = d.menuAnimSpeed;
		menuReduceMotion = d.menuReduceMotion;
		menuSounds = d.menuSounds;
		menuDescriptions = d.menuDescriptions;
		menuPosition = d.menuPosition;
	}

	private void sanitize() {
		speed = clamp(speed, 0.25f, 3.0f, 1.0f);
		duration = clamp(duration, 0.5f, 3.0f, 1.0f);
		easeIn = clamp(easeIn, 0.05f, 0.8f, 0.25f);
		rareChance = clamp(rareChance, 0.0f, 1.0f, 0.05f);
		interruptFade = clamp(interruptFade, 0.05f, 0.6f, 0.16f);
		if (armMode == null) armMode = ArmMode.INSPECT;
		menuAccent |= 0xFF000000;
		menuOpacity = clamp(menuOpacity, 0.4f, 1.0f, 0.94f);
		menuDim = clamp(menuDim, 0.0f, 0.8f, 0.30f);
		menuAnimSpeed = clamp(menuAnimSpeed, 0.5f, 2.0f, 1.0f);
		if (menuPosition == null) menuPosition = MenuPosition.LEFT;
		Map<String, Boolean> fixed = defaultCategories();
		if (categories != null) {
			for (Map.Entry<String, Boolean> e : categories.entrySet()) {
				if (fixed.containsKey(e.getKey()) && e.getValue() != null) fixed.put(e.getKey(), e.getValue());
			}
		}
		categories = fixed;
		Map<String, float[]> offsets = new LinkedHashMap<>();
		if (armOffsets != null) {
			for (Map.Entry<String, float[]> e : armOffsets.entrySet()) {
				float[] v = e.getValue();
				if (v == null || v.length != 6) continue;
				boolean ok = true;
				for (float f : v) if (Float.isNaN(f) || Float.isInfinite(f)) ok = false;
				if (ok) offsets.put(e.getKey(), v);
			}
		}
		armOffsets = offsets;
	}

	private static float clamp(float v, float min, float max, float def) {
		if (Float.isNaN(v) || Float.isInfinite(v)) return def;
		return Math.max(min, Math.min(max, v));
	}
}
