"""Sounds of keys 5 and 6 of the Chaos Primogenitor Pathway (PrimogenitorFxHigher). Made by sounds.py: run that.

Feathers and a voice; what should have stayed away; a wilderness that unfolds like stiff paper; and a little god that cries once. What
goes on for as long as it likes (the five Paramitas, the carriage, the rain of dew) is made by runs_on() and joins itself without a seam.
"""
import numpy as np

from greenwood import *  # noqa: F401,F403
from greenwood import SR, TAU, kit
from sounds import several


# ------------------------------------------------------------------ key 5: the voice

def breathes_in():
    """A long breath through the teeth, wind from all sides, higher and higher (1.4 s): the shriek cuts it off."""
    long = 1.45
    out = silence(long)
    rise = np.linspace(.12, 1, int(SR * long)) ** 1.5
    put(out, filtered(noise(long, 400, 9500), (0, (900, 260, 1), (2300, 500, .5)), (long, (2300, 300, 1), (5200, 900, .6)), floor=.05) * rise, 0, .8)
    put(out, wind(long, (0, 240), (.8, 620), (long, 1500), wide=.22) * rise, 0, .8)
    put(out, leaves(long, (0, .1), (long, 1), dry=.6) * rise, 0, .35)
    put(out, tuned_glass(long, 220, 940, .004) * rise, 0, .16)
    put(out, sub(line(long, (0, 40), (long, 66)), long, .3, .05, .6) * rise, 0, .3)
    return room(out, .3, .10, 3600)[:int(SR * long)] * shape(long, .01, .05)


def shriek():
    """One torn, thin cry far above any human voice, with paper and glass in it. It rolls outward."""
    out = silence(3.4)
    long = 1.55
    t = axis(long)
    f = np.interp(t, (0, .05, .22, .7, 1.2, long), (820, 1420, 1610, 1520, 1290, 760)) * (1 + .010 * np.sin(TAU * 9.5 * t) + .030 * wander(long, 85) + .012 * wander(long, 14))
    torn = .5 + .5 * np.clip(wander(long, 60) + .5, 0, 1)
    voice = sum(g * kit.throat(f * r, .85, 11000, 1.7, .75)[0] * (.7 + .3 * wander(long, 30)) for r, g in ((1, 1), (1.063, .55), (.5, .35), (1.498, .3)))
    voice = filtered(voice * torn + noise(long, 1300, 9500) * .9 * torn, (0, (1300, 380, 1), (2700, 600, .6), (4600, 1200, .22)), (.25, (1650, 420, 1), (3150, 700, .7), (5400, 1300, .25)), (long, (1100, 330, 1), (2300, 600, .5), (4000, 1100, .15)), floor=.05)
    voice *= np.interp(t, (0, .008, .06, .9, long), (0, .9, 1, .75, 0))
    put(out, both(noise(.05, 500, 9000) * dies(.05, 70, .0004), hard(thud(82, 900, .3), 2) * .8), 0, .7)
    put(out, voice, 0, 1.3)
    put(out, through(noise(1.2, 900, 9000) * flutter(1.2, 150, 90, .8, .6), (1900, 700, 1), (4200, 1500, .6)) * hill(1.2, .08, .5, 1.6), .01, .4)         # paper
    put(out, stars(1.0, 11, 'D6', 9, 7), .05, .22)
    put(out, beads(.9, 7, 1700, 4200), .15, .22)
    put(out, opening(noise(2.6, 45, 2200), (0, 2200), (.7, 800), (2.6, 170)) * hill(2.6, .1, .5, 1.7) * (.7 + .4 * wander(2.6, 7)), .1, .85)                # it rolls outward
    return room(hard(out, 1.25), 2.2, .42, 3400)


def shriek_hits(i):
    """A wine glass bursts beside the ear; then only a dull ringing."""
    out = silence(1.7)
    put(out, both(shards(8, .3, 1500, 4800), noise(.03, 700, 9000) * dies(.03, 130, .0004), tap(110, 800, .16)), 0, 1)
    t = axis(1.4)
    ring = sum(g * np.sin(TAU * np.cumsum(f * (1 + .004 * wander(1.4, 8))) / SR + p) for f, g, p in ((1420 + 60 * i, 1, 0), (1437 + 60 * i, .8, 1), (2130 + 90 * i, .35, 2)))
    put(out, ring * np.interp(t, (0, .08, .35, 1.4), (0, 1, .6, 0)), .1, .055)
    put(out, inside(noise(1.3, 60, 900) * dies(1.3, 3, .05)), .05, .5)
    put(out, inside(heartbeat(.8, 54, .25)), .35, .4)
    return room(out, .5, .18, 2600)


def shriek_cracks(i):
    """A hairline runs through the air as through ice."""
    out = silence(1.1)
    put(out, both(splits(.55, 900 + 200 * i), bone(1300, .05)), 0, .8)
    put(out, bent(noise(.3, 900, 7000) * hill(.3, .05, .5, 2) * flutter(.3, 90, 160, .8), line(.3, (0, 0), (.3, 7))), .01, .45)
    put(out, bent(lets_go('D5', .4), line(.4, (0, 7), (.1, 0), (.4, -4))), .0, .35)
    put(out, beads(.5, 5, 1900, 4200), .15, .3)
    return room(out, .8, .28, 5000)


def curse_laid(i):
    """A big feather is drawn over parchment; its last stroke scratches; a whisper without words."""
    out = silence(1.5)
    put(out, ruffle(.42, 1.6, 9), 0, .9)
    put(out, noise(.4, 500, 4200) * flutter(.4, 60, 90, .5) * hill(.4, .6), .02, .3)
    put(out, noise(.16, 1300, 7500) * flutter(.16, 230, 150, .8) * hill(.16, .4), .44, .75)
    put(out, bone(1200, .04), .6, .3)
    put(out, whispers(.75, 4, 6.5) * hill(.75, .3), .58, .55)
    put(out, inside(sub(49, .9, .2, .5, .8)), .45, .3)
    return room(out, .7, .24, 3000)


# ------------------------------------------------------------------ key 5: wings and feathers

def wings_open():
    """Two heavy wings are thrown open like sails (0.5 s), and one gust."""
    out = silence(1.7)
    put(out, ruffle(.4, 2), 0, .5)
    put(out, both(cloak(.5, 1.3, 90), husk(3)), .05, 1.3)
    dip(out, .5, .4, .05)
    put(out, both(husk(4), noise(.07, 200, 3600) * dies(.07, 45, .0008), hard(thud(72, 500, .3), 1.8) * .8), .5, 1.0)
    put(out, wing(3.5, 1.0), .42, 1.3)
    put(out, ruffle(.6, 1.2), .9, .3)
    return room(out, .6, .18, 3400)


def wings_beat(i):
    return room(wing(2.4, .8 + .04 * i), .35, .12, 2600)


def wings_fold():
    """Feathers slide over each other and lie still (0.7 s)."""
    out = silence(1.15)
    put(out, ruffle(.5, 1.7, 11), 0, .9)
    put(out, ruffle(.4, 1.1, 14), .28, .7)
    put(out, both(husk(1.6) * .7, tap(105, 420, .2)), .64, .55)
    return room(out, .35, .12, 3200)


def feathers(i):
    """A feather leaves the wing with a flick, and whistles."""
    out = silence(.6)
    put(out, both(noise(.03, 900, 8000) * dies(.03, 120, .0005), husk(.4) * .7), 0, .7)
    f = (1050, 1180, 960)[i]
    put(out, wind(.45, (0, f * .8), (.1, f * 1.4), (.45, f), wide=.09) * hill(.45, .18, .6, 1.5), .015, .65)
    put(out, swish(.35, 900, 7000, .2), .01, .35)
    return room(out, .35, .13, 4600)


def feather_hits(i):
    return room(put(silence(.65), quill(190 + 22 * i), 0, 1), .3, .1, 3600)


# ------------------------------------------------------------------ key 5: what should have stayed away

def summoned_devil():
    """Slabs are pushed up from below (0.6 s); a furnace door opens; hooves on stone."""
    out = silence(2.4)
    put(out, slides(.6, (0, 14), (.6, 46), size=2.4), 0, .9)
    put(out, soil(.6, coarse=2), 0, .5)
    dip(out, .6, .3, .05)
    put(out, both(anvil(190, .7, 7) * .7, slab(1.6)), .6, 1.0)
    put(out, timber(.4, (0, 24), (.4, 50), size=1.2), .65, .3)
    put(out, whoomp(.9, 1.6), .72, 1.1)
    put(out, flames(1.5, 1.4, 18) * hill(1.5, .15, .5, 1.3), .75, .65)
    for at in (1.3, 1.62):
        put(out, both(hoof(), slab(.5) * .4), at, .9)
    put(out, snort(.4, 3), 1.42, .4)
    return room(hard(out, 1.15), .9, .22, 2400)


def summoned_evil_spirit():
    """Rags whirl round in a chimney (1.4 s); a hiss in many voices; one breath."""
    out = silence(2.7)
    turn = .35 + .65 * np.abs(np.sin(np.pi * np.cumsum(line(1.45, (0, 3), (1.45, 9))) / SR)) ** 1.3
    put(out, hollow(both(cloth(1.45, 20, 200, 4200) * 1.4, wind(1.45, (0, 220), (1.45, 640), wide=.25)) * turn, 2.4, .75) * np.linspace(.35, 1, int(SR * 1.45)), 0, 1)
    dip(out, 1.4, .05, .10)
    put(out, whispers(.7, 6, 7, .8) * hill(.7, .1, .5, 1.4), 1.4, .8)
    put(out, noise(.6, 2000, 8000) * dies(.6, 7, .004), 1.4, .7)
    put(out, tap(105, 700, .2), 1.4, .8)
    put(out, breath(.7, True, .75), 1.85, .55)
    return room(out, 1.2, .32, 2400)


