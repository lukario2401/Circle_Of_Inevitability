"""Looks at the finished sounds, since nobody here can hear: measures every .ogg and draws sheets (spectrogram and wave of each).

python3 tools/model_gen/tail_devourer_sounds/sound_check.py src/main/resources/assets/circle_of_inevitability out_folder [--quiet] [--big bite,stove_begins]
    -> out_folder/sounds_1.png ... (white lines: the ticks in HITS), and a table; what is wrong is marked with !!
    --big draws only these (names or beginnings of names), large, into out_folder/big.png

Looked for: clipping, a late start (over 25 ms, or 55 if it leads up to a hit), a loudness far from what sounds.py asked for (unless its peaks
allow no more), a hit that does not come when it is seen
(more than 40 ms off its tick, or hardly louder than what was before it), a sound that small speakers would swallow (almost nothing above
250 Hz), one that is shrill (most of what the ear gets lies between 2.5 and 6 kHz), a whistle (one single tone is nearly all of it), a click
at the end. What runs on (RUNS) is played four times in a row as the game does it, also with each a tick early or late: a hole or a
bump at a seam that is larger than those inside. Then the loudness of the whole set next to that of the Everlasting and the Second Law.
"""
import os
import subprocess
import sys

import numpy as np
from PIL import Image, ImageDraw

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import sounds  # noqa: E402
from belly import SR, kit  # noqa: E402

SHRILL_OK = {'season_ice', 'season_salt', 'carve_shot', 'clean_plate', 'serve', 'pairing_friend'}      # ice, steel and glass may be


def loaded(path):
    raw = subprocess.run(['ffmpeg', '-v', 'error', '-i', path, '-f', 'f32le', '-ac', '1', '-ar', str(SR), 'pipe:1'], capture_output=True, check=True).stdout
    return np.frombuffer(raw, '<f4').astype(float)


def hit(ear, at, reach=.075, window=.02):
    """(how many ms the largest step up near 'at' is off, by how many dB it is louder after it than before)."""
    sums = np.concatenate([[0], np.cumsum(ear ** 2)])

    def power(a, b):
        a, b = max(0, min(len(ear), int(SR * a))), max(0, min(len(ear), int(SR * b)))
        return (sums[b] - sums[a]) / (SR * window) + 1e-9
    places = np.arange(max(0, at - reach), at + reach, .002)
    steps = [(power(t, t + window) - power(t - window, t), t) for t in places]
    best = max(steps)[1]
    return (best - at) * 1000, 10 * np.log10(power(best, best + window) / power(best - window, best))


def measured(s):
    ear = kit.ear(s)
    power, f = np.abs(np.fft.rfft(ear)) ** 2, np.fft.rfftfreq(len(s), 1 / SR)
    whole = power.sum()
    peak = np.max(np.abs(s))
    near = [power[a:a + max(1, int(12 * len(s) / SR))].sum() for a in [max(0, int(np.argmax(power)) - int(6 * len(s) / SR))]]
    return dict(long=len(s) / SR, peak=peak, loud=kit.decibels(kit.loudness(s)), begins=np.nonzero(np.abs(s) > .02 * peak)[0][0] / SR * 1000, ear=ear,
                small=power[f > 250].sum() / whole, shrill=power[(f > 2500) & (f < 6000)].sum() / whole, whistle=near[0] / whole, ends=np.max(np.abs(s[-60:])) / peak)


def seams(clips, ticks, late=0.0, random=np.random.default_rng(3)):
    """(the deepest hole at a seam in dB, the highest bump) against the middle level, and the same for everywhere else."""
    every, count = ticks * sounds.TICK, 6
    out = np.zeros(int(SR * (every * count + 4)))
    for i in range(count):
        kit.put(out, clips[i % len(clips)], every * i + .06 + random.uniform(-late, late))
    ear = kit.ear(out)
    step = min(.2, every / 3)
    at = np.arange(every * .9, every * (count - .2), step / 4)
    level = np.array([10 * np.log10(np.mean(ear[int(SR * t):int(SR * (t + step))] ** 2) + 1e-12) for t in at])
    level -= np.median(level)
    near = np.array([min(abs(t + step / 2 - .06 - every * i - .17) for i in range(1, count)) < .2 for t in at])
    inside = level[~near] if (~near).any() else level
    return level[near].min(), level[near].max(), inside.min(), inside.max()


