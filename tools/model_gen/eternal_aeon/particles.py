"""The small 2D particle pictures the Angel Of Redemption (Circle of Inevitability) pathway uses, in
textures/particle/fx/eternal_aeon/ (the asset folders keep the pathway's old name). They are white and grey so
ParticleFx's .color(...) can tint them; AngelOfRedemptionFx turns each into a ready particle (THORN, PETAL, BEAD...).

python3 tools/model_gen/eternal_aeon/particles.py src/main/resources/assets/circle_of_inevitability [--preview sheet.png]

  thorn               a black-thorn barb (thorn bursts: Enigmatic Dance, the End, Destined Fate, Sins Come Due)
  thorn_sigil         16x16, the pathway's mark: a ring of thorns with a long thorn through it (dances, sigils, Circles)
  petal_0, petal_1    a tulip petal, two frames, tumbling (Fate Ritual, Prophecy Spell, Destined Fate, Redemption)
  tulip               a small tulip head (rituals that need a tulip, Destined Fate)
  bead                a prayer bead (Beginning, Process, End; Present State; Alms Monk rites)
  loop                16x16, a circular arrow (loops of a Circle, Return to the Past, Inevitability, The Great Cycle)
  fate_thread         16x16, a thin wavy thread (the River of Fate: Observation, Appropriation, Fixed Fate)
  fate_drop           a drop of the River of Fate (Through the River, Fate Exchange, the river's flow)
  shard               a crystal shard (Fate Fragments taken, given, broken)
  script_0, 1, 2      three letters of the contract script (the Contract Book, signing, Contract calls)
  seal                a wax seal with a thorn pressed in it (a Contract signed)
  scrap               a torn scrap of paper (a Contract annulled, a burden)
  spirit_0, spirit_1  16x16, a spirit wisp with a curling tail, two frames (Summoning Dance, Spirit Wall, Exorcism)
  clover              a four-leaf clover (good luck: Read Luck, Fortune fragments)
  crack               a jagged crack (misfortune, compression, a snap, a false cause, a broken body)
  memory              a small photograph (Memory Dance, past selves, Reenactment)
  clock               a small clock face (Present State, Return to the Past)
  bell                a tiny bell (ankle bells of the dances, tolls, Redemption)
  ripple              16x16, a thin ring of light that grows while it fades (rites, the river, Erupt)
  mark                a thorny X (It Is Inevitable: an end named)

fx/glow, fx/sparkle, fx/star4, fx/smoke, fx/ash, fx/ray, fx/chain_link and fx/text_line, already there, are used too.

To add one: draw it in ART (8x8 or 16x16 rows: W white, L light, G grey, D dark, H half see-through white, h faint)
or as a function in DRAWN, run this again, and give it a ParticleFx constant in AngelOfRedemptionFx.
"""
import math
import os
import sys

from PIL import Image, ImageDraw

W = (255, 255, 255, 255)
L = (225, 225, 225, 255)
G = (180, 180, 180, 255)
D = (130, 130, 130, 255)
H = (255, 255, 255, 150)
h = (255, 255, 255, 70)
COLORS = {'W': W, 'L': L, 'G': G, 'D': D, 'H': H, 'h': h}

FOLDER = 'textures/particle/fx/eternal_aeon'

