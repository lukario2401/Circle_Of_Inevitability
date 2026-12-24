"""Sounds of keys 5 and 6 of the Tail Devourer Pathway, of its heads and Mythical Forms (TailDevourerFxHigher). Made by sounds.py: run that.

From here on it is less and less a kitchen: a mouth that is too wide, a stomach one could stand in, the sea under the floor, nine throats.
Beasts are made by roar(), hiss_() and sinew(); what goes on for as long as it likes (form_beats_4, vortex) is made by runs_on() and
joins itself without a seam when it is played again every so many ticks.
"""
import numpy as np

from belly import *  # noqa: F401,F403
from belly import SR, TAU, kit
from sounds import cork, several, slap


# ------------------------------------------------------------------ beasts, and what never stops

def roar(seconds, size=2.0, *pitch, torn=.6, air=.35, open_=1.0):
    """A throat that is not one: two sets of folds that quarrel, heard through a jaw that opens and shuts. pitch: (time, hertz)."""
    k = size ** .5
    f = line(seconds, *(pitch or ((0, 74), (seconds * .3, 128), (seconds * .7, 104), (seconds, 58)))) / k ** 1.2
    f = np.maximum(f * (1 + .06 * wander(seconds, 8) + .12 * torn * wander(seconds, 75)), 12)
    one, _ = kit.throat(f, .97, 6500, 1.8, .7)
    two, _ = kit.throat(f * .5 * (1 + .02 * wander(seconds, 5)), .95, 5000, 1.9, .8)
    three, _ = kit.throat(f * 1.47 * (1 + .03 * wander(seconds, 12)), .9, 6500, 1.9, .9)
    folds = (one + .75 * two + .4 * three) * flutter(seconds, 27, 21, .55 * torn, .5) + noise(seconds, 120, 6500) * air * 1.6
    shut, wide = ((260 / k, 70, 1), (700 / k, 130, .5), (1900 / k, 340, .15), (3200, 700, .05)), ((520 * open_ / k, 100, 1), (1080 * open_ / k, 170, .8), (2300 / k, 380, .32), (3600, 800, .12))
    out = filtered(folds, (0, *shut), (seconds * .22, *wide), (seconds * .62, *wide), (seconds, *shut), floor=.012)
    return hard(out * np.interp(axis(seconds) / seconds, (0, .1, .5, 1), (0, 1, .85, 0)), 1.5)


def hiss_(seconds, size=1.0, wet=.3):
    """A serpent has seen you."""
    air = noise(seconds, 900, 12500) * flutter(seconds, 34, 58, .35, .5)
    k = size ** .3
    out = filtered(air, (0, (1700 / k, 400, .8), (3900 / k, 800, 1), (7200, 1800, .5)), (seconds * .3, (2300 / k, 500, .8), (5000 / k, 1000, 1), (8200, 1800, .5)), (seconds, (1500 / k, 400, .9), (3400 / k, 700, 1), (6200, 1600, .3)), floor=.05)
    if wet:
        put(out, bubbles(seconds, int(20 * seconds), 700, 2100, .016), 0, .3 * wet)
    return out * hill(seconds, .25, .6, 1.2)


def sinew(seconds, size=1.0):
    """Something grows that has bones in it: skin is stretched, joints find their places."""
    out = through(cloth(seconds, 20, 160, 3800), (420, 130, 1), (980, 240, .7), floor=.08) * .7
    out += creak(seconds, 8, 34, size) * .8
    put(out, bubbles(seconds, int(26 * seconds), 190, 720, .05) * hill(seconds, .6), 0, .45)
    for _ in range(int(5 * seconds) + 2):
        at = chance(.05, max(.06, seconds - .12))
        put(out, both(bone(chance(280, 760) / size ** .4, .09), noise(.015, 500, 6000) * dies(.015, 220, .0004) * .6), at, chance(.35, .9))
    return out


def whirl(seconds, first=1.1, last=2.2, size=1.0, high=720):
    """Water, or air, or neither, goes round and round 'first' to 'last' times a second and comes past you every time."""
    turn = TAU * np.cumsum(line(seconds, (0, first), (seconds, last))) / SR
    n = max(6, int(seconds * 16))
    rows = []
    for i in range(n + 1):
        near = .5 + .5 * np.sin(turn[min(len(turn) - 1, int(i / n * len(turn)))])
        rows.append((i / n * seconds, ((130 + high * .55 * near) / size ** .4, 50 + 50 * near, 1), ((330 + high * 1.4 * near) / size ** .4, 160, .55), (1700 + 1300 * near, 700, .10 + .16 * near)))
    return filtered(noise(seconds, 50, 9000), *rows, floor=.015) * (.35 + .65 * (.5 + .5 * np.sin(turn)) ** 1.2)


