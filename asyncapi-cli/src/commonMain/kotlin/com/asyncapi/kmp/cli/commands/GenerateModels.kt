package com.asyncapi.kmp.cli.commands

import com.asyncapi.kmp.cli.CliIo
import com.asyncapi.kmp.cli.CliServices
import com.asyncapi.kmp.cli.document.DocumentText
import com.asyncapi.kmp.cli.errors.ApplicationError
import com.asyncapi.kmp.cli.errors.CliErrorCode
import com.asyncapi.kmp.cli.input.ProxyOptions
import com.asyncapi.kmp.cli.input.ProxySettings
import com.asyncapi.kmp.cli.input.Specification
import com.asyncapi.kmp.cli.io.FileFailure
import com.asyncapi.kmp.cli.io.FileSystemException
import com.asyncapi.kmp.cli.output.CliDiagnostic
import com.asyncapi.kmp.cli.output.DiagnosticLevel
import com.asyncapi.kmp.cli.output.DiagnosticsFormat
import com.asyncapi.kmp.cli.output.FailSeverity
import com.asyncapi.kmp.cli.output.StructuredOutput
import com.asyncapi.kmp.cli.output.formatDiagnostics
import com.asyncapi.kmp.cli.output.governanceMessage
import com.asyncapi.kmp.modelina.config.ModelinaConfig
import com.asyncapi.kmp.modelina.config.ModelinaConfigException
import com.asyncapi.kmp.modelina.config.ModelinaLanguage
import com.asyncapi.kmp.modelina.config.ModelinaPresets
import com.asyncapi.kmp.modelina.config.ModelinaRunner
import com.asyncapi.kmp.modelina.metamodel.OutputModel
import com.asyncapi.kmp.modelina.util.FormatHelpers
import com.asyncapi.kmp.parser.AsyncApiParser
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.groups.provideDelegate
import com.github.ajalt.clikt.parameters.options.default
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.multiple
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.types.choice
import kotlin.coroutines.cancellation.CancellationException

/**
 * `asyncapi generate models <language> <file>`: typed models for every Modelina language (D29).
 * `--config` / `--preset` / `--option` build a [ModelinaConfig]; language flags are aliases of the same config.
 * `-o` writes a directory (anything except the exact value `stdout`); omitting it prints complete models.
 *
 * File contents are compared with `oracle/goldens` (D10, OQ25). `oracle/cli` covers exit codes and flags only.
 *
 * Upstream: src/apps/cli/commands/generate/models.ts, flags/generate/models.flags.ts,
 * modelina-cli helpers/generate.ts
 */
