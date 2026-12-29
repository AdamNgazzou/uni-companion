#!/usr/bin/env bash
# One-way copy of android/ to the Windows build folder. Gradle fails on WSL
# paths ("Incorrect function"), so local builds run from the Windows copy.
# Never edit the Windows copy: this overwrites it.
set -euo pipefail
src="$(cd "$(dirname "$0")/.." && pwd)/android/"
dest="${ANDROID_WINDOWS_COPY:-/mnt/c/Users/LENOVO/dev-tools/uni-companion-android/}"
# rsync --delete removes anything not in android/, so only sync into a Gradle
# project folder (or a new empty one).
if [ -e "$dest" ] && [ -n "$(ls -A "$dest")" ] && [ ! -f "$dest/settings.gradle" ]; then
  echo "Refusing to sync: $dest is not an Android project folder." >&2
  exit 1
fi
mkdir -p "$dest"
rsync -a --delete \
  --exclude '.gradle/' --exclude 'build/' --exclude 'app/build/' --exclude 'local.properties' \
  "$src" "$dest"
echo "Synced to $dest. Build with C:\\Users\\LENOVO\\dev-tools\\build-unicompanion.bat"
