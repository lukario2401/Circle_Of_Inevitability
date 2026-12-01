"""Screen pictures for the Pale Emperor (Death pathway).

python3 tools/model_gen/pale_emperor/icons.py src/main/resources/assets/circle_of_inevitability [preview.png]

  textures/gui/ability_menus/pale_emperor/*.png   32x32, one per ability (37: the two on key 1 and every wheel entry),
                                                  in a round bone frame with grave ticks; each key has its own inside
                                                  colour
  textures/gui/pale_emperor/*.png                 16x16, the statuses shown above the hotbar (PaleEmperorFx.Status)
                                                  and legion.png, the Legion counter's picture (HudCounter)
  textures/gui/pale_emperor/screen_*.png          256x144, pictures laid over the whole screen: the grey Pallor wash
                                                  (screen_pallor_1 to 5), Spirit Vision, the Eye of Death's colorless
                                                  sight, behind the Door, the Styx crossing and Eternal Sleep's lids
  textures/gui/pathway_icons/pale_emperor.png     16x16, the Pathway's icon beside the hotbar

Every small picture is drawn in flat colors and then outlined automatically, so the shapes stay simple to change.
Replace any of them with a hand-drawn PNG of the same name. To add one: a function under @w(KEY) or i_<name>, and its
name in WHEEL or STATUS (the order there is the order in the preview); a screen picture: a function in SCREENS.
"""
import math
import os
import random
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

# ------------------------------------------------------------------ colors
OUTLINE = (10, 12, 10, 255)
INK = (16, 18, 16, 255)
BONE = (232, 228, 208, 255)
BONE_DIM = (184, 178, 156, 255)
BONE_DARK = (120, 114, 96, 255)
SCALE = (47, 93, 58, 255)
SCALE_DARK = (26, 52, 32, 255)
SCALE_LIGHT = (96, 150, 104, 255)
OIL = (217, 207, 122, 255)
FLAME = (242, 246, 238, 255)
FLAME_RIM = (110, 210, 130, 255)
PALE = (201, 216, 197, 255)
SPIRIT = (200, 236, 226, 255)
SPIRIT_DIM = (120, 170, 160, 255)
GREY = (150, 150, 150, 255)
GREY_DARK = (90, 90, 90, 255)
GREY_LIGHT = (205, 205, 205, 255)
FROST = (176, 222, 246, 255)
FROST_DEEP = (90, 140, 200, 255)
MUD = (96, 74, 44, 255)
MUD_DARK = (58, 44, 26, 255)
STONE = (140, 132, 118, 255)
LAKE = (120, 170, 210, 255)
LAKE_LIGHT = (220, 238, 255, 255)
BLOOD = (150, 30, 30, 255)
BLOOD_LIGHT = (200, 70, 60, 255)
STYX = (16, 54, 38, 255)
BLACK = (0, 0, 0, 255)
WHITE = (255, 255, 255, 255)
GOLD = (220, 190, 90, 255)
EMPTY = (0, 0, 0, 0)


def outlined(layer, color=OUTLINE):
    """Every empty pixel next to a filled one becomes the outline."""
    w, h = layer.size
    src = layer.load()
    out = layer.copy()
    dst = out.load()
    for y in range(h):
        for x in range(w):
            if src[x, y][3] > 0:
                continue
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                nx, ny = x + dx, y + dy
                if 0 <= nx < w and 0 <= ny < h and src[nx, ny][3] > 0 and src[nx, ny] != color:
                    dst[x, y] = color
                    break
    return out


def canvas(size):
    img = Image.new('RGBA', (size, size), EMPTY)
    return img, ImageDraw.Draw(img)


# ------------------------------------------------------------------ shapes shared by the icons

def eye(d, cx, cy, hw, hh, white=BONE, iris=PALE, pupil=INK, open_=1.0):
    """An almond eye, hw/hh its half width and height; open_ 0 draws it shut (a lid line with lashes)."""
    if open_ < 0.3:
        d.arc([cx - hw, cy - hh, cx + hw, cy + hh], 20, 160, fill=white, width=2)
        for k in (-0.5, 0.0, 0.5):
            x = cx + k * hw
            d.line([(x, cy + hh * 0.9), (x + k * 2, cy + hh * 0.9 + 2)], fill=white)
        return
    hh = max(0.5, hh * open_)
    top = [(cx - hw + i * hw / 4, cy - math.sin(i / 8 * math.pi) * hh) for i in range(9)]
    low = [(cx + hw - i * hw / 4, cy + math.sin(i / 8 * math.pi) * hh) for i in range(9)]
    d.polygon(top + low, fill=white)
    if iris:
        r = min(hh, hw * 0.45)
        d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=iris)
        if pupil:
            p = max(0.5, r * 0.45)
            d.ellipse([cx - p, cy - p, cx + p, cy + p], fill=pupil)


def skull(d, cx, cy, s, fill=BONE, hole=INK, jaw=True):
    """A skull front on, s = half its width."""
    d.ellipse([cx - s, cy - s, cx + s, cy + s * 0.7], fill=fill)
    if jaw:
        d.rectangle([cx - s * 0.6, cy + s * 0.4, cx + s * 0.6, cy + s * 1.1], fill=fill)
    if hole:
        e = max(1.0, s * 0.32)
        d.ellipse([cx - s * 0.62, cy - e * 0.5, cx - s * 0.62 + e * 1.4, cy + e * 0.9], fill=hole)
        d.ellipse([cx + s * 0.62 - e * 1.4, cy - e * 0.5, cx + s * 0.62, cy + e * 0.9], fill=hole)
        if jaw and s >= 4:
            d.line([(cx, cy + s * 0.45), (cx, cy + s * 0.65)], fill=hole)


def hand(d, cx, wrist, s, fill, up=True, fingers=4):
    """An open hand, fingers up (or down), the wrist at (cx, wrist); s ~ the palm's half width."""
    sgn = -1 if up else 1
    palm_top = wrist + sgn * s * 1.6
    d.polygon([(cx - s * 0.7, wrist), (cx + s * 0.7, wrist), (cx + s, palm_top), (cx - s, palm_top)], fill=fill)
    for k in range(fingers):
        x = cx - s * 0.9 + k * (s * 1.8 / (fingers - 1))
        length = s * (1.5 if k in (1, 2) else 1.2)
        d.line([(x, palm_top), (x + (k - 1.5) * 0.4, palm_top + sgn * length)], fill=fill, width=max(1, int(s * 0.45)))
    d.line([(cx - s, wrist + sgn * s * 0.6), (cx - s * 1.8, wrist + sgn * s * 1.3)], fill=fill,
           width=max(1, int(s * 0.45)))


