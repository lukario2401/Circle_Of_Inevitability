"""Synthesizes the sounds of the Door pathway and writes their events into sounds.json and their subtitles into the language file.

    python3 tools/model_gen/door_pathway/sounds.py src/main/resources/assets/circle_of_inevitability [--only slam,flash] [--sheet out.png] [--list docs/pathways/door_pathway/EFFECTS.md]

Nothing is copied from anywhere: every sound is put together from the building blocks of the older Door Pathway (../key_of_stars/sounds.py: starlight,
star_chord, ghost_door, lock_spring, fold, gust ...; some of its finished sounds are used here again, made fuller) and those below.
A new sound: a function, its line in SOUNDS, and its name in sounds/ModSounds.java (DOOR_PATHWAY). mono 44.1 kHz in sounds/door_pathway/.
--list writes the table of all sounds into that page. --sheet draws the wave and the spectrogram of each, with its length, its start and its loudness. Chance is seeded by the name.
Needs numpy, scipy and ffmpeg (with libvorbis).
"""
import importlib.util
import json
import os
import sys
import zlib

import numpy as np

HERE = os.path.dirname(os.path.abspath(__file__))
_spec = importlib.util.spec_from_file_location('stars_sounds', os.path.join(HERE, '..', 'key_of_stars', 'sounds.py'))
old = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(old)
kit, scholar = old.kit, old.scholar

SR = kit.SR
FOLDER = 'door_pathway'
n_of, env, silence, noise, place, decay, fade = old.n_of, old.env, kit.silence, kit.noise, kit.place, kit.decay, kit.fade
lowpass, highpass, bandpass, sweep, tone, glide = kit.lowpass, kit.highpass, kit.bandpass, kit.sweep, kit.tone, kit.glide
bell, choir, room, thump, sparkle, drone, clank, creak = kit.bell, kit.choir, kit.room, kit.thump, kit.sparkle, kit.drone, kit.clank, kit.creak
harp, bubbles, glass_shards, heartbeat = kit.harp, kit.bubbles, kit.glass_shards, kit.heartbeat
whoosh, tick, rustle, scratch, shimmer, crackle, chime, music_box, reverse = (scholar.whoosh, scholar.tick, scholar.rustle, scholar.scratch,
                                                                             scholar.shimmer, scholar.crackle, scholar.chime, scholar.music_box, scholar.reverse)
whispers = scholar.whispers
starlight, star_chord, ghost_door, lock_spring, fold, clockwork, bang, gust, frost = (old.starlight, old.star_chord, old.ghost_door, old.lock_spring, old.fold,
                                                                                      old.clockwork, old.bang, old.gust, old.frost)


def rnd():
    return kit.RNG


def mixed(seconds, *parts):
    """mixed(1.2, (sound, at, gain), ...)."""
    out = silence(seconds)
    for sound, at, gain in parts:
        place(out, sound * gain, at)
    return out


def level(x):
    """The same loudness for every part, so that gains mean something."""
    return x / (np.max(np.abs(x)) + 1e-9)


# ------------------------------------------------------------------ building blocks

def wood(freq=150, seconds=.3, hard=1.0):
    """A blow on a thick board: three short, dull tones and a knock."""
    out = sum(a * tone(freq * k, seconds) * decay(n_of(seconds), d) for k, a, d in ((1, 1, .06), (2.3, .55, .035), (3.9, .3, .02)))
    return place(out, bandpass(noise(.02), 500, 4200) * decay(n_of(.02), .006) * .5 * hard, 0)


def hinge(seconds=.5, lo=28, hi=60, dark=900):
    """An old hinge: the creak of a heavy leaf."""
    return level(lowpass(creak(seconds, lo, hi), dark * 3) * env(seconds, .04, seconds * .4, .9))


def bolt_slides(seconds=.22, freq=900):
    """A bolt that slides home: iron on iron, a stop."""
    out = level(bandpass(noise(seconds), 1200, 5200) * np.linspace(.3, 1, n_of(seconds)) ** 2) * .5
    return mixed(seconds + .35, (out, 0, 1), (level(clank(freq)), seconds, .8), (wood(180, .2), seconds, .7))


def slammed(low=48, seconds=1.6, size=1.0):
    """A great leaf shut with all its weight: the slap of the wood, the boom, the frame that rattles after it."""
    out = silence(seconds)
    place(out, highpass(noise(.012), 900) * 2.6, 0)
    place(out, level(bandpass(noise(.12), 180, 2600) * decay(n_of(.12), .028)) * 1.5, 0)
    for f, a in ((92, 1.0), (141, .7), (233, .45), (377, .25)):
        place(out, wood(f, .5) * a, .001)
    place(out, thump(low, .9, .5, .26 * size) * 2.0, 0)
    place(out, level(lowpass(noise(.8), 170, 2) * decay(n_of(.8), .22)) * .9 * size, 0)
    for i in range(7):
        place(out, wood(rnd().uniform(150, 420), .14) * rnd().uniform(.08, .26), .11 + i * .06 + rnd().uniform(0, .02))
    place(out, level(clank(520)) * .22, .14)
    return out


def body(seconds=.5, lo=220, hi=2400):
    """What makes a blow loud on a small speaker: a dense, short roar in the middle of what one hears."""
    x = bandpass(noise(seconds + .3), lo, hi) * decay(n_of(seconds + .3), seconds * .36)
    return level(np.tanh(level(x) * 3))


def glass_note(freq=1318.5, seconds=2.2):
    """A finger's stroke on the rim of a glass: nearly one pure tone that swells a little and hangs in the air."""
    n = n_of(seconds)
    a = (1 - np.exp(-np.arange(n) / (.012 * SR))) * decay(n, seconds * .32)
    beat = 1 + .1 * np.sin(2 * np.pi * 4.6 * np.arange(n) / SR)
    return (tone(freq, seconds) + .32 * tone(freq * 2.003, seconds) * decay(n, .4) + .14 * tone(freq * 3.98, seconds) * decay(n, .14)) * a * beat \
        + mixed(seconds, (level(tick(freq * 2.6)), 0, .12))


def leaf_turns(seconds=.62, thick=1.0):
    """A page: the scrape of the finger under it, the air, the soft fall on the other side."""
    n = n_of(seconds)
    t = np.linspace(0, 1, n)
    body = bandpass(noise(seconds), 700, 8200) * (.25 + np.abs(lowpass(noise(seconds), 45)) * 9) * np.sin(np.pi * np.minimum(1, t / .84)) ** 1.6
    return mixed(seconds + .15, (level(body), 0, 1), (level(bandpass(noise(.07), 350, 3000) * decay(n_of(.07), .018)), seconds * .74, .75 * thick))


def snap_of_space(size=1.0):
    """The air rushes to its place again: a dry crack with nothing round it."""
    out = silence(.4)
    place(out, highpass(noise(.006), 1800) * 2.4, 0)
    place(out, body(.07, 400, 5200) * 1.1, .001)
    place(out, thump(110, .12, .4, .035) * 1.1 * size, .001)
    return out


def held_breath(seconds=.9):
    """Somebody draws in air and does not let it go."""
    n = n_of(seconds)
    t = np.linspace(0, 1, n)
    x = sweep(noise(seconds), lambda p: 700 + 1900 * p ** 1.4, .55) * t ** 1.5 * np.where(t > .9, np.linspace(1, 0, n) * 10, 1).clip(0, 1)
    x += sweep(noise(seconds), lambda p: 2600 + 2200 * p, .35) * t ** 2 * .35 * np.where(t > .88, 0, 1)
    return level(x)


def chord_apart(root=392.0, seconds=2.0):
    """A chord of four bells: each of its tones slides off somewhere else until it is no chord."""
    out = silence(seconds)
    n = n_of(seconds)
    slide = np.linspace(0, 1, n) ** 1.7
    for f, d, a in ((1, -.09, 1), (1.26, .07, .9), (1.5, -.16, .8), (2.02, .12, .6)):
        for k, g in ((1, 1), (2.01, .4), (3.02, .16)):
            out += tone(root * f * k * (1 + d * slide), seconds) * decay(n, .75 / k) * a * g
    out[:n_of(.004)] *= np.linspace(0, 1, n_of(.004))
    return level(out)


def lock_falls(freq=620):
    """A heavy padlock falls shut: the bow into the body, two clicks close together, iron that rings briefly."""
    out = mixed(1.0, (level(tick(2100)), 0, .9), (level(clank(freq)), .012, .9), (wood(210, .2), .012, .8), (level(tick(1500)), .055, .8), (level(clank(freq * 1.5)), .06, .4))
    return place(out, thump(78, .25, .6, .06) * .8, .012)


def hum(freq=55, seconds=2.0, beat=.6):
    """A deep tone that breathes, with overtones a small speaker can carry."""
    n = n_of(seconds)
    t = np.arange(n) / SR
    return sum(a * tone(freq * k * (1 + .002 * i), seconds) for i, (k, a) in enumerate(((1, 1), (2, .7), (3, .5), (4.02, .3), (6, .16)))) * (1 + .3 * np.sin(2 * np.pi * beat * t))


def swell(x, up=.5, down=.4):
    """Brings a sound up and lets it go: 'up' and 'down' in shares of its length."""
    t = np.linspace(0, 1, len(x))
    return x * np.clip(t / max(up, 1e-3), 0, 1) ** 1.3 * np.clip((1 - t) / max(down, 1e-3), 0, 1)


