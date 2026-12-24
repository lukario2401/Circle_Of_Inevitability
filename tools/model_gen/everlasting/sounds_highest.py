"""Sounds of key 7 of the Everlasting Pathway and of its Sequence 0 (EverlastingFxHighest). Made by sounds.py: run that.

Letters: paper, a seal, and what the sender put inside; each of the ten Great Old Ones has a sound that is only theirs. The True Name:
everything leans in, and then the thing itself. The Heart: one beat that everybody hears. The sky: five sentences, each larger than the last.
Moments that something on screen should meet: letter_6 (the star) goes off at 1.5 s, name_gathers stops at 1.5 s and name begins hard,
letter_1 comes back at 0.75 and 1.5 s, sky_door gives way at 1.6 s, ravings_ends shuts at 1.4 s.
"""
import math

import numpy as np

import sound_kit as kit
from sound_kit import (SR, TAU, anvil, axis, back, bell, bent, boom, bowl, brass, breath, bubbles, chance, choir, crack, crease, crumbs, cymbal, dies, drop, glass,
                       grind, hard, heartbeat, hill, line, lips, music_box, noise, opening, pages, pluck, put, room, rubbed, rung, rustle, shape, silence, sing,
                       strings, sub, swish, tear, through, thud, tone, tongue, whispers, wind, wood)
from sounds import clearly, crowd, held, hush, led, rising, several, spoken
from sounds_higher import gulp, inside, slither


# ------------------------------------------------------------------ Sealed Letter

def letter_folds():
    """Someone is folded, five times, and sealed."""
    out = silence(1.8)
    put(out, spoken('A3 .5 a, F3 .5 ou', 'tenor', .3, effort=.3, breathy=.2, release=.05), 0, .35)
    for i, at in enumerate((0, .27, .5, .69, .84)):
        put(out, crease(1, .75 + .12 * i), at, 1.1 - .08 * i)
        put(out, rustle(.2, 50, 1200 + 300 * i), at + .02, .6 - .07 * i)
    put(out, bubbles(.14, 8, 220, 520, .03), 1.02, .35)                                                       # wax
    put(out, hard(thud(88, 700, .25), 2.4), 1.12, .9)
    put(out, noise(.03, 700, 4500) * dies(.03, 100), 1.12, .6)
    return room(out, .6, .16, 4200)


def letter_flies(i):
    """A letter in a hurry."""
    out = silence(1.15)
    put(out, pages(.95, 26 + 5 * i, 34 - 4 * i, 1100) * hill(.95, .45, .8, 1), 0, .8)
    put(out, bent(noise(1.05, 500, 6500) * hill(1.05, .4, 1.2, 1.4), line(1.05, (0, -3), (.42, 3), (1.05, -5))), 0, .8)
    put(out, tone(whispers(.8, 1, 8), (100, 0), (2500, 0), (7000, -6)), .1, .16)
    return room(out, .5, .14, 5000)


def letter_opens():
    """The seal gives, the paper gives, and whoever was in it is standing behind you."""
    out = silence(1.4)
    put(out, crack(.18, 900), 0, 1.1)
    put(out, tear(.3, 1.1), .06, .8)
    put(out, noise(.5, 200, 3500) * hill(.5, .2, .9, 1.7), .24, .7)
    put(out, rustle(.45, 44, 1300), .28, .7)
    put(out, held(('A3', 'E4'), ('tenor', 'alto'), .3, 'ha', 3, effort=.35, breathy=.2, attack=.02, release=.25), .3, .6)
    put(out, thud(74, 420, .3), .34, .5)
    return room(out, .8, .22, 3800)


def letter_1():
    """Circle of Inevitability: it happens. It happens again. It happens again."""
    out = silence(2.7)
    turn = silence(.72)
    for k, note in enumerate(('E5', 'B4', 'G4', 'A4')):
        put(turn, music_box(note, .7), .14 * k, .6)
        put(turn, wood(1300 - 200 * (k % 2), .07), .14 * k, .3)
    put(turn, back(bell('E4', .5, 3, .2)[:int(SR * .4)]), .3, .5)
    put(turn, spoken('E3 .4 ne, B2 .8 ro', 'tenor', .3, effort=.4, release=.05), .02, .8)
    for i, (dull, gain) in enumerate(((9000, 1), (3000, .85), (1300, .75))):
        put(out, tone(turn, (100, 0), (dull, 0), (dull * 2.6, -20)), .75 * i, gain)
        put(out, thud(70 - 6 * i, 420, .3), .75 * i, .7)
    put(out, bowl('E3', 1.2), 1.5, .4)
    return room(out, 1.3, .3, 3000)