ART = {
    'petal_0': [
        "....WH..",
        "...WLW..",
        "..WLLW..",
        "..WLLW..",
        ".WLLW...",
        ".WLW....",
        "..W.....",
        "........",
    ],
    'petal_1': [
        "........",
        ".....WH.",
        "....WL..",
        "...WL...",
        "..WL....",
        "..W.....",
        "..h.....",
        "........",
    ],
    'tulip': [
        "W..W..W.",
        "WW.W.WW.",
        "WLWLWLW.",
        "WLLLLLW.",
        ".WLLLW..",
        "..WWW...",
        "...G....",
        "...G....",
    ],
    'bead': [
        "..GLLG..",
        ".GWWLLG.",
        "GLWWLLGD",
        "GLLLLLGD",
        "GLLLLGGD",
        "DGLLGGDD",
        ".DGGGDD.",
        "..DDDD..",
    ],
    'fate_drop': [
        "...W....",
        "...W....",
        "..WHW...",
        ".WHHHW..",
        ".WWHHW..",
        ".WWHHW..",
        "..WWW...",
        "........",
    ],
    'shard': [
        ".....W..",
        "....WWG.",
        "...WWLG.",
        "..WWLLG.",
        ".WWLLG..",
        ".WLLG...",
        "..LG....",
        "..G.....",
    ],
    'script_0': [
        "........",
        ".W...W..",
        ".WW.WW..",
        ".W.W.W..",
        ".W...W..",
        ".W...WW.",
        "W.......",
        "........",
    ],
    'script_1': [
        "........",
        "..WWWW..",
        ".W....W.",
        "....WW..",
        "...W....",
        "..WWWWW.",
        ".....W..",
        "........",
    ],
    'script_2': [
        "........",
        ".W..W...",
        ".W.W.W..",
        ".WW...W.",
        ".W.W....",
        ".W..WW..",
        "W.......",
        "........",
    ],
    'seal': [
        "..WWW...",
        ".WLLLWW.",
        "WLLDLLLW",
        "WLLLDLLW",
        "WLDDDDLW",
        "WLLLDLLW",
        ".WLLLLW.",
        "..WW.WW.",
    ],
    'scrap': [
        "WWWWWW..",
        "WLLLLWW.",
        "WLGGLLW.",
        "WLLLLLW.",
        "WLGGGLW.",
        "WLLLLW..",
        "WWLWW...",
        ".W.W....",
    ],
    'clover': [
        ".WW.WW..",
        "WLLWLLW.",
        "WLLWLLW.",
        ".WWGWW..",
        "WLLWLLW.",
        "WLLWLLW.",
        ".WW.WW..",
        "...G....",
    ],
    'crack': [
        "...W....",
        "...W..W.",
        "W..WW.W.",
        ".W..WW..",
        "..WWW...",
        "..W.WW..",
        ".W...WW.",
        "W.....W.",
    ],
    'memory': [
        "WWWWW...",
        "WGGGWW..",
        "WGGGLLW.",
        "WGGGGGW.",
        "WGDDGGW.",
        "WGDDGGW.",
        "WWWWWWW.",
        "........",
    ],
    'clock': [
        "..WWWW..",
        ".WhhhhW.",
        "WhhhLhhW",
        "WhhhLhhW",
        "WhhhLLLW",
        "WhhhhhhW",
        ".WhhhhW.",
        "..WWWW..",
    ],
    'bell': [
        "...WW...",
        "..WLLW..",
        "..WLLW..",
        ".WLLLLW.",
        ".WLLLLW.",
        "WLLLLLLW",
        "WWWWWWWW",
        "...WW...",
    ],
    'mark': [
        "WW....WW",
        "WWW..WWW",
        ".WWWWWW.",
        "H.WWWW.H",
        "H.WWWW.H",
        ".WWWWWW.",
        "WWW..WWW",
        "WW....WW",
    ],
}


# =====================================================================================================
# 16x16 ones, drawn big and shrunk (crisp where the line is solid, half see-through at the edges)
# =====================================================================================================

S = 16                      # drawn 16 times bigger than the texture


def _shrink(img, size):
    """A big white-on-black drawing ('L' mode) to a white RGBA texture of 'size', alpha in three steps."""
    small = img.resize((size, size), Image.BOX)
    out = Image.new('RGBA', (size, size), (0, 0, 0, 0))
    for y in range(size):
        for x in range(size):
            a = small.getpixel((x, y)) / 255.0
            if a > 0.5:
                out.putpixel((x, y), W)
            elif a > 0.22:
                out.putpixel((x, y), H)
            elif a > 0.08:
                out.putpixel((x, y), h)
    return out


def _canvas(size=16):
    """A big black canvas to draw white on, for a texture 'size' pixels wide."""
    img = Image.new('L', (size * S, size * S), 0)
    return img, ImageDraw.Draw(img)


