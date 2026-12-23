"""The plates: every bigger picture on an Eternal Edict model, and the signs the icons share with them.

A sign is fn(new): 'new()' gives an empty Ink in 16 x 16 units, whatever the real size; it returns a finished image. SIGNS
holds them by id: 'wound', 'fire'... are combat/LatentFates' ids, 'guess_strike'... Foretell's guesses. A new sign here
becomes a model (sign_<id>, models.py) and can be a small icon (icons.py) without more work.
"""
import math

import numpy as np
from PIL import Image

from art import (BRIGHT, CUT, DARK, LINEN, NIGHT, RIVER, SILVER, STEEL, Ink, blur, edge, flat, glow, letter, metal, picture, ramp,
                 smooth, soft_noise, stack)
from kit import PLATES, plate

RED = ('6E1E2A', '962F3E', CUT, 'E08A92')
BLUE = ('34506F', '5F86AE', RIVER, 'D6E8F8')
CLOTH = ('A9AEBB', 'D6D6D6', LINEN, 'FFFFFF')
IRON = ('2A3044', '4A5570', '7F93B2', SILVER)


def grid(w, h=None):
    h = h or w
    v, u = np.mgrid[0:h, 0:w]
    return (u + .5) / w, (v + .5) / h


# ------------------------------------------------------------------ the violin

def body_outline(k=1.0):
    """The right half's points from the lower end up, then mirrored; the body is 26 long and about 15.6 wide."""
    half = [(0, 0), (2.6, .1), (5.2, .9), (7.1, 2.9), (7.8, 5.6), (7.6, 8.2), (6.8, 10.2), (7.3, 11.6), (5.7, 12.2), (4.6, 13.8), (4.4, 15.6),
            (4.9, 17.2), (6.4, 18.2), (5.8, 19.3), (6.2, 21.1), (5.9, 23.2), (4.6, 25), (2.4, 25.8), (0, 26)]
    sharp = {7, 12}                                                 # the four corners
    right = []
    runs, start = [], 0
    for i in sorted(sharp) + [len(half) - 1]:
        runs.append(half[start:i + 1])
        start = i
    for run in runs:
        right += smooth(run, 8)
    return [(x * k, y * k) for x, y in right] + [(-x * k, y * k) for x, y in reversed(right)]


def violin(kind):
    w, h = 34, 54                                                   # half a model pixel each: 17 x 27, one pixel of air
    ink = lambda: Ink(w, h, (17, 27))
    pts = [(8.5 + x, 26.5 - y) for x, y in body_outline()]
    full = ink().poly(pts).mask
    u, v = grid(w, h)
    near = blur(full, 5)
    grain = soft_noise(w, h, 2, 5) * .3 + .5 * np.random.RandomState(3).rand(1, w).repeat(h, 0)
    if kind == 'back':
        flame = .5 + .5 * np.sin((v * 13 + np.abs(u - .5) * 5) * math.tau)
        t = near * .6 + flame * .25 + soft_noise(w, h, 6, 8) * .15
        wood = picture(ramp(t, '32170B', '6B3A1E', '97592F', 'B97C46'), full)
        seam = ink().line([(8.5, 1), (8.5, 26)], .3).mask * full
        return stack(wood, flat(seam, '2A140A', .7))
    t = near ** 1.4 * .8 + grain * .2 + np.exp(-(((u - .4) / .16) ** 2 + ((v - .66) / .2) ** 2)) * .25
    wood = picture(ramp(t, '3A1B0D', '7A4A2A', 'B5743C', 'E0A764'), full)
    line = ink()
    line.line(pts + pts[:1], .55)
    inner = [(8.5 + x * .9, 26.5 - 13 - (y - 13) * .945) for x, y in body_outline()]
    silver = ink().line(inner + inner[:1], .42)
    holes = ink()
    for s in (-1, 1):
        f = [(3.2, 15.9), (2.75, 15.2), (3.35, 14.8), (3.75, 13.6), (4.0, 12), (4.5, 10.7), (5.1, 10.3), (4.75, 9.6)]
        holes.curve([(8.5 + s * x * .98, 26.5 - y) for x, y in f], .62)
        holes.dot(8.5 + s * 3.0, 26.5 - 15.5, .55).dot(8.5 + s * 4.75, 26.5 - 10.0, .62)
    return stack(wood, flat(line.mask * full, '2A130A', .85), flat(silver.mask, SILVER, .8), flat(holes.mask, '0C0806', 1.0))


@plate
def violin_top():
    return violin('top')


@plate
def violin_back():
    return violin('back')


