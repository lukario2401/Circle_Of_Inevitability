"""Synthesizes The Fate Spindle's sounds and writes its events into sounds.json and their subtitles into the language file.

python3 tools/model_gen/fate_spindle/sounds.py src/main/resources/assets/circle_of_inevitability [--only a,b]

It belongs to the Eternal Edict Pathway, so its violin, plucked strings, silver beads, steel and dark water are those of
../blade_of_fate/sounds.py, and the heavy blows and the way a layer ends are those of ../last_hourglass/sounds.py. New here:
the spindle itself (whirl(...): wood on a pin, thread hissing round it once in every turn), a silver thread that is rubbed until
it sings (silver(...)), the three women (sung(...): the Gatherer on A, the Weaver on D, the Judge on F), and a great door for the
debts. Everything is in D minor. Needs numpy, Pillow (second_law loads it) and ffmpeg (with libvorbis). The .ogg files go to
sounds/fate_spindle/, mono 44.1 kHz. The same names are in sounds/ModSounds.java (FATE_SPINDLE): a new one here needs its name
there too. It prints of each its length, peak, loudness and where its middle frequency lies.

THE THEME (THEME below) is the thread itself: it winds round D (E, D, Eb, C#) and never comes to rest on it. The spindle opens with
it, the three movements of the Grand Symphony are it, and only sealed, grand_crescendo and last_edict_forgiven let it end on D.

WHEN THINGS STRIKE, in ticks after the sound begins (20 a second), for whatever on screen should meet them:
  unsealed 9 the eye opens, 20 the women's voices | sealing 60 wound up | sealed 6 the eye shuts | sealing_broken 4 | fated_meeting 12
  weaving 24 the knot | weave_true, weave_true_good 0 | sky_falls 10 it lands (begin it 10 ticks before the blow) | catches_fire 3
  web 10 it closes | tangled 12 the knot | tangled_to_death 8 and 20 | tangled_death 6 | scarred 10 it opens | lightning_fate 0
  ladies_stand 4, 12, 20 one after the other | gatherer_leads 6, weaver_leads 6, judge_leads 8 she stands in the light | round_turns 20
  edict_spoken, edict_everyone 0, 8, 16 the three words, 24 it is law | edict_struck 0 | edict_punishes 8 the blade lands | edict_binds 8
  false_death 4 and 9 (knees, body) | false_death_ends 7 | prepared_death 0 the blow, 12 you stand elsewhere | fork_marked 0, 6 it splits
  fork_taken 10 you are back | anchor_set 6 | eternal_life 12 the water shuts | eternal_return 18 you step out
  symphony_rises 60 ticks of one rise, as long as R is held (stop it when it is let go too early) | symphony_plays 0, 3, 6 and 12 the cut
  word_of_fate 8 fear shuts | silenced 3, 7, 11 three stitches | fates_swapped 10 they cross | three_fates 0, 7, 14 | new_fate 6 it opens
  blade_of_fate 8 | blessing_cut 3 | the Judge's blade: blade_drawn 11, blade_swing 2 | judged 2 | judged_end 8
  last_edict_named 0, 10, 20 three voices, 32 it is named | last_edict_dies 8 | last_edict_sleeps 0 | last_edict_leaves 16 the door
  last_edict_serves 6 and 14 (knees), 24 the knot | last_edict_forgiven 8 | last_edict_undone 4 the thread is let go
  debt_calls 0, 16, 32 three knocks | debt_collected 0 the door gives, 40 it shuts
  hunter_comes 0, 11, 21, 30, 38 its steps, 48 the horn | hunter_leaves 3, 10, 16 its steps, 20 it is gone | heart_torn 6 | hearts_mended 17 the first beat | dreamless 28 the eye | blind 10 it is dark
  eyeless 14 the knot | thread_gathered 6 it is on the wood | river_begins 0 a drop, 9 the water | symphony_broken 3
  THE GRAND SYMPHONY has 5 beats of 10 ticks in a bar (3 + 2) and two bars in a movement: grand_begins 0, 10, 20 (three taps; 50 ticks),
  then every 100 ticks grand_movement_1, 2, 3 and grand_crescendo, which strikes at 0 and brings the last chord at 50. Each is written
  100 ticks long and rings a little into the next. river_flows loops without a seam (80 ticks). Play all of these at pitch 1.
"""
import importlib.util
import json
import math
import os
import subprocess
import sys
import zlib

import numpy as np


def last_hourglass():
    path = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'last_hourglass', 'sounds.py')
    spec = importlib.util.spec_from_file_location('last_hourglass_sounds', path)
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


GLASS = last_hourglass()
LAW, S = GLASS.LAW, GLASS.S
SR, TAU = S.SR, S.TAU
axis, bead, body, boom, breath, breathing_in, hz, noise, pluck_string, room, silence, snap_, steel, swish, violin, voices, wander, wood = (
    S.axis, S.bead, S.body, S.boom, S.breath, S.breathing_in, S.hz, S.noise, S.pluck_string, S.room, S.silence, S.snap_, S.steel,
    S.swish, S.violin, S.voices, S.wander, S.wood)
band, hard, pressed, put, rush, settled, struck, thud = (
    GLASS.band, GLASS.hard, GLASS.pressed, GLASS.put, GLASS.rush, GLASS.settled, GLASS.struck, GLASS.thud)
bubbles, chance, creak, line, pulses, rustle, tear, through = (
    LAW.bubbles, LAW.chance, LAW.creak, LAW.line, LAW.pulses, LAW.rustle, LAW.tear, LAW.through)

TICK = .05                                                                     # seconds
LOOP = 4.0                                                                     # seconds of river_flows
BEAT = .5                                                                      # seconds: 10 ticks; five of them are a bar

# note, beats
THEME = (('D5', 1.5), ('A4', .5), ('Bb4', 1), ('A4', 1), ('F5', 1), ('E5', 1.5), ('D5', .5), ('Eb5', 1), ('C#5', 2))

GATHERER, WEAVER, JUDGE = (420, 900, 2450), (520, 1150, 2700), (640, 1250, 2900)                 # their mouths
WOMEN = (('A3', GATHERER), ('D4', WEAVER), ('F4', JUDGE))


# ------------------------------------------------------------------ strings and threads

def octave(note, up):
    """'A4', 1 -> 'A5'."""
    return note[:-1] + str(int(note[-1]) + up)


def tone(note):
    return hz(note) if isinstance(note, str) else note


def slope(seconds, *points):
    """A pitch for every sample through (time, note or frequency), even to the ear: it is the logarithm that runs straight."""
    return np.exp(line(seconds, *((at, math.log(tone(note))) for at, note in points)))


def bowed(pitch, swell, vibrato=.0, press=1.0, tremolo=None):
    """The violin (../blade_of_fate) with a pitch and a loudness for every sample, so that it can climb for three seconds without a step."""
    n = len(pitch)
    seconds = n / SR
    t = axis(seconds)[:n]
    f = pitch * 2 ** ((17 * vibrato * np.sin(TAU * 5.7 * t + chance(0, TAU)) + 4 * wander(seconds, 7)[:n]) / 1200)
    phase = TAU * np.cumsum(f) / SR
    grow = swell * (1 + .08 * wander(seconds, 9)[:n])
    if tremolo is not None:
        grow = grow * (.45 + .55 * np.abs(np.sin(math.pi * np.cumsum(tremolo * np.ones(n)) / SR)) ** .7)
    out = np.zeros(n)
    for k in range(1, int(min(48, 10500 / np.min(f))) + 1):
        there = np.clip((15000 - f * k) / 4000, 0, 1)
        out += np.sin(phase * k + .13 * k * k) / k ** (1.0 if press >= 1 else 1.25) * body(f * k) * np.maximum(grow, 0) ** (1 + .035 * k) * there
    out /= max(1e-9, np.sqrt(np.mean(out ** 2))) * 5
    hair = noise(seconds, 1400, 6500)[:n] * (.55 + .45 * np.maximum(0, np.sin(phase)) ** 3)
    return out + hair * grow * .02 * press


def section(note, seconds, loud=1.0, players=2, **bow):
    """Several players on one note: nobody agrees with anybody by a few hundredths of a semitone, and nobody begins at the same moment."""
    out = silence(seconds + .04)
    for i in range(players):
        put(out, violin(hz(note) * 2 ** (chance(-7, 7) / 1200), seconds, loud / math.sqrt(players), **bow), chance(0, .018) if i else 0)
    return out


def bell(freq, seconds, slow=1.0, kind=False):
    """The pathway's great bell far away; its hum, which would go on much longer, sinks instead of stopping. Like every bell it has a minor
    third of its own (1.19): kind=True casts it with the major one, for what ends well."""
    t = axis(seconds)
    out = np.zeros(len(t))
    for ratio, gain, fast in ((.5, .8, .9), (1, 1, 1.2), (1.2599 if kind else 1.19, .6, 1.5), (1.5, .4, 1.9), (2, .5, 2.3), (2.74, .25, 3.3), (4.1, .12, 5)):
        out += gain * np.sin(TAU * freq * ratio * t + chance(0, TAU)) * np.exp(-t * fast * slow)
    return settled(out * np.minimum(1, t / .005) * .4, .6)


def slackened(sound, semitones):
    """A string whose peg gives while it rings: it is read slower and slower, and sinks by so much."""
    n = len(sound)
    where = np.cumsum(2 ** (-semitones / 12 * (np.arange(n) / n) ** .7))
    return np.interp(where, np.arange(n), sound) * np.clip((n - np.arange(n)) / (n * .3), 0, 1)


def silver(pitch, seconds, attack=.12, release=.3, loud=1.0, flutter=.25):
    """A silver thread rubbed with a wet finger until it sings: few partials, each of them two that beat, and the finger that sticks a little.
    pitch: a note, a frequency, or (time, note) points."""
    t = axis(seconds)
    f = slope(seconds, *pitch) if isinstance(pitch, (tuple, list)) else np.full(len(t), tone(pitch))
    phase = TAU * np.cumsum(f * 2 ** (.05 * wander(seconds, 5) / 12)) / SR
    out = np.zeros(len(t))
    for ratio, gain in ((1, 1), (2, .42), (3.01, .24), (4.02, .1), (5.4, .06)):
        for split, part in ((1, 1), (1 + .0016 / ratio + .0006, .7)):
            out += gain * part * np.sin(phase * ratio * split + chance(0, TAU)) * np.clip((15000 - f * ratio) / 3000, 0, 1)
    rub = through(noise(seconds, 1800, 9000), (3200, 1200, 1), (6100, 1500, .5)) * np.clip(.4 + wander(seconds, 34), 0, 1)
    swell = np.clip(t / attack, 0, 1) ** 1.3 * np.clip((seconds - t) / release, 0, 1) ** 1.3 * (1 - flutter + flutter * np.clip(.6 + wander(seconds, 11), 0, 1.4))
    return (out * .4 + rub * .07) * swell * loud


def plucked(out, notes, at, gap, gain=.5, seconds=.9, bright=.5, fade=1.0, decay=.996):
    """Strings let go one after another. gap: seconds between them; fade: how much of one's loudness the next one has."""
    for i, note in enumerate(notes):
        put(out, pluck_string(tone(note), seconds, bright, decay), at + gap * i, gain * fade ** i)
    return out


def beads(out, notes, at, gap, gain=.2, seconds=1.0, decay=5.0, fade=1.0):
    for i, note in enumerate(notes):
        put(out, bead(tone(note), seconds, decay), at + gap * i, gain * fade ** i)
    return out


def stitch(seconds, low=900, high=4600, start=80, end=240):
    """A thread pulled through cloth, or over another thread: it catches at every fibre, faster and faster."""
    t = axis(seconds)
    rasp = .3 + .7 * np.abs(np.sin(TAU * np.cumsum(line(seconds, (0, start), (seconds, end))) / SR))
    return noise(seconds, low, high) * rasp * np.sin(math.pi * np.clip(t / seconds, 0, 1)) ** .8


def knotted(low='D3', bright=.35, loud=1.0):
    """A knot is pulled tight: the fibres bite, wood answers, two strings stop dead."""
    out = put(silence(.8), stitch(.12, 700, 3800, 140, 420), 0, .5 * loud)
    put(out, pluck_string(hz(low), .7, bright, .985), .1, .5 * loud)
    put(out, pluck_string(hz(low) * 1.4983, .6, bright, .982), .112, .36 * loud)
    put(out, wood(390, .12), .1, .45 * loud)
    return put(out, thud(96, 420, .25), .1, .5 * loud)


# ------------------------------------------------------------------ the spindle

def whirl(seconds, *rate, low=650, high=4200, pin=.3, cup=.35):
    """The spindle turns. rate: (time, turns a second). Once in every turn the thread hisses past, the pin knocks in its cup, and the wood
    hums as high as it is fast."""
    r = np.maximum(line(seconds, *rate), .05)
    turn = np.cumsum(r) / SR
    past = (.5 + .5 * np.cos(TAU * turn)) ** 3
    fast = np.clip(r / 12, 0, 1)
    air = through(noise(seconds, low, high), (900, 500, 1), (2300, 900, .8), (4300, 1500, .35)) * (past * .8 + .12 + .25 * fast)
    f = 92 * np.sqrt(np.maximum(r, .4))
    phase = TAU * np.cumsum(f * (1 + .012 * np.cos(TAU * turn))) / SR
    hum = sum(np.sin(phase * k + k * k) / k ** 1.3 * body(f * k) for k in range(1, 12)) * (.6 + .4 * past)
    out = air * np.clip(r / 5, .1, 1) ** .6 * .9 + cup * hum * np.clip(r / 6, 0, 1) ** .5
    for i in np.nonzero(np.diff(np.floor(turn)))[0]:
        put(out, wood(chance(1250, 1500) + 40 * r[i], .06), i / SR, pin * chance(.6, 1) * min(1, 4 / r[i] + .35))
    return out


def lid(seconds=.3, opens=True):
    """An eyelid of old wood: it sticks, it slips, it gives (or it shuts, the same the other way)."""
    slips = ((0, 15), (seconds * .6, 40), (seconds, 95)) if opens else ((0, 80), (seconds * .5, 44), (seconds, 22))
    grown = creak(seconds, *slips, wooden=((270, 45, 1), (610, 90, .9), (1340, 200, .6), (2700, 480, .3)))
    return grown * np.clip(axis(seconds) / .02, 0, 1)


# ------------------------------------------------------------------ the three women, and what they work with

def sung(note, seconds, mouth=WEAVER, air=.3, peak=.35, vibrato=1.0, to=None):
    """One woman sings a note without opening her lips much. to: where the note goes."""
    t = axis(seconds)
    f = slope(seconds, (0, note), (seconds * .35, note), (seconds, to or note))
    f = f * 2 ** ((.22 * vibrato * np.clip((t - .25) / .5, 0, 1) * np.sin(TAU * 5.1 * t + chance(0, TAU)) + .10 * wander(seconds, 5) - .5 * np.exp(-t / .05)) / 12)
    phase = TAU * np.cumsum(f) / SR
    out = np.zeros(len(t))
    for k in range(1, int(min(30, 7000 / tone(note)))):
        g = sum(gain / (1 + ((k * tone(note) - c) / w) ** 2) for c, w, gain in zip(mouth, (120, 160, 420), (1, .6, .28)))
        out += np.sin(phase * k + k * k * .7) / k ** .7 * (g + .015)
    out /= np.max(np.abs(out))
    out += air * through(noise(seconds, 300, 7000), *((c, w, g) for c, w, g in zip(mouth, (140, 190, 500), (.7, 1, .8))), floor=.08)
    x = t / seconds
    return out * np.where(x < peak, (x / peak) ** 1.3, np.clip((1 - x) / (1 - peak), 0, 1) ** 1.4) * .7


def drop(freq, loud=1.0):
    """A drop falls into dark water."""
    t = axis(.3)
    return np.sin(TAU * np.cumsum(freq * (1 + 2.1 * (t / .3) ** 2)) / SR) * np.exp(-t * 18) * np.minimum(1, t / .003) * loud


def water(seconds, swell, bright=.4, laps=5):
    """Dark water that goes by. swell: how much of it, for every sample; laps: how many small ones a second."""
    out = noise(seconds, 110, 700) * (.8 + .25 * wander(seconds, 2)) * .8
    out = out + bright * noise(seconds, 550, 2600) * np.clip(.5 + .6 * wander(seconds, 5), .05, 1)
    out = out + .3 * bubbles(seconds, int(laps * seconds), 260, 820, .09)
    return out * swell


def arch(seconds, power=1.0, peak=.5):
    """0, up to 1 at the share 'peak' of it, and back to 0, without a corner."""
    x = axis(seconds) / seconds
    x = np.where(x < peak, x / peak / 2, .5 + (x - peak) / (1 - peak) / 2)
    return np.sin(math.pi * x) ** power


def knock(pitch=1.0, seconds=1.2):
    """A fist on a door as high as a church."""
    t = axis(seconds)
    door = sum(g * np.sin(TAU * f * pitch * (1 + .06 * np.exp(-t * 40)) * t + p) * np.exp(-t * d)
               for f, g, d, p in ((82, 1, 7, 0), (131, .9, 9, 1), (207, .85, 11, 2), (318, .7, 14, 3), (471, .55, 19, 4), (742, .35, 28, 5), (1130, .2, 45, 6)))
    out = door * np.minimum(1, t / .002) * .6
    put(out, struck(58 * pitch, min(seconds, .9), 520), 0, .7)
    put(out, wood(415 * pitch, .2), 0, .6)
    return put(out, noise(.12, 350, 4200) * np.exp(-axis(.12) * 45), 0, .8)