def letter_2():
    """Mother Goddess of Depravity: something grows, twice, and both of them can cry."""
    out = silence(2.6)
    put(out, slither(1.3, 160, 620), 0, .9)
    skin_ = kit.throat(line(1.0, (0, 60), (1.0, 190)) * (1 + .06 * kit.wander(1.0, 30)), .7)[0] * np.linspace(.1, 1, int(SR)) ** 1.5 * .3
    put(out, through(skin_, (330, 90, 1), (760, 160, .7)), .1, .6)
    for at in (.2, .62, .95):
        put(out, heartbeat(.6, 58, .2), at, .6)
    for at, note, size in ((1.05, 'G4', 1.25), (1.32, 'Bb4', 1.32)):
        put(out, bubbles(.12, 7, 250, 900), at - .06, .8)
        cry = [(0, .28, kit.midi(note), 'wa', .9), (.36, .5, kit.midi(note) + 1.5, 'wa', 1.1)]
        put(out, sing(cry, 'soprano', effort=.8, size=size, vibrato=.4, rate=8, scoop=2.5, attack=.03, release=.16, waver=.4), at, .5)
    put(out, sing('C3 1.4 Mo, Bb2 .9 oM', 'alto', .9, effort=.25, breathy=.2, size=.86, attack=.3, release=.4), .1, .6)                 # and somebody hums to them
    return room(out, 1.1, .26, 2200)


def letter_3():
    """Mother Tree of Desire: roots, and three voices that want something."""
    out = silence(2.6)
    put(out, grind(1.7, (0, 9), (.8, 26), (1.7, 7), stone=((410, 60, 1), (930, 110, .8), (1750, 240, .5), (2900, 500, .2))) * hill(1.7, .5), 0, .5)
    for i, (note, at) in enumerate((('E4', 0), ('G4', .3), ('B4', .6))):
        put(out, sing(f'{note} .8 ha, {kit.midi(note) + 1} .5 a, {kit.midi(note) - 2} 1.1 au', 'alto', .7, effort=.25, breathy=.3, vibrato=.35, attack=.12, release=.45, glide=.25, scoop=1.2), at, .75)
    for at in (.5, 1.25):
        put(out, breath(.55, at < 1), at, .3)
    put(out, slither(.9, 200, 600), .7, .35)
    put(out, heartbeat(.9, 50, .26), .15, .6)
    put(out, heartbeat(.9, 50, .26), 1.05, .6)
    return room(out, 1.5, .32, 2600)


def letter_4():
    """Uncertain Mist: it was meant for you. Or for whoever stands next to you."""
    out = silence(2.7)
    put(out, wind(2.4, (0, 300), (.7, 760), (1.4, 380), (2.4, 900), wide=.5) * shape(2.4, .08, .8), 0, .5)
    t = axis(2.4)
    for i, (note, who) in enumerate((('D4', 'alto'), ('G#3', 'tenor'), ('Eb4', 'alto'), ('A3', 'tenor'))):
        one = sing(f'{note} 2.1 {("ou", "eu", "oa", "ua")[i]}', who, 1, effort=.25, breathy=.2, attack=.3, release=.4)
        put(out, one * (.5 + .5 * np.sin(TAU * (.6 + .23 * i) * axis(len(one) / SR) + i * 1.6)) ** 2, .05, .8)
    for k in range(7):                                                                                       # dice that do not come to rest
        put(out, wood(chance(1000, 1900), .05), .2 + .22 * k + chance(0, .12), chance(.15, .4))
    put(out, whispers(1.6, 3, 5) * (.5 + .5 * np.sin(TAU * 1.1 * axis(1.6))), .4, .25)
    return room(out, 1.9, .42, 2600)


def letter_5():
    """Primordial Hunger: a bite is taken, and it is not enough."""
    out = silence(2.3)
    growl = kit.throat(line(.75, (0, 38), (.5, 66), (.75, 44)) * (1 + .1 * kit.wander(.75, 40)), .95)[0] * hill(.75, .7) * .3
    put(out, through(growl, (210, 60, 1), (520, 120, .8), (1200, 260, .35)), 0, .9)
    put(out, breath(.4, True, .8), .3, .4)
    for at, loud in ((.72, 1), (.79, .7)):
        put(out, wood(380, .15), at, .7 * loud)
        put(out, hard(thud(62, 900, .4), 3), at, loud)
    put(out, crack(.35, 350), .72, .9)
    put(out, bubbles(.35, 16, 200, 700), .78, .6)
    for i in range(3):
        put(out, inside(crack(.14, 300), .3, 1100), 1.05 + .16 * i, .8 - .12 * i)
    put(out, gulp(260, 90), 1.55, 1.2)
    put(out, through(kit.throat(line(.5, (0, 70), (.5, 34)), .9)[0] * hill(.5, .3) * .3, (190, 60, 1), (430, 110, .6)), 1.7, .5)
    return room(hard(out, 1.3), .9, .22, 2200)


