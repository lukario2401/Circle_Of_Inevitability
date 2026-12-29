"""The small pictures of the new Black Emperor models. An icon is drawn once, in 16 x 16 units, and comes in three metals:

    @icon
    def crown(k): k.poly([...])            -> the plates '@gold_crown', '@silver_crown', '@red_crown', '@ink_crown' (24 x 24, hard edges)

Tables further down (LAWS, BONDS, PAIRS, SAYINGS, DEFINITIONS): one more line is one more model, see signs.py, earl.py, entropy.py, emperor.py.
"""
import math

import textures as t
from kit import art, plate

Ink = art.Ink
ICONS = {}
METALS = {'gold': ('5C4616', t.GOLD, 'CDA94E', 'FBEFC0'), 'silver': ('4A505C', '8C93A1', t.SILVER, 'FFFFFF'), 'red': ('3A0A12', t.RED, 'B8313D', 'F2867C'),
          'ink': ('08070C', '111018', t.INK, '3A3748')}


def icon(fn):
    """Its pixels as plates, one for each metal."""
    name = fn.__name__.rstrip('_')
    ICONS[name] = fn
    for metal, colors in METALS.items():
        def made(fn=fn, colors=colors):
            k = Ink(24, 24)
            fn(k)
            return t._cut(art.metal(k.mask, *colors, r=.9), 128)
        made.__name__ = f'{metal}_{name}'
        plate(made)
    return fn


def small(name, colors, size=16):
    """An icon as a picture of another size (to lay onto a page)."""
    k = Ink(size, size)
    ICONS[name](k)
    return t._cut(art.metal(k.mask, *colors, r=.7), 110)


# ------------------------------------------------------------------ icons: this pathway's own

@icon
def crown(k):
    k.poly([(1.5, 13.5), (14.5, 13.5), (14.5, 11.2), (1.5, 11.2)])
    k.poly([(1.8, 10.4), (1, 4.6), (4.2, 8), (5, 3.4), (6.8, 7.4), (8, .8), (9.4, 7.4), (11.4, 4), (11.8, 8), (15, 5.4), (14.2, 10.4)])


@icon
def sword_bent(k):
    k.curve([(4.6, 2.2), (4.6, 7), (6.6, 10.6), (10.6, 12), (13.6, 14.6)], lambda s: 2.3 - 1.5 * s)
    k.line([(1.8, 4.4), (7.4, 4.4)], 1.3)
    k.line([(4.6, .8), (4.6, 4)], 1.4)
    k.dot(4.6, 1.2, 1.1)


@icon
def heart(k):
    k.blob([(8, 14.4), (3.4, 10), (1.4, 6.4), (2.6, 3.2), (5.4, 2.6), (8, 5), (10.6, 2.6), (13.4, 3.2), (14.6, 6.4), (12.6, 10)])


@icon
def knot(k):
    k.oval(5.6, 8, 4.2, 3, 1.5)
    k.oval(10.4, 8, 4.2, 3, 1.5)
    k.line([(1.2, 3.6), (4, 5.8)], 1.3)
    k.line([(14.8, 12.4), (12, 10.2)], 1.3)


@icon
def coin(k):
    k.oval(8, 8, 6.4, width=1.5)
    k.poly([(5, 10.4), (11, 10.4), (11.4, 6), (9.4, 7.8), (8, 5), (6.6, 7.8), (4.6, 6)])


@icon
def crack(k):
    k.line([(9.6, .8), (6.8, 5), (9.4, 7), (5.6, 11), (7.6, 12.2), (6, 15.2)], lambda s: .8 + 1.9 * math.sin(math.pi * s))


# ------------------------------------------------------------------ icons: the nine old laws

@icon
def law_down(k):
    k.line([(8, 1.2), (8, 9)], 2.2)
    k.poly([(3.6, 7.6), (12.4, 7.6), (8, 12.4)])
    k.line([(2, 14.4), (14, 14.4)], 1.3)


