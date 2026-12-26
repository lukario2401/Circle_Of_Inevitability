"""Sounds of the five Mythical Forms of the Chaos Primogenitor Pathway (PrimogenitorFxForms). Made by sounds.py: run that.

They are as large as houses: everything here is low, slow and long, and carries far. form_N is heard as a form comes, form_ends_N as it
lets go; the rest while it stands. The Mothers are twigs, leaves, wings and a chord of light (unfinished at 4, whole at 3), the Supreme
is stone, the Valley God an oak, and the last one is a sleeper in a shell of stars.
"""
import numpy as np

from greenwood import *  # noqa: F401,F403
from greenwood import SR, TAU, kit
from sounds import several


def rumble(seconds, *loud, top=260):
    """The ground, far down."""
    return noise(seconds, 32, top) * line(seconds, *(loud or ((0, 1), (seconds, 0)))) * (.7 + .35 * np.clip(wander(seconds, 7), -1, 1))


def nest_storm(seconds, size, thick):
    """Twigs and leaves turn inward, faster, and close."""
    turn = .5 + .5 * np.sin(TAU * np.cumsum(line(seconds, (0, 1.4), (seconds, 6))) / SR)
    out = leaves(seconds, (0, .15), (seconds * .9, 1), (seconds, .8), dry=.8, dense=1 + thick) * (.5 + .5 * turn)
    out += wind(seconds, (0, 180), (seconds, 640), wide=.3) * (.4 + .6 * turn) * np.linspace(.2, 1, int(SR * seconds)) * .8
    put(out, twigs(seconds - .1, int(26 * thick * seconds), 420, 2100, 1.5), 0, .7)
    return out + timber(seconds, (0, 6), (seconds, 34), size=size) * .7


def mother_comes(whole):
    out = silence(4.4 if whole else 3.8)
    put(out, roots(.5, 3, 8, 26), 0, .9)
    put(out, breaks_open(3), 0, .7)
    put(out, nest_storm(1.32, 3 + 2 * whole, 1 + .5 * whole) * line(1.32, (0, 1), (1.2, .8), (1.32, .5)), 0, .5)
    if whole:
        for k in range(4):
            put(out, both(cloak(.5, 1.1, 70) * .8, husk(5), timber(.4, (0, 8), (.4, 22), size=4) * .5), .3 + .2 * k, .4)
    put(out, rumble(1.6, (0, .5), (1.3, 1), (1.6, 0)), 0, .8)
    dip(out, 1.3, .08, .06)
    put(out, both(hard(thud(56, 520, .6), 2), log_(70, .6), blow(300, 5000, .12, 26) * 1.5), 1.3, 1.7)
    if whole:
        put(out, light(('D3', 'A3', 'D4', 'F#4', 'A4'), 2.9, .06, 1.2), 1.3, 1.5)
        for k in range(6):
            put(out, both(chip(chance(1500, 2600)), glass(step((4, 2, 5, 3, 6, 4)[k], 'D5'), .8, 5, .003)), 1.36 + .15 * k, .22)
    else:
        put(out, light(('D3', 'A3', 'E4'), 2.3, .06, 1.0), 1.3, 1.3)
    put(out, wing(5 + 2 * whole, 1.2, 1), 1.9 - .26, 1.3)
    if whole:
        put(out, wing(6, 1.2, .5), 1.96 - .26, .8)
    return room(out, 1.8, .3, 2800)


def form_4():
    """Roots break out of the ground; a storm of twigs and leaves closes (1.3 s); one young, unfinished chord of light; two wings beat once (1.9 s)."""
    return mother_comes(False)


def form_3():
    """The same storm, fuller; bark folds like a heavy robe; the chord is whole (1.3 s), bells of eggshell, two great wings (1.9 s)."""
    return mother_comes(True)


