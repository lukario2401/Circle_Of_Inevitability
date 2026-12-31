"""The building set for a whole Pathway's sounds: everything the older sound files can do, larger building blocks (a hinge, a slammed door, a page, a hum, applause,
whispers, a voice that glides, a bell far away, water ...) and the writer that makes the files, evens out how loud they are and keeps sounds.json, the subtitles
and the table in the documentation right.

    from sound_kit import *

    def knell():
        return room(mixed(3.0, (bell(196, 3.0, 1.2), 0, 1), (thump(55, .6), 0, .5)), 1.6, .3, 4200)

    SOUNDS = {'knell': ([knell], .9, 32, 'A bell tolls')}          # name: ([its maker, one for each variant], how loud 0..1, blocks it carries (0: the usual 16), subtitle)
    if __name__ == '__main__':
        main('darkness_pathway', SOUNDS, sys.argv[1:])

A maker returns mono samples at 44.1 kHz; mixed(seconds, (sound, at, gain), ...) puts parts together, level(x) makes a part as loud as any other, room(x, seconds, wet, cut) sets
it in a room. Chance comes from rnd(), seeded by the name of the sound, so a sound always comes out the same. In sounds/ModSounds.java one line for the whole Pathway,
MY_PATHWAY = allOf("my_pathway"), registers whatever is in sounds.json; an older Pathway names each of its sounds there, and main() prints that line.
Options of main: --only a,b   --sheet out.png (wave and spectrogram of each: to look at what one cannot hear)   --list page.md (writes the table).
Needs numpy, scipy and ffmpeg (with libvorbis).
"""
import importlib.util
import json
import os
import sys
import zlib

import numpy as np

HERE = os.path.dirname(os.path.abspath(__file__))


def load(name, rel):
    """An older sound file as a module: load('stars_sounds', 'key_of_stars').s_flash()."""
    spec = importlib.util.spec_from_file_location(name, os.path.join(HERE, rel, 'sounds.py'))
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


old = load('stars_sounds', 'key_of_stars')                             # the older Door Pathway: s_flash(), s_gale() ... are finished sounds
night = load('night_sounds', 'knight_of_misfortune')                 # the older Darkness Pathway: wet flesh, wolves, howls
kit, scholar = old.kit, old.scholar

SR = kit.SR
n_of, env, silence, noise, place, decay, fade = old.n_of, old.env, kit.silence, kit.noise, kit.place, kit.decay, kit.fade
lowpass, highpass, bandpass, sweep, tone, glide = kit.lowpass, kit.highpass, kit.bandpass, kit.sweep, kit.tone, kit.glide
bell, choir, room, thump, sparkle, drone, clank, creak = kit.bell, kit.choir, kit.room, kit.thump, kit.sparkle, kit.drone, kit.clank, kit.creak
harp, bubbles, glass_shards, heartbeat = kit.harp, kit.bubbles, kit.glass_shards, kit.heartbeat
whoosh, tick, rustle, scratch, shimmer, crackle, chime, music_box, reverse = (scholar.whoosh, scholar.tick, scholar.rustle, scholar.scratch,
                                                                             scholar.shimmer, scholar.crackle, scholar.chime, scholar.music_box, scholar.reverse)
whispers = scholar.whispers
starlight, star_chord, ghost_door, lock_spring, fold, clockwork, bang, gust, frost = (old.starlight, old.star_chord, old.ghost_door, old.lock_spring, old.fold,
                                                                                      old.clockwork, old.bang, old.gust, old.frost)
whisper, sung, sung_path, squelch, sub, bone_ring = night.whisper, night.sung, night.sung_path, night.squelch, night.sub, night.bone_ring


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


# ---- water, breath, pencils, threads, beasts (first used by the Darkness pathway)

