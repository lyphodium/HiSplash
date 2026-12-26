package com.lyphodium.hisplash.integration;

import com.lyphodium.hisplash.HiSplash;
import com.lyphodium.hisplash.HiSplashConfig;
import com.lyphodium.hisplash.HiSplashConfig.SourceMode;
import com.lyphodium.hisplash.HiSplashLang;
import com.lyphodium.hisplash.HiSplashPlatform;
import com.lyphodium.hisplash.HiSplashStore;
import com.lyphodium.hisplash.HiSplashStore.FileEntry;
import com.lyphodium.hisplash.gui.HiSplashEditorScreen;
import dev.isxander.yacl3.api.ButtonOption;
import dev.isxander.yacl3.api.ConfigCategory;
import dev.isxander.yacl3.api.LabelOption;
import dev.isxander.yacl3.api.Option;
import dev.isxander.yacl3.api.OptionDescription;
import dev.isxander.yacl3.api.OptionGroup;
import dev.isxander.yacl3.api.YetAnotherConfigLib;
import dev.isxander.yacl3.api.controller.BooleanControllerBuilder;
import dev.isxander.yacl3.api.controller.ColorControllerBuilder;
import dev.isxander.yacl3.api.controller.EnumControllerBuilder;
import dev.isxander.yacl3.gui.YACLScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Clean two-tab YACL settings screen with animated vanilla previews on General
 * and one-click file toggles + Splash Editor launcher on Custom.
 */
public final class HiSplashYaclScreen {
	private HiSplashYaclScreen() {
	}

	private static OptionDescription previewDesc(String tooltipKey, String previewName) {
		return OptionDescription.createBuilder()
				.text(HiSplashLang.text(tooltipKey))
				.webpImage(ResourceLocation.fromNamespaceAndPath(HiSplash.MOD_ID, "textures/gui/previews/" + previewName + ".webp"))
				.build();
	}

	private static OptionDescription textDesc(String tooltipKey, Object... args) {
		return OptionDescription.createBuilder()
				.text(HiSplashLang.text(tooltipKey, args))
				.build();
	}

