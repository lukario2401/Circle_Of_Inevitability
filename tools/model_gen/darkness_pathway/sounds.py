"""Synthesizes the sounds of the Darkness pathway and writes their events into sounds.json and their subtitles into the language file.

    python3 tools/model_gen/darkness_pathway/sounds.py src/main/resources/assets/circle_of_inevitability [--only knell,reap] [--sheet out.png] [--list docs/pathways/darkness_pathway/EFFECTS.md]

Nothing is copied from anywhere: every sound is put together from the building blocks in ../sound_kit.py (which also says how to add one).
How the five authorities sound: Darkness: the world gets duller, as if you went under, and far away a bell. Spirits: somebody hums in the next room. Concealment: rubber on
paper, then nothing at all. Misfortune: a thread that snaps. Horror: breathing, right behind you.
"""
import os
import sys

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..'))

from sound_kit import *  # noqa: E402,F401,F403


# ------------------------------------------------------------------ how the five authorities sound

def a_darkness():
    """The world goes under: everything duller, far away a bell."""
    air = level(lowpass(noise(1.0), 2600) * np.linspace(1, 0, n_of(1.0)) ** 2)
    return room(mixed(3.0, (went_under(air, 700), 0, .4), (level(sweep(noise(.7), lambda p: 2400 * .1 ** p, .8)), 0, .5), (sub(1.4, 46), .1, .7), (far_bell(110, 2.6, 900), .35, .9)), 1.8, .3, 1700)


def a_spirit():
    return room(hummed([(0, 262), (.3, 294), (.6, 247), (1, 220)], 1.8, 1100), 1.4, .45, 1500)


def a_concealment():
    return cut_dead(room(mixed(1.2, (rubbing(.75, 4), 0, 1)), .3, .1, 4000), .78)


def a_misfortune():
    return room(string_snaps(330, .35), .5, .16, 6000)


def a_horror():
    return room(mixed(1.6, (breath(1.3), 0, 1), (sub(1.2, 41), .05, .35)), .3, .1, 3000)


# ------------------------------------------------------------------ the Tide, Calm, Horror

def tide_rises(v):
    return room(went_under(mixed(1.1, (waves(1.0, 110, 700 + 160 * v, 2), 0, 1), (level(bubbles(.5, 7, 120, 380 + 60 * v, .1)), .2, .4), (sub(.9, 44 + 3 * v), 0, .7)), 900), .8, .25, 1400)


def goes_under():
    """The water closes over somebody, and then one hears nothing but the bell."""
    return room(mixed(3.2, (plunge(1.2, 1.2), 0, 1), (went_under(waves(1.6, 80, 500, 2), 420), .5, .5), (far_bell(82, 2.4, 620), .7, .8)), 1.6, .3, 1500)


def melts():
    return room(mixed(2.0, (level(squelch(.9, 900, 110, 14)), 0, .8), (level(bubbles(1.5, 34, 90, 420, .1)), .1, .7), (went_under(waves(1.6, 80, 420, 2)), .3, .5)), .9, .24, 1600)


def wakes():
    """Somebody comes up again: they tear the surface open and gasp."""
    return room(mixed(1.3, (level(sweep(noise(.4), lambda p: 300 + 3600 * p ** 2, .8) * np.linspace(.1, 1, n_of(.4))), 0, .6), (plunge(.5, .6), .32, .6), (breath(.6, True, .3), .38, .7)), .6, .2, 5200)


def calm():
    return room(mixed(2.0, (level(harp(392, 1.4)), 0, .4), (level(harp(293.7, 1.5)), .16, .4), (hummed([(0, 196), (.5, 220), (1, 196)], 1.7, 800), .1, .6), (level(lowpass(noise(1.6), 500) * env(1.6, .5, .7)), 0, .15)), 1.5, .36, 2600)


def horror():
    n = n_of(1.0)
    strings = sum(level(tone(glide(f, f * (1.03 + .03 * i), 1.0), 1.0)) for i, f in enumerate((740, 787, 831, 1480))) * (1 + .5 * np.sin(np.arange(n) * 2 * np.pi * 11 / 44100)) * np.linspace(.2, 1, n) ** 2 * decay(n, 3)
    return room(mixed(1.6, (level(strings), 0, .28), (breath(.8, True), .1, .7), (thump(52, .4, .5, .1), .95, 1)), .7, .22, 4200)


# ------------------------------------------------------------------ key 1: Night

def crescent(v):
    """It is silent: only the air that closes behind it."""
    return room(mixed(.6, (level(whoosh(.36, 240, 1500 + 250 * v, .4, .5)), 0, .8), (tone(glide(620 + 70 * v, 240, .3, .7), .3) * decay(n_of(.3), .08), 0, .25), (sub(.4, 62, .02, .2), 0, .5)), .5, .16, 2600)


def crescent_hit(v):
    return room(mixed(.6, (body(.07, 300, 3200), 0, .8), (level(whoosh(.16, 900, 4200, .1, .5)), 0, .6), (thump(96 - 8 * v, .16, .5, .05), 0, .9), (level(squelch(.2, 1200, 320, 38)), .01, .3)), .4, .14, 3600)


def crescent_back():
    return room(mixed(.8, (level(reverse(whoosh(.5, 220, 1700, .4, .5))), 0, .9), (tone(glide(260, 560, .4), .4) * env(.4, .1, .1), .05, .2)), .5, .18, 2600)


def wound_opens():
    return room(mixed(.9, (level(sweep(noise(.2), lambda p: 5200 * .3 ** p, .5)), 0, .6), (body(.12, 260, 2800), .06, 1), (level(squelch(.5, 1500, 200, 26)), .06, .6), (thump(74, .3, .5, .07), .06, 1)), .5, .15, 3200)


def lights_out():
    """Somebody blows out a candle, and the world is duller afterwards."""
    puff = level(lowpass(noise(.3), 1300) * env(.3, .03, .18))
    hiss = level(highpass(noise(.6), 3000) * decay(n_of(.6), .14))
    return room(mixed(1.6, (puff, 0, 1), (hiss, .14, .25), (went_under(level(noise(1.0) * decay(n_of(1.0), .3)), 340), .12, .6), (sub(1.0, 50, .05, .7), .12, .5)), .8, .22, 2200)


def light_returns():
    return room(mixed(.9, (level(crackle(.4, 14, 1200, 6000)), 0, .5), (level(lowpass(noise(.6), 900) * env(.6, .08, .4)), .03, .6), (chime(1318.5, .6, .8), .08, .2)), .4, .15, 5000)


def ask_the_night():
    return room(mixed(2.4, (far_bell(147, 2.2, 1100), 0, .7), (whisper(1.6, 9, 800, 2800, 3), .15, .4), (swell(hum(73, 2.0, 1.1), .4, .5), 0, .25)), 1.8, .42, 2400)


def hair_grows():
    """Thousands of hairs over each other: a hiss that comes nearer."""
    n = n_of(1.3)
    x = bandpass(noise(1.3), 1700, 7400) * (.4 + 5 * np.abs(lowpass(noise(1.3), 32))) * np.linspace(.15, 1, n) ** 1.3
    return room(mixed(1.6, (level(x) * env(1.3, .05, .1), 0, .8), (level(creak(1.0, 18, 44)), .2, .25), (level(whoosh(.5, 400, 2600, .7, .6)), .85, .6)), .6, .2, 5200)


def hair_holds():
    return room(mixed(1.0, (level(creak(.7, 30, 58)), 0, .6), (level(rustle(.6, 10)), 0, .4), (thump(90, .2, .5, .05), 0, .6)), .5, .16, 3200)


def jaws_open():
    """The dark under somebody opens: earth, a growl from below."""
    return room(mixed(1.3, (growl(56, 1.1, 1.2), 0, .9), (level(lowpass(noise(.9), 260) * env(.9, .1, .5)), 0, .8), (thump(46, .5, .6, .14), 0, .8)), .7, .2, 1900)


def jaws_shut():
    return room(np.tanh(mixed(1.2, (jaws(1.2), 0, 1.2), (body(.12, 240, 2600), 0, .8), (thump(50, .5, .6, .12), 0, 1.2)) * 1.4), .8, .2, 3400)


def jaws_eat():
    crunch = lambda: level(jaws(rnd().uniform(.7, 1.1)))
    return room(mixed(1.7, (crunch(), 0, .8), (crunch(), .34, .6), (crunch(), .62, .7), (growl(74, .8, .7), .8, .5), (level(squelch(.5, 1000, 180, 22)), .3, .4)), .5, .16, 3000)


def wolf_howl():
    return room(mixed(4.0, (howl(175, 349, 2.9), 0, .9), (howl(165, 330, 2.6), .25, .35), (growl(60, .6), 0, .25)), 3.0, .46, 2300)


def domain_opens():
    """A tide of darkness surges out: a wave as large as a house, and then the world is under water."""
    wave = level(sweep(noise(1.7), lambda p: 160 + 1900 * np.sin(np.pi * p ** .8) ** 2, .9) * swell(np.ones(n_of(1.7)), .45, .5))
    return room(mixed(4.2, (wave, 0, 1), (sub(2.6, 38, .4, 1.6), 0, 1), (far_bell(73.4, 3.2, 700), .9, .9), (went_under(waves(2.6, 70, 420, 3)), .9, .5), (level(bandpass(noise(1.6), 260, 1800)) * swell(np.ones(n_of(1.6)), .5, .5), 0, .8)), 2.4, .3, 2600)


def domain_turns():
    return room(mixed(1.8, (waves(1.4, 120, 1200, 2), 0, .8), (level(harp(220, 1.0)), .4, .3), (sub(1.4, 52), 0, .6)), 1.2, .3, 1800)


def domain_ends():
    return room(mixed(1.9, (level(reverse(waves(1.6, 100, 900, 2))) * np.linspace(1, .1, n_of(1.6)), 0, .8), (level(highpass(noise(.8), 1800) * env(.8, .4, .3)), .7, .12)), 1.2, .3, 2600)


def sword_drawn():
    """A second long: bone out of the depth. Everybody within 64 blocks hears it."""
    n = n_of(1.0)
    scrape = level(bandpass(noise(1.0), 900, 3600) * (.5 + 4 * np.abs(lowpass(noise(1.0), 24))) * np.linspace(.2, 1, n)) + .6 * level(creak(1.0, 40, 120))
    ring = mixed(2.2, (level(bone_ring(392, 1.8)), 0, .7), (bell(207.7, 2.2, 1.3, (1, 2.4, 3.1), 1.0), 0, .6), (bell(311.1, 2.0, 1.0), .01, .4))
    return room(mixed(3.6, (level(scrape), 0, .7), (level(drone(2.4, 41.2, (1, 1.5, 2))), 0, .7), (level(ring), .96, 1), (level(whoosh(.5, 500, 5200, .3, .5)), .9, .6)), 2.4, .36, 3600)


