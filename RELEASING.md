# Releasing

Each module is versioned and released independently.

- Version: `<module>/gradle.properties` (`version=`), `-SNAPSHOT` between releases.
- Release notes: `<module>/release-notes/release-notes.v<VERSION>.md`.
- Tag: `<module>/v<VERSION>`, e.g. `asyncapi-parser/v1.0.0`.
  (`asyncapi-parser/v0.6.0` is the imported tag from `ZenWave360/asyncapi-parser-kmp`.)
- Publish one module: `./gradlew :<module>:publishAllPublicationsToLocalStagingRepository`
  (credential-free; output in `<module>/build/staging-deploy`).

## Security model (kept from asyncapi-parser-kmp)

1. Build + test + stage with NO credentials.
2. Privileged job (protected environment, reviewer required) signs and uploads
   staged artifacts to Central Portal as USER_MANAGED, without running Gradle code.
3. Human clicks **Publish** on central.sonatype.com.
4. npm: OIDC trusted publishing with provenance, no tokens.

## TODO

- Release workflow parametrized by `module` input (the old one used
  `ZenWave360/release-workflows`, single-module; not usable here as-is).
- Snapshot workflow per changed module.
- CLI release (`asyncapi-cli/v<VERSION>`): attach `asyncapi-cli-<VERSION>-all.jar` (`:asyncapi-cli:shadowJar`)
  and bump the `script-ref` URL in `jbang-catalog.json` to that asset; publish `asyncapi-cli/build/npm`
  (`:asyncapi-cli:npmPackage`) as `@asyncapi/cli-kmp` (npm OIDC, provenance).
- Maven Central namespace `com.asyncapi` and npm scope `@asyncapi` access for the AsyncAPI org.
