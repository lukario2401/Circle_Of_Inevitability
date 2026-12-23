"""Screen pictures of the Eternal Edict pathway.

python3 tools/model_gen/blade_of_fate/icons.py src/main/resources/assets/circle_of_inevitability [preview.png]

  textures/gui/ability_menus/blade_of_fate/*.png  32x32, one per wheel entry: a dark round cloth in a thin silver ring with
                                                  three drops on it (the three women); each wheel has its own cloth
  textures/gui/blade_of_fate/*.png                16x16: the thread counter, the vow, what a thread leads to, and every
                                                  guess_... sign of pictures.SIGNS
  textures/gui/blade_of_fate/eyes_closed.png      256x144, shown over the whole screen (ScreenImages.showFullScreen)
  textures/gui/pathway_icons/blade_of_fate.png    16x16, the Pathway's icon

To add one: a function under @wheel(CLOTH) named as the entry's key, or @small; new() gives an empty Ink in 16 x 16 units and
the function returns the layers, the lowest first.
"""
import math
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from art import BRIGHT, NIGHT, RIVER, SILVER, STEEL, Ink, edge, flat, glow, letter, metal, picture, ramp, soft_noise, stack  # noqa: E402
from pictures import BLUE, CLOTH, IRON, RED, SIGNS, body_outline  # noqa: E402

# each wheel's cloth: (its middle, its edge)
SENSATION, SYMPHONY = ('2E5272', '0F1A2A'), ('5A3426', '1C0F0C')
PRYING, WORDS = ('3A3560', '12101F'), ('4A5264', '14161E')
VARNISH = ('4A2412', '8A5230', 'BC7C44', 'E8B878')

WHEEL, SMALL = {}, {}


def base(cloth):
    n = 32
    v, u = (np.mgrid[0:n, 0:n] + .5) / n * 2 - 1
    r = np.hypot(u, v)
    disc = np.clip((.9 - r) * 16 + .5, 0, 1)
    weave = (np.indices((n, n)).sum(0) % 2) * .05
    ground = picture(ramp(r * 1.05 + weave + v * .12, *cloth), disc)
    ring = Ink(n).oval(8, 8, 7.35, width=.62)
    drops = Ink(n)
    for a in (-90, 30, 150):
        drops.dot(8 + 7.3 * math.cos(math.radians(a)), 8 + 7.3 * math.sin(math.radians(a)), .95)
    both = np.maximum(ring.mask, drops.mask)
    return stack(edge(both, NIGHT, .9), ground, metal(ring.mask, '55688A', 'A7B9D2', 'E6EEF8'), metal(drops.mask, r=.8))


def wheel(cloth):
    def add(fn):
        def draw():
            art = stack(*fn(lambda: Ink(32)))
            return stack(base(cloth), edge(np.asarray(art)[..., 3] / 255.), art)
        WHEEL[fn.__name__.rstrip('_')] = draw
        return fn
    return add


def small(fn):
    def draw():
        art = stack(*fn(lambda: Ink(16)))
        return stack(edge(np.asarray(art)[..., 3] / 255.), art)
    SMALL[fn.__name__.rstrip('_')] = draw
    return fn


def person(ink, x, y, k=1.0):
    """Someone standing, 8 units high at k 1, the top of the head at (x, y)."""
    ink.oval(x, y + 1.3 * k, 1.25 * k, 1.35 * k)
    ink.poly([(x - 1.9 * k, y + 3.4 * k), (x + 1.9 * k, y + 3.4 * k), (x + 1.6 * k, y + 8 * k), (x - 1.6 * k, y + 8 * k)])
    return ink


# ------------------------------------------------------------------ key 1, Fate Sensation

@wheel(SENSATION)
def feel_the_flow(new):
    """A drop over the rings it made."""
    rings = new().oval(8, 11.2, 5.4, 2.1, .7).oval(8, 11.2, 2.7, 1.05, .7)
    d = new().drop(8, 2.4, 1.75)
    return metal(rings.mask, *BLUE), metal(d.mask, r=1.2)


