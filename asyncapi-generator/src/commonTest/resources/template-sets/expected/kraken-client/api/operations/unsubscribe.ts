// AsyncAPI SDK: generated from 'Kraken Websockets API' 1.8.0 (role client) by the typescript-sdk template set. Do not edit.
import type { OperationInfo } from '../transport';

/** COMMAND_PRODUCER 'unsubscribe' */
export const unsubscribeOperation: OperationInfo = {
  id: 'unsubscribe',
  action: 'receive',
  channel: 'unsubscribe',
  address: '/',
  messages: ['unsubscribe'],
  replyAddress: '/',
  replyMessages: ['subscriptionStatus'],
};
