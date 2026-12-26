"""Sounds of key 7 of the Chaos Primogenitor Pathway: Reality, Life, Original Sin (PrimogenitorFxHighest). Made by sounds.py: run that.

Stone, life and stars, larger than anything before: a pillar that held up the sky, giants of five materials, what is given and taken
back, attacks that open an eye, and at last a universe that turns over somebody's head. universe is heard once a second for forty
seconds: it joins itself without a seam (runs_on).
"""
import numpy as np

from greenwood import *  # noqa: F401,F403
from greenwood import SR, TAU, kit
from sounds import several
from sounds_forms import rumble


# ------------------------------------------------------------------ Reality: the pillar

def pillar_falls():
    """Something the size of a house comes down through the clouds: a whistle that becomes a roar, and it strikes (1.2 s)."""
    out = silence(5.2)
    long = 1.22
    comes = np.linspace(.08, 1, int(SR * long)) ** 1.8
    put(out, wind(long, (0, 980), (.7, 520), (long, 240), wide=.12) * comes, 0, .7)
    put(out, opening(noise(long, 40, 7000), (0, 300), (.7, 900), (long, 3400), steep=2) * comes, 0, .65)
    put(out, sub(line(long, (0, 62), (long, 36)), long, .4, .02, 1.3) * comes, 0, .4)
    dip(out, 1.2, .06, .05)
    put(out, hard(both(thud(38, 700, 1.4), boom(33, 1.6, 3) * .9, noise(.25, 80, 5200) * dies(.25, 16, .0006) * 1.2), 2.8), 1.2, 1.6)
    put(out, both(crack(1.0, 150), slab(9), blow(200, 6000, .14, 24) * 1.3), 1.2, 1.5)
    put(out, stones(2.2, 34, 70, 560, .6), 1.25, .8)
    put(out, rumble(3.2, (0, 1), (3.2, 0)), 1.22, 1.3)
    put(out, soil(2.8, (0, 1), (2.8, 0), coarse=3), 1.3, .6)
    return room(hard(out, 1.2), 2.6, .3, 1800)


def pillar_stands():
    """Grit rains off it; then a hard, deep, steady tone of stone."""
    out = silence(3.4)
    put(out, soil(1.4, (0, 1), (1.4, 0), coarse=2), 0, .7)
    put(out, stones(1.0, 7, 200, 900, .7), .05, .35)
    ring = both(bronze(73.4, 3.0, .6, 1.8, .05), sum(rubbed(n, 3.0, .8, 1.6) * g for n, g in (('D3', .8), ('A3', .6), ('D4', .35))))
    put(out, through(ring + noise(3.0, 90, 1400) * .12, (147, 60, 1), (220, 70, .8), (440, 120, .5), floor=.15), .1, .7)
    return room(out, 2.0, .34, 2000)


def only_real(i):
    """A pane of thin glass is pushed flat: one dry clap (0.25 s)."""
    out = silence(1.05)
    put(out, swish(.25, 600, 5200, .9), 0, .4)
    dip(out, .25, .1, .03)
    put(out, both(noise(.04, 500, 7000) * dies(.04, 90, .0005), log_(210 - 15 * i, .2), tap(120, 800, .15), glass(1240, .25, 16) * .3), .25, 1)
    put(out, bent(glass(620, .5, 7), line(.5, (0, 0), (.5, -5))), .26, .3)
    return room(out, .5, .16, 3600)


def pillar_ends():
    """A tower of stone gives way from below: drums of it roll; long dust."""
    out = silence(4.8)
    put(out, both(crack(.9, 180), slides(.8, (0, 34), (.8, 10), size=5)), 0, .9)
    for k, at in enumerate((.3, .7, 1.05, 1.35, 1.7)):
        dip(out, at, .35 if k < 4 else .12, .05)
        put(out, both(slab(7.5 - k), hard(thud(40 + 5 * k, 560, .8), 2.4), log_(58 + 6 * k, .5) * .5, blow(180, 3600, .1, 35)), at, 1.3 - .1 * k if k < 4 else 1.9)
    put(out, stones(2.6, 40, 70, 560, .7), .45, .5)
    put(out, rumble(3.8, (0, .6), (1.0, 1), (3.8, 0)), 0, .7)
    put(out, noise(3.0, 260, 2400) * hill(3.0, .2, .8, 1.8), 1.2, .3)
    return room(hard(out, 1.2), 2.2, .3, 1700)


# ------------------------------------------------------------------ Reality: what gets up

def spirit_wakes():
    """A stone eyelid opens (0.25 s), and a first breath is drawn through wood and grit."""
    out = silence(2.4)
    put(out, slides(.24, (0, 20), (.24, 60), size=1.6), 0, .8)
    dip(out, .25, .3, .04)
    put(out, both(log_(130, .3), bone(620, .08), tap(105, 700, .16)), .25, .9)
    air = through(noise(1.1, 90, 4200) * hill(1.1, .75, 1.1, .8), (190, 50, 1), (430, 90, .8), (980, 220, .4), floor=.08)
    put(out, air, .4, .9)
    put(out, soil(1.0, (0, .4), (.8, 1), (1.0, 0)), .4, .3)
    put(out, light(OLD, 1.6, .5, .8), .7, .5)
    return room(out, 1.2, .3, 2600)


