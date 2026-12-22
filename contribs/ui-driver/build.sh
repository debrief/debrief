#!/bin/bash
# build.sh <folder of a DebriefNG build>: compile ui-agent.jar against that build's plugins
set -e
here=$(cd "$(dirname "$0")" && pwd)
plugins=$(find "$1" -maxdepth 5 -type d -name plugins | head -1)
cp=$(ls "$plugins"/org.eclipse.{swt,ui.workbench,core.commands,equinox.common,core.runtime,jface,e4.core.services}*.jar | tr '\n' ':')
out=$(mktemp -d)
javac -nowarn -d "$out" -cp "$cp" "$here"/src/*.java
printf 'Premain-Class: UiAgent\n' > "$out/m.txt"
jar cfm "$here/ui-agent.jar" "$out/m.txt" -C "$out" . && echo "$here/ui-agent.jar"
