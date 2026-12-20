#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"

VERSION="$(sed -n 's/.*VERSION = "\(.*\)".*/\1/p' src/main/java/ysl/core/Version.java)"
rm -rf build/classes build/fat build/test-classes build/MANIFEST.MF dist/YSL.jar dist/YSL.exe
mkdir -p build/classes build/fat dist

javac --release 17 -encoding UTF-8 -cp "libs/*" -d build/classes $(find src/main/java -name '*.java')
cp -r build/classes/. build/fat/

(
  cd build/fat
  for jar in ../../libs/*.jar; do
    jar xf "$jar"
  done
)
find build/fat -name 'module-info.class' -delete
find build/fat/META-INF -maxdepth 1 -type f \( -name '*.SF' -o -name '*.DSA' -o -name '*.RSA' -o -name 'MANIFEST.MF' \) -delete
mkdir -p build/fat/META-INF/ysl
cp LICENSE THIRD_PARTY_NOTICES.md build/fat/META-INF/ysl/
cp licenses/Apache-2.0.txt build/fat/META-INF/ysl/
cp README.md build/fat/META-INF/ysl/ 2>/dev/null || true

cat > build/MANIFEST.MF <<EOF
Manifest-Version: 1.0
Main-Class: ysl.Main
Implementation-Title: YSL (YuanShen Launcher)
Implementation-Version: ${VERSION}
Implementation-Vendor: YSL contributors
Multi-Release: true
EOF

(cd build/fat && jar --create --file ../../dist/YSL.jar --manifest ../MANIFEST.MF .)
echo "Built dist/YSL.jar (${VERSION})"

if command -v go >/dev/null 2>&1; then
  GO_CACHE="${GOCACHE:-$PWD/build/go-cache}"
  mkdir -p "$GO_CACHE"
  GOCACHE="$GO_CACHE" GOOS=windows GOARCH=amd64 CGO_ENABLED=0 go build -trimpath \
    -ldflags "-H=windowsgui -s -w" -o dist/YSL.exe packaging/wrapper/main.go
  echo "Built dist/YSL.exe"
else
  echo "未找到 Go，跳过 dist/YSL.exe；可单独运行 dist/YSL.jar。"
fi

