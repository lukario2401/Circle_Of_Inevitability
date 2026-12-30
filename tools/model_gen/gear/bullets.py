"""The special bullets: one 3D cartridge each, as an item, as the model that flies when it is thrown by hand, and as a small picture for lists.

    python3 tools/model_gen/gear/bullets.py [--only poison,putrid] [--look DIR]

How they look is what "Lord of the Mysteries 2: Circle of Inevitability", chapter 716, says of them, where it says anything.
A new one: a function below that builds it (t: 0..1 through its animation), and a line in SPECIAL. Its colours in the revolver are in BULLETS of
revolver.py under the same short name, and in client/revolver/RevolverLooks.
"""
import argparse
import json
import math
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from gear_kit import ASSETS, NS, Gear, Mat, clouds, render, rgb, round_view, sheet, speckle, turned
from revolver import BLOOD, BRASS, COPPER, LEAD, ROT, SILVER, SPORE, STARLIGHT, VENOM, WANING, WOMBWOOD, WORN

CASE = BRASS.but(along='y', rough=.10)
AGED = Mat(['2a1c0e', '432d16', '5f4220', '7d5a2d', '9b753f', 'b99258', 'd8b983'], 'brushed', .16, .26, .5, .48, along='y')
NIGHT = Mat(['0a0d1c', '111630', '1a2247', '263061', '37447f', '5262a3', '8493cc'], 'brushed', .10, .30, .5, .46, along='y')
SOOTY = Mat(['0a0d0c', '121716', '1b2321', '27312e', '36433f', '4a5a54', '6c7f77'], 'brushed', .14, .30, .5, .46, along='y')
DULL = Mat(['453f33', '554e40', '655d4d', '746c5b', '827a69', '908877', '9c9585'], 'cast', .10, .04, .38, .52)
VERDIGRIS = Mat(['1c1d10', '2f3118', '474a22', '5d6b35', '6f8a52', '86a878', 'a9c6a0'], 'cast', .62, .12, .5, .44)
ROTTEN = Mat(['120d06', '1e160a', '2c2110', '3b2f17', '4d4020'], 'cast', .5, .1, .5, .4)
SOIL = Mat(['1d120a', '2b1b10', '3a2617', '4b3320', '5f432b', '77583a'], 'cast', .55, .12, .5, .5)
BLANK = Mat(['000000'], 'none', 0, 0, 0, 0, alpha=0)

TOP = 13.9                                                                         # how high a cartridge is
FRAMES = 8


def around(c):
    """Where every pixel of a side is on the cartridge: how far round (0..1) and how high."""
    return (np.arctan2(c.world[..., 0], c.world[..., 2]) / math.tau) % 1, c.world[..., 1]


def put(c, where, colour, alpha=None):
    c.px[where, :3] = rgb(colour)[:3]
    if alpha is not None:
        c.px[where, 3] = alpha


def shell(p, apothem, lo, hi, fn, glow=15, sides=8, first=0.0):
    """A see-through skin over the cartridge on which fn(canvas, round, height) paints: engraved light, veins, holes."""
    for b in p.prism('y', (0, 0), apothem, lo, hi, BLANK.but(glow=glow), sides=sides, caps=(False, False), first=first):
        b.ghost = True
        b.draw(('east', 'west'), lambda c: fn(c, *around(c)))


def bent(p, frm, to, mat, tip, yaw, hinge):
    """A box drawn on the front side (+z), tipped at its hinge and then carried round the cartridge."""
    hinge = np.array(hinge, float)
    away = turned(0, yaw, 0) @ hinge
    return p.box(np.array(frm) + away - hinge, np.array(to) + away - hinge, mat, turn=(tip, yaw, 0), about=away)


def plane(p, at, yaw, wide, lo, hi, fn, glow=15):
    """A flat picture standing upright, seen from both sides: fn(canvas, x -1..1, y 0..1 from below)."""
    x, z = at
    b = p.box((x - wide / 2, lo, z - .01), (x + wide / 2, hi, z + .01), BLANK.but(glow=glow), turn=(0, yaw, 0), about=(x, 0, z), only=('north', 'south'))

    def draw(c):
        u, v = np.meshgrid((np.arange(c.w) + .5) / c.w * 2 - 1, 1 - (np.arange(c.h) + .5) / c.h)
        fn(c, u if c.face == 'south' else -u, v)
    b.ghost = True
    b.draw(('north', 'south'), draw)


