"""Synthesizes the Tail Devourer Pathway's sounds, and writes their events into sounds.json and their subtitles into the language file.

python3 tools/model_gen/tail_devourer_sounds/sounds.py src/main/resources/assets/circle_of_inevitability [--only bite,stove]

A stomach that growls, teeth, cutlery, fat in a pan, one deep swallow, the sea under the floor, and an old bronze far behind it all. The
higher the Sequence, the larger the mouth and the less of a kitchen is left.
    belly.py           the instruments (on top of ../everlasting/sound_kit.py)
    sounds.py          this one: hunger, keys 1 to 4 (TailDevourerFx), and the list of all of them
    sounds_higher.py   keys 5 and 6, heads, the Mythical Forms (TailDevourerFxHigher)
    sounds_highest.py  key 7 and Sequence 0 (TailDevourerFxHighest)
    sound_check.py     looks at the finished files: loudness, clipping, whether what is heard comes when it is seen, a sheet of spectrograms
Needs numpy and ffmpeg (with libvorbis). The .ogg files go to sounds/tail_devourer/, mono 44.1 kHz. A new sound: a function here (or in
a file beside), its line in SOUNDS and in SUBTITLES, and its name in sounds/ModSounds.java (TAIL_DEVOURER); TailDevourerSoundGameTests
finds what was forgotten. Several makers in one line of SOUNDS are variations, the game takes one of them by chance. --only takes names
or beginnings of names; the events of all are written every time. What it makes is the same every time: chance is seeded by the name.
RUNS names what is played again and again and must have no seam (see runs_on in sounds_higher.py). HITS says at which ticks (20 a second) something in a sound meets something on the screen: sound_check.py measures that it does.
"""
import json
import os
import subprocess
import sys
import time
import zlib

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from belly import *  # noqa: E402,F401,F403  (all the instruments, and those of the Everlasting's sound_kit)
from belly import SR, TAU, kit  # noqa: E402

PATHWAY = 'tail_devourer'
TICK = .05


# ------------------------------------------------------------------ small things used again and again

def cork(freq=420):
    """It is pulled."""
    out = put(silence(.16), noise(.018, 600, 6000) * dies(.018, 200, .0006), 0, .7)
    t = axis(.09)
    put(out, np.sin(TAU * np.cumsum(freq * (1 + 1.3 * (t / .09) ** .6)) / SR) * dies(.09, 38, .001), 0, 1)
    return put(out, noise(.1, 300, 2400) * hill(.1, .15), .004, .3)


def slap(low=140, skin_=3200, loud=1.0):
    """A flat hand, or a wet patch."""
    return both(noise(.09, 260, skin_) * dies(.09, 52, .0008), inside(thud(low, 700, .2), .4) * .8) * loud


def patter(seconds, first=6.0, last=11.0, away=True):
    """Someone runs, and gets smaller."""
    out, at, i = silence(seconds + .2), 0, 0
    while at < seconds:
        x = at / seconds
        foot = both(inside(thud(105 + 12 * (i % 2), 700, .12), .5), noise(.05, 500, 3600) * dies(.05, 75, .001) * .5)
        put(out, tone(foot, (100, 0), (900, 0), (4000, -14 * x if away else 0)), at, 1 - .85 * x if away else 1)
        at, i = at + 1 / (first + (last - first) * min(1, 2 * x)), i + 1
    return out


def wound(first, last, low='A3'):
    """Two notes wind round each other for 0.6 seconds and meet in one. first, last: semitones between them at both ends."""
    long, f = .66, kit.hz(low)
    t, out = axis(long), 0
    for side in (-1, 1):
        way = line(long, (0, first), (.6, last), (long, last)) * side / 2 + 1.6 * side * np.sin(TAU * line(long, (0, 2.2), (.6, 8), (long, 8)) * t) * np.interp(t, (0, .5, .6), (1, .7, 0))
        voice, _ = kit.throat(f * 2 ** (way / 12) * (1 + .004 * wander(long, 30)), .32, 7000, 2.2, 1.2)
        out = out + voice * np.interp(t, (0, .06, .42, .57, .6, long), (0, .6, .8, .3, .35, 0)) * (.75 + .25 * side)
    return tone(out, (150, -3), (500, 2), (1500, 0), (4000, -8)) * .22


# ------------------------------------------------------------------ hunger

def hunger_state_sated(i):
    """Full. A hum, and a small burp behind a hand."""
    out = silence(1.7)
    tune = ('G2 .5 M, B2 .4 M, G2 1.3 M', 'F2 .8 M, G2 .5 M, D2 1.1 M')[i]
    put(out, sing(tune, 'bass', .36, effort=.3, vibrato=.15, attack=.07, release=.25, breathy=.12, scoop=.8), 0, 1.0)
    put(out, tone(belch(.24 + .05 * i, (0, 96), (.1, 122), (.28, 84), wet=.2, windy=.35), (100, 0), (700, 0), (1800, -13), (5000, -26)), .78 + .06 * i, .75)
    put(out, breath(.42, False), 1.06 + .06 * i, .16)
    put(out, inside(gurgle(.3, 90, 130)), .3, .25)
    return room(out, .5, .14, 2600)


def hunger_state_hungry(i):
    """One long growl, and everybody at the table hears it."""
    long = (1.7, 1.45, 1.9)[i]
    bend = (((0, 34), (.5, 62), (1.1, 48), (long, 30)), ((0, 58), (.4, 40), (.9, 66), (long, 38)), ((0, 40), (.7, 52), (1.2, 78), (long, 34)))[i]
    out = put(silence(long + .2), growl(long, *bend, size=1.1, rough=.45), 0, 1)
    put(out, inside(gurgle(.35, 150, 90, 1.2)), long * .7, .5)
    return room(out, .5, .16, 2000)


def hunger_state_ravenous(i):
    """Deeper, and it is no longer only the belly: teeth grate in the ground at 0.35 s."""
    out = silence(2.3)
    put(out, growl(2.0, (0, 52), (.6, 88 - 8 * i), (1.3, 60), (2.0, 34), size=2.3, rough=.8), 0, 1)
    put(out, creak(.35, 9, 30, 2.6), 0, .35)
    put(out, teeth_grate(.62, 2.2), .35, .6)
    put(out, both(bone(330, .12), inside(thud(66, 420, .3))), .35, .9)
    put(out, stones(.5, 7, 130, 520), .4, .35)
    put(out, draws(.8, 2.2, .8), 1.05, .30)
    return room(out, .8, .2, 2000)


def hunger_state_starving():
    """Nothing is left in there. Great teeth stand up all round, and far off somebody strikes the old bronze (0.4 s)."""
    out = silence(3.2)
    put(out, both(gurgle(.3, 70, 110, 3), inside(thud(60, 300, .3)) * .4), 0, .5)
    put(out, growl(2.7, (0, 40), (.8, 84), (1.7, 58), (2.7, 30), size=4, rough=1, beat=(9, 14)), 0, 1.1)
    for k in range(9):                                                 # one tooth after another, round and round
        put(out, both(bone(chance(260, 520), .16, .6) * .8, inside(thud(chance(58, 78), 460, .25))), .4 + .062 * k + (0 if k == 0 else chance(-.01, .01)), 1.7 - .13 * k)
    put(out, stones(.6, 8, 90, 420), .36, .4)
    far = room(bronze(98, 2.7, .8, 1.3, .6), 2.4, .8, 1500)
    put(out, tone(far, (100, 0), (700, 0), (2600, -14)), .4, .85)
    put(out, sub(line(2.4, (0, 46), (2.4, 30)), 2.4, .4, .9, 1.3), .3, .30)
    return room(out, 1.3, .24, 1800)


