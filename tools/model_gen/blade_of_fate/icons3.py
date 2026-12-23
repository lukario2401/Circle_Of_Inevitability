"""Pictures of keys 7 and 8 of the Eternal Edict pathway, drawn as icons.py draws the others (its @wheel and @small; the sets
are kept apart, so each script writes its own).

python3 tools/model_gen/blade_of_fate/icons3.py src/main/resources/assets/circle_of_inevitability [preview.png]

  textures/gui/ability_menus/blade_of_fate/*.png  32x32: the_loom, the_web, woven_past, a_new_fate (a violet cloth), the_blade, sever,
                                                  final_judgement (a black one), river_of_fate, eternal_edict, eternal_life (a deep blue
                                                  one), and for the guide severing_blows, eyeless
  textures/gui/blade_of_fate/*.png                16x16: when_... and then_... (the halves of a weave), past_..., cut_... and end_...
                                                  (pictures3.SIGNS3), fate_... (twelve cards)
  textures/gui/blade_of_fate/loom_*.png           the Loom screen: loom_frame 256x192, loom_drop and loom_drop_lit 16x24, loom_shuttle 32x16
  textures/gui/blade_of_fate/judgement_dark.png   256x144, over the whole screen while the Final Judgement is held
"""
import math
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import icons  # noqa: E402
from art import BRIGHT, NIGHT, RIVER, SILVER, STEEL, Ink, blur, edge, flat, glow, letter, metal, picture, ramp, soft_noise, stack  # noqa: E402
from icons import person  # noqa: E402
from icons2 import HAIR, WATER, arrow, woman  # noqa: E402
from pictures import BLUE, CLOTH, IRON, RED  # noqa: E402
from pictures3 import GOLDEN, SIGNS3, cut_line  # noqa: E402

_kept = dict(icons.WHEEL), dict(icons.SMALL)
icons.WHEEL.clear()
icons.SMALL.clear()
wheel, small = icons.wheel, icons.small

WEAVING, JUDGING, GATHERING = ('413262', '120E20'), ('363A48', '0A0B10'), ('1E4A66', '081420')
NIGHTBLADE = ('0A0C14', '1C2233', '3E4A68')
SIN, COS, TAU = math.sin, math.cos, math.tau


def star(ink, x, y, r, thin=.3, points=4, turn=0.0):
    n = points * 2
    return ink.poly([(x + (r if i % 2 == 0 else r * thin) * SIN(TAU * i / n + turn), y - (r if i % 2 == 0 else r * thin) * COS(TAU * i / n + turn)) for i in range(n)])


def heart(ink, x, y, k=1.0):
    """Its middle at (x, y), 12 units wide at k 1."""
    return ink.blob([(x + a * k, y + b * k) for a, b in ((0, -3.4), (2, -5.4), (5, -5.2), (6.4, -2.4), (5, 1.2), (0, 6), (-5, 1.2), (-6.4, -2.4), (-5, -5.2), (-2, -5.4))])


def moon(new, x, y, r, dx=.45, dy=-.25):
    return new().oval(x, y, r).cut(new().oval(x + r * dx, y + r * dy, r * .86))


def limbs(ink, joints, width=1.6):
    """A thin figure: lines through these joints."""
    for pts in joints:
        ink.line(pts, width)
    return ink


def blade(new, hilt, point, width=2.4):
    """The Blade of Fate from hilt to point: one half moonlit, one half night."""
    a, b = np.array(hilt, float), np.array(point, float)
    d = (b - a) / np.linalg.norm(b - a)
    n = np.array([-d[1], d[0]])
    q = a + d * 2.6
    w = width / 2
    late = b - d * width * 1.7
    whole = new().poly([tuple(q - n * w), tuple(late - n * w), tuple(b), tuple(late + n * w), tuple(q + n * w)])
    dark = new().poly([tuple(q), tuple(b), tuple(late + n * w), tuple(q + n * w)])
    grip = new().line([tuple(a), tuple(q)], 1.15)
    guard = new().line([tuple(q - n * (w + 1.2)), tuple(q + n * (w + 1.2))], .95)
    return stack(edge(np.maximum(np.maximum(whole.mask, grip.mask), guard.mask)), metal(whole.mask, 'B4C4DA', 'F4F9FF', 'FFFFFF'), flat(np.minimum(dark.mask, whole.mask), '161A28'),
                 metal(grip.mask, *IRON), metal(guard.mask), flat(new().dot(*a, .85).mask, BRIGHT))


# ------------------------------------------------------------------ key 7, Weave

@wheel(WEAVING)
def the_loom(new):
    """The loom, half a cloth on it, a shuttle in its threads."""
    posts = new().line([(3.8, 3.2), (3.8, 13)], 1.05).line([(12.2, 3.2), (12.2, 13)], 1.05).line([(2.8, 3.4), (13.2, 3.4)], 1.15).line([(3, 12.6), (13, 12.6)], 1.15)
    warp = new()
    for i in range(5):
        warp.line([(5.4 + i * 1.3, 3.8), (5.4 + i * 1.3, 12.2)], .42)
    cloth = new().poly([(4.8, 4), (11.2, 4), (11.2, 7.2), (4.8, 7.2)])
    stripe = new().line([(5, 5.1), (11, 5.1)], .5).line([(5, 6.3), (11, 6.3)], .5)
    s = new().poly([(4.2, 9.8), (6.4, 8.8), (9.8, 8.8), (12, 9.8), (9.8, 10.8), (6.4, 10.8)])
    return (flat(warp.mask, 'C8D8EC', .9), metal(cloth.mask, *BLUE), flat(stripe.mask, 'F4F9FF', .8), metal(posts.mask), edge(s.mask, NIGHT, .9), metal(s.mask, '6A4E22', 'C09A5A', 'F0D8A0'),
            flat(new().line([(6.6, 9.8), (9.4, 9.8)], .7).mask, 'FFFFFF'))


@wheel(WEAVING)
def the_web(new):
    """A spider's web, and what hangs in it."""
    spokes, rings = new(), new()
    c = (8, 8)
    for i in range(8):
        a = TAU * (i + .5) / 8
        spokes.line([c, (8 + 5.9 * COS(a), 8 + 5.9 * SIN(a))], .45)
    for r in (2.0, 3.8, 5.5):
        for i in range(8):
            a, b = TAU * (i + .5) / 8, TAU * (i + 1.5) / 8
            m = (a + b) / 2
            rings.curve([(8 + r * COS(a), 8 + r * SIN(a)), (8 + r * .82 * COS(m), 8 + r * .82 * SIN(m)), (8 + r * COS(b), 8 + r * SIN(b))], .42)
    drops = new().dot(8, 8, 1.25).dot(11.4, 6.6, .85).dot(5.4, 11.6, .85).dot(4.4, 6.5, .75)
    return flat(spokes.mask, 'BCD0E8'), flat(rings.mask, 'F0F6FF'), glow(drops.mask, 1.4, RIVER, .8), metal(drops.mask, *BLUE)


