"""Pictures (plates) of the Fool pathway: the 22 cards, eyes and the emblem, seams, fog with lights in it, the colours of the Spirit World, windows, pages.
Loaded by textures.py, whose brushes it uses. @moving(ticks, pieces): it moves by itself in the game."""
import math

import numpy as np
from PIL import Image

import tarot
from kit import ARCANA, AUTHORITIES, BLACK, FOG, PAPER, RED, YELLOW, moving, plate, shining
from textures import LIGHTS, TAU, _cut, _draw, picture, ramp, rgb, soft_noise, tint


def grid(w, h=None):
    """x, y from -1 to 1, the distance from the middle and the turn round it (0..1, 0 = up, on to the right)."""
    h = h or w
    y, x = np.mgrid[0:h, 0:w]
    x, y = (x + .5) / w * 2 - 1, (y + .5) / h * 2 - 1
    return x, y, np.hypot(x, y), (np.arctan2(x, -y) / TAU) % 1


def strip(n, piece):
    """n pictures under each other: piece(t) for t = 0 .. 1 (it comes back to where it began)."""
    parts = [piece(i / n) for i in range(n)]
    out = Image.new('RGBA', (parts[0].width, parts[0].height * n))
    for i, p in enumerate(parts):
        out.paste(p, (0, parts[0].height * i))
    return out


def over(c, colour, k):
    """Colour laid over an array of colours, k = how thick (an array)."""
    return c + (np.array(rgb(colour)[:3]) - c) * np.clip(k, 0, 1)[..., None]


# ------------------------------------------------------------------ the deck

for _id, _, _ in ARCANA:
    def _face(name=_id):
        return tarot.front(name)
    _face.__name__ = 'card_' + _id
    plate(_face)


@plate
def card_back():
    return tarot.back()


# ------------------------------------------------------------------ eyes

def iris(w, colors, pupil=.34, seed=2, spokes=30, rim=.25):
    """A round iris; pupil 0: there is none, only rings that go in and in."""
    x, y, r, a = grid(w)
    n = soft_noise(w, w, 5, seed)
    fibre = .5 + .5 * np.sin(a * TAU * spokes + n * 5 + r * 4)
    t = np.clip(.2 + (r - pupil) / (1 - pupil) * .6 + fibre * .22 * (r > pupil), 0, 1)
    c = ramp(t, *colors).astype(float)
    if pupil:
        c[r < pupil] = rgb('08070A')[:3]
        c = over(c, 'FFFFFF', np.exp(-(((x + .34) ** 2 + (y + .4) ** 2) / .014)))
    else:
        for q in (.16, .34, .52, .7):
            c = over(c, '55585F', np.exp(-((r - q - .02 * np.sin(a * TAU * 3 + q * 9)) / .02) ** 2) * .55)
    c = np.where((r > .93)[..., None], c * rim, c)
    return picture(c, (r < .985).astype(float))


@plate
def iris_gray():
    return iris(48, ('26282E', '5C5F68', FOG, 'F2F3F5', '5C5F68'))


@shining
@plate
def iris_yellow():
    return iris(48, ('4A3608', '9C7A18', 'E0B93C', 'FFF0B0', '8E6F16'), seed=4)


@shining
@plate
def iris_red():
    return iris(48, ('3A060A', '8E141C', 'D8323A', 'FF9A90', '6E0F16'), seed=7)


@shining
@plate
def iris_blank():
    """The eye of the Fool: gray fog, and no pupil in it."""
    return iris(96, ('E6E8EC', 'C9CCD3', FOG, 'F4F5F7', '8E919A'), pupil=0, seed=9, spokes=9)


@plate
def eye_white():
    """The white of a great eye: gray at its corners, a few thin veins."""
    w, h = 96, 60
    x, y, r, a = grid(w, h)
    t = .84 - np.abs(x) ** 2 * .45 + (soft_noise(w, h, 9, 3) - .5) * .16
    c = ramp(np.clip(t, 0, 1), '2A2830', '7C7A82', 'D3D2D4', 'F6F4F0').astype(float)
    n = soft_noise(w, h, 12, 21) + soft_noise(w, h, 4, 22) * .3
    c = over(c, '9C4A46', np.exp(-(np.abs(n - .66) / .02) ** 2) * np.clip(np.abs(x) * 1.4 - .5, 0, .6))
    return picture(c, np.ones((h, w)))


def _almond(d, k, w, h, open_=1.0, dy=0.0, **how):
    cx, cy = w / 2, h / 2 + dy
    up = [((cx - math.cos(t) * w * .47) * k, (cy - math.sin(t) * h * .42 * open_) * k) for t in np.linspace(0, math.pi, 17)]
    low = [((cx + math.cos(t) * w * .47) * k, (cy + math.sin(t) * h * .34) * k) for t in np.linspace(0, math.pi, 17)]
    d.polygon(up + low, **how)
    return up


@shining
@plate
def eye_small():
    """A whole small eye, open: one of the five over a head."""
    def paint(d, k):
        up = _almond(d, k, 48, 32, fill=rgb('F4F2EC'), outline=rgb(BLACK), width=int(2.4 * k))
        d.ellipse([16 * k, 6 * k, 32 * k, 24 * k], fill=rgb('5C4608'))
        d.ellipse([17.4 * k, 7.6 * k, 30.6 * k, 22.4 * k], fill=rgb('E0B93C'))
        d.ellipse([20.6 * k, 10.6 * k, 27.4 * k, 19.4 * k], fill=rgb(BLACK))
        d.ellipse([19.4 * k, 9 * k, 22.4 * k, 12 * k], fill=rgb('FFFFFF'))
        d.line(up, fill=rgb(BLACK), width=int(3 * k), joint='curve')
    return _cut(_draw(48, 32, paint))


@plate
def eye_small_shut():
    """The same, closed: a lid of gray skin and its lashes."""
    def paint(d, k):
        _almond(d, k, 48, 32, fill=rgb('6A6C76'), outline=rgb('2A2B31'), width=int(1.6 * k))
        line = [((24 - math.cos(t) * 22) * k, (15 + math.sin(t) * 10) * k) for t in np.linspace(0, math.pi, 15)]
        d.line(line, fill=rgb(BLACK), width=int(3 * k), joint='curve')
        for i in range(5):
            t = math.pi * (.2 + .15 * i)
            x, y = 24 - math.cos(t) * 22, 15 + math.sin(t) * 10
            d.line([x * k, y * k, (x - math.cos(t) * 4) * k, (y + 4.5) * k], fill=rgb(BLACK), width=int(2 * k))
    return _cut(_draw(48, 32, paint))


