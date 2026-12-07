"""16x16 pixel-art wheel icons for the Dark Angel (textures/gui/dark_angel/) and its HUD pathway icon.

python3 icons.py <assets/circle_of_inevitability dir> [preview.png]

Each icon is drawn from a few shapes on a 16x16 grid, then given a dark outline. To add an ability icon, add a
function to ICONS that draws on the canvas (see the helpers below) and run the script again.
"""
import math
import os
import sys

from PIL import Image

OUTLINE = (20, 8, 24, 255)
SHADOW = (40, 22, 52, 255)
SHADOW_L = (90, 52, 120, 255)
VIOLET = (150, 100, 200, 255)
PALE = (210, 196, 236, 255)
RED = (176, 24, 44, 255)
RED_L = (232, 72, 90, 255)
SIN = (110, 10, 24, 255)
ROT = (96, 112, 40, 255)
ROT_L = (156, 172, 70, 255)
BONE = (230, 224, 210, 255)
STEEL = (170, 170, 186, 255)
GOLD = (220, 180, 90, 255)


class Canvas:
    def __init__(self):
        self.px = {}

    def set(self, x, y, c):
        if 0 <= x < 16 and 0 <= y < 16:
            self.px[(x, y)] = c

    def rect(self, x0, y0, x1, y1, c):
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                self.set(x, y, c)

    def disc(self, cx, cy, r, c):
        for y in range(16):
            for x in range(16):
                if (x - cx) ** 2 + (y - cy) ** 2 <= r * r + 0.3:
                    self.set(x, y, c)

    def ring(self, cx, cy, r, c, width=1.0):
        for y in range(16):
            for x in range(16):
                d = math.hypot(x - cx, y - cy)
                if r - width <= d <= r + 0.4:
                    self.set(x, y, c)

    def line(self, x0, y0, x1, y1, c):
        steps = max(abs(x1 - x0), abs(y1 - y0), 1)
        for i in range(steps + 1):
            self.set(round(x0 + (x1 - x0) * i / steps), round(y0 + (y1 - y0) * i / steps), c)

    def figure(self, x, y, c, hi=None):
        """A standing person, 5 wide and 10 tall, top-left at x, y."""
        self.rect(x + 1, y, x + 3, y + 2, c)            # head
        self.rect(x, y + 3, x + 4, y + 6, c)            # body
        self.rect(x + 1, y + 7, x + 1, y + 9, c)        # legs
        self.rect(x + 3, y + 7, x + 3, y + 9, c)
        if hi:
            self.set(x + 1, y + 1, hi)
            self.set(x + 3, y + 1, hi)

    def mouth(self, x, y, c, teeth=BONE):
        """Profane lips, 7 wide."""
        self.rect(x + 1, y, x + 5, y, c)
        self.rect(x, y + 1, x + 6, y + 2, c)
        self.rect(x + 1, y + 3, x + 5, y + 3, c)
        for i in (1, 3, 5):
            self.set(x + i, y + 1, teeth)

    def drop(self, x, y, c, hi=None):
        self.set(x + 1, y, c)
        self.rect(x, y + 1, x + 2, y + 3, c)
        self.set(x + 1, y + 4, c)
        if hi:
            self.set(x, y + 1, hi)

    def wing(self, x, y, c, flip=False):
        rows = ["XXXX..", ".XXXXX", "..XXXX", "...XXX", "....XX"]
        for j, row in enumerate(rows):
            for i, ch in enumerate(row):
                if ch == 'X':
                    self.set(x + (5 - i if flip else i), y + j, c)

    def chain(self, x0, y0, x1, y1, c):
        steps = max(abs(x1 - x0), abs(y1 - y0), 1)
        for i in range(0, steps + 1, 2):
            self.set(round(x0 + (x1 - x0) * i / steps), round(y0 + (y1 - y0) * i / steps), c)

    def image(self):
        img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        for (x, y), c in self.px.items():
            img.putpixel((x, y), c)
        out = img.copy()
        for y in range(16):
            for x in range(16):
                if img.getpixel((x, y))[3] == 0:
                    for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                        nx, ny = x + dx, y + dy
                        if 0 <= nx < 16 and 0 <= ny < 16 and img.getpixel((nx, ny))[3] > 0:
                            out.putpixel((x, y), OUTLINE)
                            break
        return out