@wheel(SENSATION)
def pluck_a_thread(new):
    """Two fingers pull a string out of line."""
    string = new().line([(4.2, 2.6), (7.6, 8), (4.2, 13.4)], .65)
    a = new().line([(14, 3.6), (11.4, 4.6), (8.6, 7)], lambda q: 2.9 - 1.0 * q)
    b = new().line([(14, 12.4), (11.4, 11.4), (8.6, 9)], lambda q: 2.9 - 1.0 * q)
    nails = new().line([(9.4, 6), (8.8, 6.6)], .8).line([(9.4, 10), (8.8, 9.4)], .8)
    ring = new().oval(5.6, 8, 1, 2.6, .5).oval(3.4, 8, .8, 3.8, .45)
    return flat(ring.mask, RIVER, .8), metal(a.mask, *CLOTH), metal(b.mask, *CLOTH), flat(nails.mask, '8794AC'), metal(string.mask, SILVER, BRIGHT)


@wheel(SENSATION)
def follow_the_thread(new):
    """A thread that winds away to a star."""
    t = new().curve([(3.6, 12.6), (7, 13.2), (10.6, 11.6), (8.6, 9.4), (5.4, 8.4), (6.4, 6.2), (10.4, 5.6)], lambda q: 1.25 - .6 * q)
    s = new().poly([(11 + (2.9 if i % 2 == 0 else .9) * math.sin(math.tau * i / 8), 4.6 - (2.9 if i % 2 == 0 else .9) * math.cos(math.tau * i / 8)) for i in range(8)])
    b = new().dot(3.8, 12.5, 1.2)
    return metal(t.mask, *BLUE), metal(b.mask), metal(s.mask)


@wheel(SENSATION)
def feel_the_change(new):
    """The blow goes through where they were."""
    ghost, who = person(new(), 5.8, 3.8, 1.05), person(new(), 10.2, 3.8, 1.05)
    blow = new().line([(2.6, 4), (8.2, 11.6)], lambda q: .4 + 1.5 * math.sin(math.pi * q))
    return flat(ghost.mask, RIVER, .55), metal(blow.mask, *RED), metal(who.mask, r=1.2)


# ------------------------------------------------------------------ key 2, Fate Symphony

def little_violin(new, x, y, k, angle):
    c, s = math.cos(math.radians(angle)), math.sin(math.radians(angle))
    at = lambda a, b: (x + (a * c + b * s) * k, y + (a * s - b * c) * k)
    body = new().poly([at(a * 1.15, b) for a, b in body_outline()])
    neck = new().line([at(0, 13), at(0, 36)], .8)
    head = new().line([at(0, 36), at(0, 39)], .95).line([at(-2.4, 36), at(2.4, 36)], .55)
    tail = new().line([at(0, 1.6), at(0, 7)], .75)
    holes = new().line([at(-4.2, 10), at(-3.2, 15.4)], .5).line([at(4.2, 10), at(3.2, 15.4)], .5)
    strings = new().line([at(0, 7), at(0, 35)], .3)
    return [metal(head.mask, *VARNISH), metal(body.mask, *VARNISH, r=1.6), flat(holes.mask, '1A0C06'), flat(neck.mask, '14151C'), flat(tail.mask, '14151C'),
            flat(strings.mask, BRIGHT, .95)]


@wheel(SYMPHONY)
def fate_symphony(new):
    """The violin, its bow behind it."""
    b = new().line([(4.2, 3.8), (13.2, 12)], .7).line([(12.2, 11.1), (12.9, 11.8)], 1.5)
    return (metal(b.mask, STEEL, SILVER, BRIGHT), edge(little_violin_mask(new), NIGHT, .9), *little_violin(new, 4.7, 13, .305, 38))


def little_violin_mask(new):
    return np.asarray(stack(*little_violin(new, 4.7, 13, .305, 38)))[..., 3] / 255.


@wheel(SYMPHONY)
def phrase_for_one(new):
    """One note thrown like a knife."""
    n = new().note(9.4, 10.4, 1.35, up=5.4)
    trail = new().line([(3, 6), (6.6, 6)], .7).line([(2.6, 8.4), (6, 8.4)], .7).line([(3.4, 10.8), (6.4, 10.8)], .7)
    c = new().line([(8.6, 13.4), (13.4, 10.8)], lambda q: .3 + 1.0 * math.sin(math.pi * q))
    return metal(trail.mask, *BLUE), metal(c.mask, *RED), metal(n.mask, r=.9)


