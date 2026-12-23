"""The pictures of the Second Law models of keys 4 and 5 and of the Mythical Forms (forms_higher.py, models_higher.py). The shared
materials of textures.py come along by importing it. What moves in the game: MOVES (frames one over the other, ticks each).
"""
import math

import numpy as np

from kit import CELL, art, material, plate
from textures import (BRUISE, BRUISE_DARK, BRUISE_LIGHT, GREEN, GREEN_DARK, GREEN_LIGHT, Ink, blur, flat, glow, grid, metal, mix, noise, picture, ramp, soft_noise,
                      solid, stack)

MOVES = {}
WATER, WATER_LIGHT, WATER_DARK, WATER_DEEP = 'BFD8DC', 'EAF6F6', '7FA5B4', '4C7389'


def moving(ticks):
    """An animated plate: the function returns its frames, square ones over each other (kit.write saves them, build_higher.py says how fast)."""
    def mark(fn):
        MOVES[fn.__name__] = ticks
        return plate(fn)
    return mark


def cells(w, h, n, seed, squash=1.0):
    """Round bodies packed together: how far each pixel is from the nearest one's middle (0..1), to the edge between two, and which one it is. Tiles sideways."""
    rnd = np.random.RandomState(seed)
    p = np.array([rnd.rand(n) * w, rnd.rand(n) * h]).T
    for _ in range(3):                                                 # push them apart a little
        d = p[:, None] - p[None]
        d[..., 0] = (d[..., 0] + w / 2) % w - w / 2
        far = np.hypot(d[..., 0], d[..., 1]) + np.eye(n) * 1e9
        k = far.argmin(1)
        step = d[np.arange(n), k] / far[np.arange(n), k][:, None]
        p += step * 1.1
    y, x = np.mgrid[0:h, 0:w] + .5
    dx = (x[..., None] - p[:, 0] + w / 2) % w - w / 2
    dy = (y[..., None] - p[:, 1]) * squash
    far = np.hypot(dx, dy)
    order = np.sort(far, -1)
    size = math.sqrt(w * h / n)
    return np.clip(order[..., 0] / size, 0, 1), np.clip((order[..., 1] - order[..., 0]) / size, 0, 1), far.argmin(-1)


def ridges(w, h, scale, seed, thin=.05):
    """Thin branching lines, as veins run."""
    a = np.abs(soft_noise(w, h, scale, seed, True) - .5)
    b = np.abs(soft_noise(w, h, scale * .55, seed + 1, True) - .5)
    return np.clip(1 - a / thin, 0, 1) + np.clip(1 - b / (thin * .6), 0, 1) * .5


