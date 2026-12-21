"""Synthesizes the Chaos Mist (Mist Sphere) sounds and writes them into sounds.json and the subtitles.

python3 tools/model_gen/chaos_mist/sounds.py src/main/resources/assets/circle_of_inevitability [--wav dir]

Every sound is built from scratch here (sine partials, filtered noise, a synthetic room), so nothing is copied from
anywhere. Needs only numpy and ffmpeg (with libvorbis): the filters are done in the frequency domain, so no scipy.

The Broker's sounds: glass and mist (the sphere), coins and paper (deals), a low hush of many voices (the shadows that
collect on a broken deal), a gavel's dry tap (Accusation), thin threads twanging (the Vortex), and time folding back
(Uncertainty).

The .ogg files go to sounds/chaos_mist/, mono 44.1 kHz (Minecraft only places mono sounds in the world), each one an
event "chaos_mist.<name>" in sounds.json with a subtitle in lang/en_us.json. The same names are registered in
sounds/ModSounds.java (the CHAOS_MIST map): a new sound here needs its name there too. ChaosMistFx plays them.
"""
import json
import os
import subprocess
import sys
import tempfile

import numpy as np

SR = 44100
RNG = np.random.default_rng(1921)


# =====================================================================================================
# The kit
# =====================================================================================================

def n_of(seconds):
    return max(1, int(seconds * SR))


def t_axis(seconds):
    return np.arange(n_of(seconds)) / SR


def silence(seconds):
    return np.zeros(n_of(seconds))


def noise(seconds):
    return RNG.standard_normal(n_of(seconds))


def place(out, sound, at):
    """Adds 'sound' into 'out' starting at 'at' seconds (cut at the end of 'out')."""
    start = int(at * SR)
    if start >= len(out):
        return out
    end = min(len(out), start + len(sound))
    out[start:end] += sound[:end - start]
    return out


def env(seconds, attack, release, hold=None):
    """0 -> 1 over 'attack', holds, back to 0 over 'release' (seconds), smooth (raised cosine) edges."""
    n = n_of(seconds)
    e = np.ones(n)
    a, r = min(n, n_of(attack)), min(n, n_of(release))
    e[:a] = 0.5 - 0.5 * np.cos(np.linspace(0, np.pi, a))
    e[n - r:] *= 0.5 + 0.5 * np.cos(np.linspace(0, np.pi, r))
    return e


def decay(seconds, tau):
    return np.exp(-t_axis(seconds) / max(1e-4, tau))


def spectral(x, gain_of_freq):
    """Filters x by a gain that depends on frequency (Hz), in one FFT."""
    spec = np.fft.rfft(x)
    freqs = np.fft.rfftfreq(len(x), 1 / SR)
    return np.fft.irfft(spec * gain_of_freq(freqs), len(x))


def bandpass(x, lo, hi, soft=1.5):
    return spectral(x, lambda f: 1 / (1 + (lo / np.maximum(f, 1)) ** (2 * soft)) / (1 + (f / hi) ** (2 * soft)))


def lowpass(x, hi, soft=1.5):
    return spectral(x, lambda f: 1 / (1 + (f / hi) ** (2 * soft)))


def highpass(x, lo, soft=1.5):
    return spectral(x, lambda f: 1 / (1 + (lo / np.maximum(f, 1)) ** (2 * soft)))


def swept(seconds, centre, width=0.6, frame=1024):
    """Noise through a band that moves: centre(p) gives the band's middle (Hz) at p = 0..1 of the way."""
    x = noise(seconds + frame / SR)
    hop = frame // 4
    window = np.hanning(frame)
    out = np.zeros(len(x))
    norm = np.zeros(len(x))
    freqs = np.fft.rfftfreq(frame, 1 / SR)
    for start in range(0, len(x) - frame, hop):
        p = start / max(1, len(x) - frame)
        c = centre(p)
        lo, hi = c * (1 - width / 2), c * (1 + width / 2)
        gain = 1 / (1 + (lo / np.maximum(freqs, 1)) ** 3) / (1 + (freqs / hi) ** 3)
        seg = np.fft.irfft(np.fft.rfft(x[start:start + frame] * window) * gain, frame)
        out[start:start + frame] += seg * window
        norm[start:start + frame] += window ** 2
    out = out / np.maximum(norm, 1e-6)
    return out[:n_of(seconds)]


