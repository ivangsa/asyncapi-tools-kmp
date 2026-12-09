// Transport contract of the generated SDK (copied verbatim by the typescript-sdk template set).
// Implement it once per broker (Kafka, MQTT, WebSocket, ...); generated producers and consumer adapters only use this.

/** Message headers as sent on the wire. */
export type MessageHeaders = Record<string, unknown>;

/** Channel parameters (`{name}` in a channel address) and their values. */
export type ChannelParams = Record<string, string>;

/** Static description of one AsyncAPI operation (generated in api/operations/). */
export interface OperationInfo {
  /** Operation id (key in `operations`). */
  readonly id: string;
  /** `send` or `receive`, as written in the document. */
  readonly action: 'send' | 'receive';
  /** Channel id (key in `channels`). */
  readonly channel: string;
  /** Channel address, `null` when unknown or dynamic. May contain `{param}` placeholders. */
  readonly address: string | null;
  /** Message names the operation carries. */
  readonly messages: readonly string[];
  /** Request/reply only: reply channel address (`null` when given at runtime). */
  readonly replyAddress?: string | null;
  /** Request/reply only: reply message names. */
  readonly replyMessages?: readonly string[];
}

/** Handler a transport calls for each received message; its result is the reply of request/reply operations. */
export type MessageHandler = (payload: unknown, headers: MessageHeaders) => Promise<unknown>;

export interface Transport {
  /** Sends one message of [operation]. */
  send(operation: OperationInfo, payload: unknown, headers?: MessageHeaders, params?: ChannelParams): Promise<void>;
  /** Sends one message of [operation] and resolves with the reply (request/reply). */
  request(operation: OperationInfo, payload: unknown, timeoutMs: number, headers?: MessageHeaders, params?: ChannelParams): Promise<unknown>;
  /** Calls [handler] for every message received on the channel of [operation]. */
  subscribe(operation: OperationInfo, handler: MessageHandler): Promise<void>;
  /** Sends [payload] as the reply to the request received with [requestHeaders] (request/reply). */
  reply(operation: OperationInfo, payload: unknown, requestHeaders: MessageHeaders): Promise<void>;
}

/** A message recorded by an in-memory producer test double. */
export interface SentMessage {
  readonly operationId: string;
  readonly payload: unknown;
  readonly headers?: MessageHeaders;
  readonly params?: ChannelParams;
}

/** [address] with every `{name}` placeholder replaced by `params[name]`. */
export function resolveAddress(address: string, params: ChannelParams = {}): string {
  return address.replace(/\{([^}]+)\}/g, (match, name: string) => params[name] ?? match);
}
