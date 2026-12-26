package com.lyphodium.hisplash.gui;

import com.lyphodium.hisplash.HiSplash;
import com.lyphodium.hisplash.HiSplashConfig;
import com.lyphodium.hisplash.HiSplashLang;
import com.lyphodium.hisplash.HiSplashStore;
import com.lyphodium.hisplash.HiSplashStore.FileEntry;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Pure state, file management, per-file view memory, layout math, and preview controller
 * shared across every Minecraft version's HiSplashEditorScreen view layer.
 */
public final class HiSplashEditorController {
	public record FormatChip(String label, String token, int color) {
	}

	public static final int COLOR_BG_PANEL = 0xE6140F0B;
	public static final int COLOR_BG_LIST = 0x7A090604;
	public static final int COLOR_BG_ROW = 0x68261C14;
	public static final int COLOR_BG_ROW_HOVER = 0xC0392A1C;
	public static final int COLOR_BG_ROW_SEL = 0xF044311E;
	public static final int COLOR_BORDER = 0xFF100B08;
	public static final int COLOR_DIVIDER = 0xFF3E3022;
	public static final int COLOR_ACCENT = 0xFFF0B23C;
	public static final int COLOR_ACCENT_SOFT = 0x88F0B23C;
	public static final int COLOR_PREVIEW_TOP = 0xFF1A141D;
	public static final int COLOR_PREVIEW_BOT = 0xFF2B2017;
	public static final int COLOR_ON_BG = 0xFF23512B;
	public static final int COLOR_ON_TEXT = 0xFF7BFF8C;
	public static final int COLOR_OFF_BG = 0xFF5A2424;
	public static final int COLOR_OFF_TEXT = 0xFFFF8888;
	public static final int COLOR_STATUS_IDLE = 0xFFC0B8AB;
	public static final int COLOR_STATUS_OK = 0xFF7BFF8C;
	public static final int COLOR_STATUS_WARN = 0xFFFFC15E;
	public static final int COLOR_STATUS_ERR = 0xFFFF7A7A;
	public static final int COLOR_TEXT_MAIN = 0xFFFFFFFF;
	public static final int COLOR_TEXT_DIM = 0xFFAAA298;

	public static final int ROW_HEIGHT = 30;
	public static final int ROW_GAP = 2;
	public static final int ROW_PITCH = ROW_HEIGHT + ROW_GAP;
	public static final int PILL_WIDTH = 34;
	public static final int PILL_HEIGHT = 14;
	public static final int PREVIEW_HEIGHT = 46;
	public static final int CHIP_HEIGHT = 18;
	public static final int CHIP_GAP = 3;
	public static final int SCROLLBAR_WIDTH = 4;

	public static final List<FormatChip> CHIPS = List.of(
			new FormatChip("%player%", "%player%", 0xFFFFE27A),
			new FormatChip("&a", "&a", 0xFF55FF55),
			new FormatChip("&b", "&b", 0xFF55FFFF),
			new FormatChip("&e", "&e", 0xFFFFFF55),
			new FormatChip("&c", "&c", 0xFFFF5555),
			new FormatChip("&d", "&d", 0xFFFF55FF),
			new FormatChip("&l", "&l", 0xFFFFFFFF),
			new FormatChip("&r", "&r", 0xFFBBBBBB),
			new FormatChip("#hex", "&#FFAA00", 0xFFFFAA00)
	);

	private static final long CONFIRM_TIMEOUT_MS = 3500L;

	public int sideX, sideY, sideW, sideH;
	public int listX, listY, listW, listH;
	public int rightX, rightY, rightW, rightH;
	public int previewX, previewY, previewW, previewH;
	public int headerY;
	public int editorX, editorY, editorW, editorH;
	public int chipsY;

	private List<FileEntry> files = new ArrayList<>();
	private final Map<String, String> originalBuffers = new LinkedHashMap<>();
	private final Map<String, String> editBuffers = new LinkedHashMap<>();
	private final Map<String, Integer> savedCursors = new LinkedHashMap<>();
	private final Map<String, Double> savedScrolls = new LinkedHashMap<>();
	private String selectedId;
	private double scrollOffset;
	private boolean draggingScrollbar;