def tone(freq, seconds, vibrato=0.0, rate=5.0):
    """A sine; 'freq' a number or a function of p (0..1) for a glide."""
    t = t_axis(seconds)
    p = t / max(t[-1], 1e-9)
    f = freq(p) if callable(freq) else np.full_like(t, float(freq))
    f = f * (1 + vibrato * np.sin(2 * np.pi * rate * t))
    return np.sin(2 * np.pi * np.cumsum(f) / SR)


def glide(a, b, curve=1.0):
    return lambda p: a * (b / a) ** (p ** curve)


def bell(freq, seconds, partials=(1, 2.76, 5.4, 8.93), tau=0.6, level=1.0):
    """A struck bell or a glass: inharmonic partials, the higher ones dying sooner."""
    out = silence(seconds)
    for i, ratio in enumerate(partials):
        out += tone(freq * ratio, seconds) * decay(seconds, tau / (1 + i * 0.8)) / (1 + i * 0.6)
    return out * level * env(seconds, 0.002, 0.05)


def glass(freq, seconds=0.9, level=1.0):
    """Struck glass: a bright ring with a faint shimmer."""
    return bell(freq, seconds, (1, 2.32, 4.25, 6.63), 0.45, level) + bell(freq * 1.004, seconds, (1,), 0.5, 0.3 * level)


def coin(freq=3800):
    """A coin: a tiny bright inharmonic ring."""
    return bell(freq * RNG.uniform(0.95, 1.05), 0.25, (1, 1.47, 2.09, 2.83), 0.06)


def rustle(seconds, density=300, lo=1800, hi=7000):
    """Paper: many tiny crackles through a bright band."""
    x = np.zeros(n_of(seconds))
    hits = RNG.integers(0, len(x), int(density * seconds))
    x[hits] = RNG.standard_normal(len(hits))
    return bandpass(x, lo, hi) * 4


def tap(freq=900, seconds=0.12):
    """A dry wooden tap (a gavel)."""
    x = bandpass(noise(seconds), freq * 0.6, freq * 2.5) * decay(seconds, 0.015)
    return x * 2 + tone(freq * 0.5, seconds) * decay(seconds, 0.03) * 0.6


def thump(freq=60, seconds=0.5, tau=0.12):
    return tone(glide(freq * 1.6, freq, 0.4), seconds) * decay(seconds, tau)


def hush(seconds, voices=7, root=110, level=1.0):
    """A low murmur of many voices: detuned buzzy tones, filtered into vowels."""
    out = silence(seconds)
    for i in range(voices):
        f = root * RNG.uniform(0.9, 1.6)
        v = np.sign(tone(f, seconds, 0.012, RNG.uniform(3, 6))) * 0.3 + tone(f * 2, seconds, 0.01) * 0.2
        out += bandpass(v, 300 + 120 * i, 900 + 200 * i)
    return out / voices * level


def twang(freq, seconds=0.5):
    """A taut thread plucked: a bright string with a quick fall."""
    out = silence(seconds)
    for k in range(1, 7):
        out += tone(freq * k, seconds) * decay(seconds, 0.25 / k) / k
    return out * env(seconds, 0.001, 0.05)


def room(x, seconds=1.2, wet=0.35, bright=5000):
    """A synthetic hall: the sound convolved with a decaying cloud of noise."""
    ir = lowpass(noise(seconds), bright) * decay(seconds, seconds / 5)
    ir /= np.sqrt(np.sum(ir ** 2))
    n = len(x) + len(ir)
    size = 1 << int(np.ceil(np.log2(n)))
    tail = np.fft.irfft(np.fft.rfft(x, size) * np.fft.rfft(ir, size), size)[:n]
    out = np.concatenate([x, np.zeros(len(ir))]) * (1 - wet) + tail * wet * 2.5
    return out


