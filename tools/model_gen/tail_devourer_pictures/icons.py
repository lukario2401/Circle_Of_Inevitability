"""The wheel pictures of the Tail Devourer pathway, its HUD icon and the small counters beside the hotbar.

python3 tools/model_gen/tail_devourer_pictures/icons.py src/main/resources/assets/circle_of_inevitability [folder for a contact sheet]

  textures/gui/ability_menus/tail_devourer/KEY.png    32x32, one per wheel entry (KEY as in TailDevourer.java), on a bitten plate
                                                      (brush.frame): worn enamel for the Tramp, copper for the Chef, and a rim that has
                                                      grown teeth for key 7. rule_ID, concept_ID: the choices inside Eat a Rule, the
                                                      drawings of pictures.py on such a plate
  textures/gui/pathway_icons/tail_devourer.png        16x16, the taotie mask

To add one: a function under @wheel(GROUND) named as the entry's key; new() gives an empty Ink in 16 x 16 units and the function returns
the layers, the lowest first (over(...) gives a thing its own dark line). The bite is at the upper right: keep the drawing out of it.
"""
import os
import sys

import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
if HERE not in sys.path:
    sys.path.insert(0, HERE)

from brush import *  # noqa: E402,F403
from brush import (BONE, CLOTH, COPPER, COS, FLAME, GOLD, GUM, IRON, LEAF, MEAT, NIGHT, RAG, ROAST, SEA, SICK, SIN, SKIN, STONE, TAU, VIOLET, VOID, WINE, WOOD, Ink,  # noqa: E402
                   alpha, around, bent_arrow, bolt, bone, both, drumstick, figure, fire, fist, flat, fork, frame, glass, graded, grid, halo, inside, jaws, knife, lit,
                   maw, oil, over, picture, plate, ramp, scallops, shot, smooth, spoon, stack, star, steam, swirl, tooth, turned, under, without)

# each wheel's ground: (its middle, its edge)
DUST, MOUTH, LINEN, KITCHEN = ('5E463C', '1A0F0E'), ('5C2032', '15070D'), ('54344A', '150A12'), ('74401F', '1D0C07')
THROAT, DEEP, NOTHING = ('46183A', '0D050B'), ('1F4650', '070C12'), ('3A0F20', '050206')
WORN = ('33191A', '633036', '8E4E50', 'C8948C')           # the enamel of the Tramp's plate
RIMS = {DUST: WORN, KITCHEN: COPPER}

WHEEL = {}


def add(name, ground, fn):
    def draw():
        layers = fn(lambda: Ink(32))
        art = layers if isinstance(layers, Image.Image) else stack(*layers)
        return stack(frame(ground, RIMS.get(ground, WINE), teeth=ground is NOTHING), under((alpha(art) > .93).astype(float)), art)
    WHEEL[name] = draw


def wheel(ground):
    def take(fn):
        add(fn.__name__, ground, fn)
        return fn
    return take


# ------------------------------------------------------------------ key 1, Tramp

@wheel(DUST)
def dirty_blow(new):
    """A fist wrapped in rags, and the dust it kicks up."""
    burst, inner = star(new(), 7.6, 7.0, 7.0, .62, 9, .2), star(new(), 7.6, 7.0, 5.9, .66, 9, .2)
    wrist = new().line([(8.2, 9.6), (9.4, 13.6)], 3.4)
    wraps = new().line([(6.0, 10.8), (10.8, 10.0)], .5).line([(6.4, 12.4), (11.4, 11.4)], .5)
    disc = new().dot(8, 8, 6.9).mask
    return inside(stack(flat(burst.mask, 'C77B43'), flat(inner.mask, 'F2DCB4')), disc), over(lit(wrist.mask, *RAG), inside(flat(wraps.mask, RAG[0]), wrist.mask)), fist(new, 7.6, 7.1, .98, -6)


@wheel(DUST)
def hungry_look(new):
    """An eye that opens like a mouth."""
    lid = smooth([(-6.2, 0), (-3.6, -3.9), (0, -5.2), (3.6, -3.9), (6.2, 0)])
    low = [(a, -b) for a, b in reversed(lid)]
    hole = new().poly([(8 + a, 8.1 + b) for a, b in lid + low])
    rim = new().line([(8 + a, 8.1 + b) for a, b in lid], lambda t: .8 + .5 * SIN(math.pi * t)).line([(8 + a, 8.1 + b) for a, b in low], lambda t: .8 + .4 * SIN(math.pi * t))
    iris, slit, gleam, teeth = new().dot(8, 8.1, 2.5), new().oval(8, 8.1, .75, 1.8), new().dot(6.9, 7.1, .55), new()
    for a, h in ((-3.5, 2.6), (-1.3, 2.5), (1.3, 2.5), (3.5, 2.6)):
        y = np.interp(a, [p[0] for p in lid], [p[1] for p in lid])
        teeth.poly([(8 + a - 1.0, 8.1 + y - .1), (8 + a + 1.0, 8.1 + y - .1), (8 + a * .92, 8.1 + y + h)])
        teeth.poly([(8 + a - 1.0, 8.1 - y + .1), (8 + a + 1.0, 8.1 - y + .1), (8 + a * .92, 8.1 - y - h)])
    return under(hole.mask), flat(hole.mask, '14080A'), halo(iris.mask, 1.2, 'E8702A', .4), lit(iris.mask, '8E2A14', 'DC6A26', 'F7AC40', 'FFE8A0', r=1.2), flat(slit.mask, NIGHT), flat(gleam.mask, 'FFF8E0'), stack(under(teeth.mask), lit(teeth.mask, *BONE, r=.8)), over(lit(rim.mask, *WINE))


@wheel(DUST)
def adapt(new):
    """A chameleon halfway between one colour and the next."""
    branch = new().curve([(2.2, 12.3), (6, 12.0), (10, 12.6), (13.8, 11.6)], 1.25)
    m = new().blob([(4.2, 9.0), (5.4, 6.2), (8.0, 4.9), (10.2, 5.6), (10.8, 8.6), (9.0, 10.2), (5.8, 10.6)])
    m.blob([(9.2, 5.6), (9.8, 3.4), (11.4, 4.4), (13.5, 7.2), (13.0, 8.5), (10.6, 9.0)])
    m.curve([(5.4, 9.2), (3.4, 9.6), (2.5, 11.2), (3.4, 12.8), (4.8, 12.2), (4.3, 11.1)], lambda t: 1.9 - 1.0 * t)
    m.line([(6.8, 9.8), (6.4, 12.0)], 1.2).line([(9.8, 9.2), (10.6, 11.6)], 1.2)
    smile = new().line([(13.2, 7.9), (11.4, 7.7)], .45)
    ball, pupil = new().dot(11.0, 6.2, 1.35), new().dot(11.5, 6.2, .55)
    bands = new().line([(6.4, 5.6), (6.0, 10.2)], .75).line([(8.5, 5.0), (8.3, 10.2)], .75)
    return over(lit(branch.mask, *WOOD)), over(graded(m.mask, SEA, LEAF, COPPER, WINE), inside(flat(bands.mask, 'FFF0D0', .28), m.mask), flat(smile.mask, NIGHT)), over(lit(ball.mask, *BONE), flat(pupil.mask, NIGHT))


