"""Looks at the finished sounds, since nobody here can hear: measures every .ogg, plays the songs' bars together as the game does, and
draws a sheet (spectrogram and wave of each).

python3 tools/model_gen/everlasting/sound_check.py src/main/resources/assets/circle_of_inevitability out_folder [--quiet]
    -> out_folder/sounds.png, out_folder/songs_demo.ogg (a round of each song), and a table; what is wrong is marked with !!

Looked for: clipping, a late start (over 20 ms), a loudness far from what sounds.py asked for (and next to the Second Law's sounds), and
for the songs, two rounds joined at 2.000 s and joined again with every bar up to 50 ms early or late (a server tick): a click at a seam
(a jump between two samples that the music itself does not have), a hole, or a step in level larger than those inside the bars.
"""
import os
import subprocess
import sys

import numpy as np
from PIL import Image, ImageDraw

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import sound_kit as kit  # noqa: E402
import sounds  # noqa: E402
from songs import BAR, BARS, SONGS  # noqa: E402
from sound_kit import SR, decibels  # noqa: E402


def loaded(path):
    raw = subprocess.run(['ffmpeg', '-v', 'error', '-i', path, '-f', 'f32le', '-ac', '1', '-ar', str(SR), 'pipe:1'], capture_output=True, check=True).stdout
    return np.frombuffer(raw, '<f4').astype(float)


def measured(name, s):
    peak = np.max(np.abs(s))
    begins = np.nonzero(np.abs(s) > .02 * peak)[0][0] / SR * 1000
    return dict(long=len(s) / SR, peak=peak, loud=decibels(kit.loudness(s)), begins=begins, clipped=int(np.sum(np.abs(s) > .985)))


def played(clips, rounds=2, late=0.0, random=None):
    """As the game plays them: each bar on its own, 'late' seconds off at most."""
    out = np.zeros(int(SR * BAR) * BARS * rounds + 2 * SR)
    seams = []
    for i in range(BARS * rounds):
        at = i * BAR + .05 + (random.uniform(-late, late) if late else 0)
        kit.put(out, clips[i % BARS], at)
        seams.append(at)
    return out, seams


def level(s, at, seconds=.12):
    piece = s[max(0, int(SR * at)):int(SR * (at + seconds))]
    return decibels(np.sqrt(np.mean(piece ** 2)))


def seams_of(clips, late=0.0, random=None):
    """(worst click: how much sharper than anything inside the bars, deepest hole in dB, largest step up or down in dB, the deepest hole and the
    largest step on the other beats)."""
    s, seams = played(clips, 2, late, random)
    sharp = np.abs(np.diff(s, 2))
    near = np.zeros(len(sharp), bool)
    for at in seams[1:]:
        near[int(SR * (at - .001)):int(SR * (at + .0015))] = True
    inside = np.max(sharp[~near]) or 1e-9
    click = np.max(sharp[near]) / inside
    ear = kit.ear(s)
    steps = [level(ear, at + .01) - level(ear, at - .13) for at in seams[1:]]
    within = [abs(level(ear, at + k * .25 + .01) - level(ear, at + k * .25 - .13)) for at in seams[:-1] for k in range(1, 8)]

    def hole(at):
        return min(level(ear, at + x, .03) for x in np.arange(-.08, .08, .01)) - min(level(ear, at + .4, 1.0), level(ear, at - 1.4, 1.0))
    return click, min(map(hole, seams[1:])), max(steps, key=abs), min(hole(at + k * .5) for at in seams[1:-1] for k in (1, 2, 3)), max(within)


# ------------------------------------------------------------------ the sheet

