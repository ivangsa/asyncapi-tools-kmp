// Orders SDK: generated once from 'Customer Orders API' 1.2.0 (role client). Yours to edit: never overwritten.
import type { MessageHeaders } from '../api/transport';
import type { CustomerOrderEventsConsumer } from '../api/CustomerOrderEventsConsumer';
import type { Order } from '../Order';

export class CustomerOrderEventsConsumerImpl implements CustomerOrderEventsConsumer {
  async onOrderPlaced(payload: Order, headers: MessageHeaders): Promise<void> {
    console.log('onOrderPlaced', payload, headers);
  }
}
