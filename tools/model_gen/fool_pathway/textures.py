"""What the Fool pathway's models are painted with. Materials (32 x 32, one shared picture, 2 texture pixels a model pixel) and plates (pictures of their own:
plates.py, the cards tarot.py). The colours: the gray of the fog #B9BCC4, the black of threads and velvet #15131A, old yellow like a worn tarot card #C9A227, paper
#EFE6D2, a little of the red on a clown's nose #B3272D. No starlight, that is the Door's, and no crimson moon, that is Darkness's.

Over @material or @plate, @shining says that it is light: a model made mostly of light glows in the game by itself.
New materials belong at the END of this file, then all models that are there already keep their places on the shared picture.
"""
import numpy as np

from kit import AUTHORITIES, BLACK, FOG, PAPER, RED, YELLOW, borrowed, material, shining

dark = borrowed('darkness_pathway')                                    # its brushes: soft and see-through colours, metal, stone, cloth, strokes
simple, clear, metal, tint, _rock, _named, _woven, strokes = dark.simple, dark.clear, dark.metal, dark.tint, dark._rock, dark._named, dark._woven, dark.strokes
ramp, soft_noise, picture, solid, noise, grain, rgb, bumps, _soft, _cloth, _draw, _cut, lettering = (
    dark.ramp, dark.soft_noise, dark.picture, dark.solid, dark.noise, dark.grain, dark.rgb, dark.bumps, dark._soft, dark._cloth, dark._draw, dark._cut, dark.lettering)
U, V_, TAU, CELL = dark.U, dark.V, dark.TAU, dark.CELL

# ------------------------------------------------------------------ fog, black, old yellow

simple('fog', '8E919A', 'A4A7B0', FOG, 'D3D6DC', scale=8)
simple('fog_dark', '3C3E46', '55585F', '73767E', scale=7)
simple('fog_pale', 'B2B5BD', 'CFD2D8', 'ECEEF1', scale=8)
clear('fog_thin', '9A9DA6', FOG, 'E2E4E9', a=(.24, .4), scale=6)
clear('fog_veil', '8E919A', 'B2B5BD', 'E2E4E9', a=(.06, .32), scale=6)
clear('fog_faint', 'A4A7B0', 'C9CCD3', 'F0F1F4', a=(.03, .18), scale=7)
clear('fog_deep', '2A2C33', '4A4D56', '7C7F88', a=(.4, .4), scale=6)
simple('fog_light', 'D9DCE2', 'F1F2F5', 'FFFFFF', scale=6, light=True)
simple('black', '0A090D', BLACK, '221F29', scale=8)
simple('black_edge', '26232E', '3A3644', '544F60', scale=5)
clear('black_thin', '0A090D', BLACK, '26232E', a=(.48, .38), scale=7)
clear('black_veil', '0A090D', BLACK, '2A2733', a=(.12, .42), scale=6)
simple('void', '000001', '030304', '07060A', scale=9)
simple('yellow', '8E6F16', YELLOW, 'DDBB4A', scale=6)
simple('yellow_dark', '4A3A10', '6E5616', '94752A', scale=6)
simple('yellow_light', 'E0B93C', 'F4D870', 'FFF2C0', 'FFFFFF', scale=6, light=True)
clear('yellow_thin', YELLOW, 'F0D061', 'FFF2C0', a=(.2, .4), light=True)
clear('yellow_halo', 'B8901E', 'E8C54A', 'FFF0B0', a=(.05, .22), scale=8, light=True)
simple('lie', 'F2CC3E', 'FFE68A', 'FFF8DC', light=True)                 # the line round a Lie, and the same when somebody believes it
simple('believed', 'D8232A', 'F6484A', 'FF9A90', light=True)
simple('white_light', 'F1F0EE', 'FBFBFA', 'FFFFFF', light=True)
clear('white_thin', 'E6E6EA', 'F6F6F8', 'FFFFFF', a=(.16, .4), light=True)
clear('white_halo', 'E6E6EA', 'F6F6F8', 'FFFFFF', a=(.04, .2), scale=8, light=True)
metal('gold', '3E2C0A', '80611C', YELLOW, 'F0D683', 'FFF6D6')
metal('gold_dark', '241A07', '4A3710', '7A5F1E', 'A88A3A')
metal('brass', '2E210D', '6B4E22', 'A8853F', 'DDB969', 'F8E7B0')
metal('iron', '0B0B0E', '1F1F24', '383840', '5E5E68')
metal('iron_edge', '2B2B31', '4B4B54', '757580', 'A8A8B2')
metal('steel', '4A4D55', '84878F', FOG, 'E4E6EA', 'FFFFFF')
metal('bronze', '1E170D', '4A3A1C', '7E6632', 'B39A58')
metal('rust', '1B0C08', '43200F', '78401C', 'A86A34')
metal('silver', '3C3F49', '7A7E8B', 'C9CEDB', 'E9ECF2', 'FFFFFF')

