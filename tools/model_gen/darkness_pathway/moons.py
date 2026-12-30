"""Pictures: the crimson moon, eyes, black water that moves, skies without a star. Loaded by textures.py."""
import math

import numpy as np

from kit import CRIMSON, SILVER, WATER, moving, plate, shining
from textures import TAU, _cut, _draw, picture, ramp, rgb, soft_noise


def grid(w, h=None):
    """x, y from -1 to 1, the distance from the middle and the turn round it (0..1, 0 = up, on to the right)."""
    h = h or w
    y, x = np.mgrid[0:h, 0:w]
    x, y = (x + .5) / w * 2 - 1, (y + .5) / h * 2 - 1
    return x, y, np.hypot(x, y), (np.arctan2(x, -y) / TAU) % 1


def strip(n, piece):
    """n pictures under each other: piece(t) for t = 0 .. 1 (it comes back to where it began)."""
    from PIL import Image
    parts = [piece(i / n) for i in range(n)]
    out = Image.new('RGBA', (parts[0].width, parts[0].height * n))
    for i, p in enumerate(parts):
        out.paste(p, (0, parts[0].height * i))
    return out


# ------------------------------------------------------------------ the moon

def moon_ground(w, h, seed=3, wrap=False, craters=26):
    """The land of the moon: 0 dark plains .. 1 bright rims."""
    t = soft_noise(w, h, w / 5, seed, wrap=wrap) * .62 + soft_noise(w, h, w / 14, seed + 1, wrap=wrap) * .26 + soft_noise(w, h, 2.2, seed + 2, wrap=wrap) * .12
    t = np.clip((t - .5) * 1.7 + .52, 0, 1)
    rnd = np.random.RandomState(seed + 4)
    y, x = np.mgrid[0:h, 0:w].astype(float)
    for i in range(craters):
        cx, cy, r = rnd.rand() * w, rnd.rand() * h, w * (.018 + .06 * rnd.rand() ** 2.4)
        dx = np.minimum(abs(x - cx), w - abs(x - cx)) if wrap else abs(x - cx)
        d = np.hypot(dx, y - cy) / r
        lit = ((x - cx) + (y - cy)) / r
        t = t + np.exp(-((d - 1) / .22) ** 2) * (.16 - .13 * np.clip(lit, -1, 1)) - np.exp(-(d / .8) ** 2) * .12
    return np.clip(t, 0, 1)


REDS = ('5A0716', 'A01127', CRIMSON, 'F6505E', 'FFB0AE')


def moon_disc(w, seed=3, colors=REDS, edge=.98):
    x, y, r, _ = grid(w)
    t = moon_ground(w, w, seed)
    round_ = np.sqrt(np.clip(1 - (r / edge) ** 2, 0, 1))
    t = t * .72 + .1 + round_ * .28 - np.clip(x + y, 0, 2) * .14
    return ramp(np.clip(t, 0, 1), *colors).astype(float), (r < edge).astype(float)


@shining
@plate
def moon():
    """The crimson moon, full."""
    c, a = moon_disc(96)
    return picture(c, a)


@shining
@plate
def moon_large():
    c, a = moon_disc(192, 13)
    return picture(c, a)


@plate
def moon_new():
    """The same moon with no light on it: a dark disc with a thin crimson rim."""
    c, a = moon_disc(96, 3, ('040306', '0C080D', '1A0F15', '2B161E'))
    _, _, r, _ = grid(96)
    rim = np.exp(-((r - .945) / .025) ** 2)[..., None]
    return picture(c * (1 - rim * .8) + np.array(rgb('A8142A')[:3]) * rim * .8, a)


@shining
@plate
def moon_skin():
    """The land of the moon to stretch round a ball."""
    t = moon_ground(160, 80, 5, wrap=True, craters=46)
    return picture(ramp(np.clip(t * .85 + .12, 0, 1), *REDS), np.ones((80, 160)))


