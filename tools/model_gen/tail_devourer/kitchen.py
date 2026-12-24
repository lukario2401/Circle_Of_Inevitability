"""Key 4, the Chef.

    stove                  the field kitchen: a cast-iron stove whose front is the taotie, on clawed feet; a great copper pot, a crooked chimney,
                           a rail of tools, a board to cut on. 2 blocks wide, 3 high. stove_fire: what glows in it; stove_lid: the pot's lid, loose
    cleaver                its grip down, its edge to the front; pan: its handle to the back; flame_tongue: a leap of fire to the front, 0 small .. 3
    dish, dish_sauce       a plate of food, and the sauce on it (white: the code tints it); bait, bait_eaten: the plate that smells like real steak;
                           plate_clean: what Finish the Plate leaves
    glass, glass_drink     a cocktail and what is in it (white); shards: a broken glass flying apart, 0 .. 2; splash: 0 .. 3, white
"""
import math

import numpy as np

import textures  # noqa: F401
from kit import Thing, ball, frames, lathe, lid, model, place, unit
from street import tray

V = np.array
TAU = math.tau
POT = (5.6, 17.1, 1.4)                                                 # where the great pot stands on the stove


def pipe(m, name, pts, r, look='iron', segs=8):
    m.tube(name, pts, r, look, segs)