# ------------------------------------------------------------------ paper, ink, a clown's red, confetti

simple('paper', 'D3C8AE', 'E2D8BF', PAPER, 'FAF5E8', scale=11)
simple('paper_shade', '9C9079', 'B9AC90', 'D3C8AE', scale=9)
simple('paper_edge', 'C0B495', 'DDD2B6', 'F6F0E0', scale=4)
simple('paper_old', '8A7748', 'B09B62', 'D2BF88', 'E7DABC', scale=8)
simple('paper_burnt', '0C0908', '2A1B12', '5E4028', '94744A', scale=4)
clear('paper_thin', 'D3C8AE', PAPER, 'FFFFFF', a=(.4, .4), scale=8)
simple('ink', '0A090B', BLACK, '29242C', scale=8)
simple('red', '7E161C', RED, 'CE4146', scale=6)
simple('red_dark', '2E080B', '570F14', '7E161C', scale=6)
simple('red_light', 'C82830', 'EE4A4C', 'FF8E84', light=True)
clear('red_thin', RED, 'E8565A', 'FFA8A0', a=(.18, .4), light=True)
for _n, _h in (('red', 'C8323A'), ('yellow', 'E0B52E'), ('teal', '3E98A0'), ('white', 'F6F0E2'), ('black', '26222E'), ('violet', '7A559A')):
    simple('conf_' + _n, tint(_h, -.18), _h, tint(_h, .22), scale=9)

# ------------------------------------------------------------------ cloth, wood, thread

_woven('velvet', '050407', '0D0B11', BLACK, '2B2735', folds=2)
_woven('velvet_in', '09080C', '1B1822', '322D3D', '4C4559', folds=2)
_woven('velvet_red', '2A0508', '5C0E14', '8E1C22', 'C23A3C', folds=2)
_woven('suit', '08070A', '141218', '24212B', '3C3846')
_woven('shirt', 'B7B0A2', 'D8D2C4', 'F2EDE1', 'FFFFFF')
_woven('cloak', '4E5159', '73767F', '999CA5', 'C4C7CE', folds=3)
_woven('cloak_dark', '1D1E23', '34363D', '53565F', '7D8089', folds=3)
_woven('silk', 'B9BCC4', 'D2D4DA', 'EDEEF1', 'FFFFFF', folds=3)
_woven('coat_brown', '1E130C', '3C281A', '5E422C', '866444')
_woven('coat_blue', '0D1218', '1D2833', '33434F', '546A77')
_woven('dress', '38222C', '5C3A48', '84586A', 'AE8296')
_named('wood', lambda seed: grain(seed, '2B1A0E', '4E321C', '76502E', 'A07848', rows=4))
_named('wood_dark', lambda seed: grain(seed, '100B09', '231812', '3B2A20', '5A4434', rows=4))
_named('wood_pale', lambda seed: grain(seed, '8E714A', 'B3925F', 'D3B684', 'EDD9B2', rows=4))
_named('bark', lambda seed: grain(seed, '17110D', '2E241B', '4B3D2F', '6E5D49', rows=5))
simple('thread', '050407', '0F0D13', '1E1B25', scale=9)
simple('thread_seen', '2A2633', '484356', '736C86', scale=5)
simple('thread_pale', '8E919A', FOG, 'F0F1F4', scale=5, light=True)
simple('twine', '7E5A34', 'B0834F', 'D8B27C', scale=4)
simple('leather', '1A110D', '352319', '553A2B', '7C5A44', scale=4)

# ------------------------------------------------------------------ skin and wax, worms

