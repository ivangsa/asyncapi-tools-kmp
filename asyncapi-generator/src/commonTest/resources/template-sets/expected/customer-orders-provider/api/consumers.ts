// AsyncAPI SDK: generated from 'Customer Orders API' 1.2.0 (role provider) by the typescript-sdk template set. Do not edit.
import type { Transport } from './transport';
import type { CustomerCommandsConsumer } from './CustomerCommandsConsumer';
import { subscribeCustomerCommandsConsumer } from './CustomerCommandsConsumerAdapter';

/** One handler per consumer service of the SDK. */
export interface ConsumerHandlers {
  readonly customerCommandsConsumer: CustomerCommandsConsumer;
}

/** Subscribes every handler of [handlers] through [transport]. */
export async function subscribeAll(transport: Transport, handlers: ConsumerHandlers): Promise<void> {
  await subscribeCustomerCommandsConsumer(transport, handlers.customerCommandsConsumer);
}