def icon(fn):
    c = Canvas()
    fn(c)
    return c.image()


# ---------- key 1: Profane Language
def word_of_binding(c):
    c.mouth(1, 2, RED)
    c.chain(8, 5, 14, 13, STEEL)
    c.chain(14, 5, 8, 13, STEEL)
    c.ring(11, 9, 3, RED_L)


def word_of_rot(c):
    c.mouth(1, 1, RED)
    c.rect(8, 7, 13, 13, STEEL)          # a breastplate...
    c.rect(9, 9, 10, 11, ROT)            # ...rotting
    c.set(12, 8, ROT_L)
    c.set(11, 12, ROT_L)


def word_of_silence(c):
    c.mouth(4, 6, RED)
    c.ring(7, 8, 6, RED_L)
    c.line(3, 3, 12, 13, RED_L)


def word_of_forgetting(c):
    c.disc(8, 7, 5, SHADOW_L)
    c.ring(8, 7, 3, VIOLET)
    c.set(8, 7, PALE)
    c.mouth(5, 12, RED)


def profane_sermon(c):
    c.mouth(0, 6, RED)
    for i, (x, y) in enumerate([(9, 3), (11, 6), (13, 9), (9, 9), (11, 12), (14, 4)]):
        c.rect(x, y, x + 1, y + 1, RED_L if i % 2 else RED)


def speak_my_name(c):
    c.figure(5, 5, SHADOW_L, PALE)
    c.ring(7, 3, 3, GOLD)
    c.set(7, 1, RED_L)


# ---------- key 2: Shadow
def shadow_step(c):
    c.figure(1, 3, SHADOW)
    c.figure(10, 3, SHADOW_L, PALE)
    c.line(5, 14, 11, 14, VIOLET)


def shadow_servant(c):
    c.figure(1, 4, SHADOW_L, PALE)
    c.figure(9, 3, SHADOW, RED_L)
    c.line(4, 14, 10, 14, VIOLET)


def shadow_theft(c):
    c.figure(2, 2, STEEL, OUTLINE)
    c.rect(7, 12, 14, 13, SHADOW)
    c.line(6, 12, 14, 9, VIOLET)
    c.set(14, 9, PALE)


def enter_the_shadow_world(c):
    c.rect(4, 2, 11, 14, SHADOW)
    c.rect(5, 3, 10, 13, SHADOW_L)
    c.figure(5, 4, SHADOW, VIOLET)


def shadow_of_the_sun(c):
    c.disc(8, 8, 5, SHADOW)
    c.ring(8, 8, 7, GOLD)
    for x, y in ((8, 0), (0, 8), (15, 8), (8, 15)):
        c.set(x, y, GOLD)
    c.set(8, 8, VIOLET)


# ---------- key 3: Degeneration
def rebellious_flesh(c):
    c.disc(8, 8, 5, (170, 80, 90, 255))
    c.rect(6, 6, 7, 7, ROT)
    c.rect(9, 9, 11, 10, SIN)
    c.drop(11, 1, RED, RED_L)


def turncoat_servants(c):
    c.figure(1, 4, STEEL, OUTLINE)
    c.rect(9, 7, 14, 10, ROT)            # a beast...
    c.rect(13, 5, 15, 7, ROT)
    c.set(14, 6, RED_L)                  # ...with red eyes, turned on its master
    c.line(8, 8, 5, 8, RED_L)