simple('skin', 'A87C5E', 'CFA17E', 'E8C2A0', 'F6DCC4', scale=7)
simple('skin_shade', '6E4C38', '946A50', 'B98A6A', scale=6)
simple('skin_dead', '7C7A7C', 'A09E9F', 'C2C0C0', 'DCDAD9', scale=7)
simple('smooth', 'C2A890', 'DCC5AE', 'EFDECC', 'FBF1E6', scale=10)      # a face with nothing on it
simple('smooth_shade', '8A7260', 'AC927D', 'C9AF99', scale=8)
simple('face_line', '1B1418', '2A1E23', '3A2A30', scale=4)
simple('face_shade', '8A7260', 'A88D78', 'C2A890', scale=6)
simple('wax', 'B98E68', 'DDB68F', 'F0D4B4', 'FFF0DC', scale=6)
simple('wax_wet', 'D8AE86', 'F2D3B2', 'FFF6EA', 'FFFFFF', scale=3)
simple('greasepaint', 'CFCAC2', 'EDEAE4', 'FFFFFF', scale=9)
simple('lips', '6E1018', RED, 'D85054', scale=6)
simple('nail', '6A5A50', 'A8948A', 'D8C8C0', scale=5)
simple('flesh', '4A1216', '82262A', 'B44A48', 'D88074', scale=4)
clear('worm', '8E93A2', 'C3C8D4', 'FFFFFF', a=(.42, .42), scale=4)
clear('worm_thin', '7C8292', 'B4B9C6', 'F4F6FA', a=(.16, .36), scale=4)
simple('worm_solid', '7E8494', 'ACB1C0', 'DADEE8', 'FFFFFF', scale=4)
simple('worm_dark', '1C1A24', '37343F', '5E5A6A', scale=4)


@material
def worm_marks(seed):
    """Their patterns, that nobody should look at for long: rings that wind into each other."""
    a = np.sin((U * 3 + .5 * np.sin(V_ * TAU * 2 + seed)) * TAU) + np.sin((V_ * 3 + .5 * np.sin(U * TAU * 2)) * TAU)
    line = np.exp(-(a / .3) ** 2)
    return solid(line, '9AA0B0', '6A6C7E', BLACK, alpha=np.clip(.34 + line * .6, 0, 1))


# ------------------------------------------------------------------ fire, water, stone, light

simple('flame', 'C8480E', 'EE8A20', 'FFC648', 'FFF6CC', light=True)
simple('flame_core', 'FFC648', 'FFE79A', 'FFFFFF', light=True)
clear('flame_thin', 'D85A14', 'F6A030', 'FFE08A', a=(.16, .42), light=True)
simple('ember', '4A0C08', '9C2410', 'F0642A', 'FFC07A', light=True, scale=4)
simple('coal', '0C0A0A', '1C1816', '3A302A', scale=4)
clear('smoke', '1C1B1F', '3B3A40', '66656C', a=(.12, .44), scale=5)
clear('smoke_pale', '7C7B80', 'A9A8AD', 'D8D7DB', a=(.1, .42), scale=5)
simple('frost_flame', '7FB4C4', 'B9DDE6', 'F2FCFF', light=True)
simple('ice', '7F9AA8', 'AEC8D3', 'DCEBF1', 'FFFFFF', scale=4)
clear('ice_thin', '9FB6C2', 'D4E4EA', 'FFFFFF', a=(.2, .42), scale=5)
simple('frost', 'B9C1C8', 'DDE2E6', 'FFFFFF', scale=3)
simple('water', '14262C', '24444C', '3E6E78', '7FB0B6', scale=5)
clear('water_thin', '1D383F', '3E6E78', '9CC7CB', a=(.5, .36), scale=5)
simple('foam', 'B9D2D4', 'E2EFEF', 'FFFFFF', scale=3)
_named('stone', lambda seed: _rock(seed, '4E5058', '6E7179', '8F929A', 'B4B7BE'))
_named('stone_dark', lambda seed: _rock(seed, '1B1C21', '2E3037', '474A52', '676A73'))
_named('stone_pale', lambda seed: _rock(seed, '8E9098', 'ACAFB6', 'CACCD2', 'E6E8EB', k=2))
_named('marble', lambda seed: solid(np.clip(.72 - np.exp(-((noise(9, seed) - .5) / .03) ** 2) * .5 + noise(5, seed + 1) * .2, 0, 1), '6A6C74', 'A9ACB3', 'DADCE0', 'F6F7F8'))
simple('earth', '1A120C', '33241A', '513A2A', '735742', scale=4)
simple('sand', '9C8450', 'C6AC72', 'E4CF9A', scale=3)
simple('grass', '2E3A20', '4C5E32', '70864A', scale=3)
simple('leaf', '3A4A22', '5C7434', '8AA253', scale=5)
simple('wheat', '9A7420', 'CDA33A', 'F0D37A', scale=4)
simple('bone', '8E836C', 'B9AE94', 'DCD3BC', 'F5EFDF', scale=5)
simple('bone_dark', '3B342A', '655B4A', '8E836C', scale=4)
simple('tooth', 'B8AD93', 'DDD5C0', 'F6F2E6', 'FFFFFF', scale=8)
_named('fur', lambda seed: strokes(seed, '3A2414', '6A4424', '9C6C38', 'D09E5C', rows=5))
_named('fur_dark', lambda seed: strokes(seed, '0C0A0C', '1C181C', '332C34', '5A5058', rows=5))
_named('hide', lambda seed: _rock(seed, '3C3A3C', '5A5759', '7C787A', 'A09C9D', k=2))
simple('whale', '1C262E', '33424D', '51646F', '7D929B', scale=6)
simple('whale_pale', '8E9A9E', 'B9C4C6', 'E2E9E9', scale=5)
simple('lacquer', '050506', '101013', '2A2A30', '7C7C86', scale=9)
simple('ivory', 'C9C2AE', 'E8E2D0', 'FBF8EE', scale=9)
simple('lamp', 'E89A3C', 'FFC668', 'FFE9AE', 'FFFFFF', light=True)
simple('lamp_off', '2A2620', '463E32', '665A48', scale=5)
clear('lamp_thin', 'E89A3C', 'FFC668', 'FFE9AE', a=(.12, .4), light=True)
simple('bolt', 'D9DEEC', 'F2F5FF', 'FFFFFF', light=True)
clear('bolt_thin', 'AEB8D8', 'DCE4F8', 'FFFFFF', a=(.16, .4), light=True)
simple('sun', 'F0A92A', 'FFD25E', 'FFF0B8', 'FFFFFF', light=True)
simple('sun_core', 'FFE48A', 'FFF7D8', 'FFFFFF', light=True)
clear('sun_thin', 'F0A92A', 'FFD25E', 'FFF5CF', a=(.14, .4), light=True)
clear('sun_halo', 'E88A1C', 'FFC24A', 'FFEBAA', a=(.04, .2), scale=8, light=True)
simple('dusk_dark', '2A1420', '4E2630', '7C4038', scale=6)
simple('silver_sky', '16181F', '2B2F3A', '4A5060', scale=7)

