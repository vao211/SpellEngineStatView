package vao211.spellenginestatview.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import vao211.spellenginestatview.client.stat.StatIcon;

public final class StatIconRenderer {
	private static ItemStack cachedHeaderBook;

	private StatIconRenderer() {
	}

	public static ItemStack getSpellBookDisplayStack() {
		if (cachedHeaderBook == null) {
			Item item = BuiltInRegistries.ITEM
					.getOptional(ResourceLocation.fromNamespaceAndPath("spell_engine", "spell_book"))
					.filter(i -> i != Items.AIR)
					.orElse(Items.ENCHANTED_BOOK);
			cachedHeaderBook = new ItemStack(item);
		}
		return cachedHeaderBook;
	}

	public static boolean hasDedicatedSprite(StatIcon icon) {
		if (icon == null) {
			return false;
		}
		if (icon.guiSprite() != null) {
			return true;
		}
		if (icon.effectHolder() != null) {
			TextureAtlasSprite sprite = Minecraft.getInstance().getMobEffectTextures().get(icon.effectHolder());
			return sprite != null && !sprite.contents().name().equals(MissingTextureAtlasSprite.getLocation());
		}
		return false;
	}

	public static boolean shouldDeferToPackGlyph(StatIcon icon, Component label) {
		if (icon == null || !icon.allowPackGlyphFallback() || label == null) {
			return false;
		}
		return hasLeadingPackGlyph(label.getString());
	}

	public static boolean hasLeadingPackGlyph(String s) {
		if (s == null || s.isEmpty()) {
			return false;
		}
		int idx = skipWhitespaceAndFormatting(s, 0);
		if (idx >= s.length()) {
			return false;
		}
		return isPackGlyphAt(s, idx);
	}

	public static String stripLeadingPackGlyphs(String s) {
		if (s == null || s.isEmpty()) {
			return "";
		}
		int idx = 0;
		boolean strippedAnyGlyph = false;
		while (idx < s.length()) {
			int afterSkip = skipWhitespaceAndFormatting(s, idx);
			if (afterSkip >= s.length()) {
				break;
			}
			if (isPackGlyphAt(s, afterSkip)) {
				int cp = s.codePointAt(afterSkip);
				strippedAnyGlyph = true;
				idx = afterSkip + Character.charCount(cp);
			} else {
				idx = afterSkip;
				break;
			}
		}
		if (!strippedAnyGlyph) {
			return s.trim();
		}
		return idx >= s.length() ? "" : s.substring(idx).trim();
	}

	private static boolean isPackGlyphAt(String s, int idx) {
		int cp = s.codePointAt(idx);
		if (isAlwaysIconCodePoint(cp)) {
			return true;
		}
		// Resource packs (e.g. Icons / Attribute Icons) often map bitmap glyphs onto CJK, Hangul, Yi,
		// Syllabics, Greek, or Latin-1 symbol blocks followed by a space or ASCII text.
		if (cp > 0x007F && !isLatinVietnameseOrCyrillicLetter(cp)) {
			int nextIdx = skipFormattingOnly(s, idx + Character.charCount(cp));
			if (nextIdx >= s.length()) {
				return true;
			}
			int nextCp = s.codePointAt(nextIdx);
			return Character.isWhitespace(nextCp)
					|| Character.isSpaceChar(nextCp)
					|| (nextCp >= 'A' && nextCp <= 'Z')
					|| (nextCp >= 'a' && nextCp <= 'z')
					|| isAlwaysIconCodePoint(nextCp);
		}
		return false;
	}

	private static int skipFormattingOnly(String s, int start) {
		int idx = start;
		while (idx < s.length()) {
			char c = s.charAt(idx);
			if (c == '\u00A7' && idx + 1 < s.length()) {
				idx += 2;
				continue;
			}
			int cp = s.codePointAt(idx);
			int type = Character.getType(cp);
			if (type == Character.FORMAT || type == Character.CONTROL) {
				idx += Character.charCount(cp);
				continue;
			}
			break;
		}
		return idx;
	}

	private static int skipWhitespaceAndFormatting(String s, int start) {
		int idx = start;
		while (idx < s.length()) {
			char c = s.charAt(idx);
			if (c == '\u00A7' && idx + 1 < s.length()) {
				idx += 2;
				continue;
			}
			int cp = s.codePointAt(idx);
			int type = Character.getType(cp);
			if (Character.isWhitespace(cp) || Character.isSpaceChar(cp)
					|| type == Character.FORMAT || type == Character.CONTROL) {
				idx += Character.charCount(cp);
				continue;
			}
			break;
		}
		return idx;
	}

	private static boolean isAlwaysIconCodePoint(int codePoint) {
		int type = Character.getType(codePoint);
		return type == Character.PRIVATE_USE
				|| type == Character.UNASSIGNED
				|| type == Character.OTHER_SYMBOL
				|| type == Character.MATH_SYMBOL
				|| type == Character.CURRENCY_SYMBOL
				|| type == Character.MODIFIER_SYMBOL
				|| type == Character.SURROGATE
				|| (codePoint >= 0x2000 && codePoint <= 0x33FF)
				|| (codePoint >= 0xE000 && codePoint <= 0xFFFF)
				|| codePoint >= 0x10000;
	}

	private static boolean isLatinVietnameseOrCyrillicLetter(int cp) {
		return (cp >= 0x00C0 && cp <= 0x024F)
				|| (cp >= 0x1E00 && cp <= 0x1EFF)
				|| (cp >= 0x0400 && cp <= 0x052F);
	}

	public static void drawStatIcon(GuiGraphics g, StatIcon icon, int x, int y) {
		if (icon == null) {
			return;
		}

		// 1. Official MobEffect sprite (18x18 scaled cleanly to 9x9)
		if (icon.effectHolder() != null) {
			TextureAtlasSprite sprite = Minecraft.getInstance().getMobEffectTextures().get(icon.effectHolder());
			if (sprite != null && !sprite.contents().name().equals(MissingTextureAtlasSprite.getLocation())) {
				g.pose().pushPose();
				g.pose().translate(x, y, 0.0F);
				g.pose().scale(0.5F, 0.5F, 1.0F);
				g.blit(0, 0, 0, 18, 18, sprite);
				g.pose().popPose();
				return;
			}
		}

		// 2. Vanilla HUD GUI sprite (9x9)
		if (icon.guiSprite() != null) {
			if (icon.guiBgSprite() != null) {
				g.blitSprite(icon.guiBgSprite(), x, y, 9, 9);
			}
			g.blitSprite(icon.guiSprite(), x, y, 9, 9);
			return;
		}

		// 3. Crisp scaled ItemStack icon (16x16 -> 9x9, Z flattened so 3D blocks never clip tooltips)
		ItemStack stack = icon.fallbackItem();
		if (stack != null && !stack.isEmpty()) {
			drawScaledItem(g, stack, x, y, 9.0F);
		}
	}

	public static void drawScaledItem(GuiGraphics g, ItemStack stack, float x, float y, float sizePx) {
		float scale = sizePx / 16.0F;
		g.pose().pushPose();
		g.pose().translate(x, y, 0.0F);
		g.pose().scale(scale, scale, 0.01F);
		g.renderFakeItem(stack, 0, 0);
		g.pose().popPose();
	}
}