def traitor_weapon(c):
    c.line(3, 12, 12, 3, STEEL)
    c.line(4, 12, 13, 3, STEEL)
    c.rect(2, 11, 4, 13, GOLD)
    c.line(13, 3, 9, 12, ROT_L)          # it bends back


def backlash(c):
    c.ring(8, 8, 6, ROT)
    c.line(3, 8, 12, 8, RED_L)
    c.line(3, 8, 6, 5, RED_L)
    c.line(3, 8, 6, 11, RED_L)


def mass_degeneration(c):
    c.disc(8, 8, 6, ROT)
    c.ring(8, 8, 6, ROT_L)
    c.ring(8, 8, 3, SIN)
    c.set(8, 8, RED_L)


# ---------- key 4: Sin and Sacrifice
def bear_the_sin(c):
    c.figure(0, 4, SHADOW_L, PALE)
    c.figure(11, 4, STEEL, OUTLINE)
    c.chain(5, 8, 11, 8, SIN)
    c.drop(7, 0, RED, RED_L)


def blood_sacrifice(c):
    c.drop(6, 1, RED, RED_L)
    c.drop(2, 6, SIN)
    c.drop(10, 7, SIN)
    c.rect(2, 13, 13, 14, GOLD)


def scapegoat(c):
    c.rect(3, 6, 12, 10, BONE)           # a goat...
    c.rect(11, 3, 14, 6, BONE)
    c.set(11, 2, SHADOW_L)
    c.set(14, 2, SHADOW_L)
    c.rect(4, 11, 4, 13, BONE)
    c.rect(10, 11, 10, 13, BONE)
    c.ring(8, 8, 2, RED)                 # ...marked


def sin_returned(c):
    c.disc(8, 8, 3, SIN)
    for a in range(8):
        ang = a * math.pi / 4
        c.line(8 + round(4 * math.cos(ang)), 8 + round(4 * math.sin(ang)),
               8 + round(7 * math.cos(ang)), 8 + round(7 * math.sin(ang)), RED_L)


def sacrifice_for_hope(c):
    c.figure(5, 5, SHADOW_L, PALE)
    c.wing(0, 4, PALE)
    c.wing(10, 4, PALE, flip=True)
    c.drop(7, 0, RED, RED_L)


# ---------- key 5: Depraved Dependents
def release_dependent(c):
    c.disc(5, 5, 3, PALE)
    c.set(4, 4, SHADOW)
    c.set(6, 4, SHADOW)
    c.figure(9, 5, SHADOW, RED_L)
    c.line(7, 7, 9, 9, VIOLET)


def command(c):
    c.figure(1, 5, SHADOW, RED_L)
    c.figure(6, 5, SHADOW, RED_L)
    c.line(11, 8, 15, 8, RED_L)
    c.line(13, 6, 15, 8, RED_L)
    c.line(13, 10, 15, 8, RED_L)


def devour_dependent(c):
    c.mouth(1, 6, SIN, BONE)
    c.figure(10, 4, SHADOW, RED_L)


def recall(c):
    c.figure(5, 5, SHADOW_L, PALE)
    for x, y in ((1, 2), (13, 2), (1, 12), (13, 12)):
        c.disc(x + 1, y + 1, 1, PALE)
    c.line(3, 4, 5, 6, VIOLET)
    c.line(12, 4, 10, 6, VIOLET)


def release_all(c):
    for x, y in ((0, 6), (5, 2), (10, 6), (5, 8)):
        c.figure(x, y, SHADOW, RED_L)


# ---------- key 6: Ocean of Darkness
def sea_of_darkness(c):
    c.rect(0, 8, 15, 15, SHADOW)
    for x in range(0, 16, 4):
        c.rect(x, 7, x + 2, 7, SHADOW_L)
    c.set(5, 11, VIOLET)
    c.set(11, 13, VIOLET)
    c.line(8, 1, 8, 6, STEEL)            # an arrow sinking in
    c.set(7, 2, STEEL)
    c.set(9, 2, STEEL)


