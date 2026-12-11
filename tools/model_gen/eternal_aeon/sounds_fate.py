"""The Angel Of Redemption's sounds, part 2: keys 4-7 (Endurance and the Mythical Form, Fate, the Circle, Past /
Present / Future) and the passives (Redemption Instinct, Inevitability).

Not run by itself: tools/model_gen/eternal_aeon/sounds.py merges these SOUNDS and SUBTITLES with its own and writes
them all (python3 tools/model_gen/eternal_aeon/sounds.py <assets> [--wav dir] [--only a,b]). The building blocks and
the pathway's notes (the bronze bell on D, beads, the River's glassy water, thorns, the holy choir...) come from there;
this file adds a spinning ring, a warped bell, a bent string and an echo.
"""
import importlib.util
import os

import numpy as np

_here = os.path.dirname(os.path.abspath(__file__))


def _load(name, path):
    spec = importlib.util.spec_from_file_location(name, path)
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


aor = _load('eternal_aeon_sounds', os.path.join(_here, 'sounds.py'))
kit, scholar = aor.kit, aor.scholar

SR = aor.SR
RNG = np.random.default_rng(2402)
silence, noise, place, env_adsr, decay = aor.silence, aor.noise, aor.place, aor.env_adsr, aor.decay
lowpass, highpass, bandpass, sweep, tone, glide = aor.lowpass, aor.highpass, aor.bandpass, aor.sweep, aor.tone, aor.glide
bell, choir, room, thump, t_axis, voice = aor.bell, aor.choir, aor.room, aor.thump, aor.t_axis, aor.voice
sparkle, drone, creak, bubbles, clank, glass_shards = aor.sparkle, aor.drone, aor.creak, aor.bubbles, aor.clank, aor.glass_shards
whoosh, chime, shimmer, crackle, reverse, whispers = aor.whoosh, aor.chime, aor.shimmer, aor.crackle, aor.reverse, aor.whispers
boom, strings, rumble, swell, toll, chains = aor.boom, aor.strings, aor.rumble, aor.swell, aor.toll, aor.chains
stone_grind, river, glass_hum, thorn_rattle, holy_choir = aor.stone_grind, aor.river, aor.glass_hum, aor.thorn_rattle, aor.holy_choir
bronze, tick = aor.bronze, scholar.tick
D2, D3, D4, D5, D6, F3, A3 = aor.D2, aor.D3, aor.D4, aor.D5, aor.D6, aor.F3, aor.A3
F4, FS4, G4, A4, C5, F5, A5, EB4 = aor.F4, aor.FS4, aor.G4, aor.A4, aor.C5, aor.F5, aor.A5, aor.EB4


def n_of(seconds):
    return int(seconds * SR)


def rnd(lo, hi):
    return float(RNG.uniform(lo, hi))


# =====================================================================================================
# Building blocks: a spinning ring, a warped bell, a bent string, an echo
# =====================================================================================================

def whirr(seconds, rate0=28.0, rate1=5.0, level=1.0, stop=False):
    """A ring of light spinning: a band of air beating at a rate that slows from rate0 to rate1 (stop: dying away)."""
    n = n_of(seconds)
    phase = np.cumsum(2 * np.pi * glide(rate0, rate1, seconds, 0.7) / SR)
    band = bandpass(noise(seconds), 500, 2500) * 0.6 + tone(glide(D4 * 1.5, D4, seconds), seconds) * 0.25
    shape = np.linspace(1, 0, n) ** 1.5 if stop else env_adsr(n, 0.1, 0.1, 0, seconds * 0.4, 0.9)
    return band * (0.55 + 0.45 * np.sin(phase)) * shape * level


def warped_bell(freq, seconds, wobble=4.5, depth=0.03, level=1.0):
    """A bell whose pitch wobbles as it rings: misfortune leaned on."""
    n = n_of(seconds)
    bend = 1 + depth * np.sin(2 * np.pi * wobble * t_axis(seconds)) * np.linspace(0.3, 1, n)
    out = np.zeros(n)
    for k, r in enumerate((0.5, 1.0, 1.2, 1.5, 2.0, 2.52, 3.0)):
        out += (1 / (1 + k * 0.6)) * tone(freq * r * bend, seconds, rnd(0, 6.28)) * decay(n, 2.4 / (0.6 + r * 0.5))
    return aor.ring_out(lowpass(out, 2500) * level)