def starving_bite(i):
    """Quick and small, at your own shoulder (0.25 s)."""
    out = silence(.75)
    put(out, creak(.2, 26, 52, .7), 0, .3)
    put(out, breath(.2, True, 1.1), 0, .16)
    put(out, snap(.6 + .08 * i, .35, 5), .25, .9)
    put(out, rip(.15 + .03 * i, 1.1), .262, .6)
    put(out, cloth(.22, 26), .26, .35)
    return room(out, .3, .1, 3600)


def loses_itself():
    """The mask claps on (0.3 s), and then it is not one mouth that breathes."""
    out = silence(4.3)
    put(out, both(anvil(310, .3, 14) * .5, cloth(.2, 20)), 0, .4)
    put(out, swish(.29, 300, 2600, .9), 0, .26)
    put(out, bent(bronze(150, .32, 3, .4, 0)[::-1], line(.32, (0, -3), (.32, 0))), 0, .22)
    put(out, hard(both(bronze(118, 2.6, 1.15, .7, 1.1), anvil(262, .7, 9) * .5, thud(74, 700, .4)), 1.7), .3, 1.15)
    for at, note in ((.36, 520), (.41, 610), (.52, 470)):              # it rattles into place
        put(out, both(anvil(note, .22, 22) * .6, bone(note, .06) * .5), at, .28)
    put(out, many_mouths(3.6, 7, 1.55, 1.5) * shape(3.6, .5, .7), .55, .95)
    put(out, growl(3.0, (0, 30), (1.2, 44), (2.2, 36), (3.0, 27), size=3, rough=.7, wet=.3) * shape(3.0, .6, .6), .9, .5)
    for at in (1.45, 2.3, 3.05):
        put(out, tone(snap(1.4, .2, 5), (100, 0), (1500, 0), (5000, -8)), at + chance(0, .1), .16)
    return room(out, 1.1, .22, 2400)


def taste(i):
    """A click of the tongue, and it spreads (0.35 s)."""
    out = silence(1.2)
    put(out, both(bone(1250 + 120 * i, .04) * .5, smack(1.1)), 0, 1)
    put(out, slurp(.2, 700, 1300 + 200 * i, 30), .08, .26)
    put(out, oil(1.0, 420 + 60 * i, 7, 9, 1.4) * hill(1.0, .33, 1.2, 1.3), .02, .85)
    for k, f in enumerate((1318, 1760, 2349)):
        put(out, tone(glass(f * (1 + .02 * i), .7, 6, .02), (400, 0), (5000, 0), (9000, -12)), .35 + .035 * k, .13 - .03 * k)
    put(out, inside(gurgle(.26, 110, 170)), .38, .35)
    return room(out, .8, .26, 3600)


# ------------------------------------------------------------------ key 1: Tramp

def dirty_blow_0(i):
    """A boot, on a knee (0.15 s)."""
    out = silence(.6)
    put(out, swish(.13, 260, 2600, .75), 0, .26)
    put(out, cloth(.12, 30), 0, .14)
    put(out, both(bone(300 + 40 * i, .12, .8), bone(760 + 90 * i, .06) * .55), .15, .9)
    put(out, hard(thud(104 - 8 * i, 900, .2), 2.0), .15, .75)
    put(out, noise(.03, 500, 5000) * dies(.03, 120, .0004), .15, .8)
    put(out, through(noise(.09, 200, 4000) * dies(.09, 48, .001), (520, 160, 1), (1500, 400, .6)), .152, .5)          # leather
    put(out, crumbs(.2, 9, 700, 3400, .01, .5), .17, .35)
    return room(hard(out, 1.3), .35, .13, 3000)


def dirty_blow_1(i):
    """A handful of sand (0.15 s), and somebody who has it in the mouth."""
    out = silence(.95)
    put(out, noise(.16, 1700, 11000) * hill(.16, .5, 1.6, 1.2) * (.5 + .5 * np.clip(wander(.16, 140) + .3, 0, 1)), 0, .34)
    put(out, noise(.13, 1300, 8500) * dies(.13, 30, .001), .15, 1.15)
    put(out, crumbs(.4, 60, 2200, 9500, .005, .5), .15, .9)
    put(out, inside(thud(150, 900, .1), .3), .15, .5)
    at = .36 + .03 * i
    for k in range(3 - i % 2):                                         # pfft, pfft
        long = chance(.07, .11)
        lips_ = noise(long, 500, 7000) * flutter(long, 48, 38, .8, .4) * hill(long, .15, .5, 1.4)
        put(out, both(through(lips_, (1100, 400, 1), (3200, 1200, .6), floor=.1), inside(gurgle(long, 130, 95), .4) * .3), at, .5 - .08 * k)
        at += long + chance(.05, .09)
    return room(out, .35, .12, 4200)


def dirty_blow_2(i):
    """Two skulls (0.1 s). Afterwards the world is a long way off, and rings."""
    out = silence(1.5)
    put(out, both(swish(.1, 200, 1500, .7), cloth(.1, 30) * .5), 0, .24)
    put(out, both(bone(430 + 30 * i, .16, .7), bone(585 + 25 * i, .13, .8) * .8), .1, 1.1)
    put(out, hard(thud(88, 620, .25), 2.0), .1, .8)
    put(out, noise(.02, 400, 4500) * dies(.02, 170, .0004), .1, .7)
    t = axis(1.3)
    ear_ = sum(g * np.sin(TAU * np.cumsum(f * (1 + .0025 * wander(1.3, 9))) / SR + p) for f, g, p in ((2210 + 90 * i, 1, 0), (2231 + 90 * i, .8, 1), (3310 + 60 * i, .3, 2)))
    put(out, ear_ * np.interp(t, (0, .06, .3, 1.3), (0, 1, .55, 0)) * (.8 + .2 * np.sin(TAU * 5.5 * t)), .13, .10)
    put(out, inside(noise(1.0, 60, 800) * dies(1.0, 4, .05)), .12, .30)
    put(out, inside(sing('E2 .3 xa', 'bass', 1, effort=.5, scoop=1, release=.12, breathy=.25)), .16, .4)
    return room(out, .6, .2, 2200)


def hungry_look():
    """The lips, slowly; then a knife on a fork: once (0.3 s), and once more (0.7 s)."""
    out = silence(1.7)
    put(out, lick(.3), 0, .85)
    put(out, whet(.22, 1500, 2500), .3, .62)
    put(out, whet(.3, 1600, 2900, False), .7, .8)
    put(out, inside(growl(1.3, (0, 32), (.6, 46), (1.3, 30), size=1.3, rough=.4)), .15, .6)
    return room(out, .6, .16, 4200)


def adapt():
    """Three seconds: cloth is pulled round, and somebody sews."""
    out = silence(3.05)
    put(out, cloth(.5, 14), 0, .9)
    for k, at in enumerate((.42, .86, 1.28, 1.7, 2.1, 2.48)):
        put(out, both(noise(.012, 900, 7000) * dies(.012, 260, .0005), bone(980, .03) * .4), at, .55)                      # the needle goes in
        long = .21 - .012 * k
        thread = filtered(noise(long, 900, 10000), (0, (1500, 260, 1), (3400, 700, .5)), (long, (2500 + 120 * k, 300, 1), (5200, 800, .5))) * hill(long, .75, 1.1, .6) * flutter(long, 90, 130, .5)
        put(out, thread, at + .03, .5)
        put(out, cloth(.16, 24), at + .05 + long, .45)
    put(out, cloth(.35, 18), 2.66, .7)
    put(out, inside(sing('D2 1.6 M, F2 1.2 M, D2 2.2 M', 'bass', .5, effort=.2, breathy=.2, vibrato=.1, attack=.2, release=.4)), .2, .20)
    return room(out, .4, .12, 4200)


