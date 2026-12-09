// AsyncAPI SDK: generated once from 'Kraken Websockets API' 1.8.0 (role client). Yours to edit: never overwritten.
import type { MessageHeaders } from '../api/transport';
import type { DefaultServiceEventsConsumer } from '../api/DefaultServiceEventsConsumer';
import type { Heartbeat } from '../Heartbeat';
import type { SystemStatus } from '../SystemStatus';

export class DefaultServiceEventsConsumerImpl implements DefaultServiceEventsConsumer {
  async heartbeat(payload: Heartbeat, headers: MessageHeaders): Promise<void> {
    throw new Error('DefaultServiceEventsConsumerImpl.heartbeat: not implemented');
  }

  async systemStatus(payload: SystemStatus, headers: MessageHeaders): Promise<void> {
    throw new Error('DefaultServiceEventsConsumerImpl.systemStatus: not implemented');
  }
}
