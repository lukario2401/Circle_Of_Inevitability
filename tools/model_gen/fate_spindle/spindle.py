"""The Fate Spindle (the Uniqueness of the Eternal Edict pathway): its textures, icons and item models.

A drop spindle of dark violin wood, wound with pale thread, an eye carved into its head: sewn shut while it is sealed, open once
it isn't (2026-12-25).

Writes
  textures/item/fate_spindle_model.png        256 x 256: the spindle drawn in the hand (client/fate_spindle: SpindleShape,
                                              SpindleEye, SpindleThread); ZONES below must match the rects in those classes

Run from any directory: python3 tools/model_gen/fate_spindle/spindle.py   (Pillow and numpy required)
It draws with the pathway's own kit, tools/model_gen/blade_of_fate/art.py.
"""
import json
import math
import sys
from pathlib import Path

import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parents[3]
sys.path.insert(0, str(ROOT / 'tools/model_gen/blade_of_fate'))
from art import BRIGHT, CUT, DARK, LINEN, NIGHT, RIVER, SILVER, STEEL, WOOD, Ink, letter, ramp, rgb, soft_noise    # noqa: E402

ASSETS = ROOT / 'src/main/resources/assets/circle_of_inevitability'
NS = 'circle_of_inevitability:'
NAME = 'fate_spindle'
W, H = 256, 256

ZONES = {  # name: (x, y, w, h), as the rects and dyes in SpindleShape, SpindleEye and SpindleThread
    'cop': (0, 0, 128, 48), 'whorl': (128, 0, 128, 48), 'shaft': (0, 48, 32, 96), 'back': (32, 48, 96, 48),
    'lid': (128, 48, 64, 40), 'lid_low': (192, 48, 64, 32), 'lip': (192, 80, 64, 8), 'ball': (32, 96, 64, 40),
    'silver': (96, 96, 32, 16), 'stud': (96, 112, 8, 8), 'glint': (112, 112, 16, 16), 'drop': (48, 144, 24, 16),
    'iris0': (128, 88, 32, 32), 'iris1': (160, 88, 32, 32), 'iris2': (192, 88, 32, 32), 'iris3': (224, 88, 32, 32),
    'frame': (128, 120, 128, 18), 'iron': (0, 144, 32, 48), 'edge_red': (32, 144, 8, 48), 'edge_cold': (40, 144, 8, 48),
    'thread_silver': (0, 192, 24, 64), 'thread_white': (24, 192, 24, 64), 'thread_dim': (48, 192, 8, 64), 'thread_shine': (72, 192, 24, 64),
    'thread_river': (96, 192, 24, 64), 'thread_night': (120, 192, 24, 64), 'metal': (144, 192, 24, 64),
    'fade0': (168, 192, 8, 64), 'fade1': (176, 192, 8, 64), 'fade2': (184, 192, 8, 64), 'fade3': (192, 192, 8, 64),
    'pulse0': (200, 192, 8, 64), 'pulse1': (208, 192, 8, 64), 'pulse2': (216, 192, 8, 64),
    'ball_light': (72, 144, 64, 40), 'side': (72, 184, 64, 8), 'band_shine': (136, 144, 32, 48), 'band_river': (168, 144, 32, 48), 'band': (200, 144, 32, 48),
}
PERIOD, BAND_PERIOD = 32, 24                                    # threads and ribbons repeat (twice in their zones)

EBONY = ('0C0D14', '191B26', '2C3142', '4A546C')
VIOLIN = ('1E0E08', '40210F', '6B3F22', '935B31', 'BC8149')
METAL = ('3A435A', STEEL, 'B4C4DA', SILVER, BRIGHT)


def grid(w, h):
    """u, v (0..1, the middles of the spots), h x w each."""
    v, u = (np.mgrid[0:h, 0:w] + .5)
    return u / w, v / h


def tint(t, *colours):
    return ramp(np.asarray(t, float), *colours)


