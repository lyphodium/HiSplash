package com.lyphodium.hisplash;

import net.minecraft.ChatFormatting;

public final class HiSplashFormat {
	private static final int[] LEGACY_RGB = {
			0x000000, 0x0000AA, 0x00AA00, 0x00AAAA,
			0xAA0000, 0xAA00AA, 0xFFAA00, 0xAAAAAA,
			0x555555, 0x5555FF, 0x55FF55, 0x55FFFF,
			0xFF5555, 0xFF55FF, 0xFFFF55, 0xFFFFFF
	};
	private static final char[] LEGACY_HEX = {
			'0', '1', '2', '3', '4', '5', '6', '7',
			'8', '9', 'a', 'b', 'c', 'd', 'e', 'f'
	};

	private HiSplashFormat() {
	}

	public static String formatString(String raw, String playerName) {
		if (raw == null) {
			return "";
		}
		String text = applyPlaceholders(raw, playerName);
		if (text.indexOf('&') < 0) {
			return text;
		}
		StringBuilder out = new StringBuilder(text.length());
		int len = text.length();
		for (int i = 0; i < len; i++) {
			char ch = text.charAt(i);
			if (ch == '&' && i + 1 < len) {
				char code = text.charAt(i + 1);
				if (code == '#' && i + 7 < len) {
					Integer rgb = parseHex(text, i + 2);
					if (rgb != null) {
						out.append('\u00A7').append(nearestLegacyCode(rgb));
						i += 7;
						continue;
					}
				}
				char lower = Character.toLowerCase(code);
				if (ChatFormatting.getByCode(lower) != null) {
					out.append('\u00A7').append(lower);
					i++;
					continue;
				}
			}
			out.append(ch);
		}
		return out.toString();
	}

	public static String applyPlaceholders(String raw, String playerName) {
		if (raw.indexOf('%') < 0 || playerName == null || playerName.isEmpty()) {
			return raw;
		}
		return raw.replace("%player%", playerName);
	}

	private static Integer parseHex(String text, int start) {
		int value = 0;
		for (int i = 0; i < 6; i++) {
			int d = Character.digit(text.charAt(start + i), 16);
			if (d < 0) {
				return null;
			}
			value = (value << 4) | d;
		}
		return value;
	}

	private static char nearestLegacyCode(int rgb) {
		int r = (rgb >> 16) & 0xFF;
		int g = (rgb >> 8) & 0xFF;
		int b = rgb & 0xFF;
		int bestIdx = 14;
		int bestDist = Integer.MAX_VALUE;
		for (int i = 0; i < LEGACY_RGB.length; i++) {
			int lr = (LEGACY_RGB[i] >> 16) & 0xFF;
			int lg = (LEGACY_RGB[i] >> 8) & 0xFF;
			int lb = LEGACY_RGB[i] & 0xFF;
			int dr = r - lr;
			int dg = g - lg;
			int db = b - lb;
			int dist = dr * dr + dg * dg + db * db;
			if (dist < bestDist) {
				bestDist = dist;
				bestIdx = i;
			}
		}
		return LEGACY_HEX[bestIdx];
	}
}
