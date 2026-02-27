FROM python:3.10-slim
ENV PYTHONUNBUFFERED=1 \
    DEBIAN_FRONTEND=noninteractive
RUN apt-get update \
    && apt-get install -y curl build-essential dnsutils \
    && apt-get clean \
    && rm -rf /var/lib/apt/lists/*
RUN #useradd -u 1001 -m myuser
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt
COPY . /app
#USER 1001
CMD ["python", "/app/entrypoint.py"]
