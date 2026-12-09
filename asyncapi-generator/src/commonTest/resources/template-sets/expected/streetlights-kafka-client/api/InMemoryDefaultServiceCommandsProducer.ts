// AsyncAPI SDK: generated from 'Streetlights Kafka API' 1.0.0 (role client) by the typescript-sdk template set. Do not edit.
import type { MessageHeaders, SentMessage } from './transport';
import type { DefaultServiceCommandsProducer } from './DefaultServiceCommandsProducer';
import type { LightMeasuredPayload } from '../LightMeasuredPayload';
import type { LightMeasuredHeaders } from './headers/LightMeasuredHeaders';

/** Test double of DefaultServiceCommandsProducer: records sent messages; request/reply methods answer from {@link replies}. */
export class InMemoryDefaultServiceCommandsProducer implements DefaultServiceCommandsProducer {
  readonly sent: SentMessage[] = [];
  readonly replies: Record<string, unknown> = {};

  clear(): void {
    this.sent.length = 0;
  }

  async receiveLightMeasurement(payload: LightMeasuredPayload, params: { 'streetlightId': string }, headers?: LightMeasuredHeaders): Promise<void> {
    this.sent.push({ operationId: 'receiveLightMeasurement', payload, headers, params });
  }
}