@wheel(WEAVING)
def woven_past(new):
    """A pane of the past, sewn in with a needle."""
    pane = new().poly([(3.6, 3.8), (10.8, 3.4), (11.4, 11.0), (4.0, 11.6)])
    inside = new().poly([(4.8, 4.9), (9.8, 4.6), (10.2, 8.9), (5.0, 9.4)])
    who = person(new(), 7.3, 5.2, .5)
    stitches = new().line([(3.2, 12.6), (4.4, 10.6)], .7).line([(5.4, 12.6), (6.4, 10.4)], .7).line([(7.6, 12.4), (8.5, 10.3)], .7)
    needle = new().line([(9.2, 13.2), (13.4, 6.2)], lambda q: .55 + .8 * SIN(math.pi * min(1, q * 1.3) / 1.3))
    t = new().curve([(8.5, 10.6), (10.6, 12.6), (12.6, 11.6), (13.0, 7.6)], .5)
    return (metal(pane.mask, *CLOTH, r=1.3), metal(inside.mask, '2C4464', '5F86AE', 'A8CAE8'), flat(np.minimum(who.mask, inside.mask), '101624'), edge(stitches.mask, NIGHT, .8), metal(stitches.mask, *RED),
            flat(t.mask, 'E4EEFA'), edge(needle.mask, NIGHT, .8), metal(needle.mask))


@wheel(WEAVING)
def a_new_fate(new):
    """Three cards; the middle one shines."""
    def card(x, y, lean, colors, mark):
        c, s = COS(lean), SIN(lean)
        at = lambda a, b: (x + a * c - b * s, y + a * s + b * c)
        body = new().poly([at(-2.1, -3.7), at(2.1, -3.7), at(2.1, 3.7), at(-2.1, 3.7)])
        inner = new().poly([at(-1.4, -3), at(1.4, -3), at(1.4, 3), at(-1.4, 3)])
        return stack(edge(body.mask), metal(body.mask, *colors), flat(inner.mask, '18203A'), mark(at))
    side = lambda at: metal(new().dot(*at(0, 0), .95).mask, *BLUE)
    mid = lambda at: metal(star(new(), *at(0, 0), 2.6, .32).mask, *GOLDEN)
    return card(5.2, 8.9, -.32, (STEEL, 'A8B8D0', SILVER), side), card(10.8, 8.9, .32, (STEEL, 'A8B8D0', SILVER), side), card(8, 7.4, 0, ('C8D4E6', 'F4F9FF', 'FFFFFF'), mid)


# ------------------------------------------------------------------ key 7, Judge

@wheel(JUDGING)
def the_blade(new):
    """Long, thin, half of it night."""
    halo = new().line([(4.6, 11.4), (12.2, 3.8)], 2.6)
    return glow(halo.mask, 2.2, RIVER, .55), blade(new, (3.6, 12.4), (12.9, 3.1), 2.5)


@wheel(JUDGING)
def sever(new):
    """A thread cut through, once."""
    up = new().line([(8, 1.9), (8, 6.6)], 1.05).curve([(8, 6.4), (7.6, 7.1), (6.6, 7.2)], .6)
    down = new().curve([(9.6, 13.8), (9.5, 11.6), (9.2, 10.0)], 1.05).curve([(9.2, 10.2), (9.7, 9.3), (10.8, 9.4)], .6)
    c = new().line([(13.4, 5.2), (2.6, 11.0)], lambda q: .25 + 1.5 * SIN(math.pi * q))
    s = new().line([(13.6, 4.5), (3.0, 10.1)], lambda q: .1 + .6 * SIN(math.pi * q))
    beads = new().dot(11.2, 11.6, .6).dot(12.1, 13.0, .5).dot(5.0, 5.2, .5)
    return metal(up.mask), metal(down.mask, *BLUE), edge(c.mask, '05060A', 1), metal(c.mask, *RED), flat(s.mask, 'FFFFFF'), flat(beads.mask, SILVER)


@wheel(JUDGING)
def final_judgement(new):
    """A blade as tall as the sky comes down on someone small."""
    rays = new()
    for x in (3.6, 5.6, 10.4, 12.4):
        rays.line([(x, 2.8 + abs(x - 8) * .3), (8 + (x - 8) * .55, 8.8)], .4)
    b = blade(new, (8, 1.7), (8, 10.8), 3.0)
    ground = new().oval(8, 13.1, 4.6, 1.0, .55)
    who = person(new(), 8, 10.9, .3)
    return flat(rays.mask, RIVER, .8), glow(new().line([(8, 5), (8, 10)], 2.4).mask, 1.8, SILVER, .5), b, flat(ground.mask, 'C8D8EC'), edge(who.mask), metal(who.mask, *RED)


# ------------------------------------------------------------------ key 7, Gather, and Sequence 0

@wheel(GATHERING)
def river_of_fate(new):
    """Three streams, and drops carried on them."""
    streams = [new().curve([(2.4, y + .7), (5.2, y - .9), (8, y + .3), (10.8, y + 1.5), (13.6, y - .1)], lambda q: .7 + 1.0 * SIN(math.pi * q)) for y in (6.0, 9.0, 12.0)]
    d = new().drop(5.2, 2.4, .9).drop(9.4, 3.1, 1.15)
    more = new().dot(11.6, 8.0, .7).dot(4.8, 10.6, .6)
    return (metal(streams[0].mask, *BLUE), metal(streams[1].mask, STEEL, SILVER, 'FFFFFF'), metal(streams[2].mask, *BLUE), edge(d.mask, NIGHT, .8), metal(d.mask), flat(more.mask, 'FFFFFF'))


@wheel(GATHERING)
def eternal_edict(new):
    """An hourglass of thread, its last sand running."""
    glass = new().poly([(4.6, 3.6), (11.4, 3.6), (8.7, 8), (11.4, 12.4), (4.6, 12.4), (7.3, 8)])
    caps = new().line([(3.8, 3.1), (12.2, 3.1)], 1.35).line([(3.8, 12.9), (12.2, 12.9)], 1.35)
    sand = new().poly([(6.6, 5.6), (9.4, 5.6), (8, 7.9)]).poly([(5.5, 12), (10.5, 12), (8, 9.8)]).line([(8, 7.6), (8, 10.6)], .5)
    rods = new().line([(4.2, 3.4), (4.2, 12.6)], .5).line([(11.8, 3.4), (11.8, 12.6)], .5)
    return metal(glass.mask, '34506F', '7FA8D0', 'C8E0F4', r=1.3), flat(sand.mask, 'FFFFFF'), metal(rods.mask), edge(caps.mask, NIGHT, .8), metal(caps.mask)


@wheel(GATHERING)
def eternal_life(new):
    """Someone steps up out of the river, and light with them."""
    halo = new().oval(8, 5.6, 4.1, 4.1, .55)
    who = person(new(), 8, 2.9, 1.05)
    water = new().curve([(2.6, 12.0), (5, 10.9), (8, 11.8), (11, 10.9), (13.4, 12.0)], 1.3).curve([(4, 13.4), (6.2, 12.8), (8, 13.4), (9.8, 12.8), (12, 13.4)], .8)
    drops = new().dot(4.2, 8.8, .6).dot(12.0, 8.4, .6).dot(3.6, 6.2, .4).dot(12.6, 5.8, .4)
    return glow(who.mask, 2.4, RIVER, .7), flat(halo.mask, 'E0C070', .95), metal(who.mask, 'B4C8E0', 'F4F9FF', 'FFFFFF', r=1.2), edge(water.mask, NIGHT, .8), metal(water.mask, *BLUE), flat(drops.mask, 'E6F2FF')


