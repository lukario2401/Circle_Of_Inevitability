"""Makes the sounds of the forged weapons' chains and signature moves from nothing (numpy; ffmpeg with libvorbis writes the .ogg files), and their entries in
sounds.json and their subtitles in lang/en_us.json. Played by item/spirit_forge/SpiritForgeSounds and SpiritMoveFx, registered as ModSounds.SPIRIT_FORGE.

    python3 tools/model_gen/spirit_forge_moves/sounds.py [--only swing_sword,crescent_cut] [--look sheet.png]

Files: sounds/spirit_forge/, mono 44.1 kHz. A new sound: a function here and a line in SOUNDS; Java needs no line (ModSounds.allOf). Sounds of other parts of
the Spirit Forge under the same name are left alone. --look draws wave and spectrogram: nobody here can hear them.
"""
import json
import os
import subprocess
import sys
import zlib

import numpy as np

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path[:0] = [HERE, os.path.join(HERE, '../everlasting')]
import sound_kit as kit  # noqa: E402
from sound_kit import SR, TAU, anvil, axis, back, bell, boom, bowl, chance, crack, dies, glass, grind, hard, hill, line, noise, put, room, rubbed, shape, silence, skin, swish, thud, tone, wind  # noqa: E402

ASSETS = os.path.join(HERE, '../../../src/main/resources/assets/circle_of_inevitability')
GROUP = 'spirit_forge'


# ------------------------------------------------------------------ what it is made of

def level(x):
    return x / max(1e-9, np.max(np.abs(x)))


def mixed(seconds, *parts):
    """mixed(1.2, (sound, at, gain), ...): every part as loud as its gain says."""
    out = silence(seconds)
    for sound, at, gain in parts:
        put(out, level(sound), at, gain)
    return out


def air(seconds, *points, wide=.45, peak=.5, rise=2.0, fall=1.6):
    """A blade passes: air whose pitch goes through (share of its time, Hz), up to 'peak' and gone."""
    return wind(seconds, *((t * seconds, f) for t, f in points), wide=wide) * hill(seconds, peak, rise, fall)


def sing(freq, seconds=.8, speed=5.0, ratios=((1, 1, 1), (1.506, .55, 1.3), (2.31, .42, 1.8), (3.12, .2, 2.6), (4.47, .12, 3.6)), attack=.004, beat=.0035):
    """Thin steel that rings: tones that belong to no scale, each two that beat, each dying at its own pace."""
    t = axis(seconds)
    out = np.zeros(len(t))
    for r, g, d in ratios:
        if freq * r < 15000:
            for off in (1, 1 + beat):
                out += g * np.sin(TAU * freq * r * off * t + chance(0, TAU)) * np.exp(-t * speed * d)
    return out * np.minimum(1, t / attack) * np.clip((seconds - t) / .05, 0, 1)


def glides(a, b, seconds, curve=1.0, overtone=.3):
    """One tone on its way from a to b Hz."""
    t = axis(seconds) / seconds
    phase = TAU * np.cumsum(a * (b / a) ** (t ** curve)) / SR
    return np.sin(phase) + overtone * np.sin(2.01 * phase + 1)


def slice_(size=1.0, wet=.5, seconds=.3):
    """An edge goes through something: a dry tick, the tear, and what gives way."""
    t = axis(seconds)
    tear_ = noise(seconds, 900 / size, 7500 / size) * np.exp(-t * 26 / size) * (.55 + .45 * np.abs(np.sin(TAU * 95 * t)))
    soft = noise(seconds, 180 / size, 900 / size) * np.exp(-t * 19 / size)
    return mixed(seconds, (noise(.012, 2500, 12000) * dies(.012, 260, .0004), 0, .9), (tear_, .002, .9), (soft, .004, wet), (boom(95 / size, .2, 20), .002, .8 * size))


def shards(seconds, count, low=2200, high=7000, first=0.0):
    """Light that broke: thin glass falling."""
    out = silence(seconds)
    for i in range(count):
        at = first + (seconds - first - .25) * chance() ** 1.8
        put(out, sing(low * (high / low) ** chance(), .25, 22, ((1, 1, 1), (2.76, .4, 1.8))), at, chance(.2, .9) * (1 - .6 * at / seconds))
    return out


