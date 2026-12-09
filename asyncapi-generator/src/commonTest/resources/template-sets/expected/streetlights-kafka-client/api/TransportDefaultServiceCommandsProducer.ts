// AsyncAPI SDK: generated from 'Streetlights Kafka API' 1.0.0 (role client) by the typescript-sdk template set. Do not edit.
import type { MessageHeaders, Transport } from './transport';
import type { DefaultServiceCommandsProducer } from './DefaultServiceCommandsProducer';
import { receiveLightMeasurementOperation } from './operations/receiveLightMeasurement';
import type { LightMeasuredPayload } from '../LightMeasuredPayload';
import type { LightMeasuredHeaders } from './headers/LightMeasuredHeaders';

/** DefaultServiceCommandsProducer sending through a {@link Transport}. */
export class TransportDefaultServiceCommandsProducer implements DefaultServiceCommandsProducer {
  constructor(private readonly transport: Transport, private readonly timeoutMs: number = 30000) {}

  async receiveLightMeasurement(payload: LightMeasuredPayload, params: { 'streetlightId': string }, headers?: LightMeasuredHeaders): Promise<void> {
    await this.transport.send(receiveLightMeasurementOperation, payload, headers, params);
  }
}
