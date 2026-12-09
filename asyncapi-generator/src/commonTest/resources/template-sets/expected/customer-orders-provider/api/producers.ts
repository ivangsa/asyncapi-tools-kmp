// AsyncAPI SDK: generated from 'Customer Orders API' 1.2.0 (role provider) by the typescript-sdk template set. Do not edit.
import type { Transport } from './transport';
import type { CustomerEventsProducer } from './CustomerEventsProducer';
import { TransportCustomerEventsProducer } from './TransportCustomerEventsProducer';
import type { CustomerOrderEventsProducer } from './CustomerOrderEventsProducer';
import { TransportCustomerOrderEventsProducer } from './TransportCustomerOrderEventsProducer';

/** Every producer service of the SDK. */
export interface Producers {
  readonly customerEventsProducer: CustomerEventsProducer;
  readonly customerOrderEventsProducer: CustomerOrderEventsProducer;
}

/** Producers sending through [transport]; [timeoutMs] = reply timeout of request/reply methods. */
export function createProducers(transport: Transport, timeoutMs: number = 30000): Producers {
  return {
    customerEventsProducer: new TransportCustomerEventsProducer(transport, timeoutMs),
    customerOrderEventsProducer: new TransportCustomerOrderEventsProducer(transport, timeoutMs),
  };
}
