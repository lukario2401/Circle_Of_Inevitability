"""Synthesizes the Everlasting Pathway's sounds, and writes their events into sounds.json and their subtitles into the language file.

python3 tools/model_gen/everlasting/sounds.py src/main/resources/assets/circle_of_inevitability [--only song_lead,gate_opens]

Everything here is made of voices: one that speaks, one that sings, many that whisper in no language, and what a voice does to a room.
Round them the metals of the seven gates, paper, stone and, behind the last door, nothing at all.
    sound_kit.py       the workbench: throats and mouths, strings, brass, bells, drums, paper, stone, rooms (numpy only)
    songs.py           the eight melodies, five bars each: song_GATE_1 to 5
    sounds.py          this one: keys 1 to 4 (EverlastingFx), and the list of all of them
    sounds_higher.py   living Secrets, Philosophy, the Mythical Forms (EverlastingFxHigher)
    sounds_highest.py  letters, the True Name, the Heart, creeds, the Ravings (EverlastingFxHighest)
Needs numpy and ffmpeg (with libvorbis). The .ogg files go to sounds/everlasting/, mono 44.1 kHz. A new sound: a function here (or
in a file beside), its line in SOUNDS and in SUBTITLES, and its name in sounds/ModSounds.java (EVERLASTING); EverlastingSoundGameTests
finds what was forgotten. --only takes names or beginnings of names (song_lead: all five bars); the events of all are written every time.
What it makes is the same every time: chance is seeded by the name.
Moments that something on screen should meet: word_lead lands at 0.35 s, word_mixed cuts at 0.25 s, word_formless is a drawn breath, then
nothing, and opens at 0.8 s, gate_opens gives way at 0.8 s, insight sinks in at 1.35 s, praise settles at 0.8 s, critique is struck out at
0.45 s, name_gathers ends at 1.5 s.
"""
import json
import math
import os
import subprocess
import sys
import time
import zlib

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import songs  # noqa: E402
import sound_kit as kit  # noqa: E402
from sound_kit import (SR, TAU, anvil, axis, back, bell, bent, boom, bowl, brass, breath, bubbles, chance, choir, cymbal, dies, even, glass, grind, hard, hill,  # noqa: E402
                       line, lips, music_box, noise, opening, pluck, put, room, rubbed, rung, rustle, shape, silence, sing, skin, smooth, strings, sub, swish, tear,
                       through, thud, tone, tongue, whispers, wood)

PATHWAY = 'everlasting'


# ------------------------------------------------------------------ small things used again and again

def quill_stroke(seconds, low=1900, speed=70):
    """A nib over rough paper."""
    t = axis(seconds)
    teeth = .35 + .65 * np.abs(np.sin(math.pi * np.cumsum(speed * (1 + .4 * kit.wander(seconds, 25))) / SR)) ** 2
    return through(noise(seconds, low, 9500), (low * 1.5, 700, 1), (low * 2.9, 1500, .6), floor=.1) * teeth * hill(seconds, .35, .8, .8) * (.8 + .2 * np.sin(TAU * 9 * t))


def clearly(notes, much=.8):
    """Air between the syllables: 'much' of each is voice."""
    return [(at, long * (much if i < len(notes) - 1 else 1), *rest) for i, (at, long, *rest) in enumerate(notes)]


def led(sound, *points):
    """Its loudness goes through (time, value)."""
    return sound * np.interp(np.arange(len(sound)) / SR, [p[0] for p in points], [p[1] for p in points])


def hush(out, start, end=None):
    """Nothing at all between these times (6 ms to shut)."""
    a, b, n = int(SR * start), int(SR * end) if end else len(out), int(SR * .006)
    out[a - n:a] *= np.linspace(1, 0, n)
    out[a:b] = 0
    return out


def spoken(text, who='tenor', beat=.2, clear=.84, **more):
    """A sung score, but said: no vibrato, the pitch slides, and there is air between the syllables ('clear': how much of each is voice)."""
    return sing(clearly(kit.score(text, beat), clear), who, **{**dict(vibrato=0, effort=.6, glide=.08, scoop=.4, attack=.02, release=.07, waver=.1, breathy=.08), **more})


def rising(sound, low=.1, power=1.5):
    """From almost nothing to all of it."""
    return sound * np.linspace(low, 1, len(sound)) ** power


def crowd(seconds, count=5, who=('tenor', 'bass', 'alto'), pitch=('A2', 'G3'), pace=5.0, **more):
    """Several talk at once, none of them to anyone."""
    out = silence(seconds + .15)
    low, high = kit.midi(pitch[0]), kit.midi(pitch[1])
    for i in range(count):
        put(out, tongue(seconds * chance(.8, 1), who[i % len(who)], chance(low, high), pace * chance(.85, 1.2), size=chance(.92, 1.08), **more), chance(0, seconds * .18), chance(.6, 1))
    return out


def held(notes, who, seconds, vowel='a', count=5, gains=None, **more):
    """A chord of voices."""
    out = silence(seconds + .5)
    for i, note in enumerate(notes):
        kind = who[i % len(who)] if isinstance(who, (tuple, list)) else who
        put(out, choir(f'{note} {seconds} {vowel}', kind, 1, count, **more), 0, gains[i] if gains else 1)
    return out


# ------------------------------------------------------------------ Resonance, mouths, Ravings (passives)

