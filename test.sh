#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"

rm -rf build/classes build/test-classes
mkdir -p build/classes build/test-classes

javac --release 17 -encoding UTF-8 -cp "libs/*" -d build/classes $(find src/main/java -name '*.java')
javac --release 17 -encoding UTF-8 -cp "build/classes:libs/*" -d build/test-classes $(find src/test/java -name '*.java')
java -Djava.awt.headless=true -cp "build/classes:build/test-classes:libs/*" ysl.SelfTest