internal class GenerateModels(io: CliIo, private val services: CliServices) :
    AsyncApiCommand("models", "Generates typed models", io) {
    private val languageArg by argument(
        "language",
        help = "typescript, csharp, golang (go), java, javascript, dart, python, rust, kotlin, php, cplusplus, scala",
    )
    private val file by argument("file", help = "Path or URL to the AsyncAPI document, or context-name")
    private val output by option(
        "-o", "--output",
        help = "Output directory for the models. Omit, or pass the exact value stdout, to print them.",
    )
    private val packageName by option(
        "--packageName",
        help = "Package for Go, Java, Kotlin, Python, Dart and Scala. Required for those languages.",
    )
    private val namespace by option(
        "--namespace",
        help = "Namespace for C#, C++ and PHP. Required for those languages.",
    )
    private val configPath by option("--config", help = "Modelina config file (YAML or JSON). Flags override its values.")
    private val presetFlags by option("--preset", help = "Built-in preset: name or name:k=v,k2=v2. Repeatable.").multiple()
    private val optionFlags by option("--option", help = "Generator option k=v (dotted keys nest maps, e.g. indentation.type). Repeatable.").multiple()

    private val tsModelType by option("--tsModelType", help = "TypeScript model type.").choice("class", "interface")
    private val tsEnumType by option("--tsEnumType", help = "TypeScript enum type.").choice("enum", "union")
    private val tsModuleSystem by option("--tsModuleSystem", help = "TypeScript module system.").choice("ESM", "CJS")
    private val tsIncludeComments by option("--tsIncludeComments", help = "TypeScript: add description comments.").flag()
    private val tsExportType by option("--tsExportType", help = "TypeScript export type.").choice("default", "named")
    private val tsJsonBinPack by option("--tsJsonBinPack", help = "Not supported (D8).").flag()
    private val tsMarshalling by option("--tsMarshalling", help = "TypeScript: marshalling functions.").flag()
    private val tsExampleInstance by option("--tsExampleInstance", help = "TypeScript: example instance.").flag()
    private val tsRawPropertyNames by option("--tsRawPropertyNames", help = "TypeScript: keep raw property names.").flag()

    private val csharpAutoImplement by option("--csharpAutoImplement", help = "C#: auto-implemented properties.").flag()
    private val csharpNewtonsoft by option("--csharpNewtonsoft", help = "C#: Newtonsoft serialization.").flag()
    private val csharpArrayType by option("--csharpArrayType", help = "C#: array type.").choice("Array", "List")
    private val csharpHashcode by option("--csharpHashcode", help = "C#: GetHashCode.").flag()
    private val csharpEqual by option("--csharpEqual", help = "C#: Equals.").flag()
    private val csharpSystemJson by option("--csharpSystemJson", help = "C#: System.Text.Json.").flag()

    private val goIncludeComments by option("--goIncludeComments", help = "Go: description comments.").flag()
    private val goIncludeTags by option("--goIncludeTags", help = "Go: json tags.").flag()
    private val javaIncludeComments by option("--javaIncludeComments", help = "Java: description comments.").flag()
    private val javaJackson by option("--javaJackson", help = "Java: Jackson annotations.").flag()
    private val javaConstraints by option("--javaConstraints", help = "Java: constraint annotations.").flag()
    private val javaArrayType by option("--javaArrayType", help = "Java: array type.").choice("Array", "List")
    private val pyDantic by option("--pyDantic", help = "Python: Pydantic models.").flag()

    private val noInteractive by option("--no-interactive", help = "Disable interactive mode and run with the provided flags.").flag()
    private val logDiagnostics by option("--log-diagnostics", help = "log validation diagnostics or not")
        .flag("--no-log-diagnostics", default = false)
    // QUIRK Q321 (fixed): only stylish|json; other Spectral formats are a flag error
    private val diagnosticsFormat by option("--diagnostics-format", help = "format to use for validation diagnostics")
        .choice(*DiagnosticsFormat.ids.toTypedArray())
        .default(DiagnosticsFormat.STYLISH.id)
    private val failSeverity by option("--fail-severity", help = "diagnostics of this level or above will trigger a failure exit code")
        .choice(*FailSeverity.ids.toTypedArray())
        .default(FailSeverity.ERROR.id)
    private val saveOutput by option("-s", "--save-output", help = "The output file name. Omitting this flag the result will be printed in the console.")
    private val proxy by ProxyOptions()

    override suspend fun execute(): StructuredOutput {
        val language = ModelinaLanguage.fromId(languageArg) ?: throw ApplicationError(
            CliErrorCode.GENERATION_LANGUAGE_UNSUPPORTED,
            "Unsupported model generation language: $languageArg.",
        )
        if (tsJsonBinPack) {
            throw ApplicationError(
                CliErrorCode.CLI_FLAG_INVALID,
                "--tsJsonBinPack is not supported (D8): the jsonbinpack preset is not ported.",
            )
        }
        // QUIRK Q314 (fixed): upstream prompts when --no-interactive is true. This CLI never prompts.
        if (noInteractive) {
            // accepted and ignored
        }

        val proxySettings = proxy.settings(services.env)
        // QUIRK Q317 (fixed): --json must not wrap every load failure as SPEC_FILE_NOT_FOUND
        val spec = services.input.load(file, proxySettings)
        val configMap = loadConfig()
        val parser = parseSpec(spec, proxySettings)
        val document = try {
            parser.getDocument()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Throwable) {
            throw ApplicationError(
                CliErrorCode.DOCUMENT_PARSE_FAILED,
                "Failed to parse the AsyncAPI document: ${error.message}",
                cause = error,
            )
        }
        val source = spec.location ?: "-"
        val diagnostics = document.parserDiagnostics.map { CliDiagnostic.from(it, source) }
        val fail = FailSeverity.of(failSeverity)
        val format = DiagnosticsFormat.of(diagnosticsFormat) ?: DiagnosticsFormat.STYLISH
        val parserErrors = diagnostics.filter { it.code == "parser" }
        val invalid = diagnostics.any { it.severity.rank <= fail.rank }
        emitDiagnostics(spec.describe(), diagnostics, format, invalid || parserErrors.isNotEmpty())
        if (parserErrors.isNotEmpty()) {
            throw ApplicationError(
                CliErrorCode.DOCUMENT_PARSE_FAILED,
                "Failed to parse the AsyncAPI document: ${parserErrors.first().message}",
                linkedMapOf("diagnostics" to parserErrors.map { it.toEnvelope() }),
            )
        }
        if (invalid) throw invalidDocument(diagnostics, source)

        val config = buildConfig(language, configMap)
        val toFiles = output != null && output != "stdout"
        val directory = if (toFiles) services.absolute(output!!) else null
        val generated = generate(config, document.effectiveRoot, directory)
        val written = if (directory != null) listFiles(directory) else emptyList()
        val summary = if (toFiles) {
            generated.joinToString(", ") { it.modelName }
        } else {
            generated.joinToString("\n") { model ->
                "\n  ## Model name: ${model.modelName}\n  ${model.result}\n        "
            }
        }
        log("Successfully generated the following models: $summary")
        return StructuredOutput.success(
            "Models generated successfully.",
            linkedMapOf(
                "source" to describeSource(services, file, spec),
                "language" to languageArg,
                "outputDirectory" to directory,
                "generatedFiles" to written,
                "models" to generated.map { model ->
                    // QUIRK Q316 (fixed): path was always null, including after -o wrote the file
                    val path = directory?.let { modelPath(written, fileName(config.language, model.modelName)) }
                    linkedMapOf(
                        "name" to model.modelName,
                        "content" to if (toFiles) null else model.result,
                        "path" to path,
                    )
                },
                "logs" to emptyList<String>(),
                "diagnostics" to diagnostics.map { it.toEnvelope() },
                "warnings" to emptyList<Any>(),
            ),
        )
    }

    private suspend fun loadConfig(): MutableMap<String, Any?> {
        val path = configPath ?: return linkedMapOf()
        val absolute = services.absolute(path)
        val text = try {
            services.fs.readText(absolute)
        } catch (error: FileSystemException) {
            val code = if (error.failure == FileFailure.NOT_FOUND) CliErrorCode.FILE_NOT_FOUND else CliErrorCode.FILE_READ_FAILED
            throw ApplicationError(code, "Could not read config file $path: ${error.message}", linkedMapOf("path" to absolute), cause = error)
        }
        val value = try {
            DocumentText.load(text)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Throwable) {
            throw ApplicationError(
                CliErrorCode.CLI_FLAG_VALUE_INVALID,
                "Invalid config file $path: ${error.message}",
                linkedMapOf("path" to absolute),
                cause = error,
            )
        }
        val map = value as? Map<*, *> ?: throw ApplicationError(
            CliErrorCode.CLI_FLAG_VALUE_INVALID,
            "Config file $path must be an object.",
            linkedMapOf("path" to absolute),
        )
        @Suppress("UNCHECKED_CAST")
        return copyPlain(map) as MutableMap<String, Any?>
    }

    /** KMP effective root (parser ids included). [AsyncApiParser.validate] does not replace it. */
    private suspend fun parseSpec(spec: Specification, proxy: ProxySettings): AsyncApiParser {
        val parser = services.input.parser(spec, proxy)
        try {
            // QUIRK Q313 (fixed): a parser-js document walks AsyncAPI 3.x through the v2-API downgrade (OQ7) and yields 0 models
            parser.dereference().applyTraits().convertSchemaFormats().assignParserIds()
            parser.validate()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: ApplicationError) {
            throw error
        } catch (error: Throwable) {
            throw ApplicationError(
                CliErrorCode.DOCUMENT_PARSE_FAILED,
                "Failed to parse the AsyncAPI document: ${error.message}",
                cause = error,
            )
        }
        return parser
    }

    private fun buildConfig(language: ModelinaLanguage, map: MutableMap<String, Any?>): ModelinaConfig {
        val declared = map["language"]
        if (declared != null) {
            val configLanguage = (declared as? String)?.let { ModelinaLanguage.fromId(it) }
            if (configLanguage != language) {
                throw ApplicationError(
                    CliErrorCode.CLI_OPTIONS_CONFLICT,
                    "Config language '$declared' does not match '$languageArg'.",
                    linkedMapOf("config" to declared.toString(), "language" to languageArg),
                )
            }
        }
        map["language"] = language.id
        applyFlags(language, map)
        val processor = section(map, "processor")
        if (!processor.containsKey("avro")) processor["avro"] = true
        return try {
            ModelinaConfig.fromMap(map)
        } catch (error: ModelinaConfigException) {
            throw ApplicationError(CliErrorCode.CLI_FLAG_VALUE_INVALID, error.message ?: "Invalid Modelina config.", cause = error)
        }
    }

    private fun applyFlags(language: ModelinaLanguage, map: MutableMap<String, Any?>) {
        val slots = currentSlots(map)
        fun ensure(name: String, opts: Map<String, Any?> = emptyMap()) {
            if (slots != null) ensurePreset(language, slots, name, opts)
        }
        fun opt(key: String, value: Any?) = putDotted(section(map, "options"), key, value)
        val complete = section(map, "completeOptions")
        for (text in presetFlags) {
            val (name, opts) = parsePreset(text)
            ensure(name, opts)
        }
        for (raw in optionFlags) {
            val eq = raw.indexOf('=')
            val key = if (eq > 0) raw.substring(0, eq).trim() else ""
            if (eq <= 0 || key.isEmpty() || key.split('.').any { it.isEmpty() }) {
                throw ApplicationError(CliErrorCode.CLI_FLAG_VALUE_INVALID, "Invalid --option '$raw' (expected k=v).")
            }
            opt(key, coerce(raw.substring(eq + 1).trim()))
        }

        when (language) {
            ModelinaLanguage.TYPESCRIPT -> {
                tsModelType?.let { opt("modelType", it) }
                tsEnumType?.let { opt("enumType", it) }
                tsModuleSystem?.let { opt("moduleSystem", it) }
                if (tsRawPropertyNames) opt("rawPropertyNames", true)
                tsExportType?.let { complete["exportType"] = it }
                if (tsIncludeComments) ensure("description")
                if (tsMarshalling || tsExampleInstance) {
                    val opts = linkedMapOf<String, Any?>()
                    if (tsMarshalling) opts["marshalling"] = true
                    if (tsExampleInstance) opts["example"] = true
                    ensure("common", opts)
                }
            }
            ModelinaLanguage.CSHARP -> {
                if (csharpAutoImplement) opt("autoImplementedProperties", true)
                csharpArrayType?.let { opt("collectionType", it) }
                if (csharpNewtonsoft) ensure("newtonsoft-serializer")
                if (csharpSystemJson) ensure("json-serializer")
                if (csharpHashcode || csharpEqual) {
                    val opts = linkedMapOf<String, Any?>()
                    // QUIRK Q315 (fixed): preset options are hash and equal; upstream passed hashCode and equals
                    if (csharpHashcode) opts["hash"] = true
                    if (csharpEqual) opts["equal"] = true
                    ensure("common", opts)
                }
            }
            ModelinaLanguage.JAVA -> {
                if (javaIncludeComments) ensure("description")
                if (javaJackson) ensure("jackson")
                if (javaConstraints) ensure("constraints")
                javaArrayType?.let { opt("collectionType", it) }
            }
            ModelinaLanguage.GO -> {
                if (goIncludeComments) ensure("description")
                if (goIncludeTags) ensure("common", mapOf("addJsonTag" to true))
            }
            ModelinaLanguage.PYTHON -> if (pyDantic) ensure("pydantic")
            else -> {}
        }
        applyPackage(language, complete)
        applyNamespace(language, complete, map)
        if (slots != null) {
            if (slots.isEmpty()) map.remove("presets") else map["presets"] = writeSlots(slots)
        }
        val options = map["options"] as? Map<*, *>
        if (options != null && options.isEmpty()) map.remove("options")
        requireNames(language, map)
    }

    private fun applyPackage(language: ModelinaLanguage, complete: MutableMap<String, Any?>) {
        if (language !in PACKAGE_LANGUAGES) return
        packageName?.takeIf { it.isNotBlank() }?.let { complete["packageName"] = it }
    }

    private fun applyNamespace(language: ModelinaLanguage, complete: MutableMap<String, Any?>, map: MutableMap<String, Any?>) {
        val value = namespace?.takeIf { it.isNotBlank() } ?: return
        when (language) {
            ModelinaLanguage.CSHARP, ModelinaLanguage.PHP -> complete["namespace"] = value
            ModelinaLanguage.CPLUSPLUS -> section(map, "options")["namespace"] = value
            else -> {}
        }
    }

    private fun requireNames(language: ModelinaLanguage, map: Map<String, Any?>) {
        val complete = map["completeOptions"] as? Map<*, *>
        val options = map["options"] as? Map<*, *>
        when {
            language in PACKAGE_LANGUAGES -> {
                val name = (complete?.get("packageName") as? String)?.takeIf { it.isNotBlank() }
                if (name == null) throw ApplicationError(CliErrorCode.MODEL_GENERATION_FAILED, packageMessage(display(language)))
            }
            language == ModelinaLanguage.CSHARP || language == ModelinaLanguage.PHP -> {
                val name = (complete?.get("namespace") as? String)?.takeIf { it.isNotBlank() }
                if (name == null) throw ApplicationError(CliErrorCode.MODEL_GENERATION_FAILED, namespaceMessage(display(language)))
            }
            language == ModelinaLanguage.CPLUSPLUS -> {
                val name = (options?.get("namespace") as? String)?.takeIf { it.isNotBlank() }
                if (name == null) throw ApplicationError(CliErrorCode.MODEL_GENERATION_FAILED, namespaceMessage("C++"))
            }
        }
    }

    private suspend fun generate(config: ModelinaConfig, input: Any?, directory: String?): List<OutputModel> =
        try {
            if (directory == null) ModelinaRunner.generateResolvingRefs(config, input)
            else ModelinaRunner.generateToFilesResolvingRefs(config, input, directory)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: ModelinaConfigException) {
            throw ApplicationError(CliErrorCode.CLI_FLAG_VALUE_INVALID, error.message ?: "Invalid Modelina config.", cause = error)
        } catch (error: ApplicationError) {
            throw error
        } catch (error: Throwable) {
            throw ApplicationError(
                CliErrorCode.MODEL_GENERATION_FAILED,
                error.message ?: "An unknown error occurred during model generation.",
                cause = error,
            )
        }

    private fun emitDiagnostics(source: String, diagnostics: List<CliDiagnostic>, format: DiagnosticsFormat, failed: Boolean) {
        if (!failed && logDiagnostics) {
            val message = governanceMessage(source, diagnostics.isNotEmpty(), false)
            log(message)
            val formatted = formatDiagnostics(diagnostics, format, source)
            if (formatted.isNotEmpty()) log(formatted.removeSuffix("\n"))
        }
        val save = saveOutput ?: return
        validateSaveExtension(save, format)
        services.writeOutput(save, formatDiagnostics(diagnostics, format, source))
        if (logDiagnostics) log("Diagnostics saved to $save")
    }

    /** QUIRK Q325 (fixed): extension compared case-insensitively. */
    private fun validateSaveExtension(path: String, format: DiagnosticsFormat) {
        val base = path.substringAfterLast('/').substringAfterLast('\\')
        val dot = base.lastIndexOf('.')
        val actual = if (dot <= 0) "" else base.substring(dot)
        if (!actual.equals(format.extension, ignoreCase = true)) {
            throw ApplicationError(
                CliErrorCode.DIAGNOSTICS_EXTENSION_MISMATCH,
                "Invalid file extension for format \"${format.id}\". Expected extension: \"${format.extension}\"",
                linkedMapOf("path" to path, "format" to format.id, "expectedExtension" to format.extension),
            )
        }
    }

    private fun invalidDocument(diagnostics: List<CliDiagnostic>, source: String): ApplicationError {
        val errors = diagnostics.filter { it.severity == DiagnosticLevel.ERROR }
        val stylish = formatDiagnostics(errors, DiagnosticsFormat.STYLISH, source)
        return ApplicationError(
            CliErrorCode.ASYNCAPI_DOCUMENT_INVALID,
            if (json) INVALID_DOCUMENT else INVALID_DOCUMENT + stylish,
            linkedMapOf("diagnostics" to errors.map { it.toEnvelope() }),
        )
    }

    private fun listFiles(dir: String): List<String> {
        val out = mutableListOf<String>()
        fun walk(path: String) {
            for (name in services.fs.children(path)) {
                val child = services.fs.resolve(path, name)
                when {
                    services.fs.isDirectory(child) -> walk(child)
                    services.fs.isFile(child) -> out += child
                }
            }
        }
        walk(dir)
        return out.sorted()
    }

    private fun fileName(language: ModelinaLanguage, modelName: String): String = when (language) {
        ModelinaLanguage.TYPESCRIPT -> "$modelName.ts"
        ModelinaLanguage.CSHARP -> "$modelName.cs"
        ModelinaLanguage.GO -> "${FormatHelpers.toSnakeCase(modelName)}.go"
        ModelinaLanguage.JAVA -> "$modelName.java"
        ModelinaLanguage.JAVASCRIPT -> "$modelName.js"
        ModelinaLanguage.DART -> "$modelName.dart"
        ModelinaLanguage.PYTHON -> "${FormatHelpers.snakeCase(modelName)}.py"
        ModelinaLanguage.RUST -> "${FormatHelpers.snakeCase(modelName)}.rs"
        ModelinaLanguage.KOTLIN -> "$modelName.kt"
        ModelinaLanguage.PHP -> "$modelName.php"
        ModelinaLanguage.CPLUSPLUS -> "$modelName.hpp"
        ModelinaLanguage.SCALA -> "$modelName.scala"
    }

    private fun modelPath(files: List<String>, name: String): String? =
        files.firstOrNull { file ->
            file.substringAfterLast('/').substringAfterLast('\\') == name
        }
}

