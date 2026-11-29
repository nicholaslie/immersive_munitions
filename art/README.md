# art/

Source artwork and the scripts that generate it. Nothing in this folder is packaged into the mod. Textures the game uses live under `src/main/resources/assets/immersive_munitions/textures/`.

The ammo sprites and molds here are **unlabeled**. To update the mod after changing any of them, run this from the repo root:

```bat
java art/labels/Labels.java
```

It adds the caliber label to each sprite and mold and writes them into the mod and the bundled TaCZ icon pack. It also saves `art/labels/preview.png` so you can check the whole set at a glance.

| Folder | Contents |
|---|---|
| `logo.png` | Mod logo at 512x512, for CurseForge. Written by `logo/Badge.java` (`java art/logo/Badge.java`), along with the in-game 64x64 `src/main/resources/icon.png` |
| `logo/` | `Badge.java` and `frame_immersive_farming.png`, Immersive Farming's badge frame (MIT, see NOTICE.md) |
| `sprites/casings/` | `casing_<id>.png`: empty casing standing upright |
| `sprites/casings_sideways/` | `casing_<id>_side.png`: empty casing at a 3/4 angle (spent brass / ejection) |
| `sprites/rounds/` | `round_<id>.png`: loaded cartridge |
| `sprites/bullets/` | `bullet_<id>.png`: projectile on its own |
| `sprites/materials/` | Crafting materials (copper stick, ...) |
| `sprites/source/` | Python generator for all of the above. See `sprites/README.md` |
| `sprites/rounds/round_rpg_rocket.png` | RPG-7 round (a loaded PG-7V), made by `sprites/source/build_sets.py` with the other ammo |
| `molds/` | 64x64 Immersive Engineering casing molds, one per weapon category. See `molds/README.md` |
| `assembler/` | Ammunition Assembler model: `model.py` and `texture.py` (Blender, headless) and `AssemblerSheet.java`, which draws its texture sheet. See the comments at the top of each file |
| `labels/` | `Labels.java`: the 32x9 black caliber label, its 4x7 pixel font, the caliber list and category colors, and the tool that writes the labeled textures. `preview.png` shows every result. |
| `archive/` | Older art that is no longer used, kept for reference |

The generator scripts need Python 3 with `numpy` and `Pillow`. Run them from inside their own `source/` folder; they write to scratch folders there (`out64/`, `molds_out/`), which git ignores.
