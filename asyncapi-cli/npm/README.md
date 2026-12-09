# @asyncapi/cli-kmp

AsyncAPI CLI built from the Kotlin Multiplatform port (`asyncapi-tools-kmp`), running on Node.js. Same commands, flags and exit codes as `@asyncapi/cli` where they are shared.

```sh
npm install -g @asyncapi/cli-kmp
asyncapi validate asyncapi.yaml
asyncapi generate models typescript asyncapi.yaml -o models
asyncapi generate fromTemplate asyncapi.yaml markdown -o docs
```

Requires Node.js 18 or newer. A JVM build (fat jar, jbang) is also available: see https://github.com/asyncapi/asyncapi-tools-kmp.