def cartridge(p, case, nose, rim=None, crimp=None, primer=COPPER, steps=((1.92, 9.2, 11.2, 0), (1.62, 11.15, 12.45, .07), (1.16, 12.4, 13.35, .14), (.62, 13.3, TOP, .2))):
    rim = rim or case
    p.prism('y', (0, 0), 2.45, 0, .95, rim)
    p.prism('y', (0, 0), 1.9, .9, 1.4, case.but(tone=.2), caps=(False, False))
    p.prism('y', (0, 0), 2.18, 1.35, 9.0, case)
    p.prism('y', (0, 0), 2.02, 8.95, 9.4, crimp or case.but(tone=.3), caps=(False, True))
    for apothem, lo, hi, lighter in steps:
        p.prism('y', (0, 0), apothem, lo, hi, nose.but(tone=min(.95, nose.tone + lighter)))
    p.box((-.8, -.05, -.8), (.8, .1, .8), primer, only=('down',))


def beat(t):
    """A heart: two knocks, then rest."""
    return max(math.exp(-((t - .12) / .07) ** 2), .75 * math.exp(-((t - .36) / .08) ** 2))


# ---- the seven

def life(p, t):
    """Dark red glass in black claws; what it drinks runs down the casing in veins and knocks like a heart."""
    b = beat(t)
    cartridge(p, AGED, BLOOD.but(tone=.36 + .20 * b, glow=11), rim=AGED.but(tone=.34), crimp=SOOTY)
    for i in range(4):                                                             # the claws that hold the glass
        a = 90 * i
        p.box((-.34, 9.0, 1.86), (.34, 11.5, 2.3), SOOTY.but(tone=.62), turn=(0, a, 0), about=(0, 0, 0))
        bent(p, (-.27, 11.2, 1.72), (.27, 13.0, 2.08), SOOTY.but(tone=.66), -24, a, (0, 11.3, 1.95))

    def veins(c, a, y):
        drop = (9.0 - y) / 7.6
        for k in range(4):
            line = (k / 4 + .055 * np.sin(y * 1.35 + k * 2.1) + .02 * np.sin(y * 3.1 + k)) % 1
            off = np.abs((a - line + .5) % 1 - .5)
            on = (off < .026) & (y > 2.0 + 1.3 * (k % 2))
            bright = b > .45 and True
            near = np.abs(drop - (t * 1.6 - .15)) < .16                             # a gulp on its way down
            put(c, on, 'd42a3c' if bright else 'a81a2c', 255)
            put(c, on & near, 'ff8a86', 255)
    shell(p, 2.23, 1.5, 9.0, veins, glow=12)


def implosion(p, t):
    """"Radiated a brilliant starlight": a night-blue casing full of stars, and in its open nose one that everything falls into."""
    pulse = .5 + .5 * math.cos(t * math.tau)
    cartridge(p, NIGHT, NIGHT, rim=SILVER, crimp=SILVER, steps=((1.75, 9.2, 9.75, .1),))
    core = STARLIGHT.but(tone=.70 + .2 * pulse, glow=15)
    p.prism('y', (0, 0), .78, 10.15, 12.15, core)
    p.box((-.5, 9.85, -.5), (.5, 12.45, .5), core)
    for i in range(4):                                                             # ribs bent in over it
        a = 45 + 90 * i
        p.box((-.26, 9.3, 1.55), (.26, 11.5, 1.95), SILVER, turn=(0, a, 0), about=(0, 0, 0))
        bent(p, (-.24, 11.3, 1.52), (.24, 13.45, 1.88), SILVER.but(tone=.68), -40, a, (0, 11.45, 1.75))
    p.prism('y', (0, 0), .5, 12.95, TOP, SILVER.but(tone=.75))

    rng = np.random.default_rng(716)
    stars = [(rng.random(), rng.uniform(1.9, 8.6), rng.random(), rng.random() < .3) for _ in range(22)]

    def night(c, a, y):
        for at, high, phase, big in stars:
            light = .5 + .5 * math.cos((t + phase) * math.tau)
            du, dy = ((a - at + .5) % 1 - .5) * 13.6, y - high
            tone = 'ffffff' if light > .66 else 'b9cbff' if light > .3 else '6f80c8'
            put(c, (np.abs(du) < .18) & (np.abs(dy) < .18), tone, 255)
            if big and light > .5:
                put(c, ((np.abs(du) < .5) & (np.abs(dy) < .18)) | ((np.abs(du) < .18) & (np.abs(dy) < .5)), '9fb4ff', 255)
                put(c, (np.abs(du) < .18) & (np.abs(dy) < .18), 'ffffff', 255)
    shell(p, 2.23, 1.5, 8.95, night)

    def flare(c, x, y):
        y = y * 2 - 1
        r = np.hypot(x, y)
        ray = np.clip(.115 * (1 + .35 * pulse) / (np.minimum(np.abs(x), np.abs(y)) + .05) - .55, 0, 1) * np.clip(1.02 + .1 * pulse - r, 0, 1) * 1.7
        a = np.clip(ray, 0, 1)
        on = a > .30
        put(c, on, '8fa8ff', 255)
        put(c, a > .5, 'cfdbff', 255)
        put(c, a > .78, 'ffffff', 255)
    for yaw in (-24, 66):                                                          # the first looks out of the slot
        plane(p, (0, 0), yaw, 9.6, 11.15 - 4.8, 11.15 + 4.8, flare)