@wheel(DUST)
def scrounge(new):
    """What is left in a barrel is still something."""
    barrel = new().blob([(4.4, 8.4), (11.6, 8.4), (12.4, 11.0), (11.6, 13.7), (4.4, 13.7), (3.6, 11.0)])
    hole = new().oval(8, 8.6, 3.7, 1.0)
    hoops = new().line([(3.9, 10.3), (12.1, 10.3)], .85).line([(4.1, 12.5), (11.9, 12.5)], .85)
    staves = new().line([(6.3, 9.2), (6.1, 13.6)], .35).line([(8, 9.2), (8, 13.8)], .35).line([(9.7, 9.2), (9.9, 13.6)], .35)
    spine, ribs = new().line([(9.6, 9.0), (6.2, 4.4)], .8), new()
    for t, w in ((.22, 1.6), (.52, 1.9), (.82, 1.7)):
        x, y = 9.6 - 3.4 * t, 9.0 - 4.6 * t
        ribs.line([(x - w * .85, y + w * .5), (x + w * .85, y - w * .5)], .72)
    skull = new().poly(turned([(-1.9, 1.4), (-1.5, -1.0), (0, -2.9), (1.5, -1.0), (1.9, 1.4)], 5.6, 3.9, -36))
    eye_ = new().dot(5.5, 3.9, .7)
    bones = stack(under(both(skull.mask, spine.mask)), lit(both(spine.mask, ribs.mask, skull.mask), *BONE), flat(eye_.mask, NIGHT))
    front = np.minimum(new().poly([(2, 8.6), (14, 8.6), (14, 15), (2, 15)]).mask, 1 - hole.mask)
    body = over(lit(barrel.mask, *WOOD, r=1.5), flat(staves.mask, WOOD[0]), lit(hoops.mask, *COPPER))
    return body, flat(hole.mask, NIGHT), bones, inside(body, front)


@wheel(DUST)
def gnaw(new):
    """Your own arm, between your own teeth."""
    w, bow = 5.3, 1.2
    top = lambda t: -3.9 - bow * (1 - t * t)
    pts = [i / 8. for i in range(-8, 9)]
    void, gums, teeth, disc = new(), new(), new(), new().dot(8, 8, 6.9).mask
    void.poly([(8 + t * w, 8 + top(t)) for t in pts] + [(8 + t * w, 8 - top(t)) for t in reversed(pts)])
    for s in (1, -1):
        gums.line([(8 + t * w, 8 + s * top(t)) for t in pts], lambda t: 1.4 * (.4 + .6 * math.sqrt(max(0, 1 - (t * 2 - 1) ** 2))))
        for i in range(4):
            t = (2 * i - 3) / 4
            tooth(teeth, 7.4 + t * w * .9, 8 + s * (top(t) + .1), 1.1, s * 2.7)
    arm, sleeve = new().line([(2, 8), (10.4, 8)], lambda t: 4.4 - 1.0 * t), new().line([(0, 8), (3.0, 8)], 5.2)
    hand_ = new().blob([(10.0, 6.0), (12.2, 5.2), (14.4, 5.8), (14.8, 8), (14.2, 10.4), (12.0, 10.8), (10.0, 10.0)])
    lines = new().line([(12.4, 7.0), (14.8, 7.0)], .45).line([(12.2, 8.3), (14.8, 8.3)], .45).line([(12.4, 9.6), (14.8, 9.6)], .45)
    who = stack(over(lit(both(arm.mask, hand_.mask), *SKIN, r=1.4), flat(lines.mask, SKIN[0])), over(lit(sleeve.mask, *RAG, r=1.4)))
    return under(both(void.mask, gums.mask)), flat(void.mask, NIGHT), inside(who, disc), stack(under(teeth.mask), lit(teeth.mask, *BONE, r=.8)), over(lit(gums.mask, *GUM))


# ------------------------------------------------------------------ key 2, Glutton

@wheel(MOUTH)
def bite(new):
    """Teeth, about to meet."""
    return jaws(new, 8, 8.1, 5.5, 1.5, 3.3, 5, thick=1.8, bow=1.35)


@wheel(MOUTH)
def crunch(new):
    """A sword with a mouthful of steel gone."""
    at = lambda pts: turned(pts, 8.0, 8.4, -45)
    blade = new().poly(at([(-1.75, 3.0), (-1.75, -5.6), (0, -7.4), (1.75, -5.6), (1.75, 3.0)]))
    ridge = new().line(at([(0, 3), (0, -6.2)]), .5)
    guard, grip, knob = new().line(at([(-3.0, 3.2), (3.0, 3.2)]), 1.4), new().line(at([(0, 3.8), (0, 6.0)]), 1.4), new().dot(*at([(0, 6.6)])[0], 1.05)
    hole = scallops(new(), 8.6, 4.8, 2.1, 135, 3, 1.1, 165)
    steel = without(stack(lit(blade.mask, *IRON), flat(ridge.mask, IRON[1], .8)), hole.mask)
    bits = new().poly([(9.2, 3.2), (10.8, 2.8), (10.4, 4.4)]).poly([(11.4, 5.2), (12.8, 5.8), (11.6, 6.6)]).poly([(9.4, 5.2), (10.4, 5.4), (9.8, 6.3)])
    return over(steel), over(lit(grip.mask, *WOOD), lit(both(guard.mask, knob.mask), *COPPER)), over(lit(bits.mask, IRON[2], IRON[3], 'FFFFFF'))


@wheel(MOUTH)
def finish_the_plate(new):
    """Knife and fork, and nothing but a bone between them."""
    b = bone(new(), 8.0, 8.3, 3.6, .8, -40)
    return plate(new, 8.0, 8.3, 4.2, well=('4A1420', '6A2030', '7E2A3C')), over(lit(b.mask, *BONE)), over(lit(fork(new(), 2.85, 6.9, .72, 0, 3, 4.8).mask, *COPPER)), knife(new, 13.0, 9.0, .74, 0, long=5.4, wide=1.7)


@wheel(MOUTH)
def binge(new):
    """All of it, at once."""
    loaf = new().blob([(1.9, 11.0), (2.8, 8.6), (5.4, 7.8), (7.8, 8.6), (8.4, 10.8), (7.4, 12.8), (3.4, 12.9)])
    cuts = new().line([(4.0, 8.9), (4.8, 10.5)], .65).line([(6.0, 8.7), (6.8, 10.4)], .65)
    apple = new().blob([(10.6, 8.6), (12.4, 7.9), (13.7, 9.4), (13.2, 11.6), (11.6, 13.0), (10.6, 12.6), (9.4, 13.0), (8.0, 11.4), (7.8, 9.4), (9.0, 8.0)])
    stalk = new().line([(10.6, 8.8), (11.2, 7.2)], .7)
    leg = drumstick(new, 8.4, 5.6, .84, 118, ('4C2210', '9A5426', 'D88E48', 'FCDCA0'))
    return leg, over(lit(loaf.mask, *ROAST, r=1.6), flat(cuts.mask, 'F2D8A8')), over(lit(apple.mask, *WINE, r=1.5)), flat(stalk.mask, WOOD[2])


@wheel(MOUTH)
def belch(new):
    """Everything foul, given back in a cloud."""
    disc = new().dot(8, 8, 6.8).mask
    who = new().poly([(1.0, 15), (2.2, 10.8), (1.4, 7.4), (2.2, 4.4), (4.4, 2.7), (6.8, 3.0), (7.9, 4.6), (7.8, 5.9), (9.5, 7.9), (8.1, 8.4), (8.4, 9.2), (5.9, 9.6), (5.9, 11.0), (8.3, 11.6), (7.7, 13.0), (5.8, 13.2), (6.4, 15)])
    shut = new().line([(5.7, 5.9), (7.1, 6.4)], .7).line([(4.6, 7.9), (4.4, 9.6)], .4)
    puff = new()
    for x, y, r in ((8.2, 10.3, .75), (9.9, 10.1, 1.35), (10.9, 11.7, 1.35), (12.2, 8.8, 1.3), (12.6, 10.6, 1.4), (10.9, 8.6, 1.0)):
        puff.dot(x, y, r)
    stench = new().curve([(10.8, 6.9), (11.4, 6.1), (10.8, 5.3), (11.3, 4.6)], .7)
    bits = new().dot(10.2, 10.6, .6).dot(12.3, 9.4, .5).dot(11.7, 11.6, .5)
    return inside(over(lit(who.mask, *SKIN, r=1.4), flat(shut.mask, SKIN[0])), disc), flat(stench.mask, SICK[2], .9), over(lit(puff.mask, *SICK, r=1.3), flat(bits.mask, SICK[0], .9))