def figure(d, cx, top, s, fill):
    """A standing person: a head and a body."""
    d.ellipse([cx - s * 0.5, top, cx + s * 0.5, top + s], fill=fill)
    d.polygon([(cx - s * 0.6, top + s * 1.1), (cx + s * 0.6, top + s * 1.1), (cx + s * 0.9, top + s * 3.4),
               (cx - s * 0.9, top + s * 3.4)], fill=fill)


def gate(d, cx, cy, s, fill, inside=None, width=1):
    """The Door: a gate with a pointed arch, s = half its width; inside fills its opening."""
    pts = [(cx - s, cy + s * 1.2), (cx - s, cy - s * 0.2), (cx - s * 0.5, cy - s), (cx, cy - s * 1.3),
           (cx + s * 0.5, cy - s), (cx + s, cy - s * 0.2), (cx + s, cy + s * 1.2)]
    if inside:
        d.polygon(pts, fill=inside)
    d.line(pts, fill=fill, width=width)
    d.line([(cx - s * 1.3, cy + s * 1.2), (cx + s * 1.3, cy + s * 1.2)], fill=fill, width=width)


def flame(d, cx, base, h, w, fill=FLAME, rim=FLAME_RIM):
    """A tongue of pale-white flame, base at the bottom, h tall, w half wide; rim drawn first round it."""
    def tongue(scale, col):
        hw = w * scale
        pts = [(cx - hw, base), (cx - hw * 1.1, base - h * 0.35 * scale), (cx - hw * 0.4, base - h * 0.7 * scale),
               (cx, base - h * scale), (cx + hw * 0.3, base - h * 0.6 * scale), (cx + hw * 1.1, base - h * 0.4 * scale),
               (cx + hw, base)]
        d.polygon(pts, fill=col)
    tongue(1.0, rim)
    tongue(0.7, fill)


def feather(d, x0, y0, x1, y1, fill=BONE, tip=OIL, width=3):
    d.line([(x0, y0), (x1, y1)], fill=fill, width=width)
    d.line([(x0, y0), (x0 + (x1 - x0) * 0.25, y0 + (y1 - y0) * 0.25)], fill=tip, width=width)


def ripples(d, cx, cy, rx, ry, n, fill):
    for k in range(n):
        f = 1 - k / n
        d.ellipse([cx - rx * f, cy - ry * f, cx + rx * f, cy + ry * f], outline=fill)


def glyph(d, x, y, k, fill):
    """A letter of the Language of the Dead, 5 px tall."""
    k %= 4
    if k == 0:
        d.line([(x, y - 2), (x, y + 2)], fill=fill)
        d.line([(x - 2, y - 1), (x + 2, y - 1)], fill=fill)
        d.point((x - 1, y + 2), fill=fill)
        d.point((x + 1, y + 2), fill=fill)
    elif k == 1:
        d.arc([x - 2, y - 2, x + 2, y + 1], 180, 360, fill=fill)
        d.line([(x, y - 1), (x, y + 2)], fill=fill)
        d.line([(x - 2, y + 1), (x + 2, y + 1)], fill=fill)
    elif k == 2:
        d.line([(x - 2, y - 2), (x - 2, y), (x + 2, y), (x + 2, y - 2)], fill=fill)
        d.line([(x, y), (x, y + 2)], fill=fill)
    else:
        d.line([(x - 2, y + 2), (x, y - 2), (x + 2, y + 2)], fill=fill)
        d.point((x, y + 1), fill=fill)


# ------------------------------------------------------------------ the 32x32 wheel pictures

S = 32
C = 15.5

# the inside of each key's frame: (center, edge)
SIGHT = dict(inside=(18, 22, 20, 255), edge=(84, 96, 88, 255))
SPIRITS = dict(inside=(12, 24, 30, 255), edge=(56, 104, 116, 255))
DEAD = dict(inside=(18, 24, 16, 255), edge=(66, 96, 58, 255))
UNDERWORLD = dict(inside=(22, 6, 8, 255), edge=(96, 28, 28, 255))
BODY = dict(inside=(10, 22, 14, 255), edge=(47, 93, 58, 255))
DEATH = dict(inside=(6, 10, 8, 255), edge=(36, 66, 48, 255))
SOVEREIGN = dict(inside=(36, 36, 36, 255), edge=(140, 140, 136, 255))


def wheel_base(inside, edge):
    """A round bone frame: an ivory rim with dark grave ticks, round a field of the key's colour."""
    im = Image.new('RGBA', (S, S), EMPTY)
    px = im.load()
    for y in range(S):
        for x in range(S):
            dd = math.hypot(x - C, y - C)
            a = math.atan2(y - C, x - C)
            if dd <= 15.2:
                if dd > 13.2:
                    tick = (int((a + math.pi) / math.tau * 16) % 2) == 0
                    light = (x - C) * -0.7 + (y - C) * -0.7
                    px[x, y] = BONE if light > 5 else (BONE_DIM if tick else BONE_DARK)
                elif dd > 12.4:
                    px[x, y] = INK
                else:
                    t = dd / 12.4
                    px[x, y] = tuple(int(inside[i] * (1 - t) + edge[i] * t) for i in range(3)) + (255,)
    return im


def in_frame(base, layer):
    layer = outlined(layer)
    lp = layer.load()
    bp = base.load()
    for y in range(S):
        for x in range(S):
            if lp[x, y][3] and math.hypot(x - C, y - C) <= 12.4:
                bp[x, y] = lp[x, y]
    return base


def w(inside):
    def deco(fn):
        def make():
            base = wheel_base(**inside)
            layer, d = canvas(S)
            fn(d)
            return in_frame(base, layer)
        make.__name__ = fn.__name__
        return make
    return deco


# ---- key 1: Sight

@w(SIGHT)
def spirit_vision(d):
    eye(d, 15.5, 17, 10, 5.5, BONE, PALE, INK)
    for x, y in ((7, 7), (24, 7)):                                                 # wisps of the spirit world
        d.ellipse([x - 2, y - 2, x + 2, y + 2], fill=SPIRIT)
        d.line([(x, y + 2), (x + (1 if x < 15 else -1), y + 5)], fill=SPIRIT_DIM)
    d.line([(15.5, 4), (15.5, 9)], fill=SPIRIT)


@w(SIGHT)
def eye_of_death(d):
    eye(d, 15.5, 13, 11, 6, GREY_LIGHT, GREY, None)
    d.ellipse([13.5, 11, 17.5, 15], fill=GREY_LIGHT)
    for x in (8, 12, 19, 23):                                                     # colorless tears
        d.line([(x, 20), (x, 25)], fill=GREY)


# ---- key 2: Spirit Channeling

@w(SPIRITS)
def grasping_spirits(d):
    figure(d, 15.5, 8, 4, INK)
    for cx, s in ((7, 2.4), (24, 2.4), (15.5, 2.0)):
        hand(d, cx, 27, s, SPIRIT)
    d.line([(4, 27), (27, 27)], fill=SPIRIT_DIM)