@wheel(JUDGING)
def severing_blows(new):
    """Two thin cuts that stay in the air."""
    a = new().line([(12.8, 3.2), (3.4, 9.4)], lambda q: .15 + 1.35 * SIN(math.pi * q))
    b = new().line([(13.0, 7.2), (4.6, 12.8)], lambda q: .15 + 1.35 * SIN(math.pi * q))
    s = new().line([(12.6, 2.7), (3.6, 8.6)], lambda q: .1 + .45 * SIN(math.pi * q)).line([(12.8, 6.7), (4.8, 12.0)], lambda q: .1 + .45 * SIN(math.pi * q))
    beads = new().dot(4.4, 4.6, .6).dot(11.8, 12.2, .6)
    return edge(np.maximum(a.mask, b.mask), '04050A', 1), metal(a.mask, 'B4C4DA', 'F4F9FF', 'FFFFFF'), metal(b.mask, *RED), flat(s.mask, 'FFFFFF'), flat(beads.mask, SILVER)


@wheel(GATHERING)
def eyeless(new):
    """A face without eyes in long hair; it sees by the thread."""
    hair = new().blob([(8, 1.9), (11.4, 3.4), (12.2, 7.6), (12.0, 12.4), (9.6, 13.6), (6.4, 13.6), (4.0, 12.4), (3.8, 7.6), (4.6, 3.4)])
    face = new().blob([(8, 4.0), (10.2, 5.4), (10.1, 8.8), (8, 11.8), (5.9, 8.8), (5.8, 5.4)])
    band = new().line([(2.6, 7.3), (13.4, 7.3)], .75)
    mouth = new().line([(7.3, 10.0), (8.7, 10.0)], .45)
    drops = new().dot(2.8, 7.3, .85).dot(13.2, 7.3, .85)
    return metal(hair.mask, *HAIR), metal(face.mask, 'B8A8B0', 'E8DCDA', 'FFF8F4', r=1.3), flat(mouth.mask, '6A4048'), edge(band.mask, NIGHT, .6), metal(band.mask, SILVER, BRIGHT), metal(drops.mask, *BLUE)


# ------------------------------------------------------------------ When...

ME, IT = (), BLUE                       # silver is you, blue is it


@small
def when_strikes_me(new):
    """Its blade, and you."""
    who = person(new(), 4.0, 3.2, 1.25)
    b = new().line([(15, 2.2), (8.0, 9.2)], lambda q: 2.3 - 1.7 * q)
    spark = star(new(), 7.8, 9.4, 2.7, .3)
    return metal(who.mask, *ME, r=1.2), edge(b.mask), metal(b.mask, *BLUE), flat(spark.mask, 'FFFFFF')


@small
def when_strikes(new):
    """A blade that swings."""
    b = new().line([(4.6, 11.4), (13.4, 2.6)], lambda q: 2.8 - 1.6 * q)
    guard = new().line([(2.6, 9.2), (6.8, 13.4)], 1.4)
    grip = new().line([(4.4, 11.6), (1.8, 14.2)], 1.7)
    arc = new().arc(4, 12, 10.6, 10.6, -22, 18, 1.1)
    return flat(arc.mask, RIVER), metal(b.mask, 'B4C4DA', 'F4F9FF', 'FFFFFF'), metal(grip.mask, *IRON), metal(guard.mask, *BLUE)


@small
def when_power(new):
    """A hand with a flame of power in it."""
    hand = new().poly([(1.8, 11), (5.4, 10), (10.6, 10.2), (14.4, 9.2), (14.2, 11.4), (10.8, 14.2), (4.6, 14.8), (1.8, 13.8)])
    flame = new().blob([(8, .8), (10.8, 4.6), (10.4, 8.0), (8, 9.4), (5.6, 8.0), (5.2, 4.8)])
    core = new().blob([(8, 4.2), (9.4, 6.4), (8, 8.6), (6.6, 6.4)])
    return metal(hand.mask, *CLOTH), metal(flame.mask, '4A3A78', '8A6AB0', 'C8B0F0'), flat(core.mask, 'FFFFFF')


@small
def when_half(new):
    """Half a heart."""
    h = heart(new(), 8, 8, 1.08)
    right = new().poly([(8, 0), (16, 0), (16, 16), (8, 16), (9.2, 12), (6.8, 9), (9.2, 6)])
    half = np.minimum(h.mask, right.mask)
    return metal(h.mask, *RED, r=1.6), flat(half, '1E2434'), flat(new().line([(9.2, 3.6), (9.2, 6), (6.8, 9), (9.2, 12)], .8).mask * h.mask, SILVER)


@small
def when_runs(new):
    """A running figure."""
    a = new().dot(10.6, 2.8, 1.9)
    limbs(a, [[(9.6, 5.4), (7.6, 9.4)], [(7.6, 9.4), (11, 11), (10.4, 14.4)], [(7.6, 9.4), (5.6, 12.4), (2, 12.2)], [(9.6, 5.6), (12.6, 7.8), (14.4, 6.6)], [(9.4, 5.6), (6.2, 5.8), (4.8, 8.2)]], 1.75)
    speed = new().line([(1, 4), (5, 4)], .9).line([(.6, 7), (3.2, 7)], .9)
    return flat(speed.mask, SILVER), metal(a.mask, *BLUE)


@small
def when_healed(new):
    """A heart with a cross of light."""
    h = heart(new(), 8, 8.2, 1.12)
    cross = new().line([(8, 4.8), (8, 10.8)], 2.1).line([(5, 7.8), (11, 7.8)], 2.1)
    return metal(h.mask, *BLUE, r=1.6), flat(cross.mask, 'FFFFFF')


@small
def when_jumps(new):
    """Off the ground."""
    a = new().dot(8, 2.6, 1.8)
    limbs(a, [[(8, 5), (8, 8.4)], [(8, 8.4), (5, 9.6), (5.8, 12)], [(8, 8.4), (11, 9.6), (10.2, 12)], [(8, 5.4), (4.6, 5), (3.2, 2.6)], [(8, 5.4), (11.4, 5), (12.8, 2.6)]], 1.75)
    ground = new().line([(3, 14.6), (13, 14.6)], 1.3)
    return metal(a.mask, *BLUE), metal(ground.mask)


@small
def when_still(new):
    """It stands on its spot."""
    who = person(new(), 8, 1.4, 1.2)
    ring = new().oval(8, 12.2, 6.2, 2.4, 1.0)
    return metal(ring.mask), metal(who.mask, *BLUE, r=1.2)


@small
def when_death_near(new):
    """A gravestone, a wilted light by it."""
    stone = new().poly([(3, 13.8), (3, 6), (4.4, 3.2), (7.4, 1.8), (10.4, 3.2), (11.8, 6), (11.8, 13.8)])
    cross = new().line([(7.4, 4.6), (7.4, 10.4)], 1.2).line([(5.4, 6.6), (9.4, 6.6)], 1.2)
    ground = new().line([(1.4, 14.2), (14.6, 14.2)], 1.3)
    d = new().drop(13.6, 7.4, 1.0)
    return metal(stone.mask, '4A5570', '8794AC', 'C8D2E2', r=1.4), flat(cross.mask, '1A2030'), metal(ground.mask, *IRON), metal(d.mask, *BLUE)


