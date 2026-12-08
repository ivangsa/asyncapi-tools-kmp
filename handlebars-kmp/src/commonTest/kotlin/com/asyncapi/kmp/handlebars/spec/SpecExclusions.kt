package com.asyncapi.kmp.handlebars.spec

/**
 * Cases the suites do not run. Each line is a port decision, not a failure.
 * Handlebars ids are `<file> > …`. Mustache ids are `<file> - <name>`.
 */
internal fun exclusionReason(case: SpecCase): String? {
    val file = case.id.substringBefore(' ')
    val mustache = file.endsWith(".json")
    return when {
        // H.003 (13dc4ed): trackIds is a JS compiler feature. No options.ids / hashIds / data.contextPath.
        file == "track-ids.js" ->
            "trackIds dropped (H.003 13dc4ed): options.ids, hashIds, and data.contextPath are JS compiler output"

        // H.003 (13dc4ed) / H.004 (c349822): user decorators are not the inline-partial decorator.
        case.id.startsWith("blocks.js > blocks > decorators") ->
            "generic user decorators dropped (H.003 13dc4ed, H.004 c349822); only *inline / @partial-block is implemented"

        // H.003 (13dc4ed): context values are Map/List/primitives. new Boolean(false) is not that.
        case.id == "basic.js > basic context > false #1" ||
            case.id == "basic.js > basic context > false #4" ->
            "boxed Boolean dropped (H.003 13dc4ed): new Boolean(false) is not a Map, List, or primitive"

        // H.004 (c349822): each walks every list slot. JSON has no holes, so the fixture is [null, …].
        case.id.contains("GH-1065") ->
            "sparse arrays dropped (H.004 c349822): JSON turns holes into null; each does not skip nulls"

        // stringParams types/values are implemented. The context stack (options.contexts / hashContexts) is not.
        case.id.startsWith("string-params.js > string params mode > when inside a block") ->
            "options.contexts is not on HelperOptions (H.005: string-params context stack is out of scope)"
        case.id.startsWith("string-params.js > string params mode > hash parameters get context") ->
            "options.hashContexts / options.contexts are not on HelperOptions (H.005 string-params context stack)"

        // H.003 (13dc4ed): own keys only. No __proto__ walk, no allowProtoMethodsByDefault.
        case.id.contains("prototype objects") ->
            "prototype walk dropped (H.003 13dc4ed): __proto__ and allowProtoMethodsByDefault are not the map contract"

        // The extractor drops accessors (no value to bind). A getter that changes on each read is not a map.
        case.id.contains("GHSA-442j-39wm-28r2") ->
            "JS accessors dropped (H.003 13dc4ed): a getter that returns first-read then second-read is not representable"

        // spec.js: "Our lambda implementation knowingly deviates from the optional Mustache lambda spec".
        file == "~lambdas.json" ->
            "optional mustache lambdas (spec.js skips ~lambdas): handlebars lambdas do not reparse or switch delimiters"

        // handlebars.l has no {{>*name}}. Dynamic partials are {{> (expr)}}. spec/mustache in the pin is empty.
        file == "~dynamic-names.json" ->
            "mustache {{>*name}} is not handlebars syntax (dynamic partials are {{> (expr)}}; H.002 lexer)"

        // Inheritance in handlebars is {{#> partial}} / @partial-block, not mustache {{$block}}.
        file == "~inheritance.json" ->
            "mustache {{${'$'}block}} inheritance is not handlebars (H.004 uses {{#> }} and @partial-block)"

        // spec.js: "We also choose to throw if partials are not found".
        file == "partials.json" && case.id.endsWith("Failed Lookup") ->
            "missing partials throw (spec.js); mustache renders empty. Intentional divergence"

        // spec.js: "We nest the entire response from partials, not just the literals".
        file == "partials.json" && case.id.endsWith("Standalone Indentation") ->
            "partial indent covers the whole result (spec.js), not only literals"

        // spec.js skips every {{= template. The delimiters file is that feature.
        mustache && (
            file == "delimiters.json" ||
                "{{=" in case.template ||
                case.partials.values.any { it is String && "{{=" in it }
            ) ->
            "set-delimiter {{= is not handlebars syntax (spec.js skips these templates)"

        else -> null
    }
}