def far_bell(freq=98, seconds=4.0, muffled=700):
    """A bell far away, or heard under water: no stroke, only its body and the beat of two tones close together."""
    n = n_of(seconds)
    x = bell(freq, seconds, seconds * .5, (1.0, 2.0, 2.4, 3.0, 4.2), 1.0) + .7 * bell(freq * 1.006, seconds, seconds * .5, (1.0, 2.01, 2.41), 1.0)
    x[:n_of(.02)] *= np.linspace(0, 1, n_of(.02))
    return level(lowpass(x[:n], muffled))


def went_under(x, cut=520):
    """The same sound as one hears it with one's head under water."""
    return lowpass(lowpass(x, cut), cut * 1.4)


def waves(seconds=2.0, lo=120, hi=900, count=3, seed=0):
    """Water that moves: slow, heavy bands of noise that come and go, a few bubbles in it."""
    n = n_of(seconds)
    t = np.linspace(0, 1, n)
    out = silence(seconds)
    for i in range(count):
        a = (np.sin(np.pi * np.clip(t * (1.1 + .3 * i) - .1 * i, 0, 1)) ** 2) * (1 - .2 * i)
        out += level(sweep(noise(seconds), lambda p, i=i: lo + (hi - lo) * (.5 + .5 * np.sin(p * 6.28 * (.8 + .5 * i) + i * 2)), .7)) * a
    return level(out)


def plunge(size=1.0, seconds=1.2):
    """Something heavy goes under: the slap, the hole in the water that closes, bubbles."""
    return level(mixed(seconds, (thump(70, .4, .5, .08) * size, 0, 1.2), (level(bandpass(noise(.35), 260, 3400) * decay(n_of(.35), .07)), 0, .8),
                       (level(sweep(noise(.6), lambda p: 1500 * .16 ** p, .8) * decay(n_of(.6), .2)), .03, .8), (level(bubbles(max(.3, seconds - .4), 14, 140, 520, .08)), .22, .45)))


def breath(seconds=1.4, inward=False, close=1.0):
    """Breathing right behind you: a throat, not a wind. inward: drawn in."""
    n = n_of(seconds)
    t = np.linspace(0, 1, n)
    a = np.sin(np.pi * t ** (1.6 if inward else .55)) ** 1.4
    x = sweep(noise(seconds), lambda p: (700 + 900 * p) if inward else (1300 - 700 * p), .5) + .5 * sweep(noise(seconds), lambda p: 2700 - 500 * p, .3) + .8 * lowpass(noise(seconds), 320)
    rasp = 1 + .55 * np.sin(2 * np.pi * (27 + 6 * t) * np.arange(n) / SR) * close
    return level(x * a * rasp)


def hummed(points, seconds, dull=900):
    """Somebody hums in the next room: points as in sung_path, [(time 0..1, Hz), ...]."""
    return level(lowpass(sung_path(points, seconds, 'oo', 4.6, .012), dull) * env(seconds, .12, .3))


def scribble(seconds=.4, strokes=3, soft=0.0):
    """A pencil on paper: strokes to and fro."""
    n = n_of(seconds)
    t = np.linspace(0, 1, n)
    a = np.abs(np.sin(np.pi * strokes * t)) ** .6
    grain = 1 + 1.4 * np.abs(lowpass(noise(seconds), 260)) * 6
    return level(bandpass(noise(seconds), 1500 - 700 * soft, 6500 - 3800 * soft) * a * grain)


def rubbing(seconds=.7, strokes=4):
    """An eraser: duller than a pencil, it squeaks a little, crumbs fall."""
    n = n_of(seconds)
    t = np.linspace(0, 1, n)
    a = np.abs(np.sin(np.pi * strokes * t)) ** .8
    squeak = tone(520 + 160 * np.sin(2 * np.pi * strokes * t), seconds) * a ** 3 * .05
    crumbs = grains(lambda: level(tick(rnd().uniform(2600, 5200))) * .12, 9, seconds * .4, seconds, (.2, 1))[:n]
    return level(level(bandpass(noise(seconds), 380, 2300) * a * (1 + 3 * np.abs(lowpass(noise(seconds), 60)))) + squeak + crumbs)


