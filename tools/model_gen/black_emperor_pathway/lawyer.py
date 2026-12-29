"""Shelf 'lawyer': key 1. Paper, ink and small print: the Lawyer is polite, exact and takes all the time in the world."""
import math

import numpy as np

import emblems as em
import textures as t
from kit import TAU, V, Thing, ball, frames, lathe, lerp, lid, place, polar, shelf, states, unit, word_width
from signs import book

lawyer = shelf('lawyer')

em.words_plate('sheet_objection', ('OBJECTION',), 96, 24)
em.words_plate('sheet_overruled', ('OVERRULED',), 96, 24, color='7A1F2B')
em.words_plate('sheet_your_turn', ('YOUR TURN',), 90, 20, color='CDA94E', sheet=lambda w, h: t.black_sheet(w, h, 5))
em.sheet_with('paper_strip', 64, 16, lambda img: t.ruled(img, 3, 61, 4, 14, 4, t.rgb('4A4650'), 3))


@lawyer
def reading_glass():
    """Cross-Examine: a reading glass that looks somebody over, small print swimming in its lens."""
    m = Thing('a reading glass that looks somebody over')
    c = V((0, 11, 0))
    m.ring_of('rim', c, 5.4, 1.3, 1.9, 'gold', 24, (0, 0, 1))
    m.ring_of('in', c, 4.7, .4, 2.2, 'gold_dark', 24, (0, 0, 1))
    for i in range(8):                                                   # the lens
        y = -4.4 + i * 1.257
        half = math.sqrt(max(0, 4.9 ** 2 - y * y))
        m.brick(f'g{i}', (-half, 11 + y - .63, -.15), (half, 11 + y + .63, .15), 'glass')
    for i in range(5):
        y = 11 + (i - 2) * 1.6
        half = math.sqrt(4.2 ** 2 - (y - 11) ** 2) * (.95, .7, .9, .8, .6)[i]
        m.brick(f'l{i}', (-half, y - .2, .22), (half * .8, y + .2, .4), 'ink')
    d = unit((-.72, -1, 0))
    m.slab('neck', c + d * 7.6, c + d * 5.8, 1.7, 1.7, (0, 0, -1), 'gold_dark')
    m.slab('grip', c + d * 14.4, c + d * 7.4, 2.1, 2.1, (0, 0, -1), 'wood')
    m.slab('cap', c + d * 15.2, c + d * 14.2, 2.6, 2.6, (0, 0, -1), 'gold')
    for k in (8.6, 10.8, 13):
        m.slab(f'r{k}', c + d * (k + .25), c + d * (k - .25), 2.4, 2.4, (0, 0, -1), 'gold_dark')
    m.brick('crown', (-1.6, 16.6, -.8), (1.6, 17.6, .8), 'gold')
    for x in (-1.3, 0, 1.3):
        m.fang(f's{x}', (x, 17.4, 0), (x * .15, 1, 0), 1.9 if x == 0 else 1.4, .9, 'gold', parts=1)
    return m


@lawyer
def disorder_seed():
    """The seed of Disorder that the first abilities plant: a blot of ink with one crooked tile growing out of it. Frames 0 1 2 grow."""
    def build(m, f):
        k = (.35, .7, 1.0)[f]
        ball(m, 'blot', (0, 1.6, 0), 2.9 * (1.12 - k * .12), 'ink', 8, 4, .2, 3, .62)
        for i in range(7):
            a = i / 7 + .03
            m.limb(f'r{i}', [polar(a, 1.6, 1.6), polar(a + .02, 3.4 + (i % 3) * .7 * k, .9), polar(a + .05, 4.4 + (i % 3) * 1.6 * k, .15)], .75, .12, 'ink', 5, n=3)
        top = V((.8 * k, 1.8 + 5.4 * k, 0))
        m.limb('s', [(0, 2, 0), (-.7 * k, 2 + 2.6 * k, 0), top], .55, .3, 'gold_dark', 5, n=4)
        m.tile('q', top + (0, 1.5 * k + .4, 0), 1.0 + 2.4 * k, (8, 20, 14 + 16 * k), face='@tile_wrong', rear='@tile_right', thick=.6)
        for s in (-1, 1):
            m.tile(f'l{s}', (s * 1.6 * k + top[0] * .5, 2.4 + 2.2 * k, 0), .5 + 1.0 * k, (0, 20 * s, 45 + s * 18), face='@tile_right', thick=.35)
    return frames('a seed of Disorder', 3, build)