def sword_wave(v):
    """A wave of pure darkness: no edge in it, only weight."""
    x = mixed(1.9, (level(whoosh(.5, 160, 1700 - 200 * v, .35, .8)), 0, 1), (thump(42 - 2 * v, 1.0, .5, .3), .1, 1.3), (body(.5, 120, 1100), .1, .8), (level(bone_ring(349 - 30 * v, .8)), 0, .4), (went_under(waves(1.4, 70, 500, 2)), .2, .6))
    return room(np.tanh(x * 1.5), 1.6, .26, 1900)


def sword_ring():
    return room(np.tanh(mixed(3.0, (sword_wave(0), 0, 1), (sword_wave(1), .08, .8), (level(whoosh(1.6, 90, 1100, .3, .9)), .1, .9), (far_bell(65.4, 2.6, 800), .2, .8)) * 1.3), 2.0, .3, 1700)


def despair():
    """Every good effect ends: a chord goes out, tone by tone."""
    out = silence(1.8)
    for i, f in enumerate((784, 659.3, 523.3, 392)):
        place(out, cut_dead(level(bell(f, 1.4, 1.1)) * .5, .9 - .2 * i), 0)
    return room(mixed(2.0, (out, 0, .9), (sub(1.2, 44), .3, .7)), 1.0, .28, 3000)


def nightfall():
    """Night falls: every bird stops, a bell strikes far away, three times."""
    birds = cut_dead(grains(lambda: tone(glide(rnd().uniform(2400, 4200), rnd().uniform(2200, 4600), .09), .09) * env(.09, .02, .04), 14, 0, .8, (.1, .4))[:n_of(1.4)], .7)
    out = mixed(6.4, (level(birds), 0, .3), (level(sweep(noise(3.0), lambda p: 1600 * .08 ** p, .9)) * env(3.0, .6, 1.6), .5, .6), (sub(4.4, 36, 1.0, 2.0), .6, .9))
    for i in range(3):
        place(out, far_bell(98, 3.0, 900) * (.9 - .12 * i), 1.3 + 1.3 * i)
    return room(out, 2.8, .4, 1900)


def night_ends():
    return room(mixed(2.6, (swell(level(choir([220, 277.2, 329.6], 2.2, 'ah', 2, .8, .9)), .5, .3), 0, .6), (level(sweep(noise(2.0), lambda p: 220 + 2400 * p, .7)) * env(2.0, .8, .6), 0, .25)), 1.8, .36, 4200)


def eternal_rest():
    return room(mixed(4.0, (hummed([(0, 220), (.25, 262), (.5, 196), (.75, 220), (1, 147)], 3.0, 900), 0, .8), (far_bell(110, 3.0, 800), .9, .6), (level(lowpass(noise(.5), 240) * decay(n_of(.5), .1)), 2.6, .8), (sub(2.4, 41, .8, 1.2), .6, .6)), 2.4, .4, 1700)


def reap_windup():
    """One second: the scythe is lifted and the stars go out, one after another."""
    out = silence(1.1)
    for i in range(7):
        place(out, cut_dead(chime(2093 * 2 ** (-i / 6), .4, .8), .07) * .3, i * .12)
    return room(mixed(1.2, (out, 0, .6), (level(sweep(noise(1.0), lambda p: 2400 * .12 ** p, .7)) * np.linspace(.2, 1, n_of(1.0)), 0, .5), (level(creak(.8, 20, 44)), .05, .3), (swell(sub(1.1, 33, .8, .1), .9, .05), 0, .9)), .5, .16, 2600)


def reap():
    """The swing of the night scythe: the largest sound this Pathway has, and nothing rings after it."""
    n = n_of(.5)
    edge = level(sweep(noise(.5), lambda p: 700 + 6400 * np.sin(np.pi * p) ** 2, .35)) * np.sin(np.linspace(0, np.pi, n)) ** .7
    x = mixed(3.4, (edge, 0, .9), (level(whoosh(.8, 90, 1400, .4, .9)), 0, 1.1), (thump(36, 1.8, .5, .5), .22, 1.6), (body(.6, 110, 1700), .22, 1), (bell(61.7, 2.8, 1.4, (1, 2.4, 3.7), 1.0), .22, .8), (level(clank(270)), .22, .3))
    return room(np.tanh(x * 1.7), 2.8, .3, 2200)


def destination():
    """The darkness everything ends in grows for six seconds: one falling tone that never arrives, and the world is drawn in after it."""
    s = 6.2
    n = n_of(s)
    t = np.linspace(0, 1, n)
    fall = np.zeros(n)
    for k in range(6):                                                 # a Shepard tone: always falling, never lower
        p = (k / 6 + t * 1.6) % 1
        f = 640 * 2 ** (-p * 4.6)
        fall += np.sin(np.cumsum(2 * np.pi * f / 44100)) * np.sin(np.pi * p) ** 2
    pull = level(sweep(noise(s), lambda p: 900 - 640 * p, .9)) * t ** .7
    return room(mixed(7.0, (level(fall) * swell(np.ones(n), .2, .06), 0, .8), (pull * swell(np.ones(n), .1, .05), 0, 1), (level(bandpass(noise(s), 240, 1500)) * swell(np.ones(n), .8, .03), 0, .6), (sub(s, 31, 1.0, .4), 0, .6), (far_bell(49, 5.0, 520), .3, .6)), 1.8, .22, 2400)


def destination_ends():
    """It lets go: for a moment there is no sound at all, then one's own heart."""
    return mixed(2.2, (level(thump(58, .3, .5, .07)), .5, .8), (thump(50, .3, .5, .07), .72, .6), (thump(58, .3, .5, .07), 1.36, .6), (thump(50, .3, .5, .07), 1.58, .4))


# ------------------------------------------------------------------ key 2: Midnight Poems

CRY = (523.3, 587.3, 466.2, 622.3)


def word(v):
    """One word of the crimson cry, thrown like a knife."""
    f = CRY[v]
    v_ = level(sung_path([(0, f * .9), (.25, f), (1, f * .7)], .34, ('ah', 'oh', 'ah', 'oh')[v], 7, .015) * env(.34, .01, .2))
    return room(mixed(.7, (v_, 0, .8), (level(whoosh(.22, 1200, 6200, .3, .4)), 0, .7), (highpass(noise(.02), 2200) * decay(n_of(.02), .006), 0, .6)), .6, .24, 5200)


def word_hit(v):
    return room(mixed(.5, (body(.05, 700, 5200), 0, .8), (level(glass_shards(.3, 6, 0, .05)), 0, .4), (thump(120 - 10 * v, .14, .5, .04), 0, .8), (level(tone(glide(CRY[v] * 2, CRY[v], .16), .16) * decay(n_of(.16), .05)), 0, .3)), .35, .14, 5200)


def cry_for_all():
    """The last word at Sequence 0: 'cries', and everybody within 48 blocks hears it."""
    v = sum(level(sung_path([(0, f * .8), (.2, f), (.7, f * 1.02), (1, f * .6)], 1.6, 'ah', 6.5, .02)) for f in (392, 466.2, 587.3, 784))
    return room(np.tanh(mixed(3.0, (level(v) * env(1.6, .02, .7), 0, 1), (level(whoosh(1.0, 400, 5200, .3, .7)), 0, .7), (thump(50, .9, .5, .3), 0, 1.1), (body(.3, 300, 3600), 0, .6)) * 1.3), 2.2, .34, 4200)


VERSES = (((0, 196), (.25, 220), (.5, 175), (.8, 196), (1, 165)), ((0, 220), (.3, 247), (.55, 196), (1, 175)), ((0, 175), (.2, 208), (.5, 196), (.8, 165), (1, 147)), ((0, 247), (.3, 220), (.6, 196), (1, 147)))


def verse(v):
    """One line of a poem: somebody recites it in a low voice, half sung, and the night whispers it after them."""
    voice = level(sung_path(VERSES[v], 1.0, ('oh', 'ah', 'oo', 'oh')[v], 5, .01)) * (.35 + .65 * np.abs(np.sin(np.linspace(0, np.pi * 4.5, n_of(1.0)))) ** .7)
    return room(mixed(1.7, (lowpass(voice, 2400) * env(1.0, .05, .3), 0, .8), (whisper(1.0, 6, 900, 3400, 20 + v), .06, .4), (level(harp(VERSES[v][0][1] * 2, 1.0)), 0, .16)), 1.6, .38, 3200)


def last_line():
    """The fourth line: what it does stays."""
    return room(mixed(2.6, (verse(3), 0, .9), (far_bell(147, 2.2, 1400), .35, .7), (sub(1.4, 49, .1, .9), .35, .5)), 1.8, .36, 2600)


def single_line():
    """One line for one enemy: a word like a hand on the mouth. What they were doing stops."""
    v = level(sung_path([(0, 311), (.3, 294), (1, 233)], .5, 'oh', 5, .01)) * env(.5, .01, .2)
    return cut_dead(room(mixed(1.2, (v, 0, .9), (whisper(.5, 4, 1000, 3800, 5), 0, .5), (thump(82, .3, .5, .06), .02, .9)), .6, .24, 3400), .85, .2)


def breaks_off():
    return cut_dead(mixed(.5, (level(sweep(noise(.3), lambda p: 700 + 3800 * p, .5)) * np.linspace(.2, 1, n_of(.3)), 0, .7), (tone(glide(440, 880, .3), .3), 0, .25), (level(tick(1700)), .3, 1)), .33)


def resists():
    return room(mixed(.7, (level(tick(1200)), 0, .5), (level(lowpass(noise(.3), 1200) * decay(n_of(.3), .06)), 0, .7), (level(leaf_turns(.3)), .05, .3)), .4, .16, 3200)


def true_shape():
    return room(mixed(1.9, (growl(92, 1.0, 1.4), 0, .6), (level(squelch(.7, 1700, 260, 19)), .1, .6), (level(night.sung_path([(0, 330), (.4, 392), (1, 208)], 1.1, 'ah', 9, .04)), .15, .4)), .9, .24, 3000)


def goes_limp():
    return room(mixed(1.4, (breath(.8), 0, .8), (level(lowpass(noise(.2), 700) * decay(n_of(.2), .04)), .6, .9), (thump(70, .3, .5, .08), .6, .8), (level(rustle(.4, 6)), .6, .3)), .5, .16, 2600)


def soul_cracks():
    return room(mixed(1.2, (level(glass_shards(.7, 12, .05, .1)), 0, .5), (level(tick(900)), 0, 1), (level(tick(1300)), .06, .7), (hummed([(0, 392), (1, 311)], .8, 1800), .05, .4)), .8, .28, 5200)


def quarrel():
    mutter = lambda: level(sung_path([(0, rnd().uniform(110, 190)), (.5, rnd().uniform(140, 240)), (1, rnd().uniform(100, 160))], rnd().uniform(.16, .3), 'ah' if rnd().uniform() < .5 else 'oh', 8, .03))
    return room(mixed(1.5, (grains(mutter, 11, 0, 1.0, (.3, 1), .7), 0, .7), (thump(74, .3, .5, .07), 1.0, .7)), .5, .18, 2600)


