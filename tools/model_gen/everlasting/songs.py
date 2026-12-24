"""The eight melodies of the Everlasting Pathway (key 4, Song). A voice without words carries each of them, over its own band.

    bars = songs.make('lead')          five clips of up to 2.6 s: one bar each, exactly 40 ticks (2.000 s) apart; the fifth is the climax
    python3 songs.py demo.ogg [lead,tin]          a round of each, joined the way the game plays them

A song is one round of ten seconds that goes round. It is never cut out of a finished recording: whatever BEGINS in a bar belongs
to that bar's clip, with all it still rings afterwards, up to TAIL seconds into the next one. So a clip starts clean on its first
beat, needs no other clip to sound right, and nothing clicks when the server is a tick early or late (Round).

All of them stand on the white notes, each in a mode of its own, and share one grid (120 beats a minute, four to a bar; the Lullaby
swings in six, its two halves lie on beats one and three). From Sequence 4 a second song may go on under the first, at any bar:
they always share their notes.

| Gate | Melody | Mode | Sung by | Band |
|---|---|---|---|---|
| lead | Dirge | A, aeolian: the bass sinks A G F E | a choir of low voices | bells, low strings, a muffled drum |
| tin | Serenade | C, ionian | an alto; a tenor joins her in the climax | guitar, warm strings |
| bronze | Anthem | G, mixolydian | men in octaves, all of them in the climax | brass, snare, big drum |
| iron | Capriccio | D, dorian | a light soprano, staccato | pizzicato, wood, glass; it stops short, then spins |
| mixed | War Song | E, phrygian | men shouting in fifths | drums, anvil, growling horns |
| silver | Lullaby | F, lydian | a hum, almost no voice | music box, glass, soft strings |
| gold | Aria of the Rising Sun | A minor that arrives in C major | a soprano, a step higher each bar: A4 to C6 | harp, trembling strings, horns, the choir at the zenith |
| formless | The Unsung | none | nobody, backwards | something below hearing; one chord that rises and falls at once |
"""
import os
import subprocess
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import sound_kit as kit  # noqa: E402
from sound_kit import (SR, TAU, anvil, axis, back, bell, bent, brass, breath, chance, choir, cymbal, dies, ear, glass, hard, hill, line, music_box, noise,  # noqa: E402
                       pizzicato, pluck, put, room, rubbed, rung, sing, skin, smooth, snare, strings, sub, tone, whispers, wood)

BAR, BARS, TAIL = 2.0, 5, .6
BEAT = BAR / 4
LONG = int(SR * (BAR + TAIL))
BAR_LOUD, CLIMAX_LOUD = -19.5, -16.2                       # A-weighted, the loudest 0.4 s: a climax as loud as the mod's other sounds, the bars below it


class Round:
    """Five bars that go round. put(at, ...) takes seconds from the beginning of the round; what begins less than 60 ms before a bar begins with it."""

    def __init__(self):
        self.parts = {}

    def put(self, at, sound, gain=1.0, part='band'):
        bar, inside = divmod(at % (BAR * BARS), BAR)
        if BAR - inside < .06:
            bar, inside = (bar + 1) % BARS, 0
        bars = self.parts.setdefault(part, [np.zeros(LONG) for _ in range(BARS)])
        kit.put(bars[int(bar)], sound, inside, gain)
        return self

    def sung(self, lines, how, gain=1.0, part='voice', beat=BEAT, **settings):
        """One score for each bar (None: silent). how: sing or choir."""
        for bar, notes in enumerate(lines):
            if notes:
                self.put(bar * BAR, how(notes, beat=beat, **settings), gain, part)
        return self

    def mixed(self, levels, rooms):
        """levels: how loud each part is, in dB against the voice, as an ear hears it over the whole round; rooms: part -> (tail, wet, dark)."""
        out = [np.zeros(LONG) for _ in range(BARS)]
        for part, bars in self.parts.items():
            if part == 'voice':                                        # in front of everything: what makes a voice carry lies at 2 to 5 kHz
                bars = [tone(b, (180, -2), (900, 0), (2600, 4.5), (4600, 4), (9000, 0)) for b in bars]
            bars = [room(b, *rooms.get(part, rooms['*']), size=LONG) for b in bars]
            heard = np.sqrt(np.mean(ear(joined(bars)) ** 2))
            for whole, b in zip(out, bars):
                whole += b * 10 ** (levels[part] / 20) / max(1e-9, heard)
        return out


# ------------------------------------------------------------------ from a round to five clips

FADE = 1 - smooth((axis(BAR + TAIL) - BAR - .06) / (TAIL - .08))


