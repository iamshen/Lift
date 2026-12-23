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
        file.write_text(data, encoding='utf8')
kt = 'package app.lift\nimport androidx.compose.ui.graphics.Color\n\n'
sw = 'import SwiftUI\n\n'
for name, color in spec['colors'].items():

    rgb = ', '.join(f'{key}: {int(color[i:i+2],16)}.0/255' for i,key in zip((1,3,5),('red','green','blue')))
    sw += f'let {name} = Color({rgb})\n'
for name, value in spec['preview'].items():
    if name == 'grid':
        kt += 'val gridColors = listOf(' + ', '.join('Color(0xFF'+c[1:]+')' for c in value) + ')\n'
    else:
        kt += f'val {name} = Color(0xFF{value[1:]})\n'
kt += 'val jokes = listOf(' + json.dumps(spec['jokes'],ensure_ascii=False)[1:-1] + ')\n'

for name in ('hold','rest','reps','buttonHeight'):
    kt += f'const val {name} = {spec[name]}\n'
    sw += f'let {name} = {spec[name]}\n'
for name, values in [('limits',list(map(int,spec['badges']))),('names',list(spec['badges'].values())),('tips',spec['tips'])]:
    data = json.dumps(values,ensure_ascii=False)
    kt += f'val {name} = listOf({data[1:-1]})\n'
    sw += f'let {name} = {data}\n'
emit('android/app/src/main/java/app/lift/Tokens.kt',kt)
emit('ios/Lift/Tokens.swift',sw)
from preview import inline_svg
preview = root/'design/index.html'
if preview.is_file():
    page = inline_svg(root, preview.read_text(encoding='utf8'))
    emit('design/index.html',re.sub('const spec=.*',lambda m:'const spec='+json.dumps(spec,ensure_ascii=False,separators=(',',':')),page))
else:
    inline_svg(root)