def letter_6():
    """Supernova Dominator: a star is swallowed, and at 1.5 s it is not."""
    out = silence(3.9)
    t = axis(1.46)
    falls = np.sin(TAU * np.cumsum(180 * 2 ** (3.6 * (t / 1.46) ** 2.2)) / SR) * (t / 1.46) ** 1.5
    put(out, thud(64, 600, .3), 0, .3)                                                                        # gulped down
    put(out, falls + .4 * np.sin(TAU * np.cumsum(273 * 2 ** (3.6 * (t / 1.46) ** 2.2)) / SR) * (t / 1.46) ** 1.5, 0, .3)
    put(out, noise(1.46, 500, 9000) * (t / 1.46) ** 3, 0, .5)
    put(out, held(('C4', 'G4', 'C5'), ('tenor', 'alto', 'soprano'), 1.35, 'ua', 3, effort=.5, attack=.9, release=.03)[:int(SR * 1.44)], 0, .35)
    hush(out, 1.44)
    put(out, hard(boom(38, 2.3, 1.7) + .9 * noise(2.3, 40, 700) * dies(2.3, 2.4, .003), 2.8), 1.5, 1.4)
    put(out, noise(2.0, 900, 14000) * dies(2.0, 3, .003), 1.5, .6)
    put(out, held(('C3', 'G3', 'D4', 'A4', 'E5'), ('bass', 'tenor', 'alto', 'alto', 'soprano'), 1.1, 'a', 4, effort=.8, attack=.01, release=.6), 1.5, .5)
    put(out, cymbal(2.0, 1.8, low=1500), 1.5, .5)
    put(out, crumbs(1.7, 90, 1800, 8000, .012, .5), 1.65, .5)
    return room(out, 1.8, .3, 4200)


def letter_7():
    """Monarch of Decay: flies, a cough that is not yours, and what you are made of crumbles."""
    out = silence(2.4)
    t = axis(2.1)
    for i, pitch in enumerate((176, 203, 238)):
        near = .25 + .75 * np.clip(.5 + .5 * np.sin(TAU * (.7 + .2 * i) * t + 2 * i), 0, 1)
        f = pitch * (1 + .03 * np.sin(TAU * (4 + i) * t) + .05 * near)
        put(out, kit.throat(f, .9)[0] * near ** 2 * shape(2.1, .15, .5), 0, .10)
    for at, pitch, loud in ((.18, 130, 1), (.5, 118, .75)):
        long = .32
        burst = noise(long, 250, 5200) * dies(long, 60, .0015) * 2.4 + noise(long, 300, 4200) * dies(long, 15, .006) * .7
        voice = kit.throat(line(long, (0, pitch * 1.25), (.05, pitch * 1.4), (long, pitch * .7)), .9)[0] * np.exp(-((axis(long) - .085) / .07) ** 2) * .5
        put(out, through(burst + voice, (640, 130, 1), (1180, 190, .85), (2550, 420, .5), floor=.05), at, .8 * loud)
    put(out, bubbles(1.0, 24, 200, 700, .05), .7, .5)
    put(out, crumbs(1.5, 110, 500, 3600, .018, .7), .7, .9)
    put(out, bent(held(('D3', 'G#3'), ('bass', 'tenor'), 1.2, 'ox', 3, effort=.35, breathy=.25, attack=.2, release=.5), line(1.7, (0, 0), (1.7, -3))), .55, .6)
    return room(out, 1.0, .24, 2000)


def letter_8():
    """High-Dimensional Overseer: length, then breadth, then depth are taken away."""
    out = silence(2.5)
    steps = (0, 7, 14, 21, 28, 35)
    for fold, (at, n) in enumerate(((0, 6), (.42, 4), (.76, 3), (1.02, 2))):
        for k in range(n):
            freq = kit.midi('E3') + steps[(k * (fold + 1)) % 6] + 12 * (fold % 2)
            put(out, rung(glass(freq + 12, .8, 6), 90 * (fold + 1), .5), at + .05 * k, .5)
        put(out, crease(1, 1 + .2 * fold), at + .05 * n, .7)
    flat = sing('E4 .5 a, E4 .9 i', 'alto', .9, effort=.5, attack=.02, release=.02, vibrato=0, waver=0)
    put(out, np.round(flat * 9) / 9, 1.2, .35)                                                                # what is left of a voice without depth
    put(out, thud(120, 1500, .12), 1.2, .7)
    for i in range(5):
        put(out, np.sin(TAU * 1318.5 * axis(.05)) * shape(.05, .002, .01), 1.3 + .14 * i, .16)                   # something watches it
    return room(out, .9, .22, 6000)


def letter_9():
    """Goddess of Fate: a wheel, a thread, and the tune goes the other way."""
    out = silence(2.6)
    for k in range(9):
        put(out, wood(700 + 90 * (k % 3), .07), .1 * k * (1 + .03 * k), .3)
    put(out, grind(1.0, (0, 14), (1.0, 26), stone=((620, 70, 1), (1400, 160, .7))), 0, .22)
    for note, at in (('C5', 0), ('E5', .2), ('G5', .4)):
        put(out, music_box(note, 1.2), at, .6)
    put(out, bent(np.concatenate([music_box('C6', 1.3), np.zeros(4000)]), line(1.3 + 4000 / SR, (0, 0), (.25, 0), (.6, -1.4), (1.5, -5))), .6, .7)
    put(out, bent(pluck('E4', .7, .9, 0, decay=2), line(.7, (0, 6), (.7, -8))), .95, 1.1)                       # it snaps
    put(out, noise(.02, 1500, 9000) * dies(.02, 200), .95, .8)
    for note, at in (('Eb5', 1.1), ('A4', 1.24), ('Eb4', 1.42)):
        put(out, bent(np.concatenate([music_box(note, 1.1), np.zeros(4000)]), line(1.1 + 4000 / SR, (0, 0), (1.2, -2))), at, .6)
    put(out, sing('G4 .5 u, F#4 1.4 u', 'alto', .6, effort=.2, breathy=.25, attack=.15, release=.5), 1.0, .6)
    return room(out, 1.4, .32, 3600)


