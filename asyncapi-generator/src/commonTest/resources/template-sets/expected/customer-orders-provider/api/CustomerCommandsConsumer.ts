// AsyncAPI SDK: generated from 'Customer Orders API' 1.2.0 (role provider) by the typescript-sdk template set. Do not edit.
import type { MessageHeaders } from './transport';
import type { CustomerRequest } from '../CustomerRequest';
import type { CustomerRequestHeaders } from './headers/CustomerRequestHeaders';

/** COMMAND_CONSUMER of service 'Customer': handles doCustomerRequest. Implement it and register it with subscribeCustomerCommandsConsumer. */
export interface CustomerCommandsConsumer {
  /** Customer commands (create, delete). */
  doCustomerRequest(payload: CustomerRequest, headers: CustomerRequestHeaders): Promise<void>;
}
