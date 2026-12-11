"""Synthesizes the Angel Of Redemption (Circle of Inevitability pathway) sounds and writes sounds.json.

python3 tools/model_gen/eternal_aeon/sounds.py src/main/resources/assets/circle_of_inevitability [--wav dir] [--only a,b]

Every sound is built from scratch (sine partials, filtered noise, formant choirs, a synthetic room), so nothing here is
copied from anywhere. The building blocks come from the other pathways' sound files (loaded through
../pale_emperor/sounds.py: tone, bell, choir, room, thump, creak, drone, clank, harp, whispers, rustle, scratch, chime,
music_box, whoosh, shimmer, crackle, boom, toll, chains, stone_grind, cold_breath, suction, spirit_moan...); this file
adds the pathway's own: a bronze bell tuned to D, prayer beads, bare-foot stamps, a hand drum, ankle bells, the monks'
chant, the River of Fate's glassy water, dry black thorns, a holy choir and a wax seal.

The pathway's palette: its bell is bronze on D (73.4 / 146.8 / 293.7 Hz), chimes use D minor pentatonic (D F G A C),
holy light turns the chord major (F sharp). Dances are stamps, a hand drum and ankle bells; rites a low chant on D2 with
a small hand bell; fate is flowing water with glassy partials; loops are sounds played BACKWARDS (time running back);
contracts are quill, paper and wax; endurance is stone pressure, creaks, heartbeats and booms. Rooms are a stone hall.

This file holds keys 1-3 (Dance, Ritual Spells, Contract Book), the beads, burdens and the mobs' bolt; keys 4-7 (and
the passives) are in sounds_fate.py, which this file merges in and writes together. Needs numpy, scipy and ffmpeg
(with libvorbis).

The .ogg files go to sounds/eternal_aeon/ (the pathway's old name, kept for asset folders), mono 44.1 kHz (Minecraft
only places mono sounds in the world), and each one gets an event "eternal_aeon.<name>" in sounds.json and a subtitle
in lang/en_us.json. The same names are in sounds/ModSounds.java (the ANGEL_OF_REDEMPTION map,
ModSounds.angelOfRedemption("name")): a new sound here needs its name added there too.

To change one: edit its function, run this again (--only name,name to redo just those), press F3+T in game.
--wav dir also writes .wav copies there, to listen to them outside the game. In game: /angelofredemptionfx sound <name>.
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


pale = _load('pale_emperor_sounds', os.path.join(_here, '..', 'pale_emperor', 'sounds.py'))
sky, kit, scholar, work = pale.sky, pale.kit, pale.scholar, pale.work

SR = kit.SR
RNG = np.random.default_rng(2401)
silence, noise, place, env_adsr, decay, fade = kit.silence, kit.noise, kit.place, kit.env_adsr, kit.decay, kit.fade
lowpass, highpass, bandpass, sweep, tone, glide = kit.lowpass, kit.highpass, kit.bandpass, kit.sweep, kit.tone, kit.glide
bell, choir, room, thump, finish, t_axis = kit.bell, kit.choir, kit.room, kit.thump, kit.finish, kit.t_axis
sparkle, drone, creak, bubbles, clank, harp = kit.sparkle, kit.drone, kit.creak, kit.bubbles, kit.clank, kit.harp
heartbeat, glass_shards, voice = kit.heartbeat, kit.glass_shards, kit.voice
whoosh, shimmer, crackle, reverse = scholar.whoosh, scholar.shimmer, scholar.crackle, scholar.reverse
rustle, whispers, scratch, music_box = scholar.rustle, scholar.whispers, scholar.scratch, scholar.music_box
boom, hiss, strings = work.boom, work.hiss, work.strings
void_breath, rumble, arc = sky.void_breath, sky.rumble, sky.arc
swell, chains, stone_grind, cold_breath = pale.swell, pale.chains, pale.stone_grind, pale.cold_breath
suction, spirit_moan, dead_choir, black_water = pale.suction, pale.spirit_moan, pale.dead_choir, pale.black_water

# The pathway's notes: D, and D minor pentatonic over it (F sharp only for holy light).
D2, D3, D4, D5, D6 = 73.42, 146.83, 293.66, 587.33, 1174.66
F3, A3 = 174.61, 220.00
F4, FS4, G4, A4, C5 = 349.23, 369.99, 392.00, 440.00, 523.25
F5, G5, A5, C6 = 698.46, 783.99, 880.00, 1046.50
PENTA = [D4, F4, G4, A4, C5, D5, F5, G5, A5, C6, D6]
EB4 = 311.13                                                          # the wrong note, a semitone over D


def n_of(seconds):
    return int(seconds * SR)


def rnd(lo, hi):
    return float(RNG.uniform(lo, hi))


# =====================================================================================================
# The pathway's own building blocks
# =====================================================================================================

def ring_out(x, seconds=None):
    """Lets a ringing sound die away over the end of its buffer (the last third) instead of stopping dead with a click."""
    n = len(x)
    m = min(n, n_of(seconds) if seconds else n // 3)
    out = x.copy()
    out[n - m:] *= np.cos(np.linspace(0, np.pi / 2, m)) ** 2
    return out


def chime(freq, seconds=1.2, bright=0.8):
    """A small clear chime (the scholar's), ringing out at its end."""
    return ring_out(scholar.chime(freq, seconds, bright))


def toll(freq=D2, seconds=3.0, level=1.0):
    """A deep, slow funeral toll (the Pale Emperor's), ringing out at its end."""
    return ring_out(pale.toll(freq, seconds, level))


def bronze(freq=D3, seconds=2.4, level=1.0, bright=0.7):
    """The pathway's bell: bronze, tuned to D, a hum under it after the strike."""
    n = n_of(seconds)
    out = bell(freq, seconds, bright, (0.5, 1.0, 1.2, 1.5, 2.0, 2.52, 3.0, 4.1), 2.8)
    out += tone(freq * 0.5, seconds) * decay(n, seconds / 3) * 0.2
    place(out, bandpass(noise(0.015), 1800, 7000) * decay(n_of(0.015), 0.003) * 0.25, 0)
    return ring_out(out * level)


def bead_click(level=1.0):
    """A prayer bead knocking on the next one: a dry wooden click with a tiny hollow ring."""
    d = 0.09
    n = n_of(d)
    f = rnd(1700, 2300)
    click = (tone(f, d) + 0.5 * tone(f * 2.3, d)) * decay(n, 0.01)
    click += bandpass(noise(d), 2500, 7000) * decay(n, 0.003) * 0.6
    click += tone(rnd(420, 520), d) * decay(n, 0.02) * 0.4                # the hollow of the bead
    return click * level


def stamp(level=1.0):
    """A bare foot stamping on stone: a soft low thud and the slap of skin."""
    out = thump(rnd(70, 90), 0.25, 0.6, 0.06)
    place(out, bandpass(noise(0.04), 600, 3000) * decay(n_of(0.04), 0.008) * 0.6, 0)
    return out * level


def hand_drum(freq=170.0, level=1.0):
    """A frame drum struck by hand: a round boom and the slap of the skin."""
    d = 0.45
    out = thump(freq, d, 0.85, 0.09) + tone(freq * 1.6, d) * decay(n_of(d), 0.04) * 0.3
    place(out, bandpass(noise(0.03), 900, 4000) * decay(n_of(0.03), 0.006) * 0.5, 0)
    return out * level


def ankle_bells(seconds, count=8, start=0.0, end=None, level=1.0):
    """The dancers' ankle bells: tiny jingles between 2 and 6 kHz, in little clusters."""
    out = silence(seconds)
    end = seconds if end is None else end
    for _ in range(count):
        at = rnd(start, max(start, end - 0.15))
        for k in range(int(RNG.integers(2, 5))):
            f = rnd(2000, 6000)
            d = rnd(0.06, 0.16)
            ping = (tone(f, d) + 0.4 * tone(f * 1.48, d)) * decay(n_of(d), d / 4)
            place(out, ping * rnd(0.2, 0.7) * level, at + k * rnd(0.008, 0.025))
    return out


def monk(seconds, freq=D2, vowel='oh', level=1.0):
    """The monks: a low chant held on one note, dark and breathy."""
    c = choir([freq, freq * 2], seconds, vowel, 2, min(0.25, seconds / 4), min(0.5, seconds / 3), breath=0.06)
    return lowpass(c, 1400) * level


def hand_bell(freq=D5, seconds=1.0, level=1.0):
    """The small bell rung in a rite."""
    return ring_out(bell(freq, seconds, 0.9, (1.0, 2.0, 2.4, 3.0, 4.2, 5.4), 1.0) * level)


def river(seconds, level=1.0, bright=2200):
    """The River of Fate: water flowing, with glassy partials glinting in it."""
    n = n_of(seconds)
    flow = bandpass(noise(seconds), 300, bright) * (0.7 + 0.3 * np.sin(2 * np.pi * 1.3 * t_axis(seconds) + rnd(0, 6)))
    flow += bubbles(seconds, int(seconds * 10), 400, 1500, 0.05) * 0.5
    glints = silence(seconds)
    for _ in range(int(seconds * 7)):
        f = float(RNG.choice(PENTA)) * float(RNG.choice([2, 4]))
        d = rnd(0.15, 0.4)
        place(glints, tone(f, d) * np.sin(np.linspace(0, np.pi, n_of(d))) ** 2 * rnd(0.05, 0.18), rnd(0, max(0.0, seconds - d)))
    return (flow * 0.8 + glints) * env_adsr(n, min(0.25, seconds / 4), 0.1, 0, min(0.5, seconds / 3), 0.9) * level


def glass_hum(seconds, freq=D4, level=1.0, rise=0.0):
    """A glassy hum, like a rubbed glass rim: pure partials beating a little. 'rise' glides it by that many octaves."""
    f = glide(freq, freq * 2 ** rise, seconds) if rise else freq
    out = tone(f, seconds) + 0.5 * tone(f * 2.003, seconds) + 0.2 * tone(f * 3.01, seconds)
    return out * (0.8 + 0.2 * np.sin(2 * np.pi * 3.1 * t_axis(seconds))) * level


def thorn_rattle(seconds, count=12, start=0.0, end=None, level=1.0):
    """Dry black thorns: brittle little rattles, like dead briars stirred."""
    out = silence(seconds)
    end = seconds if end is None else end
    for _ in range(count):
        d = rnd(0.02, 0.07)
        f = rnd(900, 2400)
        r = (bandpass(noise(d), f * 0.7, f * 1.4) + 0.4 * tone(f, d)) * decay(n_of(d), d / 3)
        place(out, r * rnd(0.3, 1.0) * level, rnd(start, max(start, end - d)))
    return out


def holy_choir(notes, seconds, level=1.0):
    """Holy light: a bright choir on 'ah' with a shimmer over it."""
    c = choir(notes, seconds, 'ah', 3, min(0.5, seconds / 3), min(1.0, seconds / 2.5))
    return (c + shimmer(seconds, 3000, 9000, True) * 0.12) * level


def wax_seal(level=1.0):
    """A wax seal pressed on: a soft thick squish and a dull wooden stamp."""
    out = silence(0.4)
    place(out, thump(110, 0.25, 0.7, 0.05) * 0.9, 0)
    place(out, lowpass(noise(0.12), 900) * decay(n_of(0.12), 0.04) * 0.5, 0.01)
    return out * level


def growl(seconds, freq=70.0, level=1.0):
    """Something low and unwelcome growling: a throaty rumble that rattles."""
    n = n_of(seconds)
    body = tone(glide(freq * 1.1, freq * 0.85, seconds), seconds) + 0.5 * tone(glide(freq * 2.2, freq * 1.7, seconds), seconds)
    rattle = 1 + 0.7 * np.sin(2 * np.pi * 27 * t_axis(seconds))
    rough = lowpass(noise(seconds), 400) * 0.6
    return lowpass((body + rough) * rattle, 700) * env_adsr(n, 0.08, 0.1, 0, seconds * 0.5, 0.9) * level


def sour_fall(freq, seconds=1.0, level=1.0):
    """A chime that sours: two notes a tritone apart, both sinking."""
    n = n_of(seconds)
    out = np.zeros(n)
    for f, a in ((freq, 1.0), (freq * 1.414, 0.6)):
        g = glide(f, f * 0.84, seconds, 0.6)
        out += a * (tone(g, seconds) + 0.35 * tone(g * 2.4, seconds)) * decay(n, seconds / 3)
    return ring_out(out * level)


# =====================================================================================================
# Beginning, Process, End: the beads
# =====================================================================================================

def s_bead():
    out = silence(0.35)
    place(out, bead_click(), 0)
    place(out, chime(D6, 0.3, 0.5) * 0.08, 0.005)
    return room(out, 0.5, 0.2, 5000)


def s_the_end():
    seconds = 1.8
    out = silence(seconds)
    for i in range(3):
        place(out, bead_click(0.8 + 0.1 * i), i * 0.09)
    place(out, bronze(D4, 1.5, 0.9, 0.9), 0.3)
    place(out, bronze(D5, 1.2, 0.35, 1.0), 0.3)
    place(out, thorn_rattle(1.0, 14, 0.0, 0.6) * 0.35, 0.32)
    place(out, shimmer(1.0, 4000, 9000, False) * 0.08, 0.3)
    return room(out, 1.4, 0.35, 4500)


# =====================================================================================================
# Key 1: the Dance
# =====================================================================================================

def s_summoning_dance():
    seconds = 2.6
    out = silence(seconds)
    for at in (0.0, 0.42, 0.84, 1.18, 1.38):
        place(out, stamp(0.9), at)
        place(out, ankle_bells(0.3, 2, 0, 0.08) * 0.8, at + 0.01)
    for at in (0.21, 0.63, 1.05, 1.6):
        place(out, hand_drum(rnd(160, 190), 0.6), at)
    place(out, cold_breath(0.7, True) * 0.25, 1.75)                     # the dancer draws breath: something is called
    place(out, glass_hum(0.8, D5, 0.06, 0.1) * swell(0.8), 1.75)
    return room(out, 1.4, 0.35, 3500)


def s_possession():
    seconds = 2.0
    out = silence(seconds)
    place(out, suction(0.7) * 0.5, 0)                                    # the spirit rushes in
    place(out, dead_choir([D3, A3, F4], 1.3, 'oo', 0.5), 0.45)
    place(out, heartbeat(0.9, 55) * 0.9, 0.7)
    return room(out, 1.6, 0.4, 3000)


def s_expel():
    seconds = 1.5
    out = silence(seconds)
    place(out, whoosh(0.7, 300, 2400, 0.25) * 0.5, 0)                   # it leaves, outward
    place(out, cold_breath(0.9, False) * 0.3, 0.05)
    c = dead_choir([D3, A3, F4], 1.2, 'oo', 0.4) * np.linspace(1, 0, n_of(1.2)) ** 1.5
    place(out, c, 0.0)
    return room(out, 1.4, 0.4, 3000)


def s_borrowed_power():
    seconds = 0.8
    out = silence(seconds)
    place(out, whoosh(0.4, 600, 3500, 0.3) * 0.5, 0)
    place(out, spirit_moan(0.6, 330, 0.3), 0.05)
    place(out, sparkle(0.5, 6, 3000, 8000) * 0.15, 0.02)
    return room(out, 0.8, 0.3, 4000)


def s_unwanted_guest():
    seconds = 1.7
    out = silence(seconds)
    place(out, pale.serpent_hiss(0.9) * 0.35, 0)
    place(out, growl(1.2, 62, 0.9), 0.15)
    place(out, bronze(D4, 1.3, 0.35, 0.8) + bronze(EB4, 1.3, 0.3, 0.8), 0.35)   # the wrong note
    return room(out, 1.5, 0.4, 2800)


def s_enigmatic_dance():
    seconds = 2.6
    out = silence(seconds)
    for at in (0.0, 0.8, 1.6):
        place(out, hand_drum(140, 0.8), at)
    place(out, thorn_rattle(2.4, 22) * 0.4, 0.1)
    place(out, chime(D4, 1.6, 0.6) * 0.25 + chime(F4, 1.6, 0.6) * 0.2, 0.4)   # a minor bell
    place(out, drone(seconds, D2, (1, 2, 3), 0.3) * swell(seconds, 0.6) * 0.12, 0)
    return room(out, 1.6, 0.4, 3000)


def s_altar_prayer():
    seconds = 1.7
    out = silence(seconds)
    place(out, choir([D3, F3, A3], 1.4, 'oh', 2, 0.5, 0.8) * 0.5, 0)
    place(out, bronze(D4, 1.4, 0.5, 0.7), 0.25)
    return room(out, 1.8, 0.45, 3500)


def s_spirit_wall():
    seconds = 2.1
    out = silence(seconds)
    place(out, glass_hum(2.0, D4, 0.5, 0.08) * swell(2.0, 0.6), 0)
    for i, f in enumerate((D5, F5, G5, A5, C6, D6)):
        place(out, chime(f, 1.0, 0.7) * 0.18, 0.3 + i * 0.12)
    return room(out, 1.6, 0.4, 5000)


def s_spirit_wall_end():
    seconds = 1.1
    out = glass_hum(seconds, D5, 0.6, -1.0) * np.linspace(1, 0, n_of(seconds)) ** 1.2
    return room(out, 1.2, 0.35, 4500)


def s_spirit_repelled():
    seconds = 0.6
    out = silence(seconds)
    place(out, thump(120, 0.3, 0.7, 0.06) * 0.7, 0)
    place(out, chime(D5, 0.5, 0.9) * 0.4, 0)
    place(out, arc(0.2) * 0.25, 0.01)
    return room(out, 0.7, 0.3, 5000)


def s_memory_dance():
    seconds = 2.3
    out = silence(seconds)
    place(out, music_box([D5, F5, A5], 0.32, 1.4) * 0.5, 0)
    place(out, reverse(music_box([G5, F5, D5], 0.32, 1.4)) * 0.4, 0.85)   # the tune running back
    place(out, whispers(2.0, 16, 900, 2600) * 0.1, 0.2)
    return room(out, 1.8, 0.45, 4000)


def s_memory_glimpse():
    seconds = 1.6
    out = silence(seconds)
    place(out, shimmer(0.6, 3000, 9000, False) * 0.3, 0)                 # a flash
    place(out, sparkle(0.5, 8, 4000, 9000) * 0.2, 0)
    distant = bandpass(voice(220, 0.9, 'oh', 4.5, 0.01, 0.1), 350, 2400) * swell(0.9, 0.8)
    place(out, distant * 0.4, 0.3)
    return room(out, 2.0, 0.55, 2500)


def s_rhythm_step():
    seconds = 0.5
    out = silence(seconds)
    place(out, whoosh(0.25, 800, 4000, 0.4) * 0.35, 0)                   # the cloth
    place(out, thump(150, 0.12, 0.7, 0.03) * 0.6, 0.15)                 # the heel
    place(out, bandpass(noise(0.02), 1500, 5000) * decay(n_of(0.02), 0.004) * 0.4, 0.15)
    place(out, ankle_bells(0.3, 1, 0, 0.05) * 0.6, 0.16)
    return room(out, 0.6, 0.25, 4000)


def s_dance_beat():
    seconds = 0.45
    out = silence(seconds)
    place(out, hand_drum(170, 1.0), 0)
    place(out, ankle_bells(0.3, 2, 0, 0.05) * 0.5, 0.005)
    return room(out, 0.6, 0.25, 3500)


# =====================================================================================================
# Key 2: Ritual Spells
# =====================================================================================================

def s_read_luck():
    seconds = 1.7
    out = silence(seconds)
    for i in range(5):                                                    # coins and beads
        place(out, clank(rnd(2600, 4200)) * 0.12, rnd(0, 0.4))
        place(out, bead_click(0.4), rnd(0, 0.4))
    for i, f in enumerate((D5, F5, A5, D6)):                              # a soft rising arpeggio
        place(out, chime(f, 1.0, 0.6) * 0.3, 0.25 + i * 0.13)
    place(out, shimmer(1.0, 3000, 8000, True) * 0.06, 0.3)
    return room(out, 1.5, 0.4, 4500)


def s_prophecy_spell():
    seconds = 1.6
    out = silence(seconds)
    gurgle = bubbles(0.8, 28, 180, 700, 0.06) + lowpass(noise(0.8), 500) * swell(0.8) * 0.3
    place(out, gurgle * 0.8, 0)
    exhale = bandpass(cold_breath(0.8, False), 300, 1500)
    place(out, exhale * 0.6, 0.7)
    return room(out, 1.5, 0.4, 2500)


def s_prophecy_answer():
    seconds = 1.6
    out = silence(seconds)
    t = 0.0
    while t < 1.0:                                                        # hollow syllables of the dead
        d = rnd(0.15, 0.3)
        syl = voice(rnd(105, 135), d, str(RNG.choice(['oh', 'oo', 'ah'])), 3.0, 0.01, 0.12) * np.sin(np.linspace(0, np.pi, n_of(d))) ** 1.5
        place(out, bandpass(syl, 200, 1600) * rnd(0.5, 1.0), t)
        t += d + rnd(0.02, 0.08)
    place(out, whispers(1.2, 10, 500, 1400) * 0.15, 0)
    return room(out, 2.2, 0.55, 2500)


def s_misfortune_gift():
    seconds = 1.6
    out = silence(seconds)
    place(out, thump(48, 0.6, 0.6, 0.2) * 1.0, 0)
    groan = (tone(glide(D2, D2 * 0.94, 1.1), 1.1) + 0.5 * tone(glide(D3 * 1.01, D3 * 0.93, 1.1), 1.1)) * swell(1.1, 0.7)
    place(out, lowpass(groan, 600) * 0.5 + creak(1.1, 15, 35) * 0.3, 0.1)
    drip = tone(glide(900, 1700, 0.06, 0.7), 0.06) * decay(n_of(0.06), 0.02)   # sticky drip
    place(out, drip * 0.4, 1.15)
    return room(out, 1.4, 0.4, 2500)


def s_misfortune_taken():
    seconds = 1.1
    out = silence(seconds)
    place(out, sour_fall(A5, 1.0, 0.5), 0)
    place(out, creak(0.6, 20, 50) * 0.3, 0.25)
    return room(out, 1.2, 0.35, 3500)


def s_animal_hide():
    seconds = 1.3
    out = silence(seconds)
    stretch = creak(0.7, 30, 80) * 0.5 + bandpass(noise(0.7), 300, 1500) * swell(0.7) * 0.3   # leather stretching
    place(out, stretch, 0)
    place(out, rustle(1.0, 8) * 0.5, 0.05)
    grunt = lowpass(voice(105, 0.35, 'oh', 2.0, 0.01, 0.2), 900) * np.sin(np.linspace(0, np.pi, n_of(0.35))) ** 0.8
    place(out, grunt * 0.6, 0.72)
    return room(out, 0.9, 0.3, 3000)


def s_animal_hide_end():
    seconds = 0.8
    out = silence(seconds)
    place(out, rustle(0.6, 6) * 0.6, 0)
    pop = tone(glide(520, 240, 0.08), 0.08) * decay(n_of(0.08), 0.02)
    place(pop, lowpass(noise(0.01), 2000) * 0.4, 0)
    place(out, pop * 0.7, 0.5)
    return room(out, 0.7, 0.25, 3500)


def s_substitution():
    seconds = 2.1
    out = silence(seconds)
    n = n_of(1.1)
    two = tone(glide(D4 * 0.89, D4, 1.1, 0.7), 1.1) + tone(glide(D4 * 1.12, D4, 1.1, 0.7), 1.1)   # two lives, one note
    place(out, two * env_adsr(n, 0.2, 0.1, 0, 0.3, 0.9) * 0.35, 0)
    place(out, chime(D5, 1.0, 0.5) * 0.25, 1.0)
    place(out, clank(2900) * 0.3, 1.1)                                    # a coin dropped
    place(out, clank(3000) * 0.12, 1.25)
    return room(out, 1.4, 0.4, 4000)


def s_rite_chant():
    seconds = 1.1
    out = silence(seconds)
    syl = monk(0.95, D2, 'oh') * env_adsr(n_of(0.95), 0.12, 0.1, 0, 0.35, 0.9)
    place(out, syl, 0)
    place(out, hand_bell(D5, 0.9) * 0.3, 0.04)
    return room(out, 1.4, 0.4, 3000)


def s_exorcism():
    seconds = 2.2
    out = silence(seconds)
    place(out, boom(1.2, 50, 0.6) * 0.6, 0)
    place(out, holy_choir([D4, FS4, A4, D5], 1.8, 0.5), 0.05)
    place(out, bronze(D4, 1.8, 0.6, 1.0), 0.05)
    place(out, whoosh(1.6, 300, 3000, 0.2) * 0.5, 0)                    # the wind rushing out
    return room(out, 1.8, 0.4, 5000)


def s_banish():
    seconds = 1.1
    out = silence(seconds)
    n = n_of(0.85)
    g = glide(800, 2400, 0.85, 0.8)
    shriek = (tone(g, 0.85) + 0.4 * tone(g * 1.5, 0.85)) * (1 + 0.3 * np.sin(2 * np.pi * 11 * t_axis(0.85)))
    shriek = bandpass(shriek + sweep(noise(0.85), lambda p: 1200 + 2600 * p, 0.4) * 0.6, 500, 6000)
    place(out, shriek * np.linspace(1, 0, n) ** 1.3 * 0.35, 0)
    place(out, whoosh(0.9, 400, 4000, 0.3) * 0.5, 0)
    return room(out, 1.2, 0.35, 5000)


# =====================================================================================================
# Key 3: the Contract Book
# =====================================================================================================

def s_contract_book():
    seconds = 1.3
    out = silence(seconds)
    place(out, thump(90, 0.2, 0.7, 0.05) * 0.5, 0)                     # the cover
    place(out, creak(0.5, 20, 45) * 0.35, 0.02)                          # leather
    place(out, rustle(0.9, 12, 0.1, 0.9) * 0.8, 0.05)                    # heavy pages
    place(out, drone(seconds, D2, (1, 2), 0.3) * swell(seconds, 0.7) * 0.12, 0)
    return room(out, 1.2, 0.35, 3000)


def s_contract_sign():
    seconds = 2.2
    out = silence(seconds)
    place(out, scratch(1.0, 7) * 0.8, 0)
    place(out, wax_seal(1.0), 1.05)
    place(out, bronze(D3, 1.1, 0.5, 0.6), 1.1)
    return room(out, 1.5, 0.4, 3000)


def s_contract_annul():
    seconds = 1.3
    out = silence(seconds)
    tear = sweep(noise(0.45), lambda p: 1800 + 4500 * p, 0.5) * (0.6 + 0.4 * np.abs(np.sin(2 * np.pi * 23 * t_axis(0.45))))
    place(out, tear * 0.5 + crackle(0.45, 18, 2000, 8000) * 0.3, 0)    # paper tearing
    snap = harp(D4, 0.8) + harp(EB4, 0.8) * 0.8                          # the thread snaps, out of tune
    place(out, snap * 0.5, 0.42)
    place(out, highpass(noise(0.01), 3000) * 0.4, 0.42)
    return room(out, 1.1, 0.35, 4000)


def s_contract_call():
    seconds = 1.1
    out = silence(seconds)
    place(out, whispers(0.7, 10, 800, 3000) * 0.5, 0)
    place(out, thump(70, 0.4, 0.7, 0.12) * 0.8, 0.35)
    place(out, lowpass(tone(180, 0.5) * decay(n_of(0.5), 0.12), 800) * 0.3, 0.36)   # hollow
    return room(out, 1.2, 0.4, 3000)


def s_burden():
    seconds = 1.1
    out = silence(seconds)
    place(out, chains(0.5, 3) * 0.45, 0)
    place(out, heartbeat(0.9, 46) * 1.0, 0.15)
    return room(out, 1.0, 0.3, 2500)


def s_mob_bolt():
    seconds = 0.8
    out = silence(seconds)
    place(out, whoosh(0.6, 500, 3500, 0.35) * 0.6, 0)
    place(out, thorn_rattle(0.6, 10) * 0.35, 0.05)
    place(out, chime(D6, 0.5, 0.8) * 0.2, 0.1)
    return room(out, 0.8, 0.3, 4500)


# =====================================================================================================
# Names, subtitles and the writer
# =====================================================================================================

SOUNDS = {name[2:]: [fn] for name, fn in list(globals().items()) if name.startswith('s_') and callable(fn)}

SUBTITLES = {
    'bead': 'A prayer bead clicks', 'the_end': 'The third bead: the End',
    'summoning_dance': 'A summoning dance', 'possession': 'A spirit enters', 'expel': 'A spirit leaves',
    'borrowed_power': 'A borrowed power flares', 'unwanted_guest': 'Something unwanted answers',
    'enigmatic_dance': 'An enigmatic dance', 'altar_prayer': 'A dance as prayer', 'spirit_wall': 'A spirit wall rises',
    'spirit_wall_end': 'A spirit wall fades', 'spirit_repelled': 'A spirit is turned back',
    'memory_dance': 'A memory is danced up', 'memory_glimpse': 'A memory shows', 'rhythm_step': 'A dancer sidesteps',
    'dance_beat': 'A dance beat', 'read_luck': 'Fortunes are read', 'prophecy_spell': 'The dead are made to speak',
    'prophecy_answer': 'The dead answer', 'misfortune_gift': 'Bad luck is prayed into a gift',
    'misfortune_taken': 'A cursed gift is taken', 'animal_hide': 'A hide is pulled on', 'animal_hide_end': 'A hide is shed',
    'substitution': 'Two lives are bound', 'rite_chant': 'A rite is chanted', 'exorcism': 'An exorcism',
    'banish': 'A spirit is banished', 'contract_book': 'The Contract Book opens', 'contract_sign': 'A contract is signed',
    'contract_annul': 'A contract is torn', 'contract_call': 'A contract answers', 'burden': 'A burden weighs',
    'mob_bolt': 'A bolt of fate',
}


def all_sounds():
    """Part 1 (here) and part 2 (sounds_fate.py), together."""
    fate = _load('eternal_aeon_sounds_fate', os.path.join(_here, 'sounds_fate.py'))
    sounds, subtitles = dict(SOUNDS), dict(SUBTITLES)
    sounds.update(fate.SOUNDS)
    subtitles.update(fate.SUBTITLES)
    return sounds, subtitles


def main(assets, wav_dir=None, only=None):
    sounds, subtitles = all_sounds()
    missing = sorted(set(sounds) - set(subtitles))
    if missing:
        raise SystemExit('No subtitle for: ' + ', '.join(missing))
    folder = os.path.join(assets, 'sounds/eternal_aeon')
    os.makedirs(folder, exist_ok=True)
    events = {}
    sounds_json = os.path.join(assets, 'sounds.json')
    if os.path.exists(sounds_json):
        with open(sounds_json) as f:
            events = json.load(f)
    for name, makers in sounds.items():
        files = []
        for i, make in enumerate(makers):
            file = name if len(makers) == 1 else f'{name}_{i + 1}'
            files.append({'name': f'circle_of_inevitability:eternal_aeon/{file}'})
            if only and name not in only:
                continue
            samples = finish(make())
            kit.encode(samples, os.path.join(folder, file + '.ogg'))
            if wav_dir:
                os.makedirs(wav_dir, exist_ok=True)
                kit.write_wav(samples, os.path.join(wav_dir, file + '.wav'))
            print(f'sounds/eternal_aeon/{file}.ogg  {len(samples) / SR:.2f} s')
        events['eternal_aeon.' + name] = {
            'subtitle': f'subtitles.circle_of_inevitability.eternal_aeon.{name}',
            'sounds': files,
        }
    with open(sounds_json, 'w') as f:
        json.dump(events, f, indent=2)
    lang_path = os.path.join(assets, 'lang/en_us.json')                # the subtitles
    if os.path.exists(lang_path):
        with open(lang_path, encoding='utf-8') as f:
            lang = json.load(f)
        for name, text in subtitles.items():
            lang[f'subtitles.circle_of_inevitability.eternal_aeon.{name}'] = text
        with open(lang_path, 'w', encoding='utf-8') as f:
            f.write(json.dumps(lang, indent=2, ensure_ascii=False) + '\n')
    return events


if __name__ == '__main__':
    args = sys.argv[1:]
    wav, only = None, None
    if '--wav' in args:
        i = args.index('--wav')
        wav = args[i + 1]
        args = args[:i] + args[i + 2:]
    if '--only' in args:
        i = args.index('--only')
        only = set(args[i + 1].split(','))
        args = args[:i] + args[i + 2:]
    main(args[0], wav, only)
