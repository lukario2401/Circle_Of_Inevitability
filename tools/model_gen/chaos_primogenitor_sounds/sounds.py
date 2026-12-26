"""Synthesizes the Chaos Primogenitor Pathway's sounds, and writes their events into sounds.json and their subtitles into the language file.

python3 tools/model_gen/chaos_primogenitor_sounds/sounds.py src/main/resources/assets/circle_of_inevitability [--only born,form]

A garden, and what gets up in it: roots that push through earth, shears, thread and beads of glass where others have blood, shells that
crack, feathers, and a chord of light whenever something is born. The higher the Sequence, the larger what grows; at the end it is stars.
    greenwood.py       the instruments (on top of those of ../tail_devourer_sounds and ../everlasting)
    sounds.py          this one: Life and keys 1 to 4 (PrimogenitorFx), and the list of all of them
    sounds_higher.py   keys 5 and 6 (PrimogenitorFxHigher)
    sounds_forms.py    the Mythical Forms (PrimogenitorFxForms)
    sounds_highest.py  key 7 (PrimogenitorFxHighest)
    sound_check.py     looks at the finished files: loudness, clipping, whether what is heard comes when it is seen, a sheet of spectrograms
Needs numpy and ffmpeg (with libvorbis). The .ogg files go to sounds/chaos_primogenitor/, mono 44.1 kHz. A new sound: a function here (or
in a file beside), its line in SOUNDS and in SUBTITLES, and its name in sounds/ModSounds.java (CHAOS_PRIMOGENITOR);
PrimogenitorSoundGameTests finds what was forgotten. Several makers in one line of SOUNDS are variations, the game takes one of them by
chance. --only takes names or beginnings of names; the events of all are written every time. What it makes is the same every time:
chance is seeded by the name. RUNS names what is played again and again and must have no seam (runs_on in greenwood.py). HITS says at
which ticks (20 a second) something in a sound meets something on the screen: sound_check.py measures that it does.
"""
import json
import multiprocessing
import os
import subprocess
import sys
import time
import zlib

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from greenwood import *  # noqa: E402,F401,F403  (all the instruments, also those of the Tail Devourer and of the Everlasting)
from greenwood import SR, TAU, kit  # noqa: E402

PATHWAY = 'chaos_primogenitor'
TICK = .05


def several(make, count):
    return tuple(lambda i=i: make(i) for i in range(count))


# ------------------------------------------------------------------ Life

def life_drawn(i):
    """A breath drawn in through a reed. It is heard with every blow, so there is hardly any of it."""
    long = .22 + .03 * i
    out = silence(.42)
    f = (620, 700, 560, 760)[i]
    put(out, wind(long, (0, f), (long, f * 1.5), wide=.16) * hill(long, .7, .8, .8), 0, .6)
    put(out, breath(long, True, .9), 0, .3)
    put(out, tuned_glass(long, f, f * 1.35), .05, .12)
    return room(out, .3, .15, 4200)


def blood_pays():
    """A thread wound tight; it snaps (0.25 s), and three beads fall."""
    out = silence(1.2)
    put(out, taut(.25, 'D3', 'A4', .4), 0, .8)
    put(out, drawn(.24, 1400, 3000), 0, .35)
    dip(out, .25, .2, .03)
    put(out, lets_go('A4', .4), .25, 1.0)
    for k, at in enumerate((.40, .53, .70)):
        put(out, both(glass(step(2 - k, 'A5'), .5, 8, .0008), bone(1500, .03) * .3), at, .5 - .08 * k)
        put(out, glass(step(2 - k, 'A5') * 1.01, .3, 14, .0008), at + .09, .16)
    return room(out, .6, .18, 4600)


# ------------------------------------------------------------------ key 1: Villain

def intimidate():
    """A coat is thrown open over one low bass note. A floorboard creaks (0.55 s)."""
    out = silence(2.0)
    put(out, cloak(.5, 2.2, 90), 0, 1.6)
    put(out, both(strings('D2', 1.7, 4, .9, .06, 1.0, .1, .45), strings('A1', 1.7, 3, .8, .1, 1.0, .1, .4) * .8), .06, 1.4)
    put(out, sub(36.7, 1.5, .1, .8, .7), .05, .35)
    dip(out, .55, .35, .06)
    put(out, both(timber(.42, (0, 26), (.12, 11), (.42, 34), size=1.4), log_(170, .3) * .9, bone(700, .05) * .5), .55, 2.2)
    return room(out, .9, .22, 2400)


def cowed(i):
    """A gasp is held; one heartbeat; two eyes open with the click of a lid (0.3 s)."""
    out = silence(1.0)
    put(out, breath(.24, True, 1.15 + .1 * i), 0, .55)
    dip(out, .3, .1, .04)
    put(out, both(bone(1150 + 120 * i, .05), wood(640, .08) * .6), .3, .75)
    put(out, bone(1350 + 100 * i, .04), .335, .4)
    put(out, inside(heartbeat(.6, 58, .2)), .4, .5)
    return room(out, .4, .14, 3200)


def merciless_0(i):
    """A leather glove on a cheekbone. Dry."""
    out = silence(.45)
    put(out, both(bone(360 + 40 * i, .1), noise(.03, 500, 5600) * dies(.03, 130, .0004)), 0, 1)
    put(out, hard(tap(128 - 8 * i, 900, .16), 2), 0, .7)
    put(out, through(noise(.1, 200, 4200) * dies(.1, 42, .001), (560, 170, 1), (1400, 380, .7)), .001, .6)
    put(out, cloth(.2, 30), .03, .3)
    return room(hard(out, 1.3), .25, .1, 3200)


def merciless_1(i):
    """The same as heavy as a trunk that falls: the ground cracks, stones hop."""
    out = silence(1.3)
    put(out, both(bone(250 + 20 * i, .16), noise(.04, 300, 6000) * dies(.04, 90, .0004)), 0, 1)
    put(out, log_(96 - 6 * i, .5), 0, 1.0)
    put(out, hard(thud(62 - 3 * i, 800, .5), 2.6), 0, 1.1)
    put(out, crack(.45, 240 + 40 * i), .03, .85)
    put(out, stones(.75, 9, 170, 820, .6), .1, .55)
    put(out, soil(.8, (0, 1), (.8, 0)), .06, .45)
    return room(hard(out, 1.25), .7, .2, 2200)


def shield_held():
    """A hand closes on a collar; cloth creaks, boots scrape."""
    out = silence(.95)
    put(out, both(slap_(.8), cloth(.2, 34)), 0, .9)
    put(out, cloth(.75, 13, 300, 3600), .08, .7)
    for at in (.2, .43, .62):
        put(out, noise(.16, 260, 3200) * hill(.16, .3) * flutter(.16, 50, 34, .5), at, .4 * chance(.7, 1))
        put(out, inside(tap(110, 500, .12)), at, .35)
    put(out, inside(sing('A2 .16 xo', 'tenor', 1, effort=.5, scoop=-2, release=.05, breathy=.3)), .1, .25)
    return room(out, .3, .1, 3000)


def slap_(loud=1.0):
    """A flat hand on cloth."""
    return both(noise(.08, 260, 3600) * dies(.08, 55, .0008), inside(tap(135, 700, .18), .4) * .8) * loud


def shield_takes(i):
    """A dull blow, but on someone else."""
    out = silence(.5)
    put(out, hard(tap(112 - 7 * i, 620, .2), 2), 0, 1)
    put(out, both(bone(420 + 40 * i, .07) * .4, noise(.05, 200, 2800) * dies(.05, 70, .0008)), 0, .7)
    put(out, cloth(.2, 28), .02, .5)
    put(out, inside(sing(f'{("D3", "C3", "E3")[i]} .1 ho', 'tenor', 1, effort=.6, scoop=3, release=.04, breathy=.35), .5, 1100), .03, .55)
    return room(out, .3, .1, 2600)


def shield_thrown():
    """A heave, and a coat that flaps away."""
    out = silence(1.1)
    put(out, breath(.16, False, .85), 0, .35)
    put(out, swish(.3, 160, 2200, .4), 0, .8)
    put(out, cloak(.8, 5.5, 200) * np.linspace(1, .12, int(SR * .8)), .1, 1.6)
    return room(out, .4, .14, 3000)


def shield_lands(i):
    """A sack of flour hits the floor."""
    out = silence(1.0)
    put(out, hard(thud(76 - 4 * i, 480, .4), 2.2), 0, 1.1)
    put(out, noise(.3, 140, 1900) * dies(.3, 17, .002), 0, .8)
    put(out, noise(.5, 900, 6000) * hill(.5, .12, .6, 1.8), .02, .22)
    put(out, stones(.5, 6, 260, 1000, .6), .06, .35)
    put(out, cloth(.3, 18), .05, .4)
    return room(out, .5, .16, 2400)


def shakedown():
    """A purse is turned over and shaken: coins on stone (from 0.4 s)."""
    out = silence(1.7)
    for at in (0, .13, .27):
        put(out, cloth(.13, 34, 400, 5200), at, .6)
        for _ in range(3):
            put(out, steel(chance(2600, 4200), .12, 30, .4), at + chance(.01, .1), .13)
    dip(out, .4, .2, .05)
    put(out, both(bone(900, .05), slap_(.5)), .4, .5)
    for k in range(9):
        at, f, gap, loud = .4 + (0 if k == 0 else chance(.05, .5)), chance(1700, 3300), chance(.06, .12), 1 if k == 0 else chance(.4, .9)
        while gap > .012:
            put(out, both(steel(f, .35, 13, .5), bone(f * .5, .03) * .4), at, .42 * loud)
            at, gap, loud = at + gap, gap * .72, loud * .72
    return room(out, .5, .16, 4600)


