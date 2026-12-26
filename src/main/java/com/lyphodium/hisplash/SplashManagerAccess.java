package com.lyphodium.hisplash;

import net.minecraft.client.gui.components.SplashRenderer;

public interface SplashManagerAccess {
	SplashRenderer hisplash$rollNext(String excludeRaw);

	SplashRenderer hisplash$rebuildCurrent();
}