@w(SPIRITS)
def illusory_eye(d):
    eye(d, 15.5, 11, 10, 5, (236, 240, 236, 255), (200, 220, 214, 255), INK)
    for k, x in enumerate((9, 15.5, 22)):                                          # looking down
        d.line([(x, 17), (x + (k - 1) * 3, 25)], fill=SPIRIT_DIM)
    d.line([(5, 26), (27, 26)], fill=SCALE_DARK)
    for x in (8, 20):
        d.ellipse([x - 1.5, 23.5, x + 1.5, 26.5], fill=FLAME_RIM)


@w(SPIRITS)
def frost_shadow(d):
    d.polygon([(15.5, 4), (21, 10), (22, 26), (9, 26), (10, 10)], fill=FROST_DEEP)     # the hooded frost spirit
    d.ellipse([12, 8, 19, 15], fill=(20, 40, 70, 255))
    d.point((14, 11), fill=FROST)
    d.point((17, 11), fill=FROST)
    d.line([(24, 5), (24, 28)], fill=STONE, width=2)                                   # the scythe
    d.polygon([(24, 5), (13, 4), (8, 8), (16, 7)], fill=FROST)
    for x, y in ((6, 20), (27, 16)):
        d.line([(x - 2, y), (x + 2, y)], fill=FROST)
        d.line([(x, y - 2), (x, y + 2)], fill=FROST)


@w(SPIRITS)
def earth_spirit(d):
    d.ellipse([3, 21, 28, 29], fill=MUD)
    d.ellipse([7, 23, 24, 27], fill=MUD_DARK)
    hand(d, 15.5, 25, 3.6, STONE)
    d.polygon([(25, 5), (27, 9), (25, 11), (23, 9)], fill=BLOOD)                      # the blood it asks
    d.point((24, 8), fill=BLOOD_LIGHT)


@w(SPIRITS)
def goddess_of_the_lake(d):
    ripples(d, 15.5, 23, 12, 4, 3, LAKE_LIGHT)
    d.ellipse([3.5, 19, 27.5, 27], outline=LAKE)
    d.ellipse([13, 4, 18, 9], fill=LAKE_LIGHT)                                         # a figure rising, veiled
    d.polygon([(12, 10), (19, 10), (21, 21), (10, 21)], fill=(196, 222, 246, 255))
    d.line([(12, 11), (7, 15)], fill=LAKE_LIGHT)
    d.line([(19, 11), (24, 15)], fill=LAKE_LIGHT)


@w(SPIRITS)
def pale_girl(d):
    d.polygon([(8, 9), (15.5, 3), (23, 9), (25, 27), (6, 27)], fill=INK)                 # long black hair
    d.ellipse([10, 7, 21, 22], fill=(236, 238, 236, 255))
    d.ellipse([12, 12, 14, 14], fill=INK)
    d.ellipse([17, 12, 19, 14], fill=INK)
    d.line([(14, 18), (17, 18)], fill=BLACK, width=2)                                  # jet-black lips


# ---- key 3: The Dead

@w(DEAD)
def resurrection(d):
    d.polygon([(4, 27), (8, 21), (23, 21), (27, 27)], fill=MUD)
    d.rectangle([19, 9, 25, 21], fill=STONE)                                           # a tombstone
    d.pieslice([19, 6, 25, 12], 180, 360, fill=STONE)
    d.line([(22, 12), (22, 17)], fill=GREY_DARK)
    d.line([(20.5, 14), (23.5, 14)], fill=GREY_DARK)
    hand(d, 10, 22, 2.6, BONE)                                                         # a bony hand clawing out


@w(DEAD)
def language_of_the_dead(d):
    skull(d, 15.5, 18, 6, BONE)
    for k, (x, y) in enumerate(((7, 7), (13, 5), (19, 5), (25, 7))):
        glyph(d, x, y, k, FLAME_RIM)


@w(DEAD)
def spirit_swap(d):
    figure(d, 9, 9, 4, BONE)
    figure(d, 22, 9, 4, SPIRIT_DIM)
    d.arc([8, 3, 23, 13], 200, 340, fill=FLAME_RIM)
    d.polygon([(21, 5), (24, 7), (21, 9)], fill=FLAME_RIM)
    d.arc([8, 20, 23, 30], 20, 160, fill=SPIRIT)
    d.polygon([(10, 25), (7, 27), (11, 28)], fill=SPIRIT)


@w(DEAD)
def withering_wind(d):
    for k in range(4):                                                                 # a cold silent gust
        y = 9 + k * 4
        d.line([(4, 15.5), (26, y)], fill=GREY_LIGHT if k % 2 else GREY)
    for x, y in ((20, 7), (24, 12), (22, 22), (26, 19), (18, 26)):
        d.rectangle([x, y, x + 1, y + 1], fill=BONE_DIM)
    d.ellipse([3, 13, 8, 18], fill=PALE)


# ---- key 4: Underworld

@w(UNDERWORLD)
def door_to_the_underworld(d):
    gate(d, 15.5, 15, 8, BONE_DIM, BLACK)
    hand(d, 12, 24, 2.0, BLOOD_LIGHT)                                                 # bloody skinless arms reaching out
    hand(d, 19, 24, 2.0, BLOOD)
    d.line([(15.5, 22), (15, 13)], fill=BLOOD, width=2)
    d.point((15, 12), fill=BONE)


@w(UNDERWORLD)
def internal_underworld(d):
    d.ellipse([7, 4, 25, 24], fill=GREY_DARK)                                         # a head, the door on its brow
    d.rectangle([11, 22, 21, 28], fill=GREY_DARK)
    gate(d, 15.5, 11, 3, BONE, BLACK)
    for x, y in ((6, 27), (25, 27), (15.5, 29)):
        d.point((x, y), fill=FLAME_RIM)


@w(UNDERWORLD)
def unleash_the_dead(d):
    gate(d, 15.5, 13, 7, BONE_DIM, BLACK)                                             # the Door thrown open
    d.polygon([(8.5, 21), (8.5, 12), (5, 9), (5, 24)], fill=BONE_DARK)                 # its leaf swung wide
    figure(d, 15.5, 9, 3.2, SPIRIT)                                                   # a servant stepping out
    for x, y in ((24, 10), (26, 17), (23, 24)):                                       # wisps spilling forward
        d.point((x, y), fill=FLAME_RIM)
        d.point((x - 1, y + 1), fill=SPIRIT_DIM)


@w(UNDERWORLD)
def death_envoy(d):
    d.polygon([(4, 27), (8, 23), (20, 12), (23, 15), (11, 26)], fill=(220, 236, 228, 255))  # the illusory arm
    hand(d, 23, 13, 2.8, SPIRIT, True)