GRAIN = {                                       # what a giant's joint sounds like, how deep it is, how bright its room
    'stone': (lambda s: slides(s, (0, 14), (s, 38), size=3.2), lambda: both(slab(3.2), bone(260, .1)), 46, 2000),
    'earth': (lambda s: soil(s, (0, .8), (s, 1), coarse=3) + roots(s, 2, 8, 20) * .5, lambda: both(inside(thud(60, 420, .5)), breaks_open(2) * .8), 44, 1500),
    'metal': (lambda s: grind(s, (0, 18), (s, 60), stone=((210, 18, 1), (560, 40, .9), (1330, 90, .5), (2900, 300, .22))) * shape(s, .03, .1), lambda: both(anvil(118, 1.2, 4.5) * 1.2, anvil(196, .9, 6) * .7, slab(1.8) * .6), 50, 2800),
    'ice': (lambda s: slides(s, (0, 40), (s, 100), size=.9) * .8 + crumbs(s, int(60 * s), 1500, 6500, .007) * .7, lambda: both(crack(.5, 420), china(430, .7, 7, .7) * .7, slab(1.8) * .8), 54, 4200),
    'wood': (lambda s: timber(s, (0, 8), (s, 26), size=5), lambda: both(log_(82, .6), wood(210, .25), twigs(.4, 7, 350, 1300, .6)), 48, 2200),
}


def giant(what):
    """It stands itself up out of what it was (1 s)."""
    drags, joint, low, dark = GRAIN[what]
    out = silence(2.8)
    put(out, breaks_open(3), 0, .8)
    put(out, drags(1.0), 0, .55)
    put(out, rumble(1.8, (0, .7), (1.0, 1), (1.8, 0)), 0, .35)
    for k, at in enumerate((.3, .55, .78)):
        dip(out, at, .4, .04)
        put(out, both(joint(), blow(250, 3600, .06, 60) * .4), at, .6 + .1 * k)
    dip(out, 1.0, .12, .05)
    put(out, both(joint(), hard(thud(low, 560, .7), 2.4), blow(200, 3600)), 1.0, 1.5)
    if what == 'wood':
        put(out, leaves(1.4, (0, .3), (.3, 1), (1.4, 0), dry=.2), .8, .8)
    put(out, through(noise(.9, 60, 1600), (105, 24, 1), (240, 46, .8), (520, 110, .4), floor=.04) * hill(.9, .3, .8, 1.3), 1.3, .55)          # it breathes
    return room(hard(out, 1.15), 1.4, .26, dark)


def giant_strikes(what, i):
    """A swing, and a blow (0.25 s)."""
    drags, joint, low, dark = GRAIN[what]
    out = silence(1.5)
    put(out, both(swish(.26, 90, 1700, .85), drags(.24) * .5), 0, .38)
    dip(out, .25, .12, .04)
    put(out, both(joint(), hard(thud(low + 6 - 3 * i, 760, .5), 2.4), blow()), .25, 1.2)
    put(out, soil(.6, (0, 1), (.6, 0), coarse=1.5), .3, .4)
    return room(hard(out, 1.15), .8, .2, dark)


def giant_falls(what):
    """It falls apart into what it was, and is a heap (0.75 s)."""
    drags, joint, low, dark = GRAIN[what]
    out = silence(3.0)
    put(out, drags(.5) * np.linspace(1, .4, int(SR * .5)), 0, .7)
    for k, at in enumerate((.1, .34, .54, .75)):
        put(out, joint(), at, .5 + .1 * k)
    dip(out, .75, .12, .05)
    put(out, both(joint(), hard(thud(low - 4, 560, .8), 2.4), blow(200, 3600)), .75, 1.5)
    put(out, {'stone': lambda: stones(1.4, 20, 90, 560, .6), 'earth': lambda: soil(1.7, (0, 1), (1.7, 0), coarse=2.4) * 1.5, 'metal': lambda: both(chain(1.1, 10, 300, 1100), stones(1.0, 6, 200, 700, .6) * .5),
              'ice': lambda: both(shards(18, .9, 900, 3600), crumbs(1.3, 60, 1300, 6500, .008, .6)), 'wood': lambda: both(twigs(1.3, 18, 260, 1500, .7), leaves(1.6, (0, 1), (1.6, 0), dry=.5), topples(4, 240, .2) * .8)}[what](), .72, .85)
    put(out, rumble(2.0, (0, .4), (.6, 1), (2.0, 0)), 0, .7)
    return room(hard(out, 1.1), 1.4, .26, dark)


def arms_itself():
    """A grip twists out of a hand (0.3 s), and a blade sings by itself."""
    out = silence(2.2)
    put(out, through(noise(.28, 260, 3600) * flutter(.28, 28, 60, .7), (640, 150, 1), (1400, 380, .5)), 0, .7)
    put(out, both(anvil(620, .2, 22) * .6, bone(700, .06), tap(130, 800, .12)), .28, .7)
    put(out, whet(.3, 1100, 1900), .3, .6)
    for f, g in ((587, .5), (880, .35), (1176, .2)):
        put(out, steel(f, 1.6, 2.4, .1) * (.6 + .4 * np.sin(TAU * 6 * axis(1.6))), .55, g)
    return room(out, 1.0, .28, 3600)


def armour_closes():
    """Buckles and plates draw tight, one ratchet after another: shut (0.4 s), and a notch tighter every second."""
    out = silence(3.0)
    for k, at in enumerate((.02, .23, .85, 1.85)):
        for j in range(5):
            put(out, both(bone(1100 + 60 * j, .03), anvil(1500 + 70 * j, .06, 50) * .4), at + .03 * j, .35)
        put(out, both(anvil(330 - 22 * k, .3, 14), log_(150 - 10 * k, .2), through(noise(.12, 260, 3200) * hill(.12, .5), (560, 140, 1), (1250, 320, .5)) * .7), at + .17, (.6, 1.1, .8, .7)[k])
    put(out, both(slab(1.2) * .4, tap(120, 800, .16)), .4, .8)
    put(out, timber(1.9, (0, 14), (1.9, 34)), .4, .25)
    put(out, inside(breath(.25, False, 1.0)), 1.05, .5)
    return room(out, .5, .16, 3000)


def weapon_learns():
    """A blade is lifted by nobody and hums: a small question."""
    out = silence(1.9)
    put(out, whet(.22, 1300, 1900), 0, .5)
    for at, f in ((.28, 'A4'), (.58, 'E5')):
        put(out, both(steel(kit.hz(f), 1.1, 3, .15) * (.65 + .35 * np.sin(TAU * 7 * axis(1.1))), rubbed(f, .9, .08, .5) * .3), at, .5)
    put(out, swish(.35, 400, 3600, .5), .2, .3)
    return room(out, 1.0, .28, 4000)