@model
def stove():
    m = Thing('the field kitchen: a stove whose front is the old mask, 28 wide, 20 deep, 46 high, its front to the north')
    for x in (-1, 1):                                                                           # it stands on claws
        for z in (-1, 1):
            leg = [(x * 10.2, 5.0, z * 6.2), (x * 12.2, 3.6, z * 7.6), (x * 11.8, 1.8, z * 7.8), (x * 12.4, .9, z * 8.6)]
            m.tube(f'leg{x}{z}', leg, lambda t: 1.7 - .75 * t, 'iron', 7)
            for k in (-1, 0, 1):
                m.fang(f'claw{x}{z}{k}', (x * 12.4 + k * .8, .9, z * 8.8), (k * .35 + x * .15, -.18, z), 2.4, 1.05, '@fang_old', (0, -.7, 0), 2)
    m.brick('body', (-12, 4.4, -7.4), (12, 15.0, 8), 'iron', {'north': 'pitch', 'south': 'iron'})
    for x0, x1, y0, y1 in ((-12, 12, 13.0, 15.0), (-12, 12, 4.4, 5.9), (-12, -8.6, 5.9, 13.0), (8.6, 12, 5.9, 13.0)):         # the front plate, open for eyes and mouth
        m.brick(f'front{x0}{y0}', (x0, y0, -8.2), (x1, y1, -7.3), _over('@stove_front', 12, -12, 3.6, 15.4))
    m.brick('front_mid', (-8.6, 9.4, -8.2), (8.6, 13.0, -7.3), _over('@stove_front', 12, -12, 3.6, 15.4))
    m.slab('nose', (0, 14.4, -8.5), (0, 9.0, -8.9), 1.3, 1.3, (0, 0, -1), 'copper', 'copper_dark')
    for e in (-1, 1):
        m.tube(f'nose_{e}', [(e * .4, 9.2, -8.8), (e * 1.5, 8.7, -9.1), (e * 2.3, 9.3, -8.9), (e * 1.9, 10.0, -8.7)], lambda t: .62 - .25 * t, 'copper', 5)
        ring = [(e * 5.3 + 2.15 * math.cos(a), 11.3 + 1.75 * math.sin(a), -8.5) for a in np.linspace(0, TAU, 13)]
        m.tube(f'eye{e}', ring, .52, 'copper', 5, up=(0, 0, 1), ends=False)
        m.tube(f'brow{e}', [(e * a, b, -8.6) for a, b in ((1.4, 12.6), (3.6, 14.2), (6.6, 14.5), (9.4, 13.2), (10.6, 11.4))], lambda t: .42 + .5 * math.sin(math.pi * min(1, t + .1)), 'iron_edge', 6)
        lip = [(e * a, b, -8.6) for a, b in ((0, 9.0), (3, 8.8), (6, 9.1), (8.6, 9.8), (10.4, 9.0), (10.6, 7.2), (9.2, 6.8))]
        m.tube(f'lip{e}', lip, lambda t: .85 - .4 * t, 'iron_edge', 6)
        for i, (x, l, w) in enumerate(((.95, 2.5, 1.5), (2.7, 2.2, 1.5), (4.6, 3.3, 1.9), (6.4, 2.1, 1.4), (7.8, 1.6, 1.1))):                                # the grate
            m.fang(f'grate{e}{i}', (e * x, 8.9 + .02 * x * x * .4, -8.2), (0, -1, 0), l, w, '@fang_old' if (i + (e > 0)) % 3 == 0 else '@fang', parts=1)
        m.brick(f'handle{e}', (e * 12.0, 9.6, -3.2), (e * 12.9, 10.3, 3.4), 'copper')
        for z in (-2.9, 3.1):
            m.brick(f'hold{e}{z}', (e * 11.9, 9.4, z - .4), (e * 13.0, 10.5, z + .4), 'copper_dark')
        for k in range(3):
            m.brick(f'rib{e}{k}', (e * 12.0, 5.2, -5.6 + k * 4.9), (e * 12.35, 14.4, -4.6 + k * 4.9), 'iron_edge')
    m.brick('ash_pan', (-8.2, 4.6, -8.9), (8.2, 5.7, -7.0), 'iron', {'up': 'coal'})
    m.brick('knob', (-1.6, 4.9, -9.5), (1.6, 5.4, -8.9), 'copper')
    m.brick('top', (-13.4, 15.0, -9.2), (13.4, 16.3, 9.0), 'iron', {'north': 'iron_edge'})
    m.brick('trim', (-13.7, 15.35, -9.5), (13.7, 15.95, -9.1), 'copper')
    m.brick('trim_l', (13.3, 15.35, -9.5), (13.7, 15.95, 9.0), 'copper')
    m.brick('trim_r', (-13.7, 15.35, -9.5), (-13.3, 15.95, 9.0), 'copper')
    for x, z, r in ((POT[0], POT[2], 5.0), (-6.4, -2.2, 4.0)):
        lathe(m, f'hob{x}', [(r - .35, 16.75), (r, 16.7), (r, 16.2)], 'iron_edge', 12, cx=x, cz=z)
        lid(m, f'hob_top{x}', (x, 16.74, z), r - .3, 'coal', segs=12)

    x, y, z = POT                                                                               # the great pot
    rows = [(5.15, y + 8.0), (4.9, y + 7.2), (5.1, y + 4.6), (4.95, y + 1.6), (4.2, y + .2)]
    lathe(m, 'pot', rows, '@pot_side', 14, cx=x, cz=z)
    lathe(m, 'pot_in', [(4.7, y + 5.6), (4.85, y + 7.9)][::-1], 'copper_in', 14, cx=x, cz=z)
    m.skin('pot_wall', [[V((x + 4.75 * math.sin(TAU * s / 14), h, z - 4.75 * math.cos(TAU * s / 14))) for s in range(14)] for h in (y + 7.9, y + 5.8)], 'copper_in')
    m.panel('stew', (x, y + 6.7, z), (0, 0, -1), (0, 1, 0), 9.9, 9.9, '@stew')
    rim = [(x + 5.2 * math.sin(a), y + 8.0, z - 5.2 * math.cos(a)) for a in np.linspace(0, TAU, 15)]
    m.tube('pot_rim', rim, .42, 'copper', 5, ends=False)
    for e in (-1, 1):
        ear = [(x + e * 4.8, y + 5.2, z - 1.5), (x + e * 6.7, y + 5.7, z - 1.2), (x + e * 6.7, y + 5.7, z + 1.2), (x + e * 4.8, y + 5.2, z + 1.5)]
        m.tube(f'pot_ear{e}', ear, .48, 'iron_edge', 5)
    m.slab('ladle', (x - 4.4, y + 14.4, z + 2.8), (x - .6, y + 6.2, z + .4), .75, .5, (0, 0, -1), 'steel', 'steel_dark')
    m.tube('ladle_hook', [(x - 4.3, y + 14.2, z + 2.8), (x - 5.0, y + 15.4, z + 3.1), (x - 5.9, y + 15.2, z + 3.4), (x - 5.9, y + 14.2, z + 3.4)], .35, 'steel', 5)

    sx, sz = -6.4, -2.2                                                                         # a saucepan, something green in it
    lathe(m, 'sauce', [(3.4, 20.0), (3.35, 18.4), (3.0, 16.9)], 'copper', 11, cx=sx, cz=sz)
    lathe(m, 'sauce_in', [(3.1, 19.95), (3.0, 18.8)], 'copper_in', 11, cx=sx, cz=sz, dent=None)
    lid(m, 'sauce_top', (sx, 19.2, sz), 3.2, 'herb', segs=11)
    m.slab('sauce_grip', (sx - 9.0, 20.9, sz - 3.4), (sx - 3.0, 19.4, sz - 1.0), .95, .6, (0, 1, 0), 'iron_edge')
    m.tube('sauce_ring', [(sx - 8.9 + 1.0 * math.cos(a) - .8, 21.0, sz - 3.6 + .9 * math.sin(a)) for a in np.linspace(0, TAU, 8)], .24, 'iron_edge', 4, ends=False)

    m.brick('back', (-13.0, 16.3, 8.0), (13.0, 21.6, 8.9), 'iron', {'north': 'iron'})                # a splash-back, its rail, what hangs from it
    m.brick('back_trim', (-13.2, 21.4, 7.8), (13.2, 22.1, 9.1), 'copper')
    for q in (-12.0, 11.0):
        m.slab(f'post{q}', (q, 34.4, 8.4), (q, 21.8, 8.4), .8, .8, (0, 0, -1), 'iron_edge')
    m.slab('rail', (-12.9, 34.2, 8.4), (12.0, 34.2, 8.4), .7, .7, (0, 1, 0), 'copper')
    hang = lambda name, x_, y_: m.tube(name, [(x_, 34.9, 8.6), (x_, 34.8, 7.7), (x_, 33.9, 7.6), (x_, y_, 7.7)], .26, 'iron_edge', 4)
    hang('hook_a', 7.6, 31.8)                                                                   # a small cleaver
    m.brick('hung_blade', (5.6, 25.0, 7.5), (9.2, 30.0, 7.8), 'steel', {'west': 'silver'})
    m.slab('hung_grip', (7.9, 32.6, 7.65), (7.9, 29.8, 7.65), 1.1, .7, (0, 0, -1), 'wood')
    hang('hook_b', 3.4, 32.0)                                                                   # a skimmer
    m.slab('skim', (3.4, 32.4, 7.7), (3.4, 26.8, 7.6), .6, .4, (0, 0, -1), 'steel')
    m.panel('skim_net', (3.4, 25.6, 7.5), (0, 1, 0), (0, .1, -1), 3.4, 3.4, '@tray_floor', '@tray_floor')
    hang('hook_c', -.4, 32.4)                                                                   # a string of chilies
    m.slab('string', (-.4, 32.6, 7.7), (-.4, 24.8, 7.7), .3, .3, (0, 0, -1), 'rag')
    for i in range(8):
        e = -1 if i % 2 else 1
        top = V((-.4 + e * .2, 32.0 - i * .92, 7.4))
        m.tube(f'chili{i}', [top, top + (e * .9, -.7, -.3), top + (e * 1.3, -2.0, -.35), top + (e * 1.1, -2.9, -.2)], lambda t: .52 * (1 - t) + .08, 'chili', 5)
    hang('hook_d', -4.6, 32.2)                                                                  # garlic
    for i, (a, b) in enumerate(((0, 0), (1.0, -1.7), (-1.0, -2.0), (.2, -3.6), (-.9, -5.0), (.9, -5.3))):
        ball(m, f'garlic{i}', (-4.6 + a, 31.0 + b, 7.2), 1.05, 'linen', 6, 3, .1, i, .92)

    pipe(m, 'flue', [(-9.0, 15.8, 5.2), (-9.0, 27.0, 5.2), (-9.4, 30.0, 5.2), (-10.9, 32.4, 5.2), (-11.3, 36.0, 5.2), (-11.1, 42.6, 5.2)], 2.0)                    # a chimney somebody has bent
    for i, (a, b) in enumerate(((-9.0, 18.0), (-9.0, 25.6), (-11.3, 35.4), (-11.15, 41.0))):
        lathe(m, f'band{i}', [(2.35, b + .6), (2.35, b - .6)], 'copper' if i in (0, 3) else 'rust', 8, cx=a, cz=5.2)
    lathe(m, 'cap', [(.5, 46.0), (3.6, 44.4), (3.5, 43.9)], 'iron_edge', 8, cx=-11.1, cz=5.2)
    for i in range(3):
        a = TAU * i / 3
        m.slab(f'cap_leg{i}', (-11.1 + 2.0 * math.cos(a), 44.4, 5.2 + 2.0 * math.sin(a)), (-11.1 + 1.8 * math.cos(a), 42.2, 5.2 + 1.8 * math.sin(a)), .45, .45, (0, 0, -1), 'iron_edge')

    m.brick('shelf', (13.6, 14.2, -7.6), (22.6, 15.3, 7.4), 'wood')                               # the board: wood, a cloth, a knife left in it, half an onion
    for z in (-5.6, 5.4):
        m.slab(f'strut{z}', (21.0, 14.2, z), (12.2, 8.4, z), .9, .8, (0, 0, 1), 'iron_edge')
    m.brick('board', (14.6, 15.3, -5.6), (21.8, 16.1, 3.0), 'crust', {'up': 'wood'})
    m.slab('stuck_grip', (17.4, 23.0, -2.4), (18.0, 19.6, -2.2), 1.0, .8, (0, 0, -1), 'wood_dark')
    m.slab('stuck', (18.0, 19.8, -2.2), (18.8, 15.8, -2.0), 1.7, .25, (0, 0, -1), 'steel', 'silver')
    ball(m, 'onion', (16.4, 17.1, .8), 1.5, 'linen', 8, 4)
    for i, (a, b) in enumerate(((19.9, .6), (20.6, 1.7), (19.4, 1.9))):
        m.slab(f'slice{i}', (a, 16.3, b - .9), (a + .3, 16.5, b + .9), 1.5, .3, (0, 1, 0), 'herb')
    for i in range(4):                                                                          # the cloth hangs over its edge
        m.panel(f'cloth{i}', (22.85 + .16 * math.sin(i * 2), 13.6 - .5 * (i % 2), 5.6 - i * 1.6), (0, 1, 0), (1, 0, .12 * (-1) ** i), 1.75, 5.4, 'linen', 'linen')
    m.panel('cloth_top', (21.9, 15.42, 3.3), (1, 0, 0), (0, 1, 0), 6.4, 1.9, 'linen')
    m.panel('cloth_line', (23.05, 11.7, 3.2), (0, 1, 0), (1, 0, 0), 6.6, .6, 'wine', 'wine')
    return m


