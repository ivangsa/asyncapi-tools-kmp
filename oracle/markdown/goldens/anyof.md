# AnyOf example 1.0.0 documentation


## Table of Contents

* [Operations](#operations)
  * [RECEIVE test](#receive-test-operation)

## Operations

### RECEIVE `test` Operation

* Operation ID: `test`

#### Message `testMessages`

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | anyOf | - | - | - | **additional properties are allowed** |
| 0 (anyOf item) | object | - | - | - | **additional properties are allowed** |
| 0.key | string | - | - | - | - |
| 1 (anyOf item) | object | - | - | - | **additional properties are allowed** |
| 1.key2 | string | - | - | - | - |

> Examples of payload _(generated)_

```json
{
  "key": "string"
}
```



