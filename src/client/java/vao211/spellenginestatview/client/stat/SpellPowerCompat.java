package vao211.spellenginestatview.client.stat;

import net.minecraft.ChatFormatting;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.spell_power.api.SpellPower;
import net.spell_power.api.SpellPowerMechanics;
import net.spell_power.api.SpellResistance;
import net.spell_power.api.SpellSchool;
import net.spell_power.api.SpellSchools;
import vao211.spellenginestatview.config.ModConfig;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

public final class SpellPowerCompat {
	private record CoreSchoolSpec(String path, Item fallbackItem, int color, String labelKey) {
	}

	private static final List<CoreSchoolSpec> CORE_SCHOOLS = List.of(
			new CoreSchoolSpec("frost", Items.BLUE_ICE, 0xFF66E6FF, "stat.spellenginestatview.school.frost"),
			new CoreSchoolSpec("fire", Items.BLAZE_POWDER, 0xFFFF5533, "stat.spellenginestatview.school.fire"),
			new CoreSchoolSpec("arcane", Items.AMETHYST_SHARD, 0xFFFF66FF, "stat.spellenginestatview.school.arcane"),
			new CoreSchoolSpec("air", Items.WIND_CHARGE, 0xFFD6F5FF, "stat.spellenginestatview.school.air"),
			new CoreSchoolSpec("earth", Items.GRASS_BLOCK, 0xFFC89646, "stat.spellenginestatview.school.earth"),
			new CoreSchoolSpec("water", Items.HEART_OF_THE_SEA, 0xFF3399FF, "stat.spellenginestatview.school.water"),
			new CoreSchoolSpec("healing", Items.GLISTERING_MELON_SLICE, 0xFF66FF66, "stat.spellenginestatview.school.healing"),
			new CoreSchoolSpec("soul", Items.SOUL_LANTERN, 0xFF33E6CC, "stat.spellenginestatview.school.soul"),
			new CoreSchoolSpec("lightning", Items.LIGHTNING_ROD, 0xFFFFEE55, "stat.spellenginestatview.school.lightning")
	);

	private SpellPowerCompat() {
	}

