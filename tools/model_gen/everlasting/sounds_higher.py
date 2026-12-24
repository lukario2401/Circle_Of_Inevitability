"""Sounds of keys 5 and 6 of the Everlasting Pathway and of its Mythical Forms (EverlastingFxHigher). Made by sounds.py: run that.

Living Secrets are small animals that live in a chest: one hears them from outside, dulled, and clearly only when they wake. The
philosophical world is dry stone, a clock and a question; its doctrines take something away from the sound itself (Materialism
the room, Zeno the end, Nihilism everything). The Mythical Forms are what a voice wears.
Moments that meet something on screen (EverlastingFxSecrets, EverlastingFxDoctrines, EverlastingFxForms); change both together:
wakes_lead .35, wakes_tin .8 to .9, wakes_bronze 1.2, wakes_iron .45, wakes_mixed .5 and .9, wakes_silver 2.05, wakes_gold .6, wakes_formless
1.5 and 2.55, black_book .5 and 2.2, open_secret .5, question_stone 1.3, question_lost .6, thought_body 1.3, materialism .45, expelled .25,
stoicism .8, stoicism_due .6, form_4 .5, form_3 .85, form_0 .2 and every .25 after it, then 1.7 (all in seconds).
"""
import math

import numpy as np

import sound_kit as kit
from sound_kit import (SR, TAU, anvil, axis, back, bell, bent, boom, bowl, brass, breath, bubbles, chance, choir, crack, crease, crumbs, cymbal, dies, drop, even,
                       glass, grind, hard, heartbeat, hill, line, moving, music_box, noise, opening, pages, pick, pluck, put, room, rubbed, rung, rustle, shape,
                       silence, sing, smooth, sub, swish, through, thud, tone, tongue, whispers, wood)
from sounds import SCALE, crowd, held, hush, led, quill_stroke, rising, several, spoken


def inside(sound, much=1.0, top=520):
    """Heard through a chest."""
    return tone(sound, (100, 3), (top, 0), (top * 2.2, -14 * much), (top * 6, -30 * much))


def gulp(low=190, high=420):
    t = axis(.2)
    out = np.sin(TAU * np.cumsum(low + (high - low) * (t / .2) ** 1.8) / SR) * hill(.2, .3, .6, 1.4)
    return out + .3 * bubbles(.2, 5, 300, 900)


# ------------------------------------------------------------------ key 5: living Secrets

def secret_planted():
    """A word, very softly; it curls up; it slips in; and something begins."""
    out = silence(1.7)
    put(out, spoken('E4 .8 psi, C4 .9 la', 'alto', .2, whisper=.8, breathy=.25, effort=.3, teeth=1.3), 0, 1.1)
    curl = np.sin(TAU * np.cumsum(line(.42, (0, 900), (.42, 2300)) * (1 + .12 * np.sin(TAU * line(.42, (0, 9), (.42, 26)) * axis(.42)))) / SR) * hill(.42, .5)
    put(out, curl, .3, .28)
    put(out, gulp(), .72, .85)
    put(out, inside(heartbeat(.7, 82, .16)), .95, .6)
    put(out, inside(sing('A4 .35 Mi', 'soprano', 1, effort=.2, release=.1)), 1.05, .35)
    return room(out, .8, .22, 2600)


def secret_lives(i):
    """Something small is awake in there."""
    out = silence(1.4)
    first, second = ((96, 100), (104, 92), (88, 97))[i]
    put(out, inside(heartbeat(.6, first, .13)), 0, .8)
    put(out, inside(heartbeat(.6, second, .13)), (.5, .44, .56)[i], .6)
    says = ('E5 .3 Mi, G5 .25 iM, D5 .3 iu', 'G5 .2 mi, E5 .2 mi, A5 .45 iu', 'D5 .5 iM, C5 .4 Mu')[i]
    put(out, tone(sing(says, 'soprano', 1, effort=.25, attack=.03, release=.12, vibrato=.5, rate=9, breathy=.2), (200, 0), (900, 0), (2400, -8)), .1, .7)
    put(out, tone(pages(.5, 20, 32), (300, 0), (1500, 0), (5000, -10)), (.3, .6, .05)[i], .25)
    return room(out, .7, .25, 1900)


def secret_ripe():
    """It has grown, and it knows where it is."""
    out = silence(1.9)
    for at, loud in ((0, .8), (.42, 1)):
        put(out, inside(heartbeat(.8, 64, .17), .7), at, loud)
    purr = kit.throat(line(1.1, (0, 52), (.7, 70), (1.1, 58)), .8)[0] * hill(1.1, .55) * .3
    put(out, through(purr, (330, 90, 1), (820, 160, .7), (1900, 300, .3)), .25, .5)
    put(out, sing('A3 .5 Mo, E4 .9 oa', 'alto', 1, effort=.45, attack=.12, release=.3, breathy=.16), .1, .7)
    put(out, crack(.3, 700), .62, .28)
    put(out, whispers(.7, 3, 7), .7, .3)
    return room(out, 1.0, .28, 2600)


def secret_acts(i):
    """It bites, it tugs, it says something, it scratches."""
    out = silence(.55)
    if i == 0:
        put(out, inside(crack(.12, 600), .4, 900), 0, 1)
        put(out, wood(480, .1), .05, .35)
        put(out, inside(crumbs(.25, 16, 500, 2600), .3), .06, .7)
    elif i == 1:
        put(out, bent(pluck('A2', .5, .6, .1, decay=3), line(.5, (0, 5), (.12, -1), (.5, -3))), 0, 1.1)
        put(out, inside(swish(.2, 200, 1800, .4)), 0, .5)
    elif i == 2:
        put(out, inside(spoken('F3 .8 ge, D3 .9 so', 'tenor', .16, whisper=.5, breathy=.2), .5, 1100), 0, 1.4)
        put(out, inside(heartbeat(.45, 90, .12)), 0, .3)
    else:
        for k in range(4):
            put(out, inside(quill_stroke(.05, 1200, 110), .3, 2400), .07 * k, 1 - .15 * k)
        put(out, inside(sing('C6 .12 i, A5 .1 i', 'soprano', 1, effort=.4, attack=.01, release=.05), .5, 1500), .12, .5)
    return room(out, .4, .18, 2000)