def grains(maker, count, start, end, gain=(.3, 1), curve=1.0):
    """Many small sounds strewn between start and end."""
    out = silence(end + 1.2)
    for i in range(count):
        place(out, maker() * rnd().uniform(*gain), start + (end - start) * ((i + rnd().uniform(0, .8)) / count) ** curve)
    return out


def applause(seconds=1.6, hands=170):
    clap = lambda: level(bandpass(noise(.03), rnd().uniform(700, 1200), rnd().uniform(2600, 5200)) * decay(n_of(.03), .007))
    out = grains(clap, hands, 0, seconds, (.15, .8))[:n_of(seconds + .4)]
    return out * np.interp(np.arange(len(out)) / SR, (0, .25, seconds * .6, seconds + .4), (.2, 1, .8, 0))


# ------------------------------------------------------------------ the seven authorities: one each, played whenever one of their locks opens

def a_door():
    """A key that turns: two wards, the bolt drawn back, a bright rest."""
    return room(mixed(.9, (level(tick(2300)), 0, .5), (level(tick(1800)), .09, .7), (level(clockwork(.12, 3, 2100)), .1, .5), (bolt_slides(.09, 760), .2, .9), (chime(1174.7, .7, .6), .3, .3)), .7, .22, 5200)


def a_position():
    """One clear note on glass."""
    return room(glass_note(1318.5, 1.7), 1.2, .28, 7000)


def a_replication():
    """A page that turns."""
    return room(leaf_turns(.55), .5, .14, 6000)


def a_space():
    """Silence, then a snap: a fifth of a second of the air being drawn thin, and the crack."""
    return mixed(.75, (swell(level(sweep(noise(.2), lambda p: 3600 * .2 ** p, .5)), .9, .05), 0, .16), (snap_of_space(), .21, 1))


def a_concealment():
    """A breath held back."""
    return room(held_breath(.8), .5, .12, 3600)


def a_conceptualization():
    """A chord that falls apart."""
    return room(chord_apart(440, 1.6), 1.0, .25, 5200)


def a_seals():
    """A lock that falls shut."""
    return room(lock_falls(620), .8, .22, 4600)


# ------------------------------------------------------------------ key 1: Doors

def door_opens(v):
    return room(mixed(1.6, (hinge(.6, 34 + v * 6, 74, 1000), .03, .55), (level(tick(1700)), 0, .4), (whoosh(.8, 260, 1900, .55, .6), .15, .5), (starlight(1.2, 12), .3, .5), (star_chord(784, 1.2, (0, 7, 12), .2), .32, .8)), 1.1, .28, 5200)


def door_shuts():
    return room(mixed(1.0, (hinge(.28, 40, 66), 0, .3), (level(slammed(62, .9, .5)), .24, 1), (level(tick(1500)), .33, .5)), .9, .25, 3200)


def door_breaks():
    splinter = lambda: level(bandpass(noise(.05), 500, 5200) * decay(n_of(.05), rnd().uniform(.004, .014)))
    return room(mixed(1.5, (wood(110, .4), 0, 1.4), (grains(splinter, 26, 0, .5, (.2, 1), 1.4), 0, .8), (glass_shards(1.0, 16, .05, .25), 0, .25), (star_chord(523, 1, (12, 7, 3, 0), .2), .1, .6)), .9, .25, 4200)


def step_through():
    return room(mixed(1.0, (level(old.s_door_step()), 0, .8), (whoosh(.4, 500, 3400, .4, .5), 0, .5), (thump(74, .2, .6, .05), .3, .7)), .8, .25, 5200)


def keyhole(v):
    """A needle of starlight leaves the hand."""
    f = (2093, 2349.3, 1975.5)[v]
    return room(mixed(.7, (tone(glide(f * 2.2, f * .7, .16, .6), .16) * decay(n_of(.16), .05), 0, .8), (highpass(noise(.05), 2600) * decay(n_of(.05), .014), 0, .8), (chime(f, .5, .9), .01, .5), (whoosh(.22, 1600, 6800, .2, .4), 0, .5)), .5, .16, 8000)


def keyhole_hit(v):
    return room(mixed(.6, (level(tick(1500 + v * 260)), 0, .9), (level(clank(980 + v * 130)), .004, .5), (wood(240, .16), 0, .8), (glass_shards(.4, 6, 0, .05), 0, .35)), .4, .15, 6000)


def all_open():
    """The seventh lock: one key after another, then the whole chord."""
    out = silence(2.8)
    for i, semi in enumerate((0, 2, 4, 7, 9, 12, 14)):
        place(out, level(lock_spring(1500 + i * 150)) * .6, i * .075)
        place(out, chime(523.3 * 2 ** (semi / 12), 1.8, .8) * .3, .02 + i * .075)
    return room(mixed(2.8, (out, 0, 1), (thump(55, .6, .6, .2), .56, 1.4), (level(whoosh(1.0, 300, 4200, .3, .7)), .5, .6), (starlight(1.6, 30), .6, .9)), 1.8, .34, 6500)


def locks_shut():
    return room(mixed(1.0, *((level(lock_falls(540 + i * 60)), i * .055, .55) for i in range(5))), .7, .2, 4200)


def peephole():
    return room(mixed(.9, (level(bandpass(noise(.16), 900, 4200) * np.linspace(.2, 1, n_of(.16))), 0, .4), (level(tick(1400)), .16, .8), (glass_note(987.8, .8), .18, .3)), .6, .2, 5000)


def wooden_door():
    return room(mixed(1.1, (wood(120, .35), 0, 1.2), (hinge(.4, 30, 62), .08, .5), (wood(95, .4), .42, 1.4), (level(clank(520)), .46, .3), (level(lowpass(noise(.4), 700) * decay(n_of(.4), .1)), .42, .5)), .7, .2, 3000)


def ban():
    """Bridge or ban: a leaf swings across a road and is barred."""
    return room(mixed(1.5, (hinge(.4, 26, 50), 0, .5), (level(slammed(56, 1.0, .6)), .38, .9), (bolt_slides(.16, 520), .62, .9)), 1.0, .25, 3000)


def great_key():
    """The whole of all the locks in one key: it grows, hums and strikes."""
    return room(mixed(2.2, (swell(hum(110, 1.0, 3), .8, .1), 0, .3), (starlight(1.0, 24), 0, .8), (level(clank(392)), .98, 1), (bell(196, 1.4, 1.2), .98, .6), (level(slammed(50, 1.0, .7)), .98, .7)), 1.6, .32, 5200)


# ---- the Slam, the loudest sound of the Pathway

def slam_hinge():
    """What the enemy hears first: the hinge, for six tenths of a second, and then the frame stands still."""
    n = n_of(.6)
    long = level(creak(.6, 26, 66)) * np.linspace(.35, 1, n) ** 1.4
    long[-n_of(.012):] *= np.linspace(1, 0, n_of(.012))
    return mixed(.6, (lowpass(long, 2600), 0, 1), (level(lowpass(noise(.6), 220)) * np.linspace(0, .5, n), 0, .5), (level(tick(1300)), 0, .4))


def slam():
    """The Slam itself. It is meant to be played a fifth of a second after slam_hinge has ended: that silence belongs to it."""
    out = mixed(2.6, (level(slammed(42, 2.2, 1.3)), 0, 1.1), (body(.5, 180, 2600), 0, 1.1), (level(bang(1.2)), 0, .7), (level(slammed(60, 1.2, .8)), .012, .6), (level(clank(310)), .02, .4))
    return room(np.tanh(out * 1.8), 2.4, .26, 3000)


def slam_stays():
    """The Door of the Slam stays there: wood that settles."""
    return room(mixed(1.2, (hinge(.5, 20, 34), 0, .5), (wood(100, .3), .42, .7), (wood(140, .3), .62, .4)), .8, .22, 2600)


def thousand_hinges():
    """Open Everything: a thousand hinges at once, and light behind all of them."""
    creaks = grains(lambda: hinge(rnd().uniform(.35, 1.1), rnd().uniform(22, 50), rnd().uniform(60, 130), rnd().uniform(700, 1500)), 60, 0, 2.2, (.05, .3), .8)
    return room(mixed(4.8, (creaks, 0, 1), (swell(level(choir([196, 293.7, 392, 587.3], 4.0, 'ah', 2, .9, 1.8)), .3, .4), .5, .35), (swell(level(whoosh(3.0, 200, 2600, .5, .9)), .4, .4), .2, .5), (starlight(3.0, 70), .9, .8), (thump(45, .8, .6, .3), 0, .8)), 2.6, .36, 5200)


def one_lock():
    """Close Everything: every door swings, and then one single lock."""
    swings = grains(lambda: whoosh(rnd().uniform(.2, .5), 140, 1100, .7, .6), 26, 0, .7, (.1, .4), .7)
    big = mixed(2.6, (level(slammed(38, 2.2, 1.4)), 0, 1.1), (body(.4, 180, 1700), 0, .7), (level(lock_falls(240)), .02, 1), (level(lock_falls(330)), .1, .6), (bell(98, 2.4, 1.0), .02, .5))
    return room(mixed(4.2, (swings, 0, .5), (big, 1.05, 1.2)), 3.0, .36, 2600)


# ------------------------------------------------------------------ key 2: the tricks

def flash():
    return room(mixed(.9, (level(old.s_flash()), 0, .7), (body(.09, 900, 6500), 0, .9), (thump(160, .1, .4, .03), 0, .9), (tone(glide(7000, 5200, .6), .6) * decay(n_of(.6), .2), .02, .12)), .6, .18, 8000)