def elegy():
    """A poem of Death."""
    return room(mixed(4.4, (level(choir([98, 146.8, 174.6, 233.1], 3.6, 'oh', 3, .9, 1.4)), 0, .9), (far_bell(73.4, 3.6, 700), .1, .9), (whisper(3.0, 15, 700, 2400, 44), .4, .3)), 2.8, .42, 1900)


def dead_rise():
    clods = lambda: level(lowpass(noise(.12), rnd().uniform(500, 1500)) * decay(n_of(.12), .03))
    return room(mixed(2.0, (grains(clods, 26, 0, 1.2, (.2, 1), .8), 0, .8), (level(bone_ring(310, .5)), .9, .4), (level(bone_ring(410, .4)), 1.05, .3), (growl(82, .9, 1.3), .7, .5)), .8, .22, 2600)


def evensong():
    """A poem of the Twilight Giant: a slow horn over a wide land."""
    horn = sum(level(sung_path([(0, f * .98), (.1, f), (1, f)], 3.0, 'oh', 4, .004)) * a for f, a in ((130.8, 1), (196, .7), (261.6, .6), (329.6, .4)))
    return room(mixed(4.4, (level(lowpass(horn, 1500)) * env(3.0, .5, 1.2), 0, 1), (level(choir([261.6, 329.6, 392], 3.0, 'ah', 2, .8, 1.2)), .5, .35)), 2.8, .42, 2800)


def dusk_shield():
    return room(mixed(1.6, (bell(261.6, 1.4, 1.2), 0, .6), (bell(392, 1.2, 1.0), .02, .4), (level(clank(480)), 0, .3), (level(whoosh(.5, 300, 2200, .4, .6)), 0, .4)), 1.0, .28, 4200)


def grows_old():
    flakes = lambda: level(bandpass(noise(.05), 800, rnd().uniform(2400, 6000)) * decay(n_of(.05), .01))
    return room(mixed(1.8, (grains(flakes, 60, 0, 1.3, (.1, .7)), 0, .7), (level(creak(1.0, 14, 30)), .1, .6), (level(sweep(noise(1.4), lambda p: 1800 * .25 ** p, .6)), 0, .3)), .7, .2, 3600)


# ------------------------------------------------------------------ key 3: Dreams

def undertow():
    """The water begins to pull: seven tenths of a second, louder and lower."""
    n = n_of(.72)
    x = level(sweep(noise(.72), lambda p: 1500 - 1150 * p, .8)) * np.linspace(.25, 1, n) ** 1.2 * (1 + .4 * np.sin(np.linspace(0, 2 * np.pi * 7, n)))
    return mixed(.9, (level(x), 0, 1), (level(tone(glide(150, 52, .72), .72)) * np.linspace(.2, 1, n), 0, .7), (level(bubbles(.6, 14, 120, 480, .1)), .05, .3))


def undertow_shuts():
    """And closes over all of them."""
    return room(np.tanh(mixed(3.0, (plunge(1.6, 1.4), 0, 1.2), (thump(38, 1.0, .5, .3), 0, 1.3), (body(.35, 160, 1700), 0, .8), (far_bell(65.4, 2.4, 600), .25, .7), (went_under(waves(1.8, 70, 420, 2)), .4, .5)) * 1.4), 1.8, .28, 1800)


def limbs_grow():
    return room(mixed(1.5, (level(squelch(.9, 1500, 200, 21)), 0, .9), *((level(bone_ring(300 + 60 * i, .25)), .18 + i * .14, .5) for i in range(4)), (level(creak(.8, 40, 90)), .1, .4), (thump(64, .4, .5, .1), .75, .7)), .6, .18, 2800)


def limb_strikes(v):
    return room(mixed(.6, (level(whoosh(.22, 400, 3200 + 500 * v, .6, .5)), 0, .7), (body(.06, 300, 3600), .14, .9), (level(squelch(.22, 1500, 400, 34)), .14, .6), (thump(104 - 9 * v, .16, .5, .05), .14, .9)), .35, .12, 3600)


def limb_tears():
    return room(mixed(1.1, (level(squelch(.6, 2400, 260, 16)), 0, 1), (level(bandpass(noise(.3), 700, 4200) * (.3 + 5 * np.abs(lowpass(noise(.3), 40)))), 0, .6), (level(bone_ring(260, .3)), .12, .7)), .5, .15, 3400)


def falls_asleep():
    """Somebody is pulled into a dream: a breath out, three notes that sink."""
    out = silence(1.9)
    for i, f in enumerate((587.3, 493.9, 392)):
        place(out, level(harp(f, 1.2)) * .5, .15 + i * .22)
    return room(mixed(2.2, (breath(1.0), 0, .5), (out, 0, .8), (hummed([(0, 294), (.5, 247), (1, 196)], 1.4, 900), .2, .5)), 1.7, .42, 2600)


def dream_begins():
    """The other side of sleep: everything one hears runs backward for a moment."""
    return room(mixed(2.0, (level(reverse(bell(392, 1.2, 1.2))), 0, .7), (level(shimmer(1.2)), .7, .25), (hummed([(0, 262), (.5, 330), (1, 294)], 1.2, 1300), .8, .5)), 1.6, .42, 3000)


def dream_shaped():
    return room(mixed(1.4, *((level(harp(f, 1.0)), i * .07, .35) for i, f in enumerate((330, 392, 370, 494))), (level(sweep(noise(.8), lambda p: 500 + 1600 * np.sin(p * 9) ** 2, .4)) * env(.8, .2, .3), 0, .3)), 1.3, .38, 3000)


def chased():
    steps = silence(1.6)
    for i in range(8):
        place(steps, level(lowpass(noise(.09), 900) * decay(n_of(.09), .02)) * (.3 + .09 * i), i * .19 - i * i * .006)
    return room(mixed(2.0, (steps, 0, .9), (growl(84, 1.2, 1.3) * np.linspace(.1, 1, n_of(1.2)), .3, .6), (breath(.5, True), 1.3, .5)), .8, .28, 2400)


def falling():
    n = n_of(1.5)
    x = level(sweep(noise(1.5), lambda p: 500 + 2600 * p ** 1.5, .5)) * np.linspace(.1, 1, n) ** 1.4
    return room(mixed(1.9, (x * np.where(np.linspace(0, 1, n) > .985, 0, 1), 0, .8), (tone(glide(520, 130, 1.48), 1.48) * np.linspace(.1, 1, n_of(1.48)) * .4, 0, .6), (thump(48, .4, .5, .1), 1.5, 1.1)), .6, .18, 3000)


def confesses():
    return room(mixed(1.9, (whisper(1.6, 12, 700, 2600, 61), 0, .9), (hummed([(0, 165), (.5, 185), (1, 147)], 1.5, 700), 0, .4)), .6, .26, 3000)


def home():
    notes = (523.3, 659.3, 784, 659.3, 880, 784)
    out = silence(2.4)
    for i, f in enumerate(notes):
        place(out, bell(f, 1.2, .8, (1, 3.9), 1.0) * .4, i * .22)
    return room(mixed(2.8, (level(out), 0, .7), (level(crackle(2.0, 18, 700, 3200)), 0, .18), (level(choir([261.6, 329.6], 2.2, 'oo', 2, .7, .9)), .1, .3)), 1.3, .36, 4200)


def old_friend():
    return room(mixed(1.8, (level(harp(294, 1.4)), 0, .5), (level(harp(370, 1.3)), .12, .45), (level(harp(440, 1.4)), .24, .45), (hummed([(0, 294), (.5, 330), (1, 370)], 1.3, 1200), .15, .5)), 1.3, .36, 3200)


def sleepwalks():
    step = lambda: level(lowpass(noise(.14), 520) * decay(n_of(.14), .04))
    return room(mixed(1.9, *((step(), .1 + i * .46, .8 - .1 * (i % 2)) for i in range(4)), (level(rustle(1.4, 8)), .05, .3), (breath(1.2), .2, .3)), .8, .3, 2200)


def own_death():
    out = silence(2.6)
    for i in range(4):
        place(out, thump(60, .22, .5, .05) * (.9 - .12 * i), i * (.42 + .07 * i))
        place(out, thump(50, .2, .5, .05) * (.6 - .08 * i), .17 + i * (.42 + .07 * i))
    return room(mixed(3.6, (level(out), 0, .9), (bell(98, 2.0, 1.2), 2.05, .7), (breath(.9), 1.9, .5)), 1.4, .32, 1800)


def no_morning():
    """A cock crows, backward, and stops."""
    crow = level(sung_path([(0, 520), (.15, 700), (.3, 640), (.8, 820), (1, 560)], .9, 'ah', 9, .02))
    return room(mixed(2.2, (cut_dead(level(lowpass(reverse(crow), 2200)), .7), 0, .4), (far_bell(82.4, 1.8, 600), .55, .8)), 1.4, .34, 2000)


def soul_leaves():
    n = n_of(1.4)
    rise = level(tone(glide(262, 784, 1.4, 1.4), 1.4) + .5 * tone(glide(393, 1176, 1.4, 1.4), 1.4)) * np.linspace(.2, 1, n) * decay(n, 1.2)
    return room(mixed(2.2, (breath(.9), 0, .6), (rise, .2, .4), (level(shimmer(1.4)), .3, .3), (went_under(level(noise(1.6) * env(1.6, .5, .8)), 380), .3, .4)), 1.6, .42, 3600)


def soul_returns():
    fall = level(tone(glide(880, 220, .4, .6), .4)) * decay(n_of(.4), .2)
    return room(mixed(1.4, (fall, 0, .4), (level(whoosh(.4, 400, 3600, .7, .5)), 0, .6), (thump(66, .4, .5, .08), .36, 1), (breath(.7, True), .42, .6)), .6, .2, 3400)


def nightmare_world():
    """The world folds over: everything is where it was, only the light is wrong."""
    groan = level(creak(2.6, 9, 24))
    return room(mixed(5.0, (level(reverse(bell(110, 2.2, 1.3))), 0, .8), (lowpass(groan, 900), .4, .8), (level(choir([110, 116.5, 164.8, 233.1], 3.4, 'oo', 3, 1.2, 1.2)), 1.4, .7), (sub(3.4, 37, .8, 1.6), .8, .8), (whisper(2.4, 12, 600, 2200, 71), 1.6, .3)), 2.6, .42, 1900)


def world_unfolds():
    return room(mixed(2.8, (level(reverse(level(choir([110, 164.8, 220], 1.8, 'oo', 2, 1.0, .4)))), 0, .6), (level(glass_shards(1.0, 20, .1, .2)), 1.6, .3), (breath(.8, True), 1.55, .6), (level(sweep(noise(1.6), lambda p: 300 + 3000 * p, .6)) * np.linspace(.1, 1, n_of(1.6)), 0, .4)), 1.2, .3, 4200)