def _over(pic, x0, x1, y0, y1):
    from kit import Over
    return Over(pic, x1, x0, y0, y1)


@model
def stove_fire():
    m = Thing('what glows in the stove: the fire behind its teeth and its eyes. Same pivot as the stove. .glow().unshaded()')
    m.panel('mouth', (0, 7.4, -7.55), (0, 1, 0), (0, 0, -1), 17.4, 4.2, '@fire_wall')
    for e in (-1, 1):
        m.panel(f'eye{e}', (e * 5.3, 11.3, -8.32), (0, 1, 0), (0, 0, -1), 4.0, 3.2, ('@slit', 0, 0, 1, 1) if e < 0 else ('@slit', 1, 0, 0, 1))
        m.panel(f'crack{e}', (e * 12.5, 7.0, -1.0), (0, 1, 0), (e, 0, 0), 6.0, .5, 'ember')
    m.panel('ash', (0, 5.75, -8.2), (0, 0, -1), (0, 1, 0), 15.6, 1.2, 'ember')
    return m


@model
def stove_lid():
    m = Thing("the great pot's lid, 11 wide. Pivot 8,0,8 = its rim; it rattles 1.6 blocks over the ground")
    lathe(m, 'lid', [(1.0, 2.2), (3.4, 1.7), (5.0, .7), (5.35, .0)], '@pot_lid', 14)
    lid(m, 'top', (0, 2.2, 0), 1.1, 'copper', segs=8)
    lathe(m, 'under', [(5.2, .1), (3.4, 1.3), (1.2, 1.7)], 'copper_in', 12)
    m.tube('grip', [(1.5, 2.0, 0), (1.3, 3.6, 0), (-1.3, 3.6, 0), (-1.5, 2.0, 0)], .45, 'iron_edge', 5)
    return m


