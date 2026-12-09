# Pet 1.0.0 documentation

Polymorphic payload with a discriminator (upstream RustGenerator spec `AsyncAPI with polymorphism`, converted to 3.0.0).

## Table of Contents

* [Operations](#operations)
  * [SEND pets](#send-pets-operation)

## Operations

### SEND `pets` Operation

* Operation ID: `sendPet`

#### Message `PetMessage`

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | oneOf | - | - | - | **additional properties are allowed** |
| 0 (oneOf item) | allOf | - | - | - | **additional properties are allowed** |
| 0.0 (allOf item) | object | - | - | - | **additional properties are NOT allowed** |
| 0.0.petType | string | - | - | - | **required** |
| 0.0.name | string | - | - | - | **required** |
| 0.1 (allOf item) | object | - | - | - | **additional properties are NOT allowed** |
| 0.1.petType | string | - | const (`"Cat"`) | - | **additional properties are allowed** |
| 0.1.huntingSkill | string | - | default (`"lazy"`), allowed (`"clueless"`, `"lazy"`, `"adventurous"`, `"aggressive"`) | - | **required** |
| 1 (oneOf item) | allOf | - | - | - | **additional properties are allowed** |
| 1.0 (allOf item) | object | - | - | - | **additional properties are NOT allowed** |
| 1.0.petType | string | - | - | - | **required** |
| 1.0.name | string | - | - | - | **required** |
| 1.1 (allOf item) | object | - | - | - | **additional properties are NOT allowed** |
| 1.1.petType | string | - | const (`"Dog"`) | - | **additional properties are allowed** |
| 1.1.packSize | integer | the size of the pack the dog is from | - | format (`int32`), >= 0 | **required** |
| 2 (oneOf item) | allOf | - | - | - | **additional properties are allowed** |
| 2.0 (allOf item) | object | - | - | - | **additional properties are NOT allowed** |
| 2.0.petType | string | - | - | - | **required** |
| 2.0.name | string | - | - | - | **required** |
| 2.1 (allOf item) | object | - | - | - | **additional properties are NOT allowed** |
| 2.1.petType | string | - | const (`"StickBug"`) | - | **additional properties are allowed** |
| 2.1.color | string | - | - | - | **required** |

> Examples of payload _(generated)_

```json
{
  "petType": "Cat",
  "name": "string",
  "huntingSkill": "clueless"
}
```



