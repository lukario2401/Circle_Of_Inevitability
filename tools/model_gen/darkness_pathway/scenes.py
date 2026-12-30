"""Pictures of places and of what is dreamed. Loaded by textures.py. A new dream is one more function under @dream(...): its picture then stands in
the oval light over the sleeper (dreams.py makes the model by itself)."""
import math

import numpy as np

from kit import CRIMSON, SILVER, WATER, plate, shining
from moons import grid
from textures import TAU, _cut, _draw, picture, ramp, rgb, soft_noise

DREAMS = {}                                                            # name of the dream: what is seen in the oval
W, H = 48, 64


def dream(says, sky=('17151C', '3B3843', '77727F', 'B4AFBA'), seed=1):
    """Over paint(d, k): the picture inside the oval of a dream, W x H, over a soft sky."""
    def mark(fn):
        def plate_():
            x, y, r, a = grid(W, H)
            n = soft_noise(W, H, 13, seed) * .6 + soft_noise(W, H, 5, seed + 1) * .4
            base = picture(ramp(np.clip(n * .5 + (1 - y) * .28, 0, 1), *sky), np.ones((H, W)))
            base.alpha_composite(_draw(W, H, fn))
            img = np.asarray(base).astype(float)
            oval = np.hypot(x / .96, y / .97)
            rim = np.exp(-((oval - .95) / .05) ** 2)[..., None]
            img[..., :3] = img[..., :3] * (1 - rim * .85) + np.array(rgb('F4F1F6')[:3]) * rim * .85
            return picture(img[..., :3], (oval < 1).astype(float))
        plate_.__name__ = 'dream_' + fn.__name__
        DREAMS[fn.__name__] = says
        shining(plate(plate_))
        return fn
    return mark


def person(d, k, x, y, s, look='08070B', arms=(-.6, .6), legs=(-.25, .25), lean=0.0, head=True):
    """A small dark figure, s high, its feet at (x, y). arms, legs: angles from hanging (radians)."""
    c = rgb(look)
    ln = lambda a, b, t: d.line([(a[0] * k, a[1] * k), (b[0] * k, b[1] * k)], fill=c, width=max(1, int(t * s * k)))
    hip, neck = (x + lean * s * .1, y - s * .45), (x + lean * s * .3, y - s * .8)
    ln(hip, neck, .17)
    for a in legs:
        ln(hip, (hip[0] + math.sin(a) * s * .47, hip[1] + math.cos(a) * s * .47), .09)
    for a in arms:
        ln((neck[0], neck[1] + s * .06), (neck[0] + math.sin(a) * s * .38, neck[1] + s * .06 + math.cos(a) * s * .38), .075)
    if head:
        r = s * .1
        d.ellipse([(neck[0] - r) * k, (neck[1] - r * 2.1) * k, (neck[0] + r) * k, (neck[1] + r * .1) * k], fill=c)


@dream('Something runs after them', seed=2)
def the_chase(d, k):
    d.polygon([(0, 52 * k), (48 * k, 47 * k), (48 * k, 64 * k), (0, 64 * k)], fill=rgb('0B0A0E'))
    person(d, k, 14, 51, 14, 'E9E4EC', arms=(-1.3, 1.2), legs=(-.8, .75), lean=-1.4)
    d.polygon([(26 * k, 51 * k), (24 * k, 33 * k), (29 * k, 20 * k), (31 * k, 12 * k), (35 * k, 19 * k), (40 * k, 14 * k), (42 * k, 24 * k), (47 * k, 34 * k), (46 * k, 50 * k)], fill=rgb('050406'))
    for i in range(4):
        d.polygon([((27 + i * 2) * k, (30 + i * 3) * k), ((18 - i * .6) * k, (33 + i * 4.4) * k), ((27 + i * 2) * k, (32.6 + i * 3) * k)], fill=rgb('050406'))
    for x in (33, 38.4):
        d.ellipse([(x - 1.5) * k, 22 * k, (x + 1.5) * k, 24.6 * k], fill=rgb(CRIMSON))
    d.polygon([(30 * k, 28 * k), (42 * k, 28 * k), (36 * k, 33 * k)], fill=rgb('8E0F22'))


