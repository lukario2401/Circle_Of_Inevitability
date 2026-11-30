"""Synthesizes the Pale Emperor (Death pathway) sounds and writes sounds.json.

python3 tools/model_gen/pale_emperor/sounds.py src/main/resources/assets/circle_of_inevitability [--wav dir]

Every sound is built from scratch (sine partials, filtered noise, formant choirs, a synthetic room), so nothing here is
copied from anywhere. The building blocks come from the other pathways' sound files (loaded through
../star_dragon/sounds.py, as ../observer/sounds.py does: tone, bell, choir, room, thump, creak, drone, clank, flap,
whispers, rustle, chime, whoosh, crackle, boom, hiss, strings, void_breath, rumble...); this file adds the Pale
Emperor's own: a funeral toll, cold breath, bones clattering, stone grinding, ice cracking, black water, a great
door's suction, chains, a serpent's hiss, the pale flame's roar and the chant of the dead. Needs numpy, scipy and
ffmpeg (with libvorbis).

The .ogg files go to sounds/pale_emperor/, mono 44.1 kHz (Minecraft only places mono sounds in the world), and each
one gets an event "pale_emperor.<name>" in sounds.json and a subtitle in lang/en_us.json. The same names are in
sounds/ModSounds.java (the PALE_EMPEROR map, ModSounds.paleEmperor("name")): a new sound here needs its name added
there too.

To change one: edit its function, run this again, press F3+T in game.
--wav dir also writes .wav copies there, to listen to them outside the game.
"""
import importlib.util
import json
import os
import sys

import numpy as np

_here = os.path.dirname(os.path.abspath(__file__))


def _load(name, path):
    spec = importlib.util.spec_from_file_location(name, path)
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


sky = _load('star_dragon_sounds', os.path.join(_here, '..', 'star_dragon', 'sounds.py'))
kit, scholar, work = sky.kit, sky.scholar, sky.work

SR = kit.SR
RNG = np.random.default_rng(1919)
silence, noise, place, env_adsr, decay, fade = kit.silence, kit.noise, kit.place, kit.env_adsr, kit.decay, kit.fade
lowpass, highpass, bandpass, sweep, tone, glide = kit.lowpass, kit.highpass, kit.bandpass, kit.sweep, kit.tone, kit.glide
bell, choir, room, thump, finish, t_axis = kit.bell, kit.choir, kit.room, kit.thump, kit.finish, kit.t_axis
sparkle, drone, creak, bubbles, clank, flap = kit.sparkle, kit.drone, kit.creak, kit.bubbles, kit.clank, kit.flap
heartbeat, glass_shards = kit.heartbeat, kit.glass_shards
whoosh, chime, shimmer, crackle, reverse = scholar.whoosh, scholar.chime, scholar.shimmer, scholar.crackle, scholar.reverse
rustle, whispers = scholar.rustle, scholar.whispers
boom, hiss, strings = work.boom, work.hiss, work.strings
void_breath, rumble = sky.void_breath, sky.rumble


def n_of(seconds):
    return int(seconds * SR)


def rnd(lo, hi):
    return float(RNG.uniform(lo, hi))


def swell(seconds, power=1.0):
    """0 -> 1 -> 0 over the sound."""
    return np.sin(np.linspace(0, np.pi, n_of(seconds))) ** power


# =====================================================================================================
# The Pale Emperor's own building blocks
# =====================================================================================================

def toll(freq=73.4, seconds=3.0, level=1.0):
    """A funeral bell: a deep, slow bell with a long hum after the strike."""
    out = bell(freq, seconds, 0.5, (0.5, 1.0, 1.2, 1.5, 2.0, 2.6), 3.2) * 0.8
    out += tone(freq * 0.5, seconds) * decay(n_of(seconds), seconds / 2.5) * 0.3
    return out * level


def cold_breath(seconds, inward=False, level=1.0):
    """A cold breath: airy noise with a thin icy hiss on top, drawn in or let out."""
    n = n_of(seconds)
    body = sweep(noise(seconds), (lambda p: 500 + 900 * p) if inward else (lambda p: 1400 - 900 * p), 0.8)
    ice = bandpass(noise(seconds), 5000, 11000) * 0.25
    shape = (np.linspace(0, 1, n) ** 1.4) if inward else swell(seconds, 0.7)
    return (body + ice) * shape * level


def bones(seconds, count=10, start=0.0, end=None, level=1.0):
    """Bones clattering: short hollow knocks at bright, dry pitches."""
    out = silence(seconds)
    end = seconds if end is None else end
    for _ in range(count):
        d = 0.08
        f = rnd(700, 1600)
        knock = sum(tone(f * r, d) * a for r, a in ((1, 1.0), (2.7, 0.4), (5.1, 0.2))) * decay(n_of(d), 0.012)
        knock += highpass(noise(d), 3000) * decay(n_of(d), 0.003) * 0.4
        place(out, knock * rnd(0.3, 1.0) * level, rnd(start, max(start, end - d)))
    return out


def stone_grind(seconds, level=1.0):
    """Stone dragged on stone: a low creak under rough, dark noise."""
    n = n_of(seconds)
    rough = lowpass(noise(seconds), 500) * (1 + 0.5 * np.sin(2 * np.pi * 9 * t_axis(seconds)))
    return (creak(seconds, 18, 40) * 0.6 + rough * 0.8) * swell(seconds, 0.5) * level