	public static Screen create(Screen parent) {
		HiSplashConfig cfg = HiSplash.config();
		SourceMode prevMode = cfg.sourceMode;
		boolean prevHoliday = cfg.showHolidaySplashes;
		boolean prevPlayer = cfg.showPlayerNameSplash;
		List<String> prevDisabled = new ArrayList<>(cfg.disabledFiles);

		Option<SourceMode> sourceModeOpt = Option.<SourceMode>createBuilder()
				.name(HiSplashLang.text("option.hisplash.source_mode"))
				.description(previewDesc("option.hisplash.source_mode.tooltip", "source_mode"))
				.binding(SourceMode.MIXED, () -> cfg.sourceMode, val -> cfg.sourceMode = val)
				.controller(opt -> EnumControllerBuilder.create(opt)
						.enumClass(SourceMode.class)
						.formatValue(mode -> HiSplashLang.text("option.hisplash.source_mode." + mode.name().toLowerCase())))
				.build();

		Option<Boolean> holidayOpt = Option.<Boolean>createBuilder()
				.name(HiSplashLang.text("option.hisplash.holiday_splashes"))
				.description(previewDesc("option.hisplash.holiday_splashes.tooltip", "holiday_splashes"))
				.binding(true, () -> cfg.showHolidaySplashes, val -> cfg.showHolidaySplashes = val)
				.controller(opt -> BooleanControllerBuilder.create(opt).coloured(true).onOffFormatter())
				.build();

		Option<Boolean> playerNameOpt = Option.<Boolean>createBuilder()
				.name(HiSplashLang.text("option.hisplash.player_name_splash"))
				.description(previewDesc("option.hisplash.player_name_splash.tooltip", "player_name_splash"))
				.binding(true, () -> cfg.showPlayerNameSplash, val -> cfg.showPlayerNameSplash = val)
				.controller(opt -> BooleanControllerBuilder.create(opt).coloured(true).onOffFormatter())
				.build();

		Option<Boolean> shuffleOpt = Option.<Boolean>createBuilder()
				.name(HiSplashLang.text("option.hisplash.shuffle_bag"))
				.description(previewDesc("option.hisplash.shuffle_bag.tooltip", "shuffle_bag"))
				.binding(true, () -> cfg.shuffleBag, val -> cfg.shuffleBag = val)
				.controller(opt -> BooleanControllerBuilder.create(opt).coloured(true).onOffFormatter())
				.build();

		Option<Boolean> clickCycleOpt = Option.<Boolean>createBuilder()
				.name(HiSplashLang.text("option.hisplash.click_to_cycle"))
				.description(previewDesc("option.hisplash.click_to_cycle.tooltip", "click_to_cycle"))
				.binding(true, () -> cfg.clickToCycle, val -> cfg.clickToCycle = val)
				.controller(opt -> BooleanControllerBuilder.create(opt).coloured(true).onOffFormatter())
				.build();

		Option<Color> colorOpt = Option.<Color>createBuilder()
				.name(HiSplashLang.text("option.hisplash.splash_color"))
				.description(previewDesc("option.hisplash.splash_color.tooltip", "splash_color"))
				.binding(
						new Color(HiSplashConfig.DEFAULT_COLOR),
						() -> new Color(cfg.splashColor & 0x00FFFFFF),
						val -> cfg.splashColor = val.getRGB() & 0x00FFFFFF
				)
				.controller(opt -> ColorControllerBuilder.create(opt).allowAlpha(false))
				.build();

		Option<Boolean> pulseOpt = Option.<Boolean>createBuilder()
				.name(HiSplashLang.text("option.hisplash.pulse_animation"))
				.description(previewDesc("option.hisplash.pulse_animation.tooltip", "pulse_animation"))
				.binding(true, () -> cfg.pulseAnimation, val -> cfg.pulseAnimation = val)
				.controller(opt -> BooleanControllerBuilder.create(opt).coloured(true).onOffFormatter())
				.build();

		ButtonOption openEditorBtn = ButtonOption.createBuilder()
				.name(HiSplashLang.text("option.hisplash.open_editor"))
				.text(HiSplashLang.text("option.hisplash.open_editor.button"))
				.description(textDesc("option.hisplash.open_editor.tooltip"))
				.action((screen, opt) -> {
					screen.finishOrSave();
					Minecraft mc = Minecraft.getInstance();
					if (mc != null) {
						HiSplashPlatform.setScreen(mc, new HiSplashEditorScreen(() -> open(parent, 1)));
					}
				})
				.build();

		ButtonOption openFolderBtn = ButtonOption.createBuilder()
				.name(HiSplashLang.text("option.hisplash.open_folder"))
				.text(HiSplashLang.text("option.hisplash.open_folder.button"))
				.description(textDesc("option.hisplash.open_folder.tooltip"))
				.action((screen, opt) -> HiSplash.openSplashesFolder())
				.build();

		ButtonOption reloadBtn = ButtonOption.createBuilder()
				.name(HiSplashLang.text("option.hisplash.reload_files"))
				.text(HiSplashLang.text("option.hisplash.reload_files.button"))
				.description(textDesc("option.hisplash.reload_files.tooltip", HiSplashStore.customCount(), HiSplashStore.activeFileCount()))
				.action((screen, opt) -> {
					screen.finishOrSave();
					HiSplash.reloadFilesNow();
					open(parent, 1);
				})
				.build();

		OptionGroup.Builder filesGroup = OptionGroup.createBuilder()
				.name(HiSplashLang.text("section.hisplash.files"));

		List<FileEntry> fileEntries = HiSplashStore.listFiles(cfg);
		if (fileEntries.isEmpty()) {
			filesGroup.option(LabelOption.create(HiSplashLang.text("option.hisplash.no_files_label")));
		} else {
			for (FileEntry entry : fileEntries) {
				OptionDescription desc;
				if (entry.configList()) {
					desc = textDesc("option.hisplash.file_config_tooltip", entry.lineCount());
				} else if (entry.lineCount() == 0) {
					desc = textDesc("option.hisplash.file_empty_tooltip", entry.path().toString());
				} else {
					desc = textDesc("option.hisplash.file_tooltip", entry.lineCount(), entry.path().toString());
				}
				String fileId = entry.id();
				filesGroup.option(Option.<Boolean>createBuilder()
						.name(Component.literal(entry.displayName()))
						.description(desc)
						.binding(true, () -> cfg.isFileEnabled(fileId), val -> cfg.setFileEnabled(fileId, val))
						.controller(opt -> BooleanControllerBuilder.create(opt).coloured(true).onOffFormatter())
						.build());
			}
		}

		return YetAnotherConfigLib.createBuilder()
				.title(HiSplashLang.text("screen.hisplash.title"))
				.category(ConfigCategory.createBuilder()
						.name(HiSplashLang.text("screen.hisplash.category.general"))
						.group(OptionGroup.createBuilder()
								.name(HiSplashLang.text("section.hisplash.splashes"))
								.option(sourceModeOpt)
								.option(holidayOpt)
								.option(playerNameOpt)
								.option(shuffleOpt)
								.option(clickCycleOpt)
								.build())
						.group(OptionGroup.createBuilder()
								.name(HiSplashLang.text("section.hisplash.appearance"))
								.option(colorOpt)
								.option(pulseOpt)
								.build())
						.build())
				.category(ConfigCategory.createBuilder()
						.name(HiSplashLang.text("screen.hisplash.category.custom"))
						.group(OptionGroup.createBuilder()
								.name(HiSplashLang.text("section.hisplash.manage"))
								.option(openEditorBtn)
								.option(openFolderBtn)
								.option(reloadBtn)
								.build())
						.group(filesGroup.build())
						.build())
				.save(() -> {
					boolean poolUnchanged = prevMode == cfg.sourceMode
							&& prevHoliday == cfg.showHolidaySplashes
							&& prevPlayer == cfg.showPlayerNameSplash
							&& Objects.equals(prevDisabled, cfg.disabledFiles);
					HiSplash.onConfigSaved(poolUnchanged);
				})
				.build()
				.generateScreen(parent);
	}

	public static void open(Screen parent, int tabIndex) {
		Minecraft mc = Minecraft.getInstance();
		if (mc == null) {
			return;
		}
		Screen generated = create(parent);
		HiSplashPlatform.setScreen(mc, generated);
		if (tabIndex > 0 && generated instanceof YACLScreen yacl && yacl.tabNavigationBar != null) {
			yacl.tabNavigationBar.selectTab(tabIndex, false);
		}
	}
}
