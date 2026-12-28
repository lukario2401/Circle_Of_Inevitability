"""Synthesizes the Patriarch Pathway's sounds, and writes their events into sounds.json and their subtitles into the language file.

python3 tools/model_gen/patriarch_sounds/sounds.py src/main/resources/assets/circle_of_inevitability

A coin on stone, a cork, a room full of people clapping, wood that creaks like a voice, a heartbeat, a bowstring, and at Sequence 0 a
murmur in two voices with no words in it. Needs numpy and ffmpeg (with libvorbis); mono 44.1 kHz in sounds/patriarch/. A new sound: a
function here, its line in SOUNDS, and its name in sounds/ModSounds.java (PATRIARCH). Chance is seeded by the name.
"""
import json
import os
import subprocess
import sys
import zlib

import numpy as np

SR = 44100
rng = np.random.default_rng(0)


def axis(seconds):
    return np.arange(int(SR * seconds)) / SR


def noise(seconds, low, high):
    n = int(SR * seconds)
    spectrum = np.fft.rfft(rng.standard_normal(n))
    f = np.fft.rfftfreq(n, 1 / SR)
    spectrum *= 1 / (1 + (low / np.maximum(f, 1)) ** 6) / (1 + (f / high) ** 6)
    out = np.fft.irfft(spectrum, n)
    return out / (np.abs(out).max() + 1e-9)


def ring(freqs, seconds, decay):
    t = axis(seconds)
    return sum(a * np.sin(2 * np.pi * f * t) * np.exp(-t * decay * (1 + f / 8000)) for f, a in freqs)


def put(out, part, at, gain=1.0):
    start = int(at * SR)
    end = min(len(out), start + len(part))
    if end > start:
        out[start:end] += part[:end - start] * gain
    return out


def coin():
    out = np.zeros(int(SR * .8))
    for at, gain in ((0, 1), (.13, .55), (.22, .35), (.28, .22), (.32, .14)):
        put(out, ring(((3150, 1), (4720, .6), (6400, .35)), .4, 14) + noise(.4, 1500, 9000) * np.exp(-axis(.4) * 180) * .6, at, gain)
    return out


def cork():
    out = np.zeros(int(SR * .35))
    t = axis(.09)
    put(out, np.sin(2 * np.pi * np.cumsum(420 * (1 + 1.4 * (t / .09) ** .6)) / SR) * np.exp(-t * 34), .02)
    put(out, noise(.02, 600, 6000) * np.exp(-axis(.02) * 200), .01, .7)
    return put(out, noise(.2, 300, 2400) * np.exp(-axis(.2) * 18), .03, .25)


def applause():
    long = 2.2
    out = np.zeros(int(SR * long))
    swell = lambda x: min(1, x / .35) * min(1, (long - x) / .9)
    for _ in range(420):
        at = rng.uniform(0, long - .06)
        clap = noise(.05, rng.uniform(600, 1100), rng.uniform(2500, 5500)) * np.exp(-axis(.05) * rng.uniform(90, 160))
        put(out, clap, at, rng.uniform(.3, 1) * swell(at))
    return out


def voiced(seconds, base, bend, formants, rough, seed_rate):
    """A buzz through two or three resonances: something that sounds as if it spoke."""
    t = axis(seconds)
    pitch = base * (1 + bend * np.sin(np.pi * t / seconds)) * (1 + rough * noise(seconds, 2, seed_rate))
    phase = np.cumsum(pitch) / SR
    buzz = 2 * (phase % 1) - 1
    spectrum = np.fft.rfft(buzz)
    f = np.fft.rfftfreq(len(buzz), 1 / SR)
    shape = sum(a / (1 + ((f - centre) / width) ** 2) for centre, width, a in formants)
    out = np.fft.irfft(spectrum * shape, len(buzz))
    return out / (np.abs(out).max() + 1e-9)


def creak_voice():
    t = axis(1.5)
    wood = voiced(1.5, 46, .7, ((520, 90, 1), (1150, 130, .6), (2400, 200, .25)), .35, 30)
    grain = .55 + .45 * np.maximum(0, np.sin(2 * np.pi * np.cumsum(9 + 7 * np.sin(2 * np.pi * .8 * t)) / SR))
    return wood * grain * np.sin(np.pi * np.minimum(1, t / 1.5)) ** .5


