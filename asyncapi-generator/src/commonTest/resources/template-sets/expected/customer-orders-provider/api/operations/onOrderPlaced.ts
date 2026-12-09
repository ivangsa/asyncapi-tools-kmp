// AsyncAPI SDK: generated from 'Customer Orders API' 1.2.0 (role provider) by the typescript-sdk template set. Do not edit.
import type { OperationInfo } from '../transport';

/** EVENT_PRODUCER 'onOrderPlaced': An order was placed. */
export const onOrderPlacedOperation: OperationInfo = {
  id: 'onOrderPlaced',
  action: 'send',
  channel: 'orderEvents',
  address: 'customers/{customerId}/orders',
  messages: ['orderPlaced'],
};
