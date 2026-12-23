"""What every picture and model of the Everlasting Pathway shares: the colours, the emblem of each gate and the script nobody can read.

    from emblems import GATES, emblem, pixels, INK, glyph, script

    GATES['lead']                 its colours as hex, from its shadow to its highlight, and the light behind its leaves:
                                  .dark .deep .mid .light .shine .glow
    emblem('lead', 32)            the emblem as a lit little picture (RGBA, dark outline). Any size; 32 and 16 are meant
    emblem('lead', 32, False)     without its outline
    pixels('lead', 32)            only its shape: True where the metal is (size x size)
    mask('lead', 48)              the same with soft edges, 0..1
    glyph(ink, n, x, y, k)        letter n (0..15) of the script round (x, y), 10 units high at k 1, drawn with a broad nib
    script(ink, x, y, width, k, seed)    a line of writing from (x, y), y = its middle

lead: Saturn, tin: Venus, bronze: Jupiter, iron: Mercury, mixed: Mars, silver: Moon, gold: Sun, formless: an empty frame.
'ink' is art.Ink (../blade_of_fate/art.py). Look at them all: python3 emblems.py out.png
"""
import importlib.util
import math
import os
import sys
from collections import namedtuple

import numpy as np

HERE = os.path.dirname(os.path.abspath(__file__))


def _art():
    name = 'blade_of_fate_art'                                        # the same name kit.py borrows it under
    if name not in sys.modules:
        spec = importlib.util.spec_from_file_location(name, os.path.join(HERE, '../blade_of_fate/art.py'))
        sys.modules[name] = importlib.util.module_from_spec(spec)
        spec.loader.exec_module(sys.modules[name])
    return sys.modules[name]


art = _art()
Ink = art.Ink

INDIGO, VIOLET, LILAC, VOICE = '1A1636', '4B3B8F', 'CDBBFF', 'FFF1C9'
NIGHT, PATHWAY, RED_SCRIPT = '0B0914', 'A78BFA', 'C23A48'

Gate = namedtuple('Gate', 'dark deep mid light shine glow')
GATES = {
    'lead': Gate('23272F', '434A57', '6C7686', '9BA6B6', 'D3DBE6', 'A9B8CC'),
    'tin': Gate('5E2F44', 'A9627E', 'E9A6BE', 'F9D3DF', 'FFF3F6', 'FFC6DA'),
    'bronze': Gate('3E2413', '7E5327', 'C08A4A', 'E7BB78', 'FFE9BE', 'FFC27A'),
    'iron': Gate('24414D', '56818F', '9FD0E0', 'CDECF5', 'FFFFFF', 'B8F0FF'),
    'mixed': Gate('36100F', '762620', 'B4483C', 'E07E62', 'FFC9A6', 'FF7A5C'),
    'silver': Gate('4A5670', '8C9AB6', 'DCE6F5', 'F3F8FF', 'FFFFFF', 'C9DCFF'),
    'gold': Gate('6B4512', 'B97F21', 'F2C14A', 'FFE08A', 'FFFBE0', 'FFE9A0'),
    'formless': Gate('0B0914', '3B3558', 'CDBBFF', 'F4F0FF', 'FFFFFF', 'FFFFFF'),
}
IDS = tuple(GATES)


# ------------------------------------------------------------------ the emblems, in 32 x 32 units

def _lead(i):
    """Saturn's sickle, hanging like a weight."""
    i.line([(11.5, 3), (11.5, 24)], 3.6).line([(5, 8.6), (18.4, 8.6)], 3.4)
    i.curve([(11.5, 17.2), (15, 13.6), (20, 13), (23.6, 16), (23.4, 20.4), (20.6, 23.6), (19.4, 27), (22, 29), (25.6, 27.8)], 3.5)


def _tin(i):
    """Venus: her mirror is a flower."""
    for n in range(5):
        a = math.tau * n / 5 - math.pi / 2
        i.oval(16 + 5.3 * math.cos(a), 11 + 5.3 * math.sin(a), 4.15)
    i.oval(16, 11, 4.4)
    i.cut(i.new().oval(16, 11, 2.5))
    i.line([(16, 19), (16, 30)], 3.2).line([(10.6, 25), (21.4, 25)], 3.2)


