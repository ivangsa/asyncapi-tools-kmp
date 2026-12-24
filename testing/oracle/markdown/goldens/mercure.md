# Mercure Hub Example 1.0.0 documentation

* Default content type: [application/ld+json](https://www.iana.org/assignments/media-types/application/ld+json)

This example demonstrates how to define a Mercure hub.

## Table of Contents

* [Servers](#servers)
  * [production](#production-server)
* [Operations](#operations)
  * [RECEIVE https://example.com/books/{id}](#receive-httpsexamplecombooksid-operation)
  * [SEND https://example.com/books/{id}](#send-httpsexamplecombooksid-operation)

## Servers

### `production` Server

* URL: `mercure://demo.mercure.rocks/.well-known/mercure`
* Protocol: `mercure`



## Operations

### RECEIVE `https://example.com/books/{id}` Operation

* Operation ID: `ReceiveBooksInfo`

Every time a resource of type `http://schema.org/Book` is created or modified, a JSON-LD representation of the new version of this resource must be pushed in this Mercure topic.

#### Parameters

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| id | string | ID of the book | - | - | **required** |


#### Message `book`

*The content of a book resource.*

* Message ID: `book`
* Content type: [application/ld+json](https://www.iana.org/assignments/media-types/application/ld+json)

[Find more info here.](https://schema.org/Book)

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| @id | string | - | - | format (`iri-reference`) | - |
| @type | string | - | - | format (`iri-reference`) | - |
| name | string | - | - | - | - |
| isbn | string | - | - | - | - |
| abstract | string | - | - | - | - |

> Examples of payload _(generated)_

```json
{
  "@id": "/entity/1",
  "@type": "/entity/1",
  "name": "string",
  "isbn": "string",
  "abstract": "string"
}
```



### SEND `https://example.com/books/{id}` Operation

* Operation ID: `SendBooksInfo`

Every time a resource of type `http://schema.org/Book` is created or modified, a JSON-LD representation of the new version of this resource must be pushed in this Mercure topic.

#### Parameters

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| id | string | ID of the book | - | - | **required** |


#### Message `book`

*The content of a book resource.*

* Message ID: `book`
* Content type: [application/ld+json](https://www.iana.org/assignments/media-types/application/ld+json)

[Find more info here.](https://schema.org/Book)

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| @id | string | - | - | format (`iri-reference`) | - |
| @type | string | - | - | format (`iri-reference`) | - |
| name | string | - | - | - | - |
| isbn | string | - | - | - | - |
| abstract | string | - | - | - | - |

> Examples of payload _(generated)_

```json
{
  "@id": "/entity/1",
  "@type": "/entity/1",
  "name": "string",
  "isbn": "string",
  "abstract": "string"
}
```