@w(UNDERWORLD)
def sealing(d):
    gate(d, 15.5, 13, 6, BONE_DIM, BLACK)
    d.line([(4, 6), (27, 25)], fill=GREY, width=2)                                     # chains across it
    d.line([(27, 6), (4, 25)], fill=GREY, width=2)
    d.rectangle([12, 19, 19, 26], fill=GOLD)                                           # the lock
    d.arc([12.5, 15, 18.5, 21], 180, 360, fill=GOLD, width=2)
    d.point((15.5, 22), fill=INK)


@w(UNDERWORLD)
def spirit_step(d):
    d.rectangle([4, 4, 13, 28], fill=STONE)                                            # a wall with a tear in it
    d.polygon([(11, 6), (15, 10), (12, 16), (15, 22), (11, 27), (9, 16)], fill=BLACK)
    d.line([(11, 6), (15, 10), (12, 16), (15, 22), (11, 27)], fill=FLAME_RIM)
    figure(d, 22, 9, 3.6, SPIRIT)


# ---- key 5: Body of the Dead

@w(BODY)
def zombie_disguise(d):
    d.ellipse([8, 5, 23, 24], fill=(110, 140, 100, 255))                              # a pale-green, tattered face
    d.rectangle([10, 13, 14, 15], fill=INK)
    d.rectangle([17, 13, 21, 15], fill=INK)
    d.line([(12, 20), (19, 20)], fill=SCALE_DARK)
    d.line([(9, 9), (13, 11)], fill=SCALE_DARK)
    d.polygon([(10, 24), (21, 24), (24, 29), (7, 29)], fill=MUD)


@w(BODY)
def spirit_body(d):
    d.ellipse([12, 4, 19, 11], outline=SPIRIT)
    d.polygon([(10, 12), (21, 12), (23, 22), (19, 28), (12, 28), (8, 22)], outline=SPIRIT)
    d.line([(15.5, 14), (15.5, 24)], fill=SPIRIT_DIM)


@w(BODY)
def reincarnation(d):
    skull(d, 15.5, 14, 5.5, BONE)
    d.arc([4, 3, 27, 26], 200, 520, fill=FLAME_RIM)                                   # around again
    d.polygon([(7, 8), (6, 3), (11, 5)], fill=FLAME_RIM)
    for k in range(4):
        d.line([(10 + k * 3, 24), (10 + k * 3, 28)], fill=BONE_DIM)
    d.line([(9, 28), (21, 24)], fill=BONE_DIM)


@w(BODY)
def feathered_serpent(d):
    d.arc([5, 9, 26, 30], 180, 300, fill=SCALE, width=4)                              # the coil
    d.polygon([(13, 5), (25, 8), (27, 13), (21, 16), (13, 13)], fill=SCALE)            # the head
    d.line([(25, 12), (28, 14)], fill=BONE)
    d.ellipse([18, 8, 21, 11], fill=FLAME)
    d.point((19.5, 9.5), fill=FLAME_RIM)
    for k in range(4):                                                                 # white feathers, oil-stained
        feather(d, 13 - k, 7 + k * 3, 5 - k * 0.5, 4 + k * 4, BONE, OIL, 2)


# ---- key 6: Death

@w(DEATH)
def ferrymans_gaze(d):
    eye(d, 15.5, 15.5, 11.5, 7, BONE, None)
    d.ellipse([10, 10, 21, 21], fill=PALE)
    d.ellipse([11.5, 11.5, 19.5, 19.5], fill=BLACK)
    for k in range(6):
        a = math.tau * k / 6
        d.point((15.5 + math.cos(a) * 3, 15.5 + math.sin(a) * 3), fill=SCALE)


@w(DEATH)
def hands_of_the_ferryman(d):
    hand(d, 9.5, 25, 3.4, GREY_DARK)                                                   # the left hand: Death
    hand(d, 21.5, 25, 3.4, FLAME)                                                      # the right: reversing it
    d.ellipse([7.5, 4, 11.5, 8], fill=INK)
    d.ellipse([19.5, 4, 23.5, 8], fill=FLAME_RIM)


@w(DEATH)
def ferry_across_the_styx(d):
    d.rectangle([3, 22, 28, 28], fill=STYX)
    d.line([(4, 24), (10, 24)], fill=SCALE_LIGHT)
    d.line([(17, 26), (25, 26)], fill=SCALE_LIGHT)
    d.polygon([(4, 17), (27, 17), (23, 22), (8, 22)], fill=BONE_DIM)                   # the pale boat
    d.line([(4, 17), (2, 13)], fill=BONE_DIM, width=2)
    d.line([(20, 17), (20, 6)], fill=BONE_DARK)                                       # a pole and a lantern
    d.ellipse([18, 5, 22, 9], fill=FLAME)
    figure(d, 13, 8, 2.8, INK)


@w(DEATH)
def absolute_death(d):
    d.ellipse([5, 5, 26, 26], fill=BLACK)
    d.ellipse([5, 5, 26, 26], outline=PALE)
    skull(d, 15.5, 15, 6, BONE)
    d.line([(3, 3), (28, 28)], fill=GREY_DARK)


@w(DEATH)
def nation_of_the_dead(d):
    d.ellipse([19, 4, 25, 10], fill=PALE)                                              # a pale moon
    for x, wdt, h, roof in ((4, 5, 11, 'spire'), (9, 6, 16, 'dome'), (15, 5, 9, None), (20, 6, 14, 'spire'),
                            (26, 3, 8, None)):
        top = 27 - h
        d.rectangle([x, top, x + wdt, 27], fill=GREY_DARK)
        if roof == 'spire':
            d.polygon([(x, top), (x + wdt / 2, top - 5), (x + wdt, top)], fill=GREY_DARK)
        elif roof == 'dome':
            d.pieslice([x, top - 3, x + wdt, top + 3], 180, 360, fill=GREY_DARK)
        d.point((x + 2, top + 3), fill=FLAME_RIM)
    d.rectangle([3, 27, 28, 28], fill=GREY)


@w(DEATH)
def pale_white_flame(d):
    flame(d, 15.5, 27, 22, 8)
    d.line([(15.5, 26), (15.5, 14)], fill=WHITE)


@w(DEATH)
def king_of_the_dead(d):
    skull(d, 15.5, 19, 6.5, BONE)
    d.polygon([(8, 12), (8, 5), (11.5, 8.5), (15.5, 3), (19.5, 8.5), (23, 5), (23, 12)], fill=BONE_DIM)
    for x, y in ((8, 5), (15.5, 3), (23, 5)):
        d.point((x, y), fill=FLAME_RIM)


# ---- key 7: Pale Emperor

