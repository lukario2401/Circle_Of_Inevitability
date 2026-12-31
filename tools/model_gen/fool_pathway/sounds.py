"""Synthesizes the sounds of the Fool pathway and writes their events into sounds.json and their subtitles into the language file.

    python3 tools/model_gen/fool_pathway/sounds.py src/main/resources/assets/circle_of_inevitability [--only card,smile] [--sheet out.png] [--list docs/pathways/fool_pathway/EFFECTS.md]

Nothing is copied from anywhere: every sound is put together from the building blocks in ../sound_kit.py (which also says how to add one).
How the nine authorities sound: Destiny: a coin that spins on a table and doesn't fall. The Spirit World: many voices far away that take the same breath. Fooling: a circus organ
behind three walls, then applause. Grafting: a thread pulled through thick cloth. Shapeshifting: something soft that is kneaded. Puppetry: wood on wood, and a string that gets
tight. Mysteries: heavy cloth that falls, and after that nothing. History: a music box in the next room that plays backwards. Miracles: one clear note.
"""
import os
import sys

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..'))

from sound_kit import *  # noqa: E402,F401,F403


# ------------------------------------------------------------------ how the nine authorities sound

def a_destiny():
    return room(mixed(2.6, (coin_rings(3100, .5), 0, .4), (coin_spins(2.3), .1, .8), (level(wood(210, .2)), .08, .3)), .7, .16, 6500)


def a_spirit_world():
    """Many voices, far away, and all of them breathe in at the same moment."""
    crowd = sum(level(sweep(noise(1.5), lambda p, i=i: 500 + 240 * i + 900 * p, .3)) for i in range(5)) * np.sin(np.pi * np.linspace(0, 1, n_of(1.5)) ** 2.2) ** 1.4
    return room(mixed(2.8, (level(choir([220, 277.2, 415.3], 1.5, 'ah', 4, 1.1, .1)) * np.linspace(0, 1, n_of(1.5)) ** 2, 0, .45), (level(crowd), 0, .8), (level(whispers(1.0, 18)), 1.55, .22), (sub(1.4, 52), .3, .4)), 2.4, .5, 3000)


def a_fooling():
    return mixed(4.0, (behind_walls(pipes(merry_go_round(4, .15), 2.0), 3), 0, .9), (behind_walls(applause(1.5, 150), 1), 1.9, .6))


def a_grafting():
    return room(mixed(1.5, (through_cloth(1.0, 3), 0, 1), (tightens(150, .35, 1.3), .9, .4), (level(lowpass(noise(.06), 900) * decay(n_of(.06), .01)), 1.22, .7)), .4, .12, 5200)


def a_shapeshifting():
    return room(mixed(1.6, (kneaded(1.3, 3), 0, 1), (level(squelch(.5, 700, 160, 13)), .8, .4)), .4, .12, 2600)


def knock_of_wood(v=0):
    return mixed(.3, (level(wood(330 + 60 * v, .16)), 0, 1), (level(wood(510 + 80 * v, .1)), .004, .5))


def a_puppetry():
    return room(mixed(1.9, (steps(.7, (0, .14, .34), lambda: knock_of_wood(rnd().uniform(0, 2)), (.6, .8, 1)), 0, .8), (tightens(147, 1.0, 1.7), .4, .7)), .6, .2, 5200)


def a_mysteries():
    """The curtain falls, and it takes even the echo along."""
    return cut_dead(mixed(1.9, (velvet(1.3, 1.2), 0, 1), (sub(1.2, 41, .3, .5), .3, .6)), 1.42, .1)


OLD_TUNE = (659.3, 784, 987.8, 880, 784, 659.3, 587.3, 659.3)


def a_history():
    return behind_walls(mixed(3.2, (reverse(level(music_box(OLD_TUNE, .26, 3.0))), 0, 1)), 1)


def a_miracles():
    return room(mixed(2.6, (glass_note(1174.7, 2.3), 0, .7), (chime(1174.7, 1.8, .5), 0, .7), (chime(2349.3, 1.1, .4), 0, .15)), 2.2, .4, 8000)


# ------------------------------------------------------------------ the five eyes, Permissions, danger

def eye_opens():
    return mixed(.7, (level(squelch(.14, 900, 1900, 40)), 0, .4), (chime(1760, .5, .5), .06, .7), (chime(2637, .4, .4), .12, .4))


def eye_shuts():
    """A lid falls, and somewhere behind it an organ begins."""
    return room(mixed(.9, (level(lowpass(noise(.07), 1500) * decay(n_of(.07), .018)), 0, 1), (thump(130, .15, .5, .03), 0, .7), (behind_walls(pipes([(0, 698.5, .14), (.15, 659.3, .3)], .5), 2)[:n_of(.8)], .05, .5)), .4, .16, 3600)


def all_eyes_shut():
    """Five lids, one after another, faster and faster."""
    lid = lambda: mixed(.2, (level(lowpass(noise(.09), 1300) * decay(n_of(.09), .02)), 0, 1), (thump(105, .2, .5, .04), 0, .9))
    return room(mixed(2.1, (steps(1.1, (0, .26, .46, .6, .69), lid, (.5, .6, .7, .85, 1)), 0, 1), (went_under(level(pipes(merry_go_round(3, .12, 330, .05), 1.2)), 640), .7, .6)), .9, .26, 2800)


def thinks():
    """Stand still and think: a clock, one's own breath."""
    return room(mixed(1.8, (steps(1.7, (0, .5, 1.0, 1.5), lambda: tick(1500), (.6, 1, .6, 1)), 0, .6), (breath(1.3, True, .3), .1, .5)), .5, .16, 3600)


def believed():
    """What was a lie is true now."""
    return room(mixed(1.8, (level(reverse(chime(988, .4, .8))), 0, .5), (chime(988, 1.0, .9), .4, .6), (chime(1480, .9, .7), .45, .4), (level(body(.12, 300, 2400)), .4, .4), (level(shimmer(.9)), .4, .25), (applause(.7, 34), .7, .22)), 1.2, .3, 6500)


def lie_torn():
    return room(mixed(1.1, (level(bandpass(noise(.4), 1300, 7600) * (.3 + 6 * np.abs(lowpass(noise(.4), 60)))) * np.linspace(1, .4, n_of(.4)), 0, 1), (level(rustle(.7, 9)), .3, .4), (laughs(330, 2, .3, 'ah', .8), .42, .16)), .4, .12, 6500)


def permission():
    """A name is written where no other name fits: a stroke of the pen, a clear note, everybody holds their breath."""
    return room(mixed(3.2, (level(scratch(.7, 3)), 0, .5), (glass_note(587.3, 2.2), .6, .6), (chime(1174.7, 1.6, .7), .6, .5), (bell(146.8, 2.2, 1.1), .6, .6), (held_breath(.8), .7, .3)), 2.0, .36, 5200)


def refused():
    return room(mixed(1.0, (tightens(220, .3, 1.2), 0, .5), (level(wood(120, .3)), .28, 1), (behind_walls(laughs(230, 3, .5), 1)[:n_of(.9)], .34, .3)), .5, .16, 3000)


def danger():
    """Half a second before it happens."""
    n = n_of(.5)
    return mixed(.7, (level(tone(glide(880, 1397, .5, 1.5), .5) + .6 * tone(glide(932, 1480, .5, 1.5), .5)) * np.linspace(.05, 1, n) ** 1.6, 0, .8), (coin_rings(2700, .3), .45, .5))


def prayer():
    """Somebody far away writes a line, and it reaches you."""
    return room(mixed(2.2, (level(whisper(1.2, 9, 900, 3200, 71)), 0, .5), (level(scratch(1.0, 8)), .1, .25), (chime(784, 1.4, .5), .9, .5)), 1.8, .4, 4200)


def advance():
    """A Sequence more: the coin that never fell lies still at last, and everything holds its breath."""
    return room(mixed(4.2, (coin_spins(2.0, 2500, 9, 34), 0, .7), (steps(.4, (0, .08), lambda: wood(190, .2)), 1.95, .5), (glass_note(587.3, 1.9), 2.1, .5), (level(choir([146.8, 220, 293.7, 370], 1.9, 'ah', 3, .3, 1.2)), 2.1, .7), (bell(73.4, 2.0, 1.2), 2.1, .7)), 2.2, .34, 4600)


# ------------------------------------------------------------------ key 1: the deck

def card(v):
    """A flick of the wrist; the wiki's card is nearly silent."""
    return mixed(.4, (level(highpass(noise(.012), 2400) * decay(n_of(.012), .003)), 0, .7), (level(whoosh(.26, 900, 5200 + 700 * v, .25, .4)), 0, .7), (level(sweep(noise(.2), lambda p: 3800 + 400 * v, .3)) * (.5 + .5 * np.sin(np.arange(n_of(.2)) * 2 * np.pi * (58 + 6 * v) / SR)) * decay(n_of(.2), .07), .02, .5))


def card_hits(v):
    return room(mixed(.5, (level(highpass(noise(.03), 1800) * decay(n_of(.03), .006)), 0, 1), (body(.05, 500, 3600), 0, .7), (level(wood(240 - 20 * v, .14)), 0, .5), (level(rustle(.25, 3)), .03, .25)), .25, .1, 5200)


def card_true():
    """The picture comes off the card."""
    return room(mixed(1.1, (level(reverse(chime(1319, .25, .8))), 0, .5), (level(leaf_turns(.3)), .18, .5), (chime(1319, .8, .8), .25, .6), (chime(1976, .7, .6), .29, .35)), .8, .24, 6500)


def deck_shuffled():
    """Two halves of a deck run into each other, a bridge, a tap on the table."""
    flick = lambda: level(bandpass(noise(.012), 1500, 6500) * decay(n_of(.012), .003))
    riffle = steps(.75, np.cumsum(np.linspace(.03, .009, 42) * 1.0) * .78, flick, [.4 + .6 * rnd().uniform() for _ in range(42)])
    bridge = steps(.45, np.cumsum(np.linspace(.006, .02, 26)), flick, np.linspace(1, .3, 26))
    return room(mixed(1.8, (riffle, 0, 1), (bridge, .8, .7), (level(wood(260, .15)), 1.35, .4), (level(wood(270, .15)), 1.5, .3)), .3, .1, 7000)


def deck_empty():
    return room(mixed(.7, (level(leaf_turns(.3)), 0, .5), (level(wood(230, .2)), .25, .8)), .3, .1, 4200)


def next_card():
    return mixed(.3, (level(leaf_turns(.22, .6)), 0, .6), (level(tick(2600)), .1, .3))


def card_under():
    return mixed(.5, (level(bandpass(noise(.3), 1100, 5200)) * np.sin(np.linspace(0, np.pi, n_of(.3))) ** 1.5, 0, .7), (level(wood(300, .1)), .27, .5))


def card_magician():
    return room(mixed(1.0, (level(tick(2100)), 0, .7), *((chime(f, .6, .7), .05 + .06 * i, .45) for i, f in enumerate((784, 1047, 1319, 1568)))), .7, .24, 7000)


def card_moon():
    return room(mixed(1.5, (far_bell(196, 1.4, 900), 0, .7), (level(sweep(noise(.8), lambda p: 1800 - 1300 * p, .5)) * env(.8, .1, .4), 0, .4), (howl(247, 330, 1.1), .1, .14)), 1.2, .34, 2400)


def card_sun():
    return room(mixed(1.2, (flames(.9, .8), 0, .7), (level(choir([523.3, 659.3], .8, 'ah', 2, .05, .5)), 0, .35)), .6, .2, 5200)


def card_star():
    return room(mixed(1.4, (level(starlight(1.1, 12)), 0, .6), (chime(1760, 1.0, .9), 0, .5)), 1.2, .34, 8000)


def card_strength():
    return room(mixed(.9, (growl(84, .5, 1.4), 0, .7), (thump(62, .4, .5, .1), .12, 1.1), (body(.15, 200, 2000), .12, .7)), .5, .16, 2600)


def card_chariot():
    return room(mixed(1.0, (steps(.7, (0, .1, .2, .32, .42, .52), lambda: mixed(.1, (level(wood(190, .09)), 0, 1), (level(clank(900))[:n_of(.05)], 0, .15)), (.4, .5, .7, .8, .9, 1)), 0, .8), (level(whoosh(.7, 300, 2600, .7, .6)), 0, .5)), .5, .16, 3600)


def card_hermit():
    return room(mixed(1.1, (level(creak(.4, 40, 80)), 0, .25), (level(lowpass(noise(.05), 2200) * decay(n_of(.05), .01)), .4, .6), (breath(.5), .42, .7)), .8, .3, 2800)


def card_temperance():
    return room(mixed(1.2, (level(bubbles(.8, 22, 500, 1500, .05)), 0, .6), (level(sweep(noise(.8), lambda p: 1100 + 900 * p, .4)) * env(.8, .1, .3), 0, .3), (chime(880, .8, .5), .4, .4)), .7, .24, 5200)


def card_lovers():
    return room(mixed(1.3, (level(harp(440, 1.0)), 0, .5), (level(harp(554.4, 1.0)), .02, .5), (tightens(330, .4, 1.25), .15, .3), (heartbeat(.7, 58), .2, .5)), .9, .28, 4200)


def card_priestess():
    return room(mixed(1.4, (level(leaf_turns(.4)), 0, .5), (level(whisper(.8, 6, 900, 3400, 9)), .15, .4), (glass_note(740, 1.0), .1, .4)), 1.1, .34, 4200)


def card_hanged_man():
    return room(mixed(1.5, (level(whoosh(.3, 400, 2400, .8, .5)), 0, .6), (tightens(110, .3, 1.4), .15, .7), (level(creak(1.0, 16, 26)), .42, .5)), .5, .16, 3000)


def card_wheel():
    """The pegs of a wheel of fortune, slower and slower, and it stops."""
    at = np.cumsum(np.linspace(.035, .2, 11) ** 1.0)
    return room(mixed(1.7, (steps(1.5, at, lambda: tick(1500), np.linspace(.5, 1, 11)), 0, .8), (coin_rings(1900, .5), at[-1], .5)), .4, .14, 5200)


def card_tower():
    return room(np.tanh(mixed(2.2, (level(highpass(noise(.06), 900) * decay(n_of(.06), .014)), 0, 1), (level(bang(1.0)), 0, .9), (steps(1.2, (.15, .3, .42, .6, .8, .95), lambda: level(lowpass(noise(.2), 900) * decay(n_of(.2), .05)), (.9, .7, 1, .6, .5, .3)), .1, .7), (thump(40, .9, .5, .2), .05, 1)) * 1.3), 1.4, .28, 3600)


def card_devil():
    return room(mixed(1.3, (laughs(120, 4, .8, 'oh', .7), 0, .9), (level(crackle(.8, 14, 700, 3600)), .1, .3), (sub(1.0, 43), 0, .5)), .9, .28, 2600)


def card_justice():
    return room(mixed(1.2, (level(clank(1200)), 0, .4), (bell(523.3, 1.0, 1.1), .02, .5), (bell(523.3 * 1.02, .8, 1.0), .24, .4), (level(whoosh(.2, 800, 4200, .5, .4)), .1, .5)), .8, .24, 5200)


def card_empress():
    return room(mixed(1.4, (level(rustle(1.0, 16)), 0, .5), (level(creak(.8, 40, 90)), .05, .25), (level(harp(392, 1.0)), .1, .4), (level(harp(494, 1.0)), .2, .4)), .8, .24, 4600)


def card_death():
    return room(mixed(1.8, (level(whoosh(.5, 200, 2600, .6, .5)), 0, .7), (bell(98, 1.6, 1.2), .3, .8), (steps(.8, (0, .12, .5, .62), lambda: thump(62, .2, .5, .04), (.6, .4, .6, .4)), .4, .4)), 1.3, .32, 2200)


def card_emperor():
    return room(mixed(1.4, (level(sum(level(sung_path([(0, f * .97), (.08, f), (1, f)], .9, 'oh', 4, .004)) for f in (174.6, 261.6, 349.2))) * env(.9, .03, .4), 0, .7), (level(clank(420)), 0, .4), (thump(58, .5, .5, .1), 0, .9)), 1.0, .28, 3000)


def card_hierophant():
    return room(mixed(1.8, (level(choir([196, 261.6, 392], 1.4, 'oh', 3, .15, .7)), 0, .7), (chime(1047, .9, .5), .3, .3)), 1.6, .4, 3000)


def card_judgement():
    return room(mixed(1.7, (level(sung_path([(0, 392), (.12, 392), (.2, 587.3), (1, 587.3)], 1.0, 'ah', 5, .006)) * env(1.0, .02, .4), 0, .8), (level(sung_path([(0, 294), (.12, 294), (.2, 440), (1, 440)], 1.0, 'ah', 5, .006)) * env(1.0, .02, .4), 0, .5), (thump(52, .7, .5, .15), .2, .8)), 1.4, .34, 3800)


def card_world():
    return room(mixed(2.2, (level(whoosh(1.2, 120, 2200, .5, .9)), 0, .7), (level(choir([130.8, 196, 261.6, 329.6], 1.5, 'ah', 3, .3, .8)), .1, .7), (sub(1.4, 40), 0, .8)), 1.8, .36, 3200)