def cloth(seconds, flaps=1.4, low=280, high=3200):
    return S.cloth_sweep(seconds, low, high, flaps)


def heart(out, at, loud=1.0):
    """Two halves of one beat."""
    put(out, hard(struck(56, .35, 380), 2), at, .8 * loud)
    return put(out, hard(struck(66, .3, 420), 2), at + .2, .55 * loud)


def edge(seconds, climb=.0, decay=0.0, pitch=1.0):
    """The ring of the Judge's blade."""
    return steel(tuple(f * pitch for f in (1870, 2790, 4210, 5630)), seconds, climb, decay)


def cut(loud=1.0, bright=1.0):
    """What is heard of the moment a very sharp thing has gone through."""
    out = put(silence(.5), noise(.05, 1800, 12000) * np.exp(-axis(.05) * 65), 0, 1.0 * loud)
    put(out, noise(.24, 1700 * bright, 10500) * np.exp(-axis(.24) * 24) * np.minimum(1, axis(.24) / .001), 0, .8 * loud)
    return put(out, snap_(.4, 1450 * bright), .004, .5 * loud)


# ------------------------------------------------------------------ the spindle itself: unsealing and sealing

def unsealed():
    """The wooden lid sticks, slips and is open; the threads fly off it, all of them on the theme; three women breathe behind you."""
    out = put(silence(4.2), lid(.46), 0, .8)
    put(out, breathing_in('D3', .46, WEAVER), 0, .4)
    at = 9 * TICK
    put(out, hard(struck(52, 1.2, 420), 2.6), at, .95)
    put(out, bell(hz('D3'), 2.8, .9), at, .85)
    put(out, noise(.5, 900, 7000) * np.exp(-axis(.5) * 11), at, .3)
    put(out, whirl(2.6, (0, 3), (.3, 13), (1.3, 6), (2.6, 1.3)) * np.clip((2.6 - axis(2.6)) / 1.6, 0, 1), at, .75)
    late = at + .03
    for i, (note, _) in enumerate(THEME):                                                     # they come loose: slower and slower
        put(out, pluck_string(hz(octave(note, 1)), .8, .8, .994), late, .62 - .03 * i)
        put(out, bead(hz(octave(note, 1)), .8, 7), late, .16)
        late += .062 + .011 * i
    put(out, snap_(.4, 980), at, .4)
    for i, (note, mouth) in enumerate(WOMEN):
        put(out, sung(note, 2.4 - .12 * i, mouth, .45, .4), 20 * TICK + .14 * i, .36)
    put(out, silver('D6', 1.9, .5, 1.2), 1.2, .10)
    return room(out, 2.1, .42, 3800)


def sealing():
    """Three seconds in which every thread is wound on again; the wood turns faster the less there is of it."""
    seconds = 3.0
    t = axis(seconds) / seconds
    grow = np.clip(t / .12, 0, 1) * np.clip((1 - t) / .04, 0, 1)
    out = put(silence(3.2), whirl(seconds, (0, 2.2), (1.6, 5), (3.0, 10.5)) * grow * (.55 + .45 * t), 0, 1.0)
    put(out, silver(((0, 'A4'), (1.0, 'Bb4'), (2.0, 'C#5'), (3.0, 'D5')), seconds, .5, .12), 0, .28)
    for i, (note, _) in enumerate(reversed(THEME)):                                              # what flew off comes back, last one first
        put(out, pluck_string(hz(note), .4, .35, .985), .2 + 2.65 * (i / 9) ** .82, .2 + .02 * i)
    return room(out, .8, .25, 4200)


def sealing_broken():
    """It was turning. It is caught, a thread tears, and what was wound on slides off."""
    out = put(silence(1.7), whirl(.24, (0, 11), (.24, 7)), 0, .8)
    put(out, lid(.12), .12, .5)
    put(out, snap_(.5, 860), 4 * TICK, .9)
    put(out, wood(480, .16), 4 * TICK, .8)
    put(out, thud(84, 520, .35), 4 * TICK, .6)
    plucked(out, ('Eb5', 'C#5', 'A4', 'E4'), .25, .085, .5, .7, .45, .86, .984)
    put(out, whirl(1.0, (0, 6), (1.0, .7)) * np.clip(1 - axis(1.0), 0, 1), .3, .35)
    return room(out, .8, .26, 3400)


def sealed():
    """The last thread goes once round. The eye is shut, and the tune is allowed to end."""
    out = put(silence(2.8), whirl(.34, (0, 10), (.34, 3)), 0, .55)
    put(out, stitch(.2, 1200, 5200, 200, 90), .1, .3)
    at = 6 * TICK
    put(out, wood(430, .2), at, .9)
    put(out, wood(290, .2), at + .035, .6)
    put(out, struck(74, .5, 460), at, .6)
    plucked(out, ('D3', 'A3', 'D4'), at + .01, .012, .5, 1.6, .4)
    put(out, bead(hz('D6'), 1.5, 3.2), at + .08, .24)
    put(out, violin(hz('D4'), 1.5, .4, vibrato=.6, attack=.1, release=1.0, press=.6), at + .05)
    for i, (note, mouth) in enumerate(WOMEN):
        put(out, breathing_in(note, .9, mouth)[::-1], at + .12 + .1 * i, .13)
    return room(out, 1.5, .36, 3000)


def picked(variant):
    """A thread runs once round the wood."""
    note = ('D6', 'F6', 'E6')[variant]
    out = put(silence(.5), whirl(.17, (0, 5.5), (.17, 7), pin=.6), 0, .7)
    put(out, silver(((0, hz(note) * .84), (.09, note), (.24, note)), .24, .02, .14), .02, .35)
    put(out, bead(hz(note), .4, 13), .11, .28)
    return room(out, .3, .12, 6000)


def fails(variant):
    """A slack thread: it gives, and there is nothing at the end of it."""
    f = (247, 220)[variant]
    t = axis(.36)
    flap = slackened(pluck_string(f, .36, .45, .972), (7, 6)[variant]) * (.62 + .38 * np.sin(TAU * line(.36, (0, 34), (.36, 15)) * t))
    out = put(silence(.55), flap, 0, .9)
    put(out, stitch(.2, 700, 2800, 130, 40), .03, .35)
    put(out, wood(330, .09), .0, .4)
    put(out, wood(290, .08), .17, .22)
    return room(out, .25, .1, 2400)


# ------------------------------------------------------------------ threads and sight

def thread_gathered(variant):
    """A thread is drawn out of someone and onto the wood."""
    low, high = (('A4', 'D5'), ('C5', 'F5'), ('D5', 'A5'))[variant]
    long = (.3, .27, .33)[variant]
    out = put(silence(.75), silver(((0, hz(low) * .8), (long * .7, high), (long, high)), long, .05, .07), 0, .5)
    put(out, stitch(long * .9, 1700, 6500, 60, 190), 0, .2)
    put(out, whirl(.2, (0, 5), (.2, 8), pin=.5), long - .1, .4)
    put(out, pluck_string(hz(high), .45, .55, .986), long, .42)
    put(out, bead(hz(high) * 2, .5, 11), long, .2)
    return room(out, .45, .18, 5200)


def threads_spent():
    """They run off the wood, faster than you could stop them."""
    out = put(silence(1.0), whirl(.55, (0, 12), (.55, 3)) * np.linspace(1, .2, int(SR * .55)), 0, .7)
    put(out, silver(((0, 'F5'), (.5, 'A4')), .5, .02, .3), 0, .4)
    for i, note in enumerate(('A5', 'F5', 'E5', 'D5', 'A4')):
        put(out, pluck_string(hz(note), .35, .55, .982), .06 * i + .006 * i * i, .42 - .05 * i)
        put(out, bead(hz(note) * 2, .4, 14), .06 * i + .006 * i * i, .1)
    return room(out, .5, .2, 4600)


def prying():
    """Every thread near you is stroked once, from the nearest to the farthest, and each says whose it is."""
    out = silence(3.0)
    for i, note in enumerate(('D4', 'A4', 'Eb5', 'E5', 'Bb5', 'D6', 'A6')):
        long = 2.3 - .24 * i
        put(out, silver(((0, hz(note) * .97), (.3, note), (long, note)), long, .3, .9), .17 * i, .30 - .015 * i)
        put(out, pluck_string(hz(note), .8, .5, .99), .17 * i + .02, .2)
    put(out, swish(1.3, 420, 5200, .85), 0, .28)                                          # the look goes out
    put(out, S.gliding(hz('D3'), hz('A3'), 2.2, .5, .1, vibrato=.2, attack=.4, release=.9, press=.7), 0)
    return room(out, 1.7, .45, 4600)


def sensation():
    """The thread at your neck shakes before you know why."""
    out = put(silence(.95), hard(struck(60, .3, 420), 2.2), 0, .7)
    seconds = .62
    t = axis(seconds)
    shake = (.35 + .65 * np.abs(np.sin(math.pi * np.cumsum(line(seconds, (0, 15), (seconds, 30))) / SR))) * np.clip(t / .03, 0, 1) * np.clip((seconds - t) / .2, 0, 1)
    put(out, (silver('Eb6', seconds, .01, .01, flutter=0) + .8 * silver('D6', seconds, .01, .01, flutter=0)) * shake, .03, .55)
    put(out, violin(hz('Eb5'), .5, .5, vibrato=0, attack=.02, release=.25, tremolo=21, press=1.5), .03)
    put(out, breath(.4, 900, 5200, .75), .02, .2)
    return room(out, .5, .18, 6000)


def premonition():
    """One thread, taut from him to you: ping."""
    out = put(silence(.8), pluck_string(hz('A5'), .6, .95, .99), 0, .7)
    put(out, pluck_string(hz('Bb5'), .55, .95, .988), .045, .45)
    put(out, silver('A6', .5, .01, .35), 0, .22)
    put(out, stitch(.1, 2600, 8000, 300, 500), 0, .3)
    return room(out, .5, .2, 7000)


def read_ahead():
    """You turned the page first: his blow goes through where you were."""
    t = axis(.12)
    out = put(silence(1.1), silver(((0, 'A5'), (.12, 'D6')), .12, .08, .02) * (t / .12), 0, .4)
    put(out, swish(.2, 600, 5200, .45), .06, .9)
    put(out, snap_(.3, 1500), .13, .45)
    beads(out, ('D6', 'A5', 'Bb5', 'A5'), .16, .055, .2, .5, 9, .85)
    put(out, pluck_string(hz('D4'), .6, .4, .988), .16, .4)
    return room(out, .6, .22, 5200)


def fated_meeting():
    """He was far away. The thread between you does not get longer."""
    seconds = .62
    grow = line(seconds, (0, .1), (.5, 1), (.6, 1), (.62, 0))
    out = put(silence(2.0), bowed(slope(seconds, (0, 'D3'), (.6, 'A4')), grow, press=1.4), 0, .9)
    put(out, bowed(slope(seconds, (0, 'E6'), (.6, 'A4')), grow, press=1.0), 0, .55)
    put(out, whirl(seconds, (0, 3), (.6, 15)) * grow, 0, .6)
    put(out, rush(seconds, 400, 2600) * grow ** 2, 0, .5)
    at = 12 * TICK
    put(out, hard(struck(66, .7, 560), 2.2), at, .9)
    put(out, knotted('A2', .5), at - .1, .8)
    for note, loud in (('A3', .6), ('A4', .7), ('E5', .4)):
        put(out, violin(hz(note), 1.0, loud, attack=.02, release=.7), at)
    put(out, bead(hz('A6'), .9, 6), at, .2)
    return room(out, 1.1, .32, 3600)


# ------------------------------------------------------------------ weaving

def weaving():
    """The shuttle goes there, back and there again, a low word is laid between the threads, and the knot shuts on it."""
    out = put(silence(2.4), voices(('D2', 'A2', 'D3'), 1.15, (430, 900, 2500), .7, .6), .05, .45)
    for i, (start, end) in enumerate((('D4', 'A4'), ('A4', 'Eb4'), ('Eb4', 'Bb4'))):
        at = .36 * i
        put(out, wood((640, 560, 600)[i]), at, .8)
        put(out, swish(.26, 1500, 6500, .65), at + .04, .4)
        put(out, silver(((0, start), (.24, end), (.4, end)), .4, .03, .2), at + .03, .4)
        plucked(out, (start, end), at + .02, .24, .42, .8, .45)
    at = 24 * TICK
    put(out, knotted('D3', .5), at - .1, 1.1)
    put(out, struck(62, .6, 480), at, .7)
    for note, loud in (('D4', .5), ('Eb4', .38), ('A4', .4)):
        put(out, violin(hz(note), .9, loud, attack=.03, release=.7, press=.8), at)
    return room(out, 1.1, .34, 3600)


def weave_laid(variant):
    """One stitch, in passing."""
    note, pitch = (('D5', 640), ('F5', 700), ('A4', 580))[variant]
    out = put(silence(.62), stitch(.13, 1300, 5400, 110, 260), 0, .55)
    put(out, wood(pitch, .12), .1, .75)
    put(out, wood(pitch * .82, .1), .135, .35)
    put(out, pluck_string(hz(note), .45, .5, .986), .1, .55)
    put(out, bead(hz(note) * 2, .35, 13), .11, .12)
    return room(out, .35, .15, 4200)


def weave_true():
    """The pattern said so: the beater comes down, and so does what was woven."""
    out = put(silence(1.8), wood(470, .2), 0, .9)
    put(out, wood(390, .18), .04, .6)
    put(out, hard(struck(60, .7, 560), 2.3), .0, .85)
    plucked(out, ('D3', 'Eb4', 'A4'), .004, .008, .6, 1.2, .85, .8)
    put(out, cut(.6), .01, .55)
    for note, loud in (('D4', .55), ('Eb4', .35), ('D5', .35)):
        put(out, violin(hz(note), 1.1, loud, vibrato=.5, attack=.02, release=.9, press=1.3), 0)
    beads(out, ('D6', 'A5', 'Eb6'), .05, .08, .16, .8, 6)
    return room(out, 1.0, .3, 3800)


def weave_true_good():
    """The same pattern, and for once it was a kind one."""
    out = put(silence(1.9), wood(520, .18), 0, .7)
    put(out, wood(430, .16), .04, .45)
    put(out, thud(74, 460, .35), 0, .45)
    plucked(out, ('D4', 'A4', 'D5', 'F#5'), 0, .035, .5, 1.1, .5)
    for i, (note, loud) in enumerate((('D4', .5), ('A4', .45), ('F#5', .4))):
        put(out, violin(hz(note), 1.2 - .05 * i, loud, attack=.09, release=.8, press=.6), .05 * i)
    beads(out, ('A5', 'D6', 'F#6'), .08, .08, .2, 1.0, 4.5)
    return room(out, 1.1, .34, 4800)


def sky_warning():
    """High above, something that was tied up there begins to give."""
    seconds = 1.45
    out = put(silence(2.0), creak(seconds, (0, 13), (.8, 42), (seconds, 120), wooden=((520, 70, 1), (1180, 150, .8), (2500, 400, .5))) * line(seconds, (0, .3), (1.3, 1), (1.45, .2)), 0, .95)
    put(out, silver(((0, 'A5'), (.9, 'Bb5'), (seconds, 'Eb6')), seconds, .25, .15), 0, .2)
    put(out, S.gliding(hz('D5'), hz('Eb5'), seconds, .5, .3, vibrato=.2, attack=.3, release=.2, press=.6, tremolo=9), 0)
    put(out, bell(hz('D3'), 1.6, 1.2), 0, .5)
    for i, at in enumerate((.55, .95, 1.2, 1.36)):
        put(out, snap_(.2, 1700 + 160 * i), at, .24 + .07 * i)                              # strand by strand
    return room(out, 1.2, .36, 4200)


def sky_falls():
    """It falls for half a second and is there: stone, dust, and the threads that held it."""
    seconds = .52
    t = axis(seconds) / seconds
    out = put(silence(3.0), rush(seconds, 2600, 500) * t ** 1.6 * np.clip((1 - t) / .02, 0, 1), 0, .7)
    tone_ = np.sin(TAU * np.cumsum(820 * 2 ** (-1.5 * t)) / SR) * t ** 2 * np.clip((1 - t) / .02, 0, 1)
    put(out, tone_, 0, .35)
    put(out, snap_(.3, 700), 0, .55)
    at = 10 * TICK
    put(out, hard(struck(44, 1.5, 420), 3.0), at, 1.35)
    put(out, noise(.7, 250, 5200) * np.exp(-axis(.7) * 9), at, .75)
    put(out, wood(230, .3), at, .7)
    plucked(out, ('D3', 'A2', 'Eb3'), at, .006, .55, 1.3, .9, .9)
    for i in range(12):                                                                    # rubble
        put(out, struck(chance(110, 260), .22, 900), at + .12 + abs(S.RNG.normal(0, .35)), chance(.08, .3))
    for i in range(9):                                                                     # and silver ends that trail after it
        put(out, bead(chance(1700, 5200), .5, chance(9, 18)), at + .05 + abs(S.RNG.normal(0, .3)), chance(.04, .13))
    return room(out, 1.4, .34, 2800)