@wheel(SYMPHONY)
def gentle_movement(new):
    """A note in a heart."""
    h = new().blob([(8, 5.4), (9.8, 3.4), (12.2, 3.6), (13.2, 6), (12, 9.2), (8, 13.2), (4, 9.2), (2.8, 6), (3.8, 3.6), (6.2, 3.4)])
    n = new().note(6.6, 10, .82, flag=False, up=6).note(9.4, 9.4, .82, flag=False, up=6).line([(7.6, 5.2), (10.4, 4.6)], .95)
    return metal(h.mask, *BLUE, r=1.8), flat(n.mask, NIGHT)


@wheel(SYMPHONY)
def prepare_a_score(new):
    """The page and the needle that writes it."""
    p = new().poly([(3.8, 3), (10.8, 3), (12.2, 13), (5.2, 13)])
    lines = new()
    for i, y in enumerate((5.2, 7.4, 9.6)):
        lines.line([(5 + .32 * i, y), (10.4 + .3 * i, y)], .4)
    n = new().dot(6.4, 7.2, .75).dot(8.4, 5.2, .75).dot(7.2, 9.6, .75).line([(7, 7), (7, 5)], .4).line([(9, 5), (9, 3.4)], .4)
    q = new().line([(8.8, 11), (13.4, 4.4)], .95)
    t = new().curve([(13.4, 4.4), (14, 6.8), (12.6, 8.4), (13.4, 10.6)], .5)
    return metal(p.mask, *CLOTH), flat(lines.mask, STEEL), flat(n.mask, NIGHT), metal(t.mask, *BLUE), edge(q.mask), metal(q.mask)


@wheel(SYMPHONY)
def close_your_eyes(new):
    """A face with a white cloth over its eyes."""
    f = new().blob([(8, 2.6), (11.2, 3.8), (11.9, 7.4), (10.6, 11.2), (8, 13.4), (5.4, 11.2), (4.1, 7.4), (4.8, 3.8)])
    band = new().poly([(3.6, 5.6), (12.4, 5.2), (12.4, 8), (3.6, 8.4)])
    ends = new().line([(12.2, 6.8), (13.8, 9), (13, 11.6)], 1.2).line([(12.2, 7), (12.4, 9.8)], 1)
    fold = new().line([(4, 7.2), (12, 6.6)], .4)
    lips = new().line([(7, 10.9), (9, 10.9)], .6)
    return metal(ends.mask, *CLOTH), metal(f.mask, '39435C', '66779A', '93A7C6', r=1.6), edge(band.mask, NIGHT, .7), metal(band.mask, *CLOTH), flat(fold.mask, 'A9AEBB'), flat(lips.mask, NIGHT)


# ------------------------------------------------------------------ key 3, Fate Prying

@wheel(PRYING)
def pry_into_fate(new):
    """An eye at the middle of a web."""
    web = new()
    for i in range(8):
        a = math.tau * i / 8 + math.pi / 8
        web.line([(8, 8), (8 + 6.2 * math.cos(a), 8 + 6.2 * math.sin(a))], .4)
    for r in (3.9, 5.7):
        web.line([(8 + r * math.cos(math.tau * i / 8 + math.pi / 8), 8 + r * math.sin(math.tau * i / 8 + math.pi / 8)) for i in range(9)], .4)
    e = new().blob([(3.2, 8), (5.6, 5.8), (8, 5), (10.4, 5.8), (12.8, 8), (10.4, 10.2), (8, 11), (5.6, 10.2)])
    return metal(web.mask, *BLUE), edge(e.mask), metal(e.mask, r=1.2), metal(new().dot(8, 8, 2).mask, '2A2350', '6E5AA8', 'B4A0E4'), flat(new().dot(8, 8, .85).mask, NIGHT)


@wheel(PRYING)
def read_one_thread(new):
    """Letters standing on one thread."""
    t = new().line([(2.6, 11.4), (13.4, 11.4)], .55)
    s = new()
    for i, (which, x) in enumerate(((1, 4.4), (4, 8), (10, 11.6))):
        letter(s, which, x, 7.2, .58, 1.25)
    d = new().dot(3, 11.4, 1.05).dot(13, 11.4, 1.05)
    return glow(s.mask, 1.5, '8A6AB0', .9), metal(t.mask, *BLUE), metal(s.mask, SILVER, BRIGHT), metal(d.mask)


