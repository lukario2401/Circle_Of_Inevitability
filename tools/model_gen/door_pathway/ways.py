"""Pictures of places: what one sees through an open Door (48 x 96), and the nine planets.
A new place is one function under @way that returns a picture; doors.py and space.py hang it behind a Door."""
import math

import numpy as np
from PIL import Image, ImageDraw

from kit import NIGHT, STAR, material, moving, plate, shining
from textures import TAU, _cut, _draw, _over, picture, ramp, rgb, soft_noise, stars, tint

W, H = 48, 96
WAYS = []


def way(fn):
    """A place behind a Door. It is light: one looks into another world, whose own lamps burn."""
    WAYS.append(fn.__name__)
    return plate(shining(fn))


def grade(h, w, *stops):
    """Colours from top to bottom: ('hex', where 0..1), ..."""
    ys, y = [s[1] for s in stops], np.linspace(0, 1, h)
    c = np.stack([np.interp(y, ys, [int(s[0][i:i + 2], 16) for s in stops]) for i in (0, 2, 4)], -1)
    return np.repeat(c[:, None], w, 1)


def ridge(pic, base, rough, color, seed, scale=9, light=None):
    """Hills: everything below a wavy line gets a colour (and a lighter rim)."""
    h, w = pic.shape[:2]
    line = base + (soft_noise(w, 4, scale, seed)[0] - .5) * rough * 2
    y = np.arange(h)[:, None]
    under = y > line[None, :]
    pic[under] = np.array(rgb(color)[:3])
    if light:
        rim = (y > line[None, :]) & (y <= line[None, :] + 1.2)
        pic[rim] = np.array(rgb(light)[:3])
    return line


def rough(pic, k, seed, scale=2):
    n = soft_noise(pic.shape[1], pic.shape[0], scale, seed)[..., None] - .5
    return np.clip(pic * (1 + n * k), 0, 255)


def done(pic):
    return picture(np.clip(pic, 0, 255), np.ones(pic.shape[:2]))


# ------------------------------------------------------------------ the usual ways

@way
def way_light():
    """The other side of a wall: nothing but light, brightest in the middle."""
    y, x = np.mgrid[0:H, 0:W]
    r = np.hypot((x - 23.5) / 24, (y - 50) / 52)
    t = np.clip(1.05 - r * .75 + (soft_noise(W, H, 5, 2) - .5) * .25, 0, 1)
    return picture(ramp(t, '2A3478', '5C6CC8', 'A9B8F0', STAR, 'FFFFFF'), np.ones((H, W)))


@way
def way_spirit():
    """The Spirit World: thick colours laid over each other, shapes that mean nothing yet."""
    y, x = np.mgrid[0:H, 0:W]
    a = soft_noise(W, H, 13, 31) * 3 + y / H * 1.6
    b = soft_noise(W, H, 8, 32) * 2.4 + x / W
    t = .5 + .5 * np.sin(a * TAU)
    pic = ramp(t, '1C1458', '5432A8', 'B45CC8', 'F0A0B4', 'FFE0A8').astype(float) * .62 + ramp(.5 + .5 * np.sin(b * TAU), '0C3A5C', '2C8CA8', '8CE0C8').astype(float) * .42
    line = np.exp(-((t - .5) / .06) ** 2)[..., None]
    return done(pic * (1 - line * .4) + 255 * line * .22)


# ------------------------------------------------------------------ the six Doors of Exile