@icon
def law_first(k):
    k.poly([(6.8, 14.5), (6.8, 5.2), (4, 6.4), (4, 3.8), (7.8, 1.4), (10, 1.4), (10, 14.5)])
    k.line([(4, 14), (12.8, 14)], 1.4)


@icon
def law_aim(k):
    k.oval(10, 6, 4.6, width=1.2)
    k.dot(10, 6, 1.4)
    k.line([(1.4, 14.6), (9, 7)], 1.3)
    k.line([(1.4, 11.6), (1.4, 14.6), (4.4, 14.6)], 1.1)


@icon
def law_shield(k):
    k.blob([(8, 15), (3.6, 11.6), (2, 7), (2.2, 2.6), (8, 1.4), (13.8, 2.6), (14, 7), (12.4, 11.6)])
    c = k.new()
    c.line([(8, 3.4), (8, 12.6)], 1.1)
    c.line([(4, 6.4), (12, 6.4)], 1.1)
    k.cut(c)


@icon
def law_strong(k):
    k.dot(5.4, 3.4, 2.1)
    k.poly([(1.8, 14.8), (2.2, 6.2), (8.6, 6.2), (9, 14.8)])
    k.dot(12.4, 8.4, 1.3)
    k.poly([(10.6, 14.8), (10.8, 10.2), (14, 10.2), (14.2, 14.8)])


@icon
def law_elements(k):
    k.blob([(5, 1.2), (7.4, 5.2), (7.8, 9.6), (5, 11.4), (2, 9.6), (2.6, 6.4), (4.2, 5)])
    c = k.new()
    c.blob([(5, 7), (6.2, 9), (5, 10.4), (3.8, 9)])
    k.cut(c)
    k.drop(11.6, 5.6, 2.1)


@icon
def law_finders(k):
    k.arc(8, 6.4, 4.6, 4.6, 180, 360, 2.6)
    k.line([(3.4, 6.4), (3.4, 9.4)], 2.6)
    k.line([(12.6, 6.4), (12.6, 9.4)], 2.6)
    for x in (4, 8, 12):
        k.dot(x, 13.6, 1.2)


@icon
def law_rest(k):
    k.line([(1.6, 4), (1.6, 14)], 1.4)
    k.line([(1.6, 11), (14.4, 11), (14.4, 14)], 1.5)
    k.poly([(5.6, 10.2), (5.6, 7.6), (14.2, 8.2), (14.2, 10.2)])
    k.dot(3.9, 8.6, 1.5)
    k.line([(9.4, 1.4), (13, 1.4), (9.4, 5.2), (13, 5.2)], 1.0)


@icon
def law_toll(k):
    for x in (2.4, 13.6):
        k.line([(x, 2), (x, 14.6)], 1.8)
    k.line([(1, 3.2), (15, 3.2)], 1.6)
    k.oval(8, 9.6, 3.3, width=1.3)
    k.line([(8, 8.2), (8, 11)], 1.1)


# ------------------------------------------------------------------ icons: what belongs together

@icon
def hand(k):
    k.poly([(4.4, 15), (4, 8), (12, 8), (11.4, 15)])
    for x, y in ((4.8, 3.6), (7, 1.6), (9.2, 1.8), (11.3, 3.8)):
        k.line([(x, y), (x, 9)], 1.6)
    k.line([(1.8, 7.4), (4.8, 11.4)], 1.7)


@icon
def paw(k):
    k.oval(8, 11, 4.2, 3.4)
    for x, y in ((2.6, 7.2), (6, 3.6), (10, 3.6), (13.4, 7.2)):
        k.oval(x, y, 1.5, 2.1)


@icon
def star(k):
    k.poly([(8 + math.sin(i * math.pi / 5) * (7 if i % 2 == 0 else 2.8), 8.4 - math.cos(i * math.pi / 5) * (7 if i % 2 == 0 else 2.8)) for i in range(10)])