@model
def cleaver():
    m = Thing('a cleaver as long as an arm, 23 high: its grip down, its edge to the front, the sign cut into its steel. Pivot 8,4,8 = the grip')
    # the blade lies in the plane of up and front
    look = lambda a, b: ('@blade_side', a, 0, b, 1)
    for i, (z0, z1, t0, t1) in enumerate(((3.0, -3.6, .55, .5), (-3.6, -6.0, .5, .05))):
        for e in (-1, 1):
            zm, u0, u1 = (z0 + z1) / 2, (z1 + 6) / 9, (z0 + 6) / 9
            th = (t0 + t1) / 2
            n = V((e, 0, -(t0 - t1) / 2 / (z0 - z1) * 1.0))
            m.panel(f'side{i}{e}', (e * th / 1, 14.5, zm), (0, 1, 0), n, z0 - z1 + .04, 13, look(u1, u0) if e > 0 else look(u0, u1))
    m.slab('spine', (0, 21.0, 2.95), (0, 8.0, 2.95), 1.12, .2, (0, 0, 1), 'steel_dark')
    m.panel('top', (0, 20.96, .2), (0, 0, -1), (0, 1, 0), 1.05, 5.6, 'steel')
    m.panel('low', (0, 8.04, .2), (0, 0, -1), (0, -1, 0), 1.05, 5.6, 'steel_dark')
    m.slab('neck', (0, 9.4, 2.0), (0, 6.0, 1.4), 1.5, 1.7, (0, 0, -1), 'steel_dark')
    grip = [(0, 6.6, 1.3), (0, 4.6, 1.2), (0, 2.0, 1.5), (0, -.4, 2.1), (0, -1.8, 2.9)]
    m.tube('grip', grip, lambda t: 1.15 + .22 * math.sin(t * 9) + .25 * t, 'wood', 7, up=(1, 0, 0))
    for y, z in ((5.4, 1.2), (3.2, 1.35), (1.0, 1.75)):
        m.brick(f'rivet{y}', (-1.55, y - .35, z - .35), (1.55, y + .35, z + .35), 'copper')
    m.brick('collar', (-1.35, 6.1, -.3), (1.35, 7.3, 2.9), 'copper')
    ball(m, 'pommel', (0, -2.2, 3.1), 1.75, 'copper', 8, 4, tall=.8)
    m.tube('cord', [(0, -3.0, 3.2), (0, -4.0, 3.8), (.5, -4.6, 3.2), (.2, -5.6, 3.6)], .28, 'wine', 4)
    return m


