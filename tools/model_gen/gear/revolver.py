"""The revolvers (revolver_1 .. revolver_N): shape, paint and files. One entry in TIERS is one tier.

    python3 tools/model_gen/gear/revolver.py                 writes every tier (textures, item models, meshes)
    python3 tools/model_gen/gear/revolver.py --look DIR      pictures only

The gun points north (-z), y is up, x = 0 is its middle, the bore is at y = 0. Parts that move in the hand (client/revolver/RevolverMotion):
crane (swings the drum out to the left), drum (turns), round_0 .. round_5 (cartridges), hammer, trigger, ejector, charm (tier 3's bell).

A new tier: copy an entry of TIERS, change its colours, barrel and extras, run this, then add its item in the code.
"""
import argparse
import math
import os
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from gear_kit import Gear, Mat, rgb, round_view, sheet

# ---- materials

BLUED = Mat(['11141b', '181c26', '212734', '2c3444', '3a4458', '4d5a71', '69788f', '8d9cb1'], 'brushed', .13, .30, .55, .47)
BLACKENED = Mat(['0b0c11', '11131a', '191c26', '232734', '303647', '414a5e', '5a657c', '7f8ba3'], 'brushed', .10, .30, .5, .42)
GRAVE_IRON = Mat(['07080a', '0d1012', '14181c', '1d2328', '293037', '39434a', '505c64', '74828a'], 'cast', .17, .32, .5, .44)
BRASS = Mat(['3f290c', '5f4013', '83591d', 'a87829', 'c9983b', 'e2b957', 'f5da8c'], 'brushed', .14, .26, .5, .58)
SILVER = Mat(['3c4250', '5a6172', '7b8395', '9da5b5', 'bcc3cf', 'd8dde5', 'f3f5f9'], 'brushed', .14, .24, .5, .60)
OLD_GOLD = Mat(['33240c', '513a14', '73541f', '97722e', 'b99244', 'd6b364', 'f0d998'], 'cast', .16, .26, .5, .55)
WALNUT = Mat(['241008', '34190d', '472413', '5d311a', '754123', '8f5530', 'ab6d42'], 'wood', .34, .16, .5, .50, along='y')
EBONY = Mat(['0d0809', '160e10', '211518', '2e1e22', '3d2a2f', '4f393f', '665058'], 'wood', .26, .20, .5, .48, along='y')
BONE = Mat(['4f4533', '716549', '948765', 'b5a985', 'd1c7a6', 'e8e0c5', 'f9f4e2'], 'cast', .20, .20, .62, .66)
LEAD = Mat(['2b2c33', '3e4049', '565963', '737682', '9498a3', 'b5b9c3'], 'cast', .12, .2, .3, .55)
COPPER = Mat(['431b0d', '672c15', '8c4120', 'b25c31', 'd17d4a', 'eaa574'], 'cast', .10, .2, .3, .58)
RUBY = Mat(['4a0512', '7d0c20', 'a8152b', 'd42a3c', 'f0575f', 'ffb0ac'], 'cast', .5, .15, .1, .45, glow=9)
SOUL = Mat(['3fae8f', '6fdcb4', 'a4f6d6', 'd3ffee', 'f4fffa'], 'cast', .35, .1, .0, .55, glow=15)
VOID = Mat(['030304', '060608', '0a0a0d'], 'none', 0, 0, .5, .5)

# ---- special bullets as they look in the drum: the bullet, the ring round its base; and the fire they make (white-hot to its edge). client/revolver/RevolverLooks.BULLETS names the item of each, bullets.py makes the items

