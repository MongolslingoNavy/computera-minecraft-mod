"""Pixel masters for the Computera screens. Coordinates use Minecraft GUI units."""

import json
from pathlib import Path
from PIL import Image, ImageDraw

GUI = Path(__file__).resolve().parents[1] / 'src/main/resources/assets/cpera/textures/gui'
EDGE, LIP, SHADE, LIGHT = '#181d24', '#647182', '#3e4754', '#d6dee6'
FACE, STEEL, SLOT, SHINE = '#b8c1cb', '#8692a1', '#727d8b', '#edf6ff'
GLASS, SCAN, CYAN, GOLD = '#0d151c', '#131e28', '#5ee4ff', '#ffbf53'


class Panel:
    def __init__(self, w, h, metal=True):
        self.img = Image.new('RGBA', (w, h))
        self.draw = ImageDraw.Draw(self.img)
        if not metal:
            return
        self.bevel(0, 0, w, h, EDGE, EDGE, LIP)
        self.bevel(2, 2, w - 4, h - 4, SHADE, SHADE, LIGHT)
        self.bevel(3, 3, w - 6, h - 6, LIGHT, '#808b9a', FACE)
        self.bevel(4, 4, w - 8, h - 8, LIGHT, '#9eaab9', FACE)
        for y in range(5, h - 5):
            for x in range(5, w - 5):
                n = (y * 3 + y // 4) % 7 - 3 + (x // 3 + 2 * y) % 3 - 1
                self.img.putpixel((x, y), (184 + n, 193 + n, 203 + n, 255))
        for x in (4, w - 7):
            for y in (4, h - 7):
                self.bevel(x, y, 3, 3, STEEL, LIGHT, SHADE)
                self.draw.line((x, y + 2, x + 2, y), SHADE)

    def box(self, x, y, w, h, color):
        self.draw.rectangle((x, y, x + w - 1, y + h - 1), color)

    def bevel(self, x, y, w, h, bright, shadow, fill):
        self.box(x, y, w, h, shadow)
        self.box(x, y, w - 1, h - 1, bright)
        self.box(x + 1, y + 1, w - 2, h - 2, fill)

    def monitor(self, x, y, w, h):
        self.bevel(x, y, w, h, SHADE, SHINE, EDGE)
        self.bevel(x + 1, y + 1, w - 2, h - 2, GLASS, LIP, GLASS)
        for v in range(y + 3, y + h - 2, 2):
            self.box(x + 2, v, w - 4, 1, SCAN)

    def divider(self, x, y, w):
        self.box(x, y, w, 1, STEEL)
        self.box(x, y + 1, w, 1, LIGHT)

    def lamps(self, x, y):
        self.bevel(x, y, 23, 7, SHADE, LIGHT, EDGE)
        for i, color in enumerate((CYAN, '#61df92', GOLD)):
            self.box(x + 3 + 6 * i, y + 2, 4, 3, color)
            self.box(x + 3 + 6 * i, y + 2, 2, 1, SHINE)

    def save(self, name, border=0):
        p = GUI / (name + '.png')
        p.parent.mkdir(parents=True, exist_ok=True)
        self.img.save(p)
        if border:
            spec = dict(type='nine_slice', width=self.img.width, height=self.img.height,
                        border=border, stretch_inner=True)
            p.with_suffix('.png.mcmeta').write_text(
                json.dumps({'gui': {'scaling': spec}}, indent=2) + '\n', encoding='utf-8')


def controls():
    Panel(24, 24).save('sprites/frame', 7)
    glass = Panel(10, 10, False)
    glass.bevel(0, 0, 10, 10, SHADE, SHINE, EDGE)
    glass.bevel(1, 1, 8, 8, GLASS, LIP, SCAN)
    glass.save('sprites/glass', 2)
    for name, hi, face, low in [
            ('button', '#e1e9f3', '#919fad', '#53606e'),
            ('hover', '#e3fbff', '#9ad9f2', '#347798'),
            ('active', '#173853', '#295f85', '#61d8ff'),
            ('target', '#57390f', '#835023', GOLD)]:
        p = Panel(9, 9, False)
        p.box(0, 0, 9, 9, EDGE)
        p.bevel(1, 1, 7, 7, hi, low, face)
        p.save('sprites/' + name, 2)
    for name in ('slot', 'selected', 'board', 'disk'):
        p = Panel(18, 18, False)
        selected = name == 'selected'
        p.bevel(0, 0, 18, 18, GOLD if selected else '#39424f', GOLD if selected else '#d0d9e2', SLOT)
        p.box(1, 1, 16, 1, '#646e7a')
        p.box(1, 1, 1, 16, '#646e7a')
        if name == 'board':
            p.box(3, 4, 12, 9, '#586473')
            p.box(4, 5, 10, 7, STEEL)
            p.box(5, 6, 5, 5, LIP)
            p.box(11, 7, 2, 1, SHADE)
            p.box(11, 9, 2, 1, SHADE)
            for i in range(5):
                p.box(5 + 2 * i, 13, 1, 1, STEEL)
        if name == 'disk':
            p.box(4, 3, 10, 12, '#586473')
            p.draw.ellipse((5, 4, 12, 11), STEEL)
            p.box(8, 7, 2, 2, LIP)
            p.box(6, 13, 6, 1, STEEL)
        p.save('sprites/' + name)


def containers():
    p = Panel(176, 166)
    p.lamps(140, 8)
    p.divider(8, 16, 160)
    p.monitor(50, 41, 101, 26)
    p.monitor(154, 19, 14, 48)
    for y in range(24, 65, 4):
        p.box(157, y, 7, 2, '#293b4b')
    p.divider(8, 68, 160)
    p.save('cabinet')

    p = Panel(176, 222)
    p.monitor(113, 4, 34, 12)
    p.divider(8, 126, 160)
    p.save('crate')

    p = Panel(160, 56)
    p.monitor(24, 5, 112, 23)
    progress = Panel(28, 12, False)
    for i in range(3):
        x = 65 + 10 * i
        progress.draw.line((x - 64, 2, x - 60, 6, x - 64, 10), SHINE, 2)
        p.draw.line((x, 12, x + 4, 16, x, 20), (SHADE, '#398cac', CYAN)[i], 2)
    p.save('card_punch')
    progress.save('card_punch_progress')


def consoles():
    p = Panel(420, 244)
    p.monitor(96, 6, 204, 18)
    p.divider(8, 27, 404)
    p.monitor(7, 45, 278, 95)
    p.monitor(7, 144, 406, 69)
    p.save('crt')

    p = Panel(420, 244)
    p.lamps(384, 8)
    p.divider(8, 20, 404)
    p.divider(8, 178, 404)
    p.monitor(8, 183, 404, 29)
    # Recess between the two banks. Empty space leaves room for dissimilar container sizes.
    p.bevel(202, 94, 16, 47, LIP, LIGHT, SHADE)
    for i in range(5):
        p.box(205, 99 + 8 * i, 10, 3, EDGE)
        p.box(205, 102 + 8 * i, 10, 1, STEEL)
    p.save('logistics')

    p = Panel(400, 230)
    p.monitor(7, 26, 311, 111)
    p.divider(8, 20, 384)
    p.divider(8, 198, 384)
    p.lamps(364, 209)
    p.save('automation')

    p = Panel(188, 152)
    p.divider(6, 20, 176)
    p.save('picker')

    p = Panel(340, 214)
    p.monitor(8, 24, 324, 154)
    p.save('display')

    p = Panel(380, 220)
    p.lamps(344, 9)
    p.divider(8, 23, 364)
    p.monitor(7, 41, 208, 139)
    p.save('displays')

    p = Panel(380, 230)
    p.lamps(344, 9)
    p.bevel(8, 22, 364, 175, LIP, SHINE, '#e6edf0')
    for y in range(26, 192, 10):
        p.box(10, y + 8, 360, 1, '#d9e2e8')
        p.box(363, y + 2, 4, 4, '#93a2b1')
        p.box(364, y + 3, 3, 3, LIP)
    p.save('guide')


if __name__ == '__main__':
    controls()
    containers()
    consoles()