private val PACKAGE_LANGUAGES = setOf(
    ModelinaLanguage.JAVA,
    ModelinaLanguage.GO,
    ModelinaLanguage.KOTLIN,
    ModelinaLanguage.PYTHON,
    ModelinaLanguage.DART,
    ModelinaLanguage.SCALA,
)

private const val INVALID_DOCUMENT = "Input is not a correct AsyncAPI document so it cannot be processed."

private val INTEGER = Regex("-?(0|[1-9]\\d*)")

private fun display(language: ModelinaLanguage): String = when (language) {
    ModelinaLanguage.JAVA -> "Java"
    ModelinaLanguage.GO -> "Go"
    ModelinaLanguage.KOTLIN -> "Kotlin"
    ModelinaLanguage.PYTHON -> "Python"
    ModelinaLanguage.DART -> "Dart"
    ModelinaLanguage.SCALA -> "Scala"
    ModelinaLanguage.CSHARP -> "C#"
    ModelinaLanguage.PHP -> "PHP"
    ModelinaLanguage.CPLUSPLUS -> "C++"
    else -> language.id
}

private fun packageMessage(display: String) =
    "In order to generate models to $display, we need to know which package they are under. Add `--packageName=PACKAGENAME` to set the desired package name."

private fun namespaceMessage(display: String) =
    "In order to generate models to $display, we need to know which namespace they are under. Add `--namespace=NAMESPACE` to set the desired namespace."