def summoned_wraith():
    """A heavy cloth is dragged over the ground, and stands up (1.2 s)."""
    out = silence(2.3)
    put(out, cloth(1.2, 7, 130, 2600) * line(1.2, (0, .6), (1.2, 1)), 0, 1.3)
    put(out, slides(1.0, (0, 14), (1.0, 24), size=1.3), 0, .22)
    put(out, cloak(.5, 1, 100), .95, .9)
    put(out, wind(1.5, (0, 300), (.7, 760), (1.5, 380), wide=.13) * hill(1.5, .4), .75, .5)
    put(out, choir('D3 1.2 xu', 'alto', 1, 3, effort=.1, breathy=.6, whisper=.6, attack=.4, release=.5, teeth=0), .85, .55)
    return room(out, 1.2, .32, 2200)


def summoned_star_spawn():
    """A sheet of glass tears overhead (0.4 s); small bells drip out of it; something soft lands (1.2 s)."""
    out = silence(2.3)
    put(out, both(bent(noise(.42, 900, 8000) * flutter(.42, 70, 220, .85), line(.42, (0, -5), (.42, 5))) * shape(.42, .01, .05), tear(.42, .8) * .5), 0, .8)
    put(out, tuned_glass(.45, 1100, 520, .02), 0, .3)
    put(out, stars(.9, 12, 'D5', 9, 7, 1), .3, .4)
    dip(out, 1.2, .3, .05)
    put(out, both(hard(thud(68, 420, .4), 1.8), noise(.12, 160, 2200) * dies(.12, 26, .001), husk(2)), 1.2, 1.3)
    put(out, bubbles(.4, 7, 260, 640, .05), 1.25, .3)
    return room(out, 1.2, .3, 4200)


def summoned_demons():
    """An iron gate rises and swings open on rusty hinges (0.9 s); hooves step through (1.3 s); it falls shut (1.9 s)."""
    out = silence(3.0)
    put(out, slides(.4, (0, 16), (.4, 44), size=2.6, ), 0, .7)
    put(out, chain(.4, 6, 500, 1600), .05, .4)
    hinge = grind(.55, (0, 20), (.3, 70), (.55, 34), stone=((410, 26, 1), (930, 50, .9), (1710, 90, .6), (3100, 260, .3))) * hill(.55, .5, .6, .7)
    put(out, hinge, .38, .75)
    dip(out, 1.3, .3, .05)
    for k, at in enumerate((1.3, 1.42, 1.58, 1.69)):
        put(out, both(hoof(), inside(thud(70, 420, .25)) * .7), at, 1.05 if k == 0 else .85)
    put(out, snort(.35, 3), 1.5, .45)
    dip(out, 1.9, .2, .05)
    put(out, both(anvil(146, 1.0, 5), anvil(233, .8, 6) * .7, slab(3), noise(.05, 300, 5000) * dies(.05, 80, .0004)), 1.9, 1.3)
    put(out, chain(.4, 5, 500, 1500), 1.95, .3)
    return room(hard(out, 1.15), 1.2, .26, 2400)


def summon_strikes_devil(i):
    """Claws through hot air; embers spit."""
    out = silence(.75)
    put(out, swish(.16, 240, 5200, .7), 0, .7)
    for k in range(3):
        put(out, noise(.05, 700, 6000) * dies(.05, 70, .0006), .11 + .022 * k, .6)
    put(out, both(tap(120, 800, .16), rip(.12, .7) * .5), .12, .7)
    put(out, whoomp(.4, .5), .12, .5)
    put(out, sizzle(.45, .7, 14) * hill(.45, .15, .5, 1.6), .16, .4)
    return room(out, .4, .13, 3400)


def summon_strikes_evil_spirit(i):
    """A gust of rags, and a gasp."""
    out = silence(.8)
    put(out, both(cloak(.34, 2.4, 180) * 1.5, wind(.34, (0, 420), (.34, 980 + 90 * i)) * .5), 0, 1)
    put(out, breath(.26, True, .95 + .08 * i), .24, .6)
    return room(out, .7, .25, 2800)


def summon_strikes_wraith(i):
    """Linen, and nails."""
    out = silence(.65)
    put(out, swish(.1, 300, 3600, .8), 0, .4)
    for k in range(4):
        put(out, rip(.17 + .02 * i, 1.0 + .13 * k), .07 + .02 * k, .5)
    put(out, tap(130, 600, .12), .08, .4)
    put(out, wind(.45, (0, 700), (.45, 430), wide=.14) * hill(.45, .25), .12, .3)
    return room(out, .6, .2, 3000)


def summon_strikes_star_spawn(i):
    """A long whip of glass beads cracks once."""
    out = silence(.9)
    put(out, both(swish(.17, 500, 6000, .85), beads(.15, 5, 1900, 3600) * .3), 0, .6)
    put(out, both(noise(.025, 900, 10000) * dies(.025, 170, .0003), bone(1000, .05), tap(150, 900, .1) * .7), .17, 1)
    put(out, beads(.5, 7, 1500 + 120 * i, 3900, .5), .18, .6)
    return room(out, .7, .22, 4800)


def summon_strikes_demons(i):
    """Two jaws, one after the other; a snort of black fire."""
    out = silence(.95)
    for k, at in enumerate((.04, .19)):
        put(out, creak(.05, 40, 60, 1.6), at - .04, .3)
        put(out, snap(1.8 + .3 * (i + k) % 2, .5, 7), at, .9)
    put(out, both(snort(.36, 2.6), inside(whoomp(.36, .9)) * .6), .36, .8)
    return room(out, .5, .16, 2600)


def possessed():
    """A sheet is pulled over the head; and there is a second breath, right behind the ear."""
    out = silence(1.7)
    put(out, cloth(.4, 16, 300, 5200), 0, .9)
    put(out, veil(.3, False), .05, .5)
    put(out, inside(tap(76, 420, .3)), .36, .9)
    put(out, tone(breath(.42, True, 1.0), (300, 0), (1500, -3), (5000, -12)), .45, .45)
    put(out, both(breath(.5, False, .72), sing('D3 .45 hx', 'bass', 1, effort=.1, whisper=.8, breathy=.5, release=.1) * .8), .92, .8)
    return room(out, .5, .18, 2400)


def star_lifts():
    """Four long arms uncoil out of the ground (0.4 s); a music box runs backwards."""
    out = silence(2.4)
    put(out, breaks_open(1.2), 0, .7)
    for k in range(4):
        put(out, filtered(noise(.3, 200, 3800) * flutter(.3, 30, 70, .5), (0, (380, 90, 1), (900, 200, .5)), (.3, (760, 120, 1), (1900, 300, .5))) * hill(.3, .6), .08 * k, .6)
    line_ = silence(1.9)
    for k, note in enumerate(('A5', 'F#5', 'G5', 'E5', 'D5', 'A4', 'F#5')):
        put(line_, music_box(note, 1.1), .16 * k, .45)
    put(out, back(line_), .35, .8)
    put(out, tuned_glass(1.6, 260, 620, .006), .4, .3)
    return room(out, 1.0, .3, 3800)


def summon_leaves_devil():
    """The furnace door shuts; stone settles."""
    out = silence(1.5)
    put(out, flames(.3, 1.4, 20) * np.linspace(1, .5, int(SR * .3)), 0, .6)
    put(out, both(anvil(176, .8, 7), slab(1.6)), .22, 1.0)
    put(out, inside(whoomp(.4, 1.2)), .24, .5)
    put(out, both(slides(.6, (0, 34), (.6, 8), size=2), soil(.6, coarse=2)), .35, .55)
    return room(out, .8, .22, 2200)


def summon_leaves_evil_spirit():
    """The whirl in the chimney again; it goes out at the top."""
    out = silence(1.3)
    turn = .35 + .65 * np.abs(np.sin(np.pi * np.cumsum(line(.8, (0, 5), (.8, 15))) / SR)) ** 1.3
    put(out, bent(hollow(both(cloth(.8, 24, 260, 5200), wind(.8, (0, 380), (.8, 1500), wide=.2)) * turn, 1.8, .6), line(.8, (0, 0), (.8, 5))) * shape(.8, .02, .4), 0, 1)
    put(out, whispers(.5, 4, 8, .8) * hill(.5, .2), .1, .35)
    return room(out, 1.0, .32, 3000)


def summon_leaves_wraith():
    """A cloth falls empty to the ground."""
    out = silence(1.2)
    put(out, breath(.35, False, .7), 0, .4)
    put(out, cloth(.5, 11, 160, 3600) * line(.5, (0, .5), (.35, 1), (.5, .4)), .1, 1)
    put(out, both(husk(2.2), tap(96, 420, .2) * .6), .45, .7)
    return room(out, .6, .2, 2600)


def summon_leaves_star_spawn():
    """The tear in the sky draws shut like a zip of glass."""
    out = silence(1.3)
    for k in range(16):
        put(out, both(glass(up('D5', k), .14, 26, .0008), bone(1200 + 60 * k, .02) * .5), .012 * k + .0011 * k * k, .3 + .02 * k)
    put(out, bent(noise(.5, 700, 6000) * flutter(.5, 60, 130, .8) * hill(.5, .7), line(.5, (0, -4), (.5, 5))), 0, .4)
    put(out, both(glass('A6', .6, 7), inside(tap(130, 700, .14))), .47, .4)
    return room(out, .9, .28, 4800)


def summon_leaves_demons():
    """A black flame eats itself up with a deep flutter."""
    out = silence(1.5)
    put(out, inside(whoomp(.4, 1.6), .5, 1400), 0, .7)
    put(out, eats_light(.95, 2.2), .1, 1.3)
    put(out, noise(.95, 45, 700) * flutter(.95, 9, 40, .8, .3) * np.linspace(.3, 1, int(SR * .95)), .1, .8)
    put(out, inside(tap(72, 500, .3)), 1.05, .9)
    return room(out, .7, .2, 1900)


