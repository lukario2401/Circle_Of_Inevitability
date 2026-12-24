"""Keys 1 to 3, Tramp, Glutton and Gourmet: the street and the table.

    boot                       kicks to the front; its sole gapes like a mouth with nails for teeth
    burst                      the star of a blow (white, standing). Clouds are particles, not models: particles.py
    hungry_eyes                two eyes and a grin in a gloom, 0 shut .. 3 wide
    cutlery                    fork and knife crossed; fork, knife: by themselves
    patch_water, _cold, _heat, _dark, _heights     what a Tramp sews onto their skin (Adapt)
    fish_bone, apple_core, heel, jar     what Scrounge finds (jar: an ingredient)
    food_bread, _apple, _leg, _cheese    what flies into the mouth of a Binge
    menu                       the card of Read the Menu, 0 shut .. 3 open; spoon: Taste of Memory's
    spice_salt, _pepper, _ice, _chili, _vinegar    what Season is thrown with
    helix, comma, spiral       white: Pairing's two ribbons, the round of two, a head that turns
    cloche, platter            Send It Back, Serve, a dish that is ready
    curl                       a line of steam going up in 3 steps: soup, bait, memories. White
"""
import math

import numpy as np

import textures  # noqa: F401
from kit import Thing, ball, facing, frames, lathe, lid, model, named, place, rib, unit

V = np.array
TAU = math.tau


# ------------------------------------------------------------------ the street

@model
def boot():
    m = Thing('a worn-out boot, its toe to the front, 12 long: the sole has come off in front, its nails are teeth. Pivot 8,4,8')
    shaft = [((0, 11.6, 3.2), 2.9), ((0, 9.4, 3.0), 2.6), ((0, 6.8, 2.9), 2.45), ((0, 4.4, 2.6), 2.7), ((0, 2.6, 1.9), 2.75)]
    m.tube('shaft', [p for p, _ in shaft], lambda t: 2.95 - 1.1 * math.sin(math.pi * min(1, t * 1.05)) * .5, 'leather', 8, up=(0, 0, 1))
    foot = [(0, 2.9, 3.6), (0, 2.8, 1.2), (0, 2.75, -1.6), (0, 2.95, -4.2), (0, 3.3, -6.2), (0, 3.5, -7.4)]
    m.tube('foot', foot, lambda t: 2.35 + .55 * math.sin(math.pi * t) - 1.0 * max(0, t - .72) * 3, 'leather', 9, squash=.86)
    cuff = [((0, 12.3, 3.3)), ((0, 11.2, 3.2)), ((0, 10.3, 3.1))]
    m.tube('cuff', cuff, lambda t: 3.35 - .2 * t, 'rag', 8, up=(0, 0, 1))
    m.panel('inside', (0, 12.35, 3.3), (0, 0, -1), (0, 1, 0), 4.6, 4.6, 'pitch')
    m.slab('heel', (0, 1.0, 3.6), (0, -.6, 3.6), 4.2, 3.4, (0, 0, -1), 'wood_dark')
    m.slab('sole', (0, .75, 5.0), (0, .75, -2.4), 4.5, .8, (0, 1, 0), 'wood_dark')
    m.slab('sole_mid', (0, .75, -2.2), (0, .35, -5.0), 4.7, .8, (0, 1, 0), 'wood_dark')
    m.slab('sole_toe', (0, .35, -4.9), (0, -1.1, -8.6), 4.2, .7, (0, 1, .4), 'wood_dark')
    m.panel('throat', (0, 1.2, -5.0), (0, 1, 0), (0, 0, -1), 3.8, 1.8, 'pitch')
    m.panel('gap', (0, .72, -6.6), (0, .37, -1), (0, 1, .37), 3.7, 3.2, 'flesh')
    for i, (x, z) in enumerate(((-1.6, -8.0), (-.55, -8.4), (.6, -8.35), (1.6, -7.9), (-1.8, -6.6), (1.8, -6.5))):
        y = .35 - 1.45 * (-4.9 - z) / 3.7
        m.fang(f'nail{i}', (x, y, z), (0, 1, .25), 1.5 - .15 * (i % 2), .6, '@fang_old', parts=1)
        m.fang(f'nail_up{i}', (x * .92, 2.3 - .06 * i, z + .6), (0, -1, .1), 1.2, .55, '@fang_old', parts=1)
    for k in range(4):                                                                          # laces, half of them gone
        y, z = 4.4 + k * 1.75, .15 + k * .12
        m.slab(f'lace_a{k}', (-1.5, y, z), (1.5, y + 1.1, z + .05), .5, .4, (0, .2, -1), 'rag')
        if k != 2:
            m.slab(f'lace_b{k}', (1.5, y, z - .1), (-1.5, y + 1.1, z - .05), .5, .4, (0, .2, -1), 'rag')
    m.thread('loose', [(1.6, 9.6, .5), (2.6, 9.0, -.6), (3.0, 7.4, -1.0), (2.8, 5.8, -.9)], .4, 'rag')
    m.panel('patch', (2.35, 3.4, -3.0), (0, 1, 0), (1, .25, -.1), 2.6, 2.2, 'rag', None, .3, 'rag')
    return m


