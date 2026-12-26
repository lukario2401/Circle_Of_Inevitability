"""The instruments of the Chaos Primogenitor Pathway: wood, roots, leaves, shells, feathers, thread, stone, and the light they are born in. Numpy only.

    from greenwood import *
    out = silence(1.4)
    put(out, roots(.5), 0, .8)                  roots break out of the ground ...
    put(out, leaves(.6, (0, 0), (.2, 1), (.6, 0)), .3, .5)          ... leaves unfold (how many of them: (time, 0 to 1)) ...
    put(out, light(WHOLE, 1.0), .5, .4)         ... and something is born
    out = room(out, .8, .2)

It stands on the instruments of the Tail Devourer (../tail_devourer_sounds/belly.py) and the workbench of the Everlasting Pathway
(../everlasting/sound_kit.py), and hands all of theirs on: 'from greenwood import *' is enough. Everything takes seconds and hertz;
'size' makes a thing larger, so slower and deeper. What is made here:
    wood       timber (it bends and creaks), twig, twigs, log_ (something hollow is knocked), topples (it falls over), tap (a small thud)
    the earth  soil (it trickles), breaks_open, roots, slab (stone is laid on stone), slides (stone over stone)
    leaves     leaves, husk (one heavy leaf), petal, pops (a bud, a mushroom)
    birds      ruffle, wing (one beat), quill (it strikes and trembles), caw, birds
    shells     shell (it cracks), chip (a piece of it), splits (ice), egg (two of them knock), beads (glass falls), tuned_glass
    cloth      drawn (a thread is pulled), taut (it is wound tight), lets_go (it snaps), cloak, veil
    the light  light (a chord of rubbed glass and far voices: UNFINISHED, WHOLE, OLD), stars, hums (someone hums far off), LULLABY, cry (a newborn's)
    fire       eats_light (a flame that breathes in and not out)
    beasts     hoof, gallop, snort, chain
    long ones  runs_on (it joins itself without a seam)
"""
import math
import os
import sys

import numpy as np

sys.path.append(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'tail_devourer_sounds'))

from belly import *  # noqa: E402,F401,F403  (all of the Tail Devourer's instruments, and those of the sound_kit)
from belly import SR, TAU, kit  # noqa: E402

SCALE = (0, 2, 4, 7, 9)                         # everything of this Pathway that has a pitch keeps to D and these steps above it
UNFINISHED, WHOLE, OLD = ('D4', 'A4', 'E5'), ('D4', 'A4', 'D5', 'F#5'), ('D3', 'A3', 'D4', 'F4', 'C5')
LULLABY = 'A4 1 M, F#4 .5 M, G4 .5 M, A4 1 M, F#4 1 M, E4 1 M, D4 1.6 M'


def up(note, semitones):
    """So many semitones above a note, in hertz."""
    return 440 * 2 ** ((kit.midi(note) + semitones - 69) / 12)