@model
def pan():
    m = Thing('a frying pan, 15 wide, its handle to the back. Pivot 8,8,8 = its middle')
    lathe(m, 'side', [(7.5, 10.0), (7.1, 8.8), (6.0, 7.4), (5.6, 7.1)], '@pot_side', 14)
    lid(m, 'base', (0, 7.1, 0), 5.7, 'coal', (0, -1, 0), 12)
    m.skin('wall', [[V((r * math.sin(TAU * s / 14), y, -r * math.cos(TAU * s / 14))) for s in range(14)] for r, y in ((7.2, 9.95), (6.7, 8.8), (5.4, 7.7))], 'copper_in')
    m.panel('floor', (0, 7.72, 0), (0, 0, -1), (0, 1, 0), 11.6, 11.6, '@pan_floor')
    m.tube('rim', [(7.4 * math.sin(a), 10.0, -7.4 * math.cos(a)) for a in np.linspace(0, TAU, 15)], .36, 'copper', 5, ends=False)
    grip = [(0, 9.0, 6.6), (0, 10.6, 9.6), (0, 11.4, 14.0), (0, 11.4, 19.0)]
    for i in range(3):
        m.slab(f'grip{i}', grip[i], grip[i + 1], (2.2, 1.7, 2.0)[i], .9, (0, 1, .1), 'iron', 'iron_edge', ext=.2)
    m.brick('plate', (-1.7, 8.2, 6.6), (1.7, 9.6, 7.6), 'iron_edge')
    for x in (-.9, .9):
        m.brick(f'rivet{x}', (x - .3, 9.0, 6.1), (x + .3, 9.5, 7.8), 'copper')
    m.tube('ring', [(1.0 * math.cos(a), 11.4, 19.9 + 1.0 * math.sin(a)) for a in np.linspace(0, TAU, 9)], .32, 'iron_edge', 4, ends=False)
    return m


