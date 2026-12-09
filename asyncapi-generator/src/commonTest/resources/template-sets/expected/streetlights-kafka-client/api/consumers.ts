// AsyncAPI SDK: generated from 'Streetlights Kafka API' 1.0.0 (role client) by the typescript-sdk template set. Do not edit.
import type { Transport } from './transport';
import type { DefaultServiceEventsConsumer } from './DefaultServiceEventsConsumer';
import { subscribeDefaultServiceEventsConsumer } from './DefaultServiceEventsConsumerAdapter';

/** One handler per consumer service of the SDK. */
export interface ConsumerHandlers {
  readonly defaultServiceEventsConsumer: DefaultServiceEventsConsumer;
}

/** Subscribes every handler of [handlers] through [transport]. */
export async function subscribeAll(transport: Transport, handlers: ConsumerHandlers): Promise<void> {
  await subscribeDefaultServiceEventsConsumer(transport, handlers.defaultServiceEventsConsumer);
}
