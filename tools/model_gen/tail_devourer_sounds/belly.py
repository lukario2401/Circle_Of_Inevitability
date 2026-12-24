"""The instruments of the Tail Devourer Pathway: stomachs, throats, teeth, a kitchen, the sea under the floor, and bronze. Numpy only.

    from belly import *
    out = silence(1.2)
    put(out, creak(.25, 14, 40), 0, .6)         a jaw that opens ...
    put(out, snap(1.4), .25)                    ... and shuts; 1.4: how large it is (1 a big dog's, 4 a whale's)
    put(out, swallow(1.4), .6)                  and it goes down
    out = room(out, .6, .18)

It stands on the workbench of the Everlasting Pathway (../everlasting/sound_kit.py: voices, bells, wood, noise, filters, rooms, seed),
and hands all of that on: 'from belly import *' is enough. Everything takes seconds and hertz; 'size' makes a thing larger, so slower
and deeper. What is made here:
    the body     growl (and gurgle, one bubble of it), swallow, slurp, smack, lick, belch, chews, inside (heard through a chest), hollow (heard down a throat), draws (air
                 pulled into a mouth), many_mouths
    teeth        bone, snap, creak, crush (something hard gives), teeth_grate
    the kitchen  steel (a fork, a knife), whet (a blade drawn along another), china, settles (it is set down and wobbles to rest), sizzle,
                 flames, whoomp, pot (it boils), lid, pours, splash, shards, shaker
    cloth, dirt  cloth, rip, scrabble
    the deep     sea, stones, bronze (a gong as old as the mask), oil (every colour at once)
    tools        filtered (resonances that move), led (loudness through points), both (added, however long each is), dip (a held breath
                 before a blow), hush (nothing at all between two times), tilt
"""
import math
import os
import sys

import numpy as np

sys.path.append(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'everlasting'))

import sound_kit as kit  # noqa: E402
from sound_kit import (SR, TAU, anvil, axis, back, bell, bent, boom, bowl, brass, breath, bubbles, chance, choir, crack, crease, crumbs, cymbal, dies, drop, even,  # noqa: E402,F401
                       glass, grind, hard, heartbeat, hill, line, lips, moving, music_box, noise, opening, pages, pick, pluck, put, room, rubbed, rung, rustle, shape,
                       silence, sing, skin, smooth, strings, sub, swish, tear, through, thud, tone, tongue, wander, whispers, wind, wood)

BINS = kit._BINS


# ------------------------------------------------------------------ tools

def led(sound, *points):
    """Its loudness goes through (time, value)."""
    return sound * np.interp(np.arange(len(sound)) / SR, [p[0] for p in points], [p[1] for p in points])


def both(*sounds):
    """All of them at once, however long each is."""
    out = np.zeros(max(len(s) for s in sounds))
    for s in sounds:
        out[:len(s)] += s
    return out


def hush(out, start, end=None):
    """Nothing at all between these times (6 ms to shut, 6 to open). After room(), or its echo fills the silence."""
    a, b, n = int(SR * start), int(SR * end) if end else len(out), int(SR * .006)
    out[a - n:a] *= np.linspace(1, 0, n)
    out[a:b] = 0
    if end:
        out[b:b + n] *= np.linspace(0, 1, n)
    return out


def dip(out, at, to=.22, long=.07):
    """Everything that is in it so far holds its breath just before 'at', so that what comes then is heard to come. Call it between the two."""
    a, b = max(0, int(SR * (at - long))), min(len(out), int(SR * at))
    out[a:b] *= 1 - (1 - to) * smooth(np.linspace(0, 1.6, b - a))
    c = min(len(out), b + int(SR * .12))
    out[b:c] *= np.linspace(to, 1, c - b)
    return out


def tilt(sound, db):
    """Brighter (or, below 0, duller) by so many dB for every octave above and below 700 Hz."""
    return tone(sound, (44, -4 * db), (700, 0), (11200, 4 * db), (20000, 4 * db))


def filtered(sound, *rows, floor=.03):
    """Heard through a cavity that moves: rows of (time, (frequency, width, gain), ...), as many resonances in each."""
    times_ = [r[0] for r in rows]
    peaks = np.array([r[1:] for r in rows], float)                     # time, resonance, (frequency, width, gain)

    def gains(times):
        out = floor
        for j in range(peaks.shape[1]):
            c, w, g = (np.interp(times, times_, peaks[:, j, k])[:, None] for k in range(3))
            out = out + (-1) ** j * g / (1 + 1j * (BINS[None] - c) / w)
        return out.astype(np.complex64)
    return even(moving(sound, gains))