def exit_0():
    """A cloak is whirled round, and there is nobody in it."""
    out = silence(.75)
    put(out, cloak(.3, 2, 180), 0, 1.4)
    put(out, swish(.24, 260, 4200, .85), 0, .7)
    put(out, both(tap(120, 900, .16), noise(.05, 300, 5200) * dies(.05, 75, .0008)), .24, .7)
    put(out, back(noise(.12, 400, 5000) * dies(.12, 22, .002)), .12, .3)
    put(out, noise(.4, 500, 3400) * hill(.4, .15, .6, 1.7), .25, .28)
    return room(out, .4, .16, 3400)


def exit_1():
    """The cloak lands; a hat settles on top of it (0.25 s)."""
    out = silence(.8)
    put(out, cloak(.24, 1.2, 160), 0, 1.1)
    put(out, cloth(.4, 14), .08, .7)
    dip(out, .25, .4, .05)
    put(out, both(inside(tap(150, 900, .14)), noise(.05, 400, 3000) * dies(.05, 60, .001) * .8), .25, .7)
    put(out, cloth(.14, 26), .27, .35)
    return room(out, .35, .12, 3000)


# ------------------------------------------------------------------ key 2: Gardener

def shears(i=0, size=1.6):
    """They open with a creak (0.2 s) and close with one bright snip (0.35 s)."""
    out = silence(.75)
    put(out, cloth(.2, 18), 0, .22)
    put(out, both(whet(.14, 1500 - 60 * i, 1900, True) * .5, timber(.17, (0, 40), (.17, 90), size=.7) * .5), .15, .55)
    dip(out, .35, .25, .03)
    put(out, whet(.07, 2300 + 120 * i, 3600), .30, .5)
    put(out, both(anvil((980 - 60 * i) / size ** .3, .3, 17), steel(2450 + 130 * i, .5, 9, .8) * .7, bone(760, .06)), .35, 1.0)
    return out


def prune_0(i):
    """Great garden shears, and a twig falls."""
    out = tail(shears(i), .5)
    put(out, both(twig(620 + 60 * i), noise(.05, 900, 8000) * dies(.05, 80, .0005) * .5), .355, .8)
    put(out, leaves(.3, (0, 1), (.3, 0), dry=.2), .38, .4)
    put(out, topples(3, 700, .10), .68, .4)
    return room(out, .5, .15, 5000)


def prune_1(i):
    """What falls is dry and rotten. A sigh of relief."""
    out = tail(shears(i), .95)
    put(out, both(rip(.09, .6) * .6, noise(.1, 300, 2600) * dies(.1, 40, .001)), .355, .7)
    put(out, crush(.4, 500, 3400, 16, .5), .42, .5)
    put(out, soil(.45, (0, .8), (.45, 0)), .5, .5)
    put(out, breath(.5, False, .95), .78, .32)
    put(out, light(('A4', 'D5'), .8, .15, .3), .8, .12)
    return room(out, .6, .18, 4200)


def mow(i):
    """The scythe is drawn back; one long sweep (0.2 to 0.45 s), and the stalks go down."""
    out = silence(1.2)
    put(out, cloth(.18, 18), 0, .3)
    put(out, whet(.12, 1500, 1900), .05, .18)
    sweep = both(bent(swish(.3, 300, 7000, .55), line(.3, (0, -3), (.17, 4), (.3, -4))), wind(.3, (0, 900 + 60 * i), (.16, 2100 + 90 * i), (.3, 1100), wide=.14) * hill(.3, .55, 1, 1) * .5)
    put(out, sweep, .18, 1.5)
    put(out, steel(1900 + 110 * i, .6, 8, .1), .27, .10)
    for k in range(9):
        put(out, noise(.02, 1200, 8000) * dies(.02, 220, .0004), .22 + .026 * k + chance(0, .01), chance(.35, .7))
    put(out, leaves(.75, (0, .3), (.12, 1), (.75, 0), dry=.7), .28, .85)
    return room(out, .4, .12, 5200)


def reaped(i):
    """One stalk is cut, one seed pressed into the earth."""
    out = silence(.4)
    put(out, both(noise(.018, 1400, 9000) * dies(.018, 260, .0004), steel(3100 + 210 * i, .12, 30, .2) * .3), 0, .8)
    put(out, leaves(.14, (0, 1), (.14, 0)), .015, .4)
    put(out, both(inside(tap(150 + 12 * i, 700, .1)), soil(.12, (0, 1), (.12, 0)) * .8), .15, .55)
    return room(out, .2, .08, 4200)


def bed():
    """A spade in the earth; wattle is woven; four seeds."""
    out = silence(2.1)
    for at, g in ((0, 1), (.38, .7)):
        put(out, both(noise(.12, 400, 5200) * hill(.12, .6, 1, .6) * .8, anvil(620, .16, 28) * .25), at, .6 * g)
        put(out, both(inside(thud(96, 700, .2)), soil(.3, (0, 1), (.3, 0)) * 1.1), at + .1, .9 * g)
    for k in range(4):
        put(out, both(timber(.2, (0, 24 + 6 * k), (.2, 62), size=.6), leaves(.2, dry=.6) * .3), .72 + .17 * k, .6)
    for k in range(4):
        put(out, both(inside(tap(170 + 14 * k, 900, .08)), crumbs(.06, 4, 700, 3000)), 1.45 + .11 * k, .55)
    return room(out, .35, .11, 3400)


def bed_picked(i):
    """A stem snaps, leaves are shaken."""
    out = silence(.7)
    put(out, both(twig(880 + 90 * i), noise(.02, 700, 5000) * dies(.02, 200, .0005)), 0, .8)
    put(out, leaves(.55, (0, .6), (.08, 1), (.2, .35), (.3, .8), (.55, 0), dry=.15), .02, .9)
    return room(out, .3, .1, 4600)


def bed_ends():
    """Dry leaves fall together and blow away."""
    out = silence(1.8)
    put(out, topples(3, 340, .12), 0, .35)
    put(out, leaves(1.7, (0, .7), (.2, 1), (.6, .35), (1.0, .8), (1.7, 0), dry=1), 0, .9)
    put(out, wind(1.6, (0, 300), (.9, 700), (1.6, 420)) * hill(1.6, .6), .15, .35)
    return room(out, .5, .16, 4200)


def concoct():
    """Three turns of a pestle (0.15 to 0.75 s); a cork is pushed into glass (1.1 s)."""
    out = silence(1.7)
    put(out, crumbs(.14, 9, 900, 4200), 0, .4)
    for k in range(3):
        put(out, slides(.2, (0, 34), (.1, 80), (.2, 40), size=.45) * hill(.2, .5, .7, .9), .14 + .21 * k, .85)
        put(out, both(china(640, .12, 32, .4) * .5, crush(.09, 700, 4200, 7)), .16 + .21 * k, .45)
    put(out, bubbles(.25, 6, 480, 1200, .025), .8, .3)
    put(out, glass(1480, .3, 14), .88, .16)
    dip(out, 1.1, .3, .04)
    put(out, both(noise(.05, 500, 4200) * dies(.05, 70, .0008), wood(520, .1), bent(glass(760, .2, 24), line(.2, (0, -3), (.06, 2), (.2, 2))) * .8), 1.1, .9)
    put(out, glass(1950, .4, 9), 1.105, .14)
    return room(out, .4, .13, 4600)


def bottle_drunk(i):
    """A cork, two gulps (0.1 to 0.5 s), and the glass is set down."""
    out = silence(1.0)
    put(out, both(noise(.015, 600, 6000) * dies(.015, 200, .0006) * .6, np.sin(TAU * np.cumsum(line(.08, (0, 430), (.08, 900))) / SR) * dies(.08, 40, .001)), 0, .8)
    for k, at in enumerate((.14, .36)):
        put(out, swallow(.5 + .05 * i, .35), at, .8 - .1 * k)
        put(out, bubbles(.12, 4, 420, 900, .03), at - .02, .3)
    put(out, both(glass(1320 + 90 * i, .4, 11), wood(430, .1) * .8), .7, .4)
    return room(out, .3, .1, 3600)


def bottle_breaks(i):
    """Thick glass bursts, and vapour spreads out of it."""
    out = silence(1.5)
    put(out, both(shards(13, .5 + .06 * i, 1200, 4600), log_(260, .16) * .8), 0, .9)
    put(out, splash(.5, 300, 5200, 10), .005, .5)
    put(out, noise(1.3, 1100, 7500) * hill(1.3, .1, .5, 1.7) * (.7 + .4 * wander(1.3, 18)), .04, .42)
    put(out, noise(1.0, 160, 1200) * hill(1.0, .2, .6, 1.6), .05, .4)
    return room(out, .5, .16, 4400)


def breath_stops():
    """Chitin rattles over the shoulder; a sting (0.45 s); a breath that will not come."""
    out = silence(1.7)
    for k in range(13):
        put(out, both(bone(chance(900, 1700), .04), twig(chance(1200, 2200)) * .4), .03 * k + chance(0, .008), .25 + .03 * k)
    dip(out, .45, .15, .04)
    put(out, both(noise(.03, 900, 9500) * dies(.03, 140, .0004), hard(tap(120, 900, .14), 2) * .7, rip(.07, 1.6) * .5), .45, 1.1)
    for k, at in enumerate((.68, .92, 1.14)):
        long = .17 - .025 * k
        put(out, breath(long, True, 1.3) * flutter(long, 40, 60, .7), at, .5 - .09 * k)
        put(out, bone(560, .04), at + long, .22 - .05 * k)
    put(out, inside(heartbeat(.5, 60, .17)), 1.18, .35)
    return room(out, .4, .13, 3400)


