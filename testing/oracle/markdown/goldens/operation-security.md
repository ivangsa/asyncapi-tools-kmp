# Notifications 1.0.0 documentation

This contract defines HTTP Push notification for  application authorization revocation topic

## Table of Contents

* [Operations](#operations)
  * [SEND AUTHORIZATION_REVOCATION](#send-authorization_revocation-operation)

## Operations

### SEND `AUTHORIZATION_REVOCATION` Operation

* Operation ID: `sendAuthRevoke`

#### Additional security requirements

##### Security Requirement 1

* Type: `OAuth2`
  * Flows:

    Required scopes: `subscribe:auth_revocations`

    | Flow | Auth URL | Token URL | Refresh URL | Scopes |
    |---|---|---|---|---|
    | Authorization Code | - | - | - | - |
    | Client credentials | - | [https://example.com/api/oauth/dialog](https://example.com/api/oauth/dialog) | - | `subscribe:auth_revocations` |
    | Implicit | - | - | - | - |
    | Password | - | - | - | - |



  The oauth security descriptions





#### `http` Operation specific information

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| method | - | - | `"POST"` | - | - |

#### Message `message`

##### Headers

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| X-SIGNATURE | string | ECC message signature | - | - | - |
| Content-Type | string | - | allowed (`"application/json"`) | - | - |

> Examples of headers _(generated)_

```json
{
  "X-SIGNATURE": "string",
  "Content-Type": "application/json"
}
```


##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| metadata | object | - | - | - | **additional properties are allowed** |
| metadata.topic | string | Topic subscribed to. | - | - | - |
| metadata.schemaVersion | string | The schema for this topic. | - | - | - |
| metadata.deprecated | boolean | If this is a deprecated schema or topic. | default (`"false"`) | - | - |
| notification | object | - | - | - | **additional properties are allowed** |
| notification.notificationId | string | The notification Id. | - | - | - |
| notification.eventDate | string | The event date associated with this notification in UTC. | - | - | - |
| notification.publishDate | string | The message publish date in UTC. | - | - | - |
| notification.publishAttemptCount | integer | The number of attempts made to publish this message. | - | - | - |
| notification.data | object | The Authorization Revocation payload. | - | - | **additional properties are allowed** |
| notification.data.username | string | The username for the user. | - | - | - |
| notification.data.userId | string | The immutable public userId for the user | - | - | - |
| notification.data.eiasToken | string | The legacy eiasToken specific to the user | - | - | - |
| notification.data.revokeReason | string | The reason for authorization revocation | allowed (`"REVOKED_BY_APP"`, `"REVOKED_BY_USER"`, `"REVOKED_BY_ADMIN"`, `"PASSWORD_CHANGE"`) | - | - |
| notification.data.revocationDate | string | Date and time when the authorization was revoked | - | - | - |

> Examples of payload _(generated)_

```json
{
  "metadata": {
    "topic": "string",
    "schemaVersion": "string",
    "deprecated": "false"
  },
  "notification": {
    "notificationId": "string",
    "eventDate": "string",
    "publishDate": "string",
    "publishAttemptCount": 0,
    "data": {
      "username": "string",
      "userId": "string",
      "eiasToken": "string",
      "revokeReason": "REVOKED_BY_APP",
      "revocationDate": "string"
    }
  }
}
```