def joined(clips, rounds=1, start=0):
    """The clips one after another as the game plays them: each begins 2 s after the last and rings on under it."""
    out = np.zeros(int(SR * BAR) * BARS * rounds + LONG)
    for i in range(BARS * rounds):
        kit.put(out, clips[(start + i) % BARS], i * BAR)
    return out


def finished(bars, bar_loud=BAR_LOUD, climax_loud=CLIMAX_LOUD, peak=.86, bass=0.0, even=.35):
    """One level for the four bars (a soft one is helped up a little: 'even'), another for the climax; the deepest taken back, the peaks
    rounded, the tail faded."""
    bars = [tone(b, (30, -18), (45, -7 + bass), (80, -3 + bass), (160, 0), (9000, 0), (15000, -4)) for b in bars]
    loud = [kit.loudness(b) for b in bars]
    gains = [10 ** (bar_loud / 20) / max(loud[:4]) * (max(loud[:4]) / one) ** even for one in loud[:4]] + [10 ** (climax_loud / 20) / loud[4]]
    out = []
    for b, gain in zip(bars, gains):
        b = b * gain
        # up to .55 as it is, above that bent over: nothing ever reaches 'peak'
        knee = .55
        over = np.abs(b) > knee
        b = np.where(over, np.sign(b) * (knee + (peak - knee) * np.tanh((np.abs(b) - knee) / (peak - knee))), b)
        b = b * FADE
        b[:24] *= np.linspace(0, 1, 24)
        out.append(b)
    return out


# ------------------------------------------------------------------ the melodies

def dirge():
    """Everything that was ever put down. The bass sinks A G F E under it, and then the great bell."""
    r = Round()
    melody = ('E3 2 no, D3 .5 o, C3 1.5 o', 'D3 2 no, C3 .5 o, B2 1.5 o', 'C3 1.5 no, D3 .5 o, C3 1 o, A2 1 mo', 'B2 2 nu .9, C3 1 u 1, E3 1 no 1.15',
              'A3 2.2 ha 1.35, G3 .8 a 1.2, E3 1 mo .9')
    r.sung(melody, choir, 1, who='bass', count=9, effort=.5, attack=.12, release=.34, vibrato=.24, late=.03)
    r.sung((None, None, 'C4 1.5 no .6, D4 .5 o .6, C4 1 o .6, A3 1 mo .6', 'B3 2 nu .7, C4 1 u .8, E4 1 no .9', 'A4 2.2 ha 1.2, G4 .8 a 1.1, E4 1 mo .7'),
           choir, .6, who='tenor', count=6, effort=.45, attack=.12, release=.34, late=.03)
    for note, who, gain in (('C4', 'tenor', .5), ('E4', 'alto', .42), ('A2', 'bass', .75)):                    # all of them, once
        r.put(8.0, choir(f'{note} 3 ha, {"B3" if note == "C4" else "D4" if note == "E4" else "E2"} 1 mo .7', who, BEAT, 5, effort=.55, attack=.1, release=.35), gain, 'voice')
    for bar, (low, fifth, ring, minor) in enumerate((('A2', 'E3', 'A3', True), ('G2', 'D3', 'G3', False), ('F2', 'C3', 'F3', False), ('E2', 'B2', 'E3', True), ('A2', 'E3', 'A2', True))):
        at, grows = bar * BAR, bar == 3
        for note, gain in ((low, 1), (fifth, .6)):
            r.put(at, strings(note, 2.35, 5, attack=.22, release=.36, bright=.36, swell=((0, .8), (2, 1.5 if grows else .8))), gain)
        r.put(at, bell(ring, 2.6, .8, .25, minor), 1 if bar < 4 else 1.25, 'bells')
        r.put(at, skin(50, 1.2, .3, .15, 4), 1, 'drums')
        r.put(at + 1.5, skin(54, .9, .3, .1, 5), .55, 'drums')
        if grows:
            for i in range(8):
                r.put(at + 1 + i / 8, skin(56, .6, .3, .12, 6), .22 + .07 * i, 'drums')
    r.put(8.0, bell('A3', 2.6, .7, .1), .8, 'bells')
    r.put(8.0, bell('E4', 2.6, .9, .1), .3, 'bells')
    r.put(8.0, hard(skin(42, 1.6, .4, .3, 3), 2), 1.6, 'drums')
    for note in ('A2', 'E3', 'A3'):
        r.put(8.0, brass(note, 1.9, .55, 3, .12, .4, ((0, 1), (1.9, .5))), .7)
    return r.mixed({'voice': 0, 'band': -8, 'bells': -7, 'drums': -21}, {'*': (2.4, .34, 2600), 'drums': (1.6, .3, 900)}), dict(bass=-2.5)


