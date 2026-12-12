# asyncapi-maven-plugin

Maven goals over the asyncapi-cli generation API (`com.asyncapi.kmp.cli.api.AsyncApiGeneration`): same flow as
`asyncapi generate models` and `asyncapi generate fromTemplate`.

| Goal | CLI equivalent | Source roots added |
|---|---|---|
| `models` | `generate models <language> <inputSpec> -o <outputDirectory>` | `<outputDirectory>` |
| `generate` | `generate fromTemplate <inputSpec> <templateSet> -o <outputDirectory>` (+ manifest `models`) | `<outputDirectory>/src/main/java`, `<outputDirectory>/src/test/java` (test) when they exist; `<models>` output |

Both bind to `generate-sources`.

| Parameter | Default | |
|---|---|---|
| `inputSpec` | required | file (relative to the project), `classpath:apis/asyncapi.yml`, `jar:file:apis.zip!/asyncapi.yml`, `https://...`. Relative `$ref`s resolve against it. |
| `outputDirectory` | `${project.build.directory}/generated-sources/asyncapi` | |
| `skip` | `false` | `-Dasyncapi.skip` |
| `forceWrite` | `true` | `false` = CLI rule: refuse a non-empty dir or one with unstaged git changes |
| `noOverwrite` | | globs kept once they exist |
| `options` | | template options (`-p name=value`), free-form map |
| `models` | | `language`, `packageName`, `namespace`, `presets`, `options` (map), `configFile` (D29 Modelina config), `outputDirectory` (`generate` only, default `<outputDirectory>/src/main/java`) |
| `templateSet` (`generate`) | required | built-in name (`markdown`, `html`), directory, `.zip`, https zip, `git+https://host/org/repo.git#ref[:subdir]`, `classpath:dir`, `jar:file:x.jar!/dir` |
| `trustTemplateScripts` (`generate`) | `false` | run `helpers/*.js` of remote (https, git) sets; `classpath:`/`jar:` sets are trusted |
| `configFile` (`generate`) | | YAML/JSON template options; `options` override it |
| `addCompileSourceRoot` | `true` | |

Incremental: with a local `inputSpec`, the goal is skipped when the SHA-256 of (input file, configuration) matches
`target/asyncapi-maven-plugin/<goal>-<executionId>.sha256` and the output directory exists. `classpath:`, `jar:` and
URL inputs always regenerate. Files referenced through `$ref` and template-set contents are not part of the hash: run
`mvn clean` (or delete the stamp) after changing only those.

Errors fail the build (`MojoFailureException` with the CLI error code); warnings go to the Maven log.

## Models

```xml
<plugin>
  <groupId>com.asyncapi.kmp</groupId>
  <artifactId>asyncapi-maven-plugin</artifactId>
  <version>${asyncapi-tools.version}</version>
  <executions>
    <execution>
      <goals><goal>models</goal></goals>
      <configuration>
        <inputSpec>src/main/asyncapi/asyncapi.yml</inputSpec>
        <models>
          <language>java</language>
          <packageName>com.example.model</packageName>
          <presets>
            <preset>jackson</preset>
          </presets>
          <options>
            <collectionType>List</collectionType>
          </options>
        </models>
      </configuration>
    </execution>
  </executions>
</plugin>
```

## Template set from a dependency jar (`classpath:`)

The set (`asyncapi-template.yaml`, `templates/`, `partials/`, `helpers/`) lives under a directory of a jar added as a
plugin dependency; it is read from the jar in place. The input may come from a jar too.

```xml
<plugin>
  <groupId>com.asyncapi.kmp</groupId>
  <artifactId>asyncapi-maven-plugin</artifactId>
  <version>${asyncapi-tools.version}</version>
  <executions>
    <execution>
      <goals><goal>generate</goal></goals>
      <configuration>
        <inputSpec>classpath:apis/orders/asyncapi.yml</inputSpec>
        <templateSet>classpath:asyncapi-sets/spring-kafka</templateSet>
        <options>
          <basePackage>com.example.orders</basePackage>
        </options>
        <noOverwrite>
          <noOverwrite>src/main/java/**/*Impl.java</noOverwrite>
        </noOverwrite>
      </configuration>
    </execution>
  </executions>
  <dependencies>
    <dependency>
      <groupId>com.example</groupId>
      <artifactId>my-template-sets</artifactId>
      <version>1.0.0</version>
    </dependency>
    <dependency>
      <groupId>com.example</groupId>
      <artifactId>orders-api</artifactId>
      <version>2.3.0</version>
    </dependency>
  </dependencies>
</plugin>
```

## Multiple executions

```xml
<plugin>
  <groupId>com.asyncapi.kmp</groupId>
  <artifactId>asyncapi-maven-plugin</artifactId>
  <version>${asyncapi-tools.version}</version>
  <configuration>
    <inputSpec>src/main/asyncapi/asyncapi.yml</inputSpec>
  </configuration>
  <executions>
    <execution>
      <id>models</id>
      <goals><goal>models</goal></goals>
      <configuration>
        <outputDirectory>${project.build.directory}/generated-sources/asyncapi-models</outputDirectory>
        <models>
          <language>java</language>
          <packageName>com.example.model</packageName>
        </models>
      </configuration>
    </execution>
    <execution>
      <id>docs</id>
      <goals><goal>generate</goal></goals>
      <configuration>
        <templateSet>markdown</templateSet>
        <outputDirectory>${project.build.directory}/generated-docs</outputDirectory>
        <addCompileSourceRoot>false</addCompileSourceRoot>
        <options>
          <outFilename>API.md</outFilename>
        </options>
      </configuration>
    </execution>
  </executions>
</plugin>
```

## Build

Gradle module (Java mojos; descriptor by `org.gradlex.maven-plugin-development`). `./gradlew :asyncapi-maven-plugin:check`
runs the unit tests and, when `mvn` is on PATH, `mavenIntegrationTest`: every module is published to
`build/it-repo` and `src/it/sample` runs both goals with its own local repository (`build/it-m2`, not `~/.m2`);
`-PskipMavenIT` skips it (CI runs it on ubuntu only).