def adapted():
    """And that is that: a patch, slapped on (0.2 s)."""
    out = silence(.8)
    put(out, both(cloth(.17, 30), swish(.18, 400, 3000, .8) * .5), 0, .34)
    put(out, slap(150, 3000), .2, 1.1)
    put(out, slap(190, 4000), .34, .45)
    put(out, cloth(.25, 22), .24, .4)
    put(out, bowl('D3', .7, .02), .2, .28)
    return room(out, .45, .15, 3000)


def scrounge(i):
    """Something edible is always there."""
    out = put(silence(1.1), scrabble(.85, 8 + i), 0, .9)
    put(out, cloth(.4, 26, 900, 8000), .1 + .1 * i, .4)
    put(out, both(wood(340 + 60 * i, .12), inside(thud(120, 500, .15), .4)), .5, .3)
    put(out, inside(gurgle(.25, 110, 150)), .75, .3)
    return room(out, .3, .1, 3400)


def scrounge_ingredient():
    """The same; and then a cork, and glass (0.35 s)."""
    out = put(silence(1.3), scrabble(.42, 5), 0, .8)
    put(out, cork(400), .35, .85)
    for k, f in enumerate((1560, 2090, 2630)):
        put(out, both(china(f, .8, 7, .5) * .6, glass(f * 1.01, .9, 6) * .5), .4 + .05 * k + .02 * (k > 1), .42 - .1 * k)
    put(out, bubbles(.35, 8, 500, 1300, .03), .5, .3)
    return room(out, .6, .18, 4200)


def gnaw(i):
    """Old leather, or an arm. One bite."""
    out = silence(.42)
    put(out, creak(.12, 34, 62, .8), 0, .5)
    put(out, snap(.55, .2, 4), .02, .5)
    put(out, through(rip(.13 + .015 * i, .6), (520, 160, 1), (1200, 320, .8), floor=.1), .06, .6)
    put(out, inside(crush(.12, 400, 2400, 6), .4, 1200), .05, .4)
    put(out, bubbles(.12, 6, 320, 900, .02), .14, .4)
    return room(out, .25, .08, 2800)


# ------------------------------------------------------------------ key 2: Glutton

def bite(i):
    """They open with a creak, and shut (0.25 s). A short swallow (0.6 s)."""
    out = silence(1.15)
    put(out, creak(.23, 14 + 2 * i, 46, 1.6), 0, .5)
    put(out, draws(.25, 1.5, .85, 260, 760), 0, .34)
    put(out, snap(1.45 + .12 * i, .55, 8), .25, 1.6)
    put(out, inside(crush(.14, 380, 2200, 6), .3, 1300), .262, .4)
    put(out, swallow(.8 + .06 * i, .5), .6, .46)
    return room(hard(out, 1.3), .45, .14, 2600)


def crunch(i):
    """Steel, and it loses (0.2 s)."""
    out = silence(1.0)
    put(out, creak(.18, 18, 50, 1.2), 0, .4)
    put(out, snap(1.1, .5, 6), .2, .6)
    f = (410, 365, 470)[i]
    put(out, both(anvil(f, .5, 11), anvil(f * 2.37, .35, 15) * .6), .2, .6)
    put(out, crush(.34, 700, 6500, 24), .203, 1.2)
    put(out, bent(steel(1250 + 90 * i, .45, 9, .3), line(.45, (0, 4), (.12, 0), (.45, -3))), .215, .22)                 # it bends before it breaks
    for _ in range(7):
        put(out, steel(chance(2600, 5200), chance(.1, .28), 22, .5), .3 + chance() ** 1.3 * .5, chance(.06, .2))
    return room(out, .5, .15, 3800)


def crunch_block(i):
    """Stone, between teeth (0.2 s)."""
    out = silence(1.05)
    put(out, creak(.18, 14, 42, 2), 0, .45)
    put(out, snap(1.9, .5, 7), .2, .9)
    put(out, crack(.4, 260 + 40 * i), .2, .95)
    put(out, crush(.3, 260, 3200, 14), .205, .8)
    put(out, grind(.36, (0, 60), (.36, 22)) * hill(.36, .2, .5, 1.2), .24, .5)
    put(out, stones(.55, 9, 170, 760, .6), .26, .55)
    return room(hard(out, 1.3), .45, .13, 2800)


def finish_the_plate():
    """The ground opens, something comes up out of it like a shark, and shuts (0.3 s). It sinks, with one deep swallow (0.45 to 0.85 s)."""
    out = silence(2.1)
    put(out, stones(.3, 6, 80, 380), 0, .7)
    put(out, grind(.3, (0, 16), (.3, 60)) * hill(.3, .7), 0, .5)
    put(out, opening(noise(.31, 70, 8000), (0, 260), (.3, 5200), steep=2) * np.linspace(.12, 1, int(SR * .31)) ** 1.6, 0, .75)
    put(out, sub(line(.3, (0, 34), (.3, 72)), .3, .05, .02, 1.6), 0, .5)
    put(out, snap(3.6, .8, 11), .3, 1.5)
    put(out, both(boom(47, .9, 5), noise(.5, 60, 700) * dies(.5, 9, .002) * .5), .3, .8)
    put(out, swallow(3.0, .7), .45, 1.15)
    put(out, sea(1.3, 1, 1.5, .1) * line(1.3, (0, .9), (1.3, 0)), .55, .5)
    put(out, stones(.6, 10, 90, 420, .7), .5, .4)
    put(out, inside(growl(.7, (0, 44), (.7, 26), size=3.5, rough=.6)), 1.15, .35)
    return room(hard(out, 1.25), .9, .2, 1900)


def clean_plate(i):
    """Nothing is left on it. It is set down, and the knife and the fork beside it."""
    out = put(silence(1.7), settles(lambda k: china(1130 + 80 * i + 13 * k, .5, 8), .15, .76, .74), 0, .9)
    put(out, steel(2350 + 160 * i, .9, 6, .6), .02, .22)
    put(out, both(steel(1840, .5, 9), steel(2790, .5, 10) * .7), .62, .22)
    put(out, both(steel(2010, .45, 10), wood(520, .1) * .5), .76, .16)
    return room(out, .7, .2, 5200)


def binge(i):
    """Do not look."""
    out = put(silence(.62), chews(3, .13 + .008 * i, (.75, .5, .95, .6)[i]), 0, 1)
    put(out, breath(.12, True, .9), .37, .2)
    put(out, slurp(.12, 560, 1200, 34), .01 + .05 * (i % 2), .22)
    put(out, inside(sing(f'{("D3", "C3", "E3", "B2")[i]} .12 Mx', 'bass', 1, effort=.4, breathy=.2, release=.05)), .16, .3)
    return room(out, .25, .08, 3000)


def belch_(i):
    """Long, low, and there is weather in it."""
    long = (1.25, 1.4)[i]
    out = silence(long + .7)
    put(out, belch(long, (0, 62), (.18, 92 - 6 * i), (.6, 78), (long, 44), size=1.4, wet=.25, windy=.25), 0, 1)
    put(out, belch(long * .9, (0, 122), (.2, 138), (long * .9, 92), size=1.7, wet=0, windy=.2), .03, .32)
    put(out, noise(long, 180, 2600) * hill(long, .3, .7, 1.3) * flutter(long, 9, 6, .45), .02, .34)
    put(out, wind(long + .4, (0, 260), (.4, 620), (long + .4, 240)) * hill(long + .4, .45), .15, .36)
    return room(out, .8, .2, 2400)


def belch_foul(i):
    """Everything that did not agree with it comes along."""
    long = (1.3, 1.15)[i]
    out = silence(long + 1.0)
    put(out, belch(long, (0, 58), (.2, 84), (.55, 60), (.8, 74), (long, 38), size=1.7, wet=1, windy=.25), 0, 1.1)
    put(out, bubbles(long + .3, 44, 120, 620, .07), .05, .75)
    put(out, noise(long, 150, 1900) * hill(long, .3, .7, 1.3) * flutter(long, 13, 7, .7), .02, .5)
    for k in range(9):                                                 # and rattles out over the floor
        put(out, both(bone(chance(620, 1500), .08) * .8, wood(chance(700, 1300), .07) * .3), .55 + .8 * (k / 9) ** .8 + chance(0, .05), .55 - .04 * k)
    put(out, splash(.4, 250, 3000, 9), .5, .25)
    return room(out, .7, .18, 2200)