def only_a_dream():
    """The last thirty seconds run backward, and somebody wakes up."""
    out = silence(2.0)
    for i in range(12):
        place(out, level(reverse(bell(rnd().choice([262, 311, 392, 466, 523]), .5, .8))) * (.2 + .05 * i), i * .15 - i * i * .003)
    return room(mixed(4.2, (level(out), 0, .7), (level(sweep(noise(1.9), lambda p: 400 + 4200 * p ** 1.5, .5)) * np.linspace(.05, 1, n_of(1.9)) ** 1.5, 0, .7), (breath(.8, True, .3), 1.95, .8), (bell(523.3, 2.0, 1.1), 2.05, .5), (level(choir([261.6, 392, 523.3], 1.8, 'ah', 2, .7, .9)), 2.0, .4)), 2.0, .36, 4600)


# ------------------------------------------------------------------ key 4: Spirits

def requiem():
    return room(mixed(3.6, (hummed([(0, 220), (.2, 262), (.4, 247), (.6, 220), (.8, 196), (1, 165)], 3.0, 1000), 0, .9), (hummed([(0, 147), (.5, 165), (1, 110)], 3.0, 700), .05, .5), (far_bell(110, 2.4, 700), .4, .3)), 2.2, .44, 1900)


def point_goes_out():
    """You put out a point of light, and in the ball of darkness voices begin to recite."""
    return room(mixed(4.0, (level(tick(2600)), 0, .5), (level(sweep(noise(.5), lambda p: 3000 * .06 ** p, .7)), 0, .8), (sub(3.0, 34, .3, 1.6), .1, 1), (whisper(3.2, 18, 500, 1700, 81), .4, .5), (whisper(3.0, 14, 700, 2200, 82), .6, .35), (level(choir([73.4, 110], 3.0, 'oo', 3, 1.0, 1.0)), .4, .5)), 2.0, .4, 1600)


def knell():
    """One stroke beside your ear, and it doesn't strike the body. Its overtones are those of a cracked bell."""
    b = bell(174.6, 3.8, 1.9, (.5, 1, 1.19, 1.5, 2, 2.51, 2.66, 3.0, 4.1), .9)
    return room(mixed(4.6, (level(b), 0, 1.1), (body(.05, 500, 4200), 0, .5), (thump(58, .7, .5, .16), 0, .9), (level(clank(350)), 0, .16)), 3.0, .36, 3600)


def knell_answers():
    """It goes on to everybody who is Calm, in Horror or asleep."""
    return room(mixed(2.2, (level(bell(261.6, 1.8, 1.0, (1, 1.19, 2, 2.6), .8)), 0, .7), (hummed([(0, 262), (1, 233)], 1.2, 1200), .04, .3)), 1.8, .42, 2800)


def spirit_sealed():
    """A spirit goes into a tooth: drawn in, small, and shut."""
    n = n_of(.8)
    thin = level(sung_path([(0, 262), (.6, 523), (1, 1046)], .8, 'oo', 7, .02)) * np.linspace(1, .2, n)
    return room(mixed(1.4, (highpass(thin, 300), 0, .6), (level(sweep(noise(.8), lambda p: 900 + 3800 * p, .4)) * np.linspace(.2, 1, n), 0, .5), (level(tick(2400)), .8, 1), (level(bone_ring(1100, .3)), .8, .5)), .5, .18, 5200)


def tooth_taps():
    return room(mixed(1.1, (level(tick(2100)), 0, 1), (level(bone_ring(1250, .4)), 0, .6), (hummed([(0, 330), (1, 392)], .8, 1500), .06, .45)), .8, .3, 4200)


def tooth_breaks():
    return room(np.tanh(mixed(2.4, (level(bone_ring(700, .4)), 0, 1), (highpass(noise(.01), 1600), 0, 1.4), (level(glass_shards(.8, 16, .02, .12)), 0, .4), (body(.4, 200, 2600), .03, 1), (thump(48, .8, .5, .2), .03, 1.2), (level(sung_path([(0, 523), (.3, 784), (1, 196)], 1.2, 'ah', 8, .03)), .04, .5)) * 1.3), 1.3, .28, 3600)


def spirit_fades():
    return room(mixed(1.5, (hummed([(0, 294), (1, 440)], 1.1, 1600) * np.linspace(1, 0, n_of(1.1)), 0, .7), (breath(.9), 0, .3)), 1.3, .42, 3000)


def hunt():
    """The Wild Hunt: a horn far away, hooves, howls, and the wind they bring."""
    hoof = lambda: level(lowpass(noise(.08), rnd().uniform(300, 900)) * decay(n_of(.08), .018))
    horn = level(lowpass(sung_path([(0, 175), (.12, 233), (1, 233)], 1.2, 'oh', 4, .005) + .6 * sung_path([(0, 262), (.12, 349), (1, 349)], 1.2, 'oh', 4, .005), 1500)) * env(1.2, .08, .5)
    ride = grains(hoof, 90, 0, 2.2, (.2, 1), .8) * np.interp(np.arange(n_of(3.4)) / 44100, (0, .4, 1.2, 2.4, 3.4), (.2, .8, 1, .3, 0))
    return room(mixed(3.8, (horn, 0, .6), (ride, .15, 1), (howl(262, 523, 1.6), .5, .35), (level(whoosh(2.2, 200, 1900, .45, .9)), .2, .8), (level(clank(900)), .7, .1), (level(clank(1100)), 1.0, .1)), 1.8, .3, 2800)


def rider(v):
    return room(mixed(.7, (level(whoosh(.4, 260, 2600 + 300 * v, .4, .5)), 0, .7), (body(.08, 260, 2800), .12, .8), (thump(88 - 8 * v, .2, .5, .06), .12, .9), (hummed([(0, 330 + 40 * v), (1, 220)], .5, 1800), .05, .3)), .5, .18, 3200)


def sp_hands():
    return room(mixed(1.0, (level(lowpass(noise(.12), 1300) * decay(n_of(.12), .025)), .1, 1), (level(lowpass(noise(.12), 1100) * decay(n_of(.12), .025)), .17, .9), (level(whoosh(.3, 400, 2200, .4, .5)), 0, .4), (level(creak(.5, 40, 70)), .25, .4)), .6, .22, 3200)


def sp_mud():
    return room(mixed(1.6, (level(squelch(1.0, 700, 90, 9)), 0, 1), (level(bubbles(1.2, 16, 70, 240, .13)), .2, .7), (sub(1.0, 48), 0, .5)), .5, .15, 1500)


def sp_feather():
    flap = lambda: level(lowpass(noise(.2), 900) * env(.2, .06, .1))
    return room(mixed(1.5, (flap(), 0, .8), (flap(), .28, .7), (flap(), .54, .6), (level(whoosh(1.2, 500, 3400, .6, .5)), .1, .45), (chime(1046.5, .9, .8), .1, .2)), .9, .3, 4600)


def sp_shape():
    return room(mixed(1.2, (level(fold(.6)), 0, .6), (level(sung_path([(0, 220), (.5, 311), (1, 247)], .7, 'ah', 6, .02)), 0, .35), (level(leaf_turns(.4)), .2, .5)), .8, .28, 3600)


def sp_banshee():
    cry = sum(level(sung_path([(0, f), (.15, f * 1.6), (.5, f * 1.5), (1, f * .8)], 1.9, 'ah', 8.5, .035)) * a for f, a in ((440, 1), (466, .6), (660, .4)))
    return room(mixed(3.0, (level(cry) * env(1.9, .05, .8), 0, .9), (level(whoosh(1.6, 600, 4800, .3, .7)), 0, .3)), 2.4, .44, 4200)


def sp_shadow():
    return room(mixed(1.2, (went_under(level(whoosh(.7, 160, 1100, .4, .7)), 800), 0, .9), (breath(.7, True, .4), .1, .4), (sub(.9, 52), 0, .5)), .6, .2, 1600)


def sp_wraith():
    return room(mixed(1.6, (level(sung_path([(0, 392), (.4, 262), (1, 147)], 1.0, 'oo', 6, .03)), 0, .7), (level(squelch(.5, 900, 240, 14)), .5, .4), (breath(.6, True), .55, .6)), .8, .28, 2600)


def sp_lamplighter():
    """A lantern on a pole: it sways and clinks, somebody hums."""
    return room(mixed(1.8, (level(clank(1500)), 0, .25), (level(clank(1350)), .42, .2), (level(creak(.9, 24, 40)), .05, .3), (hummed([(0, 262), (.3, 330), (.6, 294), (1, 262)], 1.4, 1500), .05, .7)), .9, .32, 3600)


def lamps_thrown():
    pop = lambda: level(lowpass(noise(.2), 2600) * decay(n_of(.2), .04))
    return room(mixed(1.8, (level(whoosh(.5, 500, 4200, .6, .6)), 0, .6), (grains(pop, 11, .3, .85, (.3, 1)), 0, .8), (level(crackle(.9, 30, 900, 6000)), .4, .4), (thump(76, .3, .5, .08), .4, .8)), .7, .2, 4600)


def sp_evil():
    laugh = silence(1.4)
    for i in range(5):
        place(laugh, level(sung_path([(0, 175 - 12 * i), (1, 120 - 8 * i)], .15, 'ah', 6, .03)) * (.9 - .12 * i), i * .17)
    return room(mixed(1.8, (level(laugh), .15, .7), (growl(52, 1.2, 1.5), 0, .7)), 1.0, .28, 2200)


def sp_mirror():
    return room(mixed(1.9, (chime(1568, 1.4, 1.2), 0, .35), (chime(1661, 1.4, 1.2), .05, .3), (level(reverse(level(glass_shards(.7, 16, 0, .1)))), 0, .4), (level(whoosh(.7, 700, 5200, .6, .5)), .2, .4), (hummed([(0, 392), (1, 494)], 1.1, 2200), .3, .3)), 1.5, .4, 6200)


def blood():
    drops_ = lambda: level(bubbles(.12, 1, 300, 620, .05))
    return room(mixed(1.6, (thump(60, .3, .5, .07), 0, 1), (thump(50, .3, .5, .07), .2, .7), (grains(drops_, 5, .3, .9, (.3, .7)), 0, .5), (level(choir([196, 294], 1.2, 'ah', 2, .6, .5)), .2, .3)), .9, .26, 2600)


def blood_beam():
    return room(mixed(2.0, (level(choir([392, 494, 587], 1.5, 'ah', 2, .5, .5)), 0, .7), (level(shimmer(1.4)), 0, .4), (body(.3, 600, 5200), 0, .5), (thump(60, .5, .5, .12), 0, .8)), 1.2, .28, 6500)


def blood_bolt():
    return room(np.tanh(mixed(1.6, (highpass(noise(.015), 1200), 0, 1.5), (body(.25, 400, 5200), 0, 1), (level(crackle(.8, 50, 900, 7000)), .02, .6), (level(lowpass(noise(1.0), 260) * decay(n_of(1.0), .25)), .03, .8)) * 1.3), 1.0, .24, 4600)


def blood_roots():
    return room(mixed(1.6, (level(creak(1.2, 16, 46)), 0, .8), (level(crackle(1.0, 30, 400, 2400)), 0, .5), (level(lowpass(noise(1.0), 300) * env(1.0, .2, .5)), 0, .7)), .5, .16, 2200)


