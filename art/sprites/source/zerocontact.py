"""Zero Contact's ammo variants: each one's projectile and loaded round, drawn on its caliber's matched set (same
profile, camera and frame as the plain caliber, so the variant projectile drops into the plain casing's mouth) with
the variant's real-world markings: a painted tip, a painted ring, a steel jacket, a hollow or soft point, a 12 gauge
hull colour and load, a 40mm warhead colour.

The variants are listed in src/main/resources/assets/immersive_munitions/zerocontact_variants.tsv (also read by the
mod, its datagen (ModRecipeProvider) and art/labels/Labels.java); its `look` column is parsed here.

    python zerocontact.py <out dir> [variant ...]

Writes <out>/bullets/bullet_<variant>.png, rounds/round_<variant>.png, seated/ (previews) and icons/{bullets,rounds}/.
The casing is the caliber's own (casing_<caliber>.png)."""
import math, os, sys
here = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, here)
try:
    import PIL  # noqa: F401
except ImportError:
    sys.path.insert(0, os.path.join(here, 'pilshim'))
from engine import Obj, make_set, make_icon
from calibers import CAL, WALL, kscale, case_pts, nose, grenade_set, shell_set

TSV = os.path.join(here, '..', '..', '..', 'src', 'main', 'resources', 'assets', 'immersive_munitions', 'zerocontact_variants.tsv')


def variants(path=TSV):
    """[(variant, caliber, label, kind, look)], look a dict: tip/band -> (ramp, fraction), others -> value or True."""
    out = []
    for line in open(path, encoding='utf-8'):
        line = line.rstrip('\n')
        if not line or line.startswith('#'):
            continue
        v, cal, label, kind, look = line.split('\t')[:5]
        d = {}
        for item in ([] if look == '-' else look.split(';')):
            k, _, val = item.partition('=')
            if k in ('tip', 'band'):
                ramp, f = val.split(':'); d[k] = (ramp, float(f))
            else:
                d[k] = val or True
        out.append((v, cal, label, kind, d))
    return out