@model
def burst():
    m = Thing('the star of a blow, 1 block, standing. White: tint it. .unshaded().seeThrough(). Pivot 8,8,8')
    m.stand('star', '@burst', (0, 8, 0), 16, 16)
    return m


@model
def hungry_eyes():
    def build(m, f):
        t = (.06, .5, .85, 1.0)[f]
        m.stand('gloom', '@gloom', (0, 9, .6), 36, 22)
        for e in (-1, 1):
            up = unit((-e * .22, 1, 0))
            m.panel(f'eye{e}', (e * 6.6, 12.4 + .6 * t, -.9), up, (-e * .1, -.05, -1), 9.2, 6.0 * t, ('@slit', 0, 0, 1, 1) if e < 0 else ('@slit', 1, 0, 0, 1), ('@slit', 1, 0, 0, 1) if e < 0 else ('@slit', 0, 0, 1, 1))
        for i in range(13):                                                                     # and under them it smiles
            s = (i - 6) / 6
            y = 5.8 + 3.0 * s * s
            k = (1 - .45 * abs(s)) * (.12 + .88 * t) * (1 + .25 * math.sin(i * 2.7))
            m.panel(f'grin_up{i}', (s * 9.6, y - 1.35 * k, -.5), (s * .1, -1, 0), (0, 0, -1), 1.7, 2.7 * k, '@fang', '@fang')
            if i < 12:
                m.panel(f'grin_low{i}', (s * 9.6 + .8, y - 3.1 * k - .3, -.3), (-s * .1, 1, 0), (0, 0, -1), 1.5, 2.1 * k, '@fang_old', '@fang_old')
    return frames('two hungry eyes and a grin in a gloom, 36 wide, 22 high, looking to the front. 0 shut, 3 wide. .frames(4).smooth().unshaded().seeThrough(). Pivot 8,9,8', 4, build)


def fork(m, name='fork'):
    """Upright, prongs up, 18 long, its middle at 0."""
    m.slab(name + '_grip', (0, -1.6, 0), (0, -8.6, 0), 1.35, .9, (0, 0, -1), 'bone', 'bone_old')
    m.slab(name + '_ring', (0, -1.0, 0), (0, -2.0, 0), 1.7, 1.2, (0, 0, -1), 'copper')
    m.slab(name + '_end', (0, -8.2, 0), (0, -9.2, 0), 1.6, 1.1, (0, 0, -1), 'copper')
    m.slab(name + '_neck', (0, 2.6, 0), (0, -1.2, 0), .8, .6, (0, 0, -1), 'silver', 'silver_deep')
    m.slab(name + '_hand', (0, 4.2, -.1), (0, 2.4, 0), 3.2, .6, (0, 0, -1), 'silver', 'silver_deep')
    for i in range(4):
        x = (i - 1.5) * .95
        m.slab(f'{name}_p{i}', (x, 7.4, -.35), (x, 4.0, -.1), .52, .5, (0, 0, -1), 'silver', 'silver_deep')
        m.slab(f'{name}_t{i}', (x * .97, 9.0 - .2 * (i % 3), -.1), (x, 7.3, -.35), .36, .36, (0, 0, -1), 'silver')


