#!/bin/sh
set -eu
cd "$(dirname "$0")"
[ -f gradle/wrapper/gradle-wrapper.jar ] || sh setup-gradle.sh
JAVA=java
[ -z "${JAVA_HOME:-}" ] || JAVA="$JAVA_HOME/bin/java"
exec "$JAVA" -classpath gradle/wrapper/gradle-wrapper.jar org.gradle.wrapper.GradleWrapperMain "$@"
