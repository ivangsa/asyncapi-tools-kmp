# Blood decisions

Only for the `lang/blood` branch. `D` numbers are in [decisions.md](../decisions.md).

- **B1 Permanent branch.** Blood is pre-alpha and changes too fast for `main`. Its code is in its own files, shared files
  only register the language, and `main` is merged into this branch, never the other way.
- **B2 Blood 0.0.28.** Generated code must also compile and pass its tests on 0.0.25. If one shape cannot work on both,
  0.0.28 wins. Reserved words are those of both compilers.
- **B3 Formats are `str`.** The std types for dates, UUIDs and bytes write another text than the one they read. A comment
  gives the format.
- **B4 Optional and nullable.** `Option<T>` for one of them, `std.FieldPatch<T>` for both, so that a missing key and
  `null` stay different. A property with no type accepts `null`, so an optional one is
  `std.FieldPatch<std.json.Value>`, and a union with a member that has no type is nullable. A required one is
  `std.json.Value`, which has its own `Null`. `default` is a comment: filling it in would change what is written back.
- **B5 Additional properties.** Kept in a map only if the schema declares them, `additionalProperties: true` included.
  The core gives `true` to schemas that say nothing, so the generator looks at the raw schema. Options: `all`, `none`,
  and `denyUnknownFields` for closed objects.
- **B6 Unions are enums that check.** The discriminator, or a constant that differs in each type, chooses the variant.
  Otherwise every type is tried, and none or several is an error with the name of the union. A valid `anyOf` value that
  fits two types is refused: choosing one silently could lose data.
- **B7 The discriminator is never lost.** If the payload does not declare it, the union writes it. If then more than one
  value means that payload, the generator fails.
- **B8 One file for each model**, `snake_case`, one namespace. Two models with the same file name, ignoring case, get
  different names; models made by hand fail. Nothing is overwritten.
- **B9 No std regular expressions, no refined types.** `constraints` writes a `validate` function; it leaves out
  `pattern` and inexact `multipleOf` with a warning.
- **B10 Comments by default.** The `description` option is on, and off with `description: false`.
- **B11 `transfusion` marks payloads only.** It adds one derive and nothing else. Transfusion v0.1.0 and v0.2.0 need
  Blood 0.0.25.
- **B12 Own reference files.** Upstream has no Blood generator, so there are no oracle goldens. Files in
  `resources/blood/reference` are compared whole, and Blood tests written from the schemas run on them.
- **B13 Schemas of merged models.** The interpreter gives properties merged by `allOf`, and members of a `oneOf` beside
  `properties`, the schema of the type that holds them. Blood finds their own schema again (`OwnSchemas.kt`) for names,
  comments and limits. The other languages do not change.
