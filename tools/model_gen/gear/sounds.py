"""Makes the sounds of the revolver, the backpack and the accessories ring from nothing (numpy; ffmpeg with libvorbis writes the .ogg files), and their
entries in sounds.json and their subtitles in lang/en_us.json.

    python3 tools/model_gen/gear/sounds.py [--only revolver.fire_3,backpack.open] [--look sheet.png]

Files: sounds/gear/, mono 44.1 kHz. A new sound: a function here and a line in SOUNDS (its event must also be registered in sound/ModSounds.java).
A new revolver tier: a line in SHOTS and one in SOUNDS. The times inside the reload sounds follow client/revolver/RevolverMotion.
"""
import json
import os
import subprocess
import sys
import zlib

import numpy as np

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path[:0] = [HERE, os.path.join(HERE, '../everlasting')]
import sound_kit as kit  # noqa: E402
from sound_kit import SR, TAU, axis, bell, breath, chance, noise, put, room, silence, tone  # noqa: E402
from gear_kit import ROOT  # noqa: E402

ASSETS = os.path.join(ROOT, 'src/main/resources/assets/circle_of_inevitability')


# ---- the workshop: struck metal, leather, cloth

def struck(freqs, decays, gains=None, seconds=.3, snap=.5, high=9000):
    """A piece of metal that is hit: its own tones, each dying at its own pace (per second), and the tick of the blow itself."""
    t = axis(seconds)
    out = np.zeros(len(t))
    for i, f in enumerate(freqs):
        f *= 1 + chance(-.012, .012)
        out += (gains[i] if gains else 1 / (1 + i * .55)) * np.sin(TAU * f * t + chance(0, TAU)) * np.exp(-t * decays[min(i, len(decays) - 1)])
    return (out / max(1, len(freqs) ** .5) + snap * noise(seconds, 1800, high) * np.exp(-t * 900)) * np.minimum(1, t / .0004)


def clack(size=1.0, gain=1.0):
    """Steel on steel, small and dry. 'size' 1 is a hammer, 2 the whole drum, .5 a small catch."""
    s = struck([2350 / size, 3720 / size, 5480 / size, 7900 / size], [95, 120, 150, 190], seconds=.12, snap=.9)
    t = axis(.12)
    return gain * (s + .55 * np.sin(TAU * 330 / size * t) * np.exp(-t * 75))


def tinkle(pitch=1.0):
    """An empty brass case on the ground."""
    return struck([4180 * pitch, 6930 * pitch, 9050 * pitch, 11800 * pitch], [26, 34, 46, 60], seconds=.28, snap=.25, high=12000)


def scrape(seconds, low, high, rough=60):
    t = axis(seconds)
    return noise(seconds, low, high) * np.sin(np.pi * np.clip(t / seconds, 0, 1)) ** .7 * (.6 + .4 * np.abs(np.sin(TAU * rough * t * (1 + .3 * np.sin(TAU * 3 * t)))))


def creak(seconds, low=170, high=320):
    """Leather bent: many small slips that come faster and slower."""
    out, at = silence(seconds), .0
    while at < seconds - .03:
        far = at / seconds
        f = low + (high - low) * np.sin(np.pi * far) + chance(-20, 20)
        t = axis(.022)
        put(out, np.sin(TAU * f * 3.1 * t) * np.exp(-t * 260) + .7 * noise(.022, 500, 3200) * np.exp(-t * 340), at, .35 + .65 * np.sin(np.pi * far))
        at += 1 / (f * .33) * chance(.7, 1.4)
    return out


def rustle(seconds, low=700, high=6500, folds=5):
    out = silence(seconds)
    for i in range(folds):
        long = chance(.05, .16)
        t = axis(long)
        put(out, noise(long, low * chance(.7, 1.4), high) * np.sin(np.pi * t / long) ** 1.4, chance(0, max(.01, seconds - long)), chance(.4, 1))
    return out


def buckle(pitch=1.0):
    return struck([3150 * pitch, 4420 * pitch, 6740 * pitch], [38, 50, 70], seconds=.2, snap=.5)


