#!/usr/bin/env sh
# Copies the single 1.21.11 Vellum jar into dist/, verifies its metadata, and writes dist/manifest.json.
set -eu
cd "$(dirname "$0")/.."
rm -rf dist
mkdir -p dist
jar="build/libs/vellum-1.0.0.jar"
if [ ! -f "$jar" ]; then
    echo "FAIL missing $jar; run ./gradlew build first"
    exit 1
fi
cp "$jar" "dist/vellum-1.0.0.jar"
python3 - <<'PY'
import json
import os
import subprocess
import sys
import zipfile

jar = 'dist/vellum-1.0.0.jar'
problems = []
jars = [n for n in os.listdir('dist') if n.endswith('.jar')]
if jars != ['vellum-1.0.0.jar']:
    problems.append(f'unexpected jars in dist: {jars}')

raw = subprocess.check_output(['unzip', '-p', jar, 'fabric.mod.json']).decode()
meta = json.loads(raw)
depends = meta.get('depends', {})
if meta.get('id') != 'vellum':
    problems.append(f'wrong mod id {meta.get("id")}')
if meta.get('version') != '1.0.0':
    problems.append(f'version {meta.get("version")} != 1.0.0')
if meta.get('environment') != 'client':
    problems.append(f'environment {meta.get("environment")} != client')
if not meta.get('entrypoints', {}).get('client'):
    problems.append('no client entrypoint')
if depends.get('minecraft') != '~1.21.11':
    problems.append(f'minecraft {depends.get("minecraft")} != ~1.21.11')
if depends.get('java') != '>=21':
    problems.append(f'java {depends.get("java")} != >=21')
if depends.get('fabricloader') != '>=0.19.5':
    problems.append(f'loader {depends.get("fabricloader")} != >=0.19.5')
if 'fabric-api' not in depends:
    problems.append('missing fabric-api dependency')

with zipfile.ZipFile(jar) as z:
    names = z.namelist()
    if 'dev/vellum/Vellum.class' not in names:
        problems.append('entrypoint class missing')
    else:
        major = int.from_bytes(z.read('dev/vellum/Vellum.class')[6:8], 'big')
        if major != 65:
            problems.append(f'class major {major} != 65 for Java 21')
    if sum(1 for n in names if n.startswith('assets/vellum/')) < 30:
        problems.append('assets missing')
    if sum(1 for n in names if 'LICENSE' in n) < 2:
        problems.append('licences missing')

if problems:
    for p in problems:
        print('FAIL', p)
    sys.exit(1)
row = {'jar': 'vellum-1.0.0.jar', 'version': meta.get('version'),
       'minecraft': depends.get('minecraft'), 'java': depends.get('java'),
       'fabricloader': depends.get('fabricloader')}
with open('dist/manifest.json', 'w') as out:
    json.dump([row], out, indent=2)
    out.write('\n')
print('Verified 1 jar; manifest at dist/manifest.json')
PY
