// AsyncAPI SDK: generated from 'Kraken Websockets API' 1.8.0 (role provider) by the typescript-sdk template set. Do not edit.
import type { OperationInfo } from '../transport';

/** EVENT_PRODUCER 'heartbeat' */
export const heartbeatOperation: OperationInfo = {
  id: 'heartbeat',
  action: 'send',
  channel: 'heartbeat',
  address: '/',
  messages: ['heartbeat'],
};
