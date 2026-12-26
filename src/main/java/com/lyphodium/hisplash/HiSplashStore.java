package com.lyphodium.hisplash;

import net.fabricmc.loader.api.FabricLoader;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.MonthDay;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;

public final class HiSplashStore {
	public record FileEntry(
			String id,
			String displayName,
			Path path,
			int lineCount,
			boolean enabled,
			boolean external,
			boolean configList
	) {
	}

	public static final String CONFIG_LIST_ID = "__config__";
	public static final String TEMPLATE_FILE = "splashes.txt";

	private static final String DIR_NAME = "hisplash";
	private static final Pattern INVALID_NAME_CHARS = Pattern.compile("[<>:\"/\\\\|?*\\x00-\\x1F]");
	private static final String TEMPLATE_CONTENT = String.join("\n",
			"# HiSplash custom splashes file",
			"# One splash per line (UTF-8). Lines starting with '#' are ignored.",
			"# Placeholders: %player% -> your current username.",
			"# Formatting: &0-&f colors, &l bold, &o italic, &n underline, &m strike, &r reset, &#RRGGBB hex.",
			"# Add more .txt files or drag and drop them into the Splash Editor.",
			""
	);
	private static final String NEW_FILE_CONTENT = "# One splash per line ('#' starts a comment)\n";

	private static final MonthDay CHRISTMAS = MonthDay.of(12, 24);
	private static final MonthDay NEW_YEAR = MonthDay.of(1, 1);
	private static final MonthDay HALLOWEEN = MonthDay.of(10, 31);

	private static final Random RANDOM = new Random();

	private static List<String> vanillaLines = List.of();
	private static List<String> fileLines = List.of();
	private static List<String> combinedCustomLines = List.of();
	private static List<String> activePool = List.of();
	private static final List<String> shuffleDeck = new ArrayList<>();

	private static String lastFingerprint = "";
	private static String lastRawSplash = "";
	private static int lastPoolKey;
	private static int lastActiveFileCount;

	private HiSplashStore() {
	}

	public static Path splashesDir() {
		return FabricLoader.getInstance().getConfigDir().resolve(DIR_NAME);
	}

	public static void ensureFolderAndTemplate() {
		Path dir = splashesDir();
		boolean dirExisted = Files.isDirectory(dir);
		try {
			Files.createDirectories(dir);
			if (!dirExisted) {
				Path template = dir.resolve(TEMPLATE_FILE);
				if (!Files.exists(template)) {
					Files.writeString(template, TEMPLATE_CONTENT, StandardCharsets.UTF_8);
				}
			}
		} catch (IOException e) {
			HiSplash.LOGGER.warn("Failed to initialize splashes directory {}", dir, e);
		}
	}

	public static void ensureFolderAndTemplateIfEmpty() {
		Path dir = splashesDir();
		try {
			Files.createDirectories(dir);
			boolean hasAnyTxt = false;
			try (Stream<Path> stream = Files.list(dir)) {
				hasAnyTxt = stream.anyMatch(HiSplashStore::isTxtFile);
			}
			if (!hasAnyTxt) {
				Files.writeString(dir.resolve(TEMPLATE_FILE), TEMPLATE_CONTENT, StandardCharsets.UTF_8);
			}
		} catch (IOException e) {
			HiSplash.LOGGER.warn("Failed to initialize splashes folder {}", dir, e);
		}
	}

