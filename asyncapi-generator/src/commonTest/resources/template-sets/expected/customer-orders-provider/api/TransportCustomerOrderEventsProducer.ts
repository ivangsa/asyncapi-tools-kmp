// AsyncAPI SDK: generated from 'Customer Orders API' 1.2.0 (role provider) by the typescript-sdk template set. Do not edit.
import type { MessageHeaders, Transport } from './transport';
import type { CustomerOrderEventsProducer } from './CustomerOrderEventsProducer';
import { onOrderPlacedOperation } from './operations/onOrderPlaced';
import type { Order } from '../Order';

/** CustomerOrderEventsProducer sending through a {@link Transport}. */
export class TransportCustomerOrderEventsProducer implements CustomerOrderEventsProducer {
  constructor(private readonly transport: Transport, private readonly timeoutMs: number = 30000) {}

  async onOrderPlaced(payload: Order, params: { 'customerId': string }, headers?: MessageHeaders): Promise<void> {
    await this.transport.send(onOrderPlacedOperation, payload, headers, params);
  }
}
