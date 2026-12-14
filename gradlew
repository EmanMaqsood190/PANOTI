#!/bin/sh
# Lightweight Gradle bootstrap for environments without a preinstalled Gradle.
set -eu
VERSION=8.9
GH="${GRADLE_USER_HOME:-$HOME/.gradle}"
DIST="$GH/panoti-bootstrap/gradle-$VERSION"
if [ ! -x "$DIST/bin/gradle" ]; then
  mkdir -p "$GH/panoti-bootstrap"
  ARCHIVE="$GH/panoti-bootstrap/gradle-$VERSION-bin.zip"
  if command -v curl >/dev/null 2>&1; then curl -fL "https://services.gradle.org/distributions/gradle-$VERSION-bin.zip" -o "$ARCHIVE"
  elif command -v wget >/dev/null 2>&1; then wget -O "$ARCHIVE" "https://services.gradle.org/distributions/gradle-$VERSION-bin.zip"
  else echo "Install curl or wget to download Gradle $VERSION." >&2; exit 1; fi
  unzip -q -o "$ARCHIVE" -d "$GH/panoti-bootstrap"
fi
exec "$DIST/bin/gradle" "$@"