def streaks(w, h, seed, scale=2.2, long=9):
    """Fine lines that run down. Tiles sideways."""
    n = soft_noise(w, max(4, h // long), scale, seed, True)
    return np.asarray(n[np.minimum(np.arange(h) // long, n.shape[0] - 1)] * .5 + soft_noise(w, h, scale * 1.6, seed + 3, True) * .5)


# ------------------------------------------------------------------ the swollen body

@plate
def swollen_skin():
    """Skin made of countless round bodies pressed together, blue-black, veins under it, a few of them sick with light."""
    w, h = 160, 128
    d, e, who = cells(w, h, 520, 3)
    big = soft_noise(w, h, 26, 5, True)
    tone = np.random.RandomState(9).rand(520)[who]
    t = .16 + (1 - d * 1.5) * .3 + big * .32 + (tone - .5) * .22 - np.clip(.14 - e, 0, .14) * 1.5
    c = ramp(t, '0D1019', BRUISE_DARK, BRUISE, '3D4763', BRUISE_LIGHT, '8E9BB6')
    c = mix(c, art.rgb('4C2F4F'), np.clip(big - .55, 0, 1) * 1.3)                        # purple where it is worst
    c = mix(c, art.rgb('0B0D15'), np.clip(ridges(w, h, 22, 12, .035), 0, 1) * .75)
    sick = (tone > .965) * np.clip(1.25 - d * 2.4, 0, 1)
    c = mix(c, art.rgb(GREEN), sick * .75)
    shine = np.clip(.3 - d, 0, 1) * (tone < .5) * np.clip(big + .1, 0, 1)
    return picture(mix(c, art.rgb('B9C4DC'), shine * .9), np.ones((h, w)))


@plate
def swollen_lump():
    """One swelling: stretched and shining on top, dark where it goes into the skin."""
    w, h = 96, 64
    u, v = grid(w, h)
    d, e, who = cells(w, h, 150, 21)
    n, tone = soft_noise(w, h, 20, 22, True), np.random.RandomState(24).rand(150)[who]
    packed = np.clip(v * 1.7 - .35, 0, 1)                              # pulled smooth on top, still made of round bodies lower down
    t = .66 - v * .58 + (n - .5) * .26 + packed * ((.3 - d) * .42 + (tone - .5) * .16 - np.clip(.13 - e, 0, .13) * 1.6)
    c = ramp(t, '0D1019', BRUISE_DARK, BRUISE, '3D4867', '61709A', '8C9BC0')
    c = mix(c, art.rgb('5A3A5E'), np.clip(n - .56, 0, 1) * 1.8 * (1 - v))                 # purple where it is worst
    c = mix(c, art.rgb('141A30'), np.clip(ridges(w, h, 24, 23, .03), 0, 1) * .6 * np.clip(v * 4 - .2, 0, 1))
    c = mix(c, art.rgb(GREEN), (tone > .95) * packed * np.clip(1.25 - d * 2.4, 0, 1) * .8)
    wet = np.exp(-(((u - .2) / .045) ** 2 + ((v - .22) / .075) ** 2)) + .55 * np.exp(-(((u - .7) / .03) ** 2 + ((v - .27) / .06) ** 2))
    return picture(mix(c, art.rgb('D3DFF2'), np.clip(wet, 0, 1) * .75), np.ones((h, w)))


@plate
def sore_light():
    """The light a sore throws on the skin round it."""
    u, v = grid(32)
    r = np.hypot(u * 2 - 1, v * 2 - 1)
    return picture(np.broadcast_to(art.rgb('AEBB34'), (32, 32, 3)), np.clip(1 - r, 0, 1) ** 1.7 * .75)


@plate
def sore_hot():
    """A sore of the Mythical Form: it glows from inside."""
    w, h = 48, 24
    u, v = grid(w, h)
    n = soft_noise(w, h, 5, 4, True) - .5
    c = ramp(np.clip(v + n * .2, 0, 1), 'FBFBC4', 'E4EA72', 'C6D040', '9DA82E', '66701F', '2F381F', BRUISE_DARK)
    d, _, _ = cells(w, h, 46, 4)                                       # round shadows swim in it
    germs = np.clip(1.15 - d * 3.4, 0, 1) * np.clip((v - .12) * 6, 0, 1) * (v < .62)
    return picture(mix(c, art.rgb('8E9A24'), germs * .6), np.where(v > .84, np.clip((1.06 - v) / .2 + n * .6, 0, 1), 1.0))


@plate
def hand_skin():
    """The Left Hand: swollen blue skin the light goes through, with thick veins in it."""
    w, h = 96, 96
    u, v = grid(w, h)
    n, fine = soft_noise(w, h, 18, 31, True), soft_noise(w, h, 5, 32, True)
    t = .3 + n * .45 + fine * .2 - v * .08
    c = ramp(t, '1E2A4C', '34487A', '5870A6', '8EA3CC', 'C5D3EA')
    vein = np.clip(ridges(w, h, 26, 33, .04), 0, 1)
    c = mix(c, art.rgb('18203F'), vein * .8)
    c = mix(c, art.rgb('6E4A78'), np.clip(n - .62, 0, 1) * 1.6)
    return picture(c, np.clip(.62 + fine * .16 + vein * .25, 0, 1))


@material
def hand_bone(seed):
    """What shows through that skin."""
    return solid(noise(5, seed), '0F1428', '1D2645', '313E68')


@material
def hand_nail(seed):
    return solid(noise(8, seed) * .5 + (1 - V) * .5, '3B3A22', '7D7A3E', 'C2BE7A')


@material
def swollen_nail(seed):
    return solid(noise(8, seed), '14161C', '2E2F2A', '6A6942')


V, U = (np.mgrid[0:CELL, 0:CELL] + .5) / CELL


# ------------------------------------------------------------------ the giant of time

@plate
def wash():
    """A wash of water colour: pools of paler and deeper blue, darker along the edge where each one dried. Half clear."""
    w, h = 160, 160
    n, m = soft_noise(w, h, 34, 41, True), soft_noise(w, h, 15, 42, True)
    grain = np.random.RandomState(3).rand(h, w)
    field = n * .65 + m * .35
    steps = field * 5
    pool, rim = steps - np.floor(steps), np.floor(steps) / 5
    dried = np.exp(-(pool / .09) ** 2) + .4 * np.exp(-((1 - pool) / .1) ** 2)
    c = ramp(rim * .9 + pool * .12 + (grain - .5) * .05, WATER_LIGHT, WATER, '9DBFCB', WATER_DARK, '6F8FB0', '8C93BE')
    c = mix(c, art.rgb(WATER_DEEP), np.clip(dried, 0, 1) * .6)
    return picture(c, np.clip(.40 + rim * .22 + np.clip(dried, 0, 1) * .32, 0, .9))


@plate
def wash_face():
    """The same, with a sleeper's face in a few strokes of the brush: the front is the middle of its left and right edge."""
    w, h = 128, 64
    n = soft_noise(w, h, 20, 51, True)
    c, a = ramp(n, WATER_LIGHT, WATER, '9DBFCB'), .55 + n * .2
    ink, pale = Ink(w, h, units=(w, h), big=4), Ink(w, h, units=(w, h), big=4)
    for s in (-1, 1):
        ink.curve([(64 + s * 5, 26), (64 + s * 10, 28.6), (64 + s * 16, 26)], lambda t: 1.9 - abs(t - .5) * 2)      # closed eyes
        ink.curve([(64 + s * 4, 19.5), (64 + s * 10, 17.6), (64 + s * 17, 20)], lambda t: 1.7 * (1 - t) + .5)          # brows
        pale.oval(64 + s * 11, 37, 5.5, 4)
    ink.curve([(64, 21), (62.6, 31), (61.4, 36.6), (65, 37.4)], lambda t: .7 + t * .6)
    ink.curve([(57, 45), (62, 44), (64, 44.8), (66, 44), (71, 45)], 1.3).curve([(60, 49), (64, 50), (68, 49)], .8)
    shift = lambda m: np.roll(m, w // 2, 1)
    c = mix(c, art.rgb('F4FBFB'), shift(blur(pale.mask, 2)) * .7)
    lines = shift(blur(ink.mask, .5))
    c = mix(c, art.rgb('355B77'), np.clip(lines * 1.3, 0, 1))
    return picture(c, np.clip(a + lines * .6, 0, 1))


@moving(3)
def falling():
    """Water falling slowly. 24 frames; the lowest line of one goes on at the top."""
    w, h, steps = 32, 64, 32
    y, x = np.mgrid[0:h, 0:w]
    rnd = np.random.RandomState(7)
    field = np.zeros((h, w))
    for i in range(34):
        px, py, long, k = rnd.rand() * w, rnd.rand() * h, 8 + rnd.rand() * 26, .4 + rnd.rand() * .6
        dy = (py - y) % h
        wide = .5 + rnd.rand() * .9
        field += np.exp(-(((x - px + w / 2) % w - w / 2) / wide) ** 2) * np.where(dy < long, 1 - dy / long, 0) ** .8 * k
    field = np.clip(field, 0, 1.2) / 1.2
    out = []
    for i in range(steps):
        f = np.roll(field, i * h // steps, 0)
        c = ramp(f, '8FB3C2', 'C9E2E6', 'FFFFFF')
        out.append(np.asarray(picture(c, .08 + f * .72)))
    from PIL import Image
    return Image.fromarray(np.concatenate(out), 'RGBA')


@plate
def wash_edge():
    """Where the wash runs out into nothing: ragged, dripping, below."""
    w, h = 64, 48
    u, v = grid(w, h)
    n = soft_noise(w, h, 7, 61, True)
    runs = soft_noise(w, h, 5, 62, True)[3]
    end = .35 + runs * .65
    c = ramp(n, WATER_LIGHT, WATER, '9DBFCB', WATER_DARK)
    rim = np.exp(-((v - end) / .05) ** 2)
    return picture(mix(c, art.rgb(WATER_DEEP), rim * .6), np.where(v < end, .38 + n * .15 + rim * .4, 0))


@plate
def wash_floor():
    """What it stands in: a stain of water colour, dried in rings."""
    size = 192
    u, v = grid(size)
    x, y = u * 2 - 1, v * 2 - 1
    r, a = np.hypot(x, y), np.arctan2(y, x)
    n = soft_noise(size, size, 22, 71)
    edge_ = .8 + .1 * np.sin(a * 5 + 1) * n + (n - .5) * .22
    inner = np.zeros((size, size))
    for k, s in ((.97, .02), (.72, .012), (.45, .01)):
        inner = np.maximum(inner, np.exp(-((r / edge_ - k) / s) ** 2) * (1.2 - k * .3))
    c = ramp(n * .6 + r * .5, WATER_LIGHT, WATER, '9DBFCB', WATER_DARK)
    body = np.where(r < edge_, .12 + r * .24 + n * .1, 0)
    return picture(mix(c, art.rgb(WATER_DEEP), np.clip(inner, 0, 1) * .55), np.clip(body + inner * .4 * (r < edge_ * 1.02), 0, .8))


@material
def water_light(seed):
    return solid(noise(7, seed), '9FC3CE', 'D5EAEC', 'FFFFFF', alpha=.7)


@material
def water_deep(seed):
    return solid(noise(9, seed), '4C7389', '7FA5B4', 'A9CBD4', alpha=.5)


# ------------------------------------------------------------------ the God of Decay

@plate
def robe():
    """Cloth older than anyone: long folds, stains, darns, eaten away toward the hem (its lower edge)."""
    w, h = 192, 160
    u, v = grid(w, h)
    folds = .5 + .5 * np.sin(u * math.tau * 12 + 1.6 * np.sin(u * math.tau * 3) + v * .8)
    weave = (np.indices((h, w)).sum(0) % 2) * .05 + (np.arange(h)[:, None] % 4 == 0) * -.05
    n, fine = soft_noise(w, h, 26, 81, True), soft_noise(w, h, 5, 82, True)
    c = ramp(.2 + folds * .32 + n * .28 + fine * .18 + weave - v * .1, '2A251E', '4D4436', '75694F', '9C8F70', 'BDB292')
    c = mix(c, art.rgb('5B6236'), np.clip(n - .55, 0, 1) * 1.9)                                            # moss
    c = mix(c, art.rgb('6E4322'), np.clip(soft_noise(w, h, 17, 84, True) - .66, 0, 1) * 2.4)                 # rust
    c = mix(c, art.rgb('1D1A16'), np.clip(ridges(w, h, 30, 85, .02), 0, 1) * .5)
    for x, y, tw, th, tone in ((30, 50, 16, 14, '8A7A55'), (120, 34, 14, 18, '5F5A4A'), (84, 84, 18, 14, '7D6440'), (160, 92, 15, 15, '6B6F56')):
        y0, x0 = np.s_[y:y + th], np.s_[x:x + tw]
        c[y0, x0] = c[y0, x0] * .45 + art.rgb(tone) * .55
        for i in range(0, tw, 3):
            c[y, x + i], c[y + th - 1, x + i] = art.rgb('1F1B15'), art.rgb('1F1B15')
        for i in range(0, th, 3):
            c[y + i, x], c[y + i, x + tw - 1] = art.rgb('1F1B15'), art.rgb('1F1B15')
    eaten = soft_noise(w, h, 7, 86, True) * .7 + fine * .3
    holes = (eaten > 1.02 - np.clip((v - .62) / .38, 0, 1) ** 1.6 * .44)
    ragged = v > .93 + .07 * soft_noise(w, h, 4, 87, True)[2]
    return picture(c, 1.0 - (holes | ragged))


@plate
def sleeve():
    """The upper half of the robe's cloth, where it is still whole."""
    return robe().crop((0, 0, 192, 100))


@plate
def shawl():
    """The shawl over the hump: thicker, darker, fringed."""
    w, h = 128, 64
    u, v = grid(w, h)
    y, x = np.mgrid[0:h, 0:w]
    knit = ((x + (y // 3 % 2) * 2) % 4 < 2) * .16 + (y % 3 == 0) * -.12
    n = soft_noise(w, h, 18, 91, True)
    c = ramp(.3 + knit + n * .45 - v * .1, '1F2226', '383C3E', '5A5C56', '83816F')
    c = mix(c, art.rgb('5B6236'), np.clip(n - .5, 0, 1) * 1.8)
    fringe = (v > .84) & (x % 4 > 1)
    return picture(c, 1.0 - fringe - (soft_noise(w, h, 5, 92, True) > .86) * (v > .3))


@plate
def old_skin():
    """Skin as dry as bark."""
    w, h = 64, 64
    n, m = soft_noise(w, h, 12, 101, True), streaks(w, h, 102)
    c = ramp(.2 + n * .4 + m * .4, '5B5140', '8B7E63', 'B5A886', 'D6CBAB')
    c = mix(c, art.rgb('3E3629'), np.clip(ridges(w, h, 10, 103, .05), 0, 1) * .55)
    return picture(mix(c, art.rgb('6E5B3C'), (soft_noise(w, h, 4, 104, True) > .8) * .6), np.ones((h, w)))


@plate
def old_face():
    """A very old, friendly face with its eyes nearly shut. Its front is the picture's left and right edge."""
    w, h = 192, 96
    n, m = soft_noise(w, h, 16, 111, True), soft_noise(w, h, 5, 112, True)
    c = ramp(.3 + n * .35 + m * .25, '6B5F4A', '9A8C6E', 'C4B794', 'DDD3B5')
    mid = w / 2
    dark, soft, light = (Ink(w, h, units=(w, h), big=4) for _ in range(3))
    for s in (-1, 1):
        soft.oval(mid + s * 15, 44, 9.5, 7)                                                                # deep sockets
        dark.curve([(mid + s * 7, 45), (mid + s * 14, 47.6), (mid + s * 22, 44)], lambda t: 2.3 - abs(t - .5) * 2)
        for k, y in enumerate((51, 54.4, 57.6)):                                                            # bags and crow's feet
            dark.curve([(mid + s * 8, y - 1), (mid + s * 14, y + 1.6), (mid + s * (21 - k), y - 1.4)], .8)
        for k in range(4):
            dark.line([(mid + s * 24, 44 + k * .8), (mid + s * (31 + k % 2 * 3), 38 + k * 4.6)], .8)
        dark.curve([(mid + s * 6, 58), (mid + s * 12, 64), (mid + s * 15, 73)], lambda t: 1.6 - t * .7)       # beside the nose
        light.oval(mid + s * 17, 62, 6.5, 4)
        dark.curve([(mid + s * 21, 60), (mid + s * 23, 69), (mid + s * 19, 77)], .8)
    for k, y in enumerate((14, 19, 24, 29)):
        dark.curve([(mid - 22 + k * 2, y + 2), (mid - 9, y - 1), (mid, y + 1), (mid + 10, y - 1), (mid + 22 - k, y + 2)], .95)
    dark.curve([(mid - 13, 73), (mid - 6, 77), (mid, 77.6), (mid + 6, 77), (mid + 13, 73)], lambda t: 1.9 - abs(t - .5) * 1.4)    # it smiles a little
    for x in (-9, -4, 3, 8):
        dark.line([(mid + x, 70.5), (mid + x * 1.05, 74)], .6)
    roll = lambda i, b: np.roll(blur(i.mask, b), w // 2, 1)
    c = mix(c, art.rgb('5E5140'), roll(soft, 2.5) * .65)
    c = mix(c, art.rgb('EFE6C9'), roll(light, 2) * .6)
    c = mix(c, art.rgb('33291D'), np.clip(roll(dark, .45) * 1.15, 0, 1) * .85)
    spots = (soft_noise(w, h, 5, 113, True) > .83) * .45
    return picture(mix(c, art.rgb('6E5836'), spots), np.ones((h, w)))


@plate
def beard():
    """White hair gone yellow, in long strands that thin out below."""
    w, h = 64, 128
    u, v = grid(w, h)
    s = soft_noise(w, 4, 1.6, 121)[1]
    wave = np.array([np.interp((np.arange(w) + 2.2 * math.sin(y / 13) + 1.1 * math.sin(y / 5)) % w, np.arange(w), s) for y in range(h)])
    ends = np.interp(np.arange(w), np.arange(w), soft_noise(w, 4, 3, 122)[2])
    c = ramp(.15 + wave * .95 - v * .15, '7E7660', 'B4AA8C', 'DED6BC', 'F8F3E2')
    c = mix(c, art.rgb('6F7440'), np.clip(soft_noise(w, h, 14, 123) - .66, 0, 1) * 2)
    out = 1.0 * (v < .5 + ends * .5) * (np.abs(u - .5) < .5 - np.clip(v - .45, 0, 1) * .55 + (wave - .5) * .2)
    return picture(c, np.clip(out - (wave < .13) * .9, 0, 1))


@plate
def hair_thin():
    """A few long hairs."""
    w, h = 48, 96
    s = np.random.RandomState(131).rand(w)
    y, x = np.mgrid[0:h, 0:w]
    col = ((x + np.round(1.6 * np.sin(y / 11.0))).astype(int)) % w
    k = s[col]
    c = ramp(k, 'A39A80', 'D8D0B6', 'F6F1E0')
    return picture(c, (k > .45) * (y / h < .35 + s[(col * 7) % w] * .65) * .95)


@plate
def web():
    """An old cobweb with dust in it, hung from its upper corners."""
    i = Ink(64, units=(64, 64), big=4)
    spokes = [(math.cos(math.radians(a)) * 62, math.sin(math.radians(a)) * 62) for a in (4, 24, 44, 64, 84)]
    for x, y in spokes:
        i.line([(1, 1), (1 + x, 1 + y)], .7)
    for r in (.2, .34, .5, .66, .84):
        for (a, b), (c, d) in zip(spokes, spokes[1:]):
            i.curve([(1 + a * r, 1 + b * r), (1 + (a + c) / 2 * r * .9, 1 + (b + d) / 2 * r * .9), (1 + c * r, 1 + d * r)], .6)
    return stack(glow(i.mask, 1.4, 'D8D4C4', .35), flat(i.mask, 'EDEADC', .75))


@plate
def old_ground():
    """The ground it stands on: grey, cracked, everything on it withered."""
    size = 256
    u, v = grid(size)
    x, y = u * 2 - 1, v * 2 - 1
    r = np.hypot(x, y)
    n, fine = soft_noise(size, size, 24, 141), soft_noise(size, size, 5, 142)
    d, e, who = cells(size, size, 150, 14)
    out = np.clip((1 - r) * 2.4 + (n - .5) * 1.1, 0, 1)
    crack = np.clip(1 - e / .07, 0, 1)
    c = ramp(n * .5 + fine * .5, '5E574B', '8B8270', 'B5AB97', 'C9C0AC')
    c = mix(c, art.rgb('2A2620'), crack * .85)
    return picture(c, np.where(r < 1, out * (.42 + crack * .5), 0))


@material
def moss(seed):
    return solid(noise(3, seed), '3A4220', '5F6B30', '8E9A4C')


@material
def shroom(seed):
    return solid(noise(4, seed) * .6 + (1 - V) * .4, '7A6A4C', 'B7A67E', 'E2D8B8')


@material
def shroom_cap(seed):
    return solid(noise(5, seed), '5B4630', '8C6D48', 'C0A176')


@material
def bark(seed):
    lines = .5 + .5 * np.sin((U * 6 + noise(9, seed) * 1.6) * math.tau)
    return solid(lines * .5 + noise(3, seed) * .4, '2B2117', '56452F', '85704E')


@material
def brow_hair(seed):
    return solid(noise(2, seed), 'CFC7AE', 'EDE6D2', 'FFFDF2')


# ------------------------------------------------------------------ keys 4 and 5

@plate
def bank():
    """One lump of the breath of pathogens that rolls over the ground: bright on its crest, nearly nothing at its foot."""
    w, h = 32, 24
    u, v = grid(w, h)
    n, g = soft_noise(w, h, 7, 201, True), np.random.RandomState(15).rand(h, w)
    c = ramp(1 - v * .95 + (n - .5) * .5, BRUISE_DARK, '5A6320', '9AA534', GREEN_LIGHT)
    c = mix(c, art.rgb(BRUISE), (g > .92) * .8)
    return picture(mix(c, art.rgb('FBFCD8'), (g < .05) * .8), np.clip(.72 + n * .2 - v * .5, 0, 1))


@plate
def veil():
    """The haze that trails after it."""
    w, h = 64, 32
    u, v = grid(w, h)
    n = soft_noise(w, h, 9, 203)
    return picture(ramp(n, GREEN_DARK, GREEN, GREEN_LIGHT), np.clip(n * 1.3 - .25, 0, 1) * v ** .7 * np.clip(np.minimum(u, 1 - u) * 5, 0, 1) * .6)


def rot_skin(stage):
    """The skin of whoever rots away, 0 to 4: blue-black patches with a yellow-green rim and grey fur of mould, until nothing else is left."""
    w, h = 96, 96
    n, fine = soft_noise(w, h, 17, 211, True) * .75 + soft_noise(w, h, 7, 212, True) * .25, soft_noise(w, h, 3, 213, True)
    level = (.66, .57, .47, .36, .2)[stage]
    d = (n - level) / .1
    inside = np.clip(d, 0, 1)
    c = ramp(inside * .8 + fine * .3 - .1, GREEN, GREEN_DARK, '4A3D4E', BRUISE, BRUISE_DARK)
    mould = np.clip((soft_noise(w, h, 11, 214, True) - .58) * 6, 0, 1) * (d > .9) * (stage >= 1)
    c = mix(c, ramp(fine, '77806F', 'B9BFA6', 'E6E8D2'), mould * (.55 + fine * .4))
    c = mix(c, art.rgb('0B0D12'), (soft_noise(w, h, 5, 215, True) > .8) * (d > .8) * (stage >= 2) * .85)
    c = mix(c, art.rgb('D5DE62'), np.exp(-((d - .15) / .16) ** 2) * .6)
    return picture(c, np.where(d > 0, .7 + inside * .28, 0))


def _stage(i):
    def fn():
        return rot_skin(i)
    fn.__name__ = f'rot_skin_{i}'
    return plate(fn)


for _i in range(5):
    _stage(_i)


@plate
def membrane():
    """Skin stretched thin over something that grows: light behind it, veins in it."""
    w, h = 64, 64
    u, v = grid(w, h)
    n = soft_noise(w, h, 15, 221, True)
    c = ramp(.3 + n * .5 - np.abs(v - .45) * .3, BRUISE_DARK, BRUISE, '5E6A54', '9CA545', 'D8DF7A')
    vein = np.clip(ridges(w, h, 16, 222, .05), 0, 1)
    return picture(mix(c, art.rgb('2A1F33'), vein * .8), np.clip(.74 + vein * .2 + (n - .5) * .3, 0, 1))


@plate
def inside_hole():
    """There is nobody inside, only more of them."""
    w = h = 48
    u, v = grid(w)
    d, e, who = cells(w, h, 60, 231)
    r = np.hypot(u * 2 - 1, v * 2 - 1)
    tone = np.random.RandomState(8).rand(60)[who]
    c = ramp(np.clip(.75 - d * 1.2, 0, 1) * (.35 + r * .6), '05060A', BRUISE_DARK, BRUISE, BRUISE_LIGHT)
    c = mix(c, art.rgb(GREEN), (tone > .7) * np.clip(1.1 - d * 2.6, 0, 1) * .9)
    return picture(c, r < 1)


def light_of(dark):
    """A lance of light, tip up: its heart, and the shine round it."""
    w, h = 32, 128
    u, v = grid(w, h)
    x = np.abs(u - .5) * 2
    wide = np.clip(np.minimum(v * 3.4, (1 - v) * 1.5), 0, 1) ** .7
    n = streaks(w, h, 241, 2.5, 16)
    core, halo = np.clip(1 - x / (.32 * wide + .01), 0, 1), np.clip(1 - x / (.98 * wide + .01), 0, 1) ** 1.5
    if dark:                                                           # black in the middle, its rim burns greenish
        c = ramp(1 - np.clip(core * 1.5, 0, 1), '020604', '0A1A12', '16301F', '3E7A4C', '7FCB84')
        return picture(c, np.clip(core * 1.6 + halo * .85 * (.6 + n * .6), 0, 1))
    c = ramp(core * .9 + halo * .35, '7A5A10', 'B8901F', 'E6C24A', 'FFF6C8')
    return picture(c, np.clip(core * 1.4 + halo * .8 * (.6 + n * .6), 0, 1))


@plate
def lance_black():
    return light_of(True)


@plate
def lance_yellow():
    return light_of(False)


@material
def strand_new(seed):
    return solid(noise(6, seed), GREEN, GREEN_LIGHT, 'FBFCD8')


@material
def rot_blue(seed):
    return solid(noise(6, seed), BRUISE_DARK, '34405C', '66749A')


@material
def fur(seed):
    return solid(noise(1.6, seed), '6E7768', 'AEB59C', 'E4E7D2')
