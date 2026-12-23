"""Synthesizes the Blade Of Fate Pathway's sounds and writes its events into sounds.json and their subtitles into the
language file.

python3 tools/model_gen/blade_of_fate/sounds.py src/main/resources/assets/circle_of_inevitability [--only a,b]

A violin first of all: violin(...) is a bowed string (every partial of a sawtooth, each as loud as the wooden body makes
that pitch, so the vibrato shimmers; a slow bite of the bow, its breath, small wanderings of the hand), tune(...) plays a
melody on it. Then plucked strings, silver beads, cloth, water, and breath with a voice in it. Everything is built from
scratch, in D minor, so whatever sounds together agrees. Needs numpy and ffmpeg (with libvorbis). The .ogg files go to
sounds/blade_of_fate/, mono 44.1 kHz. The same names are in sounds/ModSounds.java (BLADE_OF_FATE): a new one here needs its
name there too. It prints of each its length, peak, loudness, where its middle frequency lies.
"""
import json
import math
import os
import subprocess
import sys

import numpy as np

SR = 44100
TAU = math.tau
RNG = np.random.default_rng(901)
NAMES = {n: i for i, n in enumerate(('C', 'C#', 'D', 'Eb', 'E', 'F', 'F#', 'G', 'G#', 'A', 'Bb', 'B'))}


def hz(note):
    """'A4' -> 440."""
    return 440 * 2 ** ((NAMES[note[:-1]] + 12 * (int(note[-1]) + 1) - 69) / 12)


def silence(seconds):
    return np.zeros(int(SR * seconds))


def axis(seconds):
    return np.arange(int(SR * seconds)) / SR


def put(out, sound, at, gain=1.0):
    start = int(SR * at)
    end = min(len(out), start + len(sound))
    if end > start:
        out[start:end] += sound[:end - start] * gain
    return out


def noise(seconds, low, high):
    """Noise between two frequencies (soft edges), loudness 1."""
    n = int(SR * seconds)
    spectrum = np.fft.rfft(RNG.normal(0, 1, n))
    f = np.fft.rfftfreq(n, 1 / SR)
    spectrum *= 1 / (1 + (low / np.maximum(f, 1)) ** 4) / (1 + (f / high) ** 4)
    out = np.fft.irfft(spectrum, n)
    return out / np.max(np.abs(out))


def wander(seconds, speed):
    """A slow random wandering, about -1..1."""
    n = int(seconds * speed) + 4
    points = RNG.normal(0, .5, n)
    return np.interp(np.arange(int(SR * seconds)) / SR * speed, np.arange(n), points)


def room(sound, tail=1.2, wet=.3, dark=3200):
    """A stone hall."""
    n = int(SR * tail)
    impulse = noise(tail, 120, dark) * np.exp(-np.arange(n) / SR * 6 / tail)
    impulse[:int(SR * .012)] = 0                                    # the walls are a little way off
    size = len(sound) + n
    echo = np.fft.irfft(np.fft.rfft(sound, size) * np.fft.rfft(impulse, size), size)
    out = np.concatenate([sound, np.zeros(n)])
    return out + wet * echo / max(1e-9, np.max(np.abs(echo))) * np.max(np.abs(sound))


# ------------------------------------------------------------------ the violin

def body(f):
    """How loud the wooden body makes a frequency: its air (280), its wood (460, 540), its plates (1000), its bridge (2500)."""
    out = .22 / (1 + (f / 5200) ** 4)
    for center, width, gain in ((280, 55, .9), (460, 70, 1.0), (560, 80, .75), (1000, 230, .62), (2500, 800, .8), (3400, 700, .35)):
        out = out + gain / (1 + ((f - center) / width) ** 2)
    return out / (1 + (170 / np.maximum(f, 20)) ** 4)


def violin(freq, seconds, loud=1.0, vibrato=1.0, attack=.09, release=.12, slide=0.0, tremolo=0.0, press=1.0, end_bend=0.0):
    """One bow stroke. slide = semitones it starts away from the note; tremolo = strokes a second; end_bend = semitones."""
    t = axis(seconds)
    n = len(t)
    comes = np.clip((t - .16) / .3, 0, 1)                           # the hand begins to rock once the note stands
    cents = 17 * vibrato * comes * np.sin(TAU * (5.7 * t + .11 * wander(seconds, 3)) + RNG.uniform(0, TAU)) + 4 * wander(seconds, 7)
    cents += slide * 100 * np.exp(-t / .035) - 14 * np.exp(-t / .02) + end_bend * 100 * np.clip((t - seconds + .25) / .25, 0, 1) ** 2
    f = freq * 2 ** (cents / 1200)
    phase = TAU * np.cumsum(f) / SR
    grow = np.clip(t / attack, 0, 1) ** 1.3 * np.clip((seconds - t) / release, 0, 1) ** 1.2
    grow = grow * (1 + .10 * wander(seconds, 9))
    if tremolo:
        grow = grow * (.45 + .55 * np.abs(np.sin(math.pi * tremolo * t)) ** .7)
    out = np.zeros(n)
    for k in range(1, int(min(60, 11000 / freq)) + 1):
        soft = grow ** (1 + .035 * k)                               # the high partials bite later and leave first
        out += np.sin(phase * k + .13 * k * k) / k ** (1.0 if press >= 1 else 1.25) * body(f * k) * soft
    out /= max(1e-9, np.sqrt(np.mean(out ** 2))) * 5
    pulse = .55 + .45 * np.maximum(0, np.sin(phase)) ** 3            # hair on string: noise in time with the note
    bow = noise(seconds, 1400, 6500) * pulse * (grow * .018 + .05 * np.exp(-t / .035) * np.clip(t / .004, 0, 1)) * press
    return (out + bow) * loud


def tune(seconds, notes, **every):
    """notes: (note, start, length, loudness[, more settings])"""
    out = silence(seconds)
    for note, at, length, loud, *more in notes:
        put(out, violin(hz(note), length, loud, **{**every, **(more[0] if more else {})}), at)
    return out


def pluck_string(freq, seconds, bright=.5, decay=.996, pick=.18):
    """Karplus-Strong: a string let go, heard through the same wooden body."""
    n, size = int(SR * seconds), SR / freq - .5
    whole = int(size)
    part = size - whole
    line = RNG.uniform(-1, 1, whole + 1)
    for _ in range(int(1 + (1 - bright) * 8)):
        line = (line + np.roll(line, 1)) / 2
    line -= np.roll(line, max(1, int(whole * pick)))                # where the finger was
    out = np.empty(n)
    size_i, at = whole + 1, 0
    while at < n:                                                    # a loop at a time: the two-point mean of the last one
        m = min(size_i, n - at)
        out[at:at + m] = line[:m]
        moved = np.roll(line, 1) * (1 - part) + line * part
        line = decay * (.5 * line + .5 * moved)
        at += m
    f = np.fft.rfftfreq(n, 1 / SR)
    wood = np.fft.irfft(np.fft.rfft(out) * (.35 + body(f)), n)
    return wood / np.max(np.abs(wood)) * np.clip((seconds - axis(seconds)) / .05, 0, 1)


def bead(freq, seconds=.9, decay=7.0):
    """A drop of silver touches a thread."""
    t = axis(seconds)
    out = np.zeros(len(t))
    for ratio, gain, fast in ((1, 1, 1), (2.756, .42, 1.9), (5.404, .2, 3.2), (8.93, .07, 5)):
        if freq * ratio < 15000:
            out += gain * np.sin(TAU * freq * ratio * t + RNG.uniform(0, TAU)) * np.exp(-t * decay * fast)
    return out * np.minimum(1, t / .0015)


def snap_(seconds=.5, freq=900):
    """A string gives way."""
    t = axis(seconds)
    crack = noise(seconds, 1200, 9000) * np.exp(-t * 120)
    whip = np.sin(TAU * np.cumsum(freq * (1 + 2.6 * np.exp(-t * 26))) / SR) * np.exp(-t * 17)
    rattle = noise(seconds, 2500, 8000) * np.exp(-t * 13) * (.5 + .5 * np.sin(TAU * 41 * t)) ** 3
    return crack + .5 * whip + .22 * rattle


def boom(freq, seconds, decay=4.0):
    t = axis(seconds)
    return np.sin(TAU * (freq * t + freq * .1 * (1 - np.exp(-t * 14)))) * np.exp(-t * decay) * np.minimum(1, t / .01)


