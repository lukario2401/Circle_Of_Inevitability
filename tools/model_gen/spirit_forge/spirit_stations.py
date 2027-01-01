"""Two stations of the Spirit Forge: the quenching basin (spirit_basin) and the awakening bench (spirit_altar).

    python3 tools/model_gen/spirit_forge/spirit_stations.py                    writes both (block, item, moving parts, textures)
    python3 tools/model_gen/spirit_forge/spirit_stations.py --look DIR [basin|altar]   pictures only

Space: see forge_kit.Station. Seen by the smith who stands in front (at -z) his left hand is +x, his right hand -x. Both stations are built round what
client/spirit_forge/station/BasinShape and AltarShape draw over them (blade, water, gauge, runes): those measures are fixed, see "the numbers" below.
With --forge CLASSES (the folder stations_preview.py is given, see there) the pictures show the real minigame over the model.

spirit_basin: a copper lined oak tub, clear inside from -5 to 5, and a wrought iron crane at its back. Moving parts
    cradle   the tongs, pivot GRIP: where they hold the blade's upper end. Up: as built. In the quench: the blade's turn, then GRIP moves to the end of the blade
    chain    hangs from HANG, made CHAIN long: turn it to the cradle's ring (GRIP + RING, moved with the cradle), then scale y by distance / CHAIN
    winch    the drum and its crank: turn about x by WINCH degrees for each unit of chain that is out
    water    the surface when full (FULL); move y. For a look that draws the water itself, and for the item. Tinted by the code
    sigils   the marks round the rim and inside; shine while a Characteristic is in the water. Tinted by the code
spirit_altar: a walnut table on a slate body, its front a leaning panel with eight rune stones. Top at TOP, clear and flat for the blade. Moving parts
    rune_0 .. rune_7   the sign of each rune stone, from the smith's left to his right. Tinted by the code; each has its dull sign in the base
    ring               a wide ring of signs high over the altar once the weapon is awake: turn about y. Tinted by the code
    crystal_left, crystal_right   float in claws beside the back corners: bob in y and turn about y. Tinted by the code
    cradle             the horned skull at the back whose horns go round the weapon. It stands still
"""
import argparse
import json
import math
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import forge_kit                                                          # noqa: E402
from forge_kit import (ASSETS, BONE, BRASS, CORES, IRON, NS, VEIN, VEINS, Gear, Mat, Station, clouds, mix, moved, render, rgb, sheet,       # noqa: E402
                       speckle, turned, view, write_json)

D = 3                                                                      # pixels a unit: signs of 7 x 7 need it

# ---- the numbers. Those in the first lines are the minigame's (BasinShape, AltarShape): the models fit round them

EMPTY, FULL = 4.5, 12.6                                                    # the water's surface with nothing in it, and with three
CLEAR = 5.0                                                                # the water is drawn as a square from -CLEAR to CLEAR
UNDER, DRY = .37, 4.0                                                      # this much of the blade is under water; the floor it stands on without any
TOP = 13.0                                                                 # the altar's top: the blade lies over it, x -6.7 .. 6.7, z -3.4 .. 3.4
BLADE_UP, TIPPED = 1.52, 15                                                # how high over it, and how far its flat is tipped to the smith

HANG = (0, 28.7, 1.6)                                                      # where the chain leaves the pulley: pivot of the chain
GRIP = (0, 26.0, -.3)                                                      # where the tongs hold, cradle up: its pivot
RING = (0, 2.4, 1.9)                                                       # from GRIP to the ring the chain is hooked into: up and back, clear of the gauge
CHAIN = 9.0                                                                # how long the chain is made
WINCH = 62                                                                 # degrees the crank turns for a unit of chain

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
SIGILS = {  # the basin's, by the side they are on: two moons in front, trident and sunken sun left and right, the hourglass at the back
    2: [' ##   ## ', '##  #  ##', '#  ###  #', '##  #  ##', ' ##   ## '], 0: ['#   #   #', '#   #   #', '##  #  ##', ' ####### ', '    #    '],
    4: ['    #    ', '  #   #  ', '#  ###  #', '  #####  ', '#########'], 6: [' ####### ', '  #   #  ', '   ###   ', '  #   #  ', ' ####### '],
}
CORNER = {1: 1, 3: 5, 5: 3, 7: 4}                                          # which of RUNES is on the basin's cut corners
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


def tube(part, points, wide, deep, mat, across=None, **more):
    """A bent rod through these points. Its turn goes on from piece to piece, so nothing twists, and each piece is just so long that the outside of a bend
    closes. wide, deep: numbers, or (start, end); mat may be a function of the piece's number. 'across': the way its width lies at the start."""
    p = [np.array(q, float) for q in points]
    ways = [(b - a) / np.linalg.norm(b - a) for a, b in zip(p, p[1:])]
    n = len(ways)
    size = lambda v, k: v if not isinstance(v, tuple) else v[0] + (v[1] - v[0]) * k / max(1, n - 1)
    x, out = None if across is None else np.array(across, float), []
    for i, y in enumerate(ways):
        if x is None:
            x = np.cross(y, (0, 0, 1.0) if abs(y[2]) < .9 else (0, 1.0, 0))
        x = x - y * (x @ y)
        x /= np.linalg.norm(x)
        z, w, d = np.cross(x, y), size(wide, i) - .03 * (i % 2), size(deep, i) - .03 * (i % 2)
        ends = [.0, .0]
        for k, j in ((0, i - 1), (1, i + 1)):
            if 0 <= j < n:
                bend = ways[j] - y * (ways[j] @ y)
                if np.linalg.norm(bend) > 1e-6:
                    half = math.acos(max(-1, min(1, float(ways[j] @ y)))) / 2
                    bend /= np.linalg.norm(bend)
                    ends[k] = (abs(bend @ x) * w / 2 + abs(bend @ z) * d / 2) * math.tan(half) + .01
        a, b = p[i] - y * ends[0], p[i + 1] + y * ends[1]
        mid, h = (a + b) / 2, np.array((w / 2, np.linalg.norm(b - a) / 2, d / 2))
        out.append(part.box(mid - h, mid + h, (mat(i) if callable(mat) else mat).but(along='y'), turn=angles(np.stack([x, y, z], 1)), about=mid, **more))
    return out


CUT = .9                                                                   # the tub is a square with cut corners: those sides lie this much further out


def side(i, r):
    """Side i of an eight-sided ring: how far from the middle it is, and half its length. 'r': how far the front is from the middle."""
    a, d = r, r + CUT
    return (d, a * math.sqrt(2) - d) if i % 2 else (a, d * math.sqrt(2) - a)


def smooth(points, n):
    """n pieces of a smooth line through these points, all about the same length."""
    p = np.array(points, float)
    p = np.concatenate([[2 * p[0] - p[1]], p, [2 * p[-1] - p[-2]]])
    out = []
    for a, b, c, d in zip(p, p[1:], p[2:], p[3:]):
        for t in np.linspace(0, 1, 50, endpoint=False):
            out.append(.5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t ** 2 + (3 * b - a - 3 * c + d) * t ** 3))
    out = np.array(out + [p[-2]])
    run = np.concatenate([[0], np.cumsum(np.linalg.norm(np.diff(out, axis=0), axis=1))])
    return [out[min(len(out) - 1, np.searchsorted(run, w - 1e-9))] for w in np.linspace(0, run[-1], n + 1)]


