"""Sounds of key 7 of the Tail Devourer Pathway and of its Sequence 0 (TailDevourerFxHighest). Made by sounds.py: run that.

There is hardly a kitchen left, only the old bronze and a mouth that no longer knows its size. What is eaten here is not a thing, so
what one hears is mostly what is missing afterwards: rule_eaten falls silent where a rule was, and each of the sixteen rules has a sound
of its own (rule_light to rule_disaster), to be played over rule_eaten when the jaws shut and over rule_served when it leaves the mouth.
The Third Layer is one meal in six courses: course_next strikes the bronze, course_1 to course_6 each shut the sky at 0.3 s.
"""
import numpy as np

from belly import *  # noqa: F401,F403
from belly import SR, TAU, kit
from sounds import several, slap
from sounds_higher import hiss_, roar, runs_on, sinew, whirl


# ------------------------------------------------------------------ small and very large things

def shuts(size=5.0, deep=40, loud=1.0):
    """Jaws one cannot see the end of."""
    out = silence(2.4)
    put(out, snap(size, .9, 13), 0, 1.5)
    put(out, both(hard(boom(deep, 1.8, 2.6), 1.8), noise(1.4, 35, 900) * dies(1.4, 4.5, .003) * .8), 0, .9)
    put(out, stones(.8, 9, 70, 380, .6), .06, .4)
    return out * loud


def crickets(seconds, count=3):
    """Night."""
    out = silence(seconds)
    for i in range(count):
        f, at = chance(3900, 4900), chance(0, .15)
        while at < seconds - .16:
            for k in range(3):
                put(out, np.sin(TAU * f * axis(.022)) * hill(.022, .4), at + .036 * k, chance(.5, 1) * (1 if i == 0 else .5))
            at += chance(.24, .42)
    return tone(out, (100, 0), (3000, 0), (6000, -6))


def bird(first=2300):
    """Day."""
    out, at = silence(.7), 0
    for k in range(4):
        d = chance(.06, .12)
        f = first * chance(.85, 1.35)
        sweep = f * (1 + chance(-.25, .35) * axis(d) / d + .05 * np.sin(TAU * 38 * axis(d)))
        put(out, np.sin(TAU * np.cumsum(sweep) / SR) * hill(d, .3), at, chance(.5, 1))
        at += d + chance(.02, .06)
    return out


def tune(notes, gap=.14, long=.9):
    """A music box that somebody used to know."""
    out = silence(gap * len(notes) + long)
    for k, note in enumerate(notes):
        put(out, kit.music_box(note, long), gap * k, .8)
    return out


def crowd_of(notes, seconds, vowel='a', count=4, **more):
    out = silence(seconds + .6)
    for i, (note, who) in enumerate(notes):
        put(out, choir(f'{note} {seconds} {vowel}', who, 1, count, **more), 0, 1 if i < 3 else .7)
    return out


# ------------------------------------------------------------------ Eat a Rule

def rule_eaten():
    """The jaws shut on it (0.5 s). Then, for a moment, there is something you no longer hear."""
    out = silence(3.4)
    put(out, draws(.5, 5, .92, 150, 560), 0, .8)
    put(out, creak(.48, 6, 30, 5), 0, .5)
    put(out, back(bronze(98, .5, 1.5, .5, 0)), 0, .4)
    dip(out, .5, .1, .1)
    put(out, led(shuts(4.6, 40), (0, 1), (.16, .9), (.2, 0)), .5, 1.3)
    put(out, swallow(4.4, .5), .98, .9)
    put(out, bent(bronze(73.4, 2.1, .9, 1.6, 0), line(2.1, (0, 0), (2.1, -2.5))), 1.0, .5)
    put(out, tone(noise(2.0, 60, 1800), (60, 0), (300, -2), (420, -30), (620, -30), (900, -4), (3000, -8)) * hill(2.0, .3, .8, 1.2), .98, .28)        # air with a hole in it
    return hush(room(out, 1.5, .22, 1900), .74, .97)


def rule_taken():
    """From one alone (0.25 s)."""
    out = silence(1.8)
    put(out, draws(.25, 2.4, .9, 240, 800), 0, .6)
    dip(out, .25, .15, .05)
    put(out, both(snap(2.6, .7, 9), rip(.2, .8) * .7), .25, 1.3)
    put(out, bent(rubbed('E4', .9, .02, .5), line(.9, (0, 0), (.9, -9))), .27, .3)
    put(out, swallow(2, .4), .52, .75)
    return room(out, 1.0, .24, 2400)


def rule_missing(i):
    """It is still not there."""
    out = silence(1.5)
    put(out, tone(noise(1.4, 70, 2600), (60, 0), (300, 0), (420, -30), (640, -30), (900, -2), (3000, -8)) * hill(1.4, .4, .8, 1.0), 0, .6)
    put(out, bronze((87.3, 92.5, 82.4)[i], 1.4, 1.5, 2.2, .1), .02, .45)
    put(out, inside(gurgle(.4, 60, 90, 3)), .5 + .1 * i, .4)
    return room(out, 1.2, .3, 1800)


def rule_returns():
    """And it is as if nothing had been (0.3 s)."""
    out = silence(2.4)
    put(out, back(bronze(146.8, .32, 1.5, .4, 0)), 0, .5)
    put(out, noise(.3, 200, 4200) * np.linspace(.05, 1, int(SR * .3)) ** 2, 0, .3)
    dip(out, .3, .15, .05)
    put(out, both(bell('D4', 1.7, 1.3, .4, False), inside(thud(82, 600, .3), .4), bronze(146.8, 1.8, 1.1, .4, .6) * .7), .3, .9)
    put(out, crowd_of((('D3', 'bass'), ('A3', 'tenor'), ('F#4', 'alto')), .9, 'a', 3, effort=.3, attack=.1, release=.6), .32, .35)
    put(out, noise(1.2, 1200, 7000) * hill(1.2, .15, .6, 1.6), .32, .14)
    return room(out, 1.5, .3, 3400)