def cut_dead(x, at, tail=.012):
    """The sound ends in the middle, as if somebody had taken it out of the world."""
    out = x.copy()
    k = n_of(at)
    m = n_of(tail)
    out[k:k + m] *= np.linspace(1, 0, len(out[k:k + m]))
    out[k + m:] = 0
    return out


def string_snaps(freq=330, tense=.35):
    """A thread under tension: it sings higher and higher, and snaps."""
    n = n_of(tense)
    pull = level(tone(glide(freq, freq * 1.9, tense, 1.6), tense) + .5 * tone(glide(freq * 2.01, freq * 3.8, tense, 1.6), tense)) * np.linspace(.15, 1, n) ** 2 * (1 + .3 * lowpass(noise(tense), 90))
    whip = level(highpass(noise(.02), 1600) * decay(n_of(.02), .004))
    curl = level(tone(glide(freq * 3, freq * .8, .3, .4), .3) * decay(n_of(.3), .06))
    return mixed(tense + .5, (pull, 0, .3), (whip, tense, 1), (curl, tense, .5), (level(lowpass(noise(.05), 900) * decay(n_of(.05), .01)), tense, .5))


def jaws(size=1.0):
    """Teeth that shut: bone on bone, wet."""
    return level(mixed(.8, (level(clank(300)), 0, .12), (level(bone_ring(410 / size, .3)), 0, .8), (level(bone_ring(560 / size, .25)), .012, .6), (level(bandpass(noise(.06), 500, 3400) * decay(n_of(.06), .012)), 0, 1),
                       (thump(80 / size, .3, .5, .05), 0, 1), (level(squelch(.4, 1300, 240, 30)), .03, .45)))


def growl(freq=68, seconds=1.0, rough=1.0):
    """A beast's throat."""
    n = n_of(seconds)
    t = np.arange(n) / SR
    f = freq * (1 + .06 * np.sin(2 * np.pi * 2.2 * t) + .03 * lowpass(noise(seconds), 9) * 8)
    x = np.tanh(3 * np.sin(np.cumsum(2 * np.pi * f / SR))) * (1 + .7 * rough * np.sin(2 * np.pi * 23 * t + 2 * np.sin(2 * np.pi * 3 * t)))
    return level(lowpass(bandpass(x + .5 * noise(seconds), 90, 1500), 1300) * env(seconds, seconds * .15, seconds * .4))


def howl(low=196, high=392, seconds=2.4):
    """A wolf far away."""
    return level(sung_path([(0, low), (.18, high * .94), (.35, high), (.65, high * .97), (1, low * 1.2)], seconds, 'oo', 5.2, .012) * env(seconds, .2, seconds * .4))


# ................................................................ coins, organs, threads, cloth, laughter (first used by the Fool pathway)

def steps(seconds, times, maker, gains=None):
    """A sound at each of some times: steps(2.0, (0, .4, .9), lambda: wood(150)). gains: how loud each one is."""
    out = silence(seconds)
    for i, at in enumerate(times):
        place(out, level(maker()) * (gains[i] if gains is not None else 1), at)
    return out


def coin_rings(freq=3100, seconds=.7):
    """A coin that is flicked into the air, or struck: thin, bright, a little out of tune with itself."""
    n = n_of(seconds)
    return level(sum(tone(freq * r, seconds) * decay(n, seconds * d) * g for r, d, g in ((1, .34, 1), (1.006, .3, .7), (1.53, .2, .5), (2.32, .12, .4), (3.1, .07, .3))))


def coin_spins(seconds=2.0, freq=2700, first=13.0, last=13.0):
    """A coin that spins on a table: first and last are its turns a second. The same twice: it never falls. last far above first: it is about to fall."""
    n = n_of(seconds)
    p = np.linspace(0, 1, n)
    turn = np.cumsum(2 * np.pi * (first * (last / first) ** (p ** 2.2)) / SR)
    edge = (.5 + .5 * np.cos(turn)) ** 3
    ring = sum(tone(freq * r * (1 + .004 * np.sin(turn)), seconds) * g for r, g in ((1, .7), (1.53, .4), (2.32, .3)))
    return level(ring * (.14 + edge) + level(bandpass(noise(seconds), 1400, 5200)) * edge * .5 + level(tone(210, seconds) + .5 * noise(seconds)) * edge ** 2 * .12)


