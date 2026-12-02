"""Synthesizes the Conqueror (Red Priest pathway) sounds and writes sounds.json.

python3 tools/model_gen/conqueror/sounds.py src/main/resources/assets/circle_of_inevitability [--wav dir]

Every sound is built from scratch (sine partials, filtered noise, a synthetic room), so nothing here is copied from
anywhere. The building blocks come from the other pathways' sound files (loaded through ../pale_emperor/sounds.py:
tone, bell, thump, boom, whoosh, crackle, rumble, hiss, flame_roar, serpent_hiss, brass, timpani, arc...); this file
adds the Conqueror's own: a war drum, a fire whose pitch rises as it is pressed, a steel ring, a blade of fire, a
falling meteor, a war horn and a wave. Needs numpy, scipy and ffmpeg (with libvorbis).

The .ogg files go to sounds/conqueror/, mono 44.1 kHz, and each one gets an event "conqueror.<name>" in sounds.json
and a subtitle in lang/en_us.json. The same names are in sounds/ModSounds.java (the CONQUEROR map,
ModSounds.conqueror("name")): a new sound here needs its name added there too.

To change one: edit its function, run this again, press F3+T in game.
"""
import importlib.util
import json
import os
import sys

import numpy as np

_here = os.path.dirname(os.path.abspath(__file__))


def _load(name, path):
    spec = importlib.util.spec_from_file_location(name, path)
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


pe = _load('pale_emperor_sounds', os.path.join(_here, '..', 'pale_emperor', 'sounds.py'))
kit, sky, work, scholar = pe.kit, pe.sky, pe.work, pe.scholar

SR = kit.SR
RNG = np.random.default_rng(2602)
silence, noise, place, env_adsr, decay, fade = kit.silence, kit.noise, kit.place, kit.env_adsr, kit.decay, kit.fade
lowpass, highpass, bandpass, sweep, tone, glide = kit.lowpass, kit.highpass, kit.bandpass, kit.sweep, kit.tone, kit.glide
bell, choir, room, thump, finish, t_axis = kit.bell, kit.choir, kit.room, kit.thump, kit.finish, kit.t_axis
bubbles, glass_shards, sparkle, clank = kit.bubbles, kit.glass_shards, kit.sparkle, kit.clank
whoosh, crackle, chime, rustle = scholar.whoosh, scholar.crackle, scholar.chime, scholar.rustle
boom, hiss, brass, timpani = work.boom, work.hiss, work.brass, work.timpani
rumble, arc, falling = sky.rumble, sky.arc, sky.falling
flame_roar, serpent_hiss, swell, n_of = pe.flame_roar, pe.serpent_hiss, pe.swell, pe.n_of


def rnd(lo, hi):
    return float(RNG.uniform(lo, hi))


# =====================================================================================================
# The Conqueror's own building blocks
# =====================================================================================================

def war_drum(freq=58, level=1.0):
    """A great war drum: a deep skin thump with a slap on top."""
    out = thump(freq, 0.7, 0.35, 0.2) * 1.3
    place(out, bandpass(noise(0.08), 300, 1800) * decay(n_of(0.08), 0.02) * 0.6, 0)
    return out * level


def ignite(seconds=0.5, level=1.0):
    """Flame catching: a soft whump of air, then crackle."""
    out = silence(seconds)
    place(out, lowpass(noise(seconds), 500) * decay(n_of(seconds), 0.12) * 1.4, 0)
    place(out, crackle(seconds, 14, 1500, 7000) * 0.5, 0.03)
    return out * level


def rising_fire(seconds, level=1.0):
    """Fire pressed tighter and tighter: a roar whose pitch and brightness climb."""
    n = n_of(seconds)
    p = np.linspace(0, 1, n)
    roar = sweep(noise(seconds), lambda q: 300 + 2200 * q ** 1.6, 0.5)
    whine = glide(180, 900, seconds, 1.5) * 0.25 * p
    return (roar + whine) * (0.3 + 0.7 * p) * level


def steel_ring(freq=1400, seconds=1.2, level=1.0):
    """Struck steel: a bright metallic ring with a hard click."""
    out = bell(freq, seconds, 1.2, (1.0, 2.76, 5.4, 8.9), 0.5) * 0.6
    place(out, highpass(noise(0.015), 3000) * decay(n_of(0.015), 0.003) * 1.2, 0)
    return out * level


def blade_of_fire(seconds=0.5, level=1.0):
    """A burning blade through the air: a whoosh with flame in it."""
    return (whoosh(seconds, 400, 3200, 0.4, 0.6) * 1.2 + flame_roar(seconds, 0.5)) * level