# ------------------------------------------------------------------ key 3, Gourmet

@wheel(LINEN)
def read_the_menu(new):
    """What it is, how much of it there is, and what goes with it."""
    cover = new().poly([(8, 4.0), (2.1, 3.1), (2.1, 12.2), (8, 13.4), (13.9, 12.2), (13.9, 3.9), (12.6, 3.7)])
    left, right = new().poly([(7.6, 4.8), (3.1, 4.0), (3.1, 11.2), (7.6, 12.2)]), new().poly([(8.4, 4.8), (12.9, 4.4), (12.9, 11.2), (8.4, 12.2)])
    face = new().blob([(3.9, 6.6), (4.2, 5.0), (5.0, 6.0), (6.0, 6.2), (7.0, 5.6), (6.9, 7.2), (6.6, 8.8), (5.4, 9.8), (4.3, 8.6)])
    eyes = new().dot(4.7, 7.3, .42).dot(6.2, 7.5, .42)
    text = new().line([(9.3, 6.4), (12.1, 6.0)], .6).line([(9.3, 8.0), (11.4, 7.7)], .6).line([(9.3, 9.6), (12.1, 9.2)], .6).line([(4.2, 10.7), (6.6, 11.1)], .5)
    seal = new().dot(11.4, 10.7, .8)
    return over(lit(cover.mask, *WINE)), over(lit(both(left.mask, right.mask), *BONE, r=1.2), flat(text.mask, '6E4A40')), flat(face.mask, WINE[1]), flat(eyes.mask, 'F6C060'), flat(seal.mask, COPPER[2])


@wheel(LINEN)
def taste_of_memory(new):
    """A spoonful of the evening it remembers."""
    s = spoon(new, 6.7, 6.5, 4.5, 5.4, -45)
    bowl = new().poly(turned([(4.5 * .66 * COS(a), 4.5 * .94 * SIN(a)) for a in np.linspace(0, TAU, 40)], 6.7, 6.5, -45))
    v = np.mgrid[0:32, 0:32][0] / 31.
    sky = picture(ramp((v - .14) * 1.75, '3A2A5E', '8A3E6A', 'D8704A', 'F6C878'), bowl.mask)
    hills = new().blob([(1.6, 9.6), (4.0, 7.9), (6.0, 8.6), (8.4, 7.6), (11.6, 9.2), (10, 12), (4, 12)])
    tower = new().poly([(6.0, 9), (6.0, 5.4), (6.9, 3.9), (7.8, 5.4), (7.8, 9)])
    window, moon = new().line([(6.9, 6.2), (6.9, 6.9)], .6), new().dot(4.4, 5.2, .95)
    return s, sky, halo(moon.mask, 1.2, 'FFE8B0', .5), inside(flat(moon.mask, 'FFF2D0'), bowl.mask), inside(flat(both(hills.mask, tower.mask), '241026'), bowl.mask), flat(window.mask, 'FFD070')


@wheel(LINEN)
def season(new):
    """The right pinch of the right thing."""
    at = lambda pts: turned(pts, 6.5, 6.0, 128)
    body = new().poly(at([(-2.1, -1.6), (2.1, -1.6), (2.5, 4.4), (-2.5, 4.4)]))
    salt = new().poly(at([(-2.0, .2), (1.9, -1.4), (2.3, 4.0), (-2.3, 4.0)]))
    cap = new().blob(at([(-2.4, -1.4), (-1.9, -3.0), (0, -3.6), (1.9, -3.0), (2.4, -1.4)]))
    holes = new()
    for a, b in ((-1.0, -2.7), (.1, -3.0), (1.1, -2.6)):
        holes.dot(*at([(a, b)])[0], .36)
    grains = [(new(), c) for c in ('FFFFFF', 'E8702A', 'BFE0E6', 'C8455A')]
    for i, (x, y) in enumerate(((9.6, 9.4), (11.0, 8.6), (10.2, 11.0), (12.0, 10.4), (8.6, 11.0), (11.4, 12.2), (9.4, 12.8), (12.9, 8.8), (12.8, 12.0))):
        x, y = round(x * 2) / 2, round(y * 2) / 2
        grains[i % 4][0].poly([(x, y), (x + 1, y), (x + 1, y + 1), (x, y + 1)])
    return over(flat(body.mask, '7E7480'), lit(salt.mask, *CLOTH), lit(body.mask - np.minimum(body.mask, new().poly(at([(-1.6, -2), (1.6, -2), (2.0, 4.0), (-2.0, 4.0)])).mask), 'A89CA8', 'D8CED4', 'FFFFFF')), over(lit(cap.mask, *COPPER), flat(holes.mask, NIGHT)), *(
        over(flat(g.mask, c)) for g, c in grains)


@wheel(LINEN)
def pairing(new):
    """Two things that should not have met."""
    spark, white = star(new(), 8.0, 3.2, 2.7, .38, 6), star(new(), 8.0, 3.2, 1.5, .5, 6)
    return glass(new, 4.9, 9.8, .86, 13, WINE), glass(new, 11.1, 9.8, .86, -13, ('4A4A14', '86862C', 'BEBE58', 'F0F0A8')), over(flat(spark.mask, 'F7AC40'), flat(white.mask, 'FFF8D8'))


@wheel(LINEN)
def send_it_back(new):
    """There is something in it. The chef may have it."""
    slime = new().blob([(5.4, 11.2), (6.0, 9.2), (7.4, 9.4), (8.2, 7.6), (9.6, 9.2), (10.8, 9.4), (11.4, 11.2), (8.4, 12.0)])
    eyes = new().dot(7.4, 10.4, .6).dot(9.7, 10.4, .6)
    a = bent_arrow(new(), [(12.7, 8.6), (11.8, 5.2), (8.4, 3.5), (5.4, 4.5), (4.0, 8.2)], 1.6, 3.4)
    return plate(new, 8.4, 11.7, 4.9, squash=.42), over(lit(slime.mask, *VIOLET, r=1.2), flat(eyes.mask, 'F0F0A0')), over(lit(a.mask, *COPPER))


# ------------------------------------------------------------------ key 4, Chef

@wheel(KITCHEN)
def field_kitchen(new):
    """A stove, a pot, and something simmering."""
    box, top = new().poly([(3.4, 9.2), (12.6, 9.2), (12.2, 13.4), (3.8, 13.4)]), new().line([(3.0, 9.1), (13.0, 9.1)], 1.1)
    door = new().poly([(5.4, 10.5), (10.6, 10.5), (10.6, 12.8), (5.4, 12.8)])
    glowing = stack(flat(door.mask, '7A1E0C'), inside(fire(new, 6.8, 13.1, .32), door.mask), inside(fire(new, 9.1, 13.1, .36), door.mask))
    pot = new().poly([(4.9, 5.0), (11.1, 5.0), (11.1, 7.6), (10.3, 8.6), (5.7, 8.6), (4.9, 7.6)])
    lip, ears = new().line([(4.6, 4.9), (11.4, 4.9)], 1.0), new().line([(3.5, 6.2), (12.5, 6.2)], 1.1)
    smoke = steam(steam(new(), 6.7, 4.2, .56, 1.1), 9.1, 3.9, .5, 1.1)
    return flat(smoke.mask, 'F2EAD8', .9), over(lit(ears.mask, *IRON)), over(lit(pot.mask, *COPPER, r=1.4), lit(lip.mask, COPPER[1], COPPER[2], COPPER[3])), over(lit(box.mask, *IRON, r=1.2), under(door.mask), glowing, lit(top.mask, *IRON))