def card_fool():
    return room(mixed(1.8, (pipes(merry_go_round(2, .11), .75), 0, .6), (steps(.7, (0, .11, .22, .33, .5), lambda: coin_rings(rnd().uniform(3400, 5200), .2), (.6, .5, .6, .5, .8)), .1, .35), (laughs(300, 3, .5, 'ah', 1.2), .72, .6)), .9, .26, 5200)


# ------------------------------------------------------------------ key 1: Destiny and the Spirit World

def spirit_vision():
    return room(mixed(1.5, (steps(.4, (0, .13), lambda: level(lowpass(noise(.04), 1800) * decay(n_of(.04), .008))), 0, .7), (level(sweep(noise(.9), lambda p: 700 + 2600 * p, .4)) * env(.9, .3, .4), .15, .4), (glass_note(988, 1.1), .25, .4)), 1.4, .4, 4600)


def coin_flicked():
    return mixed(1.2, (level(tick(2300)), 0, .5), (coin_rings(3300, .9), 0, .7), (level(sweep(noise(.6), lambda p: 3400, .3)) * (.5 + .5 * np.sin(np.arange(n_of(.6)) * 2 * np.pi * 26 / SR)) ** 2 * decay(n_of(.6), .3), .02, .2))


def coin_lands():
    """On the back of the hand, and the other hand on top of it."""
    return mixed(.7, (coin_rings(2900, .3), 0, .5), (level(lowpass(noise(.08), 1600) * decay(n_of(.08), .016)), .02, 1))


def coin_edge():
    """Neither yes nor no: it spins and spins."""
    return room(coin_spins(2.4, 2700, 12, 12), .5, .14, 6000)


def coin_turned():
    """You turn the coin over, and the world has to follow."""
    return room(mixed(2.2, (level(tick(2100)), 0, .7), (coin_rings(2100, .8), .02, .6), (level(sweep(noise(1.2), lambda p: 2400 * .16 ** p, .8)) * env(1.2, .05, .5), .05, .5), (far_bell(98, 1.6, 800), .2, .8), (held_breath(.8), .3, .3)), 1.4, .32, 3800)


def rod_pulls():
    return room(mixed(1.1, (level(creak(.8, 30, 64)), 0, .7), (tightens(130, .7, 1.2), .05, .3), (hum(82, 1.0, 5), 0, .3)), .4, .14, 3400)


def rod_found():
    return room(mixed(1.2, (steps(.5, (0, .09, .18, .27), lambda: knock_of_wood(1), (.5, .7, .9, 1)), 0, .8), (chime(1175, .8, .6), .3, .5)), .5, .18, 5200)


def dream():
    """Eyes shut: the room goes away, and something else is there."""
    return room(mixed(2.8, (breath(1.2, True, .2), 0, .45), (level(reverse(bell(370, 1.4, 1.0))), .2, .5), (hummed([(0, 277), (.4, 370), (.7, 330), (1, 311)], 1.6, 1200), 1.0, .5), (went_under(waves(2.0, 100, 700, 2), 700), .6, .4)), 2.0, .44, 2800)


def dream_ends():
    return room(mixed(.9, (level(sweep(noise(.35), lambda p: 500 + 3400 * p, .7)) * np.linspace(.1, 1, n_of(.35)), 0, .5), (breath(.5, True, .3), .25, .7), (chime(1397, .5, .5), .33, .3)), .5, .18, 5200)


def fate_jams():
    """A great wheel somewhere under everything, and something gets between its teeth."""
    teeth = steps(.8, (0, .16, .31, .45, .57), lambda: mixed(.2, (level(clank(330)), 0, .3), (level(wood(105, .18)), 0, 1)), (.6, .7, .8, .9, 1))
    return room(mixed(2.4, (teeth, 0, .8), (level(creak(1.0, 60, 26)), .6, .8), (level(bang(.7)), .72, .35), (sub(1.2, 44, .1, .8), .7, .7), (coin_rings(1700, .9), .74, .35)), 1.2, .3, 3400)


def fate_flows():
    return room(mixed(3.0, (waves(2.6, 140, 1300, 3), 0, .7), (level(whispers(2.2, 26)), .2, .22), (glass_note(440, 2.4), .1, .3)), 1.8, .4, 3600)


def spirit_leaves():
    """Your spirit gets up, and your body stays where it is."""
    rise = level(tone(glide(220, 660, 1.2, 1.3), 1.2) + .5 * tone(glide(331, 994, 1.2, 1.3), 1.2)) * np.sin(np.pi * np.linspace(0, 1, n_of(1.2)) ** .7)
    return room(mixed(2.6, (breath(1.0), 0, .5), (rise, .1, .3), (level(choir([277.2, 415.3], 1.6, 'oo', 4, .7, .7)), .4, .6), (level(whispers(1.6, 26)), .6, .25)), 2.2, .5, 3400)


def spirit_step(v):
    """One step there is eight out here."""
    return room(mixed(.7, (level(whoosh(.35, 300, 2200 + 400 * v, .4, .5)), 0, .6), (glass_note(660 + 110 * v, .5), .05, .4), (went_under(level(lowpass(noise(.1), 800) * decay(n_of(.1), .03)), 600), 0, .8)), 1.0, .4, 3400)


def spirit_comes_back():
    return room(mixed(1.4, (level(whoosh(.5, 2200, 300, .7, .6)), 0, .7), (thump(62, .4, .5, .08), .42, .9), (breath(.6, True, .4), .5, .5)), .7, .24, 3400)


LIGHTS = (('red', 196, 'ah'), ('orange', 220, 'oh'), ('yellow', 246.9, 'ah'), ('green', 261.6, 'oo'), ('blue', 293.7, 'oh'), ('indigo', 329.6, 'oo'), ('violet', 370, 'ah'))


def light(i):
    """Seven Lights, seven steps of a scale: somebody very old turns toward you, and each has something of its own in the voice."""
    _, f, vowel = LIGHTS[i]
    own = (lambda: growl(74, 1.2, 1.2), lambda: steps(1.2, (0, .4, .8), lambda: clank(260)), lambda: starlight(1.4, 20), lambda: harp(523.3, 1.4), lambda: waves(1.5, 300, 1500, 2),
           lambda: far_bell(164.8, 1.6, 1300), lambda: whispers(1.5, 26))[i]()
    chord = level(choir([f, f * 1.5, f * 2, f * 2.52], 2.6, vowel, 4, .5, 1.3))
    return room(mixed(3.8, (level(reverse(chime(f * 4, .5, .7))), 0, .35), (chord, .3, .9), (chime(f * 4, 1.8, .7), .5, .4), (level(own), .8, .35), (sub(2.4, 49, .4, 1.3), .3, .5)), 2.6, .42, 4600)


def light_strikes():
    """One of the seven stars that fall."""
    return room(mixed(1.8, (level(tone(glide(3200, 420, .4, .7), .4)) * np.linspace(.2, 1, n_of(.4)), 0, .3), (body(.2, 300, 3400), .4, .9), (chime(1480, 1.1, 1.0), .4, .5), (thump(54, .6, .5, .12), .4, 1)), 1.1, .28, 6000)


def light_goes():
    return room(mixed(1.8, (level(choir([392, 587.3], 1.0, 'oo', 3, .1, .8)), 0, .6), (level(shimmer(1.0, rise=False)), 0, .3), (chime(784, 1.0, .4), .5, .3)), 1.8, .4, 4600)


def future_spoken():
    """A sentence that has already happened: everybody hears it, and it isn't loud."""
    v = level(sung_path([(0, 165), (.2, 185), (.45, 156), (.7, 175), (1, 131)], 1.3, 'oh', 3, .006)) * (.3 + .7 * np.abs(np.sin(np.linspace(0, np.pi * 6, n_of(1.3)))) ** .6)
    return room(mixed(3.6, (lowpass(v, 1900), 0, .8), (level(whisper(1.3, 9, 700, 2800, 3)), 0, .4), (bell(98, 2.2, 1.3), 1.3, .8), (coin_rings(2300, 1.2), 1.3, .3), (sub(1.6, 41, .05, 1.0), 1.3, .8)), 2.6, .4, 2800)


def ground_opens():
    return room(np.tanh(mixed(2.4, (level(bang(.8)), 0, .5), (steps(1.4, np.cumsum(rnd().uniform(.05, .16, 12)), lambda: level(lowpass(noise(.2), rnd().uniform(400, 1300)) * decay(n_of(.2), .05)), np.linspace(1, .3, 12)), .05, .9), (thump(36, 1.4, .5, .4), 0, 1.3), (level(sweep(noise(1.6), lambda p: 900 - 700 * p, .8)) * env(1.6, .05, .8), .1, .4)) * 1.3), 1.4, .26, 2200)


def nobody_leaves():
    """A ring that shuts sixty-four blocks away, on every side at once."""
    return room(mixed(2.6, (level(whoosh(1.0, 2600, 160, .8, .7)), 0, .7), (slammed(44, 1.4, 1.2), .85, .8), (level(clank(300)), .87, .3), (far_bell(73.4, 1.6, 600), .95, .5)), 1.8, .34, 2600)


def nobody_dies():
    beat = lambda: mixed(.5, (thump(56, .25, .5, .06), 0, 1), (thump(48, .22, .5, .05), .17, .6))
    return room(mixed(2.8, (steps(1.0, (0, .55), beat, (.9, .6)), 0, .8), (level(choir([293.7, 440, 587.3], 1.6, 'ah', 3, .5, .8)), 1.0, .6), (glass_note(1174.7, 1.4), 1.1, .3)), 2.0, .38, 4200)


def help_comes():
    horn = level(sum(level(sung_path([(0, f * .97), (.08, f), (.45, f), (.5, f * 1.335), (1, f * 1.335)], 1.3, 'oh', 4, .005)) for f in (196, 294))) * env(1.3, .03, .5)
    return room(mixed(2.6, (horn, 0, .8), (steps(1.4, np.cumsum(np.linspace(.13, .06, 14)), lambda: level(lowpass(noise(.08), 700) * decay(n_of(.08), .02)), np.linspace(.3, 1, 14)), .6, .6)), 1.8, .36, 3200)


def accident(v):
    """One accident after the other: something falls, tips over or comes loose."""
    a = (lambda: steps(.9, (0, .12, .3, .41, .6), lambda: glass_shards(.25, 5, 0, .03), (1, .6, .5, .6, .3)), lambda: steps(.9, (0, .17, .3, .4, .47, .52), lambda: clank(rnd().uniform(300, 700)), (1, .8, .7, .5, .4, .3)),
         lambda: mixed(.9, (level(creak(.4, 26, 70)), 0, .6), (slammed(70, .6, .7), .36, 1)))[v]()
    return room(mixed(1.1, (level(a), 0, .9), (thump(74, .3, .5, .06), .02, .5)), .6, .18, 4200)


def my_friend():
    return room(mixed(2.0, (level(harp(294, 1.4)), 0, .5), (level(harp(370, 1.4)), .15, .5), (level(harp(440, 1.4)), .3, .5), (behind_walls(laughs(210, 3, .6), 1)[:n_of(1.2)], .6, .3), (sub(1.4, 49), .1, .4)), 1.4, .34, 3400)


def i_am_back():
    """You said that you would be."""
    return room(mixed(2.6, (level(reverse(bell(147, 1.3, 1.2))), 0, .8), (thump(50, .7, .5, .12), 1.3, 1.1), (breath(.6, True, .4), 1.35, .5), (coin_rings(2500, 1.0), 1.32, .4), (level(choir([147, 220, 294], 1.0, 'ah', 2, .05, .7)), 1.3, .4)), 1.5, .32, 3600)


# ------------------------------------------------------------------ key 2: paper

def dagger(v):
    return mixed(.5, (level(leaf_turns(.12, .5)), 0, .4), (level(highpass(noise(.02), 2600) * decay(n_of(.02), .005)), .01, .7), (level(whoosh(.28, 1200, 6400 + 500 * v, .3, .35)), .01, .8), (tone(3400 + 240 * v, .2) * decay(n_of(.2), .05), .01, .12))


def dagger_sticks(v):
    """Paper that goes into stone like steel."""
    return room(mixed(.6, (level(clank(1500 + 260 * v)), 0, .5), (level(highpass(noise(.03), 1500) * decay(n_of(.03), .006)), 0, .8), (level(sweep(noise(.3), lambda p: 2600, .2)) * (.5 + .5 * np.sin(np.arange(n_of(.3)) * 2 * np.pi * 44 / SR)) * decay(n_of(.3), .08), .01, .35)), .3, .12, 7000)


def dagger_cuts(v):
    return room(mixed(.5, (level(sweep(noise(.12), lambda p: 5200 - 3000 * p, .4)) * decay(n_of(.12), .04), 0, .9), (level(squelch(.18, 1700, 500, 40)), .01, .5), (body(.05, 500, 3600), 0, .6)), .25, .1, 5600)


def cane():
    return room(mixed(.8, (level(whoosh(.24, 300, 2600, .7, .5)), 0, .7), (level(wood(180, .3)), .17, 1), (body(.08, 260, 2600), .17, .8), (thump(76, .3, .5, .05), .17, .8)), .4, .14, 3400)


def brick():
    return room(mixed(.9, (level(lowpass(noise(.12), 1700) * decay(n_of(.12), .024)), 0, 1), (level(clank(210)), 0, .25), (thump(82, .3, .5, .05), 0, .9), (steps(.5, (.1, .2, .27), lambda: level(bandpass(noise(.05), 600, 2600) * decay(n_of(.05), .01)), (.5, .3, .2)), .02, .6)), .35, .12, 3400)


def paper_birds():
    return room(mixed(1.4, (paper_folds(2, .1), 0, .5), (wings(.9, 9, .6), .2, .8), (wings(.8, 8, .5), .32, .6), (level(rustle(1.0, 8)), .2, .25)), .5, .16, 7000)


def cuts_open():
    """Three seconds later every cut opens again."""
    return room(mixed(1.0, (steps(.5, (0, .07, .12, .2, .26), lambda: sweep(noise(.09), lambda p: 4200 - 2600 * p, .4) * decay(n_of(.09), .03), (.6, .8, .7, 1, .9)), 0, .9), (level(squelch(.4, 1300, 260, 25)), .08, .6), (thump(76, .3, .5, .05), .2, .5)), .4, .14, 4600)


def daggers_back():
    return mixed(.9, (level(reverse(whoosh(.35, 1000, 6000, .3, .4))), 0, .7), (steps(.4, (0, .07, .13, .19), lambda: leaf_turns(.1, .5), (.6, .7, .8, 1)), .3, .7))


def figurine_folded():
    return room(mixed(1.0, (paper_folds(4, .15), 0, .9), (knock_of_wood(3), .66, .25)), .3, .1, 7000)


def figurine_takes_it():
    """The blow lands on paper, and you are standing somewhere else."""
    return room(mixed(1.1, (level(bandpass(noise(.1), 900, 6500) * decay(n_of(.1), .03)), 0, 1), (thump(96, .25, .5, .04), 0, .7), (level(rustle(.6, 12)), .06, .5), (level(whoosh(.4, 2600, 500, .3, .5)), .06, .5)), .5, .16, 5600)


def figurine_grows():
    return room(mixed(1.4, (steps(.9, (0, .13, .24, .34, .43, .51, .58), lambda: bandpass(noise(.05), 1500, 6500) * np.linspace(.2, 1, n_of(.05)), np.linspace(.4, 1, 7)), 0, .7), (level(sweep(noise(.8), lambda p: 700 + 2000 * p, .6)) * np.linspace(.1, 1, n_of(.8)), 0, .4), (kneaded(.6, 1), .6, .4), (breath(.4, True, .2), .85, .4)), .4, .14, 5200)


def figurine_burns():
    return room(mixed(1.3, (level(sweep(noise(.3), lambda p: 900 + 3000 * p, .7)) * env(.3, .05, .1), 0, .6), (flames(1.0, .5) * np.linspace(1, .1, n_of(1.0)), .1, .7), (level(rustle(.8, 7)), .1, .3)), .4, .12, 5600)


# ------------------------------------------------------------------ key 2: Fooling

def smile():
    """You smile, and somewhere the show begins."""
    return room(mixed(2.0, (level(chime(1568, .5, .7)), 0, .4), (behind_walls(pipes(merry_go_round(2, .15), 1.0), 1), .08, .8)), .8, .22, 4600)


def smile_blow(v):
    """A blow that does nothing, for now: it is written down."""
    return room(mixed(.7, (level(tone(glide(210 + 30 * v, 420 + 50 * v, .16, .5), .16)) * decay(n_of(.16), .07), 0, .7), (body(.05, 300, 2200), 0, .6), (level(scratch(.25, 1)), .12, .4), (coin_rings(3700 + 200 * v, .3), .3, .3)), .3, .12, 5200)


def bill():
    """The show is over, and here is the bill."""
    return room(mixed(1.9, (level(rustle(.6, 9)), 0, .4), (steps(.4, (0, .1, .2, .3), lambda: coin_rings(rnd().uniform(2400, 3600), .2), (.5, .6, .7, .8)), .1, .4), (thump(54, .6, .5, .12), .5, 1.2), (body(.2, 180, 2200), .5, .9), (pipes([(0, 466.2, .25), (.02, 440, .5), (0, 233.1, .5)], .6) * np.linspace(1, .3, n_of(.6)), .5, .5)), .8, .22, 3400)


