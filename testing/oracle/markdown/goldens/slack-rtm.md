# Slack Real Time Messaging API 1.0.0 documentation

* Specification ID: `wss://wss-primary.slack.com/websocket`


## Table of Contents

* [Servers](#servers)
  * [production](#production-server)
* [Operations](#operations)
  * [RECEIVE /](#receive--operation)
  * [SEND /](#send--operation)

## Servers

### `production` Server

* URL: `https://slack.com/api/rtm.connect`
* Protocol: `https 1.1`


#### Security

##### Security Requirement 1

* Type: `HTTP API key`
  * Name: token
  * In: query







## Operations

### RECEIVE `/` Operation

* Operation ID: `receiveOutgoingMessage`

#### Message `outgoingMessage`

*A message was sent to a channel.*

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| id | number | - | - | - | - |
| type | string | - | allowed (`"message"`) | - | - |
| channel | string | - | - | - | - |
| text | string | - | - | - | - |

> Examples of payload _(generated)_

```json
{
  "id": 0,
  "type": "message",
  "channel": "string",
  "text": "string"
}
```



### SEND `/` Operation

* Operation ID: `sendMessages`

Sending **one of** the following messages:

#### Message `hello`

*First event received upon connection.*

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| type | string | - | allowed (`"hello"`) | - | - |

> Examples of payload _(generated)_

```json
{
  "type": "hello"
}
```


#### Message `connectionError`

*Event received when a connection error happens.*

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| type | string | - | allowed (`"error"`) | - | - |
| error | object | - | - | - | **additional properties are allowed** |
| error.code | number | - | - | - | - |
| error.msg | string | - | - | - | - |

> Examples of payload _(generated)_

```json
{
  "type": "error",
  "error": {
    "code": 0,
    "msg": "string"
  }
}
```


#### Message `accountsChanged`

*The list of accounts a user is signed into has changed.*

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| type | string | - | allowed (`"accounts_changed"`) | - | - |

> Examples of payload _(generated)_

```json
{
  "type": "accounts_changed"
}
```


#### Message `botAdded`

*A bot user was added.*

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| type | string | - | allowed (`"bot_added"`) | - | - |
| bot | object | - | - | - | **additional properties are allowed** |
| bot.id | string | - | - | - | - |
| bot.app_id | string | - | - | - | - |
| bot.name | string | - | - | - | - |
| bot.icons | object | - | - | - | - |
| bot.icons (additional properties) | string | - | - | - | - |

> Examples of payload _(generated)_

```json
{
  "type": "bot_added",
  "bot": {
    "id": "string",
    "app_id": "string",
    "name": "string",
    "icons": {
      "property1": "string",
      "property2": "string"
    }
  }
}
```


#### Message `botChanged`

*A bot user was changed.*

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| type | string | - | allowed (`"bot_added"`) | - | - |
| bot | object | - | - | - | **additional properties are allowed** |
| bot.id | string | - | - | - | - |
| bot.app_id | string | - | - | - | - |
| bot.name | string | - | - | - | - |
| bot.icons | object | - | - | - | - |
| bot.icons (additional properties) | string | - | - | - | - |

> Examples of payload _(generated)_

```json
{
  "type": "bot_added",
  "bot": {
    "id": "string",
    "app_id": "string",
    "name": "string",
    "icons": {
      "property1": "string",
      "property2": "string"
    }
  }
}
```


#### Message `channelArchive`

*A channel was archived.*

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| type | string | - | allowed (`"channel_archive"`) | - | - |
| channel | string | - | - | - | - |
| user | string | - | - | - | - |

> Examples of payload _(generated)_

```json
{
  "type": "channel_archive",
  "channel": "string",
  "user": "string"
}
```


#### Message `channelCreated`

*A channel was created.*

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| type | string | - | allowed (`"channel_created"`) | - | - |
| channel | object | - | - | - | **additional properties are allowed** |
| channel.id | string | - | - | - | - |
| channel.name | string | - | - | - | - |
| channel.created | number | - | - | - | - |
| channel.creator | string | - | - | - | - |

> Examples of payload _(generated)_

```json
{
  "type": "channel_created",
  "channel": {
    "id": "string",
    "name": "string",
    "created": 0,
    "creator": "string"
  }
}
```


#### Message `channelDeleted`

*A channel was deleted.*

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| type | string | - | allowed (`"channel_deleted"`) | - | - |
| channel | string | - | - | - | - |

> Examples of payload _(generated)_

```json
{
  "type": "channel_deleted",
  "channel": "string"
}
```


#### Message `channelHistoryChanged`

*Bulk updates were made to a channel's history.*

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| type | string | - | allowed (`"channel_history_changed"`) | - | - |
| latest | string | - | - | - | - |
| ts | string | - | - | - | - |
| event_ts | string | - | - | - | - |

> Examples of payload _(generated)_

```json
{
  "type": "channel_history_changed",
  "latest": "string",
  "ts": "string",
  "event_ts": "string"
}
```


#### Message `channelJoined`

*You joined a channel.*

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| type | string | - | allowed (`"channel_joined"`) | - | - |
| channel | object | - | - | - | **additional properties are allowed** |
| channel.id | string | - | - | - | - |
| channel.name | string | - | - | - | - |
| channel.created | number | - | - | - | - |
| channel.creator | string | - | - | - | - |

> Examples of payload _(generated)_

```json
{
  "type": "channel_joined",
  "channel": {
    "id": "string",
    "name": "string",
    "created": 0,
    "creator": "string"
  }
}
```


#### Message `channelLeft`

*You left a channel.*

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| type | string | - | allowed (`"channel_left"`) | - | - |
| channel | string | - | - | - | - |

> Examples of payload _(generated)_

```json
{
  "type": "channel_left",
  "channel": "string"
}
```


#### Message `channelMarked`

*Your channel read marker was updated.*

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| type | string | - | allowed (`"channel_marked"`) | - | - |
| channel | string | - | - | - | - |
| ts | string | - | - | - | - |

> Examples of payload _(generated)_

```json
{
  "type": "channel_marked",
  "channel": "string",
  "ts": "string"
}
```


#### Message `channelRename`

*A channel was renamed.*

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| type | string | - | allowed (`"channel_rename"`) | - | - |
| channel | object | - | - | - | **additional properties are allowed** |
| channel.id | string | - | - | - | - |
| channel.name | string | - | - | - | - |
| channel.created | number | - | - | - | - |

> Examples of payload _(generated)_

```json
{
  "type": "channel_rename",
  "channel": {
    "id": "string",
    "name": "string",
    "created": 0
  }
}
```


#### Message `channelUnarchive`

*A channel was unarchived.*

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| type | string | - | allowed (`"channel_unarchive"`) | - | - |
| channel | string | - | - | - | - |
| user | string | - | - | - | - |

> Examples of payload _(generated)_

```json
{
  "type": "channel_unarchive",
  "channel": "string",
  "user": "string"
}
```


#### Message `commandsChanged`

*A slash command has been added or changed.*

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| type | string | - | allowed (`"commands_changed"`) | - | - |
| event_ts | string | - | - | - | - |

> Examples of payload _(generated)_

```json
{
  "type": "commands_changed",
  "event_ts": "string"
}
```


#### Message `dndUpdated`

*Do not Disturb settings changed for the current user.*

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| type | string | - | allowed (`"dnd_updated"`) | - | - |
| user | string | - | - | - | - |
| dnd_status | object | - | - | - | **additional properties are allowed** |
| dnd_status.dnd_enabled | boolean | - | - | - | - |
| dnd_status.next_dnd_start_ts | number | - | - | - | - |
| dnd_status.next_dnd_end_ts | number | - | - | - | - |
| dnd_status.snooze_enabled | boolean | - | - | - | - |
| dnd_status.snooze_endtime | number | - | - | - | - |

> Examples of payload _(generated)_

```json
{
  "type": "dnd_updated",
  "user": "string",
  "dnd_status": {
    "dnd_enabled": true,
    "next_dnd_start_ts": 0,
    "next_dnd_end_ts": 0,
    "snooze_enabled": true,
    "snooze_endtime": 0
  }
}
```


#### Message `dndUpdatedUser`

*Do not Disturb settings changed for a member.*

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| type | string | - | allowed (`"dnd_updated_user"`) | - | - |
| user | string | - | - | - | - |
| dnd_status | object | - | - | - | **additional properties are allowed** |
| dnd_status.dnd_enabled | boolean | - | - | - | - |
| dnd_status.next_dnd_start_ts | number | - | - | - | - |
| dnd_status.next_dnd_end_ts | number | - | - | - | - |

> Examples of payload _(generated)_

```json
{
  "type": "dnd_updated_user",
  "user": "string",
  "dnd_status": {
    "dnd_enabled": true,
    "next_dnd_start_ts": 0,
    "next_dnd_end_ts": 0
  }
}
```


#### Message `emailDomainChanged`

*The workspace email domain has changed.*

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| type | string | - | allowed (`"email_domain_changed"`) | - | - |
| email_domain | string | - | - | - | - |
| event_ts | string | - | - | - | - |

> Examples of payload _(generated)_

```json
{
  "type": "email_domain_changed",
  "email_domain": "string",
  "event_ts": "string"
}
```


#### Message `emojiRemoved`

*A custom emoji has been removed.*

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| type | string | - | allowed (`"emoji_changed"`) | - | - |
| subtype | string | - | allowed (`"remove"`) | - | - |
| names | array&lt;string&gt; | - | - | - | - |
| names (single item) | string | - | - | - | - |
| event_ts | string | - | - | - | - |

> Examples of payload _(generated)_

```json
{
  "type": "emoji_changed",
  "subtype": "remove",
  "names": [
    "string"
  ],
  "event_ts": "string"
}
```


#### Message `emojiAdded`

*A custom emoji has been added.*

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| type | string | - | allowed (`"emoji_changed"`) | - | - |
| subtype | string | - | allowed (`"add"`) | - | - |
| name | string | - | - | - | - |
| value | string | - | - | format (`uri`) | - |
| event_ts | string | - | - | - | - |

> Examples of payload _(generated)_

```json
{
  "type": "emoji_changed",
  "subtype": "add",
  "name": "string",
  "value": "http://example.com",
  "event_ts": "string"
}
```


#### Message `fileChange`

*A file was changed.*

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| type | string | - | allowed (`"file_change"`) | - | - |
| file_id | string | - | - | - | - |
| file | object | - | - | - | **additional properties are allowed** |
| file.id | string | - | - | - | - |

> Examples of payload _(generated)_

```json
{
  "type": "file_change",
  "file_id": "string",
  "file": {
    "id": "string"
  }
}
```


#### Message `fileCommentAdded`

*A file comment was added.*

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| type | string | - | allowed (`"file_comment_added"`) | - | - |
| comment | any | - | - | - | **additional properties are allowed** |
| file_id | string | - | - | - | - |
| file | object | - | - | - | **additional properties are allowed** |
| file.id | string | - | - | - | - |

> Examples of payload _(generated)_

```json
{
  "type": "file_comment_added",
  "comment": null,
  "file_id": "string",
  "file": {
    "id": "string"
  }
}
```


#### Message `fileCommentDeleted`

*A file comment was deleted.*

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| type | string | - | allowed (`"file_comment_deleted"`) | - | - |
| comment | string | - | - | - | - |
| file_id | string | - | - | - | - |
| file | object | - | - | - | **additional properties are allowed** |
| file.id | string | - | - | - | - |

> Examples of payload _(generated)_

```json
{
  "type": "file_comment_deleted",
  "comment": "string",
  "file_id": "string",
  "file": {
    "id": "string"
  }
}
```


#### Message `fileCommentEdited`

*A file comment was edited.*

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| type | string | - | allowed (`"file_comment_edited"`) | - | - |
| comment | any | - | - | - | **additional properties are allowed** |
| file_id | string | - | - | - | - |
| file | object | - | - | - | **additional properties are allowed** |
| file.id | string | - | - | - | - |

> Examples of payload _(generated)_

```json
{
  "type": "file_comment_edited",
  "comment": null,
  "file_id": "string",
  "file": {
    "id": "string"
  }
}
```


#### Message `fileCreated`

*A file was created.*

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| type | string | - | allowed (`"file_created"`) | - | - |
| file_id | string | - | - | - | - |
| file | object | - | - | - | **additional properties are allowed** |
| file.id | string | - | - | - | - |

> Examples of payload _(generated)_

```json
{
  "type": "file_created",
  "file_id": "string",
  "file": {
    "id": "string"
  }
}
```


#### Message `fileDeleted`

*A file was deleted.*

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| type | string | - | allowed (`"file_deleted"`) | - | - |
| file_id | string | - | - | - | - |
| event_ts | string | - | - | - | - |

> Examples of payload _(generated)_

```json
{
  "type": "file_deleted",
  "file_id": "string",
  "event_ts": "string"
}
```


#### Message `filePublic`

*A file was made public.*

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| type | string | - | allowed (`"file_public"`) | - | - |
| file_id | string | - | - | - | - |
| file | object | - | - | - | **additional properties are allowed** |
| file.id | string | - | - | - | - |

> Examples of payload _(generated)_

```json
{
  "type": "file_public",
  "file_id": "string",
  "file": {
    "id": "string"
  }
}
```


#### Message `fileShared`

*A file was shared.*

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| type | string | - | allowed (`"file_shared"`) | - | - |
| file_id | string | - | - | - | - |
| file | object | - | - | - | **additional properties are allowed** |
| file.id | string | - | - | - | - |

> Examples of payload _(generated)_

```json
{
  "type": "file_shared",
  "file_id": "string",
  "file": {
    "id": "string"
  }
}
```


#### Message `fileUnshared`

*A file was unshared.*

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| type | string | - | allowed (`"file_unshared"`) | - | - |
| file_id | string | - | - | - | - |
| file | object | - | - | - | **additional properties are allowed** |
| file.id | string | - | - | - | - |

> Examples of payload _(generated)_

```json
{
  "type": "file_unshared",
  "file_id": "string",
  "file": {
    "id": "string"
  }
}
```


#### Message `goodbye`

*The server intends to close the connection soon.*

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| type | string | - | allowed (`"goodbye"`) | - | - |

> Examples of payload _(generated)_

```json
{
  "type": "goodbye"
}
```


#### Message `groupArchive`

*A private channel was archived.*

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| type | string | - | allowed (`"group_archive"`) | - | - |
| channel | string | - | - | - | - |

> Examples of payload _(generated)_

```json
{
  "type": "group_archive",
  "channel": "string"
}
```


#### Message `groupClose`

*You closed a private channel.*

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| type | string | - | allowed (`"group_close"`) | - | - |
| user | string | - | - | - | - |
| channel | string | - | - | - | - |

> Examples of payload _(generated)_

```json
{
  "type": "group_close",
  "user": "string",
  "channel": "string"
}
```


#### Message `groupHistoryChanged`

*Bulk updates were made to a private channel's history.*

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| type | string | - | allowed (`"group_history_changed"`) | - | - |
| latest | string | - | - | - | - |
| ts | string | - | - | - | - |
| event_ts | string | - | - | - | - |

> Examples of payload _(generated)_

```json
{
  "type": "group_history_changed",
  "latest": "string",
  "ts": "string",
  "event_ts": "string"
}
```


#### Message `groupJoined`

*You joined a private channel.*

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| type | string | - | allowed (`"group_joined"`) | - | - |
| channel | object | - | - | - | **additional properties are allowed** |
| channel.id | string | - | - | - | - |
| channel.name | string | - | - | - | - |
| channel.created | number | - | - | - | - |
| channel.creator | string | - | - | - | - |

> Examples of payload _(generated)_

```json
{
  "type": "group_joined",
  "channel": {
    "id": "string",
    "name": "string",
    "created": 0,
    "creator": "string"
  }
}
```


#### Message `groupLeft`

*You left a private channel.*

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| type | string | - | allowed (`"group_left"`) | - | - |
| channel | string | - | - | - | - |

> Examples of payload _(generated)_

```json
{
  "type": "group_left",
  "channel": "string"
}
```


#### Message `groupMarked`

*A private channel read marker was updated.*

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| type | string | - | allowed (`"group_marked"`) | - | - |
| channel | string | - | - | - | - |
| ts | string | - | - | - | - |

> Examples of payload _(generated)_

```json
{
  "type": "group_marked",
  "channel": "string",
  "ts": "string"
}
```


#### Message `groupOpen`

*You opened a private channel.*

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| type | string | - | allowed (`"group_open"`) | - | - |
| user | string | - | - | - | - |
| channel | string | - | - | - | - |

> Examples of payload _(generated)_

```json
{
  "type": "group_open",
  "user": "string",
  "channel": "string"
}
```


#### Message `groupRename`

*A private channel was renamed.*

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| type | string | - | allowed (`"group_rename"`) | - | - |
| channel | object | - | - | - | **additional properties are allowed** |
| channel.id | string | - | - | - | - |
| channel.name | string | - | - | - | - |
| channel.created | number | - | - | - | - |

> Examples of payload _(generated)_

```json
{
  "type": "group_rename",
  "channel": {
    "id": "string",
    "name": "string",
    "created": 0
  }
}
```


#### Message `groupUnarchive`

*A private channel was unarchived.*

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| type | string | - | allowed (`"group_unarchive"`) | - | - |
| channel | string | - | - | - | - |
| user | string | - | - | - | - |

> Examples of payload _(generated)_

```json
{
  "type": "group_unarchive",
  "channel": "string",
  "user": "string"
}
```


#### Message `imClose`

*You closed a DM.*

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| type | string | - | allowed (`"im_close"`) | - | - |
| channel | string | - | - | - | - |
| user | string | - | - | - | - |

> Examples of payload _(generated)_

```json
{
  "type": "im_close",
  "channel": "string",
  "user": "string"
}
```


#### Message `imCreated`

*A DM was created.*

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| type | string | - | allowed (`"im_created"`) | - | - |
| channel | object | - | - | - | **additional properties are allowed** |
| channel.id | string | - | - | - | - |
| channel.name | string | - | - | - | - |
| channel.created | number | - | - | - | - |
| channel.creator | string | - | - | - | - |
| user | string | - | - | - | - |

> Examples of payload _(generated)_

```json
{
  "type": "im_created",
  "channel": {
    "id": "string",
    "name": "string",
    "created": 0,
    "creator": "string"
  },
  "user": "string"
}
```


#### Message `imMarked`

*A direct message read marker was updated.*

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| type | string | - | allowed (`"im_marked"`) | - | - |
| channel | string | - | - | - | - |
| ts | string | - | - | - | - |

> Examples of payload _(generated)_

```json
{
  "type": "im_marked",
  "channel": "string",
  "ts": "string"
}
```


#### Message `imOpen`

*You opened a DM.*

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| type | string | - | allowed (`"im_open"`) | - | - |
| channel | string | - | - | - | - |
| user | string | - | - | - | - |

> Examples of payload _(generated)_

```json
{
  "type": "im_open",
  "channel": "string",
  "user": "string"
}
```


#### Message `manualPresenceChange`

*You manually updated your presence.*

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| type | string | - | allowed (`"manual_presence_change"`) | - | - |
| presence | string | - | - | - | - |

> Examples of payload _(generated)_

```json
{
  "type": "manual_presence_change",
  "presence": "string"
}
```


#### Message `memberJoinedChannel`

*A user joined a public or private channel.*

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| type | string | - | allowed (`"member_joined_channel"`) | - | - |
| user | string | - | - | - | - |
| channel | string | - | - | - | - |
| channel_type | string | - | allowed (`"C"`, `"G"`) | - | - |
| team | string | - | - | - | - |
| inviter | string | - | - | - | - |

> Examples of payload _(generated)_

```json
{
  "type": "member_joined_channel",
  "user": "string",
  "channel": "string",
  "channel_type": "C",
  "team": "string",
  "inviter": "string"
}
```


#### Message `message`

*A message was sent to a channel.*

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| type | string | - | allowed (`"message"`) | - | - |
| user | string | - | - | - | - |
| channel | string | - | - | - | - |
| text | string | - | - | - | - |
| ts | string | - | - | - | - |
| attachments | array&lt;object&gt; | - | - | - | - |
| attachments.fallback | string | - | - | - | - |
| attachments.color | string | - | - | - | - |
| attachments.pretext | string | - | - | - | - |
| attachments.author_name | string | - | - | - | - |
| attachments.author_link | string | - | - | format (`uri`) | - |
| attachments.author_icon | string | - | - | format (`uri`) | - |
| attachments.title | string | - | - | - | - |
| attachments.title_link | string | - | - | format (`uri`) | - |
| attachments.text | string | - | - | - | - |
| attachments.fields | array&lt;object&gt; | - | - | - | - |
| attachments.fields.title | string | - | - | - | - |
| attachments.fields.value | string | - | - | - | - |
| attachments.fields.short | boolean | - | - | - | - |
| attachments.image_url | string | - | - | format (`uri`) | - |
| attachments.thumb_url | string | - | - | format (`uri`) | - |
| attachments.footer | string | - | - | - | - |
| attachments.footer_icon | string | - | - | format (`uri`) | - |
| attachments.ts | number | - | - | - | - |
| edited | object | - | - | - | **additional properties are allowed** |
| edited.user | string | - | - | - | - |
| edited.ts | string | - | - | - | - |

> Examples of payload _(generated)_

```json
{
  "type": "message",
  "user": "string",
  "channel": "string",
  "text": "string",
  "ts": "string",
  "attachments": [
    {
      "fallback": "string",
      "color": "string",
      "pretext": "string",
      "author_name": "string",
      "author_link": "http://example.com",
      "author_icon": "http://example.com",
      "title": "string",
      "title_link": "http://example.com",
      "text": "string",
      "fields": [
        {
          "title": "string",
          "value": "string",
          "short": true
        }
      ],
      "image_url": "http://example.com",
      "thumb_url": "http://example.com",
      "footer": "string",
      "footer_icon": "http://example.com",
      "ts": 0
    }
  ],
  "edited": {
    "user": "string",
    "ts": "string"
  }
}
```



