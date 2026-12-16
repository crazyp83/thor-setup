#!/usr/bin/env bash
# Installs the Android SDK packages this app compiles against.
# android-actions/setup-android@v3 still requests the removed "tools" package and fails.
set -euo pipefail

SDK_ROOT="${RUNNER_TEMP}/android-sdk"
mkdir -p "${SDK_ROOT}/cmdline-tools"
curl -fsSL -o /tmp/android-cmdline-tools.zip \
  https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip
rm -rf /tmp/android-cmdline-tools
unzip -q /tmp/android-cmdline-tools.zip -d /tmp/android-cmdline-tools
rm -rf "${SDK_ROOT}/cmdline-tools/latest"
mv /tmp/android-cmdline-tools/cmdline-tools "${SDK_ROOT}/cmdline-tools/latest"

yes | "${SDK_ROOT}/cmdline-tools/latest/bin/sdkmanager" --sdk_root="${SDK_ROOT}" --licenses >/dev/null || true
"${SDK_ROOT}/cmdline-tools/latest/bin/sdkmanager" --sdk_root="${SDK_ROOT}" \
  "platforms;android-35" \
  "build-tools;35.0.0" \
  "platform-tools"

echo "ANDROID_HOME=${SDK_ROOT}" >> "${GITHUB_ENV}"
echo "ANDROID_SDK_ROOT=${SDK_ROOT}" >> "${GITHUB_ENV}"
