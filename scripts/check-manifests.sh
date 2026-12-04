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
# Nur der Launcher darf die IPC-Berechtigung definieren. 0x2 = PROTECTION_SIGNATURE.
check_ipc_permission() {
    awk -v expected="$1" '
        /E: / { defining = /E: permission /; ipc = 0 }
        defining && /:name.*="de\.umstieg\.launcher\.permission\.BIND_EXTRAS"/ { ipc = 1; count++ }
        ipc && /:protectionLevel.*=0x00000002$/ { protected_count++ }
        END { exit !(count + 0 == expected && protected_count + 0 == expected) }
    '
}
check_ipc_permission 1 <<< "$app"
check_ipc_permission 0 <<< "$extras"
for permission in BIND_ACCESSIBILITY_SERVICE BIND_NOTIFICATION_LISTENER_SERVICE BIND_EXTRAS; do
    test "$(grep -c ":permission(.*\.$permission\"" <<< "$extras")" -eq 1
done
echo 'Both release manifests passed.'