def thump(low=70, seconds=.2, soft=26):
    t = axis(seconds)
    return (np.sin(TAU * (low * t + low * .5 * (1 - np.exp(-t * 40)) / 40)) * np.exp(-t * soft) + .35 * noise(seconds, 90, 700) * np.exp(-t * soft * 2)) * np.minimum(1, t / .002)


# ---- the shots

#        deep: where the boom ends (Hz), falls: how fast it dies, long: how long it rolls (s), dark: the highest of its roar, ring: the gun's own tones
SHOTS = {1: dict(deep=62, long=.75, dark=5200, boom=.75, falls=19, ring=(1850, 2900, 4300), roll=.30),
         2: dict(deep=52, long=.95, dark=6400, boom=.8, falls=17, ring=(2450, 3680, 5900, 8200), roll=.32, silver=.5),
         3: dict(deep=38, long=1.35, dark=4200, boom=1.0, falls=11, ring=(1100, 1720, 2600), roll=.38, knell=True)}


def shot(tier):
    o = SHOTS[tier]
    total = 3.0 if o.get('knell') else 1.7
    out = silence(total)
    t = axis(1.4)
    way = chance(.94, 1.06)
    # the crack: the ball leaves faster than sound
    c = axis(.03)
    put(out, noise(.03, 1500, 15000) * np.exp(-c * 230), 0, 1.6)
    put(out, np.sign(np.sin(TAU * 420 * c)) * np.exp(-c * 420), 0, .5)
    # the blast: a roar whose top goes first
    roar = noise(1.4, 60, o['dark'] * way)
    low = noise(1.4, 45, 900)
    put(out, roar * np.exp(-t * 30) * 1.15 + low * np.exp(-t * 17) * .75, .0008, 1.0)
    # the boom under it, falling
    fall = o['deep'] * way + 150 * np.exp(-t * 34)
    put(out, np.sin(np.cumsum(fall) * TAU / SR) * np.exp(-t * o['falls']) * np.minimum(1, t / .0015), .001, o['boom'])
    # the gun rings, the drum turns on
    put(out, struck(o['ring'], [30, 38, 52, 70], seconds=.25, snap=0), .004, .16 + o.get('silver', 0) * .3)
    put(out, clack(1.2), .125, .055)
    put(out, clack(.8), .17, .045)
    out = np.tanh(out * 1.6) / np.tanh(1.6)
    # it rolls away over the land, and comes back from something far off
    n = axis(o['long'] * 1.6)
    away = noise(o['long'] * 1.6, 90, 1500) * np.exp(-n * 4.2 / o['long']) * np.minimum(1, n / .03) * (1 + .5 * np.sin(TAU * 7 * n + chance(0, 6)))
    put(out, away, .02, o['roll'])
    for late, gain in ((.17 * way, .22), (.31, .12), (.46 / way, .07)):
        put(out, tone(noise(.2, 120, 1900) * np.exp(-axis(.2) * 26), (100, 0), (2000, -6)), late, gain * o['roll'] * 2.2)
    if o.get('knell'):
        toll = bell('D3', 2.9, slow=1.15, dull=.25)
        put(out, toll / np.max(np.abs(toll)), .015, .34)
        sigh = np.zeros(int(SR * 1.9))                                   # something goes with it, and it is sorry
        for note in (1, 1.189, 1.498):
            s = axis(1.9)
            slide = 293.7 * note * 2 ** (-(s / 1.9) * 3 / 12) * (1 + .008 * np.sin(TAU * 5.1 * s + note))
            sigh += tone(np.sin(np.cumsum(slide) * TAU / SR) ** 3, (300, 0), (900, 4), (3000, -14)) * np.sin(np.pi * np.clip(s / 1.9, 0, 1)) ** 1.6
        put(out, sigh / 3 + .5 * noise(1.9, 500, 2600) * np.sin(np.pi * axis(1.9) / 1.9) ** 2 * .5, .35, .16)
        out = room(out, 1.8, .22, dark=2600)[:len(out)]
    return out