private class PresetSlot(var name: String, val options: MutableMap<String, Any?>)

private fun currentSlots(map: MutableMap<String, Any?>): MutableList<PresetSlot>? {
    val raw = map["presets"] ?: return mutableListOf()
    if (raw !is List<*>) return null
    val slots = mutableListOf<PresetSlot>()
    for (item in raw) {
        when (item) {
            is String -> slots += PresetSlot(item, linkedMapOf())
            is Map<*, *> -> {
                val name = item["name"] as? String ?: return null
                val opts = item["options"]
                val copied = linkedMapOf<String, Any?>()
                if (opts is Map<*, *>) opts.forEach { (key, value) -> if (key is String) copied[key] = value }
                else if (opts != null) return null
                slots += PresetSlot(name, copied)
            }
            else -> return null
        }
    }
    return slots
}

private fun ensurePreset(language: ModelinaLanguage, slots: MutableList<PresetSlot>, name: String, opts: Map<String, Any?>) {
    val canonical = ModelinaPresets.canonicalName(language, name)
    val wanted = canonical ?: name
    val existing = slots.find { slot -> (ModelinaPresets.canonicalName(language, slot.name) ?: slot.name) == wanted }
    if (existing == null) {
        slots += PresetSlot(wanted, LinkedHashMap(opts))
    } else {
        existing.name = wanted
        existing.options.putAll(opts)
    }
}