def bill_passed_on():
    return room(mixed(1.2, (level(leaf_turns(.3)), 0, .6), (coin_rings(2900, .4), .25, .4), (laughs(270, 3, .45, 'ah', 1.1), .3, .6)), .5, .18, 5200)


def somersault():
    return mixed(.9, (level(whoosh(.6, 240, 1900, .45, .5)), 0, .8), (level(rustle(.5, 5)), .05, .3), (level(lowpass(noise(.08), 800) * decay(n_of(.08), .02)), .62, .6))


def laugh(v):
    """The image that you leave behind laughs at whoever comes near it."""
    return room(laughs((262, 330, 220)[v], (5, 6, 4)[v], (1.0, .95, 1.1)[v], ('ah', 'ah', 'oh')[v], (.8, 1.15, .7)[v]), .7, .24, 4600)


def image_bursts():
    return room(mixed(1.2, (level(bandpass(noise(.05), 400, 6500) * decay(n_of(.05), .012)), 0, 1), (thump(120, .2, .5, .04), 0, .7), (level(rustle(.9, 18)), .04, .5), (level(tone(glide(900, 2600, .25), .25)) * decay(n_of(.25), .1), .02, .2)), .4, .14, 7000)


def confetti():
    return mixed(1.4, (level(bandpass(noise(.04), 700, 6500) * decay(n_of(.04), .009)), 0, .7), (level(rustle(1.2, 22)), .03, .5))


def paints():
    """A brush in the air, and there is something where nothing was."""
    n = n_of(.34)
    stroke = lambda: level(sweep(noise(.34), lambda p: 1300 + 1500 * np.sin(np.pi * p), .6)) * np.sin(np.linspace(0, np.pi, n)) ** 1.2
    return room(mixed(1.5, (steps(.9, (0, .26, .5), stroke, (.7, .8, 1)), 0, .8), (level(squelch(.2, 900, 400, 18)), 0, .25), (level(reverse(chime(880, .4, .6))), .55, .3), (chime(880, .5, .6), .95, .3)), .6, .2, 5200)


def paint_runs():
    """Somebody has seen through it: the colours run down."""
    return room(mixed(1.6, (level(sweep(noise(1.1), lambda p: 1700 * .3 ** p, .7)) * env(1.1, .05, .6), 0, .6), (level(bubbles(1.2, 16, 260, 900, .06)), .1, .5), (steps(1.2, (.4, .7, .9), lambda: bubbles(.12, 1, 500, 900, .08)), .1, .5)), .5, .18, 3800)


def painted_fire():
    return flames(1.8, .9) * env(1.8, .2, .5)


def pit_falls():
    return room(mixed(1.8, (level(sung_path([(0, 520), (1, 170)], .7, 'ah', 7, .03)) * np.linspace(1, .2, n_of(.7)), 0, .4), (level(whoosh(.7, 1500, 200, .3, .6)), 0, .6), (thump(48, .5, .5, .1), .75, 1.1), (level(lowpass(noise(.3), 900) * decay(n_of(.3), .06)), .75, .7)), .9, .3, 2800)


def wall_stops(v):
    return room(mixed(.6, (level(lowpass(noise(.14), 1300) * decay(n_of(.14), .03)), 0, 1), (thump(92 - 8 * v, .3, .5, .05), 0, .4), (body(.07, 240, 2200), 0, .7), (level(wood(130, .2)), 0, .4)), .4, .14, 3000)


def beast_roars():
    return room(mixed(1.8, (growl(62, 1.3, 1.5), 0, 1), (level(sung_path([(0, 130), (.3, 196), (1, 98)], 1.2, 'ah', 13, .05)), .05, .5), (sub(1.2, 40), 0, .25)), .9, .26, 2600)


def beast_strikes():
    return room(mixed(.9, (level(whoosh(.2, 240, 2000, .8, .5)), 0, .7), (jaws(1.3), .14, .9), (body(.1, 200, 2400), .14, .8), (thump(60, .4, .5, .08), .14, 1)), .5, .16, 3000)


def painted_thunder():
    """It isn't there, and they are deaf."""
    n = n_of(1.8)
    roll = level(lowpass(noise(1.8), 320) * (.4 + .6 * np.abs(lowpass(noise(1.8), 7)) * 14)) * decay(n, .7)
    return room(np.tanh(mixed(3.4, (level(highpass(noise(.05), 800) * decay(n_of(.05), .012)), 0, .9), (level(bang(.8)), .01, .9), (roll, .05, 1.1), (level(tone(3900, 1.6)) * np.sin(np.linspace(0, np.pi, n_of(1.6))) ** .5 * .5, .8, .18)) * 1.4), 1.6, .28, 3000)


def treasure_shuts():
    return room(mixed(.9, (hinge(.14, 50, 90), 0, .3), (level(wood(140, .3)), .13, 1), (level(clank(700)), .14, .4), (jaws(.8), .13, .5), (steps(.4, (0, .07, .12), lambda: coin_rings(rnd().uniform(2600, 4200), .15), (.6, .5, .4)), .2, .3)), .4, .14, 4200)


def crowd():
    """Ten strangers who weren't there a moment ago."""
    mutter = lambda: level(sung_path([(0, rnd().uniform(110, 220)), (.5, rnd().uniform(130, 260)), (1, rnd().uniform(100, 190))], rnd().uniform(.14, .32), ('ah', 'oh', 'oo')[int(rnd().uniform(0, 3))], 7, .03))
    return room(mixed(2.0, (grains(mutter, 26, 0, 1.6, (.3, 1), .9), 0, .7), (steps(1.6, np.sort(rnd().uniform(0, 1.4, 12)), lambda: lowpass(noise(.07), 700) * decay(n_of(.07), .015)), 0, .3)), .7, .24, 2800)


def sky_falls():
    n = n_of(2.4)
    t = np.linspace(0, 1, n)
    down = level(tone(glide(900, 60, 2.4, 1.6), 2.4) + .7 * tone(glide(954, 62, 2.4, 1.6), 2.4) + .5 * tone(glide(1420, 91, 2.4, 1.6), 2.4)) * t ** 1.2
    return room(np.tanh(mixed(4.2, (down, 0, .5), (level(sweep(noise(2.4), lambda p: 3000 * .06 ** p, .9)) * t ** 1.4, 0, .8), (level(choir([233.1, 247, 349.2, 370], 2.4, 'ah', 3, 1.8, .1)) * t, 0, .6), (thump(32, 1.6, .5, .5), 2.4, 1.6), (body(.6, 120, 1800), 2.4, 1), (steps(1.0, np.cumsum(rnd().uniform(.03, .13, 10)), lambda: glass_shards(.3, 5, 0, .05), np.linspace(1, .3, 10)), 2.45, .4)) * 1.3), 2.2, .3, 3000)


def made_up():
    """Somebody whom you have invented opens their eyes."""
    return room(mixed(2.2, (level(scratch(.8, 6)), 0, .4), (paper_folds(2, .14), .5, .3), (kneaded(.6, 1), .7, .4), (breath(.7, True, .3), 1.1, .7), (level(harp(392, 1.0)), 1.2, .4), (level(harp(494, 1.0)), 1.3, .4)), 1.0, .26, 4200)


def hides():
    """A cloth over it, and it was never there."""
    return cut_dead(room(mixed(1.0, (level(whoosh(.5, 300, 1500, .5, .7)), 0, .7), (level(lowpass(noise(.4), 1500)) * np.sin(np.linspace(0, np.pi, n_of(.4))), .1, .5), (chime(1175, .4, .4), .5, .25)), .4, .16, 3400), .82, .1)


def found_again():
    return room(mixed(.9, (level(whoosh(.35, 1500, 300, .3, .7)), 0, .7), (chime(988, .5, .6), .15, .4)), .4, .16, 4200)


def bow():
    """You bow: cloth, a heel, and everybody waits."""
    return room(mixed(1.0, (level(rustle(.5, 5)), 0, .5), (level(whoosh(.5, 200, 900, .5, .6)), 0, .5), (level(wood(170, .15)), .05, .5), (held_breath(.5), .3, .4)), .5, .2, 3600)


def reveal():
    """A snap of the fingers, a light, and they see all of it at once."""
    return room(np.tanh(mixed(2.4, (level(highpass(noise(.02), 1300) * decay(n_of(.02), .005)), 0, 1.3), (level(wood(900, .06)), 0, .6), (level(sweep(noise(.4), lambda p: 6200 * .12 ** p, .7)) * decay(n_of(.4), .12), .05, .9), (body(.25, 250, 3400), .07, 1), (thump(52, .7, .5, .14), .07, 1.2), (level(glass_shards(.8, 16, 0, .12)), .08, .4), (chime(1568, 1.2, 1), .07, .4)) * 1.3), 1.2, .28, 6000)


def applauded():
    return room(applause(2.2, 210), .9, .24, 5200)


def thought(v):
    """A thought that isn't theirs: somebody says it with their own voice, from inside."""
    f = (147, 175, 131)[v]
    says = level(sung_path([(0, f), (.3, f * 1.16), (.6, f * .92), (1, f * .8)], .8, 'oh', 4, .01)) * (.3 + .7 * np.abs(np.sin(np.linspace(0, np.pi * 4, n_of(.8)))) ** .7)
    return room(mixed(1.3, (lowpass(says, 1200), .05, .7), (level(whisper(.9, 7, 700, 2600, 30 + v)), 0, .8), (level(tick(900)), .86, .3)), .9, .3, 2600)


def blind():
    """Every eye in sight shuts. The show is all there is."""
    show = level(pipes(merry_go_round(6, .13, 349.2, .02), 2.6))
    show = show * np.linspace(.15, 1, len(show)) ** 1.6
    return room(np.tanh(mixed(4.6, (steps(1.0, (0, .13, .25, .36, .46), lambda: lowpass(noise(.1), 1200) * decay(n_of(.1), .02), (.5, .6, .7, .85, 1)), 0, .8), (show, .3, .7), (laughs(196, 6, 1.4, 'ah', .75), 1.7, .5), (laughs(294, 7, 1.3, 'ah', 1.2), 1.8, .35), (thump(41, 1.0, .5, .3), 2.9, .8), (sub(2.6, 38, 1.4, 1.0), .4, .4)) * .8), 1.8, .3, 4200)


def time_fooled():
    """A clock that isn't sure what comes first."""
    at = (0, .22, .39, .66, .74, 1.02, 1.1, 1.5)
    tocks = steps(1.9, at, lambda: mixed(.12, (level(tick(rnd().uniform(900, 1900))), 0, 1), (level(wood(420, .08)), 0, .4)), (1, .6, 1, .5, 1, .6, .9, 1))
    return room(mixed(3.0, (tocks, 0, .8), (reverse(tocks), .15, .45), (level(reverse(bell(220, 1.3, 1.1))), .2, .5), (bell(220 * 1.03, 1.3, 1.1), 1.5, .5), (level(sweep(noise(1.8), lambda p: 1100 + 700 * np.sin(p * 9), .5)) * env(1.8, .3, .6), .1, .3)), 1.6, .32, 4200)


def history_fooled():
    """The you of a moment ago and you go past each other."""
    return room(mixed(2.6, (level(whoosh(.7, 300, 2600, .6, .5)), 0, .7), (level(reverse(whoosh(.7, 300, 2600, .6, .5))), .35, .7), (behind_walls(reverse(level(music_box(OLD_TUNE[:4], .16, 1.2))), 1)[:n_of(1.6)], .1, .6), (thump(66, .3, .5, .06), .62, .9), (laughs(247, 3, .5), .9, .3)), 1.2, .3, 4200)


def fate_fooled():
    """Fate looks at the wrong one."""
    return room(mixed(2.8, (coin_spins(1.3, 2300, 11, 30), 0, .6), (coin_rings(1900, .7), 1.3, .5), (bell(110, 1.6, 1.2), 1.32, .7), (laughs(220, 4, .7, 'oh', .7), 1.5, .5), (sub(1.4, 43, .1, .8), 1.3, .3)), 1.5, .32, 3400)


# ------------------------------------------------------------------ key 3: the tricks of a Magician

def snap(v):
    """Two fingers."""
    return mixed(.3, (level(highpass(noise(.014), 1500) * decay(n_of(.014), .003)), 0, 1), (level(wood(1150 + 130 * v, .05)), 0, .6), (level(lowpass(noise(.05), 1600) * decay(n_of(.05), .01)), .006, .4))


def air_bullet(v):
    """'Bang', says somebody, and the air does the rest."""
    return room(mixed(.7, (snap(v), 0, .6), (level(sweep(noise(.12), lambda p: 3800 * .16 ** p, .7)) * decay(n_of(.12), .03), .02, 1), (thump(120 - 8 * v, .2, .5, .04), .02, .8), (level(whoosh(.35, 700, 4200, .15, .4)), .03, .5)), .4, .14, 5200)


def air_steam():
    """A steam rifle: a valve, and then the blow."""
    return room(mixed(1.1, (level(highpass(noise(.3), 2600)) * np.linspace(.1, .6, n_of(.3)), 0, .3), (level(bang(.5)), .12, .8), (thump(84, .4, .5, .08), .12, .6), (body(.12, 300, 3400), .12, .9), (level(highpass(noise(.6), 2200) * decay(n_of(.6), .16)), .2, .4), (level(clank(520)), .13, .2)), .5, .16, 4200)


def air_cannon():
    return room(np.tanh(mixed(1.8, (level(bang(.9)), 0, .9), (thump(50, .9, .5, .18), 0, 1.5), (body(.3, 140, 1800), 0, 1), (level(whoosh(.7, 200, 2400, .2, .7)), .04, .6)) * 1.4), 1.2, .28, 3200)


def air_artillery():
    """The wiki's coastal artillery: heard on both sides of the bay."""
    return room(np.tanh(mixed(3.2, (level(highpass(noise(.04), 700) * decay(n_of(.04), .01)), 0, .8), (thump(34, 1.6, .5, .35), 0, 1.8), (body(.5, 90, 1400), 0, 1.1), (level(lowpass(noise(1.6), 300) * decay(n_of(1.6), .45)), .05, .9), (level(whoosh(1.2, 120, 1500, .2, .9)), .05, .7)) * 1.5), 2.6, .34, 2400)


def air_hits(v):
    return room(mixed(.6, (body(.09, 200, 2400), 0, 1), (thump(92 - 8 * v, .25, .5, .05), 0, 1), (level(sweep(noise(.25), lambda p: 1700 * .3 ** p, .8)) * decay(n_of(.25), .06), 0, .6)), .35, .12, 3600)


def air_bounces():
    return room(mixed(.7, (level(tone(glide(400, 1300, .18, .6), .18)) * decay(n_of(.18), .06), 0, .5), (body(.05, 400, 3200), 0, .8), (level(whoosh(.35, 800, 4600, .2, .4)), .02, .6)), .35, .12, 5200)


def wound_moves():
    """A wound walks up an arm."""
    return room(mixed(1.2, (level(squelch(.7, 700, 1500, 15)), 0, .6), (through_cloth(.8, 3), .1, .7), (breath(.5), .6, .3)), .35, .1, 3800)


def wound_given():
    return room(mixed(1.0, (tightens(180, .3, 1.5), 0, .5), (level(squelch(.3, 1700, 300, 30)), .3, .8), (body(.08, 250, 2800), .3, .7), (thump(82, .3, .5, .05), .3, .8)), .35, .12, 3800)


def into_the_flame():
    return room(mixed(.9, (level(sweep(noise(.5), lambda p: 2600 * .14 ** p, .8)) * np.linspace(1, .1, n_of(.5)), 0, .9), (flames(.6, .8) * np.linspace(1, 0, n_of(.6)), 0, .5), (thump(74, .3, .5, .06), .3, .6)), .4, .14, 4200)


def out_of_the_flame():
    return room(mixed(1.1, (level(sweep(noise(.35), lambda p: 350 + 2800 * p ** .6, .8)) * env(.35, .02, .15), 0, 1), (thump(66, .4, .5, .08), .04, .9), (flames(.9, .8) * np.linspace(1, .1, n_of(.9)), .08, .6)), .4, .14, 4600)


def flames_rise():
    return room(mixed(1.2, (level(sweep(noise(.7), lambda p: 260 + 1500 * p, .9)) * env(.7, .15, .3), 0, .8), (flames(1.1, .8) * env(1.1, .2, .4), 0, .7)), .4, .14, 4600)


def flames_sink():
    return room(mixed(1.2, (level(highpass(noise(.8), 2000) * decay(n_of(.8), .22)), 0, .6), (level(sweep(noise(.6), lambda p: 1300 * .2 ** p, .8)) * np.linspace(1, 0, n_of(.6)), 0, .7)), .4, .14, 4200)


def fire_whip():
    return room(mixed(1.0, (level(sweep(noise(.34), lambda p: 400 + 1900 * p, .7)) * np.linspace(.1, 1, n_of(.34)), 0, .7), (level(highpass(noise(.03), 900) * decay(n_of(.03), .006)), .32, 1.2), (body(.07, 500, 4600), .32, .7), (flames(.5, .8) * np.linspace(1, 0, n_of(.5)), .32, .6)), .4, .14, 6000)