def weapon_strikes(i):
    """It is swung by nobody (0.15 s)."""
    out = silence(.75)
    put(out, swish(.16, 600, 6000, .8), 0, .4)
    dip(out, .15, .12, .03)
    put(out, both(blow(700, 8500, .05, 70), tap(125, 900, .14), steel(1180 + 110 * i, .4, 14, .3) * .3), .15, 1)
    return room(out, .4, .14, 4200)


# ------------------------------------------------------------------ Reality: the laws of the world

def world_strikes_back(law, i=0):
    """One small clear sign for each: the world has taken a side."""
    out = silence(1.3)
    if law == 'weight':                                                # an anvil in the hand
        put(out, bent(swish(.26, 200, 1800, .8), line(.26, (0, 4), (.26, -8))), 0, .3)
        dip(out, .25, .1, .04)
        put(out, both(anvil(130, .7, 7) * .9, hard(thud(62, 520, .45), 2.2), blow(300, 3600, .06, 60) * .7), .25, 1.2)
    elif law == 'ground':                                              # it closes round the feet
        put(out, both(soil(.5, (0, 1), (.5, .2), coarse=2), slides(.3, (0, 20), (.3, 60), size=1.5) * .7), 0, .9)
        put(out, both(slab(1.4), log_(110, .25)), .3, .9)
    elif law == 'distance':                                            # a carpet pulled away
        put(out, bent(noise(.36, 200, 5200) * hill(.36, .5, .7, 1.4), line(.36, (0, 7), (.36, -9))), 0, .6)
        dip(out, .35, .12, .04)
        put(out, tone(tap(120, 500, .2), (100, 0), (900, -4)) + blow(300, 3000, .2, 45) * .6, .35, 1.1)
        put(out, room(bone(800, .05), 1.0, 1.0, 1800), .35, .4)
    elif law == 'air':                                                 # there is none
        put(out, breath(.4, True, 1.2), 0, .7)
        put(out, both(pops(.03, 1, 240, 250) * 1.3, tap(130, 600, .12), china(980, .3, 14, .3) * .4), .4, .9)
        put(out, inside(noise(.7, 60, 500) * hill(.7, .1)), .42, .5)
    elif law == 'edges':                                               # they have gone round
        put(out, bent(whet(.3, 1700, 1100, False), line(1.1, (0, 0), (1.1, -7)))[:int(SR * .5)] * shape(.5, .004, .2), 0, .8)
        put(out, both(wood(260, .15), cloth(.15, 20) * .5), .28, .8)
    else:                                                              # a spike
        put(out, both(crack(.4, 300), slides(.2, (0, 60), (.2, 110), size=1.2), hard(thud(74, 800, .3), 2.2)), 0, 1)
        put(out, stones(.6, 7, 220, 1000, .6), .08, .45)
    return room(out, .7, .2, 2800)


# ------------------------------------------------------------------ Life

def proliferates():
    """A heartbeat in wood that doubles; and everything rustles twice."""
    out = silence(3.2)
    for n in range(5):
        for j in range((1, 2, 3, 4, 5)[n]):
            at = .1 + .3 * n + .26 * j / (n + 1)
            put(out, both(log_(92 + 14 * at, .3, .3), inside(thud(66, 420, .25)) * .8), at, .75 if j == 0 else .5)
    for at in (.4, .52, 1.0, 1.12, 1.3, 1.42):
        put(out, leaves(.5, (0, 1), (.5, 0), dry=.1), at, .5)
    put(out, light(('D3', 'A3', 'D4', 'A4'), 1.9, .6, 1.0), .9, .7)
    put(out, light(('D4', 'F#4', 'A4', 'D5'), 1.6, .4, .8), 1.3, .5)
    return room(out, 1.2, .28, 3000)


def twin(i):
    """Bark splits down the middle; and there is a second breath beside the first (1.1 s)."""
    out = silence(2.3)
    put(out, inside(tap(90, 420, .25)), .25, .6)
    put(out, timber(1.1, (0, 12), (1.1, 80), size=1.3), 0, .6)
    put(out, rip(.3, .6), .8, .5)
    dip(out, 1.1, .3, .04)
    put(out, both(log_(170, .2), twig(600), husk(1.5)), 1.1, 1.0)
    put(out, light(('D4', 'A4'), .9, .1, .4), 1.12, .4)
    put(out, breath(.3, True, 1.1), 1.3, .45)
    put(out, breath(.3, True, 1.18), 1.43, .4)
    return room(out, .7, .22, 3200)


def overgrows():
    """Bark, buds and roots, more and more (2 s)."""
    out = silence(2.8)
    grow = line(2.4, (0, .8), (.5, 1), (1.6, .8), (2.4, .4))
    put(out, roots(2.4, 1.2, 9, 46) * grow, 0, .9)
    put(out, timber(2.2, (0, 7), (2.2, 38), size=2), .1, .7)
    put(out, pops(2.0, 16, 200, 640), .2, .4)
    put(out, leaves(2.3, (0, .1), (1.8, 1), (2.3, 0), dry=.1), .2, .6)
    return room(out, .7, .2, 2800)


def revokes():
    """A breath is drawn out of a room; the light goes out (0.5 s); a husk stands there, drying, and falls (1.2 s)."""
    out = silence(3.2)
    put(out, both(breath(.5, True, .7) * 1.1, back(noise(.5, 120, 3200) * dies(.5, 7, .01)) * .8), 0, .9)
    put(out, bent(light(WHOLE, .55, .03, .6)[:int(SR * .5)] * shape(.5, .01, .012), line(.5, (0, 0), (.3, 0), (.5, 3))), 0, .7)
    out = room(out, .4, .12, 3000)
    hush(out, .505, 1.19)
    put(out, crush(.6, 700, 3600, 5, .5) * line(.6, (0, .3), (.6, 1)), .56, .22)
    fall = silence(1.9)
    put(fall, both(husk(2.6), log_(105, .3) * .7, inside(thud(68, 420, .4)) * .8, blow(300, 4200) * .5), 0, 1)
    put(fall, leaves(1.4, (0, 1), (1.4, 0), dry=1), .02, .8)
    put(fall, crush(.5, 600, 4200, 14, .5), .03, .4)
    return put(out, room(fall, .9, .24, 2800), 1.2, 1.0)


