#!/bin/sh

LOG_DIR="/var/gclog/${CONTAINER_ID}"

mkdir -p "$LOG_DIR"

echo "Running container with ID: $CONTAINER_ID"
java -Xlog:gc*:file="${LOG_DIR}/${CONTAINER_ID}.log":time,uptime:filecount=100,filesize=15k -jar /app/renaissance.jar --repetitions 5 finagle-http

ls -l "$LOG_DIR"

echo "BEGINNING GC LOG"

cd "$LOG_DIR"
ls -tr | sed 's/ /\\ /g' | xargs cat