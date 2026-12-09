// AsyncAPI SDK: generated from 'Kraken Websockets API' 1.8.0 (role provider) by the typescript-sdk template set. Do not edit.
import type { OperationInfo } from '../transport';

/** COMMAND_CONSUMER 'subscribe' */
export const subscribeOperation: OperationInfo = {
  id: 'subscribe',
  action: 'receive',
  channel: 'subscribe',
  address: '/',
  messages: ['subscribe'],
  replyAddress: '/',
  replyMessages: ['subscriptionStatus', 'dummyCurrencyInfo'],
};
