// AsyncAPI SDK: generated from 'Kraken Websockets API' 1.8.0 (role client) by the typescript-sdk template set. Do not edit.
import type { MessageHeaders } from './transport';
import type { Heartbeat } from '../Heartbeat';
import type { SystemStatus } from '../SystemStatus';

/** EVENT_CONSUMER of service 'DefaultService': handles heartbeat, systemStatus. Implement it and register it with subscribeDefaultServiceEventsConsumer. */
export interface DefaultServiceEventsConsumer {
  heartbeat(payload: Heartbeat, headers: MessageHeaders): Promise<void>;
  systemStatus(payload: SystemStatus, headers: MessageHeaders): Promise<void>;
}