def serenade():
    """Warm, by a window. In the climax somebody answers."""
    r = Round()
    r.sung(('E4 1 lu, G4 1 o, A4 .5 na, G4 1.5 o', 'C5 1.5 na, B4 .5 a, A4 1 lo, G4 1 o', 'A4 1 na, C5 1 a, D5 .5 lo, C5 1.5 o', 'B4 1.5 na, A4 .5 a, G4 1 lo, B4 1 a 1.15',
            'E5 2.3 la 1.3, D5 .5 a 1.15, C5 .7 na, G4 .5 o .85'), sing, 1, who='alto', effort=.42, vibrato=.34, attack=.07, release=.2, scoop=.45, glide=.11, breathy=.07)
    r.sung((None, None, None, None, 'C4 1 na, E4 1.3 la, G4 .5 a, E4 .7 na, E4 .5 o .8'), sing, .72, who='tenor', effort=.4, vibrato=.3, release=.22, breathy=.07)
    for notes, gain in (('G4 2.8 a, F4 .7 a, E4 .5 o', .2), ('C4 2.8 a, B3 .7 a, C4 .5 o', .25)):
        r.put(8, choir(notes, 'alto' if gain == .2 else 'tenor', BEAT, 6, effort=.25, attack=.25, release=.3), gain, 'voice')
    broken = (('C3', 'G3', 'C4', 'E4', 'G4', 'E4', 'C4', 'G3'), ('A2', 'E3', 'A3', 'C4', 'E4', 'C4', 'A3', 'E3'), ('F2', 'C3', 'F3', 'A3', 'C4', 'A3', 'F3', 'C3'),
              ('G2', 'D3', 'G3', 'B3', 'D4', 'B3', 'D4', 'G4'), ('C3', 'G3', 'E4', 'C5', 'B2', 'G3', 'D4', 'F4'))
    for bar, notes in enumerate(broken):
        for i, note in enumerate(notes):
            r.put(bar * BAR + i * .25 + chance(0, .008), pluck(note, 1.5, .45, .12, decay=.8), (1 if i == 0 else .62 + .12 * (i % 2 == 0)) * chance(.9, 1.05))
    for i, note in enumerate(('C3', 'G3', 'C4', 'E4', 'G4', 'C5', 'E5')):                                      # a hand across all of them
        r.put(8 + .018 * i, pluck(note, 2.2, .55, .05, decay=.7), .8)
    for bar, notes in enumerate((('E4', 'G3'), ('E4', 'A3'), ('F4', 'A3'), ('F4', 'B3'), ('G4', 'C4', 'E4'))):
        for note in notes:
            r.put(bar * BAR, strings(note, 2.45, 4, 1, .35, .42, bright=.32, swell=((0, .7), (1.2, 1), (2.4, .7 if bar != 3 else 1.3))), .8 if bar < 4 else 1.15, 'pad')
    for i, note in enumerate(('E6', 'G6', 'C6', 'E6')):
        r.put(8 + .25 * i, glass(note, 1.2, 4.5), .5, 'light')
    return r.mixed({'voice': 0, 'band': -5.5, 'pad': -11, 'light': -25}, {'*': (1.3, .24, 3600), 'pad': (1.8, .4, 3000)}), {}