def hedge():
    """Branches burst out of the ground; leaves unfold on them (0.2 to 0.7 s)."""
    out = silence(1.7)
    put(out, breaks_open(1.4), 0, .9)
    put(out, roots(.85, 1.2, 14, 58), 0, .8)
    for k in range(8):
        put(out, twig(chance(420, 1100)), .05 + .07 * k + chance(0, .03), .5)
    put(out, leaves(1.1, (0, 0), (.15, .7), (.45, 1), (1.1, 0), dry=.15), .2, 1.1)
    return room(out, .6, .17, 3800)


def hedge_pricks(i):
    """Thorns through cloth."""
    out = silence(.42)
    for k in range(3 + i % 2):
        put(out, noise(.02, 1000, 8000) * dies(.02, 210, .0004), .025 * k, .7 - .1 * k)
    put(out, rip(.12 + .02 * i, .9), .04, .7)
    put(out, leaves(.25, (0, 1), (.25, 0), dry=.4), .02, .35)
    return room(out, .2, .08, 4400)


def hedge_ends():
    """It dries out, crackling, and sinks back."""
    out = silence(1.9)
    put(out, twigs(1.2, 26, 700, 2600, .9), 0, .8)
    put(out, leaves(1.5, (0, .3), (.4, 1), (1.5, 0), dry=1), 0, .7)
    put(out, timber(1.2, (0, 44), (1.2, 8), size=1.3), .2, .7)
    put(out, soil(1.0, (0, 0), (.4, 1), (1.0, 0)), .7, .9)
    return room(out, .5, .15, 3400)


# ------------------------------------------------------------------ key 3: Lands

def circle_drawn():
    """Chalk on stone, one long round, and a thread is pulled after it."""
    long = 1.45
    out = silence(1.9)
    chalk = noise(long, 1100, 7800) * (.35 + .65 * np.abs(np.sin(np.pi * np.cumsum(170 * (1 + .35 * wander(long, 9))) / SR))) * np.clip(.7 + .5 * wander(long, 14), .1, 1.3)
    chalk = filtered(chalk, (0, (1500, 330, 1), (3400, 800, .6)), (long * .5, (2100, 380, 1), (4300, 900, .5)), (long, (1450, 330, 1), (3300, 800, .6)), floor=.08) * shape(long, .02, .1)
    put(out, chalk, 0, .9)
    put(out, both(bone(900, .05), wood(520, .08) * .5), 0, .6)
    put(out, slides(long, (0, 30), (long, 26), size=.8), 0, .30)
    put(out, drawn(.55, 1300, 2500), 1.05, .5)
    put(out, both(wood(480, .1), lets_go('D5', .2) * .3), 1.6, .45)
    return room(out, .7, .2, 4200)


def circle_lights(i):
    """One match, and one wick takes."""
    out = silence(1.0)
    put(out, noise(.16, 1500, 9500) * hill(.16, .25, .7, 1.2) * flutter(.16, 110, 60, .5), 0, .5)
    put(out, whoomp(.4, .35) * .5, .1, .7)
    put(out, flames(.7, .4, 9) * hill(.7, .2, .6, 1.4), .14, .5)
    put(out, both(glass(step(i, 'A4'), .8, 4, .006), rubbed(step(i, 'A4'), .75, .1, .5) * .5), .12, .30)
    return room(out, .6, .2, 4200)


def circle_keeps():
    """A thread snaps tight; a door that will not open."""
    out = silence(1.1)
    put(out, taut(.12, 'D3', 'D4', .6), 0, .8)
    put(out, both(pluck('D3', .8, .7), lets_go('D4', .2) * .3), .11, 1.4)
    for at, g in ((.32, 1), (.5, .75)):
        put(out, both(log_(118, .3), timber(.16, (0, 40), (.16, 18)) * .6, anvil(520, .12, 34) * .2), at, .75 * g)
    return room(out, .6, .18, 2600)


def circle_ends():
    """Candles are blown out one after another; the thread falls slack."""
    out = silence(1.6)
    for k in range(5):
        at = .13 * k
        put(out, noise(.13, 260, 3600) * hill(.13, .2, .7, 1.4), at, .7 - .06 * k)
        put(out, glass(step(4 - k, 'A4'), .5, 7, .01), at, .10)
    put(out, bent(drawn(.5, 1900, 900), line(.5, (0, 0), (.5, -7))), .7, .45)
    put(out, bent(pluck('D3', .7, .3, .5), line(.7, (0, 0), (.7, -7))), .72, .55)
    return room(out, .8, .24, 3200)


def lands_wake():
    """A deep breath out of the ground; wind in tall grass; far voices without words."""
    out = silence(4.0)
    put(out, noise(2.0, 38, 420) * hill(2.0, .35, 1.1, 1.3), 0, 1.0)
    put(out, tone(breath(1.9, True, .42), (100, 3), (900, 0), (4000, -12)), 0, .9)
    put(out, roots(1.1, 3, 5, 24), .25, .45)
    put(out, leaves(3.0, (0, 0), (1.0, .9), (1.6, .5), (2.1, 1), (3.0, 0), dry=.6, low=1300), .7, .55)
    put(out, wind(3.0, (0, 180), (1.4, 420), (3.0, 220)) * hill(3.0, .5, 1, 1), .5, .5)
    for note, who, g in (('D3', 'bass', .8), ('A3', 'tenor', .7), ('F4', 'alto', .4)):
        put(out, choir(f'{note} 2.2 Mo', who, 1, 4, effort=.2, breathy=.25, attack=.7, release=.9, teeth=0), 1.0, g * .85)
    put(out, sub(36.7, 3.0, .8, 1.4, .5), .3, .30)
    return room(out, 1.8, .34, 2200)


def captive_gives(i):
    """A sigh is handed over, and a glass hums."""
    out = silence(.95)
    put(out, breath(.45, False, 1.0 + .06 * i), 0, .5)
    f = kit.hz(('A3', 'D4', 'F4')[i])
    put(out, (rubbed(f, .8, .2, .45) + rubbed(f * 1.5, .8, .3, .4) * .7), .08, .22)
    return room(out, .7, .26, 2600)


def lands_end():
    """The voices go back under the earth."""
    out = silence(2.9)
    for note, who, g in (('F4', 'alto', .4), ('A3', 'tenor', .7), ('D3', 'bass', .8)):
        one = choir(f'{note} 1.4 oM', who, 1, 4, effort=.2, breathy=.25, attack=.12, release=.8, teeth=0)
        one = bent(one, line(len(one) / SR, (0, 0), (.6, 0), (len(one) / SR, -5)))
        put(out, opening(one, (0, 5000), (1.6, 260)), 0, g)
    put(out, leaves(1.8, (0, .8), (1.8, 0), dry=.8), 0, .4)
    put(out, soil(1.3, (0, 0), (.4, 1), (1.3, 0), coarse=2), .5, .6)
    put(out, tone(breath(1.2, False, .45), (100, 3), (900, 0), (4000, -12)), 1.1, .8)
    return room(out, 1.4, .3, 2000)


def soul_gone():
    """A veil is pulled off quickly, and everything is muffled for a moment."""
    out = silence(1.3)
    put(out, veil(.22), 0, .9)
    put(out, back(noise(.2, 200, 3000) * dies(.2, 16, .002)), 0, .4)
    put(out, inside(thud(70, 380, .4)), .22, .9)
    put(out, inside(noise(.9, 60, 900) * dies(.9, 4, .02), 1, 400), .22, .55)
    put(out, inside(choir('A3 .6 Mo', 'alto', 1, 3, effort=.1, breathy=.4, attack=.1, release=.4, teeth=0), .8), .25, .5)
    return room(out, .9, .3, 1800)


def soul_comes():
    """The veil is thrown over, and the world comes back with a small clap (0.2 s)."""
    out = silence(1.0)
    put(out, opening(noise(.2, 90, 6000), (0, 200), (.2, 4200)) * np.linspace(.1, 1, int(SR * .2)) ** 1.5, 0, .5)
    put(out, veil(.2, False), 0, .6)
    dip(out, .2, .2, .03)
    put(out, both(noise(.05, 500, 7500) * dies(.05, 75, .0006), inside(tap(130, 900, .16), .3)), .2, 1.0)
    put(out, breath(.35, True, 1.1), .3, .25)
    put(out, leaves(.5, (0, .7), (.5, 0), dry=.3), .22, .35)
    return room(out, .4, .15, 4600)


# ------------------------------------------------------------------ key 3: Blood (it is thread and glass)

def threads_run(seconds, count=5):
    """Threads hiss over the ground, from all sides."""
    out = silence(seconds)
    for k in range(count):
        long = seconds * chance(.55, .9)
        put(out, drawn(long, chance(900, 1700), chance(2000, 3300)), (0 if k == 0 else chance(0, seconds - long)), chance(.4, .8))
    return out


def blood_rises():
    """Threads run together over the ground (to 0.4 s) and wind up into something that stands: a glass is tuned (to 1.1 s)."""
    out = silence(1.8)
    put(out, threads_run(.5, 5), 0, .7)
    put(out, taut(.8, 'D3', 'D4', .3), .32, .5)
    put(out, tuned_glass(.85, 293, 880), .35, .55)
    put(out, beads(.7, 6, 1500, 3800, 1.3), .4, .3)
    dip(out, 1.1, .3, .05)
    put(out, both(glass('A5', .7, 5, .002), glass('D5', .8, 4, .002) * .8, log_(210, .2) * .8), 1.1, .7)
    return room(out, .8, .24, 4200)


