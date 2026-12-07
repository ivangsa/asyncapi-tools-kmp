# AsyncAPI tools KMP (parser + Modelina)

Kotlin Multiplatform port of AsyncAPI parsing and model generation, aimed at "AsyncAPI document → DTOs in a target language".

## Language

**Resolved map**:
The document as a graph of plain maps/lists/scalars, with every `$ref` replaced by its target; shared targets and cycles are the same node instance.
_Avoid_: map of maps, dereferenced JSON, effective JSON (when talking to Modelina)

**Map contract**:
The documented rules a **Resolved map** must satisfy to be fed into Modelina.

**Input processor**:
A semantic adapter that turns a loaded document (a **Resolved map**) into named root models; it never reads files or text.
_Avoid_: parser, loader

**Parser ids**:
The parser-js extensions `x-parser-schema-id` and `x-parser-message-name` that name every schema and message.
_Avoid_: anonymous ids, generated names

**Oracle**:
Upstream TypeScript Modelina run on the same input, whose output is the expected result for the port.

**Output language**:
A language Modelina generates DTO source code in (Java, C#, TypeScript, ...).
_Avoid_: target, target language

**Runtime target**:
A platform the tooling itself runs on (JVM, Node.js, later .NET and Python via native library).
_Avoid_: target, platform language

## CLI and generator

**Structural validation**:
Checking that a document loads, its `$ref`s resolve, and it conforms to the official JSON Schema of its AsyncAPI version; no semantic or style rules.
_Avoid_: linting, governance

**SDK**:
Generated code meant to be consumed as a dependency and regenerated, never edited: producer/consumer APIs, their implementations, test doubles and models.
_Avoid_: client (when meaning the whole generated library)

**Scaffold**:
A one-shot generated project skeleton meant to be edited after generation (main class, build files, placeholder business logic). Not a goal of the generator.
_Avoid_: template (for the output)

**Template set**:
A self-contained, loadable unit of text templates, partials, helpers and a **Manifest** that generates one kind of **SDK** or document from an AsyncAPI document.
_Avoid_: template (for the whole unit), plugin, generator

**Manifest**:
The file declaring a **Template set**: its options, accepted AsyncAPI versions, and which template renders into which **Slot** and target path.

**Slot**:
A point of the generation walk (whole document, per service, per operation, per channel, per message...) at which templates are rendered with a fixed context.

**Service**:
The group of operations, by tag, for which a **Template set** generates one producer or consumer API.
_Avoid_: tag (when meaning the generated unit)

**Role**:
Whether the generated code is the `provider` or the `client` of the document; together with each operation's action it decides producer vs consumer.

**Semantic helper**:
A built-in helper that encodes an AsyncAPI 3 rule (operation messages, reply, role × action, services) so **Template sets** never re-derive it.

**Script helper**:
A pure JavaScript function shipped inside a **Template set** and callable from its templates.
_Avoid_: hook

**Built-in template set**:
A **Template set** embedded in the CLI and addressed by name (`markdown`, `html`).
