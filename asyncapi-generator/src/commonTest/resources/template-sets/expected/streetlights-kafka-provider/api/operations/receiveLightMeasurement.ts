// AsyncAPI SDK: generated from 'Streetlights Kafka API' 1.0.0 (role provider) by the typescript-sdk template set. Do not edit.
import type { OperationInfo } from '../transport';

/** COMMAND_CONSUMER 'receiveLightMeasurement': Inform about environmental lighting conditions of a particular streetlight. */
export const receiveLightMeasurementOperation: OperationInfo = {
  id: 'receiveLightMeasurement',
  action: 'receive',
  channel: 'lightingMeasured',
  address: 'smartylighting.streetlights.1.0.event.{streetlightId}.lighting.measured',
  messages: ['lightMeasured'],
};
