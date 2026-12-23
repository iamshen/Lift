"""Run with Python 3.10+. Generates platform constants and preview data."""
import json, sys, re
from pathlib import Path
root = Path(__file__).resolve().parents[1]
spec = json.loads((root/'design/tokens.json').read_text(encoding='utf8'))
def emit(path, data):
    file = root/path
    if '--check' in sys.argv:
        if not file.exists() or file.read_text(encoding='utf8') != data:
            sys.exit(f'Run python tools/generate.py to update {path}')
    else:
        file.parent.mkdir(parents=True, exist_ok=True)
        file.write_text(data, encoding='utf8')
kt = 'package app.lift\nimport androidx.compose.ui.graphics.Color\n\n'
sw = 'import SwiftUI\n\n'
def swift_color(color):
    rgb = ', '.join(f'{key}: {int(color[i:i+2],16)}.0/255' for i,key in zip((1,3,5),('red','green','blue')))
    return f'Color({rgb})'
for name, value in spec['preview'].items():
    if name == 'grid':
        sw += 'let gridColors = [' + ', '.join(map(swift_color, value)) + ']\n'
        kt += 'val gridColors = listOf(' + ', '.join('Color(0xFF'+c[1:]+')' for c in value) + ')\n'
    else:
        sw += f'let {name} = {swift_color(value)}\n'
        kt += f'val {name} = Color(0xFF{value[1:]})\n'
kt += 'val jokes = listOf(' + json.dumps(spec['jokes'],ensure_ascii=False)[1:-1] + ')\n'
sw += 'let jokes = ' + json.dumps(spec['jokes'],ensure_ascii=False) + '\n'

for name in ('hold','rest','reps','buttonHeight'):
    kt += f'const val {name} = {spec[name]}\n'
    sw += f'let {name} = {spec[name]}\n'
for name, values in [('limits',list(map(int,spec['badges']))),('names',list(spec['badges'].values())),('tips',spec['tips'])]:
    data = json.dumps(values,ensure_ascii=False)
    kt += f'val {name} = listOf({data[1:-1]})\n'
    sw += f'let {name} = {data}\n'
emit('android/app/src/main/java/app/lift/Tokens.kt',kt)
emit('ios/Lift/Tokens.swift',sw)
catalog = Path('ios/Lift/Artwork.xcassets')
info = {'info': {'version': 1, 'author': 'xcode'}}
emit(catalog/'Contents.json', json.dumps(info)+'\n')
for svg in sorted((root/'design/svg').glob('*.svg')):
    folder = catalog/(svg.stem+'.imageset')
    meta = dict(info, images=[dict(filename=svg.name, idiom='universal')],
                properties={'preserves-vector-representation': True})
    emit(folder/'Contents.json', json.dumps(meta, indent=2)+'\n')
    emit(folder/svg.name, svg.read_text(encoding='utf8').replace('currentColor',spec['preview']['ink']))
from preview import inline_svg
preview = root/'design/index.html'
if preview.is_file():
    page = inline_svg(root, preview.read_text(encoding='utf8'))
    emit('design/index.html',re.sub('const spec=.*',lambda m:'const spec='+json.dumps(spec,ensure_ascii=False,separators=(',',':')),page))
else:
    inline_svg(root)
