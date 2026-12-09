# Public API 1.0.0 documentation

Public API for others to interact with the system

## Table of Contents

* [Servers](#servers)
  * [mosquitto](#mosquitto-server)
* [Operations](#operations)
  * [RECEIVE comment/liked](#receive-commentliked-operation)

## Servers

### `mosquitto` Server

* URL: `mqtt://test.mosquitto.org/`
* Protocol: `mqtt`


##### Server tags

| Name | Description | Documentation |
|---|---|---|
| env:production | This environment is meant for production use case | - |
| kind:remote | This server is a remote server. Not exposed by the application | - |
| visibility:public | This resource is public and available to everyone | - |

#### `mqtt` Server specific information

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| clientId | - | - | `"public-api"` | - | - |


## Operations

### RECEIVE `comment/liked` Operation

* Operation ID: `receiveCommentLiked`

Others are publishing to you, whenever a comment is liked, for you to do react to such an event.

#### Message `commentLiked`

Message that is being sent when a comment has been liked by someone.

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are NOT allowed** |
| commentId | allOf | - | - | - | **additional properties are allowed** |
| commentId.0 (allOf item) | string | - | - | - | - |
| commentId.1 (allOf item) | any | Id of the comment that was liked | - | - | **additional properties are allowed** |

> Examples of payload _(generated)_

```json
{
  "commentId": "string"
}
```