def outcry(m, word, look, h=5.0, back='wax', sheet='paper'):
    """A jagged burst of paper with a word across it."""
    n, wide = 22, word_width(word, h) / 2
    for layer, (rx, ry, far, mat, z) in enumerate(((wide + 1.5, h * 1.6, 1.42, back, 1.0), (wide - .5, h * 1.25, 1.3, sheet, 0))):
        for i in range(n):
            a = (i + .5 * layer) / n * TAU
            d = V((math.sin(a) * rx, math.cos(a) * ry * 1.25, 0))
            k = far * (1 + .1 * math.sin(i * 2.3 + layer)) * (1 if i % 2 else .86)
            m.ray(f'b{layer}{i}', V((0, 12, z)) + d * .55, V((0, 12, z)) + d * k, 4.6 + 3.4 * abs(math.cos(a)), mat, .6)
        oval_plate(m, f'c{layer}', (0, 12, z), rx, ry, .9, mat)
    m.words('w', word, (0, 12, -1.0), h, look, 1.3)


def oval_plate(m, name, c, rx, ry, thick, look, rows=8):
    """An oval standing upright, out of strips."""
    for i in range(rows):
        y0, y1 = -ry + 2 * ry * i / rows, -ry + 2 * ry * (i + 1) / rows
        half = rx * math.sqrt(max(0, 1 - ((y0 + y1) / 2 / ry) ** 2))
        m.brick(f'{name}{i}', (c[0] - half, c[1] + y0, c[2] - thick / 2), (c[0] + half, c[1] + y1, c[2] + thick / 2), look)


@lawyer
def objection():
    """Objection! The word itself, on a burst of torn paper, the moment before their move would have come."""
    m = Thing('OBJECTION!')
    outcry(m, 'OBJECTION!', 'ink')
    return m


@lawyer
def overruled():
    """Said too late or too soon: a stamp that comes down on you instead."""
    m = Thing('overruled')
    half = word_width('OVERRULED', 5.2) / 2
    with m.turned(place((0, 9, 0), z=9)):
        for e, (x, y, w) in enumerate(((half + 3, 5, 1.1), (half + 1.7, 3.8, .4))):
            for s in (-1, 1):
                m.brick(f'h{e}{s}', (-x, s * y - w / 2, -.5), (x, s * y + w / 2, .5), 'ink_red')
                m.brick(f'v{e}{s}', (s * x - w / 2, -y - w / 2, -.5), (s * x + w / 2, y + w / 2, .5), 'ink_red')
        m.words('w', 'OVERRULED', (0, 0, 0), 5.2, 'ink_red', 1.0)
    return m


@lawyer
def timing_line():
    """The thin line over an enemy's head that runs out as its move comes: at the end of it one objects. Frame n: n eighths are gone."""
    def build(m, f):
        k = 1 - f / 8
        for s in (-1, 1):
            m.slab(f'e{s}', (s * 11, 2.6, 0), (s * 11, -2.6, 0), .7, .7, (0, 0, -1), 'gold')
        m.brick('rail', (-11, -.14, .1), (11, .14, .38), 'silver_dark')
        if k > 0:
            m.brick('line', (11 - 22 * k, -.55, -.4), (11, .55, .4), 'light_red' if f >= 6 else 'light_gold')
        x = 11 - 22 * k
        m.ray('p', (x, 3.9, 0), (x, .4, 0), 2.6, 'gold_bright', .7, parts=4)
        m.ray('q', (x, -3.9, 0), (x, -.4, 0), 2.6, 'gold_bright', .7, parts=4)
        for i in range(9):
            m.brick(f't{i}', (11 - 2.75 * i - .15, .9, 0), (11 - 2.75 * i + .15, 1.5 + .5 * (i % 4 == 0), .3), 'silver')
    return states('the line runs out as its move comes', 9, build)


