"""Offline sanity checks for Computera recipes, item models and generated textures."""

import json
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / 'src/main/resources'
ASSETS = RES / 'assets/cpera'
TAG = 'data/cpera/tags/item/copper_conductors.json'


def read(path):
    return json.loads(path.read_text(encoding='utf-8'))


def check_wiring():
    tag = read(ROOT / 'src/generated/resources' / TAG)
    assert tag['values'] == [{'id': 'mhera:copper_cable', 'required': False}], tag
    standalone = read(RES / 'data_packs/standalone_copper' / TAG)
    assert '#c:ingots/copper' in standalone['values']
    recipes = RES / 'data/cpera/recipe'
    uses = set()
    for path in recipes.glob('*.json'):
        recipe = read(path)
        inputs = list(recipe.get('key', {}).values()) + recipe.get('ingredients', [])
        assert '#c:wires/copper' not in inputs, path
        if '#cpera:copper_conductors' in inputs:
            uses.add(path.stem)
    assert uses >= {'cabinet', 'cable', 'compute_card_1', 'display_panel', 'eu_adapter', 'flash_drive',
                    'hard_drive', 'logistics_pipe', 'logistics_port', 'network_connector',
                    'punch_machine', 'terminal_crt', 'terminal_teletype'}, uses
    for folder in [RES, ROOT / 'src/generated/resources']:
        for path in folder.rglob('*.json'):
            assert 'copper_wire' not in path.name and 'cpera:copper_wire' not in path.read_text(encoding='utf-8'), path
    print(f'{len(uses)} wiring recipes, uninsulated cable and standalone fallback checked')


def model_textures(location):
    textures = {}
    while location.startswith('cpera:'):
        model = read(ASSETS / 'models' / (location.split(':')[1] + '.json'))
        textures = {**model.get('textures', {}), **textures}
        location = model.get('parent', '')
    return [t.split(':')[1] for t in textures.values() if t.startswith('cpera:')]


def check_art():
    # A single baked item cannot mix the blocks and items atlases on 26.1.2.
    items = list((ASSETS / 'items').glob('*.json'))
    for item in items:
        paths = model_textures(read(item)['model']['model'])
        assert len({p.split('/')[0] for p in paths}) == 1, (item, paths)
    for model in (ASSETS / 'models').glob('*/*.json'):
        for ref in read(model).get('textures', {}).values():
            if ref.startswith('cpera:'):
                assert (ASSETS / 'textures' / (ref.split(':')[1] + '.png')).is_file(), (model, ref)
    images = list((ASSETS / 'textures').rglob('*.png'))
    for path in images:
        with Image.open(path) as image:
            image.load()
            if path.parent.name in ('block', 'item'):
                assert image.size == (16, 16), path
                assert image.convert('RGBA').getchannel('A').getextrema() == (
                    (255, 255) if path.parent.name == 'block' else (0, 255)), path
    assert read(ASSETS / 'lang/zh_cn.json').keys() == read(ASSETS / 'lang/en_us.json').keys()
    print(f'{len(items)} item definitions and {len(images)} textures checked')


if __name__ == '__main__':
    check_wiring()
    check_art()