@plate
def face_of_paper():
    """The face drawn on a paper figurine: two dots and a line that smiles."""
    def paint(d, k):
        for s in (-1, 1):
            d.ellipse([(16 + s * 5.4 - 1.7) * k, 11 * k, (16 + s * 5.4 + 1.7) * k, 15.4 * k], fill=rgb(BLACK))
            d.ellipse([(16 + s * 8.4 - 2.2) * k, 17.4 * k, (16 + s * 8.4 + 2.2) * k, 20.6 * k], fill=rgb('D8686A'))
        d.arc([9 * k, 10 * k, 23 * k, 24 * k], 25, 155, fill=rgb(RED), width=int(1.8 * k))
    return _cut(_draw(32, 32, paint))


@plate
def smile():
    """The Smile: red lips, all of its teeth."""
    def paint(d, k):
        lip = lambda dy, h, e: [((32 - math.cos(t) * (30 - e)) * k, (9 + dy + math.sin(t) * h) * k) for t in np.linspace(0, math.pi, 25)]
        d.polygon(lip(-3, 20, 0) + lip(-3, 2, 0)[::-1], fill=rgb('6E1018'))
        d.polygon(lip(-1.4, 17, 1.6) + lip(-1, 4, 1.6)[::-1], fill=rgb(RED))
        d.polygon(lip(.4, 12.6, 5) + lip(.2, 5.6, 5)[::-1], fill=rgb('F6F2E6'))
        for i in range(-6, 7):
            t = math.acos(max(-1, min(1, i * 4 / 25)))
            d.line([(32 + i * 4) * k, (9.4 + math.sin(t) * 5.6) * k, (32 + i * 3.8) * k, (9.2 + math.sin(t) * 12.6) * k], fill=rgb('A89E8C'), width=int(.8 * k))
        d.polygon(lip(-1.4, 17, 1.6) + lip(.4, 12.6, 5)[::-1], fill=rgb(RED))
        for s in (-1, 1):
            d.arc([(32 + s * 29 - 5) * k, 1 * k, (32 + s * 29 + 5) * k, 12 * k], 200 if s < 0 else 270, 270 if s < 0 else 340, fill=rgb('6E1018'), width=int(1.6 * k))
    return _cut(_draw(64, 28, paint))


@plate
def clown():
    """The face of a clown, painted white: for the image that laughs."""
    def paint(d, k):
        d.rectangle([0, 0, 48 * k, 48 * k], fill=rgb('EDEAE4'))
        for s in (-1, 1):
            c = 24 + s * 10
            d.polygon([(c * k, 6 * k), ((c + 3.6) * k, 16 * k), (c * k, 27 * k), ((c - 3.6) * k, 16 * k)], fill=rgb(RED))
            d.arc([(c - 5) * k, 11.6 * k, (c + 5) * k, 21 * k], 185, 355, fill=rgb(BLACK), width=int(2.4 * k))
            d.ellipse([(c + s * 5.4 - 3.4) * k, 25 * k, (c + s * 5.4 + 3.4) * k, 31 * k], fill=rgb('DD9A92'))
        d.ellipse([19.4 * k, 20 * k, 28.6 * k, 29 * k], fill=rgb(RED))
        d.ellipse([20.8 * k, 21.4 * k, 23.8 * k, 24.2 * k], fill=rgb('E88A84'))
        d.chord([11 * k, 21 * k, 37 * k, 45 * k], 8, 172, fill=rgb('6E1018'))
        d.chord([13 * k, 24 * k, 35 * k, 41 * k], 12, 168, fill=rgb('FFFFFF'))
        d.line([14 * k, 35.6 * k, 34 * k, 35.6 * k], fill=rgb('8E867C'), width=int(k))
    return _draw(48, 48, paint)


# ------------------------------------------------------------------ the emblem: an eye without a pupil, nine twisted lines

def twisted(q, turn, r0, r1, n=26):
    """Points of the q-th of the nine lines, from near the eye out to its sign. The models (common.twisted) and the picture on the ground share it."""
    out = []
    for i in range(n + 1):
        t = i / n
        a = (q / 9 + turn + .05 * math.sin(t * TAU * 1.15 + q * 2.1) * (1 - .55 * t)) * TAU
        r = r0 + (r1 - r0) * t
        out.append((math.sin(a) * r, math.cos(a) * r))
    return out


@shining
@plate
def emblem_floor():
    """The emblem lying on the ground."""
    w = 192

    def paint(d, k):
        c = w / 2
        for q in range(9):
            pts = [((c + x * c) * k, (c - y * c) * k) for x, y in twisted(q, 0, .34, .84)]
            for i, (a, b) in enumerate(zip(pts, pts[1:])):
                d.line([a, b], fill=rgb('DDBB4A' if i > 16 else FOG), width=int((3.4 - 1.6 * i / len(pts)) * k))
            x, y = twisted(q, 0, .34, .93)[-1]
            d.ellipse([(c + x * c - 4.4) * k, (c - y * c - 4.4) * k, (c + x * c + 4.4) * k, (c - y * c + 4.4) * k], outline=rgb('F0D061'), width=int(1.8 * k))
            d.ellipse([(c + x * c - 1.6) * k, (c - y * c - 1.6) * k, (c + x * c + 1.6) * k, (c - y * c + 1.6) * k], fill=rgb(PAPER))
        for r, col, ww in ((.985, YELLOW, 1.4), (.29, FOG, 1.2)):
            d.ellipse([(c - r * c) * k, (c - r * c) * k, (c + r * c) * k, (c + r * c) * k], outline=rgb(col), width=int(ww * k))
        up = [((c - math.cos(t) * 25) * k, (c - math.sin(t) * 14) * k) for t in np.linspace(0, math.pi, 21)]
        low = [((c + math.cos(t) * 25) * k, (c + math.sin(t) * 14) * k) for t in np.linspace(0, math.pi, 21)]
        d.polygon(up + low, fill=rgb('F1F2F5'))
        d.line(up + low + up[:1], fill=rgb('55585F'), width=int(2.4 * k), joint='curve')
        d.ellipse([(c - 10.4) * k, (c - 10.4) * k, (c + 10.4) * k, (c + 10.4) * k], fill=rgb(FOG), outline=rgb('73767E'), width=int(1.4 * k))
    return _cut(_draw(w, w, paint))


@shining
@plate
def ring_gold():
    """A thin circle of old gold, small marks inside it, for the ground: 1 = the line."""
    w = 160
    _, _, r, a = grid(w)
    line = np.exp(-((r - .95) / .014) ** 2) + np.exp(-((r - .89) / .007) ** 2) * .7
    marks = (np.abs((a * 36) % 1 - .5) < .1) & (r > .895) & (r < .94)
    haze = np.exp(-((r - .92) / .08) ** 2) * .16
    return picture(ramp(np.clip(line + marks, 0, 1), 'A88420', 'E8C54A', 'FFF2C0'), np.clip(line * .95 + marks * .8 + haze, 0, 1) * (r < .995))