def empty():
    out = silence(.3)
    put(out, clack(.7), 0, .35)
    put(out, clack(1.0), .055, 1)
    put(out, struck([1480, 2210], [22, 30], seconds=.22, snap=0), .057, .16)
    return out


# ---- the reload

def reload_open():
    """The catch, the drum swings out and stops, the rod is struck, the empty cases fall."""
    out = silence(1.15)
    put(out, clack(.55), 0, .5)
    put(out, scrape(.12, 1400, 5200, 45), .10, .22)
    put(out, clack(1.9), .245, .75)
    put(out, scrape(.05, 2200, 7000, 90), .295, .4)
    put(out, clack(.9), .325, .8)
    at = .50
    for i in range(6):
        put(out, tinkle(chance(.86, 1.14)), at, chance(.25, .55))
        put(out, tinkle(chance(.95, 1.2)), at + chance(.07, .11), .14)
        at += chance(.03, .10)
    return out


def reload_round():
    """A cartridge slides in and its rim meets the drum."""
    out = silence(.3)
    put(out, scrape(.09, 1800, 6500, 80), 0, .30)
    put(out, struck([2900, 4300, 6100], [70, 85, 110], seconds=.14, snap=.8), .085, .8)
    put(out, clack(1.3), .095, .35)
    return out


def reload_close():
    """The wrist flicks it shut."""
    out = silence(.45)
    put(out, scrape(.10, 900, 4200, 40), .02, .20)
    put(out, clack(2.1), .125, 1)
    put(out, clack(.8), .142, .6)
    put(out, thump(120, .12, 45), .125, .35)
    put(out, struck([1650, 2480, 3900], [20, 28, 40], seconds=.28, snap=0), .128, .14)
    return out


def spin():
    """The drum runs round on its ratchet and slows down."""
    out, at, gap = silence(.95), 0.0, .024
    while at < .78:
        put(out, clack(.62 + chance(-.04, .04)), at, .75 * (1 - at) ** .8)
        at += gap
        gap *= 1.105
    t = axis(.8)
    return out + np.concatenate([noise(.8, 2500, 8000) * np.exp(-t * 4) * .035, np.zeros(len(out) - len(t))])


def hit(whine):
    out = silence(.8)
    put(out, thump(105, .16, 34), 0, .8)
    c = axis(.12)
    put(out, noise(.12, 500, 7500) * np.exp(-c * 55), 0, .9)
    for _ in range(5):                                                   # what it broke loose comes down
        put(out, struck([chance(1900, 3600), chance(3800, 5600)], [120, 150], seconds=.06, snap=.6), chance(.05, .3), chance(.05, .16))
    if whine:
        t = axis(.55)
        f = whine * 2 ** (-(t / .55) * 9 / 12) * (1 + .02 * np.sin(TAU * 38 * t))
        put(out, (np.sin(np.cumsum(f) * TAU / SR) + .3 * np.sin(2 * np.cumsum(f) * TAU / SR)) * np.exp(-t * 6.5) * np.minimum(1, t / .01), .012, .32)
    return out


# ---- the bag and the ring

def bag_open():
    out = silence(.75)
    put(out, buckle(chance(.95, 1.05)), 0, .55)
    put(out, buckle(1.2), .06, .28)
    put(out, creak(.34), .08, .55)
    put(out, rustle(.42, folds=6), .16, .55)
    put(out, thump(95, .14, 40), .30, .22)
    return out


def bag_close():
    out = silence(.62)
    put(out, rustle(.24, 600, 5200, 4), 0, .5)
    put(out, thump(85, .18, 32), .15, .6)
    put(out, creak(.16, 200, 260), .18, .35)
    put(out, buckle(1.08), .33, .4)
    put(out, clack(.6), .37, .5)
    return out