	private boolean creatingFile;
	private long deleteConfirmUntilMs;
	private long discardConfirmUntilMs;

	private String statusText = "";
	private int statusColor = COLOR_STATUS_IDLE;

	private int previewCycleIndex;
	private String previewText = "";
	private String previewCounter = "";
	private int lastCursor = -1;

	public HiSplashEditorController() {
		refreshFiles(null);
		setIdleStatus();
	}

	public void computeLayout(int width, int height) {
		int pad = 10;
		sideX = pad;
		sideY = 26;
		sideW = Math.max(136, Math.min(182, width / 4));
		sideH = Math.max(120, height - sideY - 32);

		listX = sideX + 6;
		listY = sideY + 20;
		listW = sideW - 12;
		listH = Math.max(40, sideH - 76);

		rightX = sideX + sideW + 8;
		rightY = sideY;
		rightW = Math.max(186, width - rightX - pad);
		rightH = sideH;

		int inPad = 6;
		previewX = rightX + inPad;
		previewY = rightY + inPad;
		previewW = rightW - inPad * 2;
		previewH = PREVIEW_HEIGHT;

		headerY = previewY + previewH + 5;

		chipsY = rightY + rightH - inPad - CHIP_HEIGHT;
		editorX = previewX;
		editorY = headerY + 14;
		editorW = previewW;
		editorH = Math.max(54, chipsY - editorY - 5);
		clampScroll();
	}

	public void refreshFiles(String preferId) {
		HiSplashConfig cfg = HiSplash.config();
		files = new ArrayList<>(HiSplashStore.listFiles(cfg));

		if (preferId != null && findEntry(preferId) != null) {
			selectedId = preferId;
		} else if (selectedId == null || findEntry(selectedId) == null) {
			selectedId = files.isEmpty() ? null : files.get(0).id();
		}

		for (FileEntry entry : files) {
			if (!originalBuffers.containsKey(entry.id())) {
				String raw = HiSplashStore.readRawFile(cfg, entry);
				originalBuffers.put(entry.id(), raw);
				editBuffers.put(entry.id(), raw);
			}
		}
		originalBuffers.keySet().removeIf(id -> findEntry(id) == null);
		editBuffers.keySet().removeIf(id -> findEntry(id) == null);
		savedCursors.keySet().removeIf(id -> findEntry(id) == null);
		savedScrolls.keySet().removeIf(id -> findEntry(id) == null);

		clampScroll();
		ensureSelectedVisible();
		lastCursor = -1;
		updatePreview(currentText(), getSavedCursor(selectedId));
	}

	public void reloadSelectedFromDisk() {
		HiSplashConfig cfg = HiSplash.config();
		files = new ArrayList<>(HiSplashStore.listFiles(cfg));
		originalBuffers.clear();
		editBuffers.clear();
		savedCursors.clear();
		savedScrolls.clear();
		for (FileEntry entry : files) {
			String raw = HiSplashStore.readRawFile(cfg, entry);
			originalBuffers.put(entry.id(), raw);
			editBuffers.put(entry.id(), raw);
		}
		if (selectedId == null || findEntry(selectedId) == null) {
			selectedId = files.isEmpty() ? null : files.get(0).id();
		}
		HiSplash.reloadFilesNow();
		clampScroll();
		ensureSelectedVisible();
		lastCursor = -1;
		updatePreview(currentText(), 0);
		setStatus(HiSplashLang.text("editor.hisplash.status.reloaded", HiSplashStore.customCount()).getString(), COLOR_STATUS_OK);
	}

	public List<FileEntry> files() {
		return files;
	}

	public FileEntry selectedEntry() {
		return selectedId == null ? null : findEntry(selectedId);
	}

	public String selectedId() {
		return selectedId;
	}

	public void saveViewState(int cursor, double scroll) {
		if (selectedId == null) {
			return;
		}
		int maxCursor = currentText().length();
		savedCursors.put(selectedId, Math.max(0, Math.min(cursor, maxCursor)));
		savedScrolls.put(selectedId, Math.max(0.0, scroll));
	}