def letter_10():
    """Inextinguishable Ravings: He wrote it himself. Three things move in, knocking."""
    out = silence(2.9)
    put(out, rising(whispers(1.2, 7, 7, .6), .2, 1.4), 0, .7)
    for i, (who, pitch, size) in enumerate((('bass', 'D2', .75), ('bass', 'A2', .85), ('tenor', 'Eb3', 1), ('alto', 'D4', 1.05))):
        put(out, led(tongue(1.1, who, pitch, 6, .55, tune=(0, 2, 5, 8), effort=.95, size=size, stops=0), (0, .3), (1.1, 1)), .05 * i, .9 - .12 * i)
    hush(out, 1.22)
    for i, at in enumerate((1.32, 1.56, 1.8)):
        put(out, hard(thud(74 - 7 * i, 600, .35), 2.4), at, .9 + .12 * i)
        put(out, wood(330 - 40 * i, .2), at, .5)
        put(out, inside(heartbeat(.6, 84 - 6 * i, .16)), at + .08, .4)
    put(out, spoken('D3 .5 mi, A2 .9 dox', 'bass', .4, whisper=.5, breathy=.2, effort=.4, size=.85, release=.3), 1.95, .9)
    return room(hard(out, 1.3), 1.5, .28, 2600)


def aspect():
    """For half a minute one of them thinks with your head."""
    out = silence(2.9)
    put(out, noise(.5, 700, 8000) * dies(.5, 7, .01), 0, .5)                                                   # the sigil takes fire
    put(out, crumbs(1.4, 60, 1800, 7000, .01, .6), .05, .5)
    for note, who, gain in (('D2', 'bass', 1), ('A2', 'bass', .8), ('F3', 'tenor', .7), ('C#4', 'alto', .5)):
        one = choir(f'{note} 2.0 {"oa" if who != "alto" else "uo"}', who, 1, 4, effort=.55, attack=.35, release=.6)
        put(out, one + .35 * rung(one, 33), .05, gain)
    put(out, back(whispers(1.3, 4, 5)), .5, .25)
    put(out, bowl('D3', 2.2, .02), .02, .5)
    return room(out, 1.9, .36, 2600)


# ------------------------------------------------------------------ the True Name, Listen to Him, the Heart

def name_gathers():
    """All light leans in, all air goes in, and it stops (1.5 s)."""
    out = put(silence(1.62), thud(56, 420, .4), 0, .35)
    t = axis(1.5)
    put(out, back(room(noise(.3, 100, 5000) * dies(.3, 9), 1.3, .8, 3000))[-int(SR * 1.5):] * (t / 1.5) ** 1.2, 0, .8)
    for i, (note, who) in enumerate((('B1', 'bass'), ('F2', 'bass'), ('C3', 'tenor'), ('F#3', 'tenor'), ('B3', 'alto'))):
        one = back(choir(f'{note} 1.5 oa', who, 1, 3, effort=.6, attack=.02, release=.4))[-int(SR * 1.5):]
        put(out, bent(one, line(1.5, (0, -2 - i), (1.5, 0))) * (t / 1.5) ** 1.7, 0, .7)
    put(out, sub(line(1.5, (0, 70), (1.5, 34)), 1.5, .7, .02, .8), 0, .6)
    put(out, rising(whispers(1.22, 5, 7), 0), .27, .35)
    return hush(out, 1.497)[:int(SR * 1.56)]


def syllables(gain=1.0):
    """The name: said by many throats, forwards and backwards at once, none of the sounds one a mouth can make."""
    out = np.zeros(int(SR * 1.7))
    text = ('{0} .22 gza, {1} .3 hrou, {2} .2 ti, {1} .55 kSuM', '{0} .26 dru, {2} .24 xi, {1} .3 tau, {0} .5 gha')
    for i, (who, pitch, size) in enumerate((('bass', 'E2', .7), ('bass', 'Bb2', .8), ('tenor', 'F3', .9), ('tenor', 'B3', 1.1), ('alto', 'F#4', 1.1), ('soprano', 'C5', 1.2))):
        base = kit.midi(pitch)
        one = sing(kit.score(text[i % 2].format(base, base + 1, base - 5)), who, effort=1, size=size, vibrato=0, scoop=2, waver=.3, attack=.006, release=.12, teeth=1.6)
        if i % 3 == 1:
            one = back(one)
        put(out, one + .7 * rung(one, line(len(one) / SR, (0, 47 + 13 * i), (len(one) / SR, 140 - 9 * i))), 0, (1 if i < 4 else .5) * gain)
    return out


def name():
    """A name nobody should hear. The picture tears."""
    out = silence(3.2)
    put(out, hard(syllables(), 2.4), 0, 1.1)
    put(out, tear(.5, .8), .02, .7)
    put(out, tear(.4, 1.4), .62, .5)
    put(out, hard(boom(40, 1.8, 2.4) + noise(1.8, 50, 800) * dies(1.8, 4), 2.4), 0, .9)
    put(out, rubbed('B6', 2.4, .01, 1.8), .02, .05)                                                           # and then your ears ring
    put(out, whispers(1.2, 4), 1.2, .2)
    return room(out, 1.6, .26, 2600)


