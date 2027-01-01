"""Two stations of the Spirit Forge: the quenching basin (spirit_basin) and the awakening bench (spirit_altar).

    python3 tools/model_gen/spirit_forge/spirit_stations.py                    writes both (block, item, moving parts, textures)
    python3 tools/model_gen/spirit_forge/spirit_stations.py --look DIR [basin|altar]   pictures only

Space: see forge_kit.Station. Seen by the smith who stands in front (at -z) his left hand is +x, his right hand -x.

spirit_basin: a copper lined oak tub under an iron arch. Moving parts
    cradle   the tongs. Turn it by the lean, then move it down by 0 .. LOWER (in that order: it then goes down along the leaning chain)
    chain    made at its full length LOWER: the same turn, then scale y by lowered / LOWER (hide it at 0)
    water    the surface at WATER; move y for the level. Tinted by the code
    sigils   the marks round the rim; shine while a Characteristic is in the water. Tinted by the code
    winch    the drum and its crank: turn about x by WINCH degrees for each unit the cradle goes down
spirit_altar: a slate and walnut desk. Moving parts
    rune_0 .. rune_7   the sign of each rune stone, from the smith's left to his right. Tinted by the code; each has its dull sign in the base
    ring               signs that float round over the bench: turn about y. Tinted by the code
    crystal_left, crystal_right   bob in y and turn about y. Tinted by the code
    cradle             the two horned props the weapon lies on
"""
import argparse
import json
import math
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from forge_kit import (ASSETS, BONE, BRASS, CORES, IRON, NS, PLAYER, STEEL, VEIN, VEINS, WOOD, Gear, Mat, Station, _skin,       # noqa: E402
                       clouds, mix, moved, render, rgb, sheet, speckle, turned, view, write_json)

D = 3                                                                      # pixels a unit: signs of 7 x 7 need it

# ---- the numbers the code needs (client/spirit_forge/StationLooks)

LOWER = 9.5                                                                # how far the basin's cradle goes down
WATER = 9.4                                                                # the surface when the basin is full
HANG = (0, 21.6, 0)                                                        # where the chain leaves the pulley: pivot of cradle and chain
JAWS = (0, 18.5, 0)                                                        # where the tongs hold the blade, cradle up
WINCH = 62                                                                 # degrees the crank turns for a unit of chain
TILT = 33.0                                                                # the altar's desk, degrees
LIE = (0, 14.5, 2.9)                                                      # the middle of the weapon on the altar
LEAN = 35.0                                                                # how far its flat is tipped toward the smith

# how each weapon hangs in the basin: its scale, the point of it (its own units) that lies in JAWS, its turn there (x, y, z; x first, as GearMesh.turn),
# and how much of LOWER it goes down. Point down is a half turn about z; the scythe hangs by its head, blade down, its shaft away to the back
# (so it stops before the shaft meets the rim)
HANGS = {'spirit_dagger': (.55, (0, 3.2, 0), (0, 0, 180), 1), 'spirit_sword': (.47, (0, 3.4, 0), (0, 0, 180), 1), 'spirit_rapier': (.38, (0, 3.6, 0), (0, 0, 180), 1),
         'spirit_katana': (.40, (0, 2.6, 0), (0, 0, 180), 1), 'spirit_spear': (.45, (0, 15, 0), (0, 0, 180), 1), 'spirit_scythe': (.44, (0, 21, 0), (-45, 0, 90), .72)}
# and how large it is on the altar; its middle goes to LIE
LIES = {'spirit_dagger': .6, 'spirit_sword': .5, 'spirit_rapier': .48, 'spirit_katana': .46, 'spirit_spear': .36, 'spirit_scythe': .4}

# ---- materials

OAK = Mat(['1A100A', '2A1A10', '3C2717', '4F3520', '63452B', '785738', '90704C'], 'wood', rough=.17, edge=.16, shade=.5, tone=.5, along='y')
COPPER = Mat(['1D0D09', '35170F', '502416', '6C3420', '86472B', 'A0603C', 'BA8055'], 'cast', rough=.09, edge=.3, shade=.5, tone=.52)
LINING = COPPER.but(tone=.36, shade=.7)
GREEN = [rgb(c)[:3] for c in ('15322E', '204A42', '2F6558', '458371', '649F8B', '88BBA8')]                  # verdigris, dark to light
WET = Mat(['1A1B19', '282A26', '393B35', '4C4E46', '62645A', '7C7E71', '9A9C8D'], 'cast', rough=.2, edge=.2, shade=.55, tone=.5)       # damp limestone
BLACK = IRON.but(ramp=['0E1013', '17191D', '22252A', '2F3339', '40454C', '5A6068', '838A93'], rough=.1, edge=.34, tone=.42)
GEM = Mat(['1E2027', '2C2F38', '3C404B', '4E535F', '626876', '7A8190', '989FAC'], 'cast', rough=.06, edge=.2, shade=.3, tone=.58)           # a rune stone
SLATE = Mat(['0D0F16', '151823', '1F2331', '2A3042', '384056', '4C556E', '6B7590'], 'cast', rough=.05, edge=.25, shade=.5, tone=.4)
DEEP = Mat(['101116', '191B22', '24272F', '32363F', '434852', '59606B', '767E8A'], 'cast', rough=.14, edge=.24, shade=.6, tone=.5)
WALNUT = Mat(['160B08', '24130C', '361E12', '492B1A', '5E3A24', '754B30', '916344'], 'wood', rough=.22, edge=.2, shade=.5, tone=.48, along='x')
VELVET = Mat(['130A20', '1E1032', '2B1847', '3A235D', '4B3174', '61458C', '7D60A6'], 'cloth', rough=.1, edge=.14, shade=.5, tone=.5)
WAX = Mat(['8B7A5A', 'B5A279', 'D4C59C', 'E8DDBB', 'F5EED6', 'FFFBEC'], 'cast', rough=.1, edge=.16, shade=.45, tone=.6)
HORN = Mat(['1C1512', '352821', '584637', '83705A', 'AD9A7F', 'D2C4A8', 'EFE6D0'], 'cast', rough=.1, edge=.2, shade=.45, tone=.5)
PAGES = Mat(['8C7B58', 'B3A27B', 'CFC19B', 'E2D7B6'], 'brushed', rough=.3, edge=.1, shade=.5, tone=.6, along='x')
GLINT = Mat(['5A5A5A', '747474', '909090', 'ACACAC', 'C8C8C8', 'E2E2E2', 'FFFFFF'], 'cast', rough=.25, edge=.35, shade=.0, tone=.5, glow=15).but(tint=VEIN)
MARK = Mat(['FFFFFF'], 'none', glow=15).but(tint=VEIN)                     # what is drawn on it is all there is to see
POOL = Mat(['B0B0B0'], 'none', alpha=150).but(tint=VEIN)
FIRE = Mat(['F07818', 'FFA030', 'FFC850', 'FFE88C', 'FFF8D0'], 'none', glow=15)
IRIS = Mat(['0E2C2C', '1A4A48', '2C6E68', '4FA095', '9BE0CF'], 'cast', rough=.2, edge=.5, tone=.5)
DARK = Mat(['08080A', '0D0D10', '131318'], 'none', shade=.5, tone=.5)

HALO = (120, 120, 120, 90)                                                 # the shine round a sign

# ---- signs of our own. '#' is cut in