def twang(freq, seconds=1.0, bend=1.06, level=1.0):
    """A plucked string bent out of true as it rings."""
    n = n_of(seconds)
    g = glide(freq, freq * bend, seconds, 0.4)
    out = sum((1 / k) * tone(g * k, seconds) * decay(n, 0.5 / k) for k in range(1, 7))
    place(out, highpass(noise(0.005), 2000) * 0.5, 0)
    return aor.ring_out(out * level)


def echo(x, delay=0.18, feedback=0.45, count=4):
    """The same sound again and again, fainter each time."""
    out = np.concatenate([x, np.zeros(n_of(delay * count))])
    for i in range(1, count + 1):
        place(out, x * feedback ** i, delay * i)
    return out


# =====================================================================================================
# Key 4: Endurance, Mental and Strength Compression, Erupt, the Mythical Creature Form
# =====================================================================================================

def s_endure():
    seconds = 1.1
    out = silence(seconds)
    inhale = bandpass(noise(0.35), 400, 2500) * np.linspace(0, 1, n_of(0.35)) ** 1.5 * 0.35
    place(out, inhale, 0)                                                 # a breath drawn and held
    place(out, thump(46, 0.6, 0.65, 0.2), 0.33)
    place(out, stone_grind(0.5, 0.25), 0.33)
    return room(out, 1.2, 0.35, 2000)


def s_absorb():
    seconds = 0.7
    out = silence(seconds)
    place(out, lowpass(thump(70, 0.3, 0.6, 0.07), 500) * 0.9, 0)
    groan = lowpass(tone(glide(80, 52, 0.5), 0.5) + 0.4 * tone(glide(160, 104, 0.5), 0.5), 500) * swell(0.5, 0.6)
    place(out, groan * 0.5, 0.08)
    return room(out, 0.7, 0.25, 1800)


def s_mental_compression():
    seconds = 1.6
    n = n_of(seconds)
    out = silence(seconds)
    air = sweep(noise(seconds), lambda p: 3200 * (1 - p) + 200, 0.8) * np.linspace(1, 0.2, n) * 0.4   # going muffled
    place(out, air, 0)
    low = lowpass(tone(D2, seconds) + 0.4 * tone(D3, seconds), 400) * np.linspace(0, 1, n) ** 1.5
    place(out, low * 0.6, 0)
    place(out, thump(55, 0.4, 0.7, 0.12) * 0.6, 1.2)                     # pressed down
    return room(out, 1.0, 0.3, 1500)


def s_mental_release():
    seconds = 1.5
    out = silence(seconds)
    place(out, sweep(noise(1.1), lambda p: 600 + 1400 * p, 0.8) * swell(1.1, 0.7) * 0.4, 0)   # a long exhale
    place(out, tone(glide(D2, D3, 1.2, 0.6), 1.2) * np.linspace(0.6, 0, n_of(1.2)) * 0.4, 0)
    place(out, chime(D5, 0.8, 0.4) * 0.12, 0.6)
    return room(out, 1.2, 0.35, 3000)


def s_strength_compression():
    seconds = 2.3
    out = silence(seconds)
    place(out, stone_grind(2.2, 0.6) * np.linspace(0.3, 1, n_of(2.2)), 0)
    place(out, creak(2.0, 15, 50) * 0.3, 0.1)
    for at in (0.0, 0.55, 1.0, 1.35, 1.62, 1.84, 2.02):                 # a heart beating faster and faster
        place(out, thump(52, 0.25, 0.7, 0.07) * 0.8, at)
    place(out, lowpass(tone(glide(D2 * 0.75, D2 * 1.25, 2.2), 2.2), 300) * np.linspace(0, 1, n_of(2.2)) * 0.4, 0)
    return room(out, 1.0, 0.3, 2000)


def s_giant_swell():
    seconds = 2.2
    out = silence(seconds)
    place(out, boom(1.8, 38, 1.0) * 0.9, 0)
    place(out, rumble(2.0, 0.5), 0.05)
    place(out, whoosh(1.5, 150, 1500, 0.3, 0.9) * 0.6, 0)                # the roar of air
    place(out, thorn_rattle(1.0, 12) * 0.25, 0.1)
    return room(out, 1.6, 0.35, 2500)


