// AsyncAPI SDK: generated from 'Streetlights Kafka API' 1.0.0 (role provider) by the typescript-sdk template set. Do not edit.
import type { OperationInfo } from '../transport';

/** EVENT_PRODUCER 'turnOn' */
export const turnOnOperation: OperationInfo = {
  id: 'turnOn',
  action: 'send',
  channel: 'lightTurnOn',
  address: 'smartylighting.streetlights.1.0.action.{streetlightId}.turn.on',
  messages: ['turnOnOff'],
};
