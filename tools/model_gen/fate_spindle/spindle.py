"""The Fate Spindle (the Uniqueness of the Eternal Edict pathway): its textures, icons and item models.

A drop spindle of dark violin wood, wound with pale thread, an eye carved into its head: sewn shut while it is sealed, open once
it isn't (2026-12-25).

Writes
  textures/item/fate_spindle_model.png        256 x 256: the spindle drawn in the hand (client/fate_spindle: SpindleShape,
                                              SpindleEye, SpindleThread); ZONES below must match the rects in those classes
  textures/item/fate_spindle.png              the inventory icons, 16 x 16, 24 frames stacked (+ .mcmeta): sealed;
      fate_spindle_unsealed.png               with its eye open; and with one of the women leading:
      fate_spindle_gatherer.png               river-blue, drops falling;
      fate_spindle_weaver.png                 a blind eye, a bit of cloth;
      fate_spindle_judge.png                  a red ring in the eye, the iron a blade
  textures/gui/fate_spindle/spindle.png       32 x 32, the sealed icon drawn finer: the Uniqueness's icon in menus and on the HUD
  textures/item/fate_spindle_item.png         128 x 128: the 3D item model (dropped, in item frames, held by mobs)
  models/item/fate_spindle.json               that model, sealed; ..._unsealed.json: its eye open, threads in the air
  models/item/fate_spindle_icon.json          (and _icon_unsealed, _icon_gatherer, _icon_weaver, _icon_judge) the flat icons
  items/fate_spindle.json                     which of them is shown: the icon in the inventory, the 3D model elsewhere, by the
                                              flags FateSpindleLook paints (0 unsealed; 3, 4, 5 who leads)

In either hand the spindle is none of these: client/fate_spindle/FateSpindleGear draws SpindleShape there.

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
    """A lid from the frame (v 0) to its edge (v 1): the fold under the brow, the swell over the ball, and along the edge a line of
    silver let into the wood, then black. From far off that line and the stitches are what says: an eye, and shut."""
    u, v = grid(w, h)
    side = np.abs(u * 2 - 1)
    light = np.interp(v, (0, .05, .13, .21, .27, .34, .55, .74, .84, 1), (.40, .80, 1.32, .85, .34, 1.02, 1.52, 1.62, 1.15, .6) if upper
                      else (.50, .90, 1.45, 1.52, 1.58, 1.66, 1.74, 1.60, 1.40, 1.0))
    light = light * (1 - .32 * side ** 2)
    out = wood(w, h, 41 if upper else 47, u, light)
    # fine cuts of the knife that follow the lid's round, up in the fold and round the corners
    cuts = (np.sin((u - .5) * (1.15 - .3 * v) * 74) > .86) & (v > .06) & (v < .24)
    out[cuts] *= .74
    if upper:                                                   # the silver, thin toward the corners
        wide = .052 * (1 - .55 * side ** 3)
        inlay = np.clip(1.6 - np.abs(v - .875) / wide, 0, 1)
        out = toward(out, '2A1A14', np.clip(1 - np.abs(v - .800) / .03, 0, 1) * .8)
        out = toward(out, 'C9D6E6', inlay * (.72 + .28 * dot(u, .42, .5)))
    line = np.clip((v - (.945 if upper else .975)) / .02, 0, 1)
    return solid(toward(out, '0D0B12', line * .97))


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
        # moonlight wound round the pupil, thread over thread, over the deep blue of a river at night
        c = tint(1.02 - .98 * t ** .85 + .46 * (fibre - .5) + .20 * (fine - .5), '1C2C46', '3D5B82', '7392B6', 'B4C6DB', SILVER, 'F6F9FD')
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
    """The silver almond, its upper half and its lower half side by side; rows by SpindleEye.ROWS. Chased, not cut: a cord of
    two strands along its crest, leaves laid along its slope, all in one tone's worth of light and shade, so that from a few
    steps off it is simply silver."""
    y, x = np.mgrid[0:h, 0:w]
    n = soft_noise(w, h, 9, 71)
    light = np.interp(y + .5, (0, 4, 4.5, 6, 8.5, 9.5, 12.5, 13.5, 17, 18), (.26, .46, .84, 1.02, .90, 1, 1, 1.02, .84, .70))
    out = tint(.56 + .20 * (n - .5), *METAL) * light[..., None]
    crest = (y >= 9) & (y < 13)                                 # the cord: ten turns to a half of the almond, a soft hollow between two
    turn = ((x + .5) - (y - 9) * 1.6) / 6.4 % 1
    lay = np.array([.62, 1, .94, .60])[np.clip(y - 9, 0, 3)]
    out[crest] = tint(.16 + .80 * lay * (1 - .80 * dot(turn, .5, .36)), '5B6B89', '8C9FBD', 'C3D0E1', 'F2F6FB')[crest]
    out[y == 8] = tint(.35 + .1 * n, *METAL)[y == 8]
    slope = (y >= 13) & (y < 18)                                # leaves, each lying over the foot of the next, a rib along the middle
    along, up = (x + .5) / 16 % 1, (y + .5 - 15.5) / 2.5
    wide = np.sin(np.pi * np.clip(along * 1.04, 0, 1) ** .75)
    leaf = np.clip((wide - np.abs(up)) * 2.2 + .25, 0, 1)
    rib = np.clip(1 - np.abs(up) * 2.2, 0, 1) * (along < .86)
    out = np.where(slope[..., None], tint(.40 + .24 * leaf + .10 * rib - .08 * (up > .3), *METAL) * np.interp(y, (13, 17), (1.05, .86))[..., None], out)
    return solid(out)


def side(w, h):
    """The frame's outside: plain between two raised edges, with a long thin drop of river blue inlaid every so often."""
    y, x = np.mgrid[0:h, 0:w]
    out = tint(.54 + .14 * (soft_noise(w, h, 9, 79) - .5), *METAL) * np.array([.80, 1.12, .84, .95, .95, .84, 1.08, .74])[y][..., None]
    along = (x + .5) / 16 % 1
    drop_ = (np.abs(y - 3.5) < 1) & (along > .22) & (along < .84) | (y > 1) & (y < 6) & (along > .56) & (along < .72)
    return solid(toward(out, '86A6CB', drop_ * .62))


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