def loud_noise():
    out = mixed(1.8, (level(bang(1.4)), 0, 1.4), (bell(155, 1.6, 1.3), 0, .8), (level(clank(420)), 0, .8), (level(bandpass(noise(.3), 200, 3000) * decay(n_of(.3), .07)), 0, 1))
    return room(np.tanh(out * 1.5), 1.8, .32, 3600)


def curtain():
    rings = grains(lambda: level(clank(rnd().uniform(1100, 1900))), 12, 0, .4, (.05, .2), .7)
    return room(mixed(1.5, (rings, 0, .7), (level(old.s_black_screen()), .05, .9), (level(lowpass(noise(.8), 1100) * env(.8, .1, .5)), .12, .4), (thump(64, .3, .6, .08), .62, .9)), .8, .22, 2600)


def fog():
    cork = tone(glide(320, 760, .05), .05) * decay(n_of(.05), .02)
    return room(mixed(1.9, (level(cork), 0, 1), (swell(level(bandpass(noise(1.6), 900, 6200)), .1, .8), .05, .35), (swell(level(lowpass(noise(1.7), 480)), .3, .6), .08, .55)), .8, .22, 4200)


def gas():
    return room(mixed(1.8, (level(bubbles(1.5, 26, 170, 620, .07)), 0, .8), (swell(level(bandpass(noise(1.6), 400, 2100)), .2, .6), 0, .4), (swell(hum(82, 1.5, 3.4), .3, .5), 0, .12)), .7, .2, 2600)


def lungs_empty():
    n = n_of(1.0)
    pull = sweep(noise(1.0), lambda p: 2600 * .32 ** p, .5) * np.linspace(1, .1, n)
    return room(mixed(1.2, (level(pull), 0, .9), (level(kit.voice(150, .5, 'oh', 7, .03, .8)) * env(.5, .02, .3), .18, .3)), .4, .12, 3400)


def strings():
    out = silence(1.3)
    for i, f in enumerate((523.3, 659.3, 784, 987.8)):
        place(out, harp(f, .9) * .5, i * .045)
        place(out, bandpass(noise(.03), 1800, 6400) * decay(n_of(.03), .006) * .4, i * .045)
    return room(mixed(1.3, (out, 0, .8), (whoosh(.5, 300, 2200, .5, .6), .14, .5)), .7, .22, 6000)


def escape():
    return room(mixed(1.1, (level(lowpass(noise(.4), 1500) * decay(n_of(.4), .07)), 0, 1), (thump(120, .16, .4, .05), 0, .8), (level(rustle(.6, 12)), .04, .5), (whoosh(.5, 700, 4600, .35, .5), .03, .5), (star_chord(1318.5, .8, (12, 7, 4, 0), .16), .1, .7)), .6, .2, 6000)


def freezing():
    return room(mixed(1.3, (level(old.s_frost_ray()), 0, .9), (glass_shards(1.0, 18, .12, .25), 0, .3), (tone(glide(3400, 2100, .3, .5), .3) * decay(n_of(.3), .1), 0, .25)), .8, .24, 7600)


def frozen_solid():
    knock = lambda: level(bandpass(noise(.03), 1400, 7600) * decay(n_of(.03), .005))
    return room(mixed(1.2, (grains(knock, 30, 0, .7, (.2, .9), 1.6), 0, .7), (glass_note(1760, .9), .5, .25), (thump(140, .2, .5, .05), .62, .8), (level(frost(.8)), .1, .5)), .7, .22, 7000)


def shatter():
    return room(mixed(1.8, (highpass(noise(.012), 1400), 0, 1.8), (thump(90, .3, .5, .07), 0, 1.2), (glass_shards(1.5, 70, 0, .3), 0, .9), (glass_shards(1.6, 26, .3, .4), 0, .4), (level(crackle(.6, 50, 1600, 9000)), 0, .5)), 1.0, .24, 8000)


def slips():
    squeal = tone(glide(520, 1250, .22, .7) * (1 + .02 * np.sin(np.arange(n_of(.22)) * .02)), .22) * env(.22, .02, .1)
    return room(mixed(1.1, (level(lowpass(squeal, 2400)), 0, .3), (level(old.s_tumble()), 0, .6), (thump(74, .3, .5, .09), .42, 1.2), (level(lowpass(noise(.12), 900) * decay(n_of(.12), .03)), .42, .8)), .5, .16, 3400)


def ground_gives():
    rock = lambda: level(lowpass(noise(.2), rnd().uniform(300, 1100)) * decay(n_of(.2), rnd().uniform(.02, .06)))
    return room(mixed(2.4, (grains(rock, 34, 0, 1.4, (.2, 1), .8), 0, .8), (swell(level(lowpass(noise(2.0), 130)), .1, .7), 0, .9), (thump(40, .9, .5, .3), .1, 1.2)), 1.2, .25, 2200)


def wind():
    return room(mixed(1.9, (level(old.s_gale()), 0, .9), (swell(level(sweep(noise(1.6), lambda p: 500 + 900 * np.sin(p * np.pi) ** 2, .28)), .3, .5), .05, .35), (thump(70, .2, .6, .06), 0, .5)), .7, .2, 4200)


def shock():
    n = n_of(.7)
    buzz = np.sign(tone(96, .7)) * np.abs(lowpass(noise(.7), 60)) * 6
    arc = highpass(buzz * (1 + noise(.7) * .6), 700) * decay(n, .16)
    return room(mixed(1.0, (highpass(noise(.01), 1200), 0, 1.0), (body(.06, 900, 7000), 0, .6), (level(arc), 0, 1), (level(crackle(.6, 60, 1200, 8800)), .02, .7), (thump(130, .14, .4, .04), 0, .8)), .5, .16, 7000)


def snap():
    """Two fingers."""
    return room(mixed(.4, (level(bandpass(noise(.03), 1500, 5200) * decay(n_of(.03), .0045)), 0, 1), (tone(glide(1900, 1500, .04), .04) * decay(n_of(.04), .008), 0, .5)), .35, .18, 6000)


def ignites():
    n = n_of(1.3)
    roar = lowpass(noise(1.3), 900) * (.6 + 2.6 * np.abs(lowpass(noise(1.3), 14))) * decay(n, .4)
    return room(mixed(1.5, (level(sweep(noise(.35), lambda p: 260 + 2400 * p, .8) * np.linspace(0, 1, n_of(.35)) ** .5), 0, .5), (level(roar), .1, 1), (level(crackle(1.2, 34, 900, 5200)), .15, .4), (thump(66, .4, .5, .12), .1, .8)), .5, .16, 3600)


# ---- the Acts

def bill():
    """An Act begins: two small drums, a page unrolls."""
    drum = lambda f: tone(glide(f, f * .8, .12), .12) * decay(n_of(.12), .03) + bandpass(noise(.12), 900, 4200) * decay(n_of(.12), .02) * .4
    out = silence(1.3)
    for i in range(9):
        place(out, drum(210) * (.25 + .06 * i), i * .045)
    return room(mixed(1.5, (out, 0, .9), (leaf_turns(.4), .1, .5), (drum(190), .46, 1.4), (level(clank(2300)), .46, .4), (star_chord(784, .9, (0, 4, 7), .2), .46, .5)), .8, .25, 5200)


def fanfare():
    """Encore: a few hands, a bright end."""
    return room(mixed(2.1, (applause(1.6), 0, .8), (star_chord(1046.5, 1.4, (0, 4, 7, 12), .22), .1, .6)), .9, .28, 5200)


def curtain_call():
    return room(mixed(2.6, (level(old.s_black_screen()), 0, .9), (thump(46, .6, .6, .2), .1, .9), (swell(level(choir([110, 165], 1.6, 'oo', 2, .5, .8)), .4, .5), .3, .35), (applause(1.1, 70), 1.2, .3)), 1.6, .3, 2600)


def vanishes():
    return room(mixed(1.3, (level(rustle(.6, 14)), 0, .7), (level(lowpass(noise(.3), 900) * decay(n_of(.3), .06)), .4, .9), (fold(.4, True), .02, .5), (chime(2093, .6, .8), .46, .3)), .7, .22, 4600)


def firedamp():
    return room(mixed(2.2, (level(bang(1.4)), 0, 1), (level(slammed(40, 1.4, 1.2)), 0, .6), (level(lowpass(noise(1.6), 700) * decay(n_of(1.6), .34)), .02, 1), (level(crackle(1.4, 60, 500, 4200)), .1, .4)), 1.4, .25, 2600)


def fire_breath():
    n = n_of(1.7)
    out = lowpass(noise(1.7), 1500) * np.interp(np.arange(n) / SR, (0, .12, 1.0, 1.7), (0, 1, .8, 0)) * (.5 + 2.2 * np.abs(lowpass(noise(1.7), 22)))
    return room(mixed(1.8, (level(out), 0, 1), (whoosh(.7, 200, 2600, .3, .7), 0, .6), (level(crackle(1.5, 60, 900, 5200)), .1, .3)), .6, .16, 3600)


def grapeshot():
    stone = lambda: level(bandpass(noise(.03), 700, 4600) * decay(n_of(.03), rnd().uniform(.003, .008)))
    return room(mixed(1.4, (level(gust(.9, 300, 3000)), 0, .7), (grains(stone, 40, .02, .7, (.2, .9), .9), 0, .8), (thump(84, .2, .5, .05), 0, .8)), .5, .16, 4600)


# ------------------------------------------------------------------ key 3: Position