def impregnating(p, t):
    """"It looked normal", and light, "as if made of wood or soil": plain brass round a nose of wood, with one green shoot nobody looks for."""
    cartridge(p, CASE, WOMBWOOD, crimp=SOIL, primer=COPPER)

    def earth(c, a, y):                                                            # crumbs of soil where the nose sits in the brass
        put(c, y < 9.62 + .45 * clouds(c.world, 1.1, 5), '3a2617', 255)
        put(c, (y < 9.55) & (speckle(c.world, (.34, .34, .34), 3) > .6), '5f432b', 255)
    shell(p, 1.98, 9.38, 10.3, earth, glow=0)
    LEAF = Mat(['24461c', '37682a', '4f8c3a', '74b352', 'a3d57c'], 'cast', .2, .3, .2, .55)
    p.box((.35, 9.35, 1.9), (.62, 10.7, 2.15), LEAF.but(tone=.4))
    p.box((.4, 10.55, 1.85), (1.45, 11.05, 2.2), LEAF, turn=(0, 0, 28), about=(.5, 10.7, 2.0))
    p.box((-.5, 10.45, 1.85), (.5, 10.9, 2.2), LEAF.but(tone=.7), turn=(0, 0, -30), about=(.45, 10.6, 2.0))


def poison(p, t):
    """"A luminous tip": venom behind dark glass, brightest at the point; snake scales on the brass."""
    pulse = .5 + .5 * math.sin(t * math.tau)
    dark = VENOM.but(ramp=['12200a', '1c3110', '2a4716', '3c631c', '528324', '6fa62c'], tone=.45, glow=6)
    bright = VENOM.but(tone=.62 + .16 * pulse, glow=15)
    cartridge(p, CASE.but(tone=.50), dark, crimp=SOOTY, steps=((1.92, 9.2, 10.9, 0),))
    p.prism('y', (0, 0), 1.72, 10.85, 11.9, bright.but(tone=.42 + .12 * pulse))
    p.prism('y', (0, 0), 1.4, 11.85, 12.8, bright.but(tone=.6 + .14 * pulse))
    p.prism('y', (0, 0), .95, 12.75, 13.5, bright.but(tone=.78 + .1 * pulse))
    p.prism('y', (0, 0), .5, 13.45, TOP + .1, bright.but(tone=.95))

    def scales(c, a, y):
        row = np.floor((y - 1.6) / 1.22)
        u, v = (a * 8 + .5 * (row % 2)) % 1 - .5, ((y - 1.6) / 1.22) % 1
        edge = np.abs(np.abs(u) * 2 - v)
        put(c, (edge < .24) & (y > 1.6) & (y < 8.0), '5a4110', 255)
    shell(p, 2.21, 1.5, 8.9, scales, glow=0)

    rng = np.random.default_rng(9)
    drops = [(rng.random(), rng.random()) for _ in range(9)]

    def bubbles(c, a, y):
        for at, phase in drops:
            up = 9.5 + 1.35 * ((t + phase) % 1)
            put(c, (np.abs((a - at + .5) % 1 - .5) * 12 < .19) & (np.abs(y - up) < .19), 'dcff5a', 255)
    shell(p, 1.97, 9.4, 10.9, bubbles)


