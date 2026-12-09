# Streetlights Kafka API 1.0.0 documentation

* License: [Apache 2.0](https://www.apache.org/licenses/LICENSE-2.0)
* Default content type: [application/json](https://www.iana.org/assignments/media-types/application/json)

The Smartylighting Streetlights API allows you to remotely manage the city lights.

### Check out its awesome features:

* Turn a specific streetlight on/off 🌃
* Dim a specific streetlight 😎
* Receive real-time information about environmental lighting conditions 📈


## Table of Contents

* [Servers](#servers)
  * [test](#test-server)
  * [test_oauth](#test_oauth-server)
* [Operations](#operations)
  * [RECEIVE smartylighting.streetlights.1.0.event.{streetlightId}.lighting.measured](#receive-smartylightingstreetlights10eventstreetlightidlightingmeasured-operation)
  * [SEND smartylighting.streetlights.1.0.action.{streetlightId}.turn.on](#send-smartylightingstreetlights10actionstreetlightidturnon-operation)
  * [SEND smartylighting.streetlights.1.0.action.{streetlightId}.turn.off](#send-smartylightingstreetlights10actionstreetlightidturnoff-operation)
  * [SEND smartylighting.streetlights.1.0.action.{streetlightId}.dim](#send-smartylightingstreetlights10actionstreetlightiddim-operation)

## Servers

### `test` Server

* URL: `kafka-secure://test.mykafkacluster.org:8092/`
* Protocol: `kafka-secure`

Test broker

#### Security

##### Security Requirement 1

* Type: `ScramSha256`
  * security.protocol: SASL_SSL
  * sasl.mechanism: SCRAM-SHA-256

  Provide your username and password for SASL/SCRAM authentication






### `test_oauth` Server

* URL: `kafka-secure://test.mykafkacluster.org:8093/`
* Protocol: `kafka-secure`

Test port for oauth

#### Security

##### Security Requirement 1

* Type: `OAuth2`
  * security.protocol: SASL_SSL
  * sasl.mechanism: OAUTHBEARER
  * Flows:

    Required scopes: `streetlights:write`, `streetlights:read`

    | Flow | Auth URL | Token URL | Refresh URL | Scopes |
    |---|---|---|---|---|
    | Authorization Code | - | - | - | - |
    | Client credentials | - | [https://example.com/api/oauth/dialog](https://example.com/api/oauth/dialog) | - | `streetlights:read`, `streetlights:write` |
    | Implicit | - | - | - | - |
    | Password | - | - | - | - |



  The oauth security descriptions






## Operations

### RECEIVE `smartylighting.streetlights.1.0.event.{streetlightId}.lighting.measured` Operation

*Inform about environmental lighting conditions of a particular streetlight.*

* Operation ID: `receiveLightMeasurement`
* Available only on servers: [test](#test-server)

The topic on which measured values may be produced and consumed.

#### Parameters

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| streetlightId | string | The ID of the streetlight. | - | - | **required** |


#### `kafka` Operation specific information

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| clientId | string | - | allowed (`"my-app-id"`) | - | - |

#### Message Light measured `lightMeasured`

*Inform about environmental lighting conditions of a particular streetlight.*

* Message ID: `lightMeasured`
* Content type: [application/json](https://www.iana.org/assignments/media-types/application/json)

##### Headers

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| my-app-header | integer | - | - | [ 0 .. 100 ] | - |

> Examples of headers _(generated)_

```json
{
  "my-app-header": 100
}
```


##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| lumens | integer | Light intensity measured in lumens. | - | >= 0 | - |
| sentAt | string | Date and time when the message was sent. | - | format (`date-time`) | - |

> Examples of payload _(generated)_

```json
{
  "lumens": 0,
  "sentAt": "2019-08-24T14:15:22Z"
}
```



### SEND `smartylighting.streetlights.1.0.action.{streetlightId}.turn.on` Operation

* Operation ID: `turnOn`
* Available only on servers: [test_oauth](#test_oauth-server)

#### Parameters

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| streetlightId | string | The ID of the streetlight. | - | - | **required** |


#### Additional security requirements

##### Security Requirement 1

* Type: `OAuth2`
  * Flows:

    Required scopes: `streetlights:read`

    | Flow | Auth URL | Token URL | Refresh URL | Scopes |
    |---|---|---|---|---|
    | Authorization Code | - | - | - | - |
    | Client credentials | - | [https://example.com/api/oauth/dialog](https://example.com/api/oauth/dialog) | - | `streetlights:read`, `streetlights:write` |
    | Implicit | - | - | - | - |
    | Password | - | - | - | - |



  The oauth security descriptions





#### `kafka` Operation specific information

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| clientId | string | - | allowed (`"my-app-id"`) | - | - |

#### Message Turn on/off `turnOnOff`

*Command a particular streetlight to turn the lights on or off.*

* Message ID: `turnOn`
* Content type: [application/json](https://www.iana.org/assignments/media-types/application/json)

##### Headers

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| my-app-header | integer | - | - | [ 0 .. 100 ] | - |

> Examples of headers _(generated)_

```json
{
  "my-app-header": 100
}
```


##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| command | string | Whether to turn on or off the light. | allowed (`"on"`, `"off"`) | - | - |
| sentAt | string | Date and time when the message was sent. | - | format (`date-time`) | - |

> Examples of payload _(generated)_

```json
{
  "command": "on",
  "sentAt": "2019-08-24T14:15:22Z"
}
```



### SEND `smartylighting.streetlights.1.0.action.{streetlightId}.turn.off` Operation

* Operation ID: `turnOff`
* Available only on servers: [test_oauth](#test_oauth-server)

#### Parameters

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| streetlightId | string | The ID of the streetlight. | - | - | **required** |


#### Additional security requirements

##### Security Requirement 1

* Type: `OAuth2`
  * Flows:

    Required scopes: `streetlights:read`

    | Flow | Auth URL | Token URL | Refresh URL | Scopes |
    |---|---|---|---|---|
    | Authorization Code | - | - | - | - |
    | Client credentials | - | [https://example.com/api/oauth/dialog](https://example.com/api/oauth/dialog) | - | `streetlights:read`, `streetlights:write` |
    | Implicit | - | - | - | - |
    | Password | - | - | - | - |



  The oauth security descriptions





#### `kafka` Operation specific information

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| clientId | string | - | allowed (`"my-app-id"`) | - | - |

#### Message Turn on/off `turnOnOff`

*Command a particular streetlight to turn the lights on or off.*

* Message ID: `turnOn`
* Content type: [application/json](https://www.iana.org/assignments/media-types/application/json)

##### Headers

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| my-app-header | integer | - | - | [ 0 .. 100 ] | - |

> Examples of headers _(generated)_

```json
{
  "my-app-header": 100
}
```


##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| command | string | Whether to turn on or off the light. | allowed (`"on"`, `"off"`) | - | - |
| sentAt | string | Date and time when the message was sent. | - | format (`date-time`) | - |

> Examples of payload _(generated)_

```json
{
  "command": "on",
  "sentAt": "2019-08-24T14:15:22Z"
}
```



### SEND `smartylighting.streetlights.1.0.action.{streetlightId}.dim` Operation

* Operation ID: `dimLight`
* Available only on servers: [test_oauth](#test_oauth-server)

#### Parameters

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| streetlightId | string | The ID of the streetlight. | - | - | **required** |


#### Additional security requirements

##### Security Requirement 1

* Type: `OAuth2`
  * Flows:

    Required scopes: `streetlights:read`

    | Flow | Auth URL | Token URL | Refresh URL | Scopes |
    |---|---|---|---|---|
    | Authorization Code | - | - | - | - |
    | Client credentials | - | [https://example.com/api/oauth/dialog](https://example.com/api/oauth/dialog) | - | `streetlights:read`, `streetlights:write` |
    | Implicit | - | - | - | - |
    | Password | - | - | - | - |



  The oauth security descriptions





#### `kafka` Operation specific information

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| clientId | string | - | allowed (`"my-app-id"`) | - | - |

#### Message Dim light `dimLight`

*Command a particular streetlight to dim the lights.*

* Message ID: `dimLight`
* Content type: [application/json](https://www.iana.org/assignments/media-types/application/json)

##### Headers

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| my-app-header | integer | - | - | [ 0 .. 100 ] | - |

> Examples of headers _(generated)_

```json
{
  "my-app-header": 100
}
```


##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| percentage | integer | Percentage to which the light should be dimmed to. | - | [ 0 .. 100 ] | - |
| sentAt | string | Date and time when the message was sent. | - | format (`date-time`) | - |

> Examples of payload _(generated)_

```json
{
  "percentage": 100,
  "sentAt": "2019-08-24T14:15:22Z"
}
```