@model
def flame_tongue():
    def build(m, f):
        long, high = (10, 24, 38, 44)[f], (2, 5, 8, 13)[f]
        for i, (yaw, up, size, back) in enumerate(((0, 1.0, 1.0, 0), (-17, .75, .82, 2), (17, .8, .86, 1), (-32, .5, .6, 4), (33, .45, .64, 4), (4, 1.5, .62, 6))):
            a = math.radians(yaw)
            way = V((-math.sin(a), 0, -math.cos(a)))
            l = long * size
            pts = [V((0, 8, 0)) + way * (back * f / 3 + l * t) + (0, high * up * t ** 1.7 + .6 * math.sin(t * 6 + i + f), 0) for t in np.linspace(0, 1, 5)]
            w = (5, 10, 13, 13)[f] * size
            for k in range(4):
                p, q = pts[k], pts[k + 1]
                side = unit((math.cos(a), .0, -math.sin(a)))
                part = ('@fire_lick', 0, 1 - (k + 1) / 4, 1, 1 - k / 4)
                flip_ = (part[0], part[3], part[2], part[1], part[4])
                m.panel(f'up{i}{k}', (p + q) / 2, q - p, side, w, float(np.linalg.norm(q - p)) * 1.05, part, flip_)          # one sheet on its edge, one lying
                m.panel(f'flat{i}{k}', (p + q) / 2, q - p, np.cross(side, q - p), w * .9, float(np.linalg.norm(q - p)) * 1.05, flip_, part)
    return frames('fire leaping to the front, 0 small, 2 far, 3 rising: 44 long. .frames(4).smooth().glow().unshaded().seeThrough(). Pivot 8,8,8', 4, build)


# ------------------------------------------------------------------ plates and glasses

def china(m, r=9.0):
    tray(m, r, .9, 'porcelain', 'porcelain_low', 'wine', 16, '@china_floor')
    lathe(m, 'foot', [(r * .55, .5), (r * .55, .0)], 'porcelain_low', 10)


@model
def dish():
    m = Thing('a dish: slices of a roast on their sauce, a bone, herbs, on white china, 18 wide')
    china(m)
    for i in range(5):                                                                          # slices, fanned, each leaning on the last
        with m.turned(place((3.4 - i * 1.7, 1.6, .5 - .3 * abs(i - 2)), x=-8 + i * 2, y=-14 + i * 7, z=24)):
            m.brick(f'slice{i}', (-.45, -.8, -3.0 + .2 * i), (.45, 3.4 - .15 * i, 2.8 - .2 * i), 'steak', {'west': '@roast_cut', 'east': '@roast_cut'})
    m.slab('bone', (-4.0, 5.4, -.6), (-3.0, 1.8, .4), .8, .8, (0, 0, -1), 'bone')
    ball(m, 'knob', (-4.1, 5.8, -.7), .85, 'bone', 6, 3)
    for i, (x, z, a) in enumerate(((5.0, -2.6, 30), (4.4, -3.6, -20), (-4.6, 3.0, 80), (-1.0, -4.4, 10), (.4, -4.6, -40))):
        t = math.radians(a)
        m.blade(f'herb{i}', (x, 1.2, z), (x + 1.7 * math.cos(t), 2.7, z + 1.7 * math.sin(t)), 1.0, (0, 1, .3), 'herb', bend=.4, parts=2, thick=.15, edge='herb')
    for i, (x, z) in enumerate(((-2.8, -3.6), (-3.8, -2.4), (2.4, -4.2))):
        ball(m, f'berry{i}', (x, 1.6, z), .7, 'wine', 6, 3)
    return m


@model
def dish_sauce():
    m = Thing('the sauce of the dish and its shine: white, the code tints it. Same pivot as the dish')
    m.panel('pool', (.2, 1.02, .2), (0, 0, -1), (0, 1, 0), 11.6, 11.6, '@sauce_pool')
    for i in range(3):
        m.slab(f'drip{i}', (3.7 - i * 2.4, 4.9 - .1 * i, -2.2), (4.0 - i * 2.4, 2.0, -3.1), .7, .3, (0, .3, -1), 'white')
    for i, a in enumerate(np.linspace(-.9, 1.0, 5)):
        ball(m, f'dot{i}', (6.6 * math.sin(a + math.pi), 1.35, 6.6 * math.cos(a + math.pi)), .36 + .1 * i, 'white', 6, 3, tall=.5)
    return m


@model
def plate_clean():
    m = Thing('a plate somebody has finished: licked clean, fork and knife laid side by side, two crumbs. 18 wide')
    china(m)
    for tag, x, look in (('fork', -1.1, 'silver'), ('knife', 1.3, 'silver')):                       # both point to the back left
        with m.turned(place((x, 1.75, 1.6), y=24)):
            m.slab(f'{tag}_grip', (0, 0, 9.6), (0, 0, 1.6), 1.1, .5, (0, 1, 0), look, 'silver_deep')
            m.slab(f'{tag}_neck', (0, .05, 2.0), (0, -.1, -1.4), .6, .4, (0, 1, 0), look)
            if tag == 'fork':
                m.slab('root', (0, -.1, -1.2), (0, -.1, -2.8), 1.9, .35, (0, 1, 0), look)
                for k in (-1, 0, 1):
                    m.slab(f'prong{k}', (k * .72, -.1, -2.6), (k * .72, .05, -5.8), .38, .3, (0, 1, 0), look)
            else:
                m.slab('blade', (.1, -.05, -1.2), (.1, -.05, -6.2), 1.5, .2, (0, 1, 0), 'steel', 'silver')
                m.slab('point', (-.05, -.05, -6.1), (-.4, -.05, -7.2), .9, .2, (0, 1, 0), 'steel', 'silver')
    for i, (x, z) in enumerate(((-4.2, -2.0), (3.8, -3.4))):
        ball(m, f'crumb{i}', (x, 1.2, z), .34, 'crust', 5, 3)
    return m