@wheel(PRYING)
def read_ahead(new):
    """The blow's way bends round them."""
    who = person(new(), 8, 5.4, .85)
    way = new().curve([(2.4, 6.6), (4.4, 3.8), (8, 2.8), (11.6, 4.2), (13, 7.6)], .95)
    head = new().poly([(10.8, 7), (14.8, 7), (12.9, 10.6)])
    dots = new().dot(4.6, 12.6, .55).dot(11.6, 12.6, .55)
    return metal(way.mask, *RED), metal(head.mask, *RED), metal(who.mask, r=1.2), flat(dots.mask, RIVER)


@wheel(PRYING)
def foretell(new):
    """A ball of glass with a star in it."""
    foot = new().poly([(5, 13.4), (11, 13.4), (9.8, 11), (6.2, 11)])
    ball = new().oval(8, 7.2, 4.7)
    star = new().poly([(8 + (3.2 if i % 2 == 0 else .9) * math.sin(math.tau * i / 8), 7.4 - (3.2 if i % 2 == 0 else .9) * math.cos(math.tau * i / 8)) for i in range(8)])
    shine = new().arc(8, 7.2, 3.6, 3.6, 190, 250, .7)
    return metal(foot.mask, *IRON), metal(ball.mask, '1C1836', '40386E', '7A6CB4', 'CABEF0', r=3), metal(star.mask, SILVER, BRIGHT, 'FFFFFF'), flat(shine.mask, 'FFFFFF', .9)


# ------------------------------------------------------------------ key 4, Words of Fate

@wheel(WORDS)
def it_cannot_be_avoided(new):
    """A mirror, broken by what it shows."""
    glass = new().oval(8, 8, 3.9, 5.2)
    rim = new().oval(8, 8, 4.1, 5.4, 1.1)
    cracks = new().line([(7.4, 7), (4.6, 4.6)], .4).line([(7.4, 7), (10.6, 4)], .4).line([(7.4, 7), (4.6, 9.6)], .4).line([(7.4, 7), (8.6, 12.8)], .4)
    c = new().line([(11.8, 3.8), (4.4, 11.6)], lambda q: .3 + 1.5 * math.sin(math.pi * q))
    return metal(glass.mask, '1A2438', '3C587C', '8FB4D8', r=2.4), flat(cracks.mask, BRIGHT), metal(rim.mask), metal(c.mask, *RED)


@wheel(WORDS)
def you_will_fall_here(new):
    """The outline of someone lying on the ground."""
    m = new().oval(4.1, 8.2, 1.55, 1.5).poly([(5.8, 7.2), (9.6, 7.4), (9.6, 10.2), (5.8, 10.2)]).line([(6.6, 9.4), (5.6, 11.8), (7.4, 12.4)], 1.1) \
        .line([(9.2, 8.2), (11.2, 7.6), (13.2, 8.8)], 1.35).line([(9.2, 9.6), (12.8, 10.6)], 1.35).mask
    spot = new().oval(8, 8.6, 5.9, 4.6)
    way = new().line([(8, 1.9), (8, 4)], 1).poly([(6.2, 3.6), (9.8, 3.6), (8, 6)])
    return flat(spot.mask, '0C0E16', .6), glow(m, 1.2, RIVER, .9), edge(m, BRIGHT), flat(m, '27344C'), metal(way.mask, *RED)


@wheel(WORDS)
def you_will_not_reach_me(new):
    """An arrow turned back by a curve of threads."""
    wall = new().arc(1.6, 8, 5.4, 6.4, -62, 62, .7).arc(1.6, 8, 7, 7.6, -52, 52, .9)
    for a in (-44, -22, 0, 22, 44):
        q = math.radians(a)
        wall.line([(1.6 + 5.4 * math.cos(q), 8 + 6.4 * math.sin(q)), (1.6 + 7 * math.cos(q), 8 + 7.6 * math.sin(q))], .5)
    arrow = new().line([(13.4, 3.6), (9.8, 7.6), (13, 10.8)], 1.05).poly([(14.4, 12.6), (10.8, 12.2), (13.6, 9)])
    me = new().drop(4.2, 5.6, 1.15)
    return metal(wall.mask, SILVER, BRIGHT), metal(arrow.mask, *RED), metal(me.mask, *BLUE)


