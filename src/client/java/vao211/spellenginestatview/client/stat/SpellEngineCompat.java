package vao211.spellenginestatview.client.stat;

import net.minecraft.ChatFormatting;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Items;
import net.spell_engine.api.entity.SpellEngineAttributes;
import vao211.spellenginestatview.config.ModConfig;

import java.util.List;

public final class SpellEngineCompat {
	private SpellEngineCompat() {
	}

	public static void collect(LocalPlayer player, List<StatEntry> out, ModConfig cfg) {
		var evasion = SpellEngineAttributes.EVASION_CHANCE;
		if (!cfg.isBuiltInHidden("spell_engine:evasion_chance")
				&& evasion != null && evasion.entry != null && player.getAttributes().hasAttribute(evasion.entry)) {
			double evasionPct = evasion.asChance(player.getAttributeValue(evasion.entry)) * 100.0;
			out.add(new StatEntry(
					StatCategory.SPELL_ENGINE,
					StatIcon.item(Items.FEATHER),
					0xFF80FFAA,
					Component.translatable("stat.spellenginestatview.evasion_chance"),
					StatFormat.percent(evasionPct),
					evasionPct > 0.05 ? 0xFF80FFAA : 0xFFE8E8E8,
					evasionPct > 0.05,
					List.of(
							Component.translatable("stat.spellenginestatview.evasion_chance").withStyle(ChatFormatting.GREEN),
							Component.translatable("stat.spellenginestatview.evasion_chance.desc").withStyle(ChatFormatting.GRAY)
					),
					StatEditSpec.of(player, evasion.entry, StatEditSpec.ValueType.PERCENT, evasionPct, 1.0, 5.0)
			));
		}

		var healingTaken = SpellEngineAttributes.HEALING_TAKEN;
		if (!cfg.isBuiltInHidden("spell_engine:healing_taken")
				&& healingTaken != null && healingTaken.entry != null && player.getAttributes().hasAttribute(healingTaken.entry)) {
			double healingPct = healingTaken.asMultiplier(player.getAttributeValue(healingTaken.entry)) * 100.0;
			out.add(new StatEntry(
					StatCategory.SPELL_ENGINE,
					StatIcon.effectOrItem(MobEffects.REGENERATION, Items.GOLDEN_APPLE),
					0xFF77EE88,
					Component.translatable("stat.spellenginestatview.healing_taken"),
					StatFormat.percent(healingPct),
					Math.abs(healingPct - 100.0) > 0.05 ? (healingPct > 100.0 ? 0xFF77EE88 : 0xFFFF6666) : 0xFFE8E8E8,
					Math.abs(healingPct - 100.0) > 0.05,
					List.of(
							Component.translatable("stat.spellenginestatview.healing_taken").withStyle(ChatFormatting.GREEN),
							Component.translatable("stat.spellenginestatview.healing_taken.desc").withStyle(ChatFormatting.GRAY)
					),
					StatEditSpec.of(player, healingTaken.entry, StatEditSpec.ValueType.PERCENT, healingPct, 1.0, 10.0)
			));
		}

		var damageTaken = SpellEngineAttributes.DAMAGE_TAKEN;
		if (!cfg.isBuiltInHidden("spell_engine:damage_taken")
				&& damageTaken != null && damageTaken.entry != null && player.getAttributes().hasAttribute(damageTaken.entry)) {
			double damageTakenPct = damageTaken.asMultiplier(player.getAttributeValue(damageTaken.entry)) * 100.0;
			int valueColor = 0xFFE8E8E8;
			if (damageTakenPct < 99.95) {
				valueColor = 0xFF77EE88;
			} else if (damageTakenPct > 100.05) {
				valueColor = 0xFFFF6666;
			}
			out.add(new StatEntry(
					StatCategory.SPELL_ENGINE,
					StatIcon.effectOrItem(MobEffects.DAMAGE_RESISTANCE, Items.IRON_CHESTPLATE),
					0xFFFF8888,
					Component.translatable("stat.spellenginestatview.damage_taken"),
					StatFormat.percent(damageTakenPct),
					valueColor,
					Math.abs(damageTakenPct - 100.0) > 0.05,
					List.of(
							Component.translatable("stat.spellenginestatview.damage_taken").withStyle(ChatFormatting.RED),
							Component.translatable("stat.spellenginestatview.damage_taken.desc").withStyle(ChatFormatting.GRAY)
					),
					StatEditSpec.of(player, damageTaken.entry, StatEditSpec.ValueType.PERCENT, damageTakenPct, 1.0, 10.0)
			));
		}
	}
}
