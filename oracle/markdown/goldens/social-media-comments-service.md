# Comments Service 1.0.0 documentation

This service is in charge of processing all the events related to comments.

## Table of Contents

* [Servers](#servers)
  * [mosquitto](#mosquitto-server)
* [Operations](#operations)
  * [RECEIVE comment/liked](#receive-commentliked-operation)
  * [SEND comment/{commentId}/changed](#send-commentcommentidchanged-operation)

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
| clientId | - | - | `"comment-service"` | - | - |


## Operations

### RECEIVE `comment/liked` Operation

* Operation ID: `receiveCommentLiked`

Updates the likes count in the database and sends the new count to the broker.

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



### SEND `comment/{commentId}/changed` Operation

* Operation ID: `sendCommentChange`

Sends the new count to the broker after it has been updated in the database.

#### Parameters

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| commentId | string | ID of the comment | - | - | **required** |


#### Message `commentChanged`

Message that is being sent when a comment have been updated.

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are NOT allowed** |
| commentId | allOf | - | - | - | **additional properties are allowed** |
| commentId.0 (allOf item) | string | - | - | - | - |
| commentId.1 (allOf item) | any | Id of the comment that was changed, such as when someone liked it. | - | - | **additional properties are allowed** |
| likeCount | integer | The new like count of how many have liked the comment. | - | - | - |

> Examples of payload _(generated)_

```json
{
  "commentId": "string",
  "likeCount": 0
}
```



