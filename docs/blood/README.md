# The `lang/blood` branch

`main` plus one more output language for `generate models`: [Blood](../guides/blood.md).

It is a separate, permanent branch because Blood is pre-alpha and changes too fast for the releases of `main`. It is
**never merged into `main`**, rebased or force pushed. Nothing is released from it.

- Blood version: **0.0.28**. The generated code is also tested on 0.0.25.
- Decisions: [decisions.md](decisions.md) (`B1`, `B2`...; the `D` numbers belong to `main`).

## Build the CLI

```bash
git switch lang/blood
./gradlew :asyncapi-cli:shadowJar
java -jar asyncapi-cli/build/libs/asyncapi-cli-1.0.0-SNAPSHOT-all.jar generate models blood asyncapi.yml -o out
```

## Update from `main`

```bash
git switch lang/blood
git fetch origin
git merge origin/main
./gradlew build
./gradlew :asyncapi-cli:shadowJar
sh testing/blood/reference.sh
sh testing/blood/check.sh
git push
```

Blood code is in its own files: `generators/blood`, `config/BloodBinding.kt`, `BloodBlocking.kt`, `Blood*Test`,
`testing/blood` and `docs/blood`. Shared files only register the language, so conflicts are there: keep the lines of
both sides. `git diff origin/main --stat` lists them. Fix bugs of shared code in `main`, not here.

**CI does not compile the generated Blood code.** It only runs `./gradlew build`, which compares it with the reference
files. After each merge from `main`, run `reference.sh` and `check.sh` by hand.

## A new Blood version

1. Get a Docker image with the new version. The scripts take the image name; the default one is `zenwave-blood-dev:0.0.28`,
   any image with `blood` on its `PATH` works.
2. `sh testing/blood/reference.sh IMAGE`: compiles the reference models and runs their round-trip tests.
3. `sh testing/blood/check.sh IMAGE`: generates models from every document in `testing/oracle` and compiles them.
4. Compare the keywords of the new compiler with `Constants.kt`.
5. Change the version in `Constants.kt`, the reference `package.blood`, the two scripts, this file and the
   [guide](../guides/blood.md), and run `./gradlew build`.
