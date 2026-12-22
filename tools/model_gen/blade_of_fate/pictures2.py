"""The plates of keys 5 and 6 (models2.py): dresses, faces, hair, the shroud, the streams at their feet."""
import math

import numpy as np
from PIL import Image

from art import BRIGHT, CUT, LINEN, NIGHT, RIVER, SILVER, STEEL, Ink, blur, edge, flat, glow, metal, picture, ramp, soft_noise, stack
from kit import plate
from pictures import grid

CLOTH_RAMP = ('6F7DA0', 'A9B6CE', 'E2E6ED', 'FFFFFF', 'FFFFFF')


# ------------------------------------------------------------------ the dresses. u: once round, its middle = the front; v: neck to hem

DRESS_W, DRESS_H, NECK, WAIST = 120, 100, 24.6, 17.0


def cloth_light(seed):
    """0..1: how much light lies on it. Long folds fall from the waist and fan out."""
    u, v = grid(DRESS_W, DRESS_H)
    y = NECK * (1 - v)
    k = np.clip((WAIST - y) / WAIST, 0, 1)
    rnd = np.random.RandomState(seed)
    t = np.full(u.shape, .74)
    for i in range(13):                                             # folds: a dark side and a lit side
        at, lean, deep, from_ = i / 13 + rnd.uniform(-.02, .02), rnd.uniform(-.05, .05), rnd.uniform(.5, 1), rnd.uniform(-.1, .35)
        x = (u - at - lean * k + .5) % 1 - .5
        wide = .008 + .02 * k
        on = np.clip((k - from_) * 5, 0, 1)
        t += on * deep * (-.46 * np.exp(-(x / wide) ** 2) + .16 * np.exp(-((x - wide * 1.9) / wide) ** 2))
    front = np.abs(u - .5)
    t -= .16 * np.exp(-((y - 19.4) / .8) ** 2) * (front < .17)      # under the breast
    t -= .12 * np.exp(-((y - 21.4) / 1.7) ** 2) * np.exp(-(front / .022) ** 2)
    for i in range(16):                                             # gathered at the waist
        x = u - (i + .5) / 16
        t -= .2 * np.exp(-(x / .009) ** 2) * np.clip(1 - np.abs(y - WAIST) / (1.6 + rnd.rand() * 1.6), 0, 1)
    t += (soft_noise(DRESS_W, DRESS_H, 9, seed, True) - .5) * .12
    return t - .1 * k ** 3, u, v, y, k


def dress_picture(seed):
    t, u, v, y, k = cloth_light(seed)
    img = np.asarray(picture(ramp(t, *CLOTH_RAMP), np.ones(t.shape)), float).copy()
    for lo, hi, color in ((16.75, 17.3, 'AEBBD0'), (.55, .85, '9FB4D0')):     # a plain silver cord, one silver thread in the hem
        img[(y > lo) & (y < hi), :3] = ramp(np.array([1.0]), color, color)[0]
    return picture(img[..., :3], img[..., 3] / 255), u, v, y, k


@plate
def dress_plain():
    return dress_picture(4)[0]


@plate
def dress_judge():
    return dress_picture(23)[0]


def unravelled(seed):
    """The same dress coming undone: threads with air between them, more and more toward the hem and to one side."""
    img, u, v, y, k = dress_picture(seed)
    a = np.asarray(img, float)
    rnd = np.random.RandomState(seed + 1)
    holds = rnd.rand(1, DRESS_W).repeat(DRESS_H, 0)                 # how long each thread stays with its neighbours
    loose = k * .85 + .16 * np.sin(u * math.tau * 2 + 1) + (soft_noise(DRESS_W, DRESS_H, 14, seed, True) - .5) * .5 + (y > 18) * .1
    thread_ = holds < .4
    alpha = np.where(thread_, .95, np.clip((.52 - loose) * 5, 0, .84))
    color = np.where((thread_ & (loose > .35))[..., None], ramp(holds * 2, 'FFFFFF', 'CFE0F4'), a[..., :3])
    return picture(color, alpha)


@plate
def dress_threads():
    return unravelled(4)


@plate
def dress_judge_threads():
    return unravelled(23)


# ------------------------------------------------------------------ faces. 32 x 40: three panels across, the front one the middle 20

