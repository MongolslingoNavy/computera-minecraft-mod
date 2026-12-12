"""Generate cable and pipe models. Rotate the jacket UV so its stripe follows the run."""

import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1] / 'src/main/resources/assets/cpera/models/block'
DIRECTIONS = {'west': (0, False), 'east': (0, True), 'down': (1, False),
              'up': (1, True), 'north': (2, False), 'south': (2, True)}


def element(start, end, axis=None):
    faces = {}
    for face, (normal, _) in DIRECTIONS.items():
        if axis is None or normal == axis:
            faces[face] = {'texture': '#joint'}
        else:
            # Up/down faces use X/Z coordinates, vertical faces use X/Y or Z/Y.
            faces[face] = {'texture': '#all'}
            if axis == 1 or (axis == 2 and normal == 1):
                # Automatic UVs sample the top/bottom of the tile on these faces.
                # Select the central six/eight-pixel band before rotating it.
                u0, u1 = start[axis], end[axis]
                if axis == 1 or face == 'down':
                    u0, u1 = 16 - u1, 16 - u0
                faces[face]['uv'] = [u0, start[0], u1, end[0]]
                faces[face]['rotation'] = 90
    return {'from': start, 'to': end, 'faces': faces}


def generate(name, joint, inset, item):
    textures = {'all': f'cpera:block/{name}', 'joint': f'cpera:block/{joint}',
                'particle': f'cpera:block/{name}'}

    def save(filename, elements, **extra):
        data = {'textures': textures, 'elements': elements, **extra}
        (ROOT / (filename + '.json')).write_text(json.dumps(data, indent=2) + '\n', encoding='utf-8')

    low, high = [inset] * 3, [16 - inset] * 3
    hub = element(low, high)
    save(name + '_core', [hub])
    arms = {}
    for direction, (axis, positive) in DIRECTIONS.items():
        start, end = low.copy(), high.copy()
        start[axis], end[axis] = (high[axis], 16) if positive else (0, low[axis])
        arm = element(start, end, axis)
        # Faces where the arm meets its own hub are internal.
        del arm['faces'][next(d for d, axes in DIRECTIONS.items() if axes == (axis, not positive))]
        arms[direction] = arm
        save(name + '_arm_' + direction, [arm])

    save(item, [hub, arms['east'], arms['west']], display={
        'gui': {'rotation': [25, 215, 0], 'translation': [0, 0, 0], 'scale': [.81] * 3}})


if __name__ == '__main__':
    generate('cable', 'cable_connector', 5, 'cable')
    generate('pipe', 'pipe_flange', 4, 'logistics_pipe')