def commander():
    """All spirits lie down, and after two seconds they open their eyes."""
    return room(mixed(5.0, (level(choir([73.4, 110, 146.8], 2.0, 'oh', 3, .7, .5)), 0, .8), (far_bell(73.4, 3.0, 800), 0, .8), (level(choir([146.8, 220, 293.7, 349.2], 2.4, 'ah', 3, .2, 1.4)), 2.0, .9), (thump(44, .8, .5, .2), 2.0, 1)), 2.6, .4, 2600)


def spirit_out():
    return room(mixed(2.2, (level(sweep(noise(.8), lambda p: 300 + 2600 * p, .5)) * np.linspace(.1, 1, n_of(.8)), 0, .5), (level(sung_path([(0, 147), (.4, 294), (1, 440)], 1.2, 'ah', 6, .02)), .1, .7), (level(squelch(.3, 1300, 400, 20)), .7, .5), (hummed([(0, 440), (1, 392)], .9, 1800), .95, .5)), 1.4, .36, 3400)


# ------------------------------------------------------------------ key 5: Concealment

def mist():
    return cut_dead(room(mixed(1.8, (level(lowpass(noise(1.4), 700) * env(1.4, .3, .6)), 0, .8), (level(scribble(.5, 5, .8)), .1, .25), (hummed([(0, 196), (1, 147)], 1.2, 600), 0, .3)), .8, .26, 1500), 1.5, .2)


def mist_strikes():
    """The first blow out of the mist does double."""
    return room(np.tanh(mixed(1.2, (cut_dead(level(sweep(noise(.12), lambda p: 600 + 3400 * p, .5)), .11), 0, .5), (body(.14, 260, 3400), .12, 1.1), (thump(60, .4, .5, .09), .12, 1.2), (level(whoosh(.4, 300, 2600, .2, .6)), .12, .5)) * 1.2), .6, .18, 3200)


def ties_cut():
    out = silence(1.4)
    for i, f in enumerate((294, 392, 523, 349)):
        place(out, level(string_snaps(f, .06)) * .7, i * .11)
    return room(mixed(1.6, (out, 0, .9), (level(whoosh(.5, 900, 5200, .3, .4)), 0, .4)), .7, .22, 5600)


def pencil_line():
    """Hold the key: a line is drawn through the air."""
    return room(scribble(.7, 1.5), .25, .08, 6500)


def crossed_out():
    x = mixed(1.0, (level(scribble(.12, 1)), 0, 1), (body(.09, 700, 6000), .08, .9), (level(leaf_turns(.25)), .08, .5), (thump(82, .3, .5, .05), .08, 1), (level(whoosh(.2, 1500, 7000, .3, .4)), .06, .5))
    return cut_dead(room(np.tanh(x * 1.2), .4, .12, 6000), .62, .1)


def erased():
    """Rubber on paper, then nothing at all."""
    return cut_dead(mixed(1.5, (rubbing(1.0, 6), 0, 1), (went_under(level(noise(1.0) * np.linspace(1, 0, n_of(1.0))), 500), 0, .3)), 1.02, .006)


def erased_back():
    return room(mixed(1.0, (scribble(.6, 6), 0, .9), (breath(.4, True), .5, .5), (thump(76, .2, .5, .05), .58, .6)), .3, .1, 5200)


def part_erased():
    return cut_dead(mixed(.8, (rubbing(.5, 3), 0, 1)), .5, .006)


def ground_gone():
    return room(mixed(1.8, (cut_dead(level(lowpass(noise(.5), 900) * env(.5, .02, .05)), .42), 0, .9), (level(whoosh(1.1, 120, 900, .5, .8)), .45, .6), (thump(46, .5, .5, .12), 1.2, .5)), .8, .22, 1800)


def unwritten():
    """An ability is rubbed out before it happens: it begins, and there is nothing."""
    begin = level(tone(glide(220, 880, .4, 1.4), .4) + .4 * tone(glide(331, 1320, .4, 1.4), .4)) * np.linspace(.1, 1, n_of(.4))
    return cut_dead(mixed(1.2, (begin, 0, .4), (level(sweep(noise(.4), lambda p: 500 + 3600 * p, .5)) * np.linspace(.1, 1, n_of(.4)), 0, .4), (rubbing(.42, 3), .34, 1)), .76, .006)


def reveal():
    """Rubber on paper, backward."""
    return room(mixed(2.0, (level(reverse(rubbing(.7, 4))), 0, .8), (level(tick(1900)), .7, .6), (chime(784, 1.2, 1.0), .7, .35), (level(choir([392, 494], 1.0, 'ah', 2, .2, .5)), .7, .3), (level(whoosh(.8, 300, 3200, .7, .6)), .1, .4)), 1.2, .3, 5200)


def characteristic():
    """The characteristic is drawn out of a Beyonder, clean."""
    return room(mixed(2.4, (level(squelch(.6, 1100, 300, 13)), 0, .4), (level(sung_path([(0, 196), (.5, 294), (1, 392)], 1.4, 'oo', 4, .01)), .1, .5), (bell(587.3, 1.6, 1.3), 1.2, .6), (level(shimmer(1.2)), 1.1, .4)), 1.4, .34, 5200)


def scene():
    return room(mixed(2.2, (level(reverse(whisper(1.6, 10, 700, 2600, 91))), 0, .5), (level(scribble(1.4, 9, .4)), .1, .4), (level(leaf_turns(.5)), 0, .5)), 1.0, .3, 3400)


def world_opens():
    """A monastery at night under a crimson moon: a gate, a yard, a bell."""
    return room(mixed(5.2, (rubbing(.6, 4), 0, .4), (level(creak(1.4, 14, 40)), .5, .5), (level(slammed(46, 1.6, 1.0)), 1.9, .8), (bell(130.8, 3.0, 1.6, (.5, 1, 1.2, 1.5, 2, 2.6), .9), 2.2, .7), (level(choir([98, 146.8], 2.6, 'oo', 3, .8, 1.0)), 2.2, .4)), 3.0, .42, 2200)


def world_ends():
    return cut_dead(room(mixed(2.4, (level(reverse(bell(130.8, 1.6, 1.4))), 0, .8), (rubbing(.8, 5), .9, .7)), 1.2, .3, 3000), 1.72, .01)


def well():
    """Somebody jumps into the moon in the well."""
    return room(mixed(2.4, (plunge(1.0, 1.2), 0, 1), (chime(1174.7, 1.4, 1.2), .15, .3), (level(whoosh(1.2, 300, 4200, .8, .5)), .4, .5)), 2.0, .4, 3200)


def symbols():
    """You are hundreds of crimson signs: whispers from everywhere, and below them nothing."""
    return room(mixed(4.6, *((whisper(3.4, 18, 600 + 250 * i, 2200 + 500 * i, 100 + i), .12 * i, .4) for i in range(4)), (level(choir([110, 116.5, 155.6, 220], 3.6, 'oo', 4, .8, 1.0)), 0, .6), (sub(3.6, 40, .5, 1.4), 0, .8), *((level(tick(900 + 240 * i)), .1 + i * .13, .25) for i in range(8))), 2.4, .44, 2600)


def heaven():
    """Tenebrous Heaven: a place isn't in the world any more."""
    return room(mixed(6.6, (level(choir([55, 82.4, 110, 164.8, 220], 5.0, 'oh', 4, 1.6, 1.8)), 0, 1), (far_bell(55, 5.4, 700), .6, 1), (far_bell(82.4, 4.0, 900), 2.2, .6), (level(rubbing(1.4, 7)), 0, .25), (sub(4.6, 33, 1.0, 2.0), .4, .8)), 3.4, .46, 1900)


# ------------------------------------------------------------------ key 6: Misfortune

def curse():
    return room(mixed(1.4, (string_snaps(247, .3), 0, .9), (level(bone_ring(233, .8)), .3, .4), (level(sung_path([(0, 233), (1, 208)], .8, 'oo', 5, .02)), .3, .3)), .8, .26, 3600)


def hand_closes():
    return room(mixed(.7, (level(creak(.3, 50, 110)), 0, .4), (string_snaps(392, .1), .12, 1), (level(lowpass(noise(.1), 1200) * decay(n_of(.1), .02)), .2, .7)), .4, .14, 5000)


def star_falls():
    fall = level(tone(glide(1400, 260, .28, .7), .28)) * np.linspace(.2, 1, n_of(.28))
    return room(np.tanh(mixed(1.4, (fall, 0, .3), (level(whoosh(.3, 600, 4800, .8, .4)), 0, .5), (level(glass_shards(.7, 14, .02, .1)), .28, .4), (body(.14, 260, 3200), .28, 1), (thump(58, .5, .5, .1), .28, 1.2), (level(bone_ring(311, .5)), .28, .6)) * 1.2), .8, .22, 4200)


def goes_wrong(v):
    """Something goes wrong, the way things do: a slip, a crack, something falls over."""
    if v == 0:
        x = mixed(1.0, (string_snaps(440, .05), 0, .6), (level(squelch(.12, 2400, 900, 40)), .06, .4), (thump(74, .3, .5, .07), .28, 1), (level(lowpass(noise(.2), 900) * decay(n_of(.2), .04)), .28, .8))
    elif v == 1:
        x = mixed(1.0, (string_snaps(370, .05), 0, .6), (wood(260, .2), .1, 1), (level(crackle(.4, 14, 700, 3600)), .1, .6), (wood(140, .3), .34, .7))
    else:
        x = mixed(1.1, (string_snaps(523, .05), 0, .6), (level(clank(620)), .12, .5), (level(clank(480)), .3, .4), (level(clank(540)), .42, .25), (level(lowpass(noise(.15), 1400) * decay(n_of(.15), .03)), .12, .6))
    return room(x, .4, .15, 4200)


def ill_ground():
    return room(mixed(3.0, (level(creak(1.8, 8, 20)), 0, .7), *((string_snaps(196 + 40 * i, .08), .3 + i * .3, .4) for i in range(5)), (level(choir([92.5, 98, 138.6], 2.4, 'oo', 3, .6, .8)), .2, .5), (sub(2.2, 40, .3, 1.0), 0, .7)), 1.6, .32, 2200)


def charge_rumble():
    """Half a second: the ground trembles."""
    n = n_of(.55)
    return mixed(.8, (level(lowpass(noise(.55), 170)) * np.linspace(.2, 1, n), 0, 1), (level(grains(lambda: level(lowpass(noise(.07), 420) * decay(n_of(.07), .015)), 14, 0, .5, (.3, 1), .7))[:n_of(.75)], 0, .8), (level(clank(1500)), .2, .06), (level(clank(1300)), .36, .08))


def charge():
    hoof = lambda: level(lowpass(noise(.09), rnd().uniform(280, 800)) * decay(n_of(.09), .02))
    neigh = level(sung_path([(0, 700), (.12, 1250), (.3, 980), (.45, 1180), (.7, 760), (1, 420)], .9, 'ah', 14, .06))
    return room(np.tanh(mixed(2.2, (grains(hoof, 34, 0, 1.0, (.5, 1), .9), 0, 1.1), (level(lowpass(neigh, 3000)), .02, .5), (level(whoosh(1.1, 160, 2300, .45, .8)), 0, .9), (thump(46, .7, .5, .2), .1, 1), (level(clank(420)), .1, .2)) * 1.3), 1.1, .24, 3000)


