#!/bin/bash
set -eo pipefail
export JAVA_HOME='/Applications/Android Studio Preview.app/Contents/jbr/Contents/Home'
./gradlew :app:assembleDebug :app:testDebugUnitTest --no-daemon \
    -Dorg.gradle.project.org.gradle.java.installations.auto-detect=false \
    -Dorg.gradle.project.org.gradle.java.installations.paths="$JAVA_HOME" 2>&1 |
    awk '/^e: | FAILED|^FAILURE|^> .*error/ {print} {tail[NR%12]=$0} END {for(i=NR-11;i<=NR;i++) print tail[i%12]}'
python3 - <<'PY'
from pathlib import Path
from xml.etree import ElementTree
reports = [ElementTree.parse(p).getroot() for p in Path('app/build/test-results/testDebugUnitTest').glob('TEST-*.xml')]
counts = {k:sum(int(r.get(k, '0')) for r in reports) for k in ('tests','failures','errors','skipped')}
print(counts)
assert counts['tests'] and not any(counts[k] for k in ('failures','errors','skipped'))
PY