@small
def when_kills(new):
    """A skull over a blade."""
    b = new().line([(1.8, 13.8), (14.4, 9.4)], 1.7)
    a = new().oval(8, 5.6, 4.7, 4.3).poly([(5.4, 8.4), (10.6, 8.4), (10.2, 11.8), (5.8, 11.8)])
    holes = new().oval(6.1, 6, 1.25, 1.4).oval(9.9, 6, 1.25, 1.4).dot(8, 8.4, .55)
    return metal(b.mask, *RED), edge(a.mask), metal(a.mask, *CLOTH), flat(holes.mask, NIGHT)


def eye(new, y=8.0, k=1.0):
    white = new().blob([(1.2, y), (4.4, y - 3.2 * k), (8, y - 4.4 * k), (11.6, y - 3.2 * k), (14.8, y), (11.6, y + 3.2 * k), (8, y + 4.4 * k), (4.4, y + 3.2 * k)])
    return metal(white.mask, *CLOTH), metal(new().dot(8, y, 3.0 * k).mask, *BLUE), flat(new().dot(8, y, 1.4 * k).mask, NIGHT), flat(new().dot(6.9, y - 1.2, .75).mask, 'FFFFFF')


@small
def when_looks(new):
    return eye(new)


@small
def when_time(new):
    """A clock."""
    face = new().oval(8, 8, 6.2)
    rim = new().oval(8, 8, 6.3, width=1.4)
    hands = new().line([(8, 4.2), (8, 8), (10.8, 9.6)], 1.2)
    return flat(face.mask, '1C2438'), metal(rim.mask), flat(hands.mask, 'FFFFFF'), flat(new().dot(8, 2.9, .45).dot(8, 13.1, .45).dot(2.9, 8, .45).dot(13.1, 8, .45).mask, RIVER)


@small
def when_night(new):
    m = moon(new, 7.4, 8.4, 6.2, .5, -.3)
    s = star(new(), 11.6, 5.8, 2.5, .28)
    return metal(m.mask, r=1.4), flat(s.mask, 'FFFFFF'), flat(new().dot(13.4, 11.2, .6).mask, RIVER)


@small
def when_sun(new):
    rays = new()
    for i in range(8):
        a = TAU * i / 8
        rays.line([(8 + 4.9 * COS(a), 8 + 4.9 * SIN(a)), (8 + 7.0 * COS(a), 8 + 7.0 * SIN(a))], 1.35)
    return metal(rays.mask, *GOLDEN), metal(new().dot(8, 8, 3.5).mask, *GOLDEN, r=1.4)


@small
def when_water(new):
    """A drop, and a wave."""
    d = new().drop(8, .4, 2.0)
    w = new().curve([(1.2, 12.0), (4, 10.6), (8, 12.2), (12, 10.6), (14.8, 12.0)], 1.5).curve([(2.4, 14.8), (5, 13.8), (8, 14.8), (11, 13.8), (13.6, 14.8)], 1.1)
    return metal(d.mask, *BLUE, r=1.3), edge(w.mask), metal(w.mask, SILVER, BRIGHT)


# ------------------------------------------------------------------ Then...

@small
def then_sky(new):
    """A piece of the sky comes down."""
    top = new().poly([(4, 5.6), (8, 3.8), (12.4, 5.8), (8.2, 7.8)])
    left = new().poly([(4, 5.6), (8.2, 7.8), (8.4, 13.0), (4.4, 10.4)])
    right = new().poly([(12.4, 5.8), (8.2, 7.8), (8.4, 13.0), (12.2, 10.4)])
    lines = new().line([(4.6, .6), (4.6, 3.8)], .9).line([(8, .4), (8, 2.4)], .9).line([(11.6, .6), (11.6, 3.8)], .9)
    ground = new().line([(3, 15), (13, 15)], 1.2)
    return flat(lines.mask, SILVER), flat(top.mask, 'D6E8F8'), flat(left.mask, '6E94BC'), flat(right.mask, '34506F'), flat(new().dot(6.4, 9.2, .5).dot(10.4, 8.8, .5).mask, 'FFFFFF'), metal(ground.mask)


@small
def then_ground(new):
    """The ground opens."""
    left = new().poly([(.8, 6), (6.2, 6), (5.2, 8.4), (7.0, 10.6), (5.8, 14.6), (.8, 14.6)])
    right = new().poly([(15.2, 6), (9.8, 6), (10.6, 8.6), (9.0, 10.8), (9.8, 14.6), (15.2, 14.6)])
    who = arrow(new(), (8, .6), (8, 6.6), 1.5, 2.8)
    return metal(left.mask, *IRON), metal(right.mask, *IRON), metal(who.mask, *BLUE)


@small
def then_disarm(new):
    """A blade out of an open hand."""
    b = new().line([(8.6, 6.4), (14.4, 1)], lambda q: 2.2 - 1.1 * q)
    guard = new().line([(7.0, 4.9), (10.4, 8.2)], 1.2)
    grip = new().line([(8.4, 6.6), (6.4, 8.4)], 1.4)
    hand = new().poly([(1, 11.6), (4.6, 11), (9.6, 11.4), (13, 10.6), (13, 12.2), (9.6, 14.6), (4, 15.2), (1, 14.6)]).line([(4, 11.8), (3, 8.6)], 1.4)
    return metal(hand.mask, *CLOTH), metal(b.mask), metal(grip.mask, *IRON), metal(guard.mask, *BLUE)


@small
def then_self(new):
    """A blade that turns back on its bearer."""
    who = person(new(), 4.4, 4, 1.25)
    t = new().arc(8.4, 6.2, 5.2, 4.6, -150, 78, 1.6)
    head = new().poly([(6.6, 10.8), (10.6, 8.6), (10.6, 13.2)])
    return metal(who.mask, *BLUE, r=1.2), edge(np.maximum(t.mask, head.mask)), metal(t.mask, *RED), metal(head.mask, *RED)


@small
def then_backfire(new):
    """The power bursts in its hand."""
    burst = star(new(), 8, 7, 7.2, .5, 8, .2)
    core = star(new(), 8, 7, 4.2, .5, 8)
    palm = new().poly([(3, 12.4), (8, 11.4), (13, 12.4), (11, 15.4), (5, 15.4)])
    return metal(burst.mask, '4A3A78', '8A6AB0', 'C8B0F0', r=1.6), flat(core.mask, 'FFFFFF'), edge(palm.mask), metal(palm.mask, *CLOTH)


@small
def then_sleep(new):
    """Moon and two Zs."""
    m = moon(new, 6.2, 9.6, 5.4, .5, -.3)
    z = new().line([(8.8, 5.4), (13.2, 5.4), (8.8, 10.2), (13.2, 10.2)], 1.25).line([(11.6, .8), (14.8, .8), (11.6, 3.8), (14.8, 3.8)], .95)
    return metal(m.mask, *BLUE, r=1.4), edge(z.mask), flat(z.mask, 'FFFFFF')