@plate
def ring_sewn():
    """A circle that has been sewn: the end of every way tied to its beginning."""
    w = 192

    def paint(d, k):
        c = w / 2
        d.ellipse([3 * k, 3 * k, (w - 3) * k, (w - 3) * k], outline=rgb('5A3E26'), width=int(1.4 * k))
        for i in range(72):
            a = i / 72 * TAU
            q = .06 if i % 2 else -.02
            x0, y0, x1, y1 = c + math.sin(a) * 89, c - math.cos(a) * 89, c + math.sin(a + q) * 95, c - math.cos(a + q) * 95
            d.line([x0 * k, y0 * k, x1 * k, y1 * k], fill=rgb('D8B27C'), width=int(2 * k))
    return _cut(_draw(w, w, paint))


# ------------------------------------------------------------------ glows

def glow(w, *colors, power=1.8, top=.9):
    _, _, r, _ = grid(w)
    t = np.clip(1 - r, 0, 1)
    return picture(ramp(t, *colors), np.clip(t ** power * top, 0, 1))


@shining
@plate
def glow_white():
    return glow(48, 'E6E6EA', 'FAFAFB', 'FFFFFF')


@shining
@plate
def glow_gold():
    return glow(48, 'B8901E', 'F0CF5A', 'FFF6D6')


@shining
@plate
def glow_gray():
    return glow(48, '8E919A', FOG, 'FFFFFF', top=.8)


@shining
@plate
def glow_fire():
    return glow(48, 'C8480E', 'F6A030', 'FFF0B8')


# ------------------------------------------------------------------ fog, history

def _fog(w, h, seed, light=1.0):
    n = soft_noise(w, h, w / 3.5, seed, wrap=True) * .6 + soft_noise(w, h, w / 9, seed + 1, wrap=True) * .3 + soft_noise(w, h, w / 22, seed + 2, wrap=True) * .1
    return np.clip((n - .5) * 1.7 + .5 * light, 0, 1)


def _points(w, h, count, seed):
    """Small points of light: (an array of light, each with its own clock)."""
    rnd = np.random.RandomState(seed)
    y, x = np.mgrid[0:h, 0:w].astype(float)
    spots = [(rnd.rand() * w, rnd.rand() * h, .7 + 1.1 * rnd.rand() ** 3, rnd.rand()) for _ in range(count)]

    def light(t):
        out = np.zeros((h, w))
        for cx, cy, s, p in spots:
            dx = np.minimum(np.abs(x - cx), w - np.abs(x - cx))
            out = np.maximum(out, np.exp(-((dx ** 2 + (y - cy) ** 2) / (s * 1.5) ** 2)) * (.55 + .45 * math.sin((t + p) * TAU)))
        return out
    return light


@moving(4, 6)
def fog_lights():
    """The gray fog of history: it drifts, and small points of light stand in it. Closes round a cylinder."""
    w, h = 96, 64
    light = _points(w, h, 22, 5)

    def piece(t):
        n = (np.roll(_fog(w, h, 11), int(t * w), 1) + np.roll(_fog(w, h, 21), -int(t * w), 1)) / 2
        c = ramp(n, '5A5D66', '8E919A', FOG, 'DADDE2').astype(float)
        c = over(c, 'FFF8E0', light(t) * 1.2)
        return picture(c, np.ones((h, w)))
    return strip(6, piece)


@moving(4, 6)
def fog_side():
    """The side of a bank of fog: thick below, thinning out to its upper edge."""
    w, h = 96, 48
    light = _points(w, h, 9, 8)

    def piece(t):
        n = (np.roll(_fog(w, h, 31), int(t * w), 1) + np.roll(_fog(w, h, 41), -int(t * w), 1)) / 2
        y = (np.mgrid[0:h, 0:w][0] + .5) / h
        l = light(t)
        a = np.clip(y * 1.5 - .5 + (n - .5) * 1.5, 0, .9)
        return picture(over(ramp(n, '6E717A', 'A4A7B0', 'D3D6DC').astype(float), 'FFF8E0', l), np.clip(a + l * .4 * (y > .3), 0, 1))
    return strip(6, piece)


@moving(4, 6)
def fog_floor():
    """Fog lying on the ground, seen from above."""
    w = 96
    light = _points(w, w, 14, 18)

    def piece(t):
        x, y, r, a = grid(w)
        n = (np.roll(_fog(w, w, 51), int(t * w), 1) + np.roll(_fog(w, w, 61), int(t * w), 0)) / 2
        l = light(t)
        al = np.clip((1 - r) * 2.2 + (n - .5) * 1.3, 0, .85) * (r < 1)
        return picture(over(ramp(n, '73767E', 'A4A7B0', 'DADDE2').astype(float), 'FFF8E0', l), np.clip(al + l * .5 * (r < .8), 0, 1))
    return strip(6, piece)


@moving(3, 8)
def way_back():
    """The way into the past: fog that goes round and in, deeper and deeper, light at its end."""
    w = 96

    def piece(t):
        x, y, r, a = grid(w)
        n = soft_noise(w, w, 8, 51)
        arms = .5 + .5 * np.cos((a * 4 + 1.6 * np.log(r + .05) + t) * TAU + n * 1.8)
        c = ramp(np.clip(arms ** 2 * .7 * (.3 + r) + n * .15, 0, 1), '15161B', '55585F', '9A9DA6', 'DADDE2').astype(float)
        c = over(c, 'FFF6DC', np.exp(-(r / .2) ** 2) * (.8 + .2 * math.sin(t * TAU)))
        return picture(c, (r < .98).astype(float))
    return strip(8, piece)


# ------------------------------------------------------------------ destiny and the Spirit World

@shining
@moving(3, 8)
def too_bright():
    """The colours of the Spirit World: too bright, painted over each other, no direction in them."""
    w = 64

    def piece(t):
        x, y, r, a = grid(w)
        n1, n2 = soft_noise(w, w, 15, 3, wrap=True), soft_noise(w, w, 9, 4, wrap=True)
        c = np.zeros((w, w, 3)) + np.array(rgb('F7D22E')[:3])
        for i, (_, h) in enumerate(LIGHTS):
            v = np.sin((x * (1 + i % 3) + y * (2 - i % 2) + n1 * 2.2 + n2 * 1.1 * (1 if i % 2 else -1) + t + i / 7) * TAU)
            c = over(c, h, np.clip((v - .15) * 3.2, 0, .92))
        streak = np.clip((soft_noise(w, w, 2.2, 6, wrap=True) - .62) * 5, 0, 1)
        return picture(over(c, 'FFFFFF', streak * .75), np.ones((w, w)))
    return strip(8, piece)


