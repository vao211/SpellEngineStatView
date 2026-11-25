package vao211.spellenginestatview.config;

import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import net.fabricmc.loader.api.FabricLoader;
import vao211.spellenginestatview.SpellEngineStatView;

public final class ModConfig {
	public enum DisplayMode {
		AUTO,
		NUMBER,
		PERCENT_FROM_100,
		MULTIPLIER_FROM_100,
		PERCENT_0_TO_1,
		PERCENT_BASE_1;

		public DisplayMode next() {
			DisplayMode[] vals = values();
			return vals[(this.ordinal() + 1) % vals.length];
		}

		public String shortLabel() {
			return switch (this) {
				case AUTO -> "AUTO";
				case NUMBER -> "NUM";
				case PERCENT_FROM_100 -> "%100";
				case MULTIPLIER_FROM_100 -> "x100%";
				case PERCENT_0_TO_1 -> "%0-1";
				case PERCENT_BASE_1 -> "%+1";
			};
		}
	}

	public static class CustomStatConfig {
		public boolean enabled = true;
		public String attributeId = "";
		public String label = "";
		public String category = "CUSTOM";
		public String displayMode = "AUTO";
		public String color = "#90CAF9";
		public String icon = "";
		public boolean hideIfZero = false;

		public CustomStatConfig() {
		}

		public CustomStatConfig(
				boolean enabled,
				String attributeId,
				String label,
				String category,
				String displayMode,
				String color,
				String icon,
				boolean hideIfZero
		) {
			this.enabled = enabled;
			this.attributeId = attributeId;
			this.label = label;
			this.category = category;
			this.displayMode = displayMode;
			this.color = color;
			this.icon = icon;
			this.hideIfZero = hideIfZero;
		}

		public DisplayMode parsedDisplayMode() {
			if (displayMode == null || displayMode.isBlank()) {
				return DisplayMode.AUTO;
			}
			try {
				return DisplayMode.valueOf(displayMode.trim().toUpperCase());
			} catch (IllegalArgumentException ignored) {
				return DisplayMode.AUTO;
			}
		}

		public int parsedColor(int fallback) {
			if (color == null || color.isBlank()) {
				return fallback;
			}
			String s = color.trim();
			if (s.startsWith("#")) {
				s = s.substring(1);
			} else if (s.startsWith("0x") || s.startsWith("0X")) {
				s = s.substring(2);
			}
			try {
				int rgb = Integer.parseUnsignedInt(s, 16);
				return s.length() <= 6 ? (0xFF000000 | rgb) : rgb;
			} catch (NumberFormatException ignored) {
				return fallback;
			}
		}
	}

	private static final Gson GSON = new GsonBuilder()
			.setPrettyPrinting()
			.disableHtmlEscaping()
			.create();

	private static ModConfig INSTANCE;

	public int panelWidth = 196;
	public int panelHeight = 206;
	public float uiScale = 1.0f;
	public boolean pinned = false;
	public boolean hasCustomPosition = false;
	public int customX = 0;
	public int customY = 0;
	public boolean hasCustomButtonPosition = false;
	public int customButtonOffsetX = 153;
	public int customButtonOffsetY = 62;
	public boolean showExtraActiveSpellSchools = true;
	public List<String> hiddenBuiltInStats = new ArrayList<>();
	public List<CustomStatConfig> customStats = createDefaultExamples();

	private static List<CustomStatConfig> createDefaultExamples() {
		List<CustomStatConfig> list = new ArrayList<>();
		list.add(new CustomStatConfig(
				false,
				"minecraft:generic.luck",
				"",
				"CUSTOM",
				"NUMBER",
				"#55FF55",
				"",
				false
		));
		list.add(new CustomStatConfig(
				false,
				"more_rpg_classes:lifesteal_modifier",
				"",
				"COMBAT",
				"PERCENT_FROM_100",
				"#FF4D6D",
				"minecraft:ghast_tear",
				false
		));
		return list;
	}

	public static Path configPath() {
		return FabricLoader.getInstance().getConfigDir().resolve("spellenginestatview.json");
	}

	public static ModConfig get() {
		if (INSTANCE == null) {
			load();
		}
		return INSTANCE;
	}

	public static ModConfig load() {
		Path path = configPath();
		if (Files.exists(path)) {
			try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
				ModConfig loaded = GSON.fromJson(reader, ModConfig.class);
				if (loaded != null) {
					loaded.sanitize();
					INSTANCE = loaded;
					return INSTANCE;
				}
			} catch (Exception e) {
				SpellEngineStatView.LOGGER.warn("Failed to read config file {}, using defaults", path, e);
			}
		}
		INSTANCE = new ModConfig();
		INSTANCE.sanitize();
		save();
		return INSTANCE;
	}

	public static void save() {
		ModConfig cfg = get();
		cfg.sanitize();
		Path path = configPath();
		try {
			Files.createDirectories(path.getParent());
			try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
				GSON.toJson(cfg, writer);
			}
		} catch (Exception e) {
			SpellEngineStatView.LOGGER.warn("Failed to save config file {}", path, e);
		}
	}

	public void sanitize() {
		panelWidth = Math.clamp(panelWidth, 135, 420);
		panelHeight = Math.clamp(panelHeight, 95, 600);
		if (!Float.isFinite(uiScale)) {
			uiScale = 1.0f;
		}
		uiScale = Math.clamp(Math.round(uiScale * 20.0f) / 20.0f, 0.65f, 1.60f);
		if (hiddenBuiltInStats == null) {
			hiddenBuiltInStats = new ArrayList<>();
		}
		if (customStats == null) {
			customStats = new ArrayList<>();
		}
	}

	public boolean isBuiltInHidden(String key) {
		return hiddenBuiltInStats != null && hiddenBuiltInStats.contains(key);
	}
}