def wakes_lead():
    """The toad comes down at 0.35 s, and nothing else has room. It stays sitting, and says so (1.3 s)."""
    out = silence(2.5)

    def croak(seconds, low, high):
        t = axis(seconds)
        raw = kit.throat(line(seconds, (0, low), (seconds * .65, high), (seconds, low - 4)), .95)[0] * (.35 + .65 * (np.sin(TAU * 21 * t) > -.2)) * hill(seconds, .6)
        return through(raw, (260, 70, 1), (610, 120, .8), (1500, 300, .3))
    put(out, croak(.36, 48, 66), 0, .6)
    put(out, swish(.34, 1600, 250, .9), 0, .5)
    for i in range(6):
        put(out, anvil(chance(600, 1000), .2, 20), .06 + .045 * i, .12)
    put(out, hard(put(thud(40, 360, 1.3), boom(33, 1.3, 3), 0), 2.6), .35, 1.3)
    put(out, bell('C3', 1.5, 1.4, .4), .35, .5)
    put(out, grind(.9, (0, 60), (.9, 12)), .39, .4)
    put(out, spoken('C3 .5 go, C2 1.4 u', 'bass', .3, effort=.6, size=.8, release=.4), .33, .9)
    put(out, croak(.62, 40, 56), 1.3, .85)
    return room(out, 1.4, .3, 1700)


def wakes_tin():
    """The moth opens the face on its wings, and it is the right face."""
    out = silence(2.5)
    put(out, sing('G5 .5 la, E5 .5 a, F5 .35 a, B4 1.4 au', 'soprano', .5, effort=.4, vibrato=.45, attack=.05, release=.5, breathy=.14, scoop=.8), 0, 1)
    put(out, sing('E5 .5 la, C5 .5 a, D5 .35 a, G4 1.4 au', 'alto', .5, effort=.3, vibrato=.35, attack=.05, release=.5, breathy=.16), .03, .6)
    put(out, tone(pages(1.3, 9, 24, 900), (300, 0), (2200, 0), (7000, -9)), .1, .35)
    for note, at in (('C5', .9), ('G4', .95), ('E4', 1.0), ('B5', 1.06)):
        put(out, bell(note, 1.4, 1.5, .5, False), at, .3)
    for at in (.95, 1.45):
        put(out, heartbeat(.7, 58, .2), at, .6 if at < 1 else .35)
    return room(out, 1.7, .36, 3600)


def wakes_bronze():
    """The owl has weighed it. The scales tip, and the sentence falls (1.2 s)."""
    out = silence(2.8)
    for at, long in ((0, .16), (.24, .5)):
        put(out, sing(f'D4 {long} hu', 'tenor', 1, effort=.12, vibrato=.1, attack=.04, release=.1, breathy=.2, scoop=-1), at, .9)
    for i, at in enumerate((.45, .62, .76)):                                                                  # chains, and a pan going down
        put(out, anvil(1240 - 130 * i, .3, 14), at, .16)
    for at, loud in ((.98, .6), (1.2, 1.1)):
        put(out, hard(thud(70, 900, .35), 2.6), at, loud)
        put(out, wood(290, .25), at, .8 * loud)
    put(out, bell('G2', 1.5, .8, .1), 1.2, .8)
    put(out, held(('G2', 'D3', 'G3', 'Bb3'), ('bass', 'bass', 'tenor', 'tenor'), .8, 'o', 5, effort=.8, attack=.015, release=.35), 1.2, .9)
    put(out, brass('G2', .9, .9, 3, .02, .3), 1.2, .5)
    return room(out, 1.8, .34, 2400)


def wakes_iron():
    """The magpie goes through its head at 0.45 s, has the word in its beak, and is gone."""
    out = silence(1.5)
    for i in range(7):
        at = .055 * i + (.03 if i > 3 else 0)
        put(out, through(noise(.045, 900, 7500) * dies(.045, 45, .002) + .5 * kit.throat(np.full(int(SR * .045), 620 - 14 * i), .9)[0][:int(SR * .045)] * dies(.045, 40, .002), (1500, 300, 1), (3100, 500, .8)), at, .75)
    put(out, back(spoken('E4 .6 ka, G4 .5 ri, D4 .8 to', 'alto', .17, effort=.7)), .3, .8)
    put(out, swish(.5, 1200, 9000, .3), .33, .7)
    for i in range(8):
        put(out, glass(kit.midi(('A6', 'D6', 'F6', 'E6', 'C7', 'A6', 'E7', 'D7')[i]), .4, 11), .46 + .05 * i, .2)
    put(out, anvil(1900, .5, 9), .9, .15)
    return room(out, .8, .22, 5000)


def wakes_mixed():
    """The beetle has mandibles for this. They shut at 0.5 and at 0.9 s."""
    out = silence(2.0)
    for i in range(5):
        put(out, anvil(1500 + 120 * i, .12, 30), .06 * i, .25)
        put(out, wood(900, .05), .06 * i, .25)
    for at, loud in ((.5, 1), (.9, 1.3)):                                                                     # the jaws shut twice
        put(out, noise(.35, 2200, 11000) * hill(.35, .3, 2.5, 1.5), at - .1, .4 * loud)
        put(out, hard(thud(64, 800, .35), 3), at, .9 * loud)
        put(out, crack(.18, 500), at, .5 * loud)
        put(out, anvil(840, .7, 8), at, .35 * loud)
        put(out, bubbles(.25, 12, 250, 800), at + .03, .3)
    put(out, spoken('F3 .5 gra, E3 1.6 a', 'tenor', .3, effort=1, size=.9, attack=.01, release=.12), .86, .8)
    put(out, spoken('F2 .5 gra, E2 1.6 a', 'bass', .3, effort=1, size=.85, attack=.01, release=.12), .86, .8)
    return room(hard(out, 1.4), .9, .22, 3000)