def form_2():
    """Slabs heave out of the ground (0.6 s); a statue stands itself up, block on block (to 2.1 s); stone sleeves slide."""
    out = silence(4.4)
    put(out, both(breaks_open(5), crack(.6, 160)), 0, 1.0)
    put(out, rumble(3.2, (0, 1), (2.1, .8), (3.2, 0)), 0, .45)
    put(out, slides(.65, (0, 9), (.65, 30), size=5), 0, .8)
    for k in range(6):
        at = .55 + .3 * k
        put(out, slides(.28, (0, 14), (.28, 40), size=4.5 - .4 * k), at - .27, .28)
        dip(out, at, .3, .05)
        put(out, both(slab(5.5 - .5 * k), blow(200, 3600, .08, 45) * .7), at, .95 + .06 * k)
    dip(out, 2.1, .2, .06)
    put(out, both(hard(thud(44, 480, .9), 2.6), slab(6), blow(200, 4200, .1, 32)), 2.1, 1.5)
    put(out, slides(.9, (0, 26), (.4, 44), (.9, 10), size=3), 2.2, .6)
    put(out, stones(1.4, 12, 100, 520, .7), 2.15, .45)
    put(out, soil(2.4, (0, .8), (2.4, 0), coarse=3), .3, .25)
    return room(hard(out, 1.2), 2.0, .28, 1700)


def form_1():
    """A sprout pops; then the ground creaks open wider and wider while roots run through it (0.9 to 2.9 s); wood stretches like the ropes of a ship."""
    out = silence(4.6)
    put(out, both(pops(.03, 1, 420, 430) * 1.2, leaves(.25, (0, 1), (.25, 0), dry=0)), 0, .7)
    put(out, soil(.8, (0, .3), (.8, .6)), .12, .4)
    put(out, rumble(3.4, (0, 0), (.4, .5), (2.4, 1), (3.4, 0), top=320), .7, 1.2)
    for k in range(5):
        put(out, both(breaks_open(1.8 + 1.1 * k), roots(.7, 2 + k, 8, 26)), .88 + .4 * k, .45 + .13 * k)
    put(out, timber(2.4, (0, 22), (1.4, 9), (2.4, 5), size=6), .9, 1.0)
    put(out, timber(2.0, (0, 12), (2.0, 7), size=9, dry=.1), 1.6, 1.0)
    for k in range(4):
        put(out, through(taut(.55, ('D2', 'F2', 'A2', 'D3')[k], ('G2', 'A2', 'D3', 'G3')[k], .5), (180, 60, 1), (420, 120, .7), (980, 300, .3), floor=.05), 1.3 + .5 * k, .35)
    return room(hard(out, 1.15), 2.0, .28, 1900)


def form_0():
    """Stars fall in from all sides, thin glass whistles (to 1.2 s); something enormous turns in its sleep. shell_closes follows at 1.4 s."""
    out = silence(3.6)
    for k in range(10):
        d = chance(.35, .6)
        at = .02 + .075 * k
        f = chance(1500, 2900)
        put(out, wind(d, (0, f), (d, f * .55), wide=.05) * np.linspace(.1, 1, int(SR * d)) ** 1.4 * shape(d, .01, .03), at, .28)
        put(out, both(glass(step(int(chance(0, 9)), 'D5'), .9, 5, .002), inside(tap(110, 500, .12)) * .4), at + d, .22)
    put(out, rumble(3.2, (0, .2), (1.2, 1), (3.2, 0), top=170), 0, 1.4)
    put(out, sub(line(3.2, (0, 30), (1.3, 49), (3.2, 36.7)), 3.2, .5, 1.2, .7), 0, .7)
    put(out, tone(breath(2.0, True, .3), (100, 4), (700, 0), (3000, -14)), .3, 1.0)
    put(out, timber(1.6, (0, 5), (.8, 11), (1.6, 4), size=10, dry=.05), .7, .8)
    put(out, hums('D3 1.4 M, F#3 .9 M', 1, 'bass', .9, seconds=3.0), .4, .7)
    return room(out, 2.4, .4, 2400)


