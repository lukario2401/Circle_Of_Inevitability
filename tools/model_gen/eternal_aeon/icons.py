"""16x16 pixel-art icons for the Eternal Aeon: every wheel entry (textures/gui/eternal_aeon/), the six Fate Fragment
slots (textures/gui/eternal_aeon/fragment_<kind>.png) and the HUD pathway icon (textures/gui/pathway_icons/).

python3 icons.py <assets/circle_of_inevitability dir> [preview.png]

Each icon is drawn from a few shapes on a 16x16 grid, then given a dark outline (the Canvas of ../dark_angel/icons.py).
To add an icon (a new Contract creature, a new wheel entry): add a function to ICONS that draws on the canvas and run
the script again. The file name is the function's name.
"""
import math
import os
import sys

from PIL import Image

OUTLINE = (16, 13, 20, 255)
THORN = (40, 32, 48, 255)
THORN_L = (84, 74, 96, 255)
SLATE = (140, 147, 168, 255)
SLATE_L = (206, 212, 230, 255)
SLATE_D = (88, 94, 114, 255)
CRIMSON = (194, 50, 75, 255)
CRIMSON_L = (255, 110, 130, 255)
AMBER = (168, 145, 107, 255)
GOLD = (232, 196, 96, 255)
GREEN = (96, 168, 80, 255)
PAPER = (232, 222, 196, 255)
SEPIA = (176, 140, 98, 255)
BONE = (230, 224, 210, 255)
WHITE = (250, 250, 255, 255)
HIDE = (150, 104, 64, 255)
SILVER = (190, 196, 212, 255)
BLACK = (20, 18, 24, 255)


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

    def thorn_ring(self, cx, cy, r, c, tips=None):
        """A ring with thorns: every other point outward gets a spike."""
        self.ring(cx, cy, r, c)
        for k in range(8):
            a = math.tau * k / 8 + 0.3
            self.set(round(cx + math.cos(a) * (r + 1.2)), round(cy + math.sin(a) * (r + 1.2)), tips or c)

    def sigil(self, cx, cy, c, hi=None):
        """The black thorn sigil, 7 wide: a small thorn ring, a thorn down through it, three fanning above."""
        self.ring(cx, cy, 2.4, c)
        self.line(cx, cy - 3, cx, cy + 4, c)
        self.set(cx - 2, cy - 4, c)
        self.set(cx + 2, cy - 4, c)
        self.set(cx, cy - 5, hi or c)

    def tulip(self, x, y, c=CRIMSON, hi=CRIMSON_L):
        """A tulip 5 wide, 8 tall, top-left at x, y."""
        self.set(x, y, c)
        self.set(x + 2, y, c)
        self.set(x + 4, y, c)
        self.rect(x, y + 1, x + 4, y + 3, c)
        self.set(x + 2, y + 1, hi)
        self.line(x + 2, y + 4, x + 2, y + 8, GREEN)
        self.set(x + 1, y + 6, GREEN)

    def arrow_loop(self, cx, cy, r, c):
        for k in range(14):
            a = math.radians(-60 + 300 * k / 13)
            self.set(round(cx + math.cos(a) * r), round(cy + math.sin(a) * r), c)
        a = math.radians(-60)
        x, y = round(cx + math.cos(a) * r), round(cy + math.sin(a) * r)
        self.rect(x - 1, y - 1, x + 1, y - 1, c)
        self.set(x + 1, y, c)

    def shard(self, x, y, c, hi):
        """A crystal shard 3 wide, 8 tall."""
        self.set(x + 1, y, c)
        self.rect(x, y + 1, x + 2, y + 7, c)
        self.line(x + 1, y + 1, x + 1, y + 5, hi)

    def eye(self, cx, cy, c, pupil):
        self.rect(cx - 3, cy, cx + 3, cy, c)
        self.rect(cx - 2, cy - 1, cx + 2, cy + 1, c)
        self.set(cx, cy, pupil)

    def book(self, x, y, cover, page):
        """An open book 12 wide, 7 tall."""
        self.rect(x, y + 1, x + 11, y + 6, cover)
        self.rect(x + 1, y, x + 5, y + 5, page)
        self.rect(x + 6, y, x + 10, y + 5, page)
        for j in (1, 3):
            self.line(x + 2, y + j, x + 4, y + j, SLATE_D)
            self.line(x + 7, y + j, x + 9, y + j, SLATE_D)


def icon(fn):
    c = Canvas()
    fn(c)
    return c.image()


# ---------- key 1: Dance
def summoning_dance(c):
    c.figure(2, 5, SLATE, SLATE_L)
    c.line(2, 4, 1, 2, SLATE)
    c.line(6, 4, 7, 2, SLATE)
    c.disc(11, 4, 2, SLATE_L)
    c.line(11, 6, 8, 9, SLATE_L)
    c.set(13, 7, SLATE_L)
    c.set(14, 9, SLATE)