def wakes_silver():
    """A tune runs down while the fish swims round. It takes them whole (1.8 s), and an eye shuts over it (2.05 s)."""
    out = silence(3.3)
    put(out, bubbles(.8, 18, 260, 900, .06), 0, .5)
    put(out, drop(520, .5), .03, .5)
    at = .15
    for i, note in enumerate(('E6', 'C6', 'A5', 'B5', 'F5', 'E5')):
        put(out, bent(music_box(note, 1.4), line(1.4, (0, -.12 * i), (1.4, -.35 * i - .2))), at, .6)
        at += .15 + .045 * i
    put(out, sing('A4 1.5 M, E4 1.9 Mu', 'alto', .5, effort=.15, breathy=.2, attack=.2, release=.4, vibrato=.15), .1, .8)
    put(out, bent(sing('A3 1.9 u', 'tenor', 1, effort=.15, breathy=.2, attack=.3, release=.3), line(2.05, (0, 0), (2.05, -3))), .1, .4)
    out = opening(out, (0, 5000), (1.5, 2400), (2.0, 420), (3.3, 300))
    put(out, gulp(330, 130), 1.8, 1.0)
    put(out, bubbles(.35, 14, 180, 520, .06), 1.88, .5)
    put(out, bowl('F3', 1.2, .01), 2.05, .8)
    put(out, bowl('C4', 1.1, .01), 2.07, .35)
    put(out, breath(1.0, False), 2.12, .32)
    return room(out, 1.6, .38, 2600)


def wakes_gold():
    """There is a second sun, and it was in there all the time."""
    out = silence(2.3)
    put(out, rising(noise(.6, 400, 9000), 0, 2.4), 0, .5)
    put(out, sing('C5 .3 a, G5 .32 a', 'soprano', 1, effort=.6, attack=.1, release=.03), 0, .4)
    put(out, noise(1.5, 900, 13000) * dies(1.5, 3.4, .004), .6, .55)
    put(out, hard(boom(50, 1.2, 4) + noise(1.2, 60, 900) * dies(1.2, 6), 2), .6, .9)
    put(out, held(('C3', 'G3', 'E4', 'G4', 'C5', 'E5'), ('bass', 'tenor', 'tenor', 'alto', 'soprano', 'soprano'), 1.0, 'a', 4, effort=.7, attack=.012, release=.45), .6, .8)
    put(out, crumbs(1.3, 90, 2500, 9000, .008, .5), .65, .6)                                                   # it burns
    for i, note in enumerate(('E6', 'G6', 'C7')):
        put(out, glass(note, 1.3, 4), .6 + .04 * i, .2)
    return room(out, 1.5, .3, 6000)


def wakes_formless():
    """The door stands there, and opens; something that was talking behind it looks out (1.5 s) and breathes in; at 2.55 s it slams."""
    out = silence(3.4)
    put(out, led(tone(crowd(1.45, 4, pitch=('A1', 'E3'), effort=.5), (100, 0), (600, 0), (1800, -16)), (0, .35), (.7, .5), (1.45, 1)), 0, .75)
    put(out, grind(.85, (0, 9), (.55, 34), (.85, 16), stone=((410, 60, 1), (930, 110, .8), (1750, 240, .5))) * hill(.85, .6), .6, .45)
    word = np.zeros(int(SR * 1.4))
    for i, (note, who) in enumerate((('B1', 'bass'), ('F2', 'bass'), ('Bb2', 'bass'), ('E3', 'tenor'), ('A3', 'tenor'), ('Eb4', 'alto'), ('G#4', 'alto'), ('D5', 'soprano'))):
        one = choir(f'{note} 1.0 a', who, 1, 3, effort=.75, attack=.012, release=.25, scoop=0)
        put(word, bent(one, line(len(one) / SR, (0, 0), (1.2, 1.8 if i % 2 else -1.8))), 0, 1 if i < 6 else .6)
    word = hard(word + .45 * rung(word, line(1.4, (0, 58), (1.4, 91))), 1.6)
    put(out, word, 1.5, .7)
    put(out, sub(line(1.05, (0, 58), (1.05, 34)), 1.05, .005, .1, 2, 2.5), 1.5, .8)
    put(out, rising(noise(1.0, 300, 6000), 0, 2), 1.5, .5)                                                    # it draws things in
    out = hush(room(out, 1.0, .2, 1800), 2.5)
    end = put(silence(.85), hard(thud(46, 900, .8), 3), 0, 1.5)
    put(end, noise(.12, 300, 5000) * dies(.12, 40), 0, 1.2)
    put(end, wood(190, .4), 0, 1.3)
    put(end, crack(.2, 300), 0, .7)
    return put(out, room(1.1 * hard(end, 3.2), .9, .2, 1500), 2.55)


def secret_leaps():
    """Out of a dead chest and into a warm one."""
    out = silence(1.3)
    put(out, gulp(420, 170), 0, .7)
    put(out, pages(.55, 34, 22, 900), .1, .8)
    put(out, bent(swish(.6, 500, 5000, .6), line(.6, (0, -3), (.35, 4), (.6, -2))), .08, .55)
    put(out, sing('C5 .1 i, G5 .16 i', 'soprano', 1, effort=.4, attack=.01, release=.08), .16, .35)
    put(out, gulp(200, 460), .66, .9)
    put(out, inside(heartbeat(.5, 92, .13)), .82, .6)
    return room(out, .6, .2, 3400)


def secret_gone():
    """It was never very strong. A husk, a sigh."""
    out = silence(1.3)
    put(out, crumbs(.8, 60, 900, 5200, .012, .5), 0, .9)
    put(out, rustle(.5, 30, 1800), .02, .5)
    put(out, sing('D5 .9 iu', 'soprano', 1, effort=.15, breathy=.3, attack=.05, release=.4, scoop=-1, whisper=.3), .05, .6)
    put(out, bent(glass('A5', .9, 4), line(.9, (0, 0), (.9, -5))), .04, .3)
    return room(out, .9, .3, 3000)


def share():
    """Two who hum beside each other, and then it is one note."""
    out = silence(2.1)
    one = sing('D4 2 Mo', 'tenor', 1, 2.3, effort=.25, attack=.12, release=.45, vibrato=.1, breathy=.1)
    two = sing('D4 2 Mo', 'alto', 1, 2.3, effort=.25, attack=.12, release=.45, vibrato=.1, breathy=.1)
    put(out, bent(one, line(len(one) / SR, (0, -2), (.4, -1.8), (1.0, 0))), 0, 1)
    put(out, bent(two, line(len(two) / SR, (0, 2), (.4, 1.6), (1.0, 0))), 0, .9)
    put(out, bowl('D4', 1.1, .01), 1.0, .5)
    put(out, bowl('A4', 1.1, .01), 1.02, .25)
    put(out, whispers(.9, 2, 6), .15, .16)
    for i, note in enumerate(('A5', 'D6', 'F#6')):
        put(out, glass(note, 1.0, 4), 1.0 + .06 * i, .14)
    return room(out, 1.5, .34, 3400)