	public int getSavedCursor(String id) {
		if (id == null) {
			return 0;
		}
		int len = editBuffers.getOrDefault(id, "").length();
		return Math.max(0, Math.min(savedCursors.getOrDefault(id, 0), len));
	}

	public double getSavedScroll(String id) {
		if (id == null) {
			return 0.0;
		}
		return Math.max(0.0, savedScrolls.getOrDefault(id, 0.0));
	}

	public boolean selectFile(String id) {
		if (id == null || id.equals(selectedId) || findEntry(id) == null) {
			return false;
		}
		selectedId = id;
		creatingFile = false;
		deleteConfirmUntilMs = 0L;
		previewCycleIndex = 0;
		lastCursor = -1;
		ensureSelectedVisible();
		updatePreview(currentText(), getSavedCursor(id));
		return true;
	}

	public boolean selectAdjacentFile(int delta) {
		if (files.size() <= 1) {
			return false;
		}
		int currentIdx = 0;
		for (int i = 0; i < files.size(); i++) {
			if (files.get(i).id().equals(selectedId)) {
				currentIdx = i;
				break;
			}
		}
		int nextIdx = Math.floorMod(currentIdx + delta, files.size());
		return selectFile(files.get(nextIdx).id());
	}

	public String currentText() {
		if (selectedId == null) {
			return "";
		}
		return editBuffers.getOrDefault(selectedId, "");
	}

	public void onTextChanged(String newText, int cursor) {
		if (selectedId == null) {
			return;
		}
		String normalized = newText == null ? "" : newText;
		editBuffers.put(selectedId, normalized);
		savedCursors.put(selectedId, Math.max(0, Math.min(cursor, normalized.length())));
		lastCursor = cursor;
		updatePreview(normalized, cursor);
		if (isDirty(selectedId)) {
			discardConfirmUntilMs = 0L;
		}
	}

	public void syncCursor(int cursor) {
		if (cursor == lastCursor) {
			return;
		}
		lastCursor = cursor;
		if (selectedId != null) {
			int len = currentText().length();
			savedCursors.put(selectedId, Math.max(0, Math.min(cursor, len)));
		}
		updatePreview(currentText(), cursor);
	}

	public void cyclePreview() {
		List<String> lines = HiSplashStore.extractSplashLines(currentText());
		if (lines.isEmpty()) {
			previewText = "";
			previewCounter = "";
			return;
		}
		previewCycleIndex = (previewCycleIndex + 1) % lines.size();
		previewText = lines.get(previewCycleIndex);
		previewCounter = (previewCycleIndex + 1) + "/" + lines.size();
	}

	public String previewText() {
		return previewText;
	}

	public String previewCounter() {
		return previewCounter;
	}

	public boolean isDirty(String id) {
		if (id == null) {
			return false;
		}
		String orig = originalBuffers.getOrDefault(id, "");
		String edit = editBuffers.getOrDefault(id, "");
		return !orig.equals(edit);
	}

	public boolean hasAnyDirty() {
		for (FileEntry entry : files) {
			if (isDirty(entry.id())) {
				return true;
			}
		}
		return false;
	}

	public int activeLineCount(String id) {
		return HiSplashStore.countActiveLines(editBuffers.getOrDefault(id, ""));
	}

	public int selectedLineCount() {
		return selectedId == null ? 0 : activeLineCount(selectedId);
	}

