// AsyncAPI SDK: generated once from 'Streetlights Kafka API' 1.0.0 (role provider). Yours to edit: never overwritten.
import type { MessageHeaders } from '../api/transport';
import type { DefaultServiceCommandsConsumer } from '../api/DefaultServiceCommandsConsumer';
import type { LightMeasuredPayload } from '../LightMeasuredPayload';
import type { LightMeasuredHeaders } from '../api/headers/LightMeasuredHeaders';

export class DefaultServiceCommandsConsumerImpl implements DefaultServiceCommandsConsumer {
  async receiveLightMeasurement(payload: LightMeasuredPayload, headers: LightMeasuredHeaders): Promise<void> {
    throw new Error('DefaultServiceCommandsConsumerImpl.receiveLightMeasurement: not implemented');
  }
}
