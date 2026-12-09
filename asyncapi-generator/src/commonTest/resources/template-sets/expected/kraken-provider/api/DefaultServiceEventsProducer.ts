// AsyncAPI SDK: generated from 'Kraken Websockets API' 1.8.0 (role provider) by the typescript-sdk template set. Do not edit.
import type { MessageHeaders } from './transport';
import type { Heartbeat } from '../Heartbeat';
import type { SystemStatus } from '../SystemStatus';

/** EVENT_PRODUCER of service 'DefaultService': sends heartbeat, systemStatus. */
export interface DefaultServiceEventsProducer {
  heartbeat(payload: Heartbeat, headers?: MessageHeaders): Promise<void>;
  systemStatus(payload: SystemStatus, headers?: MessageHeaders): Promise<void>;
}