def eight(part, near, far, low, high, mat, sides=range(8), sink=.02, **more):
    """The walls of an eight-sided ring: 'near' and 'far' from the middle to its inner and outer face. Side 0 is at +x, 2 the front (-z), 4 at -x, 6 the back.
    Local 'east' is the outside, 'west' the inside."""
    out = []
    for i in sides:
        r, half = side(i, far)
        out.append(part.box((near + CUT * (i % 2), low + sink * (i % 2), -half), (r, high - sink * (i % 2), half), mat(i) if callable(mat) else mat, turn=(0, 45 * i, 0), about=(0, 0, 0),
                            **more))
    return out


def slab(part, r, low, high, mat, **more):
    """An eight-sided plate."""
    for i in range(4):
        a, half = side(i, r)
        part.box((-a, low, -half), (a, high, half), mat, turn=(0, 45 * i, 0), about=(0, 0, 0), only=('east', 'west', 'up'), **more)


def spot(i, r, y, along=0.0):
    """A point on side i of the ring, 'r' from the middle (of the front: see side), 'along' it."""
    return turned(0, 45 * i, 0) @ np.array([r + CUT * (i % 2), y, along])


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

RIM = (5.95, 13.65, 7.75, 11.65)                                           # the sloping plates: from (far from the middle, high) to (far, high)
GROOVE = 5.5                                                               # the line cut into the lip
INNER, WALL = 5.06, 6.75                                                   # from the middle to the lining and to the outside of the staves
POST = np.array((-6.9, 0, 6.9))                                            # the crane's foot, on the back right corner
REACH = math.hypot(HANG[0] - POST[0], HANG[2] - POST[2])                   # from there to over the pulley
AHEAD = (np.array((HANG[0], 0, HANG[2])) - POST) / REACH                   # and the way there
SIDEWAYS = np.cross(AHEAD, (0, 1, 0))


def crane(s, y):
    """A point of the crane: 's' from its post toward the pulley, and how high."""
    return POST + AHEAD * s + np.array((0, y, 0))


def basin():
    g = Station('spirit_basin', D)
    b = g.part('base')

    # two steps of wet stone
    slab(b, 7.95, 0, 1.0, WET)
    slab(b, 7.3, .9, 1.9, WET.but(tone=.52))

    # oak staves, no two quite alike
    rng = np.random.default_rng(4)
    for i in range(8):
        far, half = side(i, WALL)
        n = 2 if i % 2 else 5
        for k in range(n):
            w = 2 * half / n
            z = -half + k * w
            out = far + rng.uniform(-.1, .1)
            b.box((INNER + CUT * (i % 2) + .15, 1.8, z), (out, 12.2, z + w), OAK.but(seed=3 + k + 5 * i, tone=.47 + rng.uniform(-.07, .07)), turn=(0, 45 * i, 0), about=(0, 0, 0),
                  only=('east',)).draw('east', stave)
    # copper inside, and the floor
    for w in eight(b, INNER, INNER + .25, 2.2, 13.0, LINING, only=('west',)):
        w.draw('west', patina(.42, low=10.8)).draw('west', waterline)
    b.box((-INNER - .2, 1.9, -INNER - .2), (INNER + .2, 2.8, INNER + .2), LINING.but(tone=.25), only=('up',))

    # iron hoops
    for low, high, r in ((3.3, 4.5, WALL + .24), (9.3, 10.5, WALL + .26)):
        for i, w in enumerate(eight(b, WALL - .3, r, low, high, BLACK.but(tone=.5), skip=('west',))):
            w.draw('east', rivets(*[(u, .34) for u in ((.18, .82) if i % 2 else (.07, .36, .64, .93))]))
    # the rim: a flat lip with a groove, then copper plates that slope to the outside and carry the sigils
    for w in eight(b, CLEAR - .06, 6.05, 12.75, 13.7, COPPER, skip=('down',)):
        w.draw('up', patina(.3, 7)).draw('up', groove).draw('west', patina(.4, 9))
    for i in range(8):
        mid, M, long, half = rim_plate(i, -.3)
        p = b.box(mid - (long, .3, half), mid + (long, .3, half), COPPER.but(tone=.56), turn=angles(M), about=mid, skip=('down', 'west'))
        p.draw('up', patina(.22, 21, rim=True)).draw('up', on_plate(engraved, plate_signs(i), fill='12231F', lip=.1))
        # a strap over the seam to the next plate
        p0, p1 = corner(i, RIM[0] - .1, RIM[1]), corner(i, RIM[2], RIM[3])
        flat = math.hypot(p1[0] - p0[0], p1[2] - p0[2])
        S = turned(0, 45 * i + 22.5, 0) @ turned(0, 0, math.degrees(math.atan2(p1[1] - p0[1], flat)))
        at, l = (p0 + p1) / 2, np.linalg.norm(p1 - p0)
        b.box(at - (l / 2, .35, .36), at + (l / 2, .14, .36), BLACK.but(tone=.4, edge=.2, along='x'), turn=angles(S), about=at, skip=('down',)).draw('up', rivets((.5, .8)))
    for w in eight(b, WALL - .2, 7.4, 11.1, 11.65, COPPER.but(tone=.4), skip=('west',)):
        w.draw('east', patina(.55, 5))

    the_crane(b)
    medallion(b)
    tap(b)
    for s in (1, -1):
        handle(b, s)
    return basin_moving(g)