def black_book():
    """It was written for nobody. It opens at 0.5 s, one reads, and it shuts again at 2.2 s, a little too late."""
    out = silence(3.1)
    put(out, grind(.45, (0, 18), (.45, 40), stone=((300, 60, 1), (700, 110, .8), (1500, 260, .4))) * hill(.45, .5), 0, .6)
    put(out, thud(90, 500, .3), .45, .35)
    put(out, pages(1.4, 8, 30), .5, .55)
    put(out, rising(whispers(1.72, 7, 7, .5)), .46, .9)
    put(out, crowd(1.65, 3, pitch=('E2', 'C3'), effort=.8), .5, .35)
    hush(out, 2.19)
    put(out, hard(thud(56, 800, .7), 2.8), 2.2, 1.2)
    put(out, noise(.12, 300, 5000) * dies(.12, 45), 2.2, .8)
    put(out, noise(.6, 900, 5000) * dies(.6, 9, .02), 2.22, .14)                                              # dust
    return room(out, .9, .22, 2400)


def open_secret():
    """Everybody whispers it, very quickly. Then everybody says it (0.5 s), and it goes round."""
    out = silence(2.9)
    for i in range(3):
        put(out, rising(whispers(.48, 6, 8 + i, .55), .3, 1.4), 0, .5 + .1 * i)
    for note, who in (('D3', 'bass'), ('A3', 'tenor'), ('F4', 'alto'), ('C5', 'soprano')):
        put(out, spoken(f'{note} .7 ha, {kit.midi(note) - 2} 1.5 am', who, .5, effort=.7, attack=.015, release=.4), .5, .8)
        put(out, choir(f'{note} 1.0 a', who, 1, 4, effort=.5, attack=.02, release=.5), .5, .4)
    put(out, boom(48, 1.0, 4), .5, .6)
    put(out, noise(.8, 1500, 9000) * dies(.8, 6, .004), .5, .3)
    for i in range(3):
        put(out, led(whispers(1.1, 4, 6, .5), (0, 1), (1.1, 0)), .95 + .3 * i, .4 - .1 * i)
    return room(out, 1.8, .36, 3200)


# ------------------------------------------------------------------ key 6: the philosophical world

def endless(seconds, up=1, low=55.0, speed=.22):
    """A stair that only goes up: octaves that rise together, the highest fading out while a new lowest fades in."""
    t = axis(seconds)
    out = np.zeros(len(t))
    for i in range(7):
        place = (i + up * speed * t) % 7
        freq = low * 2 ** place
        jump = np.exp(-((place - 3.2) / 1.35) ** 2)
        out += np.sin(TAU * np.cumsum(freq) / SR + i) * jump
    return out / 3


def question():
    """You stand on a stair that comes back to where it began, and somebody has asked you something."""
    out = silence(4.0)
    put(out, bowl('D3', 3.2, .03), 0, .7)
    put(out, grind(.6, (0, 16), (.6, 7)) * hill(.6, .3), 0, .35)
    put(out, endless(3.4) * shape(3.4, .5, 1.2), .1, .28)
    for i in range(6):
        put(out, wood(1180 if i % 2 else 880, .08), .5 + .5 * i, .22 * (1 - .1 * i))
    put(out, spoken('D3 .6 ke, F3 .5 ra, E3 .5 no, G3 .5 vi, C4 1.9 mai', 'tenor', .3, effort=.35, breathy=.14, release=.3), .55, 1.0)
    put(out, spoken('A3 .6 ke, C4 .5 ra, B3 .5 no, D4 .5 vi, G4 1.9 mai', 'alto', .3, whisper=.6, breathy=.2, release=.3), .58, .7)
    return room(out, 2.6, .46, 2400)


def question_moves(i):
    out = silence(.8)
    put(out, grind(.32, (0, 40), (.32, 14)) * hill(.32, .2), 0, .8)
    put(out, wood((1180, 880)[i], .1), 0, .5)
    put(out, wood((880, 1180)[i], .1), .24, .35)
    put(out, thud(76, 420, .25), .02, .5)
    return room(out, .9, .3, 2400)


def question_stone():
    """Marble grows over it, and over what it was about to say."""
    out = silence(2.4)
    put(out, grind(1.38, (0, 70), (1.05, 24), (1.38, 8)) * line(1.38, (0, .3), (1.05, 1), (1.38, 0)), 0, .8)
    for i in range(16):
        put(out, crack(.12, 900) * chance(.2, .5), .05 + 1.18 * (i / 16) ** .7 + chance(0, .03))
    voice = spoken('G3 .5 no, A3 .9 na, A3 1.6 a', 'tenor', .35, effort=.8, release=.02)
    put(out, opening(voice, (0, 6000), (.55, 1800), (1.15, 160)), .05, .9)
    put(out, hard(thud(58, 500, .6), 2.4), 1.3, .9)                                                           # shut
    put(out, bowl('A2', 1.0, .004), 1.3, .4)
    return room(out, 1.2, .3, 2600)


def question_mad():
    """It has understood, and it is funny."""
    out = silence(2.6)
    for i, (who, pitch, size, at, gain) in enumerate((('alto', 'E4', 1, 0, 1), ('tenor', 'B2', .82, .16, .9), ('soprano', 'C5', 1.12, .34, .55), ('alto', 'F4', .9, .55, .6))):
        notes, t0, p = [], 0.0, kit.midi(pitch) + 3
        for k in range(9 - i):
            long = .15 + .012 * k
            notes.append((t0, long * .5, p - .8 * k + kit.bell_curve(.5), 'h' + pick('aaei'), 1.1 - .07 * k))
            t0 += long
        laugh = sing(notes, who, effort=.75, size=size, vibrato=0, attack=.015, release=.05, scoop=-1.5, waver=.3, breathy=.15)
        put(out, laugh, at, gain)
        put(out, rung(bent(laugh, line(len(laugh) / SR, (0, 0), (len(laugh) / SR, 5 - 3 * i))), 67 + 21 * i), at + .05, .35 * gain)
    put(out, back(crowd(1.6, 3, pitch=('A2', 'F3'), effort=.7)), .4, .16)
    return room(out, 1.2, .24, 2800)