@shining
@moving(3, 8)
def spirit_way():
    """A gate into it: the same colours running into a white middle. Round."""
    w = 96

    def piece(t):
        x, y, r, a = grid(w)
        n = soft_noise(w, w, 10, 7)
        c = np.zeros((w, w, 3)) + np.array(rgb('4FB9C4')[:3])
        for i, (_, h) in enumerate(LIGHTS):
            v = np.cos((a * 2 + 1.3 * np.log(r + .08) + n * .6 - t + i / 7) * TAU)
            c = over(c, h, np.clip((v - .3) * 3, 0, .95))
        c = over(c, 'FFFFFF', np.exp(-(r / .24) ** 2) + np.clip((r - .86) * 6, 0, .7))
        return picture(c, (r < .985).astype(float))
    return strip(8, piece)


@shining
@moving(2, 8)
def fate_water():
    """The river of fate: threads of old gold that run side by side in dark water. Its length runs along v."""
    w, h = 64, 64

    def piece(t):
        y, x = np.mgrid[0:h, 0:w]
        n = soft_noise(w, h, 13, 5, wrap=True)
        lines = .5 + .5 * np.sin((x / w * 11 + .35 * np.sin((y / h * 2 + t) * TAU) + n * 1.5) * TAU)
        run = .5 + .5 * np.sin((y / h * 2 - t * 2 + soft_noise(w, 3, 3, 9, wrap=True)[1:2] * 3) * TAU)
        k = lines ** 9 * (.35 + .65 * run ** 2)
        c = ramp(np.clip(k + n * .12, 0, 1), '1E1810', '5E4812', 'E0B93C', 'FFF6D6')
        edge = np.clip(np.minimum(x, w - 1 - x) / 9, 0, 1)
        return picture(c, np.clip(.25 + k * 1.2, 0, 1) * edge)
    return strip(8, piece)


@plate
def dream_haze():
    """Round the edge of a dream: gray, uneven, clear in the middle."""
    w, h = 96, 72
    x, y, r, a = grid(w, h)
    n = soft_noise(w, h, 9, 13)
    k = np.clip((r - .62) * 3.2 + (n - .5) * .8, 0, 1)
    return picture(ramp(n, '9A9DA6', 'D3D6DC', 'FFFFFF'), k * np.clip((1.02 - np.maximum(np.abs(x), np.abs(y))) * 12, 0, 1) * .95)


# ------------------------------------------------------------------ paper

def _scribbles(d, k, x0, x1, ys, colour, seed, width=1.0):
    rnd = np.random.RandomState(seed)
    for y in ys:
        x = x0 + rnd.rand() * 2
        while x < x1 - 3:
            long = 2 + rnd.rand() * 6
            pts = [((x + long * i / 5) * k, (y + (rnd.rand() - .5) * 1.7) * k) for i in range(6)]
            d.line(pts, fill=rgb(colour), width=max(1, int(width * k)), joint='curve')
            x += long + 1.6


@plate
def paper_written():
    """A sheet with handwriting on it."""
    def paint(d, k):
        d.rectangle([0, 0, 48 * k, 64 * k], fill=rgb(PAPER))
        _scribbles(d, k, 5, 43, range(8, 58, 5), '3A2F28', 4, .9)
    return _draw(48, 64, paint)


@plate
def paper_printed():
    """A page out of an old newspaper."""
    def paint(d, k):
        d.rectangle([0, 0, 48 * k, 64 * k], fill=rgb('E2D8BF'))
        d.rectangle([4 * k, 3 * k, 44 * k, 8 * k], fill=rgb('3A3330'))
        d.rectangle([4 * k, 9.6 * k, 44 * k, 10.4 * k], fill=rgb('3A3330'))
        d.rectangle([4 * k, 13 * k, 22 * k, 28 * k], fill=rgb('8E8674'))
        d.ellipse([9 * k, 15 * k, 17 * k, 24 * k], fill=rgb('4A443C'))
        for x in (4, 26):
            _scribbles(d, k, x, x + 18, range(14 if x > 9 else 32, 62, 3), '6E6658', x, .9)
    return _draw(48, 64, paint)


@plate
def bill():
    """The bill for a Smile: a column of numbers, a red line, the sum."""
    def paint(d, k):
        d.rectangle([0, 0, 40 * k, 64 * k], fill=rgb('F6F0E0'))
        _scribbles(d, k, 6, 24, (7,), RED, 2, 1.8)
        _scribbles(d, k, 5, 22, range(15, 46, 6), '3A2F28', 3, 1.0)
        _scribbles(d, k, 28, 36, range(15, 46, 6), '3A2F28', 6, 1.4)
        d.line([4 * k, 49 * k, 36 * k, 49 * k], fill=rgb(RED), width=int(1.4 * k))
        d.line([4 * k, 51 * k, 36 * k, 51 * k], fill=rgb(RED), width=int(.8 * k))
        _scribbles(d, k, 23, 36, (57,), RED, 9, 2.2)
    return _draw(40, 64, paint)


@plate
def telegram():
    """The love telegram that nobody wanted to write."""
    def paint(d, k):
        d.rectangle([0, 0, 64 * k, 40 * k], fill=rgb('DDC48A'))
        d.rectangle([2 * k, 2 * k, 62 * k, 38 * k], outline=rgb('8E7038'), width=int(k))
        d.rectangle([5 * k, 5 * k, 40 * k, 9 * k], fill=rgb('5E4620'))
        for y in (15, 21, 27, 33):
            d.rectangle([5 * k, (y - 2) * k, 59 * k, (y + 2) * k], fill=rgb('F2E4BE'))
        _scribbles(d, k, 7, 56, (15, 21, 27), '2A211A', 12, 1.2)
        _scribbles(d, k, 7, 26, (33,), '2A211A', 13, 1.2)
        for dx in (-2.4, 2.4):
            d.ellipse([(52 + dx - 3) * k, 4 * k, (52 + dx + 3) * k, 10 * k], fill=rgb(RED))
        d.polygon([(46.8 * k, 8 * k), (57.2 * k, 8 * k), (52 * k, 14 * k)], fill=rgb(RED))
    return _draw(64, 40, paint)


