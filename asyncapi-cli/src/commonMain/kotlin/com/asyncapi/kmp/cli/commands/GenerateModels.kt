package com.asyncapi.kmp.cli.commands

import com.asyncapi.kmp.engine.absolute
import com.asyncapi.kmp.engine.describeSource
import com.asyncapi.kmp.engine.listTree
import com.asyncapi.kmp.engine.loadConfigFile
import com.asyncapi.kmp.engine.writeOutput
import com.asyncapi.kmp.cli.CliIo
import com.asyncapi.kmp.engine.CliServices
import com.asyncapi.kmp.engine.errors.ApplicationError
import com.asyncapi.kmp.engine.errors.CliErrorCode
import com.asyncapi.kmp.engine.generator.GenerationSteps
import com.asyncapi.kmp.engine.generator.ModelsConfigBuilder
import com.asyncapi.kmp.cli.input.ProxyOptions
import com.asyncapi.kmp.cli.output.CliDiagnostic
import com.asyncapi.kmp.cli.output.DiagnosticLevel
import com.asyncapi.kmp.cli.output.DiagnosticsFormat
import com.asyncapi.kmp.cli.output.FailSeverity
import com.asyncapi.kmp.cli.output.StructuredOutput
import com.asyncapi.kmp.cli.output.formatDiagnostics
import com.asyncapi.kmp.cli.output.governanceMessage
import com.asyncapi.kmp.modelina.config.ModelinaConfig
import com.asyncapi.kmp.modelina.config.ModelinaLanguage
import com.asyncapi.kmp.modelina.util.FormatHelpers
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.groups.provideDelegate
import com.github.ajalt.clikt.parameters.options.default
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.multiple
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.types.choice

/**
 * `asyncapi generate models <language> <file>`: typed models for every Modelina language (D29).
 * `--config` / `--preset` / `--option` build a [ModelinaConfig]; language flags are aliases of the same config.
 * `-o` writes a directory (anything except the exact value `stdout`); omitting it prints complete models.
 *
 * File contents are compared with `testing/oracle/goldens` (D10, OQ25). `testing/oracle/cli` covers exit codes and flags only.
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
        val parser = GenerationSteps.parseForModels(services, spec, proxySettings)
        val document = GenerationSteps.document(parser)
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
        val warnings = LinkedHashSet<String>()
        val generated = GenerationSteps.generateModels(config, document.effectiveRoot, directory, spec.baseUri, warnings)
        warnings.forEach { logErr("Warning: $it") }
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
                "warnings" to warnings.map { linkedMapOf("code" to "MODEL_GENERATION_WARNING", "message" to it) },
            ),
        )
    }

    private suspend fun loadConfig(): MutableMap<String, Any?> {
        val path = configPath ?: return linkedMapOf()
        return ModelsConfigBuilder.copyConfig(services.loadConfigFile(path))
    }

    private fun buildConfig(language: ModelinaLanguage, map: MutableMap<String, Any?>): ModelinaConfig =
        ModelsConfigBuilder(language, languageArg, map).build(presetFlags, optionFlags, packageName, namespace) {
            languageFlags(language)
        }

    /** Language flags (aliases of presets/options). */
    private fun ModelsConfigBuilder.languageFlags(language: ModelinaLanguage) {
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

    private fun listFiles(dir: String): List<String> = services.listTree(dir)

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

private const val INVALID_DOCUMENT = "Input is not a correct AsyncAPI document so it cannot be processed."