def resonance_stage(i):
    """A voice sinks in: a hum that opens, heard from inside one's own head."""
    note = ('E4', 'D4', 'G4')[i]
    out = put(silence(1.1), sing(f'{note} 1 {("Ma", "Mo", "Mu")[i]}', 'alto', .7, effort=.25, vibrato=.12, attack=.05, release=.3, breathy=.14), 0, 1.3)
    put(out, glass(kit.midi(note) + 24, 1.0, 5), .02, .25)
    put(out, bowl(kit.midi(note) - 12, 1.0), 0, .35)
    return room(out, .9, .35, 2400)


def mouth_opens():
    """A mouth where there was none."""
    out = put(silence(1.5), lips(), 0, .9)
    put(out, breath(.5, True), .03, .32)
    put(out, sing('G3 .3 M, G3 1.5 xa', 'tenor', .5, effort=.35, attack=.06, release=.35, vibrato=.1, breathy=.18), .16, 1)
    put(out, rung(sing('D4 .3 M, D4 1.5 xa', 'alto', .5, effort=.3, attack=.06, release=.35, breathy=.2), 43, .5), .17, .5)
    put(out, whispers(.7, 3, 6), .55, .22)
    return room(out, 1.0, .25, 3000)


def mouth_shuts():
    out = put(silence(.8), sing('F3 .8 aM, D3 .5 M', 'tenor', .26, effort=.35, release=.16, breathy=.2), 0, 1)
    put(out, lips(), .27, 1.1)
    put(out, breath(.35, False), .3, .12)
    return room(out, .7, .2, 2400)


def whispers_(i):
    """Behind the ear, and nobody there. Every two seconds, so none of them ends hard."""
    out = whispers(2.0, 5 + i, 5.2 + .5 * i, .6, .45)
    put(out, tongue(1.6, 'bass', 'E2', 4.4, .5, whisper=.75, size=.8), .25, .9)
    return room(even(out) * shape(len(out) / SR, .12, .45), 1.2, .3, 3600)


def ravings_burst():
    """He speaks through them: three waves of it, out of one mouth."""
    out = silence(3.3)
    put(out, back(breath(.24, False)), 0, .5)
    for wave, (at, loud) in enumerate(((.25, .8), (.9, .9), (1.55, 1.15))):
        long = .72 if wave < 2 else 1.1
        for who, pitch, size, gain in (('bass', 'E2', .74, 1), ('bass', 'B2', .9, .8), ('tenor', 'F3', 1, .7), ('alto', 'E4', 1.05, .45), ('soprano', 'Bb4', 1.1, .3)):
            put(out, tongue(long, who, pitch, 5.6 - .5 * wave, .55, tune=(3, 0, 5, -5), effort=.95, size=size, stops=0), at + chance(0, .02), gain * loud)
        put(out, boom(47 - 4 * wave, .9, 4.5), at, .55 * loud)
        put(out, noise(.5, 150, 2200) * dies(.5, 8), at, .16 * loud)
    out = hard(out, 1.7)
    put(out, whispers(1.6, 6), 1.6, .3)
    return room(out, 1.7, .3, 2800)


# ------------------------------------------------------------------ key 1: the ladder, the gates, the Words

SCALE = ('A2', 'C3', 'D3', 'E3', 'G3', 'A3', 'C4')                     # the seven rungs


def worship():
    """Three seconds up a ladder, a rung for every gate, and at its end one leaves oneself."""
    out = silence(3.9)
    for i, note in enumerate(SCALE):
        put(out, bowl(note, 2.2, .02), .3 * i, .5 - .02 * i)
        put(out, glass(kit.midi(note) + 24, .9, 6), .3 * i, .10)
    put(out, choir('A2 3 u, C3 1 o', 'bass', .78, 6, effort=.2, attack=.5, release=.5, breathy=.12), 0, .7)
    put(out, choir('E3 1.6 u, G3 1.2 uo, A3 1.3 o', 'tenor', .78, 6, effort=.22, attack=.4, release=.5, breathy=.12), .1, .7)
    put(out, sing('A4 1 u, C5 1 uo, E5 2 oa', 'soprano', .5, effort=.2, attack=.35, release=.6, breathy=.22, vibrato=.2), 1.35, .4)
    put(out, swish(1.6, 500, 5200, .75), 1.5, .10)
    return room(out, 2.6, .5, 3200)


def gate_opens():
    """A gate that was cast, not built: the bolt, the hinges, and then what lies behind it leaves it."""
    out = silence(3.6)
    put(out, anvil(170, 1.0, 6), 0, .8)
    put(out, thud(58, 500, .5), 0, .9)
    put(out, grind(1.5, (0, 14), (.6, 44), (1.5, 22), stone=((150, 50, 1), (330, 80, .9), (720, 150, .6), (1650, 420, .3))) * shape(1.5, .06, .5), .12, .75)
    put(out, bent(strings('D3', 1.5, 3, bright=.8, vibrato=0), line(1.5, (0, -4), (.8, 1), (1.5, 0))) * hill(1.5, .5), .15, .25)          # the hinge sings
    put(out, boom(41, 1.8, 2.2), .8, .7)
    for note, who, gain in (('D3', 'bass', .8), ('A3', 'tenor', .8), ('D4', 'tenor', .6), ('F#4', 'alto', .6), ('A4', 'alto', .5), ('E5', 'soprano', .3)):
        put(out, choir(f'{note} 2.2 ua', who, 1, 5, effort=.35, attack=.28, release=.7, breathy=.1), .74, gain)
    put(out, noise(2.2, 1500, 9000) * hill(2.2, .25, 1.6, 1.8), .72, .10)
    for i, note in enumerate(('D6', 'A5', 'F#6', 'E6')):
        put(out, glass(note, 1.4, 3.5), .85 + .17 * i, .10)
    return room(out, 2.4, .4, 3400)


