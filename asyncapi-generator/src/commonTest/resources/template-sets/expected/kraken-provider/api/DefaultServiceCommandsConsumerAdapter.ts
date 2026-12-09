// AsyncAPI SDK: generated from 'Kraken Websockets API' 1.8.0 (role provider) by the typescript-sdk template set. Do not edit.
import type { MessageHeaders, Transport } from './transport';
import type { DefaultServiceCommandsConsumer } from './DefaultServiceCommandsConsumer';
import { receivePingOperation } from './operations/receivePing';
import type { Ping } from '../Ping';
import { subscribeOperation } from './operations/subscribe';
import type { Subscribe } from '../Subscribe';
import { unsubscribeOperation } from './operations/unsubscribe';
import type { Unsubscribe } from '../Unsubscribe';

/** Subscribes [handler] to every operation of DefaultServiceCommandsConsumer. */
export async function subscribeDefaultServiceCommandsConsumer(transport: Transport, handler: DefaultServiceCommandsConsumer): Promise<void> {
  await transport.subscribe(receivePingOperation, async (payload, headers) => {
    const reply = await handler.receivePing(payload as Ping, headers as MessageHeaders);
    await transport.reply(receivePingOperation, reply, headers);
  });
  await transport.subscribe(subscribeOperation, async (payload, headers) => {
    const reply = await handler.subscribe(payload as Subscribe, headers as MessageHeaders);
    await transport.reply(subscribeOperation, reply, headers);
  });
  await transport.subscribe(unsubscribeOperation, async (payload, headers) => {
    const reply = await handler.unsubscribe(payload as Unsubscribe, headers as MessageHeaders);
    await transport.reply(unsubscribeOperation, reply, headers);
  });
}
