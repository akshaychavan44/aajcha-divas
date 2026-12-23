#!/bin/bash
# Puts the built APK and its description where the app's update button looks for them.
# Raise versionCode in app/build.gradle.kts and build first. Commit and push separately.
set -euo pipefail
root="$(cd "$(dirname "$0")/.." && pwd)"
code=$(sed -nE 's/.*versionCode = ([0-9]+).*/\1/p' "$root/app/build.gradle.kts")
name=$(sed -nE 's/.*versionName = "([^"]+)".*/\1/p' "$root/app/build.gradle.kts")
mkdir -p "$root/release"
cp "$HOME/.aajcha-divas-build/app/outputs/apk/release/app-release.apk" "$root/AajchaDivas-$code.apk"
cp "$root/AajchaDivas-$code.apk" "$root/release/AajchaDivas.apk"
printf '{"versionCode": %s, "versionName": "%s", "apk": "AajchaDivas-%s.apk"}\n' "$code" "$name" "$code" > "$root/latest.json"
cat "$root/latest.json"