RUNES = [  # threshold, eye, mountain, star, moon, key, hourglass, trident
    ['#####', '#   #', '#   #', '# # #', '# # #'], [' ### ', '#   #', '# # #', '#   #', ' ### '], ['  #  ', ' # # ', ' # # ', '#   #', '#####'],
    ['  #  ', '# # #', ' ### ', '# # #', '  #  '], [' ### ', '  ###', '   ##', '  ###', ' ### '], [' ### ', ' # # ', '#####', '  #  ', '  #  '],
    ['#####', ' # # ', '  #  ', ' # # ', '#####'], ['# # #', '# # #', '#####', '  #  ', ' ### '],
]
SIGILS = {  # the basin's, by the side they are on: two moons in front, trident and sunken sun beside them; anchor, hourglass, lozenge at the back
    2: [' ##   ## ', '##  #  ##', '#  ###  #', '##  #  ##', ' ##   ## '], 3: ['#   #   #', '#   #   #', '##  #  ##', ' ####### ', '    #    '],
    1: ['    #    ', '  #   #  ', '#  ###  #', '  #####  ', '#########'], 7: ['    #    ', '  #####  ', '    #    ', '#   #   #', ' ####### '],
    6: [' ####### ', '  #   #  ', '   ###   ', '  #   #  ', ' ####### '], 5: ['    #    ', '   # #   ', '#  # #  #', '   # #   ', '    #    '],
}
LID = ['  #####  ', ' #     # ', '#  ###  #', '#  # #  #', '#  ###  #', ' #     # ', '  #####  ']

# ---- helpers


def angles(M):
    """The turn (x, y, z) a model element needs to be turned by this matrix."""
    return (math.degrees(math.atan2(M[2, 1], M[2, 2])), math.degrees(math.asin(max(-1, min(1, -M[2, 0])))), math.degrees(math.atan2(M[1, 0], M[0, 0])))


def bar(part, a, b, wide, deep, mat, over=0.0, **more):
    """A bar from a to b (x, y, z): 'wide' sideways, 'deep' to the front."""
    a, b = np.array(a, float), np.array(b, float)
    long = np.linalg.norm(b - a)
    y = (b - a) / long
    z = np.array([0, 0, 1.0]) if abs(y[2]) < .9 else np.array([0, 1.0, 0])
    x = np.cross(y, z)
    x /= np.linalg.norm(x)
    M = np.stack([x, y, np.cross(x, y)], 1)
    mid = (a + b) / 2
    return part.box(mid - (wide / 2, long / 2 + over, deep / 2), mid + (wide / 2, long / 2 + over, deep / 2), mat.but(along='y'), turn=angles(M), about=mid, **more)


def path(part, points, wide, deep, mat, over=.12, **more):
    return [bar(part, a, b, wide - .03 * (i % 2), deep - .04 * (i % 2), mat, over, **more) for i, (a, b) in enumerate(zip(points, points[1:]))]


def eight(part, near, far, low, high, mat, sides=range(8), sink=.02, wide=None, **more):
    """The walls of an eight-sided ring: 'near' and 'far' from the middle to its inner and outer face. Side 0 is at +x, 2 the front (-z), 4 at -x, 6 the back.
    Local 'east' is the outside, 'west' the inside."""
    out = []
    for i in sides:
        half = wide / 2 if wide else far * math.tan(math.pi / 8)
        out.append(part.box((near, low + sink * (i % 2), -half), (far, high - sink * (i % 2), half), mat(i) if callable(mat) else mat, turn=(0, 45 * i, 0), about=(0, 0, 0), **more))
    return out


def spot(i, r, y, side=0.0):
    """A point on side i of the ring, 'r' from the middle, 'side' along it."""
    return turned(0, 45 * i, 0) @ np.array([r, y, side])


def sign(rows, colour=(255, 255, 255, 255), x=0, y=0, clear=True, halo=None):
    """A painter that puts a sign on a face: 'clear' wipes the rest of the face, 'halo' is laid round the lines."""
    def fn(c):
        if clear:
            c.px[:] = 0
        on = np.zeros((c.h, c.w), bool)
        for j, row in enumerate(rows):
            for i, ch in enumerate(row):
                if ch == '#' and 0 <= y + j < c.h and 0 <= x + i < c.w:
                    on[y + j, x + i] = True
        if halo:
            near = on.copy()
            near[1:] |= on[:-1]
            near[:-1] |= on[1:]
            near[:, 1:] |= on[:, :-1]
            near[:, :-1] |= on[:, 1:]
            c.px[near] = rgb(halo)
        c.px[on] = rgb(colour) if not isinstance(colour, tuple) or len(colour) == 4 else (*colour, 255)
    return fn


def engraved(rows, x=0, y=0, deep=.62, lip=.16, fill=None):
    """The same sign cut into the material: dark lines with a lit lower edge. 'fill': what has settled in them."""
    def fn(c):
        on = np.zeros((c.h + 2, c.w + 2), bool)
        for j, row in enumerate(rows):
            for i, ch in enumerate(row):
                if ch == '#' and 0 <= y + j < c.h and 0 <= x + i < c.w:
                    on[y + j + 1, x + i + 1] = True
        cut, under = on[1:-1, 1:-1], on[:-2, 1:-1] & ~on[1:-1, 1:-1]
        p = c.px[..., :3].astype(float)
        p[cut] = np.array(rgb(fill)[:3]) if fill else p[cut] * (1 - deep)
        p[under] += (255 - p[under]) * lip
        c.px[..., :3] = np.clip(p, 0, 255)
    return fn


def patina(amount=.5, seed=11, cell=1.7, low=None, rim=False):
    """Verdigris in the corners and in patches; 'low': more of it under this height (drips)."""
    def fn(c):
        n = clouds(c.world, cell, seed) * .75 + speckle(c.world, (1 / D,) * 3, seed + 2) * .25
        n = n + (1 - c.light) * .35 - c.edge * .22
        if rim:                                            # a plate's seams and its outer edge, its middle stays clean
            v, u = np.abs(np.linspace(-1, 1, c.h))[:, None], np.linspace(0, 1, c.w)[None]
            n = n + .42 * v ** 4 + .3 * u ** 5 - .16
        if low is not None:
            streak = clouds(c.world * np.array([1, .18, 1]), .9, seed + 5)
            n = n + np.clip((low - c.world[..., 1]) * .05, -.2, .2) + (streak - .5) * .5
        on = n > 1 - amount
        t = np.clip((n - (1 - amount)) * 2.2 + .25 + c.edge * .3 - (1 - c.light) * .5, 0, .999)
        c.px[on, :3] = np.array(GREEN)[(t[on] * len(GREEN)).astype(int)]
    return fn


def rivets(*at, colour='A9B0B8', shade='15161A'):
    """Nail heads at these spots (0..1 along the face): a lit pixel over a dark one."""
    def fn(c):
        for u, v in at:
            x, y = int(u * (c.w - 1) + .5), int(v * (c.h - 1) + .5)
            c.dot(x, y, colour)
            c.dot(x, y + 1, shade)
    return fn


def octa(part, at, r, lo, hi, axis, mat, **more):
    return part.prism(axis, at, r, lo, hi, mat, sides=8, first=22.5 if axis != 'y' else 0, **more)


# ---- the basin

RIM = (5.65, 11.25, 7.25, 9.6)                                            # the sloping plates: from (far from the middle, high) to (far, high)
GROOVE = 5.25                                                              # the line cut into the lip
INNER, WALL = 4.95, 6.15                                                   # from the middle to the lining and to the outside of the staves


