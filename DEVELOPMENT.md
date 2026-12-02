# Picking the project back up

Everything needed to resume work on Immersive Munitions after a break: where things stand, how the two branches are kept in step, how a release goes out, and the design rules agreed so far. [README.md](README.md) covers building and the generator scripts; [CHANGELOG.md](CHANGELOG.md) has what changed in each version.

## Where things stand (2026-12-01)

- **Released:** `0.7.2-beta` on CurseForge, for 1.21.1 (NeoForge) and 1.20.1 (Forge). Tags `v0.7.2-beta` (main) and `v0.7.2-beta-1.21.1`. 0.7.1 made casings by hand (Engineer's Hammer + mold) and from the Gunsmith, so rounds need no power. Its main feature is the No. 4 Turret Press (`press/`, art in `art/reloading_press/`; ids keep `reloading_press`), with the Blueprint Binder (it also goes on a lectern).
- **Next:** 0.8.0, Zero Contact armour (roadmap below). Bug fixes from testers go out as 0.7.x.

## Roadmap

| Version | Focus |
|---|---|
| 0.7.0 | **Turret Press** (main feature; hand-loading moves there, off the crafting table), Blueprint Binder, config, production balance |
| 0.8.0 | Zero Contact armour: IE recipes for its plates, carriers and helmets (made at Zero Contact's own Workbench today) |
| 0.9.0 | Attachment recipes: TaCZ's and the Immersive Armorer's |
| 0.10.0 | Gun recipes, and the Weapon Station. The biggest job, kept for last |
| 1.0.0 | Full release, balance tuned from tester feedback |

Bug fixes from testers go out as patch releases (0.7.1 …) whenever needed. Recipe changes that replace another mod's recipes (attachments, guns) go behind a config switch, like the existing ones.

## Branches

- **`1.21.1`** is the primary branch (NeoForge 21.1, ModDevGradle, Java 21). New work lands here first. IE, TaCZ and JEI come from Maven; nothing to download.
- **`main`** is Forge 1.20.1 (ForgeGradle 6, Java 17). It needs the IE and TaCZ jars in `libs/` ([libs/README.md](libs/README.md)). Keep Gradle on 8.x there.
- Both share the feature version (`mod_version` in `gradle.properties`). The 1.21.1 jar is named `immersive_munitions-1.21.1-<version>.jar`; main's builds as `immersive_munitions-<version>.jar`, renamed `immersive_munitions-1.20.1-<version>.jar` when handed out.
- Dev worlds: `run-1.21.1/` (1.21.1) and `run/` (1.20.1), both ignored by git.

### Carrying work from 1.21.1 to main

1. Commit the work on `1.21.1`.
2. Make a worktree of main next to the repo, with the dependency jars: `git worktree add ../im-main-wt main`, then copy `libs/*.jar` into `../im-main-wt/libs/`.
3. In the worktree: `git cherry-pick --no-commit <commit>`.
4. **Data:** both branches generate their data with datagen (`datagen/`, `gradlew runData`, into `src/generated/resources`), so carry over the provider changes and run `gradlew runData` on main; drop any generated JSON the cherry-pick brought in. The providers are the same shape on both; main's `ModRecipeProvider` goes through vanilla's and IE's recipe builders instead of recipe objects, and uses `forge:` tags (`forge:gunpowder`, `forge:glass`, `minecraft:paper` itself). Values that differ on purpose: the Sphalerite vein, weighted like IE's galena in each version (15 on main, 20 on 1.21.1), by dimension on main and biome tag on 1.21.1. `git diff` should show only the changes being carried over.
5. **Java:** the usual differences: `DeferredHolder` → `RegistryObject`, data components → item NBT, `player.openMenu(provider, buf -> …)` → `NetworkHooks.openScreen`, `IMenuTypeExtension` → `IForgeMenuType`, `ModConfigSpec` → `ForgeConfigSpec` (no `gameRestart()`), `RecipeHolder` → the recipe itself (`getId()`), `ResourceLocation.fromNamespaceAndPath` → `new ResourceLocation`, `mouseScrolled` takes one delta, `useWithoutItem` → `use`. Item model loaders are `forge:` instead of `neoforge:`. Main has no in-game config screen (Configured provides one).
6. **Access transformers** on main use SRG names (`f_40220_`, not `x`). Look a field up in `~/.gradle/caches/forge_gradle/.../client_mappings.txt` (official → obfuscated) and then `mcp_config-1.20.1-obf_to_srg.tsrg` (obfuscated → SRG).
7. The worktree checks files out with CRLF (`core.autocrlf=true`); convert edited files to LF (`sed -i 's/\r$//'`) before patching them with scripts. Git stores LF either way.
8. `gradlew.bat build`, commit, push, then `git worktree remove ../im-main-wt`.

## Releasing

1. Test both jars in a real instance (the test instance with Immersive Armorer and Zero Contact: `F:/CurseForge/Instances/IE testing instance`).
2. Raise `mod_version` on both branches: new features (Added in the Unreleased section) mean a MINOR bump (`0.8.0-beta`), only Changed or Fixed mean PATCH (`0.7.2-beta`).
3. In `CHANGELOG.md`, rename `## Unreleased` to `## <version> (<date>)` and start a new empty Unreleased section.
4. Build both, commit "Release <version> …", tag (`v<version>` on main, `v<version>-1.21.1` on 1.21.1), push both branches and the tags.
5. Jars for testing and upload go in `Desktop/Immersive Munitions/Immersive Munitions <version> jars/`, both Minecraft versions together.
6. Upload to CurseForge with the changelog section; the description and gallery images (including `art/charts/`) live there.

Log every change under `## Unreleased` as it's made; that list decides the next version number.

## Generated files

Most data and art is generated; edit the generator, not its output. The full list of commands is in the README. The important ones:

- **Data: `gradlew runData`** (NeoForge datagen, Forge's on main, `src/main/java/dev/immersive_munitions/datagen/`) writes every recipe, tag, loot table, loot modifier, the worldgen and the zinc/brass block and item models into `src/generated/resources/`, which is committed and packaged with `src/main/resources/`. Never edit the generated JSON; change the providers and rerun. A wrong item id or malformed recipe fails the run; a misspelled tag doesn't (any tag name is valid), so check those in JEI. Still written by hand: the lang file, the ore overlay models, the multiblock structure, and the ammo item models (from Labels.java).
- `datagen/ModRecipeProvider`: every casing, mold, projectile and blueprint recipe. Yields and costs are in `SIZES` (casings per ingot = projectiles per craft: pistol 16, magnum 12, rifle 8, heavy 4). Projectiles are split over 10 blueprints, each kept to 11 recipes or fewer: IE's workbench crashes the client past 12.
- `java art/labels/Labels.java`: writes every labelled texture into the mod and the bundled TaCZ icon pack. Never hand-edit labelled textures under `src/`.
- `java art/charts/AmmoCharts.java`: the README and gallery charts, from the generated recipes; rerun after `runData` when yields or costs change.
- `java art/reloading_press/PressArt.java`: the Turret Press's textures and models (one model per moving part; positions shared with `client/ReloadingPressRenderer`). `java art/gui/PressGui.java`: its screen, from the Assembler's.
- Zero Contact variants are all driven by `src/main/resources/assets/immersive_munitions/zerocontact_variants.tsv`; the mod, its datagen, the sprite scripts and Labels.java read it.
- Sprites: `art/sprites/` (see its README), generated with Blender's Python.

## Design rules agreed so far

- **The mod's aim:** the bridge between IE and TaCZ, meant to be played with the Immersive Armorer gun pack. Every integration is optional and on by default when the other mod is installed, with a config switch to turn it off.
- **Standard ammunition first:** where another pack's ammo has a standard TaCZ equivalent, use the standard one (so Zero Contact's variants fit); keep a pack's own ammo only where there's none, with Zero Contact-compatible stats.
- **One colour code for every nation** ("same factory, no bureaucracy"): tip = core (green steel tip, black steel core, blue hardened rod, violet carbide, orange incendiary), ring = function (red tracer, white subsonic). Default rounds carry no paint, except AP Ammo's black tip and the 20mm ring.
- **Production balance:** a casing always costs one ingot; a press cycle and a workbench craft give the same number, so one press keeps pace with one workbench.
- **Art:** ammo sprites are 128x128 matched sets (casing, projectile and round from one profile); the projectile fits the case mouth. Labels show only in inventories. Art changes are previewed before they're applied.
- **Blueprint Binder:** a thick leather ledger: brass caps on the outer corners, a dark spine with raised brass bands and a riveted title plate, an exploded 5.56 blueprint set into the cover, detailed pages (Metal Press left, Ammunition Assembler right) curving into the spine; textures by `art/blueprint_book/BookArt.java`, models by hand. Its screen is a drafting table: vellum with a faint grid, standard slots, empty slots greyed in a dashed outline (`art/gui/BookGui.java` draws the vellum).

## Licences to respect

- The mod is GPL-3.0-or-later; TaCZ's code (GPLv3) may be adapted with credit in [NOTICE.md](NOTICE.md).
- **Never copy or trace** TaCZ's assets (CC BY-NC-ND 4.0), Zero Contact's assets (All Rights Reserved) or the Immersive Armorer pack (CC BY-NC-ND 4.0); never ship edited copies of its files. Draw our own art.
- IE textures may be recoloured for addons, with credit; Immersive Geology's are LGPL. Only Immersive Farming's badge frame (MIT) may be used for the logo; the other Immersive mods reserve theirs.
- Never ship vanilla textures (the zinc ores are an overlay on Minecraft's own stone).
- Keep NOTICE.md current when any of this changes.

## Gotchas

- Singleplayer pauses when the game window loses focus (F3+P toggles it), so machines look frozen while you're in the editor.
- VS Code's Java extension must import Gradle with a JDK 17–21 (`java.import.gradle.java.home` in user settings), not its bundled Java 25.
- Don't let VS Code upgrade the Gradle wrapper to 9 on main: ForgeGradle 6 doesn't run on it.
- Local copies of other mods' source for reference go in `reference/` (ignored by git). Read them for APIs; never copy them into `src/`.
