package vao211.spellenginestatview.client.stat;

public enum StatCategory {
	COMBAT("stat.spellenginestatview.section.combat", 0xFFE6B85C),
	SPELL_ENGINE("stat.spellenginestatview.section.spell_engine", 0xFFC58AF9),
	SPELL_POWER("stat.spellenginestatview.section.spell_power", 0xFF66D9EF),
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
		try {
			return StatCategory.valueOf(name.trim().toUpperCase());
		} catch (IllegalArgumentException ignored) {
			return CUSTOM;
		}
	}
}