def ball():
    return room(mixed(2.2, (glass_note(659.3, 2.0), 0, .6), (glass_note(987.8, 1.6), .2, .35), (starlight(1.6, 22), .2, .7), (swell(hum(110, 1.8, .8), .4, .5), 0, .08)), 1.5, .33, 6500)


def ball_answers():
    return room(mixed(1.8, *((glass_note(f, 1.3), i * .09, .4) for i, f in enumerate((987.8, 1174.7, 1480, 1975.5))), (starlight(1.2, 26, 4500, 10000), .3, .7)), 1.3, .32, 7600)


def ball_silent():
    """The stars show nothing: the same note, but it goes flat and stops."""
    n = n_of(.9)
    return room(mixed(1.0, (tone(glide(659.3, 590, .9, 2), .9) * decay(n, .25), 0, .7), (level(lowpass(noise(.3), 500) * decay(n_of(.3), .06)), .5, .3)), .5, .16, 3000)


def interference():
    out = level(old.s_interference())
    return room(mixed(len(out) / SR + .2, (out, 0, .9), *((tone(glide(rnd().uniform(700, 2100), rnd().uniform(700, 2100), .12), .12) * env(.12, .01, .06), .1 + i * .13, .2) for i in range(6))), .6, .18, 5000)


def found_out():
    return room(mixed(1.0, (held_breath(.4), 0, .4), (glass_note(1975.5, .6), .4, .5), (level(tick(2600)), .4, .8), (thump(96, .2, .5, .06), .4, .8)), .6, .2, 6200)


def veil():
    return room(mixed(2.0, (level(rustle(.9, 10)), 0, .35), (swell(shimmer(1.5), .4, .5), 0, .8), (fold(.7, False), .1, .5), (glass_note(784, 1.4), .5, .3)), 1.3, .3, 6000)


def star_key():
    return room(mixed(1.5, (starlight(.8, 40, 3000, 9000), 0, .9), *((chime(f, .7, .9), .05 + i * .07, .28) for i, f in enumerate((1318.5, 1568, 1760, 2093, 2637))), (level(clank(1200)), .55, .4)), .9, .26, 7600)


def star_key_strikes():
    return room(mixed(1.1, (whoosh(.3, 900, 6000, .3, .5), 0, .7), (bolt_slides(.05, 900), .12, .7), (thump(80, .3, .5, .08), .16, 1), (glass_shards(.7, 14, .16, .1), 0, .4), (chime(1568, .7, .8), .17, .4)), .7, .22, 6500)


def exchange():
    return room(mixed(1.0, (tone(glide(420, 1700, .3, .7), .3) * env(.3, .02, .06), 0, .35), (tone(glide(1700, 420, .3, .7), .3) * env(.3, .02, .06), 0, .35), (whoosh(.35, 500, 3600, .8, .5), 0, .6), (snap_of_space(.7), .3, .9), (glass_note(1318.5, .6), .31, .25)), .6, .18, 6000)


def same_place():
    return room(mixed(1.6, (tone(glide(300, 1500, .4, 1.5), .4) * np.linspace(0, 1, n_of(.4)), 0, .4), (swell(level(sweep(noise(.4), lambda p: 500 + 5200 * p, .5)), .95, .03), 0, .5), (level(slammed(66, 1.0, .7)), .4, 1), (glass_shards(.8, 22, .4, .1), 0, .5), (highpass(noise(.02), 2000), .4, 1.4)), .9, .22, 5200)


def lost():
    out = silence(1.8)
    for i in range(14):
        place(out, level(tick(rnd().uniform(1900, 3100))) * .4, 1.1 * (i / 14) ** 1.3)
    n = n_of(1.6)
    return room(mixed(1.8, (out, 0, .7), (tone(740 * (1 + .09 * np.sin(np.arange(n) / SR * 2 * np.pi * 2.3)), 1.6) * decay(n, .5), 0, .35), (tone(1110 * (1 + .07 * np.sin(np.arange(n) / SR * 2 * np.pi * 1.7 + 1)), 1.6) * decay(n, .4), .1, .2)), 1.0, .28, 5200)


def time_ticks(back):
    out = silence(1.6)
    for i in range(8):
        place(out, level(tick(1700 if i % 2 else 2200)) * (.4 + .05 * i), i * .11)
    x = mixed(1.6, (out, 0, .7), (bell(523.3, 1.2, .8), .88, .5), (whoosh(.8, 300, 2400, .6, .6), .1, .4))
    return x if not back else reverse(x)


def where_was():
    x = time_ticks(True)
    return room(mixed(len(x) / SR + .3, (level(fade(x, .02, .01)), 0, .9), (snap_of_space(.5), len(x) / SR - .02, .5)), .8, .24, 4600)


def where_will_be():
    return room(mixed(1.8, (level(time_ticks(False)), 0, .9), (glass_note(1318.5, .8), .9, .35)), .9, .26, 5600)


def arrival_ticks():
    return room(mixed(.5, (glass_note(1046.5, .45), 0, .6), (level(tick(2300)), 0, .6)), .4, .16, 6000)


def mind():
    return room(mixed(2.0, (swell(level(choir([523.3, 784], 1.5, 'oo', 2, .2, .8)), .15, .6), 0, .5), (tone(glide(520, 1900, 1.0, 1.4), 1.0) * env(1.0, .1, .5), .1, .25), (starlight(1.2, 20), .3, .7), (heartbeat(.8, 60), 0, .8)), 1.2, .32, 5200)


def premonition():
    return room(mixed(.7, (glass_note(2637, .6), 0, .6), (glass_note(3136, .5), .06, .4)), .6, .2, 9000)


# ------------------------------------------------------------------ key 4: Replication

def book_opens():
    return room(mixed(.9, (wood(190, .15), 0, .5), (leaf_turns(.5), .05, .9), (leaf_turns(.35), .26, .5), (starlight(.6, 8), .2, .4)), .5, .16, 5600)


def pen():
    return room(mixed(1.1, (level(scratch(.95, 7)), 0, .8)), .3, .1, 7000)


def recorded():
    return room(mixed(1.0, (thump(92, .25, .5, .07), 0, 1.4), (wood(170, .2), 0, 1), (level(lowpass(noise(.05), 2400) * decay(n_of(.05), .012)), 0, .7), (leaf_turns(.35), .22, .4), (chime(1174.7, .6, .7), .05, .3)), .5, .16, 5200)


def record_fails():
    n = n_of(.7)
    rip = bandpass(noise(.7), 900, 7600) * (.2 + np.abs(lowpass(noise(.7), 90)) * 9) * np.interp(np.arange(n) / SR, (0, .05, .55, .7), (0, 1, .7, 0))
    return room(mixed(1.1, (level(rip), 0, 1), (thump(70, .3, .5, .1), .6, .6)), .4, .12, 6500)


def page_burns():
    return room(mixed(1.2, (level(sweep(noise(.3), lambda p: 400 + 2600 * p, .7) * np.linspace(0, 1, n_of(.3))), 0, .4), (level(crackle(1.0, 60, 1400, 7600)), .1, .7), (star_chord(1174.7, .9, (0, 7, 12), .18), .15, .6)), .5, .18, 6000)


def state():
    return room(mixed(1.5, (leaf_turns(.4), 0, .6), (swell(level(choir([293.7, 440, 587.3], 1.2, 'ee', 2, .15, .6)), .2, .5), .15, .45), (starlight(.9, 14), .2, .6), (heartbeat(.7, 66), .1, .7)), .9, .26, 5600)


def person():
    out = grains(lambda: leaf_turns(rnd().uniform(.1, .22)), 12, 0, .8, (.2, .7), 1.0)
    return room(mixed(1.8, (out, 0, .8), (thump(64, .35, .6, .1), .85, 1.1), (star_chord(392, 1.2, (0, 7, 12, 16), .2), .8, .8)), 1.0, .26, 5000)


def scene():
    out = grains(lambda: leaf_turns(rnd().uniform(.18, .4)), 22, 0, 1.7, (.2, .7), .9)
    return room(mixed(3.6, (out, 0, .7), (swell(level(choir([146.8, 220, 293.7, 440], 3.0, 'ah', 2, .8, 1.2)), .4, .4), .3, .5), (music_box((587.3, 440, 659.3, 587.3, 440, 293.7), .24), .4, .3)), 1.8, .34, 5000)


def twin():
    return room(mixed(1.3, (glass_note(784, 1.0), 0, .5), (glass_note(792, 1.0), .06, .5), (level(old.s_replication()), 0, .4), (whoosh(.4, 500, 3000, .4, .6), 0, .5)), .8, .24, 6000)


def crown():
    return room(mixed(2.4, *((chime(f, 1.6, .8), i * .11, .32) for i, f in enumerate((523.3, 587.3, 659.3, 784, 880, 1046.5, 1174.7))), (swell(level(choir([261.6, 392, 523.3], 1.9, 'ah', 2, .4, .9)), .3, .4), .3, .4)), 1.6, .32, 6000)


# ------------------------------------------------------------------ key 5: Space

def blink(v):
    return mixed(.8, (swell(level(sweep(noise(.12), lambda p: 5200 * .15 ** p, .5)), .9, .05), 0, .3), (snap_of_space(.8), .12, 1), (glass_note((1568, 1760, 1396.9)[v], .5), .125, .16))


def travelers_door():
    return room(mixed(2.2, (level(old.s_travelers_door()), 0, .7), (hinge(.7, 30, 64), 0, .4), (swell(hum(82.4, 1.8, 1.2), .3, .5), .1, .12)), 1.2, .28, 5000)


