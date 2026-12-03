package vao211.spellenginestatview.client.gui;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attribute;
import org.lwjgl.glfw.GLFW;
import vao211.spellenginestatview.client.input.ModKeyBindings;
import vao211.spellenginestatview.client.mixin.AbstractContainerScreenAccessor;
import vao211.spellenginestatview.client.stat.StatCategory;
import vao211.spellenginestatview.client.stat.StatCollector;
import vao211.spellenginestatview.client.stat.StatEditSpec;
import vao211.spellenginestatview.client.stat.StatEntry;
import vao211.spellenginestatview.compat.AttributeSyncHelper;
import vao211.spellenginestatview.config.ModConfig;
import vao211.spellenginestatview.dev.DevNetworking;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class StatPanelController {
	public enum FilterTab {
		ALL("gui.spellenginestatview.tab.all"),
		BASIC("gui.spellenginestatview.tab.basic"),
		MAGE("gui.spellenginestatview.tab.mage"),
		ARCHER("gui.spellenginestatview.tab.archer"),
		SPECIAL("gui.spellenginestatview.tab.special");

		private final String translationKey;

		FilterTab(String translationKey) {
			this.translationKey = translationKey;
		}

		public String translationKey() {
			return translationKey;
		}

		public boolean accepts(StatCategory category) {
			return switch (this) {
				case ALL -> true;
				case BASIC -> category == StatCategory.BASIC;
				case MAGE -> category == StatCategory.MAGE;
				case ARCHER -> category == StatCategory.ARCHER;
				case SPECIAL -> category == StatCategory.RAGE || category == StatCategory.WITCHER || category == StatCategory.CUSTOM;
			};
		}
	}

	private record RowItem(StatCategory sectionHeader, StatEntry stat) {
	}

	private record AvailableAttrItem(
			String builtInKey,
			StatCategory builtInCategory,
			Component builtInLabel,
			ResourceLocation id,
			Attribute attribute,
			ModConfig.CustomStatConfig existingConfig
	) {
		boolean isBuiltIn() {
			return builtInKey != null;
		}
	}

	private static final int HEADER_HEIGHT = 18;
	private static final int TABS_HEIGHT = 15;
	private static final int DEV_BAR_HEIGHT = 16;
	private static final int DEV_EDITOR_HEIGHT = 44;
	private static final int SECTION_ROW_HEIGHT = 14;
	private static final int STAT_ROW_HEIGHT = 13;
	private static final int PADDING = 5;
	private static final int TOGGLE_BTN_SIZE = 16;
	private static final int RESIZE_MARGIN = 5;
	private static final int SETTINGS_CONTROLS_HEIGHT = 56;
	private static final int PICKER_ROW_HEIGHT = 13;

	private static final Set<String> BUILT_IN_COVERED_ATTRIBUTES = Set.of(
			"minecraft:generic.max_health",
			"minecraft:generic.armor",
			"minecraft:generic.armor_toughness",
			"minecraft:generic.attack_damage",
			"minecraft:generic.attack_speed",
			"minecraft:generic.movement_speed",
			"critical_strike:chance",
			"critical_strike:damage",
			"spell_power:critical_chance",
			"spell_power:critical_damage",
			"spell_power:haste",
			"spell_power:resistance.generic",
			"spell_power:generic",
			"spell_power:frost",
			"spell_power:fire",
			"spell_power:arcane",
			"spell_power:air",
			"spell_power:earth",
			"spell_power:water",
			"spell_power:healing",
			"spell_power:soul",
			"spell_power:lightning",
			"spell_engine:evasion_chance",
			"spell_engine:healing_taken",
			"spell_engine:damage_taken",
			"more_rpg_classes:rage_modifier",
			"mrpg_lib:rage_modifier"
	);

	private static boolean panelOpen = false;
	private static boolean settingsOpen = false;
	private static boolean devModeActive = false;
	private static FilterTab activeTab = FilterTab.ALL;
	private static double scrollOffset = 0.0;
	private static int maxScroll = 0;
	private static double settingsScrollOffset = 0.0;
	private static int maxSettingsScroll = 0;

	// Dev Mode inline editor state
	private static ResourceLocation editingAttrId = null;
	private static String editingLabel = "";
	private static String editInputText = "";
	private static boolean editSelectAll = false;
	private static List<RowItem> lastRenderedRows = List.of();
	private static List<StatEntry> lastCollectedEntries = List.of();

	// Drag & Resize interaction states
	private static boolean draggingPanel = false;
	private static int dragOffsetX = 0;
	private static int dragOffsetY = 0;
	private static boolean draggingToggleBtn = false;
	private static int btnDragOffsetX = 0;
	private static int btnDragOffsetY = 0;
	private static boolean resizingRight = false;
	private static boolean resizingBottom = false;
	private static int resizeStartMouseX = 0;
	private static int resizeStartMouseY = 0;
	private static int resizeStartW = 0;
	private static int resizeStartH = 0;
	private static boolean draggingScrollbar = false;

	// Last computed screen-space bounds
	private static int panelX, panelY, panelWidth, panelHeight;
	private static int localW, localH;
	private static float currentScale = 1.0f;
	private static int btnX, btnY;
	private static boolean shortcutWasDown = false;
	private static long lastRawScrollNano = 0L;

	private StatPanelController() {
	}

	public static boolean isSupportedInventoryScreen(Screen screen) {
		return screen instanceof InventoryScreen || screen instanceof CreativeModeInventoryScreen;
	}

	public static void setDevModeFromServer(boolean enabled) {
		devModeActive = enabled;
		if (!enabled) {
			cancelInlineEdit();
		}
	}

	private static boolean canEnableDevModeClient(LocalPlayer player) {
		return player != null && player.hasPermissions(2) && player.isCreative();
	}

	private static void cancelInlineEdit() {
		editingAttrId = null;
		editingLabel = "";
		editInputText = "";
		editSelectAll = false;
	}

	private static StatEditSpec findEditingSpec() {
		if (editingAttrId == null) {
			return null;
		}
		for (StatEntry entry : lastCollectedEntries) {
			if (entry.editSpec() != null && editingAttrId.equals(entry.editSpec().attributeId())) {
				return entry.editSpec();
			}
		}
		return null;
	}

	private static int currentDevBarHeight() {
		if (!devModeActive || settingsOpen) {
			return 0;
		}
		return editingAttrId != null ? DEV_EDITOR_HEIGHT : DEV_BAR_HEIGHT;
	}

	private static int statsListTop() {
		return HEADER_HEIGHT + TABS_HEIGHT + 2 + currentDevBarHeight();
	}

	public static void onScreenInit(Screen screen) {
		ModConfig cfg = ModConfig.get();
		shortcutWasDown = ModKeyBindings.isPhysicallyDown();
		clearDragStates();
		cancelInlineEdit();
		settingsOpen = false;
		if (!cfg.pinned) {
			panelOpen = false;
		} else {
			panelOpen = true;
		}
	}

	public static void onScreenRemove(Screen screen) {
		shortcutWasDown = false;
		clearDragStates();
		cancelInlineEdit();
		settingsOpen = false;
		if (!ModConfig.get().pinned) {
			panelOpen = false;
		}
	}

	private static void clearDragStates() {
		draggingPanel = false;
		draggingToggleBtn = false;
		resizingRight = false;
		resizingBottom = false;
		draggingScrollbar = false;
	}

	public static boolean onAllowKeyPress(Screen screen, int keyCode, int scanCode, int modifiers) {
		if (!isSupportedInventoryScreen(screen) || ModKeyBindings.TOGGLE_STAT_PANEL == null) {
			return true;
		}
		if (panelOpen && devModeActive && !settingsOpen && editingAttrId != null) {
			return handleInlineEditKey(keyCode, modifiers);
		}
		if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
			return true;
		}
		if (screen.getFocused() instanceof EditBox editBox && editBox.canConsumeInput() && !ModKeyBindings.isModifierKeyBound()) {
			return true;
		}
		if (ModKeyBindings.TOGGLE_STAT_PANEL.matches(keyCode, scanCode)) {
			if (!shortcutWasDown) {
				shortcutWasDown = true;
				panelOpen = !panelOpen;
			}
			return ModKeyBindings.isModifierKeyBound();
		}

		// Keyboard scrolling when panel is open and hovered
		if (panelOpen) {
			Minecraft mc = Minecraft.getInstance();
			double gx = mc.mouseHandler.xpos() * mc.getWindow().getGuiScaledWidth() / mc.getWindow().getScreenWidth();
			double gy = mc.mouseHandler.ypos() * mc.getWindow().getGuiScaledHeight() / mc.getWindow().getScreenHeight();
			if (isInside(gx, gy, panelX, panelY, panelWidth, panelHeight)) {
				if (keyCode == GLFW.GLFW_KEY_DOWN) {
					applyScrollDelta(-1.0);
					return false;
				} else if (keyCode == GLFW.GLFW_KEY_UP) {
					applyScrollDelta(1.0);
					return false;
				} else if (keyCode == GLFW.GLFW_KEY_PAGE_DOWN) {
					applyScrollDelta(-4.0);
					return false;
				} else if (keyCode == GLFW.GLFW_KEY_PAGE_UP) {
					applyScrollDelta(4.0);
					return false;
				}
			}
		}
		return true;
	}

	public static void onAfterKeyRelease(Screen screen, int keyCode, int scanCode, int modifiers) {
		if (ModKeyBindings.TOGGLE_STAT_PANEL != null && ModKeyBindings.TOGGLE_STAT_PANEL.matches(keyCode, scanCode)) {
			shortcutWasDown = false;
		}
	}

	public static boolean onRawMouseScroll(Screen screen, double mouseX, double mouseY, double scrollAmount) {
		if (!isSupportedInventoryScreen(screen) || !panelOpen) {
			return false;
		}
		if (isInside(mouseX, mouseY, panelX, panelY, panelWidth, panelHeight)) {
			lastRawScrollNano = System.nanoTime();
			applyScrollDelta(scrollAmount);
			return true;
		}
		return false;
	}

	public static boolean onAllowMouseScroll(Screen screen, double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
		if (!isSupportedInventoryScreen(screen) || !panelOpen) {
			return true;
		}
		if (isInside(mouseX, mouseY, panelX, panelY, panelWidth, panelHeight)) {
			// Avoid double-applying if MouseHandlerMixin just handled this scroll event
			if (System.nanoTime() - lastRawScrollNano > 5_000_000L) {
				double delta = verticalAmount != 0.0 ? verticalAmount : horizontalAmount;
				applyScrollDelta(delta);
			}
			return false;
		}
		return true;
	}

	private static void applyScrollDelta(double delta) {
		if (settingsOpen) {
			if (maxSettingsScroll > 0) {
				settingsScrollOffset = Mth.clamp(settingsScrollOffset - delta * 20.0, 0.0, maxSettingsScroll);
			}
		} else {
			if (maxScroll > 0) {
				scrollOffset = Mth.clamp(scrollOffset - delta * 20.0, 0.0, maxScroll);
			}
		}
	}

	public static boolean onAllowMouseClick(Screen screen, double mouseX, double mouseY, int button) {
		if (!isSupportedInventoryScreen(screen)) {
			return true;
		}

		if (ModKeyBindings.TOGGLE_STAT_PANEL != null && ModKeyBindings.TOGGLE_STAT_PANEL.matchesMouse(button)) {
			if (!shortcutWasDown) {
				shortcutWasDown = true;
				panelOpen = !panelOpen;
				return false;
			}
		}

		if (button == 0 && isInside(mouseX, mouseY, btnX, btnY, TOGGLE_BTN_SIZE, TOGGLE_BTN_SIZE)) {
			if (panelOpen && settingsOpen) {
				draggingToggleBtn = true;
				btnDragOffsetX = (int) mouseX - btnX;
				btnDragOffsetY = (int) mouseY - btnY;
			} else {
				panelOpen = !panelOpen;
			}
			return false;
		}

		if (!panelOpen || !isInside(mouseX, mouseY, panelX, panelY, panelWidth, panelHeight)) {
			return true;
		}

		if (button == 0) {
			ModConfig cfg = ModConfig.get();

			// Check resize edges / bottom-right grip FIRST (only in Edit/Settings mode)
			if (settingsOpen) {
				boolean nearRight = mouseX >= panelX + panelWidth - RESIZE_MARGIN && mouseX <= panelX + panelWidth;
				boolean nearBottom = mouseY >= panelY + panelHeight - RESIZE_MARGIN && mouseY <= panelY + panelHeight;
				boolean onCornerGrip = mouseX >= panelX + panelWidth - 9 && mouseY >= panelY + panelHeight - 9;
				if ((onCornerGrip || nearRight || nearBottom) && (mouseY > panelY + HEADER_HEIGHT * currentScale || nearRight)) {
					// Avoid stealing close button at top-right corner
					double localCheckY = (mouseY - panelY) / currentScale;
					if (localCheckY > HEADER_HEIGHT || onCornerGrip || nearBottom) {
						resizingRight = onCornerGrip || nearRight;
						resizingBottom = onCornerGrip || nearBottom;
						resizeStartMouseX = (int) mouseX;
						resizeStartMouseY = (int) mouseY;
						resizeStartW = cfg.panelWidth;
						resizeStartH = cfg.panelHeight;
						return false;
					}
				}
			}

			// Convert click into local scaled panel coordinates
			double lx = (mouseX - panelX) / currentScale;
			double ly = (mouseY - panelY) / currentScale;

			// Header buttons: [x] Close, [*] Pin, [S] Settings, [D] Dev Mode (when active or Creative+Cheats), [R] Reset Pos
			Minecraft mc = Minecraft.getInstance();
			boolean showDevButton = devModeActive || canEnableDevModeClient(mc.player);
			int closeX = localW - 14;
			int pinX = closeX - 13;
			int gearX = pinX - 13;
			int devX = gearX - 13;
			int resetX = showDevButton ? (devX - 13) : (gearX - 13);
			int headerBtnY = 3;

			if (isInside(lx, ly, closeX, headerBtnY, 11, 11)) {
				panelOpen = false;
				cancelInlineEdit();
				cfg.pinned = false;
				ModConfig.save();
				return false;
			}
			if (isInside(lx, ly, pinX, headerBtnY, 11, 11)) {
				cfg.pinned = !cfg.pinned;
				ModConfig.save();
				return false;
			}
			if (isInside(lx, ly, gearX, headerBtnY, 11, 11)) {
				settingsOpen = !settingsOpen;
				cancelInlineEdit();
				return false;
			}
			if (showDevButton && isInside(lx, ly, devX, headerBtnY, 11, 11)) {
				if (devModeActive) {
					cancelInlineEdit();
					if (ClientPlayNetworking.canSend(DevNetworking.ToggleDevModePayload.TYPE)) {
						ClientPlayNetworking.send(new DevNetworking.ToggleDevModePayload(false));
					} else {
						devModeActive = false;
					}
				} else if (canEnableDevModeClient(mc.player)) {
					if (ClientPlayNetworking.canSend(DevNetworking.ToggleDevModePayload.TYPE)) {
						ClientPlayNetworking.send(new DevNetworking.ToggleDevModePayload(true));
					}
				}
				return false;
			}
			if (cfg.hasCustomPosition && isInside(lx, ly, resetX, headerBtnY, 11, 11)) {
				cfg.hasCustomPosition = false;
				ModConfig.save();
				return false;
			}

			// Drag panel by header bar
			if (isInside(lx, ly, 0, 0, localW, HEADER_HEIGHT)) {
				draggingPanel = true;
				dragOffsetX = (int) mouseX - panelX;
				dragOffsetY = (int) mouseY - panelY;
				return false;
			}

			if (settingsOpen) {
				handleSettingsClick(lx, ly, cfg);
				return false;
			}

			// Filter tabs
			int tabsTop = HEADER_HEIGHT;
			if (isInside(lx, ly, PADDING, tabsTop, localW - PADDING * 2, TABS_HEIGHT)) {
				FilterTab[] tabs = FilterTab.values();
				int tabW = (localW - PADDING * 2) / tabs.length;
				int clickedIdx = Mth.clamp((int) ((lx - PADDING) / Math.max(1, tabW)), 0, tabs.length - 1);
				if (activeTab != tabs[clickedIdx]) {
					activeTab = tabs[clickedIdx];
					scrollOffset = 0.0;
				}
				return false;
			}

			// Dev Mode Toolbar / Inline Editor click handling
			if (devModeActive) {
				int devTop = HEADER_HEIGHT + TABS_HEIGHT + 1;
				int devH = currentDevBarHeight();
				if (isInside(lx, ly, PADDING, devTop, localW - PADDING * 2, devH)) {
					handleDevBarClick(lx, ly, devTop);
					return false;
				}
			}

			// Scrollbar drag
			int listTop = statsListTop();
			int listBottom = localH - PADDING;
			if (maxScroll > 0 && isInside(lx, ly, localW - 8, listTop, 7, listBottom - listTop)) {
				draggingScrollbar = true;
				updateScrollFromLocalMouse(ly, listTop, listBottom - listTop, false);
				return false;
			}

			// Dev Mode Stat Row clicks ([-], [+], [R], or click value to edit)
			if (devModeActive && ly >= listTop && ly < listBottom) {
				handleDevStatRowClick(lx, ly, listTop);
				return false;
			}
		}

		return false;
	}

	private static void handleSettingsClick(double lx, double ly, ModConfig cfg) {
		int top = HEADER_HEIGHT + 3;
		int right = localW - PADDING;

		// Row 1: UI Scale [-] [+]
		int row1Y = top;
		if (isInside(lx, ly, right - 26, row1Y, 12, 11)) {
			cfg.uiScale = Math.clamp(cfg.uiScale - 0.05f, 0.65f, 1.60f);
			ModConfig.save();
			return;
		}
		if (isInside(lx, ly, right - 12, row1Y, 12, 11)) {
			cfg.uiScale = Math.clamp(cfg.uiScale + 0.05f, 0.65f, 1.60f);
			ModConfig.save();
			return;
		}

		// Row 2: Width [-] [+]
		int row2Y = top + 13;
		if (isInside(lx, ly, right - 26, row2Y, 12, 11)) {
			cfg.panelWidth = Math.clamp(cfg.panelWidth - 12, 135, 420);
			ModConfig.save();
			return;
		}
		if (isInside(lx, ly, right - 12, row2Y, 12, 11)) {
			cfg.panelWidth = Math.clamp(cfg.panelWidth + 12, 135, 420);
			ModConfig.save();
			return;
		}

		// Row 3: Height [-] [+]
		int row3Y = top + 26;
		if (isInside(lx, ly, right - 26, row3Y, 12, 11)) {
			cfg.panelHeight = Math.clamp(cfg.panelHeight - 16, 95, 600);
			ModConfig.save();
			return;
		}
		if (isInside(lx, ly, right - 12, row3Y, 12, 11)) {
			cfg.panelHeight = Math.clamp(cfg.panelHeight + 16, 95, 600);
			ModConfig.save();
			return;
		}

		// Row 4: [Reset Size] & [Reload Config]
		int row4Y = top + 40;
		int halfW = (localW - PADDING * 2 - 2) / 2;
		if (isInside(lx, ly, PADDING, row4Y, halfW, 12)) {
			cfg.panelWidth = 196;
			cfg.panelHeight = 206;
			cfg.uiScale = 1.0f;
			cfg.hasCustomPosition = false;
			cfg.hasCustomButtonPosition = false;
			ModConfig.save();
			return;
		}
		if (isInside(lx, ly, PADDING + halfW + 2, row4Y, halfW, 12)) {
			ModConfig.load();
			AttributeSyncHelper.enableSync();
			return;
		}

		// Attribute Picker list below controls
		int pickerTop = HEADER_HEIGHT + SETTINGS_CONTROLS_HEIGHT + 14;
		int pickerBottom = localH - PADDING;
		if (ly >= pickerTop && ly < pickerBottom) {
			if (maxSettingsScroll > 0 && lx >= localW - 8) {
				draggingScrollbar = true;
				updateScrollFromLocalMouse(ly, pickerTop, pickerBottom - pickerTop, true);
				return;
			}
			List<AvailableAttrItem> items = buildAvailableAttributeList(cfg);
			int idx = (int) ((ly - pickerTop + settingsScrollOffset) / PICKER_ROW_HEIGHT);
			if (idx >= 0 && idx < items.size()) {
				AvailableAttrItem item = items.get(idx);
				if (item.isBuiltIn()) {
					if (cfg.hiddenBuiltInStats.contains(item.builtInKey())) {
						cfg.hiddenBuiltInStats.remove(item.builtInKey());
					} else {
						cfg.hiddenBuiltInStats.add(item.builtInKey());
					}
					ModConfig.save();
					return;
				}
				ModConfig.CustomStatConfig existing = item.existingConfig();
				// Mode button [AUTO] when active
				int listRight = localW - PADDING - (maxSettingsScroll > 0 ? 5 : 0);
				if (existing != null && existing.enabled && isInside(lx, ly, listRight - 30, pickerTop, 28, pickerBottom - pickerTop)) {
					existing.displayMode = existing.parsedDisplayMode().next().name();
					ModConfig.save();
					return;
				}
				// Toggle enable/add attribute
				if (existing != null) {
					existing.enabled = !existing.enabled;
				} else {
					double defVal = item.attribute().getDefaultValue();
					String defaultMode = Math.abs(defVal - 100.0) < 0.01
							? ModConfig.DisplayMode.PERCENT_FROM_100.name()
							: (Double.isNaN(defVal)
									? ModConfig.DisplayMode.PERCENT_BASE_1.name()
									: ModConfig.DisplayMode.AUTO.name());
					cfg.customStats.add(new ModConfig.CustomStatConfig(
							true,
							item.id().toString(),
							"",
							"CUSTOM",
							defaultMode,
							"#90CAF9",
							"",
							false
					));
				}
				AttributeSyncHelper.enableSync();
				ModConfig.save();
			}
		}
	}

	public static void onAfterMouseRelease(Screen screen, double mouseX, double mouseY, int button) {
		if (button == 0) {
			boolean shouldSave = draggingPanel || draggingToggleBtn || resizingRight || resizingBottom;
			clearDragStates();
			if (shouldSave) {
				ModConfig.save();
			}
		}
		if (ModKeyBindings.TOGGLE_STAT_PANEL != null && ModKeyBindings.TOGGLE_STAT_PANEL.matchesMouse(button)) {
			shortcutWasDown = false;
		}
	}

	public static boolean isMouseOverInteractiveUi(Screen screen, double mouseX, double mouseY) {
		if (!isSupportedInventoryScreen(screen)) {
			return false;
		}
		if (isInside(mouseX, mouseY, btnX, btnY, TOGGLE_BTN_SIZE, TOGGLE_BTN_SIZE)) {
			return true;
		}
		return panelOpen && isInside(mouseX, mouseY, panelX, panelY, panelWidth, panelHeight);
	}

	public static void onAfterRender(Screen screen, GuiGraphics g, int mouseX, int mouseY, float tickDelta) {
		if (!isSupportedInventoryScreen(screen)) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) {
			return;
		}
		ModConfig cfg = ModConfig.get();

		if (shortcutWasDown && !ModKeyBindings.isPhysicallyDown()) {
			shortcutWasDown = false;
		}

		// Live drag / resize updates
		if (draggingPanel) {
			cfg.hasCustomPosition = true;
			cfg.customX = mouseX - dragOffsetX;
			cfg.customY = mouseY - dragOffsetY;
		} else if (resizingRight || resizingBottom) {
			if (resizingRight) {
				cfg.panelWidth = Math.clamp(resizeStartW + (mouseX - resizeStartMouseX), 135, Math.max(140, g.guiWidth() - 8));
			}
			if (resizingBottom) {
				cfg.panelHeight = Math.clamp(resizeStartH + (mouseY - resizeStartMouseY), 95, Math.max(100, g.guiHeight() - 8));
			}
		}

		AbstractContainerScreenAccessor accessor = (AbstractContainerScreenAccessor) screen;
		int invLeft = accessor.spellEngineStatView$getLeftPos();
		int invTop = accessor.spellEngineStatView$getTopPos();
		int invWidth = accessor.spellEngineStatView$getImageWidth();
		int invHeight = accessor.spellEngineStatView$getImageHeight();
		int guiW = g.guiWidth();
		int guiH = g.guiHeight();

		if (draggingToggleBtn) {
			int newBtnX = Mth.clamp(mouseX - btnDragOffsetX, 2, Math.max(2, guiW - TOGGLE_BTN_SIZE - 2));
			int newBtnY = Mth.clamp(mouseY - btnDragOffsetY, 2, Math.max(2, guiH - TOGGLE_BTN_SIZE - 2));
			cfg.hasCustomButtonPosition = true;
			cfg.customButtonOffsetX = newBtnX - invLeft;
			cfg.customButtonOffsetY = newBtnY - invTop;
		}

		updateToggleButtonPosition(screen, cfg, invLeft, invTop, guiW, guiH);

		List<StatEntry> allEntries = StatCollector.collectAll(mc.player);
		List<RowItem> rows = buildRows(allEntries);
		lastCollectedEntries = allEntries;
		lastRenderedRows = rows;
		int contentHeight = computeContentHeight(rows);

		computePanelGeometry(screen, cfg, guiW, guiH, invLeft, invTop, invWidth, invHeight, contentHeight);

		if (draggingScrollbar) {
			double ly = (mouseY - panelY) / currentScale;
			if (settingsOpen) {
				int pTop = HEADER_HEIGHT + SETTINGS_CONTROLS_HEIGHT + 14;
				updateScrollFromLocalMouse(ly, pTop, (localH - PADDING) - pTop, true);
			} else {
				int lTop = statsListTop();
				updateScrollFromLocalMouse(ly, lTop, (localH - PADDING) - lTop, false);
			}
		}

		Font font = mc.font;
		List<Component> pendingTooltip = null;

		g.pose().pushPose();
		g.pose().translate(0.0F, 0.0F, 260.0F);

		// 1. Toggle mini-button on Inventory
		boolean btnHovered = isInside(mouseX, mouseY, btnX, btnY, TOGGLE_BTN_SIZE, TOGGLE_BTN_SIZE);
		boolean btnEditable = panelOpen && settingsOpen;
		renderToggleButton(g, btnHovered, btnEditable);
		if (btnHovered) {
			if (btnEditable) {
				pendingTooltip = List.of(
						Component.translatable("gui.spellenginestatview.title").withStyle(ChatFormatting.GOLD),
						Component.translatable("gui.spellenginestatview.btn_drag_hint").withStyle(ChatFormatting.YELLOW)
				);
			} else {
				Component keyName = ModKeyBindings.TOGGLE_STAT_PANEL != null
						? ModKeyBindings.TOGGLE_STAT_PANEL.getTranslatedKeyMessage()
						: Component.literal("Ctrl");
				pendingTooltip = List.of(
						Component.translatable("gui.spellenginestatview.title").withStyle(ChatFormatting.GOLD),
						Component.translatable("gui.spellenginestatview.toggle_hint", keyName).withStyle(ChatFormatting.GRAY)
				);
			}
		}

		// 2. Render Stat Panel if open
		if (panelOpen) {
			List<Component> panelTooltip = renderPanel(g, font, cfg, rows, contentHeight, mouseX, mouseY);
			if (panelTooltip != null) {
				pendingTooltip = panelTooltip;
			}
		}

		g.pose().popPose();

		if (pendingTooltip != null && !pendingTooltip.isEmpty()) {
			g.pose().pushPose();
			g.pose().translate(0.0F, 0.0F, 350.0F);
			g.renderComponentTooltip(font, pendingTooltip, mouseX, mouseY);
			g.pose().popPose();
		}
	}

	private static void updateToggleButtonPosition(Screen screen, ModConfig cfg, int invLeft, int invTop, int guiW, int guiH) {
		if (cfg.hasCustomButtonPosition) {
			btnX = Mth.clamp(invLeft + cfg.customButtonOffsetX, 2, Math.max(2, guiW - TOGGLE_BTN_SIZE - 2));
			btnY = Mth.clamp(invTop + cfg.customButtonOffsetY, 2, Math.max(2, guiH - TOGGLE_BTN_SIZE - 2));
			return;
		}
		if (screen instanceof InventoryScreen) {
			btnX = invLeft + 153;
			btnY = invTop + 62;
		} else {
			btnX = Math.max(2, invLeft - TOGGLE_BTN_SIZE - 3);
			btnY = Math.max(2, invTop + 4);
		}
	}

	private static void computePanelGeometry(
			Screen screen, ModConfig cfg, int guiW, int guiH, int invLeft, int invTop, int invWidth, int invHeight, int contentHeight
	) {
		currentScale = Math.clamp(cfg.uiScale, 0.65f, 1.60f);
		int targetW = Math.clamp(cfg.panelWidth, 135, Math.max(135, guiW - 6));
		int maxScreenH = Math.max(95, guiH - 10);

		int chromeLocalH = HEADER_HEIGHT + TABS_HEIGHT + 2 + currentDevBarHeight() + PADDING + 2;
		int naturalScreenH = (int) Math.ceil((chromeLocalH + contentHeight) * currentScale);
		int configuredScreenH = Math.min(cfg.panelHeight, maxScreenH);

		if (settingsOpen || resizingBottom || devModeActive) {
			panelHeight = configuredScreenH;
		} else {
			// Fit content when shorter than configured height, cap & enable wheel scroll when longer!
			panelHeight = Math.min(configuredScreenH, Math.max(95, naturalScreenH));
		}

		boolean recipeBookOpen = screen instanceof InventoryScreen invScreen
				&& invScreen.getRecipeBookComponent().isVisible();

		if (cfg.hasCustomPosition) {
			panelWidth = targetW;
			panelX = Mth.clamp(cfg.customX, 2, Math.max(2, guiW - panelWidth - 2));
			panelY = Mth.clamp(cfg.customY, 2, Math.max(2, guiH - panelHeight - 2));
		} else {
			if (!recipeBookOpen && invLeft >= targetW + 6) {
				panelWidth = targetW;
				panelX = invLeft - panelWidth - 5;
			} else if (resizingRight) {
				panelWidth = targetW;
				panelX = Math.max(2, invLeft - panelWidth - 4);
			} else if (!recipeBookOpen && invLeft >= 142) {
				panelWidth = Math.min(targetW, invLeft - 6);
				panelX = 3;
			} else if (guiW - (invLeft + invWidth) >= targetW + 6) {
				panelWidth = targetW;
				panelX = invLeft + invWidth + 5;
			} else {
				panelWidth = Math.min(targetW, Math.max(135, invLeft - 6));
				panelX = Math.max(2, invLeft - panelWidth - 3);
			}
			int centeredY = invTop + (invHeight - panelHeight) / 2;
			panelY = Mth.clamp(centeredY, 5, Math.max(5, guiH - panelHeight - 5));
		}

		localW = Math.max(110, Math.round(panelWidth / currentScale));
		localH = Math.max(80, Math.round(panelHeight / currentScale));

		int listViewportLocalH = Math.max(16, localH - chromeLocalH);
		maxScroll = Math.max(0, contentHeight - listViewportLocalH);
		scrollOffset = Mth.clamp(scrollOffset, 0.0, maxScroll);
	}

	private static void renderToggleButton(GuiGraphics g, boolean hovered, boolean editMode) {
		int border = editMode
				? (draggingToggleBtn || hovered ? 0xFFFFFF55 : 0xFFFFCC33)
				: (panelOpen ? 0xFFE6B85C : (hovered ? 0xFFC8A24A : 0xFF565E75));
		int bgTop = editMode ? 0xF0383018 : (panelOpen ? 0xF0252038 : (hovered ? 0xF0222638 : 0xE6151824));
		int bgBot = editMode ? 0xF0241E10 : (panelOpen ? 0xF0181526 : (hovered ? 0xF0181B28 : 0xE60F111A));

		g.fill(btnX + 1, btnY + 1, btnX + TOGGLE_BTN_SIZE + 1, btnY + TOGGLE_BTN_SIZE + 1, 0x66000000);
		g.fillGradient(btnX, btnY, btnX + TOGGLE_BTN_SIZE, btnY + TOGGLE_BTN_SIZE, bgTop, bgBot);
		g.renderOutline(btnX, btnY, TOGGLE_BTN_SIZE, TOGGLE_BTN_SIZE, border);
		if (editMode) {
			g.renderOutline(btnX - 1, btnY - 1, TOGGLE_BTN_SIZE + 2, TOGGLE_BTN_SIZE + 2, 0x88FFDD55);
		}

		StatIconRenderer.drawScaledItem(g, StatIconRenderer.getSpellBookDisplayStack(), btnX + 2.0F, btnY + 2.0F, 12.0F);
	}

	private static List<Component> renderPanel(
			GuiGraphics g, Font font, ModConfig cfg, List<RowItem> rows, int contentHeight, int mouseX, int mouseY
	) {
		List<Component> hoveredTooltip = null;
		double lx = (mouseX - panelX) / currentScale;
		double ly = (mouseY - panelY) / currentScale;

		boolean resizeHover = settingsOpen && ((resizingRight || resizingBottom)
				|| (isInside(mouseX, mouseY, panelX, panelY, panelWidth, panelHeight)
				&& (mouseX >= panelX + panelWidth - 8 && mouseY >= panelY + panelHeight - 8)));

		g.pose().pushPose();
		g.pose().translate(panelX, panelY, 0.0F);
		g.pose().scale(currentScale, currentScale, 1.0F);

		// Panel frame
		g.fill(2, 2, localW + 2, localH + 2, 0x77000000);
		g.fillGradient(0, 0, localW, localH, 0xF2121521, 0xF20C0E17);
		g.renderOutline(0, 0, localW, localH, resizeHover ? 0xFFFFDD66 : 0xFFC8A24A);
		g.renderOutline(1, 1, localW - 2, localH - 2, 0xFF282E42);

		// Header bar
		g.fillGradient(2, 2, localW - 2, HEADER_HEIGHT, 0xFF1F2438, 0xFF151929);
		g.hLine(2, localW - 3, HEADER_HEIGHT, 0xFF3A415C);

		StatIconRenderer.drawScaledItem(g, StatIconRenderer.getSpellBookDisplayStack(), 4.0F, 4.0F, 10.0F);

		Minecraft mc = Minecraft.getInstance();
		boolean canEnableDev = canEnableDevModeClient(mc.player);
		boolean showDevButton = devModeActive || canEnableDev;

		int closeX = localW - 14;
		int pinX = closeX - 13;
		int gearX = pinX - 13;
		int devX = gearX - 13;
		int resetX = showDevButton ? (devX - 13) : (gearX - 13);
		int rightLimitX = cfg.hasCustomPosition ? (resetX - 3) : (showDevButton ? devX - 3 : gearX - 3);

		String titleKey = settingsOpen ? "gui.spellenginestatview.settings_title" : "gui.spellenginestatview.title";
		String titleStr = Component.translatable(titleKey).getString();
		int maxTitleW = Math.max(24, rightLimitX - 16);
		if (font.width(titleStr) > maxTitleW) {
			titleStr = font.plainSubstrByWidth(titleStr, Math.max(10, maxTitleW - 6)) + "..";
		}
		g.drawString(font, titleStr, 16, 5, devModeActive ? 0xFF77FFBB : 0xFFF5D88A, true);

		int headerBtnY = 3;
		if (cfg.hasCustomPosition) {
			boolean resetHover = isInside(lx, ly, resetX, headerBtnY, 11, 11);
			renderMiniHeaderButton(g, font, resetX, headerBtnY, "R", resetHover, false);
			if (resetHover) {
				hoveredTooltip = List.of(Component.translatable("gui.spellenginestatview.reset_pos").withStyle(ChatFormatting.YELLOW));
			}
		}

		// [D] Dev Mode Toggle Button (hidden when Survival / no cheats unless already active)
		if (showDevButton) {
			boolean devHover = isInside(lx, ly, devX, headerBtnY, 11, 11);
			renderDevHeaderButton(g, font, devX, headerBtnY, devHover, devModeActive, canEnableDev);
			if (devHover) {
				if (devModeActive) {
					hoveredTooltip = List.of(
							Component.translatable("gui.spellenginestatview.dev_btn.active").withStyle(ChatFormatting.GREEN),
							Component.translatable("gui.spellenginestatview.dev_btn.active_desc").withStyle(ChatFormatting.GRAY)
					);
				} else {
					hoveredTooltip = List.of(
							Component.translatable("gui.spellenginestatview.dev_btn.ready").withStyle(ChatFormatting.AQUA),
							Component.translatable("gui.spellenginestatview.dev_btn.ready_desc").withStyle(ChatFormatting.GRAY)
					);
				}
			}
		}

		boolean gearHover = isInside(lx, ly, gearX, headerBtnY, 11, 11);
		renderMiniHeaderButton(g, font, gearX, headerBtnY, "S", gearHover, settingsOpen);
		if (gearHover) {
			hoveredTooltip = List.of(
					Component.translatable("gui.spellenginestatview.settings_btn").withStyle(ChatFormatting.GOLD),
					Component.translatable("gui.spellenginestatview.settings_btn.desc").withStyle(ChatFormatting.GRAY)
			);
		}

		boolean pinHover = isInside(lx, ly, pinX, headerBtnY, 11, 11);
		renderMiniHeaderButton(g, font, pinX, headerBtnY, "*", pinHover, cfg.pinned);
		if (pinHover) {
			hoveredTooltip = List.of(
					Component.translatable(cfg.pinned ? "gui.spellenginestatview.unpin" : "gui.spellenginestatview.pin")
							.withStyle(cfg.pinned ? ChatFormatting.GOLD : ChatFormatting.GRAY)
			);
		}

		boolean closeHover = isInside(lx, ly, closeX, headerBtnY, 11, 11);
		renderMiniHeaderButton(g, font, closeX, headerBtnY, "x", closeHover, false);
		if (closeHover) {
			hoveredTooltip = List.of(Component.translatable("gui.spellenginestatview.close").withStyle(ChatFormatting.RED));
		}

		if (settingsOpen) {
			List<Component> stTip = renderSettingsBody(g, font, cfg, lx, ly);
			if (stTip != null) {
				hoveredTooltip = stTip;
			}
		} else {
			List<Component> statTip = renderStatsBody(g, font, rows, contentHeight, lx, ly);
			if (statTip != null) {
				hoveredTooltip = statTip;
			}
		}

		// Bottom-right corner resize grip indicator (only in Edit/Settings mode)
		if (settingsOpen) {
			int gripColor = resizeHover ? 0xFFFFDD66 : 0xAA8A94AD;
			g.fill(localW - 4, localH - 2, localW - 2, localH - 4, gripColor);
			g.hLine(localW - 6, localW - 2, localH - 2, gripColor);
			g.vLine(localW - 2, localH - 6, localH - 2, gripColor);
			g.hLine(localW - 4, localW - 2, localH - 4, gripColor);
			if (resizeHover && hoveredTooltip == null) {
				hoveredTooltip = List.of(Component.translatable("gui.spellenginestatview.resize_hint").withStyle(ChatFormatting.YELLOW));
			}
		}

		g.pose().popPose();
		return hoveredTooltip;
	}

	private static List<Component> renderStatsBody(
			GuiGraphics g, Font font, List<RowItem> rows, int contentHeight, double lx, double ly
	) {
		List<Component> hoveredTooltip = null;

		// Filter Tabs
		int tabsTop = HEADER_HEIGHT + 2;
		FilterTab[] tabs = FilterTab.values();
		int innerW = localW - PADDING * 2;
		int tabW = innerW / tabs.length;
		for (int i = 0; i < tabs.length; i++) {
			FilterTab tab = tabs[i];
			int tx = PADDING + i * tabW;
			int tw = (i == tabs.length - 1) ? (localW - PADDING - tx) : (tabW - 1);
			boolean selected = (tab == activeTab);
			boolean tabHover = isInside(lx, ly, tx, tabsTop, tw, TABS_HEIGHT - 2);

			int tabBg = selected ? 0xFF2B3350 : (tabHover ? 0xFF1F253B : 0xFF141826);
			int tabBorder = selected ? 0xFFC8A24A : 0xFF333B54;
			g.fill(tx, tabsTop, tx + tw, tabsTop + TABS_HEIGHT - 2, tabBg);
			g.renderOutline(tx, tabsTop, tw, TABS_HEIGHT - 2, tabBorder);

			String tabLabel = Component.translatable(tab.translationKey()).getString();
			if (font.width(tabLabel) > tw - 4) {
				tabLabel = font.plainSubstrByWidth(tabLabel, Math.max(8, tw - 8));
			}
			int textX = tx + (tw - font.width(tabLabel)) / 2;
			g.drawString(font, tabLabel, textX, tabsTop + 3, selected ? 0xFFFFE08A : (tabHover ? 0xFFE0E6F5 : 0xFF9AA4BA), false);
		}

		int devBarTop = HEADER_HEIGHT + TABS_HEIGHT + 1;
		if (devModeActive) {
			List<Component> devTip = (editingAttrId != null)
					? renderDevEditorBanner(g, font, devBarTop, lx, ly)
					: renderDevToolbar(g, font, devBarTop, lx, ly);
			if (devTip != null) {
				hoveredTooltip = devTip;
			}
		}

		int listTop = statsListTop();
		int listBottom = localH - PADDING;
		int listLeft = PADDING;
		int listRight = localW - PADDING - (maxScroll > 0 ? 5 : 0);
		int viewportH = Math.max(1, listBottom - listTop);

		// Screen-space scissor calculation for scaled PoseStack
		int scX1 = panelX + Math.round(2 * currentScale);
		int scY1 = panelY + Math.round(listTop * currentScale);
		int scX2 = panelX + Math.round((localW - 2) * currentScale);
		int scY2 = panelY + Math.round(listBottom * currentScale);
		g.enableScissor(scX1, scY1, scX2, scY2);

		int cursorY = listTop - (int) Math.round(scrollOffset);
		int statIndex = 0;
		for (RowItem item : rows) {
			if (item.sectionHeader() != null) {
				if (cursorY + SECTION_ROW_HEIGHT >= listTop && cursorY <= listBottom) {
					renderSectionHeader(g, font, item.sectionHeader(), listLeft, listRight, cursorY);
				}
				cursorY += SECTION_ROW_HEIGHT;
				statIndex = 0;
			} else if (item.stat() != null) {
				StatEntry entry = item.stat();
				boolean rowVisible = (cursorY + STAT_ROW_HEIGHT >= listTop && cursorY <= listBottom);
				boolean rowHovered = rowVisible
						&& ly >= listTop && ly < listBottom
						&& isInside(lx, ly, listLeft, cursorY, listRight - listLeft, STAT_ROW_HEIGHT);

				if (rowVisible) {
					List<Component> rowTip = renderStatRow(g, font, entry, listLeft, listRight, cursorY, statIndex, rowHovered, lx, ly);
					if (rowTip != null) {
						hoveredTooltip = rowTip;
					}
				}
				if (rowHovered && hoveredTooltip == null && entry.tooltip() != null && !entry.tooltip().isEmpty()) {
					hoveredTooltip = buildStatTooltip(entry);
				}
				cursorY += STAT_ROW_HEIGHT;
				statIndex++;
			}
		}

		g.disableScissor();

		if (maxScroll > 0 && contentHeight > 0) {
			renderScrollbar(g, localW - 6, listTop, listBottom, viewportH, contentHeight, scrollOffset, maxScroll, lx, ly);
		}

		return hoveredTooltip;
	}

	private static List<Component> renderSettingsBody(GuiGraphics g, Font font, ModConfig cfg, double lx, double ly) {
		List<Component> tooltip = null;
		int top = HEADER_HEIGHT + 3;
		int left = PADDING;
		int right = localW - PADDING;

		// Row 1: UI Scale
		String scaleText = Component.translatable("gui.spellenginestatview.opt.scale", Math.round(cfg.uiScale * 100) + "%").getString();
		g.drawString(font, truncate(font, scaleText, right - left - 30), left + 1, top + 2, 0xFFD8E0F0, false);
		renderMiniHeaderButton(g, font, right - 26, top, "-", isInside(lx, ly, right - 26, top, 12, 11), false);
		renderMiniHeaderButton(g, font, right - 12, top, "+", isInside(lx, ly, right - 12, top, 12, 11), false);

		// Row 2: Width
		int r2 = top + 13;
		String wText = Component.translatable("gui.spellenginestatview.opt.width", cfg.panelWidth).getString();
		g.drawString(font, truncate(font, wText, right - left - 30), left + 1, r2 + 2, 0xFFD8E0F0, false);
		renderMiniHeaderButton(g, font, right - 26, r2, "-", isInside(lx, ly, right - 26, r2, 12, 11), false);
		renderMiniHeaderButton(g, font, right - 12, r2, "+", isInside(lx, ly, right - 12, r2, 12, 11), false);

		// Row 3: Height
		int r3 = top + 26;
		String hText = Component.translatable("gui.spellenginestatview.opt.height", cfg.panelHeight).getString();
		g.drawString(font, truncate(font, hText, right - left - 30), left + 1, r3 + 2, 0xFFD8E0F0, false);
		renderMiniHeaderButton(g, font, right - 26, r3, "-", isInside(lx, ly, right - 26, r3, 12, 11), false);
		renderMiniHeaderButton(g, font, right - 12, r3, "+", isInside(lx, ly, right - 12, r3, 12, 11), false);

		// Row 4: [Reset] & [Reload JSON]
		int r4 = top + 40;
		int halfW = (right - left - 2) / 2;
		boolean resetHov = isInside(lx, ly, left, r4, halfW, 12);
		boolean reloadHov = isInside(lx, ly, left + halfW + 2, r4, halfW, 12);
		drawActionBtn(g, font, left, r4, halfW, 12, Component.translatable("gui.spellenginestatview.opt.reset").getString(), resetHov);
		drawActionBtn(g, font, left + halfW + 2, r4, halfW, 12, Component.translatable("gui.spellenginestatview.opt.reload").getString(), reloadHov);
		if (reloadHov) {
			tooltip = List.of(
					Component.translatable("gui.spellenginestatview.opt.reload.desc").withStyle(ChatFormatting.YELLOW),
					Component.literal(ModConfig.configPath().getFileName().toString()).withStyle(ChatFormatting.DARK_GRAY)
			);
		}

		// Attribute Picker Header
		int headerY = HEADER_HEIGHT + SETTINGS_CONTROLS_HEIGHT + 2;
		String pickerTitle = Component.translatable("gui.spellenginestatview.opt.custom_list").getString();
		g.drawString(font, truncate(font, pickerTitle, right - left), left + 1, headerY + 2, 0xFF80E27E, true);

		int pickerTop = headerY + 12;
		int pickerBottom = localH - PADDING;
		int viewportH = Math.max(10, pickerBottom - pickerTop);

		List<AvailableAttrItem> items = buildAvailableAttributeList(cfg);
		int pickerContentH = items.size() * PICKER_ROW_HEIGHT;
		maxSettingsScroll = Math.max(0, pickerContentH - viewportH);
		settingsScrollOffset = Mth.clamp(settingsScrollOffset, 0.0, maxSettingsScroll);

		int listRight = right - (maxSettingsScroll > 0 ? 5 : 0);

		int scX1 = panelX + Math.round(2 * currentScale);
		int scY1 = panelY + Math.round(pickerTop * currentScale);
		int scX2 = panelX + Math.round((localW - 2) * currentScale);
		int scY2 = panelY + Math.round(pickerBottom * currentScale);
		g.enableScissor(scX1, scY1, scX2, scY2);

		int cy = pickerTop - (int) Math.round(settingsScrollOffset);
		for (int i = 0; i < items.size(); i++) {
			AvailableAttrItem item = items.get(i);
			if (cy + PICKER_ROW_HEIGHT >= pickerTop && cy <= pickerBottom) {
				boolean active = item.isBuiltIn()
						? !cfg.isBuiltInHidden(item.builtInKey())
						: (item.existingConfig() != null && item.existingConfig().enabled);
				boolean hov = ly >= pickerTop && ly < pickerBottom && isInside(lx, ly, left, cy, listRight - left, PICKER_ROW_HEIGHT);
				if (hov) {
					g.fill(left, cy, listRight, cy + PICKER_ROW_HEIGHT, 0x24FFFFFF);
				} else if ((i & 1) == 1) {
					g.fill(left, cy, listRight, cy + PICKER_ROW_HEIGHT, 0x0AFFFFFF);
				}

				String mark = active ? "[v]" : "[+]";
				g.drawString(font, mark, left + 1, cy + 3, active ? 0xFF66FF88 : 0xFF9AA4BA, false);

				int rightLimit = listRight - 2;
				if (item.isBuiltIn()) {
					String catBadge = item.builtInCategory().name();
					int badgeW = 30;
					int bx = listRight - badgeW - 1;
					g.fill(bx, cy + 1, bx + badgeW, cy + 12, 0xFF1A2030);
					g.renderOutline(bx, cy + 1, badgeW, 11, (item.builtInCategory().headerColor() & 0x00FFFFFF) | 0x88000000);
					String clippedBadge = truncate(font, catBadge, badgeW - 2);
					g.drawString(font, clippedBadge, bx + (badgeW - font.width(clippedBadge)) / 2, cy + 3, item.builtInCategory().headerColor(), false);
					rightLimit = bx - 3;
				} else if (active && item.existingConfig() != null) {
					String modeBadge = item.existingConfig().parsedDisplayMode().shortLabel();
					int badgeW = 28;
					int bx = listRight - badgeW - 1;
					boolean modeHov = hov && isInside(lx, ly, bx, cy + 1, badgeW, 11);
					g.fill(bx, cy + 1, bx + badgeW, cy + 12, modeHov ? 0xFF344060 : 0xFF1F263A);
					g.renderOutline(bx, cy + 1, badgeW, 11, modeHov ? 0xFFE6B85C : 0xFF424C6B);
					String clippedBadge = truncate(font, modeBadge, badgeW - 2);
					g.drawString(font, clippedBadge, bx + (badgeW - font.width(clippedBadge)) / 2, cy + 3, 0xFFFFDD88, false);
					rightLimit = bx - 3;
				}

				String attrName = item.isBuiltIn()
						? StatIconRenderer.stripLeadingPackGlyphs(item.builtInLabel().getString())
						: StatIconRenderer.stripLeadingPackGlyphs(
								StatCollector.resolveDefaultAttributeLabel(item.id(), item.attribute()).getString()
						);
				if (attrName.isBlank() || attrName.startsWith("attribute.name.")) {
					attrName = item.id() != null ? item.id().getPath() : item.builtInKey();
				}
				int maxNameW = Math.max(16, rightLimit - (left + 18));
				g.drawString(font, truncate(font, attrName, maxNameW), left + 18, cy + 3, active ? 0xFFE8FFE8 : 0xFFC5CCD9, false);

				if (hov) {
					String subId = item.isBuiltIn() ? item.builtInKey() : item.id().toString();
					String hintKey = item.isBuiltIn()
							? "gui.spellenginestatview.opt.click_toggle_builtin"
							: "gui.spellenginestatview.opt.click_toggle";
					tooltip = List.of(
							Component.literal(attrName).withStyle(active ? ChatFormatting.GREEN : ChatFormatting.WHITE),
							Component.literal(subId).withStyle(ChatFormatting.DARK_GRAY),
							Component.translatable(hintKey).withStyle(ChatFormatting.GRAY)
					);
				}
			}
			cy += PICKER_ROW_HEIGHT;
		}

		g.disableScissor();

		if (maxSettingsScroll > 0 && pickerContentH > 0) {
			renderScrollbar(g, localW - 6, pickerTop, pickerBottom, viewportH, pickerContentH, settingsScrollOffset, maxSettingsScroll, lx, ly);
		}

		return tooltip;
	}

	private static List<AvailableAttrItem> buildAvailableAttributeList(ModConfig cfg) {
		List<AvailableAttrItem> result = new ArrayList<>();
		Set<String> coveredIds = new HashSet<>(BUILT_IN_COVERED_ATTRIBUTES);

		for (StatCollector.BuiltInStatDef def : StatCollector.getBuiltInStatDefs()) {
			if (def.attributeId() != null) {
				coveredIds.add(def.attributeId().toString());
			}
			result.add(new AvailableAttrItem(def.key(), def.category(), def.label(), def.attributeId(), null, null));
		}

		for (Holder.Reference<Attribute> holder : BuiltInRegistries.ATTRIBUTE.holders().toList()) {
			ResourceLocation id = holder.key().location();
			String idStr = id.toString();
			ModConfig.CustomStatConfig match = null;
			for (ModConfig.CustomStatConfig c : cfg.customStats) {
				if (c != null && c.attributeId != null && c.attributeId.trim().equalsIgnoreCase(idStr)) {
					match = c;
					break;
				}
			}
			if (coveredIds.contains(idStr)) {
				continue;
			}
			result.add(new AvailableAttrItem(null, StatCategory.CUSTOM, null, id, holder.value(), match));
		}

		result.sort((a, b) -> {
			boolean aActive = a.isBuiltIn() ? !cfg.isBuiltInHidden(a.builtInKey()) : (a.existingConfig() != null && a.existingConfig().enabled);
			boolean bActive = b.isBuiltIn() ? !cfg.isBuiltInHidden(b.builtInKey()) : (b.existingConfig() != null && b.existingConfig().enabled);
			if (aActive != bActive) {
				return aActive ? -1 : 1;
			}
			if (a.isBuiltIn() != b.isBuiltIn()) {
				return a.isBuiltIn() ? -1 : 1;
			}
			if (a.isBuiltIn() && b.isBuiltIn()) {
				int catCmp = Integer.compare(a.builtInCategory().ordinal(), b.builtInCategory().ordinal());
				if (catCmp != 0) {
					return catCmp;
				}
				return a.builtInKey().compareTo(b.builtInKey());
			}
			boolean aMc = a.id() != null && "minecraft".equals(a.id().getNamespace());
			boolean bMc = b.id() != null && "minecraft".equals(b.id().getNamespace());
			if (aMc != bMc) {
				return aMc ? 1 : -1;
			}
			String aId = a.id() != null ? a.id().toString() : "";
			String bId = b.id() != null ? b.id().toString() : "";
			return aId.compareTo(bId);
		});
		return result;
	}

	private static void drawActionBtn(GuiGraphics g, Font font, int x, int y, int w, int h, String label, boolean hovered) {
		g.fill(x, y, x + w, y + h, hovered ? 0xFF2E3856 : 0xFF1A2032);
		g.renderOutline(x, y, w, h, hovered ? 0xFFE6B85C : 0xFF3B4360);
		String txt = truncate(font, label, w - 4);
		g.drawString(font, txt, x + (w - font.width(txt)) / 2, y + 2, hovered ? 0xFFFFE699 : 0xFFD0D8EA, false);
	}

	private static void renderScrollbar(
			GuiGraphics g, int sbX, int top, int bottom, int viewportH, int contentH, double offset, int maxOff, double lx, double ly
	) {
		g.fill(sbX, top, sbX + 3, bottom, 0x88090B12);
		int thumbH = Math.max(14, (int) ((viewportH / (double) contentH) * viewportH));
		int trackTravel = Math.max(1, viewportH - thumbH);
		int thumbY = top + (int) ((offset / maxOff) * trackTravel);
		boolean sbHover = draggingScrollbar || isInside(lx, ly, sbX - 2, top, 6, viewportH);
		g.fill(sbX, thumbY, sbX + 3, thumbY + thumbH, sbHover ? 0xFFE6B85C : 0xFF8A94AD);
	}

	private static void renderMiniHeaderButton(GuiGraphics g, Font font, int x, int y, String symbol, boolean hovered, boolean active) {
		int bg = active ? 0xFF3D3320 : (hovered ? 0xFF303854 : 0xFF1A1F30);
		int border = active ? 0xFFE6B85C : (hovered ? 0xFF8C98B8 : 0xFF3A425E);
		int fg = active ? 0xFFFFDD77 : (hovered ? 0xFFFFFFFF : 0xFFB0B8CC);
		g.fill(x, y, x + 11, y + 11, bg);
		g.renderOutline(x, y, 11, 11, border);
		int tx = x + (11 - font.width(symbol)) / 2 + 1;
		g.drawString(font, symbol, tx, y + 2, fg, false);
	}

	private static void renderSectionHeader(GuiGraphics g, Font font, StatCategory category, int left, int right, int y) {
		String text = Component.translatable(category.translationKey()).getString();
		g.drawString(font, text, left + 1, y + 3, category.headerColor(), true);
		int lineStart = left + font.width(text) + 5;
		if (lineStart < right - 2) {
			int lineColor = (category.headerColor() & 0x00FFFFFF) | 0x55000000;
			g.hLine(lineStart, right - 2, y + 7, lineColor);
		}
	}

	private static List<Component> renderStatRow(
			GuiGraphics g, Font font, StatEntry entry, int left, int right, int y, int index, boolean hovered, double lx, double ly
	) {
		StatEditSpec spec = entry.editSpec();
		boolean showDevControls = devModeActive && spec != null;
		boolean isBeingEdited = showDevControls && spec.attributeId().equals(editingAttrId);

		if (isBeingEdited) {
			g.fill(left, y, right, y + STAT_ROW_HEIGHT, 0x3333CCEE);
		} else if (hovered) {
			g.fill(left, y, right, y + STAT_ROW_HEIGHT, 0x26FFFFFF);
		} else if (showDevControls && spec.modified()) {
			g.fill(left, y, right, y + STAT_ROW_HEIGHT, 0x1AEEAA33);
		} else if ((index & 1) == 1) {
			g.fill(left, y, right, y + STAT_ROW_HEIGHT, 0x0BFFFFFF);
		}

		String valStr = entry.formattedValue();
		int labelColor = hovered ? 0xFFFFFFFF : (entry.highlighted() ? 0xFFE6ECF8 : 0xFFC5CCD9);

		if (!showDevControls) {
			int valW = font.width(valStr);
			int valX = right - valW - 2;
			drawRowIconAndLabel(g, font, entry, left, valX - 4, y, labelColor);
			g.drawString(font, valStr, valX, y + 3, entry.valueColor(), true);
			return null;
		}

		// Dev Mode row layout (right to left): [R]? [-] [valBox] [+]
		int plusW = 9;
		int plusX = right - plusW - 1;
		int valW = font.width(valStr);
		int valBoxW = Math.max(22, valW + 6);
		int valBoxX = plusX - valBoxW - 1;
		int minusW = 9;
		int minusX = valBoxX - minusW - 1;
		int resetW = 10;
		int resetX = minusX - resetW - 1;
		int labelLimitX = (spec.modified() ? resetX : minusX) - 3;

		drawRowIconAndLabel(g, font, entry, left, labelLimitX, y, labelColor);

		List<Component> specificTooltip = null;
		int ctrlY = y + 1;
		int ctrlH = STAT_ROW_HEIGHT - 2;

		if (spec.modified()) {
			boolean rHov = hovered && isInside(lx, ly, resetX, ctrlY, resetW, ctrlH);
			g.fill(resetX, ctrlY, resetX + resetW, ctrlY + ctrlH, rHov ? 0xFF662626 : 0xFF3A1B1B);
			g.renderOutline(resetX, ctrlY, resetW, ctrlH, rHov ? 0xFFFF7766 : 0xFF994444);
			g.drawString(font, "R", resetX + (resetW - font.width("R")) / 2 + 1, y + 2, rHov ? 0xFFFFFFFF : 0xFFFF9988, false);
			if (rHov) {
				specificTooltip = List.of(
						Component.translatable("gui.spellenginestatview.dev.reset_one").withStyle(ChatFormatting.RED),
						Component.translatable("gui.spellenginestatview.dev.override_line", spec.formatModifierDisplay()).withStyle(ChatFormatting.GOLD)
				);
			}
		}

		boolean mHov = hovered && isInside(lx, ly, minusX, ctrlY, minusW, ctrlH);
		g.fill(minusX, ctrlY, minusX + minusW, ctrlY + ctrlH, mHov ? 0xFF334466 : 0xFF1A2033);
		g.renderOutline(minusX, ctrlY, minusW, ctrlH, mHov ? 0xFF77CCFF : 0xFF3A4460);
		g.drawString(font, "-", minusX + (minusW - font.width("-")) / 2 + 1, y + 2, mHov ? 0xFFFFFFFF : 0xFFB8C4DC, false);
		if (mHov) {
			specificTooltip = List.of(
					Component.translatable("gui.spellenginestatview.dev.dec_hint", spec.formatStep(false), spec.formatStep(true)).withStyle(ChatFormatting.AQUA)
			);
		}

		boolean vHov = hovered && isInside(lx, ly, valBoxX, ctrlY, valBoxW, ctrlH);
		int valBg = isBeingEdited ? 0xFF163844 : (vHov ? 0xFF232C44 : 0xFF131724);
		int valBorder = isBeingEdited ? 0xFF55EEFF : (spec.modified() ? 0xFFE6B85C : (vHov ? 0xFF88CCFF : 0xFF333B54));
		g.fill(valBoxX, ctrlY, valBoxX + valBoxW, ctrlY + ctrlH, valBg);
		g.renderOutline(valBoxX, ctrlY, valBoxW, ctrlH, valBorder);
		int valTextX = valBoxX + (valBoxW - valW) / 2;
		g.drawString(font, valStr, valTextX, y + 3, spec.modified() ? 0xFFFFE077 : entry.valueColor(), true);

		boolean pHov = hovered && isInside(lx, ly, plusX, ctrlY, plusW, ctrlH);
		g.fill(plusX, ctrlY, plusX + plusW, ctrlY + ctrlH, pHov ? 0xFF244D36 : 0xFF1A2033);
		g.renderOutline(plusX, ctrlY, plusW, ctrlH, pHov ? 0xFF66FFAA : 0xFF3A4460);
		g.drawString(font, "+", plusX + (plusW - font.width("+")) / 2 + 1, y + 2, pHov ? 0xFFFFFFFF : 0xFFB8C4DC, false);
		if (pHov) {
			specificTooltip = List.of(
					Component.translatable("gui.spellenginestatview.dev.inc_hint", spec.formatStep(false), spec.formatStep(true)).withStyle(ChatFormatting.GREEN)
			);
		}

		return specificTooltip;
	}

	private static void drawRowIconAndLabel(GuiGraphics g, Font font, StatEntry entry, int left, int rightLimitX, int y, int labelColor) {
		if (StatIconRenderer.shouldDeferToPackGlyph(entry.icon(), entry.label())) {
			int maxW = Math.max(16, rightLimitX - (left + 2));
			FormattedText clipped = font.substrByWidth(entry.label(), maxW);
			FormattedCharSequence seq = Language.getInstance().getVisualOrder(clipped);
			g.drawString(font, seq, left + 2, y + 3, labelColor, false);
		} else {
			StatIconRenderer.drawStatIcon(g, entry.icon(), left + 2, y + 2);
			int labelStartX = left + 13;
			int maxLabelW = Math.max(16, rightLimitX - labelStartX);
			String cleanLabel = StatIconRenderer.stripLeadingPackGlyphs(entry.label().getString());
			g.drawString(font, truncate(font, cleanLabel, maxLabelW), labelStartX, y + 3, labelColor, false);
		}
	}

	private static List<Component> buildStatTooltip(StatEntry entry) {
		if (!devModeActive || entry.editSpec() == null) {
			return entry.tooltip();
		}
		StatEditSpec spec = entry.editSpec();
		List<Component> out = new ArrayList<>(entry.tooltip());
		out.add(Component.translatable(
				"gui.spellenginestatview.dev.type_line",
				Component.translatable(spec.valueType().labelKey())
		).withStyle(ChatFormatting.AQUA));
		out.add(Component.translatable(spec.valueType().hintKey()).withStyle(ChatFormatting.GRAY));
		if (spec.modified()) {
			out.add(Component.translatable("gui.spellenginestatview.dev.override_line", spec.formatModifierDisplay()).withStyle(ChatFormatting.GOLD));
		}
		out.add(Component.translatable("gui.spellenginestatview.dev.click_edit").withStyle(ChatFormatting.YELLOW));
		return out;
	}

	private static void renderDevHeaderButton(GuiGraphics g, Font font, int x, int y, boolean hovered, boolean active, boolean unlocked) {
		int bg;
		int border;
		int fg;
		if (active) {
			bg = hovered ? 0xFF285C42 : 0xFF1C4230;
			border = 0xFF55FFAA;
			fg = 0xFF88FFCC;
		} else if (unlocked) {
			bg = hovered ? 0xFF263B4D : 0xFF1A1F30;
			border = hovered ? 0xFF66CCFF : 0xFF3A425E;
			fg = hovered ? 0xFFFFFFFF : 0xFF99CCEE;
		} else {
			bg = 0xFF141722;
			border = hovered ? 0xFF663838 : 0xFF262B3D;
			fg = hovered ? 0xFFAA6666 : 0xFF4C5366;
		}
		g.fill(x, y, x + 11, y + 11, bg);
		g.renderOutline(x, y, 11, 11, border);
		int tx = x + (11 - font.width("D")) / 2 + 1;
		g.drawString(font, "D", tx, y + 2, fg, false);
	}

	private static int countModifiedStats() {
		int count = 0;
		for (StatEntry entry : lastCollectedEntries) {
			if (entry.editSpec() != null && entry.editSpec().modified()) {
				count++;
			}
		}
		return count;
	}

	private static List<Component> renderDevToolbar(GuiGraphics g, Font font, int top, double lx, double ly) {
		int left = PADDING;
		int right = localW - PADDING;
		int h = DEV_BAR_HEIGHT - 2;

		g.fill(left, top, right, top + h, 0xFF12231E);
		g.renderOutline(left, top, right - left, h, 0xFF2D6E55);

		int modCount = countModifiedStats();
		String resetLabel = Component.translatable("gui.spellenginestatview.dev.reset_all").getString();
		int resetBtnW = Math.min(58, Math.max(40, font.width(resetLabel) + 8));
		int resetBtnX = right - resetBtnW - 2;
		int resetBtnY = top + 1;
		int resetBtnH = h - 2;

		boolean resetHov = isInside(lx, ly, resetBtnX, resetBtnY, resetBtnW, resetBtnH);
		int rBg = modCount > 0 ? (resetHov ? 0xFF6E2828 : 0xFF471C1C) : 0xFF181D28;
		int rBorder = modCount > 0 ? (resetHov ? 0xFFFF7766 : 0xFFAA4444) : 0xFF2E3548;
		int rFg = modCount > 0 ? (resetHov ? 0xFFFFFFFF : 0xFFFFAAAA) : 0xFF636B80;
		g.fill(resetBtnX, resetBtnY, resetBtnX + resetBtnW, resetBtnY + resetBtnH, rBg);
		g.renderOutline(resetBtnX, resetBtnY, resetBtnW, resetBtnH, rBorder);
		String clippedReset = truncate(font, resetLabel, resetBtnW - 4);
		g.drawString(font, clippedReset, resetBtnX + (resetBtnW - font.width(clippedReset)) / 2, resetBtnY + 2, rFg, false);

		String status = modCount > 0
				? Component.translatable("gui.spellenginestatview.dev.bar_modified", modCount).getString()
				: Component.translatable("gui.spellenginestatview.dev.bar_ready").getString();
		int maxStatusW = Math.max(16, resetBtnX - (left + 4) - 2);
		g.drawString(font, truncate(font, status, maxStatusW), left + 4, top + 3, 0xFF88FFCC, false);

		if (resetHov) {
			return List.of(
					Component.translatable("gui.spellenginestatview.dev.reset_all.desc").withStyle(modCount > 0 ? ChatFormatting.RED : ChatFormatting.GRAY)
			);
		}
		return null;
	}

	private static List<Component> renderDevEditorBanner(GuiGraphics g, Font font, int top, double lx, double ly) {
		StatEditSpec spec = findEditingSpec();
		if (spec == null) {
			cancelInlineEdit();
			return null;
		}
		int left = PADDING;
		int right = localW - PADDING;
		int h = DEV_EDITOR_HEIGHT - 2;

		g.fill(left, top, right, top + h, 0xFF10202C);
		g.renderOutline(left, top, right - left, h, 0xFF44BBDD);

		// Line 1: Stat name + [Data Type Badge]
		String typeBadge = "[" + Component.translatable(spec.valueType().labelKey()).getString() + "]";
		int badgeW = font.width(typeBadge);
		int badgeX = right - badgeW - 3;
		g.drawString(font, typeBadge, badgeX, top + 2, 0xFF66EEFF, false);
		int maxNameW = Math.max(16, badgeX - (left + 3) - 3);
		g.drawString(font, truncate(font, editingLabel, maxNameW), left + 3, top + 2, 0xFFFFE077, false);

		// Line 2: Clear input type hint
		String hint = Component.translatable(spec.valueType().hintKey()).getString();
		g.drawString(font, truncate(font, hint, right - left - 6), left + 3, top + 13, 0xFFA5C0D4, false);

		// Line 3: [Input Box] [OK] [X]
		int rowY = top + 25;
		int rowH = 13;
		int cancelW = 14;
		int okW = 22;
		int cancelX = right - cancelW - 2;
		int okX = cancelX - okW - 2;
		int boxX = left + 3;
		int boxW = Math.max(24, okX - boxX - 3);

		boolean valid = parseEditInput(spec) != null;
		g.fill(boxX, rowY, boxX + boxW, rowY + rowH, 0xFF0A111A);
		g.renderOutline(boxX, rowY, boxW, rowH, valid ? 0xFF55DDFF : 0xFFFF5555);

		String unit = spec.valueType().unit();
		int unitW = unit.isEmpty() ? 0 : font.width(unit) + 2;
		String displayInput = editInputText;
		boolean showCursor = ((System.currentTimeMillis() / 450L) & 1L) == 0L;
		if (editSelectAll && !displayInput.isEmpty()) {
			int selW = Math.min(boxW - unitW - 6, font.width(displayInput));
			g.fill(boxX + 3, rowY + 2, boxX + 3 + selW, rowY + rowH - 2, 0x883377AA);
		}
		String clippedInput = font.plainSubstrByWidth(displayInput, Math.max(10, boxW - unitW - 8));
		g.drawString(font, clippedInput, boxX + 3, rowY + 3, valid ? 0xFFFFFFFF : 0xFFFF8888, false);
		if (showCursor && !editSelectAll) {
			int cx = boxX + 3 + font.width(clippedInput);
			if (cx < boxX + boxW - unitW - 2) {
				g.vLine(cx, rowY + 2, rowY + rowH - 3, 0xFF66EEFF);
			}
		}
		if (!unit.isEmpty()) {
			g.drawString(font, unit, boxX + boxW - font.width(unit) - 3, rowY + 3, 0xFF88CCDD, false);
		}

		boolean okHov = isInside(lx, ly, okX, rowY, okW, rowH);
		g.fill(okX, rowY, okX + okW, rowY + rowH, valid ? (okHov ? 0xFF286644 : 0xFF1B4A30) : 0xFF222630);
		g.renderOutline(okX, rowY, okW, rowH, valid ? (okHov ? 0xFF77FFBB : 0xFF44AA77) : 0xFF3E4455);
		g.drawString(font, "OK", okX + (okW - font.width("OK")) / 2, rowY + 3, valid ? 0xFFFFFFFF : 0xFF6E7688, false);

		boolean cancelHov = isInside(lx, ly, cancelX, rowY, cancelW, rowH);
		g.fill(cancelX, rowY, cancelX + cancelW, rowY + rowH, cancelHov ? 0xFF6E2828 : 0xFF3A1E24);
		g.renderOutline(cancelX, rowY, cancelW, rowH, cancelHov ? 0xFFFF7766 : 0xFF884444);
		g.drawString(font, "X", cancelX + (cancelW - font.width("X")) / 2 + 1, rowY + 3, cancelHov ? 0xFFFFFFFF : 0xFFFFAAAA, false);

		if (okHov && !valid) {
			return List.of(Component.translatable("gui.spellenginestatview.dev.invalid_number").withStyle(ChatFormatting.RED));
		}
		return null;
	}

	private static void handleDevBarClick(double lx, double ly, int top) {
		int right = localW - PADDING;
		Font font = Minecraft.getInstance().font;

		if (editingAttrId != null) {
			int rowY = top + 25;
			int rowH = 13;
			int cancelW = 14;
			int okW = 22;
			int cancelX = right - cancelW - 2;
			int okX = cancelX - okW - 2;

			if (isInside(lx, ly, okX, rowY, okW, rowH)) {
				commitInlineEdit();
				return;
			}
			if (isInside(lx, ly, cancelX, rowY, cancelW, rowH)) {
				cancelInlineEdit();
				return;
			}
			// Clicking inside the input box deselects select-all so user can append
			editSelectAll = false;
			return;
		}

		// Compact Dev Toolbar: [Reset All]
		int h = DEV_BAR_HEIGHT - 2;
		String resetLabel = Component.translatable("gui.spellenginestatview.dev.reset_all").getString();
		int resetBtnW = Math.min(58, Math.max(40, font.width(resetLabel) + 8));
		int resetBtnX = right - resetBtnW - 2;
		if (countModifiedStats() > 0 && isInside(lx, ly, resetBtnX, top + 1, resetBtnW, h - 2)) {
			if (ClientPlayNetworking.canSend(DevNetworking.EditStatPayload.TYPE)) {
				ClientPlayNetworking.send(new DevNetworking.EditStatPayload(
						DevNetworking.ALL_ATTRIBUTES_ID,
						DevNetworking.ACTION_RESET_ALL,
						0.0
				));
			}
			cancelInlineEdit();
		}
	}

	private static void handleDevStatRowClick(double lx, double ly, int listTop) {
		Font font = Minecraft.getInstance().font;
		int listLeft = PADDING;
		int listRight = localW - PADDING - (maxScroll > 0 ? 5 : 0);
		int cursorY = listTop - (int) Math.round(scrollOffset);

		for (RowItem item : lastRenderedRows) {
			if (item.sectionHeader() != null) {
				cursorY += SECTION_ROW_HEIGHT;
				continue;
			}
			StatEntry entry = item.stat();
			if (entry != null && ly >= cursorY && ly < cursorY + STAT_ROW_HEIGHT) {
				StatEditSpec spec = entry.editSpec();
				if (spec == null) {
					return;
				}
				int plusW = 9;
				int plusX = listRight - plusW - 1;
				int valW = font.width(entry.formattedValue());
				int valBoxW = Math.max(22, valW + 6);
				int valBoxX = plusX - valBoxW - 1;
				int minusW = 9;
				int minusX = valBoxX - minusW - 1;
				int resetW = 10;
				int resetX = minusX - resetW - 1;

				if (spec.modified() && isInside(lx, ly, resetX, cursorY, resetW, STAT_ROW_HEIGHT)) {
					if (ClientPlayNetworking.canSend(DevNetworking.EditStatPayload.TYPE)) {
						ClientPlayNetworking.send(new DevNetworking.EditStatPayload(
								spec.attributeId(),
								DevNetworking.ACTION_RESET_ONE,
								0.0
						));
					}
					if (spec.attributeId().equals(editingAttrId)) {
						cancelInlineEdit();
					}
					return;
				}

				if (isInside(lx, ly, plusX, cursorY, plusW, STAT_ROW_HEIGHT)) {
					double rawDelta = spec.stepToRawDelta(1.0, Screen.hasShiftDown());
					if (ClientPlayNetworking.canSend(DevNetworking.EditStatPayload.TYPE)) {
						ClientPlayNetworking.send(new DevNetworking.EditStatPayload(
								spec.attributeId(),
								DevNetworking.ACTION_DELTA,
								rawDelta
						));
					}
					return;
				}

				if (isInside(lx, ly, minusX, cursorY, minusW, STAT_ROW_HEIGHT)) {
					double rawDelta = spec.stepToRawDelta(-1.0, Screen.hasShiftDown());
					if (ClientPlayNetworking.canSend(DevNetworking.EditStatPayload.TYPE)) {
						ClientPlayNetworking.send(new DevNetworking.EditStatPayload(
								spec.attributeId(),
								DevNetworking.ACTION_DELTA,
								rawDelta
						));
					}
					return;
				}

				// Clicking value box or row opens inline editor
				if (isInside(lx, ly, listLeft, cursorY, listRight - listLeft, STAT_ROW_HEIGHT)) {
					editingAttrId = spec.attributeId();
					editingLabel = StatIconRenderer.stripLeadingPackGlyphs(entry.label().getString());
					editInputText = spec.formatForInput();
					editSelectAll = true;
				}
				return;
			}
			cursorY += STAT_ROW_HEIGHT;
		}
	}

	private static boolean handleInlineEditKey(int keyCode, int modifiers) {
		StatEditSpec spec = findEditingSpec();
		if (spec == null) {
			cancelInlineEdit();
			return true;
		}

		if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
			cancelInlineEdit();
			return false;
		}
		if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
			commitInlineEdit();
			return false;
		}
		if (keyCode == GLFW.GLFW_KEY_BACKSPACE) {
			if (editSelectAll) {
				editInputText = "";
				editSelectAll = false;
			} else if (!editInputText.isEmpty()) {
				editInputText = editInputText.substring(0, editInputText.length() - 1);
			}
			return false;
		}
		if (keyCode == GLFW.GLFW_KEY_DELETE) {
			editInputText = "";
			editSelectAll = false;
			return false;
		}
		if (keyCode == GLFW.GLFW_KEY_A && (modifiers & GLFW.GLFW_MOD_CONTROL) != 0) {
			editSelectAll = true;
			return false;
		}

		// Digits 0-9 (top row & numpad)
		char digit = 0;
		if (keyCode >= GLFW.GLFW_KEY_0 && keyCode <= GLFW.GLFW_KEY_9) {
			digit = (char) ('0' + (keyCode - GLFW.GLFW_KEY_0));
		} else if (keyCode >= GLFW.GLFW_KEY_KP_0 && keyCode <= GLFW.GLFW_KEY_KP_9) {
			digit = (char) ('0' + (keyCode - GLFW.GLFW_KEY_KP_0));
		}
		if (digit != 0) {
			if (editSelectAll) {
				editInputText = String.valueOf(digit);
				editSelectAll = false;
			} else if (editInputText.length() < 12) {
				editInputText += digit;
			}
			return false;
		}

		// Decimal point (only if allowed by ValueType)
		if ((keyCode == GLFW.GLFW_KEY_PERIOD || keyCode == GLFW.GLFW_KEY_KP_DECIMAL) && spec.valueType().allowsDecimal()) {
			if (editSelectAll) {
				editInputText = "0.";
				editSelectAll = false;
			} else if (!editInputText.contains(".") && editInputText.length() < 12) {
				editInputText = editInputText.isEmpty() || editInputText.equals("-") ? editInputText + "0." : editInputText + ".";
			}
			return false;
		}

		// Minus sign at start
		if (keyCode == GLFW.GLFW_KEY_MINUS || keyCode == GLFW.GLFW_KEY_KP_SUBTRACT) {
			if (editSelectAll) {
				editInputText = "-";
				editSelectAll = false;
			} else if (editInputText.isEmpty()) {
				editInputText = "-";
			}
			return false;
		}

		// Block inventory hotkeys (like 'E') while editing a stat value
		return false;
	}

	private static Double parseEditInput(StatEditSpec spec) {
		if (editInputText == null || editInputText.isBlank() || editInputText.equals("-") || editInputText.equals(".") || editInputText.equals("-.")) {
			return null;
		}
		try {
			double parsed = Double.parseDouble(editInputText.trim());
			if (!Double.isFinite(parsed)) {
				return null;
			}
			if (!spec.valueType().allowsDecimal() && Math.abs(parsed - Math.rint(parsed)) > 1.0e-6) {
				return null;
			}
			return parsed;
		} catch (NumberFormatException e) {
			return null;
		}
	}

	private static void commitInlineEdit() {
		StatEditSpec spec = findEditingSpec();
		if (spec == null) {
			cancelInlineEdit();
			return;
		}
		Double typedDisplay = parseEditInput(spec);
		if (typedDisplay == null) {
			return;
		}
		double targetRaw = spec.toTargetRaw(typedDisplay);
		if (ClientPlayNetworking.canSend(DevNetworking.EditStatPayload.TYPE)) {
			ClientPlayNetworking.send(new DevNetworking.EditStatPayload(
					spec.attributeId(),
					DevNetworking.ACTION_SET,
					targetRaw
			));
		}
		cancelInlineEdit();
	}

	private static String truncate(Font font, String text, int maxWidth) {
		if (text == null) {
			return "";
		}
		if (font.width(text) <= maxWidth) {
			return text;
		}
		return font.plainSubstrByWidth(text, Math.max(6, maxWidth - 6)) + "..";
	}

	private static List<RowItem> buildRows(List<StatEntry> entries) {
		List<RowItem> rows = new ArrayList<>(entries.size() + 4);
		StatCategory lastCat = null;
		for (StatEntry entry : entries) {
			if (!activeTab.accepts(entry.category())) {
				continue;
			}
			if (entry.category() != lastCat) {
				lastCat = entry.category();
				rows.add(new RowItem(lastCat, null));
			}
			rows.add(new RowItem(null, entry));
		}
		return rows;
	}

	private static int computeContentHeight(List<RowItem> rows) {
		int h = 0;
		for (RowItem row : rows) {
			h += (row.sectionHeader() != null) ? SECTION_ROW_HEIGHT : STAT_ROW_HEIGHT;
		}
		return h;
	}

	private static void updateScrollFromLocalMouse(double ly, int listTop, int listHeight, boolean settingsList) {
		int max = settingsList ? maxSettingsScroll : maxScroll;
		if (listHeight <= 0 || max <= 0) {
			return;
		}
		double ratio = Mth.clamp((ly - listTop) / (double) listHeight, 0.0, 1.0);
		if (settingsList) {
			settingsScrollOffset = ratio * max;
		} else {
			scrollOffset = ratio * max;
		}
	}

	private static boolean isInside(double mx, double my, double x, double y, double w, double h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}
}
