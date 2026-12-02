> [!IMPORTANT]
> **AI notice: this mod is AI-generated.** Its code, art and text were made by [Claude Code](https://claude.com/claude-code), Anthropic's AI coding assistant, at my direction, from the first version on. The CurseForge page has always carried an AI notice too.
>
> **Made by AI (Claude Code):**
> - all of the Java code, the data generation and the build setup
> - all of the art: it's drawn by scripts Claude wrote (the ammo sprite renderer, the Ammunition Assembler's Blender model, the textures, GUIs, charts and logo)
> - the text: this README, the changelog, the Engineer's Manual pages and the code comments
>
> **Done by me:** the idea and what the mod should do, the design decisions (including picking each piece of art from previews), testing in game, building the Ammunition Assembler's structure in game, the screenshots, and the CurseForge page.
>
> **From other mods, credited in [NOTICE.md](NOTICE.md):** textures recoloured from Immersive Engineering and Immersive Geology, and the logo's frame from Immersive Farming.
>
> Commits before 2 December 2026 don't name Claude as a co-author, because I asked for that to be left out at the time. From then on, every commit made with Claude says so.

<p align="center"><img src="art/logo.png" alt="Immersive Munitions" width="160"></p>

# Immersive Munitions

An Immersive Engineering addon that makes TaCZ ammunition the IE way: casings pressed in the Metal Press, projectiles built on the Engineer's Workbench, and both loaded with gunpowder in the Ammunition Assembler, a multiblock with its own animated belt. Made to be played with the Immersive Armorer gun pack, with support for Zero Contact.

**Minecraft 1.21.1 (NeoForge)** and **1.20.1 (Forge)** · Current version: `0.7.2-beta` (see [CHANGELOG.md](CHANGELOG.md))

Click a heading to open it.

<details open>
<summary><h2>Features</h2></summary>

- **Ammunition Assembler**: casing + projectile + gunpowder = one round, for every TaCZ caliber.
- **Casings** from one brass ingot in the Metal Press with the caliber's mold; **projectiles** from copper plates and lead wire on the Pistol, Rifle and Heavy Projectiles blueprints. A press cycle and a workbench craft give the same number, so a line keeps pace.
- **No. 4 Turret Press**: a hand-operated turret press for the early game, no power needed. Four pulls of the lever make a round (size, powder, seat, crimp), at the same cost as the Assembler; a redstone pulse can work the lever, but you restock it by hand.
- **Zinc and brass**: zinc ore, a Sphalerite excavator vein, and brass ingots, plates and blocks. They step aside when Immersive Geology or Create provides them.
- **Blueprint Binder**: holds one of every blueprint, grouped by mod. Set it down, put it on a lectern, or carry it.
- **Gunsmith trades** reworked around the projectile blueprints.
- TaCZ's gun smith table ammo and IE's own guns are removed by default, so ammunition comes from the line.
- An optional resource pack that swaps TaCZ's ammo icons for this mod's art.
- An Engineer's Manual entry, and a config with an in-game screen.

</details>

<details>
<summary><h2>Recipes</h2></summary>

Every caliber's casing and projectile, by size class: casings from one ingot in the Metal Press, projectiles from the Engineer's Workbench, and how many each makes. One casing, one projectile and one gunpowder make a round in the Ammunition Assembler or the Turret Press.

![Casings and projectiles for TaCZ and Immersive Armorer calibers](art/charts/recipes_ammo.png)

</details>

<details>
<summary><h2>Mod support</h2></summary>

All of it turns on by itself when the other mod is installed, and can be turned off in the config.

### Immersive Armorer

Its cartridges are made on the same line (marked IA in the Recipes chart). Its special ammo comes from IE machines: steel rods, capacitor cells by wire voltage, and the chemical canister filled in the Bottling Machine (Immersive Petroleum's fuels work too).

### Zero Contact

Every ammunition variant gets its own projectile recipe and art, under one colour code for tips and rings. Zero Contact's own Workbench recipes for this ammo are removed.

![Zero Contact ammunition variants: projectile recipes](art/charts/recipes_zerocontact.png)

### Immersive Armorer with Zero Contact

Armorer guns switch to standard calibers where Zero Contact has a match, and the rest get Zero Contact stats.

</details>

<details>
<summary><h2>Building from source</h2></summary>

The primary branch is `1.21.1` (NeoForge 1.21.1, Java 21); `main` is the Forge 1.20.1 version (Java 17). Features land on `1.21.1` first and are carried to `main`. [DEVELOPMENT.md](DEVELOPMENT.md) covers carrying work between them, releasing, and picking the project back up after a break.

### 1.21.1 (this branch)

1. Install JDK 21.
2. Build from the repo root. IE, TaCZ and JEI come from their Maven repositories, so there is nothing to download by hand:
   ```bat
   gradlew.bat build
   ```
   The jar goes to `build/libs/immersive_munitions-1.21.1-<version>.jar`.
3. `gradlew.bat runClient` starts a dev client. Its worlds and configs go in `run-1.21.1/`, which git ignores.

### 1.20.1 (`main`)

Put the IE and TaCZ jars listed in [libs/README.md](libs/README.md) in `libs/`, then build the same way with a JDK 17 to 21. Keep Gradle on 8.x: ForgeGradle 6 doesn't run on Gradle 9. In VS Code, set `"java.import.gradle.java.home"` to a JDK 17 or 21 folder, since the Java extension's own Java 25 can't run Gradle 8.8.

</details>

<details>
<summary><h2>Regenerating data and art</h2></summary>

Run these from the repo root.

| Command | What it rebuilds |
|---|---|
| `gradlew.bat runData` | All the mod's data: recipes, tags, loot tables, worldgen and the zinc/brass models (NeoForge datagen, `datagen/`, into `src/generated/resources`) |
| `java art/charts/AmmoCharts.java` | The two recipe charts, from the generated recipes (after `runData` and a build) |
| `java art/labels/Labels.java` | Caliber labels on the ammo and mold textures, and the TaCZ icon pack |
| `java art/materials/Materials.java` | Zinc and brass textures |
| `java art/gui/AssemblerGui.java`, `java art/gui/BookGui.java` | The Ammunition Assembler's and Blueprint Binder's screens |
| `java art/blueprint_book/BookArt.java` | The Blueprint Binder's textures |
| `java art/reloading_press/PressArt.java`, `java art/gui/PressGui.java` | The Turret Press's textures and models, and its screen |

Generated data is committed; edit the providers in `datagen/`, not the JSON. See [art/README.md](art/README.md) for the art sources.

</details>

<details>
<summary><h2>Permission to continue this mod</h2></summary>

You don't need to ask before taking this mod further. Anyone may fork, update, port to other Minecraft or mod loader versions, rework, rebalance or republish Immersive Munitions, in whole or in part, on GitHub, CurseForge, Modrinth or anywhere else.

The license's conditions still apply: what you publish stays GPL-3.0-or-later with its source available, and keeps the credits in [NOTICE.md](NOTICE.md). Material from other mods listed there stays under its own license, which this permission can't change.

</details>

<details>
<summary><h2>Credits and license</h2></summary>

The mod's code and original art are licensed GPL-3.0-or-later; see [LICENSE](LICENSE). Some material comes from other mods: creative-tab code adapted from TaCZ (GPLv3), textures recolored from Immersive Engineering (Blu's License of Common Sense) and Immersive Geology (LGPL), and the logo's frame from Immersive Farming (MIT). [NOTICE.md](NOTICE.md) covers the details. The recipe charts show a few Minecraft and Immersive Engineering item icons.

</details>
