# OneOf example 1.0.0 documentation


## Table of Contents

* [Operations](#operations)
  * [RECEIVE test](#receive-test-operation)
  * [SEND test2](#send-test2-operation)

## Operations

### RECEIVE `test` Operation

* Operation ID: `onTestMsg`

#### Message `testMessages`

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | oneOf | - | - | - | **additional properties are allowed** |
| 0 (oneOf item) | object | - | - | - | **additional properties are allowed** |
| 0.key | string | - | - | - | - |
| 1 (oneOf item) | object | - | - | - | **additional properties are allowed** |
| 1.key2 | string | - | - | - | - |

> Examples of payload _(generated)_

```json
{
  "key": "string"
}
```



### SEND `test2` Operation

* Operation ID: `sendTest`

Sending **one of** the following messages:

#### Message `objectWithKey`

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| key | string | - | - | - | - |

> Examples of payload _(generated)_

```json
{
  "key": "string"
}
```


#### Message `objectWithKey2`

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| key2 | string | - | - | - | - |

> Examples of payload _(generated)_

```json
{
  "key2": "string"
}
```