def step(i, low='D5'):
    """The i-th tone of the scale above 'low', in hertz."""
    return up(low, 12 * (i // 5) + SCALE[i % 5])


def bent(sound, semitones):
    """The sound_kit's, but what is read slower and so ends in the middle of itself fades out (20 ms) instead of clicking."""
    out = kit.bent(sound, semitones)
    n = min(len(out) // 3, int(SR * .02))
    out[-n:] *= np.linspace(1, 0, n)
    return out


def blow(low=300, high=5200, seconds=.09, speed=38):
    """The hard edge of something large that strikes: what makes a low blow be heard at once, also on small speakers."""
    return noise(seconds, low, high) * dies(seconds, speed, .0004) * 1.6


def tail(sound, seconds):
    """With so much nothing after it."""
    return np.concatenate([sound, silence(seconds)])


# ------------------------------------------------------------------ wood

def timber(seconds, *rate, size=1.0, dry=.4):
    """Wood bends: it sticks and gives. rate: (time, how many times a second), 5 is a ship's beam, 60 a green branch."""
    k = size ** .5
    body = ((165 / k, 24, 1), (395 / k, 46, .85), (760 / k, 90, .6), (1450 / k, 190, .36), (2900 / k ** .5, 620, .08 + .25 * dry))
    out = grind(seconds, *(rate or ((0, 9), (seconds * .6, 32), (seconds, 13))), stone=body)
    return out * (.55 + .5 * np.clip(wander(seconds, 7) + .3, 0, 1)) * hill(seconds, .55, .5, .7)


def twig(freq=None, loud=1.0):
    """One dry twig snaps."""
    f = freq or chance(650, 1700)
    return both(noise(.014, f, 9500) * dies(.014, 290, .0003) * 1.1, wood(f, .07) * .55, bone(f * 1.7, .035) * .35) * loud


def twigs(seconds, count, low=600, high=2300, ends=.8):
    """Many of them, here and there. ends < 1: they thin out."""
    out = silence(seconds + .08)
    for i in range(count):
        put(out, twig(low * (high / low) ** chance()), chance() ** (1 / ends) * seconds, chance(.12, .8) ** 1.3)
    return out


def log_(freq=150, seconds=.4, dry=1.0):
    """Something hollow and wooden is knocked."""
    t = axis(seconds)
    out = sum(g * np.sin(TAU * freq * r * t + chance(0, 1)) * np.exp(-t * d) for r, g, d in ((1, 1, 13), (1.58, .5, 20), (2.31, .55, 27), (3.62, .3, 42), (5.4, .16, 70)))
    return (out + noise(seconds, freq * 2, 3800) * np.exp(-t * 130) * .7 * dry) * np.minimum(1, t / .0009) * smooth((seconds - t) / .04) * .7


def topples(count=4, freq=420, gap=.13):
    """Something small of wood falls over, and lies."""
    return settles(lambda i: both(wood(freq * chance(.9, 1.15), .12), log_(freq * .45, .16) * .5), gap, .66, .62, .025)


def tap(low=130, dull=700, seconds=.15):
    """A small thud that is over at once: a hand, a foot, a seed."""
    return thud(low, dull, seconds) * dies(seconds, 20, .0005) * 1.25


# ------------------------------------------------------------------ the earth

def soil(seconds, *much, coarse=1.0):
    """Earth runs and trickles. much: (time, 0 to 1)."""
    curve = line(seconds, *(much or ((0, 1), (seconds, 0))))
    out = noise(seconds, 160, 1900 / coarse ** .5) * np.clip(wander(seconds, 32) + .25, 0, 1) * curve * .7
    grains = crumbs(seconds, int(170 * seconds) + 4, 260 / coarse, 3600 / coarse ** .3, .010 * coarse ** .4)
    return out + grains * curve * .75


def breaks_open(size=1.0):
    """The ground bursts, and something comes up."""
    k = size ** .5
    out = silence(.55 * k + .2)
    put(out, hard(thud(82 / k, 620, .4 * k), 2), 0, .9)
    put(out, crack(.28 * k, 330 / k), 0, .55)
    put(out, noise(.12 * k, 200, 3200 / k ** .3) * dies(.12 * k, 26 / k, .001), 0, .8)
    return put(out, soil(.5 * k, (0, 1), (.5 * k, 0), coarse=size), .02, .8)


def roots(seconds, size=1.0, first=10, last=44):
    """They push through earth: it cracks, they creak, everything trickles."""
    out = timber(seconds, (0, first), (seconds * .8, last), (seconds, last * .6), size=size) * .75
    out += soil(seconds, (0, .5), (seconds * .5, 1), (seconds, .2), coarse=size) * .75
    for _ in range(int(7 * seconds) + 2):
        at = chance(0, max(.01, seconds - .1))
        put(out, both(twig(chance(300, 900) / size ** .4), inside(thud(chance(80, 130) / size ** .4, 460, .16)) * .7), at, chance(.25, .75))
    return out


def slab(size=1.0, ring=.4):
    """A slab of stone is laid on another."""
    k = size ** .5
    out = silence(.7 * k + .1)
    put(out, hard(thud(74 / k, 560, .5 * k), 2.1), 0, 1)
    put(out, both(noise(.05, 320 / k, 5200) * dies(.05, 80, .0005), bone(300 / k, .13) * .8, bone(510 / k, .1) * .5), 0, .85)
    put(out, through(noise(.4 * k, 150, 2600) * dies(.4 * k, 13 / k, .002), (260 / k, 24, 1), (610 / k, 50, .7), (1330 / k, 120, .4)), .002, ring)
    return put(out, crumbs(.45 * k, int(24 * k), 380, 3800, .012, .55), .03, .5)


def slides(seconds, *rate, size=1.0):
    """Stone over stone."""
    k = size ** .5
    drag = grind(seconds, *(rate or ((0, 18), (seconds * .5, 46), (seconds, 14))), stone=((150 / k, 42, 1), (370 / k, 80, .85), (860 / k, 170, .55), (2000 / k ** .5, 460, .24)))
    hiss = noise(seconds, 500, 4200) * np.clip(wander(seconds, 26) + .35, 0, 1) * .16
    return (drag + hiss) * shape(seconds, min(.08, seconds * .2), seconds * .3)


# ------------------------------------------------------------------ leaves

def leaves(seconds, *gust, dry=.5, dense=1.0, low=1000, high=8200):
    """A great many of them move: every one ticks and brushes, a soft hiss lies under it. gust: (time, 0 to 1). dry 0: spring, 1: November."""
    n = int(SR * seconds)
    curve = line(seconds, *(gust or ((0, 0), (seconds * .4, 1), (seconds, 0)))) * (.62 + .45 * np.clip(wander(seconds, 8) + .3, 0, 1))
    out = noise(seconds, low * .55, high * .8) * (.45 + .5 * np.clip(wander(seconds, 19) + .3, 0, 1)) * curve ** 1.3 * (.42 - .22 * dry)
    for many, a, b, long, gain in ((95, low * .6, low * 2.4, .018, .55), (170, low * 1.2, low * 4, .010, .6), (260, low * 2.5, high, .005, .32 + .4 * dry), (14 + 30 * dry, low, high * .7, .004, .9)):
        for _ in range(3):                                             # three kinds of leaf for each size
            hits = np.zeros(n)
            at = (kit._rng.random(int(many * seconds * dense / 3) + 1) * (n - 1)).astype(int)
            np.add.at(hits, at, kit._rng.exponential(.3, len(at)) * kit._rng.choice((-1, 1), len(at)) * curve[at] ** 1.2)
            c = a * (b / a) ** chance()
            grain = noise(long * 4, c * .7, c * 1.9) * hill(long * 4, .16, .7, 2.2)
            whole = kit._fast(n + len(grain))
            out += np.fft.irfft(np.fft.rfft(hits, whole) * np.fft.rfft(grain, whole), whole)[:n] * gain
    return out * smooth((seconds - axis(seconds)) / .03)[:n]


def husk(size=1.0):
    """One heavy leaf folds back."""
    k = size ** .5
    long = .22 * k
    out = opening(noise(long, 130 / k, 5200), (0, 500 / k), (long * .3, 3000 / k ** .5), (long, 420 / k), steep=2) * hill(long, .3, .8, 1.4)
    out = put(tail(out, .05), through(cloth(long, 30, 300, 6000), (620 / k, 180, 1), (1700 / k, 420, .6)), 0, .5)
    return put(out, twig(chance(500, 900) / k), long * .25, .22)


def petal():
    """A flower opens: next to nothing."""
    return both(noise(.05, 700, 5200) * hill(.05, .2, .6, 1.6) * .6, np.sin(TAU * np.cumsum(line(.045, (0, chance(330, 460)), (.045, chance(800, 1100)))) / SR) * dies(.045, 70, .001) * .6)


def pops(seconds, count, low=280, high=760, ends=1.0):
    """Buds and mushrooms, one after another."""
    out = silence(seconds + .1)
    for i in range(count):
        f, d = low * (high / low) ** chance(), chance(.03, .055)
        one = np.sin(TAU * np.cumsum(f * (1 + 1.1 * axis(d) / d)) / SR) * dies(d, 62, .0012) + noise(d, f * 2, 5200) * dies(d, 130, .0006) * .5
        put(out, one, (i + chance(0, .8)) / count * seconds if ends == 1 else chance() ** (1 / ends) * seconds, chance(.35, 1))
    return out


# ------------------------------------------------------------------ birds, and what has wings

def ruffle(seconds, size=1.0, busy=15):
    """Feathers slide over each other: soft, and every barb of them ticks."""
    k = size ** .4
    barbs = np.exp(-(np.cumsum(np.maximum(20, 78 / k * (1 + .6 * wander(seconds, 12)))) / SR % 1) * 4)
    air = noise(seconds, 480 / k, 7600) * (.35 + .65 * barbs) * np.clip(wander(seconds, busy) + .35, 0, 1.2)
    return filtered(air, (0, (900 / k, 420, 1), (2900 / k, 1100, .5)), (seconds, (1500 / k, 500, 1), (3700 / k, 1300, .5)), floor=.10) * shape(seconds, seconds * .15, seconds * .35)


def wing(size=1.0, seconds=.7, twiggy=.0):
    """One beat of a wing: it cups the air, the air gives, the feathers close again."""
    k = size ** .5
    t = axis(seconds) / seconds
    air = opening(noise(seconds, 48 / k, 6000), (0, 260 / k), (seconds * .26, 2300 / k ** .7), (seconds * .5, 820 / k), (seconds, 230 / k), steep=2)
    out = air * np.interp(t, (0, .1, .27, .5, 1), (0, .25, 1, .4, 0)) ** 1.2 * flutter(seconds, 30 / k, 13 / k, .3, .4)
    put(out, inside(thud(76 / k, 330, .3), .8), seconds * .22, .5)
    put(out, ruffle(seconds * .75, size), seconds * .22, .30)
    if twiggy:
        put(out, twigs(seconds * .6, int(9 * twiggy) + 1, 700, 2400), seconds * .2, .3 * twiggy)
    return out


def quill(freq=190, seconds=.45):
    """It strikes wood and stands there, trembling."""
    t = axis(seconds)
    beat = (.5 + .5 * np.sin(TAU * np.cumsum(line(seconds, (0, 31), (seconds, 22))) / SR)) ** 2
    hum = (np.sin(TAU * freq * t) + .6 * np.sin(TAU * freq * 2.02 * t) + .4 * np.sin(TAU * freq * 3.1 * t) + .7 * noise(seconds, 300, 2600)) * beat * np.exp(-t * 9)
    return both(wood(freq * 3.4, .1), noise(.02, 900, 8000) * dies(.02, 200, .0004) * .8, inside(thud(freq * .7, 700, .15)) * .6, hum * .32)


def caw(size=1.0, long=.34, pitch=520):
    """A raven, once."""
    f = line(long, (0, pitch * .82), (long * .2, pitch), (long * .7, pitch * .93), (long, pitch * .7)) / size ** .5 * (1 + .07 * wander(long, 95))
    folds, _ = kit.throat(f, .95, 9000, 1.4, .55)
    rough = (folds + .6 * kit.throat(f * .5, .9, 6000, 1.6, .7)[0]) * flutter(long, 62, 48, .5, .5) + noise(long, 700, 6500) * 1.1
    out = filtered(rough, (0, (900, 160, .8), (1650, 260, 1), (3100, 500, .5)), (long * .3, (1250, 190, 1), (2050, 300, .9), (3400, 600, .4)), (long, (820, 160, 1), (1500, 260, .6), (2800, 500, .3)), floor=.03)
    return out * np.interp(axis(long) / long, (0, .06, .6, 1), (0, 1, .8, 0))


def birds(seconds, count, high=2700, far=.5):
    """Small ones, in the morning, some way off."""
    out = silence(seconds + .4)
    for _ in range(count):
        at, f, notes = chance(0, seconds * .85), high * chance(.75, 1.3), int(chance(2, 5))
        for k in range(notes):
            d = chance(.05, .10)
            way = f * (1 + .22 * chance(-1, 1) * np.linspace(-1, 1, int(SR * d)) + .05 * np.sin(TAU * chance(28, 45) * axis(d)))
            put(out, np.sin(TAU * np.cumsum(way) / SR) * hill(d, .3, 1, 1.3) + noise(d, f * .8, f * 1.6) * hill(d, .3) * .12, at + k * chance(.08, .13), chance(.3, .8))
    return room(out, .9, .3 + .5 * far, 5200)[:len(out)] * .16


# ------------------------------------------------------------------ shells, glass

def splits(seconds=.4, low=900):
    """Something thin splits, ice or air: one hard tick, and the small ones that run on from it. (crack, for stone, has a low tone in it.)"""
    out = put(silence(seconds), noise(.03, low, 9000) * dies(.03, 130, .0004), 0, 1)
    put(out, chip(low * 1.6, .05), 0, .5)
    at = .015
    while at < seconds - .04:
        put(out, noise(.014, low * chance(1.2, 2.4), 10000) * dies(.014, 300, .0004), at, chance(.12, .5) * (1 - at / seconds))
        at += chance(.010, .05)
    return out


def chip(freq=2400, seconds=.07):
    """A piece of eggshell: thin, dull, over at once."""
    t = axis(seconds)
    out = sum(g * np.sin(TAU * freq * r * t + chance(0, 6)) * np.exp(-t * d) for r, g, d in ((1, 1, 70), (1.43, .7, 90), (2.17, .5, 130), (3.3, .3, 190)) if freq * r < 14000)
    return (out * .5 + noise(seconds, freq * .8, min(12000, freq * 4)) * np.exp(-t * 260)) * np.minimum(1, t / .0005) * smooth((seconds - t) / .01)


def shell(seconds=.4, count=16, size=1.0):
    """A shell cracks: dry, thin, a hollow under it. Its pieces patter. size 1: a goose's; 20: a house."""
    k = size ** .35
    out = silence(seconds + .25)
    put(out, both(bone(1500 / k, .07), noise(.02, 1300 / k, 9500) * dies(.02, 200, .0004) * .9, log_(430 / k, .12 * k) * .55), 0, 1)
    for i in range(count):
        f = chance(1500, 4300) / k ** .8
        put(out, chip(f, .06 * k), .012 + chance() ** 1.5 * seconds, chance(.12, .55))
    return out


def egg(freq=620):
    """Two of them knock against each other, softly."""
    return both(china(freq * 1.9, .16, 30, .3) * .45, log_(freq * .5, .2, .3) * .8, bone(freq, .06) * .4)


def beads(seconds, count, low=1300, high=3900, ends=.8, speed=11):
    """Beads of glass fall and jump."""
    out = silence(seconds + .5)
    for _ in range(count):
        at, f, loud, gap = chance() ** (1 / ends) * seconds * .8, low * (high / low) ** chance(), chance(.3, 1), chance(.07, .13)
        while gap > .02 and at < seconds:
            put(out, both(glass(f, .3, speed, .0008), bone(f * .8, .025) * .3), at, loud * .6)
            at, gap, loud = at + gap, gap * .68, loud * .55
    return out


def tuned_glass(seconds, first, last, loose=.0):
    """A glass is tuned up, or down: a wet finger, and what it carries slides."""
    t = axis(seconds)
    out = 0
    for r, g in ((1, 1), (1.5, .5), (2.02, .35)):
        f = first * (last / first) ** smooth(t / seconds) * r * (1 + .003 * wander(seconds, 9) + loose * wander(seconds, 5))
        out = out + g * np.sin(TAU * np.cumsum(f) / SR) * (.75 + .25 * np.sin(TAU * chance(3, 6) * t + chance(0, 6)))
    rub = noise(seconds, 900, 5200) * (.5 + .5 * np.clip(wander(seconds, 40), 0, 1)) * .16
    return (out * .4 + rub) * shape(seconds, seconds * .3, seconds * .25)


# ------------------------------------------------------------------ thread and cloth

def drawn(seconds, first=1500, last=2700):
    """A thread is pulled through linen."""
    out = filtered(noise(seconds, 800, 10000), (0, (first, 260, 1), (first * 2.2, 700, .45)), (seconds, (last, 300, 1), (last * 2.1, 800, .45)), floor=.05)
    return out * hill(seconds, .72, 1.1, .7) * flutter(seconds, 85, 130, .45)


def taut(seconds, first='D3', last='D4', torn=.35):
    """A string is wound tighter and tighter."""
    a, b = kit.hz(first), kit.hz(last)
    f = a * (b / a) ** smooth(axis(seconds) / seconds) * (1 + .012 * wander(seconds, 28))
    folds, _ = kit.throat(f, .55, 6500, 1.9, .9)
    squeak = through(noise(seconds, 700, 7000) * flutter(seconds, 34, 70, .8, .4), (b * 2.6, 180, 1), (b * 5.4, 420, .6), floor=.06)
    return (through(folds, (210, 60, .8), (430, 110, 1), (1150, 420, .5), floor=.1) * .8 + squeak * torn) * hill(seconds, .85, .8, .5)


def lets_go(note='D4', long=.5):
    """And it snaps."""
    out = put(silence(long), noise(.014, 1100, 10000) * dies(.014, 260, .0003), 0, 1)
    return put(out, bent(pluck(note, long, .8, body=((180, 60, 1), (520, 160, .8), (1300, 500, .5)), decay=2.2), line(long, (0, 3), (.08, 0), (long, -5))), 0, 1.5)


def cloak(seconds, turns=2.5, low=140):
    """A heavy coat is thrown about: it beats against the air."""
    beat = np.abs(np.sin(np.pi * np.cumsum(line(seconds, (0, turns / seconds * 1.35), (seconds, turns / seconds * .65))) / SR)) ** 1.4
    out = opening(noise(seconds, low, 5200), (0, 900), (seconds * .3, 2600), (seconds, 700), steep=2) * (.18 + .82 * beat)
    return (out + cloth(seconds, 22, 300, 5200) * .5) * hill(seconds, .3, .5, 1.1)


def veil(seconds, off=True):
    """Thin cloth is pulled off quickly, or thrown over."""
    a, b = (900, 5200) if off else (5200, 700)
    return filtered(noise(seconds, 400, 11000), (0, (a, a * .4, 1), (a * 2.1, a * .7, .4)), (seconds, (b, b * .4, 1), (min(11000, b * 2.1), b * .7, .4)), floor=.05) * hill(seconds, .65 if off else .3, 1.3, 1.1) * flutter(seconds, 24, 38, .3, .5)


# ------------------------------------------------------------------ the light

def light(notes, seconds, attack=.15, voices=.5, spread=.03, release=None):
    """Something is born, and this is what the light sounds like: glass that is rubbed, and voices so far away that they are hardly any."""
    out = silence(seconds)
    for i, note in enumerate(notes):
        long = seconds - i * spread
        f = kit.hz(note)
        two = [rubbed(f * off, long, attack, release or long * .6) * (.62 + .38 * np.sin(TAU * chance(.7, 1.9) * axis(long) + chance(0, TAU))) for off in (chance(.996, .999), chance(1.001, 1.004))]
        put(out, two[0] + two[1], i * spread, .42 / (1 + .12 * i))
        put(out, rubbed(f * 2, long, attack * 1.6, long * .5), i * spread, .13)
        put(out, glass(note, min(long, 1.6), 2.6, .004), i * spread, .30 / (1 + .3 * i))
        put(out, noise(long, kit.hz(note) * 1.8, kit.hz(note) * 5) * shape(long, attack, long * .7), i * spread, .035)
    if voices:
        for i, note in enumerate(notes[:3]):
            who = 'alto' if kit.midi(note) >= 60 else 'tenor'
            put(out, choir([(0, seconds * .7, kit.midi(note), 'Ma', 1)], who, 1, 3, seconds=seconds, attack=max(.08, attack), release=seconds * .3, effort=.2, breathy=.3, teeth=0), 0, voices * .9 / (1 + i * .3))
    return out * .55


def stars(seconds, count, low='D6', steps_=10, speed=6.0, ends=.7):
    """Very small bells, very far up."""
    out = silence(seconds + .8)
    for i in range(count):
        f = step(int(chance(0, steps_)), low)
        put(out, both(glass(f, .8, speed, .002), glass(f * 1.006, .7, speed * 1.2, .002) * .6), (0 if i == 0 else chance() ** (1 / ends)) * seconds, chance(.12, .55))
    return out


def hums(score=LULLABY, beat=.5, who='alto', far=.6, **more):
    """Someone hums, somewhere behind a wall."""
    settings = dict(effort=.15, breathy=.28, vibrato=.18, attack=.12, release=.3, glide=.14, scoop=.6)
    settings.update(more)
    out = sing(score, who, beat, **settings)
    under = sing(score, who, beat, **{**settings, 'effort': .45, 'tune': settings.get('tune', 0) - 12, 'breathy': .4})          # an octave under it, or it is only a tone
    out = both(out * .8, under * .55)
    return room(tone(out, (120, 0), (900, 0), (2400, -10 * far), (6000, -26 * far)), 1.6, .3 + .5 * far, 2200) * .4


def cry(long=.75, pitch=74, size=1.32, sobs=1):
    """A child cries for the first time: it draws breath, and then all of it at once."""
    out = silence(.22 + sobs * (long + .16) + .2)
    put(out, breath(.2, True, 1.5), 0, .16)
    at = .2
    for i in range(sobs):
        d = long * (1 - .12 * i)
        notes = [(0, d * .16, pitch - 4, 'we', .7), (d * .16, d * .34, pitch + 1.5 - i * .5, 'ea', 1.1), (d * .5, d * .32, pitch, 'a', 1.0), (d * .82, d * .18, pitch - 5, 'ax', .55)]
        one = sing(notes, 'soprano', effort=.62, breathy=.13, vibrato=.35, rate=7.5, waver=.16, glide=.10, scoop=3, attack=.035, release=.10, size=size)
        shaken = one * (1 - .22 * np.clip(wander(len(one) / SR + .01, 46), 0, 1)[:len(one)])
        put(out, tone(shaken, (200, -6), (600, 0), (2500, 0), (4500, -7), (9000, -14)), at, .9 - .15 * i)
        at += d + .06
        if i < sobs - 1:
            put(out, breath(.13, True, 1.6), at - .02, .2)
            at += .1
    return out


# ------------------------------------------------------------------ fire

def eats_light(seconds=.9, size=1.0):
    """Black fire: it breathes in and not out."""
    k = size ** .4
    air = opening(noise(seconds, 60 / k, 6500), (0, 240), (seconds * .8, 1900 / k), (seconds, 2600 / k), steep=2)
    out = air * flutter(seconds, 11, 30, .55, .5) * (np.linspace(0, 1, len(air)) ** 1.3) * smooth((seconds - axis(seconds)) / .03)
    return out + noise(seconds, 40, 210 / k) * hill(seconds, .85, 1.2, .6) * .8


# ------------------------------------------------------------------ what draws a carriage

def hoof(loud=1.0, ground=1.0):
    """An iron shoe on hard earth."""
    f = chance(300, 420)
    out = both(wood(f, .09) * .8, hard(thud(chance(92, 118), 700, .16), 1.8) * .8, anvil(f * 5.2, .1, 45) * .10)
    return put(tail(out, .08), crumbs(.12, 6, 600, 4200, .008, .5), .012, .4 * ground) * loud


def gallop(seconds, first=2.4, last=2.4, away=0.0):
    """Four beats and a breath, 'first' to 'last' times a second. away: 1, it goes until nothing is left; -1: it comes."""
    out, at = silence(seconds + .25), 0.0
    while at < seconds:
        x = at / seconds
        long = 1 / (first + (last - first) * x)
        loud = 1 - .9 * x if away > 0 else .15 + .85 * x if away < 0 else 1
        for part, g in ((0, .8), (.17, .7), (.36, 1), (.5, .85)):
            if at + part * long < seconds:
                put(out, hoof(), at + part * long + chance(-.006, .006) * (at > 0), g * loud)
        at += long
    return out


def snort(seconds=.32, size=1.6):
    """Through the nose of something large."""
    air = noise(seconds, 160, 5200) * flutter(seconds, 34, 22, .75, .4)
    k = size ** .4
    return through(air, (420 / k, 120, 1), (1150 / k, 260, .7), (2700 / k, 600, .25), floor=.05) * hill(seconds, .18, .5, 1.3)


def chain(seconds, count, low=900, high=2600):
    """Links of iron knock against each other."""
    out = silence(seconds + .15)
    for i in range(count):
        put(out, both(anvil(low * (high / low) ** chance(), .14, 26), bone(chance(700, 1400), .03) * .4), (i + chance(0, .9)) / count * seconds, chance(.2, .8))
    return out


# ------------------------------------------------------------------ long ones

def runs_on(sound, over=.35, even_=.75):
    """What is played again and again: it comes and goes in 'over' seconds, so that one and the next are together as loud as one alone.
    Its length must be the time between two of them, plus 'over'. even_: how much of its own coming and going is taken out of it."""
    n, hop = int(SR * over), SR // 50
    power = np.array([np.mean(sound[a:a + hop] ** 2) for a in range(0, len(sound) - hop // 2, hop)])
    slow = np.convolve(np.pad(power, 10, mode='reflect'), np.hanning(21) / np.hanning(21).sum(), 'valid')
    slow = np.maximum(slow, .02 * np.median(slow))
    sound = sound * np.interp(np.arange(len(sound)), np.arange(len(slow)) * hop + hop / 2, (np.median(slow) / slow) ** (.5 * even_))
    sound[:n] *= np.sqrt(np.linspace(0, 1, n))
    sound[-n:] *= np.sqrt(np.linspace(1, 0, n))
    return sound
