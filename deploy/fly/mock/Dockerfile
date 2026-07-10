# Mockoon platform mock, baked with the seed data, for Fly.io.
# Mirrors the docker-compose command exactly (same image + args).
FROM mockoon/cli:9.2.0
COPY mockoon/platform-mock.json /data/platform-mock.json
CMD ["--data", "/data/platform-mock.json", "--port", "3000", "--hostname", "0.0.0.0"]
