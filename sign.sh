# shellcheck shell=bash
# Signs an app with RSA-3072, sourced by each app's build.sh:
#   sign_apk <alias> <unsigned.apk> <out.apk>   (run from the app's folder)
# Its keys are in secrets/ (git-ignored, synced by Proton Drive): keep them, or
# the next build can't update the installed app. release-rsa.jks is the key;
# an app first signed with release.jks (EC P-256, likely weakened: 256-bit
# curves, the NSA's post-quantum advisory of December 2026) keeps that key and
# secrets/lineage, its signature of the new key, so that installed copies
# accept the update (APK Signature Scheme v3 key rotation, Android 9+).
# $tools: the caller's Android build-tools directory.
# shellcheck disable=SC2154
sign_apk() {
    local alias=$1 unsigned=$2 out=$3
    mkdir -p secrets
    [ -f secrets/password ] || head -c 24 /dev/urandom | base64 > secrets/password
    if [ ! -f secrets/release-rsa.jks ]; then
        keytool -genkeypair -keystore secrets/release-rsa.jks -alias "$alias" \
            -keyalg RSA -keysize 3072 -validity 36500 -dname "CN=$alias" \
            -storepass:file secrets/password -keypass:file secrets/password
    fi
    # apksigner reads a password file once only: the environment serves both keys.
    local SIGN_PASSWORD
    SIGN_PASSWORD=$(cat secrets/password)
    export SIGN_PASSWORD
    if [ -f secrets/release.jks ] && [ ! -f secrets/lineage ]; then
        "$tools/apksigner" rotate --out secrets/lineage \
            --old-signer --ks secrets/release.jks --ks-pass env:SIGN_PASSWORD \
            --new-signer --ks secrets/release-rsa.jks --ks-pass env:SIGN_PASSWORD
    fi
    if [ -f secrets/lineage ]; then
        # Signed with the new key and the lineage (v3; minSdk 29, Android 10+).
        "$tools/apksigner" sign --ks secrets/release.jks --ks-pass env:SIGN_PASSWORD \
            --next-signer --ks secrets/release-rsa.jks --ks-pass env:SIGN_PASSWORD \
            --lineage secrets/lineage --rotation-min-sdk-version 28 \
            --out "$out" "$unsigned"
    else
        "$tools/apksigner" sign --ks secrets/release-rsa.jks --ks-pass env:SIGN_PASSWORD \
            --out "$out" "$unsigned"
    fi
}
