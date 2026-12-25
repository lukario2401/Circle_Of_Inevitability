"""Synthesizes The Last Hourglass's sounds and writes its events into sounds.json and their subtitles into the language file.

python3 tools/model_gen/last_hourglass/sounds.py src/main/resources/assets/circle_of_inevitability [--only a,b]

Three things make every sound here: dry sand (sand(...): thousands of grains thrown at a band of pitches, as thick as a
flow says at each moment), old glass (glass(...), shards(...), crack(...)) and a cracked bell (old_bell(...): the two lips of
the crack beat against each other and rattle while it is loud). Around them a brass clock, a horn, and as little breath as
possible. The workbench under it (noise, rooms, levels) is ../blade_of_fate/sounds.py, and the throat, the horn and the wet
bubbles are those of the artifact's own pathway, ../second_law/sounds.py; no sound of either is copied. Needs numpy, Pillow
(second_law loads it) and ffmpeg (with libvorbis). The .ogg files go to sounds/last_hourglass/, mono 44.1 kHz.

The same names are in sounds/ModSounds.java (LAST_HOURGLASS): a new one here needs its name there too. It prints of each its
length, peak, loudness and where its middle frequency lies. Moments that something on screen should meet: glass_cracks
bursts at 0.42 s, glass_mends rings at 0.62 s, filed is stamped at 0.34 s, filed_lands lands at 0.13 s, one_virus gives at 0.45 s, self_rises stands at
0.85 s, ragnarok_ends falls at 0.9 s, certain_ready beats for the last time at 1.8 s, certain_death strikes at once; hour_dusk tolls at 0 and
1.7 s, hour_midnight at 0, 2.3 and 4.9 s. ragnarok_wind loops without a seam (6 s).
"""
import importlib.util
import json
import math
import os
import subprocess
import sys

import numpy as np


def second_law():
    path = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'second_law', 'sounds.py')
    spec = importlib.util.spec_from_file_location('second_law_sounds', path)
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


LAW = second_law()
S = LAW.S
SR, TAU = S.SR, S.TAU
axis, breath, hz, noise, room, silence, swish, wander, wood = (
    S.axis, S.breath, S.hz, S.noise, S.room, S.silence, S.swish, S.wander, S.wood)
bubbles, chance, creak, horn_blast, line, popped, pulses, through = (
    LAW.bubbles, LAW.chance, LAW.creak, LAW.horn_blast, LAW.line, LAW.popped, LAW.pulses, LAW.through)

EDGE = .008                                                                    # seconds in which a layer lets go, so that none ends in a click
LOOP = 6.0                                                                     # seconds of ragnarok_wind


# ------------------------------------------------------------------ weight