def inside(sound, much=1.0, top=520):
    """Heard through a chest."""
    return tone(sound, (100, 3), (top, 0), (top * 2.2, -14 * much), (top * 6, -30 * much))


def hollow(sound, size=1.0, wet=.6):
    """Heard down a throat: a long soft pipe whose end is shut. size 3: one could stand in it."""
    pipe = through(sound, (150 / size, 34, 1), (450 / size, 60, .8), (770 / size, 90, .55), (1120 / size, 140, .3), floor=.02)
    return sound * (1 - wet) + pipe * wet * np.max(np.abs(sound))


def flutter(seconds, first, last, depth=.7, loose=.3):
    """Loose skin that beats 'first' to 'last' times a second, never quite evenly: a loudness for every sample."""
    speed = line(seconds, (0, first), (seconds, last)) * (1 + loose * wander(seconds, 11))
    return 1 - depth + depth * np.abs(np.sin(math.pi * np.cumsum(speed) / SR)) ** 1.6


# ------------------------------------------------------------------ the body

def gurgle(seconds, first, last, size=1.0, wet=.5):
    """One bubble of air squeezes through a bend: it starts, it slides, it is let go."""
    k = size ** .55
    top = max(first, last) * chance(1.15, 1.7)
    f = line(seconds, (0, first), (seconds * chance(.35, .6), top), (seconds, last)) * (1 + .06 * wander(seconds, 14) + .10 * wander(seconds, 70)) / k
    folds, _ = kit.throat(f, chance(.35, .75), 3800, 2.3, 1.1)
    open_ = chance(.8, 1.3)
    out = filtered(folds + noise(seconds, 120, 2400) * .5 * wet, (0, (230 * open_ / k, 60, 1), (620 * open_ / k, 110, .5), (1500 / k, 300, .12)),
                   (seconds * .5, (420 * open_ / k, 80, 1), (980 * open_ / k, 170, .6), (1900 / k, 400, .16)), (seconds, (200 / k, 60, 1), (540 / k, 110, .4), (1300 / k, 300, .08)), floor=.012)
    return out * hill(seconds, chance(.25, .6), .5, .8)


def growl(seconds, *pitch, size=1.0, rough=.5, wet=.6, beat=(13, 19)):
    """A stomach that wants something: a low grumble, and air that squeezes through it in one bubble after another. pitch: (time, hertz)
    of the grumble, 25 to 120. rough: how torn it is."""
    f = line(seconds, *(pitch or ((0, 38), (seconds * .45, 74), (seconds, 34)))) / size ** .4
    loose = 1 + .16 * wander(seconds, 6) + (.12 + .3 * rough) * wander(seconds, 50)
    f = np.maximum(f * loose, 11)
    folds, _ = kit.throat(f, .92, 4200, 2.1, .85)
    k = size ** .55
    points = max(4, int(seconds * 7))
    rows = []
    for i in range(points + 1):                                        # the bend it goes through never holds still
        at = i / points * seconds
        rows.append((at, (chance(150, 330) / k, 42, 1), (chance(380, 760) / k, 80, .85), (chance(850, 1350) / k, 190, .4), (2200 / k, 500, .10)))
    uneven = np.clip(.55 + .75 * wander(seconds, 7), .12, 1.2)
    out = filtered((folds + noise(seconds, 90, 2600) * .4) * flutter(seconds, *beat, depth=.45 + .35 * rough), *rows, floor=.012) * uneven
    at = 0.0
    while at < seconds - .1:                                           # the bubbles, on their way
        long = min(chance(.09, .34) * size ** .3, seconds - at)
        here = float(np.interp(at, np.arange(len(f)) / SR, f))
        put(out, gurgle(long, here * chance(1.6, 3.2), here * chance(1.4, 2.8), size, wet), at, chance(.35, .95) * (.5 + .5 * wet))
        at += long * chance(.55, 1.25)
    if wet:
        put(out, bubbles(seconds, int(14 * seconds) + 2, 130 / k, 560 / k, .055 * k ** .5) * hill(seconds, .45, .7, .8), 0, .30 * wet)
    return out * hill(seconds, .42, .6, .8)


