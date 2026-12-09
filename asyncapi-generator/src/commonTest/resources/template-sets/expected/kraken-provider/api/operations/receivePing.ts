// AsyncAPI SDK: generated from 'Kraken Websockets API' 1.8.0 (role provider) by the typescript-sdk template set. Do not edit.
import type { OperationInfo } from '../transport';

/** COMMAND_CONSUMER 'receivePing' */
export const receivePingOperation: OperationInfo = {
  id: 'receivePing',
  action: 'receive',
  channel: 'ping',
  address: '/',
  messages: ['ping'],
  replyAddress: '/',
  replyMessages: ['pong'],
};
