#!/usr/bin/env python3
"""Read-only structural diagnostics, never Mixin/runtime acceptance.

Compare resolvable Java @Inject callback arguments with exact dependency class
method descriptors. Does not execute classes, change sources, or disable hooks.
Reports unsupported source forms explicitly rather than claiming full coverage.
"""
import argparse
import json
from pathlib import Path
import re
import struct
import zipfile

PRIMITIVES = dict(zip(['void','boolean','byte','char','short','int','long','float','double'], 'VZBCSIJFD'))


def class_methods(data):
    pos = 0
    def take(n):
        nonlocal pos
        if n < 0 or pos+n > len(data):
            raise ValueError('Truncated class')
        result = data[pos:pos+n]; pos += n
        return result
    def u2(): return struct.unpack('>H', take(2))[0]
    def u4(): return struct.unpack('>I', take(4))[0]
    if take(4) != b'\xca\xfe\xba\xbe': raise ValueError('Invalid class')
    take(4)
    pool = [None] * u2(); i = 1
    while i < len(pool):
        tag = take(1)[0]
        if tag == 1: pool[i] = take(u2()).decode('utf-8', errors='replace')
        elif tag in (3,4): take(4)
        elif tag in (5,6): take(8); i += 1
        elif tag in (7,8,16,19,20): take(2)
        elif tag in (9,10,11,12,17,18): take(4)
        elif tag == 15: take(3)
        else: raise ValueError('Unknown constant pool tag')
        i += 1
    take(6); take(2*u2())
    def attributes():
        for _ in range(u2()): take(2); take(u4())
    for _ in range(u2()): take(6); attributes()
    methods = []
    for _ in range(u2()):
        take(2); name = pool[u2()]; desc = pool[u2()]; attributes()
        methods.append((name, desc))
    return methods


def descriptor_args(desc):
    if not desc.startswith('(') or ')' not in desc: raise ValueError('Invalid descriptor')
    result = []; i = 1
    while desc[i] != ')':
        start = i
        while desc[i] == '[': i += 1
        if desc[i] == 'L': i = desc.index(';', i)+1
        elif desc[i] in 'ZBCSIJFD': i += 1
        else: raise ValueError('Invalid parameter descriptor')
        result.append(desc[start:i])
    return result


def type_descriptor(value, imports, package):
    value = value.strip(); dimensions = value.count('[]')
    value = value.replace('[]','').strip()
    if value in PRIMITIVES: base = PRIMITIVES[value]
    else:
        first, dot, rest = value.partition('.')
        name = imports.get(first, first)+(dot+rest if dot else '')
        if '.' not in name:
            if name in ['String','Object','Integer','Boolean','Float','Double','Long']: name = 'java.lang.'+name
            else: name = package+'.'+name
        parts = name.split('.')
        split = next((i for i,p in enumerate(parts) if p and p[0].isupper()),len(parts)-1)
        base = 'L'+'/'.join(parts[:split]+['$'.join(parts[split:])])+';'
    return '['*dimensions+base


def source_callbacks(text):
    # Comments are not hook declarations. Java strings in these source forms do
    # not contain comment markers; unsupported declarations are counted below.
    text = re.sub(r'/\*.*?\*/|//[^\n]*', '', text, flags=re.S)
    package = re.search(r'\bpackage\s+([\w.]+)\s*;', text)
    if not package: return [], ['missing package']
    imports = {name.rsplit('.',1)[-1]:name for name in re.findall(r'\bimport\s+([\w.$]+)\s*;', text)}
    owner = re.search(r'@Mixin\s*\(\s*(?:value\s*=\s*)?([\w.$]+)\.class', text)
    count = len(re.findall(r'@Inject\s*\(', text))
    if not count: return [], []
    if not owner: return [], ['unsupported mixin owner']*count
    owner = imports.get(owner[1], owner[1])
    if '.' not in owner: owner = package[1]+'.'+owner
    pattern = r'@Inject\s*\((.*?)\)\s*(?:(?:public|protected|private|static|final)\s+)*void\s+([\w$]+)\s*\((.*?)\)\s*\{'
    results = []; skipped = []
    matches = list(re.finditer(pattern, text, re.S))
    skipped += ['unsupported callback declaration'] * max(0, count-len(matches))
    for match in matches:
        annotation, name, params = match.groups()
        methods = re.search(r'\bmethod\s*=\s*(\{[^}]*\}|"[^"]+")', annotation, re.S)
        if not methods: skipped.append(name+': unsupported selector'); continue
        selectors = re.findall(r'"([^"]+)"', methods[1])
        before = re.split(r'(?:org\.spongepowered\.asm\.mixin\.injection\.callback\.)?\bCallbackInfo(?:Returnable)?\b', params, maxsplit=1)
        if len(before) != 2 or '@' in before[0]:
            skipped.append(name+': unsupported callback parameters'); continue
        captured = re.sub(r'<[^<>]*>', '', before[0])
        if '<' in captured or '>' in captured:
            skipped.append(name+': unsupported nested generic parameters'); continue
        parts = [p.strip() for p in captured.strip().rstrip(',').split(',') if p.strip()]
        args = []
        for part in parts:
            words = part.replace('final ', '').rsplit(None,1)
            if len(words) != 2: break
            args.append(type_descriptor(words[0], imports, package[1]))
        else:
            results.append({'owner':owner,'callback':name,'selectors':selectors,'args':args})
            continue
        skipped.append(name+': unsupported parameter')
    return results, skipped