	public static void collectMechanics(LocalPlayer player, List<StatEntry> out, ModConfig cfg) {
		SpellPower.Result genericResult = SpellPower.getSpellPower(SpellSchools.GENERIC, player);
		double spellCritChancePct = genericResult.criticalChance() * 100.0;
		double spellCritDamagePct = genericResult.criticalDamage() * 100.0;
		double spellHasteBonusPct = (SpellPower.getHaste(player, SpellSchools.GENERIC) - 1.0) * 100.0;

		if (!cfg.isBuiltInHidden("spell_power:critical_chance")) {
			Holder<MobEffect> critEff = resolveMechanicEffect(SpellPowerMechanics.CRITICAL_CHANCE);
			out.add(new StatEntry(
					StatCategory.SPELL_ENGINE,
					StatIcon.effectOrItem(critEff, Items.AMETHYST_CLUSTER),
					0xFFD966FF,
					Component.translatable("stat.spellenginestatview.spell_crit"),
					StatFormat.percent(spellCritChancePct),
					spellCritChancePct > 5.05 ? 0xFFE580FF : 0xFFE8E8E8,
					spellCritChancePct > 5.05,
					List.of(
							Component.translatable("stat.spellenginestatview.spell_crit").withStyle(ChatFormatting.LIGHT_PURPLE),
							Component.translatable("stat.spellenginestatview.spell_crit.desc").withStyle(ChatFormatting.GRAY),
							Component.translatable("stat.spellenginestatview.tooltip.current", StatFormat.percent(spellCritChancePct)).withStyle(ChatFormatting.AQUA)
					),
					StatEditSpec.of(player, SpellPowerMechanics.CRITICAL_CHANCE.attributeEntry, StatEditSpec.ValueType.PERCENT, spellCritChancePct, 1.0, 5.0)
			));
		}

		if (!cfg.isBuiltInHidden("spell_power:critical_damage")) {
			Holder<MobEffect> critDmgEff = resolveMechanicEffect(SpellPowerMechanics.CRITICAL_DAMAGE);
			out.add(new StatEntry(
					StatCategory.SPELL_ENGINE,
					StatIcon.effectOrItem(critDmgEff, Items.END_CRYSTAL),
					0xFFFF66B2,
					Component.translatable("stat.spellenginestatview.spell_crit_damage"),
					StatFormat.percent(spellCritDamagePct),
					spellCritDamagePct > 150.05 ? 0xFFFF80BF : 0xFFE8E8E8,
					spellCritDamagePct > 150.05,
					List.of(
							Component.translatable("stat.spellenginestatview.spell_crit_damage").withStyle(ChatFormatting.LIGHT_PURPLE),
							Component.translatable("stat.spellenginestatview.spell_crit_damage.desc").withStyle(ChatFormatting.GRAY),
							Component.translatable("stat.spellenginestatview.tooltip.multiplier", StatFormat.number(spellCritDamagePct / 100.0) + "x").withStyle(ChatFormatting.AQUA)
					),
					StatEditSpec.of(player, SpellPowerMechanics.CRITICAL_DAMAGE.attributeEntry, StatEditSpec.ValueType.PERCENT, spellCritDamagePct, 1.0, 10.0)
			));
		}

		if (!cfg.isBuiltInHidden("spell_power:haste")) {
			Holder<MobEffect> hasteEff = resolveMechanicEffect(SpellPowerMechanics.HASTE);
			out.add(new StatEntry(
					StatCategory.SPELL_ENGINE,
					StatIcon.effectOrItem(hasteEff, Items.CLOCK),
					0xFFCC99FF,
					Component.translatable("stat.spellenginestatview.spell_haste"),
					StatFormat.signedPercent(spellHasteBonusPct),
					spellHasteBonusPct > 0.05 ? 0xFFD9B3FF : (spellHasteBonusPct < -0.05 ? 0xFFFF6666 : 0xFFE8E8E8),
					Math.abs(spellHasteBonusPct) > 0.05,
					List.of(
							Component.translatable("stat.spellenginestatview.spell_haste").withStyle(ChatFormatting.LIGHT_PURPLE),
							Component.translatable("stat.spellenginestatview.spell_haste.desc").withStyle(ChatFormatting.GRAY),
							Component.translatable("stat.spellenginestatview.tooltip.cast_speed", StatFormat.percent(100.0 + spellHasteBonusPct)).withStyle(ChatFormatting.AQUA)
					),
					StatEditSpec.of(player, SpellPowerMechanics.HASTE.attributeEntry, StatEditSpec.ValueType.SIGNED_PERCENT, spellHasteBonusPct, 1.0, 5.0)
			));
		}

		var resistHolder = SpellResistance.Attributes.GENERIC != null ? SpellResistance.Attributes.GENERIC.attributeEntry : null;
		if (!cfg.isBuiltInHidden("spell_power:resistance.generic")
				&& resistHolder != null && player.getAttributes().hasAttribute(resistHolder)) {
			double resist = player.getAttributeValue(resistHolder);
			out.add(new StatEntry(
					StatCategory.SPELL_ENGINE,
					StatIcon.item(Items.SHIELD),
					0xFF66B2FF,
					Component.translatable("stat.spellenginestatview.spell_resistance"),
					StatFormat.number(resist),
					resist > 0.01 ? 0xFF80C1FF : 0xFFE8E8E8,
					resist > 0.01,
					List.of(
							Component.translatable("stat.spellenginestatview.spell_resistance").withStyle(ChatFormatting.AQUA),
							Component.translatable("stat.spellenginestatview.spell_resistance.desc").withStyle(ChatFormatting.GRAY)
					),
					StatEditSpec.of(player, resistHolder, StatEditSpec.ValueType.DECIMAL, resist, 1.0, 1.0)
			));
		}
	}