def heartbeat():
    out = np.zeros(int(SR * 1.1))
    for at, f, gain in ((0, 62, 1), (.27, 52, .8), (.78, 62, .5)):
        t = axis(.25)
        put(out, np.sin(2 * np.pi * np.cumsum(f * (1 + np.exp(-t * 40))) / SR) * np.exp(-t * 20) + noise(.25, 30, 220) * np.exp(-t * 35) * .4, at, gain)
    return out


def bow_draw():
    t = axis(1.2)
    ticks = np.zeros(len(t))
    at = 0.02
    while at < 1.15:
        put(ticks, ring(((230 + 260 * at, 1), (900 + 500 * at, .5)), .05, 90) + noise(.05, 700, 3000) * np.exp(-axis(.05) * 150) * .5, at, .3 + .6 * at)
        at += max(.022, .12 - .085 * at)
    return ticks + noise(1.2, 200, 900) * (t / 1.2) ** 2 * .15


def bowstring():
    t = axis(.7)
    pluck = sum(np.sin(2 * np.pi * 148 * h * (1 + .03 * np.exp(-t * 30)) * t) / h ** 1.2 * np.exp(-t * (6 + 3 * h)) for h in range(1, 9))
    out = np.zeros(int(SR * .7))
    put(out, pluck, 0)
    put(out, noise(.25, 900, 7000) * np.exp(-axis(.25) * 22), 0, .5)
    return out


def murmur():
    long = 3.0
    t = axis(long)
    out = np.zeros(len(t))
    for base, formants, rate, at in ((88, ((420, 100, 1), (980, 160, .5)), 3.1, 0), (131, ((560, 110, 1), (1400, 200, .4)), 4.3, .11)):
        voice = voiced(long - at, base, .12, formants, .08, 9)
        syllables = .35 + .65 * np.abs(noise(long - at, 1.5, rate))
        put(out, voice * syllables, at, .7)
    return out * np.minimum(1, t / .5) * np.minimum(1, (long - t) / .8)


# name: (maker, variations, loudness, subtitle)
SOUNDS = {
    "coin": (coin, 2, .8, "A coin rings on stone"),
    "cork": (cork, 2, .8, "A cork is pulled"),
    "applause": (applause, 1, .75, "A room applauds"),
    "creak_voice": (creak_voice, 3, .8, "Wood creaks like a voice"),
    "heartbeat": (heartbeat, 1, .95, "A heart beats"),
    "bow_draw": (bow_draw, 1, .7, "A bowstring creaks"),
    "bowstring": (bowstring, 1, .85, "A bowstring snaps"),
    "murmur": (murmur, 2, .7, "Two voices murmur"),
}


def main(assets):
    global rng
    folder = os.path.join(assets, "sounds", "patriarch")
    os.makedirs(folder, exist_ok=True)
    events_path, lang_path = os.path.join(assets, "sounds.json"), os.path.join(assets, "lang", "en_us.json")
    events = json.load(open(events_path, encoding="utf-8"))
    lang = json.load(open(lang_path, encoding="utf-8"))
    for name, (make, many, loud, words) in SOUNDS.items():
        files = []
        for i in range(many):
            rng = np.random.default_rng(zlib.crc32(f"{name}{i}".encode()))
            data = make()
            data = data / (np.abs(data).max() + 1e-9) * loud
            fade = min(len(data), 400)
            data[-fade:] *= np.linspace(1, 0, fade)
            file = f"{name}_{i + 1}" if many > 1 else name
            subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-f", "f32le", "-ar", str(SR), "-ac", "1", "-i", "-",
                            "-c:a", "libvorbis", "-q:a", "4", os.path.join(folder, file + ".ogg")], input=data.astype(np.float32).tobytes(), check=True)
            files.append({"name": f"circle_of_inevitability:patriarch/{file}"})
        key = f"subtitles.circle_of_inevitability.patriarch.{name}"
        events[f"patriarch.{name}"] = {"subtitle": key, "sounds": files}
        lang[key] = words
    for path, value in ((events_path, events), (lang_path, lang)):
        with open(path, "w", encoding="utf-8") as out:
            json.dump(value, out, indent=2, ensure_ascii=False)
            out.write("\n")


if __name__ == "__main__":
    main(sys.argv[1])