# ---- the flat icons

def finer(small):
    """An icon at twice its size, its slanting edges smoothed: each spot becomes four that lean toward like neighbours."""
    w, h = small.size
    get = lambda x, y: small.getpixel((max(0, min(w - 1, x)), max(0, min(h - 1, y))))
    out = Image.new('RGBA', (2 * w, 2 * h))
    for y in range(h):
        for x in range(w):
            p, up, right, down, left = get(x, y), get(x, y - 1), get(x + 1, y), get(x, y + 1), get(x - 1, y)
            four = (up if left == up != right and up != down else p, right if up == right != left and right != down else p,
                    left if down == left != up and left != right else p, down if right == down != up and down != left else p)
            for i, c in enumerate(four):
                out.putpixel((2 * x + i % 2, 2 * y + i // 2), c)
    return out



TONES = {
    'S': (240, 246, 252), 's': (190, 204, 224), 'm': (127, 147, 178), 'n': (74, 88, 116), 'N': (38, 45, 64),     # silver, bright to black
    'L': (176, 112, 62), 'l': (134, 80, 42), 'w': (102, 58, 30), 'v': (66, 35, 18),                              # wood
    'k': (18, 15, 20), 'T': (246, 245, 240), 't': (200, 213, 231), 'u': (143, 180, 216), 'U': (92, 121, 160),       # seam, thread
    'E': (232, 238, 245), 'e': (176, 190, 212), 'I': (169, 206, 238), 'i': (93, 142, 196), 'p': (12, 13, 22),      # the open eye
    'R': (190, 62, 80), 'r': (126, 36, 50), 'P': (207, 217, 232), 'q': (155, 170, 196),                            # the Judge's red; a blind iris
}
#    0123456789abcdef
SEALED_ICON = (
    '.....SSSsss.....',
    '...SsvwllwvsS...',
    '.SswlLLLLLLlwsm.',
    'smkklLTLLTLltkmn',
    '.mnkkTkkTkkTkNN.',
    '...nmtltlwtmn...',
    '.....nmmmmn.....',
    '.....m.Lw.n.....',
    '......mLwn......',
    '......tTuT......',
    '.....TuTtTu.....',
    '.....tTuTtU.....',
    '...sLLllwwwwm...',
    '.....NNmnNN.....',
    '.......mN.......',
    '.......n........',
)
#    0123456789abcdef
UNSEALED_ICON = (
    '.....SSSsss.....',
    '...SslLLLLlsS...',
    '.SskkEEEEEEkksm.',
    'smkEEEEEEEEEEkmn',
    '.mnEEEEEEEEEEnN.',
    '...nmeEEEEemn...',
    '.....nmmmmn.....',
    '.....m.Lw.n.....',
    '......mLwn......',
    '......tTuT......',
    '......TuTt......',
    '......tTuT......',
    '...sLLllwwwwm...',
    '.....NNmnNN.....',
    '.......mN.......',
    '.......n........',
)
# the loose threads: their spots from the cop outward (a line that never breaks), and the two ways the end of each lies in turn
LOOSE_2D = (((5, 10), (4, 9), (3, 8), (2, 8), (1, 9), (0, 9)), ((5, 11), (4, 11), (3, 11), (2, 10), (1, 10), (0, 11)),
            ((10, 10), (11, 10), (12, 9), (13, 9), (14, 10), (15, 10)), ((4, 13), (3, 14), (2, 14), (1, 13), (0, 13)), ((11, 13), (12, 14), (13, 14), (14, 13), (15, 13)))
KINDS = ('sealed', 'unsealed', 'gatherer', 'weaver', 'judge')
# rim, body and light of the iris, and the pupil
IRISES = {'unsealed': ('U', 'i', 'I', 'p'), 'gatherer': ('n', 'U', 'i', 'p'), 'weaver': ('q', 'P', 'E', 'q'), 'judge': ('n', 'R', 's', 'p')}


def icon_frame(kind, frame):
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    px = img.load()
    turn = 2 * math.pi * frame / FRAMES

    def put(x, y, colour, k=1.0):
        colour = TONES.get(colour, colour)
        if 0 <= x < 16 and 0 <= y < 16:
            under = px[x, y][:3] if px[x, y][3] else colour
            px[x, y] = tuple(int(round(a + (b - a) * k)) for a, b in zip(under, colour)) + (255,)
    for y, row in enumerate(SEALED_ICON if kind == 'sealed' else UNSEALED_ICON):
        for x, tone in enumerate(row):
            if tone != '.':
                put(x, y, tone)
    # a shimmer goes down the wound thread, faint while it is sealed
    for y in range(9, 12):
        for x in range(5, 11):
            if px[x, y][3]:
                put(x, y, (255, 255, 255), max(0, math.cos(turn - (x * .8 + (y - 9) * 1.5))) ** 6 * (.6 if kind == 'sealed' else .8))
    if kind == 'sealed':
        return img
    # the eye: looks aside and back, and once in the round it blinks
    rim, body, light, pupil = IRISES[kind]
    look = 0 if kind in ('weaver', 'judge') else (0, 0, 0, 0, 0, 1, 1, 1, 1, 1, 0, 0, 0, 0, 0, 0, -1, -1, -1, -1, -1, -1, 0, 0)[frame]
    for y, row in ((2, 'rbbr'), (3, 'blpb'), (4, 'bppb'), (5, 'rbbr')):
        for x, c in enumerate(row):
            put(6 + look + x, y, {'r': rim, 'b': body, 'l': light, 'p': pupil}[c])
    put(7 + look, 3, (255, 255, 255), .30 if kind == 'weaver' else 1)     # the wet light in it
    put(8 + look, 3, pupil)
    if kind == 'judge':                                         # her pupil stands upright
        for x, y, tone in ((6, 3, 'R'), (6, 4, 'R'), (9, 3, 'R'), (9, 4, 'R'), (7, 2, 's'), (8, 2, 'p'), (7, 3, 's'), (7, 4, 's'), (8, 4, 'p'), (7, 5, 'R'), (8, 5, 'p')):
            put(x, y, tone)
    if frame in (13, 14):                                       # a blink: the lids of the shut eye
        for y in range(1, 6):
            for x in range(2, 14):
                tone = SEALED_ICON[y][x]
                if UNSEALED_ICON[y][x] in 'EekL':
                    put(x, y, 'k' if tone == 'T' and y == 4 else 'w' if tone == 'T' else tone)
    # the loose threads: a glint runs out along each, and its end sinks and rises
    for n, line in enumerate(LOOSE_2D):
        if kind == 'weaver' and n < 2:
            continue
        for i, (x, y) in enumerate(line):
            if i >= 4:
                y += round(math.sin(turn + n * 1.7) * .8)
            if 0 <= y < 16 and px[x, y][3] == 0:
                near = max(0, 1 - abs((frame / FRAMES * 9 + n * 2.3) % 9 - i) / 1.6)
                tone = TONES['u' if kind == 'gatherer' else 't']
                px[x, y] = tuple(int(a + (255 - a) * (near if i else .5)) for a in tone) + ((255, 255, 255, 235, 200, 160)[i],)
    if kind == 'gatherer':                                      # water falls from the point, and from the threads' ends
        for start, x, y0 in ((0, 7, 15), (3, 14, 11), (11, 1, 10), (17, 12, 10)):
            t = (frame - start) % 24
            if t < 10 and y0 + t // 2 < 16 and px[x, y0 + t // 2][3] == 0:
                px[x, y0 + t // 2] = TONES['I'] + (255,)
        put(7, 15, 'I', .5 + .5 * math.sin(turn))
    elif kind == 'weaver':                                      # a corner of cloth, over and under
        for y in range(7, 12):
            for x in range(0, 5):
                sag = 1 if math.sin(turn + x * .9) > .4 and x < 3 else 0
                if x == 0 and (y + frame // 6) % 2:
                    continue
                if px[x, y + sag - 1][3] == 0 and 7 <= y + sag - 1 < 12:
                    px[x, y + sag - 1] = TONES['u' if (x, y) in ((2, 8), (1, 9), (3, 9), (2, 10)) else 'T' if (x + y) % 2 else 't'] + (255,)
        put(5, 10, 'T')
    elif kind == 'judge':                                       # the iron is a blade with a red edge, one thread is black
        for y, row in ((13, 'RNsnNR'), (14, '.RmNr.'), (15, '..Rr..')):
            for x, tone in enumerate(row):
                if tone != '.':
                    put(5 + x, y, tone)
        put(7, 13, (255, 255, 255), (.5 + .5 * math.sin(turn)) * .8)
        for y in range(9, 16):
            px[14, y] = TONES['r' if y % 3 == 0 else 'k'] + (255,)
    return img


def menu_icon():
    """The sealed icon at 32 x 32, drawn, not enlarged: the almond, its lids and lashes, the wound thread, the whorl, the iron."""
    n = 32
    ink = lambda: Ink(n, n, units=(n, n))
    arc = lambda h, w, bend=1.0: [(16 + w * u, 7.6 + bend * h * (1 - abs(u) ** 2.25)) for u in np.linspace(-1, 1, 41)]
    outer = ink().poly(arc(7.4, 15.4, -1) + arc(7.0, 15.4)[::-1])
    inner = ink().poly(arc(5.0, 11.6, -1) + arc(4.7, 11.6)[::-1])
    seam = arc(2.4, 11.4)
    under = ink().poly(seam + arc(4.7, 11.6)[::-1])
    y, x = np.mgrid[0:n, 0:n]
    out = np.zeros((n, n, 4))

    def lay(mask, colour):
        colour = np.broadcast_to(colour, (n, n, 3))
        a = np.clip(mask, 0, 1)[..., None]
        out[..., :3] = out[..., :3] * (1 - a) + colour * a
        out[..., 3:] = np.maximum(out[..., 3:], a * 255)
    # iron, ferrule, shaft, cop, whorl, from the back to the front
    lay(ink().poly([(13.6, 26.5), (18.4, 26.5), (16, 32)]).mask, tint(np.clip((x - 13) / 6, 0, 1), '8FA6C8', '2A2F40', '0C0D14'))
    lay(ink().poly([(13, 25.4), (19, 25.4), (18.4, 27.4), (13.6, 27.4)]).mask, tint(1 - (x - 12) / 8, *METAL))
    lay(ink().poly([(14.4, 14.5), (17.6, 14.5), (17.6, 19), (14.4, 19)]).mask, tint(.95 - (x - 14) / 4.5, *VIOLIN))
    cop_ = ink().poly([(14, 17.2), (18, 17.2), (21.6, 21.6), (21.9, 24.4), (10.1, 24.4), (10.4, 21.6)]).mask
    lines = .5 + .5 * np.sin((x * 1.0 + y * 1.25) * math.tau / 5)
    other = .5 + .5 * np.sin((x * 1.0 - y * 1.25) * math.tau / 5)
    lay(cop_, tint(np.where(lines > .62, .72 + .28 * lines, .20 + .50 * other) - .035 * (x - 13), '46526C', '7F9CC4', SILVER, 'FFFFFF'))
    lay(ink().poly([(6.4, 23.6), (25.6, 23.6), (24.6, 26.2), (7.4, 26.2)]).mask, tint(.95 - .5 * (y > 24) - (x - 6) / 34, *VIOLIN))
    lay(ink().line([(6.2, 25.1), (25.8, 25.1)], .8).mask * .9, rgb(SILVER))
    # collar and scrolls, the frame, the lids
    for side in (-1, 1):
        lay(ink().curve([(16 + side * 1.5, 15.3), (16 + side * 4.4, 14.9), (16 + side * 6.4, 16.2), (16 + side * 5.2, 17.6), (16 + side * 4.2, 16.7)], 1.1).mask,
            rgb('B4C4DA' if side < 0 else '7F93B2'))
    lay(ink().poly([(13.2, 14), (18.8, 14), (18.2, 16.4), (13.8, 16.4)]).mask, tint(1 - (x - 12) / 8, *METAL))
    light = .86 - .030 * (y - 2) - .010 * (x - 8)
    beads = np.where((np.arctan2(y - 7.5, (x - 15.5) * .5) * 14 / math.pi + 28) % 2 < 1, .10, -.20)
    lay(outer.mask, tint(light + beads, *METAL))
    lay(ink().poly(arc(5.7, 12.9, -1) + arc(5.4, 12.9)[::-1]).mask, rgb('232A3E'))
    ball_ = np.clip(1 - np.hypot((x - 15) / 11, (y - 5.8) / 5.5), 0, 1)
    lay(inner.mask, tint(.28 + .85 * ball_, *VIOLIN))
    lay(under.mask, tint(.52 + .30 * ball_, *VIOLIN))
    lay(ink().curve(seam[::5], 1.25).mask, rgb('0D0B12'))
    for u in (-.80, -.42, 0, .42, .80):                         # the stitches: over the seam, not under it, or they look like teeth
        y0, r = 7.6 + 2.4 * (1 - abs(u) ** 2.25), 1 - .35 * abs(u)
        lay(ink().line([(16 + 11.4 * u - .3, y0 - 1.9 * r), (16 + 11.4 * u * 1.08 + .3, y0 + 1.9 * r)], .8).mask * 1.15, rgb('F4F6F8'))
    a = out[..., 3]
    out[..., 3] = np.where(a > 110, 255, 0)                     # a menu icon has hard edges
    return Image.fromarray(out.round().clip(0, 255).astype('uint8'), 'RGBA')


FRAMES, FRAME_TIME = 24, 3


def strip(kind):
    out = Image.new('RGBA', (16, 16 * FRAMES), (0, 0, 0, 0))
    for i in range(FRAMES):
        out.paste(icon_frame(kind, i), (0, 16 * i))
    return out


def write_json(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, indent=2) + '\n')


def main():
    tex = ASSETS / 'textures/item'
    tex.mkdir(parents=True, exist_ok=True)
    paint_model().save(tex / (NAME + '_model.png'))
    gui = ASSETS / 'textures/gui' / NAME
    gui.mkdir(parents=True, exist_ok=True)
    menu_icon().save(gui / 'spindle.png')
    for kind in KINDS:
        suffix = '' if kind == 'sealed' else '_' + kind
        strip(kind).save(tex / (NAME + suffix + '.png'))
        write_json(tex / (NAME + suffix + '.png.mcmeta'), {'animation': {'frametime': FRAME_TIME, 'interpolate': True}})
    print('wrote the textures')


if __name__ == '__main__':
    main()
