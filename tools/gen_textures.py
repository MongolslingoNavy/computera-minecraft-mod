"""Build Computera's original 16 px sprites from pixel maps. Run with Python 3 and Pillow."""

from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1] / 'src/main/resources/assets/cpera/textures'

# Steel from dark seam to specular highlight, glass, lamps, copper, brass and paper.
PALETTE = dict(zip('0123456789', [
    '10151e', '171c24', '20262e', '343e4a', '556272', '727d8b', '8593a3', 'b0bcc9',
    'd2dce6', 'edf6ff']))
PALETTE.update({
    's': '102331', 't': '174356', 'u': '217690', 'v': '36bfd6', 'w': '68eeff',
    'a': '194331', 'b': '287351', 'c': '43de88', 'd': 'a6ffb8',
    'k': '612d1a', 'l': 'b25830', 'm': 'ee9055', 'n': 'ffcc90',
    'y': 'd99424', 'z': 'ffda58', 'r': 'fa4d46', 'o': 'ffa133',
    'h': '544537', 'i': 'a38e71', 'j': 'dbc5a1', 'p': 'fff0ce', 'q': 'ffffec',
    'B': '235486', 'C': '438add', 'D': '8ec9ff', 'E': 'b193ff',
})


class Tile:
    """All coordinates (including rectangle endpoints) are inclusive texture pixels."""

    def __init__(self, background=None, **inks):
        self.colors = {k: '#' + v for k, v in {**PALETTE, **inks}.items()}
        self.image = Image.new('RGBA', (16, 16), self.colors.get(background))
        self.pen = ImageDraw.Draw(self.image)

    def rect(self, x, y, right, bottom, ink):
        self.pen.rectangle((x, y, right, bottom), self.colors[ink])

    def stamp(self, x, y, *rows):
        for dy, row in enumerate(rows):
            assert x + len(row) <= 16 and y + dy < 16, row
            for dx, ink in enumerate(row):
                if ink != '.':
                    self.pen.point((x + dx, y + dy), self.colors[ink])

    def save(self, name, folder='block'):
        if folder == 'block':
            assert self.image.getchannel('A').getextrema() == (255, 255)
        self.image.save(ROOT / folder / (name + '.png'))