def coordinate():
    return room(mixed(1.2, (level(clank(1500)), 0, .6), (wood(150, .2), 0, .9), (glass_note(1174.7, 1.0), .02, .6), (starlight(.8, 12), .1, .5)), .9, .26, 6500)


def hand():
    return room(mixed(1.3, (swell(hum(73.4, 1.1, 5), .15, .5), 0, .3), (whoosh(.5, 120, 1300, .35, .7), 0, .8), (level(lowpass(noise(.12), 700) * decay(n_of(.12), .03)), .24, .9), (thump(66, .3, .6, .09), .24, 1)), .6, .2, 2600)


def hand_throws():
    return room(mixed(1.0, (whoosh(.5, 200, 3200, .3, .6), 0, 1), (thump(58, .4, .5, .11), .05, 1), (snap_of_space(.6), .06, .4)), .6, .18, 3600)


def exile():
    return room(mixed(2.8, (level(old.s_exile()), 0, .7), (hinge(.5, 24, 52), 0, .4), (swell(level(sweep(noise(1.2), lambda p: 300 + 2600 * p ** 2, .6)), .85, .1), .1, .6), (level(slammed(48, 1.3, .9)), 1.32, 1.1), (bolt_slides(.14, 460), 1.6, .6)), 1.4, .26, 3400)


def exile_back():
    return room(mixed(1.8, (level(old.s_exile_return()), 0, .8), (hinge(.3, 40, 80), 0, .4), (thump(60, .4, .5, .12), .5, 1.1), (wood(130, .3), .5, .8)), .8, .22, 3600)


def rift_strains():
    n = n_of(1.0)
    return room(mixed(1.1, (level(sweep(noise(1.0), lambda p: 700 + 3600 * p, .25)) * np.linspace(0, 1, n) ** 2, 0, .6), (tone(glide(92, 184, 1.0, 1.5), 1.0) * np.linspace(0, 1, n), 0, .5), (level(creak(1.0, 40, 160)) * np.linspace(0, 1, n), 0, .35)), .3, .1, 4600)


def rift():
    n = n_of(.8)
    rip = bandpass(noise(.8), 500, 7600) * (.25 + np.abs(lowpass(noise(.8), 60)) * 8) * decay(n, .2)
    out = mixed(2.4, (level(rip), 0, 1.2), (snap_of_space(1.2), 0, 1.2), (level(old.s_space_tearing()), 0, .7), (thump(38, 1.0, .5, .32), .02, 1.5), (swell(level(sweep(noise(1.4), lambda p: 2600 * .12 ** p, .5)), .05, .8), .2, .6))
    return room(np.tanh(out * 1.3), 1.6, .24, 4200)


def wander():
    return room(mixed(2.6, (level(old.s_wandering()), 0, .7), (hinge(.6, 30, 70), 0, .35), (swell(level(choir([164.8, 246.9, 370], 2.0, 'oo', 2, .5, 1)), .3, .5), .2, .4), (starlight(1.6, 26), .4, .6)), 1.6, .33, 5200)


def wander_back():
    return room(mixed(1.8, (level(old.s_wandering_end()), 0, .8), (thump(62, .3, .6, .09), .3, .9), (door_shuts(), .5, .5)), .9, .24, 4000)


def crowd_gate():
    return room(mixed(4.0, (swell(hum(49, 3.4, .5), .4, .4), 0, .35), (hinge(1.6, 14, 34, 700), .1, .6), (swell(level(choir([98, 146.8, 196, 293.7], 3.4, 'ah', 3, 1, 1.4)), .5, .35), .2, .6), (level(whoosh(2.6, 120, 1900, .6, .8)), .4, .6)), 2.4, .35, 3600)


def planets():
    out = silence(3.0)
    for i, f in enumerate((98, 110, 130.8, 146.8, 174.6, 196, 220, 261.6, 293.7)):
        place(out, bell(f * 2, 2.0, .7) * .22, i * .13)
    return room(mixed(3.2, (out, 0, 1), (swell(level(whoosh(2.4, 80, 900, .6, .9)), .4, .4), 0, .6), (starlight(1.8, 24), .6, .5)), 2.0, .34, 4600)


def planet_falls():
    n = n_of(1.5)
    return mixed(1.6, (level(sweep(noise(1.5), lambda p: 3600 * .12 ** p, .6)) * np.linspace(.1, 1, n) ** 1.6, 0, 1), (tone(glide(900, 140, 1.5, 1.2), 1.5) * np.linspace(.1, 1, n), 0, .25), (level(lowpass(noise(1.5), 180)) * np.linspace(0, 1, n), 0, .6))


def planet_strikes():
    out = mixed(2.8, (level(bang(1.6)), 0, 1), (body(.7, 160, 1900), 0, 1), (thump(34, 1.3, .5, .42), 0, 1.1), (level(lowpass(noise(2.0), 360) * decay(n_of(2.0), .42)), 0, 1.2), (level(old.s_fragmentation_collapse()), .05, .5), (glass_shards(1.6, 26, .05, .35), 0, .25))
    return room(np.tanh(out * 1.4), 2.0, .28, 2600)


def collapse():
    n = n_of(1.0)
    pull = level(sweep(noise(1.0), lambda p: 240 + 5200 * p ** 2.4, .5)) * np.linspace(.05, 1, n) ** 2
    pull[-n_of(.01):] *= np.linspace(1, 0, n_of(.01))
    return room(mixed(2.6, (pull, 0, .8), (tone(glide(60, 340, 1.0, 2.2), 1.0) * np.linspace(0, 1, n), 0, .5), (snap_of_space(1.6), 1.1, 1.0), (thump(36, 1.0, .5, .3), 1.1, .9), (body(.4, 250, 3600), 1.1, .9), (level(lowpass(noise(1.0), 500) * decay(n_of(1.0), .2)), 1.1, .8)), 1.4, .22, 3600)


def another_world():
    return room(mixed(5.2, (level(old.s_alternate_world()), 0, .6), (hinge(1.1, 12, 30, 600), 0, .4), (swell(hum(41.2, 4.4, .3), .5, .4), 0, .4), (swell(level(choir([82.4, 123.5, 164.8, 247, 329.6], 4.4, 'oo', 3, 1.4, 1.6)), .5, .35), .2, .7), (starlight(3.0, 60), 1.2, .6), (bell(82.4, 3.4, 1.0), .9, .5)), 3.0, .38, 4600)


def world_ends():
    return room(mixed(3.0, (glass_shards(2.4, 80, 0, .6), 0, .7), (level(reverse(starlight(1.2, 30))), 0, .6), (thump(44, .9, .5, .3), 0, 1.3), (star_chord(784, 2, (12, 7, 3, 0, -5), .22), .1, .8)), 1.8, .3, 6000)


def rule():
    """A rule is spoken over a world: a low bell and a line drawn."""
    return room(mixed(2.2, (bell(130.8, 2.0, 1.1), 0, .8), (level(scratch(.4, 1)), .05, .3), (level(choir([196, 261.6], 1.4, 'oh', 2, .1, .9)), .05, .35), (thump(52, .5, .6, .16), 0, .9)), 1.5, .32, 3600)


def everywhere():
    out = silence(2.8)
    for i in range(9):
        place(out, blink(i % 3) * (1 - i * .08), i * .085)
    return room(mixed(3.0, (out, 0, .6), (level(old.s_omnipresence()), .2, .7), (swell(level(choir([220, 329.6, 440, 659.3], 2.2, 'ah', 2, .3, 1.2)), .2, .5), .3, .5)), 1.7, .32, 5600)


# ------------------------------------------------------------------ key 6: Concealment, Conceptualization

def conceal():
    return room(mixed(2.2, (level(old.s_space_concealment()), 0, .5), (held_breath(1.1), 0, .7), (swell(level(whispers(1.6, 26)), .3, .5), .2, .2), (level(lowpass(noise(.2), 500) * decay(n_of(.2), .04)), 1.1, .6), (glass_note(329.6, 1.0), 1.1, .2)), 1.1, .28, 3000)


def revealed():
    return room(mixed(1.7, (highpass(noise(.01), 1500), 0, 1.4), (glass_shards(1.4, 48, 0, .22), 0, .9), (level(reverse(held_breath(.5))), 0, .4), (thump(88, .25, .5, .07), 0, .9)), .9, .24, 6500)


def secret():
    return room(mixed(1.0, (level(whispers(.6, 10)), 0, .3), (level(lock_falls(1200)), .5, .4), (held_breath(.45), 0, .4)), .4, .14, 4600)


def name_struck():
    return room(mixed(1.5, (level(scratch(.5, 1)), 0, .8), (level(whispers(.9, 22)), .1, .25), (swell(level(choir([185, 196], 1.0, 'oh', 2, .05, .8)), .1, .7), .35, .4), (thump(56, .4, .5, .13), .42, 1)), .9, .26, 3600)


def transfigure():
    return room(mixed(2.0, (level(old.s_transfiguration()), 0, .6), *((wood(130 + i * 22, .2), .1 + i * .1, .55) for i in range(5)), (level(slammed(70, .9, .5)), .62, .7), (hinge(.4, 40, 80), 1.0, .35)), 1.0, .24, 4600)


def layer_breaks():
    return room(mixed(1.0, (level(old.s_layer_tear(0)), 0, .7), (wood(150, .25), 0, 1), (glass_shards(.7, 14, 0, .12), 0, .4)), .6, .18, 5200)