def revoked_partly():
    """The same breath, but it is torn off halfway (0.9 s)."""
    out = silence(2.1)
    put(out, both(breath(.9, True, .7) * 1.1, back(noise(.9, 120, 3200) * dies(.9, 4, .01)) * .8), 0, .9)
    put(out, taut(.9, 'D3', 'A3', .06), 0, .25)
    put(out, light(WHOLE, 1.4, .03, .5) * line(1.4, (0, 1), (.88, .8), (.92, .25), (1.4, 0)), 0, .5)
    dip(out, .9, .3, .04)
    put(out, both(rip(.16, 1.2), lets_go('A3', .4), tap(110, 700, .18)), .9, 1.0)
    put(out, leaves(.7, (0, 1), (.7, 0), dry=1), .92, .5)
    return room(out, .7, .2, 3000)


def truly_rises():
    """A chord of light opens downward; a heart starts in wood (1 s); the first breath; and nothing is missing."""
    out = silence(4.0)
    for k, note in enumerate(('A5', 'F#5', 'D5', 'A4', 'D4')):
        put(out, both(glass(note, 1.4, 3, .004), rubbed(note, 2.6 - .1 * k, .1, 1.6) * .4), .18 * k, .15)
    dip(out, 1.0, .1, .06)
    for at, g in ((1.0, 1), (1.25, .75), (1.9, .8), (2.15, .6)):
        put(out, both(log_(94, .35, .3), inside(thud(70, 420, .3)), blow(300, 3000, .05, 70) * .5), at, 1.4 * g)
    put(out, light(('D3', 'A3', 'D4', 'F#4', 'A4'), 2.8, .1, 1.2), 1.0, .9)
    put(out, breath(.55, True, .95), 1.4, .7)
    put(out, both(leaves(1.5, dry=0), pops(1.2, 9) * .5), 1.3, .5)
    return room(out, 1.6, .32, 3800)


def another_self():
    """A shell cracks from within; and inside a head a second voice hums."""
    out = silence(3.5)
    for k in range(3):
        put(out, both(egg(420 + 40 * k), chip(1700)), .1 + .24 * k, .5 + .12 * k)
    put(out, shell(.35, 12, 1.5), .8, .9)
    one = hums('A4 .5 M, F#4 .35 M, G4 .35 M, A4 .9 M', 1, 'alto', .1)
    put(out, one, .95, .8)
    put(out, bent(one, line(len(one) / SR, (0, -.35), (1.2, .1), (3, 0))), .98, .6)
    put(out, whispers(1.3, 3, 5) * hill(1.3, .4), .95, .2)
    return room(out, .7, .2, 2800)


def self_sleeps():
    """The hum sinks away; a lid closes."""
    out = silence(2.2)
    one = hums('A4 .5 M, F#4 .4 M, D4 .7 M', 1, 'alto', .4)
    put(out, bent(one, line(len(one) / SR, (0, 0), (1.0, 0), (2.0, -5))), 0, .9)
    put(out, both(husk(1.3), wood(420, .1) * .5), 1.5, .5)
    return room(out, .8, .24, 2200)


# ------------------------------------------------------------------ Original Sin

def lid_opens(freq=900):
    """A small eye."""
    return both(bone(freq, .04), chip(freq * 1.7, .05) * .6, bubbles(.04, 1, freq * .5, freq * .6, .03) * .4)


def attacks_live():
    """A hush; then hundreds of small eyes open, with ticks of glass."""
    out = silence(3.0)
    put(out, back(noise(.6, 100, 3600) * dies(.6, 6, .02)), 0, .7)
    put(out, inside(tap(70, 420, .35)), .6, .9)
    for _ in range(46):
        put(out, lid_opens(chance(600, 1500)), .62 + chance() ** 1.2 * 1.3, chance(.12, .5))
    put(out, light(('D3', 'A3', 'C4', 'E4'), 2.2, .5, 1.1), .6, .8)
    put(out, stars(1.4, 10, 'D5', 9, 6, 1), .7, .16)
    return room(out, 1.4, .32, 3000)


def attack_born(i):
    """Something fast stops in the air with a gasp; one eye opens (0.2 s); it chirps."""
    out = silence(1.1)
    put(out, bent(swish(.16, 700, 7000, .5), line(.16, (0, 4), (.16, -8))), 0, .7)
    put(out, breath(.16, True, 1.5), .03, .5)
    dip(out, .2, .15, .03)
    put(out, lid_opens(1000 + 90 * i), .2, 1.0)
    d = .13
    way = line(d, (0, 900), (d * .5, 1350 + 120 * i), (d, 1150)) * (1 + .02 * wander(d, 60))
    put(out, kit.throat(way, .4, 7000, 2.2, 1.2)[0] * hill(d, .35, .8, 1.2) + noise(d, 900, 4200) * hill(d, .3) * .3, .36, .22)
    return room(out, .7, .22, 3600)


