"""Synthesizes the Chaos Mist Pathway's sounds and writes its events into sounds.json and their subtitles into the language file.

python3 tools/model_gen/truth/sounds.py src/main/resources/assets/circle_of_inevitability [--only a,b]

Coins sliding over wood, a stamp, a gavel, muffled whispers and slow fog: nothing bright. Everything is built from scratch
(sine partials and filtered noise). Needs numpy and ffmpeg (with libvorbis). The .ogg files go to sounds/truth/, mono
44.1 kHz. The same names are in sounds/ModSounds.java (the TRUTH list): a new sound here needs its name there too.
"""
import json
import math
import os
import subprocess
import sys

import numpy as np

SR = 44100
TAU = math.tau
RNG = np.random.default_rng(1349)


def silence(seconds):
    return np.zeros(int(SR * seconds))


def axis(seconds):
    return np.arange(int(SR * seconds)) / SR


def noise(seconds, low, high):
    """Noise between two frequencies (soft edges), loudness 1."""
    n = int(SR * seconds)
    spectrum = np.fft.rfft(RNG.normal(0, 1, n))
    f = np.fft.rfftfreq(n, 1 / SR)
    spectrum *= 1 / (1 + (low / np.maximum(f, 1)) ** 4) / (1 + (f / high) ** 4)
    out = np.fft.irfft(spectrum, n)
    return out / np.max(np.abs(out))


def put(out, sound, at, gain=1.0):
    start = int(SR * at)
    end = min(len(out), start + len(sound))
    if end > start:
        out[start:end] += sound[:end - start] * gain
    return out


def ring(freqs, seconds, decay, spread=1.0):
    t = axis(seconds)
    out = np.zeros(len(t))
    for i, f in enumerate(freqs):
        out += np.sin(TAU * f * t + RNG.uniform(0, TAU)) * np.exp(-t * decay * (1 + i * 0.35 * spread)) / (1 + i * 0.7)
    return out * np.minimum(1, t / 0.0015)


def coin(freq):
    return ring([freq, freq * 1.52, freq * 2.31], 0.35, 16)


def slide(seconds):
    """Metal dragged over wood."""
    t = axis(seconds)
    grain = 0.55 + 0.45 * np.sin(TAU * (34 * t + 3 * np.sin(TAU * 2.1 * t)))
    return noise(seconds, 900, 4200) * grain * np.sin(np.pi * t / seconds) ** 0.7


def knock(freq, weight=1.0, seconds=0.5):
    """Wood on wood."""
    t = axis(seconds)
    body = np.sin(TAU * (freq * t + freq * 0.02 * (1 - np.exp(-t * 60)))) * np.exp(-t * 18 / weight)
    body += 0.5 * np.sin(TAU * freq * 2.7 * t) * np.exp(-t * 34)
    click = noise(seconds, 700, 5200) * np.exp(-t * 130)
    return body + 0.55 * click


def boom(freq, seconds, decay=4.0):
    t = axis(seconds)
    return np.sin(TAU * (freq * t + freq * 0.12 * (1 - np.exp(-t * 14)))) * np.exp(-t * decay) * np.minimum(1, t / 0.012)


def breath(seconds, low, high, peak=0.45):
    t = axis(seconds) / seconds
    shape = np.where(t < peak, (t / peak) ** 1.6, ((1 - t) / (1 - peak)) ** 1.4)
    return noise(seconds, low, high) * shape


def whisper(seconds, count):
    """Mouths behind a wall: short breaths shaped by two vowels, with no words in them."""
    out = silence(seconds)
    for _ in range(count):
        length = RNG.uniform(0.07, 0.2)
        f = RNG.choice([420, 560, 700, 880])
        syllable = noise(length, f, f * 1.7) + 0.5 * noise(length, f * 2.6, f * 3.3)
        syllable *= np.sin(np.pi * axis(length) / length) ** 1.3
        put(out, syllable, RNG.uniform(0.02, max(0.03, seconds - length - 0.05)), RNG.uniform(0.35, 1))
    return out


