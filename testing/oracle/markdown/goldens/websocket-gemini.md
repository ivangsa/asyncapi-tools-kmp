# Gemini Market Data Websocket API 1.0.0 documentation

* Support: [Gemini](https://www.gemini.com/)

[Find more info here.](https://docs.sandbox.gemini.com/websocket-api/#market-data)

Market data is a public API that streams all the market data on a given symbol.

You can quickly play with the API using [websocat](https://github.com/vi/websocat#installation) like this:
```bash
websocat wss://api.gemini.com/v1/marketdata/btcusd?heartbeat=true -S
```


## Table of Contents

* [Servers](#servers)
  * [public](#public-server)
* [Operations](#operations)
  * [SEND /v1/marketdata/{symbol}](#send-v1marketdatasymbol-operation)

## Servers

### `public` Server

* URL: `wss://api.gemini.com/`
* Protocol: `wss`



## Operations

### SEND `/v1/marketdata/{symbol}` Operation

*Receive market updates on a given symbol*

* Operation ID: `sendMarketData`

#### Parameters

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| symbol | string | Symbols are formatted as CCY1CCY2 where prices are in CCY2 and quantities are in CCY1. To read more click [here](https://docs.sandbox.gemini.com/websocket-api/#symbols-and-minimums). | allowed (`"btcusd"`, `"ethbtc"`, `"ethusd"`, `"zecusd"`, `"zecbtc"`, `"zeceth"`, `"zecbch"`, `"zecltc"`, `"bchusd"`, `"bchbtc"`, `"bcheth"`, `"ltcusd"`, `"ltcbtc"`, `"ltceth"`, `"ltcbch"`, `"batusd"`, `"daiusd"`, `"linkusd"`, `"oxtusd"`, `"batbtc"`, `"linkbtc"`, `"oxtbtc"`, `"bateth"`, `"linketh"`, `"oxteth"`, `"ampusd"`, `"compusd"`, `"paxgusd"`, `"mkrusd"`, `"zrxusd"`, `"kncusd"`, `"manausd"`, `"storjusd"`, `"snxusd"`, `"crvusd"`, `"balusd"`, `"uniusd"`, `"renusd"`, `"umausd"`, `"yfiusd"`, `"btcdai"`, `"ethdai"`, `"aaveusd"`, `"filusd"`, `"btceur"`, `"btcgbp"`, `"etheur"`, `"ethgbp"`, `"btcsgd"`, `"ethsgd"`, `"sklusd"`, `"grtusd"`, `"bntusd"`, `"1inchusd"`, `"enjusd"`, `"lrcusd"`, `"sandusd"`, `"cubeusd"`, `"lptusd"`, `"bondusd"`, `"maticusd"`, `"injusd"`, `"sushiusd"`) | - | **required** |


#### `ws` Channel specific information

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| bindingVersion | - | - | `"0.1.0"` | - | - |
| query | object | The semantics of entry type filtering is:  If any entry type is specified as true or false, all of them must be explicitly flagged true to show up in the response If no entry types filtering parameters are included in the url, then all entry types will appear in the response  NOTE: top_of_book has no meaning and initial book events are empty when only trades is specified | - | - | **additional properties are allowed** |
| query.heartbeat | boolean | Optionally add this parameter and set to true to receive a heartbeat every 5 seconds | default (`false`) | - | - |
| query.top_of_book | boolean | If absent or false, receive full order book depth; if present and true, receive top of book only. Only applies to bids and offers. | default (`false`) | - | - |
| query.bids | boolean | Include bids in change events | default (`true`) | - | - |
| query.offers | boolean | Include asks in change events | default (`true`) | - | - |
| query.trades | boolean | Include trade events | default (`true`) | - | - |
| query.auctions | boolean | Include auction events | default (`true`) | - | - |

#### Message `marketData`

*Message with marked data information.*

The initial response message will show the existing state of the order book. Subsequent messages will show all executed trades, as well as all other changes to the order book from orders placed or canceled.


##### Payload

| Name | Type | Description | Value | Constraints | Notes |
|---|---|---|---|---|---|
| (root) | object oneOf | - | - | - | **additional properties are allowed** |
| 0 (oneOf item) | allOf | - | - | - | **additional properties are allowed** |
| 0.0 (allOf item) | - | - | - | - | **additional properties are allowed** |
| 0.0.type | string | - | const (`"heartbeat"`) | - | **required** |
| 0.1 (allOf item) | object | This object is always part of the payload. In case of type=heartbeat, these are the only fields. | - | - | **additional properties are allowed** |
| 0.1.socket_sequence | integer | zero-indexed monotonic increasing sequence number attached to each message sent - if there is a gap in this sequence, you have missed a message. If you choose to enable heartbeats, then heartbeat and update messages will share a single increasing sequence. See [Sequence Numbers](https://docs.sandbox.gemini.com/websocket-api/#sequence-numbers) for more information. | - | - | **required** |
| 1 (oneOf item) | allOf | - | - | - | **additional properties are allowed** |
| 1.0 (allOf item) | - | - | - | - | **additional properties are allowed** |
| 1.0.type | string | - | const (`"update"`) | - | **required** |
| 1.0.eventId | integer | A monotonically increasing sequence number indicating when this change occurred. These numbers are persistent and consistent between market data connections. | - | - | **required** |
| 1.0.events | array&lt;object&gt; | Either a change to the order book, or the indication that a trade has occurred. | - | - | **required** |
| 1.0.events.type | string | - | allowed (`"trade"`, `"change"`, `"auction, block_trade"`) | - | - |
| 1.0.events.price | number | The price of this order book entry. | - | decimal places <= 2 | - |
| 1.0.events.side | string | - | allowed (`"bid"`, `"side"`) | - | - |
| 1.0.events.reason | string | Indicates why the change has occurred. initial is for the initial response message, which will show the entire existing state of the order book. | allowed (`"place"`, `"trade"`, `"cancel"`, `"initial"`) | - | - |
| 1.0.events.remaining | number | The quantity remaining at that price level after this change occurred. May be zero if all orders at this price level have been filled or canceled. | - | - | - |
| 1.0.events.delta | number | The quantity changed. May be negative, if an order is filled or canceled. For initial messages, delta will equal remaining. | - | - | - |
| 1.0.timestamp | number | The timestamp in seconds for this group of events (included for compatibility reasons). We recommend using the timestampms field instead. | - | - | **required** |
| 1.0.timestampms | number | The timestamp in milliseconds for this group of events. | - | - | **required** |
| 1.1 (allOf item) | object | This object is always part of the payload. In case of type=heartbeat, these are the only fields. | - | - | **additional properties are allowed** |
| 1.1.socket_sequence | integer | zero-indexed monotonic increasing sequence number attached to each message sent - if there is a gap in this sequence, you have missed a message. If you choose to enable heartbeats, then heartbeat and update messages will share a single increasing sequence. See [Sequence Numbers](https://docs.sandbox.gemini.com/websocket-api/#sequence-numbers) for more information. | - | - | **required** |

> Examples of payload

_updateMessage_

Example of an update message that contains a change in price information.

```json
{
  "type": "update",
  "eventId": 36902233362,
  "timestamp": 1619769673,
  "timestampms": 1619769673527,
  "socket_sequence": 661,
  "events": [
    {
      "type": "change",
      "side": "bid",
      "price": 54350.4,
      "remaining": 0.002,
      "delta": 0.002,
      "reason": "place"
    }
  ]
}
```


_heartbeatMessage_

Example of additional heartbeat message when you enable them.

```json
{
  "type": "heartbeat",
  "socket_sequence": 1656
}
```



