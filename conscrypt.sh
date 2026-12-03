# shellcheck shell=bash
# Conscrypt for the apps that talk TLS to the desktop (Clipboard Sync, Pi
# Remote): their own TLS library, BoringSSL with ML-KEM, instead of Android's,
# which gets ML-KEM only through Google Play system updates (none here) or
# Android 17. Sourced by their build.sh: downloads the pinned release from
# Maven Central once (checked against its SHA-256), unpacks it into .cache/
# (git-ignored) and prints that directory (classes.jar, jni/<ABI>/*.so).
conscrypt_version=2.10.0
conscrypt_sha256=ac0f6c1b6ae6625603b8f68bb1dd5b9120115d97f2428e98679bf97c3e520551

conscrypt() {
    local root dir aar
    root="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/.cache"
    dir="$root/conscrypt-android-$conscrypt_version"
    aar="$dir.aar"
    if [ ! -f "$dir/classes.jar" ]; then
        mkdir -p "$root"
        curl -fsSL -o "$aar.part" \
            "https://repo1.maven.org/maven2/org/conscrypt/conscrypt-android/$conscrypt_version/conscrypt-android-$conscrypt_version.aar"
        echo "$conscrypt_sha256  $aar.part" | sha256sum -c --quiet - >&2
        mv "$aar.part" "$aar"
        rm -rf "$dir" && mkdir -p "$dir"
        unzip -q "$aar" classes.jar 'jni/*' -d "$dir"
    fi
    echo "$dir"
}