@dream('They fall and never reach the ground', sky=('0A090D', '2B2932', '625E69', 'A7A2AE'), seed=4)
def the_fall(d, k):
    for i, r in enumerate((21, 16.4, 12, 8, 4.6)):
        c = ('45414C', '35323C', '25222B', '16141A', '050407')[i]
        d.ellipse([(24 - r) * k, (40 - r * .9) * k, (24 + r) * k, (40 + r * .9) * k], fill=rgb(c))
    for i in range(9):
        a = i / 9 * TAU + .3
        d.line([((24 + math.sin(a) * 23) * k, (38 - math.cos(a) * 27) * k), ((24 + math.sin(a) * 14) * k, (39 - math.cos(a) * 15) * k)], fill=rgb('BDB8C4', 150), width=int(.6 * k))
    person(d, k, 24, 34, 15, 'F2EEF4', arms=(2.2, -2.3), legs=(-.5, .6), lean=.4)


@dream('They tell you what they hide', sky=('140A0E', '3A1A22', '75404A', 'B98088'), seed=6)
def confession(d, k):
    d.polygon([(4 * k, 34 * k), (14 * k, 26 * k), (21 * k, 25 * k), (24 * k, 27 * k), (27 * k, 25 * k), (34 * k, 26 * k), (44 * k, 34 * k), (34 * k, 43 * k), (24 * k, 46 * k), (14 * k, 43 * k)], fill=rgb('8E2234'))
    d.polygon([(6 * k, 34 * k), (16 * k, 31.4 * k), (24 * k, 32.6 * k), (32 * k, 31.4 * k), (42 * k, 34 * k), (32 * k, 37.4 * k), (24 * k, 38.4 * k), (16 * k, 37.4 * k)], fill=rgb('0C0407'))
    d.rectangle([15 * k, 31.8 * k, 33 * k, 33.4 * k], fill=rgb('EDE6EA'))
    for i in range(3):                                                 # what they say runs out like a ribbon
        pts = [((24 + math.sin(t * 5 + i * 2) * (3 + t * 9)) * k, (36 + t * 26) * k) for t in np.linspace(0, 1, 16)]
        d.line(pts, fill=rgb('F3EFF5'), width=int(1.1 * k), joint='curve')


@dream('Everything is good', sky=('1D1712', '4B3A2C', '8C6E50', 'D8B98C'), seed=8)
def home(d, k):
    d.ellipse([-10 * k, 44 * k, 58 * k, 86 * k], fill=rgb('1D1815'))
    d.polygon([(12 * k, 47 * k), (12 * k, 30 * k), (36 * k, 30 * k), (36 * k, 47 * k)], fill=rgb('2C231D'))
    d.polygon([(8 * k, 31 * k), (24 * k, 16 * k), (40 * k, 31 * k)], fill=rgb('120E0C'))
    d.rectangle([30 * k, 16 * k, 33.6 * k, 26 * k], fill=rgb('120E0C'))
    for x in (16, 27):
        d.rectangle([x * k, 34 * k, (x + 5.4) * k, 40 * k], fill=rgb('FFD98C'))
        d.line([((x + 2.7) * k, 34 * k), ((x + 2.7) * k, 40 * k)], fill=rgb('5E4528'), width=int(.6 * k))
    d.rectangle([22 * k, 39.6 * k, 26 * k, 47 * k], fill=rgb('FFE9B4'))
    for i in range(4):
        d.ellipse([(31 + i * 2.6) * k, (12.6 - i * 3.4) * k, (35.4 + i * 3.4) * k, (16.4 - i * 3) * k], fill=rgb('CDBDA6', 190 - i * 36))


@dream('Somebody they trust', sky=('17151A', '45414A', '938E99', 'E6E1EA'), seed=10)
def an_old_friend(d, k):
    d.ellipse([10 * k, 8 * k, 38 * k, 44 * k], fill=rgb('F6F2F7', 120))
    person(d, k, 31, 57, 34, '1A171E', arms=(-1.25, .2), legs=(-.12, .14))
    person(d, k, 12, 57, 21, 'F6F2F7', arms=(1.7, -.3), legs=(-.15, .15))


