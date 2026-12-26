package com.lyphodium.hisplash;

import com.mojang.blaze3d.Blaze3D;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.SplashManager;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

import java.nio.file.Path;

/**
 * Small version-specific bridge for Minecraft APIs that shift between 1.20.x, 1.21.x, and 26.x.
 */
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
		Blaze3D.openPath(path);
	}

	public static void playCycleSound(Minecraft mc) {
		if (mc != null && mc.getSoundManager() != null) {
			mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.15F, 0.25F));
		}
	}
}
