// AsyncAPI SDK: generated from 'Customer Orders API' 1.2.0 (role provider) by the typescript-sdk template set. Do not edit.
import type { OperationInfo } from '../transport';

/** EVENT_PRODUCER 'onCustomerEvent': Customer domain events. */
export const onCustomerEventOperation: OperationInfo = {
  id: 'onCustomerEvent',
  action: 'send',
  channel: 'customerEvents',
  address: 'customer.events',
  messages: ['customerCreated', 'customerDeleted'],
};