# ------------------------------------------------------------------ and they let go

def form_ends_4():
    """A nest comes apart, twig by twig, and a gust takes it up and away (1.2 s)."""
    out = silence(2.8)
    put(out, both(timber(.6, (0, 30), (.6, 7), size=3), log_(80, .4) * .5), 0, .8)
    put(out, twigs(1.4, 36, 420, 2200, .8), 0, .9)
    put(out, leaves(2.3, (0, .3), (.5, 1), (2.3, 0), dry=.9), .05, .7)
    put(out, wind(2.2, (0, 220), (.8, 620), (2.2, 980), wide=.25) * hill(2.2, .35, .9, 1.4), .15, .9)
    return room(out, 1.3, .28, 3200)


def form_ends_3():
    """The same and larger; eggshell patters down; the chord of light goes out slowly."""
    out = silence(4.0)
    put(out, both(timber(.8, (0, 26), (.8, 6), size=5), log_(66, .6)), 0, .9)
    put(out, twigs(1.7, 48, 360, 2000, .8), 0, .8)
    put(out, leaves(2.8, (0, .4), (.6, 1), (2.8, 0), dry=.8), .05, .7)
    put(out, wind(2.8, (0, 200), (.9, 560), (2.8, 900), wide=.25) * hill(2.8, .35, .9, 1.4), .15, .8)
    for _ in range(16):
        put(out, chip(chance(1300, 3000)), .4 + chance() * 1.7, chance(.15, .5))
    fading = light(('D3', 'A3', 'D4', 'F#4'), 3.2, .15, 1.2, release=2.6)
    put(out, opening(fading, (0, 6000), (3.2, 260)), .15, 1.0)
    return room(out, 1.8, .32, 2800)


def form_ends_2():
    """A vault caves in (0.9 s); arms, shoulders and gown of stone come down one after another (to 1.4 s); rubble settles; long dust."""
    out = silence(4.6)
    put(out, both(crack(.8, 170), slides(.7, (0, 40), (.7, 12), size=4)), 0, .9)
    for k, at in enumerate((.3, .55, .72, .95, 1.12, 1.4)):
        dip(out, at, .4, .04)
        put(out, both(slab(6 - .4 * k), hard(thud(40 + 5 * k, 520, .7), 2.4), blow(200, 3600, .08, 45) * .7), at, .9 + (.4 if k in (3, 5) else 0))
    put(out, stones(2.0, 34, 80, 560, .7), .3, .5)
    put(out, rumble(3.4, (0, .5), (1.2, 1), (3.4, 0)), 0, .6)
    put(out, soil(3.0, (0, .6), (.8, 1), (3.0, 0), coarse=3), .5, .45)
    put(out, noise(2.8, 300, 2600) * hill(2.8, .2, .8, 1.8), 1.0, .3)
    return room(hard(out, 1.2), 2.0, .28, 1700)


def form_ends_1():
    """Every leaf lets go at once with one great sigh (0.1 to 0.9 s); the bare trunk slides back into the ground (to 2.2 s); a tap on hollow wood (2.5 s)."""
    out = silence(4.2)
    put(out, leaves(2.2, (0, .2), (.18, 1), (2.2, 0), dry=.5, dense=1.8, low=750), 0, 1.3)
    put(out, tone(breath(1.5, False, .42), (100, 3), (900, 0), (4500, -8)), .03, .9)
    put(out, both(rumble(1.9, (0, .2), (.9, 1), (1.9, .1)), slides(1.6, (0, 24), (1.6, 7), size=6) * .7), .6, 1.3)
    put(out, timber(1.6, (0, 20), (1.6, 5), size=8), .65, .9)
    out = room(hard(out, 1.1), 1.6, .26, 2200)
    dip(out, 2.5, .12, .1)
    put(out, room(both(log_(155, .5), wood(420, .1) * .4), 1.4, .4, 2200), 2.5, .8)
    return out


