package vao211.spellenginestatview.client.stat;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import vao211.spellenginestatview.dev.DevStatManager;

import java.util.Locale;

public record StatEditSpec(
		ResourceLocation attributeId,
		ValueType valueType,
		double currentRaw,
		double currentDisplay,
		double rawPerDisplayUnit,
		double step,
		boolean modified,
		double modifierAmount
) {
	public enum ValueType {
		INTEGER("gui.spellenginestatview.type.integer", "gui.spellenginestatview.type.integer.hint", "", false),
		DECIMAL("gui.spellenginestatview.type.decimal", "gui.spellenginestatview.type.decimal.hint", "", true),
		PERCENT("gui.spellenginestatview.type.percent", "gui.spellenginestatview.type.percent.hint", "%", true),
		SIGNED_PERCENT("gui.spellenginestatview.type.signed_percent", "gui.spellenginestatview.type.signed_percent.hint", "%", true),
		SPEED("gui.spellenginestatview.type.speed", "gui.spellenginestatview.type.speed.hint", "", true);

		private final String labelKey;
		private final String hintKey;
		private final String unit;
		private final boolean allowsDecimal;

		ValueType(String labelKey, String hintKey, String unit, boolean allowsDecimal) {
			this.labelKey = labelKey;
			this.hintKey = hintKey;
			this.unit = unit;
			this.allowsDecimal = allowsDecimal;
		}

		public String labelKey() {
			return labelKey;
		}

		public String hintKey() {
			return hintKey;
		}

		public String unit() {
			return unit;
		}

		public boolean allowsDecimal() {
			return allowsDecimal;
		}
	}

	public static StatEditSpec of(
			LocalPlayer player,
			Holder<Attribute> holder,
			ValueType valueType,
			double currentDisplay,
			double rawPerDisplayUnit,
			double step
	) {
		if (player == null || holder == null) {
			return null;
		}
		ResourceLocation attrId = holder.unwrapKey().map(k -> k.location()).orElse(null);
		if (attrId == null) {
			return null;
		}
		AttributeInstance instance = player.getAttribute(holder);
		if (instance == null) {
			return null;
		}
		AttributeModifier devMod = instance.getModifier(DevStatManager.DEV_MODIFIER_ID);
		boolean modified = devMod != null;
		double modAmt = devMod != null ? devMod.amount() : 0.0;
		return new StatEditSpec(
				attrId,
				valueType,
				DevStatManager.getEffectiveAttributeValue(instance),
				currentDisplay,
				rawPerDisplayUnit,
				step,
				modified,
				modAmt
		);
	}

	public double toTargetRaw(double typedDisplayValue) {
		double val = valueType == ValueType.INTEGER ? Math.round(typedDisplayValue) : typedDisplayValue;
		return currentRaw + (val - currentDisplay) * rawPerDisplayUnit;
	}

	public double stepToRawDelta(double direction, boolean fast) {
		double displayDelta = direction * step * (fast ? 10.0 : 1.0);
		return displayDelta * rawPerDisplayUnit;
	}

	public String formatForInput() {
		if (valueType == ValueType.INTEGER) {
			return Long.toString(Math.round(currentDisplay));
		}
		if (valueType == ValueType.SPEED) {
			return stripTrailingZeros(String.format(Locale.ROOT, "%.4f", currentDisplay));
		}
		return stripTrailingZeros(String.format(Locale.ROOT, "%.2f", currentDisplay));
	}

	public String formatStep(boolean fast) {
		double s = step * (fast ? 10.0 : 1.0);
		String num = valueType == ValueType.SPEED
				? stripTrailingZeros(String.format(Locale.ROOT, "%.3f", s))
				: stripTrailingZeros(String.format(Locale.ROOT, "%.2f", s));
		return num + valueType.unit();
	}

	public String formatModifierDisplay() {
		double displayDelta = Math.abs(rawPerDisplayUnit) > 1.0e-6
				? (modifierAmount / rawPerDisplayUnit)
				: modifierAmount;
		String prefix = displayDelta >= 0 ? "+" : "";
		String num = valueType == ValueType.SPEED
				? stripTrailingZeros(String.format(Locale.ROOT, "%.3f", displayDelta))
				: stripTrailingZeros(String.format(Locale.ROOT, "%.2f", displayDelta));
		return prefix + num + valueType.unit();
	}

	private static String stripTrailingZeros(String s) {
		if (!s.contains(".")) {
			return s;
		}
		int end = s.length();
		while (end > 0 && s.charAt(end - 1) == '0') {
			end--;
		}
		if (end > 0 && s.charAt(end - 1) == '.') {
			end--;
		}
		String result = s.substring(0, end);
		return result.equals("-0") ? "0" : result;
	}
}
