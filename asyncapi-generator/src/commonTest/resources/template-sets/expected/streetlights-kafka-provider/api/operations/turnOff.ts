// AsyncAPI SDK: generated from 'Streetlights Kafka API' 1.0.0 (role provider) by the typescript-sdk template set. Do not edit.
import type { OperationInfo } from '../transport';

/** EVENT_PRODUCER 'turnOff' */
export const turnOffOperation: OperationInfo = {
  id: 'turnOff',
  action: 'send',
  channel: 'lightTurnOff',
  address: 'smartylighting.streetlights.1.0.action.{streetlightId}.turn.off',
  messages: ['turnOnOff'],
};
