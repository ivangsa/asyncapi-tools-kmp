// AsyncAPI SDK: generated from 'Customer Orders API' 1.2.0 (role provider) by the typescript-sdk template set. Do not edit.
import type { MessageHeaders, Transport } from './transport';
import type { CustomerEventsProducer } from './CustomerEventsProducer';
import { onCustomerEventOperation } from './operations/onCustomerEvent';
import type { Customer } from '../Customer';
import type { CustomerCreatedHeaders } from './headers/CustomerCreatedHeaders';
import type { CustomerDeleted } from '../CustomerDeleted';

/** CustomerEventsProducer sending through a {@link Transport}. */
export class TransportCustomerEventsProducer implements CustomerEventsProducer {
  constructor(private readonly transport: Transport, private readonly timeoutMs: number = 30000) {}

  async onCustomerEvent(payload: Customer | CustomerDeleted, headers?: CustomerCreatedHeaders | MessageHeaders): Promise<void> {
    await this.transport.send(onCustomerEventOperation, payload, headers);
  }
}
