// AsyncAPI SDK: generated from 'Customer Orders API' 1.2.0 (role provider) by the typescript-sdk template set. Do not edit.
import type { OperationInfo } from '../transport';

/** COMMAND_CONSUMER 'doCustomerRequest': Customer commands (create, delete). */
export const doCustomerRequestOperation: OperationInfo = {
  id: 'doCustomerRequest',
  action: 'receive',
  channel: 'customerRequests',
  address: 'customer.requests',
  messages: ['customerRequest'],
};