	public static List<FileEntry> listFiles(HiSplashConfig cfg) {
		Path dir = splashesDir();
		List<FileEntry> entries = new ArrayList<>();
		if (Files.isDirectory(dir)) {
			List<Path> paths;
			try (Stream<Path> stream = Files.list(dir)) {
				paths = stream.filter(HiSplashStore::isTxtFile)
						.sorted(Comparator
								.comparing((Path p) -> !TEMPLATE_FILE.equalsIgnoreCase(p.getFileName().toString()))
								.thenComparing(p -> p.getFileName().toString(), String.CASE_INSENSITIVE_ORDER))
						.toList();
			} catch (IOException e) {
				HiSplash.LOGGER.warn("Failed to list splashes folder {}", dir, e);
				paths = List.of();
			}
			for (Path path : paths) {
				String fileName = path.getFileName().toString();
				entries.add(new FileEntry(
						fileName,
						fileName,
						path,
						countFileLines(path),
						cfg.isFileEnabled(fileName),
						false,
						false
				));
			}
		}

		Path external = resolveLegacyExternalFile(cfg);
		if (external != null) {
			String id = external.toAbsolutePath().normalize().toString();
			String name = external.getFileName() != null ? external.getFileName().toString() : id;
			entries.add(new FileEntry(
					id,
					name,
					external,
					countFileLines(external),
					cfg.isFileEnabled(id),
					true,
					false
			));
		}

		if (cfg.customSplashes != null && !cfg.customSplashes.isEmpty()) {
			int count = 0;
			for (String line : cfg.customSplashes) {
				if (!normalizeLine(line).isEmpty()) {
					count++;
				}
			}
			entries.add(new FileEntry(
					CONFIG_LIST_ID,
					"hisplash.json",
					HiSplashConfig.path(),
					count,
					cfg.isFileEnabled(CONFIG_LIST_ID),
					false,
					true
			));
		}
		return entries;
	}

	public static String readRawFile(HiSplashConfig cfg, FileEntry entry) {
		if (entry == null) {
			return "";
		}
		if (entry.configList()) {
			if (cfg.customSplashes == null || cfg.customSplashes.isEmpty()) {
				return "";
			}
			return String.join("\n", cfg.customSplashes);
		}
		try {
			if (!Files.isRegularFile(entry.path())) {
				return "";
			}
			String raw = Files.readString(entry.path(), StandardCharsets.UTF_8);
			if (!raw.isEmpty() && raw.charAt(0) == '\uFEFF') {
				raw = raw.substring(1);
			}
			return raw.replace("\r\n", "\n").replace('\r', '\n');
		} catch (IOException | RuntimeException e) {
			HiSplash.LOGGER.warn("Failed to read {}", entry.path(), e);
			return "";
		}
	}

	public static void writeRawFile(HiSplashConfig cfg, FileEntry entry, String content) throws IOException {
		String normalized = (content == null ? "" : content).replace("\r\n", "\n").replace('\r', '\n');
		if (entry.configList()) {
			List<String> lines = new ArrayList<>();
			for (String rawLine : normalized.split("\n", -1)) {
				String trimmed = rawLine.trim();
				if (!trimmed.isEmpty()) {
					lines.add(trimmed);
				}
			}
			cfg.customSplashes = lines;
			cfg.save();
			return;
		}
		Path target = entry.path();
		if (target.getParent() != null) {
			Files.createDirectories(target.getParent());
		}
		if (!normalized.isEmpty() && !normalized.endsWith("\n")) {
			normalized += "\n";
		}
		Files.writeString(target, normalized, StandardCharsets.UTF_8);
	}

	public static String sanitizeNewFileName(String rawName) {
		if (rawName == null) {
			return null;
		}
		String name = rawName.trim();
		if (name.toLowerCase(Locale.ROOT).endsWith(".txt")) {
			name = name.substring(0, name.length() - 4).trim();
		}
		if (name.isEmpty() || name.equals(".") || name.equals("..") || name.contains("..")) {
			return null;
		}
		if (INVALID_NAME_CHARS.matcher(name).find()) {
			return null;
		}
		while (name.endsWith(".") || name.endsWith(" ")) {
			name = name.substring(0, name.length() - 1);
		}
		if (name.isEmpty()) {
			return null;
		}
		return name + ".txt";
	}

	public static Path createFile(String rawName) throws IOException {
		String fileName = sanitizeNewFileName(rawName);
		if (fileName == null) {
			throw new IllegalArgumentException("invalid_name");
		}
		Path dir = splashesDir();
		Files.createDirectories(dir);
		Path target = dir.resolve(fileName);
		if (Files.exists(target)) {
			throw new IllegalArgumentException("already_exists");
		}
		Files.writeString(target, NEW_FILE_CONTENT, StandardCharsets.UTF_8);
		return target;
	}

	public static boolean deleteFile(HiSplashConfig cfg, FileEntry entry) throws IOException {
		if (entry == null || entry.external()) {
			return false;
		}
		if (entry.configList()) {
			cfg.customSplashes = new ArrayList<>();
			cfg.setFileEnabled(CONFIG_LIST_ID, true);
			cfg.save();
			return true;
		}
		Path dir = splashesDir().toAbsolutePath().normalize();
		Path target = entry.path().toAbsolutePath().normalize();
		if (!target.startsWith(dir)) {
			return false;
		}
		boolean deleted = Files.deleteIfExists(target);
		cfg.setFileEnabled(entry.id(), true);
		cfg.save();
		return deleted;
	}