@lawyer
def speechless():
    """Speechless: a strip of small print over the mouth, sealed with wax. Worn on the head."""
    m = Thing('a strip of paper over the mouth, sealed')
    y = -5.9                                                             # a player's head: 8 wide, its top at 0
    m.brick('front', (-4.5, y - 1.3, -4.75), (4.5, y + 1.3, -4.3), 'paper', {'north': '@paper_strip'})
    for s in (-1, 1):
        m.brick(f's{s}', (s * 4.3, y - 1.2, -4.6), (s * 4.65, y + 1.2, 2.4), 'paper', {'east': '@paper_strip', 'west': '@paper_strip'})
        m.slab(f'e{s}', (s * 4.5, y + .9, 2.2), (s * 5.2, y - .7, 4.6), 2.0, .3, (s, 0, 0), 'paper')
    with m.turned(place((0, y, -4.9), x=90)):
        lathe(m, 'wax', [(1.5, .55), (1.8, .2), (1.75, -.2)], 'wax', 10, dent=lambda i, s: 1 - .1 * (s % 3 == 0))
        lid(m, 'waxt', (0, -.2, 0), 1.7, 'wax', (0, -1, 0), 10)
        lid(m, 'waxu', (0, .55, 0), 1.5, 'wax', (0, 1, 0), 10)
    m.badge('crown', '@red_crown', (0, y, -5.35), 2.3, .4)
    return m


@lawyer
def precedent():
    """Precedent: the book falls open at the page where somebody did it first: the print of a fist. Frames 0 shut to 3 open."""
    def build(m, f):
        book(m, 'b', (0, 8, 2), 8.4, 12.4, 4.4, (0, .35, .75, 1.0)[f], left='@page', right='@page_fist')
        k = (0, .2, .7, 1.0)[f]
        m.thread('mark', [(.4, 13.8, .8), (.6, 8, -.6 - k * .4), (.9, .6 - k, -.4 - k)], .8, 'ink_red')
        for i in range(5):                                               # light that rises from the page
            m.slab(f'l{i}', (-1.8 - i * 1.3, 9 + k * (3 + i % 3 * 2.4), .2 - 3.4 * k), (-1.8 - i * 1.3, 8.8, .2 - 3.4 * k), .35, .3, (0, 0, -1), 'light_gold')
    return frames('a book of precedents', 4, build)


@lawyer
def paper_fist():
    """The blow that goes out with Precedent: a fist made of pages. Fly it forward (its knuckles are its front)."""
    m = Thing('a fist of folded pages')
    m.fist('f', (0, 8, 4.2), (0, 0, -1), (0, -1, 0), 14, 'ruled_paper', 1.0, nail=None, deep=.44)
    m.limb('w', [(0, 8, 11), (0, 8, 4)], 3.4, 2.9, 'paper', 8, n=3)
    for i in range(3):
        m.ring_of(f'c{i}', (0, 8, 5.6 + i * 2.2), 3.3 + i * .3, .5, 1.1, 'gold' if i == 1 else 'paper_edge', 12, (0, 0, 1))
    rnd = np.random.RandomState(5)
    for i in range(9):                                                   # pages torn off by its speed
        at = V(((rnd.rand() - .5) * 11, 8 + (rnd.rand() - .5) * 11, 9 + rnd.rand() * 10))
        with m.turned(place(tuple(at), x=rnd.rand() * 90 - 45, y=rnd.rand() * 120 - 60, z=rnd.rand() * 90)):
            m.panel(f'p{i}', (0, 0, 0), (0, 1, 0), (0, 0, -1), 2.8, 3.8, '@page_script', '@page_script')
    return m


def sleeve(m, name, wrist, elbow, w, look='robe', cuff='glove'):
    """A black sleeve with a white cuff."""
    wrist, elbow = V(wrist, float), V(elbow, float)
    d = unit(elbow - wrist)
    m.limb(name, [wrist + d * w * .55, lerp(wrist, elbow, .55), elbow], w * .72, w * 1.02, look, 8, n=3)
    m.limb(name + 'c', [wrist - d * w * .1, wrist + d * w * .8], w * .62, w * .66, cuff, 8)
    m.stud(name + 'k', wrist + d * w * .4 + unit(np.cross(d, (.2, 1, .1))) * w * .64, w * .16, 'gold')


@lawyer
def after_you():
    """After you: a white-gloved hand that shows the way, politely. Frames 0 raised, 1 sweeping, 2 held out."""
    def build(m, f):
        wrist = V(((-3, 1.2, 4.4)[f], (15, 11.5, 9)[f], (-3, -6, -6)[f]), float)
        way = ((.25, 1, -.3), (.75, .35, -.9), (1, -.12, -.55))[f]
        palm = ((.2, .1, -1), (-.1, .7, -.8), (-.05, 1, -.25))[f]
        elbow = V(((-7, 5.4, 2), (-5.6, 7, 3), (-5, 7.4, 3.4))[f], float)
        m.fist('h', wrist, way, palm, 8.4, 'glove', .12, spread=.5, nail=None, deep=.26)
        for i in range(3):                                               # the seams on its back
            b = -unit(palm)
            d = unit(way)
            side = unit(np.cross(d, unit(palm)))
            at = wrist + d * 1.4 + side * (i - 1) * 1.1 + b * 1.05
            m.slab(f's{i}', at + d * 2.2, at, .28, .3, b, 'glove_shade')
        sleeve(m, 'a', wrist, elbow, 3.6)
    return frames('after you', 3, build)


