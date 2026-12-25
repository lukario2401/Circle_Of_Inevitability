"""The Last Hourglass (the Uniqueness of the Second Law pathway): its textures, icons and item models.

An hourglass of cracked glass with grey, living sand that only falls (luka, 2026-12-25).

Writes
  textures/item/last_hourglass_model.png      256 x 256: the hourglass drawn in the hand (client/last_hourglass:
                                              HourglassShape, HourglassGlass, HourglassSand); ZONES below must match the
                                              rects in those three classes
  textures/item/last_hourglass.png            the inventory icons, 16 x 16, 24 frames stacked (+ .mcmeta): sealed;
      last_hourglass_unsealed.png             with the glass broken; and
      last_hourglass_burning.png              at Midnight and in Ragnarok, with embers in the heap
  textures/gui/last_hourglass/hourglass.png   32 x 32, the sealed icon drawn finer: the Uniqueness's icon in menus and on the HUD
  textures/item/last_hourglass_item.png       128 x 128: the 3D item model (dropped, in item frames, held by mobs)
  models/item/last_hourglass.json             that model, whole; ..._unsealed.json: its glass broken, shards and a ribbon of
                                              sand in the air; ..._burning.json: the same with embers in the heap
  models/item/last_hourglass_icon.json        (and _icon_unsealed, _icon_burning) the flat icons
  items/last_hourglass.json                   which of them is shown: the icon in the inventory, the 3D model elsewhere, by the
                                              flags HourglassLook paints (0 unsealed, 3 burning)

In either hand the hourglass is none of these: client/last_hourglass/LastHourglassGear draws HourglassShape there.

Run from any directory: python3 tools/model_gen/last_hourglass/hourglass.py   (Pillow and numpy required)
"""
import json
import math
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[3]
ASSETS = ROOT / 'src/main/resources/assets/circle_of_inevitability'
NS = 'circle_of_inevitability:'
NAME = 'last_hourglass'
W, H = 256, 256

ZONES = {  # name: (x, y, w, h), as the rects in HourglassShape, HourglassGlass and HourglassSand
    'clock': (0, 0, 128, 24), 'rim': (0, 24, 128, 24), 'post': (240, 64, 16, 64), 'knob': (0, 112, 32, 16),
    'ring': (32, 112, 32, 8), 'break': (32, 120, 16, 8),
    'pane0': (128, 0, 32, 32), 'pane1': (160, 0, 32, 32), 'pane2': (192, 0, 32, 32), 'pane3': (224, 0, 32, 32),
    'pane_back': (128, 32, 32, 32), 'edge': (160, 32, 32, 8), 'fin': (160, 40, 32, 8),
    'crack0': (192, 32, 32, 4), 'crack1': (192, 36, 32, 4), 'crack2': (192, 40, 32, 4),
    'sheen': (224, 32, 16, 32), 'sheen_small': (240, 32, 16, 16),
    'broken0': (176, 64, 32, 32), 'broken1': (208, 64, 32, 32), 'broken2': (176, 96, 32, 32), 'broken3': (208, 96, 32, 32),
    'ember': (0, 48, 128, 32), 'ember_low': (0, 80, 128, 32), 'stream': (128, 64, 16, 64), 'ribbon': (144, 64, 16, 64),
    'face': (192, 44, 20, 20), 'hand': (112, 112, 16, 16),
    'glint': (96, 112, 8, 8), 'grain': (104, 112, 8, 8), 'ash': (96, 120, 8, 8), 'spark': (104, 120, 8, 8),
    'sand': (0, 128, 128, 128), 'sand_side': (128, 128, 128, 128),
}
PERIOD = 64                                                     # the sand, the thread and the ribbons repeat (twice in their zones)

# the palette
SAND_DARK, SAND, SAND_PALE = (74, 72, 67), (140, 138, 132), (201, 197, 186)
SAND_WHITE = (226, 223, 214)
SICK = (157, 163, 106)
GLASS_EDGE, GLASS_BODY = (220, 232, 238), (168, 192, 206)
BRONZE_DEEP, BRONZE, BRONZE_WORN, BRONZE_BRIGHT = (30, 26, 23), (58, 51, 43), (138, 111, 71), (186, 156, 104)
VERDIGRIS, VERDIGRIS_PALE = (94, 127, 112), (132, 166, 148)
EMBER_DEEP, EMBER, EMBER_HOT, EMBER_WHITE = (110, 34, 20), (200, 85, 43), (242, 150, 72), (255, 220, 150)


def mix(a, b, t):
    t = max(0.0, min(1.0, float(t)))
    return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))


def rgba(rgb, alpha=255):
    return tuple(int(round(max(0, min(255, v)))) for v in rgb) + (int(round(max(0, min(255, alpha)))),)


def noise(w, h, cells_x, cells_y, seed, octaves=3, wrap_x=True, wrap_y=False):
    """Smooth noise 0..1, w x h, starting from cells_x x cells_y cells; it wraps across x (and y if asked)."""
    rng = np.random.default_rng(seed)
    out, amp, total = np.zeros((h, w)), 1.0, 0.0
    for _ in range(octaves):
        grid = rng.random((cells_y + 1, cells_x + 1))
        if wrap_x:
            grid[:, -1] = grid[:, 0]
        if wrap_y:
            grid[-1, :] = grid[0, :]
        ys, xs = (np.arange(h) + .5) / h * cells_y, (np.arange(w) + .5) / w * cells_x
        yi, xi = ys.astype(int).clip(0, cells_y - 1), xs.astype(int).clip(0, cells_x - 1)
        fy, fx = ys - yi, xs - xi
        fy, fx = (fy * fy * (3 - 2 * fy))[:, None], (fx * fx * (3 - 2 * fx))[None, :]
        a, b, c, d = grid[yi][:, xi], grid[yi][:, xi + 1], grid[yi + 1][:, xi], grid[yi + 1][:, xi + 1]
        out += amp * ((a * (1 - fx) + b * fx) * (1 - fy) + (c * (1 - fx) + d * fx) * fy)
        total += amp
        amp *= .5
        cells_x, cells_y = min(w, cells_x * 2), min(h, cells_y * 2)
    return out / total


# ---- the frame

def bronze(x, y, wear, green, shade, fields):
    """One spot of corroded bronze: 'wear' 0..1 rubs it bright, 'green' 0..1 lets verdigris grow, 'shade' 0..1 darkens."""
    grain, patches, speckle = fields
    n, g, r = grain[y, x], patches[y, x], speckle[y, x]
    colour = mix(BRONZE_DEEP, BRONZE, .35 + 1.0 * n)
    rubbed = wear * (.35 + .95 * n)
    colour = mix(colour, BRONZE_WORN, rubbed)
    if rubbed > .72:
        colour = mix(colour, BRONZE_BRIGHT, (rubbed - .72) * 2.2)
    grown = max(0.0, (g + green - .95) * 4.5) * (1 - .8 * wear)
    if grown > 0:
        colour = mix(colour, mix(VERDIGRIS, VERDIGRIS_PALE, max(0, n - .5) * 1.6 + (.35 if r > .93 else 0)), min(1, grown) * .85)
    colour = mix(colour, (10, 9, 9), shade)
    return mix(colour, BRONZE_DEEP, .30) if r < .05 else colour


