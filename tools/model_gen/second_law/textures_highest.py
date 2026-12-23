"""The materials and plates of the models of keys 6 and 7 (models_highest.py), on top of textures.py, whose colours and helpers
they use. Swollen blue for the Left Hand, greenish black for Certain Death, dark yellow for Sure Hit, pale water for time, rust
and dust for decay, an old bruise for the sky of Ragnarok.
"""
import math

import numpy as np

import textures as base
from kit import art, material, plate, text
from textures import BRUISE, BRUISE_DARK, DUST, DUST_DARK, DUST_LIGHT, GREEN, GREEN_DARK, RUST, RUST_DARK, RUST_LIGHT, grid, mix, noise, ring_field, solid

Ink, blur, edge, flat, glow, metal, picture, ramp, soft_noise, stack = (
    getattr(art, n) for n in ('Ink', 'blur', 'edge', 'flat', 'glow', 'metal', 'picture', 'ramp', 'soft_noise', 'stack'))

DEATH, DEATH_LIGHT, DEATH_PALE = '16301F', '3E7C58', 'A8E8BE'
SURE, SURE_DARK, SURE_LIGHT = 'B8901F', '6B4E0C', 'FFE28A'
WATER, WATER_DARK, WATER_LIGHT = 'BFD8DC', '6F929B', 'F4FDFF'
FLESH, FLESH_DARK, FLESH_LIGHT = '5F77B4', '2F3D6B', 'BFD0F2'