def putrid(p, t):
    """"Appeared to be corroded by potent acid": the casing eaten through to rot, slime running out of the nose."""
    n = len(p.boxes)
    cartridge(p, VERDIGRIS, ROT, rim=VERDIGRIS.but(tone=.36), crimp=ROTTEN, primer=ROTTEN)
    p.prism('y', (0, 0), 1.8, 1.2, 9.0, ROTTEN, caps=(False, False))

    def eaten(c):
        a, y = around(c)
        hole = clouds(c.world + 9, 1.55, 31) + .25 * speckle(c.world, (.34, .34, .34), 8)
        put(c, (hole > .66) & (hole <= .76), '1c1d10')
        c.px[(hole > .76) & (y > 1.6) & (y < 8.8), 3] = 0
    for b in p.boxes[n + 4 * 2:n + 4 * 3]:                                          # the long part of the casing
        b.ghost = True
        b.draw(('east', 'west'), eaten)

    def pits(c, a, y):
        put(c, speckle(c.world, (.34, .34, .34), 77) > .84, '26220c', 255)
    shell(p, 1.95, 9.4, 11.2, pits, glow=0)

    slime = SPORE.but(glow=8)
    rng = np.random.default_rng(12)
    for i in range(6):                                                             # it runs down, and now and then a drop lets go
        a, long = 60 * i + rng.uniform(-14, 14), rng.uniform(1.6, 5.2)
        low = 9.5 - long - .35 * math.sin((t + i / 6) * math.tau)
        p.box((-.3, low, 2.02), (.3, 9.75, 2.42), slime, turn=(0, a, 0), about=(0, 0, 0))
        p.box((-.44, low - .3, 1.98), (.44, low + .55, 2.6), slime.but(tone=.66), turn=(0, a, 0), about=(0, 0, 0))
    p.prism('y', (0, 0), 2.1, 9.3, 9.95, slime.but(tone=.4), caps=(False, True))


def weakening(p, t):
    """"Flickered with a dark green light", and burnt in dark green flames when it was fired: a sooty round that never stops smouldering."""
    cartridge(p, SOOTY, SOOTY.but(tone=.34), crimp=WANING.but(tone=.4, glow=9))

    def cracks(c, a, y):
        for k in range(5):
            line = (k / 5 + .05 * np.sin(y * 2.3 + k * 1.7) + .03 * np.sin(y * 5 + k)) % 1
            on = np.abs((a - line + .5) % 1 - .5) < .02
            lit = .5 + .5 * np.sin((t - y / 6 + k / 5) * math.tau)
            put(c, on & (y > 3 + k % 3), '1a6b3f', 255)
            put(c, on & (y > 3 + k % 3) & (lit > .7), '43b878', 255)
    shell(p, 2.23, 1.5, 9.0, cracks)
    shell(p, 1.97, 9.4, 11.2, cracks)

    def flame(seed, high):
        def draw(c, x, y):
            sway = .22 * np.sin((y * 1.3 - t + seed * .37) * math.tau) * y
            width = np.clip(.95 * (1 - (y / high) ** 1.4), 0, 1) * (.72 + .28 * np.sin((y * 2.2 - t * 2 + seed * .61) * math.tau))
            d = np.abs(x - sway)
            on = (d < width) & (y < high)
            put(c, on, '0c3a23', 255)
            put(c, (d < width * .66) & (y < high * .86), '1a7040', 255)
            put(c, (d < width * .30) & (y < high * .58), '43b878', 255)
        return draw
    for i in range(6):
        a = math.tau * (i + .5) / 6
        high = .72 + .28 * (.5 + .5 * math.sin((t + i * .29) * math.tau))
        plane(p, (2.42 * math.sin(a), 2.42 * math.cos(a)), math.degrees(a), 2.7, 7.6, 15.2, flame(i, high))