BLOOD = Mat(['4a0710', '7d0c20', 'a81a2c', 'd42a3c', 'f0626a', 'ffb0a8'], 'cast', .22, .2, .0, .58, glow=9)
STARLIGHT = Mat(['1b2350', '35459a', '6f8af0', 'a9bfff', 'dbe5ff', 'ffffff'], 'cast', .30, .3, .0, .62, glow=15)
WOMBWOOD = Mat(['4a2f1a', '644226', '7f5834', '9a7046', 'b58a5c', 'cfa97a'], 'wood', .42, .2, .3, .52, along='y')
VENOM = Mat(['3d5a10', '608716', '8ab81e', 'b7df34', 'dcf76a', 'fbffc8'], 'cast', .22, .2, .0, .60, glow=12)
ROT = Mat(['241f0c', '3a3413', '544c1d', '716728', '8e8237', 'b0a450'], 'cast', .60, .2, .4, .46)
SPORE = Mat(['4c5a12', '6c7f1a', '8fa526', 'b2c83c', 'd3e268'], 'cast', .3, .25, .2, .5)
WANING = Mat(['0a2f1c', '125030', '1c7646', '2f9c61', '5fce8c', 'b5f5cc'], 'cast', .30, .2, .0, .46, glow=9)
WORN = Mat(['46454a', '55545a', '64636a', '727178', '807f86', '8d8c92'], 'cast', .10, .04, .3, .52)
BULLETS = {'life': (BLOOD, BLOOD, ('fff2ee', 'ff9a92', 'ee3346', '9c1226')),
           'implosion': (STARLIGHT, STARLIGHT, ('ffffff', 'dbe5ff', '7f9bff', '35409a')),
           'impregnating': (WOMBWOOD, WOMBWOOD, ('fff8e0', 'e3c58a', 'a87c48', '5d7a36')),
           'poison': (VENOM, VENOM, ('fdffd8', 'dcf76a', '9ccb24', '4f7312')),
           'putrid': (SPORE, ROT, ('f4eec0', 'c3b852', '7d7426', '453f16')),
           'weakening': (WANING, WANING, ('d8ffe4', '5fce8c', '1f8a4e', '0c3f25')),
           'deprivation': (WORN, WORN, ('f4f4f6', 'b9b9c0', '7a7a83', '3d3d46'))}

# ---- tiers: change or copy an entry to change or add one

TIERS = {
    1: dict(metal=BLUED, drum=BLUED.but(tone=.56), grip=WALNUT, trim=BRASS, small=BLUED.but(tone=.72), barrel=7.0, bore=.95, tip=LEAD, fire=('fffbe0', 'ffe27a', 'ffa53a', 'd9541e')),
    2: dict(metal=BLACKENED, drum=SILVER, grip=EBONY, trim=SILVER, small=SILVER, barrel=8.4, bore=1.0, tip=SILVER, night=True, fire=('ffffff', 'dfe8ff', 'ff8a92', 'b51a30')),
    3: dict(metal=GRAVE_IRON, drum=GRAVE_IRON.but(tone=.50), grip=BONE, trim=OLD_GOLD, small=GRAVE_IRON.but(tone=.6), barrel=10.2, bore=1.08, tip=SOUL, knell=True, fire=('ffffff', 'd3ffee', '74e0b8', '2f8f72')),
}
DENSITY = 3
AXLE = -1.15                 # the drum's middle
DRUM = 1.95                  # its half width
RING = 1.15                  # how far the chambers are from the middle
BACK, FRONT = 2.0, -2.4      # the drum's ends
TO_WORLD = (8, 10, 8)        # where the gun's zero is in the item model


def chamber(i):
    """Where chamber i is (x, y); 0 is the one in line with the barrel, the others follow clockwise seen from behind."""
    a = math.radians(90 - 60 * i)
    return RING * math.cos(a), AXLE + RING * math.sin(a)


