"""Pictures: verses in silver letters, the crimson signs, pencil and eraser, fur and hair, floors, cracks. Loaded by textures.py.

A new poem is one line in VERSES (what floats round whoever recites it), a new sign one more branch in glyph(...).
"""
import math

import numpy as np
from PIL import Image

from kit import CRIMSON, PENCIL, SILVER, WATER, moving, plate, shining
from moons import grid, strip
from textures import TAU, _cut, _draw, lettering, picture, ramp, rgb, soft_noise, tint

# ------------------------------------------------------------------ the poems

VERSES = {                                                             # poem: the lines that float round the one who recites it (old ones, free for everybody)
    'tranquilize': ('WHEN ONCE THE SUN SINKS IN THE WEST,', "AND DEWDROPS PEARL THE EVENING'S BREAST"),
    'lullaby': ('CALM IS THE MORN WITHOUT A SOUND,', 'CALM AS TO SUIT A CALMER GRIEF'),
    'pacify': ('IT FAINTS AND WITHERS AND IS GONE.', 'IT FAINTS AND WITHERS AND IS GONE.'),
    'the_threat_of_horror': ('THE FLOWER THAT ONCE HAS BLOOMED', 'FOREVER DIES. FOREVER DIES.'),
    'agitate': ('THINGS FALL APART,', 'THE CENTRE CANNOT HOLD'),
    'elegy': ('THE PATHS OF GLORY', 'LEAD BUT TO THE GRAVE'),
    'evensong': ('SUNSET AND EVENING STAR,', 'AND ONE CLEAR CALL FOR ME'),
}
BAND = 384