def breath(seconds, low, high, peak=.4):
    t = axis(seconds) / seconds
    return noise(seconds, low, high) * np.where(t < peak, (t / peak) ** 1.5, ((1 - t) / (1 - peak)) ** 1.5)


def voices(notes, seconds, formants=(420, 900, 2500), air=.5, peak=.35):
    """People singing very low through closed teeth: a hoarse pulse and breath, shaped by a mouth."""
    t = axis(seconds)
    out = np.zeros(len(t))
    f = np.fft.rfftfreq(len(t), 1 / SR)
    for note in notes:
        for detune in (-.09, .05, .12):
            freq = hz(note) * 2 ** ((detune + .06 * wander(seconds, 4)) / 12)
            phase = TAU * np.cumsum(freq) / SR + RNG.uniform(0, TAU)
            for k in range(1, 26):
                out += np.sin(phase * k + k * k * .4) / k ** .9
    out = out / np.max(np.abs(out)) + air * noise(seconds, 300, 6000)
    mouth = sum(g / (1 + ((f - c) / w) ** 2) for c, w, g in zip(formants, (110, 150, 420), (1, .7, .35)))
    out = np.fft.irfft(np.fft.rfft(out) * (mouth + .03), len(t))
    x = t / seconds
    return out / np.max(np.abs(out)) * np.where(x < peak, (x / peak) ** 1.3, ((1 - x) / (1 - peak)) ** 1.4)


# ------------------------------------------------------------------ the sounds

def tuning():
    """Two open strings, then two more: the violin is ready."""
    out = tune(1.35, [('A4', 0, .75, .7), ('E5', .06, .7, .5), ('D4', .62, .7, .7), ('A4', .66, .66, .5)], vibrato=.2, attack=.12)
    return room(out, 1.0, .3)


def movement_1():
    out = tune(2.3, [('D4', 0, .62, .8), ('E4', .56, .3, .7), ('F4', .82, .42, .8), ('A4', 1.18, 1.05, 1.0, {'slide': -1.0, 'release': .3}),
                     ('D4', 1.2, 1.0, .5, {'release': .35})])
    return room(out, 1.5, .4)


def movement_2():
    out = tune(2.3, [('A4', 0, .3, .8), ('Bb4', .26, .24, .8), ('A4', .47, .24, .75), ('F5', .67, .5, 1.0, {'slide': -1.5}), ('E5', 1.12, .28, .85),
                     ('D5', 1.36, .9, 1.0, {'release': .3}), ('F4', 1.38, .85, .5, {'release': .3})], attack=.06)
    return room(out, 1.5, .4)


def movement_3():
    notes, at = [], 0.0
    for i, note in enumerate(('D5', 'E5', 'F5', 'G5', 'A5', 'G5', 'F5', 'G5', 'A5', 'Bb5', 'A5', 'C#6')):
        notes.append((note, at, .15, .7 + .025 * i))
        at += .112
    notes += [('D6', at, .95, 1.1, {'tremolo': 11, 'attack': .04, 'release': .3}), ('F5', at, .95, .65, {'tremolo': 11, 'attack': .04, 'release': .3})]
    return room(tune(2.4, notes, attack=.025, release=.05), 1.5, .4)


def crescendo():
    """Everything at once: a run up, and the whole chord torn out of the strings."""
    out = silence(3.4)
    at = 0.0
    for i, note in enumerate(('D4', 'F4', 'A4', 'C#5', 'D5', 'F5', 'A5')):
        put(out, violin(hz(note), .14, .5 + .08 * i, attack=.02, release=.05), at)
        at += .068
    for note, loud, late in (('D4', 1.0, 0), ('A4', .95, .02), ('F5', .95, .045), ('D6', 1.0, .07)):
        put(out, violin(hz(note), 2.3 - late, loud, vibrato=1.5, attack=.03, release=.9, press=1.4), at + late)
    for i, note in enumerate(('D3', 'A3', 'D4', 'F4')):
        put(out, pluck_string(hz(note), 1.8, .7), at + .012 * i, .8)
    put(out, boom(58, 1.5, 3), at, 1.3)
    put(out, noise(.4, 1200, 7000) * np.exp(-axis(.4) * 14), at, .25)
    return room(out, 2.2, .45)


def phrase():
    out = tune(1.15, [('A5', 0, .17, .8), ('Bb5', .14, .15, .85), ('A5', .26, .15, .8), ('E5', .38, .62, 1.1, {'slide': 3.0, 'release': .25})], attack=.02, press=1.2)
    put(out, noise(.16, 2400, 9000) * np.exp(-axis(.16) * 30), .37, .28)              # the cut in it
    return room(out, 1.0, .33)


def gentle():
    out = tune(3.6, [('F4', 0, .75, .7), ('A4', .66, .7, .75), ('C5', 1.28, .8, .85), ('F5', 1.98, .72, .9, {'slide': -.8}), ('E5', 2.6, .95, .75, {'release': .45}),
                     ('C5', 2.62, .9, .4, {'release': .45})], attack=.17, release=.2, press=.6)
    for at, note in ((.05, 'F3'), (.68, 'C4'), (1.3, 'F4'), (2.0, 'A4'), (2.62, 'G4')):
        put(out, pluck_string(hz(note), 1.0, .2), at, .28)
    return room(out, 1.8, .45, 2600)


def sour():
    """The bow slips, a string breaks, its end curls."""
    t = axis(.5)
    out = put(silence(1.5), violin(392, .5, .9, vibrato=.2, attack=.02, press=2.4, end_bend=-3.2), 0)
    put(out, violin(417, .42, .8, vibrato=.2, attack=.02, press=2.4, end_bend=1.6), .03)
    put(out, noise(.5, 700, 3800) * np.sin(math.pi * t / .5) * (.5 + .5 * np.sin(TAU * 63 * t)), 0, .28)
    put(out, snap_(.6, 740), .44, 1.1)
    put(out, pluck_string(hz('C#3'), .9, .9, .985), .45, .5)
    return room(out, .9, .3)


def pluck(variant):
    out = pluck_string(hz(('A4', 'D5', 'F5')[variant]), 1.0, .75, .994)
    out[:len(out)] += .12 * noise(1.0, 2000, 8000) * np.exp(-axis(1.0) * 160)
    return room(out, .8, .25)


def thread(variant):
    """Something very small and silver runs along a thread."""
    out = silence(1.1)
    base = hz(('D6', 'F6', 'A6')[variant])
    for i, r in enumerate((1, 1.189, 1.335)):
        put(out, bead(base * r, .7, 9), i * .055, .32 + .2 * i)
    put(out, violin(base / 2, .35, .1, vibrato=0, attack=.1, press=.5), 0)
    return room(out, .9, .35, 6000)


def snap():
    return room(np.concatenate([snap_(), silence(.1)]), .6, .22)


def ripple():
    """A drop falls into a dark river; the rings go out."""
    out = silence(2.6)
    t = axis(.3)
    put(out, np.sin(TAU * np.cumsum(420 + 900 * (t / .3) ** 2) / SR) * np.exp(-t * 17) * np.minimum(1, t / .003), 0, .9)
    put(out, np.sin(TAU * np.cumsum(610 + 1100 * (t / .3) ** 2) / SR) * np.exp(-t * 24) * np.minimum(1, t / .003), .11, .45)
    for i, note in enumerate(('D5', 'A4', 'F4', 'D4')):
        put(out, bead(hz(note), 1.6, 3.2), .06 + i * .27, .34 - .05 * i)
    put(out, breath(2.2, 130, 700, .3) * (.7 + .3 * np.sin(TAU * 2.6 * axis(2.2))), .05, .45)
    return room(out, 1.8, .5, 2200)


def word():
    """A Word: a whisper as deep as a chord."""
    out = put(silence(2.1), voices(('D2', 'A2', 'D3', 'F3'), 1.7, air=.38, peak=.28), 0, 1.0)
    put(out, voices(('D3',), 1.0, (700, 1200, 2700), 2.2, .2), .02, .4)
    put(out, breath(.5, 900, 5200, .3), 0, .3)
    put(out, boom(49, 1.3, 3), .28, .6)
    for i in range(5):
        put(out, bead(hz(('D6', 'A5', 'F6', 'D7', 'A6')[i]), .8, 6), .3 + .06 * i, .09)
    return room(out, 1.8, .5, 2400)


