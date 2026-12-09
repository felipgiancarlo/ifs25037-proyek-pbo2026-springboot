#!/bin/sh
# Licensed to the Apache Software Foundation (ASF) under one
# or more contributor license agreements.
set -e

if command -v mvn >/dev/null 2>&1; then
  exec mvn "$@"
fi

MVN_VERSION="3.9.9"
DIST_URL="https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/${MVN_VERSION}/apache-maven-${MVN_VERSION}-bin.zip"
WRAPPER_HOME="${HOME}/.m2/wrapper/dists/apache-maven-${MVN_VERSION}"
MVN_BIN="${WRAPPER_HOME}/apache-maven-${MVN_VERSION}/bin/mvn"

if [ ! -x "$MVN_BIN" ]; then
  mkdir -p "$WRAPPER_HOME"
  TMP_ZIP="${WRAPPER_HOME}/apache-maven-${MVN_VERSION}-bin.zip"
  if command -v curl >/dev/null 2>&1; then
    curl -fsSL "$DIST_URL" -o "$TMP_ZIP"
  elif command -v wget >/dev/null 2>&1; then
    wget -q "$DIST_URL" -O "$TMP_ZIP"
  else
    echo "Error: Neither mvn, curl, nor wget is available." >&2
    exit 1
  fi
  unzip -q -o "$TMP_ZIP" -d "$WRAPPER_HOME"
  rm -f "$TMP_ZIP"
  chmod +x "$MVN_BIN"
fi

exec "$MVN_BIN" "$@"