def links(seconds, count, pitch=1.0, first=0.0):
    """A chain runs: iron ring on iron ring."""
    out = silence(seconds)
    for i in range(count):
        at = first + (seconds - first - .12) * (i + chance(0, .7)) / count
        put(out, anvil(chance(900, 2100) * pitch, .16, 34), at, chance(.35, 1))
        put(out, noise(.02, 300, 2500) * dies(.02, 190, .0005), at, .35)
    return out


def breath_of_spirit(seconds, note=880, up=True):
    """Not air, not voice: a few glass tones that swell behind it."""
    t = axis(seconds)
    chord = sum(rubbed(note * r, seconds, seconds * .35, seconds * .5) * g for r, g in ((1, 1), (1.498, .6), (2.245, .35)))
    hiss = wind(seconds, (0, note * (2 if up else 4)), (seconds, note * (4 if up else 2)), wide=.3)
    return level(chord) * .8 * np.sin(np.pi * t / seconds) ** .8 + hiss * .35 * hill(seconds, .4)


# ------------------------------------------------------------------ the swings. Short: the next comes soon

def swing_dagger(k):
    return mixed(.26, (air(.11, (0, 1900 + 260 * k), (.6, 4300), (1, 2600), wide=.5, peak=.55), 0, 1), (air(.08, (0, 5200), (1, 7600), wide=.35, peak=.6), .02, .45),
                 (sing(4300 + 420 * k, .2, 22), .05, .10))


def swing_sword(k):
    return mixed(.55, (air(.27, (0, 520 + 60 * k), (.5, 1750 + 120 * k), (1, 760), wide=.55, peak=.5), 0, 1), (air(.2, (0, 2200), (.6, 4200), (1, 2600), wide=.4, peak=.6), .03, .5),
                 (sing(2050 + 130 * k, .42, 9), .09, .13), (boom(88, .2, 18), .06, .25))


def swing_rapier(k):
    whip = noise(.09, 4200, 13500) * hill(.09, .7, 2.6, 1.2)
    return mixed(.36, (whip, 0, 1), (air(.12, (0, 3200), (1, 8200 + 500 * k), wide=.22, peak=.75), 0, .7), (glides(3900 + 300 * k, 6100, .1, 1.6) * hill(.1, .75), .0, .16),
                 (sing(5200 + 350 * k, .26, 15), .08, .16))


def swing_katana(k):
    return mixed(.95, (air(.19, (0, 950), (.55, 3300 + 200 * k), (1, 1900), wide=.4, peak=.6, rise=2.6), 0, 1), (noise(.05, 5000, 14000) * hill(.05, .8), .07, .35),
                 (sing(2640 + 120 * k, .85, 4.6), .09, .34), (sing(3955 + 160 * k, .6, 7), .09, .14))


def swing_scythe(k):
    t = axis(.66)
    groan = sum(np.sin(TAU * np.cumsum(f * (1 + .05 * np.sin(TAU * 1.4 * t + k))) / SR) * g for f, g in ((93, 1), (187, .6), (283, .35), (466, .2))) * hill(.66, .5, 1.6, 1.4)
    return mixed(.95, (air(.62, (0, 150), (.5, 560 + 50 * k), (1, 190), wide=.7, peak=.52), 0, 1), (air(.5, (0, 700), (.55, 1900), (1, 800), wide=.5, peak=.55), .06, .6), (groan, 0, .42),
                 (sing(880 + 60 * k, .6, 6.5), .3, .16))


def swing_spear(k):
    thrum = sum(np.sin(TAU * f * axis(.3)) * g for f, g in ((138 + 6 * k, 1), (277, .5), (431, .3))) * dies(.3, 15, .006) * (1 + .5 * np.sin(TAU * 31 * axis(.3)))
    return mixed(.5, (air(.2, (0, 420), (.7, 1500 + 120 * k), (1, 980), wide=.55, peak=.7, rise=2.4), 0, 1), (air(.11, (0, 2600), (1, 5200), wide=.35, peak=.75), .06, .45), (thrum, .09, .4),
                 (sing(3100 + 200 * k, .25, 17), .14, .09))