def revolver(tier):
    o = TIERS[tier]
    M, G, T, S = o['metal'], o['grip'], o['trim'], o['small']
    night, knell = o.get('night'), o.get('knell')
    g = Gear(f'revolver_{tier}', DENSITY)
    f = g.part('frame')

    # frame: a window for the drum between a top strap, a front post, a bottom strap and the recoil shield
    f.box((-.75, .95, -3.0), (.75, 1.65, 3.1), M)
    f.box((-1.05, -3.45, -3.7), (1.05, 1.45, -2.65), M)
    f.box((-.95, -3.9, -3.6), (.95, -3.2, 3.0), M)
    f.prism('z', (0, AXLE), 2.02, 2.12, 2.9, M, sides=12, caps=(True, True))
    f.box((-.92, -3.85, 2.6), (.92, .55, 5.05), M)
    f.box((-.92, .1, 2.7), (-.42, 1.5, 4.5), M)               # the two cheeks the hammer moves between
    f.box((.42, .1, 2.7), (.92, 1.5, 4.5), M)
    f.box((-.92, -1.7, 3.4), (.92, .9, 5.35), M, turn=(-38, 0, 0), about=(0, -.2, 5.0))
    plates = f.pair((.9, -3.55, 2.95), (1.12, -.55, 5.28), M.but(tone=M.tone + .08))      # the right one, the left one
    if not (night or knell):
        f.pair((1.1, -1.35, 4.5), (1.2, -1.0, 4.85), T)        # screws
        f.pair((1.1, -3.25, 3.25), (1.2, -2.9, 3.6), T)
    f.pair((.93, -3.7, -.9), (1.05, -3.35, -.55), T)

    # sights
    f.pair((.22, 1.6, 2.35), (.6, 2.05, 2.95), M)
    end = -3.7 - o['barrel']

    # barrel
    b = o['bore']
    f.prism('z', (0, 0), b, end, -3.4, M, sides=8, caps=(True, False))
    f.box((-.62, -.62, end - .06), (.62, .62, end + .5), M, only=('north',), faces={'north': M.but(tone=M.tone + .12)}).draw('north', muzzle)
    f.box((-.3, b - .1, end + .35), (.3, b + .34, -2.9), M.but(tone=M.tone + .05))
    if not knell:
        f.box((-.15, b + .3, end + .45), (.15, b + 1.15, end + 1.15), T if night else M)
        f.box((-.15, b + .1, end + 1.1), (.15, b + .85, end + 2.2), T if night else M, turn=(24, 0, 0), about=(0, b + .4, end + 1.4))
    f.prism('z', (0, 0), b + .16, end, end + .75, T if night else M, sides=8)

    if tier == 1:
        f.box((-.42, -1.75, -7.1), (.42, -.75, -3.6), M)
    else:                                                       # a full lug under the barrel
        f.box((-.62, -2.0, end + 2.1), (.62, -.6, -3.6), M)
        f.box((-.62, -1.9, end + 1.2), (.62, -.7, end + 2.4), M, turn=(-32, 0, 0), about=(0, -1.25, end + 2.1))

    # trigger guard
    guard = [(-3.75, -.75), (-5.25, -.62), (-6.15, .25), (-6.35, 1.7), (-5.95, 3.0), (-5.0, 3.9)]
    for i, (p, q) in enumerate(zip(guard, guard[1:])):
        f.strip(p, q, .42 - .01 * (i % 2), .84 - .02 * (i % 2), T, over=.14)

    grip(f, tier, o)
    drum(g, tier, o)

    t = g.part('trigger', pivot=(0, -3.6, 1.75))
    t.strip((-3.5, 1.75), (-4.7, 1.8), .5, .5, S, over=.05)
    t.strip((-4.65, 1.8), (-5.5, 1.35), .42, .46, S, over=.08)

    h = g.part('hammer', pivot=(0, -.6, 4.35))
    H = S if not knell else BONE.but(tone=.6)
    h.box((-.36, -.6, 3.85), (.36, 1.75, 4.75), S)
    h.box((-.2, .15, 3.05), (.2, .5, 3.9), S)
    h.strip((1.35, 4.5), (2.25, 5.45), .62, .66, H, over=.12)
    h.strip((2.15, 5.3), (2.2, 6.15), .4, .78, H, over=.05)
    if knell:
        h.strip((2.15, 6.0), (1.75, 6.75), .3, .5, H, over=.08)
    size = 1.25 if knell else 1.1 if night else 1.0
    muzzle_flash(g, end - (.75 if knell else 0), o['fire'], size)
    for i, (kind, (_, _, fire)) in enumerate(BULLETS.items()):
        muzzle_flash(g, end - (.75 if knell else 0), fire, size, 'skin_flash_{}_' + kind, 40 + 30 * i)
    if night:
        nighthawk(g, f, plates, end, o)
    if knell:
        death_knell(g, f, plates, end, o)
    return g


def muzzle_flash(g, z, fire, size, name='flash_{}', aside=0):
    """Two looks of the flash at the muzzle (flash_0, flash_1): a star across the bore and two crossed tongues of fire. Only drawn in the hand."""
    white = Mat([fire[0], fire[0]], 'none', glow=15)
    for k in (0, 1):
        p = g.part(name.format(k), pivot=(aside, 0, z), item=False)
        r, long = (6.4 if k == 0 else 5.4) * size, (10 if k == 0 else 13) * size
        p.box((aside - r, -r, z - .62), (aside + r, r, z - .6), white, only=('north', 'south')).draw(('north', 'south'), lambda c, k=k: burst(c, fire, 5 + 2 * k, k))
        p.box((aside - .01, -r * .45, z - long), (aside + .01, r * .45, z), white, only=('east', 'west')).draw(('east', 'west'), lambda c, k=k: tongue(c, fire, c.face == 'east', k))
        p.box((aside - r * .45, -.01, z - long), (aside + r * .45, .01, z), white, only=('up', 'down')).draw(('up', 'down'), lambda c, k=k: tongue(c, fire, c.face == 'down', k, True))


