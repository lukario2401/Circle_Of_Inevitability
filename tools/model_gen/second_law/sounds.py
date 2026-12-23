"""Synthesizes the Second Law Pathway's sounds and writes its events into sounds.json and their subtitles into the language
file.

python3 tools/model_gen/second_law/sounds.py src/main/resources/assets/circle_of_inevitability [--only a,b]

Bodies, offices and decay instead of music: a throat (cough, speech, a crowd of murmurs), wet bubbles, skin that stretches,
wood and rust that stick and slip, paper, crumbling, water that keeps time, one horn. The workbench under it (noise, rooms,
beads, levels) is ../blade_of_fate/sounds.py. Needs numpy and ffmpeg (with libvorbis). The .ogg files go to
sounds/second_law/, mono 44.1 kHz. The same names are in sounds/ModSounds.java (SECOND_LAW): a new one here needs its name
there too. It prints of each its length, peak, loudness and where its middle frequency lies. Moments that something on
screen should meet: certain_death strikes at 1.0 s, denied tears at 0.22 s, collapse falls at 1.9 s, divide pops at 0.8 s.
"""
import json
import math
import os
import subprocess
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from art import fate  # noqa: E402

S = fate('sounds')
SR, TAU = S.SR, S.TAU
axis, bead, bell, boom, breath, hz, noise, put, room, silence, snap_, steel, swish, thud, wander, wood = (
    S.axis, S.bead, S.bell, S.boom, S.breath, S.hz, S.noise, S.put, S.room, S.silence, S.snap_, S.steel, S.swish, S.thud, S.wander, S.wood)


def chance(low=0.0, high=1.0):
    return S.RNG.uniform(low, high)


# ------------------------------------------------------------------ what everything here is made of

def through(sound, *peaks, floor=.02):
    """Heard through something with these resonances: (frequency, width, gain)."""
    f = np.fft.rfftfreq(len(sound), 1 / SR)
    shape = floor + sum(g / (1 + ((f - c) / w) ** 2) for c, w, g in peaks)
    out = np.fft.irfft(np.fft.rfft(sound) * shape, len(sound))
    return out / max(1e-9, np.max(np.abs(out)))