@way
def way_storm():
    """A storm without ground."""
    y, x = np.mgrid[0:H, 0:W].astype(float)
    dx, dy = (x - 24) / 24, (y - 46) / 40
    r, a = np.hypot(dx, dy), np.arctan2(dy, dx)
    s = .5 + .5 * np.sin(a * 3 + np.log(r + .06) * 9 + soft_noise(W, H, 7, 41) * 3)
    t = s * .55 + soft_noise(W, H, 3, 42) * .25 + .2 * np.clip(r, 0, 1)
    pic = ramp(np.clip(t * np.clip(r * 2.4, .1, 1), 0, 1), '05060E', '1D2440', '46517A', '8A96BC', 'D6DEF4').astype(float)

    def paint(d, k):
        for pts in (((30, 8), (25, 22), (31, 26), (22, 43), (27, 47), (19, 62)), ((25, 22), (17, 30), (19, 36)), ((40, 50), (35, 62), (39, 66), (33, 80))):
            d.line([(px * k, py * k) for px, py in pts], fill=rgb('8E6BFF'), width=int(1.8 * k), joint='curve')
            d.line([(px * k, py * k) for px, py in pts], fill=rgb('F4EEFF'), width=int(.8 * k), joint='curve')
    return _over(pic, _draw(W, H, paint))


@way
def way_ice():
    """A frozen sea."""
    pic = grade(H, W, ('0C1A3C', 0), ('2C5C94', .3), ('9CD0EC', .46), ('E8F8FF', .5), ('5CA0CC', .55), ('1E4F8C', .8), ('0C2450', 1))
    y, x = np.mgrid[0:H, 0:W].astype(float)
    crack = np.abs(np.sin((x * .35 + soft_noise(W, H, 6, 51) * 9 + y * .12))) < .07
    deep = y > 50
    pic[crack & deep] = (232, 248, 255)
    for i, (cx, top, w) in enumerate(((8, 30, 6), (17, 37, 4), (39, 26, 7), (31, 39, 4))):
        half = np.clip((y - top) / 18, 0, 1) * w
        berg = (np.abs(x - cx) < half) & (y > top) & (y < 49)
        pic[berg & (x < cx)] = rgb('E8F8FF')[:3]
        pic[berg & (x >= cx)] = rgb('8CC4E8')[:3]
    return done(rough(pic, .25, 52))


@way
def way_war():
    """A war of another age: banners, spears, a burning sky."""
    pic = grade(H, W, ('1A0808', 0), ('5E1A12', .25), ('C8501C', .5), ('FFC05C', .62), ('4A1C10', .66), ('120808', 1))
    ridge(pic, 58, 5, '2A100C', 61)

    def paint(d, k):
        rnd = np.random.RandomState(6)
        for i in range(17):
            x, y, s = rnd.rand() * 48, 58 + i * 1.8, .7 + i * .045
            c = rgb(('160807', '0C0506')[i % 2])
            d.ellipse([(x - 1.6 * s) * k, (y - 8 * s) * k, (x + 1.6 * s) * k, (y - 5 * s) * k], fill=c)
            d.polygon([((x - 2.6 * s) * k, (y + 6) * k), ((x + 2.6 * s) * k, (y + 6) * k), ((x + 1.8 * s) * k, (y - 5 * s) * k), ((x - 1.8 * s) * k, (y - 5 * s) * k)], fill=c)
            lean = (rnd.rand() - .5) * 7
            d.line([((x + 2 * s) * k, y * k), ((x + 2 * s + lean) * k, (y - 21 * s) * k)], fill=c, width=max(1, int(.7 * k)))
            if i % 4 == 1:
                tx, ty = x + 2 * s + lean, y - 21 * s
                d.polygon([(tx * k, ty * k), ((tx + 8 * s) * k, (ty + 1.5) * k), ((tx + 6 * s) * k, (ty + 4) * k), ((tx + 8 * s) * k, (ty + 7) * k), ((tx - .6) * k, (ty + 7) * k)], fill=rgb('A8323A'))
    return _over(rough(pic, .3, 62), _draw(W, H, paint))


@way
def way_nothing():
    """Nothing, for a very long time."""
    y, x = np.mgrid[0:H, 0:W]
    r = np.hypot((x - 23.5) / 24, (y - 48) / 50)
    return picture(ramp(np.clip(r * .55 + (soft_noise(W, H, 12, 71) - .5) * .2, 0, 1), '000000', '020206', '080A18', '141A3A'), np.ones((H, W)))