def name_echo():
    """Only the edge of it."""
    out = put(silence(1.7), tone(syllables(), (100, 0), (700, 0), (1800, -14), (5000, -30)), 0, 1)
    out = bent(out, line(len(out) / SR, (0, 0), (1.7, -4)))
    put(out, rubbed('B6', 1.4, .05, 1.1), .05, .04)
    put(out, thud(60, 380, .4), 0, .6)
    return room(out, 1.5, .4, 1600)


def listens():
    """Something vast bends down, and holds its breath to hear you better."""
    out = silence(3.5)
    put(out, sub(line(3.0, (0, 27), (1.6, 44), (3.0, 40)), 3.0, .9, 1.0, .9, 2.2), 0, .8)
    put(out, grind(1.8, (0, 5), (.9, 13), (1.8, 4), stone=((130, 40, 1), (280, 70, .8), (610, 150, .4))) * hill(1.8, .5), .05, .7)
    put(out, tone(breath(1.7, True, .55), (60, 6), (400, 3), (1500, -3), (6000, -14)), .35, 1.0)
    put(out, led(tone(crowd(1.5, 5, pitch=('D2', 'D3'), effort=.4), (100, 0), (500, 0), (1600, -14), (6000, -34)), (0, 1), (1.0, .7), (1.5, 0)), 0, .5)
    put(out, held(('D2', 'A2'), 'bass', 1.4, 'Mo', 4, effort=.2, attack=.5, release=.7), 1.5, .8)
    for i, note in enumerate(('A5', 'E6', 'B5')):
        put(out, rubbed(note, 1.4, .5, .8), 1.5 + .1 * i, .05)
    return room(out, 2.5, .45, 1900)


def heart():
    """A heartbeat that is not theirs. Between the beats it speaks."""
    out = silence(3.9)
    for i, at in enumerate((0, 1.0, 2.0)):
        put(out, heartbeat(1.0, 44, .27), at, 1.2)
        put(out, bowl('D2', 1.0, .01), at, .4)
    for who, note, size in (('bass', 'D2', .8), ('tenor', 'D3', 1), ('alto', 'A3', 1), ('alto', 'D4', 1.05)):
        put(out, spoken(f'{note} .5 ge, {kit.midi(note) + 1} .4 no, {note} 1.2 maM', who, .32, effort=.45, breathy=.18, size=size, release=.3, vibrato=.05), .5, .7)
        put(out, spoken(f'{note} .4 so, {kit.midi(note) - 2} .5 ra, {note} 1.6 eoM', who, .34, effort=.5, breathy=.18, size=size, release=.5, vibrato=.05), 1.52, .8)
    put(out, sub(36.7, 3.3, .4, .9, .8, 1.8), 0, .35)
    return room(out, 2.6, .42, 1900)


def heart_mouth(i):
    """A small mouth over the heart. It says one thing."""
    out = silence(1.0)
    put(out, inside(heartbeat(.6, 62, .19), .6), 0, 1)
    put(out, lips(), .1, .4)
    put(out, spoken(('A3 .8 Ma', 'G3 .4 so, F3 .5 na', 'C4 .8 no')[i], 'tenor', .42, effort=.25, breathy=.22, whisper=.35, release=.2), .14, 1)
    return room(out, .8, .28, 2200)


def out_of_heart():
    """A beat, a tear, and someone stands there who was only remembered."""
    out = silence(1.8)
    put(out, heartbeat(.8, 54, .2), 0, .9)
    put(out, inside(spoken('D3 .6 Mo, F3 .7 ha', 'tenor', .3, effort=.4, release=.05), .8), .05, .8)
    put(out, slither(.35, 260, 900), .38, .8)
    put(out, bent(swish(.5, 350, 5200, .6), line(.5, (0, -6), (.5, 4))), .32, .8)
    put(out, held(('D3', 'A3', 'F4'), ('tenor', 'tenor', 'alto'), .35, 'ha', 3, effort=.45, attack=.02, release=.4), .74, .7)
    put(out, thud(70, 600, .35), .76, .7)
    put(out, breath(.4, True), .95, .35)
    return room(out, 1.2, .28, 3200)


# ------------------------------------------------------------------ Take a Body

def body_taken():
    """A stream of thought pours into it. The voice in there is yours now."""
    out = silence(2.2)
    pour = wind(1.0, (0, 2600), (.9, 420), (1.0, 380), wide=.4) * hill(1.0, .7, 1, 2)
    put(out, pour, 0, .7)
    put(out, whispers(.85, 5, 8), 0, .5)
    put(out, gulp(420, 120), .82, 1.1)
    put(out, inside(heartbeat(.7, 60, .18), .5), .95, .7)
    put(out, spoken('E4 .7 a', 'alto', .5, effort=.8, release=.03, breathy=.15), .55, .5)                       # it was going to say something
    put(out, sing('E3 .9 aM, D3 .6 Ma', 'tenor', .8, effort=.35, size=.92, attack=.03, release=.3, breathy=.1), 1.0, 1)
    put(out, rung(sing('E2 .9 aM, D2 .6 Ma', 'bass', .8, effort=.4, attack=.03, release=.3), 29, .5), 1.0, .6)
    return room(out, 1.0, .26, 2600)


