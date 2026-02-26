#!/bin/sh
# Maven Wrapper Script
# https://github.com/apache/maven-wrapper

set -e

# Determine the project base directory
MAVEN_PROJECTBASEDIR="${MAVEN_BASEDIR:-$(cd "$(dirname "$0")" && pwd)}"
export MAVEN_PROJECTBASEDIR

# Maven wrapper properties
MAVEN_WRAPPER_PROPERTIES="$MAVEN_PROJECTBASEDIR/.mvn/wrapper/maven-wrapper.properties"

# Read distribution URL from properties
if [ -f "$MAVEN_WRAPPER_PROPERTIES" ]; then
    distributionUrl=$(grep "distributionUrl" "$MAVEN_WRAPPER_PROPERTIES" | cut -d'=' -f2- | tr -d '\r')
fi
distributionUrl="${distributionUrl:-https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/3.9.6/apache-maven-3.9.6-bin.zip}"

# Maven home
MAVEN_HOME="$HOME/.m2/wrapper/dists/$(echo "$distributionUrl" | sed 's/.*\///' | sed 's/\.zip//')"

# Download and extract Maven if not present
if [ ! -d "$MAVEN_HOME" ]; then
    echo "Downloading Maven from $distributionUrl..."
    mkdir -p "$MAVEN_HOME"
    TMP_FILE=$(mktemp /tmp/maven-wrapper.XXXXXX.zip)
    if command -v curl > /dev/null 2>&1; then
        curl -fsSL -o "$TMP_FILE" "$distributionUrl"
    elif command -v wget > /dev/null 2>&1; then
        wget -q -O "$TMP_FILE" "$distributionUrl"
    else
        echo "Error: curl or wget required to download Maven" >&2
        exit 1
    fi
    unzip -q -o "$TMP_FILE" -d "$MAVEN_HOME"
    rm -f "$TMP_FILE"
    # Move nested directory contents up
    NESTED_DIR=$(find "$MAVEN_HOME" -mindepth 1 -maxdepth 1 -type d | head -1)
    if [ -n "$NESTED_DIR" ] && [ "$NESTED_DIR" != "$MAVEN_HOME" ]; then
        mv "$NESTED_DIR"/* "$MAVEN_HOME/"
        rmdir "$NESTED_DIR"
    fi
fi

# Execute Maven
exec "$MAVEN_HOME/bin/mvn" \
    $MAVEN_OPTS \
    $MAVEN_DEBUG_OPTS \
    -f "$MAVEN_PROJECTBASEDIR/pom.xml" \
    "$@"