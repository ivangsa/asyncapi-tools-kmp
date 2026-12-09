// AsyncAPI SDK: generated from 'Kraken Websockets API' 1.8.0 (role client) by the typescript-sdk template set. Do not edit.
import type { MessageHeaders, Transport } from './transport';
import type { DefaultServiceEventsConsumer } from './DefaultServiceEventsConsumer';
import { heartbeatOperation } from './operations/heartbeat';
import type { Heartbeat } from '../Heartbeat';
import { systemStatusOperation } from './operations/systemStatus';
import type { SystemStatus } from '../SystemStatus';

/** Subscribes [handler] to every operation of DefaultServiceEventsConsumer. */
export async function subscribeDefaultServiceEventsConsumer(transport: Transport, handler: DefaultServiceEventsConsumer): Promise<void> {
  await transport.subscribe(heartbeatOperation, async (payload, headers) => {
    await handler.heartbeat(payload as Heartbeat, headers as MessageHeaders);
  });
  await transport.subscribe(systemStatusOperation, async (payload, headers) => {
    await handler.systemStatus(payload as SystemStatus, headers as MessageHeaders);
  });
}
