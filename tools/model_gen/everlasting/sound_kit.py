"""The workbench of the Everlasting Pathway's sounds: numpy only, everything made from scratch, the same every time (seed(n)).

    from sound_kit import *
    out = silence(1.5)                                    seconds of nothing, 44.1 kHz mono
    put(out, sing('A4 1 ma, C5 2 o', 'alto', .5), 0)      a voice without words; .5 = seconds for one beat
    put(out, choir('A3 4 o', 'bass', .5, count=8), 0, .6)
    out = room(out, 1.4, .3)                              a hall

The voice (sing, choir, tongue) is a glottal pulse whose pitch slides, shakes and wavers like a throat's (throat), with breath in
it, heard through a mouth that moves from vowel to vowel (mouth): five resonances for each vowel, other ones for a bass, a tenor,
an alto and a soprano. A score is written 'pitch beats syllable [loudness]', separated by commas; r is a rest. A syllable is a
consonant (or none: tied to the note before) and one or two vowels (two: it goes from the one to the other):
vowels a o u (oo) i (ee) e, and x (a neutral uh) and M (a closed mouth, humming); consonants m n l w y r v b d g h t k p s z S (sh)
f T (th) x- is not one. tongue() makes such syllables up by itself: speech and whispers in no language.
Around it: strings bowed and plucked, brass, a music box, bells, glass, drums, wood, stone, paper, breath, wind, and tools that
bend, reverse and filter (bent, tone, opening). Used by sounds.py and songs.py.
"""
import math

import numpy as np

SR = 44100
TAU = math.tau
STEP = 64                                       # a throat is steered every 64 samples (1.5 ms), a mouth every 256
NAMES = {n: i for i, n in enumerate(('C', 'C#', 'D', 'Eb', 'E', 'F', 'F#', 'G', 'G#', 'A', 'Bb', 'B'))}
NAMES.update({'Db': 1, 'D#': 3, 'Gb': 6, 'Ab': 8, 'A#': 10})
_rng = np.random.default_rng(1)


def seed(number):
    global _rng
    _rng = np.random.default_rng(number)


def chance(low=0.0, high=1.0):
    return _rng.uniform(low, high)


def pick(things):
    return things[int(_rng.integers(0, len(things)))]


def bell_curve(width):
    """By chance, near 0, seldom further than twice the width."""
    return float(np.clip(_rng.normal(0, width), -2.2 * width, 2.2 * width))


# ------------------------------------------------------------------ time, pitch, lines

def silence(seconds):
    return np.zeros(int(SR * seconds))


def axis(seconds):
    return np.arange(int(SR * seconds)) / SR


def put(out, sound, at=0.0, gain=1.0):
    start = int(SR * at)
    if start < 0:
        sound, start = sound[-start:], 0
    end = min(len(out), start + len(sound))
    if end > start:
        out[start:end] += sound[:end - start] * gain
    return out


def midi(note):
    """'A4' -> 69; a number is one already."""
    return NAMES[note[:-1]] + 12 * (int(note[-1]) + 1) if isinstance(note, str) else float(note)


def hz(note):
    """'A4' -> 440; a number is a frequency already."""
    return 440 * 2 ** ((midi(note) - 69) / 12) if isinstance(note, str) else float(note)


def smooth(x):
    x = np.clip(x, 0, 1)
    return x * x * (3 - 2 * x)


def line(seconds, *points):
    """A value for every sample through (time, value)."""
    return np.interp(axis(seconds), [p[0] for p in points], [p[1] for p in points])


def shape(seconds, attack=.01, release=.1, power=1.0):
    """Up in 'attack', down at the end in 'release'."""
    t = axis(seconds)
    return (smooth(t / max(attack, 1e-4)) * smooth((seconds - t) / max(release, 1e-4))) ** power


def dies(seconds, speed, attack=.002):
    """Struck: there at once, and gone at 'speed' (a second)."""
    t = axis(seconds)
    return np.exp(-t * speed) * np.minimum(1, t / attack)


def hill(seconds, peak=.5, rise=1.5, fall=1.5):
    t = axis(seconds) / seconds
    return np.where(t < peak, (t / peak) ** rise, (np.maximum(0, 1 - t) / (1 - peak)) ** fall)


def wander(seconds, speed):
    """A slow random wandering, about -1..1."""
    points = _rng.normal(0, .5, int(seconds * speed) + 4)
    return np.interp(axis(seconds) * speed, np.arange(len(points)), points)


def _fast(n):
    """The next length an FFT likes."""
    best = 1 << (n - 1).bit_length()
    for five in (1, 5, 25):
        for three in (1, 3, 9, 27):
            size = five * three
            while size < n:
                size *= 2
            best = min(best, size)
    return best


def even(sound):
    """Peak 1."""
    return sound / max(1e-9, np.max(np.abs(sound)))


# ------------------------------------------------------------------ noise and filters

def noise(seconds, low, high, steep=4):
    """Noise between two frequencies (soft edges), peak 1."""
    n = max(8, int(SR * seconds))
    size = _fast(n)
    f = np.fft.rfftfreq(size, 1 / SR)
    spectrum = np.fft.rfft(_rng.standard_normal(size)) / (1 + (low / np.maximum(f, 1)) ** steep) / (1 + (f / high) ** steep)
    return even(np.fft.irfft(spectrum, size)[:n])


def tone(sound, *points):
    """An equaliser through (frequency, dB)."""
    size = _fast(len(sound) + 2048)
    f = np.maximum(np.fft.rfftfreq(size, 1 / SR), 1)
    db = np.interp(np.log(f), [math.log(p[0]) for p in points], [p[1] for p in points])
    return np.fft.irfft(np.fft.rfft(sound, size) * 10 ** (db / 20), size)[:len(sound)]


def through(sound, *peaks, floor=.02):
    """Heard through something with these resonances: (frequency, width, gain)."""
    size = _fast(len(sound) + 2048)
    f = np.fft.rfftfreq(size, 1 / SR)
    ways = floor + sum(g / (1 + 1j * (f - c) / w) * (-1) ** i for i, (c, w, g) in enumerate(peaks))
    return even(np.fft.irfft(np.fft.rfft(sound, size) * ways, size)[:len(sound)])