def runs_on(sound, over=.35, even_=.75):
    """What is played again and again: it comes and goes in 'over' seconds, so that one and the next are together as loud as one alone.
    Its length must be the time between two of them, plus 'over'. even_: how much of its own coming and going is taken out of it."""
    n = int(SR * over)
    step = SR // 50
    power = np.array([np.mean(sound[a:a + step] ** 2) for a in range(0, len(sound) - step // 2, step)])
    slow = np.convolve(np.pad(power, 10, mode='reflect'), np.hanning(21) / np.hanning(21).sum(), 'valid')
    slow = np.maximum(slow, .02 * np.median(slow))
    sound = sound * np.interp(np.arange(len(sound)), np.arange(len(slow)) * step + step / 2, (np.median(slow) / slow) ** (.5 * even_))
    sound[:n] *= np.sqrt(np.linspace(0, 1, n))
    sound[-n:] *= np.sqrt(np.linspace(1, 0, n))
    return sound


# ------------------------------------------------------------------ key 5: Depriver

def maw():
    """It opens wider than a mouth should, and for two and a half seconds everything goes in."""
    out = silence(2.75)
    put(out, both(creak(.42, 9, 40, 3), sinew(.4, 2) * .6, smack(1, 2.5) * .7), 0, .9)
    put(out, draws(2.5, 3, .72, 190, 620), .05, .85)
    put(out, whirl(2.4, 2.2, 3.6, 1.6, 520) * hill(2.4, .6), .15, .5)
    put(out, hollow(roar(2.3, 4, (0, 48), (1.0, 62), (2.3, 40), torn=.8, air=.6), 2.5) * hill(2.3, .5), .2, .30)
    put(out, oil(2.3, 260, 7, 5), .2, .22)
    return room(out, .9, .2, 2400)


def maw_shuts():
    """And shut (0.1 s)."""
    out = silence(1.1)
    put(out, creak(.1, 40, 60, 2), 0, .4)
    put(out, snap(2.8, .8, 9), .1, 1.2)
    put(out, swallow(1.6, .4), .32, .42)
    return room(hard(out, 1.2), .6, .18, 2200)


def swallowed(i):
    """What was thrown at it is gone (0.25 s)."""
    out = silence(1.0)
    put(out, draws(.25, 1.8, .92, 300, 1100 + 150 * i), 0, .6)
    put(out, bent(noise(.25, 500, 5500) * hill(.25, .85, 1.5, .6), line(.25, (0, 5), (.25, -6))), 0, .3)
    dip(out, .25, .15)
    put(out, swallow(1.5 + .25 * i, .7), .25, 1.2)
    put(out, both(smack(1, 1.5), bone(620 + 60 * i, .07)), .25, .9)
    put(out, inside(gurgle(.3, 80, 120, 1.8)), .63, .35)
    return room(out, .5, .16, 2200)


def spit(i):
    """Back to whom it came from (0.1 s)."""
    out = silence(.9)
    put(out, inside(gurgle(.1, 90, 210, 1.3), .4, 900), 0, .5)
    dip(out, .1, .15, .04)
    put(out, both(cork(260 - 20 * i) * .9, noise(.09, 350, 6000) * dies(.09, 40, .0008), hard(thud(86, 760, .25), 2) * .8), .1, 1.1)
    put(out, bent(noise(.5, 320, 5200) * hill(.5, .1, .5, 1.6), line(.5, (0, 5), (.5, -9))), .11, .55)
    put(out, bubbles(.25, 10, 380, 1300, .025), .12, .4)
    put(out, roar(.4, 2, (0, 120), (.4, 62), air=.5), .09, .4)
    return room(out, .5, .15, 3000)


def digested(i):
    """It does its work: a fizz, a long gurgle, and warmth."""
    out = silence(1.7)
    put(out, noise(1.3, 1800, 9000) * hill(1.3, .25, .7, 1.4) * (.5 + .5 * np.clip(wander(1.3, 38) + .2, 0, 1)), 0, .22)
    put(out, bubbles(1.3, 46, 420, 1900, .018, .8), 0, .4)
    for k in range(4):
        put(out, gurgle(chance(.25, .5), chance(80, 130), chance(70, 190), 1.5), (0 if k == 0 else .14 + .27 * k + chance(-.05, .05)), .8 - .08 * k)
    put(out, inside(growl(1.2, (0, 42), (.6, 60 + 8 * i), (1.2, 32), size=1.8, rough=.4)), .1, .7)
    put(out, oil(1.2, 330 + 40 * i, 6, 6), .35, .35)
    return room(out, .6, .16, 2600)


def creeper_burst():
    """The taste of a creeper: a hiss that is far too short, and they go off like a wet paper bag full of gunpowder (at once)."""
    out = silence(1.7)
    put(out, both(boom(58, .7, 6) * 1.4, hard(thud(84, 1500, .35), 2.6), noise(.09, 400, 9000) * dies(.09, 42, .0006)), 0, 1.1)
    put(out, both(rip(.16, .8), cloth(.5, 30, 500, 6000) * .7), .01, .6)
    put(out, noise(1.1, 200, 2200) * dies(1.1, 6, .004), .02, .5)
    put(out, sizzle(.9, 1.2, 6) * dies(.9, 3), .1, .35)
    put(out, stones(.8, 9, 180, 900, .5), .16, .35)
    put(out, belch(.35, (0, 92), (.12, 120), (.35, 70), size=1.6), .55, .4)                       # and they are still there
    return room(out, .9, .24, 2600)


def ender_blink(i):
    """The taste of an enderman: the air shuts where they were, and opens where they are. A bubble that bursts inwards (at once), and out again (0.2 s)."""
    out = silence(1.2)
    put(out, both(cork(300 + 30 * i) * .7, noise(.05, 300, 4200) * dies(.05, 70, .0006) * .6, inside(thud(110, 700, .1)) * .6), 0, .9)
    put(out, back(bent(oil(.5, 420, 6, 9, .8), line(.5, (0, 0), (.5, 7))))[-int(SR * .22):] * np.linspace(.2, 1, int(SR * .22)), 0, .8)
    dip(out, .2, .3, .05)
    put(out, both(cork(520 - 40 * i), slap(150, 2200) * .4), .2, .8)
    put(out, bent(oil(.8, 520, 7, 7, 1.0), line(.8, (0, 5), (.8, -7))) * dies(.8, 4.5, .003), .2, .7)
    put(out, whispers(.5, 5) * hill(.5, .3), .16, .2)
    return room(out, 1.0, .3, 3600)


def overeats():
    """One too many: it goes off in there (0.15 s)."""
    out = silence(2.0)
    put(out, inside(gurgle(.15, 90, 260, 1.4), .3, 1200), 0, .45)
    dip(out, .15, .1, .05)
    put(out, inside(both(boom(50, 1.1, 4.5), crack(.4, 260) * .9, noise(.6, 60, 2500) * dies(.6, 9, .001) * .9), .8, 620), .15, 1.6)
    put(out, both(slap(80, 900) * .8, bone(300, .1) * .4, noise(.03, 300, 3500) * dies(.03, 100, .0005)), .15, 1.1)
    put(out, belch(.5, (0, 130), (.12, 160), (.5, 70), size=1.2, wet=.8, windy=.5), .3, .75)
    put(out, noise(.6, 500, 4200) * hill(.6, .15, .6, 1.6), .32, .22)
    put(out, inside(growl(1.0, (0, 60), (.4, 44), (1.0, 28), size=2, rough=.9)), .7, .55)
    return room(out, .8, .2, 2200)


def deprive():
    """It takes hold of what they can do, and tears it out of them (0.4 s)."""
    out = silence(2.0)
    put(out, both(draws(.42, 1.6, .9, 260, 900), creak(.4, 20, 66, 1.3) * .5), 0, .6)
    put(out, bent(strings('A3', .42, 3, bright=.75, vibrato=.1), line(.42, (0, -4), (.42, 5))) * np.linspace(.2, 1, int(SR * .42)), 0, .28)
    dip(out, .4)
    put(out, both(rip(.3, 1.5), tear(.26, .8) * .7, noise(.03, 900, 9000) * dies(.03, 110, .0005)), .4, 1.5)
    put(out, hard(thud(82, 700, .3), 2), .4, .8)
    for k in range(11):                                                # its scraps hang in the air and ring
        put(out, glass(chance(1100, 3800), chance(.4, 1.0), chance(5, 9), .004), .44 + .06 * k + chance(0, .03), chance(.07, .17))
    put(out, sing([(0, .3, 57, 'ha', 1), (.3, .45, 52, 'ax', .6)], 'tenor', effort=.4, breathy=.45, scoop=-2, attack=.02, release=.25), .43, .5)
    put(out, oil(1.3, 480, 7, -7), .45, .45)
    return room(out, 1.0, .26, 3000)


def deprived(i):
    """What hangs between the two still tinkles. And somebody can smell it."""
    out = silence(1.2)
    for k in range(5):
        put(out, glass(chance(1300, 3400), .6, 8, .006), 0 if k == 0 else chance(0, .5), chance(.10, .22))
    put(out, oil(.9, 520 + 60 * i, 5, -4 + 3 * i), 0, .4)
    put(out, breath(.45, True, .75), .25, .35)
    put(out, inside(gurgle(.3, 70, 110, 1.6)), .6, .4)
    return room(out, .8, .26, 2800)


def ability_eaten():
    """A swallow (0.3 s), and it is theirs (0.7 s)."""
    out = silence(3.0)
    put(out, draws(.3, 2, .9, 260, 900), 0, .55)
    for k in range(6):
        put(out, glass(3400 - 380 * k, .3, 14, .002), .04 * k, .16)
    dip(out, .3)
    put(out, both(swallow(2.0, .6), smack(1, 1.8) * .7), .3, .8)
    dip(out, .7, .35)
    put(out, both(bronze(110, 2.2, .9, .5, 1.0), bell('A3', 1.8, 1.4, .3) * .5), .7, 1.1)
    for note, who, at in (('A2', 'bass', .7), ('E3', 'tenor', .78), ('G3', 'tenor', .86), ('C#4', 'alto', .94)):
        put(out, choir(f'{note} 1.2 ua', who, 1, 3, effort=.35, attack=.12, release=.6), at, .42)
    put(out, oil(1.7, 330, 8, 7), .65, .55)
    put(out, inside(growl(1.0, (0, 40), (.5, 58), (1.0, 32), size=2, rough=.4)), .9, .3)
    return room(out, 1.3, .28, 2600)


def ability_returns():
    """It comes home (0.4 s)."""
    out = silence(1.9)
    for k in range(9):
        put(out, glass(1000 + 300 * k, .4, 9, .004), .045 * k, .10 + .014 * k)
    put(out, back(oil(.5, 420, 7, -6)) * np.linspace(.3, 1, int(SR * .5))[:int(SR * .5)], 0, .5)
    put(out, swish(.36, 400, 5200, .9), 0, .26)
    dip(out, .4)
    put(out, both(inside(thud(96, 600, .3), .4), slap(130, 2400) * .6, bowl('E4', 1.2, .004) * .35, bell('A3', 1.3, 2, .5, False) * .5, glass(1319, 1.2, 4) * .2), .4, 1.0)
    put(out, breath(.5, True, 1.0), .42, .35)
    put(out, sing('E3 .5 ha, A3 1.1 a', 'tenor', .4, effort=.3, breathy=.3, attack=.04, release=.3), .44, .7)
    return room(out, 1.0, .26, 3600)


def eat_corruption():
    """Everything foul is drawn out of someone like a thread (until 0.8 s), and goes down (0.9 s)."""
    out = silence(2.0)
    put(out, slurp(.85, 380, 1250, 20) * np.linspace(.5, 1, int(SR * .85)), 0, .8)
    put(out, bubbles(.85, 34, 170, 700, .06), 0, .8)
    t = axis(.85)
    drone = kit.throat(line(.85, (0, 98), (.85, 172)) * (1 + .03 * np.sin(TAU * 11 * t) + .03 * wander(.85, 30)), .8, 5000)[0]
    put(out, through(drone, (480, 120, 1), (1300, 260, .5), (2700, 500, .2)) * hill(.85, .7), 0, .34)                         # it does not want to
    put(out, whispers(.8, 4, 6) * hill(.8, .6), 0, .3)
    put(out, both(smack(1, 1.4), swallow(1.7, .9)), .9, 1.05)
    put(out, inside(gurgle(.4, 100, 60, 1.8)), 1.3, .45)
    put(out, noise(.5, 2500, 9500) * hill(.5, .2, .6, 1.6), 1.25, .10)
    return room(out, .6, .18, 2400)


# ------------------------------------------------------------------ key 6: Sea Monster and Hydra

def maelstrom():
    """Eight seconds in which the ground is the sea, and the sea has a throat."""
    long = 8.3
    out = silence(long)
    put(out, both(crack(.6, 170), stones(.7, 12, 80, 380) * .9, boom(44, 1.4, 3.5)), 0, 1.0)
    put(out, sea(long, 3, 1.7, .4) * np.interp(axis(long), (0, .8, 7.2, long), (.4, 1, 1, 0)), 0, 1.0)
    put(out, whirl(long, .7, 1.9, 1.5, 620) * np.interp(axis(long), (0, 1, 7.4, long), (.2, 1, 1, 0)), 0, 1.0)
    turn = np.sin(TAU * np.cumsum(line(long, (0, .7), (long, 1.9))) / SR)
    put(out, grind(long, (0, 10), (4, 30), (long, 12), stone=((150, 50, 1), (330, 80, .9), (720, 150, .5), (1500, 380, .18))) * (.4 + .6 * np.clip(turn, 0, 1)) * shape(long, .5, 1.0), 0, .35)
    for at in np.arange(.5, 7.3, .62):                                 # what it carries
        put(out, stones(.3, 3, 110, 520), at + chance(0, .3), chance(.2, .5))
    for at, long_ in ((.9, 1.8), (3.4, 2.0), (5.8, 1.7)):
        put(out, hollow(roar(long_, 5, (0, 42), (long_ * .4, 66), (long_, 38), torn=.9, air=.5), 3), at, .42)
    put(out, sub(line(long, (0, 38), (4, 47), (long, 33)), long, .8, 1.2, 1.7), 0, .32)
    return room(out, 1.4, .22, 2000)[:int(SR * long)] * shape(long, .003, .5)


def maelstrom_eats(i):
    """One of them has reached the middle (0.15 s)."""
    out = silence(1.0)
    put(out, splash(.3, 200, 4200, 8), 0, .4)
    put(out, both(snap(2.2, .6, 8), noise(.05, 300, 4000) * dies(.05, 60, .0006) * .6), .15, 1.2)
    put(out, swallow(1.7 + .2 * i, 1), .3, .8)
    put(out, bubbles(.5, 16, 110, 420, .09), .35, .7)
    return room(out, .6, .2, 1900)


def maelstrom_ends():
    """It runs out through the floor, and the floor is a floor again."""
    out = silence(2.5)
    put(out, sea(1.8, 1, 1.4, .3) * line(1.8, (0, 1), (1.8, 0)), 0, .8)
    put(out, whirl(1.5, 2.2, 5.5, 1, 900) * line(1.5, (0, .8), (1.2, .5), (1.5, 0)), 0, .7)
    t = axis(.5)
    put(out, slurp(.5, 420, 1500, 24) * (t / .5), 1.05, .5)              # the last of it
    put(out, both(hard(thud(56, 460, .6), 2.2), stones(.6, 10, 90, 420, .6) * .7), 1.55, .9)
    return room(out, 1.0, .22, 2200)


def swallow_whole():
    """Jaws (0.25 s), a long way down (from 0.45 s), and then it knocks, from inside (1.3 s)."""
    out = silence(2.4)
    put(out, both(creak(.24, 10, 44, 3.2), draws(.25, 3, .9, 180, 600)), 0, .7)
    put(out, snap(3.4, .8, 10), .25, 1.3)
    dip(out, .45, .35)
    put(out, both(swallow(3.4, .8), smack(1, 3) * .9), .45, 1.1)
    for k, at in enumerate((1.3, 1.44, 1.78)):
        put(out, inside(both(thud(110, 700, .2), bone(420, .1) * .5), .8, 480), at, 1.2 - .2 * k)
    put(out, inside(sing('A3 .3 ha, F3 .5 ax', 'tenor', .5, effort=.8, release=.1), .9, 460), 1.42, .7)
    put(out, inside(growl(.9, (0, 36), (.9, 26), size=3, rough=.5)), 1.45, .5)
    return room(hard(out, 1.15), .8, .2, 1900)


def spat_out():
    """It did not agree with them (0.2 s)."""
    out = silence(1.5)
    put(out, inside(belch(.22, (0, 60), (.2, 150), size=1.8, wet=.6), .2, 1500), 0, .8)
    put(out, both(roar(.6, 3, (0, 130), (.12, 160), (.6, 60), air=.7), noise(.1, 260, 5000) * dies(.1, 32, .001), hard(thud(68, 700, .4), 2)), .2, 1.1)
    put(out, splash(.6, 240, 4600, 16), .21, .7)
    put(out, bent(noise(.8, 200, 2800) * hill(.8, .2, .6, 1.4), line(.8, (0, 3), (.8, -8))), .24, .5)
    return room(out, .7, .2, 2600)


def breach_dives():
    """The ground lets them in (0.15 s)."""
    out = silence(1.5)
    put(out, both(grind(.2, (0, 30), (.2, 80)) * .6, swish(.15, 200, 2400, .9) * .5), 0, .5)
    put(out, both(hard(thud(58, 560, .5), 2.2), splash(.7, 110, 2600, 16) * .9, stones(.5, 10, 100, 560, .6) * .7), .15, 1.1)
    put(out, opening(noise(1.1, 60, 3000), (0, 2600), (.25, 600), (1.1, 140), steep=3) * line(1.1, (0, 1), (1.1, 0)), .16, .7)
    put(out, bubbles(.9, 16, 70, 300, .1, .8), .3, .7)
    return room(out, .8, .2, 1900)


def breach_swims(i):
    """Only a fin, and what it cuts through."""
    long = .85
    out = filtered(noise(long, 60, 6000), (0, (150, 60, 1), (420, 130, .6), (1500, 500, .12)), (long * .5, (210 + 40 * i, 70, 1), (560, 160, .7), (2100, 700, .2)), (long, (150, 60, 1), (420, 130, .6), (1500, 500, .12)), floor=.02)
    out += grind(long, (0, 34), (long, 40), stone=((170, 50, 1), (390, 90, .8), (900, 200, .35))) * .5
    out += crumbs(long, 40, 500, 3600, .012) * .45
    put(out, stones(long - .2, 4, 120, 480), chance(0, .1), .4)
    out += noise(long, 30, 110) * .5
    return runs_on(out, .35)


def breach_up():
    """Out of the ground (0.1 s), and the jaws shut over it (0.4 s). Then the ground comes down again."""
    out = silence(2.8)
    put(out, both(crack(.5, 130), hard(thud(48, 620, .8), 2.6), noise(.5, 50, 2800) * dies(.5, 8, .002) * .8), .1, 1.0)
    put(out, grind(.12, (0, 60), (.12, 110)), 0, .4)
    put(out, opening(noise(.42, 70, 7000), (0, 400), (.3, 5200), (.42, 3000), steep=2) * hill(.42, .75), .02, .6)
    put(out, roar(.7, 4.5, (0, 90), (.25, 132), (.7, 60), torn=1, air=.6), .1, .6)
    put(out, snap(4.6, .9, 12), .4, 1.9)
    put(out, both(boom(38, 1.6, 3), noise(.8, 40, 500) * dies(.8, 6, .002)), .4, .8)
    put(out, stones(1.3, 26, 80, 620, .55), .75, .9)
    put(out, sea(1.6, 1, 1.6, .3) * line(1.6, (0, 1), (1.6, 0)), .6, .5)
    return room(hard(out, 1.2), 1.3, .24, 2000)


def seal_eaten():
    """Teeth in it (0.3 s), then it is not there any more (0.7 s)."""
    out = silence(2.6)
    for note, gain in (('D4', .5), ('A4', .4), ('E5', .25)):           # it hums, as such things do
        put(out, bent(rubbed(note, .75, .02, .04), line(.75, (0, 0), (.3, .1), (.75, -1.6))), 0, gain * .6)
    put(out, creak(.28, 12, 48, 3), 0, .5)
    put(out, both(snap(3, .5, 9), crack(.5, 700) * .9, shards(12, .4, 1400, 5200) * .6), .3, 1.2)
    for k in range(4):
        put(out, crack(.2, 500 + 150 * k), .42 + .06 * k, .4)
    dip(out, .7)
    put(out, both(shards(20, .6, 1100, 6000) * .8, inside(thud(60, 500, .5), .4)), .7, 1.3)
    put(out, bent(bell('D4', 1.4, 1.6, .3), line(1.4, (0, 0), (1.4, -14))), .7, .5)
    put(out, swallow(2.6, .4), .86, .95)
    return room(out, 1.2, .26, 3000)


def eats_characteristic():
    """A crystal cracks between the teeth (0.2 s), and goes down, shining (0.6 s). It will take three minutes."""
    out = silence(3.0)
    put(out, both(bowl('A4', .5, .02) * .4, glass(1760, .5, 8) * .3), 0, .5)
    put(out, both(snap(1.2, .3, 5), crush(.35, 1200, 8000, 16), crack(.3, 1100) * .8), .2, .9)
    for k in range(8):
        put(out, glass(chance(1600, 4600), .7, 7), .2 + .035 * k, chance(.10, .2))
    put(out, swallow(1.9, .5), .6, 1.0)
    put(out, oil(2.0, 280, 9, 5, 1.3), .7, .8)
    put(out, sub(line(1.9, (0, 55), (1.9, 41)), 1.9, .4, .8, .9), .7, .30)
    put(out, inside(growl(1.4, (0, 38), (.6, 56), (1.4, 30), size=2.2, rough=.4)), 1.0, .5)
    return room(out, 1.4, .3, 2800)


def head_grows():
    """There is room for one more (0.6 s)."""
    out = silence(2.3)
    put(out, sinew(.62, 1.8) * np.linspace(.5, 1, int(SR * .62)), 0, .7)
    dip(out, .6)
    put(out, both(rip(.16, .8) * .7, slap(120, 1800), smack(1, 2), bone(420, .1) * .5), .6, 1.3)
    put(out, roar(.95, 2.4, (0, 58), (.3, 118), (.95, 66), air=.5), .62, .8)
    put(out, hiss_(.8, 1.4), .95, .35)
    put(out, bronze(146.8, 1.4, 1.4, .8, .1), .6, .28)
    return room(out, .9, .22, 2600)


def head_falls():
    """It dies for them (0.05 s), and lies there (0.5 s). Where it was, two small ones look round (0.8 and 1 s)."""
    out = silence(2.1)
    put(out, swish(.05, 900, 6000, .8), 0, .3)
    put(out, both(noise(.06, 700, 9000) * dies(.06, 55, .0006), rip(.12, 1.2) * .6, bone(420, .1) * .7), .05, 1.0)
    put(out, bent(roar(.5, 2.4, (0, 140), (.5, 62), air=.5), line(.5, (0, 2), (.5, -8))), .06, .65)
    put(out, both(hard(thud(66, 560, .5), 2.2), slap(74, 900) * .7, stones(.25, 4, 140, 500) * .5), .5, 1.0)
    for k, at in enumerate((.8, 1.0)):
        put(out, both(sinew(.2, .8) * .5, smack(1, 1)), at - .02, .6)
        put(out, hiss_(.4, .6), at, .5 + .25 * k)
        put(out, bent(roar(.35, .9, (0, 120), (.35, 170), air=.4), 3 * np.ones(int(SR * .35))), at + .03, .3)
    return room(out, .7, .2, 2800)


def heads(i):
    """They are there. They breathe."""
    out = silence(1.2)
    put(out, both(breath(.7, bool(i % 2), .62), smack(1, 1.5) * .15), 0, .6)
    put(out, inside(growl(.9, (0, 32), (.45, 40 + 5 * i), (.9, 30), size=2.2, rough=.6, wet=.3)), 0, .6)
    put(out, hiss_(.45, 1.2, .1), .3 + .15 * i, .34)
    put(out, smack(1, 1.8), .78, .2)
    return room(out, .5, .18, 2200)


def nine_strikes():
    """Nine throats, and none of them sings the same. They strike one after another (from 0.2 s, one every 0.1 s: each strike also has its own sound)."""
    out = silence(2.6)
    for k in range(9):
        size = (5, 2.2, 3.4, 1.5, 2.8, 4, 1.8, 2.5, 1.2)[k]
        long = chance(.95, 1.5)
        put(out, roar(long, size, (0, chance(70, 95)), (long * .3, chance(110, 165)), (long, chance(54, 80)), torn=chance(.5, 1), air=.45, open_=chance(.85, 1.2)), 0 if k == 0 else chance(0, .1), .5)
    for k in range(3):
        put(out, hiss_(chance(.7, 1.1), chance(.8, 1.6)), chance(.02, .2), .22)
    dip(out, .2, .35, .05)
    put(out, both(hard(thud(50, 600, .7), 2.4), noise(.05, 300, 6000) * dies(.05, 60, .0005)), .2, 1.0)
    for k in range(9):
        put(out, snap(chance(1.4, 2.8), .4, 5), .2 + .1 * k, 1.0 if k == 0 else chance(.45, .75))
    put(out, bronze(98, 2.2, 1, 1, .3), .2, .5)
    return room(hard(out, 1.2), 1.4, .26, 2400)


def head_strikes(i):
    """One of them (0.2 s)."""
    out = silence(1.0)
    put(out, both(hiss_(.24, 1.1, .1) * .8, swish(.19, 260, 3800, .85) * .6), 0, .45)
    put(out, roar(.5, 1.7 + .5 * i, (0, 96 + 12 * i), (.18, 140), (.5, 66), air=.4), .02, .5)
    put(out, snap(1.7 + .3 * i, .6, 7), .2, 1.4)
    put(out, inside(crush(.12, 400, 2600, 6), .3, 1400), .21, .4)
    return room(out, .5, .16, 2600)


def head_strikes_own(i):
    """The one in the middle has no face. It only has a mouth (0.2 s)."""
    out = silence(1.3)
    put(out, both(breath(.2, True, .7) * .8, creak(.19, 18, 60, 1.6) * .6), 0, .5)
    put(out, sing([(0, .24, 45 + 2 * i, 'a', 1.1)], 'bass', effort=.9, scoop=3, whisper=.35, breathy=.3, attack=.03, release=.04, size=.8), 0, .5)
    put(out, both(snap(2.4, .6, 10), bone(480, .1) * .6), .2, 1.6)
    put(out, swallow(1.2, .4), .44, .55)
    put(out, whispers(.5, 4, 6), .5, .14)
    return room(hard(out, 1.15), .7, .18, 2400)


# ------------------------------------------------------------------ the Mythical Forms

def form_4():
    """A Sea Monster: it breaks the surface where no water is (0.1 s), and something ten blocks long turns over in it."""
    out = silence(3.6)
    put(out, inside(growl(.1, (0, 40), (.1, 60), size=5, rough=.5)), 0, .4)
    put(out, both(rip(.3, .6), hard(thud(48, 520, .7), 2.4), splash(.9, 100, 3200, 20)), .1, 1.5)
    put(out, stones(1.0, 12, 90, 420, .7), .12, .5)
    put(out, sinew(.9, 2.6) * np.linspace(1, .4, int(SR * .9)), .15, .8)
    put(out, sea(3.2, 2, 1.8, .4), .05, .6)
    put(out, hollow(roar(2.3, 6, (0, 58), (.6, 98), (1.5, 74), (2.3, 44), torn=.7, air=.4), 3), .45, .75)
    put(out, bent(sing('D2 1.6 oa, A1 .9 u', 'bass', .8, effort=.6, size=.62, attack=.3, release=.5, vibrato=.1, scoop=-4), line(2.1, (0, 0), (1.2, 3), (2.1, -4))), .9, .45)              # as whales do
    return room(hard(out, 1.15), 1.6, .28, 1900)


def form_3():
    """A Hydra: nine necks, one after another, and each has something to say."""
    out = silence(3.8)
    put(out, sinew(1.5, 1.8), 0, .35)
    for k in range(9):
        at, size = .02 + .19 * k, (3.6, 2.6, 2.1, 3, 1.6, 2.4, 1.9, 2.8, 4.4)[k]
        put(out, both(slap(chance(90, 130), 1500) * .8, smack(1, 1.8) * .6, bone(chance(300, 560), .09) * .5), at, .3 if k < 2 else .55)
        long = 2.7 - at if k < 8 else 1.4
        long = min(long, chance(.8, 1.3))
        put(out, roar(long, size, (0, 70), (long * .3, chance(104, 150)), (long, 60), torn=chance(.5, .9), air=.4), at + .02, .16 if k < 2 else .68 if k == 8 else .28)
        if k % 2:
            put(out, hiss_(.7, chance(.8, 1.5)), at + .1, .26)
    dip(out, .4, .2, .09)
    for at, big in ((.15, .5), (.35, .2), (.4, 2.2), (.55, .7), (.75, .7)):                       # the ground breaks, four times beside it and once right under it
        put(out, both(hard(thud(70 - 11 * big, 520, .3 + .2 * big), 2), stones(.35, 4, 100, 460) * .5), at, .6 * big)
    put(out, both(hard(thud(46, 480, .8), 2.2), bronze(82.4, 2.0, .9, 1.1, .4)), 1.66, .8)
    return room(hard(out, 1.15), 1.5, .26, 2400)


def form_2():
    """The Angel of Devouring: light, dust and sound fall into one point; it opens (0.5 s), with teeth round it, and something in there sings."""
    out = silence(3.7)
    put(out, both(rip(.3, .5) * .5, bone(300, .1) * .5, inside(thud(70, 500, .3)) * .4), 0, .6)
    put(out, back(bronze(110, .5, 1.2, .8, 0)), 0, .5)
    put(out, whirl(3.5, .8, 3.0, 1.2, 800) * shape(3.5, .4, 1.0), 0, .8)
    dip(out, .5, .1, .08)
    put(out, both(boom(41, 1.8, 2.4), bronze(73.4, 2.6, .7, 1.2, .5), snap(4, .8, 9) * 1.1), .5, 1.25)
    for k in range(14):                                                # its teeth, all round
        put(out, both(bone(420 + 45 * k, .1, .8), glass(1500 + 130 * k, .5, 10) * .10), .56 + .045 * k, .5)
    put(out, draws(2.8, 4, .35, 170, 560), .6, .6)
    for note, who, gain in (('D2', 'bass', .8), ('G#2', 'bass', .6), ('D3', 'tenor', .6), ('A3', 'tenor', .4), ('Eb4', 'alto', .45), ('G#4', 'soprano', .3)):
        put(out, choir(f'{note} 2.1 ou', who, 1, 4, effort=.45, attack=.4, release=.8, breathy=.15), .7, gain * .8)
    put(out, whispers(1.8, 6), 1.1, .22)
    return room(out, 2.2, .34, 2200)


def form_1():
    """The Chaos Gastric Juices: a body forgets that it had edges."""
    out = silence(4.0)
    put(out, both(sinew(.5, 1.4) * .6, inside(growl(1.0, (0, 60), (.4, 90), (1.0, 40), size=2.5, rough=.8))), 0, .7)
    for k in range(9):
        put(out, gurgle(chance(.35, .8), chance(60, 130), chance(50, 210), 2.6), .2 + .24 * k, .8)
    put(out, bubbles(3.2, 130, 80, 560, .11), .3, .9)
    put(out, noise(2.6, 1600, 9500) * hill(2.6, .45) * (.4 + .6 * np.clip(wander(2.6, 26) + .2, 0, 1)), .7, .22)
    put(out, oil(3.2, 170, 11, 7, 1.4), .4, 1.0)
    put(out, splash(1.2, 120, 3600, 26), .9, .6)
    put(out, sea(3.0, 2, 1.4, .1), .6, .5)
    put(out, bent(held_('A2', 2.6, 'oa'), line(2.75, (0, 0), (1.3, 2), (2.7, -5))), .7, .5)                                     # what is left of a voice
    return room(out, 1.6, .3, 2200)


def held_(note, seconds, vowel):
    return choir(f'{note} {seconds} {vowel}', 'tenor', 1, 4, effort=.35, attack=.4, release=.12, breathy=.2, size=.85, spread=.3)[:int(SR * (seconds + .15))]


def form_0():
    """The Tail Devourer: a ring that is a serpent that is a mouth. It finds its tail (1 s)."""
    out = silence(5.1)
    put(out, whirl(4.1, .5, 1.5, 2.2, 460) * shape(4.1, .5, 1.2), 0, .9)
    put(out, both(stones(.6, 7, 80, 360), inside(thud(56, 420, .5)) * .7), 0, .7)
    put(out, sinew(.9, 3), .1, .5)
    put(out, grind(1.0, (0, 8), (1.0, 32), stone=((120, 36, 1), (280, 60, .9), (640, 120, .6), (1500, 300, .3))) * hill(1.0, .8), 0, .55)
    put(out, roar(1.0, 6, (0, 50), (.8, 118), (1.0, 104), torn=.9, air=.5) * np.linspace(.4, 1, int(SR * 1.0)), 0, .7)
    dip(out, 1.0, .1, .1)
    put(out, snap(5.5, .9, 13), 1.0, 2.2)
    put(out, both(boom(36, 2.6, 1.8), bronze(65.4, 3.8, .5, 1.3, .8), bronze(98, 3.4, .7, 1.2, .2) * .5), 1.0, 1.1)
    for note, who, gain in (('C2', 'bass', .9), ('G2', 'bass', .8), ('C3', 'tenor', .7), ('F#3', 'tenor', .5), ('C4', 'alto', .45)):
        put(out, choir(f'{note} 2.6 oa', who, 1, 5, effort=.6, attack=.35, release=1.0, breathy=.12), 1.05, gain * .7)
    put(out, swallow(5, .5), 1.5, .8)
    put(out, sub(line(3.4, (0, 33), (3.4, 27)), 3.4, .1, 1.2, .5), 1.0, .4)
    return room(hard(out, 1.15), 2.4, .32, 1900)


def form_beats(shape_):
    """While it is worn. Two seconds, then the next two."""
    long = 2.35
    if shape_ == 4:                                                    # the sea turns over
        out = sea(long, 1, 1.8, .2) + whirl(long, .5, .5, 1.8, 300) * .4
        put(out, hollow(roar(1.3, 6, (0, 44), (.5, 60), (1.3, 40), torn=.5, air=.4), 3), .3, .3)
    elif shape_ == 3:                                                  # nine throats at rest
        out = silence(long)
        for k in range(5):
            put(out, inside(growl(chance(.9, 1.3), (0, chance(30, 46)), (.5, chance(44, 66)), (1.3, 32), size=chance(1.6, 4), rough=.6, wet=.2), .5, 900), .3 * k, .55)
        for k in range(4):
            put(out, hiss_(chance(.6, .9), chance(.8, 1.5), .1), .55 * k + chance(0, .1), .26)
        out += noise(long, 60, 420) * .10
    elif shape_ == 2:                                                  # it draws, and draws
        out = whirl(long, 1.0, 1.0, 1.3, 620) + draws(long, 4, .5, 170, 420) * .5
        for k in range(5):
            put(out, bone(chance(380, 900), .09), chance(.1, long - .3), .12)
        out += oil(long, 150, 6, 2) * .3
    elif shape_ == 1:                                                  # everything in it is still at work
        out = pot(long, .9, 2.6) * .9 + oil(long, 180, 9, 4, 1.3) * .8
        for k in range(4):
            put(out, gurgle(chance(.3, .6), chance(60, 120), chance(50, 180), 2.4), .1 + .5 * k, .6)
        out += noise(long, 2000, 9000) * np.clip(wander(long, 24), 0, 1) * .07
    else:                                                              # it turns, and eats
        out = whirl(long, .5, .5, 2.2, 380) + grind(long, (0, 12), (long, 12), stone=((130, 40, 1), (300, 70, .8), (700, 140, .4))) * .35
        out += both(*[choir(f'{note} {long - .2} o', 'bass', 1, 3, effort=.25, attack=.4, release=.2)[:len(out)] for note in ('C2', 'G2')])[:len(out)] * .45
        put(out, inside(snap(3.5, .4, 6), .3, 900), 1.0, .28)
    return runs_on(out[:int(SR * long)])


def form_ends():
    """What is left over is a person, more or less (0.6 s)."""
    out = silence(2.2)
    put(out, back(whirl(.6, 3, 1, 1.4, 700)) * np.linspace(.3, 1, int(SR * .6)), 0, .36)
    put(out, sinew(.5, 1.4), .08, .55)
    dip(out, .6)
    put(out, both(hard(thud(62, 520, .5), 2), swallow(2.2, .5), smack(1, 2) * .8, bone(380, .1) * .5), .6, 1.2)
    put(out, both(cloth(.4, 18), breath(.6, False, .9)), 0.95, .55)
    put(out, sing('A2 1.1 xa', 'bass', .5, effort=.2, breathy=.35, scoop=-1.5, attack=.04, release=.25), 1.0, .5)
    put(out, stones(.4, 5, 130, 520), .62, .35)
    return room(out, .9, .22, 2300)


def ring_closes():
    """Every ten seconds the great ring bites its own tail (0.5 s), and everyone near it is a little less."""
    out = silence(3.6)
    put(out, whirl(.52, 1.5, 4, 2, 620) * np.linspace(.3, 1, int(SR * .52)), 0, .8)
    put(out, creak(.5, 7, 34, 5), 0, .7)
    put(out, both(snap(4.8, .8, 12), hard(thud(44, 500, .8), 2.4)), .5, 1.7)
    put(out, bronze(73.4, 2.8, .7, 1.2, .5), .5, .8)
    put(out, swallow(4, .5), .85, .9)
    put(out, oil(1.7, 200, 8, 4), .9, .4)
    return room(hard(out, 1.15), 1.6, .26, 2000)


# ------------------------------------------------------------------ the list

SOUNDS = {
    'maw': (maw,), 'maw_shuts': (maw_shuts,), 'swallowed': several(swallowed, 3), 'spit': several(spit, 3), 'digested': several(digested, 2), 'overeats': (overeats,), 'creeper_burst': (creeper_burst,), 'ender_blink': several(ender_blink, 2), 'deprive': (deprive,),
    'deprived': several(deprived, 2), 'ability_eaten': (ability_eaten,), 'ability_returns': (ability_returns,), 'eat_corruption': (eat_corruption,),
    'maelstrom': (maelstrom,), 'maelstrom_eats': several(maelstrom_eats, 3), 'maelstrom_ends': (maelstrom_ends,), 'swallow_whole': (swallow_whole,), 'spat_out': (spat_out,),
    'breach_dives': (breach_dives,), 'breach_swims': several(breach_swims, 3), 'breach_up': (breach_up,), 'seal_eaten': (seal_eaten,), 'eats_characteristic': (eats_characteristic,),
    'head_grows': (head_grows,), 'head_falls': (head_falls,), 'heads': several(heads, 3), 'nine_strikes': (nine_strikes,), 'head_strikes': several(head_strikes, 4),
    'head_strikes_own': several(head_strikes_own, 2),
    'form_4': (form_4,), 'form_3': (form_3,), 'form_2': (form_2,), 'form_1': (form_1,), 'form_0': (form_0,),
    **{f'form_beats_{n}': (lambda n=n: form_beats(n),) for n in (4, 3, 2, 1, 0)}, 'form_ends': (form_ends,), 'ring_closes': (ring_closes,),
}

SUBTITLES = {
    'maw': 'A mouth opens far too wide', 'maw_shuts': 'A great mouth shuts', 'swallowed': 'Something is swallowed', 'spit': 'Something is spat out', 'digested': 'A stomach at work',
    'overeats': 'Something goes off inside', 'creeper_burst': 'Someone goes off, and is still there', 'ender_blink': 'Someone is elsewhere', 'deprive': 'An ability is torn out', 'deprived': 'Torn scraps tinkle', 'ability_eaten': 'An ability is eaten', 'ability_returns': 'An ability comes home',
    'eat_corruption': 'Something foul is slurped', 'maelstrom': 'The ground turns like water', 'maelstrom_eats': 'The maelstrom swallows', 'maelstrom_ends': 'A maelstrom drains',
    'swallow_whole': 'Someone is swallowed whole', 'spat_out': 'Someone is spat out', 'breach_dives': 'Something dives into the ground', 'breach_swims': 'A fin cuts the ground',
    'breach_up': 'Jaws break through the ground', 'seal_eaten': 'A seal is eaten', 'eats_characteristic': 'A crystal is chewed', 'head_grows': 'A head grows', 'head_falls': 'A head falls',
    'heads': 'Many heads breathe', 'nine_strikes': 'Nine heads roar', 'head_strikes': 'A head strikes', 'head_strikes_own': 'A faceless head bites', 'form_4': 'A sea monster rises',
    'form_3': 'A hydra rises', 'form_2': 'A vortex of teeth opens', 'form_1': 'A body dissolves', 'form_0': 'A serpent finds its tail', 'form_beats_4': 'Something swims below',
    'form_beats_3': 'Nine throats growl', 'form_beats_2': 'A vortex turns', 'form_beats_1': 'Something digests', 'form_beats_0': 'A great ring turns', 'form_ends': 'A monster is gone',
    'ring_closes': 'The great ring closes',
}

QUIET = {'swallowed': 1.5, 'spit': 1, 'digested': 4, 'deprived': 4, 'maelstrom_eats': 1, 'maelstrom_ends': 1, 'breach_swims': 4, 'heads': 3, 'ender_blink': 1.5, 'head_strikes': .5, 'eats_characteristic': .5, 'maw': .5,
         'form_beats_4': 7, 'form_beats_3': 7, 'form_beats_2': 7, 'form_beats_1': 7, 'form_beats_0': 7, 'form_ends': 1.5}
LOUD = {'maelstrom': 1, 'breach_up': 2, 'nine_strikes': 2, 'form_4': 1, 'form_3': 1.5, 'form_2': 1, 'form_0': 2.5, 'ring_closes': 1.5, 'swallow_whole': .5}
FAR = {'maelstrom': 32, 'breach_up': 40, 'nine_strikes': 40, 'form_4': 40, 'form_3': 48, 'form_2': 48, 'form_1': 40, 'form_0': 64, 'ring_closes': 40}
HITS = {
    'maw_shuts': (2,), 'swallowed': (5,), 'creeper_burst': (0,), 'ender_blink': (0,), 'spit': (2,), 'overeats': (3,), 'deprive': (8,), 'ability_eaten': (6, 14), 'ability_returns': (8,), 'eat_corruption': (18,), 'maelstrom': (0,), 'maelstrom_eats': (3,),
    'swallow_whole': (5, 9, 26), 'spat_out': (4,), 'breach_dives': (3,), 'breach_up': (2, 8), 'seal_eaten': (6, 14), 'eats_characteristic': (4, 12), 'head_grows': (12,), 'head_falls': (1, 10, 16, 20),
    'nine_strikes': (4,), 'head_strikes': (4,), 'head_strikes_own': (4,), 'form_4': (2,), 'form_3': (8,), 'form_2': (10,), 'form_0': (20,), 'form_ends': (12,), 'ring_closes': (10,),
}
RUNS = {'breach_swims': 10, 'form_beats_4': 40, 'form_beats_3': 40, 'form_beats_2': 40, 'form_beats_1': 40, 'form_beats_0': 40}