def blood_strikes(i):
    """Splinters of glass across glass."""
    out = silence(.55)
    f = (1700, 1950, 1500)[i]
    put(out, filtered(noise(.14, 1100, 10000) * flutter(.14, 150, 90, .6), (0, (f, 160, 1), (f * 2.1, 400, .6)), (.14, (f * 1.7, 200, 1), (f * 3.2, 500, .5)), floor=.05) * hill(.14, .6, .7, .8), 0, .8)
    put(out, both(glass(f * .9, .35, 13, .0006), bone(640, .05), noise(.02, 1200, 9000) * dies(.02, 200, .0004) * .6), .1, .8)
    put(out, beads(.2, 2, 2000, 4200), .16, .3)
    return room(out, .35, .12, 5000)


def corpse_rises():
    """Strings are drawn tight one by one; a wooden puppet comes to its feet."""
    out = silence(1.9)
    for k, note in enumerate(('A3', 'D4', 'F4', 'A4')):
        put(out, both(taut(.13, note, up(note, 4), .5) * .5), .16 * k, .7)
        put(out, pluck(up(note, 4), .5, .6), .16 * k + .12, .8)
    for k in range(8):
        put(out, both(log_(chance(200, 420), .14), bone(chance(700, 1200), .05) * .5), .3 + .12 * k + chance(0, .05), chance(.35, .8))
    put(out, timber(.8, (0, 12), (.8, 40)), .5, .7)
    put(out, both(log_(130, .3), inside(thud(90, 600, .25))), 1.35, .8)
    put(out, log_(150, .2), 1.47, .45)
    return room(out, .6, .18, 3000)


def blood_falls():
    """A chandelier lets go."""
    out = silence(2.0)
    put(out, lets_go('D4', .3), 0, .7)
    put(out, shards(10, .5, 1300, 5200), .1, .8)
    put(out, beads(1.0, 14, 1200, 4300, .55, 8), .1, .8)
    put(out, stars(.8, 6, 'D5', 8, 5), .12, .28)
    return room(out, .9, .26, 5000)


def armour():
    """Plates of glass click together one after another, and are sewn on (to 0.45 s)."""
    out = silence(1.25)
    for k in range(6):
        at = .075 * k
        put(out, both(glass(step(k, 'D5'), .4, 10, .0008) * .6, bone(700 + 70 * k, .06), china(1400 + 160 * k, .12, 30) * .4), at, .55 + .05 * k)
        put(out, drawn(.06, 1500, 2700), at + .015, .3)
    put(out, both(log_(190, .25), glass('A5', .7, 5), glass('D6', .6, 6) * .4), .47, .7)
    return room(out, .6, .18, 4600)


def armour_bursts():
    """And they all burst outward at once."""
    out = silence(1.9)
    put(out, both(noise(.05, 700, 11000) * dies(.05, 65, .0004), hard(thud(84, 800, .3), 2)), 0, 1)
    for _ in range(3):
        put(out, shards(9, .5, 1300, 5600), chance(0, .02), .55)
    put(out, swish(.4, 700, 8000, .12), 0, .5)
    put(out, beads(1.1, 9, 1500, 4800, .7, 7), .12, .5)
    return room(out, 1.1, .3, 5200)


def life_burning(i):
    """A green twig in the fire: its sap sings."""
    long = 1.9
    out = silence(long + .2)
    put(out, whoomp(.45, .7), 0, .6)
    put(out, flames(long, .7, 18) * np.interp(axis(long), (0, .1, 1.2, long), (0, 1, .8, 0)), 0, .8)
    for k in range(3):
        d = chance(.4, .8)
        f = chance(900, 1500)
        put(out, wind(d, (0, f), (d * .5, f * 1.25), (d, f * .8), wide=.05) * hill(d, .3), .15 + .5 * k + chance(0, .15), .28)
    put(out, twigs(long, 10, 800, 2200), .05, .5)
    put(out, bubbles(long, 18, 700, 1700, .018), .1, .25)
    return room(out, .4, .12, 3600)


def burns_itself():
    """A bonfire that catches with one breath, bright, like wind in spring leaves."""
    out = silence(2.3)
    put(out, breath(.2, True, .8), 0, .4)
    put(out, whoomp(1.1, 1.4), .12, 1.0)
    put(out, flames(2.0, 1.2, 22) * np.interp(axis(2.0), (0, .15, 1.0, 2.0), (0, 1, .7, 0)), .15, .7)
    put(out, leaves(1.9, (0, 0), (.25, 1), (.8, .5), (1.2, .8), (1.9, 0), dry=.1), .15, .5)
    put(out, light(WHOLE, 1.8, .2, .5), .16, .40)
    return room(out, .8, .22, 4200)


# ------------------------------------------------------------------ key 3: Curses

def evil_word():
    """One word, spoken backward by many mouths (0.3 s); it rolls outward like thunder in a cellar."""
    out = silence(3.0)
    word = silence(.75)
    for note, who, size in (('D2', 'bass', .85), ('D3', 'bass', .95), ('Eb3', 'tenor', .9), ('A2', 'bass', .8), ('D4', 'alto', 1.0)):
        put(word, sing([(0, .24, kit.midi(note), 'Tao', 1), (.24, .34, kit.midi(note) - 2, 'rux', .8)], who, effort=.8, breathy=.2, vibrato=0, size=size, release=.1, seconds=.72), chance(0, .02), .8)
    word = back(word[:int(SR * .72)])
    put(out, whispers(.4, 4, 7) * np.linspace(.1, 1, int(SR * .4)), 0, .35)
    dip(out, .3, .2, .05)
    put(out, word, .3 - .12, 1.6)
    put(out, both(hard(thud(66, 700, .4), 2), noise(.06, 300, 4500) * dies(.06, 60, .0006) * 1.6), .3, 1.3)
    put(out, opening(noise(2.1, 40, 1400), (0, 1500), (.5, 600), (2.1, 170)) * hill(2.1, .12, .6, 1.8) * (.65 + .5 * np.clip(wander(2.1, 9), -1, 1)), .5, 1.0)
    put(out, room(word, 1.4, 1.0, 1200)[int(SR * .3):], .75, .30)
    return room(out, 1.7, .36, 1700)


def word_racing_heart():
    """A drum, faster and faster; pins in cloth."""
    out = silence(1.7)
    at, gap = 0, .27
    while at < 1.3:
        put(out, inside(skin(74, .3, .5, .7, 12)), at, .9)
        put(out, noise(.012, 1500, 9000) * dies(.012, 330, .0004), at + gap * .5, .35)
        at, gap = at + gap, max(.085, gap * .86)
    return room(out, .3, .1, 2600)


def word_headache():
    """An egg cracks, slowly."""
    out = silence(1.6)
    at, gap = 0, .28
    while at < 1.1:
        put(out, both(chip(chance(1300, 2600), .06), bone(chance(500, 900), .05) * .6), at, .4 + .4 * at)
        put(out, noise(.05, 1500, 8000) * dies(.05, 60, .001) * flutter(.05, 200, 260, .7), at, .3)
        at, gap = at + gap, gap * chance(.72, .9)
    put(out, shell(.25, 9), 1.12, .9)
    put(out, inside(sub(58, .9, .3, .3, 1.5)), .3, .25)
    return room(out, .4, .14, 3600)


def word_blurred_eyes():
    """A bandage is wound round, and the sound goes dull."""
    out = silence(1.5)
    for k in range(4):
        put(out, tone(cloth(.26, 12, 400, 7000) * hill(.26, .5), (300, 0), (900, -2 * k), (5000, -11 * k)), .24 * k, .9)
    put(out, noise(1.0, 80, 500) * hill(1.0, .5), .4, .5)
    put(out, inside(heartbeat(.7, 56, .22)), .85, .5)
    return room(out, .4, .15, 1900)


def word_nosebleed():
    """A thread unwinds; two drops of glass fall (0.5 and 0.8 s)."""
    out = silence(1.5)
    put(out, drawn(.45, 2300, 1400), 0, .7)
    put(out, pages(.4, 24, 9, 1300), .02, .25)
    for at, f in ((.5, 1760), (.8, 1318)):
        put(out, both(glass(f, .6, 7, .001), drop(f * .42, .3) * .8), at, .8)
    return room(out, .7, .22, 4200)


def word_spinning_head():
    """A wooden top spins, and wobbles."""
    out = silence(1.9)
    turn = line(1.5, (0, 21), (.8, 12), (1.5, 5))
    phase = np.cumsum(turn) / SR
    hum = through(noise(1.5, 100, 4200), (260, 26, 1), (540, 48, .7), (1250, 160, .35)) * (.35 + .65 * np.exp(-(phase % 1) * 4))
    wob = .6 + .4 * np.sin(TAU * np.cumsum(line(1.5, (0, 1.5), (1.5, 6))) / SR)
    put(out, bent(hum * wob, line(1.5, (0, 4), (1.5, -6))) * shape(1.5, .04, .1), 0, 1)
    put(out, topples(3, 380, .11), 1.4, .7)
    return room(out, .4, .14, 3200)


def black_flame(i):
    """A flame that breathes in and not out. It catches with a muffled whoop (0.35 s)."""
    out = silence(1.8)
    put(out, eats_light(.36), 0, 1.0)
    dip(out, .35, .1, .05)
    put(out, inside(whoomp(.7, 1.4)[int(SR * .03):], .7, 1100), .35, 1.5)
    put(out, noise(.09, 200, 2600) * dies(.09, 32, .0008), .35, 1.1)
    for k in range(3):
        put(out, eats_light(.33, 1.2), .55 + .34 * k, .7 - .17 * k)
    return room(out, .7, .2, 2200)