def items():
    # Only the inventory model has a bezel and a sample graph. Wall panels must tile.
    t = shell('0')
    t.stamp(3, 3, 'wwwwwwwwww', 'ssssssssss', 'suuuussuus', 'ssssssssss',
            'sssssssvvs', 'sssvvssvvs', 'sssvvssvvs', 'svsvvsvvvs',
            'svsvvsvvvs', 'tttttttttt')
    t.save('display_inventory')

    # A row of one to five gold pads along the upper rail identifies the tier even in grayscale.
    for tier, (rim, mask, edge, light) in enumerate([
        ('10291f', '205839', '38935b', '8bea9e'),
        ('0e1c35', '234789', '3c79c9', '98d8ff'),
        ('241639', '542d80', '9251cd', 'e7b4ff'),
        ('392010', '88471c', 'da8521', 'ffe77e'),
        ('370e20', '8c1f39', 'dc3e4b', 'ffabb3'),
    ], 1):
        t = Tile(F=rim, G=mask, H=edge, J=light)
        t.stamp(0, 1,
                '.FFFFFFFFFFFFF..',
                'FJJJJJJJJJJJJHF.',
                'FJHHHHHHHHHHHHF.',
                'FJHmlmlmlH000HF.',
                'FJG111111G787GF.',
                'FJm148841mGHGGF.',
                'FJG147641G000GF.',
                'FJm144441m787GF.',
                'FJG111111GHGGGF.',
                'FHGlmlmlGGGJJGF.',
                'FHGHHHHHHGGGGGF.',
                '.FFnznznFznznF..',
                '...myymy.ymym...',
                '...FFFFF.FFFF...')
        for i in range(tier):
            t.stamp(3 + i * 2, 1, 'z', 'y')
        if tier == 5:
            t.stamp(4, 5, '4J4', 'J9J', '4J4')
        t.save('compute_card_' + str(tier), 'item')

    for punched in (False, True):
        t = Tile()
        t.stamp(0, 3,
                '..hhhhhhhhhhhhh.',
                '.hqqqqqqqqqqqqjh',
                'hqpjjjjjjjjjjpjh',
                'hqppppppppppppjh',
                'hqppppppppppppjh',
                'hqppppppppppppjh',
                'hqppppppppppppjh',
                'hqpjpjpjpjpjppjh',
                'hjjjjjjjjjjjjjih',
                '.hhhhhhhhhhhhhh.')
        if punched:
            t.stamp(2, 5, 'CCCCCCCCCCCC', '...1...11...', '11...1...1.1', '..1.1.1.1...')
        t.save('punched_card' if punched else 'blank_card', 'item')

    t = Tile()
    t.stamp(0, 1,
            '...hhhhhh.......',
            '..hqqqqqph......',
            '.hqpipipjph.....',
            'hqpjjjjjjjph....',
            'hqjhhiihhijh....',
            'hqih..hiijph....',
            'hqih..hijqph....',
            'hpjhhhiipqph....',
            '.hpjiiijqpphhhh.',
            '..hjjjjqpippppjh',
            '...hhhhhpppipijh',
            '........hijjjjih',
            '.........hhhhhh.')
    t.save('paper_tape', 'item')

    t = Tile()
    t.stamp(2, 0,
            '.1111111111.',
            '198888888871',
            '184331133461',
            '183178871431',
            '181798888731',
            '117881168761',
            '117861048761',
            '114768887641',
            '131467776831',
            '143114467931',
            '184433317641',
            '177777777761',
            '133333131131',
            '.1nnnn1nm11.',
            '.1llll1ll1..',
            '..1111.11...')
    t.save('hard_drive', 'item')

    t = Tile()
    t.stamp(4, 0,
            '.222222.',
            '.287772.',
            '.283432.',
            '.287772.',
            '11111111',
            '18DDDDC1',
            '1DCBBBC1',
            '1DC111B1',
            '1DC1E1B1',
            '1DC111B1',
            '1DCBBBC1',
            '1DCCCCB1',
            '1B1ww1B1',
            '1BCCCCB1',
            '.111111.')
    t.save('flash_drive', 'item')

    t = Tile()
    t.stamp(1, 0,
            '.....22.......',
            '..u.2nz2.u....',
            '.v..2my2..v...',
            'v.t..22..t.v..',
            'v.u..82..u.v..',
            '.v...72..v....',
            '..22222222....',
            '.2988888872...',
            '.2800000062...',
            '.280cacc062...',
            '.2700000042...',
            '.2777777742...',
            '.243332oc32...',
            '.2433323332...',
            '.2333333332...',
            '..22222222....')
    t.save('network_connector', 'item')

    t = Tile()
    t.stamp(1, 0,
            '...1111111111.',
            '..1DDDDDDDDD1.',
            '.1CBCBCCCCCB1.',
            '1DBBCCBBBBBB1.',
            '1CBDC000000B1.',
            '1CBBC0w0000B1.',
            '1zzyC00w000B1.',
            '1CCBC0w0ww0B1.',
            '1CBBC000000B1.',
            '1CBBCCCCCCCB1.',
            '1zzynBBBBBBB1.',
            '1BBB111111111.',
            '1B17qppppppi1.',
            '117jjjjrjjj11.',
            '.111111r1111..',
            '.......r......')
    t.save('guide_book', 'item')


def shell(face='3'):
    """Dark gasket, rolled lip and corner highlights shared by the steel housings."""
    t = Tile('2')
    t.rect(1, 1, 14, 14, '4')
    t.rect(1, 1, 13, 13, '8')
    t.rect(2, 2, 13, 13, face)
    t.stamp(1, 1, '98', '88')
    t.stamp(13, 1, '87', '84')
    t.stamp(1, 13, '88', '74')
    t.stamp(13, 13, '74', '43')
    return t


def vent(t, x, y, w, count):
    for i in range(count):
        t.stamp(x, y + i * 2, '1' * w, '4' + '6' * (w - 2) + '3')


def socket(t, x, y, pins):
    t.stamp(x, y, '22222222', '10000001', '10' + pins + '01', '10000001', '47777774')