def burst(c, fire, points, seed):
    mid = (c.w - 1) / 2
    for y in range(c.h):
        for x in range(c.w):
            a, r = math.atan2(y - mid, x - mid), math.hypot(x - mid, y - mid) / (c.w / 2)
            reach = .36 + .64 * abs(math.cos(a * points / 2 + seed)) ** 5
            hot = 1 - r / reach
            c.px[y, x] = heat(hot, fire)


def tongue(c, fire, away, seed, upright=False):
    """Fire along the barrel's line. 'away': the muzzle is at the right end of the picture; 'upright': at its bottom or top."""
    rng = np.random.default_rng(seed + 3)
    long, wide = (c.h, c.w) if upright else (c.w, c.h)
    rough = rng.uniform(.75, 1.15, long)
    for i in range(long):
        t = (i + .5) / long
        reach = max(.0, (math.sin(min(1, t * 2.6) * math.pi / 2) ** .7) * (1 - t) ** .85) * rough[i]
        for j in range(wide):
            off = abs(j - (wide - 1) / 2) / (wide / 2)
            hot = (1 - off / max(.05, reach)) * (1 - t * .55)
            if upright:
                x, y = j, (c.h - 1 - i if not away else i)
            else:
                x, y = (c.w - 1 - i if not away else i), j
            c.px[y, x] = heat(hot, fire)


def heat(hot, fire):
    if hot <= 0:
        return (0, 0, 0, 0)
    colour = rgb(fire[0] if hot > .55 else fire[1] if hot > .32 else fire[2] if hot > .13 else fire[3])
    return (*colour[:3], 255 if hot > .13 else 150)


def muzzle(c):
    """The bore: a dark round hole with a lighter lip."""
    mid = (c.w - 1) / 2
    for y in range(c.h):
        for x in range(c.w):
            r = math.hypot(x - mid, y - mid) / (c.w / 2)
            if r < .78:
                c.dot(x, y, '040405' if r < .55 else '0d0e12')


def grip(f, tier, o):
    M, G, T = o['metal'], o['grip'], o['trim']
    line = [(-2.9, 4.3), (-5.4, 5.25), (-7.9, 6.55), (-9.7, 7.1)]
    thick, wide = [3.0, 2.7, 2.95], [2.0, 2.1, 2.3]
    for i, (p, q) in enumerate(zip(line, line[1:])):
        f.strip(p, q, thick[i], 1.25 - .02 * i, M, over=.35)                      # the steel tang shows in front and behind
        if not o.get('knell'):
            f.strip(p, q, thick[i] - .55, wide[i], G, over=.32 - .04 * i)
    if o.get('knell'):                                                             # a spine: five vertebrae round the tang
        y, z = -3.35, 4.45
        for i in range(5):
            a = 21 + 2.2 * i
            dy, dz = -math.cos(math.radians(a)), math.sin(math.radians(a))
            mid = (y + dy * .7, z + dz * .7)
            f.strip((mid[0] + dy * .42, mid[1] + dz * .42), (mid[0] - dy * .42, mid[1] - dz * .42), 2.35, 2.35 - .1 * (i % 2), G)
            f.strip((mid[0] + dy * .75, mid[1] + dz * .75), (mid[0] - dy * .75, mid[1] - dz * .75), 2.0, 1.75, G.but(tone=.4))
            f.box((-.3, mid[0] - .25, mid[1] + 1.0), (.3, mid[0] + .25, mid[1] + 2.05), G.but(tone=.72), turn=(a - 8, 0, 0), about=(0, *mid))      # its spur, along the back
            y, z = y + dy * 1.42, z + dz * 1.42
        return
    f.strip((-9.55, 7.05), (-10.35, 7.25), 3.05, 2.1 if tier == 1 else 2.45, T, over=0)
    if tier == 1:
        f.box((-1.16, -5.5, 4.9), (1.16, -4.8, 5.6), T, turn=(22, 0, 0), about=(0, -5.15, 5.25), only=('east', 'west'))
        f.box((-.16, -11.5, 6.75), (.16, -11.25, 7.75), T)                         # a ring for a cord
        f.box((-.16, -11.3, 6.6), (.16, -10.4, 6.85), T)
        f.box((-.16, -11.3, 7.65), (.16, -10.4, 7.9), T)