@small
def then_fear(new):
    """A face that has seen it."""
    f = new().blob([(8, 1), (12.6, 3.4), (12.4, 9), (10.4, 14.4), (5.6, 14.4), (3.6, 9), (3.4, 3.4)])
    holes = new().oval(5.9, 6, 1.5, 2.0).oval(10.1, 6, 1.5, 2.0).oval(8, 11.4, 1.5, 2.1)
    hands = new().line([(2.2, 14.8), (2.8, 8)], 1.7).line([(13.8, 14.8), (13.2, 8)], 1.7)
    return metal(f.mask, *CLOTH, r=1.4), flat(holes.mask, NIGHT), edge(hands.mask), metal(hands.mask, *BLUE)


@small
def then_wound(new):
    """Three cuts and what runs from them."""
    c = new()
    for i, (a, b) in enumerate((((5.6, 1), (2, 11)), ((9.8, 1.4), (6.2, 13)), ((13.8, 2), (10.6, 11.4)))):
        c.line([a, b], lambda q: .5 + 2.0 * SIN(math.pi * q))
    d = new().drop(12.6, 11, 1.05)
    return metal(c.mask, *RED), metal(d.mask, *RED)


@small
def then_betray(new):
    """Behind a friend's back."""
    a, b = person(new(), 4, 3.8, 1.15), person(new(), 12.2, 3.8, 1.15)
    k = new().line([(9.8, 9), (5.2, 9)], lambda q: 1.8 - 1.1 * q)
    g = new().line([(9.4, 7.4), (9.4, 10.6)], 1.0)
    return metal(a.mask, *BLUE, r=1.2), metal(b.mask, *BLUE, r=1.2), edge(np.maximum(k.mask, g.mask)), metal(k.mask, *RED), metal(g.mask)


@small
def then_brought(new):
    """Pulled along a thread to you."""
    a, b = person(new(), 3, 3.4, 1.05), person(new(), 13, 3.4, 1.05)
    t = arrow(new(), (12, 8.2), (5.4, 8.2), 1.3, 2.7)
    return metal(a.mask, r=1.2), metal(b.mask, *BLUE, r=1.2), edge(t.mask), flat(t.mask, 'FFFFFF')


@small
def then_heart(new):
    """A heart, and a line that runs flat."""
    h = heart(new(), 8, 7.4, 1.1)
    line = new().line([(.8, 8), (4, 8), (5.6, 4.6), (7.6, 11), (9, 8), (15.2, 8)], 1.15)
    return metal(h.mask, '3E4656', '6E7A90', 'A8B4C8', r=1.6), edge(line.mask), flat(line.mask, 'E08A92')


@small
def then_heal(new):
    """A hand's light: a plus and two drops."""
    cross = new().line([(8, 2.2), (8, 12.6)], 3.4).line([(2.8, 7.4), (13.2, 7.4)], 3.4)
    d = new().dot(3.2, 13, 1.0).dot(13, 2.4, 1.0).dot(13.4, 13.4, .7)
    return metal(cross.mask, '6E94BC', 'D6E8F8', 'FFFFFF', r=1.3), flat(d.mask, RIVER)


@small
def then_live(new):
    """A heart in a shield of gold light."""
    ring = new().oval(8, 8, 6.7, width=1.2)
    h = heart(new(), 8, 8.2, .72)
    return metal(ring.mask, *GOLDEN), glow(h.mask, 1.6, 'E0C070', .6), metal(h.mask, *CLOTH, r=1.2)


@small
def then_step(new):
    """Out of here, into there."""
    ghost, who = person(new(), 3.6, 3.6, 1.1), person(new(), 12.2, 3.6, 1.1)
    dots = new().dot(6.6, 8, .7).dot(8.2, 8, .7)
    ring = new().oval(12.2, 13, 3.3, 1.4, .9)
    hollow = np.clip(ghost.mask - person(new(), 3.6, 4.3, .78).mask, 0, 1)
    return flat(hollow, RIVER, .9), flat(dots.mask, SILVER), metal(ring.mask, *BLUE), edge(who.mask), metal(who.mask, r=1.2)


@small
def then_luck(new):
    """A clover."""
    return (cut(SIGNS3['cut_fortune'], new),)


@small
def then_shield(new):
    s = new().poly([(2.4, 2.8), (8, 1.4), (13.6, 2.8), (13.2, 9), (8, 14.8), (2.8, 9)])
    half = new().poly([(8, 1.4), (13.6, 2.8), (13.2, 9), (8, 14.8)])
    line = new().line([(8, 3.4), (8, 12.6)], 1.0).line([(4.4, 6.8), (11.6, 6.8)], 1.0)
    return metal(s.mask, *BLUE, r=1.3), flat(half.mask, '1C2A44', .35), flat(line.mask, 'FFFFFF')


@small
def then_stumble(new):
    """A foot in a loop of thread."""
    a = new().dot(12.6, 6.6, 1.8)
    limbs(a, [[(10.6, 7.8), (6.8, 9.2)], [(6.8, 9.2), (4.4, 11.4), (1.8, 10.6)], [(6.8, 9.2), (4.0, 8.2), (2.4, 5.6)], [(10.6, 8), (13, 11.4)], [(10, 7.8), (9.6, 11.8)]], 1.7)
    t = new().line([(.6, 14.2), (15.2, 14.2)], 1.0).oval(2.2, 12.2, 1.8, 2.0, .9)
    return metal(a.mask, *BLUE), edge(t.mask), flat(t.mask, 'FFFFFF')


def cut(sign, new):
    return sign(new)


# ------------------------------------------------------------------ pasts

def old(new, *layers):
    """A torn-edged old picture behind it."""
    pane = new().poly([(1.4, 1.8), (14.4, 1.2), (14.8, 14.2), (1.8, 14.8)])
    inside = new().poly([(2.7, 3.0), (13.2, 2.5), (13.5, 13), (3.0, 13.5)])
    return (metal(pane.mask, '7A6A5A', 'C8BCA8', 'F2F0EA', r=1.2), metal(inside.mask, '1A2236', '2C3A58', '4A6286', r=2), *layers)


@small
def past_wounded(new):
    """A scar."""
    s = new().curve([(11.6, 4), (8.4, 7.4), (4.6, 12)], 1.3)
    st = new().line([(8.6, 4.0), (11.2, 7.2)], .95).line([(6.4, 6.0), (9.2, 9.6)], .95).line([(4.4, 8.6), (7.2, 11.8)], .95)
    return old(new, metal(st.mask, *RED), metal(s.mask, *RED))


@small
def past_unlearnt(new):
    """An empty book, struck out."""
    b = new().poly([(3.6, 5), (8, 6.2), (12.4, 5), (12.4, 11), (8, 12.2), (3.6, 11)])
    fold = new().line([(8, 6.2), (8, 12.2)], .8)
    x = new().line([(4.4, 4.2), (11.6, 12.2)], 1.2)
    return old(new, edge(b.mask), metal(b.mask, *CLOTH), flat(fold.mask, '55607A'), edge(x.mask), metal(x.mask, *RED))