# ------------------------------------------------------------------ key 3: Gourmet

def read_the_menu():
    """Heavy leather, and then what is on offer (0.5 s)."""
    out = silence(1.7)
    put(out, both(cloth(.3, 14, 200, 2800), inside(thud(96, 520, .25), .5) * .6), 0, .8)
    put(out, through(grind(.42, (0, 16), (.42, 40)), (420, 90, 1), (980, 200, .7), (2100, 400, .3)) * hill(.42, .7), .08, .5)
    put(out, both(inside(thud(82, 600, .3), .4), noise(.12, 300, 3800) * dies(.12, 30, .002) * .5), .5, .8)
    put(out, pages(.62, 9, 15, 600), .5, .85)
    put(out, both(steel(2093, .8, 7, .3), china(1396, .6, 9, .3) * .5), .52, .10)
    put(out, inside(sing('C3 .5 M, E3 .9 M', 'tenor', .4, effort=.25, breathy=.15, attack=.05, release=.2)), .95, .35)
    return room(out, .6, .16, 4200)


def memory():
    """A spoon on a bowl. A sip (0.8 s). Then voices that are not here, under water."""
    out = silence(2.9)
    put(out, both(china(930, 1.0, 5.5, .6), steel(2480, .7, 9, .4) * .3), 0, .75)
    put(out, bubbles(.4, 7, 500, 1200, .03), .3, .22)
    put(out, slurp(.3, 640, 1250, 30), .8, .75)
    put(out, swallow(.7, .3), 1.1, .5)
    far = silence(1.75)
    for who, pitch, at, tune in (('tenor', 'D3', 0, (0, 3, 1, -3)), ('alto', 'A3', .25, (2, 0, 4, 1)), ('tenor', 'F3', .7, (0, 2, -2, 0))):
        put(far, tongue(chance(.8, 1.0), who, pitch, 4.4, .35, tune=tune, effort=.35, breathy=.2), at, .9)
    points = [(t, (430 + 260 * np.sin(4.2 * t), 120, 1), (1150 + 420 * np.sin(6.1 * t + 1), 240, .5)) for t in np.linspace(0, 1.75, 9)]
    put(out, filtered(far, *points, floor=.05) * shape(1.75, .15, .6), 1.12, .55)
    put(out, sea(1.7, 1, .8, .05), 1.1, .22)
    put(out, bubbles(1.5, 16, 220, 720, .05), 1.15, .3)
    put(out, oil(1.6, 300, 6, 4), 1.05, .35)
    return room(out, 1.2, .3, 2400)


def season(what):
    """A pinch is thrown, and then the shaker, three times (0.5, 0.75 and 1 s)."""
    out = silence(1.75)
    grit = {'salt': (3800, 13000), 'pepper': (1100, 5200), 'ice': (3000, 12000), 'chili': (1700, 8000), 'vinegar': (500, 5200)}[what]
    if what == 'vinegar':
        put(out, splash(.3, 500, 6500, 8), 0, .5)
    else:
        put(out, noise(.3, *grit) * hill(.3, .3, .7, 1.4) * (.35 + .65 * np.clip(wander(.3, 150) + .3, 0, 1)), 0, .55)
        put(out, crumbs(.3, 34, grit[0], grit[1], .005, .8), .04, .5)
    for k, at in enumerate((.5, .75, 1.0)):
        if what == 'salt':                                             # dry
            put(out, shaker(grit, .1, .5), at - .078, 1.1)
            put(out, crumbs(.14, 24, 4200, 12000, .003, .5), at, .4)
        elif what == 'pepper':                                         # a mill
            put(out, through(grind(.19, (0, 70), (.19, 110)), (640, 130, 1), (1500, 300, .9), (3300, 700, .5)) * hill(.19, .3, .4, .8), at, .95)
            put(out, crush(.17, 1200, 6500, 12, 1), at, .45)
            put(out, wood(430 + 30 * k, .1), at, .4)
        elif what == 'ice':                                            # it clinks
            for _ in range(5):
                put(out, both(china(chance(2300, 4200), .3, 18, .7), glass(chance(3000, 5600), .3, 15) * .5), at + (0 if _ == 0 else chance(.02, .13)), .7 if _ == 0 else chance(.2, .4))
            put(out, crush(.14, 2000, 8000, 7), at, .3)
        elif what == 'chili':                                          # it crackles
            dip(out, at, .4)
            put(out, shaker(grit, .1, .5), at - .078, 1.2)
            put(out, sizzle(.2, 1.5, 22) * hill(.2, .08, .4, 1.6), at, .85)
        else:                                                          # out of the bottle in gulps
            put(out, both(bubbles(.1, 3, 330 + 60 * k, 620, .05) * 1.0, splash(.24, 600, 7500, 7) * .7), at, .85)
    if what == 'ice':
        put(out, wind(1.0, (0, 1500), (.5, 2600), (1.0, 1800), wide=.2) * hill(1.0, .5), .5, .16)
        for _ in range(9):
            put(out, crack(.08, 1700), .6 + chance(0, .85), chance(.05, .16))
    if what == 'chili':
        put(out, flames(.8, .7, 26) * hill(.8, .3), .6, .22)
    if what == 'vinegar':
        put(out, noise(.8, 4500, 13000) * hill(.8, .2, .6, 1.6) * (.6 + .4 * wander(.8, 60)), .55, .24)                      # and it bites
    return room(out, .4, .12, 6000 if what in ('salt', 'ice') else 3800)


def seasoned_pepper(i):
    """It cannot be held back any longer."""
    note, who = (('E3', 'tenor'), ('B2', 'bass'), ('A3', 'tenor'))[i]
    low = kit.midi(note)
    out = silence(1.15)
    for k, at in enumerate((0, .16)):
        put(out, breath(.15, True, 1.05), at, .3 + .15 * k)
        put(out, sing([(0, .12, low + 2 + 3 * k, 'ha', .6 + .3 * k)], who, effort=.3, breathy=.45, attack=.03, release=.03), at, .4)
    burst = opening(noise(.36, 380, 10500), (0, 9500), (.09, 5200), (.36, 1500), steep=2) * dies(.36, 11, .003)
    put(out, burst, .37, 1.05)
    put(out, noise(.1, 2300, 8500) * hill(.1, .2), .365, .6)
    put(out, sing([(0, .2, low + 5, 'Su', 1.2)], who, effort=.95, scoop=-4, attack=.008, release=.09, breathy=.25), .37, 1.0)
    put(out, inside(thud(120, 900, .16), .3), .37, .5)
    put(out, bubbles(.2, 6, 600, 1800, .02), .5, .15)
    return room(hard(out, 1.3), .5, .16, 3600)


def pairing_steam():
    """Fire and water: they were never friends."""
    out = put(silence(2.0), wound(9, 0, 'D4'), 0, .8)
    hiss = noise(1.2, 1500, 13000) * np.interp(axis(1.2), (0, .012, .2, 1.2), (0, 1, .6, 0)) * (.8 + .25 * wander(1.2, 30))
    put(out, hiss, .6, .75)
    put(out, noise(.5, 200, 1800) * dies(.5, 9, .004), .6, .55)
    put(out, both(inside(thud(88, 700, .3), .4), noise(.05, 700, 9000) * dies(.05, 70, .0006)), .6, .9)
    whistle = noise(.9, 1500, 3600)
    put(out, filtered(whistle, (0, (1900, 60, 1), (3800, 200, .3)), (.25, (2500, 50, 1), (5000, 200, .3)), (.9, (2150, 60, 1), (4300, 200, .3)), floor=.01) * hill(.9, .3), .66, .22)
    for _ in range(4):
        put(out, lid(chance(1300, 1700), .2), .64 + chance(0, .3), .22)
    return room(out, .8, .2, 5000)


