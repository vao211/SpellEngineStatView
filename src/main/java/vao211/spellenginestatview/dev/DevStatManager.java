package vao211.spellenginestatview.dev;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import vao211.spellenginestatview.SpellEngineStatView;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class DevStatManager {
	public static final ResourceLocation DEV_MODIFIER_ID = SpellEngineStatView.id("dev_override");

	private static final Set<UUID> ACTIVE_DEV_PLAYERS = ConcurrentHashMap.newKeySet();

	private DevStatManager() {
	}

	/**
	 * Dev mode can ONLY be enabled when the player has cheats/OP permission (level >= 2)
	 * AND is currently in Creative mode.
	 */
	public static boolean canEnableDevMode(ServerPlayer player) {
		return player != null && player.hasPermissions(2) && player.isCreative();
	}

	/**
	 * Once enabled, Dev mode remains unlocked even if the player switches to Survival
	 * (as long as they still have cheats/OP permission and haven't turned Dev mode off).
	 */
	public static boolean canUseDevMode(ServerPlayer player) {
		return player != null && ACTIVE_DEV_PLAYERS.contains(player.getUUID()) && player.hasPermissions(2);
	}

	public static boolean isDevModeActive(ServerPlayer player) {
		return player != null && ACTIVE_DEV_PLAYERS.contains(player.getUUID());
	}

	public static boolean setDevMode(ServerPlayer player, boolean enable) {
		if (player == null) {
			return false;
		}
		if (!enable) {
			ACTIVE_DEV_PLAYERS.remove(player.getUUID());
			return false;
		}
		if (canUseDevMode(player) || canEnableDevMode(player)) {
			ACTIVE_DEV_PLAYERS.add(player.getUUID());
			return true;
		}
		return false;
	}

	public static void onPlayerDisconnect(ServerPlayer player) {
		if (player != null) {
			ACTIVE_DEV_PLAYERS.remove(player.getUUID());
		}
	}

	public static void applyAttributeSet(ServerPlayer player, ResourceLocation attributeId, double targetRawValue) {
		if (!canUseDevMode(player) || attributeId == null || !Double.isFinite(targetRawValue)) {
			return;
		}
		Optional<Holder.Reference<Attribute>> holderOpt = BuiltInRegistries.ATTRIBUTE.getHolder(attributeId);
		if (holderOpt.isEmpty()) {
			return;
		}
		Holder.Reference<Attribute> holder = holderOpt.get();
		AttributeInstance instance = player.getAttribute(holder);
		if (instance == null) {
			return;
		}

		double sanitizedTarget = holder.value().sanitizeValue(targetRawValue);
		if (holder.is(Attributes.MAX_HEALTH)) {
			sanitizedTarget = Math.max(1.0, sanitizedTarget);
		}

		// Remove previous dev modifier to measure true baseline (including equipment/potions)
		instance.removeModifier(DEV_MODIFIER_ID);
		double baseline = getEffectiveAttributeValue(instance);

		// Compute effective multiplicative factor from other modifiers so ADD_VALUE hits exact target
		double multBase = 1.0;
		double multTotal = 1.0;
		for (AttributeModifier mod : instance.getModifiers()) {
			if (mod.operation() == AttributeModifier.Operation.ADD_MULTIPLIED_BASE) {
				multBase += mod.amount();
			} else if (mod.operation() == AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL) {
				multTotal *= (1.0 + mod.amount());
			}
		}
		double factor = multBase * multTotal;
		double neededAdd = Math.abs(factor) > 1.0e-6
				? (sanitizedTarget - baseline) / factor
				: (sanitizedTarget - baseline);

		if (Double.isFinite(neededAdd) && Math.abs(neededAdd) > 1.0e-6) {
			instance.addPermanentModifier(new AttributeModifier(
					DEV_MODIFIER_ID,
					neededAdd,
					AttributeModifier.Operation.ADD_VALUE
			));
		}

		clampHealthIfNeeded(player, holder);
	}

	public static void applyAttributeDelta(ServerPlayer player, ResourceLocation attributeId, double rawDelta) {
		if (!canUseDevMode(player) || attributeId == null || !Double.isFinite(rawDelta)) {
			return;
		}
		Optional<Holder.Reference<Attribute>> holderOpt = BuiltInRegistries.ATTRIBUTE.getHolder(attributeId);
		if (holderOpt.isEmpty()) {
			return;
		}
		Holder.Reference<Attribute> holder = holderOpt.get();
		AttributeInstance instance = player.getAttribute(holder);
		if (instance == null) {
			return;
		}

		double current = getEffectiveAttributeValue(instance);
		double targetRaw = holder.value().sanitizeValue(current + rawDelta);
		applyAttributeSet(player, attributeId, targetRaw);
	}

	/**
	 * Reads an AttributeInstance's effective value, falling back to base 1.0 for
	 * DynamicAttributes (e.g. extraspellattributes:evasion_chance) whose defaultValue is NaN.
	 */
	public static double getEffectiveAttributeValue(AttributeInstance instance) {
		if (instance == null) {
			return 0.0;
		}
		double value = instance.getValue();
		if (Double.isFinite(value)) {
			return value;
		}
		double base = 1.0;
		for (AttributeModifier mod : instance.getModifiers()) {
			if (mod.operation() == AttributeModifier.Operation.ADD_VALUE) {
				base += mod.amount();
			}
		}
		double result = base;
		for (AttributeModifier mod : instance.getModifiers()) {
			if (mod.operation() == AttributeModifier.Operation.ADD_MULTIPLIED_BASE) {
				result += base * mod.amount();
			}
		}
		for (AttributeModifier mod : instance.getModifiers()) {
			if (mod.operation() == AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL) {
				result *= (1.0 + mod.amount());
			}
		}
		return Double.isFinite(result) ? result : 1.0;
	}

	public static void resetAttribute(ServerPlayer player, ResourceLocation attributeId) {
		if (!canUseDevMode(player) || attributeId == null) {
			return;
		}
		Optional<Holder.Reference<Attribute>> holderOpt = BuiltInRegistries.ATTRIBUTE.getHolder(attributeId);
		if (holderOpt.isEmpty()) {
			return;
		}
		Holder.Reference<Attribute> holder = holderOpt.get();
		AttributeInstance instance = player.getAttribute(holder);
		if (instance != null && instance.getModifier(DEV_MODIFIER_ID) != null) {
			instance.removeModifier(DEV_MODIFIER_ID);
			clampHealthIfNeeded(player, holder);
		}
	}

	public static void resetAllAttributes(ServerPlayer player) {
		if (!canUseDevMode(player)) {
			return;
		}
		for (Holder.Reference<Attribute> holder : BuiltInRegistries.ATTRIBUTE.holders().toList()) {
			AttributeInstance instance = player.getAttribute(holder);
			if (instance != null && instance.getModifier(DEV_MODIFIER_ID) != null) {
				instance.removeModifier(DEV_MODIFIER_ID);
			}
		}
		if (player.getHealth() > player.getMaxHealth()) {
			player.setHealth(player.getMaxHealth());
		}
	}

	private static void clampHealthIfNeeded(ServerPlayer player, Holder.Reference<Attribute> holder) {
		if (holder.is(Attributes.MAX_HEALTH) && player.getHealth() > player.getMaxHealth()) {
			player.setHealth(player.getMaxHealth());
		}
	}
}