def drowning_dark(c):
    c.rect(0, 6, 15, 15, SHADOW)
    c.figure(5, 2, STEEL, OUTLINE)
    c.rect(2, 4, 3, 5, PALE)
    c.set(12, 3, PALE)


def return_the_swallowed(c):
    c.rect(0, 11, 15, 15, SHADOW)
    for x in (3, 8, 13):
        c.line(x, 10, x - 2, 2, VIOLET)
        c.set(x - 2, 2, PALE)


# ---------- key 7: Fallen Angel
def dark_angel_form(c):
    c.wing(0, 3, SHADOW)
    c.wing(10, 3, SHADOW, flip=True)
    c.figure(5, 4, SHADOW_L, RED_L)
    c.ring(7, 1, 2, VIOLET)


def awaken_depravity(c):
    c.disc(8, 8, 3, RED)
    c.set(8, 8, OUTLINE)
    for a in range(6):
        ang = a * math.pi / 3
        c.line(8 + round(4 * math.cos(ang)), 8 + round(4 * math.sin(ang)),
               8 + round(7 * math.cos(ang)), 8 + round(7 * math.sin(ang)), SIN)
    c.ring(8, 8, 7, VIOLET)


def monsters_of_darkness(c):
    c.rect(2, 4, 13, 13, SHADOW)
    c.rect(4, 2, 11, 4, SHADOW)
    c.set(5, 7, RED_L)
    c.set(10, 7, RED_L)
    c.rect(5, 10, 10, 10, BONE)
    c.set(6, 11, BONE)
    c.set(9, 11, BONE)


def divine_grazing(c):
    c.figure(1, 4, STEEL, OUTLINE)
    c.disc(12, 5, 2, PALE)
    c.line(6, 7, 10, 5, PALE)
    c.wing(9, 10, SHADOW_L)


def grazed_power(c):
    c.disc(8, 8, 4, PALE)
    c.ring(8, 8, 6, VIOLET)
    c.set(8, 8, RED_L)
    c.set(7, 7, BONE)


def pathway(c):
    c.wing(0, 3, SHADOW_L)
    c.wing(10, 3, SHADOW_L, flip=True)
    c.figure(5, 4, SHADOW, VIOLET)
    c.ring(7, 2, 2, RED)


ICONS = {f.__name__: f for f in [
    word_of_binding, word_of_rot, word_of_silence, word_of_forgetting, profane_sermon, speak_my_name,
    shadow_step, shadow_servant, shadow_theft, enter_the_shadow_world, shadow_of_the_sun,
    rebellious_flesh, turncoat_servants, traitor_weapon, backlash, mass_degeneration,
    bear_the_sin, blood_sacrifice, scapegoat, sin_returned, sacrifice_for_hope,
    release_dependent, command, devour_dependent, recall, release_all,
    sea_of_darkness, drowning_dark, return_the_swallowed,
    dark_angel_form, awaken_depravity, monsters_of_darkness, divine_grazing, grazed_power,
]}


def main():
    assets = sys.argv[1]
    out = os.path.join(assets, "textures", "gui", "dark_angel")
    os.makedirs(out, exist_ok=True)
    images = {}
    for name, fn in ICONS.items():
        images[name] = icon(fn)
        images[name].save(os.path.join(out, name + ".png"))
    icon(pathway).save(os.path.join(assets, "textures", "gui", "pathway_icons", "dark_angel.png"))
    if len(sys.argv) > 2:
        cols = 8
        rows = (len(images) + cols - 1) // cols
        sheet = Image.new("RGBA", (cols * 18 * 4, rows * 18 * 4), (60, 60, 70, 255))
        for i, img in enumerate(images.values()):
            sheet.paste(img.resize((64, 64), Image.NEAREST), ((i % cols) * 72 + 4, (i // cols) * 72 + 4), img.resize((64, 64), Image.NEAREST))
        sheet.save(sys.argv[2])


if __name__ == "__main__":
    main()