def attack_creature(what):
    """A small creature of it: how it is made, and one call."""
    out = silence(1.5)
    if what == 'fire':
        put(out, both(whoomp(.6, .6), flames(1.0, .7, 26) * hill(1.0, .2, .5, 1.4)), 0, 1)
        first, last, low = 620, 940, 3200
    elif what == 'lightning':
        for k in range(6):
            put(out, both(noise(.03, 1200, 10000) * dies(.03, 150, .0003), splits(.08, 1200)), .06 * k + chance(0, .03), chance(.4, .9))
        first, last, low = 980, 1500, 5000
    elif what == 'frost':
        put(out, both(crumbs(.7, 60, 1600, 7000, .006), splits(.3, 900), china(1300, .4, 12, .4) * .5), 0, .9)
        first, last, low = 1250, 1050, 5000
    elif what == 'dark':
        put(out, both(eats_light(.55), inside(tap(76, 420, .3))), 0, 1)
        first, last, low = 330, 210, 1800
    elif what == 'light':
        put(out, light(('D5', 'F#5', 'A5'), 1.1, .06, .3), 0, .9)
        first, last, low = 1100, 1650, 5000
    else:                                                              # force: a small round weight that hums
        put(out, both(hard(thud(84, 620, .3), 1.8), swish(.3, 200, 2600, .15), log_(120, .3) * .6), 0, 1)
        first, last, low = 440, 520, 2600
    d = .26
    way = line(d, (0, first), (d * .5, last), (d, (first + last) / 2)) * (1 + .025 * wander(d, 50))
    call = kit.throat(way, .5, 7000, 2.0, 1.1)[0] * flutter(d, 34, 26, .5) * hill(d, .3, .7, 1.2) + noise(d, first, first * 4) * hill(d, .3) * .5
    put(out, call, .45, .3)
    return room(out, .7, .2, low)


def sword_bites(i):
    """Steel goes limp like a wet rope; then teeth (0.45 s)."""
    out = silence(1.2)
    put(out, bent(steel(1150, .5, 5, .4), line(.5, (0, 0), (.25, -9), (.5, -16))), 0, .6)
    put(out, bent(whet(.2, 1500, 1200, False)[:int(SR * .3)] * shape(.3, .004, .1), line(.3, (0, 0), (.3, -8))), 0, .4)
    put(out, cloth(.3, 18, 200, 2600), .1, .5)
    dip(out, .45, .25, .04)
    put(out, both(snap(.8 + .1 * i, .4, 6), anvil(900, .1, 30) * .3), .45, 1.0)
    put(out, chews(2, .1, .4), .56, .3)
    return room(out, .4, .13, 3000)


def original_sin():
    """A bell under the world; a crowd breathes in; and everything leans."""
    out = silence(5.2)
    put(out, both(bronze(55, 4.6, .5, 1.4, .7), bell('D2', 4.4, .6, .5), boom(36.7, 1.8, 2.4) * .8), 0, 1.3)
    put(out, tone(breath(2.0, True, .6), (100, 2), (1200, 0), (5000, -10)), .7, .8)
    for note, who, g in (('D3', 'bass', .9), ('Eb3', 'bass', .5), ('A3', 'tenor', .7), ('Bb3', 'tenor', .45), ('D4', 'alto', .5)):
        one = choir([(0, 2.8, kit.midi(note), 'Mo', 1)], who, 1, 4, seconds=3.8, effort=.2, breathy=.35, attack=1.1, release=1.0, teeth=0)
        put(out, bent(one, line(3.8, (0, 0), (1.4, 0), (3.8, -2))), .7, g * .8)
    put(out, whispers(2.6, 6, 5) * hill(2.6, .5), 1.1, .3)
    put(out, timber(2.4, (0, 5), (2.4, 9), size=10, dry=.1), 1.2, .7)
    put(out, rumble(4.0, (0, .4), (1.6, 1), (4.0, 0), top=200), .2, 1.0)
    return room(out, 2.6, .4, 2200)


def sins(i):
    """A thorn ticks on glass. (Every two seconds.)"""
    out = silence(.45)
    put(out, both(bone(1500 + 60 * i, .03), glass('A5', .3, 16 + 2 * i, .0008) * .4), 0, 1)
    return room(out, .5, .22, 3600)


def sin_takes(what):
    """It has done harm again, and something in it is corrupted."""
    out = silence({'all': 3.0, 'spirit': 2.6}.get(what, 1.5))
    if what in ('body', 'all'):                                        # bark cracks over it
        put(out, both(timber(.5, (0, 30), (.5, 10), size=1.8), crush(.4, 300, 2600, 13, .6), log_(120, .25), hard(thud(80, 620, .3), 2) * .7), 0, .9)
    if what in ('mind', 'all'):                                        # whispers turn round
        one = whispers(.6, 5, 7, .8)
        put(out, back(one) * np.linspace(.1, 1, len(one)), 0, .6)
        put(out, one * np.linspace(1, 0, len(one)), .6, .6)
        put(out, both(bone(700, .06), tap(115, 600, .15)), .6, .5)
    if what in ('spirit', 'all'):                                      # a flame drawn out of a glass
        put(out, eats_light(.8, .8), 0, .8)
        for note in ('A4', 'C5', 'E5'):
            put(out, bent(rubbed(note, 1.1, .05, .8), line(1.1, (0, 0), (.8, 0), (1.1, -7))), 0, .13)
        put(out, both(glass('D5', .6, 8), noise(.05, 700, 5000) * dies(.05, 60, .001)), .8, .4)
        put(out, both(inside(tap(74, 420, .35)), back(noise(.5, 90, 1600) * dies(.5, 6, .02))[-int(SR * .05):] * .3), 1.8, .7)
        put(out, back(noise(.7, 90, 1800) * dies(.7, 5, .02)) * .9, 1.1, .4)
    if what == 'all':
        put(out, bent(light(OLD, 2.2, .05, 1.2), line(2.2, (0, 0), (.4, 0), (2.2, -5))), .95, .9)
        dip(out, .95, .12, .05)
        put(out, both(bronze(73.4, 1.9, .9, .8, .6), hard(thud(56, 620, .5), 2.2), blow(250, 4200) * 1.1), .95, 1.7)
    return room(out, 1.0, .26, 2800)


# ------------------------------------------------------------------ Unborn

