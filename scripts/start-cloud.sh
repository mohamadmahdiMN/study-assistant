#!/bin/bash
set -u
java -Xmx210m -Xss512k -XX:ActiveProcessorCount=2 -XX:+UseSerialGC -jar app.jar &
api=$!
node --max-old-space-size=70 server.mjs &
web=$!
trap 'kill "$api" "$web" 2>/dev/null || true' EXIT
trap 'exit 143' TERM INT
wait -n
exit 1
