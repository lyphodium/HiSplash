package com.lyphodium.hisplash.gui;

import com.lyphodium.hisplash.HiSplash;
import com.lyphodium.hisplash.HiSplashConfig;
import com.lyphodium.hisplash.HiSplashFormat;
import com.lyphodium.hisplash.HiSplashLang;
import com.lyphodium.hisplash.HiSplashPlatform;
import com.lyphodium.hisplash.HiSplashStore.FileEntry;
import com.lyphodium.hisplash.mixin.MultiLineEditBoxAccessor;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.components.MultilineTextField;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.Whence;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.joml.Matrix3x2fStack;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Built-in splash file manager and multi-line editor with matching dark panels,
 * per-file cursor/scroll memory, keyboard switching (Ctrl+Tab / Ctrl+PageUp/PageDown),
 * live tilted preview, ON/OFF pills, format chips, inline creation, and drag & drop.
 */
public final class HiSplashEditorScreen extends Screen {
	private final Runnable returnAction;
	private final HiSplashEditorController controller;

	private MultiLineEditBox editor;
	private EditBox newFileBox;
	private Button newBtn;
	private Button deleteBtn;
	private Button createOkBtn;
	private Button createCancelBtn;
	private Button folderBtn;
	private Button revertBtn;
	private Button saveBtn;
	private Button doneBtn;
	private final List<Button> chipButtons = new ArrayList<>();
	private boolean updatingEditor;

	public HiSplashEditorScreen(Runnable returnAction) {
		super(HiSplashLang.text("editor.hisplash.title"));
		this.returnAction = returnAction;
		this.controller = new HiSplashEditorController();
	}

