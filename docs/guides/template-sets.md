# Writing a template set

A template set is a folder of text files: a manifest that says which files to generate, and
[Handlebars](https://handlebarsjs.com/guide/) templates. Nothing to compile. AsyncAPI 3.x documents only.

```bash
asyncapi new template -n my-set                                  # manifest, one template, one partial, one helper
asyncapi generate fromTemplate asyncapi.yml ./my-set -o out --force-write
```

Read [asyncapi-generator-templates/spring](../../asyncapi-generator-templates/spring) as a complete example.

## Manifest: `asyncapi-template.yaml`

```yaml
name: my-set
description: One producer class per service
asyncapi: ">=3.0.0 <4.0.0"
options:                                   # -p basePackage=com.example
  basePackage:
    type: string                           # string | boolean | number | enum (with `values`)
    required: true
    description: Root package of the generated code
templates:
  - slot: producerByService                # rendered once per service that sends messages
    template: templates/Producer.java.hbs
    target: "src/main/java/{{dotPath basePackage}}/{{serviceName}}Producer.java"
    when: "{{not (eq basePackage 'none')}}" # optional
models:                                    # optional: Modelina models in the same run
  language: java
  target: "src/main/java/{{dotPath basePackage}}/model"
  completeOptions:
    packageName: "{{basePackage}}.model"
```

`models.language` is any language of `generate models`; for [Blood](blood.md) use `completeOptions: { namespace: events }`.

`template`, `target`, `when` and the values of `models` may contain expressions. Files that do not end in `.hbs` are
copied as they are. `partials/*.hbs` are available as `{{> name}}`.

## Slots: how often a template runs

| slot | once per | variables |
|---|---|---|
| `common` | run | |
| `producer`, `consumer` | run, if there is any service of that side | `services` |
| `producerByService`, `consumerByService` | service (operations grouped by tag) | `serviceName`, `operations`, `messages`, `operationRoleType` |
| `producerByOperation`, `consumerByOperation` | operation | `operation`, `operationId`, `channel`, `channelName`, `messages`, `serviceName` |
| `producerByChannel`, `consumerByChannel` | channel used by a service | `channel`, `channelName`, `operations`, `messages`, `serviceName` |
| `byMessage` | message | `message`, `messageName` |
| `bySchema` | schema in `components` | `schema`, `schemaName` |
| `byServer` | server | `server`, `serverName` |

Every template also sees `asyncapi` (the whole resolved document) and the options by name.

**Role.** An AsyncAPI 3 document describes one application. `-p role=provider` (default) generates that application:
`send` operations are producers, `receive` ones consumers. `role=client` generates the other end, so they swap.
`operationIds`, `excludeOperationIds` and `bindingTypes` narrow the operations; every set has these options.

## Templates

```handlebars
package {{basePackage}};

public interface {{serviceName}}Producer {
{{#each operations as |operation|}}
  {{#each (operationMessages operation) as |message|}}
    void {{operationIdOf operation}}({{{typeName message}}} payload);
  {{/each}}
{{/each}}
}
```

- `{{x}}` escapes HTML; use `{{{x}}}` for code that may contain `<`, `>` or quotes.
- `typeName message` is the class name of the payload: the one Modelina generates, or the Avro record.
- Casing, text, JSONPath, imports, sample payloads: [all helpers](../template-helpers.md).

## Your own helpers

Each top-level function in `helpers/*.js` becomes a helper with its name; a leading `_` keeps it private.

```js
function topicOf(channel, options) {
  return (options.hash.prefix || '') + _get(channel, 'address');
}

function _get(value, key) {
  return value == null ? '' : value[key];
}
```

`{{topicOf channel prefix='dev.'}}`. The code runs in a sandbox, the same on Java, Node.js and the native executable: no
`require`, files, network or timers, and it cannot call the built-in helpers (pass their result as an argument:
`type=(typeName message)`). Exact rules: [script-helper contract](../porting/rules/generator.md#script-helper-contract-d38-g012-shared-with-zenwave-sdk).

## Sharing a set

Put it in a git repository, a zip, or a jar for the Maven plugin (`classpath:`). Users of a remote set with helpers have
to accept them with `--trust-template-scripts`. Keep the output deterministic (no dates) so that regenerating produces
no diff.
