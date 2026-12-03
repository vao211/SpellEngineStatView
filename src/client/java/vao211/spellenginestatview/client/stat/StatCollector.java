package vao211.spellenginestatview.client.stat;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import vao211.spellenginestatview.SpellEngineStatView;
import vao211.spellenginestatview.config.ModConfig;
import vao211.spellenginestatview.dev.DevStatManager;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public final class StatCollector {
	private static final String[] RAGE_CANDIDATE_IDS = {
			"more_rpg_classes:rage_modifier",
			"mrpg_lib:rage_modifier",
			"more_rpg_classes:rage",
			"mrpg_lib:rage",
			"berserker_rpg:rage_modifier",
			"berserker_rpg:rage",
			"spell_power:rage"
	};

	private static final String[] RAGE_EFFECT_CANDIDATES = {
			"berserker_rpg:rage",
			"berserker_rpg:outlandish_rage",
			"more_rpg_classes:rage",
			"mrpg_lib:rage"
	};

	private StatCollector() {
	}

	public static List<StatEntry> collectAll(LocalPlayer player) {
		List<StatEntry> entries = new ArrayList<>(32);
		if (player == null) {
			return entries;
		}
		ModConfig cfg = ModConfig.get();

		collectVanillaCombat(player, entries, cfg);

		if (FabricLoader.getInstance().isModLoaded("critical_strike")) {
			try {
				CriticalStrikeCompat.collect(player, entries, cfg);
			} catch (Throwable t) {
				SpellEngineStatView.LOGGER.warn("Error reading Critical Strike stats", t);
				addFallbackPhysicalCrit(entries, cfg);
			}
		} else {
			addFallbackPhysicalCrit(entries, cfg);
		}

		collectBerserkerRage(player, entries, cfg);
		collectArcherStats(player, entries, cfg);
		collectWitcherStats(player, entries, cfg);

		if (FabricLoader.getInstance().isModLoaded("spell_power")) {
			try {
				SpellPowerCompat.collectMechanics(player, entries, cfg);
			} catch (Throwable t) {
				SpellEngineStatView.LOGGER.warn("Error reading Spell Power mechanics", t);
			}
		}

		if (FabricLoader.getInstance().isModLoaded("spell_engine")) {
			try {
				SpellEngineCompat.collect(player, entries, cfg);
			} catch (Throwable t) {
				SpellEngineStatView.LOGGER.warn("Error reading Spell Engine attributes", t);
			}
		}

		if (FabricLoader.getInstance().isModLoaded("spell_power")) {
			try {
				SpellPowerCompat.collectSpellPowers(player, entries, cfg);
			} catch (Throwable t) {
				SpellEngineStatView.LOGGER.warn("Error reading Spell Power schools", t);
			}
		}

		collectCustomStats(player, entries, cfg);

		// Keep entries grouped cleanly by StatCategory order
		entries.sort(Comparator.comparingInt(e -> e.category().ordinal()));
		return entries;
	}

	private static void collectVanillaCombat(LocalPlayer player, List<StatEntry> out, ModConfig cfg) {
		// 1. Max Health
		if (!cfg.isBuiltInHidden("minecraft:generic.max_health")) {
			double maxHealth = player.getMaxHealth();
			double currentHealth = player.getHealth();
			double absorption = player.getAbsorptionAmount();
			String hpText = absorption > 0.05
					? StatFormat.number(maxHealth) + " (+" + StatFormat.number(absorption) + ")"
					: StatFormat.number(maxHealth);

			List<Component> hpTooltip = new ArrayList<>();
			hpTooltip.add(Component.translatable("stat.spellenginestatview.max_health").withStyle(ChatFormatting.RED));
			hpTooltip.add(Component.translatable("stat.spellenginestatview.max_health.current",
					StatFormat.number(currentHealth), StatFormat.number(maxHealth)).withStyle(ChatFormatting.GRAY));
			if (absorption > 0.05) {
				hpTooltip.add(Component.translatable("stat.spellenginestatview.max_health.absorption",
						StatFormat.number(absorption)).withStyle(ChatFormatting.GOLD));
			}

			out.add(new StatEntry(
					StatCategory.BASIC,
					StatIcon.guiSprite("hud/heart/full", "hud/heart/container", Items.GOLDEN_APPLE),
					0xFFFF5555,
					Component.translatable("stat.spellenginestatview.max_health"),
					hpText,
					maxHealth > 20.05 ? 0xFFFF7777 : 0xFFE8E8E8,
					maxHealth > 20.05,
					hpTooltip,
					StatEditSpec.of(player, Attributes.MAX_HEALTH, StatEditSpec.ValueType.DECIMAL, maxHealth, 1.0, 2.0)
			));
		}

		// 2. Armor
		if (!cfg.isBuiltInHidden("minecraft:generic.armor")) {
			double armor = player.getAttributeValue(Attributes.ARMOR);
			out.add(new StatEntry(
					StatCategory.BASIC,
					StatIcon.guiSprite("hud/armor_full", null, Items.IRON_CHESTPLATE),
					0xFFB8C8D8,
					Component.translatable("stat.spellenginestatview.armor"),
					StatFormat.number(armor),
					armor > 0.05 ? 0xFFD0E4F7 : 0xFFE8E8E8,
					armor > 0.05,
					List.of(
							Component.translatable("stat.spellenginestatview.armor").withStyle(ChatFormatting.AQUA),
							Component.translatable("stat.spellenginestatview.armor.desc").withStyle(ChatFormatting.GRAY)
					),
					StatEditSpec.of(player, Attributes.ARMOR, StatEditSpec.ValueType.DECIMAL, armor, 1.0, 1.0)
			));
		}

		// 3. Armor Toughness
		if (!cfg.isBuiltInHidden("minecraft:generic.armor_toughness")) {
			double toughness = player.getAttributeValue(Attributes.ARMOR_TOUGHNESS);
			out.add(new StatEntry(
					StatCategory.BASIC,
					StatIcon.item(Items.DIAMOND_CHESTPLATE),
					0xFF55E0FF,
					Component.translatable("stat.spellenginestatview.armor_toughness"),
					StatFormat.number(toughness),
					toughness > 0.05 ? 0xFF66E6FF : 0xFFE8E8E8,
					toughness > 0.05,
					List.of(
							Component.translatable("stat.spellenginestatview.armor_toughness").withStyle(ChatFormatting.AQUA),
							Component.translatable("stat.spellenginestatview.armor_toughness.desc").withStyle(ChatFormatting.GRAY)
					),
					StatEditSpec.of(player, Attributes.ARMOR_TOUGHNESS, StatEditSpec.ValueType.DECIMAL, toughness, 1.0, 1.0)
			));
		}

		// 4. Attack Damage
		if (!cfg.isBuiltInHidden("minecraft:generic.attack_damage")) {
			double attackDamage = player.getAttributes().hasAttribute(Attributes.ATTACK_DAMAGE)
					? player.getAttributeValue(Attributes.ATTACK_DAMAGE)
					: 1.0;
			List<Component> atkTooltip = new ArrayList<>();
			atkTooltip.add(Component.translatable("stat.spellenginestatview.attack_damage").withStyle(ChatFormatting.GOLD));
			atkTooltip.add(Component.translatable("stat.spellenginestatview.attack_damage.desc").withStyle(ChatFormatting.GRAY));
			if (!player.getMainHandItem().isEmpty()) {
				atkTooltip.add(Component.translatable("stat.spellenginestatview.attack_damage.weapon",
						player.getMainHandItem().getHoverName()).withStyle(ChatFormatting.YELLOW));
			}

			out.add(new StatEntry(
					StatCategory.BASIC,
					StatIcon.item(Items.IRON_SWORD),
					0xFFFF9944,
					Component.translatable("stat.spellenginestatview.attack_damage"),
					StatFormat.number(attackDamage),
					attackDamage > 1.05 ? 0xFFFFB366 : 0xFFE8E8E8,
					attackDamage > 1.05,
					atkTooltip,
					StatEditSpec.of(player, Attributes.ATTACK_DAMAGE, StatEditSpec.ValueType.DECIMAL, attackDamage, 1.0, 1.0)
			));
		}

		// 5. Attack Speed
		if (!cfg.isBuiltInHidden("minecraft:generic.attack_speed")) {
			double attackSpeed = player.getAttributes().hasAttribute(Attributes.ATTACK_SPEED)
					? player.getAttributeValue(Attributes.ATTACK_SPEED)
					: 4.0;
			double cooldownSec = attackSpeed > 0.001 ? (1.0 / attackSpeed) : 0.0;
			out.add(new StatEntry(
					StatCategory.BASIC,
					StatIcon.effectOrItem(MobEffects.DIG_SPEED, Items.GOLDEN_SWORD),
					0xFF66EE77,
					Component.translatable("stat.spellenginestatview.attack_speed"),
					StatFormat.number(attackSpeed),
					0xFFE8E8E8,
					false,
					List.of(
							Component.translatable("stat.spellenginestatview.attack_speed").withStyle(ChatFormatting.GREEN),
							Component.translatable("stat.spellenginestatview.attack_speed.desc").withStyle(ChatFormatting.GRAY),
							Component.translatable("stat.spellenginestatview.attack_speed.cooldown",
									StatFormat.number(cooldownSec)).withStyle(ChatFormatting.YELLOW)
					),
					StatEditSpec.of(player, Attributes.ATTACK_SPEED, StatEditSpec.ValueType.DECIMAL, attackSpeed, 1.0, 0.2)
			));
		}

		// 6. Movement Speed
		if (!cfg.isBuiltInHidden("minecraft:generic.movement_speed")) {
			double moveSpeed = player.getAttributeValue(Attributes.MOVEMENT_SPEED);
			double baseMoveSpeed = player.getAttributeBaseValue(Attributes.MOVEMENT_SPEED);
			double movePct = baseMoveSpeed > 0.0001 ? (moveSpeed / baseMoveSpeed) * 100.0 : (moveSpeed / 0.1) * 100.0;
			double blocksPerSec = moveSpeed * 43.17;
			String moveText = StatFormat.speed(moveSpeed) + " (" + StatFormat.percent(movePct) + ")";

			out.add(new StatEntry(
					StatCategory.BASIC,
					StatIcon.effectOrItem(MobEffects.MOVEMENT_SPEED, Items.LEATHER_BOOTS),
					0xFF66CCFF,
					Component.translatable("stat.spellenginestatview.movement_speed"),
					moveText,
					movePct > 100.5 ? 0xFF80D4FF : (movePct < 99.5 ? 0xFFFF6666 : 0xFFE8E8E8),
					Math.abs(movePct - 100.0) > 0.5,
					List.of(
							Component.translatable("stat.spellenginestatview.movement_speed").withStyle(ChatFormatting.AQUA),
							Component.translatable("stat.spellenginestatview.movement_speed.bps",
									StatFormat.number(blocksPerSec)).withStyle(ChatFormatting.GRAY)
					),
					StatEditSpec.of(player, Attributes.MOVEMENT_SPEED, StatEditSpec.ValueType.SPEED, moveSpeed, 1.0, 0.01)
			));
		}
	}

	private static void collectBerserkerRage(LocalPlayer player, List<StatEntry> out, ModConfig cfg) {
		if (cfg.isBuiltInHidden("berserker:rage")) {
			return;
		}

		Holder<MobEffect> rageEffectIcon = null;
		for (String effStr : RAGE_EFFECT_CANDIDATES) {
			ResourceLocation effId = ResourceLocation.tryParse(effStr);
			if (effId != null) {
				Optional<Holder.Reference<MobEffect>> eff = BuiltInRegistries.MOB_EFFECT.getHolder(effId);
				if (eff.isPresent()) {
					rageEffectIcon = eff.get();
					break;
				}
			}
		}
		StatIcon icon = new StatIcon(rageEffectIcon, null, null, new net.minecraft.world.item.ItemStack(Items.NETHERITE_AXE), true);

		Holder.Reference<Attribute> rageAttr = findRageAttribute();
		if (rageAttr != null && player.getAttributes().hasAttribute(rageAttr)) {
			double raw = player.getAttributeValue(rageAttr);
			double def = rageAttr.value().getDefaultValue();
			double ragePct;
			if (Math.abs(def - 100.0) < 0.01) {
				ragePct = raw - 100.0;
			} else if (Math.abs(def - 1.0) < 0.01) {
				ragePct = (raw - 1.0) * 100.0;
			} else {
				ragePct = (raw > 0.0 && raw <= 2.0) ? raw * 100.0 : raw;
			}

			double missingHpRatio = player.getMaxHealth() > 0.001
					? Math.clamp(1.0 - (player.getHealth() / player.getMaxHealth()), 0.0, 1.0)
					: 0.0;
			double currentBonusPct = ragePct * missingHpRatio;

			List<Component> tooltip = new ArrayList<>();
			tooltip.add(Component.translatable("stat.spellenginestatview.rage_power").withStyle(ChatFormatting.RED));
			tooltip.add(Component.translatable("stat.spellenginestatview.rage_power.desc").withStyle(ChatFormatting.GRAY));
			tooltip.add(Component.translatable("stat.spellenginestatview.tooltip.current", StatFormat.percent(ragePct)).withStyle(ChatFormatting.GOLD));
			if (ragePct > 0.05) {
				tooltip.add(Component.translatable("stat.spellenginestatview.rage_power.active_bonus",
						StatFormat.signedPercent(currentBonusPct)).withStyle(ChatFormatting.YELLOW));
			}

			double rageRawPerUnit = Math.abs(def - 100.0) < 0.01
					? 1.0
					: (Math.abs(def - 1.0) < 0.01 ? 0.01 : ((raw > 0.0 && raw <= 2.0) ? 0.01 : 1.0));
			out.add(new StatEntry(
					StatCategory.RAGE,
					icon,
					0xFFFF4444,
					Component.translatable("stat.spellenginestatview.rage_power"),
					StatFormat.percent(ragePct),
					ragePct > 0.05 ? 0xFFFF5555 : 0xFFE8E8E8,
					ragePct > 0.05,
					tooltip,
					StatEditSpec.of(player, rageAttr, StatEditSpec.ValueType.PERCENT, ragePct, rageRawPerUnit, 5.0)
			));
			return;
		}

		// Also check if registered as a SpellSchool named "rage"
		if (FabricLoader.getInstance().isModLoaded("spell_power")) {
			try {
				var school = SpellPowerCompat.resolveSchool("rage");
				if (school != null) {
					double val = net.spell_power.api.SpellPower.getSpellPower(school, player).nonCriticalValue();
					out.add(new StatEntry(
							StatCategory.RAGE,
							icon,
							0xFFFF4444,
							Component.translatable("stat.spellenginestatview.rage_power"),
							StatFormat.number(val),
							val > 0.05 ? 0xFFFF5555 : 0xFFE8E8E8,
							val > 0.05,
							List.of(
									Component.translatable("stat.spellenginestatview.rage_power").withStyle(ChatFormatting.RED),
									Component.translatable("stat.spellenginestatview.rage_power.desc").withStyle(ChatFormatting.GRAY)
							),
							StatEditSpec.of(player, school.getAttributeEntry(), StatEditSpec.ValueType.DECIMAL, val, 1.0, 1.0)
					));
					return;
				}
			} catch (Throwable ignored) {
			}
		}

		// Safe fallback when More RPG Library / Berserker is not installed yet
		out.add(new StatEntry(
				StatCategory.RAGE,
				icon,
				0xFFFF4444,
				Component.translatable("stat.spellenginestatview.rage_power"),
				"0%",
				0xFF8C94A4,
				false,
				List.of(
						Component.translatable("stat.spellenginestatview.rage_power").withStyle(ChatFormatting.RED),
						Component.translatable("stat.spellenginestatview.rage_power.desc").withStyle(ChatFormatting.GRAY),
						Component.translatable("stat.spellenginestatview.rage_power.missing").withStyle(ChatFormatting.DARK_GRAY)
				)
		));
	}

	private static void collectArcherStats(LocalPlayer player, List<StatEntry> out, ModConfig cfg) {
		List<Holder.Reference<Attribute>> archerAttrs = BuiltInRegistries.ATTRIBUTE.holders()
				.filter(h -> isArcherAttributeId(h.key().location()))
				.sorted(Comparator.comparing(h -> h.key().location().toString()))
				.toList();
		for (Holder.Reference<Attribute> holder : archerAttrs) {
			ResourceLocation id = holder.key().location();
			String key = id.toString();
			if (cfg.isBuiltInHidden(key) || !player.getAttributes().hasAttribute(holder)) {
				continue;
			}
			addAutoAttributeEntry(player, out, holder, StatCategory.ARCHER, pickArcherIcon(id), 0xFF7CE87C);
		}
	}

	private static void collectWitcherStats(LocalPlayer player, List<StatEntry> out, ModConfig cfg) {
		List<Holder.Reference<Attribute>> witcherAttrs = BuiltInRegistries.ATTRIBUTE.holders()
				.filter(h -> isWitcherAttributeId(h.key().location()))
				.sorted(Comparator.comparing(h -> h.key().location().toString()))
				.toList();
		for (Holder.Reference<Attribute> holder : witcherAttrs) {
			ResourceLocation id = holder.key().location();
			String key = id.toString();
			if (cfg.isBuiltInHidden(key) || !player.getAttributes().hasAttribute(holder)) {
				continue;
			}
			addAutoAttributeEntry(player, out, holder, StatCategory.WITCHER, pickWitcherIcon(id), 0xFFD4AF37);
		}
	}

	private static void addAutoAttributeEntry(
			LocalPlayer player,
			List<StatEntry> out,
			Holder.Reference<Attribute> holder,
			StatCategory category,
			StatIcon icon,
			int color
	) {
		ResourceLocation id = holder.key().location();
		double rawDef = holder.value().getDefaultValue();
		boolean dynamicNanBase = Double.isNaN(rawDef);
		double def = dynamicNanBase ? 1.0 : rawDef;
		double raw = DevStatManager.getEffectiveAttributeValue(player.getAttribute(holder));

		double displayVal = computeDisplayValue(raw, rawDef, ModConfig.DisplayMode.AUTO);
		String formatted = formatCustomValue(raw, rawDef, ModConfig.DisplayMode.AUTO);
		boolean changed = Math.abs(raw - def) > 0.005;
		Component label = resolveDefaultAttributeLabel(id, holder.value());
		StatEditSpec editSpec = buildCustomEditSpec(player, holder, displayVal, rawDef, ModConfig.DisplayMode.AUTO);

		out.add(new StatEntry(
				category,
				icon,
				color,
				label,
				formatted,
				changed ? color : 0xFFE8E8E8,
				changed,
				List.of(
						label.copy().withStyle(style -> style.withColor(color & 0xFFFFFF)),
						Component.literal(id.toString()).withStyle(ChatFormatting.DARK_GRAY),
						Component.translatable("stat.spellenginestatview.tooltip.current", formatted).withStyle(ChatFormatting.WHITE)
				),
				editSpec
		));
	}

	public static boolean isArcherAttributeId(ResourceLocation id) {
		if (id == null) {
			return false;
		}
		String ns = id.getNamespace();
		return "ranged_weapon".equals(ns) || "archers".equals(ns);
	}

	public static boolean isWitcherAttributeId(ResourceLocation id) {
		if (id == null) {
			return false;
		}
		String ns = id.getNamespace();
		if ("witcher_rpg".equals(ns) || "witcher".equals(ns)) {
			return true;
		}
		String path = id.getPath();
		return path.contains("adrenaline") || path.contains("toxicity") || path.contains("sign_intensity");
	}

	private static StatIcon pickArcherIcon(ResourceLocation id) {
		String path = id.getPath();
		Item fallback = Items.BOW;
		if (path.contains("haste") || path.contains("pull") || path.contains("draw")) {
			fallback = Items.CROSSBOW;
		} else if (path.contains("velocity") || path.contains("arrow")) {
			fallback = Items.ARROW;
		}
		return StatIcon.effectIdOrItem(id, fallback, true);
	}

	private static StatIcon pickWitcherIcon(ResourceLocation id) {
		String path = id.getPath();
		Item fallback = Items.IRON_SWORD;
		if (path.contains("sign") || path.contains("igni") || path.contains("aard") || path.contains("quen") || path.contains("yrden") || path.contains("axii")) {
			fallback = Items.BLAZE_POWDER;
		} else if (path.contains("toxicity") || path.contains("potion")) {
			fallback = Items.POTION;
		} else if (path.contains("adrenaline")) {
			fallback = Items.REDSTONE;
		}
		return StatIcon.effectIdOrItem(id, fallback, true);
	}

	public record BuiltInStatDef(String key, Component label, StatCategory category, ResourceLocation attributeId) {
	}

	public static List<BuiltInStatDef> getBuiltInStatDefs() {
		List<BuiltInStatDef> defs = new ArrayList<>();
		defs.add(new BuiltInStatDef("minecraft:generic.max_health", Component.translatable("stat.spellenginestatview.max_health"), StatCategory.BASIC, ResourceLocation.withDefaultNamespace("generic.max_health")));
		defs.add(new BuiltInStatDef("minecraft:generic.armor", Component.translatable("stat.spellenginestatview.armor"), StatCategory.BASIC, ResourceLocation.withDefaultNamespace("generic.armor")));
		defs.add(new BuiltInStatDef("minecraft:generic.armor_toughness", Component.translatable("stat.spellenginestatview.armor_toughness"), StatCategory.BASIC, ResourceLocation.withDefaultNamespace("generic.armor_toughness")));
		defs.add(new BuiltInStatDef("minecraft:generic.attack_damage", Component.translatable("stat.spellenginestatview.attack_damage"), StatCategory.BASIC, ResourceLocation.withDefaultNamespace("generic.attack_damage")));
		defs.add(new BuiltInStatDef("minecraft:generic.attack_speed", Component.translatable("stat.spellenginestatview.attack_speed"), StatCategory.BASIC, ResourceLocation.withDefaultNamespace("generic.attack_speed")));
		defs.add(new BuiltInStatDef("minecraft:generic.movement_speed", Component.translatable("stat.spellenginestatview.movement_speed"), StatCategory.BASIC, ResourceLocation.withDefaultNamespace("generic.movement_speed")));
		defs.add(new BuiltInStatDef("critical_strike:chance", Component.translatable("stat.spellenginestatview.crit_rate"), StatCategory.BASIC, ResourceLocation.fromNamespaceAndPath("critical_strike", "chance")));
		defs.add(new BuiltInStatDef("critical_strike:damage", Component.translatable("stat.spellenginestatview.crit_damage"), StatCategory.BASIC, ResourceLocation.fromNamespaceAndPath("critical_strike", "damage")));
		defs.add(new BuiltInStatDef("spell_engine:evasion_chance", Component.translatable("stat.spellenginestatview.evasion_chance"), StatCategory.BASIC, ResourceLocation.fromNamespaceAndPath("spell_engine", "evasion_chance")));
		defs.add(new BuiltInStatDef("spell_engine:healing_taken", Component.translatable("stat.spellenginestatview.healing_taken"), StatCategory.BASIC, ResourceLocation.fromNamespaceAndPath("spell_engine", "healing_taken")));
		defs.add(new BuiltInStatDef("spell_engine:damage_taken", Component.translatable("stat.spellenginestatview.damage_taken"), StatCategory.BASIC, ResourceLocation.fromNamespaceAndPath("spell_engine", "damage_taken")));

		defs.add(new BuiltInStatDef("spell_power:critical_chance", Component.translatable("stat.spellenginestatview.spell_crit"), StatCategory.MAGE, ResourceLocation.fromNamespaceAndPath("spell_power", "critical_chance")));
		defs.add(new BuiltInStatDef("spell_power:critical_damage", Component.translatable("stat.spellenginestatview.spell_crit_damage"), StatCategory.MAGE, ResourceLocation.fromNamespaceAndPath("spell_power", "critical_damage")));
		defs.add(new BuiltInStatDef("spell_power:haste", Component.translatable("stat.spellenginestatview.spell_haste"), StatCategory.MAGE, ResourceLocation.fromNamespaceAndPath("spell_power", "haste")));
		defs.add(new BuiltInStatDef("spell_power:resistance.generic", Component.translatable("stat.spellenginestatview.spell_resistance"), StatCategory.MAGE, ResourceLocation.fromNamespaceAndPath("spell_power", "resistance.generic")));
		defs.add(new BuiltInStatDef("spell_power:generic", Component.translatable("stat.spellenginestatview.school.generic_bonus"), StatCategory.MAGE, ResourceLocation.fromNamespaceAndPath("spell_power", "generic")));
		for (String school : List.of("frost", "fire", "arcane", "air", "earth", "water", "healing", "soul", "lightning")) {
			defs.add(new BuiltInStatDef("spell_power:" + school, Component.translatable("stat.spellenginestatview.school." + school), StatCategory.MAGE, ResourceLocation.fromNamespaceAndPath("spell_power", school)));
		}

		defs.add(new BuiltInStatDef("berserker:rage", Component.translatable("stat.spellenginestatview.rage_power"), StatCategory.RAGE, null));

		for (Holder.Reference<Attribute> holder : BuiltInRegistries.ATTRIBUTE.holders().toList()) {
			ResourceLocation id = holder.key().location();
			if (isArcherAttributeId(id)) {
				defs.add(new BuiltInStatDef(id.toString(), resolveDefaultAttributeLabel(id, holder.value()), StatCategory.ARCHER, id));
			} else if (isWitcherAttributeId(id)) {
				defs.add(new BuiltInStatDef(id.toString(), resolveDefaultAttributeLabel(id, holder.value()), StatCategory.WITCHER, id));
			}
		}
		return defs;
	}

	private static Holder.Reference<Attribute> findRageAttribute() {
		for (String candidate : RAGE_CANDIDATE_IDS) {
			ResourceLocation id = ResourceLocation.tryParse(candidate);
			if (id != null) {
				Optional<Holder.Reference<Attribute>> holder = BuiltInRegistries.ATTRIBUTE.getHolder(id);
				if (holder.isPresent()) {
					return holder.get();
				}
			}
		}
		return BuiltInRegistries.ATTRIBUTE.holders()
				.filter(h -> {
					ResourceLocation id = h.key().location();
					String path = id.getPath();
					return path.equals("rage") || path.equals("rage_modifier") || path.contains("rage_power");
				})
				.findFirst()
				.orElse(null);
	}

	private static void collectCustomStats(LocalPlayer player, List<StatEntry> out, ModConfig cfg) {
		if (cfg.customStats == null || cfg.customStats.isEmpty()) {
			return;
		}
		for (ModConfig.CustomStatConfig custom : cfg.customStats) {
			if (custom == null || !custom.enabled || custom.attributeId == null || custom.attributeId.isBlank()) {
				continue;
			}
			ResourceLocation attrId = ResourceLocation.tryParse(custom.attributeId.trim());
			if (attrId == null || isArcherAttributeId(attrId) || isWitcherAttributeId(attrId)) {
				continue;
			}
			Optional<Holder.Reference<Attribute>> holderOpt = BuiltInRegistries.ATTRIBUTE.getHolder(attrId);
			if (holderOpt.isEmpty()) {
				continue;
			}
			Holder.Reference<Attribute> holder = holderOpt.get();
			double rawDef = holder.value().getDefaultValue();
			boolean dynamicNanBase = Double.isNaN(rawDef);
			double def = dynamicNanBase ? 1.0 : rawDef;
			double raw = player.getAttributes().hasAttribute(holder)
					? DevStatManager.getEffectiveAttributeValue(player.getAttribute(holder))
					: def;

			ModConfig.DisplayMode mode = custom.parsedDisplayMode();
			double effectiveVal = computeDisplayValue(raw, rawDef, mode);
			if (custom.hideIfZero && Math.abs(effectiveVal) < 0.005) {
				continue;
			}

			String formatted = formatCustomValue(raw, rawDef, mode);
			Component label;
			if (custom.label != null && !custom.label.isBlank()) {
				String trimmedLabel = custom.label.trim();
				label = Language.getInstance().has(trimmedLabel)
						? Component.translatable(trimmedLabel)
						: Component.literal(trimmedLabel);
			} else {
				label = resolveDefaultAttributeLabel(attrId, holder.value());
			}

			StatCategory category = StatCategory.fromConfig(custom.category);
			int color = custom.parsedColor(0xFF90CAF9);
			StatIcon icon = StatIcon.fromConfigString(custom.icon, attrId, Items.AMETHYST_SHARD);
			boolean changed = Math.abs(raw - def) > 0.005;

			StatEditSpec customEdit = buildCustomEditSpec(player, holder, effectiveVal, rawDef, mode);
			out.add(new StatEntry(
					category,
					icon,
					color,
					label,
					formatted,
					changed ? color : 0xFFE8E8E8,
					changed,
					List.of(
							label.copy().withStyle(style -> style.withColor(color & 0xFFFFFF)),
							Component.literal(attrId.toString()).withStyle(ChatFormatting.DARK_GRAY),
							Component.translatable("stat.spellenginestatview.tooltip.current", formatted).withStyle(ChatFormatting.WHITE)
					),
					customEdit
			));
		}
	}

	public static Component resolveDefaultAttributeLabel(ResourceLocation attrId, Attribute attr) {
		if (attrId != null && "extraspellattributes".equals(attrId.getNamespace())) {
			switch (attrId.getPath()) {
				case "evasion_chance":
					return Component.translatable("stat.spellenginestatview.esa.evasion_chance");
				case "evasion_rating":
					return Component.translatable("stat.spellenginestatview.esa.evasion_rating");
				case "suppression_chance":
					return Component.translatable("stat.spellenginestatview.esa.suppression_chance");
				case "suppression_rating":
					return Component.translatable("stat.spellenginestatview.esa.suppression_rating");
				default:
					break;
			}
		}
		return Component.translatable(attr.getDescriptionId());
	}

	private static StatEditSpec buildCustomEditSpec(
			LocalPlayer player, Holder.Reference<Attribute> holder, double displayVal, double def, ModConfig.DisplayMode mode
	) {
		return switch (mode) {
			case AUTO -> Double.isNaN(def)
					? StatEditSpec.of(player, holder, StatEditSpec.ValueType.PERCENT, displayVal, 0.01, 5.0)
					: (Math.abs(def - 100.0) < 0.01
							? StatEditSpec.of(player, holder, StatEditSpec.ValueType.PERCENT, displayVal, 1.0, 5.0)
							: StatEditSpec.of(player, holder, StatEditSpec.ValueType.DECIMAL, displayVal, 1.0, 1.0));
			case NUMBER -> StatEditSpec.of(player, holder, StatEditSpec.ValueType.DECIMAL, displayVal, 1.0, 1.0);
			case PERCENT_FROM_100, MULTIPLIER_FROM_100 ->
					StatEditSpec.of(player, holder, StatEditSpec.ValueType.PERCENT, displayVal, 1.0, 5.0);
			case PERCENT_0_TO_1 ->
					StatEditSpec.of(player, holder, StatEditSpec.ValueType.PERCENT, displayVal, 0.01, 5.0);
			case PERCENT_BASE_1 ->
					StatEditSpec.of(player, holder, StatEditSpec.ValueType.PERCENT, displayVal, 0.01, 5.0);
		};
	}

	private static double computeDisplayValue(double raw, double def, ModConfig.DisplayMode mode) {
		return switch (mode) {
			case AUTO -> Double.isNaN(def)
					? (raw - 1.0) * 100.0
					: (Math.abs(def - 100.0) < 0.01 ? (raw - 100.0) : raw);
			case NUMBER -> raw;
			case PERCENT_FROM_100 -> raw - 100.0;
			case MULTIPLIER_FROM_100 -> raw;
			case PERCENT_0_TO_1 -> raw * 100.0;
			case PERCENT_BASE_1 -> (raw - 1.0) * 100.0;
		};
	}

	private static String formatCustomValue(double raw, double def, ModConfig.DisplayMode mode) {
		return switch (mode) {
			case AUTO -> Double.isNaN(def)
					? StatFormat.percent((raw - 1.0) * 100.0)
					: (Math.abs(def - 100.0) < 0.01
							? StatFormat.percent(raw - 100.0)
							: StatFormat.number(raw));
			case NUMBER -> StatFormat.number(raw);
			case PERCENT_FROM_100 -> StatFormat.percent(raw - 100.0);
			case MULTIPLIER_FROM_100 -> StatFormat.percent(raw);
			case PERCENT_0_TO_1 -> StatFormat.percent(raw * 100.0);
			case PERCENT_BASE_1 -> StatFormat.signedPercent((raw - 1.0) * 100.0);
		};
	}

	private static void addFallbackPhysicalCrit(List<StatEntry> out, ModConfig cfg) {
		if (!cfg.isBuiltInHidden("critical_strike:chance")) {
			out.add(new StatEntry(
					StatCategory.BASIC,
					StatIcon.item(Items.NETHER_STAR),
					0xFFFFCC33,
					Component.translatable("stat.spellenginestatview.crit_rate"),
					"0%",
					0xFF8C94A4,
					false,
					List.of(
							Component.translatable("stat.spellenginestatview.crit_rate").withStyle(ChatFormatting.GOLD),
							Component.translatable("stat.spellenginestatview.crit_missing_mod").withStyle(ChatFormatting.DARK_GRAY)
					)
			));
		}
		if (!cfg.isBuiltInHidden("critical_strike:damage")) {
			out.add(new StatEntry(
					StatCategory.BASIC,
					StatIcon.item(Items.DIAMOND_AXE),
					0xFFFF7733,
					Component.translatable("stat.spellenginestatview.crit_damage"),
					"150%",
					0xFF8C94A4,
					false,
					List.of(
							Component.translatable("stat.spellenginestatview.crit_damage").withStyle(ChatFormatting.GOLD),
							Component.translatable("stat.spellenginestatview.crit_missing_mod").withStyle(ChatFormatting.DARK_GRAY)
					)
			));
		}
	}
}