def catches_fire():
    """A thread glows, and what it was sewn into burns."""
    out = put(silence(1.5), stitch(.14, 2400, 9000, 200, 600), 0, .5)
    seconds = 1.15
    t = axis(seconds)
    flame = through(noise(seconds, 120, 2600), (260, 160, 1), (640, 260, .8), (1500, 500, .4)) * (.55 + .45 * np.clip(wander(seconds, 17) + .4, 0, 1))
    put(out, flame * np.clip(t / .05, 0, 1) * np.exp(-t * 2.6), 3 * TICK, 1.0)
    put(out, rush(.4, 300, 2200) * np.sin(math.pi * axis(.4) / .4), 2 * TICK, .7)
    put(out, thud(78, 380, .3), 3 * TICK, .5)
    for i in range(16):
        put(out, wood(chance(1200, 3400), .04), .18 + 1.0 * (i / 16) ** 1.35 + chance(0, .05), chance(.1, .42) * (1 - i / 26))
    put(out, S.gliding(hz('A4'), hz('E5'), .5, .5, 0, vibrato=0, attack=.03, release=.25, press=1.2, tremolo=15), .1)
    return room(out, .5, .16, 3600)


def lightning_fate():
    """Every string there is, struck at once from above, and one of them stays white."""
    out = silence(1.7)
    t = axis(.35)
    zap = pulses(140 + 2600 * np.exp(-t * 30), .8, 2.2) * np.exp(-t * 13) * (.35 + .65 * S.RNG.random(len(t)))
    put(out, band(zap, 500, 9000), 0, .9)
    put(out, noise(.3, 900, 12000) * np.exp(-axis(.3) * 26), 0, 1.0)
    for i, at in enumerate((.05, .09, .16, .2, .29)):
        put(out, noise(.05, 1800, 11000) * np.exp(-axis(.05) * 80), at, .55 - .08 * i)
    plucked(out, ('D3', 'A3', 'Eb4', 'A4', 'D5'), 0, .003, .55, 1.2, 1.0, .95)
    put(out, silver(((0, 'D7'), (1.2, 'C#7')), 1.2, .005, 1.0), 0, .2)
    put(out, hard(struck(55, .9, 480), 2.6), .01, .75)
    return room(out, 1.1, .3, 5600)


def web():
    """Threads run out to every one of them; it is pulled shut, and from then on one string holds them all."""
    out = silence(2.7)
    for i, note in enumerate(('D4', 'Bb5', 'F4', 'A5', 'A4', 'F5', 'D5', 'E5')):                      # from both ends towards the middle
        put(out, pluck_string(hz(note), .8, .7, .992), .055 * i, .62)
        put(out, silver(((0, hz(note) * 1.35), (.14, note)), .14, .02, .06), .055 * i, .3)
    at = 10 * TICK
    put(out, knotted('D3', .7), at - .1, 1.2)
    put(out, struck(58, .7, 480), at, .7)
    grow = line(2.0, (0, 0), (.05, 1), (.7, .7), (2.0, 0))
    for note, gain in (('D3', .8), ('A3', .6), ('E4', .4), ('F4', .3)):
        put(out, bowed(np.full(int(SR * 2.0), hz(note)), grow, .2, .9, 7.5), at, gain * .7)
    put(out, silver('D6', 1.7, .1, 1.3), at, .16)
    return room(out, 1.3, .38, 3900)


def web_shares(variant):
    """It runs along the strings to all the others."""
    notes = (('A4', 'D5', 'F5', 'A5'), ('D5', 'A4', 'Bb4', 'F4'), ('F4', 'A4', 'E5', 'D5'))[variant]
    out = put(silence(.7), thud(118, 700, .2), 0, .7)
    put(out, noise(.1, 1300, 7000) * np.exp(-axis(.1) * 50), 0, .6)
    plucked(out, notes, .012, .042, .62, .4, .85, .84, .984)
    put(out, swish(.22, 1400, 7200, .3), .01, .3)
    return room(out, .4, .17, 4600)


def tangled():
    """Two threads that never met are wound round each other until neither can be told from the other."""
    seconds = .62
    turns = line(seconds, (0, 3), (.6, 13))
    swap = .5 + .5 * np.sin(TAU * np.cumsum(turns) / SR)
    grow = line(seconds, (0, .25), (.55, 1), (.62, 0))
    out = put(silence(1.8), bowed(slope(seconds, (0, 'D4'), (.6, 'G4')), grow * swap, press=1.3), 0, .8)
    put(out, bowed(slope(seconds, (0, 'D5'), (.6, 'G#4')), grow * (1 - swap), press=1.3), 0, .8)
    put(out, stitch(seconds, 900, 5200, 50, 260) * grow, 0, .5)
    at = 12 * TICK
    put(out, knotted('G2', .6), at - .1, 1.3)
    put(out, struck(70, .5, 520), at, .5)
    plucked(out, ('G4', 'G#4'), at + .02, .012, .5, 1.0, .7)
    put(out, silver('G5', .9, .02, .8), at, .16)
    return room(out, .9, .28, 3800)


def tangle_tells(variant):
    """Here it is pulled; there it hurts."""
    near, far = (('G4', 'G#3'), ('G#4', 'G3'))[variant]
    out = put(silence(.75), pluck_string(hz(near), .3, .9, .975), 0, .7)
    put(out, stitch(.13, 1100, 5200, 160, 420), .02, .45)
    put(out, pluck_string(hz(far), .6, .8, .988), .13, .85)
    put(out, thud(92, 520, .28), .13, .6)
    put(out, wood(330, .1), .13, .4)
    return room(out, .4, .16, 3200)


def tangled_to_death():
    """A thread is tied to him. The other end is not tied to anything yet."""
    out = put(silence(2.6), stitch(.34, 700, 3600, 60, 200), 0, .55)
    put(out, knotted('D3', .3), 8 * TICK - .1, 1.0)
    put(out, bell(hz('D3'), 1.4, 1.4), 8 * TICK, .5)
    put(out, bowed(slope(1.0, (0, 'A3'), (1.0, 'Eb4')), line(1.0, (0, 0), (.3, .7), (.6, 1), (.62, 0)), press=.9), .42, .6)
    at = 20 * TICK
    put(out, struck(50, .9, 360), at, .8)
    put(out, bell(hz('D2') * 1.5, 1.5, 1.2), at, .45)
    put(out, silver(((0, 'D6'), (1.4, 'C#6')), 1.4, .05, 1.2), at, .18)
    put(out, voices(('D2', 'A2'), 1.2, (400, 780, 2300), .9, .25), at, .35)
    return room(out, 1.4, .36, 2800)


def tangled_death():
    """Somebody died. It comes along the thread."""
    out = put(silence(2.8), snap_(.3, 900), 0, .6)
    seconds = .32
    put(out, silver(((0, 'D6'), (.3, 'D4')), seconds, .01, .03), 0, .6)
    put(out, whirl(seconds, (0, 6), (seconds, 20)), 0, .5)
    at = 6 * TICK
    put(out, hard(struck(46, 1.2, 420), 3.0), at, 1.15)
    put(out, cut(.8, .8), at, .6)
    put(out, bell(hz('D3'), 2.2, .9), at, .8)
    put(out, bell(hz('Eb3'), 1.4, 1.5), at, .3)
    for note, loud in (('D3', .8), ('A3', .5), ('Eb4', .35)):
        put(out, violin(hz(note), 1.7, loud, vibrato=.5, attack=.02, release=1.3, press=1.2, end_bend=-1.0), at)
    put(out, breath(1.0, 320, 2300, .15), at + .15, .3)
    return room(out, 1.5, .36, 2800)


def tangle_ends():
    """The knot remembers that it was two threads."""
    out = put(silence(.95), stitch(.26, 1200, 5200, 240, 60), 0, .4)
    plucked(out, ('G#4', 'G4', 'D4'), .1, .1, .5, .6, .35, .85, .988)
    put(out, silver(((0, 'G5'), (.5, 'D5')), .5, .05, .35), .1, .2)
    return room(out, .5, .2, 4200)


def scarred():
    """The tune goes backwards to a day that was over; there a seam opens."""
    back = silence(.52)
    for note, at, long in (('F5', 0, .2), ('A4', .14, .2), ('D5', .28, .24)):
        put(back, violin(hz(note), long, .8, attack=.02, release=.12, press=1.1), at)
    out = put(silence(2.2), back[::-1] * line(.52, (0, .4), (.5, 1), (.52, 0)), 0, 1.0)
    put(out, breath(.5, 400, 4200, .9), 0, .35)
    at = 10 * TICK
    put(out, tear(.38), at, .7)
    put(out, hard(struck(62, .6, 520), 2.2), at, .8)
    put(out, bubbles(.45, 12, 220, 700, .06, .6), at + .03, .3)
    for note, loud, bend in (('Eb4', .6, -1.5), ('A3', .5, -.7)):
        put(out, violin(hz(note), 1.2, loud, vibrato=.4, attack=.03, release=.8, press=1.4, end_bend=bend), at)
    put(out, sung('Eb4', .8, JUDGE, .9, .15, to='D4'), at + .05, .25)
    return room(out, 1.1, .32, 3000)


def scar_struck(variant):
    """Into the old place."""
    pitch = (1.0, .92)[variant]
    out = put(silence(.95), hard(struck(66 * pitch, .5, 560), 2.6), 0, 1.0)
    put(out, tear(.16), 0, .5)
    put(out, pluck_string(hz('Eb3') * pitch, .7, .95, .985), 0, .6)
    put(out, pluck_string(hz('A3') * pitch, .7, .95, .985), .01, .45)
    put(out, violin(hz('Eb5') * pitch, .4, .4, vibrato=0, attack=.01, release=.3, press=2.0, end_bend=-2.0), .01)
    return room(out, .5, .2, 3200)


# ------------------------------------------------------------------ the Turning

def ladies_stand():
    """Linen, and a voice; linen, and a voice; linen, and a voice. Nobody has come in."""
    out = silence(4.0)
    for i, (note, mouth) in enumerate(WOMEN):
        at = (4 + 8 * i) * TICK
        put(out, cloth(.5, 1.2, 260 + 40 * i, 2600 + 300 * i), at - .2, .42)
        put(out, thud(72 + 8 * i, 320, .3), at, .35)
        put(out, sung(note, 3.0 - .4 * i, mouth, .4, .3), at, .5)
        put(out, bead(hz(octave(note, 2)), 1.4, 3.6), at, .14)
    put(out, violin(hz('D3'), 2.6, .45, vibrato=.4, attack=.9, release=1.3, press=.6), .8)
    return room(out, 2.0, .48, 3000)


def ladies_leave():
    """They let the note go one after another; the cloth is only cloth."""
    out = silence(2.6)
    for i, (note, mouth) in enumerate(reversed(WOMEN)):
        put(out, sung(note, 1.3, mouth, .6, .12, to=hz(note) * .944), .24 * i, .42)
    put(out, cloth(1.1, 1.6, 200, 1900), .5, .4)
    plucked(out, ('F4', 'D4', 'A3'), .1, .24, .3, .9, .25, .85, .99)
    return room(out, 1.7, .45, 2600)


def gatherer_leads():
    """No arms, and everything comes to her: drops, the river's edge, a harp that is only threads."""
    out = silence(3.0)
    put(out, water(2.4, arch(2.4, 1.2, .35), .5, 7), 0, .55)
    for i, (at, f) in enumerate(((0, 520), (.12, 690), (.21, 610), (.3, 440))):
        put(out, drop(f), at, .5)
    at = 6 * TICK
    plucked(out, ('A2', 'E3', 'A3', 'D4', 'E4', 'A4', 'D5', 'A5'), at, .05, .42, 1.4, .4)
    put(out, thud(60, 340, .5), at, .6)
    put(out, sung('A3', 2.0, GATHERER, .35, .25), at, .6)
    put(out, violin(hz('A3'), 1.8, .5, attack=.12, release=1.1, press=.7), at)
    beads(out, ('A5', 'D6', 'A6'), at + .1, .13, .16, 1.2, 4)
    return room(out, 1.6, .42, 3200)


def weaver_leads():
    """No eyes, and no need: clack, through, clack, and her note between them."""
    out = silence(3.0)
    for i, (at, pitch) in enumerate(((0, 620), (6 * TICK, 470), (.6, 610), (.86, 480), (1.1, 600), (1.32, 480))):
        put(out, wood(pitch), at, (.8, 1.1, .6, .65, .42, .45)[i])
        if i % 2 == 0:
            put(out, swish(.2, 1700, 7000, .7), at + .03, .36 - .06 * i)
    at = 6 * TICK
    put(out, thud(66, 380, .5), at, .6)
    for i, (low, high) in enumerate((('D4', 'A5'), ('F4', 'F5'), ('A4', 'E5'), ('G4', 'D5'), ('Bb4', 'C#5'), ('A4', 'D5'))):          # over and under
        put(out, pluck_string(hz(low), .9, .45), at + .13 * i, .42)
        put(out, pluck_string(hz(high), .8, .5, .992), at + .065 + .13 * i, .32)
    put(out, sung('D4', 2.0, WEAVER, .35, .25), at, .6)
    put(out, violin(hz('D4'), 1.8, .5, attack=.12, release=1.1, press=.7), at)
    beads(out, ('D6', 'F6'), at + .1, .26, .14, 1.0, 5)
    return room(out, 1.4, .38, 3800)


def judge_leads():
    """No head, and so nothing to beg to: steel is lifted, one bell, her note."""
    seconds = .42
    t = axis(seconds) / seconds
    out = put(silence(3.3), (noise(seconds, 2600, 9500) * .5 + edge(seconds, .2) * .5) * t ** 1.6, 0, .7)
    at = 8 * TICK
    put(out, edge(2.0, 0, 2.2, 1.22), at, .34)
    put(out, hard(struck(50, 1.1, 420), 2.6), at, .95)
    put(out, bell(hz('D3'), 2.4, .8), at, .9)
    put(out, bell(hz('F3'), 1.8, 1.1), at, .4)
    put(out, sung('F4', 2.0, JUDGE, .3, .2), at, .6)
    for note, loud in (('D3', .6), ('F3', .45), ('A2', .5)):
        put(out, violin(hz(note), 1.9, loud, vibrato=.4, attack=.06, release=1.2, press=1.1), at)
    return room(out, 1.8, .42, 3400)


def lady_works(variant):
    """One turn of the spindle: that much is done."""
    note = ('A5', 'D6', 'F5')[variant]
    out = put(silence(.6), whirl(.24, (0, 4), (.12, 8), (.24, 5), pin=.7), 0, .7)
    put(out, wood((720, 660, 780)[variant], .1), .12, .5)
    put(out, bead(hz(note), .45, 9), .12, .3)
    put(out, pluck_string(hz(note) / 2, .4, .3, .984), .12, .35)
    return room(out, .4, .18, 4600)


def round_turns():
    """The whole wheel has gone round once: their three notes, the theme, and it is heavier than before."""
    out = put(silence(3.6), whirl(1.1, (0, 2), (.95, 12), (1.1, 12)) * line(1.1, (0, .3), (1.0, 1), (1.1, 0)), 0, .7)
    for i, (note, mouth) in enumerate(WOMEN):
        at = .33 * i
        put(out, sung(note, 2.7 - .33 * i, mouth, .3, .38), at, .36)
        put(out, pluck_string(hz(note), 1.0, .5), at, .5)
        put(out, bell(hz(octave(note, 1)), 1.0, 2.4), at, .22)
    at = 20 * TICK
    put(out, hard(struck(48, 1.2, 400), 2.7), at, 1.0)
    put(out, bell(hz('D3'), 2.4, .8), at, .9)
    late = at
    for i, (note, _) in enumerate(THEME[:6]):
        put(out, bead(hz(octave(note, 1)), 1.0, 5), late, .26 - .015 * i)
        put(out, pluck_string(hz(note), .9, .55), late, .36 - .02 * i)
        late += .1
    for note, loud in (('D3', .7), ('A3', .6), ('D4', .55), ('F4', .5)):
        put(out, violin(hz(note), 1.9, loud, attack=.05, release=1.2), at)
    return room(out, 1.8, .42, 3800)


def river_begins():
    """A drop, three drops, and the floor is a river that goes round you."""
    out = silence(3.2)
    for at, f, loud in ((0, 460, 1), (.22, 610, .7), (.33, 540, .6), (.42, 730, .5)):
        put(out, drop(f), at, .8 * loud)
        put(out, bead(hz(('D5', 'A4', 'F5', 'A5')[int(at * 9) % 4]), 1.2, 4), at + .01, .22 * loud)
    seconds = 2.4
    round_ = .55 + .45 * np.cos(TAU * np.cumsum(line(seconds, (0, 1.9), (seconds, .7))) / SR)                       # it passes in front of you, and behind you
    put(out, water(seconds, arch(seconds, 1.1, .3), .7, 9) * round_, .45, 1.0)
    put(out, rush(1.4, 240, 1100) * arch(1.4, 1.5, .5) * round_[:int(SR * 1.4)], .4, .5)
    put(out, S.gliding(hz('A3'), hz('D4'), 2.0, .45, .2, vibrato=.5, attack=.4, release=.9, press=.6), .45)
    put(out, sung('A3', 1.9, GATHERER, .5, .4), .55, .32)
    return room(out, 1.5, .4, 2600)


