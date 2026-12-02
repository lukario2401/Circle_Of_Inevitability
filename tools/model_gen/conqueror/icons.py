"""Wheel icons for the Conqueror (Red Priest) pathway: 32x32, the ability wheel's size.

Run from any directory: python3 tools/model_gen/conqueror/icons.py   (Pillow required)
Writes textures/gui/ability_menus/conqueror/<name>.png, one per wheel entry. The Sequence 4-0 abilities the Red Priest
spear also lends keep their icons in textures/gui/red_priest (tools/model_gen/red_priest/gui.py).

Every icon is a dark disc in its key's ring color with a few flat shapes on it, so it reads at 32 pixels.
TO ADD ONE: write a function that draws on 'd' (a 32x32 ImageDraw), then put (name, key, function) in ICONS.
The name is the wheel entry's icon name (ConquerorWheels: ICON + "name").
"""
import math
from pathlib import Path

from PIL import Image, ImageDraw

ASSETS = Path(__file__).resolve().parents[3] / 'src/main/resources/assets/circle_of_inevitability'
OUT = ASSETS / 'textures/gui/ability_menus/conqueror'

DARK = (24, 12, 12)
CRIMSON, BLOOD, GOLD, EMBER = (200, 26, 40), (110, 10, 20), (230, 178, 72), (255, 130, 50)
FLAME, FLAME_HOT, WHITE_FIRE = (255, 96, 24), (255, 200, 80), (255, 244, 220)
STEEL, STEEL_DARK, STEEL_LIGHT = (150, 154, 166), (80, 84, 96), (214, 218, 228)
POISON, POISON_DARK = (120, 210, 70), (50, 110, 30)
HERB, HERB_DARK, LINEN = (90, 170, 80), (40, 96, 40), (232, 222, 196)
FOG, FOG_DARK = (170, 160, 160), (110, 100, 104)
WOOD = (130, 86, 46)

# The ring color of each key's wheel, so a glance tells the wheels apart.
RING = {1: (120, 96, 60), 2: (210, 80, 20), 3: (150, 40, 90), 4: (120, 124, 140), 5: (150, 20, 30), 6: (70, 110, 170),
        7: (200, 150, 40)}


def flame(d, cx, bottom, w, h, outer=FLAME, inner=FLAME_HOT):
    """A teardrop of fire standing on (cx, bottom)."""
    d.polygon([(cx, bottom - h), (cx + w / 2, bottom - h * .35), (cx + w / 2 - 1, bottom - 2), (cx, bottom),
               (cx - w / 2 + 1, bottom - 2), (cx - w / 2, bottom - h * .35)], fill=outer)
    d.polygon([(cx, bottom - h * .6), (cx + w / 4, bottom - h * .25), (cx, bottom - 1), (cx - w / 4, bottom - h * .25)],
              fill=inner)


def ball(d, cx, cy, r, outer=FLAME, inner=FLAME_HOT, core=None):
    d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=outer)
    d.ellipse([cx - r * .6, cy - r * .6, cx + r * .4, cy + r * .4], fill=inner)
    if core:
        d.ellipse([cx - r * .3, cy - r * .3, cx + r * .1, cy + r * .1], fill=core)


def blade(d, base, tip, width=3, color=STEEL_LIGHT, edge=STEEL):
    d.line([base, tip], fill=edge, width=width)
    d.line([base, tip], fill=color, width=1)


# ------------------------------------------------------------------ key 1: Hunt (Hunter 9, Provoker 8)

def hunters_trap(d):
    d.arc([7, 9, 25, 27], 200, 340, fill=STEEL_LIGHT, width=2)
    for x in range(9, 24, 3):
        d.polygon([(x, 15), (x + 1, 11), (x + 2, 15)], fill=STEEL_LIGHT)
    d.line([(6, 22), (26, 22)], fill=STEEL, width=2)
    d.ellipse([14, 20, 18, 24], fill=STEEL_DARK)


def explosive_charge(d):
    d.rectangle([10, 13, 22, 26], fill=WOOD, outline=(80, 50, 24))
    d.line([(10, 17), (22, 17)], fill=STEEL_DARK)
    d.line([(10, 22), (22, 22)], fill=STEEL_DARK)
    d.line([(16, 13), (19, 8)], fill=(60, 40, 20), width=1)
    flame(d, 20, 8, 5, 6)