def unborn():
    """A clock unwinds, faster; and very far off there is a lullaby."""
    out = silence(4.2)
    at, gap = 0, .24
    while at < 2.4:
        put(out, both(wood(560 + 60 * (int(at * 10) % 2), .07), bone(1100, .03) * .5, log_(180, .1) * .3), at, .6)
        at, gap = at + gap, max(.035, gap * .87)
    put(out, taut(1.4, 'D4', 'D3', .1), .9, .25)
    put(out, hums(LULLABY, .5, 'alto', 1.0, breathy=.4), .5, .7)
    put(out, both(lets_go('D4', .5), husk(1.2)), 2.42, .5)
    return room(out, 1.0, .28, 2600)


def younger(i):
    """One step back: a page is turned back; a toothed wheel; one note of a music box."""
    out = silence(1.6)
    put(out, back(rustle(.4, 34, 900)), 0, .8)
    for k in range(5):
        put(out, bone(1300 - 80 * k, .03), .06 + .06 * k, .3)
    put(out, both(husk(.9), tap(120, 500, .14)), .42, .6)
    for k, note in enumerate((('D5', 'A5', 'F#5'), ('D5', 'F#5', 'A5'), ('D5', 'A4', 'F#5'))[i]):
        put(out, music_box(note, 1.0), .45 + .13 * k, .24 - .02 * k)
    return room(out, .8, .26, 3600)


def unborn_egg():
    """A shell closes, softly; one beat in it."""
    out = silence(1.7)
    for k in range(4):
        put(out, both(chip(1500 + 150 * k), egg(520 + 40 * k) * .6), .055 * k, .45)
    put(out, both(egg(330), log_(140, .3) * .6), .28, .9)
    put(out, inside(heartbeat(.6, 66, .17)), .75, .4)
    put(out, light(('D4', 'A4'), 1.1, .3, .6), .3, .35)
    return room(out, .8, .25, 3000)


def unborn_breaks():
    """The shell is burst from outside; and the years come back in one rush (0.1 to 0.7 s)."""
    out = silence(2.0)
    put(out, both(shell(.4, 16, 2.5), hard(thud(84, 800, .25), 2), noise(.05, 600, 7500) * dies(.05, 70, .0005)), 0, 1)
    put(out, pages(.62, 14, 42, 800), .08, .6)
    at, gap = .1, .09
    while at < .68:
        put(out, both(wood(620, .05), bone(1200, .03) * .5), at, .35)
        at, gap = at + gap, max(.022, gap * .85)
    dip(out, .7, .4, .05)
    put(out, both(log_(110, .35), inside(thud(66, 480, .4)), breath(.3, True, 1.0) * .4), .7, .9)
    return room(out, .8, .22, 3200)


# ------------------------------------------------------------------ the Next Universe

def universe(i):
    """A second of it: a very deep turning hum, and stars in it. The next second joins it."""
    long = 1.4
    t = axis(long)
    out = silence(long)
    for f, g in ((55, .5), (73.42, .8), (110, .7), (146.8, .5), (220, .35), (293.7, .2)):
        out += g * np.sin(TAU * f * t + chance(0, TAU)) * (.75 + .25 * np.sin(TAU * chance(.7, 1.6) * t + chance(0, 6)))
    out = out * .44 + through(noise(long, 70, 1500), (147, 30, 1), (293, 50, .7), (440, 70, .5), (880, 160, .25), floor=.03) * .20
    out = runs_on(out, .4, .9)
    for _ in range(4):
        put(out, glass(step(int(chance(0, 9)), 'D5'), .5, 8, .004), chance(.1, .85), chance(.05, .14))
    return room(out, 1.6, .28, 3000, size=int(SR * long)) * shape(long, .02, .06)


def universe_eats(i):
    """A small light falls into a very deep well; a star answers."""
    out = silence(1.9)
    f = up('D5', (0, 2, 4)[i])
    d = .7
    put(out, both(bent(rubbed(f * 1.5, d, .02, .1), line(d, (0, 0), (d, -12))) * .5, bent(swish(d, 500, 5000, .7), line(d, (0, 3), (d, -7))) * .5), 0, .7)
    put(out, both(inside(hard(thud(58, 360, .5), 1.6)), drop(up('D4', (0, 2, 4)[i]), .5) * .6), d, .8)
    put(out, both(glass(f, 1.1, 4, .003), glass(f * 1.5, .8, 5, .003) * .5), d + .18, .28)
    return room(out, 1.6, .38, 2800)


def universe_hurt(i):
    """A crack runs over something enormous made of glass."""
    out = silence(1.9)
    put(out, both(crack(.7, 360 + 60 * i), china(310 + 25 * i, .9, 5, .6), hard(thud(56, 620, .5), 2.2), shell(.5, 9, 12) * .6), 0, 1)
    put(out, bent(rubbed('D4', 1.3, .02, 1.0) + rubbed('Eb4', 1.3, .02, 1.0) * .8, line(1.3, (0, .6), (.2, 0), (1.3, -1))), .02, .14)
    return room(out, 1.8, .34, 3200)


def universe_dies():
    """Every star in it goes out and one great lamp is turned down (to 0.65 s); its shell cracks, caves in (0.9 s) and comes down (1.6 s)."""
    out = silence(5.0)
    chord = light(('D3', 'A3', 'D4', 'F#4', 'A4', 'E5'), 2.2, .02, 1.0, release=1.6)
    put(out, opening(bent(chord, line(2.2, (0, 0), (.3, 0), (2.2, -9))), (0, 7000), (.9, 700), (2.2, 160)), 0, 1.1)
    put(out, both(tap(70, 420, .3), glass('D4', .8, 5, .002) * .4), 0, .7)
    for k in range(12):
        put(out, both(glass(step(12 - k, 'D5'), .5, 9, .002), noise(.03, 1500, 7000) * dies(.03, 130, .001) * .3), .06 + .055 * k, .28 - .008 * k)
    put(out, both(crack(.6, 300), china(280, .8, 6, .7)), .65, .7)
    put(out, both(shell(.7, 22, 12), crack(.5, 200), hard(thud(56, 560, .5), 2.2) * .7), .9, .9)
    put(out, opening(noise(.7, 60, 3000), (0, 300), (.7, 1500)) * np.linspace(0, 1, int(SR * .7)) ** 2, .9, .45)
    dip(out, 1.6, .15, .05)
    put(out, both(hard(thud(44, 620, .9), 2.6), slab(6), blow(200, 4200, .1, 32)), 1.6, 1.4)
    put(out, both(shards(20, 1.2, 500, 2400) * .8, stones(1.4, 14, 120, 700, .6)), 1.64, .5)
    put(out, bent(sub(44, 2.8, .1, 1.6, .6), line(2.8, (0, 0), (2.8, -9))), 1.6, .5)
    put(out, tone(breath(1.6, False, .4), (100, 3), (900, 0), (4000, -12)), 2.2, .6)
    return room(out, 2.4, .32, 2800)