def rule_served():
    """Back into the world with it, once (0.2 s)."""
    out = silence(3.2)
    put(out, inside(growl(.24, (0, 60), (.2, 130), size=3, rough=.8), .2, 1500), 0, .8)
    dip(out, .2, .15, .05)
    put(out, roar(1.1, 5, (0, 78), (.2, 140), (1.1, 62), torn=.8, air=.6), .2, .9)
    put(out, both(boom(48, 1.4, 3.2), noise(.08, 200, 5500) * dies(.08, 40, .0006), splash(.8, 160, 4200, 14) * .5), .2, 1.1)
    put(out, bronze(110, 2.7, .7, .7, .8), .2, .9)
    put(out, bent(noise(1.6, 160, 4200) * hill(1.6, .12, .5, 1.6), line(1.6, (0, 2), (1.6, -7))), .22, .5)
    return room(hard(out, 1.15), 1.7, .28, 2400)


# ------------------------------------------------------------------ the sixteen rules, each with a sound of its own

def rule_light():
    """Lamps go, one behind the other."""
    out = silence(1.6)
    for k in range(6):
        put(out, both(bone(1700 - 130 * k, .04) * .6, bent(glass(2637 - 300 * k, .8, 5), line(.8, (0, 0), (.1, 0), (.8, -7)))), .085 * k, .5 - .05 * k)
    put(out, bent(crowd_of((('A4', 'alto'), ('E5', 'soprano')), .5, 'a', 3, effort=.4, attack=.01, release=.4), line(1.1, (0, 0), (.3, 0), (1.1, -12))), 0, .5)
    return room(out, .9, .28, 3600)


def rule_fire():
    """A flame, and two fingers."""
    out = silence(1.4)
    put(out, both(whoomp(.5) * .7, flames(.55, 1, 30)) * np.interp(axis(.55), (0, .4, .5, .55), (1, 1, .2, 0)), 0, .9)
    put(out, noise(.7, 1300, 9500) * np.interp(axis(.7), (0, .01, .12, .7), (0, 1, .45, 0)), .48, .55)
    put(out, inside(thud(100, 500, .15), .4), .48, .4)
    return room(out, .5, .15, 3600)


def rule_gravity():
    """What was heavy lets go of the ground."""
    out = silence(1.6)
    put(out, both(hard(thud(58, 520, .5), 2), stones(.4, 6, 110, 520)), 0, .7)
    t = axis(1.3)
    put(out, np.sin(TAU * np.cumsum(62 * 2 ** (2.2 * (t / 1.3) ** 1.5)) / SR) * hill(1.3, .55) + noise(1.3, 200, 2600) * hill(1.3, .7) * .5, .1, .7)
    for k in range(7):
        put(out, back(stones(.12, 1, 200 + 70 * k, 420 + 110 * k)), .2 + .13 * k, .35)
    return room(out, 1.0, .25, 2600)


def rule_healing():
    """A heart, and what used to close."""
    out = silence(1.7)
    put(out, heartbeat(.8, 56, .2), 0, .9)
    put(out, crowd_of((('E3', 'tenor'), ('G#3', 'tenor'), ('B3', 'alto')), .8, 'M', 3, effort=.2, attack=.08, release=.4), .02, .8)
    put(out, bent(bowl('E4', 1.3), line(1.3, (0, 0), (.4, 0), (1.3, -3))), .3, .3)
    put(out, rip(.18, .6), .72, .3)
    return room(out, 1.0, .26, 2600)


def rule_edges():
    """Steel that sings, and then is a spoon."""
    out = silence(1.3)
    put(out, whet(.36, 1800, 3400), 0, .7)
    put(out, both(wood(410, .16), bone(520, .1) * .7, inside(thud(130, 600, .15), .4)), .62, .8)
    put(out, both(wood(360, .16), bone(470, .1) * .6), .78, .45)
    return room(out, .6, .18, 3400)


def rule_armour():
    """Straps go, plates go."""
    out = silence(1.5)
    for k, (f, at) in enumerate(((330, 0), (450, .13), (280, .25), (560, .33), (390, .46), (300, .54))):
        put(out, both(anvil(f, .5, 9), noise(.03, 700, 6000) * dies(.03, 120, .0005) * .5, inside(thud(120, 700, .12), .4) * .5), at, .6 - .05 * k)
    put(out, settles(lambda k: anvil(610 + 9 * k, .25, 15), .09, .75, .75), .6, .3)
    return room(out, .8, .2, 3200)


def rule_shots():
    """An arrow, almost."""
    out = silence(1.3)
    put(out, bent(noise(.42, 1100, 7000) * hill(.42, .5, 1.6, 1.2) * flutter(.42, 55, 38, .5), line(.42, (0, 6), (.42, -7))), 0, .8)
    for k, at in enumerate((.5, .6, .68, .73)):
        put(out, both(wood(720 + 60 * k, .1), bone(1250, .04) * .5), at, .8 - .17 * k)
    put(out, bent(kit.pluck('D3', .7, .8, 0, decay=1.8), line(.7, (0, 0), (.7, -8))), .02, .4)
    return room(out, .5, .16, 3400)


def rule_passage():
    """Every door there is."""
    out = put(silence(1.8), both(anvil(480, .15, 26) * .5, wood(380, .1)), 0, .35)                                       # a latch
    put(out, grind(.45, (0, 24), (.45, 60), stone=((520, 60, 1), (1100, 120, .8), (2100, 260, .4))) * hill(.45, .7), 0, .4)
    for k in range(5):
        put(out, tone(both(hard(thud(88 - 4 * k, 900, .3), 2) * .5, wood(260 - 14 * k, .2) * .9, noise(.09, 250, 3600) * dies(.09, 48, .0008) * .9, anvil(520, .2, 18) * .25), (100, 0), (900, -2 * k), (4000, -7 * k)), .46 + .13 * k, .95 * .72 ** k)
    return room(out, 1.4, .32, 2200)


def rule_emotions():
    """Someone laughs and weeps in one breath, and then it is only a tone."""
    out = silence(1.9)
    laugh = [(k * .13, .1, 67 + (0, 3, 1, 4, 0, -2)[k], 'ha', 1 - .08 * k) for k in range(6)]
    put(out, sing(laugh, 'alto', effort=.55, breathy=.3, scoop=1.5, release=.04, vibrato=.2), 0, .8)
    put(out, sing([(k * .17 + .06, .14, 58 - k, 'xu', .9) for k in range(5)], 'tenor', effort=.4, breathy=.4, scoop=-2, release=.06, vibrato=.6, rate=7), 0, .8)
    put(out, sing('D4 .9 M', 'alto', 1, effort=.1, vibrato=0, waver=0, attack=.05, release=.4), .82, .6)
    return room(out, 1.0, .26, 3000)