def poisoned_edge(d):
    blade(d, (8, 25), (23, 8), 4)
    d.line([(6, 22), (11, 27)], fill=WOOD, width=3)
    for x, y in ((14, 18), (18, 14), (21, 11)):
        d.ellipse([x - 1, y - 1, x + 1, y + 1], fill=POISON)
    d.polygon([(17, 20), (19, 24), (17, 26), (15, 24)], fill=POISON, outline=POISON_DARK)


def field_dressing(d):
    d.ellipse([9, 11, 23, 25], fill=LINEN, outline=(160, 150, 130))
    d.rectangle([14, 13, 18, 23], fill=CRIMSON)
    d.rectangle([11, 16, 21, 20], fill=CRIMSON)
    d.polygon([(20, 6), (26, 9), (22, 12)], fill=HERB, outline=HERB_DARK)
    d.polygon([(8, 7), (12, 5), (12, 10)], fill=HERB, outline=HERB_DARK)


def provocation(d):
    d.polygon([(6, 12), (14, 10), (14, 22), (6, 20)], fill=STEEL)
    d.polygon([(14, 10), (20, 6), (20, 26), (14, 22)], fill=STEEL_LIGHT)
    for i, y in enumerate((9, 16, 23)):
        d.line([(22, y), (27, y + (i - 1) * 2)], fill=CRIMSON, width=2)


def repugnant_aura(d):
    for r, c in ((12, (96, 60, 40)), (8, (130, 50, 36)), (4, CRIMSON)):
        d.ellipse([16 - r, 16 - r, 16 + r, 16 + r], outline=c, width=2)
    d.line([(8, 8), (13, 13)], fill=CRIMSON, width=2)
    d.line([(24, 24), (19, 19)], fill=CRIMSON, width=2)


# ------------------------------------------------------------------ key 2: Pyromancy (Pyromaniac 7)

def fire_ravens(d):
    for cx, cy, s in ((12, 12, 1), (21, 19, .8)):
        d.polygon([(cx - 7 * s, cy - 3 * s), (cx, cy), (cx + 7 * s, cy - 4 * s), (cx + 2 * s, cy + 2 * s),
                   (cx + 4 * s, cy + 6 * s), (cx - 1 * s, cy + 3 * s)], fill=FLAME)
        d.point([(cx + 1, cy)], fill=FLAME_HOT)


def dash(d):
    for i, y in enumerate((10, 16, 22)):
        d.line([(5 + i * 2, y), (17, y)], fill=FLAME if i != 1 else FLAME_HOT, width=2)
    flame(d, 22, 24, 9, 16)


def fireball(d):
    for i in range(4):
        d.line([(5 + i, 26 - i), (12 + i, 19 - i)], fill=(180, 40, 20))
    ball(d, 19, 13, 7)


def compressed_fireball(d):
    for a in range(0, 360, 45):
        r = math.radians(a)
        d.line([(16 + math.cos(r) * 13, 16 + math.sin(r) * 13), (16 + math.cos(r) * 9, 16 + math.sin(r) * 9)],
               fill=FLAME, width=2)
    ball(d, 16, 16, 6, FLAME_HOT, WHITE_FIRE, (255, 255, 255))


def fire_infusion(d):
    d.ellipse([7, 7, 25, 25], fill=(70, 30, 30))
    for x, y in ((12, 13), (19, 12), (15, 20), (21, 19)):
        flame(d, x, y + 3, 4, 6)
    d.line([(4, 28), (10, 22)], fill=STEEL_LIGHT, width=2)


def wall_of_fire(d):
    d.ellipse([5, 14, 27, 27], outline=FLAME, width=2)
    for x in (7, 11, 16, 21, 25):
        flame(d, x, 22 if x in (7, 25) else 26, 4, 9)
    d.ellipse([14, 17, 18, 21], fill=STEEL_DARK)