def war_horn(freq=110, seconds=1.8, level=1.0):
    """A war horn: brass in fifths swelling up."""
    out = brass([freq, freq * 1.5, freq * 2], seconds, 0.25, 0.6) * 0.8
    return out * level


def wave_crash(seconds, level=1.0):
    """A great wave: rising surf that breaks into a crash and hiss."""
    n = n_of(seconds)
    surf = lowpass(noise(seconds), 900) * np.linspace(0.2, 1, n) ** 1.5 * 1.5
    out = surf + highpass(noise(seconds), 2500) * swell(seconds, 2) * 0.5
    place(out, boom(1.0, 50, 0.6), seconds * 0.6)
    return out * level


def thunder(seconds=2.2, level=1.0):
    """A thunderclap: a crack, then a long rolling rumble."""
    out = silence(seconds)
    place(out, arc(0.25) * 1.2, 0)
    place(out, highpass(noise(0.05), 1500) * decay(n_of(0.05), 0.01) * 1.5, 0)
    place(out, rumble(seconds - 0.1, 1.2, 160), 0.08)
    return out * level


# =====================================================================================================
# Hunt (Hunter 9)
# =====================================================================================================

def s_poison_coat():
    out = silence(0.9)
    place(out, bubbles(0.6, 10, 200, 900, 0.05) * 0.7, 0)
    place(out, rustle(0.5, 6) * 0.5, 0.25)
    place(out, hiss(0.4, 3000, 8000, 0.05, 0.25) * 0.3, 0.4)
    return room(out, 0.6, 0.15)


def s_poison_hit():
    out = silence(0.5)
    place(out, bubbles(0.3, 6, 300, 1200, 0.03) * 0.6, 0)
    place(out, hiss(0.35, 2500, 7000, 0.01, 0.25) * 0.5, 0)
    return out


def s_dressing():
    out = silence(1.3)
    place(out, rustle(0.9, 12) * 0.8, 0)
    place(out, chime(880, 0.9, 0.4) * 0.25, 0.6)
    place(out, chime(1320, 0.8, 0.4) * 0.18, 0.75)
    return room(out, 0.8, 0.2)


# =====================================================================================================
# Pyromancy (Pyromaniac 7)
# =====================================================================================================

def s_compress_start():
    out = silence(1.0)
    place(out, ignite(0.5) * 0.8, 0)
    place(out, rising_fire(0.9, 0.5), 0.1)
    return out


def s_compress_full():
    out = silence(1.4)
    place(out, bell(1046, 1.3, 1.4, (1.0, 2.0, 3.0, 4.2), 0.9) * 0.4, 0)
    place(out, hiss(1.0, 4000, 10000, 0.02, 0.6) * 0.4, 0)
    return room(out, 1.0, 0.25)


def s_compress_throw():
    out = silence(1.0)
    place(out, blade_of_fire(0.6) * 1.1, 0)
    place(out, thump(90, 0.3, 0.5, 0.1) * 0.6, 0)
    return out


def s_heavy_blast():
    out = silence(2.4)
    place(out, boom(2.2, 38, 1.3), 0)
    place(out, flame_roar(1.6, 0.6), 0.05)
    place(out, crackle(2.0, 40, 800, 6000) * 0.5, 0.2)
    return room(out, 1.4, 0.3, 2500)


def s_infuse_hit():
    out = silence(0.5)
    place(out, ignite(0.4, 0.7), 0)
    place(out, thump(140, 0.15, 0.4, 0.05) * 0.5, 0)
    return out


def s_infuse_detonate():
    out = silence(1.6)
    for i in range(4):
        place(out, boom(0.9, 46 + i * 6, 0.5), i * 0.07)
    place(out, flame_roar(1.2, 0.5), 0)
    return room(out, 1.0, 0.25)


def s_serpent_slither():
    out = silence(1.6)
    place(out, serpent_hiss(1.2, 0.7), 0)
    place(out, flame_roar(1.4, 0.6), 0.1)
    return out


def s_wall_rise():
    out = silence(2.0)
    place(out, flame_roar(1.8, 1.0), 0)
    place(out, whoosh(0.8, 200, 1800, 0.3, 0.7) * 0.8, 0)
    place(out, crackle(1.8, 30, 1000, 6000) * 0.5, 0.2)
    return room(out, 1.0, 0.2)