def _bronze(i):
    """Jupiter's sign; its stem is a thunderbolt."""
    i.curve([(4.6, 9.6), (7.4, 4.6), (12.2, 4), (15, 8), (13.6, 13.4), (9.6, 17.4), (5.4, 20.4)], 3.5)
    i.line([(5, 20.6), (27.4, 20.6)], 3.5)
    i.poly([(23.6, 2.4), (17.6, 14.2), (21.2, 14.2), (17.4, 24), (21, 24), (18.6, 31), (27.6, 20.4), (23.8, 20.4), (28, 11.6), (24, 11.6), (27.4, 2.4)])


def _iron(i):
    """Mercury with wings at his temples."""
    i.oval(16, 14.4, 5.8, width=3.2)
    i.curve([(10.6, 3), (12.4, 6.9), (16, 8.2), (19.6, 6.9), (21.4, 3)], 3)
    i.line([(16, 21), (16, 30.4)], 3.2).line([(11.4, 25.6), (20.6, 25.6)], 3)
    for s in (-1, 1):
        x = lambda v: 16 + s * v
        i.poly([(x(7.2), 15.6), (x(15.2), 6.2), (x(14.6), 11.2), (x(13), 13.4), (x(13.2), 14.4), (x(11.2), 16.4), (x(11.2), 17.4), (x(8), 18.6)])


def _mixed(i):
    """Mars: a riveted shield and the spear behind it."""
    i.oval(12.6, 19.4, 8.6, width=3.3)
    i.line([(12.6, 13), (12.6, 25.8)], 2.4).line([(6.2, 19.4), (19, 19.4)], 2.4)
    i.line([(19.2, 12.8), (25.6, 6.4)], 3.4)
    i.poly([(18.4, 3), (29.4, 2.6), (29, 13.6), (25.6, 10.2), (25.2, 6.8), (21.8, 6.4)])


def _silver(i):
    """The moon round a closed eye."""
    i.oval(14.4, 16, 12.6)
    i.cut(i.new().oval(20.6, 13.6, 10.8))
    i.curve([(15, 14.4), (18.4, 17.6), (23, 18), (27.4, 14.6)], 2.3)
    for p, q in (((16.6, 17.4), (15.2, 20)), ((20.4, 19), (20.2, 22.4)), ((24.6, 18), (26, 20.8))):
        i.line([p, q], 1.9)


def _gold(i):
    """The sun: a ring, a heart and eight tongues."""
    i.oval(16, 16, 6.9, width=2.7).oval(16, 16, 2.7)
    for n in range(8):
        a, b = math.tau * n / 8, 5.4 if n % 2 else 6.9
        at = lambda r, t: (16 + r * math.cos(a + t), 16 + r * math.sin(a + t))
        i.poly([at(8.6, -.27), at(9.6 + b * .45, -.06), at(8.4 + b, .1), at(9.2 + b * .35, .2), at(8.6, .27)])


def _formless(i):
    """Only the place where a door would be."""
    i.line([(8, 29.4), (8, 12), (9.6, 6.8), (13, 3.7), (16, 2.8), (19, 3.7), (22.4, 6.8), (24, 12), (24, 29.4)], 2.7)
    i.line([(4.6, 29.6), (13, 29.6)], 2.4).line([(19, 29.6), (27.4, 29.6)], 2.4)


SHAPES = {'lead': _lead, 'tin': _tin, 'bronze': _bronze, 'iron': _iron, 'mixed': _mixed, 'silver': _silver, 'gold': _gold, 'formless': _formless}


def mask(gate, size=32):
    ink = Ink(size, units=(32, 32))
    SHAPES[gate](ink)
    return ink.mask


def pixels(gate, size=32):
    return mask(gate, size) > (.5 if size >= 24 else .42)