@dream('They get up with closed eyes and walk where you look', sky=('0B0A0E', '26232B', '55515D', '9A95A1'), seed=12)
def sleepwalk(d, k):
    d.polygon([(0, 54 * k), (48 * k, 54 * k), (48 * k, 64 * k), (0, 64 * k)], fill=rgb('0E0D11'))
    person(d, k, 26, 54, 34, 'EDE8F0', arms=(-1.5, -1.38), legs=(-.42, .36))
    for i in range(3):
        s = 2.2 + i * .9
        x, y = 33 + i * 3.4, 18 - i * 4.6
        d.line([((x - s) * k, (y - s) * k), ((x + s) * k, (y - s) * k), ((x - s) * k, (y + s) * k), ((x + s) * k, (y + s) * k)], fill=rgb('FFFFFF'), width=int(.8 * k))


@dream('They wake up, but only into the next dream', seed=14)
def never_woke_up(d, k):
    for i in range(6):                                                 # an oval in the oval in the oval
        a, b = 20 - i * 3.5, 27 - i * 4.7
        d.ellipse([(24 - a) * k, (33 - b) * k, (24 + a) * k, (33 + b) * k], fill=rgb(('2E2B34', '57535F', '26232B', '6E6976', '1C1A20', 'E9E4EC')[i]), outline=rgb('F6F3F8'), width=int(.8 * k))
    person(d, k, 24, 35.6, 5.6, '0A090C', arms=(-.4, .4))


@dream('They dream that they die', sky=('0B0608', '2B1016', '5C1C28', 'A33A46'), seed=16)
def their_own_death(d, k):
    d.ellipse([-14 * k, 45 * k, 62 * k, 90 * k], fill=rgb('0A0709'))
    d.rounded_rectangle([15 * k, 20 * k, 33 * k, 50 * k], 8 * k, fill=rgb('6A656E'))
    d.rounded_rectangle([16.6 * k, 21.6 * k, 33 * k, 50 * k], 8 * k, fill=rgb('8D8792'))
    person(d, k, 24.4, 45, 17, '3A3640', arms=(-.25, .25), legs=(-.1, .1))
    for x, t in ((11, 8), (38, 10), (41, 6)):
        d.line([(x * k, 52 * k), ((x + .8) * k, (52 - t) * k)], fill=rgb('26201F'), width=int(.8 * k))
        d.ellipse([(x - 1.6) * k, (50.6 - t) * k, (x + 3) * k, (54 - t) * k], fill=rgb(CRIMSON))


@dream('The dream has no end', sky=('020203', '08070A', '100E13', '1A171E'), seed=18)
def no_morning(d, k):
    d.rectangle([0, 45 * k, 48 * k, 64 * k], fill=rgb('020203'))
    d.pieslice([12 * k, 33 * k, 36 * k, 57 * k], 180, 360, fill=rgb('0B0A0D'), outline=rgb(CRIMSON), width=int(1.2 * k))
    for i in range(9):
        a = math.radians(-80 + 20 * i)
        d.line([((24 + math.sin(a) * 15) * k, (45 - math.cos(a) * 15) * k), ((24 + math.sin(a) * (20 + (i % 2) * 3)) * k, (45 - math.cos(a) * (20 + (i % 2) * 3)) * k)], fill=rgb('5A0B1A'), width=int(1 * k))
    d.line([(3 * k, 45 * k), (45 * k, 45 * k)], fill=rgb('A8142A'), width=int(.9 * k))
    for y in (50, 54.6, 59):
        d.line([(12 * k, y * k), (36 * k, y * k)], fill=rgb('2E0710'), width=int(.8 * k))


# ------------------------------------------------------------------ what a dream looks like from outside