def vow():
    """A thread pulled through cloth, twice, and drawn tight."""
    out = silence(1.5)
    for i, at in enumerate((0, .42, .8)):
        long = .36 - .04 * i
        t = axis(long)
        put(out, noise(long, 60, 900) * np.exp(-t * 60), at, .5)                      # the needle goes in
        rasp = .35 + .65 * np.abs(np.sin(TAU * np.cumsum(60 + 160 * (t / long)) / SR))
        put(out, noise(long, 700 + 250 * i, 3000 + 500 * i) * rasp * np.sin(math.pi * np.clip(t / long, 0, 1)) ** .8, at + .03, .5)
    put(out, pluck_string(hz('D5'), .5, .3, .98), 1.1, .7)
    return room(out, .5, .2, 2600)


def fall_here():
    """A low bell for someone who is still standing."""
    out = put(silence(3.0), voices(('D2', 'A2'), 1.4, (380, 700, 2200), .6, .4), 0, .55)
    t = axis(2.8)
    for ratio, gain, fast in ((.5, .8, 1.0), (1, 1, 1.3), (1.19, .6, 1.6), (1.5, .4, 2.0), (2, .5, 2.4), (2.74, .25, 3.4), (4.1, .12, 5)):
        put(out, np.sin(TAU * hz('D3') * ratio * t) * np.exp(-t * fast) * np.minimum(1, t / .004), .12, gain * .4)
    put(out, violin(hz('D4'), 1.3, .5, attack=.3, release=.6, end_bend=-1.0, press=.7), .5)
    return room(out, 2.0, .45, 2000)


def lived():
    """The heart goes on: two beats, and the major chord."""
    out = silence(3.0)
    for at, gain in ((0, .9), (.2, .7), (.95, .7), (1.15, .5)):
        put(out, boom(58, .4, 13), at, gain)
    for i, (note, loud) in enumerate((('D4', .55), ('F#4', .6), ('A4', .65), ('D5', .75))):
        put(out, violin(hz(note), 2.1 - .1 * i, loud, attack=.3, release=.8, press=.6), .18 + .1 * i)
    for i, note in enumerate(('D6', 'F#6', 'A6', 'D7')):
        put(out, bead(hz(note), 1.2, 4.5), .3 + .09 * i, .2)
    return room(out, 1.8, .45, 4200)


def trauma():
    """A mirror breaks on what it shows, and it all comes back."""
    out = silence(2.5)
    back = violin(hz('D5'), .5, .8, press=1.6)[::-1] + violin(hz('Eb5'), .5, .7, press=1.6)[::-1]
    put(out, back, 0, .8)                                                              # time drawn in
    for i in range(26):
        put(out, bead(RNG.uniform(1800, 6800), .5, RNG.uniform(10, 26)), .46 + abs(RNG.normal(0, .16)), RNG.uniform(.08, .3))
    put(out, noise(.5, 1500, 9000) * np.exp(-axis(.5) * 16), .45, .6)
    put(out, boom(46, 1.3, 3.4), .46, 1.1)
    put(out, voices(('D3', 'Eb3', 'A3'), 1.4, (800, 1250, 2800), 1.0, .15), .5, .45)
    for at in (1.05, 1.3):
        put(out, boom(52, .4, 11), at, .6)
    return room(out, 1.4, .4)


def premonition():
    """A thread twitches by the ear."""
    out = tune(.8, [('D7', 0, .5, .35, {'tremolo': 17}), ('Eb7', .03, .45, .3, {'tremolo': 17})], vibrato=.3, attack=.03, release=.2, press=.8)
    put(out, pluck_string(hz('D6'), .5, .9, .985), 0, .6)
    put(out, breath(.4, 1200, 5000, .2), 0, .12)
    return room(out, .6, .25, 7000)


def foretell_true():
    """It is as it was said: three struck strings and a cut."""
    out = silence(1.9)
    for i, note in enumerate(('A4', 'E5', 'A5')):
        put(out, bead(hz(note), 1.3, 3.6), i * .1, .5)
        put(out, pluck_string(hz(note) / 2, 1.0, .8), i * .1, .45)
    put(out, snap_(.4, 1200), .32, .55)
    put(out, violin(hz('D5'), 1.0, .55, attack=.05, release=.5), .34)
    put(out, violin(hz('A5'), 1.0, .45, attack=.05, release=.5), .34)
    put(out, boom(73, .8, 5), .32, .7)
    return room(out, 1.5, .4)


def pry():
    """Every thread in the room begins to hum."""
    out = silence(2.6)
    for i, note in enumerate(('D4', 'A4', 'Eb5', 'E5', 'Bb5', 'D6')):
        put(out, violin(hz(note), 2.2 - .22 * i, .26, vibrato=.5, attack=.45, release=.6, press=.5), .22 * i)
        put(out, bead(hz(note) * 2, .9, 6), .22 * i, .12)
    put(out, breath(2.2, 500, 3000, .6), .1, .1)
    return room(out, 1.8, .5)


def read():
    """A line is read off a thread: a finger along silk, small beads."""
    out = silence(1.7)
    t = axis(1.3)
    grain = .5 + .5 * np.sin(TAU * (17 * t + 2.5 * np.sin(TAU * 1.7 * t)))
    put(out, noise(1.3, 1700, 6500) * grain ** 2 * np.sin(math.pi * t / 1.3), 0, .3)
    for i in range(9):
        put(out, bead(hz(('D6', 'F6', 'A6', 'E6', 'D7', 'C7')[int(RNG.integers(0, 6))]), .5, 12), .08 + .13 * i, .2)
    put(out, voices(('D3',), 1.2, (500, 1500, 2500), 2.0, .4), .1, .3)
    return room(out, 1.0, .3, 5000)


def score_written():
    """A needle writes; the tune is tried under the breath."""
    out = silence(1.9)
    for i in range(12):
        long = RNG.uniform(.05, .1)
        put(out, noise(long, 1800, 6200) * np.sin(math.pi * axis(long) / long), .02 + .1 * i + RNG.uniform(0, .02), RNG.uniform(.25, .5))
    for i, note in enumerate(('D5', 'F5', 'A5', 'G5', 'D6')):
        put(out, pluck_string(hz(note), .8, .35), .14 + .24 * i, .34)
    return room(out, .8, .25)


# ------------------------------------------------------------------ keys 5 and 6

def cloth_sweep(seconds, low=300, high=3200, flaps=3.0):
    """Heavy linen moving through air: a soft rush that beats, and its threads rubbing."""
    t = axis(seconds) / seconds
    beat = .55 + .45 * np.sin(TAU * flaps * t + 2.5 * np.sin(TAU * t)) ** 2
    rub = noise(seconds, 2200, 7000) * np.clip(wander(seconds, 38), 0, 1) * .5
    return (noise(seconds, low, high) + rub) * beat * np.sin(math.pi * t) ** 1.3


def thud(low=62, dull=420, seconds=.5):
    t = axis(seconds)
    return boom(low, seconds, 11) + .55 * noise(seconds, 60, dull) * np.exp(-t * 26)


def gliding(freq, to, seconds, loud=1.0, late=.4, **more):
    """A stroke that leaves its note for another."""
    t = axis(seconds)
    s = violin(1.0 * freq, seconds, loud, **more)                      # played, then bent by reading it faster or slower
    way = np.clip((t / seconds - late) / (1 - late), 0, 1)
    speed = (to / freq) ** (way * way * (3 - 2 * way))
    at = np.cumsum(speed)
    return np.interp(np.clip(at, 0, len(s) - 1), np.arange(len(s)), s) * np.clip((seconds - t) / .15, 0, 1)


def wood(freq=620, seconds=.16):
    """Two pieces of old wood meet."""
    t = axis(seconds)
    out = sum(g * np.sin(TAU * freq * r * t) * np.exp(-t * d) for r, g, d in ((1, 1, 42), (1.62, .6, 60), (2.41, .35, 85), (4.1, .15, 120)))
    return (out + .5 * noise(seconds, 900, 5000) * np.exp(-t * 170)) * np.minimum(1, t / .0008)