@shining
@plate
def moon_skin_cracked():
    """The same, breaking: light runs in the cracks."""
    t = moon_ground(160, 80, 5, wrap=True, craters=46)
    c = ramp(np.clip(t * .7, 0, 1), '2A0409', '6E0E1E', 'B01A30', 'E84656').astype(float)
    n = soft_noise(160, 80, 18, 41, wrap=True) + soft_noise(160, 80, 5, 42, wrap=True) * .22
    crack = np.exp(-(np.abs(n - .62) / .016) ** 2) + np.exp(-(np.abs(n - .4) / .012) ** 2) * .8
    c = c + (np.array(rgb('FFE6D8')[:3]) - c) * np.clip(crack, 0, 1)[..., None]
    return picture(c, np.ones((80, 160)))


@shining
@plate
def moon_glow():
    """The light round it."""
    _, _, r, _ = grid(64)
    t = np.clip(1 - r, 0, 1)
    return picture(ramp(t, 'A8142A', CRIMSON, 'FF8E96'), np.clip(t ** 1.7 * .85, 0, 1))


@shining
@plate
def moon_ring():
    """A thin ring of its light, for the ground and for the sky."""
    _, _, r, a = grid(128)
    n = soft_noise(128, 128, 9, 8)
    line = np.exp(-((r - .93) / .018) ** 2) + np.exp(-((r - .86) / .007) ** 2) * .6
    haze = np.exp(-((r - .9) / .09) ** 2) * .28 * n
    return picture(ramp(np.clip(line, 0, 1), 'B0182E', CRIMSON, 'FF9AA2'), np.clip(line * .95 + haze, 0, 1) * (r < .99))


# ------------------------------------------------------------------ eyes

def iris(w, colors=('190308', '6E0C1D', CRIMSON, 'FF7480', '8E0F22'), pupil=.34, slit=1.0, seed=2, spokes=34):
    """A round iris. slit < 1: a narrow pupil."""
    x, y, r, a = grid(w)
    n = soft_noise(w, w, 5, seed)
    fibre = .5 + .5 * np.sin(a * TAU * spokes + n * 5 + r * 4)
    t = np.clip(.2 + (r - pupil) / (1 - pupil) * .62 + fibre * .22 * (r > pupil), 0, 1)
    c = ramp(t, *colors).astype(float)
    inner = np.exp(-((r - pupil * 1.15) / .06) ** 2)[..., None]
    c = c + (np.array(rgb('FFB49C')[:3]) - c) * inner * .55
    hole = np.hypot(x / slit, y * (.62 if slit < 1 else 1)) < pupil
    c[hole] = rgb('030204')[:3]
    glint = np.exp(-(((x + .34) ** 2 + (y + .4) ** 2) / .012))[..., None]
    c = c + (255 - c) * np.clip(glint, 0, 1)
    rim = (r > .93)[..., None]
    return np.where(rim, c * .25, c), (r < .985).astype(float), hole


@shining
@plate
def iris_red():
    c, a, _ = iris(48)
    return picture(c, a)


@shining
@plate
def iris_slit():
    """A beast's."""
    c, a, _ = iris(48, slit=.4, pupil=.5, seed=6)
    return picture(c, a)


@shining
@plate
def iris_sky():
    """The one that looks down from the sky: rings in rings, and in the pupil a little moon."""
    w = 160
    x, y, r, a = grid(w)
    c, al, _ = iris(w, pupil=.36, seed=9, spokes=70)
    for q, k in ((.52, .6), (.68, .5), (.82, .7)):
        line = np.exp(-((r - q) / .008) ** 2)[..., None] * k
        c = c + (np.array(rgb('FFD2C8')[:3]) - c) * line
    marks = (np.abs(((a * 24) % 1) - .5) < .06) & (r > .69) & (r < .81)
    c[marks] = rgb('2A040C')[:3]
    pupil = r < .355
    c[pupil] = rgb('020103')[:3]
    ring = np.exp(-((r - .3) / .012) ** 2) * (np.sin(a * TAU + 1) > -.2)
    c = c + (np.array(rgb('FF5063')[:3]) - c) * np.clip(ring, 0, 1)[..., None]
    return picture(c, al)