def machines():
    rack = shell('1')
    for y, lamp in [(2, 'w'), (6, 'c'), (10, 'o')]:
        rack.stamp(3, y, '6777777774', '313137773' + lamp, '3131322233', '1111111111')
    rack.save('cabinet_front')
    t = shell('6')
    t.rect(3, 3, 12, 11, '7')
    t.stamp(4, 4, '88888888', '77777777', '22222222')
    vent(t, 4, 7, 8, 3)
    t.save('cabinet_side')

    t = shell('7')
    for x in (4, 9):
        for y in (4, 6, 8, 10):
            t.stamp(x, y, '333', '888')
    t.save('cabinet_top')

    t = shell()
    vent(t, 4, 3, 8, 2)
    socket(t, 4, 8, 'vcoy')
    t.save('cabinet')

    # Common underside and foot pads for the machines on standoffs.
    t = shell()
    t.rect(3, 3, 12, 12, '1')
    t.rect(4, 4, 11, 11, '4')
    for x in (2, 12):
        for y in (2, 12):
            t.stamp(x, y, '12', '24')
    t.save('machine_top')

    # CRT glass has a discrete curved reflection and a two-pixel block cursor.
    t = shell('1')
    t.stamp(3, 3, '3bbbbbaaa3', 'abbaaaaaaa', 'abadabaaaa', 'aaaccaaaaa',
            'aaaadcaaaa', 'aaaccaaaaa', 'aaacaaddaa', '3aaaaaaaa3')
    t.stamp(3, 11, '7777777777', '232323301c', '4545454301')
    t.save('crt_front')
    t = shell('7')
    t.rect(3, 3, 12, 12, '6')
    for x in (4, 6, 8, 10):
        t.rect(x, 4, x, 7, '2')
        t.rect(x + 1, 4, x + 1, 7, '8')
    t.stamp(4, 10, '33333333', '47777774')
    t.save('crt_side')
    t = shell('7')
    vent(t, 4, 4, 8, 3)
    t.stamp(3, 11, '8888888888')
    t.save('crt_top')
    t = shell('4')
    t.rect(3, 3, 12, 12, '3')
    vent(t, 4, 4, 8, 2)
    socket(t, 4, 9, 'v77c')
    t.save('terminal_crt')

    # One continuous glass surface across a multiblock wall. Keep the bezel on the back.
    t = Tile('0', S='111f2b', L='132432')
    for y in range(0, 16, 2):
        t.rect(0, y, 15, y, 'S')
        t.stamp((15 - y) % 16 - 1, y, 'LL')
    t.save('display_front')
    t = shell('4')
    t.rect(3, 3, 12, 12, '3')
    t.stamp(5, 5, '788887', '811114', '81vw14', '81uv14', '811114', '444444')
    for x in (3, 11):
        for y in (3, 11):
            t.stamp(x, y, '16', '64')
    t.save('display_case')

    # A continuous fanfold sheet above the platen, black key caps on the sloping deck.
    t = shell('2')
    t.stamp(3, 2, 'qppppppppj', 'pippjpppip', 'pppppppppj', 'pihhhhjpip',
            'pppppppppj', 'pihhjhhpip', 'pppppppppj', 'pihhhhjpip', 'pppppppppj',
            'jjjjjjjjji', '3333333333', '6666666666')
    t.rect(2, 9, 2, 12, '7')
    t.rect(13, 9, 13, 12, '7')
    t.save('teletype_front')
    t = shell('6')
    t.stamp(3, 3, '2222222222', '2888888882', '27jjjjjj72', '2422222242')
    t.stamp(2, 8, '222222222222', '2828282828r2', '227272727222', '287222227872', '223777732222')
    t.save('teletype_top')
    t = shell('7')
    t.stamp(3, 4, '3333333333', '3811111183', '3877777783', '3444444443')
    vent(t, 4, 10, 8, 2)
    t.save('teletype_side')
    t = shell('6')
    t.stamp(2, 5, '888888888887', '411111111114', '4131313131c4', '413131313114', '344444444443')
    t.save('terminal_teletype')

    t = shell('1')
    t.stamp(3, 3, '1qqqqqqqq1', 'qppppppppj', 'p1p1pp1ppj', 'pp1pp1p1pj',
            'p1p11ppp1j', 'jjjjjjjjji', '0000000000')
    t.stamp(2, 10, '788888888887', '233333333332', '4777744441w4', '444444444114')
    t.save('punch_front')
    t = shell('6')
    t.stamp(3, 3, '7888888887', '4111111114', '4131313134', '4111111114', '3444444443')
    vent(t, 4, 9, 8, 2)
    t.save('punch_side')
    t = shell('7')
    t.stamp(4, 3, '33333333', '45555554', '78888887', '71111114', '71000014',
            '71333314', '74444444', '33333333', '88888888')
    t.save('punch_top')
    t = shell()
    t.stamp(3, 5, '7888888887', '3111111113', '30jjjjjj03', '3111111113', '4777777774')
    t.save('punch_machine')

    # Copper windings, contact pad and ceramic terminal.
    t = shell('1')
    for x in (2, 11):
        t.stamp(x, 3, '787', *(['nml', 'klk'] * 4), '474')
    t.stamp(5, 2, '477774', '3333z3', '333zy3', '33zz33', '3zz333', 'zzzzzz',
            '333zz3', '33zz33', '3yz333', '3z3333', '333333', '444444')
    t.save('eu_front')
    t = shell()
    for y in (3, 5, 7, 9, 11):
        t.stamp(3, y, 'klmnnmmllk', '1kkkkkkkk1')
    t.rect(6, 2, 6, 13, '8')
    t.rect(7, 2, 8, 13, '6')
    t.rect(9, 2, 9, 13, '4')
    t.save('eu_side')
    t = shell('7')
    t.rect(3, 3, 12, 12, '2')
    t.rect(4, 4, 11, 11, '4')
    t.stamp(5, 5, 'knnnnk', 'nmmlml', 'nmkkml', 'nmkkml', 'nmmmll', 'kllllk')
    t.save('eu_top')
    t = shell()
    t.rect(3, 3, 12, 12, '1')
    t.stamp(4, 4, '44nmmk44', '44nmmk44', 'nnnnmmmm', 'mmnkkmll',
            'mmnkkmll', 'llmmmmll', '44nmll44', '44kllk44')
    t.save('eu_adapter')

    t = shell('7')
    t.stamp(3, 3, '4333333334', '3311111133', '3100000013', '1000000001',
            '10wDvomo01', '10vCBmyl01', '1000000001', '3100000013', '4311111134', '7888888887')
    t.save('port_front')
    t = shell('4')
    t.stamp(3, 3, '1111111111', '1BBBBBBBB1', '1BBDDBBBB1', '1BBBDDBBB1',
            '1DDDDDDDB1', '1BBBDDBBB1', '1BBDDBBBB1', '1BBBBBBBB1', '1111111111')
    t.save('port_side')
    t = shell()
    t.stamp(3, 3, '7888888887', '7111111114', '71uwwwwu14', '71v1111v14',
            '71v1001v14', '71v1001v14', '71v1111v14', '71uvvvvu14', '7111111114', '4444444444')
    t.save('port_top')
    t = shell('1')
    t.rect(3, 3, 12, 12, '6')
    socket(t, 4, 6, 'owwo')
    t.save('logistics_port')

    for face in ('side', 'top', 'bottom'):
        t = shell('4')
        t.rect(3, 3, 12, 12, '2')
        t.rect(4, 4, 11, 11, '3')
        for i in range(3, 13):
            t.stamp(i, i, '64')
            t.stamp(15 - i, i, '64')
        for x in (1, 12):
            for y in (1, 12):
                t.stamp(x, y, '887', '824', '743')
        if face == 'side':
            t.rect(4, 2, 11, 5, '4')
            t.stamp(1, 5, '22222222222222', '88888nzzn88887', '66666y11y66664',
                    '22222y11y22222', '.....1yy1.....')
        elif face == 'top':
            t.stamp(4, 5, '23333332', '38888883', '38111143', '38111143', '34444443', '22222222')
        else:
            for x in (5, 10):
                t.rect(x, 2, x, 13, '1')
        t.save('crate_' + face)


def cables():
    # The long axis of both jackets runs horizontally. Model UVs rotate the strip.
    for body, joint, profile, band, core in [
            ('cable', 'cable_connector', '27tvu1', '384463', 'vw'),
            ('pipe', 'pipe_flange', '28673451', '2nlymlk1', 'on')]:
        t = Tile('2')
        offset = (16 - len(profile)) // 2
        for i, ink in enumerate(profile):
            y = offset + i
            t.rect(0, y, 15, y, ink)
            for x in (1, 14):
                t.stamp(x, y, band[i])
        t.save(body)

        t = Tile('3')
        t.rect(offset, offset, 15 - offset, 15 - offset, '2')
        t.rect(offset + 1, offset + 1, 14 - offset, 14 - offset, '8')
        t.rect(offset + 2, offset + 2, 14 - offset, 14 - offset, '5')
        if offset == 4:
            t.rect(6, 6, 9, 9, '1')
        t.stamp(7, 7, core, core[::-1])
        t.save(joint)


if __name__ == '__main__':
    items()
    machines()
    cables()