def universe_born():
    """Silence (to 0.4 s). A chord as wide as the sky; then wind, grass, birds; and far off, a first cry."""
    out = silence(8.6)
    put(out, back(noise(.36, 60, 5200) * dies(.36, 11, .01)), 0, .16)
    chord = silence(7.6)
    put(chord, hard(both(boom(36.7, 2.4, 1.6), thud(44, 420, 1.2)), 2.0) * line(2.4, (0, 1), (2.4, 0)), 0, 1.0)
    put(chord, blow(200, 6000, .2, 14), 0, .7)
    put(chord, light(('D3', 'A3', 'D4', 'F#4', 'A4', 'D5', 'E5', 'A5'), 6.0, .12, 1.6, .035), 0, 2.4)
    for note, who, g in (('D3', 'bass', 1), ('A3', 'tenor', .9), ('F#4', 'alto', .8), ('A4', 'alto', .7), ('D5', 'soprano', .5)):
        put(chord, choir([(0, 3.6, kit.midi(note), 'Ma', 1)], who, 1, 6, seconds=5.4, effort=.35, breathy=.15, attack=.18, release=1.7, teeth=0), .02, g * .9)
    put(chord, bronze(73.4, 5.0, .45, 1.6, .4), 0, 1.0)
    put(chord, stars(4.5, 34, 'D5', 13, 3, .8), .1, .30)
    put(chord, wind(6.0, (0, 200), (2.5, 480), (6.0, 280)) * hill(6.0, .5, 1.2, 1.2), 1.0, .5)
    put(chord, leaves(5.0, (0, 0), (2.0, .9), (3.0, .5), (3.8, .8), (5.0, 0), dry=0), 1.1, .5)
    put(chord, pops(2.6, 20), 1.2, .16)
    put(chord, birds(2.6, 9, 2600, .8), 2.9, .9)
    put(chord, room(tone(cry(.8, 75), (300, 0), (1500, -3), (4500, -14)), 2.4, 1.2, 2400), 4.4, .45)
    return put(out, room(chord, 3.0, .36, 3800), .4, 1.0)


def newborn(i):
    """A breath; a small bell; petals."""
    out = silence(2.2)
    put(out, breath(.4, True, 1.2), 0, .5)
    put(out, both(bell('D5', 1.5, 2.2, .5, False) * .5, light(('A4', 'D5', 'F#5'), 1.6, .1, .6)), .34, .55)
    put(out, both(pops(.7, 8), leaves(.8, (0, 1), (.8, 0), dry=0) * .7), .4, .32)
    return room(out, 1.0, .28, 4200)


# ------------------------------------------------------------------ the list

MATTER, LAWS, SPARKS, SINS = tuple(GRAIN), ('weight', 'ground', 'distance', 'air', 'edges', 'stone'), ('fire', 'lightning', 'frost', 'dark', 'light', 'force'), ('body', 'mind', 'spirit', 'all')