def s_spear_throw():
    out = silence(0.8)
    place(out, whoosh(0.6, 600, 5000, 0.35, 0.5) * 1.2, 0)
    place(out, hiss(0.5, 4000, 11000, 0.01, 0.35) * 0.5, 0)
    return out


def s_spear_nail():
    out = silence(1.2)
    place(out, steel_ring(900, 0.8, 0.6), 0)
    place(out, thump(70, 0.4, 0.4, 0.15) * 1.0, 0)
    place(out, flame_roar(0.9, 0.5), 0.05)
    return out


def s_inner_burn():
    out = silence(0.4)
    place(out, thump(110, 0.2, 0.5, 0.06) * 0.6, 0)
    place(out, crackle(0.35, 8, 1500, 7000) * 0.6, 0)
    return out


def s_giant_launch():
    out = silence(1.8)
    place(out, flame_roar(1.6, 1.2), 0)
    place(out, thump(45, 0.9, 0.3, 0.3) * 1.0, 0)
    place(out, whoosh(1.2, 150, 1200, 0.5, 0.8) * 0.7, 0.2)
    return room(out, 1.0, 0.2)


def s_enchant():
    out = silence(1.0)
    place(out, ignite(0.5, 0.9), 0)
    place(out, steel_ring(1700, 0.8, 0.35), 0.05)
    return room(out, 0.6, 0.15)


def s_bomb_stick():
    out = silence(0.4)
    place(out, thump(200, 0.12, 0.3, 0.03) * 0.6, 0)
    place(out, bubbles(0.25, 4, 300, 700, 0.03) * 0.6, 0.02)
    return out


def s_bomb_tick():
    out = tone(1900, 0.08) * decay(n_of(0.08), 0.02) * 0.5
    out += tone(3800, 0.08) * decay(n_of(0.08), 0.01) * 0.2
    return out


# =====================================================================================================
# Conspiracy (Conspirer 6, Reaper 5)
# =====================================================================================================

def s_parry_guard():
    out = silence(0.7)
    place(out, steel_ring(1200, 0.6, 0.4), 0)
    place(out, ignite(0.5, 0.6), 0.02)
    return out


def s_parry():
    out = silence(1.0)
    place(out, steel_ring(1600, 0.9, 1.0), 0)
    place(out, steel_ring(2300, 0.6, 0.4), 0.01)
    place(out, flame_roar(0.5, 0.6), 0.02)
    return room(out, 0.7, 0.2)


def s_investigate():
    out = silence(1.2)
    place(out, rustle(0.5, 5) * 0.4, 0)
    place(out, chime(660, 1.0, 0.6) * 0.3, 0.1)
    place(out, chime(990, 0.9, 0.6) * 0.25, 0.25)
    place(out, war_drum(70, 0.5), 0.3)
    return room(out, 0.9, 0.25)


def s_weak_point():
    out = silence(0.8)
    place(out, chime(1480, 0.7, 1.0) * 0.4, 0)
    place(out, highpass(noise(0.03), 3000) * decay(n_of(0.03), 0.008) * 0.6, 0)
    return out


def s_split():
    out = silence(1.2)
    place(out, boom(0.8, 60, 0.6), 0)
    for i in range(8):
        place(out, whoosh(0.35, 800, 4000, 0.3, 0.5) * 0.35, 0.03 + i * 0.04)
    return room(out, 0.8, 0.2)


# =====================================================================================================
# Iron and Blood (Iron-blooded Knight 4)
# =====================================================================================================

def s_bombard_call():
    out = silence(2.0)
    place(out, war_horn(98, 1.6, 0.7), 0)
    place(out, war_drum(55, 0.8), 0.05)
    return room(out, 1.5, 0.3)


def s_bombard_fall():
    out = silence(2.0)
    place(out, falling(1.6, 2600, 180, 0.7), 0)
    place(out, flame_roar(1.8, 0.6), 0.1)
    return out


def s_sword_plunge():
    out = silence(2.4)
    place(out, whoosh(0.5, 300, 3000, 0.8, 0.6) * 0.8, 0)
    place(out, steel_ring(520, 2.0, 1.0), 0.45)
    place(out, thump(40, 1.0, 0.35, 0.3) * 1.4, 0.45)
    place(out, rumble(1.6, 0.8), 0.5)
    return room(out, 1.6, 0.3)


def s_pale_ring():
    out = silence(1.0)
    place(out, whoosh(0.8, 200, 2000, 0.3, 0.8) * 0.8, 0)
    place(out, hiss(0.7, 3000, 9000, 0.02, 0.4) * 0.3, 0)
    return out


# =====================================================================================================
# War (War Bishop 3)
# =====================================================================================================