def knife(m, name='knife'):
    m.slab(name + '_grip', (0, -1.6, 0), (0, -8.6, 0), 1.45, .95, (0, 0, -1), 'bone', 'bone_old')
    m.slab(name + '_ring', (0, -1.0, 0), (0, -2.0, 0), 1.8, 1.2, (0, 0, -1), 'copper')
    m.slab(name + '_end', (0, -8.2, 0), (0, -9.2, 0), 1.7, 1.1, (0, 0, -1), 'copper')
    m.slab(name + '_blade', (.15, 6.6, 0), (.15, -1.2, 0), 2.1, .4, (0, 0, -1), 'steel', 'silver')
    m.slab(name + '_tip', (-.15, 8.6, 0), (.05, 6.4, 0), 1.5, .36, (0, 0, -1), 'steel', 'silver')
    m.slab(name + '_point', (-.5, 9.5, 0), (-.25, 8.4, 0), .8, .3, (0, 0, -1), 'steel', 'silver')
    for i in range(6):                                                                          # it saws
        m.slab(f'{name}_saw{i}', (1.4, 5.8 - i * 1.05, 0), (1.0, 5.3 - i * 1.05, 0), .55, .3, (0, 0, -1), 'silver')


@model
def fork_():
    m = Thing('a fork, 18 long, prongs up. Pivot 8,8,8')
    with m.turned(place((0, 8, 0))):
        fork(m)
    return m


@model
def knife_():
    m = Thing('a table knife, 18 long, point up. Pivot 8,8,8')
    with m.turned(place((0, 8, 0))):
        knife(m)
    return m


@model
def cutlery():
    m = Thing('fork and knife crossed, 17 wide: you are on the menu. Pivot 8,8,8')
    with m.turned(place((0, 8, .5), z=38)):
        fork(m)
    with m.turned(place((0, 8, -.6), z=-38)):
        knife(m)
    return m


def _patch(kind):
    def made():
        m = Thing(f'a patch of cloth, 12 wide, sewn on: Adapt to {kind}. Standing, its face to the front. Pivot 8,8,8')
        n = 4
        z = lambda x, y: .045 * (x * x) + .02 * (y * y)
        for i in range(n):
            for j in range(n):
                x0, x1, y1, y0 = 6 - i * 3, 3 - i * 3, 14 - j * 3, 11 - j * 3
                cx, cy = (x0 + x1) / 2, (y0 + y1) / 2 - 8
                m.panel(f'c{i}{j}', (cx, cy + 8, z(cx, cy)), (0, 1, .04 * cy), (.09 * cx, .04 * cy, -1), 3.15, 3.1, ('@patch_' + kind, i / n, j / n, (i + 1) / n, (j + 1) / n), 'rag')
        for side in range(4):                                                                   # stitches, none like the other
            for k in range(4):
                t = -4.1 + k * 2.7
                a = .5 * math.sin(k * 7 + side * 3)
                x, y, d = ((t, 5.5, (a, 1.5, 0)), (5.5, t, (1.5, a, 0)), (t, -5.5, (a, 1.5, 0)), (-5.5, t, (1.5, a, 0)))[side]
                d = V(d) * .62
                m.slab(f's{side}{k}', V((x, y + 8, z(x, y) - .45)) + d, V((x, y + 8, z(x, y) - .45)) - d, .42, .42, (0, 0, -1), 'linen')
        m.thread('end', [(-5.4, 2.2, 1.0), (-6.6, 1.6, .6), (-7.0, .2, .9), (-6.6, -.9, 1.2)], .34, 'linen')
        return m
    named('patch_' + kind, made)


for _k in ('water', 'cold', 'heat', 'dark', 'heights'):
    _patch(_k)


# ------------------------------------------------------------------ what a Tramp finds

@model
def fish_bone():
    m = Thing('what is left of a fish, 15 long, its head to the left. Pivot 8,8,8')
    spine = [(5.0, 8.2, 0), (2.4, 8.7, 0), (-.6, 8.8, 0), (-3.4, 8.4, 0), (-5.6, 7.8, 0)]
    m.thread('spine', spine, lambda t: .8 - .35 * t, 'bone')
    for i in range(6):
        x, long = 3.6 - i * 1.55, 3.3 - .38 * i
        y = 8.6 - .02 * i * i
        for s in (-1, 1):
            m.slab(f'rib{i}{s}', (x, y, 0), (x - 1.1, y + s * long, .2 * (i % 2)), .5, .4, (0, 0, -1), 'bone')
    ball(m, 'head', (6.2, 8.1, 0), 2.0, 'bone', 7, 4, .06, 4)
    m.panel('eye', (6.4, 8.8, -1.95), (0, 1, 0), (0, .1, -1), 1.1, 1.1, 'pitch')
    m.panel('eye_b', (6.4, 8.8, 1.95), (0, 1, 0), (0, .1, 1), 1.1, 1.1, 'pitch')
    m.slab('jaw', (6.8, 6.7, 0), (8.7, 7.4, 0), .9, 1.2, (0, 0, -1), 'bone_old')
    for s in (-1, 1):
        m.slab(f'fin{s}', (-5.4, 7.8, 0), (-7.8, 7.8 + s * 2.6, 0), .9, .35, (0, 0, -1), 'bone_old')
        m.slab(f'fin_b{s}', (-5.6, 7.8, 0), (-7.4, 7.8 + s * 1.2, 0), .7, .3, (0, 0, -1), 'bone_old')
    return m