def deprivation(p, t):
    """"A faint luster, as if it had been matted many times": whatever was engraved here has been ground away, and the nose is hollow."""
    cartridge(p, DULL, WORN, rim=DULL.but(tone=.46), crimp=DULL.but(tone=.30), primer=DULL.but(tone=.6),
              steps=((1.92, 9.2, 11.2, 0), (1.66, 11.15, 12.3, .03), (1.3, 12.25, 12.95, .05)))
    p.prism('y', (0, 0), .72, 12.9, 12.98, Mat(['050506'], 'none', 0, 0, 0, 0), caps=(False, True))   # nothing in it

    rng = np.random.default_rng(3)
    lines = [(rng.random(), rng.uniform(1.8, 12.0), rng.uniform(-.9, .9), rng.uniform(.6, 1.6), rng.random() < .5) for _ in range(46)]

    def matted(c, a, y):
        for at, high, lean, long, light in lines:
            du, dy = ((a - at + .5) % 1 - .5) * 13.6, y - high
            on = (np.abs(dy - du * lean) < .17) & (np.abs(du) < long)
            put(c, on, '9f9888' if light else '5a5344', 255)
    shell(p, 2.21, 1.5, 8.9, matted, glow=0)
    shell(p, 1.94, 9.4, 11.1, matted, glow=0)

    def sigil(c, a, y):                                                            # what is left of the engraving
        u, v = ((a * 2) % 1 - .5) * 6.8, y - 5.3
        r = np.hypot(u, v)
        put(c, (np.abs(r - 1.55) < .17) & (speckle(c.world, (.34, .34, .34), 21) > .45), '463f32', 255)
        put(c, (np.abs(np.abs(u) - np.abs(v)) < .17) & (r < 1.2) & (speckle(c.world, (.34, .34, .34), 22) > .5), '463f32', 255)
    shell(p, 2.24, 3.4, 7.2, sigil, glow=0)


# short name: the item, how it is built, ticks for each picture of its animation (0: it does not move)
SPECIAL = {
    'life': ('life_drinking_bullet', life, 3),
    'implosion': ('implosion_bullet', implosion, 4),
    'impregnating': ('impregnating_bullet', impregnating, 0),
    'poison': ('poison_bullet', poison, 5),
    'putrid': ('putrid_bullet', putrid, 0),
    'weakening': ('weakening_bullet', weakening, 2),
    'deprivation': ('deprivation_bullet', deprivation, 0),
}

DISPLAY = {
    'ground': {'translation': [0, 3, 0], 'scale': [.5, .5, .5]},
    'fixed': {'rotation': [0, 0, -40], 'scale': [1, 1, 1]},
    'thirdperson_righthand': {'rotation': [70, 0, 0], 'translation': [0, 2.5, 1.5], 'scale': [.42, .42, .42]},
    'thirdperson_lefthand': {'rotation': [70, 0, 0], 'translation': [0, 2.5, 1.5], 'scale': [.42, .42, .42]},
    'firstperson_righthand': {'rotation': [-12, 20, 14], 'translation': [1.5, 3.5, 0], 'scale': [.4, .4, .4]},
    'firstperson_lefthand': {'rotation': [-12, 20, 14], 'translation': [1.5, 3.5, 0], 'scale': [.4, .4, .4]},
}
OFFSET = (8, 8 - TOP / 2, 8)


def build(kind, t=0.0, size=None):
    item, fn, _ = SPECIAL[kind]
    g = Gear(item, 3)
    fn(g.part('bullet'), t)
    return g.paint(size=size)


def animated(kind):
    """The gear, and its pictures one under another. Every frame has the same faces in the same places."""
    ticks = SPECIAL[kind][2]
    if not ticks:
        return build(kind), None
    frames = [build(kind, i / FRAMES, (128, 128)) for i in range(FRAMES)]
    first = frames[0]
    jobs = [(b, f) for b in first.boxes() for f in b.mats]
    w, h = first.image.size
    strip = Image.new('RGBA', (w, h * FRAMES), (0, 0, 0, 0))
    for i, g in enumerate(frames):                                                 # faces are packed by their looks, so each frame is laid out anew as the first
        picture = Image.new('RGBA', (w, h), (0, 0, 0, 0))
        for (b, f), other in zip(jobs, [(b, f) for b in g.boxes() for f in b.mats]):
            x, y, fw, fh = b.spots[f]
            ox, oy, ow, oh = other[0].spots[other[1]]
            picture.paste(g.image.crop((ox, oy, ox + ow, oy + oh)), (x, y))
        strip.paste(picture, (0, h * i))
    return first, strip


