// AsyncAPI SDK: generated from 'Kraken Websockets API' 1.8.0 (role client) by the typescript-sdk template set. Do not edit.
import type { MessageHeaders, Transport } from './transport';
import type { DefaultServiceCommandsProducer } from './DefaultServiceCommandsProducer';
import { receivePingOperation } from './operations/receivePing';
import type { Ping } from '../Ping';
import type { Pong } from '../Pong';
import { subscribeOperation } from './operations/subscribe';
import type { Subscribe } from '../Subscribe';
import type { SubscriptionStatus } from '../SubscriptionStatus';
import type { AnonymousSchema_12 } from '../AnonymousSchema_12';
import { unsubscribeOperation } from './operations/unsubscribe';
import type { Unsubscribe } from '../Unsubscribe';

/** DefaultServiceCommandsProducer sending through a {@link Transport}. */
export class TransportDefaultServiceCommandsProducer implements DefaultServiceCommandsProducer {
  constructor(private readonly transport: Transport, private readonly timeoutMs: number = 30000) {}

  async receivePing(payload: Ping, headers?: MessageHeaders): Promise<Pong> {
    return (await this.transport.request(receivePingOperation, payload, this.timeoutMs, headers)) as Pong;
  }

  async subscribe(payload: Subscribe, headers?: MessageHeaders): Promise<SubscriptionStatus | AnonymousSchema_12> {
    return (await this.transport.request(subscribeOperation, payload, this.timeoutMs, headers)) as SubscriptionStatus | AnonymousSchema_12;
  }

  async unsubscribe(payload: Unsubscribe, headers?: MessageHeaders): Promise<SubscriptionStatus> {
    return (await this.transport.request(unsubscribeOperation, payload, this.timeoutMs, headers)) as SubscriptionStatus;
  }
}
