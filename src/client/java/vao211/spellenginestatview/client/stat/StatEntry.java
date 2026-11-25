package vao211.spellenginestatview.client.stat;

import net.minecraft.network.chat.Component;

import java.util.List;

public record StatEntry(
		StatCategory category,
		StatIcon icon,
		int iconColor,
		Component label,
		String formattedValue,
		int valueColor,
		boolean highlighted,
		List<Component> tooltip,
		StatEditSpec editSpec
) {
	public StatEntry(
			StatCategory category,
			StatIcon icon,
			int iconColor,
			Component label,
			String formattedValue,
			int valueColor,
			boolean highlighted,
			List<Component> tooltip
	) {
		this(category, icon, iconColor, label, formattedValue, valueColor, highlighted, tooltip, null);
	}
}