def spirit_breath(k):
    return breath_of_spirit(.55, (784, 880, 988)[k], k != 1)


# ------------------------------------------------------------------ the blows

def hit_steel(k):
    return mixed(.4, (slice_(1, .6, .22), 0, 1), (anvil(1150 + 90 * k, .3, 17), 0, .32), (thud(74, 520, .3), 0, .6))


def hit_blade(k):
    """Steel, and a light that goes in with it."""
    flash = noise(.16, 1800, 11000) * dies(.16, 24, .001)
    return room(mixed(.75, (slice_(.95, .6, .26), 0, 1), (flash, .004, .5), (sing(1870 + 140 * k, .6, 7), .006, .3), (glides(1500, 420, .22, .6) * dies(.22, 15), .004, .34), (boom(82, .3, 13), 0, .7)), .5, .12)


def hit_point(k):
    return room(mixed(.6, (noise(.014, 2600, 13000) * dies(.014, 240, .0004), 0, 1), (glides(2600, 900, .09, .5) * dies(.09, 30), .001, .6), (sing(3350 + 260 * k, .5, 9), .003, .3),
                      (air(.13, (0, 1200), (1, 4200), wide=.35, peak=.3), .03, .4), (boom(112, .18, 22), 0, .7)), .4, .1)


def hit_heavy(k):
    return room(mixed(1.0, (slice_(1.5, .8, .4), 0, 1), (skin(64 + 4 * k, .7, .4, .4, 7), 0, .9), (anvil(520 + 40 * k, .6, 9), .005, .28), (air(.3, (0, 900), (1, 260), wide=.5, peak=.15), .02, .4)), .7, .16, 2400)


def hit_last(k):
    return room(mixed(1.3, (boom(52, .9, 5), 0, 1), (bowl(392 * (1, 1.122)[k], 1.1), 0, .42), (noise(.3, 900, 6000) * dies(.3, 14, .002), 0, .4), (shards(.8, 9), .06, .25)), 1.0, .2)


# ------------------------------------------------------------------ the moves

def move_gathers(k):
    """The key is pressed: the spirit in the weapon draws itself together."""
    t = axis(.3)
    up = back(sing((1175, 1319)[k], .3, 9))
    return mixed(.42, (wind(.3, (0, 500), (.3, 2600), wide=.35) * hill(.3, .85, 1.8, 1), 0, .8), (up, 0, .5), (glides(330, 880, .3, 1.6) * (t / .3) ** 2 * np.clip((.3 - t) / .04, 0, 1), 0, .35), (sing(2350, .12, 30), .29, .12))


def shadow_gone():
    """Everything there was of somebody is drawn in, and shut."""
    drawn = back(mixed(.16, (noise(.16, 200, 3200) * dies(.16, 20, .004), 0, 1), (glides(210, 90, .16) * dies(.16, 16), 0, .7)))
    return mixed(.6, (drawn, 0, 1), (noise(.02, 500, 6000) * dies(.02, 200, .0005), .155, .5), (boom(58, .3, 12), .15, .9), (wind(.3, (0, 900), (.3, 260), wide=.5) * dies(.3, 10), .16, .35))


def shadow_there():
    """Cloth, a held breath, and a point that is lifted."""
    cloth = kit.rustle(.16, 60, 700) * hill(.16, .3)
    return room(mixed(.95, (back(noise(.07, 300, 2600) * dies(.07, 36)), 0, .6), (boom(74, .22, 17), .06, .9), (cloth, .06, .6), (sing(3720, .6, 6), .13, .34), (rubbed(622, .6, .15, .4), .07, .18)), .8, .18, 2600)


def crescent_cut(k):
    """Both arms, the whole blade, and something that does not stop where it does."""
    ring_ = sing(1480 * (1, 1.06)[k], 1.1, 3.6)
    return room(mixed(1.4, (air(.34, (0, 900), (.2, 2100), (1, 560), wide=.6, peak=.15, rise=1.2), 0, 1), (noise(.06, 2500, 13000) * hill(.06, .4), .0, .5), (boom(61, .5, 8), .025, 1.0), (ring_, .025, .42),
                       (glides(2300, 560, .5, .5) * dies(.5, 6, .01), .025, .28)), .9, .16)


