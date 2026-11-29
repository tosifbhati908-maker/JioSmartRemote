#!/data/data/com.termux/files/usr/bin/bash
set -e
export JAVA_HOME=${JAVA_HOME:-$PREFIX/opt/openjdk}
export ANDROID_HOME=${ANDROID_HOME:-$HOME/Android/Sdk}
export ANDROID_SDK_ROOT="$ANDROID_HOME"
export PATH="$HOME/gradle-8.9/bin:$ANDROID_HOME/platform-tools:$ANDROID_HOME/cmdline-tools/latest/bin:$PATH"
cd "$(dirname "$0")"
gradle assembleDebug
printf '\nAPK: %s/app/build/outputs/apk/debug/app-debug.apk\n' "$PWD"
