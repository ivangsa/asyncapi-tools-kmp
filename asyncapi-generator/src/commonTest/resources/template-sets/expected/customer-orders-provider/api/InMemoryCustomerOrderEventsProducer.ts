// AsyncAPI SDK: generated from 'Customer Orders API' 1.2.0 (role provider) by the typescript-sdk template set. Do not edit.
import type { MessageHeaders, SentMessage } from './transport';
import type { CustomerOrderEventsProducer } from './CustomerOrderEventsProducer';
import type { Order } from '../Order';

/** Test double of CustomerOrderEventsProducer: records sent messages; request/reply methods answer from {@link replies}. */
export class InMemoryCustomerOrderEventsProducer implements CustomerOrderEventsProducer {
  readonly sent: SentMessage[] = [];
  readonly replies: Record<string, unknown> = {};

  clear(): void {
    this.sent.length = 0;
  }

  async onOrderPlaced(payload: Order, params: { 'customerId': string }, headers?: MessageHeaders): Promise<void> {
    this.sent.push({ operationId: 'onOrderPlaced', payload, headers, params });
  }
}