def mist(seconds, rise=True, lo=300, hi=2600, level=1.0):
    """A breath of mist: soft noise whose band slides up (rise) or down."""
    a, b = (lo, hi) if rise else (hi, lo)
    return swept(seconds, glide(a, b, 0.8), 0.9) * env(seconds, seconds * 0.35, seconds * 0.5) * level


def finish(x, peak=0.88):
    x = x - np.mean(x)
    m = np.max(np.abs(x))
    if m > 0:
        x = x / m
    x = np.tanh(x * 1.2) / np.tanh(1.2)
    loud = np.nonzero(np.abs(x) > 0.002)[0]
    if len(loud):
        x = x[:min(len(x), loud[-1] + int(0.05 * SR))]
    return x * peak * env(len(x) / SR, 0.002, 0.06)


def encode(samples, path):
    with tempfile.NamedTemporaryFile(suffix='.raw', delete=False) as f:
        f.write(samples.astype(np.float32).tobytes())
        raw = f.name
    try:
        subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-f', 'f32le', '-ar', str(SR), '-ac', '1', '-i', raw,
                        '-c:a', 'libvorbis', '-q:a', '5', path], check=True)
    finally:
        os.remove(raw)


def write_wav(samples, path):
    import wave
    with wave.open(path, 'wb') as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(SR)
        w.writeframes((np.clip(samples, -1, 1) * 32767).astype(np.int16).tobytes())


# =====================================================================================================
# Deals: Under the Table, contracts, the Ledger, favours
# =====================================================================================================

def s_offer():
    out = silence(0.9)
    place(out, rustle(0.35) * 0.5, 0)
    for i in range(3):
        place(out, coin(3400 + 300 * i) * 0.5, 0.12 + i * 0.07)
    place(out, mist(0.7, True, 400, 2200, 0.25), 0.05)
    return room(out, 0.8, 0.25)


def s_deal():
    out = silence(1.6)
    place(out, tap(700) * 0.6, 0)                                   # the hand meets the hand
    place(out, glass(660, 1.3, 0.5), 0.03)
    place(out, glass(990, 1.2, 0.35), 0.09)
    place(out, glass(1320, 1.0, 0.25), 0.15)
    for i in range(4):
        place(out, coin(3600 + 200 * i) * 0.35, 0.2 + i * 0.05)
    return room(out, 1.4, 0.35)


def s_refused():
    out = silence(0.8)
    place(out, thump(90, 0.4, 0.08) * 0.8, 0)
    place(out, mist(0.5, False, 300, 1400, 0.6), 0.02)
    place(out, rustle(0.15, 200, 900, 3500) * 0.3, 0.05)
    return room(out, 0.6, 0.2)


def s_kept():
    out = silence(2.0)
    for i, semi in enumerate((0, 4, 7, 12)):
        place(out, bell(523 * 2 ** (semi / 12), 1.6, (1, 2, 3.01, 4.2), 0.7, 0.4), i * 0.08)
    place(out, mist(1.2, True, 500, 3000, 0.2), 0.1)
    return room(out, 1.6, 0.4)


def s_breach():
    out = silence(2.4)
    place(out, thump(48, 1.0, 0.35) * 1.2, 0)
    place(out, hush(2.0, 9, 82, 1.0) * env(2.0, 0.25, 1.0), 0.05)    # the shadows come
    place(out, highpass(noise(0.06), 2000) * decay(0.06, 0.01) * 1.5, 0)   # a snap
    tear = swept(0.9, glide(4000, 300, 0.6), 0.7) * env(0.9, 0.01, 0.6)
    place(out, tear * 0.8, 0.02)
    place(out, bell(180, 1.6, (1, 1.41, 2.13, 2.97), 0.6, 0.35), 0.05)   # a dissonant, hollow ring
    return room(out, 1.8, 0.4, 3000)


def s_swindled():
    out = silence(1.1)
    for i in range(4):                                               # coins falling away, each fainter and lower
        place(out, coin(3800 - 380 * i) * (0.5 - 0.1 * i), i * 0.07)
    sly = tone(glide(880, 330, 1.4), 0.6) * env(0.6, 0.02, 0.3) * 0.35
    place(out, sly + tone(glide(1320, 495, 1.4), 0.6) * env(0.6, 0.02, 0.3) * 0.15, 0.25)
    place(out, mist(0.5, False, 600, 2400, 0.35), 0.3)
    return room(out, 0.9, 0.3)