def black_flame_leaps(i):
    """It flutters through the air."""
    out = silence(1.0)
    long = .45
    put(out, noise(long, 70, 1500) * flutter(long, 16, 34, .8, .4) * hill(long, .5), 0, 1)
    put(out, eats_light(.42), .05, .7)
    put(out, inside(whoomp(.4, .9), .7, 1100), .44, .9)
    return room(out, .5, .16, 2400)


# ------------------------------------------------------------------ key 3: New life

def statue():
    """Stone grinds up out of the ground (to 0.6 s); its cloak is opened like heavy curtains (1.0 to 1.5 s), and there is light in it."""
    out = silence(3.0)
    put(out, slides(.62, (0, 14), (.5, 42), (.62, 20), size=2.4), 0, .8)
    put(out, soil(.8, (0, 1), (.8, 0), coarse=1.6), 0, .7)
    dip(out, .6, .2, .06)
    put(out, slab(2.2), .6, 1.4)
    for at, s in ((1.0, 1.6), (1.1, 1.3)):
        put(out, slides(.5, (0, 20), (.25, 52), (.5, 18), size=s), at, .55)
    put(out, cloak(.5, 1.2, 80), 1.0, .5)
    put(out, light(OLD, 1.7, .5, .8), 1.2, .55)
    return room(out, 1.3, .28, 2400)


def reborn_0():
    """Black fire takes the statue. It cracks, and falls to rubble (0.45 s)."""
    out = silence(2.2)
    put(out, inside(whoomp(.5, 1.6), .5, 1300), 0, .9)
    put(out, eats_light(.45, 1.5), .02, .7)
    put(out, crack(.3, 500), .16, .45)
    dip(out, .45, .25, .04)
    put(out, both(crack(.5, 230), slab(2.5)), .45, 1.1)
    put(out, stones(1.1, 17, 110, 620, .6), .47, .75)
    put(out, soil(1.2, (0, 1), (1.2, 0), coarse=2), .5, .7)
    return room(out, .8, .22, 2200)


def reborn_1():
    """A shell breaks. Petals. The first breath of a morning."""
    out = silence(2.6)
    put(out, shell(.45, 15, 2), 0, 1)
    put(out, both(husk(), husk(1.4)), .05, .5)
    put(out, light(WHOLE, 2.0, .16, .8), .1, .65)
    put(out, breath(.7, True, 1.05), .35, .42)
    put(out, pops(.8, 7), .3, .22)
    put(out, birds(1.3, 4), 1.0, .5)
    return room(out, 1.1, .26, 4600)


def command():
    """A crown of thorns comes down on a head (0.4 s): one creak, and a collar is buckled."""
    out = silence(1.5)
    put(out, swish(.36, 180, 1900, .85), 0, .4)
    put(out, twigs(.35, 6), 0, .3)
    dip(out, .4, .25, .05)
    put(out, both(log_(140, .3), crush(.15, 500, 3600, 9), hard(thud(80, 600, .3), 2) * .7), .4, 1.0)
    put(out, timber(.35, (0, 40), (.35, 14)), .47, .8)
    put(out, through(noise(.2, 300, 3600) * hill(.2, .6), (700, 160, 1), (1500, 400, .5)), .85, .4)
    put(out, both(anvil(1500, .14, 28), bone(820, .05)), 1.05, .5)
    put(out, chain(.15, 3), 1.1, .25)
    return room(out, .6, .18, 2800)


# ------------------------------------------------------------------ key 4: Seeds

def whirr(seconds, first=38, last=30, away=0.0, high=1500):
    """A small wing of a maple's seed."""
    beat = (.5 + .5 * np.sin(TAU * np.cumsum(line(seconds, (0, first), (seconds, last))) / SR)) ** 1.5
    out = filtered(noise(seconds, 260, 6500) * (.15 + .85 * beat), (0, (high, 380, 1), (high * 2.3, 800, .5)), (seconds, (high * (1 - .35 * away), 330, 1), (high * 2, 700, .4)), floor=.08)
    return out * shape(seconds, .02, .08) * np.linspace(1, 1 - .85 * away, len(out))


def seed_flies(i):
    out = silence(.75)
    put(out, both(husk(.5), twig(1200 + 90 * i) * .4), 0, .6)
    put(out, whirr(.6, 40 + 3 * i, 30, 1), .02, 1)
    return room(out, .3, .12, 4000)


def seed_dies(i):
    """A dry leaf, crushed between two fingers."""
    out = silence(.6)
    put(out, crush(.24, 1200, 7000, 15, .5), 0, .8)
    put(out, leaves(.4, (0, 1), (.4, 0), dry=1), 0, .6)
    put(out, breath(.3, False, 1.2), .15, .10)
    return room(out, .25, .08, 4400)


def seed_leaps(i):
    """Hurried, and a tick as it lands (0.4 s)."""
    out = silence(.75)
    put(out, whirr(.4, 46, 62 + 4 * i, 0, 1700), 0, .8)
    dip(out, .4, .1, .03)
    put(out, both(wood(900 + 80 * i, .07), twig(1500) * .5, inside(tap(170, 900, .09)) * .6), .4, .9)
    put(out, timber(.18, (0, 40), (.18, 80), size=.4), .44, .3)
    return room(out, .3, .11, 4000)


def born(i):
    """Husks fold back one after another (0.2 to 0.7 s); a chord of light (0.75 s); a small, surprised breath."""
    out = silence(2.7)
    put(out, timber(.6, (0, 16), (.6, 44), size=.8), 0, .5)
    for k in range(5):
        put(out, husk(1.6 - .16 * k), .2 + .11 * k, .85)
    dip(out, .75, .3, .05)
    put(out, light(WHOLE, 1.8, .03, .8), .75, .95)
    put(out, stars(.8, 6, 'D6', 6), .76, .12)
    put(out, both(wood(620, .1), pops(.05, 1)), .75, .5)
    put(out, breath(.22, True, 1.55 + .1 * i), 1.15, .42)
    put(out, sing([(0, .16, 74 + 2 * i, 'ha', .8)], 'soprano', effort=.15, breathy=.5, size=1.35, release=.08), 1.34, .28)
    return room(out, 1.1, .27, 4200)


def grown_up(i):
    """A bud opens; bells, far away."""
    out = silence(2.3)
    put(out, both(pops(.03, 1, 300, 320), husk(1.2) * .8), 0, 1)
    put(out, leaves(.8, (0, 0), (.15, 1), (.8, 0), dry=.1), .03, .55)
    put(out, light(('D4', 'F#4', 'A4', 'D5'), 1.6, .1, .4, .07), .08, .5)
    for k, note in enumerate(('D5', 'A5', 'F#5')):
        put(out, bell(note, 1.5, 2.2, .7, False), .3 + .17 * k, .10)
    return room(out, 1.2, .32, 3600)


def child_falls(i):
    """A toy of wood falls over, leaves blow off it; the light goes home with a sigh."""
    out = silence(2.2)
    put(out, topples(4, 460 - 40 * i, .15), 0, 1)
    put(out, leaves(1.1, (0, 0), (.2, 1), (1.1, 0), dry=.7), .12, .7)
    fading = light(('A4', 'F4', 'D4'), 1.6, .1, .8, .12)
    put(out, bent(fading, line(1.6, (0, 0), (.7, 0), (1.6, -2))), .35, .55)
    put(out, breath(.7, False, 1.2), .7, .35)
    return room(out, 1.0, .28, 3400)


def second_heart(i):
    """Two soft beats in a hollow gourd (0.15 and 0.45 s)."""
    out = silence(.9)
    put(out, leaves(.12, dry=0), .08, .08)
    for at, f, g in ((.15, 98, 1), (.45, 112, .75)):
        put(out, both(log_(f * (1 + .04 * i), .3, .15) * .8, inside(thud(f * .8, 420, .2)) * .7), at, g)
    return room(out, .3, .14, 1800)


def heart_takes():
    """Great leaves clap together (0.3 s). Silence. They burst open, and there is light (1.2 s)."""
    out = silence(3.0)
    put(out, swish(.29, 200, 4000, .9), 0, .4)
    put(out, leaves(.3, (0, .4), (.3, 1), dry=.1), 0, .5)
    dip(out, .3, .15, .04)
    put(out, both(husk(3), husk(2.4), hard(thud(76, 700, .3), 2), noise(.05, 400, 5200) * dies(.05, 60, .0006)), .3, 1.3)
    out = room(out, .5, .15, 3000)
    hush(out, .82, 1.19)
    put(out, inside(heartbeat(.3, 62, .14)), .88, .22)
    put(out, both(husk(3.4), breaks_open(1.2) * .6, noise(.06, 600, 8000) * dies(.06, 60, .0005)), 1.2, 1.0)
    late = silence(2.3)
    put(late, light(WHOLE + ('A5',), 1.7, .04, .9), 0, 1.0)
    put(late, leaves(1.2, (0, .4), (.1, 1), (1.2, 0), dry=.1), 0, .7)
    put(late, stars(1.0, 9), .05, .2)
    return put(out, room(late, 1.0, .28, 4600), 1.2, 1.0)[:int(SR * 3.0)] * shape(3.0, .001, .25)


def tree_hears():
    """Bark creaks; an ear pricks up; one string is plucked."""
    out = silence(1.6)
    put(out, timber(.5, (0, 10), (.5, 26), size=2.2), 0, .9)
    put(out, both(husk(.7), wood(760, .08) * .6), .5, .6)
    put(out, pluck('A3', 1.0, .4, .4), .62, 1.1)
    return room(out, .8, .24, 2800)