def rule_memories():
    """A tune from very long ago, and then somebody pulls it out by the end."""
    out = silence(1.9)
    put(out, tune(('E5', 'G5', 'C5', 'D5', 'B4')), 0, .7)
    put(out, back(tune(('A4', 'B4', 'E5'), .1, .5)), .75, .55)
    put(out, bent(whispers(.9, 3), line(.9, (0, 0), (.9, -5))), .6, .25)
    return room(out, 1.4, .36, 2800)


def rule_spirit():
    """What was in there goes up like steam."""
    out = silence(1.9)
    for k, (note, who) in enumerate((('A3', 'tenor'), ('C4', 'alto'), ('F4', 'alto'), ('G4', 'soprano'))):
        one = sing(f'{note} 1.3 uo', who, 1, effort=.15, breathy=.5, whisper=.4, attack=.2, release=.5)
        put(out, bent(one, line(len(one) / SR, (0, 0), (1.3, 7))), .06 * k, .7)
    put(out, wind(1.5, (0, 400), (1.5, 1500), wide=.2) * hill(1.5, .4), .05, .35)
    put(out, glass(1976, 1.0, 5), .0, .15)
    return room(out, 1.6, .4, 3000)


def rule_consciousness():
    """A last thought, and nobody who has it."""
    out = silence(1.8)
    put(out, tongue(.5, 'tenor', 'D3', 5, .4, effort=.35, breathy=.3), 0, .8)
    put(out, opening(both(breath(.7, False), bowl('B4', 1.4) * .6), (0, 6000), (.5, 1800), (1.2, 250)), .3, .7)
    put(out, inside(noise(1.2, 50, 700)) * hill(1.2, .3), .45, .5)
    return room(opening(out, (0, 9000), (.4, 4000), (1.0, 420), (1.8, 260)), 1.2, .3, 2200)


def rule_day_night():
    """A bird, crickets, and neither."""
    out = silence(1.7)
    put(out, bird(2100), 0, .4)
    put(out, bird(2700), .22, .2)
    put(out, crickets(.75, 3), .42, .17)
    put(out, both(bell('G4', .9, 2.4, .4, False), bronze(98, .9, 2, .4, .4)), 0, .7)
    put(out, both(inside(thud(64, 420, .4)), bell('G2', .7, 2, .3) * .6), 1.05, .9)
    return room(out, 1.0, .26, 5000)


def rule_good_evil():
    """Two choirs that hate each other, in one mouth."""
    out = silence(1.9)
    put(out, crowd_of((('C4', 'tenor'), ('E4', 'alto'), ('G4', 'alto')), .9, 'a', 3, effort=.4, attack=.05, release=.5), 0, .7)
    put(out, crowd_of((('C#3', 'bass'), ('G2', 'bass'), ('F3', 'tenor')), 1.1, 'xo', 3, effort=.9, attack=.12, release=.4, size=.8), .1, .8)
    put(out, whispers(.8, 4), .5, .2)
    return room(out, 1.4, .32, 2800)


def rule_order():
    """Many feet in step. Then each on its own."""
    out = silence(1.9)
    for k in range(4):
        for _ in range(4):
            put(out, both(inside(thud(chance(84, 104), 700, .14), .4), noise(.04, 400, 3200) * dies(.04, 80, .0008) * .5), .22 * k + (chance(0, .006) if k < 2 else chance(0, .07 * (k - 1))), .5)
    put(out, both(wood(300, .2), hard(thud(92, 700, .3), 2) * .7), 0, .7)                                                   # a gavel
    for k in range(9):
        put(out, both(bone(chance(300, 700), .08), inside(thud(100, 600, .1), .4)), .9 + chance(0, .5), chance(.15, .4))
    return room(out, .9, .22, 2800)


def rule_disaster():
    """Thunder, a crack in the ground, and a wind."""
    out = silence(2.2)
    put(out, noise(1.8, 40, 1300) * dies(1.8, 2.8, .004) * (.5 + .5 * np.clip(wander(1.8, 13) + .3, 0, 1.2)), 0, 1.0)
    put(out, crack(.7, 160), 0, 1.0)
    put(out, boom(42, 1.4, 3), .02, .7)
    put(out, wind(1.9, (0, 300), (.6, 760), (1.9, 260), wide=.4) * hill(1.9, .35), .1, .45)
    return room(out, 1.5, .28, 2200)


# ------------------------------------------------------------------ the Vortex, Devour the Place

def vortex_opens():
    """The mouth lets go of being a mouth (0.2 s)."""
    out = silence(2.6)
    put(out, both(creak(.2, 14, 60, 4), sinew(.2, 2) * .6), 0, .7)
    dip(out, .2, .2, .05)
    put(out, both(rip(.35, .5), hard(thud(48, 560, .7), 2.4), noise(.06, 300, 5000) * dies(.06, 50, .0006)), .2, 1.0)
    for k in range(12):
        put(out, bone(380 + 55 * k, .1, .8), .26 + .045 * k, .4)
    put(out, whirl(2.1, 1.0, 3.2, 1.6, 760) * shape(2.1, .3, .5), .25, 1.0)
    put(out, draws(2.0, 4.5, .55, 160, 640), .3, .8)
    put(out, roar(1.6, 5.5, (0, 60), (.4, 98), (1.6, 48), torn=.9, air=.6), .25, .55)
    return room(hard(out, 1.15), 1.4, .24, 2200)


def vortex(i):
    """Two seconds of it, and the next two."""
    long = 2.35
    out = whirl(long, (3, 3, 2.5)[i], (3, 3.5, 3)[i], 1.6, 760) + draws(long, 4.5, .5, 260 + 40 * i, 520) * .7
    out += hollow(roar(long, 5.5, (0, 52), (long * .5, 60 + 5 * i), (long, 52), torn=.8, air=.7) + noise(long, 60, 900) * .3, 3) * .55
    for _ in range(6):
        put(out, both(stones(.12, 1, 160, 700), bone(chance(400, 1000), .08) * .4), chance(.05, long - .3), chance(.15, .4))
    return runs_on(out)


