# Website Backend 1.0.0 documentation


## Table of Contents

* [Servers](#servers)
  * [websiteWebSocketServer](#websitewebsocketserver-server)
  * [mosquitto](#mosquitto-server)
* [Operations](#operations)
  * [SEND comment/liked](#send-commentliked-operation)
  * [RECEIVE like/comment](#receive-likecomment-operation)
  * [RECEIVE comment/{commentId}/changed](#receive-commentcommentidchanged-operation)
  * [SEND update/comment/likes](#send-updatecommentlikes-operation)

## Servers

### `websiteWebSocketServer` Server

* URL: `ws://mycompany.com/ws`
* Protocol: `ws`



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
| clientId | - | - | `"websocketServer"` | - | - |


## Operations

### SEND `comment/liked` Operation

* Operation ID: `sendCommentLiked`
* Available only on servers: [mosquitto](#mosquitto-server)

Notify all the services that a comment has been liked.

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



### RECEIVE `like/comment` Operation

* Operation ID: `receiveCommentLike`
* Available only on servers: [websiteWebSocketServer](#websitewebsocketserver-server)

When a comment like is received from the frontend.

#### Message `likeComment`

Message that is being sent when someone wants to like a comment.

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are NOT allowed** |
| commentId | allOf | - | - | - | **additional properties are allowed** |
| commentId.0 (allOf item) | string | - | - | - | - |
| commentId.1 (allOf item) | any | Id of the comment that should be liked | - | - | **additional properties are allowed** |
| likedBy | allOf | - | - | - | **additional properties are allowed** |
| likedBy.0 (allOf item) | string | - | - | - | - |
| likedBy.1 (allOf item) | any | The id of the user that have liked the comment | - | - | **additional properties are allowed** |

> Examples of payload _(generated)_

```json
{
  "commentId": "string",
  "likedBy": "string"
}
```



### RECEIVE `comment/{commentId}/changed` Operation

* Operation ID: `receiveCommentChange`
* Available only on servers: [mosquitto](#mosquitto-server)

When an event from the broker arrives telling us to update the comment likes count on the frontend.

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



### SEND `update/comment/likes` Operation

* Operation ID: `sendCommentLikeUpdate`
* Available only on servers: [websiteWebSocketServer](#websitewebsocketserver-server)

Update comment likes count in the frontend.

#### Message `updateCommentLikes`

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