def spectrogram(s, width, height, low=45, high=12000, window=2048, depth=72):
    s = np.concatenate([np.zeros(window // 2), s, np.zeros(window)])
    at = np.linspace(0, len(s) - window - window // 2, width).astype(int)
    power = np.abs(np.fft.rfft(np.stack([s[a:a + window] * np.hanning(window) for a in at]), 4096, axis=1))
    place = np.geomspace(low, high, height)[::-1] / (SR / 4096)
    i = place.astype(int)
    db = 20 * np.log10(np.maximum(power[:, i] * (1 - place + i) + power[:, i + 1] * (place - i), 1e-6)).T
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


def sheet(path, songs_, others, wide=1900):
    song_h, cell_w, cell_h, across = 150, wide // 7, 92, 7
    rows = -(-len(others) // across)
    out = Image.new('RGB', (wide, 30 + len(songs_) * (song_h + 48) + rows * (cell_h + 38)), (26, 22, 54))
    pen, y = ImageDraw.Draw(out), 8
    pen.text((8, y), 'Everlasting: the eight songs, one round each as the game joins it (green: where a bar begins, 2 s; the fifth is the climax), then every other sound (ticks: half a second)', fill=(255, 241, 201))
    y += 20
    for gate, (s, note) in songs_.items():
        pen.text((8, y), f'song_{gate}   {note}', fill=(205, 187, 255))
        out.paste(spectrogram(s, wide - 16, song_h, 40, 9000), (8, y + 14))
        out.paste(wave(s, wide - 16, 26), (8, y + 14 + song_h))
        for bar in range(BARS + 1):
            x = 8 + bar * BAR / (len(s) / SR) * (wide - 16)
            pen.line([(x, y + 14), (x, y + 40 + song_h)], fill=(90, 240, 150))
        y += song_h + 48
    for i, (name, s) in enumerate(others.items()):
        x, top = i % across * cell_w + 4, y + i // across * (cell_h + 38)
        w = cell_w - 8
        pen.text((x, top), f'{name}  {len(s) / SR:.1f} s', fill=(205, 187, 255))
        out.paste(spectrogram(s, w, cell_h, 50), (x, top + 12))
        out.paste(wave(s, w, 20), (x, top + 12 + cell_h))
        for t in np.arange(.5, len(s) / SR, .5):
            pen.line([(x + t / (len(s) / SR) * w, top + 8 + cell_h), (x + t / (len(s) / SR) * w, top + 12 + cell_h)], fill=(90, 240, 150))
    out.quantize(96, dither=Image.Dither.NONE).save(path, optimize=True)


def main(assets, out, quiet=False):
    folder = os.path.join(assets, 'sounds', sounds.PATHWAY)
    all_ = {f: loaded(os.path.join(folder, f + '.ogg')) for n, m in sounds.SOUNDS.items() for f in sounds.files_of(n, m)}
    owner = {f: n for n, m in sounds.SOUNDS.items() for f in sounds.files_of(n, m)}
    wrong = 0
    for file, s in all_.items():
        m, name = measured(file, s), owner[file]
        song = sounds.SOUNDS[name][0] in SONGS
        asked = None if song else decibels(sounds.LOUDNESS) - sounds.QUIET.get(name, 0) + sounds.LOUD.get(name, 0)
        bad = [t for t, x in (('clips', m['clipped']), ('late', m['begins'] > 20 and 'formless' not in file), (f'asked for {asked}', asked is not None and abs(m['loud'] - asked) > 3)) if x]
        wrong += len(bad)
        if bad or not quiet:
            print(f"{file:20s} {m['long']:5.2f} s  peak {m['peak']:.2f}  loud {m['loud']:6.1f} dB  begins {m['begins']:3.0f} ms  {'!! ' + ', '.join(bad) if bad else ''}")
    print('\nsongs, two rounds joined        exact: click   hole (inside)   step (inside)     a tick early or late: click  hole   step')
    joined_, random = {}, np.random.default_rng(5)
    for gate in SONGS:
        clips = [all_[f'song_{gate}_{b}'] for b in range(1, BARS + 1)]
        a = seams_of(clips)
        many = [seams_of(clips, .05, random) for _ in range(12)]
        b = (max(x[0] for x in many), min(x[1] for x in many), max((x[2] for x in many), key=abs))
        both, _ = played(clips)
        bad = a[0] > 1.2 or (gate != 'formless' and (a[1] < a[3] - 6 or abs(a[2]) > a[4] + 3)) or np.max(np.abs(both)) > 1
        wrong += bad
        print(f"  {gate:10s}{'!!' if bad else '  '} peak {np.max(np.abs(both)):.2f}   {a[0]:5.2f} {a[1]:6.1f} ({a[3]:5.1f}) {a[2]:6.1f} ({a[4]:4.1f})                        {b[0]:5.2f} {b[1]:6.1f} {b[2]:6.1f}")
        one, _ = played(clips, 1)
        joined_[gate] = one[int(.05 * SR):int(SR * (BAR * BARS + .7))]
    pairs = [(a, b, np.max(np.abs(joined_[a] + .8 * np.roll(joined_[b], int(SR * (.35 + 2 * k)))))) for k, (a, b) in enumerate((('lead', 'gold'), ('bronze', 'mixed'), ('silver', 'tin'), ('iron', 'bronze')))]
    print('  two at once (the second softer, at another bar): peak ' + ', '.join(f'{a}+{b} {p:.2f}' for a, b, p in pairs))
    for other in ('second_law', 'blade_of_fate'):
        path = os.path.join(assets, 'sounds', other)
        theirs = [decibels(kit.loudness(loaded(os.path.join(path, f)))) for f in sorted(os.listdir(path))]
        print(f'{other:14s} loudness: quarter {np.percentile(theirs, 25):.1f}, middle {np.median(theirs):.1f}, three quarters {np.percentile(theirs, 75):.1f} dB')
    ours = [decibels(kit.loudness(s)) for s in all_.values()]
    print(f'{"everlasting":14s} loudness: quarter {np.percentile(ours, 25):.1f}, middle {np.median(ours):.1f}, three quarters {np.percentile(ours, 75):.1f} dB')
    print(f'{len(all_)} files, {sum(os.path.getsize(os.path.join(folder, f + ".ogg")) for f in all_) / 1e6:.2f} MB, {wrong} to look at')
    os.makedirs(out, exist_ok=True)
    notes = {line.split('|')[1].strip(): ', '.join(x.strip() for x in line.split('|')[2:6]) for line in sys.modules['songs'].__doc__.splitlines() if line.startswith('| ') and 'Gate' not in line}
    sheet(os.path.join(out, 'sounds.png'), {g: (s, notes.get(g, '')) for g, s in joined_.items()}, {f: s for f, s in all_.items() if sounds.SOUNDS[owner[f]][0] not in SONGS})
    gap = np.zeros(int(SR * .5))
    demo = np.concatenate([x for s in joined_.values() for x in (s, gap)])
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 's16le', '-ar', str(SR), '-ac', '1', '-i', 'pipe:0', '-c:a', 'libvorbis', '-q:a', '5', '-map_metadata', '-1', os.path.join(out, 'songs_demo.ogg')],
                   input=np.asarray(np.clip(demo, -1, 1) * 32767, dtype='<i2').tobytes(), check=True)


if __name__ == '__main__':
    main(sys.argv[1], sys.argv[2], '--quiet' in sys.argv)
