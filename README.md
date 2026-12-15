# Hoplite Database

An unofficial client-side Fabric guide for Minecraft Java 1.21.11. Install [Fabric API](https://modrinth.com/mod/fabric-api) and the [0.2.0 JAR](https://github.com/Pulsar-Programmer/HopliteDatabase/releases/tag/v0.2.0) in your mods folder with Fabric Loader 0.19.5 or later and Java 21. Remove the old 0.1.0 JAR, which has a startup bug.

## Browse

Press **H** in a world. Choose **Legendaries** or **Custom Crafts**, switch between Grid and List, and search by name, effect or ingredient. Try “Midas”, “smelters” or “raw iron”. Click an entry to open it. Escape or Back returns to your search.

- **Overview** includes available mechanics, planning tips and historical craft limits. The guide spans different rotations, older names and removed crafts. Some entries have only brief notes.
- **Recipe** shows a historical crafting diagram when available. Hover each slot for its ingredient. If you saved a live menu, switch between it and the archive.
- **Server lore** displays the tooltip from a captured item. Without a capture, catalogue icons are vanilla reference items. Custom models require the active Hoplite pack and a server item with model data.
- **Watch gameplay** opens a linked video. **Find rush guides** and **Find gameplay** open item-specific YouTube searches. Minecraft asks before opening a link.

The catalogue has 60 legendary names, 23 custom crafts, 31 archived recipes and seven direct video links. It is incomplete. Recipes, limits, balance and availability may differ from live games.

## Capture

On hoplite.gg or its subdomains, view a chest-style recipe for at least half a second. The mod looks for English recipe, craft or legendary menu titles or a known item name. A single recognized item can trigger a full top-menu snapshot. Matching can miss decorated names or mistake an ingredient for the output.

Hover the result and press **Shift + H** to capture the menu manually. Unknown names go into Custom Crafts. Snapshots include all top menu slots and their metadata. Keep the cache private. Delete `config/hoplite-database.json` with Minecraft closed to reset. No pack files are bundled. The mod sends no commands or automated clicks. Live capture and model rendering remain unverified.

## Sources

The historical grids were transcribed from Hoplite's diagrams, including [Midas Sword](https://www.hoplite.gg/recipes/recipe-midas.png) and [Smelter's Pickaxe](https://www.hoplite.gg/recipes/recipe-smelters-pickaxe.png). Similar-looking ingredients can be ambiguous. The name index draws on [LegendWatch](https://github.com/0utsights/LegendWatch). Mechanics and changes draw on Hoplite's [2023 notes](https://www.hoplite.gg/news/patchnotes1.0.0), [November 2024](https://www.hoplite.gg/news/patch-notes-nov-16th-2024), [November 2025](https://www.hoplite.gg/news/patch-notes-nov-29th-2025), [May 2026](https://www.hoplite.gg/news/patch-notes-may-22nd-2026) and [OG update](https://www.hoplite.gg/news/og-hoplite-battle-royale-update).

## Build

Run `./gradlew build` with JDK 21 available. This checks catalogue references, categories and grid sizes before producing the remapped JAR in `build/libs`.