def gate_closes():
    out = silence(2.2)
    put(out, held(('D3', 'A3', 'F#4'), ('bass', 'tenor', 'alto'), .75, 'au', 4, effort=.3, attack=.04, release=.2), 0, .55)
    put(out, grind(.8, (0, 20), (.8, 52), stone=((150, 50, 1), (330, 80, .9), (720, 150, .6), (1650, 420, .3))) * hill(.8, .8), 0, .7)
    put(out, hard(put(silence(1.2), thud(46, 420, 1.2) + boom(38, 1.2, 4)), 2), .8, 1.2)
    put(out, anvil(150, 1.1, 5), .8, .7)
    put(out, anvil(410, .3, 16), 1.12, .4)                                                                   # the bolt
    return room(opening(out, (0, 9000), (.75, 5000), (.95, 2200)), 1.9, .35, 2200)


def insight():
    """Something is understood: three small lights, and at 1.35 s it sinks in."""
    out = silence(2.3)
    for i, (note, at) in enumerate((('A5', 0), ('E6', .16), ('C#6', .32), ('A6', .5))):
        put(out, glass(note, 1.5, 3.4), at, .5 - .05 * i)
    put(out, sing('E5 .9 u, A5 .9 ui, E5 .7 uM', 'soprano', .5, effort=.15, attack=.16, release=.4, breathy=.22, vibrato=.15), .1, .55)
    put(out, swish(.55, 700, 5000, .92), .8, .16)
    put(out, bowl('A3', .95, .015), 1.35, .7)
    put(out, held(('A3', 'E4'), ('tenor', 'alto'), .35, 'M', 3, effort=.2, attack=.05, release=.4), 1.35, .8)
    return room(out, 1.7, .4, 4200)


def word_lead():
    """One word, and it weighs something. It lands at 0.35 s."""
    out = silence(1.7)
    put(out, spoken('D2 1.3 do, A1 2.2 om', 'bass', .2, effort=.75, size=.8, release=.3), 0, 1.5)
    put(out, spoken('D3 1.3 do, A2 2.2 om', 'bass', .2, effort=.6, release=.3), .01, .8)
    put(out, swish(.33, 120, 900, .95), .02, .25)
    for i in range(6):
        put(out, anvil(chance(700, 1100), .18, 22), .05 + .05 * i, .10)                                       # its chain runs out
    put(out, hard(thud(44, 360, .9), 2.4), .35, 1.1)
    put(out, bell('D3', 1.3, 1.6, .5), .35, .4)
    return room(out, 1.1, .28, 1500)


def word_tin():
    """Said kindly. Nobody has ever been able to be angry at it."""
    out = silence(1.7)
    put(out, sing('G4 .7 lu, E5 .6 la, C5 1.7 ao', 'alto', .28, effort=.3, vibrato=.28, attack=.05, release=.35, breathy=.13, scoop=.6), 0, 1.1)
    put(out, sing('E4 .7 lu, G4 .6 la, G4 1.7 ao', 'alto', .28, effort=.22, vibrato=.28, attack=.05, release=.35, breathy=.13), .02, .5)
    for note, at, gain in (('C5', .36, .45), ('G5', .42, .3), ('E6', .5, .16)):
        put(out, bell(note, 1.2, 1.6, .5, False), at, gain)
    return room(out, 1.3, .35, 3800)


def word_bronze():
    """Not loud: large. The air goes out of its way."""
    out = silence(2.2)
    shout = spoken('G2 .4 ho, G2 2.2 oa, D2 .8 a', 'bass', .2, effort=1, size=.84, attack=.012, release=.18)
    put(out, shout, 0, 1.4)
    put(out, spoken('D3 .4 ho, D3 2.2 oa, B2 .8 a', 'tenor', .2, effort=1, attack=.012, release=.18), .008, .9)
    put(out, brass('G2', .75, 1, 4, .015, .2), 0, .7)
    out = hard(out, 1.8)
    rolls = noise(1.9, 60, 1500) * (dies(1.9, 2.6) * (.55 + .45 * np.clip(kit.wander(1.9, 13) + .3, 0, 1)))
    put(out, rolls, .05, .55)
    put(out, noise(.12, 500, 7000) * dies(.12, 40), 0, .5)
    put(out, boom(43, 1.4, 3.4), 0, .8)
    return room(out, 1.8, .3, 1800)


def word_iron():
    """Said before you have heard it."""
    out = silence(.95)
    put(out, spoken('C5 .3 ti, G5 .4 zi', 'soprano', .16, effort=.5, release=.05, teeth=1.6), 0, .8)
    put(out, swish(.42, 900, 9500, .45), 0, .8)
    put(out, bent(swish(.42, 1600, 6000, .5), line(.42, (0, 7), (.42, -9))), .02, .5)
    for i in range(9):
        put(out, glass(('D6', 'F6', 'A6', 'E6', 'G6', 'D7', 'A6', 'F6', 'D6')[i], .3, 13), .02 + .034 * i, .30 - .02 * i)
    put(out, noise(.05, 3000, 11000) * dies(.05, 70), .37, .35)
    return room(out, .7, .22, 5200)