def pipes(notes, seconds, bright=2600):
    """The organ of a merry-go-round: notes as [(when, Hz, how long), ...]. Each pipe wheezes a little and trembles."""
    out = silence(seconds)
    for at, freq, long in notes:
        n = n_of(long)
        t = np.arange(n) / SR
        shake = 1 + .012 * np.sin(2 * np.pi * 6.3 * t)
        x = sum(np.sin(np.cumsum(2 * np.pi * freq * k * d * shake / SR)) * g for k, d, g in ((1, 1, 1), (2, 1.003, .5), (3, .998, .34), (4, 1.004, .2), (6, 1, .1)))
        x += .5 * level(bandpass(noise(long), freq * 1.6, min(9000, freq * 6))) * (.2 + .8 * decay(n, .03))
        place(out, x * env(long, .012, min(.08, long * .4)) * (1 + .18 * np.sin(2 * np.pi * 6.3 * t)), at)
    return level(lowpass(out, bright))


def merry_go_round(bars=2, beat=.17, root=349.2, wrong=0.0):
    """A little waltz for pipes(): the notes of 'bars' bars. wrong: how far each note may miss (.02: slightly ill, .06: a nightmare)."""
    tune = ((0, 4, 7), (12, 7, 4), (2, 5, 9), (11, 7, 5), (0, 7, 12), (9, 5, 4), (5, 2, 7), (4, 2, 0))
    miss = lambda: 1 + wrong * rnd().uniform(-1, 1)
    notes = []
    for b in range(bars):
        bass = root * 2 ** ((0, -5, 2, -5)[b % 4] / 12) / 2
        notes.append((b * 3 * beat, bass * miss(), beat * .9))
        for i, step in enumerate(tune[b % len(tune)]):
            notes.append(((b * 3 + i) * beat, root * 2 * 2 ** (step / 12) * miss(), beat * 1.05))
            if i:
                notes += [((b * 3 + i) * beat, bass * r * miss(), beat * .5) for r in (2.52, 3)]
    return notes


def behind_walls(x, walls=3):
    """The same sound out of another room: each wall takes away more of its brightness."""
    for i in range(walls):
        x = lowpass(x, 1900 * .68 ** i)
    return level(room(x, .8, .3, 900))


def laughs(freq=260, count=5, seconds=1.2, vowel='ah', falls=.8):
    """Somebody laughs: ha, ha, ha. freq: how high the voice is; falls: where the last one ends (1: as high as the first, above 1: it goes up like a child's)."""
    out = silence(seconds + .3)
    for i in range(count):
        p = i / max(1, count - 1)
        f = freq * falls ** p * (1.16 if i == 0 else 1)
        long = seconds / count * .72
        ha = level(sung_path([(0, f * 1.12), (.3, f * 1.2), (1, f * .82)], max(.09, long), vowel, 9, .02)) * env(max(.09, long), .015, long * .5)
        place(out, ha * (1 - .35 * p), i * seconds / count)
        place(out, level(sweep(noise(.05), lambda q: 1500 + 500 * q, .8)) * env(.05, .005, .03) * .45, i * seconds / count)
    return level(out)


def through_cloth(seconds=.9, pulls=3):
    """A thread that is pulled through thick cloth: each pull begins slow, buzzes over the weave and ends with a small tug."""
    out = silence(seconds + .15)
    long = seconds / pulls
    for i in range(pulls):
        n = n_of(long * .86)
        p = np.linspace(0, 1, n)
        weave = .5 + .5 * np.sin(np.cumsum(2 * np.pi * (34 + 90 * p ** 1.4) / SR))
        x = level(sweep(noise(long * .86), lambda q: 900 + 1700 * q, .6))[:n] * (.25 + weave[:n]) * np.sin(np.pi * p ** 1.5) ** .8
        place(out, x + level(tone(glide(190, 330, long * .86), long * .86))[:n] * p ** 2 * .16, i * long)
        place(out, level(lowpass(noise(.05), 700) * decay(n_of(.05), .012)) * .7, (i + .86) * long)
    return level(out)


