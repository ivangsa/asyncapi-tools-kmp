// AsyncAPI SDK: generated from 'Streetlights Kafka API' 1.0.0 (role client) by the typescript-sdk template set. Do not edit.
import type { MessageHeaders } from './transport';
import type { LightMeasuredPayload } from '../LightMeasuredPayload';
import type { LightMeasuredHeaders } from './headers/LightMeasuredHeaders';

/** COMMAND_PRODUCER of service 'DefaultService': sends receiveLightMeasurement. */
export interface DefaultServiceCommandsProducer {
  /** Inform about environmental lighting conditions of a particular streetlight. */
  receiveLightMeasurement(payload: LightMeasuredPayload, params: { 'streetlightId': string }, headers?: LightMeasuredHeaders): Promise<void>;
}