def blazing_spear(d):
    d.line([(6, 26), (22, 10)], fill=FLAME_HOT, width=3)
    d.line([(6, 26), (22, 10)], fill=WHITE_FIRE, width=1)
    d.polygon([(20, 8), (27, 5), (24, 12)], fill=WHITE_FIRE, outline=FLAME_HOT)
    d.line([(4, 28), (12, 28)], fill=STEEL_DARK, width=2)


def giant_fireball(d):
    ball(d, 16, 16, 11)
    for x, y in ((11, 9), (21, 11), (13, 21)):
        d.ellipse([x - 2, y - 2, x + 2, y + 2], fill=(255, 150, 60))


def fire_enchant(d):
    blade(d, (9, 24), (23, 8), 4, FLAME_HOT, FLAME)
    d.line([(6, 21), (12, 27)], fill=GOLD, width=3)
    flame(d, 23, 14, 5, 7)
    flame(d, 17, 19, 4, 6)


def flame_bomb(d):
    d.ellipse([8, 11, 24, 27], fill=(50, 30, 30), outline=STEEL_DARK)
    d.arc([10, 13, 22, 25], 200, 260, fill=STEEL, width=2)
    d.line([(16, 11), (19, 6)], fill=STEEL_DARK, width=2)
    flame(d, 20, 7, 5, 6)
    d.text((13, 15), "3", fill=FLAME_HOT)


# ------------------------------------------------------------------ key 3: Conspiracy (Conspirer 6, Reaper 5)

def flame_transformation(d):
    d.line([(5, 27), (21, 11)], fill=FLAME, width=4)
    d.polygon([(19, 9), (27, 5), (23, 13)], fill=FLAME_HOT)
    d.ellipse([9, 18, 14, 23], fill=FLAME_HOT)


def misdirection(d):
    d.ellipse([18, 7, 24, 13], fill=FLAME)
    d.polygon([(16, 27), (18, 14), (24, 14), (26, 27)], fill=FLAME)
    d.ellipse([7, 9, 12, 14], outline=FOG, width=1)
    d.polygon([(6, 26), (8, 16), (12, 16), (14, 26)], outline=FOG)


def cull(d):
    d.line([(9, 27), (19, 6)], fill=WOOD, width=2)
    d.arc([6, 3, 28, 22], 200, 330, fill=STEEL_LIGHT, width=3)
    d.point([(25, 14)], fill=CRIMSON)


# ------------------------------------------------------------------ key 4: Iron and Blood (Iron-blooded Knight 4)

def galvanization(d):
    d.polygon([(8, 8), (24, 8), (24, 17), (16, 27), (8, 17)], fill=STEEL, outline=STEEL_LIGHT)
    d.line([(16, 10), (16, 23)], fill=STEEL_DARK, width=2)
    d.line([(10, 14), (22, 14)], fill=STEEL_DARK, width=2)


def iron_charge(d):
    d.polygon([(12, 9), (24, 16), (12, 23)], fill=STEEL_LIGHT, outline=STEEL_DARK)
    for y in (11, 16, 21):
        d.line([(4, y), (10, y)], fill=STEEL, width=2)


# ------------------------------------------------------------------ key 5: War (War Bishop 3)

def fog_of_war(d):
    for x, y, r in ((10, 18, 6), (18, 15, 7), (23, 20, 5), (14, 22, 5)):
        d.ellipse([x - r, y - r, x + r, y + r], fill=FOG)
    d.ellipse([13, 13, 19, 19], fill=FOG_DARK)
    d.point([(15, 15), (17, 15)], fill=CRIMSON)


def war_banner(d):
    d.line([(10, 5), (10, 27)], fill=WOOD, width=2)
    d.polygon([(11, 6), (24, 6), (21, 12), (24, 18), (11, 18)], fill=CRIMSON, outline=BLOOD)
    d.ellipse([15, 9, 19, 14], fill=GOLD)


# ------------------------------------------------------------------ batch 2: Conspirer 6, Reaper 5, Knight 4, Bishop 3

def flame_parry(d):
    blade(d, (9, 24), (23, 10), 3)
    d.line([(7, 22), (12, 27)], fill=WOOD, width=3)
    d.arc([5, 5, 27, 27], 200, 320, fill=FLAME, width=3)
    d.arc([7, 7, 25, 25], 210, 310, fill=FLAME_HOT, width=1)


