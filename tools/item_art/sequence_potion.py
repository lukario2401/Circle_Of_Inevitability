"""Draws the Sequence potion: the strongest spirituality potion with a crimson brew. Run from the repository root."""
import colorsys
from PIL import Image

TEXTURES = "src/main/resources/assets/circle_of_inevitability/textures/item/"
image = Image.open(TEXTURES + "spirit_potion_5.png").convert("RGBA")
for x in range(image.width):
    for y in range(image.height):
        r, g, b, a = image.getpixel((x, y))
        h, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
        if a and s > 0.3 and 0.4 < h < 0.95:            # the brew; glass, cork and gold stay
            r, g, b = (round(c * 255) for c in colorsys.hsv_to_rgb(0.97, min(1, s * 1.15), v))
            image.putpixel((x, y), (r, g, b, a))
image.save(TEXTURES + "sequence_potion.png")