@model
def apple_core():
    m = Thing('an apple core, 9 high. Pivot 8,8,8')
    lathe(m, 'core', [(1.2, 11.6), (2.7, 10.9), (1.6, 9.4), (1.15, 8.0), (1.5, 6.4), (2.6, 5.2), (1.4, 4.4)], 'crumb', 8, dent=lambda i, s: 1 + .12 * math.sin(s * 2.3 + i))
    for y, r, look in ((11.35, 2.75, 'apple'), (4.95, 2.6, 'apple')):
        lathe(m, f'skin{y}', [(1.1, y + .5), (r, y - .15), (r * .93, y - .75)], look, 8)
    m.slab('stalk', (.7, 13.8, .1), (0, 11.4, 0), .5, .5, (0, 0, -1), 'wood_dark')
    m.blade('leaf', (.4, 12.8, 0), (3.2, 13.9, -.3), 1.7, (0, .7, -.7), 'herb', bend=.5, parts=2, thick=.2, edge='herb')
    for i, a in enumerate((0, 2.2, 4.1)):
        m.panel(f'seed{i}', (1.25 * math.cos(a), 7.6 + i * .5, 1.25 * math.sin(a)), (0, 1, 0), (math.cos(a), 0, math.sin(a)), .55, 1.0, 'wood_dark')
    return m


def loaf(m, bitten=False):
    rows = [(.8, 11.9), (2.9, 11.3), (4.1, 9.7), (4.5, 7.9), (4.1, 6.1), (2.9, 4.8), (.8, 4.4)]
    with m.turned(place((0, 0, 0), about=(0, 8, 0), z=90)):
        lathe(m, 'loaf', [(r * .92, 8 + (y - 8.3) * 2.0) for r, y in rows], 'crust', 9, squash=.78, dent=lambda i, s: 1 + .05 * math.sin(s * 3 + i * 2))
        lid(m, 'cut', (0, 15.15, 0), .8, 'crust', segs=9)
        lid(m, 'cut_b', (0, .25, 0), .8, 'crust', (0, -1, 0), 9)


@model
def heel():
    m = Thing('the heel of a loaf, torn off, 9 wide. Pivot 8,8,8')
    lathe(m, 'crust', [(1.8, 12.6), (3.9, 11.6), (4.6, 9.4), (4.4, 7.0)], 'crust', 9, squash=.85, dent=lambda i, s: 1 + .06 * math.sin(s * 2 + i))
    lid(m, 'top', (0, 12.6, 0), 1.9, 'crust', segs=9)
    for i in range(9):                                                                          # torn, not cut
        a = TAU * i / 9
        ball(m, f'tear{i}', (2.7 * math.cos(a), 6.7 + .7 * math.sin(i * 2.4), 2.3 * math.sin(a)), 1.5, 'crumb', 6, 3)
    ball(m, 'middle', (0, 6.8, 0), 2.6, 'crumb', 7, 3)
    return m


