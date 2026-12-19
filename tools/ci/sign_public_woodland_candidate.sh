#!/usr/bin/env bash
# Trusted signing runner only. Inputs must be recovered through approved channels.
set -euo pipefail
umask 077
baseline="${1:?signed Build 127 APK required}"
unsigned="${2:?verified unsigned Build 128 APK required}"
output="${3:?signed candidate output path required}"
tools="${ANDROID_HOME:?}/build-tools/35.0.0"
cert=c29c0c593ac99ae81b5a5aaf5fca37bbed3bbd419e8f08287296de6681babba3
baseline_sha=fa0f7fbe71c507b3a052690e6bd041363e0d820bebe14e8a43e1338405e48266
test "$(sha256sum "$baseline" | cut -d' ' -f1)" = "$baseline_sha"
verify_identity() {
    local apk="$1" code="$2" actual
    actual=$("$tools/apksigner" verify --print-certs "$apk" | sed -n 's/^Signer #[0-9]\+ certificate SHA-256 digest: //p')
    test "$actual" = "$cert"
    "$tools/aapt" dump badging "$apk" | grep -F "name='com.playereden.gridmates.wordsearch.beta' versionCode='$code'"
}
verify_identity "$baseline" 127
"$tools/aapt" dump badging "$unsigned" | grep -F "name='com.playereden.gridmates.wordsearch.beta' versionCode='128'"
python3 tools/asset_pipeline/verify_public_woodland_art.py "$unsigned"
python3 tools/asset_pipeline/verify_cozy_puzzle_apk.py "$unsigned"
python3 tools/asset_pipeline/verify_startup_branding_apk.py "$unsigned"
: "${KEYSTORE_BASE64:?trusted beta signer required}"
: "${KEYSTORE_PASSWORD:?trusted beta password required}"
private_dir=$(mktemp -d)
trap 'rm -rf -- "$private_dir"' EXIT
printf '%s' "$KEYSTORE_BASE64" | base64 --decode > "$private_dir/signer.p12"
"$tools/zipalign" -P 16 -f 4 "$unsigned" "$private_dir/aligned.apk"
"$tools/apksigner" sign --ks "$private_dir/signer.p12" --ks-type PKCS12 \
    --ks-key-alias gridmates-word-search-beta --ks-pass env:KEYSTORE_PASSWORD \
    --key-pass env:KEYSTORE_PASSWORD --v4-signing-enabled false \
    --out "$private_dir/signed.apk" "$private_dir/aligned.apk"
verify_identity "$private_dir/signed.apk" 128
"$tools/zipalign" -c -P 16 4 "$private_dir/signed.apk"
badging=$("$tools/aapt" dump badging "$private_dir/signed.apk")
if grep -Fxq application-debuggable <<< "$badging"; then
    echo "Reject debuggable candidate" >&2
    exit 1
fi
python3 tools/asset_pipeline/verify_public_woodland_art.py "$private_dir/signed.apk"
python3 tools/asset_pipeline/verify_cozy_puzzle_apk.py "$private_dir/signed.apk"
mkdir -p "$(dirname "$output")"
install -m 600 "$private_dir/signed.apk" "$output"
sha256sum "$output"
echo "PASS: signed candidate identity and package checks; device acceptance still required."