	public static void collectSpellPowers(LocalPlayer player, List<StatEntry> out, ModConfig cfg) {
		var genericAttr = SpellSchools.GENERIC.attributeEntry;
		if (!cfg.isBuiltInHidden("spell_power:generic")
				&& genericAttr != null && player.getAttributes().hasAttribute(genericAttr)) {
			double genericBase = SpellSchools.GENERIC.attributeBaseValue();
			double genericBonusPct = (player.getAttributeValue(genericAttr) / genericBase - 1.0) * 100.0;
			if (Math.abs(genericBonusPct) > 0.05) {
				out.add(new StatEntry(
						StatCategory.SPELL_POWER,
						resolveSchoolIcon(SpellSchools.GENERIC, "generic", Items.NETHER_STAR),
						0xFFE0B0FF,
						Component.translatable("stat.spellenginestatview.school.generic_bonus"),
						StatFormat.signedPercent(genericBonusPct),
						genericBonusPct > 0 ? 0xFFE6B8FF : 0xFFFF6666,
						true,
						List.of(
								Component.translatable("stat.spellenginestatview.school.generic_bonus").withStyle(ChatFormatting.LIGHT_PURPLE),
								Component.translatable("stat.spellenginestatview.school.generic_bonus.desc").withStyle(ChatFormatting.GRAY)
						),
						StatEditSpec.of(player, genericAttr, StatEditSpec.ValueType.SIGNED_PERCENT, genericBonusPct, genericBase / 100.0, 5.0)
				));
			}
		}

		Set<ResourceLocation> handledIds = new HashSet<>();
		handledIds.add(SpellSchools.GENERIC.id);

		for (CoreSchoolSpec spec : CORE_SCHOOLS) {
			if (cfg.isBuiltInHidden("spell_power:" + spec.path())) {
				continue;
			}
			SpellSchool school = resolveSchool(spec.path());
			if (school != null) {
				handledIds.add(school.id);
				StatIcon icon = resolveSchoolIcon(school, spec.path(), spec.fallbackItem());
				addSchoolEntry(player, out, school, icon, spec.color(), Component.translatable(spec.labelKey()));
			} else {
				ResourceLocation defaultEffectId = ResourceLocation.fromNamespaceAndPath("spell_power", spec.path());
				StatIcon icon = StatIcon.effectIdOrItem(defaultEffectId, spec.fallbackItem(), true);
				Optional<Holder.Reference<Attribute>> fallbackAttr = findFallbackAttribute(spec.path());
				if (fallbackAttr.isPresent() && player.getAttributes().hasAttribute(fallbackAttr.get())) {
					double val = player.getAttributeValue(fallbackAttr.get());
					out.add(new StatEntry(
							StatCategory.SPELL_POWER,
							icon,
							spec.color(),
							Component.translatable(spec.labelKey()),
							StatFormat.number(val),
							val > 0.005 ? spec.color() : 0xFFB8C0CC,
							val > 0.005,
							List.of(
									Component.translatable(spec.labelKey()).withStyle(style -> style.withColor(spec.color() & 0xFFFFFF)),
									Component.translatable("stat.spellenginestatview.tooltip.current", StatFormat.number(val)).withStyle(ChatFormatting.WHITE)
							),
							StatEditSpec.of(player, fallbackAttr.get(), StatEditSpec.ValueType.DECIMAL, val, 1.0, 1.0)
					));
				} else {
					out.add(new StatEntry(
							StatCategory.SPELL_POWER,
							icon,
							spec.color(),
							Component.translatable(spec.labelKey()),
							"0",
							0xFF8C94A4,
							false,
							List.of(
									Component.translatable(spec.labelKey()).withStyle(style -> style.withColor(spec.color() & 0xFFFFFF)),
									Component.translatable("stat.spellenginestatview.school.unregistered").withStyle(ChatFormatting.DARK_GRAY)
							)
					));
				}
			}
		}

		if (cfg.showExtraActiveSpellSchools) {
			for (SpellSchool school : SpellSchools.all()) {
				if (school == null || school.id == null || handledIds.contains(school.id) || !school.isMagicArchetype()) {
					continue;
				}
				if ("rage".equalsIgnoreCase(school.id.getPath()) || cfg.isBuiltInHidden(school.id.toString())) {
					continue;
				}
				var attrEntry = school.getAttributeEntry();
				if (attrEntry == null || !player.getAttributes().hasAttribute(attrEntry)) {
					continue;
				}
				SpellPower.Result result = SpellPower.getSpellPower(school, player);
				if (Math.abs(result.nonCriticalValue()) > 0.005) {
					int rgb = 0xFF000000 | (school.color & 0xFFFFFF);
					String translationKey = "attribute.name." + school.id.getNamespace() + "." + school.id.getPath();
					Item fallback = fallbackItemForExtraSchool(school.id.getPath());
					StatIcon icon = resolveSchoolIcon(school, school.id.getPath(), fallback);
					addSchoolEntry(player, out, school, icon, rgb, Component.translatable(translationKey));
				}
			}
		}
	}

	private static Holder<MobEffect> resolveMechanicEffect(SpellPowerMechanics.Entry entry) {
		if (entry == null) {
			return null;
		}
		if (entry.effectEntry != null) {
			return entry.effectEntry;
		}
		return BuiltInRegistries.MOB_EFFECT.getHolder(entry.id).orElse(null);
	}

