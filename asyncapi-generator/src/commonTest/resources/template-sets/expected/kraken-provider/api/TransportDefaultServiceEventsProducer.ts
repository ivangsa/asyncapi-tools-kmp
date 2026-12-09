// AsyncAPI SDK: generated from 'Kraken Websockets API' 1.8.0 (role provider) by the typescript-sdk template set. Do not edit.
import type { MessageHeaders, Transport } from './transport';
import type { DefaultServiceEventsProducer } from './DefaultServiceEventsProducer';
import { heartbeatOperation } from './operations/heartbeat';
import type { Heartbeat } from '../Heartbeat';
import { systemStatusOperation } from './operations/systemStatus';
import type { SystemStatus } from '../SystemStatus';

/** DefaultServiceEventsProducer sending through a {@link Transport}. */
export class TransportDefaultServiceEventsProducer implements DefaultServiceEventsProducer {
  constructor(private readonly transport: Transport, private readonly timeoutMs: number = 30000) {}

  async heartbeat(payload: Heartbeat, headers?: MessageHeaders): Promise<void> {
    await this.transport.send(heartbeatOperation, payload, headers);
  }

  async systemStatus(payload: SystemStatus, headers?: MessageHeaders): Promise<void> {
    await this.transport.send(systemStatusOperation, payload, headers);
  }
}