@shining
@plate
def dream_oval():
    """The light over a sleeper, without a picture in it."""
    x, y, r, a = grid(48, 64)
    oval = np.hypot(x / .96, y / .97)
    n = soft_noise(48, 64, 11, 31)
    rim = np.exp(-((oval - .93) / .05) ** 2)
    c = ramp(np.clip(n * .6 + rim * .7 + (1 - oval) * .2, 0, 1), '6C6876', 'A9A3B2', 'E2DDE7', 'FFFFFF')
    return picture(c, np.where(oval < 1, np.clip(.34 + n * .3 + rim * .6, 0, 1), 0))


# ------------------------------------------------------------------ the concealed monastery

@plate
def monastery_wall():
    """Old blocks, narrow windows with a pointed top, behind some of them a crimson light."""
    w, h = 96, 96
    y, x = np.mgrid[0:h, 0:w]
    row = y // 6
    bx = (x + (row % 2) * 5) // 10
    seam = ((y % 6) == 0) | (((x + (row % 2) * 5) % 10) == 0)
    rnd = np.random.RandomState(3)
    tone = rnd.rand(20, 20)[row % 20, bx % 20]
    t = np.where(seam, .05, .2 + tone * .35 + soft_noise(w, h, 2, 4) * .25)
    img = picture(ramp(t, '08070A', '1D1B22', '35323B', '5A5661'), np.ones((h, w)))

    def paint(d, k):
        for i in range(4):
            for j in range(2):
                x0, y0 = 6 + i * 24, 10 + j * 46
                lit = (i * 3 + j * 5) % 4 == 0
                d.polygon([((x0 - 1.6) * k, (y0 + 30) * k), ((x0 - 1.6) * k, (y0 + 7) * k), ((x0 + 6) * k, (y0 - 5) * k), ((x0 + 13.6) * k, (y0 + 7) * k), ((x0 + 13.6) * k, (y0 + 30) * k)], fill=rgb('4A4650'))
                d.polygon([(x0 * k, (y0 + 28) * k), (x0 * k, (y0 + 7.6) * k), ((x0 + 6) * k, (y0 - 2) * k), ((x0 + 12) * k, (y0 + 7.6) * k), ((x0 + 12) * k, (y0 + 28) * k)], fill=rgb('A8182E' if lit else '060508'))
                d.line([((x0 + 6) * k, (y0 - 2) * k), ((x0 + 6) * k, (y0 + 28) * k)], fill=rgb('17151B'), width=int(1.1 * k))
                for q in (10, 19):
                    d.line([(x0 * k, (y0 + q) * k), ((x0 + 12) * k, (y0 + q) * k)], fill=rgb('17151B'), width=int(.9 * k))
    img.alpha_composite(_draw(w, h, paint))
    return img


@shining
@plate
def rose_window():
    def paint(d, k):
        d.ellipse([0, 0, 64 * k, 64 * k], fill=rgb('2D2A32'))
        for ring, n, r, s in ((0, 12, 24.5, 5.4), (1, 8, 13.6, 4.8)):
            for i in range(n):
                a = i / n * TAU
                x, y = 32 + math.sin(a) * r, 32 - math.cos(a) * r
                d.ellipse([(x - s) * k, (y - s) * k, (x + s) * k, (y + s) * k], fill=rgb((CRIMSON, '8E0F22', 'B0A9B8')[(i + ring) % 3]))
                d.ellipse([(x - s * .4) * k, (y - s * .4) * k, (x + s * .2) * k, (y + s * .2) * k], fill=rgb('FFB6B4', 170))
        d.ellipse([26 * k, 26 * k, 38 * k, 38 * k], fill=rgb('FF7480'))
        d.pieslice([26 * k, 26 * k, 38 * k, 38 * k], -90, 90, fill=rgb('16040A'))
    return _cut(_draw(64, 64, paint))