def form_ends_0():
    """A shell of glass drifts apart without breaking; threads let go one by one; the last star goes out."""
    out = silence(4.6)
    for k in range(7):
        put(out, tuned_glass(chance(1.0, 1.7), up('D4', (0, 7, 12, 4, 9, 14, 2)[k]), up('D4', (0, 7, 12, 4, 9, 14, 2)[k] - 3), .003), .22 * k, .24)
        put(out, pluck(up('D5', -3 * k), .9, .4, .4), .25 + .3 * k, .4)
    put(out, stars(2.4, 12, 'D5', 10, 4), .1, .22)
    put(out, tone(breath(2.6, False, .33), (100, 4), (700, 0), (3000, -14)), .1, .7)
    put(out, sub(line(3.0, (0, 40), (3.0, 27)), 3.0, .2, 1.8, .5), 0, .5)
    put(out, bent(rubbed('A5', 1.6, .05, 1.3), line(1.6, (0, 0), (1.0, 0), (1.6, -2))), 2.7, .16)
    return room(out, 2.2, .4, 3000)


# ------------------------------------------------------------------ while they stand

def wing_beat(i):
    """One slow beat of very large wings, with twigs in it."""
    return room(wing(6 + .8 * i, 1.25 + .05 * i, 1), .7, .18, 2200)


def form_rustles(i):
    """Leaves and loose twigs drift and tick against each other."""
    out = leaves(2.0, (0, 0), (.5, .7), (.9, .3), (1.4, .8), (2.0, 0), dry=.7, low=750, high=6000) * .9
    put(out, twigs(1.7, 7, 700, 2100, 1), .1, .3)
    put(out, timber(.9, (0, 5), (.9, 9), size=4, dry=.1), .4 + .2 * i, .25)
    return room(out, .8, .22, 3200)


def form_hums(i):
    """A warm low hum out of a hollow tree, and a light in it: the lullaby, a few notes at a time."""
    tune = ('A3 .7 oM, F#3 .4 M, G3 .4 M, A3 1.2 oM', 'A3 .7 oM, F#3 .7 M, E3 .6 M, D3 1.4 oM', 'D3 .6 oM, E3 .5 M, F#3 .9 oM, D3 .9 oM')[i]
    one = tone(hums(tune, 1, 'alto', .3, effort=.4), (150, -7), (260, 0), (450, 7), (900, 7), (2500, 0))
    out = put(silence(len(one) / SR + .2), one, 0, 1)
    long = len(one) / SR
    put(out, through(sum(rubbed(n, long, .8, 1.2) for n in ('D3', 'A3')) + noise(long, 100, 900) * .2, (146, 40, 1), (293, 60, .6), (440, 90, .3)) * shape(long, .5, 1.0), 0, .15)
    return room(out, 1.2, .3, 1900)


def seed_falls(i):
    """A husk comes loose from a nest; a small wing whirrs downward (0.65 s)."""
    out = silence(.95)
    put(out, both(husk(1.2), twig(700 + 90 * i) * .5), 0, .7)
    beat = (.5 + .5 * np.sin(TAU * np.cumsum(line(.62, (0, 26), (.62, 44))) / SR)) ** 1.5
    put(out, filtered(noise(.62, 260, 6000) * (.15 + .85 * beat), (0, (1700, 380, 1), (3600, 800, .5)), (.62, (1000, 300, 1), (2300, 700, .5)), floor=.08) * shape(.62, .06, .05), .06, .9)
    return room(out, .5, .16, 3600)


def seed_lands(i):
    """A nut drops into moss; roots crackle for a moment."""
    out = silence(.9)
    put(out, both(wood(480 + 60 * i, .1), tap(115, 500, .16), noise(.09, 160, 1500) * dies(.09, 35, .001) * .7), 0, 1)
    put(out, roots(.35, .7, 24, 60), .1, .45)
    return room(out, .4, .14, 3000)


