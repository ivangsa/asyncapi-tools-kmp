// Orders SDK: generated from 'Customer Orders API' 1.2.0 (role client) by the typescript-sdk template set. Do not edit.
import type { MessageHeaders } from './transport';
import type { Order } from '../Order';

export interface CustomerOrderEventsConsumer {
  onOrderPlaced(payload: Order, headers: MessageHeaders): Promise<void>;
}