	public static List<String> importFiles(HiSplashConfig cfg, List<Path> droppedPaths) {
		List<String> imported = new ArrayList<>();
		if (droppedPaths == null || droppedPaths.isEmpty()) {
			return imported;
		}
		Path dir = splashesDir();
		try {
			Files.createDirectories(dir);
		} catch (IOException e) {
			HiSplash.LOGGER.warn("Failed to create splashes folder {}", dir, e);
			return imported;
		}

		for (Path source : droppedPaths) {
			if (source == null || !isTxtFile(source)) {
				continue;
			}
			String rawFileName = source.getFileName().toString();
			String cleanName = sanitizeNewFileName(rawFileName);
			if (cleanName == null) {
				continue;
			}
			Path target = uniqueTarget(dir, cleanName);
			try {
				if (source.toAbsolutePath().normalize().equals(target.toAbsolutePath().normalize())) {
					cfg.setFileEnabled(target.getFileName().toString(), true);
					imported.add(target.getFileName().toString());
					continue;
				}
				Files.copy(source, target, StandardCopyOption.COPY_ATTRIBUTES);
				String finalName = target.getFileName().toString();
				cfg.setFileEnabled(finalName, true);
				imported.add(finalName);
			} catch (IOException e) {
				HiSplash.LOGGER.warn("Failed to import splash file {}", source, e);
			}
		}

		if (!imported.isEmpty()) {
			cfg.save();
			reloadCustom(cfg, true);
		}
		return imported;
	}

	private static Path uniqueTarget(Path dir, String fileName) {
		Path candidate = dir.resolve(fileName);
		if (!Files.exists(candidate)) {
			return candidate;
		}
		String stem = fileName.substring(0, fileName.length() - 4);
		for (int i = 2; i < 1000; i++) {
			Path next = dir.resolve(stem + "_" + i + ".txt");
			if (!Files.exists(next)) {
				return next;
			}
		}
		return dir.resolve(stem + "_" + System.currentTimeMillis() + ".txt");
	}

	public static int countActiveLines(String rawText) {
		if (rawText == null || rawText.isEmpty()) {
			return 0;
		}
		int count = 0;
		int start = 0;
		int len = rawText.length();
		while (start <= len) {
			int nl = rawText.indexOf('\n', start);
			int end = nl < 0 ? len : nl;
			if (!normalizeLine(rawText.substring(start, end)).isEmpty()) {
				count++;
			}
			if (nl < 0) {
				break;
			}
			start = nl + 1;
		}
		return count;
	}

	public static List<String> extractSplashLines(String rawText) {
		if (rawText == null || rawText.isEmpty()) {
			return List.of();
		}
		List<String> out = new ArrayList<>();
		int start = 0;
		int len = rawText.length();
		while (start <= len) {
			int nl = rawText.indexOf('\n', start);
			int end = nl < 0 ? len : nl;
			String clean = normalizeLine(rawText.substring(start, end));
			if (!clean.isEmpty()) {
				out.add(clean);
			}
			if (nl < 0) {
				break;
			}
			start = nl + 1;
		}
		return out;
	}

	public static String lineAtCursor(String rawText, int cursor) {
		if (rawText == null || rawText.isEmpty()) {
			return "";
		}
		int clamped = Math.max(0, Math.min(cursor, rawText.length()));
		int start = rawText.lastIndexOf('\n', Math.max(0, clamped - 1));
		start = start < 0 ? 0 : start + 1;
		if (clamped == 0) {
			start = 0;
		}
		int end = rawText.indexOf('\n', start);
		if (end < 0) {
			end = rawText.length();
		}
		return normalizeLine(rawText.substring(start, end));
	}

	public static void setVanillaLines(List<String> lines) {
		if (lines == null) {
			vanillaLines = List.of();
		} else {
			List<String> cleaned = new ArrayList<>(lines.size());
			for (String line : lines) {
				if (line != null && !line.isEmpty()) {
					cleaned.add(line);
				}
			}
			vanillaLines = List.copyOf(cleaned);
		}
		lastPoolKey = 0;
		shuffleDeck.clear();
	}