def solid(rgbs, alpha=1.0):
    h, w = rgbs.shape[:2]
    a = np.broadcast_to(np.asarray(alpha, float), (h, w)) * 255
    return np.dstack([np.clip(rgbs, 0, 255), a])


def toward(rgbs, colour, k):
    """rgbs, k (0..1, h x w) of the way to 'colour'."""
    return rgbs + (rgb(colour) - rgbs) * np.clip(k, 0, 1)[..., None]


def dot(x, at, wide):
    """1 at 'at', 0 'wide' away from it, smooth."""
    d = np.clip(1 - np.abs(x - at) / wide, 0, 1)
    return d * d * (3 - 2 * d)


def letters(w, h, places, k, width):
    """The letters of fate (art.LETTERS), each at (x, y, which), engraved: a mask h x w."""
    ink = Ink(w, h, units=(w, h))
    for x, y, which in places:
        letter(ink, which, x, y, k, width)
    return ink.mask


# ---- the body

def cop(w, h):
    """Thread wound over thread: hundreds of fine strands at a slant, each lit along its middle, dark where they part."""
    rng = np.random.default_rng(12)
    out = np.empty((h, w, 3))
    out[:] = rgb('2A3146')
    y, x = np.mgrid[0:h, 0:w].astype(float)
    n = 150
    for i in range(n):
        side = 1 if i % 2 else -1
        slope = side * (2.2 + rng.uniform(-.35, .35))
        at = rng.uniform(0, w) + slope * y + 1.2 * np.sin(y * .16 + rng.uniform(0, 6))
        far = np.abs((x - at + w / 2) % w - w / 2) / math.hypot(1, slope) * 1.0
        wide = rng.uniform(.9, 1.3)
        on = far < wide
        tone = rng.uniform(.10, .62) * (.45 + .55 * i / n)      # the deeper ones lie in shadow
        shade = tone + .22 * (1 - far / wide) - .10 * ((y * .5 + x * .5 + i) % 3 < 1)
        c = tint(shade, '2F3A55', '5D7091', '93A7C6', 'BCCBDF', SILVER)
        out[on] = c[on]
    _, v = grid(w, h)
    out *= (1 - .42 * dot(v, 0, .16) - .45 * dot(v, 1, .13))[..., None]     # shadow under the ring and over the whorl
    return solid(out)


def whorl(w, h):
    """Rows by SpindleShape.WHORL_SIDE: the sunk top with a ring of letters, a silver bead, a rim of wood with a silver cord
    let into it, the stepped underside."""
    y, x = np.mgrid[0:h, 0:w]
    n, fine = soft_noise(w, h, 9, 4, True), soft_noise(w, h, 2, 5, True)
    rings = .5 + .5 * np.sin(y * 2.1 + n * 3)                   # the chisel's rings
    wood = tint(.16 + .40 * n * rings + .20 * fine, *VIOLIN)
    metal = tint(.50 + .30 * (n - .5) + .25 * (fine - .5), *METAL)
    out = wood * np.interp(y, (0, 5, 6, 16, 18, 19, 20, 22, 29, 30, 34, 35, 36, 42, 43, 44, 48),
                           (.45, .8, 1.3, 1, 1.0, .75, 1.1, 1.15, .95, 1.25, .95, 1.4, .7, 1, 1.35, .7, .8))[..., None]
    sunk = (y >= 7) & (y < 15)
    out[sunk] = tint(.20 + .30 * n, *EBONY)[sunk]
    out = toward(out, 'E6EEF8', letters(w, h, [(4.6 + 128 / 14 * i, 11, i) for i in range(14)], .74, 1.05) * 1.15)
    bead = (y >= 16) & (y < 18)
    out[bead] = (metal * np.where(y == 16, 1.2, .85)[..., None])[bead]
    inlay = (y >= 23) & (y < 26)                                # a silver cord let into the rim: whole turns of 8 spots
    twist = .5 + .5 * np.sin((x + (y - 23) * 1.6) * math.tau / 8)
    out[inlay] = tint(.30 + .65 * twist, *METAL)[inlay]
    out[(y == 22) | (y == 26)] *= .5
    return solid(out)