def supreme_lifts():
    """A dome of stone is lifted onto two stone hands (to 0.8 s); it sits; and the sky in it opens with a far cold chord."""
    out = silence(4.2)
    put(out, slides(.82, (0, 10), (.7, 34), (.82, 20), size=5), 0, 1.0)
    put(out, rumble(1.6, (0, .6), (.8, 1), (1.6, 0)), 0, .9)
    dip(out, .8, .2, .06)
    put(out, both(slab(6), hard(thud(45, 520, .8), 2.4), blow(200, 3600)), .8, 1.5)
    put(out, soil(1.2, coarse=2), .85, .4)
    put(out, light(('D4', 'A4', 'E5', 'B5'), 3.0, .7, .7), .95, .9)
    put(out, stars(2.0, 12, 'D6', 9, 4, 1), 1.2, .22)
    return room(out, 2.4, .38, 3000)


def supreme_strains(i):
    """Stone bears a weight and gives way by a hair."""
    out = silence(1.6)
    put(out, both(crack(.4, 170 + 30 * i), log_(62, .4) * .4, hard(thud(58, 420, .35), 1.8) * .6), .02, .9)
    put(out, slides(.4, (0, 9), (.4, 6), size=4), .03, .5)
    put(out, soil(1.1, (0, 1), (1.1, 0)), .15, .55)
    return room(out, 1.4, .3, 1600)


def oak_crown():
    """A crown of leaves as large as a house bursts open: a hundred sails filled at once; birds fly up."""
    out = silence(4.2)
    for k in range(9):
        put(out, both(husk(6), cloak(.45, 1, 70) * .8), .025 * k + chance(0, .02), .6)
    put(out, both(hard(thud(48, 620, .8), 2.4), noise(.3, 120, 3200) * dies(.3, 14, .002)), 0, 1.0)
    put(out, leaves(3.6, (0, .3), (.12, 1), (.9, .55), (1.5, .75), (3.6, 0), dry=.05, dense=1.8, low=650), 0, 1.3)
    put(out, wind(3.2, (0, 200), (.4, 620), (3.2, 260)) * hill(3.2, .15, .7, 1.5), 0, .9)
    put(out, timber(1.6, (0, 16), (1.6, 4), size=9, dry=.1), .1, .8)
    put(out, light(('D3', 'A3', 'D4', 'F#4', 'A4'), 3.2, .25, 1.2), .1, .9)
    for k in range(9):                                                 # what flies up
        d = .7
        beat = np.abs(np.sin(np.pi * np.cumsum(line(d, (0, 11), (d, 15))) / SR)) ** 2
        put(out, noise(d, 500, 4200) * beat * hill(d, .2, .5, 1.3), .35 + .09 * k, .16)
    put(out, birds(1.8, 9, 2500, .8), .5, .7)
    return room(out, 2.0, .32, 3200)


def oak_creaks(i):
    """A very thick trunk leans in the wind, and comes back."""
    out = silence(3.0)
    put(out, timber(1.3, (0, 5 + i), (.7, 13), (1.3, 6), size=8, dry=.1), 0, 1)
    put(out, timber(1.1, (0, 9), (1.1, 4), size=10, dry=.1), 1.5, .7)
    put(out, inside(noise(2.6, 50, 420) * hill(2.6, .4)), 0, .3)
    return room(out, 1.4, .28, 1700)


def oak_rustles(i):
    """Wind goes through a whole wood, high above."""
    out = leaves(2.6, (0, 0), (.8 + .2 * i, 1), (1.4, .6), (1.8, .85), (2.6, 0), dry=.15, dense=1.6, low=700)
    out += wind(2.6, (0, 260), (1.0, 560), (2.6, 300)) * hill(2.6, .4, 1, 1.2) * .6
    return room(out, 1.4, .3, 3000)