def body_left():
    """Let go of, like a coat."""
    out = silence(1.7)
    put(out, breath(.55, False), 0, .7)
    put(out, bent(wind(.7, (0, 420), (.7, 2300), wide=.4) * hill(.7, .35), line(.7, (0, 0), (.7, 2))), .05, .6)
    put(out, sing('D3 .3 M, A3 .7 a', 'tenor', 1, effort=.2, breathy=.3, attack=.05, release=.4), .06, .5)
    put(out, through(noise(.4, 150, 3000), (380, 160, 1), (1200, 400, .4)) * hill(.4, .25, 1, 1.6), .5, .6)
    put(out, thud(68, 420, .35), .68, .8)
    return room(out, 1.0, .26, 2600)


# ------------------------------------------------------------------ Sequence 0

def creed():
    """Tablets are set down, one on every side. From now on this is what people believe."""
    out = silence(4.0)
    for i, at in enumerate((0, .28, .56, .84)):
        put(out, hard(thud(62 - 5 * i, 520, .45), 2.6), at, .8 + .1 * i)
        put(out, grind(.18, (0, 40), (.18, 10)), at, .5)
        put(out, anvil(190 + 20 * i, .4, 9), at, .12)
    text = ('{0} .7 ke, {0} .35 do, {1} .9 na, {0} .45 vo, {2} 2.2 raM')
    for who, note, n, gain in (('bass', 'D2', 7, 1), ('bass', 'A2', 6, .8), ('tenor', 'D3', 7, .9), ('tenor', 'A3', 5, .6), ('alto', 'D4', 5, .5)):
        base = kit.midi(note)
        put(out, choir(clearly(kit.score(text.format(base, base + 3, base), .3)), who, count=n, effort=.75, attack=.02, release=.16, vibrato=.1, glide=.06, teeth=1.3), 1.12, gain)
    put(out, bell('D3', 2.6, .8, .1), 1.12, .6)
    put(out, bell('D2', 2.6, .8, .1), 1.12, .6)
    put(out, brass('D2', 1.1, .7, 3, .05, .5), 1.84, .4)
    return room(out, 2.6, .3, 2600)


def creed_ends():
    """And now they do not."""
    out = silence(2.4)
    put(out, bent(held(('D3', 'A3', 'D4'), ('bass', 'tenor', 'alto'), 1.0, 'aM', 4, effort=.4, attack=.05, release=.5), line(1.5, (0, 0), (1.5, -4))), 0, .8)
    for at, low in ((0, 300), (.22, 420), (.4, 520), (.55, 650)):
        put(out, crack(.3, low), at, .7)
        put(out, thud(72, 400, .3), at + .05, .4)
    put(out, crumbs(1.3, 80, 400, 3200, .02, .5), .15, .9)
    put(out, bell('D3', 1.6, 1.8, .5), 0, .3)
    return room(out, 1.8, .34, 2200)


def sky_door():
    """There is a door in the sky. At 1.6 s it is no longer shut."""
    out = silence(5.6)
    put(out, sub(line(5.0, (0, 24), (1.6, 38), (5.0, 30)), 5.0, .5, 1.8, .9, 2.4), 0, .8)
    for at, f in ((0, 92), (.5, 78), (1.0, 66)):                                                              # three bolts
        put(out, anvil(f, 1.6, 3.5), at, .9)
        put(out, hard(thud(40, 340, .9), 2.6), at, .9)
    put(out, grind(2.6, (0, 7), (1.2, 24), (2.6, 6), stone=((95, 30, 1), (210, 60, .9), (450, 120, .6), (1100, 300, .25))) * hill(2.6, .45, .8, 1.4), 1.3, .9)
    put(out, bent(strings('D2', 2.6, 5, bright=.9, vibrato=0), line(2.6, (0, -5), (1.2, 2), (2.6, -1))) * hill(2.6, .4), 1.35, .5)
    put(out, hard(boom(30, 3.2, 1.3) + .7 * noise(3.2, 40, 500) * dies(3.2, 1.6, .02), 2.6), 1.6, 1.2)
    for i, (note, who, gain) in enumerate((('D1', 'bass', 1), ('A1', 'bass', 1), ('D2', 'bass', .9), ('Ab2', 'bass', .8), ('D3', 'tenor', .7), ('G3', 'tenor', .6), ('C#4', 'alto', .5), ('A4', 'alto', .35), ('Eb5', 'soprano', .3), ('B5', 'soprano', .16))):
        one = choir(f'{note} 2.9 oa', who, 1, 4, effort=.7, attack=.5, release=1.0, vibrato=.12)
        put(out, bent(one, line(len(one) / SR, (0, 0), (1.5, 0), (3.6, -.7 if i % 2 else .7))), 1.6 + .04 * i, gain)
    put(out, tone(crowd(2.0, 7, pitch=('D2', 'A3'), effort=.7), (100, 0), (900, 0), (3000, -12)), 2.4, .5)
    return room(out, 3.4, .5, 1900)