def vortex_shuts():
    """It remembers that it was one (0.1 s)."""
    out = silence(2.0)
    put(out, whirl(.1, 6, 9, 1.4, 900), 0, .5)
    dip(out, .1, .2, .03)
    put(out, shuts(4, 46), .1, 1.2)
    put(out, swallow(3.6, .7), .36, .8)
    return room(hard(out, 1.15), 1.3, .24, 2000)


def teeth_close():
    """They come up all round it, one after another, lean in, and meet (2 s)."""
    out = silence(3.4)
    put(out, both(stones(.6, 10, 70, 360), hard(thud(48, 460, .6), 2)), 0, .7)
    for k in range(18):
        put(out, both(stones(.12, 2, 120, 520), bone(230 + 14 * k, .14, .6), inside(thud(66 + k, 460, .2), .4) * .6), .06 + .062 * k, .55)
    put(out, grind(2.0, (0, 9), (1.4, 22), (2.0, 64), stone=((130, 36, 1), (300, 64, .9), (690, 130, .6), (1600, 320, .3))) * np.interp(axis(2.0), (0, .3, 1.9, 2.0), (.1, .6, 1, .6)), 0, .7)
    put(out, draws(2.0, 6, .95, 120, 460), 0, .8)
    put(out, roar(1.1, 7, (0, 44), (1.0, 96), (1.1, 90), torn=.8, air=.6) * np.linspace(.2, 1, int(SR * 1.1)), .9, .5)
    dip(out, 2.0, .06, .13)
    put(out, shuts(6, 36), 2.0, 1.9)
    return room(hard(out, 1.15), 1.6, .24, 1900)


def place_gone():
    """There is nothing, and then the air finds out (0.3 s)."""
    out = silence(4.6)
    put(out, both(hard(boom(33, 1.6, 2.2), 1.6), noise(.05, 60, 2500) * dies(.05, 60, .0006)), 0, 1.0)
    put(out, opening(noise(2.4, 45, 7500), (0, 3000), (.14, 5000), (.7, 1200), (2.4, 200), steep=2) * np.interp(axis(2.4), (0, .012, .16, .5, 2.4), (0, .8, 1, .5, 0)), .3, 1.1)
    put(out, slap(90, 2600), .3, .8)
    put(out, both(boom(39, 2.0, 2.2), noise(1.6, 40, 700) * dies(1.6, 3, .01)), .44, .9)
    put(out, stones(2.4, 24, 70, 520, .6), .5, .6)
    put(out, swallow(6, .4), 1.1, .7)
    put(out, bronze(55, 2.6, .8, 1.6, .1), .5, .5)
    return hush(room(out, 2.0, .26, 1900), .12, .298)


# ------------------------------------------------------------------ Chaos Gastric Juices, Digest Your Own Mind

def juices_pour():
    """They let go of their shape (0.15 s), over twenty blocks."""
    out = silence(3.6)
    put(out, inside(gurgle(.16, 90, 200, 3), .3, 1200), 0, .7)
    dip(out, .15, .25, .04)
    put(out, both(splash(2.0, 90, 4200, 46), hard(thud(52, 560, .7), 2.2) * .8), .15, 1.1)
    put(out, pours(2.2, 190, 330, .8), .2, .8)
    put(out, sea(3.0, 1, 1.6, .3), .15, .7)
    put(out, oil(3.0, 160, 11, 6, 1.4), .3, .9)
    put(out, noise(2.6, 1800, 10000) * hill(2.6, .3, .7, 1.2) * (.4 + .6 * np.clip(wander(2.6, 28) + .2, 0, 1)), .5, .26)
    return room(out, 1.4, .24, 2600)


def juices(i):
    """It works."""
    long = 2.35
    out = pot(long, 1.2, 2.4) * .8 + oil(long, 170 + 14 * i, 9, 4, 1.3) * .7
    out += noise(long, 1900, 10000) * (.35 + .65 * np.clip(wander(long, 30) + .1, 0, 1)) * .17
    put(out, bubbles(long, 60, 360, 1700, .02), 0, .4)
    out += sea(long, 1, 1.5, .1)[:len(out)] * .4
    return runs_on(out)


def dissolved(i):
    """One moment it was something."""
    out = silence(1.3)
    put(out, noise(.95, 1500, 10500) * np.interp(axis(.95), (0, .02, .2, .95), (0, 1, .6, 0)) * (.4 + .6 * np.clip(wander(.95, 42) + .2, 0, 1)), 0, .5)
    put(out, bubbles(.9, 40, 300, 1800, .024, .6), 0, .7)
    put(out, gurgle(.45, 150, 60, 1.6), .06, .6)
    put(out, bent(rubbed(('A4', 'F4', 'C5')[i], .8, .02, .5), line(.8, (0, 0), (.8, -12))), .02, .22)
    return room(out, .8, .22, 3200)


def own_mind():
    """Every thought they ever had, and then a bite (0.4 s), and it is quiet in there."""
    out = silence(3.2)
    put(out, whispers(.42, 6, 8), 0, .7)
    put(out, tongue(.42, 'tenor', 'C3', 8, .4, effort=.5, stops=0), 0, .5)
    put(out, bent(rubbed('G5', .4, .05, .03), line(.4, (0, 0), (.4, 4))), 0, .14)
    dip(out, .4, .15, .05)
    put(out, both(snap(3, .5, 9), crush(.3, 400, 3200, 10) * .6), .4, 1.3)
    put(out, swallow(2.4, .4), .95, .75)
    put(out, inside(heartbeat(.9, 44, .28)), 1.35, .9)
    put(out, inside(heartbeat(.9, 44, .28)), 2.2, .75)
    put(out, tone(wind(2.0, (0, 170), (1, 250), (2.0, 160), wide=.3), (100, 0), (900, -6), (4000, -24)) * hill(2.0, .4), 1.05, .4)
    put(out, inside(growl(1.4, (0, 34), (.7, 48), (1.4, 28), size=3, rough=.9)), 1.4, .5)
    return hush(room(out, 1.2, .28, 2000), .72, .94)