def word_mixed():
    """A word with an edge. It is through at 0.25 s."""
    out = silence(1.2)
    put(out, spoken('E3 .5 kra, F3 .6 a, E3 .4 xt', 'tenor', .2, effort=1, size=.93, attack=.008, release=.05, teeth=1.5), 0, 1.3)
    put(out, spoken('E2 .5 kra, F2 .6 a, E2 .4 x', 'bass', .2, effort=1, attack=.008, release=.05), 0, .9)
    out = hard(out, 2.2)
    blade = noise(.5, 2600, 12000) * hill(.5, .42, 3, 1.2)
    put(out, blade, .05, .5)
    for ratio, gain in ((1, 1), (1.47, .7), (2.09, .6), (2.56, .35)):
        put(out, np.sin(TAU * 1730 * ratio * axis(.7)) * dies(.7, 7, .003), .25, .09 * gain)
    put(out, tear(.22, 1.6), .26, .28)
    put(out, thud(70, 700, .25), .26, .5)
    return room(out, .8, .2, 3600)


def word_silver():
    """A finger on every lip."""
    out = silence(1.7)
    hush = through(noise(1.05, 1500, 9500), (2500, 500, 1), (4100, 900, .75), floor=.06) * hill(1.05, .2, 1.0, 1.7)
    put(out, hush, 0, .55)
    put(out, sing('A4 .2 S, E4 1.6 u, D4 .8 uM', 'alto', .42, effort=.12, vibrato=.1, attack=.08, release=.35, breathy=.3), .02, .8)
    for note, at, gain in (('E5', .12, .35), ('B5', .2, .2), ('A6', .3, .08)):
        put(out, music_box(note, 1.4), at, gain)
    return room(opening(out, (0, 12000), (.5, 7000), (1.4, 1400), (1.7, 900)), 1.6, .4, 2600)


def word_gold():
    """Seen rather than heard."""
    out = silence(1.7)
    put(out, sing('G5 .25 la, C6 1.5 a', 'soprano', .4, effort=.6, vibrato=.4, attack=.03, release=.35), 0, .55)
    put(out, held(('C4', 'G4', 'E5'), ('tenor', 'alto', 'soprano'), .5, 'a', 4, effort=.55, attack=.02, release=.4), .03, .8)
    put(out, noise(.9, 2200, 14000) * dies(.9, 5.5, .012), .02, .42)
    put(out, boom(62, .6, 7), .02, .4)
    for i, note in enumerate(('C6', 'E6', 'G6', 'C7', 'E7')):
        put(out, glass(note, 1.2, 4), .03 + .035 * i, .22 - .02 * i)
    return room(out, 1.5, .35, 6500)


def word_formless():
    """Breath is drawn. Nothing. Then it has been said (0.8 s)."""
    out = silence(2.6)
    put(out, back(breath(.5, False)) * np.linspace(.35, 1, int(SR * .5)), 0, .22)
    word = np.zeros(int(SR * 1.5))
    for i, (note, who) in enumerate((('B1', 'bass'), ('F2', 'bass'), ('E3', 'tenor'), ('Bb3', 'tenor'), ('Eb4', 'alto'), ('A4', 'soprano'))):
        one = spoken(f'{note} .1 g, {note} .7 ou, {note} .6 ua', who, 1, effort=.8, release=.12, attack=.008, scoop=0)
        put(word, bent(back(one), line(len(one) / SR, (0, 3 if i % 2 else -3), (1.4, -4 if i % 2 else 4))), 0, 1 if i < 4 else .55)
    word = hard(word + .5 * rung(word, 71), 1.8) * line(1.5, (0, 1), (.8, .7), (1.2, .25), (1.5, 0))
    put(out, word, .8, 1)
    put(out, sub(line(1.7, (0, 62), (1.7, 27)), 1.7, .005, .8, 1.8, 2.5), .8, .9)
    put(out, noise(.4, 80, 3000) * dies(.4, 12, .001), .8, .5)
    return hush(room(out, 1.5, .25, 1700), .5, .797)


# ------------------------------------------------------------------ key 2: Commentary

def quill(i):
    """A remark is written down, and underlined."""
    out, at = silence(.75), 0
    for _ in range(3 + i):
        long = chance(.05, .085)
        put(out, quill_stroke(long, chance(1700, 2500), 80), at, chance(.6, .9))
        at += long + chance(.012, .03)
    put(out, quill_stroke(.2, 2300, 120), at + .03, 1.2)
    put(out, noise(.012, 1500, 8000) * dies(.012, 240, .0005) + .4 * np.sin(TAU * 320 * axis(.012)), at + .22, .9)       # the full stop
    return room(out, .35, .12, 4000)


def praise():
    """Well done. The laurel comes down at 0.8 s."""
    out = silence(2.2)
    for i, note in enumerate(('C4', 'E4', 'G4', 'C5', 'E5', 'G5')):
        put(out, pluck(note, 1.7, .5, .06, decay=.7), .075 * i, .8)
    put(out, sing('E4 1 na, G4 .8 a, C5 2 a', 'alto', .34, effort=.35, vibrato=.3, attack=.06, release=.4, breathy=.1), .05, .7)
    put(out, held(('C4', 'G4', 'E5'), ('tenor', 'alto', 'soprano'), .75, 'a', 4, effort=.3, attack=.1, release=.5), .76, .75)
    for i, note in enumerate(('C6', 'G6', 'E6')):
        put(out, glass(note, 1.2, 4), .8 + .06 * i, .2)
    return room(out, 1.5, .32, 4200)


