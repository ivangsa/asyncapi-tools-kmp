# RPC Server Example 1.0.0 documentation

* Specification ID: `urn:example:rpcserver`
* Default content type: [application/json](https://www.iana.org/assignments/media-types/application/json)

This example demonstrates how to define an RPC server.

## Table of Contents

* [Servers](#servers)
  * [production](#production-server)
* [Operations](#operations)
  * [SEND {queue}](#send-queue-operation)
  * [RECEIVE rpc_queue](#receive-rpc_queue-operation)

## Servers

### `production` Server

* URL: `amqp://rabbitmq.example.org/`
* Protocol: `amqp`



## Operations

### SEND `{queue}` Operation

* Operation ID: `sendSumResult`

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
| ack | - | - | `"true"` | - | - |

#### Message `sendSumResult`

* Message ID: `sendSumResult`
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



### RECEIVE `rpc_queue` Operation

* Operation ID: `sum`

#### `amqp` Channel specific information

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| is | - | - | `"queue"` | - | - |
| queue | - | - | - | - | - |
| queue.durable | - | - | `"false"` | - | - |

#### Message `sum`

* Message ID: `sum`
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



