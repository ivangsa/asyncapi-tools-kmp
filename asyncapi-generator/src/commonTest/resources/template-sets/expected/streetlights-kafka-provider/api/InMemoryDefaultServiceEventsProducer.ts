// AsyncAPI SDK: generated from 'Streetlights Kafka API' 1.0.0 (role provider) by the typescript-sdk template set. Do not edit.
import type { MessageHeaders, SentMessage } from './transport';
import type { DefaultServiceEventsProducer } from './DefaultServiceEventsProducer';
import type { TurnOnOffPayload } from '../TurnOnOffPayload';
import type { TurnOnOffHeaders } from './headers/TurnOnOffHeaders';
import type { DimLightPayload } from '../DimLightPayload';
import type { DimLightHeaders } from './headers/DimLightHeaders';

/** Test double of DefaultServiceEventsProducer: records sent messages; request/reply methods answer from {@link replies}. */
export class InMemoryDefaultServiceEventsProducer implements DefaultServiceEventsProducer {
  readonly sent: SentMessage[] = [];
  readonly replies: Record<string, unknown> = {};

  clear(): void {
    this.sent.length = 0;
  }

  async turnOn(payload: TurnOnOffPayload, params: { 'streetlightId': string }, headers?: TurnOnOffHeaders): Promise<void> {
    this.sent.push({ operationId: 'turnOn', payload, headers, params });
  }

  async turnOff(payload: TurnOnOffPayload, params: { 'streetlightId': string }, headers?: TurnOnOffHeaders): Promise<void> {
    this.sent.push({ operationId: 'turnOff', payload, headers, params });
  }

  async dimLight(payload: DimLightPayload, params: { 'streetlightId': string }, headers?: DimLightHeaders): Promise<void> {
    this.sent.push({ operationId: 'dimLight', payload, headers, params });
  }
}
