"""Synthesizes the Black Emperor Pathway's sounds, and writes their events into sounds.json and their subtitles into the language file.

python3 tools/model_gen/black_emperor_sounds/sounds.py src/main/resources/assets/circle_of_inevitability

A page that is turned, somebody clearing their throat, a coin on wood, a door that closes where there is none, a chord going out of tune, many
people kneeling down at once, stone on stone, and his voice, which is quiet. Needs numpy and ffmpeg (with libvorbis); mono 44.1 kHz in
sounds/black_emperor_pathway/. A new sound: a function here, its line in SOUNDS, and its name in sounds/ModSounds.java (BLACK_EMPEROR_PATHWAY).
Chance is seeded by the name.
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


def page():
    t = axis(.5)
    sweep = noise(.5, 900, 9000) * (.15 + np.abs(noise(.5, 20, 90))) * np.sin(np.pi * np.minimum(1, t / .42)) ** 1.5
    snap = noise(.05, 1500, 8000) * np.exp(-axis(.05) * 90)
    return put(sweep.copy(), snap, .36, .8)


def throat():
    out = np.zeros(int(SR * .95))
    for at, long, base, gain in ((0, .3, 118, .7), (.42, .42, 104, 1)):
        t = axis(long)
        rasp = voiced(long, base, -.25, ((380, 120, 1), (900, 180, .6), (2100, 300, .25)), .5, 45)
        put(out, (rasp * .7 + noise(long, 300, 2600) * .45) * np.sin(np.pi * t / long) ** .7, at, gain)
    return out


def coin():
    out = np.zeros(int(SR * .9))
    for at, gain in ((0, 1), (.16, .6), (.28, .4), (.36, .28), (.42, .2), (.46, .15), (.49, .1)):
        put(out, ring(((2450, .7), (3900, .45), (5600, .2)), .3, 22) + ring(((185, 1), (290, .5)), .3, 45) * .8 + noise(.3, 300, 3000) * np.exp(-axis(.3) * 160) * .5, at, gain)
    return out


def door():
    out = np.zeros(int(SR * 1.5))
    t = axis(.9)
    put(out, np.sin(2 * np.pi * 58 * t) * np.exp(-t * 9) + np.sin(2 * np.pi * 91 * t) * np.exp(-t * 13) * .6 + noise(.9, 40, 700) * np.exp(-t * 16) * .7, .18)
    put(out, noise(.06, 900, 5000) * np.exp(-axis(.06) * 70), .16, .5)
    put(out, ring(((1300, .5), (2150, .3)), .2, 40), .42, .35)                       # the lock
    return put(out, noise(1.1, 30, 240) * np.exp(-axis(1.1) * 4), .25, .3)          # a room that is not there


def out_of_tune():
    long = 2.2
    t = axis(long)
    slide = np.minimum(1, t / 1.6) ** 2
    out = sum(np.sin(2 * np.pi * np.cumsum(f * (1 + d * slide)) / SR) / k + .3 * np.sin(4 * np.pi * np.cumsum(f * (1 + d * slide)) / SR) / k
              for f, d, k in ((196, -.055, 1), (246.9, .04, 1.1), (293.7, -.09, 1.2), (392, .025, 1.6)))
    return out * np.minimum(1, t / .06) * np.exp(-t * 1.1) * np.minimum(1, (long - t) / .5)


def kneel():
    out = np.zeros(int(SR * 1.4))
    for _ in range(46):
        at = .05 + abs(rng.normal(0, .16)) + rng.uniform(0, .1)
        t = axis(.18)
        thud = np.sin(2 * np.pi * rng.uniform(55, 105) * t) * np.exp(-t * 34) + noise(.18, 80, 900) * np.exp(-t * 45) * .6
        put(out, thud, at, rng.uniform(.35, 1))
    return put(out, noise(.9, 600, 4000) * np.exp(-axis(.9) * 5) * np.minimum(1, axis(.9) / .1), 0, .12)


def stone():
    long = 1.6
    t = axis(long)
    grind = noise(long, 70, 1400) * (.35 + np.abs(noise(long, 6, 26))) * np.sin(np.pi * np.minimum(1, t / 1.25)) ** .6
    out = grind * .8
    bump = axis(.4)
    return put(out, np.sin(2 * np.pi * 62 * bump) * np.exp(-bump * 14) + noise(.4, 60, 1600) * np.exp(-bump * 26) * .6, 1.12, 1.1)


def voice():
    long = 3.2
    t = axis(long)
    out = np.zeros(len(t))
    for base, at, gain in ((72, 0, 1), (108, .03, .35), (54, .06, .5)):
        words = voiced(long - at, base, -.12, ((400, 90, 1), (1050, 140, .5), (2300, 260, .12)), .04, 7)
        put(out, words * (.25 + .75 * np.abs(noise(long - at, 1, 3.4))), at, gain)
    return out * np.minimum(1, t / .3) * np.minimum(1, (long - t) / 1.1)


# name: (maker, variations, loudness, subtitle)
SOUNDS = {
    "page": (page, 3, .7, "A page is turned"),
    "throat": (throat, 2, .75, "Somebody clears their throat"),
    "coin": (coin, 2, .8, "A coin falls on wood"),
    "door": (door, 1, .95, "A door closes where there is none"),
    "out_of_tune": (out_of_tune, 1, .8, "A chord goes out of tune"),
    "kneel": (kneel, 2, .9, "Many people kneel down"),
    "stone": (stone, 2, .85, "Stone is laid on stone"),
    "voice": (voice, 1, .8, "Somebody speaks very quietly"),
}


def main(assets):
    global rng
    folder = os.path.join(assets, "sounds", "black_emperor_pathway")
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
            files.append({"name": f"circle_of_inevitability:black_emperor_pathway/{file}"})
        key = f"subtitles.circle_of_inevitability.black_emperor_pathway.{name}"
        events[f"black_emperor_pathway.{name}"] = {"subtitle": key, "sounds": files}
        lang[key] = words
    for path, value in ((events_path, events), (lang_path, lang)):
        with open(path, "w", encoding="utf-8") as out:
            json.dump(value, out, indent=2, ensure_ascii=False)
            out.write("\n")


if __name__ == "__main__":
    main(sys.argv[1])