def s_ledger():
    out = silence(1.2)
    place(out, rustle(0.5, 500, 1500, 6000) * 0.6, 0)                # pages turning
    place(out, thump(110, 0.25, 0.05) * 0.4, 0.02)
    place(out, hush(0.9, 5, 160, 0.35) * env(0.9, 0.3, 0.5), 0.15)   # a whisper from the margins
    return room(out, 1.0, 0.3)


def s_favour():
    out = silence(1.8)
    horn = (tone(220, 1.4, 0.004) + tone(330, 1.4, 0.004) * 0.6 + tone(440, 1.4, 0.003) * 0.3)
    place(out, lowpass(horn, 1500) * env(1.4, 0.3, 0.8) * 0.6, 0)    # a far, hollow call
    place(out, glass(880, 1.0, 0.25), 0.3)
    return room(out, 1.6, 0.45, 3500)


def s_gray_full():
    out = silence(1.6)
    for i, semi in enumerate((0, 7, 12, 19)):
        place(out, glass(698 * 2 ** (semi / 12), 1.2, 0.3), i * 0.06)
    place(out, mist(1.0, True, 600, 3600, 0.25), 0)
    return room(out, 1.4, 0.4)


# =====================================================================================================
# Overseer's Protection, the Pacifying Aura
# =====================================================================================================

def s_bounce():
    out = silence(0.6)
    place(out, glass(1760, 0.5, 0.8), 0)
    place(out, highpass(noise(0.05), 3000) * decay(0.05, 0.01), 0)
    return room(out, 0.5, 0.2)


def s_barrier():
    out = silence(1.4)
    place(out, glass(1047, 1.2, 0.8), 0)
    place(out, glass(1568, 1.0, 0.5), 0.01)
    place(out, thump(80, 0.4, 0.1) * 0.6, 0)
    shimmer = bandpass(noise(1.0), 5000, 11000) * env(1.0, 0.01, 0.8) * 0.2
    place(out, shimmer, 0.02)
    return room(out, 1.2, 0.35)


def s_pacify():
    out = silence(1.0)
    place(out, mist(0.9, False, 400, 1800, 0.6), 0)
    place(out, tone(392, 0.8) * env(0.8, 0.2, 0.5) * 0.15, 0.1)
    return room(out, 0.8, 0.3)


# =====================================================================================================
# Accusation, Shifting Blame, backfires
# =====================================================================================================

def s_accuse():
    out = silence(0.9)
    place(out, tap(1100) * 1.0, 0)                                   # the gavel
    place(out, tap(1000) * 0.5, 0.11)
    hiss = bandpass(noise(0.5), 3000, 9000) * env(0.5, 0.05, 0.35) * 0.35   # a sharp whisper
    place(out, hiss, 0.05)
    return room(out, 0.7, 0.25)


def s_blame():
    out = silence(0.8)
    place(out, mist(0.45, True, 500, 4000, 0.9), 0)
    place(out, thump(120, 0.3, 0.05) * 0.6, 0.38)
    return room(out, 0.6, 0.25)


def s_backfire():
    out = silence(1.2)
    hum = (tone(glide(140, 420, 1.2), 0.7) + tone(glide(210, 630, 1.2), 0.7) * 0.5) * env(0.7, 0.4, 0.05)
    place(out, hum[::-1] * 0.6, 0)                                   # a cast run backwards
    place(out, highpass(noise(0.08), 1500) * decay(0.08, 0.02) * 1.2, 0.68)
    place(out, thump(60, 0.5, 0.12), 0.68)
    return room(out, 1.0, 0.35)


# =====================================================================================================
# White mist, Uncertainty, the crit that fizzles
# =====================================================================================================

