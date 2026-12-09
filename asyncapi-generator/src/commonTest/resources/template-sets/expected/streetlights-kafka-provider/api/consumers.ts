// AsyncAPI SDK: generated from 'Streetlights Kafka API' 1.0.0 (role provider) by the typescript-sdk template set. Do not edit.
import type { Transport } from './transport';
import type { DefaultServiceCommandsConsumer } from './DefaultServiceCommandsConsumer';
import { subscribeDefaultServiceCommandsConsumer } from './DefaultServiceCommandsConsumerAdapter';

/** One handler per consumer service of the SDK. */
export interface ConsumerHandlers {
  readonly defaultServiceCommandsConsumer: DefaultServiceCommandsConsumer;
}

/** Subscribes every handler of [handlers] through [transport]. */
export async function subscribeAll(transport: Transport, handlers: ConsumerHandlers): Promise<void> {
  await subscribeDefaultServiceCommandsConsumer(transport, handlers.defaultServiceCommandsConsumer);
}