HOP, WINDOW, SIZE = 256, 1024, 2048
_HANN = (np.sin(math.pi * (np.arange(WINDOW) + .5) / WINDOW) ** 2 / 2).astype(np.float32)        # four of them lie over each other: sum 1
_BINS = np.fft.rfftfreq(SIZE, 1 / SR).astype(np.float32)


def moving(sound, gains):
    """A filter that changes: gains(times) gives for each time (seconds, one row each) what every one of _BINS is multiplied with."""
    padded = np.concatenate([np.zeros(WINDOW), sound, np.zeros(SIZE + WINDOW)]).astype(np.float32)
    count = (len(sound) + 2 * WINDOW) // HOP
    pieces = np.lib.stride_tricks.sliding_window_view(padded, WINDOW)[::HOP][:count] * _HANN
    times = (np.arange(count) * HOP - WINDOW / 2) / SR
    heard = np.fft.irfft(np.fft.rfft(pieces, SIZE, axis=1) * gains(times), SIZE, axis=1)
    out = np.zeros(count * HOP + SIZE)
    for i in range(SIZE // HOP):
        out[i * HOP:(i + count) * HOP] += heard[:, i * HOP:(i + 1) * HOP].ravel()
    return out[WINDOW:WINDOW + len(sound)]


def opening(sound, *points, steep=4):
    """A lid that opens or closes: only what lies below a frequency is heard, through (time, frequency)."""
    def gains(times):
        cut = np.exp(np.interp(times, [p[0] for p in points], [math.log(p[1]) for p in points]))[:, None]
        return (1 / (1 + (_BINS[None] / cut) ** steep)).astype(np.float32)
    return moving(sound, gains)


def bent(sound, semitones):
    """Read faster or slower: a bend for every sample (or (time, semitones) points as a list)."""
    if isinstance(semitones, (list, tuple)):
        semitones = line(len(sound) / SR, *semitones)
    at = np.cumsum(2 ** (semitones / 12)) - 1
    return np.interp(at, np.arange(len(sound)), sound, right=0)


def rung(sound, freq, wet=1.0):
    """Multiplied with a tone: a voice that no throat has. freq: a number or a value for every sample."""
    phase = TAU * np.cumsum(np.broadcast_to(freq, len(sound))) / SR
    return sound * (1 - wet) + sound * np.sin(phase) * wet * 1.4


def hard(sound, drive=2.5):
    """Pressed flat: a deep blow gets the overtones a small speaker can play."""
    return np.tanh(even(sound) * drive) / math.tanh(drive)


_halls = {}


def room(sound, tail=1.2, wet=.3, dark=3200, near=.012, size=None):
    """A hall: 'tail' seconds until it is quiet, 'dark' the highest it throws back. The high dies first, as it does in stone.
    The same hall sounds the same for everything in it, so bars of a song meet in it without a seam."""
    key = (tail, dark, near)
    if key not in _halls:
        n = int(SR * tail)
        own = np.random.default_rng(int(tail * 1000) + int(dark))
        t = np.arange(n) / SR
        f = np.fft.rfftfreq(n, 1 / SR)
        impulse = np.zeros(n)
        for low, high, speed in ((90, 500, 5.6), (500, 1800, 6.6), (1800, 7000, 9.5)):
            band = np.fft.rfft(own.standard_normal(n)) / (1 + (low / np.maximum(f, 1)) ** 4) / (1 + (f / high) ** 4) / (1 + (f / dark) ** 4)
            impulse += np.fft.irfft(band, n) * np.exp(-t * speed / tail)
        impulse *= np.clip(t / near - .4, 0, 1)                       # the walls are a little way off
        for _ in range(7):                                             # the first of them throws it back as it is
            at = int(SR * own.uniform(near, near + .06))
            if at < n:
                impulse[at] += own.choice((-1, 1)) * own.uniform(3, 6) * np.std(impulse[:n // 6 + 1])
        _halls[key] = impulse / math.sqrt(np.sum(impulse ** 2))
    impulse = _halls[key]
    end = min(1100, len(sound) // 8)                                   # what is cut off at the end of the paper does not click
    sound = np.concatenate([sound[:-end], sound[-end:] * np.linspace(1, 0, end)])
    length = size or len(sound) + len(impulse)
    whole = _fast(len(sound) + len(impulse))
    echo = np.fft.irfft(np.fft.rfft(sound, whole) * np.fft.rfft(impulse, whole), whole)[:length]
    out = np.zeros(length)
    out[:min(length, len(sound))] = sound[:length]
    out[:len(echo)] += echo * wet * 1.2
    return out


def echoes(sound, gap, count, fade=.6, darker=.7):
    """It comes back, 'count' times, each time weaker and duller."""
    out = np.concatenate([sound, np.zeros(int(SR * gap * count) + 1)])
    again, cut = sound, 9000
    for i in range(1, count + 1):
        cut *= darker
        again = tone(again, (100, 0), (cut, 0), (cut * 2.5, -30))
        put(out, again, gap * i, fade ** i)
    return out


def back(sound, power=1.0):
    """Backwards."""
    return sound[::-1] * np.linspace(0, 1, len(sound)) ** (power - 1) if power > 1 else sound[::-1]


# ------------------------------------------------------------------ the voice

# five resonances of a mouth: where they lie, how loud (dB), how wide
VOWELS = {
    'bass': {'a': ((600, 1040, 2250, 2450, 2750), (0, -7, -9, -9, -20), (60, 70, 110, 120, 130)),
             'e': ((400, 1620, 2400, 2800, 3100), (0, -12, -9, -12, -18), (45, 80, 100, 120, 120)),
             'i': ((250, 1750, 2600, 3050, 3340), (0, -24, -16, -22, -28), (55, 90, 100, 120, 120)),
             'o': ((400, 750, 2400, 2600, 2900), (0, -9, -19, -18, -36), (45, 80, 100, 120, 120)),
             'u': ((350, 600, 2400, 2675, 2950), (0, -14, -28, -26, -34), (45, 80, 100, 120, 120))},
    'tenor': {'a': ((650, 1080, 2650, 2900, 3250), (0, -6, -7, -8, -22), (80, 90, 120, 130, 140)),
              'e': ((400, 1700, 2600, 3200, 3580), (0, -14, -12, -14, -20), (70, 80, 100, 120, 120)),
              'i': ((290, 1870, 2800, 3250, 3540), (0, -15, -18, -20, -30), (45, 90, 100, 120, 120)),
              'o': ((400, 800, 2600, 2800, 3000), (0, -9, -12, -12, -26), (65, 80, 100, 130, 135)),
              'u': ((350, 600, 2700, 2900, 3300), (0, -15, -19, -17, -28), (50, 70, 100, 120, 120))},
    'alto': {'a': ((800, 1150, 2800, 3500, 4950), (0, -4, -20, -30, -54), (80, 90, 120, 130, 140)),
             'e': ((400, 1600, 2700, 3300, 4950), (0, -20, -27, -32, -56), (60, 80, 120, 150, 200)),
             'i': ((350, 1700, 2700, 3700, 4950), (0, -18, -26, -32, -56), (55, 100, 120, 150, 200)),
             'o': ((450, 800, 2830, 3500, 4950), (0, -8, -17, -28, -52), (70, 80, 100, 130, 135)),
             'u': ((325, 700, 2530, 3500, 4950), (0, -11, -28, -38, -60), (55, 65, 170, 180, 200))},
    'soprano': {'a': ((800, 1150, 2900, 3900, 4950), (0, -5, -24, -20, -44), (80, 90, 120, 130, 140)),
                'e': ((350, 2000, 2800, 3600, 4950), (0, -18, -15, -32, -50), (60, 100, 120, 150, 200)),
                'i': ((270, 2140, 2950, 3900, 4950), (0, -12, -22, -24, -42), (60, 90, 100, 120, 120)),
                'o': ((450, 800, 2830, 3800, 4950), (0, -9, -20, -22, -46), (70, 80, 100, 130, 135)),
                'u': ((325, 700, 2700, 3800, 4950), (0, -13, -30, -36, -56), (55, 65, 170, 180, 200))},
}
for _kind, _long in (('bass', 1.0), ('tenor', 1.04), ('alto', 1.14), ('soprano', 1.2)):
    VOWELS[_kind]['M'] = (tuple(c * _long for c in (240, 1020, 2150, 2800, 3500)), (0, -25, -33, -36, -44), (60, 160, 200, 250, 300))
    VOWELS[_kind]['x'] = (tuple(c * _long for c in (500, 1350, 2450, 3300, 4200)), (0, -9, -17, -22, -34), (75, 100, 130, 170, 220))

# what the mouth looks like at a consonant (its first two resonances; None: closed as for M), how long, how loud the voice is in it
VOICED = {'m': (None, .055, .42), 'n': ((260, 1450), .05, .42), 'l': ((360, 1150), .06, .5), 'w': ((280, 620), .08, .5), 'y': ((270, 2150), .07, .55),
          'r': ((330, 1250), .06, .45), 'v': ((280, 1000), .05, .35), 'z': ((280, 1500), .06, .3), 'b': ((250, 800), .03, .12), 'd': ((270, 1750), .03, .12), 'g': ((260, 2000), .035, .12)}
# breath through teeth and lips: how long the voice waits, (length, low, high, loudness, speed it dies with)
AIRS = {'h': (.05, (.11, 400, 4200, .10, 9)), 't': (.03, (.035, 2800, 9000, .36, 90)), 'k': (.035, (.045, 1100, 3600, .36, 70)), 'p': (.025, (.03, 300, 2200, .34, 90)),
        's': (.09, (.13, 4600, 10500, .17, 5)), 'S': (.1, (.14, 2100, 5600, .22, 5)), 'f': (.08, (.11, 1500, 9500, .09, 6)), 'T': (.07, (.1, 1500, 7500, .07, 6)),
        'z': (0, (.08, 4500, 9500, .09, 8)), 'v': (0, (.05, 1500, 7000, .04, 12)), 'b': (0, (.02, 250, 1500, .24, 110)), 'd': (0, (.02, 2400, 7500, .20, 120)), 'g': (0, (.03, 1000, 3000, .22, 90)),
        '!': (0, (.012, 300, 5000, .30, 220))}


def score(text, beat=1.0, at=0.0):
    """'A4 1 ma, r .5, C5 2 o 1.2' -> [(start, length, pitch, syllable, loudness)], in seconds."""
    notes = []
    for word in text.split(','):
        parts = word.split()
        long = float(parts[1]) * beat
        if parts[0] != 'r':
            pitch = midi(parts[0]) if parts[0][0].isalpha() else float(parts[0])
            notes.append((at, long, pitch, parts[2] if len(parts) > 2 else 'a', float(parts[3]) if len(parts) > 3 else 1.0))
        at += long
    return notes


_periods = {}
PERIOD = 4096


def _period(top, tilt):
    """One beat of the vocal folds with its overtones 1 to 'top', each weaker by k ** -tilt."""
    key = (top, tilt)
    if key not in _periods:
        k = np.arange(1, top + 1)
        spectrum = np.zeros(PERIOD // 2 + 1, complex)
        spectrum[1:top + 1] = k ** -float(tilt) * np.exp(-1j * (.5 * math.pi + .02 * k ** 1.5))
        wave = np.fft.irfft(spectrum, PERIOD)
        _periods[key] = np.append(wave, wave[0]) / np.sqrt(np.mean(wave ** 2))
    return _periods[key]


def throat(freq, effort=.5, highest=9500, soft=2.0, bright=1.0):
    """A buzz that follows freq (one value a sample). effort 0: sighed, almost a sine; 1: pressed, full of overtones."""
    phase = np.cumsum(freq) / SR
    top = int(max(1, min(200, highest / max(20.0, float(np.max(freq))))))
    x = (phase % 1) * PERIOD
    i = x.astype(np.int32)
    part = x - i
    out = 0
    for tilt, much in ((soft, 1 - np.asarray(effort)), (bright, np.asarray(effort))):
        wave = _period(top, tilt)
        out = out + (wave[i] + part * (wave[i + 1] - wave[i])) * much
    return out, phase


def _split(syllable):
    at = len(syllable)
    while at > 0 and syllable[at - 1] in 'aoieuxM':
        at -= 1
    return syllable[:at], syllable[at:] or 'x'


def _voice(notes, who, seconds, vibrato, rate, breathy, effort, glide, scoop, attack, release, size, tune, waver, whisper):
    """One throat: its sound before the mouth, how that mouth moves (rows of centre, gain, width), what teeth and lips add."""
    steps = int(SR * seconds) // STEP + 2
    T = np.arange(steps) * STEP / SR
    semis, amp = np.zeros(steps), np.zeros(steps)
    air, shake, push = np.zeros(steps), np.zeros(steps), np.full(steps, effort)
    C, G, W = (np.zeros((steps, 5)) for _ in range(3))
    bursts = []
    before, tied_before = -9.0, None
    for index, (at, long, pitch, syllable, loud) in enumerate(notes):
        start, vowels = _split(syllable)
        end = at + long
        near = at - before < .06 and index > 0
        waits, _ = AIRS.get(start[:1], (0, None))
        # the pitch
        if index == 0:
            semis[:] = pitch - scoop * np.exp(-np.maximum(0, T - at - waits) / .05)
        elif near:
            x = smooth((T - at + .45 * glide) / glide)
            semis = semis * (1 - x) + pitch * x
        else:
            semis = np.where(T >= at - .03, pitch - scoop * np.exp(-np.maximum(0, T - at - waits) / .05), semis)
        # how loud
        tied = near and not start
        up = .035 if tied else min(attack, long * .5)
        begin = at - .012 if tied else at + waits
        on = smooth((T - begin) / up)
        off = 1 - smooth((T - end + (release * .25 if long < .3 else 0)) / min(release, max(.05, long)))
        body = on * off * (.86 + .14 * np.sin(math.pi * np.clip((T - at) / long, 0, 1))) * loud
        if near and not tied:                                          # the note before gives way
            amp = amp * (1 - smooth((T - at + .02) / .04) * (T < at + max(waits, .03))) if waits else amp
        amp = np.maximum(amp, body)
        push = np.where(T >= at - .02, np.clip(effort + .5 * (loud - 1), 0, 1), push)
        shake = np.maximum(shake * (T < at), (T >= at) * smooth((T - at - .14) / .32) * min(1, long / .45))
        # the mouth
        places = [VOWELS[who][v] for v in vowels[:2]]
        x = smooth((T - at + (.03 if near else 1)) / .075)[:, None] if index else np.ones((steps, 1))
        for track, value in ((C, 0), (G, 1), (W, 2)):
            track[:] = track * (1 - x) + np.array(places[0][value]) * x
            if len(places) > 1:                                        # it goes on into another vowel
                y = smooth((T - at - .3 * long) / (.55 * long))[:, None]
                track[:] = track * (1 - y) + np.array(places[1][value]) * y
        voiced = VOICED.get(start[:1])
        if voiced:
            where, lasts, soft = voiced
            closed = (smooth((T - at + .02) / .02) * (1 - smooth((T - at - lasts) / .045)))[:, None]
            if where is None:
                for track, value in ((C, 0), (G, 1), (W, 2)):
                    track[:] = track * (1 - closed) + np.array(VOWELS[who]['M'][value]) * closed
            else:
                C[:, :2] = C[:, :2] * (1 - closed) + np.array(where) * closed
                G[:, 1:] -= 8 * closed
            amp *= 1 - closed[:, 0] * (1 - soft)
        if start[:1] in AIRS:
            lasts, low, high, much, speed = AIRS[start[0]][1]
            air = np.maximum(air, (T >= at) * np.exp(-np.maximum(0, T - at) * 22) * (1.3 if start[0] == 'h' else .5) * loud)
            bursts.append((at, noise(lasts, low, high) * np.exp(-axis(lasts) * speed) * smooth(axis(lasts) / (.02 if lasts > .06 else .0008)) * smooth((lasts - axis(lasts)) / .02), much * loud))
        before = end
    C *= size
    wave = vibrato * shake * np.sin(TAU * np.cumsum(rate * (1 + .05 * np.interp(T, np.linspace(0, seconds, int(seconds * 2) + 3), _rng.normal(0, 1, int(seconds * 2) + 3)))) * STEP / SR + chance(0, TAU))
    drift = np.interp(T, np.linspace(0, seconds, int(seconds * 4) + 4), _rng.normal(0, waver, int(seconds * 4) + 4)) + np.interp(T, np.linspace(0, seconds, int(seconds * 28) + 4), _rng.normal(0, waver * .5, int(seconds * 28) + 4))
    steady = 440 * 2 ** ((semis + tune - 69) / 12)
    n = int(SR * seconds)
    now = np.arange(n) / STEP
    where = np.arange(steps)
    freq = np.interp(now, where, steady * 2 ** ((wave + drift) / 12))
    C[:, 0] = np.maximum(C[:, 0], np.minimum(steady * 1.03, 1500))          # who sings high opens the mouth until it fits the note
    loudness_ = np.interp(now, where, amp * (1 + .05 * drift / max(waver, 1e-6)))
    hiss = np.interp(now, where, air * .5 + amp * (breathy if whisper <= 0 else breathy + whisper))
    folds, phase = throat(freq, np.interp(now, where, push))
    wind = noise(seconds, 250, 9000) * 3.2 * hiss
    if whisper < 1:
        wind *= .45 + .55 * np.sin(math.pi * (phase % 1)) ** 2 * 2
    sound = folds * loudness_ * (1 - whisper) + wind
    return sound, (C[::HOP // STEP], G[::HOP // STEP], W[::HOP // STEP], steady[::HOP // STEP]), bursts


def mouth(sound, track, even_out=.65):
    """The buzz of a throat (or several) heard through a mouth: 'track' as _voice gives it. even_out: how much a shut vowel is made as loud as an open one."""
    C, G, W, steady = track
    rows = np.arange(len(C)) * HOP / SR
    signs = np.array((1, -1, 1, -1, 1), np.float32)

    def gains(times):
        c, g, w = (np.stack([np.interp(times, rows, a[:, j]) for j in range(5)], 1).astype(np.float32) for a in (C, G, W))
        f0 = np.interp(times, rows, steady).astype(np.float32)
        g = 10 ** (g / 20) * signs
        heard = 0
        over = np.arange(1, 26, dtype=np.float32)
        test = 0
        for j in range(5):
            heard = heard + g[:, j, None] / (1 + 1j * (_BINS[None] - c[:, j, None]) / w[:, j, None])
            test = test + g[:, j, None] / (1 + 1j * (f0[:, None] * over - c[:, j, None]) / w[:, j, None])
        power = np.sum(np.abs(test) ** 2 / over ** 2.6, 1)
        return (heard * (power ** (-.5 * even_out))[:, None]).astype(np.complex64)
    return moving(sound, gains)


def sing(notes, who='alto', beat=1.0, seconds=None, vibrato=.32, rate=5.5, breathy=.05, effort=.5, glide=.09, scoop=.35, attack=.06, release=.12,
         size=1.0, tune=0.0, waver=.05, whisper=0.0, teeth=1.0):
    """One voice sings a score (text, or notes as score() gives them). vibrato, scoop, tune in semitones; size < 1: a bigger head."""
    if isinstance(notes, str):
        notes = score(notes, beat)
    seconds = seconds or max(n[0] + n[1] for n in notes) + release + .08
    sound, track, bursts = _voice(notes, who, seconds, vibrato, rate, breathy, effort, glide, scoop, attack, release, size, tune, waver, whisper)
    out = mouth(sound, track) * .25
    for at, burst, much in bursts:
        put(out, burst, at, much * teeth)
    return out


def choir(notes, who='alto', beat=1.0, count=8, seconds=None, spread=.09, late=.022, vibrato=.22, effort=.4, breathy=.06, attack=.1, release=.2, scoop=.25, size=1.0, teeth=.5, **more):
    """Many: each a little off in pitch and time, with a throat of its own; two rows of them with other mouths."""
    if isinstance(notes, str):
        notes = score(notes, beat)
    seconds = seconds or max(n[0] + n[1] for n in notes) + release + .15
    out, rows = np.zeros(int(SR * seconds)), 2 if count > 3 else 1
    for row in range(rows):
        together, track, voices_ = 0, None, len(range(row, count, rows))
        for i in range(voices_):
            behind = abs(bell_curve(late)) if i else 0
            own = [(at + behind + (0 if at == 0 else bell_curve(late * .3)), long, pitch, syllable, loud) for at, long, pitch, syllable, loud in notes]
            sound, mine, bursts = _voice(own, who, seconds, vibrato * chance(.6, 1.3), chance(4.9, 6.1), breathy, effort, more.get('glide', .11), scoop, attack * chance(.8, 1.3), release,
                                         size * (1.035 if row else .97), bell_curve(spread) + more.get('tune', 0), .06, more.get('whisper', 0))
            together = together + sound
            track = track or mine
            for at, burst, much in bursts:
                put(out, burst, at, much * teeth / math.sqrt(count) * 4)
        out += mouth(together, track)
    return out * .25 / math.sqrt(count)


SOFT, SHARP = tuple('mnlwyrvh'), tuple('tksSfTpdgbz')


def tongue(seconds, who='tenor', pitch='A2', pace=5.0, sharp=.5, vowels='aoeixu', tune=(0, 4, 2, -3), stops=.12, **more):
    """Someone speaks a language that is none: syllables at 'pace' a second, the pitch goes along 'tune' (semitones, spread over the time).
    whisper=1: without a voice."""
    notes, at, base = [], 0.0, midi(pitch)
    while at < seconds - .08:
        long = min(chance(.65, 1.45) / pace, seconds - at)
        start = pick(SHARP) if chance() < sharp else pick(SOFT) if chance() < .85 else ''
        way = np.interp(at / seconds, np.linspace(0, 1, len(tune)), tune)
        notes.append((at, long * .92, base + way + bell_curve(.9), start + pick(vowels), chance(.65, 1.1)))
        at += long + (chance(.08, .2) if chance() < stops else 0)
    settings = dict(vibrato=0, effort=.55, glide=.07, scoop=.2, attack=.022, release=.06, waver=.12, breathy=.09)
    settings.update(more)
    return sing(notes, who, seconds=seconds + .12, **settings)


def whispers(seconds, count=5, pace=5.5, sharp=.62, close=.5, who=('alto', 'tenor', 'soprano'), sizes=(.9, 1.1)):
    """A crowd that whispers in no language: some of them near ('close': how many), the rest behind them."""
    out = silence(seconds)
    for i in range(count):
        near = i < count * close
        start = 0 if i == 0 else chance(0, seconds * .3)
        one = tongue(max(.4, (seconds - start) * chance(.75, 1)), pick(who), 60, pace * chance(.8, 1.25), sharp, whisper=1, size=chance(*sizes), breathy=.05, teeth=1.5)
        if not near:
            one = tone(one, (100, 0), (1800, 0), (6000, -9))
        put(out, one, start, chance(.75, 1) if near else chance(.35, .55))
    return even(out)


def breath(seconds, inward=True, size=1.0, tone_=0.0):
    """Drawn in (it brightens and stops) or let go."""
    curve = hill(seconds, .82, 1.5, 1.2) if inward else hill(seconds, .16, 1.0, 1.7)
    air = noise(seconds, 280, 7500) * curve
    first, last = ((420, 1100), (720, 1700)) if inward else ((700, 1500), (380, 900))

    def gains(times):
        x = np.clip(times / seconds, 0, 1)[:, None]
        out = .05
        for a, b, w, g in ((first[0], last[0], 130, 1), (first[1], last[1], 190, .7), (2600, 2900, 420, .4), (4300, 4600, 1100, .22)):
            c = (a + (b - a) * x) * size
            out = out + g / (1 + ((_BINS[None] - c) / w) ** 2)
        return out.astype(np.float32)
    return even(moving(air, gains))


# ------------------------------------------------------------------ strings, brass, small bright things

def strings(note, seconds, count=5, loud=1.0, attack=.18, release=.3, vibrato=.22, bright=.5, tremolo=0.0, slide=None, swell=None):
    """A row of players on one note. slide: (time, semitones) points; swell: (time, loudness) points."""
    freq, out = hz(note), 0
    t = axis(seconds)
    bend = np.interp(t, *zip(*slide)) if slide else 0
    for _ in range(count):
        f = freq * 2 ** ((bend + bell_curve(.07) + vibrato * smooth((t - .15) / .4) * np.sin(TAU * chance(5, 6.1) * t + chance(0, TAU)) + .035 * wander(seconds, 5)) / 12)
        one, _ = throat(f, bright, 9000, 1.6, .95)
        out = out + one * (1 + .12 * wander(seconds, 8)) * (.35 + .65 * np.abs(np.sin(math.pi * tremolo * t + chance(0, 3))) ** .6 if tremolo else 1)
    out = out / math.sqrt(count) + noise(seconds, 1800, 7000) * .06
    out = tone(out, (60, -6), (110, 0), (240, 2), (300, 4), (480, 3), (800, -2), (1200, 0), (2600, 1), (4200, -7), (8000, -18), (14000, -40))
    curve = shape(seconds, attack, release) * loud
    return out * curve * (np.interp(t, *zip(*swell)) if swell else 1) * .3


def pluck(note, seconds=1.2, bright=.5, soft=0.0, body=((110, 40, .8), (210, 45, 1), (430, 120, .5), (1100, 500, .35)), decay=1.0):
    """A string let go: its overtones die the faster the higher they lie. soft: a thumb, not a nail."""
    freq = hz(note)
    top = int(min(34, 9000 / freq))
    k = np.arange(1, top + 1)[:, None]
    f = freq * k * np.sqrt(1 + .00012 * k ** 2)
    t = axis(seconds)[None]
    gain = np.abs(np.sin(math.pi * k * .19)) / k ** (1.9 - bright) * np.exp(-soft * k * .35)
    wood = .45 + sum(g / (1 + ((f - c) / w) ** 2) for c, w, g in body)
    speed = decay * (1.6 + freq / 330 + (f / 1000) ** 1.25 * (2.6 - bright))
    out = np.sum(gain * wood * np.sin(TAU * f * t + .3 * k) * np.exp(-t * speed), 0)
    nail = noise(.03, 1500, 6000) * dies(.03, 160, .0005)
    out[:len(nail)] += nail * .16 * (bright + .2) * (1 - soft)
    return out * np.minimum(1, t[0] / .0012) * smooth((seconds - t[0]) / .06) * .55


def pizzicato(note, seconds=.45, bright=.35):
    return pluck(note, seconds, bright, .25, ((270, 60, 1), (460, 80, 1), (1000, 300, .5), (2400, 700, .25)), 4.2)


def music_box(note, seconds=1.9, loud=1.0):
    """A steel tooth, plucked by a pin."""
    freq = hz(note)
    out = silence(seconds)
    t = axis(seconds)
    for ratio, gain, speed in ((1, 1, 2.1), (1.0018, .3, 2.6), (2.003, .16, 3.4), (3.01, .05, 5), (5.93, .16, 13), (6.27, .12, 11), (11.2, .03, 30)):
        if freq * ratio < 15000:
            out += gain * np.sin(TAU * freq * ratio * t + chance(0, 1)) * np.exp(-t * speed * (freq / 900) ** .35)
    out += noise(seconds, 2500, 9000) * np.exp(-t * 170) * .10
    return out * np.minimum(1, t / .0008) * smooth((seconds - t) / .2) * loud * .5


def glass(note, seconds=1.1, speed=5.0, attack=.0015):
    """A bead of glass is touched."""
    freq = hz(note)
    t = axis(seconds)
    out = sum(g * np.sin(TAU * freq * r * t + chance(0, TAU)) * np.exp(-t * speed * d) for r, g, d in ((1, 1, 1), (2.756, .36, 1.9), (5.404, .15, 3.2), (8.93, .05, 5)) if freq * r < 15000)
    return out * np.minimum(1, t / attack) * smooth((seconds - t) / .08) * .6


def rubbed(note, seconds, attack=.5, release=.7):
    """A wet finger on the rim of a glass."""
    t = axis(seconds)
    freq = hz(note) * 2 ** (.05 * wander(seconds, 3) / 12)
    phase = TAU * np.cumsum(freq) / SR
    return (np.sin(phase) + .12 * np.sin(2.01 * phase + 1) + .05 * np.sin(3.02 * phase)) * shape(seconds, attack, release) * (1 + .15 * np.sin(TAU * 4.3 * t)) * .5


def bell(note, seconds=3.0, slow=1.0, dull=0.0, minor=True):
    """A cast bell: hum, prime, a minor third, fifth, octave; each of them two that beat against each other."""
    freq = hz(note)
    t = axis(seconds)
    out = np.zeros(len(t))
    for ratio, gain, speed in ((.5, .75, .7), (1, 1, 1.1), (1.189 if minor else 1.26, .62, 1.4), (1.5, .3, 1.9), (2, .7, 2.0), (2.52, .16, 3.4), (3.01, .3, 3.4), (4.17, .22, 5), (5.4, .13, 7.5), (6.8, .08, 11)):
        if freq * ratio < 14000:
            for off in (0, chance(.6, 1.6)):
                out += gain * .5 * np.exp(-dull * ratio * .3) * np.sin(TAU * (freq * ratio + off) * t + chance(0, TAU)) * np.exp(-t * speed * slow)
    clapper = noise(seconds, 700, 5000) * np.exp(-t * 60) * .3 * (1 - .7 * dull)
    return (out + clapper) * np.minimum(1, t / .002) * smooth((seconds - t) / .2) * .45


def bowl(note, seconds=2.6, attack=.01):
    """A bronze bowl, struck with felt."""
    freq = hz(note)
    t = axis(seconds)
    out = sum(g * np.sin(TAU * freq * r * (1 + .0004) ** i * t + chance(0, TAU)) * np.exp(-t * d) * (1 + .3 * np.sin(TAU * b * t)) for i, (r, g, d, b) in enumerate(
        ((1, 1, 1.0, 1.7), (2.71, .5, 1.7, 2.6), (5.15, .2, 3.0, 3.9), (8.2, .06, 6, 5))))
    return out * np.minimum(1, t / attack) * smooth((seconds - t) / .2) * .5


def brass(note, seconds, loud=.8, count=3, attack=.05, release=.12, swell=None):
    """Horns and trumpets: the harder they are blown, the more of their overtones wake."""
    freq, t, out = hz(note), axis(seconds), 0
    grow = shape(seconds, attack, release) * (.82 + .18 * np.exp(-t * 6)) * (np.interp(t, *zip(*swell)) if swell else 1)
    for _ in range(count):
        f = freq * 2 ** ((bell_curve(.06) - .7 * np.exp(-t / .025) + .1 * smooth((t - .3) / .4) * np.sin(TAU * chance(4.8, 5.6) * t + chance(0, 6)) + .03 * wander(seconds, 6)) / 12)
        one, _ = throat(f, np.clip(grow * loud, 0, 1), 9500, 2.3, .55)
        out = out + one
    out = tone(out, (60, -8), (150, 0), (500, 4), (900, 3), (1600, 1), (3000, -3), (6000, -12), (12000, -30)) * grow
    return (out / math.sqrt(count) + noise(seconds, 700, 5000) * grow * .05) * loud * .3


def sub(freq, seconds, attack=.3, release=.4, beat=.0, drive=1.6):
    """Below what one hears: its overtones are what small speakers let through."""
    t = axis(seconds)
    f = np.broadcast_to(freq, len(t))
    phase = TAU * np.cumsum(f) / SR
    return np.tanh((np.sin(phase) + (.8 * np.sin(phase * (1 + beat / np.mean(f))) if beat else 0)) * drive) * shape(seconds, attack, release) * .6


# ------------------------------------------------------------------ drums and blows

def boom(freq, seconds, speed=4.0, drop=.6):
    t = axis(seconds)
    phase = TAU * np.cumsum(freq * (1 + drop * np.exp(-t * 32))) / SR
    return np.sin(phase) * np.exp(-t * speed) * np.minimum(1, t / .0025) * smooth((seconds - t) / .05)


def thud(low=62, dull=420, seconds=.5):
    t = axis(seconds)
    return boom(low, seconds, 11) + .55 * noise(seconds, 50, dull) * np.exp(-t * 26) * np.minimum(1, t / .002)


def skin(freq, seconds=.9, tight=.5, stick=.5, speed=5.0):
    """A big drum: a skin has overtones that belong to no scale."""
    t = axis(seconds)
    out = boom(freq, seconds, speed, .45)
    for ratio, gain in ((1.59, .55), (2.14, .42), (2.65, .3), (3.16, .2), (4.06, .12)):
        out += gain * tight * np.sin(TAU * freq * ratio * (t + .008 * (1 - np.exp(-t * 40))) + ratio) * np.exp(-t * speed * (1.4 + ratio * .8))
    slap = noise(seconds, 300, 3400) * np.exp(-t * 75) * stick
    return (out + slap) * np.minimum(1, t / .0012) * .6


def snare(seconds=.22, loud=1.0, rattle=1.0):
    t = axis(seconds)
    wires = noise(seconds, 1300, 8500) * np.exp(-t * 24) * rattle
    head = np.sin(TAU * (195 * t + 6 * (1 - np.exp(-t * 60)))) * np.exp(-t * 28) + .5 * np.sin(TAU * 332 * t) * np.exp(-t * 36)
    return (wires * .8 + head * .5) * np.minimum(1, t / .0007) * loud * .6


def cymbal(seconds=2.0, speed=2.4, swell=0.0, low=2600):
    """Struck, or (swell: seconds) rolled up to a crash."""
    t = axis(seconds)
    metal = sum(np.sin(TAU * chance(low, 9500) * t + chance(0, TAU)) * np.exp(-t * chance(.6, 1.6) * speed) for _ in range(26)) / 9
    out = noise(seconds, low, 13000) * np.exp(-t * speed * 1.2) + metal * .5
    if swell:
        up = noise(seconds, low * .8, 11000) * np.clip(t / swell, 0, 1) ** 3 * (t < swell)
        out = up * .7 + np.concatenate([np.zeros(int(SR * swell)), out])[:len(t)]
    return out * np.minimum(1, t / .002) * smooth((seconds - t) / .1) * .5


def anvil(freq, seconds=.7, speed=8.0):
    """Iron on iron."""
    t = axis(seconds)
    out = sum(g * np.sin(TAU * freq * r * t + chance(0, TAU)) * np.exp(-t * speed * d) for r, g, d in ((1, .8, .7), (1.483, .8, .9), (2.114, .7, 1.1), (2.87, .5, 1.4), (4.03, .4, 1.9), (5.62, .25, 2.6)) if freq * r < 15000)
    return (out + noise(seconds, 2000, 9000) * np.exp(-t * 140) * 1.2) * np.minimum(1, t / .0008) * .4


def wood(freq=620, seconds=.16):
    t = axis(seconds)
    out = sum(g * np.sin(TAU * freq * r * t) * np.exp(-t * d) for r, g, d in ((1, 1, 42), (1.62, .6, 60), (2.41, .35, 85), (4.1, .15, 120)))
    return (out + .5 * noise(seconds, 900, 5000) * np.exp(-t * 170)) * np.minimum(1, t / .0008)


def heartbeat(seconds=1.0, low=52, gap=.24, loud=1.0):
    out = silence(seconds)
    for at, f, g in ((0, low, 1.0), (gap, low * 1.16, .66)):
        put(out, boom(f, .45, 10) * .8 + thud(f * 1.9, 330, .45) * .7, at, g * loud)
    return hard(out, 2.2) * loud


# ------------------------------------------------------------------ paper, stone, air

def rustle(seconds, busy=46, low=1500):
    """Paper is moved."""
    t = axis(seconds) / seconds
    folds = .08 + np.clip(wander(seconds, busy) + .25, 0, 1) ** 1.4
    return through(noise(seconds, low, 11000), (2600, 900, 1), (5200, 1600, .8), floor=.1) * folds * np.sin(math.pi * t) ** .6


def crease(loud=1.0, pitch=1.0):
    """One sharp fold, run over with a nail."""
    out = silence(.2)
    put(out, noise(.02, 1800, 9000) * dies(.02, 200, .0006), 0, .9)
    t = axis(.14)
    put(out, noise(.14, 1700 * pitch, 7500) * (.4 + .6 * np.abs(np.sin(TAU * 95 * t))) * hill(.14, .3), .012, .5)
    put(out, noise(.015, 2500, 10000) * dies(.015, 260, .0006), .15, .55)
    return out * loud


def tear(seconds, up=1.0):
    f = line(seconds, (0, 90 * up), (seconds * .7, 260 * up), (seconds, 340 * up))
    teeth = np.exp(-(np.cumsum(f) / SR % 1) * 5)
    return through(noise(seconds, 900, 10000) * (.25 + teeth), (2200, 900, 1), (4800, 1800, .9), floor=.12) * shape(seconds, .02, .03)


def pages(seconds, first=13.0, last=26.0, low=700):
    """A book is leafed through, or wings of paper beat: 'first' to 'last' leaves a second."""
    phase = np.cumsum(line(seconds, (0, first), (seconds, last))) / SR
    leaf = np.exp(-(phase % 1) * 6) * (1 - np.exp(-(phase % 1) * 40))
    each = .6 + .4 * _rng.random(int(phase[-1]) + 2)[phase.astype(int)]
    return even(through(noise(seconds, low, 9000), (1300, 600, 1), (3600, 1500, .7), floor=.1) * leaf * each) * shape(seconds, .02, .08)


def crumbs(seconds, count, low=700, high=5200, size=.012, ends=1.0):
    """Many small dry things. ends < 1: they thin out."""
    out = silence(seconds)
    for _ in range(count):
        d = size * chance(.4, 2.2)
        c = low * (high / low) ** chance()
        put(out, noise(d, c * .6, c * 1.7) * np.exp(-axis(d) * 5 / d), chance() ** (1 / ends) * max(.001, seconds - d), chance() ** 2 + .08)
    return out


def grind(seconds, *rate, stone=((190, 60, 1), (430, 110, .8), (980, 260, .5), (2100, 600, .2))):
    """Stone (or a hinge) that sticks and slips; rate: (time, slips a second)."""
    f = line(seconds, *(rate or ((0, 30), (seconds, 30)))) * (1 + .3 * wander(seconds, 16))
    phase = np.cumsum(np.maximum(f, 3)) / SR
    slip = np.exp(-(phase % 1) * 7) * (.45 + .55 * _rng.random(int(phase[-1]) + 2)[phase.astype(int)])
    return through((slip + .12) * noise(seconds, 90, 6000), *stone)


def crack(seconds=.4, low=300):
    """Stone splits: one hard crack and the small ones that run on from it."""
    out = put(silence(seconds), noise(.05, low, 7000) * dies(.05, 85, .0004), 0, 1)
    put(out, boom(low * .55, .14, 28), 0, .7)
    at = .02
    while at < seconds - .06:
        put(out, noise(.02, low * 2, 9000) * dies(.02, 230, .0004), at, chance(.12, .5) * (1 - at / seconds))
        at += chance(.012, .06)
    return out


def swish(seconds, low, high, peak=.6):
    """Something passes: air that rises to a point and stops."""
    return noise(seconds, low, high) * hill(seconds, peak, 2.2, 1.6)


def wind(seconds, *points, wide=.35):
    """Air through a narrow place, its pitch going through (time, frequency)."""
    def gains(times):
        c = np.exp(np.interp(times, [p[0] for p in points], [math.log(p[1]) for p in points]))[:, None]
        return (1 / (1 + ((_BINS[None] - c) / (c * wide)) ** 2) + .25 / (1 + ((_BINS[None] - 2.7 * c) / (c * wide * 1.6)) ** 2)).astype(np.float32)
    return even(moving(noise(seconds, 60, 12000), gains))


def bubbles(seconds, count, low=260, high=1100, long=.045, ends=1.0):
    """Wet: many small bubbles that open."""
    out = silence(seconds)
    for _ in range(count):
        d = long * chance(.5, 1.5)
        t = axis(d)
        f0 = low * (high / low) ** chance()
        put(out, np.sin(TAU * np.cumsum(f0 * (1 + .9 * (t / d) ** 2)) / SR) * np.exp(-t * 4.5 / d) * np.minimum(1, t / .0015), chance() ** (1 / ends) * max(.001, seconds - d), chance(.25, 1))
    return out


def drop(freq, seconds=.5):
    """A drop into still water."""
    t = axis(seconds)
    return np.sin(TAU * np.cumsum(freq * (1 + .55 * (1 - np.exp(-t * 24)))) / SR) * np.exp(-t * 17) * np.minimum(1, t / .002)


def lips(loud=1.0):
    """A mouth comes open."""
    out = silence(.09)
    for at, f, g in ((0, 900, .8), (.018, 1500, .5), (.03, 700, .4)):
        put(out, np.sin(TAU * f * axis(.03)) * dies(.03, 150, .0007) + noise(.03, 800, 6000) * dies(.03, 190, .0005) * .7, at, g)
    return out * loud


# ------------------------------------------------------------------ how loud

def loudness(sound):
    """The loudest 0.4 seconds, A-weighted: deep bass counts for little, as it does on most speakers. (As in ../blade_of_fate/sounds.py.)"""
    window = int(SR * .4)
    if len(sound) < window + 10:
        sound = np.concatenate([sound, np.zeros(window + 10 - len(sound))])
    heard = np.cumsum(ear(sound) ** 2)
    return math.sqrt(max(1e-12, np.max(heard[window::SR // 50] - heard[:-window:SR // 50][:len(heard[window::SR // 50])]) / window))


def ear(sound):
    """What an ear makes of it (A-weighting)."""
    size = _fast(len(sound))
    f2 = np.fft.rfftfreq(size, 1 / SR) ** 2
    curve = 1.259 * 12194 ** 2 * f2 ** 2 / ((f2 + 20.6 ** 2) * np.sqrt((f2 + 107.7 ** 2) * (f2 + 737.9 ** 2)) * (f2 + 12194 ** 2))
    return np.fft.irfft(np.fft.rfft(sound, size) * curve, size)[:len(sound)]


def decibels(x):
    return 20 * math.log10(max(x, 1e-9))