def bag_on():
    """Swung over the shoulders, pulled tight."""
    out = silence(.95)
    put(out, rustle(.30, 400, 4200, 4), 0, .55)
    put(out, thump(68, .26, 20), .20, .95)
    put(out, noise(.05, 700, 5200) * np.exp(-axis(.05) * 90), .20, .5)
    put(out, buckle(.9), .27, .22)
    put(out, creak(.26, 150, 230), .36, .6)
    put(out, scrape(.11, 1600, 5600, 34), .56, .28)
    put(out, buckle(1.1), .67, .45)
    return out


def ring(up):
    """A small gold ring is turned: two high notes, up when it opens, down when it closes."""
    out = silence(.75)
    notes = (1318.5, 1975.5) if up else (1975.5, 1318.5)
    for i, f in enumerate(notes):
        put(out, struck([f, f * 2.76, f * 5.40, f * 2.003], [7, 13, 24, 9], [1, .34, .14, .30], seconds=.62, snap=.12), i * .075, .8 - i * .1)
    put(out, clack(.45), 0, .16)
    return room(out, .7, .12)[:len(out)]


#   event: how loud its loudest 0.4 s should be (dB), how far it is heard (blocks; 16 is the game's own), its subtitle, its takes
SOUNDS = {
    'revolver.fire_1': (-18, 64, 'Revolver fires', [lambda: shot(1)] * 3),
    'revolver.fire_2': (-17.5, 72, 'Nighthawk revolver fires', [lambda: shot(2)] * 3),
    'revolver.fire_3': (-17, 96, 'Requiem tolls', [lambda: shot(3)] * 3),
    'revolver.empty': (-30, 0, 'Revolver clicks empty', [empty] * 2),
    'revolver.reload_open': (-28, 0, 'Cylinder swings out', [reload_open] * 2),
    'revolver.reload_round': (-30, 0, 'Bullet slides in', [reload_round] * 3),
    'revolver.reload_close': (-27, 0, 'Cylinder snaps shut', [reload_close] * 2),
    'revolver.spin': (-31, 0, 'Cylinder spins', [spin] * 2),
    'revolver.hit': (-22, 32, 'Bullet strikes', [lambda: hit(0), lambda: hit(2350), lambda: hit(0), lambda: hit(3050)]),
    'backpack.open': (-27, 0, 'Backpack opens', [bag_open] * 2),
    'backpack.close': (-27, 0, 'Backpack closes', [bag_close] * 2),
    'backpack.equip': (-25, 0, 'Backpack is put on', [bag_on] * 2),
    'accessories.open': (-30, 0, 'Ring chimes', [lambda: ring(True)]),
    'accessories.close': (-31, 0, 'Ring chimes', [lambda: ring(False)]),
}

# silence before a sound that starts together with another one and should follow it (seconds)
LEAD = {'revolver.spin': .13}


def finish(s, loud):
    """No thud of direct current, no click at either end, as loud as asked; a peak that is too high is pressed down."""
    s = tone(s - np.mean(s), (25, -30), (45, 0), (12000, 0), (18000, -8))
    begins = np.nonzero(np.abs(s) > .004 * np.max(np.abs(s)))[0][0]
    s = s[max(0, begins - 40):]
    last = np.nonzero(np.abs(s) > .0015 * np.max(np.abs(s)))[0][-1]
    s = s[:min(len(s), last + 400)].copy()
    n = min(len(s) // 3, int(SR * .04))
    s[-n:] *= np.linspace(1, 0, n) ** 1.5
    s[:20] *= np.linspace(0, 1, 20)
    for _ in range(4):
        s = s * 10 ** ((loud - kit.decibels(kit.loudness(s))) / 20)
        over = np.abs(s) > .62
        s = np.where(over, np.sign(s) * (.62 + .33 * np.tanh((np.abs(s) - .62) / .33)), s)
    return s


def file_names(event, takes):
    name = event.split('.', 1)
    return [f'gear/{name[0]}_{name[1]}' + (f'_{i + 1}' if len(takes) > 1 else '') for i in range(len(takes))]


def write(path, samples):
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 's16le', '-ar', str(SR), '-ac', '1', '-i', 'pipe:0', '-c:a', 'libvorbis', '-q:a', '4', '-map_metadata', '-1',
                    '-fflags', '+bitexact', path], input=np.asarray(np.clip(samples, -1, 1) * 32767, dtype='<i2').tobytes(), check=True)