@wheel(KITCHEN)
def carve(new):
    """A cleaver that has already been there three times."""
    at = lambda pts: turned(pts, 7.0, 7.4, 38)
    blade = new().poly(at([(-2.4, -5.2), (2.2, -4.8), (2.2, 1.8), (-2.4, 1.8)]))
    edge_ = new().line(at([(-2.0, -5.0), (-2.0, 1.6)]), .8)
    hole = new().dot(*at([(1.1, -3.7)])[0], .5)
    grip = new().line(at([(1.0, 2.4), (1.0, 6.2)]), 1.7)
    ring = new().line(at([(-.2, 2.1), (2.2, 2.1)]), .8)
    cuts = new()
    for i in range(3):
        cuts.curve([(7.4 + i * 2.3, 13.2 - i * 1.0), (9.6 + i * 1.9, 11.0 - i * 1.3), (10.9 + i * 1.2, 8.0 - i * 1.2)], lambda t: .25 + .85 * SIN(math.pi * t))
    return over(lit(cuts.mask, 'E8A87C', 'F8DCB4', 'FFFFFF')), over(lit(grip.mask, *WOOD), lit(blade.mask, *IRON, r=1.2), flat(edge_.mask, 'FFFFFF', .85), flat(hole.mask, NIGHT), lit(ring.mask, *COPPER))


@wheel(KITCHEN)
def flambe(new):
    """The pan is not on fire by accident."""
    handle = new().line([(10.6, 11.4), (14.2, 9.6)], 1.25)
    pan = new().blob([(2.6, 10.4), (11.4, 10.4), (10.8, 12.4), (9.2, 13.4), (4.8, 13.4), (3.2, 12.4)])
    return over(lit(handle.mask, *WOOD)), fire(new, 4.6, 11.0, .66, -.6), fire(new, 9.6, 11.0, .72, .5), fire(new, 7.0, 11.2, 1.04), over(lit(pan.mask, *IRON, r=1.2))


@wheel(KITCHEN)
def serve(new):
    """The lid goes up a little. The dish looks out."""
    at = lambda pts: turned(pts, 8, 7.4, -9)
    dome = new().poly(at([(-4.7, 0)] + [(-4.7 * COS(a), -5.0 * SIN(a) * .92) for a in np.linspace(0, math.pi, 24)] + [(4.7, 0)]))
    brim, knob = new().line(at([(-5.0, .1), (5.0, .1)]), .95), new().dot(*at([(0, -5.2)])[0], .9)
    shine = new().curve(at([(-3.2, -1.2), (-2.7, -2.7), (-1.3, -3.7)]), .85)
    gap = new().poly([(3.4, 7.8), (12.6, 6.4), (12.2, 11.0), (3.8, 11.0)])
    eyes = new().poly([(5.4, 9.0), (7.2, 9.7), (5.7, 10.1)]).poly([(10.7, 8.8), (8.9, 9.6), (10.4, 10.0)])
    tray, foot = new().line([(2.5, 11.4), (13.5, 11.4)], 1.4), new().line([(5.6, 12.7), (10.4, 12.7)], 1.0)
    return over(flat(gap.mask, NIGHT)), halo(eyes.mask, 1.0, 'E8702A', .7), flat(eyes.mask, 'FFD070'), over(lit(dome.mask, *IRON, r=1.6), flat(shine.mask, 'FFFFFF', .85), lit(brim.mask, *COPPER)), over(lit(knob.mask, *COPPER)), over(lit(foot.mask, *COPPER)), over(lit(tray.mask, *COPPER))


@wheel(KITCHEN)
def cocktail(new):
    """Shaken, and it looks back at you."""
    at = lambda pts: turned(pts, 7.6, 8.6, -10)
    cone = new().poly(at([(-5.0, -4.4), (5.0, -4.4), (0, 1.2)]))
    drink = new().poly(at([(-4.0, -3.1), (4.0, -3.1), (0, .8)]))
    stem = new().line(at([(0, .8), (0, 4.4)]), .85).line(at([(-2.2, 4.7), (2.2, 4.7)]), 1.0)
    v = np.mgrid[0:32, 0:32][0] / 31.
    juice = picture(ramp((v - .3) * 4.2, 'F8C860', 'E07838', 'A8324A', '5A1030'), drink.mask)
    stick = new().line(at([(-2.6, -.4), (3.6, -6.0)]), .6)
    ball, iris, pupil = new().dot(*at([(.5, -2.9)])[0], 1.85), new().dot(*at([(.2, -2.6)])[0], 1.0), new().dot(*at([(.2, -2.6)])[0], .48)
    glassy = cone.mask - np.minimum(cone.mask, new().poly(at([(-4.2, -4.9), (4.2, -4.9), (0, .5)])).mask)
    drops = new().dot(3.0, 2.9, .5).dot(12.9, 5.6, .55).dot(13.3, 7.6, .4)
    return over(lit(stem.mask, *CLOTH)), over(flat(cone.mask, '6A4A50'), juice, lit(np.clip(glassy, 0, 1), 'C8BCC4', 'F0E8EA', 'FFFFFF')), over(lit(stick.mask, *WOOD)), over(lit(ball.mask, *BONE), lit(iris.mask, *LEAF), flat(pupil.mask, NIGHT)), over(lit(drops.mask, *FLAME))


@wheel(KITCHEN)
def bait(new):
    """It smells wonderful. That is the hook."""
    hook = new().line([(11.0, 3.2), (11.0, 8.4)], 1.15).curve([(11.0, 8.2), (10.6, 11.6), (7.8, 13.2), (5.0, 11.9), (4.2, 9.6)], 1.15)
    barb = new().poly([(3.9, 7.2), (2.7, 10.4), (5.6, 10.3)])
    ring = new().oval(11.0, 2.6, 1.05, width=.7)
    steak = new().blob([(3.2, 6.0), (4.6, 3.9), (7.6, 3.4), (10.2, 4.6), (10.6, 6.9), (9.2, 9.0), (6.8, 9.2), (4.6, 8.6)])
    lean = new().blob([(4.2, 6.1), (5.2, 4.8), (7.6, 4.3), (9.3, 5.2), (9.6, 6.8), (8.6, 8.1), (6.8, 8.3), (5.2, 7.8)])
    t = new().line([(5.6, 7.2), (8.0, 4.9)], .8).line([(6.0, 5.3), (6.9, 6.0)], .7)
    return over(lit(both(hook.mask, barb.mask, ring.mask), *IRON)), over(lit(steak.mask, 'D8B090', 'F0D4B8', 'FFF0DC'), lit(lean.mask, *MEAT, r=1.3), flat(t.mask, 'F8E4D0'))


# ------------------------------------------------------------------ key 5, Depriver

@wheel(THROAT)
def swallow(new):
    """It opens wider than a mouth should, and what was sent is gone."""
    ball = new().dot(4.1, 4.9, 1.2)
    trail = new().line([(1.9, 3.7), (4.0, 4.9)], lambda t: .3 + 1.8 * t)
    b = bolt(new(), 3.9, 10.0, .5)
    return maw(new, 11.0, 8.2, .98, -1, 84, teeth=3), halo(ball.mask, 1.3, 'F7AC40', .6), over(lit(both(ball.mask, trail.mask), *FLAME)), shot(new, (1.8, 8.3), (8.8, 8.3), .85), over(lit(b.mask, 'F0C040', 'FFE888', 'FFFFFF'))


