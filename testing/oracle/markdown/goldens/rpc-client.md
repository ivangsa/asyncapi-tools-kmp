# RPC Client Example 1.0.0 documentation

* Specification ID: `urn:example:rpcclient`
* Default content type: [application/json](https://www.iana.org/assignments/media-types/application/json)

This example demonstrates how to define an RPC client.

## Table of Contents

* [Servers](#servers)
  * [production](#production-server)
* [Operations](#operations)
  * [RECEIVE {queue}](#receive-queue-operation)
  * [SEND rpc_queue](#send-rpc_queue-operation)

## Servers

### `production` Server

* URL: `amqp://rabbitmq.example.org/`
* Protocol: `amqp`



## Operations

### RECEIVE `{queue}` Operation

* Operation ID: `receiveSumResult`

#### Parameters

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| queue | string | - | - | - | **required** |


#### `amqp` Channel specific information

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| is | - | - | `"queue"` | - | - |
| queue | - | - | - | - | - |
| queue.exclusive | - | - | `"true"` | - | - |

#### `amqp` Operation specific information

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| ack | - | - | `"false"` | - | - |

#### Message `receiveSumResult`

* Message ID: `receiveSumResult`
* Content type: [application/json](https://www.iana.org/assignments/media-types/application/json)
* Correlation ID: `$message.header#/correlation_id`

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| result | number | - | examples (`7`) | - | - |

> Examples of payload _(generated)_

```json
{
  "result": 7
}
```



### SEND `rpc_queue` Operation

* Operation ID: `requestSum`

#### `amqp` Channel specific information

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| is | - | - | `"queue"` | - | - |
| queue | - | - | - | - | - |
| queue.durable | - | - | `"false"` | - | - |

#### `amqp` Operation specific information

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| ack | - | - | `"true"` | - | - |

#### Message `requestSum`

* Message ID: `requestSum`
* Content type: [application/json](https://www.iana.org/assignments/media-types/application/json)
* Correlation ID: `$message.header#/correlation_id`

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| numbers | array&lt;number&gt; | - | examples (`[4,3]`) | - | - |
| numbers (single item) | number | - | - | - | - |

> Examples of payload _(generated)_

```json
{
  "numbers": [
    4,
    3
  ]
}
```