def steak(m):
    outline = [(5.2, -.6), (4.6, -2.8), (2.4, -3.8), (-.4, -3.4), (-3.0, -3.9), (-5.2, -2.4), (-5.6, .2), (-4.0, 2.4), (-1.4, 2.6), (1.0, 3.6), (3.8, 3.0), (5.0, 1.4)]
    pts = [V((x, 0, z)) for x, z in outline]
    n = len(pts)
    for i in range(n):
        a, b = pts[i], pts[(i + 1) % n]
        mid = (a + b) / 2
        m.panel(f'edge{i}', mid + (0, 2.1, 0), (0, 1, 0), unit((mid[0], 0, mid[2])), float(np.linalg.norm(b - a)) * 1.08, 2.3, '@steak_edge')
    m.panel('top', (0, 3.24, 0), (0, 0, -1), (0, 1, 0), 12, 9, '@steak_top')


@model
def bait():
    m = Thing('a plate that smells like real steak: a thick one with its bone, butter melting on it, rosemary, onions. 18 wide')
    china(m)
    steak(m)
    m.tube('bone', [(5.0, 2.4, -.2), (3.0, 2.9, .3), (.8, 3.1, -.1)], .8, 'bone', 6, squash=.8)
    ball(m, 'bone_end', (5.7, 2.4, -.3), 1.1, 'bone', 7, 3)
    m.brick('butter', (-2.6, 3.2, -1.6), (-.4, 4.4, .5), 'fat')
    m.panel('melts', (-1.5, 3.3, -.6), (0, 0, -1), (0, 1, 0), 5.0, 4.4, '@melted')
    sprig = [(-5.6, 3.6, 2.6), (-3.0, 4.2, 1.8), (-.6, 4.3, 1.9), (1.8, 4.0, 2.6)]
    m.thread('sprig', sprig, .3, 'wood_dark')
    for i in range(9):
        t = i / 8
        p = V(sprig[0]) * (1 - t) + V(sprig[3]) * t + (0, .5 * math.sin(math.pi * t) + .1, -.5 * math.sin(math.pi * t))
        for e in (-1, 1):
            m.slab(f'needle{i}{e}', p, p + (.7, .5, e * 1.0), .28, .2, (0, 1, 0), 'herb')
    for i, (x, z, r) in enumerate(((-5.4, -4.2, 1.3), (-3.2, -5.4, 1.1), (4.8, 4.6, 1.2))):
        m.tube(f'onion{i}', [(x + r * math.cos(a), 1.5, z + r * math.sin(a)) for a in np.linspace(0, TAU, 9)], .34, 'linen', 4, ends=False)
    return m


@model
def bait_eaten():
    m = Thing('the same plate after somebody was faster: a bone with tooth marks, crumbs, a bite out of the china')
    china(m)
    m.tube('bone', [(4.0, 1.7, 1.0), (1.4, 1.9, .2), (-1.8, 1.8, -.8), (-3.6, 1.7, -1.2)], .8, 'bone', 6)
    for x, y, z in ((4.7, 2.0, 1.7), (4.8, 1.8, .4), (-4.3, 1.9, -1.9), (-4.4, 1.7, -.7)):
        ball(m, f'knob{x}{z}', (x, y, z), .95, 'bone', 6, 3)
    for i, (x, z) in enumerate(((1.6, 3.2), (-2.4, 2.6), (3.0, -2.8), (-.6, -3.6), (-5.0, 2.0))):
        ball(m, f'crumb{i}', (x, 1.2, z), .3 + .1 * (i % 3), 'steak', 5, 3)
    m.panel('stain', (.4, .92, .4), (0, 0, -1), (0, 1, 0), 9.0, 9.0, '@melted')
    return m