def shaft(w, h):
    """Dark violin wood: grain along it, flames across it, varnish worn where the hand is."""
    u, v = grid(w, h)
    grain = soft_noise(w, h, 2.2, 21, True) * .5 + .5 * np.repeat(soft_noise(w, 4, 1.6, 22, True)[:1], h, 0)
    flame = .5 + .5 * np.sin(v * h * .62 + 2.2 * np.sin(u * math.tau) + 3 * soft_noise(w, h, 11, 23, True))
    worn = dot(v, .24, .26)
    t = .22 + .30 * flame + .26 * (grain - .3) + .16 * worn
    out = tint(t, *VIOLIN)
    knot = np.hypot(((u - .3 + .5) % 1 - .5) * 1.6, (v - .335) * 6)  # one knot in it
    out = toward(out, '1E0E07', dot(knot, 0, .16) + .5 * dot(knot, .22, .05))
    return solid(out)


def wood(w, h, seed, u, light):
    """Carved wood: 'light' (h x w) is how the carving catches the light, 1 flat."""
    flame = .5 + .5 * np.sin(u * w * .34 + 4 * soft_noise(w, h, 12, seed))
    t = .30 + .24 * flame + .20 * (soft_noise(w, h, 2.4, seed + 1) - .5)
    return np.clip(tint(t, *VIOLIN) * light[..., None], 0, 255)


def almond(u):
    return np.maximum(0, 1 - np.abs(u) ** 2.25)


def back(w, h):
    """The wood behind the eye with a second eye cut into it, shut for good: a hanging seam and its lashes."""
    u, v = grid(w, h)
    x, y = (u * 2 - 1), (v * 2 - 1) * almond(u * 2 - 1)
    light = 1.05 - .55 * dot(np.abs(v * 2 - 1), 1, .30) + .12 * (soft_noise(w, h, 7, 31) - .5)
    seam = .36 * (1 - x * x)
    d = y - seam
    cut = np.clip(1 - np.abs(d) / .075, 0, 1) * (np.abs(x) < .80)
    lip = np.clip(1 - np.abs(d - .13) / .07, 0, 1) * (np.abs(x) < .80)
    fold = np.clip(1 - np.abs(y + .30 * (1 - x * x) + .04) / .05, 0, 1) * (np.abs(x) < .62)
    for i in range(7):
        a = -.66 + .22 * i
        t = np.clip((y - .36 * (1 - a * a)) / .42, 0, 1)
        near = np.abs(x - a - .15 * a * t) * 2.72 / 1.62
        on = (y > .36 * (1 - a * a)) & (y < .36 * (1 - a * a) + .40)
        cut = np.maximum(cut, np.clip(1 - near / (.075 - .045 * t), 0, 1) * on)
        lip = np.maximum(lip, np.clip(1 - np.abs(near - .10) / .05, 0, 1) * on * .5)
    out = wood(w, h, 32, u, light + .55 * lip - .35 * fold)
    out = toward(out, 'B4C4DA', cut * .95)                      # the cuts are filled with silver
    out = toward(out, '180B05', np.clip(1 - np.abs(d + .115) / .04, 0, 1) * (np.abs(x) < .8) * .6)
    return solid(out)