# ------------------------------------------------------------------ music

def music(ink, y0, gap, length, seed, wave=0.0, waves=2, every=17, width=.8, clefs=(4,), bars=()):
    """Five lines running along x, waving, with notes on them. Returns (the lines, the notes)."""
    lines, notes = ink, ink.new()
    rnd = np.random.RandomState(seed)
    at = lambda x: y0 + wave * math.sin(x / length * math.tau * waves)
    xs = np.linspace(-4, length + 4, int(length / 5))
    for i in range(5):
        lines.line([(x, at(x) + i * gap) for x in xs], width)
    for x in bars:
        lines.line([(x, at(x)), (x, at(x) + 4 * gap)], width)
    for x in clefs:
        notes.clef(x, at(x + 6) - 1.05 * gap, gap * 4 / 14.8)
    x, k = max(clefs, default=0) + 6.4 * gap, gap * .52
    taken = lambda q: any(abs(q - b) < 1.6 * gap for b in bars) or any(-1.5 * gap < q - c < 5.2 * gap for c in clefs)
    x, last = (clefs[0] + 6.4 * gap) if clefs else 2 * gap, None
    while x < length - 2 * gap:
        if not taken(x):
            step = int(rnd.randint(3, 9))
            y = at(x) + step * gap / 2
            kind = rnd.rand()
            if kind < .45 and last and x - last[0] < every * 1.5:    # beamed to the one before
                notes.note(x, y, k, flag=False, up=6)
                top, before = (x + 1.2 * k, y - 6 * k), (last[0] + 1.2 * k, last[1] - 6 * k)
                notes.line([before, top], 1.1 * k)
                last = None
            else:
                notes.note(x, y, k, flag=kind > .8, up=6)
                last = None if kind > .8 else (x, y)
        else:
            last = None
        x += every * (.8 + rnd.rand() * .5)
    return lines, notes


def written(lines, notes, faint=.62):
    return stack(glow(np.maximum(lines.mask * .4, notes.mask), 2.2, RIVER, .5), flat(lines.mask, SILVER, faint), metal(notes.mask, r=.8))


@plate
def stave():
    """A stave that waves all the way round a ring (640 x 40): it tiles."""
    w, h = 640, 40
    lines, notes = music(Ink(w, h, (w, h), 4), 14, 4.6, w, 7, 4.5, 4, 17, .8, (6, 326), (160, 320, 480, 636))
    return written(lines, notes)


@plate
def stave_long():
    """A straight ribbon of music, upright: it runs from its lower end to its upper."""
    w, h = 256, 40
    lines, notes = music(Ink(w, h, (w, h), 4), 14, 4.6, w, 11, 4.5, 1.5, 17, .8, (5,), (130, 250))
    img = np.asarray(written(lines, notes), float)
    u, _ = grid(w, h)
    img = picture(img[..., :3], img[..., 3] / 255 * np.clip(np.minimum(u, 1 - u) * 9, 0, 1))
    return img.rotate(90, expand=True)


@plate
def score_page():
    """The empty sheet's staves: four rows (96 x 120)."""
    ink = Ink(96, 120, (96, 120), 4)
    for row in range(4):
        for i in range(5):
            ink.line([(8, 12 + row * 27 + i * 3.6), (88, 12 + row * 27 + i * 3.6)], .7)
        ink.line([(8, 12 + row * 27), (8, 26.4 + row * 27)], .8)
        ink.line([(88, 12 + row * 27), (88, 26.4 + row * 27)], .8)
    return flat(ink.mask, '6C7488', .9)


@plate
def score_notes():
    """What gets written on it: the same place, only the notes."""
    out = None
    for row in range(4):
        one = Ink(96, 120, (96, 120), 4)
        _, notes = music(one, 12 + row * 27, 3.6, 86, 21 + row, 0, 1, 9.5, .5, (10,), ())
        out = notes.mask if out is None else np.maximum(out, notes.mask)
    return stack(glow(out, 1.4, RIVER, .5), metal(out, '10131C', '1E2536', '38465F', '5E7596', r=.8))