@wheel(THROAT)
def spit(new):
    """The same thing again, and worse."""
    core, body = new().dot(11.0, 7.6, 1.15), new().dot(11.0, 7.6, 2.05).line([(7.4, 9.0), (10.6, 7.8)], lambda t: .6 + 3.0 * t)
    sparks = new().dot(9.6, 11.0, .55).dot(12.6, 10.9, .45).dot(11.2, 12.2, .45).dot(9.0, 5.4, .5)
    return maw(new, 4.7, 10.0, .82, 1, 80, teeth=3, turn=-16), halo(body.mask, 1.4, 'F7AC40', .5), over(lit(body.mask, '8E2410', 'DC621E', 'F7AC40', 'FFD880', r=1.2), flat(core.mask, FLAME[3])), over(flat(sparks.mask, FLAME[2]))


@wheel(THROAT)
def deprive(new):
    """It still stands there. What it could do does not."""
    who = figure(new(), 4.8, 3.6, 1.12)
    hole, prize = star(new(), 4.8, 9.4, 1.9, .5, 5), star(new(), 11.0, 7.9, 3.0, .5, 5)
    pull = new().line([(6.6, 9.2), (9.0, 8.6)], .9)
    palm = new().blob([(10.4, 12.6), (12.8, 11.6), (14.8, 12.6), (14.6, 15), (10.6, 15)])
    for pts in (((11.2, 13.2), (9.2, 12.2), (8.4, 10.6)), ((12.6, 12.6), (12.6, 11.0), (11.4, 10.0)), ((14.0, 12.8), (14.6, 10.6), (13.8, 8.8))):
        palm.curve(pts, lambda t: 1.7 - .9 * t)
    disc = new().dot(8, 8, 7.0).mask
    return over(lit(who.mask, *STONE, r=1.3), flat(hole.mask, NIGHT)), flat(pull.mask, 'F6C060', .85), halo(prize.mask, 1.6, 'FFC050', .8), over(lit(prize.mask, *GOLD)), inside(over(lit(palm.mask, *WINE)), disc)


@wheel(THROAT)
def eat_corruption(new):
    """Slurped up like noodles."""
    ring = new().oval(8, 5.6, 4.5, 2.7)
    inner = new().oval(8, 5.6, 3.3, 1.7)
    strands = []
    for pts, c in ((((3.6, 12.6), (5.6, 11.0), (4.4, 9.0), (6.6, 5.6)), VIOLET), (((12.2, 12.8), (10.4, 11.2), (11.8, 9.0), (9.4, 5.6)), VIOLET), (((6.6, 13.9), (7.6, 11.6), (6.6, 9.4), (7.5, 5.8)), SICK), (((9.6, 13.7), (8.6, 11.4), (9.8, 9.2), (8.5, 5.8)), ('3A1830', '6E2E58', 'A85484', 'E0A0C4'))):
        strands.append(over(lit(new().curve(pts, lambda t: 1.9 - .6 * t).mask, *c)))
    eyes = new().dot(3.9, 12.1, .42).dot(12.0, 12.4, .42)
    t = new()
    for x, y in ((5.8, 4.4), (7.3, 4.0), (8.7, 4.0), (10.2, 4.4)):
        tooth(t, x, y, .72, 1.5)
    disc, below = new().dot(8, 8, 6.8).mask, new().poly([(0, 4.6), (16, 4.6), (16, 16), (0, 16)]).mask
    return over(lit(ring.mask, *GUM, r=1.2), flat(inner.mask, NIGHT)), inside(stack(*strands), np.minimum(disc, below)), flat(eyes.mask, 'F0F0A8'), stack(under(t.mask), lit(t.mask, *BONE))


def _stomach(new, x=8, y=8, k=1.0):
    at = lambda pts: [(x + a * k, y + b * k) for a, b in pts]
    m = new().blob(at([(-1.4, -5.8), (.4, -5.8), (.6, -3.4), (3.4, -4.2), (5.4, -1.8), (4.8, 2.2), (2.0, 4.6), (-1.4, 4.7), (-3.4, 3.4), (-5.0, 4.8), (-6.0, 3.6), (-4.2, .9), (-1.9, .2), (-1.1, -2.6)]))
    return m


@wheel(THROAT)
def digest(new):
    """The juices rise. What was in there is getting smaller."""
    m = _stomach(new, 7.9, 8.2, 1.08)
    line = _stomach(new, 7.9, 8.2, 1.08).cut(new().dot(3.4, 11.6, 3.4)).cut(new().poly([(5, 0), (9.0, 0), (9.0, 7.0), (5, 7.0)]))
    cave = np.clip((blur(line.mask, 1.5) - .76) * 5, 0, 1)
    juice = new().poly([(4, 8.6), (6, 8.3), (8, 8.8), (10, 8.2), (13.6, 8.7), (13.6, 14), (4, 14)])
    b = bone(new(), 10.0, 7.4, 2.6, .7, -52)
    bubbles = new().dot(8.4, 10.8, .5).dot(10.8, 10.0, .5)
    rising = new().dot(4.2, 5.4, 1.0).dot(5.4, 3.4, .65).dot(3.0, 3.6, .45)
    return over(lit(m.mask, 'A83A38', 'CC5C50', 'EE9078', 'FFD6B8', r=1.7), under(cave), flat(cave, VOID)), inside(over(lit(b.mask, *BONE)), cave), inside(oil(juice.mask, 11, 5, 1.2), cave), flat(bubbles.mask, 'FFFFFF', .9), over(lit(rising.mask, *COPPER))


@wheel(THROAT)
def the_stomach(new):
    """A purse with teeth, and everything you ever put into it."""
    bag = new().blob([(3.8, 7.6), (12.2, 7.6), (13.4, 10.8), (11.4, 13.6), (4.6, 13.6), (2.6, 10.8)])
    hole, rim = new().oval(8, 6.9, 5.0, 3.0), new().oval(8, 6.9, 5.0, 3.0, width=1.15)
    folds = new().curve([(5.0, 10.6), (4.8, 11.8), (5.6, 13.0)], .5).curve([(11.0, 10.6), (11.2, 11.8), (10.4, 13.0)], .5)
    t = new()
    for x, y in ((5.2, 4.7), (7.0, 4.1), (9.0, 4.1), (10.8, 4.7)):
        tooth(t, x, y, .85, 2.0)
    for x, y in ((6.1, 9.6), (8.0, 9.9), (9.9, 9.6)):
        tooth(t, x, y, .85, -1.9)
    out = [over(lit(bag.mask, *WINE, r=1.7), flat(folds.mask, WINE[0])), over(lit(rim.mask, *COPPER)), flat(np.minimum(hole.mask, 1 - rim.mask), NIGHT)]
    for x, y, c in ((5.6, 7.3, 'F7AC40'), (8.0, 6.9, '7ED0C0'), (10.4, 7.3, 'D890D0')):
        d = new().dot(x, y, .8)
        out += [halo(d.mask, 1.2, c, .8), flat(d.mask, c)]
    return out + [over(lit(t.mask, *BONE))]


# ------------------------------------------------------------------ key 6, Sea Monster and Hydra

@wheel(DEEP)
def maelstrom(new):
    """The floor goes round, and down."""
    out = []
    for i, (y, rx, ry) in enumerate(((5.8, 6.3, 3.1), (7.6, 5.0, 2.4), (9.3, 3.7, 1.8), (10.8, 2.5, 1.2))):
        d, foam = new().oval(8, y, rx, ry), new().arc(8, y, rx * .92, ry * .88, 10 + i * 50, 200 + i * 50, .75)
        out.append(over(lit(d.mask, *(SEA[0], SEA[1], SEA[2 if i < 2 else 1])), lit(foam.mask, SEA[2], SEA[3], 'FFFFFF')))
    hole, t = new().oval(8, 11.2, 1.9, .95), new()
    for x in (6.7, 8.0, 9.3):
        tooth(t, x, 12.7, .55, -1.7)
    fin = new().poly([(4.0, 6.6), (4.4, 3.0), (7.2, 5.6), (6.6, 6.6)])
    return out + [flat(hole.mask, NIGHT), over(lit(t.mask, *BONE)), over(lit(fin.mask, *WINE))]


