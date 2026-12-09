// Orders SDK: generated from 'Customer Orders API' 1.2.0 (role client) by the typescript-sdk template set. Do not edit.
import type { OperationInfo } from '../transport';

export const onOrderPlacedOperation: OperationInfo = {
  id: 'onOrderPlaced',
  action: 'send',
  channel: 'orderEvents',
  address: 'customers/{customerId}/orders',
  messages: ['orderPlaced'],
};
