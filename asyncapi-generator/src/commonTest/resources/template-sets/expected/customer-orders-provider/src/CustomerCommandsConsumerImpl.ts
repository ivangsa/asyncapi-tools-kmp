// AsyncAPI SDK: generated once from 'Customer Orders API' 1.2.0 (role provider). Yours to edit: never overwritten.
import type { MessageHeaders } from '../api/transport';
import type { CustomerCommandsConsumer } from '../api/CustomerCommandsConsumer';
import type { CustomerRequest } from '../CustomerRequest';
import type { CustomerRequestHeaders } from '../api/headers/CustomerRequestHeaders';

export class CustomerCommandsConsumerImpl implements CustomerCommandsConsumer {
  async doCustomerRequest(payload: CustomerRequest, headers: CustomerRequestHeaders): Promise<void> {
    throw new Error('CustomerCommandsConsumerImpl.doCustomerRequest: not implemented');
  }
}
