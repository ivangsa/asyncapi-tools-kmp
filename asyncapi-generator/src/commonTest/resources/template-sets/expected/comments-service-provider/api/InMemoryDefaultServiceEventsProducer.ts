// AsyncAPI SDK: generated from 'Comments Service' 1.0.0 (role provider) by the typescript-sdk template set. Do not edit.
import type { MessageHeaders, SentMessage } from './transport';
import type { DefaultServiceEventsProducer } from './DefaultServiceEventsProducer';
import type { CommentChangedPayload } from '../CommentChangedPayload';

/** Test double of DefaultServiceEventsProducer: records sent messages; request/reply methods answer from {@link replies}. */
export class InMemoryDefaultServiceEventsProducer implements DefaultServiceEventsProducer {
  readonly sent: SentMessage[] = [];
  readonly replies: Record<string, unknown> = {};

  clear(): void {
    this.sent.length = 0;
  }

  async sendCommentChange(payload: CommentChangedPayload, params: { 'commentId': string }, headers?: MessageHeaders): Promise<void> {
    this.sent.push({ operationId: 'sendCommentChange', payload, headers, params });
  }
}