@model
def jar():
    m = Thing('a corked jar with something rare in it, 11 high: an ingredient. .seeThrough(). Pivot 8,8,8')
    lathe(m, 'glass', [(2.0, 11.4), (2.2, 10.6), (3.6, 9.4), (3.9, 7.0), (3.8, 4.2), (3.0, 3.2)], 'glass', 9)
    lathe(m, 'rim', [(2.35, 11.9), (2.5, 11.4), (2.2, 10.9)], 'glass', 9)
    lathe(m, 'cork', [(1.7, 13.4), (1.95, 12.6), (1.85, 11.2)], 'wood', 8)
    lid(m, 'cork_top', (0, 13.4, 0), 1.7, 'wood', segs=8)
    lid(m, 'base', (0, 3.2, 0), 3.0, 'glass', (0, -1, 0), 9)
    lathe(m, 'inside', [(2.2, 8.6), (3.2, 8.0), (3.3, 5.2), (2.4, 3.6)], 'ember', 8, dent=lambda i, s: 1 + .08 * math.sin(s * 3 + i * 2))
    lid(m, 'inside_top', (0, 8.6, 0), 2.3, 'gold', segs=8)
    m.panel('label', (0, 6.4, -4.05), (.06, 1, 0), (0, 0, -1), 4.2, 3.0, '@label', None)
    m.thread('string', [(1.9, 10.9, -1.2), (.4, 10.6, -2.4), (-1.2, 10.9, -1.9)], .4, 'rag')
    return m


# ------------------------------------------------------------------ what goes down in a Binge

@model
def food_bread():
    m = Thing('a loaf, 14 long. Pivot 8,8,8')
    loaf(m)
    for i in range(3):
        for k, (z0, z1, y0, y1) in enumerate(((-1.9, -.6, 11.25, 11.7), (-.6, .7, 11.7, 11.7), (.7, 1.9, 11.7, 11.25))):        # scored, bent over its back
            m.slab(f'cut{i}{k}', (4.3 - i * 3.4 - z0 * .5, y0, z0), (4.3 - i * 3.4 - z1 * .5, y1, z1), 1.0, .5, (0, 1, 0), 'crumb')
    return m


@model
def food_apple():
    m = Thing('an apple with a bite out of it, 9 wide. Pivot 8,8,8')
    ball(m, 'apple', (0, 8, 0), 4.2, 'apple', 10, 6, .04, 2, .94)
    for i, (x, y, r) in enumerate(((-2.9, 8.7, 1.7), (-3.1, 7.1, 1.5), (-1.7, 9.2, 1.4))):
        ball(m, f'bite{i}', (x, y, -2.2), r, 'crumb', 7, 4)
    m.slab('stalk', (.5, 13.6, 0), (0, 11.6, 0), .5, .5, (0, 0, -1), 'wood_dark')
    m.blade('leaf', (.2, 12.4, 0), (3.2, 13.4, -.5), 1.8, (0, .7, -.7), 'herb', bend=.5, parts=2, thick=.2, edge='herb')
    return m


@model
def food_leg():
    m = Thing('a roast leg, 14 long, its bone to the left. Pivot 8,8,8')
    with m.turned(place((0, 8, 0), z=62)):
        lathe(m, 'meat', [(.9, 4.4), (1.5, 2.6), (2.8, .2), (3.6, -2.6), (3.3, -5.0), (1.7, -6.6)], 'steak', 9, dent=lambda i, s: 1 + .06 * math.sin(s * 2 + i * 1.7))
        lid(m, 'end', (0, -6.6, 0), 1.7, 'steak', (0, -1, 0), 9)
        m.slab('bone', (0, 7.6, 0), (0, 3.6, 0), .95, .95, (0, 0, -1), 'bone')
        ball(m, 'knob_a', (.75, 7.9, 0), 1.0, 'bone', 6, 3)
        ball(m, 'knob_b', (-.75, 8.0, 0), .95, 'bone', 6, 3)
        for i in range(4):
            m.slab(f'grill{i}', (2.7 - .1 * i, 1.0 - i * 1.7, -2.4), (-2.2, -.2 - i * 1.7, -2.9), .4, .5, (0, 0, -1), 'coal')
    return m


@model
def food_cheese():
    m = Thing('a wedge of cheese with holes, 12 long, its point to the left. Pivot 8,8,8')
    point, wide, y0, y1 = V((6.4, 0, 0)), 4.6, 4.9, 10.4
    for e in (-1, 1):                                                                           # its two sides run together in front
        far = V((-5.4, 0, e * wide))
        m.panel(f'side{e}', (point + far) / 2 + (0, (y0 + y1) / 2, 0), (0, 1, 0), unit((wide, 0, 11.8 * e)), float(np.linalg.norm(point - far)), y1 - y0, '@cheese_side')
    m.panel('top', (.5, y1, 0), (1, 0, 0), (0, 1, 0), wide * 2, 11.8, '@cheese_top')
    m.panel('low', (.5, y0, 0), (1, 0, 0), (0, -1, 0), wide * 2, 11.8, '@cheese_top')
    m.brick('rind', (-6.2, y0 - .15, -wide - .2), (-5.3, y1 + .15, wide + .2), 'crust')
    return m