# ------------------------------------------------------------------ the sheet

def spectrogram(s, width, height, low=40, high=14000, window=2048, depth=75):
    s = np.concatenate([np.zeros(window // 2), s, np.zeros(window)])
    at = np.linspace(0, len(s) - window - window // 2, width).astype(int)
    power = np.abs(np.fft.rfft(np.stack([s[a:a + window] * np.hanning(window) for a in at]), 4096, axis=1))
    edges = np.geomspace(low, high, height + 1) / (SR / 4096)
    rows = [power[:, max(1, int(edges[j])):max(int(edges[j]) + 1, int(np.ceil(edges[j + 1])))].max(1) for j in range(height)]          # the loudest in each row, or thin tones are missed
    db = 20 * np.log10(np.maximum(np.stack(rows[::-1]), 1e-6))
    x = np.clip((db - db.max() + depth) / depth, 0, 1)[..., None]
    stops = np.array(((11, 9, 20), (38, 30, 92), (124, 74, 190), (236, 132, 170), (255, 224, 170), (255, 252, 236)), float)
    k = np.minimum((x[..., 0] * 5).astype(int), 4)
    return Image.fromarray((stops[k] + (stops[k + 1] - stops[k]) * (x * 5 - k[..., None])).astype(np.uint8))


def wave(s, width, height):
    out = Image.new('RGB', (width, height), (17, 14, 32))
    pen, edges = ImageDraw.Draw(out), np.linspace(0, len(s), width + 1).astype(int)
    for x in range(width):
        piece = s[edges[x]:edges[x + 1]]
        if len(piece):
            pen.line([(x, height / 2 - piece.max() * height / 2), (x, height / 2 - piece.min() * height / 2)], fill=(167, 139, 250))
    return out


def sheet(path, all_, hits, across, cell_w, cell_h):
    rows = -(-len(all_) // across)
    out = Image.new('RGB', (across * cell_w, rows * (cell_h + 46)), (26, 22, 54))
    pen = ImageDraw.Draw(out)
    for i, (file, s) in enumerate(all_.items()):
        x, y, w, long = i % across * cell_w + 4, i // across * (cell_h + 46), cell_w - 8, len(s) / SR
        pen.text((x, y), f'{file}  {long:.2f} s', fill=(255, 241, 201))
        out.paste(spectrogram(s, w, cell_h), (x, y + 13))
        out.paste(wave(s, w, 28), (x, y + 13 + cell_h))
        for f in (100, 300, 1000, 3000, 8000):
            at = y + 13 + cell_h * (1 - np.log(f / 40) / np.log(350))
            pen.line([(x, at), (x + 5, at)], fill=(90, 240, 150))
        for tick in hits.get(file, ()):
            at = x + tick * sounds.TICK / long * w
            pen.line([(at, y + 13), (at, y + 41 + cell_h)], fill=(255, 255, 255))
        for t in np.arange(.1, long, .1):
            pen.line([(x + t / long * w, y + (5 if round(t * 10) % 5 == 0 else 9) + cell_h), (x + t / long * w, y + 13 + cell_h)], fill=(90, 240, 150))
    out.quantize(96, dither=Image.Dither.NONE).save(path, optimize=True)


def main(assets, out, quiet=False, big=None):
    folder = os.path.join(assets, 'sounds', sounds.PATHWAY)
    owner = {f: n for n, m in sounds.SOUNDS.items() for f in sounds.files_of(n, m)}
    if big:
        owner = {f: n for f, n in owner.items() if any(f == b or f.startswith(b) for b in big)}
    all_ = {f: loaded(os.path.join(folder, f + '.ogg')) for f in owner}
    os.makedirs(out, exist_ok=True)
    hits = {f: sounds.HITS.get(n, ()) for f, n in owner.items()}
    wrong = 0
    for file, s in all_.items():
        name, m = owner[file], measured(s)
        asked = kit.decibels(sounds.LOUDNESS) - sounds.QUIET.get(name, 0) + sounds.LOUD.get(name, 0)
        found = [(t, *hit(m['ear'], t * sounds.TICK)) for t in hits[file] if t]
        bad = [t for t, x in (('clips', np.sum(np.abs(s) > .985) or m['peak'] > .95), ('late', m['begins'] > (55 if found else 25) and name not in sounds.SOFT_START and name not in sounds.RUNS), (f'asked for {asked:.1f}', abs(m['loud'] - asked) > 2.5 and m['peak'] < .7),
                              (f"dull {m['small']:.2f}", m['small'] < .3), (f"shrill {m['shrill']:.2f}", m['shrill'] > .55 and name not in SHRILL_OK),
                              (f"whistle {m['whistle']:.2f}", m['whistle'] > .45), ('ends hard', m['ends'] > .05)) if x]
        bad += [f'tick {t}: {off:+.0f} ms, {up:.0f} dB' for t, off, up in found if abs(off) > 40 or up < 4]
        wrong += len(bad)
        if bad or not quiet:
            print(f"{file:26s} {m['long']:5.2f} s  peak {m['peak']:.2f}  loud {m['loud']:6.1f} dB  begins {m['begins']:3.0f} ms  above 250 Hz {m['small']:.2f}  shrill {m['shrill']:.2f}  whistle {m['whistle']:.2f}  "
                  + ' '.join(f'{t}:{off:+.0f}ms/{up:.0f}dB' for t, off, up in found) + ('  !! ' + ', '.join(bad) if bad else ''))
    for name, ticks in sounds.RUNS.items():
        clips = [all_[f] for f in sounds.files_of(name, sounds.SOUNDS[name]) if f in all_]
        if clips:
            low, high, low_in, high_in = seams(clips, ticks)
            low_late, high_late, _, _ = seams(clips, ticks, .05)
            bad = low < min(-4, low_in - 2) or high > max(4, high_in + 2)
            wrong += bad
            print(f"runs on: {name:14s} every {ticks} ticks: at the seams {low:+.1f} to {high:+.1f} dB, inside {low_in:+.1f} to {high_in:+.1f}, a tick off {low_late:+.1f} to {high_late:+.1f}{'  !! seam' if bad else ''}")
    if big:
        sheet(os.path.join(out, 'big.png'), all_, hits, min(3, len(all_)), 620, 230)
        return
    for page in range(-(-len(all_) // 56)):
        sheet(os.path.join(out, f'sounds_{page + 1}.png'), dict(list(all_.items())[page * 56:page * 56 + 56]), hits, 7, 276, 100)
    for other in ('everlasting', 'second_law', sounds.PATHWAY):
        path = os.path.join(assets, 'sounds', other)
        if os.path.isdir(path):
            theirs = [kit.decibels(kit.loudness(loaded(os.path.join(path, f)))) for f in sorted(os.listdir(path))]
            print(f'{other:14s} {len(theirs):3d} files, loudness: quarter {np.percentile(theirs, 25):.1f}, middle {np.median(theirs):.1f}, three quarters {np.percentile(theirs, 75):.1f}, loudest {max(theirs):.1f} dB')
    print(f'{len(all_)} files, {sum(os.path.getsize(os.path.join(folder, f + ".ogg")) for f in all_) / 1e6:.2f} MB, {wrong} to look at')


if __name__ == '__main__':
    args = sys.argv[1:]
    chosen = args[args.index('--big') + 1].split(',') if '--big' in args else None
    main(args[0], args[1], '--quiet' in args, chosen)
