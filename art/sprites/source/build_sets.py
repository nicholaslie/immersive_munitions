"""Matched ammo sprites: for each caliber the casing, the projectile and the loaded round come from one profile, one
camera and one 128x128 frame (SIZE), so the casing and the projectile line up with the round pixel for pixel.

    python build_sets.py [out dir] [--no-shank] [id ...]

Writes <out>/casings, bullets, rounds and seated (the projectile resting in the case mouth, for previews).
Runs on plain numpy: without Pillow it uses the stand-in in pilshim/ (Blender's Python works, see README)."""
import os, sys
here = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, here)
try:
    import PIL  # noqa: F401
except ImportError:
    sys.path.insert(0, os.path.join(here, 'pilshim'))
from engine import make_set, make_icon, View, Rx
import math
from calibers import CAL, cartridge_set, grenade_set, shell_set, twenty_set, rpg_set, armorer_items, empty_fuel_canister

# one camera for every part: steep enough that a casing's open mouth reads, close to the old loaded-round angle
VIEW = View(Rx(math.radians(24)), Rx(math.radians(24)))
VIEW_SHELL = View(Rx(math.radians(30)), Rx(math.radians(30)))   # the 12 gauge's crimp needs a little more top

FOLDERS = {'casing': ('casings', 'casing_'), 'projectile': ('bullets', 'bullet_'), 'round': ('rounds', 'round_'),
           'seated': ('seated', 'seated_')}


def jobs(shank):
    for n in CAL:
        if n == '20mm':
            yield n, twenty_set(shank), VIEW     # drawn as a conventional 20x102 (calibers.twenty_set)
        else:
            yield n, cartridge_set(n, shank), VIEW
    yield '40mm', grenade_set(shank), VIEW
    yield '12g', shell_set('red'), VIEW_SHELL
    yield 'rpg_rocket', rpg_set(shank), VIEW   # booster tube = casing, rocket = projectile (calibers.rpg_set)


SIZE = 128   # sprite size in px
ICON_PARTS = ('casing', 'projectile', 'round')   # parts that also get a full-size inventory icon (in <out>/icons/)
ICON_TOP = 20   # icons stay below this row: the caliber label (64x18 on 128px art, Labels.java) plus a 2px gap


if __name__ == '__main__':
    args = [a for a in sys.argv[1:] if not a.startswith('--')]
    out = args[0] if args else 'out_sets'
    only = set(args[1:])
    shank = '--no-shank' not in sys.argv
    for n, build, view in jobs(shank):
        if only and n not in only:
            continue
        for part, im in make_set(build, view, size=SIZE).items():
            folder, prefix = FOLDERS[part]
            os.makedirs(os.path.join(out, folder), exist_ok=True)
            im.save(os.path.join(out, folder, prefix + n + '.png'))
        # inventory icons: the casing and the projectile on their own, filling the slot like a regular item
        for part in ICON_PARTS:
            folder, prefix = FOLDERS[part]
            os.makedirs(os.path.join(out, 'icons', folder), exist_ok=True)
            make_icon(lambda s, part=part: build(s)[part], view, size=SIZE, top=ICON_TOP).save(
                os.path.join(out, 'icons', folder, prefix + n + '.png'))
        print(n, end=' ', flush=True)
    # ammo with no casing or projectile (the Immersive Armorer's rod, capacitor cells and
    # chemical): just the round, filling the frame below the label (sprite and icon alike)
    for n, build in armorer_items().items():
        if only and n not in only:
            continue
        im = make_icon(build, VIEW, size=SIZE, top=ICON_TOP)
        for folder in ('rounds', os.path.join('icons', 'rounds')):
            os.makedirs(os.path.join(out, folder), exist_ok=True)
            im.save(os.path.join(out, folder, 'round_' + n + '.png'))
        print(n, end=' ', flush=True)
    # plain items (no caliber label): the empty fuel canister the Bottling Machine fills with the chemical. Centred
    # and filling the slot like a vanilla item (no label to clear)
    if not only or 'empty_fuel_canister' in only:
        os.makedirs(os.path.join(out, 'icons', 'items'), exist_ok=True)
        make_icon(empty_fuel_canister, VIEW, size=SIZE).save(os.path.join(out, 'icons', 'items', 'empty_fuel_canister.png'))
        print('empty_fuel_canister', end=' ', flush=True)
    print()
