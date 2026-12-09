// AsyncAPI SDK: generated from 'Streetlights Kafka API' 1.0.0 (role client) by the typescript-sdk template set. Do not edit.
import type { MessageHeaders } from './transport';
import type { TurnOnOffPayload } from '../TurnOnOffPayload';
import type { TurnOnOffHeaders } from './headers/TurnOnOffHeaders';
import type { DimLightPayload } from '../DimLightPayload';
import type { DimLightHeaders } from './headers/DimLightHeaders';

/** EVENT_CONSUMER of service 'DefaultService': handles turnOn, dimLight. Implement it and register it with subscribeDefaultServiceEventsConsumer. */
export interface DefaultServiceEventsConsumer {
  turnOn(payload: TurnOnOffPayload, headers: TurnOnOffHeaders): Promise<void>;
  dimLight(payload: DimLightPayload, headers: DimLightHeaders): Promise<void>;
}
