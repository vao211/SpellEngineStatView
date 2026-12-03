# Changelog

## [1.0.0-dev] - 2026-12-03

### Added
- **In-Inventory Stat Panel**: Toggleable with `Ctrl` or the Spell Book button, with Pin (`*`), Reset Position (`R`), Settings (`S`), and Dev Mode (`D`) header controls.
- **Categorized Stats & Filter Tabs**:
  - Split stats into `Basic`, `Mage`, `Archer`, `Rage`, `Witcher`, and `Custom` categories with matching filter tabs (`All`, `Basic`, `Mage`, `Archer`, `Class+`).
  - Auto-detection for `ranged_weapon:*` / `archers:*` and `witcher_rpg:*` / `witcher:*` attributes.
- **Dev Mode (`[D]`)**:
  - Server-synced live stat editing via `AttributeModifier` (`spellenginestatview:dev_override`).
  - Requires OP/Cheats + Creative Mode to enable; stays unlocked when switching to Survival.
  - Inline numeric editor with data-type validation & hints, `[-]` / `[+]` quick step buttons (`Shift` = 10x), per-stat `[R]` reset, and `Reset All`.
- **Customization & Settings (`[S]`)**:
  - Show/hide both **default built-in stats** (`hiddenBuiltInStats`) and **custom stats** (`customStats`) in-game.
  - UI Scale, Width/Height controls, draggable Spell Book toggle button, and `Reload JSON` (`config/spellenginestatview.json`).
- **Localization**: Added full `en_us.json` and `vi_vn.json` translations.

### Fixed
- Locked window resizing so it is only active when Edit/Settings mode (`[S]`) is open.
- Fixed `DynamicAttribute` (`NaN` base value, e.g. `extraspellattributes:evasion_chance`) handling so it displays and edits properly as `Percent (%)`.
- Disambiguated `extraspellattributes` labels (e.g. `Evasion Mult (Glance)`) from `spell_engine:evasion_chance`.
- Enabled resource-pack font glyph rendering for Witcher & Archer stats and removed duplicate entries from Custom Stats.
- Configured Modrinth Maven in `build.gradle` for CI/GitHub Actions builds.