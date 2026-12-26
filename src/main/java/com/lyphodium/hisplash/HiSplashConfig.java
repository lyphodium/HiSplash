package com.lyphodium.hisplash;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class HiSplashConfig {
	public enum SourceMode {
		MIXED,
		CUSTOM,
		VANILLA
	}

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
	private static final String FILE_NAME = "hisplash.json";
	public static final int DEFAULT_COLOR = 0xFFFF00;
	public static final String ALL_FILES = "*";

	public SourceMode sourceMode = SourceMode.MIXED;
	public boolean showHolidaySplashes = true;
	public boolean showPlayerNameSplash = true;
	public boolean shuffleBag = true;
	public boolean clickToCycle = true;
	public int splashColor = DEFAULT_COLOR;
	public boolean pulseAnimation = true;
	public String splashFile = ALL_FILES;
	public List<String> disabledFiles = new ArrayList<>();
	public List<String> customSplashes = new ArrayList<>();

	public static Path path() {
		return FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
	}

	public static HiSplashConfig load() {
		Path file = path();
		if (!Files.exists(file)) {
			HiSplashConfig fresh = new HiSplashConfig();
			fresh.save();
			return fresh;
		}
		try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
			HiSplashConfig loaded = GSON.fromJson(reader, HiSplashConfig.class);
			if (loaded == null) {
				loaded = new HiSplashConfig();
			}
			loaded.sanitize();
			return loaded;
		} catch (IOException | JsonParseException e) {
			HiSplash.LOGGER.warn("Failed to read {}, using defaults", file, e);
			return new HiSplashConfig();
		}
	}

	public void sanitize() {
		if (sourceMode == null) {
			sourceMode = SourceMode.MIXED;
		}
		splashColor = splashColor & 0x00FFFFFF;
		if (splashFile == null || splashFile.isBlank()) {
			splashFile = ALL_FILES;
		} else {
			splashFile = splashFile.trim();
		}
		if (disabledFiles == null) {
			disabledFiles = new ArrayList<>();
		} else {
			List<String> cleaned = new ArrayList<>();
			for (String item : disabledFiles) {
				if (item != null && !item.isBlank() && !cleaned.contains(item.trim())) {
					cleaned.add(item.trim());
				}
			}
			disabledFiles = cleaned;
		}
		if (customSplashes == null) {
			customSplashes = new ArrayList<>();
		} else {
			customSplashes = new ArrayList<>(customSplashes);
		}
	}

	public boolean isFileEnabled(String fileId) {
		if (fileId == null || fileId.isEmpty()) {
			return false;
		}
		return !disabledFiles.contains(fileId);
	}

	public void setFileEnabled(String fileId, boolean enabled) {
		if (fileId == null || fileId.isEmpty()) {
			return;
		}
		disabledFiles.remove(fileId);
		if (!enabled) {
			disabledFiles.add(fileId);
		}
	}

	public void save() {
		sanitize();
		Path file = path();
		try {
			Files.createDirectories(file.getParent());
			try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
				GSON.toJson(this, writer);
			}
		} catch (IOException e) {
			HiSplash.LOGGER.warn("Failed to save {}", file, e);
		}
	}
}