def anthem():
    """The empty throne above the storm, and everyone who stands before it."""
    r = Round()
    tune = ('G3 1.5 ho, A3 .5 o, B3 1 ho, D4 1 o', 'C4 1.5 ha, B3 .5 a, A3 2 ho', 'C4 1 ho, D4 1 o, E4 1.5 ha, D4 .5 a', 'D4 1.5 ho, E4 .5 o, F4 1 ha 1.1, D4 1 a 1.15',
            'G4 2.5 ha 1.35, F4 .5 a 1.2, D4 1 ho')
    low = [t and ', '.join(' '.join([w.split()[0][:-1] + str(int(w.split()[0][-1]) - 1)] + w.split()[1:]) for w in t.split(',')) for t in tune]
    r.sung(tune, choir, 1, who='tenor', count=10, effort=.62, attack=.05, release=.24, vibrato=.25, scoop=.3, late=.018)
    r.sung(low, choir, .8, who='bass', count=8, effort=.6, attack=.05, release=.24, late=.018)
    for notes, who, gain in (('B4 2.5 ha, A4 .5 a, G4 1 o .8', 'alto', .55), ('D4 3 ha, B3 1 o .8', 'tenor', .5)):
        r.put(8, choir(notes, who, BEAT, 6, effort=.55, attack=.06, release=.3), gain, 'voice')
    chords = (('G2', 'D3', 'G3', 'B3'), ('F2', 'C3', 'F3', 'A3'), ('C3', 'G3', 'C4', 'E4'), ('D3', 'A3', 'C4', 'F4'), ('G2', 'D3', 'G3', 'B3', 'D4', 'G4'))
    for bar, chord in enumerate(chords):
        at = bar * BAR
        for i, note in enumerate(chord):
            for start, lasts, loud in ((0, .72, .8), (.75, .22, .55), (1, .95, .7)) if bar < 4 else ((0, 1.2, 1.0), (1.25, .2, .7), (1.5, .55, .75)):
                r.put(at + start, brass(note, lasts, loud, 3, .035, .1), (.9 if i == 0 else .6) * (1 + .12 * (bar == 3)))
        march = ((0, 1), (.5, .5), (.75, .4), (.875, .4), (1, .8), (1.25, .35), (1.375, .35), (1.5, .6), (1.75, .5)) if bar < 4 else ((0, 1.2), (.5, .5), (1, .9), (1.25, .5), (1.5, .8), (1.75, .5))
        for start, loud in march:
            r.put(at + start, snare(.2, loud * chance(.9, 1.05), .9), .55, 'drums')
            if loud > .7:
                r.put(at + start - .028, snare(.12, .3, .7), .5, 'drums') if start else None                    # a grace note
        for start, loud in ((0, 1), (1, .8)):
            r.put(at + start, skin(58, .9, .45, .4, 5), loud * 1.3, 'drums')
    for i in range(16):
        r.put(7 + i / 16, snare(.12, .25 + .045 * i, .8), .5, 'drums')
        r.put(7 + i / 16, skin(74, .5, .5, .2, 7), .2 + .05 * i, 'drums')
    r.put(8, cymbal(2.6, 1.5), .9, 'drums')
    r.put(8, hard(skin(46, 1.6, .5, .5, 3), 2), 1.6, 'drums')
    for i, note in enumerate(('G4', 'B4', 'D5')):
        r.put(8 + .125 * i, brass(note, .3 if i < 2 else 1.1, .9, 2, .02, .15), .5)
    return r.mixed({'voice': 0, 'band': -5.5, 'drums': -15}, {'*': (1.9, .3, 3400), 'drums': (1.4, .25, 2600)}), dict(bass=-1.5)


def capriccio():
    """Letters that sort themselves. It runs, it stops to see who follows, and then the whole room goes round."""
    r = Round()
    r.sung(('D5 .5 ta, F5 .25 ri, E5 .25 di, D5 .5 ta, A4 .5 da, D5 .5 ta, E5 .5 ti, F5 .5 ta', 'E5 .5 ta, G5 .25 ri, F5 .25 di, E5 .5 ta, C5 .5 da, E5 .5 ta, F5 .5 ti, G5 .5 ta',
            'A5 .25 ti, G5 .25 ri, F5 .25 di, E5 .25 ri, F5 .5 ta, D5 .5 da, G5 .25 ti, F5 .25 ri, E5 .25 di, D5 .25 ri, E5 .5 ta, C5 .5 da',
            'B4 .5 ta, D5 .5 ta, G5 .5 ti 1.1, r 1.5, A4 .25 da .8, B4 .25 di .9, C5 .25 ri, D5 .25 ti 1.1',
            'E5 .25 ti 1.1, F5 .25 ri 1.1, G5 .25 di 1.1, A5 .25 ri 1.15, B5 .25 ti 1.2, C6 .25 ri 1.2, D6 1.4 ha 1.3, A5 .3 ta, D5 .3 da'),
           sing, 1, who='soprano', effort=.45, vibrato=.3, attack=.018, release=.05, scoop=.12, glide=.04, breathy=.05, teeth=.7)
    r.put(9.6, sing('D5 .5 hiu .9', 'soprano', BEAT, effort=.3, scoop=-9, attack=.02, release=.1, vibrato=.1), .5, 'voice')           # and it laughs
    chords = (('D3', 'A3', 'D4', 'F4'), ('C3', 'G3', 'C4', 'E4'), ('F3', 'C4', 'F4', 'A4'), ('G2', 'B3', 'D4', 'G4'), ('D3', 'A3', 'D4', 'F4'))
    for bar, chord in enumerate(chords):
        at = bar * BAR
        halves = ((chord[0], chord[1:]), (chord[1], chord[1:])) if bar != 2 else (('F3', ('C4', 'F4', 'A4')), ('C3', ('G3', 'C4', 'E4')))
        for half, (low, high) in enumerate(halves):
            if bar == 3 and half:
                break
            for step in (0, 2):
                r.put(at + half + step * .25, pizzicato(low if step == 0 else chord[1], .5, .3), 1)
                for note in high[-2:]:
                    r.put(at + half + step * .25 + .25, pizzicato(note, .35, .45), .55)
                r.put(at + half + step * .25 + .25, wood(1050, .09), .10, 'ticks')
            r.put(at + half, wood(620, .12), .16, 'ticks')
    for i in range(3):                                                                                       # who follows? tick, tick, tick
        r.put(7 + .25 * i - .25, wood(900 + 170 * i, .1), .3, 'ticks')
    for i, note in enumerate(('A4', 'B4', 'C5', 'D5')):
        r.put(7.5 + .125 * i, pizzicato(note, .3, .5), .6 + .1 * i)
    for bar, notes in enumerate((('D6', 'A5', None, 'F5'), ('E6', 'C6', None, 'G5'), ('A6', 'F6', 'E6', 'C6'), ('G6', None, None, None))):
        for i, note in enumerate(notes):
            if note:
                r.put(bar * BAR + .5 * i + .25, glass(note, .5, 11), .6, 'light')
    whirl = ('D5', 'F5', 'A5', 'D6', 'F6', 'A6', 'F6', 'D6', 'A5', 'F5')                                      # round and round, faster and faster
    at, step, i = 0.0, .125, 0
    while at < 1.5:
        r.put(8 + at, glass(whirl[i % len(whirl)], .4, 10), .75, 'light')
        r.put(8 + at, pizzicato(whirl[i % len(whirl)][0] + str(int(whirl[i % len(whirl)][1]) - 1), .3, .5), .5)
        at, step, i = at + step, step * .93, i + 1
    t = axis(1.3)
    r.put(8.3, noise(1.3, 900, 6000) * hill(1.3, .6) * (.4 + .6 * np.sin(TAU * np.cumsum(3 + 5 * t) / SR) ** 2), .10, 'light')
    for start, note in ((0, 'D3'), (0, 'A3'), (.5, 'A2'), (1.0, 'G2'), (1.5, 'A2'), (1.75, 'D3')):
        r.put(8 + start, pizzicato(note, .6, .4), 1.2)
    r.put(9.75, wood(520, .15), .4, 'ticks')
    return r.mixed({'voice': 0, 'band': -4, 'light': -12, 'ticks': -17}, {'*': (.8, .16, 4200)}), dict(climax_loud=-16.6)


