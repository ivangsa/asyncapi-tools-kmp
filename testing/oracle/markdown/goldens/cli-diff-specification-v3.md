# AsyncAPI Sample App 1.0.1 documentation

* Specification ID: `urn:example:com:smartylighting:streetlights:server`
* License: [Apache 2.0](https://www.apache.org/licenses/LICENSE-2.0.html)
* Terms of service: [https://asyncapi.com/terms/](https://asyncapi.com/terms/)
* Default content type: [application/json](https://www.iana.org/assignments/media-types/application/json)
* Support: [API Support](https://www.asyncapi.com/support)
* Email support: [support@asyncapi.org](mailto:support@asyncapi.org)

[Find more info here](https://www.asyncapi.com)

This is a sample app.
##### Specification tags

| Name | Description | Documentation |
|---|---|---|
| e-commerce | - | - |
| another-tag | Description... | - |


## Table of Contents

* [Servers](#servers)
  * [default](#default-server)
  * [production](#production-server)
  * [withProtocol](#withprotocol-server)
* [Operations](#operations)
  * [RECEIVE smartylighting/streetlights/1/0/event/{streetlightId}/lighting/measured](#receive-smartylightingstreetlights10eventstreetlightidlightingmeasured-operation)
  * [RECEIVE smartylighting/streetlights/1/0/action/{streetlightId}/turn/on](#receive-smartylightingstreetlights10actionstreetlightidturnon-operation)
  * [SEND smartylighting/streetlights/1/0/action/{streetlightId}/turn/on](#send-smartylightingstreetlights10actionstreetlightidturnon-operation)
  * [SEND smartylighting/streetlights/1/0/action/{streetlightId}/turn/off](#send-smartylightingstreetlights10actionstreetlightidturnoff-operation)
  * [SEND smartylighting/streetlights/1/0/action/{streetlightId}/dim](#send-smartylightingstreetlights10actionstreetlightiddim-operation)

## Servers

### `default` Server

* URL: `mqtt://api.streetlights.smartylighting.com:{port}/`
* Protocol: `mqtt`

Test broker

#### URL Variables

| Name | Description | Default value | Allowed values |
|---|---|---|---|
| port | Secure connection (TLS) is available through port 8883. | `1883` | `1883`, `8883` |

#### Security

##### Security Requirement 1

* Type: `API key`
  * In: user

  Provide your API key as the user and leave the password empty.



##### Security Requirement 2

* Type: `OAuth2`
  * Flows:

    Required scopes: `write:pets`

    | Flow | Auth URL | Token URL | Refresh URL | Scopes |
    |---|---|---|---|---|
    | Authorization Code | - | - | - | - |
    | Client credentials | - | - | - | - |
    | Implicit | [https://example.com/api/oauth/dialog](https://example.com/api/oauth/dialog) | - | - | `write:pets`, `read:pets` |
    | Password | - | - | - | - |






##### Security Requirement 3

* Type: `Open ID`
  * OpenID Connect URL: [https://example.com/api](https://example.com/api)







### `production` Server

* URL: `mqtt://api.streetlights.smartylighting.com:{port}/some/path`
* Protocol: `mqtt`

Test broker

#### URL Variables

| Name | Description | Default value | Allowed values |
|---|---|---|---|
| port | Secure connection (TLS) is available through port 8883. | `1883` | `1883`, `8883` |

#### Security

##### Security Requirement 1

* Type: `API key`
  * In: user

  Provide your API key as the user and leave the password empty.






### `withProtocol` Server

* URL: `mqtt://api.streetlights.smartylighting.com:{port}/some/path`
* Protocol: `mqtt`

Test broker

#### URL Variables

| Name | Description | Default value | Allowed values |
|---|---|---|---|
| port | Secure connection (TLS) is available through port 8883. | `1883` | `1883`, `8883` |

#### Security

##### Security Requirement 1

* Type: `API key`
  * In: user

  Provide your API key as the user and leave the password empty.






## Operations

### RECEIVE `smartylighting/streetlights/1/0/event/{streetlightId}/lighting/measured` Operation

* Operation ID: `receiveLightMeasured`
* Available only on servers: [production](#production-server)

#### Parameters

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| streetlightId | string | The ID of the streetlight. | - | - | **required** |


#### Message `lightMeasured`

* Message ID: `lightMeasured`
* Content type: [application/json](https://www.iana.org/assignments/media-types/application/json)

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |

> Examples of payload _(generated)_

```json
{}
```



### RECEIVE `smartylighting/streetlights/1/0/action/{streetlightId}/turn/on` Operation

* Operation ID: `receiveTurnOn`
* Available only on servers: [default](#default-server), [production](#production-server)

#### Parameters

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| streetlightId | string | The ID of the streetlight. | - | - | **required** |


#### Message `lightMeasured`

*Inform about environmental lighting conditions for a particular streetlight.*

* Message ID: `lightMeasured`
* Content type: [application/json](https://www.iana.org/assignments/media-types/application/json)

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



### SEND `smartylighting/streetlights/1/0/action/{streetlightId}/turn/on` Operation

* Operation ID: `smartylighting/streetlights/1/0/action/{streetlightId}/turn/on.subscribe`
* Available only on servers: [default](#default-server), [production](#production-server)

#### Parameters

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| streetlightId | string | The ID of the streetlight. | - | - | **required** |


Sending **one of** the following messages:

#### Message `customMessageId`

* Message ID: `customMessageId`
* Content type: [application/json](https://www.iana.org/assignments/media-types/application/json)

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |

> Examples of payload _(generated)_

```json
{}
```


#### Message `subscribe.message.2`

* Message ID: `subscribe.message.2`
* Content type: [application/json](https://www.iana.org/assignments/media-types/application/json)

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |

> Examples of payload _(generated)_

```json
{}
```



### SEND `smartylighting/streetlights/1/0/action/{streetlightId}/turn/off` Operation

* Operation ID: `turnOnOff`

#### Parameters

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| streetlightId | string | The ID of the streetlight. | - | - | **required** |


#### Channel extensions

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| x-channelId | - | - | `"customChannelId"` | - | - |

#### Message `subscribe.message.0`

*Command a particular streetlight to turn the lights on or off.*

* Message ID: `subscribe.message.0`
* Content type: [application/json](https://www.iana.org/assignments/media-types/application/json)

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



### SEND `smartylighting/streetlights/1/0/action/{streetlightId}/dim` Operation

* Operation ID: `dimLight`

#### Parameters

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| streetlightId | string | The ID of the streetlight. | - | - | **required** |


#### Additional security requirements

##### Security Requirement 1

* Type: `OAuth2`
  * Flows:

    Required scopes: `write:pets`

    | Flow | Auth URL | Token URL | Refresh URL | Scopes |
    |---|---|---|---|---|
    | Authorization Code | - | - | - | - |
    | Client credentials | - | - | - | - |
    | Implicit | [https://example.com/api/oauth/dialog](https://example.com/api/oauth/dialog) | - | - | `write:pets`, `read:pets` |
    | Password | - | - | - | - |








#### Message `dimLight`

*Command a particular streetlight to dim the lights.*

* Message ID: `dimLight`
* Content type: [application/json](https://www.iana.org/assignments/media-types/application/json)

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



