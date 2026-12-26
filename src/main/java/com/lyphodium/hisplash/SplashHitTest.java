package com.lyphodium.hisplash;

public final class SplashHitTest {
	private static final float OFFSET_X = 123.0F;
	private static final float OFFSET_Y = 69.0F;
	private static final float BASE_SCALE = 1.75F;
	private static final float INV_COS = (float) Math.cos(Math.toRadians(20.0));
	private static final float INV_SIN = (float) Math.sin(Math.toRadians(20.0));

	private static int lastScreenWidth;
	private static int lastTextWidth;
	private static long lastRenderNs;

	private SplashHitTest() {
	}

	public static void record(int screenWidth, int textWidth) {
		lastScreenWidth = screenWidth;
		lastTextWidth = textWidth;
		lastRenderNs = System.nanoTime();
	}

	public static boolean isHovered(double mouseX, double mouseY) {
		if (lastTextWidth <= 0 || System.nanoTime() - lastRenderNs > 250_000_000L) {
			return false;
		}
		float scale = BASE_SCALE * 100.0F / (lastTextWidth + 32.0F);
		if (scale <= 0.01F) {
			return false;
		}
		double dx = mouseX - (lastScreenWidth / 2.0 + OFFSET_X);
		double dy = mouseY - OFFSET_Y;
		double lx = dx * INV_COS - dy * INV_SIN;
		double ly = dx * INV_SIN + dy * INV_COS;
		double tx = lx / scale;
		double ty = ly / scale;
		double halfW = lastTextWidth / 2.0 + 6.0;
		return tx >= -halfW && tx <= halfW && ty >= -12.0 && ty <= 5.0;
	}
}