def war_song():
    """Red rain. Two armies, one chant; nobody remembers which side began it."""
    r = Round()
    chant = ('E3 .5 ho 1.2, E3 .5 ho, r .5, E3 .5 ra, G3 .5 gu, F3 .5 da, E3 1 ho 1.1', 'E3 .5 ho 1.2, E3 .5 ho, r .5, E3 .5 ra, A3 .5 gu, G3 .5 da, F3 1 ho 1.1',
             'G3 .5 ho 1.2, G3 .5 ho, r .5, G3 .5 ra, B3 .5 gu, A3 .5 da, G3 1 ho 1.1', 'F3 .5 ho 1.1, F3 .5 ho 1.1, A3 .5 ra 1.1, A3 .5 ra 1.15, C4 .5 da 1.2, C4 .5 da 1.2, B3 .5 gu 1.25, B3 .5 ha 1.3',
             'E4 1.7 ha 1.5, D4 .3 a 1.4, B3 .5 ho 1.3, r .5, E3 .4 ho 1.25, r .1, E3 .4 ho 1.25')
    up = {'E': 'B', 'F': 'C', 'G': 'D', 'A': 'E', 'B': 'F', 'C': 'G', 'D': 'A'}

    def fifth(text):
        out = []
        for word in text.split(', '):
            p = word.split()
            if p[0] != 'r':
                p[0] = up[p[0][0]] + str(int(p[0][1]) + (p[0][0] in 'FGABCDE' and up[p[0][0]] in 'CDEFG' and p[0][0] in 'FGAB'))
            out.append(' '.join(p))
        return ', '.join(out)
    hardly = dict(effort=.95, attack=.02, release=.09, vibrato=.05, scoop=.9, late=.016, spread=.16, glide=.05, teeth=.9)
    r.sung(chant, choir, 1, who='bass', count=10, **hardly)
    r.sung([fifth(c).replace('F4', 'E4') for c in chant], choir, .62, who='tenor', count=8, **hardly)
    r.sung((None, None, None, None, 'B4 1.7 ha 1.4, A4 .3 a 1.3, E4 .5 ho 1.2'), choir, .5, who='alto', count=6, **hardly)
    r.sung((None, None, 'r 1, G2 .5 hu, r 2.5', 'r 3, B2 .5 ho, B2 .5 ha', 'E2 2 ha 1.4, E2 .5 ho, r .5, E2 .4 ho, r .1, E2 .4 ho'), choir, .7, who='bass', count=6, **hardly)
    beat = ((0, 1.2, 60), (.25, .35, 92), (.5, .7, 60), (.75, .9, 92), (.875, .4, 92), (1, 1.0, 60), (1.25, .45, 92), (1.375, .4, 92), (1.5, .8, 74), (1.75, .7, 92))
    for bar in range(4):
        for start, loud, pitch in beat:
            r.put(bar * BAR + start + chance(0, .006), hard(skin(pitch * chance(.98, 1.02), .7, .6, .75, 6.5), 2), loud * chance(.92, 1.05), 'drums')
        for start in (.5, 1.5):
            r.put(bar * BAR + start, snare(.16, .8, .5), .4, 'drums')
    for i in range(12):
        r.put(7 + i / 12, hard(skin(92 + 3 * i, .4, .6, .6, 8), 2), .3 + .05 * i, 'drums')
    for start, loud in ((0, 1.7), (.5, .9), (.75, .9), (1, 1.2), (1.5, 1.4), (1.75, 1.5)):
        r.put(8 + start, hard(skin(50, 1.0, .6, .8, 4.5), 2.2), loud, 'drums')
        r.put(8 + start, anvil(610, .8, 7), .16 * loud, 'drums')
    for bar in range(4):
        r.put(bar * BAR + .75, anvil(720, .35, 14), .07, 'drums')
    r.put(8, cymbal(1.8, 2.6, low=1800), .5, 'drums')
    for bar, (low, high) in enumerate((('E2', 'B2'), ('E2', 'B2'), ('G2', 'D3'), ('F2', 'C3'), ('E2', 'B2'))):
        for start, lasts, loud in ((0, .42, .8), (.75, .5, .7), (1.5, .45, .75)) if bar < 4 else ((0, .95, 1), (1.0, .3, .8), (1.5, .2, .9), (1.75, .25, .9)):
            for note, gain in ((low, 1), (high, .8), (low[0] + '3', .5)):
                r.put(bar * BAR + start, brass(note, lasts, loud, 3, .02, .06), gain)
    return r.mixed({'voice': 0, 'band': -7, 'drums': -10.5}, {'*': (.9, .18, 3000), 'drums': (.9, .2, 1800)}), dict(bass=-3)