def swallow(size=1.0, wet=.6):
    """One swallow. The throat shuts at once, the lump slides, and at about a third of a second (times size ** .5) it lands."""
    k = size ** .75
    long = .36 * size ** .5
    out = silence(long + .55 * size ** .4)
    t = axis(long)
    f = np.interp(t / long, (0, .16, .42, .72, 1), np.array((610, 300, 205, 168, 262)) / k)
    lump = np.sin(TAU * np.cumsum(f) / SR) + .38 * np.sin(TAU * np.cumsum(f * 2.03) / SR) + .12 * np.sin(TAU * np.cumsum(f * 3.1) / SR)
    skin_ = filtered(noise(long, 90, 3800), (0, (700 / k, 120, 1), (1900 / k, 300, .6)), (long * .4, (300 / k, 60, 1), (900 / k, 160, .5)), (long, (380 / k, 80, 1), (1150 / k, 220, .4)))
    curve = np.interp(t / long, (0, .05, .3, .62, .8, 1), (0, .9, .6, 1, .8, 0))
    put(out, (lump * .8 + skin_ * .75 * (.6 + .4 * wander(long, 40))) * curve, .012 * size ** .5, .8)
    put(out, both(bone(980 / k, .06), noise(.02, 500, 4200) * dies(.02, 210, .0005) * .6), 0, .42)
    put(out, inside(thud(66 / size ** .45, 520 / k, .4 * size ** .3), .7), long * .82, .95)
    if wet:
        put(out, bubbles(.4 * size ** .3, int(9 + 5 * size), 170 / k, 640 / k, .05 * k ** .4, .55), long * .72, .5 * wet)
    return out


def slurp(seconds, first=500, last=1500, loose=26):
    """Something wet is drawn in over a lip."""
    t = axis(seconds)
    wet = noise(seconds, 260, 8000) * (.25 + .75 * np.clip(wander(seconds, loose) + .35, 0, 1)) * flutter(seconds, 31, 44, .5, .6)
    out = filtered(wet, (0, (first, 110, 1), (first * 2.7, 320, .6), (4600, 900, .18)), (seconds, (last, 200, 1), (last * 2.4, 420, .5), (5600, 1100, .22)))
    return (out + .35 * bubbles(seconds, int(30 * seconds), first, last * 1.3, .02)) * np.interp(t / seconds, (0, .1, .8, 1), (0, .6, 1, 0))


def smack(loud=1.0, size=1.0):
    """Lips come apart."""
    out = silence(.16 * size ** .4)
    for at, f, g in ((0, 720, 1), (.013, 1250, .6), (.027, 560, .5)):
        d = .036 * size ** .4
        put(out, np.sin(TAU * f / size ** .6 * axis(d) * (1 + 3 * axis(d))) * dies(d, 120, .0008), at, g)
    put(out, noise(.05, 700, 5200) * dies(.05, 95, .0008), 0, .55)
    put(out, noise(.09, 300, 1800) * hill(.09, .25), .008, .28)
    return out * loud


def lick(seconds=.34):
    """A tongue goes round."""
    out = put(silence(seconds + .12), slurp(seconds, 620, 1050, 18), 0, .6)
    put(out, filtered(noise(seconds, 1200, 8000), (0, (2100, 500, 1), (4600, 900, .5)), (seconds, (3100, 600, 1), (5400, 900, .5))) * hill(seconds, .4), 0, .28)
    return put(out, smack(1, 1.1), seconds - .015, .55)


def belch(seconds, *pitch, size=1.0, wet=.3, windy=.5):
    """Air comes back up. pitch: (time, hertz)."""
    f = line(seconds, *(pitch or ((0, 74), (seconds * .3, 96), (seconds, 58)))) / size ** .5
    f = np.maximum(f * (1 + .11 * wander(seconds, 9) + .05 * wander(seconds, 60)), 14)
    folds, _ = kit.throat(f, .97, 6000, 1.9, .7)
    k = size ** .5
    shut, open_ = ((330 / k, 70, 1), (860 / k, 120, .55), (2300 / k, 320, .16), (3300, 600, .07)), ((610 / k, 90, 1), (1020 / k, 130, .8), (2450 / k, 300, .22), (3500, 600, .10))
    out = filtered(folds * flutter(seconds, 23, 15, .5, .7) + noise(seconds, 140, 5200) * windy, (0, *shut), (seconds * .16, *open_), (seconds * .7, *open_), (seconds, *shut), floor=.015)
    if wet:
        put(out, bubbles(seconds, int(34 * seconds * (.4 + wet)), 150 / k, 760 / k, .045) * hill(seconds, .4, .5, .7), 0, .6 * wet)
    return out * np.interp(axis(seconds) / seconds, (0, .05, .55, 1), (0, 1, .8, 0))