def put(out, sound, at, gain=1.0):
    """Adds a layer from a time on. Whatever still sounds at its end, or at the end of out, fades instead of stopping."""
    start = int(SR * at)
    sound = sound[:max(0, len(out) - start)] * gain
    n = min(len(sound) // 4, int(SR * EDGE))
    if n > 0:
        sound[-n:] *= np.linspace(1, 0, n)
        out[start:start + len(sound)] += sound
    return out


def settled(sound, part=.5):
    """Its last part sinks to nothing: a deep blow that is cut short clicks."""
    n = int(len(sound) * part)
    sound = sound.copy()
    sound[-n:] *= .5 + .5 * np.cos(np.linspace(0, math.pi, n))
    return sound


def thud(low, dull, seconds):
    return settled(S.thud(low, dull, seconds))


def struck(low, seconds, dull):
    """A blow with nothing behind it that could ring, and enough of it in the middle for a small speaker."""
    return settled(LAW.struck(low, seconds, dull) + .5 * through(noise(seconds, 150, 2400), (340, 180, 1), (820, 320, .6)) * np.exp(-axis(seconds) * 15))


def hard(sound, drive=3.0):
    return settled(LAW.hard(sound, drive))


def pressed(sound, ratio=.45):
    """The quiet parts brought nearer to the loud ones, so that one deep blow does not hold everything else down."""
    n = int(SR * .02)
    level = np.sqrt(np.convolve(sound ** 2, np.hanning(n) / np.sum(np.hanning(n)), 'same'))
    level = level / np.max(level)
    return sound * np.maximum(level, .02) ** -ratio


# ------------------------------------------------------------------ sand

def band(sound, low, high):
    """What of a sound lies between two frequencies (soft edges, the same as noise's)."""
    f = np.fft.rfftfreq(len(sound), 1 / SR)
    return np.fft.irfft(np.fft.rfft(sound) / (1 + (low / np.maximum(f, 1)) ** 4) / (1 + (f / high) ** 4), len(sound))


def sand(seconds, flow, fine=1.0, coarse=.35, thick=2600):
    """Dry sand running: flow (a number, or a value for every sample, 0..1) says how much of it falls, thick how many grains a
    second at the most. fine: the hiss on top; coarse: the bigger grains that can be told apart. The end meets the start."""
    n = int(SR * seconds)
    flow = np.broadcast_to(np.asarray(flow, dtype=float), (n,)) if np.ndim(flow) == 0 else np.resize(flow, n)
    out = np.zeros(n)
    for low, high, share, gain in ((4200, 11500, 3.0, fine), (1700, 5200, 1.2, .8), (650, 2300, .16, coarse)):
        falls = S.RNG.random(n) < np.clip(flow, 0, 1) * thick * share / SR
        size = S.RNG.choice((-1, 1), n) * (.4 + S.RNG.random(n) ** 2 * 1.1)
        layer = band(falls * size, low, high)
        out += gain * layer / max(1e-9, np.sqrt(np.mean(layer ** 2))) * math.sqrt(max(1e-9, np.mean(flow)))
    return out * .22


def pour(seconds, *points, **grain):
    """Sand whose flow goes through (time, how much); a thin stream is also a quieter one."""
    flow = np.clip(line(seconds, *points), 0, 1)
    return sand(seconds, flow, **grain) * (flow / np.max(flow)) ** .6


def drawn(seconds, **grain):
    """Sand that is pulled together instead of falling: it grows, and is suddenly all there."""
    t = axis(seconds) / seconds
    return sand(seconds, t ** 2.2, **grain) * np.clip((1 - t) / .015, 0, 1)


def packed(low, seconds=.4):
    """A sack of sand hits something: weight, and nothing that rings."""
    t = axis(seconds)
    return (thud(low, 520, seconds) + .5 * through(noise(seconds, 120, 1500), (260, 160, 1), (610, 260, .6)) * np.exp(-t * 30)
            + .55 * sand(seconds, np.exp(-t * 9), .7, .9, 5000))


def rush(seconds, start, end, wide=.7):
    """A gust whose pitch moves from start to end."""
    t = axis(seconds) / seconds
    out = np.zeros(len(t))
    steps = 9
    for i in range(steps):                                                       # neighbouring bands, one faded into the next
        c = start * (end / start) ** (i / (steps - 1))
        out += noise(seconds, c * (1 - wide / 2), c * (1 + wide / 2)) * np.clip(1 - np.abs(t * (steps - 1) - i), 0, 1)
    return out


# ------------------------------------------------------------------ glass

GLASS = ((1, 1, 1), (2.32, .62, 1.7), (4.25, .36, 2.7), (6.63, .2, 4.0), (9.38, .1, 6.0))


def glass(freq, seconds=1.0, dies=5.0, dull=0.0):
    """Old glass struck once: thin, cold, each mode split in two that beat slowly. dull 0..1: held, or full of sand."""
    t = axis(seconds)
    out = np.zeros(len(t))
    for ratio, gain, fast in GLASS:
        f = freq * ratio * chance(.996, 1.004)
        if f > 14000:
            continue
        for split in (1, 1 + chance(.0012, .003)):
            out += gain * (1 - dull) ** (ratio / 4) * np.sin(TAU * f * split * t + chance(0, TAU)) * np.exp(-t * dies * fast * (1 + 7 * dull))
    return out * np.minimum(1, t / .0012) * np.clip((seconds - t) / .04, 0, 1) * .5


def shards(seconds, count, low=1900, high=6800, ends=.5):
    """Pieces of glass that land, and hop once or twice before they lie. ends < 1: they thin out."""
    out = silence(seconds + .5)
    for _ in range(count):
        f, at, loud, hop = low * (high / low) ** chance(), chance() ** (1 / ends) * seconds * .8, chance(.2, 1), chance(.05, .13)
        for _ in range(S.RNG.integers(1, 4)):
            put(out, glass(f, .22, 24), at, loud)
            at, loud, hop = at + hop, loud * .45, hop * .6
    return out


def crack(seconds=.5, loud=1.0, bright=1.0):
    """A split runs through glass: a snap, and the many small ones behind it."""
    out = silence(seconds)
    at, gap = 0.0, .006
    while at < seconds * .7:
        d = .05
        t = axis(d)
        f = chance(1400, 5200) * bright
        put(out, noise(d, f * .6, f * 2) * np.exp(-t * 170) + .6 * np.sin(TAU * f * (1 + .8 * np.exp(-t * 300)) * t) * np.exp(-t * 110) * np.minimum(1, t / .0004),
            at, chance(.3, 1) * math.exp(-at * 7))
        at += gap * chance(.4, 1.8)
        gap *= 1.16
    t = axis(seconds)
    zing = np.sin(TAU * np.cumsum(900 * bright + 4200 * bright * np.exp(-t * 28)) / SR) * np.exp(-t * 20) * np.minimum(1, t / .001)
    return (out + .4 * zing) * loud


# ------------------------------------------------------------------ the bell and the clock

BELL = ((.5, .75, .8), (1, 1, 1.1), (1.183, .72, 1.4), (1.506, .4, 1.9), (2, .6, 2.1), (2.51, .28, 2.9), (3.01, .22, 3.6), (4.17, .15, 5), (5.43, .08, 7))


def old_bell(freq, seconds, slow=1.0, broken=1.0, sag=.25):
    """A bell that hangs too long already. broken 0..1: how wide its crack is; sag: semitones it loses while it rings."""
    t = axis(seconds)
    bend = 2 ** (-sag * (1 - np.exp(-t * .9)) / 12)
    out = np.zeros(len(t))
    for ratio, gain, fast in BELL:
        beat = 1 + broken * chance(.004, .011)                                     # the two lips of the crack do not agree
        for split, part in ((1, 1), (beat, .75 * broken)):
            out += gain * part * np.sin(TAU * np.cumsum(freq * ratio * split * bend) / SR + chance(0, TAU)) * np.exp(-t * fast * slow * (1 + .35 * broken))
    out = out * np.minimum(1, t / .003) * .3
    lips = np.maximum(0, np.sin(TAU * np.cumsum(freq * bend) / SR)) ** 6 * np.exp(-t * 3.2 * slow)       # they touch once in every swing
    out += broken * .5 * through(noise(seconds, 500, 5200) * lips, (freq * 3.6, 260, 1), (2100, 500, .7), (3700, 800, .35))
    tongue = through(noise(.12, 200, 4200), (430, 160, 1), (1250, 320, .7)) * np.exp(-axis(.12) * 48)                    # iron on bronze
    return put(out, tongue, 0, .5) * np.clip((seconds - t) / .2, 0, 1)


def tick(pitch=1.0, dirt=0.0):
    """One step of a small brass clock. dirt 0..1: sand between its teeth."""
    t = axis(.14)
    out = sum(g * np.sin(TAU * f * pitch * t) * np.exp(-t * d) for f, g, d in ((1720, 1, 62), (2890, .6, 85), (4630, .35, 120), (760, .7, 55)))
    out = out * np.minimum(1, t / .0005) + .7 * noise(.14, 1800, 9000) * np.exp(-t * 210)
    return out * (1 - .55 * dirt) + dirt * .8 * sand(.14, np.exp(-t * 26), .8, .9, 6000)


def husk_breath(seconds, peak=.4, mouth=1.0, grit=.5):
    """Air through a throat of sand: no voice left in it."""
    air = through(noise(seconds, 250, 6000), (560 * mouth, 150, 1), (1320 * mouth, 260, .6), (2700 * mouth, 500, .3), floor=.05)
    t = axis(seconds) / seconds
    shape = np.where(t < peak, (t / peak) ** 1.5, ((1 - t) / (1 - peak)) ** 1.4)
    catch = .55 + .45 * np.clip(wander(seconds, 22) + .5, 0, 1)
    return (air * catch + grit * sand(seconds, .5, .5, .8, 1400)) * shape


# ------------------------------------------------------------------ the glass itself

def glass_cracks():
    """It splits, it holds for a moment, it bursts; and the sand is out."""
    out = put(silence(3.6), crack(.4, 1.0), 0, .8)
    put(out, glass(1230, .9, 7), 0, .35)
    put(out, crack(.25, 1.0, 1.4), .24, .55)
    t = axis(.5)
    put(out, noise(.5, 1500, 11000) * np.exp(-t * 16) * np.minimum(1, t / .001), .42, 1.0)          # the burst
    put(out, struck(72, .7, 620), .42, .9)
    for i, f in enumerate((1040, 1467, 2210, 3130)):
        put(out, glass(f, 1.3, 4.5), .42 + .006 * i, .45)
    put(out, shards(1.9, 46), .44, .55)
    put(out, pour(3.0, (0, .1), (.12, 1), (1.0, .8), (2.2, .25), (3.0, 0), thick=4200), .45, 1.0)
    put(out, rush(1.8, 2600, 420) * np.exp(-axis(1.8) * 1.6), .46, .45)
    return room(out, 1.0, .25, 5200)


def glass_mends():
    """The pieces click home, faster and faster, and it rings whole; the sand goes on falling."""
    out = silence(2.7)
    for i, at in enumerate((0, .17, .30, .40, .48, .54, .585)):
        put(out, glass(1500 * 1.12 ** i, .16, 30, .1), at, .35 + .05 * i)
        put(out, wood(2100 + 160 * i, .05), at, .3)
    put(out, drawn(.62, thick=3400), 0, .6)
    for f, g in ((932, .8), (1397, .5), (1864, .25)):
        put(out, glass(f, 1.9, 2.3), .62, g)
    put(out, thud(105, 700, .3), .62, .4)
    put(out, pour(1.8, (0, 0), (.3, .35), (1.2, .2), (1.8, 0), coarse=.2), .7, .25)
    return room(out, 1.1, .3, 6500)


def mending():
    """Three soft seconds: pieces drift nearer, and the sand is called back."""
    out = put(silence(3.0), sand(3.0, .12 + .5 * np.sin(math.pi * axis(3.0) / 3.0) ** 2, .7, .25), 0, .5)
    for i in range(15):
        at = 2.55 * (i / 15) ** .85 + chance(0, .06)
        touch = glass(1750 * 2 ** (chance(0, 17) / 12), .32, 12)
        put(out, touch[::-1] * np.linspace(0, 1, len(touch)), at, .10 + .015 * i)                    # each comes instead of leaving
    hum = sum(g * np.sin(TAU * f * axis(3.0) + p) for f, g, p in ((466, 1, 0), (467.3, .8, 1), (699, .4, 2)))
    put(out, hum * np.sin(math.pi * axis(3.0) / 3.0) ** 2, 0, .07)
    return room(out, .9, .3, 5200)


def mending_breaks():
    """They were nearly there. They drop."""
    out = put(silence(1.9), crack(.2, 1.0, 1.2), 0, .5)
    put(out, glass(1180, .4, 14, .2), 0, .5)
    put(out, shards(1.2, 22, 1700, 5200, .6), .06, .7)
    put(out, pour(1.0, (0, .2), (.08, 1), (.35, .4), (1.0, 0)), .04, .5)
    return room(out, .6, .2, 5200)


# ------------------------------------------------------------------ the Hours

def tolled(seconds, freq, times, slow, broken, sag):
    """The bell at each of these times, each stroke a little more tired than the last, and sand under it all."""
    out = silence(seconds)
    for i, at in enumerate(times):
        put(out, old_bell(freq * .988 ** i, min(seconds - at, 5.0), slow, broken, sag), at, 1 - .08 * i)
        put(out, struck(max(48, freq * .5), .5, 380), at, .22)
        put(out, pour(1.4, (0, 0), (.03, .9), (.5, .3), (1.4, 0), thick=1900), at + .02, .16)              # dust shaken from it
    t = axis(seconds)
    put(out, sand(seconds, (.3 + .12 * wander(seconds, 2)) * np.clip(t / .3, 0, 1) * np.clip((seconds - t) / 1.4, 0, 1), .8, .3), 0, .22)
    return out


def hour_noon():
    """One toll. White and dry."""
    return room(tolled(3.8, hz('A3'), (0,), 1.0, .55, .2), 1.8, .35, 3400)


def hour_dusk():
    """Two, lower, and it has rusted."""
    return room(tolled(5.4, hz('E3'), (0, 1.7), .85, .8, .35), 2.0, .38, 2600)


def hour_midnight():
    """Three, and the third hardly comes."""
    out = tolled(8.6, hz('B2'), (0, 2.3, 4.9), .75, 1.0, .6)
    put(out, noise(8.0, 50, 240) * np.sin(math.pi * axis(8.0) / 8.0) ** 1.5, 0, .12)
    return room(out, 2.4, .42, 2000)


def hours_end():
    """The sand slows, stops, and the air is only air."""
    out = put(silence(2.7), pour(1.5, (0, .8), (.7, .4), (1.3, .05), (1.5, 0)), 0, .55)
    put(out, rush(1.8, 380, 2100) * np.sin(math.pi * axis(1.8) / 1.8) ** 2, .2, .35)
    put(out, glass(740, 1.5, 3), 1.05, .4)
    put(out, glass(1109, 1.4, 3.4), 1.13, .25)
    return room(out, 1.4, .38, 4600)


# ------------------------------------------------------------------ the disease

def sand_catch(variant):
    """Grains land on skin, and it breathes them in."""
    out = put(silence(.42), pour(.16, (0, 1), (.05, .7), (.16, 0), coarse=.8), 0, .8)
    pull = husk_breath((.2, .24, .17)[variant], .8, (1.0, .86, 1.15)[variant], .5)
    put(out, pull, .1, .7)
    put(out, glass((2350, 1980, 2640)[variant], .1, 60), .0, .12)
    return room(out, .2, .08, 4200)


def sand_wind(variant):
    """A gust crosses from one to the other, and it is not empty."""
    long = (.95, 1.1, .8)[variant]
    t = axis(long) / long
    shape = np.sin(math.pi * t ** (.8, 1.1, .7)[variant]) ** 1.6
    out = rush(long, (420, 360, 520)[variant], (1500, 1150, 1900)[variant]) * shape * .9
    out += sand(long, shape * .8, .9, .6) * shape * .75
    out += through(noise(long, 300, 3000), ((690, 610, 780)[variant], 38, 1)) * shape ** 2 * .3                 # it whistles over an edge
    return room(put(silence(long + .05), out, 0), .5, .18, 3600)


def sand_changes():
    """The grains turn over, all at once, and are another kind."""
    out = silence(1.7)
    for i in range(7):
        f = 700 * 1.3 ** i
        d = .22
        t = axis(d)
        put(out, band(sand(d, .9, 1, 1, 4200), f, f * 2.1) * np.sin(math.pi * t / d), .1 * i, 1.1)
    t = axis(.9) / .9
    put(out, through(pulses(line(.9, (0, 92), (.5, 131), (.9, 104)), 1.2, .9), (420, 140, 1), (980, 240, .5)) * np.sin(math.pi * t) ** 1.5, .1, .28)
    put(out, bubbles(.35, 7, 380, 900), .55, .22)
    put(out, pour(.8, (0, 0), (.05, 1), (.3, .4), (.8, 0)), .76, .6)
    put(out, glass(620, .5, 11, .35), .76, .35)
    return room(out, .6, .2, 4200)


def outbreak():
    """All of them at once: the chests lock, and what is in them comes out as sand."""
    out = silence(2.5)
    for i, mouth in enumerate((1.0, .84, 1.17, .92)):
        put(out, husk_breath(.5, .9, mouth, .4), .03 * i, .4)                                             # they breathe in together
    put(out, hard(struck(56, .9, 480), 2.6), .52, .9)
    for i, (pitch, late) in enumerate(((116, 0), (150, .09), (98, .2), (171, .31), (128, .47), (108, .7))):
        put(out, LAW.coughed(pitch, 1.0, .3, .12), .52 + late, .62 - .07 * i)
        put(out, pour(.45, (0, .4), (.03, 1), (.45, 0), thick=4600), .53 + late, .42)
    put(out, rush(1.2, 1900, 300) * np.exp(-axis(1.2) * 2.4), .53, .5)
    put(out, pour(1.8, (0, 0), (.1, .9), (.8, .4), (1.8, 0), thick=3600), .56, .6)
    put(out, old_bell(hz('Bb3'), 1.4, 2.4, 1.0), .52, .28)
    return room(out, .8, .26, 3400)


def collapse():
    """The one in front falls. A breath of silence. Then they turn round."""
    out = put(silence(2.9), packed(58, .6), 0, 1.0)
    put(out, pour(.6, (0, .9), (.2, .5), (.6, 0)), .02, .5)
    put(out, old_bell(hz('F3'), .9, 4, 1.0), .0, .3)
    for i, (at, mouth) in enumerate(((.78, 1.0), (.93, .8), (1.12, 1.2), (1.34, .9))):
        long = .5
        t = axis(long)
        growl = pulses(line(long, (0, 78 * mouth), (.2, 104 * mouth), (long, 66 * mouth)), .9, 2.2) * .7 + noise(long, 300, 4200) * .5
        put(out, through(growl, (510 * mouth, 120, 1), (1240 * mouth, 230, .6), (2500, 420, .3)) * np.sin(math.pi * np.clip(t / long, 0, 1)) ** .7, at, .5)
    for i in range(6):
        at = 1.05 + .21 * i + chance(0, .06)
        put(out, packed(chance(72, 120), .28), at, .55 - .05 * i)
        put(out, creak(.14, (0, 70), (.14, 30)), at, .2)
    put(out, pour(1.4, (0, .5), (1.0, .4), (1.4, 0)), 1.1, .35)
    return room(out, .7, .24, 2800)


def hollowed():
    """A knock on something empty; then sand runs in, and one hears it fill."""
    out = silence(2.2)
    t = axis(.3)
    for at, loud in ((0, 1), (.21, .7)):
        put(out, sum(g * np.sin(TAU * f * (1 + .2 * np.exp(-t * 70)) * t) * np.exp(-t * d) for f, g, d in ((171, 1, 19), (287, .6, 27), (655, .3, 44)))
            * np.minimum(1, t / .0015), at, loud * .8)
    seconds = 1.35
    t = axis(seconds) / seconds
    raw = sand(seconds, .85, .9, .8, 3600)
    full = np.zeros(len(t))
    for i in range(12):                                                                  # the room left above the sand gets shorter: its note climbs
        f = 310 * 5.2 ** (i / 11)
        full += through(raw, (f, 45 + f * .05, 1), (f * 2.9, 120, .3), floor=.04) * np.clip(1 - np.abs(t * 11 - i), 0, 1)
    put(out, full * np.clip(t / .06, 0, 1) * np.clip((1 - t) / .05, 0, 1), .42, 2.2)
    put(out, packed(96, .3), 1.75, .7)
    return room(out, .5, .2, 3200)


def husk_rises():
    """What fell gets up again. It is not the same one."""
    out = put(silence(2.1), drawn(.8, thick=4200, coarse=1.0), 0, .8)
    for i in range(3):
        put(out, creak(.2, (0, 24 + 9 * i), (.2, 12), wooden=((330, 60, 1), (760, 130, .6), (1500, 260, .3))), .18 + .24 * i, .45)
    put(out, packed(84, .4), .8, .8)
    moan = pulses(line(.95, (0, 71), (.4, 88), (.95, 62)), 1.2, 1.6) * .35 + .5 * noise(.95, 250, 4200)
    put(out, through(moan, (440, 120, 1), (1010, 220, .55), (2300, 420, .25)) * np.sin(math.pi * axis(.95) / .95) ** 1.2, .9, .55)
    put(out, pour(1.0, (0, .8), (.4, .3), (1.0, 0)), .85, .4)
    return room(out, .6, .22, 2800)


def husk_crumbles():
    """Knees, chest, head: it runs out of itself."""
    out = silence(1.7)
    for i in range(3):
        put(out, packed(110 - 14 * i, .3), .03 + .2 * i, .6 - .1 * i)
        put(out, pour(.8, (0, .3), (.04, 1), (.3, .5), (.8, 0), thick=4200, coarse=.9), .03 + .2 * i, .6)
    put(out, husk_breath(.7, .15, .8, .3), .05, .35)
    return room(out, .45, .16, 3000)


# ------------------------------------------------------------------ long fights and time

def long_slow():
    """A clock, and sand gets in it."""
    out, at, gap = silence(1.9), 0.0, .16
    for i in range(6):
        put(out, tick(.96 ** i, .15 * i), at, .8)
        at += gap
        gap *= 1.32
    put(out, pour(1.7, (0, .1), (1.0, .7), (1.7, 0), coarse=.7), 0, .4)
    f = line(1.5, (0, 158), (1.5, 74))
    put(out, through(pulses(f, 1.4, .3), (240, 110, 1), (560, 180, .4)) * np.sin(math.pi * axis(1.5) / 1.5), .1, .25)
    return room(out, .5, .18, 3600)


def long_rust():
    """Iron gives up its shine: it creaks, and flakes come off."""
    rust = ((610, 60, 1), (1490, 130, .9), (2680, 300, .7), (4400, 700, .3))
    out = put(silence(1.7), creak(.75, (0, 18), (.35, 52), (.75, 27), wooden=rust), 0, .85)
    for i, f in enumerate((1870, 2480, 1610, 2210, 1390)):
        put(out, S.steel((f, f * 1.53, f * 2.41), .12, 0, 42), .3 + .16 * i + chance(0, .05), .30)
    put(out, LAW.grains(1.1, 70, 1200, 6200, .008, .6), .25, .55)
    put(out, S.steel((283, 451, 777), .6, -.06, 9), .8, .5)
    put(out, pour(.8, (0, .5), (.8, 0)), .8, .25)
    return room(out, .5, .18, 4200)


def long_age():
    """The ticks grow far apart. The last one is late, and none comes after it."""
    out, at, gap = silence(4.2), 0.0, .15
    for i in range(9):
        put(out, tick(.93 ** i, min(.9, .1 * i)), at, .9 - .03 * i)
        put(out, wood(410 * .95 ** i, .12), at, .35)
        at += gap
        gap *= 1.27
    put(out, husk_breath(1.5, .55, .82, .5), 1.0, .5)
    put(out, creak(.4, (0, 19), (.4, 8), wooden=((300, 50, 1), (720, 110, .7), (1400, 240, .3))), 2.45, .4)
    put(out, old_bell(hz('C3'), 1.6, 2.0, 1.0, .8), 2.0, .16)
    put(out, pour(3.6, (0, .1), (2.4, .45), (3.6, 0), coarse=.8), 0, .3)
    return room(out, .8, .24, 2800)


def no_outcome():
    """Something is about to happen. It is not."""
    long = .62
    t = axis(long) / long
    strike = glass(880, long, 5) + .7 * glass(1318, long, 6)
    out = strike[::-1] * .8 * t ** .6                                                     # its end first
    out += rush(long, 380, 3400) * t ** 2.4 * .8
    out += through(pulses(line(long, (0, 98), (long, 392)), 1.0, .2), (520, 200, 1), (1500, 400, .5)) * t ** 2 * .45
    out += drawn(long, thick=3600) * .5
    out *= np.clip((1 - t) * long / .006, 0, 1)                                            # cut dead: 6 ms, short enough to startle and too long to click
    whole = put(silence(1.25), out, 0)
    return put(whole, pour(.35, (0, .25), (.35, 0), thick=700, coarse=.9), .8, .05)              # one pinch of sand falls, much later


def river_jump():
    """A river runs, a piece of it is missing, and it is further on."""
    long = 1.3
    t = axis(long) / long
    water = rush(long, 300, 900, .9) * .8 + sand(long, .7, .5, .6) * .6
    water += .5 * bubbles(long, 26, 260, 760, .07)
    water *= np.sin(math.pi * np.clip(t, 0, 1)) ** .8
    here, skip = int(SR * .42), int(SR * .055)
    piece = water[here:here + skip] * np.hanning(skip) ** .3
    out = put(silence(1.6), water[:here] * np.clip((here - np.arange(here)) / 200, 0, 1), 0)
    for i in range(4):                                                                 # the same instant, four times
        put(out, piece, .42 + .05 * i, 1.1 - .16 * i)
    rest = water[here + 3 * skip:]
    put(out, rest * np.clip(np.arange(len(rest)) / 300, 0, 1), .64, 1.0)
    put(out, struck(74, .4, 520), .64, .7)
    put(out, glass(520, .5, 10, .3), .64, .35)
    return room(out, .7, .24, 3200)


def shot_sinks(variant):
    """It was flying. Now it is wading."""
    long = (.62, .7, .55)[variant]
    top = (1500, 1250, 1750)[variant]
    t = axis(long)
    f = top * 2 ** (-2.3 * (1 - np.exp(-t * 7)))
    whistle = (np.sin(TAU * np.cumsum(f) / SR) + .3 * np.sin(TAU * 2.01 * np.cumsum(f) / SR)) * np.exp(-t * 5.5) * np.minimum(1, t / .006)
    out = put(silence(long + .1), whistle, 0, .4)
    put(out, rush(long, top * 1.8, 260) * np.exp(-t * 4) * np.minimum(1, t / .008), 0, .6)
    put(out, sand(long, np.sin(math.pi * np.clip(t / long, 0, 1)) ** .8, .5, 1.0, 3000) * np.sin(math.pi * t / long), .02, .55)
    return room(out, .35, .14, 3200)


def obsolete():
    """The same note three times: clear, dull, and then only sand."""
    out = put(silence(1.6), glass(784, .8, 7), 0, .85)
    put(out, S.steel((1175, 1762, 2630), .4, 0, 11), 0, .3)
    put(out, glass(765, .5, 9, .35), .3, .95)
    put(out, sand(.2, np.exp(-axis(.2) * 18), .8, .9, 4600), .3, .35)
    put(out, packed(92, .4), .62, 1.0)
    put(out, wood(380, .14), .62, .5)
    put(out, pour(.8, (0, .7), (.25, .35), (.8, 0)), .64, .45)
    return room(out, .45, .16, 4200)


# ------------------------------------------------------------------ entropy, One Way, the ash

def one_way(variant):
    """No."""
    pitch = (1.0, .91, 1.08)[variant]
    out = put(silence(.5), packed(104 * pitch, .3), 0, .8)
    put(out, glass(610 * pitch, .3, 11, .55), .004, .8)
    t = axis(.24)
    put(out, through(pulses(300 * pitch * 2 ** (-1.1 * t / .24), 1.3), (330, 130, 1), (700, 180, .4)) * np.exp(-t * 14) * np.minimum(1, t / .006), 0, .4)
    return room(out, .25, .1, 2200)


def ash_step(variant):
    """A pinch of ground lets go."""
    long = (.16, .2, .13)[variant]
    t = axis(long)
    out = sand(long, np.exp(-t * 22), .7, .7, 5200) * np.minimum(1, t / .006)
    out += .5 * noise(long, 180, (900, 720, 1100)[variant]) * np.exp(-t * 34) * np.minimum(1, t / .004)
    return put(silence(long + .02), settled(out, .7), 0)


def ash_fire_out():
    """A flame gets a handful of ash on its head."""
    seconds = 1.0
    t = axis(seconds)
    flame = noise(seconds, 140, 1300) * (.5 + .5 * np.clip(wander(seconds, 28) + .3, 0, 1)) * np.clip((.24 - t) / .1, 0, 1)
    out = put(silence(seconds), flame, 0, .6)
    put(out, packed(120, .25), .14, .45)
    hiss = noise(.75, 2400, 9000) * np.exp(-axis(.75) * 6.5) * np.minimum(1, axis(.75) / .02)
    put(out, hiss, .16, .55)
    put(out, pour(.6, (0, 1), (.2, .4), (.6, 0)), .15, .5)
    for _ in range(5):
        put(out, wood(chance(1300, 2600), .04), chance(.2, .7), chance(.05, .16))                      # the last sparks
    return room(out, .3, .1, 4200)


def ash_crumble():
    """What was made up falls down."""
    out = put(silence(1.7), creak(.3, (0, 30), (.3, 64), wooden=((260, 50, 1), (590, 100, .7), (1200, 220, .4))), 0, .4)
    for i in range(6):
        put(out, packed(chance(66, 130), .3), .24 + .1 * i + chance(0, .05), .7 - .08 * i)
    put(out, LAW.grains(1.0, 90, 320, 2600, .018, .5), .24, .8)
    put(out, pour(1.3, (0, .4), (.15, 1), (.6, .5), (1.3, 0), thick=4200, coarse=1.0), .24, .7)
    return room(out, .5, .18, 2700)


# ------------------------------------------------------------------ filed hits, balance

def sheet(seconds, busy=40):
    """A page made of sand: it folds like paper and sheds like a dune."""
    folds = .1 + np.clip(wander(seconds, busy) + .25, 0, 1) ** 1.4
    return (through(noise(seconds, 1500, 9000), (2300, 800, 1), (4700, 1500, .7), floor=.1) * .7 + sand(seconds, folds, 1.0, .7, 4200)) * folds * np.sin(math.pi * axis(seconds) / seconds) ** .6


def filed():
    """The blow is written down, and stamped. Later."""
    out = put(silence(1.3), sheet(.36), 0, .9)
    put(out, packed(112, .3), .34, .9)
    put(out, wood(350, .12), .345, .8)
    put(out, tick(.8, .2), .345, .4)
    put(out, pour(.7, (0, 1), (.1, .5), (.7, 0), coarse=.8), .36, .5)
    put(out, tick(1.0, .1), .72, .28)                                                    # and the time runs
    put(out, tick(.97, .1), .96, .22)
    return room(out, .35, .13, 4200)


def filed_lands():
    """It was only late."""
    out = put(silence(1.5), drawn(.14, thick=5000), 0, .5)
    put(out, hard(struck(62, .7, 620), 2.6), .13, 1.1)
    put(out, wood(260, .18), .13, .8)
    put(out, crack(.25, 1.0, .8), .135, .4)
    put(out, old_bell(hz('G3'), .9, 4, 1.0), .13, .35)
    put(out, pour(1.0, (0, 1), (.2, .5), (1.0, 0), thick=4200), .15, .55)
    return room(out, .5, .18, 3000)


def filed_dropped():
    """The page falls apart, and nobody asks for it again."""
    out = put(silence(1.5), sheet(.3, 60), 0, .7)
    put(out, pour(1.1, (0, .8), (.4, .5), (1.1, 0), coarse=.3), .22, .55)
    put(out, rush(1.0, 600, 2400) * np.sin(math.pi * axis(1.0) / 1.0) ** 2, .25, .35)
    put(out, glass(1175, .8, 6), .5, .22)
    put(out, glass(1568, .7, 6.5), .58, .16)
    return room(out, .7, .24, 5200)


def passed_down():
    """Yours, his, and then lower down: his alone."""
    out = put(silence(1.5), packed(118, .3), 0, .55)
    put(out, wood(420, .12), 0, .4)
    put(out, rush(.42, 1700, 420) * np.sin(math.pi * axis(.42) / .42), .08, .6)
    put(out, pour(.4, (0, .6), (.4, .9)), .08, .35)
    for i in range(4):
        put(out, wood(520 * .86 ** i, .1), .1 + .085 * i, .32 + .06 * i)                              # down the stairs of an office
    put(out, packed(66, .5), .46, 1.0)
    put(out, husk_breath(.35, .1, .9, .4), .5, .35)
    return room(out, .45, .17, 3000)


def levelled(seconds, voices, meets, target):
    """Tones that start apart and come to one, rubbing against each other until they are there; sand runs until it is level."""
    t = axis(seconds)
    ease = 1 - (1 - np.clip(t / meets, 0, 1)) ** 2.2
    shape = np.minimum(1, t / .2) * np.clip((seconds - t) / (seconds - meets), 0, 1) ** 1.3
    out = np.zeros(len(t))
    for start, gain in voices:
        phase = TAU * np.cumsum(start * (target / start) ** ease) / SR + chance(0, TAU)
        out += gain * sum(g * np.sin(phase * r) for r, g in ((1, 1), (2.32, .18), (3.01, .12), (4.25, .05)))        # rubbed glass
    out *= shape * (.85 + .15 * np.sin(TAU * 6.3 * t)) * .3
    runs = np.clip(1 - t / meets, 0, 1) ** .6
    return out + sand(seconds, runs * .8, .8, .5, 3200) * runs * .5


def equilibrium():
    """Two glasses, one full and one empty, find one height."""
    out = put(silence(3.1), levelled(3.0, ((932, .8), (311, 1.0)), 1.5, 523), 0)
    put(out, glass(523, 1.3, 3.5), 1.5, .5)
    put(out, thud(98, 500, .3), 1.5, .3)
    return room(out, 1.0, .32, 3600)


def great_equilibrium():
    """The same for everything that breathes, and for what it carries."""
    out = put(silence(5.4), levelled(5.2, ((1245, .5), (932, .6), (233, .9), (156, 1.0), (698, .5)), 2.6, 440), 0)
    put(out, rush(2.5, 240, 1300) * (axis(2.5) / 2.5) ** 1.5 * np.clip((2.5 - axis(2.5)) / .1, 0, 1), .1, .45)
    put(out, old_bell(hz('A3'), 2.6, 1.3, .4), 2.6, .75)
    put(out, struck(55, .9, 420), 2.6, .6)
    for i, f in enumerate((880, 1320, 1760)):
        put(out, glass(f, 1.8, 2.8), 2.63 + .05 * i, .28)
    put(out, pour(2.2, (0, .9), (.4, .4), (2.2, 0)), 2.62, .35)
    return room(out, 1.6, .38, 3400)


# ------------------------------------------------------------------ saves

def one_virus():
    """Out of someone who was only sick: wet at first, then sand runs off you, then you breathe."""
    out = put(silence(2.7), LAW.stretch(.46, 70, 190, .8), 0, .8)
    put(out, popped(100, 460), .45, 1.2)
    put(out, struck(64, .6, 460), .45, .8)
    put(out, bubbles(.7, 30, 230, 1100, .05, .5), .46, .75)
    seconds = 1.5
    t = axis(seconds) / seconds
    put(out, sand(seconds, np.sin(math.pi * t ** .7) ** 1.2, 1.0, .8, 4200) * np.sin(math.pi * t ** .7), .6, .85)            # the wet turns dry
    put(out, husk_breath(.75, .75, 1.05, .15), 1.15, .75)
    put(out, glass(698, .9, 5), 1.7, .3)
    put(out, tick(.9, .1), 1.7, .4)
    return room(out, .6, .2, 3400)


def self_rises():
    """Sand stands up, and has your weight."""
    out = put(silence(1.7), drawn(.85, thick=4800, coarse=.8), 0, .95)
    put(out, rush(.85, 260, 1700) * (axis(.85) / .85) ** 2, 0, .5)
    put(out, packed(88, .4), .85, .9)
    put(out, husk_breath(.5, .5, 1.05, .4), .95, .4)
    put(out, glass(587, .6, 8, .15), .86, .35)
    return room(out, .5, .18, 3400)


def self_blow():
    """The blow was meant for you. It goes through sand."""
    out = put(silence(1.1), swish(.1, 700, 4200, .95), 0, .5)
    put(out, packed(76, .5), .09, 1.2)
    put(out, noise(.12, 900, 6000) * np.exp(-axis(.12) * 48), .09, .6)
    put(out, glass(988, .4, 14, .2), .1, .35)
    put(out, pour(.85, (0, 1), (.15, .7), (.85, 0), thick=5200, coarse=1.0), .1, .9)
    return room(out, .35, .13, 3600)


def self_crumbles():
    """Nobody needed it. It lies down."""
    out = put(silence(1.6), pour(1.5, (0, .1), (.2, 1), (.7, .5), (1.5, 0), coarse=.6), 0, .8)
    put(out, husk_breath(.8, .2, 1.05, .2), .05, .5)
    put(out, packed(98, .3), .32, .3)
    return room(out, .5, .16, 3600)


def heart_lost():
    """One beat; it has a crack in it now; a piece falls out."""
    out = put(silence(2.0), hard(struck(58, .4, 420), 2), 0, .8)
    put(out, hard(struck(66, .4, 480), 2), .24, .6)
    put(out, crack(.3, 1.0, 1.1), .27, .7)
    put(out, glass(740, .9, 6), .27, .6)
    put(out, glass(698, .7, 7, .1), .52, .4)
    for i, at in enumerate((.86, 1.04, 1.13, 1.18)):
        put(out, glass(2300 - 60 * i, .2, 22), at, .45 * .62 ** i)
    put(out, pour(.8, (0, .5), (.8, 0)), .9, .2)
    return room(out, .8, .26, 4200)


# ------------------------------------------------------------------ the end

def rumbling(seconds, swell):
    """The ground far below: deep, and rough enough that a small speaker has it too."""
    deep = noise(seconds, 34, 110) * (.7 + .3 * wander(seconds, 5))
    rough = noise(seconds, 130, 620) * np.clip(.45 + wander(seconds, 11), .05, 1)
    return hard(deep + .5 * rough, 1.6) * swell


def ragnarok_small():
    """Six seconds in which the floor cannot be trusted."""
    seconds = 6.0
    t = axis(seconds)
    swell = np.clip(t / .8, 0, 1) ** 1.2 * np.clip((seconds - t) / 2.2, 0, 1) ** 1.2
    out = rumbling(seconds, swell) * .8
    put(out, hard(struck(50, 1.2, 380), 2.8), 0, .9)
    put(out, sand(seconds, swell * .8, .8, .8, 3200) * swell, 0, .6)
    put(out, horn_blast((('D2', 1.0), ('Eb3', .35)), 3.4, attack=1.0, release=1.6, fall=1.0), .7, .22)                    # someone else's horn, very far
    for i in range(7):
        put(out, struck(chance(52, 92), .5, 420), .9 + .55 * i + chance(0, .3), chance(.25, .5))
    for i in range(3):
        put(out, crack(.35, 1.0, .5), 1.2 + 1.2 * i + chance(0, .5), .16)
    return room(out, 1.0, .25, 1900)[:int(SR * 6.4)]


def far_horn(notes, seconds, breaks=(), **blown):
    """The horn, a long way off and split along its side. breaks: (time, semitones, length): where the note jumps out of its hand."""
    raw = horn_blast(notes, seconds, **blown)
    speed = np.ones(len(raw))
    t = axis(seconds)
    for at, jump, long in breaks:
        inside = np.clip((t - at) / .012, 0, 1) * np.clip((at + long - t) / .03, 0, 1)
        speed *= 2 ** (jump * inside / 12)
    where = np.cumsum(speed)
    raw = np.interp(np.clip(where * len(raw) / max(len(raw), where[-1]), 0, len(raw) - 1), np.arange(len(raw)), raw)
    env = np.abs(raw)
    env = np.convolve(env, np.ones(882) / 882, 'same')
    split = through(noise(seconds, 700, 6000) * np.maximum(0, np.sin(TAU * 73.4 * t)) ** 4 * env, (1300, 300, 1), (2600, 600, .6))          # the lips of the crack
    return band(raw, 40, 1900) + .18 * split + .04 * noise(seconds, 300, 1800) * env


def horn_begin():
    """The first time it is a call."""
    out = put(silence(5.0), far_horn((('D2', 1.0), ('A2', .6), ('D3', .5)), 3.8, attack=.8, release=1.1, fall=1.0), .05)
    put(out, noise(4.6, 60, 260) * np.sin(math.pi * axis(4.6) / 4.6), 0, .25)
    put(out, pour(4.4, (0, 0), (2.0, .4), (4.4, 0), coarse=.3), .3, .18)
    return room(out, 2.4, .55, 1500)[:int(SR * 5.6)]


def horn_middle():
    """The second time it is a third higher and out of breath: it slips, and finds the note again."""
    out = put(silence(5.0), far_horn((('F2', 1.0), ('C3', .6), ('F3', .5), ('Bb2', .3)), 3.9, ((1.55, 5, .16), (2.3, -2, .3)), attack=.55, release=1.2, fall=1.8), .05)
    put(out, far_horn((('D2', .8), ('G#2', .4)), 3.0, attack=.9, release=1.2, fall=1.2), .9, .45)
    put(out, noise(4.6, 60, 300) * np.sin(math.pi * axis(4.6) / 4.6), 0, .3)
    put(out, pour(4.6, (0, .1), (2.4, .7), (4.6, 0), coarse=.4), .2, .28)
    return room(out, 2.4, .38, 1700)[:int(SR * 5.4)]


def horn_end():
    """The last time it breaks, and what comes out of it is wind."""
    out = put(silence(6.0), far_horn((('D2', 1.0), ('G#2', .6), ('D3', .55), ('Eb3', .3)), 3.05, ((1.3, 4, .12), (1.75, 7, .1), (2.1, -3, .25), (2.55, 6, .3)),
                                     attack=.35, release=.09, fall=0), .05)
    put(out, crack(.6, 1.0, .42), 3.06, .9)                                                 # bronze tears
    put(out, old_bell(hz('D2') * 1.5, 1.9, 1.6, 1.0, 1.4), 3.06, .7)
    put(out, hard(struck(48, .9, 420), 2.6), 3.06, .6)
    t = axis(2.6) / 2.6
    air = through(noise(2.6, 120, 2600), (147, 26, 1), (294, 40, .7), (445, 60, .4), floor=.12)                      # breath in a broken horn
    put(out, air * np.exp(-t * 2.6) * np.clip(1 - t, 0, 1) * (.7 + .3 * np.clip(wander(2.6, 9) + .5, 0, 1)), 3.12, .55)
    put(out, pour(2.7, (0, .9), (.6, .5), (2.7, 0), coarse=.8), 3.1, .4)
    return room(out, 1.9, .32, 1900)[:int(SR * 6.0)]


def ragnarok_wind():
    """Six seconds that begin where they end: wind over a country of ash. Everything in it turns a whole number of times."""
    t = axis(LOOP) / LOOP * TAU
    out = silence(LOOP)
    for low, high, gain, turns, start, deep in ((90, 260, .7, 1, .4, .5), (240, 620, 1.0, 2, 1.9, .75), (520, 1300, .8, 3, 3.6, .85), (1100, 2800, .4, 2, 1.6, .92)):
        out += gain * noise(LOOP, low, high) * (1 - deep + deep * (.5 + .5 * np.sin(turns * t + start + .8 * np.sin(t + start))))
    gust = (.5 + .5 * np.sin(2 * t + 1.9 + .8 * np.sin(t + 1.9))) ** 1.5
    for turns, wave, start in ((round(146.8 * LOOP), 9, 0), (round(220.5 * LOOP), 14, 2.0), (round(311 * LOOP), 11, 4.1)):                # it finds a hollow and moans
        moan = np.sin(turns * t + wave * np.sin(t + start) + 3 * np.sin(5 * t))
        out += .16 * moan * gust * (.5 + .5 * np.sin(3 * t + start))
    out += sand(LOOP, .15 + .6 * gust, .8, .5, 2600) * (.35 + .65 * gust) * .5
    return out


def ragnarok_ends():
    """A held breath. Then all the sand there is comes down at once."""
    out = put(silence(6.0), rush(.9, 220, 2600) * (axis(.9) / .9) ** 2.6 * np.clip((.88 - axis(.9)) / .01, 0, 1), 0, .7)
    put(out, drawn(.88, thick=4800), 0, .5)
    put(out, hard(struck(42, 1.7, 340), 3.0), .9, 1.7)
    put(out, old_bell(hz('D3'), 3.2, .9, 1.0, 1.2), .9, 1.0)
    put(out, crack(.7, 1.0, .6), .91, .6)
    put(out, noise(1.8, 90, 1800) * np.exp(-axis(1.8) * 2.8), .9, .8)
    for i in range(8):
        put(out, packed(chance(50, 90), .5), 1.05 + .17 * i + chance(0, .06), .5 - .045 * i)
    put(out, pour(4.4, (0, .5), (.3, 1), (1.8, .6), (4.4, 0), thick=5200, coarse=1.0), .92, .95)
    put(out, shards(2.0, 26, 1500, 4600), 1.0, .22)
    f = 73.4 * 2 ** (-1.0 * axis(3.0) / 3.0)
    put(out, through(pulses(f, 1.2, .08), (170, 80, 1), (360, 120, .5)) * np.exp(-axis(3.0) * 1.1), .9, .5)
    return room(out, 1.8, .36, 1900)


def ragnarok_takes():
    """One ember, and then an outline of ash that does not keep standing."""
    out = put(silence(1.5), noise(.3, 500, 5200) * (axis(.3) / .3) ** 1.6 * np.clip((.3 - axis(.3)) / .012, 0, 1), 0, .5)
    put(out, packed(70, .5), .29, .9)
    put(out, husk_breath(.5, .1, .85, .2), .3, .4)
    put(out, pour(1.1, (0, 1), (.3, .6), (1.1, 0), thick=4600, coarse=.9), .3, .75)
    for _ in range(7):
        put(out, wood(chance(1100, 2400), .04), .3 + chance(0, .6), chance(.08, .25))
    return room(out, .5, .18, 2800)


def ragnarok_stops():
    """The wind goes out of it. Nothing was decided."""
    long = 2.2
    t = axis(long) / long
    out = put(silence(3.2), rush(long, 1300, 130) * (1 - t) ** 1.2 * np.minimum(1, t / .04), 0, .9)
    put(out, rumbling(long, (1 - t) ** 1.6 * np.minimum(1, t / .05)), 0, .5)
    f = 147 * 2 ** (-1.7 * t ** 1.3)
    put(out, through(pulses(f, 1.3, .3), (260, 130, 1), (560, 200, .4)) * (1 - t) ** 1.1 * np.minimum(1, t / .05), 0, .4)
    put(out, pour(2.4, (0, 1), (.8, .4), (2.4, 0)), .02, .5)
    put(out, tick(.7, .5), 2.25, .5)
    return room(out, 1.2, .3, 2200)


# ------------------------------------------------------------------ Certain Death

def certain_ready():
    """A heart; it slows; it stops. In what is left of the sound something very thin is awake."""
    out = silence(3.6)
    for at, loud in ((0, 1.0), (.72, .95), (1.55, .85)):
        put(out, hard(struck(56, .35, 380), 2), at, .85 * loud)
        put(out, hard(struck(66, .3, 420), 2), at + (.2 if at < 1.5 else .24), .6 * loud)                      # the last second beat is late
    t = axis(1.75)
    wire = sum(g * np.sin(TAU * f * t) for f, g in ((1397, 1), (1399.6, .8), (2093, .3)))
    put(out, wire * np.sin(math.pi * t / 1.75) ** 2, 1.85, .085)
    put(out, pour(1.2, (0, 0), (.6, .2), (1.2, 0), coarse=.6), 2.2, .07)
    return room(out, .5, .12, 1500)


def certain_death():
    """No swing before it. It had already happened."""
    out = put(silence(3.0), hard(struck(47, .9, 460), 3.4), 0, 1.5)
    put(out, noise(.1, 300, 5200) * np.exp(-axis(.1) * 55), 0, .8)
    put(out, crack(.3, 1.0, .7), .004, .55)
    put(out, old_bell(hz('Eb3'), 1.6, 2.6, 1.0, 1.5), 0, .5)
    thread = pour(2.3, (0, 0), (.12, .8), (1.4, .3), (2.3, 0), coarse=.4)
    put(out, thread, .3, .5)                                                          # what runs out now does not stop
    put(out, tick(.62, .3), 1.05, .4)
    put(out, tick(.55, .5), 1.9, .28)
    return room(out, .5, .14, 1500)


# ------------------------------------------------------------------ prices

def slow_start():
    """The sand is damp and will not run yet."""
    out = put(silence(1.3), glass(440, .5, 9, .6), 0, .8)
    put(out, packed(90, .35), 0, .45)
    for i, at in enumerate((.12, .3, .56)):
        put(out, sand(.16, np.exp(-axis(.16) * 16), .3, 1.0, 3200) * np.minimum(1, axis(.16) / .01), at, .55 - .1 * i)                   # a clump, another
    return room(out, .4, .15, 2400)


def slow_over():
    """And now it runs."""
    out = put(silence(1.5), tick(1.0), 0, .6)
    put(out, pour(1.1, (0, .1), (.12, .9), (.6, .5), (1.1, 0), coarse=.4), .03, .7)
    put(out, glass(880, .9, 6), .1, .4)
    put(out, glass(1318, .8, 6.5), .2, .32)
    return room(out, .5, .18, 5200)


def ages():
    """A dry breath that was a longer one last year."""
    out = put(silence(1.9), husk_breath(1.25, .38, .92, .6), 0, 1.0)
    put(out, creak(.22, (0, 20), (.22, 10), wooden=((340, 50, 1), (820, 120, .6), (1600, 260, .3))), .8, .22)
    put(out, pour(1.0, (0, .4), (1.0, 0), coarse=.8), .75, .3)
    put(out, tick(.75, .5), 1.3, .25)
    return room(out, .4, .14, 3000)


def no_healing():
    """A warm note begins, and is wiped off the glass."""
    out = silence(1.0)
    t = axis(.42)
    for f, g in ((523, 1), (659, .7), (784, .5)):
        bend = 2 ** (-3.2 * np.clip((t - .14) / .28, 0, 1) ** 1.5 / 12)
        put(out, np.sin(TAU * np.cumsum(f * bend) / SR) * np.minimum(1, t / .02) * np.clip((.42 - t) / .26, 0, 1), 0, .3 * g)
    put(out, sand(.32, np.sin(math.pi * axis(.32) / .32), .7, .8, 4200) * np.sin(math.pi * axis(.32) / .32), .14, .6)
    put(out, glass(494, .25, 14, .6), .36, .6)
    return room(out, .3, .11, 2800)


def spoils():
    """In the bag something goes soft, then dry."""
    out = put(silence(1.2), bubbles(.4, 11, 210, 640, .06, .7), 0, .7)
    put(out, popped(140, 330), .06, .35)
    t = axis(.35)
    put(out, through(noise(.35, 250, 2600) * (.4 + .6 * np.sin(math.pi * 17 * t) ** 2), (480, 140, 1), (1150, 260, .5)) * np.sin(math.pi * t / .35), .08, .4)
    put(out, LAW.grains(.7, 60, 900, 5200, .010, .6), .32, .7)
    put(out, pour(.6, (0, .6), (.6, 0)), .36, .3)
    return room(out, .25, .1, 2800)


def rested():
    """Morning. The glass is warm from the sun, and for once the sand lies still."""
    seconds = 4.2
    out = silence(seconds)
    for i, (note, loud) in enumerate((('G3', .7), ('D4', .7), ('G4', .65), ('B4', .6), ('D5', .4))):
        d = seconds - .12 * i
        t = axis(d)
        f = hz(note)
        rub = sum(g * np.sin(TAU * f * r * t + chance(0, TAU)) for r, g in ((1, 1), (1.0021, .6), (2, .22), (3, .06)))
        put(out, rub * np.clip(t / .7, 0, 1) ** 1.5 * np.clip((d - t) / 2.2, 0, 1) ** 1.6, .12 * i, .16 * loud)
    for i, note in enumerate(('G5', 'B5', 'D6')):
        put(out, S.bead(hz(note), 1.6, 3.0), .9 + .22 * i, .10)
    put(out, breath(2.2, 260, 2400, .45), .2, .16)                                               # someone sleeps well
    for at in (.5, 1.45, 2.4):
        put(out, thud(62, 260, .3), at, .22)
        put(out, thud(70, 260, .3), at + .22, .14)
    put(out, pour(1.4, (0, .35), (1.4, 0), coarse=.2), 0, .15)
    return room(out, 1.4, .35, 3000)


# ------------------------------------------------------------------ the files

def several(make, count):
    return tuple((lambda i=i: make(i)) for i in range(count))


SOUNDS = {
    'glass_cracks': (glass_cracks,), 'glass_mends': (glass_mends,), 'mending': (mending,), 'mending_breaks': (mending_breaks,),
    'hour_noon': (hour_noon,), 'hour_dusk': (hour_dusk,), 'hour_midnight': (hour_midnight,), 'hours_end': (hours_end,),
    'sand_catch': several(sand_catch, 3), 'sand_wind': several(sand_wind, 3), 'sand_changes': (sand_changes,), 'outbreak': (outbreak,),
    'collapse': (collapse,), 'hollowed': (hollowed,), 'husk_rises': (husk_rises,), 'husk_crumbles': (husk_crumbles,),
    'long_slow': (long_slow,), 'long_rust': (long_rust,), 'long_age': (long_age,), 'no_outcome': (no_outcome,), 'river_jump': (river_jump,),
    'shot_sinks': several(shot_sinks, 3), 'obsolete': (obsolete,),
    'one_way': several(one_way, 3), 'ash_step': several(ash_step, 3), 'ash_fire_out': (ash_fire_out,), 'ash_crumble': (ash_crumble,),
    'filed': (filed,), 'filed_lands': (filed_lands,), 'filed_dropped': (filed_dropped,), 'passed_down': (passed_down,),
    'equilibrium': (equilibrium,), 'great_equilibrium': (great_equilibrium,),
    'one_virus': (one_virus,), 'self_rises': (self_rises,), 'self_blow': (self_blow,), 'self_crumbles': (self_crumbles,), 'heart_lost': (heart_lost,),
    'ragnarok_small': (ragnarok_small,), 'horn_begin': (horn_begin,), 'horn_middle': (horn_middle,), 'horn_end': (horn_end,),
    'ragnarok_wind': (ragnarok_wind,), 'ragnarok_ends': (ragnarok_ends,), 'ragnarok_takes': (ragnarok_takes,), 'ragnarok_stops': (ragnarok_stops,),
    'certain_ready': (certain_ready,), 'certain_death': (certain_death,),
    'slow_start': (slow_start,), 'slow_over': (slow_over,), 'ages': (ages,), 'no_healing': (no_healing,), 'spoils': (spoils,), 'rested': (rested,),
}

SUBTITLES = {
    'glass_cracks': 'An hourglass bursts', 'glass_mends': 'Glass rings whole again', 'mending': 'Pieces of glass drift together',
    'mending_breaks': 'Pieces of glass drop', 'hour_noon': 'A cracked bell tolls once', 'hour_dusk': 'A cracked bell tolls twice',
    'hour_midnight': 'A cracked bell tolls three times', 'hours_end': 'The sand comes to rest',
    'sand_catch': 'Someone breathes in sand', 'sand_wind': 'Sand rides the wind', 'sand_changes': 'The sand changes', 'outbreak': 'A disease breaks out',
    'collapse': 'A pack turns on itself', 'hollowed': 'Sand fills something hollow', 'husk_rises': 'A husk gets up', 'husk_crumbles': 'A husk crumbles',
    'long_slow': 'Sand gets into a clock', 'long_rust': 'Iron rusts through', 'long_age': 'A clock runs out', 'no_outcome': 'Something does not happen',
    'river_jump': 'Time skips', 'shot_sinks': 'A shot loses its speed', 'obsolete': 'Something stops working',
    'one_way': 'There is no way back', 'ash_step': 'Ground turns to ash', 'ash_fire_out': 'Ash smothers a fire', 'ash_crumble': 'Something falls to ash',
    'filed': 'A blow is filed', 'filed_lands': 'A late blow lands', 'filed_dropped': 'A file falls apart', 'passed_down': 'A blow is passed down',
    'equilibrium': 'Two glasses level out', 'great_equilibrium': 'Everything levels out',
    'one_virus': 'Someone stands up out of the sick', 'self_rises': 'Sand takes a shape', 'self_blow': 'A blow goes through sand',
    'self_crumbles': 'A shape of sand lies down', 'heart_lost': 'A heart cracks',
    'ragnarok_small': 'The ground rumbles', 'horn_begin': 'A cracked horn calls', 'horn_middle': 'The cracked horn calls again', 'horn_end': 'A great horn breaks',
    'ragnarok_wind': 'Wind over ash', 'ragnarok_ends': 'All the sand comes down', 'ragnarok_takes': 'Someone turns to ash', 'ragnarok_stops': 'The wind dies',
    'certain_ready': 'A heartbeat stops', 'certain_death': 'A certain blow lands',
    'slow_start': 'Damp sand sticks', 'slow_over': 'Sand runs free', 'ages': 'A dry breath', 'no_healing': 'A warm note is wiped away',
    'spoils': 'Food rots', 'rested': 'A quiet morning',
}

QUIET = {'mending': 7, 'mending_breaks': 2, 'hours_end': 4, 'sand_catch': 7, 'sand_wind': 5, 'sand_changes': 1, 'husk_crumbles': 2, 'long_slow': 3,
         'long_rust': 3, 'long_age': 2, 'no_outcome': 2, 'shot_sinks': 5, 'one_way': 4, 'ash_step': 11, 'ash_fire_out': 5, 'ash_crumble': 2, 'filed': 2, 'filed_dropped': 4,
         'passed_down': 1, 'self_crumbles': 4, 'heart_lost': 1, 'ragnarok_wind': 6, 'ragnarok_takes': 2, 'ragnarok_stops': 1, 'certain_ready': 2,
         'slow_start': 6, 'slow_over': 5, 'ages': 5, 'no_healing': 5, 'spoils': 6, 'rested': 3}                  # dB below the middle of the mod's sounds
LOUD = {'glass_cracks': 1, 'hour_midnight': 1, 'horn_begin': 1, 'horn_middle': 1, 'horn_end': 2, 'ragnarok_ends': 2, 'certain_death': 1}       # dB above it
PRESSED = {'certain_death': .4, 'ragnarok_ends': .3, 'ragnarok_small': .25, 'ragnarok_takes': .3, 'filed_lands': .35, 'filed': .3, 'hollowed': .3,
           'self_rises': .3, 'self_blow': .3, 'husk_rises': .3, 'collapse': .2, 'outbreak': .2, 'hour_noon': .15, 'hour_dusk': .15, 'long_slow': .3,
           'sand_catch': .4, 'slow_start': .35, 'slow_over': .3, 'spoils': .3, 'one_way': .3}                            # how much the quiet parts are lifted
LOOPS = {'ragnarok_wind'}                                                        # no fades, no trimming: the end meets the start


def finished(name, sound):
    quieter = QUIET.get(name, 0) - LOUD.get(name, 0)
    if name in PRESSED:
        sound = pressed(sound, PRESSED[name])
    if name in LOOPS:
        sound = sound * S.LOUDNESS * 10 ** (-quieter / 20) / S.loudness(sound)
        return sound * min(1, S.PEAK / np.max(np.abs(sound)))
    return S.finish(sound, quieter)


def main(assets, only=None):
    folder = os.path.join(assets, 'sounds/last_hourglass')
    os.makedirs(folder, exist_ok=True)
    events, lang = {}, {}
    for number, (name, makers) in enumerate(SOUNDS.items()):
        files = []
        for i, make in enumerate(makers):
            file = name if len(makers) == 1 else f'{name}_{i + 1}'
            files.append({'name': f'circle_of_inevitability:last_hourglass/{file}'})
            if only and name not in only:
                continue
            S.RNG = np.random.default_rng(120000 + number * 10 + i)                              # the same every time it is made
            samples = finished(name, make())
            subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 's16le', '-ar', str(SR), '-ac', '1', '-i', 'pipe:0', '-c:a', 'libvorbis',
                            '-q:a', '4', '-map_metadata', '-1', '-fflags', '+bitexact', os.path.join(folder, file + '.ogg')],
                           input=np.asarray(samples * 32767, dtype='<i2').tobytes(), check=True)
            S.told(file, samples)
        key = f'subtitles.circle_of_inevitability.last_hourglass.{name}'
        events['last_hourglass.' + name] = {'subtitle': key, 'sounds': files}
        lang[key] = SUBTITLES[name]
    # read and written back at once: others write these two files too
    for path, new, near, ascii_, end in ((os.path.join(assets, 'sounds.json'), events, 'chaos_mist.', True, ''),
                                         (os.path.join(assets, 'lang/en_us.json'), lang, 'subtitles.circle_of_inevitability.chaos_mist.', False, '\n')):
        with open(path, encoding='utf-8') as f:
            data = json.load(f)
        with open(path, 'w', encoding='utf-8') as f:
            f.write(json.dumps(LAW.add_after(data, new, near), indent=2, ensure_ascii=ascii_) + end)


if __name__ == '__main__':
    args = sys.argv[1:]
    only = None
    if '--only' in args:
        i = args.index('--only')
        only = set(args[i + 1].split(','))
        args = args[:i] + args[i + 2:]
    main(args[0], only)