def flame_waits():
    """A blast that was about to go off holds still."""
    n = n_of(1.4)
    return room(mixed(1.6, (level(reverse(sweep(noise(.4), lambda p: 1800 * .2 ** p, .8) * decay(n_of(.4), .1))), 0, .8), (level(bandpass(noise(1.4), 200, 1200)) * (.3 + .2 * np.sin(np.arange(n) * 2 * np.pi * 14 / SR)), .3, .6), (level(tone(620, 1.2)) * env(1.2, .1, .5), .35, .15)), .4, .14, 3800)


def cold_flame():
    return room(mixed(1.4, (flames(1.2, .5) * env(1.2, .1, .5), 0, .5), (level(frost(1.1)), 0, .8), (level(sweep(noise(.8), lambda p: 1800 + 2600 * p, .4)) * env(.8, .1, .4), 0, .3)), .8, .26, 8000)


def in_the_sleeve():
    """It is in your pocket now, and nobody has noticed."""
    return mixed(.45, (level(bandpass(noise(.12), 900, 4600)) * np.sin(np.linspace(0, np.pi, n_of(.12))) ** 1.4, 0, .7), (level(leaf_turns(.2, .5)), .06, .5))


def hands_change():
    return room(mixed(.9, (level(whoosh(.24, 600, 3600, .7, .4)), 0, .6), (level(whoosh(.24, 3600, 600, .3, .4)), .12, .6), (snap(1), .2, .8), (level(tone(glide(330, 660, .2), .2)) * decay(n_of(.2), .08), .2, .3)), .35, .14, 5600)


def out_of_the_hat():
    return room(mixed(1.0, (level(lowpass(noise(.2), 1300)) * np.sin(np.linspace(0, np.pi, n_of(.2))), 0, .6), (level(tone(glide(300, 1200, .12, .7), .12)) * decay(n_of(.12), .07), .16, .6), (chime(1568, .6, .8), .22, .4), (applause(.5, 20), .3, .25)), .4, .16, 5600)


# ------------------------------------------------------------------ key 3: Grafting

def seam():
    """Two places are sewn to each other."""
    return room(mixed(2.2, (through_cloth(1.3, 4), 0, .9), (tightens(98, 1.2, 1.6), .1, .5), (level(bandpass(noise(.5), 300, 3600) * (.3 + 5 * np.abs(lowpass(noise(.5), 50)))) * np.linspace(.2, 1, n_of(.5)), .9, .5), (thump(48, .6, .5, .12), 1.35, 1), (glass_note(392, .8), 1.35, .3)), 1.0, .26, 3800)


def goes_through(v):
    return room(mixed(.7, (level(whoosh(.35, 500, 2200 + 500 * v, .5, .6)), 0, .7), (level(lowpass(noise(.1), 900) * decay(n_of(.1), .025)), .15, .6), (tightens(196, .25, .8), .1, .25)), .5, .2, 3600)


def seam_opens_again():
    return room(mixed(1.0, (steps(.6, (0, .08, .15, .21, .26, .3, .33), lambda: mixed(.05, (level(tick(1300)), 0, .5), (level(lowpass(noise(.04), 1600) * decay(n_of(.04), .008)), 0, 1)), np.linspace(.5, 1, 7)), 0, .8), (level(whoosh(.4, 1800, 200, .4, .6)), .3, .6)), .5, .16, 4600)


def no_way_out():
    """The end of every way is tied to its beginning."""
    tune = sum(level(tone(glide(f, f * 1.5, 1.6), 1.6)) * np.sin(np.pi * np.linspace(0, 1, n_of(1.6))) for f in (196, 294)) + level(tone(glide(294, 196, 1.6), 1.6)) * .6
    return room(mixed(3.0, (through_cloth(1.4, 5), 0, .6), (level(tune[:n_of(1.6)]), .1, .5), (level(whoosh(1.4, 200, 1600, .8, .8)), 0, .7), (slammed(52, 1.0, .9), 1.4, .6), (tightens(147, .4, 1.3), 1.0, .4)), 1.6, .34, 3000)


def way_turns():
    """You leave, and you come back in on the other side."""
    return room(mixed(.9, (level(whoosh(.26, 300, 2600, .7, .5)), 0, .7), (level(reverse(whoosh(.4, 300, 2600, .9, .5))), .2, .7)), .5, .18, 3800)


def skipped():
    """The middle doesn't happen."""
    start = level(tone(glide(294, 330, .3), .3)) * env(.3, .02, .01)
    end = level(tone(glide(587, 622, .6), .6)) * env(.6, .004, .4)
    return room(mixed(1.3, (cut_dead(start, .24, .004), 0, .6), (cut_dead(level(sweep(noise(.3), lambda p: 700 + 900 * p, .5)), .24, .004), 0, .5), (level(tick(1300)), .25, 1), (end, .26, .6), (chime(1175, .6, .7), .26, .4)), .5, .16, 5200)


def other_target():
    return room(mixed(1.4, (through_cloth(.5, 2), 0, .7), (tightens(262, .5, 1.5), .3, .5), (level(clank(1400)), .8, .3), (thump(96, .2, .5, .04), .8, .7), (level(whoosh(.3, 2600, 700, .3, .4)), .45, .5)), .5, .18, 4600)


def idea_lent():
    """An idea is pulled out of a thing and tied to somebody."""
    return room(mixed(1.8, (level(reverse(chime(740, .5, .7))), 0, .5), (through_cloth(.7, 2), .35, .7), (steps(.4, (0, .12), lambda: tightens(330, .1, 1.3)), 1.0, .5), (chime(740, .7, .6), 1.15, .5)), .9, .26, 4600)


def idea_goes():
    return room(mixed(.8, (level(lowpass(noise(.05), 1800) * decay(n_of(.05), .01)), 0, .7), (level(tone(glide(740, 494, .4), .4)) * decay(n_of(.4), .14), 0, .4), (level(rustle(.4, 3)), .05, .2)), .6, .2, 4200)


def authority_tied():
    return room(mixed(2.4, (through_cloth(1.1, 3), 0, .7), (level(choir([220, 233.1, 329.6], 1.2, 'ah', 3, .3, .2)), .1, .5), (level(clank(180)), 1.15, .4), (slammed(60, .8, .7), 1.15, .9), (level(crackle(.5, 9, 400, 2200)), 1.2, .4)), 1.0, .28, 3000)


def no_distance():
    """The blow has already arrived. One hears its end before its beginning."""
    return room(np.tanh(mixed(1.5, (level(reverse(body(.16, 300, 3600))), 0, .7), (body(.14, 200, 4200), .16, 1.2), (thump(50, .8, .5, .12), .16, 1.4), (level(highpass(noise(.02), 1200) * decay(n_of(.02), .004)), .16, 1), (tightens(98, .16, 2.4), 0, .5), (level(whoosh(.2, 3600, 500, .2, .4)), .2, .3)) * 1.4), .5, .14, 3600)


# ------------------------------------------------------------------ key 3: the Star

def star_taken():
    """The idea of a star is taken out of a real one, and tied to you."""
    return room(mixed(3.0, (glass_note(1175, 2.0), 0, .4), (level(sweep(noise(1.8), lambda p: 7000 * .05 ** p, .7)) * np.linspace(.05, 1, n_of(1.8)) ** 1.4, 0, .8), (through_cloth(1.0, 3), .9, .5), (thump(40, 1.0, .5, .25), 1.85, 1.3), (level(choir([98, 147, 196], 1.0, 'ah', 3, .05, .7)), 1.85, .7)), 1.8, .32, 3800)


def star_burns():
    """Three seconds of it."""
    s = 3.1
    n = n_of(s)
    t = np.linspace(0, 1, n)
    roar = level(bandpass(noise(s), 50, 700)) * (.75 + .25 * level(lowpass(noise(s), 14))) + level(sweep(noise(s), lambda p: 1100 + 1600 * p, .7)) * .4
    rise = sum(np.sin(np.cumsum(2 * np.pi * f * (1 + .5 * t ** 2) / SR)) for f in (73.4, 110, 146.8, 220.5))
    return room(np.tanh(mixed(3.5, (level(roar) * swell(np.ones(n), .12, .04), 0, 1), (level(rise) * swell(np.ones(n), .3, .03), 0, .6), (level(crackle(s, 70, 500, 4200)), 0, .4), (sub(s, 33, .5, .2), 0, .3)) * .9), 1.0, .18, 3800)


def star_goes_out():
    """For a moment there is no sound at all."""
    fall = level(tone(glide(420, 46, .5, .7), .5)) * np.linspace(1, .2, n_of(.5))
    return room(np.tanh(mixed(5.0, (fall, 0, .5), (level(reverse(sweep(noise(.5), lambda p: 5200 * .1 ** p, .8))), 0, .6), (level(highpass(noise(.05), 500) * decay(n_of(.05), .014)), .78, 1), (thump(28, 2.4, .5, .8), .78, 2), (body(1.0, 70, 1500), .78, 1.3), (level(lowpass(noise(2.6), 260) * decay(n_of(2.6), .8)), .8, 1), (level(glass_shards(1.6, 26, .1, .3)), .85, .25), (bell(49, 2.6, 1.4), .8, .7)) * 1.5), 2.6, .3, 2600)


def star_breaks():
    """One blow, and it breaks in your own hands."""
    return room(np.tanh(mixed(3.0, (level(glass_shards(1.5, 44, 0, .2)), 0, .8), (level(bang(.9)), 0, .8), (thump(44, .9, .5, .2), 0, 1.3), (level(tone(glide(1500, 130, 1.1, .6), 1.1)) * decay(n_of(1.1), .4), .02, .4), (breath(.8), .7, .5)) * 1.3), 1.5, .28, 5200)


# ------------------------------------------------------------------ key 4: Shapeshifting

def face_learnt():
    return room(mixed(1.2, (level(scribble(.5, 4, .4)), 0, .4), (kneaded(.8, 2), .1, .6), (glass_note(659.3, .6), .5, .3)), .5, .18, 3800)


def face_changes():
    """Wax that runs, bones that move over, and somebody else is standing there."""
    return room(mixed(1.8, (kneaded(1.4, 3), 0, .9), (steps(1.0, (.2, .4, .55, .8), lambda: bone_ring(rnd().uniform(380, 700), .12), (.5, .4, .5, .6)), .1, .35), (level(squelch(.7, 600, 1300, 14)), .4, .4), (breath(.5, True, .5), 1.15, .4)), .45, .14, 3200)


def face_falls():
    """A mask falls on the floor, and spins."""
    return room(mixed(1.5, (level(squelch(.3, 1200, 500, 22)), 0, .5), (level(wood(420, .2)), .3, .8), (steps(1.0, np.cumsum(np.linspace(.16, .03, 11)), lambda: wood(520, .07), np.linspace(.7, .15, 11)), .4, .5)), .5, .16, 4600)


def no_face():
    """Skin grows over it: every opening of the voice shuts."""
    v = level(sung_path([(0, 196), (.5, 208), (1, 185)], 1.0, 'ah', 4, .01))
    n = len(v)
    shut = v * np.linspace(1, 0, n) ** .5 + lowpass(v, 260) * np.linspace(0, 1, n) * 1.6
    return room(mixed(1.5, (level(shut) * env(1.0, .05, .3), 0, .5), (kneaded(1.0, 2, 1.2), 0, .7), (went_under(level(lowpass(noise(.3), 600) * decay(n_of(.3), .08)), 500), .95, .6)), .5, .18, 2400)


def limb_grows():
    return room(mixed(1.2, (level(squelch(.7, 500, 1500, 19)), 0, .8), (steps(.6, (0, .13, .27, .4), lambda: bone_ring(rnd().uniform(300, 480), .2), (.5, .6, .7, .9)), .1, .5), (kneaded(.6, 1), .4, .5)), .4, .14, 3200)


def wiped(v):
    """A flat hand cleans a blackboard, and a face is gone."""
    n = n_of(.42)
    squeak = tone(glide(1500 + 160 * v, 2100 + 200 * v, .42, 1.3), .42) * np.sin(np.linspace(0, np.pi, n)) ** 3
    return room(mixed(1.0, (level(bandpass(noise(.42), 500, 3400)) * np.sin(np.linspace(0, np.pi, n)) ** .9, 0, .9), (squeak, 0, .16), (level(squelch(.35, 900, 300, 17)), .24, .7), (thump(88, .25, .5, .05), .28, .6)), .4, .14, 4200)


def wiped_away():
    """Itself: for a moment they don't know who they are."""
    out = silence(1.6)
    for i, f in enumerate((587.3, 523.3, 466.2, 392)):
        place(out, cut_dead(chime(f, .5, .6), .16 - .02 * i) * (.8 - .16 * i), i * .22)
    return room(mixed(2.2, (wiped(0), 0, .9), (out, .3, .5), (went_under(waves(1.4, 100, 600, 2), 500), .5, .4), (held_breath(.8), .8, .4)), 1.2, .32, 3000)


def face_given():
    return room(mixed(1.3, (level(lowpass(noise(.1), 1700) * decay(n_of(.1), .025)), 0, .7), (kneaded(.8, 2), .05, .9), (level(squelch(.2, 800, 1400, 20)), .7, .5), (chime(880, .5, .4), .85, .3)), .4, .14, 3400)


def mask_put_on():
    return mixed(.5, (level(wood(460, .12)), 0, .8), (level(lowpass(noise(.12), 1300) * decay(n_of(.12), .03)), .02, .6))


def shrinks():
    """As small as a bookmark: everything about you gets higher, and then somebody turns the page."""
    return room(mixed(1.2, (level(tone(glide(180, 1500, .5, 1.4), .5)) * np.linspace(1, .1, n_of(.5)), 0, .4), (level(squelch(.5, 500, 2600, 26)), 0, .7), (level(leaf_turns(.4)), .5, .7)), .3, .1, 5600)


def grows_back():
    return room(mixed(1.1, (level(leaf_turns(.2)), 0, .4), (level(tone(glide(1500, 180, .4, .7), .4)) * np.linspace(.1, 1, n_of(.4)), .1, .4), (level(squelch(.4, 2600, 400, 22)), .1, .7), (thump(76, .3, .5, .06), .46, .8)), .35, .12, 4200)


def book_shuts():
    """With somebody between the pages."""
    return room(mixed(1.2, (level(leaf_turns(.35)), 0, .5), (level(lowpass(noise(.12), 1300) * decay(n_of(.12), .028)), .34, 1.1), (thump(76, .4, .5, .07), .34, 1), (level(cut_dead(sung_path([(0, 660), (1, 880)], .34, 'ah', 9, .03), .33)), 0, .3)), .6, .2, 3800)


def all_spirit():
    """No border any more between body and spirit."""
    return room(mixed(1.5, (level(sweep(noise(.9), lambda p: 400 + 2900 * p, .5)) * env(.9, .2, .4), 0, .5), (level(choir([329.6, 493.9], 1.0, 'oo', 3, .2, .5)), .1, .6), (glass_note(988, 1.0), .2, .3)), 1.4, .42, 4600)


def all_body():
    return room(mixed(.9, (level(sweep(noise(.3), lambda p: 3000 * .2 ** p, .6)) * np.linspace(.2, 1, n_of(.3)), 0, .6), (thump(70, .4, .5, .07), .28, 1), (level(lowpass(noise(.1), 1500) * decay(n_of(.1), .02)), .28, .7)), .4, .14, 3400)


def place_kneaded():
    """The land itself is kneaded into something else."""
    return room(np.tanh(mixed(3.2, (kneaded(2.2, 3, 2.4), 0, 1), (level(creak(1.8, 14, 40)), .2, .4), (level(lowpass(noise(2.2), 240)) * env(2.2, .6, .5), 0, .7), (thump(38, 1.2, .5, .3), 2.1, 1.3), (steps(1.6, np.cumsum(rnd().uniform(.06, .22, 9)), lambda: level(lowpass(noise(.2), 900) * decay(n_of(.2), .05))), .4, .4)) * 1.2), 1.6, .3, 2400)


def place_sea():
    return room(mixed(3.0, (waves(2.8, 90, 1100, 3), 0, 1), (plunge(1.2, 1.2), .1, .6), (sub(2.0, 38), 0, .5)), 1.4, .3, 2600)


def place_sky():
    return room(mixed(3.0, (level(gust(2.6, 260, 2400)), 0, 1), (level(tone(glide(700, 180, 2.0), 2.0)) * env(2.0, .4, .9), .2, .2)), 1.6, .32, 4200)


def place_heat():
    """Noon: cicadas, and nothing that moves."""
    n = n_of(2.6)
    saw = level(bandpass(noise(2.6), 4200, 7600)) * (.4 + .6 * (np.sin(np.arange(n) * 2 * np.pi * 24 / SR) > -.2)) * (.6 + .4 * np.sin(np.linspace(0, 9, n)))
    return room(mixed(2.9, (saw * env(2.6, .5, .8), 0, .5), (level(bandpass(noise(2.6), 120, 700)) * env(2.6, .5, .8), 0, .5), (level(tone(1240, 2.4) + tone(1247, 2.4)) * env(2.4, .8, .9), .1, .16)), .7, .16, 7600)


