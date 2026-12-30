"""The Warden's Candle (3D, lit and unlit) and the Whispered Rumor (a folded paper). Run from any directory: python structure_items.py"""
import json
import random
from pathlib import Path

from PIL import Image

A = Path(__file__).resolve().parents[2] / 'src/main/resources/assets/circle_of_inevitability'
r = random.Random(5)
k = lambda c, f: tuple(max(0, min(255, int(v * f))) for v in c) + (255,)


def candle():
    im = Image.new('RGBA', (32, 32))
    for y in range(32):
        for x in range(32):
            if x < 8: c = k((228, 218, 192), 1.05 - y * .009 + (.06 if x in (1, 5) and y < 14 else 0) + r.uniform(-.02, .02))      # wax, with runs down its side
            elif x < 24: c = k((178, 132, 62), 1.2 - (y % 8) * .07 + r.uniform(-.05, .05))                                       # brass
            elif y < 16: c = k((255, 168 + y * 5, 40 + y * 8), 1)                                                              # flame
            else: c = k((36, 28, 26), 1)                                                                                       # wick
            im.putpixel((x, y), c)
    im.save(A / 'textures/item/warden_candle.png', optimize=True)

    def el(a, b, uv, **more):
        return dict({'from': a, 'to': b, 'faces': {f: {'uv': uv, 'texture': '#0'} for f in ('north', 'south', 'east', 'west', 'up', 'down')}}, **more)
    wax, brass, flame, wick = [0, 0, 4, 12], [4, 0, 12, 4], [12, 0, 16, 8], [12, 8, 14, 12]
    base = [el([4, 1, 4], [12, 2, 12], brass), el([3.5, 2, 3.5], [12.5, 2.6, 4.5], brass), el([3.5, 2, 11.5], [12.5, 2.6, 12.5], brass),
            el([3.5, 2, 4.5], [4.5, 2.6, 11.5], brass), el([11.5, 2, 4.5], [12.5, 2.6, 11.5], brass),
            el([6, 2, 6], [10, 4, 10], brass), el([6.5, 4, 6.5], [9.5, 12, 9.5], wax), el([6.2, 9, 7], [6.7, 11.6, 8], wax), el([9.3, 7.5, 8], [9.8, 11, 9], wax),
            el([7.75, 12, 7.75], [8.25, 13, 8.25], wick),
            el([12.5, 1.6, 7.4], [15.5, 2.4, 8.6], brass), el([14.7, 2.4, 7.4], [15.5, 5, 8.6], brass), el([12.5, 4.4, 7.4], [14.7, 5, 8.6], brass)]
    fire = [el([7.2, 12.6, 7.2], [8.8, 14.4, 8.8], flame, light_emission=15), el([7.5, 14.4, 7.5], [8.5, 15.8, 8.5], [12, 0, 16, 4], light_emission=15)]
    show = {'thirdperson_righthand': {'rotation': [0, 90, 0], 'translation': [0, 3.5, 1], 'scale': [.6, .6, .6]}, 'thirdperson_lefthand': {'rotation': [0, 90, 0], 'translation': [0, 3.5, 1], 'scale': [.6, .6, .6]},
            'firstperson_righthand': {'rotation': [0, 60, 0], 'translation': [0, 4, 0], 'scale': [.7, .7, .7]}, 'firstperson_lefthand': {'rotation': [0, 60, 0], 'translation': [0, 4, 0], 'scale': [.7, .7, .7]},
            'gui': {'rotation': [25, 215, 0], 'translation': [0, 0, 0], 'scale': [.95, .95, .95]}, 'ground': {'translation': [0, 3, 0], 'scale': [.5, .5, .5]}, 'fixed': {'rotation': [0, 180, 0], 'scale': [.9, .9, .9]}}
    for name, elements in (('warden_candle', base), ('warden_candle_lit', base + fire)):
        (A / f'models/item/{name}.json').write_text(json.dumps({'textures': {'0': 'circle_of_inevitability:item/warden_candle', 'particle': 'circle_of_inevitability:item/warden_candle'},
                                                              'gui_light': 'front' if 'lit' in name else 'side', 'elements': elements, 'display': show}) + '\n')


def rumor():
    im = Image.new('RGBA', (32, 32))
    for y in range(4, 29):
        for x in range(5, 27):
            edge = x in (5, 26) or y in (4, 28)
            if edge and r.random() < .35 or (x > 20 and y < 4 + (x - 20)): continue
            f = 1.02 - .10 * ((x - 5) // 7 % 2) - (.22 if edge else 0) + r.uniform(-.04, .04)
            im.putpixel((x, y), k((214, 192, 148), f))
    for y in (9, 12, 15, 18):
        for x in range(8, 24):
            if (x * 7 + y * 3) % 11 > 2 and not (y == 18 and x > 15): im.putpixel((x, y), k((84, 60, 44), 1))
    for y in range(20, 28):
        for x in range(18, 26):
            if (x - 21.5) ** 2 + (y - 23.5) ** 2 < 11: im.putpixel((x, y), k((158, 28, 34), 1.2 - ((x - 20) ** 2 + (y - 22) ** 2) * .035))
    for i in range(4, 12): im.putpixel((i + 5, i + 16), k((150, 30, 30), 1)); im.putpixel((16 - i + 4, i + 16), k((150, 30, 30), 1))
    im.save(A / 'textures/item/rumor.png', optimize=True)
    (A / 'models/item/rumor.json').write_text(json.dumps({'parent': 'minecraft:item/generated', 'textures': {'layer0': 'circle_of_inevitability:item/rumor'}}) + '\n')


candle()
rumor()