def the_crane(b):
    """A round iron post on the back right corner; from it a neck swings over to the middle and carries the pulley."""
    x, z = POST[0], POST[2]
    b.box((x - 1.05, 0, z - 1.05), (x + 1.05, 1.5, z + 1.05), WET.but(tone=.56), skip=('down',))
    b.box((x - .95, 1.4, z - .95), (x + .95, 2.5, z + .95), BLACK.but(tone=.5))
    for p in b.prism('y', (x, z), .68, 2.4, 19.0, BLACK.but(along='y'), caps=(False, False)):
        p.draw(('east', 'west'), hammered)
    for y in (3.25, 9.25):                                 # held to the hoops
        b.box((WALL + CUT - .1, y, -.95), (WALL + CUT + 2.95, y + 1.3, .95), BLACK.but(tone=.54), turn=(0, 225, 0), about=(0, 0, 0)).draw(('north', 'south'), rivets((.5, .2), (.5, .75)))
    b.prism('y', (x, z), .95, 13.4, 14.0, BRASS.but(tone=.5), caps=(True, True))
    b.prism('y', (x, z), 1.15, 18.8, 19.95, BRASS, caps=(True, True))

    neck = [(0, 19.9), (.1, 22.3), (.6, 24.5), (1.6, 26.5), (3.1, 28.25), (5.0, 29.55), (7.0, 30.3), (REACH, 30.55)]
    for p in tube(b, [crane(*p) for p in neck], (1.35, .95), (1.75, 1.15), BLACK.but(tone=.46), across=SIDEWAYS):
        p.draw(('north', 'south', 'east', 'west'), hammered)
    for k, t in ((1, .5), (4, .5)):                        # brass bands round it
        p, q = crane(*neck[k]), crane(*neck[k + 1])
        y = (q - p) / np.linalg.norm(q - p)
        at, h = p + (q - p) * t, np.array((.95 - .05 * k, .36, 1.14 - .06 * k))
        b.box(at - h, at + h, BRASS.but(tone=.52), turn=angles(np.stack([SIDEWAYS, y, np.cross(SIDEWAYS, y)], 1)), about=at)
    tip = [(REACH + .7, 30.6), (10.5, 30.75), (11.5, 30.35), (11.95, 29.5), (11.55, 28.75), (10.8, 28.75), (10.45, 29.35)]
    tube(b, [crane(*p) for p in tip], (.8, .5), (.85, .5), BLACK.but(tone=.52), across=SIDEWAYS)
    # a great scroll in the bend
    turn = [math.radians(172 - 45 * k) for k in range(10)]
    wide = [2.95, 2.55, 2.3, 2.0, 1.75, 1.5, 1.3, 1.1, .9, .75]
    tube(b, [crane(3.5 + .87 * r * math.cos(t), 25.5 + .87 * r * math.sin(t)) for r, t in zip(wide, turn)], (.66, .5), (.72, .5), BLACK.but(tone=.6), across=SIDEWAYS)

    # over the pulley: a brass block with a green stone, in front and behind
    X, Y, Z = HANG
    b.box((X - .95, Y + 1.25, Z - .95), (X + .95, Y + 2.7, Z + .95), BRASS)
    b.box((X - .55, Y + 2.6, Z - .55), (X + .55, Y + 3.2, Z + .55), BRASS.but(tone=.6))
    for z in (-1.15, .9):
        b.box((X - .36, Y + 1.6, Z + z), (X + .36, Y + 2.35, Z + z + .25), IRIS, skip=('up', 'down'))
    for z in (-.75, .5):
        b.box((X - .55, Y - .1, Z + z), (X + .55, Y + 1.35, Z + z + .25), BRASS.but(along='y'))
    octa(b, (X, Y + .5), 1.15, Z - .42, Z - .16, 'z', BLACK.but(tone=.55))
    octa(b, (X, Y + .5), 1.15, Z + .16, Z + .42, 'z', BLACK.but(tone=.55))
    b.box((X - .8, Y - .3, Z - .2), (X + .8, Y + 1.3, Z + .2), BLACK.but(tone=.3))
    # the chain comes out of the post through a brass eye and goes down to the winch
    b.box((-6.3, 20.1, POST[2] - .5), (-4.9, 20.75, POST[2] + .5), BRASS.but(tone=.5))
    links(b, (-5.4, 20.3, POST[2]), (-5.4, 17.1, POST[2]), pitch=1.6)


def corner(i, r, y):
    """Where side i of the ring meets the next."""
    far, half = side(i, r)
    return turned(0, 45 * i, 0) @ np.array([far, y, -half])


def rim_plate(i, over=0.0):
    """(middle, turn, half its length down the slope, half its width) of the copper plate on side i."""
    M = turned(0, 45 * i, 0) @ turned(0, 0, math.degrees(math.atan2(RIM[3] - RIM[1], RIM[2] - RIM[0])))
    long, r = math.hypot(RIM[2] - RIM[0], RIM[3] - RIM[1]), (RIM[0] + RIM[2]) / 2
    return spot(i, r, (RIM[1] + RIM[3]) / 2) + M @ np.array([0, over, 0]), M, long / 2, side(i, r)[1]


def plate_signs(i):
    """What a plate carries: a rune on a cut corner, on a long side its sigil between two small marks."""
    if i % 2:
        return RUNES[CORNER[i]]
    mark = ['   #   ', '  ###  ', ' ## ## ', '  ###  ', '   #   ']
    return [m + row + m for m, row in zip(mark, SIGILS[i])]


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
    wet = np.clip((4.6 - y) / 3 + (clouds(c.world * np.array([1, .3, 1]), .8, 31) - .5) * .9, 0, 1) * .45
    c.px[..., :3] = (c.px[..., :3] * (1 - wet[..., None]) + np.array([14, 22, 24]) * wet[..., None]).astype(np.uint8)
    salt = (clouds(c.world * np.array([1, .22, 1]), .55, 77) > .8) & (y > 4.6) & (y < 11)
    c.px[salt, :3] = (c.px[salt, :3] * .7 + np.array([150, 160, 150]) * .3).astype(np.uint8)


def waterline(c):
    """Lime where the water stood, darkness under it."""
    y = c.world[..., 1]
    ring = (np.abs(y - 12.55 - (clouds(c.world, .8, 3) - .5) * .5) < .19) | ((np.abs(y - 9.9) < .17) & (speckle(c.world, .4, 8) > .5)) | ((np.abs(y - 7.2) < .17) & (speckle(c.world, .4, 9) > .7))
    c.px[ring, :3] = (c.px[ring, :3] * .35 + np.array([196, 205, 190]) * .65).astype(np.uint8)
    k = np.clip((11.8 - y) / 11, 0, .75)[..., None]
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
    r, y = WALL + .2, 6.9
    octa(b, (0, y), 2.3, -r - .25, -WALL + .4, 'z', BRASS.but(tone=.46), caps=(True, False))
    octa(b, (0, y), 1.9, -r - .4, -r, 'z', BRASS.but(tone=.3), caps=(True, False))
    lid = BRASS.but(tone=.64)
    for s in (1, -1):
        for t in (1, -1):
            bar(b, (s * 1.75, y, -r - .5), (s * .5, y + t * .95, -r - .5), .36, .3, lid, over=.1)
        bar(b, (-.6, y + s * .98, -r - .5), (.6, y + s * .98, -r - .5), .36, .28, lid)
    octa(b, (0, y), .62, -r - .62, -r - .3, 'z', IRIS, caps=(True, False))
    b.box((-.17, y - .45, -r - .72), (.17, y + .45, -r - .5), DARK)


def tap(b):
    """A brass tap low on the front left corner."""
    def box(frm, to, mat=BRASS, **more):
        b.box([v + o for v, o in zip(frm, move)], [v + o for v, o in zip(to, move)], mat, turn=(0, 45, 0), about=(0, 0, 0), **more)
    move = (WALL + CUT - 6.15, .9, 0)
    box((6.0, 4.7, -.6), (6.6, 5.9, .6), BRASS.but(tone=.4))
    box((6.5, 5.0, -.28), (7.9, 5.6, .28), BRASS.but(along='x', tone=.46))
    box((7.0, 4.85, -.42), (7.6, 5.85, .42), BRASS.but(tone=.54))
    box((7.16, 5.8, -.15), (7.44, 6.45, .15))
    box((7.05, 6.4, -.8), (7.55, 6.7, .8), BRASS.but(tone=.6))
    box((7.75, 4.3, -.27), (8.3, 5.45, .27), BRASS.but(tone=.5))
    box((7.68, 4.05, -.34), (8.38, 4.35, .34), BRASS.but(tone=.62))