def crescent_flies():
    """It hums by: the nearer, the higher."""
    t = axis(.62)
    f = line(.62, (0, 620), (.3, 560), (.62, 380))
    phase = TAU * np.cumsum(f) / SR
    hum = (np.sin(phase) + .6 * np.sin(1.503 * phase) + .3 * np.sin(3.02 * phase)) * (1 + .35 * np.sin(TAU * 27 * t))
    return mixed(.7, (hum * hill(.62, .25, 1, 1.3), 0, .8), (wind(.62, (0, 2600), (.62, 1100), wide=.3) * hill(.62, .25, 1, 1.4), 0, .6))


def crescent_breaks(k):
    return room(mixed(1.1, (crack(.18, 900), 0, .6), (shards(.95, 20, 1900, 7800), 0, 1), (boom(92, .3, 12), 0, .8), (air(.4, (0, 2600), (1, 500), wide=.6, peak=.08), 0, .5)), .9, .22, 5200)


def point(k):
    """A needle: in."""
    return mixed(.4, (noise(.022, 4200, 14000) * hill(.022, .85, 2.5), 0, .9), (glides(5200 + 300 * k, 2900, .045, .5), .017, .4), (noise(.01, 2600, 12000) * dies(.01, 300, .0004), .018, 1),
                 (sing(4150 + 330 * k, .34, 11), .019, .36), (boom(138, .12, 30), .018, .6))


def point_last():
    """All of them at once, and through."""
    out = mixed(1.5, (air(.045, (0, 3800), (1, 6800), wide=.3, peak=.9), 0, .8), (noise(.016, 1800, 12000) * dies(.016, 200, .0004), .035, 1), (boom(66, .6, 7), .035, 1.1), (sing(2093, 1.2, 3.2), .035, .46),
                (glides(3400, 700, .3, .4) * dies(.3, 9), .035, .4), (air(.3, (0, 1500), (1, 5200), wide=.4, peak=.2), .045, .5))
    for i in range(4):
        put(out, sing((2637, 3136, 3520, 4186)[i], .8, 6), .035 + .012 * i, .12)
    return room(out, 1.0, .2)


def sever_dash():
    """A thumb at the guard, one breath of steel, and then nothing at all but the blade."""
    draw = wind(.2, (0, 2400), (.2, 7200), wide=.25) * hill(.2, .8, 1.4, 1.2)
    return room(mixed(1.9, (anvil(2900, .1, 40), 0, .3), (draw, 0, .7), (air(.22, (0, 900), (.4, 3400), (1, 1300), wide=.45, peak=.34), .0, 1), (noise(.03, 5000, 15000) * hill(.03, .5), .07, .4),
                       (sing(3322, 1.65, 2.1, ((1, 1, 1), (1.506, .4, 1.3), (2.02, .3, 1.5), (3.01, .14, 2.4)), .01), .075, .42), (boom(70, .3, 11), .06, .6)), 1.1, .16)


def sever_wound(k):
    """It was cut long ago; now it knows."""
    return room(mixed(.9, (back(noise(.02, 1500, 9000) * dies(.02, 90)), 0, .5), (slice_(1.05, .9, .34), .018, 1), (noise(.2, 2500, 12000) * dies(.2, 17, .001), .02, .5), (sing(2350 + 170 * k, .6, 6), .022, .26),
                      (boom(77, .35, 11), .018, .9), (glides(900, 2400, .1) * hill(.1, .6), .015, .2)), .6, .15)


def reap_hooks():
    """Iron goes out over their heads and bites."""
    out = mixed(1.1, (air(.18, (0, 620), (.3, 980), (1, 420), wide=.6, peak=.2), 0, .8), (skin(70, .5, .4, .5, 9), .035, 1))
    for at, f in ((.035, 640), (.06, 790), (.095, 560)):
        put(out, anvil(f, .5, 9), at, .55)
    put(out, links(.6, 9, .8), .055, .5)
    return room(out, .9, .2, 2400)


