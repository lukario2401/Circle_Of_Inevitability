"""The items of the Chaos Primogenitor pathway, 16 x 16, set pixel by pixel in the manner of the game's own: no black lines, few colours, light
from the upper left and a dark edge at the lower right.

python3 tools/model_gen/chaos_primogenitor_pictures/items.py src/main/resources/assets/circle_of_inevitability [folder for a contact sheet]

  textures/item/primogenitor_herb_ID.png     what grows in a bed; ID as in Herbs.HERBS
  textures/item/primogenitor_bottle_ID.png   what is made of it; ID as in Herbs.BOTTLES
  textures/item/primogenitor_nest.png, primogenitor_egg.png

To add one: a line in ITEM, its rows and the colours its letters stand for. '.' is nothing. Every herb has a shape of its own and every bottle its own
glass, its own content and its own stopper, so that they can be told apart without the colours.
"""
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
if HERE not in sys.path:
    sys.path.insert(0, HERE)

from brush import grid  # noqa: E402

GREEN = {'1': '1E3A1C', '2': '35602A', '3': '5C8E3C', '4': '94C05A'}
WOOD = {'a': '3A1E10', 'b': '64381C', 'c': '8E5630', 'd': 'B87E4C', 'e': 'E0B07C'}
CLEAR = {'g': '4A6470', 'h': '7E9EA8', 'i': 'B4CED2', 'j': 'E8F6F6'}
SHELLS = {'s': '8C7654', 't': 'BBA57E', 'u': 'DCCBA8', 'v': 'F3E9D3', 'w': 'FFFFFF'}