def river_flows():
    """Four seconds that begin where they end: dark water close by, in no hurry. Everything in it turns a whole number of times."""
    n = int(SR * LOOP)
    t = np.arange(n) / n * TAU
    nearer = .5 + .5 * np.sin(t + .4 + .6 * np.sin(t))                                         # it swings past once, and laps three times on the way
    laps = np.clip(.5 + .5 * np.sin(3 * t + 1.2 + .5 * np.sin(2 * t)), 0, 1) ** 1.6
    out = noise(LOOP, 90, 480) * (.38 + .42 * nearer + .15 * laps)
    out += .62 * noise(LOOP, 420, 1500) * (.12 + .5 * laps + .25 * nearer)
    out += .30 * noise(LOOP, 1400, 4600) * (laps ** 2 * (.35 + .65 * nearer))

    def on(sound, at, gain):                                                          # over the end and in again at the start
        np.add.at(out, (int(SR * at) + np.arange(len(sound))) % n, sound * gain)

    for i in range(34):                                                                   # small water: thick where it laps, thin between
        at = LOOP * (i + chance(0, .9)) / 34
        long = chance(.05, .13)
        x = axis(long) / long
        f = chance(240, 760)
        on(np.sin(TAU * np.cumsum(f * (1 + 1.1 * x ** 2)) / SR) * np.sin(math.pi * x), at, chance(.12, .4) * (.25 + .75 * laps[int(SR * at) % n]))
    for i, note in enumerate(('D5', 'A4', 'F5', 'E5', 'A5')):
        on(bead(hz(note), 1.4, 3.6), .37 + .8 * i + chance(0, .15), chance(.05, .1))
    for note, start in (('A3', 0), ('D4', 2.1), ('F4', 4.2)):                                       # and very far down in it they hum, one after another
        turns = round(hz(note) * LOOP)
        out += (np.sin(turns * t + 1.5 * np.sin(4 * t)) + .4 * np.sin(2 * turns * t + 3 * np.sin(4 * t))) * (.5 + .5 * np.sin(t + start)) ** 2 * .055
    echo = noise(LOOP, 120, 2200) * np.exp(-np.arange(n) / SR * 5)                                 # a hall whose tail also comes in again at the start
    wet = np.fft.irfft(np.fft.rfft(out) * np.fft.rfft(echo), n)
    out = out + .35 * wet / np.max(np.abs(wet)) * np.max(np.abs(out))
    still = np.convolve(np.concatenate([out, out[:882]]) ** 2, np.ones(882), 'valid')[:n]                       # the seam goes where it is quietest, at a zero
    at = int(np.argmin(still)) + 441
    window = np.arange(at - 300, at + 300) % n
    return np.roll(out, -int(window[np.argmin(np.abs(out[window]) + np.abs(out[window - 1]))]))


def river_takes(variant):
    """It licks at someone and has a thread."""
    note = ('F5', 'D5', 'A4')[variant]
    out = put(silence(.8), drop((560, 470, 640)[variant]), 0, .45)
    put(out, bubbles(.3, 6, 300, 900, .05), .02, .35)
    put(out, silver(((0, hz(note) * .75), (.24, note)), .32, .06, .14), .06, .36)
    put(out, pluck_string(hz(note), .45, .3, .984), .3, .28)
    return room(out, .5, .22, 3600)


def river_heals(variant):
    """It is kind to whom she likes."""
    out = silence(.95)
    for i, (f, note) in enumerate(((430, 'D5'), (560, 'F#5'), (640, 'A5'))[:3 if variant else 2]):
        put(out, drop(f, .55), .1 * i)
        put(out, bead(hz(note), .8, 6), .1 * i + .01, .3)
    put(out, silver(('A4', 'D5')[variant], .7, .15, .45), .02, .14)
    return room(out, .7, .28, 4200)


def river_ends():
    """It sinks into the ground, and a last drop finds nothing to fall into."""
    seconds = 1.5
    out = put(silence(2.4), water(seconds, line(seconds, (0, 0), (.05, 1), (.6, .5), (seconds, 0)), .5, 8), 0, .9)
    put(out, S.gliding(hz('D4'), hz('A3'), 1.6, .4, .1, vibrato=.3, attack=.1, release=.9, press=.5), 0)
    for i in range(7):
        put(out, drop(chance(380, 700), .5 - .05 * i), .3 + .15 * i + .012 * i * i)
    put(out, wood(540, .1), 1.72, .35)
    put(out, bead(hz('D5'), .6, 8), 1.72, .1)
    return room(out, 1.1, .36, 2600)


def blow_sews(variant):
    """The blow had a needle in it."""
    pitch = (1.0, 1.12, .9)[variant]
    out = put(silence(.5), stitch(.09, 1700, 7500, 220 * pitch, 520 * pitch), 0, .75)
    put(out, stitch(.09, 1500, 6500, 160 * pitch, 420 * pitch), .11, .5)
    put(out, wood(760 * pitch, .08), .075, .55)
    put(out, pluck_string(hz(('A5', 'D5', 'F5')[variant]), .3, .5, .978), .19, .42)
    return room(out, .25, .11, 4600)


# ------------------------------------------------------------------ the Edicts

def edict_opens():
    """A roll of linen is laid open, smoothed with the flat of a hand, and a needle is threaded."""
    out = put(silence(1.5), rustle(.4, 38), 0, .8)
    put(out, cloth(.45, .8, 260, 2600), .02, .5)
    put(out, wood(360, .16), .3, .4)
    put(out, thud(92, 420, .3), .3, .4)
    put(out, stitch(.2, 2200, 8000, 60, 180), .48, .3)
    plucked(out, ('D4', 'A4'), .62, .09, .4, .8, .45)
    put(out, silver('D6', .7, .1, .5), .7, .14)
    return room(out, .7, .24, 3800)


def spoken(low, extra, mouths, air):
    """Three words, too low to be a mouth's, every one of them a step down; and then it is law: a bell, and threads drawn tight across the sky."""
    out = silence(4.0)
    for i, (at, notes, mouth) in enumerate(zip((0, 8 * TICK, 16 * TICK), (('A2', 'D3', 'A3'), ('Bb2', 'D3', 'F3'), ('A2', 'C#3', 'E3')), mouths)):
        long = (.42, .42, .5)[i]
        put(out, voices(notes[:2 + extra], long, mouth, air, .18), at, 1.15)
        put(out, struck(low * 1.3, .4, 420), at, .55)
        put(out, noise(.12, 1500, 6500) * np.exp(-axis(.12) * 40), at, .4)                        # the consonant
        put(out, stitch(.3, 1700, 6000, 70, 230), at + .06, .2)
    at = 24 * TICK
    put(out, hard(struck(low, 1.3, 400), 2.8), at, 1.05)
    put(out, bell(hz('D3'), 2.6, .8), at, 1.0)
    for i, note in enumerate(('D4', 'A4', 'D5')):
        put(out, silver(((0, hz(note) * .7), (.16, note), (2.0, note)), 2.0 - .1 * i, .05, 1.5), at + .05 * i, .3)
        put(out, pluck_string(hz(note), 1.3, .8), at + .16 + .05 * i, .45)
    for note, loud in (('D3', .8), ('A3', .6), ('D4', .5)):
        put(out, violin(hz(note), 2.1, loud, vibrato=.4, attack=.04, release=1.4, press=1.1), at)
    return out


def edict_spoken():
    """Law, for those it was written for."""
    return room(spoken(50, 0, (GATHERER, WEAVER, JUDGE), .45), 2.0, .42, 3200)


def edict_everyone():
    """Law, for whoever breathes: the three women say it with you, a second bell answers a half step off, and a cord closes on your own hands."""
    out = spoken(43, 1, (JUDGE, GATHERER, WEAVER), .7)
    for i, (note, mouth) in enumerate(WOMEN):
        put(out, sung(note, 2.2, mouth, .35, .2), 24 * TICK + .04 * i, .34)
        for j in range(3):
            put(out, sung((note, 'Bb3', 'A3')[j], .45, mouth, .5, .25), j * 8 * TICK, .2)
    put(out, bell(hz('D2') * 2 * 1.0595, 2.0, 1.1), 24 * TICK + .3, .4)
    put(out, stitch(.34, 800, 4200, 40, 150), 1.55, .45)
    put(out, knotted('A2', .4), 1.8, .7)
    return room(out, 2.2, .46, 2900)


def edict_struck(variant):
    """The law answers: a stroke of the bell and the end of a cord."""
    note = ('D4', 'C#4', 'Eb4')[variant]
    out = put(silence(1.3), cut(.9, (1.0, .9, 1.1)[variant]), 0, 1.1)
    put(out, bell(hz(note), 1.2, 2.2), 0, .9)
    put(out, hard(struck(68, .45, 700), 2.2), 0, .6)
    put(out, pluck_string(hz(note), .8, .9, .988), .004, .55)
    put(out, stitch(.16, 1200, 5200, 300, 90), .05, .4)
    put(out, silver(((0, hz(note) * 4), (.22, hz(note) * 1.5)), .24, .004, .12), .0, .4)                     # the cord
    put(out, edge(.9, -.02, 5, .74), 0, .24)
    return room(out, .8, .28, 4200)


def edict_punishes():
    """Three times is enough. It is lifted, there is no air, and it comes down through him and the floor."""
    seconds = .4
    t = axis(seconds) / seconds
    out = put(silence(3.0), (edge(seconds, .12) * .6 + noise(seconds, 1200, 9000) * .6) * t ** 2.2 * np.clip((1 - t) / .03, 0, 1), 0, .8)
    put(out, breathing_in('F4', .36, JUDGE), 0, .4)
    at = 8 * TICK
    put(out, hard(struck(43, 1.5, 520), 3.2), at, 1.4)
    put(out, cut(1.0, .9), at, 1.1)
    put(out, edge(1.9, -.01, 2.0, .62), at, .55)
    put(out, bell(hz('D3'), 2.2, .9), at, .8)
    plucked(out, ('D2', 'D3', 'Eb3', 'A3'), at, .003, .6, 1.4, .95)
    put(out, struck(70, .6, 800), at + .11, .5)
    put(out, voices(('D3', 'F3'), 1.2, JUDGE, 1.2, .1), at + .06, .35)
    return room(out, 1.6, .36, 3400)


def edict_ends():
    """The words hang slack, and then they are only threads."""
    out = put(silence(2.2), rustle(.3, 40), 0, .35)
    for i, note in enumerate(('D5', 'A4', 'D4')):
        put(out, silver(((0, note), (.9, hz(note) * .8)), .9, .04, .7), .13 * i, .3)
        put(out, pluck_string(hz(note), .9, .25, .986), .13 * i, .4)
    put(out, whirl(1.1, (0, 5), (1.1, .8)) * np.linspace(1, 0, int(SR * 1.1)), .25, .35)
    put(out, cloth(.8, 1.0, 200, 1800), .3, .25)
    return room(out, 1.1, .35, 3000)


def edict_binds():
    """You wrote it. The cord knows your hands best."""
    out = put(silence(2.1), stitch(.38, 600, 3600, 40, 260), 0, .7)
    put(out, bowed(slope(.4, (0, 'D3'), (.38, 'Eb4')), line(.4, (0, .2), (.38, 1), (.4, 0)), press=1.8), 0, .7)
    at = 8 * TICK
    put(out, knotted('Eb3', .6, 1.1), at - .1, 1.2)
    put(out, hard(struck(54, .8, 420), 2.6), at, .9)
    put(out, bell(hz('D3'), 1.5, 1.3), at, .6)
    put(out, bell(hz('Eb3'), 1.3, 1.5), at, .4)
    put(out, voices(('D3',), .7, (700, 1200, 2600), 1.6, .1), at + .04, .4)                       # the air goes out of you
    return room(out, 1.1, .32, 2800)


# ------------------------------------------------------------------ escaping death

def false_death():
    """A thread snaps where all can hear it; knees, body, and a very good silence, in which one string is still held down with a finger."""
    out = put(silence(2.8), snap_(.4, 760), 0, .6)
    put(out, breath(.4, 420, 2600, .1), 0, .4)
    put(out, cloth(.45, 1.0, 200, 1900), .02, .4)
    put(out, struck(82, .35, 520), 4 * TICK, .7)
    put(out, hard(struck(56, .7, 380), 2.4), 9 * TICK, 1.2)
    put(out, noise(.3, 260, 2200) * np.exp(-axis(.3) * 15), 9 * TICK, .4)
    put(out, S.gliding(hz('D4'), hz('A3'), 1.2, .5, .1, vibrato=.2, attack=.03, release=.8, press=.6), .1)
    put(out, bell(hz('D3'), 1.6, 1.5), 9 * TICK, .4)
    put(out, silver('A5', 1.5, .4, .8), .85, .13)
    return room(out, 1.2, .34, 2500)


def false_death_ends():
    """The breath that was owed, and linen thrown off."""
    out = put(silence(1.8), breath(.5, 420, 4600, .8), 0, .75)
    put(out, cloth(.4, .9, 300, 4200), 5 * TICK, .8)
    put(out, noise(.1, 600, 5200) * np.exp(-axis(.1) * 42), 7 * TICK, .5)
    put(out, silver(((0, 'A4'), (.35, 'A5')), .4, .1, .1), 0, .2)
    heart(out, 7 * TICK, .7)
    for note, loud in (('D4', .5), ('A4', .5)):
        put(out, violin(hz(note), .95, loud, attack=.06, release=.6, press=.7), 7 * TICK)
    return room(out, .9, .28, 3600)


def prepared_death():
    """The blow is real, the one it kills was sewn. A stitch further on you are standing."""
    out = put(silence(3.0), hard(struck(58, .7, 560), 2.8), 0, 1.0)
    put(out, cut(.9), 0, .8)
    put(out, tear(.3), .04, .55)
    put(out, cloth(.6, 1.6, 240, 2400), .1, .6)
    for i in range(5):                                                                       # what it was stuffed with
        put(out, snap_(.2, chance(900, 1900)), .1 + .05 * i, .16)
    put(out, silver(((0, 'D4'), (.36, 'D6')), .36, .2, .02), .22, .35)
    at = 12 * TICK
    put(out, whirl(.3, (0, 14), (.3, 3)), at - .14, .5)
    put(out, thud(80, 460, .35), at, .6)
    put(out, breath(.7, 420, 3200, .15), at, .35)
    plucked(out, ('D4', 'A4', 'D5'), at, .02, .5, 1.2, .5)
    for note, loud in (('D4', .5), ('F4', .4), ('A4', .45)):
        put(out, violin(hz(note), 1.5, loud, attack=.05, release=1.0, press=.7), at)
    return room(out, 1.4, .36, 3400)


def fork_tone(freq, seconds, dies=1.0):
    """A tuning fork: one pure tone, and the click of steel that wakes it."""
    t = axis(seconds)
    out = np.sin(TAU * freq * t) + .3 * np.sin(TAU * freq * 1.0035 * t + 1) + .25 * np.sin(TAU * freq * 6.27 * t) * np.exp(-t * 16) + .1 * np.sin(TAU * freq * 17.5 * t) * np.exp(-t * 60)
    return out * np.exp(-t * dies) * np.minimum(1, t / .0015) * np.clip((seconds - t) / .1, 0, 1)


def fork_marked():
    """A tuning fork is struck, and its one tone becomes two that go apart."""
    seconds = 1.9
    out = put(silence(2.4), wood(1150, .07), 0, .4)
    put(out, fork_tone(hz('A4'), .5, 1.2), 0, .5)
    grow = line(seconds, (0, 0), (.03, 1), (.7, .6), (seconds, 0))
    for (up, gain) in (('D5', .42), ('E4', .42)):
        phase = TAU * np.cumsum(slope(seconds, (0, 'A4'), (.45, up), (seconds, up))) / SR
        put(out, (np.sin(phase) + .22 * np.sin(2 * phase) + .1 * np.sin(3.01 * phase)) * grow, 6 * TICK, gain)
    put(out, stitch(.16, 1800, 6500, 90, 260), 6 * TICK, .25)
    plucked(out, ('E3', 'D4'), 6 * TICK, .004, .4, 1.1, .4)
    beads(out, ('E5', 'D6'), .32, .06, .14, 1.0, 5)
    return room(out, 1.3, .36, 4600)


def fork_taken():
    """Everything runs backwards into one tone, and you are standing where you were."""
    seconds = 10 * TICK
    grow = line(seconds, (0, .15), (.47, 1), (.5, 0))
    out = silence(2.7)
    for up in ('D5', 'E4'):
        phase = TAU * np.cumsum(slope(seconds, (0, up), (.5, 'A4'))) / SR
        put(out, (np.sin(phase) + .3 * np.sin(2 * phase)) * grow, 0, .35)
    back = put(silence(.5), snap_(.4, 900) + .6 * hard(struck(70, .4, 700)), 0)[::-1] * line(seconds, (0, 0), (.45, 1), (.5, 0))
    put(out, back, 0, .7)
    put(out, whirl(seconds, (0, 18), (.5, 5))[::-1] * grow, 0, .6)
    at = seconds
    put(out, hard(struck(54, .9, 480), 2.6), at, .95)
    put(out, fork_tone(hz('A4'), 1.7, 1.8), at, .45)
    plucked(out, ('D3', 'A3', 'E4', 'A4'), at, .006, .55, 1.4, .6)
    for note, loud in (('D3', .6), ('A3', .55), ('E4', .4)):
        put(out, violin(hz(note), 1.5, loud, attack=.03, release=1.0, press=.9), at)
    beads(out, ('A5', 'E6', 'A6'), at + .02, .06, .16, 1.1, 5)
    return room(out, 1.3, .35, 4000)


def fork_fades():
    """Two fingers laid on the fork."""
    out = put(silence(1.3), fork_tone(hz('A4'), .32, 2) * line(.32, (0, 0), (.06, 1), (.32, .3)), 0, .4)
    put(out, fork_tone(hz('E4'), .8, 6), .28, .3)
    put(out, thud(140, 700, .2), .28, .3)
    put(out, pluck_string(hz('A3'), .7, .15, .982), .29, .45)
    return room(out, .8, .28, 2800)