def ridden_down():
    return room(np.tanh(mixed(1.1, (body(.12, 240, 3000), 0, 1), (thump(64, .4, .5, .08), 0, 1.2), (level(bone_ring(280, .3)), .01, .6), (level(clank(520)), .01, .25), (thump(80, .25, .5, .06), .3, .5)) * 1.2), .6, .18, 3000)


def becomes_misfortune():
    return room(mixed(2.6, (string_snaps(165, .5), 0, .8), (level(whoosh(1.0, 160, 1700, .4, .7)), .4, .6), (breath(1.0), .7, .4), (level(choir([87.3, 92.5, 130.8], 1.6, 'oo', 3, .4, .7)), .5, .5)), 1.4, .32, 2200)


def steps_out():
    return room(np.tanh(mixed(1.0, (string_snaps(294, .05), 0, .6), (level(whoosh(.2, 400, 4200, .6, .5)), .04, .6), (body(.09, 300, 3800), .2, 1), (thump(66, .3, .5, .07), .2, 1.1), (level(bone_ring(392, .3)), .2, .4)) * 1.2), .5, .16, 3800)


def nation():
    """A whole land begins to decline: a great thread snaps, and a wind comes up that smells of ash."""
    return room(mixed(5.0, (string_snaps(98, .7), 0, .9), (string_snaps(147, .6), .1, .5), (level(sweep(noise(3.6), lambda p: 260 + 240 * np.sin(p * 7), .7)) * env(3.6, .8, 1.6), .6, .7), (far_bell(69.3, 3.4, 600), .75, .8), (level(creak(2.0, 6, 14)), .9, .3)), 2.6, .38, 1800)


def flood():
    return room(mixed(4.0, (level(sweep(noise(3.4), lambda p: 140 + 1100 * np.sin(np.pi * p) ** 1.5, .9)) * swell(np.ones(n_of(3.4)), .5, .3), 0, 1), (waves(3.0, 90, 800, 3), .5, .6), (sub(3.0, 38, .8, 1.2), 0, .7)), 1.6, .26, 2000)


def quake():
    rock = lambda: level(lowpass(noise(.25), rnd().uniform(240, 1200)) * decay(n_of(.25), rnd().uniform(.02, .07)))
    return room(np.tanh(mixed(3.4, (level(lowpass(noise(2.8), 110)) * env(2.8, .1, 1.4), 0, 1.1), (grains(rock, 46, 0, 2.0, (.2, 1), .8), 0, .9), (thump(38, 1.0, .5, .3), 0, 1.3), (level(crackle(1.6, 24, 300, 2000)), .1, .5)) * 1.3), 1.4, .24, 2200)


def drought():
    return room(mixed(2.6, (level(crackle(2.2, 40, 900, 5200)), 0, .5), (level(sweep(noise(2.4), lambda p: 1900 + 700 * np.sin(p * 5), .3)) * env(2.4, .7, 1.0), 0, .35), (level(creak(1.6, 10, 22)), .3, .5)), .6, .18, 5000)


def winter():
    return room(mixed(3.0, (level(sweep(noise(2.6), lambda p: 700 + 700 * np.sin(p * 6), .3)) * env(2.6, .6, 1.2), 0, .8), (level(glass_shards(1.6, 18, .3, .3)), .3, .2), (chime(1864.7, 1.6, 1.2), .2, .15), (chime(1975.5, 1.6, 1.2), .5, .12)), 1.4, .32, 6500)


def storm():
    return room(mixed(4.0, (level(lowpass(noise(3.4), 150) * (.4 + 5 * np.abs(lowpass(noise(3.4), 5)))) * env(3.4, .3, 1.8), 0, 1), (level(sweep(noise(3.0), lambda p: 500 + 400 * np.sin(p * 6), .6)) * env(3.0, .8, 1.2), 0, .4)), 1.8, .3, 1900)


def bolt(v):
    return room(np.tanh(mixed(2.6, (highpass(noise(.02), 1000), 0, 1.6), (body(.3, 260, 4600), 0, 1.1), (level(crackle(.7, 40, 700, 6000)), .01, .5), (level(lowpass(noise(2.0), 200 + 50 * v) * decay(n_of(2.0), .55)), .04, 1.1), (thump(44 + 3 * v, .8, .5, .22), .01, 1.1)) * 1.5), 1.8, .28, 3600)


def catastrophe():
    """All the bad luck of everybody is taken from them and added up: a hundred threads, louder and higher, and one stroke."""
    out = silence(2.6)
    for i in range(22):
        place(out, level(string_snaps(rnd().uniform(160, 620), .06)) * (.15 + .035 * i), .08 * i + rnd().uniform(0, .04))
    return room(np.tanh(mixed(5.2, (level(out), 0, .9), (level(sweep(noise(2.0), lambda p: 160 + 2400 * p ** 2, .7)) * np.linspace(.05, 1, n_of(2.0)) ** 1.5, 0, .7), (bell(58.3, 3.0, 1.8, (1, 1.2, 2, 2.6, 3.4), 1.0), 2.05, 1), (thump(34, 1.6, .5, .5), 2.05, 1.5), (body(.6, 110, 1500), 2.05, .8)) * 1.3), 2.8, .34, 2200)


def maw():
    """The ground opens like a mouth and shuts."""
    return room(np.tanh(mixed(2.4, (quake()[:n_of(1.0)] * np.linspace(1, .3, n_of(1.0)), 0, .7), (growl(40, 1.1, 1.4), 0, .8), (jaws(2.0), 1.0, 1.1), (thump(36, 1.0, .5, .3), 1.0, 1.4), (body(.4, 130, 1600), 1.0, .9)) * 1.3), 1.4, .26, 2200)


def black_flood():
    n = n_of(2.6)
    return room(np.tanh(mixed(4.6, (level(sweep(noise(2.6), lambda p: 100 + 1300 * p ** 1.6, .9)) * np.linspace(.1, 1, n) ** 1.3, 0, 1), (plunge(2.2, 1.6), 2.5, 1.1), (thump(33, 1.6, .5, .5), 2.5, 1.3), (body(.7, 110, 1500), 2.5, .9), (far_bell(55, 2.4, 520), 2.3, .6)) * 1.2), 2.2, .3, 1900)


def moon_falls():
    """The crimson moon comes down: a tone that gets lower and louder, for as long as it falls."""
    s = 3.0
    n = n_of(s)
    t = np.linspace(0, 1, n)
    roar = level(lowpass(noise(s), 320) * (1 + 2 * np.abs(lowpass(noise(s), 8)))) * t ** 2
    return room(mixed(3.2, (level(tone(glide(420, 58, s, .8), s) + .6 * tone(glide(433, 60, s, .8), s)) * t ** 1.2, 0, .6), (roar, 0, 1), (level(choir([110, 116.5, 164.8], s, 'ah', 3, 1.8, .1)) * t, 0, .4)), .8, .2, 2000)


def moon_strikes():
    rock = lambda: level(lowpass(noise(.4), rnd().uniform(160, 900)) * decay(n_of(.4), rnd().uniform(.04, .12)))
    return room(np.tanh(mixed(5.4, (highpass(noise(.02), 700), 0, 1.6), (body(1.2, 90, 2000), 0, 1.3), (thump(28, 2.4, .5, .8), 0, 1.8), (level(lowpass(noise(3.6), 140) * decay(n_of(3.6), .9)), 0, 1.2), (grains(rock, 40, .2, 2.6, (.1, .8)), 0, .7), (bell(49, 4.0, 2.0, (1, 1.2, 1.5, 2.1), 1.0), 0, .7)) * 1.8), 3.2, .3, 1900)


# ------------------------------------------------------------------ key 7: Horror

def aura():
    return mixed(2.2, (breath(1.0), 0, .8), (breath(.8, True), 1.05, .7), (sub(2.0, 38, .5, .8), 0, .5))


def look():
    """Two eyes: everything stops, one string is drawn too far."""
    n = n_of(1.3)
    s = sum(level(tone(glide(f, f * 1.05, 1.3), 1.3)) for f in (1244, 1318, 1396, 2489)) * np.linspace(1, .1, n) * (1 + .4 * np.sin(np.arange(n) * 2 * np.pi * 13 / 44100))
    return room(mixed(1.9, (level(s), 0, .35), (thump(48, .6, .5, .14), 0, 1.2), (body(.1, 200, 2200), 0, .6), (breath(.7, True), .1, .7)), 1.0, .26, 5200)


def fear_comes():
    """Something steps out of the dark in front of them."""
    return room(mixed(2.2, (level(reverse(level(choir([110, 116.5, 123.5, 174.6], 1.1, 'ah', 3, .8, .1)))), 0, .6), (level(creak(.9, 10, 26)), .1, .4), (thump(44, .8, .5, .18), 1.05, 1.2), (growl(60, .9, 1.4), 1.05, .6), (body(.15, 200, 2400), 1.05, .5)), 1.2, .3, 2600)


def fear_strikes():
    return room(np.tanh(mixed(1.3, (level(whoosh(.2, 300, 3600, .7, .5)), 0, .6), (body(.18, 240, 3600), .14, 1.1), (thump(54, .5, .5, .1), .14, 1.3), (level(squelch(.3, 1600, 300, 30)), .15, .5), (level(sung_path([(0, 466), (.3, 740), (1, 392)], .7, 'ah', 10, .05)), .14, .35)) * 1.3), .8, .22, 3600)


def seen_through():
    return room(mixed(1.8, (level(glass_shards(1.0, 24, 0, .15)), 0, .6), (level(sweep(noise(.8), lambda p: 2400 * .3 ** p, .5)), .05, .4), (breath(1.0), .5, .6), (chime(659.3, 1.0, 1.0), .2, .25)), 1.0, .3, 4600)


def unseen_step(v):
    """Something that isn't there takes a step."""
    return room(mixed(.9, (level(lowpass(noise(.16), 420 + 60 * v) * decay(n_of(.16), .035)), 0, 1), (level(creak(.4, 20 + 5 * v, 40)), .08, .22), (breath(.6, v % 2 == 1), .2, .3)), .6, .24, 1700)


def unseen_touch():
    return room(mixed(1.1, (breath(.3, True), 0, .6), (body(.09, 260, 3000), .24, .9), (thump(62, .35, .5, .08), .24, 1.1), (level(rustle(.4, 8)), .24, .4), (whisper(.5, 3, 900, 3200, 7), .4, .4)), .5, .18, 3000)


def carried_off():
    return room(mixed(2.0, (level(sung_path([(0, 392), (.3, 587), (1, 262)], 1.2, 'ah', 9, .05)) * np.linspace(1, .05, n_of(1.2)), .1, .5), (level(whoosh(1.2, 300, 1900, .3, .8)), 0, .8), (level(rustle(1.0, 16)), .1, .5), (went_under(level(noise(.8) * env(.8, .1, .5)), 400), .9, .5)), 1.8, .4, 2400)


