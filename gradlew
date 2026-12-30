#!/bin/sh
#
# Gradle start up script for POSIX
# (Requires gradle/wrapper/gradle-wrapper.jar to be generated via: gradle wrapper)
#

APP_HOME=$( cd -P "${0%/*}" >/dev/null 2>&1 && pwd -P ) || exit 1
CLASSPATH="$APP_HOME/gradle/wrapper/gradle-wrapper.jar"

if [ ! -f "$CLASSPATH" ]; then
    echo "Error: gradle/wrapper/gradle-wrapper.jar is missing." >&2
    echo "Run 'gradle wrapper --gradle-version 9.8.2' once with Gradle installed to generate it," >&2
    echo "or build directly using GitHub Actions (.github/workflows/build.yml)." >&2
    exit 1
fi

if [ -n "$JAVA_HOME" ] && [ -x "$JAVA_HOME/bin/java" ]; then
    JAVACMD="$JAVA_HOME/bin/java"
else
    JAVACMD="java"
fi

exec "$JAVACMD" -Xmx64m -Xms64m \
    "-Dorg.gradle.appname=gradlew" \
    -classpath "$CLASSPATH" \
    org.gradle.wrapper.GradleWrapperMain "$@"