def lid(w, h, upper):
    """A lid from the frame (v 0) to its edge (v 1): the fold under the brow, the swell over the ball, a black line along the edge."""
    u, v = grid(w, h)
    side = np.abs(u * 2 - 1)
    light = np.interp(v, (0, .05, .13, .21, .27, .34, .55, .80, .90, .93, 1), (.35, .75, 1.35, .85, .42, .95, 1.30, 1.45, 1.35, .8, .5) if upper
                      else (.35, .65, 1.0, .85, .55, .95, 1.15, 1.25, 1.2, .9, .6))
    light = light * (1 - .30 * side ** 2)
    out = wood(w, h, 41 if upper else 47, u, light)
    # fine cuts of the knife that follow the lid's round, up in the fold and round the corners
    cuts = (np.sin((u - .5) * (1.15 - .3 * v) * 74) > .86) & (v > .06) & (v < .24)
    out[cuts] *= .70
    line = np.clip((v - (.925 if upper else .95)) / .02, 0, 1)
    out = toward(out, '0D0B12', line * .96)
    shine = np.clip(1 - np.abs(v - .90) / .022, 0, 1) * (1 - side ** 3) * (.55 if upper else .35)
    return solid(toward(out, 'F0CDA0', shine))


def lip(w, h):
    u, v = grid(w, h)
    return solid(tint(.55 - .5 * v + .15 * (soft_noise(w, h, 4, 51) - .5), '0D0B12', '3A2430', '9D8A92', 'DCD3D2'))


def ball(w, h):
    """The white: moonlit, in the upper lid's shadow above, blue toward the corners, with veins as fine as thread."""
    u, v = grid(w, h)
    x, y = u * 2 - 1, v * 2 - 1
    t = .95 - .50 * np.abs(x) ** 2.4 - 1.25 * np.clip(-y - .22, 0, 1) - .22 * np.clip(y - .3, 0, 1) + .08 * (soft_noise(w, h, 5, 61) - .5)
    out = tint(t, '4F5F80', '94A6C4', 'D3DDEA', 'F4F5F6')
    return solid(out * marble(w, h)[..., None])


def marble(w, h):
    """The faintest marbling of the white (one low, wide pattern, so that it never reads as streaks)."""
    return 1 + .05 * (soft_noise(w, h, 13, 62) - .5)


def ball_light(w, h):
    """The same white by its own light, half as strong."""
    out = ball(w, h)
    out[..., 3] = 255 * .55
    return out


def iris(w, h, face):
    """The iris: thread wound round the pupil. 0 nobody's, 1 the Gatherer's, 2 the Weaver's, 3 the Judge's."""
    big = 4
    y, x = (np.mgrid[0:h * big, 0:w * big] + .5) / (h * big) * 2 - 1
    r, a = np.hypot(x, y), np.arctan2(y, x)
    fibre = .5 + .5 * np.sin((a + 1.1 * r) * 22) * np.cos((a - .6 * r) * 9 + .8)
    fine = .5 + .5 * np.sin((a + 1.4 * r) * 47 + 2)
    inner = {0: .31, 1: .35, 2: .18, 3: .30}[face]
    t = np.clip((r - inner) / (.86 - inner), 0, 1)              # 0 at the pupil, 1 at the rim
    if face == 0:
        c = tint(.95 - .85 * t + .38 * (fibre - .5) + .18 * (fine - .5), '3E5F88', '6D97C4', 'A9C8E6', SILVER, 'FBFDFF')
    elif face == 1:
        c = tint(.80 - .75 * t + .30 * (fibre - .5) + .22 * np.sin(r * 26), '1F4468', '3F74A8', RIVER, 'BFDCF5', 'F2F9FF')
    elif face == 2:                                             # blind: pale, crossed like cloth, hardly a pupil
        weave = (np.sin(x * 26) * np.sin(y * 26) > 0) * .16
        c = tint(.86 - .34 * t + weave - .1 + .10 * (fibre - .5), '7F93B2', 'B4C4DA', SILVER, 'F6F8FB')
    else:
        c = tint(.86 - .52 * t + .34 * (fibre - .5) + .16 * (fine - .5), '39415A', '6F7E9A', 'AFC0D8', 'E9EFF6')
    dark = np.clip((r - .80) / .07, 0, 1) * (.55 if face == 2 else .92)     # the dark ring round it
    c = c + (rgb('10131E') - c) * dark[..., None]
    if face == 3:                                               # a pupil drawn out like a spindle, and one thin red ring
        pupil = np.abs(x) / np.maximum(.001, .235 * np.clip(1 - (np.abs(y) / .70) ** 1.6, 0, 1)) < 1
        c = c + (rgb(CUT) - c) * (np.clip(1.4 - np.abs(r - .66) / .045, 0, 1))[..., None]
        halo = np.abs(x) / np.maximum(.001, .33 * np.clip(1 - (np.abs(y) / .80) ** 1.6, 0, 1)) < 1
        c[halo] = c[halo] * .45
    else:
        pupil = r < inner
        c = c + (rgb('0A0C14') - c) * (np.clip(1 - np.abs(r - inner) / .05, 0, 1) * .6)[..., None]
    c[pupil] = rgb('8D9DB8' if face == 2 else '07080E')
    c = c * (1 - .50 * np.clip((-y - .18) / .62, 0, 1) * (r < .985))[..., None]     # the upper lid's shadow
    alpha = (r < .985).astype(float)
    small = np.dstack([c * alpha[..., None], alpha]).reshape(h, big, w, big, 4).mean((1, 3))
    out = small[..., :3] / np.maximum(.01, small[..., 3:])
    return solid(out, small[..., 3] > .5)