@w(SOVEREIGN)
def death_decree(d):
    d.line([(3, 28), (28, 3)], fill=WHITE, width=3)                                    # the pale line
    d.line([(3, 28), (28, 3)], fill=FLAME_RIM)
    for k, (x, y) in enumerate(((8, 13), (13, 8), (19, 23), (24, 18))):
        glyph(d, x, y, k, GREY_LIGHT)


@w(SOVEREIGN)
def pale_world(d):
    d.ellipse([5, 5, 26, 26], fill=GREY)
    d.ellipse([9, 8, 15, 13], fill=GREY_LIGHT)
    d.polygon([(6, 20), (11, 15), (15, 19), (20, 13), (26, 20), (24, 24), (8, 24)], fill=GREY_DARK)
    d.ellipse([5, 5, 26, 26], outline=WHITE)


@w(SOVEREIGN)
def soul_control(d):
    figure(d, 10, 13, 4, GREY_DARK)                                                    # the body left behind
    d.line([(10, 13), (14, 11), (18, 12)], fill=SPIRIT_DIM)                            # its spirit drawn out of it
    d.ellipse([16, 6, 25, 15], fill=SPIRIT)
    d.point((19, 10), fill=INK)
    d.point((22, 10), fill=INK)
    hand(d, 21, 2, 2.2, BONE, False)                                                   # into a hand above


@w(SOVEREIGN)
def feather_seal(d):
    d.line([(15.5, 8), (15.5, 22)], fill=WHITE, width=2)
    d.ellipse([13.5, 4, 17.5, 8], fill=WHITE)
    for side in (-1, 1):
        for k in range(3):
            d.line([(15.5, 11 + k * 2), (15.5 + side * (11 - k * 2), 6 + k * 3)], fill=WHITE if k < 2 else GREY_LIGHT)
    for k in (-1, 0, 1):
        d.line([(15.5, 22), (15.5 + k * 4, 28)], fill=GREY_LIGHT)
        d.point((15.5 + k * 4, 28), fill=WHITE)


@w(SOVEREIGN)
def pale_death(d):
    for k in range(6):                                                                 # a ring broken apart
        a0 = 60 * k + 8
        d.arc([5, 5, 26, 26], a0, a0 + 40, fill=WHITE, width=2)
    figure(d, 15.5, 9, 3.0, GREY_DARK)
    d.line([(10, 22), (21, 10)], fill=FLAME)


@w(SOVEREIGN)
def eternal_sleep(d):
    eye(d, 15.5, 16, 10, 5, WHITE, open_=0.0)
    d.arc([5.5, 10, 25.5, 22], 20, 160, fill=WHITE, width=2)
    d.ellipse([19, 3, 26, 10], fill=GREY_LIGHT)                                        # a crescent
    d.ellipse([21, 2, 27, 8], fill=EMPTY)
    for x, y in ((6, 6), (10, 4)):
        d.line([(x, y), (x + 2, y), (x, y + 2), (x + 2, y + 2)], fill=GREY_LIGHT)


@w(SOVEREIGN)
def endpoint(d):
    for k in range(10):                                                                # every road ends here
        a = math.tau * k / 10
        d.line([(15.5 + math.cos(a) * 12, 15.5 + math.sin(a) * 12), (15.5 + math.cos(a + 0.5) * 4,
                                                                      15.5 + math.sin(a + 0.5) * 4)], fill=GREY)
    d.polygon([(11, 9), (20, 9), (15.5, 15.5)], fill=WHITE)                            # an hourglass
    d.polygon([(11, 22), (20, 22), (15.5, 15.5)], fill=WHITE)
    d.line([(10, 9), (21, 9)], fill=BONE_DIM)
    d.line([(10, 22), (21, 22)], fill=BONE_DIM)


@w(SOVEREIGN)
def cycle_of_reincarnation(d):
    d.arc([4, 4, 27, 27], -50, 270, fill=SCALE, width=3)                               # a serpent swallowing its tail
    d.polygon([(21, 4), (27, 6), (22, 10)], fill=SCALE)
    d.point((23, 6), fill=FLAME)
    for k in range(6):
        a = math.radians(-30 + k * 50)
        d.point((15.5 + math.cos(a) * 13, 15.5 + math.sin(a) * 13), fill=BONE)
    gate(d, 15.5, 15.5, 4, BONE, BLACK)


WHEEL = {f.__name__: f for f in (
    spirit_vision, eye_of_death,
    grasping_spirits, illusory_eye, frost_shadow, earth_spirit, goddess_of_the_lake, pale_girl,
    resurrection, language_of_the_dead, spirit_swap, withering_wind,
    door_to_the_underworld, internal_underworld, unleash_the_dead, death_envoy, sealing, spirit_step,
    zombie_disguise, spirit_body, reincarnation, feathered_serpent,
    ferrymans_gaze, hands_of_the_ferryman, ferry_across_the_styx, absolute_death, nation_of_the_dead,
    pale_white_flame, king_of_the_dead,
    death_decree, pale_world, soul_control, feather_seal, pale_death, eternal_sleep, endpoint,
    cycle_of_reincarnation)}


# ------------------------------------------------------------------ the 16x16 status pictures

def s(fn):
    img, d = canvas(16)
    fn(d)
    return outlined(img)


# what the Pale Emperor holds
def i_spirit_vision(d):
    eye(d, 7.5, 8.5, 6.5, 3.5, BONE, PALE)
    d.ellipse([1, 0, 4, 3], fill=SPIRIT)


def i_eye_of_death(d):
    eye(d, 7.5, 6.5, 6.5, 3.5, GREY_LIGHT, GREY, None)
    for x in (4, 7.5, 11):
        d.line([(x, 11), (x, 14)], fill=GREY)


def i_illusory_eye(d):
    eye(d, 7.5, 6, 6.5, 3.5, (236, 240, 236, 255), (200, 220, 214, 255))
    d.line([(4, 11), (3, 14)], fill=SPIRIT_DIM)
    d.line([(7.5, 11), (7.5, 14)], fill=SPIRIT_DIM)
    d.line([(11, 11), (12, 14)], fill=SPIRIT_DIM)


def i_frost_shadow(d):
    d.polygon([(7.5, 1), (11, 5), (12, 14), (3, 14), (4, 5)], fill=FROST_DEEP)
    d.ellipse([5.5, 4, 9.5, 8], fill=(20, 40, 70, 255))
    d.line([(13, 2), (13, 14)], fill=FROST)


def i_pale_girl(d):
    d.polygon([(3, 4), (7.5, 1), (12, 4), (13, 14), (2, 14)], fill=INK)
    d.ellipse([4, 3, 11, 12], fill=(236, 238, 236, 255))
    d.point((6, 7), fill=INK)
    d.point((9, 7), fill=INK)
    d.line([(6.5, 10), (8.5, 10)], fill=BLACK)