def endless(w, h, scale, seed):
    """Smooth noise that goes on both ways without a seam."""
    n = soft_noise(w, h, scale, seed, True)[:h // 2]
    return np.vstack([n, n[::-1]])


# ------------------------------------------------------------------ materials

@material
def death_core(seed):
    return solid(noise(5, seed), '020504', '07110B', DEATH)


@material
def death_light(seed):
    return solid(noise(5, seed), DEATH_LIGHT, '6FBF8E', DEATH_PALE)


@material
def sure_core(seed):
    return solid(noise(5, seed), 'CFA02E', 'F0CC5C', 'FFF0B8')


@material
def sure(seed):
    return solid(noise(6, seed), SURE_DARK, SURE, 'E2BC4A')


@material
def flesh(seed):
    """Of the Left Hand, solid: its arm where nothing shines through."""
    return solid(noise(7, seed) * .8 + .1, FLESH_DARK, FLESH, '93A9DC')


@material
def nail(seed):
    return solid(noise(9, seed) * .5 + (1 - base.V) * .5, '131726', '28304A', '56638C')


@material
def bone_blue(seed):
    """Bones seen through swollen flesh."""
    return solid(noise(6, seed), '141A30', '212B4A', '34416A')


@material
def vein_blue(seed):
    return solid(noise(5, seed), '1B1F45', '2D2F66', '4A4A8E')


@material
def water(seed):
    shine = np.exp(-((base.U - .3) / .1) ** 2) * .5
    return solid(noise(8, seed) * .6 + shine, '8FB4BC', WATER, WATER_LIGHT, alpha=.8)


@material
def water_solid(seed):
    return solid(noise(8, seed) * .8 + .1, '86A9B2', WATER, WATER_LIGHT)


@material
def slate(seed):
    return solid(noise(4, seed) * .6 + noise(9, seed) * .4, '2B333B', '46525C', '6D7C86')


@material
def soil(seed):
    return solid(noise(3, seed) * .7 + noise(1.6, seed + 1) * .3, '2A1C10', '4B3420', '6E5133')


@material
def warmth(seed):
    return solid(noise(5, seed), 'C4552A', 'F0944A', 'FFE0A6')


@material
def horn(seed):
    y, x = np.mgrid[0:base.CELL, 0:base.CELL]
    return solid(noise(6, seed) * .6 + (y % 6 == 0) * -.2 + .25, '4A3E2C', '9C8A68', 'E0D3B0')


@material
def bruise_solid(seed):
    return solid(noise(5, seed), '3A3058', '6E4A82', 'A8708E')


# ------------------------------------------------------------------ plates: the Left Hand

def vein_net(w, h, seed, cells=5.0):
    """Thin branching lines, 0..1, that go on sideways."""
    a = np.abs(soft_noise(w, h, w / cells, seed, True) - .5)
    b = np.abs(soft_noise(w, h, w / cells / 2, seed + 1, True) - .5)
    return np.maximum(np.clip(1 - a / .035, 0, 1), np.clip(1 - b / .03, 0, 1) * .6)


@plate
def flesh_skin():
    """Swollen, blue, half clear: lit from its top, wet, with veins under it."""
    w, h = 64, 64
    u, v = grid(w, h)
    n = soft_noise(w, h, 9, 201, True)
    c = ramp(.62 - v * .3 + (n - .5) * .55, FLESH_DARK, '4B61A0', '7A92CE', 'A9BEEC')
    c = mix(c, art.rgb('8E6FA8'), np.clip((soft_noise(w, h, 14, 203, True) - .6) * 4, 0, 1) * .5)
    veins = vein_net(w, h, 205)
    c = mix(c, art.rgb('23265A'), veins * .7)
    wet = np.exp(-(((u - .2) / .05) ** 2)) * (.35 + .65 * (soft_noise(w, h, 6, 207) > .45)) + np.exp(-(((u - .72) / .035) ** 2)) * .5
    c = mix(c, art.rgb('EEF5FF'), np.clip(wet, 0, 1) * .7)
    return picture(c, .56 + veins * .28 + wet * .3)


@plate
def palm_lines():
    """The lines of a palm, deep and dark, on the skin."""
    i = Ink(64, units=(32, 32))
    i.curve([(8, 11), (14, 15), (21, 14.5), (27, 10)], lambda t: 1.5 - .8 * abs(t - .5))
    i.curve([(6, 16), (13, 19.4), (20, 20), (26, 18.4)], lambda t: 1.4 - .8 * abs(t - .5))
    i.curve([(9, 11.5), (12, 19), (13, 25), (11.4, 30)], lambda t: 1.6 - .7 * t)
    i.curve([(18, 8), (17.4, 18), (18.6, 28)], .7)
    return stack(flat(blur(i.mask, 1.4), '1B2148', .5), flat(i.mask, '171B3E', .9))


@plate
def halo():
    """What stands behind it: rings that have been pulled out of round, like the skin of something looked at through water."""
    size = 160
    r, a = ring_field(size)
    n = soft_noise(size, size, 22, 211) - .5
    q = r + n * .1 + .015 * np.sin(a * 9 + 3 * np.sin(a * 2))
    out = np.zeros((size, size))
    for at, wide, power in ((.9, .014, .5), (.76, .04, .34), (.6, .012, .42), (.45, .03, .28)):
        out = np.maximum(out, np.exp(-((q - at) / wide) ** 2) * power)
    rays = np.clip(np.sin(a * 24 + n * 8), 0, 1) ** 3 * np.clip((q - .42) / .3, 0, 1) * np.clip((.98 - q) / .2, 0, 1) * .6
    haze = np.clip(1 - q, 0, 1) ** .7 * .32 * (q > .12)
    m = np.maximum(np.maximum(out, rays), haze) * (q < .98)
    return picture(ramp(out + rays * .6, BRUISE_DARK, '2C3A6E', '5C76BE', '9DB4EE'), m)


@plate
def hand_print():
    """The print of that hand, on whoever it holds."""
    size = 64
    i = Ink(size, units=(32, 32))
    i.blob([(10, 19), (11, 14.4), (16, 13), (21.4, 14.6), (22, 20), (19.4, 26), (16, 27.6), (12, 25.6)])
    for (x0, y0), (x1, y1), w in (((11.4, 15.5), (7.4, 6.6), 3.4), ((14.4, 13.8), (12.6, 3.2), 3.6), ((17.8, 13.8), (18.8, 3), 3.6), ((20.8, 15.2), (24.6, 6.4), 3.3), ((21.2, 21.6), (28, 16.4), 3.6)):
        i.line([(x0, y0), (x1, y1)], w)
        i.oval(x1, y1, w * .56)
    n = soft_noise(size, size, 5, 213)
    m = i.mask
    inner = blur(m, 3)
    c = ramp(1.25 - inner * 1.1 + (n - .5) * .4, BRUISE_DARK, '3D4F90', '8FA6E4', 'E6EEFF')
    return stack(glow(m, 2.5, '6F8AE0', .45), picture(c, m * (.55 + .4 * (n > .35))))


# ------------------------------------------------------------------ plates: Certain Death

@plate
def death_skin():
    """Round the black: strands of dark green running along it. It goes on both ways without a seam."""
    w, h = 48, 128
    u, v = grid(w, h)
    n = endless(w, h, 8, 221)
    s = np.sin(((u * 2 + v + n * .35) % 1) * math.tau * 2) * .55 + np.sin(((u * 5 + v * 2 + n * .5) % 1) * math.tau) * .45
    m = np.clip(s * .8 + n * .5 - .1, 0, 1)
    thin = np.exp(-((((u * 2 + v + n * .35) * 2 % 1) - .25) / .05) ** 2)
    return picture(ramp(m * .7 + thin * .45, '050B08', DEATH, '265238', DEATH_LIGHT, 'B0E8C4'), np.clip(m * 1.3 + thin * .5, 0, .94))


@plate
def death_wisp():
    """The ragged outside of it: smoke that is torn along."""
    w, h = 48, 128
    u, v = grid(w, h)
    n = endless(w, h, 9, 223)
    f = np.sin(((u * 3 + v * 2 + n * .5) % 1) * math.tau)
    m = np.clip(f * .8 + n * .7 - .62, 0, 1)
    return picture(ramp(m, '040806', DEATH, '2F6446'), np.clip(m * 1.5, 0, .7))


@plate
def death_chevron():
    """Points the way it will come."""
    i = Ink(48, units=(32, 32))
    i.line([(4, 25), (16, 9), (28, 25)], 5.6)
    j = Ink(48, units=(32, 32)).line([(4.6, 24.6), (16, 9.4), (27.4, 24.6)], 2.6)
    return stack(edge(i.mask, '050A07', 1, 2), flat(i.mask, DEATH), flat(j.mask, DEATH_PALE))


@plate
def death_floor():
    """The ground it will pass over: a band of dead ground with bright, sharp borders and chevrons down its middle."""
    w, h = 64, 128
    u, v = grid(w, h)
    n = endless(w, h, 6, 225)
    a = np.abs(u - .5) * 2
    ragged = .84 + (n - .5) * .1
    i = Ink(w, h, (32, 64), 4)
    for y in (14, 35, 56):
        i.line([(9, y + 4), (16, y - 5), (23, y + 4)], 2.6)
    inside = np.clip((ragged - a) / .06, 0, 1)
    rim = np.exp(-((a - ragged) / .06) ** 2)
    c = ramp(n * .7 + rim, '060C08', DEATH, '234A33')
    c = mix(c, art.rgb('A8E8BE'), np.clip(rim * 1.1 - .1, 0, 1) * .9)
    c = mix(c, art.rgb('8FD8AA'), i.mask * .85)
    return picture(c, np.maximum(inside * (.42 + .2 * n), np.maximum(rim * .95, i.mask * .9)))


@plate
def death_star():
    """Where something has just died: everything round the place is black, in long splinters."""
    size = 128
    i = Ink(size, units=(64, 64))
    rnd = np.random.RandomState(31)
    for k in range(26):
        t, long = math.tau * k / 26 + rnd.rand() * .16, 15 + rnd.rand() * 16
        s = .09 + rnd.rand() * .05
        i.poly([(32 + 8 * math.cos(t - s * 2), 32 + 8 * math.sin(t - s * 2)), (32 + long * math.cos(t), 32 + long * math.sin(t)), (32 + 8 * math.cos(t + s * 2), 32 + 8 * math.sin(t + s * 2))])
    i.oval(32, 32, 11)
    r, _ = ring_field(size)
    n = soft_noise(size, size, 6, 227)
    return stack(edge(i.mask, '4B9268', .85), picture(ramp(n * .5 + r * .8, '020403', '0B1810', '1F4630'), i.mask * .96))


@plate
def veins_dead():
    """Black veins that creep over a body."""
    i = Ink(64, units=(64, 64))
    rnd = np.random.RandomState(17)

    def grow(x, y, a, width, left, deep):
        pts = [(x, y)]
        for _ in range(4):
            a += (rnd.rand() - .5) * .8
            x, y = x + math.cos(a) * left / 4, y + math.sin(a) * left / 4
            pts.append((x, y))
        i.line(pts, lambda t: width * (1 - .4 * t))
        if deep:
            for s in (-1, 1):
                grow(x, y, a + s * (.35 + rnd.rand() * .5), width * .65, left * .7, deep - 1)
    for k in range(6):
        grow(32, 32, math.tau * k / 6 + .3, 4.6, 12, 2)
    return stack(glow(i.mask, 2.2, '5FC088', .8), picture(np.broadcast_to(art.rgb('07100B'), (64, 64, 3)), i.mask))


@plate
def flame_dead():
    """The flame of a candle that has nearly burned out: greenish, black at its heart."""
    w, h = 32, 48
    out = Ink(w, h, (32, 48)).blob([(16, 1), (19, 12), (26, 26), (25, 40), (16, 46), (7, 40), (6, 27), (12, 15)])
    mid = Ink(w, h, (32, 48)).blob([(16, 12), (21, 26), (21, 38), (16, 43), (11, 38), (11, 27)])
    core = Ink(w, h, (32, 48)).blob([(16, 24), (19, 33), (16, 42), (13, 34)])
    return stack(glow(out.mask, 2, '4FA070', .4), flat(out.mask, DEATH_LIGHT, .85), flat(mid.mask, DEATH_PALE, .95), flat(core.mask, '08120C', .95))


# ------------------------------------------------------------------ plates: Sure Hit

@plate
def sure_skin():
    """Dark yellow light, combed along its way, brightest in its strands. It goes on both ways without a seam."""
    w, h = 48, 128
    u, v = grid(w, h)
    n = endless(w, h, 8, 231)
    s = np.sin(((u * 2 + v + n * .3) % 1) * math.tau * 2) * .5 + np.sin(((u * 6 + v + n * .4) % 1) * math.tau) * .3
    thin = np.exp(-((((u * 2 + v + n * .3) * 2 % 1) - .25) / .06) ** 2)
    m = np.clip(.42 + s * .5 + thin * .4, 0, 1)
    return picture(ramp(m, '4A3505', SURE_DARK, SURE, 'E9C24E', 'FFF3C0'), .22 + .62 * m)


@plate
def sure_star():
    """A four-pointed glint in a ring: it is on the mark."""
    size = 96
    i = Ink(size, units=(64, 64))
    for k in range(4):
        t = math.tau * k / 4
        s = .22
        i.poly([(32 + 8 * math.cos(t - s * 3), 32 + 8 * math.sin(t - s * 3)), (32 + 31 * math.cos(t), 32 + 31 * math.sin(t)), (32 + 8 * math.cos(t + s * 3), 32 + 8 * math.sin(t + s * 3))])
    i.oval(32, 32, 8)
    ring = Ink(size, units=(64, 64)).oval(32, 32, 19, width=3)
    r, _ = ring_field(size)
    return stack(edge(np.maximum(i.mask, ring.mask), '3A2904', .8), flat(ring.mask, SURE), picture(ramp(1.1 - r * 1.3, SURE, 'F2D066', 'FFFBE8'), i.mask))


# ------------------------------------------------------------------ plates: decay

@plate
def rim_dust():
    """The edge of Decline: dust that stands up out of the ground and thins out, flecks of rust in it."""
    w, h = 160, 64
    u, v = grid(w, h)
    n = soft_noise(w, h, 15, 241)
    f = soft_noise(w, h, 4, 242)
    strands = np.clip(np.sin((u * 9 + n * 1.4 + v * .8) * math.tau) * .5 + .5, 0, 1)
    side = np.clip(np.minimum(u, 1 - u) * 6, 0, 1)
    lift = np.clip((v - .04 - (1 - n) * .42) * 1.9, 0, 1) * side
    m = lift * (.5 + .5 * strands)
    c = ramp(.25 + f * .5 + strands * .3 - v * .15, RUST_DARK, '7D5F42', DUST, 'D6CCB4')
    flecks = (f > .74) * (v > .25) * side
    c = mix(c, art.rgb(RUST_LIGHT), flecks * .9)
    line = np.exp(-((v - .965) / .03) ** 2) * side * (.55 + .45 * (soft_noise(w, h, 5, 243) > .4))
    c = mix(c, art.rgb('E39A55'), line)
    return picture(c, np.maximum(np.maximum(m * .88, flecks * lift * .95), line))


@plate
def rust_ground():
    """Ground that has had its time: cracked into plates, rust running out of the cracks."""
    size = 128
    r, a = ring_field(size)
    n, f = soft_noise(size, size, 14, 251), soft_noise(size, size, 4, 252)
    pts = np.random.RandomState(8).rand(34, 2) * 2 - 1
    x, y = r * np.cos(a), r * np.sin(a)
    d = np.sort(np.array([np.hypot(x - p, y - q) for p, q in pts]), 0)
    crack = np.clip(1 - (d[1] - d[0]) / .035, 0, 1)
    near = np.clip(1 - (d[1] - d[0]) / .16, 0, 1)
    fade = np.clip((.98 - r - (n - .5) * .45) * 3, 0, 1)
    c = ramp(f * .7 + n * .3, RUST_DARK, RUST, RUST_LIGHT)
    c = mix(c, art.rgb('1E130B'), crack)
    return picture(c, fade * np.maximum(crack * .95, near * (.35 + .5 * n)))


@plate
def drift():
    """A scarf of dust on the wind."""
    w, h = 96, 32
    u, v = grid(w, h)
    n = soft_noise(w, h, 9, 261)
    mid = .5 + .18 * np.sin(u * 5)
    m = np.exp(-((v - mid) / (.1 + .13 * u)) ** 2) * np.clip(u * 5, 0, 1) * np.clip((1 - u) * 2.2, 0, 1) * np.clip(n * 2 - .3, 0, 1)
    grains = (np.random.RandomState(4).rand(h, w) > .93) * np.exp(-((v - mid) / .3) ** 2)
    c = mix(ramp(n * .8 + .2, DUST_DARK, DUST, 'D8CDB4'), art.rgb(RUST), grains * .8)
    return picture(c, np.maximum(np.clip(m * 1.25, 0, .85), grains * .85))


@plate
def cobweb():
    """A corner of cobweb: spokes from the upper left, sagging threads between them."""
    i = Ink(96, units=(64, 64))
    spokes = [math.radians(d) for d in (2, 20, 39, 57, 74, 88)]
    for k, t in enumerate(spokes):
        i.line([(1, 1), (1 + 62 * math.cos(t) * (1 - .06 * (k % 2)), 1 + 62 * math.sin(t) * (1 - .06 * (k % 2)))], 1.1)
    for r in (11, 20, 29, 39, 50, 58):
        for a, b in zip(spokes, spokes[1:]):
            m = (a + b) / 2
            i.curve([(1 + r * math.cos(a), 1 + r * math.sin(a)), (1 + r * .87 * math.cos(m), 1 + r * .87 * math.sin(m)), (1 + r * math.cos(b), 1 + r * math.sin(b))], .8)
    n = soft_noise(96, 96, 7, 271)
    return stack(flat(np.clip(blur(i.mask, 1.6) * .8, 0, 1), 'B9B4A6', .28), flat(i.mask * (.5 + .5 * n), 'E9E6DA', 1))


@plate
def palm_swirl():
    """What comes near the Withering Palm winds down into nothing here."""
    size = 128
    r, a = ring_field(size)
    n = soft_noise(size, size, 10, 281)
    arm = np.sin(a * 3 - np.log(r + .06) * 5.2 + (n - .5) * 1.6)
    m = np.clip(arm * .9 + .15, 0, 1) * np.clip((.97 - r) * 3.4, 0, 1)
    hole = np.clip((.2 - r) / .06, 0, 1)
    rim = np.exp(-((r - .93) / .025) ** 2) * (n > .38)
    c = ramp(m * .9 - r * .15 + n * .2, '2A241C', DUST_DARK, '8A7F69', 'B5AB97')
    c = mix(mix(c, art.rgb('0C0B0A'), hole), art.rgb('D2B98A'), rim)
    return picture(c, np.maximum(np.maximum(m * .5, hole * .6), rim * .7))


@plate
def rot_burst():
    """Something was here a moment ago: a ring of flakes flying apart."""
    size = 64
    i = Ink(size, units=(64, 64))
    rnd = np.random.RandomState(12)
    for k in range(44):
        t, d, s = rnd.rand() * math.tau, 12 + rnd.rand() ** .7 * 18, 1 + rnd.rand() * 2.6
        x, y = 32 + d * math.cos(t), 32 + d * math.sin(t)
        i.poly([(x + s * math.cos(t + q) * (1 + .5 * (q == 0)), y + s * math.sin(t + q)) for q in (0, 1.9, 3.3, 4.7)])
    r, _ = ring_field(size)
    n = soft_noise(size, size, 5, 283)
    return stack(picture(ramp(n, DUST_DARK, DUST), np.exp(-((r - .4) / .2) ** 2) * .5), edge(i.mask, '2A221A', .8), picture(ramp(n, '7A5A38', DUST, 'EFE6CE'), i.mask))


# ------------------------------------------------------------------ plates: time

@plate
def dial():
    """The face of a clock lying in shallow water: twelve strokes, thin rings, ripples."""
    size = 192
    r, a = ring_field(size)
    new = lambda: Ink(size, units=(192, 192), big=4)
    rings = new().oval(96, 96, 92, width=2.6).oval(96, 96, 72, width=1.4).oval(96, 96, 88, width=1)
    marks = new()
    for k in range(60):
        t = math.tau * k / 60
        a0, a1, w = (74, 86, 4.6) if k % 15 == 0 else (77, 86, 2.8) if k % 5 == 0 else (82, 86, 1.1)
        marks.line([(96 + a0 * math.cos(t), 96 + a0 * math.sin(t)), (96 + a1 * math.cos(t), 96 + a1 * math.sin(t))], w)
    n = soft_noise(size, size, 18, 291)
    ripples = np.clip(np.sin(r * 34 + (n - .5) * 5), 0, 1) ** 6 * np.clip((.72 - r) * 4, 0, 1) * .5
    water = (r < .95) * (.16 + .14 * n)
    c = ramp(.35 + ripples + n * .25, WATER_DARK, WATER, WATER_LIGHT)
    base_ = picture(c, np.maximum(water, ripples * .8))
    return stack(base_, glow(np.maximum(rings.mask, marks.mask), 1.6, '5E8791', .5), flat(rings.mask, 'DDEFF2', .95), flat(marks.mask, 'FBFFFF'))


@plate
def water_wall():
    """Water standing in the air, thin, running down. It goes on sideways without a seam."""
    w, h = 128, 64
    u, v = grid(w, h)
    n = soft_noise(w, h, 9, 295, True)
    runs = np.clip(np.sin((u * 14 + n * .5) * math.tau), 0, 1) ** 2
    m = np.clip(v * 1.2 - .1 + (n - .5) * .5, 0, 1) ** 1.5
    top = np.exp(-((v - .12 - .08 * n) / .035) ** 2) * .5
    return picture(ramp(runs * .6 + n * .3 + top, WATER_DARK, WATER, WATER_LIGHT), np.maximum(m * (.22 + .5 * runs), top))


def medallion(draw, seed):
    """One moment of an event, in a drop's round window."""
    size = 64
    new = lambda: Ink(size, units=(32, 32))
    face, rim = new().oval(16, 16, 14.4), new().oval(16, 16, 14, width=2.4)
    r, _ = ring_field(size)
    n = soft_noise(size, size, 9, seed)
    under = picture(ramp(1 - r * .8 + (n - .5) * .3, '2B4650', '48707B', '6E98A2'), face.mask)
    return stack(under, *draw(new), metal(rim.mask, '4A6B74', '86AAB3', 'D4EAEE', 'FFFFFF', r=1))


@plate
def moment_begin():
    """A seed that has just opened."""
    def draw(new):
        ground = new().blob([(4.6, 23.5), (10, 21.8), (16, 21.2), (22, 21.8), (27.4, 23.5), (22, 28.4), (16, 29.6), (10, 28.4)])
        stem = new().curve([(16, 22.5), (15.4, 17.5), (16.6, 12.5)], 2)
        leaf = new().blob([(16.4, 13.6), (10.6, 12.4), (7.4, 7.6), (13.4, 8)]).blob([(16.6, 12.8), (18.2, 7.2), (24.8, 5.8), (22, 11.6)])
        return [flat(ground.mask, '4B3420'), flat(stem.mask, '6F9A3A'), edge(leaf.mask, '2E4418', .9), flat(leaf.mask, 'BFE070')]
    return medallion(draw, 301)


@plate
def moment_course():
    """A wheel that is turning."""
    def draw(new):
        i = new().oval(16, 16, 7.6, width=2.6)
        for k in range(8):
            t = math.tau * k / 8
            i.line([(16 + 7.4 * math.cos(t), 16 + 7.4 * math.sin(t)), (16 + 11 * math.cos(t), 16 + 11 * math.sin(t))], 2.8)
        for k in range(3):
            t = math.tau * k / 3 + .4
            i.line([(16, 16), (16 + 7 * math.cos(t), 16 + 7 * math.sin(t))], 1.7)
        i.oval(16, 16, 2.4)
        return [edge(i.mask, '1B2E35', .9), metal(i.mask, '8FA9AF', 'CFE2E6', 'FFFFFF', r=1)]
    return medallion(draw, 303)


@plate
def moment_end():
    """A skull: what comes of it."""
    def draw(new):
        s = new().blob([(16, 5.6), (23, 8.2), (25, 14.4), (22.4, 19.4), (20.4, 20.6), (20.2, 25), (11.8, 25), (11.6, 20.6), (9.6, 19.4), (7, 14.4), (9, 8.2)])
        dark = new().oval(12.4, 15, 2.7, 3).oval(19.6, 15, 2.7, 3).poly([(16, 17.4), (17.4, 20.4), (14.6, 20.4)]).line([(14, 22.4), (14, 25)], .8).line([(16, 22.4), (16, 25)], .8).line([(18, 22.4), (18, 25)], .8)
        return [edge(s.mask, '14232A', .9), metal(s.mask, 'A99F86', 'E4DCC4', 'FFFDF2', r=1.6), flat(dark.mask * s.mask, '14232A')]
    return medallion(draw, 305)


# ------------------------------------------------------------------ plates: the end

@plate
def sky_bruise():
    """An old bruise as wide as the sky, from its middle (the top row) down to the horizon: black, blue, purple, and where it heals a
    sick yellow-green. It winds round its middle."""
    w, h = 512, 192
    u, v = grid(w, h)
    turned = (u + (1 - v) ** 2 * .55) % 1

    def noise_at(scale, seed):
        n = soft_noise(w, h, scale, seed, True)
        x = np.floor(turned * w).astype(int) % w
        return n[np.arange(h)[:, None], x]
    big, mid, fine = noise_at(64, 311), noise_at(26, 312), noise_at(9, 313)
    heavy = big * .5 + mid * .34 + fine * .16
    streak = np.sin((turned * 6 + v * 1.5 + mid * .8) * math.tau) * .5 + .5
    t = np.clip(v * .55 + (heavy - .5) * 1.25 + .16 + (streak - .5) * .16, 0, 1)
    c = ramp(t, '0A0A14', '1D1E36', '3A2A52', '6A3A62', '7E5A5E', '8E8A44', 'B9B65E')
    c = mix(c, art.rgb('D9D68A'), np.clip((heavy - .66) * 5, 0, 1) * np.clip(v * 1.4 - .3, 0, 1) * .6)           # light behind a gap
    c = mix(c, art.rgb('0A0A12'), np.clip(1 - v / .16, 0, 1))
    c = mix(c, art.rgb('55445E'), np.clip((v - .86) / .14, 0, 1) * .6)
    return picture(c, np.ones((h, w)))


@plate
def eclipse():
    """A sun with nothing in it."""
    size = 160
    r, a = ring_field(size)
    n = soft_noise(size, size, 13, 321)
    rays = .5 + .5 * np.sin(a * 17 + 4 * np.sin(a * 3) + n * 3)
    crown = np.clip(1 - np.abs(r - .52) / (.1 + .34 * rays * n), 0, 1) ** 1.6 * (r > .48)
    ring = np.exp(-((r - .5) / .022) ** 2)
    c = ramp(np.clip(crown * .8 + ring, 0, 1), '4A2E50', '8C6A4E', 'C9C25E', 'FBF7C8')
    c = mix(c, art.rgb('030305'), np.clip((.49 - r) / .015, 0, 1))
    return picture(c, np.maximum(np.maximum(crown * .9, ring), r < .49))


def number(n):
    """A figure of the last minute, as if cut into a stone and lit from behind."""
    shapes = {'0': '01110 11011 11011 11011 11011 11011 01110', '1': '00110 01110 11110 00110 00110 00110 11111', '2': '01110 11011 00011 00110 01100 11000 11111',
              '3': '11110 00011 00011 01110 00011 00011 11110', '4': '00011 00111 01111 11011 11111 00011 00011', '5': '11111 11000 11110 00011 00011 11011 01110',
              '6': '01110 11000 11000 11110 11011 11011 01110', '7': '11111 00011 00110 00110 01100 01100 01100', '8': '01110 11011 11011 01110 11011 11011 01110',
              '9': '01110 11011 11011 01111 00011 00011 01110'}
    w, h = 48, 64
    i = Ink(w, h, (48, 64), 4)
    for r, row in enumerate(shapes[str(n)].split()):
        for q, on in enumerate(row):
            if on == '1':
                x, y = 4 + q * 8, 4 + r * 8
                i.poly([(x, y), (x + 8.2, y), (x + 8.2, y + 8.2), (x, y + 8.2)])
    m = np.clip((blur(i.mask, 1.8) - .5) * 5 + .5, 0, 1)
    u, v = grid(w, h)
    return stack(glow(m, 3, '1A1226', 1), edge(m, '0C0912', 1, 2), picture(ramp(1.05 - v * .8 + (soft_noise(w, h, 5, 330 + n) - .5) * .5, '7E6A3A', 'CFC96A', 'FBF8CE'), m))


for _n in range(10):
    plate(lambda k=_n: number(k))
    from kit import PLATES
    PLATES[f'number_{_n}'] = PLATES.pop('<lambda>')


@plate
def sky_hem():
    """The edge of the last place: a wall of dark that thins out upward. It goes on sideways without a seam."""
    w, h = 64, 64
    u, v = grid(w, h)
    n = soft_noise(w, h, 11, 341, True)
    lick = np.clip(v * 1.5 - .5 + (n - .5) * 1.3, 0, 1)
    c = ramp(.7 - v * .5 + (n - .5) * .6, '0B0A14', '2C2344', '5C3A62', '8F7F4E')
    return picture(c, lick ** 1.3 * .86)