	public boolean saveAll() {
		HiSplashConfig cfg = HiSplash.config();
		int savedCount = 0;
		String lastSavedName = "";
		int lastSavedLines = 0;

		for (FileEntry entry : files) {
			if (!isDirty(entry.id())) {
				continue;
			}
			String text = editBuffers.getOrDefault(entry.id(), "");
			try {
				HiSplashStore.writeRawFile(cfg, entry, text);
				originalBuffers.put(entry.id(), text);
				savedCount++;
				lastSavedName = entry.displayName();
				lastSavedLines = HiSplashStore.countActiveLines(text);
			} catch (IOException e) {
				HiSplash.LOGGER.warn("Failed to save {}", entry.path(), e);
				setStatus(HiSplashLang.text("editor.hisplash.status.save_error", entry.displayName()).getString(), COLOR_STATUS_ERR);
				return false;
			}
		}

		if (savedCount > 0) {
			HiSplash.reloadFilesNow();
			refreshFiles(selectedId);
			if (savedCount == 1) {
				setStatus(HiSplashLang.text("editor.hisplash.status.saved_one", lastSavedName, lastSavedLines).getString(), COLOR_STATUS_OK);
			} else {
				setStatus(HiSplashLang.text("editor.hisplash.status.saved_many", savedCount).getString(), COLOR_STATUS_OK);
			}
			discardConfirmUntilMs = 0L;
		}
		return true;
	}

	public void revertSelected() {
		if (selectedId == null || !isDirty(selectedId)) {
			return;
		}
		String orig = originalBuffers.getOrDefault(selectedId, "");
		editBuffers.put(selectedId, orig);
		savedCursors.put(selectedId, Math.min(getSavedCursor(selectedId), orig.length()));
		lastCursor = -1;
		updatePreview(orig, getSavedCursor(selectedId));
		discardConfirmUntilMs = 0L;
		setStatus(HiSplashLang.text("editor.hisplash.status.reverted").getString(), COLOR_STATUS_WARN);
	}

	public boolean toggleFileEnabled(String id) {
		FileEntry entry = findEntry(id);
		if (entry == null) {
			return false;
		}
		HiSplashConfig cfg = HiSplash.config();
		boolean next = !entry.enabled();
		cfg.setFileEnabled(id, next);
		cfg.save();
		HiSplash.reloadFilesNow();
		refreshFiles(selectedId);
		String key = next ? "editor.hisplash.status.enabled" : "editor.hisplash.status.disabled";
		setStatus(HiSplashLang.text(key, entry.displayName()).getString(), next ? COLOR_STATUS_OK : COLOR_STATUS_WARN);
		return next;
	}

	public boolean isCreatingFile() {
		return creatingFile;
	}

	public void setCreatingFile(boolean creating) {
		this.creatingFile = creating;
		this.deleteConfirmUntilMs = 0L;
	}

	public boolean createNewFile(String rawName) {
		try {
			Path created = HiSplashStore.createFile(rawName);
			String name = created.getFileName().toString();
			HiSplash.config().setFileEnabled(name, true);
			HiSplash.config().save();
			HiSplash.reloadFilesNow();
			creatingFile = false;
			refreshFiles(name);
			savedCursors.put(name, editBuffers.getOrDefault(name, "").length());
			savedScrolls.put(name, 0.0);
			setStatus(HiSplashLang.text("editor.hisplash.status.created", name).getString(), COLOR_STATUS_OK);
			return true;
		} catch (IllegalArgumentException e) {
			String key = "already_exists".equals(e.getMessage())
					? "editor.hisplash.status.exists"
					: "editor.hisplash.status.invalid_name";
			setStatus(HiSplashLang.text(key).getString(), COLOR_STATUS_ERR);
			return false;
		} catch (IOException e) {
			HiSplash.LOGGER.warn("Failed to create splash file {}", rawName, e);
			setStatus(HiSplashLang.text("editor.hisplash.status.create_error").getString(), COLOR_STATUS_ERR);
			return false;
		}
	}

	public boolean isDeleteConfirming() {
		return deleteConfirmUntilMs > System.currentTimeMillis();
	}

	public boolean canDeleteSelected() {
		FileEntry entry = selectedEntry();
		return entry != null && !entry.external();
	}