def anchor_set():
    """A thread with a stone on it goes down, and holds."""
    out = put(silence(2.8), silver(((0, 'A5'), (.3, 'A4')), .3, .03, .04), 0, .35)
    put(out, stitch(.26, 1200, 4800, 200, 70), 0, .3)
    at = 6 * TICK
    put(out, drop(330, 1.0), at, .9)
    put(out, struck(60, .7, 420), at, .8)
    put(out, water(1.4, line(1.4, (0, 0), (.04, 1), (.5, .35), (1.4, 0)), .4, 6), at, .4)
    put(out, bell(hz('D3'), 2.0, 1.1), at + .1, .7)
    put(out, knotted('D3', .4), at + .24, .7)
    beads(out, ('D5', 'A4', 'D6'), at + .12, .2, .18, 1.4, 3.4)
    put(out, silver('D5', 1.6, .3, 1.0), at + .35, .16)
    return room(out, 1.7, .44, 2700)


def eternal_life():
    """A last beat. The river takes you in and shuts, and under it somebody hums, and does not stop humming."""
    out = silence(4.8)
    heart(out, 0, .9)
    put(out, S.gliding(hz('A4'), hz('D4'), 1.7, .6, .1, attack=.05, release=1.0, press=.6), .1)
    put(out, breath(.7, 300, 2600, .2), .2, .35)
    at = 12 * TICK
    seconds = 3.4
    put(out, drop(240, 1.0), at, .9)
    put(out, noise(.5, 260, 3000) * np.exp(-axis(.5) * 8), at, .5)
    put(out, water(seconds, line(seconds, (0, 0), (.08, 1), (.8, .7), (seconds, 0)), .3, 6), at, .75)
    put(out, bubbles(1.6, 26, 230, 760, .08, .5), at + .05, .45)
    under = sung('D4', 2.9, WEAVER, .2, .5) + .8 * sung('A3', 2.9, GATHERER, .2, .5) + .5 * sung('F4', 2.9, JUDGE, .2, .6)
    put(out, band(under, 60, 900), at + .35, .5)                                                # heard through water
    put(out, silver('D5', 2.8, 1.0, 1.4), at + .5, .16)
    for i, note in enumerate(('A4', 'F4', 'E4', 'D4')):
        put(out, bead(hz(note), 1.5, 3.4), at + .3 + .42 * i, .17 - .02 * i)
    return room(out, 2.0, .45, 2100)


def eternal_return():
    """The hum comes nearer; the water opens; you have a breath, a heart and a weight again."""
    seconds = 18 * TICK
    t = axis(seconds) / seconds
    out = put(silence(4.2), water(seconds, t ** 2.4, .8, 12), 0, .9)
    put(out, sung('D4', seconds, WEAVER, .3, .92) + sung('A3', seconds, GATHERER, .3, .92), 0, .3)
    put(out, silver(((0, 'A4'), (seconds, 'D5')), seconds, .8, .03), 0, .2)
    at = seconds
    put(out, noise(.6, 600, 7500) * np.exp(-axis(.6) * 7) * np.minimum(1, axis(.6) / .004), at, .6)
    put(out, hard(struck(48, 1.1, 420), 2.6), at, .95)
    put(out, bell(hz('D4'), 2.2, .9, True), at, .42)
    put(out, breath(.7, 460, 4400, .7), at + .1, .45)
    for i, (note, loud) in enumerate((('D3', .7), ('A3', .6), ('D4', .65), ('F#4', .6), ('D5', .5), ('F#5', .35))):
        put(out, violin(hz(note), 2.3 - .06 * i, loud, attack=.08, release=1.3, press=.8), at + .03 * i)
    heart(out, at + .55, .6)
    heart(out, at + 1.3, .5)
    for i in range(12):                                                                       # it runs off you
        put(out, drop(chance(420, 980), chance(.15, .4)), at + .15 + 1.5 * (i / 12) ** 1.4 + chance(0, .05))
    beads(out, ('D6', 'A5', 'F#6', 'D6'), at + .08, .15, .17, 1.3, 4)
    return room(out, 1.9, .45, 4000)


# ------------------------------------------------------------------ music and bending

RISE = 3.0                                                                         # seconds that R is held


def symphony_rises():
    """Three seconds without a step in them: from the lowest string up to the C# that is not D yet, faster and louder all the way."""
    t = axis(RISE) / RISE
    out = silence(RISE + .3)
    lets_go = np.clip((1 - t) / .012, 0, 1)
    swell = (.34 + .66 * t ** 1.6) * np.clip(t / .03, 0, 1) * lets_go
    shake = line(RISE, (0, 5), (RISE, 19))
    for start, end, gain, late in (('D3', 'C#5', 1.0, 0), ('A3', 'G5', .7, .25), ('F4', 'C#6', .6, .55)):
        comes = np.clip((t - late * .8) / .2, 0, 1) if late else 1.0
        put(out, bowed(slope(RISE, (0, start), (RISE, end)), swell * comes, .4, 1.2, shake), 0, gain)
    put(out, silver(((0, 'D5'), (RISE, 'C#7')), RISE, 1.6, .012, flutter=.1), 0, .24)
    put(out, whirl(RISE, (0, 1.6), (1.5, 5), (RISE, 17), pin=.35) * swell, 0, .7)
    steps = ('D4', 'E4', 'F4', 'G4', 'A4', 'Bb4', 'C#5', 'D5', 'E5', 'F5', 'G5', 'A5', 'Bb5')
    for i, note in enumerate(steps):                                                        # and small steps on top, to count by
        put(out, pluck_string(hz(note), .5, .6, .988), RISE * (i / len(steps)) ** .74, .16 + .022 * i)
    roll = 0.0
    while roll < RISE - .05:                                                                      # a drum far away comes to meet it
        put(out, thud(66, 420, .3), roll, .04 + .28 * (roll / RISE) ** 2.2)
        roll += .20 - .115 * roll / RISE
    return room(out, .5, .22, 4600)


def symphony_plays():
    """What was wound up is let go at him: three chords and the cut."""
    out = silence(3.2)
    for at, notes, loud in ((0, ('D4', 'A4', 'F5', 'D6'), 1.0), (3 * TICK, ('Bb3', 'G4', 'D5', 'Bb5'), .75), (6 * TICK, ('A3', 'G4', 'C#5', 'E5'), .85)):
        for note in notes:
            put(out, violin(hz(note), .2 if at < .3 else .32, loud * .85, vibrato=.3, attack=.01, release=.07, press=1.6), at)
        plucked(out, notes[:2], at, .004, .5 * loud, .5, .9)
        put(out, struck(72, .3, 620), at, .5 * loud)
    at = 12 * TICK
    put(out, cut(1.0), at, .9)
    put(out, hard(struck(50, 1.1, 460), 2.9), at, 1.1)
    for note, loud in (('D3', .9), ('A3', .8), ('D4', .8), ('F4', .7), ('D5', .7)):
        put(out, violin(hz(note), 1.7, loud, vibrato=1.3, attack=.012, release=1.1, press=1.4), at)
    put(out, bell(hz('D4'), 1.6, 1.3), at, .4)
    beads(out, ('D6', 'A5', 'F5', 'D5'), at + .1, .1, .15, 1.0, 5)
    return room(out, 1.6, .4, 4200)


def symphony_broken():
    """The bow slides off; what was already in the air falls down."""
    out = put(silence(1.7), bowed(slope(.34, (0, 'A4'), (.12, 'Bb4'), (.34, 'C#4')), line(.34, (0, .9), (.2, 1), (.34, 0)), press=2.2), 0, 1.0)
    put(out, bowed(slope(.3, (0, 'E5'), (.3, 'G4')), line(.3, (0, .9), (.3, 0)), press=2.2), .02, .7)
    put(out, snap_(.5, 820), .14, .8)
    plucked(out, ('C#5', 'A4', 'G4', 'E4', 'C#4'), .2, .07, .45, .8, .5, .88, .986)
    put(out, whirl(.8, (0, 9), (.8, 1)) * np.linspace(1, 0, int(SR * .8)), .15, .45)
    put(out, wood(350, .14), .16, .5)
    return room(out, .9, .3, 3400)


# the Grand Symphony: D minor, 5/4 (3 + 2), a beat is 10 ticks. Bar 1 of a movement: D minor, then B flat; bar 2: G minor, then A

def played(out, notes, up=0, loud=1.0, joined=.06, late=0.0, **bow):
    """notes: (note, beats) one after another. up: octaves; joined: how far one note reaches into the next."""
    beat = late
    for note, beats in notes:
        put(out, violin(hz(octave(note, up)), beats * BEAT + joined, loud * (1.08 if beats > .5 else .9), **{'attack': .05, 'release': .08, **bow}), beat * BEAT)
        beat += beats
    return out


def in_the_hall(out):
    """The same hall for all of it, so that one movement rings into the next."""
    return room(out, 1.5, .38, 3600)[:int(SR * 6.3)]


def grand_begins():
    """Three taps on wood; two open strings wake, and the first beat is already on its way."""
    out = silence(3.1)
    for i in range(3):
        put(out, wood(880, .12), i * BEAT, .6 + .1 * i)
        put(out, wood(520, .12), i * BEAT + .004, .4)
    for note, loud, late in (('D3', .7, 0), ('A3', .7, .25), ('A4', .5, 1.0)):
        long = 2.55 - late
        put(out, violin(hz(note), long, loud, vibrato=.3, attack=long * .8, release=.12, press=.8), late)
    put(out, silver('A5', 1.4, 1.2, .1), 1.12, .2)
    put(out, whirl(2.5, (0, .8), (2.5, 6), pin=.2) * axis(2.5) / 2.5, 0, .45)
    return room(out, 1.4, .36, 3400)


def grand_movement_1():
    """The Gatherer's: the thread is found. One violin low down, plucked strings that go slowly round it, and water."""
    out = silence(5.6)
    played(out, THEME, -1, 1.35, .1, attack=.08, release=.12, press=.95)
    for beat, notes in ((0, ('D3',)), (1, ('A3',)), (2, ('F3', 'D4')), (3, ('Bb2',)), (4, ('F3', 'D4')), (5, ('G2',)), (6, ('Bb3',)), (7, ('G3', 'D4')), (8, ('A2',)), (9, ('E3', 'C#4'))):
        plucked(out, notes, beat * BEAT, .02, .42 if len(notes) == 1 else .27, 1.4, .4)
    for note, at, beats in (('D3', 0, 3), ('Bb2', 3, 2), ('G2', 5, 3), ('A2', 8, 2)):                              # a floor to stand on
        put(out, violin(hz(note), beats * BEAT + .12, .36, vibrato=.3, attack=.25, release=.25, press=.6), at * BEAT)
    put(out, water(5.2, arch(5.2, .5), .35, 5), 0, .26)
    for beat, f in ((1.5, 520), (4.5, 610), (6.5, 470), (9.25, 680)):
        put(out, drop(f), beat * BEAT, .32)
    beads(out, ('A5', 'F6', 'E6', 'C#6'), 1.25, 1.25, .12, 1.3, 4)
    return in_the_hall(out)


def grand_movement_2():
    """The Weaver's: the thread is woven. The theme where it belongs, a second voice that always goes the other way, eighths over and under, and the loom."""
    out = silence(5.6)
    played(out, THEME, 0, 1.0, .07)
    played(out, (('F4', 1.5), ('F4', .5), ('G4', 1), ('F4', 1), ('D4', 1), ('Bb4', 1.5), ('Bb4', .5), ('G4', 1), ('A4', 1), ('G4', 1)), 0, .62, .05, press=.8)
    weft = ('D4', 'A4', 'F4', 'D5', 'A4', 'F4', 'D4', 'Bb4', 'F4', 'D5', 'D4', 'Bb4', 'G4', 'D5', 'Bb4', 'G4', 'C#4', 'A4', 'E4', 'G4')
    for i, note in enumerate(weft):
        put(out, pluck_string(hz(note), .7, .6, .992), i * BEAT / 2, .46 if i % 2 == 0 else .34)
    for note, at, beats in (('D3', 0, 1.5), ('D3', 2, 1), ('Bb2', 3, 2), ('G2', 5, 1.5), ('G2', 7, 1), ('A2', 8, 2)):
        put(out, violin(hz(note), beats * BEAT * .9, .6, vibrato=.3, attack=.03, release=.12, press=1.0), at * BEAT)
    for bar in (0, 5):                                                                         # clack on 1, 3 and 4; through on 2 and 5
        for beat, pitch, loud in ((0, 560, .6), (2, 470, .4), (3, 520, .55), (4.5, 450, .3)):
            put(out, wood(pitch), (bar + beat) * BEAT, loud)
        for beat in (1, 4):
            put(out, swish(.24, 1800, 7000, .7), (bar + beat) * BEAT - .06, .2)
    return in_the_hall(out)


def grand_movement_3():
    """The Judge's: the thread is stretched. The theme shaking an octave up, short hard strokes under it, a bell on every bar, and a run that wants to be somewhere."""
    out = silence(5.6)
    for up, loud in ((1, 1.05), (0, .95)):
        played(out, THEME, up, loud, .03, attack=.03, release=.06, tremolo=12, press=1.3)
    roots = (('D3', 'A3'),) * 6 + (('Bb2', 'F3'),) * 4 + (('G2', 'D3'),) * 6 + (('A2', 'E3'),) * 4
    for i, (low, high) in enumerate(roots):
        hits = 1.0 if i in (0, 6, 10, 16) else .66
        for note in (low, high):
            put(out, violin(hz(note), .17, .85 * hits, vibrato=0, attack=.008, release=.07, press=1.6), i * BEAT / 2)
        put(out, struck(74, .2, 620), i * BEAT / 2, .42 * hits)
    for beat, note in ((0, 'D4'), (3, 'Bb3'), (5, 'G3'), (8, 'A3')):
        put(out, bell(hz(note), 1.4, 1.5), beat * BEAT, .5)
        put(out, hard(struck(52, .6, 460), 2.2), beat * BEAT, .55)
    put(out, edge(1.1, .06, 1.8, 1.05) * np.clip(axis(1.1) / .3, 0, 1), 5 * BEAT, .22)
    for i, note in enumerate(('A4', 'B4', 'C#5', 'D5', 'E5', 'F5', 'G5', 'A5')):                                # two beats of sixteenths, and there is no note after them
        put(out, violin(hz(note), .14, .5 + .07 * i, vibrato=0, attack=.012, release=.03, press=1.3), 8 * BEAT + i * BEAT / 4)
        put(out, pluck_string(hz(note), .25, .8, .985), 8 * BEAT + i * BEAT / 4, .3)
    put(out, noise(1.0, 1500, 9000) * (axis(1.0)) ** 3 * np.clip((1 - axis(1.0)) / .02, 0, 1), 8 * BEAT, .22)
    return in_the_hall(out)


def grand_crescendo():
    """All of them. For one more bar it holds back (not D yet: B flat, then A), and then the thread that never came to rest comes to rest."""
    out = silence(6.2)
    for note, loud in (('Bb2', .9), ('F3', .7), ('D4', .75), ('Bb4', .7), ('F5', .5)):
        put(out, section(note, 3 * BEAT, loud, attack=.015, release=.12, press=1.3), 0)
    played(out, (('D5', 1.5), ('A4', .5), ('Bb4', 1)), 1, 1.0, .03, attack=.02, press=1.3)
    played(out, (('D5', 1.5), ('A4', .5), ('Bb4', 1)), 0, .8, .03, attack=.02, press=1.3)
    for note, loud in (('A2', .9), ('E3', .7), ('G4', .6), ('C#5', .6)):
        put(out, section(note, 2 * BEAT - .02, loud, attack=.02, release=.05, press=1.3, tremolo=13), 3 * BEAT)
    for i, note in enumerate(('A4', 'C#5', 'E5', 'G5', 'A5', 'Bb5', 'C#6', 'E6')):
        put(out, violin(hz(note), .15, .75 + .05 * i, vibrato=0, attack=.012, release=.03, press=1.3), 3 * BEAT + i * BEAT / 4)
    for beat, low in ((0, 50), (3, 48)):
        put(out, hard(struck(low, 1.1, 460), 2.8), beat * BEAT, 1.0)
        put(out, noise(.6, 1800, 9000) * np.exp(-axis(.6) * 7), beat * BEAT, .25)
    put(out, bell(hz('Bb3'), 1.3, 1.6, True), 0, .5)
    plucked(out, ('Bb2', 'F3', 'D4', 'F4'), 0, .01, .6, 1.2, .8)
    for i in range(16):                                                                         # the drums run up to it
        put(out, struck(70, .22, 560), 3 * BEAT + i * BEAT / 8, .12 + .035 * i)
    at = 5 * BEAT
    put(out, hard(struck(41, 2.0, 420), 3.2), at, 1.6)
    put(out, noise(1.6, 1400, 9000) * np.exp(-axis(1.6) * 3.2), at, .3)
    put(out, bell(hz('D3'), 3.2, .7, True), at, 1.0)
    put(out, bell(hz('D4'), 2.6, .9, True), at, .45)
    for note, loud in (('D3', 1.0), ('A3', .85), ('D4', .85), ('A4', .75), ('D5', .8), ('D6', .7)):
        put(out, section(note, 3.1, loud, attack=.012, release=2.0, press=1.3), at)
    for note, loud in (('F#4', .7), ('F#5', .45)):                                                     # and it is the kind third
        put(out, section(note, 2.6, loud, attack=.35, release=1.7, press=.8), at + .3)
    plucked(out, ('D3', 'A3', 'D4', 'F#4', 'A4', 'D5'), at, .014, .7, 1.8, .8)
    for i, (note, mouth) in enumerate((('A3', GATHERER), ('D4', WEAVER), ('F#4', JUDGE))):
        put(out, sung(note, 2.8, mouth, .3, .2), at + .05, .42)
    beads(out, ('D6', 'A6', 'F#6', 'D7', 'A6'), at + .35, .22, .15, 1.4, 3.6)
    return room(out, 2.0, .4, 4000)[:int(SR * 7.0)]