def basin():
    g = Station('spirit_basin', D)
    b = g.part('base')

    # two steps of wet stone
    b.prism('y', (0, 0), 7.75, 0, 1.0, WET, caps=(True, True))
    b.prism('y', (0, 0), 7.1, .9, 1.9, WET.but(tone=.52), caps=(False, True))

    # oak staves, three to a side, no two quite alike
    rng = np.random.default_rng(4)
    for i in range(8):
        half = WALL * math.tan(math.pi / 8)
        for k in range(3):
            w = 2 * half / 3
            z = -half + k * w
            out = WALL + rng.uniform(-.1, .1)
            b.box((INNER + .15, 1.8, z), (out, 10.2, z + w), OAK.but(seed=3 + k + 3 * i, tone=.47 + rng.uniform(-.07, .07)), turn=(0, 45 * i, 0), about=(0, 0, 0),
                  skip=('west', 'down', 'up')).draw('east', stave)
    # copper inside, and the floor
    for w in eight(b, INNER, INNER + .25, 1.6, 10.6, LINING, only=('west',)):
        w.draw('west', patina(.42, low=8.6)).draw('west', waterline)
    b.prism('y', (0, 0), INNER + .2, 1.2, 2.0, LINING.but(tone=.25), caps=(False, True))

    # iron hoops
    for low, high, r in ((3.0, 4.15, WALL + .22), (7.5, 8.65, WALL + .24)):
        for w in eight(b, WALL - .3, r, low, high, BLACK.but(tone=.5), skip=('west',)):
            w.draw('east', rivets((.12, .34), (.88, .34)))
    # the rim: a flat lip with a groove, then copper plates that slope to the outside and carry the sigils
    for w in eight(b, INNER - .2, 5.75, 10.3, 11.3, COPPER, skip=('down',)):
        w.draw('up', patina(.3, 7)).draw('up', groove).draw('west', patina(.4, 9))
    for i in range(8):
        mid, M, long, half = rim_plate(i, -.3)
        p = b.box(mid - (long, .3, half), mid + (long, .3, half), COPPER.but(tone=.56), turn=angles(M), about=mid, skip=('down', 'west'))
        p.draw('up', patina(.24, 21, rim=True))
        if i % 4:
            p.draw('up', on_plate(engraved, SIGILS[i], fill='12231F', lip=.1))
        # a strap over the seam to the next plate
        k = 1 / math.cos(math.pi / 8)
        p0, p1 = np.array([(RIM[0] - .1) * k, RIM[1], 0]), np.array([RIM[2] * k, RIM[3], 0])
        S = turned(0, 45 * i + 22.5, 0) @ turned(0, 0, math.degrees(math.atan2(p1[1] - p0[1], p1[0] - p0[0])))
        at, l = turned(0, 45 * i + 22.5, 0) @ ((p0 + p1) / 2), np.linalg.norm(p1 - p0)
        b.box(at - (l / 2, .35, .36), at + (l / 2, .14, .36), BLACK.but(tone=.4, edge=.2, along='x'), turn=angles(S), about=at, skip=('down',)).draw('up', rivets((.5, .8)))
    for w in eight(b, WALL - .2, 7.0, 9.1, 9.6, COPPER.but(tone=.4), skip=('west',)):
        w.draw('east', patina(.55, 5))

    # the arch over it, wrought iron
    for s in (1, -1):
        b.box((s * 6.95, 1.0, -.75), (s * 8.0, 19.0, .75), BLACK, skip=('down',)).draw(('north', 'south', 'east', 'west'), hammered)
        b.box((s * 6.6, .95, -1.35), (s * 8.25, 2.6, 1.35), BLACK.but(tone=.5))
        b.box((s * 6.5, 9.2, -1.15), (s * 8.2, 11.9, 1.15), BLACK.but(tone=.52)).draw(('north', 'south'), rivets((.5, .2), (.5, .75)))
        b.box((s * 6.8, 18.2, -.95), (s * 8.15, 19.2, .95), BRASS)
        arch = [(s * 7.45, 19.0, 0), (s * 7.05, 20.9, 0), (s * 5.6, 22.5, 0), (s * 3.3, 23.4, 0), (s * .0, 23.65, 0)]
        path(b, arch, .95, 1.3, BLACK)
        # a scroll under each shoulder
        curl = [(s * 6.7, 21.4, 0), (s * 6.3, 20.2, 0), (s * 5.85, 19.3, 0), (s * 5.0, 18.9, 0), (s * 4.15, 19.3, 0), (s * 4.0, 20.25, 0), (s * 4.6, 20.8, 0), (s * 5.15, 20.3, 0)]
        path(b, curl, .62, .66, BLACK.but(tone=.6), over=.1)
    b.box((-.95, 22.9, -.95), (.95, 24.2, .95), BRASS)
    b.box((-.5, 24.1, -.5), (.5, 24.7, .5), BRASS.but(tone=.6))
    for z in (-1.15, .9):                                  # a green stone in the keystone, front and back
        b.box((-.34, 23.2, z), (.34, 23.9, z + .25), IRIS, skip=('up', 'down'))
    # the pulley between two cheeks
    for z in (-.75, .5):
        b.box((-.55, 21.5, z), (.55, 23.0, z + .25), BRASS.but(along='y'))
    octa(b, (0, 22.1), 1.15, -.42, -.16, 'z', BLACK.but(tone=.55))
    octa(b, (0, 22.1), 1.15, .16, .42, 'z', BLACK.but(tone=.55))
    octa(b, (0, 22.1), .8, -.2, .2, 'z', BLACK.but(tone=.35), caps=(False, False))
    # inside the arch the chain runs to the right post, out of a brass eye and down to the winch
    b.box((-6.95, 17.5, -.5), (-5.75, 18.15, .5), BRASS.but(tone=.5))
    links(b, (-6.2, 17.7, 0), (-6.2, 14.4, 0), pitch=1.65)

    medallion(b)
    tap(b)
    return basin_moving(g)


def rim_plate(i, over=0.0):
    """(middle, turn, half its length down the slope, half its width) of the copper plate on side i."""
    M = turned(0, 45 * i, 0) @ turned(0, 0, math.degrees(math.atan2(RIM[3] - RIM[1], RIM[2] - RIM[0])))
    long = math.hypot(RIM[2] - RIM[0], RIM[3] - RIM[1])
    return spot(i, (RIM[0] + RIM[2]) / 2, (RIM[1] + RIM[3]) / 2) + M @ np.array([0, over, 0]), M, long / 2, 6.45 * math.tan(math.pi / 8)