def pulses(freq, tilt=1.0, rough=.0):
    """A buzz whose pitch follows freq (one value for every sample): a throat, a horn, wood that sticks and slips."""
    n = len(freq)
    if rough:
        freq = freq * 2 ** (rough * np.interp(np.arange(n), np.linspace(0, n, max(4, n // 180)), S.RNG.normal(0, 1, max(4, n // 180))) / 12)
    phase = TAU * np.cumsum(freq) / SR
    top = int(min(60, 9000 / max(20, np.max(freq))))
    out = sum(np.sin(phase * k + k * k * .3) / k ** tilt for k in range(1, max(2, top) + 1))
    return out / np.max(np.abs(out))


def line(seconds, *points):
    """A value for every sample through (time, value)."""
    return np.interp(axis(seconds), [p[0] for p in points], [p[1] for p in points])


def bubbles(seconds, count, low=260, high=1100, long=.045, ends=1.0):
    """Wet: many small bubbles that open. ends < 1: they thin out."""
    out = silence(seconds)
    for _ in range(count):
        d = long * chance(.5, 1.5)
        t = axis(d)
        f0 = low * (high / low) ** chance()
        put(out, np.sin(TAU * np.cumsum(f0 * (1 + .9 * (t / d) ** 2)) / SR) * np.exp(-t * 4.5 / d) * np.minimum(1, t / .0015),
            chance() ** (1 / ends) * max(.001, seconds - d), chance(.25, 1))
    return out


def grains(seconds, count, low=700, high=5200, size=.012, ends=1.0):
    """Dry: many small crumbs. ends < 1: they thin out."""
    out = silence(seconds)
    for _ in range(count):
        d = size * chance(.4, 2.2)
        c = low * (high / low) ** chance()
        t = axis(d)
        put(out, noise(d, c * .6, c * 1.7) * np.exp(-t * 5 / d), chance() ** (1 / ends) * max(.001, seconds - d), chance() ** 2 + .08)
    return out


def creak(seconds, *rate, wooden=((410, 60, 1), (930, 110, .8), (1750, 240, .5), (2900, 500, .2))):
    """Old wood (or a hinge) that sticks and slips; rate: (time, slips a second)."""
    f = line(seconds, *rate) * (1 + .22 * wander(seconds, 14))
    phase = np.cumsum(np.maximum(f, 4)) / SR
    slip = np.exp(-(phase % 1) * 9) * (.6 + .4 * S.RNG.random(int(phase[-1]) + 2)[phase.astype(int)])
    return through(slip * noise(seconds, 200, 7000), *wooden)


def stretch(seconds, start, end, wet=.5):
    """Skin pulled until it is thin."""
    t = axis(seconds) / seconds
    f = start * (end / start) ** (t ** 1.6) * (1 + .05 * wander(seconds, 24))
    skin = pulses(f, 1.1, .5) * (.55 + .45 * np.clip(wander(seconds, 30) + .4, 0, 1))
    body = through(skin + .25 * noise(seconds, 300, 2600), (330, 90, 1), (760, 160, .7), (1500, 380, .3))
    return body * t ** .7 + wet * bubbles(seconds, int(38 * seconds), 300, 900) * t


def popped(low=170, high=520):
    """It gives: a wet pop."""
    t = axis(.22)
    out = np.sin(TAU * np.cumsum(low + (high - low) * np.exp(-t * 55)) / SR) * np.exp(-t * 26) * np.minimum(1, t / .0008)
    return out + .55 * noise(.22, 300, 4200) * np.exp(-t * 75)


def murmur(seconds, pitch, stops, air=.25):
    """Someone talks in the next room, no word of it clear, until the time `stops`."""
    out, at = silence(seconds), chance(0, .1)
    while at < stops:
        d = chance(.09, .24)
        first, second = chance(300, 720), chance(850, 1900)
        t = axis(d)
        f = pitch * 2 ** ((chance(-2, 2.5) + chance(-2, 1) * t / d) / 12)
        syllable = pulses(f * np.ones(len(t)), .95, .25) + air * noise(d, 300, 5000)
        put(out, through(syllable, (first, 80, 1), (second, 130, .55), (2500, 300, .18)) * np.sin(math.pi * np.clip(t / d, 0, 1)) ** .6, at, chance(.6, 1))
        at += d * chance(.85, 1.1) + (chance(.1, .25) if chance() < .16 else 0)
    return out


def buzz(seconds, pitch, near):
    """A fly whose distance is near(t) 0..1."""
    t = axis(seconds)
    f = pitch * (1 + .035 * np.sin(TAU * 3 * t / seconds * 2 + pitch) + .02 * np.sin(TAU * 13 * t / seconds + 2 * pitch) + .06 * (near - .5))
    turns = round(np.sum(f) / SR)                                         # a whole number of beats: the end meets the start
    phase = TAU * np.cumsum(f * turns / (np.sum(f) / SR)) / SR
    wings = sum(np.sin(phase * k + k * k * .9) / k ** (1.7 - .7 * near.mean()) for k in range(1, 15))
    return wings / np.max(np.abs(wings)) * near ** 2


def coughed(pitch, loud=1.0, long=.34, wet=.5):
    """One cough: the burst, the rush behind it, the voice that ends it."""
    t = axis(long)
    burst = noise(long, 250, 5200) * np.exp(-t * 95) * np.minimum(1, t / .0012)
    rush = noise(long, 300, 4200) * np.exp(-t * 16) * np.minimum(1, t / .006)
    voice = pulses(line(long, (0, pitch * 1.25), (.05, pitch * 1.35), (long, pitch * .72)), .8, 1.3) * np.exp(-((t - .085) / .075) ** 2)
    out = through(burst * 3.2 + rush * .62 + voice * .7, (640, 130, 1), (1180, 190, .85), (2550, 420, .5), (3700, 700, .2), floor=.05)
    return (out + wet * .5 * bubbles(long, 12, 320, 1000, .03) * np.exp(-t * 6)) * loud


def struck(low, seconds, dull):
    """A blow with nothing behind it that could ring."""
    t = axis(seconds)
    return (boom(low, seconds, 6) * .7 + thud(low * 1.9, dull, seconds) * .8 + boom(low * 3.1, seconds, 17) * .55
            + .45 * through(noise(seconds, 90, dull * 2.2), (dull * .7, dull * .6, 1)) * np.exp(-t * 21))


def hard(sound, drive=3.0):
    """Pressed flat: a deep blow gets the overtones a small speaker can play."""
    return np.tanh(sound / np.max(np.abs(sound)) * drive) / math.tanh(drive)


def horn_blast(notes, seconds, loud=1.0, attack=.35, release=.8, fall=0.0):
    """A horn as long as a street: the harder it is blown, the more of its upper partials wake."""
    t = axis(seconds)
    swell = np.clip(t / attack, 0, 1) ** 1.4 * (.72 + .28 * np.clip(t / seconds * 1.4, 0, 1)) * np.clip((seconds - t) / release, 0, 1) ** 1.3
    out = np.zeros(len(t))
    for note, gain in notes:
        for detune in (-.07, .05):
            bend = -1.6 * np.exp(-t / .09) + detune + .05 * wander(seconds, 4) - fall * np.clip((t - seconds + release) / release, 0, 1) ** 2
            freq = hz(note) * 2 ** (bend / 12)
            phase = TAU * np.cumsum(freq) / SR + chance(0, TAU)
            for k in range(1, int(min(34, 5200 / hz(note))) + 1):
                lift = 1 / (1 + ((k * hz(note) - 430) / 420) ** 2) + .25                                  # the bell of it
                out += gain * np.sin(phase * k + k * .4) * swell ** (1 + .13 * k) * lift / k ** .35
    out /= np.max(np.abs(out))
    rattle = 1 + .10 * np.sin(TAU * np.cumsum(27 + 3 * wander(seconds, 3)) / SR) * swell
    return (np.tanh(out * 1.7) * rattle + .05 * noise(seconds, 400, 3800) * swell) * loud


# ------------------------------------------------------------------ the disease

def cough(variant):
    pitch = (150, 118, 176)[variant]
    out = put(silence((.95, 1.05, .8)[variant]), coughed(pitch, 1.0), 0)
    put(out, coughed(pitch * .94, .8, .38), (.3, .34, .24)[variant])
    if variant == 1:
        put(out, coughed(pitch * .88, .45, .3), .66)
    return room(out, .35, .14, 2600)


def sneeze_spit():
    """Hhk, and out with it."""
    out = silence(.75)
    t = axis(.2)
    rasp = noise(.2, 500, 3200) * (.35 + .65 * np.sin(math.pi * 31 * t) ** 2) * np.sin(math.pi * t / .2) ** .7
    put(out, through(rasp, (820, 200, 1), (1700, 320, .7), floor=.05), 0, .55)
    put(out, bubbles(.2, 9, 300, 700), .02, .3)
    put(out, popped(230, 700), .22, .9)
    t = axis(.17)
    put(out, noise(.17, 1300, 7000) * np.exp(-t * 22) * np.minimum(1, t / .004), .222, .6)
    put(out, swish(.26, 500, 2600, .3), .25, .28)                       # it flies
    put(out, bubbles(.2, 8, 500, 1500, .03), .24, .3)
    return room(out, .3, .12, 3000)


def ulcer_burst():
    """It swells, it gives, it runs."""
    out = put(silence(1.15), stretch(.3, 90, 210, .4), 0, .5)
    put(out, popped(120, 420), .3, 1.2)
    put(out, boom(78, .3, 14), .3, .7)
    t = axis(.35)
    put(out, noise(.35, 400, 3600) * np.exp(-t * 17), .305, .5)
    put(out, bubbles(.7, 34, 280, 1300, .05, .55), .32, .7)
    return room(out, .4, .15, 2600)


def flies():
    """Three seconds that begin where they end."""
    seconds = 3.0
    t = axis(seconds) / seconds * TAU
    out = silence(seconds)
    for pitch, a, b, gain in ((174, 1, .3, 1.0), (207, 1, 3.4, .8), (238, 2, 1.2, .6), (191, 2, 4.6, .55)):
        out += gain * buzz(seconds, pitch, .50 + .42 * np.sin(a * t + b) + .07 * np.sin(5 * t + 2 * b))
    return through(out, (520, 260, .7), (1150, 480, 1), (2600, 1100, .9), floor=.05)


def bed_creak():
    """Someone lies down heavily."""
    out = put(silence(1.35), creak(.42, (0, 26), (.2, 62), (.42, 38)), 0, .8)
    put(out, thud(88, 460, .3), .3, .45)
    put(out, noise(.5, 700, 4200) * np.clip(wander(.5, 26) + .2, 0, 1) * np.sin(math.pi * axis(.5) / .5), .28, .28)     # straw and linen
    put(out, creak(.36, (0, 58), (.36, 21)), .68, .5)
    return room(out, .4, .15, 2600)


def sick():
    """The floor of the stomach goes."""
    seconds = 1.9
    t = axis(seconds)
    swell = np.sin(math.pi * np.clip(t / seconds, 0, 1)) ** 1.5
    out = silence(seconds)
    for note, gain, way in (('D3', 1, -1.3), ('Eb3', .8, .9), ('A3', .5, -1.8), ('D2', .9, -.6)):
        f = hz(note) * 2 ** ((way * t / seconds + .55 * np.sin(TAU * (1.15 * t + .12 * t * t))) / 12)
        out += gain * through(pulses(f, 1.5), (260, 160, 1), (620, 240, .5))
    out = out / np.max(np.abs(out)) * swell
    put(out, bubbles(1.3, 16, 170, 460, .09) * np.sin(math.pi * axis(1.3) / 1.3), .3, .5)
    put(out, breath(1.4, 250, 1300, .55), .25, .2)
    return room(out, .7, .25, 1700)


def crisis():
    """The fever breaks out: a shaking breath, the heart, and everything at once."""
    out = silence(1.9)
    t = axis(.8)
    shake = .4 + .6 * np.sin(math.pi * 9.5 * t) ** 2
    put(out, through(noise(.8, 300, 5000), (700, 160, 1), (1500, 260, .7), floor=.05) * shake * (t / .8) ** 1.2, 0, .6)
    for at, gain in ((.1, .6), (.27, .45), (.48, .8), (.62, .6)):
        put(out, thud(62, 300, .25), at, gain)
    put(out, struck(58, .8, 420), .8, .9)
    put(out, bubbles(.9, 32, 240, 1200, .05, .6), .8, .55)
    swarm = buzz(1.0, 190, np.full(SR, .8)) + buzz(1.0, 226, np.full(SR, .7))
    put(out, swarm * np.sin(math.pi * np.clip(axis(1.0) / 1.0, 0, 1)) ** 1.2, .65, .28)
    f = line(1.0, (0, hz('Eb3')), (1.0, hz('B2')))
    put(out, through(pulses(f, 1.1, .3), (480, 200, 1), (1050, 260, .6)) * np.exp(-axis(1.0) * 3), .8, .4)
    return room(out, .7, .25, 2600)


def cured():
    """A long breath out, and the air is clean."""
    out = put(silence(2.0), through(breath(1.1, 300, 4200, .2), (560, 160, 1), (1250, 260, .5), floor=.08), 0, .5)
    for i, (note, loud) in enumerate((('D5', .5), ('F#5', .45), ('A5', .5), ('D6', .4))):
        put(out, bead(hz(note), 1.4, 3.4), .22 + .085 * i, loud)
    t = axis(.12)
    put(out, np.sin(TAU * np.cumsum(620 + 900 * (t / .12) ** 2) / SR) * np.exp(-t * 32) * np.minimum(1, t / .003), .2, .5)        # a drop of milk
    return room(out, 1.1, .35, 4600)


def sample():
    """Into the vial, cork on, and it is yours."""
    out = silence(1.4)
    for at, f, gain in ((0, 2480, .75), (.075, 2710, .4), (.82, 2560, .6)):
        for ratio, g, d in ((1, 1, 13), (1.51, .5, 18), (2.63, .35, 26), (3.9, .12, 40)):
            t = axis(.6)
            put(out, g * np.sin(TAU * f * ratio * t + chance(0, TAU)) * np.exp(-t * d) * np.minimum(1, t / .0006), at, gain)
    put(out, bubbles(.24, 5, 700, 1500, .05), .14, .5)
    squeak = creak(.2, (0, 170), (.2, 330), wooden=((1150, 130, 1), (2100, 260, .7), (3300, 500, .3)))
    put(out, squeak * np.sin(math.pi * axis(.2) / .2), .42, .5)
    put(out, popped(290, 620), .62, .85)
    return room(out, .45, .18, 6000)


# ------------------------------------------------------------------ the Office

def pressed(pitch=1.0):
    """The stamp comes down on paper on a desk."""
    out = put(silence(.5), wood(330 * pitch, .14), .012, 1.3)
    put(out, thud(118 * pitch, 900, .22), 0, .55)
    put(out, wood(690 * pitch, .1), 0, .5)
    t = axis(.05)
    put(out, noise(.05, 1400, 7000) * np.exp(-t * 90), 0, .9)
    peel = noise(.09, 900, 4600) * np.linspace(0, 1, int(SR * .09)) ** 2                                     # the rubber lets go of the ink
    put(out, peel, .17, .16)
    put(out, wood(520 * pitch, .08), .262, .16)
    return out


def stamp(variant):
    return room(pressed((1.0, .9)[variant]), .3, .13, 3200)


def rustle(seconds, busy=46):
    t = axis(seconds) / seconds
    folds = .12 + np.clip(wander(seconds, busy) + .3, 0, 1) ** 1.3
    return through(noise(seconds, 1500, 10000), (2600, 900, 1), (5200, 1600, .8), floor=.1) * folds * np.sin(math.pi * t) ** .6


def paper(variant):
    out = put(silence(.75), rustle((.42, .3)[variant]), 0, 1)
    put(out, rustle((.22, .34)[variant], 70), (.38, .3)[variant], .6)
    return room(out, .22, .1, 7000)


def tear(seconds):
    f = line(seconds, (0, 90), (seconds * .7, 260), (seconds, 340))
    teeth = np.exp(-(np.cumsum(f) / SR % 1) * 5)
    t = axis(seconds) / seconds
    return through(noise(seconds, 900, 10000) * (.25 + teeth), (2200, 900, 1), (4800, 1800, .9), floor=.12) * np.clip(t / .06, 0, 1) * (.6 + .4 * t) * np.clip((1 - t) / .06, 0, 1)


def denied():
    out = put(silence(1.0), pressed(.92), 0, 1.0)
    put(out, tear(.34), .22, .75)
    put(out, rustle(.25, 60), .58, .3)
    return room(out, .35, .14, 5200)


# ------------------------------------------------------------------ corruption

def hollow():
    """Something clicks inside, where there used to be more."""
    out = silence(.6)
    t = axis(.26)
    knock = sum(g * np.sin(TAU * np.cumsum(f * (1 + .35 * np.exp(-t * 60))) / SR) * np.exp(-t * d) for f, g, d in ((196, 1, 21), (318, .6, 30), (742, .3, 46)))
    put(out, knock * np.minimum(1, t / .0015), .05, .9)
    put(out, bubbles(.16, 4, 520, 1000, .05), 0, .6)
    put(out, popped(360, 900), .09, .3)
    put(out, bubbles(.25, 4, 260, 480, .07), .15, .4)
    return room(out, .5, .22, 1900)


def collapse():
    """An office full of voices; they stop, one after another; then the floor."""
    out = silence(3.6)
    for pitch, stops, gain in ((118, 1.55, 1.0), (196, .62, .8), (142, 1.02, .8), (226, .4, .7), (104, .85, .9), (168, 1.25, .7)):
        put(out, murmur(1.75, pitch, stops), 0, .34 * gain)
    put(out, creak(.5, (0, 14), (.5, 44)), 1.5, .5)
    put(out, struck(46, .9, 380), 1.9, 1.1)
    for at, gain in ((1.98, .5), (2.1, .6), (2.28, .35)):
        put(out, thud(chance(70, 110), 520, .3), at, gain)
    put(out, grains(1.3, 90, 400, 3000, .016, .45), 1.92, .6)
    put(out, breath(1.3, 160, 1500, .1), 1.95, .4)
    return room(out, .9, .3, 2100)


# ------------------------------------------------------------------ the body

def rot(variant):
    out = put(silence(.95), grains(.85, (260, 220)[variant], (700, 520)[variant], 4600, .012, .55), 0, 1)
    put(out, noise(.8, 400, 2600) * np.exp(-axis(.8) * 5) * np.clip(wander(.8, 34) + .2, 0, 1), 0, .4)
    put(out, creak(.2, (0, 60), (.2, 24)), .02, .3)
    return room(out, .25, .1, 3000)


def dissolve():
    """A body becomes a hiss."""
    seconds = 1.7
    t = axis(seconds) / seconds
    shape = np.minimum(1, t / .12) * (1 - t) ** .8
    out = through(noise(seconds, 1600, 9000), (3200, 1200, 1), (6000, 2200, .7), floor=.05) * shape * (.6 + .4 * np.clip(wander(seconds, 40) + .5, 0, 1)) * .55
    for pitch in (182, 214, 251, 163):
        put(out, buzz(seconds, pitch * chance(.96, 1.05), np.clip(shape * chance(.7, 1.1), .02, 1)) * shape, 0, .28)
    put(out, grains(1.0, 120, 1500, 7000, .006, .7), .02, .4)
    put(out, popped(150, 380), 0, .5)
    return room(out, .5, .2, 5000)


def divide():
    """It is pulled long, and there are two."""
    out = put(silence(1.5), stretch(.8, 62, 230, .6), 0, .8)
    put(out, popped(110, 560), .8, 1.3)
    put(out, boom(70, .3, 13), .8, .6)
    put(out, bubbles(.55, 20, 240, 900, .06, .5), .82, .6)
    put(out, thud(84, 400, .3), 1.02, .5)                                     # the second one lands
    return room(out, .45, .16, 2300)


def light_burst():
    """It comes apart into lances."""
    out = silence(1.7)
    t = axis(.26)
    put(out, (steel((1180, 1770, 2655), .26, .5) * .5 + noise(.26, 1500, 9000) * .5) * (t / .26) ** 2.4, 0, .8)
    t = axis(.7)
    put(out, noise(.7, 1200, 11000) * np.exp(-t * 9) * np.minimum(1, t / .001), .26, .9)
    put(out, boom(92, .5, 9), .26, .8)
    for i in range(12):
        put(out, swish(.3, 2200 + 260 * i, 9000, .12), .26 + .012 * i, .12)
        put(out, bead(1500 * 2 ** (chance(0, 22) / 12), .8, 7), .265 + .02 * i, .13)
    return room(out, .9, .3, 7500)


# ------------------------------------------------------------------ decay and doom

def decline():
    """A beam gives under its years, and the dust comes down."""
    out = put(silence(3.4), creak(1.25, (0, 9), (.5, 24), (.8, 15), (1.25, 42), wooden=((210, 40, 1), (470, 70, .9), (960, 130, .5), (1900, 320, .22))), 0, 1.0)
    put(out, wood(240, .2), 1.24, .9)
    put(out, thud(58, 300, .5), 1.24, .7)
    put(out, grains(1.9, 150, 900, 5200, .008, .5), 1.28, .55)
    t = axis(2.1)
    put(out, noise(2.1, 1400, 6200) * np.exp(-t * 2.2) * np.minimum(1, t / .12), 1.27, .2)
    f = line(3.2, (0, 74), (3.2, 61))
    put(out, through(pulses(f, 1.4, .1), (160, 80, 1), (330, 120, .4)) * np.sin(math.pi * np.clip(axis(3.2) / 3.2, 0, 1)), 0, .42)
    return room(out, .9, .28, 2200)


def certain_death():
    """One second in which everything is drawn in. Then it is over."""
    out = silence(2.3)
    t = axis(1.0)
    x = t / 1.0
    f = 220 * 2 ** (-1.9 * x)
    put(out, through(pulses(f, 1.0, .15) + pulses(f * 1.059, 1.0, .15), (300, 180, 1), (760, 260, .5)) * x ** 2.2 * np.clip((.985 - x) / .02, 0, 1), 0, .75)
    put(out, noise(1.0, 180, 2600) * x ** 3.2 * np.clip((.985 - x) / .02, 0, 1), 0, .6)
    for i in range(5):
        put(out, thud(70 - 4 * i, 260, .16), .2 + .17 * i, .12 + .05 * i)
    put(out, hard(struck(46, .9, 420), 3.6), 1.0, 1.5)
    t = axis(.09)
    put(out, noise(.09, 200, 2400) * np.exp(-t * 60), 1.0, .8)
    return room(out, .35, .10, 700)                                             # a dead room


def sure_hit():
    """A lash as thin as a wire."""
    out = put(silence(.8), swish(.13, 1500, 8000, .93), 0, .6)
    put(out, noise(.12, 2200, 12000) * np.exp(-axis(.12) * 75), .125, 1.1)
    t = axis(.45)
    put(out, np.sin(TAU * np.cumsum(760 + 2600 * np.exp(-t * 34)) / SR) * np.exp(-t * 15), .125, .6)
    put(out, steel((1865, 2797, 4190), .5, -.05, 9), .13, .35)
    put(out, thud(150, 1200, .2), .125, .45)
    return room(out, .45, .16, 6000)


def heartbeat():
    """Not yours."""
    out = silence(1.05)
    for at, low, gain in ((0, 54, 1.0), (.235, 62, .68)):
        t = axis(.4)
        put(out, boom(low, .4, 11), at, gain * .7)
        put(out, thud(low * 1.9, 340, .3), at, gain * .75)
        put(out, through(pulses(low * 2.6 * np.exp(-t * 2), 1.2), (170, 70, 1), (320, 90, .5)) * np.exp(-t * 13) * np.minimum(1, t / .008), at, gain * 1.1)
    return room(hard(out, 2.6), .7, .25, 700)


def hand_opens():
    """Something as wide as the sky unfolds."""
    out = silence(3.0)
    put(out, stretch(.9, 38, 96, .25), 0, .7)
    for i in range(4):
        put(out, creak(.16, (0, 40 + 8 * i), (.16, 22), wooden=((240, 50, 1), (560, 90, .6), (1200, 220, .3))), .16 + .2 * i, .5)            # its joints
    t = axis(2.5)
    swell = np.minimum(1, t / .55) ** 1.6 * np.exp(-np.maximum(0, t - .7) * 1.5)
    chord = sum(g * through(pulses(hz(n) * 2 ** (.06 * wander(2.5, 3) / 12), 1.1), (340, 120, 1), (820, 150, .6), (2400, 420, .2))
                for n, g in (('D2', 1), ('G#2', .8), ('D3', .7), ('Eb3', .6), ('A3', .35)))
    put(out, chord * swell, .35, .33)
    put(out, noise(2.5, 120, 1500) * swell, .35, .42)
    put(out, struck(44, .9, 300), .92, .8)
    return room(out, 1.4, .4, 1700)


def wither():
    """Green to dry in a breath."""
    out = silence(1.15)
    t = axis(.95) / .95
    put(out, noise(.95, 1300, 7000) * np.clip(wander(.95, 60), 0, 1) * np.sin(math.pi * t ** .7), 0, .7)
    put(out, grains(.95, 85, 1500, 7500, .007, .8), .05, .7)
    f = 420 * 2 ** (-1.6 * axis(.9) / .9)
    put(out, through(pulses(f, 1.3, .2), (420, 160, 1), (900, 240, .5)) * np.sin(math.pi * axis(.9) / .9), 0, .3)
    return room(out, .4, .15, 4200)


def grave_dirt():
    """A fistful of ground torn up, and thrown like shot."""
    out = put(silence(1.15), grains(.3, 60, 250, 2400, .02), 0, 1.0)
    put(out, thud(80, 520, .25), .03, .6)
    put(out, swish(.2, 300, 2600, .8), .2, .6)
    for i in range(7):
        at = .37 + .05 * i + chance(0, .02)
        put(out, swish(.12, 900, 4500, .3), at, .3)
        put(out, thud(chance(90, 150), 900, .16), at + .05, .75 - .05 * i)
        put(out, grains(.12, 9, 500, 3400, .01, .5), at + .05, .5)
    return room(out, .4, .15, 2600)


# ------------------------------------------------------------------ time

def dripped(freq, seconds=.5):
    """A drop into still water: the click, then the bubble under it."""
    t = axis(seconds)
    ring = np.sin(TAU * np.cumsum(freq * (1 + .55 * (1 - np.exp(-t * 24)))) / SR) * np.exp(-t * 17) * np.minimum(1, t / .002)
    out = put(silence(seconds), noise(.02, 2500, 9000) * np.exp(-axis(.02) * 260), 0, .2)
    return put(out, ring[:int(SR * (seconds - .03))], .022, 1.0)


def water_drop(variant):
    return room(dripped((640, 560, 730)[variant]), 1.5, .5, 3600)


def time_shift():
    """The drops change their mind about how long a second is."""
    out, at, gap = silence(2.6), 0.0, .34
    for i in range(9):
        put(out, dripped(560 * 2 ** (i / 12), .4), at, .42)
        at += gap
        gap *= .80
    t = axis(2.3)
    x = t / 2.3
    f = 96 * 2 ** (1.1 * np.sin(math.pi * x) * x)
    put(out, through(pulses(f, 1.3, .1) + .9 * noise(2.3, 120, 1500), (260, 150, 1), (640, 260, .6)) * np.sin(math.pi * x) ** 1.6, 0, .7)
    put(out, breath(1.8, 500, 3400, .75), .2, .2)
    return room(out, 1.3, .42, 2700)


def time_cut():
    """Tick, tick, and the next one is missing."""
    out = put(silence(1.5), dripped(620, .3), 0, .55)
    put(out, dripped(620, .3), .24, .55)
    put(out, steel((2100, 3170, 4760), .5, .12, 7), .42, .55)
    put(out, swish(.16, 2200, 11000, .8), .3, .65)
    put(out, noise(.06, 2500, 12000) * np.exp(-axis(.06) * 90), .43, .8)
    put(out, boom(70, .5, 9), .435, .8)
    return room(out, 1.0, .32, 4600)


# ------------------------------------------------------------------ senescence

def old_age():
    """A clock that slows, and a chest that rattles with it."""
    out, at, gap = silence(3.1), 0.0, .2
    for i in range(8):
        put(out, wood(700 * .915 ** i, .14), at, .85 - .06 * i)
        put(out, wood(1480 * .915 ** i, .06), at, .3)
        at += gap
        gap *= 1.27
    for start, long, gain in ((.25, 1.0, .5), (1.5, 1.35, .42)):
        t = axis(long)
        rattle = .45 + .55 * np.sin(TAU * np.cumsum(line(long, (0, 21), (long, 11))) / SR) ** 2
        put(out, through(noise(long, 300, 3800) * rattle, (520, 130, 1), (1350, 240, .6), floor=.04) * np.sin(math.pi * t / long) ** 1.2, start, gain)
    put(out, creak(.3, (0, 30), (.3, 13)), 2.2, .4)
    return room(out, .8, .25, 2400)


def obsolete():
    """A machine tries once more. Its spring goes."""
    rust = ((520, 60, 1), (1340, 120, .9), (2450, 260, .7), (4100, 600, .3))
    out = put(silence(1.7), creak(.34, (0, 70), (.34, 26), wooden=rust), 0, .75)
    put(out, creak(.3, (0, 55), (.3, 12), wooden=rust), .4, .75)
    t = axis(.8)
    for f, g, d in ((347, 1, 11), (561, .7, 14), (913, .5, 17), (1484, .3, 23)):
        put(out, g * np.sin(TAU * f * (1 - .03 * t) * t) * np.exp(-t * d) * np.minimum(1, t / .001), .74, .5)
    put(out, thud(92, 700, .3), .74, .9)
    spring = np.sin(TAU * np.cumsum(430 + 160 * np.sin(TAU * 23 * t) * np.exp(-t * 6)) / SR) * np.exp(-t * 7)
    put(out, spring, .78, .35)
    put(out, grains(.7, 40, 900, 5000, .012, .5), .78, .5)
    return room(out, .5, .18, 3600)


# ------------------------------------------------------------------ the Second Law

def arrow():
    """A great stroke; its echo tries to run backwards, and may not; what is left goes one way."""
    out = silence(4.0)
    stroke = bell(hz('D2') * 1.5, 1.6) + .8 * bell(hz('D3'), 1.6)
    put(out, stroke, 0, 1.1)
    put(out, struck(55, .8, 400), 0, .9)
    back = stroke[:int(SR * .75)][::-1]
    put(out, back * np.linspace(0, 1, len(back)) ** .5, .75, .9)
    put(out, noise(.07, 1500, 9000) * np.exp(-axis(.07) * 70), 1.5, .8)                       # cut off
    put(out, hard(struck(52, 1.0, 420), 2.4), 1.5, .9)
    t = axis(2.4)
    f = hz('D3') * 2 ** (-2.0 * (t / 2.4) ** 1.3)
    put(out, through(pulses(f, 1.1, .05), (300, 160, 1), (720, 240, .5)) * np.minimum(1, t / .05) * (1 - t / 2.4) ** 1.2, 1.5, .6)
    put(out, swish(2.2, 300, 3800, .06), 1.5, .35)
    return room(out, 1.4, .36, 2200)


def equilibrium():
    """High and low come to one note, and the beating between them stops."""
    seconds = 3.4
    t = axis(seconds)
    x = np.clip(t / 2.3, 0, 1)
    ease = 1 - (1 - x) ** 2.4
    out = silence(seconds)
    shape = np.minimum(1, t / .3) * np.clip((seconds - t) / 1.0, 0, 1)
    for start, gain in ((hz('A4') * 1.02, .8), (hz('D3') * .98, 1.0), (hz('F5'), .4), (hz('A2'), .8)):
        f = start * (hz('A3') / start) ** ease
        out += gain * through(pulses(f, 1.5), (320, 260, 1), (900, 400, .4), floor=.1) * shape
    out *= .4
    put(out, noise(2.6, 250, 1800) * np.sin(math.pi * np.clip(axis(2.6) / 2.6, 0, 1)) ** 1.5, 0, .22)
    put(out, bead(hz('A5'), 1.2, 3.5), 2.25, .25)
    put(out, bead(hz('A4'), 1.2, 3), 2.25, .35)
    return room(out, 1.4, .4, 2600)


def one_virus():
    """From something too small to see, out into the room."""
    out = silence(1.9)
    t = axis(.62)
    f = 3400 * 2 ** (-4.3 * (t / .62) ** 1.5)
    put(out, (np.sin(TAU * np.cumsum(f) / SR) * .5 + pulses(np.minimum(f, 900) * .5, 1.2) * .5 * t / .62) * (.4 + .6 * np.sin(TAU * 24 * t) ** 2) * (.3 + t), 0, .6)
    put(out, stretch(.4, 80, 190, .8), .34, .7)
    put(out, popped(95, 480), .72, 1.3)
    put(out, struck(60, .6, 460), .72, .7)
    put(out, bubbles(.6, 26, 230, 1100, .05, .5), .73, .7)
    put(out, through(breath(.6, 300, 4600, .8), (720, 170, 1), (1350, 240, .7), floor=.06), .95, .45)       # its first breath
    return room(out, .6, .2, 2700)


def horn():
    """Blown once, over everything there is."""
    out = put(silence(6.0), horn_blast((('D2', 1.0), ('A2', .55), ('D3', .5)), 4.6, attack=.7, release=1.3, fall=1.5), 0)
    put(out, horn_blast((('F2', .7), ('D2', .6)), 3.0, attack=.9, release=1.2, fall=1.5), 1.5, .5)
    put(out, noise(4.6, 60, 260) * np.sin(math.pi * axis(4.6) / 4.6), 0, .35)
    return room(out, 2.6, .5, 1500)[:int(SR * 6.0)]


def ragnarok_end():
    """The last of the horn, a silence, and then everything falls at once. Ash."""
    out = put(silence(5.2), horn_blast((('D2', 1.0), ('G#2', .6), ('D3', .5)), .95, attack=.12, release=.1), 0, .8)
    put(out, hard(struck(38, 1.8, 320), 3.0), 1.25, 1.8)
    put(out, noise(1.6, 80, 1600) * np.exp(-axis(1.6) * 3.2), 1.25, 1.0)
    for i in range(9):
        put(out, struck(chance(48, 80), .5, 420), 1.32 + .13 * i + chance(0, .05), .5 - .045 * i)
    put(out, grains(2.9, 230, 500, 4200, .014, .45), 1.3, .7)
    t = axis(3.4)
    put(out, noise(3.4, 1200, 5200) * np.exp(-t * 1.3) * np.minimum(1, t / .4), 1.5, .16)
    f = 73.4 * 2 ** (-1.2 * axis(2.6) / 2.6)
    put(out, through(pulses(f, 1.2, .08), (170, 80, 1), (360, 120, .5)) * np.exp(-axis(2.6) * 1.1), 1.25, .7)
    return room(out, 1.8, .4, 1500)


def giant_step():
    """A foot the size of a house."""
    out = put(silence(1.5), hard(struck(44, 1.1, 340), 3.0), 0, 1.5)
    put(out, noise(.5, 90, 900) * np.exp(-axis(.5) * 11), .0, .8)
    put(out, grains(.8, 60, 300, 2400, .018, .45), .04, .6)
    put(out, thud(70, 300, .35), .17, .5)                                        # heel, then the rest
    return room(out, .8, .25, 900)


# ------------------------------------------------------------------ the list

def several(make, count):
    return tuple(lambda i=i: make(i) for i in range(count))


SOUNDS = {                                  # new ones always at the end: the place in this list seeds the chance in a sound
    'cough': several(cough, 3), 'sneeze_spit': (sneeze_spit,), 'ulcer_burst': (ulcer_burst,), 'flies': (flies,), 'bed_creak': (bed_creak,),
    'stamp': several(stamp, 2), 'paper': several(paper, 2), 'denied': (denied,), 'hollow': (hollow,), 'collapse': (collapse,), 'sick': (sick,),
    'crisis': (crisis,), 'cured': (cured,), 'sample': (sample,), 'rot': several(rot, 2), 'dissolve': (dissolve,), 'divide': (divide,),
    'light_burst': (light_burst,), 'decline': (decline,), 'certain_death': (certain_death,), 'sure_hit': (sure_hit,), 'heartbeat': (heartbeat,),
    'hand_opens': (hand_opens,), 'wither': (wither,), 'grave_dirt': (grave_dirt,), 'water_drop': several(water_drop, 3), 'time_shift': (time_shift,),
    'time_cut': (time_cut,), 'old_age': (old_age,), 'obsolete': (obsolete,), 'arrow': (arrow,), 'equilibrium': (equilibrium,),
    'one_virus': (one_virus,), 'horn': (horn,), 'ragnarok_end': (ragnarok_end,), 'giant_step': (giant_step,),
}

SUBTITLES = {
    'cough': 'A wet cough', 'sneeze_spit': 'Someone spits', 'ulcer_burst': 'A sore bursts', 'flies': 'Flies buzz', 'bed_creak': 'A sickbed creaks',
    'stamp': 'A stamp comes down', 'paper': 'Paper rustles', 'denied': 'A request is denied', 'hollow': 'Something clicks from within',
    'collapse': 'Voices fall silent', 'sick': 'Someone falls ill', 'crisis': 'A fever breaks out', 'cured': 'Someone breathes freely',
    'sample': 'A vial is corked', 'rot': 'Something crumbles', 'dissolve': 'A swarm hisses', 'divide': 'Something splits in two',
    'light_burst': 'Lances of light burst', 'decline': 'A beam creaks', 'certain_death': 'A dead strike', 'sure_hit': 'A thin lash strikes',
    'heartbeat': 'A deep heartbeat', 'hand_opens': 'A great hand opens', 'wither': 'Something withers', 'grave_dirt': 'Grave dirt flies',
    'water_drop': 'A drop keeps time', 'time_shift': 'Time changes its pace', 'time_cut': 'A moment is cut out', 'old_age': 'A clock slows down',
    'obsolete': 'Something old gives out', 'arrow': 'The way back closes', 'equilibrium': 'All warmth evens out', 'one_virus': 'Someone grows out of a virus',
    'horn': 'The horn of Ragnarök', 'ragnarok_end': 'Everything ends', 'giant_step': 'A giant takes a step',
}

QUIET = {'flies': 9, 'paper': 4, 'stamp': 1, 'hollow': 3, 'rot': 5, 'water_drop': 4, 'heartbeat': 0, 'bed_creak': 4, 'sample': 2, 'cough': 2, 'sick': 3,
         'wither': 3, 'giant_step': 1, 'time_shift': 1, 'old_age': 1}            # dB below the middle of the mod's sounds
LOUD = {'horn': 2, 'certain_death': 1, 'ragnarok_end': 2}                        # dB above it
LOOPS = {'flies'}                                                              # no fades, no trimming: the end meets the start


def finished(name, sound):
    quieter = QUIET.get(name, 0) - LOUD.get(name, 0)
    if name in LOOPS:
        sound = sound * S.LOUDNESS * 10 ** (-quieter / 20) / S.loudness(sound)
        return sound * min(1, S.PEAK / np.max(np.abs(sound)))
    return S.finish(sound, quieter)


def add_after(data, new, prefix):
    """The entries of data with the new ones put after the last key that begins with prefix (at the end if there is none)."""
    old = [(k, v) for k, v in data.items() if k not in new]
    at = max((i + 1 for i, (k, _) in enumerate(old) if k.startswith(prefix)), default=len(old))
    return dict(old[:at] + list(new.items()) + old[at:])


def main(assets, only=None):
    folder = os.path.join(assets, 'sounds/second_law')
    os.makedirs(folder, exist_ok=True)
    out, events, lang = [], {}, {}
    for number, (name, makers) in enumerate(SOUNDS.items()):
        files = []
        for i, make in enumerate(makers):
            file = name if len(makers) == 1 else f'{name}_{i + 1}'
            files.append({'name': f'circle_of_inevitability:second_law/{file}'})
            out.append(os.path.join(folder, file + '.ogg'))
            if only and name not in only:
                continue
            S.RNG = np.random.default_rng(70000 + number * 10 + i)                          # the same every time it is made
            samples = finished(name, make())
            subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 's16le', '-ar', str(SR), '-ac', '1', '-i', 'pipe:0', '-c:a', 'libvorbis',
                            '-q:a', '4', '-map_metadata', '-1', '-fflags', '+bitexact', out[-1]], input=np.asarray(samples * 32767, dtype='<i2').tobytes(), check=True)
            S.told(file, samples)
        key = f'subtitles.circle_of_inevitability.second_law.{name}'
        events['second_law.' + name] = {'subtitle': key, 'sounds': files}
        lang[key] = SUBTITLES[name]
    # read and written back at once: others write these two files too
    for path, new, near, ascii_, end in ((os.path.join(assets, 'sounds.json'), events, 'blade_of_fate.', True, ''),
                                         (os.path.join(assets, 'lang/en_us.json'), lang, 'subtitles.circle_of_inevitability.blade_of_fate.', False, '\n')):
        with open(path, encoding='utf-8') as f:
            data = json.load(f)
        with open(path, 'w', encoding='utf-8') as f:
            f.write(json.dumps(add_after(data, new, near), indent=2, ensure_ascii=ascii_) + end)
    return out


if __name__ == '__main__':
    args = sys.argv[1:]
    only = None
    if '--only' in args:
        i = args.index('--only')
        only = set(args[i + 1].split(','))
        args = args[:i] + args[i + 2:]
    main(args[0], only)
