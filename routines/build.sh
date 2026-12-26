#!/usr/bin/env bash
set -euo pipefail

input=$1
out=$2
tools=${BUILD_TOOLS:-"$ANDROID_HOME/build-tools/36.0.0"}
android=${ANDROID_JAR:-"$ANDROID_HOME/platforms/android-36/android.jar"}
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT

"$tools/apksigner" verify --print-certs "$input" > "$work/signer"
grep -Fx 'Signer #1 certificate SHA-256 digest: 735ded9e687ab6b4ebc7b1f93b57f1f07310282167d160e684cfafaaff0d3e94' "$work/signer"

apktool() {
    java -jar "$APKTOOL" "$@" -p "$work/framework"
}

apktool d --no-src "$input" -o "$work/app"
dex=("$work"/app/classes*.dex)
"$tools/dexdump" "${dex[@]}" | python3 routines/overlay.py "$work/app"

libs="$KOTLIN_HOME/lib"
classes="$work/classes"
classpath="$android:$libs/kotlinx-coroutines-core-jvm.jar"
"$KOTLIN_HOME/bin/kotlinc" -classpath "$classpath" -d "$classes" \
    client/android/protocolApi/src/main/kotlin/ProtocolState.kt \
    client/android/src/org/amnezia/vpn/Routine{Activity,Shortcuts}.kt \
    routines/Api.kt routines/Initializer.kt routines/Test.kt
java -cp "$classes:$classpath:$libs/kotlin-stdlib.jar" org.amnezia.vpn.TestKt

"$tools/d8" --min-api 30 --lib "$android" --output "$work" \
    "$classes"/org/amnezia/vpn/Routine*.class
mv "$work/classes.dex" "$work/app/classes$((${#dex[@]} + 1)).dex"
cp "$tools/aapt2" "$work/aapt2"
apktool b "$work/app" -o "$work/mod.apk" --aapt "$work/aapt2"
"$tools/zipalign" -P 16 -f 4 "$work/mod.apk" "$out"
"$tools/zipalign" -c -P 16 4 "$out"
"$tools/aapt2" dump xmltree "$out" --file AndroidManifest.xml > "$work/manifest"
grep -F 'org.amnezia.vpn.RoutineShortcuts' "$work/manifest"
if grep -F 'android.app.shortcuts' "$work/manifest"; then
    exit 1
fi
"$tools/aapt2" dump resources "$out" > "$work/resources"
for key in vpn_on vpn_off vpn_toggle; do
    grep -F "string/$key" "$work/resources"
done