@plate
def bookmark_eye():
    """The piece of flesh no larger than a bookmark, with an eye on it."""
    def paint(d, k):
        d.rectangle([0, 0, 24 * k, 64 * k], fill=rgb('D9A98A'))
        rnd = np.random.RandomState(3)
        for _ in range(26):
            x, y = rnd.rand() * 24, rnd.rand() * 64
            d.ellipse([(x - 2) * k, (y - 1.4) * k, (x + 2) * k, (y + 1.4) * k], fill=rgb('CE9A7C' if rnd.rand() > .5 else 'E4BA9C'))
        d.polygon([(3 * k, 24 * k), (12 * k, 16 * k), (21 * k, 24 * k), (12 * k, 31 * k)], fill=rgb('F6F2EC'), outline=rgb('5A2E24'), width=int(1.6 * k))
        d.ellipse([8 * k, 19 * k, 16 * k, 28 * k], fill=rgb('6A6C76'))
        d.ellipse([10.2 * k, 21.2 * k, 13.8 * k, 25.8 * k], fill=rgb(BLACK))
        d.ellipse([9.2 * k, 20.4 * k, 11.2 * k, 22.4 * k], fill=rgb('FFFFFF'))
        for y in (40, 47, 54):
            d.line([5 * k, y * k, 19 * k, (y + 1) * k], fill=rgb('B97E62'), width=int(1.2 * k))
    return _draw(24, 64, paint)


# ------------------------------------------------------------------ seams

@plate
def stitches():
    """Stitches across a cut, its length along v: thick twine, the cut dark between them."""
    def paint(d, k):
        pts = [((12 + 1.4 * math.sin(y / 64 * TAU * 2)) * k, y * k) for y in range(0, 65, 4)]
        d.line(pts, fill=rgb('120D0C'), width=int(3.4 * k), joint='curve')
        for i in range(8):
            y = 4 + i * 8
            d.line([3.5 * k, (y + 1.6) * k, 20.5 * k, (y - 1.6) * k], fill=rgb('5A3E26'), width=int(3.4 * k))
            d.line([4 * k, (y + 1.2) * k, 20 * k, (y - 2) * k], fill=rgb('D8B27C'), width=int(1.8 * k))
            for x in (3.4, 20.6):
                d.ellipse([(x - 1.4) * k, (y - (x - 12) * .19 - 1.4) * k, (x + 1.4) * k, (y - (x - 12) * .19 + 1.4) * k], fill=rgb('2A1B12'))
    return _cut(_draw(24, 64, paint))


# ------------------------------------------------------------------ worms, tentacles

@moving(4, 6)
def worm_skin():
    """Transparent, with patterns that move and that nobody should look at for long."""
    w, h = 48, 48

    def piece(t):
        y, x = np.mgrid[0:h, 0:w] / w
        a = np.sin((x * 3 + .5 * np.sin((y * 2 + t) * TAU)) * TAU) + np.sin((y * 3 + .5 * np.sin((x * 2 - t) * TAU)) * TAU)
        line = np.exp(-(a / .34) ** 2)
        ring = np.exp(-((np.abs(a) - 1.3) / .16) ** 2) * .7
        k = np.clip(line + ring, 0, 1)
        return picture(ramp(k, 'C3C8D4', '8E93A2', '34363F', BLACK), np.clip(.3 + k * .62, 0, 1))
    return strip(6, piece)


@moving(2, 8)
def vortex():
    """Thousands of worms going round, too many to count one: for the side of a vortex, closed all round."""
    w, h = 96, 64

    def piece(t):
        y, x = np.mgrid[0:h, 0:w].astype(float)
        x, y = x / w, y / h
        n = soft_noise(w, h, 7, 5, wrap=True)
        v = np.sin((x * 9 + y * 4 - t + .3 * np.sin((x * 5 + y * 3 + t) * TAU) + n * .8) * TAU)
        beads = .6 + .4 * np.sin((x * 60 - y * 26) * TAU)
        k = np.clip(v * .5 + .5, 0, 1) ** 1.6
        c = ramp(np.clip(k * beads + (n - .5) * .2, 0, 1), BLACK, '3A3B45', '8E93A2', 'E9ECF2')
        return picture(c, np.clip(.3 + k * .68, 0, 1))
    return strip(8, piece)


@plate
def tentacle():
    """Dark and wet, pale rings on its inner side. u once round it, v along it."""
    w, h = 32, 96

    def paint(d, k):
        for i in range(11):
            y = 4 + i * 8.6
            for x in (11.5, 20.5):
                yy = y + (2.6 if x > 16 else 0)
                d.ellipse([(x - 3.2) * k, (yy - 2.8) * k, (x + 3.2) * k, (yy + 2.8) * k], fill=rgb('5C5868'))
                d.ellipse([(x - 2) * k, (yy - 1.7) * k, (x + 2) * k, (yy + 1.7) * k], fill=rgb('A9A4B4'))
                d.ellipse([(x - 1) * k, (yy - .8) * k, (x + 1) * k, (yy + .9) * k], fill=rgb('17141C'))
    base = soft_noise(w, h, 6, 4, wrap=True)
    x = (np.mgrid[0:h, 0:w][1] + .5) / w
    wet = np.exp(-((x - .12) / .05) ** 2) * .5 + np.exp(-((x - .84) / .04) ** 2) * .35
    img = picture(ramp(np.clip(base * .5 + wet, 0, 1), '09080C', '1A1820', '3B3844', 'A6A4B2'), np.ones((h, w)))
    img.alpha_composite(_draw(w, h, paint))
    return img


# ------------------------------------------------------------------ velvet, mysteries

@moving(5, 6)
def curtain():
    """Black velvet that hangs in folds and moves as if somebody stood behind it."""
    w, h = 64, 64

    def piece(t):
        y, x = np.mgrid[0:h, 0:w].astype(float)
        x, y = x / w, y / h
        fold = .5 + .5 * np.sin((x * 5 + .05 * np.sin((y + t) * TAU) + .03 * np.sin((y * 2 - t) * TAU)) * TAU)
        n = soft_noise(w, h, 3, 6, wrap=True)
        return picture(ramp(np.clip(fold ** 2.6 * .72 + (n - .5) * .13, 0, 1), '040306', '0C0A10', '1C1923', '3E394C'), np.ones((h, w)))
    return strip(6, piece)


@moving(5, 6)
def curtain_red():
    """The red one, of a stage."""
    w, h = 64, 64

    def piece(t):
        y, x = np.mgrid[0:h, 0:w].astype(float)
        x, y = x / w, y / h
        fold = .5 + .5 * np.sin((x * 6 + .04 * np.sin((y + t) * TAU)) * TAU)
        n = soft_noise(w, h, 3, 6, wrap=True)
        return picture(ramp(np.clip(fold ** 1.8 * .85 + (n - .5) * .14, 0, 1), '26040A', '5C0E14', '9A2024', 'D8524E'), np.ones((h, w)))
    return strip(6, piece)


# ------------------------------------------------------------------ holes, ground, sky