@plate
def eye_white():
    """The white of a great eye, grey with veins, its corners darker."""
    w, h = 160, 96
    x, y, r, a = grid(w, h)
    t = .78 - np.abs(x) ** 2 * .5 + (soft_noise(w, h, 9, 3) - .5) * .2
    c = ramp(np.clip(t, 0, 1), '3A1A22', '8A6A70', 'CFC4C4', 'F3EEEA').astype(float)
    n = soft_noise(w, h, 14, 21) + soft_noise(w, h, 4, 22) * .3
    vein = np.exp(-(np.abs(n - .66) / .018) ** 2) * np.clip(np.abs(x) * 1.5 - .3, 0, 1)
    c = c + (np.array(rgb('9C1526')[:3]) - c) * np.clip(vein, 0, .9)[..., None]
    return picture(c, np.ones((h, w)))


@shining
@plate
def eye_small():
    """A whole eye with its lids, open: for signs, marks and faces of the dark."""
    def paint(d, k):
        d.polygon([(2 * k, 16 * k)] + [((24 + 22 * math.sin(t)) * k, (16 - 12.5 * math.cos(t)) * k) for t in np.linspace(-1.5, 1.5, 16)] + [(46 * k, 16 * k)]
                  + [((24 + 22 * math.sin(t)) * k, (16 + 10.5 * math.cos(t)) * k) for t in np.linspace(1.5, -1.5, 16)], fill=rgb('0C070B'), outline=rgb('C81C34'), width=int(1.4 * k))
        d.ellipse([15 * k, 6.5 * k, 33 * k, 24.5 * k], fill=rgb('8E0F22'))
        d.ellipse([16.4 * k, 7.9 * k, 31.6 * k, 23.1 * k], fill=rgb(CRIMSON))
        d.ellipse([18.4 * k, 9.9 * k, 29.6 * k, 21.1 * k], fill=rgb('FF6A74'))
        d.ellipse([21.3 * k, 9.5 * k, 26.7 * k, 21.5 * k], fill=rgb('0A0406'))
        d.ellipse([19.2 * k, 10.4 * k, 21.6 * k, 12.8 * k], fill=rgb('FFFFFF'))
    return _cut(_draw(48, 32, paint))


@shining
@plate
def eyes_glint():
    """Two narrow lights in the dark, where a face would be."""
    def paint(d, k):
        for s in (-1, 1):
            c = 16 + s * 7.4
            d.polygon([((c - s * 5) * k, 9.4 * k), ((c + s * 5.2) * k, 4.6 * k), ((c + s * 4) * k, 9.4 * k), ((c - s * 1) * k, 11.4 * k)], fill=rgb(CRIMSON))
            d.polygon([((c - s * 2.6) * k, 9.2 * k), ((c + s * 3.6) * k, 6.6 * k), ((c + s * 2.4) * k, 9.2 * k), ((c - s * .6) * k, 10.2 * k)], fill=rgb('FFC2BE'))
    return _cut(_draw(32, 16, paint))


@plate
def eye_no():
    """Where an eye would be on the wolf: nobody can say what is there. A smear that moves."""
    x, y, r, a = grid(32)
    n = soft_noise(32, 32, 5, 4)
    t = np.clip(1 - r + (n - .5) * .5, 0, 1)
    c = ramp(n, '050406', '1B0A10', '5E1020', '0B080C')
    return picture(c, np.clip(t * 2.2, 0, 1))


# ------------------------------------------------------------------ black water

def _gleam(w, h, t, seed, scale=9, thin=.03):
    """Thin lights that wander over water; t 0..1 comes back to where it began."""
    n = soft_noise(w, h, scale, seed, wrap=True) * .6 + soft_noise(w, h, scale * .45, seed + 1, wrap=True) * .4
    m = soft_noise(w, h, scale * 1.3, seed + 2, wrap=True)
    v = (n + .5 * np.sin((m + t) * TAU) * .22)
    return np.exp(-((v - .5) / thin) ** 2)


