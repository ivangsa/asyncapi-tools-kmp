# handlebars-kmp

[Handlebars.js](https://handlebarsjs.com) 4 for Kotlin Multiplatform (JVM and Node.js), in common Kotlin without
dependencies. It passes the test suite of handlebars.js and the mustache specification (D37). It knows nothing about
AsyncAPI and can be used on its own.

```kotlin
val handlebars = Handlebars.create()
handlebars.registerHelper("shout") { _, options -> options.params.first().toString().uppercase() }
handlebars.registerPartial("sign", "-- {{name}}")

val template = handlebars.compile("Hello {{shout name}}{{#each items}} {{this}}{{/each}} {{> sign}}")
template.apply(mapOf("name" to "Ada", "items" to listOf(1, 2)))
```

Contexts are maps, lists and plain values; they may be cyclic. `CompileOptions` has the options of handlebars.js
(`noEscape`, `strict`, `compat`, `preventIndent`, `ignoreStandalone`...).
