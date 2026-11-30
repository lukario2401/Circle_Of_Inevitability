"""The small 2D particle pictures the Pale Emperor (Death pathway) uses (textures/particle/fx/pale_emperor/), white and
grey so ParticleFx's .color(...) can tint them, like the others there.

python3 tools/model_gen/pale_emperor/particles.py src/main/resources/assets/circle_of_inevitability

  ghost_hand          a small open hand reaching up (Grasping Spirits, the spirits that answer)
  frost_star          a six-armed frost crystal (Frost Shadow)
  ice_shard           a thin sliver of ice (Frost Shadow's scythe, the freezing)
  grave_glyph_0, 1, 2 three letters of the Language of the Dead (the chant, Withering Wind, the Death Decree)
  bone                a small bone (Resurrection, the dead climbing out)
  flame_0, flame_1    a tongue of the pale-white flame, two frames (play them as an animation)
  door_mark           the Door's mark, small (the Door to the Underworld, Internal Underworld, Sealing)
  feather             a long feather with a stained tip (the Feathered Serpent, Feather Seal)
  tally               four strokes and a fifth across them (Reincarnation's death imprints)

fx/skull, fx/wisp, fx/chain_link, fx/scale, fx/flake, fx/ash, fx/glow, fx/smoke, fx/droplet, fx/bubble, fx/rock,
fx/sparkle, fx/sleep_z, fx/rift_crack and fx/padlock, already there, are used too.
"""
import os
import sys

from PIL import Image

W = (255, 255, 255, 255)
L = (225, 225, 225, 255)
G = (180, 180, 180, 255)
D = (130, 130, 130, 255)
H = (255, 255, 255, 120)
COLORS = {'W': W, 'L': L, 'G': G, 'D': D, 'H': H}

ART = {
    'ghost_hand': [
        "..W.W...",
        "..W.W.W.",
        "W.W.W.W.",
        "WLWLWLW.",
        "WLLLLLW.",
        ".WLLLW..",
        "..WLW...",
        "..HLH...",
    ],
    'frost_star': [
        "...W....",
        ".W.W.W..",
        "..WLW...",
        "WWLWLWW.",
        "..WLW...",
        ".W.W.W..",
        "...W....",
        "........",
    ],
    'ice_shard': [
        "......W.",
        ".....WL.",
        "....WL..",
        "...WL...",
        "..WL....",
        ".WL.....",
        ".H......",
        "........",
    ],
    'grave_glyph_0': [
        "...W....",
        ".WWWWW..",
        "...W....",
        "..WLW...",
        ".W.W.W..",
        "...W....",
        "..W.W...",
        "........",
    ],
    'grave_glyph_1': [
        "..WWW...",
        ".W...W..",
        ".W.W.W..",
        "...W....",
        ".WWWWW..",
        "...W....",
        "...W....",
        "........",
    ],
    'grave_glyph_2': [
        ".W...W..",
        ".W...W..",
        ".WWWWW..",
        "...W....",
        "..W.W...",
        ".W...W..",
        "W.....W.",
        "........",
    ],
    'bone': [
        "........",
        ".WW.....",
        "WLWW....",
        ".WLLW...",
        "...WLLW.",
        "....WWLW",
        ".....WW.",
        "........",
    ],
    'flame_0': [
        "...W....",
        "...W....",
        "..WLW...",
        "..WLW.W.",
        ".WLWLWW.",
        ".WLWWLW.",
        "..WWWW..",
        "........",
    ],
    'flame_1': [
        "....W...",
        "...WW...",
        ".W.WL...",
        ".WWLW...",
        ".WLWLW..",
        ".WLWWLW.",
        "..WWWW..",
        "........",
    ],
    'door_mark': [
        "..WWWW..",
        ".W.WW.W.",
        "W.WLLW.W",
        "W.L..L.W",
        "W.L..L.W",
        "W.WWWW.W",
        ".W....W.",
        "..WWWW..",
    ],
    'feather': [
        "......WL",
        ".....WLW",
        "....WLW.",
        "...WLW..",
        "..WLW...",
        ".GDG....",
        ".DG.....",
        "D.......",
    ],
    'tally': [
        "........",
        ".W.W.W.W",
        ".W.W.WWW",
        ".W.WWW.W",
        ".WWW.W.W",
        "WWW.W.W.",
        ".W.W.W.W",
        "........",
    ],
}


def main(assets):
    folder = os.path.join(assets, 'textures/particle/fx/pale_emperor')
    os.makedirs(folder, exist_ok=True)
    out = []
    for name, rows in ART.items():
        img = Image.new('RGBA', (len(rows[0]), len(rows)), (0, 0, 0, 0))
        for y, row in enumerate(rows):
            for x, ch in enumerate(row):
                if ch in COLORS:
                    img.putpixel((x, y), COLORS[ch])
        img.save(os.path.join(folder, name + '.png'))
        out.append(name)
    return ['textures/particle/fx/pale_emperor/' + n + '.png' for n in out]


if __name__ == '__main__':
    for p in main(sys.argv[1]):
        print(p)
