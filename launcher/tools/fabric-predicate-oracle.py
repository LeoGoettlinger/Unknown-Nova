#!/usr/bin/env python3
"""CI-only pinned upstream Java predicate oracle; never imported by the launcher.

Download only the fixed hash-pinned Fabric source archive, copy 20 named regular
Java files without modifying them, and compile the original predicate/version
implementation. No Gradle, upstream build scripts, JARs or mods are executed.
Rust's dedicated ignored test consumes the evidence in a separate explicit step.
"""
import argparse
import base64
import hashlib
import io
import json
from pathlib import Path
import subprocess
import tarfile
import tempfile
import urllib.request

ROOT = Path(__file__).resolve().parents[1]
MANIFEST = Path(__file__).with_name('fixtures')/'fabric-oracle-sources.json'
VECTORS = ROOT/'crates/nova-core/tests/fixtures/fabric-stable-predicates.json'
COMMIT = '35b0b1c0268eb5f9d377322db491b0bb436541a8'
ARCHIVE_SHA256 = '849ae69afd89efb936019275b3900c7b2c91b70116a03b54c0a5efa641f4890f'
URL = f'https://codeload.github.com/FabricMC/fabric-loader/tar.gz/{COMMIT}'
MAX_ARCHIVE = 1024*1024
MAX_SOURCE = 128*1024

JAVA = r'''import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.VersionParsingException;
import net.fabricmc.loader.api.metadata.version.VersionPredicate;

public final class NovaFabricPredicateOracle {
    public static void main(String[] args) throws Exception {
        BufferedReader input = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        String line;
        int expected = 0;
        while ((line = input.readLine()) != null) {
            String[] parts = line.split("\t", -1);
            if (parts.length != 3 || !parts[0].equals(Integer.toString(expected++))) throw new IOException("Invalid case framing");
            String actual = new String(Base64.getDecoder().decode(parts[1]), StandardCharsets.UTF_8);
            String requirement = new String(Base64.getDecoder().decode(parts[2]), StandardCharsets.UTF_8);
            String result;
            try {
                result = VersionPredicate.parse(requirement).test(Version.parse(actual)) ? "matches" : "does_not_match";
            } catch (VersionParsingException | IllegalArgumentException | AssertionError error) {
                result = "error";
            }
            System.out.println(parts[0] + "\t" + result);
        }
    }
}
'''


class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        raise ValueError('Pinned oracle source download must not redirect')


def download():
    request = urllib.request.Request(URL, headers={'User-Agent': 'Unknown-Nova-CI-predicate-oracle'})
    with urllib.request.build_opener(NoRedirect).open(request, timeout=30) as response:
        if response.status != 200 or response.geturl() != URL:
            raise ValueError('Unexpected oracle source response')
        raw = response.read(MAX_ARCHIVE+1)
    if len(raw) > MAX_ARCHIVE or hashlib.sha256(raw).hexdigest() != ARCHIVE_SHA256:
        raise ValueError('Oracle source archive size/hash mismatch')
    return raw


def copy_sources(raw, destination, manifest):
    if len(raw) > MAX_ARCHIVE or hashlib.sha256(raw).hexdigest() != ARCHIVE_SHA256:
        raise ValueError('Oracle source archive size/hash mismatch')
    if manifest.get('schema') != 1 or manifest.get('loader') != '0.19.3' or manifest.get('commit') != COMMIT or manifest.get('archive_sha256') != ARCHIVE_SHA256 or len(manifest.get('sources', {})) != 20:
        raise ValueError('Invalid pinned oracle manifest')
    copied = []
    # Never extractall: no archive names are used as output paths.
    with tarfile.open(fileobj=io.BytesIO(raw), mode='r:gz') as archive:
        members = archive.getmembers()
        if len(members) > 4096:
            raise ValueError('Too many oracle archive entries')
        for name, digest in manifest['sources'].items():
            if not name.startswith(('src/main/java/net/fabricmc/', 'src/main/legacyJava/net/fabricmc/')) or not name.endswith('.java') or '..' in name.split('/') or '\\' in name:
                raise ValueError('Invalid oracle source path')
            matches = [m for m in members if m.name == f'fabric-loader-{COMMIT}/{name}']
            if len(matches) != 1 or not matches[0].isfile() or not 0 < matches[0].size <= MAX_SOURCE:
                raise ValueError('Missing/duplicate/nonregular oracle source')
            content = archive.extractfile(matches[0]).read(MAX_SOURCE+1)
            if len(content) != matches[0].size or hashlib.sha256(content).hexdigest() != digest:
                raise ValueError('Oracle Java source hash mismatch')
            target = destination/name
            target.parent.mkdir(parents=True, exist_ok=True)
            with target.open('xb') as output:
                output.write(content)
            copied.append(target)
    return copied