def borrowed_power(c):
    c.ring(7, 8, 6.6, SLATE_D)
    c.figure(5, 3, SLATE, SLATE_L)
    c.disc(7, 7, 2, SLATE_L)
    c.set(7, 7, WHITE)
    c.line(11, 3, 14, 1, SLATE_L)
    c.line(12, 6, 15, 5, SLATE_L)
    c.line(3, 3, 0, 1, SLATE_L)


def enigmatic_dance(c):
    c.figure(5, 3, THORN_L, CRIMSON)
    c.line(5, 6, 3, 4, THORN_L)
    c.line(9, 6, 11, 4, THORN_L)
    c.sigil(7, 9, CRIMSON, CRIMSON_L)
    c.ring(7, 8, 6.6, SLATE_D)


def wall_of_spirituality(c):
    c.ring(8, 10, 6, SLATE)
    for x in (2, 5, 8, 11, 14):
        c.line(x, 3, x, 9, SLATE_L if x % 2 else SLATE)
    c.figure(6, 4, THORN)


def memory_dance(c):
    c.rect(2, 12, 13, 13, BONE)
    c.disc(4, 11, 1, BONE)
    c.eye(9, 5, SEPIA, BLACK)
    c.ring(9, 5, 4, SEPIA)


def rhythm_step(c):
    c.figure(9, 3, SLATE, SLATE_L)
    for i, x in enumerate((1, 3, 5)):
        c.line(x, 6 + i, x + 2, 6 + i, SLATE_D)
    c.figure(2, 3, (88, 94, 114, 120))


# ---------- key 2: Ritual Spells
def read_luck(c):
    c.ring(8, 4, 4, GOLD)
    c.figure(6, 6, THORN, GOLD)
    c.set(8, 1, WHITE)


def prophecy_spell(c):
    c.figure(1, 5, (96, 128, 80, 255), BLACK)
    c.tulip(10, 3)
    c.set(8, 3, WHITE)
    c.set(8, 1, WHITE)
    c.set(9, 2, WHITE)


def misfortune_gift(c):
    c.rect(3, 6, 12, 14, SLATE_D)
    c.rect(7, 6, 8, 14, CRIMSON)
    c.rect(3, 9, 12, 10, CRIMSON)
    c.set(6, 4, CRIMSON_L)
    c.set(9, 4, CRIMSON_L)
    c.set(7, 5, CRIMSON)
    c.set(8, 5, CRIMSON)
    c.set(13, 2, THORN_L)
    c.set(2, 3, THORN_L)


def animal_hide(c):
    c.rect(3, 4, 12, 9, HIDE)
    for x in (2, 13):
        c.line(x, 6, x, 12, HIDE)
    for x in (4, 11):
        c.line(x, 10, x, 13, HIDE)
    c.set(5, 6, (200, 160, 110, 255))
    c.set(9, 7, (200, 160, 110, 255))


def substitution(c):
    c.figure(1, 4, SLATE, SLATE_L)
    c.figure(10, 4, AMBER, BLACK)
    c.line(6, 7, 9, 7, CRIMSON)
    c.set(8, 6, CRIMSON)
    c.set(8, 8, CRIMSON)
    c.disc(12, 2, 1, (60, 200, 90, 255))


def exorcism(c):
    c.ring(8, 8, 6, WHITE)
    c.line(4, 4, 12, 12, WHITE)
    c.disc(8, 8, 2, SLATE)
    c.set(7, 7, BLACK)
    c.set(9, 7, BLACK)


# ---------- key 3: Contract Book
def sign_a_contract(c):
    c.rect(2, 2, 10, 14, PAPER)
    for y in (4, 6, 8):
        c.line(3, y, 9, y, SLATE_D)
    c.line(3, 11, 7, 11, CRIMSON)
    c.line(14, 1, 9, 11, BONE)
    c.set(9, 12, BLACK)


def annul_a_contract(c):
    c.rect(2, 2, 6, 14, PAPER)
    c.rect(9, 2, 13, 14, PAPER)
    c.line(7, 1, 8, 15, CRIMSON)
    c.line(3, 5, 5, 5, SLATE_D)
    c.line(10, 8, 12, 8, SLATE_D)


def contract(c):
    c.book(2, 4, THORN, PAPER)
    c.sigil(8, 12, CRIMSON)


# ---------- key 4: Endurance
def endure(c):
    c.figure(5, 3, SLATE, SLATE_L)
    c.ring(7, 8, 6, SILVER)
    c.line(0, 4, 2, 6, CRIMSON)
    c.line(15, 4, 13, 6, CRIMSON)