def drone(freqs, seconds, wobble=0.6):
    t = axis(seconds)
    out = np.zeros(len(t))
    for i, f in enumerate(freqs):
        out += np.sin(TAU * f * t + wobble * np.sin(TAU * (0.31 + 0.13 * i) * t + i)) / (1 + 0.4 * i)
    return out * np.sin(np.pi * t / seconds) ** 1.2


def room(sound, tail=0.8, wet=0.3, dark=1800):
    """A closed stone room: a dark noise tail."""
    n = int(SR * tail)
    impulse = noise(tail, 80, dark) * np.exp(-np.arange(n) / SR * 6 / tail)
    size = len(sound) + n
    echo = np.fft.irfft(np.fft.rfft(sound, size) * np.fft.rfft(impulse, size), size)
    out = np.concatenate([sound, np.zeros(n)])
    return out + wet * echo / max(1e-9, np.max(np.abs(echo))) * np.max(np.abs(sound))


# ---------------------------------------------------------------------------------------------------------------- sounds

def coins(variant):
    out = put(silence(1.0), slide(0.42 + 0.1 * variant), 0.0, 0.32)
    for i in range(4 + variant):
        put(out, coin(RNG.uniform(3000, 5200)), 0.3 + i * 0.085 + RNG.uniform(0, 0.03), 0.5 - i * 0.05)
    return room(out, 0.4, 0.15)


def stamp():
    out = put(silence(0.7), breath(0.12, 300, 1800, 0.8), 0.0, 0.2)
    put(out, knock(140, 1.4), 0.11, 1.0)
    put(out, boom(62, 0.4, 11), 0.11, 0.4)
    put(out, noise(0.2, 1200, 5000) * np.exp(-axis(0.2) * 22), 0.115, 0.6)         # the paper gives way
    return room(out, 0.5, 0.2)


def gavel():
    out = silence(1.1)
    put(out, knock(210, 1.6), 0.0, 1.0)
    put(out, boom(78, 0.6, 7), 0.0, 0.55)
    put(out, knock(205, 1.2), 0.27, 0.45)
    return room(out, 1.4, 0.45, 1400)


def whispers(variant):
    return room(whisper(2.0 + 0.4 * variant, 15), 1.0, 0.55, 1200)


def deconstruct():
    out = put(silence(2.4), drone([110, 116.5], 1.5, 1.4), 0.0, 0.35)              # two notes that nearly agree
    put(out, drone([113.2], 1.4, 0.2), 0.95, 0.5)                                    # and then are one
    put(out, breath(1.1, 200, 1600, 0.9), 0.0, 0.45)
    put(out, boom(46, 1.3, 3), 1.0, 0.5)
    return room(out, 1.2, 0.35, 1200)


def profane():
    out = put(silence(1.8), ring([392, 588, 784, 1180], 0.7, 4), 0.0, 0.4)
    for i in range(16):
        put(out, ring([RNG.uniform(1500, 4200), RNG.uniform(4200, 6500)], 0.25, 24), 0.42 + abs(RNG.normal(0, 0.14)), RNG.uniform(0.12, 0.35))
    put(out, noise(0.4, 600, 4800) * np.exp(-axis(0.4) * 14), 0.42, 0.55)
    t = axis(1.1)
    put(out, np.sin(TAU * (150 * t - 42 * t * t)) * np.exp(-t * 2.6), 0.45, 0.5)     # what held it up comes down
    return room(out, 1.0, 0.35)


def truth_written():
    out = silence(1.9)
    for i in range(7):                                                                 # the chisel
        put(out, ring([900 + 70 * (i % 3), 2300, 3900], 0.12, 48), 0.05 + i * 0.13 + RNG.uniform(0, 0.02), 0.32)
        put(out, noise(0.09, 900, 5000) * np.exp(-axis(0.09) * 40), 0.055 + i * 0.13, 0.3)
    put(out, noise(0.5, 80, 420) * np.exp(-axis(0.5) * 5), 0.95, 0.5)                 # stone on stone
    put(out, boom(55, 0.9, 5), 1.3, 1.0)
    return room(out, 1.2, 0.4, 1500)