# ------------------------------------------------------------------ key 5: the egg

def egg_laid():
    """Roots plait themselves into a cradle (0.7 s); an egg as large as a barrel settles in; a warm hum begins."""
    out = silence(2.6)
    put(out, roots(.7, 1.2, 12, 42), 0, .9)
    put(out, both(egg(210), log_(82, .5), inside(thud(60, 360, .4)), leaves(.4, (0, 1), (.4, 0), dry=.8) * .5), .72, 1.1)
    put(out, timber(.6, (0, 28), (.6, 8), size=1.6), .78, .5)
    put(out, light(('D3', 'A3', 'F#4'), 1.6, .5, 1.0), .9, .65)
    return room(out, .9, .25, 2600)


def egg_struck(i):
    """Knuckles on thick porcelain; a crack runs."""
    out = silence(.8)
    put(out, both(china(520 + 40 * i, .3, 18, .7), log_(150, .3) * .9, bone(700, .07)), 0, 1)
    put(out, splits(.35, 700), .03, .5)
    put(out, shell(.25, 6, 3), .04, .4)
    return room(out, .5, .17, 3400)


def egg_breaks():
    """Thick shell caves in; roots snap; the hum breaks off (0.35 s)."""
    out = silence(1.9)
    hum = light(('D3', 'A3', 'F#4'), .8, .02, 1)[:int(SR * .36)]
    put(out, bent(hum, line(.36, (0, 0), (.36, -4))) * shape(.36, .01, .015), 0, .7)
    put(out, both(shell(.6, 24, 6), log_(74, .5), hard(thud(70, 700, .35), 2)), 0, 1)
    for k in range(4):
        put(out, both(lets_go(('D3', 'F3', 'A3', 'D3')[k], .25) * .4, twig(chance(350, 700))), .1 + .11 * k, .7)
    put(out, shell(.7, 16, 4), .4, .5)
    put(out, soil(.8, (0, 1), (.8, 0)), .3, .5)
    return room(out, .8, .22, 3000)


def egg_stirs(i):
    """It taps from inside. (It is played again and again, louder and higher, until it hatches.)"""
    out = silence(1.3)
    for k in range(3 + i):
        put(out, both(egg(340 + 25 * k), chip(1900, .05) * .4, inside(tap(110, 500, .1)) * .5), .02 + (.2 - .025 * i) * k, .7 + .08 * k)
    put(out, tuned_glass(1.1, 293, 440), .1, .28)
    return room(out, .6, .2, 3200)


def hatches():
    """The shell bursts open like a flower; a great breath of spring; birds."""
    out = silence(3.2)
    put(out, both(shell(.7, 26, 5), hard(thud(74, 800, .35), 2), noise(.07, 500, 8000) * dies(.07, 50, .0005)), 0, 1)
    for k in range(4):
        put(out, husk(2.6 - .4 * k), .03 + .06 * k, .7)
    put(out, light(WHOLE + ('A5',), 2.6, .08, .9), .06, .9)
    put(out, breath(1.0, True, .7), .3, .45)
    put(out, leaves(2.2, (0, 0), (.4, 1), (2.2, 0), dry=0), .1, .55)
    put(out, birds(1.8, 7), 1.0, .6)
    return room(out, 1.2, .28, 4600)


# ------------------------------------------------------------------ key 6: Paramita

def sheet_(size=1.0):
    """A huge stiff sheet of parchment claps over."""
    k = size ** .5
    out = put(silence(.5 * k), swish(.16 * k, 160 / k, 2600, .85), 0, .5)
    put(out, both(noise(.06, 260 / k, 5200) * dies(.06, 60, .0006), thud(88 / k, 620, .25 * k) * .9), .15 * k, 1)
    return put(out, noise(.22 * k, 500, 5200) * flutter(.22 * k, 40, 26, .85) * dies(.22 * k, 12 / k, .002), .15 * k, .6)


def unfolds_hand():
    """A small thick letter turns over in the air (0.65 s)."""
    out = silence(.85)
    put(out, rustle(.12, 40, 900), 0, .5)
    put(out, noise(.65, 500, 5600) * np.abs(np.sin(np.pi * np.cumsum(line(.65, (0, 9), (.65, 14))) / SR)) ** 2.5 * shape(.65, .02, .1), .04, .9)
    put(out, both(noise(.03, 500, 5000) * dies(.03, 130, .0005), tap(150, 700, .1)), .66, .6)
    return room(out, .4, .14, 4200)


def unfolds():
    """Sheet after sheet claps over, ring after ring (1.5 s), and a wind of another place comes with them."""
    out = silence(3.9)
    for k in range(8):
        put(out, tone(sheet_(3 + .6 * k), (100, 0), (1200, 0), (6000, -1.4 * k)), .19 * k, 1.0 - .06 * k)
    put(out, wind(3.2, (0, 160), (1.5, 520), (3.2, 260)) * hill(3.2, .5, 1, 1.1), .3, .8)
    put(out, light(OLD, 2.4, .8, 1.0), 1.2, .55)
    put(out, sub(36.7, 2.6, .5, 1.2, .5), .4, .35)
    return room(out, 1.9, .32, 2600)


def folds():
    """The other way round, faster (1.3 s); it ends with one small fold, pressed flat between two fingers (2.4 s)."""
    out = silence(2.75)
    at = 0
    for k in range(9):
        put(out, tone(sheet_(5 - .5 * k), (100, 0), (1200, 0), (6000, -10 + 1.2 * k)), at, .8)
        at += .19 - .008 * k
    put(out, back(wind(1.6, (0, 200), (1.6, 700)) * hill(1.6, .3)), 0, .5)
    for k in range(4):
        put(out, crease(.5, .8 + .1 * k), 1.6 + .17 * k, .5 - .05 * k)
    out = room(out, .8, .22, 2800)
    dip(out, 2.4, .3, .05)
    put(out, both(crease(1.0, 1.0), noise(.05, 900, 6000) * dies(.05, 60, .0005), inside(tap(150, 900, .1))), 2.4, .9)
    return out


def pulled_in():
    """Four sheets clap shut round somebody (0.3 s); a held breath; they fall open (0.6 s)."""
    out = silence(1.5)
    for k in range(4):
        put(out, sheet_(1.4), .035 * k, .6)
    dip(out, .3, .3, .05)
    put(out, both(noise(.07, 300, 5000) * dies(.07, 45, .0005), tap(105, 700, .2)), .3, 1.5)
    out = room(out, .3, .1, 3000)
    dip(out, .6, .05, .22)
    for k in range(4):
        put(out, both(husk(2), noise(.05, 400, 4200) * dies(.05, 70, .0006)), .6 + .04 * k, .7)
    put(out, wind(.7, (0, 640), (.7, 300)) * hill(.7, .2), .62, .5)
    return room(out, .3, .08, 3400)


LAND = 4.45                                     # a land is heard every 4 seconds, and .45 to come and go in


def paramita_wilderness(i):
    """Far wind over a white field, a loose banner, dry branches."""
    out = wind(LAND, *[(x, chance(230, 520)) for x in np.linspace(0, LAND, 7)], wide=.3) * .8
    put(out, noise(LAND, 60, 300) * (.6 + .3 * wander(LAND, 1.5)), 0, .5)
    out = runs_on(out, .45, .6)
    for at in (.7 + .5 * i, 2.6):
        for k in range(4):
            put(out, both(noise(.12, 200, 2600) * hill(.12, .2, .6, 1.5), tap(105, 400, .1) * .4), at + .15 * k + chance(0, .04), .22 * chance(.5, 1))
    for _ in range(4):
        put(out, wood(chance(300, 700), .1), chance(.5, 3.7), chance(.06, .16))
    put(out, timber(.6, (0, 7), (.6, 12), size=3), 1.6 + .8 * i, .14)
    return room(out, 1.2, .3, 2400, size=int(SR * LAND)) * shape(LAND, .02, .08)


def paramita_orchard(i):
    """Heavy leaves; eggs knock softly against each other; bees."""
    out = leaves(LAND, (0, .7), (1.2, .4), (2.4, .9), (3.6, .45), (LAND, .7), dry=.05, low=700) * .9
    out = runs_on(out, .45, .6)
    for at in (.6, 1.9 + .3 * i, 3.1):
        for k in range(int(chance(2, 4))):
            put(out, egg(chance(460, 760)), at + .17 * k + chance(0, .05), chance(.14, .3))
    bee = line(2.6, (0, 176), (.9, 204), (1.6, 188), (2.6, 170)) * (1 + .03 * wander(2.6, 9))
    put(out, through(kit.throat(bee, .8, 4200, 1.7, .8)[0] * (.7 + .3 * wander(2.6, 14)), (460, 160, 1), (1100, 330, .5)) * hill(2.6, .45, 1.4, 1.4), .8 + .5 * i, .10)
    return room(out, .9, .22, 3000, size=int(SR * LAND)) * shape(LAND, .02, .08)


def paramita_underworld(i):
    """Chains swing; very deep under the earth a drum; steps that never arrive."""
    out = noise(LAND, 38, 260) * (.7 + .3 * wander(LAND, 2)) + hollow(noise(LAND, 90, 900), 4, .9) * .25
    out = runs_on(out, .45, .6) * .3
    for at in (.5, 2.5):
        put(out, inside(skin(46, 1.2, .5, .3, 4)), at, .75)
    for at in (1.1, 3.0 - .4 * i):
        put(out, tone(both(chain(.7, 6, 420, 1500), timber(.5, (0, 9), (.5, 16), size=2) * .6), (300, 0), (1500, -3), (5000, -12)), at, .22)
    for k in range(6):
        put(out, inside(tap(108, 520, .12)), .35 + .62 * k, .10)
    return room(out, 1.9, .4, 1500, size=int(SR * LAND)) * shape(LAND, .02, .08)