def face_base():
    w, h = 32, 40
    u, v = grid(w, h)
    x, y = (u - .5) * 16, v * 20                                    # 16 x 20 units
    t = .8 - .012 * x ** 2 + (soft_noise(w, h, 7, 2) - .5) * .08
    t -= .2 * np.exp(-((y - 19.4) / 1.6) ** 2)                      # under the chin
    t -= .1 * np.exp(-((np.abs(x) - 5) / 1.4) ** 2) * np.exp(-((y - 12.5) / 2.6) ** 2)      # the cheeks fall in a little
    t += .1 * np.exp(-(x / 1.0) ** 2) * np.exp(-((y - 9.5) / 3) ** 2)                       # the ridge of the nose
    t -= .22 * np.exp(-(x / 1.5) ** 2) * np.exp(-((y - 12.9) / .5) ** 2)                    # under it
    return w, h, x, y, t


def mouth(ink, y=15.2, half=1.9):
    ink.curve([(8 - half, y), (7.2, y - .15), (8, y + .1), (8.8, y - .15), (8 + half, y)], .55)
    return ink


SKIN = ('8D8398', 'C8BDC6', 'EFE5E3', 'FFF9F6')


@plate
def face_weaver():
    """No eyes, nor any place for them: smooth from the brow to the cheek."""
    w, h, x, y, t = face_base()
    t -= .07 * np.exp(-((np.abs(x) - 3.2) / 1.6) ** 2) * np.exp(-((y - 7.6) / 1.5) ** 2)    # only the shallowest shadow
    face = picture(ramp(t, *SKIN), np.ones(t.shape))
    lips = mouth(Ink(w, h, (16, 20))).mask
    low = Ink(w, h, (16, 20)).blob([(6.6, 15.4), (8, 15.3), (9.4, 15.4), (8, 16.5)]).mask
    return stack(face, flat(low, 'B98C98', .55), flat(lips, '7C5566', .9))


@plate
def face_gatherer():
    """Asleep, or listening to water."""
    w, h, x, y, t = face_base()
    face = picture(ramp(t, *SKIN), np.ones(t.shape))
    lids, brows = Ink(w, h, (16, 20)), Ink(w, h, (16, 20))
    for s in (-1, 1):
        lids.curve([(8 + s * 1.7, 8.8), (8 + s * 3.2, 9.7), (8 + s * 4.9, 8.6)], .62)
        brows.curve([(8 + s * 1.7, 6.2), (8 + s * 3.4, 5.5), (8 + s * 5.2, 6.3)], .45)
    shade = Ink(w, h, (16, 20)).oval(4.8, 8.4, 1.7, 1.0).oval(11.2, 8.4, 1.7, 1.0).mask
    low = Ink(w, h, (16, 20)).blob([(6.6, 15.4), (8, 15.3), (9.4, 15.4), (8, 16.5)]).mask
    return stack(face, flat(shade, '9AA6C4', .4), flat(brows.mask, '6F87AC', .7), flat(lids.mask, '2C3E5C', .95), flat(low, 'B98C98', .55),
                 flat(mouth(Ink(w, h, (16, 20))).mask, '7C5566', .9))


# ------------------------------------------------------------------ hair. v: from the crown to the ends

def streaks(w, h, seed, colors, ends, wave=.0, holes=.0):
    u, v = grid(w, h)
    rnd = np.random.RandomState(seed)
    line = rnd.rand(w)
    x = (np.arange(w)[None] + wave * w * np.sin(v * math.tau * 1.3 + u * 3)).astype(int) % w
    t = line[x] * .55 + soft_noise(w, h, 6, seed) * .3
    t += .3 * np.exp(-((v - .16) / .06) ** 2) * (.4 + .6 * rnd.rand(w)[x])         # the ring of light on the crown
    alpha = np.clip((ends + rnd.rand(w)[x] * (1 - ends) - v) * 14, 0, 1)
    if holes:
        alpha = alpha * np.where((rnd.rand(w)[x] < holes) & (v > .3), .35, 1)
    return picture(ramp(t, *colors), alpha)


@plate
def hair_night_long():
    return streaks(56, 96, 5, ('0C0E16', '1C2130', '39425A', '7486A8'), .84)