def worms():
    wet = lambda: level(tone(glide(rnd().uniform(240, 700), rnd().uniform(400, 1200), .07), .07) * np.sin(np.linspace(0, np.pi, n_of(.07))))
    return room(mixed(1.8, (grains(wet, 30, 0, 1.2, (.1, .5), .9), 0, .6), (starlight(1.4, 36, 4000, 9000), 0, .9), (swell(level(choir([392, 415.3], 1.2, 'ee', 2, .2, .7)), .2, .6), .1, .25)), 1.0, .28, 6500)


def worms_gather():
    """You come back out of your Worms of Star."""
    return room(mixed(2.8, (level(reverse(worms()))[:n_of(1.8)], 0, .6), (heartbeat(.9, 58), 1.0, 1.4), (heartbeat(.9, 58), 1.75, 1.1), (star_chord(392, 1.6, (0, 7, 12, 16, 19), .22), 1.1, .9), (level(held_breath(.8)), .7, .5)), 1.4, .28, 5200)


def charm():
    return room(mixed(1.7, (glass_shards(.5, 10, 0, .06), 0, .5), (level(old.s_star_anchor()), .02, .5), (star_chord(659.3, 1.3, (0, 5, 9, 12), .22), .08, .8), (whoosh(.7, 400, 3600, .4, .6), .05, .4)), 1.0, .27, 6500)


def toy():
    return room(mixed(1.9, (level(old.s_toy_box()), 0, .5), (level(clockwork(.8, 14, 2400)), 0, .6), (tone(glide(1400, 2800, .3), .3) * env(.3, .02, .15), .55, .2), (level(clank(1700)), .82, .6), (music_box((1046.5, 1318.5, 1568), .12), .85, .5)), .7, .22, 6000)


def toy_winds():
    return room(mixed(.9, (level(clockwork(.7, 9, 2200)), 0, .8)), .3, .12, 6000)


def snow_globe():
    return room(mixed(3.0, (tone(glide(300, 1500, .9, 1.4), .9) * swell(np.ones(n_of(.9)), .8, .1), 0, .25), (glass_note(880, 1.6), .9, .5), (level(tick(1800)), .9, .8), (music_box((1318.5, 1046.5, 1174.7, 880, 987.8, 784), .22), 1.0, .5)), 1.3, .3, 6500)


def symbol():
    return room(mixed(1.7, (chord_apart(330, 1.0), 0, .4), (level(reverse(chord_apart(330, .9))), .05, .5), (glass_note(1318.5, .9), .92, .5), (starlight(.9, 18), .6, .6)), 1.0, .28, 6000)


def concept():
    """Somebody becomes a concept: the falling-apart chord, whispers, nothing."""
    return room(mixed(2.4, (chord_apart(262, 2.1), 0, .9), (chord_apart(523.3, 1.5), .2, .4), (level(whispers(1.4, 30)), .5, .2), (snap_of_space(.5), 0, .5)), 1.4, .3, 5000)


# ------------------------------------------------------------------ key 7: Seals

def cage():
    bars = silence(1.6)
    for i in range(7):
        place(bars, level(clank(430 + i * 38)) * .5, i * .07)
        place(bars, wood(120, .2) * .5, i * .07)
    return room(mixed(2.2, (bars, 0, .9), (level(slammed(50, 1.2, .8)), .56, .8), (swell(level(lowpass(noise(1.0), 260)), .5, .4), 0, .5), (level(lock_falls(460)), .76, .7)), 1.2, .27, 3400)


def cage_creeps():
    """Its walls come a step nearer."""
    return room(mixed(1.0, (level(bandpass(noise(.6), 120, 1500) * (.3 + np.abs(lowpass(noise(.6), 30)) * 6)), 0, .7), (thump(52, .3, .6, .09), .5, 1), (level(clank(360)), .52, .35)), .6, .2, 2600)


def seal_drop():
    return room(mixed(.9, (glass_note(1568, .8), 0, .5), (whoosh(.4, 1200, 5600, .3, .45), 0, .4), (starlight(.6, 12), 0, .6)), .7, .22, 8000)


def small_door():
    """Starlight sinks into a body and shuts."""
    return room(mixed(1.1, (hinge(.2, 70, 120, 1600), 0, .3), (wood(260, .15), .2, .8), (level(lock_falls(980)), .24, .7), (glass_note(1174.7, .6), .26, .25)), .6, .2, 5600)


def labyrinth():
    return room(mixed(2.8, (level(old.s_labyrinth()), 0, .6), *((wood(85 + (i * 37) % 50, .3), .12 * i, .8) for i in range(10)), (swell(level(lowpass(noise(1.8), 220)), .2, .5), 0, .7), (star_chord(293.7, 1.8, (0, 3, 6, 9, 12), .2), .5, .7)), 1.7, .32, 3600)


def labyrinth_loops():
    return room(mixed(1.4, (level(old.s_labyrinth_loop()), 0, .8), (level(tone(glide(740, 370, .5), .5) * env(.5, .02, .3)), 0, .3), (wood(110, .25), .4, .7)), .9, .27, 4000)


def sky():
    return room(mixed(3.4, (swell(level(choir([146.8, 220, 293.7, 370], 2.8, 'ah', 3, .8, 1.3)), .4, .4), 0, .6), (starlight(2.6, 60), 0, .9), (swell(level(whoosh(1.8, 200, 2000, .4, .8)), .3, .5), 0, .5), (glass_note(587.3, 2.0), .9, .3)), 2.0, .35, 6000)


def sky_cracks():
    return room(mixed(1.0, (highpass(noise(.008), 1800), 0, 1.6), (level(crackle(.5, 26, 2200, 9000)), 0, .8), (glass_note(2093, .7), .01, .3), (wood(170, .2), 0, .7)), .8, .24, 7600)


def sky_tears():
    return room(mixed(2.8, (glass_shards(2.4, 110, 0, .5), 0, .9), (level(slammed(44, 1.4, 1)), 0, .7), (level(old.s_layer_tear(1)), 0, .5), (level(reverse(starlight(1.0, 30))), .1, .5)), 1.7, .28, 6500)


def seal_away():
    links = silence(1.4)
    for i in range(12):
        place(links, level(clank(rnd().uniform(680, 1300))) * .35, .9 * (i / 12) ** .8)
    return room(mixed(2.3, (links, 0, .8), (swell(level(choir([174.6, 261.6], 1.2, 'oo', 2, .3, .5)), .5, .3), 0, .3), (level(lock_falls(380)), 1.0, 1.2), (thump(48, .5, .5, .16), 1.0, 1.1)), 1.2, .27, 3600)


def law_gone():
    """A law of the world stops: a hum that has always been there ends."""
    n = n_of(1.4)
    return room(mixed(2.8, (hum(98, 1.4, 1.5) * np.interp(np.arange(n) / SR, (0, .5, 1.38, 1.4), (0, 1, 1, 0)), 0, .4), (level(lock_falls(230)), 1.4, 1.2), (level(slammed(40, 1.2, 1)), 1.4, .7)), 1.6, .28, 2600)


def law_back():
    return room(mixed(1.9, (level(lock_spring(1100)), 0, .8), (swell(hum(98, 1.5, 1.5), .4, .4), .1, .35), (whoosh(.9, 200, 2400, .5, .7), .05, .6)), .9, .24, 3600)


def sphere():
    n = n_of(2.0)
    return room(mixed(2.2, (hum(46.2, 2.0, .9) * np.interp(np.arange(n) / SR, (0, 1.2, 2.0), (0, 1, 0)), 0, .7), (swell(level(sweep(noise(2.0), lambda p: 1700 * .2 ** p, .5)), .6, .3), 0, .5), (level(reverse(starlight(1.6, 30))), 0, .5)), 1.0, .24, 2600)


def sphere_flies():
    return mixed(1.0, (whoosh(.9, 70, 700, .5, .8), 0, 1), (swell(hum(55, .9, 7), .4, .4), 0, .3))


def sphere_bursts():
    out = mixed(3.6, (snap_of_space(1.8), 0, 1.0), (body(.9, 140, 1700), .02, 1), (thump(30, 1.6, .5, .5), .02, 1.2), (level(bang(1.6)), .02, .8), (level(lowpass(noise(2.6), 420) * decay(n_of(2.6), .5)), .02, 1.2), (glass_shards(2.4, 60, .1, .5), 0, .35), (level(slammed(38, 2.0, 1.3)), .05, .7))
    return room(np.tanh(out * 1.5), 2.8, .32, 2800)


# ------------------------------------------------------------------ the forms, and what happens by itself