@way
def way_meadow():
    """A quiet meadow in the afternoon."""
    pic = grade(H, W, ('6CB4EC', 0), ('B4DCF8', .4), ('F8F0D0', .52), ('F8F0D0', .6))
    for base, r, c, l, s in ((52, 4, '8CB4A0', 'A8CCB4', 81), (58, 5, '6CA05C', '8CC070', 82), (68, 5, '549040', '7CB858', 83), (80, 4, '3C7830', '60A048', 84)):
        ridge(pic, base, r, c, s, 11, l)
    rnd = np.random.RandomState(8)
    for _ in range(80):
        x, y = rnd.randint(0, W), int(62 + rnd.rand() ** .7 * 33)
        pic[y, x] = rgb(('FFFFFF', 'FFD84C', 'F08FC0', 'E05A52')[rnd.randint(4)])[:3]

    def paint(d, k):
        d.ellipse([33 * k, 8 * k, 42 * k, 17 * k], fill=rgb('FFF6C8'))
        for x, y, s in ((10, 14, 1), (30, 26, .8), (4, 34, .6)):
            for q in range(4):
                d.ellipse([(x + q * 3 * s - 3 * s) * k, (y - (1.5 if q in (1, 2) else 0) * s) * k, (x + q * 3 * s + 3 * s) * k, (y + 3.6 * s) * k], fill=rgb('FFFFFF', 220))
        d.rectangle([12.4 * k, 50 * k, 14.2 * k, 64 * k], fill=rgb('5A3C24'))
        for q in range(7):
            a = q / 7 * TAU
            d.ellipse([(13.3 + math.cos(a) * 4 - 4) * k, (46 + math.sin(a) * 3.4 - 4) * k, (13.3 + math.cos(a) * 4 + 4) * k, (46 + math.sin(a) * 3.4 + 4) * k], fill=rgb(('3C7830', '549040')[q % 2]))
    return _over(rough(pic, .12, 85), _draw(W, H, paint))


@way
def way_vault():
    """A treasury: gold up to the shelves."""
    pic = grade(H, W, ('140C06', 0), ('3A2410', .4), ('A8701C', .62), ('FFD85C', .78), ('C08418', 1))

    def paint(d, k):
        for y in (20, 38):
            d.rectangle([0, y * k, W * k, (y + 2) * k], fill=rgb('6E4826'))
            for x in range(4, 46, 9):
                d.polygon([((x - 2.4) * k, y * k), ((x + 2.4) * k, y * k), ((x + 1.6) * k, (y - 4) * k), ((x + 3) * k, (y - 9) * k), ((x - 3) * k, (y - 9) * k), ((x - 1.6) * k, (y - 4) * k)], fill=rgb(('F2C84C', 'C7CCD6', 'E05A52', '4FD1E8')[(x + y) % 4]))
        rnd = np.random.RandomState(9)
        for i in range(210):
            t = rnd.rand()
            x, y = rnd.rand() * W, 58 + t * 38 - 9 * math.sin(rnd.rand() * 3)
            d.ellipse([(x - 2) * k, (y - 1.1) * k, (x + 2) * k, (y + 1.1) * k], fill=rgb(('FFE48A', 'EDBE3E', 'C08A1E')[i % 3]), outline=rgb('7A4E0C'))
        for x, y, c in ((9, 66, '54D08C'), (30, 62, 'E05A6A'), (40, 74, '6CA8F8'), (19, 80, 'F08FC0')):
            d.polygon([(x * k, (y - 3) * k), ((x + 3) * k, y * k), (x * k, (y + 3.4) * k), ((x - 3) * k, y * k)], fill=rgb(c), outline=rgb('FFFFFF'))
    return _over(rough(pic, .2, 91), _draw(W, H, paint))


# ------------------------------------------------------------------ where a Door can lead (Wander)