@small
def past_feared(new):
    """Someone small under someone large."""
    big = new().oval(9.6, 5.0, 1.9, 2.0).poly([(6.6, 13), (7.0, 7.6), (9.6, 6.6), (12.4, 7.6), (12.8, 13)])
    eyes = new().dot(8.9, 4.9, .5).dot(10.4, 4.9, .5)
    sm = person(new(), 4.8, 9.2, .48)
    return old(new, metal(big.mask, '05070C', '10141E', '1E2636'), flat(eyes.mask, 'E08A92'), edge(sm.mask), metal(sm.mask, *CLOTH))


@small
def past_lost(new):
    """Two were here; one is only an outline."""
    a, b = person(new(), 5.4, 4.6, .98), person(new(), 10.8, 4.6, .98)
    hollow = np.clip(b.mask - person(new(), 10.8, 5.4, .66).mask, 0, 1)
    d = new().drop(8.1, 8.4, .8)
    return old(new, metal(a.mask, *CLOTH), flat(hollow, RIVER, .8), metal(d.mask, *BLUE))


@small
def past_friend(new):
    """Two, side by side."""
    a, b = person(new(), 5.6, 4.6, .98), person(new(), 10.6, 4.6, .98)
    arm = new().line([(5.8, 8.8), (10.4, 8.8)], 1.1)
    h = heart(new(), 8.1, 5.2, .24)
    return old(new, metal(a.mask), metal(b.mask, *GOLDEN), flat(arm.mask, 'FFFFFF'), flat(h.mask, 'FFF0C0'))


@small
def past_rested(new):
    """A bed under the moon."""
    bed = new().line([(4.2, 7.8), (4.2, 12.6)], 1.2).line([(4.2, 11), (12.4, 11), (12.4, 12.6)], 1.2)
    who = new().dot(5.9, 9.2, 1.1).poly([(7.2, 8.4), (12.2, 9.2), (12.2, 10.6), (7.2, 10.6)])
    m = moon(new, 10.6, 5.2, 2.2, .5, -.3)
    return old(new, metal(bed.mask, '4A2412', '8A5230', 'BC7C44'), metal(who.mask, *BLUE), flat(m.mask, 'FFF0C0'))


@small
def past_trained(new):
    """Two blades crossed."""
    a = new().line([(4, 11.8), (12, 4)], lambda q: 1.9 - .8 * q)
    b = new().line([(12.2, 11.8), (4.2, 4)], lambda q: 1.9 - .8 * q)
    g = new().line([(3.8, 9.4), (6.6, 12)], 1.0).line([(12.4, 9.4), (9.6, 12)], 1.0)
    return old(new, metal(a.mask, SILVER, 'FFFFFF'), edge(b.mask), metal(b.mask, SILVER, 'FFFFFF'), metal(g.mask, *GOLDEN))


@small
def past_survived(new):
    """Someone stands under arrows."""
    who = person(new(), 8.1, 6.6, .78)
    ar = new()
    for a, b in (((3.8, 3.6), (6.0, 8.2)), ((12.4, 3.6), (10.2, 8.2)), ((8.1, 2.8), (8.1, 5.4))):
        ar.line([a, b], .8)
    return old(new, metal(who.mask, *GOLDEN), flat(ar.mask, 'E6EEF8'))


# ------------------------------------------------------------------ what Sever cuts, what the Edict names

def cut_sign(name):
    def draw():
        new = lambda: Ink(16)
        return stack(SIGNS3[name](new), cut_line(new))
    return draw


def sign(name):
    return lambda: SIGNS3[name](lambda: Ink(16))


for _name in SIGNS3:
    icons.SMALL[_name] = cut_sign(_name) if _name.startswith('cut_') else sign(_name)


# ------------------------------------------------------------------ twelve new fates, each a small card

SKY = {'night': ('141A34', '2C3A66'), 'dusk': ('38203C', '7A3E58'), 'gold': ('3E2C14', '7A5A26'), 'sea': ('10283C', '2C5A78'), 'grave': ('1C2422', '3E5048'), 'blood': ('30101A', '6E2434')}


def tarot(sky, *layers):
    """A card with a silver rim and a drop at its foot."""
    new = lambda: Ink(16)
    card = new().poly([(2.0, .7), (14, .7), (14.7, 1.4), (14.7, 14.6), (14, 15.3), (2, 15.3), (1.3, 14.6), (1.3, 1.4)])
    inside = new().poly([(2.6, 2), (13.4, 2), (13.4, 14), (2.6, 14)])
    v = np.linspace(0, 1, 16)[:, None] * np.ones((1, 16))
    art = stack(*layers)
    return stack(metal(card.mask, '8C7238', 'E0C070', 'FFF0C0', r=1.0), picture(ramp(v, *SKY[sky]), inside.mask), edge(np.asarray(art)[..., 3] / 255. * inside.mask, '070910', .85), art)


def fate(sky):
    def add(fn):
        icons.SMALL[fn.__name__] = lambda: tarot(sky, *fn(lambda: Ink(16)))
        return fn
    return add


@fate('blood')
def fate_duelist(new):
    a = new().line([(4, 12.6), (12.2, 3.4)], lambda q: 1.7 - .8 * q)
    b = new().line([(12, 12.6), (3.8, 3.4)], lambda q: 1.7 - .8 * q)
    return metal(a.mask, SILVER, 'FFFFFF'), edge(b.mask), metal(b.mask, SILVER, 'FFFFFF'), metal(new().line([(3.6, 10), (6.4, 12.8)], 1.0).line([(12.4, 10), (9.6, 12.8)], 1.0).mask, *GOLDEN)


@fate('night')
def fate_hermit(new):
    """A hood and a lantern."""
    robe = new().blob([(6.6, 3.0), (8.6, 4.6), (9.0, 8), (9.6, 13.6), (3.6, 13.6), (4.2, 8), (4.6, 4.6)])
    face = new().oval(6.8, 5.8, .95, 1.2)
    staff = new().line([(11.4, 4.2), (11.4, 6)], .6).line([(9, 5.2), (11.4, 4.2)], .8)
    lamp = new().dot(11.4, 7.6, 1.5)
    return metal(robe.mask, *IRON), flat(face.mask, '070910'), flat(staff.mask, SILVER), glow(lamp.mask, 1.8, 'E0C070', .8), metal(lamp.mask, *GOLDEN)


@fate('dusk')
def fate_martyr(new):
    """A heart with a blade in it."""
    h = heart(new(), 8, 9.2, .8)
    b = new().line([(8, 2.6), (8, 9.4)], 1.4)
    g = new().line([(6, 4.4), (10, 4.4)], 1.0)
    return metal(h.mask, *RED, r=1.4), edge(b.mask), metal(b.mask, SILVER, 'FFFFFF'), metal(g.mask)


@fate('gold')
def fate_gambler(new):
    """Two dice."""
    a = new().poly([(3.4, 4), (8.4, 3.4), (9, 8.4), (4, 9)])
    b = new().poly([(8.2, 8.4), (12.8, 9.2), (12, 13.6), (7.4, 12.8)])
    pips = new().dot(4.9, 5.4, .65).dot(7.5, 7.0, .65).dot(6.2, 6.2, .65)
    pip = new().dot(10.1, 11, .85)
    return metal(a.mask, *CLOTH), flat(pips.mask, '1A1C26'), edge(b.mask), metal(b.mask, *CLOTH), flat(pip.mask, 'B03A4A')