@moving(3, 6)
def water_side():
    """The side of a body of black water, to go round it: a crimson rim on top, foam under it, lights that run down."""
    w, h = 64, 48

    def piece(t):
        y = np.mgrid[0:h, 0:w][0] / h
        x = np.mgrid[0:h, 0:w][1] / w
        run = soft_noise(w, h * 2, 6, 3, wrap=True)
        run = np.roll(run, int(t * h * 2), axis=0)[:h]
        streak = np.clip((soft_noise(w, 3, 3, 9, wrap=True)[1:2] - .55) * 4, 0, 1) * np.clip(run - .35, 0, 1) * 1.5
        g = _gleam(w, h, t, 5) * .5
        fold = (.5 + .5 * np.sin((x * 9 + soft_noise(w, h, 13, 6, wrap=True) * 1.8) * TAU)) ** 5 * np.clip(run * 1.5 - .25, 0, 1)
        c = ramp(np.clip(g + streak * .7 + fold * .55 + (1 - y) * .06, 0, 1), '040408', WATER, '1E1B26', '5C5569', 'B6AEBE').astype(float)
        red = (.5 + .5 * np.sin((x * 4 + .3 + soft_noise(w, h, 15, 8, wrap=True) * 1.5) * TAU)) ** 26 * np.clip(run * 1.8 - .5, 0, 1)
        c = c + (np.array(rgb('B0162C')[:3]) - c) * np.clip(red, 0, .85)[..., None]
        rim = np.clip(1 - y * h / (2.4 + 1.2 * np.sin((x * 4 + t) * TAU)), 0, 1)
        foam = np.clip(1 - y * h / 11, 0, 1) * (soft_noise(w, h, 2.2, 7, wrap=True) > .56) * .7
        k = np.clip(rim * 1.4 + foam, 0, 1)[..., None]
        c = c + (ramp(np.clip(rim, 0, 1), '7E0F22', CRIMSON, 'FF7C88') - c) * k
        return picture(c, np.ones((h, w)))
    return strip(6, piece)


@moving(4, 6)
def water_top():
    """The surface of black water from above: rings that run, crimson lights."""
    w = 64

    def piece(t):
        x, y, r, a = grid(w)
        n = soft_noise(w, w, 9, 12)
        rings = .5 + .5 * np.sin((r * 5 - t + n * .5) * TAU)
        g = _gleam(w, w, t, 14, 11, .035)
        c = ramp(np.clip(rings ** 5 * .5 + n * .16, 0, 1), '030306', WATER, '221E2A', '6C6476').astype(float)
        k = np.clip(g * .85 * n * 1.5, 0, 1)[..., None]
        c = c + (np.array(rgb(CRIMSON)[:3]) - c) * k
        return picture(c, np.ones((w, w)))
    return strip(6, piece)


@moving(4, 4)
def puddle():
    """A pool with an uneven crimson shore."""
    w = 96

    def piece(t):
        x, y, r, a = grid(w)
        n = soft_noise(w, w, 16, 31) * .7 + soft_noise(w, w, 6, 32) * .3
        edge = r + (n - .5) * .46 + .012 * np.sin((t + a * 5) * TAU)
        rings = .5 + .5 * np.sin((r * 4.4 - t) * TAU)
        c = ramp(np.clip(rings ** 6 * .42 + soft_noise(w, w, 7, 33) * .15, 0, 1), '030306', WATER, '24202C', '6C6476').astype(float)
        k = np.exp(-((edge - .86) / .035) ** 2) + np.exp(-((edge - .76) / .012) ** 2) * .5
        c = c + (ramp(np.clip(k, 0, 1), '8E0F22', CRIMSON, 'FF7480') - c) * np.clip(k, 0, 1)[..., None]
        return picture(c, (edge < .9).astype(float))
    return strip(4, piece)