def reap_drags():
    """Chains under load, heels in the ground."""
    drag = grind(.58, (0, 26), (.58, 58)) * shape(.58, .04, .1)
    low = wind(.58, (0, 90), (.58, 240), wide=.8) * shape(.58, .08, .12)
    return mixed(.75, (drag, 0, .7), (links(.6, 17, .9), 0, .75), (low, 0, .8), (kit.strings('A1', .58, 2, attack=.1, release=.15, tremolo=.4), 0, .35))


def reap_sweep():
    """The whole circle at once."""
    t = axis(.9)
    turn = wind(.9, (0, 180), (.2, 820), (.45, 360), (.65, 700), (.9, 170), wide=.7) * hill(.9, .25, 1.2, 1.3) * (.7 + .3 * np.sin(TAU * 3.3 * t - 1))
    return room(mixed(1.9, (turn, 0, 1), (boom(44, 1.1, 4), .03, 1.2), (skin(58, .9, .5, .6, 5), .03, .8), (anvil(430, 1.0, 5), .035, .3), (sing(740, 1.3, 3.2), .035, .3), (noise(.5, 700, 5000) * dies(.5, 9, .004), .03, .5)),
                1.4, .22, 2600)


def lance_throw():
    return room(mixed(1.2, (air(.07, (0, 900), (.8, 1700), (1, 1300), wide=.55, peak=.5, rise=1.6), 0, .8), (boom(70, .45, 9), .03, 1.1), (noise(.03, 1200, 9000) * dies(.03, 120, .0006), .03, .6),
                       (air(.6, (0, 2600), (1, 520), wide=.3, peak=.06, fall=1.3) * (1 + .6 * np.sin(TAU * line(.6, (0, 34), (.6, 17)) * axis(.6))), .03, .8), (sing(1244, .8, 5), .03, .26)), .8, .15)


def lance_whirls(k):
    """Once round."""
    return mixed(.34, (air(.17, (0, 420), (.5, 1300 + 120 * k), (1, 480), wide=.5, peak=.5), 0, 1), (air(.13, (0, 1600), (.5, 3000), (1, 1700), wide=.4), .02, .35), (boom(96, .14, 22), .03, .35))


def lance_pierces(k):
    return room(mixed(1.0, (noise(.02, 900, 9000) * dies(.02, 170, .0005), 0, 1), (slice_(1.2, .8, .3), .001, .8), (boom(62, .4, 9), 0, 1.1), (air(.34, (0, 1800), (1, 620), wide=.4, peak=.12), .02, .6),
                      (sing(1661 + 110 * k, .7, 6), .003, .3), (anvil(900, .3, 15), .0, .2)), .6, .14)


def lance_caught():
    """It slaps into the palm and trembles until it knows whose it is."""
    t = axis(.9)
    shake = sing(988, .9, 4.2) * (1 + .7 * np.sin(TAU * 24 * t) * np.exp(-t * 5))
    return room(mixed(1.2, (noise(.03, 400, 4500) * dies(.03, 130, .0006), .03, 1), (thud(110, 700, .2), .03, .9), (shake, .035, .5), (air(.05, (0, 700), (1, 1900), wide=.5, peak=.9), 0, .5), (rubbed(587, .7, .1, .5), .05, .2)), .7, .14)


# name: (how loud in dB (loudness), blocks it carries (0: the usual 16), subtitle, its takes)
def takes(make, count):
    return [lambda k=k: make(k) for k in range(count)]