@lawyer
def your_turn():
    """Over the head of whoever may move now. It hangs over nobody else."""
    m = Thing('whose turn it is')
    m.brick('plate', (-10.4, 2, -.5), (10.4, 6.6, .5), 'black_stone', {'north': '@sheet_your_turn', 'south': '@sheet_your_turn'})
    for s in (-1, 1):
        m.brick(f'h{s}', (-11, 4.3 + s * 2.5 - .35, -.8), (11, 4.3 + s * 2.5 + .35, .8), 'gold')
        m.brick(f'v{s}', (s * 10.7 - .35, 1.6, -.8), (s * 10.7 + .35, 7, .8), 'gold')
    m.ray('arrow', (0, 1.6, 0), (0, -2.6, 0), 6.4, 'gold', 1.0, parts=6)
    return m


@lawyer
def queue_ticket():
    """The ticket of the queue: who is next, from 1 to 9. Frame n = the number n + 1."""
    def build(m, f):
        for i in range(8):                                               # a ticket with a torn lower edge
            m.brick(f'p{i}', (4 - i, .8 + .7 * (i % 2), -.25), (3 - i, 10, .25), 'paper')
        m.brick('band', (-4.1, 8.4, -.4), (4.1, 10.4, .4), 'ink_red')
        m.ring_of('hole', (0, 9.4, -.45), .7, .3, .2, 'paper', 8, (0, 0, 1))
        m.words('n', str(f + 1), (0, 4.9, -.35), 5.4, 'ink', .4)
        m.words('m', str(f + 1), (0, 4.9, .35), 5.4, 'ink', .4)
    return states('a ticket of the queue', 9, build)


@lawyer
def turn_glass():
    """The little sandglass of a turn: four seconds, or one move. Frames 0 full to 4 run out."""
    def build(m, f):
        k = f / 4
        for y, s in ((.6, 1), (12.4, -1)):
            lathe(m, f'l{y}', [(4.2, y + .6), (4.4, y), (4.2, y - .6)], 'gold', 10)
            lid(m, f'u{y}', (0, y + .6, 0), 4.2, 'gold', segs=10)
            lid(m, f'd{y}', (0, y - .6, 0), 4.2, 'gold_dark', (0, -1, 0), 10)
        for i in range(4):
            p = polar(i / 4 + .12, 3.7)
            m.slab(f'p{i}', p + (0, 12, 0), p + (0, 1, 0), .6, .6, (0, 0, -1), 'gold_dark')
        lathe(m, 'sand', [(2.6 * (1 - k) ** .5 + .12, 7.2 + 3.6 * (1 - k)), (.35, 6.9)], 'gold_bright', 8)
        lid(m, 'sandt', (0, 7.2 + 3.6 * (1 - k), 0), 2.6 * (1 - k) ** .5 + .12, 'gold_bright', segs=8)
        lathe(m, 'heap', [(.3, 1.5 + 3.4 * k), (2.7 * max(.1, k) ** .5, 1.2)], 'gold_bright', 8)
        m.slab('fall', (0, 7, 0), (0, 1.6, 0), .25 if 0 < f < 4 else .03, .25, (0, 0, -1), 'gold_bright')
        lathe(m, 'glass', [(2.9, 11.8), (3.1, 10), (2.0, 8), (.6, 6.6), (2.0, 5.2), (3.1, 3.2), (2.9, 1.2)], 'glass', 8)
    return frames('four seconds of sand', 5, build)