def body_falls():
    """A thread goes; knees, then the rest of a body; what is left of a breath."""
    out = put(silence(1.9), snap_(.45, 820), 0, .75)
    put(out, cloth_sweep(.5, 200, 1800, 1.5), .1, .45)
    put(out, thud(74, 500), .34, .7)
    put(out, thud(54, 330), .52, 1.25)
    put(out, noise(.3, 300, 2400) * np.exp(-axis(.3) * 16), .53, .35)
    put(out, breath(1.0, 350, 2300, .15), .6, .22)
    put(out, violin(hz('D4'), 1.0, .28, vibrato=.2, attack=.3, release=.6, press=.5, end_bend=-1.0), .55)
    return room(out, 1.1, .3, 2400)


def cloth():
    """A sheet is shaken out over someone and settles."""
    out = put(silence(1.7), cloth_sweep(.55, 260, 4200, 1.2), 0, 1.0)
    put(out, noise(.12, 500, 5200) * np.exp(-axis(.12) * 40), .27, .6)      # it cracks once at its full width
    put(out, cloth_sweep(1.0, 180, 2200, 2.2), .45, .55)
    return room(out, .8, .22, 3000)


def death_arranged():
    """The strings had this written already: a cut, a fall, and the tune goes on a step to the side."""
    out = tune(2.6, [('F5', 0, .22, .8), ('E5', .18, .2, .85), ('C#5', .34, .26, 1.0, {'release': .04})], attack=.03, press=1.2)
    put(out, snap_(.5, 1000), .56, .9)
    put(out, thud(56, 360), .72, 1.0)
    put(out, noise(.35, 1500, 6500) * np.clip(wander(.35, 60), 0, 1) * np.exp(-axis(.35) * 6), .62, .3)      # paper
    for note, at, loud in (('D4', 1.05, .7), ('A4', 1.12, .65), ('D5', 1.2, .75)):
        put(out, violin(hz(note), 1.35, loud, attack=.16, release=.6, press=.6), at)
    put(out, bead(hz('D6'), 1.0, 5), 1.2, .25)
    return room(out, 1.5, .4)


def rise():
    """A breath drawn by what had stopped, and the strings pull it upright."""
    out = put(silence(2.3), breath(.75, 380, 3800, .85), 0, .65)
    put(out, gliding(hz('D3'), hz('D4'), .8, .8, .1, attack=.25, press=1.3), .05)
    put(out, gliding(hz('F3'), hz('F4'), .75, .6, .1, attack=.25, press=1.3), .1)
    put(out, boom(48, 1.2, 3.4), .78, 1.2)
    put(out, noise(.5, 700, 6000) * np.exp(-axis(.5) * 12), .78, .45)
    for note, loud in (('D4', .8), ('Bb4', .7), ('F5', .75)):
        put(out, violin(hz(note), 1.2, loud, vibrato=1.4, attack=.03, release=.7, press=1.3), .79)
    put(out, voices(('D3', 'A3'), 1.2, (600, 1100, 2600), 1.6, .1), .8, .4)
    return room(out, 1.6, .42, 2800)


def bend_wrong():
    """A true note is bent until it breaks its neighbour."""
    out = silence(1.9)
    put(out, gliding(hz('A4'), hz('G#4') * .985, 1.3, .9, .2, attack=.05, press=1.4, vibrato=.4), 0)
    put(out, violin(hz('A4'), 1.25, .75, attack=.05, press=1.2, vibrato=.2), .04)                  # the two beat against each other
    put(out, gliding(hz('D5'), hz('C#5') * 1.01, .9, .5, .1, attack=.1, press=1.5), .4)
    for at in (.5, .78, .98):
        put(out, pluck_string(hz('Eb4'), .5, .9, .975), at, .4)
    put(out, noise(.9, 900, 3600) * (.5 + .5 * np.sin(TAU * 29 * axis(.9))) ** 2 * np.sin(math.pi * axis(.9) / .9), .3, .16)
    return room(out, 1.1, .35)


def bend_right():
    """A crooked note is bent until it is true."""
    out = silence(2.2)
    put(out, gliding(hz('F4') * 1.03, hz('F#4'), 1.7, .8, .0, attack=.12, release=.5, press=.7), 0)
    put(out, violin(hz('D4'), 1.7, .6, attack=.2, release=.6, press=.6), .05)
    put(out, violin(hz('A4'), 1.35, .6, attack=.25, release=.6, press=.6), .4)
    put(out, violin(hz('D5'), 1.1, .6, attack=.2, release=.6, press=.6), .7)
    for i, note in enumerate(('A5', 'D6', 'F#6', 'A6')):
        put(out, bead(hz(note), 1.1, 5), .55 + .11 * i, .22)
    return room(out, 1.6, .42, 4600)


def knot():
    """Threads drawn over each other and pulled tight: two rasps, a creak that climbs, the stop."""
    out = silence(1.2)
    for at, long in ((0, .26), (.24, .24)):
        t = axis(long)
        rasp = .3 + .7 * np.abs(np.sin(TAU * np.cumsum(90 + 260 * t / long) / SR))
        put(out, noise(long, 900, 4800) * rasp * np.sin(math.pi * t / long), at, .6)
    t = axis(.3)
    creak = np.sign(np.sin(TAU * np.cumsum(70 + 260 * (t / .3) ** 2) / SR)) * noise(.3, 500, 3000) * (t / .3)
    put(out, creak, .42, .5)
    put(out, pluck_string(hz('A3'), .7, .25, .985), .72, .8)
    put(out, pluck_string(hz('D4'), .7, .25, .985), .735, .7)
    put(out, wood(400, .12), .72, .35)
    return room(out, .7, .25, 3000)


def meeting():
    """Two tunes far apart come nearer until they are one."""
    out = silence(2.5)
    low, high = ('D4', 'E4', 'F4', 'G4'), ('D6', 'C6', 'Bb5', 'A5')
    at = 0.0
    for i in range(4):
        long = .34 - .05 * i
        put(out, violin(hz(low[i]), long + .06, .7, attack=.04, release=.06), at)
        put(out, violin(hz(high[i]), long + .06, .5, attack=.04, release=.06), at + .05)
        at += long
    put(out, breath(1.1, 400, 4200, .92), .05, .32)
    for note, loud in (('A4', .95), ('E5', .5), ('A3', .6)):
        put(out, violin(hz(note), 1.2, loud, attack=.03, release=.7), at + .02)
    put(out, pluck_string(hz('A3'), 1.2, .6), at, .6)
    put(out, bead(hz('A6'), 1.0, 5), at, .25)
    return room(out, 1.5, .42)


def breathing_in(note, seconds, formants, thin=1.0):
    """One woman's voice on an indrawn breath: more air than tone, and it rises to a stop."""
    t = axis(seconds)
    freq = hz(note) * 2 ** ((.35 * (t / seconds) ** 2 + .05 * wander(seconds, 5)) / 12)
    phase = TAU * np.cumsum(freq) / SR
    tone = sum(np.sin(phase * k + k * k * .7) / k ** 1.4 for k in range(1, 22))
    out = tone / np.max(np.abs(tone)) * .5 * thin + noise(seconds, 500, 7500) * .8
    f = np.fft.rfftfreq(len(t), 1 / SR)
    mouth = sum(g / (1 + ((f - c) / w) ** 2) for c, w, g in zip(formants, (130, 170, 380), (1, .75, .5)))
    out = np.fft.irfft(np.fft.rfft(out) * (mouth + .05), len(t))
    x = t / seconds
    return out / np.max(np.abs(out)) * x ** 1.4 * np.clip((1 - x) / .06, 0, 1)


def form():
    """Three breathe in, one after another; then the low strings, and nobody breathes out."""
    out = silence(5.0)
    for at, note, long, mouth in ((0, 'D4', 1.35, (520, 1150, 2700)), (.42, 'F4', 1.2, (640, 1250, 2900)), (.85, 'A3', 1.05, (420, 900, 2450))):
        put(out, breathing_in(note, long, mouth), at, .7)
    for i, (note, loud) in enumerate((('D2', 1.0), ('A2', .9), ('D3', .9), ('F3', .7), ('C#4', .4))):
        put(out, violin(hz(note), 2.7 - .1 * i, loud, vibrato=.5, attack=.4, release=1.1, press=1.2), 1.9 + .05 * i)
    put(out, boom(41, 2.2, 2), 1.9, 1.3)
    put(out, voices(('D3', 'A3', 'F4'), 2.6, (560, 1050, 2650), .9, .3), 2.05, .55)
    for i, note in enumerate(('D6', 'A5', 'F6')):                                          # a drop for each
        put(out, bead(hz(note), 1.5, 3.5), 1.95 + .34 * i, .3)
    return room(out, 2.2, .5, 2600)