def _verse(text, seed, colors=('7F8494', SILVER, 'FFFFFF')):
    """One line of a poem on a strip that goes once round: spread out so that it closes, every letter a little higher or lower."""
    from letters import LETTERS
    words = text.split(' ')
    wide = [sum(len(LETTERS[t].split()[0]) + 1 for t in w) - 1 for w in words]
    gap = max(4, (BAND - sum(wide)) // len(words))
    img = Image.new('RGBA', (BAND, 14), (0, 0, 0, 0))
    rnd, x = np.random.RandomState(seed), gap // 2
    for w, long in zip(words, wide):
        at = x
        for t in w:
            c = rgb(colors[1] if rnd.rand() > .25 else colors[2])
            lettering(img, t, at, 3 + rnd.randint(-1, 2), c, middle=False)
            at += len(LETTERS[t].split()[0]) + 1
        x += long + gap
    a = np.asarray(img).copy()                                         # the lower side of each stroke lies in shade
    up = np.roll(a[..., 3], -1, axis=0)
    a[(a[..., 3] > 0) & (up == 0), :3] = rgb(colors[0])[:3]
    return Image.fromarray(a)


for _poem, _lines in VERSES.items():
    for _i, _line in enumerate(_lines):
        def _paint(line=_line, seed=len(_line) + _i):
            return _verse(line, seed)
        _paint.__name__ = f'verse_{_poem}_{_i}'
        shining(plate(_paint))


# ------------------------------------------------------------------ the wave a line sends over the ground (it closes at its ends)

def _surf(w, h, tops, colors, foot=.85, veil=.55, foam=1.0, streaks=.35, seed=0):
    """A band that is thick at its foot and thin at its top. tops: how high it reaches at every column (0..1); colors: from the foot up; foam: how bright its upper edge is."""
    y = 1 - (np.mgrid[0:h, 0:w][0] + .5) / h                             # 0 the ground .. 1 the top
    rel = y / np.maximum(tops, .05)
    grain = soft_noise(w, h, 5, seed, wrap=True)
    a = np.where(rel <= 1, veil + (foot - veil) * (1 - rel) ** 2 - streaks * grain * rel, 0)
    line = np.exp(-((rel - .94) / .1) ** 2)
    return picture(ramp(np.clip(rel * .8 + grain * .25, 0, 1), *colors), np.clip(np.maximum(a, line * foam * (rel <= 1.02)), 0, 1))


def _turns(w, *parts):
    """A sum of waves that closes: (how many times round, how much, where it begins)."""
    x = (np.arange(w) + .5) / w * TAU
    return sum(k * np.sin(n * x + at) for n, k, at in parts)


@shining
@plate
def surf_calm():
    """Peace: water under the moon, even as breath."""
    return _surf(192, 24, .8 + _turns(192, (6, .1, 0), (12, .04, 1)), ('8E9DBD', 'BFC9DE', 'E9EEFA', 'FFFFFF'), .6, .3, .95, .3, 3)


@shining
@plate
def surf_horror():
    """What frightens: teeth."""
    x = np.arange(192)
    teeth = np.abs(((x / 192 * 24) % 1) * 2 - 1) ** 1.3
    return _surf(192, 24, .42 + .5 * teeth * (.7 + .3 * np.sin(x / 192 * TAU * 5)), ('3A0410', '8C0E26', 'D8152E', 'FF6B78'), .95, .75, 1.0, .2, 5)


@plate
def surf_death():
    """The Elegy: grave mist, and cold lights in it."""
    img = np.array(_surf(192, 24, .75 + _turns(192, (5, .12, 0), (9, .08, 2)), ('0C0D13', '1C1F2A', '3D4354', '8C97AC'), .95, .7, .55, .3, 7)).astype(float)
    rnd = np.random.RandomState(9)
    yy, xx = np.mgrid[0:24, 0:192]
    for _ in range(18):
        cx, cy = rnd.randint(4, 188), rnd.randint(7, 17)
        k = np.clip(np.exp(-(((xx - cx) ** 2 + (yy - cy) ** 2) / 3.2)), 0, 1)[..., None]
        img = img * (1 - k) + np.array([206, 224, 240, 255]) * k
    return Image.fromarray(img.astype('uint8'))


@shining
@plate
def surf_dusk():
    """The Evensong: the last light, orange at the ground and violet over it."""
    return _surf(192, 24, .82 + _turns(192, (4, .08, 0), (7, .05, 1)), ('FFD98A', 'F29A4A', 'B4567A', '6E4A8C'), .8, .4, .6, .3, 11)


# ------------------------------------------------------------------ the crimson signs

GLYPHS = 12


def glyph(d, k, i, cx, cy, s, color, w=1.0):
    """Sign number i, about 2 s high round (cx, cy): of eyes that are shut, moons, hooks and falling strokes."""
    p = lambda x, y: ((cx + x * s) * k, (cy + y * s) * k)
    ln = lambda *pts, t=1.0: d.line([p(*q) for q in pts], fill=color, width=max(1, int(w * t * k)), joint='curve')
    arc = lambda x, y, r, a, b, t=1.0, ry=None: ln(*[(x + math.cos(math.radians(q)) * r, y + math.sin(math.radians(q)) * (ry or r)) for q in np.linspace(a, b, 14)], t=t)
    dot = lambda x, y, r=.09: d.ellipse([*p(x - r, y - r), *p(x + r, y + r)], fill=color)
    if i == 0:                                                         # a shut eye over a falling line
        arc(0, -.45, .7, 15, 165, 1.2, .42)
        for x in (-.42, 0, .42):
            ln((x, -.08 + abs(x) * -.3), (x * 1.3, .18 - abs(x) * .3))
        ln((0, .3), (0, .95), t=1.3)
        dot(0, -.75)
    elif i == 1:                                                       # a crescent that holds a drop
        arc(0, 0, .8, 40, 320, 1.5)
        arc(.22, 0, .55, 60, 300, 1.0)
        dot(.42, 0, .14)
    elif i == 2:                                                       # a hook with three thorns
        ln((-.1, -.95), (-.1, .5))
        arc(.2, .5, .3, 0, 180, 1.2)
        for y in (-.6, -.2, .2):
            ln((-.1, y), (.45, y - .2))
    elif i == 3:                                                       # an eye in a triangle that hangs
        ln((-.8, -.7), (.8, -.7), (0, .9), (-.8, -.7), t=1.1)
        arc(0, -.28, .34, 0, 360, .9, .2)
        dot(0, -.28, .1)
    elif i == 4:                                                       # two moons back to back
        arc(-.5, 0, .55, -75, 75, 1.3)
        arc(.5, 0, .55, 105, 255, 1.3)
        ln((0, -.95), (0, .95))
        dot(-.62, 0)
        dot(.62, 0)
    elif i == 5:                                                       # strokes that fall like hair
        for j, x in enumerate((-.7, -.35, 0, .35, .7)):
            ln((x, -.8), (x + .08 * (j - 2), (.5, .85, .3, .95, .6)[j]), t=.9)
        ln((-.85, -.8), (.85, -.8), t=1.4)
    elif i == 6:                                                       # a spiral with a tail
        ln(*[(math.cos(q) * .13 * q / 1.6, math.sin(q) * .13 * q / 1.6) for q in np.linspace(.5, 9.5, 30)], t=1.1)
        ln((.77, -.1), (.85, .95))
    elif i == 7:                                                       # a gallows that carries a star
        ln((-.6, .95), (-.6, -.8), (.5, -.8), (.5, -.3), t=1.2)
        for q in range(4):
            a = q * math.pi / 4
            ln((.5 - math.cos(a) * .3, .1 - math.sin(a) * .3), (.5 + math.cos(a) * .3, .1 + math.sin(a) * .3), t=.8)
    elif i == 8:                                                       # a mouth sewn shut
        arc(0, 0, .85, 0, 360, 1.1, .3)
        for x in (-.5, -.17, .17, .5):
            ln((x, -.5), (x, .5), t=.9)
    elif i == 9:                                                       # wave over wave
        for y in (-.6, -.05, .5):
            ln(*[(x, y + math.sin(x * 5) * .17) for x in np.linspace(-.85, .85, 18)], t=1.1)
        dot(0, -.95, .08)
    elif i == 10:                                                      # a hand of three fingers
        for x in (-.45, 0, .45):
            ln((x * .6, .25), (x, -.7 - (.2 if x == 0 else 0)), t=1.1)
        arc(0, .4, .42, 0, 360, 1.1, .3)
        dot(0, .4, .1)
    else:                                                              # a door that is only a line
        ln((-.5, .95), (-.5, -.4), t=1.1)
        arc(0, -.4, .5, 180, 360, 1.1)
        ln((.5, -.4), (.5, .95), t=1.1)
        ln((0, -.5), (0, .95), t=.8)


for _i in range(GLYPHS):
    def _paint(i=_i):
        def paint(d, k):
            glyph(d, k, i, 12, 12, 10, rgb('6E0C1D'), 3.4)
            glyph(d, k, i, 12, 12, 10, rgb(CRIMSON), 2.1)
            glyph(d, k, i, 12, 12, 10, rgb('FF9CA4'), .7)
        return _cut(_draw(24, 24, paint, big=6))
    _paint.__name__ = f'symbol_{_i}'
    shining(plate(_paint))


@shining
@plate
def symbols_ring():
    """Twelve of them in a ring between two lines, for the ground and the air."""
    def paint(d, k):
        for r, t in ((62.5, 1.2), (47, .8)):
            d.ellipse([(64 - r) * k, (64 - r) * k, (64 + r) * k, (64 + r) * k], outline=rgb(CRIMSON), width=int(t * k))
        for i in range(12):
            a = i / 12 * TAU
            glyph(d, k, i, 64 + math.sin(a) * 54.8, 64 - math.cos(a) * 54.8, 5.6, rgb('FF6A76'), 1.0)
    return _cut(_draw(128, 128, paint), 90)


@moving(4, 6)
def sword_pattern():
    """The strange patterns on the sword of bone: they run along it, one after the other they light up."""
    w, h = 16, 96

    def piece(t):
        y, x = np.mgrid[0:h, 0:w]
        base = ramp(np.clip(soft_noise(w, h, 4, 5) * .4 + np.exp(-((x - 7.5) / 3) ** 2) * .4 + .1, 0, 1), '6E644F', 'A99E86', 'DAD1BA', 'F7F2E4').astype(float)

        def paint(d, k):
            for i in range(8):
                on = max(0, 1 - 2.2 * min(abs(i / 8 - t), 1 - abs(i / 8 - t)))
                glyph(d, k, (i * 5 + 1) % GLYPHS, 8, 7 + i * 11.6, 4.8, rgb('%02X%02X%02X' % (int(70 + 160 * on), int(8 + 60 * on), int(20 + 60 * on))), 1.3)
        img = picture(base, np.ones((h, w)))
        img.alpha_composite(_draw(w, h, paint))
        return img
    return strip(6, piece)


# ------------------------------------------------------------------ the pencil

def _scrawl(w, h, seed, turns, lean=.55, dark=.8):
    """Fast strokes to and fro."""
    rnd = np.random.RandomState(seed)

    def paint(d, k):
        pts, y = [], h * .06
        for i in range(turns):
            y += h * .88 / turns
            x = w * (.06 + .1 * rnd.rand()) if i % 2 else w * (.94 - .1 * rnd.rand())
            pts.append((x * k, (y + (lean * h * .18) * (-1 if i % 2 else 1) + rnd.rand() * 2) * k))
        d.line(pts, fill=rgb('24252C', int(255 * dark)), width=int(1.3 * k), joint='curve')
        for a, b in zip(pts[::2], pts[1::2]):
            d.line([(a[0] + k, a[1] + 1.4 * k), (b[0] - k, b[1] + 1.4 * k)], fill=rgb('6B6E78', int(200 * dark)), width=int(.8 * k))
    img = np.asarray(_draw(w, h, paint)).copy()
    grain = soft_noise(w, h, 1.2, seed + 1)
    img[..., 3] = (img[..., 3] * np.clip(grain * 1.5 + .25, 0, 1)).astype(np.uint8)
    return Image.fromarray(img)


@plate
def scribble():
    return _scrawl(48, 48, 5, 15)


@plate
def scribble_wide():
    return _scrawl(96, 32, 8, 23, .8)


@plate
def scribble_thin():
    return _scrawl(48, 48, 11, 9, .7, .6)


@plate
def smudge():
    """What an eraser leaves: light streaks, and a rest of the drawing under them."""
    w, h = 64, 48
    y, x = np.mgrid[0:h, 0:w].astype(float)
    n = soft_noise(w, h, 4, 15)
    s = .5 + .5 * np.sin((y / h * 7 + x / w * 1.5 + n * .8) * TAU)
    edge = 1 - ((x / w - .5) / .5) ** 4 - ((y / h - .5) / .5) ** 4
    return picture(ramp(s * .7 + n * .3, '7E818B', 'B9BBC3', 'EDEEF1'), np.clip((s * .5 + n * .5 - .32) * edge * 1.25, 0, .82))


@plate
def pencil_note():
    """Three lines of writing that nobody can read any more, the middle one crossed out."""
    rnd = np.random.RandomState(6)

    def paint(d, k):
        for q, y in enumerate((8, 16, 24)):
            x = 4.0
            while x < 58:
                n = rnd.randint(3, 8)
                pts = [((x + i * 1.1) * k, (y + (rnd.rand() - .5) * 4.4) * k) for i in range(n)]
                d.line(pts, fill=rgb('3A3C45'), width=int(.8 * k), joint='curve')
                x += n * 1.1 + 2.4
            if q == 1:
                for j in range(3):
                    d.line([(3 * k, (y - 1.6 + j * 1.6) * k), (61 * k, (y + 1.4 - j * 1.4) * k)], fill=rgb('0E0E13'), width=int(1.2 * k))
    return _draw(64, 32, paint)


@plate
def closed_eye_drawn():
    """The sign of Concealment, drawn with a pencil."""
    def paint(d, k):
        for q, (c, t) in enumerate((('9A9DA8', 2.0), ('2E3038', 1.1))):
            pts = [((24 + math.cos(a) * 19) * k, (12 + math.sin(a) * 9 + q * .3) * k) for a in np.linspace(.12, math.pi - .12, 18)]
            d.line(pts, fill=rgb(c), width=int(t * k), joint='curve')
            for a in np.linspace(.35, math.pi - .35, 6):
                p = (24 + math.cos(a) * 19, 12 + math.sin(a) * 9)
                d.line([(p[0] * k, p[1] * k), ((p[0] + math.cos(a) * 6.5) * k, (p[1] + 5.5 + math.sin(a) * 1.5) * k)], fill=rgb(c), width=int(t * .8 * k))
    return _draw(48, 32, paint)


# ------------------------------------------------------------------ fur, hair, feathers

def _tuft(w, h, seed, n, colors, bend=.2, spread=.8, root=.42):
    """A tuft of straight short hair: broad at the top, pointed at its foot."""
    rnd = np.random.RandomState(seed)

    def paint(d, k):
        for q in range(n):
            u = (q + .5) / n * 2 - 1 + (rnd.rand() - .5) * .3
            c = rgb(colors[min(len(colors) - 1, int(rnd.rand() ** 1.5 * len(colors)))])
            x0, x1 = w / 2 + u * w * root, w / 2 + u * w * .5 * spread + (rnd.rand() - .5) * w * bend
            y1 = h * (.98 - abs(u) * .3 - rnd.rand() * .22)
            t = w / n * 1.35
            mid = ((x0 + x1) / 2 + (rnd.rand() - .5) * w * bend * .6, h * .5)
            d.polygon([((x0 - t) * k, 0), ((x0 + t) * k, 0), ((mid[0] + t * .7) * k, mid[1] * k), (x1 * k, y1 * k), ((mid[0] - t * .7) * k, mid[1] * k)], fill=c)
    return _cut(_draw(w, h, paint))


FURS = ('030305', '08070B', '0F0D13', '1B1820', '3A3442')


@plate
def tuft():
    return _tuft(24, 24, 3, 9, FURS)


@plate
def tuft_long():
    return _tuft(24, 40, 7, 9, FURS, .26, .7)


@plate
def tuft_red():
    """Fur whose tips have been in the crimson light."""
    a = np.asarray(_tuft(24, 32, 11, 9, FURS)).copy()
    y = np.mgrid[0:32, 0:24][0] / 32
    k = np.clip((y - .5) * 1.8, 0, .85)[..., None]
    a[..., :3] = (a[..., :3] * (1 - k) + np.array(rgb('A8142A')[:3]) * k).astype(np.uint8)
    return Image.fromarray(a)


@plate
def tuft_grey():
    return _tuft(24, 32, 15, 8, ('3A3840', '5B5862', '85818C', 'B0ACB6'), .3)


def _hair(w, h, seed, n, ends=.3, colors=('020203', '08070A', '131117', '26222C', '554D5E')):
    """Long hair that runs from the top to the foot, thinner and more uneven toward its end."""
    rnd = np.random.RandomState(seed)

    def paint(d, k):
        for q in range(n):
            x, a, p = rnd.rand() * w, (.4 + rnd.rand()) * w * .05, rnd.rand() * TAU
            long = h * (1 - ends * rnd.rand())
            c = rgb(colors[min(len(colors) - 1, int(rnd.rand() ** 1.7 * len(colors)))])
            pts = [((x + math.sin(p + t * 5) * a) * k, t * long * k) for t in np.linspace(0, 1, 12)]
            d.line(pts, fill=c, width=max(1, int((.7 + rnd.rand() * .9) * k)), joint='curve')
    return _cut(_draw(w, h, paint), 90)


@plate
def hair_sheet():
    return _hair(32, 64, 21, 74)


@plate
def hair_thin():
    return _hair(32, 64, 23, 24, .5)


@plate
def hair_pale():
    return _hair(32, 64, 27, 50, .4, ('5E5A66', '86818E', 'B4AFBB', 'E3DFE7'))


@plate
def feather_pale():
    return _feather(('7A7684', 'B1ACB9', 'E4E0E8'), 5)


@plate
def feather_eagle():
    """Of an eagle that has been dead for some time."""
    return _feather(('17120F', '32281F', '5E4C38'), 7, .5, 'A8977B')


@plate
def feather_black():
    return _feather(('040406', '100E14', '2A2631'), 9)


def _feather(colors, seed, torn=.16, tip=None):
    w, h = 16, 48
    rnd = np.random.RandomState(seed)

    def paint(d, k):
        for s in (-1, 1):
            for i in range(26):
                y = h * (.05 + .82 * i / 26)
                if rnd.rand() < torn * .5:
                    continue
                long = w * .46 * math.sin(math.pi * min(1, .1 + i / 26 * .95)) ** .55 * (1 - torn * rnd.rand())
                c = colors[rnd.randint(len(colors))] if not (tip and i < 5) else tip
                d.polygon([(8 * k, (y + 3.4) * k), ((8 + s * long) * k, (y - .2) * k), ((8 + s * long * .92) * k, (y + 2.0) * k), (8 * k, (y + 6) * k)], fill=rgb(c))
        d.line([(8 * k, 2 * k), (8 * k, 47 * k)], fill=rgb(tint(colors[2], .35)), width=int(.9 * k))
    return _cut(_draw(w, h, paint))


# ------------------------------------------------------------------ cracks, scratches, prints

def _crack(w, h, seed, colors, branches=9, thick=2.2):
    rnd = np.random.RandomState(seed)

    def paint(d, k):
        def run(x, y, a, long, t, deep):
            pts = [(x, y)]
            for _ in range(int(long / 3.2)):
                a += (rnd.rand() - .5) * 1.3
                x, y = x + math.sin(a) * 3.4, y + math.cos(a) * 3.4
                pts.append((x, y))
            for c, f in zip(colors, (1.0, .55, .22)):
                d.line([(p * k, q * k) for p, q in pts], fill=rgb(c), width=max(1, int(t * f * k)), joint='curve')
            if deep:
                for _ in range(deep):
                    p = pts[rnd.randint(len(pts))]
                    run(p[0], p[1], a + (rnd.rand() - .5) * 2.6, long * .42, t * .6, deep - 1 if deep < 3 else 1)
        for i in range(branches):
            run(w / 2, h / 2, i / branches * TAU + rnd.rand() * .4, w * .42 * (.7 + .5 * rnd.rand()), thick, 2)
    return _cut(_draw(w, h, paint), 90)


@shining
@plate
def soul_crack():
    """The crack in a soul: silver, with crimson at its heart."""
    return _crack(48, 48, 5, ('5E5A66', 'E6E1EA', CRIMSON), 6, 2.6)


@plate
def ill_ground():
    """Ground on which everything goes wrong: cracks that run from a crooked black star."""
    img = _crack(128, 128, 9, ('2E0710', '08060A', '000000'), 11, 3.4)
    n = soft_noise(128, 128, 12, 10)
    _, _, r, a = grid(128)
    haze = picture(ramp(n, '060407', '12080C', '2A0D16'), np.clip((1 - r) * 2 - .1, 0, 1) * np.clip(n * 1.3 - .1, 0, 1) * .8)
    haze.alpha_composite(img)

    def paint(d, k):
        pts = []
        for i in range(10):
            q, b = (24 if i % 2 == 0 else 9) * (1 + .22 * math.sin(i * 2.3)), i / 10 * TAU + .1 * math.sin(i * 1.7)
            pts.append(((64 + math.sin(b) * q) * k, (64 - math.cos(b) * q) * k))
        d.polygon(pts, fill=rgb('050406'), outline=rgb('8E3A5C'), width=int(1.6 * k))
    haze.alpha_composite(_draw(128, 128, paint))
    return haze


@shining
@plate
def claw_marks():
    """Three scratches out of nowhere."""
    def paint(d, k):
        for i in range(3):
            x = 9 + i * 11
            pts = [(x + 5, 1), (x + 2.4, 22), (x - 4, 47)]
            for c, t in (('4A0814', 3.4), (CRIMSON, 2.0), ('FFC2C0', .7)):
                for q in range(16):
                    s0, s1 = q / 16, (q + 1) / 16
                    p = lambda s: ((pts[0][0] * (1 - s) ** 2 + 2 * pts[1][0] * s * (1 - s) + pts[2][0] * s * s) * k, (pts[0][1] * (1 - s) ** 2 + 2 * pts[1][1] * s * (1 - s) + pts[2][1] * s * s) * k)
                    d.line([p(s0), p(s1)], fill=rgb(c), width=max(1, int(t * math.sin(math.pi * (q + .7) / 16.6) ** .6 * k)))
    return _cut(_draw(40, 48, paint))


def _print(kind, look, back=None):
    def paint(d, k):
        e = lambda x, y, a, b: d.ellipse([(x - a) * k, (y - b) * k, (x + a) * k, (y + b) * k], fill=rgb(look))
        if kind == 'foot':                                             # a bare foot: sole, heel, five toes
            e(8, 21, 3.4, 5.6)
            e(8.2, 13, 4.2, 5.2)
            for i, (x, y, r) in enumerate(((4.4, 6.4, 1.8), (7.0, 4.8, 1.4), (9.2, 5.0, 1.25), (11.1, 6.2, 1.1), (12.5, 8.0, .95))):
                e(x, y, r, r * 1.15)
        elif kind == 'paw':
            e(16, 21, 7, 5.6)
            for x, y in ((6.4, 13.4), (12.4, 8.4), (19.6, 8.4), (25.6, 13.4)):
                e(x, y, 2.9, 3.8)
                d.polygon([((x - 1.1) * k, (y - 4) * k), ((x + 1.1) * k, (y - 4) * k), (x * k, (y - 8) * k)], fill=rgb(look))
        elif kind == 'hoof':
            d.arc([5 * k, 4 * k, 27 * k, 30 * k], 125, 415, fill=rgb(look), width=int(5 * k))
        else:                                                          # a hand
            e(16, 21, 6.4, 7)
            for i, (x, y, a) in enumerate(((5.0, 17.6, -62), (9.0, 7.6, -18), (14.6, 4.4, -4), (20.2, 5.4, 9), (25.0, 9.4, 26))):
                q = math.radians(a)
                for s in np.linspace(0, 1, 8):
                    e(x + (16 - x) * s * .55, y + (20 - y) * s * .8, 1.9, 1.9)
    w, h = {'foot': (16, 28)}.get(kind, (32, 32))
    return _cut(_draw(w, h, paint))


@plate
def footprint_wet():
    return _print('foot', WATER)


@plate
def paw_print():
    return _print('paw', '08070A')


@shining
@plate
def hoof_print():
    return _print('hoof', 'A8142A')


@plate
def hand_print():
    return _print('hand', '0A080C')


@shining
@plate
def hand_print_red():
    return _print('hand', 'B8172D')


# ------------------------------------------------------------------ floors

@plate
def floor_calm():
    """The calm water of a Night Domain on the ground: silver rings on black."""
    w = 160
    _, _, r, a = grid(w)
    n = soft_noise(w, w, 20, 5)
    rings = sum(np.exp(-((r - q - (n - .5) * .02) / .006) ** 2) * s for q, s in ((.24, .7), (.44, .55), (.62, .5), (.79, .6), (.95, 1.0)))
    c = ramp(np.clip(n * .25, 0, 1), '040408', WATER, '1A1820').astype(float)
    c = c + (np.array(rgb(SILVER)[:3]) - c) * np.clip(rings, 0, 1)[..., None]
    return picture(c, np.where(r < .97, np.clip(.72 + rings * .3, 0, 1), 0))


@plate
def floor_black():
    """The black water of a Night Domain: crimson lines that turn inward."""
    w = 160
    _, _, r, a = grid(w)
    n = soft_noise(w, w, 18, 7)
    arms = (.5 + .5 * np.cos((a * 5 + 1.6 * np.log(r + .1)) * TAU + n * 3)) ** 18 * np.clip(r * 1.6 - .1, 0, 1)
    shore = np.exp(-((r - .945 - (n - .5) * .05) / .016) ** 2)
    c = ramp(np.clip(n * .3, 0, 1), '020204', WATER, '1C1820').astype(float)
    k = np.clip(arms * .85 + shore, 0, 1)[..., None]
    c = c + (ramp(np.clip(shore + arms * .5, 0, 1), '7E0F22', CRIMSON, 'FF7480') - c) * k
    return picture(c, np.where(r + (n - .5) * .05 < .965, np.clip(.78 + k[..., 0] * .2, 0, 1), 0))


@shining
@plate
def ring_silver():
    """How far a poem can be heard: two thin rings and between them strokes as of letters."""
    w = 160
    _, _, r, a = grid(w)
    line = np.exp(-((r - .965) / .008) ** 2) + np.exp(-((r - .885) / .005) ** 2) * .8
    rnd = np.random.RandomState(3)
    marks = np.zeros_like(r)
    for i in range(96):
        if rnd.rand() < .24:
            continue
        near = np.abs(((a - i / 96 + .5) % 1) - .5) * TAU * .925
        marks = np.maximum(marks, (near < .006 + .008 * rnd.rand()) * (np.abs(r - .925) < .012 + .02 * rnd.rand()))
    k = np.clip(line + marks, 0, 1)
    return picture(ramp(k, '7F8494', SILVER, 'FFFFFF'), k * .95)


@plate
def grass_dead():
    """Where the wolf has walked: the grass is grey."""
    w = 64
    rnd = np.random.RandomState(8)

    def paint(d, k):
        for _ in range(420):
            q, a = abs(rnd.randn()) * .36 * 32, rnd.rand() * TAU
            x, y, b, h = 32 + math.cos(a) * q, 32 + math.sin(a) * q, rnd.rand() * TAU, 2 + 3.4 * rnd.rand()
            d.line([(x * k, y * k), ((x + math.cos(b) * h) * k, (y + math.sin(b) * h) * k)], fill=rgb(('4C4A4C', '6E6C6E', '918E90', 'B6B3B4')[rnd.randint(4)]), width=int(.9 * k))
    return _cut(_draw(w, w, paint))


@plate
def hole_paper():
    """The ground where it has been rubbed out: the paper under it, the edge of the drawing, streaks of the eraser. Its middle is empty."""
    w = 128
    y, x = np.mgrid[0:w, 0:w] + .5
    d = np.maximum(abs(x - 64), abs(y - 64)) / 64
    n, s = soft_noise(w, w, 9, 3), soft_noise(w, w, 2, 4)
    streak = .5 + .5 * np.sin(((x + y * .6) / 13 + n * 1.2) * TAU)
    edge = d + (n - .5) * .16
    ring = np.exp(-((edge - .82) / .022) ** 2)
    a = np.clip((1 - np.abs(edge - .86) / .14) * (streak * .5 + s * .6), 0, 1) * (d > .74)
    return picture(ramp(np.clip(streak * .5 + s * .5 - ring * .9, 0, 1), '26272E', '6E717C', 'B6B8C0', 'EDEDF0'), np.clip(a + ring, 0, 1) * (d < .99))


@shining
@plate
def seal_night():
    """The sacred emblem of the night on the ground: a half moon in a ring, and five points round it."""
    def paint(d, k):
        red, pale = rgb(CRIMSON), rgb('FF9098')
        for r, t in ((62, 1.6), (57, .7), (30, .9)):
            d.ellipse([(64 - r) * k, (64 - r) * k, (64 + r) * k, (64 + r) * k], outline=red, width=int(t * k))
        d.pieslice([42 * k, 42 * k, 86 * k, 86 * k], 90, 270, fill=red)
        d.arc([42 * k, 42 * k, 86 * k, 86 * k], 0, 360, fill=pale, width=int(1.2 * k))
        for i in range(5):
            a = i / 5 * TAU
            x, y = 64 + math.sin(a) * 43.5, 64 - math.cos(a) * 43.5
            d.ellipse([(x - 6.4) * k, (y - 6.4) * k, (x + 6.4) * k, (y + 6.4) * k], outline=pale, width=int(.9 * k))
            for q in range(4):
                b = q / 4 * TAU
                d.polygon([((x + math.sin(b) * 5) * k, (y - math.cos(b) * 5) * k), ((x + math.sin(b + .8) * 1.5) * k, (y - math.cos(b + .8) * 1.5) * k), (x * k, y * k),
                           ((x + math.sin(b - .8) * 1.5) * k, (y - math.cos(b - .8) * 1.5) * k)], fill=red)
            c, e = a + TAU / 10, a - TAU / 10
            d.line([((64 + math.sin(e) * 57) * k, (64 - math.cos(e) * 57) * k), ((64 + math.sin(e) * 30) * k, (64 - math.cos(e) * 30) * k)], fill=red, width=int(.7 * k))
    return _cut(_draw(128, 128, paint), 90)


@shining
@plate
def lily_petal():
    def paint(d, k):
        d.polygon([(8 * k, 0), (13.6 * k, 12 * k), (14.4 * k, 22 * k), (10.4 * k, 31 * k), (8 * k, 32 * k), (5.6 * k, 31 * k), (1.6 * k, 22 * k), (2.4 * k, 12 * k)], fill=rgb('CFC9D6'))
        d.polygon([(8 * k, 1.4 * k), (12 * k, 13 * k), (12.4 * k, 22 * k), (8 * k, 30 * k), (3.6 * k, 22 * k), (4 * k, 13 * k)], fill=rgb('F3EFF5'))
        d.line([(8 * k, 2 * k), (8 * k, 31 * k)], fill=rgb('B9B1C2'), width=int(.8 * k))
    return _cut(_draw(16, 32, paint))


def _petal(outer, inner, vein):
    def paint(d, k):
        d.polygon([(8 * k, .4 * k), (11.6 * k, 2.4 * k), (15.4 * k, 9 * k), (15 * k, 16 * k), (10 * k, 23.6 * k), (6 * k, 23.6 * k), (1 * k, 16 * k), (.6 * k, 9 * k), (4.4 * k, 2.4 * k)], fill=rgb(outer))
        d.polygon([(8 * k, 2.4 * k), (12.6 * k, 9 * k), (12 * k, 15 * k), (8 * k, 22 * k), (4 * k, 15 * k), (3.4 * k, 9 * k)], fill=rgb(inner))
        for x in (-3, 0, 3):
            d.line([(8 * k, 23 * k), ((8 + x) * k, 5 * k)], fill=rgb(vein), width=int(.6 * k))
    return _cut(_draw(16, 24, paint))


@plate
def petal_red():
    return _petal('8E0F22', CRIMSON, '5A0716')


@plate
def petal_withered():
    return _petal('1E1315', '4A3135', '0E090A')


@plate
def leaf_dark():
    return _petal('14160F', '2B3020', '0A0B07')


@shining
@plate
def bolt_red():
    """A lightning bolt, crimson round a white heart."""
    rnd = np.random.RandomState(4)

    def paint(d, k):
        def run(x, y, y1, t, drift):
            pts = [(x, y)]
            while y < y1:
                y += 4 + rnd.rand() * 5
                x += (rnd.rand() - .5) * 11 + drift
                pts.append((min(29, max(3, x)), y))
            for c, f in (('8E0F22', 1.0), (CRIMSON, .7), ('FFE8E6', .3)):
                d.line([(p * k, q * k) for p, q in pts], fill=rgb(c), width=max(1, int(t * f * k)), joint='curve')
            return pts
        main = run(16, 0, 128, 4.6, 0)
        for i in (4, 9, 13):
            if i < len(main):
                run(*main[i], main[i][1] + 26, 2.2, (-1) ** i * 2.4)
    return _cut(_draw(32, 128, paint))


@plate
def frost_fern():
    """Ice flowers on whatever stands still."""
    rnd = np.random.RandomState(12)

    def paint(d, k):
        def fern(x, y, a, long, t, deep):
            for i in range(int(long / 2)):
                x1, y1 = x + math.sin(a) * 2, y - math.cos(a) * 2
                d.line([(x * k, y * k), (x1 * k, y1 * k)], fill=rgb(('C9D0D6', 'EDF0F3', 'FFFFFF')[rnd.randint(3)]), width=max(1, int(t * k)))
                x, y = x1, y1
                a += (rnd.rand() - .5) * .3
                if deep and i % 2:
                    for s in (-1, 1):
                        fern(x, y, a + s * .9, long * .42 * (1 - i / long), t * .7, deep - 1)
        for i in range(7):
            fern(32, 32, i / 7 * TAU, 29, 1.4, 1)
    return _cut(_draw(64, 64, paint))


@plate
def dry_ground():
    """Earth that has not seen water for a long time: plates with gaps between them."""
    w = 96
    rnd = np.random.RandomState(14)
    pts = rnd.rand(52, 2) * w
    y, x = np.mgrid[0:w, 0:w]
    d = np.sort(np.stack([np.hypot(x - p, y - q) for p, q in pts]), axis=0)
    gap = d[1] - d[0]
    _, _, r, _ = grid(w)
    t = np.where(gap < 1.6, .02, .5 + soft_noise(w, w, 5, 15) * .4 - np.exp(-gap / 2.4) * .3)
    return picture(ramp(np.clip(t, 0, 1), '1A110C', '5B4632', '8E7353', 'BCA27C'), (r + (soft_noise(w, w, 9, 16) - .5) * .2 < .92).astype(float))


@plate
def shield_dusk():
    """Evening light as a shield."""
    x, y, r, a = grid(48, 64)
    lines = .5 + .5 * np.sin((y * 5) * TAU)
    k = np.clip(1.2 - (np.abs(x) ** 3 + np.clip(y, 0, 1) ** 2 * .7), 0, 1)
    edge = np.exp(-((k - .28) / .1) ** 2)
    c = ramp(np.clip(.3 + (1 - y) * .25 + edge * .5 + lines * .08, 0, 1), '8E3C22', 'D67A3E', 'F7BD74', 'FFF0CC')
    return picture(c, np.where(k > .2, np.clip(.4 + edge * .6 + lines * .1, 0, 1), 0))


shining(shield_dusk)