def grand_ends():
    """The hall is empty. Someone tries the first two notes again, very softly, and leaves it there."""
    out = silence(3.4)
    put(out, silver('D6', 2.6, .5, 1.6), 0, .2)
    for i, (note, loud) in enumerate((('D3', .5), ('A3', .42), ('D4', .4), ('A4', .34), ('D5', .3))):
        put(out, pluck_string(hz(note), 1.8, .3, .997), .24 * i, loud)
    put(out, violin(hz('D5'), .8, .34, attack=.14, release=.3, press=.4), 1.2)
    put(out, violin(hz('A4'), 1.4, .32, attack=.14, release=1.0, press=.4), 1.86)
    put(out, whirl(2.0, (0, 4), (2.0, .5), pin=.2) * np.linspace(1, 0, int(SR * 2.0)), 0, .3)
    return room(out, 1.8, .46, 3000)


def word_of_fate():
    """It is told how it ends. Then every thread in it is drawn tight at once, and it can't move a finger."""
    out = put(silence(2.8), voices(('D2', 'A2', 'Eb3'), .75, (480, 1050, 2600), .9, .22), 0, 1.0)
    put(out, breath(.4, 1100, 6000, .25), 0, .3)
    put(out, boom(47, .8, 4), .02, .6)
    at = 8 * TICK
    for i, note in enumerate(('D5', 'Eb5', 'A5', 'Bb5', 'E6')):
        put(out, silver(((0, hz(note) * .6), (.1, note), (1.9, note)), 1.9 - .15 * i, .02, 1.3, flutter=.5), at - .1 + .008 * i, .28)
        put(out, pluck_string(hz(note), .5, .95, .98), at + .008 * i, .35)
    put(out, hard(struck(58, .6, 460), 2.3), at, .8)
    put(out, violin(hz('Eb4'), 1.5, .5, vibrato=0, attack=.05, release=1.1, tremolo=17, press=.8), at)
    for i in range(3):                                                                            # its heart is the only thing that moves
        put(out, thud(60, 300, .28), at + .45 + .27 * i, .5 - .1 * i)
    return room(out, 1.5, .4, 3400)


def silenced():
    """A word begins, and is sewn shut: three stitches."""
    out = put(silence(1.6), sung('A3', .45, JUDGE, .5, .2) * line(.45, (0, 1), (.15, 1), (.18, .35), (.35, .25), (.38, .1), (.45, 0)), 0, .8)
    put(out, cloth(.3, .6, 200, 1500), .08, .5)
    for i, at in enumerate((3, 7, 11)):
        put(out, stitch(.15, 1100, 5400, 110 + 30 * i, 330), at * TICK - .13, .75)
        put(out, thud(130 - 12 * i, 700, .16), at * TICK, .5)
        put(out, wood(520 - 40 * i, .07), at * TICK, .25)
    put(out, pluck_string(hz('D4'), .45, .25, .97), 11 * TICK, .7)
    put(out, wood(340, .1), 11 * TICK, .35)
    return room(out, .4, .15, 2800)


def silence_ends():
    """The thread is drawn out again, and there is air."""
    out = put(silence(1.5), stitch(.42, 1400, 6000, 300, 60), 0, .55)
    put(out, breath(.6, 420, 4600, .5), .3, .5)
    put(out, sung('A3', .8, WEAVER, .6, .4, to='D4'), .34, .45)
    plucked(out, ('A4', 'D5'), .36, .09, .4, .8, .4)
    return room(out, .7, .28, 4200)


def fates_swapped():
    """What was high comes down, what was low goes up; for a moment they are in the same place."""
    seconds = 1.2
    grow = line(seconds, (0, 0), (.05, .7), (.5, 1), (.9, .8), (seconds, 0))
    out = put(silence(2.4), bowed(slope(seconds, (0, 'D5'), (.12, 'D5'), (.88, 'F3'), (seconds, 'F3')), grow, .3, 1.1), 0, .8)
    put(out, bowed(slope(seconds, (0, 'F3'), (.12, 'F3'), (.88, 'D5'), (seconds, 'D5')), grow, .3, 1.1), 0, .8)
    put(out, silver(((0, 'D6'), (.12, 'D6'), (.88, 'F4'), (seconds, 'F4')), seconds, .05, .3), 0, .22)
    put(out, whirl(1.0, (0, 3), (.5, 15), (1.0, 3)), 0, .7)
    at = 10 * TICK
    put(out, struck(64, .6, 520), at, .8)
    put(out, stitch(.16, 1200, 6000, 300, 500), at - .06, .5)
    plucked(out, ('D3', 'D5'), .92, .05, .6, 1.1, .5)
    put(out, wood(430, .14), .92, .5)
    return room(out, 1.1, .32, 3900)


def three_fates():
    """Three doors, one after another; behind each of them somebody goes on playing."""
    out = silence(3.4)
    for i, (low, note, third, mouth) in enumerate((('D3', 'D4', 'F#4', GATHERER), ('Bb2', 'F4', 'Bb4', WEAVER), ('C#3', 'A4', 'E5', JUDGE))):
        at = i * 7 * TICK
        put(out, pluck_string(hz(low), 1.4, .6), at, .6)
        put(out, bead(hz(octave(note, 1)), 1.6, 3.4), at, .34)
        put(out, bead(hz(octave(third, 1)), 1.4, 3.8), at + .06, .2)
        put(out, violin(hz(note), 1.9 - .2 * i, .42, attack=.2, release=1.0, press=.5), at)
        put(out, violin(hz(third), 1.8 - .2 * i, .3, attack=.25, release=1.0, press=.5), at + .03)
        put(out, sung(note, 1.8 - .2 * i, mouth, .4, .3), at, .2)
        put(out, swish(.3, 700, 4600, .5), at - .1 if i else 0, .22)
    return room(out, 1.8, .46, 4200)


def new_fate():
    """The other two are cut off in the middle; this one opens."""
    out = put(silence(3.4), pluck_string(hz('F4'), .2, .6, .98), 0, .5)
    put(out, pluck_string(hz('A4'), .2, .6, .98), .08, .5)
    put(out, cut(.45, 1.1), .02, .45)
    put(out, cut(.45, 1.2), .1, .45)
    at = 6 * TICK
    put(out, swish(.3, 900, 6000, .92), 0, .45)
    put(out, bell(hz('D4'), 2.2, .9, True), at, .75)
    put(out, struck(56, .8, 420), at, .6)
    for i, (note, loud) in enumerate((('D4', .7), ('A4', .6), ('E5', .5), ('F#5', .5), ('A5', .4))):
        put(out, violin(hz(note), 2.1 - .08 * i, loud, attack=.07, release=1.2, press=.8), at + .05 * i)
    plucked(out, ('D4', 'A4', 'D5', 'F#5', 'A5'), at, .05, .5, 1.3, .6)
    beads(out, ('D6', 'F#6', 'A6', 'D7'), at + .1, .1, .16, 1.3, 4.2)
    put(out, whirl(1.4, (0, 9), (1.4, 2)) * np.linspace(1, 0, int(SR * 1.4)), at, .35)
    return room(out, 1.7, .44, 4600)


def new_fate_ends():
    """That life is wound up and laid with the others."""
    out = put(silence(2.4), whirl(1.0, (0, 3), (.9, 8), (1.0, 8)) * line(1.0, (0, .4), (.9, 1), (1.0, 0)), 0, .5)
    plucked(out, ('A5', 'F#5', 'D5', 'A4', 'F4'), 0, .15, .42, 1.0, .45, .92)
    beads(out, ('A6', 'F#6', 'D6'), 0, .15, .12, 1.0, 5)
    put(out, S.gliding(hz('F#4'), hz('F4'), 1.6, .4, .3, attack=.15, release=.8, press=.5), .1)
    put(out, wood(410, .16), .95, .5)
    put(out, pluck_string(hz('D3'), 1.2, .3), .95, .55)
    return room(out, 1.3, .38, 3400)


# ------------------------------------------------------------------ Judgement

def blade_of_fate():
    """It is drawn back so far that the whole tune goes thin; then one cut, from one end of the sky to the other, and it takes a while until things fall."""
    seconds = 8 * TICK
    t = axis(seconds) / seconds
    out = put(silence(4.0), edge(seconds, .3) * t ** 1.5 * np.clip((1 - t) / .02, 0, 1), 0, .5)
    put(out, bowed(slope(seconds, (0, 'D4'), (seconds, 'C#6')), t ** 1.4 * np.clip((1 - t) / .02, 0, 1), press=1.2), 0, .7)
    put(out, whirl(seconds, (0, 5), (seconds, 22)) * t, 0, .6)
    at = seconds
    put(out, cut(1.3, .9), at, 1.3)
    put(out, swish(.5, 700, 9000, .12), at, .9)
    put(out, edge(2.4, -.015, 1.7, 1.0), at, .62)
    put(out, edge(2.0, -.02, 2.2, .5), at, .4)
    put(out, hard(struck(41, 1.8, 480), 3.2), at + .02, 1.6)
    for note, loud in (('D3', 1.0), ('A3', .7), ('Eb4', .45), ('D5', .6)):
        put(out, violin(hz(note), 2.2, loud, vibrato=.5, attack=.012, release=1.6, press=1.4, end_bend=-1.0), at + .02)
    for i, note in enumerate(('A5', 'F5', 'E5', 'D5', 'Eb5', 'C#5', 'A4')):                                   # cut threads, falling
        put(out, pluck_string(hz(note), .7, .6, .988), at + .32 + .09 * i + .008 * i * i, .34 - .03 * i)
        put(out, bead(hz(note), .7, 7), at + .32 + .09 * i + .008 * i * i, .1)
    put(out, struck(62, .7, 380), at + .95, .5)
    return room(out, 1.9, .4, 4600)


def blessing_cut(variant):
    """A bright thread sings; it stops."""
    note = ('F#5', 'A5', 'D6')[variant]
    long = .16
    t = axis(long)
    out = put(silence(.85), (silver(note, long, .03, .004) + .7 * silver(hz(note) * 1.5, long, .03, .004)) * np.clip((long - t) / .004, 0, 1), 0, .42)
    put(out, cut(.8, 1.25), long, 1.0)
    put(out, silver(((0, hz(note) * .94), (.4, hz(note) * .6)), .4, .004, .34), long + .02, .3)
    beads(out, (hz(note) * .75, hz(note) * .56), long + .1, .08, .16, .5, 11)
    return room(out, .5, .2, 5600)


def no_healing():
    """A warm chord tries to begin on a wound that is not listening."""
    out = silence(1.5)
    for i, note in enumerate(('D4', 'F#4', 'A4')):
        put(out, S.gliding(hz(note), hz(note) * (.944, .9, .93)[i], .75, .5, .25, vibrato=.2, attack=.12, release=.3, press=.6), .03 * i)
    put(out, stitch(.3, 900, 4200, 240, 50), .34, .5)
    put(out, bead(hz('A5'), .5, 9), .02, .2)
    put(out, pluck_string(hz('Eb4'), .8, .3, .98), .42, .6)
    put(out, thud(76, 380, .35), .42, .5)
    return room(out, .7, .24, 2800)


def blade_drawn():
    """She holds it out by the blade. You take it by the hilt."""
    seconds = 11 * TICK
    t = axis(seconds)
    out = put(silence(3.0), (noise(seconds, 2400, 9500) * (.6 + .4 * np.sin(TAU * 74 * t)) * .5 + edge(seconds, .26, 0, .9) * .55) * np.sin(math.pi * np.clip(t / seconds, 0, 1)) ** .7, 0, .85)
    put(out, breathing_in('F4', seconds - .03, JUDGE), 0, .28)
    at = seconds
    put(out, edge(1.9, 0, 2.0, 1.24), at, .45)
    put(out, wood(560, .14), at, .6)
    put(out, hard(struck(56, .8, 460), 2.3), at, .8)
    for note, loud in (('D3', .65), ('A3', .5), ('F4', .4)):
        put(out, violin(hz(note), 1.6, loud, vibrato=.2, attack=.03, release=1.0, press=1.2), at)
    put(out, bell(hz('F4'), 1.2, 2), at, .22)
    return room(out, 1.4, .38, 5000)


def blade_swing(variant):
    """The air closes behind it a little late."""
    high = (9500, 8200, 10500)[variant]
    out = put(silence(.75), swish(.19, (1700, 1400, 2000)[variant], high, .5), 0, .9)
    put(out, swish(.16, 420, 1800, .5), .02, .4)
    put(out, edge(.55, (-.02, .015, -.03)[variant], 8, (1.3, 1.16, 1.42)[variant]), 2 * TICK, .3)
    put(out, snap_(.2, (1700, 1500, 1900)[variant]), 2 * TICK, .22)
    put(out, thud((90, 80, 100)[variant], 560, .22), 2 * TICK, .5)
    return room(out, .45, .2, 6000)


def blade_away():
    """The ring is all that was left of it, and she takes that too."""
    seconds = 1.1
    out = put(silence(1.8), edge(seconds, -.10, 0, 1.24) * arch(seconds, 1.2, .25), 0, .4)
    put(out, swish(.7, 1200, 7000, .3), 0, .35)
    put(out, breathing_in('F4', .8, JUDGE)[::-1], .2, .3)
    put(out, pluck_string(hz('F3'), .9, .3, .99), .1, .4)
    return room(out, 1.1, .36, 4600)


def judged():
    """She weighs it for as long as one weighs a feather."""
    at = 2 * TICK
    out = put(silence(2.0), swish(.14, 1500, 9000, .85), 0, .7)
    put(out, cut(1.0), at, .95)
    put(out, hard(struck(56, .8, 520), 2.6), at, 1.0)
    put(out, edge(1.1, 0, 3.4, .84), at, .4)
    put(out, bell(hz('F3'), 1.4, 1.6), at, .65)
    put(out, violin(hz('D3'), 1.1, .7, vibrato=.3, attack=.012, release=.8, press=1.4), at)
    put(out, violin(hz('F3'), 1.0, .5, vibrato=.3, attack=.012, release=.8, press=1.4), at)
    return room(out, 1.1, .32, 3900)


def judged_end():
    """The same, and nothing after it."""
    seconds = 8 * TICK
    t = axis(seconds) / seconds
    out = put(silence(3.6), breathing_in('F4', seconds - .02, JUDGE), 0, .5)
    put(out, edge(seconds, .1, 0, .84) * t ** 2, 0, .35)
    at = seconds
    put(out, cut(1.2, .85), at, 1.15)
    put(out, hard(struck(43, 1.6, 460), 3.0), at, 1.4)
    put(out, bell(hz('F3'), 2.4, .8), at, .8)
    put(out, bell(hz('D3'), 2.6, .7), at + .02, .8)
    put(out, edge(1.8, -.02, 1.8, .55), at, .45)
    for note, loud in (('D3', .9), ('F3', .6), ('A3', .5)):
        put(out, violin(hz(note), 1.9, loud, vibrato=.4, attack=.012, release=1.5, press=1.3), at)
    for i, note in enumerate(('F4', 'E4', 'C#4', 'D4')):                                                 # the last of his thread runs out, and stops on D
        put(out, pluck_string(hz(note), 1.0, .4, .99), at + .5 + .22 * i, .42 - .05 * i)
    put(out, hard(struck(58, .5, 380), 2), at + 1.16, .45)
    return room(out, 1.7, .4, 3000)


def last_edict_named():
    """The Gatherer says who. The Weaver says how. The Judge says when. A bell; and a thread is drawn out of the sky, as thin as it can be, and stays."""
    out = silence(5.0)
    for i, (note, mouth, notes) in enumerate((('A3', GATHERER, ('A2', 'E3')), ('D4', WEAVER, ('Bb2', 'F3')), ('F4', JUDGE, ('C#3', 'A3')))):
        at = 10 * i * TICK
        put(out, sung(note, .55, mouth, .8, .2, to=hz(note) * .944), at, .7)
        put(out, voices(notes, .5, mouth, .7, .2), at, .6)
        put(out, struck(64 - 5 * i, .5, 420), at, .6)
        put(out, noise(.1, 1500, 6500) * np.exp(-axis(.1) * 44), at, .4)
    at = 32 * TICK
    put(out, rush(.5, 2400, 260) * (axis(.5) / .5) ** 2, at - .5, .35)
    put(out, hard(struck(39, 1.9, 380), 3.2), at, 1.55)
    put(out, bell(hz('D2') * 2, 3.1, .6), at, 1.2)
    put(out, bell(hz('D2') * 2 * 1.0595, 2.0, 1.0), at + .02, .35)
    for note, loud in (('D2', 1.0), ('A2', .7), ('D3', .8), ('F3', .45)):
        put(out, violin(hz(note), 2.7, loud, vibrato=.4, attack=.05, release=1.8, press=1.2), at)
    seconds = 3.0
    put(out, silver(((0, 'D5'), (.5, 'D7'), (seconds, 'D7')), seconds, .2, 1.4, flutter=.5), at + .1, .24)
    for i in range(5):
        put(out, wood(1500, .06), at + .9 + .42 * i, .16 - .02 * i)                                             # it is being counted
    return room(out, 2.1, .44, 2800)