def critique():
    """The blow is sketched, struck out (0.45 s), and somebody clicks their tongue."""
    out = silence(1.25)
    for at, long in ((0, .1), (.11, .07), (.19, .12), (.32, .08)):
        put(out, quill_stroke(long, 1600, 65), at, .6)
    put(out, quill_stroke(.3, 1250, 130), .45, 1.5)
    put(out, swish(.3, 600, 4500, .5), .45, .25)
    for at in (.84, .98):
        put(out, wood(1500, .06) * .6 + noise(.06, 1800, 6500) * dies(.06, 120, .0006), at, .5)
        put(out, breath(.07, True), at + .012, .12)
    return room(out, .45, .15, 3600)


def murmur(i):
    """Someone who has an opinion about everything, half aloud."""
    out = tongue(1.05, ('tenor', 'alto')[i % 2], ('C3', 'A3')[i % 2], 7.2, .45, tune=((0, 3, 1, -4), (2, 0, 4, -3), (0, 5, 0, -5), (3, 1, 2, -2))[i], effort=.35, breathy=.2, stops=.05)
    return room(tone(out, (100, 0), (1500, 0), (5000, -8)) * shape(len(out) / SR, .02, .12), .5, .18, 2600)


def warned(i):
    """A tick of the tongue, close to the ear."""
    out = silence(.42)
    for at, pitch, gain in ((0, 1350, 1), (.085, 1750, .8)):
        put(out, np.sin(TAU * pitch * (1 + .08 * (i - 1)) * axis(.05)) * dies(.05, 95, .0006) + .5 * noise(.05, 1500, 7000) * dies(.05, 160, .0005), at, gain)
    put(out, glass(('B5', 'C6', 'A5')[i], .33, 13), .085, .28)
    put(out, noise(.12, 900, 5000) * hill(.12, .3), .11, .06)
    return out


def review_stamp():
    """The verdict comes down on it."""
    out = silence(.95)
    put(out, hard(thud(92, 1100, .3), 3), 0, .5)
    put(out, noise(.05, 700, 6000) * dies(.05, 60, .0005), 0, 1.0)
    put(out, wood(330, .2) + .6 * wood(210, .2), .002, .8)
    put(out, anvil(520, .3, 15), .004, .16)
    put(out, rustle(.35, 40), .06, .3)
    put(out, spoken('E3 .5 ha', 'tenor', .2, effort=.5, breathy=.3), .02, .14)
    return room(hard(out, 3.2), .7, .24, 2600)


# ------------------------------------------------------------------ key 3: Oratory

def address(sentence):
    """A speech in no language. The first sentence asks for quiet, the second explains, the third is why people stood up."""
    score_ = ('D3 .8 na, F3 .6 re, E3 .5 vo, D3 1.1 na, r .3, F3 .5 le, G3 1.2 to, F3 1.6 na',
              'F3 .6 ke, G3 .5 lo, A3 1.0 ra, G3 .4 ne, A3 .5 vi, Bb3 1.3 to, r .2, A3 .5 ma, G3 .6 re, A3 1.8 na',
              'A3 .6 e, A3 .4 vo, C4 1.2 ra, r .2, A3 .4 ke, C4 .5 le, D4 1.5 to, r .2, D4 .5 na, E4 .5 ro, F4 2.6 ha')[sentence]
    beat = (.205, .195, .185)[sentence]
    speech = spoken(score_, 'tenor', beat, clear=.6, effort=(.5, .65, .9)[sentence], vibrato=.12, scoop=.7, waver=.12, release=.035, teeth=1.8)
    out = put(silence(len(speech) / SR + .7), speech, 0, 1.5)
    long = len(speech) / SR
    chords = (('D3', 'A3'), ('D3', 'A3', 'F4'), ('D3', 'A3', 'D4', 'F#4', 'A4'))[sentence]
    for note in chords:                                                                                       # what a room does when it listens
        put(out, strings(note, long + .4, 4, 1, .5, .5, bright=.3 + .1 * sentence, swell=((0, .4), (long, 1.2))), 0, .08 + .02 * sentence)
    if sentence:
        put(out, skin(55, .9, .4, .2, 5), 0, .5)
    if sentence == 2:
        for note in ('D3', 'A3', 'D4'):
            put(out, brass(note, 1.0, .8, 3, .05, .3), long - .75, .5)
        put(out, choir('D4 .5 ha, D4 .5 a', 'tenor', 1, 10, effort=.7, attack=.03, release=.3), long - .72, .6)
        put(out, cymbal(1.3, 3), long - .72, .25)
    return room(out, 1.4, .13, 3000)


def hand_raised():
    """Wait. A hand goes up, and the room holds its breath."""
    out = put(silence(1.5), rustle(.16, 50), 0, .7)
    put(out, swish(.3, 400, 4200, .8), 0, .45)
    put(out, breath(.35, True), .02, .3)
    put(out, held(('A2', 'E3', 'B3', 'E4'), ('bass', 'tenor', 'tenor', 'alto'), .55, 'a', 4, effort=.45, attack=.03, release=.45), .25, .9)
    put(out, bowl('E4', 1.2, .004), .25, .55)
    put(out, thud(74, 380, .3), .25, .5)
    return room(out, 1.4, .35, 3000)