def drum(g, tier, o):
    M = o['drum']
    crane = g.part('crane', pivot=(-.75, -3.3, 0))
    crane.box((-.55, -3.35, -3.25), (.55, -.9, -2.62), o['metal'])
    ejector = g.part('ejector', pivot=(0, AXLE, 0), parent='crane')
    ejector.prism('z', (0, AXLE - .12), .26, -6.6, -3.0, o['small'], sides=4, caps=(True, False))
    ejector.prism('z', (0, AXLE - .12), .42, -7.45, -6.6, o['trim'], sides=8)
    d = g.part('drum', pivot=(0, AXLE, 0), parent='crane')
    half = DRUM * math.tan(math.radians(15))
    dark = M.but(tone=M.tone - .22, edge=.05)
    for i in range(3):
        a = 30 + 60 * i
        d.box((-DRUM, AXLE - half, FRONT), (DRUM, AXLE + half, BACK), M, turn=(0, 0, a), about=(0, AXLE, 0), skip=())
        d.box((-1.62, AXLE - .62, FRONT + .02), (1.62, AXLE + .62, .85), dark, turn=(0, 0, a - 30), about=(0, AXLE, 0), only=('east', 'west', 'north'))
        d.box((-DRUM, AXLE - half, .82), (DRUM, AXLE + half, BACK), M, turn=(0, 0, a - 30), about=(0, AXLE, 0), only=('east', 'west', 'north', 'south'))
    for face, z in (('north', FRONT - .05), ('south', BACK + .05)):
        d.disc('z', (0, AXLE), 1.62, z, face, M.but(tone=M.tone + .05), 12).draw(face, holes)
    d.prism('z', (0, AXLE), .42, BACK - .05, BACK + .11, o['small'], sides=6, caps=(False, True))        # the ratchet
    for i in range(6):
        x, y = chamber(i)
        r = g.part(f'round_{i}', pivot=(x, y, 0), parent='drum')
        cartridge(r, g.part(f'tip_{i}', pivot=(x, y, 0), parent=f'round_{i}'), x, y, o['tip'])
    for i, (kind, (tip, primer, _)) in enumerate(BULLETS.items()):                   # lies beside the gun, only its faces are borrowed
        x, y = 14 + 3 * i, 0
        cartridge(g.part(f'skin_round_{kind}', pivot=(x, y, 0), item=False), g.part(f'skin_tip_{kind}', pivot=(x, y, 0), item=False), x, y, tip, primer)
    return d


def cartridge(case, nose, x, y, tip, primer=None):
    """A round in its chamber: the case in one part, the bullet in another. 'primer': the colour of a special one, seen from behind."""
    case.prism('z', (x, y), .43, BACK - .04, BACK + .1, primer or BRASS, sides=6, caps=(False, True))
    case.box((x - .16, y - .16, BACK), (x + .16, y + .16, BACK + .13), COPPER if primer is None else BRASS, only=('south',))
    case.prism('z', (x, y), .36, -.9, BACK, BRASS, sides=6, caps=(False, False))
    if primer:
        case.prism('z', (x, y), .39, -.7, .1, primer, sides=6, caps=(False, False))
    nose.prism('z', (x, y), .32, FRONT + .1, -.85, tip, sides=6, caps=(True, False))
    nose.box((x - .26, y - .26, FRONT - .1), (x + .26, y + .26, FRONT + .4), tip.but(tone=.75), only=('north',))


def holes(c):
    """Six chambers on an end of the drum."""
    for y in range(c.h):
        for x in range(c.w):
            px, py = c.local[y, x, 0], c.local[y, x, 1]
            for i in range(6):
                hx, hy = chamber(i)
                if math.hypot(px - hx, py - hy) < .5:
                    c.dot(x, y, '050506')


# ---- tier 2: black and silver, the crimson moon

SILVER_KEY = {'s': 'c9cfda', 'S': 'f3f5f9', 'd': '7b8395', 'r': 'd42a3c', 'R': 'ff9a98', 'k': '7d0c20', 'o': '3c4250'}
MOON = ['..sSS..',
        '.SS....',
        'sS...r.',
        'SS..rRr',
        'SS...r.',
        'sS.....',
        '.SS...s',
        '..sSSs.']