def flaw():
    out = silence(1.7)
    for at, gain in ((0.0, 0.9), (0.24, 0.65), (0.85, 0.9), (1.09, 0.65)):
        put(out, boom(52, 0.35, 12), at, gain)
    put(out, whisper(1.6, 8), 0.0, 0.3)
    t = axis(1.3)
    put(out, np.sin(TAU * (330 * t - 45 * t * t)) * np.sin(np.pi * t / 1.3) ** 2, 0.15, 0.16)
    return room(out, 0.9, 0.35, 1200)


def uncertain(variant):
    """It happens backwards, and then it did not."""
    note = [440, 392][variant]
    tone = ring([note, note * 1.5, note * 2.02], 0.9, 4)
    out = put(silence(1.5), tone[::-1], 0.0, 0.6)
    put(out, breath(1.0, 400, 2600, 0.88), 0.0, 0.4)
    put(out, ring([note * 0.5, note * 0.75], 0.5, 8), 0.92, 0.25)
    return room(out, 0.8, 0.35)


def chaos_mist():
    out = put(silence(4.0), drone([55, 58.3, 82.4, 87.3], 4.0, 2.2), 0.0, 0.55)
    put(out, breath(3.6, 120, 900, 0.35), 0.0, 0.6)
    put(out, whisper(3.4, 20), 0.4, 0.3)
    put(out, boom(38, 2.2, 1.8), 0.25, 0.9)
    return room(out, 1.4, 0.4, 900)


def settled():
    out = put(silence(2.4), breath(0.8, 300, 2400, 0.95), 0.0, 0.45)
    put(out, ring([293.7, 440, 587.3, 880], 1.6, 2.2, 0.4), 0.78, 0.6)                # one clear chord, at last
    put(out, boom(73.4, 1.2, 3), 0.78, 0.8)
    return room(out, 1.4, 0.35, 2200)


def fog_form():
    out = put(silence(2.0), breath(1.8, 90, 700, 0.4), 0.0, 0.8)
    put(out, drone([65.4, 69.3], 1.9, 1.8), 0.0, 0.5)
    put(out, breath(0.9, 900, 3200, 0.3), 0.2, 0.15)
    return room(out, 1.2, 0.4, 900)


def deal():
    out = put(silence(1.0), slide(0.3), 0.0, 0.25)
    put(out, coin(3600), 0.28, 0.4)
    put(out, knock(150, 1.2), 0.42, 0.8)
    return room(out, 0.5, 0.2)


SOUNDS = {
    'coins': (lambda: coins(0), lambda: coins(1), lambda: coins(2)),
    'stamp': (stamp,), 'gavel': (gavel,), 'deal': (deal,),
    'whispers': (lambda: whispers(0), lambda: whispers(1), lambda: whispers(2)),
    'deconstruct': (deconstruct,), 'profane': (profane,), 'truth_written': (truth_written,), 'flaw': (flaw,),
    'uncertain': (lambda: uncertain(0), lambda: uncertain(1)),
    'chaos_mist': (chaos_mist,), 'settled': (settled,), 'fog_form': (fog_form,),
}

SUBTITLES = {
    'coins': 'Coins slide', 'stamp': 'A stamp falls', 'gavel': 'A gavel falls', 'deal': 'A deal is struck',
    'whispers': 'Something whispers in the fog', 'deconstruct': 'Two things become one', 'profane': 'Something sacred breaks',
    'truth_written': 'A truth is written', 'flaw': 'A flaw wakes', 'uncertain': 'Something did not happen',
    'chaos_mist': 'The Chaos Mist rises', 'settled': 'The mist settles', 'fog_form': 'A great fog moves',
}


