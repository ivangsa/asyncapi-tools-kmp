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

Windows executable, on Windows (Git Bash). Needs the Visual Studio 2022 Build Tools with C++ and a Windows SDK, and
[GraalVM Community 25](https://github.com/graalvm/graalvm-ce-builds/releases) unzipped in `$GRAALVM_HOME`:

```bash
winget install Microsoft.VisualStudio.2022.BuildTools --override "--passive --wait --add Microsoft.VisualStudio.Component.VC.Tools.x86.x64 --add Microsoft.VisualStudio.Component.Windows11SDK.22621"
./gradlew :asyncapi-cli:shadowJar
JAVA_HOME="$GRAALVM_HOME" PATH="$GRAALVM_HOME/bin:$PATH" NATIVE_IMAGE_ARGS="--parallelism=4 -J-Xmx7g" \
  bash packaging/native.sh asyncapi-cli/build/libs/asyncapi-cli-*-all.jar windows-x64 build/dist
```

[windows.manifest](windows.manifest) goes inside the executable: without it, paths with non-ASCII characters are not found.