def raving(n):
    """Sentence n of five. The sky speaks, the ground answers; each has more throats in it than the last, and they stand lower."""
    text = ('{0} .5 do, {1} .3 ra, {0} .35 ne, {2} 1.5 goM', '{0} .4 ge, {1} .45 mo, {2} .3 ti, {0} .3 ra, {1} 1.4 noa', '{1} .5 ha, {0} .3 ze, {1} .4 ro, {3} .5 tu, {2} 1.5 daM',
            '{0} .3 ko, {0} .3 ko, {1} .4 vre, {3} .6 na, {1} .35 to, {0} 1.4 roa', '{3} .55 ha, {1} .4 no, {3} .5 ga, {0} .4 dre, {2} 2.4 dooM'.replace('doo', 'do'))[n]
    base = kit.midi(('D2', 'D2', 'Eb2', 'E2', 'D2')[n])
    out = silence((3.4, 3.5, 3.7, 3.9, 4.6)[n])
    parts = [('bass', 0, .74, 1), ('bass', 7, .82, .8), ('tenor', 12, 1, .7), ('bass', 6, .9, .6), ('tenor', 18, 1, .55), ('alto', 25, 1.05, .45), ('alto', 30, 1.1, .4), ('soprano', 37, 1.1, .28)][:4 + n]
    whole = np.zeros(len(out))
    for i, (who, up, size, gain) in enumerate(parts):
        b = base + up
        notes = clearly(kit.score(text.format(b, b + 1, b - 2, b + 5), .5), .66)
        put(whole, choir(notes, who, count=3, size=size, effort=.7 + .07 * n, attack=.015, release=.06, vibrato=0, scoop=1.2, glide=.07, late=.016, spread=.18, teeth=1.3), .016 * i, gain)
    whole = hard(whole + (.12 + .09 * n) * rung(whole, 41 + 9 * n), 1.4 + .35 * n)
    put(out, whole, .06, 1.0)
    put(out, hard(boom(34, 2.6, 1.8) + .6 * noise(2.6, 40, 450) * dies(2.6, 2.4), 2.4), 0, .5 + .15 * n)
    for k in range(3):                                                                                       # and comes back from the ground, ring after ring
        put(out, tone(whole, (100, 0), (500, 0), (1500, -14), (5000, -36)), .5 * (k + 1), .12 * .65 ** k)
    put(out, whispers(1.8, 3 + n, 6), .8, .10 + .04 * n)
    if n == 4:
        put(out, bell('D2', 3.6, .6, .1), .99, .7)                                                              # on its last syllable
        put(out, hard(boom(29, 2.6, 1.5), 2.6), .99, 1)
        put(out, cymbal(2.4, 1.6, low=1500), .99, .4)
    return room(out, 2.6, .2, 1900 + 150 * n)


def ravings_takes():
    """The last word, and it is about you."""
    out = silence(2.0)
    put(out, back(whispers(.45, 6, 8)), 0, .6)
    for who, note, size in (('bass', 'D2', .75), ('tenor', 'Ab2', .9), ('tenor', 'D3', 1.05), ('alto', 'C#4', 1.1)):
        put(out, spoken(f'{note} 1.0 dou', who, .8, effort=.9, size=size, attack=.01, release=.25), .4, .9)
    put(out, hard(thud(46, 700, .9), 2.8), .4, 1.1)
    put(out, crack(.3, 400), .4, .7)
    put(out, opening(noise(.9, 200, 7000) * dies(.9, 4, .01), (0, 6000), (.9, 250)), .42, .6)
    return room(hard(out, 1.4), 1.5, .3, 2200)


def ravings_ends():
    """The door shuts (1.4 s). It has never been so quiet."""
    out = silence(4.0)
    put(out, led(tone(crowd(1.2, 6, pitch=('D2', 'A3'), effort=.6), (100, 0), (900, 0), (3000, -12)), (0, 1), (1.2, .4), (1.35, 0)), 0, .8)
    put(out, held(('D2', 'A2', 'D3'), ('bass', 'bass', 'tenor'), 1.1, 'ao', 4, effort=.5, attack=.1, release=.2), 0, .7)
    put(out, grind(1.4, (0, 8), (1.4, 26), stone=((95, 30, 1), (210, 60, .9), (450, 120, .6), (1100, 300, .25))) * hill(1.4, .85), 0, .8)
    put(out, hard(thud(36, 380, 2.0) + boom(31, 2.0, 1.8), 2.8), 1.4, 1.5)
    put(out, anvil(82, 2.2, 2.6), 1.4, .8)
    put(out, bowl('D4', 2.4, .3), 1.7, .16)                                                                   # what is left in the ears
    return room(opening(out, (0, 6000), (1.3, 2600), (1.6, 900), (4.0, 400)), 3.0, .45, 1500)