def paramita_black_lake(i):
    """Still water. One drop; its rings run out. Reeds."""
    out = noise(LAND, 70, 620) * (.45 + .3 * wander(LAND, 1.2)) * .35 + sea(LAND, 2, 1, 0) * .3
    out = runs_on(out, .45, .7) * .6
    put(out, both(drop(430 + 60 * i, .4), drop(690, .3) * .3), 1.3 + .4 * i, .5)
    for k in range(4):
        put(out, noise(.4, 180, 900) * hill(.4, .4), 1.55 + .4 * i + .33 * k, .16 - .03 * k)
    put(out, leaves(1.6, dry=.7, low=1500, dense=.5), .2 + i * 1.7, .22)
    put(out, bubbles(3.4, 5, 160, 420, .06), .4, .18)
    return room(out, 1.6, .4, 2400, size=int(SR * LAND)) * shape(LAND, .02, .08)


def paramita_eyrie(i):
    """Thin high wind between rocks; a far bird calls once."""
    out = wind(LAND, *[(x, chance(620, 1250)) for x in np.linspace(0, LAND, 8)], wide=.12) + wind(LAND, *[(x, chance(260, 460)) for x in np.linspace(0, LAND, 6)], wide=.3) * .7
    out = runs_on(out, .45, .7)
    d = .85
    way = line(d, (0, 2100), (.12, 2500), (.4, 2250), (d, 1500)) * (1 + .03 * np.sin(TAU * 11 * axis(d)))
    call = (np.sin(TAU * np.cumsum(way) / SR) + .4 * np.sin(TAU * np.cumsum(way * 2.01) / SR) + noise(d, 1600, 5200) * .5) * hill(d, .15, .6, 1.4)
    put(out, room(call, 1.4, 1.2, 3400), 1.0 + 1.3 * i, .10)
    return room(out, 1.4, .3, 3600, size=int(SR * LAND)) * shape(LAND, .02, .08)


def raven(i):
    out = silence(.8)
    put(out, caw(1 + .1 * i, .32 + .03 * i, 520 - 25 * i), 0, 1)
    if i == 1:
        put(out, caw(1.05, .24, 480), .4, .7)
    return room(out, .5, .16, 3600)


def dead_rise(i):
    """Earth breaks; old iron is lifted out of it; a pole knocks upright (0.6 s)."""
    out = silence(1.5)
    put(out, both(breaks_open(1.3), roots(.4, 1.5, 9, 26) * .4), 0, .9)
    put(out, chain(.4, 6, 600, 1900), .2, .5)
    put(out, slides(.3, (0, 20), (.3, 50), size=.7), .25, .4)
    dip(out, .6, .3, .05)
    put(out, both(wood(260, .2), log_(150, .25), tap(105, 600, .16)), .6, 1.0)
    put(out, cloak(.5, 2, 180), .62, .6)
    return room(out, .7, .2, 2600)


def death_knight():
    """A grave slab slides; plate armour stands up piece by piece (to 1 s); a long sword is dragged over stones."""
    out = silence(2.8)
    put(out, slides(.5, (0, 12), (.5, 34), size=3), 0, .9)
    for k in range(7):
        put(out, both(anvil(chance(260, 560), .35, 13), anvil(chance(900, 1500), .15, 26) * .4, tap(110, 700, .12)), .22 + .115 * k, .4 + .05 * k)
    put(out, both(slab(2), anvil(150, .7, 7) * .5), 1.02, .9)
    put(out, noise(1.0, 900, 6500) * flutter(1.0, 46, 30, .6, .6) * hill(1.0, .4, .7, 1.1), 1.3, .3)
    put(out, bent(steel(820, 1.2, 1.6, .2), line(1.2, (0, -1), (1.2, 1))) * hill(1.2, .4, .5, 1.1), 1.3, .3)
    put(out, stones(.8, 6, 500, 1500), 1.35, .25)
    put(out, tone(breath(.8, False, .5), (100, 2), (900, 0), (4000, -12)), 1.9, .6)
    return room(out, 1.4, .3, 2300)


def orchard_egg(i):
    """A stalk snaps high up; a whistle downward; it bursts (0.6 s) and lets out one warm note."""
    out = silence(1.9)
    put(out, twig(1300), 0, .45)
    put(out, leaves(.2, (0, 1), (.2, 0), dry=0), 0, .25)
    put(out, wind(.55, (0, 1500), (.55, 640), wide=.09) * np.linspace(.15, 1, int(SR * .55)), .05, .35)
    dip(out, .6, .1, .04)
    put(out, both(shell(.3, 11, 2), husk(1.4), tap(105, 700, .18)), .6, 1.0)
    put(out, light((('D4', 'A4'), ('F#4', 'A4'), ('A4', 'D5'))[i] + ('E5',), 1.1, .05, .7), .64, .5)
    return room(out, .8, .24, 3800)


def underworld_takes():
    """Black water opens without a splash; wooden arms creak upward; a far choir breathes in."""
    out = silence(2.3)
    put(out, opening(noise(.6, 40, 1600), (0, 260), (.25, 1100), (.6, 220)) * hill(.6, .35), 0, 1)
    put(out, bubbles(.8, 7, 90, 260, .12), .05, .55)
    for k in range(3):
        put(out, timber(.55, (0, 8 + 3 * k), (.55, 30), size=2.2), .22 + .2 * k, .6)
    put(out, choir('D3 1.3 Mo', 'bass', 1, 4, effort=.15, breathy=.45, attack=.9, release=.2, teeth=0), .4, .8)
    put(out, choir('F3 1.2 Mo', 'tenor', 1, 3, effort=.1, breathy=.5, attack=.9, release=.2, teeth=0), .5, .5)
    return room(out, 1.4, .34, 1800)


def dragged():
    """Weeds draw tight round the ankles; a pull; ripples slap the shore."""
    out = silence(1.6)
    put(out, both(timber(.3, (0, 30), (.3, 80), size=.8) * .6, cloth(.3, 20, 200, 2600)), 0, .7)
    put(out, both(hard(thud(74, 520, .3), 1.8), noise(.3, 120, 1500) * dies(.3, 14, .003)), .3, 1)
    put(out, bubbles(.8, 14, 130, 480, .09), .33, .7)
    for k in range(3):
        put(out, noise(.22, 260, 2600) * hill(.22, .15, .6, 1.6), .7 + .24 * k, .4 - .1 * k)
    return room(out, .7, .2, 2200)


def eyrie_feather(i):
    """A feather as long as a spear drops out of the sky (0.15 s)."""
    out = silence(.85)
    put(out, bent(swish(.16, 700, 7000, .95), line(.16, (0, 3), (.16, -3))), 0, .7)
    dip(out, .15, .2, .03)
    put(out, both(quill(130 + 15 * i, .5) * 1.1, soil(.25, (0, 1), (.25, 0)) * .5), .15, 1)
    return room(out, .45, .15, 3400)


# ------------------------------------------------------------------ key 6: the carriage

def wheels(seconds, speed=11.0):
    """Iron rims on gravel."""
    knock = np.exp(-(np.cumsum(speed * (1 + .3 * wander(seconds, 9))) / SR % 1) * 5)
    return noise(seconds, 110, 1500) * (.35 + .5 * knock) + crumbs(seconds, int(90 * seconds), 600, 4200, .008) * .7


def carriage_comes():
    """At full gallop, out of nowhere (0.7 s): hooves, chains, wheels, two snorts, a brake."""
    out = silence(2.3)
    comes = np.linspace(0, 1, int(SR * .75)) ** 1.6
    put(out, wheels(.75, 18) * comes, 0, 1.2)
    put(out, gallop(.75, 3.2, 3.0, -1), 0, 1.1)
    put(out, gallop(.7, 3.1, 3.0, -1), .06, .7)
    put(out, chain(1.0, 9), .3, .4)
    brake = grind(.6, (0, 90), (.6, 22), stone=((520, 40, 1), (1180, 80, .8), (2300, 160, .45))) * hill(.6, .15, .5, 1.2)
    put(out, both(brake * .8, slides(.6, (0, 60), (.6, 12)) * .7), .7, .8)
    put(out, both(snort(.4, 3), inside(tap(80, 500, .2)) * .6), 1.05, .8)
    put(out, snort(.36, 2.6), 1.42, .65)
    put(out, chain(.35, 3), 1.3, .25)
    return room(out, .8, .2, 2800)


def carriage(i):
    """Eight hooves at a trot, wheels on gravel, harness bells: a second of it, and it runs on into the next."""
    long = 1.4
    out = wheels(long, 12) * .55 + timber(long, (0, 7), (long, 8), size=1.4) * .25
    out = runs_on(out, .4, .7)
    for k in range(9):
        at = .125 * k + .06
        if at < long - .2:
            fade = min(1, at / .3 + .3, (long - at) / .4)
            put(out, hoof(), at + chance(-.008, .008), .38 * fade * chance(.8, 1.1))
    for k in range(4):
        put(out, both(steel(2350 + 170 * (k % 2), .25, 16, .2), steel(3150, .2, 20, .2) * .5), .12 + .25 * k + chance(0, .02), .07)
    return room(out, .3, .1, 3200, size=int(SR * long)) * shape(long, .02, .06)


def carriage_runs_over(i):
    """Hooves and a wheel over something soft; a short bump; gravel."""
    out = silence(1.0)
    for at in (0, .09, .17):
        put(out, both(hoof(), inside(tap(84, 420, .2))), at, .8)
    put(out, both(hard(thud(70, 520, .3), 2), cloth(.2, 24), timber(.2, (0, 30), (.2, 14), size=2) * .7), .27, 1)
    put(out, chain(.2, 3), .3, .3)
    put(out, wheels(.6, 14) * hill(.6, .1, .5, 1.3), .25, .8)
    return room(out, .4, .13, 2600)


