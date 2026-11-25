package vao211.spellenginestatview.client.stat;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Optional;

public record StatIcon(
		Holder<MobEffect> effectHolder,
		ResourceLocation guiSprite,
		ResourceLocation guiBgSprite,
		ItemStack fallbackItem,
		boolean allowPackGlyphFallback
) {
	public static StatIcon guiSprite(String spritePath, String bgSpritePath, Item fallbackItem) {
		return new StatIcon(
				null,
				ResourceLocation.withDefaultNamespace(spritePath),
				bgSpritePath != null ? ResourceLocation.withDefaultNamespace(bgSpritePath) : null,
				new ItemStack(fallbackItem),
				false
		);
	}

	public static StatIcon item(Item item) {
		return new StatIcon(null, null, null, new ItemStack(item), false);
	}

	public static StatIcon effectOrItem(Holder<MobEffect> effect, Item fallbackItem) {
		return new StatIcon(effect, null, null, new ItemStack(fallbackItem), false);
	}

	public static StatIcon effectIdOrItem(ResourceLocation effectId, Item fallbackItem, boolean allowPackGlyph) {
		Holder<MobEffect> holder = effectId != null
				? BuiltInRegistries.MOB_EFFECT.getHolder(effectId).orElse(null)
				: null;
		return new StatIcon(holder, null, null, new ItemStack(fallbackItem), allowPackGlyph);
	}

	public static StatIcon fromConfigString(String spec, ResourceLocation attributeId, Item defaultItem) {
		if (spec != null && !spec.isBlank()) {
			String trimmed = spec.trim();
			if (trimmed.startsWith("effect:")) {
				ResourceLocation effId = ResourceLocation.tryParse(trimmed.substring("effect:".length()).trim());
				if (effId != null) {
					Optional<Holder.Reference<MobEffect>> eff = BuiltInRegistries.MOB_EFFECT.getHolder(effId);
					if (eff.isPresent()) {
						return new StatIcon(eff.get(), null, null, new ItemStack(defaultItem), false);
					}
				}
			} else {
				String itemStr = trimmed.startsWith("item:") ? trimmed.substring("item:".length()).trim() : trimmed;
				ResourceLocation id = ResourceLocation.tryParse(itemStr);
				if (id != null) {
					Optional<Item> itemOpt = BuiltInRegistries.ITEM.getOptional(id);
					if (itemOpt.isPresent() && itemOpt.get() != Items.AIR) {
						return new StatIcon(null, null, null, new ItemStack(itemOpt.get()), false);
					}
					Optional<Holder.Reference<MobEffect>> effOpt = BuiltInRegistries.MOB_EFFECT.getHolder(id);
					if (effOpt.isPresent()) {
						return new StatIcon(effOpt.get(), null, null, new ItemStack(defaultItem), false);
					}
				}
			}
		}

		// Auto-match MobEffect with same ID if any, otherwise allow pack font glyph if present on translation
		Holder<MobEffect> autoEffect = attributeId != null
				? BuiltInRegistries.MOB_EFFECT.getHolder(attributeId).orElse(null)
				: null;
		return new StatIcon(autoEffect, null, null, new ItemStack(defaultItem), true);
	}
}