@icon
def ring(k):
    k.oval(8, 10, 4.8, width=1.7)
    k.poly([(8, .8), (11, 3.4), (8, 6), (5, 3.4)])


@icon
def body(k):
    k.dot(8, 3.4, 2.4)
    k.poly([(3, 15), (3.6, 8), (5.4, 6.6), (10.6, 6.6), (12.4, 8), (13, 15)])


@icon
def armour(k):
    k.poly([(1.4, 3.4), (5.4, 1.6), (6.6, 3.6), (9.4, 3.6), (10.6, 1.6), (14.6, 3.4), (13.8, 7), (12, 7), (12.4, 14.4), (3.6, 14.4), (4, 7), (2.2, 7)])
    c = k.new()
    c.line([(8, 5.4), (8, 13.4)], .9)
    k.cut(c)


@icon
def friends(k):
    for x in (4.6, 11.4):
        k.dot(x, 4, 2.1)
        k.poly([(x - 3, 14.6), (x - 2.4, 7), (x + 2.4, 7), (x + 3, 14.6)])
    k.line([(5, 10), (11, 10)], 1.6)


@icon
def eye(k):
    k.blob([(1, 8), (4.4, 4.4), (8, 3.4), (11.6, 4.4), (15, 8), (11.6, 11.6), (8, 12.6), (4.4, 11.6)])
    c = k.new()
    c.oval(8, 8, 3.3, width=1.2)
    k.cut(c)


@icon
def hare(k):
    k.blob([(4, 14.6), (2.6, 11.4), (5, 8.4), (9.6, 8), (13, 10.4), (13.6, 13.4), (11, 14.6)])
    k.dot(4.8, 7.6, 2.4)
    k.line([(4, 6), (2.6, 1.4)], 1.5)
    k.line([(5.6, 5.8), (6.4, 1.2)], 1.5)


@icon
def wound(k):
    for d in (0, 3.8, 7.6):
        k.line([(3 + d, 14), (5.4 + d, 2)], lambda s: .5 + 1.9 * math.sin(math.pi * s))


@icon
def cross(k):
    k.line([(8, 2), (8, 14)], 3.8)
    k.line([(2, 8), (14, 8)], 3.8)


@icon
def totem(k):
    k.poly([(5, 1.4), (11, 1.4), (11.4, 6), (15, 5), (14.4, 8.4), (11, 9.6), (10, 14.8), (6, 14.8), (5, 9.6), (1.6, 8.4), (1, 5), (4.6, 6)])
    c = k.new()
    c.dot(6.6, 4.2, .8)
    c.dot(9.4, 4.2, .8)
    k.cut(c)


# ------------------------------------------------------------------ icons: the die, and what else is drawn

@icon
def flower(k):
    for i in range(5):
        a = i * math.tau / 5
        k.oval(8 + math.sin(a) * 3.4, 6 - math.cos(a) * 3.4, 2.1)
    k.line([(8, 7), (8, 15)], 1.2)
    k.line([(8, 12.4), (11, 10.8)], 1.3)


@icon
def bird(k):
    k.blob([(1.4, 9), (5, 7), (7, 8), (12, 7), (14.6, 9.6), (11, 11.8), (6, 12)])
    k.poly([(6, 8.4), (4.4, 1.4), (11.4, 7.8)])


@icon
def glass(k):
    k.poly([(3, 1.6), (13, 1.6), (8.8, 8), (13, 14.4), (3, 14.4), (7.2, 8)])
    c = k.new()
    c.poly([(5.6, 3.2), (10.4, 3.2), (8, 6.6)])
    k.cut(c)


@icon
def turned(k):
    k.arc(8, 8, 5, 5, -60, 210, 1.7)
    k.poly([(8.2, .4), (13.4, 3.4), (8.4, 6.2)])


@icon
def rocket(k):
    for i in range(8):
        a = i * math.tau / 8
        k.line([(8 + math.sin(a) * 2, 8 - math.cos(a) * 2), (8 + math.sin(a) * 6.8, 8 - math.cos(a) * 6.8)], lambda s: .6 + s)