def carriage_leaves():
    """It whips off; hooves and wheels fade into smoke (0.7 s)."""
    out = silence(1.9)
    put(out, both(noise(.03, 900, 9000) * dies(.03, 150, .0003), swish(.2, 400, 5000, .3) * .6), 0, .8)
    goes = np.linspace(1, 0, int(SR * 1.0)) ** 1.5
    put(out, wheels(1.0, 17) * goes, .05, 1)
    put(out, gallop(.95, 2.8, 3.6, 1), .05, 1.1)
    put(out, opening(noise(1.3, 80, 3000), (0, 2400), (1.3, 240)) * hill(1.3, .25, .7, 1.5), .3, .6)
    return room(out, 1.0, .26, 2600)


# ------------------------------------------------------------------ key 6: Madame

def pomelo():
    """A leafy branch is swung up (0.7 s) and shaken once (0.8 s); berries and drops patter."""
    out = silence(2.2)
    put(out, both(leaves(.7, (0, .2), (.5, .8), (.7, .4), dry=.1), swish(.65, 200, 2600, .7) * .5), 0, .7)
    put(out, timber(.4, (0, 14), (.4, 34)), .2, .35)
    dip(out, .8, .3, .05)
    put(out, both(leaves(.7, (0, 1), (.18, .5), (.25, .9), (.7, 0), dry=.1) * 1.3, wood(330, .12) * .6, twig(700) * .5), .8, 1.1)
    for _ in range(12):
        put(out, both(wood(chance(700, 1300), .05), tap(170, 900, .08)), .95 + chance() ** 1.3 * .8, chance(.12, .4))
    for _ in range(7):
        put(out, drop(chance(700, 1500), .25), .95 + chance(0, .9), chance(.12, .3))
    put(out, light(('D4', 'A4', 'E5'), 1.2, .2, .5), .85, .3)
    return room(out, .8, .24, 4400)


def pomelo_rain(i):
    """Light rain on large leaves."""
    long = 1.4
    out = noise(long, 1200, 7500) * (.6 + .3 * wander(long, 20)) * .10
    for _ in range(46):
        f = chance(420, 1300)
        put(out, both(noise(.02, f, f * 5) * dies(.02, 220, .0004), wood(f, .035) * .5), chance(0, long - .05), chance(.05, .35))
    for _ in range(5):
        put(out, drop(chance(620, 1200), .22), chance(.05, long - .3), chance(.08, .2))
    return runs_on(room(out, .5, .16, 4600, size=int(SR * long)), .4, .8)


def dew(i):
    """One drop falls into a full cup."""
    out = silence(1.3)
    f = step((4, 5, 7)[i], 'D5')
    put(out, both(drop(f * .5, .3), noise(.015, 1200, 6000) * dies(.015, 260, .0004) * .3), 0, .9)
    put(out, both(glass(f, 1.1, 4, .002), glass(f * 1.5, .7, 6, .003) * .35), .03, .4)
    put(out, drop(f * .75, .2), .11, .25)
    return room(out, .9, .3, 4600)


def graves_open():
    """Earth heaves, a stone comes up (0.4 s); slabs are pushed apart (0.9 to 1.7 s); a green glow hums; flowers pop open."""
    out = silence(3.5)
    put(out, both(breaks_open(2.2), slides(.42, (0, 12), (.42, 38), size=2.6) * .8), 0, .9)
    put(out, slab(1.6), .42, .7)
    put(out, slides(.4, (0, 16), (.4, 40), size=3), .9, .9)
    put(out, slides(.4, (0, 20), (.4, 46), size=2.4), 1.28, .8)
    put(out, light(OLD, 2.0, .6, 1.0), 1.3, .7)
    put(out, pops(.8, 7), 1.5, .28)
    put(out, soil(1.0, (0, 0), (.3, 1), (1.0, 0), coarse=2), .9, .5)
    return room(out, 1.4, .3, 2400)


def friend_rises():
    """A sigh comes down from above (0.9 s); the first breath after a long dive; a warm chord."""
    out = silence(3.1)
    put(out, bent(breath(.9, False, .9), line(.9, (0, 5), (.9, -2))), 0, .3)
    put(out, tuned_glass(.9, 660, 293), 0, .28)
    dip(out, .9, .12, .07)
    put(out, both(inside(tap(82, 500, .3)), blow(400, 5200) * .8, husk(1.5) * .6), .9, .9)
    put(out, light(WHOLE, 2.0, .06, 1.0), .9, .8)
    put(out, breath(.5, True, .95) * 1.2, 1.0, .75)
    put(out, breath(.55, False, .95), 1.6, .4)
    put(out, pops(.7, 6), 1.0, .2)
    return room(out, 1.1, .28, 4000)


# ------------------------------------------------------------------ key 6: Divine Mother

def conceives():
    """Two arms of light unfold like strings that are tuned upward (0.8 s); leaves; a very soft heartbeat of light."""
    out = silence(3.2)
    for k, (a, b) in enumerate((('D3', 'D4'), ('A3', 'A4'), ('D4', 'F#5'))):
        put(out, tone(taut(.85, a, b, .1), (200, 0), (1500, 0), (5000, -10)) * .6 + tuned_glass(.85, kit.hz(a) * 2, kit.hz(b) * 2)[:int(SR * .85)] * .35, .03 * k, .5)
    put(out, leaves(1.4, (0, .2), (.7, 1), (1.4, 0), dry=.05), .1, .5)
    put(out, light(WHOLE, 2.3, .1, 1.0), .8, .8)
    for at, g in ((1.3, 1), (1.55, .7), (2.2, .8), (2.45, .5)):
        put(out, both(inside(tap(78, 380, .3)), bowl('D3', .5, .03) * .3), at, .45 * g)
    return room(out, 1.3, .32, 3800)


def eats(i):
    """A stroke swallowed by deep velvet; a glass bell answers (0.4 s)."""
    out = silence(1.4)
    put(out, both(inside(hard(thud(86, 520, .3), 1.8)), cloth(.3, 14, 160, 1500)), 0, .8)
    put(out, back(noise(.3, 150, 1800) * dies(.3, 9, .01)), .06, .5)
    dip(out, .4, .4, .05)
    f = step((0, 2, 3)[i], 'D5')
    put(out, both(glass(f, 1.0, 4, .002) * .7, glass(f * 1.004, 1.0, 5, .002) * .5, glass(f * 1.5, .8, 5, .003) * .6, rubbed(f / 2, .9, .06, .6) * .7), .4, .65)
    return room(out, .9, .28, 4000)


def goes_out():
    """A lamp is turned down; dry leaves fall."""
    out = silence(1.9)
    fading = light(WHOLE, 1.1, .02, .6)
    put(out, opening(bent(fading, line(1.1, (0, 0), (1.1, -4))), (0, 5000), (1.0, 300)), 0, .8)
    put(out, both(bone(900, .04), anvil(1300, .08, 40) * .4), 0, .35)
    put(out, noise(.4, 300, 2600) * hill(.4, .3), .75, .3)
    put(out, leaves(1.0, (0, .6), (.3, 1), (1.0, 0), dry=1), .8, .5)
    return room(out, .9, .26, 3000)


def little_god_sun():
    """A small gong, warm, and a yawn of brass."""
    out = silence(2.3)
    put(out, both(bronze(293, 1.9, 1.1, .6, .5), bronze(196, 1.9, 1.3, .8, .3) * .7), 0, .8)
    put(out, bent(tone(brass('D4', 1.0, .5, 2, .2, .4, ((0, .4), (.4, 1), (1.0, .2))), (300, 0), (1800, -3), (5000, -14)), line(1.0, (0, -3), (.4, 2), (1.0, -5))), .35, .5)
    put(out, flames(1.1, .5, 8) * hill(1.1, .3), .1, .25)
    return room(out, 1.0, .28, 3600)


def little_god_storm():
    """Far thunder no larger than a cat; and it purrs."""
    out = silence(2.3)
    put(out, opening(noise(1.2, 50, 2600), (0, 2400), (.2, 700), (1.2, 200)) * hill(1.2, .06, .5, 1.8) * (.6 + .5 * np.clip(wander(1.2, 12), -1, 1)), 0, .9)
    put(out, splits(.15, 900), 0, .35)
    purr = through(noise(1.4, 90, 1600) * flutter(1.4, 25, 23, .9, .1), (210, 60, 1), (520, 120, .6), (1200, 300, .2)) * (.5 + .5 * np.abs(np.sin(TAU * .7 * axis(1.4)))) * shape(1.4, .15, .3)
    put(out, purr, .75, .7)
    return room(out, .9, .24, 2600)


def little_god_winter():
    """Frost grows over a window; a triangle."""
    out = silence(2.3)
    put(out, crumbs(1.2, 90, 1800, 8000, .006, 1.2), 0, .8)
    for k in range(5):
        put(out, splits(.12, 1500), .12 + .2 * k + chance(0, .06), .22)
    put(out, both(steel(1760, 1.6, 2.6, .3) * .6, steel(1760 * 1.335, 1.4, 3, .1) * .5, steel(1760 * 1.51, 1.3, 3, .1) * .4), .8, .4)
    return room(out, 1.1, .32, 5200)


def little_god_night():
    """A curtain is drawn; a cradle song without words, three notes."""
    out = silence(2.9)
    put(out, cloth(.55, 8, 180, 3200), 0, .8)
    put(out, chain(.3, 4, 1800, 2900), .05, .10)
    put(out, hums('A4 .45 M, F#4 .4 M, D4 .9 M', 1, 'alto', .4), .5, 1.0)
    put(out, stars(1.2, 4, 'D6', 6, 5), .9, .10)
    return room(out, .8, .2, 2800)