private fun writeSlots(slots: List<PresetSlot>): List<Any?> = slots.map { slot ->
    if (slot.options.isEmpty()) slot.name else linkedMapOf("name" to slot.name, "options" to slot.options)
}

private fun parsePreset(text: String): Pair<String, Map<String, Any?>> {
    val colon = text.indexOf(':')
    if (colon < 0) {
        if (text.isBlank()) badPreset(text)
        return text to emptyMap()
    }
    val name = text.substring(0, colon)
    if (name.isBlank()) badPreset(text)
    val rest = text.substring(colon + 1)
    if (rest.isEmpty()) return name to emptyMap()
    val opts = linkedMapOf<String, Any?>()
    for (part in rest.split(',')) {
        val eq = part.indexOf('=')
        if (eq <= 0) badPreset(text)
        val key = part.substring(0, eq).trim()
        if (key.isEmpty()) badPreset(text)
        opts[key] = coerce(part.substring(eq + 1).trim())
    }
    return name to opts
}

private fun badPreset(text: String): Nothing =
    throw ApplicationError(CliErrorCode.CLI_FLAG_VALUE_INVALID, "Invalid --preset '$text' (expected name or name:k=v,k2=v2).")

private fun coerce(raw: String): Any = when {
    raw == "true" -> true
    raw == "false" -> false
    INTEGER.matches(raw) -> {
        val number = raw.toLongOrNull()
        if (number != null && number in Int.MIN_VALUE.toLong()..Int.MAX_VALUE.toLong()) number.toInt() else raw
    }
    else -> raw
}