# ------------------------------------------------------------------ Convergence, Hunger

def convergence():
    """Everything that is apart comes together. At 0.6 s it is one."""
    out = silence(5.2)
    for k, (side, much) in enumerate(((-11, .5), (-7, .5), (-4, .6), (3, .6), (6, .5), (10, .4))):
        f = 130.8 * 2 ** (line(.62, (0, side), (.6, 0), (.62, 0)) / 12)
        voice, _ = kit.throat(f, .5, 7000, 2.0, 1.0)
        put(out, tone(voice, (120, 0), (700, 2), (2500, -4), (6000, -12)) * np.interp(axis(.62), (0, .5, .6, .62), (.15, .8, .2, 0)), 0, .13 * much)
    put(out, noise(.6, 80, 4500) * np.linspace(.05, 1, int(SR * .6)) ** 2, 0, .2)
    dip(out, .6, .06, .1)
    put(out, both(hard(boom(33, 2.6, 1.7), 1.6), bronze(65.4, 4.2, .5, .35, 1.4), bronze(130.8, 3.4, .7, .25, .6) * .7, slap(70, 2200) * .9), .6, 1.4)
    put(out, crowd_of((('C2', 'bass'), ('C3', 'tenor'), ('C4', 'alto'), ('C5', 'soprano')), 2.6, 'oa', 6, effort=.55, attack=.9, release=1.2, breathy=.12), .62, .8)
    put(out, sea(3.8, 1, 2, .2), .7, .5)
    put(out, inside(heartbeat(.9, 40, .26)), 2.0, .9)
    put(out, inside(heartbeat(.9, 40, .26)), 3.1, .7)
    return room(out, 2.4, .34, 2200)


def drawn(i):
    """A line, pulled tight."""
    out = silence(1.1)
    put(out, bent(strings(('C3', 'G2', 'D3')[i], .8, 2, bright=.4, vibrato=0, attack=.1, release=.4), line(.8, (0, -3), (.8, 1))), 0, .7)
    put(out, creak(.5, 20, 34, 1.4), 0, .3)
    put(out, swish(.7, 200, 1800, .4), 0, .3)
    return room(out, 1.0, .28, 2200)


def hunger_falls():
    """Now they know (0.5 s): ninety-six blocks of empty stomachs."""
    out = silence(5.8)
    put(out, inside(gurgle(.4, 60, 90, 4)), 0, .5)
    put(out, back(bronze(65.4, .55, 1, .6, 0)), 0, .5)
    put(out, draws(.5, 6, .9, 130, 420), 0, .6)
    dip(out, .5, .1, .08)
    put(out, both(bronze(65.4, 4.4, .5, .3, 1.5), bronze(110, 3.4, .7, .3, .5) * .6, slap(76, 2200) * .9, hard(boom(35, 2.2, 2), 1.8)), .5, 1.4)
    for k in range(13):                                                # one here, one there, small ones and very large ones
        size = (6, 1, 2.2, 1.3, 3.5, .8, 1.8, 1.1, 4.5, 1.5, .9, 2.8, 1.2)[k]
        long = chance(1.2, 2.4)
        near = 1 if k in (0, 4, 8) else chance(.3, .7)
        put(out, tone(growl(long, (0, chance(34, 60)), (long * .4, chance(56, 90)), (long, chance(28, 44)), size=size, rough=chance(.4, 1)), (100, 0), (900, 0), (3000, 0 if near == 1 else -10)), .5 + (0 if k == 0 else chance(.05, 1.9)), near)
    put(out, crowd_of((('E2', 'bass'), ('Bb2', 'bass'), ('F3', 'tenor'), ('B3', 'alto')), 2.2, 'xa', 4, effort=.5, breathy=.4, attack=.6, release=1.0), .9, .4)
    return room(out, 2.0, .3, 2000)


def starves(i):
    """There is nothing in there, and even that is taken."""
    out = silence(1.5)
    put(out, growl(.8, (0, 44 + 6 * i), (.4, 70), (.8, 36), size=1, rough=.6), 0, .9)
    put(out, inside(sing([(.1, .4, 52 + 4 * i, 'xu', .7)], 'tenor', effort=.2, breathy=.5, scoop=2, release=.2), .4, 1100), 0, .4)
    put(out, slurp(.4, 1300, 520, 26) * hill(.4, .4), .55, .3)
    put(out, inside(swallow(1.4, .2), .6), .85, .5)
    return room(out, .7, .2, 2400)


# ------------------------------------------------------------------ Swallow Your Own Tail

def own_tail():
    """Six seconds of a ring that is getting smaller. It bites at every second, and at the sixth it is through."""
    out = silence(7.6)
    long = 6.0
    put(out, both(snap(3, .6, 8), sinew(.8, 2.4) * .7), 0, .7)
    put(out, whirl(long, .7, 4.5, 2, 700) * np.interp(axis(long), (0, .5, 5.6, long), (.2, .7, 1, .3)), 0, .9)
    put(out, grind(long, (0, 10), (long, 52), stone=((130, 40, 1), (300, 70, .9), (700, 140, .5), (1600, 330, .22))) * np.interp(axis(long), (0, 1, 5.8, long), (.2, .5, 1, .4)), 0, .4)
    for k in range(5):                                                 # its own flesh, and it knows it
        at = 1.0 + k
        dip(out, at, .4, .07)
        put(out, snap(5 - .5 * k, .8, 10), at, 1.1 + .07 * k)
        put(out, swallow(3.6 - .4 * k, .6), at + .16, .75)
        put(out, inside(roar(.6, 5 - .6 * k, (0, 60 + 9 * k), (.2, 92 + 12 * k), (.6, 54), torn=1), .4, 1400), at + .05, .5)
        put(out, bronze(73.4 * 2 ** ((0, 2, 3, 7, 8)[k] / 12), 1.4, 1.3, .7, .2), at, .42)
    put(out, noise(1.0, 90, 6000) * np.linspace(0, 1, SR) ** 2.5, 5.0, .6)
    dip(out, 6.0, .05, .1)
    put(out, shuts(6, 36), 6.0, 1.7)
    return room(hard(out, 1.12), 1.8, .24, 2000)