def _thorn():
    """A rose thorn: a wide base on its stem, curving up to a hooked point."""
    img, d = _canvas(8)
    pts = []
    for i in range(21):                                                    # the outer (convex) edge, base to tip
        t = i / 20
        pts.append(((0.6 + 6.6 * t ** 0.8) * S, (7.4 - 6.8 * math.sin(t * math.pi / 2)) * S))
    for i in range(21):                                                    # the inner (concave) edge, tip to base
        t = 1 - i / 20
        pts.append(((4.6 + 2.6 * t ** 1.6) * S, (7.4 - 6.8 * t ** 1.3) * S))
    d.polygon(pts, fill=255)
    return _shrink(img, 8)


def _thorn_sigil():
    img, d = _canvas()
    c, r = 8 * S, 4.4 * S
    d.ellipse([c - r, c - r, c + r, c + r], outline=255, width=int(1.4 * S))
    for k in range(8):                                                     # thorns out of the ring
        a = math.tau * k / 8 + math.pi / 8
        base = (c + math.cos(a + 0.12) * r, c + math.sin(a + 0.12) * r)
        tip = (c + math.cos(a + 0.42) * (r + 3.0 * S), c + math.sin(a + 0.42) * (r + 3.0 * S))
        side = (c + math.cos(a - 0.38) * r, c + math.sin(a - 0.38) * r)
        d.polygon([base, tip, side], fill=255)
    d.line([(c, 0.6 * S), (c, 15.4 * S)], fill=255, width=int(1.2 * S))   # the long thorn down through it
    d.polygon([(c - 1.1 * S, 12.6 * S), (c + 1.1 * S, 12.6 * S), (c, 15.6 * S)], fill=255)
    return _shrink(img, 16)


def _loop():
    img, d = _canvas()
    c, r = 8 * S, 5.4 * S
    d.arc([c - r, c - r, c + r, c + r], -50, 255, fill=255, width=int(1.7 * S))
    a = math.radians(-50)
    hx, hy = c + math.cos(a) * r, c + math.sin(a) * r
    d.polygon([(hx - 3.2 * S, hy - 0.2 * S), (hx + 1.6 * S, hy - 2.6 * S), (hx + 1.2 * S, hy + 2.8 * S)], fill=255)
    return _shrink(img, 16)


def _fate_thread():
    img, d = _canvas()
    points = []
    for i in range(0, 101):
        t = i / 100
        x, y = (1 + 14 * t) * S, (15 - 14 * t) * S                       # corner to corner
        wave = math.sin(t * math.tau * 1.5) * 1.6 * S                       # the thread waves across its way
        points.append((x + wave * 0.707, y + wave * 0.707))
    d.line(points, fill=110, width=int(2.6 * S))                           # a faint glow round it
    d.line(points, fill=255, width=int(1.0 * S))
    return _shrink(img, 16)