def question_lost():
    """It cracks from inside, and there is no sound where one belongs."""
    out = silence(2.4)
    put(out, crack(.5, 400), 0, .9)
    put(out, crack(.4, 700), .22, .6)
    put(out, spoken('E4 .4 a, G4 1.3 ai', 'alto', .27, effort=1, attack=.01, release=.02, waver=.5), .1, .6)
    put(out, held(('B2', 'F3', 'C4', 'E4'), ('bass', 'tenor', 'tenor', 'alto'), .38, 'a', 3, effort=.8, attack=.2, release=.02), .1, .5)
    hush(out, .53)
    burst = opening(noise(1.5, 40, 5000) * dies(1.5, 3.2, .01) + 1.6 * boom(38, 1.5, 2.6), (0, 3200), (.1, 400), (1.5, 110))
    put(out, hard(burst, 2.2), .60, 1.3)
    put(out, rubbed('B5', 1.3, .02, 1.0), .62, .06)
    return room(out, 1.7, .32, 1600)


def thought_body():
    """Thought into being, outline first: a pencil goes round it, and at 1.3 s it is there."""
    out = silence(2.3)
    put(out, quill_stroke(.62, 1500, 55), 0, .45)
    put(out, quill_stroke(.5, 1750, 60), .66, .4)
    put(out, rising(back(choir('A3 1.3 oa', 'tenor', 1, 4, effort=.35, attack=.03, release=.3))[-int(SR * 1.3):], 0), 0, .9)
    put(out, whispers(1.2, 3, 6), .05, .22)
    one = sing('A3 .7 Ma', 'tenor', 1, effort=.35, attack=.02, release=.35, vibrato=.1)
    put(out, one, 1.3, .8)
    put(out, one, 1.319, .7)                                                                                  # there are two of them now
    put(out, bowl('A3', .9, .004), 1.3, .35)
    put(out, thud(80, 400, .25), 1.3, .5)
    return room(out, 1.0, .26, 3000)


def trade_places():
    out = silence(1.0)
    way = swish(.42, 500, 5200, .5)
    put(out, bent(way, line(.42, (0, -7), (.42, 7))), 0, .8)
    put(out, bent(way, line(.42, (0, 7), (.42, -7))), .02, .8)
    put(out, sing('A3 .2 u, E4 .22 a', 'tenor', 1, effort=.35, attack=.02, release=.06, glide=.2), .02, .5)
    put(out, sing('E4 .2 u, A3 .22 a', 'tenor', 1, effort=.35, attack=.02, release=.06, glide=.2), .03, .5)
    for at, note in ((.36, 'A5'), (.43, 'E5')):
        put(out, thud(105, 700, .16), at, .55)
        put(out, glass(note, .5, 9), at, .25)
    return room(out, .7, .22, 3600)


def only_a_thought():
    """It says something, and with every word there is less of it."""
    out = silence(2.6)
    voice = spoken('E3 .7 ma, F3 .6 ne, E3 .7 lo, C3 .6 ra, D3 .7 vo, B2 1.4 na', 'tenor', .32, effort=.55, release=.3) * 1.3

    def thinner(times):
        low = np.interp(times, [0, 1.9], [60, 3400])[:, None]
        return (1 / (1 + (low / np.maximum(kit._BINS[None], 1)) ** 6)).astype(np.float32)
    put(out, moving(voice, thinner) * line(len(voice) / SR, (0, 1), (1.9, .9)), 0, 1)
    for i in range(15):
        put(out, quill_stroke(.028, 2400, 90), .1 + .125 * i, .5 * (1 - i / 18))                                # a dotted line
    put(out, rubbed('B5', 2.3, .8, 1.0), .1, .05)
    return room(out, 1.3, .32, 3800)


def never_there():
    """Rubbed out, blown away, and even the room forgets it (1.0 s)."""
    out = silence(1.7)
    for i, at in enumerate((0, .17, .33, .48)):
        rub = through(noise(.14, 300, 5200), (900, 300, 1), (2300, 700, .6), floor=.1) * hill(.14, .5) * (.6 + .4 * np.sin(TAU * 60 * axis(.14)))
        put(out, rub, at, .9 - .13 * i)
    put(out, sing('A4 .9 au', 'alto', 1, effort=.25, breathy=.2, release=.02) * line(1.0, (0, 1), (.62, .25), (1.0, .1)), 0, .5)
    put(out, breath(.3, False), .64, .5)
    out = room(out, 1.4, .3, 3200)
    out *= 1 - smooth((axis(len(out) / SR) - .97) / .03)
    put(out, wood(1500, .04), 1.02, .12)                                                                      # not quite nothing
    return out[:int(SR * 1.3)]


def materialism():
    """An iron plate is put down on it (0.45 s). There is no room here, only a floor."""
    out = silence(1.7)
    hum = held(('D3', 'A3', 'F4'), ('bass', 'tenor', 'alto'), .45, 'a', 3, effort=.3, attack=.08, release=.01)[:int(SR * .45)]
    put(out, room(hum, .8, .4)[:int(SR * .45)], 0, .4)                                                         # the last echo there will be
    put(out, grind(.44, (0, 14), (.44, 40)) * line(.44, (0, .2), (.44, 1)), 0, .3)
    put(out, hard(thud(66, 900, .45), 3.2), .45, 1.2)
    for f, gain, speed in ((212, .7, 11), (377, .7, 13), (604, .5, 17), (951, .4, 22), (1490, .25, 30)):
        put(out, np.sin(TAU * f * axis(.6)) * dies(.6, speed, .0008), .45, gain * .5)
    put(out, noise(.06, 700, 7000) * dies(.06, 70, .0004), .45, 1)
    for i, at in enumerate((.8, 1.04, 1.28)):                                                                 # a plumb line comes to rest
        put(out, wood(700, .07), at, .3 - .08 * i)
    return out


