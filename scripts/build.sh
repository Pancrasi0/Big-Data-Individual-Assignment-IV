#!/usr/bin/env bash
# Downloads Hazelcast (once, into lib/) and compiles the sources into out/.
set -euo pipefail
cd "$(dirname "$0")/.."

HAZELCAST_VERSION=5.7.0
HAZELCAST_JAR="lib/hazelcast-${HAZELCAST_VERSION}.jar"
HAZELCAST_URL="https://repo1.maven.org/maven2/com/hazelcast/hazelcast/${HAZELCAST_VERSION}/hazelcast-${HAZELCAST_VERSION}.jar"

if [ ! -f "$HAZELCAST_JAR" ]; then
  mkdir -p lib
  echo "Downloading Hazelcast ${HAZELCAST_VERSION} from Maven Central..."
  curl -fSL -o "$HAZELCAST_JAR.part" "$HAZELCAST_URL"
  mv "$HAZELCAST_JAR.part" "$HAZELCAST_JAR"
fi

rm -rf out
mkdir -p out
javac --release 21 -cp "$HAZELCAST_JAR" -d out $(find src -name '*.java')
echo "Built into ./out (classpath: out:lib/*)"