def emblem(gate, size=32, outline=True, glow=0.0):
    """glow: how strongly its light stands round it (0..1)."""
    g = GATES[gate]
    m = pixels(gate, size).astype(float)
    layers = [art.glow(m, size / 9, g.glow, glow)] if glow else []
    if outline:
        layers.append(art.edge(m, NIGHT, 1.0, 1))
    return art.stack(*layers, art.metal(m, *((g.dark, g.deep, g.mid, g.light, g.shine) if gate != 'formless' else (g.mid, g.light, g.shine)), r=max(.8, size / 28)))


# ------------------------------------------------------------------ the script: 16 letters, each in a box 8 wide and 10 high (y 0 = its top)
# Rings of sound, mouths, ladders and doors, written fast with a broad nib. Strokes: more than two points = a curve, one point = a dot.

GLYPHS = [
    [((5.6, .4), (2, 2.2), (1.2, 5.4), (3, 8.6), (6.4, 9.4)), ((4.6, 5),)],                                        # a voice in a hand
    [((1.4, 0), (1.4, 9.8)), ((3.4, 2), (5.2, 5), (3.4, 8)), ((5.6, .6), (7.8, 5), (5.6, 9.4))],                    # a wall and what goes through it
    [((.6, 5), (3.8, 2), (7.4, 5), (3.8, 8), (.6, 5)), ((2, 5), (6, 5))],                                           # a mouth, shut
    [((1.4, 9.8), (1.4, 2.6), (3.4, .4), (5.8, 2.4)), ((5.8, 2.4), (5.8, 9.8)), ((1.4, 4.6), (5.8, 4.6)), ((1.4, 7.4), (5.8, 7.4))],   # a ladder
    [((.8, 9.6), (.8, 3.6), (3.8, .2), (7, 3.6), (7, 9.6)), ((3.9, 6.2),)],                                          # a gate with somebody in it
    [((5.8, 7.8), (2.6, 9), (.8, 5.4), (3.4, 1.4), (6.8, 3.6), (5.4, 6.4), (3.4, 5))],                              # round and round
    [((.6, 3.6), (2.4, 1.8), (4.4, 3.4), (6.4, 5), (8, 3.2)), ((2, 8.6), (3.8, 7.2), (6, 8.6))],                    # two waves
    [((6.8, .6), (2.4, 1), (2.6, 4.4), (6, 6), (5.8, 9.2), (1, 9.4)), ((.8, 5.2), (7.4, 4.8))],                      # said twice
    [((4, 10), (4, 3.4), (1.6, 1.6), (4, 0), (6.4, 1.6), (4, 3.4)), ((1, 6.8), (7, 6.8))],                          # a key
    [((.8, .8), (7.2, .8)), ((1.6, .8), (1.4, 9.6)), ((4, .8), (4, 6.4)), ((6.4, .8), (6.8, 9.6))],                 # hanging things
    [((6.6, 2.4), (3.4, .4), (.8, 4), (2.2, 8.2), (5.8, 8.8), (7.2, 5.6)), ((4, 3.2), (4.4, 6.4))],                 # a ring that does not close
    [((.8, .2), (3.8, 4.6), (7.2, .2)), ((3.8, 4.6), (3.6, 8), (1.4, 10)), ((6.2, 7.6),)],                          # a road that forks
    [((1, .8), (6.4, 1.6), (1.6, 4.6), (6.8, 6.2), (2.4, 9.8))],                                                    # quick
    [((2.8, .4), (.4, 5), (2.8, 9.6)), ((5.2, .4), (7.6, 5), (5.2, 9.6)), ((2.2, 5), (5.8, 5))],                    # two who listen
    [((7, 0), (6.6, 6.4), (3.6, 9.2), (1, 7), (3.6, 4.8), (6.6, 6.4)), ((2.2, 1.6),)],                              # a tongue
    [((4, 0), (4, 10)), ((.8, 2.6), (4, 5), (7.2, 2.6)), ((1.6, 8), (4, 6.6), (6.4, 8))],                           # a voice with wings
]
NIB = math.radians(-38)