	private static StatIcon resolveSchoolIcon(SpellSchool school, String path, Item fallbackItem) {
		String[] namespaces = {
				school != null && school.id != null ? school.id.getNamespace() : "spell_power",
				"spell_power",
				"more_rpg_classes",
				"mrpg_lib",
				"elemental_wizards_rpg"
		};
		for (String ns : namespaces) {
			Optional<Holder.Reference<MobEffect>> eff = BuiltInRegistries.MOB_EFFECT.getHolder(ResourceLocation.fromNamespaceAndPath(ns, path));
			if (eff.isPresent()) {
				return new StatIcon(eff.get(), null, null, new net.minecraft.world.item.ItemStack(fallbackItem), false);
			}
		}
		return new StatIcon(null, null, null, new net.minecraft.world.item.ItemStack(fallbackItem), false);
	}

	private static Item fallbackItemForExtraSchool(String path) {
		return switch (path.toLowerCase(Locale.ROOT)) {
			case "nature" -> Items.OAK_SAPLING;
			case "blood" -> Items.REDSTONE;
			case "holy" -> Items.GLOWSTONE_DUST;
			case "shadow", "unholy" -> Items.ECHO_SHARD;
			default -> Items.ENDER_EYE;
		};
	}

	private static void addSchoolEntry(LocalPlayer player, List<StatEntry> out, SpellSchool school, StatIcon icon, int color, Component label) {
		double nonCrit = 0.0;
		double critVal = 0.0;
		double critChancePct = 0.0;
		double critDamagePct = 150.0;

		var attrEntry = school.getAttributeEntry();
		if (attrEntry == null || player.getAttributes().hasAttribute(attrEntry)) {
			SpellPower.Result result = SpellPower.getSpellPower(school, player);
			nonCrit = result.nonCriticalValue();
			critVal = result.forcedCriticalValue();
			critChancePct = result.criticalChance() * 100.0;
			critDamagePct = result.criticalDamage() * 100.0;
		}

		boolean active = nonCrit > 0.005;
		List<Component> tooltip = new ArrayList<>();
		tooltip.add(label.copy().withStyle(style -> style.withColor(color & 0xFFFFFF)));
		tooltip.add(Component.translatable("stat.spellenginestatview.school.power_line", StatFormat.number(nonCrit)).withStyle(ChatFormatting.WHITE));
		if (active) {
			tooltip.add(Component.translatable("stat.spellenginestatview.school.crit_line",
					StatFormat.number(critVal),
					StatFormat.percent(critChancePct),
					StatFormat.percent(critDamagePct)
			).withStyle(ChatFormatting.GRAY));
		}

		double rawPerUnit = 1.0;
		var genericAttr = SpellSchools.GENERIC.attributeEntry;
		if (genericAttr != null && player.getAttributes().hasAttribute(genericAttr)) {
			double mult = player.getAttributeValue(genericAttr) / SpellSchools.GENERIC.attributeBaseValue();
			if (mult > 0.01) {
				rawPerUnit = 1.0 / mult;
			}
		}

		out.add(new StatEntry(
				StatCategory.SPELL_POWER,
				icon,
				color,
				label,
				StatFormat.number(nonCrit),
				active ? color : 0xFFB8C0CC,
				active,
				tooltip,
				StatEditSpec.of(player, attrEntry, StatEditSpec.ValueType.DECIMAL, nonCrit, rawPerUnit, 1.0)
		));
	}

	public static SpellSchool resolveSchool(String path) {
		SpellSchool direct = SpellSchools.getSchool("spell_power:" + path);
		if (direct != null) {
			return direct;
		}
		String normalized = path.toLowerCase(Locale.ROOT);
		for (SpellSchool school : SpellSchools.all()) {
			if (school != null && school.id != null && school.id.getPath().equalsIgnoreCase(normalized)) {
				return school;
			}
		}
		return null;
	}

	private static Optional<Holder.Reference<Attribute>> findFallbackAttribute(String path) {
		String[] namespaces = {"spell_power", "more_rpg_classes", "mrpg_lib", "elemental_wizards_rpg"};
		for (String ns : namespaces) {
			Optional<Holder.Reference<Attribute>> holder = BuiltInRegistries.ATTRIBUTE.getHolder(ResourceLocation.fromNamespaceAndPath(ns, path));
			if (holder.isPresent()) {
				return holder;
			}
		}
		return Optional.empty();
	}
}