# ------------------------------------------------------------------ the Gourmet's table

@model
def menu():
    def build(m, f):
        a = (2, 34, 62, 78)[f]
        for e, tag in ((1, 'l'), (-1, 'r')):
            with m.turned(place((0, 8, 1.0), y=e * (90 - a))):
                m.brick(f'cover_{tag}', (0, -7.4, -.35 if e > 0 else -.35), (e * 10.8, 7.4, .35), 'wine_dark', {'south': ('@menu_cover', 1, 0, 0, 1) if e < 0 else ('@menu_cover', 0, 0, 1, 1), 'north': 'wine_dark'})
                m.panel(f'page_{tag}', (e * 5.3, 0, -.55), (0, 1, 0), (0, 0, -1), 9.8, 13.8, ('@menu_page', 0, 0, 1, 1) if e > 0 else ('@menu_page', 1, 0, 0, 1), None)
        m.slab('spine', (0, 15.5, 1.1), (0, .5, 1.1), 1.3, 1.1, (0, 0, -1), 'copper', 'copper_dark')
        m.thread('ribbon', [(0, .8, .8), (.4, -1.2, .4), (-.2, -3.0, .5), (.3, -4.6, .2)], .8, 'wine')
    return frames('the menu: wine-red leather with copper corners, 21 wide when open, its pages to the front. 0 shut, 3 open. .frames(4).smooth(). Pivot 8,8,8', 4, build)


@model
def spoon():
    m = Thing('a silver soup spoon lying level, its bowl to the front, 24 long, full of something with every colour in it. Pivot 8,8,0 = the bowl')
    bowl = []
    for r in range(4):
        k = (1.0, .9, .62, .2)[r]
        bowl.append([V((-3.7 * k * math.sin(TAU * s / 12), 8 - (0, 1.1, 2.0, 2.4)[r], -8 - 5.0 * k * math.cos(TAU * s / 12))) for s in range(12)])
    m.skin('bowl', bowl, 'silver', back='silver_deep')
    m.panel('soup', (0, 7.72, -8), (0, 0, -1), (0, 1, 0), 6.0, 8.2, '@sheen_soup')
    handle = [(0, 7.8, -3.2), (0, 8.8, -1.0), (0, 9.6, 3.0), (0, 9.8, 7.4), (0, 9.3, 11.4)]
    for i in range(4):
        m.slab(f'handle{i}', handle[i], handle[i + 1], (1.1, 1.0, 1.4, 2.2)[i], .7, (0, 1, .1), 'silver', 'silver_deep', ext=.15)
    ball(m, 'end', (0, 9.25, 11.6), 1.25, 'copper', 7, 3, tall=.6)
    return m


@model
def spice_salt():
    m = Thing('a salt shaker, 13 high. .seeThrough(). Pivot 8,8,8')
    lathe(m, 'glass', [(2.3, 10.4), (2.9, 7.4), (3.3, 2.6)], 'glass', 8)
    lathe(m, 'salt', [(2.3, 7.8), (2.8, 6.0), (3.0, 2.8)], 'salt', 8)
    lid(m, 'salt_top', (0, 7.8, 0), 2.3, 'salt', segs=8)
    lid(m, 'foot', (0, 2.6, 0), 3.4, 'silver', (0, -1, 0), 8)
    lathe(m, 'ring', [(2.7, 11.0), (2.75, 10.0)], 'silver', 8)
    lathe(m, 'cap', [(1.0, 13.8), (2.1, 13.0), (2.6, 11.0)], 'silver', 8)
    lid(m, 'cap_top', (0, 13.8, 0), 1.1, 'silver', segs=8)
    for i in range(5):
        a = TAU * i / 5
        m.panel(f'hole{i}', (1.5 * math.cos(a), 13.55, 1.5 * math.sin(a)), (math.sin(a), 0, -math.cos(a)), (.4 * math.cos(a), 1, .4 * math.sin(a)), .5, .5, 'pitch')
    return m


