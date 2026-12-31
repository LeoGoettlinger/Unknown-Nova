#!/usr/bin/env python3
"""Derive installed Nova assets from the user-selected artwork. Requires Pillow==11.3.0.
Run from any directory. Does not generate new artwork or modify source archives/backups.
"""
import base64
import hashlib
import json
from pathlib import Path
from PIL import Image, ImageOps

ROOT = Path(__file__).resolve().parents[1]
MASTER = ROOT / 'branding/nova-logo-master.png'
MOD = ROOT / 'unknown-nova/Spectre-26.2/src/main/resources/assets'


def build():
    # Fixed bounds of the selected angular N; discard presentation background, not the artwork.
    artwork = Image.open(MASTER).convert('RGBA').crop((548, 229, 860, 541))
    pixels = []
    for r, g, b, a in artwork.getdata():
        alpha = round(255 * max(0, min(1, (b - 40) / 35)))
        pixels.append((r, g, b, alpha))
    artwork.putdata(pixels)
    logo = Image.new('RGBA', (1024, 1024))
    artwork = artwork.resize((832, 832), Image.Resampling.LANCZOS)
    logo.alpha_composite(artwork, (96, 96))
    outputs = {}

    def save(image, path, **kwargs):
        path = ROOT / path
        path.parent.mkdir(parents=True, exist_ok=True)
        image.save(path, **kwargs)
        outputs[str(path.relative_to(ROOT))] = hashlib.sha256(path.read_bytes()).hexdigest()

    save(logo, 'unknown-nova/Spectre-26.2/src/main/resources/assets/unknownnova/logo.png')
    save(logo.resize((512, 512), Image.Resampling.LANCZOS), 'launcher/ui/public/nova.png')
    save(logo, 'launcher/icon.png')
    for size in (16, 32, 48, 64, 128, 256):
        save(logo.resize((size, size), Image.Resampling.LANCZOS),
             f'unknown-nova/Spectre-26.2/src/main/resources/assets/unknownnova/icons/icon_{size}.png')
    icon_dir = ROOT / 'launcher/crates/launcher/icons'
    for path in sorted(icon_dir.glob('*.png')):
        size = Image.open(path).size
        save(logo.resize(size, Image.Resampling.LANCZOS), str(path.relative_to(ROOT)))
    save(logo, 'launcher/crates/launcher/icons/icon.ico', sizes=[(n, n) for n in (16, 24, 32, 48, 64, 128, 256)])
    save(logo, 'launcher/crates/launcher/icons/icon.icns')
    # Keep the existing optional menu artwork, but derive a plum version, leaving upstream untouched.
    old = Image.open(MOD / 'spectre/textures/gui/spectre_backdrop.png').convert('RGB')
    backdrop = ImageOps.colorize(ImageOps.grayscale(old), '#100d19', '#b18ae8')
    save(backdrop, 'unknown-nova/Spectre-26.2/src/main/resources/assets/unknownnova/backdrop.png')
    encoded = base64.b64encode((ROOT / 'launcher/ui/public/nova.png').read_bytes()).decode()
    path = ROOT / 'launcher/ui/public/img/logo.svg'
    path.write_text('<svg xmlns="http://www.w3.org/2000/svg" width="106.638" height="40" viewBox="0 0 106.638 40" role="img" aria-label="Unknown Nova">'
                    f'<image href="data:image/png;base64,{encoded}" width="40" height="40"/>'
                    '<text x="43" y="25" fill="#c4a2fa" font-family="sans-serif" font-size="19" font-weight="700">NOVA</text></svg>\n')
    outputs[str(path.relative_to(ROOT))] = hashlib.sha256(path.read_bytes()).hexdigest()
    (ROOT / 'branding/ASSETS.json').write_text(json.dumps({
        'schema': 1, 'master': 'branding/nova-logo-master.png',
        'master_sha256': hashlib.sha256(MASTER.read_bytes()).hexdigest(),
        'selection': 'User-selected option 2; no further alternatives generated.',
        'method': 'Fixed crop, dark-background alpha removal, Lanczos resizing; Pillow 11.3.0.',
        'outputs': outputs, 'runtime_visual_acceptance': False,
    }, indent=2) + '\n')


if __name__ == '__main__':
    build()