@plate
def pit_down():
    """Down a pit: walls of earth and rock, then nothing."""
    w = 96
    x, y, r, a = grid(w)
    q = np.maximum(np.abs(x), np.abs(y))
    n = soft_noise(w, w, 7, 5) * .6 + soft_noise(w, w, 2.4, 6) * .4
    t = np.clip((q - .3) * 1.35 + (n - .5) * .7, 0, 1) * np.clip((q - .22) * 4, 0, 1)
    return picture(ramp(t, '020102', '1A120C', '4A3526', '8E7050'), np.ones((w, w)))


@shining
@moving(4, 6)
def star_skin():
    """The surface of a star: light that boils."""
    w, h = 96, 48

    def piece(t):
        a, b = soft_noise(w, h, 12, 3, wrap=True), soft_noise(w, h, 6, 4, wrap=True)
        n = (np.roll(a, int(t * w), 1) + np.roll(b, -int(t * w), 1)) / 2
        cell = 1 - np.abs(n - .5) * 5
        c = ramp(np.clip(.42 + np.clip(cell, 0, 1) * .5 + (soft_noise(w, h, 2.4, 5, wrap=True) - .5) * .35, 0, 1), 'C85A10', 'F6A82E', 'FFDE7E', 'FFFFFF')
        return picture(c, np.ones((h, w)))
    return strip(6, piece)


@shining
@moving(4, 6)
def star_floor():
    """The ground that took you for a star: it still glows, in cracks."""
    w = 128

    def piece(t):
        x, y, r, a = grid(w)
        n = soft_noise(w, w, 15, 8) + soft_noise(w, w, 5, 9) * .3
        crack = np.exp(-(np.abs(n - .62) / .035) ** 2) + np.exp(-(np.abs(n - .8) / .024) ** 2) * .9 + np.exp(-(np.abs(n - .46) / .02) ** 2) * .7
        beat = .8 + .2 * np.sin((t + soft_noise(w, w, 20, 12) * 2) * TAU)
        k = np.clip(crack * beat * (1.25 - r), 0, 1)
        al = np.clip(k * 1.4 + np.clip(1 - r * 1.15, 0, 1) * .4 * beat, 0, 1) * (r < .98)
        return picture(ramp(k, '8E2A08', 'E8701C', 'FFC648', 'FFFFFF'), al)
    return strip(6, piece)


@moving(3, 6)
def sea_top():
    """Deep water from above, for the sea that is back."""
    w = 64

    def piece(t):
        n, m = soft_noise(w, w, 11, 3, wrap=True), soft_noise(w, w, 6, 4, wrap=True)
        v = n * .6 + m * .4 + .1 * np.sin((n * 2 + t) * TAU)
        line = np.exp(-((v - .52) / .035) ** 2)
        c = over(ramp(np.clip(v, 0, 1), '10242B', '1F4049', '3E6E78').astype(float), 'D6EAEA', line * .75)
        return picture(c, np.full((w, w), .88))
    return strip(6, piece)


@moving(2, 6)
def wave_face():
    """The front of a great wave: water that is drawn up it, foam torn along."""
    w, h = 64, 64

    def piece(t):
        y, x = np.mgrid[0:h, 0:w].astype(float)
        n = np.roll(soft_noise(w, h, 7, 5, wrap=True), -int(t * h), 0)
        s = .5 + .5 * np.sin((x / w * 8 + soft_noise(w, h, 14, 6, wrap=True) * 1.6) * TAU)
        k = np.clip(s ** 3 * .55 + n * .45, 0, 1)
        c = ramp(k, '14262C', '2B525C', '5C929A', 'BFDCDC').astype(float)
        foam = np.clip(1.15 - y / h * 3.2, 0, 1) * (soft_noise(w, h, 3, 7, wrap=True) > .36) + (np.roll(soft_noise(w, h, 4, 8, wrap=True), -int(t * h), 0) > .74) * .8
        return picture(over(c, 'F2F8F7', foam), np.ones((h, w)))
    return strip(6, piece)


@plate
def whale_side():
    """The skin of a whale, u once round it (0 its back): grooves on its belly, old scars, barnacles."""
    w, h = 96, 96
    y, x = np.mgrid[0:h, 0:w].astype(float)
    belly = np.exp(-(((x / w) - .5) / .17) ** 2)
    n = soft_noise(w, h, 13, 4, wrap=True) * .6 + soft_noise(w, h, 4, 5, wrap=True) * .4
    c = ramp(np.clip(n * .7 + .1, 0, 1), '18222A', '2C3B46', '51646F').astype(float)
    pale = ramp(np.clip(n, 0, 1), '8E9A9E', 'C9D1D1', 'EEF2F1')
    c = c + (pale - c) * np.clip(belly * 1.5 - .25, 0, 1)[..., None]
    groove = (np.abs((x / w * 34) % 1 - .5) < .14) * (belly > .35) * (y / h < .62)
    c = over(c, '3E4B53', groove * .8)
    rnd = np.random.RandomState(6)
    for _ in range(26):
        cx, cy, s = rnd.rand() * w, rnd.rand() * h, 1 + rnd.rand() * 1.4
        c = over(c, 'D8DAD4', (np.hypot(x - cx, y - cy) < s).astype(float))
        c = over(c, '5C6468', (np.hypot(x - cx, y - cy) < s * .4).astype(float))
    return picture(c, np.ones((h, w)))


# ------------------------------------------------------------------ rooms, houses, things

def _window(d, k, x, y, w, h, lit, somebody=None, frame='2A2018'):
    d.rectangle([x * k, y * k, (x + w) * k, (y + h) * k], fill=rgb(frame))
    d.rectangle([(x + 1) * k, (y + 1) * k, (x + w - 1) * k, (y + h - 1) * k], fill=rgb(lit))
    if somebody:
        cx = x + w / 2 + somebody[0]
        d.ellipse([(cx - 2) * k, (y + h * .28) * k, (cx + 2) * k, (y + h * .28 + 4.4) * k], fill=rgb('120E10'))
        d.polygon([((cx - 3.6) * k, (y + h - 1) * k), ((cx - 2.6) * k, (y + h * .28 + 5) * k), ((cx + 2.6) * k, (y + h * .28 + 5) * k), ((cx + 3.6) * k, (y + h - 1) * k)], fill=rgb('120E10'))
        for s in (-1, 1):
            d.rectangle([(cx + s * .9 - .4) * k, (y + h * .28 + 1.7) * k, (cx + s * .9 + .4) * k, (y + h * .28 + 2.5) * k], fill=rgb('FFF6D6'))
    d.rectangle([(x + w / 2 - .4) * k, y * k, (x + w / 2 + .4) * k, (y + h) * k], fill=rgb(frame))
    d.rectangle([x * k, (y + h * .42 - .4) * k, (x + w) * k, (y + h * .42 + .4) * k], fill=rgb(frame))