def fizzle(i):
    """It would have been something."""
    out = silence(.8)
    put(out, bent(sing(('E5 .22 a', 'C5 .22 o')[i], 'soprano', 1, effort=.4, attack=.01, release=.03), line(.33, (0, 0), (.33, -9))), 0, .5)
    t = axis(.5)
    spit = noise(.5, 1200, 9000) * dies(.5, 8, .004) * (np.clip(kit.wander(.5, 60) + .2, 0, 1))
    put(out, spit, .03, 1)
    put(out, noise(.4, 200, 1400) * dies(.4, 13, .006), .03, .45)
    put(out, crumbs(.45, 26, 1200, 5000, .01, .5), .15, .5)
    return room(out, .3, .1, 3000)


def expelled():
    """The world has looked at them, and will not have it: a plate at 0.25 s, and they are elsewhere at 0.45 s."""
    out = silence(1.5)
    put(out, swish(.25, 300, 2600, .95), 0, .7)
    put(out, hard(thud(52, 800, .5), 2.6), .25, 1)
    put(out, crack(.2, 400), .25, .5)
    put(out, bent(noise(.6, 250, 5000) * hill(.6, .15, .8, 1.5), line(.6, (0, 5), (.6, -9))), .26, .8)
    put(out, spoken('A3 .3 ho, E3 1.2 au', 'tenor', .3, effort=.5, breathy=.2, release=.2), .27, .5)
    put(out, thud(70, 500, .3), .47, .6)
    put(out, crumbs(.4, 20, 500, 3000, .015, .5), .5, .5)
    return room(out, .9, .22, 2600)


def zeno():
    """Half the way, and half of the rest, and half of the rest. It does not end; it only gets too small to hear."""
    out = silence(2.6)
    at, step, note = 0.0, .8, 0
    for i in range(9):
        ring = ('A4', 'E5', 'A5', 'C#6', 'E6', 'A6', 'C#7', 'E7', 'A7')[i]
        put(out, bowl(ring, max(.5, 2.0 - .2 * i), .004), at, .8 * .72 ** i)
        put(out, thud(70 + 26 * i, 500, .25), at, .6 * .6 ** i)
        out_ = swish(max(.06, step), 400 + 250 * i, 3000 + 900 * i, .97)
        put(out, out_, at, .26 * .75 ** i)
        at, step = at + step, step / 2
    put(out, sing('A3 .8 u, A3 .4 u, A3 .2 u, A3 .1 u, A3 .6 M', 'alto', 1, effort=.2, breathy=.14, attack=.03, release=.5), 0, .6)
    return room(out, 1.8, .36, 4200)


def zeno_holds(i):
    """It was fast. It is still coming."""
    way = noise(.7, 500 + 200 * i, 7000) * hill(.7, .25, 1.2, 1.0)
    slow = bent(np.concatenate([way, np.zeros(SR)]), line(1.7, (0, 5), (.18, 2), (.55, -16), (1.7, -34)))[:int(SR * 1.2)]
    out = put(silence(1.4), slow, 0, 1)
    tone_ = bent(np.concatenate([glass(('A5', 'E5')[i], 1.2, 2), np.zeros(SR)]), line(2.2, (0, 6), (.2, 0), (.6, -14), (2.2, -30)))[:int(SR * 1.2)]
    put(out, tone_, .02, .5)
    for k in range(4):
        put(out, thud(95 - 12 * k, 400, .2), .1 + .14 * k * (1 + .35 * k), .4 * .7 ** k)
    return room(out, 1.0, .28, 3000)


def stoicism():
    """A calm face is put on (0.8 s). One breath goes out, and that is all there will be."""
    out = silence(2.9)
    put(out, grind(.5, (0, 24), (.5, 10)) * hill(.5, .4), 0, .3)
    put(out, swish(.8, 300, 900, .6), 0, .6)
    put(out, bowl('F3', 2.0, .01), .8, .9)
    put(out, bowl('C4', 1.8, .01), .82, .4)
    put(out, wood(260, .2), .8, .5)
    put(out, breath(1.0, False), .95, .32)
    put(out, held(('F2', 'C3', 'F3'), ('bass', 'bass', 'tenor'), 1.7, 'M', 3, effort=.12, attack=.7, release=.5), .1, .9)
    return room(out, 1.7, .32, 2200)


def stoicism_due():
    """The mask cracks, breaks at 0.6 s, and all of it arrives, one after the other."""
    out = silence(2.5)
    put(out, crack(.35, 700), 0, .35)
    put(out, crack(.3, 600), .28, .5)
    put(out, bowl('F3', .6, .002), 0, .3)
    put(out, crack(.5, 400), .6, 1.0)
    for at, loud in ((.6, .8), (.86, .75), (1.06, .85), (1.21, 1.0), (1.32, 1.15)):
        put(out, hard(thud(60, 700, .35), 2.8), at, loud)
        put(out, noise(.08, 400, 4500) * dies(.08, 60), at, .5 * loud)
    put(out, spoken('E3 .5 ha, C3 1.6 am', 'tenor', .3, effort=.8, breathy=.2, release=.25), 1.31, .8)
    put(out, crumbs(.9, 34, 700, 4200, .014, .5), .62, .5)
    return room(out, 1.0, .24, 2600)


def nihilism():
    """Everything was beautiful a moment ago."""
    whole = held(('C3', 'G3', 'E4', 'B4', 'D5'), ('bass', 'tenor', 'alto', 'alto', 'soprano'), 2.0, 'a', 4, effort=.45, attack=.03, release=.4)
    for i, note in enumerate(('E6', 'B5', 'G6', 'D6', 'C6')):
        put(whole, glass(note, 1.4, 3), .03 + .09 * i, .3)
    put(whole, bell('C4', 2.0, 1, .2, False), 0, .4)
    whole = bent(whole, line(len(whole) / SR, (0, 0), (.4, 0), (2.4, -13)))
    out = opening(whole, (0, 9000), (.3, 6000), (1.1, 700), (2.0, 110))
    out = put(silence(2.8), out * line(len(out) / SR, (0, 1), (1.7, 1), (2.3, .3)), 0, 1)
    put(out, crumbs(1.6, 70, 900, 4200, .016, .7), .5, .45)                                                    # ash
    put(out, breath(1.2, False), .35, .3)
    return room(out, 1.2, .24, 1400)