def lullaby():
    """Every lamp is out and someone is awake in each room. Two beats of three; a wave that lifts and lays down."""
    r = Round()
    third = 1 / 3
    r.sung(('A4 2 M, C5 1 M, B4 2 mu .95, A4 1 u .9', 'G4 3 mu, E4 3 u .9', 'F4 2 M, A4 1 M, G4 2 mu .95, F4 1 u .9', 'E4 3 mu, G4 2 u 1, A4 1 o 1.05', 'C5 2 mo 1.05, E5 2.6 ou 1.1, C5 1.4 u .75'),
           sing, 1, beat=third, who='alto', effort=.18, vibrato=.2, rate=4.8, breathy=.13, attack=.1, release=.26, scoop=.2, glide=.14)
    for notes, who, gain in (('F4 4.6 u, E4 1.4 u .7', 'alto', .42), ('A3 4.6 u, G3 1.4 u .7', 'tenor', .42), ('F3 4.6 u, C3 1.4 u .7', 'bass', .42)):
        r.put(8, choir(notes, who, third, 6, effort=.12, breathy=.14, attack=.34, release=.35), gain, 'voice')
    box = (('F5', 'C6', 'A5', 'E6', 'C6', 'A5'), ('E5', 'C6', 'G5', 'D6', 'C6', 'G5'), ('D5', 'A5', 'F5', 'C6', 'A5', 'F5'), ('E5', 'B5', 'G5', 'C6', 'A5', 'E5'))
    for bar, notes in enumerate(box):
        for i, note in enumerate(notes):
            r.put(bar * BAR + i * third + chance(0, .01), music_box(note, 1.9), (.95 if i in (0, 3) else .62) * chance(.88, 1.05))
    falls = ('E6', 'C6', 'B5', 'A5', 'G5', 'E5', 'C5')                                                        # and runs down
    at = 0.0
    for i, note in enumerate(falls):
        r.put(8 + at, music_box(note, 2.0), .9 - .06 * i)
        at += .17 + .035 * i
    r.put(8, music_box('F5', 2.2), .7)
    for bar, notes in enumerate((('F3', 'C4', 'A3'), ('E3', 'C4', 'G3'), ('D3', 'A3', 'F3'), ('C3', 'G3', 'E4'), ('F3', 'C4', 'A4'))):
        for note in notes:
            r.put(bar * BAR, strings(note, 2.5, 4, 1, .5, .5, vibrato=.14, bright=.2), .8 if bar < 4 else 1.2, 'pad')
    for bar, note in enumerate(('C6', 'G5', 'A5', 'E5', 'E6')):
        r.put(bar * BAR, rubbed(note, 2.4, .7, .9), .5 if bar < 4 else 1, 'glass')
    r.put(8, back(whispers(1.7, 3, 4, .3)) * hill(1.7, .5), .5, 'glass')
    return r.mixed({'voice': 0, 'band': -6.5, 'pad': -10, 'glass': -19}, {'*': (2.0, .32, 3200)}), dict(bar_loud=-20.5, climax_loud=-17.6)


