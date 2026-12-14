#!/usr/bin/env bash
set -euo pipefail
jar=dist/OZInventoryUtils/OZInventoryUtils.jar
jar tf "$jar" > target/inventoryutils-contents.txt
if grep -E '^de/omegazirkel/risingworld/(tools/|OZTools)|^net/(jiw|risingworld)/' target/inventoryutils-contents.txt; then
    echo "Unexpected provider or server classes" >&2
    exit 1
fi
java -Xverify:all -cp "$jar:libs/PluginAPI.jar:target/test-classes" StandaloneSmoke
awk '/^```java$/ {copy=1; next} /^```$/ {copy=0} copy' docs/optional-oz.md > target/Example.java
grep -q 'class Example' target/Example.java
javac --release 25 -cp "$jar:libs/PluginAPI.jar" -d target/test-classes target/Example.java
