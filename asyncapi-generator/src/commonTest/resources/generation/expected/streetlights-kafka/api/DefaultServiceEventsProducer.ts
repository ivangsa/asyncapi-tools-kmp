// Streetlights Kafka API 1.0.0 - package com.example.streetlights (role provider)
export interface DefaultServiceEventsProducer {
  turnOn(payload: unknown): void;
  turnOff(payload: unknown): void;
  dimLight(payload: unknown): void;
}
// messages: turnOnOff, dimLight
