# Context: a folder with linux/<amd64|arm64>/asyncapi (the executables of the release archives), see distribute.yml.
# docker run --rm -v "$PWD:/work" ghcr.io/asyncapi/asyncapi-native validate asyncapi.yml
FROM debian:12-slim
ARG TARGETPLATFORM
# git: template sets from git+https URLs
RUN apt-get update \
 && apt-get install -y --no-install-recommends git ca-certificates \
 && rm -rf /var/lib/apt/lists/*
COPY ${TARGETPLATFORM}/asyncapi /usr/local/bin/asyncapi
USER 1000
WORKDIR /work
ENTRYPOINT ["asyncapi"]