def cut_off(i):
    """In the middle of a wo"""
    out = silence(.6)
    before = tongue(.16, ('tenor', 'bass', 'alto')[i], ('A2', 'E2', 'F3')[i], 8, .2, effort=.9, stops=0)[:int(SR * .13)]
    before[-20:] *= np.linspace(1, 0, 20)
    put(out, before, 0, .9)
    snap = put(silence(.4), noise(.012, 1200, 11000) * dies(.012, 260, .0004), 0, 1.6)
    put(snap, bent(pluck(('A4', 'G4', 'C5')[i], .4, .9, 0, decay=3), line(.4, (0, 5), (.4, -7))), 0, .9)       # a string that was tight
    put(snap, noise(.2, 2500, 10000) * dies(.2, 34), 0, .4)
    put(out, snap, .13, 1.1)
    put(out, thud(105, 700, .2), .13, .25)
    return room(hard(out, 1.8), .4, .16, 4000)


def eyes_open():
    """All round, lids. Then none of them blinks."""
    out = silence(2.0)
    for i in range(14):
        at = .03 + .7 * (i / 14) ** 1.2 + chance(0, .02)
        put(out, bubbles(.05, 2, 700, 2400, .018) + noise(.05, 1500, 6000) * dies(.05, 130, .001) * .5, at, chance(.3, .7))
    for note, gain in (('E4', .5), ('F4', .45), ('B4', .35), ('C5', .3)):
        put(out, strings(note, 1.5, 3, 1, .5, .35, vibrato=.05, bright=.55, tremolo=11, swell=((0, .2), (1.0, 1.2), (1.5, .7))), .05, gain)
    put(out, choir('E3 1.3 xa', 'tenor', 1, 6, effort=.3, attack=.5, release=.4, breathy=.2), .1, .7)
    put(out, boom(58, .7, 6), .78, .5)
    return room(out, 1.3, .3, 3400)


def persuade():
    """Close to the ear, very reasonable."""
    out = silence(1.9)
    line_ = 'E3 .7 lu, D3 .6 na, F3 .9 ve, E3 .6 ra, C3 1.7 na'
    put(out, spoken(line_, 'tenor', .235, effort=.28, breathy=.24, attack=.04, release=.22, glide=.13, vibrato=.06), 0, 1.3)
    put(out, spoken(line_, 'alto', .235, whisper=1, attack=.04, release=.2), .03, .55)
    put(out, held(('C3', 'G3', 'E4'), ('bass', 'tenor', 'alto'), 1.2, 'M', 3, effort=.15, attack=.35, release=.4), .05, .6)
    put(out, rubbed('G5', 1.6, .6, .7), .1, .05)
    return room(out, 1.0, .25, 3000)


def doubt():
    """Two who ask the same thing, and do not agree."""
    out = silence(2.5)
    asks = ('C4 .7 ma, B3 .5 le, D4 .5 no, F4 1.3 rai', 'E4 .6 so, D4 .5 na, E4 .6 vi, A4 1.4 mai')
    put(out, spoken(asks[0], 'tenor', .21, whisper=.55, breathy=.2, effort=.3, release=.15), 0, 1.0)
    put(out, spoken(asks[1], 'alto', .21, whisper=.55, breathy=.2, effort=.3, release=.15), .75, .9)
    put(out, back(spoken(asks[0], 'alto', .2, whisper=.7, effort=.3)), 1.2, .5)
    for note, at, gain in (('B4', 0, .14), ('C5', .3, .13), ('F5', .8, .10), ('E5', 1.0, .08)):
        put(out, bent(rubbed(note, 1.7, .5, .8), line(1.7, (0, 0), (1.7, .9))), at, gain)
    put(out, whispers(1.8, 4), .4, .16)
    return room(out, 1.7, .42, 2600)


# ------------------------------------------------------------------ key 4: beginning and end of a song

def song_starts():
    """A breath, a pitch to go by, and the first of it."""
    out = put(silence(1.8), lips(.5), 0, .5)
    put(out, breath(.42, True), 0, .5)
    put(out, sing('A3 .4 M, A3 1.3 Mo', 'tenor', .5, effort=.3, attack=.1, release=.4, vibrato=.15, breathy=.1), .38, 1)
    put(out, sing('E4 .4 M, E4 1.2 Mo', 'alto', .5, effort=.28, attack=.1, release=.4, vibrato=.15, breathy=.12), .46, .75)
    for note, at in (('A3', .4), ('E4', .46), ('A4', .52)):
        put(out, pluck(note, 1.3, .35, .2), at, .35)
    return room(out, 1.7, .36, 3600)


def song_ends():
    """The last note, let go of."""
    out = put(silence(1.9), sing('G4 .8 a, E4 .7 a, C4 2.1 aM', 'alto', .34, effort=.3, attack=.05, release=.6, vibrato=.25, breathy=.12), 0, 1)
    put(out, sing('E4 .8 a, C4 .7 a, G3 2.1 aM', 'tenor', .34, effort=.28, attack=.05, release=.6, vibrato=.2, breathy=.12), .02, .6)
    for note, at in (('C3', .5), ('G3', .53), ('C4', .56), ('E4', .6)):
        put(out, pluck(note, 1.3, .35, .15), at, .35)
    put(out, breath(.6, False), 1.0, .14)
    return room(out, 1.8, .36, 3200)


