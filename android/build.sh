#!/usr/bin/env bash
# Builds Jot Notes without Gradle: aapt -> javac -> dx -> zipalign -> apksigner
set -euo pipefail
cd "$(dirname "$0")"
SDK=${ANDROID_JAR:-/usr/lib/android-sdk/platforms/android-23/android.jar}
KS=${KEYSTORE:-jot-release.jks}
PASS=${KS_PASS:-jotnotes}

rm -rf build && mkdir -p build/gen build/classes

if [ ! -f "$KS" ]; then
  keytool -genkeypair -keystore "$KS" -storepass "$PASS" -keypass "$PASS" -alias jot \
    -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Jot Notes, O=Personal, C=IN" >/dev/null
fi

aapt package -f -m -J build/gen -M AndroidManifest.xml -S res -I "$SDK"
javac -nowarn -Xlint:-options -source 8 -target 8 -encoding UTF-8 -bootclasspath "$SDK" -classpath "$SDK" \
  -d build/classes build/gen/com/jot/notes/R.java src/com/jot/notes/*.java
dalvik-exchange --dex --min-sdk-version=23 --output=build/classes.dex build/classes
aapt package -f -0 ttf -M AndroidManifest.xml -S res -A assets -I "$SDK" -F build/unsigned.apk
(cd build && aapt add -f unsigned.apk classes.dex >/dev/null)
zipalign -f -p 4 build/unsigned.apk build/aligned.apk
apksigner sign --ks "$KS" --ks-pass "pass:$PASS" --key-pass "pass:$PASS" --ks-key-alias jot \
  --min-sdk-version 23 --out build/JotNotes.apk build/aligned.apk
apksigner verify --print-certs build/JotNotes.apk | head -3
echo "Built build/JotNotes.apk"
