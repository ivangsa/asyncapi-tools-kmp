// AsyncAPI SDK: generated from 'Kraken Websockets API' 1.8.0 (role provider) by the typescript-sdk template set. Do not edit.
import type { MessageHeaders, SentMessage } from './transport';
import type { DefaultServiceEventsProducer } from './DefaultServiceEventsProducer';
import type { Heartbeat } from '../Heartbeat';
import type { SystemStatus } from '../SystemStatus';

/** Test double of DefaultServiceEventsProducer: records sent messages; request/reply methods answer from {@link replies}. */
export class InMemoryDefaultServiceEventsProducer implements DefaultServiceEventsProducer {
  readonly sent: SentMessage[] = [];
  readonly replies: Record<string, unknown> = {};

  clear(): void {
    this.sent.length = 0;
  }

  async heartbeat(payload: Heartbeat, headers?: MessageHeaders): Promise<void> {
    this.sent.push({ operationId: 'heartbeat', payload, headers });
  }

  async systemStatus(payload: SystemStatus, headers?: MessageHeaders): Promise<void> {
    this.sent.push({ operationId: 'systemStatus', payload, headers });
  }
}
