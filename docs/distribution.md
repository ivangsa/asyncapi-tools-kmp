# Distribution channels

How the CLI reaches users, what each channel is, and what has to be done once by a person. Release mechanics (versions,
Maven Central, npm): [RELEASING.md](../RELEASING.md).

## The idea in one paragraph

A release puts files on a GitHub release page: native executables for four platforms, a zip for Java users, a jar, and
`checksums.txt`. Package managers do not host our program: each one keeps a small text file (formula, manifest, spec)
with the download URL and the SHA-256 of those files. So publishing to a package manager means updating that text file
for every release. `release.yml` writes all of them ([packaging/](../packaging)); `distribute.yml` sends them. Every
channel stays off until its repository variable is set.

## State

| file | built | tested |
|---|---|---|
| linux-x64, windows-x64 executables | yes, in Docker and on Windows 11 | smoke test, non-ASCII paths, HTTPS; same output as the jar for models, markdown, html and spring |
| linux-arm64, macos-arm64 executables | no: native-image does not cross-compile and needs a runner of each kind | on the first run of `release.yml`, which runs the smoke test before publishing |
| JVM zip | yes | smoke test on Linux and Windows |
| manifests of the package managers | rendered | syntax only; nothing has been submitted anywhere |

No macOS Intel executable (D26): those users have npm, jbang or the jar.

## Channels

Suggested order: the first three need nobody's approval.

| channel | users | what it is | approval | set up once | switch on |
|---|---|---|---|---|---|
| **GitHub release** | everyone | the files themselves | no | nothing | always on |
| **Homebrew tap** | macOS, Linux | a git repository `asyncapi/homebrew-tap` with our formula. `brew install asyncapi/tap/asyncapi-native` | no | create the repository; the token `GH_TOKEN` can push to it | `HOMEBREW_TAP=asyncapi/homebrew-tap` |
| **Scoop bucket** | Windows developers | the same idea: repository `asyncapi/scoop-bucket`. `scoop bucket add asyncapi <url>`, `scoop install asyncapi-native` | no | create the repository; token as above | `SCOOP_BUCKET=asyncapi/scoop-bucket` |
| **Docker** | CI | image on ghcr.io. `docker run --rm -v "$PWD:/work" ghcr.io/asyncapi/asyncapi-native validate asyncapi.yml` | no | make the package public after the first push | `DOCKER_ENABLED=true` |
| **winget** | Windows, preinstalled | Microsoft's central catalogue, [microsoft/winget-pkgs](https://github.com/microsoft/winget-pkgs). Each version is a pull request, opened by the workflow. `winget install AsyncAPI.CLI.Native` | automatic checks, then a moderator | a GitHub account that signs Microsoft's CLA in the first PR; its classic token (`public_repo`) as secret `WINGET_TOKEN` | `WINGET_ENABLED=true` |
| **Chocolatey** | Windows, companies | central catalogue with its own accounts. `choco install asyncapi-native` | a moderator reviews versions; expect days for the first | account on [community.chocolatey.org](https://community.chocolatey.org); API key as secret `CHOCOLATEY_API_KEY` | `CHOCOLATEY_ENABLED=true` |
| **SDKMAN!** | Java developers | installs the JVM zip. `sdk install asyncapi` | registration PR, then a vendor account | register the candidate in [sdkman-contrib](https://github.com/sdkman/sdkman-contrib), ask for the account in their Discord `#vendors` ([guide](https://github.com/sdkman/sdkman-state/wiki/Vendor-Onboarding)); secrets `SDKMAN_VENDOR_EMAIL`, `SDKMAN_VENDOR_PASSWORD` | `SDKMAN_CANDIDATE=asyncapi` |

Variables and secrets go in the repository settings; the secrets in the environment `release`.

`homebrew-core` (plain `brew install asyncapi`) already has the JavaScript CLI, so our formula lives in the tap. It could
only move to core as the replacement of that one, built from source by Homebrew.

## Names

The executable is `asyncapi`, like the JavaScript CLI: scripts keep working, and only one of the two can be installed
(the formula declares the conflict). The packages are called `asyncapi-native` because `asyncapi` is taken in Homebrew and
Chocolatey. **To decide by the org before the first release**: once users have installed a name, changing it is a
migration. It appears in `packaging/templates`, `distribute.yml` and this page.

## Signing

Nothing blocks the first release; unsigned files only cause warnings.

| platform | today | to improve it |
|---|---|---|
| macOS | Homebrew installs run normally. A file downloaded with a browser is blocked by Gatekeeper until the user allows it | Apple Developer account (paid, yearly): sign with a Developer ID and notarize, as a step after `native.sh` |
| Windows | winget, Scoop and Chocolatey check the SHA-256. SmartScreen warns about a file downloaded with a browser | [SignPath Foundation](https://signpath.org) signs open source projects for free; needs an application and a build in GitHub Actions |
| Linux | `checksums.txt` | nothing needed |
| Maven Central | GPG signatures are mandatory; `central-upload.sh` makes them | the org's key |
| npm | provenance from GitHub Actions, no token | trusted publisher for both packages |

## Checklist for the organisation

1. Decide the package names.
2. Do the setup of [RELEASING.md](../RELEASING.md#setup-asyncapi-org) (Maven Central namespace, npm, GPG, `release` environment).
3. Run a first release with every channel off; download the four executables and try them.
4. Create the tap and the bucket, set their variables, and run *Distribute* by hand with the tag of that release.
5. Submit to winget, Chocolatey and SDKMAN! when the names are final.