def shell_closes():
    """Plates of glass and eggshell lock into each other all round (0.4 s); then it is quite still."""
    out = silence(2.2)
    for k in range(11):
        put(out, both(log_(chance(150, 300), .22), china(chance(700, 1500), .2, 20, .5) * .5, slides(.06, (0, 60), (.06, 60)) * .3), .038 * k, .45 + .04 * k)
    put(out, both(hard(thud(48, 520, .7), 2.4), log_(64, .7), glass('D5', 1.2, 3, .003) * .4), .42, 1.1)
    out = room(out, 1.4, .3, 2400)
    out *= line(len(out) / SR, (0, 1), (.62, 1), (1.0, .10), (len(out) / SR, 0))
    return out


def shell_cracks():
    """An egg as large as a house cracks; pieces fly off and ring away."""
    out = silence(3.2)
    put(out, both(shell(1.0, 30, 24), crack(.7, 190), hard(thud(52, 700, .7), 2.4), log_(60, .8) * .7), 0, 1.1)
    for k in range(8):
        f = chance(420, 1300)
        put(out, bent(china(f, 1.0, 5, .3), line(1.0, (0, 1), (1.0, -3))), .05 + .11 * k, .28)
    put(out, stars(1.8, 10, 'D5', 10, 4), .1, .22)
    return room(out, 2.2, .36, 3200)


def sleeper_breathes(i):
    """One breath of something huge asleep: in through moss (to 1.8 s), out through a hollow log (4 s)."""
    out = silence(4.5)
    inn = opening(noise(1.8, 45, 2200), (0, 180), (1.7, 760), (1.8, 500), steep=2) * hill(1.8, .8, 1.2, .9)
    gone = through(noise(2.3, 45, 1800), (92, 22, 1), (205, 40, .8), (380, 70, .5), (720, 160, .22), floor=.03) * hill(2.3, .2, .9, 1.4)
    put(out, inn, 0, .8)
    put(out, leaves(1.6, (0, .2), (1.4, .7), (1.6, 0), dry=.1, dense=.5), .1, .10)
    put(out, gone, 2.0, 1.1)
    put(out, inside(sing('D2 1.5 xM', 'bass', 1, effort=.1, breathy=.6, whisper=.4, size=.7, attack=.5, release=.7)), 2.1, .35)
    return room(out, 1.8, .34, 1400)


def sleeper_heart(i):
    """One beat of a great wooden drum under a blanket."""
    out = silence(1.3)
    put(out, both(skin(44 + i, 1.0, .5, .12, 5), log_(74 + 2 * i, .6, .1) * .8, inside(thud(88, 300, .3), .8) * .4), .01, 1)
    return room(out, 1.2, .26, 900)


def sleeper_turns():
    """Scales of bark slide over each other; the shell opens and shuts round it; stars tinkle (2 s)."""
    out = silence(3.8)
    for k in range(8):
        put(out, both(timber(.45, (0, 9), (.45, 24), size=6), slides(.4, (0, 14), (.4, 30), size=3) * .5), .02 + .2 * k, .6)
    put(out, rumble(2.8, (0, .3), (1.0, 1), (2.8, 0), top=180), 0, 1.2)
    put(out, both(log_(70, .7), shell(.5, 12, 16) * .6), 1.0, .7)
    put(out, stars(1.6, 16, 'D5', 11, 4, 1), .9, .3)
    dip(out, 2.0, .4, .06)
    put(out, both(log_(62, .8), hard(thud(50, 460, .6), 2), china(520, .4, 12, .4) * .4), 2.0, 1.0)
    put(out, tone(breath(1.5, False, .33), (100, 4), (700, 0), (3000, -14)), 2.05, .7)
    return room(out, 2.0, .34, 2000)


# ------------------------------------------------------------------ the list