def i_spirit_swap(d):
    figure(d, 4, 4, 2.6, BONE)
    figure(d, 11, 4, 2.6, SPIRIT_DIM)
    d.line([(3, 1), (12, 1)], fill=FLAME_RIM)


def i_internal_underworld(d):
    d.ellipse([2, 1, 13, 13], fill=GREY_DARK)
    gate(d, 7.5, 6.5, 2.2, BONE, BLACK)


def i_zombie_disguise(d):
    d.ellipse([3, 2, 12, 13], fill=(110, 140, 100, 255))
    d.rectangle([4, 6, 6, 7], fill=INK)
    d.rectangle([9, 6, 11, 7], fill=INK)
    d.line([(5, 10), (10, 10)], fill=SCALE_DARK)


def i_spirit_body(d):
    d.ellipse([5, 1, 10, 6], outline=SPIRIT)
    d.polygon([(4, 7), (11, 7), (12, 12), (9, 15), (6, 15), (3, 12)], outline=SPIRIT)


def i_reincarnation(d):
    skull(d, 7.5, 7, 3.6, BONE)
    d.arc([1, 1, 14, 14], 200, 500, fill=FLAME_RIM)


def i_feathered_serpent(d):
    d.polygon([(3, 4), (12, 6), (13, 10), (8, 11), (3, 9)], fill=SCALE)
    d.point((9, 7), fill=FLAME)
    feather(d, 3, 4, 1, 1, BONE, OIL, 1)
    feather(d, 3, 9, 1, 13, BONE, OIL, 1)


def i_serpent_aftermath(d):
    d.arc([2, 2, 13, 13], 160, 380, fill=GREY_DARK, width=2)
    d.polygon([(11, 9), (14, 9), (12.5, 13)], fill=GREY)
    feather(d, 3, 8, 2, 13, GREY_LIGHT, GREY, 1)


def i_ferrymans_gaze(d):
    eye(d, 7.5, 7.5, 7, 4, BONE, None)
    d.ellipse([4, 4, 11, 11], fill=PALE)
    d.ellipse([5, 5, 10, 10], fill=BLACK)


def i_nation_of_the_dead(d):
    for x, wdt, h in ((1, 3, 7), (4, 4, 11), (9, 3, 6), (12, 3, 9)):
        d.rectangle([x, 14 - h, x + wdt - 1, 14], fill=GREY_DARK)
        d.point((x + 1, 14 - h + 2), fill=FLAME_RIM)
    d.polygon([(4, 3), (6, 0), (7, 3)], fill=GREY_DARK)


def i_king_of_the_dead(d):
    skull(d, 7.5, 9.5, 4, BONE)
    d.polygon([(3, 6), (3, 1), (5.5, 3), (7.5, 0), (9.5, 3), (12, 1), (12, 6)], fill=BONE_DIM)


def i_pale_world(d):
    d.ellipse([1, 1, 14, 14], fill=GREY)
    d.polygon([(2, 10), (5, 7), (8, 9), (11, 6), (14, 10), (12, 13), (4, 13)], fill=GREY_DARK)
    d.ellipse([4, 3, 7, 6], fill=GREY_LIGHT)


def i_endpoint(d):
    d.polygon([(3, 2), (12, 2), (7.5, 7.5)], fill=WHITE)
    d.polygon([(3, 13), (12, 13), (7.5, 7.5)], fill=GREY_LIGHT)
    d.line([(2, 1), (13, 1)], fill=BONE_DIM)
    d.line([(2, 14), (13, 14)], fill=BONE_DIM)


def i_cycle(d):
    d.arc([1, 1, 14, 14], -50, 270, fill=SCALE, width=2)
    gate(d, 7.5, 7.5, 2.4, BONE, BLACK)


# what is done to others (when they are players)
def i_pallor(d):
    d.ellipse([1, 1, 14, 14], fill=GREY)
    d.ellipse([4, 4, 11, 11], fill=GREY_LIGHT)
    d.line([(1, 14), (14, 1)], fill=WHITE)


def i_grasped(d):
    figure(d, 7.5, 1, 2.8, INK)
    hand(d, 3, 15, 1.4, SPIRIT)
    hand(d, 12, 15, 1.4, SPIRIT)


def i_mired(d):
    d.ellipse([0, 9, 15, 15], fill=MUD)
    figure(d, 7.5, 1, 2.6, GREY)
    d.ellipse([2, 10, 13, 14], fill=MUD_DARK)


def i_drawn(d):
    ripples(d, 7.5, 9, 7, 5, 3, LAKE_LIGHT)
    d.ellipse([6, 8, 9, 11], fill=LAKE)


def i_seen_by_death(d):
    eye(d, 7.5, 7.5, 7, 4, GREY_LIGHT, GREY, None)
    d.ellipse([1, 1, 14, 14], outline=GREY)


def i_spirit_drawn(d):
    figure(d, 7.5, 6, 2.8, GREY_DARK)
    figure(d, 7.5, 0, 2.2, SPIRIT)


def i_behind_the_door(d):
    gate(d, 7.5, 8, 5, BONE_DIM, BLACK)
    d.line([(7.5, 13), (7.5, 7)], fill=BLOOD, width=2)


def i_sealed(d):
    gate(d, 7.5, 6, 4, BONE_DIM, BLACK)
    d.rectangle([5, 9, 10, 14], fill=GOLD)
    d.point((7.5, 11), fill=INK)


def i_withering(d):
    for k in range(3):
        d.line([(1, 4 + k * 4), (14, 2 + k * 4)], fill=GREY if k % 2 else GREY_LIGHT)
    d.rectangle([11, 12, 12, 13], fill=BONE_DIM)
    d.rectangle([8, 13, 9, 14], fill=BONE_DIM)


def i_death_near(d):
    hand(d, 7.5, 15, 3.2, GREY_DARK)
    d.ellipse([10, 0, 15, 5], fill=BLACK)


def i_styx_water(d):
    d.rectangle([0, 8, 15, 15], fill=STYX)
    d.line([(2, 10), (6, 10)], fill=SCALE_LIGHT)
    d.line([(9, 13), (13, 13)], fill=SCALE_LIGHT)
    d.ellipse([5, 2, 10, 7], fill=(170, 190, 176, 255))


def i_absolute_death(d):
    d.ellipse([1, 1, 14, 14], fill=BLACK)
    skull(d, 7.5, 7, 3.6, BONE)


def i_feather_sealed(d):
    d.line([(7.5, 3), (7.5, 12)], fill=WHITE)
    for side in (-1, 1):
        d.line([(7.5, 6), (7.5 + side * 6, 2)], fill=WHITE)
        d.line([(7.5, 8), (7.5 + side * 5, 6)], fill=GREY_LIGHT)
    d.ellipse([1, 1, 14, 14], outline=GREY)


