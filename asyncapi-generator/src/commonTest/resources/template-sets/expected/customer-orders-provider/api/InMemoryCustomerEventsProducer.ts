// AsyncAPI SDK: generated from 'Customer Orders API' 1.2.0 (role provider) by the typescript-sdk template set. Do not edit.
import type { MessageHeaders, SentMessage } from './transport';
import type { CustomerEventsProducer } from './CustomerEventsProducer';
import type { Customer } from '../Customer';
import type { CustomerCreatedHeaders } from './headers/CustomerCreatedHeaders';
import type { CustomerDeleted } from '../CustomerDeleted';

/** Test double of CustomerEventsProducer: records sent messages; request/reply methods answer from {@link replies}. */
export class InMemoryCustomerEventsProducer implements CustomerEventsProducer {
  readonly sent: SentMessage[] = [];
  readonly replies: Record<string, unknown> = {};

  clear(): void {
    this.sent.length = 0;
  }

  async onCustomerEvent(payload: Customer | CustomerDeleted, headers?: CustomerCreatedHeaders | MessageHeaders): Promise<void> {
    this.sent.push({ operationId: 'onCustomerEvent', payload, headers });
  }
}