	public static int customCount() {
		return combinedCustomLines.size();
	}

	public static int activeFileCount() {
		return lastActiveFileCount;
	}

	public static String lastRawSplash() {
		return lastRawSplash;
	}

	public static synchronized int reloadCustom(HiSplashConfig cfg, boolean force) {
		List<Path> targets = resolveActiveFiles(cfg);
		String fingerprint = computeFingerprint(cfg, targets);
		if (force || !fingerprint.equals(lastFingerprint)) {
			lastFingerprint = fingerprint;
			Set<String> fromFiles = new LinkedHashSet<>();
			for (Path file : targets) {
				readSplashFile(file, fromFiles);
			}
			fileLines = List.copyOf(fromFiles);
			lastActiveFileCount = targets.size();
		}

		Set<String> merged = new LinkedHashSet<>(fileLines);
		if (cfg.isFileEnabled(CONFIG_LIST_ID) && cfg.customSplashes != null) {
			for (String entry : cfg.customSplashes) {
				String clean = normalizeLine(entry);
				if (!clean.isEmpty()) {
					merged.add(clean);
				}
			}
		}
		combinedCustomLines = List.copyOf(merged);
		rebuildPool(cfg);
		return combinedCustomLines.size();
	}

	public static synchronized String pickSplash(HiSplashConfig cfg, String playerName, boolean allowSpecial, String excludeRaw) {
		reloadCustom(cfg, false);

		if (allowSpecial) {
			String holiday = checkHoliday(cfg);
			if (holiday != null) {
				lastRawSplash = holiday;
				return holiday;
			}
			if (cfg.showPlayerNameSplash && playerName != null && !playerName.isEmpty() && !activePool.isEmpty()) {
				if (RANDOM.nextInt(activePool.size()) == 42) {
					String line = playerName.toUpperCase(Locale.ROOT) + " IS YOU!";
					lastRawSplash = line;
					return line;
				}
			}
		}

		if (activePool.isEmpty()) {
			return null;
		}

		String picked;
		if (activePool.size() == 1) {
			picked = activePool.get(0);
		} else if (cfg.shuffleBag) {
			picked = pickFromShuffleBag(excludeRaw);
		} else {
			picked = pickRandom(excludeRaw);
		}
		lastRawSplash = picked;
		return picked;
	}

	private static String checkHoliday(HiSplashConfig cfg) {
		if (!cfg.showHolidaySplashes) {
			return null;
		}
		MonthDay today = MonthDay.now();
		if (today.equals(CHRISTMAS)) {
			return "Merry X-mas!";
		}
		if (today.equals(NEW_YEAR)) {
			return "Happy new year!";
		}
		if (today.equals(HALLOWEEN)) {
			return "OOoooOOOoooo! Spooky!";
		}
		return null;
	}

	private static void rebuildPool(HiSplashConfig cfg) {
		List<String> pool;
		switch (cfg.sourceMode) {
			case VANILLA -> pool = vanillaLines;
			case CUSTOM -> pool = combinedCustomLines.isEmpty() ? vanillaLines : combinedCustomLines;
			case MIXED -> {
				if (combinedCustomLines.isEmpty()) {
					pool = vanillaLines;
				} else if (vanillaLines.isEmpty()) {
					pool = combinedCustomLines;
				} else {
					Set<String> all = new LinkedHashSet<>(vanillaLines.size() + combinedCustomLines.size());
					all.addAll(vanillaLines);
					all.addAll(combinedCustomLines);
					pool = List.copyOf(all);
				}
			}
			default -> pool = vanillaLines;
		}
		int key = 31 * cfg.sourceMode.ordinal() + pool.hashCode();
		if (key != lastPoolKey || pool.size() != activePool.size()) {
			activePool = pool;
			lastPoolKey = key;
			shuffleDeck.clear();
		}
	}