def heart_stops():
    """Their heart: three beats that get faster, and then it isn't there."""
    out = silence(2.0)
    for i, at in enumerate((0, .36, .64, .84, .97)):
        place(out, thump(64, .16, .6, .04) * (.7 + .1 * i), at)
        place(out, thump(52, .16, .6, .04) * (.5 + .1 * i), at + .11)
    return mixed(2.6, (level(out), 0, 1), (level(string_snaps(196, .02)), 1.12, .5), (far_bell(110, 1.4, 500), 1.12, .4))


def sky_opens():
    """The sky opens one eye."""
    lid = level(squelch(1.6, 700, 60, 5))
    return room(mixed(5.6, (lid, 0, .8), (level(creak(2.0, 5, 13)), 0, .5), (level(choir([65.4, 69.3, 98, 103.8, 146.8], 4.4, 'ah', 4, 1.4, 1.4)), .3, .9), (sub(4.6, 31, .8, 2.0), 0, 1), (heartbeat_far(4), 1.4, .5)), 3.0, .4, 2000)


def heartbeat_far(beats):
    out = silence(beats * .95 + .5)
    for i in range(beats):
        place(out, thump(46, .4, .6, .09), i * .95)
        place(out, thump(39, .4, .6, .09) * .7, .24 + i * .95)
    return level(out)


def gaze():
    """It sees somebody move."""
    return room(np.tanh(mixed(1.4, (level(tone(glide(2400, 300, .18, .6), .18)), 0, .4), (body(.2, 260, 4200), .1, 1.1), (thump(48, .6, .5, .12), .1, 1.3), (level(crackle(.5, 24, 900, 5000)), .12, .4)) * 1.3), 1.0, .26, 3600)


def sky_shuts():
    return room(mixed(2.8, (level(squelch(1.0, 200, 700, 6)), 0, .7), (thump(40, .9, .5, .25), .95, 1.2), (level(lowpass(noise(1.4), 200) * decay(n_of(1.4), .4)), .95, .8)), 2.0, .36, 1500)


# ------------------------------------------------------------------ the forms, and what happens by itself

def change():
    """Black water shoots up round them; under it bones move."""
    return room(mixed(2.2, (level(sweep(noise(1.0), lambda p: 200 + 1700 * p, .9)) * np.linspace(.2, 1, n_of(1.0)), 0, .9), *((level(bone_ring(180 + 50 * i, .3)), .3 + .13 * i, .5) for i in range(6)), (level(squelch(1.1, 1100, 160, 12)), .2, .7), (plunge(1.4, 1.0), 1.1, .9)), 1.0, .24, 2400)


def form(k):
    """k 0: the wolf (Sequence 4) .. 4: Darkness (Sequence 0)."""
    if k < 2:
        x = mixed(3.4, (growl(62 - 10 * k, 1.8, 1.4), 0, 1), (howl(196 - 28 * k, 392 - 60 * k, 2.2), .8, .6 + .1 * k), (thump(48 - 5 * k, .8, .5, .2), 0, 1))
        return room(x, 2.0, .32, 2400)
    if k == 2:
        x = mixed(4.0, (growl(42, 2.4, 1.6), 0, 1.1), (level(night.sung_path([(0, 98), (.3, 147), (1, 73)], 2.4, 'ah', 6, .03)), .2, .6), (thump(38, 1.2, .5, .3), 0, 1.3), (level(choir([73.4, 110, 146.8], 2.8, 'oh', 3, .5, 1.0)), .4, .5))
    elif k == 3:
        x = mixed(4.6, (growl(38, 2.0, 1.4), 0, .8), (level(clank(220)), .3, .6), (level(clank(310)), .62, .5), (level(clank(180)), .95, .7), (level(sword_drawn()), .9, .8), (thump(34, 1.4, .5, .4), .95, 1.4), (level(choir([65.4, 98, 130.8, 155.6], 3.2, 'ah', 3, .6, 1.2)), .8, .6))
    else:
        x = mixed(7.4, (level(choir([55, 82.4, 110, 130.8, 164.8, 220], 6.0, 'ah', 4, 1.6, 2.0)), 0, 1), (far_bell(55, 5.0, 900), .4, 1), (far_bell(82.4, 4.0, 1100), 1.9, .7), (hummed([(0, 220), (.3, 262), (.6, 208), (1, 165)], 4.4, 1100), 1.2, .5), (sub(6.0, 30, 1.4, 2.4), 0, 1))
    return room(np.tanh(x * 1.1), 3.0, .4, 2400)


def form_ends():
    return room(mixed(1.8, (plunge(1.0, 1.0), 0, .9), (level(reverse(growl(60, .8))), 0, .3), (breath(.8, True, .4), .7, .6)), .8, .24, 2200)


def paws(v):
    return room(mixed(.4, (level(lowpass(noise(.1), 420 + 70 * v) * decay(n_of(.1), .02)), 0, 1), (thump(70 + 6 * v, .14, .5, .04), 0, .7), *((level(tick(1500 + 300 * i)), .012 * i, .1) for i in range(3))), .2, .1, 2200)


def heavy_step(v):
    return room(mixed(.9, (thump(40 + 3 * v, .5, .5, .12), 0, 1.2), (level(lowpass(noise(.3), 320) * decay(n_of(.3), .07)), 0, 1), (level(clank(260 + 40 * v)), .02, .08)), .5, .18, 1500)


def ascension():
    """Somebody becomes Darkness: the moon goes under, and every bell in the world strikes once."""
    out = silence(9.0)
    for i, f in enumerate((55, 65.4, 73.4, 82.4, 98, 110, 130.8, 146.8)):
        place(out, far_bell(f, 5.0, 700 + 90 * i) * .5, 4.4 + .09 * i)
    return room(mixed(10.0, (level(choir([55, 82.4, 110, 164.8], 5.0, 'oh', 4, 2.4, 1.0)), 0, .8), (level(sweep(noise(4.4), lambda p: 1400 * .09 ** p, .9)) * env(4.4, 1.2, .4), 0, .5), (level(out), 0, 1.1), (level(choir([110, 130.8, 164.8, 220, 261.6], 4.4, 'ah', 4, .3, 2.6)), 4.4, .9), (thump(31, 2.6, .5, .8), 4.4, 1.5)), 3.4, .4, 2400)


def returns():
    """Killed in the dark, they come back out of it."""
    return room(mixed(3.2, (far_bell(82.4, 2.6, 600), 0, .6), (waves(1.4, 90, 600, 2), .2, .6), (plunge(.7, .8), 1.4, .7), (breath(1.0, True), 1.6, .8), (thump(56, .4, .5, .08), 1.5, .8)), 1.4, .32, 2000)


def danger():
    """Something in the dark is hunting you: two dull beats behind your forehead."""
    return mixed(.9, (thump(58, .3, .5, .06), 0, 1), (thump(48, .3, .5, .06), .19, .8), (level(tone(glide(1180, 1240, .5), .5)) * env(.5, .2, .2), 0, .05))


def prayer():
    return room(mixed(2.6, (whisper(1.8, 10, 900, 3000, 33), 0, .7), (chime(587.3, 1.6, 1.2), .1, .3), (hummed([(0, 294), (.5, 330), (1, 294)], 1.6, 1300), .1, .4)), 2.0, .46, 3600)


def permission():
    return room(mixed(2.4, (far_bell(98, 2.0, 1300), 0, .8), (level(tick(1100)), 0, .6), (sub(1.6, 44), 0, .7), (level(choir([98, 147], 1.6, 'oh', 2, .3, .8)), .05, .5)), 1.6, .34, 2600)


def refused():
    return cut_dead(room(mixed(.7, (thump(76, .2, .5, .05), 0, .8), (level(lowpass(noise(.2), 700) * decay(n_of(.2), .04)), 0, .7), (hummed([(0, 165), (1, 139)], .4, 900), 0, .5)), .3, .1, 2000), .5, .1)