def own_tail_bursts(i):
    """What was in it does not want to be (0.05 s)."""
    out = silence(1.3)
    put(out, inside(gurgle(.05, 120, 240, 1.5), .3, 1200), 0, .4)
    put(out, both(hard(thud(62 - 5 * i, 760, .5), 2.4), splash(.6, 150, 5200, 14), crack(.3, 260) * .7), .05, 1.1)
    put(out, roar(.6, 2.2 + i, (0, 150 - 20 * i), (.6, 62), torn=1, air=.6), .06, .6)
    put(out, oil(.8, 380, 6, -9), .06, .4)
    return room(out, .9, .22, 2600)


def anew():
    """It is very quiet. Then a heart (0.6 s) that has never beaten before."""
    out = silence(4.6)
    put(out, both(oil(1.0, 220, 6, 6) * .5, sea(.9, 1, 1, 0) * .3), 0, .5)
    dip(out, .6, .1, .15)
    put(out, heartbeat(1.0, 54, .23), .6, 1.1)
    put(out, heartbeat(1.0, 56, .22), 1.45, .8)
    put(out, heartbeat(1.0, 58, .21), 2.2, .6)
    put(out, breath(.7, True, 1), .95, .55)
    put(out, crowd_of((('D3', 'bass'), ('A3', 'tenor'), ('D4', 'tenor'), ('F#4', 'alto'), ('A4', 'soprano')), 1.6, 'ua', 4, effort=.35, attack=.5, release=1.0, breathy=.12), 1.4, .7)
    put(out, both(bell('D4', 2.4, 1, .3, False), bronze(146.8, 2.6, .7, 1, .2) * .6), 1.5, .5)
    for k, f in enumerate((1175, 1760, 2349, 2960)):
        put(out, glass(f, 1.4, 3), 1.55 + .11 * k, .10)
    return room(out, 2.0, .34, 3400)


# ------------------------------------------------------------------ the Third Layer

def layer_opens():
    """The sky gives along a line that was always there, and at 1.5 s it is a mouth."""
    out = silence(8.2)
    put(out, both(crack(1.2, 110), noise(2.0, 35, 1100) * dies(2.0, 2, .004) * (.5 + .5 * np.clip(wander(2.0, 12) + .3, 0, 1.2))), 0, .9)
    put(out, grind(1.5, (0, 6), (1.5, 40), stone=((95, 30, 1), (220, 50, .9), (520, 100, .6), (1300, 260, .3))) * hill(1.5, .9), 0, .8)
    put(out, tear(1.4, .5) * np.linspace(.2, 1, int(SR * 1.4)), .08, .35)
    dip(out, 1.5, .1, .1)
    put(out, both(hard(boom(29, 3.4, 1.3), 1.6), bronze(49, 5.5, .4, 1.3, 1), noise(.2, 60, 4000) * dies(.2, 16, .001)), 1.5, 1.3)
    put(out, roar(3.6, 11, (0, 74), (.7, 128), (2.2, 96), (3.6, 52), torn=.9, air=.6), 1.5, 1.1)
    put(out, whirl(5.2, .4, .9, 2.4, 420) * shape(5.2, .5, 2.0), 1.6, .9)
    for k in range(16):                                                # its teeth, from one side of the sky to the other
        put(out, both(bone(190 + 13 * k, .2, .5), inside(thud(54 + k, 400, .3), .5)), 1.75 + .085 * k, .45)
    for note, who, gain in (('F1', 'bass', .8), ('C2', 'bass', .9), ('F2', 'bass', .8), ('B2', 'tenor', .6), ('F3', 'tenor', .6), ('E4', 'alto', .45), ('B4', 'soprano', .3)):
        put(out, choir(f'{note} 3.4 oa', who, 1, 5, effort=.7, attack=.7, release=1.6, breathy=.15), 2.0, gain * .7)
    return room(hard(out, 1.15), 3.0, .36, 1900)


def course_next():
    """The bronze is struck. Something is being carried in."""
    out = silence(4.2)
    put(out, both(bronze(110, 3.9, .55, .3, 1.0), bronze(164.8, 3.2, .7, .3, .3) * .55, bell('A3', 2.8, 1, .2) * .4), 0, 1.0)
    put(out, both(china(980, .7, 7, .8), steel(2350, .8, 7, .5) * .5), .02, .34)
    put(out, draws(1.4, 6, .5, 120, 360), .3, .3)
    return room(out, 2.8, .36, 2400)


def course(which):
    """Each of them shuts the sky at 0.3 s; what goes with it is another matter each time."""
    long = (4.4, 4.6, 4.8, 5.0, 5.4, 7.4)[which]
    out = silence(long)
    size = 6 + .8 * which
    put(out, draws(.3, 7, .9, 140, 520), 0, .7)
    put(out, creak(.28, 8, 40, 6), 0, .5)
    dip(out, .3, .1, .06)
    put(out, shuts(size, 38 - 1.5 * which), .3, 1.6 + .08 * which)
    [emotions_memories, spirit_consciousness, flesh_blood, night_day, good_evil_order, rules_of_the_world][which](out)
    out = room(hard(out, 1.12), 2.4, .32, 2300)
    return hush(out, 3.55, 3.88) if which == 5 else out                 # after the last bite there is nothing, for a moment


def emotions_memories(out):
    """Laughter, weeping, and a tune: they get smaller, and then they are not anyone's."""
    for k in range(6):
        who, base = pick((('alto', 64), ('tenor', 55), ('soprano', 71)))
        one = sing([(j * .15, .12, base + kit.bell_curve(3), pick(('ha', 'xu', 'a', 'hu')), 1 - .1 * j) for j in range(6)], who, effort=.5, breathy=.35, scoop=1.5, vibrato=.4, rate=7, release=.05)
        put(out, bent(one, line(len(one) / SR, (0, 0), (len(one) / SR, -7))), .42 + .16 * k, .45 - .04 * k)
    put(out, bent(tune(('E5', 'G5', 'C5', 'D5', 'B4', 'G4', 'A4'), .17, 1.2), line(.17 * 7 + 1.2, (0, 0), (.6, 0), (2.4, -14))), .7, .55)
    put(out, swallow(5, .3), 1.9, .8)
    put(out, sing('D4 1.0 M', 'alto', 1, effort=.1, vibrato=0, waver=0, attack=.3, release=.8), 2.4, .3)