def last_edict_dies():
    """The thread is cut. Everything it held comes down."""
    seconds = 8 * TICK
    t = axis(seconds) / seconds
    out = put(silence(4.2), silver(((0, 'D7'), (seconds, 'Eb7')), seconds, .02, .008), 0, .3)
    put(out, bowed(slope(seconds, (0, 'D5'), (seconds, 'Eb5')), t * np.clip((1 - t) / .02, 0, 1), press=1.0, tremolo=16), 0, .5)
    at = seconds
    put(out, cut(1.3, 1.0), at, 1.3)
    put(out, hard(struck(38, 2.0, 420), 3.3), at, 1.7)
    put(out, bell(hz('D3'), 3.0, .7), at, 1.0)
    put(out, bell(hz('G#3'), 1.9, 1.2), at, .35)
    for note, loud in (('D2', 1.0), ('D3', .9), ('A3', .6), ('F4', .55), ('D5', .4)):
        put(out, violin(hz(note), 2.5, loud, vibrato=.6, attack=.012, release=2.0, press=1.3, end_bend=-2.0), at)
    put(out, voices(('D3', 'F3', 'A3'), 2.2, (600, 1050, 2600), 1.2, .08), at + .05, .4)
    for i in range(6):
        put(out, struck(chance(60, 110), .4, 420), at + .3 + .19 * i + chance(0, .05), .5 - .06 * i)
    heart(out, at + 1.75, .4)
    return room(out, 2.0, .42, 2900)


def last_edict_sleeps():
    """Three women sing a child to sleep; each bar is slower, and the last note is a breath."""
    out = silence(4.6)
    at, gap = 0.0, .27
    for i, note in enumerate(('A5', 'F5', 'D5', 'E5', 'C5', 'A4', 'Bb4', 'A4')):
        put(out, bead(hz(note), 1.6, 3.2), at, .4 - .025 * i)
        put(out, pluck_string(hz(octave(note, -1)), 1.3, .25, .996), at, .4 - .02 * i)
        at += gap
        gap *= 1.09
    for i, (note, to, mouth) in enumerate((('F3', 'E3', GATHERER), ('A3', 'A3', WEAVER), ('D4', 'C4', JUDGE))):
        put(out, sung(note, 3.2, mouth, .35, .35, to=to), .1 + .15 * i, .34)
    put(out, violin(hz('D3'), 3.2, .45, vibrato=.5, attack=.6, release=1.6, press=.5), 0)
    put(out, breath(1.5, 240, 1500, .35), 2.5, .4)
    put(out, cloth(.9, .8, 180, 1500), .1, .22)
    return room(out, 1.8, .46, 2700)


def last_edict_leaves():
    """It is pulled away by its thread, farther than there is room for, and a door shuts behind it."""
    seconds = 16 * TICK
    t = axis(seconds) / seconds
    out = put(silence(3.6), rush(seconds, 320, 3400) * (.3 + .7 * t) * np.clip((1 - t) / .03, 0, 1), 0, .7)
    put(out, bowed(slope(seconds, (0, 'A4'), (.2, 'A4'), (seconds, 'D3')), line(seconds, (0, 1), (.4, .9), (seconds, .15)), press=1.2), 0, .8)
    put(out, silver(((0, 'A5'), (seconds, 'A6')), seconds, .05, .1), 0, .35)
    put(out, whirl(seconds, (0, 4), (seconds, 18)), 0, .6)
    put(out, S.gliding(hz('D5'), hz('A3'), seconds, .4, .1, attack=.03, release=.2), 0)
    at = seconds
    put(out, knock(.8, 1.4), at, 1.2)
    put(out, bell(hz('D3'), 1.8, 1.2), at, .45)
    put(out, noise(2.0, 160, 900) * np.exp(-axis(2.0) * 1.6), at + .05, .2)                                      # the room it is not in
    put(out, silver('A5', 1.8, .3, 1.4), at + .3, .1)
    return room(out, 1.9, .46, 2500)


def last_edict_serves():
    """One knee. The other. A thread round the neck, and two drums that are waiting for an order."""
    out = put(silence(3.8), stitch(.3, 800, 4200, 50, 200), 0, .4)
    put(out, S.gliding(hz('A3'), hz('D3'), .9, .7, .2, vibrato=.2, attack=.05, release=.3, press=1.0), 0)
    put(out, struck(84, .4, 520), 6 * TICK, .8)
    put(out, hard(struck(66, .5, 480), 2.2), 14 * TICK, .9)
    put(out, knotted('D3', .6), 24 * TICK - .1, 1.3)
    at = 24 * TICK
    for i, note in enumerate(('D3', 'A3', 'D4', 'F4')):
        put(out, violin(hz(note), 1.9 - .1 * i, .6 - .06 * i, vibrato=.3, attack=.03, release=.9, press=1.2), at)
    put(out, bell(hz('D3'), 1.8, 1.1), at, .5)
    for i, (late, loud) in enumerate(((0, 1), (.5, .6), (.75, .6), (1.0, 1))):
        put(out, hard(struck(62, .45, 460), 2.4), at + late, .75 * loud)
    for i, (note, mouth) in enumerate(WOMEN):
        put(out, sung(note, 1.7, mouth, .3, .2), at + .02, .24)
    return room(out, 1.4, .36, 3000)


def last_edict_forgiven():
    """The knot is undone, not cut. The theme, warm, and it ends where it always wanted to."""
    out = put(silence(5.0), stitch(.36, 1300, 5200, 220, 60), 0, .35)
    at = 8 * TICK
    late = at
    for i, (note, long) in enumerate((('A4', .3), ('Bb4', .3), ('A4', .3), ('F#5', .55), ('E5', .3), ('D5', 1.9))):
        put(out, violin(hz(note), long + .08, .85, attack=.07, release=.12 if i < 5 else 1.2, press=.7), late)
        late += long
    for i, (note, loud) in enumerate((('D3', .6), ('A3', .5), ('D4', .45), ('F#4', .4))):
        put(out, violin(hz(note), 3.2 - .1 * i, loud, attack=.4, release=1.6, press=.55), at + .06 * i)
        put(out, pluck_string(hz(note), 1.5, .4), at + .06 * i, .4)
    put(out, bell(hz('D4'), 2.4, .9, True), at + 1.75, .4)
    for i, (note, mouth) in enumerate((('A3', GATHERER), ('D4', WEAVER), ('F#4', JUDGE))):
        put(out, sung(note, 2.0, mouth, .35, .3), at + 1.7, .3)
    beads(out, ('D6', 'F#6', 'A6', 'D7'), at + 1.75, .12, .16, 1.4, 4)
    return room(out, 1.9, .46, 4200)


def last_edict_undone():
    """The thread that hung there for so long is let go."""
    out = put(silence(2.8), silver(((0, 'D7'), (.2, 'D7'), (1.5, 'D5')), 1.5, .02, .9), 0, .32)
    put(out, snap_(.5, 700), 4 * TICK, .6)
    put(out, struck(64, .6, 400), 4 * TICK, .5)
    plucked(out, ('D5', 'C5', 'A4', 'F4', 'D4'), 4 * TICK, .15, .45, 1.0, .4, .9, .99)
    put(out, breathing_in('D4', 1.3, WEAVER)[::-1], .3, .4)
    put(out, whirl(1.6, (0, 8), (1.6, .6)) * np.linspace(1, 0, int(SR * 1.6)), .2, .45)
    return room(out, 1.4, .4, 3400)


# ------------------------------------------------------------------ prices

def debt_grows(variant):
    """One tooth of a ratchet, and a string that is a little tighter for it."""
    note = ('Eb3', 'D3')[variant]
    out = put(silence(.6), wood((980, 900)[variant], .07), 0, .6)
    put(out, wood((420, 390)[variant], .12), .045, .8)
    put(out, pluck_string(hz(note) * 2, .5, .4, .985), .05, .55)
    put(out, S.gliding(hz(note) * 2, hz(note) * 2.12, .32, .5, 0, vibrato=0, attack=.02, release=.15, press=1.4), .05)
    return room(out, .35, .15, 2800)


def debt_paid():
    """Three teeth back."""
    out = silence(1.2)
    for i in range(3):
        put(out, wood(960 + 90 * i, .06), .09 * i, .55)
        put(out, wood(480 + 40 * i, .1), .09 * i + .02, .45)
    plucked(out, ('A4', 'D5'), .27, .07, .5, .9, .5)
    beads(out, ('A5', 'D6'), .27, .07, .24, .9, 6)
    put(out, S.gliding(hz('Eb4'), hz('D4'), .8, .45, .1, vibrato=.3, attack=.05, release=.4, press=.7), .1)
    return room(out, .7, .25, 4200)


def debt_calls():
    """Three knocks on a door that you do not have."""
    out = silence(4.4)
    for i in range(3):
        put(out, hard(knock(1 - .05 * i, 1.4), 1.8), 16 * i * TICK, 1.3 + .1 * i)
        put(out, bell(hz('D3'), 1.3, 1.8), 16 * i * TICK, .2 + .1 * i)
    seconds = 3.8
    grow = line(seconds, (0, 0), (.4, .15), (2.6, 1), (3.0, .9), (seconds, 0))
    put(out, bowed(slope(seconds, (0, 'D2'), (seconds, 'D2')), grow, .2, 1.3, 7), .2, .5)
    put(out, bowed(slope(seconds, (0, 'A2'), (2.6, 'Eb3'), (seconds, 'Eb3')), grow, .2, 1.2, 9), .2, .36)
    put(out, silver(((0, 'C#6'), (seconds, 'D6')), seconds, 1.6, 1.0, flutter=.6), .3, .13)
    links = silence(1.5)                                                                             # and a scale that finds its level
    for i in range(22):
        put(links, S.bead(chance(2100, 4700), .14, 34), 1.3 * (i / 22) ** 1.2 + chance(0, .03), chance(.1, .5) * (1 - i / 30))
    put(out, links, 2.1, .3)
    return room(out, 2.1, .46, 2200)


def debt_tick(variant):
    """A knuckle on wood: tick, tock."""
    pitch = (1.0, .84)[variant]
    out = put(silence(.5), wood(610 * pitch, .16), 0, 1.0)
    put(out, wood(1330 * pitch, .06), 0, .5)
    put(out, thud(88 * pitch, 460, .25), 0, .6)
    put(out, pluck_string(hz('D3') * pitch * 2, .3, .5, .96), .003, .35)
    return room(out, .5, .22, 2600)


def debt_collected():
    """The door gives. Everything that was ever woven for you is pulled out by the ends. The door shuts."""
    out = put(silence(4.4), hard(knock(.72, 1.5), 2.8), 0, 1.2)
    put(out, hard(struck(40, 1.5, 460), 3.2), 0, 1.3)
    put(out, noise(.7, 220, 5200) * np.exp(-axis(.7) * 9), 0, 1.1)                                             # planks
    for i, late in enumerate((.03, .07, .13, .2)):
        put(out, wood(chance(260, 620), .2), late, .7 - .1 * i)
    put(out, creak(.5, (0, 190), (.12, 90), (.5, 26), wooden=((230, 40, 1), (560, 90, .9), (1300, 200, .5))), .02, .7)
    seconds = 1.75
    pull = line(seconds, (0, .3), (1.3, 1), (1.7, 1), (seconds, 0))
    for start, end, gain in (('D5', 'Eb3', .8), ('A4', 'A2', .7), ('F4', 'D3', .6)):
        put(out, bowed(slope(seconds, (0, start), (.25, start), (seconds, end)), pull, .3, 1.5, line(seconds, (0, 14), (seconds, 6))), .2, gain)
    put(out, rush(seconds, 2600, 260) * pull, .2, .7)
    put(out, whirl(seconds, (0, 6), (1.2, 20), (seconds, 22)) * pull, .2, .7)
    for i in range(14):
        put(out, snap_(.25, chance(600, 1700)), .3 + 1.5 * (i / 14) ** .8 + chance(0, .04), chance(.12, .32))
    put(out, voices(('D3', 'Eb3', 'A3'), 1.6, (760, 1250, 2700), 1.2, .5), .25, .4)
    at = 40 * TICK
    put(out, hard(knock(.6, 1.6), 2.8), at, 1.5)
    put(out, bell(hz('D3'), 2.2, .9), at, .8)
    for note, loud in (('D2', .9), ('D3', .7), ('A2', .5)):
        put(out, violin(hz(note), 1.8, loud, vibrato=.3, attack=.012, release=1.5, press=1.2), at)
    return room(out, 1.9, .4, 2500)


def backlash(variant):
    """Some threads were not finished with you."""
    out = put(silence(1.2), snap_(.45, (760, 900, 640)[variant]), 0, 1.0)
    for i, at in enumerate((.05, .085, .15)[: (3, 2, 3)[variant]]):
        put(out, snap_(.35, chance(700, 1600)), at, .55 - .1 * i)
    put(out, hard(struck((64, 70, 58)[variant], .5, 520), 2.2), .01, .8)
    plucked(out, (('D3', 'Eb3'), ('A2', 'Bb2'), ('F3', 'E3'))[variant], .01, .012, .6, .8, .9, .9, .984)
    put(out, breath(.4, 520, 3200, .2), .12, .4)                                                             # through the teeth
    return room(out, .6, .22, 3600)


def heart_torn():
    """A beat; then linen, only it is not linen."""
    out = put(silence(2.2), hard(struck(56, .35, 380), 2), 0, .9)
    at = 6 * TICK
    put(out, tear(.42), at, .8)
    put(out, bubbles(.4, 9, 190, 560, .06, .6), at + .04, .3)
    put(out, hard(struck(66, .4, 440), 2.2), at, .9)
    put(out, pluck_string(hz('Eb3'), 1.1, .85, .988), at + .3, .7)
    put(out, S.gliding(hz('A4'), hz('Eb4'), 1.0, .5, .1, vibrato=.3, attack=.02, release=.6, press=1.0), at + .02)
    put(out, drop(300, .6), at + .78, .6)
    put(out, thud(58, 300, .3), at + .86, .35)                                                             # the next one is smaller
    return room(out, .9, .28, 2700)


def hearts_mended():
    """Morning, and nothing in your hand. Needle, thread, and it beats as it did."""
    out = silence(4.2)
    for i in range(3):
        put(out, stitch(.2, 1300, 4800, 60, 160), .26 * i, .3)
        put(out, pluck_string(hz(('A4', 'D5', 'F#5')[i]), .9, .35), .26 * i + .16, .42)
    for at, loud in ((.85, .8), (1.65, .65), (2.45, .5)):
        heart(out, at, loud * .8)
    for i, (note, loud) in enumerate((('D3', .5), ('A3', .5), ('D4', .5), ('F#4', .45), ('A4', .4))):
        put(out, violin(hz(note), 2.9 - .1 * i, loud, attack=.45, release=1.5, press=.5), .8 + .07 * i)
    beads(out, ('D6', 'A5', 'F#6', 'D6'), .95, .3, .15, 1.5, 3.4)
    put(out, breath(1.6, 260, 2000, .4), 1.4, .16)
    return room(out, 1.6, .42, 3600)


def dreamless():
    """You shut your eyes. The three beads of a lullaby, and the last of them will not be that note. It has its eye open."""
    out = silence(2.8)
    for i, note in enumerate(('A5', 'F5')):
        put(out, bead(hz(note), 1.2, 3.8), .3 * i, .42)
        put(out, pluck_string(hz(octave(note, -1)), 1.0, .3), .3 * i, .4)
    put(out, silver(((0, 'D5'), (.2, 'D5'), (.9, 'Eb5')), 1.2, .02, .6), .6, .5)
    put(out, pluck_string(hz('D4'), .5, .3, .98), .6, .4)
    put(out, lid(.4), 1.0, .6)
    put(out, wood(400, .14), 1.4, .55)
    put(out, bowed(slope(1.1, (0, 'Eb3'), (1.1, 'D3')), line(1.1, (0, 0), (.1, 1), (1.1, 0)), .2, .9, 8), 1.4, .7)
    return room(out, 1.2, .36, 3000)


def blind():
    """The light goes out from the edges in, and what is left is what the threads say."""
    seconds = 1.0
    t = axis(seconds) / seconds
    high = silver(((0, 'A5'), (seconds, 'A4')), seconds, .02, .2) + .8 * violin(hz('D5'), seconds, 1.0, attack=.02, release=.3) + .4 * noise(seconds, 900, 7000)
    dark = np.zeros(len(t))
    for i in range(7):                                                                                     # a lid that comes down over all of it
        dark += band(high, 60, 7000 * .5 ** i) * np.clip(1 - np.abs(t * 6 - i), 0, 1)
    out = put(silence(3.2), dark * np.clip((1 - t) / .3, 0, 1), 0, 1.0)
    put(out, hard(struck(46, 1.2, 320), 2.6), .5, .9)
    put(out, bell(hz('D3'), 1.4, 1.6), .5, .3)
    for i, mouth in enumerate((GATHERER, JUDGE, WEAVER, GATHERER, JUDGE)):                                          # whispers, none of them a word
        long = chance(.2, .34)
        air = through(noise(long, 700, 7500), *((c * 1.25, w, g) for c, w, g in zip(mouth, (130, 200, 500), (.5, 1, .9))), floor=.03)
        put(out, air * arch(long, .8, .3) * (.6 + .4 * np.sin(TAU * 13 * axis(long)) ** 2), .95 + .26 * i, .62 - .03 * i)
    put(out, bowed(np.full(int(SR * 1.8), hz('D3')), arch(1.8, 1.2, .3), .2, .6, 6), .8, .5)
    return room(out, 1.3, .4, 2600)


def eyeless():
    """A band of linen, once round the head, and knotted."""
    out = put(silence(1.7), cloth(.6, 1.6, 240, 2600), 0, .8)
    put(out, stitch(.22, 700, 3000, 90, 220), .42, .45)
    put(out, knotted('D3', .2), .6, .7)
    put(out, band(silver('D5', 1.0, .05, .8) + .6 * silver('A4', 1.0, .05, .8), 60, 900), .1, .5)
    put(out, sung('D4', .9, WEAVER, .5, .4), .45, .3)
    return room(out, .9, .32, 2000)