def _spirit(frame):
    img, d = _canvas()
    hx, hy, hr = 9.5 * S, 4.5 * S, 2.6 * S
    d.ellipse([hx - hr - S, hy - hr - S, hx + hr + S, hy + hr + S], fill=90)  # its glow
    d.ellipse([hx - hr, hy - hr, hx + hr, hy + hr], fill=255)
    swing = 1 if frame == 0 else -1
    points = []
    for i in range(0, 41):                                                 # the tail curls down and away
        t = i / 40
        x = hx - 2.2 * S * t - math.sin(t * math.pi * 1.6) * 2.6 * S * swing
        y = hy + hr * 0.6 + 9.5 * S * t
        points.append((x, y))
    for i in range(len(points) - 1):
        width = int((2.4 - 1.9 * i / len(points)) * S)
        d.line([points[i], points[i + 1]], fill=255 if i < 26 else 170, width=max(S // 2, width))
    return _shrink(img, 16)


def _ripple():
    img, d = _canvas()
    c = 8 * S
    for r, w, v in ((6.8, 1.1, 255), (5.2, 0.8, 110)):
        d.ellipse([c - r * S, c - r * S, c + r * S, c + r * S], outline=v, width=int(w * S))
    return _shrink(img, 16)


DRAWN = {
    'thorn': _thorn,
    'thorn_sigil': _thorn_sigil,
    'loop': _loop,
    'fate_thread': _fate_thread,
    'spirit_0': lambda: _spirit(0),
    'spirit_1': lambda: _spirit(1),
    'ripple': _ripple,
}

# The colors AngelOfRedemptionFx tints them with, for the preview sheet only
TINT = {
    'thorn': 0xFF1A161F, 'thorn_sigil': 0xFFC2324B, 'petal_0': 0xFFC2324B, 'petal_1': 0xFFC2324B,
    'tulip': 0xFFC2324B, 'bead': 0xFFDCE2F4, 'loop': 0xFFDCE2F4, 'fate_thread': 0xFF9FB4E0, 'fate_drop': 0xFF9FB4E0,
    'shard': 0xFFFFFFFF, 'script_0': 0xFFA8916B, 'script_1': 0xFFA8916B, 'script_2': 0xFFA8916B, 'seal': 0xFFC2324B,
    'scrap': 0xFFEDE6D6, 'spirit_0': 0xC8DCE2F4, 'spirit_1': 0xC8DCE2F4, 'clover': 0xFF6FCF6A, 'crack': 0xFFA84A44,
    'memory': 0xFFC4A87E, 'clock': 0xFFDCE2F4, 'bell': 0xFFFFF0C0, 'ripple': 0xFFDCE2F4, 'mark': 0xFFC2324B,
}


def _from_rows(rows):
    img = Image.new('RGBA', (len(rows[0]), len(rows)), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch in COLORS:
                img.putpixel((x, y), COLORS[ch])
    return img


def textures():
    """Every texture by name, in the order of the list above."""
    out = {name: _from_rows(rows) for name, rows in ART.items()}
    out.update({name: make() for name, make in DRAWN.items()})
    order = ['thorn', 'thorn_sigil', 'petal_0', 'petal_1', 'tulip', 'bead', 'loop', 'fate_thread', 'fate_drop', 'shard',
             'script_0', 'script_1', 'script_2', 'seal', 'scrap', 'spirit_0', 'spirit_1', 'clover', 'crack', 'memory',
             'clock', 'bell', 'ripple', 'mark']
    return {name: out[name] for name in order + [n for n in out if n not in order]}


def _tinted(img, argb):
    a, r, g, b = (argb >> 24) & 255, (argb >> 16) & 255, (argb >> 8) & 255, argb & 255
    out = Image.new('RGBA', img.size, (0, 0, 0, 0))
    for y in range(img.height):
        for x in range(img.width):
            pr, pg, pb, pa = img.getpixel((x, y))
            out.putpixel((x, y), (pr * r // 255, pg * g // 255, pb * b // 255, pa * a // 255))
    return out


def preview(all_textures, path, zoom=12):
    """A contact sheet: every texture tinted as the game tints it, on a dark and on a light background."""
    names = list(all_textures)
    cell = 16 * zoom + 24
    cols = 8
    rows = (len(names) + cols - 1) // cols
    sheet = Image.new('RGBA', (cols * cell, rows * cell * 2), (0, 0, 0, 255))
    d = ImageDraw.Draw(sheet)
    for half, bg in enumerate(((0x20, 0x20, 0x28, 255), (0xB0, 0xC4, 0xDE, 255))):
        d.rectangle([0, half * rows * cell, cols * cell, (half + 1) * rows * cell], fill=bg)
        for i, name in enumerate(names):
            img = _tinted(all_textures[name], TINT.get(name, 0xFFFFFFFF))
            big = img.resize((img.width * zoom * 16 // img.width, img.height * zoom * 16 // img.width), Image.NEAREST)
            x, y = (i % cols) * cell + 12, half * rows * cell + (i // cols) * cell + 4
            sheet.alpha_composite(big, (x, y))
            d.text((x, y + 16 * zoom + 4), name, fill=(255, 255, 255, 255) if half == 0 else (0, 0, 0, 255))
    sheet.save(path)


def main(assets, preview_path=None):
    folder = os.path.join(assets, FOLDER)
    os.makedirs(folder, exist_ok=True)
    all_textures = textures()
    written = []
    for name, img in all_textures.items():
        img.save(os.path.join(folder, name + '.png'))
        written.append(f'{FOLDER}/{name}.png')
    if preview_path:
        preview(all_textures, preview_path)
    return written


if __name__ == '__main__':
    args = sys.argv[1:]
    sheet = None
    if '--preview' in args:
        sheet = args[args.index('--preview') + 1]
        args = args[:args.index('--preview')]
    for line in main(args[0], sheet):
        print(line)
