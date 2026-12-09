// Orders SDK: generated from 'Customer Orders API' 1.2.0 (role client) by the typescript-sdk template set. Do not edit.
import type { Transport } from './transport';
import type { CustomerOrderEventsConsumer } from './CustomerOrderEventsConsumer';
import { subscribeCustomerOrderEventsConsumer } from './CustomerOrderEventsConsumerAdapter';

export interface ConsumerHandlers {
  readonly customerOrderEventsConsumer: CustomerOrderEventsConsumer;
}

export async function subscribeAll(transport: Transport, handlers: ConsumerHandlers): Promise<void> {
  await subscribeCustomerOrderEventsConsumer(transport, handlers.customerOrderEventsConsumer);
}
