"""Renders the logo's round: the 5.56x45mm round from the ammo sprites (art/sprites/source), rolled 45 degrees so its
tip points to the upper right, drawn at that angle by the sprite renderer (not a rotated sprite, which smears its
rim and shoulder). The light turns with it, so it's shaded like the inventory sprite. Writes art/logo/round_45.png,
which Badge.java puts on the badge. Run with Blender's Python from the repo root:

    blender -b --factory-startup --python-expr "import runpy; runpy.run_path('art/logo/round45.py', run_name='__main__')"
"""
import math, os, sys
sys.path.insert(0, 'art/sprites/source')
try:
    import PIL  # noqa: F401
except ImportError:
    sys.path.insert(0, 'art/sprites/source/pilshim')
from engine import View, Rx, Rz, render
from calibers import cartridge_set

SCALE = 2.0                                   # the sprites' 64px profile scale: 2.0 is the 128px sprites' size
view = Rz(math.radians(-45)) @ Rx(math.radians(24))   # the matched sprites' 24-degree camera, then the roll
obj = cartridge_set('556x45', True)(SCALE)['round']
im = render(obj, View(view, view), W=int(150 * SCALE), step=0.5 * SCALE, extent=62 * SCALE)
im = im.crop(im.getbbox())
im.save(os.path.join('art', 'logo', 'round_45.png'))
print('wrote art/logo/round_45.png', im.size)
