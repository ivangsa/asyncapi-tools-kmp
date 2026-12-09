// AsyncAPI SDK: generated from 'Comments Service' 1.0.0 (role provider) by the typescript-sdk template set. Do not edit.
import type { MessageHeaders, Transport } from './transport';
import type { DefaultServiceEventsProducer } from './DefaultServiceEventsProducer';
import { sendCommentChangeOperation } from './operations/sendCommentChange';
import type { CommentChangedPayload } from '../CommentChangedPayload';

/** DefaultServiceEventsProducer sending through a {@link Transport}. */
export class TransportDefaultServiceEventsProducer implements DefaultServiceEventsProducer {
  constructor(private readonly transport: Transport, private readonly timeoutMs: number = 30000) {}

  async sendCommentChange(payload: CommentChangedPayload, params: { 'commentId': string }, headers?: MessageHeaders): Promise<void> {
    await this.transport.send(sendCommentChangeOperation, payload, headers, params);
  }
}
