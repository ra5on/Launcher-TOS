#!/usr/bin/env bash
# Prüft die fertig gepackten APKs einschließlich der Bibliotheks-Manifeste.
set -euo pipefail
tools="${ANDROID_HOME:?}/build-tools/37.0.0"
manifest() { "$tools/aapt2" dump xmltree --file AndroidManifest.xml "$1"; }
app=$(manifest "${1:-app/build/outputs/apk/release/app-release-unsigned.apk}")
extras=$(manifest "${2:-extras/build/outputs/apk/release/extras-release-unsigned.apk}")

grep -Fq 'package="de.umstieg.launcher"' <<< "$app"
grep -Fq 'package="de.umstieg.launcher.extras"' <<< "$extras"
if grep -E 'BIND_ACCESSIBILITY_SERVICE|BIND_NOTIFICATION_LISTENER_SERVICE|READ_SMS|RECEIVE_SMS' <<< "$app"; then
    echo 'Unexpected special access in Launcher TOS' >&2
    exit 1
fi
if grep -E 'android.permission.INTERNET|android.intent.category.LAUNCHER|READ_SMS|RECEIVE_SMS' <<< "$extras"; then
    echo 'Unexpected permission or activity in Launcher TOS Extras' >&2
    exit 1
fi
for permission in BIND_ACCESSIBILITY_SERVICE BIND_NOTIFICATION_LISTENER_SERVICE BIND_EXTRAS; do
    test "$(grep -c ":permission(.*\.$permission\"" <<< "$extras")" -eq 1
done
echo 'Both release manifests passed.'
