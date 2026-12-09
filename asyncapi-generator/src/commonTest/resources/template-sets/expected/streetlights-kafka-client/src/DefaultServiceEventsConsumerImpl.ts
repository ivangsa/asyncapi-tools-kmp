// AsyncAPI SDK: generated once from 'Streetlights Kafka API' 1.0.0 (role client). Yours to edit: never overwritten.
import type { MessageHeaders } from '../api/transport';
import type { DefaultServiceEventsConsumer } from '../api/DefaultServiceEventsConsumer';
import type { TurnOnOffPayload } from '../TurnOnOffPayload';
import type { TurnOnOffHeaders } from '../api/headers/TurnOnOffHeaders';
import type { DimLightPayload } from '../DimLightPayload';
import type { DimLightHeaders } from '../api/headers/DimLightHeaders';

export class DefaultServiceEventsConsumerImpl implements DefaultServiceEventsConsumer {
  async turnOn(payload: TurnOnOffPayload, headers: TurnOnOffHeaders): Promise<void> {
    throw new Error('DefaultServiceEventsConsumerImpl.turnOn: not implemented');
  }

  async dimLight(payload: DimLightPayload, headers: DimLightHeaders): Promise<void> {
    throw new Error('DefaultServiceEventsConsumerImpl.dimLight: not implemented');
  }
}