def s_giant_shrink():
    seconds = 1.3
    n = n_of(1.1)
    out = silence(seconds)
    g = glide(120, 45, 1.1, 0.7)
    groan = lowpass(tone(g, 1.1) + 0.5 * tone(g * 2, 1.1) + 0.25 * tone(g * 3, 1.1), 600) * env_adsr(n, 0.05, 0.1, 0, 0.5, 0.9)
    place(out, groan * 0.7, 0)
    place(out, sweep(noise(1.1), lambda p: 1500 - 1200 * p, 0.7) * np.linspace(1, 0, n) * 0.35, 0)   # deflating
    return room(out, 1.0, 0.3, 2000)


def s_erupt():
    seconds = 2.6
    out = silence(seconds)
    place(out, boom(2.2, 36, 1.0), 0)
    place(out, lowpass(crackle(0.4, 18, 300, 2500), 2500) * 0.7, 0)     # the stone cracking
    shriek = sweep(noise(1.2), lambda p: 1500 + 3500 * (1 - p), 0.5) * np.linspace(1, 0, n_of(1.2)) ** 1.5 * 0.5
    place(out, shriek, 0.02)                                              # the air let out
    place(out, rumble(2.4, 0.6), 0.1)
    place(out, thorn_rattle(1.2, 20) * 0.3, 0.05)
    return room(out, 1.8, 0.35, 2500)


def s_snap():
    seconds = 1.6
    out = silence(seconds)
    place(out, highpass(noise(0.05), 1500) * decay(n_of(0.05), 0.01), 0)  # the crack
    place(out, thump(60, 0.3, 0.6, 0.08) * 0.8, 0)
    place(out, np.tanh(lowpass(noise(0.35), 1200) * 6) * decay(n_of(0.35), 0.12) * 0.5, 0.02)   # a distorted burst
    n = n_of(0.9)
    g = glide(560, 880, 0.9, 0.5) * (1 + 0.02 * np.sin(2 * np.pi * 7 * t_axis(0.9)))
    scream = sweep(noise(0.9), lambda p: 1400 + 1200 * np.sin(p * np.pi), 0.35) * 0.6 + (tone(g, 0.9) + 0.5 * tone(g * 2, 0.9)) * 0.2
    place(out, np.tanh(scream * 2) * env_adsr(n, 0.04, 0.1, 0, 0.5, 0.8) * 0.45, 0.1)
    return room(out, 1.2, 0.3, 3500)


def s_mythical_form():
    seconds = 3.6
    out = silence(seconds)
    place(out, boom(1.6, 34, 0.8) * 0.6, 0)
    place(out, choir([D2, 110.0, D3, F3, A3], 3.0, 'ah', 2, 0.4, 1.2) * 0.6, 0.1)   # an enormous chord
    place(out, thorn_rattle(2.5, 40) * 0.3 + creak(2.5, 12, 40) * 0.3, 0.2)        # thorns creaking
    place(out, toll(D2, 3.0, 0.8), 0.5)
    place(out, bronze(D3, 2.5, 0.5), 0.5)
    return room(out, 2.0, 0.4, 3000)


def s_mythical_form_end():
    seconds = 1.8
    n = n_of(1.4)
    out = silence(seconds)
    chord = np.zeros(n)
    for f in (D3, F3, A3):                                                # the chord sinks
        g = glide(f, f * 0.75, 1.4, 0.8)
        chord += tone(g, 1.4) + 0.4 * tone(g * 2, 1.4) + 0.2 * tone(g * 3, 1.4)
    place(out, lowpass(chord, 1200) * env_adsr(n, 0.05, 0.2, 0, 0.6, 0.8) * 0.3, 0)
    place(out, toll(D2, 1.6, 0.6) * 0.8, 0.15)
    return room(out, 1.6, 0.4, 2500)


def s_second_body():
    seconds = 1.6
    out = silence(seconds)
    place(out, thump(50, 0.5, 0.6, 0.15) * 0.9, 0)
    place(out, glass_shards(1.0, 30, 0.0, 0.15) * 0.6, 0)               # it shatters
    place(out, crackle(0.5, 25, 500, 4000) * 0.5, 0)
    place(out, bronze(D3, 1.4, 0.6), 0.1)
    return room(out, 1.4, 0.35, 3500)