def cartridge_variant(name, look, shank=True):
    """calibers.cartridge_set with the variant's markings. Zones are laid on the exposed nose (case mouth to tip):
    tip=(ramp, share) paints the top share of it, band=(ramp, t) a ring centred at t (0 the mouth, 1 the tip),
    jacket replaces the copper, softpoint shows a lead tip, hollow cuts the nose flat with a dark cavity."""
    s = CAL[name]; kx, ky = kscale(s)

    def b(scale):
        pts, Lc = case_pts(s, kx, ky); OAL = s['OAL'] * ky
        neck = pts[-1][1]
        R = min(s['bd'] * kx / 2, neck - WALL)
        nose_pts = nose(s['kind'], R, Lc + 0.02, OAL)
        top = OAL; wall = 0.0; floor = 0.0
        if look.get('hollow'):     # cut where the nose narrows to half the bullet's width: a flat top with a pit
            wide = look['hollow'] == 'wide'   # solid copper bullets: a big, deep cavity, the nose cut lower
            f = 0.72 if wide else 0.5
            cut = next(y for y, r in nose_pts if r <= f * R and y > Lc + 1)
            nose_pts = [p for p in nose_pts if p[0] < cut - 0.05] + [(cut, f * R)]
            top = cut; wall = (0.12 if wide else 0.2) * R
            floor = cut - max(1.6, (0.28 if wide else 0.12) * (cut - Lc))
        if look.get('softpoint'):  # blunt: the nose cut where it's 0.6 of the width, a rounded lead dome on top
            cut = next(y for y, r in nose_pts if r <= 0.6 * R and y > Lc + 1); rd = 0.6 * R; hd = 0.45 * rd
            nose_pts = [p for p in nose_pts if p[0] < cut - 0.05] + \
                [(cut + hd * math.sin(math.pi / 2 * i / 6), rd * math.cos(math.pi / 2 * i / 6) if i < 6 else 0.15 * rd) for i in range(7)]
            top = cut + hd
        L = top - Lc
        zones = [(Lc + 0.01, top + 1, look.get('jacket', 'copper'))]
        if 'band' in look:
            ramp, t = look['band']; w = max(1.3, 0.11 * L); c = Lc + t * L
            zones.append((c - w / 2, c + w / 2, ramp))
        if look.get('softpoint'):
            zones.append((top - 0.3 * L, top + 1, 'lead'))
        if 'tip' in look:
            ramp, f = look['tip']; edge = top - f * L
            if ramp.startswith('paint') or ramp in ('blue', 'violet'):   # a thin dark line where the paint meets the jacket, so the tip reads
                zones.append((edge - max(0.5, 0.04 * L), edge, 'steel'))
            zones.append((edge, top + 1, ramp))
        jacket = zones[0][2]
        sh = max(s['bl'] - (s['OAL'] - s['Lc']), 0) * ky if shank else 0.0

        def proj(base):
            body = [(base, R * 0.86), (base + 0.8, R)] if base < Lc - 0.5 else [(base, R)]
            return body + [p for p in nose_pts if p[0] > base + 0.8]

        def obj(p, z, d=0.0, **kw):
            o = Obj(p, z, wall=wall, floor=floor + d, scale=scale, center=OAL, **kw) if wall else \
                Obj(p, z, scale=scale, center=OAL, **kw)
            o.flutes = None          # a red tip isn't a fluted plastic hull
            return o
        rnd = obj(pts + [(Lc + 0.02, R)] + nose_pts, [(0, Lc, 'brass')] + zones)
        pz = [(0, Lc + 0.01, jacket)] + zones
        prj = obj(proj(Lc - sh), pz)
        seat = obj([(y + sh, r) for y, r in proj(Lc - sh)], [(a + sh, bb + sh, m) for a, bb, m in pz], d=sh)
        cas = Obj(pts, [(0, Lc, 'brass')], wall=neck - R, floor=2.4, scale=scale, center=OAL)
        return {'round': rnd, 'casing': cas, 'projectile': prj, 'seated': seat}
    return b


SHOT = {'slug': ('slug', 'lead'), 'darts': ('darts', 'grey'), 'db': ('petal', 'orange')}   # style, ramp of the load


def build(cal, look, shank=True):
    """build(scale) -> {part: Obj} and its camera, for one variant."""
    from build_sets import VIEW, VIEW_SHELL
    if cal == '12g':
        style, shot = SHOT[look['shot']]
        return shell_set(look.get('hull', 'red'), style, shot), VIEW_SHELL
    if cal == '40mm':
        g = grenade_set(shank, look.get('warhead', 'olive'))

        def b(scale):
            parts = g(scale)
            for o in parts.values():
                o.flutes = None
            return parts
        return b, VIEW
    return cartridge_variant(cal, look, shank), VIEW


if __name__ == '__main__':
    from build_sets import SIZE, ICON_TOP, FOLDERS
    args = [a for a in sys.argv[1:] if not a.startswith('--')]
    out = args[0] if args else 'out_zc'
    only = set(args[1:])
    for v, cal, label, kind, look in variants():
        if only and v not in only:
            continue
        b, view = build(cal, look)
        for part, im in make_set(b, view, size=SIZE).items():
            folder, prefix = FOLDERS[part]
            os.makedirs(os.path.join(out, folder), exist_ok=True)
            im.save(os.path.join(out, folder, prefix + (cal if part == 'casing' else v) + '.png'))
        for part in ('projectile', 'round'):
            folder, prefix = FOLDERS[part]
            os.makedirs(os.path.join(out, 'icons', folder), exist_ok=True)
            make_icon(lambda s, part=part: b(s)[part], view, size=SIZE, top=ICON_TOP).save(
                os.path.join(out, 'icons', folder, prefix + v + '.png'))
        print(v, end=' ', flush=True)
    print()
