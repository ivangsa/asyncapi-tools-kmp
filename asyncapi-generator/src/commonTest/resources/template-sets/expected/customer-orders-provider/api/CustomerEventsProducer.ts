// AsyncAPI SDK: generated from 'Customer Orders API' 1.2.0 (role provider) by the typescript-sdk template set. Do not edit.
import type { MessageHeaders } from './transport';
import type { Customer } from '../Customer';
import type { CustomerCreatedHeaders } from './headers/CustomerCreatedHeaders';
import type { CustomerDeleted } from '../CustomerDeleted';

/** EVENT_PRODUCER of service 'Customer': sends onCustomerEvent. */
export interface CustomerEventsProducer {
  /** Customer domain events. */
  onCustomerEvent(payload: Customer | CustomerDeleted, headers?: CustomerCreatedHeaders | MessageHeaders): Promise<void>;
}