def weakness_investigation(d):
    d.ellipse([7, 7, 21, 21], outline=STEEL_LIGHT, width=2)
    d.line([(19, 19), (25, 25)], fill=WOOD, width=3)
    d.line([(14, 10), (14, 18)], fill=CRIMSON, width=1)
    d.line([(10, 14), (18, 14)], fill=CRIMSON, width=1)
    d.ellipse([12, 12, 16, 16], outline=CRIMSON)


def splitting_fireball(d):
    ball(d, 12, 12, 5)
    for x, y in ((22, 12), (23, 20), (17, 24), (9, 23)):
        d.line([(13, 13), (x, y)], fill=EMBER, width=1)
        ball(d, x, y, 2)


def remote_bombardment(d):
    for x, y in ((10, 6), (17, 4), (23, 8)):
        d.line([(x, y), (x - 3, y + 8)], fill=FLAME_HOT, width=1)
    ball(d, 16, 16, 4)
    d.ellipse([7, 23, 25, 27], outline=CRIMSON, width=1)
    d.line([(16, 22), (16, 28)], fill=CRIMSON)


def flame_sword(d):
    blue, blue_hot = (110, 170, 255), (220, 240, 255)
    d.ellipse([5, 22, 27, 28], outline=blue, width=1)
    d.ellipse([10, 23, 22, 27], outline=blue_hot, width=1)
    blade(d, (16, 6), (16, 25), 4, blue_hot, blue)
    d.line([(11, 9), (21, 9)], fill=GOLD, width=2)
    d.line([(16, 4), (16, 8)], fill=WOOD, width=2)


def sacrifice_of_war(d):
    d.polygon([(16, 5), (25, 14), (16, 27), (7, 14)], fill=BLOOD, outline=CRIMSON)
    flame(d, 16, 22, 8, 12, CRIMSON, EMBER)
    d.line([(8, 27), (24, 27)], fill=GOLD, width=2)


# ------------------------------------------------------------------ batch 3: Weather Warlock 2, Conqueror 1, Red Priest 0

VIOLET, VIOLET_HOT = (170, 100, 255), (235, 215, 255)
WATER, WATER_LIGHT = (50, 110, 200), (170, 220, 255)


def lightning_tree(d):
    bolt = (235, 240, 255)
    d.line([(16, 4), (14, 11), (17, 17), (15, 27)], fill=bolt, width=2)
    for a, b in (((14, 11), (8, 16)), ((17, 17), (24, 21)), ((15, 8), (21, 12)), ((16, 22), (9, 25))):
        d.line([a, b], fill=(180, 200, 255), width=1)
    d.line([(8, 27), (24, 27)], fill=STEEL_DARK, width=1)


def meteor_shower(d):
    for x, y, r in ((10, 10, 3), (20, 8, 2), (22, 19, 3)):
        d.line([(x - 5, y - 5), (x, y)], fill=EMBER, width=2)
        ball(d, x, y, r)
    d.line([(6, 26), (26, 26)], fill=CRIMSON, width=2)


def tidal_hurricane(d):
    d.arc([5, 9, 27, 31], 180, 330, fill=WATER, width=4)
    d.arc([10, 14, 24, 28], 190, 320, fill=WATER_LIGHT, width=2)
    for y in (6, 9):
        d.arc([7, y - 2, 25, y + 3], 200, 340, fill=FOG, width=1)


def puppets_into_soldiers(d):
    for x in (9, 16, 23):
        d.ellipse([x - 2, 9, x + 2, 13], fill=STEEL_DARK)
        d.rectangle([x - 2, 14, x + 2, 22], fill=STEEL_DARK)
        d.line([(x, 22), (x, 26)], fill=STEEL_DARK)
        d.line([(x + 3, 10), (x + 3, 20)], fill=STEEL_LIGHT)
    d.arc([4, 20, 28, 30], 200, 340, fill=VIOLET, width=2)