def handle(b, s):
    """An iron ring on a plate, to carry the tub by."""
    x = s * WALL
    b.box((x - s * .2, 6.3, -1.0), (x + s * .32, 8.0, 1.0), BLACK.but(tone=.5), skip=('west' if s > 0 else 'east',)).draw(('east', 'west'), rivets((.14, .15), (.86, .15), (.14, .75), (.86, .75)))
    b.box((x + s * .2, 6.85, -.42), (x + s * .85, 7.6, .42), BLACK.but(tone=.6))
    ring = [(x + s * .62, 7.1 - 1.15 + 1.15 * math.cos(t), 1.25 * math.sin(t)) for t in (math.radians(a) for a in (26, 78, 129, 180, 231, 282, 334))]
    tube(b, ring, .34, .34, BLACK.but(tone=.64))


def basin_moving(g):
    # the winch on the post: a drum inside, a crank outside
    x, z, y = POST[0], POST[2], 16.4
    w = g.part('winch', pivot=(x, y, z))
    w.prism('x', (y, z), .8, x + .65, x + 2.5, BLACK.but(tone=.6), caps=(False, False))
    for at in (x + .6, x + 2.25):
        w.prism('x', (y, z), 1.25, at, at + .3, BRASS, sides=8, first=22.5)
    w.prism('x', (y, z), .5, x - 1.35, x - .5, BLACK.but(tone=.5))
    bar(w, (x - 1.1, y - .4, z), (x - 1.1, y - 2.7, z), .9, .4, BLACK.but(tone=.52))
    w.prism('x', (y - 2.4, z), .42, x - 3.3, x - 1.15, OAK.but(along='x', tone=.6))

    c = g.part('cradle', pivot=GRIP)
    M = BLACK.but(tone=.56)
    at = lambda x, y, z: np.array(GRIP) + (x, y, z)
    X, Y, Z = RING
    # a ring, a hinge behind the blade's end, and two curved arms that come round it and close from both sides
    for s in (1, -1):
        bar(c, at(s * .42, 1.5, Z), at(s * .42, Y - .1, Z), .26, .4, M)
        tube(c, [at(s * .1, 1.3, Z), at(s * 1.5, 1.25, Z - .25), at(s * 2.45, .55, Z - .9), at(s * 2.5, -.5, Z - 1.6), at(s * 1.7, -1.15, 0)], .66, .8, M, across=(0, 0, 1))
        c.box(at(s * .74, -1.85, -.75), at(s * 1.75, -.75, .75), BRASS.but(tone=.52))
        c.box(at(s * .7, -.85, -.55), at(s * 1.2, -.3, .55), BRASS.but(tone=.62))
        c.box(at(s * 2.3, -.45, Z - 1.75), at(s * 2.85, .4, Z - .75), M.but(tone=.64))
    c.box(at(-.7, Y - .3, Z - .2), at(.7, Y, Z + .2), M)
    octa(c, (GRIP[0], GRIP[1] + 1.3), .6, GRIP[2] + Z - .62, GRIP[2] + Z + .62, 'z', BRASS.but(tone=.6))

    h = g.part('chain', pivot=HANG, item=False)
    links(h, HANG, (HANG[0], HANG[1] - CHAIN, HANG[2]), pitch=1.8)

    # marks that shine: on the plates, on the inside over the water, and the line along the lip
    s = g.part('sigils', pivot=(0, 13, 0), item=False)
    for i in range(8):
        mid, M2, long, half = rim_plate(i, .06)
        s.box(mid - (long, .01, half), mid + (long, .01, half), MARK, turn=angles(M2), about=mid, only=('up',)).draw('up', on_plate(sign, plate_signs(i), halo=HALO))
        h = 13.75 + .03 * (i % 2)
        far, half = side(i, GROOVE)
        s.box((far - 1 / D / 2, h, -half), (far + 1 / D / 2, h + .01, half), MARK.but(ramp=['E1E1E1']), turn=(0, 45 * i, 0), about=(0, 0, 0), only=('up',))
        n = 1 if i % 2 else 3
        far, half = side(i, INNER - .05)[0], n * 1.1
        inside = s.box((far - .01, 10.75, -half), (far, 12.42, half), MARK, turn=(0, 45 * i, 0), about=(0, 0, 0), only=('west',))
        inside.draw('west', band(i, n))
    for x in s.boxes:
        x.ghost = True

    p = g.part('water', pivot=(0, FULL, 0))
    r = CLEAR + .03
    top = p.box((-r, FULL - .01, -r), (r, FULL, r), POOL, only=('up',))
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
            if k:
                c.dot(round(k * c.w / count - .5), 2, (190, 190, 190))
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
    inside = np.abs(x) + np.abs(z) < (INNER + CUT) * math.sqrt(2)          # the tub's corners are cut
    c.px[..., :3] = np.clip(np.round(g / 14) * 14, 0, 255)[..., None].astype(np.uint8)
    c.px[..., 3] = np.where(inside, np.where(shine, 215, 168), 0)


# ---- the altar

WOODEN = TOP - .14                                                         # the table's own top, just under that of the cloth
FRONT = -7.4                                                               # its front edge: the row of lights lies at z -6.5
TILT = 81.0                                                                # the front panel: how steep,
PANEL = (11.6, -6.45)                                                      # where its upper edge is (y, z),
DESK = 8.85                                                                # and its length down the slope
STONE_R = 1.17                                                             # half a rune stone
CLAWS = (9.6, 5.5, 10.4)                                                   # the crystals' claws: x, z, and where they stand
FLOATS = 3.35                                                              # the middle of a crystal over that


def desk(x, s, out=0.0):
    """A point of the front panel: x, 's' down the slope from its upper edge, 'out' over its surface."""
    a = math.radians(TILT)
    return np.array([x, PANEL[0] - s * math.sin(a) + out * math.cos(a), PANEL[1] - s * math.cos(a) - out * math.sin(a)])