@plate
def hair_river_long():
    """Hair as far as the shoulders, a river after that: light on moving water, and it ends in mist."""
    w, h = 64, 160
    img = np.asarray(streaks(w, h, 8, ('2F4E72', '5C86B2', '9CC2E4', 'EAF5FF'), .8, .05), float)
    u, v = grid(w, h)
    fine = np.asarray(Image.fromarray((soft_noise(w * 4, h, 9, 3) * 255).astype('uint8')).resize((w, h), Image.NEAREST), float) / 255
    long = soft_noise(w * 6, h, 12, 7)[:, ::6]                      # light runs along it in thin strokes
    glint = (long * .7 + fine * .3 > .66) & (v > .3)
    color = np.where(glint[..., None], 250., img[..., :3])
    fade = np.clip((1 - v) * 4, 0, 1) * np.where(v > .4, .8 + .2 * glint, 1)
    side = np.clip(np.minimum(u, 1 - u) * 9 + (v < .3) * 1.0 + .35, 0, 1)
    return picture(color, img[..., 3] / 255 * fade * side)


# ------------------------------------------------------------------ at their feet, round them

@plate
def streams():
    """Threads of light that run in from every side and wind into one ring (seen from above)."""
    n = 192
    ink, fine = Ink(n, big=4), Ink(n, big=4)
    rnd = np.random.RandomState(6)
    for i in range(22):
        a0, turn_, r0 = math.tau * i / 22 + rnd.uniform(-.1, .1), rnd.uniform(1.0, 2.0), rnd.uniform(6, 7.8)
        pts = []
        for s in range(24):
            q = s / 23
            r = r0 + (2.3 - r0) * q ** .8
            a = a0 + turn_ * q ** 1.4 + .06 * math.sin(q * 9 + i)
            pts.append((8 + r * math.cos(a), 8 + r * math.sin(a)))
        (ink if i % 3 == 0 else fine).line(pts, (lambda q: .05 + .13 * q) if i % 3 == 0 else (lambda q: .03 + .07 * q))
    ink.oval(8, 8, 2.3, width=.12).oval(8, 8, 2.05, width=.06)
    u, v = grid(n)
    far = np.clip((1 - np.hypot(u - .5, v - .5) * 2) * 3.5, 0, 1)
    both = np.maximum(ink.mask, fine.mask * .7) * far
    return stack(glow(both, 2.4, RIVER, .55), flat(both, 'F2F8FF', .95))


@plate
def shroud_cloth():
    """A burial cloth, laid open: a plain weave, a hem, one row of small drops along it."""
    n = 96
    u, v = grid(n)
    t = .8 + (soft_noise(n, n, 10, 5) - .5) * .35 + ((np.indices((n, n)).sum(0) % 2) - .5) * .05
    rim = np.maximum(np.abs(u - .5), np.abs(v - .5)) * 2
    t -= .18 * (rim > .93) + .12 * ((rim > .86) & (rim < .88))
    img = picture(ramp(t, '7F8CAA', 'BAC4D6', 'E8EAEE', 'FFFFFF'), np.ones(t.shape))
    drops = Ink(n)
    for i in range(11):
        at = 1.3 + i * 13.4 / 10
        for x, y in ((at, 1.55), (at, 14.45)):
            drops.dot(x, y, .2)
    return stack(img, flat(drops.mask, '8FA3C4', .9))


@plate
def paper_half():
    """Half of a small person cut out of paper: the fold is its left edge."""
    w, h = 24, 48
    ink = lambda: Ink(w, h, (8, 16))
    body = ink().oval(0, 2.6, 2.1, 2.3).poly([(0, 4.4), (1.2, 4.6), (2.4, 5.6), (7.2, 5.2), (7.6, 6.8), (3.2, 8.2), (2.6, 9.6), (5.4, 15.2), (3.4, 15.8), (0, 11.2)])
    u, v = grid(w, h)
    t = .7 + .25 * u + (soft_noise(w, h, 5, 3) - .5) * .2
    crease = ink().line([(0, 8), (3, 5.4)], .3).line([(0, 11), (3, 9)], .3).mask
    return stack(picture(ramp(t, 'AAB0BE', LINEN, 'FFFFFF'), (body.mask > .4) * 1.0), flat(crease * (body.mask > .4), '7F8CAA', .7))