@plate
def stave_circle():
    """Music written in a circle, lying on the ground (256): two staves, notes between them, a thin rim of thread."""
    n = 256
    ring, notes = Ink(n, units=(n, n), big=4), Ink(n, units=(n, n), big=4)
    c, rnd = n / 2, np.random.RandomState(5)
    for r in (126, 122.6):
        ring.oval(c, c, r, width=.9 if r > 125 else .6)
    for i in range(5):
        ring.oval(c, c, 88 + i * 5.2, width=.75)
        ring.oval(c, c, 44 + i * 3.6, width=.6)
    ring.oval(c, c, 34, width=.8).oval(c, c, 31, width=.5)
    for i in range(12):
        a = math.tau * i / 12
        ring.line([(c + 88 * math.cos(a), c + 88 * math.sin(a)), (c + 108.8 * math.cos(a), c + 108.8 * math.sin(a))], .8)
        b = a + math.pi / 12
        notes.dot(c + 124.3 * math.cos(b), c + 124.3 * math.sin(b), 1.7)
    for count, base, gap, k in ((36, 88, 5.2, 2.7), (18, 44, 3.6, 2.0)):
        for i in range(count):
            a = math.tau * (i + .5) / count
            if count == 36 and i % 3 == 0 and i % 2:
                continue
            r = base + gap * rnd.randint(0, 9) / 2
            o, t = np.array([math.cos(a), math.sin(a)]), np.array([-math.sin(a), math.cos(a)])
            p = np.array([c, c]) + o * r
            notes.poly([tuple(p + t * 1.35 * k * math.cos(q) + o * .95 * k * math.sin(q)) for q in np.linspace(0, math.tau, 20)])
            foot = p + t * 1.15 * k
            notes.line([tuple(foot), tuple(foot + o * 5.4 * k)], .5 * k)
            if rnd.rand() < .5:
                tip = foot + o * 5.4 * k
                notes.curve([tuple(tip), tuple(tip + t * 1.2 * k - o * 1.5 * k), tuple(tip + t * 1.9 * k - o * 3 * k)], .6 * k)
    for i in range(9):                                             # nine little drops in the middle
        a = math.tau * i / 9
        notes.dot(c + 22 * math.cos(a), c + 22 * math.sin(a), 1.8)
    return stack(glow(np.maximum(ring.mask * .5, notes.mask), 3, RIVER, .5), flat(ring.mask, SILVER, .8), metal(notes.mask, r=.8))


def note_picture(draw, size=22):
    ink = Ink(size)
    draw(ink)
    return stack(edge(ink.mask, '8CA6C8'), metal(ink.mask, r=1.0, tilt=.4))


@plate
def note_a():
    return note_picture(lambda p: p.note(5.4, 12.6, 1.75, up=6.2))


@plate
def note_b():
    def two(p):
        p.note(3.8, 13, 1.45, flag=False, up=7).note(11, 11.8, 1.45, flag=False, up=7)
        p.line([(5.54, 3.3), (12.74, 2.1)], 1.7)
    return note_picture(two)


@plate
def note_c():
    return note_picture(lambda p: p.clef(2.4, .3, .64), 30)


# ------------------------------------------------------------------ letters

@plate
def letters():
    """Sixteen letters in a row, 24 x 32 each (384 x 32)."""
    ink = Ink(384, 32, (384, 32), 6)
    for i in range(16):
        letter(ink, i, 24 * i + 12, 16, 2.45, .95)
    return stack(glow(ink.mask, 2.4, RIVER, .75), metal(ink.mask, r=.9))


@plate
def word_seal():
    """The seal a Word leaves (160): letters round three drops hanging on one cut thread."""
    n = 160
    ring, ink = Ink(n, units=(n, n), big=5), Ink(n, units=(n, n), big=5)
    c = n / 2
    ring.oval(c, c, 77, width=1.3).oval(c, c, 74, width=.6).oval(c, c, 52, width=.6).oval(c, c, 49.4, width=1.2)
    for i in range(16):
        a = math.tau * i / 16
        letter(ink, i * 5 + 2, c + 63 * math.sin(a), c - 63 * math.cos(a), 1.75, .95, 360 * i / 16)
        b = a + math.pi / 16
        ink.dot(c + 63 * math.sin(b), c - 63 * math.cos(b), 1.1)
    for x, top, k in ((-19, -24, 4.4), (0, -30, 5.4), (19, -24, 4.4)):
        ring.line([(c + x, c - math.sqrt(49 ** 2 - x * x)), (c + x, c + top + 24)], .9)
        ink.drop(c + x, c + top + 22, k)
    ring.arc(c, c - 6, 30, 30, 25, 155, .9)
    return stack(glow(np.maximum(ring.mask * .5, ink.mask), 3, RIVER, .55), flat(ring.mask, SILVER, .85), metal(ink.mask, r=1.2))


