#!/bin/bash
# Build the APK from this repository with the Android build-tools.
# No Gradle, no external services. Requires: build-tools, android.jar, ecj, a keystore.
set -e
BT=${BT:-/workspace/apk/android-14}
AJ=${AJ:-/workspace/sdk/p34/android-34/android.jar}
ECJ=${ECJ:-/workspace/sdk/ecj.jar}
PDFBOX=${PDFBOX:-/workspace/sdk/pb/classes.jar}
PB_ASSETS=${PB_ASSETS:-/workspace/sdk/pb/assets}
KS=${KS:-/workspace/apk/moamen.jks}
KSPASS=${KSPASS:-$(cat /workspace/apk/ks.pass)}
OUT=${1:-/downloads/hikayaty.apk}
rm -rf build && mkdir -p build/classes build/gen
"$BT/aapt2" compile --dir res -o build/res.zip
"$BT/aapt2" link -o build/base.apk -I "$AJ" --manifest AndroidManifest.xml build/res.zip --java build/gen
java -Dfile.encoding=UTF-8 -jar "$ECJ" -encoding UTF-8 -source 8 -target 8 -nowarn -bootclasspath "$AJ" -classpath "$AJ:$PDFBOX" -d build/classes $(find src build/gen -name '*.java')
"$BT/d8" --lib "$AJ" --min-api 26 --output build $(find build/classes -name '*.class') "$PDFBOX"
cd build
cp base.apk unaligned.apk
cp base.apk tmp.apk && zip -q tmp.apk build/classes*.dex 2>/dev/null || zip -q tmp.apk classes.dex; rm -f unaligned.apk; mv tmp.apk unaligned.apk
cp -r ../assets . 2>/dev/null || true
# PDFBox needs its own data files (glyph lists, CMaps) inside the APK, or it dies on the first real PDF.
if [ -d "$PB_ASSETS" ]; then mkdir -p assets && cp -r "$PB_ASSETS"/. assets/; fi
zip -q -r unaligned.apk assets 2>/dev/null || true
if [ -n "$KEYFILE" ]; then mkdir -p assets && cp "$KEYFILE" assets/key.txt && zip -q unaligned.apk assets/key.txt; fi
"$BT/zipalign" -p -f 4 unaligned.apk aligned.apk
"$BT/apksigner" sign --ks "$KS" --ks-key-alias hikayaty --ks-pass "pass:$KSPASS" --key-pass "pass:$KSPASS" --out "$OUT" aligned.apk
"$BT/aapt" dump badging "$OUT" | head -2
echo "built: $OUT"