def s_mist_form():
    out = silence(1.4)
    place(out, mist(1.1, True, 200, 5000, 1.0), 0)
    place(out, glass(1397, 0.8, 0.2), 0.1)
    place(out, glass(2093, 0.7, 0.12), 0.2)
    return room(out, 1.2, 0.35)


def s_mist_reform():
    out = silence(1.0)
    place(out, mist(0.7, False, 300, 3600, 0.9), 0)
    place(out, thump(95, 0.4, 0.07) * 0.5, 0.6)
    return room(out, 0.8, 0.3)


def s_uncertain():
    out = silence(1.3)
    chime = glass(1175, 0.9, 0.8) + glass(1760, 0.9, 0.4)
    place(out, chime[::-1] * env(len(chime) / SR, 0.01, 0.02), 0)    # time folding back on itself
    flutter = bandpass(noise(0.6), 1500, 6000) * (0.5 + 0.5 * np.sign(np.sin(2 * np.pi * 22 * t_axis(0.6))))
    place(out, flutter * env(0.6, 0.05, 0.4) * 0.3, 0.75)
    return room(out, 1.0, 0.35)


def s_arrow_bend():
    out = silence(0.7)
    whistle = tone(glide(2400, 1100, 0.7), 0.45) * env(0.45, 0.03, 0.25) * 0.4
    place(out, whistle + bandpass(noise(0.45), 1500, 5000) * env(0.45, 0.05, 0.3) * 0.3, 0)
    return room(out, 0.5, 0.2)


def s_fizzle():
    out = silence(0.6)
    fizz = highpass(noise(0.45), 2500) * decay(0.45, 0.12) * (0.6 + 0.4 * RNG.random(n_of(0.45)))
    place(out, fizz * 0.7, 0)
    place(out, thump(140, 0.2, 0.04) * 0.4, 0)
    return room(out, 0.4, 0.15)


# =====================================================================================================
# The Vortex
# =====================================================================================================

def s_vortex_weave():
    out = silence(3.0)
    swirl = swept(2.6, lambda p: 300 + 2400 * (0.5 + 0.5 * np.sin(p * np.pi * 7)) * p, 0.8)
    place(out, swirl * env(2.6, 0.6, 1.0) * 0.8, 0)
    for i in range(6):                                              # threads pulled taut one after another
        place(out, twang(330 * 2 ** (RNG.integers(0, 12) / 12), 0.6) * 0.3, 0.3 + i * 0.22)
    place(out, hush(2.4, 7, 98, 0.6) * env(2.4, 0.8, 1.0), 0.2)
    place(out, thump(44, 1.0, 0.3) * 0.8, 0)
    return room(out, 2.0, 0.45, 3500)


def s_vortex_blink():
    out = silence(0.6)
    place(out, mist(0.3, True, 600, 6000, 1.0), 0)
    place(out, highpass(noise(0.03), 2500) * decay(0.03, 0.008), 0.25)
    return room(out, 0.5, 0.25)


def s_vortex_share():
    out = silence(0.6)
    place(out, twang(587, 0.5) * 0.6, 0)
    place(out, twang(880, 0.4) * 0.3, 0.02)
    return room(out, 0.5, 0.25)


def s_vortex_end():
    out = silence(1.6)
    place(out, mist(1.3, False, 200, 3000, 0.9), 0)
    for i in range(3):
        place(out, twang(440 / (1 + i * 0.25), 0.5) * 0.25, 0.1 + i * 0.15)
    return room(out, 1.2, 0.35)


# =====================================================================================================
# Brokering
# =====================================================================================================

def s_broker_mark():
    out = silence(0.7)
    place(out, tap(1300) * 0.7, 0)
    place(out, glass(1568, 0.5, 0.3), 0.02)
    return room(out, 0.5, 0.25)


def s_broker():
    out = silence(1.5)
    place(out, glass(740, 1.2, 0.5), 0)                             # two chimes that do not agree
    place(out, glass(784, 1.2, 0.5), 0.06)
    place(out, tap(800) * 0.8, 0.02)
    place(out, rustle(0.3, 400) * 0.4, 0.1)
    place(out, hush(0.9, 5, 140, 0.4) * env(0.9, 0.2, 0.5), 0.3)
    return room(out, 1.2, 0.35)


