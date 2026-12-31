# Blood

Data types for [Blood](https://github.com/anomalyco/blood) with their JSON codec. Blood is pre-alpha: this guide is for
**Blood 0.0.28**, and a later version can break the generated code. The generated code is also tested on 0.0.25.

```bash
asyncapi generate models blood asyncapi.yml -o src/events --namespace events
asyncapi generate models blood asyncapi.yml -o src/events --namespace events \
  --preset constraints --option denyUnknownFields=true
```

One file for each model, all in one namespace (default `models`). Only the types: there is no template set with producers
or consumers.

```blood
let order: events.Order = std.json.decode(text)?
let text = std.json.encode(order)
```

## Types

| Schema | Blood |
|---|---|
| `object` | `struct` that derives `std.Json, Eq, Show` |
| `string`, with any `format` | `str`; the format is a comment and is not checked |
| `integer` | `i64`; `format: int32` is `i32`, also `int8`, `int16`, `uint8` to `uint64` |
| `number` | `f64`; `format: float` is `f32`; `format: decimal` is `std.json.Number`, which keeps every digit |
| `boolean` | `bool` |
| `array` | `Vec<T>`, also with `uniqueItems` |
| `items` with one schema for each position | `struct` with `item0`, `item1`... written as an array |
| `object` with no `properties` | `Map<str, T>` |
| `enum`, `const` | `enum` with the original texts; numbers and mixed types too |
| `oneOf`, `anyOf` | `enum` with one variant for each type |
| no type, or any type (`true`, `{}`, `enum: [null]`) | `std.json.Value` |

| Property | Blood | Missing key | `null` |
|---|---|---|---|
| required | `T` | error | error |
| required, nullable | `Option<T>` | `.None`, then written as `null` | `.None` |
| optional | `Option<T>` | `.None`, not written | `.None`, then not written |
| optional, nullable | `std.FieldPatch<T>` | `.Unchanged`, not written | `.Clear`, written as `null` |
| required, no type | `std.json.Value` | error | `.Null` |
| optional, no type | `std.FieldPatch<std.json.Value>` | `.Unchanged`, not written | `.Clear`, written as `null` |

`null` is a valid value of a property with no type, and of a `oneOf` or `anyOf` with a member that has no type. To read an
optional one:

```blood
match event.payload {
    .Unchanged => "missing",
    .Clear => "null",
    .Set(value) => std.json.encode(value),
}
```

Fields are `snake_case` and types `UpperCamel`; the JSON keeps the names of the schema. A field named as a keyword is
`r#match`. Names that collide get `reserved_` or `Reserved` in front.

## Unknown keys

**Keys that the schema does not declare are skipped when a value is read, so they are lost if the model is written back.**

A schema declares other keys with `additionalProperties: true`, `additionalProperties: {...}` or `patternProperties`: then
the struct has an `additional_properties` map that keeps them.

| `--option` | |
|---|---|
| `additionalProperties=declared` | default: the map only where the schema declares other keys |
| `additionalProperties=all` | also where the schema says nothing about them |
| `additionalProperties=none` | never |
| `denyUnknownFields=true` | where the schema says `additionalProperties: false`, an unknown key is an error |

## Unions

- With a `discriminator`, or a property with a different constant in each type, that key chooses the variant. An unknown,
  missing or `null` key is an error. A struct that does not declare the discriminator does not have the field: the union
  writes the key.
- Without it, every type is tried. No type fits: ``a type of `Pet`, none matched``. More than one fits: ``one type of
  `Pet`, several matched``. A struct does not fit if the value has a key that only
  another type of the union can keep. The generator warns about each pair of types
  that it cannot always tell apart.
- **A value of an `anyOf` that is valid for two types at once is refused**, although JSON Schema accepts it.
- Trying every type is slow for unions that contain themselves many levels deep. Use a discriminator there.

## Presets and options

| Preset | |
|---|---|
| `description` | on by default: descriptions, examples, formats and defaults as `///` comments |
| `constraints` | `Order.validate(x)`: limits of numbers, lengths and arrays, `multipleOf`. It fails with the field and the reason. Reading a value does not call it |
| `transfusion` | adds `events.Event` to the `derive` of the message payloads, for [Transfusion](https://github.com/ZenWave360/blood-transfusion). Add its `events` package to `package.blood` |

No comments: `--option description=false`, or in the `--config` file:

```yaml
language: blood
options:
  description: false
fileOptions:
  asPackage: true          # also writes a package.blood
completeOptions:
  namespace: events
```

**Transfusion v0.1.0 and v0.2.0 work only with Blood 0.0.25**, not with 0.0.28.

## Limits

| Schema | What you get |
|---|---|
| `default` | a comment: a missing key stays missing |
| `pattern` | not checked, Blood has no regular expressions; `constraints` warns |
| `multipleOf: 0.01` | not checked, binary numbers do not have that value; `constraints` warns |
| `1.0` or `1e2` for an `integer` | refused by Blood |
| `3` in a `number` | written back as `3.0`; use `format: decimal` to keep the text |
| a type that always contains itself | the property is optional, with a warning |
| a document whose root is an array, a map or a scalar | nothing for the root, with a warning |
| `null` in an optional property whose type does not allow it | read as missing, so it is not written back |
| a number in the schema with more than 64 bits | the parser reads it as text, in every language |
| a property with an empty key | error |
| two discriminator values for a struct that does not declare the key | error: the value would be lost |

The CLI and the Maven plugin do not show the warnings yet. A Kotlin or Java program gets them in `BloodOptions.logger`.
