"""A picture of the Mythical Form without the game: everything placed as EternalEdictFxHigher.drawForm places it, at every Sequence
and from every side.

    python3 tools/model_gen/blade_of_fate/form_look.py out.png [frame 0..4]
"""
import sys

from PIL import Image, ImageDraw

from look import Item, scene

B = 'blade_of_fate/'


def figures(sequence=0, frame=0.0):
    k = 1.6 if sequence == 0 else 1
    one = lambda name, right, **kw: Item(B + name, scale=k, lit=False, frame=frame, pose=dict(right=right * k), **kw)
    light = lambda name, right: Item(B + name, scale=k, frame=frame, pose=dict(right=right * k))
    across = {4: 2.6, 3: 3.6}.get(sequence, 4.6) * k
    out = [Item(B + 'form_streams', at=(0, .06, 0), scale=across)]
    if sequence == 4:
        return out + [one('form_weaver_blurred', 0), one('form_weaver_blurred', .09, color=0x48FFFFFF), light('form_loom', 0)]
    out.append(Item(B + 'river_pool', at=(0, .03, 0), scale=across * .9, color=0xC0FFFFFF))
    if sequence == 3:
        return out + [one('form_weaver', .44), light('form_loom', .44), one('form_gatherer', -.44)]
    out += [one('form_weaver', .8), light('form_loom', .8), one('form_gatherer', 0), light('form_rise', -.8)]
    out += [one('form_judge', -.8)] if sequence < 2 else [one('form_judge_blurred', -.8), one('form_judge_blurred', -.71, color=0x48FFFFFF)]
    return out + ([light('form_halo', 0)] if sequence == 0 else [])


VIEWS = [(0, (0, 2.2, 7.6), (0, 1.95, 0), 50, 'Sequence 0, front'), (0, (7.4, 2.6, .6), (0, 1.9, 0), 50, 'side'), (0, (1.8, 2.6, -7.8), (0, 1.8, 0), 50, 'back'),
         (0, (6, 5, 17), (0, 1.6, 0), 32, 'at a distance'), (4, (.5, 1.7, 3.0), (0, 1.0, 0), 46, 'Sequence 4'), (3, (.2, 1.8, 3.6), (0, 1.0, 0), 46, 'Sequence 3'),
         (2, (.3, 1.8, 4.0), (0, 1.0, 0), 46, 'Sequence 2'), (1, (0, 1.8, 4.0), (0, 1.0, 0), 46, 'Sequence 1'), (1, (-1.0, 1.75, 1.5), (-.8, 1.4, 0), 42, 'the weaver'),
         (1, (.15, 1.75, 1.5), (0, 1.5, 0), 42, 'the gatherer'), (1, (1.1, 1.75, 1.7), (.8, 1.4, 0), 42, 'the judge'), (1, (1.2, 1.6, -3.4), (0, .95, 0), 50, 'from behind')]

if __name__ == '__main__':
    fr = float(sys.argv[2]) if len(sys.argv) > 2 else .5
    out = Image.new('RGB', (2000, 1950))
    d = ImageDraw.Draw(out)
    for i, (sequence, eye, target, fov, name) in enumerate(VIEWS):
        out.paste(scene(figures(sequence, fr), eye, target, (500, 650), fov, ground=True), (i % 4 * 500, i // 4 * 650))
        d.text((i % 4 * 500 + 8, i // 4 * 650 + 8), name, fill=(230, 230, 235))
    out.save(sys.argv[1])