@way
def way_nether():
    pic = grade(H, W, ('1C0505', 0), ('5E1210', .3), ('B8380C', .56), ('FFB03C', .64), ('F07818', .72), ('C83A08', 1))
    ridge(pic, 44, 7, '3C0E0E', 101, 7, '7A2018')
    pic[66:] = np.array(ramp(soft_noise(W, H, 5, 102)[66:], 'A82C06', 'F07818', 'FFC048', 'FFF0A0'), float)
    y, x = np.mgrid[0:H, 0:W].astype(float)
    for cx, w, l in ((9, 5, 30), (27, 7, 21), (40, 4, 36)):
        pic[(np.abs(x - cx) < w * np.clip(1 - y / l, 0, 1))] = rgb('26080A')[:3]
    for cx, w in ((16, 1.4), (36, 1)):
        fall = (np.abs(x - cx) < w) & (y > 24) & (y < 67)
        pic[fall] = rgb('FFB83C')[:3]
    return done(rough(pic, .3, 103))


@way
def way_end():
    pic = stars(W, H, seed=111, count=30, big=0, wrap=False, base=('050208', '0E0716', '1C1030', '2E1A4C'), colors=('B48CE0', '6A4A90'))
    y, x = np.mgrid[0:H, 0:W].astype(float)
    top = 62 + (soft_noise(W, 4, 8, 112)[0] - .5) * 6
    low = 92 - np.abs(np.arange(W) - 24) * .9 + (soft_noise(W, 4, 4, 113)[0] - .5) * 12
    isle = (y > top[None]) & (y < low[None])
    pic[isle] = np.array(ramp(soft_noise(W, H, 3, 114), 'A8A66E', 'D8D69C', 'F4F2CC'), float)[isle]
    for cx, w, t in ((11, 2.4, 26), (24, 3, 14), (37, 2.2, 32)):
        pil = (np.abs(x - cx) < w) & (y > t) & (y < 66)
        pic[pil] = rgb('1A1026')[:3]
        pic[(np.abs(x - cx) < 1.8) & (np.abs(y - t + 3) < 2.4)] = rgb('F0A0F8')[:3]
    return done(pic)


@way
def way_overworld():
    pic = grade(H, W, ('4C9CE8', 0), ('A8D8F8', .44), ('F0F8FF', .56))
    for base, r, c, l, s, q in ((46, 11, '7C94B4', 'F4F8FF', 121, 5), (60, 6, '3C7850', '60A46C', 122, 8), (74, 4, '5CA03C', '88CC58', 123, 9)):
        ridge(pic, base, r, c, s, q, l)

    def paint(d, k):
        d.polygon([(19 * k, 96 * k), (32 * k, 96 * k), (27 * k, 82 * k), (30 * k, 76 * k), (27 * k, 76 * k), (23 * k, 83 * k)], fill=rgb('4C9CD8'))
        for x, y, s in ((7, 80, 1), (41, 78, .9), (37, 86, 1.3), (12, 90, 1.4)):
            d.rectangle([(x - .7 * s) * k, (y - 3 * s) * k, (x + .7 * s) * k, y * k], fill=rgb('4C3018'))
            for q in range(3):
                d.polygon([((x - (4 - q) * s) * k, (y - (3 + q * 2.6) * s) * k), ((x + (4 - q) * s) * k, (y - (3 + q * 2.6) * s) * k), (x * k, (y - (7.6 + q * 2.6) * s) * k)], fill=rgb(('2A5C38', '34704A', '408858')[q]))
        d.ellipse([34 * k, 6 * k, 42 * k, 14 * k], fill=rgb('FFF4B8'))
    return _over(rough(pic, .1, 124), _draw(W, H, paint))


@way
def way_astral():
    pic = stars(W, H, seed=131, count=170, dust=1.4, big=12, wrap=False, base=('04061C', '141C5C', '3C4CB4', '8C9CF4'))
    y, x = np.mgrid[0:H, 0:W].astype(float)
    for cx, cy, r, c in ((14, 26, 7, 'F0A070'), (37, 60, 4.4, '7CD8E0')):
        q = np.hypot(x - cx, y - cy) / r
        shade = np.clip(1.15 - np.hypot(x - cx + r * .4, y - cy + r * .4) / r * .8, .15, 1.2)
        pic[q < 1] = (np.array(rgb(c)[:3])[None, None] * shade[..., None])[q < 1]
    ring = np.abs(np.hypot((x - 14) / 13, (y - 26 + (x - 14) * .25) / 3.6) - 1) < .13
    pic[ring & ~((np.hypot(x - 14, y - 26) < 7) & (y < 26))] = rgb('FFE7B8')[:3]
    return done(pic)


