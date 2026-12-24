// npm package of a KMP module with a JS executable (D.003): `:<module>:npmPackage` → `build/npm` (then `npm pack` there).
// Package = the module's hand-written `npm/` folder + lib/ (Kotlin/JS production ES modules) + LICENSE + package.json.
// dependencies = the npm deps Kotlin/JS declares for the module (jsPublicPackageJson).
interface NpmPackageExtension {
    val packageName: Property<String>
    val packageDescription: Property<String>

    /** Entry points of package.json: `bin`, `exports`, `types`, ... */
    val entryPoints: MapProperty<String, Any>
}

val npm = extensions.create<NpmPackageExtension>("npm")

val npmPackage by tasks.registering(Sync::class) {
    group = "distribution"
    description = "Assembles the npm package in build/npm."
    // By name: Kotlin registers these tasks when the module declares its JS executable, after this plugin is applied.
    dependsOn("jsProductionExecutableCompileSync", "jsPublicPackageJson")
    val depsFile = layout.buildDirectory.file("tmp/jsPublicPackageJson/package.json")
    val moduleName = project.name
    val moduleVersion = project.version.toString()
    val packageJson = provider {
        linkedMapOf(
            "name" to npm.packageName.get(),
            "version" to moduleVersion,
            "description" to npm.packageDescription.get(),
            "license" to "Apache-2.0",
            "repository" to mapOf(
                "type" to "git",
                "url" to "git+https://github.com/asyncapi/asyncapi-tools-kmp.git",
                "directory" to moduleName,
            ),
            "type" to "module",
        ) + npm.entryPoints.get() + mapOf("engines" to mapOf("node" to ">=18"))
    }
    inputs.file(depsFile)
    inputs.property("packageJson", packageJson)
    from(layout.buildDirectory.dir("compileSync/js/main/productionExecutable/kotlin")) {
        include("*.mjs")
        into("lib")
    }
    from("npm")
    from(rootDir.resolve("LICENSE"))
    into(layout.buildDirectory.dir("npm"))
    doLast {
        val declared = groovy.json.JsonSlurper().parse(depsFile.get().asFile) as Map<*, *>
        val content = packageJson.get() + mapOf("dependencies" to (declared["dependencies"] ?: emptyMap<String, String>()))
        destinationDir.resolve("package.json")
            .writeText(groovy.json.JsonOutput.prettyPrint(groovy.json.JsonOutput.toJson(content)) + "\n")
    }
}
