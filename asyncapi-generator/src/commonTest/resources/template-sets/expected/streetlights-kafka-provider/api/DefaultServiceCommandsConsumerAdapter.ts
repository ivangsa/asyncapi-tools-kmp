// AsyncAPI SDK: generated from 'Streetlights Kafka API' 1.0.0 (role provider) by the typescript-sdk template set. Do not edit.
import type { MessageHeaders, Transport } from './transport';
import type { DefaultServiceCommandsConsumer } from './DefaultServiceCommandsConsumer';
import { receiveLightMeasurementOperation } from './operations/receiveLightMeasurement';
import type { LightMeasuredPayload } from '../LightMeasuredPayload';
import type { LightMeasuredHeaders } from './headers/LightMeasuredHeaders';

/** Subscribes [handler] to every operation of DefaultServiceCommandsConsumer. */
export async function subscribeDefaultServiceCommandsConsumer(transport: Transport, handler: DefaultServiceCommandsConsumer): Promise<void> {
  await transport.subscribe(receiveLightMeasurementOperation, async (payload, headers) => {
    await handler.receiveLightMeasurement(payload as LightMeasuredPayload, headers as LightMeasuredHeaders);
  });
}
