package vao211.spellenginestatview.client.stat;

import net.critical_strike.api.CriticalStrikeAttributes;
import net.critical_strike.internal.CritLogic;
import net.minecraft.ChatFormatting;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;
import vao211.spellenginestatview.config.ModConfig;

import java.util.ArrayList;
import java.util.List;

public final class CriticalStrikeCompat {
	private CriticalStrikeCompat() {
	}

	public static void collect(LocalPlayer player, List<StatEntry> out, ModConfig cfg) {
		double critChancePct = 0.0;
		double critDamagePct = 150.0;

		var chanceHolder = CriticalStrikeAttributes.CHANCE.attributeEntry;
		if (chanceHolder != null && player.getAttributes().hasAttribute(chanceHolder)) {
			double rawChance = player.getAttributeValue(chanceHolder);
			critChancePct = CriticalStrikeAttributes.CHANCE.asChance(rawChance) * 100.0;
		}

		var damageHolder = CriticalStrikeAttributes.DAMAGE.attributeEntry;
		if (damageHolder != null && player.getAttributes().hasAttribute(damageHolder)) {
			double rawDamage = player.getAttributeValue(damageHolder);
			critDamagePct = CriticalStrikeAttributes.DAMAGE.asMultiplier(rawDamage) * 100.0;
		}

		boolean holdingWeapon = CritLogic.isWeapon(player.getMainHandItem());

		if (!cfg.isBuiltInHidden("critical_strike:chance")) {
			List<Component> chanceTooltip = new ArrayList<>();
			chanceTooltip.add(Component.translatable("stat.spellenginestatview.crit_rate").withStyle(ChatFormatting.GOLD));
			chanceTooltip.add(Component.translatable("stat.spellenginestatview.crit_rate.desc").withStyle(ChatFormatting.GRAY));
			chanceTooltip.add(Component.translatable("stat.spellenginestatview.tooltip.current", StatFormat.percent(critChancePct)).withStyle(ChatFormatting.YELLOW));
			if (!holdingWeapon) {
				chanceTooltip.add(Component.translatable("stat.spellenginestatview.crit_rate.need_weapon").withStyle(ChatFormatting.DARK_GRAY));
			}

			out.add(new StatEntry(
					StatCategory.COMBAT,
					StatIcon.effectOrItem(CriticalStrikeAttributes.CHANCE.effectEntry, Items.NETHER_STAR),
					0xFFFFCC33,
					Component.translatable("stat.spellenginestatview.crit_rate"),
					StatFormat.percent(critChancePct),
					critChancePct > 5.05 ? 0xFFFFDD55 : 0xFFE8E8E8,
					critChancePct > 5.05,
					chanceTooltip,
					StatEditSpec.of(player, chanceHolder, StatEditSpec.ValueType.PERCENT, critChancePct, 1.0, 5.0)
			));
		}

		if (!cfg.isBuiltInHidden("critical_strike:damage")) {
			List<Component> damageTooltip = new ArrayList<>();
			damageTooltip.add(Component.translatable("stat.spellenginestatview.crit_damage").withStyle(ChatFormatting.GOLD));
			damageTooltip.add(Component.translatable("stat.spellenginestatview.crit_damage.desc").withStyle(ChatFormatting.GRAY));
			damageTooltip.add(Component.translatable("stat.spellenginestatview.tooltip.multiplier", StatFormat.number(critDamagePct / 100.0) + "x").withStyle(ChatFormatting.YELLOW));

			out.add(new StatEntry(
					StatCategory.COMBAT,
					StatIcon.effectOrItem(CriticalStrikeAttributes.DAMAGE.effectEntry, Items.DIAMOND_AXE),
					0xFFFF7733,
					Component.translatable("stat.spellenginestatview.crit_damage"),
					StatFormat.percent(critDamagePct),
					critDamagePct > 150.05 ? 0xFFFF8844 : 0xFFE8E8E8,
					critDamagePct > 150.05,
					damageTooltip,
					StatEditSpec.of(player, damageHolder, StatEditSpec.ValueType.PERCENT, critDamagePct, 1.0, 10.0)
			));
		}
	}
}