def pairing_fumes():
    """It thickens, and it begins to creep."""
    out = put(silence(2.1), wound(6, -1, 'C4'), 0, .65)
    put(out, bubbles(1.2, 40, 140, 620, .07, .8), .6, .85)
    put(out, noise(1.3, 700, 5200) * hill(1.3, .12, .5, 1.5) * (.6 + .5 * wander(1.3, 12)), .6, .45)
    put(out, inside(gurgle(.5, 130, 70, 1.6), .5), .62, .7)
    put(out, draws(1.1, 1.4, .3, 200, 420), .7, .35)
    put(out, both(inside(thud(92, 700, .3), .3), noise(.06, 300, 3000) * dies(.06, 60, .0008), smack(1, 1.6)), .6, 1.0)
    return room(out, .9, .22, 2400)


def pairing_bleed():
    """Like wine, out of a glass."""
    out = put(silence(2.0), wound(7, 0, 'A3'), 0, .8)
    put(out, both(cork(330) * .5, inside(thud(110, 600, .2), .4) * .6), .6, .9)
    put(out, pours(1.05, 380, 760, .5), .62, .95)
    put(out, glass(1244, 1.0, 5, .01), .64, .08)
    put(out, bubbles(.8, 12, 260, 760, .05), .8, .4)
    return room(out, .6, .18, 3200)


def pairing_sleep():
    """A yawn that cannot be stopped."""
    out = put(silence(2.4), wound(5, 0, 'F3'), 0, .7)
    put(out, breath(.55, True, .9), .45, .30)
    put(out, sing('D3 .7 hx, G3 .9 xa, F3 1.1 ao, B2 1.6 uM', 'tenor', .36, effort=.25, breathy=.3, glide=.35, scoop=2, vibrato=.08, attack=.15, release=.4), .6, 1.0)
    for f, at in ((880, .62), (659, .92), (523, 1.25)):
        put(out, music_box(('A4', 'E4', 'C4')[(880, 659, 523).index(f)], 1.0), at, .16)
    return room(out, 1.0, .28, 2400)


def pairing_turn():
    """Up is over there now."""
    out = put(silence(2.0), wound(11, 0, 'G3'), 0, .75)
    t = axis(1.3)
    f = 330 * 2 ** ((np.interp(t, (0, .3, .75, 1.3), (0, 9, -4, -13)) + 1.1 * np.sin(TAU * 5 * t)) / 12)
    pipe = np.sin(TAU * np.cumsum(f) / SR) + .25 * np.sin(TAU * 2 * np.cumsum(f) / SR)
    breathy = wind(1.3, *[(x, float(np.interp(x, t, f))) for x in np.linspace(0, 1.29, 14)], wide=.12)
    put(out, (pipe * .30 + breathy * .7) * hill(1.3, .3, .6, .9), .6, .75)
    put(out, bent(bronze(180, 1.2, 1.6, .7, .3), line(1.2, (0, 0), (.5, 2), (1.2, -5))), .6, .4)
    put(out, swish(.5, 300, 2600, .3), .62, .3)
    return room(out, 1.2, .3, 2600)


def pairing_plain():
    """They go together. Who would have thought."""
    out = put(silence(1.6), wound(7, 0, 'E4'), 0, .6)
    put(out, both(bell('E5', 1.0, 3.2, .6, False), steel(1320, .9, 6, .5) * .4), .6, .75)
    put(out, both(bone(700, .06), inside(thud(130, 700, .16), .4)), .6, .8)
    return room(out, .7, .2, 4200)


def pairing_friend():
    """To your health."""
    out = put(silence(1.8), wound(4, 0, 'G4'), 0, .7)
    for k, (f, at) in enumerate(((1568, .6), (1976, .612), (2349, .73), (1760, .745))):
        put(out, both(glass(f, 1.1, 4), china(f * 1.003, .7, 8, .8) * .4), at, .42 - .06 * k)
    put(out, bubbles(.5, 12, 600, 1500, .025), .66, .35)
    put(out, inside(sing('G2 .5 Mo, C3 1.1 oM', 'bass', .34, effort=.3, attack=.05, release=.2, breathy=.1), .5, 900), .72, .5)
    return room(out, .8, .22, 4600)


def send_it_back():
    """A covered dish is sent across the room."""
    out = silence(1.15)
    put(out, swish(.55, 350, 3600, .5), 0, .55)
    put(out, both(steel(1470, .6, 8, .2), steel(1960, .5, 9, .2) * .6) * (.6 + .4 * np.sin(TAU * 13 * axis(.6))), 0, .20)
    put(out, noise(.4, 2500, 9000) * hill(.4, .4), .05, .16)
    put(out, settles(lambda k: both(china(1010 + 14 * k, .35, 12, .7), steel(1720, .3, 14, .3) * .4), .1, .68, .6), .5, .7)
    put(out, inside(thud(118, 600, .2), .4), .5, .5)
    return room(out, .5, .15, 4600)


def send_it_back_opens():
    """The lid lifts. It has not kept."""
    out = silence(1.8)
    put(out, both(steel(1330, 1.2, 4.5, .7), steel(1994, .9, 6, .3) * .5), 0, .45)
    put(out, whet(.16, 1700, 2600), 0, .3)
    put(out, bubbles(1.1, 36, 130, 680, .065, .8), .08, .85)
    put(out, noise(1.0, 400, 3600) * hill(1.0, .15, .6, 1.5) * (.6 + .5 * wander(1.0, 14)), .06, .4)
    put(out, inside(gurgle(.5, 120, 64, 1.5), .4), .2, .8)
    put(out, sing('C#3 .5 o, C3 1.2 ox, G2 1.2 xM', 'tenor', .36, effort=.35, breathy=.25, vibrato=.5, rate=4, glide=.3, scoop=1.5, attack=.12, release=.3), .3, .75)
    return room(out, .7, .2, 2600)


# ------------------------------------------------------------------ key 4: Chef

def stove_begins():
    """Iron grinds up out of the ground, stamps down on its claws (0.5 s), and catches fire (0.7 s)."""
    out = silence(2.5)
    put(out, grind(.52, (0, 13), (.4, 44), (.52, 20), stone=((170, 40, 1), (410, 70, .9), (930, 130, .7), (2300, 320, .35))) * shape(.52, .03, .12), 0, .5)
    put(out, stones(.42, 9, 90, 420), 0, .4)
    put(out, bronze(82, .5, 2, 1, .2) * np.linspace(.2, 1, int(SR * .5)), 0, .4)
    for k in range(4):                                                 # four claws
        put(out, both(hard(thud(70 + 5 * k, 640, .35), 2), anvil(226 + 31 * k, .5, 9) * .6, noise(.03, 400, 5000) * dies(.03, 120, .0004) * .8), .5 + (0, .035, .06, .105)[k], (1.5, .7, .55, .8)[k])
    put(out, lid(980, .4), .56, .3)
    put(out, lid(1240, .3), .66, .2)
    put(out, both(whoomp(.9, 1.2), noise(.09, 500, 6000) * dies(.09, 38, .001) * 1.1), .7, 1.2)
    put(out, flames(1.6, 1.2) * np.interp(axis(1.6), (0, .1, .8, 1.6), (0, 1, .7, 0)), .75, .55)
    return room(hard(out, 1.2), .9, .2, 2200)