def ice_crack(seconds, count=20, level=1.0):
    """Ice forming and cracking: bright snaps with glassy rings."""
    out = crackle(seconds, count, 2500, 9000) * 1.2
    place(out, glass_shards(seconds, max(2, count // 4), 0.0, seconds / 3) * 0.3, 0)
    return out * level


def black_water(seconds, level=1.0, bright=900):
    """Dark water moving: low sloshing noise with slow bubbles."""
    n = n_of(seconds)
    slosh = lowpass(noise(seconds), bright) * (0.6 + 0.4 * np.sin(2 * np.pi * 0.9 * t_axis(seconds) + rnd(0, 6))) ** 2
    out = slosh * 1.4 + bubbles(seconds, int(seconds * 5), 150, 600, 0.08) * 0.4
    return out * env_adsr(n, min(0.3, seconds / 4), 0.1, 0, min(0.6, seconds / 3), 0.9) * level


def suction(seconds, level=1.0):
    """A great pull of air into a door: a rising hollow inward rush and a whistle."""
    n = n_of(seconds)
    rush = void_breath(seconds, True) * 0.9
    whistle = tone(glide(300, 900, seconds, 0.7), seconds) * np.linspace(0, 1, n) ** 2 * 0.06
    return (rush + whistle) * level


def chains(seconds, count=8, level=1.0):
    """Chains: links clinking and dragging."""
    out = silence(seconds)
    for i in range(count):
        place(out, clank(rnd(900, 1800)) * rnd(0.2, 0.6), rnd(0, seconds - 0.3))
    drag = bandpass(noise(seconds), 1500, 5000) * swell(seconds, 1.0) * 0.15
    return (out + drag) * level


def serpent_hiss(seconds, level=1.0):
    """A great serpent's hiss: high breath that swells and falls, with a dry rattle in it."""
    n = n_of(seconds)
    h = bandpass(noise(seconds), 3500, 10000) * env_adsr(n, 0.08, 0.1, 0, seconds * 0.5, 0.8)
    h *= 1 + 0.3 * np.sign(np.sin(2 * np.pi * 28 * t_axis(seconds)))
    return h * level


def flame_roar(seconds, level=1.0):
    """The pale flame: a roar of burning air with a white hiss and a flicker."""
    n = n_of(seconds)
    roar = lowpass(noise(seconds), 700) * (1 + 0.4 * np.sin(2 * np.pi * 13 * t_axis(seconds)))
    white = bandpass(noise(seconds), 3000, 9000) * 0.35
    return (roar * 1.3 + white) * env_adsr(n, 0.06, 0.1, 0, seconds * 0.4, 0.85) * level


def dead_choir(freqs, seconds, vowel='oo', level=1.0):
    """The dead singing: a low choir, darkened and a little out of breath."""
    c = choir(freqs, seconds, vowel, 3, min(0.8, seconds / 3), min(1.2, seconds / 2.5), breath=0.08)
    return lowpass(c, 1800) * level


def chant(seconds, level=1.0):
    """The Language of the Dead: a low murmured chant of grave syllables on one droning note."""
    out = whispers(seconds, int(seconds * 14), 500, 1600) * 0.8
    out += dead_choir([98.0], seconds, 'oh', 0.35)
    beat = silence(seconds)
    for i in range(int(seconds * 3)):
        place(beat, thump(60, 0.2, 0.8, 0.06) * 0.2, i / 3)
    return (out + beat) * level


def spirit_moan(seconds, freq=220.0, level=1.0):
    """A spirit's moan: a hollow 'oo' that slides down and fades."""
    v = kit.voice(freq, seconds, 'oo', 3.5, 0.02, 0.15)
    v = tone(glide(freq, freq * 0.75, seconds), seconds) * 0.2 + v
    return lowpass(v, 1400) * swell(seconds, 1.2) * level


def heart_stop(seconds=1.4):
    """A heart beating twice and stopping."""
    out = silence(seconds)
    place(out, heartbeat(0.9, 50) * 0.9, 0)
    place(out, thump(46, 0.4, 0.7, 0.15) * 0.5, 0.75)
    return out


# =====================================================================================================
# Key 1: Spirit Vision, Eye of Death
# =====================================================================================================

def s_spirit_vision():
    seconds = 2.0
    out = silence(seconds)
    place(out, cold_breath(1.0, True, 0.6), 0)
    place(out, whispers(1.6, 16, 900, 3000) * 0.3, 0.3)
    place(out, chime(880.0, 1.2, 0.4) * 0.35, 0.7)
    place(out, spirit_moan(1.2, 330, 0.2), 0.6)
    return room(out, 1.8, 0.45, 3500)


def s_spirit_vision_end():
    seconds = 1.0
    out = silence(seconds)
    place(out, cold_breath(0.8, False, 0.5), 0)
    place(out, reverse(chime(880.0, 0.6, 0.4)) * 0.2, 0.1)
    return room(out, 1.0, 0.4, 3000)


def s_eye_of_death():
    seconds = 2.2
    out = silence(seconds)
    place(out, lowpass(noise(0.3), 500) * swell(0.3) * 0.6, 0)                   # pressing on the eyes
    place(out, drone(1.8, 36.7, (1, 1.5, 2)) * env_adsr(n_of(1.8), 0.4, 0.2, 0, 0.8, 0.7) * 0.6, 0.2)
    place(out, toll(110.0, 1.8, 0.5), 0.4)
    place(out, shimmer(1.2, 2000, 7000, False) * 0.2, 0.3)                        # the color running out
    return room(out, 1.6, 0.4, 2500)


def s_death_read():
    seconds = 1.6
    out = silence(seconds)
    place(out, toll(146.8, 1.4, 0.5), 0)
    place(out, whispers(0.8, 10, 600, 1800) * 0.4, 0.15)
    return room(out, 1.4, 0.45, 2500)


# =====================================================================================================
# Key 2: Spirit Channeling
# =====================================================================================================

def s_spirits_answer():
    seconds = 1.8
    out = silence(seconds)
    place(out, whispers(1.4, 24, 700, 2600) * 0.6, 0)
    place(out, spirit_moan(1.2, 260, 0.4), 0.2)
    place(out, spirit_moan(1.0, 196, 0.3), 0.5)
    place(out, cold_breath(0.8, True, 0.4), 0.6)
    return room(out, 1.6, 0.5, 3000)


def s_spirit_grasp():
    seconds = 0.9
    out = silence(seconds)
    for i in range(4):                                                            # hands closing one after another
        place(out, lowpass(noise(0.12), 1500) * decay(n_of(0.12), 0.03) * 0.8, i * 0.07)
    place(out, thump(80, 0.3, 0.6, 0.08) * 0.6, 0.25)
    place(out, cold_breath(0.5, False, 0.4), 0.2)
    return room(out, 0.9, 0.35, 3000)


def s_spirit_fade():
    seconds = 1.4
    out = silence(seconds)
    place(out, spirit_moan(1.0, 294, 0.35), 0)
    place(out, shimmer(1.0, 2000, 6000, False) * 0.2, 0.2)
    return room(out, 1.4, 0.5, 3000)


def s_illusory_eye():
    seconds = 2.0
    out = silence(seconds)
    place(out, cold_breath(0.6, True, 0.4), 0)
    place(out, chime(1318.5, 1.4, 0.6) * 0.4, 0.45)
    place(out, chime(987.8, 1.4, 0.6) * 0.3, 0.55)
    place(out, shimmer(1.2, 4000, 10000) * 0.12, 0.4)
    return room(out, 1.8, 0.5, 5000)


def s_eye_chime():
    seconds = 1.2
    out = silence(seconds)
    place(out, chime(1567.98, 1.0, 0.5) * 0.5, 0)
    place(out, chime(1174.7, 1.0, 0.5) * 0.3, 0.12)
    return room(out, 1.2, 0.5, 5000)


def s_frost_shadow():
    seconds = 2.4
    out = silence(seconds)
    place(out, cold_breath(1.4, True, 0.8), 0)
    place(out, ice_crack(1.6, 40, 0.6), 0.5)
    place(out, dead_choir([196.0, 233.1], 1.8, 'oo', 0.3), 0.4)
    place(out, thump(60, 0.5, 0.6, 0.15) * 0.6, 1.2)
    return room(out, 2.0, 0.45, 4500)


def s_frost_scythe():
    seconds = 0.8
    out = silence(seconds)
    place(out, whoosh(0.4, 600, 5000, 0.5) * 1.0, 0)
    place(out, ice_crack(0.5, 14, 0.5), 0.18)
    place(out, bandpass(noise(0.3), 4000, 10000) * decay(n_of(0.3), 0.06) * 0.4, 0.2)
    return room(out, 0.8, 0.3, 5000)


def s_frost_end():
    seconds = 1.4
    out = silence(seconds)
    place(out, glass_shards(1.0, 16, 0.0, 0.15) * 0.6, 0)
    place(out, cold_breath(1.0, False, 0.4), 0.1)
    return room(out, 1.4, 0.4, 5000)


def s_earth_spirit():
    seconds = 2.2
    out = silence(seconds)
    place(out, bubbles(0.3, 3, 200, 400, 0.08) * 0.5, 0)                           # the blood falling
    place(out, thump(90, 0.2, 0.7, 0.04) * 0.4, 0.1)
    place(out, stone_grind(1.6, 0.9), 0.3)
    place(out, black_water(1.4, 0.6, 500), 0.7)
    place(out, rumble(1.2, 0.6, 160), 0.4)
    return room(out, 1.6, 0.35, 2000)


def s_swamp_drag():
    seconds = 1.4
    out = silence(seconds)
    place(out, sweep(noise(0.8), lambda p: 700 * 0.3 ** p, 0.6) * swell(0.8, 0.6) * 1.0, 0)
    place(out, bubbles(1.0, 10, 120, 400, 0.12) * 0.6, 0.3)
    place(out, thump(50, 0.5, 0.5, 0.12) * 0.6, 0.6)
    return room(out, 1.0, 0.3, 1500)


def s_lake():
    seconds = 3.0
    out = silence(seconds)
    place(out, black_water(2.6, 0.3, 1600), 0)
    place(out, dead_choir([392.0, 493.9, 587.3], 2.6, 'oo', 0.35), 0.2)
    place(out, sparkle(2.4, 14, 3000, 8000) * 0.25, 0.3)
    return room(out, 2.4, 0.55, 5000)


def s_lake_ripple():
    seconds = 1.2
    out = silence(seconds)
    d = 0.5
    drop = tone(glide(600, 1400, d * 0.2), d * 0.2) * decay(n_of(d * 0.2), 0.02)
    place(out, drop * 0.6, 0)
    place(out, lowpass(noise(0.6), 1200) * swell(0.6) * 0.4, 0.05)
    return room(out, 1.2, 0.5, 4000)


def s_pale_girl():
    seconds = 2.4
    out = silence(seconds)
    place(out, kit.voice(523.25, 1.6, 'oo', 4.5, 0.01, 0.2) * swell(1.6, 1.5) * 0.35, 0.2)   # a thin girl's hum
    place(out, cold_breath(1.0, False, 0.5), 0)
    place(out, chime(2093.0, 1.0, 0.3) * 0.15, 1.0)
    return room(out, 2.0, 0.55, 4000)


def s_pale_girl_end():
    seconds = 1.2
    out = silence(seconds)
    place(out, reverse(kit.voice(523.25, 0.8, 'oo', 4.5, 0.01, 0.2) * swell(0.8, 2)) * 0.25, 0)
    place(out, cold_breath(0.6, True, 0.3), 0.2)
    return room(out, 1.2, 0.5, 4000)


# =====================================================================================================
# Key 3: The Dead
# =====================================================================================================

def s_resurrection():
    seconds = 2.4
    out = silence(seconds)
    place(out, stone_grind(0.8, 0.6), 0)                                           # the ground cracking
    place(out, lowpass(noise(0.4), 900) * decay(n_of(0.4), 0.1) * 0.8, 0.5)
    place(out, bones(1.4, 22, 0, 1.2, 0.8), 0.6)
    place(out, spirit_moan(1.4, 147, 0.4), 0.8)
    return room(out, 1.8, 0.35, 3000)


def s_rise():
    seconds = 1.2
    out = silence(seconds)
    place(out, lowpass(noise(0.3), 800) * decay(n_of(0.3), 0.08) * 0.6, 0)
    place(out, bones(0.8, 8, 0, 0.6, 0.6), 0.1)
    place(out, kit.voice(110.0, 0.6, 'ah', 3, 0.02, 0.2) * swell(0.6, 1.5) * 0.3, 0.4)
    return room(out, 1.2, 0.35, 3000)


def s_chant():
    seconds = 1.8
    out = chant(1.5, 0.9)
    out = np.concatenate([out, silence(seconds - 1.5)])
    place(out, toll(98.0, 1.0, 0.25), 1.2)
    return room(out, 1.6, 0.45, 2500)


def s_spirit_pulled():
    seconds = 1.6
    out = silence(seconds)
    place(out, sweep(noise(0.9), lambda p: 300 * 8 ** p, 0.5) * np.linspace(0, 1, n_of(0.9)) ** 1.2 * 0.9, 0)
    place(out, spirit_moan(1.0, 330, 0.5), 0.5)
    place(out, thump(55, 0.5, 0.5, 0.15) * 0.7, 0.85)
    return room(out, 1.4, 0.45, 3000)


def s_spirit_swap():
    seconds = 1.4
    out = silence(seconds)
    place(out, whoosh(0.6, 400, 2400, 0.4) * 0.6, 0)
    place(out, reverse(whoosh(0.6, 400, 2400, 0.4)) * 0.6, 0.45)
    place(out, chime(659.3, 0.8, 0.4) * 0.3, 0.5)
    place(out, chime(440.0, 0.8, 0.4) * 0.3, 0.6)
    return room(out, 1.2, 0.45, 3500)


def s_withering_wind():
    seconds = 2.2
    out = silence(seconds)
    place(out, sweep(noise(1.8), lambda p: 1500 + 1200 * np.sin(p * np.pi), 0.9) * swell(1.8, 0.8) * 0.9, 0)
    place(out, cold_breath(1.4, False, 0.5), 0.2)
    place(out, rustle(1.2, 30, 0.4, 1.2) * 0.3, 0.4)                               # things crumbling like snow
    return room(out, 1.6, 0.4, 3000)


def s_crumble():
    seconds = 1.0
    out = silence(seconds)
    place(out, lowpass(rustle(0.7, 24), 5000) * 0.9, 0)
    place(out, lowpass(noise(0.5), 1200) * decay(n_of(0.5), 0.15) * 0.4, 0.05)
    return room(out, 0.9, 0.3, 3000)


# =====================================================================================================
# Key 4: Underworld
# =====================================================================================================

def s_door_mark():
    seconds = 0.9
    out = silence(seconds)
    place(out, toll(196.0, 0.8, 0.35), 0)
    place(out, sweep(noise(0.3), lambda p: 2000 * 0.3 ** p, 0.5) * swell(0.3) * 0.4, 0)
    return room(out, 0.9, 0.4, 3000)


def s_door_slam():
    seconds = 2.4
    out = silence(seconds)
    place(out, boom(1.6, 38, 1.0), 0)                                              # the palm slammed down
    place(out, creak(1.4, 14, 34) * swell(1.4, 0.5) * 0.7, 0.3)                    # a great door groaning open
    place(out, toll(55.0, 2.0, 0.5), 0.2)
    return room(out, 2.0, 0.4, 2000)


def s_door_suction():
    seconds = 4.0
    out = suction(seconds, 1.0)
    place(out, whispers(seconds, 40, 400, 1600) * 0.35, 0)
    place(out, spirit_moan(2.0, 110, 0.3), 1.0)
    return room(out, 1.6, 0.35, 2000)


def s_arms_reach():
    seconds = 1.2
    out = silence(seconds)
    for i in range(6):                                                             # wet, skinless arms
        d = rnd(0.15, 0.3)
        sq = sweep(noise(d), lambda p: 1500 * 0.3 ** p, 0.8) * swell(d) * (1 + 0.5 * np.sin(2 * np.pi * 30 * t_axis(d)))
        place(out, sq * rnd(0.4, 0.8), rnd(0, 0.8))
    place(out, lowpass(noise(1.0), 400) * swell(1.0) * 0.4, 0)
    return room(out, 1.0, 0.35, 2000)


def s_pulled_in():
    seconds = 1.0
    out = silence(seconds)
    place(out, sweep(noise(0.5), lambda p: 400 * 6 ** p, 0.5) * np.linspace(0, 1, n_of(0.5)) ** 1.5, 0)
    place(out, thump(45, 0.5, 0.5, 0.15) * 0.9, 0.48)
    return room(out, 1.0, 0.3, 2000)


def s_spat_out():
    seconds = 1.0
    out = silence(seconds)
    place(out, thump(70, 0.4, 0.6, 0.1) * 0.9, 0)
    place(out, sweep(noise(0.5), lambda p: 2400 * 0.2 ** p, 0.6) * decay(n_of(0.5), 0.15) * 0.8, 0)
    place(out, kit.voice(140.0, 0.4, 'ah', 3, 0.02, 0.3) * swell(0.4) * 0.2, 0.1)
    return room(out, 1.0, 0.35, 2500)


def s_door_close():
    seconds = 1.8
    out = silence(seconds)
    place(out, creak(0.7, 20, 50) * swell(0.7, 0.5) * 0.6, 0)
    place(out, boom(1.2, 44, 0.8), 0.6)
    place(out, clank(220) * 0.3, 0.62)
    return room(out, 1.6, 0.4, 2000)


def s_internal_stow():
    seconds = 1.6
    out = silence(seconds)
    place(out, void_breath(1.0, True) * 0.9, 0)
    place(out, whispers(0.9, 14, 500, 1800) * 0.3, 0.1)
    place(out, toll(146.8, 0.8, 0.3), 0.95)
    return room(out, 1.4, 0.4, 2500)


def s_internal_unleash():
    seconds = 1.6
    out = silence(seconds)
    place(out, toll(146.8, 0.6, 0.3), 0)
    place(out, void_breath(0.9, False) * 0.9, 0.1)
    place(out, bones(0.8, 10, 0.2, 0.7, 0.5), 0.3)
    return room(out, 1.4, 0.4, 2500)


def s_death_envoy():
    seconds = 1.2
    out = silence(seconds)
    place(out, whoosh(0.5, 300, 2000, 0.7) * 0.8, 0)
    place(out, cold_breath(0.6, False, 0.5), 0.1)
    place(out, spirit_moan(0.6, 392, 0.3), 0.3)
    return room(out, 1.2, 0.45, 3000)


def s_envoy_extract():
    seconds = 1.4
    out = silence(seconds)
    place(out, thump(60, 0.4, 0.5, 0.1) * 0.8, 0)
    place(out, sweep(noise(0.8), lambda p: 300 * 10 ** p, 0.4) * np.linspace(0, 1, n_of(0.8)) * 0.8, 0.05)
    place(out, kit.voice(165.0, 0.7, 'ah', 6, 0.03, 0.3) * swell(0.7, 1.2) * 0.3, 0.2)
    return room(out, 1.2, 0.4, 2500)


def s_sealing():
    seconds = 1.6
    out = silence(seconds)
    place(out, chains(0.9, 8, 0.8), 0)
    place(out, clank(420) * 0.6, 0.85)                                            # the lock
    place(out, thump(55, 0.5, 0.5, 0.12) * 0.8, 0.85)
    place(out, toll(73.4, 0.8, 0.3), 0.85)
    return room(out, 1.4, 0.35, 2500)


def s_spirit_step():
    seconds = 1.2
    out = silence(seconds)
    place(out, void_breath(0.5, True) * 0.7, 0)
    place(out, whispers(0.5, 10, 800, 3000) * 0.3, 0.25)
    place(out, void_breath(0.5, False) * 0.7, 0.55)
    return room(out, 1.2, 0.45, 3000)


# =====================================================================================================
# Key 5: Body of the Dead
# =====================================================================================================

def s_zombie_disguise():
    seconds = 1.4
    out = silence(seconds)
    place(out, kit.voice(82.4, 0.9, 'oh', 2, 0.03, 0.25) * swell(0.9, 0.8) * 0.5, 0)   # a groan
    place(out, sweep(noise(0.8), lambda p: 900 * 0.6 ** p, 0.6) * swell(0.8) * 0.4, 0.2)
    return room(out, 1.2, 0.35, 2000)


def s_spirit_body():
    seconds = 1.8
    out = silence(seconds)
    place(out, shimmer(1.2, 1500, 6000) * 0.4, 0)
    place(out, cold_breath(1.0, True, 0.4), 0.1)
    place(out, chime(587.3, 1.2, 0.5) * 0.3, 0.6)
    return room(out, 1.6, 0.5, 3500)


def s_spirit_body_end():
    seconds = 1.2
    out = silence(seconds)
    place(out, shimmer(0.8, 1500, 6000, False) * 0.35, 0)
    place(out, thump(70, 0.3, 0.6, 0.08) * 0.4, 0.5)
    return room(out, 1.1, 0.4, 3000)


def s_reincarnation():
    seconds = 2.6
    out = silence(seconds)
    place(out, toll(65.4, 2.4, 0.7), 0)
    place(out, heartbeat(0.9, 50) * 0.6, 0.4)
    place(out, dead_choir([130.8, 196.0], 1.8, 'oh', 0.25), 0.5)
    return room(out, 2.0, 0.45, 2500)


def s_die_and_rise():
    seconds = 3.0
    out = silence(seconds)
    place(out, heart_stop(1.4), 0)
    place(out, reverse(toll(65.4, 1.2, 0.5)), 1.0)                                 # silence, then something returns
    place(out, kit.voice(220.0, 0.5, 'ah', 3, 0.02, 0.5) * swell(0.5, 0.6) * 0.4, 2.2)   # a gasp
    place(out, toll(98.0, 0.8, 0.4), 2.2)
    return room(out, 2.0, 0.4, 3000)


def s_serpent_form():
    seconds = 3.0
    out = silence(seconds)
    place(out, serpent_hiss(1.6, 0.8), 0)
    for i in range(4):                                                             # feathered wings
        place(out, flap(1.0) * 0.6, 0.6 + i * 0.35)
    place(out, sweep(noise(1.6), lambda p: 300 + 400 * p, 0.6) * swell(1.6) * 0.5, 0.8)   # scales sliding
    place(out, dead_choir([73.4, 110.0], 2.0, 'oh', 0.35), 0.6)
    place(out, boom(1.2, 40, 0.5), 1.6)
    return room(out, 2.2, 0.4, 2500)


def s_serpent_hiss():
    seconds = 1.4
    out = serpent_hiss(1.2, 1.0)
    out = np.concatenate([out, silence(seconds - 1.2)])
    return room(out, 1.0, 0.3, 4000)


def s_serpent_end():
    seconds = 1.8
    out = silence(seconds)
    place(out, sweep(noise(1.0), lambda p: 700 - 400 * p, 0.6) * swell(1.0) * 0.6, 0)
    place(out, serpent_hiss(0.8, 0.4), 0.1)
    place(out, thump(50, 0.5, 0.5, 0.15) * 0.6, 0.9)
    return room(out, 1.6, 0.4, 2500)


# =====================================================================================================
# Key 6: Death
# =====================================================================================================

def s_ferrymans_gaze():
    seconds = 2.6
    out = silence(seconds)
    n = n_of(2.4)
    place(out, drone(2.4, 32.7, (1, 1.02, 2, 3)) * env_adsr(n, 0.8, 0.2, 0, 1.0, 0.8) * 0.8, 0)
    place(out, void_breath(1.4, True) * 0.5, 0.2)
    place(out, dead_choir([98.0, 103.8], 2.0, 'oo', 0.35), 0.3)                    # a low, wrong chord of the dead
    place(out, toll(49.0, 2.0, 0.5), 0.9)
    return room(out, 2.0, 0.45, 1800)


def s_gaze_met():
    seconds = 1.4
    out = silence(seconds)
    place(out, sweep(noise(0.5), lambda p: 1800 * 0.15 ** p, 0.6) * np.linspace(1, 0, n_of(0.5)) * 0.7, 0)
    place(out, heart_stop(1.2) * 0.8, 0.1)
    return room(out, 1.4, 0.4, 2000)


def s_hand_left():
    seconds = 1.2
    out = silence(seconds)
    place(out, cold_breath(0.5, True, 0.5), 0)
    place(out, bones(0.4, 6, 0, 0.3, 0.5), 0.3)
    place(out, toll(87.3, 0.8, 0.4), 0.35)
    return room(out, 1.1, 0.4, 2500)


def s_hand_right():
    seconds = 1.6
    out = silence(seconds)
    place(out, reverse(toll(87.3, 0.8, 0.4)), 0)                                   # Death taken back
    place(out, chime(1046.5, 1.0, 0.6) * 0.4, 0.75)
    place(out, chime(1318.5, 1.0, 0.6) * 0.3, 0.85)
    place(out, heartbeat(0.9, 60) * 0.4, 0.7)
    return room(out, 1.6, 0.45, 4500)


def s_claimed():
    seconds = 2.0
    out = silence(seconds)
    place(out, thump(40, 0.8, 0.4, 0.25) * 1.0, 0)
    place(out, toll(55.0, 1.8, 0.8), 0)
    place(out, sweep(noise(1.0), lambda p: 1200 * 0.2 ** p, 0.6) * np.linspace(1, 0, n_of(1.0)) * 0.5, 0.05)
    return room(out, 2.0, 0.4, 2000)


def s_styx_boat():
    seconds = 2.6
    out = silence(seconds)
    place(out, black_water(2.4, 0.8, 700), 0)
    for i in range(3):                                                             # the pole pushing off
        place(out, kit.creak(0.25, 30, 60) * 0.4, 0.3 + i * 0.7)
        place(out, lowpass(noise(0.3), 900) * swell(0.3) * 0.5, 0.4 + i * 0.7)
    place(out, toll(65.4, 1.6, 0.3), 0.2)
    return room(out, 2.0, 0.45, 2000)


def s_styx_crossing():
    seconds = 1.8
    out = silence(seconds)
    place(out, black_water(1.6, 0.9, 1200), 0)
    place(out, whispers(1.4, 20, 500, 1500) * 0.35, 0.1)
    place(out, whoosh(1.2, 200, 1200, 0.5) * 0.5, 0.2)
    return room(out, 1.6, 0.5, 2000)


def s_styx_pool():
    seconds = 2.0
    out = silence(seconds)
    place(out, black_water(1.8, 0.7, 600), 0)
    place(out, bubbles(1.6, 12, 90, 300, 0.15) * 0.6, 0.1)
    return room(out, 1.4, 0.4, 1500)


def s_absolute_death():
    seconds = 3.0
    out = silence(seconds)
    place(out, sweep(noise(0.8), lambda p: 3000 * 0.05 ** p, 0.6) * np.linspace(1, 0, n_of(0.8)) * 0.8, 0)   # life drained
    place(out, boom(2.2, 30, 0.9), 0.5)
    place(out, toll(41.2, 2.4, 0.8), 0.5)
    place(out, drone(2.0, 27.5, (1, 1.5)) * swell(2.0) * 0.4, 0.6)
    return room(out, 2.4, 0.4, 1500)


def s_nation_of_the_dead():
    seconds = 4.0
    out = silence(seconds)
    place(out, rumble(3.0, 0.9, 140), 0)
    place(out, stone_grind(2.4, 0.5), 0.3)
    place(out, dead_choir([65.4, 98.0, 130.8, 155.6], 3.2, 'oh', 0.6), 0.5)
    for i in range(3):
        place(out, toll(55.0 * (1, 1.5, 1.335)[i], 1.6, 0.4), 0.8 + i * 0.9)
    place(out, whispers(3.0, 60, 500, 1800) * 0.3, 0.6)
    return room(out, 2.6, 0.45, 2000)


def s_nation_end():
    seconds = 2.2
    out = silence(seconds)
    place(out, reverse(dead_choir([65.4, 98.0, 130.8], 1.6, 'oh', 0.4)), 0)
    place(out, rumble(1.6, 0.5, 120), 0.3)
    place(out, toll(55.0, 1.4, 0.3), 1.4)
    return room(out, 2.0, 0.4, 2000)


def s_pale_flame():
    seconds = 2.0
    out = silence(seconds)
    place(out, cold_breath(0.4, True, 0.5), 0)                                     # a breath drawn
    place(out, flame_roar(1.4, 1.0), 0.3)
    place(out, dead_choir([196.0, 293.7], 1.2, 'ah', 0.2), 0.4)
    return room(out, 1.6, 0.35, 4000)


def s_pale_fire():
    seconds = 2.0
    out = flame_roar(1.8, 0.5)
    out = np.concatenate([out, silence(seconds - 1.8)])
    place(out, crackle(1.8, 30, 1500, 7000) * 0.4, 0)
    return room(out, 1.2, 0.3, 4000)


def s_king_of_the_dead():
    seconds = 3.6
    out = silence(seconds)
    horn = strings([55.0, 82.4], 1.8, 0.3, 0.8, 900) * 0.8                          # a low horn of bone
    place(out, horn, 0)
    place(out, dead_choir([110.0, 164.8, 220.0], 2.6, 'ah', 0.5), 0.6)
    place(out, bones(2.4, 40, 0.4, 2.2, 0.6), 0.8)
    place(out, toll(55.0, 2.4, 0.6), 1.0)
    return room(out, 2.4, 0.45, 2500)


def s_death_knight():
    seconds = 1.8
    out = silence(seconds)
    place(out, stone_grind(0.6, 0.5), 0)
    for i in range(3):                                                             # armour climbing out
        place(out, clank(rnd(260, 360)) * 0.5, 0.4 + i * 0.25)
        place(out, thump(70, 0.3, 0.6, 0.08) * 0.5, 0.4 + i * 0.25)
    place(out, kit.voice(73.4, 0.8, 'oh', 2, 0.02, 0.2) * swell(0.8) * 0.3, 0.9)
    return room(out, 1.6, 0.4, 2500)


def s_styx_servant():
    seconds = 2.2
    out = silence(seconds)
    place(out, black_water(1.4, 0.8, 800), 0)
    place(out, spirit_moan(1.6, 98.0, 0.6), 0.4)
    place(out, thump(45, 0.6, 0.5, 0.18) * 0.7, 0.8)
    return room(out, 1.8, 0.4, 2000)


# =====================================================================================================
# Key 7: Pale Emperor
# =====================================================================================================

def s_decree_warn():
    seconds = 0.6
    n = n_of(seconds)
    out = tone(glide(1800, 2600, seconds), seconds) * np.linspace(0, 1, n) ** 2 * 0.3
    out += bandpass(noise(seconds), 3000, 8000) * np.linspace(0, 1, n) * 0.15
    return room(out, 0.6, 0.3, 6000)


def s_decree():
    seconds = 2.4
    out = silence(seconds)
    place(out, highpass(noise(0.05), 1500) * decay(n_of(0.05), 0.012) * 1.2, 0)    # the line fires
    place(out, tone(glide(2600, 600, 0.4), 0.4) * decay(n_of(0.4), 0.12) * 0.4, 0)
    place(out, toll(41.2, 2.2, 0.9), 0.02)
    place(out, thump(36, 0.8, 0.5, 0.25) * 0.8, 0.02)
    return room(out, 2.2, 0.4, 2500)


def s_pale_world():
    seconds = 3.6
    out = silence(seconds)
    place(out, shimmer(2.4, 1500, 9000, False) * 0.5, 0)                            # the color draining away
    place(out, drone(3.0, 41.2, (1, 2, 3)) * env_adsr(n_of(3.0), 1.0, 0.2, 0, 1.0, 0.8) * 0.5, 0.3)
    place(out, dead_choir([82.4, 123.5], 2.6, 'oo', 0.4), 0.6)
    place(out, toll(41.2, 2.6, 0.5), 0.6)
    return room(out, 2.6, 0.5, 2000)


def s_pale_world_end():
    seconds = 2.0
    out = silence(seconds)
    place(out, shimmer(1.4, 1500, 7000, True) * 0.35, 0)
    place(out, reverse(toll(82.4, 1.2, 0.3)), 0.2)
    return room(out, 1.6, 0.45, 4000)


def s_soul_control():
    seconds = 2.2
    out = silence(seconds)
    place(out, sweep(noise(1.2), lambda p: 200 * 12 ** p, 0.4) * np.linspace(0, 1, n_of(1.2)) ** 1.4 * 0.9, 0)
    place(out, spirit_moan(1.2, 247.0, 0.6), 0.5)
    place(out, toll(61.7, 1.6, 0.6), 1.1)
    place(out, thump(40, 0.6, 0.5, 0.2) * 0.8, 1.1)
    return room(out, 2.0, 0.45, 2500)


def s_feather_seal_draw():
    seconds = 2.0
    out = silence(seconds)
    place(out, shimmer(1.6, 3000, 9000) * 0.35, 0)
    for i in range(3):
        place(out, flap(0.4) * 0.35, 0.3 + i * 0.4)
    place(out, chime(1174.7, 1.2, 0.5) * 0.3, 0.9)
    place(out, sweep(noise(1.2), lambda p: 800 * 0.3 ** p, 0.6) * np.linspace(0, 1, n_of(1.2)) * 0.3, 0.5)   # light drawn in
    return room(out, 1.8, 0.5, 5000)


def s_feather_seal_fuse():
    seconds = 1.6
    out = silence(seconds)
    place(out, whoosh(0.4, 800, 5000, 0.8) * 0.6, 0)
    place(out, clank(520) * 0.4, 0.36)
    place(out, thump(60, 0.4, 0.5, 0.12) * 0.7, 0.36)
    place(out, toll(110.0, 1.0, 0.3), 0.36)
    return room(out, 1.4, 0.45, 4000)


def s_pale_death():
    seconds = 2.0
    out = silence(seconds)
    place(out, glass_shards(1.2, 30, 0.0, 0.2) * 0.7, 0)                            # everything borrowed breaking
    place(out, sweep(noise(1.0), lambda p: 4000 * 0.1 ** p, 0.6) * np.linspace(1, 0, n_of(1.0)) * 0.6, 0.05)
    place(out, toll(55.0, 1.6, 0.6), 0.1)
    return room(out, 1.8, 0.4, 3000)


def s_eternal_sleep():
    seconds = 4.0
    out = silence(seconds)
    place(out, dead_choir([196.0, 246.9, 293.7], 3.0, 'oo', 0.5) * np.linspace(1, 0.2, n_of(3.0)), 0)   # a lullaby fading
    place(out, toll(49.0, 3.4, 0.6), 0.4)
    place(out, cold_breath(2.0, False, 0.3), 1.6)
    return room(out, 2.8, 0.55, 2000)


def s_endpoint():
    seconds = 4.0
    out = silence(seconds)
    place(out, void_breath(3.0, True) * 0.9, 0)                                    # everything drawn to its end
    place(out, whispers(3.0, 70, 400, 2200) * 0.35, 0.2)
    place(out, drone(3.4, 30.9, (1, 1.5, 2)) * env_adsr(n_of(3.4), 1.4, 0.2, 0, 1.0, 0.8) * 0.5, 0.3)
    place(out, toll(36.7, 3.0, 0.8), 1.0)
    return room(out, 2.8, 0.45, 1800)


def s_endpoint_rise():
    seconds = 1.4
    out = silence(seconds)
    place(out, reverse(void_breath(0.5, True)) * 0.5, 0)
    place(out, bones(0.6, 8, 0, 0.5, 0.5), 0.3)
    place(out, toll(98.0, 0.9, 0.3), 0.4)
    return room(out, 1.2, 0.4, 2500)


def s_cycle():
    seconds = 3.4
    out = silence(seconds)
    place(out, serpent_hiss(1.0, 0.3), 0)
    place(out, dead_choir([130.8, 164.8, 196.0, 261.6], 2.6, 'ah', 0.5), 0.3)
    for i, f in enumerate((65.4, 98.0, 130.8)):
        place(out, toll(f, 1.6, 0.4), 0.6 + i * 0.6)
    return room(out, 2.6, 0.5, 3000)


def s_cycle_return():
    seconds = 2.4
    out = silence(seconds)
    place(out, creak(0.8, 20, 50) * swell(0.8, 0.5) * 0.4, 0)                       # the Door at the caster's feet
    place(out, reverse(toll(65.4, 1.2, 0.5)), 0.2)
    place(out, kit.voice(196.0, 0.5, 'ah', 3, 0.02, 0.5) * swell(0.5, 0.6) * 0.35, 1.4)   # a gasp of breath
    place(out, chime(784.0, 1.0, 0.5) * 0.3, 1.4)
    return room(out, 2.0, 0.45, 3500)


# =====================================================================================================
# Pallor, the Legion and the passives
# =====================================================================================================

def s_pallor():
    seconds = 1.2
    out = silence(seconds)
    place(out, shimmer(0.8, 1500, 5000, False) * 0.35, 0)
    place(out, cold_breath(0.6, False, 0.3), 0.1)
    return room(out, 1.1, 0.4, 2500)


def s_pallor_dead():
    seconds = 1.6
    out = silence(seconds)
    place(out, lowpass(noise(0.6), 300) * swell(0.6) * 0.8, 0)                    # a muffled world
    place(out, thump(38, 0.8, 0.5, 0.25) * 0.9, 0.1)
    place(out, toll(49.0, 1.2, 0.4), 0.1)
    return room(out, 1.4, 0.35, 1200)


def s_legion_join():
    seconds = 1.0
    out = silence(seconds)
    place(out, toll(110.0, 0.8, 0.3), 0)
    place(out, whispers(0.6, 8, 500, 1500) * 0.3, 0.1)
    return room(out, 1.0, 0.4, 2500)


def s_legion_rebel():
    seconds = 1.2
    out = silence(seconds)
    place(out, kit.voice(98.0, 0.7, 'ah', 7, 0.05, 0.4) * swell(0.7, 0.6) * 0.5, 0)   # a snarl
    place(out, bones(0.5, 8, 0.1, 0.5, 0.5), 0.2)
    place(out, sweep(noise(0.4), lambda p: 2000 * 0.3 ** p, 0.6) * swell(0.4) * 0.4, 0.1)
    return room(out, 1.0, 0.35, 2500)


def s_hunted_chime():
    seconds = 1.4
    out = silence(seconds)
    place(out, chime(1244.5, 1.0, 0.5) * 0.4, 0)
    place(out, chime(880.0, 1.0, 0.5) * 0.3, 0.2)
    place(out, cold_breath(0.4, True, 0.15), 0.1)
    return room(out, 1.2, 0.45, 4000)


def s_undying():
    seconds = 1.8
    out = silence(seconds)
    place(out, thump(50, 0.4, 0.5, 0.12) * 0.9, 0)                                  # the killing blow lands
    place(out, heartbeat(0.9, 44) * 0.8, 0.25)
    place(out, toll(73.4, 1.2, 0.4), 0.25)
    place(out, kit.voice(165.0, 0.4, 'ah', 3, 0.02, 0.6) * swell(0.4) * 0.3, 1.1)
    return room(out, 1.6, 0.4, 2500)


SOUNDS = {name[2:]: [fn] for name, fn in list(globals().items()) if name.startswith('s_') and callable(fn)}

SUBTITLES = {
    'spirit_vision': 'The spirit world comes into view', 'spirit_vision_end': 'The spirit world fades',
    'eye_of_death': 'Eyes turn colorless', 'death_read': 'Death reads someone',
    'spirits_answer': 'Spirits answer', 'spirit_grasp': 'Spirit hands seize', 'spirit_fade': 'A spirit dissolves',
    'illusory_eye': 'An Illusory Eye opens', 'eye_chime': 'Something enters the Eye\'s sight',
    'frost_shadow': 'A frost spirit rises', 'frost_scythe': 'A frost scythe sweeps', 'frost_end': 'Frost shatters',
    'earth_spirit': 'The earth softens', 'swamp_drag': 'Something is dragged under', 'lake': 'A foggy lake spreads',
    'lake_ripple': 'Ripples spread', 'pale_girl': 'A pale girl clings', 'pale_girl_end': 'The pale girl lets go',
    'resurrection': 'The dead climb back up', 'rise': 'A corpse rises', 'chant': 'The Language of the Dead is spoken',
    'spirit_pulled': 'A spirit is pulled out', 'spirit_swap': 'Spirits swap', 'withering_wind': 'A withering wind blows',
    'crumble': 'Something crumbles like snow', 'door_mark': 'The Door\'s mark glows',
    'door_slam': 'The Door to the Underworld opens', 'door_suction': 'The Underworld pulls',
    'arms_reach': 'Arms reach out of the Door', 'pulled_in': 'Someone is pulled behind the Door',
    'spat_out': 'Someone is spat back out', 'door_close': 'The Door closes', 'internal_stow': 'Servants are drawn in',
    'internal_unleash': 'Servants step out', 'death_envoy': 'An illusory arm reaches',
    'envoy_extract': 'A Spirit Body is extracted', 'sealing': 'The Underworld seals someone',
    'spirit_step': 'Someone steps through the Spirit World', 'zombie_disguise': 'A zombie\'s guise is worn',
    'spirit_body': 'A body turns half spirit', 'spirit_body_end': 'A body returns to flesh',
    'reincarnation': 'A second life waits', 'die_and_rise': 'Someone dies and rises',
    'serpent_form': 'A Feathered Serpent coils', 'serpent_hiss': 'A serpent hisses', 'serpent_end': 'The serpent fades',
    'ferrymans_gaze': 'Bottomless eyes open', 'gaze_met': 'Someone meets Death\'s eyes',
    'hand_left': 'Death comes closer', 'hand_right': 'Death is reversed', 'claimed': 'Death claims someone',
    'styx_boat': 'A pale boat slides out', 'styx_crossing': 'The Styx is crossed', 'styx_pool': 'Black water pools',
    'absolute_death': 'All vitality is stripped', 'nation_of_the_dead': 'A Nation of the Dead rises',
    'nation_end': 'The Nation of the Dead fades', 'pale_flame': 'Pale-white flame is spat',
    'pale_fire': 'Pale fire burns', 'king_of_the_dead': 'The King of the Dead calls',
    'death_knight': 'A Death Knight climbs out', 'styx_servant': 'A Styx Servant answers',
    'decree_warn': 'A pale line forms', 'decree': 'A Death Decree is spoken', 'pale_world': 'Color dies',
    'pale_world_end': 'Color returns', 'soul_control': 'A soul is taken', 'feather_seal_draw': 'A Feather Seal is drawn',
    'feather_seal_fuse': 'A Feather Seal fuses', 'pale_death': 'Everything borrowed ends',
    'eternal_sleep': 'Someone falls into Eternal Sleep', 'endpoint': 'The Endpoint opens',
    'endpoint_rise': 'The dead rise at the Endpoint', 'cycle': 'A Cycle of Reincarnation opens',
    'cycle_return': 'Someone returns through the Door', 'pallor': 'Color drains', 'pallor_dead': 'Color dies',
    'legion_join': 'A servant joins the Legion', 'legion_rebel': 'A servant rebels',
    'hunted_chime': 'A chime warns of a hunter', 'undying': 'Death is refused',
}


def main(assets, wav_dir=None):
    folder = os.path.join(assets, 'sounds/pale_emperor')
    os.makedirs(folder, exist_ok=True)
    events = {}
    sounds_json = os.path.join(assets, 'sounds.json')
    if os.path.exists(sounds_json):
        with open(sounds_json) as f:
            events = json.load(f)
    missing = set(SOUNDS) - set(SUBTITLES)
    if missing:
        raise ValueError(f'no subtitle for: {sorted(missing)}')
    written = []
    for name, makers in SOUNDS.items():
        files = []
        for i, make in enumerate(makers):
            file = name if len(makers) == 1 else f'{name}_{i + 1}'
            samples = finish(make())
            kit.encode(samples, os.path.join(folder, file + '.ogg'))
            if wav_dir:
                os.makedirs(wav_dir, exist_ok=True)
                kit.write_wav(samples, os.path.join(wav_dir, file + '.wav'))
            files.append({'name': f'circle_of_inevitability:pale_emperor/{file}'})
            written.append(f'sounds/pale_emperor/{file}.ogg  {len(samples) / SR:.2f} s')
        events['pale_emperor.' + name] = {
            'subtitle': f'subtitles.circle_of_inevitability.pale_emperor.{name}',
            'sounds': files,
        }
    with open(sounds_json, 'w') as f:
        json.dump(events, f, indent=2)
    lang_path = os.path.join(assets, 'lang/en_us.json')                # the subtitles
    if os.path.exists(lang_path):
        with open(lang_path, encoding='utf-8') as f:
            lang = json.load(f)
        for name, text in SUBTITLES.items():
            lang[f'subtitles.circle_of_inevitability.pale_emperor.{name}'] = text
        with open(lang_path, 'w', encoding='utf-8') as f:
            f.write(json.dumps(lang, indent=2, ensure_ascii=False) + '\n')
    return written


if __name__ == '__main__':
    args = sys.argv[1:]
    wav = None
    if '--wav' in args:
        wav = args[args.index('--wav') + 1]
        args = args[:args.index('--wav')]
    for line in main(args[0], wav):
        print(line)