def frame(w, h):
    """The silver almond, its upper half and its lower half side by side; rows by SpindleEye.ROWS."""
    u, v = grid(w, h)
    y, x = np.mgrid[0:h, 0:w]
    n, fine = soft_noise(w, h, 8, 71), soft_noise(w, h, 2, 72)
    light = np.interp(y + .5, (0, 4, 4.5, 8.5, 9.5, 12.5, 13.5, 17, 18), (.22, .40, .92, 1.12, .95, .95, 1.10, .72, .60))
    out = tint(.52 + .42 * (n - .5) + .22 * (fine - .5), *METAL) * light[..., None]
    crest = (y >= 9) & (y < 13)                                 # its front is a row of tiny beads
    beads = np.array([.12, .70, 1, .62])[x % 4] - .16 * (np.abs(y - 10.5) > 1)
    out[crest] = tint(beads, '2A3146', STEEL, SILVER, BRIGHT)[crest]
    out[(y == 8) | (y == 13)] = rgb('2A3146')
    rays = (y >= 14) & (y < 17) & (x % 8 == 4) | (y >= 14) & (y < 16) & (x % 8 == 0)     # and rays cut into its slope, long and short
    out[rays] = rgb('2A3146')
    grown = np.clip((soft_noise(w, h, 6, 77) - .62) * 3, 0, .55) * (y >= 4)     # tarnish, where nobody rubs it
    return solid(toward(out, '39415A', grown))


def side(w, h):
    """The frame's outside: two threads cut into it that cross and part and cross again, a drop in every gap."""
    y, x = np.mgrid[0:h, 0:w]
    out = tint(.62 + .35 * (soft_noise(w, h, 5, 79) - .5), *METAL) * np.array([.7, 1.05, 1, 1, 1, 1, 1.05, .7])[y][..., None]
    for sign in (-1, 1):
        far = np.abs(y - 3.5 - sign * 2.1 * np.sin((x + .5) * math.tau / 16))
        out = toward(out, '232A3E', np.clip(1.25 - far, 0, 1))
    return solid(toward(out, '4F7FB0', (np.abs(y - 3.5) < 1) & (x % 8 > 2) & (x % 8 < 5)))


def silver(w, h):
    y, _ = np.mgrid[0:h, 0:w]
    n = soft_noise(w, h, 5, 81, True)
    light = np.interp(y, (0, 1, 3, 4, 6, 8, 9, 10, 12, 13, 15), (.6, 1.1, 1.2, .9, .65, .6, .75, .8, 1.15, 1.0, .6))
    return solid(tint(.58 + .35 * (n - .5), *METAL) * light[..., None])


def stud(w, h):
    u, v = grid(w, h)
    return solid(tint(1.0 - .8 * np.hypot(u - .4, v - .35), *METAL))