def stove_works(i):
    """Something is always on. Two seconds of it, and it runs into the next two."""
    long = 2.35
    out = pot(long, .85 + .1 * i, 1.1) * 1.0
    out += flames(long, 1.2, 9) * .30
    put(out, sizzle(long, .35, 1), 0, .10)
    at = chance(.05, .4)
    while at < long - .45:                                             # the lid cannot keep still
        for k in range(int(chance(2, 5))):
            put(out, lid(chance(1250, 1420), .16), at + .055 * k * chance(.8, 1.2), chance(.10, .22) * (1 - .15 * k))
        at += chance(.5, 1.1)
    return room(out * shape(long, .3, .4), .4, .12, 3000)[:int(SR * long)] * shape(long, .02, .1)


def stove_ends():
    """It is let go of, and the ground takes it."""
    out = silence(1.9)
    put(out, noise(.9, 1100, 9000) * np.interp(axis(.9), (0, .02, .25, .9), (0, 1, .5, 0)) * (.75 + .3 * wander(.9, 40)), 0, .45)
    put(out, whoomp(.4) * -1, 0, .3)
    put(out, both(anvil(240, .5, 9) * .5, hard(thud(72, 560, .35), 2)), .15, .7)
    put(out, grind(.8, (0, 40), (.8, 9), stone=((150, 40, 1), (360, 70, .9), (820, 130, .6), (2000, 320, .25))) * hill(.8, .3, .6, 1.1), .18, .8)
    put(out, stones(.7, 11, 80, 380, .8), .3, .6)
    put(out, bent(bronze(92, 1.4, 1.4, 1, .1), line(1.4, (0, 0), (1.4, -7))), .2, .4)
    put(out, swallow(1.8, .3), .75, .45)
    return room(out, .9, .2, 1900)


def cooked():
    """A small bell. It is ready (the lid lifts at 0.65 s)."""
    out = put(silence(2.0), both(bell('E6', .9, 3.4, .5, False) * .6, steel(2640, .9, 5.5, .8) * .5), 0, .8)
    put(out, both(bell('E6', .8, 3.6, .5, False) * .6, steel(2640, .7, 6, .8) * .5), .17, .5)
    put(out, both(steel(1390, 1.0, 5, .6), steel(2085, .8, 7, .3) * .5), .65, .5)
    put(out, whet(.14, 1500, 2300), .65, .22)
    put(out, noise(.7, 1600, 9000) * hill(.7, .15, .6, 1.7), .66, .26)
    put(out, sizzle(.8, .9, 6) * hill(.8, .2, .5, 1.3), .67, .35)
    put(out, inside(sing('C3 .6 M, G3 1.4 Ma', 'tenor', .3, effort=.25, breathy=.15, attack=.05, release=.25), .4, 1100), .85, .3)
    return room(out, .7, .2, 5200)


def cooked_for_good():
    """The same bell, far below. A few voices, who have eaten it already."""
    out = silence(4.0)
    put(out, both(bronze(164.8, 3.4, .75, .5, .6), bell('E3', 3.0, .8, .4)), 0, .9)
    put(out, both(steel(1390, 1.2, 4, .6), steel(2085, .9, 6, .3) * .5), .65, .28)
    for note, who, gain in (('E2', 'bass', .9), ('B2', 'bass', .7), ('E3', 'tenor', .6), ('F3', 'tenor', .35)):
        put(out, choir(f'{note} 2.4 oa', who, 1, 3, effort=.3, attack=.5, release=.8, breathy=.12), .6, gain)
    put(out, oil(2.6, 330, 8, 4), .65, .5)
    put(out, noise(.9, 1200, 7000) * hill(.9, .15, .6, 1.7), .66, .14)
    put(out, sub(41.2, 2.6, .4, .9, .6), .5, .30)
    return room(out, 2.0, .34, 2400)


def carve(i):
    """One clean cut (0.2 s)."""
    out = silence(.75)
    put(out, whet(.12, 2300, 3600), 0, .2)
    put(out, bent(swish(.18, 400, 6000, .8), line(.18, (0, -4), (.18, 3))), 0, .34)
    put(out, noise(.07, 900, 8000) * dies(.07, 60, .0005), .2, 1.0)
    put(out, through(noise(.13, 180, 3000) * dies(.13, 30, .002), (420 + 50 * i, 120, 1), (1050, 260, .6)), .2, .85)
    put(out, both(bone(820 + 70 * i, .05) * .5, inside(thud(150, 900, .13), .3) * .7), .203, .6)
    put(out, steel(2900 + 170 * i, .5, 9, .3), .205, .12)
    return room(out, .35, .11, 5000)


def carve_last():
    """The heavy one, through to the board (0.25 s)."""
    out = silence(1.2)
    put(out, bent(swish(.23, 260, 5200, .8), line(.23, (0, -5), (.23, 3))), 0, .4)
    put(out, whet(.15, 1900, 3000), 0, .2)
    put(out, noise(.09, 700, 9000) * dies(.09, 45, .0006), .25, .9)
    put(out, both(wood(196, .28) * 1.1, wood(318, .22) * .7, hard(thud(76, 900, .4), 2.4)), .25, 1.05)
    put(out, crush(.16, 500, 3600, 9), .252, .6)
    put(out, both(steel(1120, .9, 5, .5), steel(1730, .7, 7, .2) * .6), .256, .22)                                          # it stays in the board and sings
    put(out, wood(410, .12), .33, .25)
    return room(hard(out, 1.3), .55, .15, 3400)


def carve_shot(i):
    """It was on its way to you."""
    out = silence(.7)
    put(out, swish(.07, 1500, 9000, .8), 0, .4)
    put(out, both(anvil(1180 + 140 * i, .45, 11), steel(3150 + 240 * i, .6, 8, .9) * .8, bone(1500, .04) * .7), .03, .8)
    for k, at in enumerate((.12, .15)):                                # both halves of it
        put(out, bent(noise(.2, 900, 6000) * hill(.2, .2), line(.2, (0, 2), (.2, -7))), at, .16)
    put(out, wood(900, .06), .42, .16)
    return room(out, .4, .13, 5200)


def flambe(i):
    """A turn of the wrist, and the fat catches (0.15 s)."""
    out = silence(1.5)
    put(out, both(through(anvil(430, .3, 14), (430, 200, 1), (1300, 500, .6)) * .5, swish(.12, 400, 3200, .6) * .4), 0, .3)
    put(out, sizzle(.13, 1.6, 12), 0, .24)
    put(out, both(whoomp(1.0, 1.5 + .2 * i), noise(.06, 200, 3500) * dies(.06, 45, .002) * .9), .15, 1.25)
    put(out, flames(1.0, 1.4, 30) * np.interp(axis(1.0), (0, .06, .5, 1.0), (0, 1, .8, 0)), .17, .9)
    put(out, sizzle(1.0, 1.1, 14) * np.interp(axis(1.0), (0, .1, .5, 1.0), (0, 1, .5, 0)), .18, .32)
    return room(hard(out, 1.25), .7, .16, 2800)


def dish_eaten(i):
    """A taste, a bite, and the rest (0.45, 0.7 and 0.95 s); then somebody is content (1.2 s)."""
    out = silence(2.0)
    put(out, both(china(1180, .5, 11, .5), steel(2230, .4, 12, .4) * .4), 0, .32)
    put(out, breath(.3, True, .95), .12, .18)
    for k, at in enumerate((.45, .7, .95)):
        put(out, snap(.7, .2, 4), at, .42)
        put(out, inside(crush(.1, 500, 3600, 7), .3, 1700), at, .6)
        put(out, bubbles(.1, 6, 300, 950, .02), at + .02, .5)
        put(out, smack(1, 1.05), at + .13, .35)
        put(out, both(steel(1900 + 130 * i, .3, 15, .5), china(1240, .25, 18, .4)), at - .06, .10)
    put(out, swallow(.62, .3), 1.06, .4)
    put(out, breath(.55, False), 1.2, .34)
    put(out, sing([(0, .5, 45 + 3 * i, 'xa', .9), (.5, .25, 41 + 3 * i, 'xM', .6)], 'bass', effort=.22, breathy=.35, scoop=-1.5, attack=.03, release=.25, vibrato=.05), 1.2, .7)
    return room(out, .4, .12, 3200)