def mental_compression(c):
    c.disc(8, 7, 4, SLATE)
    c.rect(2, 3, 13, 3, THORN_L)
    c.rect(2, 11, 13, 11, THORN_L)
    c.set(8, 7, CRIMSON_L)
    c.set(6, 6, CRIMSON)
    c.set(10, 8, CRIMSON)


def strength_compression(c):
    c.disc(8, 8, 3, SLATE_L)
    c.ring(8, 8, 5, THORN_L)
    for (x, y) in ((1, 1), (14, 1), (1, 14), (14, 14)):
        c.line(x, y, 8 + (x - 8) // 3, 8 + (y - 8) // 3, SLATE_D)
    c.set(8, 8, CRIMSON)


def erupt(c):
    c.disc(8, 9, 2, CRIMSON_L)
    c.ring(8, 9, 5, SLATE_L)
    c.ring(8, 9, 7.5, SLATE)
    for (x, y) in ((8, 1), (2, 4), (14, 4)):
        c.line(8, 9, x, y, CRIMSON)


def mythical_form(c):
    c.figure(5, 5, SILVER, CRIMSON)
    c.rect(1, 3, 3, 5, SILVER)
    c.rect(12, 3, 14, 5, SILVER)
    c.set(2, 4, GOLD)
    c.set(13, 4, SLATE_L)
    c.line(4, 8, 1, 10, SILVER)
    c.line(10, 8, 14, 10, SILVER)


# ---------- key 5: River of Fate
def _river(c, y, col=SLATE_L):
    for x in range(16):
        c.set(x, y + round(math.sin(x / 2.2) * 1.2), col)


def fate_observation(c):
    _river(c, 12)
    _river(c, 14, SLATE)
    c.eye(8, 5, WHITE, CRIMSON)
    c.ring(8, 5, 4, SLATE)


def fate_appropriation(c):
    _river(c, 12)
    c.shard(6, 2, GOLD, WHITE)
    c.line(2, 9, 5, 6, BONE)
    c.line(13, 9, 10, 6, BONE)


def fate_exchange(c):
    c.shard(2, 3, GOLD, WHITE)
    c.shard(11, 5, CRIMSON, CRIMSON_L)
    c.line(5, 2, 10, 2, SLATE_L)
    c.set(10, 1, SLATE_L)
    c.set(10, 3, SLATE_L)
    c.line(6, 14, 11, 14, SLATE_L)
    c.set(6, 13, SLATE_L)
    c.set(6, 15, SLATE_L)


def magnified_fate(c):
    c.ring(6, 6, 4, SILVER)
    c.line(9, 9, 14, 14, THORN_L)
    c.set(5, 5, CRIMSON_L)
    c.line(4, 7, 7, 4, CRIMSON)


def fate_ritual(c):
    c.ring(8, 9, 6, SLATE)
    _river(c, 9, SLATE_L)
    c.tulip(6, 0)


# ---------- key 6: The Circle
def circle_of_self(c):
    c.thorn_ring(8, 9, 6, THORN_L, CRIMSON)
    c.figure(6, 4, SLATE, SLATE_L)


def circle_of_another(c):
    c.thorn_ring(10, 9, 5, THORN_L, CRIMSON)
    c.figure(8, 5, CRIMSON, BLACK)
    c.figure(0, 3, SLATE, SLATE_L)


def circle_of_place(c):
    c.thorn_ring(8, 8, 7, THORN_L, CRIMSON)
    c.ring(8, 8, 3, SLATE)
    for (x, y) in ((8, 3), (4, 11), (12, 11)):
        c.set(x, y, CRIMSON_L)


def close_the_circle(c):
    c.thorn_ring(8, 8, 6, THORN_L)
    c.line(3, 3, 13, 13, CRIMSON)
    c.line(13, 3, 3, 13, CRIMSON)


def present_state(c):
    c.disc(8, 8, 5, SLATE_D)
    c.ring(8, 8, 6, SLATE_L)
    c.line(8, 4, 8, 8, WHITE)
    c.line(8, 8, 11, 8, WHITE)


# ---------- key 7: Past, Present, Future
def reenactment(c):
    c.book(2, 8, (90, 24, 30, 255), PAPER)
    c.line(4, 2, 12, 6, CRIMSON_L)
    c.set(12, 5, CRIMSON_L)
    c.set(11, 7, CRIMSON_L)


def return_to_the_past(c):
    c.figure(9, 3, SLATE, SLATE_L)
    c.figure(1, 3, SEPIA, BLACK)
    c.arrow_loop(7, 13, 2, SEPIA)


def sins_come_due(c):
    c.figure(5, 5, THORN_L, CRIMSON)
    for x in (2, 7, 12):
        c.drop(x, 0, CRIMSON, CRIMSON_L)


def false_cause(c):
    c.rect(2, 2, 13, 13, SEPIA)
    c.rect(3, 3, 12, 12, (210, 180, 140, 255))
    c.figure(5, 4, (90, 66, 44, 255))
    c.line(12, 1, 1, 14, CRIMSON)


def fixed_fate(c):
    for x, col in ((3, GOLD), (8, SLATE_L), (13, CRIMSON)):
        c.line(x, 1, x, 14, col)
        c.set(x, 5, WHITE)
        c.set(x, 10, WHITE)
    c.line(1, 7, 14, 7, SILVER)


def a_new_possibility(c):
    c.rect(1, 2, 3, 13, THORN_L)
    c.rect(12, 2, 14, 13, THORN_L)
    c.line(4, 7, 11, 7, GOLD)
    c.line(9, 5, 11, 7, GOLD)
    c.line(9, 9, 11, 7, GOLD)
    c.set(7, 3, WHITE)


def through_the_river(c):
    _river(c, 11, SLATE)
    _river(c, 13, SLATE_L)
    c.rect(6, 1, 9, 10, (255, 244, 200, 255))
    c.rect(7, 1, 8, 10, WHITE)


def it_is_inevitable(c):
    c.disc(8, 9, 4, BLACK)
    c.thorn_ring(8, 9, 5, CRIMSON, CRIMSON_L)
    for x in (4, 8, 12):
        c.line(x, 1, x, 3, CRIMSON)
    c.line(5, 9, 11, 9, CRIMSON_L)


def the_great_cycle(c):
    c.arrow_loop(8, 8, 6, SLATE_L)
    c.sigil(8, 9, CRIMSON)


def every_suffering(c):
    c.book(2, 9, (90, 24, 30, 255), PAPER)
    for (x, y) in ((3, 1), (8, 0), (13, 2), (5, 5), (11, 5)):
        c.disc(x, y + 1, 1, CRIMSON_L)


# ---------- Fate Fragments in the body slots
def _fragment(col, hi):
    def draw(c):
        c.shard(6, 2, col, hi)
        c.shard(3, 7, col, hi)
        c.shard(10, 6, col, hi)
    return draw


FRAGMENTS = {
    'fragment_fortune': _fragment(GOLD, WHITE),
    'fragment_misfortune': _fragment((120, 48, 44, 255), (190, 100, 90, 255)),
    'fragment_youth': _fragment(GREEN, (190, 240, 170, 255)),
    'fragment_flight': _fragment((150, 180, 220, 255), WHITE),
    'fragment_vigor': _fragment(CRIMSON, CRIMSON_L),
    'fragment_death': _fragment(BLACK, CRIMSON),
}


def pathway(c):
    c.thorn_ring(8, 8, 6, SLATE, CRIMSON)
    c.sigil(8, 8, THORN_L, CRIMSON_L)


ICONS = {f.__name__: f for f in [
    summoning_dance, borrowed_power, enigmatic_dance, wall_of_spirituality, memory_dance, rhythm_step,
    read_luck, prophecy_spell, misfortune_gift, animal_hide, substitution, exorcism,
    sign_a_contract, annul_a_contract, contract,
    endure, mental_compression, strength_compression, erupt, mythical_form,
    fate_observation, fate_appropriation, fate_exchange, magnified_fate, fate_ritual,
    circle_of_self, circle_of_another, circle_of_place, close_the_circle, present_state,
    reenactment, return_to_the_past, sins_come_due, false_cause, fixed_fate, a_new_possibility, through_the_river,
    it_is_inevitable, the_great_cycle, every_suffering,
]}
ICONS.update(FRAGMENTS)


def main(assets, preview=None):
    out = os.path.join(assets, "textures", "gui", "eternal_aeon")
    os.makedirs(out, exist_ok=True)
    images, written = {}, []
    for name, fn in ICONS.items():
        images[name] = icon(fn)
        images[name].save(os.path.join(out, name + ".png"))
        written.append("gui/eternal_aeon/" + name)
    icon(pathway).save(os.path.join(assets, "textures", "gui", "pathway_icons", "eternal_aeon.png"))
    written.append("gui/pathway_icons/eternal_aeon")
    if preview:
        cols = 8
        rows = (len(images) + cols - 1) // cols
        sheet = Image.new("RGBA", (cols * 72, rows * 72), (60, 60, 70, 255))
        for i, img in enumerate(images.values()):
            big = img.resize((64, 64), Image.NEAREST)
            sheet.paste(big, ((i % cols) * 72 + 4, (i // cols) * 72 + 4), big)
        sheet.save(preview)
    return written


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2] if len(sys.argv) > 2 else None)