def aria():
    """A sun that comes up every time someone thinks of it: in minor until the light breaks."""
    r = Round()
    r.sung(('A4 2 na .85, B4 .5 a .85, C5 1.5 o .9', 'C5 1.5 na .95, D5 .5 a, F5 2 o', 'E5 1.5 na, F5 .5 a, G5 2 a 1.05', 'G5 1 na 1.1, A5 1 a 1.15, B5 2 a 1.25',
            'C6 2.8 a 1.35, B5 .3 a 1.2, G5 .4 na 1.1, E5 .5 o .85'), sing, 1, who='soprano', effort=.55, vibrato=.5, rate=5.8, attack=.07, release=.2, scoop=.4, glide=.1, breathy=.045)
    harp = (('A2', 'E3', 'A3', 'C4', 'E4', 'A4', 'C5', 'E5'), ('F2', 'C3', 'F3', 'A3', 'C4', 'F4', 'A4', 'C5'), ('C3', 'G3', 'C4', 'E4', 'G4', 'C5', 'E5', 'G5'), ('G2', 'D3', 'G3', 'B3', 'D4', 'G4', 'B4', 'D5'))
    for bar, notes in enumerate(harp):
        for i, note in enumerate(notes + tuple(reversed(notes[1:-1])) if bar < 3 else notes + ('G4', 'B4', 'D5', 'F5', 'G5', 'B5', 'D6', 'F6')):
            r.put(bar * BAR + .125 * i, pluck(note, 1.3, .5, .1, decay=.9), (1 if i == 0 else .55) * (.8 + .1 * bar))
    for i, note in enumerate(('C3', 'G3', 'C4', 'E4', 'G4', 'C5', 'E5', 'G5', 'C6', 'E6', 'G6')):
        r.put(8 + .045 * i, pluck(note, 2.0, .6, .05, decay=.7), .8)
    for bar, notes in enumerate((('A2', 'E3', 'C4'), ('F2', 'A3', 'C4', 'F4'), ('G2', 'G3', 'C4', 'E4', 'G4'), ('G2', 'B3', 'D4', 'G4', 'B4'), ('C3', 'G3', 'E4', 'G4', 'C5', 'E5'))):
        for i, note in enumerate(notes):
            r.put(bar * BAR, strings(note, 2.36, 4, 1, .2, .34, bright=.4 + .05 * bar, tremolo=0 if i == 0 or bar == 4 else 7.5, swell=((0, .75), (2, 1.1 + .15 * bar)) if bar < 4 else ((0, 1.2), (2.3, .6))),
                  (.6 + .13 * bar) / len(notes) ** .5 * 1.7, 'pad')
    for bar, notes in ((2, ('C3', 'G3')), (3, ('D3', 'G3', 'B3')), (4, ('C3', 'G3', 'C4', 'E4', 'G4'))):
        for note in notes:
            r.put(bar * BAR, brass(note, 1.95, .5 if bar < 4 else .8, 3, .3 if bar < 4 else .06, .3, ((0, .5), (1.95, 1.1)) if bar < 4 else ((0, 1.1), (1.95, .5))), .8, 'horns')
    for notes, who, gain in (('E5 3 a, D5 .6 a, C5 .4 o', 'soprano', .3), ('G4 3 a, G4 1 o', 'alto', .32), ('C4 3 a, B3 .6 a, A3 .4 o', 'tenor', .34), ('C3 3 a, E3 1 o', 'bass', .34)):
        r.put(8, choir(notes, who, BEAT, 7, effort=.5, attack=.07, release=.32), gain, 'choir')
    swell = noise(1.6, 2600, 12000) * np.linspace(0, 1, int(SR * 1.6)) ** 3
    r.put(6.4, swell, .5, 'drums')
    for i in range(14):
        r.put(7 + i / 14, skin(65, .5, .4, .15, 6), .15 + .06 * i, 'drums')
    r.put(8, cymbal(2.6, 1.3), 1.1, 'drums')
    r.put(8, hard(skin(49, 1.6, .5, .3, 3), 2), 1.4, 'drums')
    for i, note in enumerate(('C6', 'E6', 'G6', 'C7')):
        r.put(8 + .0625 * i, bell(note, 2.0, 1.2, .2, False), .3, 'drums')
    return r.mixed({'voice': 0, 'band': -8, 'pad': -9, 'horns': -11, 'choir': -9, 'drums': -15}, {'*': (2.2, .32, 4200)}), dict(climax_loud=-15.6)


