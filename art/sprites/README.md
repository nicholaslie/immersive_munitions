# Ammo art, 128x128

Every caliber has a matched set: the casing, the projectile and the loaded round are cut from one profile and drawn
with one camera, scale and frame, so they line up pixel for pixel. All are 128x128 RGBA, hard-edged (alpha 0 or
255), and drawn from a small set of 8-tone ramps.

| Folder | File | What it is |
|---|---|---|
| `casings/` | `casing_<id>.png` | Empty casing, open mouth showing. Its mouth is exactly the projectile's width inside a rim. |
| `bullets/` | `bullet_<id>.png` | The projectile, including the part that sits inside the case, where it sits in the round |
| `rounds/` | `round_<id>.png` | Loaded round |
| `icons/<folder>/` | same names | Inventory icons: the same object drawn on its own, filling the slot like a regular item |

The matched sprites are what items look like in the world, and what the Ammunition Assembler draws on its belt: the
projectile rests in the casing's shaded mouth, then the press pushes it down into the round. The icons are only
used in inventories (with the caliber label) and as TaCZ's ammo icons in the bundled icon pack.

`rpg_rocket` is the RPG-7 round, a loaded PG-7V, made as a matched set like the cartridges (`calibers.rpg_set`,
radii drawn 1.8x true so it reads in a slot): its casing is the khaki paper booster tube with the fins folded along
it, open at the top with a bore exactly the rocket's nozzle; its projectile is the rocket (nozzle, grey motor, brass
band, olive warhead, fuze); the round is the two together. The Ammunition Assembler puts them together.

`icons/items/` holds plain items with no caliber label: `empty_fuel_canister.png`, the chemical's canister without
its fuel band (Labels.java gives it a texture and model of its own).

The Immersive Armorer's other ammo is made the same way (`calibers.armorer_items`), in an industrial IE style, its
sprite and icon the same image: `round_cut_steel_rod.png` (a steel bar with chamfered cut ends), the three capacitor
cells (aluminium cans with two coloured bands, red burst, blue stream, orange high power, between copper caps, with a
brass terminal) and `round_chemical.png` (an aluminium canister with a brown fuel band and a dark screw cap).

## Calibers

The 25 TaCZ cartridges plus the Immersive Armorer's three (`454_casul`, `ap_ammo`, `20mm`). Real dimensions are in
`source/calibers.py` (`CAL`). Sizes across calibers are compressed to fit the frame: order and proportions are
right, absolute ratios are not. Special cases:

- `12g`: red plastic hull with a brass head; the round has an 8-fold crimp. Its projectile is a white shot cup with
  four slits, full of lead buckshot (IE's lead colours), exactly the hull's inner width.
- `40mm`: aluminium case, olive grenade with a copper driving band.
- `20mm`: drawn as a conventional 20x102 cannon round (long bottlenecked brass case, olive HE shell with a copper
  driving band and a yellow ring), true proportions.
- `ap_ammo` and `50bmg`: a dark painted tip.

## Caliber label

The sprites here have **no label**. `art/labels/Labels.java` adds the caliber label (a black bar with the caliber in
a category color: 32x9 on 64px art, 64x18 on 128px art) to the icons when it writes the mod textures.

## Source

`source/build_sets.py` generates everything (a ray-marched surface of revolution, posterized to the ramps):

    python source/build_sets.py <out dir> [id ...]

It needs numpy; Pillow is optional (without it, `source/pilshim/` stands in). No standalone Python here: run it with
Blender's, e.g. from the repo root

    blender -b --factory-startup --python-expr "import sys,runpy; sys.argv=['build_sets.py','<out>']; runpy.run_path('art/sprites/source/build_sets.py', run_name='__main__')"

Copy `casings/`, `bullets/`, `rounds/` and `icons/` from the output here (not `seated/`, which is a preview of the
projectile resting in the mouth), then run `java art/labels/Labels.java` from the repo root to update the mod.
Edit `calibers.py` to change a shape, `engine.py` for lighting and ramps. `build.py` is the old 64px generator, kept
for reference.

## Origin

The sprites are original: built from real cartridge dimensions, not from TaCZ or Immersive Armorer textures. The lead
ramp is sampled from Immersive Engineering's lead nugget and ingot.
