import sys, math
sys.path.insert(0, '.')
from PIL import Image
from look import look, names
# close.py out.png model target_y distance yaw...   (blocks)
out, name, ty, dist = sys.argv[1], sys.argv[2], float(sys.argv[3]), float(sys.argv[4])
item = look.Item(names(['=' + name])[0], lit=False)
pics = []
for yaw in map(float, sys.argv[5:]):
    a = math.radians(yaw)
    pics.append(look.scene([item], (math.sin(a) * dist, ty, math.cos(a) * dist), (0, ty, 0), (560, 480), 45))
w = Image.new('RGB', (560 * len(pics), 480))
for i, p in enumerate(pics):
    w.paste(p, (560 * i, 0))
w.save(out)