@fate('sea')
def fate_giant(new):
    """A giant over the hills."""
    who = new().oval(8, 4.2, 1.8, 1.9).poly([(3.8, 7.4), (6, 6.2), (10, 6.2), (12.2, 7.4), (11.6, 13.8), (4.4, 13.8)])
    hills = new().poly([(2.6, 14), (2.6, 11.8), (5, 10.6), (7.6, 12.4), (10.4, 10.8), (13.4, 12), (13.4, 14)])
    return metal(who.mask, *BLUE), edge(hills.mask), metal(hills.mask, '1C2422', '3E5048', '6E8A78')


@fate('grave')
def fate_ghost(new):
    g = new().blob([(8, 2.8), (11, 4.4), (11.6, 8.4), (11.8, 13.4), (9.9, 11.9), (8, 13.4), (6.1, 11.9), (4.2, 13.4), (4.4, 8.4), (5, 4.4)])
    return glow(g.mask, 1.4, RIVER, .5), metal(g.mask, 'A8CAE8', 'E6F2FF', 'FFFFFF'), flat(new().oval(6.6, 6.8, .8, 1.1).oval(9.4, 6.8, .8, 1.1).mask, '1A2030')


@fate('dusk')
def fate_hunter(new):
    """A bow drawn."""
    bow = new().curve([(6, 2.8), (10.4, 5), (11.2, 8), (10.4, 11), (6, 13.2)], 1.2)
    string = new().line([(6, 2.9), (4.4, 8), (6, 13.1)], .55)
    a = arrow(new(), (4.2, 8), (13.2, 8), .9, 2.0)
    return flat(string.mask, 'E6EEF8'), metal(bow.mask, '4A2412', 'BC7C44', 'E8B878'), edge(a.mask, NIGHT, .6), metal(a.mask, SILVER, 'FFFFFF')


@fate('blood')
def fate_king(new):
    c = new().poly([(3.2, 5), (5.8, 7.4), (8, 3.6), (10.2, 7.4), (12.8, 5), (12, 12), (4, 12)])
    return metal(c.mask, *GOLDEN, r=1.2), flat(new().dot(8, 9.6, 1.05).mask, 'B03A4A'), flat(new().dot(5.6, 9.8, .6).dot(10.4, 9.8, .6).mask, 'D6E8F8'), flat(new().line([(4.2, 12), (11.8, 12)], .7).mask, 'FFF6DC')


@fate('grave')
def fate_beggar(new):
    """An open hand, one coin falling into it."""
    hand = new().poly([(3.2, 9.6), (6, 9.2), (10, 9.6), (12.8, 8.4), (12.8, 10.2), (10, 12.8), (5.6, 13.4), (3.2, 12.8)])
    coin = new().oval(8, 5, 1.9, 2.1)
    return metal(hand.mask, *CLOTH), metal(coin.mask, *GOLDEN), flat(new().line([(8, 4), (8, 6)], .7).mask, '6A4E22')


@fate('night')
def fate_storm(new):
    cloud = new().oval(6, 5.2, 2.8, 2.1).oval(9.8, 5.0, 2.9, 2.4).poly([(4.4, 5), (12, 5), (11.6, 7.2), (4.2, 7.2)])
    bolt = new().poly([(8.8, 6.6), (5.8, 10.4), (7.8, 10.4), (6.6, 13.8), (10.8, 9.2), (8.6, 9.2), (10.4, 6.6)])
    return metal(cloud.mask, '4A5570', '8794AC', 'D8E2EE'), edge(bolt.mask), metal(bolt.mask, *GOLDEN)


@fate('sea')
def fate_mountain(new):
    m = new().poly([(2.6, 13.8), (7.8, 3.4), (13.4, 13.8)])
    lit = new().poly([(2.6, 13.8), (7.8, 3.4), (7.6, 9), (8.8, 13.8)])
    snow = new().poly([(7.8, 3.4), (10, 7.4), (8.6, 7), (7.8, 8.4), (6.8, 7), (5.8, 7.4)])
    return metal(m.mask, '1C2436', '3A4664', '55688A'), flat(lit.mask, '6F84A8', .75), flat(snow.mask, 'FFFFFF')


@fate('night')
def fate_moon(new):
    m = moon(new, 7.6, 7.2, 4.4, .5, -.25)
    w = new().curve([(3, 13), (5.4, 12.2), (8, 13), (10.6, 12.2), (13, 13)], .8)
    return metal(m.mask, 'B4C4DA', 'F4F9FF', 'FFFFFF', r=1.3), flat(w.mask, RIVER), flat(new().dot(11, 4.6, .6).dot(11.6, 9.4, .5).dot(4, 3.4, .45).mask, 'FFFFFF')


WHEEL, SMALL = dict(icons.WHEEL), dict(icons.SMALL)
for _own, _old in zip((icons.WHEEL, icons.SMALL), _kept):            # icons.py keeps its own set
    _own.clear()
    _own.update(_old)


# ------------------------------------------------------------------ the Loom screen

def loom_frame():
    """The illusory loom the screen is woven on: thin silver round a night field, its warp only just there."""
    w, h = 256, 192
    y, x = np.mgrid[0:h, 0:w].astype(float)
    new = lambda: Ink(w, h, units=(w, h), big=4)
    u, v = x / w * 2 - 1, y / h * 2 - 1
    far = np.hypot(u * .9, v)
    cloud = soft_noise(w, h, 60, 5) * .6 + soft_noise(w, h, 24, 8) * .4
    field = ramp(np.clip(.55 - far * .42 + (cloud - .5) * .55, 0, 1), '0A0C16', '121728', '1C2540', '263458')
    inside = new().poly([(7, 7), (w - 7, 7), (w - 7, h - 7), (7, h - 7)]).mask
    rnd = np.random.RandomState(12)
    stars = np.zeros((h, w))
    for _ in range(46):
        a, b = rnd.randint(14, w - 14), rnd.randint(14, h - 14)
        stars[b, a] = rnd.uniform(.12, .4)
    warp = new()
    for i in range(23):
        a = 18 + i * 10
        warp.line([(a, 12), (a, h - 12)], .7)
    warp_look = .10 + .10 * np.abs(v) ** 3                                          # hardly there where the words are
    beams = new().line([(3, 5.5), (w - 3, 5.5)], 3.2).line([(3, h - 5.5), (w - 3, h - 5.5)], 3.2)
    posts = new().line([(5.5, 3), (5.5, h - 3)], 3.2).line([(w - 5.5, 3), (w - 5.5, h - 3)], 3.2)
    inner = new().line([(11, 11), (w - 11, 11), (w - 11, h - 11), (11, h - 11), (11, 11)], .9)
    knots, curls, beads = new(), new(), new()
    for sx in (0, 1):                                                             # each corner: a knot of thread and three drops
        for sy in (0, 1):
            at = lambda a, b: (w - a if sx else a, h - b if sy else b)
            knots.oval(*at(5.5, 5.5), 4.6)
            curls.curve([at(11, 34), at(13, 24), at(20, 20), at(24, 13), at(34, 11)], 1.1)
            curls.curve([at(11, 26), at(17, 25), at(18, 17), at(26, 17), at(27, 11)], .8)
            beads.dot(*at(20.4, 20), 2.0).dot(*at(11, 36), 1.4).dot(*at(36, 11), 1.4)
    heddle = new()
    for i in range(23):                                                           # where the warp is tied to its beam
        heddle.dot(18 + i * 10, 11, .95).dot(18 + i * 10, h - 11, .95)
    crest = new().poly([(w / 2 - 9, 5.5), (w / 2, .8), (w / 2 + 9, 5.5), (w / 2, 12)])
    crest_drop = new().drop(w / 2, 4.2, 1.35)
    wood = np.maximum(beams.mask, posts.mask)
    return stack(picture(field, inside * .97), flat(stars, 'E6F2FF'), flat(warp.mask * warp_look, SILVER), glow(np.maximum(inner.mask, curls.mask), 2.2, RIVER, .32), flat(inner.mask, '7F97BC', .8),
                 flat(heddle.mask, SILVER, .8), metal(curls.mask, '55688A', 'A7B9D2', 'E6EEF8'), edge(wood, NIGHT, .9), metal(wood, '3E4C6C', '93A7C6', 'E6EEF8', r=1.3), edge(knots.mask, NIGHT, .9),
                 metal(knots.mask, '55688A', 'B4C4DA', 'FBFDFF', r=1.8), edge(beads.mask, NIGHT, .6), metal(beads.mask, *BLUE, r=1.2), edge(crest.mask, NIGHT, .9), metal(crest.mask, r=1.6), metal(crest_drop.mask, '1E3450', '4A74A0', 'A8CAE8'))


