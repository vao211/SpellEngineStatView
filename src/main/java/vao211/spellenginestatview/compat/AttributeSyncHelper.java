package vao211.spellenginestatview.compat;

import net.critical_strike.api.CriticalStrikeAttributes;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.spell_engine.api.entity.SpellEngineAttributes;
import vao211.spellenginestatview.SpellEngineStatView;
import vao211.spellenginestatview.config.ModConfig;

import java.util.Set;

public final class AttributeSyncHelper {
	private static final Set<String> RPG_SYNC_NAMESPACES = Set.of(
			"critical_strike",
			"spell_engine",
			"spell_power",
			"more_rpg_classes",
			"mrpg_lib",
			"berserker_rpg",
			"extraspellattributes",
			"ranged_weapon",
			"archers",
			"witcher_rpg",
			"witcher"
	);

	private AttributeSyncHelper() {
	}

	public static void enableSync() {
		Attributes.ATTACK_DAMAGE.value().setSyncable(true);

		if (FabricLoader.getInstance().isModLoaded("critical_strike")) {
			try {
				enableCriticalStrikeSync();
			} catch (Throwable t) {
				SpellEngineStatView.LOGGER.warn("Failed to mark Critical Strike attributes syncable", t);
			}
		}

		if (FabricLoader.getInstance().isModLoaded("spell_engine")) {
			try {
				enableSpellEngineSync();
			} catch (Throwable t) {
				SpellEngineStatView.LOGGER.warn("Failed to mark Spell Engine attributes syncable", t);
			}
		}

		// Ensure More RPG Library / Berserker (e.g. rage_modifier) and custom configured attributes sync to client
		try {
			for (var entry : BuiltInRegistries.ATTRIBUTE.entrySet()) {
				ResourceLocation id = entry.getKey().location();
				Attribute attr = entry.getValue();
				if (attr != null && RPG_SYNC_NAMESPACES.contains(id.getNamespace())) {
					attr.setSyncable(true);
				}
			}

			for (ModConfig.CustomStatConfig custom : ModConfig.get().customStats) {
				if (custom != null && custom.attributeId != null && !custom.attributeId.isBlank()) {
					ResourceLocation id = ResourceLocation.tryParse(custom.attributeId.trim());
					if (id != null) {
						BuiltInRegistries.ATTRIBUTE.getOptional(id).ifPresent(a -> a.setSyncable(true));
					}
				}
			}
		} catch (Throwable t) {
			SpellEngineStatView.LOGGER.warn("Failed to mark extra/custom attributes syncable", t);
		}
	}

	private static void enableCriticalStrikeSync() {
		for (var entry : CriticalStrikeAttributes.all) {
			if (entry != null && entry.attribute != null) {
				entry.attribute.setSyncable(true);
			}
		}
	}

	private static void enableSpellEngineSync() {
		for (var entry : SpellEngineAttributes.all) {
			if (entry != null && entry.attribute != null) {
				entry.attribute.setSyncable(true);
			}
		}
	}
}