def glint(w, h):
    u, v = grid(w, h)
    x, y = np.abs(u * 2 - 1), np.abs(v * 2 - 1)
    a = np.clip(1.25 - np.hypot(x, y) * 1.9, 0, 1) + np.clip(1 - np.minimum(x, y) / .10, 0, 1) * np.clip(1 - np.maximum(x, y), 0, 1) * .7
    return solid(np.broadcast_to(rgb('FFFFFF'), (h, w, 3)), np.where(a > .12, np.minimum(1, a), 0))


def drop(w, h):
    """Five sides of 4 spots; from the point (row 0) to the round end: deep blue, a bright spot high on one side, light gathered low."""
    y, x = np.mgrid[0:h, 0:w]
    side = np.minimum(x // 4, 4)
    t = np.array([.50, .72, .46, .40, .62])[side] - .22 * dot(y, 7.5, 5) + .30 * dot(y, 12.5, 3.5)
    t = np.where((side == 1) & (y >= 7) & (y < 10), 1, t)
    return solid(tint(t, '3F74A8', RIVER, 'CFE2F4', 'FFFFFF'), .95)


def iron(w, h):
    """Near-black iron, from its edge (u 0) to its ridge (u 1): ground bright along the edge, a cold light on the ridge."""
    u, v = grid(w, h)
    n, fine = soft_noise(w, h, 7, 91), soft_noise(w, h, 1.6, 92)
    u = np.where(u < .5, u * 2, (1 - u) * 2)
    t = .10 + .26 * n + .16 * fine + .55 * dot(u, 1, .22) + .75 * dot(u, 0, .16) + .10 * np.sin(v * 60) * (v < .3)
    return solid(tint(t, '08090E', '14161F', '2A2F40', '5D6B88', 'B4C4DA', 'E6EEF8'))


def edge(w, h, colours, alpha):
    u, v = grid(w, h)
    return solid(tint(u, *colours), np.interp(u, (0, .25, .5, 1), alpha))


# ---- the threads

def cord(w, h, *colours, sides=(1, .84, .68), twist=.30):
    """Three sides of a twisted thread, 8 spots each: dark at both edges, light along the middle, the twist running round it."""
    y, x = np.mgrid[0:h, 0:w]
    across = np.abs((x % 8) - 3.5) / 3.5
    ply = .5 + .5 * np.sin((x * 1.0 + y * 1.0) * math.tau / 8)
    t = .92 - .42 * across ** 2 + twist * (ply - .5)
    out = tint(t, *colours) * np.array(sides)[np.minimum(x // 8, 2)][..., None]
    return solid(out)


def night(w, h):
    """The thread the Judge leads by: near-black, one side of it the red of a cut."""
    out = cord(w, h, '050609', '14161F', DARK, '39415A', sides=(1, .8, 1))
    y, x = np.mgrid[0:h, 0:w]
    red = (x >= 16) & (x < 20)
    out[red, :3] = tint(.35 + .5 * (.5 + .5 * np.sin((x + y) * math.tau / 8)), '7E2432', CUT, 'D86A76')[red]
    return out


def fade(w, h, strength):
    y, x = np.mgrid[0:h, 0:w]
    return solid(np.broadcast_to(rgb('DCE7F4'), (h, w, 3)), strength * (1 - .25 * (np.abs(x - 3.5) / 3.5) ** 2))


def pulse(w, h, strength):
    return solid(np.broadcast_to(rgb('FFFFFF'), (h, w, 3)), strength)


def band(w, h, film, *colours):
    """A ribbon: fine threads side by side, the outer ones the strongest; between them nothing, or a film of light as strong as
    'film' says."""
    y, x = np.mgrid[0:h, 0:w].astype(float)
    turn = y / BAND_PERIOD * math.tau
    out, alpha = np.empty((h, w, 3)), np.full((h, w), film)
    out[:] = rgb(colours[2])
    # where each lies, half its width, how bright it is
    for at, wide, tone in ((1.5, 1.5, 1), (5.4, .9, .62), (8.5, .6, .82), (12, 1, .9), (15.4, .6, .55), (18.6, .9, .78), (21.8, .6, .95), (25.2, 1, .66),
                           (27.8, .5, .85), (30.5, 1.5, 1)):
        far = np.abs(x + .5 - at) / wide
        on = far <= 1
        c = tint(tone - .30 * far ** 2 + .10 * np.sin(turn * 3 + at), *colours)
        out[on], alpha[on] = c[on], np.maximum(alpha, .35 + .65 * tone if film else 1)[on]
    return solid(out, alpha)


PAINT = {
    'cop': cop, 'whorl': whorl, 'shaft': shaft, 'back': back, 'lid': lambda w, h: lid(w, h, True), 'lid_low': lambda w, h: lid(w, h, False),
    'lip': lip, 'ball': ball, 'ball_light': ball_light, 'silver': silver, 'stud': stud, 'glint': glint, 'drop': drop,
    'iris0': lambda w, h: iris(w, h, 0), 'iris1': lambda w, h: iris(w, h, 1), 'iris2': lambda w, h: iris(w, h, 2), 'iris3': lambda w, h: iris(w, h, 3),
    'frame': frame, 'side': side, 'iron': iron,
    'edge_red': lambda w, h: edge(w, h, ('EBC4C9', CUT, CUT, '7E2432'), (1, 1, .85, .10)),
    'edge_cold': lambda w, h: edge(w, h, (BRIGHT, SILVER, STEEL), (1, .9, .5, .1)),
    'thread_silver': lambda w, h: cord(w, h, '53627F', '9DB0CC', 'CBD7E6', 'E9F0F8'),
    'thread_white': lambda w, h: cord(w, h, '6E7488', 'BFC4CE', LINEN, 'FFFFFF'),
    'thread_dim': lambda w, h: cord(w, h, '364360', '6D85AC', RIVER, 'BAD2EA'),
    'thread_shine': lambda w, h: cord(w, h, '8FA6C8', 'C9D8EA', 'EAF1F9', 'FFFFFF', sides=(1, .93, .84)),
    'thread_river': lambda w, h: cord(w, h, '3B6A9C', '6FA0D0', 'A6CBEC', 'E4F2FE', sides=(1, .92, .82)),
    'thread_night': night,
    'metal': lambda w, h: cord(w, h, '55637F', '9DB0CC', SILVER, BRIGHT, sides=(1, .88, .76), twist=.14),
    'fade0': lambda w, h: fade(w, h, .80), 'fade1': lambda w, h: fade(w, h, .56), 'fade2': lambda w, h: fade(w, h, .36), 'fade3': lambda w, h: fade(w, h, .20),
    'pulse0': lambda w, h: pulse(w, h, .95), 'pulse1': lambda w, h: pulse(w, h, .60), 'pulse2': lambda w, h: pulse(w, h, .30),
    'band': lambda w, h: band(w, h, 0, '53627F', '9DB0CC', 'CBD7E6', 'EEF3FA'),
    'band_shine': lambda w, h: band(w, h, .16, '8FA6C8', 'BFD0E6', 'DCE7F4', 'FFFFFF'),
    'band_river': lambda w, h: band(w, h, .22, '4F7FB0', RIVER, 'A9CDEE', 'E4F2FE'),
}


def paint_model():
    sheet = np.zeros((H, W, 4))
    for name, (x, y, w, h) in ZONES.items():
        sheet[y:y + h, x:x + w] = PAINT[name](w, h)
    return Image.fromarray(sheet.round().clip(0, 255).astype('uint8'), 'RGBA')


def main():
    tex = ASSETS / 'textures/item'
    tex.mkdir(parents=True, exist_ok=True)
    paint_model().save(tex / (NAME + '_model.png'))
    print('wrote the textures')


if __name__ == '__main__':
    main()