def nest(i):
    """Roots break out of the ground, and the first twigs are laid."""
    out = silence(1.3)
    put(out, breaks_open(.7), 0, .6)
    put(out, roots(.5, .7, 16, 50), 0, .7)
    for k in range(5):
        put(out, both(twig(chance(700, 1500)) * .6, wood(chance(500, 900), .08) * .5), .5 + .13 * k + chance(0, .04), .5)
    return room(out, .35, .12, 3400)


def nest_ready():
    """Straw settles, and a shimmer rises."""
    out = silence(2.0)
    put(out, leaves(1.0, (0, 1), (.3, .4), (.5, .7), (1.0, 0), dry=1, low=1500), 0, .8)
    put(out, twigs(.8, 6, 900, 2200), 0, .4)
    for k in range(6):
        put(out, both(rubbed(step(k, 'D4'), .8, .12, .5), glass(step(k, 'D5'), .6, 6, .003) * .4), .3 + .11 * k, .34)
    return room(out, 1.0, .28, 4200)


def harvest():
    """A bell under the ground; its ring runs outward, and roots burst up after it, one by one."""
    out = silence(3.0)
    put(out, both(bell('D3', 2.6, .9, .4, False), bronze(73.4, 2.5, .9, .8, .5) * .8), 0, .6)
    put(out, inside(thud(58, 420, .5)), 0, .8)
    put(out, slides(1.2, (0, 40), (1.2, 12), size=2) * np.linspace(1, .2, int(SR * 1.2)), .08, .3)
    for k in range(7):
        put(out, tone(both(breaks_open(.9), roots(.3, .9, 20, 60)), (100, 0), (900, 0), (5000, -2.2 * k)), .3 + .17 * k, 1.1 - .1 * k)
    return room(out, 1.4, .28, 2800)


def torn_out_0(i):
    """A small weed is pulled; earth trickles; it dissolves in a shimmer (0.6 s)."""
    out = silence(1.5)
    put(out, both(rip(.14, .6), soil(.5, (0, 1), (.5, 0))), 0, .9)
    put(out, inside(tap(140, 700, .14)), .12, .6)
    put(out, light(('A4', 'D5', 'E5'), .8, .1, .2), .58, .45)
    put(out, stars(.4, 5, 'D6', 6, 8), .6, .2)
    return room(out, .7, .22, 4200)


def torn_out_1(i):
    """A bush, with all its roots."""
    out = silence(1.9)
    put(out, both(timber(.6, (0, 14), (.6, 60), size=1.3), rip(.55, .5) * .7), 0, .9)
    for k in range(5):
        put(out, both(lets_go(('D3', 'F3', 'A3', 'C4', 'D4')[k], .25) * .5, twig(chance(400, 900))), .12 + .1 * k, .6)
    put(out, soil(1.0, (0, .4), (.55, 1), (1.0, 0), coarse=1.5), .05, .9)
    put(out, light(('D4', 'A4', 'D5', 'E5'), .95, .1, .2), .75, .45)
    put(out, stars(.5, 6, 'D6', 6, 8), .8, .2)
    return room(out, .7, .22, 3800)


# ------------------------------------------------------------------ key 4: Life

def climbs(gap=.085, count=9):
    """Leaves unfold up a long scale."""
    out = silence(count * gap + 1.0)
    for k in range(count):
        f = step(k, 'D4')
        put(out, both(rubbed(f, .75, .06, .5) * .7, music_box(f, .8) * .5), k * gap, .5)
        put(out, husk(.75 - .04 * k), k * gap, .4)
    return out


def bestow():
    """And flowers pop open."""
    out = tail(climbs(), .5)
    put(out, pops(.7, 8, 330, 900), .55, .4)
    put(out, light(WHOLE, 1.3, .15, .7), .78, .45)
    put(out, leaves(1.4, (0, .3), (.7, 1), (1.4, 0), dry=.1), .1, .4)
    return room(out, 1.0, .28, 4600)


def bestow_burns():
    """Too much of it: the scale turns into the roar of a fire."""
    out = tail(climbs(.06), .7)
    out = np.tanh(out * line(len(out) / SR, (0, 1), (.6, 4), (len(out) / SR, 5)))
    out *= line(len(out) / SR, (0, .5), (.5, .45), (.9, 0), (len(out) / SR, 0))
    put(out, whoomp(1.0, 1.8), .5, 1.2)
    put(out, flames(1.6, 1.6, 30) * np.interp(axis(1.6), (0, .15, .8, 1.6), (0, 1, .7, 0)), .5, 1.0)
    put(out, bent(back(light(OLD, .9, .1, .4)), line(.9, (0, 0), (.9, 5))), .0, .3)
    return room(out, .8, .2, 3200)


def blooms():
    """A gust, and a meadow opens all at once."""
    out = silence(1.9)
    put(out, wind(1.3, (0, 280), (.35, 900), (1.3, 420)) * hill(1.3, .3), 0, .6)
    put(out, leaves(1.5, (0, 0), (.3, 1), (1.5, 0), dry=.05), .02, .7)
    put(out, pops(.9, 22, 300, 1000, .8), .22, .5)
    put(out, light(('D4', 'F#4', 'A4', 'E5'), 1.4, .25, .4, .06), .25, .4)
    return room(out, .8, .24, 4600)


def surgery(i):
    """Calm. Scissors are laid down; thread through linen, again and again."""
    out = silence(2.1)
    put(out, both(steel(2100, .35, 12, .5), wood(520, .08) * .5), 0, .25)
    put(out, steel(2650, .25, 15, .4), .09, .13)
    for k in range(5):
        at = .24 + .34 * k + chance(-.02, .02)
        put(out, both(noise(.012, 900, 7000) * dies(.012, 260, .0005), bone(1050, .03) * .4), at, .5)
        put(out, drawn(.2, 1500 + 60 * i, 2700 + 90 * k), at + .03, .55)
        put(out, cloth(.12, 22), at + .2, .3)
    put(out, inside(sing('D3 .9 M, F#3 .5 M, E3 .5 M', 'tenor', 1, effort=.1, breathy=.3, vibrato=.1, attack=.2, release=.2, seconds=2.05)), .02, .10)
    return room(out, .35, .12, 4200)


def surgery_done_0():
    """The last stitch is pulled tight and cut (0.3 s)."""
    out = silence(1.7)
    put(out, drawn(.24, 1500, 3200), 0, .6)
    put(out, taut(.1, 'A3', 'E4', .3), .18, .4)
    dip(out, .3, .2, .03)
    put(out, both(steel(2700, .4, 11, .7), bone(900, .05), noise(.02, 1500, 9000) * dies(.02, 200, .0004)), .3, .7)
    put(out, both(bell('A4', 1.2, 2.2, .5, False) * .7, light(('D4', 'A4', 'F#5'), 1.3, .06, .4)), .38, .6)
    return room(out, .9, .25, 4600)


def surgery_done_1():
    """A seam rips from top to bottom; glass and thread spring out of it (0.35 s)."""
    out = silence(1.5)
    put(out, rip(.36, 1.4), 0, 1.1)
    for k in range(7):
        put(out, lets_go(up('C4', 2 * k), .16), .05 * k, .4)
    dip(out, .35, .4, .03)
    put(out, both(shards(8, .35, 1500, 4800), hard(tap(110, 800, .2), 2) * .7), .35, .9)
    put(out, beads(.7, 6), .4, .5)
    return room(out, .5, .16, 4600)


def stands_on():
    """Ropes snap taut (0.3 s): a body of wood is held up. A music box winds on."""
    out = silence(3.0)
    put(out, taut(.3, 'D2', 'D3', .6), 0, .7)
    put(out, topples(2, 300, .1), .0, .5)
    dip(out, .3, .3, .04)
    put(out, both(pluck('D3', .9, .8) * 1.6, pluck('A2', .9, .8) * 1.4, log_(150, .3), noise(.03, 600, 6000) * dies(.03, 130, .0005) * .6), .3, .9)
    put(out, timber(.7, (0, 34), (.7, 9), size=1.3), .4, .6)
    for k in range(7):
        put(out, both(bone(1600, .025), wood(900, .03) * .5), .85 + .045 * k, .22)
    for k, note in enumerate(('A5', 'F#5', 'G5', 'A5', 'F#5')):
        put(out, music_box(note, 1.1), 1.2 + .24 * k + .012 * k * k, .24 - .02 * k)
    return room(out, .8, .24, 3800)


def merge_in(i):
    """A door of bark rolls aside; a step into hollow wood; it closes. Rings run out through the trunk."""
    out = silence(1.7)
    put(out, both(timber(.32, (0, 18), (.32, 48), size=1.6), slides(.3, size=.7) * .4), 0, .9)
    put(out, log_(120, .35), .36, .9)
    put(out, both(timber(.22, (0, 44), (.22, 20), size=1.6), log_(84, .4)), .56, .85)
    for k in range(4):
        put(out, inside(log_(98 * 1.12 ** k, .4, .1)), .74 + .15 * k, .42 - .08 * k)
    return room(out, .7, .24, 1900)


def merge_out(i):
    """The same door the other way; bark and eggshell crack off a body."""
    out = silence(1.5)
    put(out, both(timber(.26, (0, 20), (.26, 56), size=1.6), log_(96, .3) * .7), 0, .9)
    put(out, log_(135, .3), .26, .7)
    put(out, shell(.4, 13, 1.6), .34, .8)
    put(out, twigs(.5, 9, 400, 1500), .32, .7)
    put(out, soil(.4, (0, 1), (.4, 0)), .4, .35)
    return room(out, .5, .16, 3200)