def place_stage():
    """The curtain goes up, three knocks, and a light."""
    return room(mixed(3.0, (steps(1.2, (0, .4, .8), lambda: mixed(.3, (level(wood(130, .28)), 0, 1), (thump(74, .2, .5, .05), 0, .6)), (.8, .9, 1)), 0, .8), (level(reverse(velvet(1.3, 1.0))), 1.0, .8), (level(clank(340)), 1.4, .15), (applause(1.0, 60), 1.8, .35)), 1.2, .28, 4200)


def place_library():
    """Ssh."""
    n = n_of(.8)
    hush = level(sweep(noise(.8), lambda p: 3000 - 500 * p, .7)) * np.sin(np.linspace(0, np.pi, n)) ** .6
    return room(mixed(2.2, (hush, 0, .8), (level(leaf_turns(.5)), .9, .4), (level(wood(150, .2)), 1.5, .3)), 1.4, .34, 5200)


def shelf_falls():
    return room(np.tanh(mixed(1.8, (level(creak(.4, 26, 60)), 0, .5), (slammed(74, 1.2, .8), .36, .9), (body(.2, 240, 2400), .36, .8), (steps(.8, np.cumsum(rnd().uniform(.02, .1, 12)), lambda: level(lowpass(noise(.09), 1500) * decay(n_of(.09), .02)), np.linspace(1, .3, 12)), .38, .8), (level(rustle(.8, 12)), .5, .3)) * 1.2), .8, .22, 3400)


def place_city():
    """Five thousand windows are opened, and everybody looks."""
    sash = lambda: mixed(.14, (level(wood(rnd().uniform(240, 460), .12)), 0, 1), (hinge(.1, 60, 120)[:n_of(.13)], 0, .2))
    return room(mixed(3.0, (steps(1.7, np.sort(rnd().uniform(0, 1.5, 30) ** .8), sash, rnd().uniform(.2, 1, 30)), 0, .8), (level(whispers(1.4, 34)), 1.2, .4), (held_breath(.9), 1.7, .5)), 1.5, .34, 3800)


# ------------------------------------------------------------------ key 5: Puppetry

def threads_reached():
    """You pull their threads into your hand, one after another."""
    return room(mixed(1.8, (tightens(110, 1.5, 1.5), 0, .6), (steps(1.3, (0, .3, .58, .84, 1.08), lambda: tightens(rnd().uniform(220, 330), .14, 1.3), np.linspace(.4, .9, 5)), .05, .5), (level(rustle(1.0, 5)), .1, .1)), .5, .18, 4200)


def thread_caught(v):
    return mixed(.45, (tightens(196 * (1, 1.12, 1.26, 1.5)[v], .2, 1.35), 0, .6), (level(harp(392 * (1, 1.12, 1.26, 1.5)[v], .3)), .16, .6), (knock_of_wood(v), .16, .25))


def threads_torn():
    return room(mixed(1.2, *((string_snaps(f, .06), at, g) for f, at, g in ((330, 0, .6), (262, .09, .7), (392, .15, .5), (294, .24, .8))), (level(rustle(.4, 4)), .3, .15)), .4, .14, 6000)


def puppet_rises():
    """It gets up like something that is pulled up."""
    return room(mixed(2.0, (tightens(98, .9, 1.7), 0, .6), (steps(1.2, (0, .2, .34, .56, .7, .95), lambda: knock_of_wood(rnd().uniform(0, 2)), (.5, .6, .5, .8, .7, 1)), .15, .8), (level(creak(.7, 30, 70)), .3, .3), (level(rustle(.8, 6)), .4, .2)), .6, .2, 4200)


def puppet_falls():
    return room(mixed(1.4, (string_snaps(247, .05), 0, .6), (steps(.9, (0, .07, .13, .22, .27, .4, .47), lambda: knock_of_wood(rnd().uniform(0, 2)), (1, .8, .9, .6, .7, .4, .3)), .1, .9), (thump(80, .3, .5, .05), .12, .6)), .5, .18, 4200)


def thread_pulled(v):
    """And their own arm strikes them."""
    return room(mixed(.9, (tightens(165 + 20 * v, .22, 1.8), 0, .7), (level(whoosh(.16, 300, 2400, .8, .5)), .1, .5), (body(.08, 220, 2800), .22, 1), (thump(84 - 6 * v, .3, .5, .05), .22, 1), (level(harp(165 + 20 * v, .4)), .22, .3)), .35, .12, 3800)


def knot():
    return room(mixed(.9, (through_cloth(.4, 1), 0, .7), (tightens(196, .25, 1.5), .3, .6), (level(lowpass(noise(.07), 1000) * decay(n_of(.07), .015)), .54, .8), (level(harp(294, .4)), .54, .4)), .35, .12, 4200)


def thrown():
    return room(mixed(.9, (tightens(131, .2, 1.8), 0, .5), (level(whoosh(.55, 200, 2200, .4, .6)), .12, 1), (level(harp(131, .5)), .18, .4)), .4, .14, 3400)


def cut_off():
    """An ordinary creature falls over dead."""
    return cut_dead(room(mixed(1.2, (level(sweep(noise(.14), lambda p: 6400 - 3000 * p, .3)) * decay(n_of(.14), .04), 0, .9), (level(clank(1900)), .02, .2), (string_snaps(220, .03), .02, .8), (steps(.4, (0, .1, .16), lambda: knock_of_wood(0), (1, .7, .5)), .36, .7)), .3, .12, 5600), 1.05, .1)


def order(v):
    """Two sticks knock against each other, and they all turn their heads."""
    return room(mixed(.8, (steps(.4, ((0, .11), (0, .2), (0, .08, .24))[v], lambda: knock_of_wood(v), (.8, 1, .9)), 0, .9), (tightens(196, .3, 1.2), .15, .3)), .4, .16, 4600)


def into_its_eyes():
    return room(mixed(1.4, (level(lowpass(noise(.06), 1500) * decay(n_of(.06), .014)), 0, .6), (went_under(level(sweep(noise(.8), lambda p: 500 + 1500 * p, .7)) * env(.8, .1, .3), 1100), .05, .8), (tightens(147, .5, 1.5), .1, .4), (heartbeat(.6, 60), .6, .5), (breath(.5, True, .5), .75, .4)), .7, .24, 2800)


def out_of_its_eyes():
    return room(mixed(.9, (level(sweep(noise(.35), lambda p: 1900 * .3 ** p, .7)) * env(.35, .02, .15), 0, .6), (level(lowpass(noise(.06), 1500) * decay(n_of(.06), .014)), .3, .7), (level(harp(147, .4)), .28, .3)), .4, .16, 3400)


def worm_goes_in():
    """Somebody transparent crawls into somebody made of wood."""
    n = n_of(.9)
    return room(mixed(1.4, (level(squelch(.9, 800, 2100, 23)), 0, .6), (level(tone(900 + 260 * np.sin(np.arange(n) * 2 * np.pi * 9 / SR), .9)) * env(.9, .1, .3), 0, .15), (level(whispers(.9, 12)), .1, .25), (knock_of_wood(0), .95, .7), (glass_note(1047, .4), .95, .3)), .5, .2, 4200)


def worm_dies():
    return room(mixed(1.1, (level(sweep(tone(glide(2100, 700, .5), .5) + .3 * noise(.5), lambda p: 2100 - 1300 * p, .5)) * decay(n_of(.5), .2), 0, .5), (level(squelch(.3, 2400, 300, 38)), 0, .8), (level(glass_shards(.4, 6, .05, .05)), .05, .25)), .5, .2, 5200)


def places_change():
    """In the blink of an eye."""
    return room(mixed(.8, (level(reverse(lowpass(noise(.12), 2400) * decay(n_of(.12), .03))), 0, .7), (level(tone(glide(300, 900, .12), .12) + tone(glide(900, 300, .12), .12)), 0, .3), (snap_of_space(.8)[:n_of(.6)], .11, .9), (knock_of_wood(1), .14, .5), (level(harp(196, .4)), .12, .3)), .4, .16, 5200)


def bones_rise():
    return room(mixed(1.8, (steps(1.3, np.cumsum(np.linspace(.18, .05, 11)), lambda: bone_ring(rnd().uniform(420, 980), .2), np.linspace(.4, 1, 11)), 0, .8), (tightens(110, 1.2, 1.7), .1, .5), (level(lowpass(noise(.6), 900)) * decay(n_of(.6), .2), 0, .3)), .6, .2, 4600)


def wood_grabs():
    """A door that remembers it was a tree."""
    return room(mixed(1.3, (level(creak(.6, 30, 90)), 0, .9), (level(crackle(.6, 18, 400, 2600)), .05, .5), (level(wood(120, .3)), .5, 1), (thump(74, .3, .5, .06), .5, .8), (level(rustle(.8, 9)), .1, .3)), .5, .16, 3400)


def field_closes():
    return room(mixed(1.6, (level(sweep(noise(1.2), lambda p: 1600 + 1700 * p, .8)) * env(1.2, .2, .4) * (.6 + .4 * np.sin(np.linspace(0, 40, n_of(1.2)))), 0, .8), (level(rustle(1.2, 22)), .05, .5), (tightens(165, .6, 1.4), .6, .3)), .5, .16, 5200)


def concept_taken():
    """A storm hangs on threads as well, and somebody else is holding them."""
    return room(mixed(3.2, (level(gust(1.6, 160, 1500)) * np.linspace(1, .4, n_of(1.6)), 0, .7), (tightens(55, 1.5, 2.0), 0, .9), (steps(1.4, (.1, .4, .66, .88, 1.05, 1.2), lambda: tightens(rnd().uniform(98, 165), .2, 1.5), np.linspace(.4, 1, 6)), 0, .5), (steps(.4, (0, .1), lambda: mixed(.3, (level(wood(110, .28)), 0, 1), (level(wood(170, .2)), .004, .5))), 1.55, .9), (thump(42, 1.0, .5, .25), 1.6, 1.2), (level(whoosh(.9, 1500, 160, .2, .9)), 1.6, .8)), 1.5, .3, 2800)


def one_word():
    """'Kneel', 'stop', 'come': one word, and it obeys."""
    v = level(sung_path([(0, 131), (.2, 139), (1, 98)], .5, 'oh', 3, .006)) * env(.5, .02, .2)
    return room(mixed(1.5, (np.tanh(v * 1.6), 0, .9), (level(whisper(.5, 2, 800, 3000, 8)), 0, .4), (tightens(98, .4, 1.6), .3, .6), (knock_of_wood(0), .72, .8), (sub(.9, 45, .05, .6), 0, .6)), 1.1, .32, 2600)


# ------------------------------------------------------------------ key 6: Mysteries and Miracles

def something_wrong():
    """It is nothing you could point at."""
    n = n_of(3.0)
    t = np.linspace(0, 1, n)
    ill = level(sum(np.sin(np.cumsum(2 * np.pi * f * (1 + .012 * np.sin(2 * np.pi * r * t * 3)) / SR)) for f, r in ((196, 1), (207, 1.7), (311, .8)))) * np.sin(np.pi * t) ** .7
    return room(mixed(3.6, (ill, 0, .35), (steps(2.8, (.2, .8, 1.4, 2.35), lambda: level(lowpass(noise(.12), 520) * decay(n_of(.12), .03)), (.7, .7, .7, 1)), 0, .8), (level(creak(1.0, 11, 22)), 1.2, .5), (level(crackle(.4, 7, 2000, 6000)), .5, .25), (level(crackle(.3, 5, 2000, 6000)), 1.9, .25)), 1.6, .36, 2200)


def lamp_flickers():
    n = n_of(.8)
    return mixed(.9, (level(tone(118, .8) + .6 * tone(236, .8) + .3 * tone(472, .8)) * (lowpass(noise(.8), 14) > 0) * env(.8, .02, .2), 0, .4), (level(crackle(.8, 12, 2200, 7000)), 0, .5), (glass_note(2093, .3), .3, .1))[:n + 3000]


def wrong_step(v):
    """Steps that come a little too late."""
    return room(mixed(.7, (level(lowpass(noise(.12), 480 + 80 * v) * decay(n_of(.12), .03)), .12, 1), (level(creak(.2, 18, 26)), .2, .2)), .9, .3, 1700)


def door_by_itself():
    return room(mixed(1.8, (level(creak(1.2, 12, 34)), 0, .9), (level(wood(150, .2)), 1.25, .35)), 1.0, .28, 2600)


def worms():
    """You open your sleeve, and there they are."""
    slither = lambda: level(squelch(rnd().uniform(.1, .25), rnd().uniform(900, 2200), rnd().uniform(500, 1100), rnd().uniform(18, 40)))
    return room(mixed(2.0, (steps(1.4, np.sort(rnd().uniform(0, 1.2, 22)), slither, rnd().uniform(.3, 1, 22)), 0, .8), (level(whispers(1.5, 40)), 0, .5), (level(sweep(noise(1.2), lambda p: 500 + 900 * p, .8)) * env(1.2, .1, .5), 0, .5), (glass_note(622, 1.2), .1, .2)), .8, .26, 3800)


def worm_bites(v):
    return mixed(.4, (level(squelch(.18, 2200 - 200 * v, 700, 44)), 0, .8), (level(tick(1500 + 200 * v)), .02, .5), (body(.04, 600, 3600), .02, .4))


def tentacles():
    return room(mixed(1.6, (level(sweep(noise(.8), lambda p: 240 + 900 * p, .8)) * env(.8, .15, .2), 0, .8), (level(squelch(1.0, 420, 1100, 11)), .05, .8), (level(whoosh(.3, 300, 1800, .8, .5)), .5, .5), (level(squelch(.3, 1400, 260, 24)), .78, .8), (thump(58, .5, .5, .09), .78, .9)), .8, .24, 2600)


def you_stand_up():
    """Wherever one of them is, you stand up."""
    return room(mixed(1.5, (level(squelch(.8, 500, 1900, 25)), 0, .8), (level(whispers(.9, 26)), 0, .4), (kneaded(.6, 1), .35, .5), (snap_of_space(.6)[:n_of(.5)], .85, .5), (breath(.5, True, .4), .8, .4)), .7, .24, 3600)


def unseen():
    """Somebody's attention slides off you."""
    return cut_dead(room(mixed(1.6, (level(sweep(noise(.9), lambda p: 2600 * .14 ** p, .6)) * env(.9, .1, .5), 0, .7), (velvet(.8, 1.0), .2, .5), (hummed([(0, 262), (1, 196)], .8, 700), .1, .3)), .6, .24, 2200), 1.25, .25)


def seen_again():
    return room(mixed(.8, (level(whoosh(.3, 300, 2300, .7, .6)), 0, .7), (thump(80, .3, .5, .05), .22, .7), (held_breath(.4), .25, .4)), .4, .16, 3600)


def wish_seen():
    return room(mixed(1.3, (chime(1175, .9, .5), 0, .5), (chime(1760, .7, .4), .12, .3), (level(whisper(.7, 5, 1200, 3800, 12)), .1, .25)), 1.4, .4, 7000)


def wish_granted():
    return room(mixed(2.2, (chime(1175, 1.6, .8), 0, .7), (chime(1480, 1.4, .7), .1, .5), (chime(1760, 1.3, .7), .2, .5), (chime(2349, 1.2, .6), .32, .5), (level(shimmer(1.2)), .2, .2), (level(choir([293.7, 370, 440], 1.3, 'ah', 2, .2, .8)), .2, .3)), 1.8, .38, 8000)


def wish_made():
    """'I wish that ...'"""
    return room(mixed(3.0, (level(whisper(.9, 7, 900, 3000, 91)), 0, .5), (level(reverse(chime(1175, .7, .8))), .3, .5), (glass_note(1174.7, 1.8), 1.0, .8), (level(choir([146.8, 293.7, 370, 587.3], 1.6, 'ah', 3, .15, 1.0)), 1.0, .6), (bell(293.7, 1.6, 1.1), 1.0, .4)), 2.4, .42, 7000)


def wish_twists():
    """The clear note isn't clear any more."""
    n = n_of(1.8)
    bent = level(tone(1174.7 * (1 - .09 * np.linspace(0, 1, n) ** 1.5 * (1 + .3 * np.sin(np.linspace(0, 50, n)))), 1.8)) * decay(n, .8)
    return room(mixed(2.4, (bent, 0, .6), (chime(1174.7, .8, .7), 0, .4), (laughs(196, 4, .8, 'oh', .7), .7, .35), (level(creak(.8, 20, 50)), .3, .3)), 1.5, .34, 4600)


def well_again():
    return room(mixed(1.8, (breath(.7, True, .2), 0, .4), (chime(880, 1.3, .6), .3, .5), (level(choir([440, 554.4, 659.3], 1.0, 'ah', 2, .2, .6)), .25, .5), (level(shimmer(.9)), .3, .3)), 1.4, .34, 7000)


def unsaid():
    """It had never been said: the last seconds run back into somebody's mouth."""
    words = level(whisper(1.0, 9, 700, 3200, 55)) + .6 * level(sung_path([(0, 175), (.4, 233), (1, 147)], 1.0, 'ah', 6, .02))
    return room(mixed(1.8, (level(reverse(words)), 0, .8), (level(tick(1100)), 1.02, .8), (chime(1175, .6, .5), 1.05, .4)), .8, .26, 4600)