	public boolean clickDeleteSelected() {
		FileEntry entry = selectedEntry();
		if (entry == null || entry.external()) {
			return false;
		}
		if (!isDeleteConfirming()) {
			deleteConfirmUntilMs = System.currentTimeMillis() + CONFIRM_TIMEOUT_MS;
			setStatus(HiSplashLang.text("editor.hisplash.status.delete_confirm", entry.displayName()).getString(), COLOR_STATUS_ERR);
			return false;
		}
		deleteConfirmUntilMs = 0L;
		try {
			String deletedName = entry.displayName();
			String deletedId = entry.id();
			HiSplashStore.deleteFile(HiSplash.config(), entry);
			originalBuffers.remove(deletedId);
			editBuffers.remove(deletedId);
			savedCursors.remove(deletedId);
			savedScrolls.remove(deletedId);
			selectedId = null;
			HiSplash.reloadFilesNow();
			refreshFiles(null);
			setStatus(HiSplashLang.text("editor.hisplash.status.deleted", deletedName).getString(), COLOR_STATUS_WARN);
			return true;
		} catch (IOException e) {
			HiSplash.LOGGER.warn("Failed to delete {}", entry.path(), e);
			setStatus(HiSplashLang.text("editor.hisplash.status.delete_error", entry.displayName()).getString(), COLOR_STATUS_ERR);
			return false;
		}
	}

	public boolean handleDroppedFiles(List<Path> paths) {
		List<String> imported = HiSplashStore.importFiles(HiSplash.config(), paths);
		if (imported.isEmpty()) {
			setStatus(HiSplashLang.text("editor.hisplash.status.drop_invalid").getString(), COLOR_STATUS_ERR);
			return false;
		}
		for (String name : imported) {
			originalBuffers.remove(name);
			editBuffers.remove(name);
			savedCursors.remove(name);
			savedScrolls.remove(name);
		}
		refreshFiles(imported.get(0));
		HiSplash.reloadFilesNow();
		if (imported.size() == 1) {
			FileEntry e = findEntry(imported.get(0));
			int count = e != null ? e.lineCount() : 0;
			setStatus(HiSplashLang.text("editor.hisplash.status.imported_one", imported.get(0), count).getString(), COLOR_STATUS_OK);
		} else {
			setStatus(HiSplashLang.text("editor.hisplash.status.imported_many", imported.size()).getString(), COLOR_STATUS_OK);
		}
		return true;
	}

	public boolean shouldConfirmDiscardOnEsc() {
		if (!hasAnyDirty()) {
			return false;
		}
		long now = System.currentTimeMillis();
		if (discardConfirmUntilMs > now) {
			discardConfirmUntilMs = 0L;
			return false;
		}
		discardConfirmUntilMs = now + CONFIRM_TIMEOUT_MS;
		setStatus(HiSplashLang.text("editor.hisplash.status.unsaved_esc").getString(), COLOR_STATUS_WARN);
		return true;
	}

	public void setStatus(String text, int color) {
		this.statusText = text == null ? "" : text;
		this.statusColor = color;
	}

	public void setIdleStatus() {
		setStatus(HiSplashLang.text("editor.hisplash.status.drop_hint").getString(), COLOR_STATUS_IDLE);
	}

	public String statusText() {
		return statusText;
	}

	public int statusColor() {
		return statusColor;
	}

	public int contentHeight() {
		return Math.max(0, files.size() * ROW_PITCH - (files.isEmpty() ? 0 : ROW_GAP));
	}

	public int maxScroll() {
		return Math.max(0, contentHeight() - listH);
	}

	public boolean hasScrollbar() {
		return maxScroll() > 0;
	}

	public int rowWidth() {
		return hasScrollbar() ? Math.max(40, listW - SCROLLBAR_WIDTH - 2) : listW;
	}

	public int scrollbarX() {
		return listX + listW - SCROLLBAR_WIDTH;
	}

	public int scrollbarThumbHeight() {
		int content = Math.max(1, contentHeight());
		return Math.max(18, Math.min(listH, (int) Math.round((listH * (double) listH) / content)));
	}

	public int scrollbarThumbY() {
		int max = maxScroll();
		if (max <= 0) {
			return listY;
		}
		int track = Math.max(1, listH - scrollbarThumbHeight());
		return listY + (int) Math.round((scrollOffset / max) * track);
	}