def rune_places():
    """(x, s) of the eight stones: an arc open to the top, all the same way apart."""
    rx, ry, s0 = 6.3, 6.6, .42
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

    # foot, body, a pillar at each corner, mouldings
    b.box((-7.9, 0, -8.0), (7.9, 1.3, 7.8), DEEP, skip=())
    b.box((-7.5, 1.2, -7.7), (7.5, 2.7, 7.4), DEEP.but(tone=.56), skip=('down',))
    b.box((-6.4, 2.6, -6.2), (6.4, 11.6, 6.3), DEEP.but(tone=.4), skip=('down', 'up', 'north')).draw('south', seal).draw(('east', 'west'), panel)
    for s in (1, -1):
        for z0, z1 in ((-6.2, -4.3), (4.1, 6.9)):
            b.box((s * (4.0 if z0 > 0 else 6.0), 2.6, z0), (s * 7.05, 10.7, z1), DEEP, skip=('down', 'up')).draw(('east', 'west', 'south'), panel)
        b.box((s * 6.0, 2.6, -6.15), (s * 7.3, 3.6, 7.15), DEEP.but(tone=.58), skip=('down',))
        b.box((s * 3.8, 2.6, 4.0), (s * 7.28, 3.58, 7.13), DEEP.but(tone=.58), skip=('down',))
        b.box((s * 6.0, 10.6, -6.15), (s * 7.5, 11.7, 7.3), DEEP.but(tone=.6), skip=('up',))
    b.box((-7.45, 10.62, 5.9), (7.45, 11.68, 7.25), DEEP.but(tone=.6), skip=('up',))

    # the top: walnut with a brass band, a strip of slate along its front for the row of lights and the hilt
    b.box((-8, 11.55, FRONT), (8, WOODEN, 7.9), WALNUT).draw('up', table)
    b.box((-8.12, 12.0, FRONT - .12), (8.12, 12.45, 8.02), BRASS, skip=('up', 'down'))
    b.box((-7.67, 12.5, FRONT + .15), (7.67, TOP - .06, -3.3), SLATE.but(tone=.34), only=('up', 'north', 'east', 'west')).draw('up', strip)
    # the front: slate in a walnut frame
    on_desk(b, -7.8, 7.8, -.1, DESK, -1.3, 0, WALNUT, skip=('south',))
    on_desk(b, -7.55, 7.55, .0, DESK - .2, -.5, .12, SLATE, skip=('down', 'south')).draw('up', chart)
    for s in (1, -1):                                      # a thin brass bead on both sides
        on_desk(b, s * 7.62, s * 7.95, -.05, DESK - .02, -.8, .3, BRASS.but(along='z', tone=.5), skip=('down',))
    on_desk(b, -7.9, 7.9, DESK - .42, DESK + .06, -.9, .62, BRASS.but(along='x', tone=.55))
    for i, (x, s) in enumerate(rune_places()):
        for (r, k, low, high, mat) in ((STONE_R + .17, .74, .05, .3, BRASS.but(tone=.46)), (STONE_R, 5 / 7, .1, .44, GEM.but(seed=i))):
            one = on_desk(b, x - r, x + r, s - r * k, s + r * k, low, high, mat, skip=('down',))
            on_desk(b, x - r * k, x + r * k, s - r, s + r, low, high - .02, mat, skip=('down',))
        one.draw('up', engraved(flip(RUNES[i]), x=1, fill='0D0E13', lip=.22))

    runner(b)
    for s in (1, -1):
        sconce(b, s)
    candle(b, 6.6, 6.8, 2.5, 1)                            # the flames of the high ones stand between two of the floating runes, as the smith sees them
    candle(b, 4.8, 7.0, 1.5, 2)
    books(b)
    candle(b, -6.5, 6.8, .75, 3, WOODEN + 1.84)
    candle(b, -3.1, 7.0, 1.9, 4)
    return altar_moving(g)


def strip(c):
    """Slate along the front: a thin line of brass round it, and a short mark every two units at its back."""
    line, pale = rgb('8A6A2C'), rgb('3A4054')
    c.px[0] = c.px[c.h - 3] = line                         # (the cloth hides its last two rows)
    c.px[:, 0] = c.px[:, c.w - 1] = line
    for k in range(-3, 4):
        x = c.w // 2 + k * 6
        c.px[c.h - 5 if k % 2 else c.h - 6:c.h - 4, x] = pale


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
    for z in (-4.5, -1.5, 1.5, 4.6, 6.3):
        y = int((z - FRONT) * D)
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
    # in the lower corners a star and a quarter ring
    for side_ in (1, -1):
        u, v = side_ * x - 6.1, s - 7.15
        lay((np.abs(np.hypot(7.55 - side_ * x, 8.6 - s) - 2.75) < px * .55), pale)
        lay(((np.abs(u) < px * .55) & (np.abs(v) < .72)) | ((np.abs(v) < px * .55) & (np.abs(u) < .72)) | (np.abs(u) + np.abs(v) < .4), brass)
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
    """Two books at the back, a candle stands on them."""
    for k, (x0, x1, z, colour) in enumerate(((-7.7, -4.5, 5.8, '5A1F1C'), (-7.4, -4.9, 5.95, '1F4A3A'))):
        m = Mat([mix(colour, '000000', .5), colour, mix(colour, 'FFFFFF', .2)], 'leather', edge=.25, tone=.5)
        y = WOODEN + .93 * k
        b.box((x0, y, z), (x1, y + .2, z + 1.95), m, skip=('down',))
        b.box((x0 + .15, y + .15, z + .12), (x1 - .15, y + .75, z + 1.85), PAGES)
        b.box((x0, y + .7, z), (x1, y + .9, z + 1.95), m)
        b.box((x0 - .02, y + .02, z + 1.8), (x1 + .02, y + .88, z + 2.02), m)


def runner(b):
    """A velvet cloth across the top, the weapon's bed: it hangs down at both ends, with a gold hem and tassels."""
    z0, z1 = -3.5, 3.75
    b.box((-8.25, TOP - .3, z0), (8.25, TOP, z1), VELVET, skip=('down',)).draw('up', woven).draw('up', gold)
    for s in (1, -1):
        b.box((s * 8.1, 6.4, z0), (s * 8.3, TOP - .05, z1), VELVET, skip=('up',)).draw(('east', 'west'), hang)
        for k in range(6):
            z = z0 + .35 + k * (z1 - z0 - 1.2) / 5
            b.box((s * 8.1, 5.5 - .1 * (k % 2), z), (s * 8.32, 6.45, z + .5), BRASS.but(along='y', tone=.58), skip=('up',))