def save(kind):
    item, _, ticks = SPECIAL[kind]
    g, strip = animated(kind)
    path = g.save_texture()
    meta = path + '.mcmeta'
    if strip:
        strip.save(path, optimize=True)
        with open(meta, 'w') as f:
            json.dump({'animation': {'frametime': ticks, 'width': g.image.width, 'height': g.image.height}}, f, indent=2)
            f.write('\n')
    elif os.path.exists(meta):
        os.remove(meta)
    n = g.save_item({**DISPLAY, 'gui': g.in_slot(14, 24, -42, size=16.4, offset=OFFSET)}, offset=OFFSET)
    # the one that flies (particles/fx/ModelFx): pictures of its own, for they lie in another atlas
    g.save_texture('textures/model_fx/gear', 'bullet_' + kind)
    with open(os.path.join(ASSETS, f'models/item/{item}.json')) as f:
        model = json.load(f)
    ref = f'{NS}:model_fx/gear/bullet_{kind}'
    model['textures'] = {'0': ref, 'particle': ref}
    for key in ('display', 'gui_light'):
        model.pop(key)
    with open(os.path.join(ASSETS, f'models/model_fx/gear/bullet_{kind}.json'), 'w') as f:
        json.dump(model, f, separators=(',', ':'))
        f.write('\n')
    small(g).save(os.path.join(ASSETS, f'textures/gui/truth/{item}.png'))
    print(item, n, 'boxes, texture', g.image.size, 'x', FRAMES if strip else 1)


def small(g, size=32):
    """A picture for a list: the cartridge leaning as in the slot, cut out."""
    shots = [round_lean(g, back, size * 4) for back in ((0, 0, 0), (255, 255, 255))]
    black, white = (np.asarray(s, float) for s in shots)
    alpha = 1 - (white - black).mean(-1) / 255
    colour = black / np.maximum(alpha, .02)[..., None]
    out = np.concatenate([np.clip(colour, 0, 255), (np.clip(alpha, 0, 1) * 255)[..., None]], -1).astype(np.uint8)
    out = np.asarray(Image.fromarray(out, 'RGBA').resize((size, size), Image.BOX)).copy()
    out[..., 3] = np.where(out[..., 3] > 110, 255, 0)
    return Image.fromarray(out, 'RGBA')


def round_lean(g, back, size, lean=-42, yaw=24, tip=14):
    R = turned(0, 0, lean) @ turned(tip, 0, 0) @ turned(0, yaw, 0)
    quads = [(c @ R.T, spot, R @ n, glow) for c, spot, n, glow in g.quads()]
    pts = np.concatenate([q[0] for q in quads])
    low, high = pts.min(0), pts.max(0)
    mid = (low + high) / 2
    return render([(quads, g.image)], mid + (0, 0, 60), mid, (size, size), ortho=float(max((high - low)[:2]) * 1.02), back=back, smooth=1)


def main():
    a = argparse.ArgumentParser()
    a.add_argument('--only', default=','.join(SPECIAL))
    a.add_argument('--look')
    a = a.parse_args()
    if not a.look:
        for kind in a.only.split(','):
            save(kind)
        return
    os.makedirs(a.look, exist_ok=True)
    pictures = []
    for kind in a.only.split(','):
        for t in (0, .4):
            g = build(kind, t)
            q = g.quads()
            pictures += [round_view(q, g.image, yaw, pitch, (230, 460), smooth=1) for yaw, pitch in ((20, 14), (65, -8))]
        icon = small(g).resize((230, 230), 0)
        card = Image.new('RGB', (230, 460), (139, 139, 139))
        card.paste(icon, (0, 0), icon)
        card.paste(round_lean(g, (139, 139, 139), 230), (0, 230))
        pictures.append(card)
    sheet(pictures, 10).save(os.path.join(a.look, 'bullets.png'))


if __name__ == '__main__':
    main()