@wheel(DEEP)
def swallow_whole(new):
    """It is still standing in there."""
    disc = new().dot(8, 8, 6.9).mask
    body = new().curve([(3.6, 9.2), (8.4, 9.0), (12.4, 9.6), (13.4, 11.4), (12.0, 13.2), (10.0, 13.2)], lambda t: 3.2 - 2.4 * t)
    bulge, belly = new().dot(8.6, 7.8, 4.7), new().dot(8.75, 7.75, 3.7)
    skull = new().blob([(1.5, 9.4), (2.0, 7.8), (3.6, 7.0), (4.9, 7.8), (5.1, 10.0), (4.0, 11.4), (2.2, 11.0)])
    who = Image.new('RGBA', (32, 32))
    who.alpha_composite(grid(('...kkk...', 'k..kkk..k', 'k..kkk..k', 'kk.....kk', '.kkkkkkk.', '..kkkkk..', '...kkk...', '...kkk...', '...kkk...', '..kk.kk..', '..kk.kk..', '..k...k..'), {'k': '2A0812'}), (13, 9))
    e, grin = new().dot(3.2, 8.4, .7), new().curve([(1.6, 9.7), (3.2, 10.2), (4.8, 9.6)], .5)
    return inside(stack(over(lit(both(body.mask, bulge.mask), *WINE, r=1.7)), lit(belly.mask, 'C45A54', 'F09C84', 'FFDCBC', r=1.4), who, over(lit(skull.mask, *WINE, r=1.2), flat(e.mask, 'FFD070'), flat(grin.mask, NIGHT))), disc)


@wheel(DEEP)
def breach(new):
    """Only a fin shows. What it belongs to is already below you."""
    disc = new().dot(8, 8, 6.9).mask
    fin = new().poly(smooth([(4.6, 9.4), (5.6, 5.6), (8.0, 2.9), (10.6, 2.0)], 6) + smooth([(10.6, 2.0), (9.8, 4.6), (10.2, 7.2), (12.0, 9.4)], 6))
    nick = new().line([(6.4, 7.6), (7.9, 6.2)], .5).line([(7.0, 9.0), (9.2, 7.2)], .5)
    ground = new().blob([(0, 9.6), (2.6, 9.0), (4.6, 8.4), (6.0, 9.4), (8.4, 9.0), (10.4, 9.4), (12.0, 8.2), (13.6, 9.0), (16, 9.4), (15, 15), (1, 15)])
    smile = new().poly(smooth([(3.6, 10.7), (8, 11.7), (12.4, 10.7)], 8) + smooth([(12.4, 10.7), (10.6, 13.2), (8, 14.0), (5.4, 13.2), (3.6, 10.7)], 8))
    t = new()
    for x, y, h in ((5.3, 10.9, 1.5), (7.0, 11.3, 1.9), (8.9, 11.3, 1.9), (10.6, 10.9, 1.5)):
        tooth(t, x, y, .8, h)
    rocks = new()
    for x, y, r, a in ((3.2, 7.0, .8, 10), (13.0, 6.6, .75, 30), (2.9, 4.6, .5, 40), (11.9, 4.9, .45, 0)):
        rocks.poly([around(x, y, r, a + i * 90) for i in range(4)])
    return over(lit(fin.mask, *WINE, r=1.5), flat(nick.mask, WINE[0], .8)), inside(over(lit(ground.mask, '2A1C14', '54402E', '7E6446', 'B8986E', r=1.3), under(smile.mask), flat(smile.mask, NIGHT)), disc), over(lit(t.mask, *BONE)), over(lit(rocks.mask, *STONE))


@wheel(DEEP)
def mythical_form(new):
    """Ten blocks of it, and most of that is mouth."""
    disc = new().dot(8, 8, 6.9).mask
    neck = serpent(new, [(10.0, 14.6), (11.6, 11.6), (11.6, 8.8), (9.6, 6.8)], 3.3, WINE, 'E8B890', tail=1)
    hump = serpent(new, [(2.4, 14.0), (3.4, 11.2), (5.6, 10.4), (7.4, 11.6), (7.8, 14.0)], 2.2, WINE, tail=1)
    fin = new().poly([(11.6, 6.2), (14.2, 6.4), (13.0, 8.0), (14.4, 9.6), (12.4, 10.2)]).poly([(4.0, 10.4), (5.0, 8.4), (6.8, 10.4)])
    sea = new().blob([(0, 13.2), (3, 12.4), (5.5, 13.2), (8, 12.4), (10.6, 13.2), (13, 12.4), (16, 13.2), (14, 16), (2, 16)])
    return inside(stack(over(lit(fin.mask, *COPPER)), over(hump), over(neck)), disc), maw(new, 9.2, 6.2, .9, -1, 54, teeth=3, turn=0), inside(over(lit(sea.mask, *SEA)), disc)


def _seal(new, x, y, r, c=GOLD):
    ring, inner = new().oval(x, y, r, width=.95), new().oval(x, y, r * .7, width=.5)
    st = new()
    pts = [around(x, y, r * .68, i * 120 - 90) for i in range(3)]
    st.line(pts + pts[:1], .62)
    pts = [around(x, y, r * .68, i * 120 + 90) for i in range(3)]
    st.line(pts + pts[:1], .62)
    marks = new()
    for a in range(0, 360, 45):
        marks.dot(*around(x, y, r * .85, a), .34)
    return stack(lit(both(ring.mask, inner.mask, st.mask), *c), flat(marks.mask, 'FFF6D0')), ring.mask


@wheel(DEEP)
def devour_the_seal(new):
    """What held is now a crust with tooth marks."""
    x, y = 7.5, 8.5
    back, ring = new().dot(x, y, 5.5), new().oval(x, y, 5.1, width=1.25)
    pts = [around(x, y, 4.6, i * 120 + 90) for i in range(3)]
    sign, core = new().line(pts + pts[:1], .85), new().dot(x, y + .2, 1.1)
    hole = scallops(new(), 11.4, 4.6, 3.4, 135, 4, 1.35, 180)
    whole = without(stack(flat(back.mask, '5A3018'), lit(both(ring.mask, sign.mask, core.mask), *GOLD)), hole.mask)
    bits = new().poly([(10.2, 4.4), (11.8, 4.2), (11.0, 5.8)]).poly([(12.0, 6.2), (13.6, 6.4), (12.6, 7.6)])
    return over(whole), over(lit(bits.mask, *GOLD))