def corpus(vectors):
    if vectors.get('loader') != '0.19.3' or vectors.get('upstream_commit') != COMMIT or len(vectors.get('cases', [])) != 182:
        raise ValueError('Wrong Nova predicate vector pin/count')
    actuals = [str(a) for a in range(3)] + [f'{a}.{b}' for a in range(3) for b in [0, 1, 2, 19, 20]]
    actuals += [f'{a}.{b}.{c}' for a in range(3) for b in [0, 1, 2, 19, 20] for c in [0, 1, 3]]
    actuals += ['1.2.3.4', '999999999.999999999', '1.2-beta', '1.2+build', 'named', '01']
    actuals += ['1.0-alpha', '1.0-alpha.1', '1.0-alpha.2', '1.0-alpha.10', '1.0-alpha.beta', '1.0-beta', '1.0-rc.1', '1.0-rc.2+build.7', '1.0+other', '0.20-beta', '1.0-0', '1.0-01', '1.0-', '1.0+', '1.0+bad_build', '1.0-a-b', '1.0-99999999999999999999999999999999', '1.0-beta.x+build.X']
    refs = ['0', '0.0.1', '0.18', '0.19.3', '0.20', '1', '1.0', '1.2', '1.2.3', '1.2.3.4', '2', '2.1', '999999999']
    refs += ['1.0-alpha', '1.0-alpha.1', '1.0-alpha.2', '1.0-alpha.10', '1.0-alpha.beta', '1.0-beta', '1.0-rc.1', '1.0-rc.2+build.7', '1.0+other', '0.20-beta', '1.0-0', '1.0-01', '1.0-', '1.0+bad_build', '1.0-beta.x+other.x']
    requirements = [op+ref for ref in refs for op in ['', '=', '>', '>=', '<', '<=', '^', '~']]
    requirements += [f'{prefix}.{wild}' for prefix in ['0', '0.19', '1', '1.0', '1.2', '2', '2.1'] for wild in ['x', 'X', '*', 'x.x']]
    requirements += ['*', '* *', '>=1 <2', '^0.18 <0.20', '~1 >=1.0.1', '1.x <1.2', '>2 ^1-beta', '>=1.x', '1.2.3.x', '^1-beta', '~1+build', '1 || 2', '1.x.2']
    pairs = list(dict.fromkeys([(c['actual'], c['requirement']) for c in vectors['cases']] + [(a, r) for a in actuals for r in requirements]))
    if not 20000 <= len(pairs) <= 40000 or any(len(a) > 128 or len(r) > 128 for a, r in pairs):
        raise ValueError('Invalid oracle corpus bounds')
    return pairs


def request_text(pairs):
    def encoded(value):
        return base64.b64encode(value.encode('utf-8')).decode('ascii')
    return ''.join(f'{i}\t{encoded(a)}\t{encoded(r)}\n' for i, (a, r) in enumerate(pairs))


def parse_output(text, pairs):
    lines = text.splitlines()
    if len(lines) != len(pairs):
        raise ValueError('Missing/extra Java oracle results')
    rows = []
    for index, (line, (actual, requirement)) in enumerate(zip(lines, pairs)):
        parts = line.split('\t')
        if len(parts) != 2 or parts[0] != str(index) or parts[1] not in ['matches', 'does_not_match', 'error']:
            raise ValueError('Invalid/reordered Java oracle result')
        rows.append({'actual': actual, 'requirement': requirement, 'upstream_result': parts[1]})
    return rows


def run(output):
    if output.exists() or output.is_symlink() or not output.parent.is_dir():
        raise ValueError('Oracle evidence requires a new file in an existing directory')
    manifest = json.loads(MANIFEST.read_text(encoding='utf-8'))
    vectors = json.loads(VECTORS.read_text(encoding='utf-8'))
    pairs = corpus(vectors)
    with tempfile.TemporaryDirectory(prefix='nova-fabric-oracle-') as temporary:
        root = Path(temporary)
        sources = copy_sources(download(), root, manifest)
        harness = root/'NovaFabricPredicateOracle.java'
        harness.write_text(JAVA, encoding='utf-8')
        classes = root/'classes'
        classes.mkdir()
        subprocess.run(['javac', '-encoding', 'UTF-8', '-proc:none', '-d', str(classes), *map(str, sources), str(harness)], check=True, timeout=60)
        result = subprocess.run(['java', '-ea', '-Xmx128m', '-cp', str(classes), 'NovaFabricPredicateOracle'], input=request_text(pairs), capture_output=True, text=True, encoding='utf-8', check=True, timeout=60)
        rows = parse_output(result.stdout, pairs)
    # The golden supported subset must agree with the original implementation too.
    by_pair = {(r['actual'], r['requirement']): r['upstream_result'] for r in rows}
    for case in vectors['cases']:
        if case['result'] != 'unknown' and by_pair[(case['actual'], case['requirement'])] != case['result']:
            raise ValueError(f'Pinned Fabric disagrees with fixed Nova vector: {case}')
    evidence = {'schema': 1, 'loader': '0.19.3', 'upstream_commit': COMMIT, 'archive_sha256': ARCHIVE_SHA256,
                'source_files': len(sources), 'case_count': len(rows), 'cases': rows}
    with output.open('x', encoding='utf-8') as file:
        json.dump(evidence, file, ensure_ascii=False, separators=(',', ':'))
        file.write('\n')
    print(f'PASS original Fabric 0.19.3 Java oracle: {len(rows)} cases; Rust differential test still required')


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--output', required=True, type=Path)
    run(parser.parse_args().output)