def on_plate(how, rows, **more):
    """A sign in the middle of a rim plate (its 'up' face: across is outward, down is along the side), readable from outside."""
    flat = [''.join(row[-1 - i] for row in rows) for i in range(len(rows[0]))]

    def fn(c):
        how(flat, x=(c.w - len(flat[0])) // 2, y=(c.h - len(flat)) // 2, **more)(c)
    return fn


def stave(c):
    """A dark seam, and the wood wet at the foot and under the rim."""
    c.px[:, 0, :3] = (c.px[:, 0, :3] * .55).astype(np.uint8)
    y = c.world[..., 1]
    wet = np.clip((4.2 - y) / 3 + (clouds(c.world * np.array([1, .3, 1]), .8, 31) - .5) * .9, 0, 1) * .45
    c.px[..., :3] = (c.px[..., :3] * (1 - wet[..., None]) + np.array([14, 22, 24]) * wet[..., None]).astype(np.uint8)
    salt = (clouds(c.world * np.array([1, .22, 1]), .55, 77) > .8) & (y > 4.3) & (y < 9)
    c.px[salt, :3] = (c.px[salt, :3] * .7 + np.array([150, 160, 150]) * .3).astype(np.uint8)


def waterline(c):
    """Lime where the water stood, darkness under it."""
    y = c.world[..., 1]
    ring = (np.abs(y - 9.75 - (clouds(c.world, .8, 3) - .5) * .5) < .19) | ((np.abs(y - 8.2) < .17) & (speckle(c.world, .4, 8) > .5))
    c.px[ring, :3] = (c.px[ring, :3] * .35 + np.array([196, 205, 190]) * .65).astype(np.uint8)
    k = np.clip((9.3 - y) / 9, 0, .75)[..., None]
    c.px[..., :3] = (c.px[..., :3] * (1 - k) + np.array([7, 16, 20]) * k).astype(np.uint8)


def groove(c):
    """A line cut along the middle of the lip (across is outward)."""
    m = c.w // 2
    c.px[:, m, :3] = (c.px[:, m, :3] * .4).astype(np.uint8)


def hammered(c):
    n = clouds(c.world, (1.4, 1.9, 1.4), 19)
    c.px[n > .72, :3] = np.clip(c.px[n > .72, :3].astype(int) + 14, 0, 255).astype(np.uint8)


def links(part, a, b, pitch=1.9):
    """A chain from a to b: links turned flat and on edge by turns."""
    a, b = np.array(a, float), np.array(b, float)
    d = b - a
    count = max(1, round(np.linalg.norm(d) / pitch))
    step = d / count
    y = d / np.linalg.norm(d)
    x = np.cross(y, (0, 0, 1.0))
    for i in range(count):
        p = a + step * i
        bar(part, p - y * .14, p + step * .46 + y * .14, .34, .9, BLACK.but(tone=.66))
        for s in (-1, 1):
            o = x * s * .36
            bar(part, p + step * .46 - y * .08 + o, p + step + y * .08 + o, .34, .34, BLACK.but(tone=.56))


def medallion(b):
    """The eye on the front."""
    r = WALL + .2
    octa(b, (0, 5.85), 2.25, -r - .25, -WALL + .4, 'z', BRASS.but(tone=.46), caps=(True, False))
    octa(b, (0, 5.85), 1.85, -r - .4, -r, 'z', BRASS.but(tone=.3), caps=(True, False))
    lid = BRASS.but(tone=.64)
    for s in (1, -1):
        for t in (1, -1):
            bar(b, (s * 1.75, 5.85, -r - .5), (s * .5, 5.85 + t * .95, -r - .5), .36, .3, lid, over=.1)
        bar(b, (-.6, 5.85 + s * .98, -r - .5), (.6, 5.85 + s * .98, -r - .5), .36, .28, lid)
    octa(b, (0, 5.85), .62, -r - .62, -r - .3, 'z', IRIS, caps=(True, False))
    b.box((-.17, 5.4, -r - .72), (.17, 6.3, -r - .5), DARK)


def tap(b):
    """A brass tap low on the front left."""
    def box(frm, to, mat=BRASS, **more):
        b.box(frm, to, mat, turn=(0, 45, 0), about=(0, 0, 0), **more)
    box((6.2, 4.7, -.6), (6.6, 5.9, .6), BRASS.but(tone=.4))
    box((6.5, 5.0, -.28), (7.9, 5.6, .28), BRASS.but(along='x', tone=.46))
    box((7.0, 4.85, -.42), (7.6, 5.85, .42), BRASS.but(tone=.54))
    box((7.16, 5.8, -.15), (7.44, 6.45, .15))
    box((7.05, 6.4, -.8), (7.55, 6.7, .8), BRASS.but(tone=.6))
    box((7.75, 4.3, -.27), (8.3, 5.45, .27), BRASS.but(tone=.5))
    box((7.68, 4.05, -.34), (8.38, 4.35, .34), BRASS.but(tone=.62))


def basin_moving(g):
    # the winch on the right post: a drum inside, a crank outside
    w = g.part('winch', pivot=(-7.5, 13.9, 0))
    w.prism('x', (13.9, 0), .8, -6.95, -5.2, BLACK.but(tone=.6), caps=(False, False))
    for x in (-5.35, -6.95):
        w.prism('x', (13.9, 0), 1.25, x, x + .3, BRASS, sides=8, first=22.5)
    w.prism('x', (13.9, 0), .5, -8.9, -7.9, BLACK.but(tone=.5))
    bar(w, (-8.65, 13.5, 0), (-8.65, 11.2, 0), .9, .4, BLACK.but(tone=.52))
    w.prism('x', (11.5, 0), .42, -10.9, -8.7, OAK.but(along='x', tone=.6))

    c = g.part('cradle', pivot=HANG)
    M = BLACK.but(tone=.56)
    # a ring, a hinge and two curved arms that close under the guard
    for s in (1, -1):
        bar(c, (s * .42, 20.55, 0), (s * .42, 21.5, 0), .26, .4, M)
        path(c, [(s * .1, 20.35, 0), (s * 1.75, 20.05, 0), (s * 2.55, 19.3, 0), (s * 2.3, 18.55, 0), (s * 1.3, 18.2, 0)], .62, .8, M, over=.1)
        c.box((s * .55, 17.85, -.75), (s * 1.5, 18.55, .75), BRASS.but(tone=.52))
        c.box((s * .5, 18.5, -.55), (s * .95, 18.95, .55), BRASS.but(tone=.62))
        c.box((s * 2.3, 18.8, -.55), (s * 2.75, 19.5, .55), M.but(tone=.64))
    c.box((-.7, 21.3, -.2), (.7, 21.6, .2), M)
    octa(c, (0, 20.35), .58, -.62, .62, 'z', BRASS.but(tone=.6))

    h = g.part('chain', pivot=HANG, item=False)
    links(h, HANG, (0, HANG[1] - LOWER, 0))

    # marks that shine: on the plates, on the inside over the water, and the line along the lip
    s = g.part('sigils', pivot=(0, 11, 0), item=False)
    for i in range(8):
        if i % 4:
            mid, M2, long, half = rim_plate(i, .06)
            s.box(mid - (long, .01, half), mid + (long, .01, half), MARK, turn=angles(M2), about=mid, only=('up',)).draw('up', on_plate(sign, SIGILS[i], halo=HALO))
        h = 11.35 + .03 * (i % 2)
        half = GROOVE * math.tan(math.pi / 8)
        s.box((GROOVE - 1 / D / 2, h, -half), (GROOVE + 1 / D / 2, h + .01, half), MARK.but(ramp=['E1E1E1']), turn=(0, 45 * i, 0), about=(0, 0, 0), only=('up',))
        inside = s.box((INNER - .26, 9.72, -1.9), (INNER - .25, 11.25, 1.9), MARK, turn=(0, 45 * i, 0), about=(0, 0, 0), only=('west',))
        inside.draw('west', band(i, 2))
    for x in s.boxes:
        x.ghost = True

    p = g.part('water', pivot=(0, WATER, 0))
    top = p.disc('y', (0, 0), INNER + .05, WATER, 'up', POOL, sides=8)
    top.ghost = True
    top.draw('up', ripples)
    return g


def band(first, count):
    """Small signs in a row, a dot between them."""
    def fn(c):
        c.px[:] = 0
        for k in range(count):
            rows = RUNES[(first * 3 + k * 5) % 8]
            sign(rows, (235, 235, 235, 255), round((k + .5) * c.w / count - 2.5), 0, clear=False)(c)
        c.dot(c.w // 2, 2, (190, 190, 190))
    return fn


def ripples(c):
    """Rings that spread from the middle, and a little light on them."""
    x, z = c.local[..., 0], c.local[..., 2]
    r = np.hypot(x, z) + (clouds(c.local, 1.9, 5) - .5) * 1.5
    k = .5 + .5 * np.sin(r * 2.5)
    n = clouds(c.local * np.array([1, 1, 1.6]), 1.3, 12)
    g = 142 + 44 * k + 46 * (n - .5)
    shine = (k > .88) & (n > .52)
    g = np.where(shine, 250, g)
    inside = c.px[..., 3] > 0
    c.px[..., :3] = np.clip(np.round(g / 14) * 14, 0, 255)[..., None].astype(np.uint8)
    c.px[..., 3] = np.where(inside, np.where(shine, 215, 168), 0)


# ---- the altar

TOP = 12.0                                                                 # the flat top
EDGE = -.45                                                                # where it bends down to the front
DESK = 9.0                                                                 # the slope's length
STONE_R = 1.17                                                             # half a rune stone


def desk(x, s, out=0.0):
    """A point of the sloping desk: x, 's' down the slope from the bend, 'out' over its surface."""
    a = math.radians(TILT)
    return np.array([x, TOP - s * math.sin(a) + out * math.cos(a), EDGE - s * math.cos(a) - out * math.sin(a)])


def rune_places():
    """(x, s) of the eight stones: an arc open to the top, all the same way apart."""
    rx, ry, s0 = 6.45, 6.75, .4
    t = np.linspace(0, math.pi, 4001)
    p = np.stack([rx * np.cos(t), s0 + ry * np.sin(t)], 1)
    run = np.concatenate([[0], np.cumsum(np.linalg.norm(np.diff(p, axis=0), axis=1))])
    want = (np.arange(8) + .5) / 8 * run[-1]
    return [tuple(p[np.searchsorted(run, w)]) for w in want]


DESK_TURN = (-TILT, 0, 0)


def on_desk(part, x0, x1, s0, s1, low, high, mat, **more):
    """A box that lies on the slope: x, down the slope, and over its surface."""
    o = desk(0, 0)
    return part.box((x0, o[1] + low, o[2] - s1), (x1, o[1] + high, o[2] - s0), mat, turn=DESK_TURN, about=o, **more)


def altar():
    g = Station('spirit_altar', D)
    b = g.part('base')

    # foot
    b.box((-7.9, 0, -6.4), (7.9, 1.1, 7.8), DEEP, skip=())
    b.box((-7.3, 1.0, -5.7), (7.3, 2.0, 7.3), DEEP.but(tone=.56), skip=('down',))
    # two piers, the wall behind and the niche between them
    for s in (1, -1):
        b.box((s * 3.1, 1.9, -3.6), (s * 6.9, 8.4, 6.8), DEEP, skip=('down', 'up')).draw(('east', 'west'), panel).draw('north', panel)
        b.box((s * 2.9, 8.2, -3.9), (s * 7.2, 9.0, 7.1), DEEP.but(tone=.6))
        b.box((s * 3.2, 8.9, -2.6), (s * 7.0, 10.5, 6.9), DEEP, skip=('up', 'down'))
        # a slim column with a brass cap and foot before each pier
        b.prism('y', (s * 6.3, -4.5), .62, 1.9, 7.3, SLATE.but(tone=.5, along='y'), caps=(False, False))
        b.box((s * 5.45, 1.9, -5.35), (s * 7.15, 2.7, -3.65), BRASS.but(tone=.5))
        b.box((s * 5.45, 6.6, -5.35), (s * 7.15, 7.35, -3.6), BRASS.but(tone=.5))
    b.box((-3.2, 1.9, 2.4), (3.2, 10.4, 6.6), DEEP.but(tone=.34), skip=('up', 'down', 'east', 'west')).draw('south', seal)
    b.box((-3.2, 7.2, -2.4), (3.2, 10.4, 2.5), DEEP.but(tone=.4), skip=('up',))
    books(b)

    # the top: walnut with a brass band
    b.box((-8, 10.4, EDGE), (8, TOP, 7.9), WALNUT, skip=('north',)).draw('up', table)
    b.box((-8.12, 10.85, EDGE - .3), (8.12, 11.3, 8.02), BRASS, skip=('north', 'up', 'down'))
    # the desk: slate in a walnut frame
    on_desk(b, -8, 8, -.3, DESK, -1.35, 0, WALNUT, skip=('south',))
    on_desk(b, -7.78, 7.78, -.1, DESK - .35, -.5, .12, SLATE, skip=('down', 'south')).draw('up', chart)
    on_desk(b, -8.12, 8.12, -.3, DESK + .12, -.95, -.5, BRASS, skip=('south', 'up', 'down'))
    on_desk(b, -7.0, 7.0, DESK - .5, DESK - .05, -.1, .55, BRASS.but(along='x', tone=.55))
    for i, (x, s) in enumerate(rune_places()):
        for (r, k, low, high, mat) in ((STONE_R + .17, .74, .05, .3, BRASS.but(tone=.46)), (STONE_R, 5 / 7, .1, .44, GEM.but(seed=i))):
            one = on_desk(b, x - r, x + r, s - r * k, s + r * k, low, high, mat, skip=('down',))
            on_desk(b, x - r * k, x + r * k, s - r, s + r, low, high - .02, mat, skip=('down',))
        one.draw('up', engraved(flip(RUNES[i]), x=1, fill='0D0E13', lip=.22))

    runner(b)
    for s in (1, -1):
        stand(b, s * 6.4, 6.2)
    candle(b, 3.0, 6.3, 3.4, 1)
    candle(b, 1.35, 6.9, 2.0, 2)
    candle(b, -3.0, 6.5, 2.5, 3)
    return altar_moving(g)


def flip(rows):
    """Signs on the desk are read from the front: the top of an 'up' face is its back, so only left and right change places."""
    return [r[::-1] for r in rows][::-1]


def panel(c):
    """A carved field: a line round it, dark above and left, light below and right."""
    m = 2
    if c.w < 9 or c.h < 9:
        return
    for x in range(m, c.w - m):
        c.darker(x, m, .5)
        c.px[c.h - 1 - m, x, :3] = np.clip(c.px[c.h - 1 - m, x, :3].astype(int) + 26, 0, 255)
    for y in range(m, c.h - m):
        c.darker(m, y, .5)
        c.px[y, c.w - 1 - m, :3] = np.clip(c.px[y, c.w - 1 - m, :3].astype(int) + 26, 0, 255)


def table(c):
    """Planks."""
    for z in (1.2, 3.5, 5.8):
        y = int((z - EDGE) * D)
        if 0 <= y < c.h:
            c.px[y, :, :3] = (c.px[y, :, :3] * .6).astype(np.uint8)


def chart(c):
    """What is cut into the slate: two arcs with the stones between them, rays, and in the middle an eye, laid in with brass."""
    o = desk(0, 0)
    x, s = c.local[..., 0], o[2] - c.local[..., 2]
    brass, pale = np.array(rgb('C29A3F')[:3]), np.array(rgb('7C6A3A')[:3])

    def lay(on, colour):
        c.px[on, :3] = colour
    px = 1 / D
    for rx, ry, colour in ((4.95, 4.7, brass), (4.3, 4.05, pale)):
        r = np.hypot(x / rx, (s - .35) / ry)
        w = px * .62 / min(rx, ry)
        lay(np.abs(r - 1) < w, colour)
    a = np.arctan2(s - .35, x)
    r = np.hypot(x / 4.3, (s - .35) / 4.05)
    for k in range(9):
        t = math.pi * k / 8
        lay((np.abs(np.hypot(x, s - .35) * np.sin(a - t)) < px * .5) & (r > .7) & (r < .97) & (np.cos(a - t) > 0), pale)
    # the eye: two lids, an iris
    ex, es = x / 2.6, s - 1.95
    lid = 1.2 * np.clip(1 - ex ** 2, 0, 1) ** .8
    lay((np.abs(np.abs(es) - lid) < px * .6) & (np.abs(ex) < 1.02), brass)
    c.rows([' ##### ', '##   ##', '#  o  #', '#  o  #', '#  o  #', '##   ##', ' ##### '], {'#': 'E0C069', 'o': 'F6E7A8', ' ': '0B0C12'}, x=c.w // 2 - 3, y=c.h - 4 - int((1.95 + .1) * D))


def seal(c):
    """The back: the eight rays of the house of waking, a ring and a pupil, cut in and laid with brass."""
    x, y = c.local[..., 0], c.local[..., 1] - c.local[c.h * 13 // 25, 0, 1]
    r, a = np.hypot(x, y), np.arctan2(y, x)
    w = .55 / D
    ray = np.zeros(x.shape, bool)
    for k in range(8):
        t = math.pi * k / 4 + math.pi / 8
        ray |= (np.abs(r * np.sin(a - t)) < w) & (np.cos(a - t) > 0) & (r > 1.5) & (r < 2.1)
    for on, colour in ((np.abs(r - 2.55) < w, 'B08A38'), (np.abs(r - 1.1) < w, 'B08A38'), (ray, '7C6A3A'), (r < .4, 'E0C069')):
        c.px[on, :3] = rgb(colour)[:3]


def books(b):
    """What is kept in the niche."""
    for k, (x0, x1, colour) in enumerate(((-2.9, .2, '5A1F1C'), (-2.5, .5, '1F4A3A'), (-2.7, -.1, '4A3A1C'))):
        m = Mat([mix(colour, '000000', .5), colour, mix(colour, 'FFFFFF', .2)], 'leather', edge=.25, tone=.5)
        y, z = 2.0 + .98 * k, -3.0 + .25 * k
        b.box((x0, y, z), (x1, y + .2, z + 3.2), m, skip=('down',))
        b.box((x0 + .15, y + .15, z + .15), (x1 - .15, y + .8, z + 3.1), PAGES)
        b.box((x0, y + .75, z), (x1, y + .95, z + 3.2), m)
    b.box((1.0, 2.9, -2.8), (2.67, 4.4, -.9), BONE, skip=('down',)).draw('north', skull)
    b.box((1.15, 2.0, -2.7), (2.5, 2.95, -1.3), BONE.but(tone=.46)).draw('north', teeth)


def skull(c):
    c.rows(['     ', ' # # ', ' # # ', '     ', '  #  '], {'#': '1A1410'}, y=max(0, c.h - 5))


def teeth(c):
    for x in range(0, c.w, 2):
        c.px[c.h - 2:, x, :3] = rgb('2A211A')[:3]


def runner(b):
    """A velvet cloth along the top that hangs down at both ends, with a gold hem and tassels."""
    z0, z1 = .35, 4.65
    hem = lambda c: gold(c)
    b.box((-8.25, TOP - .05, z0), (8.25, TOP + .16, z1), VELVET, skip=('down',)).draw('up', hem)
    for s in (1, -1):
        b.box((s * 8.1, 6.6, z0), (s * 8.3, TOP + .1, z1), VELVET, skip=('up',)).draw(('east', 'west'), hang)
        for k in range(4):
            z = z0 + .3 + k * (z1 - z0 - 1.1) / 3
            b.box((s * 8.1, 5.7 - .1 * (k % 2), z), (s * 8.32, 6.65, z + .5), BRASS.but(along='y', tone=.58), skip=('up',))


def gold(c):
    for y in (1, c.h - 2):
        c.px[y, :] = rgb('B8923C')
        c.px[y, ::3] = rgb('E0C069')


def hang(c):
    gold_at = rgb('B8923C')
    c.px[:, 1] = c.px[:, c.w - 2] = gold_at
    c.px[c.h - 2, 1:c.w - 1] = gold_at
    c.rows(LID, {'#': 'B8923C'}, (c.w - 9) // 2, 4)


def stand(b, x, z):
    """A brass claw that a crystal floats over."""
    b.prism('y', (x, z), 1.15, TOP - .05, TOP + .35, BRASS.but(tone=.45), caps=(False, True))
    b.prism('y', (x, z), .45, TOP + .3, TOP + .8, BRASS.but(tone=.5, along='y'), caps=(False, True))
    for k in range(4):
        d = turned(0, 90 * k + 45, 0) @ np.array([1.0, 0, 0])
        p = np.array([x, 0, z])
        bar(b, p + d * .3 + (0, TOP + .55, 0), p + d * 1.05 + (0, TOP + .95, 0), .34, .36, BRASS, over=.08)
        bar(b, p + d * 1.05 + (0, TOP + .9, 0), p + d * 1.0 + (0, TOP + 1.9, 0), .3, .32, BRASS.but(tone=.62), over=.05)


def candle(b, x, z, high, seed):
    rng = np.random.default_rng(seed)
    y = TOP
    b.prism('y', (x, z), .95, y - .05, y + .25, BRASS.but(tone=.5), caps=(False, True))
    b.prism('y', (x, z), .58, y + .2, y + high, WAX.but(seed=seed), caps=(False, True), cap=WAX.but(tone=.75))
    for k in range(3):
        a = rng.uniform(0, 360)
        d = turned(0, a, 0) @ np.array([.58, 0, 0])
        l = rng.uniform(.3, .75) * high
        b.box((x + d[0] - .17, y + high - l, z + d[2] - .17), (x + d[0] + .17, y + high - .02 * k, z + d[2] + .17), WAX.but(tone=.68), turn=(0, a, 0))
    b.box((x - .08, y + high - .1, z - .08), (x + .08, y + high + .3, z + .08), DARK)
    for (r, lo, hi, t) in ((.3, .22, 1.05, .0), (.17, 1.0, 1.6, 1.0)):
        f = b.box((x - r, y + high + lo, z - r), (x + r, y + high + hi, z + r), FIRE)
        f.ghost = True
        f.draw(('north', 'south', 'east', 'west'), flame(t)).draw('up', lambda c: c.px.__setitem__((slice(None), slice(None)), rgb('FFB040')))


def flame(tip):
    def fn(c):
        rows = ['FFC850', 'FFE88C', 'FFF8D0'] if not tip else ['FF8A20', 'FFB040']
        for y in range(c.h):
            c.px[y, :] = rgb(rows[min(len(rows) - 1, y * len(rows) // c.h)])
    return fn


def altar_moving(g):
    # two horned props; the weapon lies between their horns, its flat tipped to the smith
    c = g.part('cradle', pivot=(0, TOP, LIE[2]))
    a = math.radians(LEAN)
    back, over = np.array([0, math.sin(a), math.cos(a)]), np.array([0, math.cos(a), -math.sin(a)])
    for s in (1, -1):
        x = s * 4.1
        at = np.array(LIE) + (x, 0, 0) - over * .35
        c.box((x - .9, TOP + .1, LIE[2] - 1.5), (x + .9, TOP + .55, LIE[2] + 1.5), BRASS.but(tone=.5))
        c.box((x - .45, TOP + .5, LIE[2] - .55), (x + .45, TOP + 1.9, LIE[2] + .65), BRASS.but(tone=.42, along='y'))
        pad = VELVET.but(ramp=['2A0A10', '43101A', '621A26', '812836', 'A03E4A', 'BF6068'])
        c.box(at - (.62, .5, 1.45), at + (.62, .05, 1.45), pad, turn=(-LEAN, 0, 0), about=at)
        c.box(at - (.78, .8, 1.6), at - (-.78, .42, -1.6), BRASS.but(tone=.55), turn=(-LEAN, 0, 0), about=at)
        front = [at - back * 1.5 - over * .5, at - back * 2.1 + over * .35, at - back * 1.95 + over * 1.25, at - back * 1.55 + over * 1.75]
        rear = [at + back * 1.5 - over * .5, at + back * 2.3 + over * .5, at + back * 2.35 + over * 1.7, at + back * 1.9 + over * 2.8, at + back * 1.25 + over * 3.4]
        for line in (front, rear):
            for k, (p, q) in enumerate(zip(line, line[1:])):
                w = .85 - .18 * k
                bar(c, p + (s * .2 * k ** 1.3, 0, 0), q + (s * .2 * (k + 1) ** 1.3, 0, 0), w, w, HORN.but(tone=.34 + .13 * k), over=.1)

    glow = 'rune_{}'
    for i, (x, s) in enumerate(rune_places()):
        mid = desk(x, s, .42)
        p = g.part(glow.format(i), pivot=mid, item=False)
        e = on_desk(p, x - STONE_R, x + STONE_R, s - STONE_R, s + STONE_R, .5, .51, MARK, only=('up',))
        e.ghost = True
        e.draw('up', lit_stone(flip(RUNES[i])))

    for name, s in (('crystal_left', 1), ('crystal_right', -1)):
        x, z, y = s * 6.4, 6.2, TOP + 3.35
        p = g.part(name, pivot=(x, y, z))
        crystal(p, x, y, z, .92, .8, 2.0)

    r = g.part('ring', pivot=(0, 21.5, LIE[2]), item=False)
    sides, far = 16, 5.8
    half = far * math.tan(math.pi / sides)
    for i in range(sides):
        e = r.box((far - .01, 20.33, LIE[2] - half), (far, 22.67, LIE[2] + half), MARK, turn=(0, 360 * i / sides, 0), about=(0, 0, LIE[2]), only=('east', 'west'))
        e.ghost = True
        e.draw(('east', 'west'), ring_signs(i))
    return g


def crystal(p, x, y, z, r, half, tip):
    """A long four-sided crystal: 'r' half its width, 'half' half the height of its middle, 'tip' the height of each point."""
    gray = {0: (196, 250), 1: (104, 150), 2: (170, 224), 3: (84, 128)}                    # dark and light of each side, light and dark by turns
    turn = 30
    slant, lean = math.hypot(r, tip), math.degrees(math.atan2(r, tip))
    mid = p.box((x - r, y - half, z - r), (x + r, y + half, z + r), GLINT, turn=(0, turn, 0), skip=('up', 'down'))
    for k, f in enumerate(('north', 'east', 'south', 'west')):
        mid.draw(f, facet(gray[k], 0))
    for k in range(4):
        for up in (1, -1):
            M = turned(0, turn + 90 * k, 0)
            T = M @ turned(up * lean, 0, 0)                                # the side's middle line leans in to the axis
            foot = np.array([x, y + up * half, z]) + M @ np.array([0, 0, -r])
            at = foot + T @ np.array([0, up * slant / 2, 0])
            b = p.box(at - (r, slant / 2, .005), at + (r, slant / 2, .005), GLINT, turn=angles(T), about=at, only=('north',))
            b.ghost = True
            b.draw('north', facet(gray[(4 - k) % 4], up))
    bright = GLINT.but(ramp=['D8D8D8', 'E8E8E8', 'FAFAFA'], grain='none', edge=0)   # under the facets, so that their edges are closed and bright
    for up in (1, -1):
        for k in range(4):
            w = r * (1 - (k + 1) / 4.3)
            p.box((x - w, y + up * (half + tip * k / 4), z - w), (x + w, y + up * (half + tip * (k + 1) / 4), z + w), bright, turn=(0, turn, 0), skip=('down' if up > 0 else 'up',))


def facet(gray, up):
    """One side, flat, its left edge bright. up 1: it runs to a point at the top, -1: at the bottom, 0: a straight side."""
    def fn(c):
        low, high = gray
        for y in range(c.h):
            t = (y + .5) / c.h
            wide = 1 if not up else t if up > 0 else 1 - t
            for x in range(c.w):
                off = abs((x + .5) / c.w * 2 - 1)
                if up and off > wide + .1 / c.w:
                    c.px[y, x] = 0
                    continue
                g = low + (high - low) * (.5 if not up else 1 - wide if up > 0 else .35 * wide)
                if (x + .5) / c.w * 2 - 1 < -wide + 2.2 / c.w:
                    g = min(255, high + 24)
                c.px[y, x] = (int(g), int(g), int(g), 255)
    return fn


def lit_stone(rows):
    """The sign shines white, the stone round it in its colour."""
    def fn(c):
        c.px[:] = (96, 96, 96, 150)
        for x, y in ((0, 0), (c.w - 1, 0), (0, c.h - 1), (c.w - 1, c.h - 1)):
            c.px[y, x] = 0
        sign(rows, (255, 255, 255, 255), 1, 1, clear=False)(c)
    return fn


def ring_signs(i):
    """One of the eight signs between two thin lines; read from outside."""
    def fn(c):
        c.px[:] = 0
        c.px[0, :] = c.px[c.h - 1, :] = (170, 170, 170, 130)
        rows = RUNES[i % 8]
        sign(rows if c.face == 'east' else [r[::-1] for r in rows], (255, 255, 255, 255), (c.w - 5) // 2, 1, clear=False)(c)
    return fn


# ---- looks

def place(R=None, move=(0, 0, 0)):
    return (np.eye(3) if R is None else R, np.array(move, float))


def painted(image, colour):
    px = np.array(image).astype(float)
    px[..., :3] *= np.array(rgb(colour)[:3]) / 255
    return Image.fromarray(np.clip(px, 0, 255).astype(np.uint8))


def shown(g, poses=None, colours=None, hide=()):
    """[(quads, picture)]: each part in its place and colour. colours: part name (or its start) -> colour."""
    plain = [n for n in g.parts if n not in hide and not any(n.startswith(k) for k in colours or {})]
    out = [(g.quads(poses, parts=plain), g.image)]
    for name in g.parts:
        for k, colour in (colours or {}).items():
            if name.startswith(k) and name not in hide:
                out.append((g.quads(poses, parts=[name]), painted(g.image, colour)))
                break
    return out


_blade = {}


def blade(hot=False):
    """Something like a sword, to hang and to lay."""
    if hot not in _blade:
        g = Gear('blade', 2)
        m = STEEL.but(along='y') if not hot else Mat(['C83A08', 'EE6410', 'FF9024', 'FFB84A', 'FFE08A'], 'brushed', rough=.2, edge=.3, tone=.5, along='y', glow=15)
        p = g.part('all')
        p.box((-1.5, 3, -.4), (1.5, 18.5, .4), m)
        p.box((-1.0, 18, -.35), (1.0, 20, .35), m)
        p.box((-.5, 19.5, -.3), (.5, 21, .3), m)
        p.box((-3, 2, -.8), (3, 3.2, .8), m if hot else BRASS)
        p.box((-.6, -5, -.5), (.6, 2, .5), m if hot else WOOD)
        g.paint(rays=8)
        _blade[hot] = g
    return _blade[hot].quads(), _blade[hot].image


def ground():
    g = _blade.get('ground')
    if g is None:
        g = Gear('ground', 1)
        g.part('all').box((-40, -1, -40), (40, 0, 40), Mat(['4A4E50', '54585A', '5E6365', '686D6F'], 'cast', rough=.35, edge=0, shade=0, tone=.5), only=('up',)).draw('up', tiles)
        g.paint(rays=4)
        _blade['ground'] = g
    return g.quads(), g.image


def tiles(c):
    for k in range(0, c.w, 16):
        c.px[(k + 8) % c.h, :, :3] = (c.px[(k + 8) % c.h, :, :3] * .82).astype(np.uint8)
        c.px[:, (k + 8) % c.w, :3] = (c.px[:, (k + 8) % c.w, :3] * .82).astype(np.uint8)


def eyes(items, size=(760, 620), at=(0, 11, 0), eye=(0, 25.9, -30), fov=52, back=(44, 48, 57)):
    """As the smith sees it, who stands there."""
    return render([ground()] + items, eye, at, size, fov=fov, back=back)


def hung(items, pose, id='spirit_sword'):
    """A weapon [(quads, picture)] in the basin's cradle."""
    scale, hold, turn, _ = HANGS[id]
    R = turned(*turn) * scale
    t, (M, u), p = np.array(JAWS) - R @ np.array(hold), pose, np.array(HANG)
    return [(moved(q, M @ R, M @ (t - p) + p + u), im) for q, im in items]


LYING = angles(np.array([[0, -1, 0], [-math.sin(math.radians(LEAN)), 0, math.cos(math.radians(LEAN))], [-math.cos(math.radians(LEAN)), 0, -math.sin(math.radians(LEAN))]], float))


def laid(items, id='spirit_sword', low=-5.0, top=21.0):
    """A weapon on the altar: tip to the smith's right (-x), edge up and back, flat to the smith. low, top: its ends along its own y."""
    k = LIES[id]
    return [(moved(q, turned(*LYING) * k, np.array(LIE) + np.array([k * (top + low) / 2, 0, 0])), im) for q, im in items]


def basin_pose(lowered, leanx=0.0, leanz=0.0):
    R = turned(leanx, 0, leanz)
    d = LOWER * lowered
    return {'cradle': (R, R @ np.array([0, -d, 0])), 'chain': (R @ np.diag([1, max(d / LOWER, 1e-3), 1]), np.zeros(3)), 'winch': (turned(WINCH * d, 0, 0), np.zeros(3))}


def basin_shown(g, lowered=0.0, lean=(0, 0), water='3F6FD0', glow=None, hot=None):
    p = basin_pose(lowered, *lean)
    out = shown(g, p, {'water': water, 'sigils': glow or '000000'}, hide=[n for n, off in (('sigils', not glow), ('chain', lowered < .02)) if off])
    return out + (hung([blade(hot)], p['cradle']) if hot is not None else [])


def altar_shown(g, lit=(), sequence=6, turn=0.0, weapon=True, flash=None, bob=0.0):
    v, k = VEINS[sequence], CORES[sequence]
    poses = {'ring': place(turned(0, turn, 0)), 'crystal_left': place(move=(0, bob, 0)), 'crystal_right': place(move=(0, -bob, 0))}
    hide = [f'rune_{i}' for i in range(8) if i not in lit] + ([] if lit else ['ring'])
    colours = {f'rune_{i}': k if i == flash else v for i in range(8)}
    colours.update(ring=v, crystal=mix(v, 'FFFFFF', .15) if lit else mix(v, '404048', .45))
    colours = {n: '%02X%02X%02X' % tuple(rgb(c)[:3]) for n, c in colours.items()}
    return shown(g, poses, colours, hide) + (laid([blade()]) if weapon else [])


def beside(items):
    """With a player next to it."""
    return items + [(moved(PLAYER(), turned(0, 200, 0), np.array([19, 0, -4])), _skin())]


def look_basin(folder, g):
    os.makedirs(folder, exist_ok=True)
    save = lambda im, n: im.save(os.path.join(folder, n))
    rest = basin_shown(g)
    save(sheet([view(rest, y, p, (470, 560)) for y, p in ((0, 30), (35, 25), (90, 12), (180, 25), (325, 35), (0, 80), (0, 5), (215, 20))], 4), 'basin_round.png')
    full = basin_shown(g, 0, hot=True, glow='FFB020')
    save(sheet([eyes(full), eyes(basin_shown(g, .55, (4, 7), hot=True, glow=VEINS[6]))], 2), 'basin_work.png')
    save(sheet([view(beside(rest), 20, 15, (620, 620)), view(basin_shown(g, 1, (-3, -6), hot=False, glow=VEINS[4], water='6A3FA0'), 25, 40, (620, 620))], 2), 'basin_more.png')
    g.image.resize((g.image.width * 3, g.image.height * 3), Image.NEAREST).save(os.path.join(folder, 'basin_texture.png'))


def look_altar(folder, g):
    os.makedirs(folder, exist_ok=True)
    save = lambda im, n: im.save(os.path.join(folder, n))
    rest = altar_shown(g, weapon=False)
    save(sheet([view(rest, y, p, (560, 480)) for y, p in ((0, 30), (35, 25), (90, 12), (180, 25), (325, 35), (0, 80), (0, 5), (215, 20))], 4), 'altar_round.png')
    save(sheet([eyes(altar_shown(g)), eyes(altar_shown(g, range(8), 6, 20, flash=7))], 2), 'altar_work.png')
    save(sheet([eyes(altar_shown(g, range(n), q, 15 * n, flash=n - 1), (500, 420)) for n, q in ((1, 9), (2, 8), (3, 7), (4, 5), (5, 4), (6, 3), (7, 2), (8, 1))], 4), 'altar_lit.png')
    save(sheet([view(beside(altar_shown(g)), 20, 15, (620, 560)), view(altar_shown(g, range(8), 4, 10), 30, 35, (620, 560))], 2), 'altar_more.png')
    g.image.resize((g.image.width * 3, g.image.height * 3), Image.NEAREST).save(os.path.join(folder, 'altar_texture.png'))


TINTS = {'basin': '3F6FD0', 'altar': '8FB6E6'}                            # the item's water, the item's crystals
ALL = {'basin': (basin, look_basin), 'altar': (altar, look_altar)}


def save(g, tint):
    """All files; the item also gets a colour for its tinted parts and a turn that fits it into the slot."""
    g.save()
    model = os.path.join(ASSETS, 'models/item/spirit_forge', g.name + '.json')
    with open(model) as f:
        data = json.load(f)
    data['display'] = {'gui': slot_turn(g)}
    write_json(model, data)
    write_json(f'items/{g.name}.json', {'model': {'type': 'minecraft:model', 'model': f'{NS}:item/spirit_forge/{g.name}',
                                                  'tints': [{'type': 'minecraft:constant', 'value': int(tint, 16)}]}})


def slot_turn(g):
    return g.in_slot(28, 212, size=15.2, offset=(8, 0, 8))


def in_slot(g, tint, k=12):
    """The item in its slot, k pixels to one of the slot's."""
    d = slot_turn(g)
    R = turned(d['rotation'][0], 0, 0) @ turned(0, d['rotation'][1], 0) @ turned(0, 0, d['rotation'][2])
    quads = [(g.quads(parts=[n]), painted(g.image, tint) if n.startswith(('water', 'crystal')) else g.image) for n, p in g.parts.items() if p.item]
    items = [(moved(q, R * d['scale'][0], R @ np.array([0, -8, 0]) * d['scale'][0] + np.array(d['translation'])), im) for q, im in quads]
    return render(items, (0, 0, 100), (0, 0, 0), (16 * k, 16 * k), ortho=16, back=(139, 139, 139))


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument('which', nargs='*', help='basin, altar or both')
    ap.add_argument('--look', metavar='DIR', help='only draw pictures, into this folder')
    ap.add_argument('--fast', action='store_true', help='rough light, for a quick look')
    o = ap.parse_args()
    for name in o.which or ALL:
        build, look = ALL[name]
        g = build()
        g.paint(rays=12 if o.fast else 48)
        still = sum(len(p.boxes) for n, p in g.parts.items() if n in g.still)
        print(f'{g.name}: {len(g.boxes())} boxes ({still} still), texture {g.image.size}, clashes {len(g.clashes())}')
        if o.look:
            look(o.look, g)
        else:
            save(g, TINTS[name])


if __name__ == '__main__':
    main()