SOUNDS = {
    'a_darkness': ([a_darkness], .8, 0, 'The world gets duller'),
    'a_spirit': ([a_spirit], .7, 0, 'Somebody hums'),
    'a_concealment': ([a_concealment], .7, 0, 'Rubber on paper'),
    'a_misfortune': ([a_misfortune], .75, 0, 'A thread snaps'),
    'a_horror': ([a_horror], .7, 0, 'Breathing behind you'),
    # the Tide
    'tide_rises': ([lambda v=v: tide_rises(v) for v in range(3)], .6, 0, 'Black water rises'),
    'goes_under': ([goes_under], .85, 24, 'Somebody goes under'),
    'melts': ([melts], .75, 0, 'Somebody becomes water'),
    'wakes': ([wakes], .7, 0, 'Somebody comes up for air'),
    'calm': ([calm], .6, 0, 'It gets calm'),
    'horror': ([horror], .7, 0, 'Somebody is in horror'),
    # key 1
    'crescent': ([lambda v=v: crescent(v) for v in range(3)], .55, 0, 'Air closes'),
    'crescent_hit': ([lambda v=v: crescent_hit(v) for v in range(2)], .72, 0, 'A black crescent cuts'),
    'crescent_back': ([crescent_back], .5, 0, 'Something comes back'),
    'wound_opens': ([wound_opens], .8, 0, 'A hidden wound opens'),
    'lights_out': ([lights_out], .7, 24, 'A light goes out'),
    'light_returns': ([light_returns], .55, 0, 'A light burns again'),
    'ask_the_night': ([ask_the_night], .7, 0, 'The night answers'),
    'hair_grows': ([hair_grows], .75, 24, 'Hair grows out of the dark'),
    'hair_holds': ([hair_holds], .65, 0, 'Hair tightens'),
    'jaws_open': ([jaws_open], .75, 0, 'Something growls below'),
    'jaws_shut': ([jaws_shut], .9, 32, 'Jaws shut'),
    'jaws_eat': ([jaws_eat], .7, 0, 'Something eats'),
    'wolf_howl': ([wolf_howl], .85, 96, 'A wolf howls'),
    'domain_opens': ([domain_opens], .92, 64, 'Darkness surges out'),
    'domain_turns': ([domain_turns], .65, 0, 'The water turns over'),
    'domain_ends': ([domain_ends], .65, 32, 'The darkness flows off'),
    'sword_drawn': ([sword_drawn], .92, 64, 'A sword is drawn out of the dark'),
    'sword_wave': ([lambda v=v: sword_wave(v) for v in range(2)], .94, 64, 'A wave of darkness'),
    'sword_ring': ([sword_ring], .97, 96, 'Darkness runs in every direction'),
    'despair': ([despair], .7, 0, 'Everything good ends'),
    'nightfall': ([nightfall], .92, 0, 'Night falls'),
    'night_ends': ([night_ends], .7, 0, 'Day again'),
    'eternal_rest': ([eternal_rest], .75, 32, 'Somebody lies down to rest'),
    'reap_windup': ([reap_windup], .8, 64, 'The stars go out'),
    'reap': ([reap], 1.0, 128, 'The night reaps'),
    'destination': ([destination], .95, 96, 'Everything ends here'),
    'destination_ends': ([destination_ends], .6, 32, 'Your own heart'),
    # key 2
    'word': ([lambda v=v: word(v) for v in range(4)], .75, 32, 'A crimson word'),
    'word_hit': ([lambda v=v: word_hit(v) for v in range(2)], .72, 0, 'A word cuts'),
    'cry_for_all': ([cry_for_all], .96, 96, 'The last word'),
    'verse': ([lambda v=v: verse(v) for v in range(4)], .7, 32, 'Somebody recites'),
    'last_line': ([last_line], .78, 32, 'The last line of a poem'),
    'single_line': ([single_line], .78, 24, 'One line'),
    'breaks_off': ([breaks_off], .7, 0, 'Something breaks off'),
    'resists': ([resists], .5, 0, 'Somebody resists'),
    'true_shape': ([true_shape], .75, 0, 'A true shape shines through'),
    'goes_limp': ([goes_limp], .65, 0, 'Somebody gives up'),
    'soul_cracks': ([soul_cracks], .7, 0, 'A crack in a soul'),
    'quarrel': ([quarrel], .7, 0, 'They turn on each other'),
    'elegy': ([elegy], .9, 64, 'An elegy'),
    'dead_rise': ([dead_rise], .75, 0, 'The dead rise'),
    'evensong': ([evensong], .88, 64, 'An evensong'),
    'dusk_shield': ([dusk_shield], .7, 0, 'Dusk shields somebody'),
    'grows_old': ([grows_old], .65, 0, 'Iron grows old'),
    # key 3
    'undertow': ([undertow], .82, 32, 'The water pulls'),
    'undertow_shuts': ([undertow_shuts], .93, 48, 'The water closes'),
    'limbs_grow': ([limbs_grow], .78, 0, 'Limbs grow out of a back'),
    'limb_strikes': ([lambda v=v: limb_strikes(v) for v in range(3)], .72, 0, 'A limb strikes'),
    'limb_tears': ([limb_tears], .75, 0, 'A limb is torn off'),
    'falls_asleep': ([falls_asleep], .68, 0, 'Somebody falls asleep'),
    'dream_begins': ([dream_begins], .62, 0, 'A dream begins'),
    'dream_shaped': ([dream_shaped], .6, 0, 'A dream changes'),
    'chased': ([chased], .72, 0, 'Something runs after somebody'),
    'falling': ([falling], .78, 0, 'Somebody falls'),
    'confesses': ([confesses], .6, 0, 'Somebody talks in their sleep'),
    'home': ([home], .55, 0, 'A music box'),
    'old_friend': ([old_friend], .58, 0, 'Somebody dreams of a friend'),
    'sleepwalks': ([sleepwalks], .6, 0, 'Somebody walks in their sleep'),
    'own_death': ([own_death], .78, 0, 'Somebody dreams that they die'),
    'no_morning': ([no_morning], .72, 0, 'No morning comes'),
    'soul_leaves': ([soul_leaves], .65, 0, 'A soul leaves its body'),
    'soul_returns': ([soul_returns], .7, 0, 'A soul returns'),
    'nightmare_world': ([nightmare_world], .92, 0, 'The world is a dream'),
    'world_unfolds': ([world_unfolds], .75, 0, 'Everybody wakes up'),
    'only_a_dream': ([only_a_dream], .88, 48, 'It was only a dream'),
    # key 4
    'requiem': ([requiem], .72, 24, 'Somebody hums a requiem'),
    'point_goes_out': ([point_goes_out], .85, 32, 'A point of light goes out'),
    'knell': ([knell], .92, 48, 'A bell tolls'),
    'knell_answers': ([knell_answers], .65, 0, 'The bell goes on'),
    'spirit_sealed': ([spirit_sealed], .7, 0, 'A spirit goes into a tooth'),
    'tooth_taps': ([tooth_taps], .62, 0, 'A finger taps a tooth'),
    'tooth_breaks': ([tooth_breaks], .92, 32, 'A tooth breaks'),
    'spirit_fades': ([spirit_fades], .55, 0, 'A spirit fades'),
    'hunt': ([hunt], .93, 64, 'The Wild Hunt rides'),
    'rider': ([lambda v=v: rider(v) for v in range(3)], .75, 0, 'A rider strikes'),
    'severed_hands': ([sp_hands], .65, 0, 'Two hands take hold'),
    'mud_spirit': ([sp_mud], .68, 0, 'Mud swallows somebody'),
    'feather_spirit': ([sp_feather], .62, 0, 'Feathers'),
    'shapeshifting_spirit': ([sp_shape], .6, 0, 'Something takes a shape'),
    'terror_banshee': ([sp_banshee], .85, 32, 'A banshee cries'),
    'shadow': ([sp_shadow], .58, 0, 'A shadow lies down'),
    'wraith': ([sp_wraith], .7, 0, 'A wraith goes into somebody'),
    'lamplighter': ([sp_lamplighter], .6, 0, 'A lamplighter hums'),
    'lamps_thrown': ([lamps_thrown], .8, 24, 'Lights burst'),
    'evil_spirit': ([sp_evil], .75, 0, 'An evil spirit laughs'),
    'intangible_spirit': ([sp_mirror], .7, 0, 'Glass opens'),
    'blood': ([blood], .7, 0, 'Blood remembers'),
    'blood_beam': ([blood_beam], .85, 32, 'Clean light'),
    'blood_bolt': ([blood_bolt], .86, 32, 'Lightning'),
    'blood_roots': ([blood_roots], .7, 0, 'Roots grow'),
    'commander': ([commander], .9, 64, 'Spirits open their eyes'),
    'spirit_out': ([spirit_out], .8, 24, 'A spirit is called out'),
    # key 5
    'mist': ([mist], .62, 0, 'Mist closes'),
    'mist_strikes': ([mist_strikes], .88, 0, 'A blow out of the mist'),
    'ties_cut': ([ties_cut], .72, 0, 'Ties are cut'),
    'pencil_line': ([pencil_line], .62, 0, 'A pencil draws'),
    'crossed_out': ([crossed_out], .88, 24, 'Something is crossed out'),
    'erased': ([erased], .78, 0, 'Somebody is rubbed out'),
    'erased_back': ([erased_back], .65, 0, 'Somebody is drawn again'),
    'part_erased': ([part_erased], .72, 0, 'Rubbed out'),
    'ground_gone': ([ground_gone], .78, 0, 'The ground is gone'),
    'unwritten': ([unwritten], .8, 24, 'It never happened'),
    'reveal': ([reveal], .75, 32, 'Something hidden comes out'),
    'characteristic': ([characteristic], .75, 0, 'A characteristic is drawn out'),
    'scene': ([scene], .62, 0, 'What happened here'),
    'world_opens': ([world_opens], .85, 32, 'A gate in another world'),
    'world_ends': ([world_ends], .72, 0, 'A world is rubbed out'),
    'well': ([well], .75, 0, 'Somebody jumps into the moon'),
    'symbols': ([symbols], .85, 48, 'Hundreds of signs whisper'),
    'heaven': ([heaven], .92, 0, 'A place leaves the world'),
    # key 6
    'curse': ([curse], .72, 0, 'A black star appears'),
    'hand_closes': ([hand_closes], .68, 0, 'A hand closes'),
    'star_falls': ([star_falls], .88, 24, 'A black star falls'),
    'goes_wrong': ([lambda v=v: goes_wrong(v) for v in range(3)], .7, 0, 'Something goes wrong'),
    'ill_ground': ([ill_ground], .8, 32, 'A place turns bad'),
    'charge_rumble': ([charge_rumble], .85, 48, 'The ground trembles'),
    'charge': ([charge], .94, 64, 'A black horse charges'),
    'ridden_down': ([ridden_down], .85, 0, 'Somebody is ridden down'),
    'becomes_misfortune': ([becomes_misfortune], .82, 32, 'Somebody becomes bad luck'),
    'steps_out': ([steps_out], .85, 24, 'Something steps out of the dark'),
    'nation': ([nation], .9, 0, 'A land declines'),
    'flood': ([flood], .85, 64, 'Water comes'),
    'quake': ([quake], .92, 64, 'The ground breaks open'),
    'drought': ([drought], .7, 32, 'The land dries out'),
    'winter': ([winter], .72, 32, 'A long winter'),
    'storm': ([storm], .85, 96, 'Thunder'),
    'bolt': ([lambda v=v: bolt(v) for v in range(2)], .95, 96, 'Lightning strikes'),
    'catastrophe': ([catastrophe], .95, 0, 'A catastrophe begins'),
    'maw': ([maw], .94, 64, 'The ground swallows somebody'),
    'black_flood': ([black_flood], .95, 128, 'A black flood'),
    'moon_falls': ([moon_falls], .93, 0, 'The moon falls'),
    'moon_strikes': ([moon_strikes], 1.0, 0, 'The moon strikes'),
    # key 7
    'aura': ([aura], .55, 0, 'Breathing'),
    'look': ([look], .85, 24, 'Somebody looks'),
    'fear_comes': ([fear_comes], .85, 24, 'A fear steps out of the dark'),
    'fear_strikes': ([fear_strikes], .9, 24, 'A fear strikes'),
    'seen_through': ([seen_through], .65, 0, 'It was nothing'),
    'unseen_step': ([lambda v=v: unseen_step(v) for v in range(3)], .5, 0, 'A step'),
    'unseen_touch': ([unseen_touch], .8, 0, 'Something touches somebody'),
    'carried_off': ([carried_off], .8, 24, 'Something carries somebody off'),
    'heart_stops': ([heart_stops], .85, 0, 'A heart stops'),
    'sky_opens': ([sky_opens], .95, 0, 'The sky opens an eye'),
    'gaze': ([gaze], .88, 32, 'It has seen somebody'),
    'sky_shuts': ([sky_shuts], .8, 0, 'The eye shuts'),
    # the forms and what happens by itself
    'change': ([change], .82, 32, 'Black water closes over somebody'),
    **{f'form_{4 - k}': ([lambda k=k: form(k)], (.82, .87, .92, .95, 1.0)[k], (32, 48, 64, 96, 128)[k], 'Somebody shows what they are') for k in range(5)},
    'form_ends': ([form_ends], .7, 32, 'Somebody takes their own shape again'),
    'paws': ([lambda v=v: paws(v) for v in range(3)], .45, 0, 'Paws'),
    'heavy_step': ([lambda v=v: heavy_step(v) for v in range(2)], .6, 32, 'Heavy steps'),
    'ascension': ([ascension], .97, 0, 'The moon goes under'),
    'returns': ([returns], .78, 0, 'Somebody comes back out of the dark'),
    'danger': ([danger], .5, 0, 'Danger'),
    'prayer': ([prayer], .6, 0, 'Somebody prays'),
    'permission': ([permission], .8, 32, 'An authority is held'),
    'refused': ([refused], .65, 0, 'The night refuses'),
}


if __name__ == '__main__':
    main('darkness_pathway', SOUNDS, sys.argv[1:])