@plate
def door_monastery():
    def paint(d, k):
        d.rectangle([0, 0, 48 * k, 64 * k], fill=rgb('120F12'))
        for i in range(8):
            d.rectangle([(i * 6 + .6) * k, 0, (i * 6 + 5.4) * k, 64 * k], fill=rgb(('231C1F', '2B2326', '1D1719')[i % 3]))
        for y in (10, 32, 54):
            d.rectangle([0, (y - 2.6) * k, 48 * k, (y + 2.6) * k], fill=rgb('0C0B0E'))
            d.line([(0, (y - 2.4) * k), (48 * k, (y - 2.4) * k)], fill=rgb('45424C'), width=int(.7 * k))
            for x in range(3, 48, 6):
                d.ellipse([(x - 1) * k, (y - 1) * k, (x + 1) * k, (y + 1) * k], fill=rgb('6E6A77'))
        d.line([(24 * k, 0), (24 * k, 64 * k)], fill=rgb('050406'), width=int(1.2 * k))
        for s in (-1, 1):
            d.ellipse([(24 + s * 4 - 2) * k, 38 * k, (24 + s * 4 + 2) * k, 43 * k], outline=rgb('8B8794'), width=int(.9 * k))
    return _draw(48, 64, paint)


@shining
@plate
def well_moon():
    """The moon in the water of the well: the way out."""
    w = 64
    x, y, r, a = grid(w)
    wave = .05 * np.sin((r * 5) * TAU)
    m = np.hypot(x * 1.0 + wave, y * 1.0 + wave)
    from moons import moon_ground
    t = moon_ground(w, w, 3)
    c = ramp(np.clip(t * .7 + .3, 0, 1), '5A0716', 'B4152B', 'F6505E', 'FFC4C0').astype(float)
    dark = ramp(np.clip(.5 + .5 * np.sin(r * 5 * TAU), 0, 1) ** 5 * .5, '030306', WATER, '3A3442').astype(float)
    k = np.clip((.66 - m) / .05, 0, 1)[..., None]
    halo = np.exp(-((m - .68) / .12) ** 2)[..., None] * .5
    c = dark * (1 - k) + c * k
    return picture(c + (np.array(rgb(CRIMSON)[:3]) - c) * halo * (1 - k), (r < .98).astype(float))


@plate
def scene_past():
    """What happened here, as a drawing: Reveal shows it on the ground and in the air."""
    def paint(d, k):
        c = rgb('5C5F69')
        for y in (52, 54.4):
            d.line([(4 * k, y * k), (92 * k, (y + 1) * k)], fill=c, width=int(.8 * k))
        person(d, k, 30, 53, 28, '2E3038', arms=(-1.5, .5), legs=(-.5, .4), lean=-.6)
        person(d, k, 62, 53, 27, '777A85', arms=(2.4, -2.2), legs=(-.35, .6), lean=.9)
        d.line([(19 * k, 33 * k), (6 * k, 20 * k)], fill=rgb('2E3038'), width=int(1.2 * k))
        d.polygon([(76 * k, 53 * k), (76 * k, 30 * k), (84 * k, 20 * k), (92 * k, 30 * k), (92 * k, 53 * k)], outline=c, width=int(.8 * k))
        for i in range(26):
            x = 5 + i * 3.4
            d.line([(x * k, 57 * k), ((x - 3) * k, 61 * k)], fill=rgb('9A9DA8'), width=int(.6 * k))
    img = np.asarray(_draw(96, 64, paint)).copy()
    x, y, r, a = grid(96, 64)
    img[..., 3] = (img[..., 3] * np.clip((1 - np.maximum(abs(x), abs(y)) ** 3) * 1.6, 0, 1)).astype(np.uint8)
    from PIL import Image
    return Image.fromarray(img)