def woven(c):
    """Eight rays round a ring, darker thread in the velvet, so that an empty altar waits for something."""
    x, z = c.local[..., 0], c.local[..., 2] - c.local[c.h // 2, 0, 2]
    r, a, w = np.hypot(x, z), np.arctan2(z, x), .6 / D
    on = (np.abs(r - 2.75) < w) | (np.abs(r - 1.15) < w)
    for k in range(8):
        t = math.pi * k / 4 + math.pi / 8
        on |= (np.abs(r * np.sin(a - t)) < w * .8) & (np.cos(a - t) > 0) & (r > 1.5) & (r < 2.4)
    for s in (1, -1):                                      # and a lozenge on each side
        on |= np.abs(np.abs(x - s * 5.0) + np.abs(z) - 1.5) < w * 1.2
        on |= np.abs(x - s * 5.0) + np.abs(z) < .5
    c.px[on, :3] = np.clip(c.px[on, :3] * .55 + np.array(rgb('A07BC8')[:3]) * .42, 0, 255).astype(np.uint8)


def gold(c):
    for y in (1, c.h - 2):
        c.px[y, :] = rgb('B8923C')
        c.px[y, ::3] = rgb('E0C069')


def hang(c):
    gold_at = rgb('B8923C')
    c.px[:, 1] = c.px[:, c.w - 2] = gold_at
    c.px[c.h - 2, 1:c.w - 1] = gold_at
    c.rows(LID, {'#': 'B8923C'}, (c.w - 9) // 2, 6)


def sconce(b, s):
    """An arm at the back corner that ends in a claw; a crystal floats over it."""
    x, z, y = s * CLAWS[0], CLAWS[1], CLAWS[2]
    b.box((s * 7.0, 7.3, z - .8), (s * 7.4, 10.3, z + .8), BRASS.but(tone=.46, along='y')).draw(('east', 'west'), rivets((.5, .1), (.5, .85)))
    tube(b, [(s * 7.3, 8.0, z), (s * 8.3, 7.9, z), (s * 9.2, 8.4, z), (x, 9.4, z), (x, y - .2, z)], (.8, .6), (.7, .6), BRASS.but(tone=.52), across=(0, 0, 1))
    b.prism('y', (x, z), 1.0, y - .3, y + .2, BRASS.but(tone=.5), caps=(True, True))
    b.prism('y', (x, z), .45, y + .15, y + .7, BRASS.but(tone=.5, along='y'), caps=(False, True))
    for k in range(4):
        d = turned(0, 90 * k + 45, 0) @ np.array([1.0, 0, 0])
        p = np.array([x, y, z])
        tube(b, [p + d * .4 + (0, .25, 0), p + d * 1.2 + (0, .75, 0), p + d * 1.12 + (0, 1.85, 0)], (.36, .28), (.36, .28), BRASS.but(tone=.58))


def candle(b, x, z, high, seed, y=None):
    rng = np.random.default_rng(seed)
    y = WOODEN if y is None else y
    b.prism('y', (x, z), .85, y - .05, y + .22, BRASS.but(tone=.5), caps=(False, True))
    b.prism('y', (x, z), .56, y + .2, y + high, WAX.but(seed=seed), caps=(False, True), cap=WAX.but(tone=.75))
    for k in range(3):
        a = rng.uniform(0, 360)
        d = turned(0, a, 0) @ np.array([.56, 0, 0])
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
    horned(g.part('cradle', pivot=(0, TOP, 5.0)))

    for i, (x, s) in enumerate(rune_places()):
        mid = desk(x, s, .42)
        p = g.part(f'rune_{i}', pivot=mid, item=False)
        e = on_desk(p, x - STONE_R, x + STONE_R, s - STONE_R, s + STONE_R, .5, .51, MARK, only=('up',))
        e.ghost = True
        e.draw('up', lit_stone(flip(RUNES[i])))

    for name, s in (('crystal_left', 1), ('crystal_right', -1)):
        x, z, y = s * CLAWS[0], CLAWS[1], CLAWS[2] + FLOATS
        crystal(g.part(name, pivot=(x, y, z)), x, y, z, .92, .8, 2.0)

    r = g.part('ring', pivot=(0, HALO_Y, 0), item=False)
    sides, far = 20, 8.6
    half = far * math.tan(math.pi / sides)
    for i in range(sides):                                 # a wide crown of signs that opens a little upward
        e = r.box((far - .01, HALO_Y - 1.17, -half), (far, HALO_Y + 1.17, half), MARK, turn=angles(turned(0, 360 * i / sides, 0) @ turned(0, 0, -14)), about=turned(0, 360 * i / sides, 0) @ np.array([far, HALO_Y, 0]),
                  only=('east', 'west'))
        move = e.about - np.array([far, HALO_Y, 0])
        e.frm, e.to = e.frm + move, e.to + move
        e.ghost = True
        e.draw(('east', 'west'), ring_signs(i))
    return g


HALO_Y = 28.6                                                              # the ring of signs


def horned(c):
    """A horned skull that lies behind the weapon and looks up at the smith; its horns go round the weapon's ends."""
    at, look = np.array((0, TOP, 5.0)), (18, 0, 0)
    M = turned(*look)

    def box(frm, to, mat, **more):
        return c.box(np.array(frm) + at, np.array(to) + at, mat, turn=look, about=at, **more)
    box((-1.3, 1.35, -.55), (1.3, 3.35, 1.3), BONE.but(tone=.56))                                        # the skull,
    box((-.95, 3.25, -.35), (.95, 3.65, 1.0), BONE.but(tone=.6), skip=('down',))
    box((-1.42, 2.22, -.86), (1.42, 2.72, -.2), BONE.but(tone=.64))                                         # brows,
    for s in (1, -1):
        box((s * .5, 1.38, -.66), (s * 1.14, 2.3, -.5), DARK)                                           # eyes,
        box((s * .75, 1.0, -.85), (s * 1.42, 1.6, .2), BONE.but(tone=.6))                                # cheeks,
    box((-.44, 1.3, -.9), (.44, 2.4, .2), BONE.but(tone=.66))                                           # muzzle,
    box((-.8, .1, -.95), (.8, 1.48, .5), BONE.but(tone=.52)).draw('north', nose)
    box((-.62, -.05, -1.15), (.62, .75, .3), BONE.but(tone=.58)).draw('north', teeth)
    box((-.46, 2.65, -.75), (.46, 3.5, -.45), BRASS.but(tone=.56))                                       # a stone on its brow
    box((-.25, 2.8, -.9), (.25, 3.32, -.7), IRIS, skip=('down',))
    for s in (1, -1):
        line = smooth([at + M @ np.array((s * .9, 2.8, .4)), (s * 2.4, 16.25, 6.1), (s * 4.3, 15.75, 6.1), (s * 6.1, 14.7, 5.2), (s * 7.75, 14.1, 3.3), (s * 8.1, 14.25, 1.0), (s * 7.5, 15.75, -1.2)], 11)
        tube(c, line, (1.6, .4), (1.5, .38), lambda k: HORN.but(tone=.3 + .05 * k))
        tube(c, [at + M @ np.array((s * 1.12, 2.86, .4)), at + M @ np.array((s * 1.5, 2.95, .5))], 1.85, 1.75, BRASS.but(tone=.5))
    for x in c.boxes:
        if x.to[1] - x.frm[1] > 1 and any(m.ramp == HORN.ramp for m in x.mats.values()):
            x.draw(('north', 'south', 'east', 'west'), grown)


def grown(c):
    """Rings of growth across a horn."""
    y = np.floor(c.local[..., 1] * D + .5).astype(int)
    c.px[y % 3 == 0, :3] = (c.px[y % 3 == 0, :3] * .8).astype(np.uint8)


def nose(c):
    """Two slits low on the muzzle."""
    m, y = c.w // 2, c.h // 3
    for x in (m - 1, m + (c.w % 2)):
        c.px[y:y + 2, x, :3] = rgb('1A1410')[:3]
    c.px[:y - 1, m, :3] = (c.px[:y - 1, m, :3] * .8).astype(np.uint8)


def teeth(c):
    c.px[c.h - 1, ::2, :3] = rgb('2A211A')[:3]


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


_cache = {}


def weapon(id='spirit_sword', sequence=6, awake=True, hilt='leather'):
    """The real weapon out of its mesh files: [(quads, picture)] in its own units."""
    key = id, sequence, awake, hilt
    if key not in _cache:
        out, tints = [], [rgb(c)[:3] for c in forge_kit.colours(sequence)]
        for layer in ('body', hilt, 'awake' if awake else 'asleep'):
            with open(os.path.join(ASSETS, 'gear/spirit_forge', f'{id}_{layer}.mesh.json')) as f:
                data = json.load(f)
            image, by = Image.open(os.path.join(ASSETS, data['texture'].split(':')[1])).convert('RGBA'), {}
            for p in data['parts']:
                for kind in ('lit', 'glow'):
                    for q, t in zip(p[kind], p.get(kind + '_tint') or [-1] * len(p[kind])):
                        c = np.array(q[:12], float).reshape(4, 3)
                        n = np.cross(c[3] - c[0], c[1] - c[0])
                        by.setdefault(t, []).append((c, tuple(q[12:16]), n / max(1e-9, np.linalg.norm(n)), 15 if kind == 'glow' else 0))
            out += [(quads, image if t < 0 else painted(image, '%02X%02X%02X' % tints[t])) for t, quads in by.items()]
        _cache[key] = out
    return _cache[key]


def ground():
    g = _cache.get('ground')
    if g is None:
        g = Gear('ground', 1)
        g.part('all').box((-40, -1, -40), (40, 0, 40), Mat(['4A4E50', '54585A', '5E6365', '686D6F'], 'cast', rough=.35, edge=0, shade=0, tone=.5), only=('up',)).draw('up', tiles)
        g.paint(rays=4)
        _cache['ground'] = g
    return g.quads(), g.image


def tiles(c):
    for k in range(0, c.w, 16):
        c.px[(k + 8) % c.h, :, :3] = (c.px[(k + 8) % c.h, :, :3] * .82).astype(np.uint8)
        c.px[:, (k + 8) % c.w, :3] = (c.px[:, (k + 8) % c.w, :3] * .82).astype(np.uint8)


def eyes(items, size=(760, 620), at=(0, 15, 0), eye=(0, 25.9, -32), fov=56, back=(44, 48, 57)):
    """As the smith sees it, who stands there."""
    return render([ground()] + items, eye, at, size, fov=fov, back=back)


def played(items, lines, size=(560, 480), eye=(0, 25.9, -26), at=(0, 15.5, 0), fov=58, world='dark'):
    """The same with the minigame over it, drawn by the game's own classes (stations_preview.py). lines: what StationsDump is told."""
    import stations_preview as sp
    sp.CLASSES = FORGE
    block = lambda p: np.array(p, float) / 16 + (.5, 0, .5)
    eye, packed, day = block(eye), *(sp.DAY if world == 'day' else sp.NIGHT)
    canvas = sp.Canvas(sp.Camera(eye, block(at), fov), size, world, 0.0)
    late = []
    for quads, image in items:
        tex = np.asarray(image.convert('RGBA'), float) / 255
        h, w = tex.shape[:2]
        faces = {'solid': [], 'soft': []}
        for c, (x, y, sw, sh), n, glow in quads:
            thin = tex[y:y + sh, x:x + sw, 3]
            uv = np.array([(x, y), (x + sw, y), (x + sw, y + sh), (x, y + sh)]) / (w, h)
            row = np.concatenate([block(c) - canvas.camera.eye, np.clip(uv, 0, .99999), np.repeat(n[None] if not glow else [(.2, 1, -.7)], 4, 0)], 1)[[0, 3, 2, 1]]
            faces['soft' if ((thin > .1) & (thin < .98)).any() else 'solid'].append((row, glow))
        for way, rows in faces.items():
            if rows:
                p = np.array([r for r, _ in rows])
                light = np.array([[1.0 if g else 0 if world == 'day' else .7] * 4 for _, g in rows])
                late.append((way, (p, np.ones(p.shape[:2] + (4,)), light), tex))
    for way, mesh, tex in sorted(late, key=lambda e: e[0] != 'solid'):
        canvas.faces(mesh, tex, way)
    if lines:
        sheet_ = np.asarray(sp.fx.stations_sheet()).astype(float) / 255
        for mesh, way in zip(sp.dump([f'at {eye[0]} {eye[1]} {eye[2]} {packed} {day}', *lines]), ('solid', 'soft', 'glow')):
            canvas.faces(mesh, sheet_, way)
    return canvas.picture()


FORGE = None                                                               # --forge


def cells(id, sequence=0):
    """The weapon's outline, as StationsDump wants a blade."""
    import stations_preview as sp
    return '/'.join(sp.outline(id, sequence))


# ---- the basin at work

def grip(water, over, lean=(0, 0), rise=0.0):
    """(turn, where the blade's upper end is) as BasinShape has it. over: how much of the blade is over the water. lean: to the smith's right, toward him."""
    foot = EMPTY + (FULL - EMPTY) * water / 3 if water > .02 else DRY + over / (1 - UNDER) * UNDER
    R = turned(-lean[1], 0, lean[0])
    return R, np.array((0, foot + rise, 0)) + R @ np.array((0, over, 0))


def basin_pose(at=None):
    """Where the moving parts are while the tongs hold 'at' (see grip), or up."""
    R, to = at or (np.eye(3), np.array(GRIP, float))
    way = to + R @ np.array(RING) - HANG
    far = float(np.linalg.norm(way))
    turn = turned(-math.degrees(math.asin(way[2] / far)), 0, math.degrees(math.atan2(way[0], -way[1])))
    return {'cradle': (R, to - GRIP), 'chain': (turn @ np.diag([1, far / CHAIN, 1]), np.zeros(3)), 'winch': (turned(WINCH * (far - .3), 0, 0), np.zeros(3))}


def basin_shown(g, at=None, water=3.0, colour='3F6FD0', glow=None, extra=(), own=True):
    out = shown(g, {**basin_pose(at), 'water': place(move=(0, (EMPTY - FULL) * (1 - water / 3), 0))}, {'water': colour, 'sigils': glow or '000000'},
                hide=[n for n, off in (('sigils', not glow), ('water', not own or water <= 0)) if off])
    return out + list(extra)


# how a real weapon hangs in the tongs: its scale, its turn, and the point of it that is at the grip
HANGS = {'spirit_dagger': (.80, (0, 0, 180), (0, -5.0, 0)), 'spirit_sword': (.55, (0, 0, 180), (0, -6.0, 0)), 'spirit_rapier': (.50, (0, 0, 180), (0, -5.0, 0)),
         'spirit_katana': (.43, (0, 0, 180), (1.6, -9.4, 0)), 'spirit_spear': (.30, (0, 0, 180), (0, -18.4, 0)), 'spirit_scythe': (.33, (0, 0, 160), (1.5, -16.4, 0))}


def hung(id, at, **how):
    k, turn, hold = HANGS[id]
    R, to = at
    M = R @ turned(*turn) * k
    return [(moved(q, M, to - M @ np.array(hold)), im) for q, im in weapon(id, **how)]


def basin_line(water, sequence=7, blade='spirit_sword', progress=None, lean=(0, 0), **more):
    """A line for StationsDump, and where the tongs are then."""
    import stations_preview as sp
    metal = 0 if sequence >= 7 else 1 if sequence >= 4 else 2
    k = dict(water=water, time=44, metal=metal, vein='0x' + VEINS[sequence], heatBefore=.82)
    if progress is None:
        return sp.shape('basin', **k), None
    rows = cells(blade, sequence).split('/')
    cell = min(1.06 / 12, 1.06 / len(rows[0]), .5 / len(rows)) * 16
    t = min(1, progress / .07)
    rise = 5.76 * (1 - t * t * (3 - 2 * t))
    return (sp.shape('basin', **{**k, **dict(billet=True, quenching=True, progress=progress, leanX=lean[0] / 24, leanY=lean[1] / 24, blade='/'.join(rows), bothWays=True), **more}),
            grip(water, len(rows[0]) * cell * (1 - UNDER), lean, rise))


def basin_played(g, glow=None, world='dark', size=(560, 480), view_from=None, **how):
    line, at = basin_line(**how)
    return played(basin_shown(g, at, how['water'], glow=glow, own=False), [line], size, world=world, **(view_from or {}))


def look_basin(folder, g):
    os.makedirs(folder, exist_ok=True)
    save = lambda im, n: im.save(os.path.join(folder, n))
    rest = basin_shown(g)
    save(sheet([view(rest, y, p, (470, 560)) for y, p in ((0, 30), (35, 25), (90, 12), (180, 25), (325, 35), (0, 80), (0, 5), (215, 20))], 4), 'basin_round.png')
    hang = grip(2, 10.2, (8, 5))
    save(sheet([eyes(i, at=(0, 17, 0), fov=62) for i in (rest, basin_shown(g, hang, 2, 'B04838', VEINS[2], hung('spirit_sword', hang, sequence=2)))], 2), 'basin_eye.png')
    if FORGE:
        jobs = [dict(water=3), dict(water=2, progress=.02), dict(water=2, progress=.25, lean=(3, 0), glow='58C95A'), dict(water=2, progress=.42, lean=(20, 0), glow='58C95A'),
                dict(water=1, progress=.6, lean=(-9, 12), sequence=2, blade='spirit_katana', glow=VEINS[2]), dict(water=0, progress=.9, lean=(-3, 0)),
                dict(water=2, progress=.3, lean=(-14, -6), world='day'), dict(water=2, progress=.35, lean=(6, 0), glow='58C95A', view_from=dict(eye=(25, 27, -14), at=(0, 15, 0)))]
        save(sheet([basin_played(g, **j) for j in jobs], 4), 'basin_work.png')
    g.image.resize((g.image.width * 3, g.image.height * 3), Image.NEAREST).save(os.path.join(folder, 'basin_texture.png'))


# ---- the altar at work

LIE = (0, TOP + BLADE_UP, 0)                                               # the weapon's middle goes here, as the minigame's blade: it floats a hair over the cloth
# how a real weapon lies on the altar: its scale, and the point of it (x, y) that goes to LIE. Its tip to the smith's left
LIES = {'spirit_dagger': (.62, (0, 3.6)), 'spirit_sword': (.49, (0, 7.5)), 'spirit_rapier': (.44, (0, 10.0)), 'spirit_katana': (.385, (0, 7.9)), 'spirit_spear': (.27, (0, 6.3)),
        'spirit_scythe': (.285, (-6.5, 4.0))}


def lying(id):
    """Its turn on the altar: tip to +x, flat up and a little to the smith, edge to the front (the scythe's blade to the back, where there is room)."""
    a, way = math.radians(TIPPED), -1 if id == 'spirit_scythe' else 1
    y, z = np.array((1.0, 0, 0)), np.array((0, math.cos(a), -math.sin(a))) * way
    return np.stack([np.cross(y, z), y, z], 1)


def laid(id='spirit_sword', **how):
    k, (x, y) = LIES[id]
    M = lying(id) * k
    return [(moved(q, M, np.array(LIE) - M @ np.array((x, y, 0))), im) for q, im in weapon(id, **how)]


def altar_shown(g, lit=(), sequence=6, turn=0.0, flash=None, bob=0.0, awake=False, extra=()):
    v, k = VEINS[sequence], CORES[sequence]
    poses = {'ring': place(turned(0, turn, 0)), 'crystal_left': place(move=(0, bob, 0)), 'crystal_right': place(move=(0, -bob, 0))}
    hide = [f'rune_{i}' for i in range(8) if i not in lit] + ([] if awake else ['ring'])
    colours = {f'rune_{i}': k if i == flash else v for i in range(8)}
    colours.update(ring=v, crystal=mix(v, 'FFFFFF', .15) if lit else mix(v, '404048', .45))
    colours = {n: '%02X%02X%02X' % tuple(rgb(c)[:3]) for n, c in colours.items()}
    return shown(g, poses, colours, hide) + list(extra)


def altar_line(sequence=4, blade='spirit_sword', rune=None, **more):
    import stations_preview as sp
    at = [v for i in range(5) for v in (round(.5 + (i - 2) * .22, 3), 1.35, .5)]
    k = dict(billet=True, runes=1, at=at, litAge=[2.2 if i == rune else 1000 for i in range(5)], row=4, done=0, light=0, metal=0 if sequence >= 7 else 1 if sequence >= 4 else 2,
             vein='0x' + VEINS[sequence], blade=cells(blade, sequence), time=44)
    return sp.shape('altar', **{**k, **more})


def altar_played(g, lit=(), awake=False, flash=None, world='dark', size=(560, 480), view_from=None, extra=(), **how):
    q = how.get('sequence', 4)
    return played(altar_shown(g, lit, q, 12, flash, awake=awake, extra=extra), [altar_line(**how)], size, world=world, **(view_from or {}))


def look_altar(folder, g):
    os.makedirs(folder, exist_ok=True)
    save = lambda im, n: im.save(os.path.join(folder, n))
    rest = altar_shown(g)
    save(sheet([view(rest, y, p, (560, 480)) for y, p in ((0, 30), (35, 25), (90, 12), (180, 25), (325, 35), (0, 80), (0, 5), (215, 20))], 4), 'altar_round.png')
    save(sheet([eyes(rest), eyes(altar_shown(g, range(8), 6, 20, 7, awake=True, extra=laid('spirit_sword', sequence=6)))], 2), 'altar_eye.png')
    if FORGE:
        floating = [(moved(q, turned(0, 25, 0) @ lying('spirit_sword') * .6, np.array((0, 18.4, 0)) - turned(0, 25, 0) @ lying('spirit_sword') @ np.array((0, 7.5, 0)) * .6), im)
                    for q, im in weapon('spirit_sword', 4)]
        jobs = [dict(runes=0, row=0), dict(lit=range(2), rune=3, showing=True), dict(lit=range(4), flash=3, done=2, light=.5, aimed=1), dict(lit=range(6), flash=5, rune=0, done=3, light=.72),
                dict(lit=range(3), sequence=1, blade='spirit_scythe', done=1, light=.2, wrong=2, row=7), dict(lit=range(8), awake=True, billet=False, finished=True, runes=0, finishedAge=30, extra=floating),
                dict(lit=range(4), rune=2, done=2, light=.5, world='day'), dict(lit=range(5), rune=1, done=3, light=.6, view_from=dict(eye=(25, 27, -14), at=(0, 15, 0)))]
        save(sheet([altar_played(g, **j) for j in jobs], 4), 'altar_work.png')
    save(sheet([eyes(altar_shown(g, range(n), q, 15 * n, n - 1, awake=n == 8, extra=laid(w, sequence=q, awake=n == 8)), (500, 440)) for n, q, w in (
        (1, 9, 'spirit_dagger'), (2, 8, 'spirit_sword'), (3, 7, 'spirit_rapier'), (4, 5, 'spirit_katana'), (5, 4, 'spirit_spear'), (6, 3, 'spirit_scythe'), (7, 2, 'spirit_sword'), (8, 1, 'spirit_katana'))], 4), 'altar_lit.png')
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
    return g.in_slot(28, 146 if g.name == 'spirit_basin' else 212, size=15.2, offset=(8, 0, 8))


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
    ap.add_argument('--forge', metavar='CLASSES', help='the compiled minigames (see stations_preview.py), for pictures with them over the model')
    o = ap.parse_args()
    global FORGE
    FORGE = o.forge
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