	@Override
	protected void init() {
		super.init();
		this.controller.computeLayout(this.width, this.height);
		this.chipButtons.clear();

		int btnY = this.controller.listY + this.controller.listH + 5;
		int halfW = (this.controller.listW - 4) / 2;

		this.newBtn = this.addRenderableWidget(Button.builder(HiSplashLang.text("editor.hisplash.new_btn"), b -> openNewFilePrompt())
				.bounds(this.controller.listX, btnY, halfW, 20)
				.build());
		this.deleteBtn = this.addRenderableWidget(Button.builder(HiSplashLang.text("editor.hisplash.delete_btn"), b -> onDeleteClicked())
				.bounds(this.controller.listX + halfW + 4, btnY, this.controller.listW - halfW - 4, 20)
				.build());

		int okW = 24;
		int cancelW = 20;
		int nameW = Math.max(40, this.controller.listW - okW - cancelW - 4);
		this.newFileBox = this.addRenderableWidget(new EditBox(this.font, this.controller.listX, btnY, nameW, 20, HiSplashLang.text("editor.hisplash.new_hint")));
		this.newFileBox.setMaxLength(48);
		this.newFileBox.setHint(HiSplashLang.text("editor.hisplash.new_hint"));
		this.createOkBtn = this.addRenderableWidget(Button.builder(HiSplashLang.text("editor.hisplash.create_btn"), b -> confirmNewFile())
				.bounds(this.controller.listX + nameW + 2, btnY, okW, 20)
				.build());
		this.createCancelBtn = this.addRenderableWidget(Button.builder(HiSplashLang.text("editor.hisplash.cancel_btn"), b -> closeNewFilePrompt())
				.bounds(this.controller.listX + nameW + okW + 4, btnY, cancelW, 20)
				.build());

		this.folderBtn = this.addRenderableWidget(Button.builder(HiSplashLang.text("editor.hisplash.folder_btn"), b -> HiSplash.openSplashesFolder())
				.bounds(this.controller.listX, btnY + 23, this.controller.listW, 20)
				.build());

		this.editor = this.addRenderableWidget(MultiLineEditBox.builder()
				.setX(this.controller.editorX)
				.setY(this.controller.editorY)
				.setPlaceholder(HiSplashLang.text("editor.hisplash.placeholder"))
				.setTextColor(0xFFFFFFFF)
				.setCursorColor(0xFFFFD666)
				.setShowBackground(true)
				.setShowDecorations(true)
				.build(this.font, this.controller.editorW, this.controller.editorH, Component.empty()));
		this.editor.setCharacterLimit(128_000);
		this.editor.setValueListener(text -> {
			if (this.updatingEditor) {
				return;
			}
			int cursor = ((MultiLineEditBoxAccessor) this.editor).hisplash$textField().cursor();
			this.controller.onTextChanged(text, cursor);
			syncButtons();
		});
		loadSelectedIntoEditor();

		int cx = this.controller.editorX;
		int maxRight = this.controller.editorX + this.controller.editorW;
		for (HiSplashEditorController.FormatChip chip : HiSplashEditorController.CHIPS) {
			int cw = Math.max(24, this.font.width(chip.label()) + 10);
			if (cx + cw > maxRight) {
				break;
			}
			Component label = Component.literal(chip.label()).withStyle(style -> {
				var s = style.withColor(chip.color());
				return "&l".equals(chip.token()) ? s.withBold(true) : s;
			});
			Button btn = this.addRenderableWidget(Button.builder(label, b -> insertToken(chip.token()))
					.bounds(cx, this.controller.chipsY, cw, HiSplashEditorController.CHIP_HEIGHT)
					.tooltip(Tooltip.create(Component.literal(chip.token())))
					.build());
			this.chipButtons.add(btn);
			cx += cw + HiSplashEditorController.CHIP_GAP;
		}

		int bottomY = this.height - 25;
		int doneW = 72;
		int saveW = 78;
		int revertW = 62;
		int rightEdge = this.width - 10;
		this.doneBtn = this.addRenderableWidget(Button.builder(HiSplashLang.text("editor.hisplash.done_btn"), b -> saveAndClose())
				.bounds(rightEdge - doneW, bottomY, doneW, 20)
				.build());
		this.saveBtn = this.addRenderableWidget(Button.builder(HiSplashLang.text("editor.hisplash.save_btn"), b -> {
					saveCurrentViewState();
					this.controller.saveAll();
					syncButtons();
				})
				.bounds(rightEdge - doneW - 4 - saveW, bottomY, saveW, 20)
				.build());
		this.revertBtn = this.addRenderableWidget(Button.builder(HiSplashLang.text("editor.hisplash.revert_btn"), b -> {
					saveCurrentViewState();
					this.controller.revertSelected();
					loadSelectedIntoEditor();
					focusEditor();
					syncButtons();
				})
				.bounds(rightEdge - doneW - 4 - saveW - 4 - revertW, bottomY, revertW, 20)
				.build());

		applyNewPromptVisibility();
		syncButtons();
		if (this.controller.isCreatingFile()) {
			this.setInitialFocus(this.newFileBox);
		} else if (this.editor.active) {
			this.setInitialFocus(this.editor);
		}
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {

		if (this.editor != null && this.editor.active) {
			int cursor = ((MultiLineEditBoxAccessor) this.editor).hisplash$textField().cursor();
			this.controller.syncCursor(cursor);
			this.controller.saveViewState(cursor, this.editor.scrollAmount());
		}

		syncButtons();

		// Title
		graphics.drawCenteredString(this.font, this.title, this.width / 2, 9, HiSplashEditorController.COLOR_TEXT_MAIN);

		// Left & Right matching Ambar-Bochka dark panels
		drawPanel(graphics, this.controller.sideX, this.controller.sideY, this.controller.sideW, this.controller.sideH);
		drawPanel(graphics, this.controller.rightX, this.controller.rightY, this.controller.rightW, this.controller.rightH);

		// Left panel header + file list
		String filesHeader = HiSplashLang.text("editor.hisplash.files_header", this.controller.files().size()).getString();
		graphics.drawString(this.font, filesHeader, this.controller.listX, this.controller.sideY + 6, HiSplashEditorController.COLOR_ACCENT, true);
		graphics.fill(this.controller.listX, this.controller.sideY + 17, this.controller.listX + this.controller.listW, this.controller.sideY + 18, HiSplashEditorController.COLOR_DIVIDER);
		renderFileList(graphics, mouseX, mouseY);

		// Right panel preview + header
		drawPreviewBar(graphics, mouseX, mouseY);
		renderFileHeader(graphics, mouseX, mouseY);

		// Widgets
		super.render(graphics, mouseX, mouseY, delta);

		// Empty state overlay when no file exists
		if (this.controller.selectedEntry() == null) {
			graphics.drawCenteredString(
					this.font,
					HiSplashLang.text("editor.hisplash.no_file"),
					this.controller.editorX + this.controller.editorW / 2,
					this.controller.editorY + this.controller.editorH / 2 - 4,
					HiSplashEditorController.COLOR_TEXT_DIM
			);
		}

		// Bottom status line
		int maxStatusW = Math.max(80, this.revertBtn.getX() - 18);
		String status = this.controller.statusText();
		if (!status.isEmpty()) {
			String clipped = this.font.plainSubstrByWidth(status, maxStatusW);
			graphics.drawString(this.font, clipped, 12, this.height - 19, this.controller.statusColor(), true);
		}
	}

	private void drawPanel(GuiGraphics graphics, int x, int y, int w, int h) {
		graphics.fill(x, y, x + w, y + h, HiSplashEditorController.COLOR_BG_PANEL);
		graphics.renderOutline(x, y, w, h, HiSplashEditorController.COLOR_BORDER);
		graphics.fill(x + 1, y + 1, x + w - 1, y + 2, HiSplashEditorController.COLOR_ACCENT_SOFT);
	}

	private void renderFileList(GuiGraphics graphics, int mouseX, int mouseY) {
		int lx = this.controller.listX;
		int ly = this.controller.listY;
		int lw = this.controller.listW;
		int lh = this.controller.listH;
		int rowW = this.controller.rowWidth();

		graphics.fill(lx, ly, lx + lw, ly + lh, HiSplashEditorController.COLOR_BG_LIST);
		graphics.enableScissor(lx, ly, lx + lw, ly + lh);

		List<FileEntry> list = this.controller.files();
		int maxNameW = Math.max(36, rowW - HiSplashEditorController.PILL_WIDTH - 14);
		for (int i = 0; i < list.size(); i++) {
			FileEntry entry = list.get(i);
			int ry = this.controller.rowY(i);
			if (ry + HiSplashEditorController.ROW_HEIGHT < ly || ry > ly + lh) {
				continue;
			}
			boolean selected = entry.id().equals(this.controller.selectedId());
			boolean rowHover = mouseX >= lx && mouseX < lx + rowW
					&& mouseY >= Math.max(ly, ry) && mouseY < Math.min(ly + lh, ry + HiSplashEditorController.ROW_HEIGHT);

			int bg = selected ? HiSplashEditorController.COLOR_BG_ROW_SEL
					: (rowHover ? HiSplashEditorController.COLOR_BG_ROW_HOVER : HiSplashEditorController.COLOR_BG_ROW);
			graphics.fill(lx, ry, lx + rowW, ry + HiSplashEditorController.ROW_HEIGHT, bg);
			if (selected) {
				graphics.fill(lx, ry, lx + 3, ry + HiSplashEditorController.ROW_HEIGHT, HiSplashEditorController.COLOR_ACCENT);
				graphics.renderOutline(lx, ry, rowW, HiSplashEditorController.ROW_HEIGHT, HiSplashEditorController.COLOR_ACCENT_SOFT);
			} else if (rowHover) {
				graphics.renderOutline(lx, ry, rowW, HiSplashEditorController.ROW_HEIGHT, 0x55E2DCD2);
			}

			boolean dirty = this.controller.isDirty(entry.id());
			String name = (dirty ? "* " : "") + this.font.plainSubstrByWidth(entry.displayName(), maxNameW - (dirty ? 8 : 0));
			int nameColor = selected ? HiSplashEditorController.COLOR_TEXT_MAIN : 0xFFE2DCD2;
			graphics.drawString(this.font, name, lx + 6, ry + 5, nameColor, true);

			int lines = this.controller.activeLineCount(entry.id());
			graphics.drawString(this.font, formatLineCount(lines), lx + 6, ry + 17, HiSplashEditorController.COLOR_TEXT_DIM, false);

			int pillW = HiSplashEditorController.PILL_WIDTH;
			int pillH = HiSplashEditorController.PILL_HEIGHT;
			int px = lx + rowW - pillW - 4;
			int py = ry + (HiSplashEditorController.ROW_HEIGHT - pillH) / 2;
			boolean pillHover = rowHover && this.controller.isInTogglePill(i, mouseX, mouseY);
			int pillBg = entry.enabled() ? HiSplashEditorController.COLOR_ON_BG : HiSplashEditorController.COLOR_OFF_BG;
			int pillText = entry.enabled() ? HiSplashEditorController.COLOR_ON_TEXT : HiSplashEditorController.COLOR_OFF_TEXT;
			graphics.fill(px, py, px + pillW, py + pillH, pillBg);
			if (pillHover) {
				graphics.renderOutline(px, py, pillW, pillH, pillText);
				graphics.requestCursor(CursorTypes.POINTING_HAND);
				graphics.setTooltipForNextFrame(
						HiSplashLang.text(entry.enabled() ? "editor.hisplash.toggle_disable_tip" : "editor.hisplash.toggle_enable_tip"),
						mouseX,
						mouseY
				);
			} else {
				graphics.renderOutline(px, py, pillW, pillH, HiSplashEditorController.COLOR_BORDER);
				if (rowHover) {
					graphics.requestCursor(CursorTypes.POINTING_HAND);
					Component tip = entry.configList()
							? HiSplashLang.text("option.hisplash.file_config_tooltip", lines)
							: HiSplashLang.text("option.hisplash.file_tooltip", lines, entry.path().toString());
					graphics.setTooltipForNextFrame(tip, mouseX, mouseY);
				}
			}
			String pillLabel = HiSplashLang.text(entry.enabled() ? "editor.hisplash.toggle_on" : "editor.hisplash.toggle_off").getString();
			graphics.drawCenteredString(this.font, pillLabel, px + pillW / 2, py + 3, pillText);
		}
		graphics.disableScissor();

		// Slim amber scrollbar when list overflows
		if (this.controller.hasScrollbar()) {
			int sbX = this.controller.scrollbarX();
			graphics.fill(sbX, ly, sbX + HiSplashEditorController.SCROLLBAR_WIDTH, ly + lh, 0x66000000);
			int thumbY = this.controller.scrollbarThumbY();
			int thumbH = this.controller.scrollbarThumbHeight();
			int thumbColor = this.controller.isDraggingScrollbar() ? HiSplashEditorController.COLOR_ACCENT : 0xB8F0B23C;
			graphics.fill(sbX, thumbY, sbX + HiSplashEditorController.SCROLLBAR_WIDTH, thumbY + thumbH, thumbColor);
		}
	}

	private void drawPreviewBar(GuiGraphics graphics, int mouseX, int mouseY) {
		int px = this.controller.previewX;
		int py = this.controller.previewY;
		int pw = this.controller.previewW;
		int ph = this.controller.previewH;

		boolean hovered = this.controller.isInPreviewBar(mouseX, mouseY);
		graphics.fillGradient(px, py, px + pw, py + ph, HiSplashEditorController.COLOR_PREVIEW_TOP, HiSplashEditorController.COLOR_PREVIEW_BOT);
		graphics.renderOutline(px, py, pw, ph, hovered ? HiSplashEditorController.COLOR_ACCENT_SOFT : HiSplashEditorController.COLOR_BORDER);
		graphics.fill(px + 1, py + 1, px + pw - 1, py + 2, HiSplashEditorController.COLOR_ACCENT);

		String counter = this.controller.previewCounter();
		String tag = HiSplashLang.text("editor.hisplash.preview_label").getString() + (counter.isEmpty() ? "" : " " + counter);
		graphics.drawString(this.font, tag, px + 6, py + 5, 0xCCCDC6B8, false);

		String raw = this.controller.previewText();
		if (raw.isEmpty()) {
			graphics.drawCenteredString(this.font, HiSplashLang.text("editor.hisplash.preview_empty"), px + pw / 2, py + ph / 2 - 1, HiSplashEditorController.COLOR_TEXT_DIM);
			return;
		}

		if (hovered) {
			graphics.requestCursor(CursorTypes.POINTING_HAND);
			graphics.setTooltipForNextFrame(HiSplashLang.text("editor.hisplash.preview_tip"), mouseX, mouseY);
		}

		String playerName = this.minecraft != null && this.minecraft.getUser() != null ? this.minecraft.getUser().getName() : "Player";
		Component formatted = HiSplashFormat.format(raw, HiSplash.config().splashColor, playerName);
		int textW = Math.max(1, this.font.width(formatted));
		float maxScaleW = (pw - 32.0F) / textW;
		float scale = Math.max(0.72F, Math.min(1.45F, maxScaleW));
		if (HiSplash.config().pulseAnimation) {
			long ms = System.currentTimeMillis() % 1000L;
			float pulse = Mth.abs(Mth.sin((ms / 1000.0F) * 6.2831855F)) * 0.055F;
			scale *= (1.0F - pulse);
		}

		graphics.enableScissor(px + 2, py + 2, px + pw - 2, py + ph - 2);
		Matrix3x2fStack pose = graphics.pose();
		pose.pushMatrix();
		pose.translate(px + pw / 2.0F, py + ph / 2.0F + 4.0F);
		pose.rotate(-0.075F);
		pose.scale(scale);
		graphics.drawCenteredString(this.font, formatted, 0, -4, 0xFFFFFFFF);
		pose.popMatrix();
		graphics.disableScissor();
	}

	private void renderFileHeader(GuiGraphics graphics, int mouseX, int mouseY) {
		FileEntry entry = this.controller.selectedEntry();
		if (entry == null) {
			return;
		}
		int hy = this.controller.headerY + 2;
		String titleText = entry.displayName() + (this.controller.isDirty(entry.id()) ? " *" : "");
		int titleColor = this.controller.isDirty(entry.id()) ? HiSplashEditorController.COLOR_ACCENT : HiSplashEditorController.COLOR_TEXT_MAIN;
		graphics.drawString(this.font, titleText, this.controller.editorX + 1, hy, titleColor, true);

		String countText = formatLineCount(this.controller.selectedLineCount());
		int cursorX = this.controller.editorX + this.font.width(titleText) + 10;
		graphics.drawString(this.font, countText, cursorX, hy, HiSplashEditorController.COLOR_TEXT_DIM, false);
		cursorX += this.font.width(countText) + 8;

		if (!entry.enabled()) {
			String offLabel = HiSplashLang.text("editor.hisplash.toggle_off").getString();
			int bw = this.font.width(offLabel) + 8;
			graphics.fill(cursorX, hy - 1, cursorX + bw, hy + 10, HiSplashEditorController.COLOR_OFF_BG);
			graphics.drawCenteredString(this.font, offLabel, cursorX + bw / 2, hy + 1, HiSplashEditorController.COLOR_OFF_TEXT);
		}

		if (HiSplash.config().sourceMode == HiSplashConfig.SourceMode.VANILLA) {
			String warn = HiSplashLang.text("editor.hisplash.vanilla_warning").getString();
			int warnW = this.font.width(warn);
			int wx = this.controller.editorX + this.controller.editorW - warnW - 2;
			graphics.drawString(this.font, warn, wx, hy, HiSplashEditorController.COLOR_STATUS_WARN, true);
			if (mouseX >= wx && mouseX <= wx + warnW && mouseY >= hy - 1 && mouseY <= hy + 10) {
				graphics.setTooltipForNextFrame(HiSplashLang.text("editor.hisplash.vanilla_warning_tip"), mouseX, mouseY);
			}
		} else {
			String enc = "UTF-8";
			int encW = this.font.width(enc);
			graphics.drawString(this.font, enc, this.controller.editorX + this.controller.editorW - encW - 2, hy, 0xFF8C8478, false);
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.buttonInfo().button() == InputConstants.MOUSE_BUTTON_LEFT) {
			double mx = event.x();
			double my = event.y();

			if (this.controller.isInScrollbar(mx, my)) {
				this.controller.startScrollbarDrag(my);
				return true;
			}

			int row = this.controller.hitFileIndex(mx, my);
			if (row >= 0) {
				FileEntry entry = this.controller.files().get(row);
				if (this.controller.isInTogglePill(row, mx, my)) {
					this.controller.toggleFileEnabled(entry.id());
					HiSplashPlatform.playCycleSound(this.minecraft);
				} else {
					switchToFile(entry.id());
					HiSplashPlatform.playCycleSound(this.minecraft);
				}
				syncButtons();
				return true;
			}

			if (this.controller.isInPreviewBar(mx, my)) {
				this.controller.cyclePreview();
				HiSplashPlatform.playCycleSound(this.minecraft);
				return true;
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (this.controller.isDraggingScrollbar()) {
			this.controller.updateScrollbarDrag(event.y());
			return true;
		}
		return super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (this.controller.isDraggingScrollbar()) {
			this.controller.stopScrollbarDrag();
			return true;
		}
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if (mouseX >= this.controller.sideX && mouseX < this.controller.sideX + this.controller.sideW
				&& mouseY >= this.controller.listY && mouseY < this.controller.listY + this.controller.listH) {
			this.controller.scroll(scrollY);
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (this.controller.isCreatingFile()) {
			if (event.key() == InputConstants.KEY_RETURN || event.key() == InputConstants.KEY_NUMPADENTER) {
				confirmNewFile();
				return true;
			}
			if (event.key() == InputConstants.KEY_ESCAPE) {
				closeNewFilePrompt();
				return true;
			}
		}

		if (event.hasControlDown()) {
			if (event.key() == InputConstants.KEY_S) {
				saveCurrentViewState();
				this.controller.saveAll();
				syncButtons();
				return true;
			}
			if (event.key() == InputConstants.KEY_N) {
				openNewFilePrompt();
				return true;
			}
			if (event.key() == InputConstants.KEY_TAB || event.key() == InputConstants.KEY_PAGEDOWN) {
				stepFile(event.key() == InputConstants.KEY_TAB && event.hasShiftDown() ? -1 : 1);
				return true;
			}
			if (event.key() == InputConstants.KEY_PAGEUP) {
				stepFile(-1);
				return true;
			}
		}

		if (event.key() == InputConstants.KEY_ESCAPE) {
			if (this.controller.shouldConfirmDiscardOnEsc()) {
				return true;
			}
			closeScreen();
			return true;
		}

		return super.keyPressed(event);
	}

	@Override
	public void onFilesDrop(List<Path> paths) {
		saveCurrentViewState();
		if (this.controller.handleDroppedFiles(paths)) {
			applyNewPromptVisibility();
			loadSelectedIntoEditor();
			focusEditor();
			syncButtons();
		}
	}

	@Override
	public void onClose() {
		closeScreen();
	}

	private void switchToFile(String id) {
		saveCurrentViewState();
		boolean wasCreating = this.controller.isCreatingFile();
		if (this.controller.selectFile(id)) {
			if (wasCreating) {
				applyNewPromptVisibility();
			}
			loadSelectedIntoEditor();
			focusEditor();
		} else if (wasCreating) {
			this.controller.setCreatingFile(false);
			applyNewPromptVisibility();
			focusEditor();
		}
	}

	private void stepFile(int delta) {
		saveCurrentViewState();
		if (this.controller.selectAdjacentFile(delta)) {
			applyNewPromptVisibility();
			loadSelectedIntoEditor();
			focusEditor();
			HiSplashPlatform.playCycleSound(this.minecraft);
			syncButtons();
		}
	}

	private void openNewFilePrompt() {
		saveCurrentViewState();
		this.controller.setCreatingFile(true);
		this.newFileBox.setValue("");
		applyNewPromptVisibility();
		this.setFocused(this.newFileBox);
		this.newFileBox.setFocused(true);
	}

	private void closeNewFilePrompt() {
		this.controller.setCreatingFile(false);
		applyNewPromptVisibility();
		focusEditor();
	}

	private void confirmNewFile() {
		saveCurrentViewState();
		if (this.controller.createNewFile(this.newFileBox.getValue())) {
			applyNewPromptVisibility();
			loadSelectedIntoEditor();
			focusEditor();
			syncButtons();
		}
	}

	private void onDeleteClicked() {
		saveCurrentViewState();
		if (this.controller.clickDeleteSelected()) {
			loadSelectedIntoEditor();
			focusEditor();
		}
		syncButtons();
	}

	private void insertToken(String token) {
		if (this.editor == null || !this.editor.active) {
			return;
		}
		MultilineTextField tf = ((MultiLineEditBoxAccessor) this.editor).hisplash$textField();
		tf.insertText(token);
		this.controller.onTextChanged(this.editor.getValue(), tf.cursor());
		focusEditor();
		syncButtons();
	}

	private void saveCurrentViewState() {
		if (this.editor != null && this.editor.active) {
			int cursor = ((MultiLineEditBoxAccessor) this.editor).hisplash$textField().cursor();
			this.controller.saveViewState(cursor, this.editor.scrollAmount());
		}
	}

	private void loadSelectedIntoEditor() {
		if (this.editor == null) {
			return;
		}
		boolean hasFile = this.controller.selectedEntry() != null;
		String text = hasFile ? this.controller.currentText() : "";
		int savedCursor = hasFile ? this.controller.getSavedCursor(this.controller.selectedId()) : 0;
		double savedScroll = hasFile ? this.controller.getSavedScroll(this.controller.selectedId()) : 0.0;

		this.editor.active = hasFile;
		this.updatingEditor = true;
		this.editor.setValue(text, false);
		MultilineTextField tf = ((MultiLineEditBoxAccessor) this.editor).hisplash$textField();
		tf.setSelecting(false);
		tf.seekCursor(Whence.ABSOLUTE, Math.max(0, Math.min(savedCursor, text.length())));
		this.editor.setScrollAmount(savedScroll);
		this.updatingEditor = false;
	}

	private void focusEditor() {
		if (this.editor != null && this.editor.active) {
			this.setFocused(this.editor);
			this.editor.setFocused(true);
		}
	}

	private void applyNewPromptVisibility() {
		boolean creating = this.controller.isCreatingFile();
		this.newBtn.visible = !creating;
		this.deleteBtn.visible = !creating;
		this.newFileBox.visible = creating;
		this.createOkBtn.visible = creating;
		this.createCancelBtn.visible = creating;
	}

	private void syncButtons() {
		boolean hasFile = this.controller.selectedEntry() != null;
		boolean dirty = this.controller.hasAnyDirty();
		boolean selectedDirty = this.controller.isDirty(this.controller.selectedId());
		this.deleteBtn.active = this.controller.canDeleteSelected();
		if (this.controller.isDeleteConfirming()) {
			this.deleteBtn.setMessage(HiSplashLang.text("editor.hisplash.delete_confirm_btn").withStyle(ChatFormatting.RED));
		} else {
			this.deleteBtn.setMessage(HiSplashLang.text("editor.hisplash.delete_btn"));
		}
		this.saveBtn.active = dirty;
		this.revertBtn.active = selectedDirty;
		for (Button chip : this.chipButtons) {
			chip.active = hasFile;
		}
	}

	private void saveAndClose() {
		saveCurrentViewState();
		if (this.controller.hasAnyDirty()) {
			if (!this.controller.saveAll()) {
				return;
			}
		}
		closeScreen();
	}

	private void closeScreen() {
		if (this.returnAction != null) {
			this.returnAction.run();
		} else if (this.minecraft != null) {
			HiSplashPlatform.setScreen(this.minecraft, null);
		}
	}

	private String formatLineCount(int lines) {
		if (lines <= 0) {
			return HiSplashLang.text("editor.hisplash.lines_empty").getString();
		}
		int mod100 = lines % 100;
		int mod10 = lines % 10;
		if (mod10 == 1 && mod100 != 11) {
			return HiSplashLang.text("editor.hisplash.lines_one", lines).getString();
		}
		if (mod10 >= 2 && mod10 <= 4 && (mod100 < 12 || mod100 > 14)) {
			return HiSplashLang.text("editor.hisplash.lines_few", lines).getString();
		}
		return HiSplashLang.text("editor.hisplash.lines_count", lines).getString();
	}
}