@plate
def script():
    """One line of running hand, as a creature's fate reads (240 x 24)."""
    ink, rnd = Ink(240, 24, (240, 24), 6), np.random.RandomState(14)
    x, pts = 6.0, [(2, 15)]
    while x < 228:
        for _ in range(rnd.randint(2, 6)):
            kind = rnd.randint(0, 5)
            if kind == 0:                                          # a tall loop
                pts += [(x + 2, 10), (x + 4.6, 3), (x + 2.6, 3.4), (x + 2.4, 15)]
                x += 5
            elif kind == 1:                                        # a loop below
                pts += [(x + 1.6, 10), (x + 3.4, 15), (x + 2.4, 21), (x + .8, 19.5), (x + 4.6, 14)]
                x += 5
            else:                                                  # round letters
                pts += [(x + 1.4, 10), (x + 2.6, 10.4), (x + 2, 15), (x + 3.8, 14.4)]
                x += 4
            if x > 228:
                break
        pts += [(x + 2, 14.4), (x + 4.5, 14.2)]
        x += 5.5
    ink.curve(pts, .95)
    return stack(glow(ink.mask, 2, RIVER, .8), flat(ink.mask, BRIGHT))


# ------------------------------------------------------------------ threads

@plate
def weave():
    """Threads woven into a net that is thicker in its middle (192 x 96): it tiles sideways."""
    w, h = 192, 96
    thin, fat = Ink(w, h, (w, h), 5), Ink(w, h, (w, h), 5)
    for i in range(-8, 24):
        x = i * 12
        thin.curve([(x + 14 * math.sin(v / 96 * 5) + v * .5, v) for v in range(-6, 104, 10)], .7)
        thin.curve([(x + 6 - 14 * math.sin(v / 96 * 5) - v * .5 + 60, v) for v in range(-6, 104, 10)], .55)
    for i in range(16):
        fat.line([(i * 12 + 6, 0), (i * 12 + 6, h)], .85)
    for i in range(16):
        fat.dot(i * 12 + 6, 30 + 20 * math.sin(i * math.tau / 8), 1.5).dot(i * 12 + 6, 68 + 12 * math.cos(i * math.tau / 8), 1.2)
    _, v = grid(w, h)
    fade = np.clip(np.minimum(v * 5, (1 - v) * 3.2), 0, 1) ** .8
    both = np.maximum(thin.mask * .8, fat.mask)
    return stack(flat(fade * .16, RIVER), glow(both * fade, 1.8, RIVER, .5), flat(both * fade, SILVER, .95), flat((fat.mask > .7) * fade, BRIGHT, .8))


@plate
def bead():
    """A silver drop, tip up (20 x 32)."""
    ink = Ink(20, 32, (10, 16)).blob([(5, .4), (5.8, 3.6), (7.6, 7), (9, 10.6), (7.6, 14), (5, 15.4), (2.4, 14), (1, 10.6), (2.4, 7), (4.2, 3.6)])
    shine = Ink(20, 32, (10, 16)).curve([(3.4, 8.6), (2.7, 10.8), (3.4, 12.8)], 1)
    return stack(metal(ink.mask, '4A6286', '8AA6CA', SILVER, 'FFFFFF', r=2.4, tilt=.5), flat(blur(shine.mask, .5), 'FFFFFF', .95))


@plate
def humming():
    """A string that sounds: where it swings, seen all at once. Left half its first note, right half the octave (48 x 192)."""
    w, h = 48, 192
    u, v = grid(w, h)
    out_rgb, out_a = np.zeros((h, w, 3)), np.zeros((h, w))
    for half in (0, 1):
        x = (u * 2 - half - .5) * 2
        swing = np.abs(np.sin(v * math.pi * (half + 1))) * .8
        near = 1 / 12
        inside = np.clip((swing - np.abs(x)) / near + .5, 0, 1)
        rim = np.exp(-((np.abs(x) - swing) / .07) ** 2)
        mine = (u >= half / 2) & (u < (half + 1) / 2)
        a = np.clip(rim * .95 + inside * .2, 0, 1) * np.clip(v * 3.2, 0, 1)
        out_a[mine] = a[mine]
        out_rgb[mine] = ramp(rim, RIVER, BRIGHT)[mine]
    return picture(out_rgb, out_a)