@icon
def twice(k):
    k.line([(1.4, 5), (6, 12)], 1.7)
    k.line([(6, 5), (1.4, 12)], 1.7)
    k.curve([(8.6, 5), (10.4, 2.6), (13.4, 3.2), (13.6, 6), (8.8, 12.4)], 1.7)
    k.line([(8.6, 12.8), (14.6, 12.8)], 1.7)


@icon
def bucket(k):
    k.poly([(2.4, 5), (13.6, 5), (11.8, 15), (4.2, 15)])
    k.arc(8, 5.4, 5, 4, 180, 360, 1.1)


@icon
def lightning(k):
    k.poly([(9.6, .6), (3.4, 9), (7.2, 9), (5.4, 15.4), (12.8, 6.4), (8.8, 6.4)])


# ------------------------------------------------------------------ tables

LAWS = (  # model, icon, the words cut into the stone
    ('law_down', 'law_down', ('WHAT GOES UP', 'MUST COME DOWN')),
    ('law_first', 'law_first', ('WHO STRIKES FIRST', 'HAS THE ADVANTAGE')),
    ('law_aim', 'law_aim', ('ARROWS FLY', 'WHERE AIMED')),
    ('law_shield', 'law_shield', ('A SHIELD PROTECTS', 'WHO IS BEHIND IT')),
    ('law_strong', 'law_strong', ('THE STRONG', 'PROTECT THE WEAK')),
    ('law_elements', 'law_elements', ('FIRE BURNS', 'WATER DROWNS')),
    ('law_finders', 'law_finders', ('FINDERS', 'KEEPERS')),
    ('law_rest', 'law_rest', ('REST HEALS',)),
    ('law_toll', 'law_toll', ('EVERYONE IS', 'FREE TO GO')),
)

BONDS = (  # model, the two things that belong together
    ('bond_servants', 'crown', 'paw'), ('bond_spell', 'hand', 'star'), ('bond_artifact', 'hand', 'ring'), ('bond_armour', 'body', 'armour'),
    ('bond_friends', 'body', 'friends'), ('bond_hunter', 'eye', 'hare'), ('bond_healing', 'wound', 'cross'), ('bond_life', 'heart', 'totem'),
)

DEFINITIONS = (  # model, its lines
    ('define_gift', ('EVERY BLOW', 'IS A GIFT')), ('define_me', ('THAT ONE IS ME',)), ('define_standins', ('THEY ARE ONLY', 'MY STAND-INS')),
    ('define_corrupted', ('THAT ONE', 'IS CORRUPTED')), ('define_loophole', ('EVERYTHING', 'IS A LOOPHOLE')), ('define_above', ('I AM ABOVE',)),
    ('define_dead', ('DEAD IS WHOEVER', 'CAN BARELY STAND')), ('define_door', ('A WALL', 'IS A DOOR')), ('define_mine', ('THIS IS MINE',)),
)

PAIRS = (  # model, the left law, the right law
    ('pair_move', ('NOBODY', 'MAY MOVE'), ('NOBODY MAY', 'STAND STILL')),
    ('pair_strike', ('NOBODY MAY', 'STRIKE THE', 'EMPEROR'), ('NOBODY MAY', 'BE IDLE')),
    ('pair_magic', ('NO MAGIC',), ('NO STEEL',)),
    ('pair_look', ('NOBODY MAY', 'LOOK AT HIM'), ('NOBODY MAY', 'LOOK AWAY')),
    ('pair_alone', ('NOBODY MAY', 'BE ALONE'), ('NOBODY MAY', 'GATHER')),
    ('pair_ground', ('NOBODY MAY', 'TOUCH THE', 'GROUND'), ('NOBODY MAY', 'LEAVE IT')),
    ('pair_wounded', ('NOBODY MAY', 'BE WOUNDED'), ('NOBODY MAY', 'BE WELL')),
    ('pair_stay', ('NOBODY', 'MAY STAY'), ('NOBODY', 'MAY GO')),
    ('pair_kneel', ('NOBODY', 'MAY KNEEL'), ('NOBODY MAY', 'STAND UPRIGHT')),
)