@way
def way_mirror():
    """The world behind a pane: everything in silver, the wrong way round."""
    y, x = np.mgrid[0:H, 0:W].astype(float)
    t = .45 + .3 * np.sin((x * .9 + y * .55) / 9) * np.exp(-((x + y * .6 - 50) / 34) ** 2) + (soft_noise(W, H, 9, 141) - .5) * .4
    pic = ramp(np.clip(t, 0, 1), '2C3850', '6C7C9C', 'A9BBD6', 'E4EEFC', 'FFFFFF').astype(float)

    def paint(d, k):
        for pts in (((24, 40), (34, 22), (40, 8)), ((24, 40), (12, 26), (4, 20)), ((24, 40), (30, 58), (26, 76), (31, 95)), ((24, 40), (10, 52), (2, 70)), ((30, 58), (44, 64))):
            d.line([(a * k, b * k) for a, b in pts], fill=rgb('FFFFFF'), width=int(.9 * k), joint='curve')
            d.line([((a + .9) * k, (b + .7) * k) for a, b in pts], fill=rgb('2C3850', 170), width=int(.5 * k), joint='curve')
        d.ellipse([20 * k, 46 * k, 28 * k, 55 * k], fill=rgb('1C2438', 130))
        d.polygon([(17 * k, 92 * k), (31 * k, 92 * k), (29 * k, 56 * k), (19 * k, 56 * k)], fill=rgb('1C2438', 130))
    return _over(pic, _draw(W, H, paint))


@way
def way_underworld():
    pic = grade(H, W, ('04080A', 0), ('0C2024', .4), ('1C5054', .56), ('0C2A2C', .62), ('04100F', 1))

    def paint(d, k):
        d.polygon([(20 * k, 54 * k), (28 * k, 54 * k), (40 * k, 96 * k), (8 * k, 96 * k)], fill=rgb('2C8088', 150))
        for i, (x, y, s) in enumerate(((24, 60, .5), (21, 66, .7), (28, 72, .9), (18, 80, 1.2), (31, 90, 1.5))):
            c = rgb('A4F4EC', 150)
            d.ellipse([(x - 1.8 * s) * k, (y - 8 * s) * k, (x + 1.8 * s) * k, (y - 4.4 * s) * k], fill=c)
            d.polygon([((x - 2.6 * s) * k, y * k), ((x + 2.6 * s) * k, y * k), ((x + 1.7 * s) * k, (y - 4.6 * s) * k), ((x - 1.7 * s) * k, (y - 4.6 * s) * k)], fill=c)
        for x, l in ((6, 26), (13, 14), (36, 18), (43, 30)):
            d.polygon([((x - 3) * k, 0), ((x + 3) * k, 0), (x * k, l * k)], fill=rgb('020606'))
        for x, y in ((5, 58), (43, 58), (11, 50), (38, 50)):
            d.ellipse([(x - 1.6) * k, (y - 3) * k, (x + 1.6) * k, (y + 1) * k], fill=rgb('3CC4D8'))
            d.ellipse([(x - .7) * k, (y - 1.6) * k, (x + .7) * k, (y + .6) * k], fill=rgb('F0FFFF'))
    return _over(rough(pic, .4, 151), _draw(W, H, paint))