def source_noninject_selectors(text):
    """Literal target methods only; handler/local/invocation-site semantics need runtime."""
    text = re.sub(r'/\*.*?\*/|//[^\n]*', '', text, flags=re.S)
    kinds = 'ModifyArg|ModifyArgs|ModifyVariable|ModifyConstant|ModifyExpressionValue|WrapOperation|WrapWithCondition|Redirect'
    declarations = list(re.finditer(r'@('+kinds+r')\s*\(', text))
    if not declarations: return [], []
    package = re.search(r'\bpackage\s+([\w.]+)\s*;', text)
    imports = {name.rsplit('.',1)[-1]:name for name in re.findall(r'\bimport\s+([\w.$]+)\s*;', text)}
    owner = re.search(r'@Mixin\s*\(\s*(?:value\s*=\s*)?([\w.$]+)\.class', text)
    if not package or not owner: return [], ['unsupported non-Inject mixin owner']*len(declarations)
    owner = imports.get(owner[1], owner[1])
    if '.' not in owner: owner = package[1]+'.'+owner
    results=[]; skipped=[]
    for declaration in declarations:
        start=declaration.end(); depth=1; quoted=False; escape=False; end=start
        while end < len(text) and depth:
            char=text[end]
            if quoted:
                if escape: escape=False
                elif char=='\\': escape=True
                elif char=='"': quoted=False
            elif char=='"': quoted=True
            elif char=='(': depth+=1
            elif char==')': depth-=1
            end+=1
        annotation=text[start:end-1]
        methods=re.search(r'\bmethod\s*=\s*(\{[^}]*\}|"[^"]+")',annotation,re.S)
        if depth or not methods:
            skipped.append(declaration[1]+': unsupported non-Inject selector'); continue
        results.append({'owner':owner,'callback':'@'+declaration[1],
                        'selectors':re.findall(r'"([^"]+)"',methods[1]),'args':None})
    return results, skipped


def audit(source, classpath):
    archives = []
    try:
        for item in classpath:
            path = Path(item)
            if path.is_file() and path.suffix == '.jar': archives.append(zipfile.ZipFile(path))
        cache = {}; issues = []; skipped = []; checked = 0; noninject_checked = 0
        for file in sorted(source.rglob('*.java')):
            text=file.read_text()
            hooks, unsupported = source_callbacks(text)
            other, unsupported_other = source_noninject_selectors(text)
            hooks += other; unsupported += unsupported_other
            skipped += [{'file':file.name,'reason':reason} for reason in unsupported]
            for hook in hooks:
                owner = hook['owner']; entry = type_descriptor(owner,{},'')[1:-1]+'.class'
                if owner not in cache:
                    cache[owner] = None
                    for archive in archives:
                        try: info = archive.getinfo(entry)
                        except KeyError: continue
                        if info.file_size > 8*1024*1024: raise ValueError('Oversized target class')
                        cache[owner] = class_methods(archive.read(info)); break
                methods = cache[owner]
                if methods is None:
                    skipped.append({'file':file.name,'reason':'target not in dependency archives: '+owner}); continue
                for selector in hook['selectors']:
                    if '*' in selector or ';' in selector.split('(',1)[0]:
                        skipped.append({'file':file.name,'reason':'unsupported selector: '+selector}); continue
                    name = selector.split('(',1)[0]
                    targets = [(n,d) for n,d in methods if n == name and ('(' not in selector or n+d == selector)]
                    if hook['args'] is None: noninject_checked += 1
                    else: checked += 1
                    if not targets or (hook['args'] and not any(descriptor_args(d) == hook['args'] for _,d in targets)):
                        issues.append({'file':file.name,'callback':hook['callback'],'selector':selector,'actual_callback_args':hook['args'],'target_descriptors':[d for _,d in targets], 'same_name_descriptors':[d for n,d in methods if n==name], 'available_methods':[(n,d) for n,d in methods if n not in ['<init>','<clinit>']] if not any(n==name for n,d in methods) else []})
        return {'scope':'Read-only source/dependency descriptor diagnostics, not full Mixin validation or runtime acceptance',
                'checked_selectors':checked,'checked_noninject_target_selectors':noninject_checked,'noninject_scope':'Target method existence only; INVOKE sites, locals, field targets and handler descriptors are NOT validated','issues':issues,'unsupported':skipped,'runtime_accepted':False}
    finally:
        for archive in archives: archive.close()


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument('--source',type=Path,required=True)
    p.add_argument('--classpath-json',type=Path,required=True)
    p.add_argument('--out',type=Path,required=True)
    p.add_argument('--target',required=True)
    a = p.parse_args()
    if not a.source.is_dir(): raise ValueError('Missing source tree')
    report = audit(a.source, json.loads(a.classpath_json.read_text()))
    if not report['checked_selectors']: raise ValueError('No callback selectors checked')
    a.out.write_text(json.dumps(report,indent=2)+'\n')
    text = json.dumps(report,separators=(',',':'))
    if len(text)>24000: raise ValueError('Audit report exceeds annotation budget; inspect JSON artifact')
    for offset in range(0,len(text),3000):
        part = text[offset:offset+3000].replace('%','%25').replace('\r','%0D').replace('\n','%0A')
        print('::notice::NOVA_MIXIN_CALLBACK_AUDIT='+a.target+':'+str(offset)+':'+part)
    print('Structural diagnostic only: checked',report['checked_selectors'],'selectors;',len(report['issues']),'potential mismatches;',len(report['unsupported']),'unsupported forms; NOT runtime acceptance')


if __name__ == '__main__': main()