def chews(count, gap=.12, dry=.5, size=1.0):
    """A mouth that is full: teeth, and what gives between them."""
    out = silence(count * gap + .25)
    for i in range(count):
        at, loud = i * gap * chance(.94, 1.06), chance(.7, 1)
        put(out, inside(crush(.09, 500 / size, 3400 / size, 9), .35, 1500), at, 1.0 * loud * dry)
        put(out, bubbles(.09, 6, 260 / size, 900 / size, .02), at + .015, .55 * loud)
        put(out, smack(1, size), at + gap * .52, .34 * loud)
        put(out, inside(thud(120 / size ** .5, 500, .12), .6), at, .4 * loud)
    return out


def draws(seconds, size=1.0, peak=.85, low=220, high=900):
    """Air is pulled into a mouth that is far too large for it."""
    air = noise(seconds, 60, 7000)
    k = size ** .6
    rows = [(x * seconds, ((low + (high - low) * x ** 1.5) / k, 60 + 60 * x, 1), ((low * 2.6 + (high - low) * 1.9 * x ** 1.4) / k, 200, .55), (2600 + 1500 * x, 900, .16)) for x in (0, .25, .5, .75, 1)]
    out = filtered(air * flutter(seconds, 17, 34, .3, .5), *rows, floor=.03)
    deep = noise(seconds, 35, 170 / k) * .7
    return (out + deep) * hill(seconds, peak, 1.4, 1.1)


def many_mouths(seconds, count=5, pace=1.7, size=1.2):
    """They stand all round you and breathe, and none of them in step."""
    out = silence(seconds + .4)
    for i in range(count):
        at, inward = chance(0, .5), bool(i % 2)
        near = 1 if i < 2 else chance(.35, .65)
        while at < seconds - .5:
            long = chance(.75, 1.25) / pace
            one = breath(long, inward, chance(.62, .95) / size ** .3)
            rasp = kit.throat(line(long, (0, chance(34, 50)), (long, chance(26, 40))), .9, 1800)[0] * hill(long, .4) * .10
            one = one + through(rasp, (260 / size, 70, 1), (640 / size, 130, .6))[:len(one)] * .5
            put(out, tone(one, (100, 0), (2600, 0), (7000, -4 if near == 1 else -13)), at, near * chance(.6, 1))
            if chance() < .3:
                put(out, smack(1, size), at + long * .96, .22 * near)
            at += long * chance(1.02, 1.2)
            inward = not inward
    return out[:int(SR * seconds)]


# ------------------------------------------------------------------ teeth

def bone(freq=900, seconds=.1, dull=1.0):
    """Two teeth, or a knuckle: dry, and it does not ring."""
    t = axis(seconds)
    out = sum(g * np.sin(TAU * freq * r * t + chance(0, 1)) * np.exp(-t * d * dull) for r, g, d in ((1, 1, 75), (1.53, .7, 95), (2.34, .5, 130), (3.71, .3, 190), (5.2, .15, 260)) if freq * r < 14000)
    click = noise(seconds, freq * .8, min(9000, freq * 7)) * np.exp(-t * 330)
    return (out * .7 + click * .8) * np.minimum(1, t / .0006) * smooth((seconds - t) / .01)


def snap(size=1.0, air=.5, count=7):
    """Jaws shut. The teeth do not all meet at once."""
    k = size ** .55
    out = silence(.45 * size ** .35)
    for i in range(count):
        put(out, bone(chance(640, 1900) / k, .13 * size ** .3, 1 / size ** .35), (i > 0) * chance(.001, .013) * size ** .5, 1 if i == 0 else chance(.35, .8))
    put(out, noise(.03, 420 / k, 8000 / size ** .2) * dies(.03, 150, .0004), 0, 1.0)
    put(out, hard(thud(92 / size ** .5, 900 / k, .3 * size ** .4), 2.0), 0, .95 * min(1, size) ** 1.7)
    put(out, noise(.16 * size ** .3, 130, 1500 / k) * dies(.16 * size ** .3, 30 / size ** .3, .002), .001, air)
    return out


