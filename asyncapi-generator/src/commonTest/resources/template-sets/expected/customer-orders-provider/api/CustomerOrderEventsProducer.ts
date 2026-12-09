// AsyncAPI SDK: generated from 'Customer Orders API' 1.2.0 (role provider) by the typescript-sdk template set. Do not edit.
import type { MessageHeaders } from './transport';
import type { Order } from '../Order';

/** EVENT_PRODUCER of service 'CustomerOrder': sends onOrderPlaced. */
export interface CustomerOrderEventsProducer {
  /** An order was placed. */
  onOrderPlaced(payload: Order, params: { 'customerId': string }, headers?: MessageHeaders): Promise<void>;
}