SOUNDS = {
    'swing_dagger': (-33, 0, 'Dagger flicks', takes(swing_dagger, 3)),
    'swing_sword': (-30, 0, 'Blade swings', takes(swing_sword, 3)),
    'swing_rapier': (-32, 0, 'Rapier hisses', takes(swing_rapier, 3)),
    'swing_katana': (-30, 0, 'Katana sings', takes(swing_katana, 3)),
    'swing_scythe': (-27, 0, 'Scythe sweeps', takes(swing_scythe, 3)),
    'swing_spear': (-30, 0, 'Spear thrusts', takes(swing_spear, 3)),
    'spirit_breath': (-34, 0, 'Weapon breathes', takes(spirit_breath, 3)),
    'hit_steel': (-28, 0, 'Steel strikes', takes(hit_steel, 3)),
    'hit_blade': (-25, 0, 'Spirit blade cuts', takes(hit_blade, 3)),
    'hit_point': (-26, 0, 'Spirit point pierces', takes(hit_point, 3)),
    'hit_heavy': (-23, 0, 'Spirit scythe reaps', takes(hit_heavy, 3)),
    'hit_last': (-25, 24, 'Spirit strikes deep', takes(hit_last, 2)),
    'move_gathers': (-30, 0, 'Spirit gathers in a weapon', takes(move_gathers, 2)),
    'shadow_gone': (-26, 24, 'Someone slips into shadow', [shadow_gone]),
    'shadow_there': (-26, 24, 'Shadow rises', [shadow_there]),
    'crescent_cut': (-21, 32, 'Crescent leaves the blade', takes(crescent_cut, 2)),
    'crescent_flies': (-28, 32, 'Crescent hums by', [crescent_flies]),
    'crescent_breaks': (-25, 32, 'Crescent shatters', takes(crescent_breaks, 2)),
    'point': (-26, 24, 'Rapier stings', takes(point, 3)),
    'point_last': (-21, 32, 'Thousand points meet', [point_last]),
    'sever_dash': (-23, 32, 'Katana is drawn', [sever_dash]),
    'sever_wound': (-22, 32, 'Wound opens', takes(sever_wound, 3)),
    'reap_hooks': (-22, 32, 'Hooks bite', [reap_hooks]),
    'reap_drags': (-25, 32, 'Chains drag', [reap_drags]),
    'reap_sweep': (-18, 32, 'Scythe reaps in a circle', [reap_sweep]),
    'lance_throw': (-21, 32, 'Lance is thrown', [lance_throw]),
    'lance_whirls': (-28, 24, 'Lance whirls', takes(lance_whirls, 2)),
    'lance_pierces': (-21, 32, 'Lance pierces', takes(lance_pierces, 2)),
    'lance_caught': (-25, 24, 'Lance is caught', [lance_caught]),
}


# ------------------------------------------------------------------ the writer (as in ../gear/sounds.py)

def finish(s, loud):
    """No thud of direct current, no click at either end, as loud as asked; a peak that is too high is pressed down."""
    s = tone(s - np.mean(s), (25, -30), (45, 0), (12000, 0), (18000, -8))
    begins = np.nonzero(np.abs(s) > .004 * np.max(np.abs(s)))[0][0]
    s = s[max(0, begins - 40):]
    last = np.nonzero(np.abs(s) > .0015 * np.max(np.abs(s)))[0][-1]
    s = s[:min(len(s), last + 400)].copy()
    n = min(len(s) // 3, int(SR * .04))
    s[-n:] *= np.linspace(1, 0, n) ** 1.5
    s[:20] *= np.linspace(0, 1, 20)
    for _ in range(4):
        s = s * 10 ** ((loud - kit.decibels(kit.loudness(s))) / 20)
        over = np.abs(s) > .62
        s = np.where(over, np.sign(s) * (.62 + .33 * np.tanh((np.abs(s) - .62) / .33)), s)
    return s


def file_names(name):
    count = len(SOUNDS[name][3])
    return [f'{GROUP}/{name}' + (f'_{i + 1}' if count > 1 else '') for i in range(count)]


def write(path, samples):
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 's16le', '-ar', str(SR), '-ac', '1', '-i', 'pipe:0', '-c:a', 'libvorbis', '-q:a', '4', '-map_metadata', '-1',
                    '-fflags', '+bitexact', path], input=np.asarray(np.clip(samples, -1, 1) * 32767, dtype='<i2').tobytes(), check=True)