@wheel(WORDS)
def you_will_live(new):
    """A heart held by threads under a halo."""
    halo = new().oval(8, 3.8, 4.2, 1.2, .75)
    t = new()
    for x, u in ((4.2, 5.2), (6.4, 6.9), (9.6, 9.1), (11.8, 10.8)):
        t.line([(x, 4.4), (u, 8.4)], .45)
    h = new().blob([(8, 8.4), (9.3, 6.9), (11.3, 7), (12.1, 8.9), (11.2, 11), (8, 13.6), (4.8, 11), (3.9, 8.9), (4.7, 7), (6.7, 6.9)])
    loop = new().curve([(4.2, 9.6), (6.4, 11), (9.6, 11), (11.8, 9.6)], .55)
    return metal(t.mask, *BLUE), metal(halo.mask), metal(h.mask, '7B93B4', 'C4D6EA', 'F4F8FF', 'FFFFFF', r=1.8), flat(loop.mask, '3F5878')


# ------------------------------------------------------------------ small ones

@small
def thread(new):
    t = new().line([(8, .4), (8, 7)], .9)
    d = new().drop(8, 4.4, 2.6)
    s = new().line([(6.6, 10.4), (6.8, 12)], .9)
    return flat(t.mask, BRIGHT), metal(d.mask, r=1.2, tilt=.5), flat(s.mask, 'FFFFFF')


@small
def lead_creature(new):
    """A paw."""
    a = new().blob([(8, 7.4), (11.6, 10), (11.6, 13.6), (8, 13.2), (4.4, 13.6), (4.4, 10)])
    for x, y in ((2.9, 6.8), (6.1, 3.6), (9.9, 3.6), (13.1, 6.8)):
        a.oval(x, y, 1.45, 1.9)
    return (metal(a.mask, r=1),)


@small
def lead_hunter(new):
    """Two eyes in the dark."""
    dark = new().blob([(8, 1), (13.4, 3.4), (15, 9), (12, 14), (8, 15), (4, 14), (1, 9), (2.6, 3.4)])
    a = new().poly([(2.6, 6), (7, 8.4), (6.4, 10.2), (3.4, 9.6)]).poly([(13.4, 6), (9, 8.4), (9.6, 10.2), (12.6, 9.6)])
    return metal(dark.mask, '10121A', '272C3C', '465068', r=2), metal(a.mask, *RED)


@small
def lead_bed(new):
    frame = new().line([(1.8, 4), (1.8, 13.6)], 1.5).line([(14.2, 7.6), (14.2, 13.6)], 1.5)
    sheet_ = new().poly([(2, 8.4), (14, 8.4), (14, 12), (2, 12)])
    pillow = new().poly([(2.8, 6.2), (6.6, 6.2), (6.6, 8.8), (2.8, 8.8)])
    return metal(sheet_.mask, *BLUE), metal(pillow.mask, *CLOTH), metal(frame.mask, '45230F', '7A4A2A', 'B5743C')


@small
def lead_death(new):
    a = new().blob([(8, 1), (12.8, 2.8), (14, 7), (12, 10.4), (8, 11.4), (4, 10.4), (2, 7), (3.2, 2.8)]).poly([(5, 10), (11, 10), (10.6, 14.6), (5.4, 14.6)])
    b = new().oval(5.6, 7, 1.6, 1.8).oval(10.4, 7, 1.6, 1.8).poly([(8, 8.8), (9, 10.4), (7, 10.4)]).line([(7, 12.4), (7, 15)], .7).line([(9, 12.4), (9, 15)], .7)
    return metal(a.mask, *CLOTH, r=1.4), flat(b.mask, NIGHT)


@small
def vow(new):
    """Lips sewn shut."""
    a = new().blob([(.6, 8), (4, 4.8), (6.6, 3.2), (8, 4.2), (9.4, 3.2), (12, 4.8), (15.4, 8), (12, 11.8), (8, 13.4), (4, 11.8)])
    s = new().line([(1.8, 8), (14.2, 8)], .8)
    t = new()
    for x in (4, 8, 12):
        t.line([(x - 1, 5.6), (x + 1, 10.4)], .8).line([(x + 1, 5.6), (x - 1, 10.4)], .8)
    return metal(a.mask, '6E3A4A', '9A6474', 'C09AA6', r=1.4), flat(s.mask, NIGHT), edge(t.mask, '3A2430', .8), flat(t.mask, 'FFFFFF')