SAYINGS = (  # what the Beyonder mobs of this pathway say before they do it, 9 to 0
    ('say_after_you', ('AFTER YOU.',)), ('say_settle', ('LET US', 'SETTLE THIS.')), ('say_gift', ('A SMALL GIFT.',)), ('say_door', ('THE DOOR', 'IS CLOSED.')),
    ('say_nothing_wrong', ('NOTHING IS', 'WRONG WITH YOU.')), ('say_one_blow', ('ONE BLOW.',)), ('say_seat', ('HAVE A SEAT', 'FIRST.')), ('say_time', ('I HAVE TIME.',)),
    ('say_me', ('THAT ONE', 'IS ME.')), ('say_emperor', ('THE EMPEROR', 'DOES NOT DIE.')),
)


# ------------------------------------------------------------------ plates of words

def engraved(lines, w, h, color, img, top=None, step=11):
    """Lines of capitals in the middle of a picture."""
    y = (h - (len(lines) * step - 3)) // 2 if top is None else top
    for i, line in enumerate(lines):
        t.lettering(img, line, w / 2, y + i * step, color)
    return img


def width_of(lines, pad=12):
    return max(t.text_width(line) for line in lines) + pad


def _law_plate(name, lines, w=156, h=56):
    def made():
        img = t.black_sheet(w, h, len(name))
        px = img.load()
        for y in (4, h - 5):
            for x in range(6, w - 6):
                px[x, y] = t.rgb('8A6C2A')
        return engraved(lines, w, h, t.rgb('CDA94E'), img)
    made.__name__ = 'words_' + name
    plate(made)


for _name, _, _lines in LAWS:
    _law_plate(_name, _lines)


def _pair_plate(name, side, lines, w=112, h=168):
    """One of two laws that contradict each other, cut into its stone: the left one in gold, the right one in silver."""
    def made():
        img = t.black_sheet(w, h, len(name) + side)
        color = t.rgb('CDA94E') if side == 0 else t.rgb(t.SILVER)
        engraved(lines, w, h, color, img, top=34, step=14)
        t.ruled(img, 14, w - 14, 98, h - 16, 6, t.rgb('5C4616') if side == 0 else t.rgb('4A505C'), len(name) * 3 + side)
        return img
    made.__name__ = f'{name}_{"lr"[side]}'
    plate(made)


for _name, _left, _right in PAIRS:
    _pair_plate(_name, 0, _left)
    _pair_plate(_name, 1, _right)


def _saying_plate(name, lines):
    def made():
        w, h = width_of(lines, 14), len(lines) * 11 + 9
        return engraved(lines, w, h, t.rgb(t.INK), t.paper_sheet(w, h, len(name)))
    made.__name__ = 'words_' + name
    plate(made)


for _name, _lines in SAYINGS:
    _saying_plate(_name, _lines)


def words_plate(name, lines, w, h, color=t.INK, sheet=None, top=None, step=11, under=None):
    """A plate '@name' with lines of capitals; sheet: a function (w, h) -> picture; under(img): drawn before the words."""
    if width_of(lines, 4) > w:
        raise ValueError(f'{name}: {lines} is wider than its plate')

    def made():
        img = (sheet or (lambda a, b: t.paper_sheet(a, b, len(name))))(w, h)
        if under:
            under(img)
        return engraved(lines, w, h, t.rgb(color), img, top, step)
    made.__name__ = name
    return plate(made)


def sheet_with(name, w, h, draw, sheet=None):
    """A plate '@name': paper (or another sheet) with something drawn on it by draw(img)."""
    def made():
        img = (sheet or (lambda a, b: t.paper_sheet(a, b, len(name))))(w, h)
        return draw(img) or img
    made.__name__ = name
    return plate(made)