ITEM = {
    # curled over like a tail, with the sting hanging from its end
    'herb_scorpionwort': ({**GREEN, 'a': '4C4C12', 'b': '82821E', 'c': 'B8B83C', 'd': 'EAEA88', 'p': '3E2258', 'q': '6E4494', 'r': 'A880D0', 'x': 'E4F4A0'}, (
        '......abba......', '....abcddcb.....', '...abdcbbacba...', '..abdcb..abdba..', '..acdb....acca..', '.abdca.....abb..', '.acdb......qrq..', '.abca.....pqrq..',
        '.acdb.....pqrp..', '.abca.....pqp...', '..acdb....pq....', '1.abca....p..21.', '231acdb..x..231.', '24321cb....2432.', '.234312b.123432.', '..12..ab1.1221..')),
    # a straight stalk through three wreaths of flowers
    'herb_motherwort': ({**GREEN, 'a': '7E3E62', 'b': 'B4688E', 'c': 'DE9CBE', 'd': 'FFE6F2'}, (
        '.......dc.......', '......cdcb......', '......bcba......', '...4...32...3...', '...34.cdcb.32...', '....3cdccbb2....', '....bdcbcbba....', '.4...ab32ba..3..',
        '.343...32...322.', '..343ccdcbb322..', '...3cdcbccbb2...', '...bdcbbcbbba...', '....ababbaba....', '.......32.......', '......32........', '......21........')),
    # two slabs of bark that ring, tied with red
    'herb_ironbark': ({'a': '1E1814', 'b': '3A2E28', 'c': '5C4C42', 'd': '86746A', 'e': 'B4A496', 'i': '8E98A0', 'j': 'D8E2E8', 'r': '7A1624', 's': 'B83440', 't': 'E87A74'}, (
        '....dddc........', '...deedcb.......', '...decdbca......', '...djcdbca.ddc..', '..decbdcba.dedb.', '..djcbdcbaddcdba', '..decbcdbadecdba', '.rsttssssssttssr',
        '..rrssrrrrrrssr.', '..dcbcdcba.dcbda', '..decbdjba.djbca', '..dccbdjca.djcba', '...dcbcdba.dccba', '...dcabcba.dcbba', '....cbabba..bba.', '.....aaa....aa..')),
    # an open face, black in the middle
    'herb_red_poppy': ({**GREEN, 'a': '6E1016', 'b': 'A41E22', 'c': 'D23A34', 'd': 'F26A58', 'e': 'FFA898', 'k': '14140E', 'y': 'E8C25A'}, (
        '.....cdddc......', '...cdeedccb.....', '..cdedccbcccb...', '.cdedcykycdccb..', '.cdccykkkybdcb..', '.bccbckkkcbccb..', '.bcccbykybcccb..', '..bccdcbcdccb...',
        '...bbcccccbb....', '.....abbba......', '.......32....33.', '.44....32..2432.', '.2443..3224332..', '..23433223221...', '....223321......', '.......21.......')),
    # a thin vial, the stopper is a sting
    'bottle_scorpion_poison': ({**CLEAR, 'p': '3E2258', 'q': '6E4494', 'r': 'A880D0', 'm': '6E5A22', 'n': 'D2B45A', 'a': '5E6A0C', 'b': '98A81C', 'c': 'CCDC3C', 'd': 'F4FF9C'}, (
        '.......rrq......', '......rq.qq.....', '......rq..p.....', '......qq........', '.....nnnnm......', '......hii.......', '.....hjiig......', '.....hjiig......',
        '.....hdccg......', '.....hdcbg......', '.....idcbg......', '.....hdbdg......', '.....hccbg......', '.....hdcag......', '......hbg.......', '.......gg.......')),
    # round and clear, a cork, a bow of red thread
    'bottle_healing_agent': ({**CLEAR, 'e': '6E4A2A', 'f': 'A87846', 'F': 'D8AC74', 'r': '7A1624', 's': 'C63C48', 'a': '9A4470', 'b': 'CC749E', 'c': 'EEA6C6', 'd': 'FFE0EE', 'w': 'FFFFFF'}, (
        '......FFe.......', '......Ffe.......', '.....jiiih......', '......iih..s....', '.....sssssrs....', '......ihh.srs...', '.....jiiihg.s...', '...jjiiiiiihg...',
        '..jdccccccbbhg..', '..idccwcccbbag..', '..iccwwwccbbag..', '..hcccwcccbbag..', '..hcccccbbbaag..', '...hbbbbbbaag...', '....hgaaaagg....', '......gggg......')),
    # a squat jar that has grown bark, a lid of iron, a leaf
    'bottle_bark_agent': ({**GREEN, **WOOD, 'k': '1E100A', 'l': '4E545C', 'm': '848C94', 'n': 'C4CCD2', 'A': 'B0641A', 'B': 'E8A03C', 'C': 'FFE098'}, (
        '................', '.......nm...34..', '......nmml.343..', '...nnnnnnmm32...', '...mmmmmmmll....', '....lllllll.....', '...ddcbccbaa....', '..dcbcdcbcbak...',
        '..dbccBBBbcbk...', '..cbdBCBBAbak...', '..dcbBBBAAcbk...', '..cbcBBAAbbak...', '4.dbcdAAbcbak...', '34cccbcbcbaak...', '.3bbabbabaak....', '...kkkkkkkk.....')),
    # all corners, a cut stone for a stopper, a flame inside
    'bottle_berserk_agent': ({'g': '4A2226', 'h': '8E5A54', 'i': 'D0A294', 'j': 'FFEADC', 'l': '4E545C', 'n': 'C4CCD2', 'r': '7A1016', 's': 'C62A26', 't': 'FF8460', 'a': '6A0C10', 'b': 'A81A1C', 'c': 'DC3C2C', 'd': 'FF8A54', 'y': 'FFC44C', 'z': 'FFF2B4'}, (
        '......tts.......', '.....tdtsr......', '.....ttssr......', '......tsr.......', '.....nnnll......', '.....jihhg......', '.....jihhg......', '...jjiihhhgg....',
        '..jidccycbbhg...', '.jddccyyccbbag..', '.iddcyyyccbbag..', '.hdccyzyycbbag..', '..hccyzzybbag...', '..hdcyzzybbag...', '...hccyybbag....', '...ggggggggg....')),
    # an egg of glass in a nest of its own
    'bottle_nest_tonic': ({**WOOD, **SHELLS, 'g': '8C7E54', 'h': 'BEB48A', 'i': 'E4E0C4', 'A': '7E961E', 'B': 'B0CC3E', 'C': 'D9EE7A', 'D': 'F8FFC8'}, (
        '......vvu.......', '.....vwvut......', '......uut.......', '.....iiihg......', '....iwiiihg.....', '...iwiiiiihg....', '...iDCCCCBhg....', '..iDCCwCCBBhg...',
        '..iDCwwwCBAAg...', '..hCCCwCCBAAg...', '.d.hCCCCBBAg.dc.', '.ecdhBBBBAgdceb.', '..dceddccbccdb..', '.cdbcceddcbbca..', '...bbacbbdcaa...', '.....aabbaa.....')),
    # whoever was in it has gone, and left some of the shell
    'nest': ({**WOOD, **SHELLS, 'k': '24120A'}, (
        '................', '................', '................', '.....v..w.v.....', '.....wuvwvut....', '..d..vwvvvut..d.', '.dedccvvvutccdc.', 'deckkkkuutkkkcdb',
        'ddedckkkkkkcdeba', 'cbbddeeddddeecba', 'dedccbbccccbbbdb', '.bbddeeedccdeeba', '.cdccbbbbddcbba.', '..abbcddeccbba..', '...aabbbbbbaa...', '.....aaaaaa.....')),
    # held by roots, and there is a small star in the crack
    'egg': ({**WOOD, **SHELLS, 'A': '4A5E12', 'B': 'B0CC3E', 'C': 'F2FFB4'}, (
        '......uvvt......', '.....vwwvut.....', '....vwwvvvut....', '....vwvvvAut....', '...vwvvvABuut...', '...vwvvABAuut...', '...vvAABCBAut...', '...uvvBCwCBAt...',
        '.e.uvvABCBuut.c.', '.d.uuvvABAuts.b.', '.dc.uuuuAutts.b.', '.cdcduuuutsebcb.', '..cbdcuuttdcba..', '...bcbdcdecba...', '....abccdcba....', '.....d.bc.ca....')),
}


def draw(name):
    colors, rows = ITEM[name]
    assert len(rows) == 16 and all(len(r) == 16 for r in rows), (name, [len(r) for r in rows])
    return grid(rows, colors)


def main(assets, sheets=None):
    all_ = {'primogenitor_' + name: draw(name) for name in ITEM}
    folder = os.path.join(assets, 'textures/item')
    os.makedirs(folder, exist_ok=True)
    for name, image in all_.items():
        image.save(os.path.join(folder, name + '.png'))
    if sheets:
        from generate import wall
        wall(list(all_.items()), 14, 4, (16, 32, 48), (60, 62, 68, 255), (139, 139, 139, 255)).save(os.path.join(sheets, 'items.png'))
    return all_


if __name__ == '__main__':
    print(len(main(*sys.argv[1:3])), 'files')