def form_ends():
    """Three breathe out, and the threads fall slack."""
    out = silence(2.9)
    for at, note, mouth in ((0, 'A4', (640, 1250, 2900)), (.2, 'F4', (520, 1150, 2700)), (.42, 'D4', (420, 900, 2450))):
        put(out, breathing_in(note, 1.2, mouth)[::-1], at, .6)
    put(out, gliding(hz('D3'), hz('A2'), 1.8, .8, .2, attack=.15, release=.8, press=.8), .1)
    for i, note in enumerate(('A4', 'F4', 'D4', 'A3')):
        put(out, pluck_string(hz(note), .9, .2, .985), .35 + .2 * i, .35 - .04 * i)
    put(out, cloth_sweep(.9, 200, 1800, 1.5), .6, .3)
    return room(out, 1.7, .42, 2600)


def loom(variant):
    """Clack, the thread through, clack."""
    out = silence(.85)
    pitch = (560, 610, 520)[variant]
    put(out, wood(pitch), 0, .8)
    t = axis(.22)
    put(out, noise(.22, 2200, 7000) * np.sin(math.pi * t / .22) ** 1.5, .07, .3)
    put(out, pluck_string(hz(('A5', 'D5', 'F5')[variant]), .4, .4, .98), .16, .22)
    put(out, wood(pitch * .84), .27, 1.0)
    put(out, wood(pitch * .8), .315, .45)
    return room(out, .5, .22, 3400)


def judge_cut():
    """A thin blade, a very long edge, and no sound from the one it was for."""
    out = silence(2.0)
    t = axis(.34)
    out_ = np.zeros(len(t))
    for freq, gain in ((2350, 1), (3170, .7), (4630, .5), (6010, .3)):                      # it is drawn
        out_ += gain * np.sin(TAU * np.cumsum(freq * (1 + .13 * t / .34)) / SR + RNG.uniform(0, TAU))
    put(out, (out_ * .22 + noise(.34, 3000, 10000) * .6) * (t / .34) ** 2, 0, .7)
    put(out, noise(.22, 1800, 11000) * np.exp(-axis(.22) * 26), .33, 1.0)
    put(out, snap_(.4, 1500), .35, .6)
    put(out, boom(52, .9, 5), .35, 1.1)
    put(out, tune(1.1, [('D3', 0, 1.0, .8, {'attack': .02, 'release': .7}), ('Eb3', 0, .9, .45, {'attack': .02, 'release': .7})], press=1.4), .36)
    for f in (2350, 3170):
        put(out, bead(f, 1.1, 4), .35, .16)                                                # the blade rings on
    return room(out, 1.4, .38, 4200)


def destiny():
    """One destiny is drawn off and wound: a wheel that turns, a thread that hums higher as it tightens."""
    out = silence(2.7)
    t = axis(1.7)
    wheel = (.5 + .5 * np.sin(TAU * np.cumsum(3.5 + 5 * t / 1.7) / SR)) ** 3
    put(out, noise(1.7, 1300, 5200) * wheel * np.sin(math.pi * t / 1.7), 0, .3)
    put(out, gliding(hz('A4'), hz('A5'), 1.75, .55, .1, attack=.3, press=.5, vibrato=.2), 0)
    for i in range(7):
        put(out, wood(700 + 30 * i, .09), .12 + .22 * i - .012 * i * i, .22)
    put(out, pluck_string(hz('D4'), 1.0, .5), 1.74, .7)
    for i, note in enumerate(('A5', 'D6', 'F6', 'A6')):
        put(out, bead(hz(note), 1.1, 4.5), 1.74 + .07 * i, .3)
    return room(out, 1.4, .4, 5000)


# ------------------------------------------------------------------ keys 7 and 8

def steel(freqs, seconds, climb=.0, decay=0.0):
    """The ring of a long edge: a few pure tones that belong to no chord."""
    t = axis(seconds)
    out = np.zeros(len(t))
    for i, freq in enumerate(freqs):
        out += np.sin(TAU * np.cumsum(freq * (1 + climb * t / seconds)) / SR + RNG.uniform(0, TAU)) / (1 + .45 * i) * np.exp(-t * decay * (1 + .4 * i))
    return out / len(freqs) * 1.6


def swish(seconds, low, high, peak=.6):
    """Something long and thin passes: air that rises to a point and stops."""
    t = axis(seconds) / seconds
    return noise(seconds, low, high) * np.where(t < peak, (t / peak) ** 2.4, np.clip((1 - t) / (1 - peak), 0, 1) ** 1.6)


def bell(freq, seconds, slow=1.0):
    """A great bell far away."""
    t = axis(seconds)
    out = np.zeros(len(t))
    for ratio, gain, fast in ((.5, .8, .9), (1, 1, 1.2), (1.19, .6, 1.5), (1.5, .4, 1.9), (2, .5, 2.3), (2.74, .25, 3.3), (4.1, .12, 5)):
        out += gain * np.sin(TAU * freq * ratio * t + RNG.uniform(0, TAU)) * np.exp(-t * fast * slow)
    return out * np.minimum(1, t / .005) * .4


def shuttle():
    """The shuttle runs through, once: wood, the thread behind it, wood."""
    out = put(silence(.9), wood(740), 0, .7)
    put(out, swish(.24, 1800, 7500, .7), .03, .5)
    put(out, gliding(hz('D5'), hz('A5'), .3, .22, 0, attack=.03, release=.06, press=.6), .03)
    put(out, wood(620), .27, 1.0)
    put(out, wood(590), .33, .4)
    for i, note in enumerate(('A5', 'D6')):
        put(out, bead(hz(note), .6, 8), .28 + .05 * i, .25)
    return room(out, .6, .25, 4200)


def weave():
    """Four threads over and under each other, and the pattern closes."""
    out = silence(1.9)
    for i, (low, high) in enumerate((('D4', 'A5'), ('F4', 'G5'), ('G4', 'F5'), ('A4', 'D5'))):
        put(out, pluck_string(hz(low), .9, .35), .16 * i, .55)
        put(out, pluck_string(hz(high), .7, .4, .99), .08 + .16 * i, .35)
        put(out, noise(.12, 1500, 5500) * np.sin(math.pi * axis(.12) / .12), .04 + .16 * i, .22)
    for note, loud in (('D4', .6), ('A4', .55), ('D5', .6)):
        put(out, violin(hz(note), 1.05, loud, attack=.14, release=.55, press=.6), .68)
    put(out, wood(430, .14), .7, .6)
    put(out, bead(hz('D6'), 1.0, 5), .72, .25)
    return room(out, 1.2, .36, 4200)


def backlash():
    """Nine threads let go at once, and what they do to the hands."""
    out = silence(1.9)
    put(out, gliding(hz('A4'), hz('E5') * 1.02, .34, .8, 0, attack=.02, press=2.0), 0)                       # drawn too tight
    at = .28
    for i in range(9):
        put(out, snap_(.45, RNG.uniform(620, 1700)), at, .85 - .05 * i)
        at += .032 + .012 * RNG.random()
    put(out, boom(56, .9, 5), .3, 1.1)
    for note in ('D3', 'Eb3', 'A3'):
        put(out, pluck_string(hz(note), 1.1, .95, .985), .31, .5)
    put(out, voices(('D3',), .7, (780, 1250, 2700), 1.6, .12), .42, .35)                                      # a breath through the teeth
    return room(out, 1.0, .32)


def sky_falls():
    """Something enormous comes loose, comes down (it lands at 0.8 s), and is in pieces."""
    out = silence(3.0)
    put(out, snap_(.4, 520), 0, .7)
    put(out, snap_(.4, 610), .09, .5)
    t = axis(.78)
    fall = np.sin(TAU * np.cumsum(620 * 2 ** (-1.7 * t / .78)) / SR) * (t / .78) ** 2 * .35 + noise(.78, 180, 1900) * (t / .78) ** 2.4
    put(out, fall, .02, .75)
    put(out, boom(38, 1.8, 2.6), .8, 1.7)
    put(out, thud(58, 700, .6), .8, 1.2)
    put(out, noise(.6, 400, 7000) * np.exp(-axis(.6) * 9), .8, .8)
    for i in range(30):                                                                                    # the sky was glass
        put(out, bead(RNG.uniform(1500, 6200), .6, RNG.uniform(8, 22)), .81 + abs(RNG.normal(0, .3)), RNG.uniform(.06, .22))
    put(out, bell(hz('D3'), 1.9), .8, .8)
    return room(out, 1.8, .42, 3000)


