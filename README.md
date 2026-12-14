# Hoplite Database

An unofficial client-side Fabric reference for Hoplite. Press **H** in game and search by legendary name, archived description or ingredient. Use the arrows to browse and hover over items for Minecraft tooltips.

## Install

Use Minecraft Java 1.21.11, Java 21, Fabric Loader 0.19.5 or later and [Fabric API](https://modrinth.com/mod/fabric-api) for 1.21.11. Put the [release JAR](https://github.com/Pulsar-Programmer/HopliteDatabase/releases/tag/v0.1.0) and Fabric API in your mods folder. Accept Hoplite's server resource pack for custom visuals. You can rebind H in Controls.

## What is included

This early build has 56 searchable names including historical entries, with 13 archived crafting grids and short descriptions. The remaining entries need in-game data. Recipes were transcribed from [Hoplite's published diagrams](https://www.hoplite.gg/recipes/recipe-midas.png). Similar-looking ingredients and server-specific variants can be ambiguous. Check the live menu before crafting. The name index draws on [LegendWatch](https://github.com/0utsights/LegendWatch).

## Collect live entries

On hoplite.gg or its subdomains, open the server recipe browser and view a recipe for at least half a second. The mod looks for chest menus with English crafting, legendary or recipe titles or a known item name. It records matching item stacks and saves the top menu when a single known legendary is recognized. This heuristic can miss decorated names or save the wrong page.

**Shift + H** while hovering over the result in a Hoplite chest menu manually captures that menu under the result's display name, even for an unknown legendary. Hover the saved result to read the lore provided by the server. Server model components are preserved. The active resource pack supplies the models. No pack files are bundled. Items may look different when disconnected.

Snapshots include all top menu slots and their item metadata. Keep the cache private. Delete `config/hoplite-database.json` with Minecraft closed to reset. The mod sends no commands or automated clicks. Live menu recognition and rendering still need testing on Hoplite.

## Build

Run `./gradlew build` with JDK 21 available. The remapped JAR is in `build/libs`.