SOUNDS = {
    'offer': [s_offer], 'deal': [s_deal], 'refused': [s_refused], 'kept': [s_kept], 'breach': [s_breach],
    'swindled': [s_swindled], 'ledger': [s_ledger], 'favour': [s_favour], 'gray_full': [s_gray_full],
    'bounce': [s_bounce, s_bounce], 'barrier': [s_barrier], 'pacify': [s_pacify],
    'accuse': [s_accuse], 'blame': [s_blame], 'backfire': [s_backfire],
    'mist_form': [s_mist_form], 'mist_reform': [s_mist_reform], 'uncertain': [s_uncertain],
    'arrow_bend': [s_arrow_bend], 'fizzle': [s_fizzle],
    'vortex_weave': [s_vortex_weave], 'vortex_blink': [s_vortex_blink], 'vortex_share': [s_vortex_share, s_vortex_share],
    'vortex_end': [s_vortex_end], 'broker_mark': [s_broker_mark], 'broker': [s_broker],
}

SUBTITLES = {
    'offer': 'Something offered under the table', 'deal': 'A deal struck', 'refused': 'An offer refused',
    'kept': 'A deal kept', 'breach': 'A broken deal comes due', 'swindled': 'Swindled', 'ledger': 'The Gray Ledger opens',
    'favour': 'A favour called in', 'gray_full': 'The sphere fills with gray', 'bounce': 'Glass turns a blow back',
    'barrier': 'The Overseer\u2019s barrier holds', 'pacify': 'Mist calms a creature', 'accuse': 'Accused',
    'blame': 'Blame shifts', 'backfire': 'A power turns on its caster', 'mist_form': 'A body turns to mist',
    'mist_reform': 'Mist gathers into a body', 'uncertain': 'A blow that never happened',
    'arrow_bend': 'An arrow loses its way', 'fizzle': 'A strike fizzles', 'vortex_weave': 'The Vortex is woven',
    'vortex_blink': 'Mist blinks', 'vortex_share': 'A thread of the Vortex pulls', 'vortex_end': 'The Vortex unravels',
    'broker_mark': 'A party chosen', 'broker': 'A conflict brokered',
}


def main(assets, wav_dir=None):
    folder = os.path.join(assets, 'sounds/chaos_mist')
    os.makedirs(folder, exist_ok=True)
    sounds_json = os.path.join(assets, 'sounds.json')
    events = {}
    if os.path.exists(sounds_json):
        with open(sounds_json) as f:
            events = json.load(f)
    for name, makers in SOUNDS.items():
        files = []
        for i, make in enumerate(makers):
            file = name if len(makers) == 1 else f'{name}_{i + 1}'
            samples = finish(make())
            encode(samples, os.path.join(folder, file + '.ogg'))
            if wav_dir:
                os.makedirs(wav_dir, exist_ok=True)
                write_wav(samples, os.path.join(wav_dir, file + '.wav'))
            files.append({'name': f'circle_of_inevitability:chaos_mist/{file}'})
            print(f'sounds/chaos_mist/{file}.ogg  {len(samples) / SR:.2f} s')
        events['chaos_mist.' + name] = {'subtitle': f'subtitles.circle_of_inevitability.chaos_mist.{name}', 'sounds': files}
    with open(sounds_json, 'w') as f:
        json.dump(events, f, indent=2)
        f.write('\n')
    lang_path = os.path.join(assets, 'lang/en_us.json')
    if os.path.exists(lang_path):
        with open(lang_path, encoding='utf-8') as f:
            lang = json.load(f)
        for name, text in SUBTITLES.items():
            lang[f'subtitles.circle_of_inevitability.chaos_mist.{name}'] = text
        with open(lang_path, 'w', encoding='utf-8') as f:
            f.write(json.dumps(lang, indent=2, ensure_ascii=False) + '\n')


if __name__ == '__main__':
    args = sys.argv[1:]
    wav = None
    if '--wav' in args:
        wav = args[args.index('--wav') + 1]
        args = args[:args.index('--wav')]
    main(args[0], wav)
