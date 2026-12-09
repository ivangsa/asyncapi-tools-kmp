// Orders SDK: generated from 'Customer Orders API' 1.2.0 (role client) by the typescript-sdk template set. Do not edit.
import type { MessageHeaders, Transport } from './transport';
import type { CustomerOrderEventsConsumer } from './CustomerOrderEventsConsumer';
import { onOrderPlacedOperation } from './operations/onOrderPlaced';
import type { Order } from '../Order';

export async function subscribeCustomerOrderEventsConsumer(transport: Transport, handler: CustomerOrderEventsConsumer): Promise<void> {
  await transport.subscribe(onOrderPlacedOperation, async (payload, headers) => {
    await handler.onOrderPlaced(payload as Order, headers as MessageHeaders);
  });
}
