#!/usr/bin/env bash
# Builds the release APK and signs it with a key kept outside the repository.
# keytool and apksigner ask for the password themselves; it is never stored or passed around.
set -euo pipefail
cd "$(dirname "$0")/.."

keystore="${ELCHE_KEYSTORE:-$HOME/keys/elche-trains.jks}"
sdk="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
build_tools="$(ls -d "$sdk"/build-tools/* | sort -V | tail -1)"
keytool="${JAVA_HOME:+$JAVA_HOME/bin/}keytool"
version="$(sed -n 's/.*versionName = "\(.*\)".*/\1/p' app/build.gradle.kts)"
apk="dist/elche-trains-$version.apk"

if [ ! -f "$keystore" ]; then
    echo "No key at $keystore. Creating one: choose a password and keep it safe."
    echo "Without this file and its password, installed copies of the app cannot be updated."
    mkdir -p "$(dirname "$keystore")"
    "$keytool" -genkeypair -keystore "$keystore" -alias elche-trains \
        -keyalg RSA -keysize 4096 -validity 10000 -dname "CN=Thiago Bastos"
fi

./gradlew assembleRelease
mkdir -p dist
"$build_tools/apksigner" sign --ks "$keystore" --ks-key-alias elche-trains \
    --v4-signing-enabled false --out "$apk" app/build/outputs/apk/release/app-release-unsigned.apk
"$build_tools/apksigner" verify --print-certs "$apk"
echo "Signed: $apk"
