package vao211.spellenginestatview.client.stat;

public enum StatCategory {
	BASIC("stat.spellenginestatview.section.basic", 0xFFE6B85C),
	MAGE("stat.spellenginestatview.section.mage", 0xFFC58AF9),
	ARCHER("stat.spellenginestatview.section.archer", 0xFF7CE87C),
	RAGE("stat.spellenginestatview.section.rage", 0xFFFF5555),
	WITCHER("stat.spellenginestatview.section.witcher", 0xFFD4AF37),
	CUSTOM("stat.spellenginestatview.section.custom", 0xFF80E27E);

	private final String translationKey;
	private final int headerColor;

	StatCategory(String translationKey, int headerColor) {
		this.translationKey = translationKey;
		this.headerColor = headerColor;
	}

	public String translationKey() {
		return translationKey;
	}

	public int headerColor() {
		return headerColor;
	}

	public static StatCategory fromConfig(String name) {
		if (name == null || name.isBlank()) {
			return CUSTOM;
		}
		String upper = name.trim().toUpperCase();
		return switch (upper) {
			case "COMBAT" -> BASIC;
			case "SPELL_ENGINE", "SPELL_POWER" -> MAGE;
			default -> {
				try {
					yield StatCategory.valueOf(upper);
				} catch (IllegalArgumentException ignored) {
					yield CUSTOM;
				}
			}
		};
	}
}