@way
def way_dream():
    y, x = np.mgrid[0:H, 0:W].astype(float)
    n = soft_noise(W, H, 12, 161)
    pic = ramp(np.clip(y / H * .8 + (n - .5) * .7 + .1, 0, 1), '3C2C78', '8C64C0', 'F08FC0', 'FFC8B8', 'FFF0D0').astype(float)

    def paint(d, k):
        for px, py, s in ((12, 30, 1.6), (34, 48, 1.9), (16, 66, 2.3), (37, 82, 2.6)):
            for q in range(5):
                r = (2.2 if q in (1, 2, 3) else 1.6) * s
                d.ellipse([(px + (q - 2) * 2 * s - r) * k, (py - (abs(q - 2) < 2) * s * .9 - r) * k, (px + (q - 2) * 2 * s + r) * k, (py + r * .8) * k], fill=rgb('FFF4F8', 215))
        d.ellipse([27 * k, 8 * k, 41 * k, 22 * k], fill=rgb('FFF6D8'))
        d.ellipse([31.4 * k, 6 * k, 45 * k, 19.6 * k], fill=rgb('5C4498'))
        for px, py in ((8, 10), (18, 16), (22, 6), (44, 34), (6, 50)):
            d.polygon([(px * k, (py - 2) * k), ((px + .6) * k, (py - .6) * k), ((px + 2) * k, py * k), ((px + .6) * k, (py + .6) * k), (px * k, (py + 2) * k), ((px - .6) * k, (py + .6) * k), ((px - 2) * k, py * k), ((px - .6) * k, (py - .6) * k)], fill=rgb('FFFFFF'))
    return _over(pic, _draw(W, H, paint))


@way
def way_cosmos():
    """Beyond the last star: a red eye of light, and what orbits it."""
    y, x = np.mgrid[0:H, 0:W].astype(float)
    pic = stars(W, H, seed=171, count=60, big=3, wrap=False, base=('020106', '0A0614', '1C0E26', '3A1838'))
    dx, dy = x - 24, (y - 44)
    q = np.hypot(dx / 21, (dy + dx * .3) / 7)
    disk = np.exp(-((q - .75) / .22) ** 2)
    pic += disk[..., None] * np.array([255, 150, 70]) * (.6 + .6 * soft_noise(W, H, 3, 172))[..., None]
    r = np.hypot(dx, dy)
    halo = np.exp(-((r - 9.4) / 1.3) ** 2)
    pic += halo[..., None] * np.array([255, 220, 170])
    pic[(r < 8.4) & ~((dy + dx * .3 > 2.6) & (disk > .5))] = 0
    return done(pic)


@way
def way_higher():
    """A higher dimension: walls that lie open, a room inside a room inside a room."""
    pic = np.zeros((H, W, 3)) + np.array(rgb('0A0E2C')[:3])

    def paint(d, k):
        for i in range(9):
            t = i / 9
            s, a = 1.25 - t * 1.12, t * 1.5
            pts = [(24 + (px * math.cos(a) - py * .5 * math.sin(a)) * 24 * s, 48 + (px * math.sin(a) * 1.4 + py * math.cos(a)) * 46 * s) for px, py in ((-1, -1), (1, -1), (1, 1), (-1, 1))]
            c = ('4FD1E8', '8E6BFF', 'F08FC0', 'D9A441', 'DCE6FF')[i % 5]
            d.polygon([(px * k, py * k) for px, py in pts], fill=rgb(tint(c, -.72 + t * .5)), outline=rgb(c))
            d.line([(px * k, py * k) for px, py in pts + pts[:1]], fill=rgb(c), width=int((1.4 - t) * k))
            if i:
                for p, q in zip(pts, last):
                    d.line([(p[0] * k, p[1] * k), (q[0] * k, q[1] * k)], fill=rgb('DCE6FF', 160), width=int(.5 * k))
            last = pts
        d.ellipse([22 * k, 46 * k, 26 * k, 50 * k], fill=rgb('FFFFFF'))
    return _over(pic, _draw(W, H, paint))


# ------------------------------------------------------------------ the nine planets: 64 x 32, once round