def tightens(freq=196, seconds=.8, to=1.5):
    """A string that is pulled tight, and holds."""
    n = n_of(seconds)
    p = np.linspace(0, 1, n)
    f = freq * to ** (p ** 1.7)
    x = sum(np.sin(np.cumsum(2 * np.pi * f * k * (1 + .0006 * k * k) / SR)) / k for k in range(1, 8))
    return level(x * (.12 + p ** 1.6) * (1 + .5 * level(lowpass(noise(seconds), 70)) * (1 - p)))


def kneaded(seconds=1.2, presses=3, heavy=1.0):
    """Something soft that is kneaded: dough, wax, or a face."""
    out = silence(seconds + .1)
    for i in range(presses):
        long = seconds / presses * 1.15
        n = n_of(long)
        p = np.linspace(0, 1, n)
        x = level(sweep(noise(long), lambda q: (420 + 500 * np.sin(np.pi * q)) / heavy, .9)) * np.sin(np.pi * p) ** 1.5
        x = x * (.6 + .4 * np.sin(np.cumsum(2 * np.pi * (11 + 9 * p) / SR)))
        place(out, x + level(bubbles(long, 5, 160 / heavy, 420 / heavy, .06))[:n] * .3 * p, i * seconds / presses)
    return level(out)


def velvet(seconds=1.3, size=1.0):
    """A heavy curtain comes down: the folds one after another, the hem on the boards, and it swallows everything after it."""
    n = n_of(seconds * .7)
    p = np.linspace(0, 1, n)
    folds = level(lowpass(noise(seconds * .7), 1100 / size)) * (.35 + .65 * np.abs(np.sin(2 * np.pi * (3 * p + 3 * p * p)))) * np.sin(np.pi * np.clip(p, 0, 1)) ** .6
    return level(mixed(seconds, (folds, 0, .8), (level(lowpass(noise(.3), 420) * decay(n_of(.3), .06)), seconds * .66, 1), (thump(56 / size, .4, .5, .1), seconds * .66, .9)))


def paper_folds(count=3, gap=.16):
    """Paper that is folded sharply, crease after crease."""
    crease = lambda: mixed(.12, (level(bandpass(noise(.06), 1800, 7600)) * np.linspace(.2, 1, n_of(.06)) ** 2, 0, .8), (level(tick(1900)), .058, .5))
    return mixed(count * gap + .3, (steps(count * gap + .2, [i * gap for i in range(count)], crease, [rnd().uniform(.6, 1) for _ in range(count)]), 0, 1), (level(rustle(count * gap + .1, 5)), 0, .3))


def wings(seconds=.8, beats=6, size=1.0):
    """Wings that beat: paper birds (size .6), a phantom (2)."""
    flap = lambda: level(sweep(noise(.09 * size ** .5), lambda p: (2400 - 1500 * p) / size, .8) * np.sin(np.linspace(0, np.pi, n_of(.09 * size ** .5))))
    return level(steps(seconds + .2, [seconds * i / beats for i in range(beats)], flap, [1 - .5 * abs(2 * i / beats - .8) for i in range(beats)]))


def flames(seconds=1.0, roars=.6):
    """Fire: a soft roar and sticks that crack in it."""
    n = n_of(seconds)
    roar = level(bandpass(noise(seconds), 90, 900)) * (.7 + .3 * level(lowpass(noise(seconds), 9)))
    return level(roar[:n] * roars + level(crackle(seconds, int(26 * seconds), 900, 5200)) * .7 + level(sweep(noise(seconds), lambda p: 1400 + 500 * np.sin(p * 17), .7)) * .2)


# ------------------------------------------------------------------ the writer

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