@moving(2, 8)
def whirl():
    """Water that turns round and goes down in the middle."""
    w = 96

    def piece(t):
        x, y, r, a = grid(w)
        n = soft_noise(w, w, 8, 51)
        arms = .5 + .5 * np.cos((a * 3 + 1.15 * np.log(r + .06) * 2.2 + t) * TAU + n * 1.4)
        c = ramp(np.clip(arms ** 3 * .62 * (.25 + r), 0, 1), '020204', WATER, '25212D', '7A7284').astype(float)
        red = np.clip(arms ** 14 * 1.25 * np.clip(r * 1.3, .15, 1), 0, 1)[..., None]
        c = c + (ramp(arms ** 14, 'A8142A', CRIMSON, 'FF8890') - c) * red
        c = c * np.clip(r * 2.4, .1, 1)[..., None]
        return picture(c, (r + (n - .5) * .14 < .94).astype(float))
    return strip(8, piece)


@moving(3, 6)
def trickle():
    """Threads of water that climb: to lay over a body."""
    w, h = 64, 64

    def piece(t):
        y, x = np.mgrid[0:h, 0:w].astype(float)
        cols = soft_noise(w, h, 3.2, 61, wrap=True)
        bend = soft_noise(w, h, 12, 62, wrap=True) * 8
        v = soft_noise(w, h * 2, 7, 63, wrap=True)
        v = np.roll(v, -int(t * h * 2), axis=0)[:h]
        line = np.exp(-(((x + bend) % 10.67 - 5.3) / (1.1 + cols * 1.4)) ** 2)
        high = y / h + (v - .5) * .5
        k = line * (high > .22 + .5 * soft_noise(w, 3, 5, 64, wrap=True)[1:2])
        c = ramp(np.clip(v * .6 + (line > .8) * .24, 0, 1), WATER, '17141E', '4A4354', '9C93A4').astype(float)
        tip = ((high < .3 + .5 * soft_noise(w, 3, 5, 64, wrap=True)[1:2]) & (k > .3))[..., None]
        return picture(np.where(tip, np.array(rgb(CRIMSON)[:3], float), c), (k > .34).astype(float))
    return strip(6, piece)


@moving(3, 6)
def fall():
    """A sheet of water that comes down, torn at its lower edge."""
    w, h = 64, 64

    def piece(t):
        y, x = np.mgrid[0:h, 0:w].astype(float)
        n = np.roll(soft_noise(w, h * 2, 5, 71, wrap=True), int(t * h * 2), axis=0)[:h]
        streak = .5 + .5 * np.sin((x / w * 9 + soft_noise(w, h, 14, 72, wrap=True) * 1.4) * TAU)
        c = ramp(np.clip(streak ** 3 * n * 1.1, 0, 1), '040408', WATER, '221E2A', '6A6274').astype(float)
        low = y / h + (soft_noise(w, 3, 4, 73, wrap=True)[1:2] - .5) * .5 + (n - .5) * .1
        rim = np.exp(-((low - .84) / .035) ** 2)[..., None]
        c = c + (np.array(rgb(CRIMSON)[:3]) - c) * np.clip(rim, 0, 1)
        return picture(c, (low < .87).astype(float))
    return strip(6, piece)


@moving(4, 6)
def calm_top():
    """The other water, for friends: silver rings, slow and even, and the moon lies in it."""
    w = 64

    def piece(t):
        x, y, r, a = grid(w)
        rings = .5 + .5 * np.sin((r * 3.2 - t) * TAU)
        c = ramp(np.clip(rings ** 7 * .8 + .06, 0, 1), '07070B', '15141B', '4B4A56', SILVER).astype(float)
        m = np.exp(-((r / .2) ** 4))[..., None] * .55
        return picture(c + (np.array(rgb(CRIMSON)[:3]) - c) * m, np.ones((w, w)))
    return strip(6, piece)


# ------------------------------------------------------------------ the dark, skies