def dish_eaten_for_good():
    """One swallow. The bronze does not quite end."""
    out = silence(4.6)
    put(out, swallow(2.2, .5), 0, 1.0)
    put(out, bronze(73.4, 4.1, .55, 1.5, .5), .42, .95)
    put(out, bent(bronze(110, 3.8, .7, 1.7, 0), line(3.8, (0, 0), (3.8, .6))), .47, .4)
    put(out, oil(3.0, 220, 8, 3), .5, .35)
    put(out, inside(growl(1.6, (0, 30), (.6, 42), (1.6, 27), size=2, rough=.3)), 1.4, .3)
    return room(out, 2.4, .36, 1800)


def serve():
    """A flourish (0.2 s)."""
    out = silence(1.5)
    put(out, both(cloth(.18, 20) * .8, swish(.2, 500, 4200, .8) * .5), 0, .5)
    put(out, whet(.16, 1500, 2700), .12, .3)
    for k, (f, g) in enumerate(((1174, .8), (1761, .6), (2350, .4))):
        put(out, steel(f, 1.2, 4.2 + k, .5), .2 + .014 * k, .46 * g)
    put(out, both(china(1396, .5, 10, .5), inside(thud(140, 600, .15), .4) * .5), .2, .35)
    put(out, noise(.5, 2200, 9000) * hill(.5, .2, .6, 1.6), .22, .16)
    return room(out, .7, .2, 5200)


def cocktail_flies():
    """A glass turns over in the air, and is not yet empty."""
    out, long = silence(1.05), .95
    t = axis(long)
    turning = np.abs(np.sin(np.pi * np.cumsum(line(long, (0, 11), (long, 15))) / SR)) ** 1.5
    put(out, noise(long, 500, 5200) * (.25 + .75 * turning) * hill(long, .35, .6, 1), 0, .6)
    put(out, bubbles(long, 26, 420, 1500, .04) * (.4 + .6 * turning), 0, .7)
    put(out, noise(long, 300, 2400) * np.clip(wander(long, 13), 0, 1) * hill(long, .4), 0, .5)
    put(out, rubbed(1180, long, .05, .3) * (.3 + .7 * turning) * (.6 + .4 * np.sin(TAU * 7 * t)), 0, .10)
    return room(out, .35, .12, 4600)


def cocktail_breaks(i):
    """Everyone within five blocks gets some."""
    out = silence(1.5)
    put(out, shards(15, .55 + .08 * i), 0, .8)
    put(out, splash(.95, 280, 7500, 24), .006, .85)
    put(out, inside(thud(104, 700, .22), .3), 0, .6)
    put(out, noise(.9, 900, 6000) * hill(.9, .15, .5, 1.7) * (.6 + .5 * wander(.9, 22)), .15, .30)                          # it runs out over the ground
    put(out, bubbles(.8, 14, 300, 900, .05), .3, .35)
    return room(out, .5, .16, 4600)


def bait():
    """Nobody could walk past this."""
    out = silence(1.9)
    put(out, settles(lambda k: both(china(960 + 11 * k, .4, 11, .7), wood(300, .1) * .3), .1, .7, .6), 0, .75)
    put(out, inside(thud(112, 600, .22), .4), 0, .6)
    put(out, sizzle(1.8, 1.1, 9) * np.interp(axis(1.8), (0, .08, .5, 1.8), (0, 1, .75, 0)), .02, .75)
    put(out, bubbles(1.2, 9, 260, 700, .04), .2, .25)
    return room(out, .4, .12, 5200)


def bait_gone():
    """A bone. And somebody who has understood."""
    out = silence(1.5)
    put(out, settles(lambda k: both(china(1240 + 17 * k, .35, 13, .5), bone(820 + 30 * k, .08)), .11, .7, .62), 0, .8)
    put(out, inside(sing('A3 .16 xo', 'tenor', 1, effort=.5, scoop=-2, release=.05, breathy=.2), .4, 1000), .3, .3)
    put(out, patter(.95, 7, 12), .42, .75)
    return room(out, .5, .14, 3600)


def dark_bolt(i):
    """Something in the night is snapped at you like a wet cloth (0.25 s)."""
    out = silence(1.1)
    put(out, noise(.3, 1200, 8000) * np.interp(axis(.3), (0, .01, .24, .3), (0, .5, 1, 0)) * (.6 + .4 * wander(.3, 50)), 0, .22)
    put(out, bent(wind(1.0, (0, 240), (.25, 620), (1.0, 200), wide=.3), line(1.0, (0, 0), (1.0, -2))) * hill(1.0, .4), 0, .4)
    dip(out, .25, .15, .06)
    put(out, both(rip(.05, 2) * .5, noise(.06, 500, 9000) * dies(.06, 80, .0006)), .25, 1.2)
    put(out, inside(thud(70 - 5 * i, 520, .4), .6), .25, 1.6)
    put(out, sing('A1 .9 xu', 'bass', 1, effort=.5, whisper=.6, breathy=.4, size=.75, attack=.1, release=.3), .2, .4)
    return room(out, 1.0, .28, 2000)


# ------------------------------------------------------------------ the list

def several(make, count):
    return tuple(lambda i=i: make(i) for i in range(count))


SOUNDS = {
    'hunger_state_sated': several(hunger_state_sated, 2), 'hunger_state_hungry': several(hunger_state_hungry, 3), 'hunger_state_ravenous': several(hunger_state_ravenous, 2),
    'hunger_state_starving': (hunger_state_starving,), 'starving_bite': several(starving_bite, 3), 'loses_itself': (loses_itself,), 'taste': several(taste, 3),
    'dirty_blow_0': several(dirty_blow_0, 3), 'dirty_blow_1': several(dirty_blow_1, 3), 'dirty_blow_2': several(dirty_blow_2, 3), 'hungry_look': (hungry_look,),
    'adapt': (adapt,), 'adapted': (adapted,), 'scrounge': several(scrounge, 2), 'scrounge_ingredient': (scrounge_ingredient,), 'gnaw': several(gnaw, 4),
    'bite': several(bite, 4), 'crunch': several(crunch, 3), 'crunch_block': several(crunch_block, 3), 'finish_the_plate': (finish_the_plate,), 'clean_plate': several(clean_plate, 2),
    'binge': several(binge, 4), 'belch': several(belch_, 2), 'belch_foul': several(belch_foul, 2),
    'read_the_menu': (read_the_menu,), 'memory': (memory,), 'season_salt': (lambda: season('salt'),), 'season_pepper': (lambda: season('pepper'),), 'season_ice': (lambda: season('ice'),),
    'season_chili': (lambda: season('chili'),), 'season_vinegar': (lambda: season('vinegar'),), 'seasoned_pepper': several(seasoned_pepper, 3), 'pairing_steam': (pairing_steam,),
    'pairing_fumes': (pairing_fumes,), 'pairing_bleed': (pairing_bleed,), 'pairing_sleep': (pairing_sleep,), 'pairing_turn': (pairing_turn,), 'pairing_plain': (pairing_plain,),
    'pairing_friend': (pairing_friend,), 'send_it_back': (send_it_back,), 'send_it_back_opens': (send_it_back_opens,),
    'stove_begins': (stove_begins,), 'stove_works': several(stove_works, 4), 'stove_ends': (stove_ends,), 'cooked': (cooked,), 'cooked_for_good': (cooked_for_good,),
    'carve': several(carve, 3), 'carve_last': (carve_last,), 'carve_shot': several(carve_shot, 2), 'flambe': several(flambe, 2), 'dish_eaten': several(dish_eaten, 2),
    'dish_eaten_for_good': (dish_eaten_for_good,), 'serve': (serve,), 'cocktail_flies': (cocktail_flies,), 'cocktail_breaks': several(cocktail_breaks, 2), 'bait': (bait,),
    'bait_gone': (bait_gone,), 'dark_bolt': several(dark_bolt, 2),
}