	private static String pickFromShuffleBag(String excludeRaw) {
		if (shuffleDeck.isEmpty()) {
			shuffleDeck.addAll(activePool);
			Collections.shuffle(shuffleDeck, RANDOM);
			if (excludeRaw != null && shuffleDeck.size() > 1
					&& excludeRaw.equals(shuffleDeck.get(shuffleDeck.size() - 1))) {
				Collections.swap(shuffleDeck, 0, shuffleDeck.size() - 1);
			}
		}
		String chosen = shuffleDeck.remove(shuffleDeck.size() - 1);
		if (excludeRaw != null && excludeRaw.equals(chosen) && !shuffleDeck.isEmpty()) {
			String alt = shuffleDeck.remove(shuffleDeck.size() - 1);
			shuffleDeck.add(0, chosen);
			return alt;
		}
		return chosen;
	}

	private static String pickRandom(String excludeRaw) {
		for (int attempt = 0; attempt < 6; attempt++) {
			String candidate = activePool.get(RANDOM.nextInt(activePool.size()));
			if (excludeRaw == null || !excludeRaw.equals(candidate)) {
				return candidate;
			}
		}
		return activePool.get(RANDOM.nextInt(activePool.size()));
	}

	private static List<Path> resolveActiveFiles(HiSplashConfig cfg) {
		List<Path> result = new ArrayList<>();
		Path dir = splashesDir();
		if (Files.isDirectory(dir)) {
			try (Stream<Path> stream = Files.list(dir)) {
				stream.filter(HiSplashStore::isTxtFile)
						.sorted(Comparator.comparing(p -> p.getFileName().toString().toLowerCase(Locale.ROOT)))
						.filter(p -> cfg.isFileEnabled(p.getFileName().toString()))
						.forEach(result::add);
			} catch (IOException e) {
				HiSplash.LOGGER.warn("Failed to scan splashes folder {}", dir, e);
			}
		}

		Path external = resolveLegacyExternalFile(cfg);
		if (external != null && cfg.isFileEnabled(external.toAbsolutePath().normalize().toString())) {
			result.add(external);
		}
		return result;
	}

	private static Path resolveLegacyExternalFile(HiSplashConfig cfg) {
		String spec = cfg.splashFile;
		if (spec == null || spec.isBlank() || HiSplashConfig.ALL_FILES.equals(spec.trim())) {
			return null;
		}
		try {
			Path raw = Path.of(spec.trim());
			if (!raw.isAbsolute()) {
				return null;
			}
			Path normalized = raw.toAbsolutePath().normalize();
			Path dir = splashesDir().toAbsolutePath().normalize();
			if (normalized.startsWith(dir)) {
				return null;
			}
			return Files.isRegularFile(normalized) ? normalized : null;
		} catch (RuntimeException e) {
			return null;
		}
	}

	private static boolean isTxtFile(Path path) {
		if (!Files.isRegularFile(path) || path.getFileName() == null) {
			return false;
		}
		return path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".txt");
	}

	private static int countFileLines(Path file) {
		int count = 0;
		try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
			String line;
			while ((line = reader.readLine()) != null) {
				if (!normalizeLine(line).isEmpty()) {
					count++;
				}
			}
		} catch (IOException | RuntimeException e) {
			return 0;
		}
		return count;
	}

	private static String computeFingerprint(HiSplashConfig cfg, List<Path> files) {
		StringBuilder sb = new StringBuilder();
		sb.append(cfg.splashFile).append('|').append(cfg.disabledFiles).append('|');
		for (Path file : files) {
			sb.append(file).append(':');
			try {
				BasicFileAttributes attrs = Files.readAttributes(file, BasicFileAttributes.class);
				sb.append(attrs.lastModifiedTime().toMillis()).append(':').append(attrs.size());
			} catch (IOException ignored) {
				sb.append('?');
			}
			sb.append(';');
		}
		return sb.toString();
	}

	private static void readSplashFile(Path file, Set<String> out) {
		try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
			String line;
			while ((line = reader.readLine()) != null) {
				String clean = normalizeLine(line);
				if (!clean.isEmpty()) {
					out.add(clean);
				}
			}
		} catch (IOException | RuntimeException e) {
			HiSplash.LOGGER.warn("Failed to read splash file {}", file, e);
		}
	}

	private static String normalizeLine(String raw) {
		if (raw == null) {
			return "";
		}
		String s = raw;
		if (!s.isEmpty() && s.charAt(0) == '\uFEFF') {
			s = s.substring(1);
		}
		s = s.trim();
		if (s.isEmpty() || s.startsWith("#")) {
			return "";
		}
		return s;
	}
}
