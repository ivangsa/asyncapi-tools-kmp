// AsyncAPI SDK: generated from 'Streetlights Kafka API' 1.0.0 (role provider) by the typescript-sdk template set. Do not edit.
import type { Transport } from './transport';
import type { DefaultServiceEventsProducer } from './DefaultServiceEventsProducer';
import { TransportDefaultServiceEventsProducer } from './TransportDefaultServiceEventsProducer';

/** Every producer service of the SDK. */
export interface Producers {
  readonly defaultServiceEventsProducer: DefaultServiceEventsProducer;
}

/** Producers sending through [transport]; [timeoutMs] = reply timeout of request/reply methods. */
export function createProducers(transport: Transport, timeoutMs: number = 30000): Producers {
  return {
    defaultServiceEventsProducer: new TransportDefaultServiceEventsProducer(transport, timeoutMs),
  };
}
