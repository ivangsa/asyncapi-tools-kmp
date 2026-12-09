// AsyncAPI SDK: generated once from 'Kraken Websockets API' 1.8.0 (role provider). Yours to edit: never overwritten.
import type { MessageHeaders } from '../api/transport';
import type { DefaultServiceCommandsConsumer } from '../api/DefaultServiceCommandsConsumer';
import type { Ping } from '../Ping';
import type { Pong } from '../Pong';
import type { Subscribe } from '../Subscribe';
import type { SubscriptionStatus } from '../SubscriptionStatus';
import type { AnonymousSchema_12 } from '../AnonymousSchema_12';
import type { Unsubscribe } from '../Unsubscribe';

export class DefaultServiceCommandsConsumerImpl implements DefaultServiceCommandsConsumer {
  async receivePing(payload: Ping, headers: MessageHeaders): Promise<Pong> {
    throw new Error('DefaultServiceCommandsConsumerImpl.receivePing: not implemented');
  }

  async subscribe(payload: Subscribe, headers: MessageHeaders): Promise<SubscriptionStatus | AnonymousSchema_12> {
    throw new Error('DefaultServiceCommandsConsumerImpl.subscribe: not implemented');
  }

  async unsubscribe(payload: Unsubscribe, headers: MessageHeaders): Promise<SubscriptionStatus> {
    throw new Error('DefaultServiceCommandsConsumerImpl.unsubscribe: not implemented');
  }
}
