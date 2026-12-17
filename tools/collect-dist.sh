#!/usr/bin/env sh
# Collects Vellum jars into dist/ (root 1.21.11 build plus every versions/mc-* build when
# present), verifies all 48 jars, and writes dist/manifest.json. Existing jars in dist/ are
# validated as-is when no build output is available.
set -eu
cd "$(dirname "$0")/.."
mkdir -p dist

if [ -f build/libs/vellum-1.0.0.jar ]; then
    cp build/libs/vellum-1.0.0.jar dist/vellum-1.0.0.jar
fi
for dir in versions/mc-*; do
    [ -d "$dir" ] || continue
    mc=${dir#versions/mc-}
    jar="$dir/build/libs/vellum-1.0.0+$mc.jar"
    if [ -f "$jar" ]; then
        cp "$jar" "dist/vellum-1.0.0+$mc.jar"
    fi
done

python3 - <<'PY'
import json
import sys
import zipfile
from pathlib import Path

ROOT = Path('.')
LEGACY = {'1.9.4', '1.10.2', '1.11.2', '1.12.2', '1.13.2'}
JAVA_MAJOR = {8: 52, 16: 60, 17: 61, 21: 65}
ENTRY = 'dev.vellum.Vellum'

expected = {}
for d in sorted((ROOT / 'versions').glob('mc-*')):
    mc = d.name[3:]
    props = {}
    for line in (d / 'gradle.properties').read_text(encoding='utf-8').splitlines():
        line = line.strip()
        if line and not line.startswith('#') and '=' in line:
            key, value = line.split('=', 1)
            props[key.strip()] = value.strip()
    expected[mc] = {
        'jar': 'vellum-1.0.0+%s.jar' % mc,
        'version': '1.0.0+%s' % mc,
        'minecraft': mc,
        'java': '>=' + props['java_version'],
        'java_major': props['java_version'],
        'fabricloader': '>=' + props['loader_floor'],
        'api': {'fabric': 'fabric-api', 'legacy-fabric': 'legacy-fabric-api'}.get(props.get('api_kind', 'none')),
        'mixins': bool(props.get('mixins_json', '').strip()),
    }
expected['1.21.11'] = {
    'jar': 'vellum-1.0.0.jar',
    'version': '1.0.0',
    'minecraft': '~1.21.11',
    'java': '>=21',
    'java_major': '21',
    'fabricloader': '>=0.19.5',
    'api': 'fabric-api',
    'mixins': False,
}

def mc_key(version):
    return tuple(int(part) for part in version.split('.'))

problems = []
dist = ROOT / 'dist'
actual_jars = sorted(p.name for p in dist.glob('*.jar'))
expected_jars = sorted(row['jar'] for row in expected.values())
if actual_jars != expected_jars:
    missing = sorted(set(expected_jars) - set(actual_jars))
    extra = sorted(set(actual_jars) - set(expected_jars))
    problems.append('dist jar set mismatch; missing=%s extra=%s' % (missing, extra))

manifest = []
for mc in sorted(expected, key=mc_key):
    row = expected[mc]
    path = dist / row['jar']
    if not path.is_file():
        continue
    problems_here = []
    try:
        with zipfile.ZipFile(path) as z:
            names = set(z.namelist())
            meta = json.loads(z.read('fabric.mod.json').decode('utf-8'))
            depends = meta.get('depends', {})
            if meta.get('id') != 'vellum':
                problems_here.append('mod id %r' % meta.get('id'))
            if meta.get('version') != row['version']:
                problems_here.append('version %r != %r' % (meta.get('version'), row['version']))
            if meta.get('environment') != 'client':
                problems_here.append('environment %r' % meta.get('environment'))
            if ENTRY not in meta.get('entrypoints', {}).get('client', []):
                problems_here.append('client entrypoint missing')
            if depends.get('minecraft') != row['minecraft']:
                problems_here.append('minecraft %r != %r' % (depends.get('minecraft'), row['minecraft']))
            if depends.get('java') != row['java']:
                problems_here.append('java %r != %r' % (depends.get('java'), row['java']))
            if depends.get('fabricloader') != row['fabricloader']:
                problems_here.append('fabricloader %r != %r' % (depends.get('fabricloader'), row['fabricloader']))
            for api in ('fabric-api', 'legacy-fabric-api'):
                if (api == row['api']) != (api in depends):
                    problems_here.append('%s dependency %s' % (api, 'missing' if api == row['api'] else 'unexpected'))
            if row['mixins']:
                mixins = meta.get('mixins') or []
                if not any(item.get('config') == 'vellum.mixins.json' for item in mixins if isinstance(item, dict)):
                    problems_here.append('mixins config missing from fabric.mod.json')
                if 'vellum.mixins.json' not in names:
                    problems_here.append('vellum.mixins.json missing from jar')
            class_path = ENTRY.replace('.', '/') + '.class'
            if class_path not in names:
                problems_here.append('entrypoint class missing')
            else:
                major = int.from_bytes(z.read(class_path)[6:8], 'big')
                want_major = JAVA_MAJOR[int(row['java_major'])]
                if major != want_major:
                    problems_here.append('class major %d != %d' % (major, want_major))
            if sum(1 for n in names if n.startswith('assets/vellum/')) < 30:
                problems_here.append('assets missing')
            if sum(1 for n in names if 'LICENSE' in n) < 2:
                problems_here.append('licences missing')
    except (KeyError, ValueError, zipfile.BadZipFile) as exc:
        problems_here.append('unreadable jar: %s' % exc)
    if problems_here:
        problems.append('%s: %s' % (row['jar'], '; '.join(problems_here)))
    manifest.append({
        'jar': row['jar'],
        'version': row['version'],
        'minecraft': mc,
        'loader': 'legacy-fabric' if mc in LEGACY else 'fabric',
        'java': row['java'],
        'fabricloader': row['fabricloader'],
        'dependencies': [row['api']] if row['api'] else [],
    })

if len(expected) != 48:
    problems.append('expected 48 Minecraft versions, found %d' % len(expected))
if problems:
    for problem in problems:
        print('FAIL', problem)
    sys.exit(1)

with open(dist / 'manifest.json', 'w', encoding='utf-8') as out:
    json.dump(manifest, out, indent=2)
    out.write('\n')
print('Verified %d jars; manifest at dist/manifest.json' % len(manifest))
PY
