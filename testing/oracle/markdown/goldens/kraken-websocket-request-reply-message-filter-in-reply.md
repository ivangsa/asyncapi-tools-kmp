# Kraken Websockets API 1.8.0 documentation

WebSockets API offers real-time market data updates. WebSockets is a bidirectional protocol offering fastest real-time data, helping you build real-time applications. The public message types presented below do not require authentication. Private-data messages can be subscribed on a separate authenticated endpoint. 

### General Considerations

- TLS with SNI (Server Name Indication) is required in order to establish a Kraken WebSockets API connection. See Cloudflare's [What is SNI?](https://www.cloudflare.com/learning/ssl/what-is-sni/) guide for more details.
- All messages sent and received via WebSockets are encoded in JSON format
- All decimal fields (including timestamps) are quoted to preserve precision.
- Timestamps should not be considered unique and not be considered as aliases for transaction IDs. Also, the granularity of timestamps is not representative of transaction rates.
- At least one private message should be subscribed to keep the authenticated client connection open.
- Please use REST API endpoint [AssetPairs](https://www.kraken.com/features/api#get-tradable-pairs) to fetch the list of pairs which can be subscribed via WebSockets API. For example, field 'wsname' gives the supported pairs name which can be used to subscribe.
- Cloudflare imposes a connection/re-connection rate limit (per IP address) of approximately 150 attempts per rolling 10 minutes. If this is exceeded, the IP is banned for 10 minutes.
- Recommended reconnection behaviour is to (1) attempt reconnection instantly up to a handful of times if the websocket is dropped randomly during normal operation but (2) after maintenance or extended downtime, attempt to reconnect no more quickly than once every 5 seconds. There is no advantage to reconnecting more rapidly after maintenance during cancel_only mode.


## Table of Contents

* [Operations](#operations)
  * [REPLY /](#reply--operation)
  * [SEND /](#send--operation)
  * [SEND /](#send--operation)
  * [REPLY /](#reply--operation)
  * [REPLY /](#reply--operation)

## Operations

### REPLY `/` Operation

* Operation ID: `receivePing`

#### Message `ping`

*Ping server to determine whether connection is alive*

Client can ping server to determine whether connection is alive, server responds with pong. This is an application level ping as opposed to default ping in websockets standard which is server initiated

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| event | string | - | const (`"ping"`) | - | **required** |
| reqid | integer | client originated ID reflected in response message. | - | - | - |

> Examples of payload _(generated)_

```json
{
  "event": "ping",
  "reqid": 0
}
```


#### Response information

* reply will be provided via this designated address: `/`
#### Message `pong`

*Pong is a response to ping message*

Server pong response to a ping to determine whether connection is alive. This is an application level pong as opposed to default pong in websockets standard which is sent by client in response to a ping

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| event | string | - | const (`"pong"`) | - | - |
| reqid | integer | client originated ID reflected in response message. | - | - | - |

> Examples of payload _(generated)_

```json
{
  "event": "pong",
  "reqid": 0
}
```




### SEND `/` Operation

* Operation ID: `sendHeartbeat`

#### Message `heartbeat`

Server heartbeat sent if no subscription traffic within 1 second (approximately)

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| event | string | - | const (`"heartbeat"`) | - | - |

> Examples of payload _(generated)_

```json
{
  "event": "heartbeat"
}
```



### SEND `/` Operation

* Operation ID: `systemStatus`

#### Message `systemStatus`

Status sent on connection or system status changes.

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| event | string | - | const (`"systemStatus"`) | - | - |
| connectionID | integer | The ID of the connection | - | - | - |
| status | string | - | allowed (`"online"`, `"maintenance"`, `"cancel_only"`, `"limit_only"`, `"post_only"`) | - | - |
| version | string | - | - | - | - |

> Examples of payload _(generated)_

```json
{
  "event": "systemStatus",
  "connectionID": 0,
  "status": "online",
  "version": "string"
}
```



### REPLY `/` Operation

* Operation ID: `receiveSubscribeRequest`

#### Message `subscribe`

Subscribe to a topic on a single or multiple currency pairs.

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| event | string | - | const (`"subscribe"`) | - | **required** |
| reqid | integer | client originated ID reflected in response message. | - | - | - |
| pair | array&lt;string&gt; | Array of currency pairs. | - | - | - |
| pair (single item) | string | Format of each pair is "A/B", where A and B are ISO 4217-A3 for standardized assets and popular unique symbol if not standardized. | - | pattern (`[A-Z\s]+\/[A-Z\s]+`) | - |
| subscription | object | - | - | - | **additional properties are allowed** |
| subscription.depth | integer | Depth associated with book subscription in number of levels each side. | default (`10`), allowed (`10`, `25`, `100`, `500`, `1000`) | - | - |
| subscription.interval | integer | Time interval associated with ohlc subscription in minutes. | default (`1`), allowed (`1`, `5`, `15`, `30`, `60`, `240`, `1440`, `10080`, `21600`) | - | - |
| subscription.name | string | The name of the channel you subscribe too. | allowed (`"book"`, `"ohlc"`, `"openOrders"`, `"ownTrades"`, `"spread"`, `"ticker"`, `"trade"`) | - | **required** |
| subscription.ratecounter | boolean | Whether to send rate-limit counter in updates (supported only for openOrders subscriptions) | default (`false`) | - | - |
| subscription.snapshot | boolean | Whether to send historical feed data snapshot upon subscription (supported only for ownTrades subscriptions) | default (`true`) | - | - |
| subscription.token | string | base64-encoded authentication token for private-data endpoints. | - | - | - |

> Examples of payload _(generated)_

```json
{
  "event": "subscribe",
  "reqid": 0,
  "pair": [
    "string"
  ],
  "subscription": {
    "depth": 10,
    "interval": 1,
    "name": "book",
    "ratecounter": false,
    "snapshot": true,
    "token": "string"
  }
}
```


#### Response information

* reply will be provided via this designated address: `/`
Replying with **one of** the following messages:

#### Message `subscriptionStatus`

Subscription status response to subscribe, unsubscribe or exchange initiated unsubscribe.

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object oneOf | - | - | - | **additional properties are allowed** |
| 0 (oneOf item) | allOf | - | - | - | **additional properties are allowed** |
| 0.0 (allOf item) | - | - | - | - | **additional properties are allowed** |
| 0.0.errorMessage | string | - | - | - | **required** |
| 0.1 (allOf item) | object | - | - | - | **additional properties are allowed** |
| 0.1.event | string | - | const (`"subscriptionStatus"`) | - | **required** |
| 0.1.reqid | integer | client originated ID reflected in response message. | - | - | - |
| 0.1.pair | array&lt;string&gt; | Array of currency pairs. | - | - | - |
| 0.1.pair (single item) | string | Format of each pair is "A/B", where A and B are ISO 4217-A3 for standardized assets and popular unique symbol if not standardized. | - | pattern (`[A-Z\s]+\/[A-Z\s]+`) | - |
| 0.1.status | string | - | allowed (`"online"`, `"maintenance"`, `"cancel_only"`, `"limit_only"`, `"post_only"`) | - | - |
| 0.1.subscription | object | - | - | - | **additional properties are allowed** |
| 0.1.subscription.depth | integer | Depth associated with book subscription in number of levels each side. | default (`10`), allowed (`10`, `25`, `100`, `500`, `1000`) | - | - |
| 0.1.subscription.interval | integer | Time interval associated with ohlc subscription in minutes. | default (`1`), allowed (`1`, `5`, `15`, `30`, `60`, `240`, `1440`, `10080`, `21600`) | - | - |
| 0.1.subscription.maxratecount | integer | Max rate-limit budget. Compare to the ratecounter field in the openOrders updates to check whether you are approaching the rate limit. | - | - | - |
| 0.1.subscription.name | string | The name of the channel you subscribe too. | allowed (`"book"`, `"ohlc"`, `"openOrders"`, `"ownTrades"`, `"spread"`, `"ticker"`, `"trade"`) | - | **required** |
| 0.1.subscription.token | string | base64-encoded authentication token for private-data endpoints. | - | - | - |
| 1 (oneOf item) | allOf | - | - | - | **additional properties are allowed** |
| 1.0 (allOf item) | - | - | - | - | **additional properties are allowed** |
| 1.0.channelID | integer | ChannelID on successful subscription, applicable to public messages only. | - | - | **required** |
| 1.0.channelName | string | Channel Name on successful subscription. For payloads 'ohlc' and 'book', respective interval or depth will be added as suffix. | - | - | **required** |
| 1.1 (allOf item) | object | - | - | - | **additional properties are allowed** |
| 1.1.event | string | - | const (`"subscriptionStatus"`) | - | **required** |
| 1.1.reqid | integer | client originated ID reflected in response message. | - | - | - |
| 1.1.pair | array&lt;string&gt; | Array of currency pairs. | - | - | - |
| 1.1.pair (single item) | string | Format of each pair is "A/B", where A and B are ISO 4217-A3 for standardized assets and popular unique symbol if not standardized. | - | pattern (`[A-Z\s]+\/[A-Z\s]+`) | - |
| 1.1.status | string | - | allowed (`"online"`, `"maintenance"`, `"cancel_only"`, `"limit_only"`, `"post_only"`) | - | - |
| 1.1.subscription | object | - | - | - | **additional properties are allowed** |
| 1.1.subscription.depth | integer | Depth associated with book subscription in number of levels each side. | default (`10`), allowed (`10`, `25`, `100`, `500`, `1000`) | - | - |
| 1.1.subscription.interval | integer | Time interval associated with ohlc subscription in minutes. | default (`1`), allowed (`1`, `5`, `15`, `30`, `60`, `240`, `1440`, `10080`, `21600`) | - | - |
| 1.1.subscription.maxratecount | integer | Max rate-limit budget. Compare to the ratecounter field in the openOrders updates to check whether you are approaching the rate limit. | - | - | - |
| 1.1.subscription.name | string | The name of the channel you subscribe too. | allowed (`"book"`, `"ohlc"`, `"openOrders"`, `"ownTrades"`, `"spread"`, `"ticker"`, `"trade"`) | - | **required** |
| 1.1.subscription.token | string | base64-encoded authentication token for private-data endpoints. | - | - | - |

> Examples of payload

```json
{
  "channelID": 10001,
  "channelName": "ohlc-5",
  "event": "subscriptionStatus",
  "pair": "XBT/EUR",
  "reqid": 42,
  "status": "unsubscribed",
  "subscription": {
    "interval": 5,
    "name": "ohlc"
  }
}
```


```json
{
  "errorMessage": "Subscription depth not supported",
  "event": "subscriptionStatus",
  "pair": "XBT/USD",
  "status": "error",
  "subscription": {
    "depth": 42,
    "name": "book"
  }
}
```


#### Message `dummyCurrencyInfo`

*Dummy message with no real life details*

It is here in this example to showcase that there is an additional message that normally is of a complex structure. It represents actually currency exchange value to show a reply to operation receiveSubscribeRequest with more than one possible message.

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| event | string | - | const (`"currencyInfo"`) | - | **required** |
| reqid | integer | client originated ID reflected in response message. | - | - | - |
| data | object | - | - | - | **additional properties are allowed** |

> Examples of payload _(generated)_

```json
{
  "event": "currencyInfo",
  "reqid": 0,
  "data": {}
}
```




### REPLY `/` Operation

* Operation ID: `receiveUnsubscribeRequest`

#### Message `unsubscribe`

Unsubscribe, can specify a channelID or multiple currency pairs.

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object | - | - | - | **additional properties are allowed** |
| event | string | - | const (`"unsubscribe"`) | - | **required** |
| reqid | integer | client originated ID reflected in response message. | - | - | - |
| pair | array&lt;string&gt; | Array of currency pairs. | - | - | - |
| pair (single item) | string | Format of each pair is "A/B", where A and B are ISO 4217-A3 for standardized assets and popular unique symbol if not standardized. | - | pattern (`[A-Z\s]+\/[A-Z\s]+`) | - |
| subscription | object | - | - | - | **additional properties are allowed** |
| subscription.depth | integer | Depth associated with book subscription in number of levels each side. | default (`10`), allowed (`10`, `25`, `100`, `500`, `1000`) | - | - |
| subscription.interval | integer | Time interval associated with ohlc subscription in minutes. | default (`1`), allowed (`1`, `5`, `15`, `30`, `60`, `240`, `1440`, `10080`, `21600`) | - | - |
| subscription.name | string | The name of the channel you subscribe too. | allowed (`"book"`, `"ohlc"`, `"openOrders"`, `"ownTrades"`, `"spread"`, `"ticker"`, `"trade"`) | - | **required** |
| subscription.token | string | base64-encoded authentication token for private-data endpoints. | - | - | - |

> Examples of payload _(generated)_

```json
{
  "event": "unsubscribe",
  "reqid": 0,
  "pair": [
    "string"
  ],
  "subscription": {
    "depth": 10,
    "interval": 1,
    "name": "book",
    "token": "string"
  }
}
```


#### Response information

* reply will be provided via this designated address: `/`
#### Message `subscriptionStatus`

Subscription status response to subscribe, unsubscribe or exchange initiated unsubscribe.

##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object oneOf | - | - | - | **additional properties are allowed** |
| 0 (oneOf item) | allOf | - | - | - | **additional properties are allowed** |
| 0.0 (allOf item) | - | - | - | - | **additional properties are allowed** |
| 0.0.errorMessage | string | - | - | - | **required** |
| 0.1 (allOf item) | object | - | - | - | **additional properties are allowed** |
| 0.1.event | string | - | const (`"subscriptionStatus"`) | - | **required** |
| 0.1.reqid | integer | client originated ID reflected in response message. | - | - | - |
| 0.1.pair | array&lt;string&gt; | Array of currency pairs. | - | - | - |
| 0.1.pair (single item) | string | Format of each pair is "A/B", where A and B are ISO 4217-A3 for standardized assets and popular unique symbol if not standardized. | - | pattern (`[A-Z\s]+\/[A-Z\s]+`) | - |
| 0.1.status | string | - | allowed (`"online"`, `"maintenance"`, `"cancel_only"`, `"limit_only"`, `"post_only"`) | - | - |
| 0.1.subscription | object | - | - | - | **additional properties are allowed** |
| 0.1.subscription.depth | integer | Depth associated with book subscription in number of levels each side. | default (`10`), allowed (`10`, `25`, `100`, `500`, `1000`) | - | - |
| 0.1.subscription.interval | integer | Time interval associated with ohlc subscription in minutes. | default (`1`), allowed (`1`, `5`, `15`, `30`, `60`, `240`, `1440`, `10080`, `21600`) | - | - |
| 0.1.subscription.maxratecount | integer | Max rate-limit budget. Compare to the ratecounter field in the openOrders updates to check whether you are approaching the rate limit. | - | - | - |
| 0.1.subscription.name | string | The name of the channel you subscribe too. | allowed (`"book"`, `"ohlc"`, `"openOrders"`, `"ownTrades"`, `"spread"`, `"ticker"`, `"trade"`) | - | **required** |
| 0.1.subscription.token | string | base64-encoded authentication token for private-data endpoints. | - | - | - |
| 1 (oneOf item) | allOf | - | - | - | **additional properties are allowed** |
| 1.0 (allOf item) | - | - | - | - | **additional properties are allowed** |
| 1.0.channelID | integer | ChannelID on successful subscription, applicable to public messages only. | - | - | **required** |
| 1.0.channelName | string | Channel Name on successful subscription. For payloads 'ohlc' and 'book', respective interval or depth will be added as suffix. | - | - | **required** |
| 1.1 (allOf item) | object | - | - | - | **additional properties are allowed** |
| 1.1.event | string | - | const (`"subscriptionStatus"`) | - | **required** |
| 1.1.reqid | integer | client originated ID reflected in response message. | - | - | - |
| 1.1.pair | array&lt;string&gt; | Array of currency pairs. | - | - | - |
| 1.1.pair (single item) | string | Format of each pair is "A/B", where A and B are ISO 4217-A3 for standardized assets and popular unique symbol if not standardized. | - | pattern (`[A-Z\s]+\/[A-Z\s]+`) | - |
| 1.1.status | string | - | allowed (`"online"`, `"maintenance"`, `"cancel_only"`, `"limit_only"`, `"post_only"`) | - | - |
| 1.1.subscription | object | - | - | - | **additional properties are allowed** |
| 1.1.subscription.depth | integer | Depth associated with book subscription in number of levels each side. | default (`10`), allowed (`10`, `25`, `100`, `500`, `1000`) | - | - |
| 1.1.subscription.interval | integer | Time interval associated with ohlc subscription in minutes. | default (`1`), allowed (`1`, `5`, `15`, `30`, `60`, `240`, `1440`, `10080`, `21600`) | - | - |
| 1.1.subscription.maxratecount | integer | Max rate-limit budget. Compare to the ratecounter field in the openOrders updates to check whether you are approaching the rate limit. | - | - | - |
| 1.1.subscription.name | string | The name of the channel you subscribe too. | allowed (`"book"`, `"ohlc"`, `"openOrders"`, `"ownTrades"`, `"spread"`, `"ticker"`, `"trade"`) | - | **required** |
| 1.1.subscription.token | string | base64-encoded authentication token for private-data endpoints. | - | - | - |

> Examples of payload

```json
{
  "channelID": 10001,
  "channelName": "ohlc-5",
  "event": "subscriptionStatus",
  "pair": "XBT/EUR",
  "reqid": 42,
  "status": "unsubscribed",
  "subscription": {
    "interval": 5,
    "name": "ohlc"
  }
}
```


```json
{
  "errorMessage": "Subscription depth not supported",
  "event": "subscriptionStatus",
  "pair": "XBT/USD",
  "status": "error",
  "subscription": {
    "depth": 42,
    "name": "book"
  }
}
```




