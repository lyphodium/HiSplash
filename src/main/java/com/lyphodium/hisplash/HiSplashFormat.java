package com.lyphodium.hisplash;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

public final class HiSplashFormat {
	private HiSplashFormat() {
	}

	public static Component format(String raw, int defaultRgb, String playerName) {
		if (raw == null) {
			return Component.empty();
		}
		String text = applyPlaceholders(raw, playerName);
		Style baseStyle = Style.EMPTY.withColor(defaultRgb & 0x00FFFFFF);
		if (text.indexOf('&') < 0 && text.indexOf('\u00A7') < 0) {
			return Component.literal(text).setStyle(baseStyle);
		}

		MutableComponent root = Component.empty();
		Style current = baseStyle;
		StringBuilder buf = new StringBuilder(text.length());
		int len = text.length();

		for (int i = 0; i < len; i++) {
			char ch = text.charAt(i);
			if ((ch == '&' || ch == '\u00A7') && i + 1 < len) {
				char code = text.charAt(i + 1);
				if (code == '#' && i + 7 < len) {
					Integer rgb = parseHex(text, i + 2);
					if (rgb != null) {
						flush(root, buf, current);
						current = Style.EMPTY.withColor(rgb);
						i += 7;
						continue;
					}
				}
				char lower = Character.toLowerCase(code);
				ChatFormatting fmt = ChatFormatting.getByCode(lower);
				if (fmt != null) {
					flush(root, buf, current);
					if (fmt == ChatFormatting.RESET) {
						current = baseStyle;
					} else if ((lower >= '0' && lower <= '9') || (lower >= 'a' && lower <= 'f')) {
						current = Style.EMPTY.withColor(fmt);
					} else {
						current = current.applyLegacyFormat(fmt);
					}
					i++;
					continue;
				}
			}
			buf.append(ch);
		}
		flush(root, buf, current);
		return root;
	}

	public static String applyPlaceholders(String raw, String playerName) {
		if (raw.indexOf('%') < 0 || playerName == null || playerName.isEmpty()) {
			return raw;
		}
		return raw.replace("%player%", playerName);
	}

	private static void flush(MutableComponent root, StringBuilder buf, Style style) {
		if (buf.length() == 0) {
			return;
		}
		root.append(Component.literal(buf.toString()).setStyle(style));
		buf.setLength(0);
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
}