@plate
def heart_threads():
    """Five threads that come down from a halo and close round a heart like fingers (96 x 128)."""
    ink = Ink(96, 128, (96, 128), 5)
    for x, y in ((-34, 0), (-18, -2), (0, -3), (18, -2), (34, 0)):
        side = x / 34
        ink.curve([(48 + x, 2 - y), (48 + x * 1.02, 40), (48 + x * .86, 72), (48 + side * 22, 96), (48 + side * 13 - (0 if x else 0), 110 + abs(side) * 8)], 1.5)
    ink.curve([(27, 92), (36, 100), (48, 103), (60, 100), (69, 92)], 1.2).curve([(28, 106), (37, 113), (48, 115), (59, 113), (68, 106)], 1.2)
    return stack(glow(ink.mask, 2.5, RIVER, .55), flat(ink.mask, BRIGHT))


@plate
def ghost_face():
    u, v = grid(24)
    rim = np.maximum(np.abs(u - .5), np.abs(v - .5)) * 2
    return picture(ramp(rim, RIVER, SILVER, BRIGHT), .1 + .14 * soft_noise(24, 24, 7, 4) + np.clip(rim - .74, 0, 1) * 1.7)


# ------------------------------------------------------------------ the river

@plate
def river_pool():
    """Dark water seen from above (160), rings running out from one drop, moonlight broken on their crests."""
    n = 160
    u, v = grid(n)
    x, y = (u - .5) * 2, (v - .5) * 2
    r = np.hypot(x, y)
    wob = r + (soft_noise(n, n, 26, 3) - .5) * .05
    crest = np.maximum(0, np.sin(wob * 30 - 1.2)) ** 7 * np.clip(1.15 - r, 0, 1)
    broken = np.clip(soft_noise(n, n, 9, 8) * 2.2 - .55, 0, 1)
    light = crest * broken
    body = np.clip((1 - r) * 3.4, 0, 1)
    base = ramp((soft_noise(n, n, 30, 5) + soft_noise(n, n, 13, 6)) * .17 + light, '0B0E18', DARK, '2C3E58', RIVER, SILVER)
    return picture(base, body * (.72 + .28 * light))


@plate
def ripple():
    """One wave of it (256): a bright broken crest with dark water behind."""
    n = 256
    u, v = grid(n)
    r = np.hypot(u - .5, v - .5) * 2
    broken = np.clip(soft_noise(n, n, 16, 2) * 1.7 - .2, 0, 1)
    crest = np.exp(-((r - .965) / .008) ** 2) + .55 * np.exp(-((r - .915) / .007) ** 2) * broken + .3 * np.exp(-((r - .87) / .006) ** 2) * broken
    water = np.clip((r - .74) / .2, 0, 1) * (r < .965)
    return picture(ramp(np.clip(crest + water * .15, 0, 1), '121827', '31496A', RIVER, SILVER, BRIGHT), np.clip(crest * 1.1 + water * .42, 0, 1))


# ------------------------------------------------------------------ the fallen, the mirror, the lips, the heart

def fallen_ink(ink):
    """Someone lying on their side, seen from above (units 32 x 64)."""
    ink.oval(18.6, 9.2, 4.6, 5.2)
    ink.poly([(12.4, 16), (22.4, 15.2), (22, 27), (20.8, 36), (11.6, 36), (11, 25)])
    ink.line([(18.4, 13), (17.6, 18)], 4.2)
    ink.line([(21, 18), (27.4, 22), (26.4, 11.6)], 3.9)              # an arm thrown up
    ink.line([(13, 18), (6.6, 25), (8.6, 33.4)], 3.9)               # the other lies at its side
    ink.line([(18.4, 35), (22.6, 46), (19.4, 58.6)], 5)
    ink.line([(14, 35), (9.8, 46.4), (10.6, 59.4)], 5)
    ink.line([(19.4, 58.6), (22.6, 60.4)], 3.6)
    ink.line([(10.6, 59.4), (7.2, 60.6)], 3.6)
    return ink


@plate
def fallen_fill():
    ink = fallen_ink(Ink(64, 128, (32, 64), 6))
    m = ink.mask
    threads = Ink(64, 128, (32, 64), 6)
    for i in range(-20, 40):
        threads.line([(i * 2.6, 0), (i * 2.6 + 26, 64)], .3)
    return stack(glow(m, 5, RIVER, .35), flat(m, DARK, .42), flat(threads.mask * m, RIVER, .55))


@plate
def fallen_edge():
    m = fallen_ink(Ink(64, 128, (32, 64), 6)).mask
    grown = np.clip(blur(m, 1.5) * 3.2, 0, 1)
    rim = np.clip(grown - m * 1.0, 0, 1)
    return stack(glow(rim, 1.6, RIVER, .8), flat(rim, BRIGHT))