LOUDNESS = 10 ** (-16.5 / 20)       # the middle of the mod's other sounds, measured the way an ear hears (A-weighted)
PEAK = 0.8


def loudness(sound):
    """The loudest 0.4 seconds, A-weighted: deep bass counts for little, as it does on most speakers."""
    f2 = np.fft.rfftfreq(len(sound), 1 / SR) ** 2
    ear = 1.259 * 12194 ** 2 * f2 ** 2 / ((f2 + 20.6 ** 2) * np.sqrt((f2 + 107.7 ** 2) * (f2 + 737.9 ** 2)) * (f2 + 12194 ** 2))
    heard = np.fft.irfft(np.fft.rfft(sound) * ear, len(sound)) ** 2
    window = int(SR * 0.4)
    return math.sqrt(max(np.mean(heard[i:i + window]) for i in range(0, max(1, len(heard) - window), SR // 50)))


def finish(sound):
    """Trim it, take the boom out of the way of the rest, and bring every sound to one loudness."""
    quiet = np.nonzero(np.abs(sound) > 0.004 * np.max(np.abs(sound)))[0]
    sound = sound[:quiet[-1] + 1] - np.mean(sound)
    f = np.fft.rfftfreq(len(sound), 1 / SR)
    sound = np.fft.irfft(np.fft.rfft(sound) * (1 - 0.65 / (1 + (f / 120) ** 4)), len(sound))      # the bass 9 dB down
    n = min(len(sound) // 4, int(SR * 0.03))
    sound[-n:] *= np.linspace(1, 0, n)
    sound[:40] *= np.linspace(0, 1, 40)
    gain = min(LOUDNESS / loudness(sound), 2 * PEAK / np.max(np.abs(sound)))                       # its peaks give way, 6 dB at most
    return PEAK * np.tanh(sound * gain / PEAK) / max(np.tanh(np.max(np.abs(sound)) * gain / PEAK), 0.8)


def main(assets, only=None):
    global RNG
    folder = os.path.join(assets, 'sounds/truth')
    os.makedirs(folder, exist_ok=True)
    sounds_json, lang_path = os.path.join(assets, 'sounds.json'), os.path.join(assets, 'lang/en_us.json')
    with open(sounds_json) as f:
        events = json.load(f)
    with open(lang_path, encoding='utf-8') as f:
        lang = json.load(f)
    for number, (name, makers) in enumerate(SOUNDS.items()):
        files = []
        for i, make in enumerate(makers):
            file = name if len(makers) == 1 else f'{name}_{i + 1}'
            files.append({'name': f'circle_of_inevitability:truth/{file}'})
            if only and name not in only:
                continue
            RNG = np.random.default_rng(1349 + number * 10 + i)                        # the same every time it is made
            samples = finish(make())
            subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 's16le', '-ar', str(SR), '-ac', '1', '-i', 'pipe:0', '-c:a', 'libvorbis',
                            '-q:a', '4', '-map_metadata', '-1', os.path.join(folder, file + '.ogg')],
                           input=np.asarray(samples * 32767, dtype='<i2').tobytes(), check=True)
            print(f'sounds/truth/{file}.ogg  {len(samples) / SR:.2f} s')
        key = f'subtitles.circle_of_inevitability.truth.{name}'
        events['truth.' + name] = {'subtitle': key, 'sounds': files}
        lang[key] = SUBTITLES[name]
    with open(sounds_json, 'w') as f:
        json.dump(events, f, indent=2)
    with open(lang_path, 'w', encoding='utf-8') as f:
        f.write(json.dumps(lang, indent=2, ensure_ascii=False) + '\n')


if __name__ == '__main__':
    args = sys.argv[1:]
    only = None
    if '--only' in args:
        i = args.index('--only')
        only = set(args[i + 1].split(','))
        args = args[:i] + args[i + 2:]
    main(args[0], only)
