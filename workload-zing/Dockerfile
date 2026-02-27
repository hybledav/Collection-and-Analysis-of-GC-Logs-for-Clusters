FROM azul/prime-ubuntu:21
RUN apt-get update && apt-get install -y wget
WORKDIR /app
RUN wget -O renaissance.jar "https://github.com/renaissance-benchmarks/renaissance/releases/download/v0.16.0/renaissance-mit-0.16.0.jar"
COPY entrypoint.sh entrypoint.sh
RUN chmod +x entrypoint.sh
VOLUME /var/gclog
ENTRYPOINT ["sh", "/app/entrypoint.sh"]