for _a, _h in AUTHORITIES:                                             # five looks for each of the nine
    simple(_a, tint(_h, -.3), _h, tint(_h, .25), scale=6)
    simple(_a + '_dark', tint(_h, -.72), tint(_h, -.55), tint(_h, -.38), scale=6)
    simple(_a + '_light', _h, tint(_h, .35), tint(_h, .6), tint(_h, .88), scale=6, light=True)
    clear(_a + '_thin', _h, tint(_h, .35), tint(_h, .75), a=(.2, .38), light=True)
    simple(_a + '_off', tint(_h, -.86), tint(_h, -.78), tint(_h, -.68), scale=6)

LIGHTS = (('red', 'F0343A'), ('orange', 'F58A24'), ('yellow', 'F7D22E'), ('green', '46C466'), ('blue', '3A8EF0'), ('indigo', '5A4AE0'), ('violet', 'B04AE6'))
for _n, _h in LIGHTS:                                                  # the seven pure Lights of the Spirit World, and all that is too bright in there
    simple('light_' + _n, tint(_h, -.05), tint(_h, .2), tint(_h, .5), 'FFFFFF', scale=7, light=True)
    clear('light_' + _n + '_thin', _h, tint(_h, .3), tint(_h, .7), a=(.14, .36), light=True)


@shining
@material
def glass(seed):
    e = np.maximum(np.exp(-U * CELL / 3), np.exp(-(1 - U) * CELL / 3))
    e = np.maximum(e, np.maximum(np.exp(-V_ * CELL / 3), np.exp(-(1 - V_) * CELL / 3)))
    shine = np.exp(-((U + V_ - .7) / .07) ** 2) * .6 + np.exp(-((U + V_ - .95) / .03) ** 2) * .4
    return solid(np.clip(.4 + e * .4 + shine, 0, 1), '9AA0AA', 'D6DAE0', 'FFFFFF', alpha=np.clip(.12 + e * .3 + shine * .7, 0, 1))


@material
def air(seed):
    """Air that has been pressed together: one sees it only where it bends the light."""
    w = .5 + .5 * np.sin((U * 3 + noise(8, seed) * 1.4) * TAU)
    return solid(w, 'C9CED8', 'EDF0F5', 'FFFFFF', alpha=np.clip(w ** 3 * .5 + .05, 0, 1))


simple('mask', 'B4B6BE', 'D3D5DB', 'ECEDF1', 'FFFFFF', scale=9)        # the cold smooth mask of Sequence 0
simple('mask_shade', '7C7E88', 'A2A4AE', 'C4C6CE', scale=8)


import plates  # noqa: E402,F401  the cards, eyes, faces, everything painted
