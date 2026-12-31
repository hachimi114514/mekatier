# Mekanism Recipe Tier (mekatier)

[中文](README.md) | English

An add-on mod for **Minecraft 1.21.1 / NeoForge** targeting **Mekanism 10.7.x**: it lets modpack authors optionally declare the **minimum machine tier** required by a Mekanism recipe, and provides JEI tier labels plus "Pressure Upgrades" so machines of different tiers can take on different recipes.

## Features

- **Recipe tiers**: Any Mekanism recipe (JSON / datapack / KubeJS / add-ons) can optionally declare its minimum required factory tier. Leave it out and the recipe behaves like vanilla Mekanism (or defaults to the Steam tier when Mekanism Steam Era is installed).
- **Tier filtering**: Machines skip recipes above their tier and keep searching for a usable one, so plain machines and each factory tier only run what they should.
- **JEI tier labels**: Shows the required tier in the bottom-left corner of Mekanism (and compatible add-on) recipe pages in JEI, with a tooltip on hover.
- **Pressure Upgrades**: Install the matching pressure upgrade into a factory (or a Steam Era steam machine) to run recipes one tier higher, with configurable processing speed and energy (or steam) multipliers; per-tier values can be overridden by a datapack.
- **Tier system**: Vanilla Basic / Advanced / Elite / Ultimate, plus two separate add-on tier families that do not mix: Mekanism Extras (Absolute family) and Evolved Mekanism (Overclocked family). Supports auto-upgrade and explicit allowed-tier lists.

## Highlights

- **Highly configurable**: Pressure upgrade registration toggles, fine-grained / legacy mode, default speed and energy (steam) multipliers, per-machine install limit and max tier jump all live in `mekatier-startup.toml`; supports in-game editing via Configured / Another Config Manager.
- **Data-driven**: Recipe tiers are just optional fields in recipe JSON; pressure upgrade multipliers, tier jumps and install limits can be overridden per tier with the datapack file `mekatier/pressure_upgrades.json`, applied on `/reload` and synced to clients automatically.
- **Optional dependencies, plug and play**: The only hard dependency is Mekanism; when KubeJS, JEI, Jade, Configured or add-on mods are absent, the corresponding features are simply hidden and the mod keeps working.
- **Broad compatibility**: Covers every Mekanism machine with a recipe cache and all factories, and is compatible with add-ons such as Mekanism Extras, Evolved Mekanism, Evolved Mekanism Extras, More Machine (MekMM) and Mekanism Sun.
- **Non-invasive to vanilla and existing packs**: Recipes without `requiredTier` behave exactly as before; an invalid tier value only logs a warning instead of breaking recipe or world loading.
- **Multiplayer friendly**: Recipe tier tables and pressure upgrade data are synced from server to client, so JEI labels and tooltips are correct in multiplayer too.
- **Lightweight and efficient**: Tiers are cached by recipe ID and machine recipe lookups only do bitmask checks; when there is no machine context (e.g. browsing recipes in JEI) everything is allowed with no extra overhead.

## Requirements

- **Required**: Minecraft 1.21.1, NeoForge 21.1.x, Mekanism 10.7.x.
- **Optional**:
  - **KubeJS + KubeJS Mekanism (+ KubeJS Mekanism Extends)**: KubeJS scripting support.
  - **JEI**: Tier labels on recipe pages.
  - **Jade + MekaJadeUpgrades**: Pressure upgrade icons in Jade tooltips.
  - **Configured / Another Config Manager**: In-game config screens (NeoForge's built-in config screen is used otherwise).
  - **Mekanism Extras / Evolved Mekanism / Evolved Mekanism Extras / More Machine (MekMM) / Mekanism Sun**: Extra tiers, factories and recipe type compatibility.

## Integrations

- **Mekanism Steam Era**: When loaded, adds the Steam recipe tier. Recipes without a tier default to the **Steam** tier (runnable by every machine, including bare steam machines); the former "None" tier is displayed as **Normal**.
- **Mekanism Extras, Evolved Mekanism, Evolved Mekanism Extras, More Machine (MekMM), Mekanism Sun**: Their additional factory tiers and recipe types are supported automatically.
- **KubeJS**: Recipe builders gain the chainable methods `.requiredTier(...)` / `.autoUpgrade(...)` / `.allowedTiers(...)`.
- **JEI**: Displays the required tier for every recipe.

## Installation & Building

- Drop the jar into `mods/`; Mekanism 10.7.x is required. In multiplayer, clients and servers must use the same config (including pressure upgrade registration), or clients may fail to join.
- Building from source: put the compile-time dependency jars (Mekanism, KubeJS/Rhino, JEI, Jade) into `libs/` and run `./gradlew build`; the jar is produced in `build/libs/`.

## 📖 Documentation

For detailed recipe JSON fields, the full tier table, the KubeJS API, JEI display, pressure upgrades and datapack overrides, config options and FAQ, see the **[GitHub Wiki](https://github.com/hachimi114514/mekatier/wiki)** (currently in Chinese). The Wiki Markdown sources are also kept in the [`wiki/`](wiki) directory of this repository.

## ⚠️ Open Source & AI-Generated Content Notice

- **License**: This project is open-sourced under the [MIT License](LICENSE).
- **Code**: **All code was generated entirely by artificial intelligence (AI)** and has not undergone a systematic professional code audit.
- **Textures**: **Textures were hand-drawn by a human + modified by AI** (including item textures and preview images).
- **Testing**: **Only preliminary manual testing has been performed.** No guarantee is made against bugs, compatibility issues or balance problems; back up your modpack/saves before use, and use at your own risk.
- Issues / PRs are welcome, but please understand that neither the author nor the code-generation tools accept liability for consequences of use.
