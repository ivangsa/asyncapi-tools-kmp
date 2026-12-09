# Website WebSocket Client 1.0.0 documentation


## Table of Contents

* [Servers](#servers)
  * [websiteWebSocketServer](#websitewebsocketserver-server)
* [Operations](#operations)
  * [SEND like/comment](#send-likecomment-operation)
  * [RECEIVE update/comment/likes](#receive-updatecommentlikes-operation)

## Servers

### `websiteWebSocketServer` Server

* URL: `ws://mycompany.com/ws`
* Protocol: `ws`



## Operations

### SEND `like/comment` Operation

* Operation ID: `sendLikeComment`

Notify the backend that a comment has been liked.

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



### RECEIVE `update/comment/likes` Operation

* Operation ID: `receiveUpdateCommentLiked`

Update the UI when the comment likes count is updated.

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