# =====================================================================================================
# Key 5: Fate (Observation, Appropriation, Exchange, a given Death, Magnified Fate, the Fate Ritual)
# =====================================================================================================

def s_fate_observation():
    seconds = 2.1
    out = silence(seconds)
    place(out, river(2.0, 0.8), 0)
    place(out, shimmer(2.0, 4000, 9000, True) * swell(2.0) * 0.1, 0)
    for i, f in enumerate((D5, A5, F5)):
        place(out, chime(f, 1.0, 0.7) * 0.12, 0.4 + i * 0.35)
    return room(out, 1.5, 0.4, 5000)


def s_fate_pull():
    seconds = 1.1
    out = silence(seconds)
    place(out, glass_hum(1.0, D5, 0.6, 0.25) * swell(1.0, 0.8), 0)     # a glassy tone stretched upward
    place(out, river(1.0, 0.25, 3000), 0)
    return room(out, 0.8, 0.3, 5000)


def s_fate_fragment():
    seconds = 1.1
    out = silence(seconds)
    pop = tone(glide(900, 2200, 0.05, 0.6), 0.05) * decay(n_of(0.05), 0.015)
    place(pop, highpass(noise(0.006), 3000) * 0.6, 0)
    place(out, pop * 0.8, 0)                                              # it comes free
    place(out, chime(D6, 0.9, 0.9) * 0.4 + chime(A5, 0.9, 0.7) * 0.25, 0.03)
    place(out, glass_shards(0.6, 8, 0.0, 0.08) * 0.3, 0.02)
    return room(out, 1.0, 0.35, 6000)


def s_fate_exchange():
    seconds = 1.6
    out = silence(seconds)
    n = n_of(1.2)
    for f0, f1 in ((D5, A5), (A5, D5)):                                   # two chimes crossing
        g = glide(f0, f1, 1.2, 0.8)
        c = (tone(g, 1.2) + 0.35 * tone(g * 2.0, 1.2) + 0.15 * tone(g * 3.01, 1.2)) * env_adsr(n, 0.02, 0.1, 0, 0.6, 0.8)
        place(out, c * 0.25, 0)
    place(out, whoosh(0.8, 400, 3000, 0.5) * 0.35, 0.2)
    return room(out, 1.3, 0.4, 5000)


def s_death_coming():
    seconds = 2.6
    out = silence(seconds)
    place(out, toll(D2, 2.5, 1.0), 0)
    place(out, drone(2.4, D2 / 2, (1, 1.5, 2), 0.2) * swell(2.4, 0.7) * 0.15, 0)
    return room(out, 1.8, 0.4, 1800)


def s_magnified_fate():
    seconds = 1.6
    out = silence(seconds)
    place(out, warped_bell(D3, 1.5, 4.5, 0.035), 0)
    place(out, lowpass(tone(D2, 1.2) * swell(1.2, 0.6), 300) * 0.3, 0.05)
    return room(out, 1.4, 0.4, 2200)


def s_fate_bent():
    seconds = 1.6
    out = silence(seconds)
    place(out, twang(D3, 1.2, 1.07) * 0.5, 0)                            # a string twisted
    place(out, bronze(D3, 1.4, 0.5, 0.6), 0.1)
    return room(out, 1.3, 0.35, 3000)


# =====================================================================================================
# Key 6: the Circle
# =====================================================================================================

def s_circle_drawn():
    seconds = 2.7
    out = silence(seconds)
    place(out, whirr(1.4, 30, 6, 0.6), 0)                                # the ring spins, then settles
    place(out, bronze(D4, 1.6, 0.6, 0.8), 1.0)
    place(out, thorn_rattle(1.2, 14) * 0.3 + creak(1.2, 15, 40) * 0.2, 0.3)
    return room(out, 1.5, 0.4, 4000)


def s_loop():
    seconds = 1.0
    out = silence(seconds)
    place(out, reverse(whoosh(0.8, 400, 3000, 0.6)) * 0.35, 0)
    place(out, reverse(chime(D5, 0.85, 0.6) + chime(A5, 0.85, 0.5) * 0.5) * 0.4, 0)   # a bell swelling backwards
    place(out, tick(2600) * 0.35, 0.86)                                   # ... and clicking back into place
    return room(out, 0.6, 0.25, 4000)


