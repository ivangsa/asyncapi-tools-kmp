# Gitter Streaming API 1.0.0 documentation

* Specification ID: `tag:stream.gitter.im,2022:api`


## Table of Contents

* [Servers](#servers)
  * [production](#production-server)
* [Operations](#operations)
  * [SEND /rooms/{roomId}/{resource}](#send-roomsroomidresource-operation)

## Servers

### `production` Server

* URL: `https://stream.gitter.im/v1`
* Protocol: `https 1.1`


#### Security

##### Security Requirement 1

* Type: `HTTP`
  * Scheme: bearer







## Operations

### SEND `/rooms/{roomId}/{resource}` Operation

* Operation ID: `sendRoomInfo`

#### Parameters

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| roomId | string | Id of the Gitter room. | examples (`"53307860c3599d1de448e19d"`) | - | **required** |
| resource | string | The resource to consume. | allowed (`"chatMessages"`, `"events"`) | - | **required** |


#### `http` Operation specific information

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| method | - | - | `"POST"` | - | - |

Sending **one of** the following messages:

#### Message `chatMessage`

*A message represents an individual chat message sent to a room. They are a sub-resource of a room.*

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| id | string | ID of the message. | - | - | - |
| text | string | Original message in plain-text/markdown. | - | - | - |
| html | string | HTML formatted message. | - | - | - |
| sent | string | ISO formatted date of the message. | - | format (`date-time`) | - |
| fromUser | object | User that sent the message. | - | - | **additional properties are allowed** |
| fromUser.id | string | Gitter User ID. | - | - | - |
| fromUser.username | string | Gitter/GitHub username. | - | - | - |
| fromUser.displayName | string | Gitter/GitHub user real name. | - | - | - |
| fromUser.url | string | Path to the user on Gitter. | - | - | - |
| fromUser.avatarUrl | string | User avatar URI. | - | format (`uri`) | - |
| fromUser.avatarUrlSmall | string | User avatar URI (small). | - | format (`uri`) | - |
| fromUser.avatarUrlMedium | string | User avatar URI (medium). | - | format (`uri`) | - |
| fromUser.v | number | Version. | - | - | - |
| fromUser.gv | string | Stands for "Gravatar version" and is used for cache busting. | - | - | - |
| unread | boolean | Boolean that indicates if the current user has read the message. | - | - | - |
| readBy | number | Number of users that have read the message. | - | - | - |
| urls | array&lt;string&gt; | List of URLs present in the message. | - | - | - |
| urls (single item) | string | - | - | format (`uri`) | - |
| mentions | array&lt;object&gt; | List of @Mentions in the message. | - | - | - |
| mentions.screenName | string | - | - | - | - |
| mentions.userId | string | - | - | - | - |
| mentions.userIds | array&lt;string&gt; | - | - | - | - |
| mentions.userIds (single item) | string | - | - | - | - |
| issues | array&lt;object&gt; | List of #Issues referenced in the message. | - | - | - |
| issues.number | string | - | - | - | - |
| meta | array&lt;any&gt; | Metadata. This is currently not used for anything. | - | - | - |
| meta (single item) | any | - | - | - | **additional properties are allowed** |
| v | number | Version. | - | - | - |
| gv | string | Stands for "Gravatar version" and is used for cache busting. | - | - | - |

> Examples of payload _(generated)_

```json
""
```


#### `http` Message specific information

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| headers | object | - | - | - | **additional properties are allowed** |
| headers.Transfer-Encoding | string | - | const (`"chunked"`) | - | - |
| headers.Trailer | string | - | const (`"\r\n"`) | - | - |

#### Message `heartbeat`

*Its purpose is to keep the connection alive.*

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | string | - | allowed (`"
"`) | - | - |

> Examples of payload _(generated)_

```json
""
```


#### `http` Message specific information

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| headers | object | - | - | - | **additional properties are allowed** |
| headers.Transfer-Encoding | string | - | const (`"chunked"`) | - | - |
| headers.Trailer | string | - | const (`"\r\n"`) | - | - |