@plate
def mirror_frame():
    """A tall oval frame of twisted silver, a drop on top (30 x 58)."""
    ink = Ink(30, 58, (30, 58), 8)
    ink.oval(15, 31, 12.6, 24.6, width=2.7)
    for i in range(14):
        a = math.tau * (i + .5) / 14
        ink.dot(15 + 12.9 * math.cos(a), 31 + 24.9 * math.sin(a), 1.25)
    ink.drop(15, .4, 1.55)
    ink.curve([(9.4, 8.6), (11, 5), (15, 6.6), (19, 5), (20.6, 8.6)], 1.1)
    return stack(metal(ink.mask, r=1.0))


def mirror_shards():
    """The glass cut into 12 pieces: [(polygon in 0..1), ...], round the blow at (.42, .4)."""
    rnd = np.random.RandomState(9)
    hit = np.array([.42, .4])
    angles = np.sort((np.arange(7) + rnd.rand(7) * .6) / 7 * math.tau)
    rim = [np.array([.5 + .52 * math.cos(a), .5 + .52 * math.sin(a)]) for a in angles]
    half = [hit + (p - hit) * (.4 + .2 * rnd.rand()) for p in rim]
    out = []
    for i in range(7):
        j = (i + 1) % 7
        span = (angles[j] - angles[i]) % math.tau
        arc = [np.array([.5 + .52 * math.cos(angles[i] + span * s / 6), .5 + .52 * math.sin(angles[i] + span * s / 6)]) for s in range(7)]
        out.append([half[i]] + arc + [half[j]])
        out.append([hit, half[i], half[j]])
    return out


SHARD = (32, 60)                                                    # pixels of one piece's cell


