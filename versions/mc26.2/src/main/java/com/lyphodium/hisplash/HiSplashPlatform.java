package com.lyphodium.hisplash;

import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.SplashManager;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

import java.nio.file.Path;

public final class HiSplashPlatform {
	private HiSplashPlatform() {
	}

	public static SplashManager getSplashManager(Minecraft mc) {
		return mc.gui.splashManager();
	}

	public static Screen currentScreen(Minecraft mc) {
		return mc.gui.screen();
	}

	public static void setScreen(Minecraft mc, Screen screen) {
		mc.gui.setScreen(screen);
	}

	public static void openFolder(Path path) {
		Util.getPlatform().openPath(path);
	}

	public static void playCycleSound(Minecraft mc) {
		if (mc != null && mc.getSoundManager() != null) {
			mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), 1.15F, 0.25F));
		}
	}
}
