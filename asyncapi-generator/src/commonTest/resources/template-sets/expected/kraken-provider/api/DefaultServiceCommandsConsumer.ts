// AsyncAPI SDK: generated from 'Kraken Websockets API' 1.8.0 (role provider) by the typescript-sdk template set. Do not edit.
import type { MessageHeaders } from './transport';
import type { Ping } from '../Ping';
import type { Pong } from '../Pong';
import type { Subscribe } from '../Subscribe';
import type { SubscriptionStatus } from '../SubscriptionStatus';
import type { AnonymousSchema_12 } from '../AnonymousSchema_12';
import type { Unsubscribe } from '../Unsubscribe';

/** COMMAND_CONSUMER of service 'DefaultService': handles receivePing, subscribe, unsubscribe. Implement it and register it with subscribeDefaultServiceCommandsConsumer. */
export interface DefaultServiceCommandsConsumer {
  /** Resolves with the reply. */
  receivePing(payload: Ping, headers: MessageHeaders): Promise<Pong>;
  /** Resolves with the reply. */
  subscribe(payload: Subscribe, headers: MessageHeaders): Promise<SubscriptionStatus | AnonymousSchema_12>;
  /** Resolves with the reply. */
  unsubscribe(payload: Unsubscribe, headers: MessageHeaders): Promise<SubscriptionStatus>;
}
