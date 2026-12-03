# Spell Engine Stat View

A clean, customizable **in-inventory character stats panel** for **Minecraft 1.21.1 (Fabric)**, built for **Spell Engine**, **Spell Power**, **Critical Strike**, and RPG modpacks.

---

## Features

- **In-Inventory Stat Panel**
  - Press **`Ctrl`** (configurable in Keybinds) or click the **Spell Book button** inside your Inventory / Creative Inventory to toggle the panel.
  - **Pin (`*`)** the panel to keep it open automatically whenever you open your inventory.
  - **Filter Tabs**: `All` | `Basic` | `Mage` | `Archer` | `Class+` (Rage, Witcher, Custom).
  - **Smooth Scrolling**: Mouse wheel scrolling and draggable scrollbar.

- **Comprehensive RPG & Vanilla Stat Categories**
  - **Basic Stats**: Max Health, Armor, Armor Toughness, Attack Damage, Attack Speed, Movement Speed, Physical Crit Rate & Crit Damage, Evasion Chance (`spell_engine:evasion_chance`), Healing Taken, Damage Taken.
  - **Mage & Spell Power**: Spell Crit Chance, Spell Crit Damage, Spell Haste, Spell Resistance, Generic Spell Bonus, and all Spell Power schools (Frost, Fire, Arcane, Air, Earth, Water, Healing, Soul, Lightning, Nature, etc.).
  - **Archer & Ranged**: Auto-detects `ranged_weapon:*` / `archers:*` attributes (Ranged Damage, Draw Speed, Arrow Velocity, Pull Time).
  - **Berserker & Rage**: Rage Power (`more_rpg_classes` / `mrpg_lib` / `berserker_rpg`).
  - **Witcher**: Auto-detects `witcher_rpg:*` / `witcher:*` attributes (Sign Intensity, Adrenaline, Toxicity) with native resource-pack glyph support.
  - **Custom Stats**: Add or remove any registered attribute via the in-game picker or `config/spellenginestatview.json`.

- **Edit & Layout Mode (`[S]`)**
  - Drag the panel header to reposition, or drag the bottom-right corner/edges to **resize**.
  - Adjust **UI Scale**, **Width**, and **Height**.
  - Drag the **Spell Book toggle button** anywhere on the screen.
  - **Show / Hide** both **default built-in stats** and **extra/custom stats**, and cycle number display formats (`AUTO`, `NUM`, `%100`, `x100%`, `%0-1`, `%+1`).

- **Dev Mode (`[D]`) — Live Stat Testing**
  - Requires **Cheats (OP level 2+)** and **Creative Mode** to activate (remains unlocked if you switch to Survival for combat testing).
  - Edit stats directly on the server using `[-]` / `[+]` (hold `Shift` for 10x step) or click any value to type an exact number with clear data-type hints (`Integer`, `Decimal`, `Percent %`, `Speed`).
  - **Reset (`R`)** individual stats or **Reset All** back to their original values without affecting equipment or potions.

- **Localization**
  - Full **English (`en_us`)** and **Vietnamese (`vi_vn`)** support.

---

## Requirements

- **Minecraft**: `1.21.1`
- **Mod Loader**: Fabric Loader `>= 0.16.3`
- **Dependencies**: Fabric API, Java 21
- **Optional / Supported Mods**: Spell Engine, Spell Power, Critical Strike, Extra RPG Attributes, More RPG Classes, Archers / Ranged Weapon, Witcher RPG