def hunter_comes():
    """Somebody has your name on a thread and is winding it in: five steps, nearer each time, and a string that knows."""
    out = silence(4.2)
    for i, (at, loud) in enumerate(((0, .4), (11, .52), (21, .66), (30, .82), (38, 1.0))):
        put(out, hard(struck(58 + i, .5, 340 + 90 * i), 2.3), at * TICK, loud)
        put(out, wood(260 + 12 * i, .14), at * TICK, .5 * loud)
        put(out, stitch(.18, 700, 3600, 70, 170), at * TICK + .07, .3 * loud)
    seconds = 2.35
    grow = line(seconds, (0, 0), (1.9, 1), (2.3, 1), (seconds, 0))
    put(out, bowed(slope(seconds, (0, 'D2'), (seconds, 'D2')), grow, .1, 1.5), 0, .7)
    put(out, bowed(slope(seconds, (0, 'D3'), (1.0, 'D3'), (seconds, 'Eb3')), grow, .1, 1.4, line(seconds, (0, 6), (seconds, 14))), 0, .7)
    put(out, whirl(seconds, (0, 1.5), (seconds, 9)) * grow, 0, .5)
    at = 2.4
    put(out, LAW.horn_blast((('D3', 1.0), ('A3', .6), ('Eb4', .25)), 1.3, attack=.12, release=.8, fall=.6), at, .55)
    put(out, pluck_string(hz('Eb4'), .9, .95, .986), at, .5)
    put(out, bell(hz('D3'), 1.5, 1.5), at, .4)
    return room(out, 1.7, .42, 2700)


def hunter_leaves():
    """It lets the thread run: the string that knew slackens, its steps go away from you, and at tick 20 the dark is drawn shut behind it."""
    out = silence(2.7)
    long = 1.2
    put(out, slackened(bowed(slope(long, (0, 'Eb3'), (long, 'D3')), line(long, (0, 1), (.35, .8), (long, 0)), .1, 1.3, line(long, (0, 14), (long, 5))), 5), 0, .6)
    put(out, pluck_string(hz('Eb4'), .5, .9, .98), 0, .4)
    put(out, whirl(1.2, (0, 10), (1.2, 1.5)) * line(1.2, (0, 1), (1.2, 0)), 0, .45)
    for i, (at, loud) in enumerate(((3, .8), (10, .5), (16, .3))):
        put(out, hard(struck(64 - 3 * i, .5, 480 - 110 * i), 2.2), at * TICK, loud)
        put(out, wood(270 - 14 * i, .14), at * TICK, .5 * loud)
    put(out, stitch(.5, 500, 3000, 160, 60), 20 * TICK - .46, .5)
    put(out, thud(70, 380, .5), 20 * TICK, .7)
    put(out, bell(hz('D3'), 1.6, 1.5), 20 * TICK, .3)
    return room(out, 1.4, .4, 2400)


# ------------------------------------------------------------------ the files

def several(make, count):
    return tuple((lambda i=i: make(i)) for i in range(count))


# The chance in a sound is seeded by its name: it stays the same wherever it stands in this list.
SOUNDS = {
    'unsealed': (unsealed,), 'sealing': (sealing,), 'sealing_broken': (sealing_broken,), 'sealed': (sealed,), 'picked': several(picked, 3), 'fails': several(fails, 2),
    'thread_gathered': several(thread_gathered, 3), 'threads_spent': (threads_spent,), 'prying': (prying,), 'sensation': (sensation,),
    'premonition': (premonition,), 'read_ahead': (read_ahead,), 'fated_meeting': (fated_meeting,),
    'weaving': (weaving,), 'weave_laid': several(weave_laid, 3), 'weave_true': (weave_true,), 'weave_true_good': (weave_true_good,),
    'sky_warning': (sky_warning,), 'sky_falls': (sky_falls,), 'catches_fire': (catches_fire,), 'lightning_fate': (lightning_fate,),
    'web': (web,), 'web_shares': several(web_shares, 3), 'tangled': (tangled,), 'tangle_tells': several(tangle_tells, 2),
    'tangled_to_death': (tangled_to_death,), 'tangled_death': (tangled_death,), 'tangle_ends': (tangle_ends,), 'scarred': (scarred,), 'scar_struck': several(scar_struck, 2),
    'ladies_stand': (ladies_stand,), 'ladies_leave': (ladies_leave,), 'gatherer_leads': (gatherer_leads,), 'weaver_leads': (weaver_leads,), 'judge_leads': (judge_leads,),
    'lady_works': several(lady_works, 3), 'round_turns': (round_turns,),
    'river_begins': (river_begins,), 'river_flows': (river_flows,), 'river_takes': several(river_takes, 3), 'river_heals': several(river_heals, 2), 'river_ends': (river_ends,),
    'blow_sews': several(blow_sews, 3),
    'edict_opens': (edict_opens,), 'edict_spoken': (edict_spoken,), 'edict_everyone': (edict_everyone,), 'edict_struck': several(edict_struck, 3),
    'edict_punishes': (edict_punishes,), 'edict_ends': (edict_ends,), 'edict_binds': (edict_binds,),
    'false_death': (false_death,), 'false_death_ends': (false_death_ends,), 'prepared_death': (prepared_death,),
    'fork_marked': (fork_marked,), 'fork_taken': (fork_taken,), 'fork_fades': (fork_fades,), 'anchor_set': (anchor_set,),
    'eternal_life': (eternal_life,), 'eternal_return': (eternal_return,),
    'symphony_rises': (symphony_rises,), 'symphony_plays': (symphony_plays,), 'symphony_broken': (symphony_broken,),
    'grand_begins': (grand_begins,), 'grand_movement_1': (grand_movement_1,), 'grand_movement_2': (grand_movement_2,), 'grand_movement_3': (grand_movement_3,),
    'grand_crescendo': (grand_crescendo,), 'grand_ends': (grand_ends,),
    'word_of_fate': (word_of_fate,), 'silenced': (silenced,), 'silence_ends': (silence_ends,), 'fates_swapped': (fates_swapped,),
    'three_fates': (three_fates,), 'new_fate': (new_fate,), 'new_fate_ends': (new_fate_ends,),
    'blade_of_fate': (blade_of_fate,), 'blessing_cut': several(blessing_cut, 3), 'no_healing': (no_healing,), 'blade_drawn': (blade_drawn,),
    'blade_swing': several(blade_swing, 3), 'blade_away': (blade_away,), 'judged': (judged,), 'judged_end': (judged_end,),
    'last_edict_named': (last_edict_named,), 'last_edict_dies': (last_edict_dies,), 'last_edict_sleeps': (last_edict_sleeps,), 'last_edict_leaves': (last_edict_leaves,),
    'last_edict_serves': (last_edict_serves,), 'last_edict_forgiven': (last_edict_forgiven,), 'last_edict_undone': (last_edict_undone,),
    'debt_grows': several(debt_grows, 2), 'debt_paid': (debt_paid,), 'debt_calls': (debt_calls,), 'debt_tick': several(debt_tick, 2), 'debt_collected': (debt_collected,),
    'backlash': several(backlash, 3), 'heart_torn': (heart_torn,), 'hearts_mended': (hearts_mended,), 'dreamless': (dreamless,), 'blind': (blind,), 'eyeless': (eyeless,),
    'hunter_comes': (hunter_comes,), 'hunter_leaves': (hunter_leaves,),
}

SUBTITLES = {
    'unsealed': 'A wooden eye opens', 'sealing': 'Threads are wound on again', 'sealing_broken': 'Threads slide off a spindle', 'sealed': 'A wooden eye shuts',
    'picked': 'A thread runs round a spindle', 'fails': 'A slack thread flaps',
    'thread_gathered': 'A thread is drawn onto a spindle', 'threads_spent': 'Threads run off a spindle', 'prying': 'Every thread near begins to sing',
    'sensation': 'A thread shivers', 'premonition': 'A thread is drawn taut', 'read_ahead': 'A blow misses, as it was read', 'fated_meeting': 'A long thread is pulled in',
    'weaving': 'A fate is woven', 'weave_laid': 'A stitch is sewn', 'weave_true': 'A woven fate comes true', 'weave_true_good': 'A kind fate comes true',
    'sky_warning': 'Something high above comes loose', 'sky_falls': 'A piece of the sky lands', 'catches_fire': 'A thread catches fire', 'lightning_fate': 'Lightning runs down a thread',
    'web': 'A web is pulled shut', 'web_shares': 'Pain runs along threads', 'tangled': 'Two threads are tangled', 'tangle_tells': 'A knot jerks',
    'tangled_to_death': 'A death is tied to someone', 'tangled_death': 'A death comes along a thread', 'tangle_ends': 'A knot comes undone',
    'scarred': 'An old wound opens', 'scar_struck': 'An old wound is struck',
    'ladies_stand': 'Three women stand behind someone', 'ladies_leave': 'Three voices fade', 'gatherer_leads': 'The Gatherer steps forward',
    'weaver_leads': 'The Weaver steps forward', 'judge_leads': 'The Judge steps forward', 'lady_works': 'A spindle turns once', 'round_turns': 'A wheel of fate has turned',
    'river_begins': 'A river rises out of the ground', 'river_flows': 'Dark water runs by', 'river_takes': 'The river takes a thread', 'river_heals': 'Drops of kind water',
    'river_ends': 'A river runs dry', 'blow_sews': 'A needle flashes',
    'edict_opens': 'A roll of linen is opened', 'edict_spoken': 'An Edict is spoken', 'edict_everyone': 'An Edict is spoken over everyone', 'edict_struck': 'The law strikes',
    'edict_punishes': 'The Judge\'s blade comes down', 'edict_ends': 'An Edict falls silent', 'edict_binds': 'The law binds its writer',
    'false_death': 'Someone drops dead', 'false_death_ends': 'The dead one breathes', 'prepared_death': 'The wrong one dies',
    'fork_marked': 'A tuning fork is struck', 'fork_taken': 'Time runs back into one tone', 'fork_fades': 'A tuning fork is stilled', 'anchor_set': 'A thread is anchored',
    'eternal_life': 'A river closes over someone', 'eternal_return': 'Someone steps out of a river',
    'symphony_rises': 'Strings rise and rise', 'symphony_plays': 'A fate is played back', 'symphony_broken': 'The music slips and breaks',
    'grand_begins': 'Three taps, and strings wake', 'grand_movement_1': 'A symphony: the thread is found', 'grand_movement_2': 'A symphony: the thread is woven',
    'grand_movement_3': 'A symphony: the thread is stretched', 'grand_crescendo': 'A symphony comes to rest', 'grand_ends': 'The last strings fade',
    'word_of_fate': 'Someone is told how it ends', 'silenced': 'A mouth is sewn shut', 'silence_ends': 'A voice comes back', 'fates_swapped': 'Two fates change places',
    'three_fates': 'Three futures open', 'new_fate': 'One future is taken', 'new_fate_ends': 'A life is wound up',
    'blade_of_fate': 'A blade cuts through fate', 'blessing_cut': 'A blessing is cut off', 'no_healing': 'A wound will not close', 'blade_drawn': 'A blade is handed over',
    'blade_swing': 'A thin blade swings', 'blade_away': 'A blade rings and is gone', 'judged': 'A judgement falls', 'judged_end': 'A last judgement falls',
    'last_edict_named': 'An end is named', 'last_edict_dies': 'A thread of life is cut', 'last_edict_sleeps': 'Three women sing a lullaby', 'last_edict_leaves': 'A door shuts behind someone',
    'last_edict_serves': 'Someone kneels', 'last_edict_forgiven': 'Someone is forgiven', 'last_edict_undone': 'A long thread is let go',
    'debt_grows': 'A debt grows', 'debt_paid': 'A debt is paid down', 'debt_calls': 'Fate knocks three times', 'debt_tick': 'A knuckle on wood', 'debt_collected': 'Fate collects',
    'backlash': 'Threads lash back', 'heart_torn': 'A heart tears', 'hearts_mended': 'A heart is mended', 'dreamless': 'Something will not let you sleep',
    'blind': 'The light goes out', 'eyeless': 'Linen is tied over eyes', 'hunter_comes': 'A hunter follows a thread', 'hunter_leaves': 'A hunter lets go of a thread',
}

QUIET = {'sealing': 4, 'sealing_broken': 1, 'sealed': 1, 'picked': 9, 'fails': 6, 'thread_gathered': 6, 'threads_spent': 5, 'prying': 2, 'sensation': 1, 'premonition': 3,
         'read_ahead': 3, 'weave_laid': 7, 'weave_true': 1, 'weave_true_good': 2, 'sky_warning': 3, 'catches_fire': 3, 'web_shares': 5, 'tangled': 1, 'tangle_tells': 3,
         'tangle_ends': 7, 'scar_struck': 2, 'ladies_stand': 2, 'ladies_leave': 4, 'lady_works': 9, 'river_begins': 2, 'river_flows': 9, 'river_takes': 8, 'river_heals': 9,
         'river_ends': 4, 'blow_sews': 9, 'edict_opens': 5, 'edict_struck': 1, 'edict_ends': 4, 'false_death_ends': 2, 'fork_marked': 2, 'fork_fades': 5, 'anchor_set': 2,
         'symphony_rises': 1, 'symphony_broken': 1, 'grand_begins': 4, 'grand_movement_1': 3, 'grand_movement_2': 1.5, 'grand_ends': 5, 'silenced': 3, 'silence_ends': 4,
         'fates_swapped': 1, 'three_fates': 2, 'new_fate_ends': 3, 'blessing_cut': 4, 'no_healing': 4, 'blade_swing': 6, 'blade_away': 6, 'judged': 1, 'last_edict_sleeps': 2,
         'last_edict_undone': 2, 'debt_grows': 8, 'debt_paid': 5, 'debt_tick': 4, 'backlash': 3, 'heart_torn': 1, 'hearts_mended': 3, 'dreamless': 3, 'blind': 2,
         'eyeless': 4, 'hunter_leaves': 3}                                                                       # dB below the middle of the mod's sounds
LOUD = {'edict_punishes': 1, 'grand_crescendo': 1.5, 'blade_of_fate': 1.5, 'judged_end': 1, 'last_edict_named': 1, 'last_edict_dies': 2, 'debt_calls': 1, 'debt_collected': 1.5,
        'edict_everyone': 1}                                                                 # dB above it
PRESSED = {'unsealed': .12, 'sky_falls': .3, 'edict_punishes': .25, 'judged_end': .25, 'last_edict_dies': .2, 'last_edict_named': .15, 'blade_of_fate': .2, 'debt_collected': .15,
           'debt_calls': .2, 'false_death': .25, 'heart_torn': .3, 'tangled_death': .2, 'lightning_fate': .25, 'fork_taken': .15, 'prepared_death': .2,
           'web_shares': .2, 'blade_swing': .2, 'edict_struck': .3, 'judged': .2, 'last_edict_leaves': .15, 'hunter_comes': .15}                          # how much the quiet parts are lifted
MUSIC = ('grand_', 'symphony_', 'river_flows')                                                 # kept at a higher quality than the rest
LOOPS = {'river_flows'}                                                                    # no fades, no trimming: the end meets the start


def finished(name, sound):
    quieter = QUIET.get(name, 0) - LOUD.get(name, 0)
    if name in PRESSED:
        sound = pressed(sound, PRESSED[name])
    if name in LOOPS:
        sound = (sound - np.mean(sound)) * S.LOUDNESS * 10 ** (-quieter / 20) / S.loudness(sound)
        return sound * min(1, S.PEAK / np.max(np.abs(sound)))
    level = np.sqrt(np.convolve(sound ** 2, np.ones(882) / 882, 'same'))
    last = np.nonzero(level > .008 * np.max(level))[0][-1] + 1                                 # what the hall still says after that nobody hears, but it is kept
    sound = sound[:last].copy()
    n = min(last // 3, int(SR * .25))
    sound[-n:] *= .5 + .5 * np.cos(np.linspace(0, math.pi, n))
    return S.finish(sound, quieter)


def main(assets, only=None):
    folder = os.path.join(assets, 'sounds/fate_spindle')
    os.makedirs(folder, exist_ok=True)
    events, lang = {}, {}
    for name, makers in SOUNDS.items():
        files = []
        for i, make in enumerate(makers):
            file = name if len(makers) == 1 else f'{name}_{i + 1}'
            files.append({'name': f'circle_of_inevitability:fate_spindle/{file}'})
            if only and name not in only:
                continue
            S.RNG = np.random.default_rng(zlib.crc32(file.encode()))                                  # the same every time it is made
            samples = finished(name, make())
            subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 's16le', '-ar', str(SR), '-ac', '1', '-i', 'pipe:0', '-c:a', 'libvorbis',
                            '-q:a', '4' if name.startswith(MUSIC) else '3', '-map_metadata', '-1', '-fflags', '+bitexact', os.path.join(folder, file + '.ogg')],
                           input=np.asarray(samples * 32767, dtype='<i2').tobytes(), check=True)
            S.told(file, samples)
        key = f'subtitles.circle_of_inevitability.fate_spindle.{name}'
        events['fate_spindle.' + name] = {'subtitle': key, 'sounds': files}
        lang[key] = SUBTITLES[name]
    # read and written back at once: others write these two files too
    for path, new, near, ascii_, end in ((os.path.join(assets, 'sounds.json'), events, 'last_hourglass.', True, ''),
                                         (os.path.join(assets, 'lang/en_us.json'), lang, 'subtitles.circle_of_inevitability.last_hourglass.', False, '\n')):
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