def song_breaks():
    """It is knocked out of the hand."""
    out = silence(1.3)
    choked = sing('A4 .5 a 1.3, Bb4 .18 a 1.4, E4 .12 xg', 'alto', .5, effort=.95, attack=.01, release=.03, waver=.4)
    put(out, bent(choked, line(len(choked) / SR, (0, 0), (.22, .5), (.34, -5))), 0, 1)
    for i, note in enumerate(('E4', 'B3', 'G4')):                                                             # its strings go, one after another
        put(out, bent(pluck(note, .6, .9, 0, decay=2.5), line(.6, (0, 3), (.6, -8))), .2 + .045 * i, .7)
    put(out, noise(.3, 1800, 9000) * dies(.3, 16), .21, .5)
    for i in range(12):
        put(out, glass(chance(1500, 4600), .35, 14), .24 + chance(0, .4) ** 1.2, chance(.06, .16))
    put(out, thud(76, 520, .3), .22, .7)
    return room(out, .9, .25, 3600)


# ------------------------------------------------------------------ the list

def several(make, count):
    return tuple(lambda i=i: make(i) for i in range(count))


SOUNDS = {
    'resonance_stage': several(resonance_stage, 3), 'mouth_opens': (mouth_opens,), 'mouth_shuts': (mouth_shuts,), 'whispers': several(whispers_, 3),
    'ravings_burst': (ravings_burst,), 'worship': (worship,), 'gate_opens': (gate_opens,), 'gate_closes': (gate_closes,), 'insight': (insight,),
    'word_lead': (word_lead,), 'word_tin': (word_tin,), 'word_bronze': (word_bronze,), 'word_iron': (word_iron,), 'word_mixed': (word_mixed,), 'word_silver': (word_silver,),
    'word_gold': (word_gold,), 'word_formless': (word_formless,), 'quill': several(quill, 3), 'praise': (praise,), 'critique': (critique,), 'review_stamp': (review_stamp,),
    'murmur': several(murmur, 4), 'warned': several(warned, 3), 'address_1': (lambda: address(0),), 'address_2': (lambda: address(1),), 'address_3': (lambda: address(2),),
    'hand_raised': (hand_raised,), 'cut_off': several(cut_off, 3), 'eyes_open': (eyes_open,), 'persuade': (persuade,), 'doubt': (doubt,),
    'song_starts': (song_starts,), 'song_ends': (song_ends,), 'song_breaks': (song_breaks,),
}

SUBTITLES = {
    'resonance_stage': 'A voice sinks in', 'mouth_opens': 'A mouth opens', 'mouth_shuts': 'A mouth shuts', 'whispers': 'Whispers', 'ravings_burst': 'Something speaks through someone',
    'worship': 'Someone climbs out of themselves', 'gate_opens': 'A gate opens', 'gate_closes': 'A gate closes', 'insight': 'Something is understood',
    'word_lead': 'A leaden word falls', 'word_tin': 'A sweet word', 'word_bronze': 'A word like thunder', 'word_iron': 'A quick word', 'word_mixed': 'A cutting word',
    'word_silver': 'A hushed word', 'word_gold': 'A radiant word', 'word_formless': 'An unspoken word', 'quill': 'A quill scratches', 'praise': 'Praise',
    'critique': 'Something is struck out', 'review_stamp': 'A verdict falls', 'murmur': 'Someone comments', 'warned': 'A tongue clicks', 'address_1': 'A speech begins',
    'address_2': 'A speech goes on', 'address_3': 'A speech moves the crowd', 'hand_raised': 'A hand is raised', 'cut_off': 'Someone is cut off', 'eyes_open': 'Eyes open all round',
    'persuade': 'Someone is persuaded', 'doubt': 'Doubt spreads', 'song_starts': 'Someone draws breath to sing', 'song_ends': 'A song ends', 'song_breaks': 'A song breaks off',
}

# dB below the middle of the mod's sounds, and above it
QUIET = {'resonance_stage': 3, 'mouth_shuts': 2, 'whispers': 5, 'quill': 5, 'critique': 3, 'murmur': 4, 'warned': 4, 'cut_off': 1, 'insight': 2, 'word_silver': 1, 'persuade': 1.5, 'doubt': 2,
         'song_starts': 2, 'song_ends': 2, 'mouth_opens': 1}
LOUD = {'ravings_burst': 1.5, 'word_bronze': 1, 'address_3': 1}
FAR = {'song_GATE_n': 40}                                               # attenuation_distance; ModSounds.everlastingCarries must send them as far

SONG_NAMES = {'lead': 'dirge', 'tin': 'serenade', 'bronze': 'anthem', 'iron': 'capriccio', 'mixed': 'war song', 'silver': 'lullaby', 'gold': 'aria', 'formless': 'silence'}
for _gate, _song in SONG_NAMES.items():
    for _bar in range(1, 6):
        SOUNDS[f'song_{_gate}_{_bar}'] = (_gate, _bar)
        _a = 'An' if _song[0] in 'aeiou' else 'A'
        SUBTITLES[f'song_{_gate}_{_bar}'] = (('Something is not sung' if _bar < 5 else 'The Unsung') if _gate == 'formless' else f'{_a} {_song}' if _bar < 5 else f'{_a} {_song} reaches its height')

