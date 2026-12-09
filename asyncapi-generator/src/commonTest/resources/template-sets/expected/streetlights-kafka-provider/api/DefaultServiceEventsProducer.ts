// AsyncAPI SDK: generated from 'Streetlights Kafka API' 1.0.0 (role provider) by the typescript-sdk template set. Do not edit.
import type { MessageHeaders } from './transport';
import type { TurnOnOffPayload } from '../TurnOnOffPayload';
import type { TurnOnOffHeaders } from './headers/TurnOnOffHeaders';
import type { DimLightPayload } from '../DimLightPayload';
import type { DimLightHeaders } from './headers/DimLightHeaders';

/** EVENT_PRODUCER of service 'DefaultService': sends turnOn, turnOff, dimLight. */
export interface DefaultServiceEventsProducer {
  turnOn(payload: TurnOnOffPayload, params: { 'streetlightId': string }, headers?: TurnOnOffHeaders): Promise<void>;
  turnOff(payload: TurnOnOffPayload, params: { 'streetlightId': string }, headers?: TurnOnOffHeaders): Promise<void>;
  dimLight(payload: DimLightPayload, params: { 'streetlightId': string }, headers?: DimLightHeaders): Promise<void>;
}
