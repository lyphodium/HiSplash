package com.lyphodium.hisplash;

import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;

public final class HiSplash implements ClientModInitializer {
	public static final String MOD_ID = "hisplash";
	public static final String AUTHOR = "lyphodium";
	public static final String TEAM = "Ambar-Bochka Team";
	public static final String GITHUB_URL = "https://github.com/lyphodium";
	public static final Logger LOGGER = LoggerFactory.getLogger("HiSplash");

	private static HiSplashConfig config;
	private static int revision = 1;
	private static boolean pendingStyleOnly;

	@Override
	public void onInitializeClient() {
		config = HiSplashConfig.load();
		HiSplashStore.ensureFolderAndTemplate();
		HiSplashStore.reloadCustom(config, true);
		LOGGER.info("HiSplash initialized (mode={}, custom={})", config.sourceMode, HiSplashStore.customCount());
	}

	public static HiSplashConfig config() {
		if (config == null) {
			config = HiSplashConfig.load();
		}
		return config;
	}

	public static int revision() {
		return revision;
	}

	public static boolean isPendingStyleOnly() {
		return pendingStyleOnly;
	}

	public static void onConfigSaved(boolean styleOnly) {
		HiSplashConfig cfg = config();
		cfg.save();
		if (!styleOnly) {
			HiSplashStore.reloadCustom(cfg, true);
		}
		pendingStyleOnly = styleOnly;
		revision++;
	}

	public static int reloadFilesNow() {
		int count = HiSplashStore.reloadCustom(config(), true);
		pendingStyleOnly = false;
		revision++;
		return count;
	}

	public static Path splashesDir() {
		return HiSplashStore.splashesDir();
	}

	public static void openSplashesFolder() {
		HiSplashStore.ensureFolderAndTemplateIfEmpty();
		HiSplashPlatform.openFolder(splashesDir());
	}
}
