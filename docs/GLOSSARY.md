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
