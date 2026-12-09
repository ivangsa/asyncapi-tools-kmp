// AsyncAPI SDK: generated from 'Streetlights Kafka API' 1.0.0 (role client) by the typescript-sdk template set. Do not edit.
import type { OperationInfo } from '../transport';

/** EVENT_CONSUMER 'dimLight' */
export const dimLightOperation: OperationInfo = {
  id: 'dimLight',
  action: 'send',
  channel: 'lightsDim',
  address: 'smartylighting.streetlights.1.0.action.{streetlightId}.dim',
  messages: ['dimLight'],
};