def register():
    """The entries and subtitles of SOUNDS; everything else in the two files stays as it is."""
    events, lang = {}, {}
    for event, (_, far, subtitle, takes) in SOUNDS.items():
        key = f'subtitles.circle_of_inevitability.{event}'
        events[event] = {'subtitle': key, 'sounds': [{'name': f'circle_of_inevitability:{f}', **({'attenuation_distance': far} if far else {})} for f in file_names(event, takes)]}
        lang[key] = subtitle
    for path, new, ascii_, end in (('sounds.json', events, True, ''), ('lang/en_us.json', lang, False, '\n')):
        path = os.path.join(ASSETS, path)
        with open(path, encoding='utf-8') as f:
            data = json.load(f)
        data.update(new)
        with open(path, 'w', encoding='utf-8') as f:
            f.write(json.dumps(data, indent=2, ensure_ascii=ascii_) + end)


def picture(made, path):
    from PIL import Image, ImageDraw
    w, h, across = 250, 150, 6
    sheet = Image.new('RGB', (across * (w + 8), ((len(made) + across - 1) // across) * (h + 60)), (20, 22, 28))
    draw = ImageDraw.Draw(sheet)
    for k, (name, s) in enumerate(made):
        x0, y0 = k % across * (w + 8) + 4, k // across * (h + 60) + 14
        size, hop = 1024, max(1, (len(s)) // w)
        padded = np.concatenate([np.zeros(size // 2), s, np.zeros(size)])
        cut = np.stack([padded[i * hop:i * hop + size] * np.hanning(size) for i in range(w) if i * hop + size <= len(padded)])
        db = 20 * np.log10(np.abs(np.fft.rfft(cut, axis=1)) + 1e-4)
        rows = np.geomspace(2, size // 2 - 1, h).astype(int)[::-1]
        shade = np.clip((db[:, rows].T + 35) / 75, 0, 1)
        rgb = np.stack([shade ** .8, shade ** 1.6, .25 + .5 * shade - .6 * shade ** 3], 2)
        sheet.paste(Image.fromarray((np.clip(rgb, 0, 1) * 255).astype(np.uint8)), (x0, y0))
        env = np.abs(s[:len(s) // w * w]).reshape(w, -1).max(1)
        for i, e in enumerate(env):
            draw.line((x0 + i, y0 + h + 20 - e * 18, x0 + i, y0 + h + 20 + e * 18), fill=(150, 200, 255))
        draw.text((x0, y0 - 12), f'{name}  {len(s) / SR:.2f}s', fill=(255, 255, 255))
    sheet.save(path)


def main():
    args = sys.argv[1:]
    only = args[args.index('--only') + 1].split(',') if '--only' in args else None
    os.makedirs(os.path.join(ASSETS, 'sounds/gear'), exist_ok=True)
    made = []
    for event, (loud, _, _, takes) in SOUNDS.items():
        if only and event not in only:
            continue
        for i, (name, make) in enumerate(zip(file_names(event, takes), takes)):
            kit.seed(zlib.crc32(event.encode()) + i)
            s = np.concatenate([silence(LEAD.get(event, 0)), finish(make(), loud)])
            write(os.path.join(ASSETS, 'sounds', name + '.ogg'), s)
            begins = np.nonzero(np.abs(s) > .02 * np.max(np.abs(s)))[0][0] / SR * 1000
            print(f'{name:30s} {len(s) / SR:5.2f} s  peak {np.max(np.abs(s)):.2f}  loud {kit.decibels(kit.loudness(s)):6.1f} dB (asked {loud})  begins {begins:3.0f} ms')
            made.append((name, s))
    register()
    if '--look' in args:
        picture(made, args[args.index('--look') + 1])


if __name__ == '__main__':
    main()