def remains():
    """They are dead. Someone goes on talking."""
    out = silence(3.3)
    put(out, thud(58, 380, .6), 0, .6)
    put(out, breath(.8, False), .05, .5)
    body = spoken('D3 .5 no, F3 .4 re, E3 .5 ma, D3 1.6 naM', 'tenor', .42, effort=.4, breathy=.15, release=.5)
    put(out, opening(body, (0, 900), (1.2, 7000)), .55, .8)                                                    # first from in there, then from everywhere
    put(out, spoken('D4 .5 no, F4 .4 re, E4 .5 ma, D4 1.6 naM', 'alto', .42, whisper=.6, breathy=.2, release=.5), .58, .7)
    for i, at in enumerate((.6, 1.1, 1.6)):
        put(out, drop(420 - 40 * i, .5), at, .35)
        put(out, bowl(('D5', 'A4', 'D4')[i], 1.4, .02), at, .22)
    put(out, whispers(1.8, 3, 5), 1.0, .3)
    return room(out, 2.5, .46, 2800)


def returns():
    """Remembered so well that they are standing there."""
    out = silence(2.9)
    grows = back(choir('D3 1.3 oa', 'tenor', 1, 5, effort=.45, attack=.03, release=.5))[-int(SR * 1.3):]
    put(out, rising(grows, 0), 0, .9)
    put(out, rising(whispers(1.1, 5, 7), .1, 1), .1, .35)
    for at, loud in ((0, .35), (.45, .55), (.88, .8), (1.3, 1.1)):
        put(out, heartbeat(.8, 54, .19), at, loud)
    put(out, breath(.36, True), .95, .7)
    for note, who, gain in (('D3', 'bass', .8), ('A3', 'tenor', .8), ('D4', 'tenor', .6), ('F#4', 'alto', .6), ('A4', 'alto', .4)):
        put(out, choir(f'{note} 1.0 a', who, 1, 5, effort=.5, attack=.03, release=.6), 1.32, gain)
    for i, note in enumerate(('D5', 'A5', 'D6', 'F#6')):
        put(out, glass(note, 1.3, 3.5), 1.34 + .05 * i, .16)
    return room(out, 1.9, .36, 3600)


SOUNDS = {
    'letter_folds': (letter_folds,), 'letter_flies': several(letter_flies, 2), 'letter_opens': (letter_opens,), **{f'letter_{i}': (globals()[f'letter_{i}'],) for i in range(1, 11)}, 'aspect': (aspect,),
    'name_gathers': (name_gathers,), 'name': (name,), 'name_echo': (name_echo,), 'listens': (listens,), 'heart': (heart,), 'heart_mouth': several(heart_mouth, 3), 'out_of_heart': (out_of_heart,),
    'body_taken': (body_taken,), 'body_left': (body_left,), 'creed': (creed,), 'creed_ends': (creed_ends,), 'sky_door': (sky_door,),
    **{f'ravings_{i + 1}': (lambda i=i: raving(i),) for i in range(5)}, 'ravings_takes': (ravings_takes,), 'ravings_ends': (ravings_ends,), 'remains': (remains,), 'returns': (returns,),
}

SUBTITLES = {
    'letter_folds': 'Someone is folded into a letter', 'letter_flies': 'A letter flies', 'letter_opens': 'A seal breaks', 'letter_1': 'It happens again', 'letter_2': 'Something grows and cries',
    'letter_3': 'Roots creak, voices sigh', 'letter_4': 'Mist shifts', 'letter_5': 'Something bites', 'letter_6': 'A star goes off', 'letter_7': 'Something decays', 'letter_8': 'Space is folded',
    'letter_9': 'A thread of fate snaps', 'letter_10': 'Ravings knock from within', 'aspect': 'Another mind thinks here', 'name_gathers': 'Everything leans in', 'name': 'A name nobody should hear',
    'name_echo': 'The echo of a name', 'listens': 'Something vast listens', 'heart': 'A voice in every heart', 'heart_mouth': 'A heart speaks', 'out_of_heart': 'Someone steps out of a heart',
    'body_taken': 'A body is taken', 'body_left': 'A body is let go', 'creed': 'A creed is proclaimed', 'creed_ends': 'A creed crumbles', 'sky_door': 'A door opens in the sky',
    'ravings_1': 'The sky speaks', 'ravings_2': 'The sky speaks on', 'ravings_3': 'The sky raves', 'ravings_4': 'The sky screams', 'ravings_5': 'The last word', 'ravings_takes': 'Someone hears the end',
    'ravings_ends': 'The door in the sky shuts', 'remains': 'A voice remains', 'returns': 'Someone is remembered back',
}

QUIET = {'letter_folds': 1.5, 'letter_flies': 5, 'letter_opens': .5, 'name_echo': 4, 'heart_mouth': 5.5, 'body_left': 1.5, 'creed_ends': 1, 'remains': 1.5, 'listens': 0, 'name_gathers': .5, 'ravings_1': .5}
LOUD = {'letter_6': 1.5, 'name': 2, 'creed': 1, 'sky_door': 2, 'ravings_2': .5, 'ravings_3': 1, 'ravings_4': 1.5, 'ravings_5': 2.5, 'ravings_ends': .5, 'heart': 1, 'ravings_takes': 1}
FAR = {'heart': 64, 'name': 32, 'creed': 48, 'sky_door': 128, 'ravings_1': 128, 'ravings_2': 128, 'ravings_3': 128, 'ravings_4': 128, 'ravings_5': 128, 'ravings_ends': 128}