sys.modules.setdefault('sounds', sys.modules[__name__])                 # they take their small things from here
for _more in ('sounds_higher', 'sounds_highest'):                       # their own SOUNDS, SUBTITLES, QUIET, LOUD, FAR
    if os.path.exists(os.path.join(os.path.dirname(os.path.abspath(__file__)), _more + '.py')):
        _module = __import__(_more)
        for _name in ('SOUNDS', 'SUBTITLES', 'QUIET', 'LOUD', 'FAR'):
            globals()[_name].update(getattr(_module, _name, {}))


# ------------------------------------------------------------------ one level for all of them

LOUDNESS, PEAK = 10 ** (-16.5 / 20), .8                                # as in ../blade_of_fate/sounds.py: the middle of the mod's sounds


def finish(sound, quieter=0.0):
    """Trimmed at both ends, the boom taken out of the way of the rest, brought to one loudness, its peaks rounded."""
    loud = np.nonzero(np.abs(sound) > .006 * np.max(np.abs(sound)))[0]
    sound = sound[max(0, loud[0] - 60):loud[-1] + 1] - np.mean(sound)
    sound = tone(sound, (25, -14), (45, -10), (80, -6.5), (130, -3.2), (240, 0), (20000, 0))
    n = min(len(sound) // 4, int(SR * .08))
    sound[-n:] *= smooth(np.linspace(1, 0, n))
    sound[:40] *= np.linspace(0, 1, 40)
    gain = min(LOUDNESS * 10 ** (-quieter / 20) / kit.loudness(sound), 2.2 * PEAK / np.max(np.abs(sound)))
    sound = PEAK * np.tanh(sound * gain / PEAK) / max(np.tanh(np.max(np.abs(sound)) * gain / PEAK), .8)
    return sound * min(1, LOUDNESS * 10 ** (-quieter / 20) / kit.loudness(sound))


def told(name, s):
    spectrum = np.cumsum(np.abs(np.fft.rfft(s)) ** 2)
    f = np.fft.rfftfreq(len(s), 1 / SR)
    begins = np.nonzero(np.abs(s) > .01 * np.max(np.abs(s)))[0][0] / SR * 1000
    print(f'{name:18s} {len(s) / SR:5.2f} s  peak {np.max(np.abs(s)):.2f}  loud {kit.decibels(kit.loudness(s)):6.1f} dB  begins {begins:4.0f} ms  '
          f'10/50/90% of its power below {" ".join(f"{f[np.searchsorted(spectrum, x * spectrum[-1])]:5.0f}" for x in (.1, .5, .9))} Hz')


# ------------------------------------------------------------------ files, events, subtitles

def files_of(name, makers):
    return [name] if len(makers) == 1 or makers[0] in songs.SONGS else [f'{name}_{i + 1}' for i in range(len(makers))]


def write(path, samples):
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 's16le', '-ar', str(SR), '-ac', '1', '-i', 'pipe:0', '-c:a', 'libvorbis', '-q:a', '3', '-map_metadata', '-1',
                    '-fflags', '+bitexact', path], input=np.asarray(np.clip(samples, -1, 1) * 32767, dtype='<i2').tobytes(), check=True)


def made(names):
    """(file, samples) of every sound asked for."""
    clips = {}
    for name in names:
        makers = SOUNDS[name]
        if makers[0] in songs.SONGS:
            gate, bar = makers
            if gate not in clips:
                clips[gate] = songs.make(gate)
            yield name, clips[gate][bar - 1]
            continue
        for i, (file, make) in enumerate(zip(files_of(name, makers), makers)):
            kit.seed(zlib.crc32(name.encode()) + i)
            yield file, finish(make(), QUIET.get(name, 0) - LOUD.get(name, 0))


def add_after(data, new, prefix):
    """The entries of data with the new ones put after the last key that begins with prefix (at the end if there is none)."""
    old = [(k, v) for k, v in data.items() if k not in new]
    at = max((i + 1 for i, (k, _) in enumerate(old) if k.startswith(prefix)), default=len(old))
    return dict(old[:at] + list(new.items()) + old[at:])


def register(assets):
    """sounds.json and the subtitles, for the whole list. What no longer exists goes."""
    events, lang = {}, {}
    for name, makers in SOUNDS.items():
        far = FAR.get(name) or (FAR['song_GATE_n'] if makers[0] in songs.SONGS else None)
        entries = [{'name': f'circle_of_inevitability:{PATHWAY}/{file}'} for file in files_of(name, makers)]
        if far:
            for entry in entries:
                entry['attenuation_distance'] = far
        key = f'subtitles.circle_of_inevitability.{PATHWAY}.{name}'
        events[f'{PATHWAY}.{name}'] = {'subtitle': key, 'sounds': entries}
        lang[key] = SUBTITLES[name]
    # read and written back at once: others write these two files too
    for path, new, own, near, ascii_, end in ((os.path.join(assets, 'sounds.json'), events, PATHWAY + '.', 'second_law.', True, ''),
                                              (os.path.join(assets, 'lang/en_us.json'), lang, f'subtitles.circle_of_inevitability.{PATHWAY}.', 'subtitles.circle_of_inevitability.second_law.', False, '\n')):
        with open(path, encoding='utf-8') as f:
            data = json.load(f)
        data = {k: v for k, v in data.items() if not k.startswith(own) or k in new}
        text = json.dumps(add_after(data, new, near), indent=2, ensure_ascii=ascii_) + end
        with open(path, 'w', encoding='utf-8') as f:
            f.write(text)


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