def teem(i):
    """Scurrying, squeaks, mushrooms. It is heard once a second for as long as it lasts."""
    long = 1.35
    out = leaves(long, (0, .7), (long, .7), dry=.2, dense=.7) * .5
    out += soil(long, (0, .6), (long, .6)) * .4
    for k in range(5):
        at = chance(0, long - .3)
        for j in range(int(chance(4, 9))):
            put(out, both(crumbs(.03, 3, 1200, 5200, .006), inside(thud(chance(190, 280), 900, .05)) * .5), at + .042 * j, chance(.2, .5))
    for _ in range(3 + i % 2):                                         # what squeaks
        d, f = chance(.05, .11), chance(1700, 2700)
        way = f * (1 + .25 * hill(d, .4, .7, 1)) * (1 + .03 * wander(d, 90))
        put(out, np.sin(TAU * np.cumsum(way) / SR) * hill(d, .3) + noise(d, f, f * 2.4) * hill(d, .3) * .4, chance(0, long - .15), chance(.12, .3))
    put(out, pops(long - .1, 7, 220, 560), .02, .5)
    return runs_on(room(out, .3, .1, 4200)[:int(SR * long)], .35)


def supreme_step(i):
    """A foot of stone comes down: slabs grind and crack, pebbles settle."""
    out = silence(1.6)
    put(out, both(hard(thud(47 - 2 * i, 520, .7), 2.6), boom(38, .8, 5) * .5), 0, 1.3)
    put(out, slab(4.5), 0, .8)
    put(out, slides(.5, (0, 50), (.5, 12), size=3), .04, .5)
    put(out, crack(.4, 200 + 40 * i), .05, .45)
    put(out, stones(.9, 9, 130, 640, .7), .12, .4)
    return room(hard(out, 1.2), .9, .22, 1800)


# ------------------------------------------------------------------ the list

SOUNDS = {
    # Life, key 1
    'life_drawn': several(life_drawn, 4), 'blood_pays': (blood_pays,), 'intimidate': (intimidate,), 'cowed': several(cowed, 3), 'merciless_0': several(merciless_0, 3), 'merciless_1': several(merciless_1, 3),
    'shield_held': (shield_held,), 'shield_takes': several(shield_takes, 3), 'shield_thrown': (shield_thrown,), 'shield_lands': several(shield_lands, 2), 'shakedown': (shakedown,), 'exit_0': (exit_0,), 'exit_1': (exit_1,),
    # key 2
    'prune_0': several(prune_0, 3), 'prune_1': several(prune_1, 2), 'mow': several(mow, 3), 'reaped': several(reaped, 4), 'bed': (bed,), 'bed_picked': several(bed_picked, 2), 'bed_ends': (bed_ends,), 'concoct': (concoct,),
    'bottle_drunk': several(bottle_drunk, 2), 'bottle_breaks': several(bottle_breaks, 2), 'breath_stops': (breath_stops,), 'hedge': (hedge,), 'hedge_pricks': several(hedge_pricks, 4), 'hedge_ends': (hedge_ends,),
    # key 3
    'circle_drawn': (circle_drawn,), 'circle_lights': several(circle_lights, 3), 'circle_keeps': (circle_keeps,), 'circle_ends': (circle_ends,), 'lands_wake': (lands_wake,), 'captive_gives': several(captive_gives, 3), 'lands_end': (lands_end,),
    'soul_gone': (soul_gone,), 'soul_comes': (soul_comes,), 'blood_rises': (blood_rises,), 'blood_strikes': several(blood_strikes, 3), 'corpse_rises': (corpse_rises,), 'blood_falls': (blood_falls,), 'armour': (armour,),
    'armour_bursts': (armour_bursts,), 'life_burning': several(life_burning, 2), 'burns_itself': (burns_itself,), 'evil_word': (evil_word,), 'word_racing_heart': (word_racing_heart,), 'word_headache': (word_headache,),
    'word_blurred_eyes': (word_blurred_eyes,), 'word_nosebleed': (word_nosebleed,), 'word_spinning_head': (word_spinning_head,), 'black_flame': several(black_flame, 2), 'black_flame_leaps': several(black_flame_leaps, 2),
    'statue': (statue,), 'reborn_0': (reborn_0,), 'reborn_1': (reborn_1,), 'command': (command,),
    # key 4
    'seed_flies': several(seed_flies, 3), 'seed_dies': several(seed_dies, 2), 'seed_leaps': several(seed_leaps, 2), 'born': several(born, 2), 'grown_up': several(grown_up, 2), 'child_falls': several(child_falls, 2),
    'second_heart': several(second_heart, 2), 'heart_takes': (heart_takes,), 'tree_hears': (tree_hears,), 'nest': several(nest, 2), 'nest_ready': (nest_ready,), 'harvest': (harvest,), 'torn_out_0': several(torn_out_0, 2),
    'torn_out_1': several(torn_out_1, 2), 'bestow': (bestow,), 'bestow_burns': (bestow_burns,), 'blooms': (blooms,), 'surgery': several(surgery, 2), 'surgery_done_0': (surgery_done_0,), 'surgery_done_1': (surgery_done_1,),
    'stands_on': (stands_on,), 'merge_in': several(merge_in, 2), 'merge_out': several(merge_out, 2), 'teem': several(teem, 4), 'supreme_step': several(supreme_step, 4),
}

SUBTITLES = {
    'life_drawn': 'Life is drawn', 'blood_pays': 'Someone pays in blood', 'intimidate': 'A villain spreads their coat', 'cowed': 'Someone is afraid', 'merciless_0': 'A merciless blow', 'merciless_1': 'A crushing blow',
    'shield_held': 'Someone is held by the collar', 'shield_takes': 'Someone else is hit', 'shield_thrown': 'Someone is thrown', 'shield_lands': 'Someone lands hard', 'shakedown': 'A purse is emptied',
    'exit_0': 'A villain vanishes', 'exit_1': 'A villain reappears',
    'prune_0': 'Garden shears snip', 'prune_1': 'Something rotten is cut away', 'mow': 'A scythe sweeps', 'reaped': 'A stalk is cut', 'bed': 'A garden bed is dug', 'bed_picked': 'A herb is picked', 'bed_ends': 'A garden bed withers',
    'concoct': 'A pestle turns', 'bottle_drunk': 'Someone drinks a concoction', 'bottle_breaks': 'A bottle breaks', 'breath_stops': 'A scorpion stings', 'hedge': 'A hedge grows', 'hedge_pricks': 'Thorns prick', 'hedge_ends': 'A hedge dries out',
    'circle_drawn': 'Chalk draws a circle', 'circle_lights': 'A candle takes', 'circle_keeps': 'A circle holds', 'circle_ends': 'Candles go out', 'lands_wake': 'The ground wakes', 'captive_gives': 'A captive sighs',
    'lands_end': 'The ground falls asleep', 'soul_gone': 'Someone slips among the souls', 'soul_comes': 'Someone steps out of the souls',
    'blood_rises': 'Threads of blood get up', 'blood_strikes': 'Glass scrapes glass', 'corpse_rises': 'A puppet is pulled to its feet', 'blood_falls': 'Threads of blood fall as glass', 'armour': 'Plates of glass close',
    'armour_bursts': 'Glass armour bursts', 'life_burning': 'Life burns', 'burns_itself': 'Someone burns their own life',
    'evil_word': 'An evil word is spoken', 'word_racing_heart': 'A heart races', 'word_headache': 'Something cracks in a head', 'word_blurred_eyes': 'Everything goes dull', 'word_nosebleed': 'Two drops of glass fall',
    'word_spinning_head': 'A top wobbles', 'black_flame': 'A black flame breathes in', 'black_flame_leaps': 'A black flame leaps',
    'statue': 'A stone woman opens her cloak', 'reborn_0': 'A statue burns and falls', 'reborn_1': 'Someone is born anew', 'command': 'A crown of thorns closes',
    'seed_flies': 'A seed whirrs', 'seed_dies': 'A seed crumbles', 'seed_leaps': 'A seed leaps', 'born': 'A fruit opens', 'grown_up': 'A child is grown up', 'child_falls': 'A child falls', 'second_heart': 'A second heart beats',
    'heart_takes': 'Leaves close around someone', 'tree_hears': 'A tree pricks up its ears', 'nest': 'Twigs are laid', 'nest_ready': 'A nest is ready', 'harvest': 'A bell rings under the ground', 'torn_out_0': 'A seed is torn out',
    'torn_out_1': 'A sprout is torn out', 'bestow': 'Leaves unfold', 'bestow_burns': 'Too much life burns', 'blooms': 'A meadow opens', 'surgery': 'Thread is drawn through linen', 'surgery_done_0': 'A last stitch is cut',
    'surgery_done_1': 'A seam rips', 'stands_on': 'Ropes hold someone up', 'merge_in': 'Someone steps into wood', 'merge_out': 'Someone steps out of wood', 'teem': 'Vermin scurry', 'supreme_step': 'A foot of stone comes down',
}