def s_destined_fate():
    seconds = 3.3
    out = silence(seconds)
    place(out, toll(D2, 3.0, 1.0), 0)
    place(out, bronze(D3, 2.5, 0.6), 0)
    place(out, choir([D3, A3, D4], 2.6, 'ah', 2, 0.3, 1.0) * 0.35, 0.1)
    place(out, strings([D4, EB4], 2.2, 0.5, 0.8, 2000) * 0.15, 0.4)     # the crimson dissonance
    return room(out, 2.0, 0.4, 3000)


def s_circle_closed():
    seconds = 1.0
    out = silence(seconds)
    place(out, whirr(0.7, 18, 2, 0.6, stop=True), 0)
    place(out, tick(2200) * 0.5, 0.72)
    return room(out, 0.8, 0.3, 3500)


def s_present_state():
    seconds = 1.7
    out = silence(seconds)
    for i, f in enumerate((3000, 2400, 3000)):                           # tick, tock, tick, and it stops dead
        place(out, tick(f) * 0.6, i * 0.25)
    n = n_of(1.0)
    held = (tone(D5, 1.0) + 0.3 * tone(D6, 1.0)) * env_adsr(n, 0.05, 0.1, 0, 0.35, 0.9)
    place(out, held * 0.3, 0.6)
    return room(out, 1.2, 0.35, 5000)


# =====================================================================================================
# Key 7: Past, Present, Future (Reenactment, Return to the Past, Sins Come Due, False Cause, Fixed Fate,
# A New Possibility, Through the River, It Is Inevitable, The Great Cycle, Every Suffering)
# =====================================================================================================

def s_reenactment():
    hurt = silence(0.5)
    place(hurt, thump(70, 0.4, 0.6, 0.1), 0)
    place(hurt, crackle(0.3, 10, 600, 4000) * 0.5, 0)
    back = reverse(room(hurt, 1.0, 0.7, 2500))                           # the hurt's echo, running back...
    at = len(back) / SR
    out = silence(at + 0.5)
    place(out, back * 0.6, 0)
    place(out, thump(60, 0.4, 0.6, 0.1), at)                             # ... into the hit
    place(out, highpass(noise(0.04), 1500) * decay(n_of(0.04), 0.01) * 0.6, at)
    return room(out, 0.8, 0.25, 3000)


def s_return_to_the_past():
    seconds = 2.2
    out = silence(seconds)
    place(out, reverse(whoosh(1.6, 300, 3500, 0.3)) * 0.5, 0)
    for i in range(8):                                                    # a clock running back, faster
        place(out, reverse(tick(2800 if i % 2 else 2200)) * 0.4, 0.1 + i * (0.22 - i * 0.012))
    place(out, reverse(bronze(D4, 1.4, 0.6)) * 0.5, 0.4)
    place(out, tick(2600) * 0.4, 1.82)
    return room(out, 1.2, 0.35, 4000)


def s_past_self():
    seconds = 1.8
    out = silence(seconds)
    v = bandpass(voice(D4 * 0.75, 0.6, 'ah', 4.5, 0.008, 0.1), 300, 3000) * swell(0.6, 0.6)
    place(out, echo(v, 0.16, 0.5, 4) * 0.4, 0.05)                        # an echoing voice
    place(out, lowpass(shimmer(1.4, 2000, 6000, False), 5000) * 0.15, 0)  # a warm, sepia shimmer
    place(out, sparkle(1.2, 6, 2000, 5000) * 0.15, 0.1)
    return room(out, 1.5, 0.45, 3000)


def s_sins_come_due():
    seconds = 1.7
    out = silence(seconds)
    place(out, chains(1.0, 8, 0.7), 0)
    place(out, thump(55, 0.4, 0.6, 0.12) * 0.7, 0.5)
    place(out, bronze(D3, 1.2, 0.8, 0.8), 0.5)                           # the judge's bell
    return room(out, 1.4, 0.4, 3000)