def mended():
    """Everything that was broken comes back together."""
    pieces = steps(1.8, np.sort(rnd().uniform(0, 1.6, 24)), lambda: reverse(level(wood(rnd().uniform(180, 520), .12))), rnd().uniform(.3, 1, 24))
    return room(mixed(2.6, (pieces, 0, .8), (level(reverse(glass_shards(1.4, 22, .05, .2))), .1, .3), (level(wood(150, .3)), 1.75, .9), (chime(1175, .8, .6), 1.78, .4)), .9, .24, 4600)


def friends_come():
    return room(mixed(1.7, (level(whoosh(.5, 300, 2600, .7, .6)), 0, .6), (steps(.5, (0, .09, .2), lambda: snap_of_space(.7), (.7, .8, 1)), .4, .5), (level(harp(294, .9)), .5, .4), (level(harp(440, .9)), .6, .4), (level(harp(587.3, .9)), .7, .4)), 1.0, .28, 5200)


def smaller():
    return room(mixed(1.6, (growl(60, .5, 1.2), 0, .5), (level(tone(glide(110, 980, .9, 1.4), .9)) * np.linspace(1, .3, n_of(.9)), .1, .5), (level(sung_path([(0, 392), (1, 784)], .4, 'ah', 14, .05)), .9, .4)), .6, .2, 4200)


def no_gods():
    """Something very large goes out, everywhere at once."""
    return room(mixed(3.6, (level(choir([98, 147, 196, 247], 1.6, 'ah', 4, .1, .2)) * np.linspace(1, .5, n_of(1.6)), 0, .8), (level(sweep(noise(1.6), lambda p: 2600 * .06 ** p, .8)) * np.linspace(.3, 1, n_of(1.6)), 0, .5), (slammed(40, 1.4, 1.2), 1.6, 1), (glass_note(1174.7, 1.4), 1.8, .3)), 2.0, .34, 2800)


def more():
    return room(mixed(2.4, (heartbeat(.8, 50), 0, .8), (level(choir([147, 220, 294, 440], 1.8, 'ah', 3, .7, .6)) * np.linspace(.3, 1, n_of(1.8)), .2, .7), (chime(1175, 1.2, .8), 1.0, .5), (sub(1.8, 44, .6, .6), .2, .7)), 1.6, .34, 4600)


def city_rises():
    """Streets, houses, lamps, a well and a clock tower."""
    hammer = lambda: mixed(.14, (level(wood(rnd().uniform(170, 460), .12)), 0, 1), (level(clank(rnd().uniform(900, 1700)))[:n_of(.1)], 0, .2))
    return room(mixed(4.4, (steps(2.6, np.sort(rnd().uniform(0, 2.4, 44)), hammer, rnd().uniform(.2, 1, 44)), 0, .7), (level(lowpass(noise(2.6), 260)) * env(2.6, .4, .5), 0, .6), (glass_note(1174.7, 2.0), .2, .25), (bell(392, 1.6, 1.1), 2.6, .6), (bell(294, 1.5, 1.1), 3.1, .6)), 1.8, .32, 4200)


def miracle():
    """For one moment everything is white, and there is one clear note."""
    return room(mixed(2.4, (glass_note(1174.7, 2.0), 0, .8), (chime(1174.7, 1.6, .7), 0, .8), (level(sweep(noise(.6), lambda p: 1500 + 6500 * p, .7)) * env(.6, .03, .4), 0, .5), (held_breath(.8), .2, .3)), 2.0, .38, 8500)


def train():
    n = n_of(.95)
    whistle = level(sum(tone(f * (1 + .01 * np.sin(np.linspace(0, 40, n))), .95) for f in (523, 659, 784)) + .5 * bandpass(noise(.95), 500, 2600) * 6) * env(.95, .05, .25)
    chug = lambda: level(bandpass(noise(.14), 160, 1800) * decay(n_of(.14), .04))
    return room(np.tanh(mixed(3.4, (whistle, 0, .7), (steps(2.6, np.arange(0, 2.5, .15), chug, .5 + .5 * np.sin(np.pi * np.arange(17) / 16) + .1), .2, .9), (level(lowpass(noise(2.6), 200)) * env(2.6, .5, .9), .2, .9), (level(clank(340)), .9, .3), (level(clank(300)), 1.2, .3)) * 1.3), 1.3, .24, 3600)


def anchor():
    return room(np.tanh(mixed(2.4, (steps(.6, np.arange(0, .56, .05), lambda: clank(rnd().uniform(600, 900)), np.linspace(.3, .8, 12)), 0, .4), (level(clank(150)), .55, .8), (bell(82.4, 1.6, 1.5, (1, 2.4, 3.7, 5.2), 1.0), .55, .8), (thump(40, .9, .5, .2), .55, 1.6), (body(.25, 160, 2000), .55, 1)) * 1.3), 1.2, .26, 3400)


def wave():
    n = n_of(2.6)
    p = np.linspace(0, 1, n)
    return room(np.tanh(mixed(3.6, (level(lowpass(noise(2.6), 380)) * np.sin(np.pi * p ** 1.3) ** .8, 0, 1), (level(sweep(noise(2.6), lambda q: 300 + 2300 * np.sin(np.pi * q), .9)) * np.sin(np.pi * p ** 1.5), 0, .9), (plunge(1.8, 1.6), 1.2, .9), (level(bubbles(1.6, 40, 160, 700, .08)), 1.6, .3)) * 1.2), 1.4, .28, 3000)


def whale():
    """It has time to say one thing on the way down."""
    song = level(sung_path([(0, 220), (.2, 311), (.5, 147), (.75, 196), (1, 110)], 1.3, 'oo', 3, .02))
    return room(np.tanh(mixed(4.2, (song, 0, .5), (level(whoosh(1.2, 900, 100, .9, .9)), .1, .7), (thump(27, 2.0, .5, .7), 1.3, 2), (body(.7, 80, 1300), 1.3, 1.2), (level(squelch(.7, 900, 90, 11)), 1.32, .8), (level(lowpass(noise(1.4), 300) * decay(n_of(1.4), .4)), 1.32, .8)) * 1.3), 2.0, .32, 2200)


def clear_lightning(v):
    return room(np.tanh(mixed(2.4, (level(highpass(noise(.05), 1200) * decay(n_of(.05), .01)), 0, 1.2), (level(crackle(.3, 30, 1200, 8000)), 0, .7), (level(bang(.9)), .03, .9), (level(lowpass(noise(1.6), 380 + 60 * v) * decay(n_of(1.6), .4)), .05, .8), (chime(1174.7, .9, .6), .02, .3)) * 1.3), 1.4, .26, 5200)


def church_bell():
    """The bell of a church tower, from very close, and then from inside."""
    return room(np.tanh(mixed(4.2, (level(whoosh(.35, 1500, 200, .9, .6)), 0, .5), (level(clank(130)), .33, .6), (bell(110, 3.6, 1.5), .33, 1.2), (bell(110 * 1.007, 3.6, 1.3), .33, .8), (thump(46, .8, .5, .15), .33, 1.3)) * 1.2), 2.2, .32, 3600)


def piano():
    """A grand piano, and all of its strings at once."""
    out = silence(3.0)
    for i in range(26):
        place(out, harp(55 * 2 ** (rnd().uniform(0, 5)), 2.2) * rnd().uniform(.3, 1), .3 + abs(rnd().normal(0, .03)))
    return room(np.tanh(mixed(3.6, (level(whoosh(.32, 1600, 240, .9, .6)), 0, .5), (level(out), 0, 1.1), (slammed(60, 1.2, 1.1), .3, .9), (steps(1.0, np.cumsum(rnd().uniform(.04, .16, 9)), lambda: wood(rnd().uniform(240, 700), .12), np.linspace(1, .3, 9)), .35, .4)) * 1.2), 1.6, .28, 4600)


def weapon_bursts():
    return room(mixed(1.4, (level(clank(880)), 0, .6), (level(glass_shards(.8, 16, 0, .08)), 0, .5), (level(bang(.5)), 0, .7), (steps(.8, (.2, .32, .5, .56), lambda: clank(rnd().uniform(1200, 2400)), (.6, .5, .3, .2)), 0, .4)), .6, .2, 6500)


def curtain():
    """A thin shadow falls around you, and whatever is outside is gone."""
    return room(mixed(3.0, (velvet(1.7, 1.2), 0, 1.1), (sub(1.8, 36, .4, .7), .2, .3), (went_under(level(gust(1.6, 160, 900)), 500), 0, .4)), .3, .08, 1500)


def curtain_stops():
    return cut_dead(mixed(.7, (level(lowpass(noise(.25), 700) * decay(n_of(.25), .06)), 0, 1), (thump(70, .3, .5, .06), 0, .8)), .5, .1)


def curtain_opens():
    return room(mixed(1.8, (level(reverse(velvet(1.2, 1.1))), 0, .9), (steps(.6, np.arange(0, .5, .05), lambda: tick(1900), np.linspace(1, .3, 10)), .2, .25), (level(gust(1.0, 300, 2000)), .7, .4)), .9, .24, 3600)


# ------------------------------------------------------------------ key 6: the kingdom

def kingdom():
    """The Curtain opens into a palace in the fog with nothing in it but rooms and doors."""
    doors = steps(2.0, (0, .34, .62, .85, 1.04, 1.2, 1.33, 1.44), lambda: mixed(.5, (hinge(.2, 24, 60), 0, .3), (slammed(rnd().uniform(60, 90), .4, .6)[:n_of(.4)], .06, 1)), np.linspace(1, .35, 8))
    return room(mixed(5.0, (velvet(1.4, 1.6), 0, .8), (level(choir([73.4, 110, 146.8, 155.6], 3.6, 'oo', 4, 1.0, 1.4)), .3, .8), (doors, 1.3, .7), (far_bell(73.4, 2.6, 600), 1.2, .6)), 3.0, .44, 2200)


def kingdom_ends():
    return room(mixed(3.0, (steps(1.2, (0, .1, .19, .27, .34, .4), lambda: slammed(rnd().uniform(60, 90), .4, .6)[:n_of(.4)], np.linspace(.4, 1, 6)), 0, .8), (level(reverse(velvet(1.3, 1.4))), .5, .8), (level(gust(1.4, 200, 1500)), 1.0, .5)), 1.8, .34, 3000)


def doors_change():
    """All of them at once, and nobody can say which one it was."""
    return room(mixed(1.8, (steps(1.0, np.sort(rnd().uniform(0, .7, 9)), lambda: mixed(.24, (level(wood(rnd().uniform(110, 230), .2)), 0, 1), (hinge(.1, 40, 90), 0, .25)), rnd().uniform(.5, 1, 9)), 0, .8), (level(whoosh(.9, 200, 1300, .6, .8)), 0, .6), (sub(1.0, 45), 0, .4)), 1.4, .34, 2600)


def door_opens():
    return room(mixed(1.5, (level(clank(900))[:n_of(.2)], 0, .25), (hinge(.9, 14, 40), .08, .8), (level(whoosh(.8, 160, 900, .6, .7)), .2, .4)), 1.8, .38, 2400)


def door_wet():
    return room(mixed(1.8, (hinge(.4, 20, 50), 0, .4), (plunge(1.5, 1.4), .3, 1), (waves(1.4, 120, 1300, 2), .3, .7)), 1.2, .28, 2800)


def door_low():
    """The same room, again."""
    knock = lambda: mixed(.5, (hinge(.2, 24, 50), 0, .4), (level(wood(140, .25)), .2, 1))
    return room(steps(1.9, (0, .55, 1.1), knock, (1, .7, .45)), 1.6, .38, 2200)


def door_warm():
    return room(mixed(1.8, (hinge(.4, 20, 50), 0, .4), (level(sweep(noise(.6), lambda p: 260 + 2200 * p ** .6, .9)) * env(.6, .04, .25), .3, 1), (flames(1.4, .9) * env(1.4, .05, .5), .32, .8), (thump(56, .6, .5, .12), .32, .8)), .9, .24, 3800)


def door_glass():
    """A likeness steps out of it, and strikes first."""
    return room(mixed(1.5, (glass_note(1480, .6), 0, .4), (level(glass_shards(1.0, 24, 0, .1)), .3, .8), (level(whoosh(.2, 400, 3000, .8, .5)), .2, .6), (body(.08, 260, 3200), .36, .9), (thump(80, .3, .5, .05), .36, .9)), .8, .24, 6500)


def door_ajar():
    """It is the moment you came in, again."""
    return room(mixed(2.0, (level(reverse(mixed(1.2, (hinge(.7, 14, 40), .1, .7), (level(wood(150, .3)), .85, 1)))), 0, .8), (level(reverse(music_box(OLD_TUNE[:5], .16, 1.4))), .2, .4)), 1.4, .36, 2800)


def door_silent():
    """One doesn't hear it. One hears that one hears nothing."""
    return cut_dead(mixed(1.2, (level(lowpass(noise(1.0), 400)) * np.linspace(1, .3, n_of(1.0)), 0, .6), (level(tone(3100, 1.0)) * np.linspace(0, .5, n_of(1.0)), 0, .1), (hinge(.4, 14, 30), 0, .4)), .55, .06)


def door_painted():
    return room(mixed(1.2, (level(wood(200, .15)), 0, 1), (thump(96, .2, .5, .04), 0, .7), (laughs(262, 3, .5, 'ah', .85), .3, .5)), .6, .2, 3800)


def door_right():
    """And there you are."""
    return room(mixed(2.6, (hinge(1.0, 12, 34), 0, .6), (chime(1175, 1.2, .5), .7, .4), (steps(1.2, (0, .5, 1.0), lambda: lowpass(noise(.1), 700) * decay(n_of(.1), .025), (.6, .8, 1)), .8, .5), (level(choir([146.8, 220], 1.4, 'oo', 3, .5, .7)), .7, .5)), 2.0, .42, 2800)


def door_breaks():
    """Whoever breaks a door open gets everything behind it at once."""
    return room(np.tanh(mixed(2.6, (level(bang(.8)), 0, .9), (slammed(50, 1.3, 1.3), 0, 1), (steps(.8, np.cumsum(rnd().uniform(.02, .09, 12)), lambda: wood(rnd().uniform(180, 520), .14), np.linspace(1, .3, 12)), .02, .6), (level(whoosh(1.0, 2600, 160, .15, .9)), .1, .9), (plunge(1.0, 1.0), .15, .4), (laughs(196, 4, .8, 'oh', .8), .5, .25)) * 1.3), 1.6, .3, 3400)


# ------------------------------------------------------------------ key 7: History

def tune_backwards(notes, step=.2, seconds=1.8):
    return behind_walls(reverse(level(music_box(notes, step, seconds))), 1)


def yesterday():
    """The you of yesterday stands behind you, and breathes with you."""
    return room(mixed(2.8, (tune_backwards(OLD_TUNE[:6], .2, 1.8), 0, .7), (breath(.8, True), 1.0, .5), (breath(.8, True, .6), 1.16, .4), (thump(58, .5, .5, .1), 1.5, .9), (level(choir([164.8, 247], 1.0, 'ah', 2, .1, .7)), 1.45, .5)), 1.4, .34, 3200)


def tomorrow():
    """The same tune, and this time it runs forward, too fast."""
    return room(mixed(2.6, (behind_walls(level(music_box(OLD_TUNE, .1, 1.6)), 1), 0, .8), (level(sweep(noise(1.2), lambda p: 500 + 4200 * p, .5)) * np.linspace(.1, 1, n_of(1.2)), 0, .4), (glass_note(987.8, 1.2), 1.1, .5), (thump(58, .5, .5, .1), 1.15, .8)), 1.6, .36, 5200)


def called_up():
    """Somebody comes out of the fog."""
    return room(mixed(2.4, (tune_backwards(OLD_TUNE[:5], .17, 1.4), 0, .5), (went_under(level(gust(1.6, 160, 1100)), 800), 0, .6), (steps(1.2, (0, .4, .8), lambda: mixed(.16, (level(lowpass(noise(.14), 900) * decay(n_of(.14), .035)), 0, 1), (thump(90, .14, .5, .03), 0, .5)), (.4, .7, 1)), .75, .8), (breath(.5, True, .5), 1.5, .3)), 1.3, .34, 2600)


def called_strong():
    """Somebody comes whom the fog would rather have kept."""
    return room(np.tanh(mixed(3.6, (tune_backwards(OLD_TUNE, .16, 1.9), 0, .5), (level(choir([82.4, 123.5, 164.8, 174.6], 2.4, 'oh', 4, 1.2, .8)), .2, .9), (steps(1.6, (0, .7, 1.3), lambda: mixed(.5, (thump(44, .5, .5, .1), 0, 1), (level(lowpass(noise(.2), 700) * decay(n_of(.2), .05)), 0, .6)), (.5, .75, 1)), .9, 1.1), (far_bell(82.4, 2.0, 700), 1.6, .6)) * 1.15), 2.0, .36, 2200)


def back_into_the_fog():
    return room(mixed(1.7, (level(sweep(noise(1.1), lambda p: 1700 * .2 ** p, .8)) * env(1.1, .05, .7), 0, .7), (tune_backwards(OLD_TUNE[:3], .16, 1.0), .1, .5), (breath(.7), .1, .3)), 1.2, .34, 2600)