@model
def spice_pepper():
    m = Thing('a pepper mill of turned wood, 17 high. Pivot 8,8,8')
    lathe(m, 'body', [(1.7, 10.6), (2.3, 9.8), (1.6, 8.4), (1.5, 6.6), (2.2, 4.2), (2.9, 2.0), (3.1, .4), (2.9, -.4)], 'wood', 9)
    lathe(m, 'grinder', [(2.8, -.4), (2.4, -1.4), (1.6, -1.6)], 'steel_dark', 9)
    lid(m, 'low', (0, -1.6, 0), 1.7, 'pepper', (0, -1, 0), 9)
    lathe(m, 'band', [(2.2, 11.2), (2.3, 10.5)], 'copper', 9)
    lathe(m, 'head', [(.9, 15.4), (2.3, 14.7), (2.9, 13.2), (2.5, 11.8), (1.8, 11.1)], 'wood_dark', 9)
    lid(m, 'head_top', (0, 15.4, 0), 1.0, 'wood_dark', segs=9)
    ball(m, 'knob', (0, 16.2, 0), .95, 'copper', 7, 3)
    return m


@model
def spice_ice():
    m = Thing('three cubes of ice, 10 wide. .seeThrough(). Pivot 8,8,8')
    for i, (at, size, t) in enumerate((((1.6, 6.0, .4), 5.0, (18, 24, 6)), ((-2.6, 7.0, -.8), 4.2, (-22, 50, 14)), ((.2, 11.0, -.4), 3.8, (30, 12, -20)))):
        with m.turned(place(at, *t)):
            h = size / 2
            m.brick(f'cube{i}', (-h, -h, -h), (h, h, h), 'ice')
            m.brick(f'heart{i}', (-h * .5, -h * .5, -h * .5), (h * .5, h * .5, h * .5), 'salt')
    return m


@model
def spice_chili():
    m = Thing('a red chili, 14 long, its stalk up. Pivot 8,8,8')
    pts = [(0, 12.0, 0), (.3, 10.4, -.2), (.4, 8.0, -.5), (0, 5.6, -.6), (-.9, 3.4, -.3), (-2.4, 1.8, .2), (-3.9, 1.2, .5)]
    m.tube('fruit', pts, lambda t: 2.15 * (1 - t) ** .55 * min(1, .55 + t * 4) + .12, 'chili', 8, up=(0, 0, 1))
    lathe(m, 'cap', [(.7, 13.4), (1.7, 12.7), (2.1, 11.6)], 'herb', 7, dent=lambda i, s: 1 + .18 * (s % 2) * (i == 2))
    m.thread('stalk', [(0, 13.0, 0), (.5, 14.8, 0), (1.7, 16.0, .2)], .8, 'herb')
    return m


@model
def spice_vinegar():
    m = Thing('a cruet of vinegar, 14 high. .seeThrough(). Pivot 8,8,8')
    lathe(m, 'glass', [(1.1, 12.2), (1.1, 9.6), (2.4, 7.8), (3.5, 5.4), (3.6, 3.0), (2.8, 1.6)], 'glass', 9)
    lathe(m, 'vinegar', [(1.9, 7.6), (3.05, 5.4), (3.2, 3.2), (2.4, 1.9)], '@vinegar', 8)
    lid(m, 'level', (0, 7.6, 0), 1.9, 'gold', segs=8)
    lid(m, 'foot', (0, 1.6, 0), 2.8, 'glass', (0, -1, 0), 9)
    lathe(m, 'lip', [(1.7, 12.9), (1.4, 12.4), (1.0, 12.0)], 'glass', 8)
    lathe(m, 'cork', [(.9, 14.6), (1.15, 13.6), (.95, 12.4)], 'wood', 7)
    lid(m, 'cork_top', (0, 14.6, 0), .95, 'wood', segs=7)
    m.arch('ear', [V((2.2, 8.6, 0)), V((4.4, 9.8, 0)), V((5.4, 8.2, 0)), V((4.9, 6.0, 0)), V((3.4, 5.2, 0))], .7, .7, 'glass')
    m.panel('label', (0, 4.4, -3.75), (.04, 1, 0), (0, 0, -1), 3.4, 2.5, '@label')
    return m


