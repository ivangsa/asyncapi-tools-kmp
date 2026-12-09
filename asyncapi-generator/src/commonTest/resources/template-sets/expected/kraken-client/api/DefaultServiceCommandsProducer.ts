// AsyncAPI SDK: generated from 'Kraken Websockets API' 1.8.0 (role client) by the typescript-sdk template set. Do not edit.
import type { MessageHeaders } from './transport';
import type { Ping } from '../Ping';
import type { Pong } from '../Pong';
import type { Subscribe } from '../Subscribe';
import type { SubscriptionStatus } from '../SubscriptionStatus';
import type { AnonymousSchema_12 } from '../AnonymousSchema_12';
import type { Unsubscribe } from '../Unsubscribe';

/** COMMAND_PRODUCER of service 'DefaultService': sends receivePing, subscribe, unsubscribe. */
export interface DefaultServiceCommandsProducer {
  receivePing(payload: Ping, headers?: MessageHeaders): Promise<Pong>;
  subscribe(payload: Subscribe, headers?: MessageHeaders): Promise<SubscriptionStatus | AnonymousSchema_12>;
  unsubscribe(payload: Unsubscribe, headers?: MessageHeaders): Promise<SubscriptionStatus>;
}
