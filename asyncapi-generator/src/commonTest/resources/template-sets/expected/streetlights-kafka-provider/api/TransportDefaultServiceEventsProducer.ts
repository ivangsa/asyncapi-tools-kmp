// AsyncAPI SDK: generated from 'Streetlights Kafka API' 1.0.0 (role provider) by the typescript-sdk template set. Do not edit.
import type { MessageHeaders, Transport } from './transport';
import type { DefaultServiceEventsProducer } from './DefaultServiceEventsProducer';
import { turnOnOperation } from './operations/turnOn';
import type { TurnOnOffPayload } from '../TurnOnOffPayload';
import type { TurnOnOffHeaders } from './headers/TurnOnOffHeaders';
import { turnOffOperation } from './operations/turnOff';
import { dimLightOperation } from './operations/dimLight';
import type { DimLightPayload } from '../DimLightPayload';
import type { DimLightHeaders } from './headers/DimLightHeaders';

/** DefaultServiceEventsProducer sending through a {@link Transport}. */
export class TransportDefaultServiceEventsProducer implements DefaultServiceEventsProducer {
  constructor(private readonly transport: Transport, private readonly timeoutMs: number = 30000) {}

  async turnOn(payload: TurnOnOffPayload, params: { 'streetlightId': string }, headers?: TurnOnOffHeaders): Promise<void> {
    await this.transport.send(turnOnOperation, payload, headers, params);
  }

  async turnOff(payload: TurnOnOffPayload, params: { 'streetlightId': string }, headers?: TurnOnOffHeaders): Promise<void> {
    await this.transport.send(turnOffOperation, payload, headers, params);
  }

  async dimLight(payload: DimLightPayload, params: { 'streetlightId': string }, headers?: DimLightHeaders): Promise<void> {
    await this.transport.send(dimLightOperation, payload, headers, params);
  }
}