def spear_of_destruction(d):
    d.line([(6, 26), (24, 8)], fill=VIOLET, width=3)
    d.polygon([(24, 8), (27, 4), (28, 5), (25, 10)], fill=VIOLET_HOT)
    d.polygon([(22, 6), (28, 4), (26, 10)], fill=VIOLET_HOT)
    for x, y in ((8, 20), (12, 24), (6, 22)):
        d.point((x, y), fill=VIOLET_HOT)


def heaven_piercing_sword(d):
    d.arc([6, 3, 26, 11], 0, 360, fill=VIOLET, width=1)
    d.arc([10, 5, 22, 9], 0, 360, fill=FLAME, width=1)
    blade(d, (16, 9), (16, 27), 4, VIOLET_HOT, VIOLET)
    d.line([(12, 11), (20, 11)], fill=GOLD, width=2)


def self_sacrifice(d):
    d.ellipse([12, 6, 20, 14], fill=VIOLET)
    d.polygon([(10, 27), (12, 15), (20, 15), (22, 27)], fill=VIOLET)
    flame(d, 16, 27, 12, 14, VIOLET, VIOLET_HOT)
    d.polygon([(16, 17), (19, 20), (16, 24), (13, 20)], fill=CRIMSON)


def conquer_the_sealed(d):
    d.rectangle([9, 12, 23, 26], fill=STEEL_DARK, outline=STEEL)
    d.arc([11, 5, 21, 17], 180, 360, fill=STEEL, width=2)
    d.polygon([(9, 9), (12, 4), (16, 8), (20, 4), (23, 9)], fill=GOLD)
    d.ellipse([14, 17, 18, 21], fill=CRIMSON)


ICONS = [
    ('hunters_trap', 1, hunters_trap), ('explosive_charge', 1, explosive_charge), ('poisoned_edge', 1, poisoned_edge),
    ('field_dressing', 1, field_dressing), ('provocation', 1, provocation), ('repugnant_aura', 1, repugnant_aura),
    ('fire_ravens', 2, fire_ravens), ('dash', 2, dash), ('fireball', 2, fireball),
    ('compressed_fireball', 2, compressed_fireball), ('fire_infusion', 2, fire_infusion), ('wall_of_fire', 2, wall_of_fire),
    ('blazing_spear', 2, blazing_spear), ('giant_fireball', 2, giant_fireball), ('fire_enchant', 2, fire_enchant),
    ('flame_bomb', 2, flame_bomb),
    ('flame_transformation', 3, flame_transformation), ('misdirection', 3, misdirection), ('cull', 3, cull),
    ('galvanization', 4, galvanization), ('iron_charge', 4, iron_charge),
    ('fog_of_war', 5, fog_of_war), ('war_banner', 5, war_banner),
    ('flame_parry', 3, flame_parry), ('weakness_investigation', 3, weakness_investigation),
    ('splitting_fireball', 3, splitting_fireball),
    ('remote_bombardment', 4, remote_bombardment), ('flame_sword', 4, flame_sword),
    ('sacrifice_of_war', 5, sacrifice_of_war),
    ('lightning_tree', 6, lightning_tree), ('meteor_shower', 6, meteor_shower), ('tidal_hurricane', 6, tidal_hurricane),
    ('puppets_into_soldiers', 7, puppets_into_soldiers), ('spear_of_destruction', 7, spear_of_destruction),
    ('heaven_piercing_sword', 7, heaven_piercing_sword), ('self_sacrifice', 7, self_sacrifice),
    ('conquer_the_sealed', 7, conquer_the_sealed),
]


def icon(key, draw):
    img = Image.new('RGBA', (32, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.ellipse([1, 1, 30, 30], fill=DARK, outline=RING[key], width=2)
    draw(d)
    # keep everything inside the disc
    mask = Image.new('L', (32, 32), 0)
    ImageDraw.Draw(mask).ellipse([1, 1, 30, 30], fill=255)
    clipped = Image.new('RGBA', (32, 32), (0, 0, 0, 0))
    clipped.paste(img, (0, 0), mask)
    ImageDraw.Draw(clipped).ellipse([1, 1, 30, 30], outline=RING[key], width=2)
    return clipped


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    for name, key, draw in ICONS:
        icon(key, draw).save(OUT / f'{name}.png')
    print('wrote', len(ICONS), 'icons to', OUT)


if __name__ == '__main__':
    main()
