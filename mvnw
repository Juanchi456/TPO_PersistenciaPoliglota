#!/usr/bin/env sh
DIR="$(cd "$(dirname "$0")" && pwd)"
if [ -z "$JAVA_HOME" ]; then
    if [ -d "/c/Users/Juanchi/.jdks/jbr-21.0.11" ]; then
        export JAVA_HOME="/c/Users/Juanchi/.jdks/jbr-21.0.11"
    fi
fi
exec "$DIR/.maven/apache-maven-3.9.6/bin/mvn" "$@"