SUBTITLES = {
    'hunger_state_sated': 'A contented belly', 'hunger_state_hungry': 'A stomach growls', 'hunger_state_ravenous': 'Something ravenous growls', 'hunger_state_starving': 'A bottomless hunger',
    'starving_bite': 'Someone bites themselves', 'loses_itself': 'Someone loses themselves', 'taste': 'Someone tastes it',
    'dirty_blow_0': 'A boot finds a knee', 'dirty_blow_1': 'Sand is thrown', 'dirty_blow_2': 'Skulls meet', 'hungry_look': 'Someone looks hungry',
    'adapt': 'Someone sews', 'adapted': 'A patch is slapped on', 'scrounge': 'Someone digs for scraps', 'scrounge_ingredient': 'A cork is pulled', 'gnaw': 'Gnawing',
    'bite': 'Jaws snap shut', 'crunch': 'Teeth break steel', 'crunch_block': 'Teeth break stone', 'finish_the_plate': 'Someone is swallowed', 'clean_plate': 'An empty plate',
    'binge': 'Someone wolfs it down', 'belch': 'A belch', 'belch_foul': 'A foul belch',
    'read_the_menu': 'A menu opens', 'memory': 'A memory is sipped', 'season_salt': 'Salt is shaken', 'season_pepper': 'Pepper is ground', 'season_ice': 'Ice clinks',
    'season_chili': 'Chili crackles', 'season_vinegar': 'Vinegar splashes', 'seasoned_pepper': 'A great sneeze', 'pairing_steam': 'Steam bursts out', 'pairing_fumes': 'Fumes bubble',
    'pairing_bleed': 'Something is poured', 'pairing_sleep': 'A long yawn', 'pairing_turn': 'Everything turns', 'pairing_plain': 'Two flavours meet', 'pairing_friend': 'Glasses clink',
    'send_it_back': 'A covered dish flies', 'send_it_back_opens': 'A dish is uncovered',
    'stove_begins': 'A stove rises', 'stove_works': 'A pot bubbles', 'stove_ends': 'A stove sinks', 'cooked': 'A dish is ready', 'cooked_for_good': 'A dish for good is ready',
    'carve': 'A knife carves', 'carve_last': 'A cleaver falls', 'carve_shot': 'A shot is split', 'flambe': 'Fat catches fire', 'dish_eaten': 'Someone eats well',
    'dish_eaten_for_good': 'Something changes for good', 'serve': 'A dish is served', 'cocktail_flies': 'A glass flies', 'cocktail_breaks': 'A glass breaks', 'bait': 'A steak sizzles',
    'bait_gone': 'The bait is gone', 'dark_bolt': 'The night snaps',
}

# dB below the middle of the mod's sounds, and above it
QUIET = {'hunger_state_sated': 5, 'hunger_state_hungry': 3, 'hunger_state_ravenous': 1, 'starving_bite': 3, 'taste': 4, 'hungry_look': 2, 'adapt': 4, 'adapted': 2, 'scrounge': 3, 'scrounge_ingredient': 2,
         'gnaw': 3, 'binge': 4, 'clean_plate': 3, 'read_the_menu': 3, 'memory': 3, 'season_salt': 3, 'season_pepper': 2, 'season_ice': 3, 'season_chili': 2, 'season_vinegar': 2, 'send_it_back': 3,
         'stove_works': 3, 'cooked': 1, 'carve': 1.5, 'carve_shot': 2, 'dish_eaten': 3, 'serve': 2, 'cocktail_flies': 4, 'bait': 2, 'bait_gone': 2, 'pairing_plain': 1, 'pairing_friend': 1, 'pairing_sleep': 1,
         'belch_foul': .5}
LOUD = {'finish_the_plate': 1.5, 'loses_itself': 1, 'carve_last': 1, 'flambe': .5, 'bite': .5}
FAR = {}                                                                # attenuation_distance; ModSounds.tailDevourerCarries must send them as far

# at which ticks something is heard to happen because it is seen to happen (sound_check.py measures it)
HITS = {
    'hunger_state_ravenous': (7,), 'hunger_state_starving': (8,), 'starving_bite': (5,), 'loses_itself': (6,), 'dirty_blow_0': (3,), 'dirty_blow_1': (3,), 'dirty_blow_2': (2,),
    'hungry_look': (6, 14), 'adapted': (4,), 'scrounge_ingredient': (7,), 'bite': (5, 12), 'crunch': (4,), 'crunch_block': (4,), 'finish_the_plate': (0, 6), 'read_the_menu': (10,), 'memory': (0, 16),
    'season_salt': (10, 15, 20), 'season_pepper': (10, 15, 20), 'season_ice': (10, 15, 20), 'season_chili': (10, 15, 20), 'season_vinegar': (10, 15, 20),
    'pairing_steam': (12,), 'pairing_fumes': (12,), 'pairing_bleed': (12,), 'pairing_plain': (12,), 'pairing_friend': (12,), 'stove_begins': (10, 14), 'cooked': (0, 13), 'carve': (4,), 'carve_last': (5,),
    'flambe': (3,), 'dish_eaten': (9, 14, 19), 'serve': (4,), 'dark_bolt': (5,), 'cocktail_breaks': (0,), 'bait': (0,), 'bait_gone': (0,),
}

RUNS = {'stove_works': 40}                                              # these run on without a seam when they are played again after so many ticks
SOFT_START = set()                                                      # may begin softly

sys.modules.setdefault('sounds', sys.modules[__name__])                 # they take their small things from here
for _more in ('sounds_higher', 'sounds_highest'):                       # their own lists
    if os.path.exists(os.path.join(os.path.dirname(os.path.abspath(__file__)), _more + '.py')):
        _module = __import__(_more)
        for _name in ('SOUNDS', 'SUBTITLES', 'QUIET', 'LOUD', 'FAR', 'HITS', 'RUNS', 'SOFT_START'):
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


def told(name, s):
    spectrum = np.cumsum(np.abs(np.fft.rfft(s)) ** 2)
    f = np.fft.rfftfreq(len(s), 1 / SR)
    begins = np.nonzero(np.abs(s) > .01 * np.max(np.abs(s)))[0][0] / SR * 1000
    print(f'{name:26s} {len(s) / SR:5.2f} s  peak {np.max(np.abs(s)):.2f}  loud {kit.decibels(kit.loudness(s)):6.1f} dB  begins {begins:4.0f} ms  '
          f'10/50/90% of its power below {" ".join(f"{f[np.searchsorted(spectrum, x * spectrum[-1])]:5.0f}" for x in (.1, .5, .9))} Hz')


# ------------------------------------------------------------------ files, events, subtitles

def files_of(name, makers):
    return [name] if len(makers) == 1 else [f'{name}_{i + 1}' for i in range(len(makers))]


def write(path, samples):
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 's16le', '-ar', str(SR), '-ac', '1', '-i', 'pipe:0', '-c:a', 'libvorbis', '-q:a', '3', '-map_metadata', '-1',
                    '-fflags', '+bitexact', path], input=np.asarray(np.clip(samples, -1, 1) * 32767, dtype='<i2').tobytes(), check=True)


def made(names):
    """(file, samples) of every sound asked for."""
    for name in names:
        makers = SOUNDS[name]
        for i, (file, make) in enumerate(zip(files_of(name, makers), makers)):
            kit.seed(zlib.crc32(name.encode()) + i)
            yield file, finish(make(), QUIET.get(name, 0) - LOUD.get(name, 0))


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
    for file, samples in made(wanted):
        write(os.path.join(folder, file + '.ogg'), samples)
        told(file, samples)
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