	public boolean isInScrollbar(double mouseX, double mouseY) {
		return hasScrollbar()
				&& mouseX >= scrollbarX() - 1 && mouseX <= listX + listW
				&& mouseY >= listY && mouseY < listY + listH;
	}

	public void startScrollbarDrag(double mouseY) {
		draggingScrollbar = true;
		updateScrollbarDrag(mouseY);
	}

	public boolean isDraggingScrollbar() {
		return draggingScrollbar;
	}

	public void stopScrollbarDrag() {
		draggingScrollbar = false;
	}

	public void updateScrollbarDrag(double mouseY) {
		if (!draggingScrollbar || !hasScrollbar()) {
			return;
		}
		int thumbH = scrollbarThumbHeight();
		int track = Math.max(1, listH - thumbH);
		double ratio = (mouseY - listY - thumbH / 2.0) / track;
		scrollOffset = Math.max(0.0, Math.min(1.0, ratio)) * maxScroll();
		clampScroll();
	}

	public double scrollOffset() {
		return scrollOffset;
	}

	public void scroll(double deltaY) {
		scrollOffset -= deltaY * 22.0;
		clampScroll();
	}

	private void clampScroll() {
		int max = maxScroll();
		if (scrollOffset < 0) {
			scrollOffset = 0;
		} else if (scrollOffset > max) {
			scrollOffset = max;
		}
	}

	private void ensureSelectedVisible() {
		if (selectedId == null) {
			return;
		}
		for (int i = 0; i < files.size(); i++) {
			if (files.get(i).id().equals(selectedId)) {
				int top = i * ROW_PITCH;
				int bot = top + ROW_HEIGHT;
				if (top < scrollOffset) {
					scrollOffset = top;
				} else if (bot > scrollOffset + listH) {
					scrollOffset = bot - listH;
				}
				clampScroll();
				break;
			}
		}
	}

	public int rowY(int index) {
		return listY + index * ROW_PITCH - (int) Math.round(scrollOffset);
	}

	public int hitFileIndex(double mouseX, double mouseY) {
		int maxX = listX + rowWidth();
		if (mouseX < listX || mouseX >= maxX || mouseY < listY || mouseY >= listY + listH) {
			return -1;
		}
		double relY = mouseY - listY + scrollOffset;
		if (relY < 0) {
			return -1;
		}
		int idx = (int) (relY / ROW_PITCH);
		return idx >= 0 && idx < files.size() ? idx : -1;
	}

	public boolean isInTogglePill(int rowIndex, double mouseX, double mouseY) {
		int ry = rowY(rowIndex);
		int px = listX + rowWidth() - PILL_WIDTH - 4;
		int py = ry + (ROW_HEIGHT - PILL_HEIGHT) / 2;
		return mouseX >= px && mouseX < px + PILL_WIDTH && mouseY >= py && mouseY < py + PILL_HEIGHT;
	}

	public boolean isInPreviewBar(double mouseX, double mouseY) {
		return mouseX >= previewX && mouseX < previewX + previewW
				&& mouseY >= previewY && mouseY < previewY + previewH;
	}

	private FileEntry findEntry(String id) {
		for (FileEntry entry : files) {
			if (entry.id().equals(id)) {
				return entry;
			}
		}
		return null;
	}

	private void updatePreview(String rawText, int cursor) {
		List<String> lines = HiSplashStore.extractSplashLines(rawText);
		if (lines.isEmpty()) {
			previewText = "";
			previewCounter = "";
			previewCycleIndex = 0;
			return;
		}
		String atCursor = HiSplashStore.lineAtCursor(rawText, cursor);
		if (!atCursor.isEmpty()) {
			int idx = lines.indexOf(atCursor);
			previewText = atCursor;
			if (idx >= 0) {
				previewCycleIndex = idx;
				previewCounter = (idx + 1) + "/" + lines.size();
			} else {
				previewCounter = String.valueOf(lines.size());
			}
			return;
		}
		if (previewCycleIndex >= lines.size()) {
			previewCycleIndex = 0;
		}
		previewText = lines.get(previewCycleIndex);
		previewCounter = (previewCycleIndex + 1) + "/" + lines.size();
	}
}