def spirit_consciousness(out):
    """All of it rises into the mouth at once. Then an empty bowl."""
    for k, (note, who) in enumerate((('A2', 'bass'), ('E3', 'tenor'), ('A3', 'tenor'), ('C4', 'alto'), ('F4', 'alto'), ('B4', 'soprano'))):
        one = choir(f'{note} 1.5 uo', who, 1, 4, effort=.25, breathy=.4, whisper=.3, attack=.1, release=.5)
        put(out, bent(one, line(len(one) / SR, (0, 0), (len(one) / SR, 9 + k))), .4, .6)
    put(out, wind(1.7, (0, 300), (1.7, 1700), wide=.22) * hill(1.7, .7), .4, .5)
    put(out, swallow(5, .2), 2.0, .85)
    put(out, bowl('B3', 2.2, .01), 2.5, .4)
    put(out, inside(noise(1.8, 50, 600)) * hill(1.8, .3), 2.4, .3)


def flesh_blood(out):
    """Every heart there is, and a great deal of chewing."""
    for k in range(5):
        put(out, inside(heartbeat(.7, chance(44, 62), .2), .4), .42 + .27 * k + chance(0, .05), .8 - .1 * k)
    for k in range(5):
        at = .55 + .34 * k
        put(out, both(inside(crush(.26, 200, 1700, 10), .4, 1500), slap(66, 900) * .7, bubbles(.26, 9, 110, 460, .06)), at, .9)
        put(out, snap(4.4, .5, 6), at, .45)
    put(out, swallow(6, 1), 2.35, 1.1)
    put(out, growl(1.6, (0, 34), (.6, 54), (1.6, 28), size=6, rough=.8), 2.9, .7)


def night_day(out):
    """A bird. Crickets. And nobody has put a light on since."""
    put(out, bird(2200), .42, .35)
    put(out, bird(2800), .7, .22)
    put(out, crickets(1.3, 4) * np.interp(axis(1.3), (0, .3, 1.2, 1.3), (0, 1, 1, 0)), .8, .45)
    put(out, bent(bell('G4', 1.4, 1.6, .3, False), line(1.4, (0, 0), (1.4, -10))), .45, .4)
    put(out, swallow(5.5, .2), 2.1, 1.0)
    put(out, sub(line(2.4, (0, 44), (2.4, 28)), 2.4, .1, 1.2, .5), 2.3, .5)
    put(out, bronze(41.2, 2.4, .8, 2, .1), 2.4, .5)


def good_evil_order(out):
    """Chains, seals, doors, oaths: all of them were only holding on to each other."""
    for note, who, size in (('C4', 'tenor', 1), ('E4', 'alto', 1), ('G4', 'alto', 1), ('C#3', 'bass', .8), ('G2', 'bass', .75), ('F#3', 'tenor', .85)):
        put(out, bent(choir(f'{note} 1.4 a', who, 1, 3, effort=.7, attack=.05, release=.4, size=size), line(1.75, (0, 0), (.7, 0), (1.75, -9))), .4, .42)
    for k in range(9):
        at = .5 + .17 * k
        put(out, both(crack(.25, 300 + 90 * k), shards(8, .3, 1300, 5200) * .6, anvil(chance(260, 620), .5, 9) * .5), at, .75 - .03 * k)
    for k in range(4):
        put(out, both(hard(thud(74, 700, .3), 2), wood(250, .2)), .62 + .34 * k, .5)
    put(out, crumbs(1.4, 70, 1300, 6500, .012, .7), 1.6, .4)
    put(out, swallow(6, .3), 2.5, 1.0)
    put(out, bent(bronze(98, 2.4, .8, .8, .5), line(2.4, (0, 0), (.4, -1), (2.4, -11))), 1.1, .6)


def rules_of_the_world(out):
    """The ground goes. So does down."""
    for at, low in ((.34, 120), (.62, 90), (.9, 150), (1.3, 100)):
        put(out, crack(.9, low), at, .9)
    put(out, grind(2.4, (0, 8), (1.2, 40), (2.4, 90), stone=((85, 26, 1), (200, 48, .9), (480, 96, .7), (1200, 250, .3))) * hill(2.4, .7), .35, 1.0)
    put(out, stones(2.4, 44, 60, 620), .4, .9)
    t = axis(2.2)
    put(out, np.sin(TAU * np.cumsum(46 * 2 ** (2.6 * (t / 2.2) ** 2)) / SR) * hill(2.2, .9, 1.2, .6), .8, .7)                 # and it all goes up
    put(out, opening(noise(2.4, 60, 9000), (0, 300), (2.2, 6000), steep=2) * np.linspace(.05, 1, int(SR * 2.4)) ** 2, .6, .7)
    dip(out, 3.0, .04, .16)
    put(out, shuts(10, 27), 3.0, 2.1)
    put(out, swallow(9, .5), 3.9, 1.2)
    put(out, bronze(41.2, 3.4, .45, 1.8, .6), 4.0, 1.0)
    put(out, crowd_of((('F1', 'bass'), ('C2', 'bass'), ('F2', 'bass')), 1.6, 'M', 4, effort=.3, attack=.5, release=1.2), 4.3, .6)


def layer_shuts():
    """And shut (0.5 s). It is only the sky."""
    out = silence(6.4)
    put(out, grind(.5, (0, 14), (.5, 70), stone=((95, 30, 1), (220, 50, .9), (520, 100, .6), (1300, 260, .3))) * hill(.5, .85), 0, .8)
    put(out, whirl(.5, 1, 4, 2.4, 420), 0, .6)
    dip(out, .5, .06, .09)
    put(out, shuts(9, 28), .5, 2.0)
    for k in range(4):                                                 # it comes back from the hills
        put(out, tone(shuts(9, 30), (60, 0), (500 / (1 + .5 * k), -3), (1800 / (1 + .5 * k), -26)), 1.05 + .62 * k, .55 * .62 ** k)
    put(out, bronze(49, 4.2, .5, 1.6, .2), .6, .6)
    put(out, bird(2400), 4.9, .05)
    return room(out, 3.0, .36, 1700)


