// AsyncAPI SDK: generated from 'Customer Orders API' 1.2.0 (role provider) by the typescript-sdk template set. Do not edit.
import type { MessageHeaders, Transport } from './transport';
import type { CustomerCommandsConsumer } from './CustomerCommandsConsumer';
import { doCustomerRequestOperation } from './operations/doCustomerRequest';
import type { CustomerRequest } from '../CustomerRequest';
import type { CustomerRequestHeaders } from './headers/CustomerRequestHeaders';

/** Subscribes [handler] to every operation of CustomerCommandsConsumer. */
export async function subscribeCustomerCommandsConsumer(transport: Transport, handler: CustomerCommandsConsumer): Promise<void> {
  await transport.subscribe(doCustomerRequestOperation, async (payload, headers) => {
    await handler.doCustomerRequest(payload as CustomerRequest, headers as CustomerRequestHeaders);
  });
}