@moving(5, 6)
def dark():
    """The inside of the dark: something turns in it."""
    w = 48

    def piece(t):
        n = soft_noise(w, w, 13, 81, wrap=True) * .6 + soft_noise(w, w, 5, 82, wrap=True) * .4
        m = .5 + .5 * np.sin((n * 1.6 + t) * TAU)
        return picture(ramp(np.clip(m * n, 0, 1), '010102', '050408', '100D14', '241C27'), np.ones((w, w)))
    return strip(6, piece)


@plate
def night_wall():
    """A piece of the edge of the night: black below, thinner above, uneven like a curtain of rain."""
    w, h = 64, 96
    y, x = np.mgrid[0:h, 0:w] / np.array([h, w]).reshape(2, 1, 1)
    n = soft_noise(w, h, 11, 85, wrap=True)
    s = soft_noise(w, 4, 4, 86, wrap=True)[1:2]
    a = np.clip((y * 1.5 - .1 + (s - .5) * .7) * (.7 + n * .5), 0, 1)
    return picture(ramp(np.clip(n * .8 * s * 1.6, 0, 1), '020204', WATER, '1A1720', '3A3342'), a * .94)


@shining
@plate
def night_rim():
    """Where the night touches the ground: a torn crimson line, light above it."""
    w, h = 96, 24
    y = np.mgrid[0:h, 0:w][0] / h
    s = soft_noise(w, 4, 5, 88, wrap=True)[1:2]
    t = np.clip(1 - (1 - y) / (.25 + s * .75), 0, 1)
    return picture(ramp(t ** 1.6, 'A0122A', CRIMSON, 'FF9098'), t ** 2.2 * .95)


@plate
def grey_light():
    """The sky of the Nightmare World: no sun, only light that is wrong. A disc."""
    w = 128
    x, y, r, a = grid(w)
    n = soft_noise(w, w, 22, 91) * .6 + soft_noise(w, w, 7, 92) * .4
    c = ramp(np.clip(.25 + n * .7 - r * .15, 0, 1), '38363C', '6A6771', 'A09CA6', 'CFCBD2').astype(float)
    ring = np.exp(-((r - .3 - (n - .5) * .08) / .016) ** 2)[..., None]
    c = c + (np.array(rgb('F2EFF3')[:3]) - c) * ring * .8
    c[r < .27] = c[r < .27] * .35
    return picture(c, np.clip((1 - r) * 3.4 - (n - .5) * 1.2, 0, 1) * .96)


@plate
def grey_sky():
    """What hangs over a nation in decline."""
    w = 128
    x, y, r, a = grid(w)
    n = soft_noise(w, w, 26, 95) * .55 + soft_noise(w, w, 9, 96) * .3 + soft_noise(w, w, 3, 97) * .15
    return picture(ramp(np.clip((n - .2) * 1.5, 0, 1), '222025', '3D3A41', '65616A', '928E96'), np.clip((1 - r) * 3 - (n - .5) * 1.6, 0, 1) * .95)


@shining
@plate
def soft_glow():
    """Pale light, round and soft: over a sleeper, round a soul."""
    _, _, r, _ = grid(48)
    t = np.clip(1 - r, 0, 1)
    return picture(ramp(t, 'A9A3B2', 'E6E1EA', 'FFFFFF'), t ** 1.6 * .8)


@plate
def dark_glow():
    """The same of darkness."""
    _, _, r, _ = grid(48)
    t = np.clip(1 - r, 0, 1)
    n = soft_noise(48, 48, 8, 99)
    return picture(ramp(n, '020204', '08070B', '141019'), np.clip(t ** 1.1 * 1.3 * (.7 + n * .5), 0, 1) * .97)


@shining
@plate
def lamp_glow():
    _, _, r, _ = grid(48)
    t = np.clip(1 - r, 0, 1)
    return picture(ramp(t, 'D8782A', 'FFC668', 'FFF3D0'), t ** 1.8 * .85)