# ------------------------------------------------------------------ the list

RULES = {'light': rule_light, 'fire': rule_fire, 'gravity': rule_gravity, 'healing': rule_healing, 'edges': rule_edges, 'armour': rule_armour, 'shots': rule_shots, 'passage': rule_passage,
         'emotions': rule_emotions, 'memories': rule_memories, 'spirit': rule_spirit, 'consciousness': rule_consciousness, 'day_night': rule_day_night, 'good_evil': rule_good_evil,
         'order': rule_order, 'disaster': rule_disaster}

SOUNDS = {
    'rule_eaten': (rule_eaten,), 'rule_taken': (rule_taken,), 'rule_missing': several(rule_missing, 3), 'rule_returns': (rule_returns,), 'rule_served': (rule_served,),
    **{f'rule_{name}': (make,) for name, make in RULES.items()},
    'vortex_opens': (vortex_opens,), 'vortex': several(vortex, 3), 'vortex_shuts': (vortex_shuts,), 'teeth_close': (teeth_close,), 'place_gone': (place_gone,),
    'juices_pour': (juices_pour,), 'juices': several(juices, 3), 'dissolved': several(dissolved, 3), 'own_mind': (own_mind,),
    'convergence': (convergence,), 'drawn': several(drawn, 3), 'hunger_falls': (hunger_falls,), 'starves': several(starves, 3), 'own_tail': (own_tail,),
    'own_tail_bursts': several(own_tail_bursts, 3), 'anew': (anew,),
    'layer_opens': (layer_opens,), 'course_next': (course_next,), **{f'course_{n}': (lambda n=n: course(n - 1),) for n in range(1, 7)}, 'layer_shuts': (layer_shuts,),
}

SUBTITLES = {
    'rule_eaten': 'A rule of the world is eaten', 'rule_taken': 'Someone loses a rule', 'rule_missing': 'Something is missing', 'rule_returns': 'The world is whole again',
    'rule_served': 'A rule is served back',
    'rule_light': 'Lamps go out', 'rule_fire': 'A flame is snuffed', 'rule_gravity': 'Things let go of the ground', 'rule_healing': 'A wound stays open', 'rule_edges': 'A blade goes dull',
    'rule_armour': 'Armour falls apart', 'rule_shots': 'An arrow drops', 'rule_passage': 'Every door slams', 'rule_emotions': 'Laughter goes flat', 'rule_memories': 'A tune is forgotten',
    'rule_spirit': 'Spirits rise and fade', 'rule_consciousness': 'A thought breaks off', 'rule_day_night': 'Neither day nor night', 'rule_good_evil': 'Two choirs at war',
    'rule_order': 'Steps fall out of time', 'rule_disaster': 'Disaster stirs',
    'vortex_opens': 'A vortex opens', 'vortex': 'A vortex pulls', 'vortex_shuts': 'A vortex shuts', 'teeth_close': 'Teeth rise all around', 'place_gone': 'A place is gone',
    'juices_pour': 'Something pours out of someone', 'juices': 'Everything dissolves', 'dissolved': 'Someone dissolves', 'own_mind': 'A mind is digested',
    'convergence': 'Everything becomes one', 'drawn': 'Someone is drawn in', 'hunger_falls': 'Every stomach growls', 'starves': 'Someone starves', 'own_tail': 'A ring eats itself',
    'own_tail_bursts': 'Something bursts out', 'anew': 'A new heart beats',
    'layer_opens': 'The sky becomes a mouth', 'course_next': 'The next course is announced', 'course_1': 'Emotions and memories are eaten', 'course_2': 'Spirit and consciousness are eaten',
    'course_3': 'Flesh and blood are eaten', 'course_4': 'Night and day are eaten', 'course_5': 'Good, evil and order are eaten', 'course_6': 'The rules of the world are eaten',
    'layer_shuts': 'The sky shuts',
}

QUIET = {'rule_taken': 1, 'rule_missing': 9, 'rule_returns': 1.5, 'vortex': 2.5, 'juices': 5, 'dissolved': 2, 'own_mind': 1, 'drawn': 7, 'starves': 3, 'own_tail_bursts': .5, 'anew': 1,
         **{f'rule_{name}': 2 for name in RULES}}
LOUD = {'rule_eaten': 1, 'rule_served': 1, 'vortex_opens': 1, 'teeth_close': 1.5, 'place_gone': 2, 'convergence': 2, 'hunger_falls': 2, 'own_tail': 2, 'layer_opens': 2.5, 'layer_shuts': 2, 'course_next': .5,
        'course_1': 1, 'course_2': 1, 'course_3': 1.5, 'course_4': 1, 'course_5': 1.5, 'course_6': 2.5}
FAR = {'rule_eaten': 48, 'rule_served': 48, 'rule_returns': 48, 'vortex_opens': 40, 'vortex': 40, 'vortex_shuts': 40, 'teeth_close': 64, 'place_gone': 96, 'juices_pour': 32, 'convergence': 96,
       'hunger_falls': 96, 'own_tail': 48, 'anew': 48, 'layer_opens': 128, 'course_next': 128, 'layer_shuts': 128, **{f'course_{n}': 128 for n in range(1, 7)}, **{f'rule_{name}': 48 for name in RULES}}
HITS = {
    'rule_eaten': (10,), 'rule_taken': (5,), 'rule_returns': (6,), 'rule_served': (4,), 'vortex_opens': (4,), 'vortex_shuts': (2,), 'teeth_close': (40,), 'place_gone': (6,), 'juices_pour': (3,),
    'own_mind': (8,), 'convergence': (12,), 'hunger_falls': (10,), 'own_tail': (20, 40, 60, 80, 100, 120), 'own_tail_bursts': (1,), 'anew': (12,), 'layer_opens': (30,), 'layer_shuts': (10,),
    **{f'course_{n}': (6,) for n in range(1, 7)},
}
RUNS = {'vortex': 40, 'juices': 40}
SOFT_START = {'rule_missing', 'drawn'}