def s_false_cause():
    seconds = 1.3
    out = silence(seconds)
    place(out, whispers(0.8, 10, 1200, 3500) * 0.6, 0)
    place(out, highpass(noise(0.03), 2000) * decay(n_of(0.03), 0.008) * 0.8, 0.65)   # something cracks
    place(out, crackle(0.25, 10, 1500, 6000) * 0.5, 0.65)
    place(out, chime(C5, 0.6, 0.5) * 0.1, 0.66)
    return room(out, 1.2, 0.4, 4000)


def s_fixed_fate():
    seconds = 1.3
    out = silence(seconds)
    n = n_of(0.6)
    g = glide(D4, A4, 0.6, 0.5)
    taut = (tone(g, 0.6) + 0.5 * tone(g * 2, 0.6) + 0.25 * tone(g * 3, 0.6)) * np.linspace(0.2, 1, n) * 0.25
    place(out, taut, 0)                                                   # a string pulled taut
    place(out, clank(3600) * 0.5, 0.6)                                    # the pin struck
    place(out, chime(A5, 0.6, 0.8) * 0.2, 0.6)
    return room(out, 1.0, 0.3, 5000)


def s_a_new_possibility():
    seconds = 2.3
    out = silence(seconds)
    for i, f in enumerate((D4, FS4, A4, D5)):                            # a bright chord, rising
        place(out, strings([f], 1.8 - i * 0.15, 0.3, 0.6, 2500) * 0.18, i * 0.15)
    place(out, shimmer(1.8, 3000, 9000, True) * 0.12, 0.2)
    place(out, creak(0.5, 25, 60) * 0.25 + whoosh(0.5, 300, 2000, 0.6) * 0.3, 0.9)   # a door opening
    return room(out, 1.6, 0.4, 5000)


def s_river_dive():
    seconds = 1.6
    out = silence(seconds)
    splash = highpass(noise(0.3), 800) * decay(n_of(0.3), 0.07)
    place(out, splash * 0.7 + bubbles(0.3, 20, 600, 2500, 0.03) * 0.5, 0)
    under = lowpass(noise(1.3), 380) * swell(1.3, 0.6) * 1.2 + bubbles(1.3, 14, 120, 500, 0.08) * 0.4   # underwater
    place(out, under, 0.2)
    return room(out, 1.0, 0.3, 1500)


def s_river_rise():
    seconds = 2.8
    out = silence(seconds)
    place(out, holy_choir([D4, FS4, A4, D5], 2.5, 0.6), 0)
    place(out, river(1.2, 0.3, 3000), 0)
    place(out, sparkle(2.0, 14, 4000, 9000) * 0.15, 0.4)
    return room(out, 1.8, 0.4, 6000)


def s_it_is_inevitable():
    seconds = 3.4
    out = silence(seconds)
    for i in range(3):                                                    # three slow tolls
        place(out, bronze(D3, 1.5, 0.8 - i * 0.05, 0.7), i * 0.95)
        place(out, tone(D2, 1.0) * decay(n_of(1.0), 0.4) * 0.2, i * 0.95)
    return room(out, 1.8, 0.4, 3000)


def s_inevitable_end():
    seconds = 2.8
    out = silence(seconds)
    place(out, toll(D2, 2.6, 1.0), 0)
    place(out, boom(1.6, 40, 0.8) * 0.7, 0)
    place(out, crackle(0.6, 30, 400, 5000) * 0.6 + glass_shards(0.6, 14, 0, 0.1) * 0.3, 0.02)   # the crash
    place(out, thorn_rattle(1.0, 16) * 0.3, 0.05)
    return room(out, 2.0, 0.4, 3000)


def s_great_cycle():
    seconds = 4.4
    out = silence(seconds)
    turning = drone(4.0, D2, (1, 1.5, 2, 3), 0.25) * (0.65 + 0.35 * np.sin(2 * np.pi * 0.75 * t_axis(4.0))) * swell(4.0, 0.5)
    place(out, turning * 0.25, 0)                                         # the whole battlefield turning
    place(out, whirr(3.5, 8, 3, 0.25), 0.2)
    place(out, choir([D3, A3, D4, F4], 3.6, 'ah', 2, 0.8, 1.4) * 0.3, 0.2)
    place(out, bronze(D3, 2.0, 0.6), 0)
    for _ in range(9):                                                    # many bells
        place(out, bronze(float(RNG.choice([D4, F4, G4, A4, C5, D5])), 1.6, rnd(0.15, 0.3), 0.8), rnd(0.2, 2.6))
    return room(out, 2.0, 0.4, 3500)