def little_god_grave():
    """A small bell for the dead; moss; an old key turns (1.1 s)."""
    out = silence(2.4)
    put(out, bell('F4', 2.0, 1.4, .4), 0, .7)
    put(out, noise(.6, 160, 1300) * hill(.6, .4), .3, .3)
    for at, f in ((1.1, 760), (1.26, 540)):
        put(out, both(anvil(f, .18, 24), bone(f, .06), tap(130, 700, .1) * .6), at, .6)
    put(out, timber(.4, (0, 18), (.4, 9), size=2), 1.3, .4)
    return room(out, 1.2, .3, 2600)


def little_god_war():
    """A little sword is drawn from its sheath; a hearth flares."""
    out = silence(1.9)
    put(out, whet(.34, 1300, 2300), 0, .8)
    put(out, whoomp(.7, .8), .45, .8)
    put(out, flames(1.1, .8, 14) * hill(1.1, .2, .5, 1.3), .48, .5)
    return room(out, .7, .22, 3800)


def little_god_stars():
    """A door opens onto nothing; tiny stars ring."""
    out = silence(2.4)
    put(out, both(bone(700, .05), anvil(640, .1, 34) * .4), 0, .45)
    put(out, timber(.4, (0, 20), (.4, 44), size=1.1), .05, .5)
    put(out, wind(1.3, (0, 300), (1.3, 700), wide=.18) * hill(1.3, .3), .3, .35)
    put(out, stars(1.3, 13, 'D6', 9, 5, .8), .45, .38)
    return room(out, 1.5, .4, 4600)


def little_god_fate():
    """A wheel of wood ticks round, slower, and stops."""
    out = silence(2.2)
    at, gap = 0, .055
    while at < 1.6:
        put(out, both(wood(700, .07), bone(1100, .03) * .5, log_(190, .12) * .4), at, .7)
        at, gap = at + gap, gap * 1.17
    put(out, both(log_(130, .3), pluck('A4', .8, .4) * .7), at, .7)
    return room(out, .7, .22, 3200)


def little_god_mind():
    """An eye opens with a click; a thought echoes twice."""
    out = silence(2.3)
    put(out, both(bone(1050, .05), wood(640, .07) * .6), 0, .8)
    for k in range(3):
        one = tongue(.42, 'alto', 'A3', 6, .4, tune=(0, 4, -2), whisper=.5)
        put(out, tone(one, (200, 0), (1500, -2 * k), (5000, -9 * k)), .15 + .5 * k, .7 * .55 ** k)
        put(out, pluck('E5', .6, .3, .5), .2 + .5 * k, .4 * .5 ** k)
    return room(out, 1.2, .34, 3000)


# ------------------------------------------------------------------ key 6: what a nature does

def nature_sun(i):
    return room(put(silence(.7), both(whoomp(.5, .45), noise(.4, 500, 4600) * hill(.4, .2, .6, 1.5) * .5), 0, 1), .35, .12, 3600)


def nature_storm(i):
    out = silence(1.0)
    turn = np.sin(np.pi * np.clip(axis(.8) / .8, 0, 1)) ** 1.2
    return room(put(out, both(wind(.8, (0, 340), (.4, 900 + 90 * i), (.8, 380)) * turn, leaves(.8, dry=.8) * .25), 0, 1), .5, .18, 3200)


def nature_winter(i):
    out = silence(.75)
    put(out, both(splits(.3, 700 + 150 * i), china(1500 + 120 * i, .3, 14, .5) * .5, log_(190, .2) * .5), 0, 1)
    return room(put(out, crumbs(.4, 22, 2000, 7000, .006, .6), .04, .5), .6, .2, 5000)


def nature_night(i):
    out = silence(1.1)
    put(out, inside(noise(.6, 70, 900) * hill(.6, .25)), 0, .9)
    return room(put(out, both(glass(step(3 + i, 'D5'), .9, 4, .02) * .6, glass(step(5 + i, 'D5'), .7, 6, .02) * .5, rubbed(step(i, 'D4'), .8, .15, .5) * .5), .15, .45), 1.0, .34, 2600)


def nature_grave(i):
    out = silence(1.1)
    put(out, bent(breath(.8, False, .75 + .06 * i), line(.8, (0, 3), (.8, -4))), 0, .8)
    return room(put(out, rubbed(up('D4', 3 * i), .8, .2, .4), .1, .16), .9, .3, 2400)


def nature_war(i):
    out = silence(.65)
    put(out, noise(.26, 1500, 8500) * flutter(.26, 120, 90, .6) * hill(.26, .2, .5, 1.3), 0, .7)
    put(out, steel(1500 + 130 * i, .5, 9, .4), 0, .4)
    return room(put(out, crumbs(.4, 24, 2200, 8000, .005, .6), .05, .5), .3, .1, 5000)


def nature_stars(i):
    """A door opens, a step, it shuts."""
    out = silence(.95)
    put(out, both(bone(760, .05), timber(.16, (0, 30), (.16, 60)) * .7), 0, .7)
    put(out, both(tap(120, 700, .14), stars(.1, 2, 'D6', 6, 9) * .3), .22, .7)
    put(out, both(log_(150, .25), bone(560, .06)), .42, .9)
    return room(out, .8, .26, 3600)


def nature_fate(i):
    out = silence(.75)
    put(out, both(wood(620 + 50 * i, .09), log_(170, .16) * .7, bone(1000, .03) * .5), 0, .9)
    return room(put(out, bent(swish(.32, 700, 5200, .35), line(.32, (0, 4), (.32, -5))), .06, .7), .4, .14, 3800)


def nature_mind(i):
    out = silence(1.0)
    note = both(pluck(('A3', 'D4', 'E3')[i], .9, .9), pluck(('E4', 'A4', 'B3')[i], .9, .8) * .6)
    return room(put(out, bent(note, line(.9, (0, 0), (.15, 0), (.9, -4 - i))), 0, 1.2), .6, .2, 2600)


# ------------------------------------------------------------------ key 6: the First Cry

def first_cry(what):
    """A child's first cry; and the world does as it says."""
    out = silence(5.0)
    loud = {'night': .85}.get(what, 1)
    put(out, room(cry(.85, 75, sobs=2 if what in ('night', 'mind') else 1), 2.2, .5, 3400), 0, 1.35 * loud)
    at = 1.0
    if what == 'sun':
        put(out, bronze(73.4, 3.8, .55, 1.3, .6), at, 1.2)
        put(out, bronze(146.8, 3.4, .7, 1.4, .2), at + .02, .6)
        put(out, light(('D4', 'A4', 'D5', 'F#5', 'A5'), 3.0, .5, 1), at + .1, .7)
    elif what == 'storm':
        put(out, opening(noise(3.4, 40, 3200), (0, 300), (.5, 2000), (1.2, 700), (3.4, 170)) * np.interp(axis(3.4), (0, .5, 1.1, 1.6, 2.2, 3.4), (.1, 1, .5, .8, .45, 0)) * (.65 + .5 * np.clip(wander(3.4, 10), -1, 1)), at, 1.6)
        for k, g in ((.5, 1), (1.15, .6), (1.7, .7)):
            put(out, both(crack(.4, 400), hard(thud(52, 520, .7), 2)), at + k, .8 * g)
        put(out, wind(3, (0, 300), (1.2, 700), (3, 260)) * hill(3, .4), at, .5)
    elif what == 'winter':
        for k in range(6):
            put(out, tone(both(splits(.45, 700 - 60 * k), shards(4, .3, 1700, 4200) * .35, slides(.3, (0, 60), (.3, 30), size=.8) * .6), (100, 0), (1500, 0), (7000, -2 * k)), at - .1 + .33 * k, 1.0 - .11 * k)
        put(out, crumbs(2.4, 150, 1800, 7000, .007), at, .4)
        put(out, light(('D5', 'E5', 'A5'), 2.4, .6, .3), at + .4, .3)
    elif what == 'night':
        put(out, cloth(2.0, 5, 90, 1800) * hill(2.0, .4, .7, 1), at - .1, 1.5)
        put(out, inside(thud(52, 300, .7)), at + 1.4, .9)
        put(out, choir('D3 2.4 oM', 'bass', 1, 4, effort=.15, breathy=.3, attack=.5, release=1.0, teeth=0), at + .3, .6)
        out = opening(out, (0, 9000), (.8, 7000), (2.6, 420), (5.0, 300))
        put(out, stars(1.4, 6, 'D6', 6, 4), at + 1.6, .14)
    elif what == 'grave':
        for k in range(4):
            put(out, both(breaks_open(1.8), slides(.4, (0, 14), (.4, 40), size=2.4) * .6), at - .1 + .3 * k, .65 - .08 * k)
        for k, note in enumerate(('D3', 'F3', 'A2')):
            put(out, tone(bell(note, 2.6, .9, .5), (100, 0), (900, 0), (4000, -12)), at + .3 + .5 * k, .65)
    elif what == 'war':
        for k in range(7):
            put(out, swish(.14, 900, 7000, .9), at - .12 + .19 * k, .25)
            put(out, both(anvil(chance(300, 620), 1.1, 3.6), steel(chance(1200, 2200), 1.0, 4, .4) * .5, tap(105, 800, .16) * 1.2, soil(.2, (0, 1), (.2, 0)) * .6), at + .02 + .19 * k + chance(-.02, .02), .85 - .06 * k)
        put(out, bronze(82, 2.6, .9, 1, .2), at, .4)
    elif what == 'stars':
        for k in range(8):
            put(out, both(log_(chance(95, 170), .4), timber(.25, (0, 24), (.25, 52)) * .6, bone(700, .05)), at - .1 + .2 * k + chance(0, .05), .85 - .06 * k)
        put(out, wind(2.8, (0, 240), (1.4, 640), (2.8, 300), wide=.2) * hill(2.8, .5), at, .5)
        put(out, stars(2.2, 24, 'D6', 10, 4, 1), at, .32)
    elif what == 'fate':
        put(out, both(bell('A2', 3.2, .8, .3), bronze(110, 3, .7, .8, .5) * .6), at, 1.1)
        at2, gap = at + .35, .19
        while at2 < 3.9:
            put(out, both(wood(560, .1), log_(150, .2) * .8, bone(980, .04) * .5), at2, .5 * (1 if at2 < 3 else (4.1 - at2)))
            at2, gap = at2 + gap, max(.05, gap * .92)
        put(out, bell('A2', 1.6, 1.2, .3), at + 1.4, .5)
    else:
        put(out, hums('A4 .7 xM, F4 .8 M, D4 1.2 M', 1, 'alto', .2), at, .9)
        for k in range(5):
            f = (330, 262, 294, 220, 262)[k]
            put(out, room(both(drop(f, .5), glass(f * 2, .9, 4, .004) * .35), 1.8, .8, 2200), at + .5 + .55 * k, .6)
        put(out, inside(noise(2.8, 50, 500) * hill(2.8, .4)), at, .5)
    return room(out[:int(SR * 4.9)], 1.8, .26, 3200)