def i_eternal_sleep(d):
    eye(d, 7.5, 8, 6, 3, WHITE, open_=0.0)
    d.arc([1.5, 4, 13.5, 12], 20, 160, fill=WHITE)
    d.line([(10, 1), (13, 1), (10, 4), (13, 4)], fill=GREY_LIGHT)


def i_met_the_gaze(d):
    eye(d, 7.5, 7.5, 7, 4, BONE, None)
    d.ellipse([5, 5, 10, 10], fill=BLACK)
    d.line([(1, 14), (14, 1)], fill=BLOOD)


def i_pale_fire(d):
    flame(d, 7.5, 15, 13, 5)


STATUS = {
    'spirit_vision': i_spirit_vision, 'eye_of_death': i_eye_of_death, 'illusory_eye': i_illusory_eye,
    'frost_shadow': i_frost_shadow, 'pale_girl': i_pale_girl, 'spirit_swap': i_spirit_swap,
    'internal_underworld': i_internal_underworld, 'zombie_disguise': i_zombie_disguise, 'spirit_body': i_spirit_body,
    'reincarnation': i_reincarnation, 'feathered_serpent': i_feathered_serpent,
    'serpent_aftermath': i_serpent_aftermath, 'ferrymans_gaze': i_ferrymans_gaze,
    'nation_of_the_dead': i_nation_of_the_dead, 'king_of_the_dead': i_king_of_the_dead, 'pale_world': i_pale_world,
    'endpoint': i_endpoint, 'cycle': i_cycle,
    'pallor': i_pallor, 'grasped': i_grasped, 'mired': i_mired, 'drawn': i_drawn, 'seen_by_death': i_seen_by_death,
    'spirit_drawn': i_spirit_drawn, 'behind_the_door': i_behind_the_door, 'sealed': i_sealed,
    'withering': i_withering, 'death_near': i_death_near, 'styx_water': i_styx_water,
    'absolute_death': i_absolute_death, 'feather_sealed': i_feather_sealed, 'eternal_sleep': i_eternal_sleep,
    'met_the_gaze': i_met_the_gaze, 'pale_fire': i_pale_fire,
}


def legion_icon():
    """The Legion counter's picture: three skulls, the middle one in front."""
    img, d = canvas(16)
    for x in (3.5, 11.5):
        d.ellipse([x - 2.5, 1, x + 2.5, 5], fill=BONE_DIM)
        d.rectangle([x - 1.5, 4, x + 1.5, 6], fill=BONE_DIM)
        d.point((x - 1, 3), fill=INK)
        d.point((x + 1, 3), fill=INK)
    img = outlined(img)
    front, fd = canvas(16)
    skull(fd, 7.5, 10.5, 3.6, BONE)
    img.alpha_composite(outlined(front))
    return img


def pathway_icon():
    """A bone skull with pale flames in its sockets under a small crown, on the Pathway's dark green."""
    img, d = canvas(16)
    d.ellipse([0, 0, 15, 15], fill=SCALE_DARK)
    d.ellipse([0, 0, 15, 15], outline=PALE)
    d.ellipse([3, 4, 12, 11], fill=BONE)                                               # the skull
    d.rectangle([5, 10, 10, 13], fill=BONE)
    d.rectangle([4, 7, 6, 8], fill=INK)
    d.rectangle([9, 7, 11, 8], fill=INK)
    d.point((5, 7), fill=FLAME_RIM)                                                    # pale flames in its sockets
    d.point((10, 7), fill=FLAME_RIM)
    d.point((7, 12), fill=BONE_DARK)
    d.point((8, 12), fill=BONE_DARK)
    d.line([(4, 3), (11, 3)], fill=PALE)                                               # a thin crown
    for x in (4, 7.5, 11):
        d.point((x, 2), fill=PALE)
    return img


# ------------------------------------------------------------------ the 256x144 screen pictures

SW, SH = 256, 144


def _field():
    yy, xx = np.mgrid[0:SH, 0:SW]
    u = (xx - SW / 2) / (SW / 2)
    v = (yy - SH / 2) / (SH / 2)
    return u, v, np.sqrt(u * u * 0.85 + v * v)


def _image(rgb, alpha):
    arr = np.zeros((SH, SW, 4))
    arr[..., :3] = rgb
    arr[..., 3] = np.clip(alpha, 0, 1) * 255
    return Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8), 'RGBA')


