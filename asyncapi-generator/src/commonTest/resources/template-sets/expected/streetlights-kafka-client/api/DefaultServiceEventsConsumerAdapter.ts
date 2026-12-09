// AsyncAPI SDK: generated from 'Streetlights Kafka API' 1.0.0 (role client) by the typescript-sdk template set. Do not edit.
import type { MessageHeaders, Transport } from './transport';
import type { DefaultServiceEventsConsumer } from './DefaultServiceEventsConsumer';
import { turnOnOperation } from './operations/turnOn';
import type { TurnOnOffPayload } from '../TurnOnOffPayload';
import type { TurnOnOffHeaders } from './headers/TurnOnOffHeaders';
import { dimLightOperation } from './operations/dimLight';
import type { DimLightPayload } from '../DimLightPayload';
import type { DimLightHeaders } from './headers/DimLightHeaders';

/** Subscribes [handler] to every operation of DefaultServiceEventsConsumer. */
export async function subscribeDefaultServiceEventsConsumer(transport: Transport, handler: DefaultServiceEventsConsumer): Promise<void> {
  await transport.subscribe(turnOnOperation, async (payload, headers) => {
    await handler.turnOn(payload as TurnOnOffPayload, headers as TurnOnOffHeaders);
  });
  await transport.subscribe(dimLightOperation, async (payload, headers) => {
    await handler.dimLight(payload as DimLightPayload, headers as DimLightHeaders);
  });
}
