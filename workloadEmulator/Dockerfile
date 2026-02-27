FROM python:3.10-slim
WORKDIR /app
COPY replay.py /app/replay.py
COPY g1.log /app/g1.log
COPY zing.log /app/zing.log
ENTRYPOINT ["/bin/sh", "-c", "export OUTPUT_FILE=/var/gclog/${CONTAINER_ID}.log && exec python /app/replay.py"]