# ------------------------------------------------------------------ the Mythical Forms

def form_4():
    """The Unfinished Thought: marble closes round them (0.5 s), and what they think leaks out of the cracks."""
    out = put(silence(3.1), crack(.2, 600), 0, .5)
    put(out, grind(.9, (0, 60), (.9, 12)) * hill(.9, .5), 0, .7)
    put(out, hard(thud(46, 420, .9), 2.4), .5, 1)
    for at, low in ((.55, 300), (.8, 500), (1.02, 800), (1.35, 1000)):
        put(out, crack(.45, low), at, .6)
    for note, who, at in (('A3', 'tenor', .6), ('E4', 'alto', .8), ('C5', 'soprano', 1.02), ('F5', 'soprano', 1.35)):   # a voice for every crack
        put(out, choir(f'{note} {2.6 - at} ea', who, 1, 3, effort=.55, attack=.03, release=.5), at, .6)
    put(out, whispers(1.5, 4), 1.0, .3)
    put(out, held(('A1', 'A2'), 'bass', 2.3, 'o', 3, effort=.4, attack=.3, release=.5), .2, .6)
    return room(out, 1.9, .34, 3200)


def form_3():
    """The Envoy: seals, robes of letters, and two great wings of paper."""
    out = silence(3.3)
    for i in range(6):
        put(out, crease(1, .8 + .1 * i), .02 + .1 * i, .5)
    put(out, pages(1.0, 16, 30, 500), .3, .7)
    for at in (.75, 1.3, 1.95):                                                                              # they beat
        put(out, noise(.42, 90, 1500) * hill(.42, .35, 1.4, 1.4), at, .9)
        put(out, pages(.4, 26, 12, 900), at + .03, .5)
    for note, who, gain in (('D3', 'bass', .8), ('A3', 'tenor', .7), ('F#4', 'alto', .6), ('D5', 'soprano', .5), ('A5', 'soprano', .3)):
        put(out, choir(f'{note} 1.8 a', who, 1, 5, effort=.5, attack=.15, release=.6), .85, gain)
    for note, at in (('D4', .85), ('A4', 1.05), ('D5', 1.25)):
        put(out, brass(note, 1.4 - (at - .85), .7, 2, .03, .35), at, .35)
    return room(out, 1.9, .34, 4200)


def slither(seconds, low=240, high=900):
    """Something long, and wet, over something dry."""
    t = axis(seconds)
    wet = bubbles(seconds, int(40 * seconds), low, high, .035)
    drag = through(noise(seconds, 200, 5000), (500, 140, 1), (1300, 300, .6), floor=.04) * (.3 + .7 * np.clip(kit.wander(seconds, 14) + .3, 0, 1))
    return (wet * .7 + drag * .8) * shape(seconds, .05, .15)


def form_2():
    """The Attendant: a black robe, and beneath it nothing that has feet."""
    out = silence(3.4)
    cloth = through(noise(1.4, 200, 4200), (420, 200, 1), (1400, 500, .5), floor=.05) * np.abs(np.sin(TAU * 2.1 * axis(1.4))) ** .6 * hill(1.4, .4)
    put(out, cloth, 0, .8)
    for at, long in ((.4, .8), (.9, .9), (1.5, 1.0)):
        put(out, slither(long), at, .7)
    for who, note, size in (('bass', 'E1', .7), ('bass', 'B1', .75), ('bass', 'F2', .8)):                      # a throat far too large
        put(out, sing(f'{note} 2.4 oa', who, 1, effort=.9, size=size, attack=.5, release=.6, vibrato=0, waver=.2), .3, .8)
    put(out, tongue(1.6, 'tenor', 'E3', 4, .4, effort=.4, whisper=.5), 1.2, .5)
    put(out, sub(41, 2.6, .5, .8, 1.3), .2, .5)
    return room(hard(out, 1.3), 1.7, .32, 2000)


def form_1():
    """Voice of the Heart: three beats, and with each of them there is less of a body and more of a voice."""
    out = silence(3.7)
    for i, at in enumerate((0, .8, 1.6)):
        put(out, opening(heartbeat(.9, 50, .22), (0, 3000 - 1100 * i), (.9, 2000 - 800 * i)), at, 1 - .22 * i)
    for i in range(3):
        put(out, rising(whispers(1.9, 2 + i, 5, .5), .15, 1), .5 + .4 * i, .35)
    put(out, choir('A3 1 M, A3 1.6 ou', 'alto', 1, 6, effort=.15, breathy=.2, attack=.6, release=.7), .3, .7)
    put(out, choir('E3 2.6 u', 'tenor', 1, 6, effort=.15, breathy=.2, attack=.8, release=.7), .3, .6)
    put(out, noise(1.6, 800, 6000) * hill(1.6, .3), 1.5, .14)
    return room(out, 2.4, .5, 2800)


def form_0():
    """Everlasting: seven gates, one after another (0.2 s, then every 0.25 s), and at 1.7 s there is a door instead of a face."""
    out = silence(4.8)
    put(out, bowl('A3', 2.6, .006), 0, .3)
    put(out, noise(.5, 700, 9000) * dies(.5, 9, .003), 0, .12)
    for i, note in enumerate(SCALE):
        put(out, bell(kit.midi(note), 2.6, .8, .2), .2 + .25 * i, .85)
        put(out, bowl(kit.midi(note) + 12, 2.0), .2 + .25 * i, .5)
    put(out, sub(line(4.4, (0, 30), (1.7, 41), (4.4, 38)), 4.4, 1.0, 1.4, 1.1, 2), 0, .7)
    for note, who, gain in (('A1', 'bass', 1), ('E2', 'bass', 1), ('A2', 'bass', .9), ('E3', 'tenor', .8), ('B3', 'tenor', .7), ('D4', 'alto', .6), ('A4', 'alto', .55), ('E5', 'soprano', .4), ('B5', 'soprano', .22)):
        put(out, choir(f'{note} 2.3 oa', who, 1, 5, effort=.7, attack=.06, release=.8), 1.7, gain)
    put(out, hard(boom(36, 2.0, 1.8) + thud(44, 500, 2.0), 2.2), 1.7, 1.2)
    put(out, cymbal(2.4, 1.6), 1.7, .35)
    put(out, rising(noise(1.6, 200, 2500), 0, 2.5), .1, .4)
    return room(out, 2.6, .4, 3200)


