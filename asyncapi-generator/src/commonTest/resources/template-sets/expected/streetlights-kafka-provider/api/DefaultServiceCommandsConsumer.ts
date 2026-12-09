// AsyncAPI SDK: generated from 'Streetlights Kafka API' 1.0.0 (role provider) by the typescript-sdk template set. Do not edit.
import type { MessageHeaders } from './transport';
import type { LightMeasuredPayload } from '../LightMeasuredPayload';
import type { LightMeasuredHeaders } from './headers/LightMeasuredHeaders';

/** COMMAND_CONSUMER of service 'DefaultService': handles receiveLightMeasurement. Implement it and register it with subscribeDefaultServiceCommandsConsumer. */
export interface DefaultServiceCommandsConsumer {
  /** Inform about environmental lighting conditions of a particular streetlight. */
  receiveLightMeasurement(payload: LightMeasuredPayload, headers: LightMeasuredHeaders): Promise<void>;
}