def creak(seconds, first=12, last=36, size=1.0, wide=1.0):
    """A hinge of bone and sinew: it sticks, and gives, and sticks."""
    k = size ** .5
    return grind(seconds, (0, first), (seconds, last), stone=((230 / k, 38 * wide, 1), (560 / k, 70 * wide, .8), (1240 / k, 150 * wide, .6), (2700 / k, 420, .26))) * hill(seconds, .6, .6, .7)


def crush(seconds, low=400, high=5000, count=16, ends=.55):
    """Something hard gives between something harder: many cracks, large ones first."""
    out = silence(seconds)
    for i in range(count):
        at = 0 if i == 0 else chance() ** (1 / ends) * max(.001, seconds - .03)
        loud = 1 if i == 0 else (chance(.15, .9) * (1 - .75 * at / seconds))
        c = low * (high / low) ** chance(.1, .9)
        d = chance(.008, .03)
        put(out, noise(d, c * .5, c * 2) * dies(d, 3.6 / d, .0004), at, loud)
        if chance() < .45:
            put(out, bone(c * chance(.6, 1), .05), at, loud * .5)
    return out


def teeth_grate(seconds, size=1.0):
    """Great teeth are drawn over stone."""
    k = size ** .5
    drag = noise(seconds, 160, 5200) * (.2 + .8 * np.clip(wander(seconds, 24) + .4, 0, 1)) * flutter(seconds, 26, 41, .6, .4)
    return through(drag, (340 / k, 60, 1), (820 / k, 120, .8), (1900 / k, 260, .5), (3600, 700, .16), floor=.03) * shape(seconds, .02, .08)


# ------------------------------------------------------------------ the kitchen

def steel(freq=2100, seconds=1.0, speed=5.0, touch=.5):
    """A fork, a knife, a lid: a thin bar that rings."""
    t = axis(seconds)
    out = 0
    for r, g, d in ((1, 1, 1), (2.76, .62, 1.5), (5.40, .36, 2.3), (8.93, .16, 3.4)):
        if freq * r < 15500:
            for off in (0, chance(1.5, 5)):                            # it is not quite straight
                out = out + .5 * g * np.sin(TAU * (freq * r + off) * t + chance(0, TAU)) * np.exp(-t * speed * d)
    return (out + noise(seconds, 2400, 12000) * np.exp(-t * 260) * touch) * np.minimum(1, t / .0005) * smooth((seconds - t) / .06) * .5


def whet(seconds=.32, first=2300, last=4300, up=True):
    """A blade is drawn along steel, and sings when it leaves it."""
    a, b = (first, last) if up else (last, first)
    rasp = noise(seconds, 1400, 13000) * (.4 + .6 * np.abs(np.sin(math.pi * np.cumsum(np.full(int(SR * seconds), 210.) * (1 + .2 * wander(seconds, 30))) / SR)))
    edge = filtered(rasp, (0, (a, 130, 1), (a * 1.62, 170, .7), (a * 2.4, 340, .4)), (seconds, (b, 130, 1), (b * 1.62, 170, .7), (min(12500, b * 2.4), 340, .4)), floor=.05)
    out = put(silence(seconds + .8), both(steel(a * 1.2, .16, 26, .9), noise(.02, 1800, 9000) * dies(.02, 180, .0005) * .8), 0, .5)             # it is laid on
    edge = tone(edge, (1000, 0), (3000, -2), (5000, -5), (12000, -3))
    put(out, edge * np.interp(axis(seconds) / seconds, (0, .06, .75, 1), (0, .55, 1, 0)), 0, .8)
    return put(out, steel(b, .8, 6.5, .2), seconds * .93, .3)


def china(freq=1250, seconds=.7, speed=8.0, touch=.6):
    """Glazed clay is touched: bright, hollow and soon over."""
    t = axis(seconds)
    out = 0
    for r, g, d in ((1, 1, 1), (1.72, .3, 1.5), (2.33, .75, 1.35), (3.9, .5, 1.9), (5.6, .3, 2.7), (7.7, .16, 3.8)):
        if freq * r < 15000:
            for off in (0, chance(3, 11)):
                out = out + .5 * g * np.sin(TAU * (freq * r + off) * t + chance(0, TAU)) * np.exp(-t * speed * d)
    return (out + noise(seconds, 1500, 9000) * np.exp(-t * 230) * touch + .5 * np.sin(TAU * 310 * t) * np.exp(-t * 70)) * np.minimum(1, t / .0006) * smooth((seconds - t) / .05) * .5