def cry_takes_sun(i):
    """A beam comes down; a flame roars up and goes out."""
    out = silence(1.4)
    put(out, swish(.2, 500, 6000, .85), 0, .6)
    put(out, glass('D6', .3, 14), 0, .2)
    put(out, both(whoomp(.8, 1.1), noise(.06, 400, 6000) * dies(.06, 60, .0006)), .16, 1)
    put(out, flames(.8, 1.2, 26) * hill(.8, .2, .5, 1.4), .2, .6)
    put(out, light(('D5', 'A5'), .8, .05, 0), .16, .25)
    return room(out, .7, .2, 3800)


def cry_takes_storm(i):
    """One bolt, very near, no warning."""
    out = silence(1.7)
    put(out, noise(.12, 600, 12000) * dies(.12, 32, .0002) * (.6 + .4 * np.clip(wander(.12, 300), -1, 1)), 0, 1.4)
    put(out, both(crack(.4, 500), hard(thud(58, 900, .5), 2.6)), .004, 1.1)
    put(out, opening(noise(1.4, 45, 3600), (0, 3200), (.3, 900), (1.4, 180)) * hill(1.4, .04, .5, 1.7) * (.65 + .5 * np.clip(wander(1.4, 13), -1, 1)), .02, 1.0)
    return room(hard(out, 1.3), 1.0, .24, 2800)


def cry_takes_winter():
    """Ice shuts round a body from below (0.25 s); it bursts (3.9 s)."""
    out = silence(4.9)
    put(out, both(slides(.25, (0, 50), (.25, 120), size=.6), crumbs(.25, 24, 1500, 7000, .007)), 0, .8)
    put(out, both(crack(.3, 600), china(900, .5, 9, .6) * .6, log_(130, .3) * .8), .25, .95)
    for at in (1.1, 2.0, 2.8, 3.3, 3.6):
        put(out, splits(.14, 1300), at, .10 + .03 * at)
    out = room(out, .7, .2, 4200)
    dip(out, 3.9, .1, .05)
    put(out, room(both(shards(16, .5, 1400, 5000), crack(.4, 420), hard(thud(96, 800, .25), 2) * .7), .6, .18, 4600), 3.9, 1.0)
    return out


def cry_takes_night(i):
    """A yawn; a small moon rings; asleep."""
    out = silence(2.2)
    put(out, sing('D4 .3 hx, G4 .45 xa, D4 .5 ox', 'alto', 1, effort=.1, breathy=.55, glide=.3, scoop=2, vibrato=.05, attack=.12, release=.25), 0, 1.0)
    put(out, both(glass('A5', 1.3, 3, .01), rubbed('D5', 1.2, .2, .7) * .5), .85, .4)
    put(out, breath(.7, False, .85), 1.25, .3)
    return room(out, 1.0, .3, 2800)


def cry_takes_grave(i):
    """A stone rises behind somebody (0.4 s); a bell; roots."""
    out = silence(2.0)
    put(out, slides(.42, (0, 14), (.42, 44), size=2), 0, .9)
    put(out, slab(1.6), .4, .8)
    put(out, bell(('F3', 'D3')[i], 1.5, 1.6, .5), .42, .6)
    put(out, roots(.7, 1.1, 10, 30), .55, .5)
    return room(out, 1.0, .26, 2400)


def cry_takes_war(i):
    """Their own weapon turns in the air (0.4 s) and comes down (0.65 s)."""
    out = silence(1.5)
    for k in range(3):
        put(out, swish(.15, 700, 6000, .5), .13 * k, .4 + .08 * k)
    put(out, steel(1250, .5, 6, .2), 0, .2)
    dip(out, .65, .25, .04)
    put(out, both(anvil(380 + 40 * i, .6, 8), noise(.04, 700, 8000) * dies(.04, 110, .0004), hard(thud(88, 800, .25), 2)), .65, 1)
    put(out, steel(1500, .7, 6, .2), .66, .3)
    return room(out, .6, .18, 3800)


def cry_takes_stars(i):
    """A trapdoor opens under the feet (0.3 s), a second one far above (0.4 s), and a fall."""
    out = silence(1.9)
    put(out, both(bone(700, .05), timber(.25, (0, 30), (.25, 70)) * .7), 0, .7)
    put(out, both(log_(100, .35), wood(300, .12)), .26, .9)
    put(out, tone(log_(150, .3), (200, 0), (1500, -8)), .42, .4)
    put(out, bent(wind(1.0, (0, 1300), (1.0, 420), wide=.14) * np.linspace(.2, 1, int(SR * 1.0)), line(1.0, (0, 2), (1.0, -3))), .42, .6)
    put(out, stars(.6, 6, 'D6', 7, 7), .4, .2)
    return room(out, .9, .26, 3600)


def cry_takes_fate(i):
    """A thread winds up fast (1.5 s), and a wheel spins with it."""
    out = silence(2.0)
    at, gap = 0, .13
    while at < 1.45:
        put(out, both(wood(620 + 160 * at, .06), bone(1200, .025) * .4), at, .5)
        at, gap = at + gap, max(.028, gap * .88)
    put(out, taut(1.45, 'D3', 'D5', .3), 0, .5)
    put(out, drawn(1.4, 1100, 3300), .02, .5)
    put(out, both(lets_go('D5', .4), glass('A5', .5, 7) * .4), 1.47, .7)
    return room(out, .7, .22, 3800)


def cry_takes_mind():
    """A mask is laid on softly; a sob turned into a tone; drops for five seconds."""
    out = silence(5.6)
    put(out, both(inside(tap(150, 700, .14)), wood(420, .1) * .5), 0, .5)
    put(out, sing('A4 .18 hx, F4 .16 hx, D4 .9 oM', 'alto', 1, effort=.12, breathy=.45, scoop=1.5, attack=.03, release=.5, vibrato=.5, rate=5), .1, 1.1)
    put(out, rubbed('D4', 1.4, .3, .8), .5, .2)
    at, gap = 1.1, .45
    while at < 5.0:
        f = pick((294, 330, 392, 440))
        put(out, both(drop(f, .4), glass(f * 2, .6, 6, .004) * .25), at, .55 - .06 * at)
        at += gap * chance(.8, 1.4)
    return room(out, 1.2, .34, 2600)


# ------------------------------------------------------------------ two passives

def shed():
    """Dry skin of a snake, large, slides off and crumples (1.5 s). Relief."""
    out = silence(2.4)
    put(out, noise(1.3, 700, 6000) * flutter(1.3, 60, 110, .6, .5) * hill(1.3, .5, .7, .9), 0, .5)
    put(out, leaves(1.4, (0, .3), (.8, 1), (1.4, .2), dry=1, low=1300), 0, .6)
    put(out, rustle(.5, 40, 900), 1.0, .6)
    put(out, both(husk(2.5), tap(105, 420, .16) * .5), 1.45, .5)
    put(out, breath(.7, False, .95), 1.55, .5)
    return room(out, .6, .2, 4000)


def carried_on():
    """Roots open and somebody stands up out of them with a gasp; a figure of twigs falls apart (1.3 to 1.55 s); a thread is pulled in."""
    out = silence(2.6)
    put(out, roots(.7, 1.1, 12, 48), 0, .7)
    put(out, both(husk(2), breath(.32, True, .95) * 1.1), .55, .8)
    put(out, drawn(.55, 1200, 3000), .75, .5)
    dip(out, 1.3, .35, .05)
    put(out, both(topples(5, 520, .09), twigs(.5, 14, 500, 1900, .7)), 1.3, 1.1)
    put(out, leaves(.8, (0, 1), (.8, 0), dry=.9), 1.3, .5)
    put(out, light(('A4', 'D5'), .9, .15, .4), 1.45, .3)
    return room(out, .7, .22, 3400)


# ------------------------------------------------------------------ the list

KINDS, NATURES = ('devil', 'evil_spirit', 'wraith', 'star_spawn', 'demons'), ('sun', 'storm', 'winter', 'night', 'grave', 'war', 'stars', 'fate', 'mind')
LANDS = ('wilderness', 'orchard', 'underworld', 'black_lake', 'eyrie')
_here = globals()