def _bricks(w, h, colors, seed, high=6, wide=12, line='1D1A1C'):
    y, x = np.mgrid[0:h, 0:w]
    row = y // high
    shift = (x + row % 2 * wide // 2)
    tone = np.random.RandomState(seed).rand(64, 64)[row % 64, (shift // wide) % 64]
    c = ramp(np.clip(tone * .6 + soft_noise(w, h, 3, seed + 1) * .4, 0, 1), *colors).astype(float)
    return over(c, line, ((y % high == 0) | (shift % wide == 0)) * .85)


@plate
def house_front():
    """The front of a house: people stand at every window and look at you."""
    w, h = 96, 144
    img = picture(_bricks(w, h, ('3A302C', '5A4A42', '7C685C'), 4), np.ones((h, w)))

    def paint(d, k):
        rnd = np.random.RandomState(5)
        for r in range(5):
            for c in range(4):
                lit = ('F6C868', 'E8B050', 'FFDC96')[rnd.randint(3)]
                _window(d, k, 6 + c * 23, 7 + r * 27, 15, 19, lit, (rnd.rand() * 2 - 1, 0))
                d.rectangle([(4.6 + c * 23) * k, (26 + r * 27) * k, (22.4 + c * 23) * k, (28 + r * 27) * k], fill=rgb('A89A88'))
    img.alpha_composite(_draw(w, h, paint))
    return img


@plate
def house_plain():
    """The front of a small house of the city that somebody wished for: a door, lamps lit, nobody there yet."""
    w, h = 80, 80
    img = picture(_bricks(w, h, ('8E8478', 'B4A898', 'D3C8B8'), 8, 7, 13, '6E645A'), np.ones((h, w)))

    def paint(d, k):
        for x in (7, 55):
            _window(d, k, x, 10, 18, 20, 'F8CE74')
            _window(d, k, x, 46, 18, 20, 'F0BC5C')
        _window(d, k, 31, 10, 18, 20, 'FFDC96')
        d.rectangle([31 * k, 42 * k, 49 * k, 80 * k], fill=rgb('2A1B12'))
        d.rectangle([32.6 * k, 44 * k, 47.4 * k, 80 * k], fill=rgb('6A4426'))
        d.ellipse([43 * k, 61 * k, 45.6 * k, 63.6 * k], fill=rgb('DDB969'))
    img.alpha_composite(_draw(w, h, paint))
    return img


@plate
def roof():
    """Tiles of slate."""
    w, h = 64, 48
    y, x = np.mgrid[0:h, 0:w]
    row = y // 6
    xx = (x + row % 2 * 4) % 8
    tone = np.random.RandomState(3).rand(16, 16)[row % 16, ((x + row % 2 * 4) // 8) % 16]
    c = ramp(np.clip(tone * .7 + .15, 0, 1), '25272E', '3E414A', '5E626C').astype(float)
    return picture(over(c, '14151A', ((y % 6 == 5) | (xx == 0)) * .8), np.ones((h, w)))


@plate
def books():
    """Shelves full of books, their backs to the room."""
    def paint(d, k):
        d.rectangle([0, 0, 96 * k, 96 * k], fill=rgb('17100C'))
        rnd = np.random.RandomState(9)
        cols = ('6E2A26', '2F4A3E', '3A3F66', '8A6A2A', '4A3426', '5E5A52', '7A3C52', 'B09B62', '26222E')
        for r in range(4):
            foot = 22 + r * 24
            x = 2.0
            while x < 92:
                w = 2.6 + rnd.rand() * 4
                h = 12 + rnd.rand() * 7
                col = cols[rnd.randint(len(cols))]
                if rnd.rand() < .08:
                    x += w
                    continue
                d.rectangle([x * k, (foot - h) * k, (x + w) * k, foot * k], fill=rgb(col), outline=rgb(tint(col, -.5)), width=1)
                for q in (.2, .72):
                    d.rectangle([(x + .6) * k, (foot - h * (1 - q) - .5) * k, (x + w - .6) * k, (foot - h * (1 - q) + .4) * k], fill=rgb('DDBB4A' if rnd.rand() > .4 else 'C9C2AE'))
                x += w + .3
            d.rectangle([0, foot * k, 96 * k, (foot + 2.4) * k], fill=rgb('5E4028'))
            d.rectangle([0, foot * k, 96 * k, (foot + .7) * k], fill=rgb('8E6A42'))
    return _draw(96, 96, paint)


@plate
def clock_blank():
    """A clock without hands: twelve marks round nothing."""
    def paint(d, k):
        d.ellipse([1 * k, 1 * k, 63 * k, 63 * k], fill=rgb('5E626C'))
        d.ellipse([4 * k, 4 * k, 60 * k, 60 * k], fill=rgb('E2DFD6'), outline=rgb('8E919A'), width=int(1.5 * k))
        for i in range(60):
            a = i / 60 * TAU
            r0, ww = (20.5, 2.4) if i % 5 == 0 else (24.4, .8)
            d.line([(32 + math.sin(a) * r0) * k, (32 - math.cos(a) * r0) * k, (32 + math.sin(a) * 26) * k, (32 - math.cos(a) * 26) * k], fill=rgb('26232E'), width=int(ww * k))
        d.ellipse([30 * k, 30 * k, 34 * k, 34 * k], fill=rgb('8E919A'))
    return _cut(_draw(64, 64, paint))


def _coin(d, k, inner):
    d.ellipse([1 * k, 1 * k, 47 * k, 47 * k], fill=rgb('6E5616'))
    d.ellipse([2.4 * k, 2.4 * k, 45.6 * k, 45.6 * k], fill=rgb('DDBB4A'))
    d.ellipse([5.6 * k, 5.6 * k, 42.4 * k, 42.4 * k], fill=rgb('B8901E'))
    d.ellipse([6.6 * k, 6.6 * k, 42.4 * k, 42.4 * k], fill=rgb(YELLOW))
    for i in range(36):
        a = i / 36 * TAU
        d.ellipse([(24 + math.sin(a) * 20.2 - .7) * k, (24 + math.cos(a) * 20.2 - .7) * k, (24 + math.sin(a) * 20.2 + .7) * k, (24 + math.cos(a) * 20.2 + .7) * k], fill=rgb('FFF2C0'))
    inner(d, k)


@plate
def coin_heads():
    """Yes: a head with a pointed cap, looking to the left."""
    def head(d, k):
        for o, col in ((.9, '7E6012'), (0, 'F4DC8A')):
            pts = [(17, 36), (18, 31), (15, 29), (15.6, 26), (13.4, 24.6), (15.6, 21), (16, 17), (20, 13), (33, 8), (28, 16), (31, 22), (29, 29), (32, 36)]
            d.polygon([((x + o) * k, (y + o) * k) for x, y in pts], fill=rgb(col))
            d.ellipse([(32 + o) * k, (6 + o) * k, (35.6 + o) * k, (9.6 + o) * k], fill=rgb(col))
        d.ellipse([17.6 * k, 21 * k, 19.4 * k, 22.8 * k], fill=rgb('6E5616'))
        d.line([15.4 * k, 18 * k, 30 * k, 18.6 * k], fill=rgb('A8841E'), width=int(1.3 * k))
    return _cut(_draw(48, 48, lambda d, k: _coin(d, k, head)))


@plate
def coin_tails():
    """No: an anchor."""
    def anchor(d, k):
        for o, col in ((.9, '7E6012'), (0, 'F4DC8A')):
            d.ellipse([(21 + o) * k, (9 + o) * k, (27 + o) * k, (15 + o) * k], outline=rgb(col), width=int(1.8 * k))
            d.line([(24 + o) * k, (15 + o) * k, (24 + o) * k, (37 + o) * k], fill=rgb(col), width=int(2.8 * k))
            d.line([(17 + o) * k, (19 + o) * k, (31 + o) * k, (19 + o) * k], fill=rgb(col), width=int(2.4 * k))
            d.arc([(12 + o) * k, (14 + o) * k, (36 + o) * k, (38 + o) * k], 15, 165, fill=rgb(col), width=int(2.8 * k))
    return _cut(_draw(48, 48, lambda d, k: _coin(d, k, anchor)))


@plate
def piano_keys():
    def paint(d, k):
        d.rectangle([0, 0, 96 * k, 16 * k], fill=rgb('F6F2E6'))
        for i in range(29):
            d.rectangle([(i * 96 / 28 - .25) * k, 0, (i * 96 / 28 + .25) * k, 16 * k], fill=rgb('6E6A62'))
            if i % 7 not in (0, 3) and i < 28:
                d.rectangle([(i * 96 / 28 - 1) * k, 0, (i * 96 / 28 + 1) * k, 9.6 * k], fill=rgb('101013'))
    return _draw(96, 16, paint)


@plate
def hall_window():
    """A tall window of the Tudor empire, its lines bent out of shape."""
    w, h = 48, 96
    x, y, r, a = grid(w, h)
    bend = x + .22 * np.sin(y * 4.2) + .1 * np.sin(y * 11)
    n = soft_noise(w, h, 5, 4)
    cell = np.floor((bend + 1) * 3) * 7 + np.floor((y + .16 * np.sin(x * 6) + 1) * 6)
    tone = np.random.RandomState(4).rand(97)[cell.astype(int) % 97]
    c = ramp(np.clip(tone * .8 + n * .25, 0, 1), '3A1418', '7E4A1C', 'C9A227', 'E2D8BF').astype(float)
    lead = (np.abs(((bend + 1) * 3) % 1 - .5) > .45) | (np.abs(((y + .16 * np.sin(x * 6) + 1) * 6) % 1 - .5) > .45)
    c = over(c, '14100E', lead * .95)
    top = np.where(y < -.5, np.hypot(x, (y + .5) * 2) < .94, np.abs(x) < .94) & (y < .97)
    return picture(c, top.astype(float))


@plate
def door_boards():
    """A plain door: boards, two bands of iron."""
    w, h = 48, 96
    y, x = np.mgrid[0:h, 0:w]
    board = x // 12
    n = soft_noise(w, h, 2.2, 5) * .4 + np.repeat(soft_noise(w, 3, 2, 6)[1:2], h, 0) * .6
    c = ramp(np.clip(n * .8 + np.random.RandomState(2).rand(5)[board] * .25, 0, 1), '231812', '4E3626', '76543A', 'A07C58').astype(float)
    c = over(c, '100B09', (x % 12 == 0) * .9)
    for q in (18, 74):
        band = np.abs(y - q) < 4
        c = np.where(band[..., None], ramp(np.clip(n, 0, 1), '1F1F24', '383840', '6E6E78'), c)
        c = over(c, 'A8A8B2', (band & (np.hypot((x % 12) - 6, y - q) < 1.5)) * .9)
    return picture(c, np.ones((h, w)))


@plate
def door_painted():
    """A door that is only paint on a wall: brush strokes, and it has run a little."""
    w, h = 48, 96
    img = picture(_bricks(w, h, ('6E7179', '8F929A', 'B4B7BE'), 6, 8, 16, '4E5058'), np.ones((h, w)))

    def paint(d, k):
        rnd = np.random.RandomState(4)
        for i in range(15):
            x = 7 + i * 2.4
            d.line([(x + rnd.rand()) * k, (10 + rnd.rand() * 5 + abs(i - 7) * 1.1) * k, (x + rnd.rand()) * k, (88 + rnd.rand() * 6) * k], fill=rgb(('7A4A28', '8E5A32', '6A3E20')[i % 3]), width=int(3.4 * k))
        for i in range(3):
            x = 13 + i * 10.6
            d.line([x * k, 20 * k, x * k, 86 * k], fill=rgb('4A2A14'), width=int(1.2 * k))
        d.ellipse([34 * k, 50 * k, 38.4 * k, 54.4 * k], fill=rgb('E0B93C'))
        for x, y in ((10, 91), (22, 94), (31, 90)):
            d.line([x * k, 86 * k, x * k, y * k], fill=rgb('6A3E20'), width=int(1.8 * k))
    img.alpha_composite(_cut(_draw(w, h, paint)))
    return img


@plate
def face_smudge():
    """Where a face has been wiped away: skin that still shows the stroke of the hand."""
    w = 48
    x, y, r, a = grid(w)
    s = soft_noise(w, w, 3, 5)
    line = .5 + .5 * np.sin((y * 4 + x * .8 + s) * TAU)
    k = np.clip((1 - r) * 2.4, 0, 1)
    return picture(ramp(np.clip(line * .5 + .3, 0, 1), 'C2A890', 'E3CDB6', 'FBF1E6'), k)


@plate
def grass_tuft():
    def paint(d, k):
        rnd = np.random.RandomState(2)
        for i in range(17):
            x = 4 + i * 2.4 + rnd.rand()
            t = x + (rnd.rand() - .5) * 11
            d.polygon([((x - 1.2) * k, 32 * k), ((x + 1.2) * k, 32 * k), (t * k, (2 + 14 * rnd.rand()) * k)], fill=rgb(('3E5228', '5C7434', '86A04E')[i % 3]))
    return _cut(_draw(48, 32, paint))


@plate
def hollow():
    """The eyes of a mask with nobody behind it: an almond of black with a darker rim."""
    def paint(d, k):
        _almond(d, k, 48, 32, fill=rgb('050407'), outline=rgb('2A2028'), width=int(2.4 * k))
    return _cut(_draw(48, 32, paint))