private fun putDotted(root: MutableMap<String, Any?>, key: String, value: Any?) {
    val parts = key.split('.')
    var cursor = root
    for (part in parts.dropLast(1)) {
        val next = cursor[part]
        if (next is MutableMap<*, *>) {
            @Suppress("UNCHECKED_CAST")
            cursor = next as MutableMap<String, Any?>
        } else {
            val created = linkedMapOf<String, Any?>()
            cursor[part] = created
            cursor = created
        }
    }
    cursor[parts.last()] = value
}

private fun section(map: MutableMap<String, Any?>, key: String): MutableMap<String, Any?> {
    when (val raw = map[key]) {
        null -> {
            val created = linkedMapOf<String, Any?>()
            map[key] = created
            return created
        }
        is MutableMap<*, *> -> {
            @Suppress("UNCHECKED_CAST")
            return raw as MutableMap<String, Any?>
        }
        is Map<*, *> -> {
            val copy = linkedMapOf<String, Any?>()
            raw.forEach { (k, v) -> if (k is String) copy[k] = v }
            map[key] = copy
            return copy
        }
        else -> throw ApplicationError(CliErrorCode.CLI_FLAG_VALUE_INVALID, "$key: expected object")
    }
}

private fun copyPlain(value: Any?): Any? = when (value) {
    is Map<*, *> -> linkedMapOf<String, Any?>().apply {
        value.forEach { (key, item) -> if (key is String) put(key, copyPlain(item)) }
    }
    is List<*> -> value.map { copyPlain(it) }
    else -> value
}