def _noise(seed, scale=24):
    rng = np.random.default_rng(seed)
    small = rng.random((SH // scale + 2, SW // scale + 2))
    img = Image.fromarray((small * 255).astype(np.uint8), 'L').resize((SW + scale * 2, SH + scale * 2), Image.BICUBIC)
    return np.asarray(img.crop((scale, scale, scale + SW, scale + SH)), dtype=float) / 255


def screen_pallor(level):
    """Pallor: a grey wash that drains the color from the edges in; level 1 a faint rim, level 5 nearly all grey."""
    u, v, r = _field()
    n = _noise(300 + level)
    reach = 0.95 - level * 0.13                                                    # how far in from the edge the grey reaches
    edge = np.clip((r - reach) / 0.5, 0, 1)
    alpha = (0.1 + 0.11 * level) + edge * (0.25 + 0.08 * level) + (n - 0.5) * 0.08
    alpha = alpha * (0.55 + 0.45 * np.clip(r / 0.6, 0, 1)) if level < 5 else alpha
    grey = (150 + 40 * n)[..., None]
    return _image(grey, np.clip(alpha, 0, 0.86))


def screen_spirit_vision():
    """Spirit Vision: a pale-green dimness at the edges and faint wisps drifting in it."""
    u, v, r = _field()
    n = _noise(41, 32)
    alpha = np.clip((r - 0.55) / 0.6, 0, 1) * 0.6 + n * 0.06
    col = np.stack([60 + 40 * n, 110 + 50 * n, 96 + 40 * n], -1)
    img = _image(col, alpha)
    d = ImageDraw.Draw(img)
    rnd = random.Random(8)
    for _ in range(14):
        x, y = rnd.uniform(0, SW), rnd.uniform(0, SH)
        if math.hypot((x - SW / 2) / (SW / 2), (y - SH / 2) / (SH / 2)) > 0.75:
            d.ellipse([x - 3, y - 3, x + 3, y + 3], fill=(220, 255, 240, 110))
            d.line([(x, y + 3), (x + rnd.uniform(-3, 3), y + 10)], fill=(220, 255, 240, 60), width=2)
    return img.filter(ImageFilter.GaussianBlur(1.2))


def screen_death_sight():
    """The Eye of Death: everything grey and colorless, darker at the rim, a faint cold ring round the middle."""
    u, v, r = _field()
    n = _noise(77)
    alpha = 0.3 + np.clip((r - 0.5) / 0.7, 0, 1) * 0.45 + (n - 0.5) * 0.06
    grey = (120 + 30 * n - np.clip(r - 0.6, 0, 1) * 80)[..., None]
    img = _image(grey, alpha)
    d = ImageDraw.Draw(img)
    d.ellipse([SW / 2 - 40, SH / 2 - 40, SW / 2 + 40, SH / 2 + 40], outline=(220, 220, 220, 40), width=2)
    return img


def screen_behind_the_door():
    """Behind the Door to the Underworld: near dark, red at the rim, pale hands reaching in from the edges."""
    u, v, r = _field()
    n = _noise(91, 16)
    alpha = 0.72 + np.clip(r - 0.3, 0, 1) * 0.25
    col = np.stack([10 + 120 * np.clip(r - 0.6, 0, 1) * (0.6 + 0.4 * n), 4 + 10 * n, 6 + 10 * n], -1)
    img = _image(col, alpha)
    d = ImageDraw.Draw(img)
    rnd = random.Random(12)
    for k in range(9):                                                             # arms from the edges
        side = k % 4
        if side == 0:
            x0, y0, x1, y1 = rnd.uniform(0, SW), SH + 4, rnd.uniform(40, SW - 40), SH - rnd.uniform(20, 46)
        elif side == 1:
            x0, y0, x1, y1 = rnd.uniform(0, SW), -4, rnd.uniform(40, SW - 40), rnd.uniform(20, 40)
        elif side == 2:
            x0, y0, x1, y1 = -4, rnd.uniform(0, SH), rnd.uniform(26, 56), rnd.uniform(30, SH - 30)
        else:
            x0, y0, x1, y1 = SW + 4, rnd.uniform(0, SH), SW - rnd.uniform(26, 56), rnd.uniform(30, SH - 30)
        d.line([(x0, y0), (x1, y1)], fill=(150, 40, 40, 170), width=5)
        for f in range(4):
            a = math.atan2(y1 - y0, x1 - x0) + (f - 1.5) * 0.35
            d.line([(x1, y1), (x1 + math.cos(a) * 7, y1 + math.sin(a) * 7)], fill=(190, 70, 60, 170), width=2)
    return img.filter(ImageFilter.GaussianBlur(0.8))


def screen_styx_crossing():
    """Crossing the Styx: black-green water all round, a few pale glints."""
    u, v, r = _field()
    n = _noise(55, 20)
    alpha = 0.8 + np.clip(r - 0.4, 0, 1) * 0.2
    col = np.stack([4 + 14 * n, 18 + 40 * n, 12 + 26 * n], -1)
    img = _image(col, alpha)
    d = ImageDraw.Draw(img)
    rnd = random.Random(4)
    for _ in range(24):
        x, y = rnd.uniform(0, SW), rnd.uniform(0, SH)
        d.line([(x - 4, y), (x + 4, y)], fill=(160, 230, 200, 90), width=1)
    return img


def screen_eternal_sleep():
    """Eternal Sleep: eyelids closing from above and below, dark between their lashes."""
    img = Image.new('RGBA', (SW, SH), EMPTY)
    d = ImageDraw.Draw(img)
    for top in (True, False):
        pts = []
        for i in range(33):
            x = i * SW / 32
            curve = math.sin(i / 32 * math.pi) * 26
            y = (SH / 2 - 14 - curve) if top else (SH / 2 + 14 + curve)
            pts.append((x, y))
        edge = (0, -10) if top else (0, SH + 10)
        d.polygon(pts + [(SW, edge[1]), (0, edge[1])], fill=(8, 8, 10, 235))
        for i in range(3, 30, 2):                                                  # lashes
            x, y = pts[i]
            d.line([(x, y), (x + (i - 16) * 0.3, y + (6 if top else -6))], fill=(8, 8, 10, 235), width=2)
    return img.filter(ImageFilter.GaussianBlur(1.5))


SCREENS = {
    'screen_pallor_1': lambda: screen_pallor(1), 'screen_pallor_2': lambda: screen_pallor(2),
    'screen_pallor_3': lambda: screen_pallor(3), 'screen_pallor_4': lambda: screen_pallor(4),
    'screen_pallor_5': lambda: screen_pallor(5),
    'screen_spirit_vision': screen_spirit_vision, 'screen_death_sight': screen_death_sight,
    'screen_behind_the_door': screen_behind_the_door, 'screen_styx_crossing': screen_styx_crossing,
    'screen_eternal_sleep': screen_eternal_sleep,
}


def main(assets, preview=None):
    out = []
    for name, fn in WHEEL.items():
        path = os.path.join(assets, 'textures/gui/ability_menus/pale_emperor', name + '.png')
        os.makedirs(os.path.dirname(path), exist_ok=True)
        fn().save(path)
        out.append(path)
    for name, fn in STATUS.items():
        path = os.path.join(assets, 'textures/gui/pale_emperor', name + '.png')
        os.makedirs(os.path.dirname(path), exist_ok=True)
        s(fn).save(path)
        out.append(path)
    path = os.path.join(assets, 'textures/gui/pale_emperor/legion.png')
    legion_icon().save(path)
    out.append(path)
    path = os.path.join(assets, 'textures/gui/pathway_icons/pale_emperor.png')
    pathway_icon().save(path)
    out.append(path)
    screens = []
    for name, fn in SCREENS.items():
        path = os.path.join(assets, 'textures/gui/pale_emperor', name + '.png')
        fn().save(path)
        screens.append(path)
    if preview:
        cell = 136
        rows = (len(out) + 9) // 10
        sheet = Image.new('RGBA', (cell * 10, cell * rows + 160 * ((len(screens) + 4) // 5)), (40, 44, 42, 255))
        for i, p in enumerate(out):
            im = Image.open(p).convert('RGBA').resize((128, 128), Image.NEAREST)
            sheet.alpha_composite(im, ((i % 10) * cell + 4, (i // 10) * cell + 4))
        backdrop = Image.new('RGBA', (SW, SH), (0, 0, 0, 0))
        bd = ImageDraw.Draw(backdrop)
        for k in range(8):                                                         # a colorful stand-in for the world
            bd.rectangle([k * 32, 0, k * 32 + 31, SH], fill=((60, 140, 220), (90, 180, 70), (220, 180, 60),
                                                             (200, 80, 60), (120, 90, 200), (60, 200, 190),
                                                             (230, 230, 230), (40, 40, 40))[k] + (255,))
        for i, p in enumerate(screens):
            im = backdrop.copy()
            im.alpha_composite(Image.open(p).convert('RGBA'))
            sheet.alpha_composite(im, ((i % 5) * (SW + 16) + 4, cell * rows + (i // 5) * 160))
        sheet.save(preview)
    return [os.path.relpath(p, assets) for p in out + screens]


if __name__ == '__main__':
    for p in main(sys.argv[1], sys.argv[2] if len(sys.argv) > 2 else None):
        print(p)
