package vao211.spellenginestatview.client.gui;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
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
import vao211.spellenginestatview.client.stat.StatEntry;
import vao211.spellenginestatview.compat.AttributeSyncHelper;
import vao211.spellenginestatview.config.ModConfig;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class StatPanelController {
	public enum FilterTab {
		ALL("gui.spellenginestatview.tab.all"),
		COMBAT("gui.spellenginestatview.tab.combat"),
		MAGIC("gui.spellenginestatview.tab.magic");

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
				case COMBAT -> category == StatCategory.COMBAT || category == StatCategory.CUSTOM;
				case MAGIC -> category == StatCategory.SPELL_ENGINE || category == StatCategory.SPELL_POWER || category == StatCategory.CUSTOM;
			};
		}
	}

	private record RowItem(StatCategory sectionHeader, StatEntry stat) {
	}

	private record AvailableAttrItem(ResourceLocation id, Attribute attribute, ModConfig.CustomStatConfig existingConfig) {
	}

	private static final int HEADER_HEIGHT = 18;
	private static final int TABS_HEIGHT = 15;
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
	private static FilterTab activeTab = FilterTab.ALL;
	private static double scrollOffset = 0.0;
	private static int maxScroll = 0;
	private static double settingsScrollOffset = 0.0;
	private static int maxSettingsScroll = 0;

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

	public static void onScreenInit(Screen screen) {
		ModConfig cfg = ModConfig.get();
		shortcutWasDown = ModKeyBindings.isPhysicallyDown();
		clearDragStates();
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

			// Check resize edges / bottom-right grip FIRST (in screen space)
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

			// Convert click into local scaled panel coordinates
			double lx = (mouseX - panelX) / currentScale;
			double ly = (mouseY - panelY) / currentScale;

			// Header buttons: [x] Close, [*] Pin, [S] Settings, [R] Reset Pos
			int closeX = localW - 14;
			int pinX = closeX - 13;
			int gearX = pinX - 13;
			int resetX = gearX - 13;
			int headerBtnY = 3;

			if (isInside(lx, ly, closeX, headerBtnY, 11, 11)) {
				panelOpen = false;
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

			// Scrollbar drag
			int listTop = HEADER_HEIGHT + TABS_HEIGHT + 2;
			int listBottom = localH - PADDING;
			if (maxScroll > 0 && isInside(lx, ly, localW - 8, listTop, 7, listBottom - listTop)) {
				draggingScrollbar = true;
				updateScrollFromLocalMouse(ly, listTop, listBottom - listTop, false);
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
					String defaultMode = Math.abs(item.attribute().getDefaultValue() - 100.0) < 0.01
							? ModConfig.DisplayMode.PERCENT_FROM_100.name()
							: ModConfig.DisplayMode.AUTO.name();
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
		int contentHeight = computeContentHeight(rows);

		computePanelGeometry(screen, cfg, guiW, guiH, invLeft, invTop, invWidth, invHeight, contentHeight);

		if (draggingScrollbar) {
			double ly = (mouseY - panelY) / currentScale;
			if (settingsOpen) {
				int pTop = HEADER_HEIGHT + SETTINGS_CONTROLS_HEIGHT + 14;
				updateScrollFromLocalMouse(ly, pTop, (localH - PADDING) - pTop, true);
			} else {
				int lTop = HEADER_HEIGHT + TABS_HEIGHT + 2;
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

		int chromeLocalH = HEADER_HEIGHT + TABS_HEIGHT + 2 + PADDING + 2;
		int naturalScreenH = (int) Math.ceil((chromeLocalH + contentHeight) * currentScale);
		int configuredScreenH = Math.min(cfg.panelHeight, maxScreenH);

		if (settingsOpen || resizingBottom) {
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

		boolean resizeHover = (resizingRight || resizingBottom)
				|| (isInside(mouseX, mouseY, panelX, panelY, panelWidth, panelHeight)
				&& (mouseX >= panelX + panelWidth - 8 && mouseY >= panelY + panelHeight - 8));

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

		int closeX = localW - 14;
		int pinX = closeX - 13;
		int gearX = pinX - 13;
		int resetX = gearX - 13;
		int rightLimitX = cfg.hasCustomPosition ? resetX - 3 : gearX - 3;

		String titleKey = settingsOpen ? "gui.spellenginestatview.settings_title" : "gui.spellenginestatview.title";
		String titleStr = Component.translatable(titleKey).getString();
		int maxTitleW = Math.max(24, rightLimitX - 16);
		if (font.width(titleStr) > maxTitleW) {
			titleStr = font.plainSubstrByWidth(titleStr, Math.max(10, maxTitleW - 6)) + "..";
		}
		g.drawString(font, titleStr, 16, 5, 0xFFF5D88A, true);

		int headerBtnY = 3;
		if (cfg.hasCustomPosition) {
			boolean resetHover = isInside(lx, ly, resetX, headerBtnY, 11, 11);
			renderMiniHeaderButton(g, font, resetX, headerBtnY, "R", resetHover, false);
			if (resetHover) {
				hoveredTooltip = List.of(Component.translatable("gui.spellenginestatview.reset_pos").withStyle(ChatFormatting.YELLOW));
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

		// Bottom-right corner resize grip indicator
		int gripColor = resizeHover ? 0xFFFFDD66 : 0xAA8A94AD;
		g.fill(localW - 4, localH - 2, localW - 2, localH - 4, gripColor);
		g.hLine(localW - 6, localW - 2, localH - 2, gripColor);
		g.vLine(localW - 2, localH - 6, localH - 2, gripColor);
		g.hLine(localW - 4, localW - 2, localH - 4, gripColor);
		if (resizeHover && hoveredTooltip == null) {
			hoveredTooltip = List.of(Component.translatable("gui.spellenginestatview.resize_hint").withStyle(ChatFormatting.YELLOW));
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

		int listTop = HEADER_HEIGHT + TABS_HEIGHT + 2;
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
					renderStatRow(g, font, entry, listLeft, listRight, cursorY, statIndex, rowHovered);
				}
				if (rowHovered && entry.tooltip() != null && !entry.tooltip().isEmpty()) {
					hoveredTooltip = entry.tooltip();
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
				boolean active = item.existingConfig() != null && item.existingConfig().enabled;
				boolean hov = ly >= pickerTop && ly < pickerBottom && isInside(lx, ly, left, cy, listRight - left, PICKER_ROW_HEIGHT);
				if (hov) {
					g.fill(left, cy, listRight, cy + PICKER_ROW_HEIGHT, 0x24FFFFFF);
				} else if ((i & 1) == 1) {
					g.fill(left, cy, listRight, cy + PICKER_ROW_HEIGHT, 0x0AFFFFFF);
				}

				String mark = active ? "[v]" : "[+]";
				g.drawString(font, mark, left + 1, cy + 3, active ? 0xFF66FF88 : 0xFF9AA4BA, false);

				int rightLimit = listRight - 2;
				if (active && item.existingConfig() != null) {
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

				String attrName = StatIconRenderer.stripLeadingPackGlyphs(
						Component.translatable(item.attribute().getDescriptionId()).getString()
				);
				if (attrName.isBlank() || attrName.startsWith("attribute.name.")) {
					attrName = item.id().getPath();
				}
				int maxNameW = Math.max(16, rightLimit - (left + 18));
				g.drawString(font, truncate(font, attrName, maxNameW), left + 18, cy + 3, active ? 0xFFE8FFE8 : 0xFFC5CCD9, false);

				if (hov) {
					tooltip = List.of(
							Component.literal(attrName).withStyle(active ? ChatFormatting.GREEN : ChatFormatting.WHITE),
							Component.literal(item.id().toString()).withStyle(ChatFormatting.DARK_GRAY),
							Component.translatable("gui.spellenginestatview.opt.click_toggle").withStyle(ChatFormatting.GRAY)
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
			if (BUILT_IN_COVERED_ATTRIBUTES.contains(idStr) && (match == null || !match.enabled)) {
				continue;
			}
			result.add(new AvailableAttrItem(id, holder.value(), match));
		}

		result.sort(Comparator
				.<AvailableAttrItem, Boolean>comparing(a -> !(a.existingConfig() != null && a.existingConfig().enabled))
				.thenComparing(a -> "minecraft".equals(a.id().getNamespace()))
				.thenComparing(a -> a.id().toString()));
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

	private static void renderStatRow(
			GuiGraphics g, Font font, StatEntry entry, int left, int right, int y, int index, boolean hovered
	) {
		if (hovered) {
			g.fill(left, y, right, y + STAT_ROW_HEIGHT, 0x26FFFFFF);
		} else if ((index & 1) == 1) {
			g.fill(left, y, right, y + STAT_ROW_HEIGHT, 0x0BFFFFFF);
		}

		String valStr = entry.formattedValue();
		int valW = font.width(valStr);
		int valX = right - valW - 2;
		int labelColor = hovered ? 0xFFFFFFFF : (entry.highlighted() ? 0xFFE6ECF8 : 0xFFC5CCD9);

		if (StatIconRenderer.shouldDeferToPackGlyph(entry.icon(), entry.label())) {
			// Render Component directly preserving custom font/pack glyph without drawing a second icon
			int maxW = Math.max(20, valX - (left + 2) - 4);
			FormattedText clipped = font.substrByWidth(entry.label(), maxW);
			FormattedCharSequence seq = Language.getInstance().getVisualOrder(clipped);
			g.drawString(font, seq, left + 2, y + 3, labelColor, false);
		} else {
			StatIconRenderer.drawStatIcon(g, entry.icon(), left + 2, y + 2);
			int labelStartX = left + 13;
			int maxLabelW = Math.max(20, valX - labelStartX - 4);
			String cleanLabel = StatIconRenderer.stripLeadingPackGlyphs(entry.label().getString());
			g.drawString(font, truncate(font, cleanLabel, maxLabelW), labelStartX, y + 3, labelColor, false);
		}

		g.drawString(font, valStr, valX, y + 3, entry.valueColor(), true);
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