def settles(make, gap=.13, shrink=.74, fade=.72, least=.02):
    """It is set down, and rocks until it lies still. make(i): the sound of its touch number i."""
    out, at, loud, i = silence(gap / (1 - shrink) + 1.0), 0, 1, 0
    while gap > least:
        put(out, make(i), at, loud)
        at, gap, loud, i = at + gap * chance(.95, 1.05), gap * shrink, loud * fade, i + 1
    return out


def sizzle(seconds, dense=1.0, spits=5):
    """Fat in a pan: thousands of very small bursts, a hiss under them, and now and then one that jumps."""
    n = int(SR * seconds)
    out = noise(seconds, 3200, 13000) * (.45 + .4 * wander(seconds, 24)) * .22
    for many, low, high, size, gain in ((230, 2600, 7000, .005, .8), (420, 5200, 13000, .003, .7), (46, 1100, 3600, .009, .8)):
        hits = np.zeros(n)
        at = (kit._rng.random(int(many * seconds * dense) + 1) * (n - 1)).astype(int)
        np.add.at(hits, at, kit._rng.exponential(.3, len(at)) * kit._rng.choice((-1, 1), len(at)))
        grain = noise(size * 4, low, high) * dies(size * 4, 1.2 / size, .0003)
        whole = kit._fast(n + len(grain))
        out += np.fft.irfft(np.fft.rfft(hits, whole) * np.fft.rfft(grain, whole), whole)[:n] * gain
    for _ in range(int(spits * seconds)):
        d = chance(.012, .04)
        put(out, noise(d, chance(900, 2200), 8000) * dies(d, 110, .0006), chance(0, max(.01, seconds - d)), chance(.5, 1.3))
    return out * .7


def flames(seconds, size=1.0, crackle=14):
    """A fire that is standing: soft, uneven, and it eats."""
    body = noise(seconds, 55 / size ** .5, 620 / size ** .3) * (.5 + .5 * np.clip(wander(seconds, 9) + .4, 0, 1.4))
    tongues = noise(seconds, 500, 4200) * np.clip(wander(seconds, 15) + .2, 0, 1) * .28
    out = body + tongues
    for _ in range(int(crackle * seconds)):
        d = chance(.004, .018)
        put(out, noise(d, chance(1200, 3000), 9000) * dies(d, 260, .0004), chance(0, max(.01, seconds - d)), chance(.1, .75) ** 1.4)
    return out


def whoomp(seconds=.8, size=1.0):
    """Fat catches fire: air rushes in, and it opens like a hand."""
    out = opening(noise(seconds, 45, 9000), (0, 240), (.05, 900), (.13, 4200), (.3, 1500), (seconds, 320), steep=2) * np.interp(axis(seconds), (0, .035, .11, .28, seconds), (0, .5, 1, .5, 0))
    put(out, boom(54 / size ** .4, min(seconds, .7), 5.5, 1.1), .012, .9)
    put(out, noise(seconds, 70, 420) * np.interp(axis(seconds), (0, .1, .35, seconds), (0, 1, .55, 0)), 0, .8)
    return out


def pot(seconds, busy=1.0, size=1.0):
    """Something thick that boils: slow large bubbles that heave and plop, small ones round them."""
    out = noise(seconds, 80, 500) * (.4 + .35 * wander(seconds, 6)) * .16
    for _ in range(int(9 * seconds * busy)):
        d = chance(.07, .16) * size ** .3
        t = axis(d)
        f = chance(110, 260) / size ** .4
        plop = np.sin(TAU * np.cumsum(f * (1 + 1.3 * (t / d) ** 2.5)) / SR) * hill(d, .3, .7, 1.1) + .3 * noise(d, f, f * 6) * hill(d, .7, 3, .7)
        put(out, plop, chance(0, max(.01, seconds - d)), chance(.35, 1))
    put(out, bubbles(seconds, int(34 * seconds * busy), 280, 950, .03), 0, .4)
    return out


def lid(freq=1500, seconds=.35, loud=1.0):
    """A thin lid is knocked by the steam."""
    return through(steel(freq, seconds, 16, .8) + .6 * steel(freq * 1.37, seconds, 19, .4), (freq, 500, 1), (freq * 2.6, 1200, .7), (700, 250, .4), floor=.2) * loud * .6