SOUNDS = {
    'pillar_falls': (pillar_falls,), 'pillar_stands': (pillar_stands,), 'only_real': several(only_real, 2), 'pillar_ends': (pillar_ends,), 'spirit_wakes': (spirit_wakes,),
    **{f'giant_{m}': (lambda m=m: giant(m),) for m in MATTER}, **{f'giant_strikes_{m}': several(lambda i, m=m: giant_strikes(m, i), 3) for m in MATTER}, **{f'giant_falls_{m}': (lambda m=m: giant_falls(m),) for m in MATTER},
    'arms_itself': (arms_itself,), 'armour_closes': (armour_closes,), 'weapon_learns': (weapon_learns,), 'weapon_strikes': several(weapon_strikes, 3),
    **{f'world_strikes_back_{w}': several(lambda i, w=w: world_strikes_back(w, i), 2) for w in LAWS},
    'proliferates': (proliferates,), 'twin': several(twin, 2), 'overgrows': (overgrows,), 'revokes': (revokes,), 'revoked_partly': (revoked_partly,), 'truly_rises': (truly_rises,), 'another_self': (another_self,), 'self_sleeps': (self_sleeps,),
    'attacks_live': (attacks_live,), 'attack_born': several(attack_born, 3), **{f'attack_creature_{e}': (lambda e=e: attack_creature(e),) for e in SPARKS}, 'sword_bites': several(sword_bites, 2),
    'original_sin': (original_sin,), 'sins': several(sins, 3), **{f'sin_takes_{s}': (lambda s=s: sin_takes(s),) for s in SINS},
    'unborn': (unborn,), 'younger': several(younger, 3), 'unborn_egg': (unborn_egg,), 'unborn_breaks': (unborn_breaks,),
    'universe': several(universe, 3), 'universe_eats': several(universe_eats, 3), 'universe_hurt': several(universe_hurt, 3), 'universe_dies': (universe_dies,), 'universe_born': (universe_born,), 'newborn': several(newborn, 2),
}
SUBTITLES = {
    'pillar_falls': 'A pillar of the sky falls', 'pillar_stands': 'A broken pillar stands', 'only_real': 'Something unreal is refused', 'pillar_ends': 'A broken pillar crumbles', 'spirit_wakes': 'Something lifeless opens its eyes',
    'giant_stone': 'A giant of stone gets up', 'giant_earth': 'A giant of earth gets up', 'giant_metal': 'A giant of metal gets up', 'giant_ice': 'A giant of ice gets up', 'giant_wood': 'A tree gets up',
    **{f'giant_strikes_{m}': {'wood': 'A walking tree strikes'}.get(m, f'A giant of {m} strikes') for m in MATTER}, **{f'giant_falls_{m}': {'wood': 'A walking tree falls'}.get(m, f'A giant of {m} falls apart') for m in MATTER},
    'arms_itself': 'A weapon leaves its hand', 'armour_closes': 'Armour closes around its wearer', 'weapon_learns': 'A weapon wakes', 'weapon_strikes': 'A weapon strikes by itself',
    'world_strikes_back_weight': 'A weapon grows heavy', 'world_strikes_back_ground': 'The ground closes', 'world_strikes_back_distance': 'Someone is suddenly far away', 'world_strikes_back_air': 'The air is gone',
    'world_strikes_back_edges': 'An edge goes blunt', 'world_strikes_back_stone': 'A spike breaks out of the ground',
    'proliferates': 'Life multiplies', 'twin': 'Something divides', 'overgrows': 'Someone is overgrown', 'revokes': 'Life is taken back', 'revoked_partly': 'Life is torn away', 'truly_rises': 'Someone is truly back', 'another_self': 'Someone else wakes up inside',
    'self_sleeps': 'A second voice falls asleep',
    'attacks_live': 'Many small eyes open', 'attack_born': 'An attack is born', 'attack_creature_fire': 'A small flame calls', 'attack_creature_lightning': 'A small lightning calls', 'attack_creature_frost': 'A small frost calls',
    'attack_creature_dark': 'A small darkness calls', 'attack_creature_light': 'A small light calls', 'attack_creature_force': 'A small weight calls', 'sword_bites': 'A sword bites its owner',
    'original_sin': 'Original Sin wakes', 'sins': 'A sin is counted', 'sin_takes_body': 'A body is corrupted', 'sin_takes_mind': 'A mind is corrupted', 'sin_takes_spirit': 'A spirit is corrupted', 'sin_takes_all': 'Someone is wholly corrupted',
    'unborn': 'Time runs backwards for someone', 'younger': 'Someone grows younger', 'unborn_egg': 'A shell closes', 'unborn_breaks': 'The years come back',
    'universe': 'A universe turns', 'universe_eats': 'A light falls into a universe', 'universe_hurt': 'A universe cracks', 'universe_dies': 'A universe goes out', 'universe_born': 'A universe is born', 'newborn': 'Someone is newborn',
}
QUIET = {'pillar_stands': 4, 'only_real': 1, 'weapon_learns': 2, 'weapon_strikes': 2, 'arms_itself': 1, 'armour_closes': 1, **{f'world_strikes_back_{w}': 2.5 for w in LAWS}, 'twin': 2, 'overgrows': 1, 'self_sleeps': 3, 'another_self': 1,
         'attack_born': 1.5, **{f'attack_creature_{e}': 3 for e in SPARKS}, 'sword_bites': 1, 'sins': 11, 'sin_takes_body': 1, 'sin_takes_mind': 1, 'sin_takes_spirit': 1, 'unborn': 1.5, 'younger': 2, 'unborn_egg': 2, 'unborn_breaks': .5,
         'universe': 6, 'universe_eats': 3, 'universe_hurt': 1, 'newborn': 1, **{f'giant_strikes_{m}': .5 for m in MATTER}}
LOUD = {'pillar_falls': 3, 'pillar_ends': 1.5, **{f'giant_{m}': 1 for m in MATTER}, 'proliferates': .5, 'original_sin': 1.5, 'universe_dies': 1.5, 'universe_born': 3, 'attacks_live': .5}
FAR = {'pillar_falls': 40, 'pillar_stands': 32, 'pillar_ends': 32, 'proliferates': 28, 'original_sin': 40, 'attacks_live': 24, 'universe': 48, 'universe_hurt': 40, 'universe_dies': 48, 'universe_born': 48,
       **{f'giant_{m}': 24 for m in MATTER}, **{f'giant_falls_{m}': 24 for m in MATTER}, **{f'giant_strikes_{m}': 24 for m in MATTER}}
HITS = {'pillar_falls': (24,), 'only_real': (5,), 'pillar_ends': (34,), 'spirit_wakes': (5,), **{f'giant_{m}': (20,) for m in MATTER}, **{f'giant_strikes_{m}': (5,) for m in MATTER}, **{f'giant_falls_{m}': (15,) for m in MATTER},
        'armour_closes': (8,), 'weapon_strikes': (3,), 'world_strikes_back_weight': (5,), 'world_strikes_back_distance': (7,), 'world_strikes_back_air': (8,), 'twin': (22,), 'revokes': (24,), 'revoked_partly': (18,), 'truly_rises': (20,),
        'another_self': (16,), 'attack_born': (4,), 'sword_bites': (9,), 'sin_takes_all': (19,), 'unborn_breaks': (0,), 'universe_hurt': (0,), 'universe_dies': (32,), 'universe_born': (8,), 'original_sin': (0,)}
RUNS = {'universe': 20}
SOFT_START = {'only_real', 'pillar_falls', 'proliferates', 'universe', 'attacks_live', 'universe_eats', 'unborn', 'another_self', 'self_sleeps', 'newborn', 'spirit_wakes', 'revokes', 'universe_born', 'younger', 'sin_takes_mind', 'overgrows',
              'world_strikes_back_distance', 'world_strikes_back_air', 'world_strikes_back_weight'}
SHRILL_OK = {'attack_creature_lightning', 'attack_creature_frost', 'universe_hurt'}