SOUNDS = {
    'breathes_in': (breathes_in,), 'shriek': (shriek,), 'shriek_hits': several(shriek_hits, 2), 'shriek_cracks': several(shriek_cracks, 2), 'curse_laid': several(curse_laid, 2),
    'wings_open': (wings_open,), 'wings_beat': several(wings_beat, 4), 'wings_fold': (wings_fold,), 'feathers': several(feathers, 3), 'feather_hits': several(feather_hits, 3),
    **{f'summoned_{k}': (_here[f'summoned_{k}'],) for k in KINDS}, **{f'summon_strikes_{k}': several(_here[f'summon_strikes_{k}'], 3) for k in KINDS}, 'possessed': (possessed,), 'star_lifts': (star_lifts,),
    **{f'summon_leaves_{k}': (_here[f'summon_leaves_{k}'],) for k in KINDS},
    'egg_laid': (egg_laid,), 'egg_struck': several(egg_struck, 3), 'egg_breaks': (egg_breaks,), 'egg_stirs': several(egg_stirs, 3), 'hatches': (hatches,),
    'unfolds_hand': (unfolds_hand,), 'unfolds': (unfolds,), 'folds': (folds,), 'pulled_in': (pulled_in,), **{f'paramita_{k}': several(_here[f'paramita_{k}'], 2) for k in LANDS},
    'raven': several(raven, 3), 'dead_rise': several(dead_rise, 2), 'death_knight': (death_knight,), 'orchard_egg': several(orchard_egg, 3), 'underworld_takes': (underworld_takes,), 'dragged': (dragged,),
    'eyrie_feather': several(eyrie_feather, 3), 'carriage_comes': (carriage_comes,), 'carriage': several(carriage, 3), 'carriage_runs_over': several(carriage_runs_over, 2), 'carriage_leaves': (carriage_leaves,),
    'pomelo': (pomelo,), 'pomelo_rain': several(pomelo_rain, 3), 'dew': several(dew, 3), 'graves_open': (graves_open,), 'friend_rises': (friend_rises,), 'conceives': (conceives,), 'eats': several(eats, 3), 'goes_out': (goes_out,),
    **{f'little_god_{k}': (_here[f'little_god_{k}'],) for k in NATURES}, **{f'nature_{k}': several(_here[f'nature_{k}'], 3) for k in NATURES},
    **{f'first_cry_{k}': (lambda k=k: first_cry(k),) for k in NATURES},
    **{f'cry_takes_{k}': (_here[f'cry_takes_{k}'],) if k in ('winter', 'mind') else several(_here[f'cry_takes_{k}'], 2) for k in NATURES}, 'shed': (shed,), 'carried_on': (carried_on,),
}

SUBTITLES = {
    'breathes_in': 'A banshee draws breath', 'shriek': 'A banshee shrieks', 'shriek_hits': 'Ears ring', 'shriek_cracks': 'Something cracks in the air', 'curse_laid': 'A feather writes a curse', 'wings_open': 'Great wings open',
    'wings_beat': 'Wings beat', 'wings_fold': 'Wings fold', 'feathers': 'A feather whistles', 'feather_hits': 'A feather strikes',
    'summoned_devil': 'A devil steps out of a furnace', 'summoned_evil_spirit': 'Rags whirl and hiss', 'summoned_wraith': 'A cloth stands up', 'summoned_star_spawn': 'The sky tears like glass', 'summoned_demons': 'An iron gate opens',
    'summon_strikes_devil': 'A devil claws', 'summon_strikes_evil_spirit': 'An evil spirit strikes', 'summon_strikes_wraith': 'A wraith claws', 'summon_strikes_star_spawn': 'A whip of glass cracks', 'summon_strikes_demons': 'A demon bites',
    'possessed': 'Someone is no longer alone', 'star_lifts': 'Long arms lift someone', 'summon_leaves_devil': 'A furnace door shuts', 'summon_leaves_evil_spirit': 'An evil spirit is gone', 'summon_leaves_wraith': 'A cloth falls empty',
    'summon_leaves_star_spawn': 'A tear in the sky closes', 'summon_leaves_demons': 'A black flame eats itself',
    'egg_laid': 'An egg is laid', 'egg_struck': 'An egg cracks', 'egg_breaks': 'An egg caves in', 'egg_stirs': 'Something taps inside an egg', 'hatches': 'Something hatches',
    'unfolds_hand': 'A letter turns in the air', 'unfolds': 'A wilderness unfolds', 'folds': 'A wilderness folds up', 'pulled_in': 'Someone is folded in', 'paramita_wilderness': 'Wind over an old battlefield', 'paramita_orchard': 'Eggs knock in the trees',
    'paramita_underworld': 'Chains swing in the deep', 'paramita_black_lake': 'A drop in still water', 'paramita_eyrie': 'Wind between high rocks', 'raven': 'A raven caws', 'dead_rise': 'The dead get up', 'death_knight': 'A death knight stands up',
    'orchard_egg': 'An egg falls and bursts', 'underworld_takes': 'Black water opens', 'dragged': 'Someone is dragged under', 'eyrie_feather': 'A great feather falls', 'carriage_comes': 'A carriage arrives', 'carriage': 'A carriage drives',
    'carriage_runs_over': 'A carriage runs someone over', 'carriage_leaves': 'A carriage fades', 'pomelo': 'A branch is shaken', 'pomelo_rain': 'Dew falls', 'dew': 'A drop falls', 'graves_open': 'A grave opens', 'friend_rises': 'Someone draws breath again',
    'conceives': 'Arms of light unfold', 'eats': 'A light is fed', 'goes_out': 'A light goes out',
    'little_god_sun': 'A little sun yawns', 'little_god_storm': 'A little storm purrs', 'little_god_winter': 'A little winter grows', 'little_god_night': 'Someone hums in the dark', 'little_god_grave': 'A small bell for the dead',
    'little_god_war': 'A little sword is drawn', 'little_god_stars': 'A door opens onto stars', 'little_god_fate': 'A little wheel stops', 'little_god_mind': 'A thought echoes',
    'nature_sun': 'A breath of fire', 'nature_storm': 'Wind turns', 'nature_winter': 'Ice cracks', 'nature_night': 'Everything is muffled', 'nature_grave': 'A sigh wanders', 'nature_war': 'Sparks fly', 'nature_stars': 'A door opens and shuts',
    'nature_fate': 'A wheel moves on', 'nature_mind': 'A string loses its tone',
    'first_cry_sun': 'A first cry, and noon', 'first_cry_storm': 'A first cry, and thunder', 'first_cry_winter': 'A first cry, and ice', 'first_cry_night': 'A first cry, and night', 'first_cry_grave': 'A first cry, and bells below',
    'first_cry_war': 'A first cry, and falling swords', 'first_cry_stars': 'A first cry, and doors in the sky', 'first_cry_fate': 'A first cry, and a clock', 'first_cry_mind': 'A first cry, and weeping',
    'cry_takes_sun': 'Someone burns in a beam', 'cry_takes_storm': 'Lightning strikes', 'cry_takes_winter': 'Someone freezes', 'cry_takes_night': 'Someone falls asleep', 'cry_takes_grave': 'A gravestone rises', 'cry_takes_war': 'A weapon turns on its owner',
    'cry_takes_stars': 'Someone falls out of the sky', 'cry_takes_fate': 'A thread winds back', 'cry_takes_mind': 'Someone weeps', 'shed': 'An old skin slides off', 'carried_on': 'Someone lives on elsewhere',
}

QUIET = {'breathes_in': 1, 'shriek_cracks': 2, 'curse_laid': 2, 'wings_beat': 7, 'wings_fold': 4, 'feathers': 3, 'feather_hits': 2, **{f'summon_strikes_{k}': 2 for k in KINDS}, **{f'summon_leaves_{k}': 1.5 for k in KINDS},
         'egg_struck': 1, 'egg_stirs': 3, 'egg_laid': 1, 'unfolds_hand': 3, 'pulled_in': 1, **{f'paramita_{k}': 7 for k in LANDS}, 'raven': 3, 'dead_rise': 1, 'orchard_egg': 1.5, 'eyrie_feather': 2, 'carriage': 5, 'pomelo_rain': 6, 'dew': 5,
         'eats': 2, 'goes_out': 2, **{f'little_god_{k}': 1 for k in NATURES}, **{f'nature_{k}': 4 for k in NATURES}, 'cry_takes_night': 2, 'cry_takes_mind': 2, 'cry_takes_fate': 1, 'shed': 3, 'carried_on': 1, 'possessed': 1}
LOUD = {'shriek': 4, 'unfolds': 1, 'hatches': .5, 'cry_takes_storm': 1, **{f'first_cry_{k}': 1.5 for k in NATURES}}
FAR = {'breathes_in': 28, 'shriek': 48, 'unfolds': 32, 'folds': 28, 'carriage_comes': 24, 'hatches': 24, 'summoned_devil': 20, 'summoned_evil_spirit': 20, 'summoned_wraith': 20, 'summoned_star_spawn': 20, 'summoned_demons': 20,
       **{f'paramita_{k}': 40 for k in LANDS}, 'raven': 24, **{f'first_cry_{k}': 24 for k in NATURES}}
HITS = {
    'shriek': (0,), 'shriek_hits': (0,), 'wings_open': (10,), 'feather_hits': (0,), 'summoned_devil': (12,), 'summoned_evil_spirit': (28,), 'summoned_star_spawn': (24,), 'summoned_demons': (26, 38), 'egg_struck': (0,),
    'folds': (48,), 'pulled_in': (6, 12), 'dead_rise': (12,), 'orchard_egg': (12,), 'eyrie_feather': (3,), 'pomelo': (16,), 'friend_rises': (18,), 'eats': (8,), 'cry_takes_storm': (0,), 'cry_takes_winter': (78,), 'cry_takes_war': (13,),
    'carried_on': (26,), 'first_cry_storm': (0,),
}
RUNS = {**{f'paramita_{k}': 80 for k in LANDS}, 'carriage': 20, 'pomelo_rain': 20}
SOFT_START = {'breathes_in', 'wings_beat', 'wings_fold', 'summoned_wraith', 'summoned_evil_spirit', 'underworld_takes', 'carriage_comes', 'friend_rises', 'conceives', 'cry_takes_night', 'shed', 'nature_storm', 'nature_grave', 'nature_night',
              'curse_laid', 'unfolds', 'folds', 'unfolds_hand', 'nature_sun', *(f'first_cry_{k}' for k in NATURES), 'summon_leaves_evil_spirit', 'possessed', 'pulled_in'}
SHRILL_OK = {'dew', 'little_god_winter', 'nature_war', 'summoned_star_spawn', 'summon_strikes_star_spawn', 'cry_takes_winter', 'shriek_cracks', 'nature_winter'}