def nighthawk(g, f, plates, end, o):
    S = o['trim']
    for box, face in zip(plates, ('east', 'west')):
        box.draw(face, lambda c, face=face: c.rows(MOON, SILVER_KEY, (c.w - 7) // 2, (c.h - 8) // 2, face == 'west'))
    for z in (-3.75, end + 2.0):                                 # silver bands round the barrel
        f.prism('z', (0, 0), 1.12, z - .45, z, S, sides=8, caps=(True, True))

    def inlay(c):                                                # a silver wave along the lug, a star in every bend
        wave = [1, 0, 0, 1, 2, 3, 3, 2]
        for x in range(1, c.w - 1):
            y = wave[(x - 1) % 8]
            c.dot(x, y + (c.h - 4) // 2, 'c9cfda' if x % 3 else 'f3f5f9')
        for x in range(1, c.w - 1, 8):
            c.dot(x + 1, 3 + (c.h - 4) // 2, '7b8395')
            c.dot(x + 5, (c.h - 4) // 2, '7b8395')
    for b, face in zip(f.pair((.6, -1.95, end + 2.35), (.68, -.65, -3.85), o['metal'], only=('east',)), ('east', 'west')):
        b.draw(face, inlay)
    f.pair((1.0, -5.55, 4.85), (1.2, -4.75, 5.65), S, turn=(22, 0, 0), about=(0, -5.15, 5.25))
    f.pair((1.15, -5.4, 5.0), (1.32, -4.9, 5.5), RUBY, turn=(22, 0, 0), about=(0, -5.15, 5.25))
    f.box((-.2, 1.62, -2.7), (.2, 1.72, 2.2), S, only=('up', 'north', 'south', 'east', 'west'))
    for b in g.parts['drum'].boxes[:9]:                          # a dark star cut into each side of the drum
        if abs(b.to[2] - BACK) < .1 and b.frm[2] < 0:
            b.draw(('east', 'west'), star)


def star(c):
    y, x = c.h // 2, (c.w - 4 if c.face == 'west' else 3)
    for dx, dy in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)):
        c.dot(x + dx, y + dy, '3c4250')


# ---- tier 3: iron and bone, a bell for the dead

SKULL = ['.BBBBB.',
         'BWWWBBB',
         'BkkBkkB',
         'BkgBgkB',
         'BBBkBBB',
         '.BBBBB.',
         '.BkBkB.',
         '.b.b.b.']
SKULL_KEY = {'b': 'b5a985', 'B': 'd1c7a6', 'W': 'f9f4e2', 'k': '16130f', 'g': 'a4f6d6'}


def death_knell(g, f, plates, end, o):
    M, T = o['metal'], o['trim']
    # a slab-sided barrel: flat iron plates over the round one, cut by three lights each side
    f.box((-1.18, -.78, end + .7), (1.18, .78, -3.5), M)
    f.box((-.8, .7, end + .5), (.8, 1.22, -3.0), M)
    f.box((-.22, 1.15, end + .55), (.22, 1.95, end + 1.15), BONE)                     # the sight: a tooth
    f.box((-.2, 1.0, end + 1.0), (.2, 1.6, end + 2.0), BONE, turn=(26, 0, 0), about=(0, 1.4, end + 1.2))
    long = -3.5 - (end + .7)
    for i in range(3):
        z = end + 1.7 + i * (long - 1.6) / 3
        f.pair((1.16, -.2, z), (1.22, .2, z + 1.35), SOUL, only=('east',))
        f.pair((1.17, -.42, z - .2), (1.2, .42, z + 1.55), M.but(tone=.12, edge=0), only=('east',))
    # a crown of fangs at the muzzle
    f.box((-1.32, -.95, end - .02), (1.32, .98, end + .85), T).draw('north', muzzle)
    for x in (-1.0, 1.0):
        for y in (-.68, .7):
            f.box((x - .24, y - .24, end - .75), (x + .24, y + .24, end + .1), BONE, turn=(-8 if y > 0 else 8, 8 if x > 0 else -8, 0), about=(x, y, end))
    # the drum: souls in its flutes
    d = g.parts['drum']
    for i in range(3):
        d.box((-1.66, AXLE - .17, -1.75), (1.66, AXLE + .17, .45), SOUL, turn=(0, 0, 60 * i), about=(0, AXLE, 0), only=('east', 'west'))
    for box, face in zip(plates, ('east', 'west')):
        box.draw(face, lambda c: c.rows(SKULL, SKULL_KEY, (c.w - 7) // 2, (c.h - 8) // 2))
    # the pommel: a skull looking back
    at = dict(turn=(16, 0, 0), about=(0, -11.0, 7.6))
    f.box((-1.35, -11.6, 6.3), (1.35, -9.9, 8.7), BONE, **at)
    f.box((-1.1, -11.4, 6.05), (1.1, -9.65, 8.95), BONE.but(tone=.6), **at)
    f.box((-1.05, -12.55, 7.3), (1.05, -11.5, 8.75), BONE.but(tone=.5), **at).draw('south', lambda c: [c.dot(x, y, '16130f') for x in range(1, c.w, 2) for y in (1, 2)])
    f.pair((.28, -11.35, 8.55), (.98, -10.6, 8.98), VOID, **at)
    f.pair((.45, -11.15, 8.9), (.8, -10.8, 9.0), SOUL, **at)
    f.box((-.15, -11.75, 8.6), (.15, -11.4, 8.97), VOID, **at)
    f.pair((1.25, -11.3, 7.75), (1.38, -10.6, 8.5), VOID, **at)
    # the bell
    f.box((-.14, -11.0, 5.55), (.14, -10.65, 6.4), T)
    c = g.part('charm', pivot=(0, -10.85, 5.7))
    x = 5.7
    for i in range(3):
        y = -11.3 - i * .55
        c.box((-.08 if i % 2 else -.2, y - .32, x - .2 if i % 2 else x - .08), (.08 if i % 2 else .2, y + .3, x + .2 if i % 2 else x + .08), T)
    c.box((-.45, -13.35, x - .45), (.45, -12.7, x + .45), T)
    c.box((-.68, -14.2, x - .68), (.68, -13.3, x + .68), T)
    c.box((-.88, -14.6, x - .88), (.88, -14.15, x + .88), T.but(tone=.66))
    c.box((-.24, -14.95, x - .24), (.24, -14.5, x + .24), SOUL)


DISPLAY = {
    'ground': {'rotation': [0, 90, 0], 'translation': [0, 2, 0], 'scale': [.55, .55, .55]},
    'fixed': {'rotation': [0, 90, 0], 'translation': [0, 0, 0], 'scale': [1.1, 1.1, 1.1]},
    'head': {'rotation': [0, 0, 0], 'translation': [0, 12, 0], 'scale': [.7, .7, .7]},
    'thirdperson_righthand': {'rotation': [0, 0, 0], 'translation': [0, 2.5, -1.5], 'scale': [.6, .6, .6]},
    'thirdperson_lefthand': {'rotation': [0, 0, 0], 'translation': [0, 2.5, -1.5], 'scale': [.6, .6, .6]},
    'firstperson_righthand': {'rotation': [0, 4, 0], 'translation': [1.5, 3.5, -1], 'scale': [.62, .62, .62]},
    'firstperson_lefthand': {'rotation': [0, 4, 0], 'translation': [1.5, 3.5, -1], 'scale': [.62, .62, .62]},
}


def views(g, size=(560, 400)):
    q = g.quads(parts=[n for n, p in g.parts.items() if p.item])
    return [round_view(q, g.image, yaw, pitch, size) for yaw, pitch in ((90, 8), (125, 22), (55, 18), (-90, 8), (180, 16), (0, 10), (200, 40), (-40, -20))]


def main():
    p = argparse.ArgumentParser()
    p.add_argument('--look')
    p.add_argument('--tiers', default=','.join(map(str, TIERS)))
    a = p.parse_args()
    for tier in map(int, a.tiers.split(',')):
        g = revolver(tier)
        g.paint()
        faces = sum(len(b.mats) for b in g.boxes())
        print(f'revolver_{tier}: {len(g.boxes())} boxes, {faces} faces, texture {g.image.size}')
        if a.look:
            os.makedirs(a.look, exist_ok=True)
            sheet(views(g), 4).save(os.path.join(a.look, f'revolver_{tier}.png'))
            g.image.resize((g.image.width * 4, g.image.height * 4), 0).save(os.path.join(a.look, f'revolver_{tier}_texture.png'))
        else:
            g.save_texture()
            g.save_item({**DISPLAY, 'gui': g.in_slot(16, 128, -24, offset=TO_WORLD, up=.6)}, offset=TO_WORLD)
            g.save_mesh()


if __name__ == '__main__':
    main()