@plate
def mirror_glass():
    """Each piece in a cell of its own (7 x 2): the worst moment, seen once more."""
    w, h = SHARD
    u, v = grid(w, h)
    oval = np.hypot((u - .5) / .5, (v - .5) / .5) < 1
    ink = Ink(w, h, (32, 60), 6)                                    # someone on their knees
    ink.oval(16, 25, 3.4, 4).poly([(11, 31), (20.6, 30), (22, 46), (9.6, 46)]).line([(11.4, 46), (20, 47.4), (22.6, 50)], 4.4)
    ink.line([(19.4, 32), (20.6, 40), (15.4, 43.4)], 2.4)
    slash = Ink(w, h, (32, 60), 6).line([(25.4, 13), (16, 30), (8.6, 40)], lambda t: 2.4 * math.sin(math.pi * min(.98, t + .02)) + .3)
    shine = np.exp(-((u + v * .5 - .5) / .05) ** 2) + .6 * np.exp(-((u + v * .5 - .72) / .025) ** 2)
    back = picture(ramp(1 - v + shine * .3 + soft_noise(w, h, 9, 4) * .2, '0E131F', '22324A', '45658C', '9FC0E0'), oval * .92)
    whole = stack(back, flat(ink.mask * oval, '05060B', .95), flat(slash.mask * oval, CUT), flat(np.clip(shine, 0, 1) * oval * .5, BRIGHT, .6))
    a, out = np.asarray(whole, float), Image.new('RGBA', (w * 7, h * 2), (0, 0, 0, 0))
    for i, pts in enumerate(mirror_shards()):
        cell = Ink(w, h, (1, 1), 6).poly([tuple(p) for p in pts])
        rim = Ink(w, h, (1, 1), 6)
        rim.line([tuple(p) for p in pts] + [tuple(pts[0])], .03)
        m = cell.mask
        color = a[..., :3] * (1 - rim.mask[..., None] * .6) + np.array([225, 236, 250]) * rim.mask[..., None] * .6
        out.paste(picture(color, np.clip(m, 0, 1) * a[..., 3] / 255), (i // 2 * w, i % 2 * h))
    return out


@plate
def lips():
    ink = Ink(28, 14, (28, 14), 8)
    ink.blob([(1, 7), (6.4, 4), (11, 2), (14, 3.4), (17, 2), (21.6, 4), (27, 7), (21, 10.6), (14, 12.4), (7, 10.6)])
    shut = Ink(28, 14, (28, 14), 8).curve([(2, 7), (8, 6.6), (14, 7.4), (20, 6.6), (26, 7)], .9)
    return stack(metal(ink.mask, '76819B', 'A9B4C8', 'D5DBE6', 'F6F8FC', r=1.6, tilt=.5), flat(shut.mask, '2A3044'))


@plate
def heart():
    ink = Ink(20, units=(20, 20))
    ink.blob([(10, 5.4), (12.4, 2.6), (16, 2.6), (18.4, 6), (17, 10.6), (10, 17.8), (3, 10.6), (1.6, 6), (4, 2.6), (7.6, 2.6)])
    return stack(metal(ink.mask, '56789C', RIVER, 'D8E8F6', 'FFFFFF', r=2.2, tilt=.5))


# ------------------------------------------------------------------ signs

SIGNS = {}


def sign(fn):
    SIGNS[fn.__name__.rstrip('_')] = fn
    return fn


@sign
def wound(new):
    """Three cuts, the middle one open."""
    a = new().line([(12.4, 1.6), (3.4, 14.4)], lambda t: .5 + 2.6 * math.sin(math.pi * t))
    b = new().line([(6.6, 1.8), (1.6, 9)], lambda t: .4 + 1.5 * math.sin(math.pi * t)).line([(14.4, 7), (9.4, 14.4)], lambda t: .4 + 1.5 * math.sin(math.pi * t))
    return stack(edge(np.maximum(a.mask, b.mask)), metal(b.mask), metal(a.mask, *RED))


@sign
def fire(new):
    """Three tongues of cold fire."""
    a = new().blob([(9, .6), (9.4, 3.6), (11.6, 6), (12.6, 4.2), (14, 8), (13.4, 12), (10.6, 15), (5.6, 15), (2.6, 12), (2.2, 8), (3.8, 5), (4.8, 7.2), (6.4, 5.4), (7, 2.6)])
    b = new().blob([(8.6, 7), (9.4, 9.6), (11, 11), (10, 14), (6.2, 14), (5, 11.4), (6.8, 10)])
    return stack(edge(a.mask), metal(a.mask, *BLUE), metal(b.mask, 'C6DCF2', BRIGHT, 'FFFFFF'))


@sign
def luck(new):
    """A die fallen on its worst side."""
    a = new().poly([(8, 1), (14.6, 4.6), (14.6, 11.4), (8, 15), (1.4, 11.4), (1.4, 4.6)])
    e = new().line([(1.4, 4.6), (8, 8.2), (14.6, 4.6)], .8).line([(8, 8.2), (8, 15)], .8)
    dots = new().oval(8, 4.6, 1.5, 1).dot(4.7, 9.9, 1).dot(10.2, 12, .8).dot(12.6, 7.6, .8).dot(10.2, 9.4, .8).dot(12.6, 10.4, .8)
    return stack(edge(a.mask), metal(a.mask, r=.8), flat(e.mask, STEEL), flat(dots.mask, NIGHT))


@sign
def mind(new):
    """A head from the side with a tangle in it."""
    a = new().blob([(9, 1), (13.2, 3.4), (14, 7.6), (12, 11), (11.6, 15), (5.6, 15), (5.4, 12.8), (2.8, 12.4), (3.2, 9.8), (1.8, 8.6), (3.4, 6), (4.6, 2.6)])
    t = [(8.6 + (.5 + i * .3) * math.cos(i * .95), 6.6 + (.5 + i * .28) * math.sin(i * .95)) for i in range(13)]
    return stack(edge(a.mask), metal(a.mask, r=1), flat(new().curve(t, .9).mask, NIGHT))


@sign
def desire(new):
    """An open hand and what falls from it."""
    a = new()
    a.poly([(3.2, 1), (12.4, 1), (12.6, 5.8), (10.6, 7.6), (4.8, 7.6), (3.2, 5)])
    for x, y in ((4.4, 9.6), (6.9, 11), (9.4, 10.8), (11.7, 9)):
        a.line([(x, 6), (x, y)], 1.9)
    a.line([(3.6, 3), (1.4, 6.6)], 1.8)
    b = new().poly([(8, 11.4), (10.4, 13.6), (8, 15.9), (5.6, 13.6)])
    cut = new().line([(5.65, 6.4), (5.65, 9)], .5).line([(8.15, 6.4), (8.15, 9.6)], .5).line([(10.6, 6.4), (10.6, 9)], .5)
    return stack(edge(a.mask), metal(a.mask, r=1), flat(cut.mask, '3A435A'), edge(b.mask), metal(b.mask, *BLUE))


@sign
def sickness(new):
    """A round thing with too many arms."""
    a = new()
    for i in range(8):
        q = math.tau * i / 8 + .2
        a.line([(8 + 3 * math.cos(q), 8 + 3 * math.sin(q)), (8 + 6.2 * math.cos(q), 8 + 6.2 * math.sin(q))], 1).dot(8 + 6.4 * math.cos(q), 8 + 6.4 * math.sin(q), 1.15)
    b = new().oval(8, 8, 4.3)
    c = new().dot(6.6, 7, 1).dot(9.6, 8.8, 1.2).dot(8.8, 5.6, .6)
    return stack(edge(np.maximum(a.mask, b.mask)), metal(a.mask, *IRON), metal(b.mask, r=1.4), flat(c.mask, '3A435A'))


@sign
def fear(new):
    """A wide eye."""
    a = new().poly(smooth([(.8, 8), (4, 4), (8, 2.8), (12, 4), (15.2, 8), (12, 12), (8, 13.2), (4, 12)], closed=True))
    i, p = new().oval(8, 8, 2.9), new().oval(8, 8, 1.1)
    lash = new()
    for x, y, u, v in ((8, 2.6, 8, .7), (4.2, 3.8, 3, 1.9), (11.8, 3.8, 13, 1.9)):
        lash.line([(x, y), (u, v)], .9)
    return stack(edge(np.maximum(a.mask, lash.mask)), metal(lash.mask), metal(a.mask, r=1.2), metal(i.mask, *IRON), flat(p.mask, BRIGHT))


@sign
def fall(new):
    """A feather broken off, going down."""
    a = new().line([(8, 1), (8, 10.6)], 2.7).poly([(2.8, 8.8), (13.2, 8.8), (8, 15.2)])
    b = new().line([(3.4, 2.4), (3.4, 6)], 1).line([(12.6, 2.4), (12.6, 6)], 1)
    return stack(edge(np.maximum(a.mask, b.mask)), metal(a.mask, r=1.2), metal(b.mask, *BLUE))


@sign
def silence(new):
    """A note struck out by a thread."""
    a = new().note(4.6, 12.4, 1.55, up=6.6)
    b = new().line([(1.4, 3), (14.6, 13.4)], 1.2)
    return stack(edge(a.mask), metal(a.mask, r=.9), edge(b.mask), metal(b.mask, *BLUE))


@sign
def guess_strike(new):
    """A blade coming down."""
    a = new().poly([(14.6, .8), (15, 3.6), (7.4, 11), (5, 8.6), (12.2, 1)])
    b = new().line([(3, 7.4), (8.6, 13)], 1.6).line([(5.4, 10.6), (1.8, 14.2)], 1.7)
    mid = new().line([(13.4, 2.4), (6.8, 9)], .5)
    return stack(edge(np.maximum(a.mask, b.mask)), metal(b.mask, *IRON), metal(a.mask, r=1), flat(mid.mask, STEEL))


@sign
def guess_run(new):
    """Someone running."""
    a = new().oval(10.4, 2.6, 1.9)
    a.line([(9.4, 5.2), (7.2, 9.4)], 2.5).line([(7.4, 9.4), (10.6, 11.4), (9.4, 15)], 1.5).line([(7, 9.4), (4.6, 12), (1.6, 12.4)], 1.5)
    a.line([(9.2, 5.6), (12, 8), (14.6, 7)], 1.25).line([(8.6, 5.6), (5, 5.6), (3.6, 8)], 1.25)
    return stack(edge(a.mask), metal(a.mask, r=.8))


@sign
def guess_power(new):
    """A star of light breaking out."""
    a = new().poly([(8 + (7.6 if i % 2 == 0 else 2.2) * math.sin(math.tau * i / 8), 8 - (7.6 if i % 2 == 0 else 2.2) * math.cos(math.tau * i / 8)) for i in range(8)])
    b = new()
    for i in range(4):
        q = math.tau * (i + .5) / 4
        b.line([(8 + 4 * math.cos(q), 8 + 4 * math.sin(q)), (8 + 6.4 * math.cos(q), 8 + 6.4 * math.sin(q))], 1.1)
    return stack(edge(np.maximum(a.mask, b.mask)), metal(b.mask, *BLUE), metal(a.mask, r=1.2), flat(new().dot(8, 8, 1.3).mask, 'FFFFFF'))


@sign
def guess_bleed(new):
    a = new().drop(9.4, .8, 2.7)
    b = new().drop(3.6, 7.6, 1.6)
    shine = new().curve([(7.6, 7.2), (7.4, 9), (8.4, 10.4)], .8)
    return stack(edge(np.maximum(a.mask, b.mask)), metal(a.mask, *RED, r=1.4), metal(b.mask, *RED), flat(shine.mask, 'F4C8CC'))


def sign_picture(name, size=24):
    return SIGNS[name](lambda: Ink(size))


for _name in SIGNS:
    PLATES['sign_' + _name] = (lambda n: lambda: sign_picture(n))(_name)