def loom_drop(lit=False):
    """A silver drop on its thread; lit: it is the chosen one, and full of light."""
    new = lambda: Ink(16, 24, units=(16, 24))
    t = new().line([(8, 0), (8, 8)], .9)
    ring = new().oval(8, 7.4, 1.3, width=.8)
    d = new().blob([(8, 7.6), (10.2, 11.6), (12.4, 15.4), (12.0, 19.2), (8, 21.8), (4.0, 19.2), (3.6, 15.4), (5.8, 11.6)])
    shine = new().curve([(5.6, 15.4), (5.7, 17.6), (7, 19.2)], .95)
    if lit:
        return stack(glow(d.mask, 2.0, RIVER, .95), flat(t.mask, 'FFFFFF'), edge(d.mask, '24406A', .9), metal(d.mask, '8FB4D8', 'E0F0FC', 'FFFFFF', r=1.6), flat(new().dot(8, 16.4, 2.0).mask, 'FFFFFF'), flat(ring.mask, 'FFFFFF'))
    return stack(flat(t.mask, 'A7B9D2', .85), edge(d.mask, NIGHT, .9), metal(d.mask, '3A4866', '7F93B2', 'C8D6EA', r=1.8), flat(shine.mask, 'FFFFFF', .85), flat(ring.mask, SILVER))


def loom_shuttle():
    """A slim shuttle of old wood tipped with silver, wound with light."""
    new = lambda: Ink(32, 16, units=(32, 16))
    s = new().blob([(1.4, 8), (7, 4.8), (16, 3.6), (25, 4.8), (30.6, 8), (25, 11.2), (16, 12.4), (7, 11.2)])
    tips = new().poly([(0, 0), (6.6, 0), (6.6, 16), (0, 16)]).poly([(25.4, 0), (32, 0), (32, 16), (25.4, 16)])
    eye_ = new().blob([(9, 8), (12, 6.1), (20, 6.1), (23, 8), (20, 9.9), (12, 9.9)])
    wound = new()
    for i in range(6):
        wound.line([(11.6 + i * 1.75, 6.6), (12.3 + i * 1.75, 9.4)], .95)
    t = new().curve([(22.6, 8), (25.6, 10.4), (28, 13.6), (31.6, 13.8)], .8)
    return stack(edge(np.maximum(s.mask, t.mask)), metal(s.mask, '4A2412', '8A5230', 'C89058', r=1.4), metal(np.minimum(s.mask, tips.mask), r=1.2), flat(eye_.mask, '140C08'), flat(wound.mask * eye_.mask, 'E6F2FF'),
                 flat(t.mask, 'E6F2FF'))


def judgement_dark():
    """The light goes: night draws in from the edges, a few threads run up through it."""
    w, h = 256, 144
    y, x = np.mgrid[0:h, 0:w].astype(float)
    u, v = x / w * 2 - 1, y / h * 2 - 1
    far = np.hypot(u * .92, v * .98)
    cloud = soft_noise(w, h, 46, 21) * .6 + soft_noise(w, h, 18, 22) * .4
    alpha = .20 + .70 * np.clip((far - .42) / .85 + (cloud - .5) * .35, 0, 1) ** 1.3
    dark = picture(ramp(np.clip(.4 - v * .3 + (cloud - .5) * .5, 0, 1), '04050A', '0A0D18', '141B2E'), np.clip(alpha, 0, .92))
    rnd = np.random.RandomState(8)
    t = Ink(w, h, units=(w, h), big=4)
    for i in range(18):
        a = rnd.uniform(4, w - 4)
        if abs(a - w / 2) < w * .27:
            continue
        t.line([(a, h), (w / 2 + (a - w / 2) * .93, 0)], rnd.uniform(.5, 1.0))
    return stack(dark, flat(t.mask * np.clip(1.25 - y / h, 0, 1), SILVER, .28))


ART = {'loom_frame': loom_frame, 'loom_drop': loom_drop, 'loom_drop_lit': lambda: loom_drop(True), 'loom_shuttle': loom_shuttle, 'judgement_dark': judgement_dark}


def main(assets, preview=None):
    out = []
    todo = [('ability_menus/blade_of_fate/' + n, fn) for n, fn in WHEEL.items()] + [('blade_of_fate/' + n, fn) for n, fn in {**SMALL, **ART}.items()]
    for name, fn in todo:
        path = os.path.join(assets, 'textures/gui', name + '.png')
        os.makedirs(os.path.dirname(path), exist_ok=True)
        fn().save(path)
        out.append(path)
    if preview:
        wheels, smalls = out[:len(WHEEL)], out[len(WHEEL):len(WHEEL) + len(SMALL)]
        rows = -(-len(smalls) // 14)
        sheet = Image.new('RGBA', (6 * 232, 2 * 232 + rows * 99 + 10), (60, 60, 68, 255))
        for i, path in enumerate(wheels):
            img = Image.open(path).convert('RGBA')
            sheet.alpha_composite(img.resize((192, 192), Image.NEAREST), (i % 6 * 232 + 4, i // 6 * 232 + 4))
            sheet.alpha_composite(img, (i % 6 * 232 + 198, i // 6 * 232 + 160))
        for i, path in enumerate(smalls):
            sheet.alpha_composite(Image.open(path).convert('RGBA').resize((80, 80), Image.NEAREST), (i % 14 * 99 + 6, 2 * 232 + i // 14 * 99 + 8))
        sheet.save(preview)
    return out


if __name__ == '__main__':
    print('\n'.join(main(sys.argv[1], sys.argv[2] if len(sys.argv) > 2 else None)))
