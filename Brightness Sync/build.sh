#!/bin/bash
# Builds brightnesssync.apk without Gradle: aapt2, javac, d8, zipalign, apksigner.
#   JAVA_HOME=<JDK 17+> ANDROID_SDK=<SDK with platforms;android-35 and
#   build-tools;35.0.0> ./build.sh
# The signing key is made on the first build in secrets/ (git-ignored, synced
# by Proton Drive); keep it, or the next build can't update the installed app.
set -euo pipefail
cd "$(dirname "$0")"

: "${JAVA_HOME:?JDK path}" "${ANDROID_SDK:?Android SDK path}"
tools="$ANDROID_SDK/build-tools/35.0.0"
jar="$ANDROID_SDK/platforms/android-35/android.jar"
export PATH="$JAVA_HOME/bin:$PATH"

rm -rf build
mkdir -p build/gen build/classes build/dex

"$tools/aapt2" compile --dir res -o build/res.zip
"$tools/aapt2" link -I "$jar" --manifest AndroidManifest.xml \
    --min-sdk-version 29 --target-sdk-version 35 \
    --version-code 1 --version-name 1.0 \
    --java build/gen -o build/unsigned.apk build/res.zip

find src build/gen -name '*.java' > build/sources
javac -source 8 -target 8 -bootclasspath "$jar:$tools/core-lambda-stubs.jar" -Xlint:-options \
    -d build/classes @build/sources
"$tools/d8" --release --min-api 29 --lib "$jar" --output build/dex \
    $(find build/classes -name '*.class')
jar --update --no-manifest --file build/unsigned.apk -C build/dex classes.dex
"$tools/zipalign" -f 4 build/unsigned.apk build/aligned.apk

mkdir -p secrets
if [ ! -f secrets/release.jks ]; then
    head -c 24 /dev/urandom | base64 > secrets/password
    keytool -genkeypair -keystore secrets/release.jks -alias brightnesssync \
        -keyalg EC -groupname secp256r1 -validity 36500 -dname CN=brightnesssync \
        -storepass:file secrets/password -keypass:file secrets/password
fi
"$tools/apksigner" sign --ks secrets/release.jks \
    --ks-pass file:secrets/password \
    --out brightnesssync.apk build/aligned.apk
echo "built $(pwd)/brightnesssync.apk"