def form(k):
    """You show what you are: deeper, larger and longer from Sequence 4 (k = 0) to 0 (k = 4)."""
    long, root = 2.4 + k * .8, 110 * 2 ** (-k * 4 / 12)
    creaks = grains(lambda: hinge(rnd().uniform(.3, .8), 26 - k * 3, 74 - k * 6), 4 + k * 6, 0, long * .5, (.08, .3))
    return room(mixed(long + .4, (level(worms()), 0, .45), (creaks, 0, .6), (swell(level(choir([root * m for m in (1, 1.5, 2, 2.67, 4)[:3 + k // 2]], long, 'ah', 3, long * .3, long * .4)), .4, .4), 0, .7),
                      (swell(hum(root / 2, long, .5), .4, .4), 0, .3), (thump(58 - k * 6, .9, .5, .2 + k * .05), long * .34, 1 + k * .2), (bell(root * 2, long * .7, 1.0), long * .34, .5), (starlight(long * .7, 20 + k * 14), long * .3, .8)), 1.4 + k * .4, .34, 5000)


def form_ends():
    return room(mixed(1.7, (level(reverse(worms()))[:n_of(1.2)], 0, .5), (level(slammed(60, 1.0, .6)), .7, .6), (star_chord(587.3, 1.2, (12, 7, 3, 0), .2), .2, .7)), 1.0, .27, 4600)


def ascension():
    """Every door in the world stands open."""
    creaks = grains(lambda: hinge(rnd().uniform(.5, 1.6), rnd().uniform(14, 40), rnd().uniform(50, 110), rnd().uniform(600, 1400)), 60, 0, 3.6, (.05, .25), .8)
    return room(mixed(8.0, (creaks, 0, .9), (bell(65.4, 6.0, 1.1), 0, .9), (bell(98, 5.0, 1.0), 1.4, .7), (bell(130.8, 4.4, 1.0), 2.8, .8), (swell(level(choir([65.4, 98, 130.8, 196, 261.6, 392], 7.0, 'ah', 3, 2.0, 2.4)), .45, .35), .5, 1), (starlight(4.6, 110), 2.8, 1), (thump(32, 1.6, .5, .6), 0, 1.6)), 3.6, .4, 4600)


def prayer():
    """A friend calls."""
    return room(mixed(2.0, (glass_note(880, 1.4), 0, .4), (glass_note(1046.5, 1.4), .3, .4), (swell(level(kit.voice(440, 1.2, 'oo', 5.2, .01, .3)), .3, .6), .1, .25)), 1.6, .4, 5000)


def permission():
    """An authority is yours: a seal of starlight closes round you."""
    return room(mixed(3.0, (bell(196, 2.4, 1.0), 0, .6), *((glass_note(f, 1.6), .15 + i * .12, .28) for i, f in enumerate((784, 987.8, 1174.7, 1568))), (swell(level(choir([196, 293.7, 392], 2.4, 'ah', 2, .5, 1.1)), .3, .4), .1, .5), (level(lock_falls(420)), .9, .4)), 1.8, .34, 6000)


def refused():
    """Not here, not with your permission: a door that is locked."""
    return room(mixed(.7, (wood(140, .16), 0, 1), (level(clank(600)), .01, .4), (wood(130, .16), .13, .9), (level(clank(560)), .14, .35)), .4, .16, 3600)


# name: (makers, loudness 0 to 1, blocks it carries (0: 16 for each full volume), subtitle)
SOUNDS = {
    # the authorities
    'door': ([a_door], .8, 0, 'A key turns'),
    'position': ([a_position], .62, 0, 'A clear note on glass'),
    'replication': ([a_replication], .75, 0, 'A page turns'),
    'space': ([a_space], .85, 0, 'Space snaps'),
    'concealment': ([a_concealment], .7, 0, 'A breath is held back'),
    'conceptualization': ([a_conceptualization], .7, 0, 'A chord falls apart'),
    'seals': ([a_seals], .85, 0, 'A lock falls shut'),
    # key 1
    'door_opens': ([lambda: door_opens(0), lambda: door_opens(1)], .75, 0, 'A Door opens'),
    'door_shuts': ([door_shuts], .8, 0, 'A Door shuts'),
    'door_breaks': ([door_breaks], .85, 0, 'A Door breaks'),
    'step_through': ([step_through], .7, 0, 'Somebody steps through a Door'),
    'keyhole': ([lambda: keyhole(0), lambda: keyhole(1), lambda: keyhole(2)], .62, 0, 'A Keyhole opens'),
    'keyhole_hit': ([lambda: keyhole_hit(0), lambda: keyhole_hit(1), lambda: keyhole_hit(2)], .72, 0, 'Starlight strikes'),
    'all_open': ([all_open], .95, 40, 'All seven locks are open'),
    'locks_shut': ([locks_shut], .7, 0, 'Locks shut'),
    'peephole': ([peephole], .6, 0, 'A peephole opens'),
    'wooden_door': ([wooden_door], .85, 0, 'A wooden door stands there'),
    'ban': ([ban], .85, 32, 'The way is barred'),
    'great_key': ([great_key], .95, 32, 'A great key strikes'),
    'slam_hinge': ([slam_hinge], .8, 32, 'A hinge creaks'),
    'slam': ([slam], 1.0, 64, 'A Door slams shut'),
    'slam_stays': ([slam_stays], .6, 0, 'Wood settles'),
    'thousand_hinges': ([thousand_hinges], .95, 96, 'Everything opens'),
    'one_lock': ([one_lock], .94, 96, 'Everything is shut'),
    # key 2
    'flash': ([flash], .85, 0, 'A blinding flash'),
    'loud_noise': ([loud_noise], .94, 40, 'A deafening noise'),
    'curtain': ([curtain], .8, 0, 'A dark curtain falls'),
    'fog': ([fog], .6, 0, 'Fog pours out'),
    'gas': ([gas], .65, 0, 'Bad air gathers'),
    'lungs_empty': ([lungs_empty], .7, 0, 'Somebody gasps for air'),
    'strings': ([strings], .65, 0, 'Threads are pulled'),
    'escape': ([escape], .75, 0, 'Somebody is gone'),
    'freezing': ([freezing], .75, 0, 'Frost bites'),
    'frozen_solid': ([frozen_solid], .8, 0, 'Somebody freezes solid'),
    'shatter': ([shatter], .9, 32, 'Ice shatters'),
    'slips': ([slips], .75, 0, 'Somebody slips'),
    'ground_gives': ([ground_gives], .9, 32, 'The ground gives way'),
    'wind': ([wind], .8, 0, 'A gale blows'),
    'shock': ([shock], .8, 0, 'Lightning cracks'),
    'snap': ([snap], .7, 0, 'Somebody snaps their fingers'),
    'ignites': ([ignites], .8, 0, 'Something catches fire'),
    'bill': ([bill], .8, 0, 'An Act begins'),
    'encore': ([fanfare], .8, 0, 'Applause'),
    'curtain_call': ([curtain_call], .85, 32, 'The curtain falls'),
    'vanishes': ([vanishes], .75, 0, 'A cloth falls on nothing'),
    'firedamp': ([firedamp], .94, 48, 'Gas goes off'),
    'fire_breath': ([fire_breath], .9, 32, 'Fire is blown'),
    'grapeshot': ([grapeshot], .85, 32, 'Gravel flies'),
    # key 3
    'ball': ([ball], .65, 0, 'A crystal ball glows'),
    'ball_answers': ([ball_answers], .65, 0, 'The stars answer'),
    'ball_silent': ([ball_silent], .55, 0, 'The stars are silent'),
    'interference': ([interference], .65, 0, 'The stars disagree'),
    'found_out': ([found_out], .7, 0, 'Somebody is found out'),
    'veil': ([veil], .65, 0, 'A veil opens'),
    'star_key': ([star_key], .72, 0, 'Stars form a key'),
    'star_key_strikes': ([star_key_strikes], .85, 0, 'A key of stars strikes'),
    'exchange': ([exchange], .8, 0, 'Two change places'),
    'same_place': ([same_place], .9, 32, 'Two are in one place'),
    'lost': ([lost], .65, 0, 'A compass spins'),
    'where_was': ([where_was], .75, 0, 'Time runs back'),
    'where_will_be': ([where_will_be], .75, 0, 'Time runs ahead'),
    'arrival_ticks': ([arrival_ticks], .5, 0, 'A star goes out'),
    'mind': ([mind], .7, 0, 'A mind is sent away'),
    'premonition': ([premonition], .5, 0, 'A star glints'),
    # key 4
    'book_opens': ([book_opens], .65, 0, 'A book opens'),
    'pen': ([pen], .6, 0, 'A pen scratches'),
    'recorded': ([recorded], .75, 0, 'A power is recorded'),
    'record_fails': ([record_fails], .75, 0, 'A page tears'),
    'page_burns': ([page_burns], .65, 0, 'A page burns'),
    'state': ([state], .7, 0, 'A state is copied'),
    'person': ([person], .75, 0, 'A likeness stands up'),
    'scene': ([scene], .8, 48, 'A scene is laid over the ground'),
    'twin': ([twin], .7, 0, 'There are more of somebody'),
    'crown': ([crown], .8, 32, 'An authority is borrowed'),
    # key 5
    'blink': ([lambda: blink(0), lambda: blink(1), lambda: blink(2)], .75, 0, 'Somebody blinks away'),
    'travelers_door': ([travelers_door], .8, 0, 'A Traveler\'s Door opens'),
    'coordinate': ([coordinate], .75, 0, 'A Coordinate is set'),
    'hand': ([hand], .8, 0, 'An unseen hand grabs'),
    'hand_throws': ([hand_throws], .8, 0, 'An unseen hand throws'),
    'exile': ([exile], .95, 40, 'Somebody is exiled'),
    'exile_back': ([exile_back], .8, 0, 'Somebody is thrown back out'),
    'rift_strains': ([rift_strains], .7, 0, 'Space strains'),
    'rift': ([rift], .94, 48, 'Space is torn'),
    'wander': ([wander], .8, 0, 'A way to another world opens'),
    'wander_back': ([wander_back], .75, 0, 'Somebody comes back'),
    'crowd_gate': ([crowd_gate], .95, 64, 'A gate for a whole crowd opens'),
    'planets': ([planets], .85, 48, 'Nine planets gather'),
    'planet_falls': ([planet_falls], .85, 64, 'A planet falls'),
    'planet_strikes': ([planet_strikes], .94, 96, 'A planet strikes'),
    'collapse': ([collapse], .94, 48, 'Space collapses'),
    'another_world': ([another_world], .94, 96, 'Another world opens'),
    'world_ends': ([world_ends], .9, 64, 'A world ends'),
    'rule': ([rule], .8, 48, 'A rule holds here'),
    'everywhere': ([everywhere], .9, 48, 'Somebody is everywhere'),
    # key 6
    'conceal': ([conceal], .7, 0, 'Something is hidden'),
    'revealed': ([revealed], .85, 0, 'A hiding place breaks'),
    'secret': ([secret], .5, 0, 'A secret is kept'),
    'name_struck': ([name_struck], .75, 0, 'A name is struck out'),
    'transfigure': ([transfigure], .8, 0, 'Somebody takes another shape'),
    'layer_breaks': ([layer_breaks], .8, 0, 'A Door breaks for somebody'),
    'worms': ([worms], .65, 0, 'Worms of Star crawl'),
    'worms_gather': ([worms_gather], .85, 32, 'Worms of Star gather'),
    'charm': ([charm], .75, 0, 'A charm is spent'),
    'toy': ([toy], .8, 0, 'Somebody becomes a toy'),
    'toy_winds': ([toy_winds], .6, 0, 'Clockwork winds'),
    'snow_globe': ([snow_globe], .8, 0, 'A snow globe is shaken'),
    'symbol': ([symbol], .72, 0, 'Somebody becomes a symbol'),
    'concept': ([concept], .8, 0, 'Somebody becomes a concept'),
    # key 7
    'cage': ([cage], .9, 32, 'A cage rises'),
    'cage_creeps': ([cage_creeps], .7, 0, 'Walls come nearer'),
    'seal_drop': ([seal_drop], .62, 0, 'Starlight falls'),
    'small_door': ([small_door], .75, 0, 'A small door shuts in somebody'),
    'labyrinth': ([labyrinth], .85, 48, 'A labyrinth rises'),
    'labyrinth_loops': ([labyrinth_loops], .7, 0, 'A way leads back'),
    'sky': ([sky], .8, 48, 'A starry sky unfolds'),
    'sky_cracks': ([sky_cracks], .75, 0, 'A sky cracks'),
    'sky_tears': ([sky_tears], .95, 64, 'A sky tears'),
    'seal_away': ([seal_away], .9, 32, 'Something is sealed away'),
    'law_gone': ([law_gone], .95, 64, 'A law of the world is gone'),
    'law_back': ([law_back], .8, 48, 'A law of the world is back'),
    'sphere': ([sphere], .85, 32, 'Darkness gathers in a hand'),
    'sphere_flies': ([sphere_flies], .75, 32, 'Something heavy flies'),
    'sphere_bursts': ([sphere_bursts], .94, 96, 'The Dark Sphere bursts'),
    # the forms and what happens by itself
    **{f'form_{4 - k}': ([lambda k=k: form(k)], .8 + .05 * k, (32, 48, 64, 80, 128)[k], 'Somebody shows what they are') for k in range(5)},
    'form_ends': ([form_ends], .75, 32, 'Somebody takes their own shape again'),
    'ascension': ([ascension], .94, 0, 'Every door in the world opens'),
    'prayer': ([prayer], .6, 0, 'A friend calls'),
    'permission': ([permission], .8, 32, 'An authority is held'),
    'refused': ([refused], .75, 0, 'A door is locked'),
}


def loudness(x):
    """How loud its loudest fifth of a second is, in dB, as small speakers play it (250 to 7000 Hz)."""
    w = n_of(.2)
    total = np.cumsum(np.pad(kit.bandpass(x, 250, 7000), w) ** 2)
    return 10 * np.log10((total[w:] - total[:-w]).max() / w + 1e-12)


def even(x, loud):
    """Sets how loud a sound is by what is heard, not by its highest peak: a snap and a chord of the same 'loud' are as loud as each other. The peaks that get
    too high are rounded off (at most 9 dB of them)."""
    x = kit.finish(x, 1.0)
    gain = min(10 ** ((-8 - 22 * (1 - loud) - loudness(x)) / 20), 2.8)
    y = x * gain
    over = np.abs(y) > .6
    y[over] = np.sign(y[over]) * (.6 + .32 * np.tanh((np.abs(y[over]) - .6) / .32))
    return y


def made(name, i=0):
    seed = zlib.crc32(f'{name}{i}'.encode())
    kit.RNG = scholar.RNG = old.RNG = np.random.default_rng(seed)
    makers, loud, _, _ = SOUNDS[name]
    return even(makers[i](), loud)


def _one(job):
    name, i, assets = job
    x = made(name, i)
    file = name if len(SOUNDS[name][0]) == 1 else f'{name}_{i + 1}'
    kit.encode(x, os.path.join(assets, 'sounds', FOLDER, file + '.ogg'))
    return name, file, x


def sheet(done, out):
    """Wave and spectrogram of each: nobody here can hear, so at least they can be looked at."""
    from PIL import Image, ImageDraw, ImageFont
    cols, w, h = 7, 250, 120
    page = Image.new('RGB', (cols * (w + 10) + 10, ((len(done) + cols - 1) // cols) * (h + 34) + 10), (24, 24, 30))
    d = ImageDraw.Draw(page)
    font = ImageFont.load_default(11)
    for i, (_, file, x) in enumerate(done):
        px, py = 10 + i % cols * (w + 10), 10 + i // cols * (h + 34)
        f, t, z = kit.signal.stft(x, SR, nperseg=1024, noverlap=640)
        db = 20 * np.log10(np.abs(z) + 1e-5)
        rows = np.geomspace(40, 16000, h - 34)[::-1]
        img = np.array([np.interp(np.linspace(0, len(t) - 1, w), np.arange(len(t)), db[min(len(f) - 1, int(r / (SR / 1024)))]) for r in rows])
        img = np.clip((img + 78) / 58, 0, 1)
        page.paste(Image.fromarray(np.dstack([255 * img, 190 * img ** 1.6, 255 * (1 - img) * img * 2.6 + 30]).clip(0, 255).astype('uint8')), (px, py))
        peaks = [np.max(np.abs(c)) if len(c) else 0 for c in np.array_split(x, w)]
        for j, p in enumerate(peaks):
            d.line([(px + j, py + h - 17 - 15 * p), (px + j, py + h - 17 + 15 * p)], fill=(120, 200, 255))
        start = np.nonzero(np.abs(x) > .03 * np.max(np.abs(x)))[0][0] / SR * 1000
        rms = loudness(x)
        d.text((px, py + h + 2), f'{file}  {len(x) / SR:.1f} s  {start:.0f} ms  {rms:.0f} dB', font=font, fill=(230, 224, 200))
    page.save(out)


def main(args):
    import multiprocessing
    assets = args[0]
    only = args[args.index('--only') + 1].split(',') if '--only' in args else list(SOUNDS)
    folder = os.path.join(assets, 'sounds', FOLDER)
    os.makedirs(folder, exist_ok=True)
    with multiprocessing.Pool() as pool:
        done = pool.map(_one, [(name, i, assets) for name in only for i in range(len(SOUNDS[name][0]))], chunksize=1)
    path = os.path.join(assets, 'sounds.json')
    with open(path, encoding='utf-8') as f:
        events = json.load(f)
    if '--only' not in args:
        for key in [k for k in events if k.startswith(FOLDER + '.')]:
            del events[key]
        kept = {file + '.ogg' for _, file, _ in done}
        for file in os.listdir(folder):
            if file not in kept:
                os.remove(os.path.join(folder, file))
    for name in only:
        files = [{'name': f'circle_of_inevitability:{FOLDER}/{file}', **({'attenuation_distance': SOUNDS[name][2]} if SOUNDS[name][2] else {})} for n, file, _ in done if n == name]
        events[f'{FOLDER}.{name}'] = {'subtitle': f'subtitles.circle_of_inevitability.{FOLDER}.{name}', 'sounds': files}
    with open(path, 'w', encoding='utf-8') as f:
        json.dump(events, f, indent=2)
        f.write('\n')
    path = os.path.join(assets, 'lang/en_us.json')
    with open(path, encoding='utf-8') as f:
        lang = json.load(f)
    if '--only' not in args:
        for key in [k for k in lang if k.startswith(f'subtitles.circle_of_inevitability.{FOLDER}.')]:
            del lang[key]
    for name in only:
        lang[f'subtitles.circle_of_inevitability.{FOLDER}.{name}'] = SOUNDS[name][3]
    with open(path, 'w', encoding='utf-8') as f:
        f.write(json.dumps(lang, indent=2, ensure_ascii=False) + '\n')
    if '--list' in args:
        path = args[args.index('--list') + 1]
        with open(path, encoding='utf-8') as f:
            page = f.read()
        begin, end = '<!-- sounds -->', '<!-- end of sounds -->'
        rows = [f'| `{name}` | {says} | {carries or 16} |' for name, (_, _, carries, says) in SOUNDS.items()]
        page = page[:page.index(begin)] + '\n'.join([begin, '| Sound | Its subtitle | Blocks it carries |', '|---|---|---|', *rows]) + '\n' + page[page.index(end):]
        with open(path, 'w', encoding='utf-8') as f:
            f.write(page)
    if '--sheet' in args:
        sheet(done, args[args.index('--sheet') + 1])
    print(len(only), 'sounds,', len(done), 'files')
    print('for ModSounds.DOOR_PATHWAY:', ', '.join(f'"{n}"' for n in SOUNDS))


if __name__ == '__main__':
    main(sys.argv[1:])