def ghost(note, seconds, drift, who='alto', seen=0.5):
    """A voice drawn backwards that slides without arriving, half of it no voice at all."""
    one = sing(f'{note} {seconds} o', who, 1, seconds + .1, vibrato=.1, effort=.3, attack=.3, release=.3)
    one = bent(one, line(len(one) / SR, (0, 0), (seconds, drift)))
    return one * (1 - seen) + rung(one, line(len(one) / SR, (0, 31), (seconds, 47)), 1) * seen


def unsung():
    """Nobody sings. Something is not sung, and when it is loudest it is a door."""
    r = Round()
    for bar in range(5):                                                                                     # felt more than heard
        r.put(bar * BAR, sub(36.7, 2.55, .5, .5, 1.5, 2.2), .9 if bar < 4 else .5, 'low')
        r.put(bar * BAR, sub(73.4, 2.55, .6, .6, .5, 1.2), .22, 'low')
    r.put(.35, back(breath(1.35, False, .8)), .5, 'air')                                                       # it breathes in, from the wrong side
    r.put(2.6, back(tone(whispers(1.1, 1, 4.5, .3, 1), (100, 0), (3000, 0), (7000, -8))), .28, 'air')
    r.put(3.1, rubbed('F6', .8, .7, .06), .05, 'air')                                                         # a glass that is held shut
    r.put(4.2, back(breath(1.5, False, .8)), .55, 'air')
    r.put(5.0, ghost('B3', .9, -1.5, 'alto', .7), .1, 'air')
    grows = back(choir('F3 1.7 o', 'tenor', 1, 6, effort=.4, attack=.05, release=.8))[-int(SR * 1.9):]
    grows = grows * np.linspace(0, 1, len(grows)) ** 2.2
    r.put(8 - len(grows) / SR - .02, grows, .5, 'air')                                                        # what comes, comes backwards, and stops just before
    r.put(6.5, back(cymbal(1.45, 2.2)), .22, 'air')
    # the chord: fourths that do not fit upon a tritone, half of them rising while the other half sink
    t = axis(1.5)
    closing = np.minimum(1, t / .012) * (1 - smooth((t - 1.36) / .06))
    whole = np.zeros(len(t))
    for i, (note, who) in enumerate((('B2', 'bass'), ('F3', 'bass'), ('Bb3', 'tenor'), ('E4', 'tenor'), ('A4', 'alto'), ('Eb5', 'alto'), ('G#5', 'soprano'), ('D6', 'soprano'))):
        one = choir(f'{note} 1.6 a', who, 1, 4, effort=.6, attack=.015, release=.1, scoop=0)
        one = bent(one, line(len(one) / SR, (0, 0), (.25, 0), (1.5, 1.4 if i % 2 else -1.4)))[:len(t)]
        kit.put(whole, one, 0, .8 if i < 6 else .5)
    whole = whole + .35 * rung(whole, line(1.5, (0, 60), (1.5, 97)), 1)[:len(t)]
    r.put(8.0, whole * closing, 1, 'chord')
    r.put(8.0, sub(line(1.5, (0, 55), (1.5, 31)), 1.5, .01, .1, 2.4, 2.5) * closing, 1.0, 'chord')
    r.put(8.0, noise(.5, 60, 2400) * dies(.5, 9), .5, 'chord')
    whole = r.mixed({'low': -20, 'air': -9, 'chord': 0}, {'*': (2.0, .3, 2400), 'chord': (1.6, .16, 3000)})
    # after the chord there is nothing at all: the hall itself is shut
    whole[4] *= 1 - .97 * smooth((axis(BAR + TAIL) - 1.42) / .1)
    return whole, dict(bar_loud=-27, climax_loud=-15.6, bass=6, even=.2)


SONGS = {'lead': dirge, 'tin': serenade, 'bronze': anthem, 'iron': capriccio, 'mixed': war_song, 'silver': lullaby, 'gold': aria, 'formless': unsung}


def make(gate):
    kit.seed(4100 + 10 * list(SONGS).index(gate))
    bars, levels = SONGS[gate]()
    return finished(bars, **levels)


def main(path, only=None):
    gap = np.zeros(int(SR * .7))
    whole = np.concatenate([part for gate in SONGS if not only or gate in only for part in (joined(make(gate)), gap)])
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 's16le', '-ar', str(SR), '-ac', '1', '-i', 'pipe:0', '-c:a', 'libvorbis', '-q:a', '5', path],
                   input=np.asarray(np.clip(whole, -1, 1) * 32767, dtype='<i2').tobytes(), check=True)


if __name__ == '__main__':
    main(sys.argv[1], sys.argv[2].split(',') if len(sys.argv) > 2 else None)
