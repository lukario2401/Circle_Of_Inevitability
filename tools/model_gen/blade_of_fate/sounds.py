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


SOUNDS = {
    'movement_1': (movement_1,), 'movement_2': (movement_2,), 'movement_3': (movement_3,), 'crescendo': (crescendo,),
    'phrase': (phrase,), 'gentle': (gentle,), 'tuning': (tuning,), 'sour': (sour,), 'score_written': (score_written,),
    'pluck': (lambda: pluck(0), lambda: pluck(1), lambda: pluck(2)), 'snap': (snap,),
    'thread': (lambda: thread(0), lambda: thread(1), lambda: thread(2)), 'ripple': (ripple,), 'pry': (pry,), 'read': (read,),
    'premonition': (premonition,), 'foretell_true': (foretell_true,), 'word': (word,), 'vow': (vow,), 'fall_here': (fall_here,),
    'lived': (lived,), 'trauma': (trauma,),
}

SUBTITLES = {
    'movement_1': 'A violin begins', 'movement_2': 'The violin rises', 'movement_3': 'The violin races', 'crescendo': 'The violin cries out',
    'phrase': 'A few cutting notes', 'gentle': 'A gentle violin plays', 'tuning': 'A violin is tuned', 'sour': 'A string breaks',
    'score_written': 'Music is written down', 'pluck': 'A string is plucked', 'snap': 'A thread snaps', 'thread': 'A thread glimmers',
    'ripple': 'A drop falls into a dark river', 'pry': 'Threads begin to hum', 'read': 'A fate is read', 'premonition': 'A thread twitches',
    'foretell_true': 'It happens as foretold', 'word': 'A Word of fate is spoken', 'vow': 'A thread is pulled through cloth',
    'fall_here': 'A bell tolls for the living', 'lived': 'A heart goes on', 'trauma': 'The worst moment returns',
}


LOUDNESS = 10 ** (-16.5 / 20)       # the middle of the mod's other sounds, measured the way an ear hears (A-weighted)
QUIET = {'thread': 5, 'premonition': 2, 'vow': 2, 'read': 4, 'score_written': 3, 'gentle': 1.5, 'tuning': 3}     # dB below that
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