def register():
    """The entries and subtitles of SOUNDS; everything else in the two files stays as it is, line for line."""
    path = os.path.join(ASSETS, 'sounds.json')
    with open(path, encoding='utf-8') as f:
        text = f.read()
    data = json.loads(text)
    for name, (_, far, _, _) in SOUNDS.items():
        data[f'{GROUP}.{name}'] = {'subtitle': f'subtitles.circle_of_inevitability.{GROUP}.{name}',
                                   'sounds': [{'name': f'circle_of_inevitability:{n}', **({'attenuation_distance': far} if far else {})} for n in file_names(name)]}
    with open(path, 'w', encoding='utf-8') as f:
        f.write(json.dumps(data, indent=2, ensure_ascii=True) + text[len(text.rstrip()):])
    path = os.path.join(ASSETS, 'lang/en_us.json')
    with open(path, encoding='utf-8') as f:
        lines = f.read().split('\n')
    key = lambda name: f'  "subtitles.circle_of_inevitability.{GROUP}.{name}": '
    lines = [x for x in lines if not any(x.startswith(key(name)) for name in SOUNDS)]
    at = max(i for i, x in enumerate(lines) if x.startswith('  "subtitles.')) + 1                     # (after the last subtitle there is, never the end of the file)
    lines[at:at] = [key(name) + json.dumps(SOUNDS[name][2], ensure_ascii=False) + ',' for name in SOUNDS]
    with open(path, 'w', encoding='utf-8') as f:
        f.write('\n'.join(lines))
    with open(path, encoding='utf-8') as f:
        json.load(f)


def picture(made, path):
    from PIL import Image, ImageDraw
    w, h, across = 200, 130, 10
    sheet = Image.new('RGB', (across * (w + 8), ((len(made) + across - 1) // across) * (h + 60)), (20, 22, 28))
    draw = ImageDraw.Draw(sheet)
    for k, (name, s) in enumerate(made):
        x0, y0 = k % across * (w + 8) + 4, k // across * (h + 60) + 14
        size, hop = 1024, max(1, (len(s)) // w)
        padded = np.concatenate([np.zeros(size // 2), s, np.zeros(size)])
        cut = np.stack([padded[i * hop:i * hop + size] * np.hanning(size) for i in range(w) if i * hop + size <= len(padded)])
        db = 20 * np.log10(np.abs(np.fft.rfft(cut, axis=1)) + 1e-4)
        rows = np.geomspace(2, size // 2 - 1, h).astype(int)[::-1]
        shade = np.clip((db[:, rows].T + 35) / 75, 0, 1)
        rgb = np.stack([shade ** .8, shade ** 1.6, .25 + .5 * shade - .6 * shade ** 3], 2)
        sheet.paste(Image.fromarray((np.clip(rgb, 0, 1) * 255).astype(np.uint8)), (x0, y0))
        env = np.abs(s[:len(s) // w * w]).reshape(w, -1).max(1)
        for i, e in enumerate(env):
            draw.line((x0 + i, y0 + h + 20 - e * 18, x0 + i, y0 + h + 20 + e * 18), fill=(150, 200, 255))
        draw.text((x0, y0 - 12), f'{os.path.basename(name)}  {len(s) / SR:.2f}s', fill=(255, 255, 255))
    sheet.save(path)


def main():
    args = sys.argv[1:]
    only = args[args.index('--only') + 1].split(',') if '--only' in args else list(SOUNDS)
    os.makedirs(os.path.join(ASSETS, 'sounds', GROUP), exist_ok=True)
    made = []
    for name in only:
        loud = SOUNDS[name][0]
        for i, (file, make) in enumerate(zip(file_names(name), SOUNDS[name][3])):
            kit.seed(zlib.crc32(name.encode()) + i)
            s = finish(make(), loud)
            write(os.path.join(ASSETS, 'sounds', file + '.ogg'), s)
            loudest = np.argmax(np.abs(s)) / SR * 1000
            print(f'{file:34s} {len(s) / SR:5.2f} s  peak {np.max(np.abs(s)):.2f} at {loudest:4.0f} ms  loud {kit.decibels(kit.loudness(s)):6.1f} dB (asked {loud})')
            made.append((file, s))
    register()
    if '--look' in args:
        picture(made, args[args.index('--look') + 1])


if __name__ == '__main__':
    main()