# dB below the middle of the mod's sounds, and above it
QUIET = {'life_drawn': 8, 'blood_pays': 3, 'cowed': 3, 'shield_held': 2, 'shield_takes': 1, 'shield_thrown': 2, 'shakedown': 2, 'exit_0': 2, 'exit_1': 4, 'reaped': 6, 'bed': 2.5, 'bed_picked': 4, 'bed_ends': 5, 'concoct': 3,
         'bottle_drunk': 3, 'hedge_pricks': 4, 'hedge_ends': 3, 'circle_drawn': 2, 'circle_lights': 3, 'circle_ends': 3, 'captive_gives': 8, 'soul_gone': 2, 'soul_comes': 1.5, 'blood_strikes': 2, 'armour': 1.5, 'life_burning': 2,
         'word_racing_heart': 2, 'word_headache': 2, 'word_blurred_eyes': 3, 'word_nosebleed': 2, 'word_spinning_head': 2, 'seed_flies': 3, 'seed_dies': 4, 'seed_leaps': 3, 'grown_up': 1, 'child_falls': 1, 'second_heart': 9,
         'tree_hears': 4, 'nest': 4, 'nest_ready': 3, 'torn_out_0': 2, 'torn_out_1': 1, 'surgery': 4, 'surgery_done_0': 1, 'merge_in': 2, 'merge_out': 1, 'teem': 6, 'command': .5, 'black_flame_leaps': 1.5, 'corpse_rises': 1}
LOUD = {'merciless_1': 1, 'evil_word': 1.5, 'harvest': 1, 'lands_wake': 1, 'supreme_step': 1.5, 'heart_takes': .5, 'armour_bursts': 1}
FAR = {'lands_wake': 32, 'lands_end': 24, 'evil_word': 28, 'harvest': 32, 'supreme_step': 40}          # attenuation_distance; ModSounds.chaosPrimogenitorCarries must send them as far

# at which ticks something is heard to happen because it is seen to happen (sound_check.py measures it)
HITS = {
    'blood_pays': (5,), 'intimidate': (11,), 'cowed': (6,), 'merciless_0': (0,), 'merciless_1': (0,), 'shakedown': (8,), 'exit_1': (5,), 'prune_0': (7,), 'prune_1': (7,), 'concoct': (22,), 'breath_stops': (9,),
    'statue': (12,), 'reborn_0': (9,), 'command': (8,), 'seed_leaps': (8,), 'born': (15,), 'heart_takes': (6, 24), 'word_nosebleed': (10, 16), 'evil_word': (6,), 'soul_comes': (4,), 'surgery_done_1': (7,),
    'stands_on': (6,), 'blood_rises': (22,), 'supreme_step': (0,), 'bottle_breaks': (0,),
}
SHRILL_OK = set()                                                       # glass, ice, birds and steel may be shrill
RUNS = {'teem': 20}                                                     # these run on without a seam when they are played again after so many ticks
SOFT_START = {'life_drawn', 'black_flame', 'lands_wake', 'captive_gives', 'second_heart', 'lands_end', 'nest_ready', 'blooms', 'mow', 'black_flame_leaps', 'bestow_burns', 'bestow'}          # may begin softly

sys.modules.setdefault('sounds', sys.modules[__name__])                 # they take their small things from here
for _more in ('sounds_higher', 'sounds_forms', 'sounds_highest'):       # their own lists
    if os.path.exists(os.path.join(os.path.dirname(os.path.abspath(__file__)), _more + '.py')):
        _module = __import__(_more)
        for _name in ('SOUNDS', 'SUBTITLES', 'QUIET', 'LOUD', 'FAR', 'HITS', 'RUNS', 'SOFT_START', 'SHRILL_OK'):
            globals()[_name].update(getattr(_module, _name, ()))


# ------------------------------------------------------------------ one level for all of them

LOUDNESS, PEAK = 10 ** (-16.5 / 20), .8                                # as in ../everlasting/sounds.py: the middle of the mod's sounds


def held_down(sound, ceiling):
    """Its peaks are turned down a little before they come (3 ms) and let go again slowly (70 ms), instead of being cut off."""
    step = 32
    n = -(-len(sound) // step)
    peaks = np.max(np.abs(np.pad(sound, (0, n * step - len(sound))).reshape(n, step)), axis=1)
    ahead = np.max(np.lib.stride_tricks.sliding_window_view(np.pad(peaks, (4, 4)), 9), axis=1)
    want = np.minimum(1, ceiling / np.maximum(ahead, 1e-9))
    gain, now, back = np.empty(n), 1.0, 1 - np.exp(-step / SR / .07)
    for i in range(n):
        now = want[i] if want[i] < now else now + (want[i] - now) * back
        gain[i] = now
    gain = np.convolve(np.pad(gain, 2, mode='edge'), np.ones(5) / 5, 'valid')
    return sound * np.interp(np.arange(len(sound)), np.arange(n) * step + step / 2, gain)


def finish(sound, quieter=0.0):
    """Its end trimmed (never its beginning: the ticks count), the boom taken out of the way of the rest, brought to one loudness, its
    peaks held down, by 7 dB at the most: a short dry blow stays short and dry, even if it is then a little softer than asked."""
    loud = np.nonzero(np.abs(sound) > .006 * np.max(np.abs(sound)))[0]
    sound = sound[:loud[-1] + 1] - np.mean(sound)
    sound = tone(sound, (25, -14), (45, -9), (80, -5.5), (130, -2.6), (240, 0), (20000, 0))
    n = min(len(sound) // 4, int(SR * .08))
    sound[-n:] *= smooth(np.linspace(1, 0, n))
    sound[:32] *= np.linspace(0, 1, 32)
    goal = LOUDNESS * 10 ** (-quieter / 20)
    gain = goal / kit.loudness(sound)
    for _ in range(4):                                                 # what the peaks lose is given back to all of it, as far as it goes
        out = held_down(sound * min(gain, 2.2 * PEAK / np.max(np.abs(sound))), PEAK * .92)
        gain *= goal / kit.loudness(out)
    out = PEAK * np.tanh(out / PEAK * 1.02) / np.tanh(1.02)
    return out * min(1, goal / kit.loudness(out))


# ------------------------------------------------------------------ files, events, subtitles

def files_of(name, makers):
    return [name] if len(makers) == 1 else [f'{name}_{i + 1}' for i in range(len(makers))]


def write(path, samples):
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 's16le', '-ar', str(SR), '-ac', '1', '-i', 'pipe:0', '-c:a', 'libvorbis', '-q:a', '3', '-map_metadata', '-1',
                    '-fflags', '+bitexact', path], input=np.asarray(np.clip(samples, -1, 1) * 32767, dtype='<i2').tobytes(), check=True)


def made(one):
    """Makes and writes one file: (folder, name, number)."""
    folder, name, i = one
    makers = SOUNDS[name]
    file = files_of(name, makers)[i]
    kit.seed(zlib.crc32(name.encode()) + i)
    samples = finish(makers[i](), QUIET.get(name, 0) - LOUD.get(name, 0))
    write(os.path.join(folder, file + '.ogg'), samples)
    return file, len(samples) / SR


def replaced(path, own, new, ascii_):
    """The lines of 'own' in a flat .json file are taken out and the new ones put at its end. Everything else stays as it is, byte for
    byte, and it is read and written back at once: others write these two files too."""
    with open(path, encoding='utf-8') as f:
        text = f.read()
    kept, skip, tail = [], False, '\n' if text.endswith('\n') else ''
    lines = text.rstrip().split('\n')
    assert lines[0] == '{' and lines[-1] == '}', path
    for row in lines[1:-1]:
        if row.startswith('  "'):                                      # an entry of the file itself begins
            skip = row.startswith(f'  "{own}')
        if not skip:
            kept.append(row)
    if new:
        kept[-1] = kept[-1].rstrip(',') + ','
        kept += json.dumps(new, indent=2, ensure_ascii=ascii_).split('\n')[1:-1]
    kept[-1] = kept[-1].rstrip(',')
    text = '\n'.join(['{', *kept, '}']) + tail
    json.loads(text)
    with open(path, 'w', encoding='utf-8') as f:
        f.write(text)


def register(assets):
    """sounds.json and the subtitles, for the whole list. What no longer exists goes."""
    events, lang = {}, {}
    for name, makers in SOUNDS.items():
        entries = [{'name': f'circle_of_inevitability:{PATHWAY}/{file}'} for file in files_of(name, makers)]
        if FAR.get(name):
            for entry in entries:
                entry['attenuation_distance'] = FAR[name]
        key = f'subtitles.circle_of_inevitability.{PATHWAY}.{name}'
        events[f'{PATHWAY}.{name}'] = {'subtitle': key, 'sounds': entries}
        lang[key] = SUBTITLES[name]
    replaced(os.path.join(assets, 'sounds.json'), PATHWAY + '.', events, True)
    replaced(os.path.join(assets, 'lang/en_us.json'), f'subtitles.circle_of_inevitability.{PATHWAY}.', lang, False)


def main(assets, only=None):
    folder = os.path.join(assets, 'sounds', PATHWAY)
    os.makedirs(folder, exist_ok=True)
    began = time.time()
    wanted = [n for n in SOUNDS if not only or any(n == o or n.startswith(o + '_') for o in only)]
    jobs = [(folder, n, i) for n in wanted for i in range(len(SOUNDS[n]))]
    with multiprocessing.get_context('fork').Pool() as pool:
        for file, long in pool.imap(made, jobs):
            print(f'{file} {long:.2f} s')
    known = {f + '.ogg' for n, m in SOUNDS.items() for f in files_of(n, m)}
    for file in set(os.listdir(folder)) - known:                        # a sound that is no longer in the list
        os.remove(os.path.join(folder, file))
    register(assets)
    size = sum(os.path.getsize(os.path.join(folder, f)) for f in os.listdir(folder))
    print(f'{len(wanted)} sounds in {time.time() - began:.0f} s; {len(os.listdir(folder))} files, {size / 1e6:.2f} MB')


if __name__ == '__main__':
    args = sys.argv[1:]
    only = None
    if '--only' in args:
        i = args.index('--only')
        only = args[i + 1].split(',')
        args = args[:i] + args[i + 2:]
    main(args[0], only)