def fog():
    return room(mixed(3.2, (went_under(level(gust(2.8, 140, 1300)), 900), 0, 1), (level(frost(1.8)), .5, .25), (tune_backwards(OLD_TUNE, .24, 2.4), .3, .35), (sub(2.2, 41), .1, .5)), 1.6, .36, 2600)


def cold():
    return room(mixed(1.0, (level(frost(.8)), 0, .8), (breath(.6, True, .6), .1, .5)), .5, .2, 7600)


def into_the_fog():
    """A gap in history shuts behind you."""
    return room(mixed(1.8, (level(sweep(noise(.8), lambda p: 2200 * .16 ** p, .7)) * env(.8, .05, .3), 0, .8), (tune_backwards(OLD_TUNE[:4], .15, 1.1), .1, .5), (slammed(66, .7, .6), .8, .5)), 1.4, .38, 2000)


def out_of_the_fog():
    return room(mixed(1.4, (level(sweep(noise(.7), lambda p: 350 + 2100 * p, .7)) * env(.7, .3, .15), 0, .8), (level(music_box(OLD_TUNE[:2], .14, .8)), .5, .3), (breath(.5, True, .4), .55, .5)), .8, .26, 3800)


def left_in_the_fog():
    """You let go of somebody's hand in there."""
    cry = level(sung_path([(0, 392), (.3, 440), (1, 311)], .8, 'ah', 7, .03)) * np.linspace(1, .1, n_of(.8))
    return room(mixed(2.2, (went_under(cry, 900), .1, .5), (level(sweep(noise(1.2), lambda p: 1700 * .16 ** p, .8)) * env(1.2, .05, .7), 0, .8), (far_bell(110, 1.4, 700), .6, .5)), 2.0, .46, 1900)


def wounds():
    """The last ones open again, one after another, in the order they were made."""
    return room(mixed(1.7, (tune_backwards(OLD_TUNE[:3], .12, .7), 0, .35), (steps(.7, (0, .13, .24, .33), lambda: mixed(.24, (level(sweep(noise(.1), lambda p: 4600 - 2800 * p, .4)) * decay(n_of(.1), .03), 0, .8), (level(squelch(.22, 1500, 340, 32)), .01, .8), (thump(90, .2, .5, .04), 0, .8)), (.6, .7, .85, 1)), .42, 1), (breath(.5), .95, .4)), .5, .16, 3800)


def scene():
    """A whole piece of the past comes back."""
    return room(np.tanh(mixed(4.0, (level(reverse(music_box(OLD_TUNE, .2, 2.4))), 0, .5), (level(sweep(noise(2.0), lambda p: 240 + 1500 * p, .9)) * np.linspace(.1, 1, n_of(2.0)), 0, .7), (steps(1.8, np.cumsum(np.linspace(.3, .08, 9)), lambda: reverse(level(wood(rnd().uniform(110, 240), .24))), np.linspace(.4, 1, 9)), .2, .5), (thump(38, 1.2, .5, .3), 2.05, 1.4), (level(choir([110, 164.8, 220, 261.6], 1.4, 'ah', 3, .05, 1.0)), 2.0, .7)) * 1.15), 2.0, .34, 3000)


def scene_ends():
    return room(mixed(2.4, (level(sweep(noise(1.6), lambda p: 1900 * .1 ** p, .9)) * env(1.6, .05, 1.0), 0, .8), (tune_backwards(OLD_TUNE[:5], .2, 1.6), .1, .5), (level(rustle(1.0, 6)), .4, .15)), 1.8, .4, 2400)


def hall():
    """The Hall of Consuls: many old voices that agree, and one of them speaks the wrong way round."""
    old_men = level(choir([98, 103.8, 146.8], 1.8, 'oh', 4, .3, .7))
    return room(mixed(3.0, (old_men, 0, .8), (level(reverse(whisper(1.4, 11, 600, 2200, 41))), .3, .5), (steps(.8, (0, .4), lambda: wood(96, .4)), 1.7, .8)), 2.4, .46, 1900)


def battlefield():
    swords = lambda: clank(rnd().uniform(700, 1900))
    return room(mixed(2.8, (steps(2.2, np.sort(rnd().uniform(0, 2.0, 16)), swords, rnd().uniform(.2, .8, 16)), 0, .5), (went_under(level(choir([110, 116.5, 164.8, 174.6], 2.2, 'ah', 5, .4, .8)), 900), 0, .7), (steps(2.0, (0, .24, .48, .72, .96, 1.2, 1.44), lambda: thump(62, .3, .5, .06), (1, .5, .8, .5, 1, .5, .8)), 0, .8)), 1.8, .4, 2200)


def silver_city():
    """No sun, only lightning, and something that lives in between."""
    return room(np.tanh(mixed(3.0, (level(crackle(.4, 22, 1500, 7000)), 0, .5), (level(bang(.9)), .05, .7), (level(lowpass(noise(2.0), 280) * decay(n_of(2.0), .6)), .1, 1), (growl(52, 1.2, 1.2), 1.3, .5)) * 1.2), 2.2, .38, 2600)


def dark_finds():
    return room(mixed(1.6, (breath(.6, True, 1.2), 0, .7), (level(whoosh(.25, 240, 2200, .9, .6)), .45, .8), (jaws(1.5), .68, 1), (level(squelch(.5, 1500, 200, 24)), .72, .7), (thump(52, .5, .5, .1), .68, 1)), .7, .22, 2600)


def weather():
    """The day the weather changed: something nobody has ever seen, out of the open sky."""
    return room(np.tanh(mixed(2.4, (level(sweep(noise(.6), lambda p: 6200 * .06 ** p, .5)) * np.linspace(.2, 1, n_of(.6)), 0, .7), (level(tone(glide(1700, 90, .6, .8), .6) + tone(glide(1790, 84, .6, .8), .6)) * np.linspace(.2, 1, n_of(.6)), 0, .4), (body(.3, 140, 2200), .58, 1.1), (thump(42, .9, .5, .2), .58, 1.4), (level(whispers(1.0, 24)), .7, .3)) * 1.3), 1.4, .3, 3000)


def scene_kept():
    """A place is written into the fog as it is now."""
    return room(mixed(1.8, (level(scratch(.7, 5)), 0, .4), (level(music_box((659.3, 784, 987.8), .14, 1.2)), .4, .5), (level(sweep(noise(.8), lambda p: 1500 * .3 ** p, .7)) * env(.8, .1, .4), .6, .4)), 1.2, .34, 4200)


# ------------------------------------------------------------------ the Mythical Forms, and what happens by itself

def change():
    """Skin runs, worms come out of it, and an organ plays far too slowly."""
    return room(mixed(3.0, (kneaded(1.6, 3, 1.4), 0, .8), (level(whispers(2.0, 60)), .3, .5), (behind_walls(pipes(merry_go_round(1, .5, 233.1, .03), 1.8), 1)[:n_of(2.4)], .3, .7), (sub(2.0, 40), .3, .3), (thump(46, .8, .5, .2), 1.6, .7)), 1.8, .36, 2600)