@model
def helix():
    m = Thing('a ribbon of light that winds up round a body: 1.5 turns, 24 wide, 34 high. White; play two, the second turned by 180. .unshaded().seeThrough()')
    n = 22
    for i in range(n):
        t0, t1 = i / n, (i + 1) / n
        p = [V((12 * (1 - .18 * t) * math.cos(t * 1.5 * TAU), 1.5 + 32 * t, 12 * (1 - .18 * t) * math.sin(t * 1.5 * TAU))) for t in (t0, t1)]
        mid = (p[0] + p[1]) / 2
        m.panel(f'r{i}', mid, p[1] - p[0], unit((mid[0], 0, mid[2])), 4.8 * math.sin(math.pi * min(1, (t0 + t1) / 2 * 1.04 + .06)) ** .6 + .4, float(np.linalg.norm(p[1] - p[0])) * 1.06,
                ('@ribbon', 0, 1 - (i % 4 + 1) / 4, 1, 1 - i % 4 / 4), ('@ribbon', 1, 1 - (i % 4 + 1) / 4, 0, 1 - i % 4 / 4))
    return m


@model
def comma():
    m = Thing('half of a round of two, 1 block wide, flat on the ground. White; play two, the second turned by 180. .unshaded().seeThrough()')
    m.panel('half', (0, .1, 0), (0, 0, -1), (0, 1, 0), 16, 16, '@comma', ('@comma', 1, 0, 0, 1))
    return m


@model
def spiral():
    m = Thing('a spiral, 1 block, standing: a head that turns. White. .unshaded().seeThrough(). Pivot 8,8,8')
    m.stand('spiral', '@spiral', (0, 8, 0), 16, 16)
    return m


@model
def cloche():
    m = Thing('a silver dome with a copper knob, 15 wide, 10 high: it stands on the platter. Pivot 8,0,8; lift it with up')
    lathe(m, 'dome', [(1.6, 9.0), (4.2, 8.4), (6.0, 6.8), (7.0, 4.4), (7.3, 1.8)], '@dome', 14)
    lid(m, 'crown', (0, 9.0, 0), 1.8, 'silver', segs=8)
    lathe(m, 'rim', [(7.35, 2.2), (7.7, 1.7), (7.7, 1.1)], 'copper', 14)
    lathe(m, 'inside', [(7.1, 1.4), (6.6, 4.2), (4.0, 7.6)], 'silver_deep', 12)
    lathe(m, 'neck', [(.6, 10.2), (1.1, 9.4), (1.5, 8.9)], 'copper', 8)
    ball(m, 'knob', (0, 10.9, 0), 1.15, 'copper', 8, 4)
    return m


def tray(m, r=9.2, y=.7, look='silver', low='silver_deep', rim='silver', segs=16, floor='@tray_floor'):
    lathe(m, 'well', [(r * .70, y - .05), (r * .72, y - .3)], look, segs)
    m.panel('floor', (0, y - .16, 0), (0, 0, -1), (0, 1, 0), r * 1.52, r * 1.52, floor, floor)
    for k, (r0, r1, y0, y1, pic) in enumerate(((.70, .92, .02, .52, look), (.92, 1.0, .52, .62, rim))):      # the brim, going up to its edge
        for i in range(segs):
            a = TAU * (i + .5) / segs
            out = V((math.sin(a), 0, -math.cos(a)))
            p, q = out * r * r0 + (0, y + y0 - .2, 0), out * r * r1 + (0, y + y1 - .2, 0)
            m.panel(f'brim{k}_{i}', (p + q) / 2, q - p, V((0, 1, 0)) - out * .2, 2 * r * r1 * math.tan(math.pi / segs) * 1.03, float(np.linalg.norm(q - p)) * 1.04, pic, low, .25, pic)


@model
def platter():
    m = Thing('a silver platter, 18 wide. The cloche stands on it at the same pivot')
    tray(m)
    for e in (-1, 1):
        m.arch(f'ear{e}', [V((e * 8.6, 1.0, -2.2)), V((e * 10.8, 1.5, -1.4)), V((e * 10.8, 1.5, 1.4)), V((e * 8.6, 1.0, 2.2))], .7, .7, 'copper', normal=(0, 1, 0))
    return m


@model
def curl():
    m = Thing('a line of steam or of smell, 24 high, winding by itself (its picture moves). White: tint it. .unshaded().seeThrough()')
    for i in range(2):
        with m.turned(place(y=20 + 90 * i)):
            m.panel(f's{i}', (0, 12, 0), (0, 1, 0), (0, 0, -1), 9, 24, '@curl', '@curl')
    return m