@wheel(DEEP)
def nine_strikes(new):
    """Eight that were somebody, and one with nothing on it but a mouth."""
    disc = new().dot(8, 8, 6.9).mask
    necks, heads = Image.new('RGBA', (32, 32)), Image.new('RGBA', (32, 32))
    for x, y, colors, e in ((7, 3, WINE, 'FFD070'), (19, 3, SEA, 'FFF0B0'), (3, 9, SEA, 'FFF0B0'), (22, 9, COPPER, 'FFFFFF'), (2, 15, COPPER, 'FFFFFF'), (23, 15, WINE, 'FFD070'), (4, 21, WINE, 'FFD070'), (21, 21, SEA, 'FFF0B0')):
        left = x < 14
        c = dict(zip('0123', colors), k=NIGHT, e=e, w='FFFFFF')
        stamp = grid(('..kkkk..', '.k3332k.', 'k32e222k', 'k2222kkk', 'k122wkw.', '.k11111k', '..kkkkk.'), c)
        if left:
            stamp = stamp.transpose(Image.Transpose.FLIP_LEFT_RIGHT)
        necks.alpha_composite(over(lit(new().curve([((x + (6 if left else 2)) / 2, (y + 4) / 2), ((x + (8 if left else 0)) / 2, (y + 9) / 2), (8, 14.4)], 1.15).mask, *colors)))
        heads.alpha_composite(stamp, (x - 1, y - 1))
    neck, face = new().line([(8, 14.8), (8, 10.4)], 2.7), new().blob([(5.6, 7.8), (6.0, 5.9), (8, 5.0), (10.0, 5.9), (10.4, 7.8), (9.7, 10.4), (8, 11.4), (6.3, 10.4)])
    mouth, t = new().oval(8, 8.1, 1.7, 1.9), new()
    for x in (7.1, 8.0, 8.9):
        tooth(t, x, 6.2, .5, 1.3)
        tooth(t, x, 10.0, .5, -1.2)
    return inside(necks, disc), inside(over(lit(neck.mask, *SKIN, r=1.4)), disc), inside(heads, disc), over(lit(face.mask, *SKIN, r=1.4), flat(mouth.mask, NIGHT), inside(lit(t.mask, *BONE), mouth.mask))


# ------------------------------------------------------------------ key 7, Devouring

@wheel(NOTHING)
def eat_a_rule(new):
    """Light, on a fork."""
    x, y = 6.6, 6.6
    sun, rays = new().dot(x, y, 2.6), new()
    for i in range(10):
        a = i * 36 + 9
        rays.poly([around(x, y, 2.8, a - 14), around(x, y, 2.8, a + 14), around(x, y, 4.6, a)])
    f = fork(new(), 9.0, 9.0, 1.15, -45, 3, 4.4)
    return halo(sun.mask, 2.6, 'FFB040', .7), over(lit(rays.mask, 'D07A1C', 'F2B040', 'FFE890')), over(lit(f.mask, *IRON)), over(lit(sun.mask, 'E89A30', 'FFD468', 'FFF8D8', r=1.3))


@wheel(NOTHING)
def the_vortex(new):
    """Everything in front of it slides in."""
    a, b = swirl(new, 8, 8, 6.2, 4, .62, 1.9, spin=20), swirl(new, 8, 8, 6.0, 4, .62, .8, spin=62)
    hole, t = new().dot(8, 8, 2.2), new()
    for i in range(8):
        q = i * 45 + 12
        t.poly([around(8, 8, 3.0, q - 17), around(8, 8, 3.0, q + 17), around(8, 8, 1.35, q + 8)])
    return over(lit(a.mask, *WINE)), flat(b.mask, 'F2C8A0', .8), under(hole.mask), flat(hole.mask, '000000'), over(lit(t.mask, *BONE))


@wheel(NOTHING)
def devour_the_place(new):
    """A house, a tree, a garden, and the teeth all round it."""
    t = new()
    for a in range(0, 360, 36):
        t.poly([around(8, 8, 6.9, a - 12), around(8, 8, 6.9, a + 12), around(8, 8, 4.1 if a not in (72, 108) else 4.8, a)])
    land = new().blob([(3.9, 9.6), (8, 9.0), (12.1, 9.6), (11.0, 11.4), (8.6, 12.6), (5.6, 11.6)])
    grass = new().blob([(3.9, 9.5), (8, 8.8), (12.1, 9.5), (10.6, 10.5), (8, 10.7), (5.2, 10.5)])
    wall, roof, door = new().poly([(5.6, 9.6), (5.6, 6.9), (9.2, 6.9), (9.2, 9.6)]), new().poly([(4.8, 7.1), (7.4, 4.4), (10.0, 7.1)]), new().line([(7.4, 8.4), (7.4, 9.4)], .9)
    tree, trunk = new().dot(10.8, 7.2, 1.35), new().line([(10.8, 8.2), (10.8, 9.6)], .7)
    return over(lit(t.mask, *BONE, r=.9)), over(lit(land.mask, '241810', '4A3424', '76583C', 'B0906A'), lit(grass.mask, *LEAF)), over(lit(trunk.mask, *WOOD), lit(tree.mask, *LEAF)), over(lit(wall.mask, *BONE), flat(door.mask, WOOD[0])), over(lit(roof.mask, *WINE))


@wheel(NOTHING)
def chaos_gastric_juices(new):
    """It has every colour at once, and a helmet that will soon have none."""
    helm = new().blob([(4.6, 9.6), (4.4, 6.4), (5.8, 4.0), (8, 3.2), (10.2, 4.0), (11.6, 6.4), (11.4, 9.6)])
    slit, ridge = new().line([(5.4, 7.4), (10.6, 7.4)], .85).line([(8, 7.4), (8, 10)], .7), new().line([(8, 3.3), (8, 6.4)], .6)
    eaten = new().dot(11.4, 5.4, 1.1).dot(10.8, 4.0, .9).dot(4.8, 5.0, .8).dot(10.2, 6.0, .5)
    pool = new().blob([(2.3, 9.6), (4.4, 8.8), (6.0, 9.6), (8, 9.0), (10.4, 9.8), (12.0, 8.8), (13.7, 9.8), (12.6, 12.4), (9.6, 13.6), (6.0, 13.5), (3.2, 12.2)])
    wisps = new().dot(12.2, 6.6, .6).dot(3.6, 6.8, .5).dot(11.8, 3.8, .35)
    shine = new().curve([(3.8, 10.4), (5.6, 10.2), (7.4, 10.8)], .5)
    return over(without(stack(lit(helm.mask, *IRON, r=1.3), flat(slit.mask, NIGHT), flat(ridge.mask, 'FFFFFF', .5)), eaten.mask)), over(oil(pool.mask, 7, 4, 1.9), flat(shine.mask, 'FFFFFF', .7)), over(oil(wisps.mask, 9, 3))


@wheel(NOTHING)
def digest_your_own_mind(new):
    """Where the mind was there is a mouth now, and it is not sorry."""
    who = new().poly([(4.0, 15), (4.4, 12.2), (3.0, 10.2), (2.4, 7.0), (3.2, 4.4), (5.6, 2.6), (8.4, 2.4), (10.6, 3.8), (11.3, 5.6), (11.2, 6.8), (13.0, 9.4), (11.6, 9.9), (12.0, 10.8), (11.2, 11.4), (11.4, 12.6), (10.2, 13.4), (8.4, 13.0), (8.6, 15)])
    hole = new().blob([(3.8, 6.4), (4.8, 4.3), (7.2, 3.6), (9.2, 4.4), (9.9, 6.0), (8.8, 7.9), (6.4, 8.6), (4.4, 8.1)])
    t = new()
    for x, y, h in ((5.2, 4.3, 2.0), (7.0, 3.6, 2.2), (8.7, 4.2, 1.9)):
        tooth(t, x, y, .85, h)
    for x, y, h in ((5.4, 8.6, -1.7), (7.1, 8.7, -1.9), (8.7, 8.0, -1.6)):
        tooth(t, x, y, .85, h)
    shut = new().line([(9.3, 9.3), (10.8, 9.5)], .6)
    disc = new().dot(8, 8, 6.8).mask
    return inside(over(lit(who.mask, *SKIN, r=1.5), under(hole.mask), flat(hole.mask, '3C0A18'), flat(shut.mask, SKIN[0])), disc), inside(stack(under(t.mask), lit(t.mask, *BONE)), hole.mask)