_here = globals()
SOUNDS = {
    **{f'form_{n}': (_here[f'form_{n}'],) for n in (4, 3, 2, 1, 0)}, **{f'form_ends_{n}': (_here[f'form_ends_{n}'],) for n in (4, 3, 2, 1, 0)},
    'wing_beat': several(wing_beat, 4), 'form_rustles': several(form_rustles, 3), 'form_hums': several(form_hums, 3), 'seed_falls': several(seed_falls, 2), 'seed_lands': several(seed_lands, 3), 'supreme_lifts': (supreme_lifts,),
    'supreme_strains': several(supreme_strains, 3), 'oak_crown': (oak_crown,), 'oak_creaks': several(oak_creaks, 3), 'oak_rustles': several(oak_rustles, 3), 'shell_closes': (shell_closes,), 'shell_cracks': (shell_cracks,),
    'sleeper_breathes': several(sleeper_breathes, 2), 'sleeper_heart': several(sleeper_heart, 2), 'sleeper_turns': (sleeper_turns,),
}
SUBTITLES = {
    'form_4': 'An unfinished mother rises', 'form_3': 'A divine mother rises', 'form_2': 'A mountain of stone stands up', 'form_1': 'A giant oak grows', 'form_0': 'Something asleep gathers the stars',
    'form_ends_4': 'A great nest comes apart', 'form_ends_3': 'A divine mother lets go', 'form_ends_2': 'A mountain of stone falls', 'form_ends_1': 'A giant oak sinks away', 'form_ends_0': 'A shell of stars drifts apart',
    'wing_beat': 'Huge wings beat', 'form_rustles': 'Leaves and twigs drift', 'form_hums': 'A hollow tree hums', 'seed_falls': 'A seed whirrs down', 'seed_lands': 'A seed takes root', 'supreme_lifts': 'Stone hands lift the sky',
    'supreme_strains': 'Stone strains', 'oak_crown': 'A great crown of leaves bursts open', 'oak_creaks': 'A giant oak creaks', 'oak_rustles': 'Wind in a giant crown', 'shell_closes': 'A great shell closes', 'shell_cracks': 'A great shell cracks',
    'sleeper_breathes': 'Something huge breathes in its sleep', 'sleeper_heart': 'A great heart beats', 'sleeper_turns': 'Something huge turns in its sleep',
}
QUIET = {'wing_beat': 4, 'form_rustles': 8, 'form_hums': 7, 'seed_falls': 2, 'seed_lands': 2, 'supreme_strains': 5, 'oak_creaks': 5, 'oak_rustles': 6, 'sleeper_breathes': 5, 'sleeper_heart': 7, 'sleeper_turns': 1, 'form_ends_4': 1, 'form_ends_0': 1}
LOUD = {'form_4': .5, 'form_3': 1.5, 'form_2': 2, 'form_1': 2, 'form_0': 1.5, 'form_ends_2': 1.5, 'form_ends_1': 1, 'oak_crown': 2, 'shell_cracks': 1.5, 'shell_closes': 1}
FAR = {'form_4': 32, 'form_3': 32, 'form_2': 32, 'form_1': 32, 'form_0': 32, 'form_ends_4': 28, 'form_ends_3': 28, 'form_ends_2': 32, 'form_ends_1': 32, 'form_ends_0': 32, 'wing_beat': 32, 'form_hums': 24, 'supreme_lifts': 32,
       'supreme_strains': 28, 'oak_crown': 32, 'oak_creaks': 40, 'oak_rustles': 48, 'shell_closes': 32, 'shell_cracks': 32, 'sleeper_breathes': 32, 'sleeper_heart': 32, 'sleeper_turns': 32}
HITS = {'form_4': (26,), 'form_3': (26,), 'form_2': (0,), 'supreme_lifts': (16,), 'oak_crown': (0,), 'shell_cracks': (0,), 'seed_lands': (0,), 'sleeper_turns': (40,), 'form_ends_1': (50,)}
RUNS = {}
SOFT_START = {'form_ends_0', 'wing_beat', 'form_rustles', 'form_hums', 'supreme_lifts', 'oak_creaks', 'oak_rustles', 'sleeper_breathes', 'form_ends_1', 'form_0', 'form_1', 'sleeper_turns'}
