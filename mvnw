#!/bin/sh
# Wrapper Maven minimal : télécharge (une seule fois) la distribution Maven déclarée dans
# .mvn/wrapper/maven-wrapper.properties, vérifie son SHA-512, puis lance Maven.
# Pour le remplacer par le wrapper officiel : ./mvnw -N wrapper:wrapper -Dtype=only-script
set -eu

BASEDIR=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
PROPS="$BASEDIR/.mvn/wrapper/maven-wrapper.properties"
prop() { sed -n "s/^$1=//p" "$PROPS" | tr -d '\r'; }

DIST_URL=$(prop distributionUrl)
DIST_SHA512=$(prop distributionSha512Sum)
DIST_ZIP=${DIST_URL##*/}
DIST_NAME=${DIST_ZIP%-bin.zip}
DISTS_DIR="${MAVEN_USER_HOME:-$HOME/.m2}/wrapper/dists"
MAVEN_HOME="$DISTS_DIR/$DIST_NAME"

if [ ! -x "$MAVEN_HOME/bin/mvn" ]; then
  mkdir -p "$DISTS_DIR"
  TMP=$(mktemp -d)
  echo "Downloading $DIST_URL" >&2
  if command -v curl >/dev/null 2>&1; then
    curl -fsSL -o "$TMP/$DIST_ZIP" "$DIST_URL"
  else
    wget -q -O "$TMP/$DIST_ZIP" "$DIST_URL"
  fi
  if [ -n "$DIST_SHA512" ]; then
    echo "$DIST_SHA512  $TMP/$DIST_ZIP" | sha512sum -c - >/dev/null || {
      echo "Checksum mismatch for $DIST_ZIP" >&2
      rm -rf "$TMP"
      exit 1
    }
  fi
  unzip -q "$TMP/$DIST_ZIP" -d "$TMP"
  rm -rf "$MAVEN_HOME"
  mv "$TMP/$DIST_NAME" "$MAVEN_HOME"
  rm -rf "$TMP"
fi

exec "$MAVEN_HOME/bin/mvn" "$@"