def pours(seconds, first=420, last=900, thick=.0):
    """Wine into a glass: the fuller it gets, the higher it sounds."""
    t = axis(seconds)
    f = line(seconds, (0, first), (seconds, last))
    out = 0
    for r, g in ((1, 1), (2.1, .45)):
        out = out + filtered(noise(seconds, 200, 6000), (0, (first * r, 50, 1), (first * 3 * r, 200, .4)), (seconds, (last * r, 60, 1), (last * 3 * r, 260, .4)), floor=.04) * g
    for _ in range(int(30 * seconds)):                                 # it glugs
        at, d = chance(0, seconds * .93), chance(.02, .05)
        here = float(np.interp(at, t, f)) * chance(.8, 1.3) * (1 - .45 * thick)
        put(out, np.sin(TAU * np.cumsum(here * (1 + .6 * axis(d) / d)) / SR) * hill(d, .2, .6, 1.4), at, chance(.2, .7))
    return out * (.7 + .3 * wander(seconds, 14)) * shape(seconds, .03, .08) * .7


def splash(seconds=.7, low=300, high=7000, drops=18):
    """Liquid is thrown against something."""
    out = noise(seconds, low, high) * np.interp(axis(seconds), (0, .004, .05, .2, seconds), (0, 1, .55, .2, 0)) * (.7 + .5 * wander(seconds, 60))
    put(out, noise(.2, 120, 900) * dies(.2, 22, .003), 0, .8)
    put(out, bubbles(seconds, drops, 480, 1900, .022, .6), .03, .75)
    return out


def shards(count=14, seconds=.7, low=1700, high=6200):
    """Glass breaks: one crack, then all its pieces find the floor."""
    out = put(silence(seconds + .4), noise(.022, 1800, 14000) * dies(.022, 170, .0004), 0, 1.2)
    put(out, bone(1500, .05), 0, .5)
    for i in range(count):
        f = low * (high / low) ** chance()
        put(out, glass(f, chance(.12, .4), chance(14, 30), .0006), (i > 4) * chance() ** 1.5 * seconds, chance(.14, .5) * (1 if i < 5 else .7))
    return put(out, crumbs(seconds, 26, 2500, 9000, .006, .6), .02, .35)


def shaker(grit=(2600, 9000), seconds=.11, wooden=.35):
    """One shake: the grains fly, and hit the end of it."""
    out = put(silence(seconds + .09), noise(seconds, *grit) * (.4 + .6 * np.clip(wander(seconds, 130) + .4, 0, 1)) * hill(seconds, .78, 1.6, .7), 0, .45)
    put(out, noise(.035, *grit) * dies(.035, 95, .0008), seconds * .78, .9)
    return put(out, wood(760, .07), seconds * .78, wooden)


# ------------------------------------------------------------------ cloth and dirt

def cloth(seconds, busy=16, low=350, high=5200):
    """Old cloth is pulled about."""
    folds = np.clip(wander(seconds, busy) + .25, 0, 1.2) ** 1.3
    return through(noise(seconds, low, high), (900, 420, 1), (2300, 800, .7), floor=.12) * (.08 + folds) * shape(seconds, .02, .06)


def rip(seconds=.2, down=1.0):
    """Threads go, one after another."""
    f = line(seconds, (0, 70), (seconds * .6, 210 * down), (seconds, 150 * down)) * (1 + .5 * wander(seconds, 40))
    teeth = np.exp(-(np.cumsum(np.maximum(f, 20)) / SR % 1) * 6)
    return through(noise(seconds, 500, 8500) * (.18 + teeth), (1300, 500, 1), (3000, 1100, .8), floor=.1) * shape(seconds, .008, .04)


def scrabble(seconds, count=9, low=300, high=4200):
    """Fingers in loose earth and old leaves."""
    out = silence(seconds)
    for i in range(count):
        d = chance(.05, .13)
        at = min(seconds - d, (i + chance(-.3, .3)) / count * seconds) if i else 0
        put(out, noise(d, low * chance(.8, 1.5), high * chance(.6, 1.2)) * (.3 + .7 * np.clip(wander(d, 90) + .3, 0, 1)) * hill(d, .35, .8, 1.1), max(0, at), chance(.45, 1))
        put(out, inside(thud(chance(90, 140), 420, .12), .5), max(0, at), chance(.15, .4))
    put(out, crumbs(seconds, int(46 * seconds), 900, 6500, .009), 0, .55)
    return out