def s_every_suffering():
    seconds = 3.8
    out = silence(seconds)
    for _ in range(14):                                                   # every hurt given back at once
        kind = int(RNG.integers(0, 4))
        if kind == 0:
            hit = thump(rnd(50, 90), 0.3, 0.6, 0.08)
        elif kind == 1:
            hit = crackle(0.3, 12, 500, 5000)
        elif kind == 2:
            hit = highpass(noise(0.2), 2000) * decay(n_of(0.2), 0.05) * 0.7
        else:
            hit = reverse(room(thump(70, 0.3, 0.6, 0.08), 0.6, 0.6, 2000))
        place(out, hit * rnd(0.3, 0.8), rnd(0.0, 1.4))
    place(out, toll(D2, 2.4, 1.0), 1.3)
    place(out, boom(1.5, 38, 0.7) * 0.6, 1.3)
    return room(out, 1.8, 0.4, 3000)


# =====================================================================================================
# The passives: Redemption Instinct, Inevitability
# =====================================================================================================

def s_redemption():
    seconds = 2.3
    out = silence(seconds)
    place(out, bronze(D5, 1.8, 0.7, 1.0), 0)
    place(out, chime(A5, 1.4, 0.8) * 0.2, 0.05)
    place(out, choir([D4, FS4, A4], 1.9, 'ah', 2, 0.4, 0.9) * 0.3, 0.1)
    place(out, shimmer(1.5, 4000, 9000, False) * 0.06, 0)
    return room(out, 1.6, 0.4, 6000)


def s_inevitability():
    swell_back = reverse(room(bronze(D3, 0.7, 1.0), 0.7, 0.6, 3000))     # a big swell running backwards...
    at = len(swell_back) / SR
    out = silence(at + 1.9)
    place(out, swell_back * 0.6, 0)
    place(out, reverse(whoosh(at, 200, 2500, 0.5)) * 0.3, 0)
    place(out, toll(D2, 1.8, 1.0), at)                                   # ... into the toll: the Circle turns back
    place(out, bronze(D4, 1.5, 0.4), at)
    return room(out, 1.6, 0.4, 3000)


SOUNDS = {name[2:]: [fn] for name, fn in list(globals().items()) if name.startswith('s_') and callable(fn)}

SUBTITLES = {
    'endure': 'Someone braces', 'absorb': 'A blow is swallowed', 'mental_compression': 'Feelings are pressed down',
    'mental_release': 'Feelings are let back up', 'strength_compression': 'Strength is compressed',
    'giant_swell': 'Someone swells into a giant', 'giant_shrink': 'A giant shrinks back',
    'erupt': 'Everything held in erupts', 'snap': 'Someone snaps', 'mythical_form': 'A mythical form rises',
    'mythical_form_end': 'A mythical form unravels', 'second_body': 'A second body breaks',
    'fate_observation': 'A River of Fate is read', 'fate_pull': 'A fate is pulled out',
    'fate_fragment': 'A Fate Fragment comes free', 'fate_exchange': 'Fates trade places',
    'death_coming': 'A death is on its way', 'magnified_fate': 'Misfortune is leaned on', 'fate_bent': 'A fate is bent',
    'circle_drawn': 'A Circle is drawn', 'loop': 'Time loops back', 'destined_fate': 'A Destined Fate arrives',
    'circle_closed': 'A Circle is closed', 'present_state': 'A mind is fixed in the present',
    'reenactment': 'A suffering is given back', 'return_to_the_past': 'Someone steps back in time',
    'past_self': 'A past self returns', 'sins_come_due': 'Sins come due', 'false_cause': 'A false past is planted',
    'fixed_fate': 'A fate is fixed', 'a_new_possibility': 'A way out opens', 'river_dive': 'Someone dives into the River',
    'river_rise': 'Someone rises from the River', 'it_is_inevitable': 'An end is named',
    'inevitable_end': 'The named end comes', 'great_cycle': 'The Great Cycle turns',
    'every_suffering': 'Every suffering at once', 'redemption': 'Someone is redeemed',
    'inevitability': 'It is not yet the end',
}