def form(k):
    """Somebody shows what they are: 4 worms with a face that can't decide; 3 a heap of six hundred; 2 arms that nobody sees; 1 a curtain with somebody behind it; 0 the Fool."""
    crowd = level(whispers(2.0 + .4 * k, 40 + 16 * k))
    chord = level(choir(((220, 233.1), (196, 207.7, 311), (146.8, 207.7, 293.7), (110, 155.6, 220, 233.1), (73.4, 110, 146.8, 185, 220))[k], 2.0 + .4 * k, ('oo', 'oo', 'oh', 'oh', 'ah')[k], 3 + k // 2, .5, 1.0))
    s = 2.6 + .6 * k
    own = (lambda: kneaded(1.2, 3), lambda: level(squelch(1.4, 700, 1500, 17)), lambda: level(sweep(noise(1.4), lambda p: 160 + 700 * np.sin(np.pi * p), .9)), lambda: velvet(1.5, 1.7), lambda: level(pipes(merry_go_round(3, .2, 293.7, .01), 2.0)))[k]()
    parts = [(crowd, 0, .5), (chord, .1, .8), (level(own), .1, .7), (sub(1.8 + .3 * k, 46 - 3 * k, .4, 1.0), 0, .35)]
    if k == 4:
        parts += [(coin_spins(2.6, 2300, 10, 10), .2, .25), (bell(73.4, 3.0, 1.3), 1.9, .8), (applause(1.6, 160), 2.2, .35)]
    return room(np.tanh(mixed(s, *parts) * (1 + .08 * k)), 1.6 + .3 * k, .36, 2600 + 300 * k)


def form_ends():
    return room(mixed(2.0, (level(reverse(kneaded(1.3, 3))), 0, .8), (level(whispers(1.2, 30)) * np.linspace(1, 0, n_of(1.2)), 0, .4), (level(squelch(.4, 1100, 400, 15)), .9, .4), (breath(.7, True, .4), 1.1, .5)), .9, .26, 3000)


def heaps():
    """You fall apart into two heaps, and there are more of you than one."""
    return room(mixed(1.6, (level(squelch(.7, 1800, 400, 21)), 0, .8), (level(whispers(1.2, 44)), .1, .5), (steps(.5, (0, .16), lambda: lowpass(noise(.2), 700) * decay(n_of(.2), .05)), .5, .8)), .7, .24, 3200)


def crawls(v):
    """What moves like something that isn't sure how many legs it has."""
    slither = lambda: level(squelch(.2, rnd().uniform(600, 1200), rnd().uniform(400, 800), rnd().uniform(12, 24)))
    return mixed(.7, (steps(.5, (0, .12 + .03 * v, .27), slither, (.7, 1, .6)), 0, .8), (level(lowpass(noise(.4), 700)) * env(.4, .05, .2), 0, .4))


def hem():
    """The hem of the Fool passes over somebody."""
    return room(mixed(1.2, (level(whoosh(.6, 160, 1700, .5, .8)), 0, .9), (level(rustle(.6, 6)), .1, .25), (level(whispers(.7, 20)), .1, .35), (thump(66, .3, .5, .07), .34, .7)), .8, .26, 2600)


def comes_back():
    """Dead, and then not: worms, a breath, and a coin that has not fallen."""
    return room(mixed(3.2, (cut_dead(coin_spins(1.4, 2500, 11, 4), 1.3), 0, .4), (level(whispers(1.4, 40)), .3, .5), (level(squelch(1.0, 500, 1700, 19)), .4, .7), (coin_rings(2500, .9), 1.5, .5), (breath(.8, True, .5), 1.6, .8), (thump(56, .5, .5, .09), 1.6, .9)), 1.5, .34, 3400)


def dies():
    """The coin falls."""
    return room(mixed(4.0, (coin_spins(2.0, 2300, 7, 36), 0, .7), (level(wood(200, .3)), 2.0, .8), (cut_dead(room(velvet(1.2, 1.4), .3, .1, 2000), 1.1, .1), 2.4, .9)), 1.0, .22, 3400)


def world_forgets():
    """Once a year the whole world forgets something."""
    out = silence(3.0)
    for i, f in enumerate((587.3, 440, 370, 293.7)):
        place(out, bell(f, 1.6 - .3 * i, 1.0) * (1 - .22 * i), .5 * i)
    return room(mixed(5.0, (level(out), 0, .7), (went_under(waves(3.4, 100, 700, 3), 520), .6, .7), (velvet(1.4, 1.4), 2.6, .8)), 3.0, .48, 1900)


def telegram():
    """A telegram that nobody has sent."""
    taps = np.cumsum([.06, .06, .06, .16, .16, .06, .06, .16, .06, .06])
    return room(mixed(1.8, (steps(1.4, taps, lambda: mixed(.05, (level(tick(1300)), 0, 1), (level(wood(620, .04)), 0, .5))), 0, .7), (level(leaf_turns(.4)), 1.15, .6)), .4, .14, 5200)


def times(maker, count):
    """The variants of a sound: maker(0), maker(1) ..."""
    return [lambda v=v: maker(v) for v in range(count)]


CARDS = {  # what each card sounds like when it comes true
    'the_magician': (card_magician, 'The Magician comes true'), 'the_moon': (card_moon, 'The Moon comes true'), 'the_sun': (card_sun, 'The Sun comes true'), 'the_star': (card_star, 'The Star comes true'),
    'strength': (card_strength, 'Strength comes true'), 'the_chariot': (card_chariot, 'The Chariot comes true'), 'the_hermit': (card_hermit, 'The Hermit comes true'),
    'temperance': (card_temperance, 'Temperance comes true'), 'the_lovers': (card_lovers, 'The Lovers come true'), 'the_high_priestess': (card_priestess, 'The High Priestess comes true'),
    'the_hanged_man': (card_hanged_man, 'The Hanged Man comes true'), 'wheel_of_fortune': (card_wheel, 'The Wheel of Fortune turns'), 'the_tower': (card_tower, 'The Tower falls'),
    'the_devil': (card_devil, 'The Devil laughs'), 'justice': (card_justice, 'Justice comes true'), 'the_empress': (card_empress, 'The Empress comes true'), 'death': (card_death, 'Death comes true'),
    'the_emperor': (card_emperor, 'The Emperor comes true'), 'the_hierophant': (card_hierophant, 'The Hierophant comes true'), 'judgement': (card_judgement, 'Judgement comes true'),
    'the_world': (card_world, 'The World comes true'), 'the_fool': (card_fool, 'The Fool comes true')}

SOUNDS = {
    # how the nine authorities sound
    'a_destiny': ([a_destiny], .5, 0, 'A coin spins'),
    'a_spirit_world': ([a_spirit_world], .55, 0, 'Many voices breathe in'),
    'a_fooling': ([a_fooling], .55, 0, 'A circus behind the walls'),
    'a_grafting': ([a_grafting], .5, 0, 'Thread runs through cloth'),
    'a_shapeshifting': ([a_shapeshifting], .5, 0, 'Something soft is kneaded'),
    'a_puppetry': ([a_puppetry], .5, 0, 'Wood knocks, a string tightens'),
    'a_mysteries': ([a_mysteries], .6, 0, 'Heavy cloth falls'),
    'a_history': ([a_history], .5, 0, 'A music box plays backwards'),
    'a_miracles': ([a_miracles], .55, 0, 'One clear note'),
    # the five eyes, Permissions, danger
    'eye_opens': ([eye_opens], .45, 0, 'An eye opens'),
    'eye_shuts': ([eye_shuts], .58, 0, 'An eye shuts'),
    'all_eyes_shut': ([all_eyes_shut], .75, 24, 'Five eyes shut'),
    'thinks': ([thinks], .4, 0, 'Somebody stands still and thinks'),
    'believed': ([believed], .68, 24, 'A lie comes true'),
    'lie_torn': ([lie_torn], .6, 0, 'A lie tears'),
    'permission': ([permission], .8, 32, 'An authority is held'),
    'refused': ([refused], .62, 0, 'Something laughs at you'),
    'danger': ([danger], .5, 0, 'Danger'),
    'prayer': ([prayer], .6, 0, 'Somebody prays'),
    'advance': ([advance], .85, 32, 'Somebody knows more than before'),
    # key 1: the deck
    'card': (times(card, 3), .5, 0, 'A card flies'),
    'card_hits': (times(card_hits, 3), .62, 0, 'A card cuts'),
    'card_true': ([card_true], .6, 24, 'A card comes true'),
    'deck_shuffled': ([deck_shuffled], .5, 0, 'Cards are shuffled'),
    'deck_empty': ([deck_empty], .45, 0, 'The last card is gone'),
    'next_card': ([next_card], .35, 0, 'A card turns over'),
    'card_under': ([card_under], .42, 0, 'A card goes under the deck'),
    **{f'card_{name}': ([maker], .66, 24, says) for name, (maker, says) in CARDS.items()},
    # key 1: Destiny and the Spirit World
    'spirit_vision': ([spirit_vision], .5, 0, 'Somebody sees spirits'),
    'coin_flicked': ([coin_flicked], .5, 0, 'A coin is flipped'),
    'coin_lands': ([coin_lands], .5, 0, 'A coin lands'),
    'coin_edge': ([coin_edge], .5, 0, 'A coin stays on its edge'),
    'coin_turned': ([coin_turned], .75, 24, 'A coin is turned over'),
    'rod_pulls': ([rod_pulls], .45, 0, 'A stick pulls'),
    'rod_found': ([rod_found], .58, 0, 'A stick has found something'),
    'dream': ([dream], .55, 0, 'Somebody dreams'),
    'dream_ends': ([dream_ends], .5, 0, 'Somebody wakes'),
    'fate_jams': ([fate_jams], .8, 32, 'Fate jams'),
    'fate_flows': ([fate_flows], .55, 0, 'A river that nobody sees'),
    'spirit_leaves': ([spirit_leaves], .62, 0, 'A spirit leaves its body'),
    'spirit_step': (times(spirit_step, 3), .42, 0, 'A step in another world'),
    'spirit_comes_back': ([spirit_comes_back], .62, 0, 'A body comes after its spirit'),
    **{f'light_{name}': ([lambda i=i: light(i)], .85, 64, f'The {name.capitalize()} Light turns to somebody') for i, (name, _, _) in enumerate(LIGHTS)},
    'light_strikes': ([light_strikes], .85, 48, 'A star falls'),
    'light_goes': ([light_goes], .6, 32, 'A Light turns away'),
    'future_spoken': ([future_spoken], .9, 96, 'Something is said that is already true'),
    'ground_opens': ([ground_opens], .92, 64, 'The ground opens'),
    'nobody_leaves': ([nobody_leaves], .88, 96, 'Nobody leaves'),
    'nobody_dies': ([nobody_dies], .8, 64, 'Nobody dies today'),
    'help_comes': ([help_comes], .85, 96, 'Help is coming'),
    'accident': (times(accident, 3), .7, 0, 'An accident'),
    'my_friend': ([my_friend], .65, 24, 'An enemy becomes a friend'),
    'i_am_back': ([i_am_back], .85, 48, 'Somebody is back, as they said'),
    # key 2: paper
    'dagger': (times(dagger, 3), .52, 0, 'Paper flies'),
    'dagger_sticks': (times(dagger_sticks, 3), .55, 0, 'Paper sticks in stone'),
    'dagger_cuts': (times(dagger_cuts, 3), .64, 0, 'Paper cuts'),
    'cane': ([cane], .7, 0, 'A cane strikes'),
    'brick': ([brick], .7, 0, 'A brick lands on a head'),
    'paper_birds': ([paper_birds], .6, 0, 'Paper birds fly up'),
    'cuts_open': ([cuts_open], .66, 0, 'Old cuts open'),
    'daggers_back': ([daggers_back], .5, 0, 'Paper slides into a sleeve'),
    'figurine_folded': ([figurine_folded], .45, 0, 'Paper is folded'),
    'figurine_takes_it': ([figurine_takes_it], .75, 24, 'A blow hits paper'),
    'figurine_grows': ([figurine_grows], .55, 0, 'Paper unfolds into somebody'),
    'figurine_burns': ([figurine_burns], .5, 0, 'Paper burns'),
    # key 2: Fooling
    'smile': ([smile], .6, 0, 'Somebody smiles'),
    'smile_blow': (times(smile_blow, 3), .58, 0, 'A blow is written down'),
    'bill': ([bill], .82, 24, 'The bill comes'),
    'bill_passed_on': ([bill_passed_on], .62, 0, 'Somebody else pays'),
    'somersault': ([somersault], .5, 0, 'Somebody turns over in the air'),
    'laugh': (times(laugh, 3), .62, 24, 'An image laughs'),
    'image_bursts': ([image_bursts], .68, 0, 'An image bursts'),
    'confetti': ([confetti], .5, 0, 'Confetti'),
    'paints': ([paints], .55, 0, 'Something is painted into the air'),
    'paint_runs': ([paint_runs], .5, 0, 'Paint runs'),
    'painted_fire': ([painted_fire], .55, 0, 'Fire crackles'),
    'pit_falls': ([pit_falls], .72, 0, 'Somebody falls'),
    'wall_stops': (times(wall_stops, 2), .65, 0, 'A wall that was painted holds'),
    'beast_roars': ([beast_roars], .88, 48, 'A beast roars'),
    'beast_strikes': ([beast_strikes], .82, 24, 'A beast strikes'),
    'painted_thunder': ([painted_thunder], .97, 96, 'Thunder'),
    'treasure_shuts': ([treasure_shuts], .7, 0, 'A lid shuts over a hand'),
    'crowd': ([crowd], .6, 24, 'A crowd murmurs'),
    'sky_falls': ([sky_falls], 1.0, 128, 'The sky falls'),
    'made_up': ([made_up], .6, 0, 'Somebody breathes for the first time'),
    'hides': ([hides], .48, 0, 'Something is hidden'),
    'found_again': ([found_again], .5, 0, 'Something is there again'),
    'bow': ([bow], .5, 24, 'Somebody bows'),
    'reveal': ([reveal], .88, 48, 'Somebody sees all of it at once'),
    'applauded': ([applauded], .72, 32, 'Applause'),
    'thought': (times(thought, 3), .45, 0, 'A thought'),
    'blind': ([blind], .95, 96, 'The show begins'),
    'time_fooled': ([time_fooled], .82, 48, 'A clock is not sure'),
    'history_fooled': ([history_fooled], .8, 32, 'Two of the same go past each other'),
    'fate_fooled': ([fate_fooled], .85, 48, 'Fate looks at the wrong one'),
    # key 3: the tricks of a Magician
    'snap': (times(snap, 3), .5, 0, 'Fingers snap'),
    'air_bullet': (times(air_bullet, 3), .72, 32, 'Bang'),
    'air_steam': ([air_steam], .82, 48, 'A steam rifle that is not there'),
    'air_cannon': ([air_cannon], .92, 64, 'A cannon that is not there'),
    'air_artillery': ([air_artillery], 1.0, 128, 'Coastal artillery'),
    'air_hits': (times(air_hits, 3), .72, 0, 'Air strikes'),
    'air_bounces': ([air_bounces], .6, 0, 'Air jumps off a wall'),
    'wound_moves': ([wound_moves], .55, 0, 'A wound wanders'),
    'wound_given': ([wound_given], .68, 0, 'A wound changes its owner'),
    'into_the_flame': ([into_the_flame], .65, 0, 'Somebody steps into a fire'),
    'out_of_the_flame': ([out_of_the_flame], .72, 24, 'Somebody steps out of a fire'),
    'flames_rise': ([flames_rise], .65, 0, 'Flames rise'),
    'flames_sink': ([flames_sink], .55, 0, 'Flames go out'),
    'fire_whip': ([fire_whip], .75, 24, 'A whip of fire cracks'),
    'flame_waits': ([flame_waits], .6, 0, 'A flame waits'),
    'cold_flame': ([cold_flame], .6, 0, 'A cold flame'),
    'in_the_sleeve': ([in_the_sleeve], .3, 0, 'A sleeve rustles'),
    'hands_change': ([hands_change], .58, 0, 'Two hands hold the wrong things'),
    'out_of_the_hat': ([out_of_the_hat], .58, 0, 'Something comes out of a sleeve'),
    # key 3: Grafting
    'seam': ([seam], .8, 32, 'Two places are sewn together'),
    'goes_through': (times(goes_through, 2), .55, 0, 'Somebody walks through a seam'),
    'seam_opens_again': ([seam_opens_again], .55, 0, 'A seam comes undone'),
    'no_way_out': ([no_way_out], .85, 48, 'Every way leads back'),
    'way_turns': ([way_turns], .55, 0, 'Somebody comes in where they went out'),
    'skipped': ([skipped], .62, 0, 'The middle does not happen'),
    'other_target': ([other_target], .66, 24, 'An aim is tied to something else'),
    'idea_lent': ([idea_lent], .66, 24, 'An idea is tied to somebody'),
    'idea_goes': ([idea_goes], .48, 0, 'An idea lets go'),
    'authority_tied': ([authority_tied], .85, 32, 'An authority belongs to a stone'),
    'no_distance': ([no_distance], .9, 32, 'A blow has already arrived'),
    'star_taken': ([star_taken], .9, 96, 'Somebody takes the idea of a star'),
    'star_burns': ([star_burns], .97, 96, 'A star burns'),
    'star_goes_out': ([star_goes_out], 1.0, 160, 'A star goes out'),
    'star_breaks': ([star_breaks], .95, 96, 'A star breaks'),
    # key 4
    'face_learnt': ([face_learnt], .45, 0, 'Somebody remembers a face'),
    'face_changes': ([face_changes], .62, 0, 'A face runs like wax'),
    'face_falls': ([face_falls], .55, 0, 'A mask falls'),
    'no_face': ([no_face], .6, 0, 'Skin grows over a mouth'),
    'limb_grows': ([limb_grows], .62, 0, 'An arm grows'),
    'wiped': (times(wiped, 3), .68, 0, 'A face is wiped away'),
    'wiped_away': ([wiped_away], .82, 24, 'Somebody forgets who they are'),
    'face_given': ([face_given], .55, 0, 'Somebody gets a face'),
    'mask_put_on': ([mask_put_on], .5, 0, 'A mask is put on'),
    'shrinks': ([shrinks], .55, 0, 'Somebody shrinks'),
    'grows_back': ([grows_back], .62, 0, 'Somebody grows again'),
    'book_shuts': ([book_shuts], .74, 0, 'A book shuts'),
    'all_spirit': ([all_spirit], .6, 0, 'Somebody is all spirit'),
    'all_body': ([all_body], .62, 0, 'Somebody is there again'),
    'place_kneaded': ([place_kneaded], .92, 96, 'The land changes its shape'),
    'place_sea': ([place_sea], .8, 64, 'The sea'),
    'place_sky': ([place_sky], .8, 64, 'There is no ground'),
    'place_heat': ([place_heat], .7, 64, 'Noon'),
    'place_stage': ([place_stage], .78, 64, 'A curtain goes up'),
    'place_library': ([place_library], .6, 64, 'Ssh'),
    'shelf_falls': ([shelf_falls], .84, 24, 'A bookshelf falls'),
    'place_city': ([place_city], .72, 64, 'Five thousand people look'),
    # key 5
    'threads_reached': ([threads_reached], .55, 0, 'Threads tighten'),
    'thread_caught': (times(thread_caught, 4), .5, 0, 'A thread is caught'),
    'threads_torn': ([threads_torn], .64, 0, 'Threads tear'),
    'puppet_rises': ([puppet_rises], .68, 24, 'A puppet gets up'),
    'puppet_falls': ([puppet_falls], .66, 0, 'A puppet falls'),
    'thread_pulled': (times(thread_pulled, 3), .74, 0, 'Somebody strikes themselves'),
    'knot': ([knot], .6, 0, 'A knot is tied'),
    'thrown': ([thrown], .68, 0, 'Somebody is thrown on a thread'),
    'cut_off': ([cut_off], .8, 0, 'All threads are cut'),
    'order': (times(order, 3), .48, 0, 'Puppets listen'),
    'into_its_eyes': ([into_its_eyes], .55, 0, 'Somebody looks out of a puppet'),
    'out_of_its_eyes': ([out_of_its_eyes], .48, 0, 'Somebody opens their own eyes'),
    'worm_goes_in': ([worm_goes_in], .5, 0, 'A worm crawls into a puppet'),
    'worm_dies': ([worm_dies], .58, 0, 'A worm dies'),
    'places_change': ([places_change], .66, 0, 'Two change places'),
    'bones_rise': ([bones_rise], .7, 24, 'Bones get up'),
    'wood_grabs': ([wood_grabs], .7, 0, 'Wood takes hold of somebody'),
    'field_closes': ([field_closes], .6, 0, 'A meadow closes'),
    'concept_taken': ([concept_taken], .92, 64, 'A storm hangs on threads'),
    'one_word': ([one_word], .82, 24, 'One word'),
    # key 6
    'something_wrong': ([something_wrong], .6, 32, 'Something is wrong'),
    'lamp_flickers': ([lamp_flickers], .4, 0, 'A lamp flickers'),
    'wrong_step': (times(wrong_step, 3), .45, 0, 'A step, a little too late'),
    'door_by_itself': ([door_by_itself], .55, 0, 'A door that was shut'),
    'worms': ([worms], .74, 24, 'Hundreds of worms'),
    'worm_bites': (times(worm_bites, 3), .55, 0, 'A worm bites'),
    'tentacles': ([tentacles], .8, 24, 'Something that nobody sees takes hold'),
    'you_stand_up': ([you_stand_up], .7, 0, 'Somebody stands up out of worms'),
    'unseen': ([unseen], .5, 0, 'Somebody is no longer worth a look'),
    'seen_again': ([seen_again], .55, 0, 'Everybody looks up'),
    'wish_seen': ([wish_seen], .45, 0, 'Somebody wishes for something'),
    'wish_granted': ([wish_granted], .66, 24, 'A wish comes true'),
    'wish_made': ([wish_made], .82, 48, 'I wish ...'),
    'wish_twists': ([wish_twists], .74, 32, 'A wish twists'),
    'well_again': ([well_again], .62, 0, 'Somebody is well again'),
    'unsaid': ([unsaid], .68, 24, 'It has never been said'),
    'mended': ([mended], .74, 32, 'Broken things come back together'),
    'friends_come': ([friends_come], .72, 32, 'Friends arrive'),
    'smaller': ([smaller], .7, 32, 'Something big gets small'),
    'no_gods': ([no_gods], .92, 64, 'There are no gods here'),
    'more': ([more], .78, 32, 'Somebody is more than they are'),
    'city_rises': ([city_rises], .9, 128, 'A city is built'),
    'miracle': ([miracle], .8, 64, 'A miracle'),
    'train': ([train], .96, 96, 'A steam train'),
    'anchor': ([anchor], .95, 64, 'An anchor falls from the sky'),
    'wave': ([wave], .92, 64, 'A great wave'),
    'whale': ([whale], 1.0, 128, 'A whale falls from the sky'),
    'clear_lightning': (times(clear_lightning, 2), .95, 128, 'Lightning from a clear sky'),
    'church_bell': ([church_bell], .95, 96, 'A church bell comes down'),
    'piano': ([piano], .93, 64, 'A grand piano'),
    'weapon_bursts': ([weapon_bursts], .82, 32, 'A weapon bursts'),
    'curtain': ([curtain], .8, 48, 'A curtain falls'),
    'curtain_stops': ([curtain_stops], .55, 0, 'Heavy cloth'),
    'curtain_opens': ([curtain_opens], .7, 48, 'A curtain opens'),
    'kingdom': ([kingdom], .92, 64, 'A palace of doors'),
    'kingdom_ends': ([kingdom_ends], .75, 48, 'The doors shut'),
    'doors_change': ([doors_change], .7, 32, 'The doors change their places'),
    'door_opens': ([door_opens], .6, 0, 'A door opens'),
    'door_wet': ([door_wet], .78, 0, 'The sea is behind the door'),
    'door_low': ([door_low], .64, 0, 'The same room again'),
    'door_warm': ([door_warm], .84, 0, 'Fire is behind the door'),
    'door_glass': ([door_glass], .78, 0, 'A likeness steps out of the glass'),
    'door_ajar': ([door_ajar], .62, 0, 'It was a moment ago'),
    'door_silent': ([door_silent], .55, 0, 'Silence'),
    'door_painted': ([door_painted], .64, 0, 'The door is painted'),
    'door_right': ([door_right], .7, 0, 'The right door'),
    'door_breaks': ([door_breaks], .93, 32, 'A door breaks, and everything comes'),
    # key 7
    'yesterday': ([yesterday], .72, 24, 'Yesterday stands behind somebody'),
    'tomorrow': ([tomorrow], .78, 24, 'Tomorrow stands behind somebody'),
    'called_up': ([called_up], .68, 24, 'Somebody comes out of the fog'),
    'called_strong': ([called_strong], .9, 48, 'Somebody great comes out of the fog'),
    'back_into_the_fog': ([back_into_the_fog], .58, 0, 'Somebody goes back into the fog'),
    'fog': ([fog], .74, 48, 'Gray fog'),
    'cold': ([cold], .5, 0, 'It gets cold'),
    'into_the_fog': ([into_the_fog], .6, 0, 'Somebody steps out of history'),
    'out_of_the_fog': ([out_of_the_fog], .6, 0, 'Somebody steps back into history'),
    'left_in_the_fog': ([left_in_the_fog], .72, 24, 'Somebody is left in the fog'),
    'wounds': ([wounds], .8, 0, 'Old wounds open'),
    'scene': ([scene], .92, 96, 'The past comes back'),
    'scene_ends': ([scene_ends], .7, 64, 'The past goes'),
    'hall': ([hall], .72, 48, 'Old men agree'),
    'battlefield': ([battlefield], .78, 64, 'A war that is long over'),
    'silver_city': ([silver_city], .86, 96, 'Lightning without a sky'),
    'dark_finds': ([dark_finds], .84, 0, 'The dark has found somebody'),
    'weather': ([weather], .9, 64, 'The weather changes'),
    'scene_kept': ([scene_kept], .55, 0, 'A place is remembered'),
    # the forms, and what happens by itself
    'change': ([change], .85, 32, 'Somebody stops looking like somebody'),
    **{f'form_{4 - k}': ([lambda k=k: form(k)], (.8, .85, .9, .95, 1.0)[k], (32, 48, 64, 96, 128)[k], 'Somebody shows what they are') for k in range(5)},
    'form_ends': ([form_ends], .66, 32, 'Somebody takes their own shape again'),
    'heaps': ([heaps], .7, 24, 'Somebody falls into two heaps'),
    'crawls': (times(crawls, 3), .42, 0, 'Something crawls'),
    'hem': ([hem], .75, 24, 'A hem passes over somebody'),
    'comes_back': ([comes_back], .84, 32, 'Somebody is not dead after all'),
    'dies': ([dies], .85, 48, 'The coin falls'),
    'world_forgets': ([world_forgets], .8, 0, 'The world forgets something'),
    'telegram': ([telegram], .5, 0, 'A telegram'),
}


if __name__ == '__main__':
    main('fool_pathway', SOUNDS, sys.argv[1:])
