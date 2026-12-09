// AsyncAPI SDK: generated from 'Customer Orders API' 1.2.0 (role provider) by the typescript-sdk template set. Do not edit.

/** Headers of message 'customerCreated': A customer was created. */
export type CustomerCreatedHeaders = {
  /** Tracing id, propagated. */
  'tracingId'?: string;
  /** Record key (the customer id). */
  'kafka_messageKey'?: string;
  /** When the event was produced. */
  'producedAt'?: string;
  'retries'?: number;
};
