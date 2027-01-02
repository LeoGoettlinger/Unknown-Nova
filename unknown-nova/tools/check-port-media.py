#!/usr/bin/env python3
"""Run pure Java media conversion checks without compiling the failing game port or loading native code."""
import argparse
from pathlib import Path
import shutil
import subprocess
import tempfile

ROOT = Path(__file__).resolve().parents[1]


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--java', default='java')
    parser.add_argument('--ecj', type=Path, help='Optional local compiler when only a JRE is installed')
    args = parser.parse_args()
    sources = [ROOT/'ports/shared/src/main/java/net/spectre/client/media/MediaPixels.java',
               ROOT/'ports/tests/java/net/spectre/client/media/MediaPixelsChecks.java']
    with tempfile.TemporaryDirectory(prefix='nova-media-check-') as temp:
        compiler = [args.java, '-jar', str(args.ecj)] if args.ecj else [shutil.which('javac') or 'javac']
        subprocess.run([*compiler, '--release', '25', '-encoding', 'UTF-8', '-d', temp, *map(str, sources)], check=True)
        subprocess.run([args.java, '-cp', temp, 'net.spectre.client.media.MediaPixelsChecks'], check=True)


if __name__ == '__main__':
    main()