def heart_stops():
    """Two beats. Then none. Then a drop falls (at 2.1 s)."""
    out = silence(3.4)
    for at, gain in ((.1, 1.0), (.27, .65), (.56, .85), (.73, .5)):
        put(out, boom(60, .4, 12), at, gain * 1.3)
        put(out, thud(95, 380, .25), at, gain * .5)
    t = axis(1.25)
    put(out, violin(hz('A5'), 1.25, .22, vibrato=0, attack=.5, release=.02, press=.4) * (t / 1.25), .85)               # the silence draws thin
    put(out, np.sin(TAU * np.cumsum(520 + 1000 * (axis(.3) / .3) ** 2) / SR) * np.exp(-axis(.3) * 15) * np.minimum(1, axis(.3) / .003), 2.1, 1.0)
    put(out, bead(hz('D5'), 1.2, 3.5), 2.12, .5)
    put(out, bell(hz('D3'), 1.2, 1.6), 2.12, .5)
    return room(out, 1.6, .42, 2600)


def web():
    """A web is strung: strings run outward round a circle, and all of it hums."""
    out = silence(2.6)
    for i, note in enumerate(('D4', 'F4', 'A4', 'C#5', 'E5', 'G5', 'Bb5', 'D6')):
        put(out, pluck_string(hz(note), 1.2, .75), .055 * i, .5)
        put(out, swish(.16, 2600, 9000, .7), .05 * i, .18)
    for i, (note, loud) in enumerate((('D3', .55), ('A3', .45), ('Eb4', .3), ('D5', .3))):
        put(out, violin(hz(note), 1.9, loud, vibrato=.3, attack=.4, release=.8, press=.8, tremolo=9 if i > 1 else 0), .42)
    put(out, boom(50, 1.2, 4), .45, .8)
    for i in range(9):                                                                                     # many small feet
        put(out, wood(1900 + 160 * (i % 3), .05), .8 + .085 * i + .012 * (i % 2), .12)
    return room(out, 1.5, .42)


def past():
    """An old tune played backwards, and sewn in with three stitches."""
    back = tune(1.7, [('D5', 0, .5, .7), ('F5', .4, .45, .7), ('E5', .78, .4, .7), ('A4', 1.1, .6, .8)], press=.6)[::-1]
    out = put(silence(3.2), back, 0, .8)
    put(out, breath(1.8, 300, 2600, .8), 0, .28)
    for i in range(3):
        long = .16
        rasp = .35 + .65 * np.abs(np.sin(TAU * np.cumsum(80 + 200 * axis(long) / long) / SR))
        put(out, noise(long, 900, 4200) * rasp * np.sin(math.pi * axis(long) / long), 1.62 + .24 * i, .45)
        put(out, bead(hz(('A5', 'F5', 'D5')[i]), .9, 5), 1.76 + .24 * i, .3)
    put(out, pluck_string(hz('D3'), 1.0, .4), 2.4, .7)
    put(out, pluck_string(hz('A3'), 1.0, .4), 2.41, .6)
    return room(out, 1.4, .42, 3000)


def new_fate():
    """Of three notes one is taken, and it opens into a chord."""
    out = silence(3.2)
    for i, note in enumerate(('D5', 'F5', 'A5')):
        put(out, bead(hz(note), 1.1, 4), .2 * i, .4)
        put(out, pluck_string(hz(note) / 2, .8, .5), .2 * i, .35)
    put(out, swish(.42, 1200, 7000, .85), .5, .4)
    put(out, bell(hz('D4'), 2.0), .9, .7)
    for i, (note, loud) in enumerate((('D4', .7), ('A4', .65), ('D5', .6), ('F#5', .65), ('A5', .4))):
        put(out, violin(hz(note), 1.9 - .06 * i, loud, attack=.12, release=.9, press=.7), .9 + .05 * i)
    for i, note in enumerate(('A6', 'F#6', 'D7')):
        put(out, bead(hz(note), 1.2, 4.5), 1.05 + .11 * i, .16)
    return room(out, 1.8, .45, 4600)


def blade_drawn():
    """A long, thin edge leaves the dark: one cold rising ring that will not stop."""
    out = silence(2.6)
    t = axis(.62)
    put(out, (noise(.62, 2600, 9500) * (.6 + .4 * np.sin(TAU * 90 * t)) * .55 + steel((1870, 2790, 4210, 5630), .62, .22) * .5) * np.sin(math.pi * np.clip(t / .62, 0, 1)) ** .7, 0, .8)
    put(out, steel((2281, 3404, 5136, 6868), 1.8, 0, 2.4), .56, .45)
    put(out, violin(hz('D3'), 1.4, .7, vibrato=.2, attack=.03, release=.9, press=1.4), .56)
    put(out, violin(hz('A3'), 1.3, .45, vibrato=.2, attack=.03, release=.9, press=1.2), .57)
    put(out, boom(55, .9, 5), .56, .8)
    return room(out, 1.5, .4, 5200)


def blade_cut():
    """So sharp that the air hardly notices."""
    out = put(silence(.8), swish(.2, 1900, 10000, .55), 0, .9)
    put(out, steel((3404, 5136, 6868), .6, -.02, 9), .09, .3)
    put(out, snap_(.25, 1700), .1, .35)
    put(out, boom(70, .3, 16), .1, .5)
    return room(out, .6, .25, 6000)


def sever():
    """A thread is drawn taut, higher and higher. Nothing. One cut (at 0.8 s), and what hung on it falls."""
    out = silence(3.2)
    pull = gliding(hz('D4'), hz('A5'), .62, .55, 0, attack=.06, release=.02, press=1.1, vibrato=0)
    put(out, pull * (axis(.62)[:len(pull)] / .62) ** .7, 0)
    put(out, noise(.05, 1800, 12000) * np.exp(-axis(.05) * 60), .8, 1.1)
    put(out, swish(.12, 2600, 12000, .8), .7, .5)
    put(out, steel((2281, 3404, 5136, 6868), 2.0, -.01, 2.2), .8, .5)
    put(out, snap_(.5, 1400), .805, .7)
    put(out, boom(44, 1.5, 2.8), .81, 1.4)
    for note, loud in (('D3', .8), ('Eb3', .35), ('A2', .6)):
        put(out, violin(hz(note), 1.8, loud, vibrato=.3, attack=.03, release=1.2, press=1.2, end_bend=-1.0), .84)
    for i, note in enumerate(('A5', 'F5', 'D5', 'A4')):                                                     # beads run off the loose ends
        put(out, bead(hz(note), .9, 6), 1.15 + .13 * i + .03 * i * i, .22)
    return room(out, 1.7, .42, 4600)


def judgement_begins():
    """The light goes. Low strings, a bell, the breath of a hall full of people, and steel being gathered overhead."""
    out = silence(5.2)
    for at in (0, 1.5, 3.0):
        put(out, bell(hz('D2') * 2, 3.0, .9), at, 1.0)
        put(out, boom(37, 1.4, 2.6), at, 1.2)
    for i, (note, loud) in enumerate((('D2', .9), ('A2', .8), ('D3', .75), ('F3', .55), ('Bb3', .4), ('C#4', .35))):
        put(out, violin(hz(note), 4.2 - .35 * i, loud, vibrato=.5, attack=.9, release=.7, press=1.1, tremolo=8 if i > 2 else 0), .2 + .35 * i)
    put(out, voices(('D2', 'A2', 'D3', 'F3'), 4.0, (430, 820, 2400), .8, .8), .5, .9)
    t = axis(3.2)
    put(out, steel((1420, 2130, 3170, 4720), 3.2, .3) * (t / 3.2) ** 3 * np.clip((3.2 - t) / .2, 0, 1), 1.3, .3)
    return room(out, 2.2, .48, 2600)