for _name, _sign in SIGNS.items():
    if _name.startswith('guess_'):
        SMALL[_name] = (lambda s: lambda: s(lambda: Ink(16)))(_sign)


# ------------------------------------------------------------------ the screen, the Pathway

def eyes_closed():
    """White linen from the inside, at night: a dark weave the outlines of living things still show through."""
    w, h = 256, 144
    y, x = np.mgrid[0:h, 0:w]
    rnd = np.random.RandomState(4)
    warp, weft = rnd.rand(1, w) * .5 + .5, rnd.rand(h, 1) * .5 + .5
    over = ((x // 2 + y // 2) % 2).astype(float)
    cord = np.where(over > .5, np.where(x % 2 == 0, 1, .55) * warp, np.where(y % 2 == 0, 1, .55) * weft)
    folds = .5 + .5 * np.sin(y / h * 15 + soft_noise(w, h, 60, 3) * 5 + x / w * 1.6)
    t = cord * .5 + folds * .3 + soft_noise(w, h, 34, 7) * .16
    u, v = x / w * 2 - 1, y / h * 2 - 1
    far = np.clip(np.hypot(u * .85, v * .95), 0, 1.3)
    rgb = ramp(t, '05060B', '10131F', '232B40', '3C4A66') * (1.05 - .5 * far[..., None] ** 2)
    alpha = .74 + .12 * cord + .16 * far ** 2 - .05 * (cord < .32)
    return picture(rgb, np.clip(alpha, .68, .96))


def pathway_icon():
    """A silver-black blade hanging on the thread it is about to cut."""
    new = lambda: Ink(16)
    blade = new().poly([(6, 5.6), (10, 5.6), (10, 11.4), (8, 15.6), (6, 11.4)])
    dark = new().poly([(8, 5.6), (10, 5.6), (10, 11.4), (8, 15.6)])
    guard = new().line([(4.4, 5), (11.6, 5)], 1.3)
    grip = new().line([(8, 1.4), (8, 4.2)], 1.6)
    drops = new().line([(2.5, .6), (2.5, 7)], .7).line([(13.5, .6), (13.5, 7)], .7).drop(2.5, 5.8, 1.5).drop(13.5, 5.8, 1.5)
    knife = stack(metal(blade.mask, SILVER, BRIGHT), flat(dark.mask * blade.mask, '2C3550'), metal(grip.mask, *IRON), metal(guard.mask), flat(new().dot(8, 1.4, .9).mask, BRIGHT))
    art = stack(metal(drops.mask, *BLUE), knife)
    return stack(edge(np.asarray(art)[..., 3] / 255.), art)


def main(assets, preview=None):
    todo = [('ability_menus/blade_of_fate/' + n, fn) for n, fn in WHEEL.items()] + [('blade_of_fate/' + n, fn) for n, fn in SMALL.items()]
    todo += [('pathway_icons/blade_of_fate', pathway_icon), ('blade_of_fate/eyes_closed', eyes_closed)]
    out = []
    for name, fn in todo:
        path = os.path.join(assets, 'textures/gui', name + '.png')
        os.makedirs(os.path.dirname(path), exist_ok=True)
        fn().save(path)
        out.append(path)
    if preview:
        sheet = Image.new('RGBA', (6 * 232, 3 * 232 + 124 + 16 + 440), (60, 60, 68, 255))
        for i, path in enumerate(out):
            img = Image.open(path).convert('RGBA')
            if i < len(WHEEL):
                sheet.alpha_composite(img.resize((224, 224), Image.NEAREST), (i % 6 * 232 + 4, i // 6 * 232 + 4))
            elif img.width == 16:
                j = i - len(WHEEL)
                sheet.alpha_composite(img.resize((112, 112), Image.NEAREST), (j % 11 * 124 + 4, 3 * 232 + j // 11 * 124 + 4))
            else:
                sheet.alpha_composite(img.resize((768, 432), Image.NEAREST), (4, 3 * 232 + 124 + 10))
        sheet.save(preview)
    return out


if __name__ == '__main__':
    print('\n'.join(main(sys.argv[1], sys.argv[2] if len(sys.argv) > 2 else None)))
