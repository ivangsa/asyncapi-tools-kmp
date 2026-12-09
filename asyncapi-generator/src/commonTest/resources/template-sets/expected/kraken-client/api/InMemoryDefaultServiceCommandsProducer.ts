// AsyncAPI SDK: generated from 'Kraken Websockets API' 1.8.0 (role client) by the typescript-sdk template set. Do not edit.
import type { MessageHeaders, SentMessage } from './transport';
import type { DefaultServiceCommandsProducer } from './DefaultServiceCommandsProducer';
import type { Ping } from '../Ping';
import type { Pong } from '../Pong';
import type { Subscribe } from '../Subscribe';
import type { SubscriptionStatus } from '../SubscriptionStatus';
import type { AnonymousSchema_12 } from '../AnonymousSchema_12';
import type { Unsubscribe } from '../Unsubscribe';

/** Test double of DefaultServiceCommandsProducer: records sent messages; request/reply methods answer from {@link replies}. */
export class InMemoryDefaultServiceCommandsProducer implements DefaultServiceCommandsProducer {
  readonly sent: SentMessage[] = [];
  readonly replies: Record<string, unknown> = {};

  clear(): void {
    this.sent.length = 0;
  }

  async receivePing(payload: Ping, headers?: MessageHeaders): Promise<Pong> {
    this.sent.push({ operationId: 'receivePing', payload, headers });
    if (!('receivePing' in this.replies)) throw new Error("no reply stubbed for 'receivePing'");
    return this.replies['receivePing'] as Pong;
  }

  async subscribe(payload: Subscribe, headers?: MessageHeaders): Promise<SubscriptionStatus | AnonymousSchema_12> {
    this.sent.push({ operationId: 'subscribe', payload, headers });
    if (!('subscribe' in this.replies)) throw new Error("no reply stubbed for 'subscribe'");
    return this.replies['subscribe'] as SubscriptionStatus | AnonymousSchema_12;
  }

  async unsubscribe(payload: Unsubscribe, headers?: MessageHeaders): Promise<SubscriptionStatus> {
    this.sent.push({ operationId: 'unsubscribe', payload, headers });
    if (!('unsubscribe' in this.replies)) throw new Error("no reply stubbed for 'unsubscribe'");
    return this.replies['unsubscribe'] as SubscriptionStatus;
  }
}