PLANETS = {                                                            # name: (colours dark to light, kind)
    'ember': (('5A1408', 'A83414', 'E87830', 'FFD080'), 'cracks'),
    'sand': (('8A5C28', 'C08C48', 'E4BC78', 'FFECC0'), 'bands'),
    'sea': (('10306C', '2464B0', '54A4DC', 'D0F0FF'), 'lands'),
    'rose': (('6C2450', 'B0487C', 'E48CB4', 'FFD8E8'), 'swirls'),
    'moss': (('1C3C24', '3C7044', '78A860', 'D4E8A0'), 'lands'),
    'ice': (('5C8CB8', '98C4E0', 'D0ECF8', 'FFFFFF'), 'cracks'),
    'violet': (('28145C', '5434A8', '8E6BFF', 'DCCCFF'), 'bands'),
    'gold': (('6C4414', 'B07C2C', 'E8BC58', 'FFF0B8'), 'swirls'),
    'night': (('06081C', NIGHT, '2C3888', '8C9CF0'), 'craters'),
}


def _planet(name, colors, kind, seed):
    def paint():
        w, h = 64, 32
        y, x = np.mgrid[0:h, 0:w].astype(float)
        a, b = soft_noise(w, h, 7, seed, wrap=True), soft_noise(w, h, 2.4, seed + 1, wrap=True)
        if kind == 'bands':
            t = .5 + .5 * np.sin((y / h * 5.5 + (a - .5) * .9) * TAU) * .8 + (b - .5) * .3
        elif kind == 'swirls':
            t = .5 + .45 * np.sin((y / h * 3 + a * 2.6 + np.sin(x / w * TAU * 2) * .2) * TAU) + (b - .5) * .3
        elif kind == 'lands':
            t = np.where(a > .52, .62 + (b - .5) * .7, .18 + (b - .5) * .2)
            t = np.where((y < 3) | (y > h - 4), 1, t)
        elif kind == 'cracks':
            t = .3 + (b - .5) * .5 + np.exp(-(np.abs(a - .5) / .035) ** 2) * .9
        else:
            t = .35 + (a - .5) * .5 + (b - .5) * .3
            rnd = np.random.RandomState(seed)
            for _ in range(16):
                cx, cy, r = rnd.rand() * w, 4 + rnd.rand() * (h - 8), 1.5 + rnd.rand() * 3.4
                q = np.hypot((x - cx + w / 2) % w - w / 2, y - cy) / r
                t += np.where(q < 1, -.22, 0) + np.exp(-((q - 1.1) / .18) ** 2) * .34
        return picture(ramp(np.clip(t, 0, 1), *colors), np.ones((h, w)))
    paint.__name__ = 'planet_' + name
    return plate(paint)


for _i, (_n, (_c, _k)) in enumerate(PLANETS.items()):
    _planet(_n, _c, _k, 200 + _i * 3)
    simple_ = (lambda c: lambda seed: picture(ramp(soft_noise(32, 32, 5, seed), *c[:3]), np.ones((32, 32))))(_c)
    simple_.__name__ = 'pole_' + _n                                    # its two ends
    material(simple_)


@shining
@plate
def planet_ring():
    """The ring round the real one's planet."""
    w = 96
    y, x = np.mgrid[0:w, 0:w] + .5 - w / 2
    r = np.hypot(x, y) / (w / 2)
    t = .55 + .3 * np.sin(r * 60) + .15 * np.sin(r * 143)
    a = np.where((r > .62) & (r < .99) & (np.abs(r - .84) > .018), 255, 0)
    return picture(ramp(np.clip(t, 0, 1), '8E6BFF', 'DCE6FF', 'FFE7B8', 'FFFFFF'), a / 255)


@shining
@moving(5, 4)
def tear_inside():
    """What shows through torn space: violet folds that move."""
    w, h, n, out = 64, 64, 4, []
    a, b = soft_noise(w, h, 9, 181, wrap=True), soft_noise(w, h, 4, 182, wrap=True)
    y, x = np.mgrid[0:h, 0:w].astype(float)
    for i in range(n):
        t = .5 + .5 * np.sin((y / h * 3 + a * 2.2 + i / n) * TAU)
        out.append(ramp(np.clip(t * .75 + b * .3 - .05, 0, 1), '06030F', '1C0E48', '4A2CA0', '8E6BFF', 'E8DCFF'))
    return picture(np.concatenate(out), np.ones((h * n, w)))