def form_ends():
    """What the voice wore falls off it."""
    out = silence(2.1)
    chord = held(('A2', 'E3', 'A3', 'C4'), ('bass', 'tenor', 'tenor', 'alto'), 1.3, 'ao', 4, effort=.4, attack=.02, release=.4)
    put(out, bent(chord, line(len(chord) / SR, (0, 0), (1.6, -7))), 0, .9)
    put(out, noise(.9, 180, 2600) * hill(.9, .15, .8, 1.8), .02, .5)
    put(out, breath(.9, False), .5, .35)
    put(out, thud(62, 400, .4), .62, .4)
    return room(opening(out, (0, 7000), (1.2, 1400), (2.1, 500)), 1.4, .32, 2400)


def form_voice(i):
    """It sinks in, like water into sand. Every second, so softly."""
    out = silence(1.1)
    put(out, sing(('D3 .75 Mo', 'F3 .75 no', 'C3 .75 Mu')[i], 'tenor', 1, effort=.18, breathy=.25, whisper=.25, attack=.15, release=.35), 0, 1)
    put(out, bowl(('D4', 'F4', 'C4')[i], 1.0, .08), 0, .22)
    put(out, whispers(.7, 1, 5, .3), .1, .25)
    return room(out, 1.1, .4, 1900)


def tentacle(i):
    """Out from under the robe, round the waist."""
    out = silence(1.2)
    put(out, bent(swish(.24, 350, 4500, .8), line(.24, (0, -4), (.24, 5 + i))), 0, .9)
    put(out, hard(thud(78, 1000, .25), 2.6), .2, .8)
    put(out, noise(.05, 500, 4500) * dies(.05, 70), .2, .8)
    put(out, slither(.6, 220 + 60 * i, 760), .22, .9)
    put(out, bent(through(noise(.5, 150, 1800), (380, 70, 1), (900, 140, .5)) * hill(.5, .7), line(.5, (0, 0), (.5, 5))), .3, .5)       # it tightens
    return room(out, .6, .18, 2400)


GATES = ('lead', 'tin', 'bronze', 'iron', 'mixed', 'silver', 'gold', 'formless')
SOUNDS = {
    'secret_planted': (secret_planted,), 'secret_lives': several(secret_lives, 3), 'secret_ripe': (secret_ripe,), 'secret_acts': several(secret_acts, 4),
    **{f'wakes_{gate}': (globals()[f'wakes_{gate}'],) for gate in GATES},
    'secret_leaps': (secret_leaps,), 'secret_gone': (secret_gone,), 'share': (share,), 'black_book': (black_book,), 'open_secret': (open_secret,),
    'question': (question,), 'question_moves': several(question_moves, 2), 'question_stone': (question_stone,), 'question_mad': (question_mad,), 'question_lost': (question_lost,),
    'thought_body': (thought_body,), 'trade_places': (trade_places,), 'only_a_thought': (only_a_thought,), 'never_there': (never_there,), 'materialism': (materialism,),
    'fizzle': several(fizzle, 2), 'expelled': (expelled,), 'zeno': (zeno,), 'zeno_holds': several(zeno_holds, 2), 'stoicism': (stoicism,), 'stoicism_due': (stoicism_due,), 'nihilism': (nihilism,),
    'form_4': (form_4,), 'form_3': (form_3,), 'form_2': (form_2,), 'form_1': (form_1,), 'form_0': (form_0,), 'form_ends': (form_ends,), 'form_voice': several(form_voice, 3), 'tentacle': several(tentacle, 2),
}

SUBTITLES = {
    'secret_planted': 'A secret is planted', 'secret_lives': 'A secret stirs', 'secret_ripe': 'A secret has ripened', 'secret_acts': 'A secret gnaws', 'wakes_lead': 'The Weight wakes',
    'wakes_tin': 'The Beloved wakes', 'wakes_bronze': 'The Judge wakes', 'wakes_iron': 'The Thief of Words wakes', 'wakes_mixed': 'The Butcher wakes', 'wakes_silver': 'The Dreamer wakes',
    'wakes_gold': 'The Second Sun wakes', 'wakes_formless': 'The Door opens', 'secret_leaps': 'A secret leaps', 'secret_gone': 'A secret withers', 'share': 'Two minds hum as one',
    'black_book': 'A black book shuts', 'open_secret': 'A secret is said aloud', 'question': 'A question is asked', 'question_moves': 'Stone shifts', 'question_stone': 'Someone turns to stone',
    'question_mad': 'Someone laughs with many mouths', 'question_lost': 'Someone comes apart', 'thought_body': 'Someone is thought into being', 'trade_places': 'Two places are exchanged',
    'only_a_thought': 'Someone grows thin', 'never_there': 'Someone is rubbed out', 'materialism': 'An iron plate comes down', 'fizzle': 'A power fizzles', 'expelled': 'The world throws someone out',
    'zeno': 'Half the way, and half of the rest', 'zeno_holds': 'Something slows down', 'stoicism': 'Someone grows calm', 'stoicism_due': 'A mask cracks', 'nihilism': 'Nothing means anything',
    'form_4': 'Marble cracks and speaks', 'form_3': 'Paper wings spread', 'form_2': 'Something stirs beneath a robe', 'form_1': 'A body becomes a voice', 'form_0': 'Seven gates turn',
    'form_ends': 'A form falls away', 'form_voice': 'A voice seeps in', 'tentacle': 'A tentacle seizes',
}

QUIET = {'secret_planted': 1.5, 'secret_lives': 4, 'secret_ripe': 1.5, 'secret_acts': 5, 'secret_gone': 3, 'secret_leaps': 1.5, 'question_moves': 3, 'fizzle': 3, 'zeno_holds': 3, 'form_voice': 7,
         'only_a_thought': 2, 'never_there': 2, 'trade_places': 1, 'share': 2, 'stoicism': 1.5, 'thought_body': 1}
LOUD = {'form_0': 2, 'form_2': 1, 'form_3': 1, 'form_4': 1, 'wakes_lead': 1, 'wakes_bronze': 1, 'wakes_mixed': 1, 'wakes_gold': 1, 'wakes_formless': 1.5}
FAR = {}