@lawyer
def doubt():
    """Reasonable Doubt: a question mark of ink and smoke over the head of whoever is no longer sure. Frames 0 1 sway."""
    def build(m, f):
        s = (-.5, .5)[f]
        pts = [(3.4 + s * .4, 10.4, 0), (3.2 + s * .6, 13.4, 0), (s, 15, 0), (-3.2 + s, 13.6, 0), (-3 + s * .7, 10.6, 0), (-.4 + s * .4, 8.2, 0), (0, 5.4, 0)]
        m.limb('q', pts, .9, 1.15, 'ink', 7, n=12)
        m.limb('g', [V(p) + (0, 0, -.75) for p in pts], .28, .4, 'gold', 4, n=12)
        ball(m, 'dot', (0, 2.4, 0), 1.35, 'ink', 8, 4)
        ball(m, 'dotg', (0, 2.4, -.7), .75, 'gold', 6, 3)
        for i in range(6):
            a = i / 6 + f * .05
            ball(m, f'c{i}', tuple(polar(a, 4.6 + (i % 2), 6 + (i * 5) % 9 + s)), 1.4 + .5 * (i % 3), 'smoke', 6, 3, .2, i)
    return frames('were you even there', 2, build)


@lawyer
def outline():
    """Where he was a moment ago: a broken line on the air, the shape of a man, and nobody in it."""
    m = Thing('the outline of somebody who was perhaps never there')
    half = [(0, 32.5), (3.2, 31.8), (4.4, 29), (4.2, 26), (2.4, 24.2), (3.6, 23.6), (7.4, 22.6), (8.6, 20), (8.8, 11.6), (6.6, 10.8), (5.6, 17.6), (5.2, 11), (5.0, .4), (1.2, .2), (.6, 10)]
    for s in (-1, 1):
        far = [0.0]
        for a, b in zip(half, half[1:]):
            far.append(far[-1] + math.hypot(b[0] - a[0], b[1] - a[1]))
        n = 34
        for i in range(n):
            a, b = far[-1] * i / n, far[-1] * (i + .58) / n
            p, q = (V((s * np.interp(x, far, [h[0] for h in half]), np.interp(x, far, [h[1] for h in half]), 0)) for x in (a, b))
            m.slab(f'd{s}{i}', p, q, .75, .5, (0, 0, -1), 'paper' if i % 3 else 'gold')
    return m


@lawyer
def gavel():
    """The gavel, remade from the old pathway's: ebony, tarnished rings, a crown on its face. Grip at (8, 2, 8); it strikes to the front."""
    m = Thing('a gavel of black wood and tarnished gold')
    lathe(m, 'grip', [(.95, 21), (.8, 15), (1.05, 8), (.85, 4), (1.3, 1.4), (1.0, .4)], 'wood', 8)
    lid(m, 'under', (0, .4, 0), 1.0, 'gold_dark', (0, -1, 0), 8)
    for y, r in ((20.4, 1.35), (13.4, 1.15), (3.4, 1.25)):
        m.ring_of(f'r{y}', (0, y, 0), r, .8, .5, 'gold', 10)
    with m.turned(place((0, 24, 0), x=-90)):
        rows = [(3.1, 7.6), (3.7, 7.0), (3.7, 5.2), (3.1, 4.6), (3.0, 1.6), (3.35, 1.0), (3.35, -1.0), (3.0, -1.6), (3.1, -4.6), (3.7, -5.2), (3.7, -7.0), (3.1, -7.6)]
        looks = ('gold_dark', 'gold', 'gold_dark', 'black_iron', 'gold_dark', 'gold', 'gold_dark', 'black_iron', 'gold_dark', 'gold', 'gold_dark')
        for i, look in enumerate(looks):
            lathe(m, f'h{i}', rows[i:i + 2], look, 12)
        lid(m, 'fa', (0, 7.6, 0), 3.1, 'wood', segs=12)
        lid(m, 'fb', (0, -7.6, 0), 3.1, 'wood', (0, -1, 0), 12)
    m.badge('sign', '@gold_crown', (0, 24, -7.75), 3.8, .5)
    return m


@lawyer
def sound_block():
    """What the gavel strikes: a round block of black wood that rings. Frames 0 1: the ring of the blow goes out."""
    def build(m, f):
        lathe(m, 'b', [(5.4, 2.2), (5.8, 1.7), (5.8, .7), (6.4, 0)], 'wood', 14)
        lid(m, 't', (0, 2.2, 0), 5.4, 'black_iron', segs=14)
        m.ring_of('g', (0, 2.25, 0), 4.4, .5, .4, 'gold', 20)
        r = (6.6, 14)[f]
        for i in range(24):
            a, b = (i + .1) / 24, (i + .7) / 24
            m.slab(f'w{i}', polar(a, r, 1), polar(b, r, 1), (.9, .35)[f], .3, (0, 1, 0), 'light_gold')
    return frames('a block for the gavel', 2, build)