# ------------------------------------------------------------------ the deep, and bronze

def sea(seconds, waves=1, size=1.0, foam=.25, low=48, high=520):
    """The sea, but it is under the floor: 'waves' times it comes and goes."""
    t = axis(seconds) / seconds
    comes = .35 + .65 * np.sin(math.pi * np.clip(t * waves % 1, 0, 1)) ** 1.4
    steps = 6 * max(1, waves) + 1
    rows = []
    for i in range(steps):
        x = i / (steps - 1)
        lift = .4 + .6 * math.sin(math.pi * (x * waves % 1)) ** 1.4
        rows.append((x * seconds, ((90 + 130 * lift) / size ** .4, 34, 1), ((210 + 330 * lift) / size ** .4, 90, .7), (800 + 900 * lift, 420, .18 * (.4 + foam * 2))))
    out = filtered(noise(seconds, low, high * 7), *rows, floor=.02) * comes
    out += noise(seconds, 28, 95) * comes * .7
    if foam:
        out += noise(seconds, 1800, 8000) * comes ** 3 * foam * .32 * (.7 + .4 * wander(seconds, 30))
    put(out, bubbles(seconds, int(12 * seconds) + 2, 75 / size ** .4, 330 / size ** .4, .11), 0, .42)
    return out


def stones(seconds, count, low=110, high=620, ends=1.0):
    """Pieces of ground knock against each other, and grit runs between them."""
    out = silence(seconds + .15)
    for i in range(count):
        f = low * (high / low) ** chance()
        d = .22 * (150 / f) ** .4
        one = thud(f * .5, f * 5, d) * .8
        put(one, bone(f * 1.7, .1), 0, .6)
        put(one, noise(.02, f, f * 9) * dies(.02, 160, .0005), 0, .7)
        put(out, one, 0 if i == 0 else chance() ** (1 / ends) * seconds * .95, chance(.3, 1))
    put(out, crumbs(seconds, int(60 * seconds), 500, 4200, .012, ends), 0, .5)
    return out


def bronze(low=110, seconds=3.0, slow=1.0, bloom=1.0, struck=.5):
    """A great bronze is struck, softly. What is high in it wakes after the blow, and everything beats against itself."""
    t = axis(seconds)
    out = np.zeros(len(t))
    for r, g, d in ((.5, .42, .35), (1, 1, .5), (1.47, .55, .75), (1.98, .75, .8), (2.44, .4, 1.1), (3.02, .45, 1.2), (3.71, .3, 1.5), (4.6, .3, 1.9), (5.9, .22, 2.4), (7.7, .14, 3.1), (9.9, .08, 4.2)):
        if low * r < 9000:
            wakes = 1 - np.exp(-t / (.004 + .028 * bloom * r ** .8))
            for off in (0, chance(.35, 1.7)):
                out += .5 * g * np.sin(TAU * (low * r * (1 + .0015 * np.exp(-t * 7)) + off) * t + chance(0, TAU)) * np.exp(-t * d * 1.5 * slow) * wakes
    put(out, thud(low * .55, 500, min(seconds, .5)), 0, struck * .7)
    put(out, noise(.05, 400, 3800) * dies(.05, 75, .001), 0, struck * .45)
    return out * smooth((seconds - t) / .3) * .5


def oil(seconds, low=300, count=7, rise=5.0, bright=1.0):
    """Every colour at once, like oil on water: soft tones that slide past each other and never agree."""
    t = axis(seconds)
    out = np.zeros(len(t))
    for i in range(count):
        way = rise * chance(.4, 1.1) * (1 if i % 3 else -.6)
        f = low * 2 ** (i * chance(.36, .46)) * 2 ** ((way * (t / seconds) + .35 * wander(seconds, 4)) / 12)
        turning = (.5 + .5 * np.sin(TAU * chance(1.2, 3.4) * t + chance(0, TAU))) ** 1.5
        f = f * (1 + .012 * wander(seconds, 70))                       # breathed on, or it would whistle
        out += np.sin(TAU * np.cumsum(f) / SR) * turning / (1 + i * .45 / bright)
    veil = filtered(noise(seconds, 300, 9000), (0, (900, 200, 1), (2300, 300, .7)), (seconds * .5, (2100, 260, 1), (900, 200, .7)), (seconds, (1300, 200, 1), (3600, 400, .7)))
    return (out * .3 + veil * .16) * shape(seconds, seconds * .25, seconds * .4)