def judgement_falls():
    """It is already falling; it lands at 0.45 s, stands, and hums."""
    out = silence(2.8)
    t = axis(.45)
    put(out, noise(.45, 500, 6500) * (t / .45) ** 2.6, 0, .9)
    put(out, steel((1870, 2790, 4210), .45, -.25) * (t / .45) ** 2, 0, .5)
    put(out, noise(.4, 900, 11000) * np.exp(-axis(.4) * 18), .45, 1.0)
    put(out, boom(40, 1.7, 2.6), .45, 1.8)
    put(out, thud(64, 900, .5), .45, 1.1)
    put(out, steel((1140, 1706, 2568, 3434), 2.0, 0, 1.8), .46, .55)
    for note in ('D3', 'A3', 'D4'):
        put(out, pluck_string(hz(note), 1.4, .95), .46, .5)
    return room(out, 1.8, .4, 3600)


def river():
    """Dark water, very wide and in no hurry, and drops that strike each other in it. It ends as softly as it begins, so that one can follow on another."""
    seconds = 6.6
    t = axis(seconds)
    swell = np.sin(math.pi * np.clip(t / seconds, 0, 1)) ** .8
    out = noise(seconds, 90, 620) * (.75 + .25 * wander(seconds, 1.4)) * swell * .8
    out += noise(seconds, 500, 2100) * np.clip(.45 + .5 * wander(seconds, 2.3), 0, 1) * swell * .28
    for i in range(16):                                                                                    # it laps
        long = RNG.uniform(.05, .11)
        at = RNG.uniform(.5, seconds - .9)
        f = RNG.uniform(260, 620)
        put(out, np.sin(TAU * np.cumsum(f + f * 1.1 * (axis(long) / long) ** 2) / SR) * np.sin(math.pi * axis(long) / long), at, .22)
    for i in range(13):
        put(out, bead(hz(('D5', 'F5', 'A5', 'D6', 'E5', 'C6', 'A4')[int(RNG.integers(0, 7))]), 1.6, 3.2), .5 + .38 * i + RNG.uniform(-.1, .1), RNG.uniform(.06, .16))
    put(out, voices(('D3', 'A3', 'F3'), 5.6, (430, 900, 2400), 1.1, .5), .5, .28)
    return room(out, 1.6, .4, 2400)


def edict():
    """An end is spoken; a glass is turned over, and the sand begins."""
    out = put(silence(3.4), voices(('D2', 'A2', 'D3'), 1.5, (480, 950, 2600), .5, .25), 0, .9)
    put(out, bell(hz('D3'), 2.4), .3, .8)
    put(out, boom(46, 1.2, 3), .3, .9)
    put(out, wood(880, .12), .82, .35)                                                                      # it is turned
    t = axis(2.1)
    put(out, noise(2.1, 3000, 9000) * np.clip(.5 + .6 * wander(2.1, 55), 0, 1) * np.clip(t / .3, 0, 1) * np.clip((2.1 - t) / 1.2, 0, 1), .95, .2)
    for i in range(5):
        put(out, bead(hz('A6' if i % 2 == 0 else 'D6'), .4, 14), 1.0 + .4 * i, .22 - .03 * i)
    put(out, violin(hz('A5'), 1.7, .22, vibrato=.3, attack=.5, release=.9, press=.4), 1.0)
    return room(out, 1.8, .42, 4200)


def edict_comes():
    """The last grain. The glass breaks, and it is as it was said."""
    out = put(silence(3.2), bead(hz('A6'), .3, 18), 0, .5)
    put(out, noise(.4, 2200, 11000) * np.exp(-axis(.4) * 17), .3, .7)
    for i in range(18):
        put(out, bead(RNG.uniform(2200, 7000), .5, RNG.uniform(10, 24)), .3 + abs(RNG.normal(0, .12)), RNG.uniform(.08, .22))
    put(out, bell(hz('D3'), 2.5, .8), .32, 1.2)
    put(out, bell(hz('A3'), 2.2, .9), .33, .6)
    put(out, boom(41, 1.6, 2.6), .32, 1.4)
    for note, loud in (('D3', .8), ('A3', .65), ('D4', .55)):
        put(out, violin(hz(note), 1.9, loud, vibrato=.6, attack=.05, release=1.2, press=1.0), .34)
    put(out, voices(('D3', 'A3'), 1.7, (560, 1000, 2600), 1.0, .2), .36, .4)
    return room(out, 1.9, .45, 3600)


