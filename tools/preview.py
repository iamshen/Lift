"""Inline trusted, local SVG artwork for file:// previews."""
import re
from xml.etree import ElementTree

def inline_svg(root, page=None):
    folder = root / 'design/svg'
    license_text = (folder / 'LICENSE-lucide.txt').read_text(encoding='utf8')
    parts = ['<!-- svg-start -->', '<!-- Lucide\n'+license_text+'-->',
             '<svg xmlns="http://www.w3.org/2000/svg" style="display:none" aria-hidden="true"><defs>']
    for file in sorted(folder.glob('*.svg')):
        text = file.read_text(encoding='utf8').strip()
        node = ElementTree.fromstring(text)
        if node.tag != '{http://www.w3.org/2000/svg}svg' or not node.get('viewBox'):
            raise ValueError(file)
        body = text.split('>',1)[1].rsplit('</svg>',1)[0]
        if file.stem.startswith('badge-'):
            body = '<circle cx="60" cy="60" r="59" fill="#fffdf7"/>' + body
        parts.append(f'<symbol id="i-{file.stem}" viewBox="{node.get("viewBox")}">{body}</symbol>')
    parts.append('</defs></svg><!-- svg-end -->')
    if page is None:
        return  # Validate SVG sources even without a local preview.
    result, count = re.subn('<!-- svg-start -->.*?<!-- svg-end -->',lambda _: '\n'.join(parts),page,flags=re.S)
    if count != 1:
        raise ValueError('Missing SVG block in design/index.html')
    return result
