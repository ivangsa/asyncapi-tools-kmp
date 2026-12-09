// AsyncAPI SDK: generated from 'Streetlights Kafka API' 1.0.0 (role client) by the typescript-sdk template set. Do not edit.
import type { Transport } from './transport';
import type { DefaultServiceCommandsProducer } from './DefaultServiceCommandsProducer';
import { TransportDefaultServiceCommandsProducer } from './TransportDefaultServiceCommandsProducer';

/** Every producer service of the SDK. */
export interface Producers {
  readonly defaultServiceCommandsProducer: DefaultServiceCommandsProducer;
}

/** Producers sending through [transport]; [timeoutMs] = reply timeout of request/reply methods. */
export function createProducers(transport: Transport, timeoutMs: number = 30000): Producers {
  return {
    defaultServiceCommandsProducer: new TransportDefaultServiceCommandsProducer(transport, timeoutMs),
  };
}