def into_river():
    """One long breath out; drops, more and more, and then only water."""
    out = put(silence(4.2), breath(1.3, 320, 3000, .2), 0, .45)
    put(out, gliding(hz('A4'), hz('D4'), 1.8, .6, .1, attack=.1, release=.9, press=.6), 0)
    for i in range(26):
        at = .25 + 1.9 * (i / 26) ** .8 + RNG.uniform(0, .05)
        f = RNG.uniform(420, 980)
        long = .12
        put(out, np.sin(TAU * np.cumsum(f * (1 + 1.4 * (axis(long) / long) ** 2)) / SR) * np.exp(-axis(long) * 30) * np.minimum(1, axis(long) / .003), at, RNG.uniform(.2, .45))
        if i % 3 == 0:
            put(out, bead(hz(('A5', 'F5', 'D5', 'C5', 'A4', 'F4', 'D4', 'D4', 'D4')[i // 3]), 1.2, 4), at, .2)
    t = axis(3.0)
    put(out, noise(3.0, 90, 800) * np.sin(math.pi * t / 3.0) ** .8 * (.8 + .2 * wander(3.0, 2)), .9, .55)
    put(out, voices(('D3', 'F3', 'A3'), 2.4, (430, 880, 2400), 1.2, .5), 1.2, .3)
    return room(out, 2.0, .48, 2600)


def out_of_river():
    """The river gives back: the water rises, a breath, and three voices and the whole chord behind it."""
    out = silence(4.6)
    t = axis(.9)
    put(out, noise(.9, 200, 3600) * (t / .9) ** 2.2, 0, .7)
    put(out, breath(.8, 450, 4200, .88), .1, .55)
    put(out, noise(.7, 700, 8000) * np.exp(-axis(.7) * 7), .88, .5)
    put(out, boom(44, 1.8, 2.3), .88, 1.3)
    put(out, bell(hz('D4'), 2.6), .88, .7)
    for i, (note, loud) in enumerate((('D3', .8), ('A3', .75), ('D4', .75), ('F#4', .7), ('A4', .7), ('D5', .75))):
        put(out, violin(hz(note), 2.7 - .08 * i, loud, attack=.09, release=1.3, press=.8), .9 + .03 * i)
    for i, (note, mouth) in enumerate((('A3', (640, 1250, 2900)), ('D4', (520, 1150, 2700)), ('F#4', (420, 900, 2450)))):
        put(out, voices((note,), 2.3, mouth, .7, .3), .95 + .18 * i, .4)
    for i, note in enumerate(('D6', 'A6', 'F#6', 'D7', 'A6')):
        put(out, bead(hz(note), 1.3, 4), 1.0 + .13 * i, .18)
    return room(out, 2.2, .5, 4400)


def prayer():
    """Someone far away says a name; a thread by the ear answers."""
    out = silence(2.7)
    put(out, voices(('A3', 'D4'), 1.5, (620, 1250, 2700), 3.0, .4), 0, .4)
    put(out, voices(('F4',), .8, (480, 1500, 2600), 4.0, .35), .55, .25)
    put(out, pluck_string(hz('D5'), 1.1, .3), .8, .4)
    for i, note in enumerate(('D6', 'A5', 'D6')):
        put(out, bead(hz(note), 1.3, 3.6), .8 + .17 * i, .3)
    put(out, violin(hz('A4'), 1.4, .3, attack=.4, release=.7, press=.5), .85)
    return room(out, 1.8, .5, 3600)


SOUNDS = {
    'movement_1': (movement_1,), 'movement_2': (movement_2,), 'movement_3': (movement_3,), 'crescendo': (crescendo,),
    'phrase': (phrase,), 'gentle': (gentle,), 'tuning': (tuning,), 'sour': (sour,), 'score_written': (score_written,),
    'pluck': (lambda: pluck(0), lambda: pluck(1), lambda: pluck(2)), 'snap': (snap,),
    'thread': (lambda: thread(0), lambda: thread(1), lambda: thread(2)), 'ripple': (ripple,), 'pry': (pry,), 'read': (read,),
    'premonition': (premonition,), 'foretell_true': (foretell_true,), 'word': (word,), 'vow': (vow,), 'fall_here': (fall_here,),
    'lived': (lived,), 'trauma': (trauma,),
    # keys 5 and 6 (new ones always at the end: the place in this list seeds the chance in a sound)
    'body_falls': (body_falls,), 'cloth': (cloth,), 'death_arranged': (death_arranged,), 'rise': (rise,), 'bend_wrong': (bend_wrong,),
    'bend_right': (bend_right,), 'knot': (knot,), 'meeting': (meeting,), 'form': (form,), 'form_ends': (form_ends,),
    'loom': (lambda: loom(0), lambda: loom(1), lambda: loom(2)), 'judge_cut': (judge_cut,), 'destiny': (destiny,),
    # keys 7 and 8
    'shuttle': (shuttle,), 'weave': (weave,), 'backlash': (backlash,), 'sky_falls': (sky_falls,), 'heart_stops': (heart_stops,), 'web': (web,),
    'past': (past,), 'new_fate': (new_fate,), 'blade_drawn': (blade_drawn,), 'blade_cut': (blade_cut,), 'sever': (sever,),
    'judgement_begins': (judgement_begins,), 'judgement_falls': (judgement_falls,), 'river': (river,), 'edict': (edict,), 'edict_comes': (edict_comes,),
    'into_river': (into_river,), 'out_of_river': (out_of_river,), 'prayer': (prayer,),
}

SUBTITLES = {
    'movement_1': 'A violin begins', 'movement_2': 'The violin rises', 'movement_3': 'The violin races', 'crescendo': 'The violin cries out',
    'phrase': 'A few cutting notes', 'gentle': 'A gentle violin plays', 'tuning': 'A violin is tuned', 'sour': 'A string breaks',
    'score_written': 'Music is written down', 'pluck': 'A string is plucked', 'snap': 'A thread snaps', 'thread': 'A thread glimmers',
    'ripple': 'A drop falls into a dark river', 'pry': 'Threads begin to hum', 'read': 'A fate is read', 'premonition': 'A thread twitches',
    'foretell_true': 'It happens as foretold', 'word': 'A Word of fate is spoken', 'vow': 'A thread is pulled through cloth',
    'fall_here': 'A bell tolls for the living', 'lived': 'A heart goes on', 'trauma': 'The worst moment returns',
    'body_falls': 'A body falls', 'cloth': 'A sheet settles over someone', 'death_arranged': 'A death goes as arranged', 'rise': 'The dead draw breath',
    'bend_wrong': 'A note is bent out of tune', 'bend_right': 'A note comes true', 'knot': 'A knot is pulled tight', 'meeting': 'Two tunes become one',
    'form': 'Three voices breathe in', 'form_ends': 'Three voices breathe out', 'loom': 'A loom clacks', 'judge_cut': 'A long blade falls',
    'destiny': 'A thread is wound on a spindle',
    'shuttle': 'A shuttle runs through', 'weave': 'A pattern is woven', 'backlash': 'Threads snap back', 'sky_falls': 'The sky falls', 'heart_stops': 'A heart stops',
    'web': 'A web is strung', 'past': 'A past is sewn in', 'new_fate': 'A new fate opens', 'blade_drawn': 'A long blade is drawn', 'blade_cut': 'A thin blade cuts',
    'sever': 'A fate is cut through', 'judgement_begins': 'The sky goes dark', 'judgement_falls': 'A giant blade falls', 'river': 'A dark river flows',
    'edict': 'An end is spoken', 'edict_comes': 'An end comes', 'into_river': 'A body comes apart into drops', 'out_of_river': 'Someone steps out of the river',
    'prayer': 'A distant prayer',
}


LOUDNESS = 10 ** (-16.5 / 20)       # the middle of the mod's other sounds, measured the way an ear hears (A-weighted)
QUIET = {'thread': 5, 'premonition': 2, 'vow': 2, 'read': 4, 'score_written': 3, 'gentle': 1.5, 'tuning': 3,
         'loom': 5, 'cloth': 2, 'knot': 2, 'body_falls': 1, 'shuttle': 3, 'weave': 1, 'blade_cut': 3, 'river': 4, 'prayer': 4}     # dB below that
PEAK = .8


def loudness(sound):
    """The loudest 0.4 seconds, A-weighted: deep bass counts for little, as it does on most speakers."""
    f2 = np.fft.rfftfreq(len(sound), 1 / SR) ** 2
    ear = 1.259 * 12194 ** 2 * f2 ** 2 / ((f2 + 20.6 ** 2) * np.sqrt((f2 + 107.7 ** 2) * (f2 + 737.9 ** 2)) * (f2 + 12194 ** 2))
    heard = np.fft.irfft(np.fft.rfft(sound) * ear, len(sound)) ** 2
    window = int(SR * .4)
    return math.sqrt(max(np.mean(heard[i:i + window]) for i in range(0, max(1, len(heard) - window), SR // 50)))


def finish(sound, quieter=0.0):
    """Trim it, take the boom out of the way of the rest, and bring every sound to one loudness."""
    loud = np.nonzero(np.abs(sound) > .004 * np.max(np.abs(sound)))[0]
    sound = sound[:loud[-1] + 1] - np.mean(sound)
    f = np.fft.rfftfreq(len(sound), 1 / SR)
    sound = np.fft.irfft(np.fft.rfft(sound) * (1 - .6 / (1 + (f / 110) ** 4)), len(sound))        # the bass 8 dB down
    n = min(len(sound) // 4, int(SR * .06))
    sound[-n:] *= np.linspace(1, 0, n)
    sound[:40] *= np.linspace(0, 1, 40)
    gain = min(LOUDNESS * 10 ** (-quieter / 20) / loudness(sound), 2 * PEAK / np.max(np.abs(sound)))
    return PEAK * np.tanh(sound * gain / PEAK) / max(np.tanh(np.max(np.abs(sound)) * gain / PEAK), .8)


def told(name, s):
    spectrum = np.abs(np.fft.rfft(s)) ** 2
    f = np.fft.rfftfreq(len(s), 1 / SR)
    total = np.cumsum(spectrum) / np.sum(spectrum)
    print(f'{name:16s} {len(s) / SR:5.2f} s  peak {np.max(np.abs(s)):.2f}  loud {20 * math.log10(loudness(s)):6.1f} dB  '
          f'10/50/90% of its power below {f[np.searchsorted(total, .1)]:5.0f} {f[np.searchsorted(total, .5)]:5.0f} {f[np.searchsorted(total, .9)]:6.0f} Hz')


def main(assets, only=None):
    global RNG
    folder = os.path.join(assets, 'sounds/blade_of_fate')
    os.makedirs(folder, exist_ok=True)
    out, events, lang = [], {}, {}
    for number, (name, makers) in enumerate(SOUNDS.items()):
        files = []
        for i, make in enumerate(makers):
            file = name if len(makers) == 1 else f'{name}_{i + 1}'
            files.append({'name': f'circle_of_inevitability:blade_of_fate/{file}'})
            out.append(os.path.join(folder, file + '.ogg'))
            if only and name not in only:
                continue
            RNG = np.random.default_rng(901 + number * 10 + i)                          # the same every time it is made
            samples = finish(make(), QUIET.get(name, 0))
            subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 's16le', '-ar', str(SR), '-ac', '1', '-i', 'pipe:0', '-c:a', 'libvorbis',
                            '-q:a', '4', '-map_metadata', '-1', out[-1]], input=np.asarray(samples * 32767, dtype='<i2').tobytes(), check=True)
            told(file, samples)
        key = f'subtitles.circle_of_inevitability.blade_of_fate.{name}'
        events['blade_of_fate.' + name] = {'subtitle': key, 'sounds': files}
        lang[key] = SUBTITLES[name]
    # read and written back at once: others write these two files too
    for path, new, ascii_, end in ((os.path.join(assets, 'sounds.json'), events, True, ''), (os.path.join(assets, 'lang/en_us.json'), lang, False, '\n')):
        with open(path, encoding='utf-8') as f:
            data = json.load(f)
        data.update(new)
        with open(path, 'w', encoding='utf-8') as f:
            f.write(json.dumps(data, indent=2, ensure_ascii=ascii_) + end)
    return out


if __name__ == '__main__':
    args = sys.argv[1:]
    only = None
    if '--only' in args:
        i = args.index('--only')
        only = set(args[i + 1].split(','))
        args = args[:i] + args[i + 2:]
    main(args[0], only)
