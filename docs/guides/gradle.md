# Gradle

There is no Gradle plugin of our own: the [jbang plugin](https://github.com/jbangdev/jbang-gradle-plugin) runs the
[CLI](cli.md) as a task. It uses the `jbang` on PATH or downloads it. Needs a published release
([jbang-catalog.json](../../jbang-catalog.json) points at it).

```kotlin
plugins {
    java
    id("dev.jbang") version "0.4.0"
}

val asyncapiModels by tasks.registering(dev.jbang.gradle.tasks.JBangTask::class) {
    script.set("asyncapi@asyncapi/asyncapi-tools-kmp")
    args.set(listOf(
        "generate", "models", "java", "src/main/asyncapi/asyncapi.yml",
        "-o", "build/generated/asyncapi", "--packageName", "com.example.model",
    ))
    trusts.set(listOf("https://github.com/asyncapi/"))
}

sourceSets.main { java.srcDir(layout.buildDirectory.dir("generated/asyncapi")) }
tasks.compileJava { dependsOn(asyncapiModels) }
```

For template sets replace the arguments with `generate fromTemplate <file> <set> -o <dir> --force-write -p ...`; sets that
generate Java put it under `<dir>/src/main/java`.

For [Blood](blood.md) the arguments are `generate models blood <file> -o <dir> --namespace events`, without the `sourceSets`
and `compileJava` lines.

## Without a release: the CLI jar

`JavaExec` runs the fat jar built by `./gradlew :asyncapi-cli:shadowJar` in this repository:

```kotlin
val asyncapiModels by tasks.registering(JavaExec::class) {
    classpath = files("libs/asyncapi-cli-1.0.0-SNAPSHOT-all.jar")
    mainClass = "com.asyncapi.kmp.cli.MainKt"
    args("generate", "models", "java", "src/main/asyncapi/asyncapi.yml",
        "-o", "build/generated/asyncapi", "--packageName", "com.example.model")
    inputs.dir("src/main/asyncapi")
    outputs.dir(layout.buildDirectory.dir("generated/asyncapi"))
}
```