def s_sacrifice():
    out = silence(3.2)
    for i, at in enumerate((0.0, 0.45, 0.9)):
        place(out, war_drum(50 - i * 4, 1.0), at)
    place(out, choir([98, 147, 196], 2.4, 'oh', 4, 0.5, 1.0) * 0.5, 0.6)
    place(out, flame_roar(1.6, 0.5), 1.2)
    return room(out, 2.0, 0.35, 2500)


# =====================================================================================================
# Weather (Weather Warlock 2)
# =====================================================================================================

def s_lightning_tree():
    out = silence(3.0)
    place(out, thunder(2.8, 1.2), 0)
    for i in range(6):
        place(out, arc(0.2) * 0.5, 0.08 + i * 0.07)
    return room(out, 1.8, 0.3)


def s_meteor_call():
    out = silence(2.4)
    place(out, rumble(2.2, 1.0, 180), 0)
    place(out, flame_roar(2.0, 0.6), 0.2)
    return room(out, 1.6, 0.3)


def s_meteor_fall():
    out = silence(1.4)
    place(out, falling(1.2, 3200, 250, 0.6), 0)
    place(out, flame_roar(1.3, 0.4), 0)
    return out


def s_meteor_impact():
    out = silence(1.8)
    place(out, boom(1.6, 44, 1.0), 0)
    place(out, crackle(1.2, 20, 600, 4000) * 0.4, 0.05)
    return room(out, 1.0, 0.25, 2500)


def s_hurricane():
    out = silence(3.2)
    place(out, whoosh(2.6, 150, 1500, 0.4, 0.9) * 1.4, 0)
    place(out, wave_crash(2.4, 1.0), 0.5)
    return room(out, 1.4, 0.25)


# =====================================================================================================
# Conquest (Conqueror 1, Red Priest 0)
# =====================================================================================================

def s_puppets_rise():
    out = silence(2.6)
    place(out, war_horn(82, 1.8, 0.7), 0)
    for i in range(5):
        place(out, war_drum(60, 0.7), 0.4 + i * 0.3)
        place(out, clank(rnd(300, 600)) * 0.3, 0.45 + i * 0.3)
    return room(out, 1.6, 0.3)


def s_destruction_throw():
    out = silence(1.2)
    place(out, whoosh(0.9, 300, 4500, 0.3, 0.5) * 1.4, 0)
    place(out, flame_roar(1.0, 0.8), 0)
    place(out, thump(55, 0.5, 0.35, 0.2) * 0.8, 0)
    return out


def s_destruction_blast():
    out = silence(3.0)
    place(out, boom(2.8, 32, 1.5), 0)
    place(out, steel_ring(300, 1.8, 0.4), 0)
    place(out, flame_roar(2.2, 0.8), 0.1)
    return room(out, 1.8, 0.35, 2200)


def s_vortex():
    out = silence(2.0)
    n = n_of(2.0)
    spin = sweep(noise(2.0), lambda p: 300 + 1500 * p, 0.5) * (1 + 0.5 * np.sin(2 * np.pi * (2 + 8 * np.linspace(0, 1, n)) * t_axis(2.0)))
    place(out, spin * np.linspace(0.3, 1, n) * 0.9, 0)
    place(out, flame_roar(2.0, 0.5), 0)
    return room(out, 1.2, 0.25)


def s_heaven_sword():
    out = silence(3.4)
    place(out, falling(0.5, 4000, 400, 0.6), 0)
    place(out, steel_ring(260, 3.0, 1.2), 0.4)
    place(out, boom(2.8, 30, 1.6), 0.4)
    place(out, choir([65, 98, 131], 2.0, 'ah', 4, 0.05, 1.2) * 0.35, 0.45)
    return room(out, 2.2, 0.4, 2200)


def s_self_sacrifice():
    out = silence(2.8)
    place(out, pe.heart_stop(1.4) * 0.8, 0)
    place(out, flame_roar(2.0, 1.0), 0.6)
    place(out, choir([110, 165, 220], 1.8, 'ah', 4, 0.2, 1.0) * 0.4, 0.7)
    return room(out, 1.6, 0.3)


def s_burned_out():
    out = silence(1.6)
    place(out, glide(220, 70, 1.4, 0.8) * decay(n_of(1.4), 0.6) * 0.4, 0)
    place(out, hiss(1.2, 1500, 5000, 0.05, 0.8) * 0.3, 0)
    return room(out, 1.0, 0.2)