def made(sounds, name, i=0):
    """One finished sound out of a sounds table."""
    seed = zlib.crc32(f'{name}{i}'.encode())
    kit.RNG = scholar.RNG = old.RNG = night.RNG = night.kit.RNG = np.random.default_rng(seed)
    makers, loud, _, _ = sounds[name]
    x = makers[i]()
    if not np.isfinite(x).all() or np.max(np.abs(x)) < 1e-6:
        raise ValueError(f'{name}: silent, or not a number somewhere (a sweep or a glide whose frequency falls below 0 does that)')
    return even(x, loud)


_TABLE = {}


def _one(job):
    name, i, assets, folder = job
    x = made(_TABLE, name, i)
    file = name if len(_TABLE[name][0]) == 1 else f'{name}_{i + 1}'
    kit.encode(x, os.path.join(assets, 'sounds', folder, file + '.ogg'))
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


def main(pathway, sounds, args):
    """Makes the sounds of a table and writes everything that names them. pathway: the folder under sounds/ and the first word of the events."""
    import multiprocessing
    _TABLE.update(sounds)                                             # the workers of the pool are copies of this process
    assets = args[0]
    only = args[args.index('--only') + 1].split(',') if '--only' in args else list(sounds)
    folder = os.path.join(assets, 'sounds', pathway)
    os.makedirs(folder, exist_ok=True)
    with multiprocessing.get_context('fork').Pool() as pool:
        done = pool.map(_one, [(name, i, assets, pathway) for name in only for i in range(len(sounds[name][0]))], chunksize=1)
    path = os.path.join(assets, 'sounds.json')
    with open(path, encoding='utf-8') as f:
        events = json.load(f)
    if '--only' not in args:
        for key in [k for k in events if k.startswith(pathway + '.')]:
            del events[key]
        kept = {file + '.ogg' for _, file, _ in done}
        for file in os.listdir(folder):
            if file not in kept:
                os.remove(os.path.join(folder, file))
    for name in only:
        files = [{'name': f'circle_of_inevitability:{pathway}/{file}', **({'attenuation_distance': sounds[name][2]} if sounds[name][2] else {})} for n, file, _ in done if n == name]
        events[f'{pathway}.{name}'] = {'subtitle': f'subtitles.circle_of_inevitability.{pathway}.{name}', 'sounds': files}
    with open(path, 'w', encoding='utf-8') as f:
        json.dump(events, f, indent=2)
        f.write('\n')
    path = os.path.join(assets, 'lang/en_us.json')
    with open(path, encoding='utf-8') as f:
        lang = json.load(f)
    if '--only' not in args:
        for key in [k for k in lang if k.startswith(f'subtitles.circle_of_inevitability.{pathway}.')]:
            del lang[key]
    for name in only:
        lang[f'subtitles.circle_of_inevitability.{pathway}.{name}'] = sounds[name][3]
    with open(path, 'w', encoding='utf-8') as f:
        f.write(json.dumps(lang, indent=2, ensure_ascii=False) + '\n')
    if '--list' in args:
        path = args[args.index('--list') + 1]
        with open(path, encoding='utf-8') as f:
            page = f.read()
        begin, end = '<!-- sounds -->', '<!-- end of sounds -->'
        rows = [f'| `{name}` | {says} | {carries or 16} |' for name, (_, _, carries, says) in sounds.items()]
        page = page[:page.index(begin)] + '\n'.join([begin, '| Sound | Its subtitle | Blocks it carries |', '|---|---|---|', *rows]) + '\n' + page[page.index(end):]
        with open(path, 'w', encoding='utf-8') as f:
            f.write(page)
    if '--sheet' in args:
        sheet(done, args[args.index('--sheet') + 1])
    print(len(only), 'sounds,', len(done), 'files')
    with open(os.path.join(HERE, '../../src/main/java/net/lukario/circleofinevitability/sounds/ModSounds.java'), encoding='utf-8') as f:
        if f'allOf("{pathway}")' not in f.read():
            print(f'for ModSounds.{pathway.upper()}:', ', '.join(f'"{n}"' for n in sounds))