@plate
def banshee_face():
    """A face so beautiful that one looks a moment too long."""
    def paint(d, k):
        d.ellipse([0, 0, 32 * k, 36 * k], fill=rgb('E6DEE2'))
        d.polygon([(2 * k, 20 * k), (30 * k, 20 * k), (21 * k, 39 * k), (11 * k, 39 * k)], fill=rgb('E6DEE2'))
        for s in (-1, 1):
            c = 16 + s * 6.6
            d.ellipse([(c - 5) * k, 20 * k, (c + 5) * k, 30 * k], fill=rgb('DDC8CE'))
            d.polygon([((c - 4.2) * k, 16.4 * k), (c * k, 13.8 * k), ((c + 4.2) * k, 16.4 * k), (c * k, 18.8 * k)], fill=rgb('FBF8FA'))
            d.ellipse([(c - 1.9) * k, 14.2 * k, (c + 1.9) * k, 18.2 * k], fill=rgb('8E0F22'))
            d.ellipse([(c - .9) * k, 15.2 * k, (c + .9) * k, 17.2 * k], fill=rgb('0A0406'))
            d.line([((c - 4.6) * k, 16.2 * k), (c * k, 13.4 * k), ((c + 4.6) * k, 16.0 * k)], fill=rgb('18121A'), width=int(1.1 * k), joint='curve')
            d.line([((c - 4.4 * 1) * k, (10.6 + (s < 0) * 0) * k), (c * k, 9.0 * k), ((c + 4.4) * k, 10.4 * k)], fill=rgb('3A2E36'), width=int(.9 * k), joint='curve')
        d.line([(15.2 * k, 17 * k), (14.6 * k, 24 * k), (16 * k, 25 * k), (17.6 * k, 24.2 * k)], fill=rgb('C2AEB6'), width=int(.8 * k), joint='curve')
        d.polygon([(11.6 * k, 30 * k), (14.6 * k, 28.4 * k), (16 * k, 29 * k), (17.4 * k, 28.4 * k), (20.4 * k, 30 * k), (16 * k, 33 * k)], fill=rgb('B01A30'))
        d.line([(11.8 * k, 30.1 * k), (20.2 * k, 30.1 * k)], fill=rgb('5A0B1A'), width=int(.7 * k))
    return _draw(32, 40, paint)


@plate
def mask_hollow():
    """A face with holes where eyes and a mouth would be."""
    def paint(d, k):
        d.ellipse([0, 0, 32 * k, 37 * k], fill=rgb('A8A0AC'))
        d.polygon([(2 * k, 20 * k), (30 * k, 20 * k), (22 * k, 39 * k), (10 * k, 39 * k)], fill=rgb('A8A0AC'))
        for i in range(4, 37, 5):
            w = 13 * math.sin(math.pi * (i + 4) / 46)
            d.line([((16 - w) * k, i * k), ((16 + w) * k, i * k)], fill=rgb('948C99'), width=int(k))
        for s in (-1, 1):
            c = 16 + s * 6.4
            d.ellipse([(c - 4) * k, 12 * k, (c + 4) * k, 22 * k], fill=rgb('0A080C'))
            d.polygon([((c - 2.4) * k, 20 * k), ((c + 1.8) * k, 20 * k), ((c - .4) * k, 32 * k)], fill=rgb('17131A'))
        d.ellipse([12 * k, 26 * k, 20 * k, 38 * k], fill=rgb('0A080C'))
    return _draw(32, 40, paint)


@plate
def fear_mirror():
    """A face as one's own, but dead: closed lids, a crack through it."""
    def paint(d, k):
        d.ellipse([0, 0, 32 * k, 37 * k], fill=rgb('77717C'))
        d.polygon([(2 * k, 20 * k), (30 * k, 20 * k), (22 * k, 39 * k), (10 * k, 39 * k)], fill=rgb('77717C'))
        for s in (-1, 1):
            c = 16 + s * 6.6
            d.ellipse([(c - 4.6) * k, 12 * k, (c + 4.6) * k, 21 * k], fill=rgb('56505B'))
            d.line([((c - 4) * k, 17 * k), (c * k, 18.6 * k), ((c + 4) * k, 17 * k)], fill=rgb('17141A'), width=int(1.2 * k), joint='curve')
        d.line([(11 * k, 31 * k), (21 * k, 30 * k)], fill=rgb('2A252D'), width=int(1.2 * k))
        d.line([(20 * k, 0), (17 * k, 9 * k), (21 * k, 17 * k), (18 * k, 27 * k), (22 * k, 40 * k)], fill=rgb('0C0A0D'), width=int(1.4 * k), joint='curve')
        d.line([(21 * k, 17 * k), (28 * k, 22 * k)], fill=rgb('0C0A0D'), width=int(.8 * k))
    return _draw(32, 40, paint)