@wheel(NOTHING)
def convergence(new):
    """Everyone, in one place, as one body."""
    spots = [around(8, 8, 4.7, a) for a in range(-90, 270, 72)]
    m = new().dot(8, 8, 2.9)
    for x, y in spots:
        m.line([(x, y), (8, 8)], lambda t: 1.5 + 2.4 * t)
    faces, marks = new(), new()
    for x, y in spots:
        faces.oval(x, y, 1.6, 1.7)
        marks.dot(x - .7, y - .3, .42).dot(x + .7, y - .3, .42).oval(x, y + .8, .5, .4)
    e, iris, p = new().oval(8, 8.1, 2.0, 1.3), new().dot(8, 8.1, 1.1), new().dot(8, 8.1, .5)
    seams = both(*(np.minimum(alpha(under(new().oval(x, y, 1.5, 1.6).mask)), 1 - new().oval(x, y, 1.5, 1.6).mask) for x, y in spots))
    return over(lit(m.mask, *SKIN, r=1.3), flat(seams, SKIN[0], .8), lit(faces.mask, *SKIN, r=1.2), flat(marks.mask, NIGHT)), over(lit(e.mask, *BONE), lit(iris.mask, *WINE), flat(p.mask, NIGHT))


@wheel(NOTHING)
def hunger(new):
    """What it is like to be you: ribs, and a hole that asks."""
    spine = new().line([(8, 3.0), (8, 9.4)], 1.1)
    ribs = new()
    for y, w, d in ((4.0, 3.2, 1.0), (5.9, 3.9, 1.2), (7.8, 3.8, 1.3)):
        for s in (-1, 1):
            ribs.curve([(8, y - .4), (8 + s * w * .7, y - .3), (8 + s * w, y + d * .7), (8 + s * w * .45, y + d + .3)], lambda t: 1.1 - .35 * t)
    hips = new().blob([(3.9, 11.0), (5.4, 10.6), (6.2, 12.4), (8, 13.2), (9.8, 12.4), (10.6, 10.6), (12.1, 11.0), (11.0, 13.2), (8, 14.0), (5.0, 13.2)])
    pit = new().oval(8, 10.9, 2.3, 1.55)
    t = new()
    for x in (6.7, 8.0, 9.3):
        tooth(t, x, 9.5, .6, 1.4)
        tooth(t, x, 12.4, .6, -1.2)
    return halo(pit.mask, 2.0, 'C8344A', .9), over(lit(both(spine.mask, ribs.mask), *BONE)), over(lit(hips.mask, *BONE)), over(flat(pit.mask, '4A0A1A')), over(lit(t.mask, *BONE))


@wheel(NOTHING)
def swallow_your_own_tail(new):
    """It has caught it at last."""
    x, y = 8.2, 8.7
    body = new().line([around(x, y, 4.4, a) for a in range(-98, 206, 6)], lambda t: 1.6 + 1.4 * min(1, t * 1.3))
    marks, belly = new(), new().line([around(x, y, 3.75, a) for a in range(-60, 206, 6)], lambda t: .3 + .6 * min(1, t * 1.6))
    for a in range(-50, 200, 24):
        marks.poly([around(x, y, 5.6, a - 7), around(x, y, 4.5, a), around(x, y, 5.6, a + 7)])
    skull = Image.new('RGBA', (32, 32))
    skull.alpha_composite(grid(('...kkkkk....', '..k33333kk..', '.k3322ee22k.', 'k3222ekk222k', 'k22222222wwk', 'k2222kkkkw..', 'k221kk..k...', 'k22kw.kw....', 'k122wkwwk...', '.k12222211k.', '..kkkkkkkk..'),
                               dict(zip('0123', WINE), k=NIGHT, e='FFD070', w='FFFFFF')), (4, 4))
    return over(lit(body.mask, '5A1224', '8E2A40', 'C4485A', 'F09A98', r=1.0), inside(flat(belly.mask, 'E8B890', .9), body.mask), inside(flat(marks.mask, WINE[0], .9), body.mask)), skull


@wheel(NOTHING)
def the_third_layer(new):
    """Three drawers. The third is open."""
    lid = new().poly([(3.4, 7.2), (4.6, 3.2), (11.4, 3.2), (12.6, 7.2)])
    lidline = new().line([(5.2, 4.6), (10.8, 4.6)], .5)
    hole = new().poly([(3.6, 7.0), (12.4, 7.0), (12.0, 9.6), (4.0, 9.6)])
    box = new().poly([(3.6, 9.2), (12.4, 9.2), (12.0, 13.2), (4.0, 13.2)])
    seams = new().line([(3.8, 11.2), (12.2, 11.2)], .5)
    knobs = new().dot(8, 10.3, .6).dot(8, 12.3, .6)
    t = new()
    for i in range(5):
        x = 4.9 + i * 1.55
        tooth(t, x, 7.0, .72, 1.7)
        tooth(t, x, 9.7, .72, -1.4)
    return halo(hole.mask, 2.4, 'D84A5A', .8), over(lit(lid.mask, *COPPER, r=1.3), flat(lidline.mask, COPPER[0])), over(oil(hole.mask, 4, 4, 1.4, .25)), over(lit(box.mask, *COPPER, r=1.3), flat(seams.mask, COPPER[0]), flat(knobs.mask, COPPER[3])), over(lit(t.mask, *BONE))


# ------------------------------------------------------------------ 16 x 16

# the taotie of the old bronzes, its left half: horns, two eyes over a snout, teeth and no lower jaw.
# k outline; C copper, c its shade, H its light; R wine, r its shade, E its light; W bone, g its shade; e eye, p pupil
PATHWAY_COLORS = {'k': NIGHT, 'H': 'FAD09A', 'C': 'C77B43', 'c': '8C4C24', 'E': 'E2787E', 'R': 'A8324A', 'r': '74192E', 'd': '3C0A18', 'W': 'F2EAD8', 'g': 'B8A488', 'e': 'FFE9A8', 'p': '3C0A18'}
PATHWAY = (
    '.kkk....',
    'kHCCk...',
    'kCkkCkkk',
    'kck.kCkE',
    '.k.kkCER',
    '..kERRRR',
    '.kEkkRRR',
    'kERkekkR',
    'kRRkepkr',
    'kRRRkkRr',
    'krRRRRdR',
    '.krrkkkk',
    '.kWgkWWk',
    '.kWkkWgk',
    '.kgk.kk.',
    '..k.....',
)


def pathway():
    return grid([row + row[::-1] for row in PATHWAY], PATHWAY_COLORS)


def menu_choices():
    """rule_ID and concept_ID on the plate of key 7: the choices inside Eat a Rule, drawn in pictures.py."""
    import pictures
    for name, fn in pictures.PICTURE.items():
        if name.startswith(('rule_', 'concept_')):
            add(name, THROAT, lambda new, fn=fn: _shrunk(fn()))


def _shrunk(image, size=22):
    small = image.resize((size, size), Image.LANCZOS)
    a = np.asarray(small).copy()
    a[..., 3] = np.where(a[..., 3] > 110, 255, 0)
    out = Image.new('RGBA', (32, 32))
    out.alpha_composite(Image.fromarray(a, 'RGBA'), (16 - size // 2, 17 - size // 2))
    return out


def main(assets, sheets=None):
    out, pictures_ = [], []
    menu_choices()

    def save(image, name):
        path = os.path.join(assets, 'textures/gui', name)
        os.makedirs(os.path.dirname(path), exist_ok=True)
        image.save(path)
        out.append(path)
        pictures_.append((image, os.path.basename(name)[:-4]))
    for name, draw in WHEEL.items():
        save(draw(), f'ability_menus/tail_devourer/{name}.png')
    save(pathway(), 'pathway_icons/tail_devourer.png')
    if sheets:
        from generate import wall
        wall([(n, p) for p, n in pictures_], 5, 8).save(os.path.join(sheets, 'icons.png'))
    return out


if __name__ == '__main__':
    print(len(main(*sys.argv[1:3])), 'files')