@model
def glass_():
    m = Thing('a cocktail in a wide glass, a tooth on a stick in it, a slice of lemon on its rim, 16 high. .seeThrough(). Pivot 8,8,8')
    lathe(m, 'bowl', [(6.2, 14.2), (5.5, 11.8), (3.6, 9.4), (1.0, 8.0)], 'glass', 12)
    m.tube('rim', [(6.2 * math.sin(a), 14.2, -6.2 * math.cos(a)) for a in np.linspace(0, TAU, 13)], .2, 'white', 4, ends=False)
    lathe(m, 'stem', [(.9, 8.2), (.5, 6.6), (.55, 3.2), (1.4, 1.8)], 'glass', 7)
    ball(m, 'bead', (0, 5.6, 0), .9, 'glass', 7, 3)
    lathe(m, 'foot', [(1.4, 1.9), (3.7, .9), (3.8, .5)], 'glass', 12)
    lid(m, 'base', (0, .5, 0), 3.8, 'glass', (0, -1, 0), 12)
    m.slab('stick', (3.8, 17.4, .8), (-2.6, 11.0, -.4), .32, .32, (0, 0, -1), 'copper')
    ball(m, 'stick_end', (4.0, 17.6, .8), .62, 'wine', 6, 3)
    m.fang('tooth', (1.6, 14.6, .9), (-.5, -1, -.2), 3.6, 1.9, '@fang', (-.4, .2, 0), 2)
    with m.turned(place((-5.8, 14.6, -1.0), y=30, z=14)):
        m.panel('lemon', (0, 0, 0), (0, 1, 0), (0, 0, -1), 4.6, 4.6, '@lemon', '@lemon')
        m.panel('lemon_b', (0, 0, .35), (0, 1, 0), (0, 0, 1), 4.6, 4.6, '@lemon', '@lemon')
    return m


@model
def glass_drink():
    m = Thing('the drink in the glass: white, the code tints it. Same pivot as the glass. .seeThrough()')
    lathe(m, 'drink', [(5.45, 12.6), (4.9, 11.3), (3.2, 9.4), (.9, 8.4)], '@drink', 12)
    m.panel('level', (0, 12.6, 0), (0, 0, -1), (0, 1, 0), 10.9, 10.9, '@drink_top')
    return m


@model
def shards():
    def build(m, f):
        r = (2.0, 6.5, 10.5)[f]
        rnd = np.random.RandomState(9)
        for i in range(12):
            a, h, s, q = TAU * i / 12 + rnd.rand() * .4, rnd.rand(), 1.4 + rnd.rand() * 2.2, rnd.rand() * 360
            c = (r * (.6 + .6 * rnd.rand()) * math.cos(a), 8 + (h - .3) * r * .9 - (0, 0, 2.5)[f], r * (.6 + .6 * rnd.rand()) * math.sin(a))
            with m.turned(place(c, q + f * 70, q * 2 + f * 50, q * 3)):
                m.panel(f's{i}', (0, 0, 0), (0, 1, 0), (0, 0, -1), s, s * 1.8, '@shard', '@shard')
    return frames('a glass that breaks: twelve shards flying apart, 0 .. 2. .frames(3).smooth().seeThrough(). Pivot 8,8,8', 3, build)


@model
def splash():
    def build(m, f):
        r, h, lean = (3, 6.4, 9.6, 12.4)[f], (3, 9.5, 11.5, 4.5)[f], (.2, .45, .75, 1.15)[f]
        for ring, (n, k, high) in enumerate(((14, 1.0, 1.0), (9, .55, .7))):
            rnd = np.random.RandomState(30 + ring)
            for i in range(n):
                a = TAU * (i + ring * .4) / n
                out = V((math.sin(a), 0, -math.cos(a)))
                tall = h * high * (.65 + .7 * rnd.rand())
                p = out * r * k
                q = p + out * tall * math.sin(lean) + V((0, tall * math.cos(lean), 0))
                m.panel(f'f{ring}{i}', (p + q) / 2, q - p, out, 2 * r * k * math.tan(math.pi / n) * 1.5 + .6, float(np.linalg.norm(q - p)), '@splash_drop', '@splash_drop')
        m.panel('pool', (0, .15, 0), (0, 0, -1), (0, 1, 0), r * 2.7, r * 2.7, '@sauce_pool')
    return frames('a splash on the ground, 0 .. 3, about 1.7 blocks wide. White: tint it. .frames(4).smooth().unshaded().seeThrough()', 4, build)