def stroke(ink, pts, w, fill=255):
    """A stroke of a broad nib held at NIB: thick across it, thin along it."""
    if len(pts) == 1:
        (x, y), r = pts[0], w * .62
        return ink.poly([(x, y - r), (x + r, y), (x, y + r), (x - r, y)], fill)
    pts = art.smooth(pts) if len(pts) > 2 else [tuple(np.array(pts[0], float) + (np.array(pts[1], float) - pts[0]) * t) for t in np.linspace(0, 1, 5)]
    nx, ny = math.cos(NIB) * w / 2, math.sin(NIB) * w / 2
    thin = .17 * w
    for (x0, y0), (x1, y1) in zip(pts, pts[1:]):
        ink.poly([(x0 - nx, y0 - ny), (x0 + nx, y0 + ny), (x1 + nx, y1 + ny), (x1 - nx, y1 - ny)], fill)
        long = math.hypot(x1 - x0, y1 - y0) or 1
        ox, oy = -(y1 - y0) / long * thin, (x1 - x0) / long * thin
        ink.poly([(x0 - ox, y0 - oy), (x0 + ox, y0 + oy), (x1 + ox, y1 + oy), (x1 - ox, y1 - oy)], fill)
    return ink


def glyph(ink, which, x, y, k=1.0, width=1.5, angle=0.0, fill=255):
    """A letter round (x, y); angle in degrees, clockwise; width: how broad the nib is."""
    c, s = math.cos(math.radians(angle)), math.sin(math.radians(angle))
    for line in GLYPHS[which % len(GLYPHS)]:
        pts = [((a - 4) * k, (b - 5) * k) for a, b in line]
        stroke(ink, [(x + a * c - b * s, y + a * s + b * c) for a, b in pts], width * k, fill)
    return ink


def words(seed, count):
    """Letter numbers with -1 for the spaces, never the same letter twice in a row."""
    rnd, out, left = np.random.RandomState(seed), [], 0
    while len(out) < count:
        if left == 0 and out:
            out.append(-1)
        left = left or rnd.randint(2, 6)
        n = rnd.randint(len(GLYPHS))
        out.append(n if not out or n != out[-1] else (n + 5) % len(GLYPHS))
        left -= 1
    return out[:count] if out[count - 1] >= 0 else out[:count - 1] + [3]


def script(ink, x, y, width, k=1.0, seed=0, nib=1.5, uneven=.7, fill=255):
    """One line of writing 'width' long, fitted: some letters stand higher, some have a tail."""
    step = 9.4 * k
    n = max(1, round(width / step))
    step = width / n
    rnd = np.random.RandomState(seed + 99)
    for i, w in enumerate(words(seed, n)):
        if w >= 0:
            glyph(ink, w, x + step * (i + .5), y + (rnd.rand() - .5) * uneven * k, k * (.92 + rnd.rand() * .16), nib, (rnd.rand() - .5) * 6, fill)
        else:
            glyph(ink, 0, x + step * (i + .5), y, 0.01, 0)
            stroke(ink, [(x + step * (i + .5), y)], nib * k, fill)
    return ink


if __name__ == '__main__':
    from PIL import Image
    out = Image.new('RGB', (8 * 150, 150 * 3 + 230), (40, 43, 52))
    for n, name in enumerate(IDS):
        for r, (size, zoom) in enumerate(((32, 4), (16, 8), (64, 2))):
            p = emblem(name, size, glow=.5 if r == 2 else 0).resize((size * zoom, size * zoom), Image.NEAREST)
            out.paste(p, (n * 150 + 11, r * 150 + 11), p)
    ink = Ink(600, 60, units=(200, 20))
    for n in range(16):
        glyph(ink, n, 8 + n * 12.2, 10, 1.25)
    p = art.flat(ink.mask, LILAC)
    out.paste(p.resize((1200, 120)), (0, 455), p.resize((1200, 120)))
    ink = script(Ink(256, 16, units=(256, 16)), 0, 8, 256, 1.15, 3)
    p = art.flat(ink.mask, VOICE).resize((1024, 64), Image.NEAREST)
    out.paste(p, (0, 595), p)
    out.save(sys.argv[1])
