# packaging

Turns the CLI fat jar (`./gradlew :asyncapi-cli:shadowJar`) into the files each distribution channel needs. What the
channels are and how to set them up: [docs/distribution.md](../docs/distribution.md).

| file | |
|---|---|
| [native.sh](native.sh) | native executable of the current platform + release archive |
| [jvm.sh](jvm.sh) | JVM zip (`bin/`, `lib/`) for SDKMAN! |
| [smoke-test.sh](smoke-test.sh) | exercises a packaged CLI; both scripts above run it |
| [render.mjs](render.mjs) | `checksums.txt` + the manifests in [templates/](templates) filled for one release |
| [docker/Dockerfile](docker/Dockerfile) | image with the Linux executables |

Linux executable from any machine with Docker (Git Bash), without GraalVM:

```bash
./gradlew :asyncapi-cli:shadowJar
MSYS_NO_PATHCONV=1 docker run --rm -v "$(pwd -W 2>/dev/null || pwd):/repo" -w /repo --entrypoint bash \
  -e NATIVE_IMAGE_ARGS="--parallelism=4 -J-Xmx7g" ghcr.io/graalvm/native-image-community:25 \
  -c 'bash packaging/native.sh asyncapi-cli/build/libs/asyncapi-cli-*-all.jar linux-x64 build/dist'
```
