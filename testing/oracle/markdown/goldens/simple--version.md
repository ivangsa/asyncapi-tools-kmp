# Account Service 2.0.0-beta documentation

This service is in charge of processing user signups

## Table of Contents

* [Operations](#operations)
  * [SEND user/signedup](#send-usersignedup-operation)

## Operations

### SEND `user/signedup` Operation

* Operation ID: `sendUserSignedup`

#### Message `UserSignedUp`

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| displayName | string | Name of the user | - | - | - |
| email | string | Email of the user | - | format (`email`) | - |

> Examples of payload _(generated)_

```json
{
  "displayName": "string",
  "email": "user@example.com"
}
```