def fields(w, h, seed):
    rng = np.random.default_rng(seed + 900)
    return (noise(w, h, max(2, w // 7), max(2, h // 5), seed, 3), noise(w, h, max(2, w // 14), max(2, h // 7), seed + 1, 3),
            rng.random((h, w)))


def paint_rim(px, zone):
    x0, y0, w, h = zone
    f = fields(w, h, 3)
    # (row it starts at, wear, green, shade), as HourglassShape.DISC_SIDE: the lip, the collar's bead and its hollow, the
    # underside, then for each of the two steps its bevel, its side and its other bevel
    rows = [(0, .3, .2, .2), (2, .95, 0, 0), (3, .30, .28, .05), (5, .1, .5, .35), (6, .05, .44, .40), (9, .12, .50, .25),
            (12, .95, 0, 0), (13, .22, .22, .05), (15, .1, .5, .45), (17, 1.0, 0, 0), (18, .16, .26, .05), (20, .12, .36, .15),
            (21, .95, .05, 0), (22, .5, .1, 0)]
    for y in range(h):
        wear, green, shade = next(r[1:] for r in reversed(rows) if y >= r[0])
        for x in range(w):
            c = bronze(x, y, wear, green, shade, f)
            # small strokes cut round the rim's side, sixty to the turn, worn away for a third of it
            if y in (18, 19) and x % 4 == 1 and not 40 <= x <= 84:
                c = mix(c, (14, 12, 11), .55 if y == 18 else .35)
            px[x0 + x, y0 + y] = rgba(c)


def paint_clock(px, zone):
    x0, y0, w, h = zone
    f = fields(w, h, 11)
    for y in range(h):
        for x in range(w):
            if y < 7:                                           # the raised ring of hours
                c = bronze(x, y, {0: .9, 6: .8}.get(y, .30), .22, 0, f)
            elif y < 8:                                         # the step down to the dial
                c = bronze(x, y, .05, .6, .55, f)
            elif y < 18:                                        # the sunken dial, green where water stood
                c = bronze(x, y, .10, .68 - .035 * (y - 8), .30 - .03 * (y - 8), f)
            elif y < 20:
                c = bronze(x, y, .85 if y == 19 else .3, .2, .1, f)
            else:                                               # the boss, rubbed bright
                c = bronze(x, y, .55, .1, 0, f)
            # twelve hours round the ring, long strokes at the quarters; from the fourth to the eighth they are worn away
            hour = (x + .5) / w * 12
            near, off = int(round(hour)) % 12, (hour - round(hour)) * w / 12
            worn = {4: .5, 5: .85, 6: 1, 7: .8, 8: .35}.get(near, 0)
            wide, last = (1.05, 5) if near % 3 == 0 else (.55, 3)
            if abs(off) < wide and 1 <= y <= last:
                c = mix(c, (12, 11, 10), .85 * (1 - worn))
            elif 0 < off - wide < 1 and 1 <= y <= last:
                c = mix(c, BRONZE_BRIGHT, .45 * (1 - worn))
            # one hand is left on the dial, pointing at the last hour
            if 8 <= y < 19 and abs(x - 117) <= (1 if y > 12 else 0):
                c = mix(BRONZE_WORN, BRONZE_BRIGHT, .7 if x == 117 else 0)
            px[x0 + x, y0 + y] = rgba(c)


def paint_post(px, zone):
    x0, y0, w, h = zone
    f = fields(w, h, 23)
    for y in range(h):
        for x in range(w):
            u = x / (w - 1)                                     # 0 the ridge, 1 the hollow
            wear = 1.0 if u < .10 else .55 if u < .24 else .12
            c = bronze(x, y, wear, .05 + .5 * u, .10 + .55 * max(0, u - .3) / .7, f)
            px[x0 + x, y0 + y] = rgba(c)


def paint_small(px):
    x0, y0, w, h = ZONES['knob']
    f = fields(w, h, 31)
    for y in range(h):
        for x in range(w):
            wear = .95 if y in (4, 12) else .5 if 7 <= y <= 8 else .15
            c = bronze(x, y, wear, .32 if 5 < y < 11 else .5, .4 if y in (0, 1, 14, 15) else .15 if y in (5, 11) else 0, f)
            px[x0 + x, y0 + y] = rgba(c)
    x0, y0, w, h = ZONES['ring']
    f = fields(w, h, 37)
    for y in range(h):
        for x in range(w):
            px[x0 + x, y0 + y] = rgba(bronze(x, y, (.2, 1, .5, .25, .25, .4, 1, .2)[y], .2 if y not in (3, 4) else .42,
                                             .2 if y in (0, 7) else 0, f))
    x0, y0, w, h = ZONES['break']                               # raw metal and green crumbs
    f = fields(w, h, 41)
    for y in range(h):
        for x in range(w):
            px[x0 + x, y0 + y] = rgba(bronze(x, y, .45, .45, 0, f))


# ---- the glass

def paint_panes(px):
    rng = np.random.default_rng(77)
    for k in range(4):
        x0, y0, w, h = ZONES['pane%d' % k]
        dust = noise(w, h, 4, 4, 50 + k, 3, False)
        for y in range(h):
            for x in range(w):
                # near clear: a cold breath of colour, a soft slanting streak or two, more of it toward the edges
                slant = (x * .8 + y * .45 + 9 * k) % 32
                streak = max(0, 1 - abs(slant - 12) / 3.2) * (.6 if k != 1 else .2) + max(0, 1 - abs(slant - 19) / 1.3) * .5
                edge = max(0, 1 - min(x, y, w - 1 - x, h - 1 - y) / 4) ** 1.4
                a = 10 + 14 * edge + 38 * streak + 24 * max(0, dust[y, x] - .62) * 2.0
                colour = mix(GLASS_BODY, GLASS_EDGE, .35 + .5 * streak + .4 * edge)
                px[x0 + x, y0 + y] = rgba(colour, a) if a >= 27 else (0, 0, 0, 0)
    x0, y0, w, h = ZONES['pane_back']
    for y in range(h):
        for x in range(w):
            edge = max(0, 1 - min(x, y, w - 1 - x, h - 1 - y) / 3)
            a = 10 + 20 * edge
            px[x0 + x, y0 + y] = rgba(mix(GLASS_BODY, (120, 146, 164), .4), a) if a >= 27 else (0, 0, 0, 0)
    for k in range(4):                                          # broken: a plate that catches the light in one broad slant
        x0, y0, w, h = ZONES['broken%d' % k]
        for y in range(h):
            for x in range(w):
                slant = x * (.8, -.7, .55, -.9)[k] + y * (.6, .75, .9, .5)[k] + (0, 14, 2, 18)[k]
                glare = max(0, min(1, (slant - 12) / 2.5)) * max(0, min(1, (25 - slant) / 7)) + .6 * max(0, 1 - abs(slant - 29) / 1.4)
                edge = max(0, 1 - min(x, y, w - 1 - x, h - 1 - y) / 5) ** 1.3
                a = 17 + 104 * glare + 62 * edge
                px[x0 + x, y0 + y] = rgba(mix(GLASS_BODY, (246, 251, 253), .15 + .7 * glare + .3 * edge), a) if a >= 27 else (0, 0, 0, 0)
        for _ in range((1, 2, 1, 2)[k]):
            hairline(px, x0, y0, rng.uniform(5, 27), 0, 90 + rng.uniform(-40, 40), rng.uniform(12, 22), rng, 0)


def hairline(px, x0, y0, x, y, degrees, length, rng, depth):
    gone = 0.0
    while gone < length:
        ix, iy = int(x), int(y)
        if not (0 <= ix < 32 and 0 <= iy < 32):
            return
        px[x0 + ix, y0 + iy] = rgba(GLASS_EDGE, 150 * (1 - gone / length) + 45)
        degrees += rng.uniform(-24, 24)
        x += math.cos(math.radians(degrees)) * .8
        y += math.sin(math.radians(degrees)) * .8
        gone += .8
        if depth < 1 and rng.random() < .10:
            hairline(px, x0, y0, x, y, degrees + rng.choice([-48, 48]), (length - gone) * .7, rng, depth + 1)


def paint_edges(px):
    rng = np.random.default_rng(5)
    x0, y0, w, h = ZONES['edge']
    glint = noise(w, 1, 6, 1, 15, 2, False)[0]
    for x in range(w):                                          # it flashes here and is nearly dark there, as a cut edge does
        flash = max(0, min(1, (glint[x] - .30) * 2.4))
        for y in range(h):                                      # v 0 the inner skin, 1 the outer: both lips bright
            lip = abs(y - 3.5) / 3.5
            c = mix((128, 164, 178), (246, 251, 253), .20 + .55 * flash + .25 * lip * flash)
            px[x0 + x, y0 + y] = rgba(c, 105 + 95 * flash + 50 * lip)
    x0, y0, w, h = ZONES['fin']
    for x in range(w):
        for y in range(h):
            v = y / 7
            px[x0 + x, y0 + y] = rgba(mix(GLASS_BODY, GLASS_EDGE, v), 27 + 58 * v ** 1.5)
    for k, (strength, thin) in enumerate(((1.0, 0), (.72, 1), (.44, 1))):
        x0, y0, w, h = ZONES['crack%d' % k]
        for x in range(w):
            fade = .75 + .25 * rng.random()
            for y in range(h):                                  # v 0 on the seam itself, fading into the glass
                a = (255, 190, 84, 30)[y] if not thin else (235, 110, 30, 0)[y]
                px[x0 + x, y0 + y] = rgba(mix((186, 214, 228), (250, 254, 255), 1 - y / 3), a * strength * fade)


def paint_sheen(px):
    x0, y0, w, h = ZONES['sheen']
    for y in range(h):
        for x in range(w):
            # a tall window: soft at both ends, its left edge crisp, with one bar across it
            u, v = (x + .5) / w, (y + .5) / h
            a = min(1, u * 9) * max(0, 1 - u) ** .55 * math.sin(math.pi * min(1, max(0, v))) ** .7
            if .56 < v < .62:
                a *= .25
            px[x0 + x, y0 + y] = rgba((236, 246, 252), 205 * a)
    x0, y0, w, h = ZONES['sheen_small']
    for y in range(h):
        for x in range(w):
            d = math.hypot((x - 7.5) / 8, (y - 7.5) / 8)
            px[x0 + x, y0 + y] = rgba((236, 246, 252), 120 * max(0, 1 - d) ** 1.2)


# ---- the sand

def sand_field(w, h, seed):
    """Grains, 0 (dark) .. 1 (white), wrapping both ways: soft drifts and runnels, then single grains over them."""
    rng = np.random.default_rng(seed)
    drift = noise(w, h, 5, 4, seed, 2, True, True)
    runnel = noise(w, h, 24, 3, seed + 1, 2, True, True)        # drawn out down the slope, the way it runs
    value = .5 + .62 * (drift - .5) + .42 * (runnel - .5) + (rng.random((h, w)) - .5) * .20
    grain = rng.random((h, w))
    value += np.where(grain < .05, -.30, 0) + np.where(grain > .94, .30, 0)
    return np.clip(value, 0, 1)


def sand_colour(v):
    if v < .5:
        return mix(SAND_DARK, SAND, .1 + v * 1.8)
    return mix(SAND, SAND_PALE, (v - .5) * 2.4) if v < .9 else mix(SAND_PALE, SAND_WHITE, (v - .9) * 10)


def shaded_sand(v):
    """The same grey for a side the game's lights leave dark: painted so much paler that it comes out alike."""
    return mix((112, 109, 102), (255, 252, 242), max(0, min(1, .08 + v * 1.12)))


def doubled(px, zone, spot):
    """Paints PERIOD rows with spot(x, y) and the same again under them."""
    x0, y0, w, _ = zone
    for y in range(PERIOD):
        for x in range(w):
            px[x0 + x, y0 + y] = px[x0 + x, y0 + y + PERIOD] = spot(x, y)


def paint_sand(px):
    field = sand_field(128, PERIOD, 101)
    doubled(px, ZONES['sand'], lambda x, y: rgba(sand_colour(field[y, x])))
    side = sand_field(128, PERIOD, 131)
    doubled(px, ZONES['sand_side'], lambda x, y: rgba(shaded_sand(side[y, x])))


def paint_flow(px):
    """The falling thread and the ribbons: streaks along the middle, dust at both sides; 32 rows, twice."""
    rng = np.random.default_rng(9)
    for name, seed, thick in (('stream', 61, 3.2), ('ribbon', 67, 2.4)):
        x0, y0, w, h = ZONES[name]
        flow, streak = noise(w, 32, 4, 4, seed, 3, False, True), noise(w, 32, 8, 2, seed + 1, 2, False, True)
        for y in range(32):
            for x in range(w):
                v = .5 + .8 * (flow[y, x] - .5) + .9 * (streak[y, x] - .5) + .3 * (rng.random() - .5)
                middle = 1 - abs((x + .5) / w * 2 - 1)
                solid = rng.random() < min(1, middle * thick) * (.25 + 1.5 * streak[y, x]) or name == 'stream' and middle > .72
                c = rgba(mix(sand_colour(.12 + .85 * v), (255, 253, 244), .12)) if solid else (0, 0, 0, 0)
                px[x0 + x, y0 + y] = px[x0 + x, y0 + y + 32] = c


def paint_ember(px):
    """Cracks of ember: the borders of a wrapping Voronoi, hottest in the middle, with charred sand along them."""
    w, h = ZONES['ember'][2:]
    rng = np.random.default_rng(19)
    seeds = np.array([(rng.uniform(0, w), rng.uniform(-3, h + 3)) for _ in range(46)])
    crooked = noise(w, h, 24, 8, 71, 2) - .5
    for y in range(h):
        for x in range(w):
            p = np.array([x + .5 + 5 * crooked[y, x], y + .5 + 5 * crooked[y, (x + 40) % w]])
            d = seeds - p
            d[:, 0] = (d[:, 0] + w / 2) % w - w / 2
            d[:, 1] *= 1.2
            far = np.hypot(d[:, 0], d[:, 1])
            first = np.argmin(far)
            apart = d - d[first]                                # how far it is to the border with each neighbour
            size = np.hypot(apart[:, 0], apart[:, 1])
            size[first] = 1
            gap = ((d + d[first]) / 2 * apart).sum(1) / size
            gap[first] = 99
            gap = gap.min()
            for name, hot in (('ember', True), ('ember_low', False)):
                x0, y0, _, _ = ZONES[name]
                if gap < .75:
                    c, a = mix(EMBER_WHITE, EMBER_HOT, gap / .75) if hot else mix(EMBER, EMBER_DEEP, gap), 255 if hot else 225
                elif gap < 1.55:
                    c, a = mix(EMBER, EMBER_DEEP, gap - .75) if hot else EMBER_DEEP, 235 if hot else 120
                elif gap < 2.6 and hot:
                    c, a = mix(EMBER_DEEP, (34, 22, 19), (gap - 1.55) * 1.4), 150 - 90 * (gap - 1.55)
                else:
                    c, a = (0, 0, 0), 0
                px[x0 + x, y0 + y] = rgba(c, a) if a >= 27 else (0, 0, 0, 0)


def relief(size, height, seed):
    """A shape pushing up through the sand, made of grains and lit from above: 'height(u, v)' (u, v -1..1) gives how high
    it stands (below 0: nothing) and how deep its hollows are (0..1, dark)."""
    fine = 6
    n = size * fine
    v, u = np.mgrid[0:n, 0:n] / (n - 1) * 2 - 1
    h, hollow = height(u, v)
    gy, gx = np.gradient(np.maximum(h, 0), 2 / n)
    shade = .60 + .42 * np.tanh(gy * .8) + .10 * np.tanh(gx) - .62 * hollow
    shade = shade.reshape(size, fine, size, fine).mean((1, 3))
    solid = (h > 0).reshape(size, fine, size, fine).mean((1, 3)) > .5
    rng = np.random.default_rng(seed)
    out = {}
    for y in range(size):
        for x in range(size):
            if solid[y, x]:
                spot = np.clip(shade[y, x] + (rng.random() - .5) * .12 - (.12 if rng.random() < .05 else 0), 0, 1)
                out[x, y] = rgba(mix((84, 81, 76), (250, 247, 237), spot))
            elif any(0 <= x + i < size and 0 <= y + j < size and solid[y + j, x + i] for i, j in ((1, 0), (-1, 0), (0, -1))):
                out[x, y] = rgba(mix((84, 81, 76), (250, 247, 237), .22 + .14 * rng.random()))    # the furrow round it
    return out


def bump(u, v, x, y, rx, ry, high):
    return high * np.maximum(0, 1 - ((u - x) / rx) ** 2 - ((v - y) / ry) ** 2)


def face_height(u, v):
    """A gaunt face with its mouth open: brow, cheekbones and nose stand up, eyes and mouth are deep hollows."""
    head = 1 - (np.abs(u) / (.84 - .26 * np.maximum(0, v))) ** 2.4 - np.abs(v / .97) ** 2.8
    h = .42 * np.sqrt(np.maximum(0, head))
    hollow = np.zeros_like(u)
    for side in (-1, 1):
        hollow += bump(u, v, side * .36, -.16, .27, .24, 1.5)
        h = h + bump(u, v, side * .46, .17, .22, .16, .14) + bump(u, v, side * .34, -.46, .34, .12, .10)
    hollow += bump(u, v, 0, .56, .27, .30, 1.6)
    h = h + bump(u, v, 0, .04, .11, .30, .20) - .3 * np.minimum(1, hollow)
    return np.where(head > 0, np.maximum(h, .01), -1), np.minimum(1, hollow)


def hand_height(u, v):
    """An open hand pressed flat against the glass."""
    palm = 1 - np.abs((u - .02) / .46) ** 2.6 - np.abs((v - .42) / .46) ** 2.6
    h = np.where(palm > 0, .30 * np.sqrt(np.maximum(0, palm)), -1)
    for x0, y0, x1, y1, r in ((-.36, .20, -.62, -.52, .15), (-.12, .12, -.20, -.84, .15), (.16, .12, .22, -.80, .15),
                              (.40, .22, .62, -.44, .14), (-.34, .56, -.84, .12, .15)):
        t = np.clip(((u - x0) * (x1 - x0) + (v - y0) * (y1 - y0)) / ((x1 - x0) ** 2 + (y1 - y0) ** 2), 0, 1)
        d = np.hypot(u - x0 - t * (x1 - x0), v - y0 - t * (y1 - y0)) / r
        h = np.maximum(h, np.where(d < 1, .26 * np.sqrt(np.maximum(0, 1 - d * d)), -1))
    return h, .35 * np.clip(1 - palm * 2, 0, 1) * (palm > 0)


def paint_marks(px):
    for name, height in (('face', face_height), ('hand', hand_height)):
        x0, y0, w, h = ZONES[name]
        spots = relief(w, height, 29)
        for y in range(h):
            for x in range(w):
                px[x0 + x, y0 + y] = spots.get((x, y), (0, 0, 0, 0))
    for name, inner, outer in (('glint', (214, 222, 160), SICK), ('spark', EMBER_WHITE, EMBER)):
        x0, y0, w, h = ZONES[name]
        for y in range(h):
            for x in range(w):
                d = math.hypot(x - 3.5, y - 3.5) / 4.2
                star = max(0, 1 - min(abs(x - 3.5), abs(y - 3.5)) / 1.2) * max(0, 1 - d)
                a = 255 * max(max(0, 1 - d * 1.5), star)
                px[x0 + x, y0 + y] = rgba(mix(inner, outer, d), a) if a >= 27 else (0, 0, 0, 0)
    x0, y0, w, h = ZONES['grain']
    for y in range(h):
        for x in range(w):
            inside = math.hypot(x - 3.5, y - 3.5) < 4
            px[x0 + x, y0 + y] = rgba(mix(SAND_PALE, SAND_WHITE, 1 - y / 7) if x + y < 8 else SAND) if inside else (0, 0, 0, 0)
    x0, y0, w, h = ZONES['ash']
    ragged = noise(w, h, 3, 3, 83, 2, False)
    for y in range(h):
        for x in range(w):
            inside = math.hypot(x - 3.5, y - 3.5) < 2.4 + 2.4 * ragged[y, x]
            px[x0 + x, y0 + y] = rgba(mix((58, 56, 54), (152, 149, 143), ragged[y, x])) if inside else (0, 0, 0, 0)


def paint_model():
    img = Image.new('RGBA', (W, H), (0, 0, 0, 0))
    px = img.load()
    paint_clock(px, ZONES['clock'])
    paint_rim(px, ZONES['rim'])
    paint_post(px, ZONES['post'])
    paint_small(px)
    paint_panes(px)
    paint_edges(px)
    paint_sheen(px)
    paint_sand(px)
    paint_flow(px)
    paint_ember(px)
    paint_marks(px)
    return img


# ---- the flat icons

TONES = {
    'h': (192, 162, 108), 'B': (140, 113, 72), 'b': (86, 71, 51), 'd': (58, 49, 41), 'D': (28, 24, 22), 'v': (94, 140, 122),
    'V': (62, 92, 82), 'W': (240, 237, 228), 'S': (206, 202, 191), 's': (166, 162, 153), 'm': (122, 119, 111), 'k': (74, 72, 67),
    'G': (220, 236, 244), 'g': (138, 172, 190), 'X': (250, 254, 255), 'n': (44, 54, 66), 'N': (58, 72, 86),
}
#    0123456789abcdef
SEALED_ICON = (
    '..hhhhhhhhhhhh..',
    '.BbbvbbddbbvbbD.',
    '..DDDDDDDDDDDD..',
    '..b.GNnnnnnN.b..',
    '..B.GWSSSSsg.B..',
    '..b.GSSsssmg.b..',
    '..d..GSssmg..B..',
    '..D...Gsmg...b..',
    '.....BhSsBBbbB..',
    '......GnSg...b..',
    '..D..GnnSng..B..',
    '..B.GNnWSsng.b..',
    '..b.GNSSssmg.B..',
    '..hhhhhhhhhhhh..',
    '.BbbvbbddbbvbbD.',
    '..DDDDDDDDDDDD..',
)
#    0123456789abcdef
UNSEALED_ICON = (
    '..hhhhh.hhhhhh..',
    '.BbbvbbDbbbvbbD.',
    '..DDDDDDDDDDDD..',
    'G.b..........b.g',
    'XGB..WSSSSsk.BGX',
    'gGb..SSSssmk..gG',
    '..d...SssmkgG...',
    '..D....smk.gX...',
    '.....BhSsBBbbB..',
    '.S.....Ss....b..',
    '..D..S.Ss..S.B..',
    'g.B...SWSs...b.G',
    'XGb.SSSSssmk.BGX',
    'G.hhhhhhhhhhhh.g',
    '.BbbvbbddbbvbbD.',
    '..DDDDDDDDDDDD..',
)
# the shards beside the frame: their spots, and when each catches the light
SHARDS_2D = ((((0, 3), (0, 4), (1, 4), (0, 5), (1, 5)), 0), (((15, 3), (14, 4), (15, 4), (14, 5), (15, 5)), 2.2),
             (((11, 6), (12, 6), (11, 7), (12, 7)), 4), (((0, 11), (0, 12), (1, 12), (0, 13)), 5.1), (((15, 11), (14, 12), (15, 12), (15, 13)), 1.1))


def icon_frame(kind, frame):
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    px = img.load()
    turn = 2 * math.pi * frame / FRAMES
    for y, row in enumerate(SEALED_ICON if kind == 'sealed' else UNSEALED_ICON):
        for x, tone in enumerate(row):
            if tone != '.':
                px[x, y] = rgba(TONES[tone])
    if kind == 'sealed':                                        # its crack, breathing
        glow = .5 + .5 * math.sin(turn)
        for x, y, strength in ((10, 3, 1), (9, 4, 1), (10, 5, 1), (9, 6, .7), (9, 10, .5), (10, 11, .6)):
            px[x, y] = rgba(mix(px[x, y][:3], TONES['X'], strength * (.45 + .55 * glow)))
    else:
        for spots, start in SHARDS_2D:
            shine = .5 + .5 * math.sin(turn + start)
            for x, y in spots:
                px[x, y] = rgba(mix(px[x, y][:3], TONES['X'], .7 * shine))
    for y in range(9, 11) if kind != 'burning' else ():         # the thread: pale and dark grains going down it
        px[8, y] = rgba(TONES['WSm'[(y - frame // 2) % 3]])
    if kind != 'burning':                                       # a sick glint wakes in the sand and goes out
        for x, y, at in ((6, 5, 4), (7, 12, 12), (8, 4, 19)):
            wake = max(0, 1 - abs((frame - at + 12) % 24 - 12) / 3)
            px[x, y] = rgba(mix(px[x, y][:3], (178, 192, 104), .9 * wake))
    else:                                                       # nothing is left above, and the heap burns in its cracks
        for y in range(4, 8):
            for x in range(5, 11):
                px[x, y] = (0, 0, 0, 0)
        px[11, 4] = px[11, 5] = (0, 0, 0, 0)
        for x, y in ((7, 10), (8, 10), (5, 11), (6, 11), (7, 11), (8, 11), (9, 11), (10, 11)):
            px[x, y] = rgba(TONES['s' if x < 8 else 'm'])
        for x, y, start in ((7, 10, .6), (6, 11, 0), (5, 12, 1), (8, 11, 2.4), (7, 12, 4), (10, 11, 3.1), (9, 12, 5), (10, 12, 5.6)):
            heat = .5 + .5 * math.sin(turn + start)
            px[x, y] = rgba(mix(EMBER, EMBER_WHITE, heat ** 1.4) if (x + y) % 2 == 1 else mix(EMBER, EMBER_HOT, heat))
    return img


FRAMES, FRAME_TIME = 24, 3


def strip(kind):
    out = Image.new('RGBA', (16, 16 * FRAMES), (0, 0, 0, 0))
    for i in range(FRAMES):
        out.paste(icon_frame(kind, i), (0, 16 * i))
    return out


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


# ---- the 3D item model: boxes, for the ground, item frames and mobs

ITEM = 128
ITEM_ZONES = {name: tuple(2 * v for v in zone) for name, zone in {
    'side': (0, 0, 32, 8), 'post': (32, 0, 8, 32), 'dial': (0, 8, 16, 16), 'under': (16, 8, 16, 16), 'metal': (0, 24, 32, 8),
    'sand': (40, 0, 24, 16), 'top': (40, 16, 16, 16), 'thread': (56, 16, 4, 16),
    'glass': (0, 32, 24, 32), 'shard0': (24, 32, 12, 12), 'shard1': (36, 32, 12, 12), 'shard2': (48, 32, 12, 12), 'shard3': (24, 44, 12, 12),
    'ribbon': (36, 44, 24, 6), 'ember': (36, 50, 24, 14)}.items()}
UP = 1.3                                                        # item model units to a pixel of HourglassShape's


def bulb(height):
    """HourglassGlass.radius, near enough for boxes."""
    return float(np.interp(abs(height), (0, .35, .80, 1.35, 2.00, 2.65, 3.20, 3.65, 3.95, 4.15),
                           (.36, .42, .76, 1.26, 1.78, 2.12, 2.22, 2.10, 1.86, 1.62)))


def paint_item():
    img = Image.new('RGBA', (ITEM, ITEM), (0, 0, 0, 0))
    px = img.load()
    model = paint_model()
    big = model.load()

    def copy(name, source, u0=0.0, u1=1.0, v0=0.0, v1=1.0):
        x0, y0, w, h = ITEM_ZONES[name]
        sx, sy, sw, sh = ZONES[source]
        for y in range(h):
            for x in range(w):
                px[x0 + x, y0 + y] = big[int(sx + sw * (u0 + (u1 - u0) * (x + .5) / w)), int(sy + sh * (v0 + (v1 - v0) * (y + .5) / h))]
    copy('side', 'rim', u1=.66, v0=.5)
    copy('metal', 'knob')
    copy('post', 'post', v1=.9)
    copy('sand', 'sand_side', u1=.375, v1=.25)
    for name, dark in (('dial', 0), ('under', .35)):            # the clock face, unrolled from its strip
        x0, y0, w, h = ITEM_ZONES[name]
        for y in range(h):
            for x in range(w):
                out, turn = around(x, y, w, h)
                if out <= 1.02:
                    c = big[int(turn * 127.9), min(23, int((1 - min(1, out)) * 23.9))]
                    px[x0 + x, y0 + y] = rgba(mix(c[:3], (10, 9, 9), dark))
    x0, y0, w, h = ITEM_ZONES['top']
    for y in range(h):
        for x in range(w):
            out, _ = around(x, y, w, h)
            if out <= 1.02:
                c = big[ZONES['sand'][0] + 20 + x, ZONES['sand'][1] + 10 + y]
                px[x0 + x, y0 + y] = rgba(mix(c[:3], (60, 58, 54), .45 * max(0, 1 - out * 1.9)))
    rng = np.random.default_rng(3)
    x0, y0, w, h = ITEM_ZONES['thread']
    for y in range(h):
        for x in range(w):
            if rng.random() < 1.7 - abs(x - w / 2 + .5) * .5:
                px[x0 + x, y0 + y] = rgba(sand_colour(.5 + .5 * rng.random()))

    # the glass as a flat cut through the bulbs: four of these crossed make its outline from every side
    x0, y0, w, h = ITEM_ZONES['glass']
    for y in range(h):
        height = (y + .5 - h / 2) / (h / 2) * 4.15
        for x in range(w):
            inside = bulb(height) - abs(x + .5 - w / 2) / (w / 2) * 2.4
            if inside < -.04 or abs(height) < .25:
                continue
            a = 230 if inside < .06 else 140 if inside < .16 else 70 if inside < .26 else 0
            if a:
                px[x0 + x, y0 + y] = rgba(mix(GLASS_BODY, GLASS_EDGE, .95 if a > 200 else .4), a)
    glass = ImageDraw.Draw(img)
    for line in (((42, 8), (34, 13), (28, 11), (24, 17), (27, 24)), ((28, 11), (20, 14), (12, 12)), ((24, 17), (17, 21)),
                 ((14, 46), (19, 51), (18, 56), (24, 60)), ((19, 51), (27, 49))):
        glass.line([(x0 + x, y0 + y) for x, y in line], fill=(246, 251, 253, 235))
    for y in range(6, 18):                                      # the sheen
        for x in range(9 + y // 5, 13 + y // 5):
            px[x0 + x, y0 + y] = rgba((236, 246, 252), 130)
    for y in range(44, 56):
        for x in range(12 - (y - 44) // 4, 15 - (y - 44) // 4):
            px[x0 + x, y0 + y] = rgba((236, 246, 252), 120)

    # shards: a crooked plate each, bright along its edge
    shapes = (((1, 3), (7, 0), (11, 5), (8, 11), (2, 9)), ((0, 1), (9, 2), (11, 8), (4, 11)), ((2, 0), (11, 3), (6, 11), (0, 7)),
              ((0, 4), (6, 0), (11, 2), (9, 10), (3, 8)))
    for k, shape in enumerate(shapes):
        shape = [(2 * x + 1, 2 * y + 1) for x, y in shape]
        x0, y0, w, h = ITEM_ZONES['shard%d' % k]
        for y in range(h):
            for x in range(w):
                near = min(((bx - ax) * (y + .5 - ay) - (by - ay) * (x + .5 - ax)) / math.hypot(bx - ax, by - ay)
                           for (ax, ay), (bx, by) in zip(shape, shape[1:] + shape[:1]))
                if near < -.2:
                    continue
                glare = abs((x + y * (.7, -.6, .4, -.8)[k]) - (14, 4, 15, 3)[k]) < 2.6
                a = 240 if near < 1 else 165 if glare else 74
                px[x0 + x, y0 + y] = rgba(mix(GLASS_BODY, (246, 251, 253), .95 if near < 1 else .8 if glare else .25), a)
    x0, y0, w, h = ITEM_ZONES['ribbon']
    for y in range(h):
        for x in range(w):
            if rng.random() < 1.6 - abs(y - h / 2 + .5) * .24:
                px[x0 + x, y0 + y] = rgba(sand_colour(.35 + .6 * rng.random()))
    x0, y0, w, h = ITEM_ZONES['ember']
    for y in range(h):
        for x in range(w):
            c = big[ZONES['ember'][0] + 6 + x, ZONES['ember'][1] + 2 + y]
            px[x0 + x, y0 + y] = c if c[3] > 200 else (0, 0, 0, 0)
    return img


def around(x, y, w, h):
    """How far a spot of a round zone is from its middle (1 at the rim), and its turn round it (0..1)."""
    dx, dy = (x + .5) / w * 2 - 1, (y + .5) / h * 2 - 1
    return math.hypot(dx, dy) * 1.02, math.atan2(dy, dx) / (2 * math.pi) % 1


def uv(name, u0=0.0, v0=0.0, u1=1.0, v1=1.0):
    x, y, w, h = ITEM_ZONES[name]
    k = 16 / ITEM
    return [round((x + w * a if i % 2 == 0 else y + h * a) * k, 4) for i, a in enumerate((u0, v0, u1, v1))]


class Boxes:
    """Collects the item model's elements."""

    def __init__(self):
        self.elements = []

    def add(self, lo, hi, faces, angle=0.0, axis='y', origin=(8, 8, 8), glows=0):
        assert all(-16 <= a <= b <= 32 for a, b in zip(lo, hi)), (lo, hi)    # the game refuses anything else
        element = {'from': [round(v, 4) for v in lo], 'to': [round(v, 4) for v in hi]}
        if angle:
            element['rotation'] = {'angle': angle, 'axis': axis, 'origin': [round(v, 4) for v in origin]}
        element['faces'] = {side: {'uv': spot, 'texture': '#all'} for side, spot in faces.items()}
        if glows:
            element['light_emission'] = glows
        self.elements.append(element)

    def tube(self, r, y0, y1, name, v0=0.0, v1=1.0, sides=16, glows=0):
        """A round wall from y0 to y1: boxes across the middle at every angle, only their two narrow ends drawn."""
        half = r * math.tan(math.pi / sides)
        for i, angle in enumerate((0, 22.5, 45, -22.5) if sides == 16 else (0, 45)):
            n = 8 if sides == 16 else 4
            a, b = i * 2, i * 2 + 1
            self.add((8 - half, y0, 8 - r), (8 + half, y1, 8 + r), {'north': uv(name, a / n, v0, (a + .5) / n, v1), 'south': uv(name, (a + .5) / n, v0, (a + 1) / n, v1)}, angle, glows=glows)
            self.add((8 - r, y0, 8 - half), (8 + r, y1, 8 + half), {'east': uv(name, b / n, v0, (b + .5) / n, v1), 'west': uv(name, (b + .5) / n, v0, (b + 1) / n, v1)}, angle, glows=glows)

    def cap(self, r, y, name, side):
        """A round lid: one square whose corners are clear in the texture."""
        self.add((8 - r, y, 8 - r), (8 + r, y, 8 + r), {side: uv(name)})

    def plane(self, cx, cy, cz, w, h, name, turn, tip=0, part=(0, 0, 1, 1)):
        """An upright flat piece round (cx, cy, cz) seen from both sides, turned about the vertical or (tip) sideways."""
        lo, hi = (cx - w / 2, cy - h / 2, cz), (cx + w / 2, cy + h / 2, cz)
        self.add(lo, hi, {'north': uv(name, part[2], part[1], part[0], part[3]), 'south': uv(name, *part)}, tip or turn, 'z' if tip else 'y', (cx, cy, cz))


POSTS = ((90, False), (-22.5, False), (202.5, True))            # as HourglassShape's, on the angles a box can be turned to


def frame_boxes(boxes):
    for s in (-1, 1):
        def band(r, a, b, *rows):
            lo, hi = sorted((8 + s * a * UP, 8 + s * b * UP))
            boxes.tube(r * UP, lo, hi, 'side', *rows)
        out, back = ('up', 'down') if s > 0 else ('down', 'up')
        boxes.tube(1.98 * UP, *sorted((8 + s * 3.82 * UP, 8 + s * 4.34 * UP)), 'metal', .1, .6, 8)
        band(3.14, 4.34, 4.70, .0, .45)
        band(3.42, 4.70, 5.16, .45, 1)
        boxes.cap(3.14 * UP * 1.02, 8 + s * 4.34 * UP, 'under', back)
        boxes.cap(3.42 * UP * 1.02, 8 + s * 4.70 * UP, 'under', back)
        boxes.cap(3.42 * UP * 1.02, 8 + s * 5.16 * UP, 'dial', out)
        lo, hi = sorted((8 + s * 5.16 * UP, 8 + s * 5.36 * UP))
        top = uv('metal', .1, .3, .3, .7)
        boxes.add((7.3, lo, 7.3), (8.7, hi, 8.7), {f: top for f in ('north', 'south', 'east', 'west', out)}, 45)
    for angle, broken in POSTS:
        x, z = 8 + 2.74 * UP * math.cos(math.radians(angle)), 8 + 2.74 * UP * math.sin(math.radians(angle))
        y0, y1, n = 8 - 4.34 * UP, 8 + 4.34 * UP, 8
        for i in range(n):                                      # a twist: every box of the post turned a little further
            a, b = y0 + (y1 - y0) * i / n, y0 + (y1 - y0) * (i + 1) / n
            if broken and i in (3, 4):
                continue
            w = .30 if not (broken and i in (2, 5)) else .22
            spots = {f: uv('post', 0, 1 - (i + 1) / n, 1, 1 - i / n) for f in ('north', 'south', 'east', 'west')}
            if broken and i in (2, 5):
                spots['up' if i == 2 else 'down'] = uv('metal', 0, 0, .1, .4)
            boxes.add((x - w, a, z - w), (x + w, b, z + w), spots, (0, 22.5, 45, -22.5)[i % 4], origin=(x, 8, z))
        for y in (y0 + .22, y1 - .22):
            boxes.add((x - .46, y - .24, z - .46), (x + .46, y + .24, z + .46), {f: uv('metal', .3, .2, .5, .7) for f in ('north', 'south', 'east', 'west', 'up', 'down')}, 45, origin=(x, y, z))
        if broken:
            boxes.add((x - .2, 7.6, z - .2), (x + .24, 8.1, z + .2), {f: uv('metal', .6, .2, .7, .7) for f in ('north', 'south', 'east', 'west', 'up', 'down')}, 22.5, 'x', (x, 7.9, z))
        else:
            for turn in (0, 45):
                boxes.add((x - .44, 7.45, z - .44), (x + .44, 8.55, z + .44), {f: uv('metal', .3, 0, .5, 1) for f in ('north', 'south', 'east', 'west', 'up', 'down')}, turn, origin=(x, 8, z))
            # the strut: along +x or +z, then turned to the post
            side = {f: uv('metal', .1, .4, .5, .6) for f in ('north', 'south', 'east', 'west', 'up', 'down')}
            if angle == 90:
                boxes.add((7.86, 7.86, 9), (8.14, 8.14, z), side)
            else:
                boxes.add((9, 7.86, 7.86), (8 + 2.74 * UP, 8.14, 8.14), side, 22.5)
    boxes.tube(.92 * UP, 7.72, 8.28, 'metal', .2, .8, 8)


def sand_boxes(boxes, level, burning=False):
    top = 3.12 * level
    rows = round(top / .5)                                      # none at Midnight
    for i in range(rows):
        a, b = .14 + (top - .14) * i / rows, .14 + (top - .14) * (i + 1) / rows
        r = max(.16, bulb((a + b) / 2) - .28) * UP
        boxes.tube(r, 8 + a * UP, 8 + b * UP, 'sand', .1, .6, 8)
        if i == rows - 1:
            boxes.cap(r * 1.06, 8 + b * UP, 'top', 'up')
    # the heap: rings that grow narrower toward its peak
    left = {.94: 0, .7: .55, 0: 1}[level]
    floor, peak, rows = 3.95, 3.95 - (1.15 + 1.35 * left), 4 + round(2 * left)
    for i in range(rows):
        a, b = floor + (peak - floor) * i / rows, floor + (peak - floor) * (i + 1) / rows
        r = max(.2, min(bulb((a + b) / 2) - .28, ((a + b) / 2 - peak) / .60)) * UP
        lo, hi = 8 - a * UP, 8 - b * UP
        boxes.tube(r, lo, hi, 'sand', .1 + .1 * i, .3 + .1 * i, 8)
        boxes.cap(r * 1.06, hi, 'top', 'up')
        if burning:
            boxes.tube(r + .03, lo, hi, 'ember', i / rows, (i + 1) / rows, 8, 12)
    boxes.add((7.8, 8 - peak * UP - .1, 8), (8.2, 8, 8), {'north': uv('thread'), 'south': uv('thread')})
    boxes.add((8, 8 - peak * UP - .1, 7.8), (8, 8, 8.2), {'east': uv('thread'), 'west': uv('thread')})


def whole_glass(boxes):
    r, h = 2.4 * UP, 4.15 * UP
    for turn in (0, 45):
        boxes.add((8 - r, 8 - h, 8), (8 + r, 8 + h, 8), {'north': uv('glass'), 'south': uv('glass')}, turn)
        boxes.add((8, 8 - h, 8 - r), (8, 8 + h, 8 + r), {'east': uv('glass'), 'west': uv('glass')}, turn)


# height, angle round, how far out, size, which shard, tipped sideways by (0: turned to face out)
SHARDS = ((2.6, -70, 3.3, 2.9, 0, 0), (2.2, 25, 3.6, 2.6, 1, 0), (2.9, 150, 3.5, 3.0, 2, 0), (1.5, 245, 2.4, 2.2, 3, 22.5), (1.4, 80, 2.6, 2.2, 1, -22.5),
          (-2.3, -20, 3.5, 2.9, 2, 0), (-2.7, 200, 3.5, 2.7, 3, 0), (-1.5, 290, 2.6, 2.4, 0, -22.5), (-2.5, 110, 3.3, 2.6, 1, 0), (-1.3, 20, 1.9, 1.8, 2, 22.5))


def broken_glass(boxes):
    for height, angle, out, size, which, tip in SHARDS:
        a = math.radians(angle)
        turn = min((-45, -22.5, 0, 22.5, 45), key=lambda t: abs((90 - angle - t + 90) % 180 - 90))
        boxes.plane(8 + out * UP * math.cos(a), 8 + height * UP, 8 + out * UP * math.sin(a), size, size, 'shard%d' % which, turn, tip)
    steps = 22                                                  # one ribbon of sand, down and round the frame
    for i in range(steps):
        t = i / (steps - 1)
        angle = 200 + 440 * t
        out = 1.6 + 2.2 * math.sin(math.pi * min(1, t * 1.15 + .04)) ** .7
        a = math.radians(angle)
        turn = min((-45, -22.5, 0, 22.5, 45), key=lambda k: abs((90 - angle - k + 90) % 180 - 90))
        high = .30 + .55 * math.sin(math.pi * t)
        boxes.plane(8 + out * UP * math.cos(a), 8 + (2.0 - 5.0 * t) * UP, 8 + out * UP * math.sin(a), 1.35, high, 'ribbon', turn, 0,
                    ((i * 5 % 18) / 24, 0, (i * 5 % 18 + 6) / 24, 1))


def display():
    # a hand holds an item pointing forward, so it is turned back up (75 rather than 90: the arm is raised a little)
    hand = {'rotation': [75, 0, 0], 'translation': [0, 4, 1], 'scale': [.72, .72, .72]}
    view = {'rotation': [0, 20, 0], 'translation': [0, 4.5, 0], 'scale': [.72, .72, .72]}
    return {
        'gui': {'rotation': [18, 200, 0], 'scale': [.92, .92, .92]}, 'ground': {'translation': [0, 3, 0], 'scale': [.55, .55, .55]},
        'fixed': {'rotation': [0, 180, 0], 'scale': [1, 1, 1]}, 'head': {'translation': [0, 13, 0], 'scale': [.9, .9, .9]},
        'thirdperson_righthand': hand, 'thirdperson_lefthand': hand, 'firstperson_righthand': view, 'firstperson_lefthand': view,
    }


CREDIT = 'Generated by tools/model_gen/last_hourglass/hourglass.py'


def item_model(level, broken, burning=False):
    boxes = Boxes()
    frame_boxes(boxes)
    sand_boxes(boxes, level, burning)
    (broken_glass if broken else whole_glass)(boxes)
    texture = NS + 'item/' + NAME + '_item'
    return {'credit': CREDIT, 'textures': {'all': texture, 'particle': texture}, 'elements': boxes.elements, 'display': display()}


def icon_model(suffix):
    return {'credit': CREDIT, 'parent': 'minecraft:item/generated', 'textures': {'layer0': NS + 'item/' + NAME + suffix}}


def items_json():
    def by_flags(prefix):
        """Flag 3 (burning) first, then flag 0 (unsealed), as HourglassLook paints them."""
        def shown(suffix):
            return {'type': 'minecraft:model', 'model': NS + 'item/' + NAME + prefix + suffix}
        return {'type': 'minecraft:condition', 'property': 'minecraft:custom_model_data', 'index': 3, 'on_true': shown('_burning'),
                'on_false': {'type': 'minecraft:condition', 'property': 'minecraft:custom_model_data', 'index': 0,
                             'on_true': shown('_unsealed'), 'on_false': shown('')}}
    return {'model': {'type': 'minecraft:select', 'property': 'minecraft:display_context',
                      'cases': [{'when': ['gui'], 'model': by_flags('_icon')}], 'fallback': by_flags('')}}


def write_json(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, indent=2) + '\n')


def main():
    tex = ASSETS / 'textures/item'
    tex.mkdir(parents=True, exist_ok=True)
    paint_model().save(tex / (NAME + '_model.png'))
    paint_item().save(tex / (NAME + '_item.png'))
    gui = ASSETS / 'textures/gui' / NAME
    gui.mkdir(parents=True, exist_ok=True)
    finer(icon_frame('sealed', 0)).save(gui / 'hourglass.png')
    for kind, suffix in (('sealed', ''), ('unsealed', '_unsealed'), ('burning', '_burning')):
        strip(kind).save(tex / (NAME + suffix + '.png'))
        write_json(tex / (NAME + suffix + '.png.mcmeta'), {'animation': {'frametime': FRAME_TIME, 'interpolate': True}})
        write_json(ASSETS / 'models/item' / (NAME + '_icon' + suffix + '.json'), icon_model(suffix))
    for suffix, model in (('', item_model(.94, False)), ('_unsealed', item_model(.7, True)), ('_burning', item_model(0, True, True))):
        write_json(ASSETS / 'models/item' / (NAME + suffix + '.json'), model)
        print('models/item/' + NAME + suffix + '.json:', len(model['elements']), 'boxes')
    write_json(ASSETS / 'items' / (NAME + '.json'), items_json())
    print('wrote the textures, models and items/' + NAME + '.json')


if __name__ == '__main__':
    main()