def s_conquer_sealed():
    out = silence(3.0)
    place(out, pe.chains(1.2, 10, 0.8), 0)
    place(out, war_horn(73, 2.0, 0.8), 0.4)
    place(out, bell(146, 2.4, 0.6, (0.5, 1.0, 1.2, 1.5, 2.0), 2.0) * 0.5, 0.5)
    return room(out, 2.0, 0.35)


SOUNDS = {name[2:]: [fn] for name, fn in list(globals().items()) if name.startswith('s_') and callable(fn)}

SUBTITLES = {
    'poison_coat': 'Poison is smeared on a blade', 'poison_hit': 'A poisoned edge bites',
    'dressing': 'Wounds are dressed', 'compress_start': 'Flame is compressed', 'compress_full': 'The flame burns white',
    'compress_throw': 'A compressed fireball is thrown', 'heavy_blast': 'A great fireball explodes',
    'infuse_hit': 'A flame is left inside', 'infuse_detonate': 'Infused flames go off',
    'serpent_slither': 'Fire serpents slither', 'wall_rise': 'A wall of fire rises', 'spear_throw': 'A blazing spear flies',
    'spear_nail': 'A blazing spear nails its target', 'inner_burn': 'Flames burst inside',
    'giant_launch': 'A giant fireball is launched', 'enchant': 'A weapon catches fire', 'bomb_stick': 'A flame bomb sticks',
    'bomb_tick': 'A flame bomb ticks', 'parry_guard': 'A guard of fire rises', 'parry': 'A blow is parried',
    'investigate': 'A weakness is studied', 'weak_point': 'A weak point is found', 'split': 'A fireball splits',
    'bombard_call': 'A bombardment is called', 'bombard_fall': 'Fire falls from the sky',
    'sword_plunge': 'A sword of flame is driven into the ground', 'pale_ring': 'A ring of pale fire rolls out',
    'sacrifice': 'A sacrifice is offered to war', 'lightning_tree': 'A tree of lightning strikes',
    'meteor_call': 'The sky begins to burn', 'meteor_fall': 'A meteor falls', 'meteor_impact': 'A meteor lands',
    'hurricane': 'A hurricane wave rolls', 'puppets_rise': 'Objects rise as soldiers',
    'destruction_throw': 'A Spear of Destruction is hurled', 'destruction_blast': 'A Spear of Destruction lands',
    'vortex': 'Flames gather into a vortex', 'heaven_sword': 'A heaven-piercing sword falls',
    'self_sacrifice': 'A Conqueror sacrifices themself', 'burned_out': 'A sacrifice burns out',
    'conquer_sealed': 'Sealed artifacts are conquered',
}


def main(assets, wav_dir=None):
    folder = os.path.join(assets, 'sounds/conqueror')
    os.makedirs(folder, exist_ok=True)
    sounds_json = os.path.join(assets, 'sounds.json')
    with open(sounds_json) as f:
        events = json.load(f)
    missing = set(SOUNDS) - set(SUBTITLES)
    if missing:
        raise ValueError(f'no subtitle for: {sorted(missing)}')
    written = []
    for name, makers in SOUNDS.items():
        files = []
        for i, make in enumerate(makers):
            file = name if len(makers) == 1 else f'{name}_{i + 1}'
            samples = finish(make())
            kit.encode(samples, os.path.join(folder, file + '.ogg'))
            if wav_dir:
                os.makedirs(wav_dir, exist_ok=True)
                kit.write_wav(samples, os.path.join(wav_dir, file + '.wav'))
            files.append({'name': f'circle_of_inevitability:conqueror/{file}'})
            written.append(f'sounds/conqueror/{file}.ogg  {len(samples) / SR:.2f} s')
        events['conqueror.' + name] = {'subtitle': f'subtitles.circle_of_inevitability.conqueror.{name}', 'sounds': files}
    with open(sounds_json, 'w') as f:
        json.dump(events, f, indent=2)
    lang_path = os.path.join(assets, 'lang/en_us.json')
    with open(lang_path, encoding='utf-8') as f:
        lang = json.load(f)
    for name, text in SUBTITLES.items():
        lang[f'subtitles.circle_of_inevitability.conqueror.{name}'] = text
    with open(lang_path, 'w', encoding='utf-8') as f:
        f.write(json.dumps(lang, indent=2, ensure_ascii=False) + '\n')
    return written


if __name__ == '__main__':
    args = sys.argv[1:]
    wav = None
    if '--wav' in args:
        wav = args[args.index('--wav') + 1]
        args = args[:args.index('--wav')]
    for line in main(args[0], wav):
        print(line)
